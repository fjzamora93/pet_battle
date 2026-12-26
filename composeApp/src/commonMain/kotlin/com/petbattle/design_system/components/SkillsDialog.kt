package com.petbattle.design_system.components

import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.clickable
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import com.petbattle.shared_features.pet_skills.domain.learnedOf
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.FeatherStack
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
import com.petbattle.core.ui.gameDialogProperties
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.core.ui.PlatformBackHandler
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillStatus
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.TrainingRules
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
    /** Resetea, pagando oro, las mejoras de todas sus habilidades y devuelve sus puntos (GameRules.resetSkillPoints). */
    onResetSkillPoints: () -> Unit = {},
    /** Vacía un hueco (PetSkillsCatalog.PASSIVE_SLOT, AUTO_SLOT o MANUAL_SLOT). */
    onUnequip: (Int) -> Unit = {},
    /** Si el hueco de la habilidad 2 ya se puede usar (GameRules.isManualSlotUnlocked); si no, sale con candado. */
    manualUnlocked: Boolean = true,
    /** Diamantes que hay (para terminar ya un entrenamiento). */
    diamonds: Int = 0,
    /** Termina ya, con diamantes, la mejora que está entrenando. */
    onFinishTraining: () -> Unit = {},
    /** Recupera, pagando oro, el punto de una mejora aprendida: (id de la habilidad, mejora). */
    onRefundUpgrade: (String, SkillUpgrade) -> Unit = { _, _ -> },
    /** Lo que da y cuesta el reset: puntos que devuelve, precio en oro, oro que hay y si hay algo que resetear. */
    reset: SkillResetInfo = SkillResetInfo(),
    /** Las plumas de la bolsa (para aprender mejoras desde el árbol). */
    feathers: List<FeatherStack> = emptyList(),
    /** Aprende una mejora gastando una pluma de la bolsa que sirva: (id de la habilidad, mejora). */
    onLearnUpgrade: (String, SkillUpgrade) -> Unit = { _, _ -> },
    /** Abre directamente el árbol de mejoras de [initialSelected] (desde la bolsa de plumas). */
    initialTree: Boolean = false,
    familySkills: Set<PetSkillEntity>? = null,
    lessonSkill: PetSkillEntity? = null,
    lessonUpgrade: PetSkillEntity? = null,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = gameDialogProperties(dismissOnClickOutside = false),
    ) {
        SkillsBook(pet, onEquip, onDismiss, initialSelected, info, gameMode, onUpgrade, onResetSkillPoints, onUnequip, manualUnlocked, diamonds, onFinishTraining, reset, onRefundUpgrade, feathers, onLearnUpgrade, initialTree, familySkills, lessonSkill, lessonUpgrade)
    }
}

/**
 * Lo que enseña el Reset del árbol de mejoras: si hay algo que resetear ([available]), los [points]
 * que devuelve, su [price] en oro y el [gold] que hay (GameRules.resetSkillPoints).
 */
data class SkillResetInfo(
    val available: Boolean = false,
    val points: Int = 0,
    val price: Int = 0,
    val gold: Int = 0,
    /** Oro que cuesta recuperar una sola mejora (GameRules.refundUpgrade). */
    val perUpgrade: Int = 0,
) {
    companion object {
        /** El reset de [pet] en la partida [gameState]. */
        fun of(gameState: GameStateEntity, pet: PetEntity) = SkillResetInfo(
            available = GameRules.hasSkillUpgrades(gameState, pet),
            points = GameRules.refundableSkillPoints(gameState, pet),
            price = GameRules.skillResetPrice(gameState, pet),
            gold = gameState.gold,
            perUpgrade = GameRules.refundPrice(gameState, 1),
        )
    }
}

