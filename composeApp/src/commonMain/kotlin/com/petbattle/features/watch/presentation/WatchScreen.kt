package com.petbattle.features.watch.presentation

import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.core.time.systemNowMillis
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.core.ui.isRoundScreen
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.SkillResetInfo
import com.petbattle.design_system.components.OutlinedText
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
import com.petbattle.features.biome.presentation.batheAndDescribe
import com.petbattle.features.biome.presentation.sleepHoursWarning
import com.petbattle.features.biome.presentation.feedAndDescribe
import com.petbattle.features.biome.presentation.game.BiomeScene
import com.petbattle.features.combat.presentation.duelSkillInfo
import com.petbattle.features.biome.presentation.game.GroundFood
import com.petbattle.features.biome.presentation.game.HandTool
import com.petbattle.features.biome.presentation.game.rememberGroundPuddles
import com.petbattle.features.biome.presentation.lifeEventMessage
import com.petbattle.features.watch.presentation.widgets.PetSwitcher
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.CareRequests
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import kotlinx.coroutines.delay

/** Fotogramas por segundo de la escena en el reloj (ahorra batería y CPU). */
private const val WATCH_FPS = 30

/**
 * Profundidades a las que se mueve la mascota (0 = delante, 1 = al fondo): algo al fondo, para
 * que la fila de botones de abajo no le tape las patas.
 */
private val WatchDepths = 0.45..0.85

/** Engranaje, flecha de los estados y botón de cambiar de mascota. */
private val TopButton = 44.dp

/** Botones de acción de abajo: en reloj rectangular y en reloj redondo. */
private val ActionButton = 58.dp
private val RoundActionButton = 40.dp

/**
 * La única pantalla del flavor de reloj: el bioma con **una sola mascota** visible, la
 * seleccionada, sin ampliar (a la resolución de su hoja, para que no se pixele). Arriba, en el
 * centro, el engranaje, el desplegable para cambiar de mascota (PetSwitcher) y el de estados;
 * abajo, en fila, alimentar, limpiar, dormir y habilidades. La escena va a 30 fps. Sin mascotas
 * en el bioma, se puede criar una desde aquí. Si la pantalla es redonda ([roundScreen]), los
 * márgenes dejan todo dentro del círculo.
 */
