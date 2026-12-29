package com.petbattle.features.combat.presentation.game

import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.ZoneKind
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import kotlin.math.atan2

// Lo que dejan en la arena las habilidades especiales (activas de nivel 6 de la cuadrícula). Sus reglas
// están en DuelGame; aquí solo su estado.

/** Por qué está paralizado un pájaro (cambia cómo se dibuja). */
/** Por qué está paralizado: electrocutado (electricidad), congelado (Círculo polar) o de piedra (Petrificación, del Círculo de runas). */
enum class DuelParalysis { Shocked, Frozen, Petrified }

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

/**
 * Zona que deja la Réplica de la activa 5 [skill] de [owner] (SkillUpgrades.zoneOf) para todo el combate, del tamaño del
 * área (se pinta con la fila especial de su hoja). Lo que hace depende de [kind] (ver DuelGame.updateZones); las de tipo Bruma son [DuelMist].
 */
class DuelZone(val owner: DuelSide, val skill: PetSkillEntity, val kind: ZoneKind, val x: Double, val y: Double, val radius: Double) {
    var age = 0.0
}

/**
 * Enemigo marcado por [skill] (mejora Marcar) de [owner]: cuando [left] llega a 0, la habilidad se vuelve a lanzar
 * donde esté [target], sin hacerle nada a él.
 */
class DuelMark(val owner: DuelSide, val skill: PetSkillEntity, val target: DuelFlyer) {
    var left = SkillUpgrades.MARK_SECONDS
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
 * Pájaro oscuro: rebota por los bordes en la dirección ([dirX], [dirY]) hasta que toca a un enemigo. Sale de un
 * enemigo con la marca de oscuridad ([from]) al golpearlo con otra habilidad de oscuridad (y durante
 * DuelBalance.DARK_BIRD_GRACE_SECONDS no puede tocarlo) o del Ejército espectral ([from] null). [size] es su
 * tamaño (dibujo y alcance) sobre el de un pájaro y [damage], lo que multiplican su daño las mejoras. Ver
 * DuelGame.updateDarkBirds.
 */
class DuelDarkBird(
    val owner: DuelSide,
    /** La habilidad de oscuridad que lo ha soltado: su hoja pinta su halo (fila especial) y su golpe. */
    val skill: PetSkillEntity,
    val from: DuelFlyer?,
    var x: Double,
    var y: Double,
    var dirX: Double,
    var dirY: Double,
    val size: Double = DuelBalance.DARK_BIRD_SIZE,
    val damage: Double = 1.0,
) {
    var age = 0.0

    /** Recién salido: aún no puede golpear a [from]. */
    val inGrace get() = from != null && age < DuelBalance.DARK_BIRD_GRACE_SECONDS
}

/**
 * Ejército espectral de [caster]: le quedan [left] pájaros oscuros por soltar, uno cada [interval] segundos (el
 * primero, al lanzarlo), con el tamaño y el daño de sus mejoras. Ver DuelGame.updateArmies.
 */
class DuelSpectralArmy(
    val caster: DuelFlyer,
    /** El Ejército espectral: sus pájaros oscuros son de él (su hoja pinta su halo y su golpe). */
    val skill: PetSkillEntity,
    var left: Int,
    val interval: Double,
    val size: Double,
    val damage: Double,
) {
    val owner get() = caster.side
    var nextIn = 0.0
}

/**
 * Golpe en área (activas de nivel 5 y Juicio): se ve el aro donde caerá y, al cabo de
 * DuelBalance.areaDelaySeconds (las mariposas, al instante), golpea al rival si está dentro del
 * círculo de ([x], [y]). Algunas golpean dos veces (DuelBalance.areaSecondHitSeconds): la réplica
 * de la Torre de fuego y la Tormenta eléctrica y el segundo golpe del Anillo de hielo.
 *
 * [spared]: en el segundo lanzamiento de Marcar, el enemigo marcado, al que no le hace nada.
 */
class DuelBlast(
    val owner: DuelSide, val skill: PetSkillEntity, val x: Double, val y: Double, val size: Double = 1.0, val spared: DuelFlyer? = null,
) {
    var age = 0.0

    /** Si es el remolino de las Mariposas (activa 5 de aire): se queda y golpea varias veces. */
    val isButterflies = skill.range == SkillRange.area && skill.element == PetElement.air

    /** Golpes que ya ha dado (0 antes de caer). */
    var hits = 0

    /** [age] en el momento del primer golpe. */
    var firstHitAge = 0.0

    /** Si es el Círculo de runas (activa 5 de tierra): se queda en pie y no deja pasar (ver DuelGame.updateRunes). */
    val isRunes = skill.range == SkillRange.area && skill.element == PetElement.earth

    /** Círculo de runas: los enemigos que han quedado dentro. */
    val trapped = mutableSetOf<DuelFlyer>()

    /** A quién ha alcanzado ya: cada uno queda marcado una vez, y el que choca con las runas desde fuera, solo se hiere una. */
    val reached = mutableSetOf<DuelFlyer>()

    /** Si es un lanzamiento de verdad: ni una réplica ni el de Marcar. Solo estos dejan zona, marcan y descuentan recarga. */
    val original = spared == null && skill.power >= 1.0 && skill.scale >= 1.0

    /** Lanzado con el crítico de la Pesadilla: si golpea, es crítico. */
    var critical = false
}

/** Tornado: atrae al rival hacia ([x], [y]) durante [life] segundos. */
class DuelTornado(val owner: DuelSide, val skill: PetSkillEntity, val x: Double, val y: Double, val life: Double, val size: Double = 1.0) {
    var age = 0.0
    val done get() = age >= life
}
