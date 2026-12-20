package com.petbattle.shared_features.pet_skills.domain.entities

import kotlin.math.max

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
 * Arenal (tierra, largo alcance): un puñado de arena con el efecto de la tierra (ganas resistencia).
 * Según viaja, la arena se abre: a lo largo de [spreadBirds] lados de recorrido su zona de golpe
 * (y su dibujo) crece hasta × [maxSize] y su daño baja hasta × [minDamage]; luego se queda así.
 */
data class SandSkill(
    val spreadBirds: Double = 5.0,
    val maxSize: Double = 1.5,
    val minDamage: Double = 0.5,
) : ShotSpecial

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

// --- Corto alcance (activas de nivel 2): cada elemento mueve su proyectil a su manera ------------

/**
 * Movimiento propio de un proyectil de **corto alcance** (activas de nivel 2). Todos recorren el
 * alcance corto (DuelBalance.SHORT_RANGE_FRACTION lados de pájaro) a la velocidad de un proyectil y
 * aplican el efecto de su elemento al golpear; cambia cómo se mueven y qué hacen al acabar.
 * [hitSize] es su zona de golpe respecto a la de un proyectil normal (no cambia el dibujo): es lo
 * que se ajusta para equilibrarlos, junto con su trayectoria. Ver DuelGame.moveShortPath.
 */
sealed interface ShortShotSpecial : ShotSpecial {
    val hitSize: Double
}

/**
 * Hélice (sangre y oscuridad): salen **dos** proyectiles que van hacia donde estaba el enemigo al
 * lanzarlos (como mucho, el alcance corto; como poco, un pájaro) trenzándose: empiezan separándose
 * hasta [amplitude] lados de pájaro a cada lado, se cruzan a medio camino y otra vez al final, donde
 * se apagan. Cada uno golpea por su cuenta.
 */
data class HelixSkill(
    val amplitude: Double = 0.6,
    override val hitSize: Double = 0.7,
) : ShortShotSpecial

/**
 * Chispazo (electricidad): va recto y, al llegar al final de su alcance sin haber golpeado,
 * **estalla** en rayos: golpea a los enemigos a menos de [burstRadius] lados de pájaro del punto.
 */
data class SparkBurstSkill(
    val burstRadius: Double = 1.0,
    override val hitSize: Double = 1.0,
) : ShortShotSpecial

/**
 * Destello (luz): va recto y, al llegar al final de su alcance, **se queda** ahí [lingerSeconds]
 * (con un arcoíris alrededor; sigue golpeando a quien lo toque). Luego colapsa: golpea a quien esté
 * a [collapseSize] veces su zona de golpe y desaparece.
 */
data class LingerSkill(
    val lingerSeconds: Double = 0.4,
    val collapseSize: Double = 1.875,
    override val hitSize: Double = 1.0,
) : ShortShotSpecial

/**
 * Ventisca (aire): un **bumerán**. Va hasta el final de su alcance haciendo una curva parabólica (se
 * separa de la línea recta hasta [curve] veces lo recorrido) y vuelve, curvándose hacia el otro
 * lado, hasta donde esté su dueño, donde desaparece. Si golpea a la ida, vuelve ya sin golpear;
 * si no, a la vuelta puede golpear (se vuelve a tirar la confianza). Sale pequeño ([startSize]
 * veces su tamaño, dibujo y zona de golpe), crece a la ida hasta [peakSize] al final del alcance y
 * a la vuelta encoge otra vez hasta [startSize].
 */
data class BoomerangSkill(
    val curve: Double = 0.12,
    val startSize: Double = 1.0,
    val peakSize: Double = 1.0,
    override val hitSize: Double = 1.0,
) : ShortShotSpecial

/**
 * Roca (tierra): va recto, pero sale **más grande** ([startSize] veces un proyectil, dibujo y
 * zona de golpe) y encoge a lo largo de su alcance hasta su tamaño normal ([hitSize]): pega mejor
 * de cerca.
 */
data class ShrinkingRockSkill(
    val startSize: Double = 1.8,
    override val hitSize: Double = 1.0,
) : ShortShotSpecial

/**
 * Lenguas de fuego (fuego) y Marea (agua): ondulan (de [amplitude] lados de pájaro a cada lado,
 * una onda cada [wavelength]) y dejan una **estela** de [trailBirds] lados de pájaro que también
 * golpea (a cada enemigo, una vez). Al llegar al final de su alcance la cabeza estalla (solo se ve:
 * su impacto, sin daño) y desaparece, y la estela la va alcanzando; cuando llega la cola, se acaba.
 * Con [splashBirds] > 0 (Marea), ese estallido es un **salpicón** de ese radio (lados de pájaro) que,
 * si el tiro acertaba, aplica sin daño el efecto de su elemento (enfría) a los enemigos que alcance
 * y a los que la cabeza o la estela no hayan golpeado ya.
 */
data class TrailWaveSkill(
    val trailBirds: Double = 1.2,
    val amplitude: Double = 0.12,
    val wavelength: Double = 1.6,
    val splashBirds: Double = 0.0,
    override val hitSize: Double = 1.0,
) : ShortShotSpecial

/**
 * Lógica propia de un cono (activa de nivel 4). Todos salen del pájaro hacia donde apunta (largo
 * DuelBalance.CONE_LENGTH_FRACTION, abertura DuelBalance.CONE_HALF_ANGLE a cada lado), no tiran la
 * confianza (dan a quien esté dentro, como las áreas) y golpean **una vez** a cada enemigo, con
 * DuelBalance.CONE_DAMAGE_FACTOR golpes y el efecto de su elemento; cada uno cambia **cuándo** y
 * **dónde** golpea. Dura [seconds] en total.
 */
