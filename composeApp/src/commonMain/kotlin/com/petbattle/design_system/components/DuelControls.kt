package com.petbattle.design_system.components

import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.petbattle.features.combat.presentation.widgets.CombatLessonStep
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_status.domain.entities.CombatControls
import org.jetbrains.compose.resources.painterResource
import kotlin.math.hypot

/** Ancho de la barra lateral del duelo (fuera de la arena): estrecha, para que la arena mande. */
val DuelSidebarWidth = 180.dp

/** La barra lateral del combate y del señuelo, a la derecha y fuera de la arena, a todo el alto. */
@Composable
fun DuelSidebar(content: @Composable ColumnScope.() -> Unit) {
    Column(
        // El margen del sistema (muesca, barra de navegación) va por fuera del ancho de la barra:
        // el contenido usa siempre todo su ancho.
        Modifier.fillMaxHeight().background(GameUi.Surface).safeDrawingPadding()
            .width(DuelSidebarWidth).padding(horizontal = 6.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/**
 * Los **controles** de tu pájaro en la barra lateral (en el combate, su pestaña; en el señuelo, toda la barra), de arriba abajo:
 * - el interruptor del **ataque automático** (encendido: sus dos habilidades se lanzan
 *   solas; apagado: la manual se lanza tocando la arena y la otra sigue sola);
 * - el del **movimiento automático** (encendido: tu pájaro vuela solo; apagado: se mueve
 *   con el joystick). Son independientes: vale cualquier combinación;
 * - el **joystick** ([Joystick]) que lo dirige: siempre a la vista, y apagado con el movimiento automático. Un
 *   toque en él lanza la manual apuntando sola ([onShoot]);
 * - abajo del todo, la **barra de habilidades** ([SkillBar]): la que se toca pasa a ser la manual y
 *   la otra, la automática.
 *
 * Cambian [game] al momento y avisan con [onControls] de cómo quedan, para recordarlos en el siguiente combate.
 * Con [lesson] (el combate de prácticas del tutorial) solo responde lo que toca en ese paso, señalado
 * con una flecha; al apagar el interruptor que pide, avisa con [onLessonDone].
 */
@Composable
fun DuelControls(
    game: DuelGame,
    frame: Long,
    onControls: (CombatControls) -> Unit,
    modifier: Modifier = Modifier,
    lesson: CombatLessonStep? = null,
    onLessonDone: () -> Unit = {},
    /** Un toque en el joystick: lanzar la manual (DuelGame.tapManualAimed). */
    onShoot: () -> Unit = { game.tapManualAimed() },
) {
    var automatic by remember(game) { mutableStateOf(!game.manualMovement) }
    var autoAttack by remember(game) { mutableStateOf(game.autoAttack) }
    fun changed() = onControls(CombatControls(manualMovement = game.manualMovement, firstSlotManual = game.firstSlotManual, autoAttack = game.autoAttack))
    // Con una sola habilidad sin poner en manual, se lanza sola aunque esté apagado: se ve encendido.
    val attacksAlone = autoAttack || game.player.manualSkill == null
    // Sin desplazamiento: el joystick no compite con él.
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        SwitchRow(
            "Ataque automático", attacksAlone,
            { on ->
                autoAttack = on
                game.autoAttack = on
                // Apagarlo con una sola habilidad: pasa a lanzarse tocando.
                if (!on && game.player.manualSkill == null) game.player.autoSkill?.let(game.player::selectManual)
                if (lesson == CombatLessonStep.attackOff && !on) onLessonDone()
                changed()
            },
            enabled = lesson == null || lesson == CombatLessonStep.attackOff,
            Modifier.tutorialPointer(lesson == CombatLessonStep.attackOff, ArrowSide.below),
        )
        Spacer(Modifier.size(4.dp))
        SwitchRow(
            "Movimiento automático", automatic,
            { on ->
                automatic = on
                game.manualMovement = !on
                if (lesson == CombatLessonStep.moveOff && !on) onLessonDone()
                // Al pasar a manual, quieto hasta que se toque el joystick.
                game.steer(0.0, 0.0)
                changed()
            },
            enabled = lesson == null || lesson == CombatLessonStep.moveOff,
            Modifier.tutorialPointer(lesson == CombatLessonStep.moveOff, ArrowSide.below),
        )
        Spacer(Modifier.size(8.dp))
        Joystick(
            onSteer = { x, y -> game.steer(x, y) }, size = 126.dp,
            Modifier.tutorialPointer(lesson == CombatLessonStep.steer, ArrowSide.below), enabled = !automatic, onTap = onShoot,
        )
        Spacer(Modifier.weight(1f))
        SkillBar(
            game, frame,
            onSelect = { skill ->
                if (lesson != null) return@SkillBar
                game.player.selectManual(skill)
                // Con las dos habilidades, se recuerda cuál (la 1 o la 2) quedó como manual.
                if (game.player.autoSkill != null && game.player.manualSkill != null) {
                    game.firstSlotManual = game.playerFirstSlotManual
                    changed()
                }
            },
            autoAttack = attacksAlone,
        )
    }
}

/**
 * Barra de habilidades del jugador (abajo en los controles de la barra
 * lateral): sus dos habilidades, siempre en el mismo
 * orden (las de sus huecos 1 y 2). La **manual** sale seleccionada (aro dorado y "Manual"; cuando
 * está lista, "¡Toca la pantalla!"); la otra, sin seleccionar ("Automática"), en gris y con un velo
 * encima: no se lanza tocando. Cada una con un aro
 * que se llena mientras se recarga. Tocar la automática la hace manual (y la otra pasa a
 * automática); con una sola habilidad, tocarla la alterna entre manual y automática
 * ([onSelect], ver DuelFlyer.selectManual). Con el **ataque automático** ([autoAttack]) las dos salen como
 * automáticas y no se tocan.
 */
@Composable
private fun SkillBar(game: DuelGame, frame: Long, onSelect: (PetSkillEntity) -> Unit, autoAttack: Boolean) {
    frame // se vuelve a pintar en cada fotograma
    val f = game.player
    val order = listOfNotNull(f.fighter.autoSkill, f.fighter.manualSkill).distinct()
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Top) {
        for (skill in order) {
            val manual = skill == f.manualSkill
            val fraction = if (manual) game.manualReadyFraction(f) else game.autoReadyFraction(f)
            SkillButton(skill, manual && !autoAttack, fraction, onClick = if (autoAttack) null else ({ onSelect(skill) }))
        }
    }
}

/** Una habilidad de la barra: su icono con el aro de recarga y si es la manual o la automática. */
@Composable
private fun SkillButton(skill: PetSkillEntity, manual: Boolean, readyFraction: Double, onClick: (() -> Unit)?) {
    val ready = readyFraction >= 1.0
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = onClick != null) { onClick?.invoke() }.padding(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(if (manual) GameUi.WoodDark else GameUi.Inset)
                    .border(if (manual) 3.dp else 2.dp, if (manual) GameUi.Gold else GameUi.Outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                skill.icon?.let {
                    // La automática, en gris: se ve que no es la que se maneja.
                    Image(
                        painterResource(it), skill.name, Modifier.size(38.dp).alpha(if (ready || !manual) 1f else 0.45f),
                        colorFilter = if (manual) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
                    )
                }
                if (!manual) Box(Modifier.matchParentSize().background(Color(0x8C101010)))
            }
            if (!ready) {
                Canvas(Modifier.size(62.dp)) {
                    val stroke = 4.dp.toPx()
                    drawArc(
                        if (manual) GameUi.Gold else Color(0xCCFFFFFF), startAngle = -90f,
                        sweepAngle = 360f * readyFraction.toFloat(), useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
        // Sobre la arena (cualquier fondo): con contorno. Estrecha (cabe en la barra lateral), en dos líneas si hace falta.
        OutlinedText(
            when {
                manual && ready -> "¡Toca la pantalla!"
                manual -> "Manual"
                else -> "Automática"
            },
            GameUi.title(12.sp, if (manual) GameUi.Gold else GameUi.TextLight),
            Modifier.widthIn(max = 80.dp),
            maxLines = 2, overflow = TextOverflow.Ellipsis, outlineWidth = 4f, textAlign = TextAlign.Center,
        )
    }
}

/** Un interruptor con su nombre: toda la fila lo cambia (más fácil de acertar que solo el interruptor). */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = enabled) { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = GameUi.text(13.sp, GameUi.TextLight), modifier = Modifier.weight(1f))
        Spacer(Modifier.width(4.dp))
        GameSwitch(checked, { if (enabled) onChange(it) })
    }
}

