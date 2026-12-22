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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.SideFolderRail
import com.petbattle.design_system.components.rememberSideFolderState
import com.petbattle.design_system.components.sideFolderPage
import com.petbattle.design_system.components.PetPanelTab

/** Ancho del cajón abierto (sin la flecha). */
val PetDrawerWidth: Dp = 272.dp

/** Botón de la flecha que abre y cierra el cajón (arriba de las pestañas, más pequeño que ellas). */
private val ArrowSize = 32.dp

/** Lado del icono de cada pestaña. */
private val TabIconSize = 30.dp

/** Ancho de la columna de pestañas, a la izquierda del cajón (siempre a la vista, abierto o cerrado). */
val PetDrawerRailWidth: Dp = 54.dp

/**
 * Cajón de la derecha del bioma, de todo el alto de la pantalla y pegado a su borde, con la mascota
 * seleccionada ([content], el StatsPanel, que lo llena). A su izquierda, siempre a la vista, una
 * columna de **pestañas de carpeta**: arriba del todo la flecha (más pequeña) que lo abre y lo cierra
 * en horizontal ([onToggle]) y debajo una lengüeta con icono por cada una del panel ([tabs]:
 * necesidades, combate e info). Con el cajón abierto, la elegida ([tab]) se funde con la página
 * (FolderTabs: SideFolderRail y sideFolderPage); las demás quedan detrás. Tocar una pestaña la elige y, si estaba
 * cerrado, lo abre ([onTab]). [revealed] es cuánto se ve del panel (de 0 a [PetDrawerWidth], animado
 * por quien llama: la escena lo usa para mover la cámara).
 */
@Composable
fun PetDrawer(
    open: Boolean,
    revealed: Dp,
    onToggle: () -> Unit,
    tabs: List<PetPanelTab>,
    tab: PetPanelTab,
    onTab: (PetPanelTab) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    // La flecha apunta hacia donde se moverá el cajón: a la derecha para cerrarlo, a la izquierda para abrirlo.
    val turn by animateFloatAsState(if (open) -90f else 90f)
    val folder = rememberSideFolderState()
    Row(modifier.fillMaxHeight()) {
        // Las pestañas se reparten todo el alto que deja la flecha (que ocupa solo lo suyo).
        SideFolderRail(
            count = tabs.size, selected = tabs.indexOf(tab), merged = open, state = folder,
            onSelect = { onTab(tabs[it]) },
            modifier = Modifier.width(PetDrawerRailWidth)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                .padding(top = 8.dp, bottom = 8.dp),
            top = {
                WoodIconButton(
                    GameIcon.ArrowDown, if (open) "Cerrar el panel" else "Abrir el panel", onToggle,
                    Modifier.rotate(turn).padding(bottom = 6.dp), size = ArrowSize,
                )
            },
        ) { i, merged ->
            GameIconImage(tabs[i].icon, TabIconSize, Modifier.alpha(if (merged) 1f else 0.7f), tabs[i].label)
        }
        // Solo se ve la parte ya abierta; el panel, siempre de su ancho, entra desde el borde.
        Box(Modifier.width(revealed).fillMaxHeight().clipToBounds()) {
            if (revealed > 0.dp) {
                // La página de la carpeta: su borde izquierdo se corta donde sigue la pestaña elegida.
                Box(
                    Modifier.wrapContentWidth(Alignment.Start, unbounded = true).width(PetDrawerWidth).fillMaxHeight()
                        .sideFolderPage(folder, merged = open),
                ) {
                    Box(
                        Modifier.fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                            .padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                    ) { content() }
                }
            }
        }
    }
}
