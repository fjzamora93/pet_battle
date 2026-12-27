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
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.random.Random
import kotlin.test.Test

/**
 * Simulación de equilibrio (no es un test normal: solo corre si existe su fichero de disparo en
 * build/sim). Enfrenta, columna a columna de la cuadrícula, la habilidad de esa columna de cada
 * pareja de elementos: cada pájaro **solo con esa habilidad** (la base, sin mejoras) y nada más
 * (o, en [simulateTouchWithActives], con la pasiva de nivel 1 y una activa),
 * con los mismos stats (los de un pájaro sano de nivel 5) y 100 de vida:
 * - una **activa** va como automática (aunque sea de las pensadas como manuales) y sin pasiva:
 *   chocar no hace nada;
 * - una **pasiva** va en el hueco pasivo y sin ninguna activa: solo cuenta lo que hace al chocar
 *   (nivel 1) o su halo (nivel 2).
 * Si nadie gana en [MAX_SECONDS], decide el juego (gana quien tenga más vida; si están igual, empate).
 * Ver docs/simulaciones/README.md.
 */
class SkillMatchupSimulation {
    private val DUELS = 20
    /** Un poco más que el límite del duelo: así lo decide el juego (gana quien tenga más vida). */
    private val MAX_SECONDS = DuelBalance.FIGHT_TIME_LIMIT_SECONDS + 1.0
    private val STEP = 1.0 / 30

    /**
     * Un pájaro con solo [skills]: la pasiva en su hueco y las activas en sus huecos. **El cono va
     * siempre como manual**, como en el juego: la IA del duelo (DuelGame.playerManualAi) solo lo
     * lanza con el enemigo a su alcance. Si fuera automático saldría en cuanto se recarga, esté donde
     * esté el rival, y no se compararía lo mismo. La otra activa (si la hay) va como automática; sin
     * cono, la primera activa es la automática y la segunda la manual.
     */
    /**
     * Automática y manual de [skills] (ver [fighter]): el cono y el área (activas 4 y 5), siempre
     * manuales, como en el juego (el área, desde el paso de las simulaciones del nivel 5 con combos;
     * antes iba como automática). La especial (6) sigue como antes.
     */
    private fun actives(skills: List<PetSkillEntity>): Pair<PetSkillEntity?, PetSkillEntity?> {
        val actives = skills.filterNot { PetSkillsCatalog.isPassive(it) }
        val manual = actives.firstOrNull { it.range == SkillRange.cone || it.range == SkillRange.area }
            ?: return actives.getOrNull(0) to actives.getOrNull(1)
        return actives.firstOrNull { it != manual } to manual
    }

    private fun fighter(skills: List<PetSkillEntity>): DuelFighter {
        val element = skills.first().element!!
        val species = PetSpecies.adults.first { it.element == element }
        return DuelFighter(
            name = species.name, species = species, level = 5,
            autoSkill = actives(skills).first,
            manualSkill = actives(skills).second,
            passiveSkill = skills.firstOrNull { PetSkillsCatalog.isPassive(it) },
            element = element,
            stats = PetCombatStats(damage = 6.0, maxDamage = 6.0, attacksPerSecond = 1.4, maxAttacksPerSecond = 1.4, confidence = 100.0),
            health = 100.0,
        )
    }

    /**
     * Una columna por disparo: para cada columna de la cuadrícula cuyo fichero build/sim/RUN_<código>
     * exista (RUN_P1 y RUN_P2 las pasivas; RUN_1 a RUN_6 las activas; ver SkillRange.code), la
     * simula ([simulateColumn]) y guarda build/sim/level_<código>.csv.
     */
    @Test
    fun simulateColumns() {
        for (range in SkillRange.entries) simulateColumn(listOf(range), "RUN_${range.code}", "level_${range.code}.csv")
    }

    /**
     * Una pasiva combinada con una activa: cada activa (básica, corto y largo alcance, área y
     * especial: activas 1, 2, 3, 5 y 6) con la pasiva 1 (al chocar) y con el aura (pasiva 2, sin
     * mejoras), y el cono (activa 4) solo con el aura. La activa va como automática, salvo el cono,
     * que va como manual (ver [fighter]). Disparos build/sim/RUN_<pasiva>_<activa> (p. ej.
     * RUN_P1_2, RUN_P2_4); guarda build/sim/level_<…>.csv.
     */
    @Test
    fun simulateTouchWithActives() {
        val actives = listOf(SkillRange.basic, SkillRange.short, SkillRange.long, SkillRange.area, SkillRange.special)
        val combos = listOf(SkillRange.touch, SkillRange.defensive).flatMap { passive -> actives.map { passive to it } } +
            (SkillRange.defensive to SkillRange.cone)
        for ((passive, active) in combos) {
            val code = "${passive.code}_${active.code}"
            simulateColumn(listOf(passive, active), "RUN_$code", "level_$code.csv")
        }
    }

