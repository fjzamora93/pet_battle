package com.petbattle.design_system.components

import com.petbattle.shared_features.pet_skills.domain.FeatherEntity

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
import com.petbattle.shared_features.pet_skills.domain.ZoneKind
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
    UpgradeKind.piercing -> Color(0xFF6FD3FF)
    null -> GameUi.Gold
}

/** Nombre de cada rama. */
fun upgradeKindLabel(kind: UpgradeKind?): String = when (kind) {
    UpgradeKind.speed -> "Velocidad"
    UpgradeKind.damage -> "Daño"
    UpgradeKind.utility -> "Utilidad"
    UpgradeKind.piercing -> "Penetración"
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
    // Torre de fuego: su Réplica deja una zona ardiente.
    SkillUpgrade.replica -> if (skill != null && SkillUpgrades.zoneOf(skill) == ZoneKind.heat) "Ola de calor" else "Réplica"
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
    SkillUpgrade.burst -> "Estallido"
    SkillUpgrade.pierce -> "Penetración"
    SkillUpgrade.pierce2 -> "Penetración II"
    SkillUpgrade.split -> "Bifurcación"
    SkillUpgrade.replica2 -> "Réplica II"
    SkillUpgrade.bounceFar -> "Rebote extendido"
    SkillUpgrade.precision -> "Precisión"
    SkillUpgrade.mark -> "Marcar"
    SkillUpgrade.bigCircle -> "Gran círculo"
    SkillUpgrade.petrification -> "Petrificación"
}

private fun pct(value: Double) = "${(value * 100).roundToInt()} %"

/** [value] con un decimal y coma (5,5). */
private fun oneDecimal(value: Double): String {
    val tenths = (value * 10).roundToInt()
    return if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10},${tenths % 10}"
}

/** [value] con coma y los decimales que tenga (0,75; 1,5; 3). */
private fun decimals(value: Double): String =
    (value * 100).roundToInt().let { "${it / 100}" + if (it % 100 == 0) "" else ",${(it % 100).toString().padStart(2, '0').trimEnd('0')}" }

/** Lo que hace la zona que deja la Réplica de una activa 5. */
private fun zoneText(zone: ZoneKind): String = when (zone) {
    ZoneKind.blood -> "Deja una nube de sangre: te curas un ${pct(SkillUpgrades.BLOOD_ZONE_HEAL)} más con quien sangre dentro."
    ZoneKind.light -> "Deja una zona de luz: el enemigo que ataca desde ella falla un ${pct(SkillUpgrades.LIGHT_ZONE_MISS)} más."
    ZoneKind.static -> "Deja una zona de electricidad: dentro, vuelas un ${pct(SkillUpgrades.STATIC_ZONE_SPEED)} más rápido."
    ZoneKind.heat -> "Deja una zona ardiente: el enemigo golpeado dentro recibe un ${pct(SkillUpgrades.HEAT_ZONE_DAMAGE)} más de daño."
    ZoneKind.mist -> "Deja una bruma que frena un ${pct(SkillUpgrades.MIST_SLOW)} al enemigo."
}

/** Lo que mejora "Potencia" (utilidad) en el elemento [element], con [value] de más. */
private fun effectText(element: PetElement?, value: Double): String {
    val p = pct(value)
    return when (element) {
        PetElement.fire -> "Combustión: +$p de daño."
        PetElement.water -> "Enfriado: frena un ${(30 * (1 + value)).roundToInt()} %."
        PetElement.electric -> "Parálisis un $p más larga."
        PetElement.earth -> "Resistencia por acierto: +${oneDecimal(5 * (1 + value))} %."
        PetElement.air -> "Vuelo y velocidad de proyectil por acierto: +${oneDecimal(5 * (1 + value))} %."
        PetElement.light -> "Confianza por acierto: +$p."
        PetElement.darkness -> "Cada acierto quita ${oneDecimal(5 * (1 + value))} de confianza."
        PetElement.blood -> "Curación del robo de vida: +$p."
        null -> "Efecto de su elemento: +$p."
    }
}

