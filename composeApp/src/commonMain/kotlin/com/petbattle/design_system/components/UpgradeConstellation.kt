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
import com.petbattle.shared_features.pet_skills.domain.entities.MegasparkSkill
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.LaunchedEffect
import com.petbattle.shared_features.pet_status.domain.TrainingRules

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
    SkillUpgrade.mist -> if (skill?.element == PetElement.darkness) "Bruma oscura" else "Bruma"
    SkillUpgrade.staticCharge -> "Estática"
    SkillUpgrade.lightningSpeed -> "Velocidad del rayo I"
    SkillUpgrade.lightningRam -> "Velocidad del rayo II"
    SkillUpgrade.longBounce -> "Rebote"
    SkillUpgrade.longBounce2 -> "Rebote II"
    SkillUpgrade.longBounce3 -> "Rebote III"
    SkillUpgrade.fork -> "Bifurcación"
    SkillUpgrade.fork2 -> "Bifurcación II"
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
    SkillUpgrade.mist -> "Cada acierto deja una ${if (skill.element == PetElement.darkness) "bruma oscura" else "bruma"} en ese sitio durante todo el combate. " +
        "El enemigo que la cruza vuela un ${pct(SkillUpgrades.MIST_SLOW)} más despacio; varias brumas juntas se suman (hasta −${pct(SkillUpgrades.MIST_MAX_SLOW)})."
    SkillUpgrade.staticCharge -> "Cada acierto deja al enemigo cargado de estática hasta que le alcanza un ataque de agua " +
        "(Disparo de agua o Marea): entonces recibe un golpe más y queda paralizado, como con la electricidad."
    SkillUpgrade.lightningSpeed -> "El rayo ya no te sigue: cruza la pantalla en línea recta. Si te toca, te envuelve en rayos y multiplica tu velocidad de vuelo por " +
        "${oneDecimal(SkillUpgrades.LIGHTNING_SPEED_FACTOR)} durante ${oneDecimal(SkillUpgrades.LIGHTNING_SPEED_SECONDS)} s."
    SkillUpgrade.lightningRam -> "Mientras dura la Velocidad del rayo, atraviesas al enemigo al chocar y lo paralizas, además de aplicarle tu pasiva."
    SkillUpgrade.longBounce -> if (skill.special is MegasparkSkill) {
        "El rayo rebota una vez en ti en vez de perderse, y vuelve a tirar la puntería."
    } else {
        "Al llegar al borde de la pantalla rebota una vez en vez de perderse, y vuelve a tirar la puntería."
    }
    SkillUpgrade.longBounce2 -> "Rebota una vez más (se suma a Rebote)."
    SkillUpgrade.longBounce3 -> "Rebota otra vez más (se suma a Rebote y Rebote II)."
    SkillUpgrade.fork -> (if (skill.special is MegasparkSkill) "Donde rebotaría, el rayo se divide en dos" else "Al chocar con el borde se divide en dos proyectiles") +
        " con la mitad de daño y de zona de golpe. Pueden acertar los dos. No gasta rebotes."
    SkillUpgrade.fork2 -> "Los proyectiles bifurcados pueden volver a dividirse, con un cuarto del daño y de la zona de golpe del original."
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
 * rango 3 que las une, en medio de las dos y más fuera (Alcance, por fuera de Zona de golpe). Las de
 * rango 3 que salen solo de Réplica (Bruma, Estática, Velocidad del rayo I), por fuera de Réplica; la
 * de rango 4 (Velocidad del rayo II), aún más fuera, siguiendo esa línea. En la activa 3, Rebote
 * III y Bifurcación II, cada una por fuera de la suya (Rebote II y Bifurcación).
 */