    /**
     * El aura (pasiva 2) con la de largo alcance (activa 3) como automática y el cono (activa 4) como
     * manual: lo que lleva un pájaro cuando consigue el cono. Disparo build/sim/RUN_P2_3_4; guarda
     * build/sim/level_P2_3_4.csv.
     */
    @Test
    fun simulateAuraWithLongAndCone() {
        simulateColumn(listOf(SkillRange.defensive, SkillRange.long, SkillRange.cone), "RUN_P2_3_4", "level_P2_3_4.csv")
    }

    /**
     * El aura (pasiva 2) con la de corto alcance (activa 2) como automática y el cono (activa 4) como
     * manual. Disparo build/sim/RUN_P2_2_4; guarda build/sim/level_P2_2_4.csv.
     */
    @Test
    fun simulateAuraWithShortAndCone() {
        simulateColumn(listOf(SkillRange.defensive, SkillRange.short, SkillRange.cone), "RUN_P2_2_4", "level_P2_2_4.csv")
    }

    /**
     * Lo mismo que con el cono, con el área (activa 5) como manual: el aura con la de largo alcance
     * (RUN_P2_3_5, level_P2_3_5.csv) o con la de corto alcance (RUN_P2_2_5, level_P2_2_5.csv) como automática.
     */
    @Test
    fun simulateAuraWithActiveAndArea() {
        simulateColumn(listOf(SkillRange.defensive, SkillRange.long, SkillRange.area), "RUN_P2_3_5", "level_P2_3_5.csv")
        simulateColumn(listOf(SkillRange.defensive, SkillRange.short, SkillRange.area), "RUN_P2_2_5", "level_P2_2_5.csv")
    }

    /**
     * Mismo elemento con el combo del área: aura + corto alcance + área contra aura + largo alcance +
     * área (como [simulateConeComboShortAgainstLongSameElement]). Disparo build/sim/RUN_P2_2v3_5;
     * guarda build/sim/level_P2_2v3_5.csv.
     */
    @Test
    fun simulateAreaComboShortAgainstLongSameElement() {
        sameElementShortVsLong(listOf(SkillRange.defensive, SkillRange.area), "RUN_P2_2v3_5", "level_P2_2v3_5.csv")
    }

    /**
     * Mismo elemento, dos columnas: para cada elemento, su activa de corto alcance (2) contra su
     * activa de largo alcance (3), [LEVEL_DUELS] × 2 duelos alternando lados, en tres escenarios:
     * sin pasivas (disparo build/sim/RUN_2v3, guarda level_2v3.csv), los dos con la pasiva 1 de su
     * elemento (RUN_P1_2v3, level_P1_2v3.csv) y los dos con la pasiva 2, el aura (RUN_P2_2v3,
     * level_P2_2v3.csv). Cada CSV: elemento, victorias de la 2, de la 3, empates y duelos que
     * acabaron por tiempo. Para ver cuánto pesa una frente a la otra de su elemento
     * (tools/simulations/mismo_elemento.py).
     */
    @Test
    fun simulateShortAgainstLongSameElement() {
        for (passive in listOf(null, SkillRange.touch, SkillRange.defensive)) {
            val code = if (passive == null) "2v3" else "${passive.code}_2v3"
            sameElementShortVsLong(listOfNotNull(passive), "RUN_$code", "level_$code.csv")
        }
    }

    /**
     * Mismo elemento, con el combo del cono: para cada elemento, aura + corto alcance (automática) +
     * cono contra aura + largo alcance (automática) + cono, para ver con cuál de las dos automáticas
     * es más fuerte el cono. Disparo build/sim/RUN_P2_2v3_4; guarda build/sim/level_P2_2v3_4.csv
     * (mismo formato que [simulateShortAgainstLongSameElement]).
     */
    @Test
    fun simulateConeComboShortAgainstLongSameElement() {
        sameElementShortVsLong(listOf(SkillRange.defensive, SkillRange.cone), "RUN_P2_2v3_4", "level_P2_2v3_4.csv")
    }

