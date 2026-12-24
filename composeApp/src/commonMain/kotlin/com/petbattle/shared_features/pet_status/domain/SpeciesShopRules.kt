package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules

/** En qué punto está una especie de la tienda para una partida ([SpeciesShopRules.statusOf]). */
enum class SpeciesShopStatus {
    /** Sin ninguna carta suya: una silueta negra sin nombre. */
    hidden,
    /** Con alguna carta, pero no todas: se ven su nombre y su dibujo translúcido. */
    collecting,
    /** Con todas sus cartas: se puede comprar. */
    forSale,
    /** Comprada (o de las iniciales): ya sale en tus biomas. */
    owned,
}

/**
 * **Tienda de especies** (pestaña Especies). Las cuatro **iniciales** (SpeciesCardRules.starters) se tienen desde
 * el principio; las demás hay que desbloquearlas en **dos pasos**:
 * 1. **Reunir sus cartas** (SpeciesCardRules: de los paquetes y de vencer a su jefe) la pone **a la venta**. Sin
 *    ninguna sale como una silueta negra ([SpeciesShopStatus.hidden]); con alguna, ya se ve cuál es
 *    ([SpeciesShopStatus.collecting]).
 * 2. **Comprarla** ([buy]) con **oro**, según su rareza ([goldPrice]), la desbloquea en tus biomas: ya puede
 *    salir de los polluelos y elegirse en los huevos (GameRules.unlockedSpecies).
 *
 * En el **modo de pruebas** libre ya son todas tuyas.
 */
object SpeciesShopRules {
    /** Oro que cuesta una especie según su rareza. */
    fun goldPrice(rarity: Int): Int = when (rarity) {
        1 -> 25
        2 -> 50
        3 -> 100
        4 -> 200
        else -> 400
    }

    /** Las especies de la tienda: todas menos las iniciales, de la más común a la más rara. */
    val shopSpecies: List<PetSpecies> = PetSpecies.adults.filter { !SpeciesCardRules.isStarter(it) }.sortedBy { it.rarity }

    /** El oro que cuesta [species] ([goldPrice]). */
    fun price(species: PetSpecies): Int = goldPrice(species.rarity)

    /** Cómo está [species] en la tienda para [gameState] (ver [SpeciesShopStatus]). */
    fun statusOf(gameState: GameStateEntity, species: PetSpecies): SpeciesShopStatus = when {
        species in GameRules.unlockedSpecies(gameState) -> SpeciesShopStatus.owned
        SpeciesCardRules.isComplete(gameState, species) -> SpeciesShopStatus.forSale
        SpeciesCardRules.isDiscovered(gameState, species) -> SpeciesShopStatus.collecting
        else -> SpeciesShopStatus.hidden
    }

    /** Si se puede comprar [species] ya: está a la venta y alcanza el oro. */
    fun canBuy(gameState: GameStateEntity, species: PetSpecies): Boolean =
        statusOf(gameState, species) == SpeciesShopStatus.forSale && gameState.gold >= price(species)

    /** Compra [species] (la desbloquea en tus biomas); null si no se puede ([canBuy]). */
    fun buy(gameState: GameStateEntity, species: PetSpecies): GameStateEntity? {
        if (!canBuy(gameState, species)) return null
        return gameState.copy(
            gold = gameState.gold - price(species),
            purchasedSpecies = gameState.purchasedSpecies + species,
        )
    }
}
