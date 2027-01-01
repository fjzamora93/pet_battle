package com.petbattle.features.decoy.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.alpha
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
import com.petbattle.design_system.components.ArrowSide
import com.petbattle.design_system.components.ChestImage
import com.petbattle.design_system.components.DiamondButton
import com.petbattle.design_system.components.DuelSidebar
import com.petbattle.design_system.components.EquippedSkillsRow
import com.petbattle.design_system.components.FeatherSlot
import com.petbattle.design_system.components.FullScreenPanel
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.PetPicker
import com.petbattle.design_system.components.PetSkillsDialog
import com.petbattle.design_system.components.PlayButton
import com.petbattle.design_system.components.TreasureChest
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.design_system.components.chestPrizes
import com.petbattle.design_system.components.featherRarityLabel
import com.petbattle.design_system.components.formatDuration
import com.petbattle.design_system.components.rememberNowMillis
import com.petbattle.design_system.components.tutorialPointer
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.DuelBackdrop
import com.petbattle.features.combat.presentation.skillSound
import com.petbattle.features.decoy.domain.DecoyChest
import com.petbattle.features.decoy.domain.DecoyDefenseRules
import com.petbattle.features.decoy.domain.DecoyMaps
import com.petbattle.features.decoy.domain.DecoyModifier
import com.petbattle.features.decoy.domain.DecoyProfile
import com.petbattle.features.decoy.domain.DecoyRewards
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.game.DecoyDefense
import com.petbattle.features.decoy.game.DecoyTower
import com.petbattle.features.decoy.presentation.widgets.DECOY_HEARTBEAT_SECONDS
import com.petbattle.features.decoy.presentation.widgets.DecoyDailyPicture
import com.petbattle.features.decoy.presentation.widgets.DecoyHeartbeat
import com.petbattle.features.decoy.presentation.widgets.DecoyModeTile
import com.petbattle.features.decoy.presentation.widgets.DecoyNormalPicture
import com.petbattle.features.decoy.presentation.widgets.DecoyTeamStrip
import com.petbattle.features.decoy.presentation.widgets.DecoyTowerPanel
import com.petbattle.features.decoy.presentation.widgets.DecoyWaveCompact
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/**
 * Una partida en marcha: el juego y lo que hay que guardar al acabar. [finish] suma lo conseguido **una sola vez**, se
 * acabe como se acabe: sin vidas, reto superado, saliendo con la X o cerrando el juego.
 */
private class DecoySession(
    private val controller: PetController,
    val game: DecoyDefense,
    /** El récord que tenía el equipo (modo normal). */
    val previousBest: Int,
) {
    private var saved = false

    /** El cofre ganado (ya sumado a la partida); null si no llega o si aún no ha acabado. */
    var chest by mutableStateOf<DecoyChest?>(null)
        private set

    fun finish() {
        if (saved) return
        saved = true
        game.stop()
        chest = controller.finishDecoy(DecoyRules.TEAM_RECORD, game.daily, game.wavesCleared, game.levelReached, game.downedBy.toMap())
    }
}

/**
 * El minijuego del señuelo como **defensa de la torre** (DecoyDefense): primero se elige el modo, a la vista del equipo
 * (tocar una mascota enseña sus habilidades; tocarlas abre su libro). Luego, en el mapa, se colocan las mascotas en los
 * puntos de apoyo pagando oro y se les compran mejoras; ellas atacan solas.
 *
 * En la última etapa del **tutorial** (TutorialRules.UPGRADE_STAGE) solo se juega el reto diario con el pájaro guiado: la
 * primera oleada da una pluma ([TutorialFeather]) y se cierra para gastarla.
 */
