package com.petbattle.shared_features.biomes.presentation

import com.petbattle.resources.Res
import com.petbattle.resources.biome_coast
import com.petbattle.resources.biome_coast_background
import com.petbattle.resources.biome_coast_background_wind
import com.petbattle.resources.biome_dehesa
import com.petbattle.resources.biome_dehesa_background
import com.petbattle.resources.biome_grassland
import com.petbattle.resources.biome_grassland_background
import com.petbattle.resources.biome_grassland_background_wind
import com.petbattle.resources.biome_highlands
import com.petbattle.resources.biome_highlands_background
import com.petbattle.resources.biome_mediterranean_forest
import com.petbattle.resources.biome_mediterranean_forest_background
import com.petbattle.resources.biome_riverside
import com.petbattle.resources.biome_riverside_background
import com.petbattle.resources.biome_riverside_background_wind
import com.petbattle.resources.biome_sky
import com.petbattle.resources.biome_steppe
import com.petbattle.resources.biome_steppe_background
import com.petbattle.resources.biome_terrain
import com.petbattle.resources.biome_urban
import com.petbattle.resources.biome_urban_background
import com.petbattle.resources.biome_wetland
import com.petbattle.resources.biome_wetland_background
import com.petbattle.resources.biome_wetland_background_wind
import com.petbattle.resources.biome_wind
import com.petbattle.resources.biome_woodland
import com.petbattle.resources.biome_woodland_background
import com.petbattle.resources.decor_forage_clover
import com.petbattle.resources.decor_forage_grasses
import com.petbattle.resources.decor_grove_atlantic
import com.petbattle.resources.decor_grove_pine
import com.petbattle.resources.decor_water_pond
import com.petbattle.resources.decor_water_pond_map
import com.petbattle.resources.decor_water_stream
import com.petbattle.resources.decor_water_stream_map
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.domain.Forage
import com.petbattle.shared_features.biomes.domain.Grove
import com.petbattle.shared_features.biomes.domain.WaterFeature
import org.jetbrains.compose.resources.DrawableResource

/** Datos de presentación de cada bioma: nombre visible y fondo. */
val Biome.label: String
    get() = when (this) {
        Biome.woodland -> "Bosque atlántico"
        Biome.grassland -> "Pradera"
        Biome.coast -> "Costa"
        Biome.wetland -> "Humedal"
        Biome.highlands -> "Alta montaña"
        Biome.mediterraneanForest -> "Bosque mediterráneo"
        Biome.dehesa -> "Dehesa"
        Biome.steppe -> "Estepa"
        Biome.riverside -> "Ribera"
        Biome.urban -> "Urbano"
    }

/** El bioma en una sola imagen (todas sus capas juntas): el selector de biomas y el fondo del duelo. */
val Biome.background: DrawableResource
    get() = when (this) {
        Biome.woodland -> Res.drawable.biome_woodland
        Biome.grassland -> Res.drawable.biome_grassland
        Biome.coast -> Res.drawable.biome_coast
        Biome.wetland -> Res.drawable.biome_wetland
        Biome.highlands -> Res.drawable.biome_highlands
        Biome.mediterraneanForest -> Res.drawable.biome_mediterranean_forest
        Biome.dehesa -> Res.drawable.biome_dehesa
        Biome.steppe -> Res.drawable.biome_steppe
        Biome.riverside -> Res.drawable.biome_riverside
        Biome.urban -> Res.drawable.biome_urban
    }

/**
 * Lo propio de cada bioma. De atrás adelante, la escena es: el cielo ([BiomeSky]), el [background] (todo lo
 * que no se pisa; quieto salvo lo que marque [wind]), el terreno donde se posan las mascotas ([BiomeTerrain],
 * con la hierba ondeando) y los elementos que elige el jugador (BiomeDecor). El cielo y el terreno son los
 * mismos en todos. Las capas miden lo mismo y encajan en la misma línea de suelo (ver docs/biomas.md).
 */
class BiomeLayers(
    val background: DrawableResource,
    /** Qué se mueve del fondo (ver WindPainter): verde = juncos que ondean, azul = agua que se riza y destella. Null, nada. */
    val wind: DrawableResource? = null,
)

/** Cielo común de todos los biomas. */
val BiomeSky: DrawableResource get() = Res.drawable.biome_sky

/** Terreno común de todos los biomas. */
val BiomeTerrain: DrawableResource get() = Res.drawable.biome_terrain

/** Mapa de viento de la hierba del terreno (ver WindPainter). */
val BiomeWind: DrawableResource get() = Res.drawable.biome_wind

/** Capas propias de cada bioma. */
val Biome.backgroundLayers: BiomeLayers
    get() = when (this) {
        Biome.woodland -> BiomeLayers(Res.drawable.biome_woodland_background)
        Biome.grassland -> BiomeLayers(Res.drawable.biome_grassland_background, Res.drawable.biome_grassland_background_wind)
        Biome.coast -> BiomeLayers(Res.drawable.biome_coast_background, Res.drawable.biome_coast_background_wind)
        Biome.wetland -> BiomeLayers(Res.drawable.biome_wetland_background, Res.drawable.biome_wetland_background_wind)
        Biome.highlands -> BiomeLayers(Res.drawable.biome_highlands_background)
        Biome.mediterraneanForest -> BiomeLayers(Res.drawable.biome_mediterranean_forest_background)
        Biome.dehesa -> BiomeLayers(Res.drawable.biome_dehesa_background)
        Biome.steppe -> BiomeLayers(Res.drawable.biome_steppe_background)
        Biome.riverside -> BiomeLayers(Res.drawable.biome_riverside_background, Res.drawable.biome_riverside_background_wind)
        Biome.urban -> BiomeLayers(Res.drawable.biome_urban_background)
    }

/** Piezas de cada imagen de arboleda y de forraje: celdas iguales en una fila (tools/biome_layers/piezas/exportar.py). */
const val GROVE_CELLS = 5
const val FORAGE_CELLS = 6

val Grove.label: String
    get() = when (this) {
        Grove.pine -> "Pinar"
        Grove.atlantic -> "Atlántico"
    }

val Grove.image: DrawableResource
    get() = when (this) {
        Grove.pine -> Res.drawable.decor_grove_pine
        Grove.atlantic -> Res.drawable.decor_grove_atlantic
    }

val WaterFeature.label: String
    get() = when (this) {
        WaterFeature.pond -> "Estanque"
        WaterFeature.stream -> "Riachuelo"
    }

val WaterFeature.image: DrawableResource
    get() = when (this) {
        WaterFeature.pond -> Res.drawable.decor_water_pond
        WaterFeature.stream -> Res.drawable.decor_water_stream
    }

/** Dónde hay agua en su imagen (azul): se riza y, al tocarla, van a bañarse. */
val WaterFeature.map: DrawableResource
    get() = when (this) {
        WaterFeature.pond -> Res.drawable.decor_water_pond_map
        WaterFeature.stream -> Res.drawable.decor_water_stream_map
    }

val Forage.label: String
    get() = when (this) {
        Forage.grasses -> "Gramíneas"
        Forage.clover -> "Trébol"
    }

val Forage.image: DrawableResource
    get() = when (this) {
        Forage.grasses -> Res.drawable.decor_forage_grasses
        Forage.clover -> Res.drawable.decor_forage_clover
    }
