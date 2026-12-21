package com.petbattle.features.biome.presentation.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Un charco en el suelo del bioma (no se guarda en la partida), para bañarse: [x] (0..1 en la zona
 * de paseo) y [depth] (0 = delante, 1 = al fondo), como la comida del suelo. [id] decide también su
 * forma (un óvalo irregular) y sus ondas. Aparece en [createdAt] y se seca en [dryAt] (ms).
 */
data class GroundPuddle(
    val id: Long,
    val x: Double,
    val depth: Double,
    val createdAt: Long = 0L,
    val dryAt: Long = Long.MAX_VALUE,
) {
    /** Tamaño (0..1) en el instante [now]: crece al aparecer y encoge al secarse. */
    fun sizeAt(now: Long): Float {
        val grow = ((now - createdAt) / PUDDLE_GROW_MS.toFloat()).coerceIn(0f, 1f)
        val dry = ((dryAt - now) / PUDDLE_SHRINK_MS.toFloat()).coerceIn(0f, 1f)
        // Al aparecer, con un pequeño rebote; al secarse, encoge cada vez más deprisa.
        val pop = 1f - (1f - grow) * (1f - grow)
        return pop * sqrt(dry.toDouble()).toFloat()
    }
}

/** Lo que tarda un charco en aparecer del todo y en secarse (encogiendo) al final. */
private const val PUDDLE_GROW_MS = 300L
private const val PUDDLE_SHRINK_MS = 2_000L

/** Ancho del charco respecto al lado del sprite de un adulto: cabe un pájaro con holgura. */
internal const val PUDDLE_WIDTH = 1.6f

/** Alto respecto al ancho: muy aplastado, porque el suelo se ve casi de canto. */
private const val PUDDLE_FLATNESS = 0.2f

/** Hasta dónde llega la tierra mojada alrededor del agua (en radios del charco). */
private const val WET_RIM = 1.16

/** Segundos que dura una onda, y cuántas hay a la vez. */
private const val RIPPLE_SECONDS = 2.8
private const val RIPPLES = 3

/** Segundos que tarda el reflejo del cielo en recorrer su ancho (más despacio que el cielo). */
private const val REFLECTION_LOOP_S = 300.0

// Colores: tierra mojada, la sombra de la orilla y el fondo del agua.
private val Mud = Color(0xFF3B2A1C)
private val MudDark = Color(0xFF24180F)
private val Deep = Color(0xFF1B4C6B)

/** Azul del agua: se mezcla con el reflejo para que las nubes no lo dejen blanco. */
private val WaterBlue = Color(0xFF4F9FD4)
private val Glint = Color(0xFFF4FBFF)

// Cielo de reserva para los fondos sin capa de cielo: horizonte claro y cénit más azul.
private val FallbackHorizon = Color(0xFFBFE3F2)
private val FallbackZenith = Color(0xFF6FB3DD)

/**
 * Forma de un charco en pantalla: un óvalo de semiejes [halfWidth] x [halfHeight] centrado en
 * [center], con el borde ondulado según [seed] (cada charco es distinto, pero siempre el mismo).
 * Las coordenadas normalizadas (u, v) van de -1 a 1 en cada eje: v = -1 es la orilla del fondo.
 */
internal class PuddleShape(val center: Offset, val halfWidth: Float, val halfHeight: Float, private val seed: Int) {
    private val p1 = hash(seed, 1) * 2 * PI
    private val p2 = hash(seed, 2) * 2 * PI
    private val p3 = hash(seed, 3) * 2 * PI

    /** Radio (1 = el óvalo) en la dirección [angle]: unas pocas ondulaciones suaves. */
    fun radiusAt(angle: Double) = 1.0 + 0.11 * sin(2 * angle + p1) + 0.08 * sin(3 * angle + p2) + 0.04 * sin(5 * angle + p3)

    fun u(x: Float) = ((x - center.x) / halfWidth).toDouble()
    fun v(y: Float) = ((y - center.y) / halfHeight).toDouble()

