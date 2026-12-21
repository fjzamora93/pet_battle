package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.WishKind
import kotlin.random.Random

/** Una acción de cuidado ya aplicada: la partida, su resultado ([value]) y lo que hay que contar. */
data class CareOutcome<T>(val state: GameStateEntity, val value: T, val events: List<LifeEvent> = emptyList())

/**
 * Los cuidados con su premio: cada acción del jugador (comer, dormir, bañar, el señuelo y los duelos)
 * aplica su efecto en las necesidades y, si cumple lo que la mascota pedía, la premia:
 * - **Petición de necesidad cumplida** (CareRequests: pedía comer y come de su dieta, pedía dormir y
 *   se la acuesta, pedía un baño y se la ducha, pedía practicar y juega al señuelo): +[MOOD_PER_REQUEST]
 *   de ánimo y +BondRules.REQUEST_FULFILLED de vínculo (con su antojo, +BondRules.CRAVING_FED).
 * - **Deseo cumplido** (WishRules): +[MOOD_PER_REQUEST] de ánimo, +BondRules.WISH_FULFILLED de
 *   vínculo y +[WISH_GOLD] de oro.
 * - **Señuelo:** además, vínculo según los derribados (BondRules.forDecoy), una vez cada 4 h.
 * - **Duelo:** gasta energía y aseo de las que luchan (partida normal), cumple su deseo de pelear (se
 *   gane o se pierda) y la ganadora gana vínculo.
 * Cada premio sale como un LifeEvent, que la pantalla celebra con una animación de alegría.
 */
object CareRules {
    const val MOOD_PER_REQUEST = 5.0
    const val WISH_GOLD = 3

    /** Premia a [petId] por cumplir su petición de [need] ([craved]: comió su antojo). */
    fun rewardNeed(state: GameStateEntity, petId: String, need: NeedRequest, craved: Boolean = false): Pair<GameStateEntity, LifeEvent?> {
        val pet = state.byId(petId) ?: return state to null
        val happier = moodUp(pet)
        val bonded = BondRules.gain(happier, if (craved) BondRules.CRAVING_FED else BondRules.REQUEST_FULFILLED)
        return state.replace(bonded) to LifeEvent.NeedFulfilled(pet.id, pet.name, need, craved)
    }

    /** Premia a [petId] por cumplir su deseo (y se lo quita). */
    fun rewardWish(state: GameStateEntity, petId: String): Pair<GameStateEntity, LifeEvent?> {
        val pet = state.byId(petId) ?: return state to null
        val wish = pet.wish ?: return state to null
        val rewarded = BondRules.gain(moodUp(pet), BondRules.WISH_FULFILLED).copy(wish = null)
        val next = GameRules.awardGold(state.replace(rewarded), WISH_GOLD)
        return next to LifeEvent.WishFulfilled(pet.id, pet.name, wish.kind, WISH_GOLD)
    }

    private fun moodUp(pet: PetEntity) =
        pet.copy(needs = pet.needs.copy(happiness = PetNeedsRules.clamp(pet.needs.happiness + MOOD_PER_REQUEST)))

    /** [petId] se come [food] (GameRules.feedPet) y, si era lo que pedía o deseaba, se la premia. */
    fun feed(state: GameStateEntity, petId: String, food: Food, random: Random): CareOutcome<FeedResult?> {
        val before = state.byId(petId) ?: return CareOutcome(state, null)
        val askedToEat = CareRequests.isAsking(before, NeedRequest.hunger)
        val (fed, result) = GameRules.feedPet(state, petId, food, random)
        if (result == null || result == FeedResult.disliked) return CareOutcome(fed, result)
        var next = fed
        val events = mutableListOf<LifeEvent>()
        if (askedToEat) {
            val (s, e) = rewardNeed(next, petId, NeedRequest.hunger, craved = result == FeedResult.craved)
            next = s
            e?.let { events += it }
        }
        val wish = before.wish
        if (wish?.kind == WishKind.treat && (food == wish.food || food == Food.rareTreat)) {
            val (s, e) = rewardWish(next, petId)
            next = s
            e?.let { events += it }
        }
        return CareOutcome(next, result, events)
    }

