package com.petbattle.features.exploration.presentation.game

import com.petbattle.features.exploration.domain.ExplorationWorld
import com.petbattle.features.exploration.domain.RoomCoord
import com.petbattle.features.exploration.domain.RoomEdge
import com.petbattle.features.exploration.domain.RoomOffset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Simulación del modo exploración: la mascota vuela libre por la habitación actual (de momento
 * sin colisiones) y, al cruzar un borde con habitación al otro lado, pasa a ella con un fundido.
 * Si las dos imágenes se solapan ([ExplorationWorld.overlap]) aparece en el mismo punto del
 * mundo dentro de la nueva; si no, justo al otro lado del borde.
 *
 * Todo va en unidades de habitación: [ROOM_WIDTH] x [ROOM_HEIGHT] (16:9, como las imágenes de
 * los mapas), con el origen arriba a la izquierda. La posición es el centro del pájaro.
 *
 * Se mueve de dos formas: hacia un punto ([flyTo], al tocar o arrastrar) o en una dirección
 * mientras se mantienen las teclas ([keyDirection]); el teclado manda sobre el punto. Como la
 * vista es cenital en ¾, el eje vertical de la pantalla está "aplastado": en vertical vuela a
 * [VERTICAL_SPEED] de la velocidad, para que la velocidad real parezca la misma en todas las
 * direcciones.
 *
 * Vuela a [CLEARANCE] unidades sobre el relieve ([ExplorationWorld.heights]) y su sombra cae en
 * la superficie que haya debajo ([shadowY]): al pasar sobre un acantilado la sombra salta al
 * suelo de abajo y luego se acerca poco a poco, como si bajara planeando.
 */
class ExplorationGame(val world: ExplorationWorld) {
    var room: RoomCoord = world.start
        private set
    var x = ROOM_WIDTH / 2
        private set
    var y = ROOM_HEIGHT / 2
        private set
    /** Hacia dónde mira (y con qué vista se dibuja): al empezar, de frente a la cámara. */
    var heading = Heading.South
        private set

    /** Mirando hacia la derecha (de lado o en diagonal). */
    val facingRight: Boolean get() = heading.dx > 0

    /** Segundos casi quieto: pasado un rato se vuelve hacia la cámara. */
    private var stillT = 0.0

    /** Segundos de juego, para las animaciones. */
    var time = 0.0
        private set

    /** Opacidad del negro del cambio de habitación (0 = nada, 1 = todo negro). */
    var fade = 0.0
        private set

    /** Velocidad actual (unidades por segundo): se acerca a la deseada poco a poco. */
    var vx = 0.0
        private set
    var vy = 0.0
        private set

    /** Último borde sin salida contra el que ha chocado (para avisar), o null. */
    var blockedEdge: RoomEdge? = null
        private set

    private var target: Pair<Double, Double>? = null
    private var keyDx = 0.0
    private var keyDy = 0.0

    /** Cambio de habitación en curso; null si no hay. */
    private var transition: Transition? = null
    private var transitionT = 0.0

    private class Transition(val room: RoomCoord, val x: Double, val y: Double)

    /** Altura absoluta del vuelo (unidades): sigue al relieve con algo de retraso. */
    var altitude = CLEARANCE
        private set

    /** Dónde cae la sombra (y de la pantalla, unidades): en la superficie bajo el pájaro. */
    var shadowY = y + CLEARANCE
        private set

    init {
        settleAltitude()
    }

    /** Vuela hacia ese punto (en unidades de habitación). Cerca de un borde, apunta a cruzarlo. */
    fun flyTo(px: Double, py: Double) {
        if (transition != null) return
        target = snapToEdge(px, ROOM_WIDTH) to snapToEdge(py, ROOM_HEIGHT)
    }

    /** Dirección de las teclas pulsadas (-1, 0 o 1 en cada eje); (0, 0) al soltarlas. */
    fun keyDirection(dx: Int, dy: Int) {
        keyDx = dx.toDouble()
        keyDy = dy.toDouble()
        if (dx != 0 || dy != 0) target = null
    }

