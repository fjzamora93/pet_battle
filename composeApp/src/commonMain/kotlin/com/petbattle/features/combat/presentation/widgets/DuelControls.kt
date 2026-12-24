package com.petbattle.features.combat.presentation.widgets

import com.petbattle.design_system.components.tutorialPointer
import com.petbattle.design_system.components.ArrowSide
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
import com.petbattle.design_system.components.GameSwitch
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import kotlin.math.hypot

/**
 * Pestaña **Controles** de la barra lateral del combate, de arriba abajo:
 * - el interruptor del **ataque automático** ([autoAttack]; encendido: sus dos habilidades se lanzan
 *   solas; apagado: la manual se lanza tocando la arena y la otra sigue sola);
 * - el del **movimiento automático** ([automatic]; encendido: tu pájaro vuela solo; apagado: se mueve
 *   con el joystick). Son independientes: vale cualquier combinación;
 * - el **joystick** ([Joystick]) que lo dirige: siempre a la vista, y apagado con el movimiento automático. Un
 *   toque en él lanza la manual apuntando sola ([onShoot]);
 * - abajo del todo, la **barra de habilidades** ([SkillBar]): la que se toca pasa a ser la manual y
 *   la otra, la automática ([onSelectSkill]).
 *
 * Con [lesson] (el combate de prácticas del tutorial) solo responde lo que toca en ese paso, señalado
 * con una flecha.
 */
@Composable
fun DuelControls(
    game: DuelGame,
    frame: Long,
    automatic: Boolean,
    onAutomatic: (Boolean) -> Unit,
    autoAttack: Boolean,
    onAutoAttack: (Boolean) -> Unit,
    onSelectSkill: (PetSkillEntity) -> Unit,
    modifier: Modifier = Modifier,
    lesson: CombatLessonStep? = null,
    /** Un toque en el joystick: lanzar la manual (DuelGame.tapManualAimed). */
    onShoot: () -> Unit = {},
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        SwitchRow(
            "Ataque automático", autoAttack, onAutoAttack, enabled = lesson == null || lesson == CombatLessonStep.attackOff,
            Modifier.tutorialPointer(lesson == CombatLessonStep.attackOff, ArrowSide.below),
        )
        Spacer(Modifier.size(4.dp))
        SwitchRow(
            "Movimiento automático", automatic, onAutomatic, enabled = lesson == null || lesson == CombatLessonStep.moveOff,
            Modifier.tutorialPointer(lesson == CombatLessonStep.moveOff, ArrowSide.below),
        )
        Spacer(Modifier.size(8.dp))
        Joystick(
            onSteer = { x, y -> game.steer(x, y) }, size = 126.dp,
            Modifier.tutorialPointer(lesson == CombatLessonStep.steer, ArrowSide.below), enabled = !automatic, onTap = onShoot,
        )
        Spacer(Modifier.weight(1f))
        SkillBar(game, frame, onSelect = { if (lesson == null) onSelectSkill(it) }, spacing = 2.dp, autoAttack = autoAttack)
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
