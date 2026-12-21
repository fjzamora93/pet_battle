package com.petbattle.design_system.components

import androidx.compose.foundation.clickable
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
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
import androidx.compose.ui.text.font.FontWeight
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
import com.petbattle.core.ui.PlatformBackHandler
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

/** Separación entre casillas de la cuadrícula (la misma que usa SkillGrid). */
private val GridGap = 5.dp

/**
 * Habilidades de combate de [pet] (el "libro de habilidades"), a **pantalla completa**. Ver
 * [SkillsBook]; aquí solo se abre como ventana encima de todo.
 */
@Composable
fun SkillsDialog(
    pet: PetEntity,
    onEquip: (skillId: String, slot: Int) -> Unit,
    onDismiss: () -> Unit,
    /** Habilidad tocada al abrir (para tests visuales). */
    initialSelected: PetSkillEntity? = null,
    /** La descripción técnica y los números clave de cada habilidad con los stats de esta mascota. */
    info: ((PetSkillEntity) -> SkillInfo)? = null,
    /** Modo de la partida: decide qué se puede equipar y si las mejoras cuestan puntos. */
    gameMode: GameMode? = GameMode.test,
    /** Comprar una mejora de una habilidad: (id de la habilidad, mejora elegida). */
    onUpgrade: (String, SkillUpgrade) -> Unit = { _, _ -> },
    /** Resetea las mejoras de una habilidad (por id) y devuelve sus puntos. */
    onResetUpgrades: (String) -> Unit = {},
    /** Vacía un hueco (PetSkillsCatalog.PASSIVE_SLOT, AUTO_SLOT o MANUAL_SLOT). */
    onUnequip: (Int) -> Unit = {},
    /** Intercambia la automática y la manual (las dos equipadas). */
    onSwap: () -> Unit = {},
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        SkillsBook(pet, onEquip, onDismiss, initialSelected, info, gameMode, onUpgrade, onResetUpgrades, onUnequip, onSwap)
    }
}

/**
 * El libro de habilidades de [pet], ocupando todo lo que le den. A la izquierda (o arriba, en
 * estrecho) la cuadrícula (SkillGrid: una fila por elemento; las pasivas, sobre morado); a la
 * derecha, arriba, los tres huecos en una fila (**Pasiva**, **Automática** y **Manual**, con el
 * icono de la equipada o vacíos; la "i", pequeña, en su esquina explica cómo funcionan) y la X para
 * volver ([onDismiss]); debajo, el detalle de la habilidad tocada: icono y nombre, el botón del
 * **árbol de mejoras** (toda la pantalla pasa a ser la constelación: UpgradeConstellation, con los
 * puntos de habilidad), sus números clave y su descripción, y si no está equipada, dónde ponerla.
 *
 * Tocar un hueco con habilidad abre un modal para quitarla o, si es activa, pasarla al otro hueco
 * de activas (si los dos están ocupados, se intercambian: [onSwap]). Un **doble toque** en la
 * cuadrícula la pone en el hueco pensado para su columna. Qué se puede equipar depende del modo de
 * la partida ([gameMode]): en el de pruebas, todas; en la normal, solo las que conoce (las demás se
 * ven oscurecidas, aunque se puede consultar su descripción).
 */
