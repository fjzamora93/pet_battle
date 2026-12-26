package com.petbattle.design_system.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi

/** Si es una compilación de depuración: la pone App. */
val LocalDebug = staticCompositionLocalOf { false }

/** Un texto que **solo sale en las compilaciones de depuración**, siempre con su estilo propio (GameUi.debugText: rojo y Courier New). */
@Composable
fun DebugText(text: String, modifier: Modifier = Modifier, size: TextUnit = 12.sp) {
    if (LocalDebug.current) Text(text, modifier, style = GameUi.debugText(size))
}
