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
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.features.combat.domain.DuelBalance
import androidx.compose.foundation.layout.fillMaxWidth
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.design_system.components.GameBar
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.presentation.game.DuelFlyer
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import org.jetbrains.compose.resources.painterResource
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.font.FontWeight
import com.petbattle.features.combat.presentation.game.DuelSideStats

/** Ancho de la barra lateral del duelo (fuera de la arena): estrecha, para que la arena mande. */
val DuelSidebarWidth = 180.dp

/**
 * Ficha de un luchador en la barra lateral del duelo, de arriba abajo:
 * - su pájaro, nombre y nivel;
 * - sus **puntos de vida**: barra grande y "actual / 100", que va bajando con cada golpe;
 * - sus **stats de combate** de ahora, con su icono: ataque (daño por golpe, [hitDamage]),
 *   velocidad (ataques por segundo, con lo ganado con la electricidad), confianza, resistencia
 *   (tierra), velocidad de vuelo ganada (aire) y probabilidad de romper ataques de su automática
 *   (su extra de luz —lo que la confianza pasa de 100—, si es de luz, más sus mejoras de romper; 0 si no tiene);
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
                        style = GameUi.text(12.sp, if (isPlayer) GameUi.Gold else GameUi.Danger),
                    )
                }
            }
            // Puntos de vida.
            Text("Vida  ${ceil(flyer.health).toInt()} / ${flyer.maxHealth.toInt()}", style = GameUi.text(13.sp))
            // Más corta si empieza con menos de 100 de vida (y más larga con más, hasta el ancho).
            GameBar(
                flyer.healthFraction.toFloat(),
                if (isPlayer) GameUi.Green else Color(0xFFE0533F),
                Modifier.fillMaxWidth(flyer.healthBarScale.coerceAtMost(1f)),
                height = 12.dp,
            )
            // Stats de combate.
            SectionTitle("Stats")
            StatLine(GameIcon.Damage, "Ataque", hitDamage.format(1), if (flyer.frenzy > 1.0) frenzyColor(flyer.frenzy) else Color.White)
            // Pico y garras: se afilan en el duelo; por encima de 100, frenesí.
            val sharp = flyer.sharpness
            StatLine(
                GameIcon.Beak, "Pico y garras", "${sharp.toInt()} %",
                when {
                    sharp > DuelBalance.SHARP_FULL -> frenzyColor(flyer.frenzy)
                    sharp < DuelBalance.SHARP_FULL -> GameUi.Danger
                    else -> Color.White
                },
            )
            // Todo con el valor de ahora: dorado si está por encima de lo normal y rojo si por debajo (p. ej. enfriado).
            val attacks = flyer.currentAttacksPerSecond
            StatLine(GameIcon.Speed, "Velocidad de ataque", "${attacks.format(2)}/s", changedColor(attacks, fighter.stats.attacksPerSecond))
            StatLine(GameIcon.Confidence, "Confianza", "${flyer.confidence.roundToInt()}", changedColor(flyer.confidence, fighter.stats.confidence))
            // Siempre a la vista, aunque estén a 0 (empiezan así y suben en el duelo).
            StatLine(GameIcon.Earth, "Resistencia", "${(flyer.resistance * 100).roundToInt()} %", if (flyer.resistance > 0.0) GameUi.Gold else Color.White)
            val flight = flyer.currentFlightFactor
            StatLine(GameIcon.Air, "Velocidad de vuelo", "${(flight * 100).roundToInt()} %", changedColor(flight, fighter.speedFactor))
            // Velocidad de sus disparos de aire, en % de la normal (sube con cada golpe de aire).
            val projectile = 1 + flyer.projectileHaste
            StatLine(GameIcon.Air, "Vel. de proyectil", "${(projectile * 100).roundToInt()} %", changedColor(projectile, 1.0))
            // Habilidades.
            SectionTitle("Habilidades")
            // La pasiva y las de ahora (el jugador puede cambiar en pleno combate cuál es la manual).
            // Romper / absorber es de la habilidad (no del pájaro): va a su lado, si lo tiene.
            fighter.passiveSkill?.let { SkillLine(it) }
            flyer.autoSkill?.let { SkillLine(it, breakNote(flyer, it)) }
            flyer.manualSkill?.let { SkillLine(it, breakNote(flyer, it)) }
        }
    }
}

/**
 * Color del frenesí según su multiplicador: dorado hasta ×2, naranja hasta ×3, rojo hasta ×5 y
 * carmesí desde ×5 (los umbrales de DuelBalance.FRENZY_ALERT_MULTIPLIERS).
 */
fun frenzyColor(multiplier: Double): Color {
    val (two, three, five) = DuelBalance.FRENZY_ALERT_MULTIPLIERS
    return when {
        multiplier >= five -> Color(0xFFFF2D6F)
        multiplier >= three -> Color(0xFFFF5A3C)
        multiplier >= two -> Color(0xFFFF9F43)
        else -> GameUi.Gold
    }
}