/**
 * Qué hace una mejora en [skill] (su elemento y su columna deciden algunas). **Muy escueta**: solo lo que hace, en una o
 * dos frases cortas; nada de lo que no hace ni de comparaciones con otras mejoras.
 */
fun upgradeDescription(upgrade: SkillUpgrade, skill: PetSkillEntity): String = when (upgrade) {
    SkillUpgrade.areaOfEffect -> "Tamaño +${pct(SkillUpgrades.AREA_SIZE)}."
    SkillUpgrade.cooldown -> if (SkillUpgrades.hasAreaTree(skill)) "Cada acierto resta ${decimals(SkillUpgrades.HIT_RECHARGE_1)} s a su recarga." else "Recarga −${pct(SkillUpgrades.COOLDOWN_1)}."
    SkillUpgrade.damage -> "Daño +${pct(SkillUpgrades.DAMAGE_1)}."
    SkillUpgrade.effect -> effectText(skill.element, SkillUpgrades.EFFECT_1)
    SkillUpgrade.cooldown2 -> if (SkillUpgrades.hasAreaTree(skill)) "Cada acierto resta ${decimals(SkillUpgrades.HIT_RECHARGE_2)} s a su recarga." else "Recarga −${pct(SkillUpgrades.COOLDOWN_2)}."
    SkillUpgrade.projectileSpeed -> "Velocidad del proyectil +${pct(SkillUpgrades.PROJECTILE_SPEED)}."
    SkillUpgrade.damage2 -> "Daño +${pct(SkillUpgrades.DAMAGE_2)}."
    SkillUpgrade.hitbox -> "Zona de golpe +${pct(SkillUpgrades.HITBOX_SIZE)}."
    SkillUpgrade.effect2 -> effectText(skill.element, SkillUpgrades.EFFECT_2)
    SkillUpgrade.replica -> if (SkillUpgrades.hasShotTree(skill)) {
        "${pct(SkillUpgrades.SHOT_REPLICA_CHANCE)} de probabilidad de lanzar un segundo proyectil, a mitad de tamaño."
    } else {
        "${pct(SkillUpgrades.REPLICA_CHANCE)} de probabilidad de repetir el ataque, a mitad de tamaño y de daño." +
            SkillUpgrades.zoneOf(skill)?.let { " ${zoneText(it)}" }.orEmpty()
    }
    SkillUpgrade.mark -> "Marca al enemigo que alcanza. A los ${decimals(SkillUpgrades.MARK_SECONDS)} s, vuelve a caer donde esté y golpea a los que tenga cerca."
    SkillUpgrade.bigCircle -> "Círculo +${pct(SkillUpgrades.BIG_CIRCLE_SIZE)} más grande."
    SkillUpgrade.petrification -> "Tras ${decimals(DuelBalance.RUNE_CIRCLE_SECONDS)} s atrapado, el enemigo se queda de piedra ${decimals(SkillUpgrades.PETRIFY_SECONDS)} s."
    SkillUpgrade.coolingTouch -> {
        val touch = skill.element?.let { PetSkillsCatalog.touchByElement[it]?.name } ?: "la pasiva 1 de su elemento"
        "Durante la recarga, chocar con el enemigo le aplica $touch."
    }
    SkillUpgrade.breaking -> "${pct(SkillUpgrades.BREAK_CHANCE)} de probabilidad de romper cada ataque enemigo que entra en el cono."
    SkillUpgrade.bounce -> "Rebota una vez en el borde de la pantalla."
    SkillUpgrade.bounceFar -> "Tras rebotar, sigue hasta el final de la pantalla."
    SkillUpgrade.precision -> "A mitad del recorrido, vuelve a apuntar al enemigo."
    SkillUpgrade.range -> ""
    SkillUpgrade.burst -> "Al golpear, estalla y daña también a los enemigos cercanos."
    SkillUpgrade.pierce -> "Atraviesa al enemigo y puede volver a golpear (${pct(SkillUpgrades.PIERCE_CHANCE)})."
    SkillUpgrade.pierce2 -> "Tras atravesar a un enemigo, acierta siempre."
    SkillUpgrade.split -> "Al golpear, se divide en dos que salen por la espalda del enemigo (${pct(SkillUpgrades.PIERCE_CHANCE)} de acierto)."
    SkillUpgrade.replica2 -> "Probabilidad de Réplica: ${pct(SkillUpgrades.SHOT_REPLICA_CHANCE_2)}."
    SkillUpgrade.mist -> "Cada acierto deja una bruma que frena un ${pct(SkillUpgrades.MIST_SLOW)} al enemigo. Se acumulan."
    SkillUpgrade.staticCharge -> "Cada acierto carga al enemigo: el siguiente ataque de agua le da un golpe más y lo paraliza."
    SkillUpgrade.lightningSpeed -> "El rayo cruza la pantalla en línea recta. Si te toca, vuelas ×${oneDecimal(SkillUpgrades.LIGHTNING_SPEED_FACTOR)} durante ${oneDecimal(SkillUpgrades.LIGHTNING_SPEED_SECONDS)} s."
    SkillUpgrade.lightningRam -> "Con la Velocidad del rayo, atraviesas al enemigo al chocar y lo paralizas."
    SkillUpgrade.longBounce -> if (skill.special is MegasparkSkill) "El rayo rebota una vez en ti." else "Rebota una vez en el borde de la pantalla."
    SkillUpgrade.longBounce2, SkillUpgrade.longBounce3 -> "Un rebote más."
    SkillUpgrade.fork -> "Donde rebotaría, se divide en dos, con la mitad de daño y de tamaño."
    SkillUpgrade.fork2 -> "Se divide otra vez, con un cuarto del daño. Si dos bifurcados se cruzan, se unen: suman daño y tamaño."
}