private fun nodePosition(upgrade: SkillUpgrade): Offset {
    if (upgrade.rank == 0) return Offset(0.5f, 0.5f)
    val base = branchAngle(upgrade.kind)
    val (radius, angle) = when (upgrade.rank) {
        1 -> 0.17 to base
        2 -> {
            // La primera de las dos de rango 2 de su rama a un lado, la segunda al otro.
            val first = upgrade in setOf(SkillUpgrade.cooldown2, SkillUpgrade.damage2, SkillUpgrade.effect2, SkillUpgrade.longBounce2)
            0.31 to base + (if (first) -0.42 else 0.42)
        }
        3 -> when (upgrade) {
            SkillUpgrade.range -> 0.4 to base + 0.78
            SkillUpgrade.mist, SkillUpgrade.staticCharge, SkillUpgrade.lightningSpeed -> 0.43 to base + 0.72
            // Activa 3: cada una, por fuera de la de rango 2 de la que sale.
            SkillUpgrade.longBounce3 -> 0.44 to base - 0.5
            SkillUpgrade.fork2 -> 0.44 to base + 0.5
            else -> 0.42 to base
        }
        else -> 0.47 to base + 1.0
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
 * SkillUpgrades.optionsFor). Las asignadas ([chosen]) brillan en el color de su rama; las aprendidas
 * ([learned]) que ya se pueden asignar laten; las demás están apagadas.
 *
 * Se mueve arrastrando (en vertical y en horizontal) y se acerca o aleja pellizcando o con la rueda
 * del ratón; empieza entera a la vista. Detrás, un cielo nocturno fijo (NightSky) que se mueve un poco
 * al arrastrar. Arriba solo están la flecha para volver al libro ([onClose]), los puntos ([pointsText],
 * null para no enseñarlos) con una "i" que despliega cómo funcionan ([pointsInfo], párrafos separados
 * por saltos de línea; null sin "i") y **Reset** ([onReset]): sale si la mascota tiene alguna mejora
 * ([canReset], de cualquier habilidad) y, tras confirmar, quita las de **todas** sus habilidades y le
 * devuelve sus [resetPoints] puntos pagando [resetPrice] de oro (de [gold]; GameRules.resetSkillPoints).
 * Tocar una estrella enseña abajo qué hace y, si se puede, el botón para **asignarle un punto**
 * ([onUnlock], al momento); **doble toque** en una estrella se lo asigna directamente. Antes hay que
 * **aprenderla** con una pluma del elemento y del nivel de la habilidad: el jugador elige cuál, en
 * orden (SkillUpgrades.learnable: el centro o una que salga de otra aprendida), con el botón
 * **Aprender** ([onLearn], que gasta una pluma de la bolsa: [learnFeather]) o desde la bolsa; la
 * mascota la entrena durante un tiempo (TrainingRules). La que se
 * está entrenando ([training]) late envuelta en las partículas de aprender, con su barra y lo que
 * falta, y el botón para terminarla ya con diamantes ([onSpeedUp], [speedUpCost] de [diamonds]); al
 * terminar, estalla en destellos.
 *
 * Todas se leen siempre (qué hacen), para decidir cuál aprender. Con [free] (modo de pruebas) a
 * cualquiera se le asigna un punto, en cualquier orden y sin aprenderla. Sin él (partida normal), las
 * sin aprender salen apagadas, y las aprendidas se asignan por ramas con [canAfford] (si hay puntos).
 */
@Composable
fun UpgradeConstellation(
    skill: PetSkillEntity,
    chosen: List<SkillUpgrade>,
    /** Las aprendidas (con pluma y entrenamiento; incluye las asignadas). */
    learned: List<SkillUpgrade>,
    free: Boolean,
    canAfford: Boolean,
    pointsText: String?,
    pointsInfo: String? = null,
    onUnlock: (SkillUpgrade) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    /** La mejora de esta habilidad que se está entrenando (null: ninguna). */
    training: SkillUpgrade? = null,
    /** Lo que le falta y lo que lleva (0..1) del entrenamiento en curso (de esta u otra habilidad). */
    trainingRemainingMs: Long = 0,
    trainingProgress: Float = 0f,
    /** Qué está aprendiendo si es de otra habilidad ("Daño I de Bola de fuego"); null si no entrena otra. */
    busy: String? = null,
    speedUpCost: Int = 0,
    diamonds: Int = 0,
    onSpeedUp: () -> Unit = {},
    /** Si la mascota tiene algo que resetear (puntos asignados en cualquier habilidad). */
    canReset: Boolean = chosen.isNotEmpty(),
    /** Puntos que devuelve el reset, lo que cuesta en oro y el oro que hay. */
    resetPoints: Int = 0,
    resetPrice: Int = 0,
    gold: Int = 0,
    /** Oro que cuesta recuperar el punto de **una** mejora asignada (0: gratis, en el modo de pruebas). */
    refundPrice: Int = 0,
    /** Recupera el punto de una mejora asignada (GameRules.refundUpgrade); null: no se ofrece. */
    onRefund: ((SkillUpgrade) -> Unit)? = null,
    /** La pluma de la bolsa que gastaría aprender una mejora de esta habilidad ("pluma de petirrojo"); null si no hay. */
    learnFeather: String? = null,
    /** Cuántas plumas de la bolsa sirven para esta habilidad. */
    learnFeathers: Int = 0,
    /** Aprende la mejora gastando [learnFeather] (FeatherRules.learn); null: no se ofrece. */
    onLearn: ((SkillUpgrade) -> Unit)? = null,
) {
    // Mejora cuyo punto se está preguntando si recuperar (ConfirmDialog).
    var confirmingRefund by remember { mutableStateOf<SkillUpgrade?>(null) }
    confirmingRefund?.let { r ->
        val missing = (refundPrice - gold).coerceAtLeast(0)
        ConfirmDialog(
            title = "Recuperar mejora",
            message = buildString {
                append("Quita el punto de ${upgradeName(r, skill)} (sigue aprendida) y se lo devuelve para asignarlo a otra. Es al momento.")
                if (refundPrice > 0) {
                    append(" Cuesta $refundPrice de oro (tienes $gold).")
                    if (missing > 0) append("\nTe faltan $missing de oro: puedes conseguirlo con diamantes en la tienda.")
                } else {
                    append(" En el modo de pruebas es gratis.")
                }
            },
            confirmLabel = if (refundPrice > 0) "Recuperar · $refundPrice de oro" else "Recuperar",
            onConfirm = if (missing == 0) ({ confirmingRefund = null; onRefund?.invoke(r) }) else null,
            onDismiss = { confirmingRefund = null },
        )
    }
    // Si se está preguntando si resetear (ConfirmDialog).
    var confirmingReset by remember { mutableStateOf(false) }
    if (confirmingReset) {
        val missing = (resetPrice - gold).coerceAtLeast(0)
        ConfirmDialog(
            title = "Resetear mejoras",
            message = buildString {
                append("Quita los puntos de las mejoras de todas sus habilidades")
                append(if (resetPoints > 0) " y le devuelve sus $resetPoints puntos de habilidad para repartirlos de nuevo." else ".")
                append(" Las mejoras siguen aprendidas.")
                append("\n\nLos puntos gastados solo se recuperan pagando: uno a uno (tocando cada mejora) o todos a la vez.")
                if (resetPrice > 0) {
                    append(" Cuesta $resetPrice de oro (tienes $gold).")
                    if (missing > 0) append("\nTe faltan $missing de oro: puedes conseguirlo con diamantes en la tienda.")
                } else {
                    append(" En el modo de pruebas es gratis.")
                }
            },
            confirmLabel = if (resetPrice > 0) "Resetear · $resetPrice de oro" else "Resetear",
            onConfirm = if (missing == 0) ({ confirmingReset = false; onReset() }) else null,
            onDismiss = { confirmingReset = false },
            danger = true,
        )
    }
    val options = SkillUpgrades.optionsFor(skill)
    // Al terminar un entrenamiento (la mejora pasa a aprendida), estalla en destellos en su estrella.
    var lastTraining by remember(skill.id) { mutableStateOf(training) }
    var burstAt by remember(skill.id) { mutableStateOf<SkillUpgrade?>(null) }
    var burstKey by remember(skill.id) { mutableStateOf(0) }
    LaunchedEffect(training) {
        val done = lastTraining
        if (done != null && training == null && done in learned) {
            burstAt = done
            burstKey++
        }
        lastTraining = training
    }
    fun isLearned(u: SkillUpgrade) = free || u in learned || u in chosen
    fun canStart(u: SkillUpgrade) = canAfford && isLearned(u) && SkillUpgrades.canUnlock(skill, chosen, u, anyOrder = free)
    // Las que ya se pueden aprender con una pluma (en orden, siguiendo las ramas).
    val learnable = if (free) emptyList() else SkillUpgrades.learnable(skill, (learned + chosen).distinct())
    var focused by remember(skill.id) { mutableStateOf<SkillUpgrade?>(null) }
    // Si se ve la explicación de los puntos (la "i").
    var showPointsInfo by remember { mutableStateOf(false) }
    val pulse by rememberInfiniteTransition().animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse),
    )
    fun canUnlock(u: SkillUpgrade) = isLearned(u) && SkillUpgrades.canUnlock(skill, chosen, u, anyOrder = free)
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
        // El cielo, detrás de todo (con un poco de paralaje al arrastrar).
        NightSky(Modifier.fillMaxSize().graphicsLayer { translationX = pan.x * 0.12f; translationY = pan.y * 0.12f })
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
                    // Halo de las asignadas.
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
                    val inTraining = u == training
                    val open = canUnlock(u) && !inTraining
                    val color = upgradeColor(u.kind)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset(ConstellationSide * pos.x - NodeSize * 0.9f, ConstellationSide * pos.y - NodeSize / 2)
                            .width(NodeSize * 1.8f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .size(NodeSize)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        owned -> color.copy(alpha = 0.85f)
                                        inTraining -> color.copy(alpha = 0.25f + 0.35f * pulse)
                                        else -> Color(0xFF151A3A)
                                    },
                                )
                                .border(
                                    width = if (u == focused) 4.dp else 2.dp,
                                    color = when {
                                        owned -> Color.White
                                        inTraining -> GameUi.Gold
                                        open -> color.copy(alpha = pulse)
                                        else -> Color.White.copy(alpha = 0.25f)
                                    },
                                    shape = CircleShape,
                                )
                                // Un toque la enseña abajo; doble toque le asigna un punto.
                                .pointerInput(u, chosen, learned, canAfford) {
                                    detectTapGestures(
                                        onTap = { focused = u },
                                        onDoubleTap = {
                                            focused = u
                                            if (canStart(u)) onUnlock(u)
                                        },
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            GameIconImage(upgradeIcon(u, skill), NodeSize * 0.55f, Modifier.alpha(if (owned || open || inTraining) 1f else if (isLearned(u) || u in learnable) 0.75f else 0.4f))
                        }
                        // La que se entrena: las partículas de aprender y lo que lleva, en un arco dorado.
                        if (inTraining) {
                            TrainingAura(true, Modifier.requiredSize(NodeSize * 1.9f))
                            Canvas(Modifier.requiredSize(NodeSize + 10.dp)) {
                                drawArc(
                                    GameUi.Gold, -90f, 360f * trainingProgress, useCenter = false,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round),
                                )
                            }
                        }
                        if (u == burstAt) TrainingAura(false, Modifier.requiredSize(NodeSize * 2.4f), burst = burstKey)
                        }
                        run {
                            Text(
                                if (inTraining) formatDuration(trainingRemainingMs) else upgradeName(u, skill),
                                style = GameUi.text(12.sp, if (owned) color else if (open || u in learnable) GameUi.TextLight else GameUi.TextMuted),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                    }
                }
            }
        }

        // Arriba: la flecha para volver al libro; a la derecha, los puntos y Reset.
        Row(
            Modifier.fillMaxWidth().safeDrawingPadding().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            WoodIconButton(GameIcon.ArrowDown, "Volver al libro", onClose, Modifier.rotate(90f), size = 44.dp)
            Spacer(Modifier.weight(1f))
            pointsText?.let {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color(0xAA0B1030))
                        .border(1.dp, GameUi.Gold.copy(alpha = 0.6f), RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GameIconImage(GameIcon.Star, 20.dp)
                    Text(" $it", style = GameUi.text(15.sp, GameUi.Gold))
                    if (pointsInfo != null) {
                        Spacer(Modifier.width(6.dp))
                        GameIconImage(
                            GameIcon.Info, 20.dp,
                            Modifier.clip(CircleShape).clickable { showPointsInfo = !showPointsInfo },
                            "Cómo funcionan los puntos de habilidad",
                        )
                    }
                }
            }
            if (canReset) WoodButton("Reset", { confirmingReset = true }, icon = GameIcon.Coin.takeIf { resetPrice > 0 })
        }
        // La explicación de los puntos, debajo de la fila de arriba (un toque la cierra).
        if (showPointsInfo && pointsInfo != null) {
            Column(
                Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(top = 66.dp, end = 10.dp, start = 10.dp)
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(10.dp)).background(GameUi.Surface)
                    .border(1.dp, GameUi.SurfaceEdge, RoundedCornerShape(10.dp))
                    .clickable { showPointsInfo = false }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("Puntos de habilidad", style = GameUi.text(14.sp, GameUi.Gold))
                for (paragraph in pointsInfo.split("\n")) Text(paragraph, style = GameUi.bodyText(13.sp))
            }
        }

        // Sin ninguna tocada, la pista de cómo se usa.
        if (focused?.takeIf { it in options } == null) {
            Text(
                "Toca una estrella para ver qué hace; doble toque para asignarle un punto.",
                style = GameUi.noteText(13.sp),
                modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(10.dp)
                    .clip(RoundedCornerShape(10.dp)).background(Color(0xAA0B1030)).padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        // Abajo, la mejora tocada: qué hace (si ya se puede leer) y el botón para asignarle un punto.
        focused?.takeIf { it in options }?.let { u ->
            val owned = u in chosen
            val inTraining = u == training
            val open = canUnlock(u) && !inTraining
            Column(
                Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(10.dp).widthIn(max = 560.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp)).background(GameUi.Surface)
                    .border(1.dp, GameUi.SurfaceEdge, RoundedCornerShape(10.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameIconImage(upgradeIcon(u, skill), 22.dp)
                    Text(" ${upgradeName(u, skill)}", style = GameUi.text(16.sp, upgradeColor(u.kind)), modifier = Modifier.weight(1f))
                    Text("${upgradeKindLabel(u.kind)} · rango ${u.rank}", style = GameUi.text(13.sp, GameUi.TextMuted))
                }
                Text(upgradeDescription(u, skill), style = GameUi.bodyText(15.sp))
                val time = formatDuration(TrainingRules.durationOf(u))
                val level = skill.range?.level ?: 0
                when {
                    owned -> {
                        Text("Asignada: tiene su punto.", style = GameUi.text(14.sp, GameUi.Success))
                        // Recuperar su punto, pagando oro: solo las de fuera (las que no sostienen a otra).
                        if (onRefund != null) {
                            if (free || SkillUpgrades.canRemove(chosen, u)) {
                                WoodButton(
                                    if (refundPrice > 0) "Recuperar punto · $refundPrice" else "Recuperar punto",
                                    { confirmingRefund = u }, icon = GameIcon.Coin.takeIf { refundPrice > 0 },
                                )
                            } else {
                                Text("Para recuperar su punto, antes recupera las que salen de ella.", style = GameUi.noteText(13.sp))
                            }
                        }
                    }
                    inTraining -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GameIconImage(GameIcon.Hourglass, 22.dp)
                            GameBar(trainingProgress, GameUi.Green, Modifier.weight(1f), height = 12.dp)
                            Text(formatDuration(trainingRemainingMs), style = GameUi.text(14.sp, GameUi.Gold))
                        }
                        Text("Aprendiéndola: mientras tanto no puede combatir. Después podrás asignarle un punto.", style = GameUi.noteText(13.sp))
                        DiamondButton("Terminar ya", speedUpCost, diamonds, onSpeedUp)
                    }
                    open -> WoodButton(
                        if (free) "Asignar punto" else "Asignar · ${SkillUpgrades.UPGRADE_COST} punto",
                        if (canAfford) ({ onUnlock(u) }) else null,
                        icon = GameIcon.Star,
                    )
                    isLearned(u) -> Text(
                        "Aprendida. Para asignarle un punto, antes asigna la anterior de su rama.",
                        style = GameUi.bodyText(14.sp, GameUi.Danger),
                    )
                    level > SkillUpgrades.FEATHER_MAX_LEVEL -> Text(
                        "Sin aprender. Las mejoras de las habilidades de nivel $level no se aprenden con plumas: llegarán de otra forma.",
                        style = GameUi.bodyText(14.sp),
                    )
                    u in learnable -> {
                        val feather = "una pluma de $level ★ de ${skill.element?.label?.lowercase() ?: "su elemento"}"
                        when {
                            training != null || busy != null -> Text(
                                "Sin aprender. Cuando termine de aprender ${busy ?: "la que entrena"}, podrá aprender esta con $feather ($time).",
                                style = GameUi.bodyText(14.sp),
                            )
                            learnFeather != null && onLearn != null -> {
                                WoodButton("Aprender · $time", { onLearn(u) }, icon = GameIcon.Plumage)
                                Text(
                                    "Gasta una $learnFeather (tienes $learnFeathers que sirven). Mientras la aprende no combate; con diamantes se termina al momento.",
                                    style = GameUi.noteText(13.sp),
                                )
                            }
                            else -> Text(
                                "Sin aprender. Hace falta $feather: la sueltan las aves cuyo elemento primario es ese, como regalo.",
                                style = GameUi.bodyText(14.sp),
                            )
                        }
                    }
                    else -> Text(
                        "Sin aprender. Las mejoras se aprenden en orden: antes, una de las anteriores de su rama.",
                        style = GameUi.bodyText(14.sp),
                    )
                }
                if (open && !canAfford && !inTraining) {
                    Text("No te quedan puntos: se ganan subiendo de nivel.", style = GameUi.bodyText(14.sp, GameUi.Danger))
                }
            }
        }
    }
}

