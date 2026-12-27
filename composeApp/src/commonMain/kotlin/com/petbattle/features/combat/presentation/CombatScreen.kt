package com.petbattle.features.combat.presentation

import com.petbattle.design_system.components.EnergyBarDialog
import com.petbattle.shared_features.diamonds.domain.DiamondOffer
import com.petbattle.shared_features.pet_status.domain.SpeciesShopStatus
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.features.combat.presentation.widgets.FightClock
import com.petbattle.features.combat.presentation.widgets.CombatLessonCard
import com.petbattle.features.combat.presentation.widgets.CombatLessonStep
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.key
import com.petbattle.design_system.components.image
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.shared_features.tutorial.domain.TutorialStep
import androidx.compose.runtime.CompositionLocalProvider
import com.petbattle.design_system.components.LocalTutorialTargets
import com.petbattle.design_system.components.TutorialTarget
import com.petbattle.design_system.components.TutorialArrow
import com.petbattle.shared_features.pet_status.domain.SpeciesShopRules
import com.petbattle.core.audio.SoundEffect
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_status.domain.entities.RivalSkillIds
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.petbattle.design_system.components.DuelSidebar
import com.petbattle.design_system.components.SideFolderTabs
import com.petbattle.design_system.components.SideTab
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
import androidx.compose.ui.graphics.Color
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.features.combat.domain.BetaCampaign
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.CampaignBoss
import com.petbattle.features.combat.domain.DuelLoadout
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.features.combat.presentation.game.BetaRun
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.features.combat.presentation.game.DuelSprites
import com.petbattle.features.combat.presentation.game.drawDuel
import com.petbattle.features.combat.presentation.widgets.BetaGold
import com.petbattle.features.combat.presentation.widgets.BetaPause
import com.petbattle.features.combat.presentation.widgets.CombatUpgrades
import com.petbattle.features.combat.presentation.widgets.canBuySomething
import com.petbattle.features.combat.presentation.widgets.DuelResult
import com.petbattle.features.combat.presentation.widgets.FighterCard
import com.petbattle.design_system.components.DuelControls
import com.petbattle.shared_features.pet_status.domain.entities.CombatControls
import com.petbattle.shared_features.pet_status.domain.entities.CombatMode
import com.petbattle.features.combat.presentation.widgets.FrenzyBanner
import com.petbattle.features.combat.presentation.widgets.FrenzyTint
import com.petbattle.features.combat.presentation.widgets.RivalSkillsDialog
import com.petbattle.features.combat.presentation.widgets.TeamPickerDialog
import com.petbattle.features.combat.presentation.widgets.CampaignMap
import com.petbattle.features.combat.presentation.widgets.DuelModeDialog
import com.petbattle.features.combat.presentation.game.drawCover
import com.petbattle.features.combat.domain.DuelMode
import com.petbattle.resources.Res
import com.petbattle.resources.upgrade_dark_mist
import com.petbattle.resources.upgrade_lightning
import com.petbattle.resources.upgrade_mist
import com.petbattle.resources.upgrade_static
import com.petbattle.resources.skill_air
import com.petbattle.resources.skill_electric
import com.petbattle.resources.skill_earth
import com.petbattle.resources.skill_blood
import com.petbattle.resources.skill_darkness
import com.petbattle.resources.skill_fire
import com.petbattle.resources.skill_light
import com.petbattle.resources.skill_water
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.presentation.absorbSheet
import com.petbattle.shared_features.pet_skills.presentation.reboundSheet
import com.petbattle.shared_features.pet_skills.presentation.particleSheet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.XpAward
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import kotlin.math.ceil
import kotlin.math.min

