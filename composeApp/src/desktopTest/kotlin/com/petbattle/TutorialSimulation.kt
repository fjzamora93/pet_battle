package com.petbattle

import com.petbattle.features.combat.domain.CampaignBoss
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import java.io.File
import java.util.concurrent.ForkJoinPool
import java.util.stream.IntStream
import kotlin.random.Random
import kotlin.test.Test

/**
 * Simulación de los combates del tutorial (no es un test normal: solo corre si existe
 * build/sim/RUN_TUTORIAL). Los pájaros guiados, recién crecidos (nivel 0), luchan en automático contra los
 * escenarios intermedios (el equipo de esa etapa) y los jefes (solo el de la etapa) con varios factores de
 * vida y de daño de los rivales (TutorialRules.BOSS_HEALTH_FACTOR y los demás). Guarda build/sim/tutorial.csv.
 * Ver docs/simulaciones/README.md.
 */
class TutorialSimulation {
    private val STEP = 1.0 / 30
    private val RUNS = 200

    /** Los pájaros guiados hasta la etapa [stage]: los de antes, con la pasiva de su jefe equipada. */
    private fun petsAt(stage: Int): List<PetEntity> = TutorialRules.stages.take(stage + 1).map { s ->
        val pet = PetEntity.newborn(s.species.name, s.species, now = 0L, id = s.species.name)
        if (s.index == stage) pet
        else {
            val skill = CampaignCatalog.teaches(s.index).first()
            pet.copy(progression = pet.progression.copy(passiveSkillId = skill.id, learnedSkillIds = listOf(skill.id)))
        }
    }

    private fun wins(stage: Int, boss: Boolean, factor: Double, damage: Double, seed: Int): Boolean {
        val random = Random(seed)
        val pets = petsAt(stage)
        val state = GameStateEntity.newGame.copy(pets = pets, gameMode = GameMode.normal)
        fun fighter(pet: PetEntity) = DuelSetup.player(pet, state, testMode = false)
        val guided = pets.last()
        val waves = (
            if (boss) listOf(listOf(CampaignBoss.boss(stage, pets, { it.name }, random)))
            else CampaignBoss.stageWaves(stage, pets, pets.maxOf { fighter(it).health }, { it.name }, random)
            ).map { wave -> wave.map { it.copy(health = it.health * factor, stats = it.stats.copy(damage = it.stats.damage * damage)) } }
        val reserves = if (boss) emptyList() else (pets - guided).map(::fighter)
        val game = DuelGame(fighter(guided), waves.first().first(), random, reserves = reserves, waves = waves)
        while (!game.finished) game.update(STEP)
        return game.winner == DuelSide.Player
    }

    @Test
    fun simulateTheGuidedFights() {
        val out = File("build/sim")
        if (!File(out, "RUN_TUTORIAL").exists()) return
        val fights = listOf(0 to true, 1 to false, 1 to true, 2 to false, 2 to true)
        // Con unos pocos hilos: cada combate es independiente.
        val pool = ForkJoinPool(5)
        val rows = fights.flatMap { (stage, boss) ->
            listOf(1.0 to 1.0, 0.5 to 0.5, 0.4 to 0.3, 0.4 to 0.2, 0.3 to 0.3, 0.3 to 0.2, 0.25 to 0.2).map { (factor, damage) ->
                val won = pool.submit<Long> { IntStream.range(0, RUNS).parallel().filter { wins(stage, boss, factor, damage, it) }.count() }.get()
                "${stage + 1};${if (boss) "jefe" else "intermedio"};$factor;$damage;${100.0 * won / RUNS}"
            }
        }
        pool.shutdown()
        File(out, "tutorial.csv").writeText("etapa;combate;vida;daño;victorias_%\n" + rows.joinToString("\n") + "\n")
    }
}
