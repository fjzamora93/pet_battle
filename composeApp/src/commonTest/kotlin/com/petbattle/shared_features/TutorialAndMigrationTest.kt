package com.petbattle.shared_features

import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.features.combat.presentation.projectileSpeed
import com.petbattle.features.combat.presentation.duelSkillStats
import com.petbattle.shared_features.pet_status.domain.PetNameError
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.features.combat.domain.CampaignBoss
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.shared_features.tutorial.domain.TutorialStep
import com.petbattle.shared_features.pet_species.domain.isChick
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** El tutorial de una partida nueva (TutorialRules), mudarse de bioma y los rivales con forma de señuelo. */
class TutorialAndMigrationTest {
    private var now = 1_767_268_800_000L

    private suspend fun TestScope.newGame(store: InMemoryKeyValueStore = InMemoryKeyValueStore()): PetController {
        val controller = PetController(LocalPetRepository(store), { now }, this, autoTick = false, hourAt = { 12 })
        controller.load()
        controller.setGameMode(GameMode.normal)
        return controller
    }

    private val PetController.state get() = gameState.value!!
    private val PetController.step get() = TutorialRules.stepOf(state)

    private fun PetController.wait(ms: Long) {
        now += ms
        tick()
    }

    /** Gana el punto [node] de la campaña con [id]. */
    private fun PetController.win(node: Int, id: String) = rewardCampaign(node, true, listOf(id), id, listOf(id))

    @Test
    fun theTwoFirstPetsAreGuidedAndThenTheFirstUpgrade() = runTest {
        val controller = newGame()
        for (stage in TutorialRules.stages) {
            assertEquals(stage, TutorialRules.stageOf(controller.state))
            assertEquals(TutorialStep.buyEgg, controller.step)
            // Solo el huevo gratis: ni se elige especie ni se compra otro.
            assertEquals(0, GameRules.eggPrice(controller.state))
            assertFalse(GameRules.canBuyEgg(controller.state, PetSpecies.sparrow))
            assertNull(controller.buyEgg("Pájaro ${stage.index}"))
            assertEquals(TutorialStep.waitEgg, controller.step)
            assertFalse(GameRules.canBuyEgg(controller.state))
            controller.wait(GameRules.EGG_INCUBATION_MS - 1_000)
            assertEquals(TutorialStep.waitEgg, controller.step)
            controller.wait(1_000)
            // El tiempo de crecer corre desde que nace, coma cuando coma; y solo acepta la comida de su etapa.
            assertEquals(TutorialStep.feed, controller.step)
            val id = TutorialRules.petOf(controller.state)!!.id
            assertEquals(GrowthRules.GROWTH_MS, GrowthRules.remainingMs(controller.state.byId(id)!!, now))
            controller.wait(10_000)
            val other = Food.shop.first { it != stage.food }
            assertNull(controller.feedPet(id, other))
            assertEquals(0, GameRules.foodPrice(controller.state, stage.food))
            assertTrue(controller.payForFood(stage.food))
            assertNotNull(controller.feedPet(id, stage.food))
            assertEquals(TutorialStep.waitGrowth, controller.step)
            assertEquals(GrowthRules.GROWTH_MS - 10_000, GrowthRules.remainingMs(controller.state.byId(id)!!, now))
            controller.wait(GrowthRules.GROWTH_MS - 11_000)
            assertEquals(TutorialStep.waitGrowth, controller.step)
            controller.wait(1_000)
            val pet = controller.state.byId(id)!!
            assertEquals(stage.species, pet.species)
            assertEquals(CampaignCatalog.bossSpecies(stage.index), pet.species)
            // La básica de su elemento, sabida y equipada de serie.
            assertEquals(basicOf(pet.species).id, pet.progression.autoSkillId)
            // Mientras dura, no se libera ni se muda.
            assertEquals(controller.state, GameRules.release(controller.state, id))
            assertTrue(Biome.entries.none { GameRules.canMigrate(controller.state, id, it) })
            // El intermedio (el primer jefe no tiene) y el jefe.
            assertEquals(if (stage.index == 0) 0 else 1, CampaignCatalog.stagesBefore(stage.index))
            while (controller.step == TutorialStep.stages) controller.win(controller.state.campaignProgress, id)
            assertEquals(TutorialStep.boss, controller.step)
            val node = TutorialRules.bossNode(stage)
            assertEquals(node, controller.state.campaignProgress)
            val skill = assertNotNull(controller.win(node, id)).skill
            assertEquals(TutorialStep.equip, controller.step)
            controller.equipSkill(id, skill.id)
        }
        // Después de los jefes, el reto del señuelo: gratis y con una pluma en la primera oleada.
        assertEquals(TutorialRules.UPGRADE_STAGE, controller.state.tutorialStage)
        assertTrue(TutorialRules.isActive(controller.state))
        assertEquals(TutorialStep.decoy, controller.step)
        assertFalse(GameRules.canBuyEgg(controller.state))
        val pet = TutorialRules.petOf(controller.state)!!
        assertEquals(TutorialRules.stages.last().species, pet.species)
        assertTrue(controller.startDecoyDaily())
        controller.finishDecoy(pet.id, true, 0, 1, emptyMap())
        // Sin superar la primera oleada, se repite gratis.
        assertEquals(TutorialStep.decoy, controller.step)
        assertTrue(controller.startDecoyDaily())
        val feather = assertNotNull(TutorialRules.rewardFeather(pet))
        assertEquals(1, feather.rarity)
        assertEquals(pet.species.element, feather.element)
        controller.giveTutorialFeather()
        controller.finishDecoy(pet.id, true, 1, 1, emptyMap())
        assertEquals(listOf(feather to 1), controller.state.feathers.map { it.feather to it.count })
        assertEquals(TutorialStep.learn, controller.step)
        val skill = TutorialRules.upgradedSkill(pet)
        val first = SkillUpgrades.learnable(skill, emptyList()).single()
        controller.learnUpgrade(pet.id, skill.id, first)
        assertEquals(TutorialStep.train, controller.step)
        // Terminarla con diamantes acaba el tutorial.
        assertTrue(controller.finishTrainingNow(pet.id))
        // Acabado: dos pájaros, vuelven las reglas normales y el reto de hoy sigue gratis.
        assertEquals(TutorialRules.DONE, controller.state.tutorialStage)
        assertNull(controller.step)
        assertEquals(2, controller.state.pets.size)
        assertEquals(0L, controller.state.decoySettings.dailyStartedAt)
        assertEquals(GameRules.EGG_PRICE, GameRules.eggPrice(controller.state))
    }

