package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.petbattle.design_system.GameUi

/**
 * Texto con **contorno** oscuro (como los rótulos de los juegos): se lee sobre cualquier fondo,
 * también sobre la madera clara. Para títulos y etiquetas de botones; los textos largos van en una
 * superficie oscura (InsetPanel) con GameUi.bodyText. Se dibuja dos veces: el contorno ([outline],
 * de [outlineWidth] px) y encima el relleno.
 */
@Composable
fun OutlinedText(
    text: String,
    style: TextStyle = GameUi.title(),
    modifier: Modifier = Modifier,
    outline: Color = GameUi.Outline,
    outlineWidth: Float = 5f,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    Box(modifier) {
        Text(
            text,
            style = style.copy(color = outline, shadow = null, drawStyle = Stroke(width = outlineWidth, join = StrokeJoin.Round)),
            textAlign = textAlign, maxLines = maxLines, overflow = overflow,
        )
        Text(text, style = style.copy(shadow = null), textAlign = textAlign, maxLines = maxLines, overflow = overflow)
    }
}
