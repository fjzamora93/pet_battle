package com.petbattle.features.decoy.presentation.widgets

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.features.decoy.domain.DecoyCard
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.resources.Res
import com.petbattle.resources.decoy_1
import com.petbattle.resources.decoy_2
import com.petbattle.resources.decoy_3
import com.petbattle.resources.decoy_boss
import com.petbattle.resources.decoy_fire
import com.petbattle.resources.decoy_ice
import com.petbattle.resources.decoy_lead
import com.petbattle.resources.decoy_mirror
import com.petbattle.resources.decoy_nest
import com.petbattle.resources.decoy_paper
import com.petbattle.resources.decoy_shadow
import com.petbattle.resources.decoy_stone
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource

/** La hoja de dibujo de cada tipo de señuelo (DecoyKind.sheet). */
private fun DecoyKind.drawable(): DrawableResource = when (this) {
    DecoyKind.wood -> Res.drawable.decoy_1
    DecoyKind.iron -> Res.drawable.decoy_2
    DecoyKind.steel -> Res.drawable.decoy_3
    DecoyKind.ice -> Res.drawable.decoy_ice
    DecoyKind.flame -> Res.drawable.decoy_fire
    DecoyKind.stone -> Res.drawable.decoy_stone
    DecoyKind.shadow -> Res.drawable.decoy_shadow
    DecoyKind.paper -> Res.drawable.decoy_paper
    DecoyKind.lead -> Res.drawable.decoy_lead
    DecoyKind.nest -> Res.drawable.decoy_nest
    DecoyKind.mirror -> Res.drawable.decoy_mirror
    DecoyKind.boss -> Res.drawable.decoy_boss
}

/** El primer frame de la hoja de un tipo de señuelo, de [size] de lado. */
@Composable
fun DecoyKindPortrait(kind: DecoyKind, size: Dp, modifier: Modifier = Modifier) {
    val sheet = imageResource(kind.drawable())
    Canvas(modifier.size(size)) {
        drawImage(
            sheet,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(BirdSheet.FRAME_SIZE, BirdSheet.FRAME_SIZE),
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
            filterQuality = FilterQuality.Medium,
        )
    }
}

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

/** Una carta de mejora para elegir (ver DecoyCard). */
@Composable
fun DecoyCardTile(card: DecoyCard, onPick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .width(140.dp)
            .clip(shape)
            .background(Color(0xFF3B2716))
            .border(2.dp, GameUi.Gold, shape)
            .clickable(onClick = onPick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(card.label, style = GameUi.text(15.sp, GameUi.Gold), textAlign = TextAlign.Center)
        Text(card.text, style = GameUi.bodyText(12.sp), textAlign = TextAlign.Center)
    }
}

/** Un tipo de señuelo con su retrato, cuántos salen, sus capas y (si [showHint]) lo que hay que saber de él. */
@Composable
fun DecoyKindLine(kind: DecoyKind, count: Int, layers: Int, showHint: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DecoyKindPortrait(kind, 36.dp)
        Column {
            Text(
                (if (showHint) "¡Nuevo! " else "") + "${kind.label} × $count ($layers ${if (layers == 1) "capa" else "capas"})",
                style = GameUi.text(13.sp, if (showHint) GameUi.Gold else Color.White),
            )
            if (showHint) Text(kind.hint, style = GameUi.noteText(12.sp))
        }
    }
}
