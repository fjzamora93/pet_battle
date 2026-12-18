package com.petbattle

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.widgets.DuelResult
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.random.Random
import kotlin.test.Test

/**
 * Prueba de humo del resumen del final del combate: juega un duelo entero y renderiza el resumen
 * con sus estadísticas en build/visual/duel-result.png para revisarlo a ojo.
 */
class DuelResultVisualTest {
    @Test
    fun rendersTheEndOfCombatSummary() {
        fun fighter(name: String) = DuelFighter(
            name = name, species = PetSpecies.crow, level = 3, autoSkill = PetSkillsCatalog.electricBolt,
            manualSkill = null, element = PetSkillsCatalog.electricBolt.element!!,
            stats = PetCombatStats(3.6, 3.6, 1.4, 1.4, 100.0), health = 80.0,
        )
        val game = DuelGame(fighter("Pico"), fighter("Rival"), Random(7))
        while (!game.finished) game.update(1.0 / 60)
        val out = File("build/visual").apply { mkdirs() }
        ImageComposeScene(900 * 2, 480 * 2, Density(2f)).use { scene ->
            scene.setContent {
                Box(Modifier.fillMaxSize()) {
                    DuelResult(
                        game.winner == DuelSide.Player, "Pico", 12, {},
                        game.playerStats, game.opponentStats, game.totalFightSeconds, Modifier.align(Alignment.Center),
                        xp = 30,
                    )
                }
            }
            File(out, "duel-result.png").writeBytes(scene.render().encodeToData(EncodedImageFormat.PNG)!!.bytes)
        }
    }
}
