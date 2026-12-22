package com.petbattle

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.design_system.components.PetNameDialog
import com.petbattle.design_system.components.SkillsBook
import com.petbattle.design_system.components.UpgradeConstellation
import com.petbattle.features.biome.presentation.BiomeScreen
import com.petbattle.features.biome.presentation.widgets.ShopDrawer
import com.petbattle.features.biome.presentation.widgets.ShopTab
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_species.domain.PetSpecies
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
            training = SkillTraining(PetSkillsCatalog.fireBurn.id, SkillUpgrade.damage, GameMode.normal, now - 600_000, now + 1_200_000),
        )
        val chick = PetEntity.hatch("Pío", Biome.grassland, now - 1_000_000, id = "pio")
        val egg = PetEntity.egg("Huevito", null, Biome.grassland, now, now + 900_000, id = "egg")
        return GameStateEntity.newGame.copy(
            gameMode = GameMode.normal, gold = 42, diamonds = 135, freeEggUsed = true,
            pets = listOf(kestrel, chick, egg), activeId = kestrel.id,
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
        snapshot("egg", 900, 1400) {
            PetNameDialog(
                biome = Biome.grassland, price = 10, submit = { _, _, _ -> null }, onDismiss = {},
                unlocked = GameRules.unlockedSpecies(state), gold = 42, diamonds = 135,
                incubationMs = GameRules.EGG_INCUBATION_MS, initialChoice = PetSpecies.sparrow,
            )
        }
    }

    @Test
    fun rendersTheSkillsBookAndTreeWhileTraining() {
        val pet = game().pets.first()
        snapshot("book") { SkillsBook(pet, onEquip = { _, _ -> }, onDismiss = {}, gameMode = GameMode.normal, diamonds = 135) }
        snapshot("tree") {
            UpgradeConstellation(
                skill = PetSkillsCatalog.fireBurn,
                chosen = listOf(SkillUpgrade.areaOfEffect),
                learned = listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.cooldown),
                free = false, canAfford = true, pointsText = "2 puntos de habilidad",
                onUnlock = {}, onReset = {}, onClose = {},
                training = SkillUpgrade.damage, trainingRemainingMs = 1_200_000, trainingProgress = 0.33f,
                speedUpCost = 9, diamonds = 135,
            )
        }
        assert(DiamondRules.premiumSpecies.isNotEmpty())
    }
}