    fun update(dt: Double) {
        time += dt
        val pending = transition
        if (pending != null) {
            advanceTransition(pending, dt)
            return
        }

        // Velocidad deseada: hacia las teclas o hacia el punto (frenando al llegar).
        var wantX = 0.0
        var wantY = 0.0
        if (keyDx != 0.0 || keyDy != 0.0) {
            val len = hypot(keyDx, keyDy)
            wantX = keyDx / len * SPEED
            wantY = keyDy / len * SPEED * VERTICAL_SPEED
        } else {
            target?.let { (tx, ty) ->
                val dx = tx - x
                // Distancia "real": la vertical de la pantalla está aplastada.
                val dy = (ty - y) / VERTICAL_SPEED
                val dist = hypot(dx, dy)
                if (hypot(tx - x, ty - y) < ARRIVE_DISTANCE) {
                    // Ha llegado: se queda ahí (sin la inercia, que lo haría pasarse).
                    target = null
                    vx = 0.0
                    vy = 0.0
                } else {
                    // Frena en el último tramo para no pasarse.
                    val speed = SPEED * min(1.0, dist / BRAKE_DISTANCE)
                    wantX = dx / dist * speed
                    wantY = dy / dist * speed * VERTICAL_SPEED
                }
            }
        }
        val k = min(1.0, dt * ACCELERATION)
        vx += (wantX - vx) * k
        vy += (wantY - vy) * k
        x += vx * dt
        y += vy * dt
        updateHeading(dt)

        crossEdges()
        if (transition == null) updateShadow(dt)
    }

    /** Altura del relieve de la habitación actual en (x, [atY]). */
    private fun groundBelow(atY: Double): Double = world.heights[room]?.heightAt(x, atY) ?: 0.0

    /**
     * La altura de vuelo va hacia [CLEARANCE] por encima de lo más alto del suelo que tiene
     * debajo (la franja de pantalla entre el pájaro y [CLEARANCE] más abajo), con retraso: al
     * pasar sobre un acantilado baja planeando y al llegar a una meseta sube. La sombra cae en
     * la primera superficie, bajando por la pantalla desde el pájaro, que esté a su altitud de
     * distancia: en (x, s) con s - y = altitud - altura del suelo en s.
     */
    private fun updateShadow(dt: Double) {
        altitude += (wantedAltitude() - altitude) * min(1.0, dt * ALTITUDE_FOLLOW)
        shadowY = findShadow()
    }

    private fun wantedAltitude(): Double {
        var highest = 0.0
        var s = y
        while (s <= y + CLEARANCE) {
            highest = maxOf(highest, groundBelow(s))
            s += SHADOW_STEP
        }
        return highest + CLEARANCE
    }

    private fun findShadow(): Double {
        var s = y
        while (s < y + MAX_SHADOW_DROP) {
            if (s - y >= altitude - groundBelow(s)) return s
            s += SHADOW_STEP
        }
        return y + MAX_SHADOW_DROP
    }

    /** Al entrar en una habitación, a su altura de vuelo directamente (sin ajustar poco a poco). */
    private fun settleAltitude() {
        altitude = wantedAltitude()
        shadowY = findShadow()
    }

    /**
     * Mira hacia donde vuela, en 8 direcciones (sectores de 45°, con la vertical "real", sin el
     * aplastamiento de la vista ¾). Solo cambia cuando se sale de su sector más de
     * [TURN_HYSTERESIS] grados, para que no parpadee en el límite entre dos. Quieto un rato,
     * se vuelve hacia la cámara.
     */
    private fun updateHeading(dt: Double) {
        if (hypot(vx, vy) < TURN_SPEED) {
            stillT += dt
            if (stillT >= FACE_CAMERA_AFTER) heading = Heading.South
            return
        }
        stillT = 0.0
        val angle = (atan2(vy / VERTICAL_SPEED, vx) * 180.0 / PI).mod(360.0)
        val off = abs((angle - heading.degrees + 540.0).mod(360.0) - 180.0)
        if (off > 22.5 + TURN_HYSTERESIS) heading = Heading.closestTo(angle)
    }

    /** Si el centro ha salido de la habitación: cambia de habitación o lo frena en el borde. */
    private fun crossEdges() {
        val edge = when {
            x < 0 -> RoomEdge.Left
            x > ROOM_WIDTH -> RoomEdge.Right
            y < 0 -> RoomEdge.Top
            y > ROOM_HEIGHT -> RoomEdge.Bottom
            else -> return
        }
        val next = world.neighbor(room, edge)
        if (next != null) {
            // Mismo punto del mundo en la vecina (con solape) o justo al otro lado del borde.
            val offset = world.overlap(room, edge) ?: adjacent(edge)
            transition = Transition(
                next,
                (x + offset.dx).coerceIn(ENTRY_INSET, ROOM_WIDTH - ENTRY_INSET),
                (y + offset.dy).coerceIn(ENTRY_INSET, ROOM_HEIGHT - ENTRY_INSET),
            )
            transitionT = 0.0
            target = null
            blockedEdge = null
        } else {
            // Pared: se queda en el borde y deja de empujar contra él.
            blockedEdge = edge
            target = null
            when (edge) {
                RoomEdge.Left, RoomEdge.Right -> {
                    x = x.coerceIn(0.0, ROOM_WIDTH)
                    vx = 0.0
                }
                RoomEdge.Top, RoomEdge.Bottom -> {
                    y = y.coerceIn(0.0, ROOM_HEIGHT)
                    vy = 0.0
                }
            }
            // Puede haber salido por dos bordes a la vez (en una esquina).
            if (x !in 0.0..ROOM_WIDTH || y !in 0.0..ROOM_HEIGHT) crossEdges()
        }
    }

