package com.petbattle.shared_features

import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.pet_status.domain.BreedingRules
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import com.petbattle.shared_features.pet_status.domain.entities.SkillTraining
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** La cría: siempre hay huevo, sube la rareza, la cría hereda de sus padres y ellos se van. */
class BreedingTest {
    private val now = 1_767_268_800_000L
    private val full = PetNeedsEntity(100.0, 100.0, 100.0, 100.0, lastUpdatedAt = now)
    private val fire = PetSkillsCatalog.combatSkills.filter { it.element == PetSpecies.robin.element && it.range != null }

    private fun adult(id: String, species: PetSpecies = PetSpecies.robin, tier: Int = 0, biome: Biome = Biome.grassland) =
        PetEntity.newborn(id, species, now, id = id, biome = biome).copy(needs = full, bornTier = tier)

    private fun game(vararg pets: PetEntity) = GameStateEntity.newGame.copy(
        gameMode = GameMode.normal, pets = pets.toList(), activeId = pets.first().id, freeEggUsed = true, unlockedBiomes = Biome.entries.toList(),
    )

    /** La partida justo antes de que crezca la cría de la pareja: ya nacida, comida y con su tiempo cumplido. */
    private fun readyToGrow(state: GameStateEntity): GameStateEntity {
        val laid = BreedingRules.step(state, now, 1).first
        val hatched = BreedingRules.step(laid, now + BreedingRules.EGG_HATCH_MS, 1).first
        val chick = hatched.pets.single { it.isBredChild }
        return hatched.replace(chick.copy(meals = mapOf(Food.seeds to 1), growsAt = now))
    }

    private fun grow(state: GameStateEntity) = GrowthRules.step(state, now + BreedingRules.EGG_HATCH_MS, Random(1))

    @Test fun theChildHasOneMoreStarThanItsBestParent() {
        for ((a, b, child) in listOf(Triple(4, 1, 5), Triple(1, 1, 2), Triple(2, 3, 4), Triple(5, 5, 5), Triple(5, 1, 5))) {
            val laid = BreedingRules.step(game(adult("a", tier = a), adult("b", tier = b)), now, 1).first
            val egg = laid.pets.single { it.isEgg }
            assertEquals(child, egg.tier, "$a y $b")
            // Se conserva al crecer, y con ella hasta dónde llega con sus elementos secundarios.
            val grown = grow(readyToGrow(laid.copy(pets = laid.pets - egg).let { s -> s.copy(pets = s.pets.map { it.copy(lastBreedingDay = -1) }) })).first.pets.single()
            assertEquals(child, grown.tier)
            assertEquals(child, grown.progression.secondaryMaxLevel)
            assertEquals(1, grown.species.rarity)
            // También después de guardar y cargar.
            val loaded = GameRules.migrate(assertNotNull(LocalPetRepository.decode(LocalPetRepository.encode(game(grown)))))
            assertEquals(grown, loaded.pets.single())
        }
    }

    @Test fun theChildInheritsEverythingAndItsParentsLeave() {
        val (basic, short) = fire.filter { !PetSkillsCatalog.isPassive(it) }.sortedBy { it.range!!.level }.take(2)
        val passive = fire.first(PetSkillsCatalog::isPassive)
        fun path(count: Int, seed: Int) = SkillUpgrades.randomPath(basic, count, Random(seed))
        val strong = adult("strong").let {
            it.copy(
                bond = 10.0, decoyRecord = 40,
                progression = it.progression.copy(
                    level = 7, xp = 12, skillPoints = 1, learnedSkillIds = listOf(short.id), autoSkillId = short.id,
                    upgrades = mapOf(basic.id to path(6, 1)), learnedUpgrades = mapOf(basic.id to path(6, 1)),
                ),
            )
        }
        val training = SkillUpgrades.unlockable(short, emptyList()).first()
        val wise = adult("wise").let {
            it.copy(
                bond = 30.0, decoyRecord = 5,
                training = SkillTraining(short.id, training, GameMode.normal, now, now + 1_000_000),
                progression = it.progression.copy(
                    level = 3, xp = 20, skillPoints = 3, learnedSkillIds = listOf(passive.id), passiveSkillId = passive.id,
                    learnedUpgrades = mapOf(basic.id to path(4, 9)),
                ),
            )
        }
        val before = readyToGrow(game(strong, wise))
        val (after, events) = grow(before)

        val child = after.pets.single()
        val p = child.progression
        assertEquals(PetSpecies.robin, child.species)
        assertEquals(7, p.level)
        assertEquals(12, p.xp)
        assertEquals(3, p.skillPoints)
        assertEquals(setOf(short.id, passive.id), p.learnedSkillIds.toSet())
        assertEquals((path(6, 1) + path(4, 9)).toSet(), p.learnedUpgrades.getValue(basic.id).toSet())
        assertEquals(listOf<SkillUpgrade>(training), p.learnedUpgrades.getValue(short.id))
        assertEquals(path(6, 1), p.upgrades.getValue(basic.id))
        assertEquals(short.id, p.autoSkillId)
        assertEquals(passive.id, p.passiveSkillId)
        assertEquals(30.0, child.bond)
        assertEquals(40, child.decoyRecord)
        assertTrue(child.parents.isEmpty())
        // Los padres se han ido: la seleccionada, que era uno de ellos, pasa a ser la cría, y se cuenta.
        assertEquals(child.id, after.activeId)
        val event = events.single() as LifeEvent.LeftTheNest
        assertEquals(listOf("strong", "wise"), event.parents)
        assertEquals(listOf(2, 7, 2), listOf(event.tier, event.level, event.skills))
    }

