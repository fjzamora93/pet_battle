package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_status.domain.CareNeed
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import kotlin.math.roundToInt

/** Lo que hay que saber de una necesidad, en una frase corta cada cosa: cómo sube, cómo baja y qué pasa si baja. */
class NeedInfo(val rises: String, val falls: String, val harm: String)

/** La explicación de cada necesidad de cuidado. Las reglas completas, en docs/reglas-de-cuidado.md. */
fun needInfo(need: CareNeed): NeedInfo = when (need) {
    CareNeed.hunger -> NeedInfo(
        "Dale comida de su dieta.",
        "${n(PetNeedsBalance.SATIETY_DECAY_PER_HOUR)} por hora.",
        "Hace menos daño.",
    )
    CareNeed.energy -> NeedInfo(
        "Duerme (${n(PetNeedsBalance.SLEEP_ENERGY_REGEN_PER_HOUR / 60)} por minuto) o dale una barra de energía.",
        "${n(PetNeedsBalance.DUEL_ENERGY_COST)} por combate, y despierta en su hora de dormir.",
        "Ataca más lento. Con menos de ${n(PetNeedsBalance.MIN_FIGHT_ENERGY)}, no puede luchar.",
    )
    CareNeed.mood -> NeedInfo(
        "Juega al señuelo, cumple lo que pide o entrena una mejora.",
        "${n(PetNeedsBalance.HAPPINESS_DECAY_PER_HOUR)} por hora, y más rápido si está descuidada.",
        "Tiene menos confianza: falla más ataques.",
    )
    CareNeed.hygiene -> NeedInfo(
        "Báñala en el agua.",
        "${n(PetNeedsBalance.HYGIENE_DECAY_PER_HOUR)} por hora y ${n(PetNeedsBalance.DUEL_HYGIENE_COST)} por combate.",
        "Hace menos daño y falla más ataques.",
    )
}

/** La social: depende de con quién vive en su bioma. */
val SocialInfo = NeedInfo("Vive con otra de su especie.", "Vive sola o solo con otras especies.", "Tiene menos vida en combate.")

/** El clima: por ahora, siempre al máximo. */
val ClimateInfo = NeedInfo("Está siempre al máximo.", "Por ahora, nunca.", "Atacaría más lento.")

private fun n(value: Double) = "${value.roundToInt()}"

/** La ventana que se abre al tocar una necesidad ([label], con su [icon]): cómo sube, cómo baja y qué pasa si baja. Debajo, lo que se pueda hacer ya para subirla ([action]). */
@Composable
fun NeedInfoDialog(icon: GameIcon, label: String, info: NeedInfo, action: (@Composable () -> Unit)? = null, onDismiss: () -> Unit) {
    GameDialog(onDismiss, title = label, maxWidth = 380.dp) {
        InfoLine(icon, "Sube", GameUi.Success, info.rises)
        InfoLine(icon, "Baja", GameUi.Gold, info.falls)
        InfoLine(icon, "Si baja", GameUi.Danger, info.harm)
        action?.invoke()
    }
}

@Composable
private fun InfoLine(icon: GameIcon, title: String, color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GameIconImage(icon, 22.dp)
        Text(title, style = GameUi.text(14.sp, color), modifier = Modifier.width(56.dp))
        Text(text, style = GameUi.bodyText(14.sp), modifier = Modifier.weight(1f))
    }
}
