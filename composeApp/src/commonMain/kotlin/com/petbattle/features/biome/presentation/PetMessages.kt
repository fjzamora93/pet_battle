package com.petbattle.features.biome.presentation

import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_food.presentation.label
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.domain.FeedResult
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.presentation.label
import com.petbattle.shared_features.pet_status.domain.NeedRequest
import com.petbattle.shared_features.pet_status.domain.entities.WishKind
import com.petbattle.shared_features.pet_skills.domain.GroundGift
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.design_system.components.upgradeName

// Avisos breves que comparten el bioma y el modo cuidado.

/** Aviso de lo que ha pasado en la vida de las mascotas. */
fun lifeEventMessage(event: LifeEvent): String = when (event) {
    is LifeEvent.EggLaid -> "¡${event.parents.first} y ${event.parents.second} han puesto un huevo!"
    is LifeEvent.Hatched -> "¡Ha nacido ${event.name}!"
    is LifeEvent.Grew -> "¡${event.name} ha crecido! Ahora es: ${event.species.label}"
    is LifeEvent.LeftTheNest -> nestFarewell(event)
    is LifeEvent.TrainingDone -> {
        val skill = PetSkillsCatalog.combatSkill(event.skillId)
        "¡${event.name} ha aprendido ${upgradeName(event.upgrade, skill)}" + (skill?.let { " (${it.name})" } ?: "") + "!"
    }
    is LifeEvent.NeedFulfilled -> when (event.need) {
        NeedRequest.hunger -> if (event.craved) "¡Era el antojo de ${event.name}! Está encantada" else "¡${event.name} ya no tiene hambre!"
        NeedRequest.sleep -> "${event.name} se va a dormir feliz"
        NeedRequest.bath -> "¡A ${event.name} le encanta el baño!"
        NeedRequest.practice -> "¡${event.name} ha practicado con ganas!"
    }
    is LifeEvent.WishFulfilled -> "¡Deseo cumplido! ${event.name} está feliz (+${event.gold} de oro)" +
        if (event.kind == WishKind.companion) ": ya no está sola" else ""
    is LifeEvent.DailyTaskDone -> "Tarea del día cumplida: ${event.kind.label.substringBefore(" (")}"
    is LifeEvent.DailyChestReady -> "¡Rutina del día completa! Tienes un cofre por abrir"
    is LifeEvent.Rested -> "¡${event.name} se ha despertado descansada! Su vínculo sube"
    is LifeEvent.Exhausted -> "${event.name} se ha quedado sin energía: dale una barra de energía o deja que duerma"
    is LifeEvent.HeartsChanged ->
        if (event.gained) "¡Tu vínculo con ${event.name} sube a ${event.hearts} ${hearts(event.hearts)}!"
        else "Tu vínculo con ${event.name} baja a ${event.hearts} ${hearts(event.hearts)}"
}

/** La despedida de los padres de una cría que ha crecido: una de estas, siempre la misma para la misma cría. */
fun nestFarewell(event: LifeEvent.LeftTheNest): String {
    val parents = event.parents.joinToString(" y ")
    val name = event.name
    val farewells = listOf(
        "$name ya vuela solo y $parents han hecho las maletas: mucho han tardado en recuperar su vida de novios. ¿Quién sabe si algún día asomarán el pico por aquí?",
        "$parents miran a $name, se secan una lagrimita con el ala y alzan el vuelo. Se lo han enseñado todo… menos a recoger el nido. ¿Quién sabe si volverán a verse?",
        "\"¡Abrígate y come bien!\", gritan $parents mientras se alejan. $name ya es mayor y ahora les toca a ellos ver mundo. ¿Quién sabe dónde aparecerán?",
    )
    return farewells[(event.petId.hashCode() and Int.MAX_VALUE) % farewells.size]
}

private fun hearts(n: Int) = if (n == 1) "corazón" else "corazones"

/** Aviso al recoger un regalo del suelo. */
fun giftMessage(gift: GroundGift): String = when {
    gift.feather != null -> "¡${gift.giver} te ha regalado una ${featherLabel(gift.feather)}!"
    gift.coins > 0 -> "¡${gift.giver} te ha regalado ${gift.coins} monedas de oro!"
    else -> "¡${gift.giver} te ha regalado un manjar!"
}

/** Nombre de una pluma con su rareza: "pluma de fuego ★3". */
fun featherLabel(feather: FeatherEntity): String = "pluma de ${feather.element.label.lowercase()} ★${feather.rarity}"

/** Por qué no se ha podido dejar [food] en el suelo: no alcanza el oro ([price], hay [gold]) o no quedan manjares. */
fun foodRefusedMessage(food: Food, price: Int, gold: Int): String =
    if (food == Food.rareTreat) "No te quedan manjares"
    else "Te falta oro: ${food.label.lowercase()} cuesta $price y tienes $gold"

/**
 * Da de comer [food] a [eater] con el controlador y devuelve el aviso del resultado: solo lo que no
 * se ve a simple vista (su antojo, o que no es de su dieta); comer sin más no avisa (null).
 */
fun feedAndDescribe(controller: PetController, eater: PetEntity, food: Food): String? =
    when (controller.feedPet(eater.id, food)) {
        FeedResult.craved -> "¡${food.label} era justo su antojo! ${eater.name} se lo come con ganas"
        FeedResult.disliked -> "${eater.name} se come ${food.label.lowercase()} a disgusto"
        FeedResult.eaten, FeedResult.overate, null -> null
    }

/**
 * Aviso al despertar a [pet] en su horario de sueño (SleepRules): despierta pierde energía muy rápido.
 * null si está dormida o fuera de su horario de sueño.
 */
fun sleepHoursWarning(pet: PetEntity): String? =
    if (pet.needs.isSleeping || !pet.needs.inSleepHours) null
    else "Es la hora de dormir de ${pet.name}: despierta se cansa muy rápido"

/** [pet] ha terminado de bañarse en un charco: aseo lleno con el controlador. Sin aviso (se ve): null. */
fun batheAndDescribe(controller: PetController, pet: PetEntity): String? {
    controller.bathe(pet.id)
    return null
}
