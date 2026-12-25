package com.petbattle.features.biome.presentation.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.petbattle.core.ui.WindPainter
import com.petbattle.core.ui.createWindPainter
import com.petbattle.shared_features.biomes.domain.BiomeDecor
import com.petbattle.shared_features.biomes.domain.Forage
import com.petbattle.shared_features.biomes.domain.Grove
import com.petbattle.shared_features.biomes.domain.WaterFeature
import com.petbattle.shared_features.biomes.presentation.FORAGE_CELLS
import com.petbattle.shared_features.biomes.presentation.GROVE_CELLS
import com.petbattle.shared_features.biomes.presentation.image
import com.petbattle.shared_features.biomes.presentation.map
import org.jetbrains.compose.resources.imageResource
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Los elementos que se ponen y quitan en un bioma (BiomeDecor), dibujados sobre el terreno común. No son
// capas enteras sino piezas colocadas según la pantalla: la arboleda sale del borde izquierdo y el agua
// llega siempre al derecho, así que el riachuelo entra y sale por él sea cual sea la forma de la pantalla.

/** El suelo de este fotograma, en píxeles del lienzo: [backY], el borde del fondo; [frontY], lo más cercano; [birdSide], el lado de un adulto. */
internal class DecorGround(val size: Size, val backY: Float, val frontY: Float, val birdSide: Float, val scaleAt: (Double) -> Float) {
    fun yAt(depth: Double) = frontY + (backY - frontY) * depth.toFloat()
}

/** Imágenes de los elementos de un bioma; null, ese elemento no está. */
internal class DecorImages(val grove: Pair<Grove, ImageBitmap>?, val water: WaterImages?, val forage: ImageBitmap?)

/** El agua: su imagen, dónde es agua de verdad ([wet]) y cómo se riza ([painter]; null, sin shaders: quieta). */
internal class WaterImages(val kind: WaterFeature, val image: ImageBitmap, map: ImageBitmap, val painter: WindPainter?) {
    private val pixels = map.toPixelMap()

    /** Si el punto ([u], [v]) de la imagen (0..1) es agua. */
    fun wet(u: Float, v: Float): Boolean =
        u in 0f..1f && v in 0f..1f && pixels[(u * (pixels.width - 1)).roundToInt(), (v * (pixels.height - 1)).roundToInt()].blue > 0.4f

    /** Dónde se dibuja: pegada al borde derecho (el estanque, con un margen) y dentro de la franja del suelo. */
    fun rect(ground: DecorGround): Rect {
        val strip = ground.size.height - ground.backY
        val aspect = image.width.toFloat() / image.height
        val height = min(strip * WATER_STRIP, ground.size.width * WATER_MAX_WIDTH / aspect)
        val width = height * aspect
        val right = ground.size.width * (if (kind == WaterFeature.stream) 1f else 0.95f)
        val top = ground.backY + (strip - height) * 0.45f
        return Rect(right - width, top, right, top + height)
    }

    /** Si el punto del lienzo ([x], [y]) cae en el agua. */
    fun contains(ground: DecorGround, x: Float, y: Float): Boolean {
        val r = rect(ground)
        return wet((x - r.left) / r.width, (y - r.top) / r.height)
    }
}

/** Alto del agua respecto a la franja del suelo, y ancho máximo respecto al lienzo. */
private const val WATER_STRIP = 0.93f
private const val WATER_MAX_WIDTH = 0.5f

/** Carga las imágenes de [decor]. */
@Composable
internal fun rememberDecorImages(decor: BiomeDecor): DecorImages {
    val grove = decor.grove?.let { it to imageResource(it.image) }
    val water = decor.water?.let { kind ->
        val image = imageResource(kind.image)
        val map = imageResource(kind.map)
        remember(image, map) { WaterImages(kind, image, map, createWindPainter(image, map, water = true)) }
    }
    val forage = decor.forage?.let { imageResource(it.image) }
    return DecorImages(grove, water, forage)
}

/**
 * Un árbol: su celda en la imagen, dónde nace ([x], desde la izquierda, y [down], por debajo del borde
 * del suelo), el alto de la celda y su claridad (los de detrás, más oscuros). En píxeles de la escena de
 * 1284 x 832 con la que se colocaron (tools/biome_layers/piezas).
 */
private class Tree(val cell: Int, val x: Float, val down: Float, val height: Float, light: Float = 1f) {
    val filter = if (light == 1f) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(light, light, light, 1f) })
}

/** Ancho y alto que ocupa una arboleda, en esos mismos píxeles. */
private const val GROVE_WIDTH = 570f
private const val GROVE_HEIGHT = 500f

/** Los árboles de cada arboleda, de atrás adelante. */
private val Groves: Map<Grove, List<Tree>> = mapOf(
    Grove.pine to listOf(
        Tree(2, 40f, 4f, 504f, .62f), Tree(1, 190f, 2f, 546f, .66f), Tree(2, 330f, 2f, 441f, .68f), Tree(4, 455f, 4f, 395f, .72f),
        Tree(3, 262f, 10f, 462f, .85f), Tree(0, 105f, 14f, 510f), Tree(4, 300f, 16f, 486f), Tree(1, 505f, 14f, 446f),
        Tree(3, 415f, 20f, 449f), Tree(3, 15f, 20f, 517f),
    ),
    // El quinto árbol de la imagen es un castaño de Indias (de jardín): no se usa.
    Grove.atlantic to listOf(
        Tree(2, 60f, 2f, 400f, .62f), Tree(1, 205f, 2f, 386f, .7f), Tree(2, 330f, 2f, 370f, .66f), Tree(3, 270f, 10f, 400f, .8f),
        Tree(3, 470f, 6f, 447f, .75f), Tree(2, 45f, 14f, 500f), Tree(0, 235f, 18f, 456f), Tree(1, 415f, 14f, 430f),
        Tree(3, 530f, 18f, 400f), Tree(3, 95f, 22f, 376f),
    ),
)