    /**
     * Puro contra híbrido, con el combo de [simulateAuraWithShortAndCone] (aura + corto alcance como
     * automática + cono como manual), para cada elemento. El puro lleva las tres de su elemento; cada
     * híbrido lleva el aura de ese elemento y cambia una de las dos activas por la de otro: el cono
     * (activa 4) del otro elemento, o su corto alcance (activa 2) con el cono propio. Para ver si
     * mezclar elementos sale a cuenta. [LEVEL_DUELS] duelos por híbrido, alternando lados. Disparo
     * build/sim/RUN_HYBRIDS; guarda build/sim/level_hybrids.csv (elemento base, activa cambiada,
     * elemento de esa activa, victorias del puro, del híbrido, empates y duelos que acabaron por
     * tiempo). PDF: tools/simulations/hibridos.py.
     */
    @Test
    fun simulatePureAgainstHybrids() {
        val out = File("build/sim").apply { mkdirs() }
        if (!File(out, "RUN_HYBRIDS").exists()) return
        fun skill(e: PetElement, range: SkillRange) =
            PetSkillsCatalog.skillAt(PetSkillsCatalog.combatGrid.first { it.first().element == e }, range)!!
        val lines = mutableListOf("base,swapped,element,winsPure,winsHybrid,draws,timeouts")
        var seed = 1
        for (base in PetElement.entries) {
            // La pasiva va la primera: fighter() saca de ella el elemento (y la especie) del pájaro.
            val pure = listOf(skill(base, SkillRange.defensive), skill(base, SkillRange.short), skill(base, SkillRange.cone))
            for (swapped in listOf(SkillRange.cone, SkillRange.short)) for (e in PetElement.entries.filter { it != base }) {
                val hybrid = listOf(
                    skill(base, SkillRange.defensive),
                    skill(if (swapped == SkillRange.short) e else base, SkillRange.short),
                    skill(if (swapped == SkillRange.cone) e else base, SkillRange.cone),
                )
                var winsPure = 0
                var winsHybrid = 0
                var draws = 0
                var timeouts = 0
                repeat(LEVEL_DUELS) { n ->
                    val pureIsPlayer = n % 2 == 0
                    val (first, second) = if (pureIsPlayer) pure to hybrid else hybrid to pure
                    val game = DuelGame(fighter(first), fighter(second), Random(seed++))
                    game.playerManualAi = true // los dos bandos, con la misma IA
                    var t = 0.0
                    while (t < MAX_SECONDS && !game.finished) {
                        game.update(STEP)
                        t += STEP
                    }
                    if (endedByTime(game)) timeouts++
                    when (game.winner) {
                        null -> draws++
                        DuelSide.Player -> if (pureIsPlayer) winsPure++ else winsHybrid++
                        DuelSide.Opponent -> if (pureIsPlayer) winsHybrid++ else winsPure++
                    }
                }
                lines += "${base.name},${swapped.code},${e.name},$winsPure,$winsHybrid,$draws,$timeouts"
            }
        }
        File(out, "level_hybrids.csv").writeText(lines.joinToString("\n"))
    }

    /**
     * Un escenario de [simulateShortAgainstLongSameElement]: la activa 2 contra la 3 de cada
     * elemento, los dos con las mismas habilidades [common] de su elemento (o nada más, si está vacía).
     */
    private fun sameElementShortVsLong(common: List<SkillRange>, trigger: String, csvName: String) {
        val out = File("build/sim").apply { mkdirs() }
        if (!File(out, trigger).exists()) return
        val lines = mutableListOf("element,winsShort,winsLong,draws,timeouts")
        lines += inParallel(PetElement.entries) { index, e ->
            var seed = 1 + index * LEVEL_DUELS * 2
            val row = PetSkillsCatalog.combatGrid.first { it.first().element == e }
            val extra = common.map { PetSkillsCatalog.skillAt(row, it)!! }
            val short = listOf(PetSkillsCatalog.skillAt(row, SkillRange.short)!!) + extra
            val long = listOf(PetSkillsCatalog.skillAt(row, SkillRange.long)!!) + extra
            var winsShort = 0
            var winsLong = 0
            var draws = 0
            var timeouts = 0
            repeat(LEVEL_DUELS * 2) { n ->
                val shortIsPlayer = n % 2 == 0
                val (first, second) = if (shortIsPlayer) short to long else long to short
                val game = DuelGame(fighter(first), fighter(second), Random(seed++))
                game.playerManualAi = true // los dos bandos, con la misma IA
                var t = 0.0
                while (t < MAX_SECONDS && !game.finished) {
                    game.update(STEP)
                    t += STEP
                }
                if (endedByTime(game)) timeouts++
                when (game.winner) {
                    null -> draws++
                    DuelSide.Player -> if (shortIsPlayer) winsShort++ else winsLong++
                    DuelSide.Opponent -> if (shortIsPlayer) winsLong++ else winsShort++
                }
            }
            "${e.name},$winsShort,$winsLong,$draws,$timeouts"
        }
        File(out, csvName).writeText(lines.joinToString("\n"))
    }