    /** Desplazamiento a una vecina sin solape: empieza justo donde acaba esta. */
    private fun adjacent(edge: RoomEdge) = RoomOffset(-edge.dx * ROOM_WIDTH, -edge.dy * ROOM_HEIGHT)

    /** Fundido a negro, cambio de habitación (a mitad, con todo negro) y vuelta. */
    private fun advanceTransition(pending: Transition, dt: Double) {
        val before = transitionT
        transitionT += dt
        if (before < FADE_SECONDS && transitionT >= FADE_SECONDS) {
            room = pending.room
            x = pending.x
            y = pending.y
            settleAltitude()
        }
        fade = if (transitionT < FADE_SECONDS) transitionT / FADE_SECONDS
        else 1.0 - (transitionT - FADE_SECONDS) / FADE_SECONDS
        // Mientras dura sigue moviéndose un poco hacia dentro (sin volver a cruzar bordes).
        if (transitionT >= FADE_SECONDS) {
            x = (x + vx * dt).coerceIn(ENTRY_INSET, ROOM_WIDTH - ENTRY_INSET)
            y = (y + vy * dt).coerceIn(ENTRY_INSET, ROOM_HEIGHT - ENTRY_INSET)
            shadowY = findShadow()
        }
        if (transitionT >= FADE_SECONDS * 2) {
            transition = null
            fade = 0.0
        }
    }

    /** Un punto muy cerca de un borde se lleva un poco más allá, para poder cruzarlo tocando. */
    private fun snapToEdge(v: Double, max: Double): Double = when {
        v < EDGE_SNAP -> -OVERSHOOT
        v > max - EDGE_SNAP -> max + OVERSHOOT
        else -> v
    }

    companion object {
        /** Tamaño de una habitación en unidades (proporción 16:9 de las imágenes de mapa). */
        const val ROOM_WIDTH = 16.0
        const val ROOM_HEIGHT = 9.0

        /** Lado del sprite del pájaro, en unidades (unos 115 px de los 864 de alto del mapa). */
        const val BIRD_SIZE = 1.2

        /** Velocidad de vuelo (unidades por segundo): cruza una habitación en unos 3,5 s. */
        const val SPEED = 4.5

        /** Fracción de la velocidad en vertical (el eje vertical de la vista ¾ está aplastado). */
        const val VERTICAL_SPEED = 0.75

        /** Altura a la que vuela sobre el relieve, en unidades (lo que separa pájaro y sombra). */
        const val CLEARANCE = 1.0

        /** Rapidez con que la altura de vuelo se ajusta al relieve nuevo (por segundo). */
        const val ALTITUDE_FOLLOW = 2.0

        /** Hasta dónde baja como mucho la sombra, y con qué paso se busca. */
        const val MAX_SHADOW_DROP = 6.0
        private const val SHADOW_STEP = 0.05

        /** Rapidez con que la velocidad alcanza la deseada (por segundo). */
        const val ACCELERATION = 6.0

        /** Distancia a la que empieza a frenar y a la que se da por llegado. */
        const val BRAKE_DISTANCE = 1.0
        const val ARRIVE_DISTANCE = 0.08

        /** Tocar a menos de esto de un borde cuenta como querer salir por él. */
        const val EDGE_SNAP = 0.6
        private const val OVERSHOOT = 0.5

        /** Distancia mínima al borde con la que aparece en la habitación nueva. */
        const val ENTRY_INSET = 0.6

        /** Por debajo de esta velocidad no cambia de vista (va casi quieto). */
        const val TURN_SPEED = 0.3

        /** Grados de más que ha de salirse de su sector (de 45°) para cambiar de dirección. */
        const val TURN_HYSTERESIS = 8.0

        /** Segundos quieto tras los que se vuelve hacia la cámara. */
        const val FACE_CAMERA_AFTER = 1.5

        /** Duración de cada mitad del fundido (a negro y de vuelta). */
        const val FADE_SECONDS = 0.25
    }
}

/**
 * Hacia dónde mira la mascota en la pantalla (y con qué vista se dibuja), en 8 direcciones:
 * [dx] y [dy] su sentido (y hacia abajo) y [degrees] su ángulo (0 = derecha, 90 = abajo).
 */
enum class Heading(val dx: Int, val dy: Int) {
    East(1, 0), SouthEast(1, 1), South(0, 1), SouthWest(-1, 1),
    West(-1, 0), NorthWest(-1, -1), North(0, -1), NorthEast(1, -1);

    val degrees: Double get() = ordinal * 45.0

    companion object {
        fun closestTo(degrees: Double): Heading = entries[(degrees / 45.0).roundToInt().mod(8)]
    }
}
