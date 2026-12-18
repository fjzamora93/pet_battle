package com.petbattle.features.combat.presentation.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.presentation.color
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.GaleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.NightmareSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SandSkill
import com.petbattle.shared_features.pet_skills.domain.entities.HeatLaserSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.TornadoSkill
import com.petbattle.shared_features.pet_species.domain.PetSpecies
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
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Imágenes del duelo, cargadas una vez por la pantalla: el fondo, la hoja de cada pájaro (las
 * de tu equipo y las de los rivales, por especie: [team] y [opponents]), las hojas de partícula de las habilidades de los dos ([sheets], por id de habilidad) y las de los
 * elementos (las de las básicas y sus capas de estado: quemado, ralentizado...).
 */
class DuelSprites(
    val background: ImageBitmap,
    val team: Map<PetSpecies, ImageBitmap>,
    val opponents: Map<PetSpecies, ImageBitmap>,
    val sheets: Map<String, ImageBitmap>,
    val elements: Map<PetElement, ImageBitmap>,
    /** Hojas auxiliares de luz cargada, por id de habilidad (ver DuelShot.isCharged). */
    val absorbs: Map<String, ImageBitmap> = emptyMap(),
) {
    /** Hoja del pájaro [f]: la de su especie (la de tu equipo o la de los rivales). */
    fun birdOf(f: DuelFlyer): ImageBitmap =
        if (f.side == DuelSide.Opponent) opponents[f.fighter.species] ?: opponents.values.first()
        else team[f.fighter.species] ?: team.values.first()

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
    drawBlasts(game, sprites, scale)
    drawCones(game, sprites, scale)
    drawTornadoes(game, sprites, scale)
    for (c in game.clones) drawClone(game, c, sprites, scale)
    // Los láseres de la Lanza de luz, por detrás de los pájaros.
    for (l in game.aimLasers) drawAimLaser(game, l, scale)
    // El hilo del Encanto carmesí, por detrás de los pájaros.
    for (f in game.flyers) if (f.isCharmed) drawCharmLink(game, f, sprites, scale)
    for (f in game.flyers) {
        drawFlyer(game, f, sprites, scale)
    }
    drawPrisms(game, sprites, scale)

    for (s in game.shots) {
        val image = sprites.sheetOf(s.skill) ?: continue
        // Helado por un Círculo polar: el bloque de hielo encima de su cabeza (los rayos) o de él.
        val head = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
        if (s.ray) {
            drawRay(s, image, scale)
            if (s.frozenLeft > 0.0) drawFrozenBlock(game, sprites, head, ParticleSheet.SIZE * 1.3f * scale)
            continue
        }
        if (s.beam) {
            drawBeam(game, s, image, scale)
            if (s.frozenLeft > 0.0) drawFrozenBlock(game, sprites, head, ParticleSheet.SIZE * 1.3f * scale)
            continue
        }
        // Los virotes de Vampirismo lanzados se ven más grandes; los de luz cargados, un 50 % más
        // (como su hitbox: DuelShot.hitSizeFactor).
        // Las esquirlas clavadas en el borde se ven algo más grandes (y se desvanecen al final).
        val stuck = s.stuckLeft > 0.0
        val big = if (s.skill.special is VampirismSkill) DuelBalance.VAMPIRISM_BOLT_SIZE_FACTOR.toFloat()
        else s.hitSizeFactor.toFloat() * (if (stuck) 1.5f else 1f)
        val fade = if (stuck) (s.stuckLeft / 0.5).toFloat().coerceIn(0f, 1f) else 1f
        val size = ParticleSheet.SIZE * big * drawnLarger(s.skill) * scale
        val center = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
        val col = floor(s.age / 0.07).toInt() % ParticleSheet.COLUMNS
        // El remolino del Vendaval se dibuja derecho: es un tornado, no apunta hacia donde va.
        val turn = if (s.skill.special is GaleSkill) 0f else (s.angle * 180 / PI).toFloat()
        rotate(turn, pivot = center) {
            // Luz cargada: su partícula auxiliar (corona con lo absorbido) detrás del proyectil.
            val charged = if (s.isCharged) sprites.absorbs[s.skill.id] else null
            if (charged != null) {
                val aura = size * 1.25f
                drawSpriteFrame(
                    charged, ParticleSheet.frameOf(charged), col, 0,
                    center - Offset(aura / 2, aura / 2), aura, filterQuality = FilterQuality.Medium,
                )
            }
            drawSpriteFrame(
                image, ParticleSheet.frameOf(image), col, ParticleSheet.PROJECTILE_ROW,
                center - Offset(size / 2, size / 2), size, alpha = fade, filterQuality = FilterQuality.Medium,
            )
        }
        if (s.frozenLeft > 0.0) drawFrozenBlock(game, sprites, center, max(size, ParticleSheet.SIZE * scale) * 1.3f)
    }

    drawSpecials(game, sprites, scale)

    for (fx in game.effects) {
        val at = Offset(fx.x.toFloat() * scale, fx.y.toFloat() * scale)
        when (fx.kind) {
            DuelEffect.Kind.Impact -> {
                // El impacto usa la hoja de partícula del que disparó.
                val image = sprites.sheetOf(fx.skill) ?: continue
                // [DuelEffect.scale]: los golpes de oscuridad más grandes tienen el impacto igual de grande.
                val size = (fx.size?.toFloat() ?: (ParticleSheet.SIZE * 1.3f * fx.scale.toFloat() * drawnLarger(fx.skill))) * scale
                val frame = (fx.age / fx.life * ParticleSheet.COLUMNS).toInt().coerceIn(0, ParticleSheet.COLUMNS - 1)
                drawSpriteFrame(
                    image, ParticleSheet.frameOf(image), frame, ParticleSheet.IMPACT_ROW,
                    at - Offset(size / 2, size / 2), size, filterQuality = FilterQuality.Medium,
                )
            }
            DuelEffect.Kind.FireBurst -> drawFireBurst(fx, at, game.birdSize.toFloat() * scale, sprites)
            DuelEffect.Kind.VeilBurst -> drawVeilBurst(fx, game, sprites, scale)
            DuelEffect.Kind.AuraBreak -> drawAuraBreak(fx, game, sprites, scale)
            DuelEffect.Kind.DamageText, DuelEffect.Kind.HealText -> {
                val rise = (fx.age * 60).toFloat() * scale
                val alpha = (1 - fx.age / fx.life).toFloat().coerceIn(0f, 1f)
                // Daño en rojo; curación en verde.
                val color = if (fx.kind == DuelEffect.Kind.HealText) Color(0xFF6BE36B) else Color(0xFFFF5A4E)
                val layout = text.measure(
                    fx.text,
                    TextStyle(
                        color = color, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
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

/**
 * Estallido en llamas (una quemadura que se colapsa, ver DuelGame.burn): un fogonazo que se
 * abre y se apaga, un aro de fuego que se expande, lenguas de llama hacia fuera y el impacto de
 * la partícula de fuego en grande. [bird] es el lado del pájaro en píxeles.
 */
private fun DrawScope.drawFireBurst(fx: DuelEffect, at: Offset, bird: Float, sprites: DuelSprites) {
    val t = (fx.age / fx.life).toFloat().coerceIn(0f, 1f)
    val fade = 1f - t
    val radius = bird * (0.35f + 0.75f * t)
    // Fogonazo: amarillo en el centro, naranja y luego nada.
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFFFF3B0).copy(alpha = fade), Color(0xFFFF8A1E).copy(alpha = 0.8f * fade), Color.Transparent),
            center = at, radius = radius,
        ),
        radius = radius, center = at,
    )
    // Aro que se expande.
    drawCircle(Color(0xFFFF5A1E).copy(alpha = fade), radius = radius * 1.05f, center = at, style = Stroke(width = bird * 0.06f * fade + 1f))
    // Ocho lenguas de llama que salen hacia fuera.
    for (k in 0 until 8) {
        val angle = k * PI / 4 + 0.3
        val from = radius * 0.5f
        val to = radius * (0.9f + 0.35f * fade)
        val dx = kotlin.math.cos(angle).toFloat()
        val dy = kotlin.math.sin(angle).toFloat()
        drawLine(
            Color(0xFFFFB13B).copy(alpha = fade), at + Offset(dx * from, dy * from), at + Offset(dx * to, dy * to),
            strokeWidth = bird * 0.07f * fade + 1f, cap = StrokeCap.Round,
        )
    }
    // El impacto de la partícula de fuego, en grande.
    val image = sprites.sheetOf(fx.skill) ?: return
    val size = bird * 1.4f
    val frame = (t * ParticleSheet.COLUMNS).toInt().coerceIn(0, ParticleSheet.COLUMNS - 1)
    drawSpriteFrame(
        image, ParticleSheet.frameOf(image), frame, ParticleSheet.IMPACT_ROW,
        at - Offset(size / 2, size / 2), size, filterQuality = FilterQuality.Medium,
    )
}

/** La imagen llenando toda la pantalla, centrada (lo que sobra queda fuera). */
internal fun DrawScope.drawCover(image: ImageBitmap) {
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
    // Los rivales de las oleadas pueden ser más pequeños o más grandes (DuelFighter.sizeFactor).
    val side = (game.birdSize * f.fighter.species.spriteScale * f.fighter.sizeFactor).toFloat() * scale
    val bob = birdBob(game, f) * scale
    val center = Offset(f.x.toFloat() * scale, f.y.toFloat() * scale + bob)
    // La casilla sube un poco para que el cuerpo (no la casilla) quede en su posición: así el aura,
    // los virotes y el prisma, centrados en el pájaro, lo rodean de verdad.
    val topLeft = center - Offset(side / 2, side / 2 + side * BirdSheet.BODY_OFFSET_Y)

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
    // Electrocutado: parpadeo violeta. Congelado (Círculo polar): azul hielo fijo.
    val tint = when (f.paralysis) {
        DuelParalysis.Shocked -> if (floor(game.time / 0.06).toInt() % 2 == 0) ColorFilter.tint(ShockTint, BlendMode.SrcAtop) else null
        DuelParalysis.Frozen -> ColorFilter.tint(FrozenTint, BlendMode.SrcAtop)
        null -> null
    }
    // Pesadilla atrapada: el crítico guardado se ve como un brillo detrás del pájaro.
    if (f.nightmareCrit && !lost) drawNightmareGlow(game, center, side)
    drawSpriteFrame(
        sprites.birdOf(f), BirdSheet.FRAME_SIZE, col, row, topLeft, side,
        flipX = animation.flipFor(f.facingRight), alpha = alpha, colorFilter = tint, filterQuality = BirdSheet.FILTER,
    )

    // Tu pájaro lleva encima la flecha amarilla de la mascota seleccionada (como en el bioma).
    if (f.side == DuelSide.Player && !lost) {
        val s = side * 0.07f
        val cx = center.x
        // Justo encima del frame del pájaro.
        val ty = topLeft.y - s
        drawPath(
            Path().apply {
                moveTo(cx - s, ty)
                lineTo(cx + s, ty)
                lineTo(cx, ty + s)
                close()
            },
            SelectedArrow,
        )
    }

    // Su barra de vida, justo debajo del pájaro (verde la tuya, roja la del rival). Mide en
    // proporción a su vida máxima: con 50 de vida máxima, la mitad de larga que la de 100.
    val barWidth = side * 0.6f * f.healthBarScale
    val barHeight = max(4f, side * 0.05f)
    val barTop = topLeft.y + side + barHeight * 0.5f
    val barLeft = center.x - barWidth / 2
    drawRoundRect(HealthBack, Offset(barLeft - 1.5f, barTop - 1.5f), Size(barWidth + 3f, barHeight + 3f), CornerRadius(barHeight))
    drawRoundRect(
        if (f.side == DuelSide.Player) PlayerHealth else RivalHealth,
        Offset(barLeft, barTop), Size(barWidth * f.healthFraction.toFloat(), barHeight), CornerRadius(barHeight),
    )

    fun overlay(element: PetElement, step: Double) {
        val image = sprites.elements.getValue(element)
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), floor(game.time / step).toInt() % ParticleSheet.COLUMNS,
            // Centrada en el cuerpo del pájaro, no en su casilla.
            ParticleSheet.STATUS_ROW, center - Offset(side / 2, side / 2), side, filterQuality = FilterQuality.Medium,
        )
    }
    val frozen = f.paralysis == DuelParalysis.Frozen
    // Congelado: en vez de las gotas del enfriado, el bloque de hielo (fila 2 de la hoja del Círculo polar).
    if (frozen) {
        drawFrozenBlock(game, sprites, center, side)
    } else if (f.isSlowed) {
        overlay(PetElement.water, 0.15)
    }
    if (f.isBurning) overlay(PetElement.fire, 0.1)
    if (f.isDarkened) overlay(PetElement.darkness, 0.1)
    // Le están robando vida: gotitas de sangre.
    if (f.isBleeding) overlay(PetElement.blood, 0.1)
    // Cegado (Arenal): una nube de arena le tapa los ojos (fila 2 de la hoja del Arenal).
    if (f.isBlinded) {
        sprites.sheets[PetSkillsCatalog.sand.id]?.takeIf { it.height / ParticleSheet.frameOf(it) > ParticleSheet.STATUS_ROW }?.let { image ->
            drawSpriteFrame(
                image, ParticleSheet.frameOf(image), floor(game.time / 0.07).toInt() % ParticleSheet.COLUMNS,
                ParticleSheet.STATUS_ROW, center - Offset(side / 2, side / 2), side,
                alpha = min(1f, (f.blindLeft / 0.15).toFloat()), filterQuality = FilterQuality.Medium,
            )
        }
    }
    // Hechizado (Encanto carmesí): corazones que giran sobre su cabeza (fila 2 de su hoja).
    if (f.isCharmed) {
        sprites.sheetOf(f.charmSkill)?.takeIf { it.height / ParticleSheet.frameOf(it) > ParticleSheet.STATUS_ROW }?.let { image ->
            drawSpriteFrame(
                image, ParticleSheet.frameOf(image), floor(game.time / 0.09).toInt() % ParticleSheet.COLUMNS,
                ParticleSheet.STATUS_ROW, center - Offset(side / 2, side / 2), side,
                alpha = charmFade(f), filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/**
 * Bloque de hielo (la capa de congelado del Círculo polar, fila 2 de su hoja) de lado [size]
 * centrado en [center]: sobre un pájaro congelado o un ataque helado.
 */
private fun DrawScope.drawFrozenBlock(game: DuelGame, sprites: DuelSprites, center: Offset, size: Float) {
    val image = sprites.sheetOf(PetSkillsCatalog.healing)?.takeIf { it.height / ParticleSheet.frameOf(it) > ParticleSheet.STATUS_ROW } ?: return
    drawSpriteFrame(
        image, ParticleSheet.frameOf(image), floor(game.time / 0.12).toInt() % ParticleSheet.COLUMNS,
        ParticleSheet.STATUS_ROW, center - Offset(size / 2, size / 2), size, filterQuality = FilterQuality.Medium,
    )
}

/**
 * Cuánto más grande se **dibuja** la partícula de [skill] (proyectil e impacto) que su zona de
 * golpe: el remolino del Vendaval y el murciélago de la Pesadilla se ven más grandes de lo que
 * golpean, para que luzcan, sin cambiar el equilibrio.
 */
private fun drawnLarger(skill: PetSkillEntity?): Float = when (skill?.special) {
    is GaleSkill -> 1.7f
    NightmareSkill -> 1.5f
    // Arenal: una nube de arena, mucho más grande que su zona de golpe (la de un proyectil normal).
    is SandSkill -> 2.6f
    else -> 1f
}

/**
 * Crítico de la Pesadilla guardado: un halo magenta que late detrás del pájaro y tres motas que
 * giran a su alrededor, hasta que da el golpe crítico.
 */
private fun DrawScope.drawNightmareGlow(game: DuelGame, center: Offset, side: Float) {
    val pulse = (0.5 + 0.5 * sin(game.time * 2 * PI * 1.6)).toFloat()
    val radius = side * (0.42f + 0.06f * pulse)
    drawCircle(
        Brush.radialGradient(
            listOf(NightmareGlow.copy(alpha = 0.55f + 0.25f * pulse), NightmareGlow.copy(alpha = 0.25f), Color.Transparent),
            center = center, radius = radius,
        ),
        radius, center,
    )
    for (i in 0 until 3) {
        val angle = game.time * 3.0 + i * 2 * PI / 3
        val at = center + Offset((cos(angle) * radius * 0.85f).toFloat(), (sin(angle) * radius * 0.85f).toFloat())
        drawCircle(NightmareSpark.copy(alpha = 0.6f + 0.4f * pulse), side * 0.035f, at)
    }
}

private val NightmareGlow = Color(0xFFC03CFF)
private val NightmareSpark = Color(0xFFFFB8FF)

/**
 * Lanza de luz, fase de láser: una línea fina de su dueño al borde, hacia donde apunta ahora. Se
 * enciende poco a poco (más opaca y algo más ancha según se acerca el disparo) y parpadea al final;
 * por ella corren motas de luz. Si ya ha absorbido algo, su halo cambia de color (arcoíris).
 */
private fun DrawScope.drawAimLaser(game: DuelGame, l: DuelAimLaser, scale: Float) {
    val owner = game.flyer(l.owner)
    val from = Offset(owner.x.toFloat() * scale, owner.y.toFloat() * scale)
    val dir = Offset(cos(l.angle).toFloat(), sin(l.angle).toFloat())
    // Hasta fuera de la pantalla (lo recorta el lienzo).
    val to = from + dir * (size.width + size.height)
    val u = (1 - l.left / l.seconds).toFloat().coerceIn(0f, 1f)
    val blink = if (u > 0.8f && floor(game.time / 0.05).toInt() % 2 == 0) 0.6f else 1f
    val glowColor = if (l.charged) Rainbow[floor(game.time / 0.08).toInt().mod(Rainbow.size)] else LaserGlow
    drawLine(glowColor.copy(alpha = (0.18f + 0.3f * u) * blink), from, to, strokeWidth = (5f + 6f * u) * scale, cap = StrokeCap.Round)
    drawLine(LaserCore.copy(alpha = (0.55f + 0.45f * u) * blink), from, to, strokeWidth = (1.2f + 1.3f * u) * scale, cap = StrokeCap.Round)
    // Motas de luz que corren por el láser.
    val length = size.width + size.height
    for (k in 0 until 6) {
        val d = (((game.time * 900 + k * length / 6) % length)).toFloat()
        drawCircle(LaserCore.copy(alpha = 0.8f * blink), (2f + 1.5f * u) * scale, from + dir * d)
    }
}

/**
 * Lanza de luz, rayo arcoíris: la estela, en bandas de colores del arcoíris con un halo blanco y
 * un núcleo brillante que reluce, se diluye poco a poco hacia atrás: opaca junto a la cabeza y
 * transparente a DuelBalance.LIGHT_BEAM_TRAIL_BIRDS pájaros de ella (o donde salió, o el último rebote, si está más
 * cerca). En la cabeza, la fila 0 de su hoja. Cuando la cabeza sale de la pantalla, lo que queda de
 * la estela se apaga (DuelBalance.LIGHT_BEAM_FADE_SECONDS).
 */
private fun DrawScope.drawBeam(game: DuelGame, s: DuelShot, image: ImageBitmap, scale: Float) {
    val fade = if (s.fadeLeft >= 0.0) (s.fadeLeft / DuelBalance.LIGHT_BEAM_FADE_SECONDS).toFloat().coerceIn(0f, 1f) else 1f
    val start = Offset(s.trailX.toFloat() * scale, s.trailY.toFloat() * scale)
    val head = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
    val maxLength = (game.birdSize * DuelBalance.LIGHT_BEAM_TRAIL_BIRDS).toFloat() * scale
    val full = (head - start).getDistance()
    val width = (game.birdSize * 0.32 * s.hitSizeFactor).toFloat() * scale
    if (full > 1f) {
        val dir = (head - start) / full
        val normal = Offset(-dir.y, dir.x)
        val band = width / Rainbow.size
        val shimmer = sin(game.time * 14).toFloat() * 0.08f
        // Tramos de la cabeza hacia atrás, cada uno más transparente y algo más fino.
        val pieces = BEAM_TRAIL_PIECES
        val piece = maxLength / pieces
        for (k in 0 until pieces) {
            val near = piece * k
            if (near >= full) break
            val far = minOf(full, piece * (k + 1))
            val a = head - dir * near
            val b = head - dir * far
            val u = 1f - (near + far) / 2f / maxLength
            val alpha = u * u * fade
            val w = 0.55f + 0.45f * u
            drawLine(Color.White.copy(alpha = 0.22f * alpha), a, b, strokeWidth = width * 1.7f * w, cap = StrokeCap.Butt)
            for ((i, c) in Rainbow.withIndex()) {
                val off = normal * ((-width / 2 + band * (i + 0.5f)) * w)
                drawLine(c.copy(alpha = (0.78f + shimmer) * alpha), a + off, b + off, strokeWidth = band * 1.15f * w, cap = StrokeCap.Butt)
            }
            drawLine(Color.White.copy(alpha = 0.75f * alpha), a, b, strokeWidth = band * 0.9f * w, cap = StrokeCap.Butt)
        }
    }
    if (s.fadeLeft >= 0.0) return
    val headSize = ParticleSheet.SIZE * 1.2f * s.hitSizeFactor.toFloat() * scale
    val col = floor(s.age / 0.06).toInt() % ParticleSheet.COLUMNS
    rotate((s.angle * 180 / PI).toFloat(), pivot = head) {
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), col, ParticleSheet.PROJECTILE_ROW,
            head - Offset(headSize / 2, headSize / 2), headSize, filterQuality = FilterQuality.Medium,
        )
    }
}

/** En cuántos tramos se diluye la estela del rayo arcoíris. */
private const val BEAM_TRAIL_PIECES = 14

/** Láser de la Lanza de luz y bandas del rayo arcoíris (de rojo a violeta). */
private val LaserGlow = Color(0xFFFFE9A8)
private val LaserCore = Color(0xFFFFFFF4)
private val Rainbow = listOf(
    Color(0xFFFF4D4D), Color(0xFFFF9F3D), Color(0xFFFFE14D), Color(0xFF5FE06A),
    Color(0xFF4DB8FF), Color(0xFF6A6BFF), Color(0xFFB35CFF),
)

/** Opacidad del hechizo de [f]: se desvanece en su último 0,3 s. */
private fun charmFade(f: DuelFlyer): Float = (f.charmLeft / 0.3).toFloat().coerceIn(0f, 1f)

/**
 * Encanto carmesí: un hilo carmesí que ondula entre el hechizado [f] y quien lo hechizó, con un
 * halo rosa, y corazoncitos alados (la fila 0 de su hoja, en pequeño) que viajan por él hacia el
 * que lo atrae.
 */
private fun DrawScope.drawCharmLink(game: DuelGame, f: DuelFlyer, sprites: DuelSprites, scale: Float) {
    val charmer = f.charmedBy ?: return
    val alpha = charmFade(f)
    val from = Offset(f.x.toFloat() * scale, f.y.toFloat() * scale)
    val to = Offset(charmer.x.toFloat() * scale, charmer.y.toFloat() * scale)
    val length = (to - from).getDistance()
    if (length < 1f) return
    val dir = (to - from) / length
    val normal = Offset(-dir.y, dir.x)
    val amplitude = 7f * scale
    val path = Path()
    val steps = 32
    for (i in 0..steps) {
        val u = i.toFloat() / steps
        // Ondula más en el centro y nada en los extremos; la onda corre hacia quien atrae.
        val wave = sin((u * 3f - game.time.toFloat() * 2.2f) * 2f * PI.toFloat()) * amplitude * sin(u * PI.toFloat())
        val p = from + (to - from) * u + normal * wave
        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
    }
    drawPath(path, CharmGlow.copy(alpha = CharmGlow.alpha * alpha), style = Stroke(9f * scale, cap = StrokeCap.Round))
    drawPath(path, CharmThread.copy(alpha = alpha), style = Stroke(2.6f * scale, cap = StrokeCap.Round))
    val image = sprites.sheetOf(f.charmSkill) ?: return
    val size = ParticleSheet.SIZE * 0.75f * scale
    val degrees = (atan2(dir.y, dir.x) * 180 / PI).toFloat()
    for (k in 0 until 2) {
        val u = ((game.time * 0.9 + k / 2.0) % 1.0).toFloat()
        val wave = sin((u * 3f - game.time.toFloat() * 2.2f) * 2f * PI.toFloat()) * amplitude * sin(u * PI.toFloat())
        val at = from + (to - from) * u + normal * wave
        val col = floor(game.time / 0.07).toInt() % ParticleSheet.COLUMNS
        rotate(degrees, pivot = at) {
            drawSpriteFrame(
                image, ParticleSheet.frameOf(image), col, ParticleSheet.PROJECTILE_ROW,
                at - Offset(size / 2, size / 2), size, alpha = alpha * sin(u * PI.toFloat()), filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/** Hilo del Encanto carmesí: halo rosa y hilo carmesí. */
private val CharmGlow = Color(0x55FF6EA0)
private val CharmThread = Color(0xFFD42A5A)

private val ShockTint = Color(0x99E2C8FF)
private val FrozenTint = Color(0x8CA8DCFF)

/** Círculo del Vampirismo. */
private val VampirismRing = Color(0xFFD32F2F)

/** Barras de vida bajo cada pájaro: fondo, la tuya y la del rival. */
private val HealthBack = Color(0xCC1A120C)
private val PlayerHealth = Color(0xFF5DBB46)
private val RivalHealth = Color(0xFFE0533F)

/** La flecha de la mascota seleccionada (el mismo amarillo que en el bioma). */
private val SelectedArrow = Color(0xFFFFE066)
private val ChainGlow = Color(0x66A569F5)
private val ChainBody = Color(0xFFA569F5)
private val ChainCore = Color(0xFFF4EBFF)

/**
 * Lo que dejan en la arena las habilidades especiales, con la hoja de partícula de su dueño
 * (fila 0): meteoritos cayendo sobre su sombra, llamas del purgatorio, rayos y orbes del
 * relámpago en cadena, virotes del toque helado y del vampirismo (con su círculo).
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
        // Cae en diagonal desde arriba a la izquierda (DuelGame.meteorPosition).
        val (mx, my) = game.meteorPosition(m)
        val pos = Offset(mx.toFloat() * scale, my.toFloat() * scale)
        sprite(m.skill, pos, ParticleSheet.SIZE * 1.0f * scale, m.age, 0.07, degrees = METEOR_FALL_DEGREES)
    }

    for (p in game.purgatories) {
        val fade = min(1.0, p.age / 0.3).toFloat()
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

    // Vampirismo: el círculo dentro del cual el robo de vida no se agota (trazo fino rojo, más
    // marcado mientras el rival está dentro y le está robando).
    for (f in game.flyers) {
        val radius = game.vampirismRadius(f) ?: continue
        val rival = game.other(f)
        val sucking = rival.isBleeding && rival.lifeStealAnchored && game.inVampirismRange(rival)
        val r = radius.toFloat() * scale
        val center = Offset(f.x.toFloat() * scale, f.y.toFloat() * scale + birdBob(game, f) * scale)
        if (sucking) drawCircle(VampirismRing.copy(alpha = 0.12f), r, center)
        drawCircle(VampirismRing.copy(alpha = if (sucking) 0.95f else 0.55f), r, center, style = Stroke(1.5f * scale))
    }

    for (b in game.iceBolts) {
        // El virote apunta hacia donde gira (tangente a su órbita).
        val center = Offset(b.x.toFloat() * scale, b.y.toFloat() * scale)
        val degrees = ((b.angle + PI / 2) * 180 / PI).toFloat()
        // Los de Vampirismo, más grandes también mientras giran.
        val orbitSize = if (b.skill.special is VampirismSkill) 1.1f else 0.7f
        sprite(b.skill, center, ParticleSheet.SIZE * orbitSize * scale, game.time, 0.07, degrees = degrees)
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

/** Ángulo de caída de un meteorito (la distancia está en DuelBalance.METEOR_FALL_DISTANCE). */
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
 * Rayo de Megalochispa: su fila 0 es un tramo de rayo que empalma por los dos lados; se repite en
 * mosaico desde donde salió este tramo (el borde, o el pájaro si rebotó en él) hasta la cabeza, girado en su dirección, con un fogonazo en
 * la cabeza. Cada tramo usa un frame distinto que va cambiando (parpadea).
 */
private fun DrawScope.drawRay(s: DuelShot, image: ImageBitmap, scale: Float) {
    val from = Offset(s.trailX.toFloat() * scale, s.trailY.toFloat() * scale)
    val head = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
    val length = (head - from).getDistance()
    if (length < 1f) return
    val thick = ParticleSheet.SIZE * s.hitSizeFactor.toFloat() * scale
    val tiles = max(1, (length / thick).roundToInt())
    val tile = length / tiles
    val frame = ParticleSheet.frameOf(image)
    val flicker = floor(s.age / 0.05).toInt()
    val degrees = (atan2(head.y - from.y, head.x - from.x) * 180 / PI).toFloat()
    rotate(degrees, pivot = from) {
        for (i in 0 until tiles) {
            drawImage(
                image = image,
                srcOffset = IntOffset(((i + flicker) % ParticleSheet.COLUMNS) * frame, ParticleSheet.PROJECTILE_ROW * frame),
                srcSize = IntSize(frame, frame),
                dstOffset = IntOffset((from.x + i * tile).roundToInt(), (from.y - thick / 2).roundToInt()),
                dstSize = IntSize(tile.roundToInt() + 1, thick.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        }
    }
    // Fogonazo en la cabeza.
    drawCircle(
        Brush.radialGradient(listOf(Color.White, Color(0xFF7FB6FF).copy(alpha = 0.6f), Color.Transparent), head, thick * 0.45f),
        radius = thick * 0.45f, center = head,
    )
}

/** Lo que va por debajo de los pájaros: las zonas de fuego y las auras. */
private fun DrawScope.drawZonesAndAuras(game: DuelGame, sprites: DuelSprites, scale: Float) {
    for (z in game.fireZones) drawFireZone(z, game, sprites, scale)
    for (f in game.flyers) drawAura(game, f, sprites, scale)
}

/**
 * Zona de fuego del Láser de calor: un resplandor naranja con las llamas de la capa de estado del
 * fuego (fila 2 de su hoja de elemento) en bucle, del tamaño del círculo que quema. Aparece y se
 * apaga en medio segundo.
 */
private fun DrawScope.drawFireZone(z: DuelFireZone, game: DuelGame, sprites: DuelSprites, scale: Float) {
    val rules = z.skill.special as? HeatLaserSkill ?: return
    val center = Offset(z.x.toFloat() * scale, z.y.toFloat() * scale)
    val radius = (game.birdSize * rules.radiusFraction).toFloat() * scale
    val fade = min(min(1.0, z.age / 0.5), min(1.0, z.left / 0.5)).toFloat().coerceIn(0f, 1f)
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFF8A2A).copy(alpha = 0.55f * fade), Color(0xFFFF4A10).copy(alpha = 0.25f * fade), Color.Transparent), center, radius * 1.2f),
        radius = radius * 1.2f, center = center,
    )
    val image = sprites.elements[PetElement.fire] ?: return
    // Varias llamas repartidas por el círculo (una en el centro y un anillo alrededor), cada una
    // con su fase, para que parezca suelo ardiendo y no una sola llama.
    val flames = 7
    for (i in 0 until flames) {
        val (dx, dy) = if (i == 0) 0f to 0f else {
            val a = 2 * PI * (i - 1) / (flames - 1) + z.x * 0.01
            (cos(a) * radius * 0.6f).toFloat() to (sin(a) * radius * 0.6f).toFloat()
        }
        val col = (floor(z.age / 0.08).toInt() + i * 2) % ParticleSheet.COLUMNS
        val size = radius * (if (i == 0) 1.6f else 1.2f)
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), col, ParticleSheet.STATUS_ROW,
            center + Offset(dx, dy) - Offset(size / 2, size / 2), size, alpha = fade, filterQuality = FilterQuality.Medium,
        )
    }
}

/**
 * El aura (pasiva de nivel 2) que rodea a [f] (si la lleva): solo su anillo, por detrás del
 * pájaro, centrado en él con el mismo vaivén. Apagada no se ve.
 */
private fun DrawScope.drawAura(game: DuelGame, f: DuelFlyer, sprites: DuelSprites, scale: Float) {
    val aura = game.auraOf(f) ?: return
    if (f.auraCooldown > 0.0) return
    val size = (game.auraRadius(f) * 2).toFloat() * scale * 1.15f
    val center = Offset(f.x.toFloat() * scale, f.y.toFloat() * scale + birdBob(game, f) * scale)
    drawRing(sprites, aura, center, size, game.time, 0.9f)
}

/**
 * Velo: su anillo estalla al tocar un ataque. El anillo se abre rápido desde su radio hasta el del
 * estallido ([DuelEffect.size]) y se desvanece; va con su dueño. Solo dura lo que el efecto.
 */
private fun DrawScope.drawVeilBurst(fx: DuelEffect, game: DuelGame, sprites: DuelSprites, scale: Float) {
    val owner = fx.side?.let(game::flyer) ?: return
    val skill = fx.skill ?: return
    val burst = fx.size ?: return
    val t = (fx.age / fx.life).toFloat().coerceIn(0f, 1f)
    val center = Offset(owner.x.toFloat() * scale, owner.y.toFloat() * scale + birdBob(game, owner) * scale)
    val from = burst / DuelBalance.VEIL_BURST_RADIUS_FACTOR
    // Se abre deprisa al principio (ease-out) y se apaga mientras.
    val grow = 1f - (1f - t) * (1f - t)
    val radius = (from + (burst - from) * grow).toFloat()
    drawRing(sprites, skill, center, radius * 2 * scale * 1.15f, game.time, 0.95f * (1f - t))
}

/**
 * Un aura que se apaga: su anillo se abre un poco y se desvanece, sin tocar al pájaro. Va con su
 * dueño ([DuelEffect.side]).
 */
private fun DrawScope.drawAuraBreak(fx: DuelEffect, game: DuelGame, sprites: DuelSprites, scale: Float) {
    val owner = fx.side?.let(game::flyer) ?: return
    val skill = fx.skill ?: return
    val t = (fx.age / fx.life).toFloat().coerceIn(0f, 1f)
    val center = Offset(owner.x.toFloat() * scale, owner.y.toFloat() * scale + birdBob(game, owner) * scale)
    val size = (game.auraRadius(owner) * 2).toFloat() * scale * 1.15f * (1f + 0.3f * t)
    drawRing(sprites, skill, center, size, game.time, 0.9f * (1f - t) * (1f - t))
}

/**
 * El anillo de un aura: la fila 0 de **su propia** hoja, girando. Nunca la del elemento (su fila 0
 * es un proyectil): si no está cargada, no se pinta nada.
 */
private fun DrawScope.drawRing(sprites: DuelSprites, aura: PetSkillEntity, center: Offset, size: Float, time: Double, alpha: Float) {
    val image = sprites.sheets[aura.id] ?: return
    val frame = floor(time / 0.09).toInt() % ParticleSheet.COLUMNS
    rotate((time * 40.0 % 360.0).toFloat(), pivot = center) {
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), frame, ParticleSheet.PROJECTILE_ROW,
            center - Offset(size / 2, size / 2), size, alpha = alpha, filterQuality = FilterQuality.Medium,
        )
    }
}

