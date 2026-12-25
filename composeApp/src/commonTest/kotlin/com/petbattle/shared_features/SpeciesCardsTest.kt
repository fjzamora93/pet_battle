package com.petbattle.shared_features

import com.petbattle.features.combat.domain.CampaignBoss
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.decoy.domain.DecoyRewards
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.DailyRules
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.SpeciesShopRules
import com.petbattle.shared_features.pet_status.domain.SpeciesShopStatus
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.species_cards.domain.SpeciesBonus
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.species_cards.domain.SpeciesLevels
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Las cartas de especies: paquetes, desbloquear especies, su nivel y lo que mejora en combate. */
class SpeciesCardsTest {
    private val now = 1_767_268_800_000L
    private val normal = GameStateEntity.newGame.copy(gameMode = GameMode.normal, gold = 1_000)

    /** Las cartas que hacen falta para que [species] llegue a su nivel máximo. */
    private fun maxCards(species: PetSpecies) = SpeciesCardRules.needed(species) + SpeciesCardRules.LEVEL_COSTS.sum()

    @Test fun theFourStartersCoverEveryBiomeAndTheCrowIsLocked() {
        val start = GameRules.unlockedSpecies(normal)
        assertEquals(setOf(PetSpecies.robin, PetSpecies.houseMartin, PetSpecies.blackHeadedGull, PetSpecies.sparrow), start)
        for (biome in Biome.entries) assertTrue(start.any { biome in it.biomes }, "$biome sin ninguna inicial")
        assertEquals(SpeciesShopStatus.hidden, SpeciesShopRules.statusOf(normal, PetSpecies.crow))
        assertFalse(GameRules.canBuyEgg(normal.copy(diamonds = 1_000), PetSpecies.crow))
    }

    @Test fun theWagtailStaysUnlockedForThoseWhoAlreadyHadIt() {
        val wagtail = PetEntity.newborn("Ala", PetSpecies.wagtail, now, id = "ala")
        val saved = normal.copy(speciesCardsReady = true, speciesCards = mapOf(PetSpecies.wagtail to 2))
        assertFalse(PetSpecies.wagtail in GameRules.unlockedSpecies(GameRules.migrate(saved)))
        val kept = GameRules.migrate(saved.copy(pets = listOf(wagtail)))
        assertTrue(PetSpecies.wagtail in GameRules.unlockedSpecies(kept))
        assertEquals(1, SpeciesCardRules.levelOf(kept, PetSpecies.wagtail), "las 2 cartas que tenía siguen contando para su nivel")
        assertEquals(kept, GameRules.migrate(kept), "solo se aplica una vez")
    }

    @Test fun cardsRevealThenCompleteThenLevelUpASpecies() {
        val kestrel = PetSpecies.kestrel
        val needed = SpeciesCardRules.needed(kestrel)
        assertFalse(SpeciesCardRules.isDiscovered(normal, kestrel))
        val one = SpeciesCardRules.addCards(normal, kestrel, 1)
        assertTrue(SpeciesCardRules.isDiscovered(one, kestrel))
        assertEquals(SpeciesShopStatus.collecting, SpeciesShopRules.statusOf(one, kestrel))
        assertNull(SpeciesShopRules.buy(one, kestrel), "sin todas las cartas no se vende")
        assertEquals(1, SpeciesCardRules.progressOf(one, kestrel)!!.have)
        val complete = SpeciesCardRules.addCards(normal, kestrel, needed)
        assertEquals(SpeciesShopStatus.forSale, SpeciesShopRules.statusOf(complete, kestrel))
        assertFalse(kestrel in GameRules.unlockedSpecies(complete))
        assertNull(SpeciesShopRules.buy(complete.copy(gold = 0), kestrel), "sin oro no")
        val bought = assertNotNull(SpeciesShopRules.buy(complete, kestrel))
        assertEquals(complete.gold - SpeciesShopRules.price(kestrel), bought.gold)
        assertTrue(kestrel in GameRules.unlockedSpecies(bought))
        // Las de más suben el nivel de la especie, cada vez más despacio.
        assertEquals(0, SpeciesCardRules.levelOf(bought, kestrel))
        assertEquals(1, SpeciesCardRules.levelFor(kestrel, needed + 2))
        assertEquals(1, SpeciesCardRules.levelFor(kestrel, needed + 5))
        assertEquals(2, SpeciesCardRules.levelFor(kestrel, needed + 6))
        assertEquals(SpeciesLevels.MAX_LEVEL, SpeciesCardRules.levelFor(kestrel, maxCards(kestrel)))
        assertNull(SpeciesCardRules.progressFor(kestrel, maxCards(kestrel)), "al máximo no hay barra que llenar")
        // Las iniciales no necesitan ninguna: todas cuentan para el nivel.
        assertEquals(1, SpeciesCardRules.levelFor(PetSpecies.robin, 2))
    }

