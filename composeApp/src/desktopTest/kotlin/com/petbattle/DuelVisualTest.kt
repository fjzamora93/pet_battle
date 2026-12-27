package com.petbattle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelBurn
import com.petbattle.features.combat.presentation.game.DuelShot
import com.petbattle.features.combat.presentation.game.DuelFireZone
import com.petbattle.features.combat.presentation.game.DuelParalysis
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.features.combat.presentation.game.DuelMark
import com.petbattle.features.combat.presentation.game.DuelZone
import com.petbattle.shared_features.pet_skills.domain.ZoneKind
import com.petbattle.features.combat.presentation.game.DuelSprites
import com.petbattle.features.combat.presentation.game.drawDuel
import com.petbattle.design_system.components.DuelSidebarWidth
import com.petbattle.design_system.GameUi
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.background
import com.petbattle.features.combat.presentation.widgets.FighterCard
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.random.Random
import com.petbattle.features.combat.presentation.game.DuelEffect
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Test de humo del duelo: monta una situación con halos, virotes, el círculo del Vampirismo y
 * un pájaro al que le están robando vida, y la renderiza fuera de pantalla en
 * build/visual/duel-*.png, con las fichas de los dos en la barra lateral.
 */
class DuelVisualTest {
    private val res = File("src/commonMain/composeResources/drawable")
    private fun img(name: String): ImageBitmap =
        Image.makeFromEncoded(File(res, "$name.png").readBytes()).toComposeImageBitmap()

    private fun fighter(species: PetSpecies, auto: PetSkillEntity, manual: PetSkillEntity?) = DuelFighter(
        name = species.name, species = species, level = 3, autoSkill = auto, manualSkill = manual,
        element = auto.element!!, stats = PetCombatStats(3.6, 3.6, 1.4, 1.4, 100.0), health = 80.0,
    )

    /** Fichero de la hoja de las especies que lleva el jugador en estas pruebas (se llaman por su nombre en español). */
    private fun sheetOf(species: PetSpecies): String = when (species) {
        PetSpecies.crow -> "pet_cuervo"
        PetSpecies.magpie -> "pet_urraca"
        PetSpecies.kestrel -> "pet_cernicalo"
        else -> error("Falta la hoja de ${species.name}")
    }

    private fun sprites(game: DuelGame) = DuelSprites(
        background = img("biome_woodland"),
        team = mapOf(game.player.fighter.species to img(sheetOf(game.player.fighter.species))),
        opponents = game.allOpponentFighters.map { it.species }.distinct().associateWith { img("pet_cernicalo") },
        sheets = (game.player.fighter.skills + game.opponent.fighter.skills + listOfNotNull(game.player.fighter.passiveSkill, game.opponent.fighter.passiveSkill))
            .filter { File(res, "skill_${it.id}.png").exists() }
            .associate { it.id to img("skill_${it.id}") },
        elements = PetElement.entries.associateWith { img("skill_${it.name}") },
        absorbs = (game.player.fighter.skills + game.opponent.fighter.skills)
            .filter { File(res, "skill_${it.id}_absorb.png").exists() }
            .associate { it.id to img("skill_${it.id}_absorb") },
        rebounds = listOfNotNull(game.player.fighter.passiveSkill, game.opponent.fighter.passiveSkill)
            .filter { File(res, "skill_${it.id}_rebound.png").exists() }
            .associate { it.id to img("skill_${it.id}_rebound") },
        flameTongues = img("skill_fire_tongues"),
    )

