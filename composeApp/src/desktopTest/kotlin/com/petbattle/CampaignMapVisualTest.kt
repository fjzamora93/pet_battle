package com.petbattle

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.features.combat.presentation.widgets.CampaignMap
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/**
 * Prueba de humo del mapa de la campaña: lo renderiza fuera de pantalla con algunos puntos
 * superados y lo guarda en build/visual/campaign-map.png para revisarlo a ojo.
 */
class CampaignMapVisualTest {
    @Test
    fun rendersTheCampaignMap() {
        // Apaisado y vertical (móvil): el zigzag se adapta al ancho.
        render("campaign-map.png", 900, 420, progress = 4)
        render("campaign-map-portrait.png", 400, 820, progress = 40)
    }

    private fun render(name: String, width: Int, height: Int, progress: Int) {
        val out = File("build/visual").apply { mkdirs() }
        ImageComposeScene(width * 2, height * 2, Density(2f)).use { scene ->
            scene.setContent { CampaignMap(progress = progress, onPick = {}, onBack = {}) }
            var t = 0L
            repeat(30) {
                scene.render(t)
                t += 50_000_000L
                Thread.sleep(25)
            }
            File(out, name).writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }
}
