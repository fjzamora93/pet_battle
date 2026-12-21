package com.petbattle.shared_features.biomes.presentation

import com.petbattle.resources.Res
import com.petbattle.resources.biome_coast
import com.petbattle.resources.biome_coast_background
import com.petbattle.resources.biome_coast_background_wind
import com.petbattle.resources.biome_coast_terrain
import com.petbattle.resources.biome_grassland
import com.petbattle.resources.biome_grassland_background
import com.petbattle.resources.biome_grassland_background_wind
import com.petbattle.resources.biome_grassland_terrain
import com.petbattle.resources.biome_highlands
import com.petbattle.resources.biome_highlands_background
import com.petbattle.resources.biome_highlands_background_wind
import com.petbattle.resources.biome_highlands_terrain
import com.petbattle.resources.biome_sky
import com.petbattle.resources.biome_wetland
import com.petbattle.resources.biome_wetland_background
import com.petbattle.resources.biome_wetland_background_wind
import com.petbattle.resources.biome_wetland_terrain
import com.petbattle.resources.biome_wind
import com.petbattle.resources.biome_woodland
import com.petbattle.resources.biome_woodland_background
import com.petbattle.resources.biome_woodland_background_wind
import com.petbattle.resources.biome_woodland_terrain
import com.petbattle.shared_features.biomes.domain.Biome
import org.jetbrains.compose.resources.DrawableResource

/** Datos de presentación de cada bioma: nombre visible y fondo. */
val Biome.label: String
    get() = when (this) {
        Biome.woodland -> "Bosque"
        Biome.grassland -> "Pradera"
        Biome.coast -> "Costa"
        Biome.wetland -> "Humedal"
        Biome.highlands -> "Altiplano"
    }

/** El bioma en una sola imagen (todas sus capas juntas): el selector de biomas y el fondo del duelo. */
val Biome.background: DrawableResource
    get() = when (this) {
        Biome.woodland -> Res.drawable.biome_woodland
        Biome.grassland -> Res.drawable.biome_grassland
        Biome.coast -> Res.drawable.biome_coast
        Biome.wetland -> Res.drawable.biome_wetland
        Biome.highlands -> Res.drawable.biome_highlands
    }

/**
 * Fondo por capas de un bioma, de atrás adelante: el cielo ([BiomeSky], común a todos, que avanza
 * sin parar), el [background] (todo lo que no se pisa: cuestas, árboles, agua...; quieto salvo lo
 * que marque [backgroundWind]) y el [terrain] (el suelo plano donde se posan las mascotas, con la
 * hierba ondeando con el viento común, [BiomeWind]). Todas las capas miden lo mismo y su suelo
 * ocupa la misma franja (ver tools/biome_layers/biome_layers.py y docs/biomas.md).
 */
class BiomeLayers(
    val terrain: DrawableResource,
    val background: DrawableResource,
    /**
     * Qué se mueve del fondo (ver WindPainter): rojo = árboles que se mecen, verde = juncos y
     * hierba alta que ondean, azul = agua que se riza y destella. Lo saca biome_layers.py.
     */
    val backgroundWind: DrawableResource,
)

/** Cielo común de todos los biomas. */
val BiomeSky: DrawableResource get() = Res.drawable.biome_sky

/**
 * Mapa de viento común (ver WindPainter): como el suelo de todos los biomas ocupa la misma franja,
 * el mismo mapa sirve para todos. Mueve la hierba del terreno.
 */
val BiomeWind: DrawableResource get() = Res.drawable.biome_wind

/** Capas del fondo de cada bioma. */
val Biome.backgroundLayers: BiomeLayers
    get() = when (this) {
        Biome.grassland -> BiomeLayers(
            terrain = Res.drawable.biome_grassland_terrain,
            background = Res.drawable.biome_grassland_background,
            backgroundWind = Res.drawable.biome_grassland_background_wind,
        )
        Biome.woodland -> BiomeLayers(
            terrain = Res.drawable.biome_woodland_terrain,
            background = Res.drawable.biome_woodland_background,
            backgroundWind = Res.drawable.biome_woodland_background_wind,
        )
        Biome.coast -> BiomeLayers(
            terrain = Res.drawable.biome_coast_terrain,
            background = Res.drawable.biome_coast_background,
            backgroundWind = Res.drawable.biome_coast_background_wind,
        )
        Biome.wetland -> BiomeLayers(
            terrain = Res.drawable.biome_wetland_terrain,
            background = Res.drawable.biome_wetland_background,
            backgroundWind = Res.drawable.biome_wetland_background_wind,
        )
        Biome.highlands -> BiomeLayers(
            terrain = Res.drawable.biome_highlands_terrain,
            background = Res.drawable.biome_highlands_background,
            backgroundWind = Res.drawable.biome_highlands_background_wind,
        )
    }
