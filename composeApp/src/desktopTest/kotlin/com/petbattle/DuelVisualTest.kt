package com.petbattle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import com.petbattle.features.combat.presentation.widgets.FighterCard
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.use
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.features.combat.presentation.game.DuelSprites
import com.petbattle.features.combat.presentation.game.drawDuel
import com.petbattle.features.combat.presentation.widgets.SkillBar
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Test de humo del duelo: monta situaciones con cada tipo de alcance (aura defensiva, diana de
 * un área canalizándose, proyectil de corto alcance encogiendo) y las renderiza fuera de
 * pantalla en build/visual/duel-*.png, con la barra de habilidades.
 */
class DuelVisualTest {
    private val res = File("src/commonMain/composeResources/drawable")
    private fun img(name: String): ImageBitmap =
        Image.makeFromEncoded(File(res, "$name.png").readBytes()).toComposeImageBitmap()

    private fun fighter(species: PetSpecies, skills: List<PetSkillEntity>) = DuelFighter(
        name = species.name, species = species, level = 3, skills = skills, element = skills.first().element!!,
        stats = PetCombatStats(3.6, 3.6, 1.4, 1.4, 100.0), health = 80.0,
    )

    private fun sprites(game: DuelGame) = DuelSprites(
        background = img("biome_woodland"),
        birds = mapOf(DuelSide.Player to img("pet_crow"), DuelSide.Opponent to img("pet_kestrel")),
        skills = (game.player.fighter.skills + game.opponent.fighter.skills)
            .filter { File(res, "skill_${it.id}.png").exists() }
            .associate { it.id to img("skill_${it.id}") },
        elements = PetElement.entries.associateWith { img("skill_${it.name}") },
    )

    @Test
    fun rendersAurasAreaChannelAndShortShots() {
        val earth = PetSkillsCatalog.combatGrid.last() // estándar, roca, raíces, petrificación, bichos
        val game = DuelGame(
            fighter(PetSpecies.crow, listOf(earth[3], earth[4], earth[1])),
            fighter(PetSpecies.kestrel, listOf(PetSkillsCatalog.torch)),
            Random(4),
        )
        game.resize(1280.0 / 720, DuelGame.birdSizeFor(720 / DuelBalance.ARENA_HEIGHT, 176))
        for (f in game.flyers) { f.vx = 0.0; f.vy = 0.0 }
        game.player.x = 400.0; game.player.y = 500.0
        game.opponent.x = 1200.0; game.opponent.y = 420.0
        game.update(0.3)
        // Con la de área activa, se canaliza sobre el rival; luego vuelve al aura.
        game.player.cooldown = 0.0
        game.selectSkill(1)
        assertTrue(game.castAreaAt(game.opponent.x, game.opponent.y))
        game.update(DuelBalance.AREA_CHANNEL_SECONDS * 0.6)
        game.selectSkill(0)
        // Bonificaciones ganadas con el aura, para ver cómo se muestran en las fichas.
        game.player.auraHits[PetElement.earth] = 3
        game.opponent.auraHits[PetElement.fire] = 2
        render(game, "duel-aura-area")
    }

    private fun render(game: DuelGame, name: String) {
        val out = File("build/visual").apply { mkdirs() }
        val sprites = sprites(game)
        ImageComposeScene(1280, 720).use { scene ->
            scene.setContent {
                val text = rememberTextMeasurer()
                Box(Modifier.fillMaxSize()) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawDuel(game, sprites, text, scale = size.height / DuelBalance.ARENA_HEIGHT.toFloat())
                    }
                    SkillBar(game.player, onSelect = {}, modifier = Modifier.align(Alignment.BottomCenter))
                    Row(
                        Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FighterCard(game.player, game.hitDamage(game.player.fighter), isPlayer = true)
                        FighterCard(game.opponent, game.hitDamage(game.opponent.fighter), isPlayer = false)
                    }
                }
            }
            val png = scene.render().encodeToData(EncodedImageFormat.PNG)!!.bytes
            File(out, "$name.png").writeBytes(png)
        }
    }
}
