package com.petbattle

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.core.time.DayPhase
import com.petbattle.features.biome.presentation.game.BiomeScene
import com.petbattle.features.biome.presentation.game.GroundPuddle
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Prototipo del charco: lo renderiza en los biomas con capas (el bosque en pixel art y la pradera
 * ilustrada), a mediodía y de noche, con un pájaro dentro del charco de delante y otro justo
 * detrás del del fondo (para ver los reflejos). Guarda build/visual/puddle-<bioma>-<hora>.png
 * para revisarlo a ojo.
 */
class PuddleVisualTest {
    @Test
    fun rendersPuddlesInTheBiomes() {
        val now = System.currentTimeMillis()
        val out = File("build/visual").apply { mkdirs() }
        val cases = listOf(
            Triple(Biome.woodland, PetSpecies.magpie, PetSpecies.robin),
            Triple(Biome.grassland, PetSpecies.sparrow, PetSpecies.blackbird),
        )
        for ((biome, front, back) in cases) for (phase in listOf(DayPhase.midday, DayPhase.night)) {
            val pets = listOf(
                PetEntity.newborn("Delante", front, now, id = "delante"),
                PetEntity.newborn("Fondo", back, now, id = "fondo"),
            )
            val puddles = listOf(GroundPuddle(1, 0.3, 0.15), GroundPuddle(2, 0.7, 0.6))
            val pinned = mapOf("delante" to (0.3 to 0.15), "fondo" to (0.72 to 0.66))
            ImageComposeScene(1600, 800, Density(2f)).use { scene ->
                scene.setContent {
                    BiomeScene(
                        biome, pets, activeId = null, onPetTapped = {}, modifier = Modifier.fillMaxSize(), dayPhase = phase,
                        showNames = false, puddles = puddles, pinned = pinned,
                    )
                }
                var t = 0L
                // Unos segundos de escena: que el aspecto del día llegue a su sitio y haya ondas.
                repeat(60) {
                    scene.render(t)
                    t += 50_000_000L
                }
                File(out, "puddle-${biome.name}-${phase.name}.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
            }
        }
    }

    /**
     * El baño: una urraca sucia vuela al charco, chapotea salpicando, se sacude y avisa al terminar.
     * Guarda unos fotogramas en build/visual/bath-<n>.png y comprueba que el baño acaba.
     */
    @Test
    fun aDirtyPetFliesToThePuddleAndBathes() {
        val now = System.currentTimeMillis()
        val out = File("build/visual").apply { mkdirs() }
        val dirty = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "urraca").let {
            it.copy(needs = it.needs.copy(hygiene = 20.0))
        }
        val puddles = listOf(GroundPuddle(1, 0.5, 0.3))
        val bathed = mutableListOf<String>()
        val used = mutableListOf<Long>()
        ImageComposeScene(1600, 800, Density(2f)).use { scene ->
            scene.setContent {
                BiomeScene(
                    Biome.woodland, listOf(dirty), activeId = dirty.id, onPetTapped = {}, modifier = Modifier.fillMaxSize(),
                    dayPhase = DayPhase.midday, showNames = false, puddles = puddles,
                    wantsBath = { bathed.isEmpty() }, onPuddleUsed = { used += it }, onBathed = { _, id -> bathed += id },
                )
            }
            var t = 0L
            var shot = 0
            var bathFrames = 0
            // Hasta 12 s de escena: vuela al charco y se baña (2,6 s).
            repeat(240) { i ->
                val image = scene.render(t)
                if (used.isNotEmpty() && bathed.isEmpty()) {
                    // Unas capturas repartidas por el baño (chapoteo y sacudida).
                    if (bathFrames % 10 == 0) {
                        File(out, "bath-${shot++}.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                    }
                    bathFrames++
                }
                t += 50_000_000L
            }
        }
        assertEquals(listOf("urraca"), bathed)
        // Avisa al empezar y al acabar (para que el charco no se seque mientras).
        assertEquals(listOf(1L, 1L), used)
    }
}
