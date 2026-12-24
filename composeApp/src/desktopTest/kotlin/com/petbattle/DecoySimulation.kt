package com.petbattle

import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.DecoyRun
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.decoy.domain.DecoyProfile
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.presentation.decoyFighter
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import java.io.File
import java.util.concurrent.ForkJoinPool
import java.util.stream.IntStream
import kotlin.random.Random
import kotlin.test.Test

/**
 * Simulación de la dificultad del señuelo (no es un test normal: solo corre si existe
 * build/sim/RUN_DECOY). Mascotas de cinco etapas del juego y de los ocho elementos juegan partidas del
 * modo normal con la IA lanzando la manual (DuelGame.playerManualAi) y cartas al azar: desde el nivel 1
 * (cuánto aguantan) y desde el que les toca (DecoyRules.startLevel). Guarda build/sim/decoy.csv.
 * Ver docs/simulaciones/README.md.
 */
class DecoySimulation {
    private val STEP = 1.0 / 30
    private val RUNS = 3

    /** Una etapa del juego: el nivel de la mascota, los alcances que ha aprendido y cuántas mejoras lleva cada activa. */
    private data class Stage(val name: String, val level: Int, val passive: SkillRange?, val auto: SkillRange, val manual: SkillRange?, val upgrades: Int)

    private val stages = listOf(
        Stage("inicio", 0, null, SkillRange.basic, null, 0),
        Stage("nivel 3", 3, SkillRange.touch, SkillRange.short, null, 0),
        Stage("nivel 6", 6, SkillRange.defensive, SkillRange.long, SkillRange.short, 1),
        Stage("nivel 10", 10, SkillRange.defensive, SkillRange.long, SkillRange.cone, 3),
        Stage("nivel 15", 15, SkillRange.defensive, SkillRange.long, SkillRange.special, 5),
    )

    private fun pet(stage: Stage, element: PetElement): PetEntity {
        val species = PetSpecies.adults.filter { it.element == element }.minBy { it.rarity }
        val row = PetSkillsCatalog.combatGrid.first { it.first().element == element }
        fun skill(range: SkillRange?) = range?.let { PetSkillsCatalog.skillAt(row, it) }
        val auto = skill(stage.auto)!!
        val manual = skill(stage.manual)
        val upgrades = listOfNotNull(auto, manual).associate { s ->
            val chosen = mutableListOf<SkillUpgrade>()
            while (chosen.size < stage.upgrades) chosen += SkillUpgrades.unlockable(s, chosen).firstOrNull() ?: break
            s.id to chosen.toList()
        }.filterValues { it.isNotEmpty() }
        val newborn = PetEntity.newborn(species.name, species, now = 0L, id = species.name)
        return newborn.copy(
            progression = newborn.progression.copy(
                level = stage.level, passiveSkillId = skill(stage.passive)?.id, autoSkillId = auto.id, manualSkillId = manual?.id,
                learnedSkillIds = listOfNotNull(skill(stage.passive), auto, manual).map { it.id }, upgrades = upgrades,
            ),
        )
    }

    /** Una partida desde el nivel [start]: el último nivel superado y las oleadas aguantadas (como mucho, 60). */
    private fun play(pet: PetEntity, start: Int, seed: Int): Pair<Int, Int> {
        val state = GameStateEntity.newGame.copy(pets = listOf(pet), activeId = pet.id, gameMode = GameMode.normal)
        val player = DuelSetup.player(pet, state, testMode = true)
        val random = Random(seed)
        val run = DecoyRun(
            { spec, speed -> decoyFighter(player, spec, speed) }, random, startLevel = start,
            profile = DecoyProfile.of(pet.progression.level, player.skills.map { (it.element ?: player.element) to it.range }),
        )
        val first = run.fighters().map { it.second }
        val game = DuelGame(player, first.first(), random, waves = listOf(first), decoyRun = run)
        game.playerManualAi = true
        while (!game.finished && run.wavesCleared < 60) {
            if (run.phase == DecoyRun.Phase.Pause) {
                if (run.cardChoices.isNotEmpty()) run.pick(run.cardChoices.random(random))
                run.next()
            }
            game.update(STEP)
        }
        return run.levelReached to run.wavesCleared
    }

    @Test
    fun simulateDifficulty() {
        val out = File("build/sim")
        if (!File(out, "RUN_DECOY").exists()) return
        val jobs = stages.flatMap { s -> PetElement.entries.map { s to it } }
        // En paralelo, con unos pocos hilos: cada partida es independiente.
        val rows = arrayOfNulls<String>(jobs.size)
        val pool = ForkJoinPool(5)
        pool.submit {
            IntStream.range(0, jobs.size).parallel().forEach { i ->
                val (stage, element) = jobs[i]
                val pet = pet(stage, element)
                val score = DecoyRules.scoreOf(pet)
                val from1 = List(RUNS) { play(pet, 1, 100 * i + it).first }
                val start = DecoyRules.startLevel(score, 0)
                val warm = List(RUNS) { play(pet, start, 100 * i + 50 + it).second }
                rows[i] = "${stage.name};$element;$score;${from1.average()};$start;${warm.average()}"
            }
        }.get()
        pool.shutdown()
        File(out, "decoy.csv").writeText("etapa;elemento;puntuacion;nivel_desde_1;inicio;oleadas_desde_inicio\n" + rows.joinToString("\n"))
    }
}
