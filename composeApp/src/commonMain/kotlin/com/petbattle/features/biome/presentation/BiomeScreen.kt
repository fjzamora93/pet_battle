package com.petbattle.features.biome.presentation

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
import com.petbattle.design_system.components.LevelBadge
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
import com.petbattle.features.biome.presentation.widgets.ShopTab
import com.petbattle.features.biome.presentation.widgets.ShopDrawer
import com.petbattle.design_system.components.SpeedUpDialog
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
import com.petbattle.features.biome.presentation.widgets.PetDrawerButtonSize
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
 * - arriba a la izquierda, el engranaje de opciones, la **tienda** (ShopDrawer: huevos, biomas,
 *   especies, recursos y diamantes), los biomas (la tienda en su sección de biomas, para viajar), la
 *   rutina diaria y los contadores de **oro** y **diamantes** (su "+" abre su sección de la tienda);
 * - debajo, junto a la columna de acciones, el nivel de la mascota seleccionada (con el reloj de arena
 *   si crece o entrena);
 * - a la derecha, un cajón (PetDrawer) de todo el alto, abierto de entrada, que se abre y cierra en
 *   horizontal con la flecha de su lateral, con los estados y stats de la mascota seleccionada (con
 *   scroll); abajo a la derecha, siempre a la vista (encima del cajón), la bolsa de plumas
 *   coleccionables y el libro de habilidades (SkillsDialog).
 *   Las mascotas pasean también por detrás de él: la cámara de la escena (SceneCamera) se desplaza
 *   para dejar a la seleccionada lo más centrada posible en lo que se ve;
 * - abajo a la izquierda, la columna de acciones: los cuidados juntos en una tarjeta, con el
 *   minijuego del señuelo (comida y agua se llevan en la mano y se usan sobre la escena:
 *   manteniendo pulsado con el agua se ducha a la mascota y la comida se deja en el suelo
 *   tocándolo) y, debajo, más grande, combatir. No sube más allá de la barra de arriba.
 *
 * Las **esperas** (un huevo que se incuba, un polluelo que crece, una mejora que se entrena) se abren en
 * una ventana (SpeedUpDialog) con lo que falta y el botón de terminar ya con diamantes: tocando el huevo,
 * tocando el polluelo ya seleccionado, o con el reloj de arena junto a su nivel.
 *
 * El único lugar donde se encuentran el controlador y la escena.
 */
