package com.petbattle.features.combat.presentation.widgets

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
 * - el interruptor del **movimiento automático** ([automatic]; encendido: tu pájaro vuela solo,
 *   como siempre; apagado: se mueve con el joystick);
 * - con el movimiento manual, el **joystick** ([Joystick]) que lo dirige;
 * - abajo del todo, la **barra de habilidades** ([SkillBar]): la que se toca pasa a ser la manual y
 *   la otra, la automática ([onSelectSkill]).
 */
@Composable
fun DuelControls(
    game: DuelGame,
    frame: Long,
    automatic: Boolean,
    onAutomatic: (Boolean) -> Unit,
    onSelectSkill: (PetSkillEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        // Toda la fila cambia el interruptor (más fácil de acertar que solo el interruptor).
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onAutomatic(!automatic) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Movimiento automático", style = GameUi.text(13.sp, GameUi.TextLight), modifier = Modifier.weight(1f))
            Spacer(Modifier.width(4.dp))
            GameSwitch(automatic, onAutomatic)
        }
        if (!automatic) {
            Spacer(Modifier.size(10.dp))
            Joystick(onSteer = { x, y -> game.steer(x, y) }, size = 132.dp)
            Text("Suéltalo y se queda quieto", style = GameUi.noteText(11.sp))
        }
        Spacer(Modifier.weight(1f))
        SkillBar(game, frame, onSelect = onSelectSkill, spacing = 2.dp)
    }
}

/**
 * Joystick redondo de [size]: al tocar y arrastrar, la bola sigue al dedo (sin salirse del aro) y
 * avisa con [onSteer] de hacia dónde apunta (x, y de −1 a 1; y hacia abajo, como la pantalla). Al
 * soltar vuelve al centro y avisa con 0, 0.
 */
@Composable
fun Joystick(onSteer: (Double, Double) -> Unit, size: Dp, modifier: Modifier = Modifier) {
    // Dónde está la bola, en fracción del radio (0, 0: en el centro).
    var knob by remember { mutableStateOf(Offset.Zero) }
    Canvas(
        modifier
            .size(size)
            .semantics { contentDescription = "Joystick de movimiento" }
            .pointerInput(Unit) {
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
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        moveTo(change.position)
                    }
                    knob = Offset.Zero
                    onSteer(0.0, 0.0)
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