/** Vaivén vertical del pájaro (unidades de arena) para que lo que lo rodea vaya con él. */
private fun birdBob(game: DuelGame, f: DuelFlyer): Float = sin(game.time * 3.0 + f.side.ordinal * 1.7).toFloat() * 6f

/** Tornados: el aro de hasta dónde atraen y el embudo girando en el centro. */
private fun DrawScope.drawTornadoes(game: DuelGame, sprites: DuelSprites, scale: Float) {
    for (t in game.tornadoes) {
        val rules = t.skill.special as? TornadoSkill ?: continue
        val at = Offset(t.x.toFloat() * scale, t.y.toFloat() * scale)
        val r = (game.birdSize * rules.radiusFraction).toFloat() * scale
        // Aparece y se desvanece en medio segundo.
        val fade = min(min(1.0, t.age / 0.5), min(1.0, (t.life - t.age) / 0.5)).toFloat().coerceIn(0f, 1f)
        // El aro de hasta dónde atrae y, en el centro, el embudo (fila 0 de su hoja).
        drawCircle(Color.White.copy(alpha = 0.12f * fade), r, at)
        drawCircle(Color.White.copy(alpha = 0.45f * fade), r, at, style = Stroke(2.5f * scale))
        drawOwnSheet(sprites, t.skill, at, r * 1.3f, t.age, 0.06, fade)
    }
}