@Composable
fun SkillsBook(
    pet: PetEntity,
    onEquip: (skillId: String, slot: Int) -> Unit,
    onDismiss: () -> Unit,
    initialSelected: PetSkillEntity? = null,
    info: ((PetSkillEntity) -> SkillInfo)? = null,
    gameMode: GameMode? = GameMode.test,
    onUpgrade: (String, SkillUpgrade) -> Unit = { _, _ -> },
    onResetUpgrades: (String) -> Unit = {},
    onUnequip: (Int) -> Unit = {},
    onSwap: () -> Unit = {},
) {
    val p = pet.progression
    // Al abrir, la automática (o la básica que lanza): el detalle no empieza vacío.
    var selected by remember {
        mutableStateOf(initialSelected ?: PetSkillsCatalog.combatSkill(p.autoSkillId) ?: PetSkillsCatalog.basicAttackFor(p))
    }
    var showInfo by remember { mutableStateOf(false) }
    // Habilidad cuyo árbol de mejoras ocupa toda la pantalla (null: el libro).
    var treeFor by remember { mutableStateOf<PetSkillEntity?>(null) }
    // Hueco tocado (con habilidad): su modal para quitarla o cambiarla de hueco.
    var slotMenu by remember { mutableStateOf<Int?>(null) }

    /** Pone [skill] en el hueco [slot] (por defecto, el pensado para su columna). */
    fun tryEquip(skill: PetSkillEntity, slot: Int = PetSkillsCatalog.slotOf(skill)) {
        selected = skill
        showInfo = false
        if (PetSkillsCatalog.canEquip(p, skill, gameMode)) onEquip(skill.id, slot)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(GameUi.Wood).safeDrawingPadding()) {
        // El árbol de mejoras ocupa toda la pantalla, en lugar del libro (solo con la flecha para volver).
        val tree = treeFor
        if (tree != null) {
            val free = gameMode != GameMode.normal
            val points = p.skillPoints
            PlatformBackHandler { treeFor = null }
            UpgradeConstellation(
                skill = tree,
                chosen = p.upgradesFor(gameMode)[tree.id].orEmpty(),
                free = free,
                canAfford = free || points >= SkillUpgrades.UPGRADE_COST,
                pointsText = if (free) null else "Puntos: $points",
                onUnlock = { onUpgrade(tree.id, it) },
                onReset = { onResetUpgrades(tree.id) },
                onClose = { treeFor = null },
            )
            return@BoxWithConstraints
        }
        val wide = maxWidth >= WideLayout
        val rows = PetSkillsCatalog.combatGrid.size
        // Las casillas, tan grandes como quepan: en ancho, las 8 filas en el alto; en estrecho, las 8 columnas en el ancho.
        val tile = if (wide) ((maxHeight - 16.dp - GridGap * (rows - 1)) / rows).coerceIn(34.dp, 64.dp)
        else ((maxWidth - 16.dp - 30.dp - 14.dp - GridGap * 9) / 8).coerceIn(28.dp, 48.dp)
        val grid = @Composable {
            SkillGrid(
                tile = tile,
                selected = selected,
                enabled = { PetSkillsCatalog.canEquip(p, it, gameMode) },
                slotOf = { skill -> PetSkillsCatalog.equippedSlot(p, skill) },
                onSelect = { skill ->
                    selected = skill
                    showInfo = false
                },
                onDoubleTap = { tryEquip(it) },
            )
        }
        // Los tres huecos y, al lado, la X para volver.
        val header = @Composable {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                EquippedSlots(
                    pet, Modifier.weight(1f), showInfo,
                    onInfo = {
                        showInfo = !showInfo
                    },
                    onSlot = { slot, skill ->
                        selected = skill
                        showInfo = false
                        slotMenu = slot
                    },
                )
                Spacer(Modifier.width(6.dp))
                WoodIconButton(GameIcon.Close, "Volver", onDismiss, size = 40.dp)
            }
        }
        val detail = @Composable {
            DetailPanel(pet, selected, showInfo, ::tryEquip, Modifier.fillMaxWidth(), info, gameMode, onOpenTree = { treeFor = it })
        }
        if (wide) {
            Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState())) { grid() }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    header()
                    detail()
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(8.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                header()
                grid()
                detail()
            }
        }
    }

    slotMenu?.let { slot ->
        SlotMenu(
            pet, slot,
            onMove = { skill, to ->
                slotMenu = null
                onEquip(skill.id, to)
            },
            onSwap = {
                slotMenu = null
                onSwap()
            },
            onUnequip = {
                slotMenu = null
                onUnequip(slot)
            },
            onDismiss = { slotMenu = null },
        )
    }
}

/** La habilidad equipada en [slot] (null si el hueco está vacío). */
private fun equippedIn(p: com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity, slot: Int): PetSkillEntity? = when (slot) {
    PetSkillsCatalog.PASSIVE_SLOT -> PetSkillsCatalog.combatSkill(p.passiveSkillId)
    PetSkillsCatalog.AUTO_SLOT -> PetSkillsCatalog.combatSkill(p.autoSkillId)
    else -> PetSkillsCatalog.manualSkillFor(p)
}

/**
 * Los tres huecos en una fila: tres columnas (Pasiva, Automática y Manual) con el icono de la
 * equipada debajo, o el hueco vacío. Tocar uno con habilidad llama a [onSlot]. La "i" pequeña de la
 * esquina ([onInfo]) enseña en el detalle cómo funcionan.
 */
