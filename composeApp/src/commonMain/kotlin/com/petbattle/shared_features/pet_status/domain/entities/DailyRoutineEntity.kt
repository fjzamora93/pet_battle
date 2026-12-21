package com.petbattle.shared_features.pet_status.domain.entities

import kotlinx.serialization.Serializable

/**
 * Tipos de tarea de la rutina diaria (DailyRules) y cuánto hay que hacer de cada una ([target]).
 * [needsFighter]: solo sale si hay alguna adulta (con solo polluelos no se puede hacer).
 */
@Serializable
enum class DailyTaskKind(val target: Int, val needsFighter: Boolean = false) {
    /** Cumple 3 peticiones (bocadillos de necesidad). */
    requests(3),

    /** Dale su antojo a 2 mascotas (con hambre). */
    cravings(2),

    /** Derriba 15 señuelos en una partida. */
    decoy(15, needsFighter = true),

    /** Completa una siesta (acostada cuando pedía dormir y despierta sola). */
    nap(1, needsFighter = true),

    /** Gana un duelo con una mascota bien cuidada. */
    duelWellCared(1, needsFighter = true),

    /** Cumple un deseo. */
    wish(1),

    /** Da de comer 5 veces. */
    feed(5),
}

/** Una tarea del día y lo que se lleva hecho. */
@Serializable
data class DailyTask(val kind: DailyTaskKind, val progress: Int = 0) {
    val done: Boolean get() = progress >= kind.target
}

/** La rutina de un día ([day]: fecha local, DayCycle.dayAt): sus tareas y si ya se completó. */
@Serializable
data class DailyRoutine(val day: Long, val tasks: List<DailyTask>, val completed: Boolean = false)
