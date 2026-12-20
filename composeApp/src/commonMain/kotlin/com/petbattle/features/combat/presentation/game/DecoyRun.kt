package com.petbattle.features.combat.presentation.game

import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoyWave
import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings

/**
 * Estado de una partida del señuelo dentro del duelo (DuelGame con [DuelGame.decoyRun]): la oleada
 * de ahora, cuántos se han derribado y en qué fase está. Las reglas, en DecoyRules.
 * [decoyFor] crea un señuelo con esa vida.
 */
class DecoyRun(val settings: DecoySettings, val decoyFor: (health: Int) -> DuelFighter) {
    enum class Phase {
        /** Hay señuelos en el aire y corre el reloj de la oleada. */
        Fighting,

        /** Oleada superada: pausa antes de la siguiente. */
        Pause,

        /** Se acabó el tiempo: los que quedan salen de la pantalla. */
        Escaping,

        /** Partida terminada. */
        Over,
    }

    var phase = Phase.Fighting
        internal set

    /** La oleada de ahora, desde 0. */
    var waveIndex = 0
        internal set

    /** Señuelos derribados en toda la partida. */
    var downed = 0
        internal set

    /** Segundos que quedan de la pausa o de la huida. */
    var timer = 0.0
        internal set

    /** La oleada de ahora. */
    val wave: DecoyWave get() = DecoyRules.wave(settings, waveIndex)

    /** La siguiente oleada (para el aviso de la pausa). */
    val nextWave: DecoyWave get() = DecoyRules.wave(settings, waveIndex + 1)

    /** Los señuelos de la oleada [index]. */
    fun fightersFor(index: Int): List<DuelFighter> {
        val w = DecoyRules.wave(settings, index)
        return List(w.count) { decoyFor(w.health) }
    }
}
