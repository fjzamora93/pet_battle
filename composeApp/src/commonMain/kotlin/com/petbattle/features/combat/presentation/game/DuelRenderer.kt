package com.petbattle.features.combat.presentation.game

import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.CornerRadius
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
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.ZoneKind
import com.petbattle.shared_features.pet_skills.presentation.color
import com.petbattle.shared_features.pet_skills.domain.entities.FrontConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.StormConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.InfinityWindSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PelletConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SolarBurstSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShadowTendrilsSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FangsConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.GaleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.NightmareSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SandSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BoomerangSkill
import com.petbattle.shared_features.pet_skills.domain.entities.TrailWaveSkill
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
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Imágenes del duelo, cargadas una vez por la pantalla: el fondo, la hoja de cada pájaro (las
 * de tu equipo y las de los rivales, por especie: [team] y [opponents]) y la hoja de partícula de cada
 * habilidad de los dos ([sheets], por id de habilidad). Todo lo que se ve de una habilidad sale de su
 * hoja (ver [ParticleSheet]): su proyectil, su impacto, el estado que pone, su estela...
 */
class DuelSprites(
    val background: ImageBitmap,
    val team: Map<PetSpecies, ImageBitmap>,
    val opponents: Map<PetSpecies, ImageBitmap>,
    val sheets: Map<String, ImageBitmap>,
    /**
     * Hojas del señuelo por nombre de fichero (DecoyKind.sheet: ver tools/decoy_sprites). Se elige
     * por el tipo que se ve con sus capas (DuelGame.decoySheetOf), así que el acero, al perder una,
     * cambia de material en el acto.
     */
    val decoys: Map<String, ImageBitmap> = emptyMap(),
    /**
     * Hojas de las mejoras del árbol (`upgrade_<id>.png`, una fila en bucle; ver
     * tools/skill_sprites): "mist" y "dark_mist" (las Brumas), "static" (enemigo cargado de
     * Estática) y "lightning" (la Velocidad del rayo).
     */
    val upgrades: Map<String, ImageBitmap> = emptyMap(),
) {
    /** Hoja del pájaro [f]: la de su especie (la de tu equipo o la de los rivales); el señuelo, la de su tipo ([decoySheet], o DuelFighter.look). */
    fun birdOf(f: DuelFlyer, decoySheet: String? = null): ImageBitmap =
        if (f.fighter.look != null && decoys.isNotEmpty()) decoys[f.fighter.look.sheet] ?: decoys.values.first()
        else if (f.fighter.decoy && decoys.isNotEmpty()) decoys[decoySheet ?: "decoy_1"] ?: decoys.values.first()
        else if (f.side == DuelSide.Opponent) opponents[f.fighter.species] ?: opponents.values.first()
        else team[f.fighter.species] ?: team.values.first()

    /** Hoja de partícula de [skill] (null si no está cargada). */
    fun sheetOf(skill: PetSkillEntity?): ImageBitmap? = skill?.let { sheets[it.id] }
}

/**
 * Hojas de partícula (`skill_<id>.png`, una por habilidad): 6 columnas y las mismas 8 filas en todas
 * (las que una habilidad no usa son transparentes). El lado del frame se deduce del ancho. Las
 * genera tools/skill_sprites (particles.ROWS). Lo único que se dibuja por código son los avisos de
 * juego (los aros de alcance, la mira de Marcar...), nunca una partícula.
 */
internal object ParticleSheet {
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

/** El frame [col] (en bucle) de la fila [row] de [image], centrado en [center], de lado [size] y girado [degrees]. */
private fun DrawScope.drawRowFrame(image: ImageBitmap, row: Int, col: Int, center: Offset, size: Float, degrees: Float = 0f, alpha: Float = 1f) {
    if (alpha <= 0f || size <= 1f) return
    rotate(degrees, pivot = center) {
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), col.mod(ParticleSheet.COLUMNS), row,
            center - Offset(size / 2, size / 2), size, alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium,
        )
    }
}

/** El frame que toca de una fila que se ve una vez (impacto, estallido) a la fracción [t] (0..1) de su vida. */
private fun onceFrame(t: Double): Int = (t * ParticleSheet.COLUMNS).toInt().coerceIn(0, ParticleSheet.COLUMNS - 1)

/**
 * El frame [col] de la fila [row] de [image] estirado de [from] a [to] y de [thickness] de grueso (un
 * tramo de haz o de camino: la fila está pensada para empalmar por los dos lados).
 */
private fun DrawScope.drawRowSegment(image: ImageBitmap, row: Int, col: Int, from: Offset, to: Offset, thickness: Float, alpha: Float = 1f) {
    val length = (to - from).getDistance()
    if (length < 0.5f || thickness < 0.5f || alpha <= 0f) return
    val frame = ParticleSheet.frameOf(image)
    rotate((atan2(to.y - from.y, to.x - from.x) * 180 / PI).toFloat(), pivot = from) {
        drawImage(
            image = image,
            srcOffset = IntOffset(col.mod(ParticleSheet.COLUMNS) * frame, row * frame),
            srcSize = IntSize(frame, frame),
            dstOffset = IntOffset(from.x.roundToInt(), (from.y - thickness / 2).roundToInt()),
            dstSize = IntSize(length.roundToInt() + 1, thickness.roundToInt()),
            alpha = alpha.coerceIn(0f, 1f),
            filterQuality = FilterQuality.Medium,
        )
    }
}

/** Tramos de la fila [row] repetidos de [from] a [to], cada uno de largo parecido a su grueso ([thickness]); [col0] cambia sus frames. */
private fun DrawScope.drawRowTiled(image: ImageBitmap, row: Int, from: Offset, to: Offset, thickness: Float, alpha: Float, col0: Int) {
    val length = (to - from).getDistance()
    if (length < 1f) return
    val tiles = max(1, (length / thickness.coerceAtLeast(1f)).roundToInt())
    for (i in 0 until tiles) {
        drawRowSegment(image, row, col0 + i, from + (to - from) * (i / tiles.toFloat()), from + (to - from) * ((i + 1) / tiles.toFloat()), thickness, alpha)
    }
}

/** Un tramo de la fila [row] en cada segmento de la polilínea [pts], con el grueso [width] y la opacidad [alpha] del segmento i. */
private fun DrawScope.drawRowPath(image: ImageBitmap, row: Int, pts: List<Offset>, col0: Int, width: (Int) -> Float, alpha: (Int) -> Float) {
    for (i in 0 until pts.size - 1) drawRowSegment(image, row, col0 + i, pts[i], pts[i + 1], width(i), alpha(i))
}

/** La fila [row] de [image] estirada en el rectángulo [topLeft] × [size] (la columna de la Torre de fuego, el rayo de la Tormenta). */
private fun DrawScope.drawRowRect(image: ImageBitmap, row: Int, col: Int, topLeft: Offset, size: Size, alpha: Float = 1f) {
    if (size.width < 1f || size.height < 1f || alpha <= 0f) return
    val frame = ParticleSheet.frameOf(image)
    drawImage(
        image = image,
        srcOffset = IntOffset(col.mod(ParticleSheet.COLUMNS) * frame, row * frame),
        srcSize = IntSize(frame, frame),
        dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.Medium,
    )
}

