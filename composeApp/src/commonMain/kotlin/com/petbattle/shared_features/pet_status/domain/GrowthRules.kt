package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * Cómo crece un polluelo. Al comer [MEALS_TO_GROW] veces se convierte en una especie adulta
 * de su bioma cuya dieta incluya su comida favorita (la que más veces ha comido):
 * - si hay empate entre varias comidas o varias especies encajan, se sortea entre ellas;
 * - si ninguna especie de ese bioma come eso, se sortea entre todas las del bioma.
 * El sorteo pesa la rareza de cada especie (SpeciesRarity.growthWeight): las comunes salen mucho
 * más que las raras. Solo entran las especies **desbloqueadas** (GameRules.unlockedSpecies: en la
 * partida normal, las comunes y las de los jefes de la campaña ya vencidos).
 */
object GrowthRules {
    const val MEALS_TO_GROW = 10

    fun mealsEaten(pet: PetEntity) = pet.meals.values.sum()

    /** Apunta que el polluelo ha comido [food]. Los adultos no cuentan comidas. */
    fun recordMeal(pet: PetEntity, food: Food): PetEntity =
        if (!pet.species.isChick) pet
        else pet.copy(meals = pet.meals + (food to (pet.meals[food] ?: 0) + 1))

    fun shouldGrow(pet: PetEntity) = pet.species.isChick && mealsEaten(pet) >= MEALS_TO_GROW

    /**
     * Especie adulta en la que se convierte un polluelo de [biome] que ha comido [meals], entre las
     * de [unlocked]. Si de su bioma no hay ninguna desbloqueada (no pasa: cada bioma tiene alguna
     * común), entre todas las de su bioma.
     */
    fun adultFor(biome: Biome, meals: Map<Food, Int>, random: Random, unlocked: Set<PetSpecies> = PetSpecies.adults.toSet()): PetSpecies {
        val inBiome = PetSpecies.adults.filter { biome in it.biomes }.let { all -> all.filter { it in unlocked }.ifEmpty { all } }
        // El manjar no cuenta para la favorita: lo come cualquier especie.
        val counted = meals.filterKeys { it != Food.rareTreat }
        val top = counted.values.maxOrNull() ?: 0
        val favourites = counted.filterValues { it == top && it > 0 }.keys
        val matching = inBiome.filter { species -> species.diet.any { it in favourites } }
        return weightedByRarity(matching.ifEmpty { inBiome }, random)
    }

    /** Una de [candidates] al azar, con más probabilidad cuanto más común (SpeciesRarity.growthWeight). */
    fun weightedByRarity(candidates: List<PetSpecies>, random: Random): PetSpecies {
        val weights = candidates.map { SpeciesRarity.growthWeight(it.rarity) }
        var roll = random.nextInt(weights.sum())
        for ((i, w) in weights.withIndex()) {
            if (roll < w) return candidates[i]
            roll -= w
        }
        return candidates.last()
    }

    /**
     * El polluelo crece: nueva especie (la destinada si nació de una pareja; si no, la que decide
     * su comida, entre las de [unlocked]) y sus rasgos de nivel 0. Conserva nombre, estado y bioma.
     */
    fun grow(pet: PetEntity, random: Random, unlocked: Set<PetSpecies> = PetSpecies.adults.toSet()): PetEntity {
        // Los hijos de una pareja crecen a la especie de sus padres, coman lo que coman (ya la tienes).
        val adult = pet.destinedSpecies ?: adultFor(pet.biome, pet.meals, random, unlocked)
        return pet.copy(species = adult, progression = PetProgressionEntity.forSpecies(adult), meals = emptyMap(), destinedSpecies = null)
    }
}
