package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.WoodButton
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.shared_features.pet_status.domain.DailyRules
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.presentation.description
import com.petbattle.shared_features.pet_status.presentation.label

/**
 * La rutina diaria (DailyRules): las tres tareas de hoy con lo que llevas, la racha y su próximo
 * premio, los cofres por abrir ([onOpenChest] abre uno y devuelve lo que traía) y las barras de
 * energía guardadas.
 */
@Composable
fun DailyRoutineDialog(gameState: GameStateEntity, onOpenChest: () -> ChestReward?, onDismiss: () -> Unit) {
    var opened by remember { mutableStateOf<ChestReward?>(null) }
    GameDialog(onDismiss = onDismiss, title = "Rutina diaria", maxWidth = 440.dp) {
        // Ya sobre la superficie oscura del diálogo: secciones sin cajas, separadas por una raya.
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val daily = gameState.daily
            if (daily == null) {
                Text("Las tareas de hoy aún no han salido.", style = GameUi.bodyText(14.sp))
            } else {
                Text("Haz las tres para ganar un cofre:", style = GameUi.noteText(13.sp))
                for (task in daily.tasks) {
                    Text(
                        (if (task.done) "✓ " else "• ") + task.kind.label + "  (${task.progress}/${task.kind.target})",
                        style = GameUi.bodyText(14.sp, if (task.done) GameUi.Green else GameUi.TextLight),
                    )
                }
            }
        }
        Divider()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val streak = gameState.streak
            Text("Racha: $streak ${if (streak == 1) "día" else "días"} seguidos", style = GameUi.bodyText(14.sp, GameUi.Gold))
            val next = DailyRules.nextPrizeDay(streak)
            Text(
                "Próximo premio de racha a los $next días: ${DailyRules.streakPrize(next).description()}",
                style = GameUi.noteText(13.sp),
            )
            Text("Si pierdes un día, la racha se queda a la mitad.", style = GameUi.noteText(12.sp))
            if (gameState.energyBars > 0) {
                Text(
                    "Barras de energía: ${gameState.energyBars} (úsalas con el botón del rayo: llenan la energía al momento)",
                    style = GameUi.noteText(13.sp),
                )
            }
        }
        opened?.let {
            Divider()
            Text("El cofre traía: ${it.description()}", style = GameUi.bodyText(14.sp, GameUi.Gold))
        }
        val chests = gameState.chests.size
        if (chests > 0) {
            WoodButton(
                if (chests == 1) "Abrir el cofre" else "Abrir un cofre (tienes $chests)",
                { opened = onOpenChest() },
                icon = GameIcon.Coin,
            )
        }
    }
}

/** Raya fina entre secciones (en lugar de una caja para cada una). */
@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(GameUi.SurfaceEdge))
}