@Composable
fun DecoyScreen(controller: PetController, onExit: () -> Unit, onSound: (SoundEffect) -> Unit = {}) {
    val state by controller.gameState.collectAsState()
    val gameState = state ?: return
    var daily by remember { mutableStateOf<Boolean?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    // El tutorial al entrar: lo que pase aquí no lo cambia.
    val lessonPet = remember { if (TutorialRules.isUpgradeStage(gameState)) TutorialRules.petOf(gameState)?.id else null }
    // El equipo al entrar en cada partida: las que pueden jugar (en el tutorial, solo el pájaro guiado).
    val team = remember(attempt, daily == null) {
        gameState.pets.filter { DecoyRules.canPlay(it) && (lessonPet == null || it.id == lessonPet) }
    }
    if (team.isEmpty()) {
        LaunchedEffect(Unit) { onExit() }
        return
    }
    val arena = (gameState.active ?: team.first()).biome.background
    val testMode = gameState.gameMode != GameMode.normal
    val chosen = daily
    if (chosen == null) {
        DuelBackdrop(arena)
        DecoySetup(
            controller, team, gameState,
            onNormal = {
                daily = false
                attempt++
            },
            onDaily = {
                // Gasta el reto gratis (o los diamantes) al empezar: salir no lo devuelve.
                if (controller.startDecoyDaily()) {
                    daily = true
                    attempt++
                }
            },
            onBack = onExit,
            lesson = lessonPet != null,
        )
        return
    }
    val session = remember(attempt) {
        val fighters = team.map { DuelSetup.player(it, gameState, testMode = testMode) }
        val best = gameState.decoySettings.bestWave[DecoyRules.TEAM_RECORD] ?: 0
        val random = if (chosen) Random(DecoyRules.dailySeed(controller.decoyDay())) else Random.Default
        val game = DecoyDefense(
            // El reto diario, el del día; el normal, uno y otro por turnos.
            map = if (chosen) DecoyMaps.pick(random) else DecoyMaps.all[(attempt - 1).mod(DecoyMaps.all.size)],
            team = fighters,
            random = random,
            daily = chosen,
            startLevel = if (chosen) 1 else DecoyRules.startLevel(DecoyRules.teamScore(team), best),
            profile = profileFor(team, fighters),
        ).apply { onImpact = { skill, element -> skillSound(skill, element)?.let(onSound) } }
        DecoySession(controller, game, best)
    }
    // Salga como salga de aquí (o si se cierra la ventana), lo conseguido se guarda.
    DisposableEffect(session) {
        controller.beforeExit = session::finish
        onDispose {
            controller.beforeExit = null
            session.finish()
        }
    }
    DecoyContent(
        session, arena, team,
        onMoodTick = controller::playDecoy,
        onAgain = { daily = null },
        onExit = onExit,
        lessonFeather = if (lessonPet == null) null else TutorialRules.rewardFeather(team.first()),
        onLessonFeather = controller::giveTutorialFeather,
    )
}

/**
 * Qué tipos rompe bien el equipo con todas sus activas (y el nivel de la mejor mascota): las primeras oleadas solo traen
 * de esos (DecoyRules.wave).
 */
private fun profileFor(team: List<PetEntity>, fighters: List<DuelFighter>): DecoyProfile =
    DecoyProfile.of(team.maxOf { it.progression.level }, fighters.flatMap { f -> f.skills.map { (it.element ?: f.element) to it.range } })

/**
 * Antes de empezar, a pantalla completa y **todo a la vista**: a la izquierda, los dos modos (con su botón de información:
 * DecoyInfo); en el centro, el equipo que defiende y las habilidades de la mascota tocada (tocarlas abre su libro); a la
 * derecha, el play.
 */
@Composable
private fun DecoySetup(
    controller: PetController,
    team: List<PetEntity>,
    gameState: GameStateEntity,
    onNormal: () -> Unit,
    onDaily: () -> Unit,
    onBack: () -> Unit,
    /** En el tutorial: solo el reto diario. */
    lesson: Boolean = false,
) {
    var daily by remember { mutableStateOf(lesson) }
    var shownId by remember { mutableStateOf(team.first().id) }
    var info by remember { mutableStateOf<Boolean?>(null) }
    var bookOpen by remember { mutableStateOf(false) }
    var bookSkill by remember { mutableStateOf<PetSkillEntity?>(null) }
    val remaining = if (lesson) 0L else DecoyRules.dailyRemainingMs(gameState.decoySettings, rememberNowMillis())
    val shown = team.firstOrNull { it.id == shownId } ?: team.first()
    val best = gameState.decoySettings.bestWave[DecoyRules.TEAM_RECORD] ?: 0
    FullScreenPanel(
        onBack,
        action = {
            when {
                !daily -> PlayButton(onNormal, size = 104.dp)
                remaining == 0L -> PlayButton(onDaily, Modifier.tutorialPointer(lesson, ArrowSide.left), size = 104.dp)
                else -> DiamondButton(
                    "Otra vez", DecoyRules.DAILY_RETRY_DIAMONDS, gameState.diamonds, onDaily,
                    what = "Otro reto diario ahora mismo.",
                )
            }
        },
    ) {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.width(170.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedText("El señuelo", GameUi.title(20.sp))
                DecoyModeTile(
                    "Normal", if (best > 0) "Récord: nivel $best" else "¡Aguanta!", Color(0xFF4F8F4A),
                    !daily, { if (!lesson) daily = false }, { info = false }, Modifier.weight(1f).fillMaxWidth().alpha(if (lesson) 0.45f else 1f),
                ) { DecoyNormalPicture() }
                DecoyModeTile(
                    "Reto diario", if (remaining == 0L) "¡Disponible!" else "Gratis en ${formatDuration(remaining)}", Color(0xFF7A4FB0),
                    daily, { daily = true }, { info = true }, Modifier.weight(1f).fillMaxWidth(),
                ) { DecoyDailyPicture() }
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedText("Tu equipo", GameUi.title(20.sp))
                InsetPanel(Modifier.fillMaxWidth().weight(1f)) {
                    PetPicker(team, { it.id == shown.id }, { shownId = it.id }, Modifier.fillMaxSize())
                }
                InsetPanel(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Habilidades de ${shown.name} · toca una para cambiarla", style = GameUi.text(13.sp, GameUi.Gold))
                    EquippedSkillsRow(shown, GameRules.isManualSlotUnlocked(gameState), onOpen = {
                        if (!lesson) {
                            bookSkill = it
                            bookOpen = true
                        }
                    })
                }
            }
        }
    }
    if (bookOpen) PetSkillsDialog(controller, gameState, shown, onDismiss = { bookOpen = false }, initialSelected = bookSkill)
    info?.let { DecoyInfo(it, team, gameState) { info = null } }
}