    @Test
    fun theFreeDiamondsPayEveryWaitOfTheTutorial() = runTest {
        val controller = newGame()
        assertEquals(TutorialRules.STARTING_DIAMONDS, controller.state.diamonds)
        for (stage in TutorialRules.stages) {
            controller.buyEgg("Pájaro ${stage.index}")
            val id = TutorialRules.petOf(controller.state)!!.id
            assertTrue(controller.hatchNow(id))
            controller.feedPet(id, stage.food)
            assertTrue(controller.growNow(id))
            assertEquals(stage.species, controller.state.byId(id)!!.species)
            while (controller.step == TutorialStep.stages) controller.win(controller.state.campaignProgress, id)
            controller.equipSkill(id, controller.win(TutorialRules.bossNode(stage), id)!!.skill.id)
        }
        val pet = TutorialRules.petOf(controller.state)!!
        controller.startDecoyDaily()
        controller.giveTutorialFeather()
        val skill = TutorialRules.upgradedSkill(pet)
        controller.learnUpgrade(pet.id, skill.id, SkillUpgrades.learnable(skill, emptyList()).single())
        assertTrue(controller.finishTrainingNow(pet.id))
        assertEquals(TutorialRules.DONE, controller.state.tutorialStage)
        // Quedan los justos para criar otros dos pájaros sin esperar.
        val oneBird = DiamondRules.speedUpCost(GameRules.EGG_INCUBATION_MS) + DiamondRules.speedUpCost(GrowthRules.GROWTH_MS)
        assertEquals(2 * oneBird, controller.state.diamonds)
        // La pluma del señuelo es solo del tutorial.
        controller.giveTutorialFeather()
        assertTrue(controller.state.feathers.none { it.count > 0 })
    }

    /** La activa básica del elemento primario de [species]. */
    private fun basicOf(species: PetSpecies) =
        PetSkillsCatalog.combatSkills.first { it.range == SkillRange.basic && it.element == species.element }

    @Test
    fun aChickThatHasNotEatenDoesNotGrowHoweverLongItWaits() = runTest {
        val controller = newGame()
        controller.buyEgg("Uno")
        controller.wait(GameRules.EGG_INCUBATION_MS)
        val id = TutorialRules.petOf(controller.state)!!.id
        controller.wait(GrowthRules.GROWTH_MS * 10)
        assertEquals(TutorialStep.feed, controller.step)
        assertEquals(0L, GrowthRules.remainingMs(controller.state.byId(id)!!, now))
        assertNotNull(controller.feedPet(id, Food.fruit))
        controller.wait(1_000)
        assertEquals(TutorialRules.stages.first().species, controller.state.byId(id)!!.species)
    }

