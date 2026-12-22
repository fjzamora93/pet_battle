package com.petbattle.design_system.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.composed
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi

/** Radio de las esquinas de las pestañas y de la página. */
private val TabRadius = 10.dp

/** Hueco entre pestañas. */
private val TabGap = 3.dp

/** Grosor del borde de pestañas y página. */
private val TabStroke = 1.5.dp

/** Cuánto más bajas quedan las pestañas no elegidas (como si estuvieran detrás). */
private val TabSink = 5.dp

/** Color de las pestañas de detrás: más oscuro que la página. */
private val TabBack = Color(0xFF261910)

/**
 * Pestañas **de carpeta**: una fila de lengüetas con las esquinas de arriba redondeadas pegada a
 * una página. La elegida, con el borde dorado de acento, es del mismo color que la página y se funde con ella (su borde no la
 * cierra por abajo: el borde de arriba de la página se corta bajo ella); las demás quedan más
 * bajas, más oscuras y detrás, con el borde de la página por delante. [content] es la página de la
 * pestaña [selected] (de [labels]); tocar una lengüeta llama a [onSelect] con su índice.
 */
@Composable
fun FolderTabs(
    labels: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val page = GameUi.Raised
    val edge = GameUi.SurfaceEdge
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(TabGap),
            verticalAlignment = Alignment.Bottom,
        ) {
            labels.forEachIndexed { i, label ->
                val on = i == selected
                Text(
                    label,
                    style = GameUi.text(13.sp, if (on) GameUi.Gold else GameUi.TextMuted),
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = if (on) 0.dp else TabSink)
                        .drawBehind { drawTab(if (on) page else TabBack, if (on) GameUi.Gold else edge) }
                        .clip(RoundedCornerShape(topStart = TabRadius, topEnd = TabRadius))
                        .clickable { onSelect(i) }
                        .padding(vertical = if (on) 7.dp else 5.dp, horizontal = 4.dp),
                )
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .drawBehind { drawPage(page, edge, labels.size, selected) }
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

/** Una lengüeta: relleno [fill] con las esquinas de arriba redondeadas y borde [edge] por arriba y los lados (abierta por abajo). */
private fun DrawScope.drawTab(fill: Color, edge: Color) {
    val s = TabStroke.toPx()
    val r = TabRadius.toPx()
    val w = size.width
    val h = size.height
    val half = s / 2
    val outline = Path().apply {
        moveTo(half, h)
        lineTo(half, r)
        arcTo(Rect(half, half, half + 2 * (r - half), half + 2 * (r - half)), 180f, 90f, false)
        lineTo(w - r, half)
        arcTo(Rect(w - half - 2 * (r - half), half, w - half, half + 2 * (r - half)), 270f, 90f, false)
        lineTo(w - half, h)
    }
    val body = Path().apply {
        addPath(outline)
        close()
    }
    drawPath(body, fill)
    drawPath(outline, edge, style = Stroke(s))
}

/**
 * La página: relleno [fill] con las esquinas de abajo redondeadas y borde [edge] por los lados,
 * abajo y arriba, salvo bajo la lengüeta [selected] de las [count] (por ahí sigue la pestaña).
 */
private fun DrawScope.drawPage(fill: Color, edge: Color, count: Int, selected: Int) {
    val s = TabStroke.toPx()
    val r = TabRadius.toPx()
    val gap = TabGap.toPx()
    val w = size.width
    val h = size.height
    val half = s / 2
    val outline = Path().apply {
        moveTo(half, 0f)
        lineTo(half, h - r)
        arcTo(Rect(half, h - half - 2 * (r - half), half + 2 * (r - half), h - half), 180f, -90f, false)
        lineTo(w - r, h - half)
        arcTo(Rect(w - half - 2 * (r - half), h - half - 2 * (r - half), w - half, h - half), 90f, -90f, false)
        lineTo(w - half, 0f)
    }
    drawPath(Path().apply { addPath(outline); close() }, fill)
    drawPath(outline, edge, style = Stroke(s))
    // Borde de arriba, cortado bajo la lengüeta elegida (las lengüetas reparten el ancho a partes iguales).
    val tab = (w - gap * (count - 1)) / count
    val left = selected * (tab + gap)
    val right = left + tab
    if (selected > 0) drawLine(edge, Offset(0f, half), Offset(left + s, half), s)
    if (selected < count - 1) drawLine(edge, Offset(right - s, half), Offset(w, half), s)
}

/**
 * Pestaña de carpeta **lateral**, pegada por su derecha a una página que está a su derecha (como
 * las del cajón del bioma): esquinas de la izquierda redondeadas. Con [merged] (la elegida, con la
 * página a la vista) es del color de la página, con el borde dorado de acento, y queda abierta por la derecha, fundida con ella
 * (la página corta ahí su borde: [sideFolderPage]); si no, más oscura, cerrada y metida
 * [TabSink] hacia la derecha, como detrás.
 */
fun Modifier.sideFolderTab(merged: Boolean): Modifier =
    padding(start = if (merged) 0.dp else TabSink)
        .drawBehind { drawSideTab(if (merged) GameUi.Raised else TabBack, if (merged) GameUi.Gold else GameUi.SurfaceEdge, merged) }
        .clip(RoundedCornerShape(topStart = TabRadius, bottomStart = TabRadius))

/**
 * La página de unas pestañas laterales ([sideFolderTab]), pegada al borde derecho de la pantalla:
 * del color de la pestaña elegida, con las esquinas de la izquierda redondeadas y borde arriba, a la
 * izquierda y abajo (la derecha es el borde de la pantalla). [cut] es el tramo del borde izquierdo
 * (de arriba abajo, en píxeles desde lo alto de la página) por el que sigue la pestaña elegida; null: ninguno.
 */
private fun Modifier.sideFolderPage(cut: () -> Pair<Float, Float>?): Modifier =
    drawBehind { drawSidePage(GameUi.Raised, GameUi.SurfaceEdge, cut()) }


private fun DrawScope.drawSideTab(fill: Color, edge: Color, merged: Boolean) {
    val s = TabStroke.toPx()
    val r = TabRadius.toPx()
    val w = size.width
    val h = size.height
    val half = s / 2
    val d = 2 * (r - half)
    val outline = Path().apply {
        moveTo(w, half)
        lineTo(r, half)
        arcTo(Rect(half, half, half + d, half + d), 270f, -90f, false)
        lineTo(half, h - r)
        arcTo(Rect(half, h - half - d, half + d, h - half), 180f, -90f, false)
        lineTo(w, h - half)
    }
    drawPath(Path().apply { addPath(outline); close() }, fill)
    drawPath(outline, edge, style = Stroke(s))
    // Sin fundirse con la página, también cerrada por la derecha.
    if (!merged) drawLine(edge, Offset(w - half, 0f), Offset(w - half, h), s)
}

private fun DrawScope.drawSidePage(fill: Color, edge: Color, cut: Pair<Float, Float>?) {
    val s = TabStroke.toPx()
    val r = TabRadius.toPx()
    val w = size.width
    val h = size.height
    val half = s / 2
    val d = 2 * (r - half)
    val body = Path().apply {
        moveTo(w, half)
        lineTo(r, half)
        arcTo(Rect(half, half, half + d, half + d), 270f, -90f, false)
        lineTo(half, h - r)
        arcTo(Rect(half, h - half - d, half + d, h - half), 180f, -90f, false)
        lineTo(w, h - half)
        close()
    }
    drawPath(body, fill)
    // Arriba y abajo, con sus esquinas.
    val top = Path().apply {
        moveTo(w, half)
        lineTo(r, half)
        arcTo(Rect(half, half, half + d, half + d), 270f, -90f, false)
    }
    val bottom = Path().apply {
        moveTo(half, h - r)
        arcTo(Rect(half, h - half - d, half + d, h - half), 180f, -90f, false)
        lineTo(w, h - half)
    }
    drawPath(top, edge, style = Stroke(s))
    drawPath(bottom, edge, style = Stroke(s))
    // El borde izquierdo, cortado por donde sigue la pestaña elegida.
    val from = r
    val to = h - r
    if (cut == null || cut.second <= from || cut.first >= to) {
        drawLine(edge, Offset(half, from), Offset(half, to), s)
    } else {
        if (cut.first > from) drawLine(edge, Offset(half, from), Offset(half, cut.first), s)
        if (cut.second < to) drawLine(edge, Offset(half, cut.second), Offset(half, to), s)
    }
}

/**
 * Estado de unas pestañas de carpeta laterales: dónde está (en la pantalla) la pestaña elegida y
 * dónde empieza la página, para que la página corte su borde justo por donde sigue la pestaña.
 */
@Stable
class SideFolderState {
    internal var tabSpan by mutableStateOf<Pair<Float, Float>?>(null)
    internal var pageTop by mutableStateOf(0f)
}

@Composable
fun rememberSideFolderState(): SideFolderState = remember { SideFolderState() }

/**
 * La columna de pestañas de carpeta laterales, a la izquierda de su página: arriba [top] (p. ej. la
 * flecha de plegar, que ocupa solo lo suyo) y debajo [count] lengüetas que se reparten **todo el
 * alto** que queda. La [selected] se funde con la página si [merged] (la página a la vista); cada
 * lengüeta dibuja [tab] (su icono) y tocarla llama a [onSelect]. La página va con
 * [sideFolderPage] y el mismo [state].
 */
@Composable
fun SideFolderRail(
    count: Int,
    selected: Int,
    merged: Boolean,
    state: SideFolderState,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    top: @Composable ColumnScope.() -> Unit = {},
    tab: @Composable BoxScope.(index: Int, merged: Boolean) -> Unit,
) {
    Column(
        modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        top()
        for (i in 0 until count) {
            val on = merged && i == selected
            Box(
                Modifier.fillMaxWidth().weight(1f)
                    .then(
                        if (i == selected) Modifier.onGloballyPositioned {
                            val y = it.positionInRoot().y
                            state.tabSpan = y to y + it.size.height
                        } else Modifier,
                    )
                    .sideFolderTab(on)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { tab(i, on) }
        }
    }
}

/**
 * La página de unas pestañas laterales ([SideFolderRail] con el mismo [state]): corta su borde
 * izquierdo por donde sigue la pestaña elegida si [merged].
 */
fun Modifier.sideFolderPage(state: SideFolderState, merged: Boolean): Modifier = composed {
    val stroke = with(LocalDensity.current) { TabStroke.toPx() }
    onGloballyPositioned { state.pageTop = it.positionInRoot().y }
        .sideFolderPage { state.tabSpan?.takeIf { merged }?.let { (a, b) -> (a - state.pageTop + stroke) to (b - state.pageTop - stroke) } }
}
