package com.petbattle.shared_features

import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.diamonds.domain.DiamondOffer
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.BreedingRules
import com.petbattle.shared_features.pet_status.domain.CareRequests
import com.petbattle.shared_features.pet_status.domain.NeedRequest
import com.petbattle.shared_features.pet_status.domain.WishRules
import com.petbattle.shared_features.pet_status.domain.entities.WishKind
import com.petbattle.shared_features.pet_status.domain.DailyRules
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.TrainingRules
import com.petbattle.shared_features.pet_skills.domain.learnedOf
import com.petbattle.shared_features.pet_skills.domain.FeatherRefusal
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_skills.domain.PetElement
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Los diamantes (la moneda premium) y las esperas: huevos que se incuban, polluelos que crecen y mejoras que se entrenan. */
class DiamondsAndTimersTest {
    private val now = 1_767_268_800_000L
    private val normal = GameStateEntity.newGame.copy(gameMode = GameMode.normal, gold = 100)

    private fun withAdult(state: GameStateEntity, species: PetSpecies = PetSpecies.kestrel, skillPoints: Int = 5): GameStateEntity {
        val pet = PetEntity.newborn("Fuego", species, now, id = "fuego", biome = Biome.grassland)
        return state.copy(
            pets = state.pets + pet.copy(progression = pet.progression.copy(skillPoints = skillPoints)),
            activeId = pet.id,
        )
    }

    @Test fun speedingUpCostsOneDiamondPerMinuteRoundedUp() {
        assertEquals(0, DiamondRules.speedUpCost(0))
        assertEquals(1, DiamondRules.speedUpCost(1))
        assertEquals(1, DiamondRules.speedUpCost(1_000))
        assertEquals(1, DiamondRules.speedUpCost(60_000))
        assertEquals(2, DiamondRules.speedUpCost(60_001))
        assertEquals(60, DiamondRules.speedUpCost(3_600_000))
        assertEquals(5, DiamondRules.speedUpCost(GameRules.EGG_INCUBATION_MS))
        assertEquals(15, DiamondRules.speedUpCost(GrowthRules.GROWTH_MS))
        assertEquals(720, DiamondRules.speedUpCost(TrainingRules.durationOf(4)))
    }

    @Test fun theStartingDiamondsPayFourEggsAndFourChicks() {
        assertEquals(4 * (5 + 15) + 5, com.petbattle.shared_features.tutorial.domain.TutorialRules.STARTING_DIAMONDS)
    }

    @Test fun longerWaitsOfOldGamesAreShortened() {
        val egg = PetEntity.egg("Kai", null, Biome.grassland, now, now + 8 * 3_600_000L, id = "e")
        val chick = PetEntity.hatch("Luz", Biome.grassland, now, id = "c").copy(growsAt = now + 3_600_000L)
        val state = normal.copy(pets = listOf(egg, chick))
        assertEquals(now + GameRules.EGG_INCUBATION_MS, BreedingRules.step(state, now, 1, Random(1)).first.byId("e")!!.hatchesAt)
        assertEquals(now + GrowthRules.GROWTH_MS, GrowthRules.step(state, now, Random(1)).first.byId("c")!!.growsAt)
    }

    @Test fun diamondsAreBoughtSpentAndExchangedForResources() {
        val bought = DiamondRules.purchase(normal, 500)
        assertEquals(500, bought.diamonds)
        assertEquals(normal, DiamondRules.purchase(normal, 0))
        assertEquals(normal, DiamondRules.purchase(normal, DiamondRules.MAX_PURCHASE + 1))
        assertNull(DiamondRules.spend(normal, 1))
        val gold = DiamondRules.buyOffer(bought, DiamondOffer.goldMedium)!!
        assertEquals(500 - DiamondOffer.goldMedium.cost, gold.diamonds)
        assertEquals(normal.gold + DiamondOffer.goldMedium.gold, gold.gold)
        val bars = DiamondRules.buyOffer(bought, DiamondOffer.energyBarPack)!!
        assertEquals(DiamondOffer.energyBarPack.energyBars, bars.energyBars)
        assertNull(DiamondRules.buyOffer(normal, DiamondOffer.energyBar), "sin diamantes no se compra")
    }

