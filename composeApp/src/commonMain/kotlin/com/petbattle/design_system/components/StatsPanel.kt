package com.petbattle.design_system.components

import androidx.compose.animation.animateContentSize
import com.petbattle.features.combat.domain.DuelBalance
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_combat.domain.PetCombatBalance
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.BondRules
import com.petbattle.shared_features.pet_status.domain.BreedingRules
import com.petbattle.shared_features.pet_status.domain.CareNeed
import com.petbattle.shared_features.pet_status.domain.PetCare
import com.petbattle.shared_features.pet_status.domain.valueOf
import com.petbattle.shared_features.pet_status.presentation.icon
import com.petbattle.shared_features.pet_status.presentation.label
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.math.roundToInt

/** Las tres pestañas del panel de la mascota, con su nombre y su icono (las del cajón del bioma van en vertical). */
enum class PetPanelTab(val label: String, val icon: GameIcon) {
    needs("Necesidades", GameIcon.Feed),
    combat("Combate", GameIcon.Combat),
    info("Info", GameIcon.Info),
}

/**
 * Panel de la mascota seleccionada: arriba, tres pestañas (**Necesidades**, **Combate** e **Info**), y
 * debajo lo de la pestaña, con dos stats por fila:
 * - Necesidades: el vínculo (corazones), la satisfacción global, si está bien cuidada (o qué le
 *   falta), sus cuatro necesidades (hambre, energía, ánimo y aseo) y las ambientales (social y clima).
 *   Su **i** (arriba a la derecha) cambia los stats por la explicación de cómo funcionan las
 *   necesidades y los stats de combate; otro toque vuelve.
 * - Combate: daño, velocidad y confianza, cada uno "actual / total", y el rango (fijo por especie).
 * - Info: su ficha (PetSheet): nivel y experiencia (o lo que le falta para crecer o a la mejora que
 *   entrena, con [onSpeedUp]), especie, rareza, elementos, biomas, sueño y comida.
 * Liberarla (solo si hay [onRelease]) va abajo del todo de Info. Debajo de los stats de Combate va
 * [combatExtras] (en el bioma: los huecos de habilidades y los botones de combatir y de las plumas).
 * Hace scroll si no cabe. [socialization] y [combat] se calculan fuera (dependen del bioma).
 *
 * Con [tab] la pestaña la decide quien llama (el cajón del bioma, con sus pestañas verticales a la
 * izquierda) y no se pinta la fila de pestañas de arriba.
 *
 * [embedded] (el cajón de la derecha del bioma): siempre desplegado, sin cabecera, ocupando todo lo
 * que le den, con [bottomSpace] de más al final del scroll para poder leer lo que tapen los botones
 * que flotan encima. Si no, es un panel de madera plegable con el nombre arriba; con
 * [arrowButtonSize], plegado es solo un botón redondo con la flecha, de ese tamaño (el reloj).
 */
