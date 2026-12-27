package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.core.time.systemNowMillis
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.CampaignStart
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity

/**
 * Activar el **modo de pruebas** (PetController.startTestMode). Se entra directamente a elegir **por qué jefe se va**
 * (de entrada, el siguiente de la partida [gameState]), como quien mete el código de un nivel: al tocar uno se ve la
 * partida que se tendría al llegar a él (CampaignStart), y el botón de abajo empieza ahí. El otro botón es el modo con
 * **todo desbloqueado** ([onPick] con null). Nada de lo que se haga se guarda.
 */
@Composable
fun TestModeDialog(gameState: GameStateEntity, onPick: (node: Int?) -> Unit, onDismiss: () -> Unit) {
    val points = CampaignStart.points
    // Tras el último jefe, la campaña terminada.
    val nodes = remember { points.map { it.index } + CampaignCatalog.nodes.size }
    val current = remember { nodes.indexOfFirst { it >= gameState.campaignProgress }.coerceAtLeast(0) }
    var picked by remember { mutableStateOf(current) }
    GameDialog(
        onDismiss = onDismiss,
        title = "¿Por qué jefe vas?",
        maxWidth = 760.dp,
        scrollable = false,
        actions = {
            WoodButton("Todo desbloqueado", { onPick(null) }, icon = GameIcon.Star, debug = true)
            WoodButton("Empezar", { onPick(nodes[picked]) }, icon = GameIcon.Combat, debug = true)
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val list: @Composable (Modifier) -> Unit = { modifier -> BossList(nodes.size, picked, current, { picked = it }, modifier) }
            val summary: @Composable (Modifier) -> Unit = { modifier -> StartSummary(gameState, nodes[picked], modifier) }
            // En vertical no caben al lado: la lista encima del resumen.
            if (maxWidth >= 520.dp) {
                Row(Modifier.height(270.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    list(Modifier.weight(1f).fillMaxHeight())
                    summary(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    list(Modifier.fillMaxWidth().height(250.dp))
                    summary(Modifier.fillMaxWidth().height(250.dp))
                }
            }
        }
    }
}

/** Los jefes de la campaña, en orden, y al final la campaña terminada: [picked], el elegido; [current], el de la partida de verdad. */
@Composable
private fun BossList(count: Int, picked: Int, current: Int, onPick: (Int) -> Unit, modifier: Modifier) {
    LazyColumn(modifier, rememberLazyListState((picked - 1).coerceAtLeast(0)), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(count) { i ->
            val point = CampaignStart.points.getOrNull(i)
            val shape = RoundedCornerShape(10.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(GameUi.Raised)
                    .then(if (i == picked) Modifier.border(2.dp, GameUi.Gold, shape) else Modifier)
                    .clickable { onPick(i) }.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (point == null) {
                    GameIconImage(GameIcon.Star, 40.dp)
                    Text("Campaña terminada", style = GameUi.text(14.sp), modifier = Modifier.weight(1f))
                } else {
                    val species = CampaignCatalog.bossSpecies(point.level)
                    BirdFrame(species, 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text("Jefe ${point.level + 1}" + if (i == current) " · vas por aquí" else "", style = GameUi.text(14.sp))
                        Text("${species.label} · ${CampaignCatalog.levels[point.level].name}", style = GameUi.noteText(12.sp), maxLines = 1)
                    }
                    GameIconImage(species.element.gameIcon, 26.dp)
                }
            }
        }
    }
}

/** La partida que se tendría al llegar al punto [node] de la campaña: el equipo con sus niveles, lo aprendido y lo desbloqueado. */
@Composable
private fun StartSummary(gameState: GameStateEntity, node: Int, modifier: Modifier) {
    val now = remember { systemNowMillis() }
    val state = remember(node) { CampaignStart.at(gameState, node, now) { it.label } }
    Column(modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("Así estaría tu partida", style = GameUi.debugText(14.sp))
        for (pair in state.pets.chunked(2)) {
            Row(Modifier.fillMaxWidth()) {
                for (pet in pair) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        PetShield(pet, 28.dp)
                        BirdFrame(pet.species, 30.dp)
                        Text(pet.name, style = GameUi.bodyText(13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        val skills = state.pets.sumOf { it.progression.learnedSkillIds.size }
        val upgrades = state.pets.sumOf { pet -> pet.progression.learnedUpgrades.values.sumOf { it.size } }
        SummaryLine(GameIcon.Skills, "Habilidades aprendidas", "$skills")
        SummaryLine(GameIcon.Star, "Mejoras aprendidas", "$upgrades")
        SummaryLine(GameIcon.FeatherAir, "Plumas en la bolsa", "${state.feathers.sumOf { it.count }}")
        SummaryLine(GameIcon.Coin, "Oro", "${state.gold}")
        SummaryLine(GameIcon.Cards, "Especies", "${GameRules.unlockedSpecies(state).size} de ${PetSpecies.adults.size}")
        SummaryLine(GameIcon.Biome, "Biomas", "${state.unlockedBiomes.size} de ${Biome.entries.size}")
        Text("No se guarda nada: al salir de las pruebas vuelve tu partida.", style = GameUi.debugText(12.sp))
    }
}

/** Una línea del resumen: icono, qué es y cuánto. */
@Composable
private fun SummaryLine(icon: GameIcon, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        GameIconImage(icon, 20.dp)
        Text(label, style = GameUi.bodyText(13.sp), modifier = Modifier.weight(1f))
        Text(value, style = GameUi.text(13.sp))
    }
}