    @Test fun testModeStartsEverySessionWithItsDiamonds() {
        val test = GameRules.setGameMode(normal.copy(diamonds = 3), GameMode.test)
        assertEquals(DiamondRules.TEST_MODE_DIAMONDS, test.diamonds)
        assertEquals(3, GameRules.setGameMode(normal.copy(diamonds = 3), GameMode.normal).diamonds)
    }

    @Test fun everyBoughtEggIncubatesTheSameTime() {
        val first = GameRules.buyEgg(normal, "Kai", now)
        val egg = first.pets.single()
        assertTrue(egg.isEgg)
        assertNull(first.activeId, "un huevo no se selecciona")
        assertEquals(now + GameRules.EGG_INCUBATION_MS, egg.hatchesAt)
        assertEquals(normal.gold, first.gold, "el primero es gratis")
        // El siguiente cuesta oro y tarda lo mismo.
        val second = GameRules.buyEgg(first, "Luz", now)
        assertEquals(normal.gold - GameRules.EGG_PRICE, second.gold)
        assertEquals(now + GameRules.EGG_INCUBATION_MS, second.byId(second.pets.last().id)!!.hatchesAt)
        // Eclosiona en un polluelo, que se selecciona (no había ninguna) y empieza a crecer.
        val (hatched, events) = BreedingRules.step(first, now + GameRules.EGG_INCUBATION_MS, 1, Random(1))
        val chick = hatched.byId(egg.id)!!
        assertTrue(!chick.isEgg && chick.species.isChick)
        assertEquals(chick.id, hatched.activeId)
        assertEquals(now + GameRules.EGG_INCUBATION_MS + GrowthRules.GROWTH_MS, chick.growsAt)
        assertEquals(listOf<LifeEvent>(LifeEvent.Hatched("Kai")), events)
    }

    @Test fun anEggYouAlreadyHaveCanBeMadeOfAnUnlockedSpeciesWithDiamonds() {
        val surprise = GameRules.buyEgg(normal.copy(currentBiome = Biome.grassland, freeEggUsed = false), "Kai", now)
        val egg = surprise.pets.single()
        assertNull(egg.destinedSpecies)
        assertNull(GameRules.chooseEggSpecies(surprise, egg.id, PetSpecies.sparrow), "sin diamantes no")
        val rich = surprise.copy(diamonds = 100)
        assertNull(GameRules.chooseEggSpecies(rich, egg.id, PetSpecies.hoopoe), "bloqueada no")
        assertNull(GameRules.chooseEggSpecies(rich, egg.id, PetSpecies.coot), "de otro bioma no")
        val chosen = GameRules.chooseEggSpecies(rich, egg.id, PetSpecies.sparrow)!!
        assertEquals(PetSpecies.sparrow, chosen.byId(egg.id)!!.destinedSpecies)
        assertEquals(100 - DiamondRules.chosenEggPrice(PetSpecies.sparrow), chosen.diamonds)
        assertEquals(egg.hatchesAt, chosen.byId(egg.id)!!.hatchesAt, "se sigue incubando igual")
        assertNull(GameRules.chooseEggSpecies(chosen, egg.id, PetSpecies.sparrow), "ya es de esa")
    }

    @Test fun trainingRaisesTheMood() {
        val burn = PetSkillsCatalog.fireBurn.id
        val start = withAdult(normal).let { s -> s.replace(s.byId("fuego")!!.let { it.copy(needs = it.needs.copy(happiness = 50.0, lastUpdatedAt = now)) }) }
        val training = learnWithFeather(start)
        val endsAt = training.byId("fuego")!!.training!!.endsAt
        assertEquals(now + 5 * 60_000L, endsAt)
        // El centro: 5 min entrenando, +10/h de ánimo en vez de bajar.
        val during = GameRules.advanceAll(training, endsAt).byId("fuego")!!
        assertEquals(50.0 + 10.0 * 5 / 60, during.needs.happiness, 1e-6)
        // Sin entrenar, en ese rato baja.
        assertTrue(GameRules.advanceAll(start, endsAt).byId("fuego")!!.needs.happiness < 50.0)
        // Lo que pase de su final baja como siempre (6/h): 1 h después, 1 h de bajada.
        val later = GameRules.advanceAll(training, endsAt + 3_600_000L).byId("fuego")!!
        assertEquals(50.0 + 10.0 * 5 / 60 - 6.0, later.needs.happiness, 1e-6)
    }

