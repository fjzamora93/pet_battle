package com.petbattle.shared_features.pet_skills.presentation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import com.petbattle.core.ui.drawSpriteFrame

/**
 * Hojas de partícula (`skill_<id>.png`, una por habilidad): 6 columnas y las mismas 8 filas en todas
 * (las que una habilidad no usa son transparentes). El lado del frame se deduce del ancho. Las
 * genera tools/skill_sprites (particles.ROWS). Lo único que se dibuja por código son los avisos de
 * juego (los aros de alcance, la mira de Marcar...), nunca una partícula.
 */
object ParticleSheet {
    const val COLUMNS = 6
    const val ROWS = 8

    /** El proyectil en bucle (el anillo de las pasivas 2, la carga de un área). */
    const val PROJECTILE_ROW = 0

    /** El impacto, de principio a fin. */
    const val IMPACT_ROW = 1

    /** El estado que pone sobre el pájaro golpeado (ardiendo, enfriado, marcado, sangrando), en bucle. */
    const val STATUS_ROW = 2

    /** La estela, o el tramo que se repite a lo largo de un haz o de un camino, en bucle. */
    const val TRAIL_ROW = 3

    /** Su partícula propia: luz cargada, rebote, la zona que deja en el suelo..., en bucle. */
    const val SPECIAL_ROW = 4

    /** La canalización: lo que se ve antes de lanzarla, en bucle. */
    const val CHANNEL_ROW = 5

    /** El estallido (la quemadura que se colapsa, el frío de la Nevada), de principio a fin. */
    const val BURST_ROW = 6

    /** El segundo estado (congelado, petrificado, hechizado, crítico guardado), en bucle. */
    const val SECOND_STATUS_ROW = 7

    /** Lado con el que se dibuja una partícula (unidades de arena). */
    const val SIZE = 84f

    fun frameOf(image: ImageBitmap) = image.width / COLUMNS
}

/**
 * El frame [col] (en bucle) de la fila [row] de la hoja de partícula [image], centrado en [center], de lado [size] y
 * girado [degrees]. Lo usan el duelo y el señuelo.
 */
fun DrawScope.drawParticleFrame(image: ImageBitmap, row: Int, col: Int, center: Offset, size: Float, degrees: Float = 0f, alpha: Float = 1f) {
    if (alpha <= 0f || size <= 1f) return
    rotate(degrees, pivot = center) {
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), col.mod(ParticleSheet.COLUMNS), row,
            center - Offset(size / 2, size / 2), size, alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium,
        )
    }
}

/** El frame que toca de una fila que se ve una vez (impacto, estallido) a la fracción [t] (0..1) de su vida. */
fun particleOnceFrame(t: Double): Int = (t * ParticleSheet.COLUMNS).toInt().coerceIn(0, ParticleSheet.COLUMNS - 1)
