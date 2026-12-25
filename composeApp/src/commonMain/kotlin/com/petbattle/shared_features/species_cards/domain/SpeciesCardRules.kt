package com.petbattle.shared_features.species_cards.domain

import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Un **paquete de cartas** de especies: cuantas más cartas ([cards]), mejor. [cost], en diamantes; [odds], la
 * probabilidad (en %) de que cada carta sea de una especie de 1 a 5 estrellas; al menos una carta es de
 * [guaranteed] estrellas o más.
 */
@Serializable
enum class CardPack(val cards: Int, val cost: Int, val odds: List<Int>, val guaranteed: Int) {
    normal(cards = 3, cost = 20, odds = listOf(58, 28, 10, 3, 1), guaranteed = 1),
    special(cards = 5, cost = 60, odds = listOf(34, 34, 21, 8, 3), guaranteed = 3),
    legendary(cards = 7, cost = 150, odds = listOf(8, 28, 34, 21, 9), guaranteed = 4),
}

/** Una carta sacada de un paquete: su especie y cuántas tenía el jugador de ella [before] de sacarla. */
data class CardDraw(val species: PetSpecies, val before: Int) {
    val after: Int get() = before + 1

    /** Es la primera carta de una especie que estaba oculta. */
    val isNew: Boolean get() = before == 0 && !SpeciesCardRules.isStarter(species)

    /** Con esta carta se completa la especie: ya se puede comprar en la tienda. */
    val completes: Boolean get() = !SpeciesCardRules.isStarter(species) && after == SpeciesCardRules.needed(species)

    /** El nivel de especie que se alcanza con esta carta; null si no sube. */
    val levelUp: Int? get() = SpeciesCardRules.levelFor(species, after).takeIf { it > SpeciesCardRules.levelFor(species, before) }
}

/** Por dónde va una barra de cartas: [have] de [need] (hacia desbloquear la especie o hacia su siguiente nivel). */
data class CardProgress(val have: Int, val need: Int) {
    val fraction: Float get() = if (need <= 0) 1f else (have.toFloat() / need).coerceIn(0f, 1f)
}

/**
 * Las **cartas coleccionables** de especies. Salen de los paquetes ([CardPack]), que se compran con diamantes
 * o se ganan jugando, y de vencer por primera vez a cada jefe de la campaña ([bossCards]). Cada carta es un
 * punto de su especie (GameStateEntity.speciesCards):
 * 1. **Bloqueada**: hasta la primera carta es una silueta negra sin nombre.
 * 2. **En camino**: con alguna carta ya se ven su nombre y su dibujo translúcido, y una barra que se llena
 *    hasta las que hacen falta ([needed], más cuanto más rara).
 * 3. **Completa**: se puede comprar en la tienda con oro (SpeciesShopRules) para criarla.
 * 4. **Cartas de más**: suben el nivel de la especie ([levelOf], SpeciesLevels), que da mejoras suaves en combate.
 *
 * Las especies **iniciales** ([starters]) se tienen desde el principio: todas sus cartas cuentan para el nivel.
 */
object SpeciesCardRules {
    /**
     * Las especies que se tienen al empezar: una de cada uno de los cuatro primeros elementos de la campaña
     * (fuego, aire, agua y tierra), con alguna en cada bioma. Los demás elementos se descubren después.
     */
    val starters: Set<PetSpecies> = linkedSetOf(PetSpecies.robin, PetSpecies.houseMartin, PetSpecies.blackHeadedGull, PetSpecies.sparrow)

    fun isStarter(species: PetSpecies) = species in starters

    /** Dentro de su rareza, una especie empezada y sin completar sale este número de veces más: así se acaban las colecciones. */
    const val STARTED_WEIGHT = 3

    /** Cartas de más que cuesta cada nivel de especie, del 1 al SpeciesLevels.MAX_LEVEL. */
    val LEVEL_COSTS = listOf(2, 4, 6, 8, 10)

