package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import com.petbattle.shared_features.tutorial.domain.TutorialRules

/**
 * Cría. Dos adultos de la misma especie que viven en el mismo bioma y están **felices** (satisfacción global,
 * PetDerivedNeeds.satisfaction, por encima de [SATISFACTION_TO_BREED]) ponen **siempre** un huevo: como mucho uno al
 * día (fecha local) y no otro mientras tengan una cría sin crecer. No les frena el máximo de mascotas (GameRules.MAX_PETS).
 *
 * El huevo eclosiona a las [EGG_HATCH_MS] en un polluelo destinado a la especie de sus padres, con una estrella
 * más de rareza que el que más tenga de los dos ([childTier]): la de la especie es solo la mínima. Al crecer
 * hereda lo que sabían sus padres, y ellos se van (InheritanceRules, GrowthRules).
 *
 * Aquí eclosionan todos los huevos, también los comprados (GameRules.buyEgg); el polluelo empieza a crecer al nacer.
 */
object BreedingRules {
    const val SATISFACTION_TO_BREED = 90.0

    /** Lo que tarda en eclosionar el huevo de una pareja: como los comprados. */
    const val EGG_HATCH_MS = GameRules.EGG_INCUBATION_MS

    /** Prefijo de los nombres automáticos de los huevos ("Cría 1", "Cría 2"...). */
    private const val EGG_NAME_PREFIX = "Cría"

    /**
     * Un paso de la vida de la partida en [now]: eclosionan los huevos a los que les toca y las
     * parejas que pueden crían ([today] = día local). Devuelve la partida y lo ocurrido.
     */
    fun step(gameState: GameStateEntity, now: Long, today: Long): Pair<GameStateEntity, List<LifeEvent>> {
        val events = mutableListOf<LifeEvent>()
        var state = hatchDueEggs(gameState, now, events)
        state = breed(state, now, today, events)
        return state to events
    }

    /** La rareza de la cría de [a] y [b]: una estrella más que el que más tenga de los dos, sin pasar de SpeciesRarity.MAX. */
    fun childTier(a: PetEntity, b: PetEntity): Int = (maxOf(a.tier, b.tier) + 1).coerceAtMost(SpeciesRarity.MAX)

    private fun hatchDueEggs(gameState: GameStateEntity, now: Long, events: MutableList<LifeEvent>): GameStateEntity {
        // A ningún huevo le falta más de lo que tardan ahora (partidas de cuando tardaban más).
        val latest = now + EGG_HATCH_MS
        var state = if (gameState.pets.none { it.isEgg && it.hatchesAt!! > latest }) gameState
        else gameState.copy(pets = gameState.pets.map { if (it.isEgg && it.hatchesAt!! > latest) it.copy(hatchesAt = latest) else it })
        for (egg in gameState.pets.filter { it.isEgg && it.hatchesAt!! <= now }) {
            // Al eclosionar empieza a correr su tiempo de crecer (GrowthRules).
            val growsAt = now + GrowthRules.GROWTH_MS
            state = state.replace(egg.copy(hatchesAt = null, needs = PetNeedsEntity.initial(now), growsAt = growsAt))
            // Si nace en el bioma que se está viendo y no hay ninguna seleccionada, se selecciona.
            if (state.activeId == null && state.currentBiome == egg.biome) state = state.copy(activeId = egg.id)
            events += LifeEvent.Hatched(egg.name)
        }
        return state
    }

    private fun breed(gameState: GameStateEntity, now: Long, today: Long, events: MutableList<LifeEvent>): GameStateEntity {
        var state = gameState
        val pairs = gameState.pets.filter { canBreed(it, gameState, today) }
            .groupBy { it.biome to it.species }.values
            .flatMap { group -> group.sortedBy { it.id }.chunked(2).filter { it.size == 2 } }
        for ((a, b) in pairs) {
            state = state.replace(a.copy(lastBreedingDay = today)).replace(b.copy(lastBreedingDay = today))
            val name = nextEggName(state)
            val egg = PetEntity.egg(
                name = name, parents = a.species, biome = a.biome, now = now,
                hatchesAt = now + EGG_HATCH_MS, id = "egg-$now-${state.pets.size}",
            ).copy(parents = listOf(a, b).map(InheritanceRules::parentOf), bornTier = childTier(a, b), bornFromBreeding = true)
            state = state.copy(pets = state.pets + egg)
            events += LifeEvent.EggLaid(a.name to b.name, name)
        }
        return state
    }

    /**
     * Si [pet] puede criar hoy en cuanto tenga con quién: una adulta feliz que hoy no ha criado ni tiene una cría por
     * crecer. Los pájaros guiados del tutorial no crían: se irían antes de acabarlo.
     */
    fun canBreed(pet: PetEntity, gameState: GameStateEntity, today: Long): Boolean =
        !pet.isEgg && !pet.species.isChick && pet.lastBreedingDay != today &&
            gameState.pets.none { child -> child.parents.any { it.id == pet.id } } &&
            !TutorialRules.isGuided(gameState, pet) &&
            PetDerivedNeeds.satisfaction(pet, gameState) > SATISFACTION_TO_BREED

    /** El primer "Cría N" que no use ya otra mascota. */
    private fun nextEggName(gameState: GameStateEntity): String {
        var n = 1
        while (gameState.pets.any { it.name.equals("$EGG_NAME_PREFIX $n", ignoreCase = true) }) n++
        return "$EGG_NAME_PREFIX $n"
    }
}
