package com.petbattle.features.combat.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.features.combat.presentation.game.DuelSprites
import com.petbattle.features.combat.presentation.game.drawDuel
import com.petbattle.features.combat.presentation.widgets.DuelResult
import com.petbattle.features.combat.presentation.widgets.FighterCard
import com.petbattle.resources.Res
import com.petbattle.resources.skill_air
import com.petbattle.resources.skill_earth
import com.petbattle.resources.skill_darkness
import com.petbattle.resources.skill_fire
import com.petbattle.resources.skill_light
import com.petbattle.resources.skill_water
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.presentation.particleSheet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import kotlin.math.min

/** Segundos que se ve el cartel del ganador antes de salir solo del combate. */
private const val RESULT_SECONDS = 4L

/**
 * Combate 1 contra 1: la mascota seleccionada contra un pájaro rival al azar (ver DuelSetup).
 * Es automático (DuelGame): el jugador solo mira, y puede salir en cualquier momento con el
 * botón de cerrar o el de atrás. Al acabar se anuncia el ganador y se vuelve solo al cabo de
 * unos segundos. El duelo no cambia la partida guardada: ni XP, ni oro, ni necesidades.
 */
@Composable
fun CombatScreen(controller: PetController, onExit: () -> Unit) {
    PlatformBackHandler(onExit)

    val gameState by controller.gameState.collectAsState()
    val state = gameState
    val pet = state?.active?.takeIf { !it.isEgg && !it.species.isChick }
    // Sin mascota que pueda luchar (los polluelos no combaten): de vuelta.
    LaunchedEffect(state != null && pet == null) { if (state != null && pet == null) onExit() }
    if (state == null || pet == null) return

    // Los luchadores se fijan al empezar: lo que cambie después en la partida no afecta al duelo.
    val game = remember(pet.id) {
        DuelGame(DuelSetup.player(pet, state), DuelSetup.opponent(pet, nameOf = { it.label }))
    }
    DuelContent(game, pet, onExit)
}

@Composable
private fun DuelContent(game: DuelGame, pet: PetEntity, onExit: () -> Unit) {
    var frame by remember { mutableLongStateOf(0L) }
    var winner by remember { mutableStateOf<DuelSide?>(null) }

    LaunchedEffect(game) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.0 else (now - last) / 1e9
                last = now
                game.update(min(dt, 0.05))
                winner = game.winner
                frame++
            }
        }
    }
    LaunchedEffect(winner) {
        if (winner != null) {
            delay(RESULT_SECONDS * 1000)
            onExit()
        }
    }

    val sprites = rememberDuelSprites(game, pet)
    val text = rememberTextMeasurer()

    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            frame // redibuja en cada fotograma
            if (size.height <= 0f) return@Canvas
            val scale = size.height / DuelBalance.ARENA_HEIGHT.toFloat()
            // Los pájaros, a la resolución de su hoja (lo más grande sin perder nitidez).
            game.resize((size.width / size.height).toDouble(), DuelGame.birdSizeFor(scale.toDouble(), BirdSheet.FRAME_SIZE))
            drawDuel(game, sprites, text, scale = scale)
        }

        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            WoodIconButton(GameIcon.Close, "Salir del combate", onExit, Modifier.align(Alignment.TopStart))
            frame // las barras de vida cambian en cada fotograma
            Row(
                Modifier.align(Alignment.TopCenter).padding(horizontal = 64.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FighterCard(game.player.fighter, game.player.health, isPlayer = true)
                Text("VS", style = GameUi.text(22.sp, GameUi.Gold))
                FighterCard(game.opponent.fighter, game.opponent.health, isPlayer = false)
            }
            winner?.let { side ->
                val fighter: DuelFighter = if (side == DuelSide.Player) game.player.fighter else game.opponent.fighter
                DuelResult(side == DuelSide.Player, fighter.name, onExit, Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun rememberDuelSprites(game: DuelGame, pet: PetEntity): DuelSprites {
    val elements: Map<PetElement, ImageBitmap> = PetElement.entries.associateWith { imageResource(it.particles) }
    // Las hojas propias de las habilidades de los dos (las básicas usan la de su elemento).
    val sheets = (game.player.fighter.skills + game.opponent.fighter.skills).distinct()
        .mapNotNull { skill -> skill.particleSheet?.let { skill.id to imageResource(it) } }
        .toMap()
    return DuelSprites(
        background = imageResource(pet.biome.background),
        birds = mapOf(
            DuelSide.Player to imageResource(game.player.fighter.species.sheet),
            DuelSide.Opponent to imageResource(game.opponent.fighter.species.sheet),
        ),
        sheets = sheets,
        elements = elements,
    )
}

/** Hoja de partícula de cada elemento (la de las habilidades básicas y las capas de estado). */
private val PetElement.particles: DrawableResource
    get() = when (this) {
        PetElement.fire -> Res.drawable.skill_fire
        PetElement.water -> Res.drawable.skill_water
        PetElement.air -> Res.drawable.skill_air
        PetElement.earth -> Res.drawable.skill_earth
        PetElement.darkness -> Res.drawable.skill_darkness
        PetElement.light -> Res.drawable.skill_light
    }
