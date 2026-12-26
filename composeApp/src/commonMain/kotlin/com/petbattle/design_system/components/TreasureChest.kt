package com.petbattle.design_system.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_status.domain.ChestReward
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Lo que tarda el cofre en abrirse (ms) y en qué momento de ese rato salta la tapa (0..1). */
private const val OPEN_MS = 1100
private const val LID_AT = 0.42f

/** Entre un premio y el siguiente (ms). */
private const val PRIZE_EVERY_MS = 220L

/** Un cofre de madera con herrajes dorados, dibujado; [lid], lo abierta que está la tapa (0, cerrado; 1, abierto y con luz dentro). */
@Composable
fun ChestImage(size: Dp, modifier: Modifier = Modifier, lid: Float = 0f) {
    Canvas(modifier.size(width = size, height = size * 0.8f)) {
        val w = this.size.width
        val h = this.size.height
        val line = w * 0.035f
        val wood = Brush.verticalGradient(listOf(Color(0xFFC07A3C), Color(0xFF83481F)))
        val corner = CornerRadius(w * 0.06f)

        /** Un trozo del cofre: relleno con contorno. */
        fun piece(brush: Brush, x: Float, y: Float, pw: Float, ph: Float, r: CornerRadius = corner) {
            drawRoundRect(brush, Offset(x * w, y * h), Size(pw * w, ph * h), r)
            drawRoundRect(GameUi.Outline, Offset(x * w, y * h), Size(pw * w, ph * h), r, style = Stroke(line))
        }

        /** Entre el valor de cerrado y el de abierto. */
        fun between(closed: Float, open: Float) = closed + (open - closed) * lid
        val gold = Brush.verticalGradient(listOf(Color(0xFFFFE07A), Color(0xFFE09A1E)))
        // La tapa salta un poco por encima al abrirse.
        val jump = sin(PI * lid).toFloat() * 0.16f
        piece(wood, between(0.05f, 0.08f), between(0.08f, 0.03f) - jump, between(0.9f, 0.84f), between(0.55f, 0.3f), CornerRadius(w * 0.2f))
        if (lid > 0f) {
            drawOval(
                Brush.radialGradient(listOf(Color(0xFFFFF6C0).copy(alpha = lid), Color(0x00FFD34A)), Offset(w / 2, h * 0.45f), w * 0.5f),
                Offset(0f, h * 0.12f), Size(w, h * 0.62f),
            )
        }
        piece(wood, 0.05f, 0.46f, 0.9f, 0.5f)
        // Las bandas y la cerradura.
        for (x in listOf(0.16f, 0.74f)) {
            if (lid < 0.3f) piece(gold, x, 0.09f - jump, 0.1f, 0.36f, CornerRadius.Zero)
            piece(gold, x, 0.46f, 0.1f, 0.5f, CornerRadius.Zero)
        }
        piece(gold, 0.04f, 0.42f, 0.92f, 0.1f)
        piece(gold, 0.42f, 0.4f, 0.16f, 0.28f)
        drawCircle(GameUi.Outline, w * 0.028f, Offset(w * 0.5f, h * 0.52f))
    }
}

/** Un premio del cofre: su dibujo y cuánto. */
class ChestPrize(val label: String, val picture: @Composable () -> Unit)

/** Lo que trae un cofre, premio a premio, con su dibujo: primero la pluma y los paquetes, después lo demás. */
fun chestPrizes(reward: ChestReward, feather: FeatherEntity? = null): List<ChestPrize> = buildList {
    if (feather != null) add(ChestPrize("★".repeat(feather.rarity)) { FeatherSlot(feather, count = null, size = 46.dp) })
    for ((pack, n) in reward.packs.groupingBy { it }.eachCount()) add(ChestPrize("× $n") { CardPackImage(pack, 46.dp) })
    fun icon(icon: GameIcon, amount: Int) {
        if (amount > 0) add(ChestPrize("+$amount") { GameIconImage(icon, 42.dp) })
    }
    icon(GameIcon.Diamond, reward.diamonds)
    icon(GameIcon.Coin, reward.gold)
    icon(GameIcon.Energy, reward.energyBars)
    icon(Food.rareTreat.icon, reward.rareTreats)
    icon(GameIcon.Egg, reward.freeEggs)
}

