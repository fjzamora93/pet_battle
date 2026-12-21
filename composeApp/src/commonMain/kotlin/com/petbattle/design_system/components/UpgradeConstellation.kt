package com.petbattle.design_system.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.UpgradeKind
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.label
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.max
import kotlin.math.min

/** Color de cada rama de la constelación (el centro, dorado). */
fun upgradeColor(kind: UpgradeKind?): Color = when (kind) {
    UpgradeKind.speed -> Color(0xFF6FD3FF)
    UpgradeKind.damage -> Color(0xFFFF7A59)
    UpgradeKind.utility -> Color(0xFF9BE37A)
    null -> GameUi.Gold
}

/** Nombre de cada rama. */
fun upgradeKindLabel(kind: UpgradeKind?): String = when (kind) {
    UpgradeKind.speed -> "Velocidad"
    UpgradeKind.damage -> "Daño"
    UpgradeKind.utility -> "Utilidad"
    null -> "Común"
}

/** Nombre de una mejora. */
fun upgradeName(upgrade: SkillUpgrade, skill: PetSkillEntity? = null): String = when (upgrade) {
    SkillUpgrade.areaOfEffect -> "Área de efecto"
    SkillUpgrade.cooldown -> "Recarga I"
    SkillUpgrade.damage -> "Daño I"
    SkillUpgrade.effect -> "Potencia I"
    SkillUpgrade.cooldown2 -> "Recarga II"
    SkillUpgrade.projectileSpeed -> "Proyectil veloz"
    SkillUpgrade.damage2 -> "Daño II"
    SkillUpgrade.hitbox -> "Zona de golpe"
    SkillUpgrade.effect2 -> "Potencia II"
    SkillUpgrade.replica -> "Réplica"
    SkillUpgrade.coolingTouch -> "Choque en recarga"
    SkillUpgrade.breaking -> "Romper"
    SkillUpgrade.bounce -> "Rebote"
    SkillUpgrade.range -> "Alcance"
}

private fun pct(value: Double) = "${(value * 100).roundToInt()} %"

/** [value] con un decimal y coma (5,5). */
private fun oneDecimal(value: Double): String {
    val tenths = (value * 10).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10},${tenths % 10}"
}

/** Lo que mejora "Potencia" (utilidad) en el elemento [element], con [value] de más. */
private fun effectText(element: PetElement?, value: Double): String {
    val p = pct(value)
    return when (element) {
        PetElement.fire -> "Combustión +$p: el estallido al quemar a un enemigo que ya arde hace un $p más de daño."
        PetElement.water -> "Enfriado +$p: frena un $p más (−30 % pasa a −${(30 * (1 + value)).roundToInt()} %)."
        PetElement.electric -> "Parálisis +$p: dura un $p más."
        PetElement.earth -> "Resistencia por golpe +$p (+5 % pasa a +${oneDecimal(5 * (1 + value))} %)."
        PetElement.air -> "Vuelo y velocidad de proyectil por golpe +$p (+5 % pasa a +${oneDecimal(5 * (1 + value))} %)."
        PetElement.light -> "Confianza que sube cada acierto +$p."
        PetElement.darkness -> "Confianza que quita cada golpe +$p (−5 pasa a −${oneDecimal(5 * (1 + value))})."
        PetElement.blood -> "Curación del robo de vida +$p."
        null -> "El efecto de su elemento +$p."
    }
}

