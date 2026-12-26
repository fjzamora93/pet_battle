package com.petbattle.shared_features.pet_status.domain.entities

import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import kotlinx.serialization.Serializable

/**
 * Uno de los padres de un huevo o de un polluelo de cría: quién es y lo que le dejará en herencia al crecer
 * (InheritanceRules). Se apunta al poner el huevo; si al crecer la cría sigue en la partida, cuenta lo que sepa
 * entonces, y si se la liberó antes, lo que sabía al irse.
 */
@Serializable
data class PetParent(
    val id: String,
    val name: String,
    val progression: PetProgressionEntity,
    /** Sus puntos de vínculo (BondRules). */
    val bond: Double = 0.0,
    /** Su récord en el señuelo. */
    val decoyRecord: Int = 0,
)
