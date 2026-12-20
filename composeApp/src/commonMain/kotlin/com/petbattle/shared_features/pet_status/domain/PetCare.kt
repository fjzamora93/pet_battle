package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Lo bien cuidada que está una mascota, a partir de las necesidades que dependen del jugador
 * (hambre, descanso, diversión, higiene, plumaje y pico y garras; las ambientales, social y clima,
 * no cuentan). Es la única regla de "cuidado" que usan las recompensas:
 * - [careLevel]: la media de esas necesidades, de 0 a 1;
 * - [isWellCared]: todas por encima de [WELL_CARED_THRESHOLD];
 * - la **experiencia** de un duelo se multiplica por [xpFactor] (proporcional al cuidado: a 0, nada;
 *   con todo lleno, × [MAX_XP_FACTOR]);
 * - el **oro** de un duelo sube un [WELL_CARED_GOLD_BONUS] si todo el equipo está bien cuidado
 *   ([duelGold]).
 */
object PetCare {
    /** Por encima de este valor, cada necesidad cuenta como bien cuidada. */
    const val WELL_CARED_THRESHOLD = 70.0

    /** Experiencia con todas las necesidades llenas: × 1,5. */
    const val MAX_XP_FACTOR = 1.5

    /** Oro de más si todo el equipo que lucha está bien cuidado: +50 %. */
    const val WELL_CARED_GOLD_BONUS = 0.5

    /** Las necesidades que dependen del jugador. */
    private fun cared(needs: PetNeedsEntity) =
        listOf(needs.satiety, needs.energy, needs.happiness, needs.hygiene, needs.plumage, needs.beakAndClaws)

    /** Media de las necesidades que dependen del jugador, de 0 a 1. */
    fun careLevel(needs: PetNeedsEntity): Double =
        (cared(needs).average() / PetNeedsBalance.MAX_STAT).coerceIn(0.0, 1.0)

    /** Todas las necesidades que dependen del jugador por encima de [WELL_CARED_THRESHOLD]. */
    fun isWellCared(needs: PetNeedsEntity): Boolean = cared(needs).all { it > WELL_CARED_THRESHOLD }

    /** Factor de la experiencia: proporcional al cuidado (0 sin cuidar, × [MAX_XP_FACTOR] con todo lleno). */
    fun xpFactor(needs: PetNeedsEntity): Double = MAX_XP_FACTOR * careLevel(needs)

    /** Experiencia que gana de verdad una mascota con estas necesidades por [baseXp] (redondeada). */
    fun xpFor(baseXp: Int, needs: PetNeedsEntity): Int = (baseXp * xpFactor(needs)).roundToInt()

    /** Oro de un duelo: [baseGold] y, si todo el equipo está bien cuidado, un 50 % más (redondeando hacia arriba). */
    fun duelGold(baseGold: Int, wellCaredTeam: Boolean): Int =
        if (wellCaredTeam) ceil(baseGold * (1 + WELL_CARED_GOLD_BONUS)).toInt() else baseGold
}
