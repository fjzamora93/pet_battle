package com.petbattle.shared_features

import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.domain.FoodBalance
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_status.domain.BondRules
import com.petbattle.shared_features.pet_status.domain.CareRequest
import com.petbattle.shared_features.pet_status.domain.CareRequests
import com.petbattle.shared_features.pet_status.domain.CareRules
import com.petbattle.shared_features.pet_status.domain.CravingRules
import com.petbattle.shared_features.pet_status.domain.FeedResult
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.NeedRequest
import com.petbattle.shared_features.pet_status.domain.PetCare
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.RequestUrgency
import com.petbattle.shared_features.pet_status.domain.SleepRules
import com.petbattle.shared_features.pet_species.domain.SleepRhythm
import com.petbattle.shared_features.pet_status.domain.WishRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetWish
import com.petbattle.shared_features.pet_status.domain.entities.WishKind
import com.petbattle.shared_features.pet_skills.domain.PetElement
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Peticiones, antojos, deseos, vínculo, comida con precio y premios de los cuidados (docs/reglas-de-cuidado.md). */
class CareRulesTest {
    private val now = 1_767_268_800_000L
    private val hour = 3_600_000L

    private fun needs(value: Double = 80.0) = PetNeedsEntity(value, value, value, value, lastUpdatedAt = now)

    /** Una partida normal con una adulta de [species] llamada "Kai" en la pradera. */
    private fun game(species: PetSpecies = PetSpecies.whiteDove, needs: PetNeedsEntity = needs()): GameStateEntity {
        val pet = PetEntity.newborn("Kai", species, now, id = "Kai", biome = Biome.grassland).copy(needs = needs)
        return GameStateEntity.newGame.copy(pets = listOf(pet), activeId = pet.id, gameMode = GameMode.normal)
    }

    private val GameStateEntity.kai get() = byId("Kai")!!

    @Test fun petsAskForTheirLowestNeedBelowFiftyOneBubbleAtATime() {
        val ok = game().kai
        assertNull(CareRequests.current(ok))
        val pet = ok.copy(needs = ok.needs.copy(satiety = 40.0, hygiene = 10.0, energy = 60.0))
        val request = CareRequests.current(pet)
        assertIs<CareRequest.Need>(request)
        assertEquals(NeedRequest.bath, request.need)
        assertEquals(RequestUrgency.critical, request.urgency)
        assertEquals(RequestUrgency.high, CareRequests.urgency(20.0))
        assertEquals(RequestUrgency.mild, CareRequests.urgency(45.0))
        // Dormida no pide.
        assertNull(CareRequests.current(pet.copy(needs = pet.needs.copy(isSleeping = true))))
        // Sin necesidades bajas, enseña su deseo.
        val wish = PetWish(WishKind.fight, now + hour)
        assertEquals(CareRequest.Wish(wish), CareRequests.current(ok.copy(wish = wish)))
    }

    @Test fun hungryPetsGetACravingFromTheirDietThatFillsMore() {
        val state = CravingRules.step(game(PetSpecies.crow, needs().copy(satiety = 30.0)), Random(3))
        val craving = assertNotNull(state.kai.craving)
        assertTrue(craving in PetSpecies.crow.diet)
        // Darle su antojo: sacia la comida × 1,6, y cumple la petición con más vínculo.
        val outcome = CareRules.feed(state, "Kai", craving, Random(0))
        assertEquals(FeedResult.craved, outcome.value)
        assertEquals(minOf(100.0, 30.0 + FoodBalance.satiety(craving) * FoodBalance.CRAVING_MULTIPLIER), outcome.state.kai.needs.satiety, 1e-9)
        assertEquals(BondRules.CRAVING_FED, outcome.state.kai.bond, 1e-9)
        assertEquals(80.0 + CareRules.MOOD_PER_REQUEST, outcome.state.kai.needs.happiness, 1e-9)
        assertEquals(LifeEvent.NeedFulfilled("Kai", "Kai", NeedRequest.hunger, craved = true), outcome.events.single())
        // Otra comida de su dieta: sacia lo suyo y cumple la petición con el vínculo normal.
        val other = PetSpecies.crow.diet.first { it != craving }
        val plain = CareRules.feed(state, "Kai", other, Random(0))
        assertEquals(FeedResult.eaten, plain.value)
        assertEquals(30.0 + FoodBalance.satiety(other), plain.state.kai.needs.satiety, 1e-9)
        assertEquals(BondRules.REQUEST_FULFILLED, plain.state.kai.bond, 1e-9)
        // Ya sin hambre, pierde el antojo.
        assertNull(CravingRules.step(outcome.state, Random(0)).kai.craving)
    }

