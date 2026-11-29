package com.petbattle

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.core.time.DayPhase
import com.petbattle.features.exploration.presentation.ExplorationScreen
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
 * Prueba de humo del modo exploración: una urraca volando sobre la primera habitación del
 * bosque, en pantalla de móvil apaisada y en una más cuadrada (con bandas). Se guarda en
 * build/visual/exploration-*.png para revisarla a ojo.
 */
class ExplorationVisualTest {
    @Test
    fun rendersThePetFlyingOverTheRoom() {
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
        for ((name, w, h) in listOf(Triple("phone", 800, 400), Triple("square", 500, 450))) {
            ImageComposeScene(w * 2, h * 2, Density(2f)).use { scene ->
                scene.setContent { ExplorationScreen(controller, onExit = {}) }
                var t = 0L
                repeat(40) {
                    scene.render(t)
                    t += 50_000_000L
                    Thread.sleep(25)
                }
                File(out, "exploration-$name.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            }
        }
    }
}