@Composable
private fun EquippedSlots(
    pet: PetEntity,
    modifier: Modifier,
    showingInfo: Boolean,
    onInfo: () -> Unit,
    onSlot: (Int, PetSkillEntity) -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.clip(shape).background(GameUi.Surface).border(1.dp, GameUi.SurfaceEdge, shape)) {
        Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (slot in 0 until PetSkillsCatalog.MAX_EQUIPPED) {
                val skill = equippedIn(pet.progression, slot)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(slotLabel(slot), style = GameUi.text(12.sp, GameUi.Gold))
                    val tileShape = RoundedCornerShape(8.dp)
                    Box(
                        Modifier
                            .padding(top = 2.dp)
                            .size(48.dp)
                            .clip(tileShape)
                            .background(GameUi.Inset)
                            .border(2.dp, if (skill != null) GameUi.Gold else GameUi.Outline, tileShape)
                            .clickable(enabled = skill != null) { skill?.let { onSlot(slot, it) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        skill?.icon?.let { Image(painterResource(it), skill.name, Modifier.size(44.dp)) }
                    }
                }
            }
        }
        // La "i", muy pequeña, en la esquina.
        GameIconImage(
            GameIcon.Info, 18.dp,
            Modifier.align(Alignment.TopEnd).padding(4.dp).clip(CircleShape).clickable(onClick = onInfo)
                .alpha(if (showingInfo) 1f else 0.8f),
            "Cómo funcionan los huecos",
        )
    }
}

/**
 * Modal de un hueco con habilidad: quitarla y, si es activa, pasarla al otro hueco de activas (si
 * el otro también lleva una, se intercambian).
 */
@Composable
private fun SlotMenu(
    pet: PetEntity,
    slot: Int,
    onMove: (PetSkillEntity, Int) -> Unit,
    onSwap: () -> Unit,
    onUnequip: () -> Unit,
    onDismiss: () -> Unit,
) {
    val p = pet.progression
    val skill = equippedIn(p, slot) ?: return
    GameDialog(onDismiss = onDismiss, title = skill.name, maxWidth = 320.dp) {
        if (slot != PetSkillsCatalog.PASSIVE_SLOT) {
            val other = if (slot == PetSkillsCatalog.AUTO_SLOT) PetSkillsCatalog.MANUAL_SLOT else PetSkillsCatalog.AUTO_SLOT
            val there = equippedIn(p, other)
            if (there != null) {
                WoodButton("Cambiar con ${there.name}", onSwap, Modifier.fillMaxWidth())
            } else {
                WoodButton(
                    "Pasar a ${slotLabel(other)}",
                    if (PetSkillsCatalog.fitsInSlot(p, skill, other)) ({ onMove(skill, other) }) else null,
                    Modifier.fillMaxWidth(),
                )
            }
        }
        WoodButton("Quitar", onUnequip, Modifier.fillMaxWidth(), icon = GameIcon.Close)
    }
}

/** Un número clave de una habilidad: "Daño" y "5", "Enfriamiento" y "2 s"… */
data class SkillStat(val label: String, val value: String)

/** Lo que se enseña de una habilidad: su descripción técnica y sus números clave. */
data class SkillInfo(val description: String, val stats: List<SkillStat>)