    @Test fun theRareTreatIsEatenByAnySpeciesAndCountsAsTheCraving() {
        val state = game(PetSpecies.flamingo, needs().copy(satiety = 30.0)).let { s -> s.replace(s.kai.copy(craving = Food.fish)) }
        assertTrue(GameRules.wantsGroundFood(state.kai, Food.rareTreat))
        val outcome = CareRules.feed(state, "Kai", Food.rareTreat, Random(0))
        assertEquals(FeedResult.craved, outcome.value)
        assertEquals(30.0 + FoodBalance.RARE_TREAT_SATIETY, outcome.state.kai.needs.satiety, 1e-9)
    }

    @Test fun theOneWhoCravedTheFoodGoesFirst() {
        val a = PetEntity.newborn("A", PetSpecies.crow, now, id = "A").copy(needs = needs(), craving = Food.seeds)
        val b = PetEntity.newborn("B", PetSpecies.whiteDove, now, id = "B").copy(needs = needs())
        assertTrue(GameRules.wantsGroundFood(a, Food.seeds, listOf(a, b)))
        assertFalse(GameRules.wantsGroundFood(b, Food.seeds, listOf(a, b)))
        // Sin nadie con ese antojo, van todas las que lo comen.
        assertTrue(GameRules.wantsGroundFood(b, Food.seeds, listOf(a.copy(craving = null), b)))
    }

    @Test fun foodCostsGoldTheBestFoodsMoreExceptInTheTestMode() {
        val state = game().copy(gold = 3)
        assertTrue(FoodBalance.price(Food.fish) > FoodBalance.price(Food.seeds))
        assertTrue(FoodBalance.satiety(Food.fish) > FoodBalance.satiety(Food.seeds))
        assertEquals(3 - FoodBalance.price(Food.seeds), GameRules.payForFood(state, Food.seeds)!!.gold)
        assertNull(GameRules.payForFood(state, Food.fish), "no alcanza")
        // El manjar gasta uno de los guardados.
        assertNull(GameRules.payForFood(state, Food.rareTreat))
        assertEquals(0, GameRules.payForFood(state.copy(rareTreats = 1), Food.rareTreat)!!.rareTreats)
        // Modo de pruebas: gratis.
        val test = state.copy(gameMode = GameMode.test, gold = 0)
        assertEquals(test, GameRules.payForFood(test, Food.fish))
        // Una partida nueva empieza con oro para las primeras comidas.
        assertEquals(FoodBalance.STARTING_GOLD, GameStateEntity.newGame.gold)
    }

    @Test fun sleepingBathingAndPracticingFulfilTheirRequests() {
        val tired = game(needs = needs().copy(energy = 40.0, hygiene = 40.0, happiness = 40.0))
        val slept = CareRules.toggleSleep(tired, "Kai")
        assertTrue(slept.state.kai.needs.isSleeping)
        assertEquals(NeedRequest.sleep, (slept.events.single() as LifeEvent.NeedFulfilled).need)
        val bathed = CareRules.bathe(tired, "Kai")
        assertTrue(bathed.value)
        assertEquals(100.0, bathed.state.kai.needs.hygiene)
        assertEquals(NeedRequest.bath, (bathed.events.single() as LifeEvent.NeedFulfilled).need)
        val practiced = CareRules.finishDecoy(tired, mapOf("Kai" to 3), now = now)
        assertEquals(NeedRequest.practice, (practiced.events.single() as LifeEvent.NeedFulfilled).need)
        // Sin petición, no hay premio.
        assertTrue(CareRules.toggleSleep(game(), "Kai").events.isEmpty())
    }

    @Test fun theSelectedPetGoesToThePuddleWithAnyDirtAndTheOthersOnlyIfTheyAskForABath() {
        val slightlyDirty = game(needs = needs().copy(hygiene = 90.0)).kai
        assertTrue(GameRules.wantsBath(slightlyDirty, isActive = true))
        assertFalse(GameRules.wantsBath(slightlyDirty, isActive = false))
        val asking = game(needs = needs().copy(hygiene = 30.0)).kai
        assertTrue(GameRules.wantsBath(asking, isActive = false))
        // Limpia del todo o dormida, no va.
        assertFalse(GameRules.wantsBath(game(needs = needs(100.0)).kai, isActive = true))
        assertFalse(GameRules.wantsBath(asking.copy(needs = asking.needs.copy(isSleeping = true)), isActive = true))
    }

