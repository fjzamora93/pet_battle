package com.petbattle.design_system.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import com.petbattle.core.ui.drawSpriteFrame
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.BirdAnimation
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.shared_features.pet_species.presentation.spriteScale
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource

/**
 * Un frame nítido y ampliado de la hoja de [species] (por defecto, el primero de [animation]:
 * de pie, de frente). Las especies pequeñas (el polluelo) se dibujan más pequeñas, apoyadas
 * abajo y centradas.
 */
@Composable
fun BirdFrame(
    species: PetSpecies,
    size: Dp,
    modifier: Modifier = Modifier,
    animation: BirdAnimation = BirdAnimation.Idle,
    frame: Int = 0,
    /** Hoja con la que se dibuja: la de su especie o, p. ej., la de referencia (BirdSheet.sheet). */
    sheet: DrawableResource = species.sheet,
) {
    val image = imageResource(sheet)
    Canvas(modifier.size(size)) {
        val side = this.size.width * species.spriteScale
        val origin = Offset((this.size.width - side) / 2, this.size.height - side)
        val (column, row) = animation.cell(frame)
        drawSpriteFrame(image, BirdSheet.FRAME_SIZE, column, row, origin, side, filterQuality = BirdSheet.FILTER)
    }
}
