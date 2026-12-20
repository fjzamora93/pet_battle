package com.petbattle.design_system.components

import androidx.compose.foundation.clickable
import com.petbattle.shared_features.pet_skills.domain.SkillUpgradeTree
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
 * Habilidades de combate de [pet] (el "libro de habilidades"), a **pantalla completa** con un
 * botón para volver ([onDismiss]; también atrás). La cuadrícula (ver SkillGrid: una fila por
 * elemento, con la tabla de pasivas, P1 y P2, y la de activas, 1 a 6) y sus tres huecos: el **1,
 * pasivo** (solo pasivas), el **2, automático** (se lanza sola en el duelo) y el **3, manual** (se
 * lanza tocando la pantalla). **Cualquier activa puede ir en cualquiera de los dos de activas**
 * ([onEquip] con el hueco); [onUnequip] vacía uno.
 *
 * Qué se puede equipar depende del modo de la partida ([gameMode]): en el de pruebas, todas; en la
 * normal, solo las que conoce (las demás se ven oscurecidas, aunque se puede consultar su
 * descripción). Las de proyectil (activas de niveles 1, 2 y 3) tienen además un árbol de mejoras en el panel
 * de detalle ([onUpgrade]). Un toque en una casilla muestra su descripción completa y los botones
 * para ponerla en cada hueco; un **doble toque** la pone en el hueco pensado para su columna (el
 * pasivo para las pasivas, el manual para las activas de niveles 4, 5 y 6; el automático para el resto). El botón "i" explica cómo
 * funcionan los huecos y qué hace cada columna.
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
) {
    var selected by remember { mutableStateOf(initialSelected) }
    var showInfo by remember { mutableStateOf(false) }
    val equipped = PetSkillsCatalog.equippedFor(pet.progression)

    /** Pone [skill] en el hueco [slot] (por defecto, el pensado para su columna). */
    fun tryEquip(skill: PetSkillEntity, slot: Int = PetSkillsCatalog.slotOf(skill)) {
        selected = skill
        showInfo = false
        if (PetSkillsCatalog.canEquip(pet.progression, skill, gameMode)) onEquip(skill.id, slot)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize().background(GameUi.Wood).safeDrawingPadding()) {
            val wide = maxWidth >= WideLayout
            // En estrecho, 8 casillas de 32 dp (más los iconos de las filas y la separación de las
            // dos tablas) caben en un móvil de 360 dp.
            val tile = if (wide) 50.dp else 32.dp
            val grid = @Composable {
                SkillGrid(
                    tile = tile,
                    selected = selected,
                    enabled = { PetSkillsCatalog.canEquip(pet.progression, it, gameMode) },
                    slotOf = { skill -> PetSkillsCatalog.equippedSlot(pet.progression, skill) },
                    onSelect = { skill ->
                        selected = skill
                        showInfo = false
                    },
                    onDoubleTap = { tryEquip(it) },
                )
            }
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                // Arriba: el nombre, los puntos, la i y la X para volver.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Habilidades de ${pet.name}", style = GameUi.text(18.sp))
                        SkillPoints(pet, gameMode)
                    }
                    WoodIconButton(GameIcon.Info, "Información", {
                        showInfo = !showInfo
                        if (showInfo) selected = null
                    }, size = 44.dp, selected = showInfo)
                    Spacer(Modifier.width(8.dp))
                    WoodIconButton(GameIcon.Close, "Volver", onDismiss, size = 44.dp)
                }
                Spacer(Modifier.height(10.dp))
                val detail = @Composable { mod: Modifier ->
                    DetailPanel(
                        pet, equipped, selected, showInfo, ::tryEquip, mod, info, gameMode,
                        onUpgrade, onResetUpgrades, onUnequip,
                    )
                }
                if (wide) {
                    // La cuadrícula a la izquierda; a la derecha, los huecos y debajo el detalle.
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.verticalScroll(rememberScrollState())) { grid() }
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            EquippedSlots(pet, tile) { selected = it; showInfo = false }
                            Spacer(Modifier.height(10.dp))
                            detail(Modifier.fillMaxWidth())
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        grid()
                        Spacer(Modifier.height(8.dp))
                        EquippedSlots(pet, tile) { selected = it; showInfo = false }
                        Spacer(Modifier.height(8.dp))
                        detail(Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

/**
 * Los puntos de habilidad de la mascota, siempre a la vista: se ganan con cada victoria de la
 * partida normal y se gastan en el árbol de mejoras (en el modo de pruebas no hacen falta).
 */
@Composable
private fun SkillPoints(pet: PetEntity, gameMode: GameMode?, modifier: Modifier = Modifier) {
    Text(
        "Puntos de habilidad: ${pet.progression.skillPoints}" + if (gameMode == GameMode.normal) "" else " (mejoras gratis en pruebas)",
        style = GameUi.text(13.sp, GameUi.Gold),
        modifier = modifier,
    )
}

/**
 * Los tres huecos de habilidad, con su nombre: el 1, pasivo (la equipada o, atenuada, la pasiva
 * de nivel 1 de su elemento si no hay ninguna), el 2, automático (la equipada o, atenuada, la
 * básica con la que ataca si no hay ninguna) y el 3, manual (la equipada o vacío). Tocar uno con
 * habilidad la muestra en el detalle ([onSelect]).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EquippedSlots(pet: PetEntity, tile: Dp, onSelect: (PetSkillEntity) -> Unit) {
    // Si los tres no caben en una fila, pasan a la siguiente.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val shape = RoundedCornerShape(8.dp)
        for (slot in 0 until PetSkillsCatalog.MAX_EQUIPPED) {
            val p = pet.progression
            val skill = when (slot) {
                PetSkillsCatalog.PASSIVE_SLOT -> PetSkillsCatalog.combatSkill(p.passiveSkillId)
                PetSkillsCatalog.AUTO_SLOT -> PetSkillsCatalog.combatSkill(p.autoSkillId)
                else -> PetSkillsCatalog.manualSkillFor(p)
            }
            // Sin automática equipada, lanza la básica de su elemento: se ve atenuada. Sin pasiva, nada.
            val shown = skill ?: if (slot == PetSkillsCatalog.AUTO_SLOT) PetSkillsCatalog.basicAttackFor(p) else null
            Row(
                Modifier.clip(shape).clickable(enabled = shown != null) { shown?.let(onSelect) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(tile * 0.9f)
                        .clip(shape)
                        .background(GameUi.Inset)
                        .border(2.dp, if (skill != null) GameUi.Gold else GameUi.Outline, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    shown?.icon?.let {
                        Image(
                            painterResource(it), shown.name,
                            Modifier.size(tile * 0.65f).then(if (skill == null) Modifier.alpha(0.5f) else Modifier),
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

/**
 * Árbol de mejoras de [skill] (de proyectil): un nivel por fila, con su coste y sus dos opciones.
 * Las ya compradas, con aro dorado; las del siguiente nivel, tocables si alcanzan los puntos (en
 * el modo de pruebas son gratis); las de los niveles siguientes, apagadas. Con alguna comprada,
 * el botón "Reset" las quita y devuelve sus puntos ([onReset]).
 */
@Composable
private fun UpgradeTree(
    pet: PetEntity,
    skill: PetSkillEntity,
    gameMode: GameMode?,
    info: SkillInfo?,
    onUpgrade: (String, SkillUpgrade) -> Unit,
    onReset: (String) -> Unit,
) {
    val chosen = pet.progression.upgradesFor(gameMode)[skill.id].orEmpty()
    val points = pet.progression.skillPoints
    val free = gameMode != GameMode.normal
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Mejoras" + if (free) " (gratis en modo de pruebas)" else " · $points puntos de habilidad",
            style = GameUi.text(13.sp, GameUi.Gold),
            modifier = Modifier.weight(1f),
        )
        if (chosen.isNotEmpty()) {
            val refund = if (free) "" else " (+${SkillUpgradeTree.costOf(skill, chosen)})"
            UpgradeChip("Reset$refund", picked = false, enabled = true) { onReset(skill.id) }
        }
    }
    Spacer(Modifier.height(4.dp))
    SkillUpgradeTree.levelsFor(skill).forEachIndexed { index, level ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
            Text(
                "Nv. ${index + 1}" + if (free) "" else " (${level.cost})",
                style = GameUi.text(11.sp), modifier = Modifier.width(58.dp),
            )
            for (option in level.options) {
                val picked = chosen.getOrNull(index) == option
                val enabled = index == chosen.size && (free || points >= level.cost)
                UpgradeChip(upgradeLabel(option, info), picked, enabled) { onUpgrade(skill.id, option) }
                Spacer(Modifier.width(4.dp))
            }
        }
    }
}

