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
 * Modos de combate que se eligen al entrar:
 * - [Normal] ("Combate normal"): tu mascota con sus stats de ahora; rival al azar.
 * - [BasicsOnly] ("Entrenamiento básico"): solo las automáticas (columnas 0 a 3), sin habilidad
 *   al tocar (4 y 5) en ninguno de los dos; tu mascota con los stats al máximo y eliges la del rival.
 * - [Test] ("Entrenamiento completo"): tu mascota con los stats al máximo y eliges las dos del rival.
 * En los dos entrenamientos, el rival se dibuja con el modelo de referencia (tu mascota, con el suyo).
 */
enum class DuelMode {
    Normal, BasicsOnly, Test;

    /** Tu mascota lucha con la vida y los stats al máximo. */
    val maxStats: Boolean get() = this != Normal

    /** Se eligen las habilidades del rival. */
    val pickRivalSkills: Boolean get() = this != Normal

    /** Hay habilidad al tocar (columnas 4 y 5). */
    val manualSkills: Boolean get() = this != BasicsOnly
}

/**
 * Uno de los dos pájaros de un duelo, tal como sale al combate: quién es, sus dos habilidades
 * ([autoSkill], que se lanza sola cada vez que se recarga, y [manualSkill], que se lanza al tocar
 * la pantalla o, en el rival, cuando decide su IA), sus stats de combate y con cuánta vida
 * empieza ([health], su satisfacción global). [element] decide la partícula de las que no
 * tienen hoja propia (las básicas).
 */
data class DuelFighter(
    val name: String,
    val species: PetSpecies,
    val level: Int,
    val autoSkill: PetSkillEntity,
    val manualSkill: PetSkillEntity?,
    val element: PetElement,
    val stats: PetCombatStats,
    val health: Double,
) {
    /** Sus habilidades: la automática y, si tiene, la manual. */
    val skills: List<PetSkillEntity> get() = listOfNotNull(autoSkill, manualSkill)
}

/**
 * Cómo se preparan los dos pájaros de un duelo:
 *
 * - **Tu mascota** lucha con sus stats de ahora (con lo que le resten sus necesidades), con sus
 *   dos huecos (la automática equipada o la básica de su elemento, y la manual si tiene) y con
 *   tanta vida como su satisfacción global.
 * - En los **entrenamientos** ([player] con `testMode`), tu mascota sale como si tuviera todas sus
 *   necesidades al máximo: vida 100 y stats completos (los de su nivel), igual que el rival. No
 *   cambia la partida guardada.
 * - En los entrenamientos el jugador puede elegir también las dos habilidades del rival
 *   ([opponent] con `skills`), de cualquier elemento.
 * - **El rival** es un pájaro de una especie al azar de [opponentSpecies], del mismo nivel, con
 *   todas sus necesidades al máximo (vida llena, stats completos) y, como tus huecos, una
 *   automática al azar de las columnas 0 a 3 y una manual al azar de la 4 y la 5, las dos de una
 *   misma fila (elemento) de la cuadrícula, sea el elemento que sea.
 */
object DuelSetup {
    /** Especies con las que puede tocar el rival: las adultas (todas tienen su hoja de frames). */
    val opponentSpecies: List<PetSpecies> get() = PetSpecies.adults

    fun player(pet: PetEntity, gameState: GameStateEntity, testMode: Boolean = false): DuelFighter {
        if (testMode) {
            val maxed = withMaxNeeds(pet)
            return player(maxed, gameState).copy(
                stats = PetCombatStatsRules.statsFor(maxed, PetNeedsBalance.MAX_STAT),
                health = DuelBalance.MAX_HEALTH,
            )
        }
        val social = PetDerivedNeeds.socialization(pet, gameState)
        return DuelFighter(
            name = pet.name,
            species = pet.species,
            level = pet.progression.level,
            autoSkill = PetSkillsCatalog.autoSkillFor(pet.progression),
            manualSkill = PetSkillsCatalog.manualSkillFor(pet.progression),
            element = pet.progression.element,
            stats = PetCombatStatsRules.statsFor(pet, social),
            health = PetDerivedNeeds.satisfaction(pet, gameState).coerceIn(0.0, DuelBalance.MAX_HEALTH),
        )
    }

    /**
     * Un rival para [pet]; [nameOf] da el nombre visible de su especie. [skills] fija sus dos
     * habilidades (automática, manual), de cualquier elemento: lo elige el jugador en el modo de
     * prueba; si es null, salen al azar (las dos de una misma fila).
     */
    fun opponent(
        pet: PetEntity,
        nameOf: (PetSpecies) -> String,
        random: Random = Random.Default,
        skills: Pair<PetSkillEntity, PetSkillEntity?>? = null,
    ): DuelFighter {
        val species = opponentSpecies.random(random)
        val (auto, manual) = skills ?: randomOpponentSkills(random)
        val max = PetNeedsBalance.MAX_STAT
        // Un pájaro del mismo nivel y con todas las necesidades al máximo.
        val rival = PetEntity.newborn(nameOf(species), species, now = 0L, id = "duel-rival").let {
            withMaxNeeds(it.copy(progression = it.progression.copy(level = pet.progression.level)))
        }
        return DuelFighter(
            name = rival.name,
            species = species,
            level = rival.progression.level,
            autoSkill = auto,
            manualSkill = manual,
            element = auto.element ?: species.element,
            stats = PetCombatStatsRules.statsFor(rival, max),
            health = DuelBalance.MAX_HEALTH,
        )
    }

    /** Dos habilidades al azar para el rival: una automática y una manual de una misma fila. */
    fun randomOpponentSkills(random: Random = Random.Default): Pair<PetSkillEntity, PetSkillEntity> {
        val row = PetSkillsCatalog.combatGrid.random(random)
        val auto = row.filter { PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.AUTO_SLOT }.random(random)
        val manual = row.filter { PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.MANUAL_SLOT }.random(random)
        return auto to manual
    }

    /** [pet] con todas sus necesidades al máximo y despierto (para el rival y los entrenamientos). */
    private fun withMaxNeeds(pet: PetEntity): PetEntity {
        val max = PetNeedsBalance.MAX_STAT
        return pet.copy(
            needs = pet.needs.copy(
                satiety = max, energy = max, happiness = max, hygiene = max,
                digestion = max, beakAndClaws = max, plumage = max, isSleeping = false,
            ),
        )
    }
}
