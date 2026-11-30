package com.petbattle.features.combat.presentation.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.petbattle.core.ui.drawSpriteFrame
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.entities.DrainAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SacredAuraSkill
import com.petbattle.shared_features.pet_species.presentation.BirdAnimation
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.spriteScale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Imágenes del duelo, cargadas una vez por la pantalla: el fondo, la hoja de cada pájaro, las
 * hojas de partícula de las habilidades de los dos ([sheets], por id de habilidad) y las de los
 * elementos (las de las básicas y sus capas de estado: quemado, ralentizado...).
 */
class DuelSprites(
    val background: ImageBitmap,
    val birds: Map<DuelSide, ImageBitmap>,
    val sheets: Map<String, ImageBitmap>,
    val elements: Map<PetElement, ImageBitmap>,
) {
    /** Hoja de partícula de [skill]: la suya o, si no tiene (las básicas), la de su elemento. */
    fun sheetOf(skill: PetSkillEntity?): ImageBitmap? =
        skill?.let { sheets[it.id] ?: it.element?.let(elements::get) }
}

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

    drawZonesAndAuras(game, sprites, scale)
    for (c in game.clones) drawClone(game, c, sprites, scale)
    for (f in game.flyers) drawFlyer(game, f, sprites, scale)
    drawPrisms(game, sprites, scale)

    for (s in game.shots) {
        val image = sprites.sheetOf(s.skill) ?: continue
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

    drawSpecials(game, sprites, scale)

    for (fx in game.effects) {
        val at = Offset(fx.x.toFloat() * scale, fx.y.toFloat() * scale)
        when (fx.kind) {
            DuelEffect.Kind.Impact -> {
                // El impacto usa la hoja de partícula del que disparó.
                val image = sprites.sheetOf(fx.skill) ?: continue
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
    // Paralizado: se queda quieto en un frame.
    val (col, row) = animation.cell(animation.loopFrame(if (f.isParalyzed) 0.0 else game.time))
    val lost = game.finished && game.winner != f.side
    val flicker = f.flash > 0 && floor(f.flash / 0.05).toInt() % 2 == 0
    val alpha = when {
        lost -> 0.35f
        flicker -> 0.4f
        else -> 1f
    }
    // Congelado: teñido de azul hielo; electrocutado: parpadeo violeta.
    val tint = when (f.paralysis) {
        DuelParalysis.Frozen -> ColorFilter.tint(FrozenTint, BlendMode.SrcAtop)
        DuelParalysis.Shocked -> if (floor(game.time / 0.06).toInt() % 2 == 0) ColorFilter.tint(ShockTint, BlendMode.SrcAtop) else null
        null -> null
    }
    drawSpriteFrame(
        sprites.birds.getValue(f.side), BirdSheet.FRAME_SIZE, col, row, topLeft, side,
        flipX = animation.flipFor(f.facingRight), alpha = alpha, colorFilter = tint, filterQuality = BirdSheet.FILTER,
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
    if (f.isDarkened) overlay(PetElement.darkness, 0.1)
    if (f.isDazzled) overlay(PetElement.light, 0.1)
}

private val FrozenTint = Color(0x8C9FE4FF)
private val ShockTint = Color(0x99E2C8FF)
private val ChainGlow = Color(0x66A569F5)
private val ChainBody = Color(0xFFA569F5)
private val ChainCore = Color(0xFFF4EBFF)

/**
 * Lo que dejan en la arena las habilidades especiales, con la hoja de partícula de su dueño
 * (fila 0): meteoritos cayendo sobre su sombra, llamas del purgatorio, rayos y orbes del
 * relámpago en cadena y virotes del toque helado.
 */
private fun DrawScope.drawSpecials(game: DuelGame, sprites: DuelSprites, scale: Float) {
    fun sprite(skill: PetSkillEntity, center: Offset, size: Float, age: Double, step: Double, degrees: Float = 0f, alpha: Float = 1f) {
        val image = sprites.sheetOf(skill) ?: return
        val col = floor(age / step).toInt() % ParticleSheet.COLUMNS
        rotate(degrees, pivot = center) {
            drawSpriteFrame(
                image, ParticleSheet.frameOf(image), col, ParticleSheet.PROJECTILE_ROW,
                center - Offset(size / 2, size / 2), size, alpha = alpha, filterQuality = FilterQuality.Medium,
            )
        }
    }

    for (m in game.meteors) {
        val u = (m.age / DuelBalance.METEOR_FALL_SECONDS).toFloat().coerceIn(0f, 1f)
        val at = Offset(m.x.toFloat() * scale, m.y.toFloat() * scale)
        // La sombra crece mientras cae; el aro marca hasta dónde golpea.
        val r = (game.birdSize * DuelBalance.METEOR_BLAST_FRACTION).toFloat() * scale
        val sr = r * (0.3f + 0.6f * u)
        drawOval(Color.Black.copy(alpha = 0.12f + 0.25f * u), at - Offset(sr, sr * 0.4f), Size(sr * 2, sr * 0.8f))
        drawOval(Color(0xFFFF7043).copy(alpha = 0.25f + 0.35f * u), at - Offset(r, r * 0.4f), Size(r * 2, r * 0.8f), style = Stroke(2.5f * scale))
        // Cae en diagonal desde arriba a la izquierda.
        val fall = (1 - u) * METEOR_FALL_DISTANCE * scale
        val pos = at + Offset(-fall * 0.45f, -fall * 0.9f)
        sprite(m.skill, pos, ParticleSheet.SIZE * 1.4f * scale, m.age, 0.07, degrees = METEOR_FALL_DEGREES)
    }

    for (p in game.purgatories) {
        val fade = min(min(1.0, p.age / 0.3), min(1.0, (p.life - p.age) / 1.0)).toFloat().coerceIn(0f, 1f)
        val center = Offset(p.x.toFloat() * scale, p.y.toFloat() * scale)
        // Algo más grande que su radio de contacto: las puntas de las llamas no queman.
        sprite(p.skill, center, (game.birdSize * DuelBalance.PURGATORY_RADIUS_FRACTION * 2.4).toFloat() * scale, p.age, 0.08, alpha = fade)
    }

    for (l in game.chainLines) {
        val alpha = (1 - l.age / l.life).toFloat().coerceIn(0f, 1f)
        drawLightning(l.x1, l.y1, l.x2, l.y2, seed = floor(game.time / 0.05).toInt() * 31 + l.hashCode(), alpha = alpha, scale = scale)
    }

    for (c in game.chainBolts) {
        val center = Offset(c.x.toFloat() * scale, c.y.toFloat() * scale)
        sprite(c.skill, center, ParticleSheet.SIZE * scale, c.age, 0.07, degrees = (c.angle * 180 / PI).toFloat())
    }

    for (b in game.iceBolts) {
        // El virote apunta hacia donde gira (tangente a su órbita).
        val center = Offset(b.x.toFloat() * scale, b.y.toFloat() * scale)
        val degrees = ((b.angle + PI / 2) * 180 / PI).toFloat()
        sprite(b.skill, center, ParticleSheet.SIZE * 0.9f * scale, game.time, 0.07, degrees = degrees)
    }
}

/** Rayo quebrado entre dos puntos de la arena (cambia de forma cada pocos frames). */
private fun DrawScope.drawLightning(x1: Double, y1: Double, x2: Double, y2: Double, seed: Int, alpha: Float, scale: Float) {
    val length = hypot(x2 - x1, y2 - y1)
    if (length <= 0.0) return
    val segments = (length / 45).toInt().coerceIn(3, 40)
    val nx = -(y2 - y1) / length
    val ny = (x2 - x1) / length
    val random = Random(seed)
    val path = Path()
    for (i in 0..segments) {
        val u = i.toDouble() / segments
        val off = if (i == 0 || i == segments) 0.0 else random.nextDouble(-18.0, 18.0)
        val x = ((x1 + (x2 - x1) * u + nx * off) * scale).toFloat()
        val y = ((y1 + (y2 - y1) * u + ny * off) * scale).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    for ((color, width) in listOf(ChainGlow to 16f, ChainBody to 6f, ChainCore to 2.5f)) {
        drawPath(path, color, alpha = alpha, style = Stroke(width * scale, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Distancia (unidades de arena) desde la que cae un meteorito y su ángulo de caída. */
private const val METEOR_FALL_DISTANCE = 420f
private val METEOR_FALL_DEGREES = (atan2(0.9, 0.45) * 180 / PI).toFloat()

private val CloneTint = Color(0xE6180C24)

/** Fila 0 de la hoja de partícula de [owner], centrada en [center] y en bucle. */
private fun DrawScope.drawOwnSheet(sprites: DuelSprites, skill: PetSkillEntity, center: Offset, size: Float, time: Double, step: Double, alpha: Float) {
    val image = sprites.sheetOf(skill) ?: return
    drawSpriteFrame(
        image, ParticleSheet.frameOf(image), floor(time / step).toInt() % ParticleSheet.COLUMNS, ParticleSheet.PROJECTILE_ROW,
        center - Offset(size / 2, size / 2), size, alpha = alpha, filterQuality = FilterQuality.Medium,
    )
}

/**
 * Lo que va por debajo de los pájaros: las zonas de Tinieblas y Juicio y los halos de Drenar y
 * del Aura sagrada (fila 0 de la hoja de su dueño, al tamaño de su radio).
 */
private fun DrawScope.drawZonesAndAuras(game: DuelGame, sprites: DuelSprites, scale: Float) {
    val zoneSize = (game.birdSize * DuelBalance.ZONE_RADIUS_FRACTION * 2).toFloat() * scale
    for (z in game.zones) {
        val fade = min(min(1.0, z.age / 0.25), min(1.0, (z.life - z.age) / 0.5)).toFloat().coerceIn(0f, 1f)
        drawOwnSheet(sprites, z.skill, Offset(z.x.toFloat() * scale, z.y.toFloat() * scale), zoneSize * 1.15f, z.age, 0.1, 0.9f * fade)
    }
    val auraSize = (game.birdSize * DuelBalance.AURA_RADIUS_FRACTION * 2).toFloat() * scale
    for (f in game.flyers) {
        val aura = f.fighter.skills.firstOrNull { it.special is DrainAuraSkill || it.special is SacredAuraSkill } ?: continue
        // Recién usado se ve más tenue, hasta que puede volver a golpear.
        val alpha = if (f.auraCooldown > 0.0) 0.5f else 0.9f
        drawOwnSheet(sprites, aura, Offset(f.x.toFloat() * scale, f.y.toFloat() * scale), auraSize * 1.15f, game.time, 0.09, alpha)
    }
}

/** Clonación oscura: el propio pájaro, teñido de negro, volando hacia donde va. */
private fun DrawScope.drawClone(game: DuelGame, c: DuelClone, sprites: DuelSprites, scale: Float) {
    val owner = game.flyer(c.owner)
    val side = (game.birdSize * owner.fighter.species.spriteScale).toFloat() * scale
    val center = Offset(c.x.toFloat() * scale, c.y.toFloat() * scale)
    val right = c.dirX > 0
    val animation = when {
        abs(c.dirY) > abs(c.dirX) * 1.6 -> if (c.dirY > 0) BirdAnimation.FlyFront else BirdAnimation.FlyBack
        else -> BirdAnimation.flySideways(right)
    }
    val (col, row) = animation.cell(animation.loopFrame(game.time + 0.3))
    val fade = min(min(1.0, c.age / 0.3), min(1.0, (c.life - c.age) / 1.0)).toFloat().coerceIn(0f, 1f)
    drawSpriteFrame(
        sprites.birds.getValue(c.owner), BirdSheet.FRAME_SIZE, col, row, center - Offset(side / 2, side / 2), side,
        flipX = animation.flipFor(right), alpha = 0.9f * fade,
        colorFilter = ColorFilter.tint(CloneTint, BlendMode.SrcAtop), filterQuality = BirdSheet.FILTER,
    )
}

/** Prisma: la fila 0 de la hoja de su dueño alrededor del pájaro mientras esté en pie. */
private fun DrawScope.drawPrisms(game: DuelGame, sprites: DuelSprites, scale: Float) {
    val size = (game.birdSize * DuelBalance.PRISM_RADIUS_FRACTION * 2).toFloat() * scale * 1.15f
    for (f in game.flyers) {
        if (!f.hasPrism) continue
        val prism = f.fighter.skills.firstOrNull { it.special is PrismSkill } ?: continue
        val fade = min(1.0, f.prismLeft / 1.0).toFloat()
        drawOwnSheet(sprites, prism, Offset(f.x.toFloat() * scale, f.y.toFloat() * scale), size, game.time, 0.08, 0.75f * fade)
    }
}
