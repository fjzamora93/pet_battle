package com.petbattle.design_system.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_food.presentation.label
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.diet
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * El huevo nuevo en [biome]: arriba, las especies de ese bioma de la más común a la más rara
 * ([BiomeSpeciesRow]); debajo, el nombre y el botón **Crear mascota**, a todo el ancho. Si se deja
 * el nombre vacío, se guarda con el nombre común de la especie ([defaultName], que sale de pista
 * en el campo). [submit] intenta criarlo y devuelve el motivo del fallo, o `null` si tiene éxito.
 *
 * Con [pickSpecies] (modo de pruebas) las especies se eligen: el polluelo (el primero, por
 * defecto) o cualquier adulta del bioma, que sale ya crecida ([submit] recibe `null` para el
 * polluelo). Sin él (partida normal) la fila solo informa de lo que puede salir: tocar una enseña
 * sus comidas favoritas y todos sus biomas, y las aún bloqueadas ([unlocked]: hasta vencer a su
 * jefe) salen como una silueta negra.
 */
@Composable
fun PetNameDialog(
    biome: Biome,
    price: Int,
    submit: (name: String, species: PetSpecies?) -> PetNameError?,
    onDismiss: () -> Unit,
    pickSpecies: Boolean = false,
    defaultName: (PetSpecies) -> String = { it.label },
    unlocked: Set<PetSpecies> = PetSpecies.adults.toSet(),
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<PetNameError?>(null) }
    var species by remember { mutableStateOf(PetSpecies.chick) }
    // Especie tocada en la partida normal (solo para ver su información).
    var inspected by remember { mutableStateOf<PetSpecies?>(null) }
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
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BiomeSpeciesRow(
                biome = biome,
                // En el modo de pruebas, todas desbloqueadas y el polluelo delante.
                unlocked = if (pickSpecies) PetSpecies.adults.toSet() else unlocked,
                withChick = pickSpecies,
                selected = if (pickSpecies) species else inspected,
                onTap = { tapped ->
                    if (pickSpecies) species = tapped
                    else inspected = tapped.takeIf { it != inspected }
                },
            )
            val shown = if (pickSpecies) species.takeIf { it != PetSpecies.chick } else inspected
            when {
                shown == null -> if (!pickSpecies) BirdFrame(PetSpecies.chick, 72.dp)
                shown in unlocked || pickSpecies -> SpeciesInfo(shown)
                else -> Text("Bloqueada: vence a su jefe en la campaña.", style = GameUi.bodyText(14.sp, GameUi.TextMuted))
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
                supporting = error?.message ?: "${name.length}/${GameRules.MAX_NAME_LENGTH}",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { trySubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
            if (price > 0) Text("El huevo cuesta $price de oro.", style = GameUi.text(14.sp, GameUi.Gold))
            WoodButton("Crear mascota", ::trySubmit, Modifier.fillMaxWidth(), icon = GameIcon.Egg)
        }
    }
}

/**
 * Las especies que viven en [biome], de la más común a la más rara: en la partida normal, en una
 * fila con desplazamiento horizontal; con [withChick] (modo de pruebas, el polluelo delante), en una
 * cuadrícula con desplazamiento vertical, más cómoda para elegir. Las que no están en [unlocked]
 * salen como una silueta negra genérica, sin nombre. [selected] lleva el borde dorado; tocar una
 * llama a [onTap].
 */
@Composable
private fun BiomeSpeciesRow(
    biome: Biome,
    unlocked: Set<PetSpecies>,
    withChick: Boolean,
    selected: PetSpecies?,
    onTap: (PetSpecies) -> Unit,
) {
    val inBiome = PetSpecies.adults.filter { biome in it.biomes }.sortedWith(compareBy({ it.rarity }, { it.label }))
    val options = (if (withChick) listOf(PetSpecies.chick) else emptyList()) + inBiome
    if (withChick) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(70.dp),
            modifier = Modifier.fillMaxWidth().height(240.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(options.size) { index -> SpeciesTile(options[index], unlocked, selected, onTap) }
        }
    } else {
        LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(options.size) { index -> SpeciesTile(options[index], unlocked, selected, onTap) }
        }
    }
}

/** Una especie de la lista del huevo: su dibujo (o la silueta, si está bloqueada), su nombre y su rareza. */
@Composable
private fun SpeciesTile(option: PetSpecies, unlocked: Set<PetSpecies>, selected: PetSpecies?, onTap: (PetSpecies) -> Unit) {
    val open = option == PetSpecies.chick || option in unlocked
    val shape = RoundedCornerShape(8.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clip(shape)
            .background(GameUi.Inset)
            .border(2.dp, if (option == selected) GameUi.Gold else Color.Transparent, shape)
            .clickable { onTap(option) }
            .padding(2.dp),
    ) {
        if (open) BirdFrame(option, 48.dp) else Silhouette(48.dp)
        Text(
            if (open) option.label else "???",
            style = GameUi.bodyText(11.sp, if (option == selected) GameUi.Gold else GameUi.TextLight),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        RarityStars(option.rarity, 9.dp)
    }
}

/** Silueta negra genérica de una especie aún bloqueada (la misma para todas). */
@Composable
private fun Silhouette(size: Dp) {
    Box(
        Modifier
            .size(size)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                // Todo lo dibujado, en negro.
                drawRect(Color.Black, blendMode = BlendMode.SrcIn)
            },
    ) {
        BirdFrame(PetSpecies.sparrow, size)
    }
}

/** Lo que se sabe de una especie: su rareza, sus comidas favoritas (iconos) y todos sus biomas. */
@Composable
private fun SpeciesInfo(species: PetSpecies) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${species.label} · ${tierLabel(species.rarity)} ", style = GameUi.text(14.sp, GameUi.Gold))
            RarityStars(species.rarity, 14.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            GameIconImage(GameIcon.Feed, 20.dp)
            for (food in species.diet) GameIconImage(food.icon, 24.dp, contentDescription = food.label)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameIconImage(GameIcon.Biome, 20.dp)
            Text(" " + species.biomes.joinToString { it.label.lowercase() }, style = GameUi.bodyText(13.sp))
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