    @Test fun theDecoyGivesBondAtMostOnceEveryFourHours() {
        val state = game()
        val first = CareRules.finishDecoy(state, mapOf("Kai" to 12), now = now).state
        assertEquals(BondRules.DECOY_GOOD, first.kai.bond, 1e-9)
        val soon = CareRules.finishDecoy(first, mapOf("Kai" to 30), now = now + hour).state
        assertEquals(BondRules.DECOY_GOOD, soon.kai.bond, 1e-9)
        val later = CareRules.finishDecoy(first, mapOf("Kai" to 30), now = now + 4 * hour).state
        assertEquals(BondRules.DECOY_GOOD + BondRules.DECOY_GREAT, later.kai.bond, 1e-9)
    }

    @Test fun theDecoyBondIsOnlyForTheOnesThatPlayed() {
        val base = game()
        val state = base.copy(pets = base.pets + base.kai.copy(id = "Otra", name = "Otra") + base.kai.copy(id = "Banco", name = "Banco"))
        // Cuenta lo derribado entre todas; la que se queda en el banco, nada.
        val after = CareRules.finishDecoy(state, mapOf("Kai" to 12, "Otra" to 0), now).state
        assertEquals(BondRules.DECOY_GOOD, after.kai.bond - base.kai.bond, 1e-9)
        assertEquals(BondRules.DECOY_GOOD, after.byId("Otra")!!.bond - base.kai.bond, 1e-9)
        assertEquals(base.kai.bond, after.byId("Banco")!!.bond, 1e-9)
    }

    @Test fun bondGrowsWithCareAndDropsWhenNeglected() {
        assertEquals(0, BondRules.hearts(9.9))
        assertEquals(2, BondRules.hearts(20.0))
        assertEquals(5, BondRules.hearts(1_000.0))
        assertEquals(BondRules.MAX_BOND, BondRules.gain(game().kai, 1_000.0).bond)
        // Con el hambre vacía, pierde 1 punto por hora (también con la app cerrada).
        val state = game(needs = needs().copy(satiety = 0.0)).let { s -> s.replace(s.kai.copy(bond = 30.0)) }
        val later = GameRules.advanceAll(state, now + 3 * hour)
        assertEquals(27.0, later.kai.bond, 1e-6)
        // Bien atendida, no baja.
        val fine = game().let { s -> s.replace(s.kai.copy(bond = 30.0)) }
        assertEquals(30.0, GameRules.advanceAll(fine, now + 3 * hour).kai.bond, 1e-9)
    }

    @Test fun wishesAreFulfilledWithMoodBondAndGold() {
        val state = game().let { s -> s.replace(s.kai.copy(wish = PetWish(WishKind.treat, now + hour, Food.seeds))) }
        val outcome = CareRules.feed(state, "Kai", Food.seeds, Random(0))
        assertEquals(state.gold + CareRules.WISH_GOLD, outcome.state.gold)
        assertNull(outcome.state.kai.wish)
        assertEquals(BondRules.WISH_FULFILLED, outcome.state.kai.bond, 1e-9)
        assertIs<LifeEvent.WishFulfilled>(outcome.events.single())
        // Luchar cumple el deseo de pelear, se gane o se pierda, y gasta energía y aseo.
        val fighter = game().let { s -> s.replace(s.kai.copy(wish = PetWish(WishKind.fight, now + hour))) }
        val lost = CareRules.afterDuel(fighter, listOf("Kai"), winnerId = null, won = false)
        assertNull(lost.state.kai.wish)
        assertEquals(80.0 - PetNeedsBalance.DUEL_ENERGY_COST, lost.state.kai.needs.energy, 1e-9)
        assertEquals(80.0 - PetNeedsBalance.DUEL_HYGIENE_COST, lost.state.kai.needs.hygiene, 1e-9)
        // Ganar da vínculo a la ganadora.
        val won = CareRules.afterDuel(game(), listOf("Kai"), winnerId = "Kai", won = true)
        assertEquals(BondRules.DUEL_WON, won.state.kai.bond, 1e-9)
    }

