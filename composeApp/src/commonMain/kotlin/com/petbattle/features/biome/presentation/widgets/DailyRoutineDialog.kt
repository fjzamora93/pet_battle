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
import com.petbattle.design_system.components.TreasureChest
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.chestPrizes
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.shared_features.pet_status.domain.DailyRules
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.presentation.description
import com.petbattle.shared_features.pet_status.presentation.label

/**
 * La rutina diaria (DailyRules): las tres tareas de hoy con lo que llevas, la racha y su próximo
 * premio, los cofres por abrir, en su ventana ([DailyChestDialog]; [onOpenChest] abre uno y devuelve lo que traía) y las barras de
 * energía guardadas.
 */
@Composable
fun DailyRoutineDialog(gameState: GameStateEntity, onOpenChest: () -> ChestReward?, onDismiss: () -> Unit) {
    var opening by remember { mutableStateOf(false) }
    if (opening) DailyChestDialog(onOpenChest) { opening = false }
    GameDialog(onDismiss = onDismiss, title = "Rutina diaria", maxWidth = 440.dp) {
        // Ya sobre la superficie oscura del diálogo: secciones sin cajas, separadas por una raya.
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val daily = gameState.daily
            if (daily == null) {
                Text("Las tareas de hoy aún no han salido.", style = GameUi.bodyText(14.sp))
            } else {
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
            Text("Racha: $streak ${if (streak == 1) "día" else "días"}", style = GameUi.bodyText(14.sp, GameUi.Gold))
            val next = DailyRules.nextPrizeDay(streak)
            Text(
                "Premio a los $next días: ${DailyRules.streakPrize(next).description()}",
                style = GameUi.noteText(13.sp),
            )
            if (gameState.energyBars > 0) {
                Text("Barras de energía: ${gameState.energyBars}", style = GameUi.noteText(13.sp))
            }
        }
        val chests = gameState.chests.size
        if (chests > 0) {
            WoodButton(
                if (chests == 1) "Abrir el cofre" else "Abrir un cofre (tienes $chests)",
                { opening = true },
                icon = GameIcon.Coin,
            )
        }
    }
}

/** El cofre de la rutina: se toca, se abre con su animación (TreasureChest) y enseña lo que traía. */
@Composable
internal fun DailyChestDialog(onOpenChest: () -> ChestReward?, onDismiss: () -> Unit) {
    var reward by remember { mutableStateOf<ChestReward?>(null) }
    val open = { if (reward == null) reward = onOpenChest() }
    GameDialog(
        onDismiss = onDismiss,
        title = if (reward == null) "Cofre de la rutina" else "¡Has ganado!",
        maxWidth = 460.dp,
        actions = { if (reward == null) WoodButton("Abrir", open, icon = GameIcon.Coin) else WoodButton("¡Genial!", onDismiss) },
    ) {
        TreasureChest(reward != null, reward?.let(::chestPrizes).orEmpty(), open)
    }
}

/** Raya fina entre secciones (en lugar de una caja para cada una). */
@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(GameUi.SurfaceEdge))
}
