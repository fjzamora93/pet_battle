package com.petbattle.features.decoy.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.core.audio.SoundEffect
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.DiamondButton
import com.petbattle.design_system.components.FeatherSlot
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.design_system.components.featherRarityLabel
import com.petbattle.design_system.components.formatDuration
import com.petbattle.design_system.components.rememberNowMillis
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.DuelBackdrop
import com.petbattle.features.combat.presentation.game.DecoyRun
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.drawDuel
import com.petbattle.features.combat.presentation.rememberDuelSprites
import com.petbattle.features.combat.presentation.skillSound
import com.petbattle.features.decoy.domain.DecoyCard
import com.petbattle.features.decoy.domain.DecoyChest
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.DecoyModifier
import com.petbattle.features.decoy.domain.DecoyProfile
import com.petbattle.features.decoy.domain.DecoyRewards
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoySpec
import com.petbattle.features.decoy.domain.DecoyWave
import com.petbattle.features.decoy.presentation.widgets.DECOY_HEARTBEAT_SECONDS
import com.petbattle.features.decoy.presentation.widgets.DecoyCardTile
import com.petbattle.design_system.components.ChestImage
import com.petbattle.design_system.components.TreasureChest
import com.petbattle.design_system.components.chestPrizes
import com.petbattle.features.decoy.presentation.widgets.DecoyDailyPicture
import com.petbattle.features.decoy.presentation.widgets.DecoyHeartbeat
import com.petbattle.features.decoy.presentation.widgets.DecoyKindLine
import com.petbattle.features.decoy.presentation.widgets.DecoyModeTile
import com.petbattle.features.decoy.presentation.widgets.DecoyNormalPicture
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.presentation.description
import kotlin.math.ceil
import com.petbattle.design_system.components.ArrowSide
import com.petbattle.design_system.components.tutorialPointer
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import androidx.compose.ui.draw.alpha
import kotlin.math.min
import kotlin.random.Random
import androidx.compose.foundation.layout.width
import androidx.compose.ui.window.Dialog
import com.petbattle.core.ui.gameDialogProperties
import com.petbattle.design_system.components.DuelControls
import com.petbattle.design_system.components.DuelSidebar
import com.petbattle.design_system.components.EquippedSkillsRow
import com.petbattle.design_system.components.FullScreenPanel
import com.petbattle.design_system.components.PetPicker
import com.petbattle.design_system.components.PetSkillsDialog
import com.petbattle.design_system.components.PlayButton
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.CombatControls

/** Cómo empieza una partida: con qué mascota y si es el reto diario. */
private data class DecoyStart(val petId: String, val daily: Boolean)

/**
 * Una partida en marcha: el juego y lo que hay que guardar al acabar. [finish] suma lo conseguido **una
 * sola vez**, se acabe como se acabe: sin vidas, reto superado, saliendo con la X o cerrando el juego.
 */
private class DecoySession(
    private val controller: PetController,
    private val petId: String,
    val game: DuelGame,
    val run: DecoyRun,
    /** El récord que tenía la mascota (modo normal). */
    val previousBest: Int,
) {
    private var saved = false

    /** El cofre ganado (ya sumado a la partida); null si no llega o si aún no ha acabado. */
    var chest by mutableStateOf<DecoyChest?>(null)
        private set

    fun finish() {
        if (saved) return
        saved = true
        game.stopDecoy()
        chest = controller.finishDecoy(petId, run.daily, run.wavesCleared, run.levelReached, run.downedBy.toMap())
    }
}

/**
 * El minijuego del señuelo (ver DecoyRules): primero se elige el modo y con qué mascota, a la vista de las
 * habilidades que lleva equipadas (tocarlas abre su libro para cambiarlas; DecoySetup). En el modo **normal** se
 * pueden cambiar entre oleadas, también en el libro; en el **reto diario**, lo que se cambia es la mascota. Mientras
 * se juega, a la derecha están los mismos controles que en el combate (DuelControls). Al acabar sale el resumen.
 *
 * En la última etapa del **tutorial** (TutorialRules.UPGRADE_STAGE) solo se juega el reto diario con el pájaro
 * guiado: la primera oleada da una pluma ([TutorialFeather]) y se cierra para gastarla.
 */