    /** Cartas que hacen falta para completar [species], según su rareza; 0 en las iniciales. */
    fun needed(species: PetSpecies): Int = if (isStarter(species)) 0 else when (species.rarity) {
        1 -> 2
        2 -> 3
        3 -> 5
        4 -> 7
        else -> 10
    }

    fun cardsOf(state: GameStateEntity, species: PetSpecies): Int = state.speciesCards[species] ?: 0

    /** Ya se ven su nombre y su dibujo: es de las iniciales, está comprada o tiene alguna carta. */
    fun isDiscovered(state: GameStateEntity, species: PetSpecies) =
        isStarter(species) || species in state.purchasedSpecies || cardsOf(state, species) > 0

    /** Tiene todas las cartas para ponerse a la venta. */
    fun isComplete(state: GameStateEntity, species: PetSpecies) = cardsOf(state, species) >= needed(species)

    /** El nivel de especie que dan [cards] cartas de [species]: las que pasan de [needed], según [LEVEL_COSTS]. */
    fun levelFor(species: PetSpecies, cards: Int): Int {
        var left = cards - needed(species)
        var level = 0
        for (cost in LEVEL_COSTS) {
            if (left < cost) break
            left -= cost
            level++
        }
        return level
    }

    fun levelOf(state: GameStateEntity, species: PetSpecies): Int = levelFor(species, cardsOf(state, species))

    /** Las mejoras en combate de las mascotas de [species] del jugador. */
    fun bonusOf(state: GameStateEntity, species: PetSpecies): SpeciesBonus = SpeciesLevels.bonusOf(species, levelOf(state, species))

    /** La barra de [species] con [cards] cartas: hacia completarla o, ya completa, hacia su siguiente nivel; null en el nivel máximo. */
    fun progressFor(species: PetSpecies, cards: Int): CardProgress? {
        val needed = needed(species)
        if (cards < needed) return CardProgress(cards, needed)
        val level = levelFor(species, cards)
        if (level >= SpeciesLevels.MAX_LEVEL) return null
        return CardProgress(cards - needed - LEVEL_COSTS.take(level).sum(), LEVEL_COSTS[level])
    }

    fun progressOf(state: GameStateEntity, species: PetSpecies): CardProgress? = progressFor(species, cardsOf(state, species))

    /** Suma [count] cartas de [species]. */
    fun addCards(state: GameStateEntity, species: PetSpecies, count: Int): GameStateEntity =
        if (count <= 0) state else state.copy(speciesCards = state.speciesCards + (species to cardsOf(state, species) + count))

    /** Las cartas que da la primera victoria contra el jefe [species]: la mitad de las que hacen falta (por lo alto), y 1 en las iniciales. */
    fun bossCards(species: PetSpecies): Int = ((needed(species) + 1) / 2).coerceAtLeast(1)

    /**
     * Las cartas que daría ganar el punto [node] de la campaña: solo si es un jefe y es la **primera** vez que se
     * supera. null si no da.
     */
    fun bossReward(state: GameStateEntity, node: Int): Pair<PetSpecies, Int>? {
        val point = CampaignCatalog.nodes.getOrNull(node)?.takeIf { it.isBoss && node >= state.campaignProgress } ?: return null
        val species = CampaignCatalog.bossSpecies(point.level)
        return species to bossCards(species)
    }

    // --- Paquetes ---------------------------------------------------------------------------

    /** Paquetes de [pack] guardados sin abrir. */
    fun packsOf(state: GameStateEntity, pack: CardPack): Int = state.cardPacks[pack] ?: 0

    /** Todos los paquetes sin abrir. */
    fun unopened(state: GameStateEntity): Int = state.cardPacks.values.sum()

    /** Guarda [count] paquetes de [pack] sin abrir. */
    fun addPacks(state: GameStateEntity, pack: CardPack, count: Int = 1): GameStateEntity =
        if (count <= 0) state else state.copy(cardPacks = state.cardPacks + (pack to packsOf(state, pack) + count))

