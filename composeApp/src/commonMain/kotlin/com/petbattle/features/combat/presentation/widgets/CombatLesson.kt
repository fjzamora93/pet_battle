package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodButton

/**
 * Los pasos del combate de prácticas del tutorial (antes del primer combate de verdad), en orden: se ve
 * cada modo automático y se practica el manual. Los que llevan [button] pasan al siguiente con él; los
 * demás, al hacer lo que piden.
 */
enum class CombatLessonStep(val icon: GameIcon, val title: String, val text: String, val button: String? = null) {
    autoMove(GameIcon.Speed, "Movimiento automático", "Tu pájaro vuela solo. El joystick está apagado.", "Siguiente"),
    moveOff(GameIcon.Speed, "Movimiento manual", "Apaga el movimiento automático."),
    steer(GameIcon.Speed, "Movimiento manual", "Mueve a tu pájaro: arrastra el joystick."),
    autoAttack(GameIcon.Combat, "Ataque automático", "Tu pájaro ataca solo cada vez que se recarga la habilidad.", "Siguiente"),
    attackOff(GameIcon.Combat, "Ataque manual", "Apaga el ataque automático."),
    shoot(GameIcon.Combat, "Ataque manual", "Toca la pantalla, hacia tu rival, o da un toque al joystick: apunta solo."),
    done(GameIcon.Star, "¡Ya sabes luchar!", "Cambia los interruptores cuando quieras. Ahora, ¡de verdad!", "¡A luchar!");

    /** El siguiente (null tras el último: empieza el combate de verdad). */
    val next: CombatLessonStep? get() = entries.getOrNull(ordinal + 1)

    companion object {
        /** Segundos que hay que mover el joystick y disparos que hay que hacer para seguir. */
        const val STEER_SECONDS = 1.5
        const val SHOTS = 2
    }
}

/** Lo que explica ahora el combate de prácticas ([step]), en una tarjeta sobre la arena; [onNext], el botón de los pasos que lo llevan. */
@Composable
fun CombatLessonCard(step: CombatLessonStep, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier.widthIn(max = 460.dp).clip(shape).background(GameUi.Surface).border(2.dp, GameUi.Gold, shape).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GameIconImage(step.icon, 38.dp)
        Column(Modifier.weight(1f, fill = false)) {
            Text(step.title, style = GameUi.text(16.sp, GameUi.Gold))
            Text(step.text, style = GameUi.bodyText(15.sp))
        }
        step.button?.let { WoodButton(it, onNext) }
    }
}
