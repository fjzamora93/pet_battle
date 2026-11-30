package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel

/**
 * Pregunta, al entrar al combate, si se lucha en modo de prueba (tu mascota con todos sus stats
 * al máximo). Solo se cierra con sus botones; el botón de atrás de la pantalla sale del combate.
 */
@Composable
fun TestModeDialog(onAnswer: (testMode: Boolean) -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        WoodPanel(Modifier.widthIn(max = 340.dp)) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("¿Entrar en modo de prueba?", style = GameUi.text(17.sp), textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tu mascota luchará con la vida y todos sus stats al máximo, sin importar cómo estén sus necesidades.",
                    style = GameUi.text(12.sp, GameUi.Gold), textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WoodButton("No", { onAnswer(false) })
                    WoodButton("Sí, de prueba", { onAnswer(true) })
                }
            }
        }
    }
}