    @Test fun wishesAppearOnlyInTheNormalGameAndExpire() {
        var state = game()
        var t = now
        // La primera vez solo pone el reloj en marcha; luego, con muchas tiradas, alguna vez desea algo.
        var appeared = false
        repeat(48) {
            state = WishRules.step(state, t, today = t / (24 * hour), random = Random(it)).first
            if (state.kai.wish != null) appeared = true
            t += WishRules.ROLL_INTERVAL_MS
        }
        assertTrue(appeared)
        // Caduca.
        val wished = state.replace(state.kai.copy(wish = PetWish(WishKind.fight, now)))
        assertNull(WishRules.step(wished, now + 1, today = 0, random = Random(0)).first.kai.wish)
        // En el modo de pruebas no hay deseos.
        val test = game().copy(gameMode = GameMode.test)
        assertEquals(test, WishRules.step(test, now, 0, Random(0)).first)
        // Sola en su bioma puede desear compañía; con compañía se cumple sola.
        assertTrue(WishKind.companion in WishRules.available(state.kai, state))
        val lonely = state.replace(state.kai.copy(wish = PetWish(WishKind.companion, now + 10 * hour)))
        val mate = PetEntity.newborn("Luz", PetSpecies.crow, now, id = "Luz", biome = Biome.grassland)
        val (together, events) = WishRules.step(lonely.copy(pets = lonely.pets + mate), now + 1, 0, Random(0))
        assertNull(together.kai.wish)
        assertIs<LifeEvent.WishFulfilled>(events.single())
    }

    @Test fun wellCaredSaysWhatIsMissing() {
        assertTrue(PetCare.isWellCared(needs(100.0)))
        val missing = PetCare.missing(needs(100.0).copy(hygiene = 60.0, satiety = 70.0))
        assertEquals(2, missing.size)
    }

    @Test fun theChickMoodDoesNotDrop() {
        val state = game(PetSpecies.chick)
        assertEquals(80.0, GameRules.advanceAll(state, now + 5 * hour).kai.needs.happiness, 1e-9)
    }

    @Test fun feathersAreConsumablesStackedByElementAndRarity() {
        val feather = FeatherEntity(PetElement.fire, 1)
        val state = FeatherRules.add(FeatherRules.add(game(PetSpecies.kestrel), feather), feather)
        assertEquals(2, FeatherRules.countOf(state, feather))
        val given = FeatherRules.give(state, feather, "Kai", PetSkillsCatalog.fireBurn.id, SkillUpgrade.areaOfEffect, now).first
        assertEquals(1, FeatherRules.countOf(given, feather), "se gasta al aprender")
        assertEquals(40, FeatherRules.all.size, "8 elementos × 5 rarezas")
    }

    @Test fun fromEverythingFullTheBondCannotDropForTwelveHours() {
        val awakeHours: (Long) -> Int = { 9 } // la paloma, diurna, despierta todo el rato
        val full = game(needs = needs(100.0)).let { s -> s.replace(s.kai.copy(bond = 30.0)) }
        assertEquals(30.0, GameRules.advanceAll(full, now + 12 * hour, awakeHours).kai.bond, 1e-9)
        // Si se la sigue sin atender, sí baja.
        assertTrue(GameRules.advanceAll(full, now + 15 * hour, awakeHours).kai.bond < 30.0)
    }

    @Test fun aNapGivenWhenAskedAndEndedByItselfGivesBond() {
        val tired = game(needs = needs().copy(energy = 30.0))
        val asleep = CareRules.toggleSleep(tired, "Kai").state
        assertTrue(asleep.kai.needs.isSleeping)
        assertTrue(asleep.kai.napPending)
        val bondAfterRequest = asleep.kai.bond
        // De 30 a 100 a 1 punto por minuto: 70 min.
        val rested = GameRules.advanceAll(asleep, now + 71 * 60_000L, hourAt = { 9 })
        assertFalse(rested.kai.needs.isSleeping)
        assertEquals(bondAfterRequest + BondRules.NAP_COMPLETED, rested.kai.bond, 1e-9)
        assertEquals(now + 71 * 60_000L, rested.kai.lastRestedAt)
        // Si se la despierta antes, no cuenta.
        val woken = asleep.replace(asleep.kai.copy(needs = asleep.kai.needs.copy(isSleeping = false)))
        val later = GameRules.advanceAll(woken, now + 30 * 60_000L, hourAt = { 9 })
        assertFalse(later.kai.napPending)
        assertEquals(bondAfterRequest, later.kai.bond, 1e-9)
    }