/** Las reglas de un modo ([daily]: el reto diario): salen con el botón de información de cada uno. */
@Composable
private fun DecoyInfo(daily: Boolean, team: List<PetEntity>, gameState: GameStateEntity, onDismiss: () -> Unit) {
    GameDialog(onDismiss = onDismiss, title = if (daily) "Reto diario" else "Partida normal", maxWidth = 460.dp) {
        val common = listOf(
            "Coloca tus mascotas en las ramas, las rocas y el suelo: atacan solas.",
            "Cada capa que rompes da oro: gástalo en más mascotas o en sus mejoras.",
        )
        val lines = if (daily) common + listOf(
            "${DecoyRules.DAILY_WAVES} oleadas, las mismas todo el día.",
            "Cofre con pluma desde la oleada ${DecoyRewards.DAILY_MIN_WAVES}.",
            "Uno gratis cada ${DecoyRules.DAILY_COOLDOWN_MS / 3_600_000} horas; antes cuesta ${DecoyRules.DAILY_RETRY_DIAMONDS} diamantes.",
        ) else {
            val best = gameState.decoySettings.bestWave[DecoyRules.TEAM_RECORD] ?: 0
            common + listOf(
                "Aguanta todas las oleadas que puedas.",
                "Empiezas en el nivel ${DecoyRules.startLevel(DecoyRules.teamScore(team), best)}" + if (best > 0) " (récord: $best)." else ".",
                "Cofre al superar ${DecoyRules.NORMAL_GOAL} oleadas.",
            )
        }
        for (line in lines) Text("· $line", style = GameUi.bodyText(15.sp))
    }
}

