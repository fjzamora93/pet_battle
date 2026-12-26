package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.learnedFor
import com.petbattle.shared_features.pet_skills.domain.withLearned
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetParent

/**
 * La **herencia** de una cría. Al crecer se queda con lo mejor de sus dos padres:
 * - el **nivel** del que más tenga (con su experiencia);
 * - **todas** las habilidades y las mejoras que supieran entre los dos (también la que alguno estuviera entrenando), y
 *   las mejoras asignadas de los dos siguen asignadas, aunque sumen más que su nivel. Quedan apuntadas como **heredadas**
 *   (PetProgressionEntity.inheritedUpgrades): entre ellas no se bloquean (SkillUpgrades.blockedBy);
 * - los puntos de habilidad sin gastar del que más tenga;
 * - el vínculo y el récord del señuelo más altos, y las habilidades equipadas del de más nivel.
 *
 * En ese momento los dos padres se **van para siempre** ([leaveNest]).
 */
object InheritanceRules {
    /** Lo que [pet] deja en herencia ahora mismo: la mejora que esté entrenando cuenta como aprendida. */
    fun parentOf(pet: PetEntity): PetParent {
        val training = pet.training
        val progression = if (training == null) pet.progression else {
            val learned = pet.progression.learnedFor(training.mode)
            pet.progression.withLearned(training.mode, merge(learned, mapOf(training.skillId to listOf(training.upgrade))))
        }
        return PetParent(pet.id, pet.name, progression, pet.bond, pet.decoyRecord)
    }

    /** [own] (los rasgos de su especie) con la herencia de [parents]. */
    fun inherit(own: PetProgressionEntity, parents: List<PetParent>): PetProgressionEntity {
        if (parents.isEmpty()) return own
        // El de más nivel, primero: manda en lo que solo puede ser de uno.
        val all = parents.map { it.progression }.sortedWith(compareByDescending<PetProgressionEntity> { it.level }.thenByDescending { it.xp })
        val best = all.first()
        fun merged(of: (PetProgressionEntity) -> Map<String, List<SkillUpgrade>>) = all.map(of).reduce(::merge)
        val auto = all.firstNotNullOfOrNull { it.autoSkillId }
        val assigned = merged { it.upgrades }
        val learned = merged { it.learnedUpgrades }
        val testAssigned = merged { it.testUpgrades }
        val testLearned = merged { it.testLearnedUpgrades }
        return PetSkillsCatalog.withBasicEquipped(
            own.copy(
                level = best.level,
                xp = best.xp,
                skillPoints = all.maxOf { it.skillPoints },
                learnedSkillIds = all.flatMap { it.learnedSkillIds }.distinct(),
                upgrades = assigned,
                learnedUpgrades = learned,
                testUpgrades = testAssigned,
                testLearnedUpgrades = testLearned,
                inheritedUpgrades = merge(learned, assigned),
                testInheritedUpgrades = merge(testLearned, testAssigned),
                passiveSkillId = all.firstNotNullOfOrNull { it.passiveSkillId },
                autoSkillId = auto,
                manualSkillId = all.firstNotNullOfOrNull { p -> p.manualSkillId?.takeIf { it != auto } },
            ),
        )
    }

    /** Los padres de [child] con lo que saben ahora; el que ya no esté, con lo que sabía al irse. */
    fun parentsNow(gameState: GameStateEntity, child: PetEntity): List<PetParent> =
        child.parents.map { parent -> gameState.byId(parent.id)?.let(::parentOf) ?: parent }

    /**
     * [adult], que acaba de crecer con la herencia de [parents], sustituye a la cría en la partida y sus padres se
     * van para siempre. Si uno de ellos era la mascota seleccionada, pasa a serlo la cría (y se viaja a su bioma).
     */
    fun leaveNest(gameState: GameStateEntity, adult: PetEntity, parents: List<PetParent>): GameStateEntity {
        val gone = parents.map { it.id }.toSet()
        val next = gameState.replace(adult).let { it.copy(pets = it.pets.filter { pet -> pet.id !in gone }) }
        return if (gameState.activeId in gone) next.copy(activeId = adult.id, currentBiome = adult.biome) else next
    }

    /** La partida con lo que sabe [pet], que se libera, apuntado en las crías que tenga por crecer. */
    fun remember(gameState: GameStateEntity, pet: PetEntity): GameStateEntity {
        if (gameState.pets.none { child -> child.parents.any { it.id == pet.id } }) return gameState
        val heritage = parentOf(pet)
        return gameState.copy(
            pets = gameState.pets.map { child ->
                if (child.parents.none { it.id == pet.id }) child
                else child.copy(parents = child.parents.map { if (it.id == pet.id) heritage else it })
            },
        )
    }

    /**
     * [pet] con la marca de haber nacido de cría (PetEntity.bornFromBreeding) si es de una partida de antes de que la
     * hubiera: se reconoce por su rareza de nacimiento. No se sabe ya qué heredó: cuenta todo lo que sabe ahora.
     */
    fun markBred(pet: PetEntity): PetEntity {
        if (pet.bornFromBreeding || (pet.bornTier == 0 && !pet.isBredChild)) return pet
        val p = pet.progression
        return pet.copy(
            bornFromBreeding = true,
            progression = p.copy(
                inheritedUpgrades = merge(p.learnedUpgrades, p.upgrades),
                testInheritedUpgrades = merge(p.testLearnedUpgrades, p.testUpgrades),
            ),
        )
    }

    /** Las mejoras de [a] y las de [b], sin repetir. */
    private fun merge(a: Map<String, List<SkillUpgrade>>, b: Map<String, List<SkillUpgrade>>): Map<String, List<SkillUpgrade>> =
        (a.keys + b.keys).associateWith { id -> (a[id].orEmpty() + b[id].orEmpty()).distinct() }
}
