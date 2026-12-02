package com.petbattle.shared_features.pet_species.domain

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food

/**
 * Qué criatura es la mascota. El jugador nunca la elige: toda mascota nace como [chick]
 * (polluelo) y al crecer se convierte en una especie adulta según su bioma y lo que ha
 * comido (ver GrowthRules). Decide los rasgos naturales (elemento, tipo). Los valores se
 * persisten por nombre, así que renombrar uno es una migración.
 */
enum class PetSpecies {
    /** Polluelo genérico: come de todo, vive en cualquier bioma y no combate. */
    chick,

    /** Arrendajo (euroasiático, pese al nombre heredado: se persiste por nombre). */
    blueJay,

    /** Cuervo. */
    crow,

    /** Urraca. */
    magpie,

    /** Abejaruco. Sustituye a la antigua chara (`stellersJay`, ver LocalPetRepository). */
    beeEater,

    /** Paloma blanca. */
    whiteDove,

    /** Cernícalo: pequeña rapaz de campo abierto. */
    kestrel,

    /** Martín pescador (hoja pet_pescador). */
    kingfisher,

    /** Mochuelo (hoja pet_mochuelo). */
    littleOwl,

    /** Golondrina (hoja pet_golondrina). */
    swallow,

    /** Lavandera blanca (hoja pet_lavandera). */
    wagtail,

    /** Abubilla (hoja pet_abubilla). */
    hoopoe;

    // Las especies retiradas (cardenal, ampelis, carbonero, pinzón, colibrí, petirrojo, zorzal y
    // chucao) se convierten al cargar una partida en una de estas (ver LocalPetRepository).

    companion object {
        /** Especies en las que puede convertirse un polluelo. */
        val adults: List<PetSpecies> get() = entries.filter { it != chick }
    }
}

val PetSpecies.isChick: Boolean get() = this == PetSpecies.chick

/**
 * Biomas donde vive cada especie (al menos uno por especie, y todo bioma tiene al menos una
 * especie). Aproximado: se afinará más adelante.
 */
val PetSpecies.biomes: List<Biome>
    get() = when (this) {
        PetSpecies.chick -> Biome.entries.toList()
        PetSpecies.blueJay -> listOf(Biome.woodland, Biome.coniferForest)
        PetSpecies.crow -> listOf(Biome.grassland, Biome.woodland, Biome.tundra, Biome.coast)
        PetSpecies.magpie -> listOf(Biome.grassland, Biome.highlands)
        PetSpecies.beeEater -> listOf(Biome.meadow, Biome.grassland, Biome.mountain)
        PetSpecies.whiteDove -> listOf(Biome.highlands, Biome.coast)
        PetSpecies.kestrel -> listOf(Biome.grassland, Biome.highlands, Biome.mountain, Biome.coast)
        PetSpecies.kingfisher -> listOf(Biome.grassland, Biome.meadow, Biome.coast)
        PetSpecies.littleOwl -> listOf(Biome.grassland, Biome.highlands)
        PetSpecies.swallow -> listOf(Biome.grassland, Biome.meadow, Biome.coast)
        PetSpecies.wagtail -> listOf(Biome.grassland, Biome.meadow, Biome.coast)
        PetSpecies.hoopoe -> listOf(Biome.grassland, Biome.meadow, Biome.highlands)
    }

/**
 * Comidas que acepta cada especie; cualquier otra la rechaza. Toda comida la acepta al menos
 * una especie.
 */
val PetSpecies.diet: List<Food>
    get() = when (this) {
        PetSpecies.chick -> Food.entries.toList()
        PetSpecies.blueJay -> listOf(Food.nuts, Food.seeds, Food.insects)
        PetSpecies.crow -> listOf(Food.carrion, Food.seeds, Food.insects, Food.worms, Food.nuts)
        PetSpecies.magpie -> listOf(Food.carrion, Food.insects, Food.fruit)
        // El néctar lo comía solo el colibrí: ahora lo acepta el abejaruco (para que toda comida
        // tenga quien la coma).
        PetSpecies.beeEater -> listOf(Food.insects, Food.nectar)
        PetSpecies.whiteDove -> listOf(Food.seeds)
        PetSpecies.kestrel -> listOf(Food.carrion, Food.insects)
        PetSpecies.kingfisher -> listOf(Food.insects, Food.worms)
        PetSpecies.littleOwl -> listOf(Food.insects, Food.worms, Food.carrion)
        PetSpecies.swallow -> listOf(Food.insects)
        PetSpecies.wagtail -> listOf(Food.insects, Food.seeds)
        PetSpecies.hoopoe -> listOf(Food.insects, Food.worms)
    }
