package com.petbattle.shared_features.pet_status.domain.entities

import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import kotlinx.serialization.Serializable

/**
 * Una mejora de habilidad que la mascota está **entrenando** (ver TrainingRules): la mejora
 * [upgrade] del árbol de la habilidad [skillId], de las mejoras del modo [mode] (las de la partida
 * normal y las del modo de pruebas van aparte). Empezó en [startedAt] y termina en [endsAt] (ms
 * epoch); mientras tanto la mascota no puede combatir.
 */
@Serializable
data class SkillTraining(
    val skillId: String,
    val upgrade: SkillUpgrade,
    val mode: GameMode,
    val startedAt: Long,
    val endsAt: Long,
)
