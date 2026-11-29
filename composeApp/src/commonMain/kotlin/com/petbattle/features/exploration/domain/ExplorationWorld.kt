package com.petbattle.features.exploration.domain

/**
 * Posición de una habitación en la cuadrícula de una zona de exploración: [x] crece hacia la
 * derecha e [y] hacia abajo. Coincide con el nombre de su imagen: `map_<zona>_<x>_<y>.png`.
 */
data class RoomCoord(val x: Int, val y: Int) {
    /** La habitación vecina por el borde [edge] (exista o no). */
    fun next(edge: RoomEdge): RoomCoord = RoomCoord(x + edge.dx, y + edge.dy)
}

/** Borde de una habitación por el que se sale hacia la vecina. */
enum class RoomEdge(val dx: Int, val dy: Int) {
    Left(-1, 0), Right(1, 0), Top(0, -1), Bottom(0, 1);

    /** El borde por el que se entra en la vecina al salir por este. */
    val opposite: RoomEdge
        get() = when (this) {
            Left -> Right
            Right -> Left
            Top -> Bottom
            Bottom -> Top
        }
}

/**
 * Desplazamiento entre dos habitaciones que se solapan, en unidades de habitación: el punto
 * (x, y) de una es el (x + [dx], y + [dy]) de la otra.
 */
data class RoomOffset(val dx: Double, val dy: Double) {
    operator fun unaryMinus() = RoomOffset(-dx, -dy)
}

/**
 * Una zona de exploración: un mapa grande hecho de habitaciones del mismo tamaño puestas en
 * cuadrícula. Desde una habitación se pasa a la de al lado saliendo por el borde que las une;
 * si no hay habitación al otro lado, ese borde hace de pared.
 *
 * Las imágenes de habitaciones vecinas pueden **solaparse** (ser vistas del mismo sitio
 * desplazadas): [overlaps] guarda, para cada salida (habitación de origen y borde), cuánto
 * se desplazan las coordenadas al pasar a la vecina, de modo que la mascota aparece en el
 * mismo punto del mundo. Basta con dar uno de los dos sentidos: el otro es el opuesto. Las
 * salidas sin solape ponen la vecina justo a continuación (ver [ExplorationGame]).
 *
 * [heights] es el relieve de cada habitación (las que no lo tengan son llanas).
 */
class ExplorationWorld(
    val rooms: Set<RoomCoord>,
    val start: RoomCoord,
    private val overlaps: Map<Pair<RoomCoord, RoomEdge>, RoomOffset> = emptyMap(),
    val heights: Map<RoomCoord, HeightGrid> = emptyMap(),
) {
    init {
        require(start in rooms) { "La habitación de inicio $start no existe en la zona" }
    }

    /** La habitación a la que se llega saliendo de [from] por [edge], o null si no hay. */
    fun neighbor(from: RoomCoord, edge: RoomEdge): RoomCoord? = from.next(edge).takeIf { it in rooms }

    /** Solape al salir de [from] por [edge] (dado en ese sentido o en el contrario), o null. */
    fun overlap(from: RoomCoord, edge: RoomEdge): RoomOffset? =
        overlaps[from to edge] ?: overlaps[from.next(edge) to edge.opposite]?.let { -it }
}
