package com.petbattle.features.decoy.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.petbattle.core.ui.drawSpriteFrame
import com.petbattle.design_system.components.image
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.decoy.domain.DecoyDefenseRules
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.PerchKind
import com.petbattle.features.decoy.game.DecoyDefense
import com.petbattle.features.decoy.game.DecoyEffect
import com.petbattle.features.decoy.game.DecoyHazard
import com.petbattle.features.decoy.game.DecoyTarget
import com.petbattle.features.decoy.game.DecoyTower
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.ParticleSheet
import com.petbattle.shared_features.pet_skills.presentation.drawParticleFrame
import com.petbattle.shared_features.pet_skills.presentation.particleOnceFrame
import com.petbattle.shared_features.pet_skills.presentation.particleSheet
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.BirdAnimation
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.shared_features.pet_species.presentation.spriteScale
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Las imágenes de una partida del señuelo, cargadas una vez: el fondo del bioma, la hoja de cada especie del equipo,
 * la de cada tipo de señuelo y la hoja de partícula de cada habilidad del equipo (todo lo que se ve de una habilidad sale
 * de su hoja: ParticleSheet).
 */
class DecoySprites(
    val background: ImageBitmap,
    val birds: Map<PetSpecies, ImageBitmap>,
    val decoys: Map<DecoyKind, ImageBitmap>,
    val sheets: Map<String, ImageBitmap>,
) {
    fun sheetOf(skill: PetSkillEntity?): ImageBitmap? = skill?.let { sheets[it.id] }
}

@Composable
internal fun rememberDecoySprites(background: DrawableResource, team: List<DuelFighter>): DecoySprites = DecoySprites(
    background = imageResource(background),
    birds = team.map { it.species }.distinct().associateWith { imageResource(it.sheet) },
    decoys = DecoyKind.entries.associateWith { imageResource(it.image) },
    sheets = team.flatMap { listOfNotNull(it.passiveSkill) + it.skills }.distinct()
        .mapNotNull { skill -> skill.particleSheet?.let { skill.id to imageResource(it) } }.toMap(),
)

/** Lo que se está haciendo con el mapa, para dibujar los avisos: colocar una mascota o mirar una ya colocada. */
internal data class DecoyPointer(val placing: Boolean, val selected: DecoyTower?)

/** Dibuja la partida entera; [scale] son píxeles de pantalla por unidad de arena. */
internal fun DrawScope.drawDecoyDefense(game: DecoyDefense, sprites: DecoySprites, text: TextMeasurer, scale: Float, pointer: DecoyPointer) {
    drawCoverImage(sprites.background)
    drawRect(Color.Black.copy(alpha = 0.12f))
    drawMap(game, scale)
    drawHazards(game, scale)
    drawPerches(game, scale, pointer)
    for (e in game.effects) if (e.kind == DecoyEffect.Kind.Pulse) drawEffect(e, sprites, scale)
    for (t in game.towers) drawTower(game, t, sprites, scale, t == pointer.selected)
    for (d in game.decoys) drawDecoy(game, d, sprites, scale)
    for (s in game.shots) {
        val sheet = sprites.sheetOf(s.skill) ?: continue
        val side = (s.radius * 4).toFloat() * scale
        drawParticleFrame(
            sheet, ParticleSheet.PROJECTILE_ROW, floor(game.time / 0.08).toInt(),
            Offset(s.x.toFloat() * scale, s.y.toFloat() * scale), max(side, 18f), (s.angle * 180 / PI).toFloat(),
        )
    }
    for (e in game.effects) if (e.kind != DecoyEffect.Kind.Pulse) drawEffect(e, sprites, scale)
    for (t in game.texts) {
        val fade = (1 - t.age / DecoyDefense.TEXT_SECONDS).toFloat().coerceIn(0f, 1f)
        val layout = text.measure(t.text, TextStyle(color = Color(t.color), fontSize = 14.sp, fontWeight = FontWeight.ExtraBold))
        val at = Offset(t.x.toFloat() * scale - layout.size.width / 2, t.y.toFloat() * scale - layout.size.height)
        for ((dx, dy) in listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)) drawText(layout, Color(0xFF1C110A), at + Offset(dx * 1.5f, dy * 1.5f), alpha = fade)
        drawText(layout, topLeft = at, alpha = fade)
    }
}

