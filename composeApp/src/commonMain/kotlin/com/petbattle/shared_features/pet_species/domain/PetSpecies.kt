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
    hoopoe,

    /** Milano real: rapaz grande y rojiza (hoja pet_milano). */
    redKite,

    /** Alcaudón común (hoja pet_alcaudon). */
    shrike,

    /** Gorrión común (hoja pet_gorrion). */
    sparrow,

    /** Pito real, el pájaro carpintero verde (hoja pet_carpintero). */
    woodpecker,

    /** Mito (hoja pet_mito). */
    longTailedTit,

    /** Curruca cabecinegra (hoja pet_curruca). */
    warbler,

    /** Petirrojo europeo (hoja pet_petirrojo). */
    robin,

    /** Estrilda común (hoja pet_estrilda). */
    waxbill,

    /** Vencejo común (hoja pet_vencejo). */
    swift,

    /** Jilguero o colorín (hoja pet_jilguero). */
    goldfinch,

    /** Mosquitero común (hoja pet_mosquitero). */
    chiffchaff,

    /** Mirlo común: negro de pico naranja (hoja pet_mirlo). */
    blackbird,

    /** Flamenco común (hoja pet_flamenco). */
    flamingo,

    /** Pato mandarín (hoja pet_mandarin). */
    mandarinDuck,

    /** Focha común: casi negra de pico blanco (hoja pet_focha). */
    coot,

    /** Gaviota reidora (hoja pet_gaviota). */
    blackHeadedGull,

    /** Chotacabras europeo: nocturno, de plumaje críptico (hoja pet_chotacabras). */
    nightjar,

    /** Cárabo común: rapaz nocturna (hoja pet_carabo). */
    tawnyOwl,

    /** Garza bueyera (hoja pet_garza: la única con forma propia, más alta y de patas largas). */
    cattleEgret;

    // Las especies retiradas (cardenal, ampelis, carbonero, pinzón, colibrí, petirrojo americano, zorzal y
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
        PetSpecies.redKite -> listOf(Biome.grassland, Biome.highlands, Biome.mountain)
        PetSpecies.shrike -> listOf(Biome.grassland, Biome.meadow, Biome.highlands)
        PetSpecies.sparrow -> listOf(Biome.grassland, Biome.meadow, Biome.woodland, Biome.coast)
        PetSpecies.woodpecker -> listOf(Biome.woodland, Biome.coniferForest)
        PetSpecies.longTailedTit -> listOf(Biome.woodland, Biome.coniferForest)
        PetSpecies.warbler -> listOf(Biome.meadow, Biome.woodland, Biome.coast)
        PetSpecies.robin -> listOf(Biome.woodland, Biome.coniferForest, Biome.meadow)
        PetSpecies.waxbill -> listOf(Biome.meadow, Biome.coast)
        PetSpecies.swift -> listOf(Biome.grassland, Biome.highlands, Biome.mountain, Biome.coast)
        PetSpecies.goldfinch -> listOf(Biome.grassland, Biome.meadow, Biome.woodland)
        PetSpecies.chiffchaff -> listOf(Biome.woodland, Biome.meadow, Biome.coniferForest)
        PetSpecies.blackbird -> listOf(Biome.woodland, Biome.meadow, Biome.grassland)
        PetSpecies.flamingo -> listOf(Biome.coast)
        PetSpecies.mandarinDuck -> listOf(Biome.woodland, Biome.meadow)
        PetSpecies.coot -> listOf(Biome.meadow, Biome.coast)
        PetSpecies.blackHeadedGull -> listOf(Biome.coast, Biome.tundra)
        PetSpecies.nightjar -> listOf(Biome.meadow, Biome.woodland, Biome.coniferForest, Biome.highlands)
        PetSpecies.tawnyOwl -> listOf(Biome.woodland, Biome.coniferForest)
        PetSpecies.cattleEgret -> listOf(Biome.grassland, Biome.meadow, Biome.coast)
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
        PetSpecies.kingfisher -> listOf(Food.fish, Food.insects, Food.worms)
        PetSpecies.littleOwl -> listOf(Food.insects, Food.worms, Food.carrion)
        PetSpecies.swallow -> listOf(Food.insects)
        PetSpecies.wagtail -> listOf(Food.insects, Food.seeds)
        PetSpecies.hoopoe -> listOf(Food.insects, Food.worms)
        PetSpecies.redKite -> listOf(Food.carrion, Food.fish)
        PetSpecies.shrike -> listOf(Food.insects)
        PetSpecies.sparrow -> listOf(Food.seeds, Food.insects)
        PetSpecies.woodpecker -> listOf(Food.insects, Food.nuts)
        PetSpecies.longTailedTit -> listOf(Food.insects)
        PetSpecies.warbler -> listOf(Food.insects, Food.fruit)
        PetSpecies.robin -> listOf(Food.insects, Food.worms, Food.fruit)
        PetSpecies.waxbill -> listOf(Food.seeds)
        PetSpecies.swift -> listOf(Food.insects)
        PetSpecies.goldfinch -> listOf(Food.seeds)
        PetSpecies.chiffchaff -> listOf(Food.insects)
        PetSpecies.blackbird -> listOf(Food.worms, Food.fruit, Food.insects)
        PetSpecies.flamingo -> listOf(Food.fish)
        PetSpecies.mandarinDuck -> listOf(Food.seeds, Food.nuts, Food.insects)
        PetSpecies.coot -> listOf(Food.seeds, Food.insects)
        PetSpecies.blackHeadedGull -> listOf(Food.fish, Food.carrion, Food.worms)
        PetSpecies.nightjar -> listOf(Food.insects)
        PetSpecies.tawnyOwl -> listOf(Food.carrion, Food.worms, Food.insects)
        PetSpecies.cattleEgret -> listOf(Food.insects, Food.worms, Food.fish)
    }

