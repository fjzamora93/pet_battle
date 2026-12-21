package com.petbattle.features.decoy.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.DuelBackdrop
import com.petbattle.features.combat.presentation.game.DecoyRun
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.drawDuel
import com.petbattle.features.combat.presentation.rememberDuelSprites
import com.petbattle.features.combat.presentation.skillSound
import com.petbattle.core.audio.SoundEffect
import com.petbattle.features.combat.presentation.widgets.SkillBar
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoyWave
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.math.ceil
import kotlin.math.min

/**
 * El minijuego del señuelo (ver DecoyRules): primero se eligen las opciones (señuelos de la primera
 * oleada y vida mínima, que se recuerdan), luego la mascota seleccionada lucha en la arena del duelo
 * contra oleadas de señuelos de madera con sus habilidades equipadas, y al acabar sale el resumen.
 */
@Composable
fun DecoyScreen(controller: PetController, onExit: () -> Unit, onSound: (SoundEffect) -> Unit = {}) {
    val state by controller.gameState.collectAsState()
    val gameState = state ?: return
    val pet = gameState.active?.takeIf { !it.isEgg && !it.species.isChick }
    if (pet == null) {
        LaunchedEffect(Unit) { onExit() }
        return
    }
    // Cada partida es un "intento" nuevo (Otra vez); null mientras se eligen las opciones.
    var run by remember { mutableStateOf<DecoySettings?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val arena = pet.biome.background
    val settings = run
    if (settings == null) {
        DuelBackdrop(arena)
        DecoySetup(
            pet, gameState.decoySettings,
            onStart = {
                controller.setDecoySettings(it)
                run = DecoyRules.clamp(it)
                attempt++
            },
            onBack = onExit,
        )
        return
    }
    // La mascota tal como sale al duelo (en el modo de pruebas, con todo al máximo); se fija al empezar.
    val game = remember(attempt) {
        val player = DuelSetup.player(pet, gameState, testMode = gameState.gameMode != GameMode.normal)
        val decoyRun = DecoyRun(settings) { health -> decoyFighter(player, health) }
        val first = decoyRun.fightersFor(0)
        DuelGame(player, first.first(), waves = listOf(first), decoyRun = decoyRun)
            .apply { onImpact = { skill, element -> skillSound(skill, element)?.let(onSound) } }
    }
    DecoyContent(
        game, pet, arena,
        onFinished = { downed -> controller.finishDecoy(pet.id, downed) },
        onAgain = { run = null },
        onExit = onExit,
        previousRecord = remember(attempt) { pet.decoyRecord },
        testMode = gameState.gameMode != GameMode.normal,
    )
}

/** Un señuelo de madera con [health] de vida: vuela como [player] (sus mismos stats), pero no ataca. */
private fun decoyFighter(player: DuelFighter, health: Int) = DuelFighter(
    name = "Señuelo",
    species = PetSpecies.sparrow,
    level = 0,
    autoSkill = null,
    manualSkill = null,
    element = player.element,
    stats = player.stats,
    health = health.toDouble(),
    decoy = true,
)

/** Texto de una oleada: "2 señuelos × 3 vidas". */
private fun waveLabel(w: DecoyWave) =
    "${w.count} ${if (w.count == 1) "señuelo" else "señuelos"} × ${w.health} ${if (w.health == 1) "vida" else "vidas"}"

/** Las opciones antes de empezar: señuelos de la primera oleada (1 a 10) y vida mínima (1, 2 o 3). */
@Composable
private fun DecoySetup(pet: PetEntity, initial: DecoySettings, onStart: (DecoySettings) -> Unit, onBack: () -> Unit) {
    var count by remember { mutableIntStateOf(initial.startCount) }
    var minHealth by remember { mutableIntStateOf(initial.minHealth) }
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp), contentAlignment = Alignment.Center) {
        WoodPanel(Modifier.widthIn(max = 460.dp)) {
            Column(
                Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedText("El señuelo", GameUi.title(22.sp))
                InsetPanel(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${pet.name} practica la puntería con sus habilidades equipadas. Derriba cada oleada de señuelos de madera en " +
                            "${DecoyRules.WAVE_SECONDS.toInt()} s: cada golpe les quita 1 de vida. Si queda alguno, huye y se acaba.",
                        style = GameUi.bodyText(14.sp), textAlign = TextAlign.Center,
                    )
                    Text("Señuelos de la primera oleada", style = GameUi.text(15.sp, GameUi.Gold))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WoodButton("−", if (count > 1) ({ count-- }) else null)
                        Text("$count", style = GameUi.text(22.sp))
                        WoodButton("+", if (count < DecoyRules.MAX_START_COUNT) ({ count++ }) else null)
                    }
                    Text("Vida mínima de cada señuelo", style = GameUi.text(15.sp, GameUi.Gold))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (h in 1..DecoyRules.MAX_HEALTH) {
                            WoodButton(if (h == minHealth) "[$h]" else "$h", { minHealth = h })
                        }
                    }
                    val preview = (0 until 4).map { DecoyRules.wave(DecoySettings(count, minHealth), it) }
                    Text(
                        "Oleadas: " + preview.joinToString(", ") { "${it.count}×${it.health}" } + "…",
                        style = GameUi.noteText(13.sp),
                    )
                    Text("Récord de ${pet.name}: ${pet.decoyRecord} derribados", style = GameUi.text(14.sp, GameUi.Gold))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WoodButton("Volver", onBack)
                    WoodButton("¡A jugar!", { onStart(DecoySettings(count, minHealth)) }, icon = GameIcon.Play)
                }
            }
        }
    }
}

