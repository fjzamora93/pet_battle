package com.petbattle.features.combat

import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DuelGameTest {
    private fun fighter(health: Double = 100.0, damage: Double = 6.0, confidence: Double = 100.0) = DuelFighter(
        name = "Test", species = PetSpecies.crow, level = 5, skill = PetSkillsCatalog.earthRock,
        element = PetElement.earth,
        stats = PetCombatStats(
            damage = damage, maxDamage = 6.0, attacksPerSecond = 1.4, maxAttacksPerSecond = 1.4,
            confidence = confidence,
        ),
        health = health,
    )

    private fun DuelGame.run(seconds: Double) {
        var t = 0.0
        while (t < seconds && !finished) {
            update(1.0 / 60)
            t += 1.0 / 60
        }
    }

    @Test
    fun birdsStayInsideTheArenaAndKeepTheirSpeedInRange() {
        val game = DuelGame(fighter(), fighter(), Random(1))
        repeat(60 * 20) {
            game.update(1.0 / 60)
            for (f in game.flyers) {
                assertTrue(f.x in 0.0..game.width && f.y in 0.0..game.height)
                val speed = hypot(f.vx, f.vy)
                assertTrue(speed in DuelBalance.MIN_SPEED - 1e-6..DuelBalance.MAX_SPEED + 1e-6, "velocidad $speed")
            }
        }
    }

    @Test
    fun theDuelEndsWithAWinnerAndTheLoserWithoutHealth() {
        val game = DuelGame(fighter(), fighter(), Random(7))
        game.run(600.0)
        val winner = assertNotNull(game.winner)
        val loser = if (winner == DuelSide.Player) game.opponent else game.player
        assertEquals(0.0, loser.health)
        assertTrue(game.shots.isEmpty())
    }

    @Test
    fun aPlayerWithoutSatisfactionLosesAtOnce() {
        val game = DuelGame(fighter(health = 0.0), fighter(), Random(3))
        game.update(1.0 / 60)
        assertEquals(DuelSide.Opponent, game.winner)
    }

    @Test
    fun aHitTakesDamageScaledByTheAttackersCurrentDamage() {
        val game = DuelGame(fighter(), fighter(), Random(3))
        assertEquals(DuelBalance.HIT_DAMAGE, game.hitDamage(fighter(damage = 6.0)), 1e-9)
        assertEquals(DuelBalance.HIT_DAMAGE / 2, game.hitDamage(fighter(damage = 3.0)), 1e-9)
    }

    @Test
    fun theRivalHasTheSameLevelAndEverythingAtMax() {
        val pet = PetEntity.newborn("Yo", PetSpecies.kestrel, now = 0L).let {
            it.copy(
                progression = it.progression.copy(level = 4),
                needs = it.needs.copy(satiety = 10.0, energy = 10.0, happiness = 10.0),
            )
        }
        repeat(20) { seed ->
            val rival = DuelSetup.opponent(pet, nameOf = { it.name }, random = Random(seed))
            assertEquals(4, rival.level)
            assertEquals(DuelBalance.MAX_HEALTH, rival.health)
            assertEquals(rival.stats.maxDamage, rival.stats.damage, 1e-9)
            assertEquals(PetNeedsBalance.MAX_STAT, rival.stats.confidence, 1e-9)
            assertTrue(rival.species in DuelSetup.opponentSpecies && rival.species != PetSpecies.chick)
            assertTrue(rival.skill in PetSkillsCatalog.combatSkills)
        }
    }

    @Test
    fun birdsAreDrawnAtTheirSheetResolutionUpToAMaximum() {
        // Pantalla de 1080 px de alto: 1,2 px por unidad -> 176 px de hoja = 146,7 unidades.
        assertEquals(176 / 1.2, DuelGame.birdSizeFor(1.2, 176), 1e-9)
        // Pantalla pequeña (360 px): a 1:1 serían 440 unidades; se queda en el máximo.
        assertEquals(DuelBalance.MAX_BIRD_SIZE, DuelGame.birdSizeFor(0.4, 176), 1e-9)
    }
}