@Composable
fun BiomeScreen(controller: PetController, onFight: () -> Unit, onOptions: () -> Unit, onDecoy: () -> Unit = {}) {
    val gameState by controller.gameState.collectAsState()
    val dayPhase by controller.dayPhase.collectAsState()
    // Ventana del huevo nuevo: null cerrada; false, sorpresa; true, eligiendo especie.
    var buyingEgg by remember { mutableStateOf<Boolean?>(null) }
    // Mascota (huevo, polluelo o la que entrena) cuya espera se está viendo para acelerarla.
    var speedUpFor by remember { mutableStateOf<String?>(null) }
    var choosingFood by remember { mutableStateOf(false) }
    var confirmRelease by remember { mutableStateOf<PetEntity?>(null) }
    var showingSkills by remember { mutableStateOf(false) }
    var showingShop by remember { mutableStateOf(false) }
    var showingFeathers by remember { mutableStateOf(false) }
    var showingDaily by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(true) }
    // Cuánto se ve del cajón (animado): la cámara de la escena se desplaza como mucho eso.
    val drawerShown by animateDpAsState(if (drawerOpen) PetDrawerWidth else 0.dp)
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
            feedback = lifeEventMessage(event)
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
            handTool = null
            shopTab = tab
            showingShop = true
        }

        BiomeScene(
            biome = biome,
            pets = current.biomePets,
            activeId = current.activeId,
            // Tocar una mascota la selecciona; tocar el polluelo ya seleccionado enseña lo que le falta para crecer.
            onPetTapped = { id ->
                if (id != current.activeId) controller.switchTo(id)
                else if (current.byId(id)?.species?.isChick == true) speedUpFor = id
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
            wantsFood = { p, food -> GameRules.wantsGroundFood(p, food, current.biomePets) },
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
                    controller.pickUpGift(ground.id)?.let { picked -> feedback = giftMessage(picked) }
                }
            }
        }

        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(8.dp)) {
            Row(Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
                OptionsButton({
                    handTool = null
                    onOptions()
                })
                // La tienda: todo lo que se compra (abre en la última sección vista).
                WoodIconButton(GameIcon.Shop, "Tienda", { openShop(shopTab) }, Modifier.padding(start = 6.dp), size = TopButtonSize)
                // Los biomas: la tienda en su sección de biomas, para viajar a otro o comprarlo.
                WoodIconButton(GameIcon.Biome, "Biomas", { openShop(ShopTab.biomes) }, Modifier.padding(start = 6.dp), size = TopButtonSize)
                // La rutina diaria (partida normal): tareas, racha y cofres; con un cofre por abrir, lleva una moneda.
                if (current.gameMode == GameMode.normal) {
                    WoodIconButton(GameIcon.Star, "Rutina diaria", {
                        handTool = null
                        showingDaily = true
                    }, Modifier.padding(start = 6.dp), size = TopButtonSize, badge = GameIcon.Coin.takeIf { current.chests.isNotEmpty() })
                }
                CurrencyCounter(GameIcon.Coin, current.gold, GameUi.Gold, "Oro", { openShop(ShopTab.resources) }, Modifier.padding(start = 6.dp))
                CurrencyCounter(GameIcon.Diamond, current.diamonds, GameUi.Diamond, "Diamantes", { openShop(ShopTab.diamonds) })
            }
            // El nivel de la mascota seleccionada, debajo de la barra y junto a la columna de acciones (en la
            // barra, con los dos contadores, lo tapaba el cajón).
            if (pet != null) {
                LevelBadge(
                    pet, Modifier.align(Alignment.TopStart).padding(start = ActionBarWidth + 4.dp, top = TopBarHeight + 4.dp),
                    // Modo de pruebas: el nivel se sube y baja a mano, en su ficha (los polluelos no tienen).
                    onChangeLevel = if (current.gameMode == GameMode.test && !pet.species.isChick) {
                        { delta -> controller.changeLevelForTesting(pet.id, delta) }
                    } else null,
                    // Mientras crece o entrena: el reloj de arena abre la ventana para terminar ya.
                    onSpeedUp = { speedUpFor = pet.id },
                )
            }
            if (pet != null) {
                ActionBar(
                    pet = pet,
                    handTool = handTool,
                    // Cada opción suelta lo que hubiera en la mano: solo hay una seleccionada a la vez.
                    // Con comida en la mano, el botón la suelta; si no, abre el menú de comidas.
                    // Elegir cualquier opción que no sea dormir despierta a la mascota seleccionada.
                    onFeed = {
                        controller.wake()
                        if (handTool is HandTool.FoodItem) {
                            handTool = null
                        } else {
                            handTool = null
                            choosingFood = true
                        }
                    },
                    onToggleSleep = {
                        handTool = null
                        controller.toggleSleep()
                        // Despertarla en su horario de sueño: se cansa muy rápido (SleepRules).
                        controller.gameState.value?.active?.let(::sleepHoursWarning)?.let { feedback = it }
                    },
                    onClean = {
                        controller.wake()
                        handTool = if (handTool == HandTool.Water) null else HandTool.Water
                    },
                    onFight = {
                        handTool = null
                        // Hace falta alguna mascota que pueda luchar (GameRules.canFight: adulta, despierta y
                        // con energía); la seleccionada no tiene por qué luchar.
                        val adults = current.pets.filter { !it.isEgg && !it.species.isChick }
                        when {
                            adults.isEmpty() -> feedback = "Aún no tienes ninguna mascota que sepa luchar"
                            adults.none(GameRules::canFight) -> feedback = "Tus mascotas que saben luchar están durmiendo, sin energía o entrenando"
                            else -> onFight()
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomStart).padding(top = TopBarHeight),
                    energyBars = current.energyBars,
                    onEnergyBar = {
                        handTool = null
                        feedback = if (controller.useEnergyBar()) "¡${pet.name} recupera toda la energía!"
                        else "${pet.name} ya tiene la energía llena"
                    },
                    decoyEnabled = !pet.isTraining,
                    onDecoy = {
                        handTool = null
                        when {
                            pet.species.isChick -> feedback = "${pet.name} aún es un polluelo: todavía no sabe usar habilidades"
                            pet.needs.isSleeping -> feedback = "${pet.name} está durmiendo"
                            else -> onDecoy()
                        }
                    },
                )
            } else {
                // Sin ninguna seleccionada: si hay un huevo incubándose, cuánto le falta; si no, invita a comprar uno.
                val incubating = current.biomePets.filter { it.isEgg }.minByOrNull { it.hatchesAt ?: 0L }
                if (incubating != null) {
                    IncubatingCard(incubating, onOpen = { speedUpFor = incubating.id }, modifier = Modifier.align(Alignment.Center))
                } else {
                    EmptyBiomeCard(
                        eggPrice = GameRules.eggPrice(current),
                        onBuyEgg = { requestEgg() },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }

        // El cajón de la derecha, de todo el alto y pegado al borde (fuera de los márgenes seguros):
        // los estados y stats de la mascota seleccionada.
        PetDrawer(
            open = drawerOpen,
            revealed = drawerShown,
            onToggle = { drawerOpen = !drawerOpen },
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            if (pet != null) {
                StatsPanel(
                    pet = pet,
                    socialization = PetDerivedNeeds.socialization(pet, current),
                    satisfaction = PetDerivedNeeds.satisfaction(pet, current),
                    combat = PetCombatStatsRules.statsFor(pet),
                    onRelease = { confirmRelease = pet },
                    embedded = true,
                    // Lo que tapan los botones de abajo: se puede seguir bajando hasta verlo.
                    bottomSpace = PetDrawerButtonSize + 8.dp,
                )
            }
        }
        // Plumas y libro, siempre a la vista abajo a la derecha (encima del cajón, abierto o cerrado).
        Row(
            Modifier.align(Alignment.BottomEnd).safeDrawingPadding().padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WoodIconButton(GameIcon.Plumage, "Bolsa de plumas", {
                handTool = null
                showingFeathers = true
            }, size = PetDrawerButtonSize)
            // Los huevos no tienen habilidades.
            if (pet != null && !pet.isEgg) {
                WoodIconButton(GameIcon.Skills, "Habilidades", {
                    handTool = null
                    showingSkills = true
                }, size = PetDrawerButtonSize)
            }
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
            onPickBiome = { picked ->
                val diamondPrice = GameRules.biomeDiamondPrice(picked)
                if (current.isUnlocked(picked)) {
                    controller.enterBiome(picked)
                    showingShop = false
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
        )

        if (showingDaily) {
            DailyRoutineDialog(current, onOpenChest = controller::openDailyChest, onDismiss = { showingDaily = false })
        }
        if (showingFeathers) {
            FeatherBagDialog(
                gameState = current,
                onGive = controller::giveFeather,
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
            )
        }
        val skillsPet = pet?.takeIf { !it.isEgg }
        if (showingSkills && skillsPet != null) {
            SkillsDialog(
                pet = skillsPet,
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
                onDismiss = { showingSkills = false },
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
                incubationMs = GameRules.incubationMs(current),
                // Desde "Huevo a elegir", la primera especie desbloqueada del bioma ya elegida.
                initialChoice = if (choose) GameRules.unlockedSpecies(current).filter { biome in it.biomes }.minByOrNull { DiamondRules.chosenEggPrice(it) } else null,
                lockedHint = { species -> lockedSpeciesHint(current, species) },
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
                    unlocked = GameRules.unlockedSpecies(current),
                    onChooseSpecies = { species ->
                        feedback = if (controller.chooseEggSpecies(id, species)) "¡El huevo de ${waiting.name} será de ${species.label.lowercase()}!"
                        else "Te faltan diamantes"
                    },
                )
            }
        }
        // El aviso, por encima de todo (también de la tienda).
        feedback?.let { FeedbackBubble(it, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 20.dp)) }
        confirmRelease?.let { target ->
            ConfirmDialog(
                title = "¿Liberar a ${target.name}?",
                message = "Volará libre y no volverá. No se puede deshacer.",
                confirmLabel = "Liberar",
                danger = true,
                onConfirm = {
                    confirmRelease = null
                    controller.release(target.id)
                },
                onDismiss = { confirmRelease = null },
            )
        }
    }
}

/** Por qué no se puede elegir [species] en un huevo y cómo desbloquearla (SpeciesShopRules). */
private fun lockedSpeciesHint(gameState: GameStateEntity, species: com.petbattle.shared_features.pet_species.domain.PetSpecies): String {
    if (SpeciesShopRules.statusOf(gameState, species) == SpeciesShopStatus.hidden) {
        return "Bloqueada: vence a su jefe en la campaña para ponerla a la venta en la tienda."
    }
    val price = SpeciesShopRules.price(species)
    val cost = if (price.inDiamonds) "${price.diamonds} diamantes" else "${price.gold} de oro"
    return "A la venta en la tienda (Especies) por $cost: cómprala para que salga en tus biomas."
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
    unlocked: Set<PetSpecies> = emptySet(),
    onChooseSpecies: (PetSpecies) -> Unit = {},
) {
    val now = rememberNowMillis()
    when {
        pet.isEgg -> {
            val remaining = ((pet.hatchesAt ?: now) - now).coerceAtLeast(0)
            SpeedUpDialog(
                title = "Huevo de ${pet.name}",
                description = pet.destinedSpecies?.let { "Se está incubando: nacerá un polluelo que crecerá a ${it.label.lowercase()}." }
                    ?: "Se está incubando: nacerá un polluelo y lo que coma decidirá su especie.",
                remainingMs = remaining,
                progress = (1f - remaining.toFloat() / GameRules.EGG_INCUBATION_MS).coerceIn(0f, 1f),
                cost = GameRules.hatchNowCost(pet, now),
                diamonds = diamonds,
                onSpeedUp = onSpeedUp,
                onDismiss = onDismiss,
                extra = { EggSpeciesChooser(pet, unlocked, diamonds, onChooseSpecies) },
            ) { GameIconImage(GameIcon.Egg, 84.dp) }
        }
        pet.species.isChick -> SpeedUpDialog(
            title = "${pet.name} está creciendo",
            description = pet.destinedSpecies?.let { "Crecerá a ${it.label.lowercase()}." }
                ?: "Su comida favorita decidirá en qué pájaro se convierte. Puedes seguir dándole de comer mientras crece.",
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
                description = "Aprende ${upgradeName(t.upgrade, skill)}" + (skill?.let { " (${it.name})" } ?: "") +
                    ". Mientras entrena no puede combatir.",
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

/** Bioma sin ninguna seleccionada pero con un huevo incubándose: cuánto le falta, y tocar abre su espera. */
@Composable
private fun IncubatingCard(egg: PetEntity, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val now = rememberNowMillis()
    WoodPanel(modifier.padding(24.dp)) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            GameIconImage(GameIcon.Egg, 72.dp)
            OutlinedText("Un huevo se está incubando", GameUi.title(22.sp))
            Spacer(Modifier.height(8.dp))
            InsetPanel(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${egg.name} eclosiona en ${formatDuration((egg.hatchesAt ?: now) - now)}.", style = GameUi.bodyText(15.sp), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(14.dp))
            WoodButton("Ver el huevo", onOpen, icon = GameIcon.Hourglass)
        }
    }
}

/** Bioma sin mascotas: invita a comprar (o estrenar gratis) un huevo. */
@Composable
private fun EmptyBiomeCard(eggPrice: Int, onBuyEgg: () -> Unit, modifier: Modifier = Modifier) {
    WoodPanel(modifier.padding(24.dp)) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            GameIconImage(GameIcon.Egg, 72.dp)
            OutlinedText("Este bioma está vacío", GameUi.title(22.sp))
            Spacer(Modifier.height(8.dp))
            InsetPanel {
                Text(
                    "Cría un polluelo: lo que le des de comer decidirá en qué pájaro se convierte.",
                    style = GameUi.bodyText(15.sp),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(14.dp))
            WoodButton(
                if (eggPrice == 0) "Nueva mascota (gratis)" else "Nueva mascota · $eggPrice de oro",
                onBuyEgg,
                icon = GameIcon.Egg,
            )
        }
    }
}

/**
 * Elegir la especie de un huevo que ya tienes: la fila de las especies de su bioma (las bloqueadas, en
 * silueta) con su precio en diamantes; tocar una desbloqueada la elige y el botón verde la paga
 * (DiamondRules.chosenEggPrice). Su polluelo crecerá a esa especie coma lo que coma.
 */
@Composable
private fun EggSpeciesChooser(egg: PetEntity, unlocked: Set<PetSpecies>, diamonds: Int, onChoose: (PetSpecies) -> Unit) {
    var choice by remember(egg.id) { mutableStateOf<PetSpecies?>(null) }
    Text("Elegir su especie", style = GameUi.text(15.sp, GameUi.Gold))
    BiomeSpeciesRow(
        biome = egg.biome, unlocked = unlocked, withChick = false,
        selected = choice ?: egg.destinedSpecies,
        onTap = { if (it in unlocked && it != egg.destinedSpecies) choice = it },
        showPrices = true,
    )
    val picked = choice
    if (picked != null) {
        DiamondButton("Que sea ${picked.label.lowercase()}", DiamondRules.chosenEggPrice(picked), diamonds, {
            onChoose(picked)
            choice = null
        })
    } else {
        Text(
            "Paga diamantes para que sea exactamente de una especie que ya tengas desbloqueada en este bioma.",
            style = GameUi.noteText(13.sp), textAlign = TextAlign.Center,
        )
    }
}
