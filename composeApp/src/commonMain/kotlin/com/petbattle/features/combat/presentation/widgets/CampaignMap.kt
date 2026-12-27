package com.petbattle.features.combat.presentation.widgets

import com.petbattle.design_system.components.ArrowSide
import com.petbattle.design_system.components.tutorialPointer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.gameIcon
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.CampaignNode
import com.petbattle.shared_features.pet_species.presentation.label

/** Separación en el mapa entre un punto del recorrido y el siguiente. */
private val StageGap = 64.dp
private val BossGap = 110.dp
private val BossSize = 96.dp
private val StageSize = 30.dp

/** Margen a cada lado del camino (cabe medio jefe y su nombre). */
private val SideMargin = 70.dp

/** Distancia entre una fila del zigzag y la siguiente (un jefe con su nombre debajo). */
private val RowHeight = 150.dp

/** Cuánto sale hacia el lado la curva del camino al cambiar de fila (la curva llega a 3/4 de esto). */
private val TurnBulge = 75.dp

/** Altura de la primera fila: deja sitio a la cabecera. */
private val FirstRowY = 140.dp

/**
 * Coloca los [nodes] en **zigzag** dentro de un ancho [width]: de izquierda a derecha hasta el
 * borde, baja una fila y vuelve hacia la izquierda, y así hasta el final. Devuelve el centro de
 * cada punto.
 */
private fun zigzag(nodes: List<CampaignNode>, width: Dp): List<Pair<Dp, Dp>> {
    val left = SideMargin
    val right = maxOf(width - SideMargin, left)
    var x = left
    var y = FirstRowY
    var direction = 1
    return nodes.mapIndexed { i, node ->
        if (i > 0) {
            val gap = (if (nodes[i - 1].isBoss) BossGap else StageGap) / 2 + (if (node.isBoss) BossGap else StageGap) / 2
            val next = x + gap * direction
            if (next < left || next > right) {
                // Llega al borde: baja una fila en la misma columna y cambia de sentido.
                y += RowHeight
                direction = -direction
            } else {
                x = next
            }
        }
        x to y
    }
}

/**
 * Campaña (partida normal), a pantalla completa: un **mapa** con el recorrido entero
 * (CampaignCatalog.nodes) en zigzag, que se desplaza en vertical. Los **jefes** se ven en grande
 * (el pájaro al que te enfrentarás, con un icono pequeño de su elemento, sin decir qué habilidad
 * enseña) y los **escenarios intermedios**, con marcadores pequeños; un trazado los une (dorado lo
 * recorrido). Los superados (hasta [progress]) se pueden repetir, el siguiente está disponible y
 * el resto, bloqueados. Tocar uno disponible lo elige ([onPick], con su índice); la X vuelve ([onBack]).
 * Con [only] (el tutorial), solo se puede elegir ese punto, señalado con una flecha.
 */
