package com.petbattle.shared_features.biomes.domain

/**
 * Ecosistema donde puede vivir una especie. Cada bioma tiene su fondo (ver BiomeCatalog).
 * Los valores se persisten por nombre, así que renombrar o quitar uno es una migración (ver
 * LocalPetRepository: los biomas retirados pasan a uno de estos).
 */
enum class Biome {
    /** Bosque atlántico, el del norte: robles, hayas y castaños, húmedo y con un sendero. */
    woodland,

    /** Bosque mediterráneo cerrado: encinas, alcornoques y pinos, con jaras y romero. De momento, con el fondo del atlántico. */
    mediterraneanForest,

    /** Pradera abierta de colinas suaves, con un lago al fondo. Hace también de campiña: setos, huertas y cultivos. */
    grassland,

    /** Dehesa: pasto con encinas sueltas. De momento, con el fondo de la pradera. */
    dehesa,

    /** Estepa cerealista: llanura seca y sin árboles. De momento, con el fondo del humedal. */
    steppe,

    /** Ribera: un río con chopos y sauces. De momento, con el fondo de la pradera. */
    riverside,

    /** Humedal: marisma con canales, charcas y juncos. */
    wetland,

    /** Costa: prado sobre una cala, con el mar y pinos. */
    coast,

    /** Alta montaña: prado alpino entre cumbres nevadas y paredes de roca. */
    highlands,

    /** Urbano: pueblos, parques y jardines. De momento, con el fondo del bosque atlántico. */
    urban,
}
