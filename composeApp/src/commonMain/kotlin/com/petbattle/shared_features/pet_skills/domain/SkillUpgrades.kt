package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import kotlinx.serialization.Serializable

/** Tipo de una mejora: a qué rama de la constelación pertenece (la del centro no tiene tipo). */
enum class UpgradeKind {
    /** Efectos adicionales: más efecto de su elemento, réplicas… */
    utility,

    /** Rapidez: menos recarga, proyectiles más rápidos… */
    speed,

    /** Daño: más daño, zona de golpe más grande… */
    damage,
}

/**
 * Una mejora de una habilidad de combate: un nodo del **árbol de constelación** (ver [SkillUpgrades]).
 * Cada una tiene su [rank] (lo profunda que está: 0 en el centro), su [kind] (la rama; null en la
 * del centro) y sus [parents] (basta con tener **una** de ellas para desbloquearla; vacío en el centro).
 */
@Serializable
enum class SkillUpgrade {
    /** Rango 0, centro, sin tipo: **Área de efecto**, zona de golpe y partícula algo más grandes. Todas salvo el anillo. */
    areaOfEffect,

    /**
     * Rango 0, centro del **anillo** (pasiva 2), en lugar de Área de efecto: mientras el aura se
     * recarga, chocar con el rival le aplica la pasiva 1 de su elemento.
     */
    coolingTouch,

    /** Rango 1, velocidad: recarga −10 %. */
    cooldown,

    /** Rango 1, daño: daño +10 %. */
    damage,

    /** Rango 1, utilidad: el efecto de su elemento +10 % (sobre el valor base de la habilidad). */
    effect,

    /** Rango 2, velocidad (tras [cooldown]): recarga −20 % (en total, no se suma al −10 %). */
    cooldown2,

    /** Rango 2, velocidad (tras [cooldown]): proyectil +20 % más rápido. Solo activas 1, 2 y 3. */
    projectileSpeed,

    /** Rango 2, daño (tras [damage]): daño +20 % (en total, no se suma al +10 %). */
    damage2,

    /** Rango 2, daño (tras [damage]): zona de golpe +10 % (se suma a la de [areaOfEffect]). */
    hitbox,

    /** Rango 2, utilidad (tras [effect]): el efecto de su elemento +20 % (en total). */
    effect2,

    /**
     * Rango 2, utilidad (tras [effect]): **Réplica**. Activas 4 y 5: 20 % de que el lanzamiento se
     * repita en la misma zona a la mitad de tamaño y de daño. Activas 1, 2 y 3: 20 % de que salga un
     * segundo proyectil con la mitad de daño 0,5 s después, en la misma dirección.
     */
    replica,

    /**
     * Rango 3, utilidad (tras [effect2] o [replica]): **Romper**, +15 % de probabilidad de romper los
     * ataques del rival con los que choca. Activas 1 a 4 (el cono, los que entran en él).
     */
    breaking,

    /**
     * Rango 3, daño (tras [damage2] o [hitbox]): **Rebote**, al tocar el borde de la pantalla rebota
     * una vez en vez de perderse. Activas 1, 2 y 3 (la 2, solo si llega al borde).
     */
    bounce,

    /** Rango 3, daño (solo tras [hitbox]): **Alcance**, +0,5 lados de recorrido. Solo la activa 2. */
    range;

    /** Profundidad en el árbol: 0 en el centro. */
    val rank: Int
        get() = when (this) {
            areaOfEffect, coolingTouch -> 0
            cooldown, damage, effect -> 1
            cooldown2, projectileSpeed, damage2, hitbox, effect2, replica -> 2
            breaking, bounce, range -> 3
        }

    /** Rama de la constelación (null: la del centro, común a las tres). */
    val kind: UpgradeKind?
        get() = when (this) {
            areaOfEffect, coolingTouch -> null
            cooldown, cooldown2, projectileSpeed -> UpgradeKind.speed
            damage, damage2, hitbox, bounce, range -> UpgradeKind.damage
            effect, effect2, replica, breaking -> UpgradeKind.utility
        }

    /**
     * Las mejoras de las que sale (basta con tener una; cada habilidad solo tiene uno de los dos
     * centros). Vacío: el centro.
     */
    val parents: List<SkillUpgrade>
        get() = when (this) {
            areaOfEffect, coolingTouch -> emptyList()
            cooldown, damage, effect -> listOf(areaOfEffect, coolingTouch)
            cooldown2, projectileSpeed -> listOf(cooldown)
            damage2, hitbox -> listOf(damage)
            effect2, replica -> listOf(effect)
            breaking -> listOf(effect2, replica)
            bounce -> listOf(damage2, hitbox)
            range -> listOf(hitbox)
        }
}

