package com.petbattle.shared_features.pet_status.domain.entities

import kotlinx.serialization.Serializable

/**
 * Las cuatro necesidades de una mascota (su mantenimiento). Cada una: 0 = crítico, 100 = perfecto,
 * y cada una tiene **una sola forma de cuidarla**. Todas bajan con el tiempo, cada una a su ritmo
 * (ver PetNeedsBalance); qué las sube está en PetNeedsRules. Cómo afectan al combate, en
 * PetCombatStatsRules.
 *
 * - [satiety]   hambre (llena = sin hambre). Comida (y antojos). Combate: daño.
 * - [energy]    energía. Dormir la recupera; el duelo la gasta (y estar despierta en su horario de sueño). Combate: velocidad.
 * - [happiness] ánimo. El señuelo y las peticiones cumplidas. Combate: confianza.
 * - [hygiene]   aseo. La ducha; el combate la gasta. Combate: daño y confianza (a medias).
 *
 * Las ambientales (social y clima) no dependen de la interacción y no se guardan: se calculan
 * (ver PetDerivedNeeds). (El pico y las garras ya no existen: el duelo solo tiene el frenesí.)
 */
@Serializable
data class PetNeedsEntity(
    val satiety: Double,
    val energy: Double,
    val happiness: Double,
    val hygiene: Double,
    val isSleeping: Boolean = false,
    /** Si ahora está en su horario de sueño (SleepRules; lo pone al día PetNeedsRules.advance). */
    val inSleepHours: Boolean = false,
    /** Milisegundos epoch UTC. */
    val lastUpdatedAt: Long,
) {
    companion object {
        /** Una mascota recién adoptada: totalmente descansada y el resto al 80. */
        fun initial(now: Long) = PetNeedsEntity(
            satiety = 80.0, energy = 100.0, happiness = 80.0, hygiene = 80.0,
            lastUpdatedAt = now,
        )
    }
}
