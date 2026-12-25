package com.petbattle.features.biome.presentation.widgets

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.RarityStars
import com.petbattle.design_system.components.SpeciesCardBar
import com.petbattle.design_system.components.WoodButton
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.presentation.shortLabel
import com.petbattle.shared_features.species_cards.domain.CardDraw
import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.species_cards.presentation.label

/** Los dos colores del envoltorio de cada paquete (arriba y abajo). */
private val CardPack.colors: Pair<Color, Color>
    get() = when (this) {
        CardPack.normal -> Color(0xFF6CC0F0) to Color(0xFF2B6FA8)
        CardPack.special -> Color(0xFFC08BF5) to Color(0xFF6A35A8)
        CardPack.legendary -> Color(0xFFFFD65C) to Color(0xFFC9731A)
    }

/** El color del marco de una carta según la rareza de su especie. */
private fun rarityColor(rarity: Int): Color = when (rarity) {
    1 -> Color(0xFFC9B79A)
    2 -> GameUi.Green
    3 -> Color(0xFF4FA8F0)
    4 -> GameUi.Purple
    else -> GameUi.Gold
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

/**
 * Las cartas que han salido de un paquete (SpeciesCardRules.openPack), boca abajo: se destapan tocándolas, o todas a
 * la vez. Cada una enseña su especie, cuánto se ha llenado su barra y si es nueva, si ya está completa o si sube de
 * nivel. Ya están sumadas a la partida aunque no se destapen. [onAgain] abre otro igual, si queda alguno.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardRevealDialog(pack: CardPack, cards: List<CardDraw>, onAgain: (() -> Unit)?, onDismiss: () -> Unit, initiallyShown: Boolean = false) {
    var shown by remember(cards) { mutableStateOf(if (initiallyShown) cards.indices.toSet() else emptySet()) }
    val done = shown.size == cards.size
    GameDialog(
        onDismiss = onDismiss,
        title = pack.label,
        maxWidth = 620.dp,
        actions = {
            if (!done) WoodButton("Destapar todas", { shown = cards.indices.toSet() }, icon = GameIcon.Cards)
            else {
                if (onAgain != null) WoodButton("Abrir otro", onAgain, icon = GameIcon.Cards)
                WoodButton("Vale", onDismiss)
            }
        },
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for ((i, card) in cards.withIndex()) FlipCard(card, i in shown, compact = cards.size > CARDS_PER_ROW) { shown = shown + i }
        }
    }
}

/** Cartas que caben en una fila: con más, van en dos y más bajas, para que se vean todas a la vez en el móvil. */
private const val CARDS_PER_ROW = 5

/** Una carta que gira al destaparla ([shown]): por detrás, el dibujo de las cartas; por delante, su especie. */
@Composable
private fun FlipCard(card: CardDraw, shown: Boolean, compact: Boolean, onFlip: () -> Unit) {
    val turn by animateFloatAsState(if (shown) 180f else 0f, tween(450))
    val front = turn > 90f
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(104.dp, if (compact) 118.dp else 146.dp)
            .graphicsLayer {
                rotationY = turn
                cameraDistance = 12f * density
            }
            .clip(shape)
            .background(if (front) GameUi.Raised else Color(0xFF6B3F22))
            .border(3.dp, if (front) rarityColor(card.species.rarity) else GameUi.Outline, shape)
            .clickable(enabled = !shown, onClick = onFlip),
        contentAlignment = Alignment.Center,
    ) {
        if (!front) {
            GameIconImage(GameIcon.Cards, if (compact) 52.dp else 64.dp)
            return@Box
        }
        // De espaldas al girar: se le da la vuelta para que se lea.
        Column(
            Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }.padding(horizontal = 6.dp, vertical = if (compact) 4.dp else 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            BirdFrame(card.species, if (compact) 38.dp else 58.dp)
            Text(card.species.shortLabel, style = GameUi.bodyText(11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            RarityStars(card.species.rarity, 10.dp)
            // La barra de antes con esta carta: si la llena, se ve llena.
            SpeciesCardBar(card.species, card.before, Modifier.fillMaxWidth(), height = 8.dp, added = 1)
            val level = card.levelUp
            Text(
                when {
                    card.completes -> "¡Completa!"
                    level != null -> "¡Nivel $level!"
                    card.isNew -> "¡Nueva!"
                    else -> ""
                },
                style = GameUi.text(12.sp, GameUi.Gold), maxLines = 1,
            )
        }
    }
}
