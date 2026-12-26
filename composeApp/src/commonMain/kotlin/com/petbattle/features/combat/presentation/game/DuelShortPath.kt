package com.petbattle.features.combat.presentation.game

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Recorrido de un proyectil de corto alcance con movimiento propio (ShortShotSpecial: activas de
 * nivel 2): de dónde sale, hacia dónde y cuánto, en qué fase va y, si deja estela (TrailWaveSkill),
 * los puntos por los que ha pasado su cabeza. Lo mueve y lo acaba DuelGame (moveShortPath y
 * endShortPath).
 */
class ShortPath(
    var originX: Double,
    var originY: Double,
    /** Dirección de la línea base (radianes). */
    var angle: Double,
    /** Largo de la ida (unidades de arena). */
    var length: Double,
    /** Velocidad a lo largo del recorrido (unidades por segundo). */
    val speed: Double,
    /** Lado hacia el que se curva (1 o −1): cada proyectil de la hélice va por un lado. */
    val side: Double = 1.0,
) {
    /**
     * [Out]: la ida. [Back]: la vuelta del bumerán hacia su dueño. [Linger]: la luz quieta al final
     * antes de colapsar. [Drain]: la cabeza parada al final mientras la estela la alcanza.
     */
    enum class Phase { Out, Back, Linger, Drain }

    var phase = Phase.Out

    /** Lo recorrido de la ida. */
    var traveled = 0.0

    /** El alcance con el que salió: decide cómo crece o encoge, aunque luego llegue más lejos. */
    val reach = length

    /**
     * Tramo recto en curso: lo recorrido cuando empezó en ([originX], [originY]) y su largo (la hélice da en él una
     * vuelta). Solo cambia al volver a apuntar (Precisión) o al rebotar con Rebote extendido ([restart]).
     */
    var legFrom = 0.0
    var legSpan = length

    /** Precisión (SkillUpgrade.precision): con esto recorrido vuelve a apuntar. */
    var reaimAt = Double.MAX_VALUE

    /** Rebote extendido (SkillUpgrade.bounceFar): ya ha rebotado y sigue hasta el borde. */
    var extended = false

    /** Empieza un tramo nuevo desde ([x], [y]) hacia [toward], sin perder lo recorrido. */
    fun restart(x: Double, y: Double, toward: Double) {
        originX = x
        originY = y
        angle = toward
        legFrom = traveled
        mirrorX = null
        mirrorY = null
    }

    /** Bumerán: de dónde empezó la vuelta y lo recorrido en ella. */
    var backX = 0.0
    var backY = 0.0
    var backTraveled = 0.0

    /** Luz: segundos que le quedan quieta antes de colapsar. */
    var lingerLeft = 0.0

    /** Estela: puntos por los que ha pasado la cabeza (el último es la cabeza) y su largo visible ahora. */
    val trail = ArrayList<Pair<Double, Double>>()
    var trailLength = 0.0

    /**
     * Rebote (SkillUpgrade.bounce): el borde vertical (x) u horizontal (y) en el que ha rebotado;
     * desde entonces el recorrido sale reflejado en él ([reflect]). Null: aún no.
     */
    var mirrorX: Double? = null
    var mirrorY: Double? = null

    /** El punto ([x], [y]) del recorrido, reflejado en los bordes en los que ha rebotado. */
    fun reflect(x: Double, y: Double): Pair<Double, Double> =
        (mirrorX?.let { 2 * it - x } ?: x) to (mirrorY?.let { 2 * it - y } ?: y)

    val dirX get() = cos(angle)
    val dirY get() = sin(angle)

    /** La ida ha llegado al final. */
    val outDone get() = phase == Phase.Out && traveled >= length

    /** Puntos de la estela visible, de la cola a la cabeza (como mucho [trailLength] de largo). */
    fun trailPoints(): List<Pair<Double, Double>> {
        if (trail.isEmpty() || trailLength <= 0.0) return emptyList()
        val out = ArrayList<Pair<Double, Double>>()
        var left = trailLength
        var (hx, hy) = trail.last()
        out += trail.last()
        for (i in trail.size - 2 downTo 0) {
            val (px, py) = trail[i]
            val d = hypot(hx - px, hy - py)
            if (d >= left) {
                if (d > 0.0) out += (hx + (px - hx) * left / d) to (hy + (py - hy) * left / d)
                break
            }
            out += trail[i]
            left -= d
            hx = px
            hy = py
        }
        out.reverse()
        return out
    }

    /** Olvida los puntos de la estela que quedan más allá de [keep] por detrás de la cabeza. */
    fun prune(keep: Double) {
        var acc = 0.0
        for (i in trail.size - 1 downTo 1) {
            acc += hypot(trail[i].first - trail[i - 1].first, trail[i].second - trail[i - 1].second)
            if (acc > keep) {
                repeat(i - 1) { trail.removeAt(0) }
                return
            }
        }
    }
}
