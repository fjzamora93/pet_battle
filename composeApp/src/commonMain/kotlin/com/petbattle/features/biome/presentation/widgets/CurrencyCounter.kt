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
 * barra oscura con la cantidad ([amount], en [color]) y un "+" que abre su sección de la tienda
 * ([onShop]), como los contadores de los juegos de estrategia.
 */
@Composable
fun CurrencyCounter(
    icon: GameIcon,
    amount: Int,
    color: Color,
    contentDescription: String,
    onShop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Box(modifier.width(138.dp).clickable(onClick = onShop)) {
        Box(
            Modifier
                .padding(start = 22.dp, top = 8.dp, end = 16.dp)
                .width(100.dp)
                .clip(shape)
                .background(GameUi.Inset)
                .border(3.dp, GameUi.Outline, shape)
                .padding(start = 22.dp, end = 18.dp, top = 2.dp, bottom = 2.dp),
        ) {
            Text("$amount", style = GameUi.text(20.sp, color), modifier = Modifier.align(Alignment.Center), maxLines = 1)
        }
        GameIconImage(icon, 46.dp, contentDescription = contentDescription)
        GameIconImage(
            GameIcon.Plus, 32.dp,
            Modifier
                .align(Alignment.TopEnd)
                .offset(y = 6.dp)
                .clip(RoundedCornerShape(50))
                .size(32.dp),
            contentDescription = "Tienda",
        )
    }
}
