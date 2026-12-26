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

    /** Penetración: el proyectil sigue tras golpear, o se divide (solo en el árbol de las activas 1 y 2). */
    piercing,
}

/**
 * Una mejora de una habilidad de combate: un nodo del **árbol de constelación** (ver [SkillUpgrades]).
 * Cada una tiene su [rank] (lo profunda que está: 0 en el centro; en el árbol de los proyectiles algunas van en otro:
 * SkillUpgrades.rankOf), su [kind] (la rama; null en la del centro) y sus [parents] (basta con tener **una** de ellas para desbloquearla; vacío en el centro).
 */
@Serializable
enum class SkillUpgrade {
    /** Rango 0, centro, sin tipo: **Área de efecto**, zona de golpe y partícula algo más grandes. Todas salvo el anillo y las activas 1, 2 y 3 ([burst]). */
    areaOfEffect,

    /**
     * Rango 0, centro del **anillo** (pasiva 2), en lugar de Área de efecto: mientras el aura se
     * recarga, chocar con el rival le aplica la pasiva 1 de su elemento.
     */
    coolingTouch,

    /** Rango 1, velocidad: recarga −10 %. */
    cooldown,

    /** Rango 1, daño: daño +10 %. Todas salvo las activas 1, 2 y 3. */
    damage,

    /** Rango 1, utilidad: el efecto de su elemento +10 % (sobre el valor base de la habilidad). */
    effect,

    /** Rango 2, velocidad (tras [cooldown]): recarga −20 % (en total, no se suma al −10 %). */
    cooldown2,

    /** Rango 1, velocidad (tras [burst]): proyectil +20 % más rápido. Solo la activa 3 (es toda su rama de velocidad). */
    projectileSpeed,

    /** Rango 2, daño (tras [damage]): daño +20 % (en total, no se suma al +10 %). */
    damage2,

    /** Rango 2, daño (tras [damage]): zona de golpe +10 % (se suma a la de [areaOfEffect]). */
    hitbox,

    /** Rango 2, utilidad (tras [effect]): el efecto de su elemento +20 % (en total). */
    effect2,

    /**
     * **Réplica**. Utilidad, rango 2 (tras [effect]) en la activa 4 y rango 1 (tras el centro) en la 5: 20 % de que se
     * repita el lanzamiento 0,5 s después, en la misma zona a la mitad de tamaño y de daño. En la 5 deja además una zona
     * para todo el combate (SkillUpgrades.zoneOf). Rango 1 (tras [burst]) en las activas 1, 2 y 3:
     * 25 % de un segundo proyectil con **todo** el daño y la mitad de tamaño.
     */
    replica,

    /**
     * Rango 3, utilidad (tras [effect2] o [replica]): **Romper**, +15 % de probabilidad de romper los
     * ataques del rival que entran en él. Solo la activa 4 (el cono).
     */
    breaking,

    /**
     * Rango 1, daño (tras [burst]): **Rebote**, al tocar el borde de la pantalla rebota
     * una vez en vez de perderse. Activas 1 y 2 (la 2, solo si llega al borde).
     */
    bounce,

    /** **Alcance**: retirada, no está en ningún árbol. Se conserva para poder leer las partidas que la tenían (UpgradeMigration). */
    range,

    /**
     * Rango 2, utilidad (solo tras [replica]): **Bruma** (agua: activas 1 y 2) o **Bruma oscura**
     * (oscuridad: activas 2 y 5). Cada acierto deja en ese sitio una niebla que dura todo el combate;
     * el enemigo que la cruza vuela un [SkillUpgrades.MIST_SLOW] más despacio. Se acumulan.
     */
    mist,

    /**
     * Rango 2, utilidad (solo tras [replica]): **Estática** (electricidad: activas 1 y 2). Cada
     * acierto deja al enemigo cargado hasta que lo golpea un ataque de agua (activas de agua 1 y 2):
     * entonces recibe un golpe más y la parálisis de la electricidad, y se le gasta la carga.
     */
    staticCharge,

