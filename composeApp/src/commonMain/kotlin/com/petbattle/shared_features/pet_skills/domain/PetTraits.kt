package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_species.domain.PetSpecies

/** Elemento clásico de una mascota. Determina las habilidades propias del elemento. */
enum class PetElement { fire, air, electric, water, earth, light, darkness, blood }

/**
 * Elemento de cada especie (determina sus habilidades de elemento). El del polluelo no se usa:
 * no combate, y al crecer toma el de su especie adulta.
 */
val PetSpecies.element: PetElement
    get() = when (this) {
        PetSpecies.chick -> PetElement.earth
        PetSpecies.kestrel -> PetElement.fire
        PetSpecies.blueJay -> PetElement.electric
        PetSpecies.magpie -> PetElement.earth
        PetSpecies.beeEater -> PetElement.air
        PetSpecies.crow -> PetElement.blood
        PetSpecies.whiteDove -> PetElement.light
        PetSpecies.kingfisher -> PetElement.water
        PetSpecies.littleOwl -> PetElement.darkness
        PetSpecies.swallow -> PetElement.electric
        PetSpecies.wagtail -> PetElement.air
        PetSpecies.hoopoe -> PetElement.earth
        PetSpecies.redKite -> PetElement.blood
        PetSpecies.shrike -> PetElement.blood
        PetSpecies.sparrow -> PetElement.earth
        PetSpecies.woodpecker -> PetElement.electric
        PetSpecies.longTailedTit -> PetElement.air
        PetSpecies.warbler -> PetElement.darkness
        PetSpecies.robin -> PetElement.fire
        PetSpecies.waxbill -> PetElement.fire
        PetSpecies.swift -> PetElement.electric
        PetSpecies.goldfinch -> PetElement.light
        PetSpecies.chiffchaff -> PetElement.light
        PetSpecies.blackbird -> PetElement.darkness
        PetSpecies.flamingo -> PetElement.water
        PetSpecies.mallard -> PetElement.water
        PetSpecies.coot -> PetElement.water
        PetSpecies.blackHeadedGull -> PetElement.water
        PetSpecies.nightjar -> PetElement.darkness
        PetSpecies.tawnyOwl -> PetElement.darkness
        PetSpecies.cattleEgret -> PetElement.light
        PetSpecies.blackRedstart -> PetElement.fire
        PetSpecies.wallcreeper -> PetElement.fire
        PetSpecies.skylark -> PetElement.air
        PetSpecies.peregrineFalcon -> PetElement.air
        PetSpecies.goldenOriole -> PetElement.electric
        PetSpecies.redLeggedPartridge -> PetElement.earth
        PetSpecies.greatBustard -> PetElement.earth
        PetSpecies.whiteStork -> PetElement.light
        PetSpecies.bullfinch -> PetElement.blood
        PetSpecies.beardedVulture -> PetElement.blood
        PetSpecies.greatTit -> PetElement.fire
        PetSpecies.blueTit -> PetElement.electric
        PetSpecies.crestedTit -> PetElement.earth
        PetSpecies.houseMartin -> PetElement.air
        PetSpecies.blackcap -> PetElement.darkness
    }

/**
 * Elementos secundarios de cada especie (además del primario, [element]): en la partida normal,
 * una mascota solo puede aprender y usar habilidades de su elemento primario y de los secundarios. Es una
 * lista porque más adelante podrá tener varios; de momento, uno. Todo elemento es el primario de
 * al menos una especie (lo necesitan los jefes de la campaña: CampaignRules).
 */
val PetSpecies.secondaryElements: List<PetElement>
    get() = when (this) {
        PetSpecies.chick -> emptyList()
        PetSpecies.kestrel -> listOf(PetElement.air)
        // El agua fue su elemento primario: así las que ya la sabían la conservan.
        PetSpecies.blueJay -> listOf(PetElement.water)
        PetSpecies.magpie -> listOf(PetElement.blood)
        PetSpecies.beeEater -> listOf(PetElement.electric)
        PetSpecies.crow -> listOf(PetElement.darkness)
        PetSpecies.whiteDove -> listOf(PetElement.water)
        PetSpecies.kingfisher -> listOf(PetElement.air)
        PetSpecies.littleOwl -> listOf(PetElement.earth)
        PetSpecies.swallow -> listOf(PetElement.air)
        PetSpecies.wagtail -> listOf(PetElement.water)
        PetSpecies.hoopoe -> listOf(PetElement.fire)
        PetSpecies.redKite -> listOf(PetElement.air)
        PetSpecies.shrike -> listOf(PetElement.earth)
        PetSpecies.sparrow -> listOf(PetElement.air)
        PetSpecies.woodpecker -> listOf(PetElement.earth)
        PetSpecies.longTailedTit -> listOf(PetElement.light)
        PetSpecies.warbler -> listOf(PetElement.air)
        PetSpecies.robin -> listOf(PetElement.earth)
        PetSpecies.waxbill -> listOf(PetElement.light)
        PetSpecies.swift -> listOf(PetElement.air)
        PetSpecies.goldfinch -> listOf(PetElement.fire)
        PetSpecies.chiffchaff -> listOf(PetElement.air)
        PetSpecies.blackbird -> listOf(PetElement.earth)
        PetSpecies.flamingo -> listOf(PetElement.light)
        PetSpecies.mallard -> listOf(PetElement.fire)
        PetSpecies.coot -> listOf(PetElement.darkness)
        PetSpecies.blackHeadedGull -> listOf(PetElement.air)
        PetSpecies.nightjar -> listOf(PetElement.air)
        PetSpecies.tawnyOwl -> listOf(PetElement.blood)
        PetSpecies.cattleEgret -> listOf(PetElement.water)
        PetSpecies.blackRedstart -> listOf(PetElement.darkness)
        PetSpecies.wallcreeper -> listOf(PetElement.earth)
        PetSpecies.skylark -> listOf(PetElement.light)
        PetSpecies.peregrineFalcon -> listOf(PetElement.blood)
        PetSpecies.goldenOriole -> listOf(PetElement.light)
        PetSpecies.redLeggedPartridge -> listOf(PetElement.fire)
        PetSpecies.greatBustard -> listOf(PetElement.light)
        PetSpecies.whiteStork -> listOf(PetElement.air)
        PetSpecies.bullfinch -> listOf(PetElement.light)
        PetSpecies.beardedVulture -> listOf(PetElement.fire)
        PetSpecies.greatTit -> listOf(PetElement.electric)
        PetSpecies.blueTit -> listOf(PetElement.water)
        PetSpecies.crestedTit -> listOf(PetElement.electric)
        PetSpecies.houseMartin -> listOf(PetElement.water)
        PetSpecies.blackcap -> listOf(PetElement.light)
    }
