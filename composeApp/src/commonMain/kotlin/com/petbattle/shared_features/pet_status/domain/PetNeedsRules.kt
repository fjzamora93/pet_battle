package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.domain.FoodBalance
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import kotlin.math.min

/**
 * Lo que ha pasado al poner al día unas necesidades: cómo quedan, cuántas horas estuvo con alguna
 * necesidad vacía ([emptyHours], le bajan el vínculo) y si se ha despertado sola ([wokeUp]: acabó su
 * horario de sueño o llenó la energía en una siesta).
 */
data class NeedsAdvance(val needs: PetNeedsEntity, val emptyHours: Double, val wokeUp: Boolean = false)

/**
 * Reglas puras de las cuatro necesidades: `needs in -> needs out`. Sin UI, sin E/S, sin reloj. El
 * mismo [advance] sirve tanto para el tick en vivo como para la puesta al día offline.
 *
 * Qué mueve cada necesidad (valores en PetNeedsBalance; cada una, una sola forma de cuidarla):
 * - Con el tiempo bajan hambre, ánimo y aseo, cada una a su ritmo (dormida, más despacio).
 * - Hambre: la comida ([offerFood]; su antojo sacia más).
 * - Energía: dormir. Despierta en su horario de estar despierta no baja sola; solo la gastan el
 *   combate y el señuelo (y baja si se la despierta en su horario de sueño). Ver SleepRules.
 * - Ánimo: el señuelo y las peticiones cumplidas (CareRules). Tocarla ya no lo sube.
 * - Aseo: la ducha ([shower]). El combate lo gasta.
 */
object PetNeedsRules {
    private const val MS_PER_HOUR = 3_600_000.0

    /** Como [advance], solo las necesidades. */
    fun advanceTo(
        pet: PetNeedsEntity,
        now: Long,
        sleepHourAt: (Long) -> Boolean = { false },
        schedule: Boolean = false,
    ): PetNeedsEntity = advance(pet, now, sleepHourAt, schedule).needs

    /**
     * Simula todo lo ocurrido entre `lastUpdatedAt` y [now], en pasos de un minuto como mucho.
     * [sleepHourAt] dice si un instante está en su horario de sueño (SleepRules). Con [schedule]
     * (partida normal) sigue su horario: se duerme sola al empezar su horario de sueño, se despierta
     * sola al acabarlo y, de una siesta (dormida fuera de su horario), al llenar la energía. Sin
     * [schedule] solo duerme o se despierta a mano.
     */
    fun advance(
        pet: PetNeedsEntity,
        now: Long,
        sleepHourAt: (Long) -> Boolean = { false },
        schedule: Boolean = false,
    ): NeedsAdvance {
        var elapsed = now - pet.lastUpdatedAt
        // El reloj retrocedió: no se "des-decae", solo se reancla.
        if (elapsed <= 0) return NeedsAdvance(pet.copy(lastUpdatedAt = now), 0.0)
        if (elapsed > PetNeedsBalance.MAX_OFFLINE_CATCH_UP_MS) {
            elapsed = PetNeedsBalance.MAX_OFFLINE_CATCH_UP_MS
        }
        var current = pet
        var remaining = elapsed
        var empty = 0.0
        var wokeUp = false
        var t = now - elapsed
        var wasSleepHour = sleepHourAt(t)
        while (remaining > 0) {
            val chunk = min(PetNeedsBalance.SIMULATION_STEP_MS, remaining)
            val hours = chunk / MS_PER_HOUR
            current = step(current, hours, sleepHour = wasSleepHour)
            if (isEmpty(current)) empty += hours
            remaining -= chunk
            t += chunk
            if (schedule) {
                val sleepHour = sleepHourAt(t)
                when {
                    // Empieza su horario de sueño: se duerme sola.
                    sleepHour && !wasSleepHour -> current = current.copy(isSleeping = true)
                    // Acaba: se despierta sola.
                    !sleepHour && wasSleepHour && current.isSleeping -> {
                        current = current.copy(isSleeping = false)
                        wokeUp = true
                    }
                    // Siesta: se despierta sola con la energía llena.
                    !sleepHour && current.isSleeping && current.energy >= PetNeedsBalance.MAX_STAT -> {
                        current = current.copy(isSleeping = false)
                        wokeUp = true
                    }
                }
                wasSleepHour = sleepHour
            }
        }
        return NeedsAdvance(current.copy(lastUpdatedAt = now), empty, wokeUp)
    }

    /**
     * Alguna de sus cuatro necesidades está vacía (en PetNeedsBalance.BOND_LOSS_THRESHOLD o menos):
     * mientras tanto baja el vínculo (BondRules.neglect).
     */
    fun isEmpty(pet: PetNeedsEntity) =
        listOf(pet.satiety, pet.energy, pet.happiness, pet.hygiene).any { it <= PetNeedsBalance.BOND_LOSS_THRESHOLD }

