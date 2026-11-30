package com.petbattle.features.combat.domain

import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * Uno de los dos pájaros de un duelo, tal como sale al combate: quién es, con qué habilidades
 * ataca ([skills], por turnos: cada ataque, la siguiente), sus stats de combate y con cuánta
 * vida empieza ([health], su satisfacción global). [element] decide la partícula de las que no
 * tienen hoja propia (las básicas).
 */
data class DuelFighter(
    val name: String,
    val species: PetSpecies,
    val level: Int,
    val skills: List<PetSkillEntity>,
    val element: PetElement,
    val stats: PetCombatStats,
    val health: Double,
)

/**
 * Cómo se preparan los dos pájaros de un duelo:
 *
 * - **Tu mascota** lucha con sus stats de ahora (con lo que le resten sus necesidades), con la
 *   habilidad que tenga equipada (o la básica de su elemento) y con tanta vida como su
 *   satisfacción global.
 * - **El rival** es un pájaro de una especie al azar de [opponentSpecies], del mismo nivel, con
 *   todas sus necesidades al máximo (vida llena, stats completos) y, como tus huecos,
 *   PetSkillsCatalog.MAX_EQUIPPED habilidades distintas al azar de una misma fila (elemento) de
 *   la cuadrícula, sea el elemento que sea.
 */
object DuelSetup {
    /** Especies con las que puede tocar el rival: las adultas (todas tienen su hoja de frames). */
    val opponentSpecies: List<PetSpecies> get() = PetSpecies.adults

    fun player(pet: PetEntity, gameState: GameStateEntity): DuelFighter {
        val social = PetDerivedNeeds.socialization(pet, gameState)
        return DuelFighter(
            name = pet.name,
            species = pet.species,
            level = pet.progression.level,
            skills = PetSkillsCatalog.attacksFor(pet.progression),
            element = pet.progression.element,
            stats = PetCombatStatsRules.statsFor(pet, social),
            health = PetDerivedNeeds.satisfaction(pet, gameState).coerceIn(0.0, DuelBalance.MAX_HEALTH),
        )
    }

    /** Un rival para [pet]; [nameOf] da el nombre visible de su especie. */
    fun opponent(pet: PetEntity, nameOf: (PetSpecies) -> String, random: Random = Random.Default): DuelFighter {
        val species = opponentSpecies.random(random)
        val skills = PetSkillsCatalog.combatGrid.random(random).shuffled(random).take(PetSkillsCatalog.MAX_EQUIPPED)
        val max = PetNeedsBalance.MAX_STAT
        // Un pájaro del mismo nivel y con todas las necesidades al máximo.
        val rival = PetEntity.newborn(nameOf(species), species, now = 0L, id = "duel-rival").let {
            it.copy(
                needs = it.needs.copy(
                    satiety = max, energy = max, happiness = max, hygiene = max,
                    digestion = max, beakAndClaws = max, plumage = max, isSleeping = false,
                ),
                progression = it.progression.copy(level = pet.progression.level),
            )
        }
        return DuelFighter(
            name = rival.name,
            species = species,
            level = rival.progression.level,
            skills = skills,
            element = skills.first().element ?: species.element,
            stats = PetCombatStatsRules.statsFor(rival, max),
            health = DuelBalance.MAX_HEALTH,
        )
    }
}
