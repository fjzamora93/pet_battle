package com.petbattle.features.watch.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Desplegable para elegir qué mascota se ve en el reloj (allí solo se ve una). Plegado es un
 * botón con la mascota seleccionada ([active]); al tocarlo despliega la lista de [pets] (las del
 * bioma, con su nombre) y tocar una la selecciona ([onPick]) y lo pliega.
 */
@Composable
fun PetSwitcher(
    pets: List<PetEntity>,
    active: PetEntity?,
    onPick: (String) -> Unit,
    buttonSize: Dp,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        val shape = RoundedCornerShape(10.dp)
        // Redondo, como los demás botones de madera.
        Box(
            Modifier
                .size(buttonSize)
                .clip(CircleShape)
                .background(GameUi.Wood)
                .border(2.dp, if (expanded) GameUi.Gold else GameUi.Outline, CircleShape)
                .clickable { expanded = !expanded },
            contentAlignment = Alignment.Center,
        ) {
            PetPortrait(active, buttonSize * 0.7f)
        }
        if (expanded) {
            // La lista, sobre una superficie oscura para que los nombres se lean.
            InsetPanel(Modifier.padding(top = 4.dp), padding = PaddingValues(6.dp)) {
                Column(
                    Modifier.heightIn(max = 160.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    for (pet in pets) {
                        val selected = pet.id == active?.id
                        Row(
                            Modifier
                                .clip(shape)
                                .background(if (selected) GameUi.Raised else Color.Transparent)
                                .clickable {
                                    expanded = false
                                    if (!selected) onPick(pet.id)
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            PetPortrait(pet, 26.dp)
                            Text(
                                pet.name,
                                style = GameUi.text(13.sp, if (selected) GameUi.Gold else GameUi.TextLight),
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 4.dp).width(90.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** La mascota en pequeño: su pájaro o, si aún es un huevo, el icono del huevo. */
@Composable
private fun PetPortrait(pet: PetEntity?, size: Dp) {
    when {
        pet == null -> GameIconImage(GameIcon.Egg, size)
        pet.isEgg -> GameIconImage(GameIcon.Egg, size)
        else -> BirdFrame(pet.species, size)
    }
}
