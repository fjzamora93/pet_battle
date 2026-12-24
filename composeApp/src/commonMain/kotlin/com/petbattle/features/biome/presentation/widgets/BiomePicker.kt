package com.petbattle.features.biome.presentation.widgets

import com.petbattle.design_system.components.GameDialog
import androidx.compose.foundation.layout.width
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.features.biome.presentation.game.drawBiomeBackdrop
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.presentation.background
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import org.jetbrains.compose.resources.imageResource

/**
 * Cuadrícula de biomas (pestaña "Biomas" de la tienda). Los comprados muestran cuántas
 * mascotas viven allí y elegirlos viaja a ellos; los que no, el candado y su precio (en oro, o en
 * diamantes el de pago: GameRules.biomeDiamondPrice), y elegirlos intenta comprarlos. Todos se pueden jugar.
 */
@Composable
fun BiomeGrid(gameState: GameStateEntity, onPicked: (Biome) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        // Primero los comprados.
        items(Biome.entries.sortedBy { !gameState.isUnlocked(it) }) { biome ->
            BiomeTile(
                biome = biome,
                petCount = gameState.petsIn(biome).size,
                selected = gameState.currentBiome == biome,
                unlocked = gameState.isUnlocked(biome),
                diamondPrice = GameRules.biomeDiamondPrice(biome),
                affordable = GameRules.canBuyBiome(gameState, biome),
                onClick = { onPicked(biome) },
            )
        }
    }
}

/**
 * **Migrar**: elegir a qué otro bioma se muda [pet], gratis (GameRules.migratePet). Salen los aptos para su
 * especie: tocar uno comprado la muda ([onPick]); uno sin comprar, con su candado y su precio, lleva a
 * comprarlo ([onLocked]).
 */
@Composable
fun MigrateDialog(pet: PetEntity, gameState: GameStateEntity, onPick: (Biome) -> Unit, onLocked: () -> Unit, onDismiss: () -> Unit) {
    val biomes = GameRules.habitatsOf(pet).filter { it != pet.biome }.sortedBy { !gameState.isUnlocked(it) }
    GameDialog(onDismiss = onDismiss, title = "¿A dónde migra ${pet.name}?", maxWidth = 540.dp) {
        if (biomes.isEmpty()) {
            Text("Su especie solo vive en ${pet.biome.label.lowercase()}.", style = GameUi.bodyText(15.sp))
        } else {
            for (row in biomes.chunked(3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (biome in row) {
                        val unlocked = gameState.isUnlocked(biome)
                        Box(Modifier.width(150.dp)) {
                            BiomeTile(
                                biome = biome,
                                petCount = gameState.petsIn(biome).size,
                                selected = false,
                                unlocked = unlocked,
                                diamondPrice = GameRules.biomeDiamondPrice(biome),
                                affordable = GameRules.canBuyBiome(gameState, biome),
                                onClick = { if (unlocked) onPick(biome) else onLocked() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BiomeTile(
    biome: Biome,
    petCount: Int,
    selected: Boolean,
    unlocked: Boolean,
    diamondPrice: Int?,
    affordable: Boolean,
    onClick: () -> Unit,
) {
    val image = imageResource(biome.background)
    // Madera oscura; el bioma actual, con borde dorado.
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .clip(shape)
            .background(GameUi.Surface)
            .border(3.dp, if (selected) GameUi.Gold else GameUi.Outline, shape)
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(8.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp))) {
                    drawBiomeBackdrop(image)
                    // Los bloqueados se ven apagados.
                    if (!unlocked) drawRect(Color(0x99000000))
                }
                if (!unlocked) Icon(Icons.Filled.Lock, contentDescription = "Bloqueado", tint = Color.White, modifier = Modifier.size(32.dp))
            }
            Text(biome.label, style = GameUi.text(15.sp), modifier = Modifier.padding(top = 6.dp))
            if (unlocked) {
                Text(
                    when (petCount) {
                        0 -> "Vacío"
                        1 -> "1 mascota"
                        else -> "$petCount mascotas"
                    },
                    style = GameUi.text(13.sp, if (petCount == 0) GameUi.TextMuted else GameUi.Gold),
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameIconImage(if (diamondPrice != null) GameIcon.Diamond else GameIcon.Coin, 16.dp)
                    Text(
                        " ${diamondPrice ?: GameRules.BIOME_PRICE}",
                        style = GameUi.text(13.sp, if (!affordable) GameUi.TextMuted else if (diamondPrice != null) GameUi.Diamond else GameUi.Gold),
                    )
                }
            }
        }
    }
}
