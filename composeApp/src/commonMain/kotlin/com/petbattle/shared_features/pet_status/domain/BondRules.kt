package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.math.max
import kotlin.math.min

/**
 * Vínculo: una progresión de cada mascota, de 0 a [MAX_HEARTS] corazones, que se ve en su panel.
 * Se guardan los puntos ([PetEntity.bond]); los corazones se calculan ([hearts], umbrales
 * [HEART_THRESHOLDS]). Sube cuidándola (CareRules: peticiones, antojos, deseos, señuelo y duelos
 * ganados, siestas completas) y **baja si se la descuida**: [NEGLECT_LOSS_PER_HOUR] puntos por cada hora
 * en que alguna de sus cuatro necesidades está vacía (PetNeedsRules.isEmpty), también con la app
 * cerrada. Desde todo a 100 se tarda al menos 12 h en empezar a perderlo.
 * No afecta a los stats de combate. Con [GIFT_MIN_HEARTS] corazones empieza a traer regalos (GiftRules).
 */
object BondRules {
    /** Puntos para tener 1, 2, 3, 4 y 5 corazones. */
    val HEART_THRESHOLDS = listOf(10.0, 20.0, 35.0, 50.0, 75.0)
    const val MAX_HEARTS = 5

    /** Tope de puntos: el del último corazón. */
    const val MAX_BOND = 75.0

    /** Puntos que pierde por cada hora con alguna necesidad vacía. */
    const val NEGLECT_LOSS_PER_HOUR = 1.0

    // Lo que da cada cuidado (ver CareRules).
    const val REQUEST_FULFILLED = 1.0
    const val CRAVING_FED = 2.0
    const val WISH_FULFILLED = 2.0
    const val DUEL_WON = 1.0
    const val NAP_COMPLETED = 1.0
    const val DECOY_GOOD = 2.0
    const val DECOY_GREAT = 3.0

    /** Señuelos derribados en una partida para [DECOY_GOOD] y [DECOY_GREAT]. */
    const val DECOY_GOOD_DOWNED = 10
    const val DECOY_GREAT_DOWNED = 25

    /** El señuelo da vínculo como mucho una vez cada 4 h por mascota. */
    const val DECOY_BOND_INTERVAL_MS = 4L * 3_600_000

    /** Corazones con los que empieza a traer regalos. */
    const val GIFT_MIN_HEARTS = 2

    /** Corazones con los que, en el bioma, a veces hace un truco al terminar de descansar. */
    const val TRICK_MIN_HEARTS = 3

    /** Probabilidad de hacer un truco (en vez de echar a volar sin más) cada vez que termina de descansar. */
    const val TRICK_CHANCE = 0.35

    /** Corazones de [bond] puntos (0 a [MAX_HEARTS]). */
    fun hearts(bond: Double): Int = HEART_THRESHOLDS.count { bond >= it }

    val PetEntity.hearts: Int get() = hearts(bond)

    /** Puntos que le faltan para el siguiente corazón (null si ya tiene todos). */
    fun pointsToNext(bond: Double): Double? = HEART_THRESHOLDS.firstOrNull { bond < it }?.let { it - bond }

    /** [pet] con [points] puntos más (sin pasar de [MAX_BOND]). */
    fun gain(pet: PetEntity, points: Double): PetEntity =
        if (points <= 0) pet else pet.copy(bond = min(MAX_BOND, pet.bond + points))

    /** [pet] tras [hours] horas con alguna necesidad vacía (sin bajar de 0). */
    fun neglect(pet: PetEntity, hours: Double): PetEntity =
        if (hours <= 0 || pet.bond <= 0) pet else pet.copy(bond = max(0.0, pet.bond - NEGLECT_LOSS_PER_HOUR * hours))

    /** Vínculo que da una partida del señuelo con [downed] derribados (antes de mirar si ya le tocó hace poco). */
    fun forDecoy(downed: Int): Double = when {
        downed >= DECOY_GREAT_DOWNED -> DECOY_GREAT
        downed >= DECOY_GOOD_DOWNED -> DECOY_GOOD
        else -> 0.0
    }
}