/**
 * Las mejoras de las habilidades: un **árbol de constelación** común a todas las habilidades de
 * combate. En el centro, **Área de efecto** (rango 0, sin tipo; en el anillo, su efecto en
 * enfriamiento); de él salen tres ramas, una por tipo (velocidad, daño y utilidad), con una mejora
 * de rango 1, dos de rango 2 y, en algunas columnas, nodos de rango 3 que unen las dos de rango 2
 * ([optionsFor]). Para desbloquear una mejora hay que tener una de las anteriores de las que sale
 * ([SkillUpgrade.parents]). Cada una cuesta [UPGRADE_COST] punto de habilidad (los dan los
 * niveles y las plumas de colección: FeatherRules); en el modo de pruebas, gratis.
 * Ver docs/habilidades.md y docs/reglas-de-combate.md.
 */
object SkillUpgrades {
    /** Puntos de habilidad que cuesta cada mejora. */
    const val UPGRADE_COST = 1

    /** Tamaño de más (zona de golpe y partícula) de Área de efecto (+15 %). */
    const val AREA_SIZE = 0.15

    /** Tamaño de más de la zona de golpe de [SkillUpgrade.hitbox] (+10 %, se suma). */
    const val HITBOX_SIZE = 0.10

    /** Recarga que quitan [SkillUpgrade.cooldown] (−10 %) y [SkillUpgrade.cooldown2] (−20 %, en total). */
    const val COOLDOWN_1 = 0.10
    const val COOLDOWN_2 = 0.20

    /** Daño de más de [SkillUpgrade.damage] (+10 %) y [SkillUpgrade.damage2] (+20 %, en total). */
    const val DAMAGE_1 = 0.10
    const val DAMAGE_2 = 0.20

    /** Efecto del elemento de más de [SkillUpgrade.effect] (+10 %) y [SkillUpgrade.effect2] (+20 %, en total). */
    const val EFFECT_1 = 0.10
    const val EFFECT_2 = 0.20

    /** Probabilidad de romper de [SkillUpgrade.breaking] (+15 %). */
    const val BREAK_CHANCE = 0.15

    /** Rebotes en el borde de [SkillUpgrade.bounce]. */
    const val BOUNCES = 1

    /** Lados de recorrido de más del corto alcance con [SkillUpgrade.range]. */
    const val RANGE_BONUS = 0.5

    /** Velocidad de más del proyectil con [SkillUpgrade.projectileSpeed] (+20 %). */
    const val PROJECTILE_SPEED = 0.20

    /** Probabilidad de la réplica (20 %). */
    const val REPLICA_CHANCE = 0.20

    /** Daño de la réplica (activas 4 y 5) y del segundo proyectil (activas 1, 2 y 3): la mitad. */
    const val REPLICA_POWER = 0.5

    /** Tamaño de la réplica de las activas 4 y 5: la mitad. */
    const val REPLICA_SIZE = 0.5

    /** Segundos tras el lanzamiento a los que sale la réplica o el segundo proyectil. */
    const val REPLICA_DELAY = 0.5

    /** Columnas de las activas de proyectil (1, 2 y 3). */
    private val projectileRanges = setOf(SkillRange.basic, SkillRange.short, SkillRange.long)

    /** Las mejoras del árbol de [skill] (las de rango 2 que no le valen, fuera), del centro hacia fuera. */
    fun optionsFor(skill: PetSkillEntity): List<SkillUpgrade> {
        if (!hasTree(skill)) return emptyList()
        val aura = skill.range == SkillRange.defensive
        return SkillUpgrade.entries.filter {
            when (it) {
                SkillUpgrade.areaOfEffect -> !aura
                SkillUpgrade.coolingTouch -> aura
                SkillUpgrade.projectileSpeed, SkillUpgrade.bounce -> skill.range in projectileRanges
                SkillUpgrade.replica -> skill.range in projectileRanges || skill.range == SkillRange.cone || skill.range == SkillRange.area
                SkillUpgrade.breaking -> skill.range in projectileRanges || skill.range == SkillRange.cone
                SkillUpgrade.range -> skill.range == SkillRange.short
                else -> true
            }
        }
    }

    /** Si [skill] tiene árbol de mejoras: todas las de combate (las que tienen columna). */
    fun hasTree(skill: PetSkillEntity): Boolean = skill.range != null

    /** Si [skill] es una activa de proyectil (1, 2 o 3). */
    fun isProjectile(skill: PetSkillEntity): Boolean = skill.range in projectileRanges

    /**
     * Si con [chosen] ya compradas se puede desbloquear [upgrade] de [skill]: es de su árbol, no la
     * tiene y tiene alguna de las anteriores de las que sale (con [anyOrder], en el modo de pruebas,
     * eso no hace falta).
     */
    fun canUnlock(skill: PetSkillEntity, chosen: List<SkillUpgrade>, upgrade: SkillUpgrade, anyOrder: Boolean = false): Boolean =
        upgrade in optionsFor(skill) && upgrade !in chosen &&
            (anyOrder || upgrade.parents.isEmpty() || upgrade.parents.any { it in chosen })

