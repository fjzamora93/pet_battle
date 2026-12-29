package com.petbattle.features.combat

import com.petbattle.features.combat.presentation.game.DuelBurn
import com.petbattle.shared_features.pet_skills.domain.entities.FangsConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShadowTendrilsSkill
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelLoadout
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.DuelChainBolt
import com.petbattle.features.combat.presentation.game.DuelChainLine
import com.petbattle.features.combat.presentation.game.DuelDarkBird
import com.petbattle.features.combat.presentation.game.DuelEffect
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelMeteor
import com.petbattle.features.combat.presentation.game.DuelParalysis
import com.petbattle.features.combat.presentation.game.DuelCone
import com.petbattle.features.combat.presentation.game.DuelShot
import com.petbattle.features.combat.presentation.game.ShortPath
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.features.combat.presentation.game.DuelBlast
import com.petbattle.features.combat.presentation.game.DuelZone
import com.petbattle.features.combat.presentation.game.DuelFlyer
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.entities.FrontConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PelletConeSkill
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_status.domain.entities.CombatControls
import com.petbattle.shared_features.pet_status.domain.entities.CombatMode
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BindAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SpectralArmySkill
import com.petbattle.shared_features.pet_skills.domain.entities.VeilSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrostTouchSkill
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_skills.domain.entities.TornadoSkill
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import kotlin.random.Random
import com.petbattle.shared_features.pet_skills.domain.entities.LightBeamSkill
import com.petbattle.shared_features.pet_skills.domain.entities.IceNeedleSkill
import kotlin.test.assertFalse
import com.petbattle.shared_features.pet_skills.domain.entities.CharmSkill
import com.petbattle.shared_features.pet_skills.domain.entities.TrailWaveSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShrinkingRockSkill
import com.petbattle.shared_features.pet_skills.domain.entities.LingerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SandSkill
import com.petbattle.shared_features.pet_skills.domain.entities.GaleSkill
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.math.cos
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.ZoneKind
import com.petbattle.features.combat.presentation.game.DecoyRun
import com.petbattle.features.decoy.domain.DecoyCard
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.DecoySpec
import kotlin.test.Test
import com.petbattle.shared_features.pet_skills.domain.entities.HeatLaserSkill
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class DuelGameTest {
    private fun fighter(
        health: Double = 100.0,
        damage: Double = 6.0,
        confidence: Double = 100.0,
        skill: PetSkillEntity = PetSkillsCatalog.earthRock,
        manual: PetSkillEntity? = null,
        passive: PetSkillEntity? = null,
    ) = DuelFighter(
        // [skill] va como automática aunque sea de otra columna: así se prueba su lógica sola. Si
        // es una pasiva (un halo), va en el hueco pasivo y se queda sin automática.
        name = "Test", species = PetSpecies.crow, level = 5,
        autoSkill = skill.takeIf { !PetSkillsCatalog.isPassive(it) }, manualSkill = manual,
        passiveSkill = skill.takeIf { PetSkillsCatalog.isPassive(it) } ?: passive,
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
        // Sin tierra: dos de tierra se blindan (80 % de resistencia) y pueden llegar al límite de tiempo.
        val skill = PetSkillsCatalog.electricBolt
        val game = DuelGame(fighter(skill = skill), fighter(skill = skill), Random(7))
        game.run(600.0)
        val winner = assertNotNull(game.winner)
        val loser = if (winner == DuelSide.Player) game.opponent else game.player
        assertEquals(0.0, loser.health)
        assertTrue(game.shots.isEmpty())
    }

    @Test
    fun theSummaryCountsTheDamageHitsAttacksAndKnockouts() {
        val skill = PetSkillsCatalog.electricBolt
        val game = DuelGame(fighter(skill = skill), fighter(skill = skill), Random(7))
        game.run(600.0)
        val winner = assertNotNull(game.winner)
        val won = game.statsOf(winner)
        // El ganador le ha quitado toda la vida al que pierde (100) y lo ha derribado.
        assertEquals(100.0, won.damageDealt, 1e-6)
        assertEquals(1, won.knockouts)
        for (side in DuelSide.entries) {
            val stats = game.statsOf(side)
            assertTrue(stats.attacks > 0 && stats.hits in 0..stats.attacks, "$side: ${stats.attacks} ataques, ${stats.hits} golpes")
        }
        assertTrue(game.totalFightSeconds > 0.0)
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
    fun noFrenzyDuringTheGrace() {
        val game = DuelGame(fighter(health = 10_000.0), fighter(health = 10_000.0), Random(5))
        game.run(DuelBalance.FRENZY_GRACE_SECONDS - 1.0 / 60)
        assertEquals(1.0, game.player.frenzy, 1e-9)
        assertEquals(1.0, game.opponent.frenzy, 1e-9)
        assertEquals(game.hitDamage(game.opponent), game.hitDamage(game.player), 1e-9)
    }

    @Test
    fun afterTheGraceTheFrenzyMultipliesTheDamage() {
        val game = DuelGame(fighter(health = 10_000.0), fighter(health = 10_000.0), Random(6))
        // Pasada la gracia, lo que tarda en sumar ×1 más: ×2 de daño.
        game.run(DuelBalance.FRENZY_GRACE_SECONDS + 1.0 / DuelBalance.FRENZY_PER_SECOND)
        assertEquals(2.0, game.player.frenzy, 0.01)
        assertEquals(DuelBalance.HIT_DAMAGE * 2, game.hitDamage(game.player), 0.05)
        assertEquals(0.0, game.graceLeft, 1e-9)
        assertEquals(game.player.frenzy, game.arenaFrenzy, 0.01)
    }

    @Test
    fun theNextPetOfTheTeamKeepsTheFrenzyOfTheOneThatFell() {
        // La que lucha tiene poca vida y el rival mucha: cae en pleno frenesí y sale la siguiente.
        val game = DuelGame(
            fighter(health = 1.0, confidence = 0.0), fighter(health = 10_000.0), Random(7),
            reserves = listOf(fighter(health = 10_000.0).copy(name = "Reserva")),
        )
        game.player.health = 10_000.0
        game.run(DuelBalance.FRENZY_GRACE_SECONDS + 5.0)
        val frenzy = game.player.frenzy
        assertTrue(frenzy > 1.0)
        game.player.health = 0.0
        game.run(1.0 / 60)
        assertEquals("Reserva", game.player.fighter.name)
        assertTrue(game.player.frenzy >= frenzy, "sale con el frenesí de la que ha caído (${game.player.frenzy})")
    }

    @Test
    fun theSpeedUpgradeOfTheLongShotsMakesThemFaster() {
        val sand = PetSkillsCatalog.combatSkills.first { it.range == SkillRange.long && it.special is SandSkill }
        fun speed(tree: List<SkillUpgrade>): Double {
            val game = DuelGame(fighter(skill = sand).copy(upgrades = mapOf(sand.id to tree)), harmless(), Random(1))
            game.opponent.x = -10_000.0
            game.opponent.paralyzedLeft = 1e9
            while (game.shots.none { it.owner == DuelSide.Player }) game.update(1.0 / 60)
            return game.shots.first { it.owner == DuelSide.Player }.let { hypot(it.vx, it.vy) }
        }
        assertEquals(1.2, speed(listOf(SkillUpgrade.burst, SkillUpgrade.projectileSpeed)) / speed(emptyList()), 1e-9)
    }

    @Test
    fun theBounceUpgradeBouncesOffTheEdgeOnce() {
        val game = DuelGame(fighter().copy(upgrades = mapOf(PetSkillsCatalog.earthRock.id to listOf(SkillUpgrade.burst, SkillUpgrade.bounce))), harmless(), Random(1))
        game.opponent.x = -10_000.0
        game.opponent.paralyzedLeft = 1e9
        while (game.shots.none { it.owner == DuelSide.Player }) game.update(1.0 / 60)
        val shot = game.shots.first { it.owner == DuelSide.Player }
        assertEquals(1, shot.bouncesLeft)
        // Llega al borde y rebota en vez de perderse.
        while (shot.bouncesLeft > 0 && shot in game.shots) game.update(1.0 / 60)
        assertTrue(shot in game.shots, "rebota")
    }

    /** Un duelo contra [count] rivales quietos y lejos, sin que nadie ataque solo, con [upgrades] en [skill]. */
    private fun crowd(count: Int, skill: PetSkillEntity, upgrades: List<SkillUpgrade>, seed: Int = 1): DuelGame {
        val wave = List(count) { fighter(health = 1000.0, damage = 0.0).copy(autoSkill = null) }
        val game = DuelGame(fighter(skill = skill).copy(upgrades = mapOf(skill.id to upgrades)), wave.first(), Random(seed), waves = listOf(wave))
        game.player.cooldown = 1e9
        game.player.paralyzedLeft = 1e9
        for (o in game.opponents) {
            o.cooldown = 1e9
            o.paralyzedLeft = 1e9
        }
        return game
    }

    /** Lanza [skill] en línea recta desde ([x], [y]) hacia la derecha. */
    private fun DuelGame.shootRight(skill: PetSkillEntity, x: Double, y: Double) =
        DuelShot(DuelSide.Player, skill, x, y, DuelBalance.SHOT_SPEED, 0.0).also { shots += it }

    private fun DuelFlyer.put(x: Double, y: Double) {
        this.x = x
        this.y = y
        vx = 0.0
        vy = 0.0
    }

    /** Golpes que ha recibido cada rival (por la vida que le falta). */
    private fun DuelGame.hitsTaken(): List<Int> = opponents.map { kotlin.math.round((1000.0 - it.health) / hitDamage(player)).toInt() }

    @Test
    fun theBurstHitsTheOtherEnemiesNearbyAndTheStruckOneOnlyOnce() {
        for (skill in listOf(PetSkillsCatalog.earthRock, PetSkillsCatalog.iceNeedle, PetSkillsCatalog.tide)) {
            for (upgraded in listOf(false, true)) {
                val game = crowd(3, skill, if (upgraded) listOf(SkillUpgrade.burst) else emptyList())
                val (struck, near, far) = game.opponents
                struck.put(game.width / 2, game.height / 2)
                near.put(struck.x, struck.y + game.birdSize * 1.2)
                far.put(struck.x, struck.y - game.birdSize * 2.5)
                val shot = game.shootRight(skill, struck.x - game.birdSize * 1.2, struck.y)
                var steps = 0
                while (shot in game.shots && steps++ < 120) game.update(1.0 / 60)
                assertEquals(listOf(1, if (upgraded) 1 else 0, 0), game.hitsTaken(), "${skill.id}, estallido: $upgraded")
            }
        }
    }

    @Test
    fun theBurstAlsoWorksWithTheRayAndTheRainbowBeam() {
        val mega = PetSkillsCatalog.megaspark
        val beam = PetSkillsCatalog.combatSkills.first { it.special is LightBeamSkill }
        for (skill in listOf(mega, beam)) {
            val game = crowd(2, skill, listOf(SkillUpgrade.burst))
            val (struck, near) = game.opponents
            game.player.put(game.width * 0.9, game.height * 0.9)
            struck.put(game.width / 2, game.height / 2)
            near.put(struck.x, struck.y + game.birdSize * 1.2)
            val shot = DuelShot(
                DuelSide.Player, skill, struck.x - game.birdSize, struck.y, DuelBalance.SHOT_SPEED, 0.0, ray = skill == mega, beam = skill == beam,
            )
            shot.straight = true
            game.shots += shot
            repeat(20) { game.update(1.0 / 60) }
            assertTrue(near.health < 1000.0 && struck.health < 1000.0, skill.id)
        }
    }

    @Test
    fun aPiercingShotGoesOnAndHitsAgainHalfOfTheTimesOrAlwaysWithTheSecondOne() {
        val rock = PetSkillsCatalog.earthRock
        /** Golpes a cada uno de dos rivales en fila, en [seed]. */
        fun hits(tree: List<SkillUpgrade>, seed: Int): List<Int> {
            val game = crowd(2, rock, tree, seed)
            val (first, second) = game.opponents
            first.put(game.width * 0.4, game.height / 2)
            second.put(game.width * 0.4 + game.birdSize * 4, game.height / 2)
            val shot = game.shootRight(rock, first.x - game.birdSize * 1.5, first.y)
            assertFalse(shot.ghost)
            var steps = 0
            while (game.hitsTaken()[0] == 0 && steps++ < 120) game.update(1.0 / 60)
            // Tras el primer golpe sigue volando; semitransparente solo si puede fallar el siguiente.
            assertEquals(SkillUpgrade.pierce in tree, shot in game.shots)
            assertEquals(SkillUpgrade.pierce in tree && SkillUpgrade.pierce2 !in tree, shot.ghost)
            steps = 0
            while (shot in game.shots && steps++ < 600) game.update(1.0 / 60)
            return game.hitsTaken()
        }
        assertEquals(listOf(1, 0), hits(listOf(SkillUpgrade.burst), 1))
        val half = List(60) { hits(listOf(SkillUpgrade.burst, SkillUpgrade.pierce), it) }
        assertTrue(half.all { it[0] == 1 }, "al primero, una sola vez")
        assertTrue(half.count { it[1] == 1 } in 18..42, "la mitad: ${half.count { it[1] == 1 }} de 60")
        val always = List(10) { hits(listOf(SkillUpgrade.burst, SkillUpgrade.pierce, SkillUpgrade.pierce2), it) }
        assertTrue(always.all { it == listOf(1, 1) })
    }

    @Test
    fun theSplitSendsTwoShotsAtRightAnglesFromTheBackOfTheTarget() {
        val tree = listOf(SkillUpgrade.burst, SkillUpgrade.pierce, SkillUpgrade.split)
        for (skill in listOf(PetSkillsCatalog.earthRock, PetSkillsCatalog.tide)) {
            val game = crowd(1, skill, tree)
            val target = game.opponent
            target.put(game.width * 0.5, game.height / 2)
            val shot = if (skill.range == SkillRange.basic) game.shootRight(skill, target.x - game.birdSize, target.y) else {
                // La estela (con su propio recorrido), lanzada por tu pájaro.
                game.player.put(target.x - game.birdSize * 1.5, target.y)
                game.player.paralyzedLeft = 0.0
                game.player.cooldown = 0.0
                game.update(1.0 / 60)
                game.player.cooldown = 1e9
                game.shots.single()
            }
            var steps = 0
            while (game.shots.none { it !== shot } && steps++ < 120) game.update(1.0 / 60)
            val halves = game.shots.filter { it !== shot }
            assertEquals(2, halves.size, skill.id)
            assertEquals(0.0, halves[0].vx * halves[1].vx + halves[0].vy * halves[1].vy, 1e-6, "a 90° uno de otro")
            for (h in halves) {
                assertTrue(h.x > target.x && h.vx > 0.0, "por la espalda")
                assertTrue(h.ghost && h.canHit)
                assertEquals(1.0, h.skill.power)
                assertEquals(shot.sizeFactor, h.sizeFactor, 1e-9)
            }
            // Al que ya ha golpeado no le vuelven a dar al salir, ni se dividen otra vez.
            steps = 0
            while (game.shots.isNotEmpty() && steps++ < 600) {
                game.update(1.0 / 60)
                assertTrue(game.shots.count { it !== shot } <= 2)
            }
            assertTrue(game.shots.isEmpty(), "${skill.id}: se acaban")
            assertEquals(listOf(1), game.hitsTaken(), skill.id)
        }
    }

    @Test
    fun aPiercingBoomerangGoesOnAndCanHitAgainOnItsWayBack() {
        val boomerang = PetSkillsCatalog.combatSkills.first { it.special is com.petbattle.shared_features.pet_skills.domain.entities.BoomerangSkill }
        fun hits(tree: List<SkillUpgrade>): Int {
            val game = crowd(1, boomerang, tree)
            val target = game.opponent
            game.player.put(game.width * 0.3, game.height / 2)
            target.put(game.player.x + game.birdSize * 1.6, game.height / 2)
            game.player.paralyzedLeft = 0.0
            game.player.cooldown = 0.0
            game.update(1.0 / 60)
            game.player.cooldown = 1e9
            var steps = 0
            while (game.shots.isNotEmpty() && steps++ < 900) {
                // Nadie se mueve (el aire lo empuja a uno y a otro).
                game.player.put(game.width * 0.3, game.height / 2)
                target.put(game.player.x + game.birdSize * 1.6, game.height / 2)
                game.update(1.0 / 60)
            }
            return game.hitsTaken().single()
        }
        assertEquals(1, hits(listOf(SkillUpgrade.burst)))
        assertEquals(2, hits(listOf(SkillUpgrade.burst, SkillUpgrade.pierce, SkillUpgrade.pierce2)))
    }

    @Test
    fun theForkSplitsTheShotAtTheEdgeIntoHalvesThatCanSplitAgain() {
        // Activa 3 (Arenal): Rebote, Bifurcación y Bifurcación II.
        val sand = PetSkillsCatalog.combatSkills.first { it.range == SkillRange.long && it.special is SandSkill }
        val tree = listOf(SkillUpgrade.burst, SkillUpgrade.longBounce, SkillUpgrade.fork, SkillUpgrade.fork2)
        val game = upgradedGame(mapOf(sand.id to tree))
        game.opponent.x = -10_000.0
        game.opponent.paralyzedLeft = 1e9
        val shot = DuelShot(DuelSide.Player, sand, game.width - 5.0, game.height / 2, 600.0, 0.0, sizeFactor = 1.0, bouncesLeft = 1)
        game.shots += shot
        game.update(1.0 / 60)
        // Al tocar el borde se divide en dos, rebotados, a la mitad de daño y de tamaño, con su rebote.
        assertTrue(shot !in game.shots)
        val halves = game.shots.filter { it.owner == DuelSide.Player }
        assertEquals(2, halves.size)
        for (h in halves) {
            assertTrue(h.vx < 0.0, "rebotado")
            assertEquals(0.5, h.skill.power, 1e-9)
            assertEquals(0.5, h.sizeFactor, 1e-9)
            assertEquals(1, h.bouncesLeft)
            assertEquals(1, h.forkDepth)
        }
        assertTrue(halves[0].vy * halves[1].vy < 0.0, "se abren a cada lado")
        // En el siguiente borde, cada mitad vuelve a dividirse: cuatro cuartos.
        var steps = 0
        while (game.shots.none { it.forkDepth == 2 } && steps++ < 600) game.update(1.0 / 60)
        val quarters = game.shots.filter { it.forkDepth == 2 }
        assertTrue(quarters.isNotEmpty())
        for (q in quarters) {
            assertEquals(0.25, q.skill.power, 1e-9)
            assertEquals(0.5, q.sizeFactor, 1e-9, "ya no pierde más tamaño")
        }
        // Sin Bifurcación, solo rebota.
        val plain = upgradedGame(mapOf(sand.id to listOf(SkillUpgrade.burst, SkillUpgrade.longBounce)))
        plain.opponent.x = -10_000.0
        val single = DuelShot(DuelSide.Player, sand, plain.width - 5.0, plain.height / 2, 600.0, 0.0, bouncesLeft = 1)
        plain.shots += single
        plain.update(1.0 / 60)
        assertEquals(listOf(single), plain.shots.filter { it.owner == DuelSide.Player })
    }

    @Test
    fun twoForkedShotsThatCrossMergeIntoTheNewestOne() {
        val sand = PetSkillsCatalog.combatSkills.first { it.range == SkillRange.long && it.special is SandSkill }
        val tree = listOf(SkillUpgrade.burst, SkillUpgrade.longBounce, SkillUpgrade.fork, SkillUpgrade.fork2)
        /** Dos cuartos que se cruzan en mitad de la pantalla: el que sube se lanzó en [up] y el que baja, en [down]. */
        fun cross(up: Double, down: Double, upgrades: List<SkillUpgrade> = tree, seed: Int = 1): List<DuelShot> {
            val game = DuelGame(fighter(damage = 6.0).copy(upgrades = mapOf(sand.id to upgrades)), harmless(), Random(seed))
            game.player.cooldown = 1e9
            game.opponent.x = -10_000.0
            game.opponent.paralyzedLeft = 1e9
            val x = game.width / 2
            val y = game.height / 2
            fun quarter(vy: Double, launched: Double) = DuelShot(DuelSide.Player, sand.replica(0.25), x - 200.0, y - vy / 2, 400.0, vy, sizeFactor = 0.5, canHit = false)
                .also { it.forkDepth = 2; it.launchedAt = launched; it.fullSize = 1.0 }
            game.shots += quarter(-300.0, up)
            game.shots += quarter(300.0, down)
            repeat(40) { game.update(1.0 / 60) }
            return game.shots.filter { it.owner == DuelSide.Player }
        }
        val merged = cross(up = 1.0, down = 2.0).single()
        assertEquals(0.5, merged.skill.power, 1e-9)
        assertEquals(1.0, merged.sizeFactor, 1e-9)
        assertTrue(merged.vy > 0.0, "sigue al último que se lanzó")
        assertTrue(cross(up = 2.0, down = 1.0).single().vy < 0.0)
        // Del mismo lanzamiento: el camino de uno de los dos, al azar.
        assertEquals(setOf(true, false), (1..20).map { cross(1.0, 1.0, seed = it).single().vy > 0.0 }.toSet())
        // Sin Bifurcación II, se cruzan sin más.
        assertEquals(2, cross(1.0, 2.0, tree - SkillUpgrade.fork2).size)
    }

    /** Un tiro de [skill] (activa 2) por su recorrido, desde ([x], [y]) hacia la derecha. */
    private fun DuelGame.shortShot(skill: PetSkillEntity, x: Double, y: Double, bounces: Int): DuelShot {
        val speed = DuelBalance.projectileSpeedOf(SkillRange.short)
        return DuelShot(DuelSide.Player, skill, x, y, speed, 0.0, bouncesLeft = bounces).also {
            it.path = ShortPath(x, y, 0.0, birdSize * DuelBalance.SHORT_RANGE_FRACTION, speed)
            shots += it
        }
    }

    @Test
    fun theExtendedBounceReachesTheOtherEdgeOfTheScreen() {
        val bounce = listOf(SkillUpgrade.burst, SkillUpgrade.bounce)
        for (skill in PetSkillsCatalog.combatSkills.filter { it.range == SkillRange.short }) {
            /** Hasta dónde vuelve, hacia la izquierda, un tiro que rebota en el borde derecho. */
            fun back(upgrades: List<SkillUpgrade>): Double {
                val game = upgradedGame(mapOf(skill.id to upgrades))
                game.opponent.y = -10_000.0
                game.opponent.paralyzedLeft = 1e9
                game.player.paralyzedLeft = 1e9
                val shot = game.shortShot(skill, game.width - 60.0, game.height / 2, bounces = 1)
                var least = game.width
                var steps = 0
                while (shot in game.shots && shot.path!!.phase == ShortPath.Phase.Out && steps++ < 600) {
                    game.update(1.0 / 60)
                    least = minOf(least, shot.x)
                }
                assertTrue(steps < 600, "${skill.id}: acaba")
                return least / game.width
            }
            assertTrue(back(bounce) > 0.5, "${skill.id}: sin la mejora, se queda en su alcance")
            assertTrue(back(bounce + SkillUpgrade.bounceFar) < 0.05, "${skill.id}: con ella, llega al otro lado")
        }
    }

    @Test
    fun precisionAimsAgainHalfWayAndAfterTheBounce() {
        val tree = listOf(SkillUpgrade.burst, SkillUpgrade.bounce, SkillUpgrade.precision)
        for (skill in PetSkillsCatalog.combatSkills.filter { it.range == SkillRange.short }) {
            /** Si golpea a un rival que se ha apartado de la línea del tiro. */
            fun hits(aims: Boolean): Boolean {
                val game = upgradedGame(mapOf(skill.id to tree))
                val bird = game.birdSize
                val y = game.height * 0.35
                game.player.paralyzedLeft = 1e9
                game.player.x = 100.0
                game.player.y = game.height - 60.0
                game.opponent.paralyzedLeft = 1e9
                game.opponent.x = 300.0 + bird * 1.4
                game.opponent.y = y + bird * 1.05
                val before = game.opponent.health
                val shot = game.shortShot(skill, 300.0, y, bounces = 0)
                if (aims) shot.path!!.reaimAt = shot.path!!.length * SkillUpgrades.REAIM_AT
                repeat(90) { if (shot in game.shots && shot.path!!.phase != ShortPath.Phase.Back) game.update(1.0 / 60) }
                repeat(60) { if (shot !in game.shots) game.update(1.0 / 60) }
                return game.opponent.health < before
            }
            assertTrue(hits(aims = true), "${skill.id}: vuelve a apuntar")
            assertTrue(!hits(aims = false), "${skill.id}: sin apuntar, pasa de largo")
        }
        // Tras rebotar, otra vez a la mitad de lo que le queda.
        val roots = PetSkillsCatalog.combatSkills.first { it.range == SkillRange.short && it.element == PetElement.earth }
        val game = upgradedGame(mapOf(roots.id to tree))
        game.opponent.y = -10_000.0
        val shot = game.shortShot(roots, game.width - 60.0, game.height / 2, bounces = 1)
        while (shot.bouncesLeft > 0) game.update(1.0 / 60)
        assertTrue(shot.path!!.reaimAt in shot.path!!.traveled..shot.path!!.length)
    }

    /** Un tiro de [skill] de tu pájaro justo encima del rival: le da en el siguiente paso. */
    private fun DuelGame.hitOpponentWith(skill: PetSkillEntity) {
        shots += DuelShot(DuelSide.Player, skill, opponent.x, opponent.y, 1.0, 0.0)
        update(1e-4)
    }

    /** Tu pájaro sin atacar solo, con [upgrades] por id de habilidad. */
    private fun upgradedGame(upgrades: Map<String, List<SkillUpgrade>>): DuelGame {
        val game = DuelGame(fighter(damage = 6.0).copy(upgrades = upgrades), harmless(), Random(1))
        game.player.cooldown = 1e9
        game.opponent.cooldown = 1e9
        game.opponent.manualCooldown = 1e9
        return game
    }

    private val toReplica = listOf(SkillUpgrade.burst, SkillUpgrade.replica)

    @Test
    fun mistStaysWhereItHitsAndSlowsTheEnemyStackingUpToTheCap() {
        val water = PetSkillsCatalog.waterSlow
        val game = upgradedGame(mapOf(water.id to toReplica + SkillUpgrade.mist))
        game.hitOpponentWith(water)
        assertEquals(1, game.mists.size)
        assertFalse(game.mists.first().dark)
        game.update(1e-4)
        assertEquals(SkillUpgrades.MIST_SLOW, game.opponent.mistSlow, 1e-9)
        // Una encima de otra: se suman.
        game.hitOpponentWith(water)
        game.update(1e-4)
        assertEquals(2 * SkillUpgrades.MIST_SLOW, game.opponent.mistSlow, 1e-9)
        // Con muchas, hasta el tope.
        repeat(30) { game.hitOpponentWith(water) }
        game.update(1e-4)
        assertEquals(SkillUpgrades.MIST_MAX_SLOW, game.opponent.mistSlow, 1e-9)
        // Las propias no frenan a quien las deja.
        game.player.x = game.mists.first().x
        game.player.y = game.mists.first().y
        game.update(1e-4)
        assertEquals(0.0, game.player.mistSlow)
        // La oscuridad deja la bruma oscura.
        val dark = upgradedGame(mapOf(PetSkillsCatalog.darkOrb.id to toReplica + SkillUpgrade.mist))
        dark.hitOpponentWith(PetSkillsCatalog.darkOrb)
        assertTrue(dark.mists.single().dark)
    }

    @Test
    fun staticIsDischargedByAWaterAttackWithAnExtraHitAndParalysis() {
        val electric = PetSkillsCatalog.electricBolt
        val game = upgradedGame(mapOf(electric.id to toReplica + SkillUpgrade.staticCharge))
        game.hitOpponentWith(electric)
        val rival = game.opponent
        assertTrue(rival.staticCharged)
        // Pasada la parálisis del rayo, el hielo (activa 3 de agua) no la descarga.
        rival.paralyzedLeft = 0.0
        game.hitOpponentWith(PetSkillsCatalog.iceNeedle)
        assertTrue(rival.staticCharged)
        // Un ataque de agua (activa 1): el golpe del agua y uno más, y paralizado.
        rival.paralyzedLeft = 0.0
        val before = rival.health
        game.hitOpponentWith(PetSkillsCatalog.waterSlow)
        assertFalse(rival.staticCharged)
        assertEquals(2 * game.hitDamage(game.player), before - rival.health, 1e-6)
        assertTrue(rival.isParalyzed)
        assertEquals(DuelParalysis.Shocked, rival.paralysis)
    }

    @Test
    fun theStraightRayGivesLightningSpeedWhenItTouchesItsOwnerAndTheRamPassesThrough() {
        val mega = PetSkillsCatalog.megaspark
        val game = upgradedGame(mapOf(mega.id to toReplica + SkillUpgrade.lightningSpeed + SkillUpgrade.lightningRam))
        val me = game.player
        // Quieto (movimiento manual sin tocar la arena), con el rival lejos.
        game.manualMovement = true
        me.x = game.width * 0.3; me.y = game.height / 2
        game.opponent.x = game.width * 0.8; game.opponent.y = game.height * 0.1
        val normal = me.currentFlightFactor
        // Con la mejora, el rayo sale recto: cruza la pantalla, toca a su dueño y sigue sin girar.
        val ray = DuelShot(DuelSide.Player, mega, game.width - 2.0, me.y, -600.0, 0.0, canHit = false, ray = true)
        ray.straight = true
        game.shots += ray
        var steps = 0
        while (!me.isLightningFast && steps++ < 300) game.update(1.0 / 60)
        assertTrue(me.isLightningFast, "tocar a su dueño le da la Velocidad del rayo")
        assertEquals(normal * SkillUpgrades.LIGHTNING_SPEED_FACTOR, me.currentFlightFactor, 1e-9)
        game.update(0.2)
        assertTrue(ray in game.shots && ray.x < me.x && ray.vx < 0.0 && ray.vy == 0.0, "sigue recto tras pasar por su dueño")
        steps = 0
        while (ray in game.shots && steps++ < 300) game.update(1.0 / 60)
        assertTrue(ray !in game.shots, "sale por el otro lado y se acaba")
        game.manualMovement = false
        // Velocidad del rayo II: al chocar, el rival queda paralizado y no hay rebote.
        val rival = game.opponent
        rival.paralyzedLeft = 0.0
        rival.x = game.player.x
        rival.y = game.player.y
        game.player.vx = 100.0
        game.player.vy = 0.0
        game.update(1e-4)
        assertTrue(rival.isParalyzed)
        assertTrue(game.player.vx > 0.0, "atraviesa: sigue en su dirección")
        assertEquals(0.0, game.player.bumpLeft, "atraviesa: no se para")
        // A los 2 s se acaba.
        game.run(SkillUpgrades.LIGHTNING_SPEED_SECONDS + 0.1)
        assertFalse(game.player.isLightningFast)
        // Solo con la I, chocar no paraliza.
        val plain = upgradedGame(mapOf(mega.id to toReplica + SkillUpgrade.lightningSpeed))
        plain.player.lightningLeft = SkillUpgrades.LIGHTNING_SPEED_SECONDS
        plain.opponent.paralyzedLeft = 0.0
        plain.opponent.x = plain.player.x
        plain.opponent.y = plain.player.y
        plain.update(1e-4)
        assertFalse(plain.opponent.isParalyzed)
    }

    @Test
    fun aConeWithBreakingBreaksSomeOfTheAttacksThatEnterIt() {
        val cone = PetSkillsCatalog.electricCone
        val tree = listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.effect, SkillUpgrade.effect2, SkillUpgrade.breaking)
        for (upgraded in listOf(false, true)) {
            val game = DuelGame(fighter(skill = cone).copy(upgrades = if (upgraded) mapOf(cone.id to tree) else emptyMap()), harmless(), Random(5))
            for (f in game.flyers) f.paralyzedLeft = 1e9
            game.opponent.x = game.width - 1.0
            val me = game.player
            me.x = game.width * 0.2; me.y = game.height / 2
            game.cones += DuelCone(DuelSide.Player, cone, 0.0, originX = me.x, originY = me.y)
            // 60 proyectiles quietos del rival dentro del cono.
            val enemy = List(60) { DuelShot(DuelSide.Opponent, PetSkillsCatalog.tide, me.x + game.birdSize * 1.2, me.y, 0.0, 0.0) }
            game.shots += enemy
            // El cono avanza: se deja correr hasta que se acaba (cada ataque tira una sola vez).
            var steps = 0
            while (game.cones.isNotEmpty() && steps++ < 600) game.update(1.0 / 60)
            val broken = enemy.count { it !in game.shots }
            if (upgraded) assertTrue(broken in 2..30, "rompe algunos: $broken") else assertEquals(0, broken)
        }
    }

    @Test
    fun theAuraCenterAppliesTheTouchPassiveWhileCoolingDown() {
        // Aura de oscuridad apagada: sin la mejora, chocar no hace nada; con ella, aplica Penumbra.
        for (upgraded in listOf(false, true)) {
            val game = auraDuel(PetSkillsCatalog.drain, upgrades = if (upgraded) listOf(SkillUpgrade.coolingTouch) else emptyList())
            val me = game.player
            me.auraCooldown = 5.0
            game.opponent.x = me.x + game.birdSize * 0.5; game.opponent.y = me.y
            game.update(1e-4)
            assertEquals(if (upgraded) 1 else 0, game.opponent.darkHitsTaken, "mejora: $upgraded")
        }
    }

    @Test
    fun theReplicaUpgradeSometimesFiresASecondShotWithAllTheDamageAndHalfTheSize() {
        val rock = PetSkillsCatalog.earthRock
        val game = DuelGame(fighter().copy(upgrades = mapOf(rock.id to toReplica)), harmless(), Random(3))
        game.opponent.x = -10_000.0
        game.opponent.paralyzedLeft = 1e9
        val seen = mutableSetOf<DuelShot>()
        var t = 0.0
        while (t < 60.0) {
            game.update(1.0 / 60); t += 1.0 / 60
            seen += game.shots.filter { it.owner == DuelSide.Player }
        }
        val replicas = seen.filter { it.skill.scale < 1.0 }
        assertTrue(replicas.isNotEmpty(), "alguna réplica en 60 s")
        assertTrue(replicas.size < seen.size - replicas.size, "solo a veces (${replicas.size} de ${seen.size})")
        assertTrue(replicas.all { it.skill.power == 1.0 && it.sizeFactor == SkillUpgrades.REPLICA_SIZE && it.skill.id == rock.id })
        // Sin la mejora, ninguna.
        val plain = DuelGame(fighter(), harmless(), Random(3))
        plain.opponent.x = -10_000.0
        plain.opponent.paralyzedLeft = 1e9
        repeat(60 * 30) {
            plain.update(1.0 / 60)
            assertTrue(plain.shots.none { it.skill.scale < 1.0 })
        }
    }

    @Test
    fun theNormalGameRivalIsAtLeastAsStrongAsYourTeamAndOnlyOne() {
        val kestrel = PetEntity.newborn("Yo", PetSpecies.kestrel, now = 0L).let {
            it.copy(progression = PetProgressionEntity.forSpecies(PetSpecies.kestrel).copy(level = 3))
        }
        val player = fighter(skill = PetSkillsCatalog.fireTongues).copy(
            upgrades = mapOf(PetSkillsCatalog.fireTongues.id to listOf(SkillUpgrade.burst)),
        )
        val autos = SkillRange.auto
        repeat(40) { seed ->
            val rival = DuelSetup.normalOpponent(listOf(kestrel to player), nameOf = { it.name }, random = Random(seed))
            assertEquals(player.stats, rival.stats)
            assertEquals(player.health, rival.health, 1e-9)
            // Una especie que comparte algún tipo con el cernícalo (fuego o aire), con habilidades de sus tipos.
            assertTrue(DuelSetup.typesOf(rival.species).any { it in listOf(PetElement.fire, PetElement.air) }, rival.species.name)
            assertTrue(rival.autoSkill!!.element in DuelSetup.typesOf(rival.species))
            // Su automática: la misma columna que la tuya (la de nivel 2) o hasta dos automáticas más arriba; nunca por debajo.
            assertTrue(autos.indexOf(rival.autoSkill!!.range) in 1..2)
            // Tu equipo no lleva pasiva: él tampoco.
            assertNull(rival.passiveSkill)
            assertNull(rival.manualSkill, "sin activa, como el jugador")
        }
        // Niveles por encima: 0 casi siempre, 1 a veces y 2 rara vez (menos del 10 %).
        val random = Random(7)
        val rolls = List(4000) { DuelSetup.rollRivalSteps(random) }.groupingBy { it }.eachCount()
        assertEquals(0.62, rolls.getValue(0) / 4000.0, 0.03)
        assertEquals(DuelSetup.RIVAL_ONE_UP_CHANCE, rolls.getValue(1) / 4000.0, 0.03)
        assertTrue(rolls.getValue(2) / 4000.0 < 0.1)
    }

    @Test
    fun againstATeamTheRivalHasALittleMoreLifeAndTheBestStats() {
        val pets = listOf(PetSpecies.kestrel, PetSpecies.whiteDove, PetSpecies.crow).mapIndexed { i, sp ->
            PetEntity.newborn("P$i", sp, now = 0L, id = "p$i")
        }
        val fighters = listOf(
            fighter(health = 80.0).copy(level = 2),
            fighter(health = 90.0, manual = PetSkillsCatalog.fireTower).copy(level = 5),
            fighter(health = 70.0).copy(level = 1),
        )
        val rival = DuelSetup.normalOpponent(pets.zip(fighters), nameOf = { it.name }, random = Random(3))
        assertEquals(5, rival.level)
        assertEquals(90.0 * (1 + 2 * DuelSetup.RIVAL_HEALTH_PER_EXTRA_PET), rival.health, 1e-9)
        // Alguna del equipo lleva activa: él también.
        assertTrue(rival.manualSkill?.range?.isManual == true)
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
            assertEquals(DuelBalance.maxHealth(4), rival.health)
            assertEquals(rival.stats.maxDamage, rival.stats.damage, 1e-9)
            assertEquals(PetNeedsBalance.MAX_STAT, rival.stats.confidence, 1e-9)
            assertTrue(rival.species in DuelSetup.opponentSpecies && rival.species != PetSpecies.chick)
            // Una pasiva, una automática (activas 1, 2 y 3) y una manual (4, 5 y 6), solo de las que puede usar su especie.
            assertTrue(rival.passiveSkill?.range?.isPassive == true, rival.passiveSkill?.id)
            assertTrue(rival.autoSkill?.range?.let { !it.isManual && !it.isPassive } == true, rival.autoSkill?.id)
            assertTrue(rival.manualSkill?.range?.isManual == true, rival.manualSkill?.id)
            assertTrue((rival.skills + rival.passiveSkill!!).all { DuelSetup.canUse(rival.species, it) }, rival.species.name)
        }
    }

    @Test
    fun theRivalOnlyUsesSkillsOfItsSpeciesTypes() {
        val pet = PetEntity.newborn("Yo", PetSpecies.kestrel, now = 0L)
        // Paloma blanca: luz y agua.
        assertEquals(listOf(PetElement.light, PetElement.water), DuelSetup.typesOf(PetSpecies.whiteDove))
        // Elegidas en el entrenamiento: la especie sale entre las que las tienen en sus tipos.
        val light = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.light }
        val water = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.water }
        val skills = DuelLoadout(passive = null, auto = PetSkillsCatalog.skillAt(light, SkillRange.basic), manual = water.first { it.range?.isManual == true })
        // La manual es la activa 4 de agua: de secundario, solo desde las épicas (la paloma, común, no llega).
        val lightAndWater = setOf(PetSpecies.flamingo, PetSpecies.cattleEgret, PetSpecies.whiteStork, PetSpecies.goldenOriole)
        assertEquals(lightAndWater, DuelSetup.speciesUsing(skills.skills).toSet())
        repeat(10) { seed ->
            assertTrue(DuelSetup.opponent(pet, nameOf = { it.name }, random = Random(seed), skills = skills).species in lightAndWater)
        }
        // Electricidad: la golondrina, el herrerillo, el arrendajo, el vencejo, la oropéndola y el carpintero
        // (primario) y, como secundario, el abejaruco, el carbonero, el capuchino, el halcón y el martín pescador.
        val electric = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.electric }
        assertEquals(
            setOf(
                PetSpecies.swallow, PetSpecies.blueTit, PetSpecies.blueJay, PetSpecies.swift, PetSpecies.goldenOriole, PetSpecies.woodpecker,
                PetSpecies.beeEater, PetSpecies.greatTit, PetSpecies.crestedTit, PetSpecies.peregrineFalcon, PetSpecies.kingfisher,
            ),
            DuelSetup.speciesUsing(listOf(electric[0])).toSet(),
        )
        // Sin pasiva, si así se elige.
        val bare = DuelSetup.opponent(pet, nameOf = { it.name }, random = Random(1), skills = skills)
        assertNull(bare.passiveSkill)
    }

    @Test
    fun theTrainingRivalTakesTheLevelOfTheStrongestOfTheTeam() {
        val pet = PetEntity.newborn("Yo", PetSpecies.kestrel, now = 0L).let { it.copy(progression = it.progression.copy(level = 2)) }
        val rival = DuelSetup.opponent(pet, nameOf = { it.name }, random = Random(3))
        assertEquals(2, rival.level)
        // Al nivel 6: más vida y otros stats, con la misma especie y las mismas habilidades.
        val strong = DuelSetup.atLevel(rival, 6)
        assertEquals(6, strong.level)
        assertEquals(DuelBalance.maxHealth(6), strong.health)
        assertEquals(rival.species, strong.species)
        assertEquals(listOf(rival.passiveSkill, rival.autoSkill, rival.manualSkill), listOf(strong.passiveSkill, strong.autoSkill, strong.manualSkill))
        assertTrue(rival === DuelSetup.atLevel(rival, 2))
    }

    @Test
    fun inTestModeThePlayerFightsWithEverythingAtMax() {
        val pet = PetEntity.newborn("Yo", PetSpecies.kestrel, now = 0L).let {
            it.copy(
                progression = it.progression.copy(level = 4),
                needs = it.needs.copy(satiety = 10.0, energy = 10.0, happiness = 10.0, hygiene = 10.0),
            )
        }
        val state = GameStateEntity(pets = listOf(pet), activeId = pet.id)
        val normal = DuelSetup.player(pet, state)
        val test = DuelSetup.player(pet, state, testMode = true)
        assertTrue(normal.health < DuelBalance.maxHealth(4))
        assertTrue(normal.stats.damage < normal.stats.maxDamage)
        // Nivel 4: 100 + 10 × 4.
        assertEquals(140.0, test.health, 1e-9)
        assertEquals(test.stats.maxDamage, test.stats.damage, 1e-9)
        assertEquals(PetNeedsBalance.MAX_STAT, test.stats.confidence, 1e-9)
        assertEquals(4, test.level)
        assertEquals(normal.skills, test.skills)
    }

    // --- Habilidades especiales --------------------------------------------------------------

    /** Un rival que no hace daño, para que el duelo no acabe mientras se observa la especial. */
    private fun harmless() = fighter(damage = 0.0)

    @Test
    fun sizeAndCooldownUpgradesWorkForEverySkill() {
        // Enfriamiento: la recarga de cualquier habilidad que la tenga en su árbol baja un 10 %.
        for (skill in listOf(PetSkillsCatalog.electricCone, PetSkillsCatalog.torch, PetSkillsCatalog.purgatory)) {
            val plain = DuelGame(fighter(skill = skill), harmless(), Random(1)).player
            val fast = DuelGame(fighter(skill = skill).copy(upgrades = mapOf(skill.id to listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.cooldown))), harmless(), Random(1)).player
            assertEquals(plain.cooldownOf(skill)!! * (1 - SkillUpgrades.COOLDOWN_1), fast.cooldownOf(skill)!!, 1e-9, skill.id)
        }
        // Tamaño: el anillo de un aura (sin Área de efecto en su árbol) crece un 10 % con Zona de golpe.
        val ring = auraDuel(PetSkillsCatalog.torch)
        val bigRing = auraDuel(PetSkillsCatalog.torch, upgrades = listOf(SkillUpgrade.coolingTouch, SkillUpgrade.damage, SkillUpgrade.hitbox))
        assertEquals(ring.auraRadius(ring.player) * (1 + SkillUpgrades.HITBOX_SIZE), bigRing.auraRadius(bigRing.player), 1e-9)
        // Tamaño en las especiales con objetos propios: las llamas del Purgatorio salen más grandes.
        val purgatory = PetSkillsCatalog.purgatory
        val game = DuelGame(
            fighter(manual = purgatory).copy(upgrades = mapOf(purgatory.id to listOf(SkillUpgrade.areaOfEffect))), harmless(), Random(2),
        )
        game.opponent.paralyzedLeft = 1000.0
        game.player.manualCooldown = 0.0
        assertTrue(game.tapManual(game.width / 2, game.height / 2))
        assertEquals(1 + SkillUpgrades.AREA_SIZE, game.purgatories.single().size, 1e-9)
    }

    @Test
    fun aTapMovesOrAttacksDependingOnTheModeButNeverBoth() {
        fun game(mode: CombatMode) = DuelGame(fighter(skill = PetSkillsCatalog.fireBurn), harmless(), Random(2)).apply { setMode(mode) }
        // Movimiento automático: la única activa pasa a ser la manual y el toque ataca.
        val attacking = game(CombatMode.movement)
        assertEquals(PetSkillsCatalog.fireBurn, attacking.player.manualSkill)
        attacking.player.manualCooldown = 0.0
        assertTrue(attacking.tap(500.0, 500.0))
        assertNull(attacking.destination)
        assertEquals(1, attacking.shots.size)
        // Ataque automático: el toque mueve y la habilidad sale sola.
        val moving = game(CombatMode.attack)
        assertTrue(moving.tap(500.0, 500.0))
        assertEquals(500.0 to 500.0, moving.destination)
        assertTrue(moving.shots.isEmpty())
        repeat(300) { moving.update(0.01) }
        assertTrue(moving.playerStats.attacks > 0, "ataca sola")
        // Combate automático: tocar no hace nada.
        val alone = game(CombatMode.combat)
        assertFalse(alone.tap(500.0, 500.0))
        assertNull(alone.destination)
        // Al cambiar de modo se olvida el punto.
        moving.tap(500.0, 500.0)
        moving.setMode(CombatMode.movement)
        assertNull(moving.destination)
    }

    /** Las partidas antiguas guardaban los dos interruptores: cada combinación tiene su modo. */
    @Test
    fun theOldSwitchesBecomeOneMode() {
        assertEquals(CombatMode.movement, CombatControls().mode)
        assertEquals(CombatMode.combat, CombatControls(autoAttack = true).mode)
        assertEquals(CombatMode.attack, CombatControls(manualMovement = true, autoAttack = true).mode)
        assertEquals(CombatMode.attack, CombatControls(manualMovement = true).mode)
        for (mode in CombatMode.entries) assertEquals(mode, CombatControls(mode, firstSlotManual = false).mode)
    }

    /** Un señuelo de [spec] como el del minijuego (sin habilidades). */
    private fun decoyOf(spec: DecoySpec) = fighter(health = spec.layers.toDouble())
        .copy(autoSkill = null, manualSkill = null, passiveSkill = null, decoy = true, sizeFactor = spec.size)

    /** Una partida del señuelo con su primera oleada (3 de madera). */
    private fun decoyGame(player: DuelFighter = fighter(), seed: Int = 4): Pair<DuelGame, DecoyRun> {
        val run = DecoyRun({ spec, _ -> decoyOf(spec) }, Random(seed))
        val first = run.fighters().map { it.second }
        return DuelGame(player, first.first(), Random(seed), waves = listOf(first), decoyRun = run) to run
    }

    private fun DuelGame.runFor(seconds: Double, until: () -> Boolean = { false }) {
        var t = 0.0
        while (t < seconds && !until()) {
            update(1.0 / 60)
            t += 1.0 / 60
        }
    }

    @Test
    fun decoysLoseLayersByTheirKindAndTheOnesLeftEscapeTakingLives() {
        // La tierra contra la piedra (débil): un golpe quita 2 capas, aunque haga mucho daño.
        val (game, run) = decoyGame(fighter(damage = 50.0))
        assertEquals(listOf(DecoyKind.wood, DecoyKind.wood, DecoyKind.wood), run.wave.decoys.map { it.kind })
        val target = game.opponents.first()
        run.states[target] = DecoyRun.DecoyState(DecoyKind.stone, 4)
        target.health = 4.0
        game.player.x = target.x - 40.0
        game.player.y = target.y
        game.player.cooldown = 0.0
        game.runFor(10.0) { target.health < 4.0 }
        assertEquals(2.0, target.health, 1e-9)
        // Si no se derriban a tiempo, huyen: cada uno quita las capas que le quedan, y se sigue con vidas.
        game.player.paralyzedLeft = 1e9
        val left = game.opponents.sumOf { kotlin.math.ceil(it.health).toInt() }
        game.runFor(30.0) { run.phase == DecoyRun.Phase.Pause }
        assertEquals(DecoyRun.Phase.Pause, run.phase)
        assertEquals(DecoyRules.START_LIVES - left, run.lives)
        assertEquals(100.0, game.player.health, 1e-9, "los señuelos no atacan")
        assertFalse(game.finished)
        // Sin vidas, se acaba.
        run.lives = 1
        run.next()
        game.runFor(1.0 / 30)
        assertEquals(DecoyRun.Phase.Fighting, run.phase)
        assertEquals(1, run.waveIndex)
        game.runFor(60.0) { game.finished }
        assertTrue(game.finished)
        assertEquals(DecoyRun.Phase.Over, run.phase)
        assertEquals(0, run.lives)
    }

    @Test
    fun resistedHitsLandAboutHalfOfTheTimeAndNeverHeal() {
        // Agua contra hielo: resiste, pero no es invulnerable (ni se cura).
        val water = PetSkillsCatalog.combatSkills.first { it.element == PetElement.water && it.range == com.petbattle.shared_features.pet_skills.domain.SkillRange.basic }
        val (game, run) = decoyGame(fighter(skill = water))
        val target = game.opponents.first()
        game.opponents.retainAll { it === target }
        // Quieto, para que los disparos no fallen.
        target.paralyzedLeft = 1e9
        game.player.x = target.x - 40.0
        game.player.y = target.y
        game.player.cooldown = 0.0
        run.states[target] = DecoyRun.DecoyState(DecoyKind.ice, 1000)
        target.health = 1000.0
        // Muchos golpes: se cuentan los que quitan capa y los que no.
        var resisted = 0
        var layers = 0
        while (game.decoyTimeLeft > 1.0) {
            val last = target.health
            game.player.x = target.x - 40.0
            game.player.y = target.y
            game.player.cooldown = 0.0
            target.decoyGrace = 0.0
            game.effects.clear()
            game.runFor(0.5) { game.effects.any { it.text == "Resiste" } || target.health < last }
            assertTrue(target.health <= last, "nunca se cura")
            if (target.health < last) layers++ else if (game.effects.any { it.text == "Resiste" }) resisted++
        }
        assertTrue(layers >= 3 && resisted >= 3, "aciertos: $layers, resistidos: $resisted")
    }

    @Test
    fun clearingADecoyWaveWaitsInThePauseAndOffersCardsEveryFiveWaves() {
        val (game, run) = decoyGame()
        game.player.paralyzedLeft = 1e9
        game.opponents.forEach { it.health = 0.0 }
        game.update(1.0 / 60)
        assertEquals(3, run.downed)
        assertEquals(1, run.wavesCleared)
        assertEquals(DecoyRun.Phase.Pause, run.phase)
        // La pausa espera al jugador.
        game.runFor(10.0)
        assertEquals(DecoyRun.Phase.Pause, run.phase)
        assertTrue(run.cardChoices.isEmpty(), "aún no toca carta")
        run.next()
        game.update(1.0 / 60)
        assertEquals(DecoyRun.Phase.Fighting, run.phase)
        assertEquals(DecoyRules.layerBudget(2), game.opponents.size, "oleada 2: toda de madera")
        // Al superar la 5, se elige una de dos al azar; Corazón de madera da sus vidas.
        run.waveIndex = 4
        game.opponents.forEach { it.health = 0.0 }
        game.update(1.0 / 60)
        assertEquals(2, run.cardChoices.toSet().size)
        run.cardChoices = listOf(DecoyCard.heart, DecoyCard.pierce)
        // Sin elegirla no se sigue.
        run.next()
        game.update(1.0 / 60)
        assertEquals(DecoyRun.Phase.Pause, run.phase)
        val lives = run.lives
        run.pick(DecoyCard.heart)
        assertEquals(lives + DecoyRules.HEART_LIVES, run.lives)
        assertTrue(run.cardChoices.isEmpty())
        run.next()
        game.update(1.0 / 60)
        assertEquals(DecoyRun.Phase.Fighting, run.phase)
    }

    @Test
    fun theDecoyCardsAreTwoAtRandomAmongTheOnesLeft() {
        val all = (1..60).map { DecoyRules.cardChoices(emptyList(), Random(it)) }
        assertTrue(all.all { it.toSet().size == DecoyRules.CARD_CHOICES })
        assertEquals(DecoyCard.entries.toSet(), all.flatten().toSet(), "todas acaban saliendo")
        val owned = DecoyCard.entries.filter { it.maxCopies == 1 } + List(2) { DecoyCard.pierce }
        assertEquals(setOf(DecoyCard.hourglass, DecoyCard.heart), DecoyRules.cardChoices(owned, Random(1)).toSet())
        assertEquals(DecoyRules.cardChoices(emptyList(), Random(7)), DecoyRules.cardChoices(emptyList(), Random(7)), "el reto del día, igual para todos")
    }

    @Test
    fun theDailyDecoyEndsAtItsLastWaveAndTheNormalOneCanBeStoppedAnyTime() {
        val daily = DecoyRun({ spec, _ -> decoyOf(spec) }, Random(4), daily = true)
        val first = daily.fighters().map { it.second }
        val game = DuelGame(fighter().copy(petId = "a"), first.first(), Random(4), waves = listOf(first), decoyRun = daily)
        game.player.paralyzedLeft = 1e9
        daily.wavesCleared = DecoyRules.DAILY_WAVES - 1
        game.opponents.forEach { it.health = 0.0 }
        game.update(1.0 / 60)
        assertTrue(game.finished, "la última oleada del reto lo acaba")
        assertEquals(DecoyRun.Phase.Over, daily.phase)
        assertEquals(mapOf("a" to 3), daily.downedBy.toMap())
        // El normal: empieza en su nivel y se puede dejar en cualquier momento.
        val run = DecoyRun({ spec, _ -> decoyOf(spec) }, Random(4), startLevel = 8)
        val wave = run.fighters().map { it.second }
        val normal = DuelGame(fighter().copy(petId = "a"), wave.first(), Random(4), waves = listOf(wave), decoyRun = run)
        normal.player.paralyzedLeft = 1e9
        assertEquals(8, run.level)
        assertEquals(0, run.levelReached)
        normal.opponents.forEach { it.health = 0.0 }
        normal.update(1.0 / 60)
        assertEquals(8, run.levelReached)
        // Cambiar de mascota entre oleadas: participa la que juega alguna oleada, no la que solo se elige.
        normal.decoySwapPlayer(fighter().copy(petId = "b"))
        assertEquals(setOf("a"), run.downedBy.keys.toSet(), "la nueva cuenta al empezar su oleada")
        run.next()
        normal.update(1.0 / 60)
        assertEquals(setOf("a", "b"), run.downedBy.keys.toSet())
        normal.stopDecoy()
        assertTrue(normal.finished)
        assertEquals(1, run.wavesCleared)
    }

    @Test
    fun nestsReleaseChicksIcePlatesSlowYouAndHiddenShadowsCannotBeTargeted() {
        val (game, run) = decoyGame()
        game.player.paralyzedLeft = 1e9
        val (nest, ice, shadow) = game.opponents.toList()
        run.states[nest] = DecoyRun.DecoyState(DecoyKind.nest, 2)
        run.states[ice] = DecoyRun.DecoyState(DecoyKind.ice, 2)
        run.states[shadow] = DecoyRun.DecoyState(DecoyKind.shadow, 2).apply { clock = 2.5 }
        assertFalse(shadow in game.enemiesOf(DuelSide.Player), "escondida")
        run.states.getValue(shadow).revealed = true
        assertTrue(shadow in game.enemiesOf(DuelSide.Player), "la luz la deja a la vista")
        nest.health = 0.0
        ice.health = 0.0
        ice.x = game.player.x
        ice.y = game.player.y
        game.update(1.0 / 60)
        assertEquals(1 + DecoyRules.NEST_CHICKS, game.opponents.size, "la sombra y los 3 pequeños del nido")
        assertEquals(DecoyRules.NEST_CHICKS, game.opponents.count { it.fighter.sizeFactor == DecoyRules.NEST_CHICK_SIZE })
        assertEquals(1, run.hazards.count { it.kind == DecoyRun.Hazard.Kind.Ice })
        game.update(1.0 / 60)
        assertTrue(run.iceSlowLeft > 0.0)
        assertEquals(1 - DecoyRun.ICE_SLOW, game.player.decoySpeed, 1e-9)
    }

    @Test
    fun swappingSkillsKeepsThePetInItsPlaceReadyToAttack() {
        val (game, _) = decoyGame()
        val torch = PetSkillsCatalog.torch
        val newAuto = PetSkillsCatalog.combatSkills.first { it.element == PetElement.fire && it.range == com.petbattle.shared_features.pet_skills.domain.SkillRange.basic }
        val x = game.player.x
        game.decoySwapPlayer(fighter(skill = newAuto, passive = torch))
        assertEquals(newAuto, game.player.autoSkill)
        assertEquals(torch, game.player.fighter.passiveSkill)
        assertEquals(x, game.player.x, 1e-9)
        assertTrue(game.player.cooldown < game.player.autoInterval!!)
    }

    @Test
    fun purgatoriesHaveNoLimitNeverExpireAndMoveAtHalfTheBirdsSpeed() {
        val rules = PetSkillsCatalog.purgatory.special as PurgatorySkill
        val game = DuelGame(fighter(manual = PetSkillsCatalog.purgatory), harmless(), Random(2))
        // El rival quieto y fuera de la arena: nada lo toca y el duelo no acaba.
        game.opponent.paralyzedLeft = 1000.0
        game.opponent.x = -10_000.0
        game.run(1.1)
        // Tres lanzamientos: tres purgatorios a la vez.
        repeat(3) {
            game.player.manualCooldown = 0.0
            assertTrue(game.tapManual(game.width / 2, game.height / 2))
        }
        assertEquals(3, game.purgatories.size)
        // Pasado mucho tiempo, siguen ahí (salvo que alguno se rompa con luz, que aquí no hay).
        var normalSteps = 0
        var steps = 0
        repeat(60 * 60) {
            val p = game.purgatories.first()
            val (x, y) = p.x to p.y
            game.update(1.0 / 60)
            steps++
            val moved = hypot(p.x - x, p.y - y)
            val expected = hypot(game.player.vx, game.player.vy) * rules.speedFactor / 60
            assertTrue(moved <= expected + 1e-6)
            if (abs(moved - expected) < 1e-6) normalSteps++
        }
        assertEquals(3, game.purgatories.size, "no desaparecen")
        // Salvo en los rebotes contra el borde, avanza justo a la mitad de la velocidad del pájaro.
        assertTrue(normalSteps > steps * 0.9, "$normalSteps de $steps pasos")
    }

    @Test
    fun frostTouchBoltsHitWithWaterAndCanBeFiredAndComeBackAfterTheCooldown() {
        val rules = PetSkillsCatalog.frostTouch.special as FrostTouchSkill
        val game = DuelGame(fighter(manual = PetSkillsCatalog.frostTouch), harmless(), Random(4))
        game.player.bumpCooldown = 1e9 // sin choques: aquí solo cuenta la habilidad
        assertEquals(rules.bolts, game.iceBolts.size, "pasiva: empieza con sus virotes girando")
        val rival = game.opponent
        val before = rival.health

        // Un virote que toca al rival: 1 golpe con la ralentización del agua, y se gasta.
        val first = game.iceBolts.first()
        rival.x = first.x
        rival.y = first.y
        game.update(1e-4)
        assertEquals(before - DuelBalance.HIT_DAMAGE, rival.health, 1e-9)
        assertTrue(rival.isSlowed)
        assertTrue(rival.flightFactor < 1.0)
        assertEquals(null, rival.paralysis, "no congela")
        assertEquals(rules.bolts - 1, game.iceBolts.size, "el virote se gasta")

        // Al lanzarla, el que queda sale disparado hacia el punto tocado.
        rival.x = 60.0; rival.y = 60.0
        game.player.manualCooldown = 0.0
        assertTrue(game.tapManual(game.width / 2, game.height / 2))
        assertTrue(game.iceBolts.isEmpty())
        assertEquals(1, game.shots.count { it.skill == PetSkillsCatalog.frostTouch })

        // Los que faltan vuelven de uno en uno: uno a los 5 s y otro a los 5 s siguientes.
        game.opponent.paralyzedLeft = 1000.0
        game.run(DuelBalance.BOLT_REGROW_SECONDS + 0.05)
        assertEquals(1, game.iceBolts.size, "el primero a los 5 s")
        game.run(DuelBalance.BOLT_REGROW_SECONDS)
        assertEquals(rules.bolts, game.iceBolts.size, "el segundo a los 10 s")
    }

    @Test
    fun meteorShowerDropsAMeteorEveryHalfSecondForFiveSecondsAndEachHitsOnce() {
        val rules = PetSkillsCatalog.meteorShower.special as MeteorShowerSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.meteorShower), harmless(), Random(5))
        game.player.bumpCooldown = 1e9 // sin choques: aquí solo cuenta la habilidad
        while (!game.player.isRaining) game.update(1.0 / 60)
        val seen = HashSet<Any>()
        var t = 0.0
        while (game.player.isRaining) {
            game.meteors.forEach { seen += it }
            game.update(1.0 / 60)
            t += 1.0 / 60
        }
        assertEquals(rules.seconds, t, 0.05)
        // Uno cada 0,5 s durante 5 s (con la velocidad de ataque a tope).
        val expected = rules.seconds / rules.everySeconds
        assertTrue(abs(seen.size - expected) <= 1.5, "${seen.size} meteoritos, se esperaban ~$expected")

        // Un meteorito que cae sobre el rival: 1 golpe al cabo de 0,5 s.
        val rival = game.opponent
        rival.paralyzedLeft = 100.0
        val health = rival.health
        game.meteors += DuelMeteor(DuelSide.Player, PetSkillsCatalog.meteorShower, rival.x, rival.y)
        game.update(DuelBalance.METEOR_FALL_SECONDS + 1e-3)
        assertEquals(health - DuelBalance.HIT_DAMAGE * (1 - game.opponent.resistance), rival.health, 1e-6)
    }

    @Test
    fun chainLightningLightsTheWholeChainFromTheBirdOnEachBounce() {
        val rules = PetSkillsCatalog.chainLightning.special as ChainLightningSkill
        // El jugador con roca, para que solo haya este orbe.
        val game = DuelGame(fighter(), harmless(), Random(6))
        // El rival quieto y fuera de la arena, para que el orbe no lo toque (desaparecería al golpear).
        game.opponent.paralyzedLeft = 1000.0
        game.opponent.x = -10_000.0
        val bolt = DuelChainBolt(
            DuelSide.Player, PetSkillsCatalog.chainLightning, game.width / 2, game.height / 2,
            DuelBalance.PROJECTILE_SPEED * 0.8, DuelBalance.PROJECTILE_SPEED * 0.6, rules.bounces,
        )
        game.chainBolts += bolt
        val me = game.player
        var bounces = 0
        while (bolt in game.chainBolts) {
            val before = bolt.bouncesLeft
            val linesBefore = game.chainLines.size
            game.update(1.0 / 60)
            if (bolt.bouncesLeft < before) {
                bounces++
                // Se enciende la cadena entera: pájaro → nodo 1 → … → nodo de este rebote.
                val fresh = game.chainLines.drop(linesBefore)
                assertEquals(bounces, fresh.size, "rebote $bounces")
                assertEquals(me.x, fresh.first().x1, 1e-9)
                assertEquals(me.y, fresh.first().y1, 1e-9)
                for ((prev, next) in fresh.zipWithNext()) {
                    assertEquals(prev.x2, next.x1, 1e-9)
                    assertEquals(prev.y2, next.y1, 1e-9)
                }
                assertEquals(bolt.nodes.last().first, fresh.last().x2, 1e-9)
                assertEquals(bolt.nodes.last().second, fresh.last().y2, 1e-9)
            }
        }
        assertEquals(0, bolt.bouncesLeft, "no se pierde hasta agotar sus rebotes")
        assertEquals(rules.bounces, bounces)
    }

    @Test
    fun theChainOrbHitsOnceAndDisappears() {
        val rules = PetSkillsCatalog.chainLightning.special as ChainLightningSkill
        val game = DuelGame(fighter(), harmless(), Random(8))
        val rival = game.opponent
        val before = rival.health
        val orb = DuelChainBolt(DuelSide.Player, PetSkillsCatalog.chainLightning, rival.x, rival.y, 1.0, 0.0, rules.bounces)
        game.chainBolts += orb
        game.update(1e-4)
        assertEquals(before - DuelBalance.HIT_DAMAGE * DuelBalance.CHAIN_BOLT_DAMAGE_FACTOR, rival.health, 1e-9)
        assertEquals(DuelParalysis.Shocked, rival.paralysis)
        assertTrue(orb !in game.chainBolts, "el orbe desaparece al golpear")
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

    // --- Corto alcance (activas de nivel 2) con movimiento propio --------------------------------

    /**
     * Duelo para ver un proyectil de corto alcance de [skill]: los dos quietos, el rival paralizado
     * a [distanceBirds] pájaros a la derecha del jugador, y el jugador listo para disparar.
     */
    private fun shortDuel(skill: PetSkillEntity, distanceBirds: Double, seed: Int = 1): DuelGame {
        val game = DuelGame(fighter(skill = skill), harmless(), Random(seed))
        val (me, rival) = game.player to game.opponent
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0 }
        me.x = 300.0; me.y = 450.0
        rival.x = me.x + game.birdSize * distanceBirds; rival.y = me.y
        rival.paralyzedLeft = 1000.0
        me.cooldown = 0.0
        return game
    }

    @Test
    fun launchingTheManualCoolsTheAutoDownButNotTheOtherWayRound() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.earthCone), harmless(), Random(1))
        val me = game.player
        // La manual deja la automática con su recarga entera.
        me.cooldown = 0.2
        me.manualCooldown = 0.0
        assertTrue(game.tapManual(game.width / 2, game.height / 2))
        assertEquals(me.autoInterval!!, me.cooldown, 1e-9)
        // La automática no toca la recarga de la manual.
        me.cooldown = 0.0
        me.manualCooldown = 2.0
        game.update(1.0 / 60)
        assertTrue(me.cooldown > 0.0, "la automática se ha lanzado")
        assertEquals(2.0 - 1.0 / 60, me.manualCooldown, 1e-6)
    }

    @Test
    fun withTheAutomaticAttackBothSkillsFireAloneAndKeepTheCooldownRule() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.earthCone), harmless(), Random(1))
        val me = game.player
        // Apagado: la manual espera al toque.
        me.manualCooldown = 0.0
        game.run(3.0)
        assertEquals(0.0, me.manualCooldown)
        // Encendido: ya no se lanza tocando, sino sola, y deja la automática con su recarga entera.
        game.autoAttack = true
        assertTrue(!game.tapManual(game.width / 2, game.height / 2))
        var fired = false
        repeat(60 * 60) {
            if (fired || game.finished) return@repeat
            game.update(1.0 / 60)
            fired = me.manualCooldown > 0.0
        }
        assertTrue(fired, "la manual se lanza sola")
        assertTrue(me.cooldown > me.autoInterval!! - 0.1, "y enfría la otra")
        // La otra, al lanzarse, no toca la recarga de la manual.
        me.cooldown = 0.0
        me.manualCooldown = 2.0
        game.update(1.0 / 60)
        assertTrue(me.cooldown > 0.0)
        assertEquals(2.0 - 1.0 / 60, me.manualCooldown, 1e-6)
    }

    @Test
    fun withTheAutomaticAttackOnlyTheLongerCooldownCoolsTheOtherWhicheverSlotItIsIn() {
        val (slow, fast) = PetSkillsCatalog.earthCone to PetSkillsCatalog.earthRock
        // La de más enfriamiento (el cono) en el hueco automático: es ella la que enfría a la otra.
        val game = DuelGame(fighter(skill = slow, manual = fast), harmless(), Random(1))
        game.autoAttack = true
        val me = game.player
        me.cooldown = 0.0
        me.manualCooldown = 0.5
        game.update(1.0 / 60)
        assertEquals(me.autoInterval!!, me.cooldown, 1e-9)
        assertEquals(me.manualInterval!!, me.manualCooldown, 1e-9)
        // La rápida, al lanzarse, no toca la recarga de la lenta.
        me.cooldown = 3.0
        me.manualCooldown = 0.0
        game.update(1.0 / 60)
        assertTrue(me.manualCooldown > 0.0, "se ha lanzado")
        assertEquals(3.0 - 1.0 / 60, me.cooldown, 1e-6)
        // Con la misma recarga, ninguna enfría a la otra.
        val same = DuelGame(fighter(skill = PetSkillsCatalog.earthRock, manual = PetSkillsCatalog.fireBurn), harmless(), Random(1))
        same.autoAttack = true
        same.player.cooldown = 1.0
        same.player.manualCooldown = 0.0
        same.update(1.0 / 60)
        assertTrue(same.player.manualCooldown > 0.0)
        assertEquals(1.0 - 1.0 / 60, same.player.cooldown, 1e-6)
    }

    @Test
    fun withTheAutomaticAttackBothSkillsKeepFiringInAnyOrder() {
        val actives = listOf(PetSkillsCatalog.earthRock, PetSkillsCatalog.tide, PetSkillsCatalog.iceNeedle, PetSkillsCatalog.fireTower)
        for (auto in actives) for (manual in actives - auto) {
            val game = DuelGame(fighter(skill = auto, manual = manual, damage = 0.0), harmless(), Random(1))
            game.autoAttack = true
            var (autos, manuals) = 0 to 0
            repeat(60 * 20) {
                val (a, m) = game.player.cooldown to game.player.manualCooldown
                game.update(1.0 / 60)
                // Se ha lanzado si estaba a punto y su recarga ha vuelto a empezar.
                if (a <= 0.03 && game.player.cooldown > 1.0) autos++
                if (m <= 0.03 && game.player.manualCooldown > 1.0) manuals++
            }
            assertTrue(autos >= 3 && manuals >= 3, "${auto.id} + ${manual.id}: $autos y $manuals en 20 s")
        }
    }

    @Test
    fun fireTonguesAndTideStopAtTheFirstEnemyUnlessTheyPierce() {
        for (skill in listOf(PetSkillsCatalog.fireTongues, PetSkillsCatalog.tide)) {
            /** Qué rivales, de dos en fila, han recibido algún golpe. */
            fun struck(tree: List<SkillUpgrade>): List<Boolean> {
                val game = crowd(2, skill, tree)
                val (first, second) = game.opponents
                fun hold() {
                    game.player.put(game.width * 0.3, game.height / 2)
                    first.put(game.player.x + game.birdSize * 1.2, game.height / 2)
                    second.put(game.player.x + game.birdSize * 2.4, game.height / 2)
                }
                hold()
                game.player.paralyzedLeft = 0.0
                game.player.cooldown = 0.0
                game.update(1.0 / 60)
                game.player.cooldown = 1e9
                var steps = 0
                while (game.shots.isNotEmpty() && steps++ < 600) {
                    hold()
                    game.update(1.0 / 60)
                }
                assertTrue(game.shots.isEmpty(), "${skill.id}: se acaba")
                // El fuego hace su daño en ticks.
                repeat(60) { game.update(1.0 / 60) }
                return game.opponents.map { it.health < 1000.0 }
            }
            assertEquals(listOf(true, false), struck(emptyList()), skill.id)
            assertEquals(listOf(true, true), struck(listOf(SkillUpgrade.burst, SkillUpgrade.pierce, SkillUpgrade.pierce2)), skill.id)
        }
    }

    /** Segundos que tarda un proyectil normal en recorrer el alcance corto. */
    private fun DuelGame.shortRangeSeconds() = birdSize * DuelBalance.SHORT_RANGE_FRACTION / DuelBalance.SHOT_SPEED

    @Test
    fun theHelixShootsTwoShotsThatBraidTowardsTheRivalAndBothHit() {
        val points = (PetSkillsCatalog.darkOrb.effect as ConfidenceLossEffect).points
        val game = shortDuel(PetSkillsCatalog.darkOrb, 2.0)
        val start = game.opponent.confidence
        game.update(1.0 / 60)
        val pair = game.shots.filter { it.skill == PetSkillsCatalog.darkOrb }
        assertEquals(2, pair.size, "dos proyectiles")
        game.player.paralyzedLeft = 1000.0
        // A un cuarto del camino van separados, uno a cada lado.
        repeat(3) { game.update(1.0 / 60) }
        assertTrue(pair[0].y < game.player.y && pair[1].y > game.player.y || pair[0].y > game.player.y && pair[1].y < game.player.y, "uno a cada lado")
        game.update(1.0)
        // Los dos han golpeado: dos golpes de oscuridad.
        assertTrue(game.shots.none { it.skill == PetSkillsCatalog.darkOrb })
        assertEquals(start - 2 * points, game.opponent.confidence, 1e-9)
    }

    @Test
    fun theSparkBurstsAtTheEndOfItsRangeAndHitsARivalNearby() {
        // El rival, un poco más lejos del alcance: el chispazo no lo toca, pero su estallido sí.
        val game = shortDuel(PetSkillsCatalog.electricSpark, DuelBalance.SHORT_RANGE_FRACTION + 0.6)
        game.update(1.0 / 60)
        game.player.paralyzedLeft = 1000.0
        val health = game.opponent.health
        game.update(game.shortRangeSeconds() - 0.1)
        assertEquals(health, game.opponent.health, 1e-9, "aún no le ha tocado")
        game.update(0.2)
        assertTrue(game.opponent.health < health, "el estallido le golpea")
        assertTrue(game.shots.none { it.skill == PetSkillsCatalog.electricSpark })
    }

    @Test
    fun theFlashLingersAtTheEndOfItsRangeAndThenCollapses() {
        val rules = PetSkillsCatalog.flash.special as LingerSkill
        // Fuera de su zona de golpe mientras está quieto, pero dentro de la del colapso.
        val game = shortDuel(PetSkillsCatalog.flash, DuelBalance.SHORT_RANGE_FRACTION + 0.62 * PetSkillsCatalog.flash.hitSize)
        game.update(1.0 / 60)
        game.player.paralyzedLeft = 1000.0
        val health = game.opponent.health
        game.update(game.shortRangeSeconds() + 0.05)
        val shot = game.shots.single { it.skill == PetSkillsCatalog.flash }
        assertEquals(ShortPath.Phase.Linger, shot.path!!.phase)
        val x = shot.x
        game.update(rules.lingerSeconds / 2)
        assertEquals(x, shot.x, 1e-9, "quieto")
        assertEquals(health, game.opponent.health, 1e-9)
        game.update(rules.lingerSeconds)
        assertTrue(game.shots.none { it.skill == PetSkillsCatalog.flash }, "ha colapsado")
        assertTrue(game.opponent.health < health, "el colapso le golpea")
    }

    @Test
    fun theBoomerangGoesToTheEndOfItsRangeAndComesBackToItsOwner() {
        val game = shortDuel(PetSkillsCatalog.blizzard, 8.0)
        game.update(1.0 / 60)
        game.player.paralyzedLeft = 1000.0
        val shot = game.shots.single { it.skill == PetSkillsCatalog.blizzard }
        var farthest = 0.0
        var t = 0.0
        while (shot in game.shots && t < 3.0) {
            game.update(1.0 / 60)
            t += 1.0 / 60
            farthest = max(farthest, hypot(shot.x - shot.startX, shot.y - shot.startY))
        }
        assertFalse(shot in game.shots, "ha vuelto y desaparece")
        // Lo más lejos que llega, desde donde salió: su alcance.
        assertEquals(game.birdSize * DuelBalance.SHORT_RANGE_FRACTION, farthest, game.birdSize * 0.3)
        // Ida y vuelta (el pájaro ha retrocedido un poco al disparar: la vuelta es algo más larga).
        assertTrue(t > 2 * game.shortRangeSeconds() - 0.05 && t < 2 * game.shortRangeSeconds() + 0.5, "$t s")
    }

    @Test
    fun theRockStartsBigAndShrinksToItsNormalSize() {
        val rules = PetSkillsCatalog.stone.special as ShrinkingRockSkill
        val game = shortDuel(PetSkillsCatalog.stone, 8.0)
        game.update(1e-4)
        game.player.paralyzedLeft = 1000.0
        val shot = game.shots.single { it.skill == PetSkillsCatalog.stone }
        assertEquals(rules.startSize, shot.sizeFactor, 0.05)
        game.update(game.shortRangeSeconds() - 1.0 / 60)
        assertEquals(1.0, shot.sizeFactor, 0.05)
    }

    @Test
    fun theTongueOfFireHitsOnceWithItsTrailAndLastsUntilTheTailArrives() {
        val rules = PetSkillsCatalog.fireTongues.special as TrailWaveSkill
        val game = shortDuel(PetSkillsCatalog.fireTongues, 1.5)
        game.update(1.0 / 60)
        game.player.paralyzedLeft = 1000.0
        val shot = game.shots.single { it.skill == PetSkillsCatalog.fireTongues }
        game.update(game.shortRangeSeconds())
        // La cabeza ya se ha parado y la estela la va alcanzando: aún golpea, pero a cada uno una vez.
        assertEquals(ShortPath.Phase.Drain, shot.path!!.phase)
        assertTrue(shot in game.shots)
        assertEquals(1, shot.beamStruck.size)
        game.update(rules.trailBirds * game.birdSize / DuelBalance.SHOT_SPEED + 0.05)
        assertFalse(shot in game.shots, "la cola ha llegado")
    }

    // --- Oscuridad y luz ------------------------------------------------------------------

    /** Le pone al rival justo encima un disparo de [skill] del jugador. */
    private fun DuelGame.shootRival(skill: PetSkillEntity) {
        shots += DuelShot(DuelSide.Player, skill, opponent.x, opponent.y, 1.0, 0.0)
        update(1e-4)
    }

    @Test
    fun darknessLowersTheRivalsConfidenceOnlyWhileItsMarkLastsAndItStacks() {
        val points = (PetSkillsCatalog.darkOrb.effect as ConfidenceLossEffect).points
        val game = DuelGame(fighter(skill = PetSkillsCatalog.darkOrb), harmless(), Random(1))
        val start = game.opponent.confidence
        game.shootRival(PetSkillsCatalog.darkOrb)
        assertEquals(DuelBalance.DARK_MARK_SECONDS, game.opponent.darkMark, 1e-3, "marcado")
        game.player.nightmareCrit = false
        game.shootRival(PetSkillsCatalog.nightmare)
        game.darkBirds.clear()
        game.player.paralyzedLeft = 1e9
        assertEquals(start - 2 * points, game.opponent.confidence, 1e-9)
        assertTrue(game.opponent.hitChance < 1.0)
        game.update(5.0 / 60)
        assertEquals(start - 2 * points, game.opponent.confidence, 1e-9)
        // Al acabarse la marca, recupera toda la confianza que le quitó la oscuridad.
        game.run(DuelBalance.DARK_MARK_SECONDS)
        assertFalse(game.opponent.isDarkened)
        assertEquals(start, game.opponent.confidence, 1e-9, "la recupera")
    }

    /** Un duelo con los dos quietos y lejos, para que los pájaros oscuros vuelen sin tocar a nadie. */
    private fun markDuel(passive: PetSkillEntity? = null): DuelGame {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.darkShade).copy(passiveSkill = passive), harmless(), Random(5))
        for (f in game.flyers) { f.paralyzedLeft = 1e9; f.vx = 0.0; f.vy = 0.0 }
        game.player.x = 200.0; game.player.y = 200.0
        game.opponent.x = game.width - 300.0; game.opponent.y = game.height / 2
        return game
    }

    @Test
    fun hittingAMarkedEnemyWithDarknessReleasesADarkBirdThatHitsOnceAndMarksItAgain() {
        val game = markDuel()
        val rival = game.opponent
        game.shootRival(PetSkillsCatalog.darkShade)
        assertTrue(game.darkBirds.isEmpty(), "el primer golpe solo marca")
        game.shootRival(PetSkillsCatalog.darkShade)
        val bird = game.darkBirds.single()
        assertEquals(1, game.player.darkBirdsReleased)
        // Gracia: encima del enemigo del que ha salido, no le golpea.
        val health = rival.health
        val steps = (DuelBalance.DARK_BIRD_GRACE_SECONDS * 60).toInt() - 2
        repeat(steps) { bird.x = rival.x; bird.y = rival.y; game.update(1.0 / 60) }
        assertEquals(health, rival.health, 1e-9, "tiempo de gracia")
        assertTrue(bird in game.darkBirds)
        // Pasada, 1 golpe y renueva la marca; ni suelta otro pájaro ni quita más confianza.
        val confidence = rival.confidence
        repeat(4) { bird.x = rival.x; bird.y = rival.y; if (game.darkBirds.isNotEmpty()) game.update(1.0 / 60) }
        assertTrue(game.darkBirds.isEmpty(), "se gasta al golpear, sin soltar otro")
        assertEquals(health - game.hitDamage(game.player), rival.health, 0.05)
        assertEquals(DuelBalance.DARK_MARK_SECONDS, rival.darkMark, 0.1)
        assertEquals(confidence, rival.confidence, 1e-9)
        assertEquals(1, game.player.darkBirdsReleased)
    }

    @Test
    fun darkBirdsBounceInsideTheArenaUntilTheyHitAndCanHitOtherEnemiesAtOnce() {
        val game = markDuel()
        repeat(2) { game.shootRival(PetSkillsCatalog.darkShade) }
        val bird = game.darkBirds.single()
        game.opponent.x = -10_000.0
        repeat(1200) {
            game.update(1.0 / 60)
            assertTrue(bird.x in 0.0..game.width && bird.y in 0.0..game.height)
        }
        assertTrue(bird in game.darkBirds, "no desaparece sola")
        assertFalse(DuelDarkBird(DuelSide.Player, PetSkillsCatalog.darkShade, null, 0.0, 0.0, 1.0, 0.0).inGrace, "sin enemigo de origen no hay gracia")
    }

    @Test
    fun darknessPassivesDoNotMarkButHitHarderOnAMarkedEnemy() {
        val game = markDuel(passive = PetSkillsCatalog.darkGloom)
        val rival = game.opponent
        fun bump() {
            game.player.bumpCooldown = 0.0; rival.bumpCooldown = 0.0
            game.player.x = rival.x - 20.0; game.player.y = rival.y
            game.update(1.0 / 60)
        }
        bump()
        assertTrue(rival.health < rival.maxHealth, "choca")
        assertFalse(rival.isDarkened)
        assertEquals(100.0, rival.confidence, 1e-9, "sin marca no quita confianza")
        game.shootRival(PetSkillsCatalog.darkShade)
        assertTrue(rival.isDarkened)
        bump()
        assertEquals(1, game.darkBirds.size, "sobre un marcado, suelta el pájaro")
        assertEquals(90.0, rival.confidence, 1e-9)
    }

    @Test
    fun darknessHitsSilenceTheRivalDelayingEverySkillInProgress() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.darkOrb), harmless(), Random(1))
        val rival = game.opponent
        rival.cooldown = 7.0
        rival.manualCooldown = 0.0
        game.shootRival(PetSkillsCatalog.darkOrb)
        val s = DuelBalance.DARK_SILENCE_SECONDS
        assertEquals(7.0 + s, rival.cooldown, 1e-3, "la automática espera 1 s más")
        assertEquals(s, rival.manualCooldown, 1e-3, "la manual lista también tiene que esperar")
        // No es permanente: la siguiente recarga es la normal.
        rival.cooldown = 1e-6
        game.update(1e-4)
        assertEquals(rival.autoInterval!!, rival.cooldown, 1e-3)
    }

    @Test
    fun darknessSilenceAlsoTurnsOffALitAuraForASecond() {
        // Con un golpe en área (Tinieblas), que el anillo no atrapa: solo lo apaga el silencio.
        val game = DuelGame(fighter(skill = PetSkillsCatalog.shadows), fighter(skill = PetSkillsCatalog.drain), Random(1))
        for (f in game.flyers) f.paralyzedLeft = 100.0
        assertEquals(0.0, game.opponent.auraCooldown)
        game.blasts += DuelBlast(DuelSide.Player, PetSkillsCatalog.shadows, game.opponent.x, game.opponent.y)
        game.update(DuelBalance.AREA_DELAY_SECONDS + 1e-3)
        assertEquals(DuelBalance.DARK_SILENCE_SECONDS, game.opponent.auraCooldown, 0.01, "apagado lo que dura el silencio")
        game.run(DuelBalance.DARK_SILENCE_SECONDS + 0.05)
        assertEquals(0.0, game.opponent.auraCooldown, "al cabo de 1 s vuelve a estar encendido")
    }

    // --- Sangre -----------------------------------------------------------------------------


    @Test
    fun bloodStealsLifeInTicksLikeFireHealingAGrowingPartOfEachTickAndAddsUpWhatWasLeft() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.bloodFang), harmless(), Random(1))
        val (me, rival) = game.player to game.opponent
        rival.paralyzedLeft = 1e9
        me.paralyzedLeft = 1e9 // no dispara solo
        me.bumpCooldown = 1e9
        me.health = 50.0
        val hit = game.hitDamage(me.fighter)
        game.shootRival(PetSkillsCatalog.bloodFang)
        assertEquals(100.0, rival.health, 1e-9, "sin daño al momento, como el fuego")
        assertTrue(rival.isBleeding)
        assertEquals(DuelBalance.DOT_BASE_TICKS, rival.bleed!!.ticksLeft)
        assertEquals(hit, rival.bleed!!.remaining, 1e-9)
        // Otro golpe al momento: 13 ticks con lo que quedaba más otro golpe (se acumula).
        game.shootRival(PetSkillsCatalog.bloodFang)
        assertEquals(DuelBalance.DOT_BASE_TICKS + 1, rival.bleed!!.ticksLeft)
        assertEquals(hit + hit * 13 / 12, rival.bleed!!.remaining, 1e-9)
        // Un tick cada 0,25 s: en 13 ticks, todo hecho. Con dos aciertos, quien golpea se cura el
        // 15 % de cada tick (10 % con el primero, +5 % con cada acierto siguiente).
        val heal = DuelBalance.BLOOD_HEAL_FRACTION + DuelBalance.BLOOD_HEAL_PER_HIT
        assertEquals(heal, me.bloodHeal, 1e-9)
        val total = rival.bleed!!.remaining
        repeat(16) { game.update(DuelBalance.DOT_TICK_SECONDS) }
        assertTrue(!rival.isBleeding)
        assertEquals(100.0 - total, rival.health, 1e-6)
        assertEquals(50.0 + total * heal, me.health, 1e-6, "se cura su parte de cada tick")
        // Con tope: por muchos aciertos que lleve, no se cura más de lo que quita.
        me.bloodHits = 100
        assertEquals(DuelBalance.BLOOD_HEAL_MAX, me.bloodHeal, 1e-9)
    }

    @Test
    fun vampirismKeepsDrainingWhileTheRivalIsInsideItsCircleAndCountsOnlyAfterItLeaves() {
        val rules = PetSkillsCatalog.vampirism.special as VampirismSkill
        val game = DuelGame(fighter(manual = PetSkillsCatalog.vampirism), harmless(), Random(1))
        val (me, rival) = game.player to game.opponent
        me.paralyzedLeft = 1e9
        rival.paralyzedLeft = 1e9
        assertEquals(rules.bolts, game.iceBolts.size, "empieza con sus virotes girando")
        // El rival, dentro del círculo y en la órbita de los virotes: le tocan y le roban vida sin que se agote.
        rival.x = me.x + game.birdSize * DuelBalance.ICE_BOLT_ORBIT_FRACTION
        rival.y = me.y
        game.run(10.0)
        assertTrue(rival.isBleeding, "dentro del círculo sigue succionando")
        assertTrue(game.inVampirismRange(rival))
        // Fuera del círculo: ahora sí se gastan sus ticks (uno cada 0,25 s).
        rival.x = me.x + game.birdSize * 4
        val seconds = rival.bleed!!.ticksLeft * DuelBalance.DOT_TICK_SECONDS
        game.run(seconds - 0.5)
        assertTrue(rival.isBleeding)
        game.run(1.0)
        assertTrue(!rival.isBleeding)
    }

    @Test
    fun vampirismFiresWhateverBoltsItHasWithoutCooldownAndTheyAreFaster() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.vampirism, damage = 0.0), harmless(), Random(1))
        game.opponent.x = -10_000.0
        game.opponent.paralyzedLeft = 1e9
        game.run(1.1)
        assertTrue(game.manualReady(game.player))
        // Lanza los dos, más rápidos que un proyectil normal.
        assertTrue(game.tapManual(game.width / 2, game.height / 2))
        val fired = game.shots.filter { it.skill == PetSkillsCatalog.vampirism }
        assertEquals(2, fired.size)
        assertEquals(DuelBalance.PROJECTILE_SPEED * DuelBalance.VAMPIRISM_BOLT_SPEED_FACTOR, hypot(fired[0].vx, fired[0].vy), 1e-6)
        // Sin virotes no se puede; en cuanto vuelve uno, se lanza ese uno (sin esperar recarga).
        assertTrue(!game.manualReady(game.player))
        game.run(DuelBalance.BOLT_REGROW_SECONDS + 0.05)
        assertEquals(1, game.iceBolts.size)
        assertTrue(game.tapManual(game.width / 2, game.height / 2))
        assertEquals(0, game.iceBolts.size)
    }

    @Test
    fun aFiredVampirismBoltThatHitsGrowsTheSuctionCircle() {
        val rules = PetSkillsCatalog.vampirism.special as VampirismSkill
        val game = DuelGame(fighter(manual = PetSkillsCatalog.vampirism, damage = 0.0), harmless(), Random(1))
        val base = game.vampirismRadius(game.player)!!
        assertEquals(game.birdSize * rules.rangeFraction, base, 1e-9)
        // Un virote lanzado que acierta: el círculo crece medio lado.
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.vampirism, game.opponent.x, game.opponent.y, 1.0, 0.0)
        game.update(1e-4)
        assertEquals(base + game.birdSize * DuelBalance.VAMPIRISM_RANGE_PER_HIT, game.vampirismRadius(game.player)!!, 1e-9)
        // Un virote que solo toca al girar no lo agranda.
        val before = game.vampirismRadius(game.player)!!
        val orbiting = game.iceBolts.first()
        game.opponent.x = orbiting.x; game.opponent.y = orbiting.y
        game.update(1e-4)
        assertEquals(before, game.vampirismRadius(game.player)!!, 1e-9)
    }

    @Test
    fun lightShotsOnlyDoDamage() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.flash), harmless(), Random(1))
        val health = game.opponent.health
        game.shootRival(PetSkillsCatalog.flash)
        game.shootRival(PetSkillsCatalog.lightGlare)
        // El primero sube la confianza a 105; el segundo es crítico (× 1,05).
        assertEquals(health - DuelBalance.HIT_DAMAGE * (1 + 1.05), game.opponent.health, 1e-6)
        assertEquals(1.0, game.opponent.attackSpeedRatio, 1e-9, "la luz no quita velocidad de ataque")
    }

    @Test
    fun fireBurnsInTicksAndAHitWhileBurningMakesItAllBurstAtOnce() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.fireTongues), harmless(), Random(1))
        game.opponent.paralyzedLeft = 100.0
        game.player.paralyzedLeft = 100.0 // sin más disparos
        game.player.bumpCooldown = 1e9
        // Primer acierto: 12 ticks (3 s) con el daño de un golpe en total.
        game.shootRival(PetSkillsCatalog.fireTongues)
        assertEquals(1, game.opponent.burns.size)
        assertEquals(DuelBalance.DOT_BASE_TICKS, game.opponent.burns.first().ticksLeft)
        assertEquals(DuelBalance.HIT_DAMAGE, game.opponent.burns.first().remaining, 1e-9)
        // Pasa un tick (le quedan 11/12) y le da otro mientras arde: estalla. Le quita de golpe lo que
        // quedaba más toda la quemadura nueva (13 ticks: 13/12 de un golpe) y deja de arder.
        game.update(0.26)
        val health = game.opponent.health
        assertEquals(100.0 - DuelBalance.HIT_DAMAGE / 12, health, 1e-9)
        game.effects.clear()
        game.shootRival(PetSkillsCatalog.fireTongues)
        assertEquals(health - DuelBalance.HIT_DAMAGE * (11.0 / 12 + 13.0 / 12), game.opponent.health, 1e-9)
        assertTrue(game.opponent.burns.isEmpty())
        assertTrue(game.effects.any { it.kind == DuelEffect.Kind.FireBurst }, "con su estallido en llamas")
        // El estallido suma 2 ticks (no 1): el siguiente vuelve a prenderle con 12 + 1 + 2 = 15 ticks, sin estallar...
        game.shootRival(PetSkillsCatalog.fireTongues)
        assertEquals(DuelBalance.DOT_BASE_TICKS + 3, game.opponent.burns.single().ticksLeft)
        assertEquals(DuelBalance.HIT_DAMAGE * 15 / 12, game.opponent.burns.single().remaining, 1e-9)
        // ...y, si nadie le da más, arde entero: un tick cada 0,25 s.
        val before = game.opponent.health
        repeat(20) { game.update(0.25) }
        assertEquals(before - DuelBalance.HIT_DAMAGE * 15 / 12, game.opponent.health, 1e-6)
        assertTrue(game.opponent.burns.isEmpty())
    }

    @Test
    fun theCapsOfEachElement() {
        // Sin daño: que el rival aguante todos los golpes.
        val game = DuelGame(fighter(skill = PetSkillsCatalog.darkShade, damage = 0.0), harmless(), Random(1))
        game.player.bumpCooldown = 1e9
        // Oscuridad: la confianza no baja del 20 % de la máxima.
        repeat(40) { game.shootRival(PetSkillsCatalog.darkShade) }
        assertEquals(20.0, game.opponent.confidence, 1e-9)
        // Agua: se acumulan el freno y los ticks, pero nunca frena más del 50 %.
        repeat(60) { game.shootRival(PetSkillsCatalog.waterSlow) }
        assertEquals(1 - DuelBalance.WATER_MAX_SLOW, game.opponent.flightFactor, 1e-9)
        // Aire: hasta +200 % de vuelo. (La luz no tiene tope: gasta su extra en cada crítico.)
        repeat(60) { game.shootRival(PetSkillsCatalog.airGust) }
        assertEquals(2.0, game.player.flightHaste, 1e-9)
        assertEquals(2.0, game.player.projectileHaste, 1e-9)
    }

    @Test
    fun lightShotsBreakEnemyAttacksByChanceOncePerPairAndNeverBreakThemselves() {
        val game = DuelGame(harmless(), harmless(), Random(1))
        // Lejos de los dos pájaros, en el centro de la arena.
        val (x, y) = game.width / 2 to game.height / 2
        game.player.x = 50.0; game.player.y = 50.0
        game.opponent.x = game.width - 50.0; game.opponent.y = game.height - 50.0
        for (f in game.flyers) f.paralyzedLeft = 100.0
        // Sin confianza por encima de 100 no hay extra de luz (nadie empieza con él).
        assertEquals(0.0, game.player.lightExtra)
        assertEquals(0.0, DuelGame(fighter(skill = PetSkillsCatalog.lightGlare), harmless()).player.lightExtra)

        // Sin extra (confianza 100) no rompe nada, y ya no vuelve a tirar contra ese ataque.
        game.player.confidence = 100.0
        val light = DuelShot(DuelSide.Player, PetSkillsCatalog.lightGlare, x, y, 0.0, 0.0)
        val first = DuelShot(DuelSide.Opponent, PetSkillsCatalog.stone, x, y, 0.0, 0.0)
        game.shots += listOf(light, first)
        game.update(1e-4)
        assertTrue(first in game.shots)
        game.player.confidence = 200.0
        game.update(1e-4)
        assertTrue(first in game.shots, "una sola tirada por cada par")

        // Con un extra del 100 % (confianza 200) rompe lo primero que toca y gasta el extra: la
        // confianza vuelve a 100 y ya no rompe más. Sigue su camino: nunca se rompe a sí mismo.
        val more = List(3) { DuelShot(DuelSide.Opponent, PetSkillsCatalog.stone, x, y, 0.0, 0.0) }
        game.shots += more
        game.update(1e-4)
        assertEquals(2, more.count { it in game.shots })
        assertEquals(100.0, game.player.confidence, 1e-9)
        assertTrue(light in game.shots)
        // No lo rompe: lo absorbe (la mitad de su daño) y se carga.
        assertTrue(light.isCharged)
        assertEquals(game.hitDamage(game.opponent) * DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION, light.absorbed, 1e-9)
        // Lo que no es de luz no rompe nada...
        val a = DuelShot(DuelSide.Player, PetSkillsCatalog.stone, x + 300, y, 0.0, 0.0)
        val b = DuelShot(DuelSide.Opponent, PetSkillsCatalog.stone, x + 300, y, 0.0, 0.0)
        game.shots += listOf(a, b)
        game.update(1e-4)
        assertTrue(a in game.shots && b in game.shots)
        // ...salvo con mejoras de romper.
        val c = DuelShot(DuelSide.Player, PetSkillsCatalog.stone, x - 300, y, 0.0, 0.0, breakBonus = 1.0)
        val d = DuelShot(DuelSide.Opponent, PetSkillsCatalog.stone, x - 300, y, 0.0, 0.0)
        game.shots += listOf(c, d)
        game.update(1e-4)
        assertTrue(c in game.shots && d !in game.shots)
    }

    @Test
    fun aChargedLightShotHitsWithTheAbsorbedDamageAndABiggerHitbox() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.lightGlare), harmless(), Random(1))
        val (me, rival) = game.player to game.opponent
        for (f in game.flyers) { f.paralyzedLeft = 100.0; f.bumpCooldown = 1e9 }
        me.x = 100.0; me.y = 100.0
        rival.x = game.width / 2; rival.y = game.height / 2
        // Un proyectil cargado (ha absorbido 4 de daño) que pasa a 1,3 radios del rival: uno
        // normal no le daría; el cargado (+50 % de tamaño) sí, con el daño absorbido sumado.
        val radius = game.hitRadiusOf(rival)
        val y = rival.y - radius * 1.3
        val normal = DuelShot(DuelSide.Player, PetSkillsCatalog.lightGlare, rival.x - 30, y, 1000.0, 0.0)
        game.shots += normal
        game.update(0.06)
        assertEquals(100.0, rival.health, 1e-9, "uno normal pasa de largo")
        game.shots.clear()
        me.confidence = 100.0
        val charged = DuelShot(DuelSide.Player, PetSkillsCatalog.lightGlare, rival.x - 30, y, 1000.0, 0.0).apply { absorbed = 4.0; isCharged = true }
        assertEquals(DuelBalance.LIGHT_ABSORB_SIZE_FACTOR, charged.hitSizeFactor, 1e-9)
        game.shots += charged
        game.update(0.06)
        assertEquals(100.0 - game.hitDamage(me) - 4.0, rival.health, 1e-6, "el golpe más lo absorbido")
    }

    @Test
    fun confidenceIsTheChanceToHitWithoutRandomDeviation() {
        fun hits(confidence: Double, seed: Int): Int {
            val game = DuelGame(fighter(confidence = confidence, damage = 0.0), harmless(), Random(seed))
            game.opponent.paralyzedLeft = 1000.0
            game.run(20.0)
            return game.player.hitsLanded
        }
        // Con 0 nunca acierta; con 100, siempre que dispara.
        assertEquals(0, hits(0.0, 1))
        val all = hits(100.0, 1)
        assertTrue(all > 5, "acierta: $all")
        // Con 50, más o menos la mitad.
        val half = (1..6).sumOf { hits(50.0, it) }.toDouble() / (6 * all)
        assertTrue(half in 0.3..0.7, "la mitad: $half")
    }

    @Test
    fun lightHitsRaiseConfidenceByGrowingStepsAndTheExtraIsSpentAsACritical() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.flash), harmless(), Random(1))
        val rival = game.opponent
        rival.health = 10_000.0
        fun hit(): Double {
            val before = rival.health
            game.shootRival(PetSkillsCatalog.flash)
            return before - rival.health
        }
        val base = DuelBalance.HIT_DAMAGE
        // 1.º acierto: daño normal y la confianza sube 5 (105: 5 % de extra).
        assertEquals(base, hit(), 1e-9)
        assertEquals(105.0, game.player.confidence, 1e-9)
        assertEquals(0.05, game.player.lightExtra, 1e-9)
        // 2.º: crítico × 1,05; gasta el extra (100) y vuelve a subir, ahora +10 → 110.
        assertEquals(base * 1.05, hit(), 1e-9)
        assertEquals(110.0, game.player.confidence, 1e-9)
        // 3.º: crítico × 1,10 → 100 + 15 = 115; 4.º: × 1,15 → 120. Sin tope.
        assertEquals(base * 1.10, hit(), 1e-9)
        assertEquals(115.0, game.player.confidence, 1e-9)
        assertEquals(base * 1.15, hit(), 1e-9)
        assertEquals(120.0, game.player.confidence, 1e-9)
        // La próxima subida será de +25.
        assertEquals(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + 4 * DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP, game.player.lightGain, 1e-9)
        // Lo que no es de luz no sube la confianza.
        val other = DuelGame(fighter(skill = PetSkillsCatalog.earthRock), harmless(), Random(1))
        other.shootRival(PetSkillsCatalog.earthRock)
        assertEquals(100.0, other.player.confidence, 1e-9)
    }

    @Test
    fun heatLaserSetsTheEdgeOnFireForAWhileBurningWhoTouchesIt() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.heatLaser), harmless(), Random(1))
        for (f in game.flyers) f.paralyzedLeft = 1e9
        val rules = PetSkillsCatalog.heatLaser.special as HeatLaserSkill
        game.player.x = 200.0; game.player.y = 200.0
        game.opponent.x = game.width - 300.0; game.opponent.y = game.height - 100.0
        // Un láser que llega al borde derecho: deja una zona de fuego ahí.
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.heatLaser, game.width - 2.0, 300.0, 600.0, 0.0)
        game.update(1.0 / 60)
        val zone = game.fireZones.single()
        assertEquals(game.width, zone.x, 1e-6)
        // El láser no se corta en el borde: sigue de largo (sin dejar más zonas) hasta que su haz sale
        // entero de la pantalla, y entonces desaparece.
        val laser = game.shots.single()
        assertTrue(laser.leaving)
        game.update(1.0 / 60)
        assertEquals(1, game.fireZones.size)
        game.run(game.birdSize * DuelBalance.HEAT_LASER_TRAIL_BIRDS / DuelBalance.SHOT_SPEED + 0.1)
        assertTrue(laser !in game.shots)
        // El rival entra en ella: se quema (y no vuelve a quemarle hasta pasado su intervalo).
        game.opponent.x = zone.x - game.birdSize * 0.3; game.opponent.y = zone.y
        game.update(1.0 / 60)
        assertTrue(game.opponent.isBurning)
        val hits = game.player.hitsLanded
        game.update(rules.hitCooldown / 2)
        assertEquals(hits, game.player.hitsLanded)
        // Se apaga al cabo de su tiempo.
        game.opponent.x = 300.0
        game.run(rules.zoneSeconds)
        assertTrue(game.fireZones.isEmpty())
    }

    @Test
    fun lightSpearMarksWithALaserAndThenFiresARainbowBeamThatHitsOnce() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.lightSpear), fighter(skill = PetSkillsCatalog.earthRock), Random(1))
        val me = game.player
        val rival = game.opponent
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0 }
        rival.paralyzedLeft = 1e9
        me.x = 200.0; me.y = 450.0
        rival.x = 900.0; rival.y = 450.0
        // Con extra de luz a tope (200 de confianza: 100 % de absorber).
        me.confidence = 2 * me.fighter.stats.maxConfidence
        me.cooldown = 0.0
        game.update(1.0 / 60)
        // Primero, el láser: ningún proyectil todavía.
        assertEquals(1, game.aimLasers.size)
        assertTrue(game.shots.none { it.owner == DuelSide.Player })
        me.paralyzedLeft = 1e9 // que no vuelva a disparar
        // Un proyectil del rival que cruza el láser: absorbido (desaparece y carga el rayo).
        val enemyShot = DuelShot(DuelSide.Opponent, PetSkillsCatalog.earthRock, 550.0, 452.0, -1.0, 0.0)
        game.shots += enemyShot
        game.update(1.0 / 60)
        assertTrue(enemyShot !in game.shots, "absorbido por el láser")
        val laser = game.aimLasers.single()
        assertTrue(laser.charged)
        // Mientras apunta, su pájaro se queda quieto y el láser persigue al rival.
        me.vx = 300.0
        rival.y = 150.0
        game.update(1.0 / 60)
        assertEquals(200.0, me.x, 1e-9)
        assertEquals(kotlin.math.atan2(150.0 - 450.0, 900.0 - 200.0), laser.angle, 1e-9)
        rival.y = 450.0
        me.vx = 0.0
        // No hace daño mientras es láser.
        val health = rival.health
        val seconds = (PetSkillsCatalog.lightSpear.special as LightBeamSkill).aimSeconds
        var t = 3.0 / 60
        while (game.aimLasers.isNotEmpty()) {
            game.update(1.0 / 60)
            t += 1.0 / 60
        }
        assertEquals(seconds, t, 2.0 / 60)
        assertEquals(health, rival.health, 1e-9)
        // Sale el rayo arcoíris, cargado.
        val beam = game.shots.single { it.beam }
        assertTrue(beam.isCharged && beam.absorbed > 0.0)
        // Golpea una vez y sigue (no se gasta).
        while (!beam.beamHit && beam in game.shots) game.update(1.0 / 60)
        assertTrue(beam.beamHit && beam in game.shots, "golpea y sigue")
        val afterHit = rival.health
        assertTrue(afterHit < health)
        repeat(20) { game.update(1.0 / 60) }
        assertTrue(rival.health >= afterHit - 1e-9 || rival.isBleeding || rival.isBurning, "a cada uno, una sola vez")
        // Al salir de la pantalla, la estela se apaga y desaparece.
        while (beam.fadeLeft < 0.0) game.update(1.0 / 60)
        game.run(DuelBalance.LIGHT_BEAM_FADE_SECONDS + 0.05)
        assertTrue(beam !in game.shots)
    }

    @Test
    fun theRainbowTrailHitsWhoeverFliesIntoIt() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.lightSpear), fighter(skill = PetSkillsCatalog.earthRock), Random(1))
        val rival = game.opponent
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 1e9 }
        game.player.x = 100.0; game.player.y = 100.0
        rival.x = 600.0; rival.y = 700.0
        val beam = DuelShot(DuelSide.Player, PetSkillsCatalog.lightSpear, 200.0, 450.0, 600.0, 0.0, beam = true)
        game.shots += beam
        // La cabeza pasa de largo; el rival se mete luego en la estela, ya por detrás.
        while (beam.x < 200.0 + game.birdSize * 3) game.update(1.0 / 60)
        val health = rival.health
        rival.x = beam.x - game.birdSize * 2; rival.y = 450.0
        game.update(1.0 / 60)
        assertTrue(rival.health < health, "la estela golpea")
        assertTrue(beam.beamHit)
        // Más allá del largo de la estela (DuelBalance.LIGHT_BEAM_TRAIL_BIRDS) ya no hay estela.
        val game2 = DuelGame(fighter(skill = PetSkillsCatalog.lightSpear), fighter(skill = PetSkillsCatalog.earthRock), Random(1))
        for (f in game2.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 1e9 }
        game2.player.x = 100.0; game2.player.y = 100.0
        game2.opponent.x = 600.0; game2.opponent.y = 700.0
        val beam2 = DuelShot(DuelSide.Player, PetSkillsCatalog.lightSpear, 20.0, 450.0, 600.0, 0.0, beam = true)
        game2.shots += beam2
        while (beam2.x < 20.0 + game2.birdSize * (DuelBalance.LIGHT_BEAM_TRAIL_BIRDS + 2)) game2.update(1.0 / 60)
        val health2 = game2.opponent.health
        game2.opponent.x = beam2.x - game2.birdSize * (DuelBalance.LIGHT_BEAM_TRAIL_BIRDS + 1); game2.opponent.y = 450.0
        game2.update(1.0 / 60)
        assertEquals(health2, game2.opponent.health, 1e-9)
    }

    @Test
    fun theRainbowBeamAbsorbsWithItsWholeTrail() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.lightSpear), fighter(skill = PetSkillsCatalog.earthRock), Random(1))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 1e9 }
        game.player.x = 100.0; game.player.y = 100.0
        game.opponent.x = 600.0; game.opponent.y = 700.0
        // Extra de luz a tope: absorbe seguro.
        game.player.confidence = 2 * game.player.fighter.stats.maxConfidence
        val beam = DuelShot(DuelSide.Player, PetSkillsCatalog.lightSpear, 200.0, 450.0, 600.0, 0.0, beam = true)
        game.shots += beam
        while (beam.x < 200.0 + game.birdSize * 3) game.update(1.0 / 60)
        // Un proyectil enemigo quieto sobre la estela, ya por detrás de la cabeza.
        val enemyShot = DuelShot(DuelSide.Opponent, PetSkillsCatalog.earthRock, beam.x - game.birdSize * 2, 450.0, 0.0, 0.0)
        game.shots += enemyShot
        game.update(1.0 / 60)
        assertTrue(enemyShot !in game.shots, "absorbido por la estela")
        assertTrue(beam.isCharged && beam.absorbed > 0.0)
    }

    @Test
    fun darknessAttacksGrowAsTheEnemyLosesConfidence() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.nightmare), harmless(), Random(1))
        val me = game.player
        val rival = game.opponent
        val max = rival.fighter.stats.maxConfidence
        // +0,5 % de tamaño por cada 1 % de confianza que le falta al enemigo.
        rival.confidence = max
        assertEquals(1.0, game.darkGrowth(me, PetSkillsCatalog.nightmare), 1e-9)
        rival.confidence = max * 0.5
        assertEquals(1.25, game.darkGrowth(me, PetSkillsCatalog.nightmare), 1e-9)
        rival.confidence = max * DuelBalance.MIN_CONFIDENCE_FRACTION
        assertEquals(1.4, game.darkGrowth(me, PetSkillsCatalog.nightmare), 1e-9)
        // Solo la oscuridad.
        assertEquals(1.0, game.darkGrowth(me, PetSkillsCatalog.earthRock), 1e-9)
        // Así salen sus proyectiles, conos y áreas.
        me.paralyzedLeft = 0.0
        rival.paralyzedLeft = 1e9
        for (skill in listOf(PetSkillsCatalog.nightmare, PetSkillsCatalog.darkCone, PetSkillsCatalog.shadows)) {
            val g = DuelGame(fighter(skill = skill), harmless(), Random(2))
            g.opponent.paralyzedLeft = 1e9
            g.opponent.confidence = g.opponent.fighter.stats.maxConfidence * 0.5
            g.player.cooldown = 0.0
            g.player.manualCooldown = 0.0
            g.update(1.0 / 60)
            val size = g.shots.firstOrNull()?.sizeFactor ?: g.cones.firstOrNull()?.size ?: g.blasts.firstOrNull()?.size
            assertEquals(1.25, assertNotNull(size, skill.name), 1e-9, skill.name)
        }
    }

    @Test
    fun nightmareFliesBackTowardsWhereItsCasterWasAndCatchingItMakesTheNextAttackCritical() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.nightmare), harmless(), Random(1))
        game.player.paralyzedLeft = 1e9
        game.opponent.paralyzedLeft = 1e9
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 900.0; game.opponent.y = 450.0
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.nightmare, game.opponent.x - 30.0, game.opponent.y, 600.0, 0.0)
        game.update(1.0 / 60)
        // Ha golpeado y vuelve en línea recta hacia donde estaba su dueño al impactar.
        val bat = game.shots.single()
        assertTrue(bat.returning)
        assertTrue(bat.vx < 0.0)
        assertEquals(0.0, bat.vy, 1e-9)
        game.run(2.0)
        assertTrue(game.shots.isEmpty(), "atrapada")
        assertTrue(game.player.nightmareCrit)

        // Se gasta con el siguiente ataque lanzado, que sale crítico.
        game.player.paralyzedLeft = 0.0
        game.player.cooldown = 0.0
        game.update(1.0 / 60)
        assertFalse(game.player.nightmareCrit, "gastado al lanzar")
        assertTrue(game.shots.single().critical)

        // El crítico: tanto daño de más como confianza le falta al enemigo (al 20 %, +80 %).
        game.shots.clear()
        val rival = game.opponent
        rival.confidence = rival.fighter.stats.maxConfidence * 0.2
        val before = rival.health
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.darkOrb, rival.x, rival.y, 1.0, 0.0).also { it.critical = true }
        game.update(1e-4)
        val critHit = before - rival.health
        val before2 = rival.health
        game.shootRival(PetSkillsCatalog.darkOrb)
        val normalHit = before2 - rival.health
        assertEquals(normalHit * 1.8, critHit, 1e-6)
    }

    @Test
    fun nightmareKeepsGoingAndFadesAtTheEdgeIfItsCasterIsNoLongerThere() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.nightmare), harmless(), Random(1))
        game.player.paralyzedLeft = 1e9
        game.opponent.paralyzedLeft = 1e9
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 900.0; game.opponent.y = 450.0
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.nightmare, game.opponent.x - 30.0, game.opponent.y, 600.0, 0.0)
        game.update(1.0 / 60)
        // El pájaro se ha ido: la Pesadilla no lo sigue, pasa de largo y sigue hasta el borde.
        game.player.x = 300.0; game.player.y = 100.0
        game.run(1.0)
        val bat = game.shots.single()
        assertTrue(bat.x < 300.0, "ha pasado el punto")
        game.run(1.5)
        assertTrue(game.shots.isEmpty(), "se deshace en el borde")
        assertFalse(game.player.nightmareCrit)
    }

    @Test
    fun galeGrowsWhereItWasCastThenFliesAtTheRivalsCurrentPosition() {
        val rules = PetSkillsCatalog.gale.special as GaleSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.gale), harmless(), Random(1))
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 1200.0; game.opponent.y = 200.0
        game.opponent.paralyzedLeft = 1e9
        game.player.cooldown = 0.0
        game.update(1.0 / 60)
        val whirl = game.shots.single()
        // Nace quieto donde estaba el pájaro, pequeño, y no golpea mientras crece.
        assertEquals(0.0, hypot(whirl.vx, whirl.vy))
        assertEquals(game.player.x, whirl.x, 1e-9)
        assertEquals(game.player.y, whirl.y, 1e-9)
        assertFalse(whirl.canHit)
        val bornX = whirl.x
        val small = whirl.sizeFactor
        game.player.paralyzedLeft = 1e9 // que no lance otro mientras tanto
        game.run(rules.chargeSeconds / 2)
        assertTrue(whirl.sizeFactor > small, "crece")
        assertEquals(bornX, whirl.x, 1e-9)
        assertEquals(0.0, hypot(whirl.vx, whirl.vy), "sigue quieto")
        // El enemigo se ha movido: sale hacia donde está al acabar de crecer, al máximo de grande.
        game.opponent.x = 1200.0; game.opponent.y = 750.0
        game.run(rules.chargeSeconds / 2 + 0.05)
        assertEquals(rules.maxSize, whirl.sizeFactor, 1e-9)
        assertTrue(whirl.canHit)
        assertTrue(whirl.vx > 0.0 && whirl.vy > 0.0, "va hacia la nueva posición")
    }

    @Test
    fun galePullsANearbyRivalTowardsItsCentreButNotAFarOne() {
        val rules = PetSkillsCatalog.gale.special as GaleSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.gale), harmless(), Random(1))
        game.player.paralyzedLeft = 1e9
        game.opponent.paralyzedLeft = 1e9
        val whirl = DuelShot(DuelSide.Player, PetSkillsCatalog.gale, 600.0, 450.0, 0.0, 0.0, sizeFactor = rules.maxSize, canHit = false)
            .also { it.chargeLeft = 0.5; it.launchSpeed = 600.0 }
        game.shots += whirl
        val reach = game.birdSize * DuelBalance.HIT_RADIUS_FRACTION * rules.maxSize * rules.pullRadiusFactor + game.hitRadiusOf(game.opponent)
        // Cerca: lo acerca al centro.
        game.opponent.x = 600.0 + reach * 0.5; game.opponent.y = 450.0
        val before = game.opponent.x
        game.update(1.0 / 60)
        assertTrue(game.opponent.x < before, "atraído")
        // Fuera de la zona: nada.
        game.opponent.x = 600.0 + reach * 1.1
        val far = game.opponent.x
        game.update(1.0 / 60)
        assertEquals(far, game.opponent.x, 1e-9)
    }

    @Test
    fun crimsonCharmPullsTheRivalTowardsItsCaster() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.bloodCharm), harmless(), Random(1))
        game.player.paralyzedLeft = 1e9
        val rival = game.opponent
        game.player.x = 300.0; game.player.y = 450.0
        rival.x = 900.0; rival.y = 450.0
        // El rival se aleja hacia arriba a la derecha.
        rival.vx = 200.0; rival.vy = -200.0
        val speed = hypot(rival.vx, rival.vy)
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.bloodCharm, rival.x - 30.0, rival.y, 600.0, 0.0)
        game.update(1.0 / 60)
        assertTrue(rival.isCharmed, "hechizado")
        assertTrue(rival.isBleeding, "y le roban vida")
        game.update(1.0 / 60)
        // Vuela hacia quien lo hechizó, a su misma velocidad.
        val towards = (game.player.x - rival.x) * rival.vx + (game.player.y - rival.y) * rival.vy
        assertTrue(towards > 0.0, "va hacia el vampiro")
        assertEquals(speed, hypot(rival.vx, rival.vy), 1e-6)
        assertTrue(rival.vx < 0.0)
        // Dura lo suyo (CharmSkill.seconds) y se acaba: entonces sale volando lejos de quien lo
        // atraía (dentro de los 180° contrarios), a la misma velocidad.
        val seconds = (PetSkillsCatalog.bloodCharm.special as CharmSkill).seconds
        var t = 2.0 / 60
        while (rival.isCharmed) {
            game.update(1.0 / 60)
            t += 1.0 / 60
        }
        assertEquals(seconds, t, 2.0 / 60)
        val away = (rival.x - game.player.x) * rival.vx + (rival.y - game.player.y) * rival.vy
        assertTrue(away >= 0.0, "se aleja")
        assertEquals(speed, hypot(rival.vx, rival.vy), 1e-6)
        // Al llegar a él (chocar), el hechizo se rompe.
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.bloodCharm, rival.x - 30.0, rival.y, 600.0, 0.0)
        game.update(1.0 / 60)
        assertTrue(rival.isCharmed)
        game.player.bumpCooldown = 0.0; rival.bumpCooldown = 0.0
        game.player.x = rival.x + 10.0; game.player.y = rival.y
        game.update(1.0 / 60)
        assertFalse(rival.isCharmed, "roto al chocar")
    }

    @Test
    fun sandSpreadsAsItTravelsGrowingItsHitBoxAndLosingDamage() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.sand), harmless(), Random(1))
        for (f in game.flyers) f.paralyzedLeft = 1e9
        val rules = PetSkillsCatalog.sand.special as SandSkill
        game.player.x = 100.0; game.player.y = 100.0
        game.opponent.x = game.width - 100.0; game.opponent.y = game.height - 100.0
        val speed = 600.0
        val shot = DuelShot(DuelSide.Player, PetSkillsCatalog.sand, 200.0, game.height / 2, speed, 0.0, canHit = false)
        game.shots += shot
        // Al salir, tamaño y daño normales.
        assertEquals(1.0, game.sandSize(shot), 1e-9)
        // A mitad de su recorrido de apertura, a medias.
        game.update(game.birdSize * rules.spreadBirds / 2 / speed)
        assertEquals(1 + (rules.maxSize - 1) / 2, game.sandSize(shot), 1e-6)
        // Pasado su recorrido, se queda en lo máximo.
        game.update(game.birdSize * rules.spreadBirds / speed)
        if (shot in game.shots) assertEquals(rules.maxSize, game.sandSize(shot), 1e-9)
        // Daño: un Arenal que acaba de salir hace el golpe entero; uno ya abierto, × minDamage.
        fun damageOf(traveledSeconds: Double): Double {
            val g = DuelGame(fighter(skill = PetSkillsCatalog.sand), harmless(), Random(1))
            for (f in g.flyers) f.paralyzedLeft = 1e9
            g.player.x = 100.0; g.player.y = 100.0
            g.opponent.x = 900.0; g.opponent.y = 450.0
            val s = DuelShot(DuelSide.Player, PetSkillsCatalog.sand, 870.0, 450.0, speed, 0.0).also { it.age = traveledSeconds }
            g.shots += s
            val before = g.opponent.health
            g.update(1.0 / 60)
            return before - g.opponent.health
        }
        val fresh = damageOf(0.0)
        val spread = damageOf(game.birdSize * rules.spreadBirds * 2 / speed)
        assertTrue(fresh > 0.0)
        assertEquals(fresh * rules.minDamage, spread, fresh * 0.02)
    }

    @Test
    fun sandGivesTheEarthResistanceAndNoLongerBlinds() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.sand), harmless(), Random(1))
        game.player.paralyzedLeft = 1e9
        val rival = game.opponent
        game.player.x = 300.0; game.player.y = 450.0
        rival.x = 900.0; rival.y = 450.0
        val chance = rival.hitChance
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.sand, rival.x - 30.0, rival.y, 600.0, 0.0)
        game.update(1.0 / 60)
        // El efecto de la tierra: ganas resistencia; el rival sigue acertando como antes (ya no ciega).
        assertTrue(game.player.resistance > 0.0, "resistencia de la tierra")
        assertEquals(chance, rival.hitChance, 1e-9)
    }

    @Test
    fun iceNeedleShardsDoNotSoakAgainTheRivalTheyCameOutOf() {
        // Vuele hacia donde vuele el rival, no vuelve a tocar al instante las esquirlas que salen de él
        // (antes, casi cada aguja que acertaba lo enfriaba dos veces).
        val again = mutableListOf<Int>()
        for (degrees in 0 until 360 step 15) {
            val game = DuelGame(fighter(skill = PetSkillsCatalog.iceNeedle), harmless(), Random(1))
            game.player.paralyzedLeft = 1e9
            val rival = game.opponent
            game.player.x = 200.0; game.player.y = 200.0
            rival.x = 700.0; rival.y = 450.0
            val angle = degrees * PI / 180
            rival.vx = cos(angle) * DuelBalance.MAX_SPEED; rival.vy = sin(angle) * DuelBalance.MAX_SPEED
            game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.iceNeedle, rival.x - 30.0, rival.y, 600.0, 0.0)
            game.update(1.0 / 30)
            if (game.shots.count { it.shard } != 2) continue
            repeat(15) { game.update(1.0 / 30) }
            if (game.shots.count { it.shard } < 2) again += degrees
        }
        assertTrue(again.isEmpty(), "le vuelven a dar volando a $again grados")
    }

    @Test
    fun iceNeedleSplitsIntoShardsThatSoakWithoutDamage() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.iceNeedle), harmless(), Random(1))
        for (f in game.flyers) f.paralyzedLeft = 1e9
        val rival = game.opponent
        game.player.x = 200.0; game.player.y = 200.0
        rival.x = 800.0; rival.y = 400.0
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.iceNeedle, rival.x - 30.0, rival.y, 600.0, 0.0)
        game.update(1.0 / 60)
        val shards = game.shots.filter { it.shard }
        assertEquals(2, shards.size, "se parte en dos")
        assertTrue(shards.any { it.vy > 0 } && shards.any { it.vy < 0 }, "una a cada lado")
        // No le vuelven a dar al que golpeó mientras salen de él.
        val health = rival.health
        game.update(1.0 / 60)
        assertEquals(health, rival.health, 1e-9)
        // Un enemigo que choca con una esquirla: enfriado, sin daño.
        rival.slowLeft = 0.0
        val shard = shards.first()
        rival.x = shard.x + 1.0; rival.y = shard.y
        shard.ignore = null
        game.update(1.0 / 60)
        assertEquals(health, rival.health, 1e-9, "sin daño")
        assertTrue(rival.isSlowed, "enfriado")
        assertTrue(shard !in game.shots)
        // La otra llega al borde y se queda clavada ahí (IceNeedleSkill.stuckSeconds); quien la toque, enfriado.
        val other = shards.last()
        rival.x = 600.0; rival.y = 450.0
        var steps = 0
        while (other.stuckLeft <= 0.0 && steps++ < 300) game.update(1.0 / 60)
        assertTrue(other in game.shots && other.stuckLeft > 0.0, "clavada")
        val near = game.birdSize * DuelBalance.SHARD_STUCK_INSET_FRACTION + 1.0
        assertTrue(other.x <= near || other.x >= game.width - near || other.y <= near || other.y >= game.height - near, "junto al borde")
        val (sx, sy) = other.x to other.y
        game.update(1.0)
        assertEquals(sx, other.x, 1e-9, "no se mueve")
        assertEquals(sy, other.y, 1e-9)
        rival.slowLeft = 0.0
        rival.x = sx; rival.y = sy
        game.update(1.0 / 60)
        assertTrue(rival.isSlowed && other !in game.shots, "enfría y se gasta")
        assertEquals(health, rival.health, 1e-9)
        // Sin que nadie la toque, desaparece a los IceNeedleSkill.stuckSeconds (30 s).
        val lone = DuelShot(DuelSide.Player, PetSkillsCatalog.iceNeedle, 1.0, 1.0, -600.0, 0.0, shard = true)
        rival.x = 600.0; rival.y = 450.0
        game.shots += lone
        game.update(1.0 / 60)
        assertTrue(lone.stuckLeft > 0.0)
        val stuck = (PetSkillsCatalog.iceNeedle.special as IceNeedleSkill).stuckSeconds
        game.run(stuck - 0.2)
        assertTrue(lone in game.shots, "aún clavada")
        game.run(0.3)
        assertTrue(lone !in game.shots)
    }

    @Test
    fun megasparkIsARayFromTheEdgeToItsOwnerThatHitsWithItsHead() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.megaspark), harmless(), Random(1))
        val me = game.player
        val rival = game.opponent
        rival.paralyzedLeft = 1e9
        me.x = game.width * 0.25; me.y = game.height / 2
        rival.x = game.width * 0.6; rival.y = game.height / 2
        var ray: DuelShot? = null
        repeat(600) { if (ray == null) { game.update(1.0 / 60); ray = game.shots.firstOrNull { it.ray } } }
        val r = ray!!
        me.paralyzedLeft = 1e9 // quieto: la cabeza va recta hacia él
        // Sale del borde de la derecha (detrás del rival, en línea con él), hacia su dueño, a la
        // velocidad de un proyectil.
        assertTrue(r.startX > game.width - 5.0, "sale del borde: ${r.startX}")
        assertTrue(r.vx < 0.0)
        assertEquals(DuelBalance.SHOT_SPEED * DuelBalance.MEGASPARK_SPEED_FACTOR, hypot(r.vx, r.vy), 1e-6)
        var steps = 0
        while (rival.health >= 100.0 && steps++ < 200) game.update(1.0 / 60)
        assertTrue(rival.health < 100.0, "le golpea")
        assertTrue(r !in game.shots, "golpear lo acaba")
    }

    @Test
    fun megasparkStaysOnCooldownUntilItsRayReachesItsOwner() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.megaspark), harmless(), Random(1))
        val me = game.player
        game.opponent.paralyzedLeft = 1e9
        var ray: DuelShot? = null
        repeat(600) { if (ray == null) { game.update(1.0 / 60); ray = game.shots.firstOrNull { it.ray } } }
        val left = me.cooldown
        // Mientras el rayo viaja, la recarga no corre y no sale otro.
        while (ray!! in game.shots) {
            assertEquals(left, me.cooldown, 1e-9)
            assertEquals(1, game.shots.count { it.ray })
            game.update(1.0 / 60)
        }
        game.update(0.1)
        assertTrue(me.cooldown < left, "al llegar, empieza a recargarse")
    }

    @Test
    fun megasparkTrailHitsEndsTheRayAndItBouncesOffItsOwnerIfItMisses() {
        val game = DuelGame(
            fighter(skill = PetSkillsCatalog.megaspark),
            harmless(), Random(1),
        )
        val me = game.player
        val rival = game.opponent
        for (f in game.flyers) f.paralyzedLeft = 1e9
        me.x = game.width * 0.25; me.y = game.height / 2
        rival.x = game.width * 0.6; rival.y = game.height / 2
        // El trazo pasa por el rival aunque la cabeza ya lo haya dejado atrás: le golpea y el rayo se acaba.
        val hit = DuelShot(DuelSide.Player, PetSkillsCatalog.megaspark, game.width - 2.0, me.y, -600.0, 0.0, bouncesLeft = 1, ray = true)
        hit.x = game.width * 0.4
        game.shots += hit
        game.update(1.0 / 60)
        assertTrue(rival.health < 100.0, "el trazo golpea")
        assertTrue(hit !in game.shots, "golpear lo acaba")
        // Uno que falla llega a su dueño y rebota en él: sale hacia fuera desde el pájaro.
        val miss = DuelShot(DuelSide.Player, PetSkillsCatalog.megaspark, game.width - 2.0, 100.0, -600.0, 0.0, bouncesLeft = 1, canHit = false, ray = true)
        game.shots += miss
        var steps = 0
        while (miss.inbound && steps++ < 300) game.update(1.0 / 60)
        assertTrue(!miss.inbound && miss in game.shots, "rebota en su dueño")
        assertEquals(0, miss.bouncesLeft)
        assertEquals(me.x, miss.trailX, 1e-6)
    }

    @Test
    fun airHitsGiveFlightSpeedAndElectricHitsGiveAttackSpeedAndParalyze() {
        // Sin daño, para que el rival no muera antes de llegar al tope.
        val game = DuelGame(fighter(skill = PetSkillsCatalog.megaspark, damage = 0.0), harmless(), Random(1))
        val cooldown = game.player.cooldownOf(PetSkillsCatalog.megaspark)!!
        // Aire: velocidad de vuelo, no de ataque.
        game.shootRival(PetSkillsCatalog.airGust)
        game.shootRival(PetSkillsCatalog.blizzard)
        assertEquals(2 * DuelBalance.AIR_FLIGHT_PER_HIT, game.player.flightHaste, 1e-9)
        assertEquals(0.0, game.player.attackHaste)
        assertEquals(cooldown, game.player.cooldownOf(PetSkillsCatalog.megaspark)!!, 1e-9)
        // Electricidad: velocidad de ataque (recarga antes) y paraliza 0,2 s.
        game.shootRival(PetSkillsCatalog.electricBolt)
        assertEquals(DuelBalance.ELECTRIC_ATTACK_PER_HIT, game.player.attackHaste, 1e-9)
        assertEquals(cooldown / (1 + DuelBalance.ELECTRIC_ATTACK_PER_HIT), game.player.cooldownOf(PetSkillsCatalog.megaspark)!!, 1e-9)
        assertEquals(DuelParalysis.Shocked, game.opponent.paralysis)
        assertEquals(0.2, game.opponent.paralyzedLeft, 1e-3)
        // Con su tope.
        repeat(50) {
            game.shootRival(PetSkillsCatalog.airGust)
            game.shootRival(PetSkillsCatalog.electricBolt)
        }
        assertEquals(DuelBalance.AIR_FLIGHT_MAX, game.player.flightHaste, 1e-9)
        assertEquals(DuelBalance.ELECTRIC_ATTACK_MAX, game.player.attackHaste, 1e-9)
        // Lo que no es de aire ni electricidad no da nada.
        val earth = DuelGame(fighter(), harmless(), Random(1))
        earth.shootRival(PetSkillsCatalog.stone)
        assertEquals(0.0, earth.player.flightHaste)
        assertEquals(0.0, earth.player.attackHaste)
    }

    @Test
    fun theTornadoPullsTheRivalTowardsItsCenterAndThenEnds() {
        val rules = PetSkillsCatalog.tornado.special as TornadoSkill
        val game = DuelGame(fighter(manual = PetSkillsCatalog.tornado), harmless(), Random(2))
        game.run(1.1)
        val rival = game.opponent
        rival.paralyzedLeft = 100.0
        val (cx, cy) = game.width / 2 to game.height / 2
        rival.x = cx + game.birdSize * rules.radiusFraction * 0.8
        rival.y = cy
        game.player.manualCooldown = 0.0
        assertTrue(game.tapManual(cx, cy))
        val before = hypot(rival.x - cx, rival.y - cy)
        game.update(0.5)
        assertTrue(hypot(rival.x - cx, rival.y - cy) < before, "lo atrae")
        game.run(rules.seconds)
        assertTrue(game.tornadoes.isEmpty(), "dura ${rules.seconds} s")
    }

    @Test
    fun waterSoaksInTicksGainingATickPerHitAndAddsUpWhatWasLeft() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.tide, damage = 0.0), harmless(), Random(1))
        for (f in game.flyers) f.bumpCooldown = 1e9
        game.shootRival(PetSkillsCatalog.tide)
        val o = game.opponent
        // Un golpe: −30 % de vuelo y de ataque, 12 ticks (3 s).
        assertEquals(0.7, o.flightFactor, 1e-9)
        assertEquals(3.0, o.slowSeconds, 1e-9)
        val ratio = o.attackSpeedRatio
        // Se pasa a ticks de 0,25 s: tras un tick le queda 11/12.
        o.slowLeft = 3.0 - 0.25
        assertEquals(1 - 0.3 * 11 / 12, o.flightFactor, 1e-9)
        assertTrue(o.attackSpeedRatio > ratio, "el ataque también se recupera")
        o.slowLeft = 0.0
        assertEquals(1.0, o.flightFactor, 1e-9, "sin parte permanente")
        // Los frenos se suman: con el primero a medias (−15 %), otro golpe lo deja en −45 %.
        game.player.waterHits = 0 // 12 ticks: a la mitad le quedan 6
        game.shootRival(PetSkillsCatalog.waterSlow)
        o.slowLeft = o.slowSeconds / 2
        assertEquals(0.85, o.flightFactor, 1e-9)
        game.shootRival(PetSkillsCatalog.waterSlow)
        assertEquals(0.55, o.flightFactor, 1e-9)
        // Con más, el freno se queda en el tope (−50 %). Cada acierto anterior suma un tick al
        // siguiente, y sus ticks se suman a los que quedaban (13 + 14 + … + 20 = 132 ticks, 33 s).
        o.slowLeft = 0.0
        repeat(6) { game.shootRival(PetSkillsCatalog.waterSlow) }
        assertEquals(1 - DuelBalance.WATER_MAX_SLOW, o.flightFactor, 1e-9)
        o.slowLeft = 0.0
        game.player.waterHits = 1 // como tras el primer golpe
        repeat(8) { game.shootRival(PetSkillsCatalog.waterSlow) }
        assertEquals((13..20).sum() * DuelBalance.DOT_TICK_SECONDS, o.slowSeconds, 1e-9)
        assertEquals(9, game.player.waterHits)
    }

    @Test
    fun airHitsSpeedUpOnlyTheAirShots() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.airGust, damage = 0.0), harmless(), Random(1))
        game.player.bumpCooldown = 1e9
        repeat(4) { game.shootRival(PetSkillsCatalog.airGust) }
        // Cuatro golpes de aire: +20 % de vuelo y +20 % de proyectil.
        assertEquals(0.2, game.player.projectileHaste, 1e-9)
        assertEquals(game.player.flightHaste, game.player.projectileHaste, 1e-9)
        game.shots.clear()
        game.player.cooldown = 0.0
        game.update(1e-4)
        val air = game.shots.first { it.owner == DuelSide.Player }
        assertEquals(DuelBalance.SHOT_SPEED * 1.2, hypot(air.vx, air.vy), 1e-6)
    }

    @Test
    fun whenTimeRunsOutTheOneWithMoreHealthWins() {
        val game = DuelGame(harmless(), harmless(), Random(1))
        game.opponent.health = 40.0
        game.player.health = 60.0
        game.update(DuelBalance.FIGHT_TIME_LIMIT_SECONDS - 1.0)
        assertTrue(!game.finished, "aún queda tiempo")
        game.update(1.0)
        assertEquals(DuelSide.Player, game.winner)
        val other = DuelGame(harmless(), harmless(), Random(1))
        other.player.health = 30.0
        other.run(DuelBalance.FIGHT_TIME_LIMIT_SECONDS + 1.0)
        assertEquals(DuelSide.Opponent, other.winner)
    }

    @Test
    fun lightShotsAlsoBreakFallingMeteorsButNotHalos() {
        val game = DuelGame(harmless(), fighter(damage = 0.0, skill = PetSkillsCatalog.drain), Random(1))
        for (f in game.flyers) f.paralyzedLeft = 100.0
        game.player.x = 50.0; game.player.y = 50.0
        game.opponent.x = game.width / 2; game.opponent.y = game.height / 2
        // Un meteorito que cae: se rompe donde está en ese momento.
        val meteor = DuelMeteor(DuelSide.Opponent, PetSkillsCatalog.meteorShower, 600.0, 600.0)
        game.meteors += meteor
        game.player.confidence = 200.0
        val (mx, my) = game.meteorPosition(meteor)
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.flash, mx, my, 0.0, 0.0)
        game.update(1e-4)
        assertTrue(meteor !in game.meteors, "el meteorito se rompe")
    }

    @Test
    fun shortRangeShotsFadeAtTheirRangeAndTheRestAtTheScreenEdge() {
        val game = DuelGame(harmless(), harmless(), Random(1))
        for (f in game.flyers) f.paralyzedLeft = 100.0
        // Pájaros fuera del camino de los disparos.
        game.player.x = 60.0; game.player.y = 60.0
        game.opponent.x = 60.0; game.opponent.y = game.height - 60.0
        val y = game.height / 2
        val short = DuelShot(DuelSide.Player, PetSkillsCatalog.fireTongues, 100.0, y, DuelBalance.PROJECTILE_SPEED, 0.0)
        val long = DuelShot(DuelSide.Player, PetSkillsCatalog.heatLaser, 100.0, y + 100, DuelBalance.PROJECTILE_SPEED, 0.0)
        game.shots += listOf(short, long)
        val range = game.birdSize * DuelBalance.SHORT_RANGE_FRACTION
        // Justo antes de su alcance sigue; justo después, se ha apagado.
        game.update((range - 10) / DuelBalance.PROJECTILE_SPEED)
        assertTrue(short in game.shots)
        game.update(20 / DuelBalance.PROJECTILE_SPEED)
        assertTrue(short !in game.shots, "el de corto alcance se apaga")
        assertTrue(long in game.shots, "el de largo alcance sigue")
        // El de largo alcance llega hasta el borde y ahí se pierde (el Láser de calor sigue de largo
        // sin golpear, solo para que su haz salga de la pantalla).
        game.update((game.width - long.x - 5) / DuelBalance.PROJECTILE_SPEED)
        assertTrue(long in game.shots && !long.leaving)
        game.update(10 / DuelBalance.PROJECTILE_SPEED)
        assertTrue(long !in game.shots || long.leaving, "se pierde al chocar con el borde")
    }

    @Test
    fun judgmentIsANormalAreaHitThatAlsoClearsEnemyAttacksInside() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.judgment), harmless(), Random(3))
        game.run(DuelBalance.FIRST_SHOT_DELAY + 0.01)
        val rival = game.opponent
        rival.paralyzedLeft = 100.0
        val health = rival.health
        val enemyShot = DuelShot(DuelSide.Opponent, PetSkillsCatalog.stone, rival.x + 20, rival.y, 0.0, 0.0)
        game.shots += enemyShot
        assertTrue(game.tapManual(rival.x, rival.y))
        game.update(DuelBalance.AREA_DELAY_SECONDS + 1e-3)
        assertEquals(health - DuelBalance.HIT_DAMAGE * DuelBalance.AREA_DAMAGE_FACTOR, rival.health, 1e-6)
        assertTrue(enemyShot !in game.shots, "quita los ataques del rival del círculo")
        assertEquals(1.0, rival.attackSpeedRatio, 1e-9, "no quita velocidad de ataque")
    }

    @Test
    fun shadowsIsANormalAreaHitWithTheDarknessEffect() {
        val points = (PetSkillsCatalog.darkShade.effect as ConfidenceLossEffect).points
        val game = DuelGame(fighter(manual = PetSkillsCatalog.shadows), harmless(), Random(3))
        game.run(DuelBalance.FIRST_SHOT_DELAY + 0.01)
        val rival = game.opponent
        rival.paralyzedLeft = 100.0
        val confidence = rival.confidence
        assertTrue(game.tapManual(rival.x, rival.y))
        game.update(DuelBalance.AREA_DELAY_SECONDS + 1e-3)
        assertEquals(confidence - points, rival.confidence, 1e-9)
    }

    @Test
    fun spectralArmySummonsAsManyDarkBirdsAsReleasedBeforeOverFiveSeconds() {
        val seconds = (PetSkillsCatalog.spectralArmy.special as SpectralArmySkill).seconds
        val game = DuelGame(fighter(manual = PetSkillsCatalog.spectralArmy), harmless(), Random(4))
        // El rival quieto y fuera de la arena, para que ningún pájaro le toque.
        game.opponent.paralyzedLeft = 1e9
        game.opponent.x = -10_000.0
        game.player.cooldown = 1e9
        game.run(1.1)
        // Sin haber soltado ninguno, lanza una Pesadilla.
        game.player.manualCooldown = 0.0
        assertTrue(game.tapManual(game.width / 2, game.height / 2))
        assertEquals(PetSkillsCatalog.nightmare, game.shots.single().skill)
        assertTrue(game.armies.isEmpty() && game.darkBirds.isEmpty())
        game.shots.clear()
        // Con 5 soltados, 5 más, repartidos en su tiempo; los que invoca no cuentan para la siguiente vez.
        game.player.darkBirdsReleased = 5
        game.player.manualCooldown = 0.0
        assertTrue(game.tapManual(game.width / 2, game.height / 2))
        game.update(1.0 / 60)
        assertEquals(1, game.darkBirds.size, "el primero, al momento")
        game.run(seconds / 2)
        assertEquals(3, game.darkBirds.size)
        game.run(seconds / 2)
        assertEquals(5, game.darkBirds.size)
        assertTrue(game.armies.isEmpty())
        assertEquals(5, game.player.darkBirdsReleased)
        // Al tocar al rival (aquí no hay gracia): daño y marca.
        val bird = game.darkBirds.first()
        game.opponent.x = bird.x; game.opponent.y = bird.y
        val health = game.opponent.health
        game.update(1e-4)
        assertTrue(bird !in game.darkBirds)
        assertTrue(game.opponent.health < health && game.opponent.isDarkened)
    }

    @Test
    fun earthHitsGiveTheAttackerResistanceThatCutsTheDamageItTakes() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.stone, damage = 0.0), fighter(), Random(1))
        assertEquals(0.0, game.player.resistance)
        game.shootRival(PetSkillsCatalog.stone)
        game.shootRival(PetSkillsCatalog.earthRock)
        assertEquals(2 * DuelBalance.RESISTANCE_PER_EARTH_HIT, game.player.resistance, 1e-9)
        // El rival le da un golpe: 10 % menos de daño.
        val health = game.player.health
        game.shots += DuelShot(DuelSide.Opponent, PetSkillsCatalog.tide, game.player.x, game.player.y, 1.0, 0.0)
        game.update(1e-4)
        assertEquals(health - DuelBalance.HIT_DAMAGE * 0.9, game.player.health, 1e-6)
        // Con un tope.
        repeat(40) { game.shootRival(PetSkillsCatalog.stone) }
        assertEquals(DuelBalance.MAX_RESISTANCE, game.player.resistance, 1e-9)
    }

    @Test
    fun thePrismReflectsUpToItsLimitOfShotsAndThenFalls() {
        val rules = PetSkillsCatalog.prism.special as PrismSkill
        val game = DuelGame(harmless(), fighter(skill = PetSkillsCatalog.prism), Random(5))
        while (!game.opponent.hasPrism) game.update(1.0 / 60)
        assertEquals(rules.reflections, game.opponent.prismCharges)
        // Sin devolver nada, cae al acabar su tiempo (3 s).
        assertEquals(3.0, rules.seconds)
        game.update(rules.seconds + 0.01)
        assertTrue(!game.opponent.hasPrism, "dura ${rules.seconds} s")
        game.opponent.prismLeft = rules.seconds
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
    fun theAutomaticSkillFiresAloneAndTheManualOnlyWhenTapped() {
        val game = DuelGame(
            fighter(skill = PetSkillsCatalog.fireTongues, manual = PetSkillsCatalog.fireTower), harmless(), Random(9),
        )
        var fired = false
        repeat(60 * 6) {
            game.update(1.0 / 60)
            fired = fired || game.shots.any { it.owner == DuelSide.Player }
        }
        // La automática dispara sola; la manual no se lanza sin tocar.
        assertTrue(fired)
        assertTrue(game.blasts.isEmpty())
        assertTrue(game.player.manualReady)
        // Al tocar, cae en el punto tocado y empieza a recargar: un segundo toque no hace nada.
        assertTrue(game.tapManual(300.0, 200.0))
        val blast = game.blasts.single()
        assertEquals(300.0, blast.x, 1e-9)
        assertEquals(200.0, blast.y, 1e-9)
        assertTrue(!game.tapManual(500.0, 500.0))
        assertEquals(1, game.blasts.size)
        assertEquals(0.0, game.player.manualReadyFraction, 1e-9)
        // Se recarga en la recarga de su columna (la 4: 5 s a toda velocidad).
        game.run(game.player.manualInterval!! + 0.05)
        assertTrue(game.player.manualReady)
        assertTrue(game.tapManual(500.0, 500.0))
    }

    @Test
    fun eachColumnHasItsCooldownScaledByAttackSpeed() {
        val game = DuelGame(fighter(), harmless(), Random(1))
        val f = game.player
        // Pasivas: la de nivel 1 no tiene recarga; el halo, 5 s. Activas de nivel 1 a 6.
        val expected = listOf(0.0, 5.0, 2.0, 1.5, 2.5, 5.0, 5.0, 10.0)
        // A toda velocidad, la de su columna.
        for ((column, seconds) in expected.withIndex()) {
            val skill = PetSkillsCatalog.combatGrid[0][column]
            assertEquals(seconds, f.cooldownOf(skill)!!, 1e-9, "columna ${skill.range!!.code}")
        }
        // Con la mitad de velocidad de ataque (cansado), el doble.
        val tired = DuelGame(fighter().let { it.copy(stats = it.stats.copy(attacksPerSecond = 0.7)) }, harmless(), Random(1))
        assertEquals(2.0 * 1.4 / 0.7, tired.player.cooldownOf(PetSkillsCatalog.fireBurn)!!, 1e-9)
    }

    @Test
    fun airShotsPushTheShooterBackAndNotTheRival() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.airGust), harmless(), Random(1))
        val (me, rival) = game.player to game.opponent
        for (f in game.flyers) { f.paralyzedLeft = 100.0; f.vx = 0.0; f.vy = 0.0; f.bumpCooldown = 1e9 }
        me.confidence = 100.0 // sin desvío: dispara recto
        me.x = 600.0; me.y = 450.0
        rival.x = 900.0; rival.y = 450.0
        me.cooldown = 0.0
        me.paralyzedLeft = 0.0
        game.update(1e-4)
        me.paralyzedLeft = 100.0 // ya no se mueve solo ni vuelve a disparar
        assertTrue(me.recoilLeft > 0.0, "al disparar sale despedido")
        // En AIR_RECOIL_SECONDS recorre AIR_RECOIL_DISTANCE hacia atrás (a la izquierda: dispara a la derecha).
        game.update(DuelBalance.AIR_RECOIL_SECONDS)
        assertEquals(600.0 - DuelBalance.AIR_RECOIL_DISTANCE, me.x, 1.0)
        assertEquals(450.0, me.y, 1.0)
        // El golpe no empuja al rival.
        game.run(1.0)
        assertTrue(rival.health < 100.0)
        assertEquals(900.0 to 450.0, rival.x to rival.y)
    }

    @Test
    fun theFangsConsumeTheLifeStealTheRivalAlreadySuffersInsteadOfAddingAnother() {
        val rules = PetSkillsCatalog.bloodCone.special as FangsConeSkill
        fun cast(bleeding: Boolean): DuelGame {
            val game = DuelGame(fighter(skill = PetSkillsCatalog.bloodCone), harmless(), Random(4))
            val (me, rival) = game.player to game.opponent
            me.health = 50.0 // herido: la curación no pasa de la vida con la que empezó
            rival.paralyzedLeft = 1000.0
            me.x = 400.0; me.y = 450.0
            rival.x = 400.0 + game.birdSize * 1.5; rival.y = 450.0
            if (bleeding) rival.bleed = DuelBurn(1.0, 6)
            me.cooldown = 0.0
            game.update(1e-4)
            me.paralyzedLeft = 1000.0
            game.update(rules.snapSeconds + 0.05)
            return game
        }
        // Sin robo de vida: el zarpazo se lo aplica (en ticks) y cuenta como acierto de sangre.
        val fresh = cast(false)
        assertTrue(fresh.opponent.isBleeding)
        assertEquals(1, fresh.player.bloodHits)
        // Con robo de vida: cuenta como acierto (primero sube la curación) y lo que quedaba (6) se
        // inflige y se cura de golpe, sin robo nuevo.
        val stolen = cast(true)
        assertTrue(!stolen.opponent.isBleeding, "no le aplica otro robo")
        assertEquals(1, stolen.player.bloodHits)
        assertEquals(100.0 - 6.0, stolen.opponent.health, 1e-6)
        assertEquals(50.0 + 6.0 * stolen.player.bloodHeal, stolen.player.health, 1e-6)
    }

    @Test
    fun eachConeChannelsItsOwnTime() {
        // Fuego y aire, al instante; sangre, 1 s; los demás, 0,6 s.
        for (cone in listOf(PetSkillsCatalog.fireCone, PetSkillsCatalog.bloodCone, PetSkillsCatalog.waterCone)) {
            val game = DuelGame(fighter(skill = cone), harmless(), Random(4))
            game.opponent.paralyzedLeft = 1000.0
            game.player.x = 400.0; game.player.y = 450.0
            game.opponent.x = 400.0 + game.birdSize * 1.5; game.opponent.y = 450.0
            game.player.cooldown = 0.0
            game.update(1e-4)
            val expected = when (cone) {
                PetSkillsCatalog.fireCone -> 0.0
                PetSkillsCatalog.bloodCone -> DuelBalance.BLOOD_CONE_CHANNEL_SECONDS
                else -> DuelBalance.CONE_SECONDS
            }
            assertEquals(expected, game.player.castingLeft, 1e-3, cone.name)
        }
    }

    @Test
    fun theDarkTendrilsOpenTenDegreesAndGrowInNumberWithEachDarkHitTheRivalHasTaken() {
        val rules = PetSkillsCatalog.darkCone.special as ShadowTendrilsSkill
        fun cast(hits: Int): DuelGame {
            val game = DuelGame(fighter(skill = PetSkillsCatalog.darkCone), harmless(), Random(4))
            game.opponent.paralyzedLeft = 1000.0
            game.opponent.darkHitsTaken = hits
            game.player.x = 400.0; game.player.y = 450.0
            game.opponent.x = 400.0 + game.birdSize * 1.5; game.opponent.y = 450.0
            game.player.cooldown = 0.0
            game.update(1e-4)
            return game
        }
        val base = cast(0)
        assertEquals(rules.tendrils, base.cones.single().tendrils.size)
        // 9 golpes: 90° más de abertura (45° a cada lado) y más zarcillos; más golpes ya no cuentan.
        val nine = cast(9)
        val extra = nine.tendrilHalfAngle(nine.player) - base.tendrilHalfAngle(base.player)
        assertEquals(PI / 4, extra, 1e-9)
        assertTrue(nine.cones.single().tendrils.size > rules.tendrils * 2, "más zarcillos")
        val twelve = cast(12)
        assertEquals(nine.tendrilHalfAngle(nine.player), twelve.tendrilHalfAngle(twelve.player), 1e-9)
    }

    @Test
    fun theAirConeDoesNotStopItsOwnerButAlwaysThrowsItBackwards() {
        val air = PetSkillsCatalog.combatSkills.first { it.element == PetElement.air && it.range == SkillRange.cone }
        val game = DuelGame(fighter(skill = air), harmless(), Random(4))
        game.opponent.paralyzedLeft = 1000.0
        game.player.x = 400.0; game.player.y = 450.0
        game.opponent.x = 400.0 + game.birdSize * 2; game.opponent.y = 450.0
        game.player.cooldown = 0.0
        game.update(1e-4)
        assertEquals(1, game.cones.size)
        assertTrue(!game.player.isCasting, "sigue volando")
        // Corriente infinita: sale despedido hacia atrás (lejos del rival, que está a la derecha).
        assertTrue(game.player.recoilLeft > 0.0 && game.player.recoilVx < 0.0, "sale despedido hacia atrás")
        // La ráfaga recorre primero el lóbulo de delante: alcanza al rival, que sigue el flujo del aire
        // (a pasos de un fotograma, como en el juego: es un proyectil).
        repeat(21) { game.update(1.0 / 60) }
        assertTrue(game.opponent.health < game.opponent.fighter.health)
        assertTrue(game.opponent.recoilLeft > 0.0, "lo arrastra el flujo")
    }

    @Test
    fun aConeHitsOnceTheRivalInFrontWithItsElement() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.fireCone), harmless(), Random(4))
        game.opponent.paralyzedLeft = 1000.0
        // El rival justo delante, a 1,5 lados: dentro del cono (la Deflagración mide 2,25 lados).
        game.player.x = 400.0; game.player.y = 450.0
        game.opponent.x = 400.0 + game.birdSize * 1.5; game.opponent.y = 450.0
        game.player.cooldown = 0.0
        game.update(1e-4)
        assertEquals(1, game.cones.size)
        assertTrue(!game.player.isCasting, "el fuego no canaliza: lo lanza al instante")
        // Deflagración: el frente avanza como un proyectil (hasta el final en 1,1 s) y tarda ~0,45 s en alcanzarlo.
        game.update(0.3)
        assertTrue(!game.opponent.isBurning, "el frente aún no ha llegado")
        game.update(0.25)
        // El rival arde (fuego), una sola vez.
        assertTrue(game.opponent.isBurning)
        assertEquals(1, game.opponent.burns.size)
        game.update(0.3)
        assertEquals(1, game.opponent.burns.size, "golpea una vez por cono")
        game.update(1.0)
        assertTrue(game.cones.isEmpty() && !game.player.isCasting)
        // Si el rival está detrás, no le da.
        val behind = DuelGame(fighter(skill = PetSkillsCatalog.fireCone), harmless(), Random(4))
        behind.opponent.paralyzedLeft = 1000.0
        behind.player.x = 800.0; behind.player.y = 450.0
        behind.opponent.x = 800.0 + behind.birdSize * 2; behind.opponent.y = 450.0
        behind.player.cooldown = 0.0
        behind.update(1e-4)
        behind.opponent.x = 800.0 - behind.birdSize * 2
        behind.update(0.5)
        assertTrue(!behind.opponent.isBurning)
    }

    @Test
    fun theSnowConeHitsAndChillsThenItsFrostBurstFreezesWhoeverIsStillChilled() {
        val rules = PetSkillsCatalog.waterCone.special as FrontConeSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.waterCone), harmless(), Random(4))
        game.opponent.paralyzedLeft = 1000.0
        game.player.x = 400.0; game.player.y = 450.0
        game.opponent.x = 400.0 + game.birdSize * 2; game.opponent.y = 450.0
        game.player.cooldown = 0.0
        game.update(1e-4)
        game.player.cooldown = 1000.0
        // El frente le da y lo enfría.
        repeat(60) { game.update(1.0 / 60) }
        assertTrue(game.opponent.isSlowed)
        assertTrue(game.opponent.health < game.opponent.fighter.health)
        val health = game.opponent.health
        game.opponent.paralyzedLeft = 0.0
        game.opponent.vx = 0.0; game.opponent.vy = 0.0
        game.opponent.x = 400.0 + game.birdSize * 2; game.opponent.y = 450.0
        // A los 2 s estalla el frío: sin daño, y como seguía enfriado, lo congela.
        val before = rules.frostBurstAt!! - 1.0 - 1e-4
        var t = 0.0
        while (t < before + 0.05) { game.opponent.x = 400.0 + game.birdSize * 2; game.opponent.y = 450.0; game.update(1.0 / 60); t += 1.0 / 60 }
        assertEquals(DuelParalysis.Frozen, game.opponent.paralysis, "congelado")
        assertEquals(health, game.opponent.health, 1e-9)
    }

    @Test
    fun thePelletConeFiresAVolleyEveryQuarterSecondThatFollowsTheRivalWithinThePreviousCone() {
        val rules = PetSkillsCatalog.earthCone.special as PelletConeSkill
        val game = DuelGame(fighter(skill = PetSkillsCatalog.earthCone), harmless(), Random(4))
        game.opponent.paralyzedLeft = 1000.0
        game.player.x = 400.0; game.player.y = 450.0
        game.opponent.x = 400.0 + game.birdSize * 2; game.opponent.y = 450.0
        game.player.cooldown = 0.0
        game.update(1e-4)
        game.player.cooldown = 1000.0
        val cone = game.cones.single()
        // Rival quieto delante: le dan todas, cada una con su parte de un golpe y de la resistencia de
        // un golpe de tierra (entre todas, la de un golpe entero).
        repeat((rules.seconds * 60).toInt() - 2) { game.update(1.0 / 60) }
        assertEquals(rules.volleys, cone.pellets.size)
        assertEquals(rules.volleys, cone.pellets.count { it.hitAt != null })
        assertEquals(DuelBalance.RESISTANCE_PER_EARTH_HIT, game.player.resistance, 1e-9)
        // Si el rival se pone detrás, cada perdigonada gira como mucho medio cono respecto a la anterior.
        val chase = DuelGame(fighter(skill = PetSkillsCatalog.earthCone), harmless(), Random(4))
        chase.opponent.paralyzedLeft = 1000.0
        chase.player.x = 800.0; chase.player.y = 450.0
        chase.opponent.x = 800.0 + chase.birdSize * 2; chase.opponent.y = 450.0
        chase.player.cooldown = 0.0
        chase.update(1e-4)
        chase.player.cooldown = 1000.0
        chase.opponent.x = 800.0 - chase.birdSize * 2
        val pellets = chase.cones.single().pellets
        repeat(30) { chase.update(1.0 / 60) }
        assertTrue(pellets.size >= 2)
        for ((p, q) in pellets.zipWithNext()) assertTrue(abs(q.angle - p.angle) <= DuelBalance.CONE_HALF_ANGLE + 1e-9)
        assertTrue(pellets.none { it.hitAt != null }, "no le da de espaldas a la primera")
    }

    @Test
    fun whenYourPetFallsTheNextOneOfTheTeamComesInAndTheRivalKeepsItsLife() {
        val second = fighter(damage = 0.0).copy(name = "Segunda", petId = "b")
        val game = DuelGame(fighter(damage = 0.0).copy(petId = "a"), harmless(), Random(1), reserves = listOf(second))
        game.opponent.health = 40.0
        game.player.hitsLanded = 3
        game.player.health = 0.0
        game.update(1e-4)
        // No ha acabado: sale la segunda; el rival sigue con su vida.
        assertNull(game.winner)
        assertEquals("b", game.player.fighter.petId)
        assertEquals(40.0, game.opponent.health)
        assertTrue(game.reservesLeft.isEmpty())
        assertEquals(3, game.teamHits)
        // Si la segunda gana, la ganadora es ella.
        game.opponent.health = 0.0
        game.update(1e-4)
        assertEquals(DuelSide.Player, game.winner)
        assertEquals("b", game.player.fighter.petId)
        // Sin más en el equipo, si cae, gana el rival.
        val alone = DuelGame(fighter(damage = 0.0), harmless(), Random(1))
        alone.player.health = 0.0
        alone.update(1e-4)
        assertEquals(DuelSide.Opponent, alone.winner)
    }

    @Test
    fun theRivalOnlyUsesItsConeWhenYouAreInRange() {
        val game = DuelGame(harmless(), fighter(damage = 0.0, manual = PetSkillsCatalog.fireCone), Random(5))
        for (f in game.flyers) f.paralyzedLeft = 0.0
        game.opponent.manualCooldown = 0.0
        // Lejos: no lo lanza.
        game.player.x = 100.0; game.player.y = 450.0
        game.opponent.x = 100.0 + game.birdSize * 6; game.opponent.y = 450.0
        game.player.vx = 0.0; game.player.vy = 0.0; game.opponent.vx = 0.0; game.opponent.vy = 0.0
        game.update(1e-4)
        assertTrue(game.cones.isEmpty())
        // Cerca: sí.
        game.opponent.x = 100.0 + game.birdSize * 2
        game.update(1e-4)
        assertEquals(1, game.cones.size)
        assertEquals(DuelSide.Opponent, game.cones.first().owner)
    }

    @Test
    fun inCombatThePlayerChoosesWhichSkillIsTheManualOne() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.fireTongues, manual = PetSkillsCatalog.purgatory), harmless(), Random(1))
        val f = game.player
        f.cooldown = 1.5
        f.manualCooldown = 4.0
        // Elegir la automática como manual: se cambian, cada una con su recarga.
        f.selectManual(PetSkillsCatalog.fireTongues)
        assertEquals(PetSkillsCatalog.fireTongues, f.manualSkill)
        assertEquals(PetSkillsCatalog.purgatory, f.autoSkill)
        assertEquals(1.5, f.manualCooldown)
        assertEquals(4.0, f.cooldown)
        // Con una sola habilidad, se alterna entre manual y automática.
        val alone = DuelGame(fighter(skill = PetSkillsCatalog.fireTongues), harmless(), Random(1)).player
        alone.selectManual(PetSkillsCatalog.fireTongues)
        assertEquals(PetSkillsCatalog.fireTongues, alone.manualSkill)
        assertNull(alone.autoSkill)
        alone.selectManual(PetSkillsCatalog.fireTongues)
        assertEquals(PetSkillsCatalog.fireTongues, alone.autoSkill)
        assertNull(alone.manualSkill)
    }

    @Test
    fun thePreferenceOfWhichSlotIsManualAppliesToThePlayerOnlyWithBothSkills() {
        val game = DuelGame(fighter(skill = PetSkillsCatalog.fireTongues, manual = PetSkillsCatalog.purgatory), harmless(), Random(1))
        // Por defecto, la 1 automática y la 2 manual.
        assertFalse(game.playerFirstSlotManual)
        game.firstSlotManual = true
        assertEquals(PetSkillsCatalog.fireTongues, game.player.manualSkill)
        assertEquals(PetSkillsCatalog.purgatory, game.player.autoSkill)
        assertTrue(game.playerFirstSlotManual)
        // Con una sola habilidad no cambia nada.
        val alone = DuelGame(fighter(skill = PetSkillsCatalog.fireTongues), harmless(), Random(1))
        alone.firstSlotManual = true
        assertEquals(PetSkillsCatalog.fireTongues, alone.player.autoSkill)
        assertNull(alone.player.manualSkill)
    }

    @Test
    fun withManualMovementThePlayerFliesToTheTappedPointAndStaysThere() {
        val game = DuelGame(harmless(), harmless(), Random(1))
        // Volando solo, no va a ningún punto.
        assertFalse(game.flyTo(10.0, 10.0))
        game.manualMovement = true
        val p = game.player
        val (x, y) = p.x to p.y
        // Sin tocar, quieto.
        game.run(1.0)
        assertEquals(x, p.x, 1e-9)
        assertEquals(y, p.y, 1e-9)
        // Vuela en línea recta hasta el punto y se para en él.
        assertTrue(game.flyTo(x + 200.0, y))
        game.run(0.1)
        assertTrue(p.x > x && p.x < x + 200.0)
        assertEquals(y, p.y, 1e-9)
        game.run(3.0)
        assertEquals(x + 200.0, p.x, 1e-9)
        assertNull(game.destination)
        // Tocando fuera de su sitio, llega hasta el borde, sin rebotar.
        game.flyTo(-500.0, y)
        game.run(10.0)
        val edge = p.x
        assertNull(game.destination)
        assertTrue(edge > 0.0 && edge < game.birdSize)
        // De vuelta a automático, vuela solo otra vez.
        game.manualMovement = false
        game.run(0.5)
        assertTrue(hypot(p.x - edge, p.y - y) > 1.0)
    }

    @Test
    fun theSameSkillInBothSlotsIsASingleManualSkillThatCanBeLaunched() {
        // La básica en el hueco manual y el automático vacío (que también lanza la básica).
        val game = DuelGame(fighter(skill = PetSkillsCatalog.earthRock, manual = PetSkillsCatalog.earthRock), harmless(), Random(1))
        val f = game.player
        assertNull(f.autoSkill)
        assertEquals(PetSkillsCatalog.earthRock, f.manualSkill)
        // No se lanza sola, así que la manual se recarga y se puede lanzar.
        game.run(2.0)
        assertTrue(game.shots.none { it.owner == DuelSide.Player })
        assertTrue(game.manualReady(f))
        assertTrue(game.tapManual(game.opponent.x, game.opponent.y))
        // Y desde la barra se puede pasar a automática.
        f.selectManual(PetSkillsCatalog.earthRock)
        assertEquals(PetSkillsCatalog.earthRock, f.autoSkill)
        assertNull(f.manualSkill)
    }

    @Test
    fun waveAfterWaveTheNextComesWhenAllTheRivalsOfOneFall() {
        val small = harmless().copy(health = 30.0, sizeFactor = 0.75)
        val waves = listOf(listOf(small, small), listOf(harmless()))
        val game = DuelGame(harmless(), waves.first().first(), Random(1), waves = waves)
        assertEquals(2, game.opponents.size)
        assertEquals(1, game.wave)
        assertEquals(game.hitRadiusOf(game.player) * 0.75, game.hitRadiusOf(game.opponents.first()), 1e-9)
        // Cae uno: el otro sigue.
        game.opponents.first().health = 0.0
        game.update(1e-4)
        assertNull(game.winner)
        assertEquals(1, game.opponents.size)
        // Caen todos: sale la siguiente oleada.
        game.opponents.first().health = 0.0
        game.update(1e-4)
        assertNull(game.winner)
        assertEquals(2, game.wave)
        assertEquals(1, game.opponents.size)
        // Y al caer la última, ganas.
        game.opponents.first().health = 0.0
        game.update(1e-4)
        assertEquals(DuelSide.Player, game.winner)
    }

    @Test
    fun enemiesThatCollideStopBounceApartAndHitWithTheirTouchPassive() {
        val game = DuelGame(
            fighter(skill = PetSkillsCatalog.fireBurn, passive = PetSkillsCatalog.fireEmbers).copy(element = PetElement.fire),
            fighter(skill = PetSkillsCatalog.waterSlow, passive = PetSkillsCatalog.waterDrench).copy(element = PetElement.water), Random(1),
        )
        val p = game.player
        val o = game.opponent
        p.x = 500.0; p.y = 450.0; p.vx = 200.0; p.vy = 0.0
        o.x = 500.0 + game.birdSize * 0.5; o.y = 450.0; o.vx = -200.0; o.vy = 0.0
        val (ph, oh) = p.health to o.health
        p.cooldown = 99.0; o.cooldown = 99.0
        game.update(1e-4)
        // Cada uno le da un golpe de su pasiva: el agua hace el daño al momento y frena; el fuego,
        // sin daño al momento, prende.
        assertEquals(ph - DuelBalance.HIT_DAMAGE, p.health, 1e-6)
        assertEquals(oh, o.health, 1e-9)
        assertTrue(o.isBurning)
        assertTrue(p.isSlowed)
        // Quietos un instante y luego rebotados: cada uno hacia su lado.
        assertTrue(p.bumpLeft > 0.0 && o.bumpLeft > 0.0)
        assertTrue(p.vx < 0.0 && o.vx > 0.0)
        val x = p.x
        game.update(0.05)
        assertEquals(x, p.x, 1e-9, "parado")
        game.update(0.2) // acaba la pausa
        game.update(0.2)
        assertTrue(p.x < x, "y sale rebotado")
    }

    /** Pone a los dos pájaros de [game] a punto de chocar (y sin disparar) y avanza un instante. */
    private fun bump(game: DuelGame) {
        val p = game.player
        val o = game.opponent
        p.x = 500.0; p.y = 450.0; p.vx = 200.0; p.vy = 0.0
        o.x = 500.0 + game.birdSize * 0.5; o.y = 450.0; o.vx = -200.0; o.vy = 0.0
        p.cooldown = 99.0; o.cooldown = 99.0
        game.update(1e-4)
    }

    @Test
    fun withoutATouchPassiveCollidingDoesNothingButBounce() {
        // Mismo elemento que antes, pero sin pasiva (o con un halo): el choque no aplica nada.
        val game = DuelGame(
            fighter(skill = PetSkillsCatalog.fireBurn).copy(element = PetElement.fire),
            fighter(skill = PetSkillsCatalog.tide, passive = PetSkillsCatalog.healing).copy(element = PetElement.water), Random(1),
        )
        game.player.auraCooldown = 1e9; game.opponent.auraCooldown = 1e9
        bump(game)
        assertTrue(!game.opponent.isBurning)
        assertTrue(!game.player.isSlowed)
        assertTrue(game.player.bumpLeft > 0.0, "pero chocan igual")
    }

    @Test
    fun theTouchPassiveUsesItsOwnElementNotTheBirds() {
        // Un pájaro de tierra con la pasiva de fuego: prende al chocar.
        val game = DuelGame(fighter(passive = PetSkillsCatalog.fireEmbers), fighter(), Random(1))
        bump(game)
        assertTrue(game.opponent.isBurning)
    }

    @Test
    fun everyTouchPassiveHitsAndCountsAsAHitOfItsElement() {
        // La electricidad: daño de un golpe, parálisis y velocidad de ataque para quien choca.
        val game = DuelGame(fighter(passive = PetSkillsCatalog.electricCharge), fighter(), Random(1))
        val before = game.opponent.health
        bump(game)
        assertEquals(before - DuelBalance.HIT_DAMAGE, game.opponent.health, 1e-6)
        assertTrue(game.opponent.isParalyzed)
        assertEquals(DuelBalance.ELECTRIC_ATTACK_PER_HIT, game.player.attackHaste, 1e-9)
        assertEquals(1, game.player.hitsLanded)
    }

    @Test
    fun theBloodTouchPassiveDrainsLifeLikeAHit() {
        val game = DuelGame(fighter(passive = PetSkillsCatalog.bloodThorns), fighter(), Random(1))
        val before = game.opponent.health
        bump(game)
        assertTrue(game.opponent.isBleeding)
        assertEquals(before, game.opponent.health, 1e-9, "sin daño al momento")
        game.player.health = 50.0
        game.opponent.paralyzedLeft = 1e9; game.player.paralyzedLeft = 1e9
        game.update(DuelBalance.DOT_TICK_SECONDS + 1e-3)
        assertTrue(game.opponent.health < before, "le roba vida en ticks")
        assertTrue(game.player.health > 50.0, "y se cura")
    }

    @Test
    fun withoutAManualSkillTappingDoesNothing() {
        val game = DuelGame(fighter(), harmless(), Random(9))
        game.run(3.0)
        assertTrue(!game.tapManual(100.0, 100.0))
    }

    @Test
    fun theStormHitsAgainWithAnAftershockOnHalfTheCircleAndDoubleDamage() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.electricStorm), harmless(), Random(3))
        game.run(DuelBalance.FIRST_SHOT_DELAY + 0.01)
        val rival = game.opponent
        rival.paralyzedLeft = 100.0
        val health = rival.health
        assertTrue(game.tapManual(rival.x, rival.y))
        val blast = game.blasts.single()
        rival.x = blast.x
        rival.y = blast.y
        game.update(DuelBalance.AREA_DELAY_SECONDS + 1e-3)
        val first = DuelBalance.HIT_DAMAGE * DuelBalance.AREA_DAMAGE_FACTOR
        assertEquals(health - first, rival.health, 1e-6)
        assertEquals(1, blast.hits, "queda la réplica")
        game.update(DuelBalance.AFTERSHOCK_DELAY_SECONDS + 1e-3)
        assertTrue(game.blasts.isEmpty())
        assertEquals(health - first * (1 + DuelBalance.AFTERSHOCK_DAMAGE_FACTOR), rival.health, 1e-6)
    }

    @Test
    fun theAftershockOnlyReachesHalfTheCircle() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.electricStorm), harmless(), Random(3))
        game.run(DuelBalance.FIRST_SHOT_DELAY + 0.01)
        val rival = game.opponent
        rival.paralyzedLeft = 100.0
        assertTrue(game.tapManual(rival.x, rival.y))
        val blast = game.blasts.single()
        // Dentro del círculo entero, pero fuera de la mitad (contando su radio de golpe).
        val radius = game.birdSize * DuelBalance.AREA_RADIUS_FRACTION
        rival.x = blast.x + radius + game.hitRadiusOf(rival) * 0.9
        rival.y = blast.y
        game.update(DuelBalance.AREA_DELAY_SECONDS + 1e-3)
        val afterFirst = rival.health
        assertTrue(afterFirst < rival.maxHealth)
        game.update(DuelBalance.AFTERSHOCK_DELAY_SECONDS + 1e-3)
        assertEquals(afterFirst, rival.health, 1e-6, "la réplica no llega")
    }

    @Test
    fun theIceRingChillsTwiceAndFreezesWhoWasAlreadyChilled() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.glaciation), harmless(), Random(3))
        game.run(DuelBalance.FIRST_SHOT_DELAY + 0.01)
        val rival = game.opponent
        rival.paralyzedLeft = 100.0
        val health = rival.health
        assertTrue(game.tapManual(rival.x, rival.y))
        val blast = game.blasts.single()
        rival.x = blast.x
        rival.y = blast.y
        game.update(DuelBalance.AREA_DELAY_SECONDS + 1e-3)
        val hit = DuelBalance.HIT_DAMAGE * DuelBalance.AREA_DAMAGE_FACTOR
        assertEquals(health - hit, rival.health, 1e-6)
        assertTrue(rival.isSlowed, "lo enfría al aparecer")
        assertTrue(rival.paralysis != DuelParalysis.Frozen, "no estaba enfriado: no se congela")
        // Sigue quieto (paralizado) en el anillo; los disparos del jugador también le quitan vida,
        // así que se mira solo lo que quita el segundo golpe.
        rival.paralysis = null
        game.update(DuelBalance.ICE_RING_SECOND_HIT_SECONDS - 0.01)
        assertEquals(1, game.blasts.size, "el anillo sigue")
        val before = rival.health
        game.update(0.02)
        assertTrue(game.blasts.isEmpty())
        assertTrue(before - rival.health >= hit - 1e-6, "el segundo golpe también daña")
        assertEquals(DuelParalysis.Frozen, rival.paralysis, "ya enfriado: lo congela")
    }

    // --- Activas 5: Círculo de runas y su árbol -----------------------------------------------------

    /** Tu pájaro con [skill] de manual y [upgrades], quieto, y el rival quieto en el centro; ninguno ataca solo. */
    private fun areaGame(skill: PetSkillEntity, vararg upgrades: SkillUpgrade, rivals: Int = 1): DuelGame {
        val me = fighter(manual = skill).copy(upgrades = mapOf(skill.id to listOf(SkillUpgrade.areaOfEffect) + upgrades))
        val game = DuelGame(me, harmless(), Random(3), waves = listOf(List(rivals) { harmless() }))
        for (f in game.flyers) {
            f.vx = 0.0; f.vy = 0.0
            f.cooldown = 1e9; f.manualCooldown = 1e9
        }
        game.player.manualCooldown = 0.0
        game.player.x = game.width * 0.15; game.player.y = game.height * 0.2
        game.opponent.x = game.width / 2; game.opponent.y = game.height / 2
        return game
    }

    private fun DuelGame.runFor(seconds: Double) = repeat((seconds / 0.01).toInt()) { update(0.01) }

    private val areaHit = DuelBalance.HIT_DAMAGE * DuelBalance.AREA_DAMAGE_FACTOR

    @Test
    fun theRuneCircleTrapsWhoIsInsideAndLetsGoAfterTwoSeconds() {
        val game = areaGame(PetSkillsCatalog.runeCircle)
        val rival = game.opponent
        val health = rival.health
        assertTrue(game.tapManual(rival.x, rival.y))
        game.runFor(DuelBalance.AREA_DELAY_SECONDS + 0.02)
        val blast = game.blasts.single()
        assertEquals(health - areaHit, rival.health, 1e-6, "todo el daño de golpe")
        assertTrue(rival in blast.trapped)
        // Vuela deprisa, pero rebota por dentro.
        rival.vx = 400.0; rival.vy = 90.0
        val radius = game.birdSize * DuelBalance.AREA_RADIUS_FRACTION * blast.size
        var turns = 0
        var before = rival.vx
        repeat(190) {
            game.update(0.01)
            assertTrue(hypot(rival.x - blast.x, rival.y - blast.y) <= radius + 1e-6)
            if (rival.vx * before < 0) turns++
            before = rival.vx
        }
        assertTrue(turns >= 2, "rebota: $turns")
        assertEquals(health - areaHit, rival.health, 1e-6, "sin más daño")
        game.runFor(0.2)
        assertTrue(game.blasts.isEmpty())
        assertFalse(rival.isParalyzed)
        game.runFor(0.6)
        assertTrue(hypot(rival.x - blast.x, rival.y - blast.y) > radius, "ya puede salir")
    }

    @Test
    fun whoHitsTheRuneCircleFromOutsideBouncesBackWithHalfTheDamage() {
        val game = areaGame(PetSkillsCatalog.runeCircle)
        val rival = game.opponent
        val health = rival.health
        val (x, y) = rival.x to rival.y
        rival.x = x + game.birdSize * 2
        assertTrue(game.tapManual(x, y))
        game.runFor(DuelBalance.AREA_DELAY_SECONDS + 0.02)
        assertEquals(health, rival.health, 1e-6)
        val radius = game.birdSize * DuelBalance.AREA_RADIUS_FRACTION * game.blasts.single().size
        rival.vx = -400.0
        repeat(150) {
            game.update(0.01)
            assertTrue(hypot(rival.x - x, rival.y - y) > radius)
        }
        assertTrue(rival.vx > 0, "sale en dirección contraria")
        assertEquals(health - areaHit * DuelBalance.RUNE_OUTSIDE_DAMAGE, rival.health, 1e-6, "la mitad, una vez")
        // Quien lo levantó pasa sin más.
        val me = game.player
        me.x = x; me.y = y
        val mine = me.health
        game.update(0.01)
        assertEquals(mine, me.health)
        assertTrue(hypot(me.x - x, me.y - y) < 10.0)
    }

    @Test
    fun theRuneCircleAlsoStopsAPlayerWhoMovesByHand() {
        val game = areaGame(PetSkillsCatalog.runeCircle)
        game.manualMovement = true
        val me = game.player
        me.x = game.width * 0.3; me.y = game.height / 2
        game.blasts += DuelBlast(DuelSide.Opponent, PetSkillsCatalog.runeCircle, me.x, me.y)
        game.opponent.y = game.height * 0.1
        game.flyTo(game.width, me.y)
        game.runFor(DuelBalance.AREA_DELAY_SECONDS * 0.1)
        val x = me.x
        val center = game.blasts.single().x
        repeat(200) {
            game.update(0.01)
            if (game.blasts.isNotEmpty() && me in game.blasts.single().trapped) {
                assertTrue(hypot(me.x - center, me.y - game.height / 2) <= game.birdSize * DuelBalance.AREA_RADIUS_FRACTION + 1e-6)
            }
        }
        assertTrue(me.x >= x)
    }

    @Test
    fun bigCircleGrowsItAndPetrificationTurnsTheTrappedToStone() {
        val plain = areaGame(PetSkillsCatalog.runeCircle)
        val big = areaGame(PetSkillsCatalog.runeCircle, SkillUpgrade.bigCircle, SkillUpgrade.petrification)
        for (game in listOf(plain, big)) assertTrue(game.tapManual(game.opponent.x, game.opponent.y))
        assertEquals(plain.blasts.single().size + SkillUpgrades.BIG_CIRCLE_SIZE, big.blasts.single().size, 1e-9)
        big.runFor(DuelBalance.AREA_DELAY_SECONDS + DuelBalance.RUNE_CIRCLE_SECONDS - 0.1)
        assertFalse(big.opponent.isParalyzed)
        big.runFor(0.2)
        assertEquals(DuelParalysis.Petrified, big.opponent.paralysis)
        big.runFor(SkillUpgrades.PETRIFY_SECONDS)
        assertFalse(big.opponent.isParalyzed)
    }

    @Test
    fun theAreasRechargeWithEachLaunchThatHitsAndNotWithEachBlow() {
        // La Tormenta eléctrica da dos golpes: solo descuenta una vez por lanzamiento.
        for ((upgrades, seconds) in listOf(
            emptyList<SkillUpgrade>() to 0.0,
            listOf(SkillUpgrade.cooldown) to 0.75,
            listOf(SkillUpgrade.cooldown, SkillUpgrade.cooldown2) to 1.5,
        )) for (hits in listOf(true, false)) {
            val game = areaGame(PetSkillsCatalog.electricStorm, *upgrades.toTypedArray())
            val full = game.player.cooldownOf(PetSkillsCatalog.electricStorm)!!
            val rival = game.opponent
            assertTrue(if (hits) game.tapManual(rival.x, rival.y) else game.tapManual(game.width * 0.9, game.height * 0.9))
            assertEquals(full, game.player.manualCooldown, 1e-9, "la recarga de salida no cambia")
            game.runFor(1.2)
            assertEquals(full - 1.2 - (if (hits) seconds else 0.0), game.player.manualCooldown, 1e-6)
        }
    }

    @Test
    fun markLaunchesTheAreaAgainWhereTheTargetIsWithoutTouchingIt() {
        val game = areaGame(PetSkillsCatalog.judgment, SkillUpgrade.mark, rivals = 2)
        val (marked, other) = game.opponents
        other.x = game.width * 0.9; other.y = game.height * 0.9
        assertTrue(game.tapManual(marked.x, marked.y))
        game.runFor(DuelBalance.AREA_DELAY_SECONDS + 0.02)
        assertSame(marked, game.marks.single().target)
        val health = marked.health
        assertTrue(health < marked.maxHealth)
        // Se va a otro sitio, junto al otro rival.
        marked.x = game.width * 0.7; marked.y = game.height * 0.7
        other.x = marked.x + game.birdSize * 0.5; other.y = marked.y
        val full = other.health
        game.runFor(SkillUpgrades.MARK_SECONDS - 0.1)
        assertTrue(game.blasts.isEmpty())
        game.runFor(0.2)
        assertEquals(marked.x, game.blasts.single().x, 1e-6)
        game.runFor(DuelBalance.AREA_DELAY_SECONDS)
        assertEquals(health, marked.health, 1e-6, "al marcado no le hace nada")
        assertTrue(other.health < full, "al de al lado, sí")
        // Y no marca otra vez.
        assertTrue(game.marks.isEmpty())
    }

    @Test
    fun theReplicaOfEachAreaLeavesItsZoneForTheWholeFight() {
        val zones = mapOf(
            PetSkillsCatalog.hemorrhage to ZoneKind.blood, PetSkillsCatalog.judgment to ZoneKind.light,
            PetSkillsCatalog.electricStorm to ZoneKind.static, PetSkillsCatalog.fireTower to ZoneKind.heat,
            PetSkillsCatalog.glaciation to null, PetSkillsCatalog.butterflies to null,
        )
        for ((skill, kind) in zones) for (upgraded in listOf(true, false)) {
            val game = areaGame(skill, *(if (upgraded) arrayOf(SkillUpgrade.replica) else emptyArray()))
            game.opponent.x = game.width * 0.9
            // Aunque no alcance a nadie; la réplica, si sale, no deja otra.
            assertTrue(game.tapManual(game.width / 2, game.height / 2))
            game.runFor(6.0)
            assertEquals(if (upgraded && kind != null) listOf(kind) else emptyList(), game.zones.map { it.kind }, skill.id)
            assertEquals(if (upgraded && kind == null) 1 else 0, game.mists.size, skill.id)
        }
        // La oscuridad no deja zona con Réplica: tiene su Bruma oscura, aparte. La tierra no tiene Réplica.
        assertNull(SkillUpgrades.zoneOf(PetSkillsCatalog.shadows))
        assertNull(SkillUpgrades.zoneOf(PetSkillsCatalog.runeCircle))
    }

    @Test
    fun theZonesOnlyActOnWhoIsInside() {
        val game = areaGame(PetSkillsCatalog.judgment)
        val me = game.player
        val rival = game.opponent
        fun put(kind: ZoneKind, x: Double, y: Double) {
            game.zones.clear()
            game.zones += DuelZone(DuelSide.Player, zoneSkill(kind), kind, x, y, game.birdSize * DuelBalance.AREA_RADIUS_FRACTION)
        }
        // Electricidad: vuela más rápido quien la dejó.
        val speed = me.currentFlightFactor
        put(ZoneKind.static, me.x, me.y)
        game.update(1e-4)
        assertEquals(speed * 1.5, me.currentFlightFactor, 1e-9)
        put(ZoneKind.static, rival.x, rival.y)
        game.update(1e-4)
        assertEquals(speed, me.currentFlightFactor, 1e-9)
        assertEquals(1.0, rival.zoneSpeed)
        // Luz: el enemigo falla un 20 % más.
        put(ZoneKind.light, rival.x, rival.y)
        game.update(1e-4)
        assertEquals(0.8, rival.hitChance, 1e-9)
        put(ZoneKind.light, me.x, me.y)
        game.update(1e-4)
        assertEquals(1.0, rival.hitChance, 1e-9)
        assertEquals(1.0, me.hitChance, 1e-9)
        // Ola de calor: el golpeado dentro recibe un 30 % más.
        fun damage(x: Double): Double {
            put(ZoneKind.heat, x, rival.y)
            val before = rival.health
            game.hitOpponentWith(PetSkillsCatalog.waterSlow)
            return before - rival.health
        }
        val normal = damage(rival.x + game.birdSize * 3)
        assertEquals(normal * 1.3, damage(rival.x), 1e-6)
        // Nube de sangre: quien la dejó se cura un 50 % más.
        fun healed(x: Double): Double {
            val g = areaGame(PetSkillsCatalog.hemorrhage)
            g.zones += DuelZone(DuelSide.Player, PetSkillsCatalog.hemorrhage, ZoneKind.blood, x, g.opponent.y, g.birdSize * DuelBalance.AREA_RADIUS_FRACTION)
            g.player.health = g.maxOf()
            g.tapManual(g.opponent.x, g.opponent.y)
            g.runFor(3.0)
            return g.player.health - g.maxOf()
        }
        val out = healed(0.0)
        assertTrue(out > 0.0)
        assertEquals(out * 1.5, healed(game.width / 2), 1e-6)
    }

    /** Media vida de tu pájaro. */
    private fun DuelGame.maxOf() = player.maxHealth / 2

    @Test
    fun theButterfliesHitAtOnceAndSpreadTheirDamageOverFourTicks() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.butterflies), harmless(), Random(3))
        game.run(DuelBalance.FIRST_SHOT_DELAY + 0.01)
        val rival = game.opponent
        rival.paralyzedLeft = 100.0
        game.player.manualCooldown = 0.0
        val health = rival.health
        val total = DuelBalance.HIT_DAMAGE * DuelBalance.AREA_DAMAGE_FACTOR
        val haste = game.player.flightHaste
        assertTrue(game.tapManual(rival.x, rival.y))
        // El primer golpe, al aparecer; luego, uno cada medio segundo, y a los 2 s se acaba.
        game.update(1e-3)
        for (tick in 1..4) {
            assertEquals(health - total * tick / 4, rival.health, 1e-6, "golpe $tick")
            assertEquals(1, game.blasts.size)
            repeat(50) { game.update(0.01) }
        }
        game.update(0.01)
        assertTrue(game.blasts.isEmpty())
        assertEquals(health - total, rival.health, 1e-6)
        // Entre los cuatro, la prisa de un solo golpe de aire.
        assertEquals(haste + DuelBalance.AIR_FLIGHT_PER_HIT, game.player.flightHaste, 1e-6)
    }

    @Test
    fun theButterfliesTurnTheEnemySometimesTowardsTheirCenter() {
        var center = 0
        val rounds = 600
        for (seed in 1..rounds) {
            val game = DuelGame(fighter(manual = PetSkillsCatalog.butterflies), harmless(), Random(seed))
            game.run(DuelBalance.FIRST_SHOT_DELAY + 0.01)
            val rival = game.opponent
            rival.paralyzedLeft = 100.0
            rival.x = game.width / 2
            rival.y = game.height / 2
            val speed = hypot(rival.vx, rival.vy)
            assertTrue(game.tapManual(rival.x + 40.0, rival.y))
            game.update(1e-3)
            assertEquals(speed, hypot(rival.vx, rival.vy), 1e-6, "no cambia su velocidad")
            if (rival.vx > 0 && kotlin.math.abs(rival.vy) < 1e-6 * speed) center++
        }
        assertEquals(DuelBalance.BUTTERFLY_CENTER_CHANCE, center.toDouble() / rounds, 0.06)
    }

    @Test
    fun theButterfliesTakeTheControlAwayWhileTheyDistract() {
        val game = DuelGame(harmless(), fighter(manual = PetSkillsCatalog.butterflies), Random(5))
        game.manualMovement = true
        game.player.x = game.width / 2
        game.player.y = game.height / 2
        game.opponent.paralyzedLeft = 1e9
        game.blasts += DuelBlast(DuelSide.Opponent, PetSkillsCatalog.butterflies, game.player.x, game.player.y)
        val (x, y) = game.player.x to game.player.y
        repeat(20) { game.update(0.01) }
        assertTrue(game.player.distractedLeft > 0.0)
        assertTrue(hypot(game.player.x - x, game.player.y - y) > 10.0, "vuela solo, sin tocar la arena")
        game.blasts.clear()
        repeat(60) { game.update(0.01) }
        val rest = game.player.x to game.player.y
        repeat(10) { game.update(0.01) }
        assertEquals(rest, game.player.x to game.player.y)
    }

    @Test
    fun anAreaBlastHitsTheRivalInsideItsCircleAfterItsDelay() {
        val game = DuelGame(fighter(manual = PetSkillsCatalog.judgment), fighter(damage = 0.0), Random(3))
        game.run(DuelBalance.FIRST_SHOT_DELAY + 0.01)
        val rival = game.opponent
        val health = rival.health
        assertTrue(game.tapManual(rival.x, rival.y))
        // Antes de caer no hace nada.
        game.update(DuelBalance.AREA_DELAY_SECONDS / 2)
        assertEquals(health, rival.health, 1e-9)
        rival.x = game.blasts.single().x
        rival.y = game.blasts.single().y
        game.update(DuelBalance.AREA_DELAY_SECONDS)
        assertTrue(game.blasts.isEmpty())
        assertEquals(health - DuelBalance.HIT_DAMAGE * DuelBalance.AREA_DAMAGE_FACTOR, rival.health, 1e-6)
    }

    // --- Auras (pasivas de nivel 2) ---------------------------------------------------------------

    /** Un duelo con [aura] en tu pájaro (con [upgrades]) contra un rival quieto y lejos. */
    private fun auraDuel(aura: PetSkillEntity, upgrades: List<SkillUpgrade> = emptyList(), rival: DuelFighter = harmless()): DuelGame {
        val game = DuelGame(fighter(skill = aura).copy(upgrades = mapOf(aura.id to upgrades)), rival, Random(3))
        game.player.paralyzedLeft = 1e9
        game.opponent.paralyzedLeft = 1e9
        game.opponent.x = game.width - 1.0
        game.opponent.y = game.height - 1.0
        game.player.x = game.width / 3
        game.player.y = game.height / 3
        return game
    }

    @Test
    fun polarCircleFreezesARivalThatWasAlreadyCold() {
        val game = auraDuel(PetSkillsCatalog.healing)
        val rival = game.opponent
        rival.paralyzedLeft = 0.0
        fun touch() {
            game.player.auraCooldown = 0.0
            rival.x = game.player.x + game.auraRadius(game.player)
            rival.y = game.player.y
            game.update(1.0 / 60)
        }
        // Sin enfriar: solo lo enfría (como la pasiva 1), no lo congela.
        touch()
        assertTrue(rival.isSlowed)
        assertFalse(rival.isParalyzed)
        // Ya enfriado: además lo congela medio segundo (no se mueve).
        touch()
        assertEquals(DuelParalysis.Frozen, rival.paralysis)
        assertEquals(DuelBalance.POLAR_FREEZE_SECONDS - 1.0 / 60, rival.paralyzedLeft, 1.0 / 60 + 1e-3)
        val x = rival.x
        game.update(0.2)
        assertEquals(x, rival.x, 1e-9)
    }

    /** Un proyectil del rival justo en el anillo del aura de tu pájaro (en el ángulo [angle]), volando hacia él. */
    private fun DuelGame.shotAtAura(skill: PetSkillEntity = PetSkillsCatalog.tide, angle: Double = 0.0): DuelShot {
        val me = player
        val r = auraRadius(me)
        val shot = DuelShot(
            DuelSide.Opponent, skill, me.x + cos(angle) * r, me.y + sin(angle) * r,
            -cos(angle) * DuelBalance.PROJECTILE_SPEED, -sin(angle) * DuelBalance.PROJECTILE_SPEED,
        )
        shots += shot
        return shot
    }

    @Test
    fun anAuraTouchingTheRivalHitsOnlyItWithThePassive1EffectBothBounceAndItGoesOut() {
        val game = auraDuel(PetSkillsCatalog.torch)
        val (me, rival) = game.player to game.opponent
        // El anillo es entero: lo toca por cualquier lado.
        val d = game.auraRadius(me)
        rival.x = me.x - d * 0.7; rival.y = me.y + d * 0.7
        game.update(1e-4)
        assertTrue(rival.isBurning, "le quema (la pasiva 1 del fuego)")
        assertTrue(!me.isBurning && me.health == 100.0, "a su dueño no le pasa nada")
        assertTrue(me.bumpLeft > 0.0 && rival.bumpLeft > 0.0, "rebotan los dos")
        assertEquals(DuelBalance.cooldownFor(SkillRange.defensive), me.auraCooldown, 1e-6, "y se apaga")
        assertTrue(game.shots.none { it.owner == DuelSide.Player }, "el aura no dispara")
    }

    @Test
    fun everyAttackTouchingTheAuraTriggersItAndTurnsItOffUnlessItIsSteadfast() {
        // Siempre salta, toque por donde toque el anillo.
        for (angle in listOf(0.0, 1.5, 3.0, 4.5)) {
            val game = auraDuel(PetSkillsCatalog.petrify)
            val shot = game.shotAtAura(angle = angle)
            game.update(1e-4)
            assertTrue(shot !in game.shots, "bloqueado en el ángulo $angle")
            assertTrue(game.player.auraCooldown > 0.0, "y el aura se apaga")
        }
    }

    @Test
    fun geomancyBlocksTheAttackItCatches() {
        val game = auraDuel(PetSkillsCatalog.petrify)
        val shot = game.shotAtAura(PetSkillsCatalog.fireTongues)
        game.update(1e-4)
        assertTrue(shot !in game.shots)
        assertTrue(game.player.burns.isEmpty())
        assertEquals(100.0, game.player.health, 1e-9)
    }

    @Test
    fun theTorchPlateBurstsBurningNearbyEnemiesButTheAttackStillComes() {
        val game = auraDuel(PetSkillsCatalog.torch)
        val shot = game.shotAtAura()
        // El rival disparó desde muy cerca: el estallido le quema.
        game.opponent.x = shot.x + game.birdSize * 0.6; game.opponent.y = shot.y
        game.update(1e-4)
        assertTrue(shot in game.shots, "no para el ataque")
        assertTrue(game.opponent.isBurning)
        assertTrue(game.effects.any { it.kind == DuelEffect.Kind.FireBurst })
        assertTrue(game.player.burns.isEmpty(), "a su dueño no le quema")
    }

    @Test
    fun zephyrLaunchesItsOwnerAtDoubleSpeedAwayFromTheAttack() {
        val game = auraDuel(PetSkillsCatalog.zephyr)
        val me = game.player
        val speed = hypot(me.vx, me.vy)
        val shot = game.shotAtAura()
        val (sx, sy) = shot.x - me.x to shot.y - me.y
        game.update(1e-4)
        assertEquals(speed * DuelBalance.ZEPHYR_LAUNCH_FACTOR, hypot(me.vx, me.vy), 1e-6)
        assertTrue(me.vx * sx + me.vy * sy < 0.0, "hacia el lado contrario al ataque")
    }

    @Test
    fun chillFreezesTheEnemyShotForAMoment() {
        val game = auraDuel(PetSkillsCatalog.healing)
        game.player.x = game.width / 2; game.player.y = game.height / 2
        val shot = game.shotAtAura()
        game.update(1e-4)
        val (x, y) = shot.x to shot.y
        game.player.x += game.birdSize * 3 // se aparta para que no le dé
        game.update(DuelBalance.CHILL_FREEZE_SECONDS * 0.8)
        assertEquals(x to y, shot.x to shot.y, "quieto mientras está helado")
        game.update(DuelBalance.CHILL_FREEZE_SECONDS)
        game.update(0.05)
        assertTrue(shot.x != x || shot.y != y || shot !in game.shots, "luego sigue")
    }

    @Test
    fun staticShockSendsALightningBoltBackWithin20Degrees() {
        val game = auraDuel(PetSkillsCatalog.staticShock)
        val shot = game.shotAtAura()
        val back = atan2(-shot.vy, -shot.vx)
        game.update(1e-4)
        val ray = game.shots.single { it.owner == DuelSide.Player }
        assertEquals(PetElement.electric, ray.skill.element)
        val diff = abs(((ray.angle - back + 3 * PI) % (2 * PI)) - PI)
        assertTrue(diff <= DuelBalance.STATIC_RAY_SPREAD + 1e-6, "desvío $diff")
    }

    @Test
    fun sacredAuraHitsLikeGleamAndAbsorbsAttacksHealingTheirDamage() {
        val game = auraDuel(PetSkillsCatalog.sacredAura)
        val me = game.player
        me.health = 50.0
        // Con 100 de confianza no puede absorberlo: el ataque sigue y sube la confianza (+5).
        val first = game.shotAtAura()
        game.update(1e-4)
        assertTrue(first in game.shots, "no lo absorbe")
        assertEquals(105.0, me.confidence, 1e-9, "sube como un acierto de luz")
        game.shots.remove(first)
        me.auraCooldown = 0.0 // se apaga al tocarlo: se enciende a mano para el siguiente
        // Con extra (105): lo absorbe, se cura su daño y la confianza vuelve a 100.
        val second = game.shotAtAura()
        game.update(1e-4)
        assertTrue(second !in game.shots, "lo absorbe")
        assertEquals(50.0 + game.hitDamage(game.opponent.fighter), me.health, 1e-9, "y se cura su daño")
        assertEquals(100.0, me.confidence, 1e-9, "gasta el extra")
        me.auraCooldown = 0.0
        // La siguiente subida es la que tocaba después (+5, +10 → +15).
        val third = game.shotAtAura()
        game.update(1e-4)
        assertTrue(third in game.shots)
        assertEquals(115.0, me.confidence, 1e-9)
        game.shots.remove(third)
        // Al tocar al rival: golpe de luz (le quita vida y a ti te sube la confianza).
        me.auraCooldown = 0.0
        game.opponent.x = me.x + game.auraRadius(me); game.opponent.y = me.y
        val before = me.confidence
        game.update(1e-4)
        assertTrue(game.opponent.health < 100.0)
        assertTrue(me.confidence > before)
    }

    @Test
    fun veilBurstsWhenItTouchesAnAttackHittingWhoIsNearAndComesBackBigger() {
        val game = auraDuel(PetSkillsCatalog.drain)
        val me = game.player
        val radius = game.auraRadius(me)
        // El rival está dentro del estallido (pero fuera del anillo).
        game.opponent.x = me.x + radius * 1.8; game.opponent.y = me.y
        val shot = game.shotAtAura()
        game.update(1e-4)
        assertTrue(shot in game.shots, "no lo para")
        assertTrue(game.opponent.health < 100.0, "el estallido le hace daño")
        assertEquals(1, game.opponent.darkHitsTaken, "con el efecto de la oscuridad")
        assertTrue(me.auraCooldown > 0.0, "se apaga como todas")
        assertTrue(game.effects.any { it.kind == DuelEffect.Kind.VeilBurst && it.size == radius * DuelBalance.VEIL_BURST_RADIUS_FACTOR })
        assertTrue(game.effects.none { it.kind == DuelEffect.Kind.AuraBreak })
        assertEquals(radius + game.birdSize * DuelBalance.VEIL_GROWTH_PER_CATCH, game.auraRadius(me), 1e-6, "vuelve más grande")
        me.auraCooldown = 0.0
        game.opponent.confidence = 100.0
        game.opponent.darkMark = DuelBalance.DARK_MARK_SECONDS
        // Al tocar al rival marcado: Penumbra (le quita confianza), sin robarla.
        game.shots.clear()
        val mine = me.confidence
        game.opponent.x = me.x + game.auraRadius(me); game.opponent.y = me.y
        game.update(1e-4)
        assertTrue(game.opponent.confidence < 100.0)
        assertEquals(mine, me.confidence, 1e-9)
    }

    @Test
    fun bindCatchesAttacksReturningHalfTheDamageAndTakingTheRest() {
        val game = auraDuel(PetSkillsCatalog.bind, rival = fighter(skill = PetSkillsCatalog.tide))
        val hit = game.hitDamage(game.opponent.fighter)
        val shot = game.shotAtAura()
        game.update(1e-4)
        assertTrue(shot !in game.shots)
        assertEquals(100.0 - hit * DuelBalance.BIND_REFLECT_FRACTION, game.opponent.health, 1e-6, "le devuelve la mitad")
        assertEquals(100.0 - hit * (1 - DuelBalance.BIND_REFLECT_FRACTION), game.player.health, 1e-6, "y recibe el resto")
    }

    @Test
    fun theRivalLaunchesItsManualSkillByItself() {
        // Con un área que tarda en caer (el ciclón cae al instante y no llega a verse en blasts).
        val game = DuelGame(harmless(), fighter(damage = 0.0, manual = PetSkillsCatalog.runeCircle), Random(5))
        var launched = false
        repeat(60 * 6) {
            game.update(1.0 / 60)
            if (game.blasts.any { it.owner == DuelSide.Opponent }) launched = true
        }
        assertTrue(launched)
    }

    @Test
    fun duelsWithEveryCombatSkillEndWithAWinner() {
        for (skill in PetSkillsCatalog.combatSkills) {
            val game = DuelGame(fighter(skill = skill), fighter(skill = PetSkillsCatalog.combatGrid[0][0]), Random(11))
            game.run(3000.0)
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

/** La activa 5 que deja la zona [kind] con su Réplica (SkillUpgrades.zoneOf): su hoja pinta la zona. */
internal fun zoneSkill(kind: ZoneKind) = when (kind) {
    ZoneKind.blood -> PetSkillsCatalog.hemorrhage
    ZoneKind.light -> PetSkillsCatalog.judgment
    ZoneKind.static -> PetSkillsCatalog.electricStorm
    ZoneKind.heat -> PetSkillsCatalog.fireTower
    ZoneKind.mist -> PetSkillsCatalog.glaciation
}