/**
 * La partida en marcha: el mapa, con la fila del equipo arriba para colocarlo (abajo taparía los puntos del suelo), y a su derecha la barra lateral con el
 * marcador y, según lo que se toque, las mejoras de una mascota o lo que viene en la siguiente oleada.
 */
@Composable
private fun DecoyContent(
    session: DecoySession,
    arena: org.jetbrains.compose.resources.DrawableResource,
    team: List<PetEntity>,
    onMoodTick: () -> Unit,
    onAgain: () -> Unit,
    onExit: () -> Unit,
    lessonFeather: FeatherEntity? = null,
    onLessonFeather: () -> Unit = {},
) {
    val game = session.game
    var frame by remember(game) { mutableLongStateOf(0L) }
    var over by remember(game) { mutableStateOf(false) }
    // La mascota elegida para colocar (id) y la colocada que se está mirando.
    var placing by remember(game) { mutableStateOf<String?>(null) }
    var selected by remember(game) { mutableStateOf<DecoyTower?>(null) }
    LaunchedEffect(game) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.0 else min((now - last) / 1e9, 0.05)
                last = now
                game.update(dt)
                // Ánimo por tiempo jugado: cada tanda de segundos de oleada (no las pausas), al momento y para todas.
                if (!game.finished && (game.phase == DecoyDefense.Phase.Fighting || game.phase == DecoyDefense.Phase.Escaping)) {
                    game.playedSeconds += dt
                    if (game.playedSeconds >= DecoyRules.HAPPINESS_TICK_SECONDS) {
                        game.playedSeconds -= DecoyRules.HAPPINESS_TICK_SECONDS
                        game.moodGained += DecoyRules.HAPPINESS_PER_TICK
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
    val rewarded = lessonFeather != null && !over && game.phase == DecoyDefense.Phase.Pause
    LaunchedEffect(rewarded) { if (rewarded) onLessonFeather() }

    val sprites = rememberDecoySprites(arena, game.team)
    val text = rememberTextMeasurer()
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Canvas(
                    Modifier.fillMaxSize().pointerInput(game) {
                        detectTapGestures(onTap = { at ->
                            if (size.height <= 0) return@detectTapGestures
                            val unitsPerPixel = DuelBalance.ARENA_HEIGHT / size.height
                            val x = at.x * unitsPerPixel
                            val y = at.y * unitsPerPixel
                            val perch = game.map.perches.indices.minByOrNull { hypot(game.perchX(it) - x, game.perchY(it) - DecoyDefenseRules.BIRD_SIZE * 0.4 - y) }
                                ?.takeIf { hypot(game.perchX(it) - x, game.perchY(it) - DecoyDefenseRules.BIRD_SIZE * 0.4 - y) < DecoyDefenseRules.BIRD_SIZE * 0.8 }
                            val pet = placing
                            when {
                                perch != null && pet != null && game.towerAt(perch) == null -> {
                                    if (game.place(pet, perch)) {
                                        placing = null
                                        selected = game.towerAt(perch)
                                    }
                                }
                                perch != null && game.towerAt(perch) != null -> {
                                    selected = game.towerAt(perch)
                                    placing = null
                                }
                                else -> {
                                    selected = null
                                    placing = null
                                }
                            }
                        })
                    },
                ) {
                    frame // redibuja en cada fotograma
                    if (size.height <= 0f) return@Canvas
                    val scale = size.height / DuelBalance.ARENA_HEIGHT.toFloat()
                    game.resize((size.width / size.height).toDouble())
                    drawDecoyDefense(game, sprites, text, scale, DecoyPointer(placing != null, selected))
                    // Niebla y noche (modificadores de la oleada), por encima de todo.
                    if (game.phase == DecoyDefense.Phase.Fighting) {
                        when (game.wave.modifier) {
                            DecoyModifier.fog -> {
                                // Solo se ve cerca de las mascotas colocadas.
                                drawRect(Color(0xB8C8CDD2))
                                for (t in game.towers) {
                                    val at = Offset(game.towerX(t).toFloat() * scale, game.towerY(t).toFloat() * scale)
                                    val radius = (DecoyDefenseRules.BIRD_SIZE * 3.2).toFloat() * scale
                                    drawCircle(Brush.radialGradient(0f to Color(0x66FFFFFF), 1f to Color.Transparent, center = at, radius = radius), radius, at)
                                }
                            }
                            DecoyModifier.night -> drawRect(Color(0x7A0A1030))
                            else -> Unit
                        }
                    }
                }
                val left = game.timeLeft
                if (!over && game.phase == DecoyDefense.Phase.Fighting && left > 0.0 && left <= DECOY_HEARTBEAT_SECONDS) {
                    DecoyHeartbeat(left, Modifier.align(Alignment.TopCenter).safeDrawingPadding().padding(top = 80.dp))
                }
                // La última oleada, arriba en el centro, mientras se prepara la siguiente.
                if (!over && game.phase == DecoyDefense.Phase.Pause) {
                    WaveBanner(game, Modifier.align(Alignment.TopCenter).padding(top = 66.dp))
                }
                if (!over) {
                    DecoyTeamStrip(
                        game, team, frame, placing,
                        onPick = { id ->
                            selected = null
                            placing = if (placing == id) null else id
                        },
                        onPlaced = { id -> selected = game.towerOf(id); placing = null },
                        modifier = Modifier.align(Alignment.TopStart).padding(top = 4.dp, start = 60.dp, end = 8.dp),
                    )
                }
            }
            DuelSidebar {
                DecoyHud(game, frame)
                val tower = selected
                if (tower != null) {
                    DecoyTowerPanel(game, tower, frame, onClose = { selected = null }, modifier = Modifier.fillMaxWidth().weight(1f))
                } else {
                    DecoyNextPanel(game, frame, placing != null, Modifier.fillMaxWidth().weight(1f))
                }
                // Empezar o seguir: siempre a la vista, también mirando las mejoras de una mascota.
                if (game.phase == DecoyDefense.Phase.Setup || game.phase == DecoyDefense.Phase.Pause) {
                    WoodButton(
                        if (game.phase == DecoyDefense.Phase.Setup) "¡Empezar!" else "Siguiente",
                        if (game.towers.isEmpty()) null else ({ game.next() }), Modifier.fillMaxWidth(), icon = GameIcon.Play,
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            if (over) {
                DecoyResult(game, session.chest, session.previousBest, onAgain, onExit, Modifier.align(Alignment.Center))
            } else if (rewarded && lessonFeather != null) {
                TutorialFeather(lessonFeather, Modifier.align(Alignment.Center))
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
                size = 44.dp,
            )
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

/** "Oleada 3 de 20" en el reto diario; "Oleada 3 · nivel 12" en el normal. */
private fun waveTitle(game: DecoyDefense, round: Int) =
    if (game.daily) "Oleada $round de ${game.goal}" else "Oleada $round · nivel ${game.startLevel + round - 1}"

/** El marcador, arriba en la barra lateral: la oleada, el tiempo, las vidas y el oro. [frame] solo está para que se redibuje. */
@Composable
private fun DecoyHud(game: DecoyDefense, frame: Long) {
    frame // hay que leerlo: si no, Compose da el marcador por igual y el reloj se queda parado
    Text(waveTitle(game, game.round), style = GameUi.text(13.sp, GameUi.Gold))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        val fighting = game.phase == DecoyDefense.Phase.Fighting
        val left = ceil(game.timeLeft).toInt()
        Text(if (fighting) "$left s" else "–", style = GameUi.text(18.sp, if (fighting && left <= DECOY_HEARTBEAT_SECONDS) GameUi.Danger else GameUi.TextLight))
        Text("♥ ${game.lives}", style = GameUi.text(16.sp, Color(0xFFFF7A7A)))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            GameIconImage(GameIcon.Coin, 16.dp)
            Text("${game.gold}", style = GameUi.text(16.sp, GameUi.Gold))
        }
    }
}

/** Cómo ha ido la última oleada, en una franja sobre el mapa durante la pausa. */
@Composable
private fun WaveBanner(game: DecoyDefense, modifier: Modifier) {
    WoodPanel(modifier) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedText(if (game.lastLost > 0) "Oleada ${game.round} aguantada" else "¡Oleada ${game.round} superada!", GameUi.title(15.sp))
            if (game.lastLost > 0) Text("−${game.lastLost} ♥", style = GameUi.text(14.sp, Color(0xFFFF7A7A)))
            if (game.lastGained > 0) Text("+${game.lastGained} ♥", style = GameUi.text(14.sp, GameUi.Success))
        }
    }
}

/**
 * La barra lateral sin ninguna mascota elegida: qué hacer, lo que viene y lo que falta para el cofre.
 * [placing]: hay una mascota elegida para colocar.
 */
@Composable
private fun DecoyNextPanel(game: DecoyDefense, frame: Long, placing: Boolean, modifier: Modifier) {
    frame
    val waiting = game.phase == DecoyDefense.Phase.Setup || game.phase == DecoyDefense.Phase.Pause
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        InsetPanel(Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            when {
                placing -> Text("Toca un punto dorado del mapa para colocarla.", style = GameUi.bodyText(13.sp))
                game.towers.isEmpty() -> Text("Elige una mascota de abajo y colócala.", style = GameUi.bodyText(13.sp))
                waiting -> {
                    val next = if (game.phase == DecoyDefense.Phase.Setup) game.wave else game.nextWave
                    Text("Siguiente (${next.seconds.toInt()} s):", style = GameUi.text(12.sp, GameUi.Gold))
                    DecoyWaveCompact(next, game.seen)
                }
                else -> Text("Toca una mascota para mejorarla.", style = GameUi.bodyText(13.sp))
            }
            if (waiting) ChestLine(game)
        }
    }
}

