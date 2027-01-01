package com.petbattle.design_system.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.petbattle.design_system.GameUi

/** Botón redondo de madera con el engranaje que abre las opciones. */
@Composable
fun OptionsButton(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    WoodPanel(
        modifier
            .size(size)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        shape = CircleShape,
    ) {
        Icon(
            Icons.Rounded.Settings,
            contentDescription = "Opciones",
            tint = Color.White,
            modifier = Modifier.align(Alignment.Center).size(size * 0.6f),
        )
    }
}

/**
 * Ventana de opciones: el sonido; mientras dura el tutorial ([onSkipTutorial] no es null), el botón de omitirlo; y, solo en las compilaciones de depuración ([testing] no es null), el interruptor del
 * **modo de pruebas** ([onTesting]; PetController.startTestMode) y, con [onReset], el botón de resetear la partida
 * (PetController.reset), que antes pregunta.
 */
@Composable
fun OptionsDialog(
    soundEnabled: Boolean,
    onSoundEnabled: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    testing: Boolean? = null,
    onTesting: (Boolean) -> Unit = {},
    onSkipTutorial: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null,
) {
    var confirmingReset by remember { mutableStateOf(false) }
    GameDialog(onDismiss = onDismiss, title = "Opciones", maxWidth = 360.dp) {
        OptionRow("Sonido", soundEnabled, onSoundEnabled)
        if (onSkipTutorial != null) WoodButton("Omitir tutorial", onSkipTutorial, Modifier.fillMaxWidth())
        if (testing != null) {
            OptionRow("Activar modo de pruebas", testing, onTesting, debug = true)
            Text(
                if (testing) "Nada se está guardando. Al desactivarlo vuelve tu partida." else "Lo que hagas en él no se guarda.",
                style = GameUi.debugText(12.sp),
            )
        }
        if (onReset != null) WoodButton("Resetear partida", { confirmingReset = true }, Modifier.fillMaxWidth(), danger = true, debug = true)
    }
    if (confirmingReset && onReset != null) {
        // De depuración: todo con su letra (GameUi.debugText), también la pregunta.
        GameDialog(
            onDismiss = { confirmingReset = false },
            maxWidth = 360.dp,
            actions = {
                WoodButton("Cancelar", { confirmingReset = false }, debug = true)
                WoodButton("Borrar todo", { confirmingReset = false; onReset() }, danger = true, debug = true)
            },
        ) {
            Text("¿Resetear la partida?", style = GameUi.debugText(16.sp))
            Text("Se borra todo y empieza una partida nueva.", style = GameUi.debugText(13.sp))
        }
    }
}

/** Una opción de sí o no: su nombre y su interruptor. */
@Composable
private fun OptionRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit, debug: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // Se estrecha en pantallas pequeñas (reloj) en vez de recortar el interruptor.
        modifier = Modifier.fillMaxWidth().clickable { onChecked(!checked) },
    ) {
        Text(label, style = if (debug) GameUi.debugText(15.sp) else GameUi.text(18.sp), modifier = Modifier.weight(1f))
        GameSwitch(checked, onChecked)
    }
}
