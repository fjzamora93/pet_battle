package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.PetElement

/** El sprite de la pluma de cada elemento. */
val PetElement.featherIcon get() = when (this) {
    PetElement.fire -> GameIcon.FeatherFire
    PetElement.air -> GameIcon.FeatherAir
    PetElement.electric -> GameIcon.FeatherElectric
    PetElement.water -> GameIcon.FeatherWater
    PetElement.earth -> GameIcon.FeatherEarth
    PetElement.light -> GameIcon.FeatherLight
    PetElement.darkness -> GameIcon.FeatherDarkness
    PetElement.blood -> GameIcon.FeatherBlood
}

/** Color de cada rareza (de 1 a 5): gris, verde, azul, morado y dorado, como los escudos de nivel. */
fun rarityColor(rarity: Int): Color = when (rarity) {
    1 -> Color(0xFFB4BCC8)
    2 -> Color(0xFF6CCB52)
    3 -> Color(0xFF4F9BF0)
    4 -> Color(0xFFB27CF2)
    else -> Color(0xFFFFC23A)
}

/**
 * Una pluma como casilla de inventario: su sprite (el elemento) dentro de un marco del color de su
 * rareza y, en la esquina, cuántas hay ([count]; null: no se enseña). Con 0, apagada.
 * [selected] la resalta (borde blanco, que no se confunde con el dorado de la legendaria); [onClick], si no es null, la hace tocable.
 */
@Composable
fun FeatherSlot(
    feather: FeatherEntity,
    count: Int?,
    size: Dp = 48.dp,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(size * 0.2f)
    val color = rarityColor(feather.rarity)
    val empty = count == 0
    Box(
        modifier
            .size(size)
            .alpha(if (empty) 0.3f else 1f)
            .clip(shape)
            .background(if (selected) color.copy(alpha = 0.35f) else GameUi.Inset)
            .border(if (selected) 3.dp else 2.dp, if (selected) Color.White else color, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        // Un velo del color de la rareza detrás de la pluma: se distingue de un vistazo.
        Box(Modifier.align(Alignment.Center).size(size * 0.7f).background(color.copy(alpha = 0.22f), RoundedCornerShape(50)))
        GameIconImage(feather.element.featherIcon, size * 0.8f, Modifier.align(Alignment.Center))
        if (count != null && count > 0) {
            OutlinedText(
                "$count",
                GameUi.title((size.value * 0.3f).coerceAtLeast(11f).sp),
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 3.dp),
                outlineWidth = 4f,
            )
        }
    }
}
