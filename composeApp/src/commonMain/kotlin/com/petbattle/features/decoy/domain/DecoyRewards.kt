package com.petbattle.features.decoy.domain

import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import kotlin.random.Random

/** Lo que trae un cofre del señuelo (ver [DecoyRewards]). [feather], solo en el del reto diario. */
data class DecoyChest(val gold: Int, val energyBars: Int = 0, val rareTreats: Int = 0, val feather: FeatherEntity? = null)

/**
 * Los cofres del señuelo. Se dan al acabar la partida, se acabe como se acabe:
 * - **Normal**: al superar DecoyRules.NORMAL_GOAL oleadas. [NORMAL_GOLD] de oro y un extra.
 * - **Reto diario**: desde [DAILY_MIN_WAVES] oleadas superadas. Algo de oro (más cuantas más), un extra
 *   y **siempre una pluma** de un elemento al azar, de cualquier rareza: cuantas más oleadas, más
 *   probable que sea rara ([rarityChances]); la legendaria es rarísima incluso superándolas todas.
 *
 * Ninguno da diamantes: el reto diario se puede repetir pagándolos y no debe salir a cuenta.
 */
object DecoyRewards {
    const val NORMAL_GOLD = 15

    /** Oleadas del reto diario desde las que hay cofre. */
    const val DAILY_MIN_WAVES = 5

    /** Extra del cofre: una barra de energía, un manjar o, si no, oro. */
    const val ENERGY_BAR_CHANCE = 0.4
    const val TREAT_CHANCE = 0.2
    const val EXTRA_GOLD = 5

    /** Probabilidad (en %) de cada rareza, de 1 a 5 estrellas, con estas oleadas superadas; entre medias, en línea recta. */
    private val RARITY_STEPS = listOf(
        5 to listOf(55.0, 36.0, 8.0, 0.9, 0.1),
        10 to listOf(30.0, 46.0, 20.0, 3.6, 0.4),
        15 to listOf(12.0, 44.0, 34.0, 9.0, 1.0),
        20 to listOf(0.0, 32.0, 50.0, 16.0, 2.0),
    )

    /** Probabilidad (de 0 a 1) de cada rareza de la pluma, de 1 a 5, tras superar [waves] oleadas del reto diario. */
    fun rarityChances(waves: Int): List<Double> {
        val w = waves.coerceIn(RARITY_STEPS.first().first, RARITY_STEPS.last().first)
        val upper = RARITY_STEPS.indexOfFirst { it.first >= w }
        val (w1, high) = RARITY_STEPS[upper]
        if (w == w1) return high.map { it / 100 }
        val (w0, low) = RARITY_STEPS[upper - 1]
        val t = (w - w0).toDouble() / (w1 - w0)
        return low.zip(high) { a, b -> (a + (b - a) * t) / 100 }
    }

    /** Una pluma del reto diario: elemento al azar y rareza según [rarityChances]. */
    fun rollFeather(waves: Int, random: Random): FeatherEntity {
        var roll = random.nextDouble()
        val chances = rarityChances(waves)
        val index = chances.indexOfFirst { p ->
            roll -= p
            roll < 0
        }
        // Por el redondeo podría no caer en ninguna: entonces, la más probable.
        val rarity = (if (index >= 0) index else chances.indexOf(chances.max())) + 1
        return FeatherEntity(PetElement.entries.random(random), rarity)
    }

    /** El cofre de una partida con [wavesCleared] oleadas superadas, o null si no llega. */
    fun chestFor(daily: Boolean, wavesCleared: Int, random: Random): DecoyChest? {
        if (wavesCleared < (if (daily) DAILY_MIN_WAVES else DecoyRules.NORMAL_GOAL)) return null
        val gold = if (daily) 5 + wavesCleared / 2 else NORMAL_GOLD
        val roll = random.nextDouble()
        val base = when {
            roll < ENERGY_BAR_CHANCE -> DecoyChest(gold, energyBars = 1)
            roll < ENERGY_BAR_CHANCE + TREAT_CHANCE -> DecoyChest(gold, rareTreats = 1)
            else -> DecoyChest(gold + EXTRA_GOLD)
        }
        return if (daily) base.copy(feather = rollFeather(wavesCleared, random)) else base
    }

    /** La partida con lo que trae [chest] (la pluma, a la bolsa). */
    fun add(state: GameStateEntity, chest: DecoyChest): GameStateEntity {
        val next = state.copy(
            gold = state.gold + chest.gold,
            energyBars = state.energyBars + chest.energyBars,
            rareTreats = state.rareTreats + chest.rareTreats,
        )
        return chest.feather?.let { FeatherRules.add(next, it) } ?: next
    }
}