@Composable
fun DecoyScreen(controller: PetController, onExit: () -> Unit, onSound: (SoundEffect) -> Unit = {}) {
    val state by controller.gameState.collectAsState()
    val gameState = state ?: return
    // Cada partida es un "intento" nuevo (Otra vez); null mientras se eligen las opciones.
    var start by remember { mutableStateOf<DecoyStart?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val chosen = start
    // Con la partida empezada, da igual que mientras tanto se duerma: sigue hasta acabar.
    val pet = if (chosen == null) (gameState.active?.takeIf(DecoyRules::canPlay) ?: gameState.pets.firstOrNull(DecoyRules::canPlay)) else gameState.byId(chosen.petId)
    if (pet == null) {
        LaunchedEffect(Unit) { onExit() }
        return
    }
    val arena = (gameState.active ?: pet).biome.background
    val testMode = gameState.gameMode != GameMode.normal
    // El tutorial al entrar: lo que pase aquí no lo cambia.
    val lessonPet = remember { if (TutorialRules.isUpgradeStage(gameState)) TutorialRules.petOf(gameState)?.id else null }
    if (chosen == null) {
        DuelBackdrop(arena)
        DecoySetup(
            controller, pet, gameState,
            onNormal = { player ->
                start = DecoyStart(player.id, daily = false)
                attempt++
            },
            onDaily = { first ->
                // Gasta el reto gratis (o los diamantes) al empezar: salir no lo devuelve.
                if (controller.startDecoyDaily()) {
                    start = DecoyStart(first.id, daily = true)
                    attempt++
                }
            },
            onBack = onExit,
            lessonPet = lessonPet,
        )
        return
    }
    // La mascota tal como sale al duelo, con las habilidades que lleva equipadas (en el modo de pruebas, con todo al máximo).
    val session = remember(attempt) {
        val player = DuelSetup.player(pet, gameState, testMode = testMode)
        val best = gameState.decoySettings.bestWave[pet.id] ?: 0
        val random = if (chosen.daily) Random(DecoyRules.dailySeed(controller.decoyDay())) else Random.Default
        val run = DecoyRun(
            { spec, speed -> decoyFighter(player, spec, speed) }, random, chosen.daily,
            startLevel = if (chosen.daily) 1 else DecoyRules.startLevel(DecoyRules.scoreOf(pet), best),
            profile = profileFor(pet, player),
        )
        val first = run.fighters().map { it.second }
        val game = DuelGame(player, first.first(), waves = listOf(first), decoyRun = run)
            .apply {
                onImpact = { skill, element -> skillSound(skill, element)?.let(onSound) }
                // Los controles como los dejó el jugador la última vez (los mismos que en el combate).
                manualMovement = gameState.combatControls.manualMovement
                firstSlotManual = gameState.combatControls.firstSlotManual
                autoAttack = gameState.combatControls.autoAttack
            }
        DecoySession(controller, pet.id, game, run, best)
    }
    // Salga como salga de aquí (o si se cierra la ventana), lo conseguido se guarda.
    DisposableEffect(session) {
        controller.beforeExit = session::finish
        onDispose {
            controller.beforeExit = null
            session.finish()
        }
    }
    /** Sale [next] tal como está ahora (en el mismo sitio); las oleadas que aún no se han preparado se ajustan a ella. */
    fun swapTo(next: PetEntity, state: GameStateEntity) {
        val fighter = DuelSetup.player(next, state, testMode = testMode)
        val current = session.game.player.fighter
        fun kit(f: DuelFighter) = listOf(f.petId, f.passiveSkill, f.autoSkill, f.manualSkill, f.upgrades)
        if (kit(fighter) == kit(current)) return
        session.game.decoySwapPlayer(fighter)
        session.run.reprofile(profileFor(next, fighter))
    }
    DecoyContent(
        session, pet, arena,
        team = gameState.pets.filter { DecoyRules.canPlay(it) || it.id == pet.id },
        // El libro de la mascota que juega: al cerrarlo, sale con lo que lleve equipado.
        skillsBook = { onDismiss ->
            PetSkillsDialog(controller, gameState, pet, onDismiss = {
                controller.gameState.value?.let { now -> now.byId(pet.id)?.let { swapTo(it, now) } }
                onDismiss()
            })
        },
        onPet = { swapTo(it, gameState) },
        onControls = controller::rememberCombatControls,
        onMoodTick = controller::playDecoy,
        onAgain = { start = null },
        onExit = onExit,
        lessonFeather = if (lessonPet == null) null else TutorialRules.rewardFeather(pet),
        onLessonFeather = controller::giveTutorialFeather,
    )
}

/**
 * Qué tipos rompe bien [pet] con las activas de [fighter] (y su nivel): las primeras oleadas solo
 * traen de esos (DecoyRules.wave).
 */
private fun profileFor(pet: PetEntity, fighter: DuelFighter): DecoyProfile =
    DecoyProfile.of(pet.progression.level, fighter.skills.map { (it.element ?: fighter.element) to it.range })

/** Un señuelo de [spec]: vuela como [player] (sus mismos stats) a la velocidad de su tipo y de la oleada; no ataca. */
internal fun decoyFighter(player: DuelFighter, spec: DecoySpec, speed: Double) = DuelFighter(
    name = spec.kind.label,
    species = PetSpecies.sparrow,
    level = 0,
    autoSkill = null,
    manualSkill = null,
    element = player.element,
    stats = player.stats,
    health = spec.layers.toDouble(),
    sizeFactor = spec.size,
    speedFactor = spec.kind.speed * speed,
    decoy = true,
)

/**
 * Antes de empezar, a pantalla completa y **todo a la vista**: a la izquierda, los dos modos (con su botón de
 * información: DecoyInfo); en el centro, con quién se juega y, debajo, las habilidades que lleva equipadas (tocarlas
 * abre su libro); a la derecha, el play.
 */
@Composable
private fun DecoySetup(
    controller: PetController,
    pet: PetEntity,
    gameState: GameStateEntity,
    onNormal: (PetEntity) -> Unit,
    onDaily: (PetEntity) -> Unit,
    onBack: () -> Unit,
    /** En el tutorial, el pájaro con el que se juega: solo el reto diario y solo con él. */
    lessonPet: String? = null,
) {
    var daily by remember { mutableStateOf(lessonPet != null) }
    var firstId by remember { mutableStateOf(lessonPet ?: pet.id) }
    // El modo del que se está leyendo la información (null: ninguno; true: el reto diario).
    var info by remember { mutableStateOf<Boolean?>(null) }
    // El libro abierto, con la habilidad del hueco tocado (null: hueco vacío).
    var bookOpen by remember { mutableStateOf(false) }
    var bookSkill by remember { mutableStateOf<PetSkillEntity?>(null) }
    val team = gameState.pets.filter { DecoyRules.canPlay(it) && (lessonPet == null || it.id == lessonPet) }
    val remaining = if (lessonPet != null) 0L else DecoyRules.dailyRemainingMs(gameState.decoySettings, rememberNowMillis())
    val first = team.firstOrNull { it.id == firstId } ?: pet
    FullScreenPanel(
        onBack,
        action = {
            when {
                !daily -> PlayButton({ onNormal(first) }, size = 104.dp)
                remaining == 0L -> PlayButton({ onDaily(first) }, Modifier.tutorialPointer(lessonPet != null, ArrowSide.left), size = 104.dp)
                else -> DiamondButton(
                    "Otra vez", DecoyRules.DAILY_RETRY_DIAMONDS, gameState.diamonds, { onDaily(first) },
                    what = "Otro reto diario ahora mismo.",
                )
            }
        },
    ) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.width(170.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedText("El señuelo", GameUi.title(20.sp))
                DecoyModeTile(
                    "Normal", (gameState.decoySettings.bestWave[first.id] ?: 0).let { if (it > 0) "Récord: nivel $it" else "¡Aguanta!" }, Color(0xFF4F8F4A),
                    !daily, { if (lessonPet == null) daily = false }, { info = false }, Modifier.weight(1f).fillMaxWidth().alpha(if (lessonPet == null) 1f else 0.45f),
                ) { DecoyNormalPicture() }
                DecoyModeTile(
                    "Reto diario", if (remaining == 0L) "¡Disponible!" else "Gratis en ${formatDuration(remaining)}", Color(0xFF7A4FB0),
                    daily, { daily = true }, { info = true }, Modifier.weight(1f).fillMaxWidth(),
                ) { DecoyDailyPicture() }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedText(if (daily) "¿Con quién empiezas?" else "¿Con quién juegas?", GameUi.title(20.sp))
                InsetPanel(Modifier.fillMaxWidth().weight(1f)) {
                    PetPicker(team, { it.id == first.id }, { firstId = it.id }, Modifier.fillMaxSize())
                }
                InsetPanel(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Habilidades de ${first.name} · toca una para cambiarla", style = GameUi.text(13.sp, GameUi.Gold))
                    EquippedSkillsRow(first, GameRules.isManualSlotUnlocked(gameState), onOpen = {
                        // En el tutorial ya las lleva puestas: solo se señala el play.
                        if (lessonPet == null) {
                            bookSkill = it
                            bookOpen = true
                        }
                    })
                }
            }
        }
    }
    if (bookOpen) PetSkillsDialog(controller, gameState, first, onDismiss = { bookOpen = false }, initialSelected = bookSkill)
    info?.let { DecoyInfo(it, first, gameState) { info = null } }
}