    @Test fun theChildCanDeepenEveryInheritedBranchButNotOpenNewOnes() {
        val basic = fire.first { it.range == com.petbattle.shared_features.pet_skills.domain.SkillRange.basic }
        fun parent(id: String, level: Int, vararg upgrades: SkillUpgrade) = adult(id).let {
            it.copy(progression = it.progression.copy(
                level = level, skillPoints = 5, upgrades = mapOf(basic.id to upgrades.toList()), learnedUpgrades = mapOf(basic.id to upgrades.toList()),
            ))
        }
        val weak = parent("weak", 2, SkillUpgrade.burst, SkillUpgrade.pierce)
        val strong = parent("strong", 7, SkillUpgrade.burst, SkillUpgrade.replica)
        val laid = readyToGrow(game(weak, strong))
        assertTrue(laid.pets.single { it.isBredChild }.bornFromBreeding)
        val grown = grow(laid).first
        val child = grown.pets.single()
        assertTrue(child.bornFromBreeding && !weak.bornFromBreeding)
        // Las dos ramas siguen asignadas a la vez, sin puntos de vuelta.
        val both = setOf(SkillUpgrade.burst, SkillUpgrade.replica, SkillUpgrade.pierce)
        assertEquals(both, child.progression.upgrades.getValue(basic.id).toSet())
        assertEquals(both, child.inheritedFor(GameMode.normal, basic.id).toSet())
        assertEquals(5, child.progression.skillPoints)
        // Aprende todas las demás con plumas: eso no las hace heredadas.
        val all = SkillUpgrades.optionsFor(basic)
        var state = grown.replace(child.copy(progression = child.progression.copy(learnedUpgrades = mapOf(basic.id to all))))
        fun can(u: SkillUpgrade) = GameRules.canUpgradeSkill(state, child.id, basic.id, u)
        fun assign(u: SkillUpgrade) { state = GameRules.upgradeSkill(state, child.id, basic.id, u) }
        assertTrue(!can(SkillUpgrade.bounce), "una rama nueva, no")
        // Sigue hacia dentro en las dos, pero en cada una solo por un lado.
        assertTrue(can(SkillUpgrade.pierce2) && can(SkillUpgrade.split) && can(SkillUpgrade.replica2))
        assign(SkillUpgrade.replica2)
        assertTrue(can(SkillUpgrade.pierce2) && can(SkillUpgrade.split))
        assign(SkillUpgrade.split)
        assertTrue(!can(SkillUpgrade.pierce2))
        assertEquals(5, state.pets.single().progression.upgrades.getValue(basic.id).size)
        // Una que no nació de cría, con lo mismo aprendido, sigue con una por rango.
        val plain = grown.replace(child.copy(
            bornFromBreeding = false,
            progression = child.progression.copy(upgrades = mapOf(basic.id to listOf(SkillUpgrade.burst, SkillUpgrade.pierce)), learnedUpgrades = mapOf(basic.id to all)),
        ))
        assertTrue(!GameRules.canUpgradeSkill(plain, child.id, basic.id, SkillUpgrade.replica))
        // Y si la cría abre antes una rama que no heredó, esa sí bloquea a las heredadas.
        val opened = grown.replace(child.copy(
            progression = child.progression.copy(upgrades = mapOf(basic.id to listOf(SkillUpgrade.burst, SkillUpgrade.bounce)), learnedUpgrades = mapOf(basic.id to all)),
        ))
        assertTrue(!GameRules.canUpgradeSkill(opened, child.id, basic.id, SkillUpgrade.replica))
    }

    @Test fun theBredPetsOfOldSavesAreMarkedWhenLoading() {
        val basic = fire.first { it.range == com.petbattle.shared_features.pet_skills.domain.SkillRange.basic }
        fun known(pet: PetEntity) = pet.copy(progression = pet.progression.copy(learnedUpgrades = mapOf(basic.id to listOf(SkillUpgrade.burst, SkillUpgrade.pierce))))
        val loaded = GameRules.migrate(game(known(adult("bred", tier = 2)), known(adult("bought"))))
        val (bred, bought) = loaded.pets.sortedByDescending { it.bornFromBreeding }
        assertEquals("bred", bred.id)
        assertTrue(bred.bornFromBreeding && !bought.bornFromBreeding)
        assertEquals(listOf(SkillUpgrade.burst, SkillUpgrade.pierce), bred.inheritedFor(GameMode.normal, basic.id))
        assertEquals(loaded, GameRules.migrate(loaded))
    }

