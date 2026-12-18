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
import com.petbattle.features.combat.presentation.game.DuelSprites
import com.petbattle.features.combat.presentation.game.drawDuel
import com.petbattle.features.combat.presentation.widgets.DuelSidebarWidth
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

    private fun sprites(game: DuelGame) = DuelSprites(
        background = img("biome_woodland"),
        team = mapOf(game.player.fighter.species to img("pet_${game.player.fighter.species.name}")),
        opponents = game.allOpponentFighters.map { it.species }.distinct().associateWith { img("pet_kestrel") },
        sheets = (game.player.fighter.skills + game.opponent.fighter.skills + listOfNotNull(game.player.fighter.passiveSkill, game.opponent.fighter.passiveSkill))
            .filter { File(res, "skill_${it.id}.png").exists() }
            .associate { it.id to img("skill_${it.id}") },
        elements = PetElement.entries.associateWith { img("skill_${it.name}") },
        absorbs = (game.player.fighter.skills + game.opponent.fighter.skills)
            .filter { File(res, "skill_${it.id}_absorb.png").exists() }
            .associate { it.id to img("skill_${it.id}_absorb") },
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
    fun rendersSandAndABlindRival() {
        // Arenal: un puñado de arena en vuelo y el rival cegado (nube de arena en los ojos).
        val game = DuelGame(fighter(PetSpecies.crow, PetSkillsCatalog.sand, null), fighter(PetSpecies.kestrel, PetSkillsCatalog.earthRock, null), Random(3))
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0; f.paralyzedLeft = 100.0 }
        game.player.x = 300.0; game.player.y = 450.0
        game.opponent.x = 900.0; game.opponent.y = 350.0
        game.opponent.blindLeft = 0.5
        game.shots += DuelShot(DuelSide.Player, PetSkillsCatalog.sand, 560.0, 420.0, 600.0, -50.0)
        game.update(1.0 / 60)
        assertTrue(render(game, "duel-sand").length() > 0)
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
                        Modifier.width(DuelSidebarWidth).fillMaxHeight().padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FighterCard(game.opponent, game.hitDamage(game.opponent.fighter), isPlayer = false)
                        FighterCard(game.player, game.hitDamage(game.player.fighter), isPlayer = true)
                    }
                }
            }
            file.writeBytes(scene.render().encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
        return file
    }
}
