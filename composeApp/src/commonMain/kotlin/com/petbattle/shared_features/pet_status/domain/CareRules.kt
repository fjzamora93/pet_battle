package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_status.domain.entities.DailyTaskKind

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
 *   se la acuesta, pedía un baño y se baña en un charco, pedía practicar y juega al señuelo): +[MOOD_PER_REQUEST]
 *   de ánimo y +BondRules.REQUEST_FULFILLED de vínculo (con su antojo, +BondRules.CRAVING_FED).
 * - **Deseo cumplido** (WishRules): +[MOOD_PER_REQUEST] de ánimo, +BondRules.WISH_FULFILLED de
 *   vínculo y +[WISH_GOLD] de oro.
 * - **Señuelo:** además, vínculo a las que han jugado, según los derribados (BondRules.forDecoy), una vez cada 4 h.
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
        // Cuenta para la rutina diaria (DailyRules).
        var next = DailyRules.record(state.replace(bonded), DailyTaskKind.requests)
        if (craved) next = DailyRules.record(next, DailyTaskKind.cravings)
        return next to LifeEvent.NeedFulfilled(pet.id, pet.name, need, craved)
    }

    /** Premia a [petId] por cumplir su deseo (y se lo quita). */
    fun rewardWish(state: GameStateEntity, petId: String): Pair<GameStateEntity, LifeEvent?> {
        val pet = state.byId(petId) ?: return state to null
        val wish = pet.wish ?: return state to null
        val rewarded = BondRules.gain(moodUp(pet), BondRules.WISH_FULFILLED).copy(wish = null)
        val next = DailyRules.record(GameRules.awardGold(state.replace(rewarded), WISH_GOLD), DailyTaskKind.wish)
        return next to LifeEvent.WishFulfilled(pet.id, pet.name, wish.kind, WISH_GOLD)
    }

    /**
     * Usa una barra de energía (de la rutina diaria) con [petId]: le llena la energía al momento y la
     * despierta. null si no quedan, es un huevo o ya la tiene llena.
     */
    fun useEnergyBar(state: GameStateEntity, petId: String): GameStateEntity? {
        if (state.energyBars <= 0) return null
        val pet = state.byId(petId)?.takeIf { !it.isEgg && it.needs.energy < PetNeedsBalance.MAX_STAT } ?: return null
        val rested = pet.copy(needs = pet.needs.copy(energy = PetNeedsBalance.MAX_STAT, isSleeping = false))
        return state.replace(rested).copy(energyBars = state.energyBars - 1)
    }

    private fun moodUp(pet: PetEntity) =
        pet.copy(needs = pet.needs.copy(happiness = PetNeedsRules.clamp(pet.needs.happiness + MOOD_PER_REQUEST)))

    /** [petId] se come [food] (GameRules.feedPet) y, si era lo que pedía o deseaba, se la premia. */
    fun feed(state: GameStateEntity, petId: String, food: Food, random: Random): CareOutcome<FeedResult?> {
        val before = state.byId(petId) ?: return CareOutcome(state, null)
        val askedToEat = CareRequests.isAsking(before, NeedRequest.hunger)
        val (fed, result) = GameRules.feedPet(state, petId, food, random)
        if (result == null || result == FeedResult.disliked) return CareOutcome(fed, result)
        var next = DailyRules.record(fed, DailyTaskKind.feed)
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
        // Solo se premia si de verdad le falta energía: despertarla en su horario de sueño y volver a
        // dormirla no da nada.
        val askedToSleep = CareRequests.isAsking(before, NeedRequest.sleep) && before.needs.energy < CareRequests.THRESHOLD
        val toggled = GameRules.updateNeeds(state, petId, PetNeedsRules::toggleSleep)
        if (!askedToSleep) return CareOutcome(toggled, Unit)
        val (rewarded, event) = rewardNeed(toggled, petId, NeedRequest.sleep)
        val next = rewarded.byId(petId)?.let { rewarded.replace(it.copy(napPending = true)) } ?: rewarded
        return CareOutcome(next, Unit, listOfNotNull(event))
    }

    /**
     * [petId] ha terminado de bañarse en un charco: aseo lleno (`false` si no se podía: dormida, un
     * huevo o ya limpia). Si pedía un baño, se la premia.
     */
    fun bathe(state: GameStateEntity, petId: String): CareOutcome<Boolean> {
        val before = state.byId(petId)?.takeIf { !it.isEgg } ?: return CareOutcome(state, false)
        if (!PetNeedsRules.canClean(before.needs)) return CareOutcome(state, false)
        val askedForBath = CareRequests.isAsking(before, NeedRequest.bath)
        val bathed = GameRules.updateNeeds(state, petId, PetNeedsRules::clean)
        if (!askedForBath) return CareOutcome(bathed, true)
        val (next, event) = rewardNeed(bathed, petId, NeedRequest.bath)
        return CareOutcome(next, true, listOfNotNull(event))
    }

    /**
     * Fin de una partida del señuelo: [downedBy], las mascotas que han jugado y los que ha derribado cada
     * una (GameRules.finishDecoy). A cada una, si pedía practicar y derribó alguno, se la premia; y gana
     * vínculo según los derribados **en toda la partida** (entre todas), si hace al menos
     * BondRules.DECOY_BOND_INTERVAL_MS que el señuelo no se lo daba. Las que no han jugado, nada.
     */
    fun finishDecoy(state: GameStateEntity, downedBy: Map<String, Int>, now: Long): CareOutcome<Unit> {
        val total = downedBy.values.sum()
        val points = BondRules.forDecoy(total)
        var next = DailyRules.recordBest(state, DailyTaskKind.decoy, total)
        val events = mutableListOf<LifeEvent>()
        for ((petId, downed) in downedBy) {
            val before = next.byId(petId)?.takeIf { !it.isEgg } ?: continue
            val askedToPractice = CareRequests.isAsking(before, NeedRequest.practice)
            next = GameRules.finishDecoy(next, petId, downed)
            if (askedToPractice && downed > 0) {
                val (s, e) = rewardNeed(next, petId, NeedRequest.practice)
                next = s
                e?.let { events += it }
            }
            val pet = next.byId(petId) ?: continue
            if (points > 0 && (pet.lastDecoyBondAt == 0L || now - pet.lastDecoyBondAt >= BondRules.DECOY_BOND_INTERVAL_MS)) {
                next = next.replace(BondRules.gain(pet, points).copy(lastDecoyBondAt = now))
            }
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
        // Rutina diaria: ganar con una mascota bien cuidada (como entró al duelo, antes del desgaste).
        val winner = winnerId?.let(state::byId)
        if (won && winner != null && PetCare.isWellCared(winner.needs)) next = DailyRules.record(next, DailyTaskKind.duelWellCared)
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
