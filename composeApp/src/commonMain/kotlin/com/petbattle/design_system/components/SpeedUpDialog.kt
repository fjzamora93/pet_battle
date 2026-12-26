package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi

/**
 * Una **espera** en curso (la incubación de un huevo, el crecimiento de un polluelo, el entrenamiento
 * de una mejora), como la ventana de un edificio en obras de los juegos de estrategia: [picture] (con
 * las partículas de aprender si [training]), [description] (si hace falta), la barra de lo que lleva ([progress]) con
 * lo que falta ([remainingMs]) y el botón para **terminar ya** pagando [cost] diamantes (de [diamonds] que
 * hay). Si ya ha terminado, solo se cierra.
 */
@Composable
fun SpeedUpDialog(
    title: String,
    description: String?,
    remainingMs: Long,
    progress: Float,
    cost: Int,
    diamonds: Int,
    onSpeedUp: () -> Unit,
    onDismiss: () -> Unit,
    training: Boolean = false,
    /** Algo más que se puede hacer con la espera, debajo (p. ej., elegir la especie de un huevo). */
    extra: (@Composable () -> Unit)? = null,
    picture: @Composable () -> Unit,
) {
    GameDialog(onDismiss = onDismiss, title = title, maxWidth = if (extra == null) 380.dp else 640.dp) {
        // Con algo más debajo, la espera va en una línea: así cabe todo sin desplazarse.
        if (extra != null) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { picture() }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (description != null) Text(description, style = GameUi.bodyText(13.sp))
                        GameBar(progress, GameUi.Green, Modifier.fillMaxWidth(), height = 12.dp)
                        Text(if (remainingMs > 0) "Falta: ${formatDuration(remainingMs)}" else "¡Listo!", style = GameUi.text(13.sp, GameUi.Gold))
                    }
                    if (remainingMs > 0) DiamondButton("Terminar ya", cost, diamonds, onSpeedUp)
                }
                extra()
            }
            return@GameDialog
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                picture()
                if (training) TrainingAura(true, Modifier.size(110.dp))
            }
            if (description != null) Text(description, style = GameUi.bodyText(14.sp), textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                GameIconImage(GameIcon.Hourglass, 26.dp)
                GameBar(progress, GameUi.Green, Modifier.weight(1f), height = 14.dp)
            }
            if (remainingMs > 0) {
                Text("Falta: ${formatDuration(remainingMs)}", style = GameUi.text(15.sp, GameUi.Gold))
                DiamondButton("Terminar ya", cost, diamonds, onSpeedUp)
            } else {
                Text("¡Listo!", style = GameUi.text(15.sp, GameUi.Success))
            }
        }
    }
}
