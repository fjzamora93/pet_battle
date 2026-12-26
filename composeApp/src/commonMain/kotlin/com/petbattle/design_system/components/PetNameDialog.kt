package com.petbattle.design_system.components

import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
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
import com.petbattle.shared_features.pet_species.presentation.shortLabel
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.PetNameError
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import kotlinx.coroutines.launch

/**
 * Comprar un **huevo** para [biome] y ponerle nombre. Arriba, la fila de lo que puede salir: primero
 * la **Sorpresa** (elegida de entrada) y después las especies del bioma de la más común a la más rara
 * ([BiomeSpeciesRow]; las aún bloqueadas, [unlocked], en silueta o translúcidas según sus cartas en [collection]).
 * Arriba va su rareza y su precio; al tocar cualquiera, bloqueada o no, debajo salen sus elementos y su comida
 * ([SpeciesTraits]) y nada más: cabe todo sin desplazarse.
 * - **Sorpresa**: se paga con oro ([price]; 0 = gratis) y lo que coma el polluelo decidirá su especie.
 * - **Una especie** (tocándola, si está desbloqueada): se paga con **diamantes** (DiamondRules.chosenEggPrice)
 *   y crecerá seguro a esa. Al estilo de las tiendas de los juegos de cartas: el huevo normal con la
 *   moneda del juego y el elegido con la premium, en la misma ventana.
 * Debajo, el nombre (vacío: el común de la especie, [defaultName]) y el botón de incubar; el huevo
 * tarda [incubationMs] en eclosionar. [submit] lo compra (con la especie elegida, o null) y devuelve
 * el motivo del fallo, o `null` si tiene éxito. [initialChoice]: especie elegida al abrir.
 *
 * Con [guided] (el tutorial) solo está el huevo sorpresa, gratis: ni especies ni precios.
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
    guided: Boolean = false,
    /** La partida, para lo que se sabe de cada especie (sus cartas). */
    collection: GameStateEntity = GameStateEntity.newGame,
) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<PetNameError?>(null) }
    // Especie elegida para el huevo (null: sorpresa).
    var chosen by remember { mutableStateOf(initialChoice?.takeIf { it in unlocked }) }
    // Especie bloqueada que se ha tocado: se ve su información, pero no se puede elegir.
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
        maxWidth = 640.dp,
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (testTools) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Adulta al instante (pruebas)", style = GameUi.debugText(13.sp), modifier = Modifier.weight(1f))
                    GameSwitch(instant, { instant = it })
                }
            }
            if (instant) {
                BiomeSpeciesRow(
                    biome = biome, unlocked = PetSpecies.adults.toSet(), withChick = true,
                    selected = instantSpecies, onTap = { instantSpecies = it }, collection = collection,
                )
                instantSpecies.takeIf { it != PetSpecies.chick }?.let { SpeciesTraits(it) }
            } else if (guided) {
                GameIconImage(GameIcon.Egg, 84.dp)
            } else {
                BiomeSpeciesRow(
                    biome = biome, unlocked = unlocked, withChick = false, withSurprise = true,
                    selected = chosen ?: inspected,
                    surpriseSelected = chosen == null && inspected == null, surprisePrice = price,
                    collection = collection,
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
                // De la tocada, solo lo que no sale ya arriba: sus elementos y lo que come.
                (inspected ?: chosen)?.let { SpeciesTraits(it) }
            }
            // El nombre y el botón, en la misma línea si hay sitio (no en el reloj): así cabe todo sin desplazarse.
            val nameField: @Composable (Modifier) -> Unit = { modifier ->
                GameTextField(
                    value = name,
                    onValueChange = {
                        if (it.length <= GameRules.MAX_NAME_LENGTH) name = it
                        error = null
                    },
                    label = "Nombre",
                    placeholder = fallback,
                    isError = error != null,
                    supporting = error?.message,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { trySubmit() }),
                    modifier = modifier,
                )
            }
            val buyButton: @Composable ColumnScope.() -> Unit = {
                val pick = chosen
                when {
                    instant -> WoodButton("Crear mascota", ::trySubmit, Modifier.fillMaxWidth(), icon = GameIcon.Egg)
                    // El botón dice cuánto tarda: sin frases aparte.
                    pick != null ->
                        DiamondButton("Incubar · ${formatDuration(incubationMs)}", DiamondRules.chosenEggPrice(pick), diamonds, ::trySubmit, Modifier.fillMaxWidth(), what = "Un huevo de ${pick.label.lowercase()}.")
                    else -> {
                        WoodButton(
                            if (price > 0) "Incubar · ${formatDuration(incubationMs)} · $price" else "Incubar gratis · ${formatDuration(incubationMs)}",
                            if (gold >= price) ::trySubmit else null,
                            Modifier.tutorialTarget(TutorialTarget.hatch, ArrowSide.above).fillMaxWidth(), icon = if (price > 0) GameIcon.Coin else GameIcon.Egg,
                        )
                        if (gold < price) Text("Te faltan ${price - gold} de oro", style = GameUi.noteText(12.sp, GameUi.Danger))
                    }
                }
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth >= 440.dp) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        nameField(Modifier.weight(1f))
                        Column(Modifier.weight(1f), content = buyButton)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        nameField(Modifier.fillMaxWidth())
                        buyButton()
                    }
                }
            }
        }
    }
}

