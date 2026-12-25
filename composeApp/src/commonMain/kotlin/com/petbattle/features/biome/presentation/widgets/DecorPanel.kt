package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.features.biome.presentation.game.Tufts
import com.petbattle.features.biome.presentation.game.drawDecorBehind
import com.petbattle.features.biome.presentation.game.drawLayeredBackdrop
import com.petbattle.features.biome.presentation.game.drawTuft
import com.petbattle.features.biome.presentation.game.previewGround
import com.petbattle.features.biome.presentation.game.rememberBackdropLayers
import com.petbattle.features.biome.presentation.game.rememberDecorImages
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.domain.BiomeDecor
import com.petbattle.shared_features.biomes.domain.Forage
import com.petbattle.shared_features.biomes.domain.Grove
import com.petbattle.shared_features.biomes.domain.WaterFeature
import com.petbattle.shared_features.biomes.presentation.FORAGE_CELLS
import com.petbattle.shared_features.biomes.presentation.GROVE_CELLS
import com.petbattle.shared_features.biomes.presentation.image
import com.petbattle.shared_features.biomes.presentation.label
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.imageResource
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * **Decorar** (pestaña del panel de biomas): poner, quitar y cambiar la arboleda, el agua y el forraje del
 * bioma que se está visitando. Primero, cómo queda; al lado (o debajo), una fila por elemento con sus
 * opciones y "Nada". Tocar una la aplica al momento ([onChange]), gratis.
 */
@Composable
fun DecorPanel(biome: Biome, decor: BiomeDecor, onChange: (BiomeDecor) -> Unit, modifier: Modifier = Modifier) {
    val preview = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DecorPreview(biome, decor)
            Text(biome.label, style = GameUi.text(15.sp), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text("Toca el agua del bioma y tu mascota irá a bañarse.", style = GameUi.noteText(12.sp), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        }
    }
    val options = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DecorRow("Arboleda", Grove.entries, decor.grove, { it.label }, { it.image }, { GROVE_CELLS }) { onChange(decor.copy(grove = it)) }
            DecorRow("Agua", WaterFeature.entries, decor.water, { it.label }, { it.image }, { 1 }) { onChange(decor.copy(water = it)) }
            DecorRow("Forraje", Forage.entries, decor.forage, { it.label }, { it.image }, { FORAGE_CELLS }) { onChange(decor.copy(forage = it)) }
        }
    }
    BoxWithConstraints(modifier) {
        // En pantallas estrechas (el móvil en vertical), una cosa debajo de la otra.
        if (maxWidth < 420.dp) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                preview()
                options()
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { preview() }
                Box(Modifier.weight(1.15f).verticalScroll(rememberScrollState())) { options() }
            }
        }
    }
}

/** El bioma con sus elementos, en quieto y sin mascotas. */
@Composable
private fun DecorPreview(biome: Biome, decor: BiomeDecor) {
    val layers = rememberBackdropLayers(biome)
    val images = rememberDecorImages(decor)
    val shape = RoundedCornerShape(12.dp)
    Canvas(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(shape).border(3.dp, GameUi.Outline, shape).clipToBounds()) {
        drawLayeredBackdrop(layers, 0.0)
        val ground = previewGround(layers)
        drawDecorBehind(images, ground, 0.0)
        images.forage?.let { image -> for (tuft in Tufts) drawTuft(image, tuft, ground, 0.0) }
    }
}

/** Una fila de opciones: "Nada" y cada una de [options]; la elegida ([selected]), con borde dorado. */
@Composable
private fun <T> DecorRow(
    title: String,
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    image: (T) -> DrawableResource,
    cells: (T) -> Int,
    onPick: (T?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = GameUi.text(14.sp, GameUi.Gold))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DecorTile("Nada", selected == null, Modifier.weight(1f), { onPick(null) })
            for (option in options) DecorTile(label(option), selected == option, Modifier.weight(1f), { onPick(option) }, image(option), cells(option))
        }
    }
}

@Composable
private fun DecorTile(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit, image: DrawableResource? = null, cells: Int = 1) {
    val shape = RoundedCornerShape(10.dp)
    val bitmap = image?.let { imageResource(it) }
    Column(
        modifier
            .clip(shape)
            .background(GameUi.Raised)
            .border(if (selected) 3.dp else 2.dp, if (selected) GameUi.Gold else GameUi.SurfaceEdge, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(46.dp), contentAlignment = Alignment.Center) {
            if (bitmap == null) Text("—", style = GameUi.text(20.sp, GameUi.TextMuted))
            else Canvas(Modifier.fillMaxSize()) { drawPieces(bitmap, cells) }
        }
        Text(label, style = GameUi.text(12.sp, if (selected) GameUi.Gold else Color.White), textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** La imagen de un elemento en su casilla: entera si es una sola pieza o, si es una tira, sus primeras piezas juntas. */
private fun DrawScope.drawPieces(image: ImageBitmap, cells: Int) {
    val shown = min(cells, 3)
    val cell = IntSize(image.width / cells, image.height)
    // Las de una tira se solapan, para que se vean grandes.
    val step = if (shown == 1) 0f else 0.62f
    val span = cell.width * (1 + step * (shown - 1))
    val k = min(size.width / span, size.height / cell.height)
    val left = (size.width - span * k) / 2
    val dst = IntSize((cell.width * k).roundToInt(), (cell.height * k).roundToInt())
    for (i in 0 until shown) {
        drawImage(
            image,
            srcOffset = IntOffset(i * cell.width, 0), srcSize = cell,
            dstOffset = IntOffset((left + i * step * cell.width * k).roundToInt(), (size.height - dst.height).roundToInt() / if (shown == 1) 2 else 1),
            dstSize = dst,
            filterQuality = FilterQuality.Medium,
        )
    }
}
