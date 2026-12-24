package com.petbattle.shared_features.species_cards.presentation

import com.petbattle.shared_features.species_cards.domain.CardPack

/** Nombre de cada paquete de cartas. */
val CardPack.label: String
    get() = when (this) {
        CardPack.normal -> "Paquete normal"
        CardPack.special -> "Paquete especial"
        CardPack.legendary -> "Paquete legendario"
    }

/** Paquetes ganados, en una lista corta ("1 paquete normal de cartas"). */
fun packsText(packs: List<CardPack>): List<String> =
    packs.groupingBy { it }.eachCount().map { (pack, n) -> "$n ${pack.label.lowercase()} de cartas" }
