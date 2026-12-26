package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.learnedOf
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * Cómo crece un polluelo. Hacen falta **dos cosas**: que pase su tiempo ([GROWTH_MS], que corre desde que
 * nace: PetEntity.growsAt) y que **haya comido** al menos una vez ([hasEaten]). En cuanto se cumplen las
 * dos ([step]) se convierte en una especie adulta; con diamantes se puede acelerar el tiempo ([finishNow]),
 * pero no saltarse la comida. Lo que come decide **en qué especie** crece: una de su bioma cuya dieta incluya su
 * comida favorita (la que más veces ha comido):
 * - si hay empate entre varias comidas o varias especies encajan, se sortea entre ellas;
 * - si ninguna especie de ese bioma come eso, se sortea entre todas las del bioma.
 * El sorteo pesa la rareza de cada especie (SpeciesRarity.growthWeight): las comunes salen mucho
 * más que las raras. Solo entran las especies **desbloqueadas** (GameRules.unlockedSpecies: en la
 * partida normal, las iniciales y las compradas en la tienda).
 * Los polluelos con la especie ya decidida (de una pareja o de un huevo elegido) crecen a esa. Los de una pareja,
 * además, heredan lo que sabían sus padres, que se van en ese momento (InheritanceRules).
 */
object GrowthRules {
    /** Lo que tarda un polluelo en crecer desde que nace (también los del tutorial). */
    const val GROWTH_MS = 15L * 60_000

    /** Si [pet] ya ha comido algo: sin comer no crece, por mucho tiempo que pase. */
    fun hasEaten(pet: PetEntity) = mealsEaten(pet) > 0

    /**
     * La comida que pide [pet] para crecer: un polluelo con la especie **ya decidida** que aún no ha comido pide una
     * concreta de la dieta de esa especie (su antojo, CravingRules). Null si no espera ninguna o si su especie depende de
     * lo que coma. Le vale cualquier otra: es lo que pide, no una condición.
     */
    fun requestedMeal(pet: PetEntity): Food? =
        if (!awaitsKnownMeal(pet)) null else pet.craving ?: CravingRules.favorite(pet)

    /** Si [pet] es un polluelo con la especie ya decidida que aún no ha comido ([requestedMeal]). */
    fun awaitsKnownMeal(pet: PetEntity) =
        pet.species.isChick && !pet.isEgg && pet.destinedSpecies != null && !hasEaten(pet)

    /**
     * Comidas con las que crecía antes de que el crecimiento fuera por tiempo: solo para poner al día
     * a los polluelos de partidas antiguas (les queda la parte de [GROWTH_MS] que les faltaba comer).
     */
    private const val LEGACY_MEALS_TO_GROW = 10

    fun mealsEaten(pet: PetEntity) = pet.meals.values.sum()

    /** Apunta que el polluelo ha comido [food] (decide su especie). Los adultos no cuentan comidas. */
    fun recordMeal(pet: PetEntity, food: Food): PetEntity =
        if (!pet.species.isChick) pet
        else pet.copy(meals = pet.meals + (food to (pet.meals[food] ?: 0) + 1))

    /** Lo que le falta a [pet] para crecer en [now] (0 si no es un polluelo o ya le toca). */
    fun remainingMs(pet: PetEntity, now: Long): Long {
        if (!pet.species.isChick || pet.isEgg) return 0
        return ((pet.growsAt ?: (now + GROWTH_MS)) - now).coerceAtLeast(0)
    }

    /** Cuánto ha crecido [pet] en [now], de 0 a 1. */
    fun progress(pet: PetEntity, now: Long): Float =
        (1f - remainingMs(pet, now).toFloat() / GROWTH_MS).coerceIn(0f, 1f)

    /** Diamantes que cuesta que [pet] crezca ya (DiamondRules.speedUpCost). */
    fun speedUpCost(pet: PetEntity, now: Long) = DiamondRules.speedUpCost(remainingMs(pet, now))

