package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameUi

/**
 * Pestaña de texto sobre una superficie oscura: dorada y con borde dorado si está [selected]. Para
 * filas de pestañas (cada una con `Modifier.weight(1f)`), como las del cajón del bioma o las de la
 * barra lateral del combate.
 */
@Composable
fun TabChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Text(
        text,
        style = GameUi.text(12.sp, if (selected) GameUi.Gold else GameUi.TextMuted),
        maxLines = 1,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(shape)
            .background(GameUi.Raised)
            .border(2.dp, if (selected) GameUi.Gold else GameUi.SurfaceEdge, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
    )
}
