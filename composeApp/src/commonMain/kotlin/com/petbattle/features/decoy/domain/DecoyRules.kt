package com.petbattle.features.decoy.domain

import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings
import kotlin.math.min

/** Una oleada del señuelo: [count] señuelos de [health] de vida cada uno. */
data class DecoyWave(val count: Int, val health: Int)

/**
 * Minijuego del señuelo (ver docs/reglas-de-cuidado.md): juego de puntería con las habilidades
 * equipadas contra señuelos de madera en la arena del duelo.
 * - Va por oleadas de [WAVE_SECONDS] segundos. Si se derriban todos antes, tras una pausa corta
 *   ([PAUSE_SECONDS]) sale la siguiente; si no, los que quedan huyen de la pantalla y se acaba.
 * - Cada golpe quita **1 de vida**, sea cual sea su daño, y tras uno el señuelo no recibe otro en
 *   [HIT_GRACE_SECONDS] (así una ráfaga o una estela no lo derriba de una vez). Los efectos que duran
 *   (quemadura, sangrado…) no quitan vida. Los señuelos no atacan.
 * - Progresión ([wave]): primero sube la vida, de la mínima a 3, y luego un señuelo más.
 * - Premio ([happinessFor]): ánimo por señuelo derribado; gasta [ENERGY_COST] de energía. No da oro ni XP.
 */
object DecoyRules {
    /** Segundos que dura cada oleada. */
    const val WAVE_SECONDS = 10.0

    /** Pausa entre oleadas, con el aviso de la siguiente. */
    const val PAUSE_SECONDS = 1.5

    /** Lo que tardan en salir de la pantalla los señuelos que quedan al acabarse el tiempo. */
    const val ESCAPE_SECONDS = 1.2

    /** Señuelos de la primera oleada: de 1 a esto. */
    const val MAX_START_COUNT = 10

    /** Vida máxima de un señuelo (y la mayor vida mínima que se puede elegir). */
    const val MAX_HEALTH = 3

    /** Segundos tras un golpe en que el señuelo no puede volver a perder vida. */
    const val HIT_GRACE_SECONDS = 0.3

    /** Ánimo por cada señuelo derribado. */
    const val HAPPINESS_PER_DECOY = 2.0

    /** Energía que gasta cada partida. */
    const val ENERGY_COST = 5.0

    /** [settings] dentro de sus límites. */
    fun clamp(settings: DecoySettings) = DecoySettings(
        startCount = settings.startCount.coerceIn(1, MAX_START_COUNT),
        minHealth = settings.minHealth.coerceIn(1, MAX_HEALTH),
    )

    /**
     * La oleada número [index] (desde 0) con [settings]: la vida va de la mínima a 3 y luego vuelve a
     * la mínima con un señuelo más. Con 3 señuelos y mínima 2: 3 × 2, 3 × 3, 4 × 2, 4 × 3…
     */
    fun wave(settings: DecoySettings, index: Int): DecoyWave {
        val s = clamp(settings)
        val steps = MAX_HEALTH - s.minHealth + 1
        return DecoyWave(count = s.startCount + index / steps, health = s.minHealth + index % steps)
    }

    /** Ánimo que da derribar [downed] señuelos sobre [happiness] (sin pasar de [max]). */
    fun happinessFor(happiness: Double, downed: Int, max: Double): Double =
        min(max, happiness + HAPPINESS_PER_DECOY * downed)
}