    @Test
    fun petsCanBeRenamedWithTheSameRulesAsANewName() = runTest {
        val controller = newGame()
        controller.skipTutorial()
        controller.buyEgg("Uno")
        controller.buyEgg("Dos")
        val id = controller.state.pets.first { it.name == "Uno" }.id
        assertEquals(PetNameError.taken, controller.renamePet(id, "Dos"))
        assertEquals(PetNameError.empty, controller.renamePet(id, "  "))
        assertNull(controller.renamePet(id, "Uno"), "el suyo vale")
        assertNull(controller.renamePet(id, " Trino "))
        assertEquals("Trino", controller.state.byId(id)!!.name)
    }

    @Test
    fun theBookOnlyRevealsWhatSomePetKnows() {
        val robin = PetEntity.newborn("Rojo", PetSpecies.robin, now, id = "rojo")
        val state = GameStateEntity.newGame.copy(gameMode = GameMode.normal, pets = listOf(robin), activeId = robin.id)
        assertEquals(setOf(basicOf(PetSpecies.robin)), GameRules.knownByAnyPet(state))
        val gull = PetEntity.newborn("Mar", PetSpecies.blackHeadedGull, now, id = "mar")
        assertTrue(basicOf(PetSpecies.blackHeadedGull) in GameRules.knownByAnyPet(state.copy(pets = listOf(robin, gull))))
    }

    @Test
    fun everyProjectileSkillShowsItsSpeed() {
        assertEquals(800, projectileSpeed(basicOf(PetSpecies.robin)))
        for (skill in PetSkillsCatalog.combatSkills) {
            val speed = duelSkillStats(skill, PetCombatStatsRules.statsFor(PetEntity.newborn("Rojo", PetSpecies.robin, now, id = "rojo")), emptyList())
                .firstOrNull { it.label == "Vel. proyectil" }
            if (SkillUpgrades.isProjectile(skill)) assertNotNull(speed, skill.name)
        }
        assertNull(projectileSpeed(PetSkillsCatalog.fireEmbers), "una pasiva al chocar no lanza nada")
    }

    @Test
    fun oldCampaignProgressMovesToTheShorterRoute() {
        // El recorrido de antes tenía dos intermedios antes de cada jefe desde el 2.º: tras vencer a uno, se sigue igual.
        val bosses = CampaignCatalog.nodes.filter { it.isBoss }.map { it.index }
        assertEquals(0, CampaignCatalog.fromOldProgress(0))
        for (level in CampaignCatalog.levels.indices) assertEquals(bosses[level] + 1, CampaignCatalog.fromOldProgress(level * 3 + 1))
    }

    @Test
    fun losingInTheTutorialNeverLeavesTheGuidedPetWithoutEnergy() = runTest {
        val controller = newGame()
        controller.buyEgg("Uno")
        controller.wait(GameRules.EGG_INCUBATION_MS)
        val id = TutorialRules.petOf(controller.state)!!.id
        controller.feedPet(id, Food.fruit)
        controller.wait(GrowthRules.GROWTH_MS)
        repeat(10) {
            controller.afterDuel(listOf(id), null, false)
            assertTrue(GameRules.canFight(controller.state.byId(id)!!))
        }
        assertEquals(TutorialStep.boss, controller.step)
    }

    @Test
    fun beatingTheBossWithAnotherPetAsksToBeatItAgainWithTheGuidedOne() = runTest {
        val controller = newGame()
        controller.buyEgg("Uno")
        controller.wait(GameRules.EGG_INCUBATION_MS)
        val id = TutorialRules.petOf(controller.state)!!.id
        controller.feedPet(id, Food.fruit)
        controller.wait(GrowthRules.GROWTH_MS)
        controller.rewardCampaign(0, true, emptyList(), null, emptyList())
        assertEquals(1, controller.state.campaignProgress)
        assertEquals(TutorialStep.boss, controller.step)
    }

    @Test
    fun savedGamesTheTestModeAndTheWatchHaveNoTutorial() = runTest {
        val store = InMemoryKeyValueStore()
        // Una partida ya empezada no lo tiene; una guardada sin empezar, sí.
        LocalPetRepository(store).save(GameStateEntity.newGame.copy(freeEggUsed = true))
        assertNull(newGame(store).step)
        LocalPetRepository(store).save(GameStateEntity.newGame)
        assertEquals(TutorialStep.buyEgg, newGame(store).step)
        val controller = newGame()
        assertEquals(TutorialStep.buyEgg, controller.step)
        controller.setGameMode(GameMode.test)
        assertNull(controller.step)
        controller.setGameMode(GameMode.normal)
        controller.skipTutorial()
        assertNull(controller.step)
    }