/** La partida en marcha: la arena, el reloj de la oleada y, al acabar, el resumen. */
@Composable
private fun DecoyContent(
    game: DuelGame,
    pet: PetEntity,
    arena: org.jetbrains.compose.resources.DrawableResource,
    onFinished: (downed: Int) -> Unit,
    onAgain: () -> Unit,
    onExit: () -> Unit,
    previousRecord: Int,
    testMode: Boolean,
) {
    var frame by remember(game) { mutableLongStateOf(0L) }
    var over by remember(game) { mutableStateOf(false) }
    val run = game.decoyRun!!
    LaunchedEffect(game) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.0 else (now - last) / 1e9
                last = now
                game.update(min(dt, 0.05))
                over = game.finished
                frame++
            }
        }
    }
    LaunchedEffect(over) { if (over) onFinished(run.downed) }

    val sprites = rememberDuelSprites(game, arena, listOf(pet), referenceModel = false, decoys = true)
    val text = rememberTextMeasurer()
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(game) {
                // Al tocar, la manual hacia ese punto de la arena (como en el duelo).
                detectTapGestures(onPress = { at ->
                    if (size.height > 0) {
                        val unitsPerPixel = DuelBalance.ARENA_HEIGHT / size.height
                        game.tapManual(at.x * unitsPerPixel, at.y * unitsPerPixel)
                    }
                })
            },
        ) {
            frame // redibuja en cada fotograma
            if (size.height <= 0f) return@Canvas
            val scale = size.height / DuelBalance.ARENA_HEIGHT.toFloat()
            game.resize((size.width / size.height).toDouble(), DuelGame.birdSizeFor(scale.toDouble(), BirdSheet.FRAME_SIZE))
            drawDuel(game, sprites, text, scale = scale)
        }
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            frame // el marcador cambia en cada fotograma
            WoodIconButton(GameIcon.Close, "Salir del señuelo", onExit, Modifier.align(Alignment.TopStart))
            if (!over) {
                // Marcador sobre la arena: superficie oscura, para que se lea sobre cualquier fondo.
                InsetPanel(Modifier.align(Alignment.TopCenter), padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Oleada ${run.waveIndex + 1}: ${waveLabel(run.wave)}", style = GameUi.text(14.sp))
                        when (run.phase) {
                            DecoyRun.Phase.Fighting -> {
                                val left = ceil(game.decoyTimeLeft).toInt()
                                Text(
                                    "Tiempo: $left s · Derribados: ${run.downed}",
                                    style = GameUi.text(14.sp, if (left <= 3) GameUi.Danger else GameUi.Gold),
                                )
                            }
                            DecoyRun.Phase.Pause -> Text("¡Superada! Ahora: ${waveLabel(run.nextWave)}", style = GameUi.text(13.sp, GameUi.Gold))
                            else -> Text("¡Se escapan!", style = GameUi.text(14.sp, GameUi.Danger))
                        }
                    }
                }
                SkillBar(game, frame, onSelect = { game.player.selectManual(it) }, modifier = Modifier.align(Alignment.BottomCenter))
            } else {
                DecoyResult(run, previousRecord, testMode, onAgain, onExit, Modifier.align(Alignment.Center))
            }
        }
    }
}

/** El resumen de la partida: derribados, oleada a la que se llegó, récord y premio. */
@Composable
private fun DecoyResult(run: DecoyRun, previousRecord: Int, testMode: Boolean, onAgain: () -> Unit, onExit: () -> Unit, modifier: Modifier) {
    WoodPanel(modifier.widthIn(max = 420.dp)) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedText("¡Fin de la partida!", GameUi.title(24.sp))
            InsetPanel(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Derribados: ${run.downed}", style = GameUi.text(17.sp))
                Text("Has llegado a la oleada ${run.waveIndex + 1} (${waveLabel(run.wave)})", style = GameUi.bodyText(14.sp), textAlign = TextAlign.Center)
                Text(
                    if (run.downed > previousRecord) "¡Nuevo récord! (antes, $previousRecord)" else "Récord: $previousRecord",
                    style = GameUi.text(15.sp, GameUi.Gold),
                )
                if (!testMode) {
                    val happiness = (DecoyRules.HAPPINESS_PER_DECOY * run.downed).toInt()
                    Text("+$happiness de ánimo · −${DecoyRules.ENERGY_COST.toInt()} de energía", style = GameUi.noteText(14.sp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WoodButton("Otra vez", onAgain, icon = GameIcon.Play)
                WoodButton("Salir", onExit)
            }
        }
    }
}