/** Dibuja el duelo entero; [scale] son píxeles de pantalla por unidad de arena. */
fun DrawScope.drawDuel(game: DuelGame, sprites: DuelSprites, text: TextMeasurer, scale: Float) {
    drawCover(sprites.background)
    drawRect(Color.Black.copy(alpha = 0.18f))

    drawZonesAndAuras(game, sprites, scale)
    drawDecoyHazards(game, scale)
    drawBlasts(game, sprites, scale)
    drawCones(game, sprites, scale)
    drawTornadoes(game, sprites, scale)
    for (b in game.darkBirds) drawDarkBird(game, b, sprites, scale)
    // Los láseres de la Lanza de luz, por detrás de los pájaros.
    for (l in game.aimLasers) drawAimLaser(game, l, sprites, scale)
    // El hilo del Encanto carmesí, por detrás de los pájaros.
    for (f in game.flyers) if (f.isCharmed) drawCharmLink(game, f, sprites, scale)
    drawDestination(game, scale)
    for (f in game.flyers) {
        drawFlyer(game, f, sprites, text, scale)
    }
    drawPrisms(game, sprites, scale)
    for (m in game.marks) drawMark(m, game, scale)

    for (s in game.shots) {
        // El rebote de un anillo usa la fila especial de la hoja del anillo (si la tiene) en vez del proyectil del ataque.
        val reboundSheet = s.reboundOf?.let { sprites.sheetOf(it) }
        val rebound = reboundSheet != null
        val image = reboundSheet ?: sprites.sheetOf(s.skill) ?: continue
        val row = if (rebound) ParticleSheet.SPECIAL_ROW else ParticleSheet.PROJECTILE_ROW
        // Helado por un Círculo polar: el bloque de hielo (segundo estado de su hoja) encima de su cabeza (los rayos) o de él.
        val head = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
        if (s.ray) {
            drawRay(s, image, scale)
            if (s.frozenLeft > 0.0) drawFrozenBlock(game, sprites, s.frozenSkill, head, ParticleSheet.SIZE * 1.3f * scale)
            continue
        }
        if (s.beam) {
            drawBeam(game, s, image, scale)
            if (s.frozenLeft > 0.0) drawFrozenBlock(game, sprites, s.frozenSkill, head, ParticleSheet.SIZE * 1.3f * scale)
            continue
        }
        if (s.skill.special is HeatLaserSkill) {
            drawHeatLaser(game, s, image, scale)
            if (s.frozenLeft > 0.0) drawFrozenBlock(game, sprites, s.frozenSkill, head, ParticleSheet.SIZE * 1.3f * scale)
            continue
        }
        // Los virotes de Vampirismo lanzados se ven más grandes; los de luz cargados, un 50 % más
        // (como su hitbox: DuelShot.hitSizeFactor).
        // Las esquirlas clavadas en el borde se ven algo más grandes (y se desvanecen al final).
        val stuck = s.stuckLeft > 0.0
        val big = if (s.skill.special is VampirismSkill) DuelBalance.VAMPIRISM_BOLT_SIZE_FACTOR.toFloat()
        else s.hitSizeFactor.toFloat() * (if (stuck) 1.5f else 1f)
        val fade = when {
            stuck -> (s.stuckLeft / 0.5).toFloat().coerceIn(0f, 1f)
            // Penetración o Bifurcación: ya ha golpeado y puede fallar el siguiente (DuelShot.ghost).
            s.ghost -> GHOST_ALPHA
            else -> 1f
        }
        // El rayo de rebote es alargado: se dibuja más grande para que se vea el trazo (sin cambiar su zona de golpe).
        // El Arenal se abre según viaja (DuelGame.sandSize).
        val size = ParticleSheet.SIZE * big * (if (rebound) REBOUND_DRAWN_LARGER else drawnLarger(s.skill)) * game.sandSize(s).toFloat() * scale
        val center = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
        val col = floor(s.age / 0.07).toInt() % ParticleSheet.COLUMNS
        val path = s.path
        // Lenguas de fuego y Marea: su estela por detrás de la cabeza.
        if (path != null && s.skill.special is TrailWaveSkill) drawTrail(s, path, image, scale, fade)
        val turn = when (s.skill.special) {
            // El remolino del Vendaval se dibuja derecho: es un tornado, no apunta hacia donde va.
            is GaleSkill -> 0f
            // El bumerán de la Ventisca gira sobre sí mismo (es un remolino visto desde arriba).
            is BoomerangSkill -> ((s.age * BOOMERANG_SPIN_DEGREES) % 360).toFloat()
            else -> (s.angle * 180 / PI).toFloat()
        }
        // Lenguas de fuego y Marea: al acabar su alcance la cabeza ha estallado; solo queda la estela.
        if (path?.phase == ShortPath.Phase.Drain) continue
        // Destello quieto al final de su alcance: canaliza antes de colapsar (un arcoíris a su alrededor, fila de canalización).
        if (path?.phase == ShortPath.Phase.Linger) {
            drawRowFrame(image, ParticleSheet.CHANNEL_ROW, floor(game.time / 0.12).toInt(), center, size * 1.6f, (game.time * 60 % 360).toFloat())
        }
        // Luz cargada: la fila especial de su hoja (corona con lo absorbido) detrás del proyectil.
        if (s.isCharged && !rebound) drawRowFrame(image, ParticleSheet.SPECIAL_ROW, col, center, size * 1.25f, turn, fade)
        drawRowFrame(image, row, col, center, size, turn, fade)
        if (s.frozenLeft > 0.0) drawFrozenBlock(game, sprites, s.frozenSkill, center, max(size, ParticleSheet.SIZE * scale) * 1.3f)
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
            // Estallido en llamas (una quemadura que se colapsa, o la Antorcha): la fila de estallido de la habilidad.
            DuelEffect.Kind.FireBurst -> sprites.sheetOf(fx.skill)?.let {
                drawRowFrame(it, ParticleSheet.BURST_ROW, onceFrame(fx.age / fx.life), at, game.birdSize.toFloat() * scale * 2.4f)
            }
            DuelEffect.Kind.VeilBurst -> drawVeilBurst(fx, game, sprites, scale)
            DuelEffect.Kind.AuraBreak -> drawAuraBreak(fx, game, sprites, scale)
            DuelEffect.Kind.DamageText, DuelEffect.Kind.HealText -> {
                val rise = (fx.age * 60).toFloat() * scale
                val alpha = (1 - fx.age / fx.life).toFloat().coerceIn(0f, 1f)
                // Daño en rojo; curación en verde.
                val color = fx.color?.let { Color(it) }
                    ?: if (fx.kind == DuelEffect.Kind.HealText) Color(0xFF6BE36B) else Color(0xFFFF5A4E)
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
 * Láser de calor: el haz que deja detrás la cabeza (hasta DuelBalance.HEAT_LASER_TRAIL_BIRDS pájaros,
 * sin pasar de donde salió o del último rebote) son tramos de su estela (fila de estela), opacos junto
 * a la cabeza y apagándose hacia atrás. En la cabeza, la fila 0 de su hoja (la punta). Al salir de la
 * pantalla sigue de largo (DuelShot.leaving), así que el haz no se corta en el borde.
 */
private fun DrawScope.drawHeatLaser(game: DuelGame, s: DuelShot, image: ImageBitmap, scale: Float) {
    val head = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
    val start = Offset(s.trailX.toFloat() * scale, s.trailY.toFloat() * scale)
    val factor = s.sizeFactor.toFloat()
    val length = min((head - start).getDistance(), (game.birdSize * DuelBalance.HEAT_LASER_TRAIL_BIRDS).toFloat() * scale)
    val col0 = floor(s.age / 0.05).toInt()
    drawFadingTrail(image, head, start, length, (game.birdSize * 0.6).toFloat() * scale * factor, col0, 1f, thinning = 0f)
    if (s.leaving) return
    val headSize = ParticleSheet.SIZE * factor * scale
    rotate((s.angle * 180 / PI).toFloat(), pivot = head) {
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), col0 % ParticleSheet.COLUMNS, ParticleSheet.PROJECTILE_ROW,
            head - Offset(headSize * 0.8f, headSize / 2), headSize, filterQuality = FilterQuality.Medium,
        )
    }
}

/**
 * La estela de un haz (fila de estela de [image]) de la cabeza [head] hacia [start], hasta [maxLength]:
 * [pieces] tramos, cada uno más transparente (y, con [thinning], más fino) que el anterior.
 */
private fun DrawScope.drawFadingTrail(
    image: ImageBitmap, head: Offset, start: Offset, maxLength: Float, thickness: Float, col0: Int, fade: Float,
    pieces: Int = 10, thinning: Float = 0.45f,
) {
    val full = (head - start).getDistance()
    if (full < 1f || maxLength < 1f) return
    val dir = (start - head) / full
    val piece = maxLength / pieces
    for (k in 0 until pieces) {
        val near = piece * k
        if (near >= full) break
        val far = min(full, piece * (k + 1))
        val u = 1f - (near + far) / 2f / maxLength
        drawRowSegment(image, ParticleSheet.TRAIL_ROW, col0 + k, head + dir * far, head + dir * near, thickness * (1f - thinning * (1f - u)), u * u * fade)
    }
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

/** Las capas de un señuelo debajo de él: hasta 6, una bolita por capa; con más, una barra. */
private fun DrawScope.drawDecoyLayers(f: DuelFlyer, center: Offset, topLeft: Offset, side: Float) {
    val layers = ceil(f.health - 1e-9).toInt().coerceAtLeast(0)
    val max = ceil(f.maxHealth).toInt().coerceAtLeast(1)
    val top = topLeft.y + side * 1.02f
    if (max <= 6) {
        val r = max(3f, side * 0.04f)
        val gap = r * 2.6f
        val left = center.x - gap * (max - 1) / 2
        for (i in 0 until max) {
            val c = Offset(left + gap * i, top)
            drawCircle(HealthBack, r + 1.5f, c)
            if (i < layers) drawCircle(DecoyLayer, r, c)
        }
    } else {
        val w = side * 0.8f
        val h = max(5f, side * 0.06f)
        drawRoundRect(HealthBack, Offset(center.x - w / 2 - 1.5f, top - 1.5f), Size(w + 3f, h + 3f), CornerRadius(h))
        drawRoundRect(DecoyLayer, Offset(center.x - w / 2, top), Size(w * layers / max, h), CornerRadius(h))
    }
}

/** Placas de hielo y brasas del señuelo, en el suelo de la arena (por debajo de los pájaros). */
private fun DrawScope.drawDecoyHazards(game: DuelGame, scale: Float) {
    val run = game.decoyRun ?: return
    for (h in run.hazards) {
        val fade = (h.left / h.life).toFloat().coerceIn(0f, 1f)
        val at = Offset(h.x.toFloat() * scale, h.y.toFloat() * scale)
        if (h.kind == DecoyRun.Hazard.Kind.Ice) {
            val r = (game.birdSize * DecoyRun.ICE_PLATE_RADIUS).toFloat() * scale
            drawCircle(Color(0xFFBFE8FF).copy(alpha = 0.45f * fade), r, at)
            drawCircle(Color.White.copy(alpha = 0.8f * fade), r, at, style = Stroke(width = max(2f, r * 0.06f)))
            drawCircle(Color.White.copy(alpha = 0.5f * fade), r * 0.3f, at + Offset(-r * 0.3f, -r * 0.3f))
        } else {
            val r = (game.birdSize * DecoyRun.EMBER_RADIUS).toFloat() * scale
            val pulse = 0.75f + 0.25f * sin(game.time * 9 + h.x).toFloat()
            drawCircle(Color(0xFFFF5A1E).copy(alpha = 0.35f * fade), r * 1.3f * pulse, at)
            drawCircle(Color(0xFFFFC14A).copy(alpha = 0.9f * fade), r * 0.5f * pulse, at)
        }
    }
}

/**
 * Un pájaro volando: de perfil hacia donde va, o de frente / de espaldas si va casi en
 * vertical. Parpadea al recibir un golpe y lleva encima la capa de su estado (quemado,
 * ralentizado). Al perder, se desvanece.
 */
private fun DrawScope.drawFlyer(game: DuelGame, f: DuelFlyer, sprites: DuelSprites, text: TextMeasurer, scale: Float) {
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
    // Señuelo: la sombra escondida casi no se ve.
    val hidden = game.decoyRun?.states?.get(f)?.hidden == true
    val alpha = when {
        lost -> 0.35f
        hidden -> 0.12f
        flicker -> 0.4f
        else -> 1f
    }
    // Electrocutado: parpadeo violeta. Congelado (Círculo polar): azul hielo fijo. Petrificado: gris piedra.
    val tint = when (f.paralysis) {
        DuelParalysis.Shocked -> if (floor(game.time / 0.06).toInt() % 2 == 0) ColorFilter.tint(ShockTint, BlendMode.SrcAtop) else null
        DuelParalysis.Frozen -> ColorFilter.tint(FrozenTint, BlendMode.SrcAtop)
        DuelParalysis.Petrified -> ColorFilter.tint(StoneTint, BlendMode.SrcAtop)
        null -> null
    }
    // Pesadilla atrapada: el crítico guardado, detrás del pájaro (segundo estado de la hoja de la Pesadilla).
    if (f.nightmareCrit && !lost) {
        sprites.sheetOf(PetSkillsCatalog.nightmare)?.let {
            drawRowFrame(it, ParticleSheet.SECOND_STATUS_ROW, floor(game.time / 0.1).toInt(), center, side * 1.1f)
        }
    }
    drawSpriteFrame(
        sprites.birdOf(f, game.decoySheetOf(f)), BirdSheet.FRAME_SIZE, col, row, topLeft, side,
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

    // Señuelo: en vez de la barra de vida, sus capas (una bolita por capa; el gran señuelo, una barra).
    if (f.fighter.decoy && game.decoyRun != null) {
        if (!hidden) drawDecoyLayers(f, center, topLeft, side)
        return
    }

    // Señuelo: bajo tu pájaro, las vidas que quedan (él no pierde vida): en rojo vivo, las últimas.
    game.decoyRun?.let { run ->
        val lives = text.measure(
            "♥ ${run.lives}",
            TextStyle(color = if (run.lives <= 5) Color(0xFFFF4A4A) else Color(0xFFFF9A9A), fontSize = 17.sp, fontWeight = FontWeight.ExtraBold),
        )
        val at = Offset(center.x - lives.size.width / 2, topLeft.y + side)
        for ((dx, dy) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) drawText(lives, Color(0xFF1C110A), at + Offset(dx * 1.5.dp.toPx(), dy * 1.5.dp.toPx()))
        drawText(lives, topLeft = at)
        return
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
    // Y, al lado, los puntos de vida que le quedan (con sombra, para leerlos sobre cualquier fondo).
    if (f.alive) {
        val points = text.measure("${ceil(f.health).toInt()}", TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold))
        val at = Offset(barLeft + barWidth + 4.dp.toPx(), barTop + (barHeight - points.size.height) / 2)
        for ((dx, dy) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) drawText(points, Color(0xFF1C110A), at + Offset(dx * 1.dp.toPx(), dy * 1.dp.toPx()))
        drawText(points, topLeft = at)
    }

    // Lo que le pasa, con la hoja de la habilidad que se lo ha hecho: [row] (estado o segundo estado)
    // centrado en el cuerpo del pájaro, no en su casilla.
    fun overlay(skill: PetSkillEntity?, row: Int, step: Double, grow: Float = 1f, alpha: Float = 1f) {
        val image = sprites.sheetOf(skill) ?: return
        drawRowFrame(image, row, floor(game.time / step).toInt(), center, side * grow, alpha = alpha)
    }
    // Congelado: en vez del enfriado, el bloque de hielo de quien lo congeló (segundo estado). Petrificado: el bloque de piedra.
    when (f.paralysis) {
        DuelParalysis.Frozen -> overlay(f.paralysisSkill, ParticleSheet.SECOND_STATUS_ROW, 0.12)
        DuelParalysis.Petrified -> overlay(f.paralysisSkill, ParticleSheet.SECOND_STATUS_ROW, 0.12, grow = 1.1f)
        else -> if (f.isSlowed) overlay(f.slowSkill, ParticleSheet.STATUS_ROW, 0.15)
    }
    if (f.isBurning) overlay(f.burns.last().skill, ParticleSheet.STATUS_ROW, 0.1)
    if (f.isDarkened) overlay(f.darkSkill, ParticleSheet.STATUS_ROW, 0.1)
    // Le están robando vida: gotitas de sangre.
    f.bleed?.let { overlay(it.skill, ParticleSheet.STATUS_ROW, 0.1) }
    // Cargado de Estática: arcos azules alrededor; con la Velocidad del rayo, envuelto en rayos.
    fun upgradeLayer(id: String, step: Double, grow: Float) {
        val image = sprites.upgrades[id] ?: return
        val size = side * grow
        drawSpriteFrame(
            image, ParticleSheet.frameOf(image), floor(game.time / step).toInt() % ParticleSheet.COLUMNS, 0,
            center - Offset(size / 2, size / 2), size, filterQuality = FilterQuality.Medium,
        )
    }
    if (f.staticCharged && !lost) upgradeLayer("static", 0.08, 1f)
    if (f.isLightningFast && !lost) upgradeLayer("lightning", 0.05, 1.3f)
    // Hechizado (Encanto carmesí): corazones que giran sobre su cabeza (segundo estado de su hoja).
    if (f.isCharmed) overlay(f.charmSkill, ParticleSheet.SECOND_STATUS_ROW, 0.09, alpha = charmFade(f))
}

/**
 * Bloque de hielo de [skill] (la capa de congelado, segundo estado de su hoja) de lado [size] centrado
 * en [center]: sobre un ataque helado por un Círculo polar.
 */
private fun DrawScope.drawFrozenBlock(game: DuelGame, sprites: DuelSprites, skill: PetSkillEntity?, center: Offset, size: Float) {
    val image = sprites.sheetOf(skill) ?: return
    drawRowFrame(image, ParticleSheet.SECOND_STATUS_ROW, floor(game.time / 0.12).toInt(), center, size)
}

/**
 * Cuánto más grande se **dibuja** la partícula de [skill] (proyectil e impacto) que su zona de
 * golpe: el remolino del Vendaval y el murciélago de la Pesadilla se ven más grandes de lo que
 * golpean, para que luzcan, sin cambiar el equilibrio.
 */
/** Grados por segundo que gira el bumerán de la Ventisca. */
private const val BOOMERANG_SPIN_DEGREES = 900.0

/** Opacidad de un proyectil que ya ha golpeado y puede fallar el siguiente golpe (Penetración, Bifurcación). */
private const val GHOST_ALPHA = 0.5f

/**
 * Estela de Lenguas de fuego o Marea ([s], recorrido [p]): trozos (fila de estela de su hoja) repartidos a
 * lo largo del camino de la cola a la cabeza, más pequeños y transparentes hacia la cola; todo con la opacidad [fade].
 */
private fun DrawScope.drawTrail(s: DuelShot, p: ShortPath, image: ImageBitmap, scale: Float, fade: Float) {
    val frame = ParticleSheet.frameOf(image)
    val points = p.trailPoints()
    if (points.size < 2) return
    val lengths = points.zipWithNext().map { (a, b) -> hypot(b.first - a.first, b.second - a.second) }
    val total = lengths.sum()
    if (total <= 0.0) return
    // Trozos muy juntos (un cuarto de su lado): se funden en una estela continua.
    val gap = ParticleSheet.SIZE * s.sizeFactor * s.skill.hitSize * 0.25
    val col0 = floor(s.age / 0.07).toInt()
    var d = 0.0
    var segment = 0
    var before = 0.0
    var i = 0
    while (d < total) {
        while (segment < lengths.size - 1 && before + lengths[segment] < d) {
            before += lengths[segment]
            segment++
        }
        val k = ((d - before) / lengths[segment].coerceAtLeast(1e-9)).coerceIn(0.0, 1.0)
        val (ax, ay) = points[segment]
        val (bx, by) = points[segment + 1]
        val along = (d / total).toFloat()
        val size = ParticleSheet.SIZE * (s.sizeFactor * s.skill.hitSize).toFloat() * (0.55f + 0.5f * along) * scale
        val at = Offset(((ax + (bx - ax) * k) * scale).toFloat(), ((ay + (by - ay) * k) * scale).toFloat())
        drawSpriteFrame(
            image, frame, (col0 + i) % ParticleSheet.COLUMNS, ParticleSheet.TRAIL_ROW,
            at - Offset(size / 2, size / 2), size, alpha = (0.35f + 0.65f * along) * fade, filterQuality = FilterQuality.Medium,
        )
        d += gap
        i++
    }
}

/** Cuánto más grande se dibuja el rayo de rebote de un anillo que un proyectil normal. */
private const val REBOUND_DRAWN_LARGER = 2.3f

// Por el tamaño de la habilidad (PetSkillEntity.hitSize: crece igual que su zona de golpe).
private fun drawnLarger(skill: PetSkillEntity?): Float = (skill?.hitSize ?: 1.0).toFloat() * when (skill?.special) {
    is GaleSkill -> 1.7f
    NightmareSkill -> 1.5f
    // Arenal: una nube de arena, mucho más grande que su zona de golpe (la de un proyectil normal).
    is SandSkill -> 2.6f
    else -> 1f
}

/**
 * Lanza de luz, fase de láser (canaliza): tramos de su fila de canalización de su dueño al borde,
 * hacia donde apunta ahora. Se enciende poco a poco (más opaca y algo más ancha según se acerca el
 * disparo) y parpadea al final. Si ya ha absorbido algo, es la estela arcoíris (fila de estela), más fina.
 */
private fun DrawScope.drawAimLaser(game: DuelGame, l: DuelAimLaser, sprites: DuelSprites, scale: Float) {
    val image = sprites.sheetOf(l.skill) ?: return
    val owner = game.flyer(l.owner)
    val from = Offset(owner.x.toFloat() * scale, owner.y.toFloat() * scale)
    val dir = Offset(cos(l.angle).toFloat(), sin(l.angle).toFloat())
    // Hasta fuera de la pantalla (lo recorta el lienzo).
    val to = from + dir * (size.width + size.height)
    val u = (1 - l.left / l.seconds).toFloat().coerceIn(0f, 1f)
    val blink = if (u > 0.8f && floor(game.time / 0.05).toInt() % 2 == 0) 0.6f else 1f
    val row = if (l.charged) ParticleSheet.TRAIL_ROW else ParticleSheet.CHANNEL_ROW
    val thick = (if (l.charged) 7f + 6f * u else 9f + 9f * u) * scale
    drawRowTiled(image, row, from, to, thick * 2.5f, (0.6f + 0.4f * u) * blink, floor(game.time / 0.06).toInt())
}

/**
 * Lanza de luz, rayo arcoíris: la estela (tramos de su fila de estela) se diluye poco a poco hacia
 * atrás: opaca junto a la cabeza y transparente a DuelBalance.LIGHT_BEAM_TRAIL_BIRDS pájaros de ella (o
 * donde salió, o el último rebote, si está más cerca). En la cabeza, la fila 0 de su hoja. Cuando la
 * cabeza sale de la pantalla, lo que queda de la estela se apaga (DuelBalance.LIGHT_BEAM_FADE_SECONDS).
 */
private fun DrawScope.drawBeam(game: DuelGame, s: DuelShot, image: ImageBitmap, scale: Float) {
    val fade = if (s.fadeLeft >= 0.0) (s.fadeLeft / DuelBalance.LIGHT_BEAM_FADE_SECONDS).toFloat().coerceIn(0f, 1f) else 1f
    val start = Offset(s.trailX.toFloat() * scale, s.trailY.toFloat() * scale)
    val head = Offset(s.x.toFloat() * scale, s.y.toFloat() * scale)
    val maxLength = (game.birdSize * DuelBalance.LIGHT_BEAM_TRAIL_BIRDS).toFloat() * scale
    val width = (game.birdSize * 0.55 * s.hitSizeFactor).toFloat() * scale
    drawFadingTrail(image, head, start, maxLength, width, floor(game.time / 0.06).toInt(), fade, pieces = 14)
    if (s.fadeLeft >= 0.0) return
    val headSize = ParticleSheet.SIZE * 1.2f * s.hitSizeFactor.toFloat() * scale
    val col = floor(s.age / 0.06).toInt()
    drawRowFrame(image, ParticleSheet.PROJECTILE_ROW, col, head, headSize, (s.angle * 180 / PI).toFloat())
}

/** Opacidad del hechizo de [f]: se desvanece en su último 0,3 s. */
private fun charmFade(f: DuelFlyer): Float = (f.charmLeft / 0.3).toFloat().coerceIn(0f, 1f)

/**
 * Encanto carmesí: un hilo (tramos de la fila de estela de su hoja) que ondula entre el hechizado [f]
 * y quien lo hechizó, y corazoncitos alados (la fila 0 de su hoja, en pequeño) que viajan por él
 * hacia el que lo atrae.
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
    val steps = 32
    val points = (0..steps).map { i ->
        val u = i.toFloat() / steps
        // Ondula más en el centro y nada en los extremos; la onda corre hacia quien atrae.
        val wave = sin((u * 3f - game.time.toFloat() * 2.2f) * 2f * PI.toFloat()) * amplitude * sin(u * PI.toFloat())
        from + (to - from) * u + normal * wave
    }
    val image = sprites.sheetOf(f.charmSkill) ?: return
    drawRowPath(image, ParticleSheet.TRAIL_ROW, points, floor(game.time / 0.07).toInt(), { 10f * scale }, { alpha })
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

private val ShockTint = Color(0x99E2C8FF)
private val FrozenTint = Color(0x8CA8DCFF)
private val StoneTint = Color(0xCC8A8178)

/** Círculo del Vampirismo. */
private val VampirismRing = Color(0xFFD32F2F)

/** Barras de vida bajo cada pájaro: fondo, la tuya y la del rival. */
private val HealthBack = Color(0xCC1A120C)
/** Las capas que le quedan a un señuelo (bolitas o barra, ver drawDecoyLayers). */
private val DecoyLayer = Color(0xFFFFD24A)
private val PlayerHealth = Color(0xFF5DBB46)
private val RivalHealth = Color(0xFFE0533F)

/** La flecha de la mascota seleccionada (el mismo amarillo que en el bioma). */
private val SelectedArrow = Color(0xFFFFE066)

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
        val r = (game.birdSize * DuelBalance.METEOR_BLAST_FRACTION * m.size).toFloat() * scale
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
        sprite(p.skill, center, (game.birdSize * DuelBalance.PURGATORY_RADIUS_FRACTION * 2.4 * p.size).toFloat() * scale, p.age, 0.08, alpha = fade)
    }

    for (l in game.chainLines) {
        val image = sprites.sheetOf(l.skill) ?: continue
        val alpha = (1 - l.age / l.life).toFloat().coerceIn(0f, 1f)
        val from = Offset(l.x1.toFloat() * scale, l.y1.toFloat() * scale)
        val to = Offset(l.x2.toFloat() * scale, l.y2.toFloat() * scale)
        drawRowTiled(image, ParticleSheet.TRAIL_ROW, from, to, 40f * scale * l.size.toFloat(), alpha, floor(game.time / 0.05).toInt() + l.hashCode())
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
        sprite(b.skill, center, ParticleSheet.SIZE * orbitSize * b.size.toFloat() * scale, game.time, 0.07, degrees = degrees)
    }
}

/** Ángulo de caída de un meteorito (la distancia está en DuelBalance.METEOR_FALL_DISTANCE). */
private val METEOR_FALL_DEGREES = (atan2(0.9, 0.45) * 180 / PI).toFloat()

private val ShadowTint = Color(0xE6180C24)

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
    // Fogonazo en la cabeza (fila especial).
    drawRowFrame(image, ParticleSheet.SPECIAL_ROW, flicker, head, thick * 1.1f)
}