sealed interface ConeSpecial : SpecialSkillEntity {
    val seconds: Double

    /** Largo del cono respecto al normal (DuelBalance.CONE_LENGTH_FRACTION): los más fuertes, algo más cortos. */
    val lengthFactor: Double get() = 1.0
}

/**
 * Nevada (agua) y Deflagración (fuego): un **frente** que sale de donde se lanzó y avanza como un
 * proyectil, abriéndose en cono, hasta el final en [frontSeconds] (frenando un poco al final).
 * Golpea a cada enemigo cuando el frente pasa por encima de él (no a los que se metan detrás), igual
 * en todo el cono. Lo que deja detrás se ve [lingerSeconds] más tras llegar al final. Si hay
 * [frostBurstAt] (la Nevada), a esos segundos de lanzarlo estalla el frío en todo el cono: sin
 * daño, enfría a quien esté dentro y, si ya estaba enfriado, lo congela (como el Círculo polar).
 * El estallido se ve [burstSeconds].
 */
data class FrontConeSkill(
    val frontSeconds: Double = 1.1,
    val lingerSeconds: Double = 0.0,
    val frostBurstAt: Double? = null,
    val burstSeconds: Double = 0.45,
    override val lengthFactor: Double = 1.0,
) : ConeSpecial {
    override val seconds get() = max(frontSeconds + lingerSeconds, (frostBurstAt ?: 0.0) + burstSeconds)
}

/**
 * Tormenta en abanico (electricidad): rayos que nacen donde se lanzó y avanzan restallando hasta
 * el final del cono en [travelSeconds]; después siguen restallando hasta [seconds]. Golpea a quien
 * alcancen los rayos.
 */
data class StormConeSkill(
    val travelSeconds: Double = 0.9,
    override val seconds: Double = 1.3,
    override val lengthFactor: Double = 0.85,
) : ConeSpecial

/**
 * Corriente infinita (aire): no es un cono sino un **infinito** (una lemniscata centrada donde se
 * lanza, de [lobeFraction] veces el largo del cono a cada lado). Una **ráfaga** lo recorre una vez
 * en [seconds], como un proyectil: primero el lóbulo de delante (sale por un lado y vuelve por el
 * otro) y luego el de detrás. Golpea al enemigo que alcance la ráfaga (su cabeza mide [gustBirds]
 * lados de pájaro de radio) y lo **arrastra** en el sentido del flujo ([pushBirds] lados de pájaro
 * en [pushSeconds]). El que la lanza siempre sale despedido hacia atrás (el retroceso del aire) y
 * no se para.
 */
data class InfinityWindSkill(
    override val seconds: Double = 1.6,
    val lobeFraction: Double = 0.85,
    val gustBirds: Double = 0.55,
    val pushBirds: Double = 1.0,
    val pushSeconds: Double = 0.4,
) : ConeSpecial

/**
 * Perdigonada (tierra): durante unos 2 s dispara [volleys] perdigonadas, una cada [interval] s, que
 * avanzan como un proyectil y recorren el cono en [flightSeconds]. Cada una apunta al rival, pero sin
 * salirse del cono de la anterior (que queda en su centro), así que encadenarlas cuesta si el rival
 * se aparta. Cada una que da hace [pelletDamage] golpes y gana la parte que le toca de la resistencia
 * de un golpe de tierra (1 / [volleys]): si dan todas, la de un golpe entero.
 */
data class PelletConeSkill(
    val volleys: Int = 10,
    val interval: Double = 0.2,
    val pelletDamage: Double = 0.5,
    val flightSeconds: Double = 0.8,
    override val lengthFactor: Double = 1.0,
) : ConeSpecial {
    override val seconds get() = (volleys - 1) * interval + flightSeconds + 0.3
}

/**
 * Estallido solar (luz): **avisa** antes de salir. Durante [warnSeconds] unas líneas doradas
 * marcan el cono (sin daño); después sale una **onda de luz** que lo recorre en [waveSeconds] y
 * golpea a quien alcanza.
 */
data class SolarBurstSkill(
    val warnSeconds: Double = 0.45,
    val waveSeconds: Double = 0.8,
    override val lengthFactor: Double = 1.0,
) : ConeSpecial {
    override val seconds get() = warnSeconds + waveSeconds + 0.2
}

/**
 * Zarcillos de oscuridad: [tendrils] tentáculos de sombra que salen del pico serpenteando, cada uno
 * por un camino al azar (un cono deformado, hasta [reach] veces su largo) y crecen hasta su punta en
 * [growSeconds]. Golpean al enemigo que toque cualquiera de ellos.
 */
data class ShadowTendrilsSkill(
    val tendrils: Int = 4,
    val growSeconds: Double = 0.6,
    val reach: Double = 1.08,
) : ConeSpecial {
    override val seconds get() = growSeconds + 0.3
}

/**
 * Fauces (sangre): unas garras espectrales de ave rapaz aparecen abiertas en el cono y se cierran
 * de golpe a los [snapSeconds], desgarrando: el zarpazo golpea a quien esté dentro en ese momento.
 * Los arañazos se quedan hasta [seconds].
 */
data class FangsConeSkill(
    val snapSeconds: Double = 0.4,
    override val seconds: Double = 0.9,
    override val lengthFactor: Double = 0.82,
) : ConeSpecial
