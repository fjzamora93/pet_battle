package com.petbattle.features.exploration.presentation

import com.petbattle.features.exploration.domain.ExplorationWorld
import com.petbattle.features.exploration.domain.HeightGrid
import com.petbattle.features.exploration.domain.RoomCoord
import com.petbattle.features.exploration.domain.RoomEdge
import com.petbattle.features.exploration.domain.RoomOffset
import com.petbattle.features.exploration.domain.maps.FOREST_HEIGHT_ROWS
import com.petbattle.features.exploration.presentation.game.ExplorationGame.Companion.ROOM_HEIGHT
import com.petbattle.features.exploration.presentation.game.ExplorationGame.Companion.ROOM_WIDTH
import com.petbattle.resources.Res
import com.petbattle.resources.map_forest_0_1
import com.petbattle.resources.map_forest_1_0
import com.petbattle.resources.map_forest_1_1
import com.petbattle.resources.map_forest_1_2
import com.petbattle.resources.map_forest_2_1
import org.jetbrains.compose.resources.DrawableResource

/**
 * Habitaciones del bosque, cada una con su imagen `map_forest_<x>_<y>.png` (x hacia la derecha,
 * y hacia abajo; imágenes 16:9). Para añadir una basta con su línea aquí: queda conectada con
 * las que tenga al lado en la cuadrícula (y, si se solapa con alguna, su línea en
 * [forestOverlaps]).
 */
val forestRooms: Map<RoomCoord, DrawableResource> = mapOf(
    RoomCoord(1, 1) to Res.drawable.map_forest_1_1, // claro central (el inicio)
    RoomCoord(1, 0) to Res.drawable.map_forest_1_0, // norte: ruinas y estanque con cascada
    RoomCoord(2, 1) to Res.drawable.map_forest_2_1, // este: río, puente de piedra y molino
    RoomCoord(1, 2) to Res.drawable.map_forest_1_2, // sur: caminos entre flores y rocas
    RoomCoord(0, 1) to Res.drawable.map_forest_0_1, // oeste: campamento con hoguera
)

/**
 * Cuánto se solapan las imágenes vecinas (medido con tools/exploration_maps/match_rooms.py):
 * saliendo del claro central por cada borde, el punto (x, y) es el (x + dx, y + dy) de la
 * vecina. El sentido contrario se deduce solo.
 */
val forestOverlaps: Map<Pair<RoomCoord, RoomEdge>, RoomOffset> = mapOf(
    (RoomCoord(1, 1) to RoomEdge.Top) to RoomOffset(-0.29, 5.06),
    (RoomCoord(1, 1) to RoomEdge.Right) to RoomOffset(-9.62, 0.0),
    (RoomCoord(1, 1) to RoomEdge.Bottom) to RoomOffset(0.05, -7.02),
    (RoomCoord(1, 1) to RoomEdge.Left) to RoomOffset(8.85, -0.57),
)

/** La zona del bosque: se empieza en el claro central, (1, 1). */
val forestWorld = ExplorationWorld(
    rooms = forestRooms.keys,
    start = RoomCoord(1, 1),
    overlaps = forestOverlaps,
    heights = FOREST_HEIGHT_ROWS.mapValues { (_, rows) -> HeightGrid(rows, ROOM_WIDTH, ROOM_HEIGHT) },
)
