package com.petbattle.shared_features.pet_status.domain

/**
 * Valores de ajuste de las necesidades de la mascota (cómo bajan y suben). Cómo afectan al
 * combate está en PetCombatStatsRules. Solo datos, sin lógica: modifícalos con libertad.
 * Las reglas completas, explicadas, están en docs/reglas-de-cuidado.md.
 */
object PetNeedsBalance {
    const val MIN_STAT = 0.0
    const val MAX_STAT = 100.0

    /** Multiplica el paso del tiempo en todas las reglas. */
    const val TIME_SCALE = 1.0

    // --- Con el tiempo -------------------------------------------------------------------
    // Pérdida por hora real mientras está despierta. Pensado para 2-4 visitas cortas al día: de
    // 100 a pedir (50) tarda ~6 h el hambre, ~8 h el ánimo y ~10 h el aseo. Dormida, todas bajan a
    // SLEEP_DECAY_MULTIPLIER, y la energía se recupera.
    const val SATIETY_DECAY_PER_HOUR = 8.0
    const val HAPPINESS_DECAY_PER_HOUR = 6.0

    /**
     * Ánimo que **gana** por hora mientras entrena una mejora (TrainingRules): entrenar la entretiene,
     * así que en ese rato el ánimo no baja, sube (GameRules.advanceAll).
     */
    const val TRAINING_HAPPINESS_PER_HOUR = 10.0
    const val HYGIENE_DECAY_PER_HOUR = 5.0

    /**
     * La energía solo baja sola si está despierta en su horario de sueño (SleepRules): 1 punto cada
     * 10 s (de 100 a 0 en menos de 17 min), para que se pueda despertar a luchar pero el juego empuje
     * a no hacerlo. En su horario de estar despierta no baja (la gasta el duelo).
     */
    const val ENERGY_DECAY_PER_HOUR = 360.0

    /** Dormida, todo lo demás baja más despacio. */
    const val SLEEP_DECAY_MULTIPLIER = 0.4

    /** Dormida, la energía se recupera en tiempo real: 1 punto por minuto (30 min = 3 duelos). */
    const val SLEEP_ENERGY_REGEN_PER_HOUR = 60.0

    /**
     * Una necesidad en esto o menos está vacía: mientras alguna lo esté, el vínculo baja (BondRules).
     * Con 0, desde todo a 100 se tarda al menos 12 h en perder vínculo: el hambre, la que más rápido
     * baja, tarda 12,5 h en vaciarse (lo comprueba un test).
     */
    const val BOND_LOSS_THRESHOLD = 0.0

    /** Una necesidad básica (hambre, energía, aseo) por debajo de esto está "descuidada": acelera la pérdida de ánimo. */
    const val NEGLECT_THRESHOLD = 20.0
    const val NEGLECT_HAPPINESS_PENALTY = 0.5 // +50% por necesidad descuidada

    // --- Comida (hambre) -------------------------------------------------------
    // Lo que sacia cada comida está en FoodBalance (las mejores, más caras, sacian más).

    /** Con la saciedad por debajo de esto tiene hambre: comer le sienta bien. */
    const val NEED_THRESHOLD = 75.0

    // --- Limpieza (aseo) --------------------------------------------------------------
    // Un baño en el charco deja el aseo lleno (MAX_STAT) de una vez: ver PetNeedsRules.clean.

    // --- Combate -------------------------------------------------------------------------

    /** Energía que gasta cada mascota que lucha en un duelo (partida normal). */
    const val DUEL_ENERGY_COST = 10.0

    /** Aseo que gasta cada mascota que lucha en un duelo (partida normal). */
    const val DUEL_HYGIENE_COST = 10.0

    /** Por debajo de esta energía no puede luchar: no le llega para un duelo (DUEL_ENERGY_COST). */
    const val MIN_FIGHT_ENERGY = 10.0

    /** Granularidad (ms) y límite (ms) de la puesta al día sin conexión. */
    const val SIMULATION_STEP_MS = 60_000L
    const val MAX_OFFLINE_CATCH_UP_MS = 7L * 24 * 3600 * 1000
}
