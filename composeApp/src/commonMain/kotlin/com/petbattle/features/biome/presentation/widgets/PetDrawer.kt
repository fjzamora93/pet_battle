package com.petbattle.features.biome.presentation.widgets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.WoodIconButton

/** Botón de la flecha que abre y cierra el cajón. */
val PetDrawerArrowSize: Dp = 40.dp

/** Botones de dentro del cajón (libro de habilidades y plumas). */
private val DrawerButtonSize = 56.dp

/** Lo que ocupan abajo a la derecha los botones del cajón abierto (la escena deja ese hueco libre). */
val PetDrawerButtonsWidth: Dp = DrawerButtonSize * 2 + 16.dp

/**
 * Cajón de la derecha del bioma: arriba, los estados y stats de la mascota seleccionada
 * ([stats], el StatsPanel); abajo, el libro de habilidades ([onSkills], null si no hay mascota que
 * los tenga) y la bolsa de plumas coleccionables ([onFeathers]). Empieza abierto ([open]) y se
 * cierra con la flecha del lateral, que queda sola en el borde para volver a abrirlo.
 */
@Composable
fun PetDrawer(
    open: Boolean,
    onToggle: () -> Unit,
    onSkills: (() -> Unit)?,
    onFeathers: () -> Unit,
    modifier: Modifier = Modifier,
    stats: @Composable ColumnScope.() -> Unit,
) {
    // La flecha apunta hacia donde se mueve el cajón: a la derecha para cerrarlo, a la izquierda para abrirlo.
    val turn by animateFloatAsState(if (open) -90f else 90f)
    Row(modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
        WoodIconButton(
            GameIcon.ArrowDown, if (open) "Cerrar el panel" else "Abrir el panel", onToggle,
            Modifier.rotate(turn), size = PetDrawerArrowSize,
        )
        AnimatedVisibility(
            open,
            enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
            exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(),
        ) {
            Column(
                Modifier.fillMaxHeight().padding(start = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                // Los estados ocupan lo que necesiten, sin tapar los botones de abajo (si no caben, hacen scroll).
                Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.End) { stats() }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WoodIconButton(GameIcon.Plumage, "Bolsa de plumas", onFeathers, size = DrawerButtonSize)
                    onSkills?.let { WoodIconButton(GameIcon.Skills, "Habilidades", it, size = DrawerButtonSize) }
                }
            }
        }
    }
}