/**
 * Un cofre que **se abre**: cerrado, se mueve de vez en cuando para que se toque ([onOpen]); al abrirlo ([opened])
 * tiembla, salta la tapa, salen rayos de luz y chispas, y los [prizes] van apareciendo debajo uno a uno, en grande.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TreasureChest(opened: Boolean, prizes: List<ChestPrize>, onOpen: () -> Unit, modifier: Modifier = Modifier, size: Dp = 110.dp) {
    val opening = remember { Animatable(0f) }
    LaunchedEffect(opened) { if (opened) opening.animateTo(1f, tween(OPEN_MS, easing = LinearEasing)) }
    val idle by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)))
    val spin by rememberInfiniteTransition().animateFloat(0f, 1f, infiniteRepeatable(tween(14_000, easing = LinearEasing)))
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val t = opening.value
        val lid = ((t - LID_AT) / 0.25f).coerceIn(0f, 1f)
        Box(
            Modifier.size(size * 1.5f, size).clickable(remember { MutableInteractionSource() }, indication = null, enabled = !opened, onClick = onOpen),
            contentAlignment = Alignment.Center,
        ) {
            if (lid > 0f) ChestLight(lid, spark = ((t - LID_AT) / (1f - LID_AT)).coerceIn(0f, 1f), spin, Modifier.requiredSize(size * 1.9f))
            ChestImage(
                size,
                Modifier.graphicsLayer {
                    // Cerrado, un temblor corto cada poco; al abrirse, cada vez más fuerte hasta que salta la tapa.
                    rotationZ = when {
                        t > 0f -> if (t < LID_AT) sin(t * 70f) * 9f * (t / LID_AT) else 0f
                        idle < 0.25f -> sin(idle * 4 * 2 * PI.toFloat() * 2) * 3f
                        else -> 0f
                    }
                    val pop = 1f + 0.14f * sin(PI.toFloat() * lid)
                    scaleX = pop
                    scaleY = pop
                },
                lid,
            )
        }
        if (opened) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for ((i, prize) in prizes.withIndex()) PrizeTile(prize, i)
            }
        }
    }
}

/** Los rayos que giran detrás del cofre abierto ([strength], 0..1) y las chispas que saltan al abrirse ([spark], 0..1). */
@Composable
private fun ChestLight(strength: Float, spark: Float, spin: Float, modifier: Modifier) {
    Canvas(modifier) {
        val center = Offset(size.width / 2, size.height * 0.48f)
        val radius = size.minDimension / 2
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE58A).copy(alpha = 0.55f * strength), Color.Transparent), center, radius), radius, center)
        val rays = 10
        for (i in 0 until rays) {
            val angle = 2 * PI * (i.toDouble() / rays + spin)
            val half = PI / rays * 0.38
            val reach = radius * strength
            drawPath(
                Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x + (cos(angle - half) * reach).toFloat(), center.y + (sin(angle - half) * reach).toFloat())
                    lineTo(center.x + (cos(angle + half) * reach).toFloat(), center.y + (sin(angle + half) * reach).toFloat())
                    close()
                },
                Brush.radialGradient(listOf(Color(0xFFFFE07A).copy(alpha = 0.55f * strength), Color.Transparent), center, radius),
            )
        }
        // Chispas hacia arriba y a los lados, que se apagan al alejarse.
        if (spark < 1f) for (i in 0 until 16) {
            val angle = -PI * (0.05 + 0.9 * i / 15.0)
            val far = radius * (0.35f + 0.65f * spark) * (if (i % 2 == 0) 1f else 0.75f)
            val at = Offset(center.x + (cos(angle) * far).toFloat(), center.y + (sin(angle) * far).toFloat() + radius * 0.35f * spark * spark)
            drawCircle(if (i % 3 == 0) Color.White else GameUi.Gold, radius * 0.045f * (1f - 0.6f * spark), at, alpha = 1f - spark)
        }
    }
}

/** Un premio en su casilla: aparece creciendo, el [index]-ésimo tras saltar la tapa. */
@Composable
private fun PrizeTile(prize: ChestPrize, index: Int) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((OPEN_MS * (LID_AT + 0.2f)).toLong() + index * PRIZE_EVERY_MS)
        shown.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow))
    }
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier
            .graphicsLayer {
                scaleX = shown.value
                scaleY = shown.value
                alpha = shown.value.coerceIn(0f, 1f)
            }
            .width(66.dp).clip(shape).background(GameUi.Raised).border(2.dp, GameUi.Gold, shape).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { prize.picture() }
        Text(prize.label, style = GameUi.text(14.sp, GameUi.Gold), textAlign = TextAlign.Center, maxLines = 1)
    }
}