/** Ángulo de cada rama (radianes; 0 a la derecha, hacia abajo positivo): utilidad arriba, velocidad (o penetración) abajo a la izquierda, daño abajo a la derecha. */
private fun branchAngle(kind: UpgradeKind?): Double = when (kind) {
    UpgradeKind.utility -> -PI / 2
    UpgradeKind.speed, UpgradeKind.piercing -> PI * 5 / 6
    UpgradeKind.damage -> PI / 6
    null -> 0.0
}

/**
 * Posición de [upgrade] en la constelación de [skill], en fracciones del lado (0..1, el centro en 0,5): el
 * centro en medio; el rango 1 de cada rama, cerca; las dos de rango 2, más fuera y abiertas; el
 * rango 3 que las une, en medio de las dos y más fuera. En la activa 5, cada rama va en línea recta. En la activa 3, Rebote
 * III, Bifurcación II y Velocidad del rayo II, cada una por fuera de la suya.
 */
private fun nodePosition(skill: PetSkillEntity, upgrade: SkillUpgrade): Offset {
    val rank = SkillUpgrades.rankOf(skill, upgrade)
    if (rank == 0) return Offset(0.5f, 0.5f)
    val base = branchAngle(upgrade.kind)
    fun at(radius: Double, angle: Double) = Offset((0.5 + radius * cos(angle)).toFloat(), (0.5 + radius * sin(angle)).toFloat())
    val (radius, angle) = when (rank) {
        1 -> 0.17 to base
        2 -> {
            // La primera de las dos de rango 2 de su rama a un lado, la segunda al otro.
            val first = upgrade in setOf(SkillUpgrade.cooldown2, SkillUpgrade.damage2, SkillUpgrade.effect2, SkillUpgrade.longBounce2, SkillUpgrade.pierce2, SkillUpgrade.replica2, SkillUpgrade.bounceFar)
            // Las que salen solas de la suya (activas 5), en línea con ella.
            if (SkillUpgrades.hasAreaTree(skill)) return at(0.33, base)
            0.31 to base + (if (first) -0.42 else 0.42)
        }
        else -> when (upgrade) {
            // Activa 3: cada una, por fuera de la de rango 2 de la que sale.
            SkillUpgrade.longBounce3 -> 0.44 to base - 0.5
            SkillUpgrade.fork2, SkillUpgrade.lightningRam -> 0.44 to base + 0.5
            else -> 0.42 to base
        }
    }
    return at(radius, angle)
}

