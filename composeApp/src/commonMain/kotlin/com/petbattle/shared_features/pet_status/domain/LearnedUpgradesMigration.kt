package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.learnedOf
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Las partidas de cuando las mejoras aprendidas se activaban con puntos de habilidad pasan a las de ahora: aprendida,
 * funciona siempre, y en las activas 1, 2 y 3 solo se puede saber una de cada rango (SkillUpgrades.blockedBy).
 * - Se quedan las que llevaban su punto y, después, las demás aprendidas que quepan; las heredadas de una cría, todas.
 * - Por cada una que ya no cabe (también la que se estuviera entrenando) vuelve a la bolsa la **pluma** que costó.
 *
 * Una partida ya puesta al día no cambia.
 */
object LearnedUpgradesMigration {
    fun migrate(gameState: GameStateEntity): GameStateEntity {
        var state = gameState
        for (pet in gameState.pets) state = migrate(state, pet)
        return state
    }

    private fun migrate(gameState: GameStateEntity, pet: PetEntity): GameStateEntity {
        val mode = GameMode.normal
        val p = pet.progression
        var state = gameState
        fun refund(skillId: String, count: Int) {
            val feather = PetSkillsCatalog.combatSkill(skillId)?.let(FeatherRules::featherFor) ?: return
            repeat(count) { state = FeatherRules.add(state, feather) }
        }
        val learned = (p.upgrades.keys + p.learnedUpgrades.keys).mapNotNull { id ->
            val skill = PetSkillsCatalog.combatSkill(id) ?: return@mapNotNull null
            // Primero, las que llevaban su punto.
            val known = (p.upgrades[id].orEmpty() + p.learnedUpgrades[id].orEmpty()).distinct()
            val kept = SkillUpgrades.assignable(skill, known, pet.inheritedFor(mode, id))
            refund(id, known.size - kept.size)
            (id to kept).takeIf { kept.isNotEmpty() }
        }.toMap()
        val next = pet.copy(progression = p.copy(upgrades = emptyMap(), learnedUpgrades = learned))
        // La que entrena, si ya no la puede aprender, se deja y devuelve su pluma.
        val training = pet.training?.takeIf { t ->
            val skill = PetSkillsCatalog.combatSkill(t.skillId)
            val fits = t.mode != mode || skill == null ||
                t.upgrade in SkillUpgrades.learnable(skill, next.progression.learnedOf(mode, t.skillId), pet.inheritedFor(mode, t.skillId))
            if (!fits) refund(t.skillId, 1)
            fits
        }
        return state.replace(next.copy(training = training))
    }
}
