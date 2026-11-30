package com.petbattle.features.combat.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.petbattle.features.combat.presentation.widgets.DuelSidebarWidth
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.input.pointer.pointerInput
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
import com.petbattle.features.combat.presentation.widgets.ManualSkillIndicator
import com.petbattle.features.combat.presentation.widgets.RivalSkillsDialog
import com.petbattle.features.combat.presentation.widgets.TestModeDialog
import com.petbattle.resources.Res
import com.petbattle.resources.skill_air
import com.petbattle.resources.skill_earth
import com.petbattle.resources.skill_darkness
import com.petbattle.resources.skill_fire
import com.petbattle.resources.skill_light
import com.petbattle.resources.skill_water
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.particleSheet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import kotlin.math.min

/** Segundos que se ve el cartel del ganador antes de salir solo del combate. */
private const val RESULT_SECONDS = 4L

/**
 * Combate 1 contra 1: la mascota seleccionada contra un pájaro rival al azar (ver DuelSetup).
 * Los pájaros vuelan y lanzan su habilidad automática solos (DuelGame); el jugador lanza la
 * manual (si la tiene equipada) tocando la pantalla, hacia el punto tocado. Puede salir en
 * cualquier momento con el botón de cerrar o el de atrás. Antes de empezar pregunta si se lucha
 * en modo de prueba (tu mascota con todos sus stats al máximo; ver DuelSetup.player) y, si lo
 * es, deja elegir las dos habilidades del rival (RivalSkillsDialog). Al acabar se anuncia el ganador y se vuelve solo al cabo de
 * unos segundos. Aparte del oro, el duelo no cambia la partida guardada: ni XP ni necesidades.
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

    // Hasta que se responde si es de prueba (null), no empieza el duelo.
    var testMode by remember(pet.id) { mutableStateOf<Boolean?>(null) }
    // En el modo de prueba, las habilidades del rival que elige el jugador (null: aún no).
    var rivalSkills by remember(pet.id) { mutableStateOf<Pair<PetSkillEntity, PetSkillEntity?>?>(null) }
    val chosen = testMode ?: return TestModeDialog { testMode = it }
    if (chosen && rivalSkills == null) return RivalSkillsDialog { auto, manual -> rivalSkills = auto to manual }

    // Los luchadores se fijan al empezar: lo que cambie después en la partida no afecta al duelo.
    val game = remember(pet.id, chosen, rivalSkills) {
        DuelGame(
            DuelSetup.player(pet, state, testMode = chosen),
            DuelSetup.opponent(pet, nameOf = { it.label }, skills = rivalSkills),
        )
    }
    DuelContent(game, pet, onExit, onFinished = { won -> controller.rewardDuel(won) })
}

/** El duelo en marcha; al acabar avisa una sola vez con [onFinished] (si ha ganado tu mascota). */
@Composable
private fun DuelContent(game: DuelGame, pet: PetEntity, onExit: () -> Unit, onFinished: (won: Boolean) -> Unit) {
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
        val side = winner ?: return@LaunchedEffect
        // El oro del duelo, una sola vez (gane o pierda, sea de prueba o no).
        onFinished(side == DuelSide.Player)
        delay(RESULT_SECONDS * 1000)
        onExit()
    }

    val sprites = rememberDuelSprites(game, pet)
    val text = rememberTextMeasurer()

    // La arena a la izquierda y, a la derecha y fuera de ella, la barra lateral con las fichas.
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(game) {
                    // Al tocar (en cuanto baja el dedo), la manual hacia ese punto de la arena.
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
                // Los pájaros, a la resolución de su hoja (lo más grande sin perder nitidez).
                game.resize((size.width / size.height).toDouble(), DuelGame.birdSizeFor(scale.toDouble(), BirdSheet.FRAME_SIZE))
                drawDuel(game, sprites, text, scale = scale)
            }

            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
                WoodIconButton(GameIcon.Close, "Salir del combate", onExit, Modifier.align(Alignment.TopStart))
                frame // el aro de la manual cambia en cada fotograma
                game.player.fighter.manualSkill?.takeIf { winner == null }?.let { skill ->
                    ManualSkillIndicator(skill, game.player.manualReadyFraction, Modifier.align(Alignment.BottomCenter))
                }
                winner?.let { side ->
                    val fighter: DuelFighter = if (side == DuelSide.Player) game.player.fighter else game.opponent.fighter
                    val won = side == DuelSide.Player
                    DuelResult(won, fighter.name, GameRules.duelGold(won), onExit, Modifier.align(Alignment.Center))
                }
            }
        }
        // Barra lateral: el rival arriba y tu mascota abajo.
        Column(
            Modifier.width(DuelSidebarWidth).fillMaxHeight().background(GameUi.WoodDark)
                .safeDrawingPadding().padding(6.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            frame // las fichas cambian en cada fotograma
            FighterCard(game.opponent, game.hitDamage(game.opponent.fighter), isPlayer = false)
            FighterCard(game.player, game.hitDamage(game.player.fighter), isPlayer = true)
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
