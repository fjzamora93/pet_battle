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
    /** Si el hueco de la habilidad 2 ya se puede usar (GameRules.isManualSlotUnlocked); si no, sale con candado. */
    manualUnlocked: Boolean = true,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        SkillsBook(pet, onEquip, onDismiss, initialSelected, info, gameMode, onUpgrade, onResetUpgrades, onUnequip, manualUnlocked)
    }
}

/**
 * El libro de habilidades de [pet], ocupando todo lo que le den. A la izquierda (o arriba, en
 * estrecho) la cuadrícula (SkillGrid: una fila por elemento; las pasivas, sobre morado); a la
 * derecha, arriba, los tres huecos en una fila (**Pasiva**, **Habilidad 1** y **Habilidad 2**, con
 * el icono de la equipada o vacíos en gris; la "i", pequeña, en su esquina explica cómo funcionan) y
 * la X para volver ([onDismiss]); debajo, el detalle de la habilidad tocada: icono y nombre, el botón
 * del **árbol de mejoras** con los puntos libres (toda la pantalla pasa a ser la constelación:
 * UpgradeConstellation), sus números clave, su descripción, el efecto de su elemento aparte, sus
 * mejoras equipadas y, si no está equipada, dónde ponerla.
 *
 * **Un toque en un hueco** lo selecciona (y enseña su habilidad); **doble toque**, lo vacía ([onUnequip]).
 * **Doble toque en la cuadrícula**: si ya está equipada, la quita; si no, la pone en su hueco: la
 * pasiva en el pasivo y la activa en el hueco de activas seleccionado si está libre, si no en el primero
 * libre y, con los dos ocupados, en el seleccionado (de entrada, la habilidad 1). Qué se puede equipar depende del modo de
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
    manualUnlocked: Boolean = true,
) {
    val p = pet.progression
    // Al abrir, la automática (o la básica que lanza): el detalle no empieza vacío.
    var selected by remember {
        mutableStateOf(initialSelected ?: PetSkillsCatalog.combatSkill(p.autoSkillId) ?: PetSkillsCatalog.basicAttackFor(p))
    }
    var showInfo by remember { mutableStateOf(false) }
    // Habilidad cuyo árbol de mejoras ocupa toda la pantalla (null: el libro).
    var treeFor by remember { mutableStateOf<PetSkillEntity?>(null) }
    // Hueco de activas seleccionado: donde va el doble toque con los dos ocupados (de entrada, la habilidad 1).
    var selectedSlot by remember { mutableStateOf(PetSkillsCatalog.AUTO_SLOT) }

    /** Hueco donde va [skill] con doble toque (ver el KDoc de SkillsBook). */
    fun targetFor(skill: PetSkillEntity): Int {
        if (PetSkillsCatalog.isPassive(skill)) return PetSkillsCatalog.PASSIVE_SLOT
        val actives = listOfNotNull(PetSkillsCatalog.AUTO_SLOT, PetSkillsCatalog.MANUAL_SLOT.takeIf { manualUnlocked })
        val chosen = selectedSlot.takeIf { it in actives }
        val free = actives.filter { equippedIn(p, it) == null }
        return when {
            chosen != null && chosen in free -> chosen
            free.isNotEmpty() -> free.first()
            else -> chosen ?: PetSkillsCatalog.AUTO_SLOT
        }
    }

    /** Pone [skill] en el hueco [slot] (por defecto, [targetFor]). */
    fun tryEquip(skill: PetSkillEntity, slot: Int = targetFor(skill)) {
        selected = skill
        showInfo = false
        if (slot == PetSkillsCatalog.MANUAL_SLOT && !manualUnlocked) return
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
                pointsText = "Puntos: $points",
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
                // Doble toque: la equipa o, si ya lo está, la quita.
                onDoubleTap = { skill ->
                    val inSlot = PetSkillsCatalog.equippedSlot(p, skill)
                    if (inSlot != null) {
                        selected = skill
                        onUnequip(inSlot)
                    } else tryEquip(skill)
                },
            )
        }
        // Los tres huecos y, al lado, la X para volver.
        val header = @Composable {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                EquippedSlots(
                    pet, Modifier.weight(1f), showInfo, manualUnlocked,
                    onInfo = {
                        showInfo = !showInfo
                    },
                    selectedSlot = selectedSlot,
                    // Un toque: lo selecciona (y enseña su habilidad, si tiene).
                    onSlot = { slot ->
                        if (slot != PetSkillsCatalog.PASSIVE_SLOT) selectedSlot = slot
                        equippedIn(p, slot)?.let { selected = it }
                        showInfo = false
                    },
                    // Doble toque: lo vacía.
                    onClearSlot = { slot -> onUnequip(slot) },
                )
                Spacer(Modifier.width(6.dp))
                WoodIconButton(GameIcon.Close, "Volver", onDismiss, size = 40.dp)
            }
        }
        val detail = @Composable {
            DetailPanel(pet, selected, showInfo, { skill, slot -> tryEquip(skill, slot) }, Modifier.fillMaxWidth(), info, gameMode, manualUnlocked, onOpenTree = { treeFor = it })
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
}

