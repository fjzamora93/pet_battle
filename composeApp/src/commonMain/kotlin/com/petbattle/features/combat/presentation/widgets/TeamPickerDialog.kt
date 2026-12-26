package com.petbattle.features.combat.presentation.widgets

import com.petbattle.design_system.components.TutorialTarget
import com.petbattle.design_system.components.ArrowSide
import com.petbattle.design_system.components.tutorialPointer
import com.petbattle.design_system.components.LocalTutorialTargets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.petbattle.core.ui.gameDialogProperties
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.PlayButton
import com.petbattle.design_system.components.FullScreenPanel
import com.petbattle.design_system.components.PetPicker
import com.petbattle.design_system.components.DuelSidebarWidth
import androidx.compose.foundation.layout.fillMaxSize
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.features.combat.presentation.game.DuelFlyer
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.design_system.components.upgradeName
import com.petbattle.shared_features.pet_status.domain.PetCare
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Antes del combate, a **pantalla completa** y sin desplazarse: a la izquierda, **tu rival** ([rivalFor]: su ficha, la
 * misma de la barra lateral del duelo; sus mejoras, debajo del equipo); en el centro, **tu
 * equipo** (PetPicker, con todas a la vista) y, a la derecha, el play: se tocan las mascotas en el orden en que saldrán a luchar (hasta DuelSetup.MAX_TEAM);
 * tocar una elegida la quita (y las de detrás suben un puesto). Empieza con [initial] elegidas
 * (en el combate, ninguna: la seleccionada en el bioma no tiene por qué luchar).
 * El play empieza con las elegidas, en orden ([onStart]); la X vuelve ([onBack]).
 * Cada mascota lleva su nivel y los iconos de los **elementos** que tiene. Con [showCare] (partida
 * normal), arriba se avisa si el equipo elegido se lleva el 50 % de oro de más.
 * [required] (tutorial): una mascota que no se puede quitar. [teamLesson] (tutorial): se enseña que pueden
 * luchar varias, señalando con una flecha otra que añadir antes de empezar.
 */
@Composable
fun TeamPickerDialog(
    pets: List<PetEntity>,
    initial: List<PetEntity>,
    /** El rival para el equipo elegido (en el entrenamiento de pruebas su nivel depende de él). */
    rivalFor: (List<PetEntity>) -> DuelFighter,
    referenceModel: Boolean,
    /** Si hay oleadas, cuántas y de cuántos rivales (se ve debajo de la ficha del rival). */
    waveNote: String? = null,
    showCare: Boolean = false,
    required: String? = null,
    teamLesson: Boolean = false,
    /** Se ha tocado una que no puede luchar por falta de energía (se le puede dar una barra). */
    onExhausted: (PetEntity) -> Unit = {},
    onStart: (List<PetEntity>) -> Unit,
    onBack: () -> Unit,
) {
    val team = remember { mutableStateListOf<PetEntity>().apply { addAll(initial.take(DuelSetup.MAX_TEAM)) } }
    // La siguiente que señala el tutorial, hasta que haya más de una (null: ya se puede empezar).
    val suggested = if (teamLesson && team.size < 2) pets.firstOrNull { p -> team.none { it.id == p.id } && GameRules.canFight(p) } else null
    // Cambia (de nivel) si cambia el equipo.
    val rival = rivalFor(team.toList())
    // Para la ficha (no lucha: es solo para verlo).
    val rivalFlyer = remember(rival) { DuelFlyer(rival, DuelSide.Opponent, 0.0, 0.0) }
    val rivalHit = remember(rival) {
        val stats = rival.stats
        DuelBalance.HIT_DAMAGE * (if (stats.maxDamage <= 0.0) 1.0 else (stats.damage / stats.maxDamage).coerceIn(0.0, 1.0))
    }
    Dialog(
        onDismissRequest = onBack,
        properties = gameDialogProperties(dismissOnClickOutside = false),
    ) {
        FullScreenPanel(
            onBack,
            action = {
                PlayButton(
                    if (team.isEmpty()) null else ({ onStart(team.toList()) }),
                    Modifier.tutorialPointer(TutorialTarget.play in LocalTutorialTargets.current && suggested == null, ArrowSide.left), size = 104.dp,
                )
            },
        ) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Tu rival.
                Column(Modifier.width(DuelSidebarWidth + 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedText("Tu rival", GameUi.title(20.sp))
                    // Sin caja propia: sobre una superficie oscura, para que se lea sobre la madera.
                    InsetPanel(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) {
                        FighterCard(rivalFlyer, rivalHit, isPlayer = false, referenceModel = referenceModel)
                    }
                    waveNote?.let { InsetPanel(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) { Text(it, style = GameUi.bodyText(13.sp, GameUi.Gold)) } }
                }
                // Tu equipo: todas tus mascotas, a la vista.
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedText("Tu equipo (${team.size}/${DuelSetup.MAX_TEAM})", GameUi.title(20.sp))
                    InsetPanel(Modifier.fillMaxWidth().weight(1f)) {
                        if (teamLesson) Text("Pueden luchar varios: si uno cae, sale el siguiente. ¡Añade a otro!", style = GameUi.bodyText(14.sp, GameUi.Gold))
                        // Solo se avisa si hay premio; a quién le falta algo ya se ve en su casilla.
                        if (showCare && team.isNotEmpty() && team.all { PetCare.isWellCared(it.needs) }) {
                            Text("♥ Equipo bien cuidado: +50 % de oro", style = GameUi.noteText(13.sp, Color(0xFFFF7FA0)))
                        }
                        PetPicker(
                            pets,
                            isSelected = { pet -> team.any { it.id == pet.id } },
                            onPick = { pet ->
                                val place = team.indexOfFirst { it.id == pet.id }
                                if (!GameRules.canFight(pet)) onExhausted(pet)
                                else if (place >= 0) { if (pet.id != required) team.removeAt(place) } else if (team.size < DuelSetup.MAX_TEAM) team.add(pet)
                            },
                            Modifier.fillMaxWidth().weight(1f),
                            placeOf = { pet -> team.indexOfFirst { it.id == pet.id }.takeIf { it >= 0 }?.plus(1) },
                            // Dormida o sin energía no pelea: sale apagada, con el motivo (GameRules.canFight).
                            enabled = { pet -> GameRules.canFight(pet) && (team.size < DuelSetup.MAX_TEAM || team.any { it.id == pet.id }) },
                            pointed = { it.id == suggested?.id },
                        )
                    }
                    // Las mejoras del rival, a lo ancho: así su ficha cabe entera.
                    val upgraded = rival.skills.filter { rival.upgrades[it.id].orEmpty().isNotEmpty() }
                    if (upgraded.isNotEmpty()) {
                        InsetPanel(Modifier.fillMaxWidth(), padding = PaddingValues(horizontal = 8.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (skill in upgraded) {
                                Text(
                                    "${skill.name}: " + rival.upgrades[skill.id].orEmpty().joinToString(", ") { upgradeName(it, skill).replaceFirstChar(Char::lowercase) },
                                    style = GameUi.noteText(12.sp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