    @Test fun anEggOfAChosenSpeciesCostsDiamondsAndGrowsIntoIt() {
        val sparrow = PetSpecies.sparrow
        assertFalse(GameRules.canBuyEgg(normal, sparrow), "sin diamantes no")
        val rich = normal.copy(diamonds = 100)
        assertTrue(GameRules.canBuyEgg(rich, sparrow))
        // Bloqueada (ni inicial ni comprada) o de otro bioma, no.
        assertFalse(GameRules.canBuyEgg(rich, PetSpecies.hoopoe))
        assertFalse(GameRules.canBuyEgg(rich, PetSpecies.coot))
        val bought = GameRules.buyEgg(rich, "Kai", now, sparrow)
        assertEquals(100 - DiamondRules.chosenEggPrice(sparrow), bought.diamonds)
        assertEquals(rich.gold, bought.gold)
        assertFalse(bought.freeEggUsed, "el gratis sigue sin usar")
        val egg = bought.pets.single()
        assertEquals(sparrow, egg.destinedSpecies)
        // Coma lo que coma, crece a esa (pero algo tiene que comer).
        val newborn = BreedingRules.step(bought, egg.hatchesAt!!, 1, Random(1)).first
        assertTrue(GrowthRules.step(newborn, egg.hatchesAt!! + GrowthRules.GROWTH_MS, Random(1)).first.byId(egg.id)!!.species.isChick)
        val hatched = fed(newborn, egg.id)
        val grown = GrowthRules.step(hatched, egg.hatchesAt!! + GrowthRules.GROWTH_MS, Random(1)).first
        assertEquals(sparrow, grown.byId(egg.id)!!.species)
    }

    /** Con la mascota [id] ya comida una vez. */
    private fun fed(state: GameStateEntity, id: String) =
        state.copy(pets = state.pets.map { if (it.id == id) GrowthRules.recordMeal(it, Food.seeds) else it })

    @Test fun eggsAndChicksCanBeFinishedWithDiamonds() {
        val laid = GameRules.buyEgg(GameRules.buyEgg(normal, "Kai", now), "Luz", now)
        val egg = laid.pets.last()
        val cost = GameRules.hatchNowCost(egg, now)
        assertTrue(cost > 0)
        assertNull(GameRules.hatchNow(laid, egg.id, now), "sin diamantes no")
        val paid = GameRules.hatchNow(laid.copy(diamonds = cost), egg.id, now)!!
        assertEquals(0, paid.diamonds)
        val hatched = BreedingRules.step(paid, now, 1, Random(1)).first.byId(egg.id)!!
        assertFalse(hatched.isEgg)
        // El polluelo, igual: si ha comido, crece en el siguiente paso.
        val state = fed(BreedingRules.step(paid, now, 1, Random(1)).first, egg.id)
        val growCost = GrowthRules.speedUpCost(hatched, now)
        val grownNow = GrowthRules.finishNow(state.copy(diamonds = growCost), hatched.id, now)!!
        val (grown, events) = GrowthRules.step(grownNow, now, Random(1))
        assertFalse(grown.byId(hatched.id)!!.species.isChick)
        assertTrue(events.single() is LifeEvent.Grew)
        // Pasado su tiempo sin haber comido, no hay nada que acelerar: solo le falta comer.
        val hungry = BreedingRules.step(paid, now, 1, Random(1)).first.copy(diamonds = 1_000)
        assertNull(GrowthRules.finishNow(hungry, hatched.id, now + GrowthRules.GROWTH_MS))
    }

    /** Da a "fuego" una pluma de fuego de 1 estrella para que aprenda [upgrade] de su básica. */
    private fun learnWithFeather(state: GameStateEntity, upgrade: SkillUpgrade = SkillUpgrade.areaOfEffect): GameStateEntity {
        val feather = FeatherEntity(PetElement.fire, 1)
        return FeatherRules.give(FeatherRules.add(state, feather), feather, "fuego", PetSkillsCatalog.fireBurn.id, upgrade, now).first
    }

