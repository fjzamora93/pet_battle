package com.petbattle.features.biome.presentation

import com.petbattle.features.biome.presentation.widgets.CardRevealDialog
import com.petbattle.design_system.components.EnergyBarDialog
import com.petbattle.design_system.components.SpeciesInfo
import com.petbattle.design_system.components.SpeciesInfoDialog
import com.petbattle.shared_features.species_cards.domain.CardDraw
import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.diamonds.domain.DiamondOffer
import com.petbattle.features.biome.presentation.widgets.RenameDialog
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.shared_features.tutorial.domain.TutorialStep
import androidx.compose.runtime.CompositionLocalProvider
import com.petbattle.design_system.components.LocalTutorialTargets
import com.petbattle.design_system.components.TutorialArrow
import com.petbattle.design_system.components.TutorialBanner
import com.petbattle.design_system.components.TutorialDialog
import com.petbattle.features.biome.presentation.widgets.MigrateDialog
import com.petbattle.features.biome.presentation.widgets.PetDrawerRailWidth
import com.petbattle.design_system.components.TutorialTarget
import com.petbattle.design_system.components.ArrowSide
import com.petbattle.design_system.components.tutorialTarget
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.design_system.components.DiamondButton
import com.petbattle.design_system.components.BiomeSpeciesRow
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.SpeciesShopStatus
import com.petbattle.shared_features.pet_status.domain.SpeciesShopRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.core.time.DayPhase
import com.petbattle.core.time.systemNowMillis
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.SkillResetInfo
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.ConfirmDialog
import com.petbattle.design_system.components.FeedbackBubble
import com.petbattle.design_system.components.FoodPickerSheet
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.OptionsButton
import com.petbattle.design_system.components.PetNameDialog
import com.petbattle.design_system.components.SkillsDialog
import com.petbattle.design_system.components.StatsPanel
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.biome.presentation.game.BiomeScene
import com.petbattle.features.combat.presentation.duelSkillInfo
import com.petbattle.features.biome.presentation.game.GroundFood
import com.petbattle.features.biome.presentation.game.HandTool
import com.petbattle.features.biome.presentation.game.rememberGroundPuddles
import com.petbattle.features.biome.presentation.widgets.GroundGiftSize
import com.petbattle.features.biome.presentation.widgets.GroundGiftView
import com.petbattle.features.biome.presentation.widgets.FeatherBagDialog
import com.petbattle.features.biome.presentation.widgets.FeatherPickupDialog
import com.petbattle.design_system.components.DiamondConfirmDialog
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_skills.domain.GroundGift
import com.petbattle.features.biome.presentation.widgets.ShopTab
import com.petbattle.features.biome.presentation.widgets.ShopDrawer
import com.petbattle.design_system.components.SpeedUpDialog
import com.petbattle.design_system.components.tutorialPointer
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.rememberNowMillis
import com.petbattle.design_system.components.formatDuration
import com.petbattle.design_system.components.upgradeName
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.TrainingRules
import com.petbattle.features.biome.presentation.widgets.ActionBar
import com.petbattle.features.biome.presentation.widgets.ActionBarWidth
import com.petbattle.features.biome.presentation.widgets.PetDrawer
import com.petbattle.features.biome.presentation.widgets.PetDrawerWidth
import com.petbattle.design_system.components.PetPanelTab
import com.petbattle.design_system.components.EquippedSkillsRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Arrangement
import com.petbattle.features.biome.presentation.game.SceneCamera
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import com.petbattle.features.biome.presentation.widgets.CurrencyCounter
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.CareRequests
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.PetCare
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.presentation.label
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlinx.coroutines.delay
import com.petbattle.features.biome.presentation.widgets.DailyRoutineDialog

/** Botones de la barra de arriba (tienda, biomas, rutina), junto al engranaje (del mismo tamaño). */
private val TopButtonSize = 48.dp

/** Alto de la barra de arriba (engranaje, huevo, monedas...): la columna de acciones no pasa de ahí. */
private val TopBarHeight = 56.dp

/**
 * Pantalla principal. El jugador empieza en la pradera y compra huevos y biomas con el oro de
 * los combates (o con diamantes, la moneda premium); los huevos se incuban y los polluelos crecen con el
 * tiempo, y lo que comen decide su especie (salvo los huevos elegidos con diamantes).
 *
 * Distribución del HUD sobre la escena del bioma:
 * - arriba a la izquierda, el engranaje de opciones, la **tienda** (ShopDrawer: diamantes, oro,
 *   huevos y especies), los **biomas** (el mismo panel, aparte: viajar o comprar), la rutina diaria y
 *   los contadores de **oro** (se toca entero) y **diamantes** (con "+"), que abren su pestaña;
 * - sobre cada mascota, en la escena, el escudo de su rareza con su nivel y su nombre (más grandes en
 *   la seleccionada);
 * - a la derecha, un cajón (PetDrawer) de todo el alto, abierto de entrada, con la mascota
 *   seleccionada en tres pestañas (StatsPanel: necesidades, combate e info, con su nivel, su ficha y
 *   Liberar; con scroll), que se eligen en sus pestañas de carpeta, a su izquierda (arriba, la flecha
 *   que lo abre y cierra). En Combate, además, los tres huecos de habilidades (tocar uno abre el
 *   libro, SkillsDialog) y, fijos abajo, los botones del libro y de la bolsa de plumas. Tocar una mascota abre
 *   su Info; tocar el suelo lleva allí a la seleccionada (BiomeScene).
 *   Las mascotas pasean también por detrás de él: la cámara de la escena (SceneCamera) se desplaza
 *   para dejar a la seleccionada lo más centrada posible en lo que se ve;
 * - abajo a la izquierda, la columna de acciones: los cuidados juntos en una tarjeta, con el
 *   minijuego del señuelo (comida y agua se llevan en la mano y se usan sobre la escena:
 *   manteniendo pulsado con el agua se ducha a la mascota y la comida se deja en el suelo
 *   tocándolo) y, debajo, más grande, combatir. No sube más allá de la barra de arriba.
 *
 * Las **esperas** (un huevo que se incuba, un polluelo que crece, una mejora que se entrena) se abren en
 * una ventana (SpeedUpDialog) con lo que falta y el botón de terminar ya con diamantes: tocando el huevo
 * o con el reloj de arena junto a su nivel (pestaña Info del cajón; tocar una mascota abre su Info).
 *
 * En una partida nueva, el **tutorial** (TutorialRules) guía los dos primeros pájaros y, después, la primera
 * mejora (el señuelo, la pluma y el libro): una franja arriba
 * dice lo que toca, una flecha señala dónde y un aviso presenta cada paso (TutorialTexts; [tutorialSeen], los
 * ya leídos). En las esperas, en vez de la franja, el botón para acabarlas ya con los diamantes regalados. Lo que no
 * toca no se puede hacer: recuerda qué es lo primero.
 *
 * El único lugar donde se encuentran el controlador y la escena.
 */
