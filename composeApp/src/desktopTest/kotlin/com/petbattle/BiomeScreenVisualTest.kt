package com.petbattle

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.core.time.DayPhase
import com.petbattle.features.biome.presentation.BiomeScreen
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertNotNull

/**
 * Prueba de humo de la pantalla principal (BiomeScreen) con una mascota adulta: la renderiza fuera
 * de pantalla, en apaisado como un móvil, y la guarda en build/visual/biome-screen.png para revisar
 * a ojo el HUD (cuidados, combate, huevo, engranaje y libro).
 */
class BiomeScreenVisualTest {
    @Test
    fun rendersTheMainScreenHud() {
        val store = InMemoryKeyValueStore()
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, System.currentTimeMillis(), id = "urraca")
        runBlocking {
            LocalPetRepository(store).save(
                GameStateEntity.newGame.copy(
                    pets = listOf(magpie), activeId = magpie.id, currentBiome = magpie.biome,
                    unlockedBiomes = listOf(magpie.biome), freeEggUsed = true,
                ),
            )
        }
        val controller = PetController(
            LocalPetRepository(store), { System.currentTimeMillis() }, CoroutineScope(Dispatchers.Unconfined),
            autoTick = false, dayPhaseAt = { DayPhase.morning },
        )
        runBlocking { controller.load() }
        assertNotNull(controller.gameState.value?.active)
        val out = File("build/visual").apply { mkdirs() }
        // Móvil en apaisado (800 x 400 dp) a densidad 2.
        ImageComposeScene(1600, 800, Density(2f)).use { scene ->
            scene.setContent { BiomeScreen(controller, onDefend = {}, onOptions = {}) }
            var t = 0L
            repeat(40) {
                scene.render(t)
                t += 50_000_000L
                Thread.sleep(25)
            }
            File(out, "biome-screen.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }
}