/** Un número clave de una habilidad: "Daño" y "5", "Enfriamiento" y "2 s"… */
data class SkillStat(val label: String, val value: String)

/**
 * Lo que se enseña de una habilidad: su descripción técnica, sus números clave y, en las auras, el
 * texto de su mejora ([coolingTouch]).
 */
data class SkillInfo(val description: String, val stats: List<SkillStat>, val coolingTouch: String? = null)

/** La columna de números clave de una habilidad, en una caja oscura. */
@Composable
private fun SkillStatsColumn(stats: List<SkillStat>) {
    Column(
        Modifier
            .width(170.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(GameUi.Inset)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        for (stat in stats) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stat.label, style = GameUi.text(11.sp, GameUi.Gold), maxLines = 1, softWrap = false, modifier = Modifier.weight(1f))
                Text(stat.value, style = GameUi.text(11.sp), maxLines = 1, softWrap = false)
            }
        }
    }
}

/** Una opción del árbol: comprada (aro dorado), comprable o apagada. */
@Composable
private fun UpgradeChip(label: String, picked: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .clip(shape)
            .background(if (picked) GameUi.WoodDark else GameUi.Inset)
            .border(2.dp, if (picked) GameUi.Gold else if (enabled) Color.White else GameUi.Outline, shape)
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (picked || enabled) 1f else 0.45f)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Text(label, style = GameUi.text(10.sp))
    }
}