/** La imagen llenando toda la pantalla, centrada (lo que sobra queda fuera). */
private fun DrawScope.drawCoverImage(image: ImageBitmap) {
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

private val Bark = Color(0xFF6B4A2B)
private val BarkDark = Color(0xFF3E2A17)
private val Leaves = Color(0xFF3F7D3A)
private val LeavesLight = Color(0xFF5FA052)
private val Stone = Color(0xFF8A8F94)
private val StoneDark = Color(0xFF55595E)
private val StoneLight = Color(0xFFB7BCC0)

/**
 * El esquema del mapa, dibujado por código mientras no tenga imágenes: el suelo, las copas, los troncos con sus ramas
 * y las rocas.
 */
private fun DrawScope.drawMap(game: DecoyDefense, scale: Float) {
    val w = game.width.toFloat() * scale
    val h = game.height.toFloat() * scale
    val ground = game.map.groundY.toFloat() * h
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6E8F3E), Color(0xFF4C6B2A)), startY = ground, endY = h), Offset(0f, ground), Size(w, h - ground))
    drawLine(Color(0xFF3B5220), Offset(0f, ground), Offset(w, ground), strokeWidth = h * 0.006f)
    for (tree in game.map.trees) {
        val x = tree.x.toFloat() * w
        val top = tree.top.toFloat() * h
        val crown = tree.crown.toFloat() * h
        // Copa detrás del tronco.
        for ((dx, dy, r) in listOf(Triple(0f, 0f, 1f), Triple(-0.7f, 0.35f, 0.75f), Triple(0.7f, 0.3f, 0.8f), Triple(0f, -0.45f, 0.7f))) {
            drawCircle(Leaves, crown * r, Offset(x + dx * crown, top + dy * crown))
            drawCircle(LeavesLight, crown * r * 0.55f, Offset(x + dx * crown - crown * 0.2f * r, top + dy * crown - crown * 0.25f * r))
        }
        val trunk = tree.width.toFloat() * w
        drawRect(Brush.horizontalGradient(listOf(BarkDark, Bark, BarkDark), startX = x - trunk / 2, endX = x + trunk / 2), Offset(x - trunk / 2, top), Size(trunk, ground - top))
        for (b in tree.branches) {
            val from = Offset(b.fromX.toFloat() * w, b.fromY.toFloat() * h)
            val to = Offset(b.toX.toFloat() * w, b.toY.toFloat() * h)
            val thick = b.thickness.toFloat() * h
            drawLine(BarkDark, from, to, strokeWidth = thick * 1.25f, cap = StrokeCap.Round)
            drawLine(Bark, from, to, strokeWidth = thick, cap = StrokeCap.Round)
            drawCircle(Leaves, thick * 1.6f, to + Offset(if (to.x > from.x) thick * 1.5f else -thick * 1.5f, -thick * 0.8f))
        }
    }
    for (rock in game.map.rocks) {
        val rw = rock.width.toFloat() * w
        val rh = rock.height.toFloat() * h
        val left = rock.x.toFloat() * w - rw / 2
        val top = rock.y.toFloat() * h - rh
        drawRoundRect(StoneDark, Offset(left, top), Size(rw, rh), CornerRadius(rw * 0.35f, rh * 0.3f))
        drawRoundRect(Stone, Offset(left + rw * 0.05f, top + rh * 0.04f), Size(rw * 0.88f, rh * 0.85f), CornerRadius(rw * 0.32f, rh * 0.28f))
        drawRoundRect(StoneLight, Offset(left + rw * 0.18f, top + rh * 0.1f), Size(rw * 0.35f, rh * 0.14f), CornerRadius(rw * 0.2f))
    }
}

