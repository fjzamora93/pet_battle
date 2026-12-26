package com.petbattle

import com.petbattle.design_system.components.EnergyBarOffer
import kotlinx.coroutines.delay
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.design_system.components.chestPrizes
import com.petbattle.design_system.components.TreasureChest
import kotlin.random.Random
import com.petbattle.features.biome.presentation.widgets.CardRevealDialog
import com.petbattle.design_system.components.SpeciesInfoDialog
import com.petbattle.design_system.components.EnergyBarDialog
import com.petbattle.design_system.components.OptionsDialog
import com.petbattle.design_system.components.TestModeDialog
import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.design_system.components.PetNameDialog
import com.petbattle.design_system.components.DiamondConfirmDialog
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.PetSheet
import com.petbattle.design_system.components.StatsPanel
import com.petbattle.design_system.components.NeedInfoDialog
import com.petbattle.design_system.components.SocialInfo
import com.petbattle.design_system.components.needInfo
import com.petbattle.shared_features.pet_status.domain.CareNeed
import com.petbattle.design_system.components.PetPanelTab
import com.petbattle.design_system.components.EquippedSkillsRow
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.GameIcon
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.dp
import com.petbattle.features.biome.presentation.widgets.FeatherPickupDialog
import com.petbattle.design_system.components.SkillsBook
import com.petbattle.design_system.components.UpgradeConstellation
import com.petbattle.features.biome.presentation.BiomeScreen
import com.petbattle.features.biome.presentation.widgets.FeatherBagDialog
import com.petbattle.features.biome.presentation.widgets.ShopDrawer
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.features.biome.presentation.widgets.ShopTab
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.PetSheet
import com.petbattle.features.biome.presentation.widgets.LeftTheNestDialog
import com.petbattle.shared_features.pet_status.domain.InheritanceRules
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.SkillTraining
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/**
 * Capturas de la tienda (cada sección), del HUD con las esperas (un huevo incubándose, un polluelo
 * creciendo y una adulta entrenando, con sus partículas), de la ventana del huevo y del árbol de
 * mejoras con una mejora entrenándose. Se guardan en build/visual/shop-*.png para revisarlas a ojo.
 */
class ShopVisualTest {
    private val now = System.currentTimeMillis()
    private val out = File("build/visual").apply { mkdirs() }