    private fun step(pet: PetNeedsEntity, realHours: Double, sleepHour: Boolean): PetNeedsEntity {
        val h = realHours * PetNeedsBalance.TIME_SCALE
        // Dormida: la energía se recupera y todo lo demás baja más despacio.
        val asleep = pet.isSleeping
        val k = h * (if (asleep) PetNeedsBalance.SLEEP_DECAY_MULTIPLIER else 1.0)
        val neglected = listOf(pet.satiety, pet.energy, pet.hygiene)
            .count { it < PetNeedsBalance.NEGLECT_THRESHOLD }
        val happinessRate = PetNeedsBalance.HAPPINESS_DECAY_PER_HOUR *
            (1 + neglected * PetNeedsBalance.NEGLECT_HAPPINESS_PENALTY)
        val energy = when {
            asleep -> pet.energy + PetNeedsBalance.SLEEP_ENERGY_REGEN_PER_HOUR * h
            // Despierta en su horario de sueño (se la ha despertado): se cansa.
            sleepHour -> pet.energy - PetNeedsBalance.ENERGY_DECAY_PER_HOUR * h
            // Despierta en su horario de estar despierta: no baja sola.
            else -> pet.energy
        }
        return pet.copy(
            satiety = clamp(pet.satiety - PetNeedsBalance.SATIETY_DECAY_PER_HOUR * k),
            energy = clamp(energy),
            happiness = clamp(pet.happiness - happinessRate * k),
            hygiene = clamp(pet.hygiene - PetNeedsBalance.HYGIENE_DECAY_PER_HOUR * k),
        )
    }

    // Acciones del jugador. `canX` permite a la UI deshabilitar botones; `x` no hace nada
    // si la acción no está permitida, así que quien llama no puede corromper el estado.

    /** Siempre se le puede dar de comer despierta (aunque no tenga hambre). */
    fun canFeed(pet: PetNeedsEntity) = !pet.isSleeping

    /** Tiene hambre: comer ahora le sienta bien. */
    fun isHungry(pet: PetNeedsEntity) = pet.satiety < PetNeedsBalance.NEED_THRESHOLD

    /** Come [amount] de hambre. */
    fun feed(pet: PetNeedsEntity, amount: Double) =
        if (!canFeed(pet)) pet else pet.copy(satiety = clamp(pet.satiety + amount))

    /** Si [food] es de una dieta [diet]: el manjar lo come cualquiera. */
    fun accepts(food: Food, diet: List<Food>) = food == Food.rareTreat || food in diet

    /**
     * Ofrecer [food] a una mascota cuya dieta es [diet] y cuyo antojo es [craving]. Siempre se la come:
     * - su antojo (o el manjar, que cumple cualquiera): sacia lo de esa comida × FoodBalance.CRAVING_MULTIPLIER
     *   (el manjar, FoodBalance.RARE_TREAT_SATIETY);
     * - otra de su dieta: sacia lo de esa comida (FoodBalance.satiety);
     * - fuera de su dieta: no sacia.
     * Dormida no come: necesidades sin cambios y resultado `null`.
     */
    fun offerFood(
        pet: PetNeedsEntity,
        food: Food,
        diet: List<Food>,
        craving: Food? = null,
    ): Pair<PetNeedsEntity, FeedResult?> {
        if (!canFeed(pet)) return pet to null
        if (!accepts(food, diet)) return pet to FeedResult.disliked
        val hungry = isHungry(pet)
        val craved = craving != null && (food == craving || food == Food.rareTreat)
        val amount = when {
            food == Food.rareTreat -> FoodBalance.RARE_TREAT_SATIETY
            craved -> FoodBalance.satiety(food) * FoodBalance.CRAVING_MULTIPLIER
            else -> FoodBalance.satiety(food)
        }
        val result = when {
            craved -> FeedResult.craved
            hungry -> FeedResult.eaten
            else -> FeedResult.overate
        }
        return feed(pet, amount) to result
    }

    fun toggleSleep(pet: PetNeedsEntity) = pet.copy(isSleeping = !pet.isSleeping)

    /** La despierta (si dormía): pasa al elegir cualquier otra acción con ella. */
    fun wake(pet: PetNeedsEntity) = if (pet.isSleeping) pet.copy(isSleeping = false) else pet

    /** Se puede bañar despierta si le falta aseo. */
    fun canClean(pet: PetNeedsEntity) = !pet.isSleeping && pet.hygiene < PetNeedsBalance.MAX_STAT

    /** Un lavado completo: +PetNeedsBalance.CLEAN_HYGIENE de aseo. */
    fun clean(pet: PetNeedsEntity) =
        if (!canClean(pet)) pet else pet.copy(hygiene = clamp(pet.hygiene + PetNeedsBalance.CLEAN_HYGIENE))

    /**
     * Ducha de [seconds] segundos: limpia la parte proporcional de un lavado completo
     * ([clean] equivale a PetNeedsBalance.SHOWER_SECONDS segundos).
     */
    fun shower(pet: PetNeedsEntity, seconds: Double): PetNeedsEntity {
        if (!canClean(pet) || seconds <= 0) return pet
        val k = seconds / PetNeedsBalance.SHOWER_SECONDS
        return pet.copy(hygiene = clamp(pet.hygiene + PetNeedsBalance.CLEAN_HYGIENE * k))
    }

    /** Lo que gasta luchar un duelo: energía y aseo (PetNeedsBalance.DUEL_ENERGY_COST, DUEL_HYGIENE_COST). */
    fun afterDuel(pet: PetNeedsEntity) = pet.copy(
        energy = clamp(pet.energy - PetNeedsBalance.DUEL_ENERGY_COST),
        hygiene = clamp(pet.hygiene - PetNeedsBalance.DUEL_HYGIENE_COST),
    )

    fun clamp(v: Double) = v.coerceIn(PetNeedsBalance.MIN_STAT, PetNeedsBalance.MAX_STAT)
}
