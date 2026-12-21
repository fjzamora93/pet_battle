package com.petbattle.shared_features.biomes.domain

/**
 * Ecosistema donde puede vivir una especie. Cada bioma tiene su fondo (ver BiomeCatalog).
 * Los valores se persisten por nombre, así que renombrar o quitar uno es una migración (ver
 * LocalPetRepository: los biomas retirados pasan a uno de estos).
 */
enum class Biome {
    /** Bosque con árboles grandes y un sendero. */
    woodland,

    /** Pradera abierta de colinas suaves, con un lago al fondo. */
    grassland,

    /** Costa: prado sobre una cala, con el mar y pinos. */
    coast,

    /** Humedal: marisma con canales, charcas y juncos. */
    wetland,

    /** Altiplano: prado alpino entre cumbres nevadas. */
    highlands,
}