/** Cuántos umbrales de aviso del frenesí ha pasado [multiplier] (0 a 3). */
private fun frenzyLevel(multiplier: Double) = DuelBalance.FRENZY_ALERT_MULTIPLIERS.count { multiplier >= it }

/** Segundos que dura el pulso al pasar un umbral del frenesí. */
private const val FRENZY_PULSE_SECONDS = 0.6

/**
 * Recuerda el último umbral del frenesí y cuándo se pasó: devuelve la fuerza del pulso (1 justo
 * al pasarlo, 0 pasados [FRENZY_PULSE_SECONDS]). Al volver la gracia (oleada nueva) se olvida.
 */
private class FrenzyPulse {
    private var level = 0
    private var at = -10.0

    fun strength(game: DuelGame): Float {
        val now = frenzyLevel(game.arenaFrenzy)
        if (now < level) level = now
        if (now > level) {
            level = now
            at = game.time
        }
        val age = game.time - at
        return if (age in 0.0..FRENZY_PULSE_SECONDS) (1 - age / FRENZY_PULSE_SECONDS).toFloat() else 0f
    }
}

/**
 * Tinte rojizo de toda la arena con el frenesí: más intenso cuanto más alto (hasta un tope) y con un
 * destello al pasar cada umbral (×2, ×3, ×5). Sin frenesí no se ve.
 */
@Composable
fun FrenzyTint(game: DuelGame, frame: Long, modifier: Modifier = Modifier) {
    frame // se vuelve a pintar en cada fotograma
    val pulse = remember { FrenzyPulse() }.strength(game)
    val frenzy = game.arenaFrenzy
    if (game.finished || frenzy <= 1.0) return
    val alpha = (min(0.22, (frenzy - 1) * 0.04) + 0.18 * pulse).toFloat()
    Box(modifier.background(frenzyColor(frenzy).copy(alpha = alpha)))
}

/**
 * Aviso del frenesí, arriba en el centro de la arena (no sale si no hay frenesí, DuelGame.frenzyEnabled):
 * - durante la **gracia**, *"Afilando picos y garras · 7 s"* (los segundos que faltan);
 * - después, *"¡Frenesí! ×2,3"* con el mayor multiplicador de los que vuelan, del color de su
 *   umbral ([frenzyColor]) y un pulso al pasar cada uno (×2, ×3, ×5).
 */
@Composable
fun FrenzyBanner(game: DuelGame, frame: Long, modifier: Modifier = Modifier) {
    frame // se vuelve a pintar en cada fotograma
    val pulse = remember { FrenzyPulse() }.strength(game)
    // Sin frenesí en este combate (alguno lleva 3 habilidades): no hay aviso.
    if (game.finished || !game.frenzyEnabled) return
    val grace = game.graceLeft
    val frenzy = game.arenaFrenzy
    val (text, color) = when {
        grace > 0.0 -> "Afilando picos y garras · ${ceil(grace).toInt()} s" to Color.White
        frenzy > 1.0 -> "¡Frenesí! ×${frenzy.format(1)}" to frenzyColor(frenzy)
        else -> "¡Frenesí!" to GameUi.Gold
    }
    Box(
        modifier
            .graphicsLayer { scaleX = 1f + 0.25f * pulse; scaleY = 1f + 0.25f * pulse }
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCC2A1B10))
            .border(1.5.dp, color.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(text, style = GameUi.text(if (grace > 0.0) 14.sp else 18.sp, color))
    }
}

/** Color de un stat según su valor de ahora frente al de partida: dorado si ha subido, rojo si ha bajado. */
private fun changedColor(now: Double, start: Double): Color = when {
    now > start + 1e-6 -> GameUi.Gold
    now < start - 1e-6 -> GameUi.Danger
    else -> Color.White
}

/** Título pequeño de una sección de la ficha. */
@Composable
private fun SectionTitle(text: String) {
    Text(text, style = GameUi.text(12.sp, GameUi.Gold), modifier = Modifier.padding(top = 2.dp))
}

/** Icono y nombre de una habilidad, en pequeño. */
@Composable
private fun SkillLine(skill: PetSkillEntity, note: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(18.dp)) }
        Spacer(Modifier.width(4.dp))
        Text(skill.name, style = GameUi.text(12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        note?.let { Text(it, style = GameUi.text(12.sp, GameUi.Gold)) }
    }
}

/**
 * Probabilidad de romper los ataques enemigos de [skill]: la de su mejora de Romper y, en los
 * proyectiles de luz, también el extra de luz de [flyer] (absorben en vez de romper). Null si es 0 %.
 */
private fun breakNote(flyer: DuelFlyer, skill: PetSkillEntity): String? {
    // Romper (rango 3 del árbol) más, en las de luz, su extra de luz (que absorbe en vez de romper).
    val bonus = SkillUpgrades.breakChance(flyer.upgradesOf(skill))
    val light = skill.element == PetElement.light && SkillUpgrades.isProjectile(skill)
    val chance = bonus + if (light) flyer.lightExtra else 0.0
    if (chance <= 0.0) return null
    return "${if (light) "absorbe" else "rompe"} ${(chance * 100).roundToInt()} %"
}

