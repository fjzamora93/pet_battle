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

    /** Rango 1, daño: daño +10 %. Todas salvo la activa 3 (que en su lugar tiene [longBounce]). */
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
    range,

    /**
     * Rango 3, utilidad (solo tras [replica]): **Bruma** (agua: activas 1 y 2) o **Bruma oscura**
     * (oscuridad: activas 2 y 5). Cada acierto deja en ese sitio una niebla que dura todo el combate;
     * el enemigo que la cruza vuela un [SkillUpgrades.MIST_SLOW] más despacio. Se acumulan.
     */
    mist,

    /**
     * Rango 3, utilidad (solo tras [replica]): **Estática** (electricidad: activas 1 y 2). Cada
     * acierto deja al enemigo cargado hasta que lo golpea un ataque de agua (activas de agua 1 y 2):
     * entonces recibe un golpe más y la parálisis de la electricidad, y se le gasta la carga.
     */
    staticCharge,

    /**
     * Rango 3, utilidad (solo tras [replica]): **Velocidad del rayo I** (electricidad: activa 3). El rayo
     * ya no sigue a su dueño: cruza la pantalla en línea recta y sale por el otro lado; si toca a su
     * dueño, este multiplica su vuelo por [SkillUpgrades.LIGHTNING_SPEED_FACTOR] durante
     * [SkillUpgrades.LIGHTNING_SPEED_SECONDS].
     */
    lightningSpeed,

    /**
     * Rango 4, utilidad (tras [lightningSpeed]): **Velocidad del rayo II**. Mientras dura la Velocidad
     * del rayo, chocar con el enemigo le aplica también la parálisis de la electricidad (además de
     * su pasiva, como siempre) y lo atraviesa en vez de rebotar.
     */
    lightningRam,

    /**
     * Rango 1, daño, **solo la activa 3** (en lugar de Daño I): **Rebote**, al tocar el borde rebota
     * una vez en vez de perderse. Su rama de daño es toda de rebotes y bifurcaciones.
     */
    longBounce,

    /** Rango 2, daño, activa 3 (tras [longBounce]): **Rebote II**, un rebote más (se suma). */
    longBounce2,

    /** Rango 3, daño, activa 3 (tras [longBounce2]): **Rebote III**, otro rebote más (se suma). */
    longBounce3,

    /**
     * Rango 2, daño, activa 3 (tras [longBounce]): **Bifurcación**. Al tocar el borde, el proyectil se
     * divide en dos que salen rebotados, abiertos (SkillUpgrades.FORK_ANGLE a cada lado), cada uno con
     * la mitad de daño y de zona de golpe. No gasta rebotes.
     */
    fork,

    /**
     * Rango 3, daño, activa 3 (tras [fork]): **Bifurcación II**. Los proyectiles bifurcados vuelven a
     * dividirse en el siguiente borde (un cuarto del daño y de la zona de golpe del original).
     */
    fork2;

    /** Profundidad en el árbol: 0 en el centro. */
    val rank: Int
        get() = when (this) {
            areaOfEffect, coolingTouch -> 0
            cooldown, damage, effect, longBounce -> 1
            cooldown2, projectileSpeed, damage2, hitbox, effect2, replica, longBounce2, fork -> 2
            breaking, bounce, range, mist, staticCharge, lightningSpeed, longBounce3, fork2 -> 3
            lightningRam -> 4
        }

    /** Rama de la constelación (null: la del centro, común a las tres). */
    val kind: UpgradeKind?
        get() = when (this) {
            areaOfEffect, coolingTouch -> null
            cooldown, cooldown2, projectileSpeed -> UpgradeKind.speed
            damage, damage2, hitbox, bounce, range, longBounce, longBounce2, longBounce3, fork, fork2 -> UpgradeKind.damage
            effect, effect2, replica, breaking, mist, staticCharge, lightningSpeed, lightningRam -> UpgradeKind.utility
        }

    /**
     * Las mejoras de las que sale (basta con tener una; cada habilidad solo tiene uno de los dos
     * centros). Vacío: el centro.
     */
    val parents: List<SkillUpgrade>
        get() = when (this) {
            areaOfEffect, coolingTouch -> emptyList()
            cooldown, damage, effect, longBounce -> listOf(areaOfEffect, coolingTouch)
            cooldown2, projectileSpeed -> listOf(cooldown)
            damage2, hitbox -> listOf(damage)
            effect2, replica -> listOf(effect)
            breaking -> listOf(effect2, replica)
            bounce -> listOf(damage2, hitbox)
            range -> listOf(hitbox)
            mist, staticCharge, lightningSpeed -> listOf(replica)
            lightningRam -> listOf(lightningSpeed)
            longBounce2, fork -> listOf(longBounce)
            longBounce3 -> listOf(longBounce2)
            fork2 -> listOf(fork)
        }
}

