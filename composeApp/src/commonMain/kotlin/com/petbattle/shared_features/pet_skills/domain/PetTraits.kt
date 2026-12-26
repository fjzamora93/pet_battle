package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.rarity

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
        PetSpecies.wagtail -> PetElement.light
        PetSpecies.hoopoe -> PetElement.earth
        PetSpecies.redKite -> PetElement.blood
        PetSpecies.shrike -> PetElement.blood
        PetSpecies.sparrow -> PetElement.earth
        PetSpecies.woodpecker -> PetElement.electric
        PetSpecies.longTailedTit -> PetElement.light
        PetSpecies.warbler -> PetElement.darkness
        PetSpecies.robin -> PetElement.fire
        PetSpecies.waxbill -> PetElement.fire
        PetSpecies.swift -> PetElement.electric
        PetSpecies.goldfinch -> PetElement.fire
        PetSpecies.chiffchaff -> PetElement.air
        PetSpecies.blackbird -> PetElement.darkness
        PetSpecies.flamingo -> PetElement.water
        PetSpecies.curlew -> PetElement.water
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
        PetSpecies.nuthatch -> PetElement.earth
    }

/**
 * Elementos secundarios de cada especie (además del primario, [element]): en la partida normal,
 * una mascota solo puede aprender y usar habilidades de su elemento primario y de los secundarios, y de estos
 * solo hasta [secondaryMaxLevel]. Las épicas y las legendarias tienen **dos**; las demás, uno. El orden importa:
 * el primero es el principal (decide la mejora de nivel 5 de la especie: SpeciesLevels). Todo elemento es el
 * primario de al menos una especie (lo necesitan los jefes de la campaña: CampaignRules).
 */
val PetSpecies.secondaryElements: List<PetElement>
    get() = when (this) {
        PetSpecies.chick -> emptyList()
        PetSpecies.kestrel -> listOf(PetElement.air)
        // El agua fue su elemento primario: así las que ya la sabían la conservan.
        PetSpecies.blueJay -> listOf(PetElement.water, PetElement.earth)
        PetSpecies.magpie -> listOf(PetElement.blood)
        PetSpecies.beeEater -> listOf(PetElement.electric, PetElement.fire)
        PetSpecies.crow -> listOf(PetElement.darkness)
        PetSpecies.whiteDove -> listOf(PetElement.water)
        PetSpecies.kingfisher -> listOf(PetElement.air, PetElement.electric)
        PetSpecies.littleOwl -> listOf(PetElement.earth)
        PetSpecies.swallow -> listOf(PetElement.air)
        PetSpecies.wagtail -> listOf(PetElement.air)
        PetSpecies.hoopoe -> listOf(PetElement.fire, PetElement.light)
        PetSpecies.redKite -> listOf(PetElement.air, PetElement.darkness)
        PetSpecies.shrike -> listOf(PetElement.earth)
        PetSpecies.sparrow -> listOf(PetElement.air)
        PetSpecies.woodpecker -> listOf(PetElement.earth, PetElement.darkness)
        PetSpecies.longTailedTit -> listOf(PetElement.air)
        PetSpecies.warbler -> listOf(PetElement.air)
        PetSpecies.robin -> listOf(PetElement.earth)
        PetSpecies.waxbill -> listOf(PetElement.light, PetElement.blood)
        PetSpecies.swift -> listOf(PetElement.air)
        PetSpecies.goldfinch -> listOf(PetElement.light)
        PetSpecies.chiffchaff -> listOf(PetElement.light)
        PetSpecies.blackbird -> listOf(PetElement.earth)
        PetSpecies.flamingo -> listOf(PetElement.light, PetElement.fire)
        PetSpecies.curlew -> listOf(PetElement.fire)
        PetSpecies.coot -> listOf(PetElement.darkness)
        PetSpecies.blackHeadedGull -> listOf(PetElement.air)
        PetSpecies.nightjar -> listOf(PetElement.air, PetElement.blood)
        PetSpecies.tawnyOwl -> listOf(PetElement.blood, PetElement.air)
        PetSpecies.cattleEgret -> listOf(PetElement.water, PetElement.earth)
        PetSpecies.blackRedstart -> listOf(PetElement.darkness)
        PetSpecies.wallcreeper -> listOf(PetElement.earth, PetElement.air)
        PetSpecies.skylark -> listOf(PetElement.light)
        PetSpecies.peregrineFalcon -> listOf(PetElement.blood, PetElement.electric)
        PetSpecies.goldenOriole -> listOf(PetElement.light, PetElement.water)
        PetSpecies.redLeggedPartridge -> listOf(PetElement.fire)
        PetSpecies.greatBustard -> listOf(PetElement.light, PetElement.air)
        PetSpecies.whiteStork -> listOf(PetElement.air, PetElement.water)
        PetSpecies.bullfinch -> listOf(PetElement.light)
        PetSpecies.beardedVulture -> listOf(PetElement.fire, PetElement.earth)
        PetSpecies.greatTit -> listOf(PetElement.electric)
        PetSpecies.blueTit -> listOf(PetElement.water)
        PetSpecies.crestedTit -> listOf(PetElement.electric)
        PetSpecies.houseMartin -> listOf(PetElement.water)
        PetSpecies.blackcap -> listOf(PetElement.light)
        PetSpecies.nuthatch -> listOf(PetElement.air, PetElement.fire)
    }

/**
 * Hasta qué nivel de habilidad **activa** puede usar de sus elementos secundarios: el de su rareza (común, la 1; legendaria,
 * la 5). La de nivel 6 es solo del elemento primario. Las pasivas no tienen tope (PetSkillsCatalog.canEverUse).
 */
val PetSpecies.secondaryMaxLevel: Int get() = secondaryMaxLevelFor(rarity)

/** Como [PetSpecies.secondaryMaxLevel], con la rareza [tier] de una mascota (las de cría tienen más que su especie: PetEntity.tier). */
fun secondaryMaxLevelFor(tier: Int): Int = tier.coerceAtMost(PetSkillsCatalog.MAX_SECONDARY_LEVEL)