/** La habilidad equipada en [slot] (null si el hueco está vacío). */
private fun equippedIn(p: com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity, slot: Int): PetSkillEntity? = when (slot) {
    PetSkillsCatalog.PASSIVE_SLOT -> PetSkillsCatalog.combatSkill(p.passiveSkillId)
    PetSkillsCatalog.AUTO_SLOT -> PetSkillsCatalog.combatSkill(p.autoSkillId)
    else -> PetSkillsCatalog.manualSkillFor(p)
}

/**
 * Los tres huecos en una fila: tres columnas (Pasiva, Habilidad 1 y Habilidad 2) con el icono de la
 * equipada debajo o, vacío, un hueco gris; la habilidad 2, con un candado mientras está bloqueada
 * ([manualUnlocked]). El hueco de activas seleccionado ([selectedSlot]) lleva un aro blanco. Un
 * toque llama a [onSlot] y un doble toque, con habilidad, a [onClearSlot]. La "i" pequeña de la
 * esquina ([onInfo]) enseña en el detalle cómo funcionan.
 */
@Composable
private fun EquippedSlots(
    pet: PetEntity,
    modifier: Modifier,
    showingInfo: Boolean,
    manualUnlocked: Boolean,
    onInfo: () -> Unit,
    selectedSlot: Int,
    onSlot: (Int) -> Unit,
    onClearSlot: (Int) -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(modifier.clip(shape).background(GameUi.Surface).border(1.dp, GameUi.SurfaceEdge, shape)) {
        Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (slot in 0 until PetSkillsCatalog.MAX_EQUIPPED) {
                val locked = slot == PetSkillsCatalog.MANUAL_SLOT && !manualUnlocked
                val skill = equippedIn(pet.progression, slot).takeIf { !locked }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(slotLabel(slot), style = GameUi.text(12.sp, if (skill != null) GameUi.Gold else GameUi.TextMuted))
                    val tileShape = RoundedCornerShape(8.dp)
                    Box(
                        Modifier
                            .padding(top = 2.dp)
                            .size(48.dp)
                            .clip(tileShape)
                            // Con habilidad, madera oscura y aro dorado; vacío (o bloqueado), gris apagado.
                            .background(if (skill != null) GameUi.Inset else EmptySlot)
                            .border(
                                if (slot == selectedSlot && !locked) 3.dp else 2.dp,
                                when {
                                    slot == selectedSlot && !locked -> Color.White
                                    skill != null -> GameUi.Gold
                                    else -> EmptySlotEdge
                                },
                                tileShape,
                            )
                            .pointerInput(slot, locked, skill?.id) {
                                if (!locked) detectTapGestures(
                                    onTap = { onSlot(slot) },
                                    onDoubleTap = { if (skill != null) onClearSlot(slot) },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            locked -> GameIconImage(GameIcon.Lock, 26.dp, contentDescription = "Bloqueada hasta aprender el primer cono")
                            skill != null -> skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(44.dp)) }
                        }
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

/** Un número clave de una habilidad: "Daño" y "5", "Enfriamiento" y "2 s"… */
data class SkillStat(val label: String, val value: String)

/**
 * Lo que se enseña de una habilidad: su descripción técnica (lo suyo), sus números clave y el efecto
 * de su elemento ([elementEffect], común a las de ese elemento: va aparte, en otra caja).
 */
data class SkillInfo(val description: String, val stats: List<SkillStat>, val elementEffect: String? = null)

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
    PetSkillsCatalog.MANUAL_SLOT -> "Habilidad 2"
    else -> "Habilidad 1"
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
    manualUnlocked: Boolean,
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
        // Icono y nombre y, a la derecha, el árbol de mejoras (en las que puede usar).
        Row(verticalAlignment = Alignment.CenterVertically) {
            selected.icon?.let { Image(painterResource(it), null, Modifier.size(40.dp)) }
            Text(selected.name, style = GameUi.text(17.sp), modifier = Modifier.padding(start = 8.dp).weight(1f))
            // Con los puntos de mejora libres.
            if (canEquip && SkillUpgrades.hasTree(selected)) {
                val points = p.skillPoints
                WoodButton(if (points == 1) "1 punto" else "$points puntos", { onOpenTree(selected) }, icon = GameIcon.Constellation)
            }
        }
        val details = info?.invoke(selected)
        details?.let { SkillStatsGrid(it.stats) }
        // Cada párrafo, separado; el efecto del elemento (común a las de su elemento), aparte, en otra caja.
        for (paragraph in (details?.description ?: selected.description).split("\n").filter { it.isNotBlank() }) {
            Text(paragraph, style = GameUi.bodyText(14.sp))
        }
        details?.elementEffect?.let { effect ->
            val boxShape = RoundedCornerShape(8.dp)
            Column(
                // Fondo azul pizarra, distinto del de la descripción: es común a todas las de su elemento.
                Modifier.fillMaxWidth().clip(boxShape).background(ElementEffectBackground).border(1.dp, ElementEffectEdge, boxShape).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    selected.element?.let { GameIconImage(it.gameIcon, 18.dp) }
                    Text(" Efecto de ${selected.element?.label?.lowercase().orEmpty()}", style = GameUi.text(13.sp, GameUi.Gold))
                }
                for (paragraph in effect.split("\n").filter { it.isNotBlank() }) Text(paragraph, style = GameUi.bodyText(13.sp))
            }
        }
        // Las mejoras que lleva, en otra tarjeta, en lista.
        val chosen = p.upgradesFor(gameMode)[selected.id].orEmpty()
        if (chosen.isNotEmpty()) {
            val boxShape = RoundedCornerShape(8.dp)
            Column(
                Modifier.fillMaxWidth().clip(boxShape).background(GameUi.Inset).border(1.dp, GameUi.SurfaceEdge, boxShape).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Mejoras equipadas", style = GameUi.text(13.sp, GameUi.Gold))
                for (u in chosen) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = upgradeColor(u.kind), fontWeight = FontWeight.Bold)) { append("${upgradeName(u, selected)}: ") }
                            append(upgradeDescription(u, selected))
                        },
                        style = GameUi.bodyText(13.sp),
                    )
                }
            }
        }
        if (canEquip && inSlot == null) {
            // Las pasivas, solo en el hueco pasivo; las activas, en cualquiera de los de activas.
            // (La habilidad 2, solo si ya está desbloqueada.)
            val slots = if (PetSkillsCatalog.isPassive(selected)) listOf(PetSkillsCatalog.PASSIVE_SLOT)
            else listOfNotNull(PetSkillsCatalog.AUTO_SLOT, PetSkillsCatalog.MANUAL_SLOT.takeIf { manualUnlocked })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Equipar:", style = GameUi.text(14.sp, GameUi.Gold))
                for (slot in slots) WoodButton(slotLabel(slot), { onEquip(selected, slot) })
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
            withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("Habilidad 1: ") }
            append("se lanza sola cada vez que se recarga, hacia el rival. Vacía, lanza la básica de su elemento.\n")
            withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("Habilidad 2: ") }
            append("la lanzas tú tocando la pantalla, hacia donde tocas; lanzarla reinicia la recarga de la habilidad 1 (conviene que sea la de recarga más larga). Se desbloquea al aprender el primer cono. En el combate, toca una habilidad para que sea la que lanzas tú.\n")
            append("Las pasivas van sobre morado. Doble toque en una habilidad para equiparla (en el hueco seleccionado) o quitarla. Un toque en un hueco lo selecciona; doble toque, lo vacía.")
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

/** Hueco vacío o bloqueado: gris apagado, para que se vea que no hay nada. */
private val EmptySlot = Color(0xFF4A4A4E)
private val EmptySlotEdge = Color(0xFF7A7A80)

/** Caja del efecto del elemento: azul pizarra, para separarla de la descripción de la habilidad. */
private val ElementEffectBackground = Color(0xFF243246)
private val ElementEffectEdge = Color(0xFF6F8FB8)
