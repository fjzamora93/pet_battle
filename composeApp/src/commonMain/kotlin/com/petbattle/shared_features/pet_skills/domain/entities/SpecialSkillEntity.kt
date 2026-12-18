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
 * Lógica propia de un **disparo** (activas de largo alcance que la tienen): sigue siendo un
 * proyectil con su árbol de mejoras (SkillUpgradeTree.upgradable), pero hace algo más.
 */
sealed interface ShotSpecial : SpecialSkillEntity

/**
 * Lanza de luz (luz, largo alcance), en dos fases. **Láser** ([aimSeconds]): el pájaro se queda
 * quieto y un láser fino va de él al borde, persiguiendo al enemigo; no hace daño, pero cada ataque
 * enemigo que lo cruza tira una vez para ser **absorbido** (la probabilidad de romper de la luz).
 * **Rayo**: al acabar el láser sale un rayo arcoíris por esa línea, ya fija, a velocidad de
 * proyectil, hasta salir de la pantalla; golpea con toda su estela, una vez a cada enemigo que la
 * toque, y también absorbe con toda ella. Lo absorbido (por el láser o por el rayo) lo carga, como a un proyectil de luz.
 */
data class LightBeamSkill(val aimSeconds: Double = 0.5) : ShotSpecial

/**
 * Láser de calor (fuego, largo alcance): al llegar al borde de la pantalla, la zona donde choca
 * arde durante [zoneSeconds]: un círculo de [radiusFraction] lados que quema (un golpe de fuego,
 * con su daño) al enemigo que lo toque, como mucho una vez cada [hitCooldown] segundos. Si rebota
 * (mejoras), deja una zona en cada choque con el borde.
 */
data class HeatLaserSkill(
    val zoneSeconds: Double = 5.0,
    val radiusFraction: Double = 0.6,
    val hitCooldown: Double = 1.0,
) : ShotSpecial

/**
 * Encanto carmesí (sangre, largo alcance): además del robo de vida, **hechiza** al enemigo que
 * golpea durante [seconds]: mientras dura, su vuelo gira hacia quien lo hechizó (a su velocidad de
 * siempre), como atraído. Al acabarse, sale volando en una dirección al azar que lo aleja (dentro de
 * los 180° contrarios a la atracción). Se rompe al chocar con él (rebotan, como siempre) o si quien
 * lo hechizó cae.
 */
data class CharmSkill(val seconds: Double = 1.0) : ShotSpecial

/**
 * Aguja de hielo (agua, largo alcance): al golpear al enemigo se parte en [shards] esquirlas que
 * salen desviadas [spreadRadians] a cada lado de su dirección hasta el borde, donde se quedan
 * **clavadas** [stuckSeconds]. Una esquirla (volando o clavada) no hace daño: al enemigo que choca
 * con ella le aplica el efecto del agua (enfriado) y se gasta. No toca al que golpeó la aguja hasta
 * que se ha separado de él.
 */
data class IceNeedleSkill(
    val shards: Int = 2,
    val stuckSeconds: Double = 30.0,
    val spreadRadians: Double = 0.6,
    val sizeFactor: Double = 1.0,
) : ShotSpecial

/**
 * Megalochispa (electricidad, largo alcance): el rayo va al revés que los demás disparos. Sale del
 * borde de la pantalla (donde acabaría un disparo recto hacia el blanco) y viaja hacia su dueño, a
 * la velocidad de un proyectil, siguiéndolo. Golpea con **todo su trazo** (del borde a la cabeza).
 * Golpear al rival o llegar a su dueño lo acaba, y solo entonces empieza su recarga. Sus rebotes
 * (mejoras) no son en el borde sino **en su dueño**: al llegar a él sale disparado hacia el rival,
 * y si al llegar al borde le quedan rebotes, vuelve hacia él.
 */
data object MegasparkSkill : ShotSpecial

/**
 * Arenal (tierra, largo alcance): un puñado de arena que, además del efecto de la tierra (ganas
 * resistencia), **ciega** al enemigo que golpea durante [blindSeconds]: mientras dura, su confianza
 * cuenta como 0 % y falla todos sus ataques. Un cegado nuevo lo renueva (no se suma).
 */
data class SandSkill(val blindSeconds: Double = 0.5) : ShotSpecial

/**
 * Pesadilla (oscuridad, largo alcance): al golpear al enemigo **vuelve** en línea recta hacia donde
 * estaba su dueño en el momento del impacto (la dirección se fija: no lo sigue) y sigue hasta salir
 * de la pantalla. Por el camino no golpea. Si su dueño la toca, la **atrapa**: su siguiente ataque
 * (se gasta acierte o falle) es **crítico** y, si golpea, hace un extra de daño igual a la confianza
 * que le falte al enemigo (al 20 % de su confianza, +80 %).
 */
data object NightmareSkill : ShotSpecial

/**
 * Vendaval (aire, largo alcance): no sale al momento. Al lanzarlo nace un **remolino** donde está el
 * pájaro, que se queda ahí creciendo durante [chargeSeconds] (de [startSize] a [maxSize] veces una
 * partícula normal) y entonces sale disparado hacia donde esté el enemigo en ese momento. Mientras
 * crece y mientras vuela, **atrae** al enemigo que esté a menos de [pullRadiusFactor] veces su radio
 * (más el del enemigo) hacia su centro, a hasta [pullSpeed] unidades por segundo (más fuerte cuanto
 * más cerca; nada en el borde de esa zona). Un tiro fallado sale desviado lo justo para pasar de
 * largo, pero puede golpear igual si la atracción mete al enemigo en él. Mientras crece no golpea.
 */
data class GaleSkill(
    val chargeSeconds: Double = 2.0,
    val startSize: Double = 0.6,
    val maxSize: Double = 1.3,
    val pullRadiusFactor: Double = 1.4,
    val pullSpeed: Double = 150.0,
) : ShotSpecial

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
