package com.petbattle.features.exploration

import com.petbattle.features.exploration.domain.ExplorationWorld
import com.petbattle.features.exploration.domain.HeightGrid
import com.petbattle.features.exploration.domain.RoomCoord
import com.petbattle.features.exploration.domain.RoomEdge
import com.petbattle.features.exploration.domain.RoomOffset
import com.petbattle.features.exploration.presentation.game.ExplorationGame
import com.petbattle.features.exploration.presentation.game.Heading
import com.petbattle.features.exploration.presentation.game.ExplorationGame.Companion.ROOM_HEIGHT
import com.petbattle.features.exploration.presentation.game.ExplorationGame.Companion.ROOM_WIDTH
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExplorationGameTest {
    /** Dos habitaciones, una al lado de la otra: (1,1) y (2,1). */
    private val world = ExplorationWorld(setOf(RoomCoord(1, 1), RoomCoord(2, 1)), start = RoomCoord(1, 1))

    private fun ExplorationGame.run(seconds: Double) {
        var t = 0.0
        while (t < seconds) {
            update(1.0 / 60)
            t += 1.0 / 60
        }
    }

    @Test
    fun flyingOutThroughAnEdgeWithANeighborEntersItFromTheOppositeSide() {
        val game = ExplorationGame(world)
        game.keyDirection(1, 0)
        game.run(3.0)
        assertEquals(RoomCoord(2, 1), game.room)
        // Ha entrado por la izquierda y sigue avanzando hacia la derecha.
        assertTrue(game.x < ROOM_WIDTH / 2, "x = ${game.x}")
        assertTrue(game.facingRight)
        assertEquals(0.0, game.fade)
    }

    @Test
    fun anEdgeWithoutNeighborIsAWall() {
        val game = ExplorationGame(world)
        game.keyDirection(0, -1)
        game.run(3.0)
        assertEquals(RoomCoord(1, 1), game.room)
        assertEquals(0.0, game.y)
        assertEquals(RoomEdge.Top, game.blockedEdge)
    }

    @Test
    fun tappingNearAnEdgeFliesThroughIt() {
        val game = ExplorationGame(world)
        game.flyTo(ROOM_WIDTH - 0.2, ROOM_HEIGHT / 2)
        game.run(4.0)
        assertEquals(RoomCoord(2, 1), game.room)
    }

    @Test
    fun tappingInsideTheRoomStopsAtThatPoint() {
        val game = ExplorationGame(world)
        game.flyTo(4.0, 3.0)
        game.run(4.0)
        assertEquals(RoomCoord(1, 1), game.room)
        assertTrue(kotlin.math.hypot(game.x - 4.0, game.y - 3.0) < 0.15, "(${game.x}, ${game.y})")
    }

    @Test
    fun overlappingRoomsKeepThePointOfTheWorld() {
        // La vecina de la derecha empieza 9,6 unidades antes: x en la de origen es x - 9,6 en ella.
        val overlapping = ExplorationWorld(
            setOf(RoomCoord(1, 1), RoomCoord(2, 1)), start = RoomCoord(1, 1),
            overlaps = mapOf((RoomCoord(1, 1) to RoomEdge.Right) to RoomOffset(-9.6, 0.0)),
        )
        assertEquals(RoomOffset(9.6, -0.0), overlapping.overlap(RoomCoord(2, 1), RoomEdge.Left))
        assertNull(overlapping.overlap(RoomCoord(1, 1), RoomEdge.Top))

        val game = ExplorationGame(overlapping)
        game.keyDirection(1, 0)
        game.run(2.3) // cruza el borde derecho y entra
        assertEquals(RoomCoord(2, 1), game.room)
        assertTrue(game.x in 6.0..8.0, "x = ${game.x}")
        // Y al volver por la izquierda reaparece cerca del borde derecho del central.
        game.keyDirection(-1, 0)
        game.run(2.7)
        assertEquals(RoomCoord(1, 1), game.room)
        assertTrue(game.x in 8.0..ROOM_WIDTH, "x = ${game.x}")
    }

    @Test
    fun verticalFlightIsSlowerThanHorizontal() {
        val sideways = ExplorationGame(world).apply { keyDirection(1, 0); run(0.5) }
        val down = ExplorationGame(world).apply { keyDirection(0, 1); run(0.5) }
        val dx = sideways.x - ROOM_WIDTH / 2
        val dy = down.y - ROOM_HEIGHT / 2
        assertEquals(ExplorationGame.VERTICAL_SPEED, dy / dx, 0.01)
    }

    @Test
    fun theShadowDropsOverACliff() {
        // Habitación con el suelo a nivel 2 (1 unidad) arriba y un barranco (nivel 0) en la
        // mitad de abajo.
        val rows = List(18) { r -> (if (r < 9) "2" else "0").repeat(32) }
        val cliffy = ExplorationWorld(
            setOf(RoomCoord(0, 0)), start = RoomCoord(0, 0),
            heights = mapOf(RoomCoord(0, 0) to HeightGrid(rows, ROOM_WIDTH, ROOM_HEIGHT)),
        )
        val game = ExplorationGame(cliffy)
        game.flyTo(8.0, 1.5)
        game.run(3.0)
        // Sobre suelo llano, la sombra a su altura de vuelo.
        assertEquals(ExplorationGame.CLEARANCE, game.shadowY - game.y, 0.06)
        // Cerca del borde (a menos de su altura de vuelo): la sombra ya cae al barranco,
        // 1 unidad (lo que mide el acantilado) más abajo, y se queda ahí.
        game.flyTo(8.0, 3.6)
        game.run(3.0)
        assertEquals(ExplorationGame.CLEARANCE + 1.0, game.shadowY - game.y, 0.06)
        // Ya sobre el barranco, baja planeando hasta su altura de vuelo sobre el suelo de abajo.
        game.flyTo(8.0, 5.5)
        game.run(4.0)
        assertEquals(ExplorationGame.CLEARANCE, game.shadowY - game.y, 0.06)
    }

    @Test
    fun itFacesEightDirections() {
        for ((keys, expected) in listOf(
            (1 to 0) to Heading.East, (1 to 1) to Heading.SouthEast, (0 to 1) to Heading.South,
            (-1 to 1) to Heading.SouthWest, (-1 to 0) to Heading.West, (-1 to -1) to Heading.NorthWest,
            (0 to -1) to Heading.North, (1 to -1) to Heading.NorthEast,
        )) {
            val game = ExplorationGame(world)
            game.keyDirection(keys.first, keys.second)
            game.run(0.4)
            assertEquals(expected, game.heading, "teclas $keys")
        }
    }
}
