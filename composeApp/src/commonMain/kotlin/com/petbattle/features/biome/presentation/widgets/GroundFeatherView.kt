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
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.shared_features.pet_skills.domain.GroundFeather

/** Lado de la zona que se puede tocar de una pluma en el suelo. */
val GroundFeatherSize = 56.dp

/**
 * Una pluma regalada en el suelo del bioma (ver FeatherRules.dropOnGround): con un brillo dorado que
 * late y un leve balanceo, para que se vea. Se recoge tocándola ([onPick]); no desaparece sola.
 */
@Composable
fun GroundFeatherView(ground: GroundFeather, modifier: Modifier = Modifier, onPick: () -> Unit) {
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
            .size(GroundFeatherSize)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onPick),
        contentAlignment = Alignment.Center,
    ) {
        // Más brillo cuanto más rara.
        val strength = 0.6f + 0.1f * ground.feather.rarity
        Box(
            Modifier
                .size(GroundFeatherSize)
                .alpha(glow * strength)
                .background(Brush.radialGradient(listOf(Color(0xFFFFE27A), Color.Transparent)), CircleShape),
        )
        GameIconImage(GameIcon.Plumage, 34.dp, Modifier.rotate(sway), "Pluma de regalo")
    }
}
