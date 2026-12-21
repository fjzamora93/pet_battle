package com.petbattle.shared_features.biomes.presentation

import com.petbattle.resources.Res
import com.petbattle.resources.biome_coast
import com.petbattle.resources.biome_conifer_forest
import com.petbattle.resources.biome_grassland
import com.petbattle.resources.biome_grassland_background
import com.petbattle.resources.biome_grassland_background_wind
import com.petbattle.resources.biome_grassland_terrain
import com.petbattle.resources.biome_highlands
import com.petbattle.resources.biome_meadow
import com.petbattle.resources.biome_mountain
import com.petbattle.resources.biome_sky
import com.petbattle.resources.biome_tundra
import com.petbattle.resources.biome_wind
import com.petbattle.resources.biome_woodland
import com.petbattle.resources.biome_woodland_back
import com.petbattle.resources.biome_woodland_sky
import com.petbattle.resources.biome_woodland_terrain
import com.petbattle.shared_features.biomes.domain.Biome
import org.jetbrains.compose.resources.DrawableResource

/** Datos de presentación de cada bioma: nombre visible y fondo. */
val Biome.label: String
    get() = when (this) {
        Biome.woodland -> "Bosque"
        Biome.grassland -> "Pradera"
        Biome.mountain -> "Montaña"
        Biome.coniferForest -> "Bosque de coníferas"
        Biome.meadow -> "Prado"
        Biome.tundra -> "Tundra"
        Biome.highlands -> "Tierras altas"
        Biome.coast -> "Costa"
    }

val Biome.background: DrawableResource
    get() = when (this) {
        Biome.woodland -> Res.drawable.biome_woodland
        Biome.grassland -> Res.drawable.biome_grassland
        Biome.mountain -> Res.drawable.biome_mountain
        Biome.coniferForest -> Res.drawable.biome_conifer_forest
        Biome.meadow -> Res.drawable.biome_meadow
        Biome.tundra -> Res.drawable.biome_tundra
        Biome.highlands -> Res.drawable.biome_highlands
        Biome.coast -> Res.drawable.biome_coast
    }

/**
 * Fondo por capas de un bioma, de atrás adelante: el cielo ([sky], común a todos los biomas, que
 * avanza sin parar), el [background] (todo lo que no se pisa: cuestas, árboles, agua...; quieto
 * salvo lo que marque [backgroundWind]) y el [terrain] (el suelo plano donde se posan las mascotas; con viento, si lo lleva). Todas las
 * capas de los biomas ilustrados miden lo mismo y su suelo ocupa la misma franja (ver
 * tools/biome_layers/biome_layers.py y docs/biomas.md).
 */
class BiomeLayers(
    val terrain: DrawableResource,
    val background: DrawableResource,
    /** Capas ilustradas (no pixel art): se dibujan suavizadas al escalarlas. */
    val smooth: Boolean = true,
    /** Si la hierba del terreno ondea con el mapa de viento común ([BiomeWind]). */
    val wind: Boolean = true,
    /** El cielo: el común ([BiomeSky]) salvo en los biomas aún sin rehacer. */
    val sky: DrawableResource = BiomeSky,
    /**
     * Lado, en píxeles de la imagen, de cada píxel del dibujo en las capas de pixel art (el bosque
     * está dibujado a 4x4): lo que se pinta por código encima (los charcos) usa la misma cuadrícula.
     */
    val artPixel: Int = 1,
    /**
     * Qué se mueve del fondo (ver WindPainter): rojo = árboles que se mecen, azul = agua que se riza
     * y destella. Null = fondo quieto. Lo saca tools/biome_layers/biome_layers.py.
     */
    val backgroundWind: DrawableResource? = null,
)

/** Cielo común de todos los biomas ilustrados. */
val BiomeSky: DrawableResource get() = Res.drawable.biome_sky

/**
 * Mapa de viento común (ver WindPainter): como el suelo de todos los biomas ocupa la misma franja,
 * el mismo mapa sirve para todos. Solo mueve la hierba del terreno.
 */
val BiomeWind: DrawableResource get() = Res.drawable.biome_wind

/** Capas del fondo si el bioma las tiene; si no, se dibuja [background] entero. */
val Biome.backgroundLayers: BiomeLayers?
    get() = when (this) {
        Biome.grassland -> BiomeLayers(
            terrain = Res.drawable.biome_grassland_terrain,
            background = Res.drawable.biome_grassland_background,
            backgroundWind = Res.drawable.biome_grassland_background_wind,
        )
        // Aún en pixel art y con su propio cielo, hasta rehacerlo en el estilo de la pradera.
        Biome.woodland -> BiomeLayers(
            terrain = Res.drawable.biome_woodland_terrain,
            background = Res.drawable.biome_woodland_back,
            smooth = false,
            wind = false,
            sky = Res.drawable.biome_woodland_sky,
            artPixel = 4,
        )
        else -> null
    }
