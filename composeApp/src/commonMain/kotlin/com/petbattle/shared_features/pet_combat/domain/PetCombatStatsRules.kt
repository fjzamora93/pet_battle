package com.petbattle.shared_features.pet_combat.domain

import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/** Valores base de los stats de combate. Solo datos: modifícalos con libertad. */
object PetCombatBalance {
    /**
     * Daño total de un golpe con el hambre y el aseo llenos (el mismo en todos los niveles: el
     * nivel sube la vida; el daño crece con las mejoras de cada habilidad).
     */
    const val BASE_DAMAGE = 5.0

    /** Segundos entre disparos con la velocidad al máximo. */
    const val BASE_FIRE_INTERVAL = 0.7

    const val MAX_CONFIDENCE = 100.0

    /**
     * Velocidad que quita el descanso a 0 (fracción del total): 0,5 = la mitad, es decir,
     * un 0,5 % por cada punto que falta. No hay corte: sin descanso sigue atacando.
     */
    const val ENERGY_SPEED_PENALTY = 0.5

    /** Velocidad que quita el clima a 0: un tercio del total. */
    const val CLIMATE_SPEED_PENALTY = 1.0 / 3.0

    /**
     * Peso de la necesidad principal de un stat (hambre en el daño, ánimo en la confianza) frente al
     * aseo, que cuenta a medias en los dos ([HYGIENE_WEIGHT]).
     */
    const val MAIN_NEED_WEIGHT = 2.0
    const val HYGIENE_WEIGHT = 1.0

    /** Alcance de referencia (px de mapa); cada especie tiene el suyo (ver [range]). */
    const val DEFAULT_RANGE = 300.0

    /**
     * Alcance de cada especie, según su tamaño (longitud aproximada del pájaro real): las
     * grandes llegan más lejos y las pequeñas menos.
     */
    fun range(species: PetSpecies): Double = when (species) {
        PetSpecies.crow -> 380.0 // ~45 cm
        PetSpecies.magpie -> 370.0 // ~45 cm (con la cola)
        PetSpecies.kestrel -> 350.0 // ~34 cm
        PetSpecies.blueJay -> 340.0 // ~34 cm
        PetSpecies.whiteDove -> 330.0 // ~30 cm
        PetSpecies.beeEater -> 310.0 // ~28 cm
        PetSpecies.kingfisher -> 300.0 // ~17 cm (con el pico)
        PetSpecies.littleOwl -> 300.0 // ~22 cm
        PetSpecies.swallow -> 310.0 // ~19 cm (con la cola)
        PetSpecies.wagtail -> 300.0 // ~18 cm
        PetSpecies.hoopoe -> 310.0 // ~27 cm
        PetSpecies.redKite -> 375.0 // ~62 cm (por debajo del cuervo, el de mayor alcance)
        PetSpecies.shrike -> 305.0 // ~18 cm
        PetSpecies.sparrow -> 300.0 // ~15 cm
        PetSpecies.woodpecker -> 330.0 // ~32 cm
        PetSpecies.longTailedTit -> 300.0 // ~14 cm (con la cola)
        PetSpecies.warbler -> 300.0 // ~13 cm
        PetSpecies.robin -> 300.0 // ~14 cm
        PetSpecies.waxbill -> 300.0 // ~11 cm
        PetSpecies.swift -> 310.0 // ~17 cm (con las alas largas)
        PetSpecies.goldfinch -> 300.0 // ~13 cm
        PetSpecies.chiffchaff -> 300.0 // ~11 cm
        PetSpecies.blackbird -> 320.0 // ~25 cm
        PetSpecies.flamingo -> 375.0 // ~120 cm (por debajo del cuervo, el de mayor alcance)
        PetSpecies.curlew -> 345.0 // ~55 cm (el valor del ánade real al que sustituye, para no cambiar el balance)
        PetSpecies.coot -> 345.0 // ~38 cm
        PetSpecies.blackHeadedGull -> 350.0 // ~38 cm
        PetSpecies.nightjar -> 320.0 // ~26 cm
        PetSpecies.tawnyOwl -> 350.0 // ~38 cm
        PetSpecies.cattleEgret -> 365.0 // ~50 cm
        PetSpecies.blackRedstart -> 300.0 // ~14 cm
        PetSpecies.wallcreeper -> 300.0 // ~16 cm
        PetSpecies.skylark -> 305.0 // ~18 cm
        PetSpecies.peregrineFalcon -> 355.0 // ~45 cm
        PetSpecies.goldenOriole -> 315.0 // ~24 cm
        PetSpecies.redLeggedPartridge -> 335.0 // ~34 cm
        PetSpecies.greatBustard -> 375.0 // ~100 cm (por debajo del cuervo, el de mayor alcance)
        PetSpecies.whiteStork -> 375.0 // ~105 cm (por debajo del cuervo, el de mayor alcance)
        PetSpecies.bullfinch -> 300.0 // ~16 cm
        PetSpecies.beardedVulture -> 375.0 // ~115 cm (por debajo del cuervo, el de mayor alcance)
        PetSpecies.greatTit -> 300.0 // ~14 cm
        PetSpecies.blueTit -> 300.0 // ~12 cm
        PetSpecies.crestedTit -> 300.0 // ~12 cm
        PetSpecies.houseMartin -> 300.0 // ~14 cm
        PetSpecies.blackcap -> 300.0 // ~14 cm
        PetSpecies.nuthatch -> 300.0 // ~14 cm
        PetSpecies.chick -> 220.0 // no combate
    }
}

