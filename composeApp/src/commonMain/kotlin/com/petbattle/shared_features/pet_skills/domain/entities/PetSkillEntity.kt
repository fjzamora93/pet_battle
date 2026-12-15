package com.petbattle.shared_features.pet_skills.domain.entities

import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.SkillRange

/**
 * Un poder especial que una mascota desbloquea al alcanzar [unlockLevel]. Qué mascotas pueden
 * aprenderlo lo decide PetSkillsCatalog. Se compara por [id].
 */
class PetSkillEntity(
    val id: String,
    val name: String,
    val description: String,
    val unlockLevel: Int,
    /** Lo que hace al enemigo al que golpea. */
    val effect: SkillEffectEntity = DirectDamageEffect,
    /** Elemento de las habilidades de combate de la cuadrícula (solo lo equipan las de ese elemento). */
    val element: PetElement? = null,
    /** Alcance (columna de la cuadrícula) de las habilidades de combate. */
    val range: SkillRange? = null,
    /** Lógica propia de las habilidades especiales (activas de nivel 6); null en las demás. */
    val special: SpecialSkillEntity? = null,
) {
    override fun equals(other: Any?) = other is PetSkillEntity && other.id == id
    override fun hashCode() = id.hashCode()
    override fun toString() = "PetSkillEntity($id)"
}