/**
 * El libro de habilidades de [pet], ocupando todo lo que le den. A la izquierda (o arriba, en
 * estrecho) la cuadrícula (SkillGrid: una fila por elemento; las pasivas, sobre morado); a la
 * derecha, arriba, los tres huecos en una fila (**Pasiva**, **Habilidad 1** y **Habilidad 2**, con
 * el icono de la equipada o vacíos en gris) y
 * la X para volver ([onDismiss]); debajo, el detalle de la habilidad tocada: icono y nombre, el botón
 * del **árbol de mejoras** con los puntos libres (toda la pantalla pasa a ser la constelación:
 * UpgradeConstellation), sus números clave, su descripción, el efecto de su elemento aparte, sus
 * mejoras equipadas y, si no está equipada, dónde ponerla.
 *
 * **Un toque en un hueco** lo selecciona (y enseña su habilidad); **doble toque**, lo vacía ([onUnequip]).
 * **Doble toque en la cuadrícula**: si ya está equipada, la quita; si no, la pone en su hueco: la
 * pasiva en el pasivo y la activa en el hueco de activas seleccionado si está libre, si no en el primero
 * libre y, con los dos ocupados, en el seleccionado (de entrada, la habilidad 1). Qué se puede equipar depende del modo de
 * la partida ([gameMode]): en el de pruebas, todas; en la normal, solo las que conoce. De las demás, las
 * que ya conoce alguna otra de tus mascotas se ven oscurecidas y se pueden consultar (con un **candado**
 * si no son de sus elementos: nunca las aprenderá) y las que no conoce ninguna son un **signo de
 * interrogación**.
 *
 * Mientras la mascota **entrena** una mejora (TrainingRules), arriba sale lo que entrena, con las
 * partículas de aprender, lo que falta y el botón para terminarla ya con diamantes ([onFinishTraining]);
 * lo mismo dentro del árbol de mejoras.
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
    onResetSkillPoints: () -> Unit = {},
    onUnequip: (Int) -> Unit = {},
    manualUnlocked: Boolean = true,
    diamonds: Int = 0,
    onFinishTraining: () -> Unit = {},
    reset: SkillResetInfo = SkillResetInfo(),
    onRefundUpgrade: (String, SkillUpgrade) -> Unit = { _, _ -> },
    feathers: List<FeatherStack> = emptyList(),
    onLearnUpgrade: (String, SkillUpgrade) -> Unit = { _, _ -> },
    initialTree: Boolean = false,
    /** Las que conoce alguna de tus mascotas (GameRules.knownByAnyPet); null (modo de pruebas): se ven todas. */
    familySkills: Set<PetSkillEntity>? = null,
    /** La que hay que equipar en el tutorial: una flecha la señala y, ya tocada, señala el botón de equipar. */
    lessonSkill: PetSkillEntity? = null,
    /** La habilidad cuya primera mejora hay que aprender en el tutorial: se señala el camino hasta terminarla con diamantes. */
    lessonUpgrade: PetSkillEntity? = null,
) {
    val p = pet.progression
    /** El estado de cada habilidad para esta mascota: decide cómo se ve su casilla y qué dice su detalle. */
    fun statusOf(skill: PetSkillEntity) = PetSkillsCatalog.statusFor(p, skill, gameMode, familySkills)
    val lesson = lessonSkill?.takeIf { PetSkillsCatalog.equippedSlot(p, it) == null }
    val now = rememberNowMillis()
    val training = pet.training
    val trainingSkill = training?.let { PetSkillsCatalog.combatSkill(it.skillId) }
    // Al abrir, la automática (o la básica que lanza): el detalle no empieza vacío.
    var selected by remember {
        mutableStateOf(initialSelected ?: PetSkillsCatalog.combatSkill(p.autoSkillId) ?: PetSkillsCatalog.basicAttackFor(p))
    }
    // Habilidad cuyo árbol de mejoras ocupa toda la pantalla (null: el libro).
    var treeFor by remember { mutableStateOf(initialSelected?.takeIf { initialTree }) }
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
        if (slot == PetSkillsCatalog.MANUAL_SLOT && !manualUnlocked) return
        if (PetSkillsCatalog.canEquip(p, skill, gameMode)) onEquip(skill.id, slot)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(GameUi.Wood).safeDrawingPadding()) {
        // El árbol de mejoras ocupa toda la pantalla, en lugar del libro (solo con la flecha para volver).
        val tree = treeFor
        if (tree != null) {
            val free = gameMode != GameMode.normal
            val points = p.skillPoints
            // La pluma que gasta aprender en esta habilidad (su elemento y su nivel) y cuántas hay.
            val needed = FeatherRules.featherFor(tree)
            // Abierto directamente en el árbol (desde la bolsa de plumas): volver cierra el libro y se
            // vuelve a la bolsa; si no, se vuelve al libro.
            val closeTree = { if (initialTree) onDismiss() else treeFor = null }
            PlatformBackHandler { closeTree() }
            UpgradeConstellation(
                skill = tree,
                chosen = p.upgradesFor(gameMode)[tree.id].orEmpty(),
                learned = p.learnedOf(gameMode, tree.id),
                inherited = pet.inheritedFor(gameMode, tree.id),
                free = free,
                canAfford = free || points >= SkillUpgrades.UPGRADE_COST,
                pointsText = skillPointsText(points),
                onUnlock = { onUpgrade(tree.id, it) },
                onReset = onResetSkillPoints,
                onClose = closeTree,
                training = training?.takeIf { it.skillId == tree.id }?.upgrade,
                trainingRemainingMs = TrainingRules.remainingMs(pet, now),
                trainingProgress = TrainingRules.progress(pet, now),
                busy = training?.takeIf { it.skillId != tree.id }?.let { "${upgradeName(it.upgrade, trainingSkill)} de ${trainingSkill?.name ?: "otra habilidad"}" },
                speedUpCost = TrainingRules.speedUpCost(pet, now),
                diamonds = diamonds,
                onSpeedUp = onFinishTraining,
                canReset = reset.available,
                resetPoints = reset.points,
                resetPrice = reset.price,
                gold = reset.gold,
                refundPrice = reset.perUpgrade,
                onRefund = { onRefundUpgrade(tree.id, it) },
                learnFeather = needed,
                learnFeathers = feathers.firstOrNull { it.feather == needed }?.count ?: 0,
                onLearn = { onLearnUpgrade(tree.id, it) },
                lesson = tree == lessonUpgrade,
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
                slotOf = { skill -> PetSkillsCatalog.equippedSlot(p, skill) },
                onSelect = { selected = it },
                // Doble toque: la equipa o, si ya lo está, la quita.
                onDoubleTap = { skill ->
                    val inSlot = PetSkillsCatalog.equippedSlot(p, skill)
                    if (inSlot != null) {
                        selected = skill
                        onUnequip(inSlot)
                    } else tryEquip(skill)
                },
                statusOf = ::statusOf,
                pointed = (lesson ?: lessonUpgrade?.takeIf { training == null })?.takeIf { selected != it },
            )
        }
        // Los tres huecos y, al lado, la X para volver.
        val header = @Composable {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                EquippedSlots(
                    pet, Modifier.weight(1f), manualUnlocked,
                    selectedSlot = selectedSlot,
                    // Un toque: lo selecciona (y enseña su habilidad, si tiene).
                    onSlot = { slot ->
                        if (slot != PetSkillsCatalog.PASSIVE_SLOT) selectedSlot = slot
                        equippedIn(p, slot)?.let { selected = it }
                    },
                    // Doble toque: lo vacía.
                    onClearSlot = { slot -> onUnequip(slot) },
                )
                Spacer(Modifier.width(6.dp))
                WoodIconButton(GameIcon.Close, "Volver", onDismiss, size = 40.dp)
            }
        }
        val banner = @Composable {
            if (training != null) {
                TrainingBanner(
                    title = "Entrenando ${upgradeName(training.upgrade, trainingSkill)}" + (trainingSkill?.let { " · ${it.name}" } ?: ""),
                    remainingMs = TrainingRules.remainingMs(pet, now),
                    progress = TrainingRules.progress(pet, now),
                    cost = TrainingRules.speedUpCost(pet, now),
                    diamonds = diamonds,
                    onSpeedUp = onFinishTraining,
                    onOpen = trainingSkill?.let { s -> { treeFor = s } },
                    pointed = lessonUpgrade != null,
                )
            }
        }
        val detail = @Composable {
            DetailPanel(pet, selected, { skill -> tryEquip(skill) }, Modifier.fillMaxWidth(), info, gameMode, onOpenTree = { treeFor = it }, status = selected?.let(::statusOf) ?: SkillStatus.unlocked, pointEquip = lesson != null && selected == lesson, pointTree = lessonUpgrade != null && training == null && selected == lessonUpgrade)
        }
        if (wide) {
            Row(Modifier.fillMaxSize().padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState())) { grid() }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    header()
                    banner()
                    detail()
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(8.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                header()
                banner()
                grid()
                detail()
            }
        }
    }
}