/** Placas de hielo y brasas (por debajo de los pájaros). */
private fun DrawScope.drawHazards(game: DecoyDefense, scale: Float) {
    val b = DecoyDefenseRules.BIRD_SIZE.toFloat() * scale
    for (h in game.hazards) {
        val fade = (h.left / h.life).toFloat().coerceIn(0f, 1f)
        val at = Offset(h.x.toFloat() * scale, h.y.toFloat() * scale)
        if (h.kind == DecoyHazard.Kind.Ice) {
            val r = b * DecoyDefense.ICE_RADIUS.toFloat()
            drawCircle(Color(0xFFBFE8FF).copy(alpha = 0.35f * fade), r, at)
            drawCircle(Color.White.copy(alpha = 0.7f * fade), r, at, style = Stroke(width = max(2f, r * 0.05f)))
        } else {
            val r = b * DecoyDefense.EMBER_RADIUS.toFloat() * 0.5f
            val pulse = 0.75f + 0.25f * sin(game.time * 9 + h.x).toFloat()
            drawCircle(Color(0xFFFF5A1E).copy(alpha = 0.35f * fade), r * 1.3f * pulse, at)
            drawCircle(Color(0xFFFFC14A).copy(alpha = 0.9f * fade), r * 0.5f * pulse, at)
        }
    }
}

/**
 * Los puntos de apoyo libres: una marca pequeña siempre y, mientras se coloca una mascota, un aro dorado que late (es un
 * aviso de juego, no una partícula). Con una mascota elegida, su alcance.
 */
private fun DrawScope.drawPerches(game: DecoyDefense, scale: Float, pointer: DecoyPointer) {
    val b = DecoyDefenseRules.BIRD_SIZE.toFloat() * scale
    val beat = 0.5f + 0.5f * sin(game.time * 5).toFloat()
    for (i in game.map.perches.indices) {
        if (game.towerAt(i) != null) continue
        val at = Offset(game.perchX(i).toFloat() * scale, game.perchY(i).toFloat() * scale)
        val mark = when (game.map.perches[i].kind) {
            PerchKind.branch -> Color(0xFFE8C88A)
            PerchKind.rock -> Color(0xFFDDE3E8)
            PerchKind.ground -> Color(0xFFD9F0A3)
        }
        drawOval(mark.copy(alpha = 0.55f), Offset(at.x - b * 0.3f, at.y - b * 0.08f), Size(b * 0.6f, b * 0.16f))
        if (pointer.placing) {
            drawCircle(Color(0xFFFFC93C).copy(alpha = 0.5f + 0.4f * beat), b * (0.42f + 0.06f * beat), at - Offset(0f, b * 0.35f), style = Stroke(width = max(2f, b * 0.06f)))
        }
    }
    pointer.selected?.let { t ->
        val at = Offset(game.towerX(t).toFloat() * scale, game.towerY(t).toFloat() * scale)
        val reach = t.skills.maxOfOrNull { game.rangeOf(t, it) } ?: return@let
        drawCircle(Color.White.copy(alpha = 0.12f), reach.toFloat() * scale, at)
        drawCircle(Color.White.copy(alpha = 0.55f), reach.toFloat() * scale, at, style = Stroke(width = 2f))
    }
}

/** Una mascota colocada: de frente y quieta; de perfil hacia su objetivo justo después de atacar. */
private fun DrawScope.drawTower(game: DecoyDefense, t: DecoyTower, sprites: DecoySprites, scale: Float, selected: Boolean) {
    val image = sprites.birds[t.fighter.species] ?: return
    val side = (DecoyDefenseRules.BIRD_SIZE * 1.25 * t.fighter.species.spriteScale).toFloat() * scale
    val feet = Offset(game.perchX(t.perch).toFloat() * scale, game.perchY(t.perch).toFloat() * scale)
    val topLeft = Offset(feet.x - side / 2, feet.y - side)
    if (selected) drawCircle(Color(0xFFFFC93C), side * 0.42f, feet - Offset(0f, side * 0.4f), style = Stroke(width = max(2f, side * 0.05f)))
    val attacking = t.castAge < 0.5
    val animation = if (attacking) BirdAnimation.Peck else BirdAnimation.Idle
    val (col, row) = animation.cell(0)
    drawSpriteFrame(image, BirdSheet.FRAME_SIZE, col, row, topLeft, side, flipX = animation.flipFor(t.facingRight), filterQuality = BirdSheet.FILTER)
}

