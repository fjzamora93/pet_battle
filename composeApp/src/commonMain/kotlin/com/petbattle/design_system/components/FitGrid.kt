package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min

/**
 * Casillas de [items] que **caben todas a la vista, sin desplazarse**, en el sitio que le den: en una fila si se
 * puede y, si son muchas, en varias, con las casillas más pequeñas (de [maxTile] a [minTile] de ancho). Una casilla de
 * ancho w mide [heightPerWidth] × w + [extraHeight] de alto. Si así no caben, pasan todas a ser **compactas**: cuadradas,
 * de [minTile] a [minCompact] de lado ([tile] recibe true). Solo si ni así caben (más de 50 mascotas), se desplaza.
 */
@Composable
fun <T> FitGrid(
    items: List<T>,
    maxTile: Dp,
    minTile: Dp,
    minCompact: Dp,
    heightPerWidth: Float,
    extraHeight: Dp,
    modifier: Modifier = Modifier,
    gap: Dp = 6.dp,
    tile: @Composable (T, Dp, Boolean) -> Unit,
) {
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        if (items.isEmpty()) return@BoxWithConstraints
        /** Lo más ancha que puede ser una casilla con [columns] columnas para que quepan todas. */
        fun widthWith(columns: Int, compact: Boolean = false): Dp {
            val rows = (items.size + columns - 1) / columns
            val byWidth = (maxWidth - gap * (columns - 1)) / columns
            val rowHeight = (maxHeight - gap * (rows - 1)) / rows
            val byHeight = if (compact) rowHeight else (rowHeight - extraHeight) / heightPerWidth
            return min(min(byWidth, byHeight), if (compact) minTile else maxTile)
        }
        // A igual tamaño, menos filas (más columnas).
        val options = items.size downTo 1
        val roomy = options.maxBy { widthWith(it) }
        val compact = widthWith(roomy) < minTile
        val best = if (compact) options.maxBy { widthWith(it, true) } else roomy
        val fits = !compact || widthWith(best, true) >= minCompact
        val columns = if (fits) best else ((maxWidth + gap) / (minCompact + gap)).toInt().coerceAtLeast(1)
        val width = if (fits) widthWith(best, compact) else minCompact
        Column(
            if (fits) Modifier else Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(gap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (row in items.chunked(columns)) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) { for (item in row) tile(item, width, compact) }
            }
        }
    }
}
