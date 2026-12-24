package com.petbattle.design_system.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.resources.Res
import com.petbattle.resources.decoy_1
import com.petbattle.resources.decoy_2
import com.petbattle.resources.decoy_3
import com.petbattle.resources.decoy_boss
import com.petbattle.resources.decoy_fire
import com.petbattle.resources.decoy_ice
import com.petbattle.resources.decoy_lead
import com.petbattle.resources.decoy_mirror
import com.petbattle.resources.decoy_nest
import com.petbattle.resources.decoy_paper
import com.petbattle.resources.decoy_shadow
import com.petbattle.resources.decoy_stone
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource

/**
 * La hoja de dibujo de cada tipo de señuelo (el fichero de DecoyKind.sheet): la usan el minijuego y los
 * rivales de los escenarios intermedios de la campaña (DuelFighter.look).
 */
val DecoyKind.image: DrawableResource
    get() = when (this) {
        DecoyKind.wood -> Res.drawable.decoy_1
        DecoyKind.iron -> Res.drawable.decoy_2
        DecoyKind.steel -> Res.drawable.decoy_3
        DecoyKind.ice -> Res.drawable.decoy_ice
        DecoyKind.flame -> Res.drawable.decoy_fire
        DecoyKind.stone -> Res.drawable.decoy_stone
        DecoyKind.shadow -> Res.drawable.decoy_shadow
        DecoyKind.paper -> Res.drawable.decoy_paper
        DecoyKind.lead -> Res.drawable.decoy_lead
        DecoyKind.nest -> Res.drawable.decoy_nest
        DecoyKind.mirror -> Res.drawable.decoy_mirror
        DecoyKind.boss -> Res.drawable.decoy_boss
    }

/** El primer frame de la hoja de un tipo de señuelo, de [size] de lado. */
@Composable
fun DecoyKindPortrait(kind: DecoyKind, size: Dp, modifier: Modifier = Modifier) {
    val sheet = imageResource(kind.image)
    Canvas(modifier.size(size)) {
        drawImage(
            sheet,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(BirdSheet.FRAME_SIZE, BirdSheet.FRAME_SIZE),
            dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt()),
            filterQuality = FilterQuality.Medium,
        )
    }
}
