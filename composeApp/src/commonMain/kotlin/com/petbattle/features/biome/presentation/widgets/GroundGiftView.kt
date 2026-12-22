package com.petbattle.features.biome.presentation.widgets

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.featherIcon
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_skills.domain.GroundGift

/** Lado de la zona que se puede tocar de un regalo en el suelo. */
val GroundGiftSize = 56.dp

/**
 * Un regalo en el suelo del bioma (ver GiftRules): una pluma (solo su sprite), o monedas o un manjar
 * con un brillo dorado que late; todos con un leve balanceo, para que se vean. Se recoge tocándolo ([onPick]); no desaparece solo.
 */
@Composable
fun GroundGiftView(ground: GroundGift, modifier: Modifier = Modifier, onPick: () -> Unit) {
    val transition = rememberInfiniteTransition()
    val glow by transition.animateFloat(
        0.35f, 0.8f,
        infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
    )
    val sway by transition.animateFloat(
        -12f, 12f,
        infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
    )
    Box(
        modifier
            .size(GroundGiftSize)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onPick),
        contentAlignment = Alignment.Center,
    ) {
        val feather = ground.feather
        if (feather != null) {
            // En el suelo la pluma es solo su sprite: sin marco ni brillo de rareza (eso se ve en la bolsa).
            GameIconImage(feather.element.featherIcon, 40.dp, Modifier.rotate(sway), "Pluma")
        } else {
            Box(
                Modifier
                    .size(GroundGiftSize)
                    .alpha(glow * 0.9f)
                    .background(Brush.radialGradient(listOf(Color(0xFFFFE27A), Color.Transparent)), CircleShape),
            )
            GameIconImage(if (ground.coins > 0) GameIcon.Coin else Food.rareTreat.icon, 34.dp, Modifier.rotate(sway), "Regalo")
        }
    }
}
