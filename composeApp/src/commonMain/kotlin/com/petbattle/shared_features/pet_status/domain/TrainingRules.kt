package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.learnedFor
import com.petbattle.shared_features.pet_skills.domain.withLearned
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * **Entrenamiento**: lo que tarda una mascota en **aprender** una mejora de habilidad que le enseña una
 * pluma de colección (FeatherRules.give). Dura [durationOf] (más cuanto más profunda en el árbol: 5 min
 * el centro, 30 min el rango 1, 2 h el 2, 6 h el 3 y 12 h el 4, en el que ahora no hay ninguna). Mientras entrena:
 * - **no puede combatir** (GameRules.canFight) ni jugar con el señuelo, ni aprender otra mejora (una a
 *   la vez por mascota; otras mascotas pueden entrenar a la vez); sí se la puede cuidar;
 * - con diamantes se puede terminar ya ([finishNow], DiamondRules.speedUpCost de lo que falta).
 * Al terminar ([step]), la mejora pasa a las **aprendidas** de su habilidad (en el modo en que se
 * empezó) y se avisa (LifeEvent.TrainingDone). Asignarle su punto de habilidad, o quitárselo, no lleva
 * tiempo (GameRules.upgradeSkill, GameRules.refundUpgrade).
 */
object TrainingRules {
    /** Lo que se tarda en entrenar una mejora de rango [rank] (0 = el centro del árbol). */
    fun durationOf(rank: Int): Long = when (rank) {
        0 -> 5L * 60_000
        1 -> 30L * 60_000
        2 -> 2L * 3_600_000
        3 -> 6L * 3_600_000
        else -> 12L * 3_600_000
    }

    /** Lo que se tarda en entrenar [upgrade] de [skill]. */
    fun durationOf(skill: PetSkillEntity, upgrade: SkillUpgrade): Long = durationOf(SkillUpgrades.rankOf(skill, upgrade))

    /** Lo que le falta a [pet] para terminar su entrenamiento en [now] (0 si no entrena). */
    fun remainingMs(pet: PetEntity, now: Long): Long = ((pet.training?.endsAt ?: now) - now).coerceAtLeast(0)

    /** Cuánto lleva del entrenamiento, de 0 a 1 (1 si no entrena). */
    fun progress(pet: PetEntity, now: Long): Float {
        val t = pet.training ?: return 1f
        val total = (t.endsAt - t.startedAt).coerceAtLeast(1)
        return ((now - t.startedAt).toFloat() / total).coerceIn(0f, 1f)
    }

    /** Diamantes que cuesta terminar ya el entrenamiento de [pet]. */
    fun speedUpCost(pet: PetEntity, now: Long) = DiamondRules.speedUpCost(remainingMs(pet, now))

    /** Termina los entrenamientos a los que ya les toca: la mejora pasa a las aprendidas de su habilidad. */
    fun step(gameState: GameStateEntity, now: Long): Pair<GameStateEntity, List<LifeEvent>> {
        var state = gameState
        val events = mutableListOf<LifeEvent>()
        for (pet in gameState.pets) {
            val t = pet.training?.takeIf { it.endsAt <= now } ?: continue
            val p = pet.progression
            val learned = p.learnedFor(t.mode)
            val known = learned[t.skillId].orEmpty()
            val next = if (t.upgrade in known) p else p.withLearned(t.mode, learned + (t.skillId to known + t.upgrade))
            state = state.replace(pet.copy(progression = next, training = null))
            events += LifeEvent.TrainingDone(pet.id, pet.name, t.skillId, t.upgrade)
        }
        return state to events
    }

    /**
     * Termina ya el entrenamiento de [petId] pagando en diamantes lo que falta ([speedUpCost]); la mejora
     * se aprende en el siguiente [step]. null si no entrena o no alcanzan los diamantes.
     */
    fun finishNow(gameState: GameStateEntity, petId: String, now: Long): GameStateEntity? {
        val pet = gameState.byId(petId)?.takeIf { it.isTraining } ?: return null
        val paid = DiamondRules.spend(gameState, speedUpCost(pet, now)) ?: return null
        return paid.replace(pet.copy(training = pet.training!!.copy(endsAt = now)))
    }
}