@Composable
fun StatsPanel(
    pet: PetEntity,
    socialization: Double,
    /** Satisfacción global (0..100): media de todas sus necesidades (PetDerivedNeeds.satisfaction). */
    satisfaction: Double,
    combat: PetCombatStats,
    onRelease: (() -> Unit)?,
    modifier: Modifier = Modifier,
    arrowButtonSize: Dp? = null,
    embedded: Boolean = false,
    bottomSpace: Dp = 0.dp,
    /** Modo de pruebas: sube (+1) o baja (−1) su nivel a mano desde Info; null en la partida normal. */
    onChangeLevel: ((Int) -> Unit)? = null,
    /** Abre la ventana de terminar ya el crecimiento o el entrenamiento (reloj de arena de Info). */
    onSpeedUp: (() -> Unit)? = null,
    /** Pestaña elegida desde fuera (null: la fila de pestañas de arriba, con su propio estado). */
    tab: PetPanelTab? = null,
    /** Lo que va debajo de los stats de Combate. */
    combatExtras: (@Composable () -> Unit)? = null,
    /** Integrado ([embedded]): lo que va fijo abajo de la pestaña Combate (sin desplazarse con lo demás). */
    combatFooter: (@Composable () -> Unit)? = null,
) {
    var expanded by remember { mutableStateOf(embedded) }
    var ownTab by remember { mutableStateOf(PetPanelTab.needs) }
    val shown = tab ?: ownTab
    // La explicación de la i de Necesidades, en lugar de los stats.
    var explaining by remember { mutableStateOf(false) }
    val body = @Composable {
        if (tab == null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (t in PetPanelTab.entries) TabChip(t.label, ownTab == t, { ownTab = t }, Modifier.weight(if (t == PetPanelTab.info) 0.7f else 1f))
            }
            Spacer(Modifier.height(4.dp))
        } else {
            // Con las pestañas fuera, el nombre de la elegida, de título.
            Text(shown.label, style = GameUi.text(15.sp, GameUi.Gold), modifier = Modifier.padding(bottom = 2.dp))
        }
        when (shown) {
            PetPanelTab.needs -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { if (!pet.isEgg && !explaining) BondLine(pet.bond) }
                    GameIconImage(
                        GameIcon.Info, 26.dp,
                        Modifier.clip(RoundedCornerShape(50)).clickable { explaining = !explaining }
                            .alpha(if (explaining) 1f else 0.7f),
                        "Cómo funcionan",
                    )
                }
                if (explaining) {
                    NeedsInfo()
                    Spacer(Modifier.height(6.dp))
                    CombatInfo()
                } else {
                    StatLine(
                        GameIcon.Egg, "Satisfacción global", "${satisfaction.format(0)} %",
                        (satisfaction / PetNeedsBalance.MAX_STAT).toFloat(), "Satisfacción global ${satisfaction.format(0)}%",
                    )
                    // Bien cuidada (todas por encima de 70): corazón; si no, lo que le falta.
                    val missing = PetCare.missing(pet.needs)
                    Text(
                        if (missing.isEmpty()) "♥ Bien cuidada" else "Le falta: " + missing.joinToString(", ") { it.label.lowercase() },
                        style = GameUi.noteText(12.sp, if (missing.isEmpty()) Color(0xFFFF7FA0) else GameUi.TextMuted),
                    )
                    val needs = CareNeed.entries.map { Triple(it.icon, it.label, pet.needs.valueOf(it)) } +
                        Triple(GameIcon.Social, "Social", socialization) +
                        Triple(GameIcon.Climate, "Clima", PetDerivedNeeds.climate(pet))
                    for (pair in needs.chunked(2)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for ((icon, label, value) in pair) NeedRow(icon, label, value, Modifier.weight(1f))
                        }
                    }
                }
            }
            PetPanelTab.combat -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CombatRow(GameIcon.Damage, "Daño", combat.damage, combat.maxDamage, decimals = 1, modifier = Modifier.weight(1f))
                    CombatRow(GameIcon.Speed, "Velocidad", combat.attacksPerSecond, combat.maxAttacksPerSecond, decimals = 2, unit = "/s", modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CombatRow(GameIcon.Confidence, "Confianza", combat.confidence, combat.maxConfidence, decimals = 0, unit = "%", modifier = Modifier.weight(1f))
                    // El rango es fijo por especie: la barra lo compara con la especie de más alcance.
                    StatLine(GameIcon.Range, "Rango", combat.range.format(0), (combat.range / combat.maxRange).toFloat(), "Rango ${combat.range.format(0)}", Modifier.weight(1f))
                }
                if (combat.exhausted) Text("¡Agotada! Necesita dormir", style = GameUi.text(13.sp, GameUi.Danger))
                combatExtras?.let {
                    Spacer(Modifier.height(6.dp))
                    it()
                }
            }
            PetPanelTab.info -> PetSheet(pet, onChangeLevel, onSpeedUp)
        }
    }
    // Liberar, solo al fondo de Info.
    val release = @Composable {
        if (onRelease != null && shown == PetPanelTab.info) {
            Spacer(Modifier.height(8.dp))
            WoodButton("Liberar", onRelease, Modifier.fillMaxWidth(), icon = GameIcon.Release)
        }
        Spacer(Modifier.height(bottomSpace))
    }
    if (embedded) {
        // Sin marco propio: la superficie es la página de la carpeta del cajón; Liberar, abajo del todo de Info.
        Column(modifier.fillMaxSize().padding(2.dp)) {
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { body() }
                    Column { release() }
                }
            }
            if (combatFooter != null && shown == PetPanelTab.combat) {
                Spacer(Modifier.height(6.dp))
                combatFooter()
            }
        }
        return
    }
    if (arrowButtonSize != null && !expanded) {
        WoodIconButton(GameIcon.ArrowDown, "Ver estados", { expanded = true }, modifier, size = arrowButtonSize)
        return
    }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f)
    // Plegado solo se ve la cabecera (más estrecha); desplegado, todo.
    WoodPanel(modifier.width(if (expanded) 250.dp else 170.dp)) {
        Column(
            Modifier
                .animateContentSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Row(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
                OutlinedText(pet.name, GameUi.title(17.sp), Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, outlineWidth = 4f)
                GameIconImage(GameIcon.ArrowDown, 22.dp, Modifier.rotate(arrow), if (expanded) "Ocultar estados" else "Ver estados")
            }
            if (expanded) {
                InsetPanel(Modifier.fillMaxWidth().padding(top = 4.dp), padding = PaddingValues(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    body()
                    release()
                }
            }
        }
    }
}