@Composable
fun WatchScreen(
    controller: PetController,
    onOptions: () -> Unit,
    /** Pantalla redonda: se dejan libres sus esquinas (sustituible en tests). */
    roundScreen: Boolean = isRoundScreen(),
) {
    val gameState by controller.gameState.collectAsState()
    val dayPhase by controller.dayPhase.collectAsState()
    var choosingFood by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf(false) }
    var showingSkills by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var handTool by remember { mutableStateOf<HandTool?>(null) }
    val groundFood = remember { mutableStateListOf<GroundFood>() }
    var nextFoodId by remember { mutableStateOf(0L) }

    // El reloj no tiene combates: aquí no hay tutorial.
    LaunchedEffect(gameState?.tutorialStage) { if (gameState?.let(TutorialRules::isActive) == true) controller.skipTutorial() }
    LaunchedEffect(controller) {
        controller.events.collect { event -> feedback = lifeEventMessage(event) }
    }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(2_500)
            feedback = null
        }
    }

    // Atrás suelta la herramienta; sin nada en la mano, sale de la app (lo hace el sistema).
    if (handTool != null) PlatformBackHandler { handTool = null }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val buttonSize = if (roundScreen) RoundActionButton else ActionButton
        val current = gameState
        val biome = current?.currentBiome
        if (current == null || biome == null) {
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            return@BoxWithConstraints
        }
        val pet = current.active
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
        LaunchedEffect(pet == null) { if (pet == null) handTool = null }

        // En el reloj redondo se deja margen para la esfera (las esquinas no se ven); en uno
        // rectangular basta un margen pequeño.
        val topPad = if (roundScreen) screenHeight * 0.13f else 6.dp
        val bottomPad = if (roundScreen) screenHeight * 0.09f else 8.dp
        val sidePad = if (roundScreen) screenWidth * 0.08f else 8.dp
        BiomeScene(
            biome = biome,
            pets = listOfNotNull(pet),
            activeId = pet?.id,
            onPetTapped = {},
            modifier = Modifier.fillMaxSize(),
            dayPhase = dayPhase,
            // En el reloj redondo, que no se vaya a las esquinas (fuera de la esfera).
            walkStartInset = if (roundScreen) screenWidth * 0.15f else 0.dp,
            walkEndInset = if (roundScreen) screenWidth * 0.15f else 0.dp,
            depthRange = WatchDepths,
            // Al volar no sube por debajo de la fila de arriba (engranaje y desplegables).
            flightCeiling = topPad + TopButton + 4.dp,
            // Su nombre ya está en el panel de estados.
            showNames = false,
            maxFps = WATCH_FPS,
            handTool = handTool,
            groundFood = groundFood,
            wantsFood = GameRules::wantsGroundFood,
            requestOf = CareRequests::current,
            // Baño: el agua deja un charco y la mascota va a bañarse si le falta aseo.
            puddles = puddles.items,
            wantsBath = { GameRules.wantsBath(it, isActive = true) },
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
            onFoodDropped = { food, x, depth ->
                groundFood += GroundFood(nextFoodId++, food, x, depth, systemNowMillis())
            },
            onFoodEaten = { foodId, petId ->
                val item = groundFood.firstOrNull { it.id == foodId } ?: return@BiomeScene
                groundFood.remove(item)
                val eater = current.byId(petId) ?: return@BiomeScene
                feedback = feedAndDescribe(controller, eater, item.food)
            },
        )

        val edge = Modifier.padding(start = sidePad, end = sidePad, top = topPad, bottom = bottomPad)
        Box(Modifier.fillMaxSize().safeDrawingPadding().then(edge)) {
            // Arriba, en el centro: engranaje, cambiar de mascota y estados.
            Row(
                Modifier.align(Alignment.TopCenter),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OptionsButton({
                    handTool = null
                    onOptions()
                }, size = TopButton)
                if (current.biomePets.isNotEmpty()) {
                    PetSwitcher(
                        pets = current.biomePets,
                        active = pet,
                        onPick = { id ->
                            handTool = null
                            controller.switchTo(id)
                        },
                        buttonSize = TopButton,
                    )
                }
                if (pet != null && !pet.isEgg) {
                    val social = PetDerivedNeeds.socialization(pet, current)
                    StatsPanel(
                        pet = pet,
                        socialization = social,
                        satisfaction = PetDerivedNeeds.satisfaction(pet, current),
                        combat = PetCombatStatsRules.statsFor(pet),
                        onRelease = null,
                        modifier = Modifier.widthIn(max = screenWidth * 0.5f).heightIn(max = screenHeight * 0.65f),
                        // Plegado, solo la flecha (el nombre ya no hace falta en pantalla).
                        arrowButtonSize = TopButton,
                    )
                }
            }
            if (pet != null && !pet.isEgg) {
                // Abajo, en fila: alimentar, limpiar, dormir y habilidades.
                Row(Modifier.align(Alignment.BottomCenter), horizontalArrangement = Arrangement.spacedBy(if (roundScreen) 5.dp else 8.dp)) {
                    val food = (handTool as? HandTool.FoodItem)?.food
                    val sleeping = pet.needs.isSleeping
                    // Elegir comer o limpiar despierta a la mascota (dormida no haría nada).
                    WoodIconButton(food?.icon ?: GameIcon.Feed, "Alimentar", {
                        controller.wake()
                        val holdingFood = handTool is HandTool.FoodItem
                        handTool = null
                        if (!holdingFood) choosingFood = true
                    }, size = buttonSize, selected = food != null)
                    WoodIconButton(GameIcon.Wash, "Limpiar", {
                        controller.wake()
                        handTool = if (handTool == HandTool.Water) null else HandTool.Water
                    }, size = buttonSize, selected = handTool == HandTool.Water)
                    WoodIconButton(if (sleeping) GameIcon.Wake else GameIcon.Sleep, if (sleeping) "Despertar" else "Dormir", {
                        handTool = null
                        controller.toggleSleep()
                        // Despertarla en su horario de sueño: se cansa muy rápido (SleepRules).
                        controller.gameState.value?.active?.let(::sleepHoursWarning)?.let { feedback = it }
                    }, size = buttonSize)
                    WoodIconButton(GameIcon.Skills, "Habilidades", {
                        handTool = null
                        showingSkills = true
                    }, size = buttonSize)
                }
            } else if (pet == null) {
                NoPetCard(
                    eggPrice = GameRules.eggPrice(current),
                    onBuyEgg = {
                        val missing = GameRules.goldMissingForEgg(current)
                        if (missing == 0) naming = true
                        else feedback = "Te faltan $missing de oro para un huevo"
                    },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            feedback?.let {
                FeedbackBubble(
                    it,
                    Modifier.align(Alignment.BottomCenter).padding(bottom = buttonSize + 8.dp),
                    compact = true,
                )
            }
        }

        if (choosingFood) {
            FoodPickerSheet(
                onPicked = { food ->
                    choosingFood = false
                    handTool = HandTool.FoodItem(food)
                },
                onDismiss = { choosingFood = false },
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
                familySkills = GameRules.knownByAnyPet(current).takeIf { current.gameMode == GameMode.normal },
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
                // En el reloj, el huevo también se incuba (eligiendo especie, con diamantes).
                submit = { name, species, instant -> if (instant) controller.hatch(name, species) else controller.buyEgg(name, species) },
                onDismiss = { naming = false },
                testTools = current.gameMode == GameMode.test,
                defaultName = { GameRules.defaultName(current, it.label) },
                unlocked = GameRules.unlockedSpecies(current),
                gold = current.gold,
                diamonds = current.diamonds,
                incubationMs = GameRules.EGG_INCUBATION_MS,
                collection = current,
            )
        }
    }
}

/** Sin mascotas en el bioma: invita a criar una. */
@Composable
private fun NoPetCard(eggPrice: Int, onBuyEgg: () -> Unit, modifier: Modifier = Modifier) {
    WoodPanel(modifier) {
        Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            GameIconImage(GameIcon.Egg, 36.dp)
            OutlinedText("No hay ninguna mascota", GameUi.title(14.sp), textAlign = TextAlign.Center, outlineWidth = 4f)
            Spacer(Modifier.height(6.dp))
            WoodButton(if (eggPrice == 0) "Nueva (gratis)" else "Nueva · $eggPrice", onBuyEgg, icon = GameIcon.Egg)
        }
    }
}
