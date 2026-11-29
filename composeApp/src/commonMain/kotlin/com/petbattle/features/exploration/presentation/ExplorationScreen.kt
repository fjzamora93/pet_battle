package com.petbattle.features.exploration.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.core.ui.drawSpriteFrame
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.FeedbackBubble
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.features.exploration.domain.ExplorationWorld
import com.petbattle.features.exploration.domain.RoomCoord
import com.petbattle.features.exploration.presentation.game.ExplorationGame
import com.petbattle.features.exploration.presentation.game.Heading
import com.petbattle.features.exploration.presentation.game.ExplorationGame.Companion.BIRD_SIZE
import com.petbattle.features.exploration.presentation.game.ExplorationGame.Companion.ROOM_HEIGHT
import com.petbattle.features.exploration.presentation.game.ExplorationGame.Companion.ROOM_WIDTH
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.BirdAnimation
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.shared_features.pet_species.presentation.spriteScale
import com.petbattle.shared_features.pet_status.application.PetController
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Escala del pájaro arriba del todo de la habitación (abajo es la simétrica, 2 - esta): en la
 * vista ¾ lo de arriba está más lejos.
 */
private const val DEPTH_SCALE_TOP = 0.92

/** Teclas de cada dirección (flechas y WASD). */
private val LeftKeys = setOf(Key.DirectionLeft, Key.A)
private val RightKeys = setOf(Key.DirectionRight, Key.D)
private val UpKeys = setOf(Key.DirectionUp, Key.W)
private val DownKeys = setOf(Key.DirectionDown, Key.S)

/**
 * Modo exploración: la mascota seleccionada vuela por un mapa grande hecho de habitaciones
 * (de momento las del bosque, [forestRooms]). Cada habitación se ve entera, ajustada a la
 * pantalla (con bandas si la proporción no es 16:9). Se mueve tocando o arrastrando hacia
 * donde ir, o con las flechas / WASD; al salir por un borde pasa a la habitación de al lado,
 * si la hay. Aún no hay colisiones: vuela por encima de todo.
 */
@Composable
fun ExplorationScreen(
    controller: PetController,
    onExit: () -> Unit,
    world: ExplorationWorld = forestWorld,
    roomImages: Map<RoomCoord, DrawableResource> = forestRooms,
) {
    PlatformBackHandler(onExit)

    val gameState by controller.gameState.collectAsState()
    val pet = gameState?.active?.takeIf { !it.isEgg }
    // Sin mascota que sacar a explorar (no debería pasar): de vuelta.
    LaunchedEffect(gameState != null && pet == null) { if (gameState != null && pet == null) onExit() }
    if (pet == null) return

    val game = remember(world) { ExplorationGame(world) }
    var frame by remember { mutableLongStateOf(0L) }
    var room by remember { mutableStateOf(game.room) }
    var feedback by remember { mutableStateOf<String?>("Toca donde quieras volar (o usa las flechas)") }

    LaunchedEffect(game) {
        var last = 0L
        var lastBlocked = game.blockedEdge
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.0 else (now - last) / 1e9
                last = now
                game.update(min(dt, 0.1))
                room = game.room
                if (game.blockedEdge != null && game.blockedEdge != lastBlocked) {
                    feedback = "Por aquí aún no hay camino"
                }
                lastBlocked = game.blockedEdge
                frame++
            }
        }
    }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(3_000)
            feedback = null
        }
    }

    val map = imageResource(roomImages.getValue(room))
    val sheet = imageResource(pet.species.sheet)
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val held = remember { mutableSetOf<Key>() }

    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .focusRequester(focus)
                .focusable()
                .onKeyEvent { event ->
                    val k = event.key
                    if (k !in LeftKeys && k !in RightKeys && k !in UpKeys && k !in DownKeys) return@onKeyEvent false
                    when (event.type) {
                        KeyEventType.KeyDown -> held += k
                        KeyEventType.KeyUp -> held -= k
                    }
                    fun axis(minus: Set<Key>, plus: Set<Key>) =
                        (if (held.any { it in plus }) 1 else 0) - (if (held.any { it in minus }) 1 else 0)
                    game.keyDirection(axis(LeftKeys, RightKeys), axis(UpKeys, DownKeys))
                    true
                }
                .pointerInput(game) {
                    // Mientras se mantiene pulsado, el destino sigue al dedo / ratón.
                    awaitPointerEventScope {
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull() ?: continue
                            if (!change.pressed) continue
                            val fit = RoomFit.of(Size(size.width.toFloat(), size.height.toFloat()))
                            val (ux, uy) = fit.toRoom(change.position)
                            game.flyTo(ux, uy)
                        }
                    }
                },
        ) {
            frame // redibuja en cada fotograma
            val fit = RoomFit.of(size)
            drawRect(Color(0xFF0E1A12))
            drawRoom(map, fit)
            drawPet(game, pet.species, sheet, fit)
            if (game.fade > 0) drawRect(Color.Black.copy(alpha = game.fade.toFloat()))
        }

        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            WoodIconButton(GameIcon.Close, "Volver", onExit, Modifier.align(Alignment.TopStart))
            feedback?.let { FeedbackBubble(it, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) }
        }
    }
}

