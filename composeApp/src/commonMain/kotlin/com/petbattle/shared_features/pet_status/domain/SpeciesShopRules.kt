package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity

/** Lo que cuesta desbloquear una especie en la tienda: [gold] de oro o, las de pago, [diamonds] diamantes. */
data class SpeciesPrice(val gold: Int = 0, val diamonds: Int = 0) {
    val inDiamonds: Boolean get() = diamonds > 0
}

/** En qué punto está una especie de la tienda para una partida ([SpeciesShopRules.statusOf]). */
enum class SpeciesShopStatus {
    /** Aún no se ha vencido a su jefe: en la tienda sale como una silueta negra. */
    hidden,
    /** Ya se ha vencido a su jefe: se puede comprar. */
    forSale,
    /** Comprada (o de las que se tienen desde el principio): ya sale en tus biomas. */
    owned,
}

/**
 * **Tienda de especies** (pestaña Especies). Las **comunes** (★) se tienen desde el principio; las
 * demás hay que desbloquearlas en **dos pasos**:
 * 1. **Vencer a su jefe** en la campaña (CampaignCatalog.bossSpecies) la pone **a la venta**; hasta
 *    entonces sale en la tienda como una silueta negra ([SpeciesShopStatus.hidden]).
 * 2. **Comprarla** ([buy]) la desbloquea en tus biomas: ya puede salir de los polluelos y elegirse en
 *    los huevos (GameRules.unlockedSpecies). La mayoría se pagan con **oro**, según su rareza
 *    ([goldPrice]); las de pago (DiamondRules.premiumSpecies), con **diamantes**.
 *
 * En el **modo de pruebas** todo está a la venta (la campaña está abierta) y las de oro ya son tuyas
 * (el oro no cuesta); las de diamantes hay que comprarlas, para poder probar la compra.
 */
object SpeciesShopRules {
    /** Oro que cuesta una especie según su rareza (las comunes, ★, no se venden: se tienen ya). */
    fun goldPrice(rarity: Int): Int = when (rarity) {
        2 -> 50
        3 -> 100
        4 -> 200
        else -> 400
    }

    /** Las especies de la tienda: todas menos las comunes, de la más común a la más rara. */
    val shopSpecies: List<PetSpecies> = PetSpecies.adults.filter { it.rarity > 1 }.sortedBy { it.rarity }

    /** Lo que cuesta [species]: en diamantes si es de pago, si no en oro ([goldPrice]). */
    fun price(species: PetSpecies): SpeciesPrice =
        DiamondRules.premiumSpecies[species]?.let { SpeciesPrice(diamonds = it) } ?: SpeciesPrice(gold = goldPrice(species.rarity))

    /** Especies de los jefes ya vencidos en la campaña. */
    fun bossesBeaten(gameState: GameStateEntity): Set<PetSpecies> =
        CampaignCatalog.nodes.take(gameState.campaignProgress).filter { it.isBoss }
            .map { CampaignCatalog.bossSpecies(it.level) }.toSet()

    /** Cómo está [species] en la tienda para [gameState] (ver [SpeciesShopStatus]). */
    fun statusOf(gameState: GameStateEntity, species: PetSpecies): SpeciesShopStatus = when {
        species in GameRules.unlockedSpecies(gameState) -> SpeciesShopStatus.owned
        gameState.gameMode != GameMode.normal || species in bossesBeaten(gameState) -> SpeciesShopStatus.forSale
        else -> SpeciesShopStatus.hidden
    }

    /** Si se puede comprar [species] ya: está a la venta y alcanza el oro (o los diamantes). */
    fun canBuy(gameState: GameStateEntity, species: PetSpecies): Boolean {
        if (statusOf(gameState, species) != SpeciesShopStatus.forSale) return false
        val price = price(species)
        return gameState.gold >= price.gold && gameState.diamonds >= price.diamonds
    }

    /** Compra [species] (la desbloquea en tus biomas); null si no se puede ([canBuy]). */
    fun buy(gameState: GameStateEntity, species: PetSpecies): GameStateEntity? {
        if (!canBuy(gameState, species)) return null
        val price = price(species)
        return gameState.copy(
            gold = gameState.gold - price.gold,
            diamonds = gameState.diamonds - price.diamonds,
            purchasedSpecies = gameState.purchasedSpecies + species,
        )
    }
}
