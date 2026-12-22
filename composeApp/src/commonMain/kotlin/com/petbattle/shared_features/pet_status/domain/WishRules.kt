package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetWish
import com.petbattle.shared_features.pet_status.domain.entities.WishKind
import kotlin.random.Random

/**
 * Deseos: además de pedir lo que necesita, una mascota desea cosas de vez en cuando (partida normal).
 * - Cada [ROLL_INTERVAL_MS], si está despierta y no desea ya algo, tiene un [WISH_CHANCE] de desear
 *   algo, como mucho [MAX_WISHES_PER_DAY] veces al día (de media, 1-3 al día).
 * - Qué desea ([available]): "¡quiero pelear!" (solo adultas), "quiero un compañero" (solo si está
 *   sola en su bioma) o un antojo especial (una comida de su dieta, aunque no tenga hambre).
 * - Dura [WISH_DURATION_MS]; si no se cumple, caduca sin más.
 * - Cumplirlo (CareRules.rewardWish) da ánimo, vínculo y oro. "Quiero un compañero" se cumple solo
 *   en cuanto deja de estar sola ([step]).
 */
object WishRules {
    const val ROLL_INTERVAL_MS = 3_600_000L
    const val WISH_CHANCE = 0.15
    const val MAX_WISHES_PER_DAY = 3
    const val WISH_DURATION_MS = 4L * 3_600_000

    /** Los deseos que puede tener [pet] ahora. */
    fun available(pet: PetEntity, gameState: GameStateEntity): List<WishKind> = listOfNotNull(
        // Entrenando una mejora no puede combatir: no desea pelear (TrainingRules).
        WishKind.fight.takeIf { !pet.species.isChick && !pet.isTraining },
        WishKind.companion.takeIf { PetDerivedNeeds.socialization(pet, gameState) <= PetNeedsBalance.MIN_STAT },
        WishKind.treat.takeIf { CravingRules.options(pet).isNotEmpty() },
    )

    /** Un deseo al azar para [pet] en [now] (null si no puede tener ninguno). */
    fun roll(pet: PetEntity, gameState: GameStateEntity, now: Long, random: Random): PetWish? {
        val kind = available(pet, gameState).randomOrNull(random) ?: return null
        val food = if (kind == WishKind.treat) CravingRules.options(pet).random(random) else null
        return PetWish(kind, now + WISH_DURATION_MS, food)
    }

    /**
     * Un paso en [now] ([today] = día local): caducan los deseos pasados de tiempo, se cumple "quiero
     * un compañero" si ya no está sola y se tira el dado de los nuevos. Solo en la partida normal.
     */
    fun step(gameState: GameStateEntity, now: Long, today: Long, random: Random): Pair<GameStateEntity, List<LifeEvent>> {
        if (gameState.gameMode != GameMode.normal) return gameState to emptyList()
        var state = gameState
        val events = mutableListOf<LifeEvent>()
        for (original in gameState.pets) {
            if (original.isEgg) continue
            var pet = state.byId(original.id) ?: continue
            val wish = pet.wish
            if (wish != null && now >= wish.expiresAt) {
                pet = pet.copy(wish = null)
                state = state.replace(pet)
            }
            if (pet.wish?.kind == WishKind.companion && PetDerivedNeeds.socialization(pet, state) > PetNeedsBalance.MIN_STAT) {
                val (rewarded, event) = CareRules.rewardWish(state, pet.id)
                state = rewarded
                event?.let { events += it }
                pet = state.byId(pet.id) ?: continue
            }
            if (pet.lastWishRollAt != 0L && now - pet.lastWishRollAt < ROLL_INTERVAL_MS) continue
            val first = pet.lastWishRollAt == 0L
            pet = pet.copy(lastWishRollAt = now)
            if (pet.wishDay != today) pet = pet.copy(wishDay = today, wishesToday = 0)
            // La primera vez solo pone en marcha el reloj.
            if (!first && pet.wish == null && !pet.needs.isSleeping && pet.wishesToday < MAX_WISHES_PER_DAY &&
                random.nextDouble() < WISH_CHANCE
            ) {
                roll(pet, state, now, random)?.let { pet = pet.copy(wish = it, wishesToday = pet.wishesToday + 1) }
            }
            state = state.replace(pet)
        }
        return state to events
    }
}
