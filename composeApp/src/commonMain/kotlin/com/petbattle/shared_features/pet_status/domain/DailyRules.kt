package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.DailyRoutine
import com.petbattle.shared_features.pet_status.domain.entities.DailyTask
import com.petbattle.shared_features.pet_status.domain.entities.DailyTaskKind
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import kotlin.random.Random

/** Lo que trae un cofre de la rutina diaria (ver DailyRules.openChest). */
data class ChestReward(
    val gold: Int,
    val energyBars: Int = 0,
    val rareTreats: Int = 0,
    val freeEggs: Int = 0,
    /** Diamantes (la moneda premium: DiamondRules), poco pero se va acumulando. */
    val diamonds: Int = 0,
    /** Paquetes de cartas de especies (SpeciesCardRules), que se guardan sin abrir. */
    val packs: List<CardPack> = emptyList(),
    /** Racha con la que se ganó (para decir si traía premio de racha). */
    val streak: Int = 0,
)

/**
 * Rutina diaria y racha (solo en la partida normal):
 * - Cada día (fecha local) salen [TASKS_PER_DAY] tareas pequeñas al azar de DailyTaskKind; con solo
 *   polluelos, solo las que se pueden hacer sin luchar.
 * - Al completar las tres, la racha sube 1 y se gana un **cofre** (se guarda hasta abrirlo): [CHEST_GOLD]
 *   de oro, [CHEST_DIAMONDS] diamantes, un paquete de cartas normal y un extra al azar ([extraFor]: barras de energía, un manjar u oro); si
 *   la racha llega a 3, 7, 14 (y después cada 7), además su premio de racha ([streakPrize]).
 * - **Perder un día deja la racha a la mitad**, no a 0 (cada día perdido la vuelve a partir).
 * - Las **barras de energía** se guardan y, al usarlas con una mascota, le llenan la energía al momento
 *   (CareRules.useEnergyBar).
 */
object DailyRules {
    const val TASKS_PER_DAY = 3
    const val CHEST_GOLD = 15

    /** Diamantes de cada cofre: un poco simbólico, que se va acumulando. */
    const val CHEST_DIAMONDS = 2

    /** Extra del cofre: barras de energía (50 %), un manjar (25 %) u oro (25 %). */
    const val EXTRA_ENERGY_BARS = 2
    const val EXTRA_GOLD = 10

    /** Días de racha con premio: 3, 7, 14 y, después, cada [STREAK_REPEAT]. */
    const val STREAK_REPEAT = 7

    /**
     * Pone al día la rutina: si es un día nuevo, sortea sus tareas y, si se perdieron días sin
     * completarla, parte la racha a la mitad por cada uno. Solo en la partida normal.
     */
    fun step(state: GameStateEntity, today: Long, random: Random): GameStateEntity {
        if (state.gameMode != GameMode.normal || state.daily?.day == today) return state
        val missed = if (state.lastCompletedDay < 0) 0L else today - state.lastCompletedDay - 1
        val streak = if (missed > 0) state.streak shr missed.coerceAtMost(31).toInt() else state.streak
        val kinds = available(state).shuffled(random).take(TASKS_PER_DAY)
        return state.copy(daily = DailyRoutine(today, kinds.map { DailyTask(it) }), streak = streak)
    }

    /** Tareas que pueden salir: con alguna adulta, todas; si no, las que no piden luchar. */
    fun available(state: GameStateEntity): List<DailyTaskKind> {
        val fighter = state.pets.any { !it.isEgg && !it.species.isChick }
        return DailyTaskKind.entries.filter { fighter || !it.needsFighter }
    }

    /** Suma [amount] a la tarea [kind] de hoy (si la hay). */
    fun record(state: GameStateEntity, kind: DailyTaskKind, amount: Int = 1): GameStateEntity =
        update(state, kind) { it.progress + amount }

    /** Para las tareas de "en una partida": se queda con el mejor [value]. */
    fun recordBest(state: GameStateEntity, kind: DailyTaskKind, value: Int): GameStateEntity =
        update(state, kind) { maxOf(it.progress, value) }

    private fun update(state: GameStateEntity, kind: DailyTaskKind, progress: (DailyTask) -> Int): GameStateEntity {
        val daily = state.daily ?: return state
        if (daily.completed || daily.tasks.none { it.kind == kind }) return state
        val tasks = daily.tasks.map { if (it.kind == kind) it.copy(progress = progress(it).coerceAtMost(kind.target)) else it }
        if (!tasks.all { it.done }) return state.copy(daily = daily.copy(tasks = tasks))
        // Las tres hechas: sube la racha y se gana un cofre.
        val streak = state.streak + 1
        return state.copy(
            daily = daily.copy(tasks = tasks, completed = true),
            streak = streak,
            lastCompletedDay = daily.day,
            chests = state.chests + streak,
        )
    }

    /** Abre el primer cofre guardado; null si no hay. */
    fun openChest(state: GameStateEntity, random: Random): Pair<GameStateEntity, ChestReward>? {
        val streak = state.chests.firstOrNull() ?: return null
        val extra = extraFor(random)
        val prize = streakPrize(streak)
        val reward = ChestReward(
            gold = CHEST_GOLD + extra.gold + prize.gold,
            energyBars = extra.energyBars + prize.energyBars,
            rareTreats = extra.rareTreats + prize.rareTreats,
            freeEggs = prize.freeEggs,
            diamonds = CHEST_DIAMONDS + prize.diamonds,
            packs = listOf(CardPack.normal) + prize.packs,
            streak = streak,
        )
        val next = state.copy(
            chests = state.chests.drop(1),
            gold = state.gold + reward.gold,
            energyBars = state.energyBars + reward.energyBars,
            rareTreats = state.rareTreats + reward.rareTreats,
            freeEggs = state.freeEggs + reward.freeEggs,
            diamonds = state.diamonds + reward.diamonds,
        )
        return reward.packs.fold(next) { s, pack -> SpeciesCardRules.addPacks(s, pack) } to reward
    }

    /** El extra al azar de cada cofre. */
    fun extraFor(random: Random): ChestReward {
        val roll = random.nextDouble()
        return when {
            roll < 0.5 -> ChestReward(gold = 0, energyBars = EXTRA_ENERGY_BARS)
            roll < 0.75 -> ChestReward(gold = 0, rareTreats = 1)
            else -> ChestReward(gold = EXTRA_GOLD)
        }
    }

    /**
     * Premio de racha al completar el día [streak] de la racha: 3 → 3 barras de energía; 7 → un huevo
     * gratis, 5 diamantes y un paquete especial; 14 → 3 manjares, 30 de oro, 10 diamantes y un paquete
     * legendario; después, cada 7 días (21, 28…), lo mismo que el 7.
     */
    fun streakPrize(streak: Int): ChestReward = when {
        streak == 3 -> ChestReward(gold = 0, energyBars = 3)
        streak == 7 -> ChestReward(gold = 0, freeEggs = 1, diamonds = 5, packs = listOf(CardPack.special))
        streak == 14 -> ChestReward(gold = 30, rareTreats = 3, diamonds = 10, packs = listOf(CardPack.legendary))
        streak > 14 && streak % STREAK_REPEAT == 0 -> ChestReward(gold = 0, freeEggs = 1, diamonds = 5, packs = listOf(CardPack.special))
        else -> ChestReward(gold = 0)
    }

    /** El siguiente día de racha con premio, después de [streak]. */
    fun nextPrizeDay(streak: Int): Int = (streak + 1..streak + STREAK_REPEAT + 14).first { streakPrize(it) != ChestReward(gold = 0) }
}
