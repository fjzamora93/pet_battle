package com.petbattle.features.combat.presentation.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.petbattle.core.ui.drawSpriteFrame
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_species.presentation.BirdAnimation
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.spriteScale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Imágenes del duelo, cargadas una vez por la pantalla: el fondo, la hoja de cada pájaro, la
 * hoja de partícula de la habilidad de cada uno y las de los elementos (sus capas de estado:
 * quemado, ralentizado).
 */
class DuelSprites(
    val background: ImageBitmap,
    val birds: Map<DuelSide, ImageBitmap>,
    val shots: Map<DuelSide, ImageBitmap>,
    val elements: Map<PetElement, ImageBitmap>,
)

/**
 * Hojas de partícula (`skill_<elemento>.png` y `skill_<id>.png`): 6 columnas; fila 0
 * proyectil, fila 1 impacto, fila 2 capa de estado (solo las de elemento). El lado del frame
 * se deduce del ancho.
 */
private object ParticleSheet {
    const val COLUMNS = 6
    const val PROJECTILE_ROW = 0
    const val IMPACT_ROW = 1
    const val STATUS_ROW = 2

    /** Lado con el que se dibuja una partícula (unidades de arena). */
    const val SIZE = 84f

    fun frameOf(image: ImageBitmap) = image.width / COLUMNS
}

/** Dibuja el duelo entero; [scale] son píxeles de pantalla por unidad de arena. */
fun DrawScope.drawDuel(game: DuelGame, sprites: DuelSprites, text: TextMeasurer, scale: Float) {
    drawCover(sprites.background)
    drawRect(Color.Black.copy(alpha = 0.18f))

    for (f in game.flyers) drawFlyer(game, f, sprites, scale)

    for (s in game.shots) {
        val image = sprites.shots.getValue(s.owner)
        val size = ParticleSheet.SIZE * scale
        val center = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
        val col = floor(s.age / 0.07).toInt() % ParticleSheet.COLUMNS
        rotate((s.angle * 180 / PI).toFloat(), pivot = center) {
            drawSpriteFrame(
                image, ParticleSheet.frameOf(image), col, ParticleSheet.PROJECTILE_ROW,
                center - Offset(size / 2, size / 2), size, filterQuality = FilterQuality.Medium,
            )
        }
    }

    for (fx in game.effects) {
        val at = Offset(fx.x.toFloat() * scale, fx.y.toFloat() * scale)
        when (fx.kind) {
            DuelEffect.Kind.Impact -> {
                // El impacto usa la hoja de partícula del que disparó.
                val image = sprites.shots[fx.side] ?: continue
                val size = ParticleSheet.SIZE * 1.3f * scale
                val frame = (fx.age / fx.life * ParticleSheet.COLUMNS).toInt().coerceIn(0, ParticleSheet.COLUMNS - 1)
                drawSpriteFrame(
                    image, ParticleSheet.frameOf(image), frame, ParticleSheet.IMPACT_ROW,
                    at - Offset(size / 2, size / 2), size, filterQuality = FilterQuality.Medium,
                )
            }
            DuelEffect.Kind.DamageText -> {
                val rise = (fx.age * 60).toFloat() * scale
                val alpha = (1 - fx.age / fx.life).toFloat().coerceIn(0f, 1f)
                val layout = text.measure(
                    fx.text,
                    TextStyle(
                        color = Color(0xFFFF5A4E), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                        shadow = Shadow(Color.Black, Offset(1.5f, 1.5f), 0f),
                    ),
                )
                drawText(
                    layout,
                    topLeft = Offset(at.x - layout.size.width / 2f, at.y - rise - layout.size.height),
                    alpha = alpha,
                )
            }
        }
    }
}

/** La imagen llenando toda la pantalla, centrada (lo que sobra queda fuera). */
private fun DrawScope.drawCover(image: ImageBitmap) {
    val s = max(size.width / image.width, size.height / image.height)
    val w = image.width * s
    val h = image.height * s
    drawImage(
        image,
        dstOffset = IntOffset(((size.width - w) / 2).roundToInt(), ((size.height - h) / 2).roundToInt()),
        dstSize = IntSize(w.roundToInt(), h.roundToInt()),
        filterQuality = FilterQuality.Medium,
    )
}

/**
 * Un pájaro volando: de perfil hacia donde va, o de frente / de espaldas si va casi en
 * vertical. Parpadea al recibir un golpe y lleva encima la capa de su estado (quemado,
 * ralentizado). Al perder, se desvanece.
 */
private fun DrawScope.drawFlyer(game: DuelGame, f: DuelFlyer, sprites: DuelSprites, scale: Float) {
    val side = (game.birdSize * f.fighter.species.spriteScale).toFloat() * scale
    val bob = sin(game.time * 3.0 + f.side.ordinal * 1.7).toFloat() * 6f * scale
    val center = Offset(f.x.toFloat() * scale, f.y.toFloat() * scale + bob)
    val topLeft = center - Offset(side / 2, side / 2)

    val animation = when {
        abs(f.vy) > abs(f.vx) * 1.6 -> if (f.vy > 0) BirdAnimation.FlyFront else BirdAnimation.FlyBack
        else -> BirdAnimation.flySideways(f.facingRight)
    }
    val (col, row) = animation.cell(animation.loopFrame(game.time))
    val lost = game.finished && game.winner != f.side
    val flicker = f.flash > 0 && floor(f.flash / 0.05).toInt() % 2 == 0
    val alpha = when {
        lost -> 0.35f
        flicker -> 0.4f
        else -> 1f
    }
    drawSpriteFrame(
        sprites.birds.getValue(f.side), BirdSheet.FRAME_SIZE, col, row, topLeft, side,
        flipX = animation.flipFor(f.facingRight), alpha = alpha, filterQuality = BirdSheet.FILTER,
    )

    fun overlay(element: PetElement, step: Double) {
        val image = sprites.elements.getValue(element)
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), floor(game.time / step).toInt() % ParticleSheet.COLUMNS,
            ParticleSheet.STATUS_ROW, topLeft, side, filterQuality = FilterQuality.Medium,
        )
    }
    if (f.isSlowed) overlay(PetElement.water, 0.15)
    if (f.isBurning) overlay(PetElement.fire, 0.1)
}