    /** Compra un paquete con diamantes (se guarda sin abrir); null si no alcanzan. */
    fun buyPack(state: GameStateEntity, pack: CardPack): GameStateEntity? =
        DiamondRules.spend(state, pack.cost)?.let { addPacks(it, pack) }

    /** Abre un paquete guardado: suma sus cartas y dice cuáles han salido; null si no queda ninguno. */
    fun openPack(state: GameStateEntity, pack: CardPack, random: Random): Pair<GameStateEntity, List<CardDraw>>? {
        val left = packsOf(state, pack) - 1
        if (left < 0) return null
        var next = state.copy(cardPacks = if (left == 0) state.cardPacks - pack else state.cardPacks + (pack to left))
        val rarities = List(pack.cards) { rollRarity(pack, random) }.toMutableList()
        // La garantizada: si no ha salido ninguna, la última carta se sortea entre las de esas rarezas.
        if (rarities.none { it >= pack.guaranteed }) rarities[rarities.lastIndex] = rollRarity(pack, random, from = pack.guaranteed)
        // De la menos a la más rara: lo mejor se destapa al final.
        val draws = rarities.sorted().map { rarity ->
            val species = pick(next, rarity, random)
            CardDraw(species, cardsOf(next, species)).also { next = addCards(next, species, 1) }
        }
        return next to draws
    }

    /** Una rareza al azar según las probabilidades de [pack], solo entre las de [from] estrellas o más. */
    private fun rollRarity(pack: CardPack, random: Random, from: Int = 1): Int {
        val odds = pack.odds.drop(from - 1)
        var roll = random.nextInt(odds.sum())
        for ((i, weight) in odds.withIndex()) {
            if (roll < weight) return from + i
            roll -= weight
        }
        return pack.odds.size
    }

    /** Una especie de [rarity] estrellas al azar; las empezadas y sin completar pesan [STARTED_WEIGHT] veces más. */
    private fun pick(state: GameStateEntity, rarity: Int, random: Random): PetSpecies {
        val pool = PetSpecies.adults.filter { it.rarity == rarity }
        val weighted = pool.flatMap { species ->
            val started = cardsOf(state, species) > 0 && !isComplete(state, species)
            List(if (started) STARTED_WEIGHT else 1) { species }
        }
        return weighted.random(random)
    }

    /**
     * Las partidas de antes de las cartas no pierden lo suyo: las especies que ya tenían desbloqueadas (compradas o
     * con alguna mascota) quedan completas y compradas, y las de los jefes vencidos (que estaban a la venta), completas.
     */
    fun adopt(state: GameStateEntity): GameStateEntity {
        if (state.speciesCardsReady) return keepWagtail(state)
        val owned = (state.purchasedSpecies + state.pets.flatMap { listOfNotNull(it.species, it.destinedSpecies) })
            .filter { it != PetSpecies.chick && !isStarter(it) }.distinct()
        val beaten = CampaignCatalog.nodes.take(state.campaignProgress).filter { it.isBoss }.map { CampaignCatalog.bossSpecies(it.level) }
        val cards = (owned + beaten).distinct().filter { !isStarter(it) }.associateWith { maxOf(needed(it), cardsOf(state, it)) }
        return state.copy(speciesCards = state.speciesCards + cards, purchasedSpecies = owned, speciesCardsReady = true)
    }

    /**
     * La lavandera era una de las iniciales, hasta que pasó a la luz: quien ya cría alguna la conserva desbloqueada, y con el
     * mismo nivel de especie (de inicial, todas sus cartas contaban para él).
     */
    private fun keepWagtail(state: GameStateEntity): GameStateEntity {
        val wagtail = PetSpecies.wagtail
        if (wagtail in state.purchasedSpecies || state.pets.none { it.species == wagtail || it.destinedSpecies == wagtail }) return state
        return state.copy(
            speciesCards = state.speciesCards + (wagtail to cardsOf(state, wagtail) + needed(wagtail)),
            purchasedSpecies = state.purchasedSpecies + wagtail,
        )
    }
}
