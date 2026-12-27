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
import com.petbattle.shared_features.pet_status.domain.entities.CombatMode

/**
 * Los pasos del combate de prácticas del tutorial (antes del primer combate de verdad), en orden: se ve
 * el combate automático y se practica lo que se hace a mano en los otros dos modos. Los que llevan [button]
 * pasan al siguiente con él; los que piden un modo ([asks]), al elegirlo; los demás, al tocar la arena.
 */
enum class CombatLessonStep(val icon: GameIcon, val title: String, val text: String, val button: String? = null, val asks: CombatMode? = null) {
    combat(GameIcon.Combat, "Combate automático", "Tu pájaro vuela y ataca solo.", button = "Siguiente"),
    pickAttack(GameIcon.Speed, "Muévete tú", "Elige Ataque automático.", asks = CombatMode.attack),
    move(GameIcon.Speed, "Muévete tú", "Toca la pantalla: tu pájaro vuela hasta ahí."),
    pickMovement(GameIcon.Combat, "Ataca tú", "Elige Movimiento automático.", asks = CombatMode.movement),
    shoot(GameIcon.Combat, "Ataca tú", "Toca la pantalla, hacia tu rival."),
    done(GameIcon.Star, "¡Ya sabes luchar!", "Cambia de modo cuando quieras. Ahora, ¡de verdad!", button = "¡A luchar!");

    /** El siguiente (null tras el último: empieza el combate de verdad). */
    val next: CombatLessonStep? get() = entries.getOrNull(ordinal + 1)

    /** Si se pasa tocando la arena [TAPS] veces. */
    val asksTaps: Boolean get() = this == move || this == shoot

    companion object {
        /** Los toques en la arena (que muevan o disparen) que hay que dar para seguir. */
        const val TAPS = 2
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