    @Test fun rarerSpeciesNeedMoreCards() {
        val needs = (1..5).map { r -> PetSpecies.adults.first { it.rarity == r && !SpeciesCardRules.isStarter(it) } }.map(SpeciesCardRules::needed)
        assertEquals(needs.sorted().distinct(), needs)
    }

    @Test fun rarerPacksHaveMoreCardsAndBetterOnes() {
        assertEquals(listOf(3, 5, 7), CardPack.entries.map { it.cards })
        assertTrue(CardPack.entries.all { it.odds.sum() == 100 })
        val random = Random(1)
        val rare = CardPack.entries.map { pack ->
            val runs = 2_000
            var high = 0
            repeat(runs) {
                val (state, cards) = SpeciesCardRules.openPack(SpeciesCardRules.addPacks(normal, pack), pack, random)!!
                assertEquals(pack.cards, cards.size)
                assertEquals(pack.cards, state.speciesCards.values.sum())
                assertEquals(0, SpeciesCardRules.unopened(state))
                assertTrue(cards.any { it.species.rarity >= pack.guaranteed }, "falta la garantizada")
                high += cards.count { it.species.rarity >= 4 }
            }
            high.toDouble() / (runs * pack.cards)
        }
        assertEquals(rare.sorted(), rare, "cuanto mejor el paquete, más raras")
        assertTrue(rare[2] > 3 * rare[0])
    }

    @Test fun packsAreBoughtWithDiamondsAndKeptUntilOpened() {
        assertNull(SpeciesCardRules.buyPack(normal, CardPack.normal), "sin diamantes no")
        assertNull(SpeciesCardRules.openPack(normal, CardPack.normal, Random(1)), "sin paquetes no")
        val bought = SpeciesCardRules.buyPack(normal.copy(diamonds = 25), CardPack.normal)!!
        assertEquals(5, bought.diamonds)
        assertEquals(1, SpeciesCardRules.packsOf(bought, CardPack.normal))
    }

    @Test fun theFirstWinOverABossGivesHalfOfItsCards() {
        val node = CampaignCatalog.nodes.first { it.isBoss && CampaignCatalog.bossSpecies(it.level) == PetSpecies.blueTit }
        val before = normal.copy(campaignProgress = node.index)
        assertNull(SpeciesCardRules.bossReward(before, node.index - 1), "los intermedios no dan")
        val (won, _) = GameRules.campaignOutcome(before, node.index, won = true, fought = emptyList(), winnerId = null)
        assertEquals(1, SpeciesCardRules.cardsOf(won, PetSpecies.blueTit))
        assertEquals(SpeciesShopStatus.collecting, SpeciesShopRules.statusOf(won, PetSpecies.blueTit))
        val (again, _) = GameRules.campaignOutcome(won, node.index, won = true, fought = emptyList(), winnerId = null)
        assertEquals(1, SpeciesCardRules.cardsOf(again, PetSpecies.blueTit), "repetirlo no da más")
        val (lost, _) = GameRules.campaignOutcome(before, node.index, won = false, fought = emptyList(), winnerId = null)
        assertTrue(lost.speciesCards.isEmpty())
    }

    @Test fun packsAreAlsoWonForFree() {
        // El cofre de la rutina, siempre uno normal; los premios de racha, mejores.
        val (opened, reward) = DailyRules.openChest(normal.copy(chests = listOf(1)), Random(1))!!
        assertEquals(listOf(CardPack.normal), reward.packs)
        assertEquals(1, SpeciesCardRules.packsOf(opened, CardPack.normal))
        assertEquals(listOf(CardPack.special), DailyRules.streakPrize(7).packs)
        assertEquals(listOf(CardPack.legendary), DailyRules.streakPrize(14).packs)
        // El reto diario del señuelo, solo el gratis.
        assertEquals(CardPack.normal, DecoyRewards.chestFor(true, 5, Random(1), free = true)!!.pack)
        assertEquals(CardPack.special, DecoyRewards.chestFor(true, DecoyRewards.SPECIAL_PACK_WAVES, Random(1), free = true)!!.pack)
        assertNull(DecoyRewards.chestFor(true, 20, Random(1), free = false)!!.pack)
        val free = GameRules.startDecoyDaily(normal, now)!!
        assertTrue(free.decoySettings.packPending)
        assertFalse(GameRules.startDecoyDaily(free.copy(diamonds = 10), now + 1_000)!!.decoySettings.packPending)
        // El modo normal, a veces.
        val random = Random(2)
        val packs = (1..2_000).count { DecoyRewards.chestFor(false, DecoyRules.NORMAL_GOAL, random)!!.pack != null }
        assertTrue(packs in 140..260, "$packs de 2000")
    }