/**
 * Cómo cabe la habitación en la pantalla: [scale] píxeles por unidad y la esquina superior
 * izquierda de la habitación ([left], [top]), centrada.
 */
private data class RoomFit(val scale: Float, val left: Float, val top: Float) {
    fun toScreen(ux: Double, uy: Double) = Offset(left + ux.toFloat() * scale, top + uy.toFloat() * scale)
    fun toRoom(p: Offset): Pair<Double, Double> = ((p.x - left) / scale).toDouble() to ((p.y - top) / scale).toDouble()

    companion object {
        fun of(size: Size): RoomFit {
            val scale = min(size.width / ROOM_WIDTH.toFloat(), size.height / ROOM_HEIGHT.toFloat())
            return RoomFit(
                scale,
                (size.width - ROOM_WIDTH.toFloat() * scale) / 2,
                (size.height - ROOM_HEIGHT.toFloat() * scale) / 2,
            )
        }
    }
}

private fun DrawScope.drawRoom(map: ImageBitmap, fit: RoomFit) {
    drawImage(
        map,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(map.width, map.height),
        dstOffset = IntOffset(fit.left.roundToInt(), fit.top.roundToInt()),
        dstSize = IntSize((ROOM_WIDTH * fit.scale).roundToInt(), (ROOM_HEIGHT * fit.scale).roundToInt()),
        filterQuality = FilterQuality.Medium,
    )
}

/**
 * El pájaro volando (con un ligero vaivén) y su sombra en la superficie de debajo
 * ([ExplorationGame.shadowY]): más pequeña y clara cuanto más lejos cae. Algo más pequeño
 * cuanto más arriba de la pantalla (más al fondo de la vista ¾). [sheet] es la hoja de su
 * especie (con la disposición de [BirdSheet]).
 */
private fun DrawScope.drawPet(game: ExplorationGame, species: PetSpecies, sheet: ImageBitmap, fit: RoomFit) {
    val depth = (DEPTH_SCALE_TOP + (1 - DEPTH_SCALE_TOP) * 2 * game.y / ROOM_HEIGHT).toFloat()
    val side = (BIRD_SIZE * species.spriteScale).toFloat() * fit.scale * depth
    val bob = sin(game.time * 3.0) * 0.08
    val center = fit.toScreen(game.x, game.y + bob)

    val ground = fit.toScreen(game.x, game.shadowY)
    val far = (ExplorationGame.CLEARANCE / max(ExplorationGame.CLEARANCE, game.shadowY - game.y)).toFloat()
    val shadowW = side * 0.45f * sqrt(far)
    drawOval(
        Color.Black.copy(alpha = 0.32f * far),
        Offset(ground.x - shadowW / 2, ground.y - shadowW * 0.11f), Size(shadowW, shadowW * 0.22f),
    )

    // Vista según hacia dónde va, en 8 direcciones (arriba-izquierda es arriba-derecha reflejada).
    val animation = when (game.heading) {
        Heading.North -> BirdAnimation.FlyBack
        Heading.South -> BirdAnimation.FlyFront
        Heading.East -> BirdAnimation.FlyRight
        Heading.West -> BirdAnimation.FlyLeft
        Heading.SouthEast -> BirdAnimation.FlyDownRight
        Heading.SouthWest -> BirdAnimation.FlyDownLeft
        Heading.NorthEast, Heading.NorthWest -> BirdAnimation.FlyUp
    }
    val (col, row) = animation.cell(animation.loopFrame(game.time))
    drawSpriteFrame(
        sheet, BirdSheet.FRAME_SIZE, col, row,
        Offset(center.x - side / 2, center.y - side / 2), side,
        flipX = animation.flipFor(game.facingRight), filterQuality = BirdSheet.FILTER,
    )
}