/** Lo que va por debajo de los pájaros: las zonas de fuego y las auras. */
private fun DrawScope.drawZonesAndAuras(game: DuelGame, sprites: DuelSprites, scale: Float) {
    for (z in game.zones) drawZone(z, sprites, scale)
    for (m in game.mists) drawMist(m, game, sprites, scale)
    for (z in game.fireZones) drawFireZone(z, game, sprites, scale)
    for (f in game.flyers) drawAura(game, f, sprites, scale)
}

/**
 * Una Bruma (mejora de Bruma): su hoja en bucle, algo más grande que el círculo que frena (la niebla
 * se difumina por el borde), con su propia fase para que varias juntas no laten a la vez. Aparece en
 * medio segundo y ya no se va.
 */
private fun DrawScope.drawMist(m: DuelMist, game: DuelGame, sprites: DuelSprites, scale: Float) {
    val image = sprites.upgrades[if (m.dark) "dark_mist" else "mist"] ?: return
    val size = (game.mistRadius * 2 * 1.3).toFloat() * scale
    val center = Offset(m.x.toFloat() * scale, m.y.toFloat() * scale)
    val phase = ((m.x + m.y) * 0.01).toInt()
    val col = (floor(game.time / 0.2).toInt() + phase).mod(ParticleSheet.COLUMNS)
    drawSpriteFrame(
        image, ParticleSheet.frameOf(image), col, 0, center - Offset(size / 2, size / 2), size,
        alpha = (m.age / 0.5).toFloat().coerceIn(0f, 1f) * 0.85f, filterQuality = FilterQuality.Medium,
    )
}

