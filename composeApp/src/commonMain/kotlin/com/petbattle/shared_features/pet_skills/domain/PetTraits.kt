package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_species.domain.PetSpecies

/** Elemento clásico de una mascota. Determina las habilidades propias del elemento. */
enum class PetElement { fire, air, electric, water, earth, blood, darkness, light }

/** Tipo (alineamiento) de una mascota. Determina las habilidades propias del tipo. */
enum class PetType { light, darkness, elemental }

/**
 * Elemento de cada especie (determina sus habilidades de elemento). El del polluelo no se usa:
 * no combate, y al crecer toma el de su especie adulta.
 */
val PetSpecies.element: PetElement
    get() = when (this) {
        PetSpecies.chick -> PetElement.earth
        PetSpecies.kestrel -> PetElement.fire
        PetSpecies.blueJay -> PetElement.water
        PetSpecies.magpie -> PetElement.earth
        PetSpecies.beeEater -> PetElement.air
        PetSpecies.crow -> PetElement.darkness
        PetSpecies.whiteDove -> PetElement.light
    }

/** Todos son elementales salvo el cuervo (oscuridad) y la paloma blanca (luz). */
val PetSpecies.type: PetType
    get() = when (this) {
        PetSpecies.crow -> PetType.darkness
        PetSpecies.whiteDove -> PetType.light
        else -> PetType.elemental
    }
