package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Las mascotas de [pets] para elegir con cuál se juega o se lucha, todas a la vista ([FitGrid]): cada una, una [PetTile].
 * [placeOf]: su puesto en el equipo (null: no está elegida); [enabled], si se puede tocar.
 */
@Composable
fun PetPicker(
    pets: List<PetEntity>,
    isSelected: (PetEntity) -> Boolean,
    onPick: (PetEntity) -> Unit,
    modifier: Modifier = Modifier,
    placeOf: (PetEntity) -> Int? = { null },
    /** Si hay que poder luchar (energía incluida): las que no pueden salen apagadas, con el motivo. */
    enabled: (PetEntity) -> Boolean = { true },
    pointed: (PetEntity) -> Boolean = { false },
) {
    FitGrid(
        pets, maxTile = 118.dp, minTile = 62.dp, minCompact = 38.dp, heightPerWidth = PORTRAIT, extraHeight = 50.dp, modifier = modifier,
    ) { pet, width, compact ->
        val pointer = Modifier.tutorialPointer(pointed(pet), ArrowSide.right)
        if (compact) CompactPetTile(pet, width, isSelected(pet), placeOf(pet), enabled(pet), pointer) { onPick(pet) }
        else PetTile(pet, width, isSelected(pet), placeOf(pet), enabled(pet), pointer) { onPick(pet) }
    }
}

/** Lado del retrato respecto al ancho de la casilla. */
private const val PORTRAIT = 0.62f

/**
 * Una mascota en una casilla de [width] de ancho: su retrato, su nombre, su nivel y los iconos de sus elementos. La
 * elegida ([selected]) lleva marco dorado y, si tiene, su puesto ([place]). Apagada si no está [enabled]; si no puede
 * luchar ahora, dice por qué en vez del nivel (y, sin energía, el rayo de la barra de energía: se puede tocar para dársela).
 */
@Composable
private fun PetTile(pet: PetEntity, width: Dp, selected: Boolean, place: Int?, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val exhausted = !enabled && GameRules.isExhausted(pet)
    Box(
        modifier
            .width(width)
            .clip(shape)
            .background(GameUi.Raised)
            .border(if (selected) 3.dp else 1.dp, if (selected) GameUi.Gold else GameUi.SurfaceEdge, shape)
            .clickable(enabled = enabled || exhausted, onClick = onClick),
    ) {
        Column(
            Modifier.align(Alignment.Center).padding(4.dp).alpha(if (enabled) 1f else 0.6f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BirdFrame(pet.species, width * PORTRAIT)
            Text(
                pet.name, style = GameUi.text(13.sp, if (selected) GameUi.Gold else GameUi.TextLight),
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val why = when {
                    enabled || GameRules.canFight(pet) -> null
                    pet.isTraining -> "Entrena"
                    pet.needs.isSleeping -> "Duerme"
                    else -> "Sin energía"
                }
                Text(why ?: "nv. ${pet.progression.level}", style = GameUi.noteText(12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                // Sus elementos: el primario y los secundarios.
                if (why == null) for (element in PetSkillsCatalog.typesOf(pet.progression)) GameIconImage(element.gameIcon, 14.dp)
            }
        }
        if (place != null) {
            Box(Modifier.padding(5.dp).size(22.dp).clip(CircleShape).background(GameUi.Gold), contentAlignment = Alignment.Center) {
                Text("$place", style = GameUi.ink(13.sp))
            }
        }
        if (exhausted) GameIconImage(GameIcon.Energy, 24.dp, Modifier.align(Alignment.TopEnd).padding(2.dp), "Dar una barra de energía")
    }
}

/**
 * La casilla cuando hay tantas mascotas que no caben con su nombre: un cuadrado de [size] de lado con el retrato, su
 * elemento primario y su nivel. El marco, el puesto y el rayo, como en [PetTile].
 */
@Composable
private fun CompactPetTile(pet: PetEntity, size: Dp, selected: Boolean, place: Int?, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    val exhausted = !enabled && GameRules.isExhausted(pet)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(GameUi.Raised)
            .border(if (selected) 3.dp else 1.dp, if (selected) GameUi.Gold else GameUi.SurfaceEdge, shape)
            .clickable(enabled = enabled || exhausted, onClickLabel = pet.name, onClick = onClick),
    ) {
        Box(Modifier.align(Alignment.TopCenter).padding(top = 2.dp).alpha(if (enabled) 1f else 0.4f)) { BirdFrame(pet.species, size * 0.78f) }
        GameIconImage(PetSkillsCatalog.typesOf(pet.progression).first().gameIcon, 13.dp, Modifier.align(Alignment.BottomStart).padding(start = 3.dp, bottom = 3.dp))
        Text("${pet.progression.level}", Modifier.align(Alignment.BottomEnd).padding(end = 5.dp, bottom = 1.dp), style = GameUi.text(11.sp))
        if (place != null) {
            Box(Modifier.padding(3.dp).size(17.dp).clip(CircleShape).background(GameUi.Gold), contentAlignment = Alignment.Center) {
                Text("$place", style = GameUi.ink(11.sp))
            }
        }
        if (exhausted) GameIconImage(GameIcon.Energy, 18.dp, Modifier.align(Alignment.TopEnd).padding(1.dp), "Dar una barra de energía")
    }
}
