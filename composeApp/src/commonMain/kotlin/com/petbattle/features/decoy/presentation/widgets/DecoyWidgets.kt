package com.petbattle.features.decoy.presentation.widgets

import com.petbattle.design_system.components.DecoyKindPortrait
import com.petbattle.design_system.components.gameIcon
import com.petbattle.shared_features.pet_skills.domain.PetElement
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.features.decoy.domain.DecoyCard
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

/**
 * Una fila de habilidades para elegir una ([selected]): la elegida, con aro dorado. Con
 * [allowNone], se puede dejar el hueco vacío tocando la elegida otra vez.
 */
@Composable
fun DecoySkillRow(
    title: String,
    skills: List<PetSkillEntity>,
    selected: PetSkillEntity?,
    onSelect: (PetSkillEntity?) -> Unit,
    allowNone: Boolean,
    disabled: Set<PetSkillEntity> = emptySet(),
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "$title: ${selected?.name ?: "ninguna"}",
            style = GameUi.text(14.sp, GameUi.Gold),
        )
        if (skills.isEmpty()) {
            Text("No ha aprendido ninguna.", style = GameUi.noteText(13.sp))
            return@Column
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (skill in skills) {
                val isSelected = skill == selected
                val off = skill in disabled
                val shape = RoundedCornerShape(10.dp)
                Box(
                    Modifier
                        .size(48.dp)
                        .alpha(if (off) 0.35f else 1f)
                        .clip(shape)
                        .background(Color(0xFF2A1C12))
                        .border(if (isSelected) 3.dp else 1.dp, if (isSelected) GameUi.Gold else Color(0x55FFFFFF), shape)
                        .clickable(enabled = !off) { onSelect(if (isSelected && allowNone) null else skill) },
                    contentAlignment = Alignment.Center,
                ) {
                    skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(40.dp)) }
                }
            }
        }
    }
}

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
    Box(modifier.padding(start = 6.dp, end = 6.dp, top = 22.dp, bottom = 12.dp).scale(if (selected) 1.1f else 1f).alpha(if (dimmed) 0.55f else 1f)) {
        Column(
            Modifier
                .size(width = 124.dp, height = 188.dp)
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
 * lleva el marco dorado.
 */
@Composable
fun DecoyModeTile(
    title: String,
    note: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(color, color.copy(red = color.red * 0.5f, green = color.green * 0.5f, blue = color.blue * 0.5f))))
            .border(if (selected) 5.dp else 3.dp, if (selected) GameUi.Gold else GameUi.Outline, shape)
            .clickable(onClick = onClick)
            .alpha(if (selected) 1f else 0.7f)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(Modifier.size(width = 130.dp, height = 96.dp), contentAlignment = Alignment.Center) { picture() }
        OutlinedText(title, GameUi.title(19.sp))
        Text(note, style = GameUi.bodyText(12.sp), textAlign = TextAlign.Center)
    }
}

/** El dibujo del modo normal: el señuelo en su diana. */
@Composable
fun DecoyNormalPicture() {
    GameIconImage(GameIcon.Range, 92.dp, Modifier.alpha(0.55f))
    GameIconImage(GameIcon.Decoy, 92.dp)
}

/** El dibujo del reto diario: el cofre con su pluma. */
@Composable
fun DecoyDailyPicture() {
    Box(contentAlignment = Alignment.Center) {
        GameIconImage(GameIcon.FeatherElectric, 62.dp, Modifier.offset(x = 14.dp, y = (-22).dp))
        DecoyChestImage(86.dp, Modifier.offset(y = 14.dp))
    }
}

/** Un cofre de madera con herrajes dorados, dibujado; [open], con la tapa levantada y luz dentro. */
@Composable
fun DecoyChestImage(size: Dp, modifier: Modifier = Modifier, open: Boolean = false) {
    Canvas(modifier.size(width = size, height = size * 0.8f)) {
        val w = this.size.width
        val h = this.size.height
        val line = w * 0.035f
        val wood = Brush.verticalGradient(listOf(Color(0xFFC07A3C), Color(0xFF83481F)))
        val corner = CornerRadius(w * 0.06f)

        /** Un trozo del cofre: relleno con contorno. */
        fun piece(brush: Brush, x: Float, y: Float, pw: Float, ph: Float, r: CornerRadius = corner) {
            drawRoundRect(brush, Offset(x * w, y * h), Size(pw * w, ph * h), r)
            drawRoundRect(GameUi.Outline, Offset(x * w, y * h), Size(pw * w, ph * h), r, style = Stroke(line))
        }
        val gold = Brush.verticalGradient(listOf(Color(0xFFFFE07A), Color(0xFFE09A1E)))
        val lid = CornerRadius(w * 0.2f)
        if (open) {
            piece(wood, 0.08f, 0.03f, 0.84f, 0.3f, lid)
            drawOval(Brush.radialGradient(listOf(Color(0xFFFFF6C0), Color(0x00FFD34A)), Offset(w / 2, h * 0.45f), w * 0.5f), Offset(0f, h * 0.12f), Size(w, h * 0.62f))
        } else {
            piece(wood, 0.05f, 0.08f, 0.9f, 0.55f, lid)
        }
        piece(wood, 0.05f, 0.46f, 0.9f, 0.5f)
        // Las bandas y la cerradura.
        for (x in listOf(0.16f, 0.74f)) {
            if (!open) piece(gold, x, 0.09f, 0.1f, 0.36f, CornerRadius.Zero)
            piece(gold, x, 0.46f, 0.1f, 0.5f, CornerRadius.Zero)
        }
        piece(gold, 0.04f, 0.42f, 0.92f, 0.1f)
        piece(gold, 0.42f, 0.4f, 0.16f, 0.28f)
        drawCircle(GameUi.Outline, w * 0.028f, Offset(w * 0.5f, h * 0.52f))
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

/** Una mascota para elegirla en el reto diario: su retrato, nombre, especie y nivel; la elegida, con marco dorado. */
@Composable
fun DecoyPetTile(pet: PetEntity, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .width(104.dp)
            .clip(shape)
            .background(GameUi.Raised)
            .border(if (selected) 3.dp else 1.dp, if (selected) GameUi.Gold else GameUi.SurfaceEdge, shape)
            .clickable(onClick = onClick)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BirdFrame(pet.species, 60.dp)
        Text(pet.name, style = GameUi.text(14.sp, if (selected) GameUi.Gold else GameUi.TextLight), maxLines = 1)
        Text("${pet.species.label} · nv. ${pet.progression.level}", style = GameUi.noteText(11.sp), textAlign = TextAlign.Center)
    }
}

/**
 * Un tipo de señuelo de la oleada siguiente: su retrato, cuántos salen y sus capas; con [isNew], además, los
 * elementos a los que es débil y los que resiste, con sus iconos, y lo que haga de especial.
 */
@Composable
fun DecoyKindLine(kind: DecoyKind, count: Int, layers: Int, isNew: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DecoyKindPortrait(kind, 36.dp)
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
            if (isNew) kind.note?.let { Text(it, style = GameUi.noteText(12.sp)) }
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