/**
 * Zona de la Réplica de una activa 5, del círculo en el que actúa, por debajo de los pájaros: la fila
 * especial de la hoja de su habilidad (una nube de sangre, un suelo iluminado, uno con chispas que
 * saltan o uno que arde), con el círculo a 0,8 del borde del frame. Aparece en medio segundo y ya no se va.
 */
private fun DrawScope.drawZone(z: DuelZone, sprites: DuelSprites, scale: Float) {
    // Las Brumas van aparte ([drawMist]).
    if (z.kind == ZoneKind.mist) return
    val image = sprites.sheetOf(z.skill) ?: return
    val at = Offset(z.x.toFloat() * scale, z.y.toFloat() * scale)
    val r = z.radius.toFloat() * scale
    drawRowFrame(image, ParticleSheet.SPECIAL_ROW, floor(z.age / 0.12).toInt(), at, r * 2f / 0.8f, alpha = (z.age / 0.5).toFloat().coerceIn(0f, 1f))
}

/**
 * Marcar: sobre el enemigo marcado, una mira que gira y se cierra, con el arco dorado
 * de lo que falta para que vuelva a caer.
 */
private fun DrawScope.drawMark(m: DuelMark, game: DuelGame, scale: Float) {
    val at = Offset(m.target.x.toFloat() * scale, m.target.y.toFloat() * scale)
    val left = (m.left / SkillUpgrades.MARK_SECONDS).toFloat().coerceIn(0f, 1f)
    val r = (game.birdSize * (0.3 + 0.14 * left)).toFloat() * scale
    val box = androidx.compose.ui.geometry.Size(r * 2, r * 2)
    val corner = at - Offset(r, r)
    drawCircle(Color(0xFF1C110A).copy(alpha = 0.55f), r, at, style = Stroke(5f * scale))
    drawArc(Color(0xFFFFC94A), -90f, 360f * left, false, corner, box, style = Stroke(3f * scale, cap = StrokeCap.Round))
    rotate((game.time * 120 % 360).toFloat(), pivot = at) {
        for (i in 0 until 4) rotate(i * 90f, pivot = at) {
            drawLine(Color(0xFF1C110A).copy(alpha = 0.7f), at + Offset(r * 0.72f, 0f), at + Offset(r * 1.28f, 0f), 5f * scale, StrokeCap.Round)
            drawLine(Color.White, at + Offset(r * 0.75f, 0f), at + Offset(r * 1.25f, 0f), 2.4f * scale, StrokeCap.Round)
        }
    }
}

/**
 * Zona de fuego del Láser de calor: la fila especial de su hoja (un resplandor con llamas), del tamaño
 * del círculo que quema (a 0,8 del borde del frame). Aparece y se apaga en medio segundo.
 */
private fun DrawScope.drawFireZone(z: DuelFireZone, game: DuelGame, sprites: DuelSprites, scale: Float) {
    val rules = z.skill.special as? HeatLaserSkill ?: return
    val image = sprites.sheetOf(z.skill) ?: return
    val center = Offset(z.x.toFloat() * scale, z.y.toFloat() * scale)
    val radius = (game.birdSize * rules.radiusFraction).toFloat() * scale
    val fade = min(min(1.0, z.age / 0.5), min(1.0, z.left / 0.5)).toFloat().coerceIn(0f, 1f)
    drawRowFrame(image, ParticleSheet.SPECIAL_ROW, floor(z.age / 0.08).toInt(), center, radius * 2f / 0.8f, alpha = fade)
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
        val r = (game.birdSize * rules.radiusFraction * t.size).toFloat() * scale
        // Aparece y se desvanece en medio segundo.
        val fade = min(min(1.0, t.age / 0.5), min(1.0, (t.life - t.age) / 0.5)).toFloat().coerceIn(0f, 1f)
        // El aro de hasta dónde atrae y, en el centro, el embudo (fila 0 de su hoja).
        drawCircle(Color.White.copy(alpha = 0.12f * fade), r, at)
        drawCircle(Color.White.copy(alpha = 0.45f * fade), r, at, style = Stroke(2.5f * scale))
        drawOwnSheet(sprites, t.skill, at, r * 1.3f, t.age, 0.06, fade)
    }
}

/**
 * Golpes en área. Antes de caer: el aro de lo que alcanzarán, cerrándose, y su carga (fila 0 de su
 * hoja: un anillo con el centro libre, a 0,8 del borde del frame) del tamaño de ese aro, para que
 * se vea alrededor del rival y se cierre con él; la Torre de fuego levanta además una columna de
 * fuego en el centro y la Tormenta eléctrica deja caer un rayo del cielo. Entre el primer golpe y
 * el segundo: la réplica (fuego y electricidad) se anuncia con un aro de la mitad que se cierra, y
 * el Anillo de hielo (agua) se queda en la zona hasta su segundo golpe. El Círculo de runas (tierra)
 * sigue en pie, con sus piedras, mientras no deja pasar.
 */