/**
 * Constelaciones del fondo: cada una, sus estrellas (en fracciones de la pantalla) y las líneas que
 * las unen (pares de índices). Sutiles: líneas finas y casi transparentes.
 */
private val SkyConstellations: List<Pair<List<Offset>, List<Pair<Int, Int>>>> = listOf(
    // Un cazo, arriba a la izquierda.
    listOf(Offset(0.06f, 0.14f), Offset(0.12f, 0.11f), Offset(0.17f, 0.15f), Offset(0.22f, 0.13f), Offset(0.24f, 0.22f), Offset(0.31f, 0.21f), Offset(0.30f, 0.12f)) to
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 3),
    // Una W, arriba a la derecha.
    listOf(Offset(0.68f, 0.09f), Offset(0.73f, 0.17f), Offset(0.79f, 0.11f), Offset(0.85f, 0.18f), Offset(0.92f, 0.08f)) to
        listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4),
    // Un cazador, abajo a la izquierda.
    listOf(Offset(0.08f, 0.66f), Offset(0.15f, 0.64f), Offset(0.10f, 0.76f), Offset(0.12f, 0.775f), Offset(0.14f, 0.79f), Offset(0.07f, 0.90f), Offset(0.17f, 0.91f)) to
        listOf(0 to 2, 1 to 4, 2 to 3, 3 to 4, 2 to 5, 4 to 6),
    // Una cruz, abajo a la derecha.
    listOf(Offset(0.86f, 0.62f), Offset(0.86f, 0.84f), Offset(0.79f, 0.71f), Offset(0.93f, 0.73f), Offset(0.86f, 0.72f)) to
        listOf(0 to 4, 4 to 1, 2 to 4, 4 to 3),
    // Un triángulo pequeño, a media altura a la izquierda.
    listOf(Offset(0.03f, 0.42f), Offset(0.09f, 0.36f), Offset(0.11f, 0.47f)) to
        listOf(0 to 1, 1 to 2, 2 to 0),
)

