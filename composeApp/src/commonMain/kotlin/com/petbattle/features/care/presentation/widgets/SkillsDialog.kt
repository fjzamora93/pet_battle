package com.petbattle.features.care.presentation.widgets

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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
private val WideLayout = 720.dp

/**
 * Habilidades de combate de [pet] (el "libro de habilidades"): cuadrícula de 6 x 6 (filas fuego,
 * aire, agua, tierra, oscuridad y luz; columnas: la 0, la básica del elemento, y las de alcance
 * 1 a 5). Encima, sus PetSkillsCatalog.MAX_EQUIPPED huecos con lo que lleva equipado.
 *
 * Solo se pueden equipar las de su elemento; las demás se ven oscurecidas, aunque se puede
 * consultar su descripción. Un toque en una casilla muestra su descripción completa; se equipa
 * con un **doble toque** o con el botón **Equipar** ([onEquip]), en el primer hueco libre (las
 * equipadas llevan aro dorado y el número de su hueco). Con los huecos llenos, intentar equipar
 * otra pregunta si se resetean: si se acepta, se vacían todos y la elegida queda en el primero
 * ([onResetAndEquip]). El botón "i" explica cada columna.
 */
@Composable
fun SkillsDialog(
    pet: PetEntity,
    onEquip: (String) -> Unit,
    onResetAndEquip: (String) -> Unit,
    onDismiss: () -> Unit,
    /** Habilidad tocada al abrir (para tests visuales). */
    initialSelected: PetSkillEntity? = null,
) {
    var selected by remember { mutableStateOf(initialSelected) }
    var showInfo by remember { mutableStateOf(false) }
    // Habilidad que se intentó equipar con los huecos llenos (abre la pregunta de resetear).
    var askingReset by remember { mutableStateOf<PetSkillEntity?>(null) }
    val equipped = PetSkillsCatalog.equippedFor(pet.progression)

    /** Intenta equipar [skill] (doble toque o botón): en un hueco libre o preguntando si resetear. */
    fun tryEquip(skill: PetSkillEntity) {
        selected = skill
        showInfo = false
        when {
            !PetSkillsCatalog.canEquip(pet.progression, skill) || skill in equipped -> Unit
            equipped.size >= PetSkillsCatalog.MAX_EQUIPPED -> askingReset = skill
            else -> onEquip(skill.id)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.padding(12.dp)) {
            val wide = maxWidth >= WideLayout
            // En estrecho, 6 casillas de 40 dp (más los iconos de las filas) caben en un móvil de 360 dp.
            val tile = if (wide) 58.dp else 40.dp
            WoodPanel {
                // Con seis filas no siempre cabe en alto (móvil en horizontal): se desplaza.
                Column(Modifier.padding(12.dp).verticalScroll(rememberScrollState())) {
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
                    EquippedSlots(pet, equipped, tile)
                    Spacer(Modifier.height(8.dp))
                    val grid = @Composable {
                        SkillGrid(
                            pet, equipped, selected, tile,
                            onSelect = { skill ->
                                selected = skill
                                showInfo = false
                            },
                            onDoubleTap = ::tryEquip,
                        )
                    }
                    val side = @Composable { mod: Modifier ->
                        DetailPanel(pet, equipped, selected, showInfo, ::tryEquip, mod)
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

    askingReset?.let { skill ->
        ResetSkillsDialog(
            onConfirm = {
                askingReset = null
                onResetAndEquip(skill.id)
            },
            onDismiss = { askingReset = null },
        )
    }
}

/** Los huecos de habilidad, en orden: el icono de la equipada o vacío. Sin ninguna, ataca con la básica. */
@Composable
private fun EquippedSlots(pet: PetEntity, equipped: List<PetSkillEntity>, tile: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Equipadas", style = GameUi.text(13.sp, GameUi.Gold))
        Spacer(Modifier.width(2.dp))
        val shape = RoundedCornerShape(8.dp)
        for (slot in 0 until PetSkillsCatalog.MAX_EQUIPPED) {
            val skill = equipped.getOrNull(slot)
            Box(
                Modifier
                    .size(tile * 0.8f)
                    .clip(shape)
                    .background(GameUi.Inset)
                    .border(2.dp, if (skill != null) GameUi.Gold else GameUi.Outline, shape),
                contentAlignment = Alignment.Center,
            ) {
                skill?.icon?.let { Image(painterResource(it), skill.name, Modifier.size(tile * 0.6f)) }
                    ?: Text("${slot + 1}", style = GameUi.text(12.sp, Color(0x80FFFFFF)))
            }
        }
        if (equipped.isEmpty()) {
            Text(
                "Ataca con ${PetSkillsCatalog.basicAttackFor(pet.progression).name}",
                style = GameUi.text(12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Cabecera de columnas (0 a 5) y una fila por elemento con su icono. */
@Composable
private fun SkillGrid(
    pet: PetEntity,
    equipped: List<PetSkillEntity>,
    selected: PetSkillEntity?,
    tile: Dp,
    onSelect: (PetSkillEntity) -> Unit,
    onDoubleTap: (PetSkillEntity) -> Unit,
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
                        slot = equipped.indexOf(skill).takeIf { it >= 0 },
                        selected = skill == selected,
                        onTap = { onSelect(skill) },
                        onDoubleTap = { onDoubleTap(skill) },
                    )
                }
            }
        }
    }
}

/**
 * Casilla de una habilidad: oscurecida si no es del elemento de la mascota; si está equipada,
 * aro dorado y el número de su hueco ([slot], desde 0).
 */
@Composable
private fun SkillTile(
    skill: PetSkillEntity,
    size: Dp,
    enabled: Boolean,
    slot: Int?,
    selected: Boolean,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(GameUi.WoodDark, GameUi.Inset)))
            .border(
                width = if (slot != null || selected) 3.dp else 2.dp,
                color = when {
                    slot != null -> GameUi.Gold
                    selected -> Color.White
                    else -> GameUi.Outline
                },
                shape = shape,
            )
            .pointerInput(skill.id) {
                detectTapGestures(onTap = { onTap() }, onDoubleTap = { onDoubleTap() })
            },
        contentAlignment = Alignment.Center,
    ) {
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(size * 0.72f)) }
        // Deshabilitada: velo oscuro por encima.
        if (!enabled) Box(Modifier.matchParentSize().background(Color(0xB0101010)))
        slot?.let {
            Box(
                Modifier.align(Alignment.TopEnd).padding(2.dp).size(16.dp).clip(CircleShape).background(GameUi.Gold),
                contentAlignment = Alignment.Center,
            ) {
                Text("${it + 1}", style = GameUi.text(10.sp, GameUi.WoodDark))
            }
        }
    }
}

