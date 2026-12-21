package com.petbattle.shared_features.pet_status.domain.entities

import kotlinx.serialization.Serializable

/**
 * Las cuatro necesidades de una mascota (su mantenimiento). Cada una: 0 = crítico, 100 = perfecto,
 * y cada una tiene **una sola forma de cuidarla**. Todas bajan con el tiempo, cada una a su ritmo
 * (ver PetNeedsBalance); qué las sube está en PetNeedsRules. Cómo afectan al combate, en
 * PetCombatStatsRules.
 *
 * - [satiety]   hambre (llena = sin hambre). Comida (y antojos). Combate: daño.
 * - [energy]    energía. Dormir (o la noche) la recupera; el combate y el señuelo la gastan. Combate: velocidad.
 * - [happiness] ánimo. El señuelo y las peticiones cumplidas. Combate: confianza.
 * - [hygiene]   aseo. La ducha; el combate la gasta. Combate: daño y confianza (a medias).
 *
 * Las ambientales (social y clima) no dependen de la interacción y no se guardan: se calculan
 * (ver PetDerivedNeeds). El pico y las garras ya no son una necesidad: son un estado solo del duelo.
 */
@Serializable
data class PetNeedsEntity(
    val satiety: Double,
    val energy: Double,
    val happiness: Double,
    val hygiene: Double,
    val isSleeping: Boolean = false,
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
