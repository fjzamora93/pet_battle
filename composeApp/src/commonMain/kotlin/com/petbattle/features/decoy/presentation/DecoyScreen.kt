package com.petbattle.features.decoy.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import com.petbattle.design_system.components.FolderTabs
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.OutlinedText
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
import com.petbattle.features.combat.presentation.widgets.SkillBar
import com.petbattle.features.decoy.domain.DecoyModifier
import com.petbattle.features.decoy.domain.DecoyProfile
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoySpec
import com.petbattle.features.decoy.domain.DecoyWave
import com.petbattle.features.decoy.presentation.widgets.DecoyCardTile
import com.petbattle.features.decoy.presentation.widgets.DecoyKindLine
import com.petbattle.features.decoy.presentation.widgets.DecoySkillRow
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.entities.DecoyLoadout
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.math.ceil
import kotlin.math.min
import kotlin.random.Random

/** Las habilidades elegidas para una partida del señuelo. */
private data class DecoyPick(val passive: PetSkillEntity?, val auto: PetSkillEntity, val manual: PetSkillEntity?) {
    fun toLoadout() = DecoyLoadout(passive?.id, auto.id, manual?.id)
}

/** Cómo empieza una partida: con qué habilidades y si es el reto diario (con su día). */
private data class DecoyStart(val pick: DecoyPick, val dailyDay: Long?)

/**
 * El minijuego del señuelo (ver DecoyRules): primero se eligen el modo (normal o reto diario) y las
 * habilidades de entre las que conoce la mascota (se recuerdan por mascota); luego lucha en la arena
 * del duelo contra oleadas de señuelos hasta quedarse sin vidas, y al acabar sale el resumen.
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
    var start by remember { mutableStateOf<DecoyStart?>(null) }
    var attempt by remember { mutableIntStateOf(0) }
    val arena = pet.biome.background
    val testMode = gameState.gameMode != GameMode.normal
    val chosen = start
    if (chosen == null) {
        DuelBackdrop(arena)
        DecoySetup(
            pet, gameState, today = remember { controller.decoyDay() },
            onStart = { pick, daily ->
                val settings = controller.gameState.value?.decoySettings ?: gameState.decoySettings
                controller.setDecoySettings(settings.copy(loadouts = settings.loadouts + (pet.id to pick.toLoadout())))
                start = DecoyStart(pick, daily)
                attempt++
            },
            onBack = onExit,
        )
        return
    }
    // La mascota tal como sale al duelo (en el modo de pruebas, con todo al máximo) con las habilidades elegidas.
    val base = remember(attempt) { DuelSetup.player(pet, gameState, testMode = testMode) }
    val game = remember(attempt) {
        val player = withPick(base, chosen.pick)
        val random = chosen.dailyDay?.let { Random(DecoyRules.dailySeed(it)) } ?: Random.Default
        val profile = profileFor(pet, player, chosen.pick)
        val decoyRun = DecoyRun({ spec, speed -> decoyFighter(player, spec, speed) }, random, chosen.dailyDay, profile)
        val first = decoyRun.fighters().map { it.second }
        DuelGame(player, first.first(), waves = listOf(first), decoyRun = decoyRun)
            .apply { onImpact = { skill, element -> skillSound(skill, element)?.let(onSound) } }
    }
    DecoyContent(
        game, pet, arena,
        available = remember(attempt) { availableSkills(pet, gameState) },
        swap = { pick, midWave ->
            game.decoySwapPlayer(withPick(base, pick), fullCooldown = midWave)
            // Las oleadas que aún no se han preparado se ajustan a las habilidades nuevas.
            game.decoyRun?.reprofile(profileFor(pet, base, pick))
        },
        onFinished = { run ->
            controller.finishDecoy(pet.id, run.downed)
            val settings = controller.gameState.value?.decoySettings ?: gameState.decoySettings
            controller.setDecoySettings(DecoyRules.recordRun(settings, pet.id, run.wavesCleared, run.dailyDay))
        },
        onMoodTick = { controller.playDecoy(pet.id) },
        onAgain = { start = null },
        onExit = onExit,
        previousBest = remember(attempt) { bestOf(gameState, pet.id, chosen.dailyDay) },
        testMode = testMode,
    )
}

/** La mejor oleada de [petId] (la del reto diario de [dailyDay], si lo es). */
private fun bestOf(gameState: GameStateEntity, petId: String, dailyDay: Long?): Int {
    val s = gameState.decoySettings
    return if (dailyDay == null) s.bestWave[petId] ?: 0 else if (s.dailyDay == dailyDay) s.dailyBest[petId] ?: 0 else 0
}

