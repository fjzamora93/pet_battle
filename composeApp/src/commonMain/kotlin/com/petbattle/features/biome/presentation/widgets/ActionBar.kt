package com.petbattle.features.biome.presentation.widgets

import com.petbattle.design_system.components.TutorialTarget
import com.petbattle.design_system.components.ArrowSide
import com.petbattle.design_system.components.tutorialTarget
import com.petbattle.design_system.components.LocalTutorialTargets
import com.petbattle.design_system.components.tutorialPointer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import androidx.compose.foundation.layout.BoxWithConstraints

/** Ancho que ocupa la columna de acciones (la escena deja ese hueco libre a la izquierda). */
val ActionBarWidth: Dp = 90.dp

/** Botones de cuidados (todos en su tarjeta, también el señuelo) y el de combatir, que destaca más grande. */
private val CareButtonSize = 42.dp
private val CareButtonMinSize = 30.dp
private val CareSpacing = 5.dp

/** Del borde de la tarjeta a sus botones: el marco del panel (3) y su relleno (6). */
private val CardInset = 9.dp
private val CombatButtonSize = 72.dp

/**
 * Acciones: columna abajo a la izquierda. Arriba, en una misma tarjeta, los **cuidados**
 * (alimentar, dormir, limpiar, la barra de energía si hay y el minijuego del **señuelo**), para que
 * se vean como algo aparte del combate; debajo, más grande, el botón de **combatir** (espadas
 * cruzadas sobre un escudo), que lleva al combate. Si no cabe en el alto que le dan (la barra de
 * arriba queda fuera de él), los botones de la tarjeta se encogen para no solaparse con ella.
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
    /** Si el señuelo se puede usar ahora: mientras entrena una mejora, sale apagado con el reloj de arena. */
    decoyEnabled: Boolean = true,
    /** Barras de energía guardadas (rutina diaria); con alguna sale su botón, con la cantidad. */
    energyBars: Int = 0,
    /** Usa una barra de energía con [pet]. */
    onEnergyBar: () -> Unit = {},
) {
    val sleeping = pet.needs.isSleeping
    val food = (handTool as? HandTool.FoodItem)?.food
    BoxWithConstraints(modifier) {
        val count = 3 + (if (energyBars > 0) 1 else 0) + (if (onDecoy != null) 1 else 0)
        // Alto fijo: márgenes (4 + 4), relleno de la tarjeta (6 + 6), hueco hasta combatir (10) y combatir.
        val fixed = 30.dp + CombatButtonSize + CareSpacing * (count - 1)
        val size = if (constraints.hasBoundedHeight) ((maxHeight - fixed) / count).coerceIn(CareButtonMinSize, CareButtonSize) else CareButtonSize
        Column(Modifier.align(Alignment.BottomStart).padding(4.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box { WoodPanel {
                Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(CareSpacing)) {
                    // Con comida en la mano, el botón muestra cuál es.
                    WoodIconButton(food?.icon ?: GameIcon.Feed, "Alimentar", onFeed, size = size, selected = food != null)
                    WoodIconButton(
                        if (sleeping) GameIcon.Wake else GameIcon.Sleep, if (sleeping) "Despertar" else "Dormir", onToggleSleep,
                        size = size,
                    )
                    WoodIconButton(GameIcon.Wash, "Limpiar", onClean, size = size, selected = handTool == HandTool.Water)
                    // Barra de energía: llena la energía al momento (se ganan en el cofre de la rutina diaria).
                    if (energyBars > 0) {
                        Box {
                            WoodIconButton(GameIcon.Energy, "Barra de energía", onEnergyBar, size = size)
                            OutlinedText("$energyBars", GameUi.title(13.sp), Modifier.align(Alignment.BottomEnd))
                        }
                    }
                    // El señuelo: práctica de puntería con las habilidades equipadas.
                    onDecoy?.let {
                        WoodIconButton(
                            GameIcon.Decoy, if (decoyEnabled) "Señuelo" else "Señuelo (entrenando una mejora)",
                            it.takeIf { decoyEnabled }, size = size, badge = GameIcon.Hourglass.takeIf { !decoyEnabled },
                        )
                    }
                }
            }
                // Lo que señala el tutorial en la tarjeta va encima de ella, que recorta lo que se sale.
                val targets = LocalTutorialTargets.current
                val pointed = if (TutorialTarget.feed in targets) 0 else if (TutorialTarget.wake in targets) 1 else if (TutorialTarget.decoy in targets && onDecoy != null) count - 1 else null
                if (pointed != null) {
                    Box(Modifier.offset(x = CardInset, y = CardInset + (size + CareSpacing) * pointed).size(size).tutorialPointer(true, ArrowSide.right))
                }
            }
            WoodIconButton(GameIcon.Combat, "Combatir", onFight, Modifier.tutorialTarget(TutorialTarget.fight, ArrowSide.right), size = CombatButtonSize)
        }
    }
}