/**
 * Las especies que viven en [biome], de la más común a la más rara: en una fila con desplazamiento
 * horizontal (y flechas a los lados si no caben) o, con [grid] (modo de pruebas, más cómoda para elegir), en una cuadrícula. Con
 * [withSurprise], delante va la **Sorpresa** ([surpriseSelected], [onSurprise]); con [withChick], el
 * polluelo. Las que no están en [unlocked] salen según sus cartas en [collection] ([SpeciesPortrait]): su silueta
 * negra, sin nombre, o su dibujo translúcido.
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
    /** Lo que cuesta en oro la Sorpresa (0: gratis). */
    surprisePrice: Int = 0,
    onSurprise: () -> Unit = {},
    showPrices: Boolean = withSurprise,
    collection: GameStateEntity = GameStateEntity.newGame,
    /** Debajo de cada una, sus cartas: lo que lleva para desbloquearse o para su siguiente nivel (la tienda). */
    showProgress: Boolean = false,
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
            items(options.size) { index -> SpeciesTile(options[index], unlocked, selected, onTap, collection) }
        }
    } else {
        val list = rememberLazyListState()
        val scope = rememberCoroutineScope()
        // Con el ratón una fila no se arrastra: las flechas pasan de página y avisan de que hay más.
        fun turn(direction: Int): () -> Unit = {
            scope.launch { list.animateScrollBy(direction * list.layoutInfo.viewportSize.width * 0.8f) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val scrolls = list.canScrollBackward || list.canScrollForward
            if (scrolls) WoodIconButton(GameIcon.ArrowDown, "Especies anteriores", if (list.canScrollBackward) turn(-1) else null, Modifier.rotate(90f), size = 32.dp)
            LazyRow(Modifier.weight(1f), state = list, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (withSurprise) item { SurpriseTile(surpriseSelected, surprisePrice, onSurprise) }
                items(options.size) { index -> SpeciesTile(options[index], unlocked, selected, onTap, collection, showPrice = showPrices, showProgress = showProgress) }
            }
            if (scrolls) WoodIconButton(GameIcon.ArrowDown, "Más especies", if (list.canScrollForward) turn(1) else null, Modifier.rotate(-90f), size = 32.dp)
        }
    }
}

/** La casilla del huevo **sorpresa**: el huevo con un "?", y se paga con oro. */
@Composable
private fun SurpriseTile(selected: Boolean, price: Int, onTap: () -> Unit) {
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            GameIconImage(GameIcon.Coin, 12.dp)
            Text(if (price == 0) "Gratis" else "$price", style = GameUi.text(11.sp, GameUi.Gold))
        }
    }
}

/**
 * Una especie de la lista del huevo: su dibujo (translúcido o en silueta, si está bloqueada), su nombre y su rareza;
 * con [showPrice], las que se pueden elegir llevan además su precio en diamantes; con [showProgress], su nivel y sus cartas.
 */
@Composable
private fun SpeciesTile(option: PetSpecies, unlocked: Set<PetSpecies>, selected: PetSpecies?, onTap: (PetSpecies) -> Unit, collection: GameStateEntity, showPrice: Boolean = false, showProgress: Boolean = false) {
    val open = option == PetSpecies.chick || option in unlocked
    val shape = RoundedCornerShape(8.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(if (showProgress) 96.dp else 68.dp)
            .clip(shape)
            .background(GameUi.Inset)
            .border(2.dp, if (option == selected) GameUi.Gold else Color.Transparent, shape)
            .clickable { onTap(option) }
            .padding(if (showProgress) 4.dp else 2.dp),
    ) {
        if (open) BirdFrame(option, 48.dp) else SpeciesPortrait(collection, option, 48.dp)
        Text(
            if (open) option.shortLabel else speciesName(collection, option, short = true),
            style = GameUi.bodyText(11.sp, if (option == selected) GameUi.Gold else GameUi.TextLight),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        RarityStars(option.rarity, 9.dp)
        if (showPrice && open && option != PetSpecies.chick) {
            DiamondAmount(DiamondRules.chosenEggPrice(option), iconSize = 12.dp, fontSize = 11)
        }
        if (showProgress) {
            Text(
                if (open) "Nivel ${SpeciesCardRules.levelOf(collection, option)}" else "Bloqueada",
                style = GameUi.text(11.sp, if (open) GameUi.Success else GameUi.TextMuted), maxLines = 1,
            )
            SpeciesCardBar(option, SpeciesCardRules.cardsOf(collection, option), Modifier.fillMaxWidth(), height = 8.dp)
        }
    }
}

val PetNameError.message get() = when (this) {
    PetNameError.empty -> "Ponle un nombre para poder guardarla"
    PetNameError.tooLong -> "Máximo ${GameRules.MAX_NAME_LENGTH} caracteres"
    PetNameError.taken -> "Ya tienes una mascota con ese nombre"
}
