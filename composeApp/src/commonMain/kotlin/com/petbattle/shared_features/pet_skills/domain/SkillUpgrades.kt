package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.ShotSpecial
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import kotlinx.serialization.Serializable

/** Una mejora de una habilidad de proyectil (activas de niveles 1, 2 y 3) o de un aura (pasiva de nivel 2). */
@Serializable
enum class SkillUpgrade {
    /** El proyectil va más rápido. */
    speed,

    /** El proyectil es más grande (se ve más grande y su impacto es más ancho). */
    size,

    /** El proyectil rebota una vez más en el borde de la pantalla en vez de perderse. */
    bounce,

    /**
     * El proyectil puede romper los ataques del rival con los que choca (+[SkillUpgradeTree.BREAK_PER_UPGRADE]
     * de probabilidad por cada una; en las de luz, se suma a la suya).
     */
    breaking,

    /**
     * Obsoleta (las auras tenían placas): ya no se ofrece. Se queda para poder leer las partidas
     * que la compraron; al cargar se quita y se devuelven sus puntos (GameRules.migrate).
     */
    plate,

    /** Obsoleta (las auras tenían probabilidad): como [plate]. */
    chance,

    /** Obsoleta (las auras tenían una mejora para no apagarse con ataques): como [plate]. */
    steadfast,

    /**
     * Aura (pasiva de nivel 2): mientras se recarga, al chocar con el rival le aplica el efecto de la
     * pasiva de nivel 1 de su elemento (PetSkillsCatalog.touchByElement).
     */
    coolingTouch,

    /**
     * Corto alcance (activas de nivel 2): el proyectil llega más lejos antes de apagarse
     * (+[SkillUpgradeTree.RANGE_PER_UPGRADE] lados de pájaro, hasta el alcance máximo).
     */
    range,
}

/** Un nivel del árbol de mejoras: cuesta [cost] puntos de habilidad y se elige una de [options]. */
data class SkillUpgradeLevel(val cost: Int, val options: List<SkillUpgrade>)

/**
 * El árbol de mejoras de las habilidades de proyectil (activas de niveles 1, 2 y 3). Va por niveles, con
 * un coste creciente en puntos de habilidad (1, 2 y 3); en cada nivel se elige una de dos
 * mejoras. Cada columna tiene el suyo ([levelsFor]):
 * - nivel 1 (básica): velocidad o tamaño · rebote o velocidad · tamaño o romper;
 * - nivel 2 (corto alcance, se apaga antes de llegar al borde: sin rebotes): velocidad o
 *   alcance (lo deja en el máximo) · romper o velocidad · tamaño o romper;
 * - nivel 3 (largo alcance): velocidad o tamaño · rebote o velocidad · rebote o romper.
 * Ver docs/habilidades.md.
 */
object SkillUpgradeTree {
    private val basic = listOf(
        SkillUpgradeLevel(cost = 1, options = listOf(SkillUpgrade.speed, SkillUpgrade.size)),
        SkillUpgradeLevel(cost = 2, options = listOf(SkillUpgrade.bounce, SkillUpgrade.speed)),
        SkillUpgradeLevel(cost = 3, options = listOf(SkillUpgrade.size, SkillUpgrade.breaking)),
    )
    private val short = listOf(
        SkillUpgradeLevel(cost = 1, options = listOf(SkillUpgrade.speed, SkillUpgrade.range)),
        SkillUpgradeLevel(cost = 2, options = listOf(SkillUpgrade.breaking, SkillUpgrade.speed)),
        SkillUpgradeLevel(cost = 3, options = listOf(SkillUpgrade.size, SkillUpgrade.breaking)),
    )
    private val long = listOf(
        SkillUpgradeLevel(cost = 1, options = listOf(SkillUpgrade.speed, SkillUpgrade.size)),
        SkillUpgradeLevel(cost = 2, options = listOf(SkillUpgrade.bounce, SkillUpgrade.speed)),
        SkillUpgradeLevel(cost = 3, options = listOf(SkillUpgrade.bounce, SkillUpgrade.breaking)),
    )

    /** Las auras (pasivas de nivel 2) tienen una sola mejora: [SkillUpgrade.coolingTouch]. */
    private val aura = listOf(SkillUpgradeLevel(cost = AURA_UPGRADE_COST, options = listOf(SkillUpgrade.coolingTouch)))

