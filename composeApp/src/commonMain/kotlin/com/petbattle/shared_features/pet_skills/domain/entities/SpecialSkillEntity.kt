package com.petbattle.shared_features.pet_skills.domain.entities

/**
 * Lógica propia de una habilidad en el duelo: la de las especiales (quinta columna de la
 * cuadrícula, una distinta por elemento), Geomancia, Velo, Aura sagrada y Juicio. Solo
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
 * Geomancia (tierra, aura): al tocar al rival, golpe de tierra como la pasiva 1 (Piel de piedra).
 * Segundo efecto (cuando una placa toca un ataque enemigo): lo **bloquea** entero. Ver DuelGame.auraCatch.
 */
data object GeomancySkill : SpecialSkillEntity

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
 * Amarre (sangre, aura): al tocar al rival, golpe que roba vida como la pasiva 1 (Espinas).
 * Segundo efecto (cuando una placa toca un ataque enemigo): lo atrapa; [reflectFraction] de su
 * daño vuelve al que lo lanzó y el resto lo recibe su dueño al momento. Ver DuelGame.auraCatch.
 */
data class BindAuraSkill(
    val reflectFraction: Double = 0.5,
) : SpecialSkillEntity

/**
 * Vampirismo (sangre, especial): como el Toque helado, [bolts] virotes de sangre giran siempre
 * alrededor del pájaro y, al lanzarla, salen disparados hacia el punto tocado. El virote que
 * golpea hace daño y aplica el robo de vida; además, mientras el rival siga a menos de
 * [rangeFraction] lados del pájaro, el robo no se agota (sigue succionando): sus ticks solo
 * empiezan a gastarse cuando sale de ese círculo. Cada virote lanzado que acierta agranda
 * el círculo durante el resto del combate (DuelBalance.VAMPIRISM_RANGE_PER_HIT).
 */
data class VampirismSkill(
    val bolts: Int = 2,
    val rangeFraction: Double = 1.6,
) : SpecialSkillEntity

/**
 * Megalochispa (electricidad, largo alcance): el rayo va al revés que los demás disparos. Sale del
 * borde de la pantalla (donde acabaría un disparo recto hacia el blanco) y viaja hacia su dueño, a
 * la velocidad de un proyectil, siguiéndolo. Golpea con **todo su trazo** (del borde a la cabeza).
 * Golpear al rival o llegar a su dueño lo acaba, y solo entonces empieza su recarga. Sus rebotes
 * (mejoras) no son en el borde sino **en su dueño**: al llegar a él sale disparado hacia el rival,
 * y si al llegar al borde le quedan rebotes, vuelve hacia él.
 */
data object MegasparkSkill : SpecialSkillEntity

/** Virotes que giran alrededor del pájaro (Toque helado y Vampirismo); null si no tiene. */
val SpecialSkillEntity?.orbitingBolts: Int?
    get() = when (this) {
        is FrostTouchSkill -> bolts
        is VampirismSkill -> bolts
        else -> null
    }

// --- Oscuridad: roba confianza (la probabilidad de acertar) --------------------------------

/**
 * Velo (oscuridad, aura): al tocar al rival, golpe de oscuridad como la pasiva 1 (Penumbra).
 * Segundo efecto (cuando el anillo toca un ataque enemigo): no lo para, pero el anillo **estalla**
 * (golpe de oscuridad en área) y se apaga; cuando vuelve, es más grande. Ver DuelGame.auraCatch.
 */
data object VeilSkill : SpecialSkillEntity

/**
 * Espectro (oscuridad, especial): cada vez que se lanza crea una copia negra del pájaro que
 * rebota por los bordes a [speedFactor] de su velocidad, sin límite de copias. Cada una dura
 * hasta que golpea al rival: le hace daño y le roba [confidenceSteal] de confianza.
 */
data class DarkCloneSkill(
    val speedFactor: Double = 1.0,
    val confidenceSteal: Double = 5.0,
) : SpecialSkillEntity

// --- Luz -----------------------------------------------------------------------------------

/**
 * Aura sagrada (luz, aura): al tocar al rival, golpe de luz como la pasiva 1 (Fulgor). Segundo
 * efecto (cuando una placa toca un ataque enemigo): lo **absorbe** y su dueño se cura su daño.
 * Ver DuelGame.auraCatch.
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
