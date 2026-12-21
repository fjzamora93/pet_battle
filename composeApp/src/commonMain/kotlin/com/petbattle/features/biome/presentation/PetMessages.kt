package com.petbattle.features.biome.presentation

import com.petbattle.features.biome.presentation.game.GroundPuddles
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_food.presentation.label
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.FeedResult
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.presentation.label
import com.petbattle.shared_features.pet_status.domain.NeedRequest
import com.petbattle.shared_features.pet_status.domain.entities.WishKind
import com.petbattle.shared_features.pet_skills.domain.GroundGift

// Avisos breves que comparten el bioma y el modo cuidado.

/** Aviso de lo que ha pasado en la vida de las mascotas. */
fun lifeEventMessage(event: LifeEvent): String = when (event) {
    is LifeEvent.EggLaid -> "¡${event.parents.first} y ${event.parents.second} han puesto un huevo!"
    is LifeEvent.Hatched -> "¡Ha nacido ${event.name}!"
    is LifeEvent.NeedFulfilled -> when (event.need) {
        NeedRequest.hunger -> if (event.craved) "¡Era el antojo de ${event.name}! Está encantada" else "¡${event.name} ya no tiene hambre!"
        NeedRequest.sleep -> "${event.name} se va a dormir feliz"
        NeedRequest.bath -> "¡A ${event.name} le encanta el baño!"
        NeedRequest.practice -> "¡${event.name} ha practicado con ganas!"
    }
    is LifeEvent.WishFulfilled -> "¡Deseo cumplido! ${event.name} está feliz (+${event.gold} de oro)" +
        if (event.kind == WishKind.companion) ": ya no está sola" else ""
    is LifeEvent.DailyTaskDone -> "Tarea del día cumplida: ${event.kind.label.substringBefore(" (")}"
    is LifeEvent.DailyChestReady -> "¡Rutina del día completa! Tienes un cofre por abrir (racha: ${event.streak} ${if (event.streak == 1) "día" else "días"})"
    is LifeEvent.Rested -> "¡${event.name} se ha despertado descansada! Su vínculo sube"
    is LifeEvent.HeartsChanged ->
        if (event.gained) "¡Tu vínculo con ${event.name} sube a ${event.hearts} ${hearts(event.hearts)}!"
        else "Tu vínculo con ${event.name} baja a ${event.hearts} ${hearts(event.hearts)}: la tienes descuidada"
}

private fun hearts(n: Int) = if (n == 1) "corazón" else "corazones"

/** Aviso al recoger un regalo del suelo. */
fun giftMessage(gift: GroundGift): String = when {
    gift.feather != null -> "¡${gift.giver} te ha regalado una ${featherLabel(gift.feather)}! Ya está en la bolsa de plumas"
    gift.coins > 0 -> "¡${gift.giver} te ha regalado ${gift.coins} monedas de oro!"
    else -> "¡${gift.giver} te ha regalado un manjar! Lo tienes en el menú de comida"
}

/** Nombre de una pluma con su rareza: "pluma de abejaruco (rareza 3)". */
fun featherLabel(feather: FeatherEntity): String = "pluma de ${feather.species.label.lowercase()} (rareza ${feather.rarity})"

/** Por qué no se ha podido dejar [food] en el suelo: no alcanza el oro ([price], hay [gold]) o no quedan manjares. */
fun foodRefusedMessage(food: Food, price: Int, gold: Int): String =
    if (food == Food.rareTreat) "No te quedan manjares"
    else "Te falta oro: ${food.label.lowercase()} cuesta $price y tienes $gold"

/** Por qué no se ha podido limpiar a [pet]. */
fun cleanRefusedMessage(pet: PetEntity): String =
    if (pet.needs.isSleeping) "${pet.name} está durmiendo" else "${pet.name} no necesita un baño"

/** Da de comer [food] a [eater] con el controlador y devuelve el aviso del resultado (o null). */
fun feedAndDescribe(controller: PetController, eater: PetEntity, food: Food): String? =
    when (controller.feedPet(eater.id, food)) {
        FeedResult.eaten -> "¡A ${eater.name} le encanta! Ñam ñam"
        FeedResult.craved -> "¡${food.label} era justo su antojo! ${eater.name} se lo come con ganas"
        FeedResult.overate -> "${eater.name} come aunque no tiene hambre"
        FeedResult.disliked -> "${eater.name} se come ${food.label.lowercase()} a disgusto"
        FeedResult.grew -> {
            val adult = controller.gameState.value?.byId(eater.id)?.species
            "¡${eater.name} ha crecido! Ahora es: ${adult?.label ?: "?"}"
        }
        null -> null
    }

/**
 * Aviso al despertar a [pet] en su horario de sueño (SleepRules): despierta pierde energía muy rápido.
 * null si está dormida o fuera de su horario de sueño.
 */
fun sleepHoursWarning(pet: PetEntity): String? =
    if (pet.needs.isSleeping || !pet.needs.inSleepHours) null
    else "${pet.name} está en su horario de sueño: despierta pierde energía muy rápido. Necesita dormir"

/**
 * Con el agua en la mano se ha tocado el suelo en ([x], [depth]): deja allí un charco si alguna de
 * [pets] irá a bañarse (GameRules.wantsBath; la seleccionada es [activeId]). Si no, no lo deja y
 * devuelve el aviso de por qué.
 */
fun dropPuddle(puddles: GroundPuddles, pets: List<PetEntity>, activeId: String?, x: Double, depth: Double): String? {
    if (pets.any { GameRules.wantsBath(it, isActive = it.id == activeId) }) {
        puddles.drop(x, depth)
        return null
    }
    return pets.firstOrNull { it.id == activeId }?.let(::cleanRefusedMessage) ?: "Ninguna necesita un baño"
}

/** [pet] ha terminado de bañarse en un charco: aseo lleno con el controlador y el aviso (o null). */
fun batheAndDescribe(controller: PetController, pet: PetEntity): String? =
    if (controller.bathe(pet.id)) "¡${pet.name} se ha dado un buen baño!" else null
