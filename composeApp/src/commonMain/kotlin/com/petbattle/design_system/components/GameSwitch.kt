package com.petbattle.design_system.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameUi

/** Interruptor del juego: carril oscuro (verde si está encendido) con un botón de madera que se desliza. */
@Composable
fun GameSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val track by animateColorAsState(if (checked) GameUi.Green else GameUi.Inset)
    val knob by animateDpAsState(if (checked) 26.dp else 0.dp)
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .size(60.dp, 34.dp)
            .clip(shape)
            .background(track)
            .border(2.dp, GameUi.Outline, shape)
            .clickable(remember { MutableInteractionSource() }, indication = null) { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        WoodPanel(Modifier.offset(x = knob).size(28.dp), shape = CircleShape) {}
    }
}