/**
 * Golpes en área que aún no han caído: el aro de lo que alcanzarán, cerrándose, y su partícula
 * (fila 0) creciendo en el centro.
 */
private fun DrawScope.drawBlasts(game: DuelGame, sprites: DuelSprites, scale: Float) {
    for (b in game.blasts) {
        // La oscuridad puede salir más grande (DuelBlast.size).
        val r = (game.birdSize * DuelBalance.AREA_RADIUS_FRACTION * b.size).toFloat() * scale
        val u = (b.age / DuelBalance.AREA_DELAY_SECONDS).toFloat().coerceIn(0f, 1f)
        val at = Offset(b.x.toFloat() * scale, b.y.toFloat() * scale)
        val ring = r * (1.25f - 0.25f * u)
        drawCircle(Color.Black.copy(alpha = 0.1f + 0.15f * u), r, at)
        drawCircle(Color.White.copy(alpha = 0.35f + 0.45f * u), ring, at, style = Stroke(3f * scale))
        drawOwnSheet(sprites, b.skill, at, ParticleSheet.SIZE * b.size.toFloat() * (0.6f + 0.8f * u) * scale, b.age, 0.07, 0.6f + 0.4f * u)
    }
}

/**
 * Conos (activas de nivel 4): un abanico del color de su elemento que sale del pájaro hacia donde
 * apunta, más claro en el centro y que se desvanece al final, con la partícula de su elemento
 * saliendo en oleadas desde el pico hasta el borde.
 */
