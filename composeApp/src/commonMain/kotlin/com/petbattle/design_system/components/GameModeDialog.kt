package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_status.domain.entities.GameMode

/**
 * Cada vez que se abre el juego, pregunta el modo: "Partida normal" o "Modo de pruebas" (ver
 * GameMode), con una línea que explica cada uno; [current] es el de la última vez (null en una
 * partida nueva). No se puede cerrar sin elegir.
 */
@Composable
fun GameModeDialog(current: GameMode?, onPick: (GameMode) -> Unit) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        WoodPanel(Modifier.widthIn(max = 380.dp)) {
            Column(
                Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Elige el modo", style = GameUi.text(18.sp))
                if (current != null) {
                    Text(
                        "La última vez: " + if (current == GameMode.normal) "partida normal" else "modo de pruebas",
                        style = GameUi.text(11.sp), textAlign = TextAlign.Center,
                    )
                }
                WoodButton("Partida normal", { onPick(GameMode.normal) }, icon = GameIcon.Play)
                Text(
                    "Cada mascota empieza con la básica de su tipo principal. En la campaña, cada jefe vencido enseña una habilidad; en el entrenamiento se ganan oro y experiencia. Cada nivel da un punto de habilidad, y las mejoras se desbloquean con las plumas que regalan las mascotas bien cuidadas.",
                    style = GameUi.text(11.sp, GameUi.Gold), textAlign = TextAlign.Center,
                )
                WoodButton("Modo de pruebas", { onPick(GameMode.test) }, icon = GameIcon.Skills)
                Text(
                    "Todas las habilidades y mejoras disponibles desde el principio. No se guarda nada: al cerrar el juego, todo vuelve a como estaba.",
                    style = GameUi.text(11.sp, GameUi.Gold), textAlign = TextAlign.Center,
                )
            }
        }
    }
}
