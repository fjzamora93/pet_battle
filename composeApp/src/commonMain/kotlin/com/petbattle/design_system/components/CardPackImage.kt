package com.petbattle.design_system.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.species_cards.domain.CardPack

/** Los dos colores del envoltorio de cada paquete (arriba y abajo). */
private val CardPack.colors: Pair<Color, Color>
    get() = when (this) {
        CardPack.normal -> Color(0xFF6CC0F0) to Color(0xFF2B6FA8)
        CardPack.special -> Color(0xFFC08BF5) to Color(0xFF6A35A8)
        CardPack.legendary -> Color(0xFFFFD65C) to Color(0xFFC9731A)
    }

/** Un paquete de cartas cerrado: un sobre brillante de su color, con los bordes de arriba y abajo dentados. */
@Composable
fun CardPackImage(pack: CardPack, height: Dp, modifier: Modifier = Modifier) {
    val (top, bottom) = pack.colors
    Box(modifier.size(height * 0.72f, height), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val line = 2.dp.toPx()
            val teeth = 8
            val tooth = size.height * 0.05f
            val step = (size.width - 2 * line) / (teeth * 2)
            val wrapper = Path().apply {
                moveTo(line, line + tooth)
                for (i in 1..teeth * 2) lineTo(line + step * i, if (i % 2 == 1) line else line + tooth)
                lineTo(size.width - line, size.height - line - tooth)
                for (i in teeth * 2 - 1 downTo 0) lineTo(line + step * i, if (i % 2 == 1) size.height - line else size.height - line - tooth)
                close()
            }
            drawPath(wrapper, Brush.verticalGradient(listOf(top, bottom)))
            // Un reflejo en diagonal y los dos pliegues del sobre.
            val shine = Path().apply {
                moveTo(size.width * 0.16f, size.height * 0.16f)
                lineTo(size.width * 0.36f, size.height * 0.16f)
                lineTo(size.width * 0.20f, size.height * 0.84f)
                lineTo(size.width * 0.10f, size.height * 0.84f)
                close()
            }
            drawPath(shine, Color.White.copy(alpha = 0.28f))
            for (y in listOf(0.14f, 0.86f)) {
                drawLine(GameUi.Outline.copy(alpha = 0.45f), Offset(line, size.height * y), Offset(size.width - line, size.height * y), line * 0.7f)
            }
            drawPath(wrapper, GameUi.Outline, style = Stroke(line * 1.3f))
        }
        GameIconImage(GameIcon.Cards, height * 0.46f)
    }
}