/** Texto de cada mejora (la de las auras, con lo que hace según su elemento, de [info]). */
private fun upgradeLabel(upgrade: SkillUpgrade, info: SkillInfo?) = when (upgrade) {
    SkillUpgrade.speed -> "Velocidad +25 %"
    SkillUpgrade.size -> "Tamaño +30 %"
    SkillUpgrade.range -> "Alcance +${SkillUpgradeTree.RANGE_PER_UPGRADE.toString().replace('.', ',')} cuerpos"
    SkillUpgrade.bounce -> "+1 rebote"
    SkillUpgrade.breaking -> "Romper +${(SkillUpgradeTree.BREAK_PER_UPGRADE * 100).toInt()} %"
    SkillUpgrade.plate -> "+1 placa"
    SkillUpgrade.chance -> "Probabilidad +"
    SkillUpgrade.steadfast -> "No se apaga con ataques"
    SkillUpgrade.coolingTouch -> info?.coolingTouch ?: "En enfriamiento, al chocar: pasiva de nivel 1"
}

/** Nombre de cada hueco. */
private fun slotLabel(slot: Int) = when (slot) {
    PetSkillsCatalog.PASSIVE_SLOT -> "Pasiva"
    PetSkillsCatalog.MANUAL_SLOT -> "Manual"
    else -> "Automática"
}

