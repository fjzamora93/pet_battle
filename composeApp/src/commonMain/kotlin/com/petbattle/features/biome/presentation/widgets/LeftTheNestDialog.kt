package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.RarityStars
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.tierLabel
import com.petbattle.features.biome.presentation.nestFarewell
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.LifeEvent

/**
 * Una cría ha crecido y sus padres se van (InheritanceRules): la despedida, su retrato con su rareza y lo que ha
 * heredado de ellos.
 */
@Composable
fun LeftTheNestDialog(event: LifeEvent.LeftTheNest, onDismiss: () -> Unit) {
    GameDialog(onDismiss = onDismiss, title = "¡${event.name} deja el nido!", maxWidth = 460.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BirdFrame(event.species, 84.dp)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${event.species.label} · ${tierLabel(event.tier)}", style = GameUi.text(15.sp, GameUi.Gold))
                    RarityStars(event.tier, 18.dp)
                }
            }
            Text(nestFarewell(event), style = GameUi.bodyText(15.sp), textAlign = TextAlign.Center)
            Text("Su herencia", style = GameUi.text(14.sp, GameUi.Gold))
            Text(
                "Nivel ${event.level} · ${counted(event.skills, "habilidad", "habilidades")} · ${counted(event.upgrades, "mejora", "mejoras")}",
                style = GameUi.bodyText(14.sp), textAlign = TextAlign.Center,
            )
            WoodButton("¡Buen viaje!", onDismiss, icon = GameIcon.Star)
        }
    }
}

/** [n] con su palabra en singular o en plural. */
private fun counted(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"
