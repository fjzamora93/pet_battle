package com.petbattle.shared_features

import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.features.combat.domain.CampaignBoss
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_status.domain.CampaignStart
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** El modo de pruebas desde un punto de la campaña (CampaignStart), su vuelta atrás y el aviso de quedarse sin energía. */
class TestModeTest {
    private var now = 1_767_268_800_000L

    private suspend fun TestScope.controller(store: InMemoryKeyValueStore): PetController {
        val controller = PetController(LocalPetRepository(store), { now }, this, autoTick = false, hourAt = { 12 })
        controller.load()
        controller.setGameMode(GameMode.normal)
        runCurrent()
        return controller
    }

    @Test fun everyPointOfTheCampaignGivesAConsistentGame() {
        var levels = 0
        var known = 0
        var before = listOf(0, 0, 0)
        for (point in CampaignStart.points.map { it.index } + CampaignCatalog.nodes.size) {
            val state = CampaignStart.at(GameStateEntity.newGuidedGame, point, now) { it.name }
            val bosses = CampaignCatalog.nodes.take(point).count { it.isBoss }
            assertEquals(point, state.campaignProgress)
            assertEquals(GameMode.normal, state.gameMode)
            assertEquals(TutorialRules.DONE, state.tutorialStage)
            assertEquals(CampaignStart.teamSize(bosses), state.pets.size)
            assertEquals(state.pets.size, state.pets.map { it.id }.toSet().size)
            assertEquals(state.pets.size, state.pets.map { it.name }.toSet().size)
            assertEquals(state.active!!.biome, state.currentBiome)
            val taught = CampaignBoss.taughtBefore(bosses)
            for (pet in state.pets) {
                val p = pet.progression
                assertTrue(!pet.species.isChick && GameRules.canFight(pet), "$point ${pet.name}")
                assertTrue(pet.species in GameRules.unlockedSpecies(state) || pet.id.startsWith("start"), "$point ${pet.name}")
                assertTrue(pet.biome in state.unlockedBiomes)
                assertTrue(p.level in 0..PetProgression.MAX_LEVEL)
                // Todo lo aprendido lo ha enseñado ya algún jefe, y lo equipado lo sabe.
                assertTrue(p.learnedSkillIds.all { id -> taught.any { it.id == id } }, "$point ${pet.name}")
                val equipped = listOfNotNull(p.passiveSkillId, p.autoSkillId, p.manualSkillId).map { PetSkillsCatalog.combatSkill(it)!! }
                assertTrue(equipped.all { PetSkillsCatalog.knows(p, it) })
                // Un punto por nivel, repartido entre los gastados y los que queden, y las mejoras respetan su árbol.
                assertEquals(p.level, p.skillPoints + p.upgrades.values.sumOf { SkillUpgrades.costOf(it) })
                for ((id, chosen) in p.upgrades) {
                    val skill = PetSkillsCatalog.combatSkill(id)!!
                    chosen.indices.forEach { i -> assertTrue(SkillUpgrades.canAssign(skill, chosen.take(i), chosen[i])) }
                    assertTrue(p.learnedUpgrades[id]!!.containsAll(chosen))
                }
            }
            if (!GameRules.isManualSlotUnlocked(state)) assertTrue(state.pets.all { it.progression.manualSkillId == null })
            // Cuanto más lejos, más niveles y más habilidades.
            val totalLevels = state.pets.sumOf { it.progression.level }
            val totalKnown = state.pets.sumOf { it.progression.learnedSkillIds.size }
            assertTrue(totalLevels >= levels && totalKnown >= known, "en $point: $totalLevels niveles y $totalKnown habilidades (antes $levels y $known)")
            // Solo lo de esas alturas: más especies, biomas y plumas cuanto más lejos, y nunca el bioma de pago.
            val unlocked = listOf(GameRules.unlockedSpecies(state).size, state.unlockedBiomes.size, state.feathers.sumOf { it.count })
            assertTrue(unlocked.zip(before).all { (a, b) -> a >= b }, "en $point: $unlocked (antes $before)")
            if (bosses == 0) assertEquals(listOf(SpeciesCardRules.starters.size, 1, 0), unlocked)
            assertFalse(DiamondRules.premiumBiome in state.unlockedBiomes)
            before = unlocked
            levels = totalLevels
            known = totalKnown
            println("jefe ${bosses + 1}: niveles ${state.pets.map { it.progression.level }}, habilidades ${state.pets.map { it.progression.learnedSkillIds.size }}, especies, biomas y plumas $unlocked")
        }
    }

