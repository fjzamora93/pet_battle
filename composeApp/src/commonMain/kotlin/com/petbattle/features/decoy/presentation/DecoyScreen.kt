package com.petbattle.features.decoy.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.petbattle.features.combat.presentation.widgets.SkillBar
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
import com.petbattle.features.decoy.presentation.widgets.DecoyChestImage
import com.petbattle.features.decoy.presentation.widgets.DecoyDailyPicture
import com.petbattle.features.decoy.presentation.widgets.DecoyHeartbeat
import com.petbattle.features.decoy.presentation.widgets.DecoyKindLine
import com.petbattle.features.decoy.presentation.widgets.DecoyModeTile
import com.petbattle.features.decoy.presentation.widgets.DecoyNormalPicture
import com.petbattle.features.decoy.presentation.widgets.DecoyPetTile
import com.petbattle.features.decoy.presentation.widgets.DecoySkillRow
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.shared_features.pet_status.domain.entities.DecoyLoadout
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

/** Las habilidades elegidas para una partida del señuelo. */
private data class DecoyPick(val passive: PetSkillEntity?, val auto: PetSkillEntity, val manual: PetSkillEntity?) {
    fun toLoadout() = DecoyLoadout(passive?.id, auto.id, manual?.id)
}

/** Cómo empieza una partida: con qué mascota y habilidades y si es el reto diario. */
private data class DecoyStart(val petId: String, val pick: DecoyPick, val daily: Boolean)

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
 * El minijuego del señuelo (ver DecoyRules): primero se elige el modo. En el **normal** juega la mascota
 * seleccionada, con las habilidades que se elijan de entre las que conoce (se recuerdan, y se pueden
 * cambiar entre oleadas). En el **reto diario** se empieza con la mascota que se quiera, con sus
 * habilidades equipadas, y se puede cambiar de mascota entre oleadas. Al acabar sale el resumen.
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
    val pet = if (chosen == null) gameState.active?.takeIf(DecoyRules::canPlay) else gameState.byId(chosen.petId)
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
            pet, gameState,
            onNormal = { pick ->
                val settings = controller.gameState.value?.decoySettings ?: gameState.decoySettings
                controller.setDecoySettings(settings.copy(loadouts = settings.loadouts + (pet.id to pick.toLoadout())))
                start = DecoyStart(pet.id, pick, daily = false)
                attempt++
            },
            onDaily = { first ->
                // Gasta el reto gratis (o los diamantes) al empezar: salir no lo devuelve.
                if (controller.startDecoyDaily()) {
                    start = DecoyStart(first.id, equippedPick(first, gameState), daily = true)
                    attempt++
                }
            },
            onBack = onExit,
            lessonPet = lessonPet,
        )
        return
    }
    // La mascota tal como sale al duelo (en el modo de pruebas, con todo al máximo) con las habilidades elegidas.
    val base = remember(attempt) { DuelSetup.player(pet, gameState, testMode = testMode) }
    val session = remember(attempt) {
        val player = withPick(base, chosen.pick)
        val best = gameState.decoySettings.bestWave[pet.id] ?: 0
        val random = if (chosen.daily) Random(DecoyRules.dailySeed(controller.decoyDay())) else Random.Default
        val run = DecoyRun(
            { spec, speed -> decoyFighter(player, spec, speed) }, random, chosen.daily,
            startLevel = if (chosen.daily) 1 else DecoyRules.startLevel(DecoyRules.scoreOf(pet), best),
            profile = profileFor(pet, player),
        )
        val first = run.fighters().map { it.second }
        val game = DuelGame(player, first.first(), waves = listOf(first), decoyRun = run)
            .apply { onImpact = { skill, element -> skillSound(skill, element)?.let(onSound) } }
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
    DecoyContent(
        session, pet, arena,
        available = remember(attempt) { availableSkills(pet, gameState) },
        team = gameState.pets.filter { DecoyRules.canPlay(it) || it.id == pet.id },
        onSkills = { pick ->
            val fighter = withPick(base, pick)
            session.game.decoySwapPlayer(fighter)
            // Las oleadas que aún no se han preparado se ajustan a las habilidades nuevas.
            session.run.reprofile(profileFor(pet, fighter))
        },
        onPet = { next ->
            val fighter = DuelSetup.player(next, gameState, testMode = testMode)
            session.game.decoySwapPlayer(fighter)
            session.run.reprofile(profileFor(next, fighter))
        },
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

/** Las habilidades que [pet] lleva equipadas (las del reto diario). */
private fun equippedPick(pet: PetEntity, gameState: GameStateEntity): DecoyPick {
    val fighter = DuelSetup.player(pet, gameState)
    return DecoyPick(fighter.passiveSkill, fighter.autoSkill ?: PetSkillsCatalog.basicAttackFor(pet.progression), fighter.manualSkill)
}

/** [base] con las habilidades de [pick]. */
private fun withPick(base: DuelFighter, pick: DecoyPick) =
    base.copy(passiveSkill = pick.passive, autoSkill = pick.auto, manualSkill = pick.manual)

/** Las habilidades de combate que puede usar [pet] en el modo de la partida: las pasivas y las activas. */
private fun availableSkills(pet: PetEntity, gameState: GameStateEntity): Pair<List<PetSkillEntity>, List<PetSkillEntity>> {
    val p = pet.progression
    val types = PetSkillsCatalog.typesOf(p)
    val usable = PetSkillsCatalog.combatSkills
        .filter { PetSkillsCatalog.canEquip(p, it, gameState.gameMode) }
        // Las de sus elementos primero.
        .sortedBy { s -> types.indexOf(s.element).let { if (it < 0) types.size else it } }
    return usable.filter(PetSkillsCatalog::isPassive) to usable.filterNot(PetSkillsCatalog::isPassive)
}

/** Lo elegido la última vez (si aún puede usarlo) o, si no, lo que lleva equipado. */
private fun initialPick(pet: PetEntity, gameState: GameStateEntity): DecoyPick {
    val (passives, actives) = availableSkills(pet, gameState)
    val p = pet.progression
    val saved = gameState.decoySettings.loadouts[pet.id]
    fun find(list: List<PetSkillEntity>, id: String?) = list.firstOrNull { it.id == id }
    val auto = find(actives, saved?.auto) ?: find(actives, PetSkillsCatalog.autoSkillFor(p).id)
        ?: actives.firstOrNull() ?: PetSkillsCatalog.basicAttackFor(p)
    val manual = (if (saved != null) find(actives, saved.manual) else find(actives, p.manualSkillId))?.takeIf { it != auto }
    val passive = if (saved != null) find(passives, saved.passive) else find(passives, p.passiveSkillId)
    return DecoyPick(passive, auto, manual)
}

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

/** Las tres filas para elegir pasiva, automática y manual (la automática no puede quedar vacía). */
@Composable
private fun LoadoutPicker(
    passives: List<PetSkillEntity>,
    actives: List<PetSkillEntity>,
    pick: DecoyPick,
    onPick: (DecoyPick) -> Unit,
) {
    DecoySkillRow("Pasiva", passives, pick.passive, { onPick(pick.copy(passive = it)) }, allowNone = true)
    DecoySkillRow(
        "Automática", actives, pick.auto,
        { s -> if (s != null) onPick(pick.copy(auto = s, manual = pick.manual?.takeIf { it != s })) },
        allowNone = false,
    )
    DecoySkillRow(
        "Manual (tocando la arena)", actives, pick.manual, { onPick(pick.copy(manual = it)) },
        allowNone = true, disabled = setOf(pick.auto),
    )
}

/** Fila de mascotas para elegir la que sale en el reto diario. */
@Composable
private fun PetRow(pets: List<PetEntity>, selected: String?, onPick: (PetEntity) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (p in pets) DecoyPetTile(p, p.id == selected, { onPick(p) })
    }
}

/**
 * Antes de empezar: el modo (dos botones grandes) y lo de cada uno: en el normal, el récord y las
 * habilidades; en el reto diario, lo que falta para el próximo gratis y la mascota con la que se empieza.
 */
@Composable
private fun DecoySetup(
    pet: PetEntity,
    gameState: GameStateEntity,
    onNormal: (DecoyPick) -> Unit,
    onDaily: (PetEntity) -> Unit,
    onBack: () -> Unit,
    /** En el tutorial, el pájaro con el que se juega: solo el reto diario y solo con él. */
    lessonPet: String? = null,
) {
    var daily by remember { mutableStateOf(lessonPet != null) }
    var pick by remember { mutableStateOf(initialPick(pet, gameState)) }
    var firstId by remember { mutableStateOf(lessonPet ?: pet.id) }
    val (passives, actives) = remember { availableSkills(pet, gameState) }
    val team = gameState.pets.filter { DecoyRules.canPlay(it) && (lessonPet == null || it.id == lessonPet) }
    val remaining = if (lessonPet != null) 0L else DecoyRules.dailyRemainingMs(gameState.decoySettings, rememberNowMillis())
    val first = team.firstOrNull { it.id == firstId } ?: pet
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), contentAlignment = Alignment.Center) {
        WoodPanel(Modifier.widthIn(max = 620.dp)) {
            Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedText("El señuelo", GameUi.title(22.sp))
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DecoyModeTile(
                            "Normal", "¡Aguanta con ${pet.name}!", Color(0xFF4F8F4A),
                            !daily, { if (lessonPet == null) daily = false }, Modifier.weight(1f).fillMaxHeight().alpha(if (lessonPet == null) 1f else 0.45f),
                        ) { DecoyNormalPicture() }
                        DecoyModeTile(
                            "Reto diario", if (remaining == 0L) "¡Disponible!" else "Gratis en ${formatDuration(remaining)}", Color(0xFF7A4FB0),
                            daily, { daily = true }, Modifier.weight(1f).fillMaxHeight(),
                        ) { DecoyDailyPicture() }
                    }
                    InsetPanel(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (daily) DailyInfo(remaining, team, first.id) { firstId = it.id }
                        else {
                            val best = gameState.decoySettings.bestWave[pet.id] ?: 0
                            val from = DecoyRules.startLevel(DecoyRules.scoreOf(pet), best)
                            Text(
                                (if (best > 0) "Récord: nivel $best · " else "") + "Empiezas en el nivel $from · Cofre a las ${DecoyRules.NORMAL_GOAL} oleadas",
                                style = GameUi.text(14.sp, GameUi.Gold),
                            )
                            LoadoutPicker(passives, actives, pick, { pick = it })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    WoodButton("Volver", onBack)
                    when {
                        !daily -> WoodButton("¡A jugar!", { onNormal(pick) }, icon = GameIcon.Play)
                        remaining == 0L -> WoodButton(
                            "¡Empezar el reto!", { onDaily(first) }, Modifier.tutorialPointer(lessonPet != null, ArrowSide.right), icon = GameIcon.Play,
                        )
                        else -> DiamondButton(
                            "Jugar otra vez", DecoyRules.DAILY_RETRY_DIAMONDS, gameState.diamonds, { onDaily(first) },
                            what = "Otro reto diario ahora mismo.",
                        )
                    }
                }
            }
        }
    }
}

