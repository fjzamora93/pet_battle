package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_food.presentation.label
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.secondaryElements
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_species.presentation.shortLabel
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.SpeciesShopRules
import com.petbattle.shared_features.pet_status.domain.SpeciesShopStatus
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.species_cards.domain.SpeciesLevels

/** Lo opaca que se ve una especie de la que ya hay alguna carta, pero que aún no se tiene. */
private const val COLLECTING_ALPHA = 0.45f

/**
 * El dibujo de [species] según lo que se sepa de ella en la partida: el suyo si ya es del jugador, **translúcido**
 * si aún se están reuniendo sus cartas (o está a la venta) y una **silueta negra** si no hay ninguna.
 */
@Composable
fun SpeciesPortrait(gameState: GameStateEntity, species: PetSpecies, size: Dp, modifier: Modifier = Modifier) {
    when {
        species.isChick || species in GameRules.unlockedSpecies(gameState) -> BirdFrame(species, size, modifier)
        SpeciesCardRules.isDiscovered(gameState, species) -> BirdFrame(species, size, modifier.alpha(COLLECTING_ALPHA))
        else -> BirdSilhouette(size, modifier, species)
    }
}

/** El nombre de [species] (con [short], el corto), o "???" si no hay ninguna carta suya. */
fun speciesName(gameState: GameStateEntity, species: PetSpecies, short: Boolean = false): String =
    if (species.isChick || gameState.gameMode == com.petbattle.shared_features.pet_status.domain.entities.GameMode.test ||
        SpeciesCardRules.isDiscovered(gameState, species)
    ) (if (short) species.shortLabel else species.label) else "???"

/** La barra de cartas de una especie con [cards]: hacia desbloquearla (azul) o hacia su siguiente nivel (morada). [added], las que se acaban de sumar. */
@Composable
fun SpeciesCardBar(species: PetSpecies, cards: Int, modifier: Modifier = Modifier, height: Dp = 10.dp, added: Int = 0) {
    val progress = SpeciesCardRules.progressFor(species, cards)?.let { it.copy(have = it.have + added) }
    val leveling = cards >= SpeciesCardRules.needed(species)
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        GameIconImage(GameIcon.Cards, height + 6.dp)
        GameBar(progress?.fraction ?: 1f, if (leveling) GameUi.Purple else GameUi.Diamond, Modifier.weight(1f), height = height)
        Text(progress?.let { "${it.have}/${it.need}" } ?: "Máx.", style = GameUi.text(11.sp), maxLines = 1)
    }
}

/** Estrellas de rareza [tier]: doradas las que tiene y apagadas las que no, hasta SpeciesRarity.MAX. */
@Composable
fun RarityStars(tier: Int, size: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        for (i in SpeciesRarity.MIN..SpeciesRarity.MAX) {
            GameIconImage(GameIcon.Star, size, Modifier.alpha(if (i <= tier) 1f else 0.25f))
        }
    }
}

/**
 * La información de una especie, la tenga o no el jugador: su nombre (si ya se ha descubierto) y su rareza, sus
 * elementos **primario y secundarios**, lo que come, dónde vive, cómo van sus cartas y, si está bloqueada, cómo se
 * desbloquea.
 */
@Composable
fun SpeciesInfo(species: PetSpecies, gameState: GameStateEntity, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${speciesName(gameState, species)} · ${tierLabel(species.rarity)} ", style = GameUi.text(14.sp, GameUi.Gold))
            RarityStars(species.rarity, 14.dp)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ElementLabel("Primario", species.element)
            for (element in species.secondaryElements) ElementLabel("Secundario", element)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            GameIconImage(GameIcon.Feed, 20.dp)
            for (food in species.diet) GameIconImage(food.icon, 24.dp, contentDescription = food.label)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameIconImage(GameIcon.Biome, 20.dp)
            Text(" " + species.biomes.joinToString { it.label.lowercase() }, style = GameUi.bodyText(13.sp))
        }
        // Las cartas: hacia desbloquearla o, ya completa, hacia su siguiente nivel.
        SpeciesCardBar(species, SpeciesCardRules.cardsOf(gameState, species), Modifier.fillMaxWidth(0.8f))
        speciesStatusText(gameState, species)?.let {
            Text(it, style = GameUi.noteText(13.sp), textAlign = TextAlign.Center)
        }
    }
}

/** Los elementos de [species] y lo que come, en una línea: lo que no se ve en su casilla al elegir un huevo. */
@Composable
fun SpeciesTraits(species: PetSpecies, modifier: Modifier = Modifier) {
    FlowRow(
        modifier, horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        ElementLabel("Primario", species.element)
        for (element in species.secondaryElements) ElementLabel("Secundario", element)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            GameIconImage(GameIcon.Feed, 20.dp)
            for (food in species.diet) GameIconImage(food.icon, 26.dp, contentDescription = food.label)
        }
    }
}

/** Lo que da cada nivel de la especie, con los que ya tiene marcados. */
@Composable
private fun SpeciesPerks(species: PetSpecies, gameState: GameStateEntity, modifier: Modifier = Modifier) {
    val level = SpeciesCardRules.levelOf(gameState, species)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Nivel de especie: $level de ${SpeciesLevels.MAX_LEVEL}", style = GameUi.text(14.sp, GameUi.Gold))
        for ((i, perk) in SpeciesLevels.perksOf(species).withIndex()) {
            val reached = i < level
            Text(
                "${if (reached) "✓" else "•"} Nivel ${i + 1}: ${perk.label}",
                style = GameUi.bodyText(13.sp, if (reached) GameUi.Success else GameUi.TextMuted),
            )
        }
    }
}

/** Un elemento con su icono, bajo su papel ([role]). */
@Composable
private fun ElementLabel(role: String, element: PetElement) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        GameIconImage(element.gameIcon, 24.dp)
        Column {
            Text(role, style = GameUi.noteText(11.sp))
            Text(element.label, style = GameUi.bodyText(13.sp))
        }
    }
}

/** Qué falta para tener [species]; null si ya es del jugador. */
private fun speciesStatusText(gameState: GameStateEntity, species: PetSpecies): String? =
    when (SpeciesShopRules.statusOf(gameState, species)) {
        SpeciesShopStatus.owned -> null
        SpeciesShopStatus.forSale -> "¡Cartas completas! Cómprala en la tienda por ${SpeciesShopRules.price(species)} de oro."
        SpeciesShopStatus.collecting, SpeciesShopStatus.hidden -> {
            val missing = SpeciesCardRules.needed(species) - SpeciesCardRules.cardsOf(gameState, species)
            "Bloqueada: ${if (missing == 1) "le falta 1 carta" else "le faltan $missing cartas"}."
        }
    }

/** La ventana con todo lo que se sabe de una especie y lo que da cada uno de sus niveles ([SpeciesInfo]). */
@Composable
fun SpeciesInfoDialog(species: PetSpecies, gameState: GameStateEntity, onDismiss: () -> Unit) {
    GameDialog(onDismiss = onDismiss, title = speciesName(gameState, species), maxWidth = 680.dp) {
        // En horizontal, al lado: se ve entera sin desplazarse.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val sheet: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                    SpeciesPortrait(gameState, species, 72.dp)
                    SpeciesInfo(species, gameState)
                }
            }
            if (maxWidth >= 480.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    sheet(Modifier.weight(1.2f))
                    SpeciesPerks(species, gameState, Modifier.weight(1f))
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sheet(Modifier.fillMaxWidth())
                    SpeciesPerks(species, gameState)
                }
            }
        }
    }
}