    @Test fun learningAnUpgradeWithAFeatherTakesAWhileAndTheTrainerCannotFight() {
        val state = withAdult(normal)
        val burn = PetSkillsCatalog.fireBurn.id
        val training = learnWithFeather(state)
        val pet = training.byId("fuego")!!
        assertTrue(pet.isTraining)
        assertEquals(5, pet.progression.skillPoints, "aprender no gasta puntos")
        assertTrue(pet.progression.learnedOf(GameMode.normal, burn).isEmpty(), "aún no la sabe")
        assertEquals(now + TrainingRules.durationOf(0), pet.training!!.endsAt)
        assertFalse(GameRules.canFight(pet))
        assertEquals("Está entrenando una mejora", GameRules.whyCantFight(pet))
        // Una a la vez.
        assertEquals(FeatherRefusal.training, FeatherRules.refusal(training, pet, FeatherEntity(PetElement.fire, 1)))
        // Al terminar, la sabe (sin punto asignado) y vuelve a poder combatir.
        val (done, events) = TrainingRules.step(training, now + TrainingRules.durationOf(0))
        val trained = done.byId("fuego")!!
        assertEquals(listOf(SkillUpgrade.areaOfEffect), trained.progression.learnedOf(GameMode.normal, burn))
        assertTrue(trained.progression.upgrades[burn].isNullOrEmpty())
        assertTrue(GameRules.canFight(trained))
        assertEquals(listOf<LifeEvent>(LifeEvent.TrainingDone("fuego", "Fuego", burn, SkillUpgrade.areaOfEffect)), events)
        // Más profundas, más largas.
        val durations = (0..4).map(TrainingRules::durationOf)
        assertEquals(durations.sorted(), durations)
        assertEquals(5 * 60_000L, durations[0])
        assertEquals(30 * 60_000L, durations[1])
    }

    @Test fun learningCanBeFinishedWithDiamondsAndResettingPointsDoesNotTouchIt() {
        val burn = PetSkillsCatalog.fireBurn.id
        val training = learnWithFeather(withAdult(normal))
        val cost = TrainingRules.speedUpCost(training.byId("fuego")!!, now)
        assertNull(TrainingRules.finishNow(training, "fuego", now))
        val paid = TrainingRules.finishNow(training.copy(diamonds = cost + 2), "fuego", now)!!
        assertEquals(2, paid.diamonds)
        val learned = TrainingRules.step(paid, now).first
        assertEquals(listOf(SkillUpgrade.areaOfEffect), learned.byId("fuego")!!.progression.learnedOf(GameMode.normal, burn))
        // Asignar el punto es al momento, aunque esté aprendiendo otra.
        val assigned = GameRules.upgradeSkill(learnWithFeather(learned, SkillUpgrade.cooldown), "fuego", burn, SkillUpgrade.areaOfEffect)
        val pet = assigned.byId("fuego")!!
        assertTrue(pet.isTraining)
        assertEquals(listOf(SkillUpgrade.areaOfEffect), pet.progression.upgrades[burn])
        assertEquals(4, pet.progression.skillPoints)
        // Resetear (con oro) devuelve el punto al momento, sin cancelar lo que aprende ni olvidar lo aprendido.
        val reset = GameRules.resetSkillPoints(assigned.copy(gold = GameRules.SKILL_REFUND_GOLD), "fuego").byId("fuego")!!
        assertTrue(reset.isTraining)
        assertEquals(5, reset.progression.skillPoints)
        assertEquals(listOf(SkillUpgrade.areaOfEffect), reset.progression.learnedOf(GameMode.normal, burn))
    }

    @Test fun aTrainingPetDoesNotAskToPracticeNorWishToFight() {
        val burn = PetSkillsCatalog.fireBurn.id
        val bored = withAdult(normal).let { s -> s.replace(s.byId("fuego")!!.let { it.copy(needs = it.needs.copy(happiness = 10.0)) }) }
        assertTrue(CareRequests.isAsking(bored.byId("fuego")!!, NeedRequest.practice))
        val training = learnWithFeather(bored).byId("fuego")!!
        assertFalse(CareRequests.isAsking(training, NeedRequest.practice))
        assertTrue(WishKind.fight !in WishRules.available(training, bored))
    }

    @Test fun chestsBringSomeDiamonds() {
        val state = normal.copy(chests = listOf(1))
        val (opened, reward) = DailyRules.openChest(state, Random(3))!!
        assertEquals(DailyRules.CHEST_DIAMONDS, reward.diamonds)
        assertEquals(DailyRules.CHEST_DIAMONDS, opened.diamonds)
        assertTrue(DailyRules.streakPrize(7).diamonds > 0)
    }
}
