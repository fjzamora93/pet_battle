package com.petbattle.features.biome.presentation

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
import com.petbattle.features.biome.presentation.widgets.MenuTab
import com.petbattle.features.biome.presentation.widgets.GameMenuDrawer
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
import com.petbattle.features.biome.presentation.widgets.CoinCounter
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_species.domain.isChick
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

/** Botón del huevo, junto al engranaje (del mismo tamaño). */
private val EggButtonSize = 48.dp

/** Alto de la barra de arriba (engranaje, huevo, monedas...): la columna de acciones no pasa de ahí. */
private val TopBarHeight = 56.dp

/**
 * Pantalla principal. El jugador empieza en la pradera y compra huevos y biomas con el oro de
 * los combates (nunca elige especie); los polluelos crecen según lo que comen.
 *
 * Distribución del HUD sobre la escena del bioma:
 * - arriba a la izquierda, el engranaje de opciones, el huevo (comprar uno) y las monedas;
 * - arriba, a continuación, el nivel de la mascota seleccionada;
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
 * El único lugar donde se encuentran el controlador y la escena.
 */
@Composable
fun BiomeScreen(controller: PetController, onFight: () -> Unit, onOptions: () -> Unit, onDecoy: () -> Unit = {}) {
    val gameState by controller.gameState.collectAsState()
    val dayPhase by controller.dayPhase.collectAsState()
    var naming by remember { mutableStateOf(false) }
    var choosingFood by remember { mutableStateOf(false) }
    var confirmRelease by remember { mutableStateOf<PetEntity?>(null) }
    var showingSkills by remember { mutableStateOf(false) }
    var showingBiomes by remember { mutableStateOf(false) }
    var showingFeathers by remember { mutableStateOf(false) }
    var showingDaily by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(true) }
    // Cuánto se ve del cajón (animado): la cámara de la escena se desplaza como mucho eso.
    val drawerShown by animateDpAsState(if (drawerOpen) PetDrawerWidth else 0.dp)
    val camera = remember { SceneCamera() }
    var menuTab by remember { mutableStateOf(MenuTab.biomes) }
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

        // Compra un huevo si cabe y alcanza el oro; si no, avisa de por qué no.
        fun requestEgg() {
            handTool = null
            if (GameRules.isFull(current)) {
                feedback = "Has llegado a la capacidad máxima (${GameRules.MAX_PETS} mascotas). Libera a alguna para hacer sitio."
                return
            }
            val missing = GameRules.goldMissingForEgg(current)
            if (missing == 0) {
                naming = true
            } else {
                feedback = "Te faltan $missing de oro para un huevo (cuesta ${GameRules.EGG_PRICE})"
            }
        }

        BiomeScene(
            biome = biome,
            pets = current.biomePets,
            activeId = current.activeId,
            // Tocar una mascota la selecciona.
            onPetTapped = { id -> if (id != current.activeId) controller.switchTo(id) },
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
                // El huevo: compra uno nuevo directamente, en el bioma actual.
                WoodIconButton(GameIcon.Egg, "Comprar huevo", ::requestEgg, Modifier.padding(start = 6.dp), size = EggButtonSize)
                // Los biomas: abre el menú para viajar a otro o comprarlo.
                WoodIconButton(GameIcon.Biome, "Biomas", {
                    handTool = null
                    showingBiomes = true
                }, Modifier.padding(start = 6.dp), size = EggButtonSize)
                // La rutina diaria (partida normal): tareas, racha y cofres; con un cofre por abrir, lleva una moneda.
                if (current.gameMode == GameMode.normal) {
                    WoodIconButton(GameIcon.Star, "Rutina diaria", {
                        handTool = null
                        showingDaily = true
                    }, Modifier.padding(start = 6.dp), size = EggButtonSize, badge = GameIcon.Coin.takeIf { current.chests.isNotEmpty() })
                }
                CoinCounter(current.gold, onShop = ::requestEgg, Modifier.padding(start = 6.dp))
                // El nivel de la mascota seleccionada, a continuación (centrado chocaba con las monedas).
                if (pet != null) {
                    LevelBadge(
                        pet, Modifier.padding(start = 16.dp),
                        // Modo de pruebas: el nivel se sube y baja a mano, en su ficha (los polluelos no tienen).
                        onChangeLevel = if (current.gameMode == GameMode.test && !pet.species.isChick) {
                            { delta -> controller.changeLevelForTesting(pet.id, delta) }
                        } else null,
                    )
                }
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
                            adults.none(GameRules::canFight) -> feedback = "Tus mascotas que saben luchar están durmiendo o sin energía"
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
                EmptyBiomeCard(
                    eggPrice = GameRules.eggPrice(current),
                    onBuyEgg = ::requestEgg,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            feedback?.let { FeedbackBubble(it, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) }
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

        // El menú de biomas: elegir uno comprado viaja a él; uno sin comprar, lo compra (si alcanza el oro) y viaja.
        GameMenuDrawer(
            open = showingBiomes,
            tab = menuTab,
            gameState = current,
            onTab = { menuTab = it },
            onBuyEgg = {
                showingBiomes = false
                requestEgg()
            },
            onPickBiome = { picked ->
                if (current.isUnlocked(picked)) {
                    controller.enterBiome(picked)
                    showingBiomes = false
                } else if (controller.buyBiome(picked)) {
                    showingBiomes = false
                } else {
                    feedback = "Te faltan ${GameRules.BIOME_PRICE - current.gold} de oro para este bioma (cuesta ${GameRules.BIOME_PRICE})"
                }
            },
            onClose = { showingBiomes = false },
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
                onResetUpgrades = { skillId -> controller.resetSkillUpgrades(skillsPet.id, skillId) },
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
        if (naming) {
            PetNameDialog(
                biome = biome,
                price = GameRules.eggPrice(current),
                submit = { name, species -> controller.hatch(name, species) },
                onDismiss = { naming = false },
                pickSpecies = current.gameMode == GameMode.test,
                defaultName = { GameRules.defaultName(current, it.label) },
                unlocked = GameRules.unlockedSpecies(current),
            )
        }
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
