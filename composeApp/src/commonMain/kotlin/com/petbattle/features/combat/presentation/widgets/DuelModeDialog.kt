package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.DuelMode

/**
 * Al entrar al combate, elige el modo ([onPick]), con una línea que explica cada uno (ver
 * DuelMode). En la partida normal ([normalGame]): **entrenamiento** o **campaña**; en el modo de
 * pruebas: combate normal, entrenamiento básico o entrenamiento completo. La X de arriba sale del
 * combate sin luchar ([onBack]). Se pinta encima del fondo de la arena.
 */
@Composable
fun DuelModeDialog(onPick: (DuelMode) -> Unit, onBack: () -> Unit, normalGame: Boolean = false) {
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(dismissOnClickOutside = false),
    ) {
        WoodPanel(Modifier.widthIn(max = 360.dp)) {
            Column(
                Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.fillMaxWidth()) {
                    Text("Modo de combate", style = GameUi.text(18.sp), modifier = Modifier.align(Alignment.CenterStart))
                    WoodIconButton(GameIcon.Close, "Volver", onBack, Modifier.align(Alignment.CenterEnd), size = 36.dp)
                }
                if (normalGame) {
                    ModeOption(
                        "Entrenamiento",
                        "Contra un rival igual de fuerte que tu equipo o algo más. Se ganan oro, experiencia y puntos de habilidad.",
                    ) { onPick(DuelMode.Normal) }
                    ModeOption(
                        "Campaña",
                        "Escenarios contra jefes, uno por habilidad: venciendo al jefe, la aprende una de tus mascotas que haya luchado.",
                    ) { onPick(DuelMode.Campaign) }
                    return@Column
                }
                ModeOption(
                    "Combate normal",
                    "Tu mascota lucha con sus stats de ahora contra un rival al azar.",
                ) { onPick(DuelMode.Normal) }
                ModeOption(
                    "Entrenamiento básico",
                    "Sin habilidades manuales: la pasiva y la automática (activas de niveles 1, 2 y 3). Stats al máximo; eliges las del rival.",
                ) { onPick(DuelMode.BasicsOnly) }
                ModeOption(
                    "Entrenamiento completo",
                    "Tu mascota con la vida y los stats al máximo; eliges las habilidades del rival.",
                ) { onPick(DuelMode.Test) }
                ModeOption(
                    "Campaña",
                    "Cualquier escenario del mapa de la campaña, sin bloqueos. No cuenta para el progreso ni enseña habilidades.",
                ) { onPick(DuelMode.Campaign) }
            }
        }
    }
}

/** Un modo: su botón y, debajo, qué significa. */
@Composable
private fun ModeOption(title: String, explanation: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        WoodButton(title, onClick, icon = GameIcon.Defend)
        Text(
            explanation, style = GameUi.text(11.sp, GameUi.Gold), textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
        )
    }
}
