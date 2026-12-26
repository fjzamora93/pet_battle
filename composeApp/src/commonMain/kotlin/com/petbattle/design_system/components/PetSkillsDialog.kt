package com.petbattle.design_system.components

import androidx.compose.runtime.Composable
import com.petbattle.features.combat.presentation.duelSkillInfo
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * El libro de habilidades ([SkillsDialog]) de una mascota de la partida, con todo conectado a [controller]: equipar, el
 * árbol de mejoras, las plumas y los entrenamientos. [initialSelected]: la habilidad que sale tocada al abrir.
 */
@Composable
fun PetSkillsDialog(
    controller: PetController,
    gameState: GameStateEntity,
    pet: PetEntity,
    onDismiss: () -> Unit,
    initialSelected: PetSkillEntity? = null,
    initialTree: Boolean = false,
    lessonSkill: PetSkillEntity? = null,
    lessonUpgrade: PetSkillEntity? = null,
) {
    SkillsDialog(
        pet = pet,
        initialSelected = initialSelected,
        initialTree = initialTree,
        familySkills = GameRules.knownByAnyPet(gameState).takeIf { gameState.gameMode == GameMode.normal },
        lessonSkill = lessonSkill,
        lessonUpgrade = lessonUpgrade,
        onEquip = { skillId, slot -> controller.equipSkill(pet.id, skillId, slot) },
        onUnequip = { slot -> controller.unequipSlot(pet.id, slot) },
        manualUnlocked = GameRules.isManualSlotUnlocked(gameState),
        gameMode = gameState.gameMode,
        onUpgrade = { skillId, upgrade -> controller.upgradeSkill(pet.id, skillId, upgrade) },
        diamonds = gameState.diamonds,
        onFinishTraining = { controller.finishTrainingNow(pet.id) },
        onResetSkillPoints = { controller.resetSkillPoints(pet.id) },
        onRefundUpgrade = { skillId, upgrade -> controller.refundUpgrade(pet.id, skillId, upgrade) },
        feathers = gameState.feathers,
        onLearnUpgrade = { skillId, upgrade -> controller.learnUpgrade(pet.id, skillId, upgrade) },
        reset = SkillResetInfo.of(gameState, pet),
        onDismiss = onDismiss,
        // Con los números reales de la mascota (sus stats de combate y sus mejoras de ahora).
        info = { skill ->
            duelSkillInfo(skill, PetCombatStatsRules.statsFor(pet), pet.progression.upgradesFor(gameState.gameMode)[skill.id].orEmpty())
        },
    )
}