    /**
     * Rango 2, utilidad (solo tras [replica]): **Velocidad del rayo I** (electricidad: activa 3). El rayo
     * ya no sigue a su dueño: cruza la pantalla en línea recta y sale por el otro lado; si toca a su
     * dueño, este multiplica su vuelo por [SkillUpgrades.LIGHTNING_SPEED_FACTOR] durante
     * [SkillUpgrades.LIGHTNING_SPEED_SECONDS].
     */
    lightningSpeed,

    /**
     * Rango 3, utilidad (tras [lightningSpeed]): **Velocidad del rayo II**. Mientras dura la Velocidad
     * del rayo, chocar con el enemigo le aplica también la parálisis de la electricidad (además de
     * su pasiva, como siempre) y lo atraviesa en vez de rebotar.
     */
    lightningRam,

    /**
     * Rango 1, daño, **solo la activa 3**: **Rebote**, al tocar el borde rebota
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
     * dividirse en el siguiente borde: un cuarto del daño del original, sin perder más tamaño. Y si dos bifurcados
     * (del mismo lanzamiento o de otro) se cruzan, **se unen**: suman daño y tamaño (DuelGame.mergeForks).
     */
    fork2,

    // --- El árbol de los proyectiles: activas 1, 2 y 3 (con [replica] y otras de arriba) ---

    /**
     * Rango 0, centro de las activas 1, 2 y 3: **Estallido**. Al golpear, el proyectil estalla y golpea también a los
     * **demás** enemigos que haya cerca (SkillUpgrades.BURST_RADIUS); al golpeado, solo una vez.
     */
    burst,

    /**
     * Rango 1 (tras [burst]): **Penetración**. Al golpear, el proyectil sigue su camino y, si vuelve a tocar a un
     * enemigo, tiene SkillUpgrades.PIERCE_CHANCE de acertar. Desde el primer golpe se ve semitransparente. Solo activas 1 y 2.
     */
    pierce,

    /** Rango 2 (tras [pierce]): **Penetración II**, los golpes siguientes aciertan siempre. */
    pierce2,

    /**
     * Rango 2 (tras [pierce]): **Bifurcación**. Al golpear, el proyectil se divide en dos que salen por la espalda
     * del enemigo, a 90° uno de otro, con el acierto de [pierce].
     */
    split,

    /** Rango 2 (tras [replica]): **Réplica II**, la probabilidad de la réplica sube al 50 %. Solo activas 1, 2 y 3. */
    replica2,

    /** Rango 2, solo la activa 2 (tras [bounce]): **Rebote extendido**, tras rebotar sigue hasta el borde de la pantalla, sin el límite de su alcance. */
    bounceFar,

    /**
     * Rango 2, solo la activa 2 (tras [bounce]): **Precisión**. A la mitad del recorrido vuelve a apuntar a donde esté
     * entonces el enemigo; si rebota, otra vez a la mitad de lo que le quede.
     */
    precision,

    // --- El árbol de las áreas: activas 5 (con [areaOfEffect], [cooldown], [cooldown2], [replica] y [mist]) ---

    /**
     * Rango 1, daño, activas 5: **Marcar**. El enemigo alcanzado queda marcado y, a los SkillUpgrades.MARK_SECONDS, la
     * habilidad se vuelve a lanzar donde esté: a él no le hace nada, pero sí a los demás enemigos que haya cerca.
     */
    mark,

    /** Rango 1, utilidad, solo el Círculo de runas (en lugar de [replica]): **Gran círculo**, un círculo más grande. */
    bigCircle,

    /**
     * Rango 2, utilidad, solo el Círculo de runas (tras [bigCircle]): **Petrificación**. Quien aguanta atrapado hasta el
     * final se queda de piedra SkillUpgrades.PETRIFY_SECONDS.
     */
    petrification;

    /** Profundidad en el árbol: 0 en el centro. La de una mejora en una habilidad concreta, con SkillUpgrades.rankOf. */
    val rank: Int
        get() = when (this) {
            areaOfEffect, coolingTouch, burst -> 0
            cooldown, damage, effect, longBounce, bounce, pierce, projectileSpeed, mark, bigCircle -> 1
            cooldown2, damage2, hitbox, effect2, replica, longBounce2, fork, pierce2, split, replica2, bounceFar, precision, staticCharge, lightningSpeed, mist, petrification -> 2
            breaking, range, lightningRam, longBounce3, fork2 -> 3
        }