/** Panel de la derecha: la explicación de las columnas, el detalle de la habilidad o una pista. */
@Composable
private fun DetailPanel(
    pet: PetEntity,
    equipped: List<PetSkillEntity>,
    selected: PetSkillEntity?,
    showInfo: Boolean,
    onEquip: (PetSkillEntity) -> Unit,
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
                    "Puede llevar hasta ${PetSkillsCatalog.MAX_EQUIPPED} equipadas y ataca con ellas por turnos. " +
                        "Se equipan con doble toque o con el botón Equipar.",
                    style = GameUi.text(12.sp, GameUi.Gold),
                )
            }
            selected != null -> {
                val element = selected.element!!
                val canEquip = PetSkillsCatalog.canEquip(pet.progression, selected)
                val slot = equipped.indexOf(selected)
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
                    slot >= 0 -> Text("Equipada en el hueco ${slot + 1}", style = GameUi.text(13.sp, GameUi.Gold))
                    canEquip -> WoodButton("Equipar", { onEquip(selected) }, icon = GameIcon.Skills)
                    else -> Text(
                        "Solo la pueden equipar los pájaros de ${element.label.lowercase()}.",
                        style = GameUi.text(12.sp, Color(0xFFFFB4A8)),
                    )
                }
            }
            else -> {
                Text("Toca una habilidad para ver qué hace; doble toque para equiparla.", style = GameUi.text(13.sp))
                Spacer(Modifier.height(6.dp))
                Text(
                    "${pet.name} solo puede equipar las de ${pet.progression.element.label.lowercase()}, " +
                        "hasta ${PetSkillsCatalog.MAX_EQUIPPED}.",
                    style = GameUi.text(12.sp, GameUi.Gold),
                )
            }
        }
    }
}

/** Pregunta, con los huecos llenos, si se vacían todos para equipar la elegida en el primero. */
@Composable
private fun ResetSkillsDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        WoodPanel(Modifier.widthIn(max = 320.dp)) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Ya están todas las habilidades equipadas. ¿Deseas resetearlas?",
                    style = GameUi.text(15.sp), textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Se vaciarán todos los huecos y esta quedará en el primero.",
                    style = GameUi.text(12.sp, GameUi.Gold), textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    WoodButton("No", onDismiss)
                    WoodButton("Resetear", onConfirm, icon = GameIcon.Skills)
                }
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
        // Usan los iconos de los tipos luz y oscuridad.
        PetElement.darkness -> GameIcon.Darkness
        PetElement.light -> GameIcon.Light
    }