/**
 * Rareza de cada especie, de [SpeciesRarity.MIN] (común) a [SpeciesRarity.MAX] (legendaria): la
 * rareza ya no es de cada mascota (al azar), sino de su especie. Dentro de cada elemento primario
 * va de la más común a la más rara (el mismo orden que los jefes de la campaña,
 * CampaignCatalog.bossOrder), con una legendaria por elemento. Decide lo fácil que es conseguirla
 * al crecer un polluelo ([SpeciesRarity.growthWeight]). El polluelo cuenta como común. Ver
 * docs/reglas-de-cuidado.md.
 */
val PetSpecies.rarity: Int
    get() = when (this) {
        PetSpecies.chick -> 1
        // Fuego
        PetSpecies.robin -> 1
        PetSpecies.kestrel -> 3
        PetSpecies.waxbill -> 5
        // Aire
        PetSpecies.wagtail -> 1
        PetSpecies.longTailedTit -> 3
        PetSpecies.beeEater -> 5
        // Electricidad
        PetSpecies.swallow -> 1
        PetSpecies.swift -> 3
        PetSpecies.woodpecker -> 5
        // Agua
        PetSpecies.blackHeadedGull -> 1
        PetSpecies.coot -> 1
        PetSpecies.blueJay -> 2
        PetSpecies.kingfisher -> 3
        PetSpecies.mandarinDuck -> 4
        PetSpecies.flamingo -> 5
        // Tierra
        PetSpecies.sparrow -> 1
        PetSpecies.magpie -> 3
        PetSpecies.hoopoe -> 5
        // Luz
        PetSpecies.goldfinch -> 1
        PetSpecies.chiffchaff -> 2
        PetSpecies.cattleEgret -> 3
        PetSpecies.whiteDove -> 5
        // Oscuridad
        PetSpecies.blackbird -> 1
        PetSpecies.warbler -> 2
        PetSpecies.littleOwl -> 3
        PetSpecies.tawnyOwl -> 4
        PetSpecies.nightjar -> 5
        // Sangre
        PetSpecies.crow -> 1
        PetSpecies.shrike -> 3
        PetSpecies.redKite -> 5
    }

/** Límites de la rareza de las especies y su peso al crecer un polluelo. */
object SpeciesRarity {
    const val MIN = 1
    const val MAX = 5

    /**
     * Peso de una especie de rareza [rarity] al sortear en qué crece un polluelo: cuanto más común,
     * más probable (100, 50, 25, 10 y 4).
     */
    fun growthWeight(rarity: Int): Int = when (rarity) {
        1 -> 100
        2 -> 50
        3 -> 25
        4 -> 10
        else -> 4
    }
}