private fun DrawScope.drawBlasts(game: DuelGame, sprites: DuelSprites, scale: Float) {
    for (b in game.blasts) {
        val element = b.skill.element
        // La oscuridad puede salir más grande (DuelBlast.size).
        val r = (game.birdSize * DuelBalance.AREA_RADIUS_FRACTION * b.size).toFloat() * scale
        val at = Offset(b.x.toFloat() * scale, b.y.toFloat() * scale)
        if (b.isButterflies) {
            drawButterflies(b, sprites, at, r, scale)
            continue
        }
        if (b.hits == 0) {
            val delay = DuelBalance.areaDelaySeconds(element)
            val u = if (delay <= 0.0) 1f else (b.age / delay).toFloat().coerceIn(0f, 1f)
            val ring = r * (1.25f - 0.25f * u)
            drawCircle(Color.Black.copy(alpha = 0.1f + 0.15f * u), r, at)
            drawCircle(Color.White.copy(alpha = 0.2f + 0.3f * u), ring, at, style = Stroke(2f * scale))
            drawOwnSheet(sprites, b.skill, at, ring * 2f / 0.8f, b.age, 0.07, 0.55f + 0.45f * u)
            if (b.skill.range == SkillRange.area && element in CHANNEL_AREAS) drawAreaChannel(sprites, b, at, r, u)
            continue
        }
        if (b.isRunes) {
            // Las piedras, en pie: laten sus runas y se hunden en el último instante.
            val left = DuelBalance.RUNE_CIRCLE_SECONDS - (b.age - b.firstHitAge)
            val fade = (left / 0.25).toFloat().coerceIn(0f, 1f)
            drawCircle(Color(0xFF3A2E22).copy(alpha = 0.22f * fade), r, at)
            drawCircle(Color(0xFFFFC46A).copy(alpha = (0.3f + 0.12f * sin(b.age * 7).toFloat()) * fade), r, at, style = Stroke(2f * scale))
            drawOwnSheet(sprites, b.skill, at, r * 2f / 0.8f, b.age, 0.1, fade)
            continue
        }
        val second = DuelBalance.areaSecondHitSeconds(element) ?: continue
        val u = ((b.age - b.firstHitAge) / second).toFloat().coerceIn(0f, 1f)
        if (element == PetElement.water) {
            // El anillo de hielo se queda: late suave y brilla más justo antes del segundo golpe.
            val pulse = 0.85f + 0.15f * sin(b.age * 6).toFloat()
            drawCircle(Color(0xFFBFE8FF).copy(alpha = 0.12f + 0.1f * u), r, at)
            drawCircle(Color.White.copy(alpha = (0.3f + 0.4f * u) * pulse), r, at, style = Stroke(2.5f * scale))
            drawOwnSheet(sprites, b.skill, at, r * 2f / 0.8f, b.age, 0.07, 0.75f + 0.25f * u)
        } else {
            // La réplica: un aro de la mitad que se cierra.
            val small = r * DuelBalance.areaSecondHitRadius(element).toFloat()
            val ring = small * (1.4f - 0.4f * u)
            drawCircle(Color.Black.copy(alpha = 0.12f + 0.18f * u), small, at)
            drawCircle(Color.White.copy(alpha = 0.25f + 0.4f * u), ring, at, style = Stroke(2.5f * scale))
            drawOwnSheet(sprites, b.skill, at, ring * 2f / 0.8f, b.age, 0.07, 0.6f + 0.4f * u)
            if (element in CHANNEL_AREAS) drawAreaChannel(sprites, b, at, small, u)
        }
    }
}

/**
 * Mariposas (aire): el remolino (fila 0 de su hoja), del tamaño del círculo que golpea ([r]), girando mientras dura.
 * Aparece enseguida, se hincha un poco con cada golpe y al final se dispersan (fila 1, el impacto).
 */
private fun DrawScope.drawButterflies(b: DuelBlast, sprites: DuelSprites, at: Offset, r: Float, scale: Float) {
    val appear = (b.age / 0.15).toFloat().coerceIn(0.4f, 1f)
    val sinceHit = (b.age % DuelBalance.BUTTERFLY_TICK_SECONDS / DuelBalance.BUTTERFLY_TICK_SECONDS).toFloat()
    val beat = (1f - sinceHit) * (1f - sinceHit)
    drawCircle(Color(0xFFC8FAE1).copy(alpha = 0.1f + 0.1f * beat), r, at)
    drawCircle(Color.White.copy(alpha = 0.2f + 0.35f * beat), r, at, style = Stroke(2f * scale))
    rotate((b.age * 90.0 % 360.0).toFloat(), pivot = at) {
        drawOwnSheet(sprites, b.skill, at, r * 2.2f * (0.7f + 0.3f * appear) * (1f + 0.06f * beat), b.age, 0.07, appear)
    }
}

/** Las áreas que canalizan antes de estallar (fila de canalización): la Torre de fuego y la Tormenta eléctrica. */
private val CHANNEL_AREAS = setOf(PetElement.fire, PetElement.electric)

/**
 * Torre de fuego y Tormenta eléctrica antes de estallar (o de su réplica): la fila de canalización de
 * su hoja, apoyada en el centro ([at]) mientras se cierra el aro de radio [r] ([u]: 0 → 1). El fuego,
 * una columna de llamas que crece desde el suelo; la electricidad, un rayo que cae deprisa del cielo.
 */
private fun DrawScope.drawAreaChannel(sprites: DuelSprites, b: DuelBlast, at: Offset, r: Float, u: Float) {
    val image = sprites.sheetOf(b.skill) ?: return
    val col = floor(b.age / 0.06).toInt()
    if (b.skill.element == PetElement.fire) {
        // La llama ocupa 0,8 del alto del frame y su base está a 0,86: esa base queda en el centro del área.
        val height = r * 2.3f * (1f - (1f - u) * (1f - u)) / 0.8f
        val width = r * 1.25f
        drawRowRect(image, ParticleSheet.CHANNEL_ROW, col, Offset(at.x - width / 2, at.y - height * 0.86f), Size(width, height))
    } else {
        // Cae deprisa: llega al centro al 85 % de la espera y allí se queda, crepitando.
        val fall = (u / 0.85f).coerceAtMost(1f)
        val startY = max(0f, at.y - r * 4f)
        val tipY = startY + (at.y - startY) * fall
        // La punta del rayo está a 0,89 del alto del frame.
        drawRowRect(image, ParticleSheet.CHANNEL_ROW, col, Offset(at.x - r * 0.45f, startY), Size(r * 0.9f, (tipY - startY) / 0.89f))
    }
}

/** Número pseudoaleatorio estable en [0, 1) para [n] (formas que cambian a saltos, sin Random). */
private fun hash01(n: Int): Float {
    var x = n * 374761393 + 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}

/**
 * Conos (activas de nivel 4): cada elemento se dibuja a su manera (ConeSpecial), todo con su hoja
 * (fila 0: su partícula; fila 1: el impacto; los tramos de rayo, viento, sombra o arañazo, la
 * estela; los avisos y estallidos, sus filas).
 */
private fun DrawScope.drawCones(game: DuelGame, sprites: DuelSprites, scale: Float) {
    for (c in game.cones) {
        val image = sprites.sheetOf(c.skill) ?: continue
        val (ox, oy) = game.coneOrigin(c)
        val origin = Offset(ox.toFloat() * scale, oy.toFloat() * scale)
        val full = game.coneFullLength(c).toFloat() * scale
        val seconds = game.coneSeconds(c)
        // Se desvanece en su último 0,2 s.
        val fade = ((seconds - c.age) / 0.2).toFloat().coerceIn(0f, 1f)
        val cone = ConeDraw(c, image, origin, full, fade, scale)
        when (val rules = c.skill.special) {
            is FrontConeSkill -> if (c.skill.element == PetElement.water) drawSnowCone(game, cone, rules) else drawDeflagration(game, cone, rules)
            is StormConeSkill -> drawStormCone(game, cone, rules)
            is InfinityWindSkill -> drawInfinity(game, cone, rules)
            is PelletConeSkill -> drawPellets(game, cone, rules)
            is SolarBurstSkill -> drawSolarBurst(game, cone, rules)
            is ShadowTendrilsSkill -> drawTendrils(game, cone, rules)
            is FangsConeSkill -> drawFangs(cone, rules)
            else -> Unit
        }
    }
}

/** Lo común para dibujar un cono: el cono [c], su hoja [image], su pico [origin] y su largo entero [full] (px). */
private class ConeDraw(val c: DuelCone, val image: ImageBitmap, val origin: Offset, val full: Float, val fade: Float, val scale: Float) {
    val frame = ParticleSheet.frameOf(image)
    val half = DuelBalance.CONE_HALF_ANGLE

    /** Punto a [d] px del pico en el ángulo [a] (radianes, absoluto). */
    fun at(a: Double, d: Float) = Offset(origin.x + d * cos(a).toFloat(), origin.y + d * sin(a).toFloat())
}

/** Un frame de la hoja del cono, centrado en [center], de lado [size] px y girado [degrees]. */
private fun DrawScope.coneSprite(k: ConeDraw, col: Int, row: Int, center: Offset, size: Float, degrees: Float, alpha: Float) {
    if (alpha <= 0f || size <= 1f) return
    rotate(degrees, pivot = center) {
        drawSpriteFrame(
            k.image, k.frame, col.mod(ParticleSheet.COLUMNS), row, center - Offset(size / 2, size / 2), size,
            alpha = alpha.coerceIn(0f, 1f), filterQuality = FilterQuality.Medium,
        )
    }
}

/** Un valor fijo al azar (0..1) para la partícula [i] del cono (siempre el mismo en cada frame). */
private fun coneNoise(i: Int, salt: Int): Float = ((sin(i * 12.9898 + salt * 78.233) * 43758.5453) % 1.0).let { abs(it) }.toFloat()

/** Punto a [x] px a lo largo del eje del cono [k] y [y] px de lado (positivo: a la derecha de la dirección). */
private fun ConeDraw.local(x: Float, y: Float): Offset {
    val dx = cos(c.angle).toFloat()
    val dy = sin(c.angle).toFloat()
    return Offset(origin.x + dx * x - dy * y, origin.y + dy * x + dx * y)
}

