package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
    GameDialog(onDismiss = null, title = "Elige el modo", maxWidth = 400.dp) {
        if (current != null) {
            Text(
                "La última vez: " + if (current == GameMode.normal) "partida normal" else "modo de pruebas",
                style = GameUi.noteText(13.sp),
            )
        }
        ModeOption(
            "Partida normal", GameIcon.Play,
            "Cada mascota empieza con la básica de su tipo principal. En la campaña, cada jefe vencido enseña una habilidad; " +
                "en el entrenamiento se ganan oro y experiencia. Los niveles y las plumas que regalan las mascotas bien cuidadas " +
                "dan puntos de habilidad para el árbol de mejoras.",
        ) { onPick(GameMode.normal) }
        ModeOption(
            "Modo de pruebas", GameIcon.Skills,
            "Todas las habilidades y mejoras disponibles desde el principio. No se guarda nada: al cerrar el juego, todo vuelve a como estaba.",
        ) { onPick(GameMode.test) }
    }
}

/** Una opción del diálogo de modo: el botón y, debajo, qué es. */
@Composable
private fun ModeOption(label: String, icon: GameIcon, description: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        WoodButton(label, onClick, icon = icon)
        Text(description, style = GameUi.bodyText(14.sp), textAlign = TextAlign.Center)
    }
}