    /** Rama de la constelación (null: la del centro, común a las tres). */
    val kind: UpgradeKind?
        get() = when (this) {
            areaOfEffect, coolingTouch, burst -> null
            cooldown, cooldown2, projectileSpeed -> UpgradeKind.speed
            damage, damage2, hitbox, bounce, bounceFar, precision, range, longBounce, longBounce2, longBounce3, fork, fork2, mark -> UpgradeKind.damage
            effect, effect2, replica, breaking, replica2, mist, staticCharge, lightningSpeed, lightningRam, bigCircle, petrification -> UpgradeKind.utility
            pierce, pierce2, split -> UpgradeKind.piercing
        }

    /**
     * Las mejoras de las que sale (basta con tener una; cada habilidad solo tiene uno de los
     * centros). Vacío: el centro. Las de una mejora en una habilidad concreta, con SkillUpgrades.parentsOf.
     */
    val parents: List<SkillUpgrade>
        get() = when (this) {
            areaOfEffect, coolingTouch, burst -> emptyList()
            cooldown, damage, effect -> listOf(areaOfEffect, coolingTouch)
            cooldown2 -> listOf(cooldown)
            damage2, hitbox -> listOf(damage)
            effect2 -> listOf(effect)
            // En las activas 1, 2 y 3 sale del centro.
            replica -> listOf(effect, burst)
            breaking -> listOf(effect2, replica)
            bounce, pierce, longBounce, projectileSpeed -> listOf(burst)
            pierce2, split -> listOf(pierce)
            bounceFar, precision -> listOf(bounce)
            replica2 -> listOf(replica)
            range -> listOf(hitbox)
            mist, staticCharge, lightningSpeed -> listOf(replica)
            lightningRam -> listOf(lightningSpeed)
            longBounce2, fork -> listOf(longBounce)
            longBounce3 -> listOf(longBounce2)
            fork2 -> listOf(fork)
            mark, bigCircle -> listOf(areaOfEffect)
            petrification -> listOf(bigCircle)
        }
}

/** Lo que hace la zona que deja la Réplica de una activa 5 (SkillUpgrades.zoneOf), durante todo el combate. */
enum class ZoneKind {
    /** Hemorragia: quien la dejó se cura más con el daño de sangre que reciben los enemigos que están dentro. */
    blood,

    /** Juicio: los enemigos que atacan desde dentro fallan más. */
    light,

    /** Tormenta eléctrica: quien la dejó vuela más rápido dentro. */
    static,

    /** Torre de fuego (Ola de calor): los enemigos golpeados dentro reciben más daño. */
    heat,

    /** Anillo de hielo y Mariposas: una Bruma, como la de [SkillUpgrade.mist]. */
    mist,
}