    /** Cuánto está ([x], [y]) del centro, en radios del charco (< 1 = dentro del agua). */
    fun reach(x: Float, y: Float): Double {
        val u = u(x)
        val v = v(y)
        return hypot(u, v) / radiusAt(atan2(v, u))
    }

    /** Contorno, ampliado [grow] veces. */
    fun path(grow: Double = 1.0, steps: Int = 72): Path = Path().apply {
        for (i in 0..steps) {
            val a = i * 2 * PI / steps
            val r = radiusAt(a) * grow
            val x = center.x + (cos(a) * r * halfWidth).toFloat()
            val y = center.y + (sin(a) * r * halfHeight).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    /** Rectángulo que abarca el charco con la tierra mojada. */
    val bounds: Rect
        get() {
            val k = (WET_RIM * 1.2).toFloat()
            return Rect(center.x - halfWidth * k, center.y - halfHeight * k, center.x + halfWidth * k, center.y + halfHeight * k)
        }

    /**
     * Ondas en el instante [time]: centro (u, v), radio (normalizado) y fuerza (1 al nacer, 0 al
     * morir). [agitated] (alguna se baña dentro): más deprisa, más fuertes y desde el centro.
     */
    fun ripples(time: Double, agitated: Boolean = false): List<Ripple> = (0 until RIPPLES).map { k ->
        val seconds = if (agitated) RIPPLE_SECONDS / 3 else RIPPLE_SECONDS
        val cycles = time / seconds + k.toDouble() / RIPPLES + hash(seed, 10 + k)
        val n = floor(cycles).toInt()
        val phase = cycles - n
        // Cada onda nace en un punto distinto, lejos de la orilla (bañándose, junto al pájaro).
        val spread = if (agitated) 0.15 else 1.0
        val cu = (hash(seed * 31 + k, n) * 2 - 1) * 0.5 * spread
        val cv = (hash(seed * 17 + k, n + 7) * 2 - 1) * 0.35 * spread
        val strength = (1 - phase) * (1 - phase) * (if (agitated) 1.4 else 1.0)
        Ripple(cu, cv, 0.08 + phase * (if (agitated) 0.8 else 0.5), strength.coerceAtMost(1.0))
    }

    class Ripple(val u: Double, val v: Double, val radius: Double, val strength: Double)
}

/** Número pseudoaleatorio estable en [0, 1) a partir de dos enteros. */
private fun hash(a: Int, b: Int): Double {
    val s = sin(a * 12.9898 + b * 78.233) * 43758.5453
    return s - floor(s)
}

/**
 * Cielo reducido a una cuadrícula de colores (para el reflejo del charco en pixel art): se calcula
 * una vez por imagen, porque leer los píxeles de la imagen entera es caro.
 */
internal class SkyGrid(private val width: Int, private val height: Int, private val argb: IntArray) {
    /** Color en ([x], [y]), fracciones de la imagen; [x] da la vuelta. */
    fun sample(x: Double, y: Double): Color {
        val i = (((x - floor(x)) * width).toInt()).coerceIn(0, width - 1)
        val j = ((y * height).toInt()).coerceIn(0, height - 1)
        return Color(argb[j * width + i])
    }

    companion object {
        fun of(image: ImageBitmap, width: Int = 96, height: Int = 54): SkyGrid {
            val map = image.toPixelMap()
            val out = IntArray(width * height)
            for (j in 0 until height) for (i in 0 until width) {
                // Media de unas pocas muestras de la celda: suaviza sin leer todos los píxeles.
                var r = 0f
                var g = 0f
                var b = 0f
                for (sy in 0 until 3) for (sx in 0 until 3) {
                    val px = ((i + (sx + 0.5f) / 3) * image.width / width).toInt().coerceIn(0, image.width - 1)
                    val py = ((j + (sy + 0.5f) / 3) * image.height / height).toInt().coerceIn(0, image.height - 1)
                    val c = map[px, py]
                    r += c.red
                    g += c.green
                    b += c.blue
                }
                out[j * width + i] = Color(r / 9, g / 9, b / 9).toArgbInt()
            }
            return SkyGrid(width, height, out)
        }
    }
}

private fun Color.toArgbInt(): Int =
    ((alpha * 255).roundToInt() shl 24) or ((red * 255).roundToInt() shl 16) or ((green * 255).roundToInt() shl 8) or (blue * 255).roundToInt()

/**
 * Cuánto oscurece o tiñe el agua el momento del día: a medias, porque el terreno de alrededor no
 * cambia (el filtro del día solo cae sobre el cielo) y un charco a oscuras parecería un agujero.
 */
private const val LOOK_ON_WATER = 0.5f

/** Aplica (a medias, ver [LOOK_ON_WATER]) la matriz de color del momento del día a un color suelto. */
private fun DayLook.tint(c: Color): Color {
    if (isNeutral) return c
    val m = colorMatrix(LOOK_ON_WATER).values
    val r = c.red * 255
    val g = c.green * 255
    val b = c.blue * 255
    fun row(i: Int) = ((m[i] * r + m[i + 1] * g + m[i + 2] * b + m[i + 3] * 255 + m[i + 4]) / 255).coerceIn(0f, 1f)
    return Color(row(0), row(5), row(10))
}

/**
 * Color del reflejo del cielo en el punto (u, v) del charco. La orilla del fondo refleja el cielo
 * cerca del horizonte y la de delante, el de arriba (como un espejo tumbado); el reflejo avanza
 * con las nubes y se oscurece hacia delante, donde se ve más el fondo del charco.
 */
private fun reflectionAt(u: Double, v: Double, sky: SkyGrid?, look: DayLook, time: Double): Color {
    val t = ((v + 1) / 2).coerceIn(0.0, 1.0)
    val base = if (sky != null) {
        sky.sample((u + 1) / 2 * 0.3 + time / REFLECTION_LOOP_S, 0.45 - 0.4 * t)
    } else {
        lerp(FallbackHorizon, FallbackZenith, t.toFloat())
    }
    val water = lerp(base, WaterBlue, 0.35f)
    return lerp(look.tint(water), look.tint(Deep), (0.1 + 0.4 * t).toFloat())
}

/**
 * Charco en pixel art: se pinta celda a celda sobre la cuadrícula del dibujo del terreno (de lado
 * [texel] y con origen en [origin]), para que sus píxeles casen con los del fondo. Devuelve el
 * contorno del agua (la unión de sus celdas), para recortar los reflejos de los pájaros.
 */
internal fun DrawScope.drawPixelPuddleWater(
    shape: PuddleShape,
    texel: Float,
    origin: Offset,
    sky: SkyGrid?,
    look: DayLook,
    time: Double,
): Path {
    val water = Path()
    forEachCell(shape, texel, origin) { x, y, cx, cy ->
        val reach = shape.reach(cx, cy)
        when {
            reach <= 1.0 -> {
                // Celdas de la misma banda horizontal, del mismo tono: escalones como en el fondo.
                val v = floor(shape.v(cy) * 4) / 4 + 0.125
                drawRect(reflectionAt(shape.u(cx), v, sky, look, time), Offset(x, y), Size(texel + 0.5f, texel + 0.5f))
                water.addRect(Rect(x, y, x + texel, y + texel))
            }
            reach <= 1.07 -> drawRect(Mud.copy(alpha = 0.42f), Offset(x, y), Size(texel + 0.5f, texel + 0.5f))
            // Tierra mojada más allá: tramada (una celda sí y otra no), como se difumina en pixel art.
            reach <= WET_RIM && (floor((x - origin.x) / texel + 0.5) + floor((y - origin.y) / texel + 0.5)).toInt() % 2 == 0 ->
                drawRect(Mud.copy(alpha = 0.3f), Offset(x, y), Size(texel + 0.5f, texel + 0.5f))
        }
    }
    return water
}

/**
 * Lo que va encima del agua en pixel art (después de los reflejos de los pájaros): la sombra de
 * la orilla del fondo, el borde claro de la de delante, el brillo y las ondas.
 */
internal fun DrawScope.drawPixelPuddleSurface(shape: PuddleShape, texel: Float, origin: Offset, time: Double, agitated: Boolean = false) {
    val ripples = shape.ripples(time, agitated)
    forEachCell(shape, texel, origin) { x, y, cx, cy ->
        if (shape.reach(cx, cy) > 1.0) return@forEachCell
        val u = shape.u(cx)
        val v = shape.v(cy)
        val edge = listOf(texel to 0f, -texel to 0f, 0f to texel, 0f to -texel).any { (dx, dy) -> shape.reach(cx + dx, cy + dy) > 1.0 }
        val color = when {
            edge && v < 0.15 -> MudDark.copy(alpha = 0.55f)
            edge -> Glint.copy(alpha = 0.32f)
            glintAt(u, v) -> Glint.copy(alpha = 0.5f)
            else -> {
                val strength = ripples.maxOfOrNull { rippleAt(it, cx, cy, shape, texel * 0.7f) } ?: 0.0
                if (strength > 0.05) Glint.copy(alpha = (0.45 * strength).toFloat()) else null
            }
        }
        if (color != null) drawRect(color, Offset(x, y), Size(texel + 0.5f, texel + 0.5f))
    }
}

/** El brillo del cielo en el agua: una franja alargada cerca de la orilla del fondo, a la izquierda. */
private fun glintAt(u: Double, v: Double): Boolean {
    val a = (u + 0.36) / 0.3
    val b = (v + 0.45) / 0.17
    return a * a + b * b < 1
}

/**
 * Fuerza (0..1) con la que la onda [r] pasa por el punto ([x], [y]) de pantalla: 1 justo sobre su
 * anillo (de grosor [halfWidth] píxeles), 0 lejos. El anillo es una elipse con la misma
 * perspectiva que el charco.
 */
private fun rippleAt(r: PuddleShape.Ripple, x: Float, y: Float, shape: PuddleShape, halfWidth: Float): Double {
    val du = shape.u(x) - r.u
    val dv = shape.v(y) - r.v
    val dist = sqrt(du * du + dv * dv)
    if (dist < 1e-6) return 0.0
    // Distancia al anillo en píxeles, a lo largo de la dirección (du, dv).
    val pixelsPerUnit = hypot(du / dist * shape.halfWidth, dv / dist * shape.halfHeight)
    val off = abs(dist - r.radius) * pixelsPerUnit
    return if (off < halfWidth) r.strength else 0.0
}

/** Recorre las celdas de la cuadrícula que cubren el charco: esquina (x, y) y centro (cx, cy). */
private inline fun forEachCell(shape: PuddleShape, texel: Float, origin: Offset, block: (Float, Float, Float, Float) -> Unit) {
    val b = shape.bounds
    val i0 = floor((b.left - origin.x) / texel).toInt()
    val i1 = ceil((b.right - origin.x) / texel).toInt()
    val j0 = floor((b.top - origin.y) / texel).toInt()
    val j1 = ceil((b.bottom - origin.y) / texel).toInt()
    for (j in j0..j1) for (i in i0..i1) {
        val x = origin.x + i * texel
        val y = origin.y + j * texel
        block(x, y, x + texel / 2, y + texel / 2)
    }
}

/**
 * Charco en un fondo ilustrado (suavizado): tierra mojada alrededor y, dentro, el cielo de verdad
 * ([sky], la capa del cielo) reflejado del revés y avanzando despacio. Devuelve el contorno del
 * agua, para recortar los reflejos de los pájaros.
 */
internal fun DrawScope.drawSmoothPuddleWater(shape: PuddleShape, sky: ImageBitmap?, look: DayLook, time: Double): Path {
    drawPath(shape.path(WET_RIM), Mud.copy(alpha = 0.2f))
    drawPath(shape.path(1.06), Mud.copy(alpha = 0.3f))
    val water = shape.path()
    val core = Rect(
        shape.center.x - shape.halfWidth * 1.2f, shape.center.y - shape.halfHeight * 1.2f,
        shape.center.x + shape.halfWidth * 1.2f, shape.center.y + shape.halfHeight * 1.2f,
    )
    clipPath(water) {
        if (sky != null) {
            // Un trozo del cielo (del horizonte hacia arriba), del revés: arriba del charco, el horizonte.
            val srcW = (sky.width * 0.3f).roundToInt()
            val srcH = (sky.height * 0.55f).roundToInt()
            val travel = sky.width - srcW
            // Va y vuelve (sin saltos) a lo ancho de la imagen.
            val k = (time / REFLECTION_LOOP_S) % 2.0
            val srcX = ((if (k < 1) k else 2 - k) * travel).roundToInt().coerceIn(0, travel)
            val srcY = (sky.height * 0.08f).roundToInt()
            scale(1f, -1f, pivot = core.center) {
                drawImage(
                    sky,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(srcW, srcH),
                    dstOffset = IntOffset(core.left.roundToInt(), core.top.roundToInt()),
                    dstSize = IntSize(core.width.roundToInt(), core.height.roundToInt()),
                    filterQuality = FilterQuality.Medium,
                    colorFilter = if (look.isNeutral) null else look.colorFilter(LOOK_ON_WATER),
                )
            }
        } else {
            drawRect(Brush.verticalGradient(listOf(look.tint(FallbackHorizon), look.tint(FallbackZenith)), core.top, core.bottom), core.topLeft, core.size)
        }
        // El azul del agua (que las nubes no lo dejen blanco) y, hacia delante, el fondo del charco.
        drawRect(look.tint(WaterBlue).copy(alpha = 0.35f), core.topLeft, core.size)
        drawRect(Brush.verticalGradient(listOf(look.tint(Deep).copy(alpha = 0.1f), look.tint(Deep).copy(alpha = 0.55f)), core.top, core.bottom), core.topLeft, core.size)
    }
    return water
}

/** Lo que va encima del agua en un fondo ilustrado: orillas, brillo y ondas. */
internal fun DrawScope.drawSmoothPuddleSurface(shape: PuddleShape, water: Path, time: Double, agitated: Boolean = false) {
    val c = shape.center
    val a = shape.halfWidth
    val b = shape.halfHeight
    clipPath(water) {
        // Orilla: sombra en la del fondo y luz en la de delante (medio trazo queda fuera, recortado).
        drawPath(
            water,
            Brush.verticalGradient(listOf(MudDark.copy(alpha = 0.6f), Color.Transparent, Glint.copy(alpha = 0.35f)), c.y - b, c.y + b),
            style = Stroke(width = b * 0.35f),
        )
        // Brillo del cielo.
        drawOval(Glint.copy(alpha = 0.28f), Offset(c.x - a * 0.66f, c.y - b * 0.62f), Size(a * 0.6f, b * 0.34f))
        drawOval(Glint.copy(alpha = 0.45f), Offset(c.x - a * 0.56f, c.y - b * 0.55f), Size(a * 0.3f, b * 0.16f))
        // Ondas.
        for (r in shape.ripples(time, agitated)) {
            val rw = (r.radius * a).toFloat()
            val rh = (r.radius * b).toFloat()
            val center = Offset(c.x + (r.u * a).toFloat(), c.y + (r.v * b).toFloat())
            drawOval(
                Glint.copy(alpha = (0.55 * r.strength).toFloat()),
                Offset(center.x - rw, center.y - rh), Size(rw * 2, rh * 2),
                style = Stroke(width = (b * 0.08f).coerceAtLeast(1f)),
            )
        }
    }
    drawPath(water, MudDark.copy(alpha = 0.35f), style = Stroke(width = (b * 0.06f).coerceAtLeast(1f)))
}

/** Semieje vertical de un charco de semieje horizontal [halfWidth]. */
internal fun puddleHalfHeight(halfWidth: Float) = halfWidth * PUDDLE_FLATNESS