/** El vínculo: sus corazones (de BondRules.MAX_HEARTS) y lo que falta para el siguiente. */
@Composable
private fun BondLine(bond: Double) {
    val hearts = BondRules.hearts(bond)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Vínculo ", style = GameUi.text(12.sp))
        Text(
            "♥".repeat(hearts) + "♡".repeat(BondRules.MAX_HEARTS - hearts),
            style = GameUi.text(14.sp, Color(0xFFFF7FA0)),
            modifier = Modifier.weight(1f),
        )
        BondRules.pointsToNext(bond)?.let {
            Text("${bond.format(0)}/${(bond + it).format(0)}", style = GameUi.text(11.sp, GameUi.TextMuted))
        }
    }
}

/** Cómo suben (+) y bajan (−) las necesidades. */
@Composable
private fun NeedsInfo() {
    Text("Hambre, ánimo y aseo bajan con el tiempo, cada una a su ritmo (dormida, más despacio). Por debajo de 50 te lo pide en un bocadillo; cumplirlo la anima (+5) y sube el vínculo.", style = GameUi.bodyText(12.sp))
    InfoLine(GameIcon.Hunger, "Hambre", "+ comida de su dieta (su antojo, más)")
    InfoLine(GameIcon.Energy, "Energía", "+ dormir (sola en su horario de sueño, o una siesta de 30 min) · − combatir y el señuelo; despierta en su horario no baja")
    InfoLine(GameIcon.Fun, "Ánimo", "+ el señuelo y cumplir lo que pide o desea")
    InfoLine(GameIcon.Hygiene, "Aseo", "+ la ducha · − combatir")
    InfoLine(GameIcon.Social, "Ambientales", "no dependen de ti: social según quién viva en su bioma (no influye en el combate); clima, de momento siempre lleno")
    InfoLine(GameIcon.Level, "Vínculo", "sube cuidándola y baja si alguna necesidad se queda a 0. Con 2 corazones y bien cuidada trae regalos")
}