private fun DrawScope.drawCones(game: DuelGame, sprites: DuelSprites, scale: Float) {
    for (c in game.cones) {
        val owner = game.flyer(c.owner)
        val origin = Offset(owner.x.toFloat() * scale, owner.y.toFloat() * scale)
        val length = game.coneLength(c).toFloat() * scale
        if (length <= 1f) continue
        val half = DuelBalance.CONE_HALF_ANGLE
        val fade = min(1.0, (DuelBalance.CONE_SECONDS - c.age) / 0.2).toFloat().coerceIn(0f, 1f)
        val color = c.skill.element?.color ?: Color.White
        val wedge = Path().apply {
            moveTo(origin.x, origin.y)
            val steps = 16
            for (i in 0..steps) {
                val a = c.angle - half + 2 * half * i / steps
                lineTo(origin.x + length * kotlin.math.cos(a).toFloat(), origin.y + length * sin(a).toFloat())
            }
            close()
        }
        drawPath(
            wedge,
            Brush.radialGradient(
                0f to color.copy(alpha = 0.75f * fade),
                0.7f to color.copy(alpha = 0.45f * fade),
                1f to color.copy(alpha = 0f),
                center = origin, radius = length,
            ),
        )
        drawPath(wedge, Color.White.copy(alpha = 0.35f * fade), style = Stroke(1.5f * scale))
        // Oleadas de partículas del elemento, del pico al borde.
        val image = sprites.sheetOf(c.skill) ?: continue
        val degrees = (c.angle * 180 / PI).toFloat()
        for (k in 0 until 9) {
            val u = ((c.age / 0.35 + k / 9.0) % 1.0).toFloat()
            val side = ((k * 7) % 5 - 2) / 2.0 // -1..1, repartidas por la abertura
            val a = c.angle + side * half * 0.8
            val d = length * u
            val center = Offset(origin.x + d * kotlin.math.cos(a).toFloat(), origin.y + d * sin(a).toFloat())
            val size = ParticleSheet.SIZE * (0.45f + 0.7f * u) * scale
            val col = (floor(c.age / 0.07).toInt() + k) % ParticleSheet.COLUMNS
            rotate(degrees, pivot = center) {
                drawSpriteFrame(
                    image, ParticleSheet.frameOf(image), col, ParticleSheet.PROJECTILE_ROW,
                    center - Offset(size / 2, size / 2), size, alpha = fade * (1f - 0.5f * u), filterQuality = FilterQuality.Medium,
                )
            }
        }
    }
}