/**
 * Las mejoras de las habilidades: un **árbol de constelación**.
 *
 * Las de **proyectil** (activas 1, 2 y 3) tienen el suyo ([hasShotTree]): en el centro, **Estallido**; de él salen
 * tres ramas:
 * - activas 1 y 2: **Rebote** (y de él, en la 2, Rebote extendido y Precisión), **Penetración** (y de ella Penetración II y Bifurcación) y **Réplica** (y de ella
 *   Réplica II y, según el elemento, Bruma o Estática);
 * - activa 3: **Rebote** (y de él Rebote II → III y Bifurcación → II), **Proyectil veloz** y **Réplica** (y de ella
 *   Réplica II y, en electricidad, Velocidad del rayo I → II).
 *
 * En él solo se puede asignar **una mejora de cada rango**: elegir una bloquea las demás del
 * mismo ([blockedBy]). Aprenderlas, en cambio, se pueden aprender todas. Excepción: las mascotas nacidas de cría
 * pueden llevar a la vez, y seguir hacia dentro, las ramas que **heredaron** de sus padres.
 *
 * Las **áreas** (activas 5) tienen otro ([hasAreaTree]): en el centro, Área de efecto; de él salen **Recarga I** (y de ella
 * la II), que se descuentan con cada acierto, **Marcar** y **Réplica**, que además deja una zona según el elemento
 * ([zoneOf]); de la de oscuridad sale Bruma oscura. El Círculo de runas (tierra) lleva, en vez de Réplica, **Gran
 * círculo** y, de él, **Petrificación**.
 *
 * Las demás comparten otro. En el centro, **Área de efecto** (rango 0, sin tipo; en el anillo, su efecto en
 * enfriamiento); de él salen tres ramas, una por tipo (velocidad, daño y utilidad), con una mejora
 * de rango 1, dos de rango 2 y, en algunas columnas, nodos de rango 3 que unen las dos de rango 2
 * ([optionsFor]). Para desbloquear una mejora hay que tener una de las anteriores de las que sale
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
     * elige cuál). Aprender no bloquea nada ([blockedBy] es solo de asignar). Vacío si es de nivel 6 o ya las sabe todas.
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

    /** Bifurcación: daño (cada vez) y zona de golpe (solo la primera) de cada mitad respecto al proyectil que se divide. */
    const val FORK_POWER = 0.5
    const val FORK_SIZE = 0.5

    /** Bifurcación II: lo más grandes que pueden llegar a ser los que se unen, respecto al proyectil sin dividir. */
    const val MERGE_MAX_SIZE = 2.0

    /** Precisión: en qué parte del recorrido vuelve a apuntar. */
    const val REAIM_AT = 0.5

    /** Bifurcación: lo que se abre cada mitad respecto al rebote (radianes, a cada lado; 25°). */
    const val FORK_ANGLE = 25 * kotlin.math.PI / 180

    /** Velocidad de más del proyectil con [SkillUpgrade.projectileSpeed] (+20 %). */
    const val PROJECTILE_SPEED = 0.20

    /** Recarga de las activas 5: segundos que le quitan a la suya, cada vez que aciertan, [SkillUpgrade.cooldown] y [SkillUpgrade.cooldown2] (en total, no se suman). */
    const val HIT_RECHARGE_1 = 0.75
    const val HIT_RECHARGE_2 = 1.5

    /** Marcar: segundos desde que alcanza al enemigo hasta que la habilidad se vuelve a lanzar donde esté. */
    const val MARK_SECONDS = 3.0

    /** Gran círculo: tamaño de más del Círculo de runas (+40 %; se suma al de Área de efecto). */
    const val BIG_CIRCLE_SIZE = 0.40

    /** Petrificación: segundos que se queda de piedra quien aguanta atrapado hasta el final. */
    const val PETRIFY_SECONDS = 1.0

    /** Zonas de la Réplica de las activas 5 (ver [ZoneKind]): cuánto más se cura, cuánto más falla, cuánto más vuela y cuánto más daño recibe. */
    const val BLOOD_ZONE_HEAL = 0.50
    const val LIGHT_ZONE_MISS = 0.20
    const val STATIC_ZONE_SPEED = 0.50
    const val HEAT_ZONE_DAMAGE = 0.30

    /** Probabilidad de la réplica en las activas 4 y 5 (20 %). */
    const val REPLICA_CHANCE = 0.20

    /** Probabilidad de la réplica en las activas 1, 2 y 3: con [SkillUpgrade.replica] (25 %) y con [SkillUpgrade.replica2] (50 %, en total). */
    const val SHOT_REPLICA_CHANCE = 0.25
    const val SHOT_REPLICA_CHANCE_2 = 0.50

    /** Daño de la réplica en las activas 4 y 5: la mitad (en las 1, 2 y 3, todo: [replicaPower]). */
    const val REPLICA_POWER = 0.5

    /** Tamaño de la réplica: la mitad. */
    const val REPLICA_SIZE = 0.5

    /** Estallido: hasta dónde llega desde el enemigo golpeado (lados de pájaro, más el radio de golpe de cada enemigo). */
    const val BURST_RADIUS = 0.9

    /** Penetración: probabilidad de acertar tras el primer golpe (50 %) y con Penetración II (siempre). */
    const val PIERCE_CHANCE = 0.5
    const val PIERCE_CHANCE_2 = 1.0

    /** Bifurcación de las activas 1 y 2: lo que se abre cada mitad respecto a la dirección del tiro (45° a cada lado: 90° entre las dos). */
    const val SPLIT_ANGLE = 45 * kotlin.math.PI / 180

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
        if (hasShotTree(skill)) return shotTreeOf(skill)
        if (hasAreaTree(skill)) return areaTreeOf(skill)
        val aura = skill.range == SkillRange.defensive
        return SkillUpgrade.entries.filter {
            when (it) {
                SkillUpgrade.areaOfEffect -> !aura
                SkillUpgrade.coolingTouch -> aura
                SkillUpgrade.cooldown, SkillUpgrade.cooldown2, SkillUpgrade.damage, SkillUpgrade.damage2, SkillUpgrade.hitbox,
                SkillUpgrade.effect, SkillUpgrade.effect2 -> true
                SkillUpgrade.replica, SkillUpgrade.breaking -> skill.range == SkillRange.cone
                // Las de los otros árboles (shotTreeOf, areaTreeOf) y la retirada.
                else -> false
            }
        }
    }

    /** El árbol de una activa 1, 2 o 3, del centro hacia fuera; las que salen de Réplica dependen de su elemento. */
    private fun shotTreeOf(skill: PetSkillEntity): List<SkillUpgrade> = buildList {
        val long = skill.range == SkillRange.long
        val electric = skill.element == PetElement.electric
        add(SkillUpgrade.burst)
        if (long) {
            addAll(listOf(SkillUpgrade.longBounce, SkillUpgrade.projectileSpeed, SkillUpgrade.replica))
            addAll(listOf(SkillUpgrade.longBounce2, SkillUpgrade.fork, SkillUpgrade.replica2))
            if (electric) add(SkillUpgrade.lightningSpeed)
            addAll(listOf(SkillUpgrade.longBounce3, SkillUpgrade.fork2))
            if (electric) add(SkillUpgrade.lightningRam)
        } else {
            addAll(listOf(SkillUpgrade.bounce, SkillUpgrade.pierce, SkillUpgrade.replica))
            if (skill.range == SkillRange.short) addAll(listOf(SkillUpgrade.bounceFar, SkillUpgrade.precision))
            addAll(listOf(SkillUpgrade.pierce2, SkillUpgrade.split, SkillUpgrade.replica2))
            if (hasMist(skill)) add(SkillUpgrade.mist)
            if (electric) add(SkillUpgrade.staticCharge)
        }
    }

    /** El árbol de una activa 5, del centro hacia fuera. */
    private fun areaTreeOf(skill: PetSkillEntity): List<SkillUpgrade> = buildList {
        val runes = skill.element == PetElement.earth
        addAll(listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.cooldown, SkillUpgrade.mark))
        add(if (runes) SkillUpgrade.bigCircle else SkillUpgrade.replica)
        add(SkillUpgrade.cooldown2)
        if (runes) add(SkillUpgrade.petrification)
        if (hasMist(skill)) add(SkillUpgrade.mist)
    }

    /** Si [skill] tiene el árbol de las áreas (activas 5). */
    fun hasAreaTree(skill: PetSkillEntity): Boolean = skill.range == SkillRange.area

    /** La zona que deja la Réplica de [skill] para todo el combate; null si no deja ninguna. */
    fun zoneOf(skill: PetSkillEntity): ZoneKind? = if (!hasAreaTree(skill)) null else when (skill.element) {
        PetElement.blood -> ZoneKind.blood
        PetElement.light -> ZoneKind.light
        PetElement.electric -> ZoneKind.static
        PetElement.fire -> ZoneKind.heat
        PetElement.water, PetElement.air -> ZoneKind.mist
        // La oscuridad deja su Bruma oscura con otra mejora; la tierra no tiene Réplica.
        else -> null
    }

    /** Las mejoras de las que sale [upgrade] en [skill]: las de SkillUpgrade.parents, menos Réplica, que en las activas 5 sale del centro. */
    fun parentsOf(skill: PetSkillEntity, upgrade: SkillUpgrade): List<SkillUpgrade> =
        if (upgrade == SkillUpgrade.replica && hasAreaTree(skill)) listOf(SkillUpgrade.areaOfEffect) else upgrade.parents

    /** Activas 1 y 2 (las únicas de agua «de agua»: las demás son de hielo o nieve). */
    private val firstActives = setOf(SkillRange.basic, SkillRange.short)

    /** Si [skill] tiene el árbol de los proyectiles (activas 1, 2 y 3): Estallido en el centro y una mejora por rango. */
    fun hasShotTree(skill: PetSkillEntity): Boolean = isProjectile(skill)

    /** Rango (profundidad) de [upgrade] en el árbol de [skill]: en los proyectiles y en las áreas, Réplica va en el 1. */
    fun rankOf(skill: PetSkillEntity, upgrade: SkillUpgrade): Int = if (!hasShotTree(skill) && !hasAreaTree(skill)) upgrade.rank else when (upgrade) {
        SkillUpgrade.replica -> 1
        else -> upgrade.rank
    }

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
     * La mejora asignada (de [chosen]) que **bloquea** a [upgrade] en el árbol de [skill]: en las activas 1, 2 y 3 solo se
     * puede asignar una de cada rango. null si no la bloquea ninguna (o si ya está asignada).
     *
     * [inherited]: las que heredó, si nació de cría (PetEntity.inheritedFor). Dos mejoras no se bloquean si las ramas
     * por las que se llega a ellas se separan en dos nodos **heredados**: puede llevar esas ramas a la vez y seguir hacia
     * dentro en cada una, pero no abrir a su lado una nueva.
     */
    fun blockedBy(skill: PetSkillEntity, chosen: List<SkillUpgrade>, upgrade: SkillUpgrade, inherited: List<SkillUpgrade> = emptyList()): SkillUpgrade? {
        if (!hasShotTree(skill) || upgrade in chosen) return null
        val options = optionsFor(skill)
        /** El camino del centro a [u]. */
        fun pathTo(u: SkillUpgrade) = generateSequence(u) { parentsOf(skill, it).firstOrNull { p -> p in options } }.toList().asReversed()
        return chosen.firstOrNull { other ->
            other in options && rankOf(skill, other) == rankOf(skill, upgrade) &&
                pathTo(other).zip(pathTo(upgrade)).first { (a, b) -> a != b }.let { (a, b) -> a !in inherited || b !in inherited }
        }
    }

    /** Si con [chosen] ya asignadas se le puede asignar un punto a [upgrade]: le toca ([canUnlock]) y no la bloquea otra ([blockedBy], con las [inherited]). */
    fun canAssign(
        skill: PetSkillEntity, chosen: List<SkillUpgrade>, upgrade: SkillUpgrade, anyOrder: Boolean = false, inherited: List<SkillUpgrade> = emptyList(),
    ): Boolean = canUnlock(skill, chosen, upgrade, anyOrder) && blockedBy(skill, chosen, upgrade, inherited) == null

    /** Las de [wanted] que se pueden tener asignadas a la vez en [skill], por orden: si dos se bloquean, la primera. */
    fun assignable(skill: PetSkillEntity, wanted: List<SkillUpgrade>): List<SkillUpgrade> {
        val chosen = mutableListOf<SkillUpgrade>()
        while (true) chosen += wanted.firstOrNull { canAssign(skill, chosen, it) } ?: return chosen
    }

    /**
     * Si con [chosen] ya compradas se puede desbloquear [upgrade] de [skill]: es de su árbol, no la
     * tiene y tiene alguna de las anteriores de las que sale (con [anyOrder], en el modo de pruebas,
     * eso no hace falta).
     */
    fun canUnlock(skill: PetSkillEntity, chosen: List<SkillUpgrade>, upgrade: SkillUpgrade, anyOrder: Boolean = false): Boolean =
        upgrade in optionsFor(skill) && upgrade !in chosen &&
            (anyOrder || parentsOf(skill, upgrade).let { from -> from.isEmpty() || from.any { it in chosen } })

    /**
     * Si [upgrade] se puede quitar de [chosen] (las de [skill]) sin dejar colgada ninguna otra: cada una de las que
     * quedan sigue teniendo alguna de las que sale ([parentsOf]) (o es del centro). Así se recuperan
     * desde fuera hacia dentro, al revés de como se aprenden.
     */
    fun canRemove(skill: PetSkillEntity, chosen: List<SkillUpgrade>, upgrade: SkillUpgrade): Boolean {
        if (upgrade !in chosen) return false
        val rest = chosen - upgrade
        return rest.all { u -> parentsOf(skill, u).let { from -> from.isEmpty() || from.any { it in rest } } }
    }

    /** Las mejoras de [skill] a las que ya se les puede asignar un punto, con [chosen] asignadas ([canAssign]). */
    fun unlockable(skill: PetSkillEntity, chosen: List<SkillUpgrade>): List<SkillUpgrade> =
        optionsFor(skill).filter { canAssign(skill, chosen, it) }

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
        1 + (if (SkillUpgrade.areaOfEffect in upgrades) AREA_SIZE else 0.0) + (if (SkillUpgrade.hitbox in upgrades) HITBOX_SIZE else 0.0) +
            (if (SkillUpgrade.bigCircle in upgrades) BIG_CIRCLE_SIZE else 0.0)

    /** Factor de la recarga de [skill] con estas mejoras (menos de 1: recarga antes). En las activas 5, siempre 1: las suyas descuentan segundos al acertar ([hitRecharge]). */
    fun cooldownFactor(skill: PetSkillEntity?, upgrades: List<SkillUpgrade>): Double = 1 - when {
        skill != null && hasAreaTree(skill) -> 0.0
        SkillUpgrade.cooldown2 in upgrades -> COOLDOWN_2
        SkillUpgrade.cooldown in upgrades -> COOLDOWN_1
        else -> 0.0
    }

    /** Segundos de su recarga que recupera [skill], una activa 5, en cada lanzamiento que acierta. */
    fun hitRecharge(skill: PetSkillEntity, upgrades: List<SkillUpgrade>): Double = when {
        !hasAreaTree(skill) -> 0.0
        SkillUpgrade.cooldown2 in upgrades -> HIT_RECHARGE_2
        SkillUpgrade.cooldown in upgrades -> HIT_RECHARGE_1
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

    /** Si el proyectil estalla al golpear (Estallido). */
    fun bursts(upgrades: List<SkillUpgrade>): Boolean = SkillUpgrade.burst in upgrades

    /** Probabilidad de acertar de un proyectil que ya ha golpeado (Penetración o Bifurcación); 0: se acaba al golpear. */
    fun pierceChance(upgrades: List<SkillUpgrade>): Double = when {
        SkillUpgrade.pierce2 in upgrades -> PIERCE_CHANCE_2
        SkillUpgrade.pierce in upgrades || SkillUpgrade.split in upgrades -> PIERCE_CHANCE
        else -> 0.0
    }

    /** Si con estas mejoras el anillo aplica la pasiva 1 al chocar mientras se recarga. */
    fun coolingTouch(upgrades: List<SkillUpgrade>): Boolean = SkillUpgrade.coolingTouch in upgrades

    /** Probabilidad de réplica (o de segundo proyectil) de [skill] con estas mejoras. */
    fun replicaChance(skill: PetSkillEntity, upgrades: List<SkillUpgrade>): Double = when {
        SkillUpgrade.replica2 in upgrades -> SHOT_REPLICA_CHANCE_2
        SkillUpgrade.replica !in upgrades -> 0.0
        hasShotTree(skill) -> SHOT_REPLICA_CHANCE
        else -> REPLICA_CHANCE
    }

    /** Daño de la réplica de [skill] respecto al original: todo en las activas 1, 2 y 3; la mitad en las demás. */
    fun replicaPower(skill: PetSkillEntity): Double = if (hasShotTree(skill)) 1.0 else REPLICA_POWER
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
