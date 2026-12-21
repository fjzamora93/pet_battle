package com.petbattle.features.biome.presentation.widgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel

/** Ancho del cajón abierto (sin la flecha). */
val PetDrawerWidth: Dp = 272.dp

/** Botón de la flecha que abre y cierra el cajón. */
private val ArrowSize = 40.dp

/** Lado de los botones que flotan abajo a la derecha, encima del cajón (plumas y libro). */
val PetDrawerButtonSize: Dp = 56.dp

/**
 * Cajón de la derecha del bioma, de todo el alto de la pantalla y pegado a su borde, con los
 * estados y stats de la mascota seleccionada ([stats], el StatsPanel, que lo llena). La flecha de su
 * lateral izquierdo lo abre y lo cierra en horizontal ([onToggle]); cerrado solo queda la flecha en
 * el borde. [revealed] es cuánto se ve de él (de 0 a [PetDrawerWidth], animado por quien llama: la
 * escena lo usa para mover la cámara). Los botones de plumas y libro no son suyos: flotan siempre
 * encima, abajo a la derecha (BiomeScreen).
 */
@Composable
fun PetDrawer(
    open: Boolean,
    revealed: Dp,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    stats: @Composable () -> Unit,
) {
    // La flecha apunta hacia donde se moverá el cajón: a la derecha para cerrarlo, a la izquierda para abrirlo.
    val turn by animateFloatAsState(if (open) -90f else 90f)
    Row(modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
        WoodIconButton(
            GameIcon.ArrowDown, if (open) "Cerrar el panel" else "Abrir el panel", onToggle,
            Modifier.padding(end = 4.dp).rotate(turn), size = ArrowSize,
        )
        // Solo se ve la parte ya abierta; el panel, siempre de su ancho, entra desde el borde.
        Box(Modifier.width(revealed).fillMaxHeight().clipToBounds()) {
            if (revealed > 0.dp) {
                WoodPanel(
                    Modifier.wrapContentWidth(Alignment.Start, unbounded = true).width(PetDrawerWidth).fillMaxHeight(),
                    shape = RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp),
                ) {
                    Box(
                        Modifier.fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                            .padding(2.dp),
                    ) { stats() }
                }
            }
        }
    }
}