/** Un señuelo volando de perfil hacia donde va, con su estado encima (de la hoja de quien lo puso) y sus capas debajo. */
private fun DrawScope.drawDecoy(game: DecoyDefense, d: DecoyTarget, sprites: DecoySprites, scale: Float) {
    if (d.delay > 0) return
    val image = sprites.decoys[d.shown] ?: return
    val side = (DecoyDefenseRules.BIRD_SIZE * d.size).toFloat() * scale
    val center = Offset(d.x.toFloat() * scale, d.y.toFloat() * scale)
    val topLeft = center - Offset(side / 2, side / 2 + side * BirdSheet.BODY_OFFSET_Y)
    val right = d.vx > 0
    val animation = BirdAnimation.flySideways(right)
    val (col, row) = animation.cell(animation.loopFrame(if (d.stunLeft > 0) 0.0 else game.time + d.clock))
    val flicker = d.flash > 0 && floor(d.flash / 0.05).toInt() % 2 == 0
    val alpha = when {
        d.hidden -> 0.12f
        flicker -> 0.45f
        else -> 1f
    }
    drawSpriteFrame(image, BirdSheet.FRAME_SIZE, col, row, topLeft, side, flipX = animation.flipFor(right), alpha = alpha, filterQuality = BirdSheet.FILTER)
    if (d.hidden) return
    sprites.sheetOf(d.statusSkill)?.let { drawParticleFrame(it, ParticleSheet.STATUS_ROW, floor(game.time / 0.1).toInt(), center, side * 0.9f, alpha = 0.9f) }
    drawLayers(d, center, topLeft, side)
}

/** Las capas que le quedan: hasta 6, una bolita por capa; con más, una barra. */
private fun DrawScope.drawLayers(d: DecoyTarget, center: Offset, topLeft: Offset, side: Float) {
    val top = topLeft.y + side * 1.02f
    val back = Color(0xCC1C110A)
    val layer = Color(0xFFFFD54A)
    if (d.maxLayers <= 6) {
        val r = max(2.5f, side * 0.045f)
        val gap = r * 2.6f
        val left = center.x - gap * (d.maxLayers - 1) / 2
        for (i in 0 until d.maxLayers) {
            val c = Offset(left + gap * i, top)
            drawCircle(back, r + 1.5f, c)
            if (i < d.layers) drawCircle(layer, r, c)
        }
    } else {
        val w = side * 0.8f
        val h = max(4f, side * 0.07f)
        drawRoundRect(back, Offset(center.x - w / 2 - 1.5f, top - 1.5f), Size(w + 3f, h + 3f), CornerRadius(h))
        drawRoundRect(layer, Offset(center.x - w / 2, top), Size(w * d.layers / d.maxLayers, h), CornerRadius(h))
    }
}

/** Un impacto, un estallido, un cono o un pulso, con las filas de la hoja de su habilidad. */
private fun DrawScope.drawEffect(e: DecoyEffect, sprites: DecoySprites, scale: Float) {
    val sheet = sprites.sheetOf(e.skill) ?: return
    val at = Offset(e.x.toFloat() * scale, e.y.toFloat() * scale)
    val fade = (1 - e.t).toFloat()
    when (e.kind) {
        DecoyEffect.Kind.Impact -> drawParticleFrame(sheet, ParticleSheet.IMPACT_ROW, particleOnceFrame(e.t), at, e.size.toFloat() * scale * 1.1f)
        DecoyEffect.Kind.Blast -> drawParticleFrame(sheet, ParticleSheet.IMPACT_ROW, particleOnceFrame(e.t), at, (e.size * 2.2).toFloat() * scale)
        DecoyEffect.Kind.Pulse -> drawParticleFrame(sheet, ParticleSheet.PROJECTILE_ROW, particleOnceFrame(e.t), at, (e.size * 2).toFloat() * scale, alpha = fade)
        DecoyEffect.Kind.Cone -> {
            val length = e.size.toFloat() * scale
            val mid = at + Offset(kotlin.math.cos(e.angle).toFloat(), sin(e.angle).toFloat()) * (length / 2)
            drawParticleFrame(sheet, ParticleSheet.PROJECTILE_ROW, particleOnceFrame(e.t), mid, length, (e.angle * 180 / PI).toFloat(), alpha = fade)
        }
    }
}
