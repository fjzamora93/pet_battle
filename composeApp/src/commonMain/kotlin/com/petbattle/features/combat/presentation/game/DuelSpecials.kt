package com.petbattle.features.combat.presentation.game

import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import kotlin.math.atan2

// Lo que dejan en la arena las habilidades especiales (columna 5 de la cuadrícula). Sus reglas
// están en DuelGame; aquí solo su estado.

/** Por qué está paralizado un pájaro (cambia cómo se dibuja). */
enum class DuelParalysis { Frozen, Shocked }

/**
 * Purgatorio: llamas que rebotan por la arena en la dirección ([dirX], [dirY]) a una fracción
 * de la velocidad de su dueño, durante [life] segundos.
 */
class DuelPurgatory(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    var x: Double,
    var y: Double,
    var dirX: Double,
    var dirY: Double,
    val life: Double,
) {
    var age = 0.0

    /** Segundos hasta que puede volver a quemar al rival. */
    var hitCooldown = 0.0
    val done get() = age >= life
}

/** Toque helado: un virote que gira alrededor de su dueño, a [angle] radianes. */
class DuelIceBolt(val owner: DuelSide, val skill: PetSkillEntity, var angle: Double) {
    var x = 0.0
    var y = 0.0
}

/** Lluvia de meteoros: un meteorito que cae sobre ([x], [y]); golpea al terminar de caer. */
class DuelMeteor(val owner: DuelSide, val skill: PetSkillEntity, val x: Double, val y: Double) {
    var age = 0.0
}

/**
 * Relámpago en cadena: el proyectil que rebota. [nodeX], [nodeY] es su último nodo (de donde
 * salió o donde rebotó por última vez); [bouncesLeft], los rebotes que le quedan.
 */
class DuelChainBolt(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    var x: Double,
    var y: Double,
    var vx: Double,
    var vy: Double,
    var bouncesLeft: Int,
) {
    var age = 0.0
    var nodeX = x
    var nodeY = y

    /** Ya ha tocado al rival (cada proyectil golpea una sola vez; los rayos, aparte). */
    var hasHit = false
    val angle get() = atan2(vy, vx)
}

/** Relámpago en cadena: el rayo entre dos nodos, que dura [life] segundos. */
class DuelChainLine(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    val x1: Double,
    val y1: Double,
    val x2: Double,
    val y2: Double,
    val life: Double,
) {
    var age = 0.0

    /** Ya ha tocado al rival (cada rayo golpea una sola vez). */
    var hasHit = false
}

/**
 * Tinieblas o Juicio: una zona circular en ([x], [y]) que dura [life] segundos y, mientras el
 * rival está dentro, le baja la confianza (oscuridad) o la velocidad de ataque (luz).
 */
class DuelZone(val owner: DuelSide, val skill: PetSkillEntity, val x: Double, val y: Double, val life: Double) {
    var age = 0.0
    val done get() = age >= life
}

/**
 * Clonación oscura: la copia negra de su dueño, que rebota por la arena en la dirección
 * ([dirX], [dirY]) durante [life] segundos como máximo.
 */
class DuelClone(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    var x: Double,
    var y: Double,
    var dirX: Double,
    var dirY: Double,
    val life: Double,
) {
    var age = 0.0
    val done get() = age >= life
}
