package com.petbattle.shared_features.pet_skills.domain.entities

/**
 * Lógica propia de una habilidad en el duelo: la de las especiales (quinta columna de la
 * cuadrícula, una distinta por elemento) y la de las columnas 3 y 4 de oscuridad y luz. Solo
 * datos; el duelo (DuelGame) la interpreta. En defensa todavía se comportan como las demás
 * habilidades equipables (partícula propia y efecto básico del elemento).
 */
sealed interface SpecialSkillEntity

/**
 * Purgatorio (fuego): cada ataque, si no tiene ya uno, crea una llama que rebota por los bordes
 * a [speedFactor] de la velocidad del pájaro durante [seconds]. Al tocar al rival le aplica la
 * quemadura del fuego, como mucho una vez cada [hitCooldown] segundos.
 */
data class PurgatorySkill(
    val speedFactor: Double = 0.5,
    val seconds: Double = 15.0,
    val hitCooldown: Double = 0.5,
) : SpecialSkillEntity

/**
 * Toque helado (agua): [bolts] virotes de hielo giran alrededor del pájaro. El que toca al rival
 * le hace daño y lo congela (no se mueve ni ataca) [freezeSeconds], más [freezePerStack] por
 * cada toque que ya llevara acumulado, hasta [maxFreezeSeconds]. El virote gastado vuelve con
 * el siguiente ataque.
 */
data class FrostTouchSkill(
    val bolts: Int = 2,
    val freezeSeconds: Double = 0.6,
    val freezePerStack: Double = 0.3,
    val maxFreezeSeconds: Double = 3.0,
) : SpecialSkillEntity

/**
 * Lluvia de meteoros (tierra): cada ataque, si no está ya activa, la activa durante [seconds].
 * Mientras dura, caen meteoritos en puntos al azar de la pantalla a [rateMultiplier] veces la
 * velocidad de ataque del pájaro; dañan al rival si caen cerca de él.
 */
data class MeteorShowerSkill(
    val rateMultiplier: Double = 3.0,
    val seconds: Double = 8.0,
) : SpecialSkillEntity

/**
 * Relámpago en cadena (aire): un proyectil que no desaparece en el borde, sino que rebota hasta
 * [bounces] veces. Cada rebote deja un nodo y un rayo entre él y el nodo anterior durante
 * [lineSeconds]. El proyectil y cada rayo hacen daño al rival y lo paralizan [stunSeconds].
 */
data class ChainLightningSkill(
    val bounces: Int = 3,
    val stunSeconds: Double = 0.2,
    val lineSeconds: Double = 0.6,
) : SpecialSkillEntity

// --- Oscuridad: roba confianza (la probabilidad de acertar) --------------------------------

/**
 * Drenar (oscuridad, defensiva): un halo de oscuridad alrededor del pájaro. Cuando el rival lo
 * toca (como mucho una vez por intervalo de ataque) le hace daño y le roba [confidenceSteal]
 * puntos de confianza, que pasan al pájaro; lo que no le quepa por estar al 100 % se convierte
 * en daño extra para siempre: [damagePerExtraPoint] (fracción) por punto. Sus ataques no
 * disparan: el halo es su ataque.
 */
data class DrainAuraSkill(
    val confidenceSteal: Double = 6.0,
    val damagePerExtraPoint: Double = 0.01,
) : SpecialSkillEntity

/**
 * Tinieblas (oscuridad, en área): cada ataque cubre de tinieblas la zona donde está el rival
 * durante [seconds]. Mientras el rival está dentro pierde [confidencePerSecond] puntos de
 * confianza por segundo para siempre (y un poco de vida, ver DuelBalance).
 */
data class ShadowZoneSkill(
    val seconds: Double = 4.0,
    val confidencePerSecond: Double = 4.0,
) : SpecialSkillEntity

/**
 * Clonación oscura (oscuridad, especial): cada ataque, si no tiene ya una, crea una copia negra
 * del pájaro que rebota por los bordes a [speedFactor] de su velocidad durante [seconds] como
 * máximo. Desaparece al golpear al rival: le hace daño y le roba confianza como Drenar
 * ([confidenceSteal], y lo que sobre del 100 %, daño extra: [damagePerExtraPoint] por punto).
 */
data class DarkCloneSkill(
    val seconds: Double = 15.0,
    val speedFactor: Double = 1.0,
    val confidenceSteal: Double = 6.0,
    val damagePerExtraPoint: Double = 0.01,
) : SpecialSkillEntity

// --- Luz: roba velocidad de ataque ---------------------------------------------------------

/**
 * Aura sagrada (luz, defensiva): un halo de luz alrededor del pájaro. Cuando el rival lo toca
 * (como mucho una vez por intervalo de ataque) le hace daño y le roba [attackSpeedSteal]
 * (fracción de su velocidad de ataque inicial), que pasa al pájaro; lo que no le quepa por
 * estar a su velocidad máxima le cura [healPerExtraPercent] de vida por cada 1 % sobrante. Sus
 * ataques no disparan: el halo es su ataque.
 */
data class SacredAuraSkill(
    val attackSpeedSteal: Double = 0.05,
    val healPerExtraPercent: Double = 1.0,
) : SpecialSkillEntity

/**
 * Juicio (luz, en área): cada ataque marca con un círculo de luz la zona donde está el rival
 * durante [seconds]. Mientras el rival está dentro pierde [attackSpeedPerSecond] (fracción de
 * su velocidad de ataque inicial) por segundo para siempre (y un poco de vida, ver DuelBalance).
 */
data class JudgmentZoneSkill(
    val seconds: Double = 4.0,
    val attackSpeedPerSecond: Double = 0.04,
) : SpecialSkillEntity

/**
 * Prisma (luz, especial): un ataque, si no tiene ya uno, levanta un prisma a su alrededor
 * durante [seconds] como máximo, que devuelve al rival hasta [reflections] proyectiles normales
 * (los disparos; no las especiales). Mientras el prisma está en pie, sus ataques son disparos
 * normales con el efecto de la luz. Solo un prisma a la vez.
 */
data class PrismSkill(
    val seconds: Double = 15.0,
    val reflections: Int = 3,
) : SpecialSkillEntity
