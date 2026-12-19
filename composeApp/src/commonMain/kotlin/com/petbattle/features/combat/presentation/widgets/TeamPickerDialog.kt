package com.petbattle.features.combat.presentation.widgets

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
import androidx.compose.ui.window.DialogProperties
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.DuelFlyer
import com.petbattle.features.combat.presentation.game.DuelSide
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Antes del combate, en una misma pantalla: a la izquierda, **tu rival** ([rival]: su ficha, la
 * misma de la barra lateral del duelo, y las mejoras de sus habilidades); a la derecha, **tu
 * equipo**: se tocan las mascotas en el orden en que saldrán a luchar (hasta DuelSetup.MAX_TEAM);
 * tocar una elegida la quita (y las de detrás suben un puesto). Empieza con [initial] elegidas
 * (en el combate, ninguna: la seleccionada en el bioma no tiene por qué luchar).
 * El play empieza con las elegidas, en orden ([onStart]); la X vuelve ([onBack]).
 */
@Composable
fun TeamPickerDialog(
    pets: List<PetEntity>,
    initial: List<PetEntity>,
    rival: DuelFighter,
    referenceModel: Boolean,
    /** Si hay oleadas, cuántas y de cuántos rivales (se ve debajo de la ficha del rival). */
    waveNote: String? = null,
    onStart: (List<PetEntity>) -> Unit,
    onBack: () -> Unit,
) {
    val team = remember { mutableStateListOf<PetEntity>().apply { addAll(initial.take(DuelSetup.MAX_TEAM)) } }
    // Para la ficha (no lucha: es solo para verlo).
    val rivalFlyer = remember(rival) { DuelFlyer(rival, DuelSide.Opponent, 0.0, 0.0) }
    val rivalHit = remember(rival) {
        val stats = rival.stats
        DuelBalance.HIT_DAMAGE * (if (stats.maxDamage <= 0.0) 1.0 else (stats.damage / stats.maxDamage).coerceIn(0.0, 1.0))
    }
    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        WoodPanel(Modifier.padding(12.dp)) {
          Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            // Tu rival.
            Column(Modifier.width(DuelSidebarWidth + 20.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Tu rival", style = GameUi.text(18.sp))
                Spacer(Modifier.height(6.dp))
                FighterCard(rivalFlyer, rivalHit, isPlayer = false, referenceModel = referenceModel)
                waveNote?.let {
                    Text(it, style = GameUi.text(11.sp, GameUi.Gold), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                }
                for (skill in rival.skills) {
                    val upgrades = rival.upgrades[skill.id].orEmpty()
                    if (upgrades.isEmpty()) continue
                    Text(
                        "${skill.name}: " + upgrades.joinToString(", ") { it.label },
                        style = GameUi.text(11.sp, GameUi.Gold), textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            // Tu equipo.
            Column(Modifier.widthIn(max = 360.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth()) {
                    Text("Tu equipo", style = GameUi.text(18.sp), modifier = Modifier.align(Alignment.CenterStart))
                    WoodIconButton(GameIcon.Close, "Volver", onBack, Modifier.align(Alignment.CenterEnd), size = 36.dp)
                }
                Text(
                    "Toca tus mascotas en el orden en que lucharán (hasta ${DuelSetup.MAX_TEAM}). Cuando una cae, sale la siguiente.",
                    style = GameUi.text(11.sp, GameUi.Gold), textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (pet in pets) {
                        val place = team.indexOf(pet)
                        PetRow(pet, place.takeIf { it >= 0 }?.plus(1), enabled = place >= 0 || team.size < DuelSetup.MAX_TEAM) {
                            if (place >= 0) team.removeAt(place) else if (team.size < DuelSetup.MAX_TEAM) team.add(pet)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                WoodIconButton(GameIcon.Play, "Empezar", if (team.isEmpty()) null else ({ onStart(team.toList()) }), size = 72.dp)
            }
          }
        }
    }
}

/** Nombre corto de cada mejora. */
private val SkillUpgrade.label: String
    get() = when (this) {
        SkillUpgrade.speed -> "velocidad"
        SkillUpgrade.size -> "tamaño"
        SkillUpgrade.range -> "alcance"
        SkillUpgrade.bounce -> "rebote"
        SkillUpgrade.breaking -> "romper"
        SkillUpgrade.plate -> "placa"
        SkillUpgrade.chance -> "probabilidad"
        SkillUpgrade.steadfast -> "sin enfriamiento"
        SkillUpgrade.coolingTouch -> "choque en enfriamiento"
    }

/** Una mascota de la lista: su nombre, especie y nivel; si está en el equipo, su puesto ([place]). */
@Composable
private fun PetRow(pet: PetEntity, place: Int?, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .widthIn(min = 260.dp)
            .clip(shape)
            .background(if (place != null) GameUi.WoodDark else GameUi.Inset)
            .border(2.dp, if (place != null) GameUi.Gold else GameUi.Outline, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(if (place != null) GameUi.Gold else Color(0x33FFFFFF)),
            contentAlignment = Alignment.Center,
        ) {
            Text(place?.toString() ?: "", style = GameUi.text(13.sp, GameUi.WoodDark))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(pet.name, style = GameUi.text(14.sp, if (enabled) Color.White else Color(0x80FFFFFF)))
            Text("${pet.species.label} · nivel ${pet.progression.level}", style = GameUi.text(11.sp, Color(0xFFE8DCC8)))
        }
    }
}
