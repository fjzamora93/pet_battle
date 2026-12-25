package com.petbattle.shared_features.biomes.domain

/**
 * Ecosistema donde puede vivir una especie. Cada bioma tiene su fondo (ver BiomeCatalog).
 * Los valores se persisten por nombre, así que renombrar o quitar uno es una migración (ver
 * LocalPetRepository: los biomas retirados pasan a uno de estos).
 */
enum class Biome {
    /** Bosque atlántico, el del norte: robles, hayas y castaños, húmedo y con niebla entre los montes. */
    woodland,

    /** Bosque mediterráneo cerrado: encinas, alcornoques y pinos, con jaras y romero. */
    mediterraneanForest,

    /** Pradera abierta de colinas suaves, con un lago al fondo. Hace también de campiña: setos, huertas y cultivos. */
    grassland,

    /** Dehesa: pasto con encinas sueltas. */
    dehesa,

    /** Estepa cerealista: llanura seca y sin árboles. */
    steppe,

    /** Ribera: un río con chopos y sauces. */
    riverside,

    /** Humedal: marisma con canales, charcas y juncos. */
    wetland,

    /** Costa: prado sobre una cala, con el mar y acantilados. */
    coast,

    /** Alta montaña: prado alpino entre cumbres nevadas y paredes de roca. */
    highlands,

    /** Urbano: pueblos, parques y jardines. */
    urban,
}