    @Test fun nocturnalBirdsSleepAtMiddayAndChicksFollowTheirDestinedSpecies() {
        val owl = game(species = PetSpecies.tawnyOwl).kai
        assertEquals(SleepRhythm.nocturnal, SleepRules.rhythmOf(owl))
        assertTrue(SleepRules.isSleepHour(SleepRhythm.nocturnal, 13))
        assertFalse(SleepRules.isSleepHour(SleepRhythm.nocturnal, 2))
        assertTrue(SleepRules.isSleepHour(SleepRhythm.crepuscular, 14))
        assertTrue(SleepRules.isSleepHour(SleepRhythm.diurnal, 3))
        val chick = PetEntity.hatch("Pío", Biome.grassland, now, "Pío")
        assertEquals(SleepRhythm.diurnal, SleepRules.rhythmOf(chick))
        assertEquals(SleepRhythm.nocturnal, SleepRules.rhythmOf(chick.copy(destinedSpecies = PetSpecies.littleOwl)))
        // A las 12:00 el búho se duerme solo; a las 18:00 se despierta.
        val state = game(species = PetSpecies.tawnyOwl, needs = needs())
        val clock: (Long) -> Int = { t -> (11 + ((t - now) / hour).toInt()) % 24 } // empieza a las 11:00
        assertTrue(GameRules.advanceAll(state, now + 2 * hour, clock).kai.needs.isSleeping)
        assertFalse(GameRules.advanceAll(state, now + 8 * hour, clock).kai.needs.isSleeping)
    }

    @Test fun withNoFighterAndNoGoldTheCheapestFoodIsFree() {
        val chick = PetEntity.hatch("Pío", Biome.grassland, now, "Pío")
        val stranded = GameStateEntity.newGame.copy(pets = listOf(chick), activeId = chick.id, gold = 0, gameMode = GameMode.normal)
        assertEquals(0, GameRules.foodPrice(stranded, Food.seeds))
        assertEquals(FoodBalance.price(Food.fruit), GameRules.foodPrice(stranded, Food.fruit))
        assertNotNull(GameRules.payForFood(stranded, Food.seeds))
        // Con oro, se paga.
        assertEquals(FoodBalance.price(Food.seeds), GameRules.foodPrice(stranded.copy(gold = 5), Food.seeds))
        // Con una adulta (puede luchar y ganar oro), se paga aunque no le alcance.
        val withAdult = game().copy(gold = 0)
        assertEquals(FoodBalance.price(Food.seeds), GameRules.foodPrice(withAdult, Food.seeds))
        assertNull(GameRules.payForFood(withAdult, Food.seeds))
    }

    @Test fun petsBelowTenEnergyOrAsleepCannotFight() {
        val kai = game().kai
        assertTrue(GameRules.canFight(kai))
        assertFalse(GameRules.canFight(kai.copy(needs = kai.needs.copy(energy = 9.0))))
        assertTrue(GameRules.canFight(kai.copy(needs = kai.needs.copy(energy = PetNeedsBalance.MIN_FIGHT_ENERGY))))
        assertFalse(GameRules.canFight(kai.copy(needs = kai.needs.copy(isSleeping = true))))
        assertEquals("Sin energía: necesita dormir o una barra de energía", GameRules.whyCantFight(kai.copy(needs = kai.needs.copy(energy = 0.0))))
    }

    @Test fun awakeInItsSleepHoursItAsksToSleepUrgentlyButSleepingAgainGivesNothing() {
        val woken = game(needs = needs(90.0).copy(inSleepHours = true))
        val request = CareRequests.current(woken.kai)
        assertIs<CareRequest.Need>(request)
        assertEquals(NeedRequest.sleep, request.need)
        assertEquals(RequestUrgency.critical, request.urgency)
        // Volver a dormirla no premia: no le faltaba energía.
        val asleep = CareRules.toggleSleep(woken, "Kai")
        assertTrue(asleep.events.isEmpty())
        assertFalse(asleep.state.kai.napPending)
        assertEquals(woken.kai.bond, asleep.state.kai.bond, 1e-9)
    }

    @Test fun aChickWithItsSpeciesDecidedAsksForAMealOfItsDietUntilItEats() {
        val chick = PetEntity.hatch("Pío", Biome.grassland, now, id = "pio")
        // Sin especie decidida, llena, no pide nada.
        assertNull(GrowthRules.requestedMeal(chick))
        // La del abejaruco: insectos o néctar, aunque no tenga hambre.
        val destined = chick.copy(destinedSpecies = PetSpecies.beeEater)
        val state = CravingRules.step(GameStateEntity.newGame.copy(pets = listOf(destined), activeId = "pio"), Random(1))
        val asking = state.byId("pio")!!
        val food = GrowthRules.requestedMeal(asking)!!
        assertTrue(food in PetSpecies.beeEater.diet)
        val request = CareRequests.current(asking)
        assertIs<CareRequest.Need>(request)
        assertEquals(NeedRequest.hunger, request.need)
        assertEquals(food, request.craving)
        // Al comer, deja de pedirla.
        val fed = GrowthRules.recordMeal(asking, food)
        assertNull(GrowthRules.requestedMeal(fed))
        assertNull(CravingRules.step(state.replace(fed), Random(1)).byId("pio")!!.craving)
    }
}
