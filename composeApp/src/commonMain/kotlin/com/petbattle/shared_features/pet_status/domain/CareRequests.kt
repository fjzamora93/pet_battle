package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetWish

/** Una petición de necesidad: lo que pide una mascota cuando una necesidad baja de CareRequests.THRESHOLD. */
enum class NeedRequest {
    /** Hambre: pide comer (con su antojo, ver CravingRules). */
    hunger,

    /** Energía: pide dormir. */
    sleep,

    /** Aseo: pide un baño. */
    bath,

    /** Ánimo: pide practicar con el señuelo. */
    practice,
}

/** Lo urgente que es una petición: cambia el color del bocadillo. */
enum class RequestUrgency { mild, high, critical }

/** Lo que pide una mascota en su bocadillo: una necesidad o un deseo. */
sealed interface CareRequest {
    data class Need(val need: NeedRequest, val value: Double, val craving: Food? = null) : CareRequest {
        val urgency: RequestUrgency get() = CareRequests.urgency(value)
    }

    data class Wish(val wish: PetWish) : CareRequest
}

/**
 * Peticiones: la mascota pide lo que necesita en un bocadillo. Las de necesidad se calculan (no se
 * guardan): una por cada necesidad por debajo de [THRESHOLD]. Los deseos sí se guardan (WishRules).
 * - Enseña **como mucho un bocadillo a la vez** ([current]): la necesidad más baja y, si no pide
 *   ninguna, su deseo. Antes que nada, el polluelo con la especie ya decidida pide la comida que le falta para
 *   crecer (GrowthRules.requestedMeal), aunque no tenga hambre.
 * - La urgencia cambia el color: por debajo de [THRESHOLD], [HIGH] y [CRITICAL].
 * - Despierta en su **horario de sueño** pide dormir siempre, en rojo (SleepRules).
 * - **Dormida no pide.** Los huevos tampoco. El polluelo no pide practicar (no sabe usar el
 *   señuelo; su ánimo no baja), ni la que entrena una mejora (mientras, no juega al señuelo).
 * - Cumplirla tiene premio (CareRules).
 */
object CareRequests {
    const val THRESHOLD = 50.0
    const val HIGH = 30.0
    const val CRITICAL = 15.0

    fun urgency(value: Double) = when {
        value < CRITICAL -> RequestUrgency.critical
        value < HIGH -> RequestUrgency.high
        else -> RequestUrgency.mild
    }

    /** Las peticiones de necesidad de [pet], de la más urgente a la menos (aunque duerma). */
    fun needRequests(pet: PetEntity): List<CareRequest.Need> {
        if (pet.isEgg) return emptyList()
        val n = pet.needs
        val all = listOfNotNull(
            CareRequest.Need(NeedRequest.hunger, n.satiety, pet.craving),
            // Despierta en su horario de sueño, pide dormir siempre y con urgencia (cuenta como vacía).
            CareRequest.Need(NeedRequest.sleep, if (n.inSleepHours) 0.0 else n.energy),
            CareRequest.Need(NeedRequest.bath, n.hygiene),
            if (pet.species.isChick || pet.isTraining) null else CareRequest.Need(NeedRequest.practice, n.happiness),
        )
        return all.filter { it.value < THRESHOLD }.sortedBy { it.value }
    }

    /** Si [pet] está pidiendo [need] (despierta). */
    fun isAsking(pet: PetEntity, need: NeedRequest): Boolean =
        !pet.needs.isSleeping && needRequests(pet).any { it.need == need }

    /** El bocadillo de [pet]: su necesidad más urgente o, si no pide ninguna, su deseo. Dormida, nada. */
    fun current(pet: PetEntity): CareRequest? {
        if (pet.isEgg || pet.needs.isSleeping) return null
        // Lo primero, la comida que le falta para crecer.
        GrowthRules.requestedMeal(pet)?.let { return CareRequest.Need(NeedRequest.hunger, pet.needs.satiety, it) }
        return needRequests(pet).firstOrNull() ?: pet.wish?.let { CareRequest.Wish(it) }
    }
}