/** El arco del cono a [d] px del pico (de lado a lado de la abertura). */
private fun ConeDraw.arc(d: Float, spread: Double = half): Path = Path().apply {
    for (i in 0..20) {
        val p = at(c.angle - spread + 2 * spread * i / 20, d)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
}

/** Puntos del arco del cono a [d] px del pico (de lado a lado de la abertura, [n] tramos). */
private fun ConeDraw.arcPoints(d: Float, n: Int = 12, spread: Double = half): List<Offset> =
    (0..n).map { i -> at(c.angle - spread + 2 * spread * i / n, d) }

/**
 * Nevada: una ventisca de copos nítidos que avanza abriéndose por el cono, cada vez más rala y
 * pequeña, con puñados de granos de nieve (fila de estela). Detrás del frente la nieve se queda
 * cayendo despacio mientras la escarcha (fila especial) va cubriendo los bordes del cono hasta que
 * estalla el frío ([drawFrostBurst]).
 */
private fun DrawScope.drawSnowCone(game: DuelGame, k: ConeDraw, rules: FrontConeSkill) {
    val front = game.coneLength(k.c).toFloat() * k.scale
    val band = game.coneBand().toFloat() * k.scale
    val u = front / k.full
    val moving = k.c.age < rules.frontSeconds
    val burstAt = rules.frostBurstAt
    // Hasta el estallido la nieve no se va; luego se desvanece con él.
    val linger = if (burstAt != null) {
        ((k.c.age - burstAt) / (rules.burstSeconds * 0.5)).toFloat().coerceIn(0f, 1f)
    } else {
        ((k.c.age - rules.frontSeconds) / rules.lingerSeconds.coerceAtLeast(1e-6)).toFloat().coerceIn(0f, 1f)
    }
    if (burstAt != null) drawFrostBurst(k, rules, burstAt)
    val flake = ParticleSheet.SIZE * k.scale
    // La nieve que se queda: copos repartidos por lo recorrido que caen despacio, girando.
    for (i in 0 until 26) {
        val d = k.full * (0.12f + 0.88f * coneNoise(i, 11))
        if (d > front - band * 0.6f) continue
        val a = k.c.angle + (coneNoise(i, 12) * 2 - 1) * k.half * 0.95
        val since = (k.c.age - rules.frontSeconds * d / k.full).toFloat().coerceAtLeast(0f)
        val fall = Offset(sin(since * 2.2f + i).toFloat() * 6f * k.scale, since * 26f * k.scale)
        val alpha = (0.85f - 0.5f * d / k.full) * (1f - linger) * k.fade
        val size = flake * (0.55f - 0.2f * d / k.full)
        coneSprite(k, i, ParticleSheet.PROJECTILE_ROW, k.at(a, d) + fall, size, since * 60f + i * 25f, alpha)
    }
    if (!moving) return
    // El frente: copos que avanzan en remolino, más ralos y pequeños al final, y granos de nieve.
    for (i in 0 until 44) {
        if (coneNoise(i, 13) < u * 0.45f) continue
        val lag = band * 1.3f * coneNoise(i, 14)
        val d = front - lag
        if (d <= 0f) continue
        val sway = sin(k.c.age * 7 + i * 1.7).toFloat() * 0.08f
        val a = k.c.angle + ((coneNoise(i, 15) * 2 - 1) * 0.95f + sway) * k.half
        val size = flake * (0.95f - 0.4f * u) * (0.7f + 0.5f * coneNoise(i, 16))
        val alpha = (1f - 0.55f * u) * (1f - 0.5f * lag / (band * 1.3f)) * k.fade
        coneSprite(k, i, ParticleSheet.PROJECTILE_ROW, k.at(a, d), size, (k.c.age * (120 + 80 * coneNoise(i, 17))).toFloat() + i * 37f, alpha)
    }
    // Puñados de granos de nieve por la franja.
    for (i in 0 until 10) {
        val d = front - band * 1.6f * coneNoise(i, 18)
        if (d <= 0f) continue
        val a = k.c.angle + (coneNoise(i, 19) * 2 - 1) * k.half
        coneSprite(k, i + (k.c.age / 0.1).toInt(), ParticleSheet.TRAIL_ROW, k.at(a, d), flake * (0.8f + 0.4f * coneNoise(i, 20)), i * 47f, (0.9f - 0.6f * u) * k.fade)
    }
}

/**
 * El estallido de frío de la Nevada, sin bordes marcados (no debe verse un cono exacto): antes,
 * motas de escarcha (fila especial) que se van juntando por la zona y parpadean cada vez más; al
 * estallar, nubes heladas con esquirlas (fila de estallido) que se encienden desde el pico hacia
 * fuera, y copos grandes (fila del impacto) que se abren.
 */
private fun DrawScope.drawFrostBurst(k: ConeDraw, rules: FrontConeSkill, burstAt: Double) {
    val flake = ParticleSheet.SIZE * k.scale
    // Un punto al azar de la zona (algo más allá de la abertura y del largo, para que no se vea el borde).
    fun spot(i: Int, salt: Int): Offset {
        val d = k.full * (0.15f + 0.95f * coneNoise(i, salt))
        val a = k.c.angle + (coneNoise(i, salt + 1) * 2 - 1) * k.half * 1.15
        return k.at(a, d)
    }
    if (k.c.age < burstAt) {
        // Aviso: desde que el frente llega al final, la escarcha se va juntando.
        val w = ((k.c.age - rules.frontSeconds) / (burstAt - rules.frontSeconds)).toFloat().coerceIn(0f, 1f)
        if (w <= 0f) return
        for (i in 0 until 22) {
            if (coneNoise(i, 40) > w * 1.1f) continue
            val at = spot(i, 41)
            val flicker = 0.6f + 0.4f * sin(k.c.age * (12 + 30 * w) + i * 1.3).toFloat()
            val alpha = w * flicker * k.fade
            val r = (18f + 26f * coneNoise(i, 43)) * k.scale * (0.6f + 0.4f * w)
            coneSprite(k, i + (k.c.age / 0.1).toInt(), ParticleSheet.SPECIAL_ROW, at, r * 2.4f, 0f, alpha)
            if (i % 2 == 0) coneSprite(k, i, ParticleSheet.PROJECTILE_ROW, at, flake * (0.25f + 0.25f * w), i * 40f + k.c.age.toFloat() * 30f, alpha * 0.9f)
        }
        return
    }
    val t = ((k.c.age - burstAt) / rules.burstSeconds).toFloat().coerceIn(0f, 1f)
    // Nubes heladas con esquirlas (fila de estallido) que se encienden de dentro afuera (según su distancia al pico).
    for (i in 0 until 12) {
        val at = spot(i, 50)
        val reach = ((at - k.origin).getDistance() / k.full).coerceIn(0f, 1.1f)
        val local = ((t - reach * 0.3f) / 0.7f).coerceIn(0f, 1f)
        if (local <= 0f || local >= 1f) continue
        val r = (30f + 40f * coneNoise(i, 52)) * k.scale
        coneSprite(k, onceFrame(local.toDouble()), ParticleSheet.BURST_ROW, at, r * 2.6f, i * 30f, k.fade)
    }
    val alpha = (1f - t) * k.fade
    // Copos grandes que se abren (la hoja: fila del impacto).
    for (i in 0 until 7) {
        val at = spot(i, 35)
        val reach = ((at - k.origin).getDistance() / k.full)
        if (reach > t / 0.35f) continue
        val frame = (t * ParticleSheet.COLUMNS).toInt()
        coneSprite(k, frame, ParticleSheet.IMPACT_ROW, at, flake * (1.0f + 0.5f * coneNoise(i, 37)), i * 50f, alpha)
    }
}

/**
 * Deflagración: un frente de llamas (fila 0, con su resplandor y sus brasas) que avanza como una
 * alfombra por el cono, y el humo (fila de estela) que sube detrás.
 */
private fun DrawScope.drawDeflagration(game: DuelGame, k: ConeDraw, rules: FrontConeSkill) {
    val front = game.coneLength(k.c).toFloat() * k.scale
    val band = game.coneBand().toFloat() * k.scale
    val done = ((k.c.age - rules.frontSeconds) / rules.lingerSeconds.coerceAtLeast(1e-6)).toFloat().coerceIn(0f, 1f)
    val col0 = floor(k.c.age / 0.07).toInt()
    // Humo: bocanadas que nacen al pasar el frente y suben creciendo y desvaneciéndose.
    for (i in 0 until 18) {
        val d = k.full * (0.08f + 0.9f * coneNoise(i, 3))
        if (d > front - band * 0.5f) continue
        val since = (k.c.age - rules.frontSeconds * d / k.full).toFloat().coerceAtLeast(0f)
        val life = (since / 1.0f).coerceIn(0f, 1f)
        val a = k.c.angle + (coneNoise(i, 4) * 2 - 1) * k.half * 0.9
        val rise = Offset(sin(since * 3 + i).toFloat() * 5f * k.scale, -since * 45f * k.scale)
        val size = ParticleSheet.SIZE * k.scale * (1.0f + 1.4f * life) * (0.8f + 0.4f * coneNoise(i, 5))
        coneSprite(k, col0 + i, ParticleSheet.TRAIL_ROW, k.at(a, d) + rise, size, 0f, 0.9f * (1f - life) * k.fade)
    }
    if (front <= 1f) return
    val flameAlpha = (1f - done) * k.fade
    val grow = 0.8f + 0.5f * (front / k.full)
    // Una fila de llamas pequeñas algo detrás y la principal en el frente, cada una con su parpadeo.
    for (row in 0..1) {
        val n = if (row == 0) 6 else 9
        val d = if (row == 0) front - band * 0.45f else front
        if (d <= 0f) continue
        for (i in 0 until n) {
            val a = k.c.angle - k.half + 2 * k.half * (i + 0.5 + 0.3 * (coneNoise(i + row * 20, 6) - 0.5)) / n
            val flicker = 0.85f + 0.25f * sin(k.c.age * 18 + i * 2.3).toFloat()
            val size = ParticleSheet.SIZE * k.scale * grow * flicker * (if (row == 0) 1.4f else 2.0f) * (1f - 0.6f * done)
            coneSprite(k, col0 + i + row * 3, ParticleSheet.PROJECTILE_ROW, k.at(a, d), size, (a * 180 / PI).toFloat() + 90f, flameAlpha * (if (row == 0) 0.7f else 1f))
        }
    }
}

/**
 * Tormenta en abanico: rayos quebrados y ramificados (tramos de su fila de estela) que nacen del pico
 * y avanzan restallando por el abanico; en su punta, chispazos y un arco eléctrico que los une. Al
 * llegar al final siguen restallando cada vez más tenues.
 */
private fun DrawScope.drawStormCone(game: DuelGame, k: ConeDraw, rules: StormConeSkill) {
    val front = game.coneLength(k.c).toFloat() * k.scale
    val after = ((k.c.age - rules.travelSeconds) / (rules.seconds - rules.travelSeconds)).toFloat().coerceIn(0f, 1f)
    val alpha = k.fade * (1f - 0.5f * after)
    val tick = floor(k.c.age / 0.05).toInt()
    val ends = mutableListOf<Offset>()
    for (b in 0 until 6) {
        val rnd = Random(tick * 101 + b * 7 + 1)
        val a = k.c.angle + ((b + 0.5) / 6 * 2 - 1) * k.half + (rnd.nextDouble() - 0.5) * 0.12
        val end = front * (0.88f + 0.12f * rnd.nextFloat())
        if (end < 4f) continue
        val pts = boltPath(k, a, end, rnd)
        drawBolt(k, pts, tick + b, k.scale, alpha)
        ends += pts.last()
        // Una rama desde un punto del rayo.
        val from = pts[3 + rnd.nextInt(4)]
        val ba = a + (if (rnd.nextBoolean()) 1 else -1) * (0.3 + 0.4 * rnd.nextDouble())
        val bl = end * 0.22f
        val branch = (0..4).map { i ->
            val d = bl * i / 4
            Offset(from.x + d * cos(ba).toFloat(), from.y + d * sin(ba).toFloat()) +
                if (i in 1..3) Offset((rnd.nextFloat() - 0.5f) * 14f * k.scale, (rnd.nextFloat() - 0.5f) * 14f * k.scale) else Offset.Zero
        }
        drawBolt(k, branch, tick + b + 3, k.scale * 0.6f, alpha * 0.8f)
    }
    // El arco que une las puntas, quebrado, y un chispazo en cada punta.
    if (ends.size > 1) {
        val rnd = Random(tick * 31 + 5)
        val arc = buildList {
            for (i in 0 until ends.size - 1) {
                add(ends[i])
                val mid = (ends[i] + ends[i + 1]) / 2f
                add(mid + Offset((rnd.nextFloat() - 0.5f) * 16f * k.scale, (rnd.nextFloat() - 0.5f) * 16f * k.scale))
            }
            add(ends.last())
        }
        drawBolt(k, arc, tick + 5, k.scale * 0.55f, alpha * 0.75f)
    }
    for ((i, p) in ends.withIndex()) coneSprite(k, tick + i, ParticleSheet.PROJECTILE_ROW, p, ParticleSheet.SIZE * k.scale * 0.6f, 0f, alpha)
    coneSprite(k, tick, ParticleSheet.PROJECTILE_ROW, k.origin, ParticleSheet.SIZE * k.scale * 0.9f, 0f, alpha)
}

/** Puntos quebrados de un rayo desde el pico en el ángulo [a] hasta [length] px. */
private fun boltPath(k: ConeDraw, a: Double, length: Float, rnd: Random): List<Offset> {
    val n = 9
    val nx = -sin(a).toFloat()
    val ny = cos(a).toFloat()
    return (0..n).map { i ->
        val p = k.at(a, length * i / n)
        val j = if (i == 0) 0f else (rnd.nextFloat() - 0.5f) * length.coerceAtMost(k.full) * 0.12f
        Offset(p.x + nx * j, p.y + ny * j)
    }
}

/** Un rayo por los puntos [pts]: un tramo de la fila de estela del cono en cada segmento. */
private fun DrawScope.drawBolt(k: ConeDraw, pts: List<Offset>, col0: Int, scale: Float, alpha: Float) =
    drawRowPath(k.image, ParticleSheet.TRAIL_ROW, pts, col0, { 14f * scale }, { alpha })

/**
 * Corriente infinita: una ráfaga de viento recorre el infinito como un proyectil (primero el lóbulo
 * de delante y luego el de detrás). Lleva detrás una estela de corrientes que se afilan (fila de
 * estela) y, en la cabeza, un remolino de aire (fila especial) con hojas girando. El camino que le
 * queda se insinúa muy tenue (un aviso: por código).
 */
private fun DrawScope.drawInfinity(game: DuelGame, k: ConeDraw, rules: InfinityWindSkill) {
    val a = game.coneFullLength(k.c) * rules.lobeFraction
    val cosA = cos(k.c.angle)
    val sinA = sin(k.c.angle)
    fun world(t: Double): Offset {
        val (lx, ly) = game.infinityPoint(a, t)
        return Offset(
            k.origin.x + ((lx * cosA - ly * sinA) * k.scale).toFloat(),
            k.origin.y + ((lx * sinA + ly * cosA) * k.scale).toFloat(),
        )
    }
    val head = game.infinityGustT(k.c, rules)
    val start = -PI / 2
    // El camino que falta, apenas visible.
    val rest = Path().apply {
        val n = 60
        for (i in 0..n) {
            val p = world(head + (start + 2 * PI - head) * i / n)
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
    }
    drawPath(rest, Color.White.copy(alpha = 0.12f * k.fade), style = Stroke(2f * k.scale, cap = StrokeCap.Round))
    val gust = (game.birdSize * rules.gustBirds * k.c.size).toFloat() * k.scale
    // Estela: tres corrientes paralelas que se afilan hacia atrás.
    val tail = min(1.8, head - start)
    for (lane in -1..1) {
        val pts = (0..24).map { i ->
            val t = head - tail * (1 - i / 24.0)
            val p = world(t)
            val q = world(t + 0.01)
            val len = hypot((q.x - p.x).toDouble(), (q.y - p.y).toDouble()).toFloat().coerceAtLeast(1e-3f)
            val nx = -(q.y - p.y) / len
            val ny = (q.x - p.x) / len
            val off = lane * gust * 0.45f * (i / 24f) + sin(k.c.age * 9 + i * 0.6 + lane).toFloat() * 3f * k.scale
            Offset(p.x + nx * off, p.y + ny * off)
        }
        val thick = (if (lane == 0) 18f else 10f) * k.scale
        val lanes = pts.size - 1
        drawRowPath(k.image, ParticleSheet.TRAIL_ROW, pts, floor(k.c.age / 0.08).toInt() + lane, { i -> thick * (0.15f + 0.85f * i / lanes) }, { (if (lane == 0) 0.9f else 0.6f) * k.fade })
    }
    // Cabeza: remolino de aire (fila especial) con hojas en órbita.
    val c0 = world(head)
    val col0 = floor(k.c.age / 0.08).toInt()
    coneSprite(k, col0, ParticleSheet.SPECIAL_ROW, c0, gust * 2.4f, (k.c.age * 600 % 360).toFloat(), k.fade)
    for (i in 0 until 6) {
        val ang = k.c.age * 9 + i * PI / 3
        val r = gust * (0.55f + 0.3f * coneNoise(i, 21))
        val p = c0 + Offset(r * cos(ang).toFloat(), r * sin(ang).toFloat())
        coneSprite(k, col0 + i, ParticleSheet.PROJECTILE_ROW, p, ParticleSheet.SIZE * k.scale * 1.3f, (ang * 180 / PI).toFloat() + 90f, k.fade)
    }
    // Hojas que se quedan rezagadas en la estela.
    for (i in 0 until 5) {
        val t = head - tail * (0.2 + 0.7 * coneNoise(i, 22))
        if (t < start) continue
        coneSprite(k, col0 + i + 3, ParticleSheet.PROJECTILE_ROW, world(t), ParticleSheet.SIZE * k.scale * 1.0f, (k.c.age * 300 + i * 70).toFloat(), 0.8f * k.fade)
    }
}

/**
 * Perdigonada: cada perdigonada sale con una nube de polvo desde donde estaba el pájaro y avanza
 * como un puñado de piedras (una grande delante y dos menores que se abren un poco), girando y con
 * su reguero de polvo (fila de estela); si da a alguien, revienta en grava ahí; si no, cae y se apaga al final.
 */
private fun DrawScope.drawPellets(game: DuelGame, k: ConeDraw, rules: PelletConeSkill) {
    val col0 = floor(k.c.age / 0.05).toInt()
    for ((i, p) in k.c.pellets.withIndex()) {
        val since = k.c.age - p.launchedAt
        val start = Offset(p.originX.toFloat() * k.scale, p.originY.toFloat() * k.scale)
        val dir = Offset(cos(p.angle).toFloat(), sin(p.angle).toFloat())
        val side = Offset(-dir.y, dir.x)
        // La nube de polvo al disparar.
        if (since < 0.3) {
            val muzzle = start + dir * (game.birdSize.toFloat() * 0.3f * k.scale)
            coneSprite(k, (since / 0.3 * 5).toInt(), ParticleSheet.IMPACT_ROW, muzzle, ParticleSheet.SIZE * k.scale * 1.3f, (p.angle * 180 / PI).toFloat(), 0.85f)
        }
        val hit = p.hitAt
        if (hit != null) {
            // Revienta donde dio.
            val frame = ((k.c.age - hit.third) / 0.06).toInt()
            if (frame < ParticleSheet.COLUMNS) {
                coneSprite(k, frame, ParticleSheet.IMPACT_ROW, Offset(hit.first.toFloat() * k.scale, hit.second.toFloat() * k.scale), ParticleSheet.SIZE * k.scale * 1.4f, 0f, 1f)
            }
            continue
        }
        val reach = game.pelletReach(k.c, rules, p).toFloat() * k.scale
        // Al llegar al final, cae y se apaga.
        val gone = ((since - rules.flightSeconds) / 0.25).toFloat().coerceIn(0f, 1f)
        if (gone >= 1f) continue
        val drop = Offset(0f, 30f * k.scale * gone * gone)
        val head = start + dir * reach + drop
        val trail = start + dir * (reach - 90f * k.scale).coerceAtLeast(0f) + drop
        // Su reguero de polvo (fila de estela: de la cola, transparente, a la cabeza).
        drawRowSegment(k.image, ParticleSheet.TRAIL_ROW, col0 + i, trail, head, 26f * k.scale, 1f - gone)
        // Cada perdigonada es distinta: de 2 a 5 piedras más, de tamaños, separaciones y giros al azar
        // (solo se ve: la zona de golpe es la de la línea de la perdigonada).
        val extra = 2 + (coneNoise(i, 60) * 4).toInt().coerceAtMost(3)
        for (j in 0 until extra) {
            val n = i * 7 + j
            val behind = (6f + 34f * coneNoise(n, 61)) * k.scale
            val across = reach * (0.04f + 0.16f * coneNoise(n, 62)) * (if (coneNoise(n, 63) < 0.5f) -1f else 1f)
            val q = head - dir * behind + side * across
            val spin = (200f + 600f * coneNoise(n, 64)) * (if (coneNoise(n, 65) < 0.5f) -1f else 1f)
            val stone = ParticleSheet.SIZE * k.scale * (0.6f + 0.9f * coneNoise(n, 66))
            coneSprite(k, col0 + n, ParticleSheet.PROJECTILE_ROW, q, stone, coneNoise(n, 67) * 360f + k.c.age.toFloat() * spin, 1f - gone)
        }
        val size = ParticleSheet.SIZE * k.scale * (1.5f + 0.8f * coneNoise(i, 5))
        coneSprite(k, col0 + i, ParticleSheet.PROJECTILE_ROW, head, size, coneNoise(i, 68) * 360f + k.c.age.toFloat() * (350f + 300f * coneNoise(i, 69)), 1f - gone)
    }
}

/**
 * Estallido solar: primero, mientras canaliza, el aviso (líneas doradas finas por el abanico, de su
 * fila de canalización, y un sol que crece en el pico) y luego una onda de luz (tramos de su fila de
 * estela a lo largo del frente: la franja blanca y el arcoíris de un prisma detrás) que recorre el
 * cono, con destellos que se encienden a su paso.
 */
private fun DrawScope.drawSolarBurst(game: DuelGame, k: ConeDraw, rules: SolarBurstSkill) {
    val sun = ParticleSheet.SIZE * k.scale
    if (k.c.age < rules.warnSeconds) {
        val u = (k.c.age / rules.warnSeconds).toFloat()
        val col = (k.c.age / 0.06).toInt()
        val thick = 12f * k.scale
        for (i in 0..6) {
            val a = k.c.angle - k.half + 2 * k.half * i / 6
            drawRowTiled(k.image, ParticleSheet.CHANNEL_ROW, k.origin, k.at(a, k.full), thick, 0.2f + 0.7f * u, col + i)
        }
        drawRowPath(k.image, ParticleSheet.CHANNEL_ROW, k.arcPoints(k.full), col, { thick }, { 0.6f * u })
        coneSprite(k, (k.c.age / 0.07).toInt(), ParticleSheet.PROJECTILE_ROW, k.origin, sun * (0.4f + 0.8f * u), (k.c.age * 90).toFloat(), u)
        return
    }
    val front = game.coneLength(k.c).toFloat() * k.scale
    val band = game.coneBand().toFloat() * k.scale
    val after = ((k.c.age - rules.warnSeconds - rules.waveSeconds) / 0.2).toFloat().coerceIn(0f, 1f)
    val alpha = k.fade * (1f - after)
    // La onda: tramos de la fila de estela a lo largo del frente, con lo alto del frame hacia fuera
    // (por delante, la franja blanca; detrás, el arcoíris del prisma).
    if (front > 2f) {
        val pts = k.arcPoints(front - band * 0.55f, 14)
        val thick = band * 1.6f
        for (j in 0 until pts.size - 1) {
            val out = (pts[j] + pts[j + 1]) / 2f - k.origin
            val tangent = pts[j + 1] - pts[j]
            // El tramo se dibuja de [a] a [b]: su parte alta queda a la izquierda de ese sentido, que debe ser hacia fuera.
            val outward = tangent.x * out.y - tangent.y * out.x < 0f
            drawRowSegment(k.image, ParticleSheet.TRAIL_ROW, j, if (outward) pts[j] else pts[j + 1], if (outward) pts[j + 1] else pts[j], thick, alpha)
        }
    }
    // Destellos que se encienden al pasar la onda.
    for (i in 0 until 7) {
        val d = k.full * (0.2f + 0.75f * coneNoise(i, 7))
        if (d > front) continue
        val since = ((front - d) / band).coerceIn(0f, 2f)
        val a = k.c.angle + (coneNoise(i, 6) * 2 - 1) * k.half * 0.85
        coneSprite(k, i + (k.c.age / 0.07).toInt(), ParticleSheet.PROJECTILE_ROW, k.at(a, d), sun * (0.3f + 0.35f * since), 0f, alpha * (1f - since / 2f))
    }
    coneSprite(k, (k.c.age / 0.07).toInt(), ParticleSheet.PROJECTILE_ROW, k.origin, sun * 1.2f, 0f, alpha * (1f - (k.c.age - rules.warnSeconds).toFloat() / rules.waveSeconds.toFloat()).coerceIn(0f, 1f))
}

/** Zarcillos de oscuridad: tentáculos de sombra (tramos de su fila de estela) que serpentean desde el pico y crecen, con su punta. */
private fun DrawScope.drawTendrils(game: DuelGame, k: ConeDraw, rules: ShadowTendrilsSkill) {
    val grown = (k.c.age / rules.growSeconds).coerceIn(0.0, 1.0)
    val col0 = floor(k.c.age / 0.08).toInt()
    for ((ti, t) in k.c.tendrils.withIndex()) {
        val pts = game.tendrilPoints(k.c, t, grown, 24).map { (x, y) -> Offset(x.toFloat() * k.scale, y.toFloat() * k.scale) }
        val base = game.birdSize.toFloat() * 0.16f * k.scale * 2.2f
        drawRowPath(k.image, ParticleSheet.TRAIL_ROW, pts, col0 + ti, { i -> base * (1f - 0.8f * i / (pts.size - 1)) }, { k.fade })
        val tip = pts.last()
        val prev = pts[pts.size - 2]
        val degrees = (atan2((tip.y - prev.y).toDouble(), (tip.x - prev.x).toDouble()) * 180 / PI).toFloat()
        coneSprite(k, col0 + ti, ParticleSheet.PROJECTILE_ROW, tip, ParticleSheet.SIZE * k.scale * 0.7f, degrees, k.fade)
    }
}

/**
 * Fauces: el zarpazo de una rapaz. Mientras canaliza, una bruma carmesí (fila de canalización) crece
 * en el cono y tres uñas espectrales (fila 0 de su hoja) aparecen y se echan atrás tomando impulso;
 * en el zarpazo bajan de golpe, una tras otra, y cada una deja un arañazo (tramos de su fila de
 * estela) que se apaga, con una salpicadura en el centro.
 */
private fun DrawScope.drawFangs(k: ConeDraw, rules: FangsConeSkill) {
    val snap = rules.snapSeconds
    val windUp = (k.c.age / snap).toFloat().coerceIn(0f, 1f)
    // Bruma carmesí que crece hasta el zarpazo (y se apaga con él).
    val mist = windUp * (1f - ((k.c.age - snap) / 0.3).toFloat().coerceIn(0f, 1f)) * k.fade
    for (i in 0 until 4) {
        val at = k.local(k.full * (0.3f + 0.17f * i), k.full * 0.12f * (coneNoise(i, 70) * 2 - 1))
        coneSprite(k, (k.c.age / 0.1).toInt() + i, ParticleSheet.CHANNEL_ROW, at, k.full * (0.35f + 0.1f * i), 0f, mist)
    }
    val claw = ParticleSheet.SIZE * k.scale * 2.6f
    for (i in 0 until 3) {
        val shift = (i - 1) * k.full * 0.13f
        val w = k.full * 0.36f
        // El camino del arañazo [i] (0..1): cruza el cono en diagonal, algo curvo.
        fun slash(u: Float): Offset = k.local(k.full * 0.38f + shift + k.full * 0.34f * u - k.full * 0.06f * sin(PI * u).toFloat(), -w + 2 * w * u)
        fun heading(u: Float): Float {
            val p = slash((u - 0.02f).coerceAtLeast(0f))
            val q = slash((u + 0.02f).coerceAtMost(1f))
            return (atan2((q.y - p.y).toDouble(), (q.x - p.x).toDouble()) * 180 / PI).toFloat()
        }
        val begin = snap + 0.04 * i
        if (k.c.age < begin) {
            // Antes del zarpazo: la uña aparece al principio de su arañazo y se echa atrás tomando impulso.
            val back = slash(0f) + (slash(0f) - slash(0.12f)) * windUp
            val tremble = Offset(sin(k.c.age * 70 + i).toFloat() * 1.5f * k.scale, 0f)
            coneSprite(k, (k.c.age / 0.07).toInt() + i, ParticleSheet.PROJECTILE_ROW, back + tremble, claw * (0.7f + 0.3f * windUp), heading(0f), windUp * k.fade)
            continue
        }
        val draw = ((k.c.age - begin) / 0.09).toFloat().coerceIn(0f, 1f)
        val fadeOut = ((k.c.age - begin - 0.12) / (rules.seconds - begin - 0.12)).toFloat().coerceIn(0f, 1f)
        val pts = (0..16).map { j -> slash(j / 16f * draw) }
        // Ancho en forma de media luna: fino en las puntas, grueso en el medio.
        drawRowPath(
            k.image, ParticleSheet.TRAIL_ROW, pts, i * 5,
            { j -> (5f + 19f * sin(PI * (j + 0.5) / (pts.size - 1)).toFloat()) * k.scale }, { (1f - fadeOut) * k.fade },
        )
        // La uña va delante del arañazo y se desvanece al acabar.
        val clawAlpha = (1f - ((k.c.age - begin - 0.09) / 0.12).toFloat().coerceIn(0f, 1f)) * k.fade
        coneSprite(k, (k.c.age / 0.07).toInt() + i, ParticleSheet.PROJECTILE_ROW, pts.last(), claw, heading(draw), clawAlpha)
    }
    // La salpicadura del zarpazo (fila 1: el mordisco del Colmillo), en el centro.
    if (k.c.age >= snap) {
        val frame = ((k.c.age - snap) / 0.06).toInt()
        if (frame < ParticleSheet.COLUMNS) coneSprite(k, frame, ParticleSheet.IMPACT_ROW, k.local(k.full * 0.55f, 0f), k.full * 0.3f, 0f, 0.85f * k.fade)
    }
}

/**
 * Pájaro oscuro: la sombra pequeña del pájaro que lo soltó, envuelta en el halo de su habilidad (fila especial). Al
 * salir se va formando (empieza transparente).
 */
private fun DrawScope.drawDarkBird(game: DuelGame, b: DuelDarkBird, sprites: DuelSprites, scale: Float) {
    val formed = min(1.0, 0.35 + 0.65 * b.age / DuelBalance.DARK_BIRD_GRACE_SECONDS).toFloat()
    val center = Offset(b.x.toFloat() * scale, b.y.toFloat() * scale)
    val halo = (game.birdSize * b.size * 1.3).toFloat() * scale
    sprites.sheetOf(b.skill)?.let { drawRowFrame(it, ParticleSheet.SPECIAL_ROW, floor(game.time / 0.1).toInt(), center, halo, alpha = formed) }
    drawShadowBird(game, b.owner, b.x, b.y, b.dirX, b.dirY, b.size, formed, sprites, scale)
}

/** La sombra negra del pájaro de [ownerSide], en ([x], [y]) y volando hacia ([dirX], [dirY]). */
private fun DrawScope.drawShadowBird(
    game: DuelGame, ownerSide: DuelSide, x: Double, y: Double, dirX: Double, dirY: Double,
    size: Double, alpha: Float, sprites: DuelSprites, scale: Float,
) {
    val owner = game.flyer(ownerSide)
    val side = (game.birdSize * owner.fighter.species.spriteScale * size).toFloat() * scale
    val center = Offset(x.toFloat() * scale, y.toFloat() * scale)
    val right = dirX > 0
    val animation = when {
        abs(dirY) > abs(dirX) * 1.6 -> if (dirY > 0) BirdAnimation.FlyFront else BirdAnimation.FlyBack
        else -> BirdAnimation.flySideways(right)
    }
    val (col, row) = animation.cell(animation.loopFrame(game.time + 0.3))
    drawSpriteFrame(
        sprites.birdOf(owner), BirdSheet.FRAME_SIZE, col, row,
        center - Offset(side / 2, side / 2 + side * BirdSheet.BODY_OFFSET_Y), side,
        flipX = animation.flipFor(right), alpha = alpha,
        colorFilter = ColorFilter.tint(ShadowTint, BlendMode.SrcAtop), filterQuality = BirdSheet.FILTER,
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

/** Con el movimiento manual, el punto al que va tu pájaro: un aro dorado que late, hasta que llega. */
private fun DrawScope.drawDestination(game: DuelGame, scale: Float) {
    val (x, y) = game.destination ?: return
    val at = Offset(x.toFloat() * scale, y.toFloat() * scale)
    val pulse = (0.5 + 0.5 * sin(game.time * 8)).toFloat()
    val radius = (26f + 8f * pulse) * scale
    drawCircle(Color.Black.copy(alpha = 0.45f), radius, at, style = Stroke(9f * scale))
    drawCircle(Color(0xFFFFD24A), radius, at, style = Stroke(5f * scale))
    drawCircle(Color(0xFFFFD24A), 7f * scale, at)
}
