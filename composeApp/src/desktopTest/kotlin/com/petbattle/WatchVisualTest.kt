package com.petbattle

import com.petbattle.shared_features.pet_skills.domain.SkillRange
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.core.time.DayPhase
import com.petbattle.design_system.components.SkillsDialog
import com.petbattle.features.combat.presentation.duelSkillInfo
import com.petbattle.features.watch.presentation.WatchScreen
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_species.domain.PetSpecies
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
 * Prueba de humo de la pantalla del reloj (WatchScreen): la renderiza fuera de pantalla con un
 * polluelo, en reloj redondo y rectangular, y la guarda en build/visual/watch-*.png para revisarla
 * a ojo (en el redondo, con la esfera marcada).
 */
class WatchVisualTest {
    @Test
    fun rendersOnRoundAndRectangularWatches() {
        val controller = PetController(
            LocalPetRepository(InMemoryKeyValueStore()),
            { System.currentTimeMillis() },
            CoroutineScope(Dispatchers.Unconfined),
            autoTick = false,
            dayPhaseAt = { DayPhase.morning },
        )
        runBlocking { controller.load() }
        controller.hatch("Kiwi")
        assertNotNull(controller.gameState.value?.active)

        val out = File("build/visual").apply { mkdirs() }
        // (nombre, ancho x alto en dp, pantalla redonda)
        data class Case(val name: String, val w: Int, val h: Int, val round: Boolean)
        for ((name, w, h, round) in listOf(
            Case("round", 220, 220, true),
            // Reloj rectangular y vertical, como el SaveWatch 2 (410 x 502 px a densidad 1,25).
            Case("rect", 328, 402, false),
        )) {
            // Densidad 2: la escena se pinta a doble resolución, como en un dispositivo real.
            ImageComposeScene(w * 2, h * 2, Density(2f)).use { scene ->
                scene.setContent {
                    WatchScreen(controller, onOptions = {}, roundScreen = round)
                    // En el reloj redondo, lo que queda fuera de la esfera se oscurece.
                    if (round) {
                        Canvas(Modifier.fillMaxSize()) {
                            val round = Path().apply { addOval(Rect(Offset.Zero, size)) }
                            clipPath(round, ClipOp.Difference) { drawRect(Color(0xCC000000)) }
                        }
                    }
                }
                // Varios frames: los recursos se cargan de forma asíncrona y la escena se anima.
                var t = 0L
                repeat(40) {
                    scene.render(t)
                    t += 50_000_000L
                    Thread.sleep(25)
                }
                val image = scene.render(t)
                File(out, "watch-$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
            }
        }
    }

    /** Con una mascota adulta se ve el sprite de su especie (aquí, la urraca con arte nuevo). */
    @Test
    fun showsTheSpriteOfThePetsOwnSpecies() {
        val store = InMemoryKeyValueStore()
        val now = System.currentTimeMillis()
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "urraca")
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
        ImageComposeScene(656, 804, Density(2f)).use { scene ->
            scene.setContent { WatchScreen(controller, onOptions = {}, roundScreen = false) }
            var t = 0L
            repeat(40) {
                scene.render(t)
                t += 50_000_000L
                Thread.sleep(25)
            }
            File(out, "watch-magpie.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }

    /** La cuadrícula de habilidades con un halo y una activa de su elemento equipadas y otra tocada (detalle). */
    @Test
    fun rendersTheSkillsGrid() {
        val pet = PetEntity.newborn("Urraca", PetSpecies.magpie, 0, id = "urraca").let {
            it.copy(progression = it.progression.copy(passiveSkillId = PetSkillsCatalog.petrify.id, autoSkillId = PetSkillsCatalog.stone.id))
        }
        // Un disparo de largo alcance: su ficha lleva daño, enfriamiento, velocidad y rango.
        val touched = PetSkillsCatalog.combatSkills.first { it.element == pet.progression.element && it.range == SkillRange.long }
        val out = File("build/visual").apply { mkdirs() }
        ImageComposeScene(1600, 800, Density(2f)).use { scene ->
            scene.setContent {
                SkillsDialog(
                    pet, onEquip = { _, _ -> }, onDismiss = {}, initialSelected = touched,
                    info = { duelSkillInfo(it, PetCombatStats(4.8, 6.0, 1.2, 1.4, 90.0)) },
                )
            }
            var t = 0L
            repeat(20) {
                scene.render(t)
                t += 50_000_000L
                Thread.sleep(20)
            }
            File(out, "skills-dialog.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }
}
