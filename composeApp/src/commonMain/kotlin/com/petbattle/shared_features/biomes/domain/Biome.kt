package com.petbattle.shared_features.biomes.domain

/**
 * Ecosistema donde puede vivir una especie. Cada bioma tiene su fondo (ver BiomeCatalog).
 * Los valores se persisten por nombre, así que renombrar uno es una migración.
 */
enum class Biome {
    /** Bosque caducifolio con árboles grandes. */
    woodland,

    /** Pradera abierta de colinas suaves. */
    grassland,

    /** Alta montaña con cumbres nevadas. */
    mountain,

    /** Bosque de coníferas. */
    coniferForest,

    /** Prado con flores y árboles dispersos. */
    meadow,

    /** Tundra helada bajo la aurora. */
    tundra,

    /** Tierras altas rocosas. */
    highlands,

    /** Costa de acantilados. */
    coast,
}

/**
 * Biomas que ya se pueden jugar: de momento, solo la pradera (el bosque también tiene su fondo
 * por capas, pero queda bloqueado por ahora). El resto aparecen como "próximamente": no se pueden
 * comprar ni visitar, y las mascotas que vivían en ellos se mudan a la pradera al cargar
 * (GameRules.migrate).
 */
val Biome.isPlayable: Boolean get() = this == Biome.grassland
