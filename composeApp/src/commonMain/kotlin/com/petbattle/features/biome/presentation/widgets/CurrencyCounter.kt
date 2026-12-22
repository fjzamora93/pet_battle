package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.GameIconImage

/**
 * Contador de una moneda (arriba a la izquierda: el oro y los diamantes): el icono ([icon]) solapa una
 * barra oscura con la cantidad ([amount], en [color]). Todo el contador se toca para ir a su pestaña de
 * la tienda ([onShop]). Con [plus] (los diamantes, lo que se compra con dinero) lleva además un "+",
 * como en los juegos de estrategia; el oro no (se consigue jugando, y con diamantes).
 */
@Composable
fun CurrencyCounter(
    icon: GameIcon,
    amount: Int,
    color: Color,
    contentDescription: String,
    onShop: () -> Unit,
    modifier: Modifier = Modifier,
    plus: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    Box(modifier.width(if (plus) 128.dp else 112.dp).clickable(onClick = onShop)) {
        Box(
            Modifier
                .padding(start = 20.dp, top = 7.dp, end = if (plus) 16.dp else 0.dp)
                .width(92.dp)
                .clip(shape)
                .background(GameUi.Inset)
                .border(3.dp, GameUi.Outline, shape)
                .padding(start = 20.dp, end = if (plus) 16.dp else 8.dp, top = 2.dp, bottom = 2.dp),
        ) {
            Text("$amount", style = GameUi.text(19.sp, color), modifier = Modifier.align(Alignment.Center), maxLines = 1)
        }
        GameIconImage(icon, 42.dp, contentDescription = contentDescription)
        if (plus) {
            GameIconImage(
                GameIcon.Plus, 30.dp,
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .size(30.dp),
                contentDescription = "Comprar",
            )
        }
    }
}
