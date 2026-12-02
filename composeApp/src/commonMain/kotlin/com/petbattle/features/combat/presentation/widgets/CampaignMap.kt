package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.gameIcon
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.CampaignNode
import com.petbattle.shared_features.pet_species.presentation.label
import kotlin.math.sin

/** Separación en el mapa entre un punto del recorrido y el siguiente. */
private val StageGap = 64.dp
private val BossGap = 110.dp
private val BossSize = 96.dp
private val StageSize = 30.dp

/**
 * Campaña (partida normal), a pantalla completa: un **mapa** que se desplaza de lado con el
 * recorrido entero (CampaignCatalog.nodes). Los **jefes** se ven en grande (el pájaro al que te
 * enfrentarás, con un icono pequeño de su elemento, sin decir qué habilidad enseña) y los
 * **escenarios intermedios**, con marcadores pequeños; un trazado los une (dorado lo recorrido).
 * Los superados (hasta [progress]) se pueden repetir, el siguiente está disponible y el resto,
 * bloqueados. Tocar uno disponible lo elige ([onPick], con su índice); la X vuelve ([onBack]).
 */
@Composable
fun CampaignMap(progress: Int, onPick: (Int) -> Unit, onBack: () -> Unit) {
    PlatformBackHandler(onBack)
    val nodes = CampaignCatalog.nodes
    // Posición horizontal de cada punto (los jefes, con más sitio).
    val xs = remember(nodes) {
        var x = 90.dp
        nodes.map { node ->
            val gap = if (node.isBoss) BossGap else StageGap
            x += gap / 2
            val at = x
            x += gap / 2
            at
        }
    }
    val totalWidth = xs.last() + 140.dp
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    LaunchedEffect(Unit) {
        // Empieza mostrando el punto en el que vas.
        val current = xs[progress.coerceIn(0, nodes.lastIndex)]
        scroll.scrollTo(with(density) { (current - 200.dp).roundToPx() }.coerceAtLeast(0))
    }
    val bosses = progress.coerceAtMost(nodes.size).let { cleared -> nodes.take(cleared).count { it.isBoss } }

    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF2F5D3A), Color(0xFF6F8F45), Color(0xFF3E5A2C))),
        ),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().horizontalScroll(scroll)) {
            val height = maxHeight
            /** Altura del trazado en cada punto: sube y baja como un camino. */
            fun y(i: Int): Dp = height * 0.55f + height * 0.2f * sin(i * 0.55).toFloat()
            Box(Modifier.width(totalWidth).fillMaxHeight()) {
                // El camino: dorado lo superado, discontinuo lo que queda.
                Canvas(Modifier.width(totalWidth).fillMaxHeight()) {
                    for (i in 1 until nodes.size) {
                        val from = Offset(xs[i - 1].toPx(), y(i - 1).toPx())
                        val to = Offset(xs[i].toPx(), y(i).toPx())
                        val done = i <= progress
                        drawLine(
                            if (done) Color(0xFFFFD54F) else Color(0xCCF3E3C8), from, to,
                            strokeWidth = (if (done) 7.dp else 5.dp).toPx(), cap = StrokeCap.Round,
                            pathEffect = if (done) null else PathEffect.dashPathEffect(floatArrayOf(14f, 12f)),
                        )
                    }
                }
                for (node in nodes) {
                    val size = if (node.isBoss) BossSize else StageSize
                    val open = node.index <= progress
                    Box(Modifier.offset(xs[node.index] - size / 2, y(node.index) - size / 2)) {
                        if (node.isBoss) BossMarker(node, size, cleared = node.index < progress, current = node.index == progress, open = open) { onPick(node.index) }
                        else StageMarker(node, size, cleared = node.index < progress, current = node.index == progress, open = open) { onPick(node.index) }
                    }
                }
            }
        }

        // Arriba: la X, el título y lo que llevas.
        Row(Modifier.safeDrawingPadding().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            WoodIconButton(GameIcon.Close, "Volver", onBack, size = 44.dp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Campaña", style = GameUi.text(22.sp))
                Text("Jefes vencidos: $bosses de ${CampaignCatalog.levels.size}", style = GameUi.text(12.sp, GameUi.Gold))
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
        Text(
            species.label + if (cleared) " ✓" else "",
            style = GameUi.text(12.sp, if (cleared) GameUi.Gold else if (open) Color.White else Color(0xFFBDB5A8)),
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(y = (-12).dp),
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
        Text("${node.stage}", style = GameUi.text(11.sp, if (cleared || current) GameUi.WoodDark else Color(0xFFBDB5A8)))
    }
}
