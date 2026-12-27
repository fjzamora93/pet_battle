package com.petbattle.features.combat

import com.petbattle.features.combat.domain.BetaCampaign
import com.petbattle.features.combat.domain.BetaCard
import com.petbattle.features.combat.domain.CampaignBoss
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.BetaRun
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_status.domain.CampaignStart
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** La campaña Beta (BetaCampaign, BetaRun): oleadas, oro de combate, cartas, compras y cambio de mascota. */
class BetaCampaignTest {
    private val skill = PetSkillsCatalog.earthRock
    private val state = CampaignStart.at(GameStateEntity.newGame, 40, 0L) { it.name }

    /** Un luchador de tu equipo con todas las mejoras de [skill] que caben aprendidas. */
    private fun pet(id: String, health: Double = 1000.0): DuelFighter {
        val base = DuelSetup.player(state.pets.first(), state)
        val learned = SkillUpgrades.optionsFor(skill).fold(emptyList<com.petbattle.shared_features.pet_skills.domain.SkillUpgrade>()) { sum, u ->
            if (SkillUpgrades.canUnlock(skill, sum, u)) sum + u else sum
        }
        return base.copy(petId = id, name = id, health = health, passiveSkill = null, autoSkill = skill, manualSkill = null, upgrades = mapOf(skill.id to learned))
    }

    private fun rival(health: Double = 1.0) = pet("x", health).copy(petId = null, upgrades = emptyMap()).let { it.copy(stats = it.stats.copy(damage = 0.0)) }

    private fun game(waves: Int = 3, seed: Int = 1): Pair<DuelGame, BetaRun> {
        val team = listOf(pet("a"), pet("b"))
        val run = BetaRun(team, Random(seed))
        val rivals = List(waves) { listOf(rival()) }
        return DuelGame(team[0], rivals[0][0], Random(seed), reserves = team.drop(1), waves = rivals, beta = run) to run
    }

    /** Deja sin vida a los rivales y avanza hasta la pausa. */
    private fun DuelGame.clearWave() {
        opponents.forEach { it.health = 0.0 }
        update(1e-3)
    }

    @Test
    fun theWavesAreMoreAndWeakerThanInTheCampaignAndTheBossComesLast() {
        for (node in CampaignCatalog.nodes) {
            val waves = BetaCampaign.waves(node, state.pets, 100.0, { it.name }, Random(node.index))
            assertEquals(BetaCampaign.waveCount(node), waves.size)
            val classic = CampaignBoss.stageWaves(node.level, state.pets, 100.0, { it.name }, Random(node.index), waves.size)
            assertTrue(waves.size > (if (node.isBoss) 1 else CampaignBoss.waveCount(node.level)))
            if (node.isBoss) {
                val boss = CampaignBoss.boss(node.level, state.pets, { it.name }, Random(node.index))
                assertEquals(1, waves.last().size)
                assertEquals(boss.species, waves.last().single().species)
                assertTrue(waves.last().single().health < boss.health)
            } else {
                assertTrue(waves.flatten().sumOf { it.health } < classic.flatten().sumOf { it.health } * 0.5)
            }
        }
    }

    @Test
    fun thePetStartsWithoutUpgradesAndEveryHitGivesGold() {
        val (game, run) = game()
        assertTrue(game.player.upgradesOf(skill).isEmpty())
        game.opponent.health = 1e6
        repeat(1200) { game.update(1.0 / 60) }
        assertTrue(game.teamHits > 0)
        assertEquals(game.teamHits * BetaCampaign.GOLD_PER_HIT, run.gold)
    }

    @Test
    fun afterEachWaveTheArenaWaitsForACardAndTheNextWave() {
        val (game, run) = game()
        game.clearWave()
        assertEquals(BetaRun.Phase.Pause, run.phase)
        assertEquals(BetaCampaign.CARD_CHOICES, run.cardChoices.toSet().size)
        run.next() // sin elegir carta, no
        game.update(0.1)
        assertEquals(1, game.wave)
        game.pickCard(run.cardChoices.first())
        assertTrue(run.cardChoices.isEmpty())
        repeat(100) { game.update(0.05) } // espera lo que haga falta
        assertEquals(1, game.wave)
        run.next()
        game.update(0.01)
        assertEquals(2, game.wave)
        assertEquals(BetaRun.Phase.Fighting, run.phase)
        assertTrue(game.opponent.alive)
    }

