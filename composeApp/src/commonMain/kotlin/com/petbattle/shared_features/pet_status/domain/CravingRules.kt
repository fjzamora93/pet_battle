package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * Antojos de comida. Cuando una mascota tiene hambre (pide comer: saciedad por debajo de
 * CareRequests.THRESHOLD), su bocadillo enseña **una comida concreta de su dieta**: su antojo, que se
 * guarda ([PetEntity.craving]) hasta que deja de tener hambre.
 * - Sale al azar de su dieta, con [FAVORITE_WEIGHT] veces más peso para su comida favorita
 *   (la primera de su dieta).
 * - El polluelo con la especie ya decidida lo tiene desde que nace hasta que come, para poder crecer.
 * - En el polluelo es una pista de en qué se convertirá: si viene de cría, de la dieta de la especie
 *   destinada; si no, entre todas, con más peso para la que más ha comido.
 * - Darle el antojo sacia más (FoodBalance.CRAVING_MULTIPLIER) y da más vínculo (CareRules).
 * - Si se deja el antojo en el suelo, va primero la que lo pidió (GameRules.wantsGroundFood).
 */
object CravingRules {
    const val FAVORITE_WEIGHT = 3

    /** Comidas entre las que sale el antojo de [pet] (nunca el manjar). */
    fun options(pet: PetEntity): List<Food> {
        val diet = if (pet.species.isChick) pet.destinedSpecies?.diet ?: Food.shop else pet.diet
        return diet.filter { it != Food.rareTreat }
    }

    /** Su comida favorita: la primera de su dieta (en el polluelo sin destino, la que más ha comido). */
    fun favorite(pet: PetEntity): Food? {
        if (pet.species.isChick && pet.destinedSpecies == null) {
            return pet.meals.filterKeys { it != Food.rareTreat }.maxByOrNull { it.value }?.key
        }
        return options(pet).firstOrNull()
    }

    /** Un antojo al azar para [pet]. */
    fun roll(pet: PetEntity, random: Random): Food? {
        val options = options(pet).ifEmpty { return null }
        val fav = favorite(pet)
        val weights = options.map { if (it == fav) FAVORITE_WEIGHT else 1 }
        var r = random.nextInt(weights.sum())
        for ((i, w) in weights.withIndex()) {
            if (r < w) return options[i]
            r -= w
        }
        return options.last()
    }

    /** Pone un antojo a las que tienen hambre y aún no lo tienen, y se lo quita a las que ya no tienen hambre. */
    fun step(gameState: GameStateEntity, random: Random): GameStateEntity {
        var state = gameState
        for (pet in gameState.pets) {
            if (pet.isEgg) continue
            // El polluelo con la especie decidida que aún no ha comido la pide aunque esté lleno (GrowthRules.requestedMeal).
            val hungry = pet.needs.satiety < CareRequests.THRESHOLD || GrowthRules.awaitsKnownMeal(pet)
            val next = when {
                hungry && pet.craving == null -> pet.copy(craving = roll(pet, random))
                !hungry && pet.craving != null -> pet.copy(craving = null)
                else -> pet
            }
            if (next != pet) state = state.replace(next)
        }
        return state
    }
}
