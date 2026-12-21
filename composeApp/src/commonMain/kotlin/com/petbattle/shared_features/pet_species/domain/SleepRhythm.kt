package com.petbattle.shared_features.pet_species.domain

/**
 * Ritmo de vida de una especie: a qué horas (hora local) se duerme sola (SleepRules). Las
 * asignaciones siguen, en lo posible, a la especie real.
 */
enum class SleepRhythm(
    /** Tramos de sueño, como horas [desde, hasta) del día. */
    val sleepHours: List<IntRange>,
) {
    /** Duerme de noche: de 0:00 a 6:00. */
    diurnal(listOf(0 until 6)),

    /** Dos sueños cortos: de 1:00 a 4:00 y de 13:00 a 16:00. */
    crepuscular(listOf(1 until 4, 13 until 16)),

    /** Duerme a mediodía: de 12:00 a 18:00. */
    nocturnal(listOf(12 until 18)),
}

/** Ritmo de vida de la especie. El polluelo, diurno (el de cría, ver SleepRules.rhythmOf). */
val PetSpecies.rhythm: SleepRhythm
    get() = when (this) {
        PetSpecies.blackbird, PetSpecies.robin, PetSpecies.mallard, PetSpecies.flamingo -> SleepRhythm.crepuscular
        PetSpecies.littleOwl, PetSpecies.tawnyOwl, PetSpecies.nightjar -> SleepRhythm.nocturnal
        else -> SleepRhythm.diurnal
    }