/** Lo que falta para el cofre. */
@Composable
private fun ChestLine(game: DecoyDefense) {
    val needed = if (game.daily) DecoyRewards.DAILY_MIN_WAVES else game.goal
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ChestImage(26.dp)
        Text(if (game.wavesCleared < needed) "${game.wavesCleared} de $needed" else "¡Cofre ganado!", style = GameUi.bodyText(12.sp))
    }
}

/** El resumen de la partida: oleadas, derribados, récord (modo normal), ánimo y el cofre. */
@Composable
internal fun DecoyResult(game: DecoyDefense, chest: DecoyChest?, previousBest: Int, onAgain: () -> Unit, onExit: () -> Unit, modifier: Modifier) {
    var opened by remember { mutableStateOf(false) }
    WoodPanel(modifier.widthIn(max = if (chest == null) 460.dp else 620.dp)) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedText(
                when {
                    game.daily && game.wavesCleared >= game.goal -> "¡Reto superado!"
                    game.lives <= 0 -> "¡Sin vidas!"
                    else -> "Partida terminada"
                },
                GameUi.title(24.sp),
            )
            Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                InsetPanel(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (game.daily) {
                        Text("Oleadas superadas: ${game.wavesCleared} de ${game.goal}", style = GameUi.text(17.sp), textAlign = TextAlign.Center)
                    } else {
                        Text("Oleadas superadas: ${game.wavesCleared}", style = GameUi.text(17.sp), textAlign = TextAlign.Center)
                        Text(
                            if (game.levelReached > previousBest) "¡Nuevo récord: nivel ${game.levelReached}!" else "Récord: nivel $previousBest",
                            style = GameUi.text(15.sp, GameUi.Gold),
                        )
                    }
                    Text("Señuelos derribados: ${game.downed}", style = GameUi.bodyText(14.sp))
                    if (game.moodGained > 0) Text("+${game.moodGained.toInt()} de ánimo para todas tus mascotas", style = GameUi.noteText(14.sp), textAlign = TextAlign.Center)
                    if (chest == null) {
                        val needed = if (game.daily) DecoyRewards.DAILY_MIN_WAVES else game.goal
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
