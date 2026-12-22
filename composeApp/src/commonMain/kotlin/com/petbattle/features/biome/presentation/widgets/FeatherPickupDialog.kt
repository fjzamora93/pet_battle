package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.alpha
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.FeatherSlot
import com.petbattle.design_system.components.featherRarityLabel
import com.petbattle.design_system.components.rarityColor
import com.petbattle.design_system.components.rarityTint
import com.petbattle.design_system.components.GameDialog
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.presentation.label

/**
 * La pluma que se acaba de recoger del suelo, en grande y ya con el marco de su rareza (como en la
 * bolsa), con la X de arriba para cerrar. Debajo, su rareza (su nombre y sus estrellas, del color
 * de la rareza), de qué elemento es y quién la ha soltado ([giver]).
 */
@Composable
fun FeatherPickupDialog(feather: FeatherEntity, giver: String, onDismiss: () -> Unit) {
    GameDialog(onDismiss = onDismiss, maxWidth = 280.dp) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FeatherSlot(feather, count = null, size = 132.dp)
            // Su rareza: el nombre y las estrellas en su color (encendidas las que tiene, apagadas las que no).
            Text(featherRarityLabel(feather.rarity), style = GameUi.text(18.sp, rarityColor(feather.rarity)))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val tint = rarityTint(feather.rarity)
                for (i in SpeciesRarity.MIN..SpeciesRarity.MAX) {
                    GameIconImage(GameIcon.Star, 26.dp, Modifier.alpha(if (i <= feather.rarity) 1f else 0.25f), colorFilter = tint)
                }
            }
            Text(
                "Pluma de ${feather.element.label.lowercase()} · de $giver",
                style = GameUi.bodyText(15.sp),
                textAlign = TextAlign.Center,
            )
        }
    }
}