/** Icono de cada mejora: el de su rama (la de utilidad, el de su elemento; el centro, una estrella). */
private fun upgradeIcon(upgrade: SkillUpgrade, skill: PetSkillEntity): GameIcon = when (upgrade.kind) {
    UpgradeKind.speed -> GameIcon.Speed
    UpgradeKind.damage -> GameIcon.Damage
    UpgradeKind.piercing -> GameIcon.Range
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
 * null para no enseñarlos) y **Reset** ([onReset]): sale si la mascota tiene alguna mejora
 * ([canReset], de cualquier habilidad) y, tras confirmar, quita las de **todas** sus habilidades y le
 * devuelve sus [resetPoints] puntos pagando [resetPrice] de oro (de [gold]; GameRules.resetSkillPoints).
 * Tocar una estrella enseña abajo qué hace (tocar fuera, en el cielo, lo cierra) y, si se puede, el botón para **asignarle un punto**
 * ([onUnlock], al momento); **doble toque** en una estrella se lo asigna directamente. Antes hay que
 * **aprenderla** con una pluma del elemento y del nivel de la habilidad: el jugador elige cuál, en
 * orden (SkillUpgrades.learnable: el centro o una que salga de otra aprendida), con el botón
 * **Aprender** ([onLearn], que gasta una pluma [learnFeather] de la bolsa; al lado, la pluma con las que hay); la
 * mascota la entrena durante un tiempo (TrainingRules). La que se
 * está entrenando ([training]) late envuelta en las partículas de aprender, con su barra y lo que
 * falta, y el botón para terminarla ya con diamantes ([onSpeedUp], [speedUpCost] de [diamonds]); al
 * terminar, estalla en destellos.
 *
 * Todas se leen siempre (qué hacen), para decidir cuál aprender. Con [free] (modo de pruebas) a
 * cualquiera se le asigna un punto, en cualquier orden y sin aprenderla. Sin él (partida normal), las
 * sin aprender salen apagadas, y las aprendidas se asignan por ramas con [canAfford] (si hay puntos).
 *
 * En el árbol de los proyectiles (activas 1, 2 y 3, con Estallido en el centro) solo se asigna una de cada rango: las
 * que bloquea otra (SkillUpgrades.blockedBy) salen apagadas y con un candado, también en el modo de pruebas. En una nacida de cría, las ramas que
 * heredó ([inherited]) no se bloquean entre sí.
 */
