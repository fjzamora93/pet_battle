package com.petbattle.features.combat.presentation.widgets

import com.petbattle.features.combat.presentation.game.DuelGame
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.features.combat.domain.DuelBalance
import androidx.compose.foundation.layout.fillMaxWidth
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.design_system.components.GameBar
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.presentation.game.DuelFlyer
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import org.jetbrains.compose.resources.painterResource
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Ancho de la barra lateral del duelo (fuera de la arena): estrecha, para que la arena mande. */
val DuelSidebarWidth = 180.dp

/**
 * Ficha de un luchador en la barra lateral del duelo, de arriba abajo:
 * - su pájaro, nombre y nivel;
 * - sus **puntos de vida**: barra grande y "actual / 100", que va bajando con cada golpe;
 * - sus **stats de combate** de ahora, con su icono: ataque (daño por golpe, [hitDamage]),
 *   velocidad (ataques por segundo, con lo ganado con la electricidad), confianza, resistencia
 *   (tierra), velocidad de vuelo ganada (aire) y probabilidad de romper ataques de su automática
 *   (la de luz, si es de luz, más sus mejoras de romper; 0 si no tiene);
 * - sus dos **habilidades** (automática y al tocar).
 */
@Composable
fun FighterCard(
    flyer: DuelFlyer,
    hitDamage: Double,
    isPlayer: Boolean,
    modifier: Modifier = Modifier,
    /** En los entrenamientos, el pájaro se ve con la hoja de referencia, no con la de su especie. */
    referenceModel: Boolean = false,
    /**
     * Fotograma del duelo: [flyer] es siempre el mismo objeto (cambia por dentro), así que sin
     * este número la ficha no se volvería a pintar y la vida y los stats se quedarían quietos.
     */
    frame: Long = 0L,
) {
    frame // se vuelve a pintar en cada fotograma
    val fighter = flyer.fighter
    WoodPanel(modifier.fillMaxWidth()) {
        // Todo el ancho de la ficha, con un margen mínimo a los lados.
        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BirdFrame(fighter.species, 32.dp, sheet = if (referenceModel) BirdSheet.sheet else fighter.species.sheet)
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(fighter.name, style = GameUi.text(13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${if (isPlayer) "Tú" else "Rival"} · Nv.${fighter.level}",
                        style = GameUi.text(11.sp, if (isPlayer) GameUi.Gold else Color(0xFFFFB4A8)),
                    )
                }
            }
            // Puntos de vida.
            Text("Vida  ${ceil(flyer.health).toInt()} / ${flyer.maxHealth.toInt()}", style = GameUi.text(12.sp))
            // Más corta si empieza con menos de 100 de vida (y más larga con más, hasta el ancho).
            GameBar(
                flyer.healthFraction.toFloat(),
                if (isPlayer) GameUi.Green else Color(0xFFE0533F),
                Modifier.fillMaxWidth(flyer.healthBarScale.coerceAtMost(1f)),
                height = 12.dp,
            )
            // Stats de combate.
            SectionTitle("Stats")
            StatLine(GameIcon.Damage, "Ataque", hitDamage.format(1))
            StatLine(GameIcon.Speed, "Velocidad de ataque", "${(fighter.stats.attacksPerSecond * (1 + flyer.attackHaste)).format(2)}/s")
            StatLine(GameIcon.Confidence, "Confianza", "${flyer.confidence.roundToInt()}")
            // Siempre a la vista, aunque estén a 0 (empiezan así y suben en el duelo).
            StatLine(GameIcon.Earth, "Resistencia", "${(flyer.resistance * 100).roundToInt()} %", if (flyer.resistance > 0.0) GameUi.Gold else Color.White)
            StatLine(GameIcon.Air, "Velocidad de vuelo", "+${(flyer.flightHaste * 100).roundToInt()} %", if (flyer.flightHaste > 0.0) GameUi.Gold else Color.White)
            StatLine(GameIcon.Light, "Romper", "${(flyer.autoBreakChance * 100).roundToInt()} %", if (flyer.autoBreakChance > 0.0) GameUi.Gold else Color.White)
            // Habilidades.
            SectionTitle("Habilidades")
            // Las de ahora (el jugador puede cambiar en pleno combate cuál es la manual).
            flyer.autoSkill?.let { SkillLine(it) }
            flyer.manualSkill?.let { SkillLine(it) }
        }
    }
}

/** Título pequeño de una sección de la ficha. */
@Composable
private fun SectionTitle(text: String) {
    Text(text, style = GameUi.text(10.sp, GameUi.Gold), modifier = Modifier.padding(top = 2.dp))
}