/** Lo que dura como mucho un toque en el joystick (si dura más, es dirigir). */
private const val TAP_MAX_MS = 250L

/**
 * Joystick redondo de [size]: al tocar y arrastrar, la bola sigue al dedo (sin salirse del aro) y
 * avisa con [onSteer] de hacia dónde apunta (x, y de −1 a 1; y hacia abajo, como la pantalla). Al
 * soltar vuelve al centro y avisa con 0, 0. Si ha sido un **toque** (corto y sin arrastrar), avisa además con [onTap]. Apagado ([enabled] false: el movimiento es automático) se ve
 * atenuado y no responde.
 */
@Composable
fun Joystick(onSteer: (Double, Double) -> Unit, size: Dp, modifier: Modifier = Modifier, enabled: Boolean = true, onTap: () -> Unit = {}) {
    val currentOnTap by rememberUpdatedState(onTap)
    // Dónde está la bola, en fracción del radio (0, 0: en el centro).
    var knob by remember { mutableStateOf(Offset.Zero) }
    Canvas(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.35f)
            .semantics { contentDescription = "Joystick de movimiento" }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                fun moveTo(at: Offset) {
                    val radius = this.size.width / 2f
                    val dx = (at.x - radius) / radius
                    val dy = (at.y - radius) / radius
                    val length = hypot(dx, dy)
                    val scale = if (length > 1f) 1f / length else 1f
                    knob = Offset(dx * scale, dy * scale)
                    onSteer(knob.x.toDouble(), knob.y.toDouble())
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    moveTo(down.position)
                    var dragged = false
                    var lifted = false
                    var heldMs = 0L
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        heldMs = change.uptimeMillis - down.uptimeMillis
                        if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) dragged = true
                        if (!change.pressed) {
                            lifted = true
                            break
                        }
                        change.consume()
                        moveTo(change.position)
                    }
                    knob = Offset.Zero
                    onSteer(0.0, 0.0)
                    if (lifted && !dragged && heldMs <= TAP_MAX_MS) currentOnTap()
                }
            },
    ) {
        val radius = this.size.minDimension / 2
        val knobRadius = radius * 0.38f
        // La base: un disco oscuro con aro y una cruz suave que marca las direcciones.
        drawCircle(GameUi.Inset, radius)
        drawCircle(GameUi.SurfaceEdge, radius - 1.5.dp.toPx(), style = Stroke(2.dp.toPx()))
        val cross = Color(0x33FFE2B8)
        drawLine(cross, Offset(center.x, center.y - radius * 0.7f), Offset(center.x, center.y + radius * 0.7f), 1.5.dp.toPx())
        drawLine(cross, Offset(center.x - radius * 0.7f, center.y), Offset(center.x + radius * 0.7f, center.y), 1.5.dp.toPx())
        // La bola, de madera, que se mueve hasta el borde del aro.
        val travel = radius - knobRadius
        val at = Offset(center.x + knob.x * travel, center.y + knob.y * travel)
        drawCircle(GameUi.WoodDark, knobRadius, at)
        drawCircle(GameUi.Outline, knobRadius, at, style = Stroke(2.5.dp.toPx()))
        drawCircle(Color(0x55FFFFFF), knobRadius * 0.45f, Offset(at.x - knobRadius * 0.25f, at.y - knobRadius * 0.3f))
    }
}
