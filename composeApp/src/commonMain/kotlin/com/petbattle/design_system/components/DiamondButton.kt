package com.petbattle.design_system.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import kotlinx.coroutines.delay

/** Gastos de diamantes a partir de los que el botón pide un segundo toque para confirmar. */
const val DIAMOND_CONFIRM_FROM = 10

/** Madera verde de los botones que gastan diamantes (como los de las gemas de los juegos de estrategia). */
private val DiamondWood = Brush.verticalGradient(listOf(Color(0xFF7FD45A), Color(0xFF3E9A2E)))

/**
 * Botón que **gasta diamantes**: [label] (puede ir vacía) y, a la derecha, el precio ([cost]) con el icono del diamante.
 * Si no alcanza ([available] menos que [cost]) se ve apagado y debajo dice cuánto falta. A partir de
 * [DIAMOND_CONFIRM_FROM] pide un **segundo toque** para confirmar (el botón pasa a decir "¿Seguro?"
 * durante unos segundos), para no gastar por error; los gastos pequeños van con un solo toque.
 */
@Composable
fun DiamondButton(
    label: String,
    cost: Int,
    available: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val affordable = available >= cost
    var confirming by remember { mutableStateOf(false) }
    // La confirmación caduca sola si no se vuelve a tocar.
    LaunchedEffect(confirming) {
        if (confirming) {
            delay(3_000)
            confirming = false
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        WoodPanel(
            Modifier
                .alpha(if (affordable) 1f else 0.5f)
                .clickable(enabled = affordable) {
                    if (cost >= DIAMOND_CONFIRM_FROM && !confirming) confirming = true
                    else {
                        confirming = false
                        onClick()
                    }
                },
            shape = RoundedCornerShape(14.dp),
            wood = DiamondWood,
        ) {
            Row(
                Modifier.align(Alignment.Center).padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Con la etiqueta vacía el botón es solo el precio (tarjetas estrechas de la tienda).
                val text = if (confirming) "¿Seguro?" else label
                if (text.isNotEmpty()) {
                    OutlinedText(
                        text, GameUi.title(16.sp), Modifier.weight(1f, fill = false),
                        maxLines = 1, overflow = TextOverflow.Ellipsis, outlineWidth = 4f,
                    )
                }
                GameIconImage(GameIcon.Diamond, 24.dp)
                // El precio nunca se parte en varias líneas: antes cede la etiqueta.
                OutlinedText("$cost", GameUi.title(17.sp), outlineWidth = 4f, maxLines = 1)
            }
        }
        if (!affordable) {
            Text("Te faltan ${cost - available} diamantes", style = GameUi.noteText(12.sp, GameUi.Danger), modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Una cantidad de diamantes con su icono (precios y saldos sobre superficies oscuras). */
@Composable
fun DiamondAmount(amount: Int, modifier: Modifier = Modifier, iconSize: androidx.compose.ui.unit.Dp = 20.dp, fontSize: Int = 15) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        GameIconImage(GameIcon.Diamond, iconSize)
        Text(" $amount", style = GameUi.text(fontSize.sp, GameUi.Diamond))
    }
}
