package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.CampaignStart

/**
 * Activar el **modo de pruebas** (PetController.startTestMode): se elige en qué punto de la campaña empezar, justo
 * antes de cada jefe (CampaignStart), o con todo desbloqueado ([onPick] con null). Nada de lo que se haga se guarda.
 */
@Composable
fun TestModeDialog(onPick: (node: Int?) -> Unit, onDismiss: () -> Unit) {
    GameDialog(onDismiss = onDismiss, title = "Modo de pruebas", maxWidth = 460.dp, scrollable = false) {
        Text(
            "No se guarda nada: al desactivarlo vuelve tu partida. ¿Por dónde quieres empezar? Tus mascotas tendrán lo que tocaría a esas alturas; las especies están todas desbloqueadas.",
            style = GameUi.bodyText(13.sp),
        )
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            item { WoodButton("Todo desbloqueado, sin campaña", { onPick(null) }, Modifier.fillMaxWidth(), icon = GameIcon.Star) }
            item { WoodButton("Campaña terminada", { onPick(CampaignCatalog.nodes.size) }, Modifier.fillMaxWidth(), icon = GameIcon.Combat) }
            items(CampaignStart.points.size) { i ->
                val point = CampaignStart.points[i]
                val species = CampaignCatalog.bossSpecies(point.level)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(GameUi.Raised).clickable { onPick(point.index) }.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BirdFrame(species, 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Antes del jefe ${point.level + 1}", style = GameUi.text(14.sp))
                        Text("${species.label} · enseña ${CampaignCatalog.levels[point.level].name}", style = GameUi.noteText(12.sp), maxLines = 1)
                    }
                    GameIconImage(species.element.gameIcon, 26.dp)
                }
            }
        }
    }
}