@Composable
fun BiomeScreen(controller: PetController, onFight: () -> Unit, onOptions: () -> Unit, onDecoy: () -> Unit = {}, tutorialSeen: MutableList<String> = remember { mutableStateListOf() }) {
    val gameState by controller.gameState.collectAsState()
    val dayPhase by controller.dayPhase.collectAsState()
    // Ventana del huevo nuevo: null cerrada; false, sorpresa; true, eligiendo especie.
    var buyingEgg by remember { mutableStateOf<Boolean?>(null) }
    // Mascota (huevo, polluelo o la que entrena) cuya espera se está viendo para acelerarla.
    var speedUpFor by remember { mutableStateOf<String?>(null) }
    // La mascota a la que se le está cambiando el nombre.
    var renaming by remember { mutableStateOf<String?>(null) }
    var choosingFood by remember { mutableStateOf(false) }
    var confirmRelease by remember { mutableStateOf<PetEntity?>(null) }
    // Mascota que se va a mudar a otro bioma (eligiendo a cuál).
    var migrating by remember { mutableStateOf<String?>(null) }
    // Bioma de pago que se va a comprar con diamantes (tras confirmar).
    var confirmBiome by remember { mutableStateOf<Biome?>(null) }
    // La pluma recién recogida del suelo, en grande.
    var pickedFeather by remember { mutableStateOf<GroundGift?>(null) }
    var showingSkills by remember { mutableStateOf(false) }
    var showingShop by remember { mutableStateOf(false) }
    var showingFeathers by remember { mutableStateOf(false) }
    // Mascota y habilidad cuyo árbol se abre desde la bolsa de plumas (para gastar una).
    var featherTree by remember { mutableStateOf<Pair<String, String>?>(null) }
    // La mascota sin energía a la que se sugiere dar una barra de energía.
    var exhausted by remember { mutableStateOf<String?>(null) }
    // Las cartas del paquete que se acaba de abrir.
    var openedPack by remember { mutableStateOf<Pair<CardPack, List<CardDraw>>?>(null) }
    // La especie cuya información se está viendo (desde la ficha de una mascota).
    var speciesInfo by remember { mutableStateOf<PetSpecies?>(null) }
    var showingDaily by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(true) }
    // La pestaña del cajón de la derecha (sus pestañas verticales).
    var panelTab by remember { mutableStateOf(PetPanelTab.needs) }
    // La habilidad con la que se abre el libro (desde un hueco del cajón; null: la de siempre).
    var bookSkill by remember { mutableStateOf<String?>(null) }
    // Cuánto se ve del cajón (animado): la cámara de la escena se desplaza como mucho eso.
    val drawerShown by animateDpAsState(if (drawerOpen && gameState?.active != null) PetDrawerWidth else 0.dp)
    val camera = remember { SceneCamera() }
    var shopTab by remember { mutableStateOf(ShopTab.eggs) }
    var feedback by remember { mutableStateOf<String?>(null) } // aviso breve (comida, compras...)
    var handTool by remember { mutableStateOf<HandTool?>(null) }
    val groundFood = remember { mutableStateListOf<GroundFood>() }
    var nextFoodId by remember { mutableStateOf(0L) }
    // Cuántas veces se ha celebrado algo de cada mascota (peticiones y deseos cumplidos).
    val celebrations = remember { mutableStateMapOf<String, Int>() }

    // Lo que pasa en la vida de las mascotas se cuenta con el mismo aviso; lo cumplido, además, se celebra.
    LaunchedEffect(controller) {
        controller.events.collect { event ->
            // Sin energía, en vez del aviso se sugiere darle una barra.
            if (event is LifeEvent.Exhausted) exhausted = event.petId else feedback = lifeEventMessage(event)
            val celebrated = when (event) {
                is LifeEvent.NeedFulfilled -> event.petId
                is LifeEvent.WishFulfilled -> event.petId
                is LifeEvent.Rested -> event.petId
                else -> null
            }
            celebrated?.let { celebrations[it] = (celebrations[it] ?: 0) + 1 }
        }
    }

    // El aviso desaparece solo al cabo de un rato.
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(2_500)
            feedback = null
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val current = gameState
        val biome = current?.currentBiome
        val pet = current?.active
        if (current == null || biome == null) {
            // Sin bioma solo mientras carga (la partida nueva y las migradas siempre tienen uno).
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            return@BoxWithConstraints
        }

        // La comida dejada en un bioma no viaja con el jugador (ni los charcos, que se secan solos).
        LaunchedEffect(biome) { groundFood.clear() }
        val puddles = rememberGroundPuddles(biome)
        // Cada comida desaparece sola si nadie se la come a tiempo.
        for (item in groundFood) {
            key(item.id) {
                LaunchedEffect(item.id) {
                    delay(GameRules.GROUND_FOOD_LIFETIME_MS)
                    groundFood.removeAll { it.id == item.id }
                }
            }
        }
        // Sin mascota seleccionada no hay barra de acciones: nada en la mano.
        LaunchedEffect(pet == null) { if (pet == null) handTool = null }
        // Atrás suelta la herramienta antes que nada.
        if (handTool != null) PlatformBackHandler { handTool = null }

        // El tutorial: la etapa, lo que toca y el pájaro (o huevo) que se está criando.
        val stage = TutorialRules.stageOf(current)
        val step = TutorialRules.stepOf(current)
        val guided = TutorialRules.petOf(current)
        // Al nacer el pájaro de la etapa, se selecciona.
        LaunchedEffect(guided?.id, guided?.isEgg) {
            if (guided != null && !guided.isEgg && current.activeId != guided.id) controller.switchTo(guided.id)
        }
        LaunchedEffect(step) {
            // Nada en la mano ni la tienda abierta de un paso a otro.
            handTool = null
            showingShop = false
            if (step == TutorialStep.equip || step == TutorialStep.learn || step == TutorialStep.train) {
                panelTab = PetPanelTab.combat
                drawerOpen = true
            }
        }
        // En la última etapa, siempre con el pájaro que aprende la mejora.
        LaunchedEffect(step, current.activeId) {
            if (TutorialRules.isUpgradeStage(current) && guided != null && current.activeId != guided.id) controller.switchTo(guided.id)
        }
        // Al completar una etapa (se ha equipado lo aprendido), se cierra el libro; con la última, el aviso final.
        var lastStage by remember { mutableStateOf(current.tutorialStage) }
        var tutorialDone by remember { mutableStateOf(false) }
        LaunchedEffect(current.tutorialStage) {
            if (current.tutorialStage > lastStage) {
                // La última acaba en el árbol de mejoras: que se vea estallar la estrella antes de cerrarlo.
                if (current.tutorialStage == TutorialRules.DONE) delay(1_600)
                showingSkills = false
                bookSkill = null
                tutorialDone = current.tutorialStage == TutorialRules.DONE
            }
            lastStage = current.tutorialStage
        }

        /** Durante el tutorial, si ahora no se puede hacer algo que solo toca en los pasos [allowed]: lo avisa y devuelve true. */
        fun notYet(vararg allowed: TutorialStep): Boolean {
            if (step == null || step in allowed) return false
            handTool = null
            feedback = "Primero: " + TutorialTexts.banner(stage, step, guided, false, systemNowMillis()).second.replaceFirstChar { it.lowercase() }
            return true
        }

        // Abre la ventana del huevo (sorpresa o, con [choose], eligiendo especie) si cabe; si no, avisa de por qué no.
        fun requestEgg(choose: Boolean = false) {
            handTool = null
            if (GameRules.isFull(current)) {
                feedback = "Has llegado a la capacidad máxima (${GameRules.MAX_PETS} mascotas). Libera a alguna para hacer sitio."
                return
            }
            buyingEgg = choose
        }

        // Abre la tienda en la sección [tab].
        fun openShop(tab: ShopTab) {
            if (notYet(TutorialStep.buyEgg)) return
            handTool = null
            shopTab = tab
            showingShop = true
        }

        // Lo que señala la flecha del tutorial.
        val targets = when (step) {
            TutorialStep.buyEgg -> if (pet == null) setOf(TutorialTarget.emptyEgg, TutorialTarget.hatch) else setOf(TutorialTarget.shop, TutorialTarget.shopEgg, TutorialTarget.hatch)
            TutorialStep.feed -> if (handTool == null) setOf(TutorialTarget.feed, TutorialTarget.food) else emptySet()
            TutorialStep.wake -> setOf(TutorialTarget.wake)
            TutorialStep.stages, TutorialStep.boss -> setOf(TutorialTarget.fight)
            TutorialStep.equip, TutorialStep.learn, TutorialStep.train -> setOf(TutorialTarget.book)
            TutorialStep.decoy -> setOf(TutorialTarget.decoy)
            TutorialStep.waitEgg, TutorialStep.waitGrowth, null -> emptySet()
        }
        CompositionLocalProvider(LocalTutorialTargets provides targets) {

        BiomeScene(
            biome = biome,
            pets = current.biomePets,
            activeId = current.activeId,
            // Tocar una mascota la selecciona y abre su Info en el cajón.
            onPetTapped = { id ->
                if (id != current.activeId) controller.switchTo(id)
                panelTab = PetPanelTab.info
                drawerOpen = true
            },
            // Tocar un huevo enseña lo que le falta para eclosionar (y se puede acelerar).
            onEggTapped = { id -> speedUpFor = id },
            modifier = Modifier.fillMaxSize(),
            dayPhase = dayPhase,
            walkStartInset = if (pet != null) ActionBarWidth else 0.dp,
            // Pasean por todo el ancho: lo que tapa el cajón se ve moviendo la cámara.
            camera = camera,
            viewportEndInset = drawerShown,
            handTool = handTool,
            groundFood = groundFood,
            // Si una pidió esa comida (su antojo), va ella primero.
            // En el tutorial, mientras hay que darle de comer, solo va el polluelo guiado.
            wantsFood = { p, food ->
                if (step == TutorialStep.feed) p.id == guided?.id && GameRules.wantsGroundFood(p, food)
                else GameRules.wantsGroundFood(p, food, current.biomePets)
            },
            requestOf = CareRequests::current,
            // El corazón de "bien cuidada" (en el modo de pruebas lo estarían siempre: no se muestra).
            wellCared = { current.gameMode == GameMode.normal && PetCare.isWellCared(it.needs) },
            celebrations = celebrations,
            // El agua deja un charco: va a bañarse la seleccionada si le falta aseo, y las que lo pidan.
            puddles = puddles.items,
            wantsBath = { GameRules.wantsBath(it, isActive = it.id == current.activeId) },
            onPuddleDropped = { x, depth ->
                // El charco se deja siempre; van a bañarse las que lo quieran (GameRules.wantsBath).
                puddles.drop(x, depth)
            },
            onWaterTapped = { x, depth -> puddles.callToWater(x, depth) },
            decor = current.decorOf(biome),
            onPuddleUsed = puddles::used,
            onBathed = { _, petId ->
                val bather = current.byId(petId) ?: return@BiomeScene
                batheAndDescribe(controller, bather)?.let { feedback = it }
            },
            // Cada ración se paga al dejarla en el suelo (el manjar gasta uno de los guardados).
            onFoodDropped = { food, x, depth ->
                if (controller.payForFood(food)) {
                    groundFood += GroundFood(nextFoodId++, food, x, depth, systemNowMillis())
                    if (food == Food.rareTreat && (controller.gameState.value?.rareTreats ?: 0) <= 0) handTool = null
                } else {
                    feedback = foodRefusedMessage(food, GameRules.foodPrice(current, food), current.gold)
                }
            },
            onFoodEaten = { foodId, petId ->
                val item = groundFood.firstOrNull { it.id == foodId } ?: return@BiomeScene
                groundFood.remove(item)
                val eater = current.byId(petId) ?: return@BiomeScene
                feedback = feedAndDescribe(controller, eater, item.food)
            },
        )

        // Los regalos, en el suelo de este bioma hasta que se recogen con un toque.
        for (ground in current.groundGifts.filter { it.biome == biome }) {
            key(ground.id) {
                GroundGiftView(
                    ground,
                    Modifier
                        .offset(x = maxWidth * ground.x.toFloat() - GroundGiftSize / 2, y = maxHeight * ground.y.toFloat() - GroundGiftSize / 2)
                        // Son parte del mundo: se mueven con la cámara.
                        .offset { IntOffset(-camera.offsetPx.roundToInt(), 0) },
                ) {
                    handTool = null
                    controller.pickUpGift(ground.id)?.let { picked ->
                        // Una pluma se enseña en grande; las monedas y el manjar, con el aviso.
                        if (picked.feather != null) pickedFeather = picked else feedback = giftMessage(picked)
                    }
                }
            }
        }

        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            Row(Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
                OptionsButton({
                    handTool = null
                    onOptions()
                })
                // La tienda: todo lo que se compra (abre en la última pestaña vista; de entrada, los huevos).
                WoodIconButton(GameIcon.Shop, "Tienda", { openShop(shopTab.takeIf { it.inShop && step == null } ?: ShopTab.eggs) }, Modifier.padding(start = 6.dp).tutorialTarget(TutorialTarget.shop, ArrowSide.below), size = TopButtonSize, badge = GameIcon.Cards.takeIf { step == null && SpeciesCardRules.unopened(current) > 0 })
                // Los biomas, aparte de la tienda: viajar a otro o comprarlo.
                WoodIconButton(GameIcon.Biome, "Biomas", { if (!notYet()) openShop(ShopTab.biomes) }, Modifier.padding(start = 6.dp), size = TopButtonSize)
                // La rutina diaria (partida normal): tareas, racha y cofres; con un cofre por abrir, lleva una moneda.
                if (current.gameMode == GameMode.normal) {
                    WoodIconButton(GameIcon.Star, "Rutina diaria", {
                        handTool = null
                        if (!notYet()) showingDaily = true
                    }, Modifier.padding(start = 6.dp), size = TopButtonSize, badge = GameIcon.Coin.takeIf { current.chests.isNotEmpty() })
                }
                // El oro se toca entero (sin "+"); los diamantes, con su "+": se compran con dinero.
                CurrencyCounter(GameIcon.Coin, current.gold, GameUi.Gold, "Oro", { if (!notYet()) openShop(ShopTab.resources) }, Modifier.padding(start = 6.dp))
                CurrencyCounter(GameIcon.Diamond, current.diamonds, GameUi.Diamond, "Diamantes", { if (!notYet()) openShop(ShopTab.diamonds) }, plus = step == null)
            }
            // Combatir: hace falta alguna mascota que pueda luchar (GameRules.canFight: adulta, despierta y
            // con energía); la seleccionada no tiene por qué luchar.
            fun tryFight() {
                handTool = null
                if (notYet(TutorialStep.stages, TutorialStep.boss)) return
                val adults = current.pets.filter { !it.isEgg && !it.species.isChick }
                when {
                    adults.isEmpty() -> feedback = "Aún no tienes ninguna mascota que sepa luchar"
                    // Si ninguna puede por falta de energía, se sugiere una barra (a la seleccionada, si es una de ellas).
                    adults.none(GameRules::canFight) && adults.any(GameRules::isExhausted) ->
                        exhausted = adults.filter(GameRules::isExhausted).let { tired -> tired.firstOrNull { it.id == current.activeId } ?: tired.first() }.id
                    adults.none(GameRules::canFight) -> feedback = "Tus mascotas que saben luchar están durmiendo, sin energía o entrenando"
                    else -> onFight()
                }
            }

            if (pet != null) {
                ActionBar(
                    pet = pet,
                    handTool = handTool,
                    // Cada opción suelta lo que hubiera en la mano: solo hay una seleccionada a la vez.
                    // Con comida en la mano, el botón la suelta; si no, abre el menú de comidas.
                    // Elegir cualquier opción que no sea dormir despierta a la mascota seleccionada.
                    onFeed = feed@{
                        if (notYet(TutorialStep.feed, TutorialStep.stages, TutorialStep.boss)) return@feed
                        controller.wake()
                        if (handTool is HandTool.FoodItem) {
                            handTool = null
                        } else {
                            handTool = null
                            choosingFood = true
                        }
                    },
                    onToggleSleep = sleep@{
                        if (notYet(TutorialStep.wake)) return@sleep
                        handTool = null
                        controller.toggleSleep()
                        // Despertarla en su horario de sueño: se cansa muy rápido (SleepRules).
                        controller.gameState.value?.active?.let(::sleepHoursWarning)?.let { feedback = it }
                    },
                    onClean = {
                        controller.wake()
                        handTool = if (handTool == HandTool.Water) null else HandTool.Water
                    },
                    onFight = ::tryFight,
                    modifier = Modifier.align(Alignment.BottomStart).padding(top = TopBarHeight),
                    energyBars = current.energyBars,
                    onEnergyBar = {
                        handTool = null
                        feedback = if (controller.useEnergyBar()) "¡${pet.name} recupera toda la energía!"
                        else "${pet.name} ya tiene la energía llena"
                    },
                    decoyEnabled = !pet.isTraining,
                    onDecoy = decoy@{
                        if (notYet(TutorialStep.decoy)) return@decoy
                        handTool = null
                        when {
                            pet.species.isChick -> feedback = "${pet.name} aún es un polluelo"
                            pet.needs.isSleeping -> feedback = "${pet.name} está durmiendo"
                            else -> onDecoy()
                        }
                    },
                )
            } else {
                // Sin ninguna seleccionada: invita a comprar un huevo, salvo si ya hay uno incubándose (lleva su cuenta
                // atrás encima, y tocarlo abre su espera).
                if (current.biomePets.none { it.isEgg }) {
                    EmptyBiomeCard(
                        eggPrice = GameRules.eggPrice(current),
                        onBuyEgg = { requestEgg() },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }

        // El cajón de la derecha, de todo el alto y pegado al borde (fuera de los márgenes seguros), con
        // sus pestañas verticales a la izquierda: la mascota seleccionada.
        // Sin mascota no hay nada que enseñar: ni se ve.
        if (pet != null) PetDrawer(
            open = drawerOpen,
            revealed = drawerShown,
            onToggle = { drawerOpen = !drawerOpen },
            tabs = PetPanelTab.entries,
            tab = panelTab,
            onTab = {
                panelTab = it
                drawerOpen = true
            },
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
                StatsPanel(
                    pet = pet,
                    socialization = PetDerivedNeeds.socialization(pet, current),
                    satisfaction = PetDerivedNeeds.satisfaction(pet, current),
                    combat = PetCombatStatsRules.statsFor(pet),
                    // Los pájaros del tutorial no se liberan ni se mudan hasta que acaba.
                    onRelease = if (TutorialRules.isGuided(current, pet)) null else ({ confirmRelease = pet }),
                    // Un polluelo que aún no se sabe qué será no tiene a dónde mudarse.
                    onMigrate = if (TutorialRules.isGuided(current, pet) || GameRules.habitatsOf(pet).isEmpty()) null else ({ migrating = pet.id }),
                    embedded = true,
                    tab = panelTab,
                    // Modo de pruebas: el nivel se sube y baja a mano, en Info (los polluelos no tienen).
                    onChangeLevel = if (current.gameMode == GameMode.test && !pet.species.isChick) {
                        { delta -> controller.changeLevelForTesting(pet.id, delta) }
                    } else null,
                    // Mientras crece o entrena: el reloj de arena de Info abre la ventana para terminar ya.
                    onSpeedUp = { speedUpFor = pet.id },
                    onRename = { renaming = pet.id },
                    speciesLevel = SpeciesCardRules.levelOf(current, pet.species),
                    onSpeciesInfo = { speciesInfo = pet.species },
                    // Bajo los stats de combate: sus tres huecos de habilidades (tocar uno abre el libro).
                    combatExtras = {
                        // Los huevos y los polluelos no tienen habilidades.
                        if (!pet.isEgg && !pet.species.isChick) {
                            EquippedSkillsRow(pet, GameRules.isManualSlotUnlocked(current), onOpen = { skill ->
                                handTool = null
                                bookSkill = skill?.id
                                showingSkills = true
                            })
                        }
                    },
                    // Fijos abajo de la pestaña Combate, en una fila de todo el ancho: el libro y las plumas.
                    combatFooter = {
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (!pet.isEgg && !pet.species.isChick) {
                                WoodButton("Libro de habilidades", {
                                    handTool = null
                                    bookSkill = null
                                    showingSkills = true
                                }, Modifier.tutorialTarget(TutorialTarget.book, ArrowSide.above).weight(1f).fillMaxHeight(), icon = GameIcon.Skills, stacked = true)
                            }
                            WoodButton("Plumas", {
                                handTool = null
                                showingFeathers = true
                            }, Modifier.weight(1f).fillMaxHeight(), icon = GameIcon.Plumage, stacked = true)
                        }
                    },
                )
        }

        // La tienda. En biomas, elegir uno comprado viaja a él; uno sin comprar, lo compra (si alcanza) y viaja.
        ShopDrawer(
            open = showingShop,
            tab = shopTab,
            gameState = current,
            onTab = { shopTab = it },
            onBuyEgg = { choose ->
                showingShop = false
                requestEgg(choose)
            },
            onDecorate = { controller.decorateBiome(biome, it) },
            onPickBiome = { picked ->
                val diamondPrice = GameRules.biomeDiamondPrice(picked)
                if (current.isUnlocked(picked)) {
                    controller.enterBiome(picked)
                    showingShop = false
                } else if (diamondPrice != null && current.diamonds >= diamondPrice) {
                    // Con diamantes, siempre se confirma antes de gastarlos.
                    confirmBiome = picked
                } else if (controller.buyBiome(picked)) {
                    showingShop = false
                    feedback = "¡Bienvenida a ${picked.label.lowercase()}!"
                } else if (diamondPrice != null) {
                    // Sin diamantes suficiente, a la sección de los diamantes (como en las tiendas de los juegos de cartas).
                    feedback = "Te faltan ${DiamondRules.missing(current, diamondPrice)} diamantes para este bioma (cuesta $diamondPrice)"
                    shopTab = ShopTab.diamonds
                } else {
                    feedback = "Te faltan ${GameRules.BIOME_PRICE - current.gold} de oro para este bioma (cuesta ${GameRules.BIOME_PRICE})"
                }
            },
            onBuySpecies = { species ->
                feedback = if (controller.buySpecies(species)) "¡${species.label} desbloqueada! Ya puede salir en sus biomas"
                else "No se ha podido desbloquear"
            },
            onBuyOffer = { offer ->
                feedback = when {
                    !controller.buyDiamondOffer(offer) -> "Te faltan diamantes"
                    offer.gold > 0 -> "+${offer.gold} de oro"
                    else -> "+${offer.energyBars} ${if (offer.energyBars == 1) "barra" else "barras"} de energía"
                }
            },
            onPurchaseDiamonds = { amount ->
                controller.purchaseDiamonds(amount)
                feedback = "+$amount diamantes (pago simulado)"
            },
            onClose = { showingShop = false },
            guided = step != null,
            onBuyPack = { pack -> if (!controller.buyCardPack(pack)) feedback = "Te faltan diamantes" },
            onOpenPack = { pack -> controller.openCardPack(pack)?.let { openedPack = pack to it } },
        )
        openedPack?.let { (pack, cards) ->
            CardRevealDialog(
                pack, cards,
                onAgain = if (SpeciesCardRules.packsOf(current, pack) > 0) ({ openedPack = controller.openCardPack(pack)?.let { pack to it } }) else null,
                onDismiss = { openedPack = null },
            )
        }
        speciesInfo?.let { SpeciesInfoDialog(it, current, onDismiss = { speciesInfo = null }) }

        if (showingDaily) {
            DailyRoutineDialog(current, onOpenChest = controller::openDailyChest, onDismiss = { showingDaily = false })
        }
        if (showingFeathers) {
            FeatherBagDialog(
                gameState = current,
                // Abre el árbol de esa habilidad de esa mascota, encima de la bolsa.
                onOpenTree = { petId, skillId -> featherTree = petId to skillId },
                onAddForTesting = controller::addFeatherForTesting,
                onDropForTesting = current.activeId?.let { id -> { controller.dropFeatherForTesting(id) } },
                onDismiss = { showingFeathers = false },
            )
        }
        if (choosingFood) {
            FoodPickerSheet(
                onPicked = { food ->
                    choosingFood = false
                    handTool = HandTool.FoodItem(food)
                },
                onDismiss = { choosingFood = false },
                price = { GameRules.foodPrice(current, it) },
                rareTreats = current.rareTreats,
                only = stage?.food?.takeIf { step == TutorialStep.feed },
            )
        }
        // Desde la bolsa de plumas, el árbol de la mascota elegida (no tiene por qué ser la seleccionada).
        val treeTarget = featherTree
        val skillsPet = treeTarget?.let { current.byId(it.first) } ?: pet?.takeIf { !it.isEgg && showingSkills }
        if (skillsPet != null && (showingSkills || treeTarget != null)) {
            // En el tutorial, la habilidad cuya primera mejora hay que aprender (y terminar de entrenar).
            val lessonUpgrade = if ((step == TutorialStep.learn || step == TutorialStep.train) && skillsPet.id == guided?.id) TutorialRules.upgradedSkill(skillsPet) else null
            SkillsDialog(
                pet = skillsPet,
                initialSelected = (treeTarget?.second ?: bookSkill)?.let { PetSkillsCatalog.combatSkill(it) } ?: lessonUpgrade,
                initialTree = treeTarget != null,
                familySkills = GameRules.knownByAnyPet(current).takeIf { current.gameMode == GameMode.normal },
                lessonSkill = if (step == TutorialStep.equip && stage != null && skillsPet.id == guided?.id) TutorialRules.learned(skillsPet, stage) else null,
                lessonUpgrade = lessonUpgrade,
                onEquip = { skillId, slot -> controller.equipSkill(skillsPet.id, skillId, slot) },
                onUnequip = { slot -> controller.unequipSlot(skillsPet.id, slot) },
                manualUnlocked = GameRules.isManualSlotUnlocked(current),
                gameMode = current.gameMode,
                onUpgrade = { skillId, upgrade -> controller.upgradeSkill(skillsPet.id, skillId, upgrade) },
                diamonds = current.diamonds,
                onFinishTraining = { controller.finishTrainingNow(skillsPet.id) },
                onResetSkillPoints = { controller.resetSkillPoints(skillsPet.id) },
                onRefundUpgrade = { skillId, upgrade -> controller.refundUpgrade(skillsPet.id, skillId, upgrade) },
                feathers = current.feathers,
                onLearnUpgrade = { skillId, upgrade -> controller.learnUpgrade(skillsPet.id, skillId, upgrade) },
                reset = SkillResetInfo.of(current, skillsPet),
                onDismiss = {
                    showingSkills = false
                    featherTree = null
                    bookSkill = null
                },
                // Con los números reales de la mascota (sus stats de combate y sus mejoras de ahora).
                info = { skill ->
                    duelSkillInfo(
                        skill, PetCombatStatsRules.statsFor(skillsPet),
                        skillsPet.progression.upgradesFor(current.gameMode)[skill.id].orEmpty(),
                    )
                },
            )
        }
        buyingEgg?.let { choose ->
            PetNameDialog(
                biome = biome,
                price = GameRules.eggPrice(current),
                submit = { name, species, instant ->
                    val error = if (instant) controller.hatch(name, species) else controller.buyEgg(name, species)
                    if (error == null && !instant) feedback = "¡Huevo comprado! Se está incubando"
                    error
                },
                onDismiss = { buyingEgg = null },
                testTools = current.gameMode == GameMode.test,
                defaultName = { GameRules.defaultName(current, it.label) },
                unlocked = GameRules.unlockedSpecies(current),
                gold = current.gold,
                diamonds = current.diamonds,
                incubationMs = GameRules.EGG_INCUBATION_MS,
                // Desde "Huevo a elegir", la primera especie desbloqueada del bioma ya elegida.
                initialChoice = if (choose) GameRules.unlockedSpecies(current).filter { biome in it.biomes }.minByOrNull { DiamondRules.chosenEggPrice(it) } else null,
                guided = step != null,
                collection = current,
            )
        }
        speedUpFor?.let { id ->
            val waiting = current.byId(id)
            if (waiting == null) {
                speedUpFor = null
            } else {
                WaitDialog(
                    pet = waiting,
                    diamonds = current.diamonds,
                    onSpeedUp = {
                        val done = when {
                            waiting.isEgg -> controller.hatchNow(id)
                            waiting.species.isChick -> controller.growNow(id)
                            else -> controller.finishTrainingNow(id)
                        }
                        if (!done) feedback = "Te faltan diamantes"
                    },
                    onDismiss = { speedUpFor = null },
                    // La especie de los huevos del tutorial la decide lo que coma el polluelo.
                    canChooseSpecies = !TutorialRules.isGuided(current, waiting),
                    unlocked = GameRules.unlockedSpecies(current),
                    collection = current,
                    onChooseSpecies = { species ->
                        feedback = if (controller.chooseEggSpecies(id, species)) "¡El huevo de ${waiting.name} será de ${species.label.lowercase()}!"
                        else "Te faltan diamantes"
                    },
                )
            }
        }
        // El tutorial: lo que toca, en una franja bajo la barra de arriba (centrada en lo que deja ver el
        // cajón), y la flecha hacia el suelo con la comida en la mano.
        if (step != null && !showingShop) {
            val holding = handTool is HandTool.FoodItem
            val now = rememberNowMillis()
            val (icon, text) = TutorialTexts.banner(stage, step, guided, holding, now)
            Box(Modifier.fillMaxSize().safeDrawingPadding().padding(start = ActionBarWidth, end = drawerShown + if (pet != null) PetDrawerRailWidth else 0.dp)) {
                // Al coger el primero, la tarjeta del bioma vacío ocupa el centro: la franja va debajo, sin pisarla.
                Column(
                    if (pet == null && step == TutorialStep.buyEgg) Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
                    else Modifier.align(Alignment.TopCenter).padding(top = TopBarHeight + 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Las esperas no llevan franja (su cuenta atrás va encima del huevo o del polluelo): se enseña a
                    // acabarlas ya con los diamantes regalados.
                    if (guided == null || step != TutorialStep.waitEgg && step != TutorialStep.waitGrowth) {
                        TutorialBanner(icon, text)
                    } else {
                        val egg = step == TutorialStep.waitEgg
                        DiamondButton(
                            if (egg) "Abrir ya" else "Que crezca ya",
                            if (egg) GameRules.hatchNowCost(guided, now) else GrowthRules.speedUpCost(guided, now),
                            current.diamonds,
                            { if (egg) controller.hatchNow(guided.id) else controller.growNow(guided.id) },
                            Modifier.tutorialPointer(true, ArrowSide.right),
                        )
                    }
                }
                if (step == TutorialStep.feed && holding) TutorialArrow(Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp))
            }
            // El aviso del paso, la primera vez que se llega a él.
            val key = "${current.tutorialStage}-$step"
            TutorialTexts.message(stage, step, guided)?.takeIf { key !in tutorialSeen }?.let { message ->
                TutorialDialog(message.title, message.lines) { tutorialSeen += key }
            }
        }
        if (tutorialDone) {
            TutorialDialog(TutorialTexts.done.title, TutorialTexts.done.lines, button = "¡A jugar!") { tutorialDone = false }
        }
        // Sin energía: una barra se la llena de golpe (si mientras tanto la ha recuperado, nada).
        exhausted?.let { id ->
            val tired = current.byId(id)?.takeIf(GameRules::isExhausted)
            if (tired == null) {
                exhausted = null
            } else if (!showingSkills && !showingShop && openedPack == null) {
                fun give() {
                    exhausted = null
                    if (controller.useEnergyBar(id)) feedback = "¡${tired.name} recupera toda la energía!"
                }
                EnergyBarDialog(
                    tired, current.energyBars, current.diamonds,
                    onUse = ::give,
                    onBuy = { if (controller.buyDiamondOffer(DiamondOffer.energyBar)) give() else feedback = "Te faltan diamantes" },
                    onDismiss = { exhausted = null },
                )
            }
        }
        renaming?.let { id ->
            current.byId(id)?.let { RenameDialog(it.name, submit = { name -> controller.renamePet(id, name) }, onDismiss = { renaming = null }) }
        }
        migrating?.let { id ->
            val mover = current.byId(id)
            if (mover == null) {
                migrating = null
            } else {
                MigrateDialog(
                    mover, current,
                    onPick = { target ->
                        migrating = null
                        if (controller.migratePet(id, target)) feedback = "¡${mover.name} se ha mudado a ${target.label.lowercase()}!"
                    },
                    onLocked = {
                        migrating = null
                        openShop(ShopTab.biomes)
                    },
                    onDismiss = { migrating = null },
                )
            }
        }
        // El aviso, por encima de todo (también de la tienda).
        feedback?.let { FeedbackBubble(it, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 20.dp)) }
        confirmBiome?.let { target ->
            DiamondConfirmDialog(
                cost = GameRules.biomeDiamondPrice(target) ?: 0,
                available = current.diamonds,
                what = "Comprar ${target.label.lowercase()} y viajar allí.",
                onConfirm = {
                    confirmBiome = null
                    if (controller.buyBiome(target)) {
                        showingShop = false
                        feedback = "¡Bienvenida a ${target.label.lowercase()}!"
                    } else {
                        feedback = "Te faltan diamantes"
                    }
                },
                onDismiss = { confirmBiome = null },
            )
        }
        pickedFeather?.let { gift ->
            gift.feather?.let { FeatherPickupDialog(it, gift.giver, onDismiss = { pickedFeather = null }) }
        }
        confirmRelease?.let { target ->
            ConfirmDialog(
                title = "¿Liberar a ${target.name}?",
                message = "No volverá.",
                confirmLabel = "Liberar",
                danger = true,
                onConfirm = {
                    confirmRelease = null
                    controller.release(target.id)
                },
                onDismiss = { confirmRelease = null },
            )
        }
        } // LocalTutorialTargets
    }
}