/** Icono y nombre de una habilidad, en pequeño. */
@Composable
private fun SkillLine(skill: PetSkillEntity) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(18.dp)) }
        Spacer(Modifier.width(4.dp))
        Text(skill.name, style = GameUi.text(11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Una línea de stat: icono, nombre y valor. */
@Composable
private fun StatLine(icon: GameIcon, label: String, value: String, color: Color = Color.White) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GameIconImage(icon, 16.dp)
        Spacer(Modifier.width(4.dp))
        Text(label, style = GameUi.text(11.sp, Color(0xDDFFFFFF)), modifier = Modifier.weight(1f))
        Text(value, style = GameUi.text(11.sp, color))
    }
}

/** El número con [decimals] decimales y coma (como en el resto del juego). */
private fun Double.format(decimals: Int): String {
    var factor = 1.0
    repeat(decimals) { factor *= 10 }
    val rounded = kotlin.math.round(this * factor) / factor
    val text = rounded.toString()
    val (int, frac) = text.split(".").let { it[0] to it.getOrElse(1) { "" } }
    return if (decimals == 0) int else "$int,${frac.padEnd(decimals, '0').take(decimals)}"
}

/**
 * Cartel del final: quién ha ganado, lo que se lleva la mascota ganadora (el oro, [gold]; la
 * experiencia, [xp]; en el entrenamiento, los puntos de habilidad [skillPoints]; en la campaña,
 * quién ha aprendido la habilidad del jefe, [message]) y el botón para salir.
 */
@Composable
fun DuelResult(
    playerWon: Boolean,
    winnerName: String,
    gold: Int,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    skillPoints: Int = 0,
    message: String? = null,
    xp: Int = 0,
) {
    WoodPanel(modifier) {
        Column(
            Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (playerWon) "¡Victoria!" else "Derrota",
                style = GameUi.text(26.sp, if (playerWon) GameUi.Gold else Color.White),
            )
            Spacer(Modifier.height(4.dp))
            Text("$winnerName gana el combate", style = GameUi.text(16.sp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("+$gold de oro", style = GameUi.text(16.sp, GameUi.Gold))
            if (xp > 0) Text("+$xp de experiencia para $winnerName", style = GameUi.text(15.sp, GameUi.Gold), textAlign = TextAlign.Center)
            if (skillPoints > 0) Text("+$skillPoints punto de habilidad", style = GameUi.text(15.sp, GameUi.Gold))
            message?.let { Text(it, style = GameUi.text(15.sp, Color(0xFF9CE59C)), textAlign = TextAlign.Center) }
            Spacer(Modifier.height(12.dp))
            WoodButton("Salir", onExit)
        }
    }
}

/**
 * Barra de habilidades del jugador (abajo, en el centro): sus dos habilidades, siempre en el mismo
 * orden (las de sus huecos 1 y 2). La **manual** sale seleccionada (aro dorado y "Manual"; cuando
 * está lista, "¡Toca la pantalla!"); la otra, sin seleccionar ("Automática"). Cada una con un aro
 * que se llena mientras se recarga. Tocar la automática la hace manual (y la otra pasa a
 * automática); con una sola habilidad, tocarla la alterna entre manual y automática
 * ([onSelect], ver DuelFlyer.selectManual).
 */
@Composable
fun SkillBar(game: DuelGame, frame: Long, onSelect: (PetSkillEntity) -> Unit, modifier: Modifier = Modifier) {
    frame // se vuelve a pintar en cada fotograma
    val f = game.player
    val order = listOfNotNull(f.fighter.autoSkill, f.fighter.manualSkill).distinct()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
        for (skill in order) {
            val manual = skill == f.manualSkill
            val fraction = if (manual) game.manualReadyFraction(f) else game.autoReadyFraction(f)
            SkillButton(skill, manual, fraction, onClick = { onSelect(skill) })
        }
    }
}

/** Una habilidad de la barra: su icono con el aro de recarga y si es la manual o la automática. */
@Composable
private fun SkillButton(skill: PetSkillEntity, manual: Boolean, readyFraction: Double, onClick: () -> Unit) {
    val ready = readyFraction >= 1.0
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(if (manual) GameUi.WoodDark else GameUi.Inset)
                    .border(if (manual) 3.dp else 2.dp, if (manual) GameUi.Gold else GameUi.Outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                skill.icon?.let {
                    Image(painterResource(it), skill.name, Modifier.size(38.dp).alpha(if (ready || !manual) 1f else 0.45f))
                }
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
        Text(
            when {
                manual && ready -> "¡Toca la pantalla!"
                manual -> "Manual"
                else -> "Automática"
            },
            style = GameUi.text(11.sp, if (manual) GameUi.Gold else Color(0xFFE8DCC8)),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
