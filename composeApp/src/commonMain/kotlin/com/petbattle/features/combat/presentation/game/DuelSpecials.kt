package com.petbattle.features.combat.presentation.game

import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import kotlin.math.atan2

// Lo que dejan en la arena las habilidades especiales (activas de nivel 6 de la cuadrícula). Sus reglas
// están en DuelGame; aquí solo su estado.

/** Por qué está paralizado un pájaro (cambia cómo se dibuja). */
/** Por qué está paralizado: electrocutado (electricidad) o congelado (Círculo polar). */
enum class DuelParalysis { Shocked, Frozen }

/**
 * Purgatorio: llamas que rebotan por la arena en la dirección ([dirX], [dirY]) a una fracción
 * de la velocidad de su dueño. No se apagan solas.
 */
class DuelPurgatory(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    var x: Double,
    var y: Double,
    var dirX: Double,
    var dirY: Double,
    /** Tamaño sobre el normal (mejora de Tamaño): radio de contacto y dibujo. */
    val size: Double = 1.0,
) {
    var age = 0.0

    /** Segundos hasta que puede volver a quemar al rival. */
    var hitCooldown = 0.0
}

/**
 * Zona de fuego del Láser de calor en ([x], [y]) (donde chocó con el borde): arde [left] segundos.
 * [cooldowns]: lo que le falta a cada enemigo para que vuelva a quemarle.
 */
class DuelFireZone(val owner: DuelSide, val skill: PetSkillEntity, val x: Double, val y: Double, var left: Double) {
    var age = 0.0
    val cooldowns = mutableMapOf<DuelFlyer, Double>()
}

/**
 * Bruma de la mejora de Bruma (SkillUpgrade.mist) de [owner]: una niebla en ([x], [y]) que dura
 * todo el combate y frena a los enemigos que están dentro (ver DuelGame.updateMists). [dark]: la
 * Bruma oscura (de la oscuridad), que solo cambia de aspecto.
 */
class DuelMist(val owner: DuelSide, val x: Double, val y: Double, val dark: Boolean) {
    var age = 0.0
}

/** Toque helado: un virote que gira alrededor de su dueño, a [angle] radianes. */
class DuelIceBolt(val owner: DuelSide, val skill: PetSkillEntity, var angle: Double, val size: Double = 1.0) {
    var x = 0.0
    var y = 0.0
}

/** Lluvia de meteoros: un meteorito que cae sobre ([x], [y]); golpea al terminar de caer. */
class DuelMeteor(val owner: DuelSide, val skill: PetSkillEntity, val x: Double, val y: Double, val size: Double = 1.0) {
    var age = 0.0
}

/**
 * Relámpago en cadena: el orbe que rebota. [nodes] son los puntos donde ha rebotado, en orden;
 * [bouncesLeft], los rebotes que le quedan.
 */
class DuelChainBolt(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    var x: Double,
    var y: Double,
    var vx: Double,
    var vy: Double,
    var bouncesLeft: Int,
    /** Tamaño sobre el normal (mejora de Tamaño): el orbe y los rayos golpean más ancho. */
    val size: Double = 1.0,
) {
    var age = 0.0
    val nodes = mutableListOf<Pair<Double, Double>>()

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
    val size: Double = 1.0,
) {
    var age = 0.0

    /** Ya ha tocado al rival (cada rayo golpea una sola vez). */
    var hasHit = false
}

/**
 * Espectro: la copia negra de su dueño, que rebota por la arena en la dirección ([dirX], [dirY])
 * hasta que toca al rival.
 */
class DuelClone(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    var x: Double,
    var y: Double,
    var dirX: Double,
    var dirY: Double,
    /** Tamaño sobre el normal (la oscuridad crece, ver DuelGame.darkGrowth): dibujo y alcance del golpe. */
    val size: Double = 1.0,
) {
    var age = 0.0

    /** Segundos hasta que lanza la otra habilidad de su dueño (ver DuelGame.updateClones). */
    var castIn = DuelBalance.CLONE_FIRST_CAST_SECONDS
}

/**
 * Golpe en área (activas de nivel 5 y Juicio): se ve el aro donde caerá y, al cabo de
 * DuelBalance.areaDelaySeconds (el ciclón, al instante), golpea al rival si está dentro del
 * círculo de ([x], [y]). Algunas golpean dos veces (DuelBalance.areaSecondHitSeconds): la réplica
 * de la Torre de fuego y la Tormenta eléctrica y el segundo golpe del Anillo de hielo.
 */
class DuelBlast(val owner: DuelSide, val skill: PetSkillEntity, val x: Double, val y: Double, val size: Double = 1.0) {
    var age = 0.0

    /** Golpes que ya ha dado (0 antes de caer). */
    var hits = 0

    /** [age] en el momento del primer golpe. */
    var firstHitAge = 0.0

    /** Parásito: cayó sin alcanzar a nadie y sigue en la zona esperando a un enemigo. */
    var lingering = false

    /** Lanzado con el crítico de la Pesadilla: si golpea, es crítico. */
    var critical = false
}

/** Tornado: atrae al rival hacia ([x], [y]) durante [life] segundos. */
class DuelTornado(val owner: DuelSide, val skill: PetSkillEntity, val x: Double, val y: Double, val life: Double, val size: Double = 1.0) {
    var age = 0.0
    val done get() = age >= life
}
