package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import com.petbattle.shared_features.pet_species.domain.PetSpecies

/**
 * Silueta negra de una especie aún bloqueada: el dibujo de [species] todo en negro. Por defecto, una
 * genérica (la misma para todas, sin pistas: el diálogo del huevo); la tienda de especies enseña la
 * de cada una.
 */
@Composable
fun BirdSilhouette(size: Dp, modifier: Modifier = Modifier, species: PetSpecies = PetSpecies.sparrow) {
    Box(
        modifier
            .size(size)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                // Todo lo dibujado, en negro.
                drawRect(Color.Black, blendMode = BlendMode.SrcIn)
            },
    ) {
        BirdFrame(species, size)
    }
}