    @Test fun speciesImproveDifferentlyAndGently() {
        // Fuego y tierra: daño y resistencia; aire y agua: proyectiles y resistencia.
        val robin = SpeciesLevels.bonusOf(PetSpecies.robin, 5)
        val martin = SpeciesLevels.bonusOf(PetSpecies.houseMartin, 5)
        assertEquals(SpeciesBonus(healthPerLevel = 2.0, damage = 0.02 + 0.03, resistance = 0.03), robin)
        assertEquals(SpeciesBonus(healthPerLevel = 2.0, damage = 0.02, resistance = 0.03, projectileSpeed = 0.05), martin)
        assertEquals(SpeciesBonus.none, SpeciesLevels.bonusOf(PetSpecies.robin, 0))
        for (species in PetSpecies.adults) {
            val max = SpeciesLevels.bonusOf(species, SpeciesLevels.MAX_LEVEL)
            assertTrue(max.damage <= 0.081 && max.resistance <= 0.061 && max.attackSpeed <= 0.061 && max.projectileSpeed <= 0.101, "$species: $max")
        }
    }

    @Test fun theBonusOnlyHelpsThePlayer() {
        val species = PetSpecies.robin
        val pet = PetEntity.newborn("Rojo", species, now, id = "rojo").let { DuelSetup.withMaxNeeds(it.copy(progression = it.progression.copy(level = 10))) }
        val plain = normal.copy(pets = listOf(pet), activeId = pet.id)
        val leveled = SpeciesCardRules.addCards(plain, species, maxCards(species))
        val base = DuelSetup.player(pet, plain)
        val better = DuelSetup.player(pet, leveled)
        assertTrue(better.health > base.health)
        assertEquals(base.health, better.baseHealth, 1e-6)
        assertEquals(DuelBalance.maxHealth(10) + 20.0, DuelSetup.player(pet, leveled, testMode = true).health, 1e-6)
        // Los rivales salen igual con cartas que sin ellas.
        for (seed in 1..20) {
            val without = DuelSetup.normalOpponent(listOf(pet to base), { it.name }, Random(seed))
            val with = DuelSetup.normalOpponent(listOf(pet to better), { it.name }, Random(seed))
            assertEquals(without.health, with.health, 1e-6)
            assertEquals(SpeciesBonus.none, with.bonus)
            assertEquals(SpeciesBonus.none, CampaignBoss.boss(seed, listOf(pet), { it.name }, Random(seed)).bonus)
        }
        val rival = CampaignBoss.boss(0, listOf(pet), { it.name }, Random(1))
        val game = DuelGame(better, rival, Random(1))
        assertEquals(1.05, game.hitDamage(better) / game.hitDamage(base), 1e-6)
        assertEquals(0.03, game.player.resistance, 1e-6)
        assertEquals(0.0, game.opponent.resistance)
    }

    @Test fun oldGamesKeepWhatTheyHad() {
        val crow = PetEntity.newborn("Negro", PetSpecies.crow, now, id = "negro")
        val swift = CampaignCatalog.nodes.first { it.isBoss && CampaignCatalog.bossSpecies(it.level) == PetSpecies.swift }
        val old = normal.copy(pets = listOf(crow), purchasedSpecies = listOf(PetSpecies.kestrel), campaignProgress = swift.index + 1, speciesCardsReady = false)
        val migrated = GameRules.migrate(old)
        assertTrue(GameRules.unlockedSpecies(migrated).containsAll(listOf(PetSpecies.crow, PetSpecies.kestrel)))
        // La de un jefe vencido sigue a la venta; las demás, por descubrir.
        assertEquals(SpeciesShopStatus.forSale, SpeciesShopRules.statusOf(migrated, PetSpecies.swift))
        assertEquals(SpeciesShopStatus.hidden, SpeciesShopRules.statusOf(migrated, PetSpecies.hoopoe))
        // Solo se hace una vez.
        assertEquals(migrated, GameRules.migrate(migrated))
    }
}
