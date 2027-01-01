package com.petbattle

import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.decoy.domain.DecoyDefenseRules
import com.petbattle.features.decoy.domain.DecoyMaps
import com.petbattle.features.decoy.domain.DecoyProfile
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.game.DecoyDefense
import com.petbattle.shared_features.pet_status.domain.CampaignStart
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import java.io.File
import kotlin.math.hypot
import kotlin.random.Random
import kotlin.test.Test

/**
 * Simulación de la dificultad del señuelo como defensa de la torre (no es un test normal: solo corre si existe
 * build/sim/RUN_DECOY_DEFENSE). Los equipos de varios puntos de la campaña (CampaignStart) juegan el modo normal con un
 * jugador automático que coloca primero las mejores mascotas en los puntos de apoyo más centrados y, cuando no puede
 * colocar más, compra la mejora más barata. Juega desde el nivel 1 (cuánto aguanta) y desde el que le toca
 * (DecoyRules.startLevel). Guarda build/sim/decoy_defense.csv. Ver docs/simulaciones/README.md.
 */
class DecoyDefenseSimulation {
    private val step = 1.0 / 30
    private val runs = 4
    private val maxWaves = 150

    /** Una partida desde el nivel [start]: las oleadas superadas (como mucho, [maxWaves]). */
    private fun play(state: GameStateEntity, start: Int, seed: Int): Int {
        val pets = state.pets
        val fighters = pets.map { DuelSetup.player(it, state, testMode = true) }
        val random = Random(seed)
        val game = DecoyDefense(
            DecoyMaps.pick(random), fighters, random, startLevel = start,
            profile = DecoyProfile.of(pets.maxOf { it.progression.level }, fighters.flatMap { f -> f.skills.map { (it.element ?: f.element) to it.range } }),
        )
        // Las mejores primero.
        val order = pets.sortedByDescending(DecoyRules::scoreOf).map { it.id }
        fun spend() {
            while (true) {
                val pet = order.firstOrNull { game.towerOf(it) == null }
                val perch = game.map.perches.indices.filter { game.towerAt(it) == null }
                    .minByOrNull { hypot(game.map.perches[it].x - 0.5, game.map.perches[it].y - 0.55) }
                if (pet != null && perch != null) {
                    if (game.place(pet, perch)) continue
                    // Ahorra para colocar otra mientras tenga menos de tres.
                    if (game.towers.size < 3) return
                }
                val buy = game.towers.flatMap { t -> t.skills.flatMap { s -> game.learnedOf(t, s).filter { game.canBuy(t, s, it) }.map { Triple(t, s, it) } } }
                    .minByOrNull { (_, s, u) -> DecoyDefenseRules.upgradePrice(s, u) } ?: return
                game.buy(buy.first, buy.second, buy.third)
            }
        }
        var spendIn = 0.0
        while (!game.finished && game.wavesCleared < maxWaves) {
            when (game.phase) {
                DecoyDefense.Phase.Setup, DecoyDefense.Phase.Pause -> {
                    spend()
                    game.next()
                }
                else -> {
                    game.update(step)
                    spendIn -= step
                    if (spendIn <= 0) {
                        spend()
                        spendIn = 1.0
                    }
                }
            }
        }
        return game.wavesCleared
    }

    @Test
    fun simulate() {
        if (!File("build/sim/RUN_DECOY_DEFENSE").exists()) return
        val out = StringBuilder("punto,mascotas,puntuacion,empieza,desde1_media,desde1_min,desdeInicio_media,desdeInicio_min\n")
        val points = CampaignStart.points
        for (i in listOf(0, 1, 2, 4, 6, 9, 13, points.size - 1).filter { it in points.indices }.distinct()) {
            val state = CampaignStart.at(GameStateEntity.newGame, points[i].index, 0L) { it.name }
            val score = DecoyRules.teamScore(state.pets)
            val start = DecoyRules.startLevel(score, best = 0)
            val fromOne = (0 until runs).map { play(state, 1, it) }
            val fromStart = (0 until runs).map { play(state, start, 100 + it) }
            val line = "$i,${state.pets.size},$score,$start,${fromOne.average()},${fromOne.min()},${fromStart.average()},${fromStart.min()}"
            println(line)
            out.append(line).append('\n')
        }
        File("build/sim").mkdirs()
        File("build/sim/decoy_defense.csv").writeText(out.toString())
    }
}