/** Las reglas de un modo ([daily]: el reto diario), con las que tocan a [pet]: salen con el botón de información de cada uno. */
@Composable
private fun DecoyInfo(daily: Boolean, pet: PetEntity, gameState: GameStateEntity, onDismiss: () -> Unit) {
    GameDialog(onDismiss = onDismiss, title = if (daily) "Reto diario" else "Partida normal", maxWidth = 440.dp) {
        val lines = if (daily) listOf(
            "${DecoyRules.DAILY_WAVES} oleadas de señuelos, las mismas todo el día.",
            "Cofre con pluma desde la oleada ${DecoyRewards.DAILY_MIN_WAVES}: cuantas más superes, mejor.",
            "Entre oleadas puedes cambiar de mascota.",
            "Uno gratis cada ${DecoyRules.DAILY_COOLDOWN_MS / 3_600_000} horas; repetirlo antes cuesta ${DecoyRules.DAILY_RETRY_DIAMONDS} diamantes.",
        ) else {
            val best = gameState.decoySettings.bestWave[pet.id] ?: 0
            listOf(
                "Aguanta todas las oleadas que puedas: cada vez son más difíciles.",
                "${pet.name} empieza en el nivel ${DecoyRules.startLevel(DecoyRules.scoreOf(pet), best)}" + if (best > 0) " (su récord es el $best)." else ".",
                "Cofre al superar ${DecoyRules.NORMAL_GOAL} oleadas.",
                "Entre oleadas puedes cambiar sus habilidades.",
            )
        }
        for (line in lines) Text("· $line", style = GameUi.bodyText(15.sp))
    }
}