/**
 * La mejora que se está entrenando, en el libro: las partículas de aprender, [title], la barra con lo
 * que falta y el botón para terminarla ya con diamantes; tocarla ([onOpen]) abre su árbol.
 */
@Composable
private fun TrainingBanner(
    title: String,
    remainingMs: Long,
    progress: Float,
    cost: Int,
    diamonds: Int,
    onSpeedUp: () -> Unit,
    onOpen: (() -> Unit)?,
    /** Si el tutorial señala el botón de terminar ya. */
    pointed: Boolean = false,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(Color(0xFF1B1446)).border(2.dp, GameUi.Gold.copy(alpha = 0.7f), shape)
            .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            GameIconImage(GameIcon.Constellation, 34.dp)
            TrainingAura(true, Modifier.size(52.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = GameUi.text(14.sp, GameUi.Gold), maxLines = 1, overflow = TextOverflow.Ellipsis)
            GameBar(progress, GameUi.Green, Modifier.fillMaxWidth(), height = 10.dp)
            Text("Falta ${formatDuration(remainingMs)}", style = GameUi.noteText(12.sp))
        }
        DiamondButton("Ya", cost, diamonds, onSpeedUp, Modifier.tutorialPointer(pointed, ArrowSide.left), what = "Terminar ya el entrenamiento.")
    }
}

