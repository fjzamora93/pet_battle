package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.layout.Arrangement
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.OutlinedText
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.SkillGrid
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.DuelLoadout
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.presentation.label

/**
 * Entrenamientos: el jugador elige las habilidades del rival en la cuadrícula (a la izquierda).
 * Tocar una pasiva la pone como pasiva (tocar otra vez la elegida la quita: **sin pasiva**); una
 * automática (activas de niveles 1, 2 y 3), como automática; una manual (4, 5 y 6), como manual
 * (tocar otra vez la manual elegida la quita). El **doble toque** también quita la pasiva o la
 * manual elegidas (la automática no: siempre hay una). El rival solo usa habilidades de los tipos de su
 * especie, así que la pasiva y la manual solo pueden ser de un elemento que alguna especie tenga
 * junto al de la automática (si al cambiar la automática dejan de valer, se quitan); debajo se ve
 * qué especies pueden salir. Sin [allowManual] (solo básicos) no se elige manual. Empieza con una
 * elección al azar. A la derecha: la X (vuelve a elegir el modo, [onBack]), lo elegido, "Al azar"
 * (sortea otra) y un play grande que empieza ([onStart]).
 */
@Composable
fun RivalSkillsDialog(
    onStart: (DuelLoadout) -> Unit,
    onBack: () -> Unit,
    allowManual: Boolean = true,
    /** Las elegidas la última vez (se recuerdan de un combate a otro); null: al azar. */
    previous: DuelLoadout? = null,
) {
    val initial = remember { previous?.takeIf { it.auto != null } ?: DuelSetup.randomOpponentSkills() }
    var passive by remember { mutableStateOf(initial.passive) }
    var auto by remember { mutableStateOf(initial.auto!!) }
    var manual by remember { mutableStateOf(initial.manual.takeIf { allowManual }) }
    /** Si alguna especie puede llevar [skill] junto con la automática elegida. */
    fun fitsWithAuto(skill: PetSkillEntity) = DuelSetup.speciesUsing(listOf(auto, skill)).isNotEmpty()
    /** Si alguna especie puede llevar todas las elegidas. */
    fun fitsAll(vararg skills: PetSkillEntity?) = DuelSetup.speciesUsing(listOfNotNull(*skills)).isNotEmpty()

    /**
     * Elige [skill] en su hueco: la automática, siempre; la pasiva y la manual, si caben con las
     * demás (tocar otra vez la elegida la quita).
     */
    fun select(skill: PetSkillEntity) {
        when (PetSkillsCatalog.slotOf(skill)) {
            PetSkillsCatalog.AUTO_SLOT -> {
                auto = skill
                if (passive?.let(::fitsWithAuto) == false) passive = null
                if (manual?.let(::fitsWithAuto) == false || !fitsAll(auto, passive, manual)) manual = null
            }
            PetSkillsCatalog.PASSIVE_SLOT -> if (fitsAll(auto, manual, skill)) {
                passive = if (skill == passive) null else skill
            }
            else -> if (allowManual && fitsAll(auto, passive, skill)) {
                manual = if (skill == manual) null else skill
            }
        }
    }

    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            // Ocho casillas más el icono de la fila, la separación de las dos tablas y la columna de
            // la derecha (unos 170 dp).
            val tile = ((maxWidth - 95.dp - 190.dp) / 8).coerceIn(28.dp, 48.dp)
            WoodPanel {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        SkillGrid(
                            tile = tile,
                            selected = null,
                            enabled = {
                                when (PetSkillsCatalog.slotOf(it)) {
                                    PetSkillsCatalog.AUTO_SLOT -> true
                                    PetSkillsCatalog.PASSIVE_SLOT -> fitsAll(auto, manual, it)
                                    else -> allowManual && fitsAll(auto, passive, it)
                                }
                            },
                            slotOf = { skill ->
                                when (skill) {
                                    passive -> PetSkillsCatalog.PASSIVE_SLOT
                                    auto -> PetSkillsCatalog.AUTO_SLOT
                                    manual -> PetSkillsCatalog.MANUAL_SLOT
                                    else -> null
                                }
                            },
                            onSelect = ::select,
                            // Doble toque: quita la elegida (la pasiva o la manual) o elige la que no lo estaba.
                            onDoubleTap = { skill ->
                                when (skill) {
                                    passive -> passive = null
                                    manual -> manual = null
                                    else -> select(skill)
                                }
                            },
                        )
                    }
                    // A la derecha: la X, lo elegido, "Al azar" y el play para empezar.
                    Column(Modifier.width(170.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.fillMaxWidth()) {
                            OutlinedText("Rival", GameUi.title(20.sp), Modifier.align(Alignment.CenterStart))
                            WoodIconButton(GameIcon.Close, "Volver", onBack, Modifier.align(Alignment.CenterEnd), size = 36.dp)
                        }
                        Spacer(Modifier.height(10.dp))
                        InsetPanel(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("1. ${passive?.name ?: "sin pasiva"}", style = GameUi.text(14.sp), textAlign = TextAlign.Center)
                            Text("2. ${auto.name}", style = GameUi.text(14.sp), textAlign = TextAlign.Center)
                            if (allowManual) {
                                Text("3. ${manual?.name ?: "sin manual"}", style = GameUi.text(14.sp), textAlign = TextAlign.Center)
                            }
                            // Qué especies pueden salir con estas habilidades.
                            val species = DuelSetup.speciesUsing(listOfNotNull(passive, auto, manual))
                            Text(
                                species.joinToString(" o ") { it.label },
                                style = GameUi.noteText(13.sp),
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        WoodButton("Al azar", {
                            val random = DuelSetup.randomOpponentSkills()
                            passive = random.passive
                            auto = random.auto!!
                            manual = random.manual.takeIf { allowManual }
                        })
                        Spacer(Modifier.height(16.dp))
                        WoodIconButton(GameIcon.Play, "Empezar", { onStart(DuelLoadout(passive, auto, manual)) }, size = 84.dp)
                    }
                }
            }
        }
    }
}