/** Panel de detalle: cómo funcionan los huecos y las columnas, el detalle de la habilidad o una pista. */
@Composable
private fun DetailPanel(
    pet: PetEntity,
    equipped: List<PetSkillEntity>,
    selected: PetSkillEntity?,
    showInfo: Boolean,
    onEquip: (PetSkillEntity, Int) -> Unit,
    modifier: Modifier,
    info: ((PetSkillEntity) -> SkillInfo)?,
    gameMode: GameMode?,
    onUpgrade: (String, SkillUpgrade) -> Unit,
    onResetUpgrades: (String) -> Unit,
    onUnequip: (Int) -> Unit,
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
                Text("Huecos: pasiva, automática y manual", style = GameUi.text(16.sp))
                Spacer(Modifier.height(6.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("1. Pasiva: ") }
                        append("siempre activa en el combate: la de nivel 1 hace el efecto de su elemento al chocar con el rival; la de nivel 2 es un anillo a su alrededor. Si el hueco está vacío, no lleva ninguna (las pasivas no vienen de base: se aprenden en la campaña).\n")
                        withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("2. Automática: ") }
                        append("se lanza sola en el combate cada vez que se recarga, siempre hacia donde está el rival. Si el hueco está vacío, lanza la básica de su elemento.\n")
                        withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("3. Manual: ") }
                        append("la lanzas tú tocando la pantalla, hacia el punto que tocas; luego se recarga (abajo se ve cuándo está lista).\n")
                        append("Cualquier activa puede ir en cualquiera de sus dos huecos, pero solo una de cada nivel: no dos de la misma columna. Con el automático vacío se lanza la básica, que cuenta como la de nivel 1. En el combate, abajo, se elige cuál es la manual; se puede cambiar en cualquier momento. Las activas de niveles 4, 5 y 6 están pensadas como manuales y el doble toque las pone en el hueco 3; las demás, en el 2 (y las pasivas, en el 1). La recarga es la de su columna, vaya en el hueco que vaya. Lanzar la manual reinicia la recarga entera de la automática (la automática no enfría la manual): pon como automática la más rápida y piensa bien cuándo lanzar la manual. En las descripciones, «el punto elegido» es el que tocas si es manual, o donde está el rival si es automática. Distancias en cuerpos (el lado del pájaro).")
                    },
                    style = GameUi.bodyText(14.sp),
                )
                Spacer(Modifier.height(10.dp))
                Text("Qué hace cada columna", style = GameUi.text(16.sp))
                Spacer(Modifier.height(6.dp))
                for (range in SkillRange.entries) {
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = GameUi.Gold, fontWeight = FontWeight.Bold)) { append("${range.code}. ${range.label}: ") }
                            append(range.explanation)
                        },
                        style = GameUi.bodyText(14.sp),
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
            }
            selected != null -> {
                val element = selected.element!!
                val canEquip = PetSkillsCatalog.canEquip(pet.progression, selected, gameMode)
                val inSlot = PetSkillsCatalog.equippedSlot(pet.progression, selected)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    selected.icon?.let { Image(painterResource(it), null, Modifier.size(52.dp)) }
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(selected.name, style = GameUi.text(17.sp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GameIconImage(element.gameIcon, 18.dp)
                            Text(
                                " ${element.label} · ${selected.range!!.code}. ${selected.range.label}",
                                style = GameUi.text(12.sp, GameUi.Gold),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Qué hace, en breve, y debajo sus números clave.
                val details = info?.invoke(selected)
                Text(details?.description ?: selected.description, style = GameUi.bodyText(14.sp))
                details?.let {
                    Spacer(Modifier.height(6.dp))
                    SkillStatsColumn(it.stats)
                }
                Spacer(Modifier.height(10.dp))
                if (canEquip) {
                    Text(
                        inSlot?.let { "Equipada en el hueco ${it + 1} (${slotLabel(it).lowercase()})." } ?: "Ponla en un hueco:",
                        style = GameUi.text(12.sp, GameUi.Gold),
                    )
                    Spacer(Modifier.height(6.dp))
                    // Las pasivas, solo en el hueco pasivo; las activas, en cualquiera de los de activas.
                    val slots = if (PetSkillsCatalog.isPassive(selected)) listOf(PetSkillsCatalog.PASSIVE_SLOT)
                    else listOf(PetSkillsCatalog.AUTO_SLOT, PetSkillsCatalog.MANUAL_SLOT)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (slot in slots) {
                            val fits = PetSkillsCatalog.fitsInSlot(pet.progression, selected, slot)
                            WoodButton(
                                "${slot + 1}. ${slotLabel(slot)}",
                                if (inSlot == slot || !fits) null else ({ onEquip(selected, slot) }),
                            )
                        }
                    }
                    // Una habilidad por nivel: avisa de lo que se quitaría o de por qué no cabe.
                    for (slot in slots) {
                        if (inSlot == slot) continue
                        val note = when {
                            !PetSkillsCatalog.fitsInSlot(pet.progression, selected, slot) ->
                                "No cabe en el hueco ${slot + 1}: ya lleva una activa de nivel 1 (con el automático vacío lanza la básica)."
                            else -> PetSkillsCatalog.replacedBy(pet.progression, selected, slot)?.let {
                                "En el hueco ${slot + 1} quitaría ${it.name} del otro hueco: solo se lleva una activa de cada nivel."
                            }
                        }
                        note?.let { Text(it, style = GameUi.text(11.sp, Color(0xFFFFB4A8)), modifier = Modifier.padding(top = 4.dp)) }
                    }
                    if (inSlot != null) {
                        Spacer(Modifier.height(6.dp))
                        WoodButton("Quitar", { onUnequip(inSlot) }, icon = GameIcon.Close)
                    }
                } else {
                    Text(
                        if (PetSkillsCatalog.isOfItsTypes(pet.progression, selected)) {
                            "${pet.name} aún no la conoce: se aprende venciendo a su jefe en la campaña."
                        } else {
                            "No es de sus elementos (${PetSkillsCatalog.typesOf(pet.progression).joinToString(" y ") { it.label.lowercase() }}): no la puede aprender."
                        },
                        style = GameUi.text(12.sp, Color(0xFFFFB4A8)),
                    )
                }
                // Árbol de mejoras de las de proyectil que puede usar.
                if (canEquip && SkillUpgradeTree.hasTree(selected)) {
                    Spacer(Modifier.height(10.dp))
                    UpgradeTree(pet, selected, gameMode, details, onUpgrade, onResetUpgrades)
                }
            }
            else -> {
                Text("Toca una habilidad para ver qué hace y ponerla en un hueco; doble toque para equiparla.", style = GameUi.text(13.sp))
                Spacer(Modifier.height(6.dp))
                Text(
                    (if (gameMode == GameMode.normal) "${pet.name} puede equipar las que conoce" else "${pet.name} puede equipar cualquiera") +
                        ": una pasiva, una en el hueco automático y otra en el manual. La i explica cómo funcionan.",
                    style = GameUi.text(12.sp, GameUi.Gold),
                )
            }
        }
    }
}
