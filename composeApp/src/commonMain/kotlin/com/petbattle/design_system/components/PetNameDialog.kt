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
import com.petbattle.shared_features.diamonds.domain.DiamondRules

/**
 * Comprar un **huevo** para [biome] y ponerle nombre. Arriba, la fila de lo que puede salir: primero
 * la **Sorpresa** (elegida de entrada) y después las especies del bioma de la más común a la más rara
 * ([BiomeSpeciesRow]; las aún bloqueadas, [unlocked], como una silueta negra con [lockedHint]).
 * - **Sorpresa**: se paga con oro ([price]; 0 = gratis) y lo que coma el polluelo decidirá su especie.
 * - **Una especie** (tocándola, si está desbloqueada): se paga con **diamantes** (DiamondRules.chosenEggPrice)
 *   y crecerá seguro a esa. Al estilo de las tiendas de los juegos de cartas: el huevo normal con la
 *   moneda del juego y el elegido con la premium, en la misma ventana.
 * Debajo, el nombre (vacío: el común de la especie, [defaultName]) y el botón de incubar; el huevo
 * tarda [incubationMs] en eclosionar. [submit] lo compra (con la especie elegida, o null) y devuelve
 * el motivo del fallo, o `null` si tiene éxito. [initialChoice]: especie elegida al abrir.
 *
 * Con [testTools] (modo de pruebas) hay además un interruptor **Adulta al instante**: con él, se elige
 * cualquier especie (o el polluelo) y sale ya, sin incubar ni pagar ([submit] con instant = true).
 */
@Composable
fun PetNameDialog(
    biome: Biome,
    price: Int,
    submit: (name: String, species: PetSpecies?, instant: Boolean) -> PetNameError?,
    onDismiss: () -> Unit,
    testTools: Boolean = false,
    defaultName: (PetSpecies) -> String = { it.label },
    unlocked: Set<PetSpecies> = PetSpecies.adults.toSet(),
    gold: Int = Int.MAX_VALUE,
    diamonds: Int = 0,
    incubationMs: Long = 0,
    initialChoice: PetSpecies? = null,
    lockedHint: (PetSpecies) -> String = { "Bloqueada: vence a su jefe en la campaña y cómprala en la tienda." },
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<PetNameError?>(null) }
    // Especie elegida para el huevo (null: sorpresa).
    var chosen by remember { mutableStateOf(initialChoice?.takeIf { it in unlocked }) }
    // Especie bloqueada tocada (solo para ver por qué no se puede elegir).
    var inspected by remember { mutableStateOf<PetSpecies?>(null) }
    // Modo de pruebas: sacar una adulta (o el polluelo) al momento.
    var instant by remember { mutableStateOf(false) }
    var instantSpecies by remember { mutableStateOf(PetSpecies.chick) }
    val shownSpecies = if (instant) instantSpecies else chosen ?: PetSpecies.chick
    // Sin nombre escrito, se guarda con el nombre común de la especie (el que enseña la pista).
    val fallback = defaultName(shownSpecies)
    fun trySubmit() {
        val species = if (instant) instantSpecies.takeIf { it != PetSpecies.chick } else chosen
        val e = submit(name.ifBlank { fallback }, species, instant)
        if (e == null) onDismiss() else error = e
    }
    GameDialog(
        onDismiss = onDismiss,
        title = when {
            instant -> "${shownSpecies.label} en ${biome.label.lowercase()}"
            chosen != null -> "Huevo de ${chosen!!.label.lowercase()}"
            else -> "Huevo sorpresa en ${biome.label.lowercase()}"
        },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (testTools) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Adulta al instante (pruebas)", style = GameUi.bodyText(14.sp), modifier = Modifier.weight(1f))
                    GameSwitch(instant, { instant = it })
                }
            }
            if (instant) {
                BiomeSpeciesRow(
                    biome = biome, unlocked = PetSpecies.adults.toSet(), withChick = true,
                    selected = instantSpecies, onTap = { instantSpecies = it }, grid = true,
                )
                instantSpecies.takeIf { it != PetSpecies.chick }?.let { SpeciesInfo(it) }
            } else {
                BiomeSpeciesRow(
                    biome = biome, unlocked = unlocked, withChick = false, withSurprise = true,
                    selected = chosen ?: inspected?.takeIf { it !in unlocked },
                    surpriseSelected = chosen == null && inspected == null,
                    onTap = { tapped ->
                        if (tapped in unlocked) {
                            chosen = tapped.takeIf { it != chosen }
                            inspected = null
                        } else {
                            inspected = tapped.takeIf { it != inspected }
                        }
                    },
                    onSurprise = {
                        chosen = null
                        inspected = null
                    },
                )
                val locked = inspected
                when {
                    locked != null -> Text(lockedHint(locked), style = GameUi.bodyText(14.sp, GameUi.TextMuted), textAlign = TextAlign.Center)
                    chosen != null -> {
                        SpeciesInfo(chosen!!)
                        Text("Crecerá seguro a ${chosen!!.label.lowercase()}.", style = GameUi.noteText(13.sp))
                    }
                    else -> {
                        BirdFrame(PetSpecies.chick, 64.dp)
                        Text(
                            "Lo que le des de comer decidirá en qué pájaro se convierte. Toca una especie para elegirla con diamantes.",
                            style = GameUi.noteText(13.sp), textAlign = TextAlign.Center,
                        )
                    }
                }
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
            val pick = chosen
            when {
                instant -> WoodButton("Crear mascota", ::trySubmit, Modifier.fillMaxWidth(), icon = GameIcon.Egg)
                pick != null -> {
                    Text("Se incuba ${formatDuration(incubationMs)} y eclosiona.", style = GameUi.noteText(13.sp))
                    DiamondButton("Incubar huevo", DiamondRules.chosenEggPrice(pick), diamonds, ::trySubmit, Modifier.fillMaxWidth())
                }
                else -> {
                    Text(
                        "Se incuba ${formatDuration(incubationMs)} y eclosiona." + if (price > 0) " Cuesta $price de oro." else " ¡Este es gratis!",
                        style = GameUi.noteText(13.sp, if (price > 0) GameUi.Gold else GameUi.Success),
                    )
                    WoodButton(
                        if (price > 0) "Incubar huevo · $price de oro" else "Incubar huevo (gratis)",
                        if (gold >= price) ::trySubmit else null,
                        Modifier.fillMaxWidth(), icon = GameIcon.Egg,
                    )
                    if (gold < price) Text("Te faltan ${price - gold} de oro", style = GameUi.noteText(12.sp, GameUi.Danger))
                }
            }
        }
    }
}

