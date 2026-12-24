package com.petbattle.shared_features.pet_status.presentation

import com.petbattle.shared_features.species_cards.presentation.packsText
import com.petbattle.design_system.GameIcon
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_status.domain.CareNeed
import com.petbattle.shared_features.pet_status.domain.CareRequest
import com.petbattle.shared_features.pet_status.domain.NeedRequest
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.shared_features.pet_status.domain.entities.DailyTaskKind
import com.petbattle.shared_features.pet_status.domain.entities.WishKind

/** Nombre visible de cada necesidad. */
val CareNeed.label: String
    get() = when (this) {
        CareNeed.hunger -> "Hambre"
        CareNeed.energy -> "Energía"
        CareNeed.mood -> "Ánimo"
        CareNeed.hygiene -> "Aseo"
    }

val CareNeed.icon: GameIcon
    get() = when (this) {
        CareNeed.hunger -> GameIcon.Hunger
        CareNeed.energy -> GameIcon.Energy
        CareNeed.mood -> GameIcon.Fun
        CareNeed.hygiene -> GameIcon.Hygiene
    }

/** Lo que pide en una frase corta ("tiene hambre"). */
val NeedRequest.phrase: String
    get() = when (this) {
        NeedRequest.hunger -> "tiene hambre"
        NeedRequest.sleep -> "tiene sueño"
        NeedRequest.bath -> "quiere un baño"
        NeedRequest.practice -> "quiere practicar con el señuelo"
    }

/** Un deseo en una frase corta. */
val WishKind.phrase: String
    get() = when (this) {
        WishKind.fight -> "quiere pelear"
        WishKind.companion -> "quiere un compañero"
        WishKind.treat -> "tiene un antojo especial"
    }

/** Icono del bocadillo de una petición (la comida del antojo, si la hay). */
val CareRequest.icon: GameIcon
    get() = when (this) {
        is CareRequest.Need -> when (need) {
            NeedRequest.hunger -> craving?.icon ?: GameIcon.Feed
            NeedRequest.sleep -> GameIcon.Sleep
            NeedRequest.bath -> GameIcon.Wash
            NeedRequest.practice -> GameIcon.Decoy
        }
        is CareRequest.Wish -> when (wish.kind) {
            WishKind.fight -> GameIcon.Combat
            WishKind.companion -> GameIcon.Social
            WishKind.treat -> wish.food?.icon ?: GameIcon.Feed
        }
    }

/** Texto de cada tarea de la rutina diaria (DailyRules). */
val DailyTaskKind.label: String
    get() = when (this) {
        DailyTaskKind.requests -> "Cumple ${target} peticiones"
        DailyTaskKind.cravings -> "Dale su antojo ${target} veces"
        DailyTaskKind.decoy -> "Derriba ${target} señuelos en una partida"
        DailyTaskKind.nap -> "Completa una siesta (acuéstala cuando pida dormir y deja que se despierte sola)"
        DailyTaskKind.duelWellCared -> "Gana un duelo con una mascota bien cuidada"
        DailyTaskKind.wish -> "Cumple un deseo"
        DailyTaskKind.feed -> "Da de comer ${target} veces"
    }

/** Lo que trae un cofre, en una lista corta ("15 de oro, 2 barras de energía"). */
fun ChestReward.description(): String = listOfNotNull(
    "$gold de oro".takeIf { gold > 0 },
    (if (energyBars == 1) "1 barra de energía" else "$energyBars barras de energía").takeIf { energyBars > 0 },
    (if (rareTreats == 1) "1 manjar" else "$rareTreats manjares").takeIf { rareTreats > 0 },
    (if (freeEggs == 1) "1 huevo gratis" else "$freeEggs huevos gratis").takeIf { freeEggs > 0 },
    "$diamonds diamantes".takeIf { diamonds > 0 },
).plus(packsText(packs)).joinToString(", ")

