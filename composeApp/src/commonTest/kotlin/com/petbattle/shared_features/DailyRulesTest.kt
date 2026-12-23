package com.petbattle.shared_features

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.domain.FoodBalance
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.CareRules
import com.petbattle.shared_features.pet_status.domain.DailyRules
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.DailyRoutine
import com.petbattle.shared_features.pet_status.domain.entities.DailyTask
import com.petbattle.shared_features.pet_status.domain.entities.DailyTaskKind
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Rutina diaria, racha, cofres, barras de energía y precio de la comida (docs/reglas-de-cuidado.md). */
class DailyRulesTest {
    private val now = 1_767_268_800_000L
    private val day = 20_000L

    private fun game(adult: Boolean = true): GameStateEntity {
        val pet = if (adult) PetEntity.newborn("Kai", PetSpecies.whiteDove, now, id = "Kai", biome = Biome.grassland)
        else PetEntity.hatch("Pío", Biome.grassland, now, "Pío")
        return GameStateEntity.newGame.copy(pets = listOf(pet), activeId = pet.id, gameMode = GameMode.normal)
    }

    private fun withTasks(state: GameStateEntity, vararg kinds: DailyTaskKind) =
        state.copy(daily = DailyRoutine(day, kinds.map { DailyTask(it) }))

    @Test fun eachDayDrawsThreeTasksAndOnlyDoableOnesWithChicks() {
        val state = DailyRules.step(game(), day, Random(1))
        assertEquals(DailyRules.TASKS_PER_DAY, state.daily!!.tasks.size)
        assertEquals(day, state.daily!!.day)
        // El mismo día no cambia.
        assertEquals(state, DailyRules.step(state, day, Random(2)))
        // Con solo polluelos, nada que pida luchar.
        repeat(20) { seed ->
            val chick = DailyRules.step(game(adult = false), day, Random(seed))
            assertTrue(chick.daily!!.tasks.none { it.kind.needsFighter })
        }
        // En el modo de pruebas no hay rutina.
        assertNull(DailyRules.step(game().copy(gameMode = GameMode.test), day, Random(1)).daily)
    }

    @Test fun finishingTheThreeTasksRaisesTheStreakAndGivesAChest() {
        var state = withTasks(game(), DailyTaskKind.feed, DailyTaskKind.wish, DailyTaskKind.decoy)
        repeat(5) { state = DailyRules.record(state, DailyTaskKind.feed) }
        state = DailyRules.record(state, DailyTaskKind.wish)
        state = DailyRules.recordBest(state, DailyTaskKind.decoy, 9)
        assertFalse(state.daily!!.completed)
        assertTrue(state.chests.isEmpty())
        state = DailyRules.recordBest(state, DailyTaskKind.decoy, 20)
        assertTrue(state.daily!!.completed)
        assertEquals(1, state.streak)
        assertEquals(listOf(1), state.chests)
        // Una tarea que no es de hoy no cuenta.
        assertEquals(state, DailyRules.record(state, DailyTaskKind.nap))
        val gold = state.gold
        val (opened, reward) = assertNotNull(DailyRules.openChest(state, Random(3)))
        assertTrue(reward.gold >= DailyRules.CHEST_GOLD)
        assertEquals(gold + reward.gold, opened.gold)
        assertTrue(opened.chests.isEmpty())
        assertNull(DailyRules.openChest(opened, Random(3)))
    }

    @Test fun missingADayHalvesTheStreak() {
        val state = game().copy(streak = 8, lastCompletedDay = day - 1, daily = DailyRoutine(day - 1, emptyList(), completed = true))
        assertEquals(8, DailyRules.step(state, day, Random(1)).streak)
        assertEquals(4, DailyRules.step(state, day + 1, Random(1)).streak)
        assertEquals(2, DailyRules.step(state, day + 2, Random(1)).streak)
    }

    @Test fun streakPrizesAndTheEnergyBarExtra() {
        assertEquals(3, DailyRules.streakPrize(3).energyBars)
        assertEquals(1, DailyRules.streakPrize(7).freeEggs)
        assertEquals(3, DailyRules.streakPrize(14).rareTreats)
        assertEquals(1, DailyRules.streakPrize(21).freeEggs)
        assertEquals(0, DailyRules.streakPrize(5).freeEggs + DailyRules.streakPrize(5).energyBars)
        assertEquals(7, DailyRules.nextPrizeDay(3))
        // Alguno de los extras trae barras de energía.
        assertTrue((0 until 50).any { DailyRules.extraFor(Random(it)).energyBars == DailyRules.EXTRA_ENERGY_BARS })
        // Un huevo gratis de la racha se gasta al comprar el siguiente.
        val withEgg = game().copy(freeEggUsed = true, freeEggs = 1, gold = 0)
        assertEquals(0, GameRules.eggPrice(withEgg))
        val hatched = GameRules.hatch(withEgg, "Luz", now)
        assertEquals(0, hatched.freeEggs)
        assertEquals(0, hatched.gold)
    }

    @Test fun anEnergyBarFillsTheEnergyAtOnce() {
        val tired = game().let { s -> s.replace(s.byId("Kai")!!.let { it.copy(needs = it.needs.copy(energy = 5.0, isSleeping = true)) }) }
        assertNull(CareRules.useEnergyBar(tired, "Kai"), "sin barras")
        val used = assertNotNull(CareRules.useEnergyBar(tired.copy(energyBars = 2), "Kai"))
        assertEquals(PetNeedsBalance.MAX_STAT, used.byId("Kai")!!.needs.energy)
        assertFalse(used.byId("Kai")!!.needs.isSleeping)
        assertEquals(1, used.energyBars)
        assertNull(CareRules.useEnergyBar(used, "Kai"), "ya llena")
    }

    @Test fun careActionsCountForTheRoutine() {
        val state = withTasks(game(), DailyTaskKind.feed, DailyTaskKind.requests, DailyTaskKind.wish)
        val fed = CareRules.feed(state, "Kai", Food.seeds, Random(1)).state
        assertEquals(1, fed.daily!!.tasks.first { it.kind == DailyTaskKind.feed }.progress)
    }

    @Test fun feedingAPetCostsAtMostAboutOneWonDuelADayWhateverItEats() {
        // ~163 de hambre al día (18 h despierta a −8/h y 6 h dormida al 40 %).
        val perDay = 18 * PetNeedsBalance.SATIETY_DECAY_PER_HOUR + 6 * PetNeedsBalance.SATIETY_DECAY_PER_HOUR * PetNeedsBalance.SLEEP_DECAY_MULTIPLIER
        for (food in Food.shop) {
            val cost = perDay / FoodBalance.satiety(food) * FoodBalance.price(food)
            assertTrue(cost in 4.0..12.0, "$food: $cost de oro al día")
        }
        // Las caras sacian más por ración, y ninguna menos de un tercio de la barra.
        assertTrue(Food.shop.all { FoodBalance.satiety(it) >= 100.0 / 3 })
        assertTrue(FoodBalance.satiety(Food.fish) > FoodBalance.satiety(Food.nuts))
        assertTrue(FoodBalance.satiety(Food.nuts) > FoodBalance.satiety(Food.worms))
        assertTrue(FoodBalance.satiety(Food.worms) > FoodBalance.satiety(Food.seeds))
    }
}
