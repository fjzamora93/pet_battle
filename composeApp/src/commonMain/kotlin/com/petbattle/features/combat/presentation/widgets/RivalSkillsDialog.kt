package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.layout.Arrangement
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.GameIcon
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.SkillGrid
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity

/**
 * Modos de prueba y solo básicos: el jugador elige las habilidades del rival en la cuadrícula,
 * de cualquier elemento. Tocar una de las columnas 0 a 3 la pone como automática; de la 4 o la 5,
 * como manual (tocar otra vez la manual elegida la quita). Sin [allowManual] (solo básicos) solo
 * se elige la automática. Empieza con una elección al azar; "Al azar" sortea otra. "Empezar"
 * devuelve la elección ([onStart]) y la X de arriba vuelve a elegir el modo ([onBack]).
 */
@Composable
fun RivalSkillsDialog(
    onStart: (auto: PetSkillEntity, manual: PetSkillEntity?) -> Unit,
    onBack: () -> Unit,
    allowManual: Boolean = true,
) {
    val initial = remember { DuelSetup.randomOpponentSkills() }
    var auto by remember { mutableStateOf(initial.first) }
    var manual by remember { mutableStateOf<PetSkillEntity?>(initial.second.takeIf { allowManual }) }

    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            // Seis casillas más el icono de la fila caben en el ancho disponible.
            val tile = ((maxWidth - 80.dp) / 6).coerceIn(36.dp, 52.dp)
            WoodPanel {
                Column(
                    Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        Text("Habilidades del rival", style = GameUi.text(18.sp), modifier = Modifier.align(Alignment.Center))
                        WoodIconButton(GameIcon.Close, "Volver", onBack, Modifier.align(Alignment.CenterEnd), size = 36.dp)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (allowManual) "Toca una de las columnas 0 a 3 para la automática y una de la 4 o la 5 para la manual."
                        else "Solo básicos: toca una de las columnas 0 a 3 para su automática.",
                        style = GameUi.text(12.sp, GameUi.Gold), textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    SkillGrid(
                        tile = tile,
                        selected = null,
                        enabled = { allowManual || PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.AUTO_SLOT },
                        slotOf = { skill ->
                            when (skill) {
                                auto -> PetSkillsCatalog.AUTO_SLOT
                                manual -> PetSkillsCatalog.MANUAL_SLOT
                                else -> null
                            }
                        },
                        onSelect = { skill ->
                            if (PetSkillsCatalog.slotOf(skill) == PetSkillsCatalog.AUTO_SLOT) auto = skill
                            else if (allowManual) manual = if (skill == manual) null else skill
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (allowManual) "1. ${auto.name}   ·   2. ${manual?.name ?: "sin manual"}" else "Automática: ${auto.name}",
                        style = GameUi.text(14.sp), textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WoodButton("Al azar", {
                            val (a, m) = DuelSetup.randomOpponentSkills()
                            auto = a
                            manual = m.takeIf { allowManual }
                        })
                        WoodButton("Empezar", { onStart(auto, manual) })
                    }
                }
            }
        }
    }
}