    /**
     * Acuesta o despierta a [petId]; si pedía dormir y se la acuesta, se la premia y, si luego se
     * despierta sola, estará descansada (PetEntity.napPending; GameRules.advanceAll).
     */
    fun toggleSleep(state: GameStateEntity, petId: String): CareOutcome<Unit> {
        val before = state.byId(petId)?.takeIf { !it.isEgg } ?: return CareOutcome(state, Unit)
        val askedToSleep = CareRequests.isAsking(before, NeedRequest.sleep)
        val toggled = GameRules.updateNeeds(state, petId, PetNeedsRules::toggleSleep)
        if (!askedToSleep) return CareOutcome(toggled, Unit)
        val (rewarded, event) = rewardNeed(toggled, petId, NeedRequest.sleep)
        val next = rewarded.byId(petId)?.let { rewarded.replace(it.copy(napPending = true)) } ?: rewarded
        return CareOutcome(next, Unit, listOfNotNull(event))
    }

    /** Ducha a [petId] [seconds] segundos (`false` si no se puede); si pedía un baño, se la premia. */
    fun shower(state: GameStateEntity, petId: String, seconds: Double): CareOutcome<Boolean> {
        val before = state.byId(petId)?.takeIf { !it.isEgg } ?: return CareOutcome(state, false)
        if (!PetNeedsRules.canClean(before.needs)) return CareOutcome(state, false)
        val askedForBath = CareRequests.isAsking(before, NeedRequest.bath)
        val showered = GameRules.updateNeeds(state, petId) { PetNeedsRules.shower(it, seconds) }
        if (!askedForBath) return CareOutcome(showered, true)
        val (next, event) = rewardNeed(showered, petId, NeedRequest.bath)
        return CareOutcome(next, true, listOfNotNull(event))
    }

    /**
     * Fin de una partida del señuelo de [petId] con [downed] derribados (GameRules.finishDecoy). Si pedía
     * practicar y derribó alguno, se la premia; y gana vínculo según los derribados, si hace al menos
     * BondRules.DECOY_BOND_INTERVAL_MS que el señuelo no se lo daba.
     */
    fun finishDecoy(state: GameStateEntity, petId: String, downed: Int, now: Long): CareOutcome<Unit> {
        val before = state.byId(petId)?.takeIf { !it.isEgg } ?: return CareOutcome(state, Unit)
        val askedToPractice = CareRequests.isAsking(before, NeedRequest.practice)
        var next = GameRules.finishDecoy(state, petId, downed)
        val events = mutableListOf<LifeEvent>()
        if (askedToPractice && downed > 0) {
            val (s, e) = rewardNeed(next, petId, NeedRequest.practice)
            next = s
            e?.let { events += it }
        }
        val points = BondRules.forDecoy(downed)
        val pet = next.byId(petId)
        if (points > 0 && pet != null && (pet.lastDecoyBondAt == 0L || now - pet.lastDecoyBondAt >= BondRules.DECOY_BOND_INTERVAL_MS)) {
            next = next.replace(BondRules.gain(pet, points).copy(lastDecoyBondAt = now))
        }
        return CareOutcome(next, Unit, events)
    }

    /**
     * Después de un duelo: las que han luchado ([fought]) gastan energía y aseo (PetNeedsRules.afterDuel,
     * solo en la partida normal) y cumplen su deseo de pelear, se gane o se pierda; si se ha ganado
     * ([won]), la ganadora ([winnerId]) gana vínculo.
     */
    fun afterDuel(state: GameStateEntity, fought: List<String>, winnerId: String?, won: Boolean): CareOutcome<Unit> {
        var next = state
        val events = mutableListOf<LifeEvent>()
        for (id in fought.distinct()) {
            val pet = next.byId(id)?.takeIf { !it.isEgg } ?: continue
            if (next.gameMode == GameMode.normal) next = GameRules.updateNeeds(next, id, PetNeedsRules::afterDuel)
            if (pet.wish?.kind == WishKind.fight) {
                val (s, e) = rewardWish(next, id)
                next = s
                e?.let { events += it }
            }
        }
        if (won && winnerId != null) next.byId(winnerId)?.let { next = next.replace(BondRules.gain(it, BondRules.DUEL_WON)) }
        return CareOutcome(next, Unit, events)
    }
}
