package com.petbattle

import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import java.io.File
import kotlin.random.Random
import kotlin.test.Test

/**
 * Simulación de equilibrio (no es un test normal: solo corre si existe build/sim/RUN). Para cada
 * nivel (columna) enfrenta las habilidades de ese nivel de cada pareja de elementos, una contra
 * otra: cada pájaro con solo esa habilidad (la base, sin mejoras), como automática, con los mismos
 * stats (los de un pájaro sano de nivel 5) y 100 de vida. [DUELS] duelos por pareja; si nadie gana
 * en [MAX_SECONDS], es empate. Guarda build/sim/matchups.csv (nivel, elemento, rival, victorias,
 * derrotas, empates y duelos que acabaron por el límite de tiempo, ver [endedByTime]).
 */
class SkillMatchupSimulation {
    private val DUELS = 20
    /** Un poco más que el límite del duelo: así lo decide el juego (gana quien tenga más vida). */
    private val MAX_SECONDS = DuelBalance.FIGHT_TIME_LIMIT_SECONDS + 1.0
    private val STEP = 1.0 / 30

    private fun fighter(skill: PetSkillEntity): DuelFighter {
        val element = skill.element!!
        val species = PetSpecies.adults.first { it.element == element }
        return DuelFighter(
            name = species.name, species = species, level = 5, autoSkill = skill, manualSkill = null,
            element = element,
            stats = PetCombatStats(damage = 6.0, maxDamage = 6.0, attacksPerSecond = 1.4, maxAttacksPerSecond = 1.4, confidence = 100.0),
            health = 100.0,
        )
    }

    /**
     * Solo nivel 0 (las básicas), si existe build/sim/RUN_LEVEL0: ver [simulateColumn]. Guarda
     * build/sim/level0.csv.
     */
    @Test
    fun simulateLevel0() = simulateColumn(SkillRange.basic, "RUN_LEVEL0", "level0.csv")

    /**
     * Solo nivel 1 (las de corto alcance), si existe build/sim/RUN_LEVEL1: ver [simulateColumn].
     * Guarda build/sim/level1.csv.
     */
    @Test
    fun simulateLevel1() = simulateColumn(SkillRange.short, "RUN_LEVEL1", "level1.csv")

    /**
     * Solo nivel 2 (los conos), si existe build/sim/RUN_LEVEL2: ver [simulateColumn]. Guarda
     * build/sim/level2.csv.
     */
    @Test
    fun simulateLevel2() = simulateColumn(SkillRange.cone, "RUN_LEVEL2", "level2.csv")

    /**
     * Solo nivel 3 (las de largo alcance), si existe build/sim/RUN_LEVEL3: ver [simulateColumn].
     * Guarda build/sim/level3.csv.
     */
    @Test
    fun simulateLevel3() = simulateColumn(SkillRange.long, "RUN_LEVEL3", "level3.csv")

    /** El duelo acabó porque se agotó el tiempo (DuelBalance.FIGHT_TIME_LIMIT_SECONDS): ganó quien tenía más vida. */
    private fun endedByTime(game: DuelGame) = game.finished && game.timeLeft <= 0.0

    /**
     * Las habilidades de una columna ([range]) de cada pareja de elementos distintos, una sola vez,
     * [LEVEL_DUELS] duelos, alternando en cada uno quién es el "jugador" y quién el "rival" (así el
     * lado no cuenta). Solo corre si existe build/sim/[trigger]. Guarda build/sim/[csvName] (a, b,
     * victorias de a, de b, empates y duelos que acabaron por tiempo).
     */
    private fun simulateColumn(range: SkillRange, trigger: String, csvName: String) {
        val out = File("build/sim").apply { mkdirs() }
        if (!File(out, trigger).exists()) return
        val skills = PetElement.entries.associateWith { e ->
            PetSkillsCatalog.skillAt(PetSkillsCatalog.combatGrid.first { it.first().element == e }, range)!!
        }
        val lines = mutableListOf("a,b,winsA,winsB,draws,timeouts")
        var seed = 1
        val els = PetElement.entries
        for (i in els.indices) for (j in i + 1 until els.size) {
            val a = els[i]
            val b = els[j]
            var winsA = 0
            var winsB = 0
            var draws = 0
            var timeouts = 0
            repeat(LEVEL_DUELS) { n ->
                val aIsPlayer = n % 2 == 0
                val (first, second) = if (aIsPlayer) a to b else b to a
                val game = DuelGame(fighter(skills.getValue(first)), fighter(skills.getValue(second)), Random(seed++))
                var t = 0.0
                while (t < MAX_SECONDS && !game.finished) {
                    game.update(STEP)
                    t += STEP
                }
                if (endedByTime(game)) timeouts++
                when (game.winner) {
                    null -> draws++
                    DuelSide.Player -> if (aIsPlayer) winsA++ else winsB++
                    DuelSide.Opponent -> if (aIsPlayer) winsB++ else winsA++
                }
            }
            lines += "${a.name},${b.name},$winsA,$winsB,$draws,$timeouts"
        }
        File(out, csvName).writeText(lines.joinToString("\n"))
    }

    private val LEVEL_DUELS = 100

    @Test
    fun simulate() {
        val out = File("build/sim").apply { mkdirs() }
        if (!File(out, "RUN").exists()) return
        val lines = mutableListOf("level,element,rival,wins,losses,draws,timeouts")
        var seed = 1
        for (range in SkillRange.entries) {
            val skills = PetElement.entries.associateWith { e ->
                PetSkillsCatalog.skillAt(PetSkillsCatalog.combatGrid.first { it.first().element == e }, range)!!
            }
            for (a in PetElement.entries) for (b in PetElement.entries) {
                var wins = 0
                var losses = 0
                var draws = 0
                var timeouts = 0
                repeat(DUELS) {
                    val game = DuelGame(fighter(skills.getValue(a)), fighter(skills.getValue(b)), Random(seed++))
                    var t = 0.0
                    while (t < MAX_SECONDS && !game.finished) {
                        game.update(STEP)
                        t += STEP
                    }
                    if (endedByTime(game)) timeouts++
                    when (game.winner) {
                        DuelSide.Player -> wins++
                        DuelSide.Opponent -> losses++
                        null -> draws++
                    }
                }
                lines += "${range.slot},${a.name},${b.name},$wins,$losses,$draws,$timeouts"
            }
        }
        File(out, "matchups.csv").writeText(lines.joinToString("\n"))
    }
}