/**
 * Las mejoras de las habilidades: un **árbol de constelación** común a todas las habilidades de
 * combate. En el centro, **Área de efecto** (rango 0, sin tipo; en el anillo, su efecto en
 * enfriamiento); de él salen tres ramas, una por tipo (velocidad, daño y utilidad), con una mejora
 * de rango 1, dos de rango 2 y, en algunas columnas, nodos de rango 3 que unen las dos de rango 2
 * ([optionsFor]). La **activa 3** tiene otra rama de daño: Rebote, y de él Rebote II → III y
 * Bifurcación → II. Para desbloquear una mejora hay que tener una de las anteriores de las que sale
 * ([SkillUpgrade.parents]).
 *
 * Dos pasos, en la partida normal:
 * 1. **Aprender** (desbloquear): una pluma de colección de rareza N enseña una mejora de la habilidad
 *    de **nivel N** del **elemento primario** del ave que la soltó (FeatherRules.give). La elige el
 *    jugador, pero en orden: una de las que ya se pueden aprender ([learnable]: el centro, o una que
 *    salga de otra ya aprendida). La mascota la entrena durante un tiempo (TrainingRules), que se
 *    puede acortar con diamantes. Una a una y para cada mascota. Las habilidades de nivel 6 no tienen
 *    plumas ([FEATHER_MAX_LEVEL]): sus mejoras se aprenderán de otra forma (docs/reglas-pendientes.md).
 * 2. **Asignar**: poner en una aprendida [UPGRADE_COST] punto de habilidad (los dan los niveles). Es
 *    al momento, y quitarlo también (pagando oro: GameRules.refundUpgrade).
 *
 * En el modo de pruebas se asignan gratis, sin aprenderlas y en cualquier orden.
 * Ver docs/habilidades.md y docs/reglas-de-combate.md.
 */
object SkillUpgrades {
    /** Puntos de habilidad que cuesta cada mejora. */
    const val UPGRADE_COST = 1

    /** Nivel de habilidad más alto que tiene plumas (las rarezas van de 1 a 5; el nivel 6 no tiene). */
    const val FEATHER_MAX_LEVEL = 5

    /**
     * Las mejoras de [skill] que ya se pueden aprender con una pluma, con [learned] aprendidas: las que
     * no sabe y salen del centro o de alguna ya aprendida (en orden, siguiendo las ramas; el jugador
     * elige cuál). Vacío si es de nivel 6 o ya las sabe todas.
     */
    fun learnable(skill: PetSkillEntity, learned: List<SkillUpgrade>): List<SkillUpgrade> =
        if (!learnableWithFeathers(skill)) emptyList() else optionsFor(skill).filter { canUnlock(skill, learned, it) }

    /** Si las plumas pueden enseñar mejoras de [skill]: las de nivel 1 a [FEATHER_MAX_LEVEL]. */
    fun learnableWithFeathers(skill: PetSkillEntity): Boolean =
        hasTree(skill) && (skill.range?.level ?: 0) in 1..FEATHER_MAX_LEVEL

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

    /** Rebotes en el borde de [SkillUpgrade.bounce] (y de cada Rebote de la activa 3). */
    const val BOUNCES = 1

    /** Bifurcación: daño y zona de golpe de cada mitad respecto al proyectil que se divide. */
    const val FORK_POWER = 0.5
    const val FORK_SIZE = 0.5

    /** Bifurcación: lo que se abre cada mitad respecto al rebote (radianes, a cada lado; 25°). */
    const val FORK_ANGLE = 25 * kotlin.math.PI / 180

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

    /** Lo que frena cada Bruma al enemigo que está dentro (−5 % de vuelo; se suman las que se pisan). */
    const val MIST_SLOW = 0.05

    /** Tope de lo que frenan las Brumas juntas (−50 %, como el del enfriado). */
    const val MIST_MAX_SLOW = 0.5

    /** Radio de cada Bruma, en lados de pájaro. */
    const val MIST_RADIUS = 0.8