/**
 * El cielo nocturno del árbol de mejoras: degradado azul noche, una franja lechosa muy tenue,
 * muchas estrellas pequeñas (siempre las mismas, de tamaño y brillo distintos, algunas con un leve
 * halo) y unas pocas constelaciones de líneas finas por los bordes, para no estorbar a las mejoras.
 */
@Composable
private fun NightSky(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // Franja de la vía láctea, en diagonal y casi invisible.
        drawRect(
            Brush.linearGradient(
                0f to Color.Transparent, 0.45f to Color(0x12B9A8FF), 0.5f to Color(0x1ED8CCFF), 0.55f to Color(0x12B9A8FF), 1f to Color.Transparent,
                start = Offset(0f, h), end = Offset(w, 0f),
            ),
        )
        val rnd = Random(11)
        val unit = min(w, h) / 400f
        // Estrellas pequeñas: la mayoría, puntos tenues; unas pocas, más grandes y con halo.
        repeat(260) {
            val c = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
            val big = rnd.nextFloat() < 0.06f
            val r = unit * if (big) 1.3f + rnd.nextFloat() else 0.35f + 0.6f * rnd.nextFloat()
            val tint = when (rnd.nextInt(5)) {
                0 -> Color(0xFFBFD4FF)
                1 -> Color(0xFFFFE9C2)
                else -> Color.White
            }
            if (big) drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.25f), Color.Transparent), c, r * 5), r * 5, c)
            drawCircle(tint.copy(alpha = if (big) 0.85f else 0.25f + 0.45f * rnd.nextFloat()), r, c)
        }
        // Las constelaciones: líneas finas y tenues, y sus estrellas un poco más brillantes.
        for ((stars, links) in SkyConstellations) {
            val pts = stars.map { Offset(it.x * w, it.y * h) }
            for ((a, b) in links) drawLine(Color(0x33CFE0FF), pts[a], pts[b], strokeWidth = unit * 0.5f)
            for (p in pts) {
                drawCircle(Brush.radialGradient(listOf(Color(0x40DDE8FF), Color.Transparent), p, unit * 5), unit * 5, p)
                drawCircle(Color(0xD0F2F6FF), unit * 1.2f, p)
            }
        }
    }
}
