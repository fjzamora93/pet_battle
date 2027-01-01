package com.petbattle.features.decoy.domain

import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import kotlin.math.roundToInt

/**
 * El señuelo como **defensa de la torre** (ver docs/reglas-de-cuidado.md, «El señuelo»): las mascotas se colocan en los
 * puntos de apoyo del mapa (DecoyMap) pagando oro de la partida y atacan solas, sin moverse, con sus habilidades
 * equipadas; los señuelos vuelan libres. El oro sale de cada capa que se quita y de cada oleada superada, y se gasta
 * en colocar más mascotas ([placeCost]) o en comprar las mejoras que ya han aprendido ([upgradePrice]). Las distancias
 * van en unidades de arena (900 de alto, como el duelo).
 */
object DecoyDefenseRules {
    /** Lado con que se dibujan las mascotas y los señuelos normales (unidades de arena). */
    const val BIRD_SIZE = 80.0

    /** Velocidad de vuelo de un señuelo normal (unidades/s), antes de la de su tipo y la de la oleada. */
    const val DECOY_SPEED = 170.0

    /** Oro con el que se empieza la partida: para dos mascotas. */
    const val START_GOLD = 55

    /** Oro por cada capa quitada. */
    const val GOLD_PER_LAYER = 1

    /** Coste de colocar la primera mascota y lo que sube cada una de las siguientes. */
    const val PLACE_BASE = 20
    const val PLACE_STEP = 15

    /** Precio de cada mejora según su rango en el árbol (el centro, el 0). */
    val UPGRADE_PRICES = listOf(10, 15, 20, 25)

    /** Capas de cada oleada respecto a las del señuelo de una sola mascota (DecoyRules.layerBudget). */
    const val BUDGET_FACTOR = 1.6

    /**
     * Desde el nivel [GROWTH_FROM], las capas crecen además un [GROWTH_PER_LEVEL] por nivel: con el equipo entero y sus
     * mejoras compradas, el oro ya no tiene en qué gastarse y las oleadas deben seguir apretando.
     */
    const val GROWTH_FROM = 12
    const val GROWTH_PER_LEVEL = 0.05

    /** Radio de golpe de un señuelo, en fracción de su lado (más fácil de acertar que un pájaro). */
    const val HIT_RADIUS = 0.6

    /** Apertura del cono (radianes) y lo que dura su dibujo (s). */
    const val CONE_ANGLE = 1.2
    const val CONE_SECONDS = 0.35

    /** Radio del estallido de las áreas y de las especiales, en lados de pájaro (× su mejora de tamaño). */
    const val AREA_RADIUS = 1.4
    const val SPECIAL_RADIUS = 2.0

    /** Recarga de la pasiva al chocar (cada señuelo que pasa cerca, como mucho una vez cada tanto). */
    const val TOUCH_COOLDOWN = 0.8

    /** Lo más que dura una parálisis en un señuelo (s). */
    const val MAX_STUN = 1.5

    /** Cada cuánto cambia de rumbo un señuelo (s, al azar entre los dos) y cuánto gira como mucho. */
    const val TURN_MIN = 1.2
    const val TURN_MAX = 2.6
    const val TURN_ANGLE = 0.7

    /** Parte del reloj de la oleada en la que van entrando los señuelos (el resto, ya están todos). */
    const val SPAWN_SHARE = 0.35

    /** Oro de más por superar (o aguantar) una oleada de nivel [level]. */
    fun waveGold(level: Int): Int = 12 + level

    /**
     * Recarga de cada habilidad según su columna, en segundos (con la velocidad de ataque al máximo): más corta que en
     * el duelo, porque aquí cada golpe quita una capa sea cual sea su daño. Las de varios objetivos (cono, área,
     * especial, halo), más largas.
     */
    fun cooldownOf(range: SkillRange?): Double = when (range) {
        SkillRange.touch -> TOUCH_COOLDOWN
        SkillRange.defensive -> 2.0
        SkillRange.basic, null -> 1.0
        SkillRange.short -> 0.8
        SkillRange.long -> 1.2
        SkillRange.cone -> 2.0
        SkillRange.area -> 2.5
        SkillRange.special -> 3.0
    }

    /** Lo que cuesta colocar otra mascota con [placed] ya colocadas. */
    fun placeCost(placed: Int): Int = PLACE_BASE + PLACE_STEP * placed

    /** Precio de la mejora [upgrade] de [skill] (por su rango). */
    fun upgradePrice(skill: PetSkillEntity, upgrade: SkillUpgrade): Int =
        UPGRADE_PRICES[SkillUpgrades.rankOf(skill, upgrade).coerceIn(UPGRADE_PRICES.indices)]

    /** Lo que multiplica las capas de la oleada de nivel [level] (respecto a DecoyRules.layerBudget). */
    fun budgetFactor(level: Int): Double = BUDGET_FACTOR * (1 + GROWTH_PER_LEVEL * (level - GROWTH_FROM).coerceAtLeast(0))

    /** Capas de la oleada de nivel [level]. */
    fun layerBudget(level: Int): Int = (DecoyRules.layerBudget(level) * budgetFactor(level)).roundToInt()

    /**
     * Alcance de una habilidad según su columna, en lados de pájaro: hasta dónde llega a por un señuelo (las pasivas,
     * su halo o el choque).
     */
    fun rangeOf(range: SkillRange?): Double = when (range) {
        SkillRange.touch -> 1.0
        SkillRange.defensive -> 1.8
        SkillRange.basic, null -> 4.2
        SkillRange.short -> 2.8
        SkillRange.long -> 6.5
        SkillRange.cone -> 3.2
        SkillRange.area -> 5.5
        SkillRange.special -> 6.0
    }

    /** Cómo ataca una habilidad en la defensa. */
    enum class Attack {
        /** Un proyectil hacia el señuelo (activas 1, 2 y 3). */
        Shot,

        /** Un cono delante, al momento (activa 4). */
        Cone,

        /** Un proyectil que estalla donde cae (activas 5 y 6). */
        Lob,

        /** Un pulso alrededor (pasiva 2). */
        Pulse,

        /** Golpea a los que pasan rozando (pasiva 1). */
        Touch,
    }

    fun attackOf(range: SkillRange?): Attack = when (range) {
        SkillRange.touch -> Attack.Touch
        SkillRange.defensive -> Attack.Pulse
        SkillRange.cone -> Attack.Cone
        SkillRange.area, SkillRange.special -> Attack.Lob
        else -> Attack.Shot
    }
}
