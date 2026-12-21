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
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.DuelMode

/**
 * Al entrar al combate, elige el modo ([onPick]): solo sus botones, sin explicaciones (ver
 * DuelMode). En la partida normal ([normalGame]): **entrenamiento** o **campaña**; en el modo de
 * pruebas: combate normal, entrenamiento básico o entrenamiento completo. La X de arriba sale del
 * combate sin luchar ([onBack]). Se pinta encima del fondo de la arena.
 */
@Composable
fun DuelModeDialog(onPick: (DuelMode) -> Unit, onBack: () -> Unit, normalGame: Boolean = false) {
    GameDialog(onDismiss = onBack, title = "Modo de combate", maxWidth = 380.dp) {
        val modes = if (normalGame) listOf("Entrenamiento" to DuelMode.Normal, "Campaña" to DuelMode.Campaign)
        else listOf(
            "Combate normal" to DuelMode.Normal,
            "Entrenamiento básico" to DuelMode.BasicsOnly,
            "Entrenamiento completo" to DuelMode.Test,
            "Campaña" to DuelMode.Campaign,
        )
        for ((title, mode) in modes) {
            WoodButton(title, { onPick(mode) }, Modifier.fillMaxWidth(), icon = GameIcon.Defend)
        }
    }
}
