package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi

/**
 * Una pantalla de elegir (el equipo, el señuelo…) **a pantalla completa** sobre madera: el contenido ocupa todo el
 * alto y, a la derecha, en su propia columna, la X para volver ([onBack]) arriba y el botón principal ([action], el
 * play) en el centro: así nunca le quita sitio al contenido, que tiene que caber entero sin desplazarse.
 */
@Composable
fun FullScreenPanel(onBack: () -> Unit, action: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Row(
        Modifier.fillMaxSize().background(GameUi.Wood).safeDrawingPadding().padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp), content = content)
        Column(Modifier.width(112.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            WoodIconButton(GameIcon.Close, "Volver", onBack, Modifier.align(Alignment.End), size = 40.dp)
            Spacer(Modifier.weight(1f))
            action()
            Spacer(Modifier.weight(1f))
        }
    }
}
