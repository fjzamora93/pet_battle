package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi

/** Lo que se ve de una carta de mejora: su nombre, lo que hace, su dibujo y el color de su fondo. */
data class CardFace(val label: String, val text: String, val icon: GameIcon, val color: Color)

/**
 * Elegir una carta de mejora entre [cards] (el señuelo y la campaña Beta), con [title] encima: se marca tocándola y se
 * confirma con el botón ([onPick], con su puesto). [round] distingue una elección de la siguiente.
 */
@Composable
fun CardPicker(title: String, cards: List<CardFace>, round: Int, onPick: (Int) -> Unit, modifier: Modifier = Modifier) {
    var selected by remember(round) { mutableStateOf<Int?>(null) }
    WoodPanel(modifier) {
        Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedText(title, GameUi.title(20.sp))
            InsetPanel(padding = PaddingValues(horizontal = 4.dp)) {
                Row {
                    for ((i, card) in cards.withIndex()) {
                        CardTile(
                            card, selected == i, dimmed = selected != null && selected != i, onClick = { selected = i },
                            Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
            val card = selected?.let(cards::getOrNull)
            WoodButton(
                if (card == null) "Toca una carta" else "Quedarme con ${card.label}",
                card?.let { { onPick(cards.indexOf(it)) } }, icon = if (card == null) null else GameIcon.Play,
            )
        }
    }
}

/**
 * Una carta de mejora para elegir ([card]), con forma de naipe: arriba su dibujo y debajo el
 * nombre y lo que hace. La elegida ([selected]) crece, lleva un marco dorado grueso y una cinta que lo
 * dice; las demás se apagan un poco ([dimmed]).
 */
@Composable
private fun CardTile(card: CardFace, selected: Boolean, dimmed: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(modifier.padding(start = 4.dp, end = 4.dp, top = 22.dp, bottom = 12.dp).scale(if (selected) 1.1f else 1f).alpha(if (dimmed) 0.55f else 1f)) {
        Column(
            Modifier
                .widthIn(max = 124.dp).fillMaxWidth().height(196.dp)
                .clip(shape)
                .background(Color(0xFFF4E3BF)) // papel, como un naipe
                .border(if (selected) 5.dp else 3.dp, if (selected) GameUi.Gold else GameUi.Outline, shape)
                .clickable(onClick = onClick)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                Modifier
                    .fillMaxWidth().height(78.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.radialGradient(listOf(card.color.copy(alpha = 0.55f), card.color)))
                    .border(2.dp, GameUi.Outline, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                GameIconImage(card.icon, 60.dp)
            }
            Text(card.label, style = GameUi.ink(if (card.label.length > 14) 12.sp else 14.sp), textAlign = TextAlign.Center, maxLines = 2)
            Text(card.text, style = GameUi.ink(11.sp, bold = false), textAlign = TextAlign.Center)
        }
        if (selected) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-12).dp)
                    .clip(RoundedCornerShape(50))
                    .background(GameUi.Gold)
                    .border(2.dp, GameUi.Outline, RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            ) { Text("✓ Elegida", style = GameUi.ink(12.sp)) }
        }
    }
}
