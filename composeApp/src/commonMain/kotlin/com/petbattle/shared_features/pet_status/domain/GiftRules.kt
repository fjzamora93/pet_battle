package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.GroundGift
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import kotlin.random.Random

/**
 * Regalos (partida normal). Una adulta con **[BondRules.GIFT_MIN_HEARTS] corazones o más** y **bien
 * cuidada** (PetCare.isWellCared) trae a veces un regalo:
 * - **Cuándo:** cada [ROLL_INTERVAL_MS] se tira el dado una vez, con su estado de ese momento; la
 *   probabilidad depende de sus corazones ([chance]). La primera vez solo pone en marcha el reloj.
 *   Funciona igual con la app cerrada (la tirada se hace al volver).
 * - **Qué trae:** una pluma de colección de su especie ([FEATHER_CHANCE]; rareza entre 1 y la de su
 *   especie, o la suya si es de cría; FeatherRules.drop), monedas ([COINS_CHANCE]; de [MIN_COINS] a [MAX_COINS]) o un manjar
 *   (el resto), que se guarda y la come cualquier especie (FoodBalance.RARE_TREAT_SATIETY).
 * - **Cómo se recoge:** cae al suelo de su bioma ([GroundGift]) y se queda allí hasta que se toca
 *   ([pickUp]). Mientras no se recoja, esa mascota no trae otro.
 *
 * **Modo de pruebas** ([testStep]): cada adulta suelta una **pluma** de su especie cada
 * [TEST_FEATHER_INTERVAL_MS], sin condiciones, aunque tenga otras en el suelo (no se guarda nada, así
 * que no se acumulan de una vez para otra).
 */
object GiftRules {
    /** Cada cuánto se tira el dado del regalo de cada mascota (8 h). */
    const val ROLL_INTERVAL_MS = 8 * 60 * 60 * 1000L

    const val FEATHER_CHANCE = 0.4
    const val COINS_CHANCE = 0.4
    const val MIN_COINS = 5
    const val MAX_COINS = 10

    /** Probabilidad de regalo en cada tirada con [hearts] corazones (0 por debajo del mínimo). */
    fun chance(hearts: Int): Double = when {
        hearts < BondRules.GIFT_MIN_HEARTS -> 0.0
        hearts == 2 -> 0.3
        hearts == 3 -> 0.4
        hearts == 4 -> 0.5
        else -> 0.6
    }

    /** Modo de pruebas: cada cuánto suelta una pluma cada adulta (1 min). */
    const val TEST_FEATHER_INTERVAL_MS = 60_000L

    fun step(gameState: GameStateEntity, now: Long, random: Random): GameStateEntity {
        if (gameState.gameMode == GameMode.test) return testStep(gameState, now, random)
        if (gameState.gameMode != GameMode.normal) return gameState
        var state = gameState
        for (pet in gameState.pets.filter { !it.isEgg && !it.species.isChick }) {
            if (pet.lastGiftRollAt != 0L && now - pet.lastGiftRollAt < ROLL_INTERVAL_MS) continue
            state = state.replace(pet.copy(lastGiftRollAt = now))
            if (pet.lastGiftRollAt == 0L) continue
            // Mientras su regalo anterior siga en el suelo, no trae otro.
            if (state.groundGifts.any { it.giverId == pet.id }) continue
            if (!PetCare.isWellCared(pet.needs)) continue
            if (random.nextDouble() >= chance(BondRules.hearts(pet.bond))) continue
            val roll = random.nextDouble()
            state = FeatherRules.dropGift(state, pet, now, random) {
                when {
                    roll < FEATHER_CHANCE -> it.copy(feather = FeatherRules.drop(pet.species, random, pet.tier))
                    roll < FEATHER_CHANCE + COINS_CHANCE -> it.copy(coins = random.nextInt(MIN_COINS, MAX_COINS + 1))
                    else -> it.copy(rareTreat = true)
                }
            }
        }
        return state
    }

    /** Modo de pruebas: cada adulta suelta una pluma de su especie cada [TEST_FEATHER_INTERVAL_MS] (la primera vez solo pone el reloj). */
    fun testStep(gameState: GameStateEntity, now: Long, random: Random): GameStateEntity {
        var state = gameState
        for (pet in gameState.pets.filter { !it.isEgg && !it.species.isChick }) {
            if (pet.lastGiftRollAt != 0L && now - pet.lastGiftRollAt < TEST_FEATHER_INTERVAL_MS) continue
            state = state.replace(pet.copy(lastGiftRollAt = now))
            if (pet.lastGiftRollAt == 0L) continue
            state = FeatherRules.dropGift(state, state.byId(pet.id)!!, now, random) { it.copy(feather = FeatherRules.drop(pet.species, random, pet.tier)) }
        }
        return state
    }

    /**
     * Recoge el regalo del suelo [id]: la pluma va a la bolsa (y al álbum), las monedas al oro y el
     * manjar a la despensa. Devuelve también el recogido (null si no estaba).
     */
    fun pickUp(gameState: GameStateEntity, id: String): Pair<GameStateEntity, GroundGift?> {
        val ground = gameState.groundGifts.firstOrNull { it.id == id } ?: return gameState to null
        var state = gameState.copy(groundGifts = gameState.groundGifts - ground)
        ground.feather?.let { state = FeatherRules.add(state, it) }
        if (ground.coins > 0) state = state.copy(gold = state.gold + ground.coins)
        if (ground.rareTreat) state = state.copy(rareTreats = state.rareTreats + 1)
        return state to ground
    }
}