@Composable
fun CampaignMap(progress: Int, onPick: (Int) -> Unit, onBack: () -> Unit, only: Int? = null, title: String = "Campaña") {
    PlatformBackHandler(onBack)
    val nodes = CampaignCatalog.nodes
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val bosses = progress.coerceAtMost(nodes.size).let { cleared -> nodes.take(cleared).count { it.isBoss } }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF2F5D3A), Color(0xFF6F8F45), Color(0xFF3E5A2C))),
        ),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width = maxWidth
            val viewport = maxHeight
            val points = remember(nodes, width) { zigzag(nodes, width) }
            val totalHeight = points.last().second + RowHeight
            LaunchedEffect(width) {
                // Empieza mostrando el punto en el que vas.
                val current = points[(only ?: progress).coerceIn(0, nodes.lastIndex)].second
                scroll.scrollTo(with(density) { (current - viewport / 2).roundToPx() }.coerceAtLeast(0))
            }
            Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
                Box(Modifier.fillMaxWidth().height(totalHeight)) {
                    // El camino: dorado lo superado, discontinuo lo que queda.
                    Canvas(Modifier.fillMaxWidth().height(totalHeight)) {
                        for (i in 1 until nodes.size) {
                            val from = Offset(points[i - 1].first.toPx(), points[i - 1].second.toPx())
                            val to = Offset(points[i].first.toPx(), points[i].second.toPx())
                            val done = i <= progress
                            val path = Path().apply {
                                moveTo(from.x, from.y)
                                if (from.y == to.y) {
                                    lineTo(to.x, to.y)
                                } else {
                                    // Cambio de fila: una curva hacia el borde, para no cruzar el nombre del jefe.
                                    val side = if (from.x < size.width / 2) -1f else 1f
                                    val bulge = side * TurnBulge.toPx()
                                    cubicTo(from.x + bulge, from.y, to.x + bulge, to.y, to.x, to.y)
                                }
                            }
                            drawPath(
                                path, if (done) Color(0xFFFFD54F) else Color(0xCCF3E3C8),
                                style = Stroke(
                                    width = (if (done) 7.dp else 5.dp).toPx(), cap = StrokeCap.Round,
                                    pathEffect = if (done) null else PathEffect.dashPathEffect(floatArrayOf(14f, 12f)),
                                ),
                            )
                        }
                    }
                    for (node in nodes) {
                        val size = if (node.isBoss) BossSize else StageSize
                        val open = if (only != null) node.index == only else node.index <= progress
                        val (x, y) = points[node.index]
                        Box(Modifier.offset(x - size / 2, y - size / 2).tutorialPointer(node.index == only, if (node.isBoss) ArrowSide.right else ArrowSide.below)) {
                            if (node.isBoss) BossMarker(node, size, cleared = node.index < progress, current = node.index == progress, open = open) { onPick(node.index) }
                            else StageMarker(node, size, cleared = node.index < progress, current = node.index == progress, open = open) { onPick(node.index) }
                        }
                    }
                }
            }
        }

        // Arriba: una franja oscura (el mapa pasa por debajo al desplazarse), la X, el título y lo que llevas.
        Box(
            Modifier.fillMaxWidth().height(110.dp).background(
                Brush.verticalGradient(listOf(Color(0xE0233F2A), Color(0xA0233F2A), Color.Transparent)),
            ),
        )
        Row(Modifier.safeDrawingPadding().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            WoodIconButton(GameIcon.Close, "Volver", onBack, size = 44.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                OutlinedText(title, GameUi.title(24.sp))
                OutlinedText("Jefes vencidos: $bosses de ${CampaignCatalog.levels.size}", GameUi.title(14.sp, GameUi.Gold), outlineWidth = 4f)
            }
        }
    }
}

/** Un jefe: su pájaro en grande dentro de un círculo, con el icono de su elemento y su especie debajo. */
@Composable
private fun BossMarker(node: CampaignNode, size: Dp, cleared: Boolean, current: Boolean, open: Boolean, onClick: () -> Unit) {
    val species = CampaignCatalog.bossSpecies(node.level)
    val element = CampaignCatalog.levels[node.level].element
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (current) GameUi.WoodLight else GameUi.WoodDark)
                .border(if (current) 4.dp else 3.dp, if (current) Color.White else if (cleared) GameUi.Gold else GameUi.Outline, CircleShape)
                .clickable(enabled = open, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            BirdFrame(species, size * 0.82f)
            // Bloqueado: oscurecido (opaco, para que el camino no se vea a través).
            if (!open) Box(Modifier.matchParentSize().background(Color(0x88000000)))
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.offset(y = (-14).dp)) {
            element?.let { GameIconImage(it.gameIcon, 26.dp) }
        }
        // Sobre el mapa: con contorno.
        OutlinedText(
            species.label + if (cleared) " ✓" else "",
            GameUi.title(13.sp, if (cleared) GameUi.Gold else if (open) Color.White else GameUi.TextMuted),
            Modifier.offset(y = (-12).dp),
            textAlign = TextAlign.Center,
            outlineWidth = 4f,
        )
    }
}

/** Un escenario intermedio: un marcador pequeño (dorado si está superado, blanco el siguiente). */
@Composable
private fun StageMarker(node: CampaignNode, size: Dp, cleared: Boolean, current: Boolean, open: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (cleared) GameUi.Gold else if (current) Color.White else if (open) GameUi.WoodDark else Color(0xFF4A3A2A))
            .border(2.dp, GameUi.Outline, CircleShape)
            .clickable(enabled = open, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("${node.stage}", style = if (cleared || current) GameUi.ink(12.sp) else GameUi.text(12.sp, GameUi.TextMuted))
    }
}