    @Test fun aParentReleasedBeforeStillLeavesItsInheritance() {
        val teacher = adult("b").let { it.copy(progression = it.progression.copy(level = 2)) }
        val waiting = readyToGrow(game(adult("a"), teacher))
        // Sube de nivel después de poner el huevo, y luego se la libera.
        val better = waiting.replace(waiting.byId("b")!!.let { it.copy(progression = it.progression.copy(level = 9)) })
        val released = GameRules.release(better, "b")
        val grown = grow(released).first.pets.single()
        assertEquals(9, grown.progression.level)
    }

    @Test fun breedingIgnoresTheLimitAndItsChildrenTakeNoRoom() {
        val others = List(3) { adult("o$it", PetSpecies.sparrow, biome = Biome.grassland).copy(species = listOf(PetSpecies.sparrow, PetSpecies.magpie, PetSpecies.crow)[it]) }
        val packed = game(adult("a"), adult("b"), *others.toTypedArray())
        assertTrue(GameRules.isFull(packed))
        val laid = BreedingRules.step(packed, now, 1).first
        assertEquals(GameRules.MAX_PETS + 1, laid.pets.size)
        // Con un sitio libre, la cría no lo ocupa.
        val room = laid.copy(pets = laid.pets.filter { it.id != "o0" }, gold = 100)
        assertEquals(GameRules.MAX_PETS, room.pets.size)
        assertFalse(GameRules.isFull(room))
        assertTrue(GameRules.canBuyEgg(room))
    }

    @Test fun aPairHasOneChildAtATime() {
        val laid = BreedingRules.step(game(adult("a"), adult("b")), now, 1).first
        // Al día siguiente, con la cría sin crecer, no hay otra; si se la libera, sí.
        val hatched = BreedingRules.step(laid, now + 86_400_000, 2)
        assertTrue(hatched.second.none { it is LifeEvent.EggLaid })
        val alone = GameRules.release(hatched.first, hatched.first.pets.single { it.isBredChild }.id)
        assertTrue(BreedingRules.step(alone, now, 1).second.isEmpty(), "una al día")
        assertEquals(1, BreedingRules.step(alone, now, 2).second.size)
    }

    @Test fun theSpeciesOfABredEggCannotBeChanged() {
        val laid = BreedingRules.step(game(adult("a"), adult("b")).copy(diamonds = 1_000), now, 1).first
        val egg = laid.pets.single { it.isEgg }
        assertNull(GameRules.chooseEggSpecies(laid, egg.id, PetSpecies.sparrow))
    }

    @Test fun duringACombatTheParentsStay() = runTest {
        val store = InMemoryKeyValueStore()
        val ready = readyToGrow(game(adult("a"), adult("b")))
        LocalPetRepository(store).save(ready.copy(pets = ready.pets.map { if (it.isBredChild) it.copy(growsAt = now + 60_000) else it }))
        var time = now
        val controller = PetController(LocalPetRepository(store), { time }, this, autoTick = false, hourAt = { 12 }, dayAt = { 1 })
        controller.load()
        controller.nestOnHold = true
        time += 120_000
        controller.tick()
        assertEquals(3, controller.gameState.value!!.pets.size)
        controller.nestOnHold = false
        controller.tick()
        assertEquals(1, controller.gameState.value!!.pets.size)
        controller.dispose()
    }

    @Test fun theLimitIsPerBiome() {
        val here = List(GameRules.MAX_PETS) { adult("p$it").copy(species = PetSpecies.adults[it]) }
        val state = game(*here.toTypedArray()).copy(gold = 100)
        assertTrue(GameRules.isFull(state))
        assertFalse(GameRules.canBuyEgg(state))
        // En otro bioma vuelve a haber sitio para otras cinco.
        var coast = GameRules.enterBiome(state, Biome.coast)
        repeat(GameRules.MAX_PETS) {
            assertTrue(GameRules.canBuyEgg(coast))
            coast = GameRules.buyEgg(coast, "c$it", now)
        }
        assertFalse(GameRules.canBuyEgg(coast))
        assertEquals(2 * GameRules.MAX_PETS, coast.pets.size)
        // Y a uno lleno no se muda nadie.
        val gull = adult("gull", PetSpecies.blackHeadedGull)
        assertTrue(GameRules.canMigrate(game(gull), "gull", Biome.coast))
        assertFalse(GameRules.canMigrate(coast.copy(pets = coast.pets + gull), "gull", Biome.coast))
    }
}
