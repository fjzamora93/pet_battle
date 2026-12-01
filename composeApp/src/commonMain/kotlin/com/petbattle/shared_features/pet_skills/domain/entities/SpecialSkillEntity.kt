package com.petbattle.shared_features.pet_skills.domain.entities

/**
 * Lógica propia de una habilidad en el duelo: la de las especiales (quinta columna de la
 * cuadrícula, una distinta por elemento), Piel de piedra, Drenar, Aura sagrada y Juicio. Solo
 * datos; el duelo (DuelGame) la interpreta. En defensa todavía se comportan como las demás
 * habilidades equipables (partícula propia y efecto básico del elemento).
 */
sealed interface SpecialSkillEntity

/**
 * Purgatorio (fuego): cada vez que se lanza crea unas llamas que rebotan por los bordes a
 * [speedFactor] de la velocidad del pájaro. No hay límite de llamas y no desaparecen (salvo que
 * las rompa un proyectil de luz). Al tocar al rival le aplican la quemadura del fuego, como
 * mucho una vez cada [hitCooldown] segundos.
 */
data class PurgatorySkill(
    val speedFactor: Double = 0.5,
    val hitCooldown: Double = 0.5,
) : SpecialSkillEntity

/**
 * Toque helado (agua), habilidad pasiva: [bolts] virotes de hielo giran siempre alrededor del
 * pájaro. El que toca al rival le hace un golpe con el efecto del agua y se gasta. Al lanzarla,
 * los virotes que giran salen disparados hacia el punto tocado. Cada virote que falta (gastado o
 * disparado) vuelve a aparecer al cabo de la recarga de la habilidad.
 */
data class FrostTouchSkill(
    val bolts: Int = 2,
) : SpecialSkillEntity

/**
 * Lluvia de meteoros (tierra): al lanzarla, si no está ya activa, la activa durante [seconds].
 * Mientras dura, cae un meteorito en un punto al azar de la arena cada [everySeconds] (con la
 * velocidad de ataque al máximo; más lento si es más lenta); dañan al rival si caen cerca de él.
 */
data class MeteorShowerSkill(
    val seconds: Double = 5.0,
    val everySeconds: Double = 0.5,
) : SpecialSkillEntity

/**
 * Piel de piedra (tierra, defensiva): un halo de piedra alrededor del pájaro que no hace daño.
 * Mientras está encendido el pájaro no recibe daño; el primer golpe del rival no le hace nada,
 * pero rompe la piel (se apaga durante su recarga).
 */
data object StoneSkinSkill : SpecialSkillEntity

/**
 * Tornado (aire, especial): al lanzarlo desata un tornado en el punto tocado durante [seconds]
 * que atrae hacia su centro al rival que esté a menos de [radiusFraction] lados, a
 * [pullSpeed] unidades por segundo. No hace daño.
 */
data class TornadoSkill(
    val seconds: Double = 4.0,
    val radiusFraction: Double = 1.2,
    val pullSpeed: Double = 160.0,
) : SpecialSkillEntity

/**
 * Relámpago en cadena (electricidad): un proyectil que no desaparece en el borde, sino que rebota hasta
 * [bounces] veces. En cada rebote deja un nodo y enciende durante [lineSeconds] la cadena entera
 * de rayos: del pájaro al primer nodo y de cada nodo al siguiente. El proyectil y cada rayo
 * hacen daño al rival y lo paralizan [stunSeconds].
 */
data class ChainLightningSkill(
    val bounces: Int = 3,
    val stunSeconds: Double = 0.2,
    val lineSeconds: Double = 0.6,
) : SpecialSkillEntity

// --- Sangre: robo de vida ------------------------------------------------------------------

/**
 * Amarre (sangre, defensiva): un halo de sangre alrededor del pájaro. Mientras está encendido,
 * cada ataque del rival que le alcanza le hace todo su daño, pero devuelve [reflectFraction] de
 * ese daño al que lo lanzó (sin robo de vida). Recibir ataques no lo apaga; tocar al rival sí:
 * entonces le hace un golpe con el robo de vida normal y se apaga durante su recarga.
 */
data class BindAuraSkill(
    val reflectFraction: Double = 0.5,
) : SpecialSkillEntity

/**
 * Vampirismo (sangre, especial): como el Toque helado, [bolts] virotes de sangre giran siempre
 * alrededor del pájaro y, al lanzarla, salen disparados hacia el punto tocado. El virote que
 * golpea hace daño y aplica el robo de vida; además, mientras el rival siga a menos de
 * [rangeFraction] lados del pájaro, el robo no se agota (sigue succionando): los segundos del
 * robo solo empiezan a contar cuando sale de ese círculo. Cada virote lanzado que acierta agranda
 * el círculo durante el resto del combate (DuelBalance.VAMPIRISM_RANGE_PER_HIT).
 */
data class VampirismSkill(
    val bolts: Int = 2,
    val rangeFraction: Double = 1.6,
) : SpecialSkillEntity

/** Virotes que giran alrededor del pájaro (Toque helado y Vampirismo); null si no tiene. */
val SpecialSkillEntity?.orbitingBolts: Int?
    get() = when (this) {
        is FrostTouchSkill -> bolts
        is VampirismSkill -> bolts
        else -> null
    }

// --- Oscuridad: roba confianza (la probabilidad de acertar) --------------------------------

/**
 * Drenar (oscuridad, defensiva): un halo de oscuridad alrededor del pájaro. Cuando el rival lo
 * toca (y luego se apaga durante su recarga) le hace daño y le roba [confidenceSteal] puntos de
 * confianza, que pasan tal cual al pájaro. Sus ataques no disparan: el halo es su ataque.
 */
data class DrainAuraSkill(
    val confidenceSteal: Double = 5.0,
) : SpecialSkillEntity

/**
 * Espectro (oscuridad, especial): cada vez que se lanza crea una copia negra del pájaro que
 * rebota por los bordes a [speedFactor] de su velocidad, sin límite de copias. Cada una dura
 * hasta que golpea al rival: le hace daño y le roba [confidenceSteal] de confianza como Drenar.
 */
data class DarkCloneSkill(
    val speedFactor: Double = 1.0,
    val confidenceSteal: Double = 5.0,
) : SpecialSkillEntity

// --- Luz -----------------------------------------------------------------------------------

/**
 * Aura sagrada (luz, defensiva): un halo de luz alrededor del pájaro. Como los proyectiles de
 * luz, para los ataques del rival que le llegan (al segundo, se apaga). Al tocar al rival no le
 * hace daño: cura a su dueño lo que habría quitado el golpe, y se apaga durante su recarga.
 */
data object SacredAuraSkill : SpecialSkillEntity

/**
 * Juicio (luz, en área): golpe en área normal que, al caer, quita además los ataques del rival
 * que haya dentro del círculo.
 */
data object JudgmentSkill : SpecialSkillEntity

/**
 * Prisma (luz, especial): al lanzarlo levanta un prisma a su alrededor durante [seconds], que
 * devuelve al rival hasta [reflections] proyectiles normales (no los de las especiales). Cae al
 * acabar el tiempo o al gastar las devoluciones.
 */
data class PrismSkill(
    val reflections: Int = 3,
    val seconds: Double = 3.0,
) : SpecialSkillEntity