/** Una línea de stat: icono, nombre y valor. */
@Composable
private fun StatLine(icon: GameIcon, label: String, value: String, color: Color = Color.White) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GameIconImage(icon, 16.dp)
        Spacer(Modifier.width(4.dp))
        Text(label, style = GameUi.text(12.sp, GameUi.TextMuted), modifier = Modifier.weight(1f))
        Text(value, style = GameUi.text(12.sp, color))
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
 * Resumen del final: quién ha ganado, lo que se lleva la mascota ganadora (el oro, [gold], con el
 * aviso del 50 % de más si todo el equipo estaba bien cuidado, [wellCaredBonus]; la experiencia,
 * [xp]; los puntos de habilidad [skillPoints] si ha subido de nivel; en la campaña,
 * quién ha aprendido la habilidad del jefe, [message]), las estadísticas de los dos bandos
 * ([playerStats], [opponentStats]) y lo que ha durado ([seconds]). No se cierra solo: se vuelve
 * con el botón Aceptar ([onExit]).
 */
@Composable
fun DuelResult(
    playerWon: Boolean,
    winnerName: String,
    gold: Int,
    onExit: () -> Unit,
    playerStats: DuelSideStats,
    opponentStats: DuelSideStats,
    seconds: Double,
    modifier: Modifier = Modifier,
    skillPoints: Int = 0,
    message: String? = null,
    xp: Int = 0,
    wellCaredBonus: Boolean = false,
) {
    WoodPanel(modifier) {
        Column(
            Modifier.padding(horizontal = 24.dp, vertical = 14.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            OutlinedText(
                if (playerWon) "¡Victoria!" else "Derrota",
                GameUi.title(28.sp, if (playerWon) GameUi.Gold else Color.White),
            )
            Spacer(Modifier.height(6.dp))
            InsetPanel(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("$winnerName gana el combate", style = GameUi.text(16.sp, GameUi.TextLight), textAlign = TextAlign.Center)
                Text("+$gold de oro", style = GameUi.text(16.sp, GameUi.Gold))
                if (wellCaredBonus) Text("(+50 % por equipo bien cuidado)", style = GameUi.noteText(13.sp))
                if (xp > 0) Text("+$xp de experiencia para $winnerName", style = GameUi.text(15.sp, GameUi.Gold), textAlign = TextAlign.Center)
                if (skillPoints > 0) Text("¡Sube de nivel! +$skillPoints punto de habilidad", style = GameUi.text(15.sp, GameUi.Gold))
                message?.let { Text(it, style = GameUi.bodyText(15.sp, GameUi.Success), textAlign = TextAlign.Center) }
                Spacer(Modifier.height(6.dp))
                StatsTable(playerStats, opponentStats, seconds)
            }
            Spacer(Modifier.height(12.dp))
            WoodButton("Aceptar", onExit)
        }
    }
}

/** Tabla de estadísticas del resumen: una fila por dato, tu equipo a la izquierda y los rivales a la derecha. */
@Composable
private fun StatsTable(mine: DuelSideStats, theirs: DuelSideStats, seconds: Double) {
    val total = seconds.toInt()
    val rows = listOf(
        Triple("Daño hecho", mine.damageDealt.roundToInt().toString(), theirs.damageDealt.roundToInt().toString()),
        Triple("Ataques lanzados", mine.attacks.toString(), theirs.attacks.toString()),
        Triple("Golpes acertados", mine.hits.toString(), theirs.hits.toString()),
        Triple("Vida recuperada", mine.healed.roundToInt().toString(), theirs.healed.roundToInt().toString()),
        Triple("Rivales derribados", mine.knockouts.toString(), theirs.knockouts.toString()),
    )
    val label = GameUi.bodyText(color = GameUi.Gold)
    val value = GameUi.bodyText()
    Column(
        // Va dentro del InsetPanel del resumen: ya tiene fondo oscuro.
        Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row {
            Spacer(Modifier.width(150.dp))
            Text("Tu equipo", style = label.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(84.dp), textAlign = TextAlign.End)
            Text("Rivales", style = label.copy(fontWeight = FontWeight.Bold), modifier = Modifier.width(84.dp), textAlign = TextAlign.End)
        }
        for ((name, a, b) in rows) {
            Row {
                Text(name, style = label, modifier = Modifier.width(150.dp))
                Text(a, style = value, modifier = Modifier.width(84.dp), textAlign = TextAlign.End)
                Text(b, style = value, modifier = Modifier.width(84.dp), textAlign = TextAlign.End)
            }
        }
        Spacer(Modifier.height(4.dp))
        Text("Duración: ${total / 60}:${(total % 60).toString().padStart(2, '0')}", style = label)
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
        // Sobre la arena (cualquier fondo): con contorno.
        OutlinedText(
            when {
                manual && ready -> "¡Toca la pantalla!"
                manual -> "Manual"
                else -> "Automática"
            },
            GameUi.title(13.sp, if (manual) GameUi.Gold else GameUi.TextLight),
            maxLines = 1, overflow = TextOverflow.Ellipsis, outlineWidth = 4f,
        )
    }
}