/** Los números clave de una habilidad, dos por fila. */
@Composable
private fun SkillStatsGrid(stats: List<SkillStat>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (pair in stats.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (stat in pair) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Text(stat.label, style = GameUi.text(12.sp, GameUi.Gold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(stat.value, style = GameUi.text(12.sp), maxLines = 1, softWrap = false)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** Nombre de cada hueco. */
private fun slotLabel(slot: Int) = when (slot) {
    PetSkillsCatalog.PASSIVE_SLOT -> "Pasiva"
    PetSkillsCatalog.MANUAL_SLOT -> "Manual"
    else -> "Automática"
}

/**
 * Panel de detalle: cómo funcionan los huecos ([showInfo]) o la habilidad tocada: icono y nombre en
 * una fila, el botón del árbol de mejoras (a todo el ancho), sus números clave, su descripción y,
 * si se puede equipar y no lo está, dónde ponerla.
 */
@Composable
private fun DetailPanel(
    pet: PetEntity,
    selected: PetSkillEntity?,
    showInfo: Boolean,
    onEquip: (PetSkillEntity, Int) -> Unit,
    modifier: Modifier,
    info: ((PetSkillEntity) -> SkillInfo)?,
    gameMode: GameMode?,
    onOpenTree: (PetSkillEntity) -> Unit,
) {
    if (!showInfo && selected == null) return
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.clip(shape).background(GameUi.Surface).border(1.dp, GameUi.SurfaceEdge, shape).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showInfo || selected == null) {
            SlotsInfo()
            return@Column
        }
        val p = pet.progression
        val canEquip = PetSkillsCatalog.canEquip(p, selected, gameMode)
        val inSlot = PetSkillsCatalog.equippedSlot(p, selected)
        Row(verticalAlignment = Alignment.CenterVertically) {
            selected.icon?.let { Image(painterResource(it), null, Modifier.size(40.dp)) }
            Text(selected.name, style = GameUi.text(17.sp), modifier = Modifier.padding(start = 8.dp).weight(1f))
            inSlot?.let { Text(slotLabel(it), style = GameUi.text(13.sp, GameUi.Gold)) }
        }
        // El árbol de mejoras (en las que puede usar), a todo el ancho.
        if (canEquip && SkillUpgrades.hasTree(selected)) {
            val chosen = p.upgradesFor(gameMode)[selected.id].orEmpty()
            val total = SkillUpgrades.optionsFor(selected).size
            WoodButton("Árbol de mejoras · ${chosen.size}/$total", { onOpenTree(selected) }, Modifier.fillMaxWidth(), icon = GameIcon.Constellation)
        }
        val details = info?.invoke(selected)
        details?.let { SkillStatsGrid(it.stats) }
        Text(details?.description ?: selected.description, style = GameUi.bodyText(14.sp))
        if (canEquip && inSlot == null) {
            // Las pasivas, solo en el hueco pasivo; las activas, en cualquiera de los de activas.
            val slots = if (PetSkillsCatalog.isPassive(selected)) listOf(PetSkillsCatalog.PASSIVE_SLOT)
            else listOf(PetSkillsCatalog.AUTO_SLOT, PetSkillsCatalog.MANUAL_SLOT)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Equipar:", style = GameUi.text(14.sp, GameUi.Gold))
                for (slot in slots) {
                    WoodButton(slotLabel(slot), if (PetSkillsCatalog.fitsInSlot(p, selected, slot)) ({ onEquip(selected, slot) }) else null)
                }
            }
            // Una habilidad por nivel: avisa de lo que se quitaría o de por qué no cabe.
            for (slot in slots) {
                val note = when {
                    !PetSkillsCatalog.fitsInSlot(p, selected, slot) -> "${slotLabel(slot)}: no cabe, ya lleva una de nivel 1."
                    else -> PetSkillsCatalog.replacedBy(p, selected, slot)?.let { "${slotLabel(slot)}: quitaría ${it.name} (una de cada nivel)." }
                }
                note?.let { Text(it, style = GameUi.noteText(12.sp, GameUi.Danger)) }
            }
        } else if (!canEquip) {
            Text(
                if (PetSkillsCatalog.isOfItsTypes(p, selected)) "Aún no la conoce: se aprende en la campaña."
                else "No es de sus elementos.",
                style = GameUi.bodyText(14.sp, GameUi.Danger),
            )
        }
    }
}

/** La explicación de la "i": cómo funcionan los huecos y qué hace cada columna. */
@Composable
private fun SlotsInfo() {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("Pasiva: ") }
            append("siempre activa: la de la primera columna hace el efecto de su elemento al chocar; la de la segunda es un anillo a su alrededor.\n")
            withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("Automática: ") }
            append("se lanza sola cada vez que se recarga, hacia el rival. Vacía, lanza la básica de su elemento.\n")
            withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("Manual: ") }
            append("la lanzas tú tocando la pantalla, hacia donde tocas. Lanzarla reinicia la recarga de la automática.\n")
            append("Solo una activa de cada columna. Las pasivas van sobre morado. Doble toque en una habilidad para equiparla; toca un hueco para quitarla o cambiarla de hueco.")
        },
        style = GameUi.bodyText(13.sp),
    )
    for (range in SkillRange.entries) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("${range.label}: ") }
                append(range.explanation)
            },
            style = GameUi.bodyText(13.sp),
        )
    }
}