    /** Puntos de habilidad que cuesta la mejora de un aura. */
    const val AURA_UPGRADE_COST = 2

    /** Los niveles del árbol de [skill] (según su columna). */
    fun levelsFor(skill: PetSkillEntity): List<SkillUpgradeLevel> = when (skill.range) {
        SkillRange.defensive -> aura
        SkillRange.short -> short
        SkillRange.long -> long
        else -> basic
    }

    /** Probabilidad de romper que da cada mejora de romper (+15 %). */
    const val BREAK_PER_UPGRADE = 0.15

    /** Velocidad del proyectil por cada mejora de velocidad (+25 %). */
    const val SPEED_PER_UPGRADE = 0.25

    /** Tamaño del proyectil por cada mejora de tamaño (+30 %; el impacto crece igual). */
    const val SIZE_PER_UPGRADE = 0.30

    /**
     * Alcance de más que da la mejora de alcance (corto alcance), en lados de pájaro: lo lleva de
     * DuelBalance.SHORT_RANGE_FRACTION (2,5) a 3, el máximo. Solo se ofrece una vez.
     */
    const val RANGE_PER_UPGRADE = 0.5

    /** Alcance de más (lados de pájaro) de un proyectil de corto alcance con estas mejoras. */
    fun rangeBonus(upgrades: List<SkillUpgrade>): Double = RANGE_PER_UPGRADE * upgrades.count { it == SkillUpgrade.range }

    /** Si [skill] es de proyectil con árbol de mejoras (activas de niveles 1, 2 y 3; el cono no). */
    fun upgradable(skill: PetSkillEntity): Boolean =
        skill.range in listOf(SkillRange.basic, SkillRange.short, SkillRange.long) &&
            (skill.special == null || skill.special is ShotSpecial)

    /** Si [skill] tiene árbol de mejoras: las de proyectil ([upgradable]) y las auras (una sola mejora). */
    fun hasTree(skill: PetSkillEntity): Boolean = upgradable(skill) || skill.range == SkillRange.defensive

    /** Si un aura con estas mejoras aplica, mientras se recarga, la pasiva de nivel 1 de su elemento al chocar. */
    fun coolingTouch(upgrades: List<SkillUpgrade>): Boolean = SkillUpgrade.coolingTouch in upgrades

    /** El siguiente nivel de [skill] a comprar tras [chosen] (las ya elegidas, en orden), o null si están todas. */
    fun nextLevel(skill: PetSkillEntity, chosen: List<SkillUpgrade>): SkillUpgradeLevel? = levelsFor(skill).getOrNull(chosen.size)

    /** Puntos que costaron las mejoras [chosen] de [skill] (las de sus niveles, en orden). */
    fun costOf(skill: PetSkillEntity, chosen: List<SkillUpgrade>): Int = levelsFor(skill).take(chosen.size).sumOf { it.cost }

    /** Factor de velocidad del proyectil con estas mejoras. */
    fun speedFactor(upgrades: List<SkillUpgrade>): Double = 1 + SPEED_PER_UPGRADE * upgrades.count { it == SkillUpgrade.speed }

    /** Factor de tamaño del proyectil con estas mejoras. */
    fun sizeFactor(upgrades: List<SkillUpgrade>): Double = 1 + SIZE_PER_UPGRADE * upgrades.count { it == SkillUpgrade.size }

    /** Rebotes en el borde de la pantalla con estas mejoras. */
    fun bounces(upgrades: List<SkillUpgrade>): Int = upgrades.count { it == SkillUpgrade.bounce }

    /** Probabilidad de romper ataques enemigos que dan estas mejoras. */
    fun breakChance(upgrades: List<SkillUpgrade>): Double = BREAK_PER_UPGRADE * upgrades.count { it == SkillUpgrade.breaking }
}

/** Las mejoras de la mascota en el modo [mode]: las de la partida normal o, aparte, las del de pruebas. */
fun PetProgressionEntity.upgradesFor(mode: GameMode?): Map<String, List<SkillUpgrade>> =
    if (mode == GameMode.normal) skillUpgrades else testSkillUpgrades

/** La progresión con [upgrades] como mejoras del modo [mode]. */
fun PetProgressionEntity.withUpgrades(mode: GameMode?, upgrades: Map<String, List<SkillUpgrade>>): PetProgressionEntity =
    if (mode == GameMode.normal) copy(skillUpgrades = upgrades) else copy(testSkillUpgrades = upgrades)
