package com.petbattle.features.combat.presentation.widgets

import com.petbattle.design_system.components.TutorialTarget
import com.petbattle.design_system.components.ArrowSide
import com.petbattle.design_system.components.tutorialPointer
import com.petbattle.design_system.components.LocalTutorialTargets
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.gameIcon
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.presentation.label
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.petbattle.core.ui.gameDialogProperties
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.PlayButton
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.features.combat.presentation.game.DuelFlyer
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.design_system.components.upgradeName
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.PetCare
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Antes del combate, en una misma pantalla: a la izquierda, **tu rival** ([rivalFor]: su ficha, la
 * misma de la barra lateral del duelo, y las mejoras de sus habilidades); a la derecha, **tu
 * equipo**: se tocan las mascotas en el orden en que saldrán a luchar (hasta DuelSetup.MAX_TEAM);
 * tocar una elegida la quita (y las de detrás suben un puesto). Empieza con [initial] elegidas
 * (en el combate, ninguna: la seleccionada en el bioma no tiene por qué luchar).
 * El play empieza con las elegidas, en orden ([onStart]); la X vuelve ([onBack]).
 * Cada mascota lleva debajo de su especie y su nivel los **elementos** que tiene. Con [showCare] (partida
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
        WoodPanel(Modifier.safeDrawingPadding().padding(4.dp)) {
          Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // Tu rival.
            Column(Modifier.width(DuelSidebarWidth + 20.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                OutlinedText("Tu rival", GameUi.title(20.sp))
                Spacer(Modifier.height(6.dp))
                // Sin caja propia: sobre una superficie oscura, para que se lea sobre la madera.
                InsetPanel(Modifier.fillMaxWidth(), padding = PaddingValues(6.dp)) {
                    FighterCard(rivalFlyer, rivalHit, isPlayer = false, referenceModel = referenceModel)
                }
                // Las oleadas y las mejoras del rival, sobre una superficie oscura para que se lean.
                val upgraded = rival.skills.filter { rival.upgrades[it.id].orEmpty().isNotEmpty() }
                if (waveNote != null || upgraded.isNotEmpty()) {
                    InsetPanel(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        waveNote?.let { Text(it, style = GameUi.bodyText(13.sp, GameUi.Gold)) }
                        for (skill in upgraded) {
                            Text(
                                "${skill.name}: " + rival.upgrades[skill.id].orEmpty().joinToString(", ") { upgradeName(it, skill).replaceFirstChar(Char::lowercase) },
                                style = GameUi.noteText(13.sp),
                            )
                        }
                    }
                }
            }
            // Tu equipo.
            Column(Modifier.widthIn(max = 360.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth()) {
                    OutlinedText("Tu equipo (${team.size}/${DuelSetup.MAX_TEAM})", GameUi.title(20.sp), Modifier.align(Alignment.CenterStart))
                    WoodIconButton(GameIcon.Close, "Volver", onBack, Modifier.align(Alignment.CenterEnd), size = 36.dp)
                }
                Spacer(Modifier.height(6.dp))
                InsetPanel(Modifier.weight(1f, fill = false)) {
                    if (teamLesson) Text("Pueden luchar varios: si uno cae, sale el siguiente. ¡Añade a otro!", style = GameUi.bodyText(14.sp, GameUi.Gold))
                    if (showCare && team.isNotEmpty()) {
                        // Solo se avisa si hay premio; a quién le falta algo ya se ve en su fila.
                        if (team.all { PetCare.isWellCared(it.needs) }) {
                            Text("♥ Equipo bien cuidado: +50 % de oro", style = GameUi.noteText(13.sp, Color(0xFFFF7FA0)))
                        }
                    }
                  Column(
                    // En el tutorial, sitio a la derecha para la flecha (el desplazamiento recorta lo que sale).
                    Modifier.verticalScroll(rememberScrollState()).then(if (teamLesson) Modifier.padding(top = 6.dp, bottom = 6.dp, start = 6.dp, end = 60.dp) else Modifier),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    for (pet in pets) {
                        val place = team.indexOfFirst { it.id == pet.id }
                        // Dormida o sin energía no pelea: sale apagada, con el motivo (GameRules.canFight).
                        val fit = GameRules.canFight(pet)
                        PetRow(pet, place.takeIf { it >= 0 }?.plus(1), enabled = fit && (place >= 0 || team.size < DuelSetup.MAX_TEAM), Modifier.tutorialPointer(pet == suggested, ArrowSide.right), exhausted = GameRules.isExhausted(pet)) {
                            if (!fit) onExhausted(pet)
                            else if (place >= 0) { if (pet.id != required) team.removeAt(place) } else if (team.size < DuelSetup.MAX_TEAM) team.add(pet)
                        }
                    }
                  }
                }
                Spacer(Modifier.height(10.dp))
                PlayButton(if (team.isEmpty()) null else ({ onStart(team.toList()) }), Modifier.tutorialPointer(TutorialTarget.play in LocalTutorialTargets.current && suggested == null, ArrowSide.left), size = 96.dp)
            }
          }
        }
    }
}

/**
 * Una mascota de la lista: su nombre, especie y nivel y, debajo, sus elementos; si está en el equipo, su
 * puesto ([place]); si no puede luchar ahora, por qué (y, si es por estar [exhausted], el rayo de la barra de energía).
 */
@Composable
private fun PetRow(pet: PetEntity, place: Int?, enabled: Boolean, modifier: Modifier = Modifier, exhausted: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .widthIn(min = 260.dp)
            .clip(shape)
            .background(GameUi.Raised)
            .border(2.dp, if (place != null) GameUi.Gold else GameUi.SurfaceEdge, shape)
            // Sin energía también se puede tocar: se le ofrece una barra.
            .clickable(enabled = enabled || exhausted, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(if (place != null) GameUi.Gold else Color(0x33FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            Text(place?.toString() ?: "", style = GameUi.ink(14.sp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(pet.name, style = GameUi.text(15.sp, if (enabled) GameUi.TextLight else GameUi.TextMuted))
            Text("${pet.species.label} · nivel ${pet.progression.level}", style = GameUi.noteText(13.sp))
            // Sus elementos: el primario y los secundarios.
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (element in PetSkillsCatalog.typesOf(pet.progression)) {
                    GameIconImage(element.gameIcon, 20.dp)
                    Text(element.label, style = GameUi.noteText(13.sp), modifier = Modifier.padding(end = 6.dp))
                }
            }
            GameRules.whyCantFight(pet)?.let { Text(it, style = GameUi.noteText(12.sp, GameUi.TextMuted)) }
        }
        if (exhausted) GameIconImage(GameIcon.Energy, 30.dp, Modifier.padding(start = 8.dp), "Dar una barra de energía")
    }
}
