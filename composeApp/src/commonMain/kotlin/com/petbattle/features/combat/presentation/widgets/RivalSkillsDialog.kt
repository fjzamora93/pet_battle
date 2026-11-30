package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.layout.Arrangement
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
 * Modo de prueba: el jugador elige las dos habilidades del rival en la cuadrícula, de cualquier
 * elemento. Tocar una de las columnas 0 a 3 la pone como automática; de la 4 o la 5, como
 * manual (tocar otra vez la manual elegida la quita). Empieza con una pareja al azar;
 * "Al azar" sortea otra. "Empezar" devuelve la elección ([onStart]).
 */
@Composable
fun RivalSkillsDialog(onStart: (auto: PetSkillEntity, manual: PetSkillEntity?) -> Unit) {
    val initial = remember { DuelSetup.randomOpponentSkills() }
    var auto by remember { mutableStateOf(initial.first) }
    var manual by remember { mutableStateOf<PetSkillEntity?>(initial.second) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            // Seis casillas más el icono de la fila caben en el ancho disponible.
            val tile = ((maxWidth - 80.dp) / 6).coerceIn(36.dp, 52.dp)
            WoodPanel {
                Column(
                    Modifier.padding(12.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Habilidades del rival", style = GameUi.text(18.sp))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Toca una de las columnas 0 a 3 para la automática y una de la 4 o la 5 para la manual.",
                        style = GameUi.text(12.sp, GameUi.Gold), textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    SkillGrid(
                        tile = tile,
                        selected = null,
                        enabled = { true },
                        slotOf = { skill ->
                            when (skill) {
                                auto -> PetSkillsCatalog.AUTO_SLOT
                                manual -> PetSkillsCatalog.MANUAL_SLOT
                                else -> null
                            }
                        },
                        onSelect = { skill ->
                            if (PetSkillsCatalog.slotOf(skill) == PetSkillsCatalog.AUTO_SLOT) auto = skill
                            else manual = if (skill == manual) null else skill
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "1. ${auto.name}   ·   2. ${manual?.name ?: "sin manual"}",
                        style = GameUi.text(14.sp), textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        WoodButton("Al azar", {
                            val (a, m) = DuelSetup.randomOpponentSkills()
                            auto = a
                            manual = m
                        })
                        WoodButton("Empezar", { onStart(auto, manual) })
                    }
                }
            }
        }
    }
}