/**
 * La partida en marcha: la arena y, a su derecha, la barra lateral con el marcador y los controles, como en el combate;
 * encima, la pausa entre oleadas y, al acabar, el resumen.
 */
@Composable
private fun DecoyContent(
    session: DecoySession,
    pet: PetEntity,
    arena: org.jetbrains.compose.resources.DrawableResource,
    team: List<PetEntity>,
    /** El libro de habilidades de la mascota que juega; se le pasa qué hacer al cerrarlo. */
    skillsBook: @Composable (onDismiss: () -> Unit) -> Unit,
    onPet: (PetEntity) -> Unit,
    /** Los controles de la barra lateral han cambiado: se recuerdan. */
    onControls: (CombatControls) -> Unit,
    onMoodTick: () -> Unit,
    onAgain: () -> Unit,
    onExit: () -> Unit,
    /** En el tutorial, la pluma que da la primera oleada ([onLessonFeather] la guarda); null fuera de él. */
    lessonFeather: FeatherEntity? = null,
    onLessonFeather: () -> Unit = {},
) {
    val game = session.game
    val run = session.run
    var frame by remember(game) { mutableLongStateOf(0L) }
    var over by remember(game) { mutableStateOf(false) }
    // En la pausa, abierto lo que se cambia: las habilidades (normal) o la mascota (reto diario).
    var picking by remember(game) { mutableStateOf(false) }
    LaunchedEffect(game) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.0 else (now - last) / 1e9
                last = now
                game.update(min(dt, 0.05))
                // Ánimo por tiempo jugado: cada tanda de segundos de oleada (no las pausas), al momento y para todas.
                if (!game.finished && (run.phase == DecoyRun.Phase.Fighting || run.phase == DecoyRun.Phase.Escaping)) {
                    run.playedSeconds += min(dt, 0.05)
                    if (run.playedSeconds >= DecoyRules.HAPPINESS_TICK_SECONDS) {
                        run.playedSeconds -= DecoyRules.HAPPINESS_TICK_SECONDS
                        run.moodGained += DecoyRules.HAPPINESS_PER_TICK
                        onMoodTick()
                    }
                }
                over = game.finished
                frame++
            }
        }
    }
    LaunchedEffect(over) { if (over) session.finish() }
    // El tutorial: superada la primera oleada, la pluma es suya aunque cierre el juego de golpe.
    val rewarded = lessonFeather != null && !over && run.phase == DecoyRun.Phase.Pause
    LaunchedEffect(rewarded) { if (rewarded) onLessonFeather() }

    // En el reto diario puede salir cualquiera del equipo: se cargan los dibujos de todas.
    val sprites = rememberDuelSprites(game, arena, if (run.daily) team + pet else listOf(pet), referenceModel = false, decoys = true)
    val text = rememberTextMeasurer()
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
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
                    // Niebla y noche (modificadores de la oleada), por encima de la arena.
                    if (run.phase == DecoyRun.Phase.Fighting) {
                        when (run.wave.modifier) {
                            DecoyModifier.fog -> {
                                val at = Offset(game.player.x.toFloat() * scale, game.player.y.toFloat() * scale)
                                val radius = (game.birdSize * 3.2).toFloat() * scale
                                drawRect(
                                    Brush.radialGradient(
                                        0f to Color.Transparent, 0.55f to Color(0x99D8DCE0), 1f to Color(0xF2C8CDD2),
                                        center = at, radius = radius,
                                    ),
                                )
                            }
                            DecoyModifier.night -> drawRect(Color(0x7A0A1030))
                            else -> Unit
                        }
                    }
                }
                val left = game.decoyTimeLeft
                if (!over && run.phase == DecoyRun.Phase.Fighting && left > 0.0 && left <= DECOY_HEARTBEAT_SECONDS) {
                    DecoyHeartbeat(left, Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 28.dp))
                }
            }
            DuelSidebar {
                DecoyHud(game, run, frame)
                DuelControls(game, frame, onControls, Modifier.fillMaxWidth().weight(1f).padding(bottom = 4.dp))
            }
        }
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            if (over) {
                DecoyResult(run, session.chest, session.previousBest, onAgain, onExit, Modifier.align(Alignment.Center))
            } else if (rewarded && lessonFeather != null) {
                TutorialFeather(lessonFeather, Modifier.align(Alignment.Center))
            } else if (run.phase == DecoyRun.Phase.Pause) {
                // Lo que cambia en la pausa (cartas cogidas, siguiente oleada) también va por parámetro.
                DecoyPause(run, run.round, run.cards.size, run.nextWave, onChange = { picking = true }, modifier = Modifier.align(Alignment.Center))
            }
            // La X acaba la partida con todo lo conseguido y enseña el resumen; desde él, sale.
            WoodIconButton(
                GameIcon.Close, "Salir del señuelo",
                {
                    if (!over) session.finish()
                    // En el tutorial, con la pluma en la mano, sale directamente: sin resumen.
                    if (over || rewarded) onExit()
                },
                Modifier.align(Alignment.TopStart).tutorialPointer(rewarded, ArrowSide.right),
            )
        }
        if (picking && !over) {
            if (run.daily) {
                Dialog(onDismissRequest = { picking = false }, properties = gameDialogProperties(dismissOnClickOutside = false)) {
                    FullScreenPanel(onBack = { picking = false }, action = {}) {
                        OutlinedText("Cambiar de mascota", GameUi.title(20.sp))
                        InsetPanel(Modifier.fillMaxWidth().weight(1f)) {
                            PetPicker(
                                team, { it.id == game.player.fighter.petId },
                                {
                                    onPet(it)
                                    picking = false
                                },
                                Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            } else {
                skillsBook { picking = false }
            }
        }
    }
}

/** En el tutorial, al superar la primera oleada: la pluma que se gana y que hay que cerrar para gastarla. */
@Composable
internal fun TutorialFeather(feather: FeatherEntity, modifier: Modifier) {
    WoodPanel(modifier.widthIn(max = 420.dp)) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedText("¡Has ganado una pluma!", GameUi.title(22.sp))
            InsetPanel(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FeatherSlot(feather, count = null, size = 84.dp)
                Text("Pluma ${featherRarityLabel(feather.rarity).lowercase()} ${"★".repeat(feather.rarity)}", style = GameUi.text(16.sp, GameUi.Gold))
                Text("Cierra el señuelo para gastarla en el libro de habilidades.", style = GameUi.bodyText(15.sp), textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * El marcador, arriba en la barra lateral: la oleada, el tiempo que queda y las vidas.
 * [frame] solo está para que se redibuje.
 */
@Composable
private fun DecoyHud(game: DuelGame, run: DecoyRun, frame: Long) {
    frame // hay que leerlo: si no se usa, Compose da el marcador por igual y el reloj se queda parado
    Text(waveTitle(run, run.round), style = GameUi.text(13.sp, GameUi.Gold))
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        val left = ceil(game.decoyTimeLeft).toInt()
        val fighting = run.phase == DecoyRun.Phase.Fighting
        Text(if (fighting) "$left s" else "–", style = GameUi.text(20.sp, if (fighting && left <= DECOY_HEARTBEAT_SECONDS) GameUi.Danger else GameUi.TextLight))
        Text("♥ ${run.lives}", style = GameUi.text(16.sp, Color(0xFFFF7A7A)))
    }
}

/** "Oleada 3 de 20" en el reto diario; "Oleada 3 · nivel 12" en el normal. */
private fun waveTitle(run: DecoyRun, round: Int) =
    if (run.daily) "Oleada $round de ${run.goal}" else "Oleada $round · nivel ${run.startLevel + round - 1}"

/** Texto de los tipos de una oleada, agrupados: el retrato, cuántos y las capas (y el aviso de los nuevos). */
@Composable
private fun WavePreview(wave: DecoyWave, seen: Set<DecoyKind>) {
    // Con muchos tipos, más pequeños: caben todos sin desplazarse.
    val small = wave.kinds.size > 5
    for (kind in wave.kinds) {
        val of = wave.decoys.filter { it.kind == kind }
        DecoyKindLine(kind, of.size, of.maxOf { it.layers }, isNew = kind !in seen, small = small)
    }
    wave.modifier?.let { Text("${it.label}: ${it.hint}", style = GameUi.text(13.sp, Color(0xFF9AD0FF))) }
}

/**
 * La pausa entre oleadas. Si toca carta, primero se elige (se marca una y se confirma); luego, cómo ha
 * ido, lo que viene y el cambio de habilidades o de mascota ([onChange]). [round], [cardsTaken] y [next]
 * son del [run]: van aparte para que se redibuje cuando cambian.
 */
@Composable
internal fun DecoyPause(run: DecoyRun, round: Int, cardsTaken: Int, next: DecoyWave, onChange: () -> Unit, modifier: Modifier) {
    if (run.cardChoices.isNotEmpty()) {
        DecoyCardPicker(run, round, modifier)
        return
    }
    // Dos columnas, para que quepa todo sin desplazarse: cómo ha ido y lo que viene.
    WoodPanel(modifier.widthIn(max = 740.dp)) {
        Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedText(if (run.lastLost > 0) "Oleada $round aguantada" else "¡Oleada $round superada!", GameUi.title(19.sp))
                InsetPanel(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (run.lastLost > 0) Text("Se han escapado: −${run.lastLost} ♥", style = GameUi.text(14.sp, GameUi.Gold))
                    if (run.lastGained > 0) Text("+${run.lastGained} ♥ de premio", style = GameUi.text(14.sp, GameUi.Gold))
                    Text("♥ ${run.lives}", style = GameUi.text(18.sp, Color(0xFFFF7A7A)))
                    ChestProgress(run, round)
                    if (cardsTaken > 0) {
                        Text(
                            "Cartas: " + run.cards.groupingBy { it }.eachCount().entries.joinToString(", ") { (c, n) -> if (n > 1) "${c.label} ×$n" else c.label },
                            style = GameUi.noteText(12.sp), textAlign = TextAlign.Center,
                        )
                    }
                }
                if (run.daily) WoodButton("Cambiar de mascota", onChange, Modifier.fillMaxWidth(), icon = GameIcon.Release)
                else WoodButton("Habilidades", onChange, Modifier.fillMaxWidth(), icon = GameIcon.Skills)
                WoodButton("Siguiente oleada", { run.next() }, Modifier.fillMaxWidth(), icon = GameIcon.Play)
            }
            InsetPanel(Modifier.weight(1.6f), verticalArrangement = Arrangement.spacedBy(if (next.kinds.size > 5) 1.dp else 4.dp)) {
                Text("Siguiente: ${waveTitle(run, round + 1).lowercase()} (${next.seconds.toInt()} s)", style = GameUi.text(14.sp, GameUi.Gold))
                WavePreview(next, run.seen)
            }
        }
    }
}

/** Lo que falta para el cofre (en el reto diario, que ya se ha ganado y que mejora). */
@Composable
private fun ChestProgress(run: DecoyRun, round: Int) {
    val needed = if (run.daily) DecoyRewards.DAILY_MIN_WAVES else run.goal
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChestImage(34.dp)
        Text(
            when {
                round < needed -> "Cofre: $round de $needed oleadas"
                else -> "¡Cofre ganado!"
            },
            style = GameUi.bodyText(13.sp),
        )
    }
}

/** Cada 5 oleadas: todas las cartas que quedan, para elegir una. Se marca tocándola y se confirma con el botón. */
@Composable
internal fun DecoyCardPicker(run: DecoyRun, round: Int, modifier: Modifier) {
    var selected by remember(round) { mutableStateOf<DecoyCard?>(null) }
    WoodPanel(modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedText("¡$round oleadas! Elige una carta", GameUi.title(20.sp))
            // Todas en una fila, repartiéndose el ancho.
            InsetPanel(padding = PaddingValues(horizontal = 4.dp)) {
                Row {
                    for (card in run.cardChoices) {
                        DecoyCardTile(
                            card, selected == card, dimmed = selected != null && selected != card, onClick = { selected = card },
                            Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
            val card = selected
            WoodButton(
                if (card == null) "Toca una carta" else "Quedarme con ${card.label}",
                card?.let { { run.pick(it) } }, icon = if (card == null) null else GameIcon.Play,
            )
        }
    }
}

/** El resumen de la partida: oleadas, derribados, récord (modo normal), premios y el cofre. */
@Composable
internal fun DecoyResult(run: DecoyRun, chest: DecoyChest?, previousBest: Int, onAgain: () -> Unit, onExit: () -> Unit, modifier: Modifier) {
    var opened by remember { mutableStateOf(false) }
    WoodPanel(modifier.widthIn(max = if (chest == null) 460.dp else 620.dp)) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedText(
                when {
                    run.daily && run.wavesCleared >= run.goal -> "¡Reto superado!"
                    run.lives <= 0 -> "¡Sin vidas!"
                    else -> "Partida terminada"
                },
                GameUi.title(24.sp),
            )
            // Dos columnas, para que quepa sin desplazarse: cómo ha ido y el cofre.
            Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                InsetPanel(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (run.daily) {
                        Text("Oleadas superadas: ${run.wavesCleared} de ${run.goal}", style = GameUi.text(17.sp), textAlign = TextAlign.Center)
                    } else {
                        Text("Oleadas superadas: ${run.wavesCleared}", style = GameUi.text(17.sp), textAlign = TextAlign.Center)
                        Text(
                            if (run.levelReached > previousBest) "¡Nuevo récord: nivel ${run.levelReached}!" else "Récord: nivel $previousBest",
                            style = GameUi.text(15.sp, GameUi.Gold),
                        )
                    }
                    Text("Señuelos derribados: ${run.downed}", style = GameUi.bodyText(14.sp))
                    if (run.moodGained > 0) Text("+${run.moodGained.toInt()} de ánimo para todas tus mascotas", style = GameUi.noteText(14.sp), textAlign = TextAlign.Center)
                    if (chest == null) {
                        val needed = if (run.daily) DecoyRewards.DAILY_MIN_WAVES else run.goal
                        Text("Hay cofre desde las $needed oleadas.", style = GameUi.noteText(13.sp))
                    }
                }
                if (chest != null) {
                    InsetPanel(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Ya está sumado aunque no se abra.
                        val prizes = remember(chest) { chestPrizes(ChestReward(chest.gold, chest.energyBars, chest.rareTreats, packs = listOfNotNull(chest.pack)), chest.feather) }
                        TreasureChest(opened, prizes, { opened = true }, size = 96.dp)
                        if (!opened) WoodButton("Abrir el cofre", { opened = true })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WoodButton("Otra vez", onAgain, icon = GameIcon.Play)
                WoodButton("Salir", onExit)
            }
        }
    }
}
