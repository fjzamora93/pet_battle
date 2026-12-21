package com.petbattle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.use
import androidx.compose.ui.geometry.Size
import com.petbattle.core.ui.createWindPainter
import com.petbattle.core.ui.drawSpriteFrame
import com.petbattle.features.biome.presentation.game.BackdropLayers
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.features.biome.presentation.game.drawLayeredBackdrop
import com.petbattle.features.biome.presentation.game.solidRowFraction
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Prueba visual del fondo por capas de la pradera (cielo y viento comunes, fondo y suelo plano):
 * renderiza dos instantes en build/visual/grassland-*.png y comprueba que el viento ondea la hierba
 * del suelo, mece los árboles del fondo y riza el lago, y que las montañas no se mueven.
 */
class GrasslandWindVisualTest {
    private val res = File("src/commonMain/composeResources/drawable")
    private fun img(name: String): ImageBitmap =
        Image.makeFromEncoded(File(res, "$name.png").readBytes()).toComposeImageBitmap()

    private fun layers(): BackdropLayers {
        val terrain = img("biome_grassland_terrain")
        val wind = assertNotNull(createWindPainter(terrain, img("biome_wind")), "el shader de viento compila en escritorio")
        val background = img("biome_grassland_background")
        val backWind = assertNotNull(createWindPainter(background, img("biome_grassland_background_wind"), water = true))
        return BackdropLayers(
            img("biome_sky"), background, terrain, solidRowFraction(terrain), wind, FilterQuality.Medium,
            backgroundWind = backWind,
        )
    }

    @Test
    fun windMovesTheGrassTheTreesAndTheLakeButNotTheMountains() {
        val layers = layers()
        val terrain = layers.terrain
        val solid = layers.terrainSolid
        val (w, h) = 1280 to 720
        val frames = listOf(0.0, 1.4).map { t ->
            ImageComposeScene(w, h).use { scene ->
                scene.setContent {
                    Canvas(Modifier.fillMaxSize()) {
                        drawLayeredBackdrop(layers, t)
                        // Franja donde se posan los pájaros (como BiomeSceneState.layout): del
                        // suelo más cercano al borde del terreno.
                        val k = maxOf(size.width / terrain.width, size.height / terrain.height)
                        val cropTop = (terrain.height - size.height / k) / 2
                        val back = (solid * terrain.height - cropTop) * k + size.height * 0.012f
                        val front = size.height * 0.965f
                        drawLine(Color.Red, Offset(0f, back), Offset(size.width, back), 2f)
                        drawLine(Color.Yellow, Offset(0f, front), Offset(size.width, front), 2f)
                    }
                }
                scene.render()
            }
        }
        val out = File("build/visual").apply { mkdirs() }
        frames.forEachIndexed { i, image ->
            File(out, "grassland-$i.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
        val (a, b) = frames.map { org.jetbrains.skia.Bitmap.makeFromImage(it) }
        fun diff(x0: Int, y0: Int, x1: Int, y1: Int): Double {
            var sum = 0.0
            var n = 0
            for (y in y0 until y1 step 3) for (x in x0 until x1 step 3) {
                val p = a.getColor(x, y)
                val q = b.getColor(x, y)
                sum += abs((p shr 16 and 0xFF) - (q shr 16 and 0xFF)) + abs((p shr 8 and 0xFF) - (q shr 8 and 0xFF))
                n++
            }
            return sum / n
        }
        val grass = diff(0, (h * 0.9).toInt(), w, (h * 0.98).toInt())
        // Copas de los árboles de la izquierda (sin cielo detrás, que también avanza).
        val trees = diff((w * 0.25).toInt(), (h * 0.3).toInt(), (w * 0.45).toInt(), (h * 0.45).toInt())
        val lake = diff((w * 0.62).toInt(), (h * 0.6).toInt(), (w * 0.82).toInt(), (h * 0.67).toInt())
        val mountains = diff((w * 0.72).toInt(), (h * 0.4).toInt(), (w * 0.95).toInt(), (h * 0.52).toInt())
        assertTrue(grass > 3, "la hierba ondea ($grass)")
        assertTrue(trees > 3, "los árboles se mecen ($trees)")
        assertTrue(lake > 1, "el lago se riza ($lake)")
        assertTrue(mountains < 0.5, "las montañas no se mueven ($mountains)")
    }

    /**
     * Pájaros posados a lo ancho del suelo plano (en el borde del fondo, a media distancia y
     * delante), con la hierba de delante repintada encima como hace BiomeScene. Se guarda en
     * build/visual/grassland-birds.png; con y sin hierba encima deben verse distintos.
     */
    @Test
    fun birdsStandOnTheFlatGroundAndGrassCoversThem() {
        val layers = layers()
        val terrain = layers.terrain
        val wind = assertNotNull(layers.wind)
        val bird = img("pet_reference")
        val (w, h) = 1280 to 720
        fun render(withGrass: Boolean) = ImageComposeScene(w, h).use { scene ->
            scene.setContent {
                Canvas(Modifier.fillMaxSize()) {
                    drawLayeredBackdrop(layers, 2.0)
                    // Mismas cuentas que BiomeSceneState.layout para el suelo.
                    val k = maxOf(size.width / terrain.width, size.height / terrain.height)
                    val cropTop = (terrain.height - size.height / k) / 2
                    val cropLeft = (terrain.width - size.width / k) / 2
                    val frontY = size.height * 0.965f
                    val refBack = (layers.terrainSolid * terrain.height - cropTop) * k + size.height * 0.012f
                    val slot = minOf(size.width * 0.3f, size.height * 0.24f)
                    val srcPerDst = 1f / k
                    for (depth in listOf(1.0f, 0.5f, 0.0f)) for (fx in listOf(0.12f, 0.5f, 0.88f)) {
                        val cx = size.width * fx
                        val ground = frontY + (refBack - frontY) * depth
                        val side = slot * (1f - (frontY - refBack) * depth / size.height * 1.6f).coerceAtLeast(0.6f)
                        val topLeft = Offset(cx - side / 2, ground - side)
                        drawSpriteFrame(bird, BirdSheet.FRAME_SIZE, 0, 0, topLeft, side, filterQuality = BirdSheet.FILTER)
                        if (withGrass) {
                            drawRect(
                                wind.brush(cropLeft, cropTop, srcPerDst, 2f, grassFrontOf = cropTop + ground * srcPerDst),
                                topLeft = topLeft, size = Size(side, side + 2f),
                            )
                        }
                    }
                }
            }
            scene.render()
        }
        val bare = render(withGrass = false)
        val covered = render(withGrass = true)
        File("build/visual").apply { mkdirs() }.let { out ->
            File(out, "grassland-birds.png").writeBytes(covered.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
        val (a, b) = listOf(bare, covered).map { org.jetbrains.skia.Bitmap.makeFromImage(it) }
        var changed = 0
        for (y in (h * 0.8).toInt() until (h * 0.96).toInt()) for (x in 0 until w step 2) {
            if (a.getColor(x, y) != b.getColor(x, y)) changed++
        }
        assertTrue(changed > 500, "la hierba de delante tapa a los pájaros ($changed px)")
    }
}
