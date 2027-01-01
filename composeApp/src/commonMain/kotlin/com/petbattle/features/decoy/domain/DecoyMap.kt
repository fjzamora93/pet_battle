package com.petbattle.features.decoy.domain

import kotlin.random.Random

/** Dónde se posa un pájaro en el mapa del señuelo. */
enum class PerchKind(val label: String) {
    ground("Suelo"),
    branch("Rama"),
    rock("Roca"),
}

/**
 * Un punto de apoyo del mapa: donde se puede colocar una mascota. [x] e [y] van en fracción del ancho y del alto de la
 * arena; [y] es donde apoya las patas.
 */
data class Perch(val x: Double, val y: Double, val kind: PerchKind)

/** Un árbol del mapa: el tronco en [x] desde el suelo hasta [top] (fracciones) y sus ramas. */
data class MapTree(val x: Double, val top: Double, val width: Double, val branches: List<MapBranch>, val crown: Double)

/** Una rama: de su arranque en el tronco ([fromX], [fromY]) a su punta ([toX], [toY]), en fracciones. */
data class MapBranch(val fromX: Double, val fromY: Double, val toX: Double, val toY: Double, val thickness: Double)

/** Una roca: su centro de abajo ([x], [y]) y su tamaño ([width], [height]), en fracciones. */
data class MapRock(val x: Double, val y: Double, val width: Double, val height: Double)

/**
 * Un mapa del señuelo: el suelo ([groundY]), los árboles y las rocas (por ahora se dibujan por código: es un esquema
 * para llevarlo luego a imágenes) y los [perches], los puntos donde se pueden colocar las mascotas. Los señuelos vuelan
 * libres por encima de todo. Las fracciones del ancho se aplican al ancho de la arena de ahora: el mapa se estira.
 */
data class DecoyMap(
    val id: String,
    val name: String,
    val groundY: Double,
    val trees: List<MapTree>,
    val rocks: List<MapRock>,
    val perches: List<Perch>,
)

/** Los mapas del señuelo ([all]); [pick] elige uno. */
object DecoyMaps {
    /** Dos árboles a los lados, con ramas, y dos rocas en medio. */
    val grove = DecoyMap(
        id = "grove",
        name = "Arboleda",
        groundY = 0.88,
        trees = listOf(
            MapTree(
                x = 0.12, top = 0.18, width = 0.035, crown = 0.13,
                branches = listOf(
                    MapBranch(0.12, 0.34, 0.27, 0.30, 0.018),
                    MapBranch(0.12, 0.58, 0.24, 0.55, 0.016),
                ),
            ),
            MapTree(
                x = 0.86, top = 0.22, width = 0.032, crown = 0.12,
                branches = listOf(
                    MapBranch(0.86, 0.40, 0.72, 0.36, 0.017),
                    MapBranch(0.86, 0.62, 0.75, 0.60, 0.015),
                ),
            ),
        ),
        rocks = listOf(
            MapRock(0.42, 0.88, 0.10, 0.13),
            MapRock(0.60, 0.88, 0.08, 0.20),
        ),
        perches = listOf(
            Perch(0.25, 0.30, PerchKind.branch),
            Perch(0.22, 0.55, PerchKind.branch),
            Perch(0.74, 0.36, PerchKind.branch),
            Perch(0.77, 0.60, PerchKind.branch),
            Perch(0.42, 0.76, PerchKind.rock),
            Perch(0.60, 0.69, PerchKind.rock),
            Perch(0.30, 0.88, PerchKind.ground),
            Perch(0.51, 0.88, PerchKind.ground),
            Perch(0.70, 0.88, PerchKind.ground),
        ),
    )

    /** Un roquedal: rocas altas y un solo árbol en el centro. */
    val crags = DecoyMap(
        id = "crags",
        name = "Roquedal",
        groundY = 0.88,
        trees = listOf(
            MapTree(
                x = 0.50, top = 0.20, width = 0.034, crown = 0.13,
                branches = listOf(
                    MapBranch(0.50, 0.36, 0.36, 0.33, 0.017),
                    MapBranch(0.50, 0.44, 0.64, 0.41, 0.017),
                ),
            ),
        ),
        rocks = listOf(
            MapRock(0.15, 0.88, 0.13, 0.36),
            MapRock(0.32, 0.88, 0.09, 0.16),
            MapRock(0.70, 0.88, 0.10, 0.22),
            MapRock(0.86, 0.88, 0.12, 0.42),
        ),
        perches = listOf(
            Perch(0.15, 0.52, PerchKind.rock),
            Perch(0.32, 0.72, PerchKind.rock),
            Perch(0.70, 0.66, PerchKind.rock),
            Perch(0.86, 0.46, PerchKind.rock),
            Perch(0.37, 0.33, PerchKind.branch),
            Perch(0.63, 0.41, PerchKind.branch),
            Perch(0.42, 0.88, PerchKind.ground),
            Perch(0.58, 0.88, PerchKind.ground),
        ),
    )

    val all = listOf(grove, crags)

    /** Un mapa al azar (en el reto diario, con la semilla del día: el mismo para todos). */
    fun pick(random: Random): DecoyMap = all[random.nextInt(all.size)]
}