/**
 * Combate contra un pájaro rival (ver DuelSetup). Tu **equipo** son hasta 3 mascotas que luchan
 * por turnos, en el orden elegido (TeamPickerDialog): cuando una cae, sale la siguiente. En la
 * pestaña Controles de la barra lateral se elige qué hace sola tu mascota (CombatMode): moverse (y se
 * ataca tocando la arena, con la habilidad manual), atacar (y se mueve tocando la arena) o las dos
 * cosas; atacando a mano, también cuál de sus dos habilidades es la manual (todo se recuerda de un
 * combate a otro). Puede salir en cualquier
 * momento con el botón de cerrar o el de atrás.
 *
 * Antes de empezar, encima del fondo de la arena: en el modo de pruebas, el modo de combate
 * (DuelModeDialog) y, si el modo lo permite, las habilidades del rival (RivalSkillsDialog); por
 * último, en una misma pantalla, el orden del equipo y quién es el rival (TeamPickerDialog), con
 * el play para empezar. Al acabar se anuncia el ganador y se
 * vuelve solo al cabo de unos segundos. La experiencia (1 por cada golpe del equipo,
 * PetProgression.XP_PER_DUEL_HIT, por lo bien cuidada que esté: PetCare.xpFor) y lo que se aprende son solo para la mascota que gana (la que deja sin
 * vida al rival); además, el oro (con el 50 % de más si todo el equipo está bien cuidado) y, para
 * las que han luchado, lo que gasta el duelo (energía y aseo), su deseo de pelear cumplido y, la
 * ganadora, vínculo (CareRules.afterDuel).
 *
 * La **campaña Beta** (BetaCampaign) usa el mismo mapa, el mismo progreso y los mismos premios que la campaña; entre
 * oleadas, sale su pausa (BetaPause).
 *
 * Durante el **tutorial** (TutorialRules) solo se puede jugar el punto de la campaña que toca, contra el
 * jefe sale solo el pájaro de la etapa (contra el 2.º se anima a llevar a los dos), los rivales tienen menos
 * vida y daño y, antes del primer combate, hay uno de **prácticas** ([CombatLessonStep]) que enseña los
 * tres modos y obliga a mover y a atacar a mano. [tutorialSeen] recuerda que ya se ha hecho.
 */