/** Lo del reto diario antes de empezar: las reglas, cuándo toca el próximo gratis y con quién se empieza. */
@Composable
private fun DailyInfo(remaining: Long, team: List<PetEntity>, selected: String, onPick: (PetEntity) -> Unit) {
    Text(
        "${DecoyRules.DAILY_WAVES} oleadas · Cofre con pluma desde la ${DecoyRewards.DAILY_MIN_WAVES}: cuantas más, mejor",
        style = GameUi.text(14.sp, GameUi.Gold),
    )
    if (remaining > 0L) Text("Próximo reto gratis en ${formatDuration(remaining)}", style = GameUi.bodyText(14.sp))
    Text("¿Con quién empiezas?", style = GameUi.text(14.sp))
    PetRow(team, selected, onPick)
}

/** La partida en marcha: la arena, el marcador, la pausa entre oleadas y, al acabar, el resumen. */
@Composable
private fun DecoyContent(
    session: DecoySession,
    pet: PetEntity,
    arena: org.jetbrains.compose.resources.DrawableResource,
    available: Pair<List<PetSkillEntity>, List<PetSkillEntity>>,
    team: List<PetEntity>,
    onSkills: (DecoyPick) -> Unit,
    onPet: (PetEntity) -> Unit,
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
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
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
            if (!over) {
                // [frame] se les pasa para que se redibujen: el juego es siempre el mismo objeto y, sin
                // él, Compose se los salta y el reloj no baja.
                Column(Modifier.align(Alignment.TopCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                    DecoyHud(game, run, frame)
                    val left = game.decoyTimeLeft
                    if (run.phase == DecoyRun.Phase.Fighting && left > 0.0 && left <= DECOY_HEARTBEAT_SECONDS) {
                        DecoyHeartbeat(left, Modifier.padding(top = 28.dp))
                    }
                }
                if (rewarded && lessonFeather != null) {
                    TutorialFeather(lessonFeather, Modifier.align(Alignment.Center))
                } else if (run.phase == DecoyRun.Phase.Pause) {
                    // Lo que cambia en la pausa (cartas cogidas, siguiente oleada) también va por parámetro.
                    DecoyPause(run, run.round, run.cards.size, run.nextWave, onChange = { picking = true }, modifier = Modifier.align(Alignment.Center))
                } else {
                    SkillBar(game, frame, onSelect = { game.player.selectManual(it) }, modifier = Modifier.align(Alignment.BottomCenter))
                }
            } else {
                DecoyResult(run, session.chest, session.previousBest, onAgain, onExit, Modifier.align(Alignment.Center))
            }
        }
        if (picking && !over) {
            val current = game.player.fighter
            if (run.daily) {
                GameDialog(onDismiss = { picking = false }, title = "Cambiar de mascota", maxWidth = 620.dp) {
                    PetRow(team, current.petId) {
                        if (it.id != current.petId) onPet(it)
                        picking = false
                    }
                }
            } else {
                var pick by remember(game.player) {
                    mutableStateOf(DecoyPick(current.passiveSkill, current.autoSkill ?: available.second.first(), current.manualSkill))
                }
                GameDialog(
                    onDismiss = { picking = false },
                    title = "Cambiar habilidades",
                    maxWidth = 520.dp,
                    actions = {
                        WoodButton("Cancelar", { picking = false })
                        WoodButton("Cambiar", {
                            onSkills(pick)
                            picking = false
                        }, icon = GameIcon.Play)
                    },
                ) { LoadoutPicker(available.first, available.second, pick, { pick = it }) }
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
 * El marcador: solo la oleada y el tiempo que queda (las vidas van bajo la mascota: DuelRenderer).
 * [frame] solo está para que se redibuje.
 */
@Composable
private fun DecoyHud(game: DuelGame, run: DecoyRun, frame: Long) {
    frame // hay que leerlo: si no se usa, Compose da el marcador por igual y el reloj se queda parado
    InsetPanel(padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (run.daily) waveTitle(run, run.round) else "Oleada ${run.round}", style = GameUi.text(16.sp))
            if (run.phase == DecoyRun.Phase.Fighting) {
                val left = ceil(game.decoyTimeLeft).toInt()
                Text("$left s", style = GameUi.text(22.sp, if (left <= DECOY_HEARTBEAT_SECONDS) GameUi.Danger else GameUi.Gold))
            }
        }
    }
}

/** "Oleada 3 de 20" en el reto diario; "Oleada 3 · nivel 12" en el normal. */
private fun waveTitle(run: DecoyRun, round: Int) =
    if (run.daily) "Oleada $round de ${run.goal}" else "Oleada $round · nivel ${run.startLevel + round - 1}"

/** Texto de los tipos de una oleada, agrupados: el retrato, cuántos y las capas (y el aviso de los nuevos). */
@Composable
private fun WavePreview(wave: DecoyWave, seen: Set<DecoyKind>) {
    for (kind in wave.kinds) {
        val of = wave.decoys.filter { it.kind == kind }
        DecoyKindLine(kind, of.size, of.maxOf { it.layers }, isNew = kind !in seen)
    }
    wave.modifier?.let { Text("${it.label}: ${it.hint}", style = GameUi.text(13.sp, Color(0xFF9AD0FF))) }
}

/**
 * La pausa entre oleadas. Si toca carta, primero se elige (se marca una y se confirma); luego, cómo ha
 * ido, lo que viene y el cambio de habilidades o de mascota ([onChange]). [round], [cardsTaken] y [next]
 * son del [run]: van aparte para que se redibuje cuando cambian.
 */
@Composable
private fun DecoyPause(run: DecoyRun, round: Int, cardsTaken: Int, next: DecoyWave, onChange: () -> Unit, modifier: Modifier) {
    if (run.cardChoices.isNotEmpty()) {
        DecoyCardPicker(run, round, modifier)
        return
    }
    WoodPanel(modifier.widthIn(max = 560.dp)) {
        Column(
            Modifier.heightIn(max = 560.dp).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedText(if (run.lastLost > 0) "Oleada $round aguantada" else "¡Oleada $round superada!", GameUi.title(20.sp))
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InsetPanel(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val news = buildList {
                        if (run.lastLost > 0) add("Se han escapado: −${run.lastLost} ♥")
                        if (run.lastGained > 0) add("+${run.lastGained} ♥ de premio")
                    }
                    if (news.isNotEmpty()) Text(news.joinToString(" · "), style = GameUi.text(14.sp, GameUi.Gold))
                    Text("♥ ${run.lives}", style = GameUi.text(18.sp, Color(0xFFFF7A7A)))
                    ChestProgress(run, round)
                    if (cardsTaken > 0) {
                        Text(
                            "Cartas: " + run.cards.groupingBy { it }.eachCount().entries.joinToString(", ") { (c, n) -> if (n > 1) "${c.label} ×$n" else c.label },
                            style = GameUi.noteText(12.sp), textAlign = TextAlign.Center,
                        )
                    }
                }
                InsetPanel(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Siguiente: ${waveTitle(run, round + 1).lowercase()} (${next.seconds.toInt()} s)", style = GameUi.text(14.sp, GameUi.Gold))
                    WavePreview(next, run.seen)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (run.daily) WoodButton("Cambiar de mascota", onChange, icon = GameIcon.Release)
                else WoodButton("Habilidades", onChange, icon = GameIcon.Skills)
                WoodButton("Siguiente oleada", { run.next() }, icon = GameIcon.Play)
            }
        }
    }
}

/** Lo que falta para el cofre (en el reto diario, que ya se ha ganado y que mejora). */
@Composable
private fun ChestProgress(run: DecoyRun, round: Int) {
    val needed = if (run.daily) DecoyRewards.DAILY_MIN_WAVES else run.goal
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DecoyChestImage(34.dp)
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
            InsetPanel(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState())) {
                    for (card in run.cardChoices) {
                        DecoyCardTile(card, selected == card, dimmed = selected != null && selected != card, onClick = { selected = card })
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
    WoodPanel(modifier.widthIn(max = 460.dp)) {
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
            InsetPanel(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (run.daily) {
                    Text("Oleadas superadas: ${run.wavesCleared} de ${run.goal}", style = GameUi.text(18.sp))
                } else {
                    Text("Oleadas superadas: ${run.wavesCleared}", style = GameUi.text(18.sp))
                    Text(
                        if (run.levelReached > previousBest) "¡Nuevo récord: nivel ${run.levelReached}!" else "Récord: nivel $previousBest",
                        style = GameUi.text(15.sp, GameUi.Gold),
                    )
                }
                Text("Señuelos derribados: ${run.downed}", style = GameUi.bodyText(14.sp))
                if (run.moodGained > 0) Text("+${run.moodGained.toInt()} de ánimo para todas tus mascotas", style = GameUi.noteText(14.sp))
                if (chest != null) ChestReveal(chest, opened) { opened = true }
                else {
                    val needed = if (run.daily) DecoyRewards.DAILY_MIN_WAVES else run.goal
                    Text("Hay cofre desde las $needed oleadas.", style = GameUi.noteText(13.sp))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WoodButton("Otra vez", onAgain, icon = GameIcon.Play)
                WoodButton("Salir", onExit)
            }
        }
    }
}

/** El cofre del final: cerrado, con su botón; al abrirlo, lo que traía (ya está sumado aunque no se abra). */
@Composable
private fun ChestReveal(chest: DecoyChest, opened: Boolean, onOpen: () -> Unit) {
    DecoyChestImage(96.dp, open = opened)
    if (!opened) {
        WoodButton("Abrir el cofre", onOpen)
        return
    }
    chest.feather?.let { feather ->
        FeatherSlot(feather, count = null, size = 72.dp)
        Text("Pluma ${featherRarityLabel(feather.rarity).lowercase()} ${"★".repeat(feather.rarity)}", style = GameUi.text(16.sp, GameUi.Gold))
    }
    Text(ChestReward(chest.gold, chest.energyBars, chest.rareTreats, packs = listOfNotNull(chest.pack)).description(), style = GameUi.bodyText(14.sp))
    if (chest.pack != null) Text("Ábrelo en la tienda, en Cartas.", style = GameUi.noteText(13.sp))
}