    @Test
    fun rendersBloodSkillsAndTheSidebar() {
        val game = DuelGame(
            fighter(PetSpecies.crow, PetSkillsCatalog.bind, PetSkillsCatalog.vampirism),
            fighter(PetSpecies.kestrel, PetSkillsCatalog.torch, PetSkillsCatalog.hemorrhage),
            Random(4),
        )
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0 }
        game.player.x = 500.0; game.player.y = 420.0
        game.opponent.x = 900.0; game.opponent.y = 380.0
        game.update(0.3)
        // Al rival le están robando vida (se ven las gotitas) y le golpea un disparo de sangre.
        game.opponent.bleed = DuelBurn(0.25, DuelBalance.DOT_BASE_TICKS)
        game.shots += DuelShot(
            DuelSide.Player, PetSkillsCatalog.bloodCharm, 700.0, 300.0, 1.0, 0.0,
        )
        val file = render(game, "duel-blood")
        assertTrue(file.length() > 0)
    }

    @Test
    fun rendersChargedLightShots() {
        // Arriba, los tres proyectiles de luz normales; abajo, los mismos cargados (han absorbido
        // un ataque: 50 % más grandes y con su partícula de luz cargada).
        val game = DuelGame(
            fighter(PetSpecies.crow, PetSkillsCatalog.lightGlare, PetSkillsCatalog.lightSpear),
            fighter(PetSpecies.kestrel, PetSkillsCatalog.flash, null),
            Random(4),
        )
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 150.0; game.player.y = 600.0
        game.opponent.x = 1100.0; game.opponent.y = 600.0
        game.update(0.3)
        for ((i, skill) in listOf(PetSkillsCatalog.lightGlare, PetSkillsCatalog.flash, PetSkillsCatalog.lightSpear).withIndex()) {
            val x = 350.0 + i * 250.0
            game.shots += DuelShot(DuelSide.Player, skill, x, 180.0, 1.0, 0.0, canHit = false)
            game.shots += DuelShot(DuelSide.Player, skill, x, 380.0, 1.0, 0.0, canHit = false).apply { absorbed = 3.0; isCharged = true }
        }
        val file = render(game, "duel-light-charged")
        assertTrue(file.length() > 0)
    }

    @Test
    fun rendersMegasparkRay() {
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.megaspark, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(2))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 900.0; game.opponent.y = 380.0
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.megaspark, game.width - 1.0, 330.0, -1800.0, 150.0, ray = true)
        game.shots.first().x = 700.0; game.shots.first().y = 400.0
        assertTrue(render(game, "duel-megaspark").length() > 0)
    }

    @Test
    fun rendersFireZonesAndIceShards() {
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.heatLaser, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.iceNeedle, null), Random(2))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 800.0; game.opponent.y = 380.0
        game.fireZones += DuelFireZone(DuelSide.Player, PetSkillsCatalog.heatLaser, 0.0, 250.0, 10.0)
        game.fireZones += DuelFireZone(DuelSide.Player, PetSkillsCatalog.heatLaser, 600.0, game.height, 10.0)
        game.shots += DuelShot(DuelSide.Opponent, PetSkillsCatalog.iceNeedle, 420.0, 400.0, -500.0, -300.0, sizeFactor = 0.6, shard = true)
        game.shots += DuelShot(DuelSide.Opponent, PetSkillsCatalog.iceNeedle, 420.0, 500.0, -500.0, 300.0, sizeFactor = 0.6, shard = true)
        // Una esquirla clavada en el borde izquierdo y otra en el de arriba.
        game.shots += DuelShot(DuelSide.Opponent, PetSkillsCatalog.iceNeedle, 30.0, 560.0, -500.0, 200.0, sizeFactor = 0.6, shard = true).also { it.stuckLeft = 3.0 }
        game.shots += DuelShot(DuelSide.Opponent, PetSkillsCatalog.iceNeedle, 900.0, 30.0, 200.0, -500.0, sizeFactor = 0.6, shard = true).also { it.stuckLeft = 3.0 }
        game.fireZones.forEach { it.age = 1.0 }
        game.update(0.05)
        assertTrue(render(game, "duel-fire-zones").length() > 0)
    }

    @Test
    fun rendersHeatLaserAndFireBursts() {
        // Láser de calor: el del jugador volando hacia la derecha (con su haz detrás) y, al lado,
        // estallidos en llamas en distintos momentos (al empezar, a mitad y al final).
        for ((seconds, name) in listOf(0.15 to "0.15", 0.35 to "0.35")) {
            val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.heatLaser, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(2))
            game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
            for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
            game.player.x = 150.0; game.player.y = 250.0
            game.opponent.x = 900.0; game.opponent.y = 600.0
            game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.heatLaser, 150.0, 250.0, 1400.0, 120.0, canHit = false)
            var t = 0.0
            while (t < seconds) { game.update(1.0 / 60); t += 1.0 / 60 }
            for ((i, age) in listOf(0.03, 0.1, 0.2, 0.32, 0.45).withIndex()) {
                game.effects += DuelEffect(DuelEffect.Kind.FireBurst, 150.0 + i * 160.0, 520.0, skill = PetSkillsCatalog.heatLaser, side = DuelSide.Player)
                    .also { it.age = age }
            }
            assertTrue(render(game, "duel-heat-laser-$name").length() > 0)
        }
    }

    @Test
    fun rendersCrimsonCharm() {
        // Tu pájaro (sangre) ha hechizado al rival: el hilo entre los dos y los corazones sobre el
        // rival; otro Encanto carmesí en vuelo.
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.bloodCharm, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0 }
        game.player.paralyzedLeft = 100.0
        game.player.x = 300.0; game.player.y = 520.0
        game.opponent.x = 900.0; game.opponent.y = 330.0
        game.opponent.vx = 120.0; game.opponent.vy = 60.0
        game.opponent.cooldown = 100.0
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.bloodCharm, game.opponent.x - 40.0, game.opponent.y, 600.0, 0.0)
        game.update(1.0 / 60)
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.bloodCharm, 500.0, 700.0, 600.0, -150.0)
        repeat(6) { game.update(0.06) }
        game.opponent.flash = 0.0
        assertTrue(game.opponent.isCharmed)
        assertTrue(render(game, "duel-charm").length() > 0)
    }

    @Test
    fun rendersNightmare() {
        // Pesadilla (oscuridad) contra un rival con la confianza al mínimo: el murciélago sale
        // al máximo de grande (× 1,4, ver DuelGame.darkGrowth), y su impacto, en el que se abren los ojos.
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.nightmare, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0 }
        game.opponent.paralyzedLeft = 100.0
        game.opponent.confidence = game.opponent.fighter.stats.maxConfidence * DuelBalance.MIN_CONFIDENCE_FRACTION
        game.player.x = 250.0; game.player.y = 450.0
        game.opponent.x = 950.0; game.opponent.y = 300.0
        game.player.cooldown = 0.0
        game.update(1.0 / 60)
        repeat(20) { game.update(1.0 / 60) }
        game.effects += DuelEffect(DuelEffect.Kind.Impact, 900.0, 650.0, skill = PetSkillsCatalog.nightmare, side = DuelSide.Player, scale = 1.4).also { it.age = 0.15 }
        assertTrue(game.shots.any { it.skill == PetSkillsCatalog.nightmare && it.sizeFactor > 1.3 })
        // Ha atrapado una Pesadilla anterior: lleva el brillo del crítico guardado.
        game.player.nightmareCrit = true
        assertTrue(render(game, "duel-nightmare").length() > 0)
    }

    @Test
    fun rendersTheDarkMarkAndTheDarkBirds() {
        // Ejército espectral: varios pájaros oscuros rebotando, uno recién salido del enemigo marcado.
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.darkShade, PetSkillsCatalog.spectralArmy), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 250.0; game.player.y = 450.0
        game.opponent.x = 1200.0; game.opponent.y = 300.0
        game.player.darkBirdsReleased = 6
        game.player.paralyzedLeft = 0.0
        game.player.cooldown = 1e9
        game.player.manualCooldown = 0.0
        assertTrue(game.tapManual(900.0, 300.0))
        game.player.paralyzedLeft = 100.0
        repeat(180) { game.update(1.0 / 60) }
        repeat(2) {
            game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.darkShade, game.opponent.x, game.opponent.y, 1.0, 0.0)
            game.update(1.0 / 60)
        }
        repeat(15) { game.update(1.0 / 60) }
        assertTrue(game.opponent.isDarkened && game.darkBirds.isNotEmpty())
        assertTrue(render(game, "duel-dark-birds").length() > 0)
    }

    @Test
    fun rendersGaleWhirls() {
        // Vendaval: un remolino creciendo donde se lanzó y otro ya al máximo, volando hacia el rival.
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.gale, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 250.0; game.player.y = 450.0
        game.opponent.x = 1050.0; game.opponent.y = 300.0
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.gale, 330.0, 600.0, 0.0, 0.0, sizeFactor = 1.2, canHit = false)
            .also { it.chargeLeft = 1.0; it.launchSpeed = 600.0; it.age = 0.3 }
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.gale, 700.0, 350.0, 600.0, -150.0, sizeFactor = 2.2)
        game.update(1.0 / 60)
        assertTrue(render(game, "duel-gale").length() > 0)
    }

    @Test
    fun rendersPolarCircleAndAFrozenRival() {
        // Círculo polar encendido alrededor de tu pájaro y el rival congelado (bloque de hielo, tinte azul).
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.earthRock, null).copy(autoSkill = null, passiveSkill = PetSkillsCatalog.healing),
            fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 900.0; game.opponent.y = 350.0
        game.opponent.paralysis = DuelParalysis.Frozen
        game.opponent.slowLeft = 2.0
        // Un ataque del rival helado por el anillo: lleva encima el bloque de hielo.
        game.shots += DuelShot(DuelSide.Opponent, PetSkillsCatalog.fireBurn, 520.0, 450.0, -600.0, 0.0).also { it.frozenLeft = 2.0 }
        game.update(1.0 / 60)
        assertTrue(render(game, "duel-polar-circle").length() > 0)
    }

    @Test
    fun rendersSand() {
        // Arenal: un puñado de arena en vuelo.
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.sand, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 900.0; game.opponent.y = 350.0
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.sand, 560.0, 420.0, 600.0, -50.0)
        game.update(1.0 / 60)
        assertTrue(render(game, "duel-sand").length() > 0)
    }

    @Test
    fun rendersTheStaticRebound() {
        // Electricidad estática: el rayo gordo que devuelve el anillo al tocar un ataque.
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.earthRock, null).copy(autoSkill = null, passiveSkill = PetSkillsCatalog.staticShock),
            fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 900.0; game.opponent.y = 350.0
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.electricBolt, 560.0, 420.0, 600.0, -200.0).also { it.reboundOf = PetSkillsCatalog.staticShock }
        game.update(1.0 / 60)
        assertTrue(render(game, "duel-static-rebound").length() > 0)
    }

    @Test
    fun rendersTheShortRangeSkills() {
        // Las activas de nivel 2, cada una a media vida: el jugador dispara a un rival quieto.
        for ((skill, seconds, name) in listOf(
            PetSkillsCatalog.fireTongues to 0.62, PetSkillsCatalog.tide to 0.5, PetSkillsCatalog.blizzard to 0.6,
            PetSkillsCatalog.electricSpark to 1.15, PetSkillsCatalog.stone to 0.15, PetSkillsCatalog.bloodFang to 0.2,
            PetSkillsCatalog.darkOrb to 0.2, PetSkillsCatalog.flash to 1.35,
        ).map { (skill, seconds) -> Triple(skill, seconds, "duel-short-${skill.id}") } + listOf(
            // Lenguas de fuego y Marea al acabar su alcance: la cabeza ha estallado y queda la estela.
            Triple(PetSkillsCatalog.fireTongues, 1.0, "duel-short-end-fire_tongues"),
            Triple(PetSkillsCatalog.tide, 1.0, "duel-short-end-water_tide"),
        )) {
            val game = DuelGame(fighter(PetSpecies.crow, skill, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
            game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
            for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0 }
            game.player.x = 300.0; game.player.y = 450.0
            game.opponent.x = 300.0 + game.birdSize * 3.8; game.opponent.y = 420.0
            game.opponent.paralyzedLeft = 100.0
            game.player.cooldown = 0.0
            game.update(1.0 / 60)
            game.player.paralyzedLeft = 100.0
            var t = 0.0
            while (t < seconds) { game.update(1.0 / 60); t += 1.0 / 60 }
            assertTrue(render(game, name).length() > 0)
        }
    }

    @Test
    fun rendersTheCones() {
        // Las activas de nivel 4 (conos), cada una en varios momentos para ver cómo avanza: el jugador la lanza al rival quieto.
        for ((skill, seconds, name) in listOf(
            Triple(PetSkillsCatalog.waterCone, 0.4, "water_cone-0.4"),
            Triple(PetSkillsCatalog.waterCone, 0.9, "water_cone-0.9"),
            Triple(PetSkillsCatalog.waterCone, 1.8, "water_cone-1.8"),
            Triple(PetSkillsCatalog.waterCone, 2.08, "water_cone-2.08"),
            Triple(PetSkillsCatalog.waterCone, 2.25, "water_cone-2.25"),
            Triple(PetSkillsCatalog.electricCone, 0.3, "electric_cone-0.3"),
            Triple(PetSkillsCatalog.electricCone, 0.7, "electric_cone-0.7"),
            Triple(PetSkillsCatalog.electricCone, 1.1, "electric_cone-1.1"),
            Triple(PetSkillsCatalog.airCone, 0.3, "air_cone-0.3"),
            Triple(PetSkillsCatalog.airCone, 0.8, "air_cone-0.8"),
            Triple(PetSkillsCatalog.airCone, 1.3, "air_cone-1.3"),
            Triple(PetSkillsCatalog.fireCone, 0.3, "fire_cone-0.3"),
            Triple(PetSkillsCatalog.fireCone, 0.7, "fire_cone-0.7"),
            Triple(PetSkillsCatalog.fireCone, 1.3, "fire_cone-1.3"),
            Triple(PetSkillsCatalog.earthCone, 0.4, "earth_cone-0.4"),
            Triple(PetSkillsCatalog.earthCone, 1.1, "earth_cone-1.1"),
            Triple(PetSkillsCatalog.earthCone, 2.2, "earth_cone-2.2"),
            Triple(PetSkillsCatalog.lightCone, 0.3, "light_cone-0.3"),
            Triple(PetSkillsCatalog.lightCone, 0.7, "light_cone-0.7"),
            Triple(PetSkillsCatalog.lightCone, 1.05, "light_cone-1.05"),
            Triple(PetSkillsCatalog.darkCone, 0.5, "darkness_cone-0.5"),
            Triple(PetSkillsCatalog.bloodCone, 0.25, "blood_cone-0.25"),
            Triple(PetSkillsCatalog.bloodCone, 0.43, "blood_cone-0.43"),
            Triple(PetSkillsCatalog.bloodCone, 0.6, "blood_cone-0.6"),
        )) {
            val basic = PetSkillsCatalog.byElement.getValue(skill.element!!).first()
            val game = DuelGame(fighter(PetSpecies.crow, basic, skill), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
            game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
            for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
            game.player.x = 420.0; game.player.y = 450.0
            game.opponent.x = 420.0 + game.birdSize * 2.2; game.opponent.y = 400.0
            game.player.paralyzedLeft = 0.0
            game.player.manualCooldown = 0.0
            game.player.cooldown = 1e9 // la automática no dispara
            assertTrue(game.tapManual(game.opponent.x, game.opponent.y))
            game.player.paralyzedLeft = 100.0
            var t = 0.0
            while (t < seconds) { game.update(1.0 / 60); t += 1.0 / 60 }
            assertTrue(render(game, "duel-cone-$name").length() > 0)
        }
    }

    @Test
    fun rendersTheAreaBlasts() {
        // Las activas de nivel 5 (áreas) en varios momentos: el aro cerrándose (antes de los 0,4 s), el
        // golpe, la réplica (fuego y electricidad) y el anillo de hielo esperando su segundo golpe.
        val areas = listOf(
            PetSkillsCatalog.fireTower, PetSkillsCatalog.butterflies, PetSkillsCatalog.electricStorm, PetSkillsCatalog.glaciation,
            PetSkillsCatalog.runeCircle, PetSkillsCatalog.judgment, PetSkillsCatalog.shadows, PetSkillsCatalog.hemorrhage,
        )
        for (skill in areas) for (seconds in listOf(0.1, 0.3, 0.45, 0.6, 0.8, 1.6)) {
            val basic = PetSkillsCatalog.byElement.getValue(skill.element!!).first()
            val game = DuelGame(fighter(PetSpecies.crow, basic, skill), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
            game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
            for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
            game.player.x = 300.0; game.player.y = 450.0
            game.opponent.x = 640.0; game.opponent.y = 380.0
            game.player.paralyzedLeft = 0.0
            game.player.manualCooldown = 0.0
            game.player.cooldown = 1e9 // la automática no dispara
            assertTrue(game.tapManual(game.opponent.x, game.opponent.y))
            game.player.paralyzedLeft = 100.0
            var t = 0.0
            while (t < seconds) { game.update(1.0 / 60); t += 1.0 / 60 }
            assertTrue(render(game, "duel-area-${skill.id}-$seconds").length() > 0)
        }
    }

    @Test
    fun rendersTheZonesAndMarksOfTheAreas() {
        // Las cuatro zonas de la Réplica, un enemigo marcado y otro de piedra.
        val basic = PetSkillsCatalog.byElement.getValue(PetElement.earth).first()
        val game = DuelGame(fighter(PetSpecies.crow, basic, PetSkillsCatalog.runeCircle), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 900.0; game.opponent.y = 380.0
        val kinds = listOf(ZoneKind.blood, ZoneKind.light, ZoneKind.static, ZoneKind.heat)
        for ((i, kind) in kinds.withIndex()) game.zones += DuelZone(DuelSide.Player, kind, 200.0 + 250.0 * i, 170.0, game.birdSize * 0.69)
        game.marks += DuelMark(DuelSide.Player, PetSkillsCatalog.runeCircle, game.player)
        game.opponent.paralysis = DuelParalysis.Petrified
        var t = 0.0
        while (t < 1.0) { game.update(1.0 / 60); t += 1.0 / 60 }
        assertTrue(render(game, "duel-area-zones").length() > 0)
    }

    @Test
    fun rendersTheDarkTendrilsOpeningWithDarkHits() {
        // Zarcillos de oscuridad con 9 golpes de oscuridad en el rival: +90° de abertura y más zarcillos.
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.byElement.getValue(PetElement.darkness).first(), PetSkillsCatalog.darkCone), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 420.0; game.player.y = 450.0
        game.opponent.x = 420.0 + game.birdSize * 2.2; game.opponent.y = 400.0
        game.opponent.darkHitsTaken = 9
        game.player.paralyzedLeft = 0.0
        game.player.manualCooldown = 0.0
        game.player.cooldown = 1e9
        assertTrue(game.tapManual(game.opponent.x, game.opponent.y))
        game.player.paralyzedLeft = 100.0
        var t = 0.0
        while (t < 0.5) { game.update(1.0 / 60); t += 1.0 / 60 }
        assertTrue(render(game, "duel-cone-darkness_cone-9hits").length() > 0)
    }

    @Test
    fun rendersLightSpear() {
        // Lanza de luz: el láser de tu pájaro marcando la dirección y, del rival, un rayo arcoíris
        // ya disparado con su estela.
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.lightSpear, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.lightSpear, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0 }
        game.player.x = 250.0; game.player.y = 300.0
        game.opponent.x = 1000.0; game.opponent.y = 650.0
        game.player.cooldown = 0.0
        game.opponent.cooldown = 0.0
        game.update(1.0 / 60)
        game.player.paralyzedLeft = 100.0
        game.opponent.paralyzedLeft = 100.0
        // El del rival ya ha disparado su rayo; el tuyo sigue marcando.
        game.aimLasers.first { it.owner == DuelSide.Opponent }.left = 0.0
        game.aimLasers.first { it.owner == DuelSide.Player }.left = 0.8
        repeat(12) { game.update(1.0 / 60) }
        assertTrue(game.aimLasers.any { it.owner == DuelSide.Player })
        assertTrue(game.shots.any { it.beam })
        assertTrue(render(game, "duel-light-spear").length() > 0)
    }

    @Test
    fun rendersAuras() {
        // Tu pájaro con el Velo y el rival con la Antorcha (los anillos enteros); en el segundo
        // momento, las sombras del Velo creciendo.
        val game = DuelGame(
            fighter(PetSpecies.crow, PetSkillsCatalog.darkShade, null).copy(passiveSkill = PetSkillsCatalog.drain),
            fighter(PetSpecies.kestrel, PetSkillsCatalog.fireBurn, null).copy(passiveSkill = PetSkillsCatalog.torch),
            Random(4),
        )
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 380.0; game.player.y = 400.0
        game.opponent.x = 900.0; game.opponent.y = 400.0
        game.update(0.3)
        assertTrue(render(game, "duel-auras-1").length() > 0)
        game.update(0.5)
        game.player.veilGrowth = 0.2
        game.effects += DuelEffect(DuelEffect.Kind.VeilBurst, game.player.x, game.player.y, skill = PetSkillsCatalog.drain, side = game.player.side, size = game.auraRadius(game.player) * 2)
        game.update(0.15)
        assertTrue(render(game, "duel-auras-2").length() > 0)
    }

    private fun render(game: DuelGame, name: String): File {
        val out = File("build/visual").apply { mkdirs() }
        val sprites = sprites(game)
        val file = File(out, "$name.png")
        ImageComposeScene(1280, 720).use { scene ->
            scene.setContent {
                val text = rememberTextMeasurer()
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawDuel(game, sprites, text, scale = size.height / DuelBalance.ARENA_HEIGHT.toFloat())
                        }
                    }
                    Column(
                        // Como la barra lateral de CombatScreen: superficie oscura y una raya entre los dos.
                        Modifier.width(DuelSidebarWidth).fillMaxHeight().background(GameUi.Surface).padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FighterCard(game.opponent, game.hitDamage(game.opponent.fighter), isPlayer = false)
                        Box(Modifier.fillMaxWidth().height(1.dp).background(GameUi.SurfaceEdge))
                        FighterCard(game.player, game.hitDamage(game.player.fighter), isPlayer = true)
                    }
                }
            }
            file.writeBytes(scene.render().encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
        return file
    }
}
