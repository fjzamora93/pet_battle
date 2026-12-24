package com.petbattle.features.combat.presentation.widgets

import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import com.petbattle.design_system.components.DecoyKindPortrait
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.unit.Dp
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
    // Sin caja propia: va sobre la superficie oscura de la barra lateral (o del diálogo), a todo su ancho.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Los rivales de los escenarios intermedios, con el señuelo con el que se dibujan.
            fighter.look?.let { DecoyKindPortrait(it, 32.dp) }
                ?: BirdFrame(fighter.species, 32.dp, sheet = if (referenceModel) BirdSheet.sheet else fighter.species.sheet)
            Spacer(Modifier.width(4.dp))
            Text(fighter.name, style = GameUi.text(if (fighter.look == null) 14.sp else 12.sp), maxLines = if (fighter.look == null) 1 else 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(
                "${if (isPlayer) "Tú" else "Rival"} · Nv.${fighter.level}",
                style = GameUi.text(11.sp, if (isPlayer) GameUi.Gold else GameUi.Danger),
            )
        }
        // Puntos de vida: la barra (más corta si empieza con menos de 100) y el número al lado.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                GameBar(
                    flyer.healthFraction.toFloat(),
                    if (isPlayer) GameUi.Green else Color(0xFFE0533F),
                    Modifier.fillMaxWidth(flyer.healthBarScale.coerceAtMost(1f)),
                    height = 12.dp,
                )
            }
            Text(" ${ceil(flyer.health).toInt()}/${ceil(flyer.maxHealth).toInt()}", style = GameUi.text(12.sp))
        }
        // Stats de combate, dos por fila (icono y valor; el nombre, al leerlo en voz alta).
        // Todo con el valor de ahora: dorado si está por encima de lo normal y rojo si por debajo (p. ej. enfriado).
        val frenzy = if (flyer.frenzy > 1.0) frenzyColor(flyer.frenzy) else Color.White
        val attacks = flyer.currentAttacksPerSecond
        val flight = flyer.currentFlightFactor
        // Velocidad de sus disparos de aire, en % de la normal (sube con cada golpe de aire).
        val projectile = 1 + flyer.projectileHaste
        val stats = listOf(
            Triple(GameIcon.Damage, "Ataque" to hitDamage.format(1), frenzy),
            // Frenesí: multiplica el daño; crece pasada la gracia.
            Triple(GameIcon.Combat, "Frenesí" to "×${flyer.frenzy.format(2)}", frenzy),
            Triple(GameIcon.Speed, "Velocidad de ataque" to "${attacks.format(2)}/s", changedColor(attacks, fighter.stats.attacksPerSecond)),
            Triple(GameIcon.Confidence, "Confianza" to "${flyer.confidence.roundToInt()}", changedColor(flyer.confidence, fighter.stats.confidence)),
            // Siempre a la vista, aunque estén a 0 (empiezan así y suben en el duelo).
            Triple(GameIcon.Earth, "Resistencia" to "${(flyer.resistance * 100).roundToInt()}%", if (flyer.resistance > 0.0) GameUi.Gold else Color.White),
            Triple(GameIcon.Air, "Velocidad de vuelo" to "${(flight * 100).roundToInt()}%", changedColor(flight, fighter.speedFactor)),
            Triple(GameIcon.Range, "Velocidad de proyectil" to "${(projectile * 100).roundToInt()}%", changedColor(projectile, 1.0)),
        )
        for (pair in stats.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((icon, text, color) in pair) StatLine(icon, text.first, text.second, color, Modifier.weight(1f))
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        // La pasiva y las de ahora (el jugador puede cambiar en pleno combate cuál es la manual), en
        // iconos; romper / absorber es de la habilidad (no del pájaro): va debajo de la suya, si lo tiene.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            fighter.passiveSkill?.let { SkillChip(it) }
            flyer.autoSkill?.let { SkillChip(it, breakNote(flyer, it)) }
            flyer.manualSkill?.let { SkillChip(it, breakNote(flyer, it)) }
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
 * - durante la **gracia**, *"Frenesí en 7 s"* (los segundos que faltan);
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
        grace > 0.0 -> "Frenesí en ${ceil(grace).toInt()} s" to Color.White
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

/** Lo que lleva el combate, en tiempo real ("0:23"), arriba en el centro de la arena. */
@Composable
fun FightClock(game: DuelGame, frame: Long, modifier: Modifier = Modifier) {
    frame // se vuelve a pintar en cada fotograma
    val total = game.totalFightSeconds.toInt()
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.clip(shape).background(Color(0xCC2A1B10)).border(1.5.dp, GameUi.SurfaceEdge, shape).padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        GameIconImage(GameIcon.Hourglass, 20.dp)
        Text("${total / 60}:${(total % 60).toString().padStart(2, '0')}", style = GameUi.text(18.sp))
    }
}

/** Color de un stat según su valor de ahora frente al de partida: dorado si ha subido, rojo si ha bajado. */
private fun changedColor(now: Double, start: Double): Color = when {
    now > start + 1e-6 -> GameUi.Gold
    now < start - 1e-6 -> GameUi.Danger
    else -> Color.White
}

