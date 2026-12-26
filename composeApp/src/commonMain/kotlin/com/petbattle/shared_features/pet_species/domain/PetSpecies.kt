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

    /** Zarapito real: limícola parda de pico largo y curvo (hoja pet_zarapito). Sustituye al ánade real (`mallard`). */
    curlew,

    /** Focha común: casi negra de pico blanco (hoja pet_focha). */
    coot,

    /** Gaviota reidora (hoja pet_gaviota). */
    blackHeadedGull,

    /** Chotacabras europeo: nocturno, de plumaje críptico (hoja pet_chotacabras). */
    nightjar,

    /** Cárabo común: rapaz nocturna (hoja pet_carabo). */
    tawnyOwl,

    /** Garza bueyera (hoja pet_garza: blanca y canela, estilizada, con las patas largas y el pico amarillo). */
    cattleEgret,

    /** Colirrojo tizón: gris oscuro, de cola naranja (hoja pet_colirrojo). */
    blackRedstart,

    /** Treparriscos: gris, con las alas carmín (hoja pet_treparriscos). */
    wallcreeper,

    /** Alondra común: parda y rayada, con una crestita (hoja pet_alondra). */
    skylark,

    /** Halcón peregrino: pizarra, con la bigotera negra (hoja pet_halcon). */
    peregrineFalcon,

    /** Oropéndola: amarilla de alas negras (hoja pet_oropendola). */
    goldenOriole,

    /** Perdiz roja: con el babero blanco y los flancos barrados (hoja pet_perdiz). */
    redLeggedPartridge,

    /** Avutarda: la más pesada de las que vuelan (hoja pet_avutarda). */
    greatBustard,

    /** Cigüeña blanca: zancuda de pico y patas rojos (hoja pet_ciguena). */
    whiteStork,

    /** Camachuelo: de pecho rosado y capirote negro (hoja pet_camachuelo). */
    bullfinch,

    /** Quebrantahuesos: buitre de pecho anaranjado y barbas negras (hoja pet_quebrantahuesos). */
    beardedVulture,

    /** Carbonero común: amarillo, con la corbata negra (hoja pet_carbonero). */
    greatTit,

    /** Herrerillo común: azul y amarillo (hoja pet_herrerillo). */
    blueTit,

    /** Herrerillo capuchino: con la cresta de punta, blanca y negra (hoja pet_capuchino). */
    crestedTit,

    /** Avión común: azul negruzco por encima, blanco por debajo y en el obispillo (hoja pet_avion). */
    houseMartin,

    /** Curruca capirotada: gris olivácea, con el capirote negro (hoja pet_curruca_capirotada). */
    blackcap,

    /** Trepador azul: azul grisáceo y de vientre anaranjado, con el antifaz negro (hoja pet_trepador). */
    nuthatch;

    // Las especies retiradas (cardenal, ampelis, carbonero americano, pinzón, colibrí, petirrojo americano, zorzal y
    // chucao) se convierten al cargar una partida en una de estas (ver LocalPetRepository).

    companion object {
        /** Especies en las que puede convertirse un polluelo. */
        val adults: List<PetSpecies> get() = entries.filter { it != chick }
    }
}

val PetSpecies.isChick: Boolean get() = this == PetSpecies.chick

/**
 * Biomas donde vive cada especie (al menos uno por especie, y todo bioma tiene al menos una
 * especie). El primero es el suyo por defecto (donde nace si no se dice otro).
 */
