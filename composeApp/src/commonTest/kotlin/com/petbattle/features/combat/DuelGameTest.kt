package com.petbattle.features.combat

import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.DuelChainLine
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelParalysis
import com.petbattle.features.combat.presentation.game.DuelShot
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.features.combat.presentation.game.DuelZone
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.AttackSpeedLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.DarkCloneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DrainAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SacredAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShadowZoneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.JudgmentZoneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrostTouchSkill
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DuelGameTest {
    private fun fighter(
        health: Double = 100.0,
        damage: Double = 6.0,
        confidence: Double = 100.0,
        skill: PetSkillEntity = PetSkillsCatalog.earthRock,
    ) = DuelFighter(
        name = "Test", species = PetSpecies.crow, level = 5, skills = listOf(skill),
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
            // Tres distintas de una misma fila de la cuadrícula.
            assertEquals(PetSkillsCatalog.MAX_EQUIPPED, rival.skills.distinct().size)
            assertTrue(PetSkillsCatalog.combatGrid.any { row -> row.containsAll(rival.skills) })
        }
    }

    // --- Habilidades especiales --------------------------------------------------------------

    /** Un rival que no hace daño, para que el duelo no acabe mientras se observa la especial. */
    private fun harmless() = fighter(damage = 0.0)

    @Test
    fun purgatoryIsUniqueLastsItsTimeAndMovesAtHalfTheBirdsSpeed() {
        val rules = PetSkillsCatalog.purgatory.special as PurgatorySkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.purgatory), harmless(), Random(2))
        var seen = 0.0
        var normalSteps = 0
        var steps = 0
        repeat(60 * 40) {
            val before = game.purgatories.firstOrNull()?.let { Triple(it, it.x, it.y) }
            game.update(1.0 / 60)
            assertTrue(game.purgatories.size <= 1, "solo un purgatorio a la vez")
            assertTrue(game.shots.none { it.owner == DuelSide.Player }, "con purgatorio no dispara")
            val p = game.purgatories.firstOrNull() ?: return@repeat
            assertTrue(p.age <= rules.seconds + 1e-9)
            seen = maxOf(seen, p.age)
            if (before != null && before.first === p) {
                steps++
                val moved = hypot(p.x - before.second, p.y - before.third)
                val expected = hypot(game.player.vx, game.player.vy) * rules.speedFactor / 60
                assertTrue(moved <= expected + 1e-6)
                if (abs(moved - expected) < 1e-6) normalSteps++
            }
        }
        assertTrue(seen > rules.seconds - 0.05, "dura sus ${rules.seconds} s (visto: $seen)")
        // Salvo en los rebotes contra el borde, avanza justo a la mitad de la velocidad del pájaro.
        assertTrue(normalSteps > steps * 0.9, "$normalSteps de $steps pasos")
    }

    @Test
    fun frostTouchFreezesLongerWithEachStackAndTheFrozenBirdStaysStill() {
        val rules = PetSkillsCatalog.frostTouch.special as FrostTouchSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.frostTouch), harmless(), Random(4))
        assertEquals(rules.bolts, game.iceBolts.size, "empieza con todos sus virotes")
        val rival = game.opponent
        val healthBefore = rival.health

        // Primer toque: el rival se pone sobre un virote.
        val first = game.iceBolts.first()
        rival.x = first.x
        rival.y = first.y
        game.update(1e-4)
        assertEquals(DuelParalysis.Frozen, rival.paralysis)
        assertEquals(rules.freezeSeconds, rival.paralyzedLeft, 1e-3)
        assertEquals(1, rival.frostStacks)
        assertEquals(healthBefore - DuelBalance.HIT_DAMAGE * DuelBalance.ICE_BOLT_DAMAGE_FACTOR, rival.health, 1e-9)
        assertEquals(rules.bolts - 1, game.iceBolts.size, "el virote se gasta")

        // Congelado no se mueve ni ataca.
        val (x, y, cooldown) = Triple(rival.x, rival.y, rival.cooldown)
        game.update(0.1)
        assertEquals(x, rival.x)
        assertEquals(y, rival.y)
        assertEquals(cooldown, rival.cooldown)

        // Segundo toque: la congelación dura más.
        val second = game.iceBolts.first()
        rival.x = second.x
        rival.y = second.y
        game.update(1e-4)
        assertEquals(rules.freezeSeconds + rules.freezePerStack, rival.paralyzedLeft, 1e-3)
        assertEquals(2, rival.frostStacks)

        // Los virotes gastados vuelven con los ataques siguientes.
        game.run(6.0)
        assertEquals(rules.bolts, game.iceBolts.size)
    }

    @Test
    fun meteorShowerDropsMeteorsAtTripleTheAttackRateWhileActive() {
        val rules = PetSkillsCatalog.meteorShower.special as MeteorShowerSkill
        val player = fighter(skill = PetSkillsCatalog.meteorShower)
        val game = DuelGame(player, harmless(), Random(5))
        while (!game.player.isRaining) game.update(1.0 / 60)
        val seen = HashSet<Any>()
        var t = 0.0
        while (game.player.isRaining) {
            game.meteors.forEach { seen += it }
            game.update(1.0 / 60)
            t += 1.0 / 60
        }
        assertEquals(rules.seconds, t, 0.05)
        val every = player.stats.fireInterval!! * DuelBalance.FIRE_INTERVAL_SCALE / rules.rateMultiplier
        val expected = rules.seconds / every
        assertTrue(abs(seen.size - expected) <= 1.5, "${seen.size} meteoritos, se esperaban ~$expected")
    }

    @Test
    fun chainLightningBouncesThreeTimesLinkingEachNodeWithThePreviousOne() {
        val rules = PetSkillsCatalog.chainLightning.special as ChainLightningSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.chainLightning), harmless(), Random(6))
        while (game.chainBolts.isEmpty()) game.update(1.0 / 60)
        val bolt = game.chainBolts.first()
        val lines = mutableListOf<DuelChainLine>()
        while (bolt in game.chainBolts) {
            val bounces = bolt.bouncesLeft
            game.update(1.0 / 60)
            // Si ha rebotado, su rayo nuevo es el que acaba en su nodo actual.
            if (bolt.bouncesLeft < bounces) lines += game.chainLines.last { it.x2 == bolt.nodeX && it.y2 == bolt.nodeY }
        }
        assertEquals(0, bolt.bouncesLeft, "no se pierde hasta agotar sus rebotes")
        assertEquals(rules.bounces, lines.size)
        // Cada rayo sale del nodo donde acabó el anterior.
        for ((prev, next) in lines.zipWithNext()) {
            assertEquals(prev.x2, next.x1, 1e-9)
            assertEquals(prev.y2, next.y1, 1e-9)
        }
    }

    @Test
    fun aChainLineDamagesAndBrieflyStunsTheRivalOnce() {
        val rules = PetSkillsCatalog.chainLightning.special as ChainLightningSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.chainLightning), harmless(), Random(8))
        val rival = game.opponent
        val before = rival.health
        game.chainLines += DuelChainLine(
            DuelSide.Player, PetSkillsCatalog.chainLightning, rival.x - 200, rival.y, rival.x + 200, rival.y, rules.lineSeconds,
        )
        game.update(1e-4)
        assertEquals(DuelParalysis.Shocked, rival.paralysis)
        assertEquals(before - DuelBalance.HIT_DAMAGE * DuelBalance.CHAIN_LINE_DAMAGE_FACTOR, rival.health, 1e-9)
        game.update(1e-4)
        assertEquals(before - DuelBalance.HIT_DAMAGE * DuelBalance.CHAIN_LINE_DAMAGE_FACTOR, rival.health, 1e-9, "un rayo golpea una vez")
        game.update(rules.stunSeconds)
        assertNull(rival.paralysis)
    }

    // --- Oscuridad y luz ------------------------------------------------------------------

    /** Le pone al rival justo encima un disparo de [skill] del jugador. */
    private fun DuelGame.shootRival(skill: PetSkillEntity) {
        shots += DuelShot(DuelSide.Player, skill, opponent.x, opponent.y, 1.0, 0.0)
        update(1e-4)
    }

    @Test
    fun darknessShotsLowerTheRivalsConfidenceForGoodAndItStacks() {
        val points = (PetSkillsCatalog.darkOrb.effect as ConfidenceLossEffect).points
        val game = DuelGame(fighter(skill = PetSkillsCatalog.darkOrb), harmless(), Random(1))
        val start = game.opponent.confidence
        game.shootRival(PetSkillsCatalog.darkOrb)
        game.shootRival(PetSkillsCatalog.nightmare)
        assertEquals(start - 2 * points, game.opponent.confidence, 1e-9)
        assertTrue(game.opponent.hitChance < 1.0)
        game.update(5.0 / 60)
        assertEquals(start - 2 * points, game.opponent.confidence, 1e-9, "no se recupera")
    }

    @Test
    fun lightShotsLowerTheRivalsAttackSpeedForGoodAndItStacks() {
        val fraction = (PetSkillsCatalog.flash.effect as AttackSpeedLossEffect).fraction
        // Sin daño, para que el rival no muera antes de llegar a la mínima.
        val game = DuelGame(fighter(skill = PetSkillsCatalog.flash, damage = 0.0), harmless(), Random(1))
        val interval = game.opponent.attackInterval!!
        game.shootRival(PetSkillsCatalog.flash)
        game.shootRival(PetSkillsCatalog.lightSpear)
        assertEquals(1 - 2 * fraction, game.opponent.attackSpeedFactor, 1e-9)
        assertEquals(interval / (1 - 2 * fraction), game.opponent.attackInterval!!, 1e-9)
        // Nunca baja de la mínima.
        repeat(100) { game.shootRival(PetSkillsCatalog.flash) }
        assertEquals(DuelBalance.MIN_ATTACK_SPEED_FACTOR, game.opponent.attackSpeedFactor, 1e-9)
    }

    @Test
    fun drainStealsConfidenceAndWhatDoesNotFitBecomesPermanentDamage() {
        val rules = PetSkillsCatalog.drain.special as DrainAuraSkill
        // Con la confianza a 60, lo robado le sube la suya.
        val game = DuelGame(fighter(skill = PetSkillsCatalog.drain, confidence = 60.0), harmless(), Random(2))
        game.opponent.x = game.player.x
        game.opponent.y = game.player.y
        game.update(1e-4)
        assertEquals(100.0 - rules.confidenceSteal, game.opponent.confidence, 1e-9)
        assertEquals(60.0 + rules.confidenceSteal, game.player.confidence, 1e-9)
        assertEquals(0.0, game.player.bonusDamage)
        // El halo es su ataque: no dispara.
        repeat(60 * 3) {
            game.update(1.0 / 60)
            assertTrue(game.shots.none { it.owner == DuelSide.Player })
        }

        // Con la confianza al 100 %, todo lo robado es daño extra para siempre.
        val full = DuelGame(fighter(skill = PetSkillsCatalog.drain), harmless(), Random(2))
        full.opponent.x = full.player.x
        full.opponent.y = full.player.y
        full.update(1e-4)
        assertEquals(100.0, full.player.confidence, 1e-9)
        assertEquals(rules.confidenceSteal * rules.damagePerExtraPoint, full.player.bonusDamage, 1e-9)
        // No vuelve a golpear hasta el siguiente intervalo de ataque.
        val confidence = full.opponent.confidence
        full.update(1e-4)
        assertEquals(confidence, full.opponent.confidence)
    }

    @Test
    fun sacredAuraStealsAttackSpeedAndWhatDoesNotFitHeals() {
        val rules = PetSkillsCatalog.sacredAura.special as SacredAuraSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.sacredAura), harmless(), Random(2))
        game.player.health = 50.0
        game.opponent.x = game.player.x
        game.opponent.y = game.player.y
        game.update(1e-4)
        assertEquals(1 - rules.attackSpeedSteal, game.opponent.attackSpeedFactor, 1e-9)
        // Ya iba a su velocidad máxima: lo robado le cura.
        assertEquals(1.0, game.player.attackSpeedFactor, 1e-9)
        assertEquals(50.0 + rules.attackSpeedSteal * 100 * rules.healPerExtraPercent, game.player.health, 1e-9)
    }

    @Test
    fun zonesLowerConfidenceOrAttackSpeedWhileTheRivalIsInside() {
        val shadows = PetSkillsCatalog.shadows.special as ShadowZoneSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.shadows), harmless(), Random(3))
        val rival = game.opponent
        rival.paralyzedLeft = 10.0 // quieto dentro de la zona
        game.zones += DuelZone(DuelSide.Player, PetSkillsCatalog.shadows, rival.x, rival.y, shadows.seconds)
        repeat(60) { game.update(1.0 / 60) }
        assertTrue(abs(100.0 - shadows.confidencePerSecond - rival.confidence) < 0.5, "confianza ${rival.confidence}")
        assertTrue(rival.health < 100.0)

        val judgment = PetSkillsCatalog.judgment.special as JudgmentZoneSkill
        val light = DuelGame(fighter(skill = PetSkillsCatalog.judgment), harmless(), Random(3))
        light.opponent.paralyzedLeft = 10.0
        light.zones += DuelZone(DuelSide.Player, PetSkillsCatalog.judgment, light.opponent.x, light.opponent.y, judgment.seconds)
        repeat(60) { light.update(1.0 / 60) }
        assertTrue(abs(1 - judgment.attackSpeedPerSecond - light.opponent.attackSpeedFactor) < 0.01)
    }

    @Test
    fun theDarkCloneIsUniqueLastsAtMostItsTimeAndVanishesWhenItHits() {
        val rules = PetSkillsCatalog.darkClone.special as DarkCloneSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.darkClone), harmless(), Random(4))
        // El rival, paralizado en una esquina, para que la copia no le toque.
        game.opponent.paralyzedLeft = 1e9
        game.opponent.x = game.width - 1
        game.opponent.y = game.height - 1
        var oldest = 0.0
        repeat(60 * 40) {
            game.update(1.0 / 60)
            assertTrue(game.clones.size <= 1)
            game.clones.firstOrNull()?.let { oldest = maxOf(oldest, it.age) }
        }
        assertTrue(oldest <= rules.seconds + 1e-9 && oldest > rules.seconds - 0.05, "dura $oldest s")

        // Al tocar al rival: daño, roba confianza y desaparece.
        while (game.clones.isEmpty()) game.update(1.0 / 60)
        val clone = game.clones.first()
        game.opponent.x = clone.x
        game.opponent.y = clone.y
        val health = game.opponent.health
        game.update(1e-4)
        assertTrue(game.clones.isEmpty())
        assertTrue(game.opponent.health < health)
        assertEquals(100.0 - rules.confidenceSteal, game.opponent.confidence, 1e-9)
    }

    @Test
    fun thePrismReflectsUpToItsLimitOfShotsAndThenFalls() {
        val rules = PetSkillsCatalog.prism.special as PrismSkill
        val game = DuelGame(harmless(), fighter(skill = PetSkillsCatalog.prism), Random(5))
        while (!game.opponent.hasPrism) game.update(1.0 / 60)
        repeat(rules.reflections) {
            game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.stone, game.opponent.x - 10, game.opponent.y, 1.0, 0.0)
            game.update(1e-4)
            assertTrue(game.shots.any { it.owner == DuelSide.Opponent && it.skill == PetSkillsCatalog.stone }, "devuelto")
            game.shots.clear()
        }
        assertTrue(!game.opponent.hasPrism, "tras ${rules.reflections} devoluciones cae")
        val health = game.opponent.health
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.stone, game.opponent.x, game.opponent.y, 1.0, 0.0)
        game.update(1e-4)
        assertTrue(game.opponent.health <= health)
    }

    @Test
    fun aFighterAttacksWithItsSkillsInTurn() {
        val skills = listOf(PetSkillsCatalog.fireball, PetSkillsCatalog.heatLaser, PetSkillsCatalog.torch)
        val game = DuelGame(fighter().copy(skills = skills), harmless(), Random(9))
        val fired = mutableListOf<PetSkillEntity>()
        repeat(60 * 8) {
            val before = game.shots.toSet()
            game.update(1.0 / 60)
            game.shots.filter { it.owner == DuelSide.Player && it !in before }.forEach { fired += it.skill }
        }
        assertTrue(fired.size >= 6, "${fired.size} disparos")
        fired.forEachIndexed { i, skill -> assertEquals(skills[i % 3], skill, "disparo $i") }
    }

    @Test
    fun duelsWithEveryCombatSkillEndWithAWinner() {
        for (skill in PetSkillsCatalog.combatSkills) {
            val game = DuelGame(fighter(skill = skill), fighter(skill = PetSkillsCatalog.combatGrid[0][0]), Random(11))
            game.run(900.0)
            assertNotNull(game.winner, skill.id)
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
