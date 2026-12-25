package com.petbattle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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
 * Prueba visual del fondo por capas (cielo y terreno comunes, fondo de cada bioma): renderiza dos instantes en
 * build/visual/<bioma>-*.png y comprueba que ondea la hierba del suelo, que se riza el agua de los fondos que la
 * tienen (y ondean los juncos del humedal), y que las montañas y lo demás no se mueven.
 */
class GrasslandWindVisualTest {
    private companion object {
        const val W = 1280
        const val H = 720
    }

    private val res = File("src/commonMain/composeResources/drawable")
    private fun img(name: String): ImageBitmap =
        Image.makeFromEncoded(File(res, "$name.png").readBytes()).toComposeImageBitmap()

    private fun layers(biome: String = "grassland"): BackdropLayers {
        val terrain = img("biome_terrain")
        val wind = assertNotNull(createWindPainter(terrain, img("biome_wind")), "el shader de viento compila en escritorio")
        val background = img("biome_${biome}_background")
        // Los fondos en los que no se mueve nada no tienen mapa.
        val backWind = File(res, "biome_${biome}_background_wind.png").takeIf { it.exists() }
            ?.let { assertNotNull(createWindPainter(background, img("biome_${biome}_background_wind"), water = true)) }
        return BackdropLayers(
            img("biome_sky"), background, terrain, solidRowFraction(terrain), wind, backWind,
        )
    }

    /**
     * Renderiza [biome] en dos instantes (con la franja del suelo marcada), los guarda en
     * build/visual/<biome>-N.png y devuelve cuánto cambia, de media, un rectángulo entre ambos
     * (en fracciones del lienzo).
     */
    private fun motion(biome: String): (Double, Double, Double, Double) -> Double {
        val layers = layers(biome)
        val terrain = layers.terrain
        val solid = layers.terrainSolid
        val (w, h) = W to H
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
            File(out, "$biome-$i.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
        val (a, b) = frames.map { org.jetbrains.skia.Bitmap.makeFromImage(it) }
        return { fx0, fy0, fx1, fy1 ->
            var sum = 0.0
            var n = 0
            for (y in (h * fy0).toInt() until (h * fy1).toInt() step 3) for (x in (w * fx0).toInt() until (w * fx1).toInt() step 3) {
                val p = a.getColor(x, y)
                val q = b.getColor(x, y)
                sum += abs((p shr 16 and 0xFF) - (q shr 16 and 0xFF)) + abs((p shr 8 and 0xFF) - (q shr 8 and 0xFF))
                n++
            }
            sum / n
        }
    }

    @Test
    fun theGroundGrassWavesInEveryBiomeAndTheLandscapeStaysStill() {
        // Una zona del fondo sin agua ni cielo de cada uno (montañas, bosque lejano, casas...).
        val still = mapOf(
            "grassland" to listOf(0.1, 0.47, 0.4, 0.52), "highlands" to listOf(0.23, 0.36, 0.47, 0.48), "woodland" to listOf(0.1, 0.52, 0.9, 0.6),
            "mediterranean_forest" to listOf(0.6, 0.48, 0.9, 0.56), "dehesa" to listOf(0.1, 0.48, 0.9, 0.56), "steppe" to listOf(0.1, 0.48, 0.9, 0.54),
            "urban" to listOf(0.1, 0.54, 0.9, 0.58), "riverside" to listOf(0.1, 0.46, 0.9, 0.5),
        )
        for ((biome, zone) in still) {
            val diff = motion(biome)
            val grass = diff(0.0, 0.9, 1.0, 0.98)
            val land = diff(zone[0], zone[1], zone[2], zone[3])
            assertTrue(grass > 3, "$biome: la hierba ondea ($grass)")
            assertTrue(land < 0.5, "$biome: el paisaje no se mueve ($land)")
        }
    }

    @Test
    fun theWaterOfTheBackgroundsRipplesAndTheReedsSway() {
        val lake = motion("grassland")(0.6, 0.545, 0.75, 0.57)
        val river = motion("riverside")(0.1, 0.555, 0.9, 0.585)
        val sea = motion("coast")(0.05, 0.47, 0.35, 0.56)
        val marsh = motion("wetland")
        val channel = marsh(0.5, 0.52, 0.65, 0.56)
        val reeds = marsh(0.02, 0.53, 0.2, 0.58)
        assertTrue(lake > 0.8, "el lago se riza ($lake)")
        assertTrue(river > 0.8, "el río se riza ($river)")
        assertTrue(sea > 0.8, "el mar se riza ($sea)")
        assertTrue(channel > 0.8, "los canales se rizan ($channel)")
        assertTrue(reeds > 0.8, "los juncos ondean ($reeds)")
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
        val bird = img("pet_polluelo")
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
