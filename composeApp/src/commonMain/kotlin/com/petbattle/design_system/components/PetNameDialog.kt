package com.petbattle.design_system.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import com.petbattle.design_system.GameIcon
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.rarity
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.PetNameError

/**
 * Pide el nombre de un polluelo nuevo en [biome]. Si se deja vacío, se guarda con el nombre común
 * de la especie ([defaultName], que sale de pista en el campo). [submit] intenta criarlo y
 * devuelve el motivo del fallo, o `null` si tiene éxito.
 *
 * Con [pickSpecies] (solo en el modo de pruebas) se elige además la especie del huevo: el
 * polluelo normal o cualquier adulta, que sale ya crecida; [submit] recibe `null` para el polluelo.
 */
@Composable
fun PetNameDialog(
    biome: Biome,
    price: Int,
    submit: (name: String, species: PetSpecies?) -> PetNameError?,
    onDismiss: () -> Unit,
    pickSpecies: Boolean = false,
    defaultName: (PetSpecies) -> String = { it.label },
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<PetNameError?>(null) }
    var species by remember { mutableStateOf(PetSpecies.chick) }
    // Sin nombre escrito, se guarda con el nombre común de la especie (el que enseña la pista).
    val fallback = defaultName(species)
    fun trySubmit() {
        val e = submit(name.ifBlank { fallback }, species.takeIf { pickSpecies && it != PetSpecies.chick })
        if (e == null) onDismiss() else error = e
    }
    GameDialog(
        onDismiss = onDismiss,
        title = if (species == PetSpecies.chick) "Nuevo polluelo en ${biome.label.lowercase()}"
        else "${species.label} en ${biome.label.lowercase()}",
        actions = {
            WoodButton("Cancelar", onDismiss)
            WoodButton("Guardar", ::trySubmit, icon = GameIcon.Egg)
        },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (pickSpecies) {
                SpeciesPicker(species, onPick = { species = it })
                // La rareza de la especie elegida, con su nombre y sus estrellas.
                Text("Rareza: ${tierLabel(species.rarity)}", style = GameUi.text(14.sp, GameUi.Gold))
                RarityStars(species.rarity, 18.dp)
            } else {
                BirdFrame(PetSpecies.chick, 96.dp)
            }
            GameTextField(
                value = name,
                onValueChange = {
                    if (it.length <= GameRules.MAX_NAME_LENGTH) name = it
                    error = null
                },
                label = "Nombre",
                placeholder = fallback,
                isError = error != null,
                supporting = error?.message ?: if (name.isBlank()) "Si no pones nombre, se llamará $fallback" else "${name.length}/${GameRules.MAX_NAME_LENGTH}",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { trySubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                if (species == PetSpecies.chick) "Lo que le des de comer decidirá en qué pájaro se convierte."
                else "Modo de pruebas: el huevo sale ya adulto, en su nivel 0.",
                style = GameUi.noteText(13.sp),
                textAlign = TextAlign.Center,
            )
            Text(
                if (price == 0) "Este huevo es gratis." else "El huevo cuesta $price de oro.",
                style = GameUi.text(14.sp, GameUi.Gold),
            )
        }
    }
}

/** Cuadrícula de especies para elegir el huevo en el modo de pruebas (el polluelo primero). */
@Composable
private fun SpeciesPicker(selected: PetSpecies, onPick: (PetSpecies) -> Unit) {
    val options = listOf(PetSpecies.chick) + PetSpecies.adults
    LazyVerticalGrid(
        columns = GridCells.Adaptive(64.dp),
        modifier = Modifier.fillMaxWidth().height(240.dp),
    ) {
        items(options) { option ->
            val shape = RoundedCornerShape(8.dp)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(2.dp)
                    .border(2.dp, if (option == selected) GameUi.Gold else Color.Transparent, shape)
                    .clickable { onPick(option) }
                    .padding(2.dp),
            ) {
                BirdFrame(option, 48.dp)
                Text(
                    option.label,
                    style = GameUi.bodyText(11.sp, if (option == selected) GameUi.Gold else GameUi.TextLight),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                RarityStars(option.rarity, 9.dp)
            }
        }
    }
}

/** Estrellas de rareza [tier]: doradas las que tiene y apagadas las que no, hasta SpeciesRarity.MAX. */
@Composable
private fun RarityStars(tier: Int, size: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (i in SpeciesRarity.MIN..SpeciesRarity.MAX) {
            GameIconImage(GameIcon.Star, size, Modifier.alpha(if (i <= tier) 1f else 0.25f))
        }
    }
}

val PetNameError.message get() = when (this) {
    PetNameError.empty -> "Ponle un nombre para poder guardarla"
    PetNameError.tooLong -> "Máximo ${GameRules.MAX_NAME_LENGTH} caracteres"
    PetNameError.taken -> "Ya tienes una mascota con ese nombre"
}