val PetSpecies.biomes: List<Biome>
    get() = when (this) {
        PetSpecies.chick -> Biome.entries.toList()
        PetSpecies.blueJay -> listOf(Biome.woodland, Biome.mediterraneanForest, Biome.dehesa, Biome.urban)
        PetSpecies.crow -> listOf(Biome.grassland, Biome.woodland, Biome.mediterraneanForest, Biome.dehesa, Biome.steppe, Biome.coast, Biome.highlands)
        PetSpecies.magpie -> listOf(Biome.grassland, Biome.urban, Biome.dehesa, Biome.riverside, Biome.steppe)
        PetSpecies.beeEater -> listOf(Biome.dehesa, Biome.riverside, Biome.grassland, Biome.steppe)
        PetSpecies.whiteDove -> listOf(Biome.urban, Biome.coast, Biome.grassland, Biome.steppe)
        PetSpecies.kestrel -> listOf(Biome.grassland, Biome.urban, Biome.steppe, Biome.dehesa, Biome.coast, Biome.highlands)
        PetSpecies.kingfisher -> listOf(Biome.riverside, Biome.wetland, Biome.coast)
        PetSpecies.littleOwl -> listOf(Biome.dehesa, Biome.steppe, Biome.grassland, Biome.mediterraneanForest)
        PetSpecies.swallow -> listOf(Biome.grassland, Biome.urban, Biome.wetland, Biome.riverside, Biome.dehesa, Biome.coast)
        PetSpecies.wagtail -> listOf(Biome.riverside, Biome.urban, Biome.grassland, Biome.wetland, Biome.coast, Biome.highlands)
        PetSpecies.hoopoe -> listOf(Biome.dehesa, Biome.grassland, Biome.urban, Biome.mediterraneanForest)
        PetSpecies.redKite -> listOf(Biome.grassland, Biome.dehesa, Biome.steppe, Biome.mediterraneanForest, Biome.highlands)
        PetSpecies.shrike -> listOf(Biome.dehesa, Biome.mediterraneanForest, Biome.grassland, Biome.steppe)
        PetSpecies.sparrow -> listOf(Biome.urban, Biome.grassland, Biome.dehesa, Biome.steppe, Biome.coast)
        PetSpecies.woodpecker -> listOf(Biome.woodland, Biome.mediterraneanForest, Biome.dehesa, Biome.riverside, Biome.urban)
        PetSpecies.longTailedTit -> listOf(Biome.woodland, Biome.riverside, Biome.mediterraneanForest, Biome.urban)
        PetSpecies.warbler -> listOf(Biome.mediterraneanForest, Biome.dehesa, Biome.urban, Biome.coast)
        // En la pradera también: es el pájaro del primer jefe y se cría en el tutorial.
        PetSpecies.robin -> listOf(Biome.woodland, Biome.grassland, Biome.urban, Biome.riverside, Biome.mediterraneanForest, Biome.dehesa)
        PetSpecies.waxbill -> listOf(Biome.wetland, Biome.riverside, Biome.grassland)
        PetSpecies.swift -> listOf(Biome.urban, Biome.grassland, Biome.coast, Biome.highlands)
        PetSpecies.goldfinch -> listOf(Biome.grassland, Biome.urban, Biome.dehesa, Biome.steppe, Biome.riverside, Biome.mediterraneanForest)
        PetSpecies.chiffchaff -> listOf(Biome.woodland, Biome.riverside, Biome.wetland, Biome.urban, Biome.mediterraneanForest)
        PetSpecies.blackbird -> listOf(Biome.urban, Biome.woodland, Biome.grassland, Biome.riverside, Biome.mediterraneanForest, Biome.dehesa)
        PetSpecies.flamingo -> listOf(Biome.wetland, Biome.coast)
        PetSpecies.curlew -> listOf(Biome.wetland, Biome.coast, Biome.grassland)
        PetSpecies.coot -> listOf(Biome.wetland, Biome.riverside, Biome.urban)
        // Y en la pradera (sigue a los tractores en los campos): el pájaro del tercer jefe.
        PetSpecies.blackHeadedGull -> listOf(Biome.coast, Biome.wetland, Biome.grassland, Biome.urban, Biome.riverside)
        PetSpecies.nightjar -> listOf(Biome.mediterraneanForest, Biome.woodland, Biome.dehesa, Biome.grassland)
        PetSpecies.tawnyOwl -> listOf(Biome.woodland, Biome.mediterraneanForest, Biome.riverside, Biome.urban, Biome.dehesa)
        PetSpecies.cattleEgret -> listOf(Biome.wetland, Biome.grassland, Biome.dehesa, Biome.riverside)
        PetSpecies.blackRedstart -> listOf(Biome.urban, Biome.highlands, Biome.coast)
        PetSpecies.wallcreeper -> listOf(Biome.highlands, Biome.coast)
        PetSpecies.skylark -> listOf(Biome.steppe, Biome.grassland, Biome.coast, Biome.highlands)
        PetSpecies.peregrineFalcon -> listOf(Biome.coast, Biome.highlands, Biome.urban, Biome.wetland)
        PetSpecies.goldenOriole -> listOf(Biome.riverside, Biome.dehesa, Biome.mediterraneanForest, Biome.woodland, Biome.grassland)
        PetSpecies.redLeggedPartridge -> listOf(Biome.steppe, Biome.grassland, Biome.dehesa, Biome.mediterraneanForest)
        PetSpecies.greatBustard -> listOf(Biome.steppe, Biome.dehesa)
        PetSpecies.whiteStork -> listOf(Biome.urban, Biome.dehesa, Biome.grassland, Biome.wetland, Biome.riverside)
        PetSpecies.bullfinch -> listOf(Biome.woodland, Biome.grassland, Biome.highlands, Biome.riverside, Biome.urban)
        PetSpecies.beardedVulture -> listOf(Biome.highlands)
        PetSpecies.greatTit -> listOf(Biome.woodland, Biome.grassland, Biome.mediterraneanForest, Biome.dehesa, Biome.riverside, Biome.urban)
        PetSpecies.blueTit -> listOf(Biome.woodland, Biome.grassland, Biome.mediterraneanForest, Biome.dehesa, Biome.riverside, Biome.urban)
        PetSpecies.crestedTit -> listOf(Biome.mediterraneanForest, Biome.highlands, Biome.woodland)
        PetSpecies.houseMartin -> listOf(Biome.urban, Biome.grassland, Biome.coast, Biome.highlands, Biome.riverside)
        PetSpecies.blackcap -> listOf(Biome.woodland, Biome.riverside, Biome.urban, Biome.mediterraneanForest, Biome.dehesa)
        PetSpecies.nuthatch -> listOf(Biome.woodland, Biome.mediterraneanForest, Biome.dehesa, Biome.riverside)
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
        PetSpecies.curlew -> listOf(Food.worms, Food.insects)
        PetSpecies.coot -> listOf(Food.seeds, Food.insects)
        PetSpecies.blackHeadedGull -> listOf(Food.fish, Food.carrion, Food.worms)
        PetSpecies.nightjar -> listOf(Food.insects)
        PetSpecies.tawnyOwl -> listOf(Food.carrion, Food.worms, Food.insects)
        PetSpecies.cattleEgret -> listOf(Food.insects, Food.worms, Food.fish)
        PetSpecies.blackRedstart -> listOf(Food.insects, Food.fruit)
        PetSpecies.wallcreeper -> listOf(Food.insects, Food.worms)
        PetSpecies.skylark -> listOf(Food.seeds, Food.insects)
        PetSpecies.peregrineFalcon -> listOf(Food.carrion)
        PetSpecies.goldenOriole -> listOf(Food.fruit, Food.insects)
        PetSpecies.redLeggedPartridge -> listOf(Food.seeds, Food.insects)
        PetSpecies.greatBustard -> listOf(Food.seeds, Food.insects)
        PetSpecies.whiteStork -> listOf(Food.insects, Food.worms, Food.fish)
        PetSpecies.bullfinch -> listOf(Food.seeds, Food.fruit)
        PetSpecies.beardedVulture -> listOf(Food.carrion)
        PetSpecies.greatTit -> listOf(Food.insects, Food.seeds, Food.nuts)
        PetSpecies.blueTit -> listOf(Food.insects, Food.seeds)
        PetSpecies.crestedTit -> listOf(Food.insects, Food.seeds)
        PetSpecies.houseMartin -> listOf(Food.insects)
        PetSpecies.blackcap -> listOf(Food.fruit, Food.insects)
        PetSpecies.nuthatch -> listOf(Food.nuts, Food.insects, Food.seeds)
    }