/** Qué hace una mejora en [skill] (su elemento y su columna deciden algunas). */
fun upgradeDescription(upgrade: SkillUpgrade, skill: PetSkillEntity): String = when (upgrade) {
    SkillUpgrade.areaOfEffect -> "Zona de golpe y partícula +${pct(SkillUpgrades.AREA_SIZE)}."
    SkillUpgrade.cooldown -> "Recarga −${pct(SkillUpgrades.COOLDOWN_1)}."
    SkillUpgrade.damage -> "Daño +${pct(SkillUpgrades.DAMAGE_1)}."
    SkillUpgrade.effect -> effectText(skill.element, SkillUpgrades.EFFECT_1)
    SkillUpgrade.cooldown2 -> "Recarga −${pct(SkillUpgrades.COOLDOWN_2)} (en vez de −${pct(SkillUpgrades.COOLDOWN_1)})."
    SkillUpgrade.projectileSpeed -> "El proyectil va un ${pct(SkillUpgrades.PROJECTILE_SPEED)} más rápido."
    SkillUpgrade.damage2 -> "Daño +${pct(SkillUpgrades.DAMAGE_2)} (en vez de +${pct(SkillUpgrades.DAMAGE_1)})."
    SkillUpgrade.hitbox -> "Zona de golpe +${pct(SkillUpgrades.HITBOX_SIZE)} (se suma a Área de efecto)."
    SkillUpgrade.effect2 -> effectText(skill.element, SkillUpgrades.EFFECT_2) + " (En vez de +${pct(SkillUpgrades.EFFECT_1)}.)"
    SkillUpgrade.replica -> if (SkillUpgrades.isProjectile(skill)) {
        "${pct(SkillUpgrades.REPLICA_CHANCE)} de probabilidad de lanzar un segundo proyectil con la mitad de daño " +
            "0,5 s después, en la misma dirección que el primero."
    } else {
        "${pct(SkillUpgrades.REPLICA_CHANCE)} de probabilidad de repetir el lanzamiento en la misma zona 0,5 s después, " +
            "a la mitad de tamaño y de daño. Si la habilidad ya hace su propia réplica, la de la copia también sale."
    }
    SkillUpgrade.coolingTouch -> {
        val touch = skill.element?.let { PetSkillsCatalog.touchByElement[it]?.name } ?: "la pasiva 1 de su elemento"
        "Mientras el anillo se recarga, chocar con el rival le aplica $touch (la pasiva 1 de su elemento)."
    }
    SkillUpgrade.breaking -> if (skill.range == SkillRange.cone) {
        "Cada ataque del rival que entra en el cono tiene un ${pct(SkillUpgrades.BREAK_CHANCE)} de probabilidad de romperse."
    } else {
        "${pct(SkillUpgrades.BREAK_CHANCE)} de probabilidad de romper cada ataque del rival con el que choca el proyectil" +
            (if (skill.element == PetElement.light) " (se suma a la de absorber de la luz)." else ".")
    }
    SkillUpgrade.bounce -> if (skill.range == SkillRange.short) {
        "Si llega al borde de la pantalla antes de acabar su recorrido, rebota una vez en vez de perderse."
    } else {
        "Al llegar al borde de la pantalla rebota una vez en vez de perderse, y vuelve a tirar la puntería."
    }
    SkillUpgrade.range -> "Recorre ${oneDecimal(SkillUpgrades.RANGE_BONUS)} lados más " +
        "(${oneDecimal(DuelBalance.SHORT_RANGE_FRACTION)} pasa a ${oneDecimal(DuelBalance.SHORT_RANGE_FRACTION + SkillUpgrades.RANGE_BONUS)})."
}

/** Ángulo de cada rama (radianes; 0 a la derecha, hacia abajo positivo): utilidad arriba, velocidad abajo a la izquierda, daño abajo a la derecha. */
private fun branchAngle(kind: UpgradeKind?): Double = when (kind) {
    UpgradeKind.utility -> -PI / 2
    UpgradeKind.speed -> PI * 5 / 6
    UpgradeKind.damage -> PI / 6
    null -> 0.0
}

/**
 * Posición de [upgrade] en la constelación, en fracciones del lado (0..1, el centro en 0,5): el
 * centro en medio; el rango 1 de cada rama, cerca; las dos de rango 2, más fuera y abiertas; el
 * rango 3 que las une, en medio de las dos y más fuera (Alcance, por fuera de Zona de golpe).
 */
private fun nodePosition(upgrade: SkillUpgrade): Offset {
    if (upgrade.rank == 0) return Offset(0.5f, 0.5f)
    val base = branchAngle(upgrade.kind)
    val (radius, angle) = when (upgrade.rank) {
        1 -> 0.17 to base
        2 -> {
            // La primera de las dos de rango 2 de su rama a un lado, la segunda al otro.
            val first = upgrade in setOf(SkillUpgrade.cooldown2, SkillUpgrade.damage2, SkillUpgrade.effect2)
            0.31 to base + (if (first) -0.42 else 0.42)
        }
        else -> if (upgrade == SkillUpgrade.range) 0.4 to base + 0.78 else 0.42 to base
    }
    return Offset((0.5 + radius * cos(angle)).toFloat(), (0.5 + radius * sin(angle)).toFloat())
}

/** Icono de cada mejora: el de su rama (la de utilidad, el de su elemento; el centro, una estrella). */
private fun upgradeIcon(upgrade: SkillUpgrade, skill: PetSkillEntity): GameIcon = when (upgrade.kind) {
    UpgradeKind.speed -> GameIcon.Speed
    UpgradeKind.damage -> GameIcon.Damage
    UpgradeKind.utility -> skill.element?.gameIcon ?: GameIcon.Elemental
    null -> GameIcon.Star
}

/** Lado de la constelación sin zoom: más que la pantalla, para moverse por ella y acercarse. */
private val ConstellationSide = 760.dp

/** Lado de cada estrella (mejora). */
private val NodeSize = 58.dp

/** Zoom máximo, sobre el que deja ver la constelación entera. */
private const val MAX_ZOOM = 3f

