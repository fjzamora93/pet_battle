package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.biome.presentation.game.HandTool
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.OutlinedText
import androidx.compose.foundation.layout.Box

/** Ancho que ocupa la columna de acciones (la escena deja ese hueco libre a la izquierda). */
val ActionBarWidth: Dp = 100.dp

/** Botones de cuidados (dentro de su tarjeta) y el de combatir, que destaca más grande. */
private val CareButtonSize = 50.dp
private val CombatButtonSize = 80.dp

/**
 * Acciones: columna abajo a la izquierda. Arriba, en una misma tarjeta, los **cuidados**
 * (alimentar, dormir y limpiar), para que se vean como algo aparte del combate; debajo, más
 * grande, el botón de **combatir** (espadas cruzadas sobre un escudo), que lleva al combate.
 * Comida y limpieza no van a la mascota seleccionada: ponen una herramienta en la mano
 * ([handTool], con aro dorado) que se usa tocando la escena; pulsar otra vez el botón la suelta.
 * Dormir actúa sobre [pet].
 */
@Composable
fun ActionBar(
    pet: PetEntity,
    handTool: HandTool?,
    onFeed: () -> Unit,
    onToggleSleep: () -> Unit,
    onClean: () -> Unit,
    onFight: () -> Unit,
    modifier: Modifier = Modifier,
    /** Abre el minijuego del señuelo (null: no se muestra el botón). */
    onDecoy: (() -> Unit)? = null,
    /** Barras de energía guardadas (rutina diaria); con alguna sale su botón, con la cantidad. */
    energyBars: Int = 0,
    /** Usa una barra de energía con [pet]. */
    onEnergyBar: () -> Unit = {},
) {
    val sleeping = pet.needs.isSleeping
    val food = (handTool as? HandTool.FoodItem)?.food
    Column(modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        WoodPanel {
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Con comida en la mano, el botón muestra cuál es.
                WoodIconButton(food?.icon ?: GameIcon.Feed, "Alimentar", onFeed, size = CareButtonSize, selected = food != null)
                WoodIconButton(
                    if (sleeping) GameIcon.Wake else GameIcon.Sleep, if (sleeping) "Despertar" else "Dormir", onToggleSleep,
                    size = CareButtonSize,
                )
                WoodIconButton(GameIcon.Wash, "Limpiar", onClean, size = CareButtonSize, selected = handTool == HandTool.Water)
                // Barra de energía: llena la energía al momento (se ganan en el cofre de la rutina diaria).
                if (energyBars > 0) {
                    Box {
                        WoodIconButton(GameIcon.Energy, "Barra de energía", onEnergyBar, size = CareButtonSize)
                        OutlinedText("$energyBars", GameUi.title(14.sp), Modifier.align(Alignment.BottomEnd))
                    }
                }
            }
        }
        // El señuelo: práctica de puntería con las habilidades equipadas.
        onDecoy?.let { WoodIconButton(GameIcon.Decoy, "Señuelo", it, size = CareButtonSize) }
        WoodIconButton(GameIcon.Combat, "Combatir", onFight, size = CombatButtonSize)
    }
}