/**
 * Rareza de cada especie, de [SpeciesRarity.MIN] (común) a [SpeciesRarity.MAX] (legendaria): la
 * rareza ya no es de cada mascota (al azar), sino de su especie. Dentro de cada elemento primario
 * va de la más común a la más rara (el mismo orden que los jefes de la campaña,
 * CampaignCatalog.bossOrder), con todas las rarezas en cada elemento y una sola legendaria. Decide lo fácil que es conseguirla
 * al crecer un polluelo ([SpeciesRarity.growthWeight]). El polluelo cuenta como común. Ver
 * docs/reglas-de-cuidado.md.
 */
val PetSpecies.rarity: Int
    get() = when (this) {
        PetSpecies.chick -> 1
        // Fuego
        PetSpecies.robin -> 1
        PetSpecies.greatTit -> 1
        PetSpecies.blackRedstart -> 2
        PetSpecies.goldfinch -> 2
        PetSpecies.kestrel -> 3
        PetSpecies.wallcreeper -> 4
        PetSpecies.waxbill -> 5
        // Aire
        PetSpecies.houseMartin -> 1
        PetSpecies.skylark -> 2
        PetSpecies.chiffchaff -> 3
        PetSpecies.peregrineFalcon -> 4
        PetSpecies.beeEater -> 5
        // Electricidad
        PetSpecies.blueTit -> 1
        PetSpecies.swift -> 2
        PetSpecies.swallow -> 3
        PetSpecies.goldenOriole -> 4
        PetSpecies.blueJay -> 4
        PetSpecies.woodpecker -> 5
        // Agua
        PetSpecies.blackHeadedGull -> 1
        PetSpecies.coot -> 2
        PetSpecies.curlew -> 3
        PetSpecies.kingfisher -> 4
        PetSpecies.flamingo -> 5
        // Tierra
        PetSpecies.sparrow -> 1
        PetSpecies.redLeggedPartridge -> 2
        PetSpecies.magpie -> 3
        PetSpecies.crestedTit -> 3
        PetSpecies.greatBustard -> 4
        PetSpecies.nuthatch -> 4
        PetSpecies.hoopoe -> 5
        // Luz
        PetSpecies.whiteDove -> 1
        PetSpecies.wagtail -> 2
        PetSpecies.longTailedTit -> 3
        PetSpecies.cattleEgret -> 4
        PetSpecies.whiteStork -> 5
        // Oscuridad
        PetSpecies.blackbird -> 1
        PetSpecies.blackcap -> 2
        PetSpecies.warbler -> 2
        PetSpecies.littleOwl -> 3
        PetSpecies.tawnyOwl -> 4
        PetSpecies.nightjar -> 5
        // Sangre
        PetSpecies.crow -> 1
        PetSpecies.bullfinch -> 2
        PetSpecies.shrike -> 3
        PetSpecies.beardedVulture -> 4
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