@Composable
fun CombatScreen(
    controller: PetController,
    onExit: () -> Unit,
    onSound: (SoundEffect) -> Unit = {},
    tutorialSeen: MutableList<String> = remember { mutableStateListOf() },
) {
    PlatformBackHandler(onExit)

    val gameState by controller.gameState.collectAsState()
    val state = gameState
    // Las que pueden luchar: las adultas (ni huevos ni polluelos). La seleccionada no tiene por qué
    // luchar: el equipo se elige libremente; solo sirve de referencia para el fondo de la arena.
    val pet = state?.let { s -> s.active?.takeIf { !it.isEgg && !it.species.isChick } ?: s.pets.firstOrNull { !it.isEgg && !it.species.isChick } }
    // Sin ninguna mascota que pueda luchar (los polluelos no combaten): de vuelta.
    LaunchedEffect(state != null && pet == null) { if (state != null && pet == null) onExit() }
    if (state == null || pet == null) return

    // Partida normal: entrenamiento (rival ajustado a tu equipo) o campaña; modo de pruebas: los de prueba.
    val normalGame = state.gameMode == GameMode.normal
    // (se vuelven a leer al dar una barra de energía a una que no podía).
    var fed by remember { mutableStateOf(0) }
    // La mascota sin energía a la que se sugiere una barra.
    var tired by remember { mutableStateOf<String?>(null) }
    val fighters = remember(pet.id, fed) { state.pets.filter { !it.isEgg && !it.species.isChick } }
    // Hasta que se elige el modo (null), no empieza el duelo.
    var mode by remember(pet.id) { mutableStateOf<DuelMode?>(null) }
    // Campaña: el punto del recorrido elegido (índice en CampaignCatalog.nodes; null: aún no).
    var campaignNode by remember(pet.id) { mutableStateOf<Int?>(null) }
    // En los modos que lo permiten, las habilidades del rival que elige el jugador (null: aún no).
    var rivalSkills by remember(pet.id) { mutableStateOf<DuelLoadout?>(null) }
    // El equipo, en orden (null: aún no elegido).
    var team by remember(pet.id) { mutableStateOf<List<PetEntity>?>(null) }
    // El tutorial al entrar: lo que se gane luchando no cambia este combate.
    val lesson = remember { TutorialRules.stageOf(state)?.let { it to TutorialRules.stepOf(state) } }
    val lessonPet = remember { TutorialRules.petOf(state)?.id }
    val lessonNode = lesson?.let { (stage, step) -> if (step == TutorialStep.boss) TutorialRules.bossNode(stage) else state.campaignProgress }
    val chosen = mode
    if (chosen == null) {
        // El modal, encima del fondo de la arena.
        DuelBackdrop(pet.biome.background)
        CompositionLocalProvider(LocalTutorialTargets provides if (lesson != null) setOf(TutorialTarget.campaign) else emptySet()) {
            DuelModeDialog(onPick = { mode = it }, onBack = onExit, normalGame = normalGame, onlyCampaign = lesson != null)
        }
        return
    }
    val node = campaignNode?.let { CampaignCatalog.nodes[it] }
    if (chosen.isCampaign && node == null) {
        // El mapa de la campaña, a pantalla completa. En el modo de pruebas, todo desbloqueado.
        CampaignMap(
            progress = if (normalGame) state.campaignProgress else CampaignCatalog.nodes.size,
            onPick = { campaignNode = it },
            onBack = { mode = null },
            only = lessonNode,
            title = if (chosen == DuelMode.CampaignBeta) "Campaña Beta" else "Campaña",
        )
        return
    }
    if (chosen.pickRivalSkills && rivalSkills == null) {
        DuelBackdrop(pet.biome.background)
        // Empieza con las elegidas la última vez (guardadas en la partida).
        val saved = state.rivalSkillIds
        RivalSkillsDialog(
            onStart = { loadout ->
                rivalSkills = loadout
                controller.rememberRivalSkills(
                    RivalSkillIds(
                        passive = loadout.passive?.id,
                        auto = loadout.auto?.id,
                        manual = loadout.manual?.id,
                    ),
                )
            },
            onBack = { mode = null },
            previous = saved?.let {
                DuelLoadout(
                    PetSkillsCatalog.combatSkill(it.passive),
                    PetSkillsCatalog.combatSkill(it.auto),
                    PetSkillsCatalog.combatSkill(it.manual),
                )
            },
        )
        return
    }

    /** Tu mascota [it] tal como sale al duelo. En el modo de pruebas de la partida, siempre con los stats al máximo. */
    fun fighterOf(it: PetEntity) = DuelSetup.player(it, state, testMode = chosen.maxStats || !normalGame)

    // El rival se decide antes de elegir el equipo, para verlo mientras se elige: en la campaña, el
    // jefe del escenario (CampaignBoss, según los puntos de dificultad de todas tus mascotas); en el
    // entrenamiento, ajustado a tus mascotas más fuertes (las de más nivel, hasta 3); en el combate
    // rápido, al azar del nivel de la seleccionada; en el entrenamiento de pruebas, con las habilidades
    // elegidas (su nivel se ajusta al equipo: [rivalFor]). Se fija mientras dure la pantalla.
    val waves = remember(pet.id, chosen, rivalSkills, node) {
        val strongest = fighters.sortedByDescending { it.progression.level }.take(DuelSetup.MAX_TEAM)
        when {
            node != null && chosen == DuelMode.CampaignBeta ->
                BetaCampaign.waves(node, state.pets, playerHealth = strongest.maxOf { fighterOf(it).baseHealth }, nameOf = { it.label })
            // Un jefe de la campaña, o las oleadas de un escenario intermedio.
            node != null && node.isBoss -> listOf(listOf(CampaignBoss.boss(node.level, state.pets, nameOf = { it.label })))
            node != null -> CampaignBoss.stageWaves(
                node.level, state.pets, playerHealth = strongest.maxOf { fighterOf(it).baseHealth }, nameOf = { it.label },
            )
            normalGame -> listOf(listOf(DuelSetup.normalOpponent(strongest.map { it to fighterOf(it) }, nameOf = { it.label })))
            chosen == DuelMode.Quick -> listOf(listOf(DuelSetup.opponent(pet, nameOf = { it.label })))
            else -> listOf(listOf(DuelSetup.opponent(strongest.first(), nameOf = { it.label }, skills = rivalSkills)))
        }.map { wave ->
            // En el tutorial, los rivales tienen menos vida y hacen menos daño.
            val boss = node?.isBoss == true
            val health = if (boss) TutorialRules.BOSS_HEALTH_FACTOR else TutorialRules.STAGE_HEALTH_FACTOR
            val damage = if (boss) TutorialRules.BOSS_DAMAGE_FACTOR else TutorialRules.STAGE_DAMAGE_FACTOR
            if (lesson == null) wave
            else wave.map { it.copy(health = it.health * health, stats = it.stats.copy(damage = it.stats.damage * damage)) }
        }
    }
    // El primero en salir; en la Beta, contra un jefe, el jefe, que sale el último.
    val rival = (if (node?.isBoss == true) waves.last() else waves.first()).first()

    /**
     * El rival contra el equipo [members]: en el entrenamiento de pruebas, del nivel de la de más
     * nivel del equipo (DuelSetup.atLevel); en los demás modos, el que ya está decidido.
     */
    fun rivalFor(members: List<PetEntity>): DuelFighter =
        if (chosen == DuelMode.Training) DuelSetup.atLevel(rival, members.maxOfOrNull { it.progression.level } ?: rival.level) else rival

    // El escenario: en la campaña, el del elemento de la habilidad del jefe; si no, el bioma de tu mascota.
    val arena = node?.let { CampaignCatalog.arenaBiome(it.level).background } ?: pet.biome.background
    // Combate rápido: sin elegir equipo, la mascota seleccionada sola.
    val members = team ?: listOf(pet).takeIf { chosen == DuelMode.Quick }
    if (members == null) {
        // El equipo y, a la vez, quién es el rival. En el tutorial, contra el jefe, solo el pájaro de la etapa:
        // es el que tiene que aprender su habilidad.
        DuelBackdrop(arena)
        // Contra el último jefe del tutorial, el equipo que se quiera (con el guiado): se enseña que pueden ir varios.
        val teamLesson = lesson?.second == TutorialStep.boss && lesson.first == TutorialRules.stages.last()
        val eligible = if (lesson?.second == TutorialStep.boss && !teamLesson) fighters.filter { it.id == lessonPet } else fighters
        val first = lessonPet ?: pet.id
        CompositionLocalProvider(LocalTutorialTargets provides if (lesson != null) setOf(TutorialTarget.play) else emptySet()) { TeamPickerDialog(
            pets = eligible,
            // La mascota seleccionada ya viene en el equipo, la primera (se puede quitar).
            initial = eligible.filter { it.id == first && GameRules.canFight(it) },
            rivalFor = ::rivalFor,
            waveNote = if (waves.size > 1 || waves.first().size > 1) {
                if (waves.size == 1) "1 oleada" else "${waves.size} oleadas"
            } else {
                null
            },
            referenceModel = chosen.maxStats,
            // En la partida normal, si el equipo está bien cuidado (se lleva oro de más).
            showCare = normalGame,
            required = lessonPet.takeIf { teamLesson },
            teamLesson = teamLesson,
            onStart = { team = it },
            onExhausted = { tired = it.id },
            onBack = {
                when {
                    chosen.isCampaign -> campaignNode = null
                    chosen.pickRivalSkills -> rivalSkills = null
                    else -> mode = null
                }
            },
        ) }
        tired?.let(state::byId)?.let { target ->
            fun give() {
                controller.useEnergyBar(target.id)
                tired = null
                fed++
            }
            EnergyBarDialog(
                target, state.energyBars, state.diamonds,
                onUse = ::give,
                onBuy = { if (controller.buyDiamondOffer(DiamondOffer.energyBar)) give() },
                onDismiss = { tired = null },
            )
        }
        return
    }

    // Los luchadores se fijan al empezar: lo que cambie después en la partida no afecta al duelo.
    // Antes del primer combate del tutorial, uno de prácticas; al acabarlo, empieza el de verdad.
    var practicing by remember { mutableStateOf(lesson?.first?.index == 0 && PRACTICE_SEEN !in tutorialSeen) }
    val game = remember(members.map { it.id }, rival, practicing) {
        val players = members.map(::fighterOf)
        // En el entrenamiento de pruebas, el rival al nivel del equipo que lucha.
        val opponent = rivalFor(members)
        val fightWaves = if (opponent === rival) waves else listOf(listOf(opponent))
        DuelGame(players.first(), opponent, reserves = players.drop(1), waves = fightWaves, beta = if (chosen == DuelMode.CampaignBeta) BetaRun(players) else null).apply {
            onImpact = { skill, element -> skillSound(skill, element)?.let(onSound) }
            // Los controles como los dejó el jugador la última vez.
            firstSlotManual = state.combatControls.firstSlotManual
            setMode(state.combatControls.mode)
            // Las prácticas empiezan con todo en automático.
            if (practicing) {
                practice = true
                setMode(CombatMode.combat)
            }
        }
    }
    key(game) { DuelContent(
        game, arena, members, onExit,
        // Cada cambio de los controles se guarda para el siguiente combate.
        // Lo que se toca en las prácticas no se guarda: el combate de verdad empieza como estaba.
        onControls = { if (!practicing) controller.rememberCombatControls(it) },
        onFinished = { won ->
            // La ganadora (la que lucha al acabar) se lleva la experiencia de todo el equipo, según
            // lo bien cuidada que esté. En la campaña,
            // la habilidad del jefe la aprende una de las que han luchado contra él. Perdiendo, solo
            // el oro (con el 50 % de más si todo el equipo estaba bien cuidado).
            val winnerId = game.player.fighter.petId ?: members.first().id
            val team = members.map { it.id }
            val wellCared = GameRules.wellCaredTeam(state, team)
            val hitsXp = if (chosen == DuelMode.CampaignBeta) BetaCampaign.xpFor(game.teamHits) else game.teamHits * PetProgression.XP_PER_DUEL_HIT
            val baseXp = if (won) hitsXp else 0
            val award = if (baseXp > 0) controller.awardDuelXp(winnerId, baseXp) else XpAward(0, 0)
            // Luchar gasta energía y aseo, cumple el deseo de pelear (se gane o se pierda) y da vínculo a la ganadora.
            controller.afterDuel(game.fought.toList(), winnerId.takeIf { won }, won)
            // En el modo de pruebas, la campaña no cuenta: ni progreso ni habilidades (como un entrenamiento).
            if (chosen.isCampaign && node != null && normalGame) {
                // La primera victoria contra un jefe da cartas de su especie (SpeciesCardRules).
                val cards = controller.gameState.value?.takeIf { won }?.let { SpeciesCardRules.bossReward(it, node.index) }
                val learning = controller.rewardCampaign(node.index, won, game.fought, winnerId, team)
                // Los jefes de nivel 1 enseñan dos (su pasiva 1 o su básica): "Brasas ni Bola de fuego".
                val taught = CampaignCatalog.teaches(node.level).joinToString(" ni ") { it.name }
                val learned = when {
                    !won || !node.isBoss -> null
                    learning != null -> "¡${learning.pet.name} ha aprendido ${learning.skill.name}!"
                    else -> "¡Ups! Parece que ninguno de tus pájaros podía aprender $taught"
                }
                val cardsText = cards?.let { (species, count) ->
                    val forSale = controller.gameState.value?.let { SpeciesShopRules.statusOf(it, species) } == SpeciesShopStatus.forSale
                    "+$count ${if (count == 1) "carta" else "cartas"} de ${species.label.lowercase()}" + if (forSale) ". ¡Ya está a la venta!" else ""
                }
                val message = listOfNotNull(learned, cardsText).joinToString("\n").ifEmpty { null }
                DuelRewards(message, award.levels > 0, award.xp, GameRules.duelGold(won, wellCared), wellCared)
            } else {
                controller.rewardTraining(team, won)
                DuelRewards(null, award.levels > 0, award.xp, GameRules.duelGold(won, wellCared), wellCared)
            }
        },
        // En los entrenamientos, el rival con el modelo de referencia (tu mascota, con el suyo).
        referenceModel = chosen.maxStats,
        onPracticeDone = {
            tutorialSeen += PRACTICE_SEEN
            practicing = false
        },
    ) }
}