/**
 * La ventana de la espera de [pet] (SpeedUpDialog): si es un huevo, lo que le falta para eclosionar; un
 * polluelo, para crecer (y su especie, si ya está decidida); una adulta, la mejora que entrena (con las
 * partículas de aprender). [onSpeedUp] la termina ya con diamantes. Si ya no espera nada, se cierra sola.
 * En un huevo, además, se puede pagar para que sea **exactamente** de una especie desbloqueada ([unlocked])
 * de su bioma ([onChooseSpecies]; GameRules.chooseEggSpecies).
 */
@Composable
private fun WaitDialog(
    pet: PetEntity,
    diamonds: Int,
    onSpeedUp: () -> Unit,
    onDismiss: () -> Unit,
    canChooseSpecies: Boolean = true,
    unlocked: Set<PetSpecies> = emptySet(),
    collection: GameStateEntity = GameStateEntity.newGame,
    onChooseSpecies: (PetSpecies) -> Unit = {},
) {
    val now = rememberNowMillis()
    when {
        pet.isEgg -> {
            val remaining = ((pet.hatchesAt ?: now) - now).coerceAtLeast(0)
            SpeedUpDialog(
                title = "Huevo de ${pet.name}",
                description = pet.destinedSpecies?.let { "Será ${it.label.lowercase()}." },
                remainingMs = remaining,
                progress = (1f - remaining.toFloat() / GameRules.EGG_INCUBATION_MS).coerceIn(0f, 1f),
                cost = GameRules.hatchNowCost(pet, now),
                diamonds = diamonds,
                onSpeedUp = onSpeedUp,
                onDismiss = onDismiss,
                extra = if (canChooseSpecies) ({ EggSpeciesChooser(pet, unlocked, diamonds, collection, onChooseSpecies) }) else null,
            ) { GameIconImage(GameIcon.Egg, 84.dp) }
        }
        pet.species.isChick -> SpeedUpDialog(
            title = "${pet.name} está creciendo",
            description = listOfNotNull(
                pet.destinedSpecies?.let { "Será ${it.label.lowercase()}." },
                if (GrowthRules.hasEaten(pet)) null
                else GrowthRules.requestedMeal(pet)?.let { "Pide ${it.label.lowercase()}." } ?: "Además del tiempo, tiene que comer.",
            ).joinToString(" ").ifEmpty { null },
            remainingMs = GrowthRules.remainingMs(pet, now),
            progress = GrowthRules.progress(pet, now),
            cost = GrowthRules.speedUpCost(pet, now),
            diamonds = diamonds,
            onSpeedUp = onSpeedUp,
            onDismiss = onDismiss,
        ) { BirdFrame(pet.species, 84.dp) }
        pet.isTraining -> {
            val t = pet.training!!
            val skill = PetSkillsCatalog.combatSkill(t.skillId)
            SpeedUpDialog(
                title = "${pet.name} está entrenando",
                description = "${upgradeName(t.upgrade, skill)}" + (skill?.let { " · ${it.name}" } ?: ""),
                remainingMs = TrainingRules.remainingMs(pet, now),
                progress = TrainingRules.progress(pet, now),
                cost = TrainingRules.speedUpCost(pet, now),
                diamonds = diamonds,
                onSpeedUp = onSpeedUp,
                onDismiss = onDismiss,
                training = true,
            ) { BirdFrame(pet.species, 84.dp) }
        }
        // Ya no espera nada (ha terminado): se cierra sola.
        else -> LaunchedEffect(pet.id) { onDismiss() }
    }
}

