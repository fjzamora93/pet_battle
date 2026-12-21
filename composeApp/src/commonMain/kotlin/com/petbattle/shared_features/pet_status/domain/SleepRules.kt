package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_species.domain.SleepRhythm
import com.petbattle.shared_features.pet_species.domain.rhythm
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Horario de sueño por especie (solo en la partida normal; la simulación está en PetNeedsRules.advance):
 * - **En su horario de sueño** (SleepRhythm) se duerme sola al empezar y se despierta sola al acabar.
 *   Se la puede despertar antes (p. ej. para luchar), pero despierta en su horario pierde energía muy
 *   rápido (PetNeedsBalance.ENERGY_DECAY_PER_HOUR) y pide dormir con urgencia.
 * - **En su horario de estar despierta**, la energía **no baja sola**: solo la gasta el duelo.
 * - **Dormida** recupera la energía en tiempo real (PetNeedsBalance.SLEEP_ENERGY_REGEN_PER_HOUR, 1 por
 *   minuto). **Siesta:** dormida fuera de su horario, se despierta sola al llenarla. Si se la acostó
 *   cuando pedía dormir y se despierta sola, está "descansada": +BondRules.NAP_COMPLETED de vínculo.
 * - Dormida no pelea, no come, no se baña ni pide nada; con menos de PetNeedsBalance.MIN_FIGHT_ENERGY de
 *   energía tampoco pelea (GameRules.canFight).
 */
object SleepRules {
    /** Ritmo de [pet]: el de su especie; el polluelo de cría, el de la especie a la que crecerá. */
    fun rhythmOf(pet: PetEntity): SleepRhythm = (pet.destinedSpecies ?: pet.species).rhythm

    /** Si la hora [hour] (0..23) está en el horario de sueño de [rhythm]. */
    fun isSleepHour(rhythm: SleepRhythm, hour: Int): Boolean = rhythm.sleepHours.any { hour in it }

    /** Su horario de sueño en texto: "de 0:00 a 6:00", "de 1:00 a 4:00 y de 13:00 a 16:00". */
    fun sleepHoursText(rhythm: SleepRhythm): String =
        rhythm.sleepHours.joinToString(" y ") { "de ${it.first}:00 a ${it.last + 1}:00" }
}
