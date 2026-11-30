package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi

/** Un stat compacto: su icono y su valor al lado (p. ej. el daño en el HUD de combate). */
@Composable
fun StatValue(icon: GameIcon, value: String, iconSize: Dp = 18.dp, fontSize: TextUnit = 12.sp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GameIconImage(icon, iconSize)
        Text(value, style = GameUi.text(fontSize), modifier = Modifier.padding(start = 2.dp))
    }
}
