package com.petbattle.features.decoy.presentation.widgets

import com.petbattle.design_system.components.ChestImage
import com.petbattle.design_system.components.DecoyKindPortrait
import com.petbattle.design_system.components.gameIcon
import com.petbattle.shared_features.pet_skills.domain.PetElement
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.features.decoy.domain.DecoyCard
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_species.presentation.label
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape

/** El icono de cada carta. */
private val DecoyCard.icon: GameIcon get() = when (this) {
    DecoyCard.pierce -> GameIcon.Range
    DecoyCard.sharpen -> GameIcon.Damage
    DecoyCard.shrapnel -> GameIcon.Elemental
    DecoyCard.hourglass -> GameIcon.Hourglass
    DecoyCard.heart -> GameIcon.Confidence
    DecoyCard.doubleEdge -> GameIcon.Combat
    DecoyCard.swiftFeathers -> GameIcon.Speed
}

/** El color de cada carta (el fondo de su dibujo). */
private val DecoyCard.color: Color get() = when (this) {
    DecoyCard.pierce -> Color(0xFF8E4A3A)
    DecoyCard.sharpen -> Color(0xFF9A3B4E)
    DecoyCard.shrapnel -> Color(0xFF7A5A2A)
    DecoyCard.hourglass -> Color(0xFF2F6F7A)
    DecoyCard.heart -> Color(0xFF3F7A45)
    DecoyCard.doubleEdge -> Color(0xFF5A4796)
    DecoyCard.swiftFeathers -> Color(0xFF34699A)
}

/**
 * Una carta de mejora para elegir (ver DecoyCard), con forma de naipe: arriba su dibujo y debajo el
 * nombre y lo que hace. La elegida ([selected]) crece, lleva un marco dorado grueso y una cinta que lo
 * dice; las demás se apagan un poco ([dimmed]).
 */
@Composable
fun DecoyCardTile(card: DecoyCard, selected: Boolean, dimmed: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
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

/**
 * Botón grande de un modo de juego: su dibujo ([picture]), el nombre y una línea ([note]). El elegido
 * lleva el marco dorado. En la esquina, el botón de información ([onInfo]) con sus reglas.
 */
@Composable
fun DecoyModeTile(
    title: String,
    note: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    onInfo: () -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(modifier) {
      Box(
        Modifier.fillMaxSize()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(color, color.copy(red = color.red * 0.5f, green = color.green * 0.5f, blue = color.blue * 0.5f))))
            .border(if (selected) 5.dp else 3.dp, if (selected) GameUi.Gold else GameUi.Outline, shape)
            .clickable(onClick = onClick),
      )
      Column(
        Modifier.fillMaxSize().padding(6.dp).alpha(if (selected) 1f else 0.7f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Box(Modifier.size(width = 130.dp, height = 76.dp), contentAlignment = Alignment.Center) { picture() }
        OutlinedText(title, GameUi.title(17.sp))
        Text(note, style = GameUi.bodyText(12.sp), textAlign = TextAlign.Center, maxLines = 1)
      }
      Box(Modifier.align(Alignment.TopEnd).size(44.dp).clip(CircleShape).clickable(onClick = onInfo), contentAlignment = Alignment.Center) {
        GameIconImage(GameIcon.Info, 28.dp, contentDescription = "Información: $title")
      }
    }
}

/** El dibujo del modo normal: el señuelo en su diana. */
@Composable
fun DecoyNormalPicture() {
    GameIconImage(GameIcon.Range, 74.dp, Modifier.alpha(0.55f))
    GameIconImage(GameIcon.Decoy, 74.dp)
}

/** El dibujo del reto diario: el cofre con su pluma. */
@Composable
fun DecoyDailyPicture() {
    Box(contentAlignment = Alignment.Center) {
        GameIconImage(GameIcon.FeatherElectric, 50.dp, Modifier.offset(x = 12.dp, y = (-17).dp))
        ChestImage(68.dp, Modifier.offset(y = 11.dp))
    }
}

/** Segundos finales de una oleada en que el reloj late en grande. */
const val DECOY_HEARTBEAT_SECONDS = 3.0

/**
 * El final de la cuenta atrás ([left], segundos que quedan, por debajo de [DECOY_HEARTBEAT_SECONDS]): el
 * número en grande y en rojo, que **late** dos veces por segundo como un corazón y crece con cada uno.
 */
@Composable
fun DecoyHeartbeat(left: Double, modifier: Modifier = Modifier) {
    val second = ceil(left).toInt()
    // De 0 a 1 dentro de cada segundo: un latido fuerte al empezar y otro más flojo.
    val phase = second - left
    fun beat(start: Double, length: Double, strength: Double) =
        if (phase in start..(start + length)) strength * sin(PI * (phase - start) / length) else 0.0
    val pulse = beat(0.0, 0.22, 0.45) + beat(0.28, 0.24, 0.25)
    val growth = 1.0 + 0.3 * (DECOY_HEARTBEAT_SECONDS - second)
    OutlinedText(
        "$second", GameUi.title(64.sp, Color(0xFFFF5A48)),
        modifier.scale((growth * (1 + pulse)).toFloat()).alpha(0.9f), outlineWidth = 14f,
    )
}

/**
 * Un tipo de señuelo de la oleada siguiente: su retrato, cuántos salen y sus capas; con [isNew], además, los
 * elementos a los que es débil y los que resiste, con sus iconos, y lo que haga de especial.
 */
@Composable
fun DecoyKindLine(kind: DecoyKind, count: Int, layers: Int, isNew: Boolean, small: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DecoyKindPortrait(kind, if (small) 26.dp else 36.dp)
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    (if (isNew) "¡Nuevo! " else "") + "${kind.label} × $count ($layers ${if (layers == 1) "capa" else "capas"})",
                    style = GameUi.text(13.sp, if (isNew) GameUi.Gold else Color.White),
                )
                if (isNew) {
                    ElementIcons("Débil", kind.weak, GameUi.Success)
                    ElementIcons("Resiste", kind.resists, GameUi.Danger)
                }
            }
            if (isNew) kind.note?.let { Text(it, style = GameUi.noteText(if (small) 11.sp else 12.sp), maxLines = 1) }
        }
    }
}

/** "Débil" o "Resiste" ([label]) y los iconos de sus elementos; nada si no hay ninguno. */
@Composable
private fun ElementIcons(label: String, elements: Set<PetElement>, color: Color) {
    if (elements.isEmpty()) return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = GameUi.text(12.sp, color))
        for (element in elements) GameIconImage(element.gameIcon, 18.dp)
    }
}
