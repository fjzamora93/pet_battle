package com.petbattle.shared_features.biomes.domain

import kotlinx.serialization.Serializable

// Lo que se pone y se quita en un bioma, encima de su fondo y del terreno común. Las mismas piezas valen
// para todos los biomas (docs/biomas.md). Los nombres se guardan en la partida: renombrarlos exige migrarla.

/** La arboleda: a la izquierda, al fondo del terreno. */
@Serializable
enum class Grove { pine, atlantic }

/** El agua natural: a la derecha. Sirve para bañarse, como un charco que no se seca. */
@Serializable
enum class WaterFeature { pond, stream }

/** El forraje: matas sueltas repartidas por el terreno. */
@Serializable
enum class Forage { grasses, clover }

/** Los elementos elegidos para un bioma; null, ninguno. Solo adornan (el agua, además, sirve para bañarse) y son gratis. */
@Serializable
data class BiomeDecor(val grove: Grove? = null, val water: WaterFeature? = null, val forage: Forage? = null) {
    companion object {
        /** Lo que trae cada bioma hasta que el jugador lo cambia. */
        fun defaultFor(biome: Biome): BiomeDecor = when (biome) {
            // Sin agua: en el tutorial, que empieza aquí, se aprende a bañar con un charco.
            Biome.grassland -> BiomeDecor(Grove.atlantic, null, Forage.clover)
            Biome.woodland -> BiomeDecor(Grove.atlantic, WaterFeature.stream, Forage.grasses)
            Biome.mediterraneanForest -> BiomeDecor(Grove.pine, null, Forage.grasses)
            Biome.dehesa -> BiomeDecor(null, WaterFeature.pond, Forage.grasses)
            Biome.steppe -> BiomeDecor(null, null, Forage.grasses)
            Biome.riverside -> BiomeDecor(Grove.atlantic, WaterFeature.stream, Forage.clover)
            Biome.wetland -> BiomeDecor(null, WaterFeature.pond, Forage.grasses)
            Biome.coast -> BiomeDecor(Grove.pine, null, Forage.clover)
            Biome.highlands -> BiomeDecor(Grove.pine, WaterFeature.stream, Forage.clover)
            Biome.urban -> BiomeDecor(Grove.atlantic, WaterFeature.pond, Forage.clover)
        }
    }
}