/** Lo que se apunta en los avisos ya vistos del tutorial al acabar el combate de prácticas. */
private const val PRACTICE_SEEN = "combat-practice"

/**
 * El duelo en marcha; al acabar avisa una sola vez con [onFinished] (si ha ganado tu equipo). Si es de
 * prácticas (DuelGame.practice), va por los pasos de [CombatLessonStep] y al acabarlos avisa con [onPracticeDone].
 */
@Composable
private fun DuelContent(
    game: DuelGame,
    background: DrawableResource,
    team: List<PetEntity>,
    onExit: () -> Unit,
    onFinished: (won: Boolean) -> DuelRewards,
    referenceModel: Boolean,
    onControls: (CombatControls) -> Unit,
    onPracticeDone: () -> Unit = {},
) {
    // El paso de las prácticas (null: un combate de verdad) y los toques en la arena de este paso.
    var lesson by remember { mutableStateOf(CombatLessonStep.entries.first().takeIf { game.practice }) }
    var taps by remember { mutableStateOf(0) }
    fun nextLesson() {
        taps = 0
        val next = lesson?.next
        if (next == null) onPracticeDone() else lesson = next
    }
    /** Un toque en la arena: mueve o ataca (DuelGame.tap). En las prácticas, los que hacen algo cuentan para el paso. */
    fun tapArena(x: Double, y: Double) {
        if (game.tap(x, y) && lesson?.asksTaps == true && ++taps >= CombatLessonStep.TAPS) nextLesson()
    }
    var frame by remember { mutableLongStateOf(0L) }
    // La pestaña de la barra lateral: los controles, de entrada.
    var tab by remember { mutableStateOf(SidebarTab.controls) }
    var winner by remember { mutableStateOf<DuelSide?>(null) }
    var rewards by remember { mutableStateOf(DuelRewards(null, false, 0, 0, false)) }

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
        rewards = onFinished(side == DuelSide.Player)
        // No sale sola: el resumen se queda hasta que se pulsa Aceptar.
    }

    val sprites = rememberDuelSprites(game, background, team, referenceModel)
    val text = rememberTextMeasurer()

    // La arena a la izquierda y, a la derecha y fuera de ella, la barra lateral con las fichas.
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) {
            Canvas(
                Modifier.fillMaxSize().pointerInput(game) {
                    // Al tocar (en cuanto baja el dedo), vuela hasta ese punto de la arena o ataca hacia él.
                    detectTapGestures(onPress = { at ->
                        if (size.height > 0) {
                            val unitsPerPixel = DuelBalance.ARENA_HEIGHT / size.height
                            tapArena(at.x * unitsPerPixel, at.y * unitsPerPixel)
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
            // Tinte de la arena con el frenesí (pasada la gracia).
            FrenzyTint(game, frame, Modifier.fillMaxSize())

            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
                WoodIconButton(GameIcon.Close, "Salir del combate", onExit, Modifier.align(Alignment.TopStart))
                // Arriba, en el centro: lo que lleva el combate y la gracia que queda o el frenesí de ahora.
                if (!game.practice) Row(
                    Modifier.align(Alignment.TopCenter),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FightClock(game, frame)
                    FrenzyBanner(game, frame)
                }
                // Las prácticas del tutorial: lo que toca ahora.
                lesson?.let { step ->
                    CombatLessonCard(step, ::nextLesson, Modifier.align(Alignment.TopCenter).padding(start = 52.dp))
                    if (step.asksTaps) TutorialArrow(Modifier.align(Alignment.Center))
                }
                // Campaña Beta: entre oleadas, la carta, las compras y quién sale.
                game.beta?.takeIf { winner == null && it.phase == BetaRun.Phase.Pause }?.let { BetaPause(game, it, frame, Modifier.align(Alignment.Center)) }
                winner?.let { side ->
                    val fighter: DuelFighter = if (side == DuelSide.Player) game.player.fighter else game.opponent.fighter
                    val won = side == DuelSide.Player
                    DuelResult(
                        won, fighter.name, rewards.gold, onExit,
                        game.playerStats, game.opponentStats, game.totalFightSeconds, Modifier.align(Alignment.Center),
                        levelUp = rewards.levelUp, message = rewards.message, xp = rewards.xp,
                        wellCaredBonus = rewards.wellCared,
                    )
                }
            }
        }
        // Barra lateral, con sus pestañas a la izquierda, como el cajón del bioma: controles (de entrada), stats y mejoras.
        DuelSidebar(tabbed = true) {
            frame // el tiempo y las fichas cambian en cada fotograma
            SideFolderTabs(
                SidebarTab.entries.map { SideTab(it.icon, it.label, badge = it == SidebarTab.upgrades && game.canBuySomething()) },
                tab.ordinal, { tab = SidebarTab.entries[it] }, Modifier.fillMaxSize(),
            ) {
                // El tiempo que queda (al acabarse, gana el que más vida tenga); en rojo los últimos 10 s.
                // En la Beta, al lado, el oro del combate.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (winner == null && !game.practice) {
                        val left = ceil(game.timeLeft).toInt()
                        Text(
                            "Tiempo ${left / 60}:${(left % 60).toString().padStart(2, '0')}",
                            style = GameUi.text(15.sp, if (left <= 10) GameUi.Danger else GameUi.TextLight),
                        )
                    }
                    game.beta?.let { BetaGold(it.gold) }
                }
                // Con oleadas (escenarios intermedios), en cuál vas y cuántos rivales quedan en pie.
                if (game.waveCount > 1 || game.opponents.size > 1) {
                    Text(
                        "Oleada ${game.wave} de ${game.waveCount} · rivales: ${game.opponents.count { it.alive }}",
                        style = GameUi.text(12.sp, GameUi.Gold), maxLines = 1,
                    )
                }
                when (tab) {
                    SidebarTab.controls -> DuelControls(
                        game, frame, onControls,
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 4.dp),
                        lesson = lesson,
                        onLessonDone = ::nextLesson,
                    )
                    SidebarTab.stats -> Column(
                        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // El rival arriba y tu mascota abajo (con las que esperan su turno).
                        FighterCard(game.opponent, game.hitDamage(game.opponent), isPlayer = false, referenceModel = referenceModel, frame = frame)
                        // Una raya fina separa al rival de tu mascota (sin cajas).
                        Box(Modifier.fillMaxWidth().height(1.dp).background(GameUi.SurfaceEdge))
                        FighterCard(game.player, game.hitDamage(game.player), isPlayer = true, frame = frame)
                        val waiting = game.reservesLeft
                        if (waiting.isNotEmpty()) {
                            Text("Esperan: " + waiting.joinToString(", ") { it.name }, style = GameUi.noteText(13.sp))
                        }
                    }
                    SidebarTab.upgrades -> CombatUpgrades(game, frame, Modifier.fillMaxWidth().weight(1f), narrow = true)
                }
            }
        }
    }
}

