package com.petbattle

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.features.biome.presentation.game.BiomeScene
import com.petbattle.features.biome.presentation.game.GroundPuddles
import com.petbattle.features.biome.presentation.widgets.ShopDrawer
import com.petbattle.features.biome.presentation.widgets.ShopTab
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.domain.BiomeDecor
import com.petbattle.shared_features.biomes.domain.Forage
import com.petbattle.shared_features.biomes.domain.Grove
import com.petbattle.shared_features.biomes.domain.WaterFeature
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Los elementos de los biomas (arboleda, agua y forraje) en la escena: capturas en build/visual/decor-*.png de los
 * diez biomas, de cada opción y de otras formas de pantalla, la pestaña Decorar, y el baño en el agua natural.
 */
class BiomeDecorVisualTest {
    private val now = System.currentTimeMillis()
    private val out = File("build/visual").apply { mkdirs() }

    private fun ImageComposeScene.shot(name: String, t: Long) = File(out, "decor-$name.png").writeBytes(render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)

    private fun scene(name: String, biome: Biome, decor: BiomeDecor, width: Int = 1600, height: Int = 740) {
        val pets = listOf(PetSpecies.robin, PetSpecies.sparrow, PetSpecies.blackbird).map { PetEntity.newborn(it.name, it, now, id = it.name) }
        // Una en medio, otra detrás de las matas y otra dentro del agua.
        val pinned = mapOf("robin" to (0.35 to 0.1), "blackbird" to (0.45 to 0.9), "sparrow" to (0.8 to 0.28))
        ImageComposeScene(width, height, Density(2f)).use { scene ->
            scene.setContent { BiomeScene(biome, pets, activeId = "robin", onPetTapped = {}, modifier = Modifier.fillMaxSize(), decor = decor, pinned = pinned) }
            var t = 0L
            repeat(12) {
                scene.render(t)
                t += 50_000_000L
            }
            scene.shot(name, t)
        }
    }

    @Test
    fun rendersEveryBiomeWithItsDecor() {
        for (biome in Biome.entries) scene(biome.name, biome, BiomeDecor.defaultFor(biome))
    }

    @Test
    fun rendersEveryOptionAndOtherScreens() {
        scene("opt-pinar-estanque-gramineas", Biome.grassland, BiomeDecor(Grove.pine, WaterFeature.pond, Forage.grasses))
        scene("opt-atlantico-riachuelo-trebol", Biome.highlands, BiomeDecor(Grove.atlantic, WaterFeature.stream, Forage.clover))
        scene("opt-nada", Biome.coast, BiomeDecor())
        scene("tablet", Biome.woodland, BiomeDecor(Grove.pine, WaterFeature.stream, Forage.grasses), 1280, 900)
        scene("vertical", Biome.woodland, BiomeDecor(Grove.pine, WaterFeature.stream, Forage.grasses), 700, 1400)
    }

    @Test
    fun rendersTheDecorTab() {
        val state = GameStateEntity.newGame.copy(currentBiome = Biome.highlands, gold = 42, diamonds = 135)
        for ((name, size) in listOf("tab" to (1600 to 740), "tab-vertical" to (800 to 1500))) {
            ImageComposeScene(size.first, size.second, Density(2f)).use { scene ->
                scene.setContent {
                    Box(Modifier.fillMaxSize()) {
                        ShopDrawer(true, ShopTab.decor, state, {}, {}, {}, {}, {}, {}, {})
                    }
                }
                var t = 0L
                repeat(30) {
                    scene.render(t)
                    t += 50_000_000L
                }
                scene.shot(name, t)
            }
        }
    }

    /** Tocar el estanque manda a bañarse a la seleccionada, sin dejar ningún charco dibujado. */
    @OptIn(ExperimentalComposeUiApi::class)
    @Test
    fun tappingTheNaturalWaterSendsTheSelectedPetToBathe() {
        val dirty = PetEntity.newborn("Rojo", PetSpecies.robin, now, id = "rojo").let { it.copy(needs = it.needs.copy(hygiene = 20.0)) }
        val puddles = GroundPuddles()
        var bathed by mutableStateOf<String?>(null)
        ImageComposeScene(1600, 740, Density(2f)).use { scene ->
            scene.setContent {
                BiomeScene(
                    Biome.wetland, listOf(dirty), activeId = dirty.id, onPetTapped = {}, modifier = Modifier.fillMaxSize(),
                    decor = BiomeDecor(water = WaterFeature.pond), puddles = puddles.items,
                    wantsBath = { bathed == null && GameRules.wantsBath(it, isActive = true) },
                    onWaterTapped = { x, depth -> puddles.callToWater(x, depth) },
                    onBathed = { _, id -> bathed = id },
                )
            }
            var t = 0L
            fun step(times: Int) = repeat(times) {
                scene.render(t)
                t += 50_000_000L
            }
            step(5)
            val spot = Offset(1240f, 660f)
            scene.sendPointerEvent(PointerEventType.Press, spot)
            step(1)
            scene.sendPointerEvent(PointerEventType.Release, spot)
            step(5)
            assertEquals(1, puddles.items.size, "el toque llama al agua")
            assertTrue(puddles.items.single().natural, "sin charco: ya hay agua")
            var frames = 0
            while (bathed == null && frames++ < 300) {
                step(1)
                if (frames == 100) scene.shot("bath", t)
            }
            assertEquals("rojo", bathed)
        }
    }
}
