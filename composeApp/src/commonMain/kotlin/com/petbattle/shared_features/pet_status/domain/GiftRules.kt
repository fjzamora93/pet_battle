package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import kotlin.random.Random

/**
 * Regalos (versión provisional, hasta que exista el vínculo): cada [ROLL_INTERVAL_MS], cada adulta
 * de la partida normal tira un dado; si en ese momento está bien cuidada (PetCare.isWellCared),
 * con probabilidad [GIFT_CHANCE] regala una pluma de su especie (FeatherRules.drop), que cae al
 * suelo de su bioma y se queda allí hasta que se recoge (al recogerla sale el aviso). La primera
 * vez solo pone en marcha el reloj.
 */
object GiftRules {
    /** Cada cuánto se tira el dado del regalo de cada mascota (8 h). */
    const val ROLL_INTERVAL_MS = 8 * 60 * 60 * 1000L

    /** Probabilidad de regalo en cada tirada, si está bien cuidada. */
    const val GIFT_CHANCE = 0.3

    fun step(gameState: GameStateEntity, now: Long, random: Random): GameStateEntity {
        if (gameState.gameMode != GameMode.normal) return gameState
        var state = gameState
        for (pet in gameState.pets.filter { !it.isEgg && !it.species.isChick }) {
            if (pet.lastGiftRollAt != 0L && now - pet.lastGiftRollAt < ROLL_INTERVAL_MS) continue
            state = state.replace(pet.copy(lastGiftRollAt = now))
            if (pet.lastGiftRollAt == 0L) continue
            if (PetCare.isWellCared(pet.needs) && random.nextDouble() < GIFT_CHANCE) {
                // Cae al suelo de su bioma y se queda ahí hasta que se recoge.
                state = FeatherRules.dropOnGround(state, pet, FeatherRules.drop(pet.species, random), now, random)
            }
        }
        return state
    }
}