/** Una mata: su celda, dónde nace ([x], fracción del ancho; [depth], como las mascotas) y el alto de la celda, en lados de adulto. */
internal class Tuft(val cell: Int, val x: Float, val depth: Double, val height: Float)

/** Las matas, de atrás adelante: los mismos sitios para los dos forrajes. El centro y el agua quedan despejados. */
internal val Tufts = listOf(
    Tuft(4, .54f, .97, .95f), Tuft(1, .47f, .93, .95f), Tuft(2, .80f, .98, .85f), Tuft(5, .86f, .97, .9f), Tuft(0, .925f, .98, .85f),
    Tuft(3, .975f, .97, .8f), Tuft(1, .455f, .78, .95f), Tuft(4, .03f, .66, 1f), Tuft(2, .1f, .5, .95f),
    Tuft(1, .05f, .2, 1.05f), Tuft(4, .4f, -.1, 1.1f), Tuft(3, .02f, -.15, 1.1f), Tuft(4, .14f, -.13, 1.2f), Tuft(5, .985f, -.16, 1f),
)

/** Vaivén: cuánto se inclina la copa por cada píxel de alto. */
private const val TREE_SWAY = 0.009f
private const val TUFT_SWAY = 0.05f

private val ContactShadow = Color(0x33121F0A)

/**
 * La celda [cell] de una tira de [cells] iguales, con la base en ([x], [y]) y [height] de alto, inclinada
 * [sway] (como la mueve el viento, desde la base) y con su sombra en el suelo.
 */
private fun DrawScope.drawPiece(image: ImageBitmap, cells: Int, cell: Int, x: Float, y: Float, height: Float, sway: Float, shadow: Float, filter: ColorFilter? = null) {
    val cellWidth = image.width / cells
    val width = height * cellWidth / image.height
    for (k in 1..2) {
        val half = width * shadow / k
        drawOval(ContactShadow, Offset(x - half, y - half * 0.16f), Size(half * 2, half * 0.3f))
    }
    val lean = Matrix().apply {
        values[Matrix.SkewX] = sway
        values[Matrix.TranslateX] = -sway * y
    }
    withTransform({ transform(lean) }) {
        drawImage(
            image,
            srcOffset = IntOffset(cell * cellWidth, 0),
            srcSize = IntSize(cellWidth, image.height),
            dstOffset = IntOffset((x - width / 2).roundToInt(), (y - height).roundToInt()),
            dstSize = IntSize(width.roundToInt().coerceAtLeast(1), height.roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.Medium,
            colorFilter = filter,
        )
    }
}

/** Lo que va detrás de todas las mascotas: la arboleda y el agua. */
internal fun DrawScope.drawDecorBehind(images: DecorImages, ground: DecorGround, time: Double) {
    images.grove?.let { (kind, image) ->
        // Que quepa: menos de media pantalla de ancho y sin salirse por arriba.
        val k = min(ground.size.width * 0.44f / GROVE_WIDTH, ground.backY * 0.94f / GROVE_HEIGHT)
        for ((i, tree) in Groves.getValue(kind).withIndex()) {
            val sway = TREE_SWAY * sin(time * 0.9 + i * 1.7).toFloat() + TREE_SWAY * 0.5f
            drawPiece(image, GROVE_CELLS, tree.cell, tree.x * k, ground.backY + tree.down * k, tree.height * k, sway, 0.2f, tree.filter)
        }
    }
    images.water?.let { water ->
        val r = water.rect(ground)
        val painter = water.painter
        if (painter != null) {
            translate(r.left, r.top) { drawRect(painter.brush(0f, 0f, water.image.width / r.width, time.toFloat()), size = r.size) }
        } else {
            drawImage(
                water.image,
                dstOffset = IntOffset(r.left.roundToInt(), r.top.roundToInt()),
                dstSize = IntSize(r.width.roundToInt(), r.height.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/** Una mata del forraje, meciéndose; se intercala por profundidad con las mascotas. */
internal fun DrawScope.drawTuft(image: ImageBitmap, tuft: Tuft, ground: DecorGround, time: Double) {
    val height = tuft.height * ground.birdSide * ground.scaleAt(tuft.depth)
    val sway = TUFT_SWAY * (sin(time * 1.8 + tuft.x * 9) + 0.4 * sin(time * 3.1 + tuft.x * 23)).toFloat()
    drawPiece(image, FORAGE_CELLS, tuft.cell, tuft.x * ground.size.width, ground.yAt(tuft.depth), height, sway, 0.3f)
}

/** El agua que cubre las patas de una mascota de lado [side] posada dentro ([x], [y]), con sus ondas. */
internal fun DrawScope.drawWading(x: Float, y: Float, side: Float, time: Double) {
    val half = side * 0.3f
    drawOval(Color(0x8056A9BE), Offset(x - half, y - side * 0.06f), Size(half * 2, side * 0.12f))
    for (k in 0..1) {
        val t = ((time / 2.4 + k * 0.5) % 1.0).toFloat()
        val w = half * (0.9f + t * 0.7f)
        drawOval(Color.White.copy(alpha = 0.45f * (1 - t)), Offset(x - w, y - w * 0.2f), Size(w * 2, w * 0.4f), style = Stroke(side * 0.01f))
    }
}
