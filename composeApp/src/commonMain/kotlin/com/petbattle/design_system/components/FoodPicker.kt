package com.petbattle.design_system.components

import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.petbattle.core.ui.gameDialogProperties
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_food.presentation.label

/** Comidas por fila del menú (7 comidas: 4 arriba y 3 abajo, centradas). */
private const val FOODS_PER_ROW = 4

/** En pantallas estrechas (reloj) van de dos en dos, con scroll. */
private const val FOODS_PER_ROW_NARROW = 2
private val NarrowScreen = 360.dp

/** Lado máximo de cada casilla (en pantallas pequeñas encoge para caber). */
private val TileSide = 104.dp
private val TileGap = 10.dp

/**
 * Menú de comidas al pulsar "Alimentar": un modal con casillas cuadradas de madera en dos
 * filas. La elegida se queda en la mano para dejarla en el suelo. Muestra todas: averiguar qué
 * le gusta a cada especie forma parte del juego. Cada casilla lleva lo que cuesta cada ración
 * ([price]; null o 0: gratis, sin precio) y, si hay manjares guardados ([rareTreats]), sale también
 * el manjar con cuántos quedan. Con [only] (el tutorial), solo se puede elegir esa comida.
 */
@Composable
fun FoodPickerSheet(
    onPicked: (Food) -> Unit,
    onDismiss: () -> Unit,
    price: (Food) -> Int? = { null },
    rareTreats: Int = 0,
    only: Food? = null,
) {
    // Sin el ancho máximo por defecto de los diálogos, que recortaría la primera fila.
    Dialog(onDismissRequest = onDismiss, properties = gameDialogProperties()) {
        BoxWithConstraints(Modifier.safeDrawingPadding(), contentAlignment = Alignment.Center) {
            val narrow = maxWidth < NarrowScreen
            val perRow = if (narrow) FOODS_PER_ROW_NARROW else FOODS_PER_ROW
            // Panel (16 dp de margen interior + 6 dp de borde) y un respiro a cada lado.
            val available = maxWidth - (10.dp + 6.dp + 8.dp) * 2 - TileGap * (perRow - 1)
            val side = minOf(TileSide, available / perRow)
            WoodPanel {
                Column(
                    Modifier.padding(10.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedText(
                            "¿Qué comida?",
                            GameUi.title(if (narrow) 16.sp else 20.sp),
                            Modifier.padding(end = 12.dp),
                        )
                        WoodIconButton(GameIcon.Close, "Cerrar", onDismiss, size = if (narrow) 32.dp else 40.dp)
                    }
                    val foods = Food.shop + if (rareTreats > 0) listOf(Food.rareTreat) else emptyList()
                    for (row in foods.chunked(perRow)) {
                        Row(Modifier.padding(top = TileGap), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                            row.forEach { food ->
                                val note = if (food == Food.rareTreat) "× $rareTreats" else price(food)?.let { if (it > 0) "$it oro" else "Gratis" }
                                FoodTile(
                                    food, side, note, enabled = only == null || food == only,
                                    modifier = if (food == only) Modifier.tutorialTarget(TutorialTarget.food, ArrowSide.right) else Modifier,
                                ) { onPicked(food) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Casilla cuadrada: icono grande, el nombre y [note] (el precio) debajo, sobre una superficie oscura (se lee bien). */
@Composable
private fun FoodTile(food: Food, side: Dp, note: String?, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.35f)
            .size(side)
            .clip(shape)
            .background(GameUi.Surface)
            .border(3.dp, GameUi.Outline, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GameIconImage(food.icon, side * (if (note != null) 0.4f else 0.48f), contentDescription = food.label)
            Text(
                food.label,
                style = GameUi.text(13.sp),
                maxLines = if (note != null) 1 else 2,
                lineHeight = 13.sp,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            note?.let { Text(it, style = GameUi.text(12.sp, GameUi.Gold), maxLines = 1) }
        }
    }
}
