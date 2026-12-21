package com.petbattle.shared_features.pet_status.domain.entities

import com.petbattle.shared_features.pet_food.domain.Food
import kotlinx.serialization.Serializable

/** Qué desea una mascota (ver WishRules). */
@Serializable
enum class WishKind {
    /** "¡Quiero pelear!": luchar un duelo, se gane o se pierda. Solo las adultas. */
    fight,

    /** "Quiero un compañero": está sola en su bioma; se cumple cuando deja de estarlo. */
    companion,

    /** Antojo especial: una comida concreta de su dieta, aunque no tenga hambre. */
    treat,
}

/** Un deseo de una mascota: [kind], hasta cuándo dura ([expiresAt], ms epoch) y, si es un antojo especial, la comida ([food]). */
@Serializable
data class PetWish(val kind: WishKind, val expiresAt: Long, val food: Food? = null)
