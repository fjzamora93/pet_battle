package com.petbattle.design_system.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.Dp
import com.petbattle.design_system.GameIcon
import org.jetbrains.compose.resources.painterResource

/** Un icono del juego de [size] de lado; con [colorFilter], recoloreado (p. ej. [rarityTint]). */
@Composable
fun GameIconImage(icon: GameIcon, size: Dp, modifier: Modifier = Modifier, contentDescription: String? = null, colorFilter: ColorFilter? = null) {
    Image(painterResource(icon.res), contentDescription, modifier.size(size), colorFilter = colorFilter)
}