/** La habilidad equipada en [slot] (null si el hueco está vacío). */
private fun equippedIn(p: PetProgressionEntity, slot: Int): PetSkillEntity? = when (slot) {
    PetSkillsCatalog.PASSIVE_SLOT -> PetSkillsCatalog.combatSkill(p.passiveSkillId)
    PetSkillsCatalog.AUTO_SLOT -> PetSkillsCatalog.combatSkill(p.autoSkillId)
    else -> PetSkillsCatalog.manualSkillFor(p)
}

/**
 * Los tres huecos en una fila: tres columnas (Pasiva, Habilidad 1 y Habilidad 2) con el icono de la
 * equipada debajo o, vacío, un hueco gris; la habilidad 2, con un candado mientras está bloqueada
 * ([manualUnlocked]). El hueco de activas seleccionado ([selectedSlot]) lleva un aro blanco. Un
 * toque llama a [onSlot] y un doble toque, con habilidad, a [onClearSlot].
 */
@Composable
private fun EquippedSlots(
    pet: PetEntity,
    modifier: Modifier,
    manualUnlocked: Boolean,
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
    }
}

/**
 * Los tres huecos de habilidades de [pet] en pequeño (Pasiva, Habilidad 1 y Habilidad 2), para el panel
 * de la mascota del bioma: el icono de la equipada, un hueco gris si está vacío o un **candado** si
 * aún está bloqueado ([manualUnlocked]: la habilidad 2, hasta aprender el primer cono). Tocar
 * cualquiera abre el libro ([onOpen], con la habilidad del hueco o null).
 */
@Composable
fun EquippedSkillsRow(pet: PetEntity, manualUnlocked: Boolean, onOpen: (PetSkillEntity?) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        for (slot in 0 until PetSkillsCatalog.MAX_EQUIPPED) {
            val locked = slot == PetSkillsCatalog.MANUAL_SLOT && !manualUnlocked
            val skill = equippedIn(pet.progression, slot).takeIf { !locked }
            val tileShape = RoundedCornerShape(8.dp)
            Column(
                Modifier.clip(tileShape).clickable { onOpen(skill) }.padding(2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(slotLabel(slot), style = GameUi.text(11.sp, if (skill != null) GameUi.Gold else GameUi.TextMuted), maxLines = 1)
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .size(46.dp)
                        .clip(tileShape)
                        .background(if (skill != null) GameUi.Inset else EmptySlot)
                        .border(2.dp, if (skill != null) GameUi.Gold else EmptySlotEdge, tileShape),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        locked -> GameIconImage(GameIcon.Lock, 24.dp, contentDescription = "Bloqueada hasta aprender el primer cono")
                        skill != null -> skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(42.dp)) }
                    }
                }
            }
        }
    }
}

/** Un número clave de una habilidad: "Daño" y "5", "Enfriamiento" y "2 s"… */
data class SkillStat(val label: String, val value: String)

/**
 * Lo que se enseña de una habilidad: su descripción técnica (lo suyo), sus números clave y el efecto
 * de su elemento ([elementEffect], común a las de ese elemento: va aparte, en otra caja).
 */
data class SkillInfo(val description: String, val stats: List<SkillStat>, val elementEffect: String? = null)

/**
 * Los números clave de una habilidad, en una tabla de dos por fila. Cada columna mide lo que su texto más
 * largo (no lo que la pantalla), así que los valores quedan alineados y siempre cerca de su nombre. Si las
 * dos mitades no caben a lo ancho, la segunda pasa debajo.
 */
@Composable
private fun SkillStatsGrid(stats: List<SkillStat>) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (half in listOf(stats.filterIndexed { i, _ -> i % 2 == 0 }, stats.filterIndexed { i, _ -> i % 2 == 1 })) {
            if (half.isEmpty()) continue
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (stat in half) Text(stat.label, style = GameUi.text(12.sp, GameUi.Gold), maxLines = 1, softWrap = false)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (stat in half) Text(stat.value, style = GameUi.text(12.sp), maxLines = 1, softWrap = false)
                }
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
 * Panel de detalle de la habilidad tocada: icono y nombre en
 * una fila; debajo, **Equipar** (en el hueco que toque, como el doble toque: SkillsBook.targetFor;
 * apagado si ya está equipada) y **Mejorar** (abre el árbol de mejoras, con los puntos libres); luego
 * sus números clave y su descripción. [hidden]: no se dice cuál es; [pointEquip] y [pointTree]: el tutorial señala
 * Equipar o Mejorar.
 */