/** Las pestañas de la barra lateral del duelo. */
private enum class SidebarTab(val icon: GameIcon, val label: String) {
    controls(GameIcon.Combat, "Controles"),
    stats(GameIcon.Info, "Stats"),
    upgrades(GameIcon.Constellation, "Mejoras"),
}

/** Lo ganado en un duelo: el mensaje de la campaña (quién ha aprendido la habilidad del jefe), si la ganadora sube de nivel, su XP, el oro y si llevaba el 50 % de más por equipo bien cuidado. */
private data class DuelRewards(val message: String?, val levelUp: Boolean, val xp: Int, val gold: Int, val wellCared: Boolean)

/** El fondo de la arena ([background]), detrás de los modales del principio. */
@Composable
internal fun DuelBackdrop(background: DrawableResource) {
    val image = imageResource(background)
    Canvas(Modifier.fillMaxSize()) { drawCover(image) }
}

@Composable
internal fun rememberDuelSprites(game: DuelGame, background: DrawableResource, team: List<PetEntity>, referenceModel: Boolean, decoys: Boolean = false): DuelSprites {
    val elements: Map<PetElement, ImageBitmap> = PetElement.entries.associateWith { imageResource(it.particles) }
    // Las hojas propias de las habilidades de todos, también la pasiva (el anillo de las auras);
    // las básicas usan la de su elemento.
    val rivals = game.allOpponentFighters
    val fighters = listOf(game.player.fighter) + game.reservesLeft + rivals
    val sheets = fighters.flatMap { listOfNotNull(it.passiveSkill) + it.skills }.distinct()
        .mapNotNull { skill -> skill.particleSheet?.let { skill.id to imageResource(it) } }
        .toMap()
    // Las de luz cargada (absorción) de las habilidades de luz con proyectil.
    val absorbs = fighters.flatMap { it.skills }.distinct()
        .mapNotNull { skill -> skill.absorbSheet?.let { skill.id to imageResource(it) } }
        .toMap()
    // Las de rebote de los anillos (la Electricidad estática), de las pasivas de todos.
    val rebounds = fighters.mapNotNull { it.passiveSkill }.distinct()
        .mapNotNull { skill -> skill.reboundSheet?.let { skill.id to imageResource(it) } }
        .toMap()
    return DuelSprites(
        background = imageResource(background),
        // Tu equipo, con la hoja de su especie; en los entrenamientos, los rivales con la de referencia.
        team = team.map { it.species }.distinct().associateWith { imageResource(it.sheet) },
        opponents = rivals.map { it.species }.distinct()
            .associateWith { imageResource(if (referenceModel) BirdSheet.sheet else it.sheet) },
        sheets = sheets,
        elements = elements,
        absorbs = absorbs,
        rebounds = rebounds,
        // Las llamas de los estallidos en llamas: las de las Lenguas de fuego.
        flameTongues = PetSkillsCatalog.fireTongues.particleSheet?.let { imageResource(it) },
        // Las mejoras del árbol: las Brumas y las capas de Estática y de Velocidad del rayo.
        upgrades = mapOf(
            "mist" to imageResource(Res.drawable.upgrade_mist),
            "dark_mist" to imageResource(Res.drawable.upgrade_dark_mist),
            "static" to imageResource(Res.drawable.upgrade_static),
            "lightning" to imageResource(Res.drawable.upgrade_lightning),
        ),
        // Los señuelos: todos en el minijuego; en la campaña, los de los rivales que se dibujan así.
        decoys = (if (decoys) DecoyKind.entries else rivals.mapNotNull { it.look }.distinct())
            .associate { it.sheet to imageResource(it.image) },
    )
}

/** Hoja de partícula de cada elemento (la de las habilidades básicas y las capas de estado). */
private val PetElement.particles: DrawableResource
    get() = when (this) {
        PetElement.fire -> Res.drawable.skill_fire
        PetElement.water -> Res.drawable.skill_water
        PetElement.air -> Res.drawable.skill_air
        PetElement.electric -> Res.drawable.skill_electric
        PetElement.earth -> Res.drawable.skill_earth
        PetElement.blood -> Res.drawable.skill_blood
        PetElement.darkness -> Res.drawable.skill_darkness
        PetElement.light -> Res.drawable.skill_light
    }

/**
 * El sonido del golpe de [skill] (suena al impactar, no al lanzar): el suyo (SoundEffect, uno por habilidad) o, si no tiene,
 * el de la básica de su elemento [element].
 */
internal fun skillSound(skill: PetSkillEntity, element: PetElement): SoundEffect? =
    SoundEffect.of(skill.id) ?: PetSkillsCatalog.byElement[element]?.firstOrNull()?.let { SoundEffect.of(it.id) }
