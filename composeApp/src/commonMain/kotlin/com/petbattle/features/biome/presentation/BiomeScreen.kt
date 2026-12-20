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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.petbattle.core.time.DayPhase
import com.petbattle.core.time.systemNowMillis
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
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
import com.petbattle.features.biome.presentation.widgets.GroundFeatherSize
import com.petbattle.features.biome.presentation.widgets.GroundFeatherView
import com.petbattle.features.biome.presentation.widgets.FeatherBagDialog
import com.petbattle.features.biome.presentation.widgets.MenuTab
import com.petbattle.features.biome.presentation.widgets.GameMenuDrawer
import com.petbattle.features.biome.presentation.widgets.ActionBar
import com.petbattle.features.biome.presentation.widgets.ActionBarWidth
import com.petbattle.features.biome.presentation.widgets.CoinCounter
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlinx.coroutines.delay

/** Lo que ocupa el botón del menú de juego (la escena deja ese hueco libre a la derecha). */
private val MenuButtonSize = 68.dp

/** Botón de habilidades (el libro), solo abajo a la derecha. */
private val SkillsButtonSize = MenuButtonSize

/** Botón del huevo, junto al engranaje (del mismo tamaño). */
private val EggButtonSize = 48.dp

/**
 * Pantalla principal. El jugador empieza en la pradera y compra huevos y biomas con el oro de
 * los combates (nunca elige especie); los polluelos crecen según lo que comen.
 *
 * Distribución del HUD sobre la escena del bioma:
 * - arriba a la izquierda, el engranaje de opciones, el huevo (comprar uno) y las monedas;
 * - arriba, a continuación, el nivel de la mascota seleccionada;
 * - arriba a la derecha, sus estados (desplegable, con scroll);
 * - abajo a la izquierda, la columna de acciones: los cuidados juntos en una tarjeta (comida y
 *   agua se llevan en la mano y se usan sobre la escena: manteniendo pulsado con el agua se ducha
 *   a la mascota y la comida se deja en el suelo tocándolo) y, debajo, más grande, combatir;
 * - abajo a la derecha, solo el libro de habilidades de la mascota seleccionada (SkillsDialog).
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
    var menuTab by remember { mutableStateOf(MenuTab.biomes) }
    var feedback by remember { mutableStateOf<String?>(null) } // aviso breve (comida, compras...)
    var handTool by remember { mutableStateOf<HandTool?>(null) }
    val groundFood = remember { mutableStateListOf<GroundFood>() }
    var nextFoodId by remember { mutableStateOf(0L) }

    // Huevos puestos y eclosiones: se cuentan con el mismo aviso.
    LaunchedEffect(controller) {
        controller.events.collect { event -> feedback = lifeEventMessage(event) }
    }

    // El aviso desaparece solo al cabo de un rato.
    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(2_500)
            feedback = null
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenHeight = maxHeight
        val current = gameState
        val biome = current?.currentBiome
        val pet = current?.active
        if (current == null || biome == null) {
            // Sin bioma solo mientras carga (la partida nueva y las migradas siempre tienen uno).
            Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            return@BoxWithConstraints
        }

        // La comida dejada en un bioma no viaja con el jugador.
        LaunchedEffect(biome) { groundFood.clear() }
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
            // Tocar una mascota la selecciona y la mima.
            onPetTapped = { id ->
                if (id != current.activeId) controller.switchTo(id)
                controller.cuddle()
            },
            modifier = Modifier.fillMaxSize(),
            dayPhase = dayPhase,
            walkStartInset = if (pet != null) ActionBarWidth else 0.dp,
            walkEndInset = MenuButtonSize,
            handTool = handTool,
            groundFood = groundFood,
            wantsFood = GameRules::wantsGroundFood,
            onPetShowered = { id, seconds ->
                val target = current.byId(id) ?: return@BiomeScene
                if (!controller.shower(id, seconds)) feedback = cleanRefusedMessage(target)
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

        // Las plumas regaladas, en el suelo de este bioma hasta que se recogen con un toque.
        for (ground in current.groundFeathers.filter { it.biome == biome }) {
            key(ground.id) {
                GroundFeatherView(
                    ground,
                    Modifier.offset(x = maxWidth * ground.x.toFloat() - GroundFeatherSize / 2, y = maxHeight * ground.y.toFloat() - GroundFeatherSize / 2),
                ) {
                    handTool = null
                    controller.pickUpFeather(ground.id)?.let { picked ->
                        feedback = "¡${picked.giver} te ha regalado una ${featherLabel(picked.feather)}! Ya está en la bolsa de plumas"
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
                // El huevo: compra uno nuevo directamente, en el bioma actual.
                WoodIconButton(GameIcon.Egg, "Comprar huevo", ::requestEgg, Modifier.padding(start = 6.dp), size = EggButtonSize)
                // Los biomas: abre el menú para viajar a otro o comprarlo.
                WoodIconButton(GameIcon.Biome, "Biomas", {
                    handTool = null
                    showingBiomes = true
                }, Modifier.padding(start = 6.dp), size = EggButtonSize)
                // La bolsa de plumas: darlas a una mascota para desbloquear mejoras.
                WoodIconButton(GameIcon.Plumage, "Bolsa de plumas", {
                    handTool = null
                    showingFeathers = true
                }, Modifier.padding(start = 6.dp), size = EggButtonSize)
                CoinCounter(current.gold, onShop = ::requestEgg, Modifier.padding(start = 6.dp))
                // El nivel de la mascota seleccionada, a continuación (centrado chocaba con las monedas).
                if (pet != null) LevelBadge(pet, Modifier.padding(start = 16.dp))
            }
            if (pet != null) {
                val social = PetDerivedNeeds.socialization(pet, current)
                StatsPanel(
                    pet = pet,
                    socialization = social,
                    satisfaction = PetDerivedNeeds.satisfaction(pet, current),
                    combat = PetCombatStatsRules.statsFor(pet),
                    onRelease = { confirmRelease = pet },
                    // Modo de pruebas: el nivel se sube y baja a mano (los polluelos no tienen).
                    onChangeLevel = if (current.gameMode == GameMode.test && !pet.species.isChick) {
                        { delta -> controller.changeLevelForTesting(pet.id, delta) }
                    } else null,
                    // Acaba por encima del botón de habilidades; si no cabe, hace scroll.
                    modifier = Modifier.align(Alignment.TopEnd)
                        .heightIn(max = screenHeight - SkillsButtonSize - 40.dp),
                )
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
                    },
                    onClean = {
                        controller.wake()
                        handTool = if (handTool == HandTool.Water) null else HandTool.Water
                    },
                    onFight = {
                        handTool = null
                        // Hace falta alguna mascota adulta (la seleccionada no tiene por qué luchar).
                        if (current.pets.none { !it.isEgg && !it.species.isChick }) {
                            feedback = "Aún no tienes ninguna mascota que sepa luchar"
                        } else {
                            controller.wake()
                            onFight()
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomStart),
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
            // El libro, solo: las habilidades de la mascota seleccionada (los huevos no tienen).
            if (pet != null && !pet.isEgg) {
                WoodIconButton(
                    GameIcon.Skills, "Habilidades", {
                        handTool = null
                        showingSkills = true
                    },
                    Modifier.align(Alignment.BottomEnd),
                    size = SkillsButtonSize,
                )
            }
            feedback?.let { FeedbackBubble(it, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) }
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
            )
        }
        val skillsPet = pet?.takeIf { !it.isEgg }
        if (showingSkills && skillsPet != null) {
            SkillsDialog(
                pet = skillsPet,
                onEquip = { skillId, slot -> controller.equipSkill(skillsPet.id, skillId, slot) },
                onUnequip = { slot -> controller.unequipSlot(skillsPet.id, slot) },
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
            )
        }
        confirmRelease?.let { target ->
            AlertDialog(
                onDismissRequest = { confirmRelease = null },
                title = { Text("¿Liberar a ${target.name}?") },
                text = { Text("Volará libre y no volverá. No se puede deshacer.") },
                confirmButton = {
                    Button(
                        onClick = {
                            confirmRelease = null
                            controller.release(target.id)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    ) { Text("Liberar") }
                },
                dismissButton = { TextButton(onClick = { confirmRelease = null }) { Text("Cancelar") } },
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
            Text("Este bioma está vacío", style = GameUi.text(22.sp))
            Spacer(Modifier.height(6.dp))
            Text(
                "Cría un polluelo: lo que le des de comer decidirá en qué pájaro se convierte.",
                style = GameUi.text(14.sp),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(14.dp))
            WoodButton(
                if (eggPrice == 0) "Nueva mascota (gratis)" else "Nueva mascota · $eggPrice de oro",
                onBuyEgg,
                icon = GameIcon.Egg,
            )
        }
    }
}