@Composable
private fun DetailPanel(
    pet: PetEntity,
    selected: PetSkillEntity?,
    onEquip: (PetSkillEntity) -> Unit,
    modifier: Modifier,
    info: ((PetSkillEntity) -> SkillInfo)?,
    gameMode: GameMode?,
    onOpenTree: (PetSkillEntity) -> Unit,
    status: SkillStatus,
    pointEquip: Boolean = false,
    pointTree: Boolean = false,
) {
    if (selected == null) return
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier.clip(shape).background(GameUi.Surface).border(1.dp, GameUi.SurfaceEdge, shape).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Un misterio: ni nombre ni descripción.
        if (status.isHidden) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                selected.element?.let { GameIconImage(it.gameIcon, 40.dp) }
                Text("Habilidad desconocida", style = GameUi.text(17.sp), modifier = Modifier.padding(start = 8.dp))
            }
            Text("Aún no la conoce ninguna de tus mascotas.", style = GameUi.bodyText(14.sp))
            if (status.isDisabled) Text(whyDisabled(pet.progression, selected), style = GameUi.bodyText(14.sp, GameUi.Danger))
            return@Column
        }
        val p = pet.progression
        val canEquip = PetSkillsCatalog.canEquip(p, selected, gameMode)
        val inSlot = PetSkillsCatalog.equippedSlot(p, selected)
        // Icono y nombre.
        Row(verticalAlignment = Alignment.CenterVertically) {
            selected.icon?.let { Image(painterResource(it), null, Modifier.size(40.dp)) }
            Text(selected.name, style = GameUi.text(17.sp), modifier = Modifier.padding(start = 8.dp).weight(1f))
        }
        // Las acciones, justo bajo el nombre (a la vista sin bajar): Equipar (apagado si ya lo está) y
        // Mejorar, que abre el árbol y lleva los puntos libres; un solo camino al árbol.
        if (canEquip) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WoodButton(if (inSlot == null) "Equipar" else "Equipada", if (inSlot == null) ({ onEquip(selected) }) else null, Modifier.tutorialPointer(pointEquip, ArrowSide.below).weight(1f).fillMaxHeight())
                WoodButton(
                    if (p.skillPoints > 0) "Mejorar (${p.skillPoints})" else "Mejorar",
                    if (SkillUpgrades.hasTree(selected)) ({ onOpenTree(selected) }) else null,
                    Modifier.tutorialPointer(pointTree, ArrowSide.below).weight(1f).fillMaxHeight(),
                    icon = GameIcon.Constellation,
                )
            }
            // Sitio para la flecha del tutorial, que no tape la descripción.
            if (pointEquip || pointTree) Spacer(Modifier.height(40.dp))
        }
        // En el modo de pruebas se puede equipar todo, pero se avisa de lo que nunca podría usar.
        if (status.isDisabled) Text(whyDisabled(p, selected), style = GameUi.bodyText(14.sp, GameUi.Danger))
        else if (!canEquip) Text("Se aprende en la campaña.", style = GameUi.bodyText(14.sp))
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
    }
}

/** Por qué la mascota no podrá usar nunca [skill]: no es de sus elementos o pasa del tope de los secundarios. */
private fun whyDisabled(p: PetProgressionEntity, skill: PetSkillEntity): String = when {
    !PetSkillsCatalog.isOfItsTypes(p, skill) -> "No es de sus elementos: nunca podrá usarla."
    skill.range == SkillRange.special -> "La de nivel 6 es solo para quien tiene este elemento de primario."
    else -> "Es de un elemento secundario: por su rareza, solo llega a la activa de nivel ${p.secondaryMaxLevel}."
}

/** "1 punto de habilidad", "3 puntos de habilidad". */
private fun skillPointsText(points: Int) = if (points == 1) "1 punto de habilidad" else "$points puntos de habilidad"

/** Hueco vacío o bloqueado: gris apagado, para que se vea que no hay nada. */
private val EmptySlot = Color(0xFF4A4A4E)
private val EmptySlotEdge = Color(0xFF7A7A80)

/** Caja del efecto del elemento: azul pizarra, para separarla de la descripción de la habilidad. */
private val ElementEffectBackground = Color(0xFF243246)
private val ElementEffectEdge = Color(0xFF6F8FB8)
