package com.petbattle.shared_features.pet_skills.domain

/**
 * En qué estado está una habilidad para **una mascota concreta** (PetSkillsCatalog.statusFor). Sale de dos preguntas:
 * si se ha **descubierto** (la conoce alguna de tus mascotas) y si esta mascota la **podrá usar** algún día
 * (PetSkillsCatalog.canEverUse: de su elemento, o de uno secundario sin pasar del tope de su rareza).
 * Que esté equipada o no va aparte: es el hueco que ocupa.
 */
enum class SkillStatus {
    /** No la conoce ninguna mascota, pero esta podrá aprenderla: un «?» con el color de su casilla. */
    undiscovered,

    /** No la conoce ninguna mascota y esta nunca podrá usarla: un «?» apagado. */
    undiscoveredDisabled,

    /** La conoce otra mascota; esta aún no, pero puede aprenderla: con un candado. */
    locked,

    /** Ya descubierta, pero esta mascota nunca podrá usarla: apagada, en gris. */
    disabled,

    /** La conoce esta mascota (o, en el modo de pruebas, es de las que podría usar): se puede equipar. */
    unlocked;

    /** Si aún no se enseña cuál es. */
    val isHidden: Boolean get() = this == undiscovered || this == undiscoveredDisabled

    /** Si esta mascota no podrá usarla nunca. */
    val isDisabled: Boolean get() = this == disabled || this == undiscoveredDisabled
}