/** Una habilidad de la ficha: su icono y, debajo, lo que rompe o absorbe (si lo hace). */
@Composable
private fun SkillChip(skill: PetSkillEntity, note: String? = null) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(32.dp)) }
        note?.let { Text(it, style = GameUi.text(10.sp, GameUi.Gold)) }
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
    return "${if (light) "absorbe" else "rompe"} ${(chance * 100).roundToInt()}%"
}

/** Un stat de la ficha: icono y valor ([label], para leerlo en voz alta). */
@Composable
private fun StatLine(icon: GameIcon, label: String, value: String, color: Color = Color.White, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        GameIconImage(icon, 18.dp, contentDescription = label)
        Spacer(Modifier.width(4.dp))
        Text(value, style = GameUi.text(13.sp, color), maxLines = 1)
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
 * Resumen del final, **corto** (cabe sin scroll en un móvil apaisado): si se ha ganado; en una fila, lo que
 * se lleva (el oro, [gold], con "+50 %" si todo el equipo estaba bien cuidado, [wellCaredBonus]; la
 * experiencia, [xp], de la ganadora, [winnerName]; los puntos de habilidad [skillPoints] si ha subido de
 * nivel) y lo que ha durado ([seconds]); en la campaña, quién ha aprendido la habilidad del jefe
 * ([message]); y una tabla con lo de los dos bandos ([playerStats], [opponentStats]). No se cierra solo: se
 * vuelve con el botón Aceptar ([onExit]).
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
    WoodPanel(modifier.widthIn(max = 480.dp)) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            OutlinedText(
                if (playerWon) "¡Victoria!" else "Derrota",
                GameUi.title(24.sp, if (playerWon) GameUi.Gold else Color.White),
            )
            InsetPanel(
                Modifier.weight(1f, fill = false), padding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val total = seconds.toInt()
                    ResultItem(GameIcon.Coin, "Oro", "+$gold" + if (wellCaredBonus) " (+50 %)" else "", GameUi.Gold)
                    if (xp > 0) ResultItem(GameIcon.Star, "Experiencia", "$winnerName +$xp XP", GameUi.Gold)
                    if (skillPoints > 0) ResultItem(GameIcon.Skills, "Sube de nivel", "¡Sube de nivel!", GameUi.Success)
                    ResultItem(GameIcon.Hourglass, "Duración", "${total / 60}:${(total % 60).toString().padStart(2, '0')}", GameUi.TextLight)
                }
                message?.let { Text(it, style = GameUi.bodyText(14.sp, GameUi.Success), textAlign = TextAlign.Center) }
                StatsTable(playerStats, opponentStats)
            }
            WoodButton("Aceptar", onExit)
        }
    }
}

/** Un dato del resumen: su icono ([label], para leerlo en voz alta) y su texto. */
@Composable
private fun ResultItem(icon: GameIcon, label: String, text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        GameIconImage(icon, 22.dp, contentDescription = label)
        Text(text, style = GameUi.text(15.sp, color), maxLines = 1)
    }
}

/** Tabla del resumen: una fila por bando y una columna por dato (así ocupa poco alto). */
@Composable
private fun StatsTable(mine: DuelSideStats, theirs: DuelSideStats) {
    @Composable
    fun line(name: String, damage: String, hits: String, healed: String, style: TextStyle) {
        Row {
            Text(name, style = GameUi.bodyText(14.sp, GameUi.Gold), modifier = Modifier.width(80.dp))
            for (value in listOf(damage, hits, healed)) Text(value, style = style, modifier = Modifier.width(76.dp), textAlign = TextAlign.End)
        }
    }

    /** Los datos de un bando: el daño, los golpes acertados de los lanzados y la vida recuperada. */
    @Composable
    fun side(name: String, stats: DuelSideStats) = line(
        name, stats.damageDealt.roundToInt().toString(), "${stats.hits}/${stats.attacks}", stats.healed.roundToInt().toString(), GameUi.bodyText(14.sp),
    )
    Column {
        line("", "Daño", "Golpes", "Curación", GameUi.bodyText(14.sp, GameUi.Gold))
        side("Tu equipo", mine)
        side("Rivales", theirs)
    }
}

/**
 * Barra de habilidades del jugador (en el combate, abajo en la pestaña Controles de la barra
 * lateral; en el señuelo, abajo en el centro de la arena): sus dos habilidades, siempre en el mismo
 * orden (las de sus huecos 1 y 2). La **manual** sale seleccionada (aro dorado y "Manual"; cuando
 * está lista, "¡Toca la pantalla!"); la otra, sin seleccionar ("Automática"), en gris y con un velo
 * encima: no se lanza tocando. Cada una con un aro
 * que se llena mientras se recarga. Tocar la automática la hace manual (y la otra pasa a
 * automática); con una sola habilidad, tocarla la alterna entre manual y automática
 * ([onSelect], ver DuelFlyer.selectManual). Con el **ataque automático** ([autoAttack]) las dos salen como
 * automáticas y no se tocan. [spacing]: separación entre las dos (menos en la barra lateral).
 */
@Composable
fun SkillBar(game: DuelGame, frame: Long, onSelect: (PetSkillEntity) -> Unit, modifier: Modifier = Modifier, spacing: Dp = 14.dp, autoAttack: Boolean = false) {
    frame // se vuelve a pintar en cada fotograma
    val f = game.player
    val order = listOfNotNull(f.fighter.autoSkill, f.fighter.manualSkill).distinct()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(spacing), verticalAlignment = Alignment.Top) {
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