    @Test
    fun theUpgradesAreBoughtInTheOrderOfTheTreeAndOnlyTheLearnedOnes() {
        val (game, run) = game()
        repeat(200) { run.hit() }
        val learned = run.unlockedBy("a", skill)
        val first = SkillUpgrades.optionsFor(skill).first { SkillUpgrades.canUnlock(skill, emptyList(), it) }
        val later = learned.first { SkillUpgrades.rankOf(skill, it) == 2 }
        assertTrue(run.canBuy("a", skill, first)) // también luchando
        assertFalse(run.canBuy("a", skill, later))
        val before = run.gold
        game.buyUpgrade("a", skill, first)
        assertEquals(listOf(first), game.player.upgradesOf(skill))
        assertEquals(before - BetaCampaign.priceOf(skill, first), run.gold)
        game.buyUpgrade("a", skill, first) // no se compra dos veces
        assertEquals(before - BetaCampaign.priceOf(skill, first), run.gold)
        val foreign = SkillUpgrades.optionsFor(skill).filter { it !in learned }
        assertTrue(foreign.none { run.canBuy("a", skill, it) })
    }

    @Test
    fun theSwitchedPetKeepsItsHealthAndUpgradesAndTheHitsStillCount() {
        val (game, run) = game()
        repeat(50) { run.hit() }
        game.player.hitsLanded = 7
        game.player.health = 400.0
        game.clearWave()
        game.buyUpgrade("b", skill, SkillUpgrades.optionsFor(skill).first { run.isNext("b", skill, it) })
        game.switchTo("b")
        assertEquals("b", game.player.fighter.petId)
        assertEquals(1000.0, game.player.health)
        assertEquals(1, game.player.upgradesOf(skill).size)
        assertEquals(7, game.teamHits)
        assertEquals(400.0, game.team.single { it.fighter.petId == "a" }.health)
        game.switchTo("a")
        assertEquals(400.0, game.player.health)
        assertEquals(7, game.teamHits)
        assertEquals(listOf("a"), game.fought.toList())
    }

    @Test
    fun theFallenPetIsRelievedByTheNextOneAsItWas() {
        val (game, run) = game()
        game.player.health = 400.0
        game.clearWave()
        game.switchTo("b")
        game.pickCard(run.cardChoices.first { it != BetaCard.bandage })
        run.next()
        game.update(0.01)
        game.player.health = 0.0
        game.update(0.01)
        assertEquals("a", game.player.fighter.petId)
        assertEquals(400.0, game.player.health, 1.0)
        assertEquals(setOf("a", "b"), game.fought.toSet())
    }

    @Test
    fun theCardsStrengthenTheWholeTeam() {
        val (game, run) = game()
        val before = game.hitDamage(game.player)
        run.cards += listOf(BetaCard.claws, BetaCard.doubleEdge)
        assertEquals(before * (1 + BetaRun.CLAWS + BetaRun.EDGE_DAMAGE), game.hitDamage(game.player), 1e-9)
        assertTrue(BetaCampaign.cardChoices(listOf(BetaCard.doubleEdge), Random(1)).size == 2)
        assertTrue((1..200).none { BetaCard.doubleEdge in BetaCampaign.cardChoices(listOf(BetaCard.doubleEdge), Random(it)) })
        // Descanso cura también a las que esperan.
        val (other, rest) = game()
        other.player.health = 100.0
        other.clearWave()
        other.switchTo("b")
        rest.cardChoices = listOf(BetaCard.bandage, BetaCard.loot)
        other.pickCard(BetaCard.bandage)
        assertEquals(100.0 + 1000.0 * BetaRun.BANDAGE, other.team.single { it.fighter.petId == "a" }.health, 1.0)
    }

    @Test
    fun theLastWaveEndsTheFightWithoutAPause() {
        val (game, run) = game(waves = 1)
        game.clearWave()
        assertTrue(game.finished)
        assertEquals(BetaRun.Phase.Fighting, run.phase)
    }
}