    private fun snapshot(name: String, width: Int = 1600, height: Int = 800, content: @Composable () -> Unit) {
        ImageComposeScene(width, height, Density(2f)).use { scene ->
            scene.setContent(content)
            var t = 0L
            repeat(30) {
                scene.render(t)
                t += 50_000_000L
                Thread.sleep(20)
            }
            File(out, "shop-$name.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }

    /** Una partida normal con una adulta entrenando, un polluelo y un huevo, en la pradera. */
    private fun game(): GameStateEntity {
        val kestrel = PetEntity.newborn("Cerni", PetSpecies.kestrel, now, id = "cerni", biome = Biome.grassland).copy(
            training = SkillTraining(PetSkillsCatalog.fireBurn.id, SkillUpgrade.pierce, GameMode.normal, now - 600_000, now + 1_200_000),
        )
        val chick = PetEntity.hatch("Pío", Biome.grassland, now - 1_000_000, id = "pio")
        val egg = PetEntity.egg("Huevito", null, Biome.grassland, now, now + 900_000, id = "egg")
        return GameStateEntity.newGame.copy(
            gameMode = GameMode.normal, gold = 42, diamonds = 135, freeEggUsed = true,
            pets = listOf(kestrel, chick, egg), activeId = kestrel.id,
            // Cartas en todos los puntos: una especie a medias, otra completa, otra comprada y con niveles, y paquetes sin abrir.
            speciesCards = mapOf(PetSpecies.crow to 1, PetSpecies.skylark to 3, PetSpecies.hoopoe to 4, PetSpecies.kestrel to 12, PetSpecies.robin to 3),
            purchasedSpecies = listOf(PetSpecies.kestrel), cardPacks = mapOf(CardPack.normal to 2),
        )
    }

    @Test
    fun rendersEveryShopSection() {
        val state = game()
        for (tab in ShopTab.entries) {
            snapshot(tab.name) {
                Box(Modifier.fillMaxSize()) {
                    ShopDrawer(
                        open = true, tab = tab, gameState = state, onTab = {}, onBuyEgg = {}, onPickBiome = {},
                        onBuySpecies = {}, onBuyOffer = {}, onPurchaseDiamonds = {}, onClose = {},
                    )
                }
            }
        }
    }

    @Test
    fun rendersTheHudWithWaits() {
        val store = InMemoryKeyValueStore()
        runBlocking { LocalPetRepository(store).save(game()) }
        val controller = PetController(
            LocalPetRepository(store), { System.currentTimeMillis() }, CoroutineScope(Dispatchers.Unconfined),
            autoTick = false, hourAt = { 9 },
        )
        runBlocking { controller.load() }
        snapshot("hud") { BiomeScreen(controller, onFight = {}, onOptions = {}) }
    }

    @Test
    fun rendersTheEggDialog() {
        val state = game()
        snapshot("egg") {
            PetNameDialog(
                biome = Biome.grassland, price = 10, submit = { _, _, _ -> null }, onDismiss = {},
                unlocked = GameRules.unlockedSpecies(state), gold = 42, diamonds = 135,
                incubationMs = GameRules.EGG_INCUBATION_MS, initialChoice = PetSpecies.sparrow, collection = state,
            )
        }
    }

    /** El cofre de la rutina: cerrado, a medio abrir y con sus premios; y los paquetes con las probabilidades de depuración. */
    @Test
    fun rendersTheChestOpeningAndTheDebugTexts() {
        val reward = ChestReward(gold = 40, energyBars = 2, freeEggs = 1, diamonds = 5, packs = listOf(CardPack.normal, CardPack.special))
        ImageComposeScene(1600, 800, Density(2f)).use { scene ->
            scene.setContent { TreasureChestStates(reward) }
            var t = 0L
            for (name in listOf("cerrado", "tiembla", "salta", "luz", "premios")) {
                repeat(if (name == "premios") 40 else 7) {
                    scene.render(t)
                    t += 50_000_000L
                    Thread.sleep(20)
                }
                File(out, "shop-chest-$name.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            }
        }
        snapshot("options-debug") { OptionsDialog(true, {}, {}, testing = false) }
    }

    /** Un cofre que se abre solo a los 400 ms. */
    @Composable
    private fun TreasureChestStates(reward: ChestReward) {
        var opened by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { delay(400); opened = true }
        InsetPanel(Modifier.fillMaxSize()) { TreasureChest(opened, chestPrizes(reward), {}) }
    }

    /** Las cartas de un paquete, la ficha de una especie, la sugerencia de la barra de energía y las opciones con el modo de pruebas. */
    @Test
    fun rendersTheNewDialogs() {
        val state = game()
        val (_, cards) = SpeciesCardRules.openPack(SpeciesCardRules.addPacks(state, CardPack.legendary), CardPack.legendary, Random(4))!!
        snapshot("pack-closed") { CardRevealDialog(CardPack.legendary, cards, onAgain = {}, onDismiss = {}) }
        snapshot("pack-open") { CardRevealDialog(CardPack.legendary, cards, onAgain = {}, onDismiss = {}, initiallyShown = true) }
        snapshot("species-info") { SpeciesInfoDialog(PetSpecies.kestrel, state, onDismiss = {}) }
        snapshot("species-hidden", 900, 1100) { SpeciesInfoDialog(PetSpecies.redKite, state, onDismiss = {}) }
        snapshot("energy") { EnergyBarDialog(state.pets.first(), 2, 30, {}, {}, {}) }
        snapshot("energy-buy") { EnergyBarDialog(state.pets.first(), 0, 30, {}, {}, {}) }
        snapshot("options") { OptionsDialog(true, {}, {}, testing = false) }
        snapshot("options-tutorial") { OptionsDialog(true, {}, {}, testing = false, onSkipTutorial = {}) }
        for ((name, node) in mapOf("start" to 0, "middle" to 30)) {
            snapshot("test-mode-$name") { TestModeDialog(state.copy(campaignProgress = node), onPick = {}, onDismiss = {}) }
        }
        snapshot("test-mode-portrait", 820, 1700) { TestModeDialog(state.copy(campaignProgress = 30), onPick = {}, onDismiss = {}) }
        // La despedida de los padres de una cría, y su ficha antes de crecer.
        snapshot("nest") {
            LeftTheNestDialog(LifeEvent.LeftTheNest("cria", "Cría 1", PetSpecies.robin, listOf("Rojo", "Chispa"), tier = 3, level = 7, skills = 4, upgrades = 9), onDismiss = {})
        }
        val pair = listOf("Rojo", "Chispa").map { PetEntity.newborn(it, PetSpecies.robin, now, id = it, biome = Biome.grassland) }
        val child = PetEntity.hatch("Cría 1", Biome.grassland, now, id = "cria")
            .copy(destinedSpecies = PetSpecies.robin, parents = pair.map(InheritanceRules::parentOf), bornTier = 3)
        snapshot("bred-sheet", 700, 900) { InsetPanel { PetSheet(child) } }
    }

    @Test
    fun rendersTheSkillsBookAndTreeWhileTraining() {
        val pet = game().pets.first()
        snapshot("book") { SkillsBook(pet, onEquip = { _, _ -> }, onDismiss = {}, gameMode = GameMode.normal, diamonds = 135) }
        // Activas 1 y 2 con Réplica elegida (Rebote y Penetración, bloqueadas) mientras aprende la Estática; y la activa 3.
        val chosen = listOf(SkillUpgrade.burst, SkillUpgrade.replica)
        for (skill in listOf(PetSkillsCatalog.electricBolt, PetSkillsCatalog.megaspark)) snapshot("tree-${skill.id}") {
            UpgradeConstellation(
                skill = skill,
                chosen = chosen,
                learned = chosen + SkillUpgrade.pierce + SkillUpgrade.replica2,
                free = false, canAfford = true, pointsText = "2 puntos de habilidad",
                onUnlock = {}, onReset = {}, onClose = {},
                training = SkillUpgrade.staticCharge.takeIf { skill == PetSkillsCatalog.electricBolt }, trainingRemainingMs = 1_200_000, trainingProgress = 0.33f,
                speedUpCost = 9, diamonds = 135,
            )
        }
        // Activas 5: la de oscuridad (Bruma oscura tras Réplica) y la de tierra (Gran círculo y Petrificación).
        val center = listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.cooldown)
        for (skill in listOf(PetSkillsCatalog.shadows, PetSkillsCatalog.runeCircle)) snapshot("tree-${skill.id}") {
            UpgradeConstellation(
                skill = skill, chosen = center, learned = center + SkillUpgrade.mark, free = false, canAfford = true,
                pointsText = "2 puntos de habilidad", onUnlock = {}, onReset = {}, onClose = {}, diamonds = 135,
            )
        }
    }

    @Test
    fun rendersTheFeatherBag() {
        var state = game()
        // Un petirrojo (fuego) libre, además del cernícalo que entrena; y unas cuantas plumas.
        val robin = PetEntity.newborn("Rojo", PetSpecies.robin, now, id = "rojo", biome = Biome.grassland)
        state = state.copy(pets = state.pets + robin)
        val bag = listOf(
            FeatherEntity(PetElement.fire, 1) to 3, FeatherEntity(PetElement.fire, 3) to 1, FeatherEntity(PetElement.air, 2) to 2,
            FeatherEntity(PetElement.water, 1) to 5, FeatherEntity(PetElement.light, 4) to 1, FeatherEntity(PetElement.darkness, 5) to 1,
            FeatherEntity(PetElement.blood, 2) to 2, FeatherEntity(PetElement.electric, 1) to 1, FeatherEntity(PetElement.earth, 3) to 4,
        )
        for ((feather, n) in bag) repeat(n) { state = FeatherRules.add(state, feather) }
        snapshot("feathers") { FeatherBagDialog(state, onOpenTree = { _, _ -> }, onAddForTesting = {}, onDismiss = {}) }
        snapshot("feathers-phone", 800, 1600) { FeatherBagDialog(state, onOpenTree = { _, _ -> }, onAddForTesting = {}, onDismiss = {}) }
    }

    /**
     * La ficha de la pestaña Info del cajón (nivel y experiencia, especie, rareza...), la pluma recién
     * recogida en grande y la confirmación de un gasto de diamantes.
     */
    @Test
    fun rendersThePetInfoThePickedFeatherAndTheDiamondConfirmation() {
        val state = game()
        val kestrel = state.pets.first()
        val robin = PetEntity.newborn("Rojo", PetSpecies.robin, now, id = "rojo", biome = Biome.grassland)
        snapshot("pet-info", 600, 900) {
            InsetPanel(Modifier.fillMaxSize()) {
                PetSheet(kestrel, onSpeedUp = {})
                PetSheet(robin)
            }
        }
        snapshot("feather-picked") { FeatherPickupDialog(FeatherEntity(PetElement.water, 4), "Rojo", onDismiss = {}) }
        snapshot("diamond-confirm") { DiamondConfirmDialog(30, 135, "Comprar alta montaña y viajar allí.", onConfirm = {}, onDismiss = {}) }
    }

    /** La pestaña Necesidades del cajón (la que se abre al tocar una mascota) y la explicación de una necesidad. */
    @Test
    fun rendersTheNeedsTabAndItsExplanations() {
        val kestrel = game().pets.first()
        snapshot("drawer-needs", 560, 800) {
            Box(Modifier.width(272.dp).fillMaxSize()) {
                StatsPanel(kestrel, 50.0, 75.0, PetCombatStatsRules.statsFor(kestrel), onRelease = {}, embedded = true, tab = PetPanelTab.needs)
            }
        }
        snapshot("need-energy") { NeedInfoDialog(GameIcon.Energy, "Energía", needInfo(CareNeed.energy), action = { EnergyBarOffer(kestrel, 3, 0, {}, {}, Modifier.fillMaxWidth()) }) {} }
        snapshot("need-social") { NeedInfoDialog(GameIcon.Social, "Social", SocialInfo) {} }
    }

    /** La pestaña Combate del cajón: stats, los tres huecos (la habilidad 2 bloqueada) y, fijos abajo, el libro y las plumas. */
    @Test
    fun rendersTheCombatTabOfTheDrawer() {
        val kestrel = game().pets.first()
        snapshot("drawer-combat", 560, 1000) {
            Box(Modifier.width(272.dp).fillMaxSize()) {
                StatsPanel(
                    pet = kestrel, socialization = 80.0, satisfaction = 75.0,
                    combat = PetCombatStatsRules.statsFor(kestrel), onRelease = {}, embedded = true,
                    tab = PetPanelTab.combat,
                    combatExtras = { EquippedSkillsRow(kestrel, manualUnlocked = false, onOpen = {}) },
                    combatFooter = {
                        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WoodButton("Libro de habilidades", {}, Modifier.weight(1f).fillMaxHeight(), icon = GameIcon.Skills, stacked = true)
                            WoodButton("Plumas", {}, Modifier.weight(1f).fillMaxHeight(), icon = GameIcon.Plumage, stacked = true)
                        }
                    },
                )
            }
        }
    }
}