/**
 * Cómo se calculan los stats de combate. Los totales no dependen del nivel (el nivel sube la vida:
 * DuelBalance.maxHealth; el daño, las mejoras de cada habilidad); lo que rinde ahora
 * es el total multiplicado por la media de sus necesidades (todas al 100% = el total):
 *
 * | stat de combate     | necesidades que lo suben o bajan              |
 * |---------------------|-----------------------------------------------|
 * | daño                | hambre (peso 2) y aseo (peso 1)               |
 * | velocidad de ataque | energía, clima                                |
 * | confianza (acierto) | ánimo (peso 2) y aseo (peso 1)                |
 *
 * El aseo cuenta a medias en el daño y en la confianza (PetCombatBalance.MAIN_NEED_WEIGHT y
 * HYGIENE_WEIGHT). La velocidad no usa la media: cada necesidad resta su propia penalización por
 * punto que falta (energía 0,5 %, clima 0,33 %; ver PetCombatBalance). Sin energía no
 * hay corte: ataca a la mitad. El rango (alcance) no depende de las necesidades: es fijo
 * por especie (PetCombatBalance.range). La socialización no influye en el combate.
 */
object PetCombatStatsRules {
    /** Daño total (con todas sus necesidades al máximo): no depende del nivel. */
    val maxDamage: Double get() = PetCombatBalance.BASE_DAMAGE

    /** El mayor alcance de todas las especies (referencia para comparar rangos). */
    val maxRange: Double get() = PetSpecies.entries.maxOf { PetCombatBalance.range(it) }

    /** Ataques por segundo totales (de momento no depende del nivel). */
    val maxAttacksPerSecond get() = 1.0 / PetCombatBalance.BASE_FIRE_INTERVAL

    /** Stats de combate de [pet] ahora. */
    fun statsFor(pet: PetEntity): PetCombatStats {
        val n = pet.needs
        val damageFactor = withHygiene(n.satiety, n.hygiene)
        val speedFactor = speedFactor(n.energy, PetDerivedNeeds.climate(pet))
        val maxDamage = maxDamage
        return PetCombatStats(
            damage = maxDamage * damageFactor,
            maxDamage = maxDamage,
            attacksPerSecond = maxAttacksPerSecond * speedFactor,
            maxAttacksPerSecond = maxAttacksPerSecond,
            confidence = confidence(pet),
            range = PetCombatBalance.range(pet.species),
        )
    }

    /** Confianza (0..100): el ánimo y, a medias, el aseo. */
    fun confidence(pet: PetEntity) =
        PetCombatBalance.MAX_CONFIDENCE * withHygiene(pet.needs.happiness, pet.needs.hygiene)

    /** Media ponderada (0..1) de la necesidad principal de un stat ([main]) y el aseo ([hygiene]). */
    private fun withHygiene(main: Double, hygiene: Double): Double {
        val w = PetCombatBalance.MAIN_NEED_WEIGHT
        val h = PetCombatBalance.HYGIENE_WEIGHT
        return ((main * w + hygiene * h) / (w + h) / PetNeedsBalance.MAX_STAT).coerceIn(0.0, 1.0)
    }

    /**
     * Fracción (0..1) de la velocidad total que rinde ahora: el total menos lo que resta cada
     * necesidad según lo que le falta (penalizaciones de PetCombatBalance).
     */
    fun speedFactor(energy: Double, climate: Double): Double {
        fun missing(need: Double) = 1.0 - (need / PetNeedsBalance.MAX_STAT).coerceIn(0.0, 1.0)
        val penalty = PetCombatBalance.ENERGY_SPEED_PENALTY * missing(energy) +
            PetCombatBalance.CLIMATE_SPEED_PENALTY * missing(climate)
        return (1.0 - penalty).coerceIn(0.0, 1.0)
    }

}
