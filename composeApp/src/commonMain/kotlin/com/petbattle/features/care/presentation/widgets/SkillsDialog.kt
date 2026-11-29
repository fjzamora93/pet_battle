package com.petbattle.features.care.presentation.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.explanation
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import org.jetbrains.compose.resources.painterResource

/** Ancho a partir del cual la cuadrícula y el panel de detalle van uno al lado del otro. */
private val WideLayout = 600.dp

/**
 * Habilidades de combate de [pet]: cuadrícula de 4 x 4 (filas fuego, aire, agua y tierra;
 * columnas de alcance 1 a 4). Solo se pueden equipar las de su elemento; las demás se ven
 * oscurecidas, aunque se puede consultar su descripción. Al tocar una se ve su descripción
 * completa y el botón para equiparla ([onEquip]); la equipada lleva aro dorado. El botón "i"
 * explica qué significa cada alcance.
 */
@Composable
fun SkillsDialog(
    pet: PetEntity,
    onEquip: (String) -> Unit,
    onDismiss: () -> Unit,
    /** Habilidad tocada al abrir (para tests visuales). */
    initialSelected: PetSkillEntity? = null,
) {
    var selected by remember { mutableStateOf(initialSelected) }
    var showInfo by remember { mutableStateOf(false) }
    val equipped = PetSkillsCatalog.basicAttackFor(pet.progression).id

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            val wide = maxWidth >= WideLayout
            val tile = if (wide) 62.dp else 52.dp
            WoodPanel {
                Column(Modifier.padding(12.dp).then(if (wide) Modifier else Modifier.verticalScroll(rememberScrollState()))) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GameIconImage(GameIcon.Skills, 32.dp)
                        Text(
                            "Habilidades de ${pet.name}", style = GameUi.text(18.sp),
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        )
                        WoodIconButton(GameIcon.Info, "Información", {
                            showInfo = !showInfo
                            if (showInfo) selected = null
                        }, size = 38.dp, selected = showInfo)
                        Spacer(Modifier.width(6.dp))
                        WoodIconButton(GameIcon.Close, "Cerrar", onDismiss, size = 38.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    val grid = @Composable {
                        SkillGrid(pet, equipped, selected, tile) { skill ->
                            selected = skill
                            showInfo = false
                        }
                    }
                    val side = @Composable { mod: Modifier ->
                        DetailPanel(pet, equipped, selected, showInfo, onEquip, mod)
                    }
                    if (wide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            grid()
                            side(Modifier.width(250.dp).heightIn(min = tile * 4))
                        }
                    } else {
                        grid()
                        Spacer(Modifier.height(8.dp))
                        side(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

/** Cabecera de columnas (alcance 1 a 4) y una fila por elemento con su icono. */
@Composable
private fun SkillGrid(
    pet: PetEntity,
    equipped: String,
    selected: PetSkillEntity?,
    tile: Dp,
    onSelect: (PetSkillEntity) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(30.dp))
            for (range in SkillRange.entries) {
                Text(
                    "${range.slot}", style = GameUi.text(13.sp, GameUi.Gold), textAlign = TextAlign.Center,
                    modifier = Modifier.width(tile),
                )
            }
        }
        for (row in PetSkillsCatalog.combatGrid) {
            val element = row.first().element!!
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                GameIconImage(element.gameIcon, 30.dp, contentDescription = element.label)
                for (skill in row) {
                    SkillTile(
                        skill = skill,
                        size = tile,
                        enabled = PetSkillsCatalog.canEquip(pet.progression, skill),
                        equipped = skill.id == equipped,
                        selected = skill == selected,
                        onClick = { onSelect(skill) },
                    )
                }
            }
        }
    }
}

/** Casilla de una habilidad; oscurecida si no es del elemento de la mascota. */
@Composable
private fun SkillTile(
    skill: PetSkillEntity,
    size: Dp,
    enabled: Boolean,
    equipped: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(GameUi.WoodDark, GameUi.Inset)))
            .border(
                width = if (equipped || selected) 3.dp else 2.dp,
                color = when {
                    equipped -> GameUi.Gold
                    selected -> Color.White
                    else -> GameUi.Outline
                },
                shape = shape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(size * 0.72f)) }
        // Deshabilitada: velo oscuro por encima.
        if (!enabled) Box(Modifier.matchParentSize().background(Color(0xB0101010)))
    }
}

/** Panel de la derecha: la explicación de los alcances, el detalle de la habilidad o una pista. */
@Composable
private fun DetailPanel(
    pet: PetEntity,
    equipped: String,
    selected: PetSkillEntity?,
    showInfo: Boolean,
    onEquip: (String) -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(GameUi.Inset)
            .border(2.dp, GameUi.Outline, shape)
            .padding(10.dp),
    ) {
        when {
            showInfo -> {
                Text("Alcances", style = GameUi.text(16.sp))
                Spacer(Modifier.height(6.dp))
                for (range in SkillRange.entries) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = GameUi.Gold)) { append("${range.slot}. ${range.label}: ") }
                            append(range.explanation)
                        },
                        style = GameUi.text(13.sp),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            selected != null -> {
                val element = selected.element!!
                val canEquip = PetSkillsCatalog.canEquip(pet.progression, selected)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    selected.icon?.let { Image(painterResource(it), null, Modifier.size(52.dp)) }
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(selected.name, style = GameUi.text(17.sp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GameIconImage(element.gameIcon, 18.dp)
                            Text(
                                " ${element.label} · ${selected.range!!.slot}. ${selected.range.label}",
                                style = GameUi.text(12.sp, GameUi.Gold),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(selected.description, style = GameUi.text(13.sp))
                Spacer(Modifier.height(10.dp))
                when {
                    selected.id == equipped -> Text("Equipada como habilidad principal", style = GameUi.text(13.sp, GameUi.Gold))
                    canEquip -> WoodButton("Equipar", { onEquip(selected.id) }, icon = GameIcon.Skills)
                    else -> Text(
                        "Solo la pueden equipar los pájaros de ${element.label.lowercase()}.",
                        style = GameUi.text(12.sp, Color(0xFFFFB4A8)),
                    )
                }
            }
            else -> {
                Text("Toca una habilidad para ver qué hace y equiparla.", style = GameUi.text(13.sp))
                Spacer(Modifier.height(6.dp))
                Text(
                    "${pet.name} solo puede equipar las de ${pet.progression.element.label.lowercase()}.",
                    style = GameUi.text(12.sp, GameUi.Gold),
                )
            }
        }
    }
}

/** Icono del juego de cada elemento. */
private val PetElement.gameIcon
    get() = when (this) {
        PetElement.fire -> GameIcon.Fire
        PetElement.air -> GameIcon.Air
        PetElement.water -> GameIcon.Water
        PetElement.earth -> GameIcon.Earth
    }