/** Bioma sin mascotas: invita a comprar (o estrenar gratis) un huevo. */
@Composable
private fun EmptyBiomeCard(eggPrice: Int, onBuyEgg: () -> Unit, modifier: Modifier = Modifier) {
    WoodPanel(modifier.padding(24.dp)) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            GameIconImage(GameIcon.Egg, 72.dp)
            OutlinedText("Este bioma está vacío", GameUi.title(22.sp))
            Spacer(Modifier.height(14.dp))
            WoodButton(
                if (eggPrice == 0) "Huevo gratis" else "Huevo · $eggPrice",
                onBuyEgg,
                Modifier.tutorialTarget(TutorialTarget.emptyEgg, ArrowSide.left),
                icon = if (eggPrice == 0) GameIcon.Egg else GameIcon.Coin,
            )
        }
    }
}

/**
 * Elegir la especie de un huevo que ya tienes: la fila de las especies de su bioma (las bloqueadas, en
 * silueta) con su precio en diamantes; tocar una enseña su información y, si está desbloqueada, el botón verde la paga
 * (DiamondRules.chosenEggPrice). Su polluelo crecerá a esa especie coma lo que coma.
 */
@Composable
private fun EggSpeciesChooser(egg: PetEntity, unlocked: Set<PetSpecies>, diamonds: Int, collection: GameStateEntity, onChoose: (PetSpecies) -> Unit) {
    var choice by remember(egg.id) { mutableStateOf<PetSpecies?>(null) }
    Text("Elegir su especie", style = GameUi.text(15.sp, GameUi.Gold))
    BiomeSpeciesRow(
        biome = egg.biome, unlocked = unlocked, withChick = false,
        selected = choice ?: egg.destinedSpecies,
        onTap = { choice = it },
        showPrices = true,
        collection = collection,
    )
    val picked = choice
    if (picked != null) SpeciesInfo(picked, collection)
    if (picked != null && picked in unlocked && picked != egg.destinedSpecies) {
        DiamondButton("Que sea ${picked.label.lowercase()}", DiamondRules.chosenEggPrice(picked), diamonds, {
            onChoose(picked)
            choice = null
        })
    }
}
