package com.petbattle.shared_features.diamonds.domain

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity

/** Un paquete de diamantes de la tienda: [amount] diamantes por [price] (texto; el pago aún es simulado). */
data class DiamondPack(val amount: Int, val price: String)

/**
 * Lo que se compra con diamantes en la sección de recursos de la tienda: oro ([gold]) o barras de
 * energía ([energyBars], que llenan la energía de una mascota al momento), por [cost] diamantes.
 */
enum class DiamondOffer(val cost: Int, val gold: Int = 0, val energyBars: Int = 0) {
    goldSmall(cost = 10, gold = 50),
    goldMedium(cost = 25, gold = 150),
    goldLarge(cost = 70, gold = 500),
    energyBar(cost = 5, energyBars = 1),
    energyBarPack(cost = 20, energyBars = 5),
}

/**
 * Los **diamantes**, la moneda premium. En la ambientación, los recogen las **urracas** y te los traen
 * (por eso salen juntos en los banners de la tienda). Se consiguen
 * comprándolos (de momento el pago es **simulado**: se elige la cantidad y se da al momento,
 * [purchase]) y, en poca cantidad, en los cofres de la rutina diaria (DailyRules). Sirve para:
 * - **acelerar esperas** ([speedUpCost], 1 por minuto): la incubación de un huevo, el crecimiento de un polluelo y
 *   el entrenamiento de una mejora de habilidad;
 * - comprar los recursos más difíciles de conseguir ([DiamondOffer]: oro y barras de energía);
 * - comprar **paquetes de cartas** de especies (CardPack, SpeciesCardRules) y el **bioma de pago** ([premiumBiome]);
 * - elegir la especie de un huevo nuevo ([chosenEggPrice]).
 *
 * En el **modo de pruebas** se empieza cada sesión con [TEST_MODE_DIAMONDS] (no se guarda nada) y se
 * puede comprar más igual que en la partida normal.
 */
object DiamondRules {
    /** Diamantes con los que empieza cada sesión del modo de pruebas (GameRules.setGameMode). */
    const val TEST_MODE_DIAMONDS = 1_000

    /** Lo más que se puede comprar de una vez escribiendo la cantidad. */
    const val MAX_PURCHASE = 100_000

    /** Los paquetes de la tienda de diamantes, con lo que costarán cuando el pago sea real. */
    val packs = listOf(
        DiamondPack(80, "0,99 €"),
        DiamondPack(500, "4,99 €"),
        DiamondPack(1_200, "9,99 €"),
        DiamondPack(2_500, "19,99 €"),
        DiamondPack(6_500, "49,99 €"),
    )

    /** El único bioma de pago: se desbloquea con diamantes (los demás, con oro). */
    val premiumBiome = Biome.highlands

    /** Diamantes que cuesta [premiumBiome]. */
    const val PREMIUM_BIOME_PRICE = 150

    /** Si [biome] es el de pago. */
    fun isPremium(biome: Biome) = biome == premiumBiome

    /**
     * Diamantes que cuesta un huevo de la especie [species] elegida (en vez de la sorpresa, que se paga con
     * oro): más cuanto más rara.
     */
    fun chosenEggPrice(species: PetSpecies): Int = when (species.rarity) {
        1 -> 10
        2 -> 20
        3 -> 40
        4 -> 80
        else -> 150
    }

    /** Lo que se acelera con cada diamante: un minuto. */
    const val MS_PER_DIAMOND = 60_000L

    /**
     * Diamantes que cuesta terminar ya **cualquier** espera a la que le faltan [remainingMs]: 1 por minuto,
     * redondeado hacia arriba (1 segundo cuenta como un minuto); 0 si ya ha terminado.
     */
    fun speedUpCost(remainingMs: Long): Int =
        if (remainingMs <= 0) 0 else ((remainingMs + MS_PER_DIAMOND - 1) / MS_PER_DIAMOND).toInt()

    /** Compra [amount] diamantes (pago simulado: se da al momento). No hace nada fuera de 1..[MAX_PURCHASE]. */
    fun purchase(state: GameStateEntity, amount: Int): GameStateEntity =
        if (amount !in 1..MAX_PURCHASE) state else state.copy(diamonds = state.diamonds + amount)

    /** Gasta [cost] diamantes; null si no alcanza. */
    fun spend(state: GameStateEntity, cost: Int): GameStateEntity? =
        if (cost < 0 || state.diamonds < cost) null else state.copy(diamonds = state.diamonds - cost)

    /** Diamantes que faltan para pagar [cost] (0 si alcanza). */
    fun missing(state: GameStateEntity, cost: Int) = (cost - state.diamonds).coerceAtLeast(0)

    /** Compra [offer] (oro o barras de energía); null si no alcanzan los diamantes. */
    fun buyOffer(state: GameStateEntity, offer: DiamondOffer): GameStateEntity? =
        spend(state, offer.cost)?.let { it.copy(gold = it.gold + offer.gold, energyBars = it.energyBars + offer.energyBars) }
}