@Composable
fun UpgradeConstellation(
    skill: PetSkillEntity,
    chosen: List<SkillUpgrade>,
    /** Las aprendidas (con pluma y entrenamiento; incluye las asignadas). */
    learned: List<SkillUpgrade>,
    /** Las que heredó, si nació de cría (PetEntity.inheritedFor): no se bloquean entre sí. */
    inherited: List<SkillUpgrade> = emptyList(),
    free: Boolean,
    canAfford: Boolean,
    pointsText: String?,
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
    /** La pluma que gasta aprender una mejora de esta habilidad (FeatherRules.featherFor); null: no se aprenden con plumas. */
    learnFeather: FeatherEntity? = null,
    /** Cuántas de [learnFeather] hay en la bolsa. */
    learnFeathers: Int = 0,
    /** Aprende la mejora gastando [learnFeather] (FeatherRules.learn); null: no se ofrece. */
    onLearn: ((SkillUpgrade) -> Unit)? = null,
    /** En el tutorial: señala la estrella del centro, el botón de aprenderla y el de terminarla ya con diamantes. */
    lesson: Boolean = false,
) {
    // Mejora cuyo punto se está preguntando si recuperar (ConfirmDialog).
    var confirmingRefund by remember { mutableStateOf<SkillUpgrade?>(null) }
    confirmingRefund?.let { r ->
        val missing = (refundPrice - gold).coerceAtLeast(0)
        ConfirmDialog(
            title = "Recuperar mejora",
            message = buildString {
                append("Recuperas el punto de ${upgradeName(r, skill)}.")
                if (missing > 0) append("\nTe faltan $missing de oro.")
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
                append("Quita los puntos de todas sus habilidades")
                append(if (resetPoints > 0) " y recuperas $resetPoints." else ".")
                if (missing > 0) append("\nTe faltan $missing de oro.")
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
    fun blockedBy(u: SkillUpgrade) = SkillUpgrades.blockedBy(skill, chosen, u, inherited)
    fun canStart(u: SkillUpgrade) = canAfford && isLearned(u) && SkillUpgrades.canAssign(skill, chosen, u, anyOrder = free, inherited = inherited)
    // Las que ya se pueden aprender con una pluma (en orden, siguiendo las ramas).
    val learnable = if (free) emptyList() else SkillUpgrades.learnable(skill, (learned + chosen).distinct())
    var focused by remember(skill.id) { mutableStateOf<SkillUpgrade?>(null) }
    val pulse by rememberInfiniteTransition().animateFloat(
        0.35f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse),
    )
    fun canUnlock(u: SkillUpgrade) = isLearned(u) && SkillUpgrades.canAssign(skill, chosen, u, anyOrder = free, inherited = inherited)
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
                // Tocar fuera de las estrellas cierra el cartel de la que se estaba viendo.
                .pointerInput(skill.id) { detectTapGestures { focused = null } }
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
                    for (u in options) for (parent in SkillUpgrades.parentsOf(skill, u).filter { it in options }) {
                        val a = nodePosition(skill, parent).let { Offset(it.x * size.width, it.y * size.height) }
                        val b = nodePosition(skill, u).let { Offset(it.x * size.width, it.y * size.height) }
                        val lit = u in chosen && parent in chosen
                        val open = u !in chosen && parent in chosen && blockedBy(u) == null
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
                        val c = nodePosition(skill, u).let { Offset(it.x * size.width, it.y * size.height) }
                        drawCircle(
                            Brush.radialGradient(listOf(upgradeColor(u.kind).copy(alpha = 0.55f), Color.Transparent), center = c, radius = NodeSize.toPx() * 1.1f),
                            radius = NodeSize.toPx() * 1.1f, center = c,
                        )
                    }
                }
                for (u in options) {
                    val pos = nodePosition(skill, u)
                    val owned = u in chosen
                    val inTraining = u == training
                    val open = canUnlock(u) && !inTraining
                    val blocked = blockedBy(u) != null
                    val color = upgradeColor(u.kind)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset(ConstellationSide * pos.x - NodeSize * 0.9f, ConstellationSide * pos.y - NodeSize / 2)
                            .width(NodeSize * 1.8f),
                    ) {
                        // El tutorial señala la del centro hasta que se toca (o si se vuelve a abrir mientras se entrena).
                        Box(Modifier.tutorialPointer(lesson && SkillUpgrades.rankOf(skill, u) == 0 && u != focused && !isLearned(u)), contentAlignment = Alignment.Center) {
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
                            GameIconImage(upgradeIcon(u, skill), NodeSize * 0.55f, Modifier.alpha(if (owned || open || inTraining) 1f else if (blocked) 0.25f else if (isLearned(u) || u in learnable) 0.75f else 0.4f))
                        }
                        // La bloquea otra de su rango: un candado encima.
                        if (blocked && !inTraining) GameIconImage(GameIcon.Lock, NodeSize * 0.5f)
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
                                style = GameUi.text(12.sp, if (owned) color else if (open || u in learnable && !blocked) GameUi.TextLight else GameUi.TextMuted),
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
                }
            }
            if (canReset) WoodButton("Reset", { confirmingReset = true }, icon = GameIcon.Coin.takeIf { resetPrice > 0 })
        }
        // Sin ninguna tocada, la pista de cómo se usa.
        if (focused?.takeIf { it in options } == null) {
            Text(
                "Toca: ver · Doble toque: asignar",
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
            val blocker = blockedBy(u)
            Column(
                Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(10.dp).widthIn(max = 560.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp)).background(GameUi.Surface)
                    .border(1.dp, GameUi.SurfaceEdge, RoundedCornerShape(10.dp))
                    // Tocar el propio cartel no lo cierra (el toque no llega al cielo de detrás).
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameIconImage(upgradeIcon(u, skill), 22.dp)
                    Text(" ${upgradeName(u, skill)}", style = GameUi.text(16.sp, upgradeColor(u.kind)), modifier = Modifier.weight(1f))
                    Text("${upgradeKindLabel(u.kind)} · rango ${SkillUpgrades.rankOf(skill, u)}", style = GameUi.text(13.sp, GameUi.TextMuted))
                }
                Text(upgradeDescription(u, skill), style = GameUi.bodyText(15.sp))
                val time = formatDuration(TrainingRules.durationOf(skill, u))
                val level = skill.range?.level ?: 0
                when {
                    owned -> {
                        Text("Asignada.", style = GameUi.text(14.sp, GameUi.Success))
                        // Recuperar su punto, pagando oro: solo las de fuera (las que no sostienen a otra).
                        if (onRefund != null) {
                            if (free || SkillUpgrades.canRemove(skill, chosen, u)) {
                                WoodButton(
                                    if (refundPrice > 0) "Recuperar punto · $refundPrice" else "Recuperar punto",
                                    { confirmingRefund = u }, icon = GameIcon.Coin.takeIf { refundPrice > 0 },
                                )
                            } else {
                                Text("Antes recupera las que salen de ella.", style = GameUi.noteText(13.sp))
                            }
                        }
                    }
                    inTraining -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            GameIconImage(GameIcon.Hourglass, 22.dp)
                            GameBar(trainingProgress, GameUi.Green, Modifier.weight(1f), height = 12.dp)
                            Text(formatDuration(trainingRemainingMs), style = GameUi.text(14.sp, GameUi.Gold))
                        }
                        Text("Aprendiéndola (mientras, no combate).", style = GameUi.noteText(13.sp))
                        DiamondButton("Terminar ya", speedUpCost, diamonds, onSpeedUp, Modifier.tutorialPointer(lesson, ArrowSide.right))
                    }
                    open -> {
                        WoodButton(
                            if (free) "Asignar punto" else "Asignar · ${SkillUpgrades.UPGRADE_COST} punto",
                            if (canAfford) ({ onUnlock(u) }) else null,
                            icon = GameIcon.Star,
                        )
                        // Las que dejará bloqueadas (árbol de las activas 1, 2 y 3).
                        val rivals = options.filter { it != u && SkillUpgrades.blockedBy(skill, chosen + u, it, inherited) == u }
                        if (rivals.isNotEmpty()) Text("Bloqueará ${rivals.joinToString(" y ") { upgradeName(it, skill) }}.", style = GameUi.noteText(13.sp))
                    }
                    blocker != null && isLearned(u) -> Text(
                        "Bloqueada: ya has elegido ${upgradeName(blocker, skill)}. Recupera su punto para cambiar.",
                        style = GameUi.bodyText(14.sp, GameUi.Danger),
                    )
                    isLearned(u) -> Text(
                        "Aprendida. Antes asigna la anterior de su rama.",
                        style = GameUi.bodyText(14.sp, GameUi.Danger),
                    )
                    level > SkillUpgrades.FEATHER_MAX_LEVEL -> Text(
                        "Las de nivel $level no se aprenden con plumas.",
                        style = GameUi.bodyText(14.sp),
                    )
                    u in learnable -> {
                        // La pluma que gasta, con las que hay, al lado del botón: se ve qué se consume.
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            learnFeather?.let { FeatherSlot(it, learnFeathers, size = 44.dp) }
                            when {
                                training != null || busy != null -> Text(
                                    "Primero tiene que acabar ${busy ?: "la que entrena"}.",
                                    style = GameUi.bodyText(14.sp),
                                )
                                learnFeathers > 0 && onLearn != null ->
                                    WoodButton("Aprender · $time", { onLearn(u) }, Modifier.tutorialPointer(lesson, ArrowSide.right), icon = GameIcon.Hourglass)
                                else -> Text("Te falta esta pluma.", style = GameUi.bodyText(14.sp, GameUi.Danger))
                            }
                        }
                    }
                    else -> Text(
                        "Antes hay que aprender una anterior de su rama.",
                        style = GameUi.bodyText(14.sp),
                    )
                }
                if (blocker != null && !inTraining && !isLearned(u)) {
                    Text("Aunque la aprendas, no podrás asignarla mientras lleve ${upgradeName(blocker, skill)}.", style = GameUi.noteText(13.sp))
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