/** Espectro: el propio pájaro, teñido de negro, volando hacia donde va. */
private fun DrawScope.drawClone(game: DuelGame, c: DuelClone, sprites: DuelSprites, scale: Float) {
    val owner = game.flyer(c.owner)
    // Crece como los demás golpes de oscuridad (DuelClone.size).
    val side = (game.birdSize * owner.fighter.species.spriteScale * c.size).toFloat() * scale
    val center = Offset(c.x.toFloat() * scale, c.y.toFloat() * scale)
    val right = c.dirX > 0
    val animation = when {
        abs(c.dirY) > abs(c.dirX) * 1.6 -> if (c.dirY > 0) BirdAnimation.FlyFront else BirdAnimation.FlyBack
        else -> BirdAnimation.flySideways(right)
    }
    val (col, row) = animation.cell(animation.loopFrame(game.time + 0.3))
    val fade = min(1.0, c.age / 0.3).toFloat()
    drawSpriteFrame(
        sprites.birdOf(game.flyer(c.owner)), BirdSheet.FRAME_SIZE, col, row,
        center - Offset(side / 2, side / 2 + side * BirdSheet.BODY_OFFSET_Y), side,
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
        // Se desvanece en su último medio segundo.
        val fade = min(1.0, f.prismLeft / 0.5).toFloat()
        drawOwnSheet(sprites, prism, Offset(f.x.toFloat() * scale, f.y.toFloat() * scale), size, game.time, 0.08, 0.75f * fade)
    }
}
