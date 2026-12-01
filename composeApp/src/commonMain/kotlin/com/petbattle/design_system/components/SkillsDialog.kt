package com.petbattle.design_system.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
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
private val WideLayout = 720.dp

/**
 * Habilidades de combate de [pet] (el "libro de habilidades"): cuadrícula de 8 x 6 (filas fuego,
 * aire, electricidad, agua, tierra, sangre, oscuridad y luz; columnas: la 0, la básica del elemento, y las de alcance
 * 1 a 5). Encima, sus dos huecos: el **automático** (columnas 0 a 3: se lanza sola en el duelo)
 * y el **manual** (columnas 4 y 5: se lanza tocando la pantalla).
 *
 * Solo se pueden equipar las de su elemento (de momento, todas: PetSkillsCatalog.ELEMENT_RESTRICTION_DISABLED); las demás se ven oscurecidas, aunque se puede
 * consultar su descripción. Un toque en una casilla muestra su descripción completa; se equipa
 * con un **doble toque** o con el botón **Equipar** ([onEquip]) en el hueco de su columna,
 * sustituyendo a la que hubiera (las equipadas llevan aro dorado y el número de su hueco). El
 * botón "i" explica cada columna.
 */
@Composable
fun SkillsDialog(
    pet: PetEntity,
    onEquip: (String) -> Unit,
    onDismiss: () -> Unit,
    /** Habilidad tocada al abrir (para tests visuales). */
    initialSelected: PetSkillEntity? = null,
    /**
     * Lo que hace cada habilidad con los números reales de esta mascota (los que dependen de sus
     * stats, resaltados). Null: se muestra la descripción fija de la habilidad.
     */
    details: ((PetSkillEntity) -> AnnotatedString)? = null,
) {
    var selected by remember { mutableStateOf(initialSelected) }
    var showInfo by remember { mutableStateOf(false) }
    val equipped = PetSkillsCatalog.equippedFor(pet.progression)

    /** Intenta equipar [skill] (doble toque o botón) en el hueco de su columna. */
    fun tryEquip(skill: PetSkillEntity) {
        selected = skill
        showInfo = false
        if (PetSkillsCatalog.canEquip(pet.progression, skill) && skill !in equipped) onEquip(skill.id)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            val wide = maxWidth >= WideLayout
            // En estrecho, 6 casillas de 40 dp (más los iconos de las filas) caben en un móvil de 360 dp.
            val tile = if (wide) 58.dp else 40.dp
            WoodPanel {
                val grid = @Composable {
                    SkillGrid(
                        tile = tile,
                        selected = selected,
                        enabled = { PetSkillsCatalog.canEquip(pet.progression, it) },
                        slotOf = { skill -> PetSkillsCatalog.slotOf(skill).takeIf { skill in equipped } },
                        onSelect = { skill ->
                            selected = skill
                            showInfo = false
                        },
                        onDoubleTap = ::tryEquip,
                    )
                }
                // La i y la X: fijas, siempre a la vista aunque se desplace el contenido.
                val buttons = @Composable { mod: Modifier ->
                    Row(mod, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WoodIconButton(GameIcon.Info, "Información", {
                            showInfo = !showInfo
                            if (showInfo) selected = null
                        }, size = 38.dp, selected = showInfo)
                        WoodIconButton(GameIcon.Close, "Cerrar", onDismiss, size = 38.dp)
                    }
                }
                if (wide) {
                    // La cuadrícula arriba a la izquierda; a la derecha, los huecos y debajo el detalle.
                    Box(Modifier.padding(12.dp)) {
                        Row(Modifier.verticalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            grid()
                            Column(Modifier.width(260.dp)) {
                                Spacer(Modifier.height(46.dp)) // sitio para la i y la X
                                EquippedSlots(pet, equipped, tile)
                                Spacer(Modifier.height(8.dp))
                                DetailPanel(pet, equipped, selected, showInfo, ::tryEquip, Modifier.fillMaxWidth().heightIn(min = tile * 3), details)
                            }
                        }
                        buttons(Modifier.align(Alignment.TopEnd))
                    }
                } else {
                    Column(Modifier.padding(12.dp)) {
                        buttons(Modifier.align(Alignment.End))
                        Spacer(Modifier.height(6.dp))
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            grid()
                            Spacer(Modifier.height(8.dp))
                            EquippedSlots(pet, equipped, tile)
                            Spacer(Modifier.height(8.dp))
                            DetailPanel(pet, equipped, selected, showInfo, ::tryEquip, Modifier.fillMaxWidth(), details)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Los dos huecos de habilidad, con su nombre: el automático (la equipada o, atenuada, la básica
 * con la que ataca si no hay ninguna) y el manual (la equipada o vacío).
 */
@Composable
private fun EquippedSlots(pet: PetEntity, equipped: List<PetSkillEntity>, tile: Dp) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val shape = RoundedCornerShape(8.dp)
        for (slot in 0 until PetSkillsCatalog.MAX_EQUIPPED) {
            val skill = equipped.firstOrNull { PetSkillsCatalog.slotOf(it) == slot }
            // Sin automática equipada, se lanza sola la básica: se ve atenuada.
            val shown = skill ?: PetSkillsCatalog.basicAttackFor(pet.progression).takeIf { slot == PetSkillsCatalog.AUTO_SLOT }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(tile * 0.8f)
                        .clip(shape)
                        .background(GameUi.Inset)
                        .border(2.dp, if (skill != null) GameUi.Gold else GameUi.Outline, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    shown?.icon?.let {
                        Image(
                            painterResource(it), shown.name,
                            Modifier.size(tile * 0.6f).then(if (skill == null) Modifier.alpha(0.5f) else Modifier),
                        )
                    } ?: Text("—", style = GameUi.text(12.sp, Color(0x80FFFFFF)))
                }
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("${slot + 1}. ${slotLabel(slot)}", style = GameUi.text(12.sp, GameUi.Gold))
                    Text(shown?.name ?: "Vacío", style = GameUi.text(12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Nombre de cada hueco. */
private fun slotLabel(slot: Int) = if (slot == PetSkillsCatalog.MANUAL_SLOT) "Al tocar" else "Automática"

/** Panel de la derecha: la explicación de las columnas, el detalle de la habilidad o una pista. */
@Composable
private fun DetailPanel(
    pet: PetEntity,
    equipped: List<PetSkillEntity>,
    selected: PetSkillEntity?,
    showInfo: Boolean,
    onEquip: (PetSkillEntity) -> Unit,
    modifier: Modifier,
    details: ((PetSkillEntity) -> AnnotatedString)?,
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
                Text("Columnas", style = GameUi.text(16.sp))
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
                Text(
                    "Lleva dos: una automática (columnas 0 a 3), que se lanza sola, y una al tocar " +
                        "(columnas 4 y 5), que se lanza tocando la pantalla del combate. Se equipan con " +
                        "doble toque o con el botón Equipar, en el hueco de su columna.",
                    style = GameUi.text(12.sp, GameUi.Gold),
                )
            }
            selected != null -> {
                val element = selected.element!!
                val canEquip = PetSkillsCatalog.canEquip(pet.progression, selected)
                val slot = PetSkillsCatalog.slotOf(selected)
                val current = equipped.firstOrNull { PetSkillsCatalog.slotOf(it) == slot }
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
                if (details != null) {
                    Text(details(selected), style = GameUi.text(13.sp))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Los valores resaltados son los de ${pet.name} ahora: cambian con sus stats.",
                        style = GameUi.text(11.sp, Color(0xB3FFFFFF)),
                    )
                } else {
                    Text(selected.description, style = GameUi.text(13.sp))
                }
                Spacer(Modifier.height(10.dp))
                when {
                    selected in equipped -> Text(
                        "Equipada en el hueco ${slot + 1} (${slotLabel(slot).lowercase()})",
                        style = GameUi.text(13.sp, GameUi.Gold),
                    )
                    canEquip -> {
                        Text(
                            "Va al hueco ${slot + 1} (${slotLabel(slot).lowercase()})" +
                                (current?.let { ", en lugar de ${it.name}." } ?: "."),
                            style = GameUi.text(12.sp, GameUi.Gold),
                        )
                        Spacer(Modifier.height(6.dp))
                        WoodButton("Equipar", { onEquip(selected) }, icon = GameIcon.Skills)
                    }
                    else -> Text(
                        "Solo la pueden equipar los pájaros de ${element.label.lowercase()}.",
                        style = GameUi.text(12.sp, Color(0xFFFFB4A8)),
                    )
                }
            }
            else -> {
                Text("Doble toque para equiparla.", style = GameUi.text(13.sp))
                Spacer(Modifier.height(6.dp))
                Text(
                    (if (PetSkillsCatalog.ELEMENT_RESTRICTION_DISABLED) "${pet.name} puede equipar cualquiera" else
                        "${pet.name} solo puede equipar las de ${pet.progression.element.label.lowercase()}") +
                        ": una automática (columnas 0 a 3) y una al tocar (4 y 5).",
                    style = GameUi.text(12.sp, GameUi.Gold),
                )
            }
        }
    }
}