    /**
     * [line] de cada elemento de [items], repartidos entre varios hilos (deja dos núcleos libres) y en
     * el mismo orden. Cada uno calcula sus propias semillas, así que sale lo mismo que con un solo hilo.
     */
    private fun <T> inParallel(items: List<T>, line: (Int, T) -> String): List<String> {
        val pool = Executors.newFixedThreadPool((Runtime.getRuntime().availableProcessors() - 2).coerceAtLeast(1))
        try {
            return pool.invokeAll(items.mapIndexed { i, item -> Callable { line(i, item) } }).map { it.get() }
        } finally {
            pool.shutdown()
        }
    }

    /** El duelo acabó porque se agotó el tiempo (DuelBalance.FIGHT_TIME_LIMIT_SECONDS): ganó quien tenía más vida. */
    private fun endedByTime(game: DuelGame) = game.finished && game.timeLeft <= 0.0

    /**
     * Las habilidades de unas columnas ([ranges]: una sola, o una pasiva y una activa) de cada pareja de elementos distintos, una sola vez,
     * [LEVEL_DUELS] duelos, alternando en cada uno quién es el "jugador" y quién el "rival" (así el
     * lado no cuenta). Solo corre si existe build/sim/[trigger]. Guarda build/sim/[csvName] (a, b,
     * victorias de a, de b, empates y duelos que acabaron por tiempo). Si el disparador lleva escrito un elemento
     * (p. ej. "darkness"), solo repite sus parejas y deja las demás como estaban en el CSV.
     */
    private fun simulateColumn(ranges: List<SkillRange>, trigger: String, csvName: String) {
        val out = File("build/sim").apply { mkdirs() }
        if (!File(out, trigger).exists()) return
        val skills = PetElement.entries.associateWith { e ->
            val row = PetSkillsCatalog.combatGrid.first { it.first().element == e }
            ranges.map { PetSkillsCatalog.skillAt(row, it)!! }
        }
        val only = File(out, trigger).readText().trim()
        val before = File(out, csvName).takeIf { only.isNotEmpty() && it.exists() }?.readLines().orEmpty()
        val lines = mutableListOf("a,b,winsA,winsB,draws,timeouts")
        val els = PetElement.entries
        val pairs = els.indices.flatMap { i -> (i + 1 until els.size).map { j -> els[i] to els[j] } }
        lines += inParallel(pairs) { index, (a, b) ->
            if (only != a.name && only != b.name) before.firstOrNull { it.startsWith("${a.name},${b.name},") }?.let { return@inParallel it }
            var seed = 1 + index * LEVEL_DUELS
            var winsA = 0
            var winsB = 0
            var draws = 0
            var timeouts = 0
            repeat(LEVEL_DUELS) { n ->
                val aIsPlayer = n % 2 == 0
                val (first, second) = if (aIsPlayer) a to b else b to a
                val game = DuelGame(fighter(skills.getValue(first)), fighter(skills.getValue(second)), Random(seed++))
                game.playerManualAi = true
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
            "${a.name},${b.name},$winsA,$winsB,$draws,$timeouts"
        }
        File(out, csvName).writeText(lines.joinToString("\n"))
    }

    private val LEVEL_DUELS = 300

    @Test
    fun simulate() {
        val out = File("build/sim").apply { mkdirs() }
        if (!File(out, "RUN").exists()) return
        val lines = mutableListOf("level,element,rival,wins,losses,draws,timeouts")
        var seed = 1
        for (range in SkillRange.entries) {
            val skills = PetElement.entries.associateWith { e ->
                listOf(PetSkillsCatalog.skillAt(PetSkillsCatalog.combatGrid.first { it.first().element == e }, range)!!)
            }
            for (a in PetElement.entries) for (b in PetElement.entries) {
                var wins = 0
                var losses = 0
                var draws = 0
                var timeouts = 0
                repeat(DUELS) {
                    val game = DuelGame(fighter(skills.getValue(a)), fighter(skills.getValue(b)), Random(seed++))
                    game.playerManualAi = true // los dos bandos, con la misma IA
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
                lines += "${range.code},${a.name},${b.name},$wins,$losses,$draws,$timeouts"
            }
        }
        File(out, "matchups.csv").writeText(lines.joinToString("\n"))
    }
}