/**
 * El **árbol de mejoras** de [skill] como una constelación, a **pantalla completa**: en el centro,
 * Área de efecto (en el anillo, Choque en recarga); de él salen las tres ramas (utilidad, velocidad
 * y daño), con sus mejoras de rango 1, 2 y 3 (solo las que tiene esa habilidad:
 * SkillUpgrades.optionsFor). Las compradas brillan en el color de su rama; las que ya se pueden
 * comprar laten; las demás están apagadas.
 *
 * Se mueve arrastrando (en vertical y en horizontal) y se acerca o aleja pellizcando, con la rueda
 * del ratón o con los botones + y −; empieza entera a la vista. Arriba solo están la flecha para
 * volver al libro ([onClose]), los puntos ([pointsText], null para no enseñarlos) y Reset ([onReset]).
 * Tocar una estrella enseña abajo qué hace y, si se puede, el botón para desbloquearla ([onUnlock]).
 *
 * Con [free] (modo de pruebas) se lee todo y cualquiera se desbloquea, en cualquier orden. Sin él
 * (partida normal), las que no se han desbloqueado no se leen: llevan un **?** en vez de su icono y
 * su nombre, y se compran por ramas con [canAfford] (si alcanzan los puntos).
 */
@Composable
fun UpgradeConstellation(
    skill: PetSkillEntity,
    chosen: List<SkillUpgrade>,
    free: Boolean,
    canAfford: Boolean,
    pointsText: String?,
    onUnlock: (SkillUpgrade) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = SkillUpgrades.optionsFor(skill)
    var focused by remember(skill.id) { mutableStateOf<SkillUpgrade?>(null) }
    val pulse by rememberInfiniteTransition().animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse),
    )
    fun readable(u: SkillUpgrade) = free || u in chosen
    fun canUnlock(u: SkillUpgrade) = SkillUpgrades.canUnlock(skill, chosen, u, anyOrder = free)
    BoxWithConstraints(
        modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B1030), Color(0xFF1B1446)))),
    ) {
        val density = LocalDensity.current
        val sidePx = with(density) { ConstellationSide.toPx() }
        // Con zoom mínimo se ve entera (y algo más); al empezar, entera.
        val fit = with(density) { min(maxWidth.toPx(), maxHeight.toPx()) } / sidePx
        var zoom by remember(skill.id) { mutableFloatStateOf(fit * 0.95f) }
        var pan by remember(skill.id) { mutableStateOf(Offset.Zero) }
        val viewW = with(density) { maxWidth.toPx() }
        val viewH = with(density) { maxHeight.toPx() }
        // Sin perder la constelación de vista: el centro no se aleja más de medio lado (con zoom) del de la pantalla.
        fun clampPan(p: Offset, z: Float): Offset {
            val limitX = max(0f, sidePx * z / 2 - viewW / 4)
            val limitY = max(0f, sidePx * z / 2 - viewH / 4)
            return Offset(p.x.coerceIn(-limitX, limitX), p.y.coerceIn(-limitY, limitY))
        }
        fun zoomBy(factor: Float) {
            zoom = (zoom * factor).coerceIn(fit * 0.7f, MAX_ZOOM)
            pan = clampPan(pan, zoom)
        }
        Box(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                // Arrastrar mueve; pellizcar acerca o aleja.
                .pointerInput(skill.id) {
                    detectTransformGestures { _, dragged, pinch, _ ->
                        zoom = (zoom * pinch).coerceIn(fit * 0.7f, MAX_ZOOM)
                        pan = clampPan(pan + dragged, zoom)
                    }
                }
                // La rueda del ratón, en el escritorio.
                .pointerInput(skill.id) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Scroll) {
                                val dy = event.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                                if (dy != 0f) zoomBy(if (dy > 0) 0.9f else 1.1f)
                            }
                        }
                    }
                },
        ) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .wrapContentSize(unbounded = true)
                    .requiredSize(ConstellationSide)
                    .graphicsLayer {
                        scaleX = zoom
                        scaleY = zoom
                        translationX = pan.x
                        translationY = pan.y
                    },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    // Estrellas de fondo, siempre las mismas.
                    val rnd = Random(7)
                    repeat(110) {
                        val p = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height)
                        drawCircle(Color.White.copy(alpha = 0.15f + 0.35f * rnd.nextFloat()), radius = 0.6f + 1.4f * rnd.nextFloat(), center = p)
                    }
                    // Líneas entre cada mejora y las anteriores de las que sale (los nodos de unión, dos).
                    for (u in options) for (parent in u.parents.filter { it in options }) {
                        val a = nodePosition(parent).let { Offset(it.x * size.width, it.y * size.height) }
                        val b = nodePosition(u).let { Offset(it.x * size.width, it.y * size.height) }
                        val lit = u in chosen && parent in chosen
                        val open = u !in chosen && parent in chosen
                        val color = upgradeColor(u.kind)
                        drawLine(
                            color = when {
                                lit -> color
                                open -> color.copy(alpha = 0.35f + 0.4f * pulse)
                                else -> Color.White.copy(alpha = 0.18f)
                            },
                            start = a, end = b,
                            strokeWidth = if (lit) 5f else 3f,
                            pathEffect = if (lit) null else PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                        )
                    }
                    // Halo de las compradas.
                    for (u in chosen) {
                        if (u !in options) continue
                        val c = nodePosition(u).let { Offset(it.x * size.width, it.y * size.height) }
                        drawCircle(
                            Brush.radialGradient(listOf(upgradeColor(u.kind).copy(alpha = 0.55f), Color.Transparent), center = c, radius = NodeSize.toPx() * 1.1f),
                            radius = NodeSize.toPx() * 1.1f, center = c,
                        )
                    }
                }
                for (u in options) {
                    val pos = nodePosition(u)
                    val owned = u in chosen
                    val open = canUnlock(u)
                    val color = upgradeColor(u.kind)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset(ConstellationSide * pos.x - NodeSize * 0.9f, ConstellationSide * pos.y - NodeSize / 2)
                            .width(NodeSize * 1.8f),
                    ) {
                        Box(
                            Modifier
                                .size(NodeSize)
                                .clip(CircleShape)
                                .background(if (owned) color.copy(alpha = 0.85f) else Color(0xFF151A3A))
                                .border(
                                    width = if (u == focused) 4.dp else 2.dp,
                                    color = when {
                                        owned -> Color.White
                                        open -> color.copy(alpha = pulse)
                                        else -> Color.White.copy(alpha = 0.25f)
                                    },
                                    shape = CircleShape,
                                )
                                .clickable { focused = u },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (readable(u)) {
                                GameIconImage(upgradeIcon(u, skill), NodeSize * 0.55f, Modifier.alpha(if (owned || open) 1f else 0.55f))
                            } else {
                                // Sin desbloquear (partida normal): no se sabe qué es.
                                Text("?", style = GameUi.title(26.sp, if (open) GameUi.TextLight else GameUi.TextMuted))
                            }
                        }
                        if (readable(u)) {
                            Text(
                                upgradeName(u, skill),
                                style = GameUi.text(12.sp, if (owned) color else if (open) GameUi.TextLight else GameUi.TextMuted),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }

        // Arriba: la flecha para volver al libro; a la derecha, los puntos, Reset y el zoom.
        Row(
            Modifier.fillMaxWidth().safeDrawingPadding().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WoodIconButton(GameIcon.ArrowDown, "Volver al libro", onClose, Modifier.rotate(90f), size = 44.dp)
            Spacer(Modifier.weight(1f))
            pointsText?.let { OutlinedText(it, GameUi.title(15.sp, GameUi.Gold), outlineWidth = 4f) }
            if (chosen.isNotEmpty()) WoodButton("Reset", onReset)
            WoodButton("−", { zoomBy(0.8f) })
            WoodButton("+", { zoomBy(1.25f) })
        }

        // Abajo, la mejora tocada: qué hace (si ya se puede leer) y el botón para desbloquearla.
        focused?.takeIf { it in options }?.let { u ->
            val owned = u in chosen
            val open = canUnlock(u)
            Column(
                Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(10.dp).widthIn(max = 560.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp)).background(GameUi.Surface)
                    .border(1.dp, GameUi.SurfaceEdge, RoundedCornerShape(10.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (readable(u)) {
                        GameIconImage(upgradeIcon(u, skill), 22.dp)
                        Text(" ${upgradeName(u, skill)}", style = GameUi.text(16.sp, upgradeColor(u.kind)), modifier = Modifier.weight(1f))
                        Text("${upgradeKindLabel(u.kind)} · rango ${u.rank}", style = GameUi.text(13.sp, GameUi.TextMuted))
                    } else {
                        Text("?", style = GameUi.text(16.sp, upgradeColor(u.kind)), modifier = Modifier.weight(1f))
                        Text("Rango ${u.rank}", style = GameUi.text(13.sp, GameUi.TextMuted))
                    }
                }
                if (readable(u)) Text(upgradeDescription(u, skill), style = GameUi.bodyText(15.sp))
                when {
                    owned -> Text("Desbloqueada.", style = GameUi.text(14.sp, GameUi.Success))
                    open -> WoodButton(
                        if (free) "Desbloquear" else "Desbloquear (${SkillUpgrades.UPGRADE_COST} punto)",
                        if (canAfford) ({ onUnlock(u) }) else null,
                    )
                    else -> Text("Antes hay que desbloquear la anterior de su rama.", style = GameUi.bodyText(14.sp, GameUi.Danger))
                }
                if (open && !canAfford) {
                    Text("No te quedan puntos: se ganan subiendo de nivel y dándole plumas.", style = GameUi.bodyText(14.sp, GameUi.Danger))
                }
            }
        }
    }
}