    /** Las mejoras de [skill] que se pueden desbloquear ya, con [chosen] compradas. */
    fun unlockable(skill: PetSkillEntity, chosen: List<SkillUpgrade>): List<SkillUpgrade> =
        optionsFor(skill).filter { canUnlock(skill, chosen, it) }

    /**
     * [count] mejoras al azar del árbol de [skill] (o las que quepan), respetando las ramas: cada una,
     * de entre las que ya se pueden desbloquear. Para los rivales y los jefes.
     */
    fun randomPath(skill: PetSkillEntity, count: Int, random: kotlin.random.Random, from: List<SkillUpgrade> = emptyList()): List<SkillUpgrade> {
        val chosen = from.toMutableList()
        repeat(count) {
            val next = unlockable(skill, chosen).randomOrNull(random) ?: return chosen
            chosen += next
        }
        return chosen
    }

    /** Puntos que costaron las mejoras [chosen]. */
    fun costOf(chosen: List<SkillUpgrade>): Int = chosen.size * UPGRADE_COST

    /** Factor de tamaño (zona de golpe y dibujo) con estas mejoras. */
    fun sizeFactor(upgrades: List<SkillUpgrade>): Double =
        1 + (if (SkillUpgrade.areaOfEffect in upgrades) AREA_SIZE else 0.0) + (if (SkillUpgrade.hitbox in upgrades) HITBOX_SIZE else 0.0)

    /** Factor de la recarga con estas mejoras (menos de 1: recarga antes). */
    fun cooldownFactor(upgrades: List<SkillUpgrade>): Double = 1 - when {
        SkillUpgrade.cooldown2 in upgrades -> COOLDOWN_2
        SkillUpgrade.cooldown in upgrades -> COOLDOWN_1
        else -> 0.0
    }

    /** Factor del daño con estas mejoras. */
    fun damageFactor(upgrades: List<SkillUpgrade>): Double = 1 + when {
        SkillUpgrade.damage2 in upgrades -> DAMAGE_2
        SkillUpgrade.damage in upgrades -> DAMAGE_1
        else -> 0.0
    }

    /** Factor del efecto del elemento (parálisis, enfriado, resistencia…) con estas mejoras. */
    fun effectFactor(upgrades: List<SkillUpgrade>): Double = 1 + when {
        SkillUpgrade.effect2 in upgrades -> EFFECT_2
        SkillUpgrade.effect in upgrades -> EFFECT_1
        else -> 0.0
    }

    /** Factor de velocidad del proyectil con estas mejoras. */
    fun speedFactor(upgrades: List<SkillUpgrade>): Double =
        1 + if (SkillUpgrade.projectileSpeed in upgrades) PROJECTILE_SPEED else 0.0

    /** Probabilidad de romper con estas mejoras. */
    fun breakChance(upgrades: List<SkillUpgrade>): Double =
        if (SkillUpgrade.breaking in upgrades) BREAK_CHANCE else 0.0

    /** Rebotes en el borde con estas mejoras. */
    fun bounces(upgrades: List<SkillUpgrade>): Int =
        if (SkillUpgrade.bounce in upgrades) BOUNCES else 0

    /** Lados de recorrido de más del corto alcance con estas mejoras. */
    fun rangeBonus(upgrades: List<SkillUpgrade>): Double =
        if (SkillUpgrade.range in upgrades) RANGE_BONUS else 0.0

    /** Si con estas mejoras el anillo aplica la pasiva 1 al chocar mientras se recarga. */
    fun coolingTouch(upgrades: List<SkillUpgrade>): Boolean = SkillUpgrade.coolingTouch in upgrades

    /** Probabilidad de réplica (o de segundo proyectil) con estas mejoras. */
    fun replicaChance(upgrades: List<SkillUpgrade>): Double =
        if (SkillUpgrade.replica in upgrades) REPLICA_CHANCE else 0.0
}

/** Las mejoras de la mascota en el modo [mode]: las de la partida normal o, aparte, las del de pruebas. */
fun PetProgressionEntity.upgradesFor(mode: GameMode?): Map<String, List<SkillUpgrade>> =
    if (mode == GameMode.normal) upgrades else testUpgrades

/** La progresión con [upgrades] como mejoras del modo [mode]. */
fun PetProgressionEntity.withUpgrades(mode: GameMode?, upgrades: Map<String, List<SkillUpgrade>>): PetProgressionEntity =
    if (mode == GameMode.normal) copy(upgrades = upgrades) else copy(testUpgrades = upgrades)
