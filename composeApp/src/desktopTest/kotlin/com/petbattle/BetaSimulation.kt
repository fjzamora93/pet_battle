package com.petbattle

import com.petbattle.features.combat.domain.BetaCampaign
import com.petbattle.features.combat.domain.CampaignBoss
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.BetaRun
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.CampaignStart
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import java.io.File
import java.util.concurrent.Callable
import java.util.concurrent.ForkJoinPool
import kotlin.random.Random
import kotlin.test.Test

/**
 * Compara la campaña con la campaña Beta (BetaCampaign) en todos los puntos del recorrido: la partida que tendría un jugador al
 * llegar a cada uno (CampaignStart.at), con sus tres mascotas de más nivel, todo en automático. En la Beta, el jugador
 * simulado coge una carta al azar, compra siempre la mejora más barata y cambia de mascota si a la suya le queda poca vida.
 * Solo se ejecuta si existe build/sim/RUN_BETA (con el número de combates por punto dentro); guarda build/sim/beta.csv.
 */
class BetaSimulation {
    private class Result(val won: Boolean, val hits: Int, val seconds: Double, val waves: Int, val earned: Int, val bought: Int, val unlocked: Int)

    private val step = 1.0 / 30

    private fun fight(node: Int, seed: Int, isBeta: Boolean): Result {
        val point = CampaignCatalog.nodes[node]
        val random = Random(seed * 1000 + node)
        val state = CampaignStart.at(GameStateEntity.newGame, node, 0L) { it.label }
        val members = state.pets.filter { !it.isEgg }.sortedByDescending { it.progression.level }.take(DuelSetup.MAX_TEAM)
        val team = members.map { DuelSetup.player(it, state) }
        val health = team.maxOf { it.baseHealth }
        val waves = when {
            isBeta -> BetaCampaign.waves(point, state.pets, health, { it.label }, random)
            point.isBoss -> listOf(listOf(CampaignBoss.boss(point.level, state.pets, { it.label }, random)))
            else -> CampaignBoss.stageWaves(point.level, state.pets, health, { it.label }, random)
        }
        val run = if (isBeta) BetaRun(team, random) else null
        val game = DuelGame(team.first(), waves.first().first(), random = random, reserves = team.drop(1), waves = waves, beta = run)
        game.playerManualAi = true
        var bought = 0
        var spent = 0
        while (!game.finished) {
            game.update(step)
            if (run == null || run.phase != BetaRun.Phase.Pause || run.cardChoices.isEmpty()) continue
            game.pickCard(run.cardChoices.random(random))
            if (game.player.health < game.player.maxHealth * 0.35) {
                game.team.filter { !it.active && it.health / it.fighter.health > 0.5 }.maxByOrNull { it.health }?.fighter?.petId?.let(game::switchTo)
            }
            // Compra para la que lucha y, si no le queda nada, para las demás.
            for (member in game.team) while (true) {
                val id = member.fighter.petId ?: break
                val (skill, upgrade) = (listOfNotNull(member.fighter.passiveSkill) + member.fighter.skills).distinct()
                    .flatMap { s -> SkillUpgrades.optionsFor(s).map { s to it } }
                    .filter { (s, u) -> run.canBuy(id, s, u) }
                    .minByOrNull { (s, u) -> BetaCampaign.priceOf(s, u) } ?: break
                spent += BetaCampaign.priceOf(skill, upgrade)
                bought++
                game.buyUpgrade(id, skill, upgrade)
            }
            run.next()
        }
        val unlocked = team.sumOf { f -> (listOfNotNull(f.passiveSkill) + f.skills).distinct().sumOf { f.upgrades[it.id].orEmpty().size } }
        return Result(game.winner == DuelSide.Player, game.teamHits, game.totalFightSeconds, game.wave, spent + (run?.gold ?: 0), bought, unlocked)
    }

    @Test
    fun simulate() {
        val out = File("build/sim")
        val trigger = File(out, "RUN_BETA").takeIf { it.exists() } ?: return
        val fights = trigger.readText().trim().toIntOrNull() ?: 6
        val nodes = CampaignCatalog.nodes
        val sample = nodes.map { it.index }
        val pool = ForkJoinPool(5)
        val rows = sample.map { node ->
            listOf(false, true).map { beta -> pool.submit(Callable { List(fights) { fight(node, it, beta) } }) }
        }.map { pair -> pair.map { it.get() } }
        pool.shutdown()
        File(out, "beta.csv").writeText(buildString {
            appendLine("node,kind,column,win,winBeta,hits,hitsBeta,seconds,secondsBeta,waves,gold,bought,unlocked")
            for ((i, pair) in rows.withIndex()) {
                val (classic, beta) = pair
                val point = nodes[sample[i]]
                fun win(r: List<Result>) = 100 * r.count { it.won } / r.size
                fun avg(r: List<Result>, of: (Result) -> Number) = (r.sumOf { of(it).toDouble() } / r.size).toInt()
                appendLine(listOf(
                    point.index, if (point.isBoss) "jefe" else "intermedio", CampaignBoss.waveCount(point.level),
                    win(classic), win(beta), avg(classic) { it.hits }, avg(beta) { it.hits }, avg(classic) { it.seconds }, avg(beta) { it.seconds },
                    BetaCampaign.waveCount(point), avg(beta) { it.earned }, avg(beta) { it.bought }, avg(beta) { it.unlocked },
                ).joinToString(","))
            }
        })
    }
}
