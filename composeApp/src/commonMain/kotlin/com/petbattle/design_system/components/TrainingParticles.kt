package com.petbattle.design_system.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Dorado y celeste de las partículas de aprender: el "brillo de la sabiduría". */
private val SparkGold = Color(0xFFFFE27A)
private val SparkBlue = Color(0xFF9FE8FF)

/** Un destello de cuatro puntas de radio [r] en [c]. */
private fun DrawScope.drawSparkle(c: Offset, r: Float, color: Color) {
    val k = r * 0.28f
    val path = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticTo(c.x + k, c.y - k, c.x + r, c.y)
        quadraticTo(c.x + k, c.y + k, c.x, c.y + r)
        quadraticTo(c.x - k, c.y + k, c.x - r, c.y)
        quadraticTo(c.x - k, c.y - k, c.x, c.y - r)
        close()
    }
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = color.alpha * 0.45f), Color.Transparent), c, r * 1.8f), r * 1.8f, c)
    drawPath(path, color)
}

/**
 * Partículas de **entrenando / aprendiendo** alrededor de [center] (lo que ocupa: [radius]): un halo
 * que late, cuatro destellos que giran despacio a su alrededor y motas de luz dorada y celeste que
 * suben y se apagan (como cuando se gana experiencia). [time] en segundos, para animarlas; [seed]
 * desfasa las de cada mascota. Lo usan la escena del bioma (sobre la mascota que entrena), el árbol de
 * mejoras y el libro de habilidades.
 */
fun DrawScope.drawTrainingSparkles(center: Offset, radius: Float, time: Double, seed: Int = 0, alpha: Float = 1f) {
    val phase = seed * 1.7
    // Halo que late.
    val pulse = (0.5 + 0.5 * sin(time * 2.4 + phase)).toFloat()
    drawCircle(
        Brush.radialGradient(listOf(SparkGold.copy(alpha = 0.18f * alpha + 0.12f * pulse * alpha), Color.Transparent), center, radius * 1.25f),
        radius * 1.25f, center,
    )
    // Cuatro destellos girando (en una elipse, como un anillo visto de lado).
    for (i in 0 until 4) {
        val a = time * 1.3 + phase + i * PI / 2
        val p = Offset(center.x + (cos(a) * radius).toFloat(), center.y + (sin(a) * radius * 0.35).toFloat())
        // Los de detrás, más apagados.
        val front = (0.55 + 0.45 * sin(a)).toFloat()
        drawSparkle(p, radius * 0.13f * (0.7f + 0.3f * front), (if (i % 2 == 0) SparkGold else SparkBlue).copy(alpha = alpha * front))
    }
    // Motas que suben y se apagan.
    for (i in 0 until 9) {
        val period = 1.6 + (i % 3) * 0.35
        val t = (((time + i * 0.41 + phase) % period) / period).toFloat()
        val x = center.x + (sin(i * 2.39 + phase) * radius * 0.8).toFloat() + (sin(time * 3 + i) * radius * 0.06).toFloat()
        val y = center.y + radius * 0.6f - t * radius * 1.9f
        val fade = (if (t < 0.2f) t / 0.2f else 1f - (t - 0.2f) / 0.8f) * alpha
        val color = if (i % 3 == 0) SparkBlue else SparkGold
        if (i % 4 == 0) drawSparkle(Offset(x, y), radius * 0.09f, color.copy(alpha = fade))
        else {
            drawCircle(color.copy(alpha = fade * 0.35f), radius * 0.07f, Offset(x, y))
            drawCircle(color.copy(alpha = fade), radius * 0.03f, Offset(x, y))
        }
    }
}

/**
 * Estallido al **terminar** un entrenamiento (o acelerarlo): un anillo de destellos que se abre desde
 * [center] y se apaga. [t] de 0 (empieza) a 1 (ya no se ve).
 */
fun DrawScope.drawLearnedBurst(center: Offset, radius: Float, t: Float) {
    if (t <= 0f || t >= 1f) return
    val fade = 1f - t
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f * fade), SparkGold.copy(alpha = 0.25f * fade), Color.Transparent), center, radius * (0.4f + 1.4f * t)),
        radius * (0.4f + 1.4f * t), center,
    )
    for (i in 0 until 12) {
        val a = i * 2 * PI / 12
        val d = radius * (0.3f + 1.3f * t)
        val p = Offset(center.x + (cos(a) * d).toFloat(), center.y + (sin(a) * d).toFloat())
        drawSparkle(p, radius * 0.12f * fade + 1f, (if (i % 2 == 0) SparkGold else SparkBlue).copy(alpha = fade))
    }
}

/** El tiempo (segundos) que avanza con cada fotograma, para animar las partículas. */
@Composable
fun rememberFrameSeconds(): Double {
    var nanos by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { nanos = it - start }
    }
    return nanos / 1e9
}

/**
 * Las partículas de entrenando ([drawTrainingSparkles]) ocupando [modifier], centradas, mientras
 * [active]; y, cada vez que cambia [burst] (p. ej. al acelerar o terminar), el estallido
 * ([drawLearnedBurst]).
 */
@Composable
fun TrainingAura(active: Boolean, modifier: Modifier = Modifier, burst: Int = 0) {
    val time = rememberFrameSeconds()
    val burstT = remember { Animatable(1f) }
    LaunchedEffect(burst) {
        if (burst == 0) return@LaunchedEffect
        burstT.snapTo(0f)
        burstT.animateTo(1f, tween(900, easing = LinearEasing))
    }
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val r = minOf(size.width, size.height) / 2
        if (active) drawTrainingSparkles(c, r * 0.8f, time)
        drawLearnedBurst(c, r, burstT.value)
    }
}