    /**
     * Un paso del crecimiento en [now]: a los polluelos sin hora de crecer se les pone (al nacer:
     * [GROWTH_MS]; los de partidas antiguas, lo que les faltaba por comer) y los que ya les toca y han
     * comido ([hasEaten]), crecen. A nadie le falta más de [GROWTH_MS] (las partidas de cuando se tardaba más). Devuelve la partida y los avisos
     * (LifeEvent.Grew o, en los de una pareja, LifeEvent.LeftTheNest). Con [nestOnHold], los de una pareja esperan para
     * crecer: sus padres no se pueden ir en mitad de un combate.
     */
    fun step(gameState: GameStateEntity, now: Long, random: Random, nestOnHold: Boolean = false): Pair<GameStateEntity, List<LifeEvent>> {
        var state = gameState
        val events = mutableListOf<LifeEvent>()
        for (pet in gameState.pets.filter { it.species.isChick && !it.isEgg }) {
            val growsAt = pet.growsAt
            if (growsAt == null) {
                val eaten = mealsEaten(pet).coerceAtMost(LEGACY_MEALS_TO_GROW)
                state = state.replace(pet.copy(growsAt = now + GROWTH_MS * (LEGACY_MEALS_TO_GROW - eaten) / LEGACY_MEALS_TO_GROW))
            } else if (growsAt > now + GROWTH_MS) {
                state = state.replace(pet.copy(growsAt = now + GROWTH_MS))
            } else if (growsAt <= now && hasEaten(pet) && pet.isBredChild) {
                if (nestOnHold) continue
                val parents = InheritanceRules.parentsNow(state, pet)
                val adult = grow(pet.copy(parents = parents), random)
                state = InheritanceRules.leaveNest(state, adult, parents)
                val p = adult.progression
                events += LifeEvent.LeftTheNest(
                    adult.id, adult.name, adult.species, parents.map { it.name }, adult.tier, p.level,
                    skills = p.learnedSkillIds.size,
                    upgrades = (p.learnedUpgrades.keys + p.upgrades.keys).sumOf { p.learnedOf(GameMode.normal, it).size },
                )
            } else if (growsAt <= now && hasEaten(pet)) {
                val adult = grow(pet, random, GameRules.unlockedSpecies(state))
                state = state.replace(adult)
                events += LifeEvent.Grew(adult.id, adult.name, adult.species)
            }
        }
        return state to events
    }

    /**
     * Termina ya el tiempo de crecer del polluelo [petId] pagándolo en diamantes ([speedUpCost]); crece en el
     * siguiente [step] si ya ha comido. null si no es un polluelo, si su tiempo ya ha pasado (solo le falta
     * comer) o si no alcanzan los diamantes.
     */
    fun finishNow(gameState: GameStateEntity, petId: String, now: Long): GameStateEntity? {
        val pet = gameState.byId(petId)?.takeIf { it.species.isChick && !it.isEgg && remainingMs(it, now) > 0 } ?: return null
        val paid = DiamondRules.spend(gameState, speedUpCost(pet, now)) ?: return null
        return paid.replace(pet.copy(growsAt = now))
    }

    /**
     * Especie adulta en la que se convierte un polluelo de [biome] que ha comido [meals], entre las
     * de [unlocked]. Si de su bioma no hay ninguna desbloqueada (no pasa: cada bioma tiene alguna
     * inicial), entre todas las de su bioma.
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
     * El polluelo crece: nueva especie (la destinada si nació de una pareja o de un huevo elegido; si
     * no, la que decide su comida, entre las de [unlocked]) y sus rasgos de nivel 0 o, si es de cría, la herencia de
     * sus padres (InheritanceRules.inherit). Conserva nombre, estado, bioma y la rareza con la que nació.
     */
    fun grow(pet: PetEntity, random: Random, unlocked: Set<PetSpecies> = PetSpecies.adults.toSet()): PetEntity {
        val adult = pet.destinedSpecies ?: adultFor(pet.biome, pet.meals, random, unlocked)
        val grown = pet.copy(species = adult, meals = emptyMap(), destinedSpecies = null, growsAt = null, parents = emptyList())
        val own = PetProgressionEntity.forSpecies(adult, grown.tier)
        if (!pet.isBredChild) return grown.copy(progression = own)
        return grown.copy(
            progression = InheritanceRules.inherit(own, pet.parents),
            bond = maxOf(pet.bond, pet.parents.maxOf { it.bond }),
            decoyRecord = maxOf(pet.decoyRecord, pet.parents.maxOf { it.decoyRecord }),
        )
    }
}