/**
 * Qué tipos puede romper [pet] con las activas de [pick] (y su nivel): las primeras oleadas solo
 * traen de esos (DecoyRules.wave).
 */
private fun profileFor(pet: PetEntity, player: DuelFighter, pick: DecoyPick): DecoyProfile =
    DecoyProfile.of(pet.progression.level, listOfNotNull(pick.auto, pick.manual).map { (it.element ?: player.element) to it.range })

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
private fun decoyFighter(player: DuelFighter, spec: DecoySpec, speed: Double) = DuelFighter(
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
    passiveLocked: Boolean = false,
) {
    if (!passiveLocked) {
        DecoySkillRow("Pasiva", passives, pick.passive, { onPick(pick.copy(passive = it)) }, allowNone = true)
    }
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

/** Antes de empezar: el modo (normal o reto diario), las habilidades y los récords. */
@Composable
private fun DecoySetup(
    pet: PetEntity,
    gameState: GameStateEntity,
    today: Long,
    onStart: (DecoyPick, dailyDay: Long?) -> Unit,
    onBack: () -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) }
    var pick by remember { mutableStateOf(initialPick(pet, gameState)) }
    val (passives, actives) = remember { availableSkills(pet, gameState) }
    Box(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp), contentAlignment = Alignment.Center) {
        WoodPanel(Modifier.widthIn(max = 520.dp)) {
            Column(
                Modifier.padding(14.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedText("El señuelo", GameUi.title(22.sp))
                FolderTabs(listOf("Normal", "Reto diario"), mode, { mode = it }, Modifier.fillMaxWidth()) {
                    InsetPanel(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (mode == 0) {
                                "Oleadas sin fin de señuelos por capas. Cada golpe quita una capa; si el señuelo es débil a tu " +
                                    "elemento, dos, y si lo resiste, ninguna. Los que siguen en pie al acabarse el tiempo huyen y te " +
                                    "quitan una vida por capa. Empiezas con ${DecoyRules.START_LIVES} vidas."
                            } else {
                                "La misma serie de oleadas y modificadores para todos hoy. Mismas reglas que la partida normal; " +
                                    "se guarda tu mejor oleada del día."
                            },
                            style = GameUi.bodyText(13.sp),
                        )
                        val best = gameState.decoySettings.bestWave[pet.id] ?: 0
                        val dailyBest = gameState.decoySettings.takeIf { it.dailyDay == today }?.dailyBest?.get(pet.id) ?: 0
                        Text(
                            if (mode == 0) "Mejor partida de ${pet.name}: $best ${if (best == 1) "oleada" else "oleadas"}"
                            else "Mejor de hoy: $dailyBest ${if (dailyBest == 1) "oleada" else "oleadas"}",
                            style = GameUi.text(14.sp, GameUi.Gold),
                        )
                        LoadoutPicker(passives, actives, pick, { pick = it })
                        Text("Podrás cambiarlas entre oleadas (gratis) o en plena oleada (empiezan recargándose).", style = GameUi.noteText(12.sp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WoodButton("Volver", onBack)
                    WoodButton("¡A jugar!", { onStart(pick, if (mode == 1) today else null) }, icon = GameIcon.Play)
                }
            }
        }
    }
}

/** La partida en marcha: la arena, el marcador, la pausa entre oleadas y, al acabar, el resumen. */
@Composable
private fun DecoyContent(
    game: DuelGame,
    pet: PetEntity,
    arena: org.jetbrains.compose.resources.DrawableResource,
    available: Pair<List<PetSkillEntity>, List<PetSkillEntity>>,
    swap: (DecoyPick, midWave: Boolean) -> Unit,
    onFinished: (DecoyRun) -> Unit,
    onMoodTick: () -> Unit,
    onAgain: () -> Unit,
    onExit: () -> Unit,
    previousBest: Int,
    testMode: Boolean,
) {
    var frame by remember(game) { mutableLongStateOf(0L) }
    var over by remember(game) { mutableStateOf(false) }
    // El selector de habilidades abierto: en la pausa (gratis, con la pasiva) o en plena oleada.
    var picking by remember(game) { mutableStateOf(false) }
    val run = game.decoyRun!!
    LaunchedEffect(game) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.0 else (now - last) / 1e9
                last = now
                game.update(min(dt, 0.05))
                // Ánimo por tiempo jugado: cada tanda de segundos de oleada (no las pausas), al momento.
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
    LaunchedEffect(over) { if (over) onFinished(run) }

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
            frame // el marcador cambia en cada fotograma
            WoodIconButton(GameIcon.Close, "Salir del señuelo", onExit, Modifier.align(Alignment.TopStart))
            if (!over) {
                DecoyHud(game, run, Modifier.align(Alignment.TopCenter))
                if (run.phase == DecoyRun.Phase.Fighting) {
                    WoodButton("Habilidades", { picking = true }, Modifier.align(Alignment.TopEnd), icon = GameIcon.Skills)
                }
                if (run.phase == DecoyRun.Phase.Pause && !picking) {
                    DecoyPause(run, onSkills = { picking = true }, modifier = Modifier.align(Alignment.Center))
                } else {
                    SkillBar(game, frame, onSelect = { game.player.selectManual(it) }, modifier = Modifier.align(Alignment.BottomCenter))
                }
            } else {
                DecoyResult(run, previousBest, testMode, onAgain, onExit, Modifier.align(Alignment.Center))
            }
        }
        if (picking && !over) {
            val midWave = run.phase != DecoyRun.Phase.Pause
            val current = game.player.fighter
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
                        swap(pick, midWave)
                        picking = false
                    }, icon = GameIcon.Play)
                },
            ) {
                InsetPanel(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LoadoutPicker(available.first, available.second, pick, { pick = it }, passiveLocked = midWave)
                    Text(
                        if (midWave) "En plena oleada: las activas nuevas empiezan recargándose y la pasiva solo se cambia entre oleadas."
                        else "Entre oleadas el cambio es gratis.",
                        style = GameUi.noteText(12.sp),
                    )
                }
            }
        }
    }
}

