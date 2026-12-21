package com.petbattle.shared_features

import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.PetNeedsRules
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private fun close(expected: Double, actual: Double, eps: Double = 1e-6) =
    assertTrue(abs(expected - actual) <= eps, "expected $expected but was $actual")

class PetNeedsRulesTest {
    private val t0 = 1_767_268_800_000L // 2026-01-01T12:00Z
    private fun needs(sleeping: Boolean = false, stats: Double = 80.0) = PetNeedsEntity(
        satiety = stats, energy = stats, happiness = stats, hygiene = stats,
        isSleeping = sleeping, lastUpdatedAt = t0,
    )
    private val minute = 60_000L
    private val second = 1_000L

    @Test fun decaysProportionallyToElapsedTime() {
        val r = PetNeedsRules.advanceTo(needs(), t0 + 5 * minute)
        val hours = 5.0 / 60
        close(80 - PetNeedsBalance.SATIETY_DECAY_PER_HOUR * hours, r.satiety)
        close(80 - PetNeedsBalance.HYGIENE_DECAY_PER_HOUR * hours, r.hygiene)
        assertEquals(t0 + 5 * minute, r.lastUpdatedAt)
    }

    @Test fun energyOnlyDropsByItselfWhenAwakeInItsSleepHours() {
        val threeHours = t0 + 3L * 3600 * 1000
        // Despierta en su horario de estar despierta: la energía no baja sola (el hambre sí).
        val r = PetNeedsRules.advanceTo(needs(stats = 60.0), threeHours, sleepHourAt = { false }, schedule = true)
        assertEquals(60.0, r.energy, 1e-6)
        assertEquals(60.0 - 3 * PetNeedsBalance.SATIETY_DECAY_PER_HOUR, r.satiety, 1e-6)
        // Despierta en su horario de sueño (se la despertó): se cansa, y no se vuelve a dormir sola.
        val woken = PetNeedsRules.advanceTo(needs(stats = 60.0), threeHours, sleepHourAt = { true }, schedule = true)
        assertEquals(60.0 - 3 * PetNeedsBalance.ENERGY_DECAY_PER_HOUR, woken.energy, 1e-6)
        assertFalse(woken.isSleeping)
    }

    @Test fun fallsAsleepWhenItsSleepHoursStartAndWakesUpWhenTheyEnd() {
        val hour = 3_600_000L
        val sleepHours: (Long) -> Boolean = { it >= t0 + hour && it < t0 + 3 * hour }
        val asleep = PetNeedsRules.advance(needs(), t0 + 2 * hour, sleepHours, schedule = true)
        assertTrue(asleep.needs.isSleeping)
        assertFalse(asleep.wokeUp)
        // También con la app cerrada (de un salto) y a ticks de un segundo.
        val after = PetNeedsRules.advance(needs(), t0 + 4 * hour, sleepHours, schedule = true)
        assertFalse(after.needs.isSleeping)
        assertTrue(after.wokeUp)
        var live = needs()
        for (sec in 1..(2 * 3600)) live = PetNeedsRules.advanceTo(live, t0 + sec * second, sleepHours, schedule = true)
        assertTrue(live.isSleeping)
        // Sin horario (modo de pruebas), no se duerme sola.
        assertFalse(PetNeedsRules.advanceTo(needs(), t0 + 2 * hour, sleepHours, schedule = false).isSleeping)
    }

    @Test fun clockGoingBackwardsDoesNotAlterStats() {
        val r = PetNeedsRules.advanceTo(needs(), t0 - 3_600_000)
        assertEquals(80.0, r.satiety)
        assertEquals(t0 - 3_600_000, r.lastUpdatedAt)
    }

    @Test fun aNapRecoversEnergyInThirtyMinutesAndEndsByItself() {
        val empty = needs(sleeping = true).copy(energy = 0.0)
        val half = PetNeedsRules.advanceTo(empty, t0 + 15 * minute, schedule = true)
        assertTrue(half.isSleeping)
        close(50.0, half.energy)
        // Fuera de su horario, al llenar la energía se despierta sola.
        val nap = PetNeedsRules.advance(empty, t0 + 31 * minute, schedule = true)
        assertEquals(PetNeedsBalance.MAX_STAT, nap.needs.energy)
        assertFalse(nap.needs.isSleeping)
        assertTrue(nap.wokeUp)
        // En su horario de sueño sigue dormida aunque esté llena.
        val inSchedule = PetNeedsRules.advanceTo(empty, t0 + 60 * minute, sleepHourAt = { true }, schedule = true)
        assertTrue(inSchedule.isSleeping)
        // Sin horario (modo de pruebas), solo se despierta a mano.
        val s = PetNeedsRules.advanceTo(empty, t0 + 60 * minute)
        assertTrue(s.isSleeping)
        assertEquals(PetNeedsBalance.MAX_STAT, s.energy)
        assertFalse(PetNeedsRules.wake(s).isSleeping)
        val awake = needs()
        assertEquals(awake, PetNeedsRules.wake(awake))
    }

    @Test fun oneOfflineJumpMatchesManyLiveTicks() {
        val end = t0 + 2 * 3_600_000L
        val offline = PetNeedsRules.advanceTo(needs(stats = 30.0), end)
        var live = needs(stats = 30.0)
        for (s in 1..2 * 3600) live = PetNeedsRules.advanceTo(live, t0 + s * second)
        close(live.satiety, offline.satiety)
        close(live.happiness, offline.happiness, 0.5)
    }

    @Test fun actionsRespectSleepAndCaps() {
        assertEquals(PetNeedsBalance.MAX_STAT, PetNeedsRules.feed(needs(stats = 90.0), 25.0).satiety)
        val asleep = needs(sleeping = true)
        assertEquals(asleep, PetNeedsRules.feed(asleep, 25.0))
        assertEquals(asleep, PetNeedsRules.clean(asleep))
    }

    @Test fun emptyHoursAreCountedWhileAnyNeedIsAtZero() {
        // Con todo a 80, nada vacío en 2 h.
        assertEquals(0.0, PetNeedsRules.advance(needs(), t0 + 2 * 3_600_000L).emptyHours, 1e-9)
        // Con el hambre a 10 aún no está vacía; a 0, las 2 h cuentan.
        assertEquals(0.0, PetNeedsRules.advance(needs().copy(satiety = 10.0), t0 + 3_600_000L).emptyHours, 1e-9)
        val starving = needs().copy(satiety = 0.0)
        assertEquals(2.0, PetNeedsRules.advance(starving, t0 + 2 * 3_600_000L).emptyHours, 1e-9)
    }

    @Test fun showerCleansInProportionToTheTimeUnderWater() {
        val dirty = needs(stats = 20.0)
        // Medio lavado: la mitad de lo que da un lavado completo.
        val half = PetNeedsRules.shower(dirty, PetNeedsBalance.SHOWER_SECONDS / 2)
        assertEquals(20.0 + PetNeedsBalance.CLEAN_HYGIENE / 2, half.hygiene, 1e-9)
        // Un lavado completo es lo mismo que limpiar de golpe.
        assertEquals(PetNeedsRules.clean(dirty), PetNeedsRules.shower(dirty, PetNeedsBalance.SHOWER_SECONDS))
        // Dormida no se ducha.
        val asleep = dirty.copy(isSleeping = true)
        assertEquals(asleep, PetNeedsRules.shower(asleep, 1.0))
    }
}