/** Cómo se calcula cada stat de combate. */
@Composable
private fun CombatInfo() {
    Text("Daño y confianza: actual = total × su necesidad principal (cuenta doble) y el aseo (cuenta a medias en los dos). Por punto que falta: la principal −0,67 %, el aseo −0,33 %.", style = GameUi.bodyText(12.sp))
    InfoLine(GameIcon.Level, "Vida", "${DuelBalance.MAX_HEALTH.format(0)} + ${DuelBalance.HEALTH_PER_LEVEL.format(0)} por nivel · por la satisfacción global")
    InfoLine(GameIcon.Damage, "Daño", "total ${PetCombatBalance.BASE_DAMAGE.format(0)} por golpe (sube con las mejoras) · hambre y aseo")
    InfoLine(GameIcon.Speed, "Velocidad de ataque", "total ${PetCombatStatsRules.maxAttacksPerSecond.format(2)} ataques/s · por punto que falta: energía −0,5 %, clima −0,33 %")
    InfoLine(GameIcon.Confidence, "Confianza", "total ${PetCombatBalance.MAX_CONFIDENCE.format(0)} % de acierto · ánimo y aseo")
    InfoLine(GameIcon.Range, "Rango", "alcance fijo de su especie: cuanto más grande el pájaro, más lejos llega")
    Text("Sin energía ataca a la mitad de velocidad.", style = GameUi.noteText(12.sp), modifier = Modifier.padding(top = 4.dp))
    // La luz puede pasar la confianza de 100 en el duelo (DuelGame.gainLightConfidence).
    InfoLine(
        GameIcon.Light, "Luz en el duelo",
        "cada acierto de luz sube la confianza (+5, luego +10, +15…). Lo que pase de 100 es su extra: " +
            "probabilidad de absorber el ataque enemigo con el que choca su proyectil (que suma la mitad de su daño " +
            "y crece un 50 %) y daño crítico del siguiente golpe de luz (105 → ×1,05). Absorber o dar el crítico lo " +
            "gasta (vuelve a 100), pero el golpe crítico la vuelve a subir. Sin tope.",
    )
}

@Composable
private fun InfoLine(icon: GameIcon, stat: String, needs: String) {
    // [stat] en dorado y [needs] a continuación, ajustándose al ancho.
    Row(Modifier.padding(top = 4.dp)) {
        GameIconImage(icon, 18.dp)
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = GameUi.Gold)) { append("$stat: ") }
                append(needs)
            },
            style = GameUi.bodyText(12.sp),
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

/** Necesidad: icono + nombre + barra de color (rojo vacío -> verde lleno). */
@Composable
private fun NeedRow(icon: GameIcon, label: String, value: Double, modifier: Modifier = Modifier) {
    val t = (value / PetNeedsBalance.MAX_STAT).coerceIn(0.0, 1.0).toFloat()
    StatLine(icon, label, null, t, "$label ${value.toInt()}%", modifier)
}

/** Stat de combate: icono + nombre + "actual / total" + barra (actual sobre total). */
@Composable
private fun CombatRow(icon: GameIcon, label: String, current: Double, max: Double, decimals: Int, unit: String = "", modifier: Modifier = Modifier) {
    val t = if (max <= 0) 0f else (current / max).coerceIn(0.0, 1.0).toFloat()
    StatLine(icon, label, "${current.format(decimals)}/${max.format(decimals)}$unit", t, "$label ${current.format(decimals)} de ${max.format(decimals)}$unit", modifier)
}

@Composable
private fun StatLine(icon: GameIcon, label: String, value: String?, fraction: Float, description: String, modifier: Modifier = Modifier) {
    val color = lerp(Color(0xFFE5484D), Color(0xFF5DBB46), fraction * fraction)
    val animated by animateFloatAsState(fraction)
    Row(modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        GameIconImage(icon, 22.dp, contentDescription = description)
        Column(Modifier.padding(start = 4.dp)) {
            Row {
                Text(label, style = GameUi.text(12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (value != null) Text(value, style = GameUi.text(12.sp, GameUi.Gold), maxLines = 1)
            }
            GameBar(animated, color, Modifier.fillMaxWidth(), height = 10.dp)
        }
    }
}

/** Número con [decimals] decimales (coma decimal, como en español). */
private fun Double.format(decimals: Int): String {
    if (decimals <= 0) return roundToInt().toString()
    var factor = 1
    repeat(decimals) { factor *= 10 }
    val scaled = (this * factor).roundToInt()
    val whole = scaled / factor
    val frac = (scaled % factor).toString().padStart(decimals, '0')
    return "$whole,$frac"
}