/** El marcador: oleada, tiempo, vidas, virutas y el modificador. */
@Composable
private fun DecoyHud(game: DuelGame, run: DecoyRun, modifier: Modifier) {
    InsetPanel(modifier, padding = PaddingValues(horizontal = 14.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val number = run.waveIndex + 1
        val modifierLabel = run.wave.modifier?.let { " · ${it.label}" }.orEmpty()
        Text("Oleada $number$modifierLabel", style = GameUi.text(14.sp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("♥ ${run.lives}", style = GameUi.text(14.sp, if (run.lives <= 5) GameUi.Danger else Color(0xFFFF7A7A)))
            Text("Virutas: ${run.shavings.toInt()}", style = GameUi.text(14.sp, GameUi.Gold))
            if (run.moodGained > 0) Text("Ánimo +${run.moodGained.toInt()}", style = GameUi.text(14.sp, Color(0xFF8FE38F)))
            when (run.phase) {
                DecoyRun.Phase.Fighting -> {
                    val left = ceil(game.decoyTimeLeft).toInt()
                    Text("$left s · Quedan ${game.opponents.size}", style = GameUi.text(14.sp, if (left <= 3) GameUi.Danger else Color.White))
                }
                DecoyRun.Phase.Escaping -> Text("¡Se escapan! −${run.lastLost} ♥", style = GameUi.text(14.sp, GameUi.Danger))
                else -> Unit
            }
        }
    }
}

/** Texto de los tipos de una oleada, agrupados: el retrato, cuántos y las capas (y el aviso de los nuevos). */
@Composable
private fun WavePreview(wave: DecoyWave, seen: Set<com.petbattle.features.decoy.domain.DecoyKind>) {
    for (kind in wave.kinds) {
        val of = wave.decoys.filter { it.kind == kind }
        DecoyKindLine(kind, of.size, of.maxOf { it.layers }, showHint = kind !in seen)
    }
    wave.modifier?.let { Text("${it.label}: ${it.hint}", style = GameUi.text(13.sp, Color(0xFF9AD0FF))) }
}

/** La pausa entre oleadas: cómo ha ido, la carta para elegir, la tienda de virutas y lo que viene. */
@Composable
private fun DecoyPause(run: DecoyRun, onSkills: () -> Unit, modifier: Modifier) {
    WoodPanel(modifier.widthIn(max = 560.dp)) {
        Column(
            Modifier.heightIn(max = 560.dp).padding(12.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val number = run.waveIndex + 1
            OutlinedText(if (run.lastLost > 0) "Oleada $number aguantada" else "¡Oleada $number superada!", GameUi.title(20.sp))
            InsetPanel(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val news = buildList {
                    if (run.lastLost > 0) add("Se han escapado: −${run.lastLost} ♥")
                    if (run.lastGained > 0) add("+${run.lastGained} ♥ de premio")
                }
                if (news.isNotEmpty()) Text(news.joinToString(" · "), style = GameUi.text(14.sp, GameUi.Gold))
                Text("♥ ${run.lives} · Virutas: ${run.shavings.toInt()}", style = GameUi.text(15.sp))
                if (run.cardChoices.isNotEmpty()) {
                    Text("Elige una carta (dura toda la partida)", style = GameUi.text(14.sp, GameUi.Gold))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (card in run.cardChoices) DecoyCardTile(card, { run.pick(card) })
                    }
                }
                if (run.cards.isNotEmpty()) {
                    Text(
                        "Cartas: " + run.cards.groupingBy { it }.eachCount().entries.joinToString(", ") { (c, n) -> if (n > 1) "${c.label} ×$n" else c.label },
                        style = GameUi.noteText(12.sp), textAlign = TextAlign.Center,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WoodButton("+1 ♥ (${DecoyRules.LIFE_PRICE})", if (run.shavings >= DecoyRules.LIFE_PRICE) ({ run.buyLife() }) else null)
                WoodButton(
                    "Cartas (${DecoyRules.CARD_PRICE})",
                    if (run.shavings >= DecoyRules.CARD_PRICE && run.cardChoices.isEmpty()) ({ run.buyCards() }) else null,
                )
            }
            InsetPanel(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Siguiente: oleada ${number + 1} (${run.nextWave.seconds.toInt()} s)", style = GameUi.text(14.sp, GameUi.Gold))
                WavePreview(run.nextWave, run.seen)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WoodButton("Habilidades", onSkills, icon = GameIcon.Skills)
                WoodButton("Siguiente oleada", { run.next() }, icon = GameIcon.Play)
            }
        }
    }
}

/** El resumen de la partida: oleadas, derribados, récord y premio. */
@Composable
private fun DecoyResult(run: DecoyRun, previousBest: Int, testMode: Boolean, onAgain: () -> Unit, onExit: () -> Unit, modifier: Modifier) {
    WoodPanel(modifier.widthIn(max = 420.dp)) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedText("¡Sin vidas!", GameUi.title(24.sp))
            InsetPanel(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (run.dailyDay != null) Text("Reto diario", style = GameUi.text(14.sp, Color(0xFF9AD0FF)))
                Text("Oleadas: ${run.wavesCleared}", style = GameUi.text(18.sp))
                Text("Señuelos derribados: ${run.downed}", style = GameUi.bodyText(14.sp))
                Text(
                    if (run.wavesCleared > previousBest) "¡Nuevo récord! (antes, $previousBest)" else "Récord: $previousBest",
                    style = GameUi.text(15.sp, GameUi.Gold),
                )
                if (run.moodGained > 0) Text("+${run.moodGained.toInt()} de ánimo (con tope)", style = GameUi.noteText(14.sp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WoodButton("Otra vez", onAgain, icon = GameIcon.Play)
                WoodButton("Salir", onExit)
            }
        }
    }
}
