package com.petbattle

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.features.biome.presentation.BiomeScreen
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetWish
import com.petbattle.shared_features.pet_status.domain.entities.WishKind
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
 * a ojo el HUD (cuidados, combate, huevo, engranaje y libro) y el corazón del escudo de nivel.
 */
class BiomeScreenVisualTest {
    @Test
    fun rendersTheMainScreenHud() {
        val store = InMemoryKeyValueStore()
        // Con el vínculo al máximo, para ver el corazón detrás del escudo de nivel.
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, System.currentTimeMillis(), id = "urraca").copy(bond = 80.0)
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
            autoTick = false, hourAt = { 9 },
        )
        runBlocking { controller.load() }
        assertNotNull(controller.gameState.value?.active)
        val out = File("build/visual").apply { mkdirs() }
        // Móvil en apaisado (800 x 400 dp) a densidad 2.
        ImageComposeScene(1600, 800, Density(2f)).use { scene ->
            scene.setContent { BiomeScreen(controller, onFight = {}, onOptions = {}) }
            var t = 0L
            repeat(40) {
                scene.render(t)
                t += 50_000_000L
                Thread.sleep(25)
            }
            File(out, "biome-screen.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }

    /**
     * Los bocadillos de las peticiones (hambre con su antojo, baño urgente y un deseo) y el corazón de
     * "bien cuidada", en la partida normal: build/visual/biome-care.png.
     */
    @Test
    fun rendersCareBubblesAndTheWellCaredHeart() {
        val store = InMemoryKeyValueStore()
        val now = System.currentTimeMillis()
        fun pet(name: String, species: PetSpecies) = PetEntity.newborn(name, species, now, id = name)
        val hungry = pet("Urraca", PetSpecies.magpie).let { it.copy(needs = it.needs.copy(satiety = 35.0), craving = Food.fruit) }
        val dirty = pet("Cuervo", PetSpecies.crow).let { it.copy(needs = it.needs.copy(hygiene = 10.0)) }
        val wishing = pet("Gorrion", PetSpecies.sparrow).let {
            it.copy(needs = it.needs.copy(satiety = 90.0, happiness = 90.0, hygiene = 90.0), wish = PetWish(WishKind.fight, now + 3_600_000))
        }
        val pets = listOf(hungry, dirty, wishing)
        runBlocking {
            LocalPetRepository(store).save(
                GameStateEntity.newGame.copy(
                    pets = pets, activeId = hungry.id, currentBiome = hungry.biome,
                    unlockedBiomes = listOf(hungry.biome), freeEggUsed = true, gameMode = GameMode.normal,
                ),
            )
        }
        val controller = PetController(
            LocalPetRepository(store), { System.currentTimeMillis() }, CoroutineScope(Dispatchers.Unconfined),
            autoTick = false, hourAt = { 9 },
        )
        runBlocking { controller.load() }
        val out = File("build/visual").apply { mkdirs() }
        ImageComposeScene(1600, 800, Density(2f)).use { scene ->
            scene.setContent { BiomeScreen(controller, onFight = {}, onOptions = {}) }
            var t = 0L
            repeat(40) {
                scene.render(t)
                t += 50_000_000L
                Thread.sleep(25)
            }
            File(out, "biome-care.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }
}