/**
 * Las especies que viven en [biome], de la más común a la más rara: en una fila con desplazamiento
 * horizontal o, con [grid] (modo de pruebas, más cómoda para elegir), en una cuadrícula. Con
 * [withSurprise], delante va la **Sorpresa** ([surpriseSelected], [onSurprise]); con [withChick], el
 * polluelo. Las que no están en [unlocked] salen como una silueta negra genérica, sin nombre.
 * [selected] lleva el borde dorado; tocar una llama a [onTap]. Con [showPrices], las que se pueden
 * elegir llevan su precio en diamantes (también lo usa la ventana del huevo, para elegir su especie).
 */
@Composable
fun BiomeSpeciesRow(
    biome: Biome,
    unlocked: Set<PetSpecies>,
    withChick: Boolean,
    selected: PetSpecies?,
    onTap: (PetSpecies) -> Unit,
    grid: Boolean = false,
    withSurprise: Boolean = false,
    surpriseSelected: Boolean = false,
    onSurprise: () -> Unit = {},
    showPrices: Boolean = withSurprise,
) {
    val inBiome = PetSpecies.adults.filter { biome in it.biomes }.sortedWith(compareBy({ it.rarity }, { it.label }))
    val options = (if (withChick) listOf(PetSpecies.chick) else emptyList()) + inBiome
    if (grid) {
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
            if (withSurprise) item { SurpriseTile(surpriseSelected, onSurprise) }
            items(options.size) { index -> SpeciesTile(options[index], unlocked, selected, onTap, showPrice = showPrices) }
        }
    }
}

/** La casilla del huevo **sorpresa**: el huevo con un "?", y se paga con oro. */
@Composable
private fun SurpriseTile(selected: Boolean, onTap: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(68.dp)
            .clip(shape)
            .background(GameUi.Inset)
            .border(2.dp, if (selected) GameUi.Gold else Color.Transparent, shape)
            .clickable(onClick = onTap)
            .padding(2.dp),
    ) {
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            GameIconImage(GameIcon.Egg, 44.dp)
            OutlinedText("?", GameUi.title(20.sp), outlineWidth = 4f)
        }
        Text("Sorpresa", style = GameUi.bodyText(11.sp, if (selected) GameUi.Gold else GameUi.TextLight), maxLines = 1)
        GameIconImage(GameIcon.Coin, 12.dp)
    }
}

/**
 * Una especie de la lista del huevo: su dibujo (o la silueta, si está bloqueada), su nombre y su rareza;
 * con [showPrice], las que se pueden elegir llevan además su precio en diamantes.
 */
@Composable
private fun SpeciesTile(option: PetSpecies, unlocked: Set<PetSpecies>, selected: PetSpecies?, onTap: (PetSpecies) -> Unit, showPrice: Boolean = false) {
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
        if (open) BirdFrame(option, 48.dp) else BirdSilhouette(48.dp)
        Text(
            if (open) option.label else "???",
            style = GameUi.bodyText(11.sp, if (option == selected) GameUi.Gold else GameUi.TextLight),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        RarityStars(option.rarity, 9.dp)
        if (showPrice && open && option != PetSpecies.chick) {
            DiamondAmount(DiamondRules.chosenEggPrice(option), iconSize = 12.dp, fontSize = 11)
        }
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
