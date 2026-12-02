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
        val out = File("build/visual").apply { mkdirs() }
        ImageComposeScene(900 * 2, 420 * 2, Density(2f)).use { scene ->
            scene.setContent { CampaignMap(progress = 4, onPick = {}, onBack = {}) }
            var t = 0L
            repeat(30) {
                scene.render(t)
                t += 50_000_000L
                Thread.sleep(25)
            }
            File(out, "campaign-map.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }
}