    /** Velocidad del rayo: el vuelo × 3 durante 2 s. */
    const val LIGHTNING_SPEED_FACTOR = 3.0
    const val LIGHTNING_SPEED_SECONDS = 2.0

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
                SkillUpgrade.projectileSpeed -> skill.range in projectileRanges
                // La activa 3 cambia su rama de daño entera por la de rebotes y bifurcaciones.
                SkillUpgrade.damage, SkillUpgrade.damage2, SkillUpgrade.hitbox -> skill.range != SkillRange.long
                SkillUpgrade.bounce -> skill.range == SkillRange.basic || skill.range == SkillRange.short
                SkillUpgrade.longBounce, SkillUpgrade.longBounce2, SkillUpgrade.longBounce3,
                SkillUpgrade.fork, SkillUpgrade.fork2 -> skill.range == SkillRange.long
                SkillUpgrade.replica -> skill.range in projectileRanges || skill.range == SkillRange.cone || skill.range == SkillRange.area
                SkillUpgrade.breaking -> skill.range in projectileRanges || skill.range == SkillRange.cone
                SkillUpgrade.range -> skill.range == SkillRange.short
                // Las de rango 3 que salen solo de Réplica, cada una en sus habilidades.
                SkillUpgrade.mist -> hasMist(skill)
                SkillUpgrade.staticCharge -> skill.element == PetElement.electric && skill.range in firstActives
                SkillUpgrade.lightningSpeed, SkillUpgrade.lightningRam -> skill.element == PetElement.electric && skill.range == SkillRange.long
                else -> true
            }
        }
    }

    /** Activas 1 y 2 (las únicas de agua «de agua»: las demás son de hielo o nieve). */
    private val firstActives = setOf(SkillRange.basic, SkillRange.short)

    /** Si [skill] puede llevar Bruma: las activas 1 y 2 de agua y las 2 y 5 de oscuridad. */
    private fun hasMist(skill: PetSkillEntity): Boolean = when (skill.element) {
        PetElement.water -> skill.range in firstActives
        PetElement.darkness -> skill.range == SkillRange.short || skill.range == SkillRange.area
        else -> false
    }

    /** Si [skill] es un ataque **de agua** que descarga la Estática: las activas de agua 1 y 2. */
    fun isWaterAttack(skill: PetSkillEntity): Boolean = skill.element == PetElement.water && skill.range in firstActives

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

    /**
     * Si [upgrade] se puede quitar de [chosen] sin dejar colgada ninguna otra: cada una de las que
     * quedan sigue teniendo alguna de sus [SkillUpgrade.parents] (o es del centro). Así se recuperan
     * desde fuera hacia dentro, al revés de como se aprenden.
     */
    fun canRemove(chosen: List<SkillUpgrade>, upgrade: SkillUpgrade): Boolean {
        if (upgrade !in chosen) return false
        val rest = chosen - upgrade
        return rest.all { it.parents.isEmpty() || it.parents.any { p -> p in rest } }
    }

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
        BOUNCES * upgrades.count { it in bounceUpgrades }

    private val bounceUpgrades = setOf(SkillUpgrade.bounce, SkillUpgrade.longBounce, SkillUpgrade.longBounce2, SkillUpgrade.longBounce3)

    /** Veces que el proyectil se divide en el borde con estas mejoras (Bifurcación y Bifurcación II). */
    fun forks(upgrades: List<SkillUpgrade>): Int =
        upgrades.count { it == SkillUpgrade.fork || it == SkillUpgrade.fork2 }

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

/** Las mejoras aprendidas de la mascota en el modo [mode] (sin contar las asignadas; ver [learnedOf]). */
fun PetProgressionEntity.learnedFor(mode: GameMode?): Map<String, List<SkillUpgrade>> =
    if (mode == GameMode.normal) learnedUpgrades else testLearnedUpgrades

/** La progresión con [learned] como mejoras aprendidas del modo [mode]. */
fun PetProgressionEntity.withLearned(mode: GameMode?, learned: Map<String, List<SkillUpgrade>>): PetProgressionEntity =
    if (mode == GameMode.normal) copy(learnedUpgrades = learned) else copy(testLearnedUpgrades = learned)

/** Las mejoras aprendidas de la habilidad [skillId] en el modo [mode]: las aprendidas y las asignadas. */
fun PetProgressionEntity.learnedOf(mode: GameMode?, skillId: String): List<SkillUpgrade> =
    (learnedFor(mode)[skillId].orEmpty() + upgradesFor(mode)[skillId].orEmpty()).distinct()