    @Test
    fun skippingTheTutorialGivesTheDebugRewardOnlyOnceAndItNeverComesBack() = runTest {
        val store = InMemoryKeyValueStore()
        val controller = newGame(store)
        val before = controller.state
        controller.skipTutorial(debugReward = true)
        assertNull(controller.step)
        assertEquals(before.gold + TutorialRules.DEBUG_SKIP_GOLD, controller.state.gold)
        assertEquals(before.diamonds + TutorialRules.DEBUG_SKIP_DIAMONDS, controller.state.diamonds)
        val after = controller.state
        controller.skipTutorial(debugReward = true)
        assertEquals(after.gold to after.diamonds, controller.state.gold to controller.state.diamonds)
        // Al volver a abrir el juego sin haber cogido ningún huevo, sigue omitido y con lo que tenía.
        testScheduler.advanceUntilIdle()
        val reopened = newGame(store)
        assertNull(reopened.step)
        assertEquals(after.gold to after.diamonds, reopened.state.gold to reopened.state.diamonds)
        assertTrue(GameRules.canBuyEgg(reopened.state))
    }

    @Test
    fun skippingTheTutorialOutsideDebugGivesNothingAndKeepsThePets() = runTest {
        val controller = newGame()
        controller.buyEgg("Uno")
        val before = controller.state
        controller.skipTutorial()
        assertNull(controller.step)
        assertEquals(before.gold to before.diamonds, controller.state.gold to controller.state.diamonds)
        assertEquals(before.pets, controller.state.pets)
    }

    @Test
    fun skippingTheTutorialFromTheOptionsGivesThreeAdultPets() = runTest {
        val controller = newGame()
        controller.buyEgg("Uno")
        controller.skipTutorial { it.name }
        assertNull(controller.step)
        val pets = controller.state.pets
        assertEquals(TutorialRules.SKIP_PETS, pets.size)
        assertEquals(2, pets.count { !it.isEgg && !it.species.isChick }, "el huevo se queda y se añaden dos adultos")
        assertNotNull(controller.state.activeId)
        // Una segunda vez ya no da nada.
        controller.skipTutorial { it.name }
        assertEquals(pets, controller.state.pets)
    }

    @Test
    fun resettingTheGameStartsANewOneWithTheTutorial() = runTest {
        val store = InMemoryKeyValueStore()
        val controller = newGame(store)
        controller.skipTutorial { it.name }
        testScheduler.advanceUntilIdle()
        controller.reset()
        testScheduler.advanceUntilIdle()
        assertEquals(GameStateEntity.newGuidedGame, controller.state)
        assertEquals(TutorialStep.buyEgg, newGame(store).step)
    }

    @Test
    fun aPetMigratesOnlyToOwnedBiomesOfItsSpecies() {
        // El petirrojo vive en los dos bosques, en la pradera y en otros biomas.
        val robin = PetEntity.newborn("Rojo", PetSpecies.robin, now, id = "rojo", biome = Biome.grassland)
        val state = GameStateEntity.newGame.copy(gameMode = GameMode.normal, pets = listOf(robin), activeId = robin.id, gold = 7)
        assertTrue(Biome.woodland in PetSpecies.robin.biomes)
        assertFalse(GameRules.canMigrate(state, "rojo", Biome.woodland), "sin comprar")
        val owned = state.copy(unlockedBiomes = Biome.entries)
        assertFalse(GameRules.canMigrate(owned, "rojo", Biome.grassland), "ya vive ahí")
        val unfit = Biome.entries.first { it !in PetSpecies.robin.biomes }
        assertEquals(owned, GameRules.migratePet(owned, "rojo", unfit))
        val moved = GameRules.migratePet(owned, "rojo", Biome.woodland)
        assertEquals(Biome.woodland, moved.byId("rojo")!!.biome)
        assertEquals(Biome.woodland, moved.currentBiome)
        assertEquals("rojo", moved.activeId)
        assertEquals(7, moved.gold)
        // Un huevo no se muda.
        val egg = PetEntity.egg("Huevo", PetSpecies.robin, Biome.grassland, now, now + 1_000, id = "huevo")
        assertFalse(GameRules.canMigrate(owned.copy(pets = listOf(egg)), "huevo", Biome.woodland))
    }

    @Test
    fun stageRivalsLookLikeTheDecoyOfTheElementTheyAttackWith() {
        val pet = PetEntity.newborn("Rojo", PetSpecies.robin, now, id = "rojo")
        for (level in 1 until CampaignCatalog.levels.size) for (seed in 1..10) {
            val rival = CampaignBoss.stage(level, listOf(pet), { it.name }, Random(seed))
            assertEquals(DecoyKind.lookOf(rival.element), rival.look)
            assertTrue((rival.skills + listOfNotNull(rival.passiveSkill)).all { it.element == rival.element })
            // Los jefes siguen siendo pájaros.
            assertNull(CampaignBoss.boss(level, listOf(pet), { it.name }, Random(seed)).look)
        }
    }
}