    @Test fun yourOwnPetsAreRaisedToThePoint() {
        val chick = PetEntity.hatch("Pío", com.petbattle.shared_features.biomes.domain.Biome.grassland, now, id = "pio")
        val hoopoe = PetEntity.newborn("Buba", PetSpecies.hoopoe, now, id = "buba")
        val mine = GameStateEntity.newGame.copy(gameMode = GameMode.normal, pets = listOf(hoopoe, chick), activeId = "buba", freeEggUsed = true)
        val state = CampaignStart.at(mine, CampaignStart.points[10].index, now) { it.name }
        assertEquals(PetSpecies.hoopoe, state.byId("buba")!!.species)
        assertFalse(state.byId("pio")!!.species.isChick)
        assertTrue(state.byId("buba")!!.progression.level > 0)
        assertTrue(state.pets.size > 2)
    }

    @Test fun leavingTheTestModeGoesBackToTheSavedGame() = runTest {
        val store = InMemoryKeyValueStore()
        val controller = controller(store)
        controller.skipTutorial()
        controller.buyEgg("Kai")
        controller.awardGold(7)
        // Al día (con las tareas de hoy ya sorteadas), como la deja el juego a cada segundo.
        controller.tick()
        val real = controller.gameState.value!!
        for (node in listOf(CampaignStart.points[5].index, null)) {
            controller.startTestMode(node)
            assertTrue(controller.testing.value)
            controller.awardGold(5_000)
            controller.purchaseDiamonds(500)
            controller.flush()
            runCurrent()
            // Lo guardado (y lo que se guardaría al cerrar) es la partida de verdad, con lo último que se hizo.
            assertEquals(real, LocalPetRepository(store).load())
            assertEquals(real, controller.stateToSave)
            // Se puede cambiar de punto sin perderla.
            controller.startTestMode(CampaignStart.points[2].index)
            assertEquals(CampaignStart.points[2].index, controller.gameState.value!!.campaignProgress)
            assertTrue(controller.stopTestMode())
            runCurrent()
            assertFalse(controller.testing.value)
            assertEquals(real.gold, controller.gameState.value!!.gold)
            assertEquals(real.pets.map { it.name }, controller.gameState.value!!.pets.map { it.name })
        }
        assertFalse(controller.stopTestMode())
        // Y se vuelve a guardar con normalidad.
        controller.awardGold(1)
        controller.flush()
        runCurrent()
        assertEquals(real.gold + 1, LocalPetRepository(store).load()!!.gold)
    }

    @Test fun aPetThatRunsOutOfEnergyIsReportedOnceAndABarFixesIt() = runTest {
        val store = InMemoryKeyValueStore()
        val robin = PetEntity.newborn("Rojo", PetSpecies.robin, now, id = "rojo").let { it.copy(needs = it.needs.copy(energy = 12.0)) }
        LocalPetRepository(store).save(GameStateEntity.newGame.copy(gameMode = GameMode.normal, pets = listOf(robin), activeId = "rojo", freeEggUsed = true, energyBars = 1))
        val controller = controller(store)
        val seen = mutableListOf<LifeEvent>()
        val job = launch { controller.events.collect { seen += it } }
        controller.afterDuel(listOf("rojo"), null, false)
        controller.tick()
        runCurrent()
        assertEquals(listOf(LifeEvent.Exhausted("rojo", "Rojo")), seen.filterIsInstance<LifeEvent.Exhausted>())
        assertTrue(GameRules.isExhausted(controller.gameState.value!!.byId("rojo")!!))
        assertTrue(controller.useEnergyBar("rojo"))
        assertTrue(GameRules.canFight(controller.gameState.value!!.byId("rojo")!!))
        assertEquals(0, controller.gameState.value!!.energyBars)
        job.cancel()
    }
}
