package com.petbattle.features.combat.presentation

import com.petbattle.design_system.components.SkillInfo
import com.petbattle.design_system.components.SkillStat
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgradeTree
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.ParalyzeEffect
import com.petbattle.shared_features.pet_skills.domain.entities.SlowEffect
import com.petbattle.shared_features.pet_skills.domain.entities.DarkCloneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrostTouchSkill
import com.petbattle.shared_features.pet_skills.domain.entities.JudgmentSkill
import com.petbattle.shared_features.pet_skills.domain.entities.HeatLaserSkill
import com.petbattle.shared_features.pet_skills.domain.entities.IceNeedleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.MegasparkSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShotSpecial
import com.petbattle.shared_features.pet_skills.domain.entities.CharmSkill
import com.petbattle.shared_features.pet_skills.domain.entities.GaleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.NightmareSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SandSkill
import com.petbattle.shared_features.pet_skills.domain.entities.LingerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SparkBurstSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShrinkingRockSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrontConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.StormConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.InfinityWindSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PelletConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SolarBurstSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShadowTendrilsSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FangsConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BoomerangSkill
import com.petbattle.shared_features.pet_skills.domain.entities.TrailWaveSkill
import com.petbattle.shared_features.pet_skills.domain.entities.HelixSkill
import com.petbattle.shared_features.pet_skills.domain.entities.LightBeamSkill
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_skills.domain.entities.TornadoSkill
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import kotlin.math.round

/**
 * Los números clave de [skill] para una mascota con estos [stats] y estas [upgrades] (las de esa
 * habilidad): daño por golpe, enfriamiento, velocidad del proyectil y alcance. Solo los que tienen
 * sentido para la habilidad (una pasiva al chocar no tiene enfriamiento; solo los disparos tienen
 * velocidad). Ver docs/habilidades.md.
 */
fun duelSkillStats(skill: PetSkillEntity, stats: PetCombatStats, upgrades: List<SkillUpgrade> = emptyList()): List<SkillStat> {
    val damageRatio = if (stats.maxDamage <= 0.0) 1.0 else (stats.damage / stats.maxDamage).coerceIn(0.0, 1.0)
    val hit = DuelBalance.HIT_DAMAGE * damageRatio
    val speed = if (stats.maxAttacksPerSecond <= 0.0) 0.0 else stats.attacksPerSecond / stats.maxAttacksPerSecond
    val range = skill.range
    val projectile = SkillUpgradeTree.upgradable(skill)

    // Golpes que hace cada impacto (null: no hace daño).
    val hits: Double? = when (skill.special) {
        is PurgatorySkill -> DuelBalance.PURGATORY_DAMAGE_FACTOR
        is ChainLightningSkill -> DuelBalance.CHAIN_BOLT_DAMAGE_FACTOR
        is MeteorShowerSkill -> DuelBalance.METEOR_DAMAGE_FACTOR
        is DarkCloneSkill -> DuelBalance.CLONE_DAMAGE_FACTOR
        JudgmentSkill -> DuelBalance.AREA_DAMAGE_FACTOR
        is TornadoSkill, is PrismSkill -> null
        is FrostTouchSkill, is VampirismSkill -> 1.0
        else -> when (range) {
            SkillRange.defensive -> DuelBalance.AURA_DAMAGE_FACTOR
            SkillRange.cone -> DuelBalance.CONE_DAMAGE_FACTOR
            SkillRange.area -> DuelBalance.AREA_DAMAGE_FACTOR
            else -> 1.0
        }
    }
    // El fuego y la sangre reparten el daño en ticks.
    val ticks = skill.element == PetElement.fire || skill.element == PetElement.blood
    val dotSeconds = DuelBalance.DOT_TICK_SECONDS * DuelBalance.DOT_BASE_TICKS

    return buildList {
        // La Perdigonada: el daño de cada perdigonada (no el del cono entero).
        val pellets = skill.special as? PelletConeSkill
        if (pellets != null) add(SkillStat("Daño por perdigonada", (hit * pellets.pelletDamage).fmt()))
        else add(SkillStat("Daño", hits?.let { (hit * it).fmt() + if (ticks) " en ${dotSeconds.fmt()} s" else "" } ?: "—"))
        when {
            skill.special is VampirismSkill -> add(SkillStat("Enfriamiento", "sin"))
            range != SkillRange.touch && speed > 0.0 ->
                add(SkillStat("Enfriamiento", (DuelBalance.cooldownFor(range) / speed).fmt() + " s"))
        }
        if (projectile) add(SkillStat("Velocidad", "${(SkillUpgradeTree.speedFactor(upgrades) * 100).toInt()} %"))
        val reach = when {
            skill.special != null && skill.special !is ShotSpecial -> null
            range == SkillRange.short -> "corto"
            range == SkillRange.basic -> "medio"
            range == SkillRange.long -> "largo"
            range == SkillRange.cone -> "cono"
            range == SkillRange.area -> "zona"
            range == SkillRange.touch || range == SkillRange.defensive -> "contacto"
            else -> null
        }
        reach?.let { add(SkillStat("Rango", it)) }
    }
}

/** Lo que enseña el libro de habilidades de [skill]: descripción técnica, números clave y texto de su mejora de aura. */
fun duelSkillInfo(skill: PetSkillEntity, stats: PetCombatStats, upgrades: List<SkillUpgrade> = emptyList()): SkillInfo =
    SkillInfo(duelSkillDescription(skill), duelSkillStats(skill, stats, upgrades), coolingTouchText(skill.element))

/** Con un decimal (sin él si es entero) y coma decimal. */
private fun Double.fmt(): String {
    val r = round(this * 10) / 10
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString().replace('.', ',')
}


/**
 * Cómo se lanza un cono: la canalización (solo si la tiene; el de fuego no) y el cono, que avanza
 * desde el lanzador, con su largo y su abertura.
 */
private fun coneText(element: PetElement, lengthFactor: Double = 1.0, warnSeconds: Double = 0.0): String {
    val channel = DuelBalance.coneChannelSeconds(element, warnSeconds)
    val cone = "un cono de ${(DuelBalance.CONE_LENGTH_FRACTION * lengthFactor).fmt()} cuerpos y " +
        "${round(degrees(DuelBalance.CONE_HALF_ANGLE * 2)).toInt()}° que avanza desde el lanzador."
    return if (channel > 0.0) "${channelText(channel)} y lanza $cone" else "Lanza $cone"
}

/** "Canaliza durante [seconds] segundos" (en singular si es 1). */
private fun channelText(seconds: Double): String =
    "Canaliza durante ${seconds.fmt()} ${if (seconds == 1.0) "segundo" else "segundos"}"

/** Zona de golpe de un proyectil de corto alcance, si no es la normal. */
private fun hitSizeText(hitSize: Double): String = if (hitSize == 1.0) "" else " Zona de golpe: ${pct(hitSize)} de lo normal."

/**
 * Descripción técnica de [skill] en el duelo, con los números de DuelBalance y de su lógica
 * propia: primero cómo se lanza o se activa y luego el efecto de su elemento. El daño, el
 * enfriamiento, la velocidad y el rango van aparte ([duelSkillStats]). Registro técnico, sin
 * coloquialismos y sin decir lo que la habilidad no hace (salvo que no sea evidente). Ver
 * docs/habilidades.md.
 */
fun duelSkillDescription(skill: PetSkillEntity): String {
    val element = skill.element ?: return skill.description
    val name = elementName(element)
    // La Lanza de luz explica su absorción (la del láser) en su texto: no se repite.
    val effect = elementEffectText(element, projectile = SkillUpgradeTree.upgradable(skill) && skill.special !is LightBeamSkill)
    val how: String = when (val special = skill.special) {
        is PurgatorySkill ->
            "Crea una llama que rebota por la arena al ${pct(special.speedFactor)} de la velocidad del lanzador. Las llamas se acumulan sin límite. " +
                "Al tocar al enemigo, aplica una quemadura del ${pct(DuelBalance.PURGATORY_DAMAGE_FACTOR)} del daño (como máximo cada ${special.hitCooldown.fmt()} s)."
        is ChainLightningSkill ->
            "Orbe que rebota ${special.bounces} veces en los bordes. Cada rebote deja un nodo y activa durante ${special.lineSeconds.fmt()} s " +
                "una cadena de rayos entre el lanzador y los nodos. El orbe y los rayos golpean y paralizan ${special.stunSeconds.fmt()} s."
        is FrostTouchSkill ->
            "${special.bolts} virotes de hielo orbitan alrededor del lanzador; el que toca al enemigo lo golpea y se consume. " +
                "Al lanzar la habilidad, salen hacia el punto elegido. Cada virote se regenera tras el enfriamiento."
        is MeteorShowerSkill ->
            "Durante ${special.seconds.fmt()} s cae un meteorito cada ${special.everySeconds.fmt()} s en un punto aleatorio " +
                "(radio ${DuelBalance.METEOR_BLAST_FRACTION.fmt()} cuerpos)."
        is TornadoSkill ->
            "Tornado en el punto elegido durante ${special.seconds.fmt()} s: atrae hacia su centro a los enemigos a menos de " +
                "${special.radiusFraction.fmt()} cuerpos."
        is VampirismSkill ->
            "${special.bolts} virotes de sangre orbitan alrededor del lanzador; al lanzar la habilidad, salen hacia el punto elegido. " +
                "Mientras el enemigo permanezca a menos de ${special.rangeFraction.fmt()} cuerpos, el robo de vida no se agota " +
                "(+${DuelBalance.VAMPIRISM_RANGE_PER_HIT.fmt()} cuerpos por cada virote lanzado que acierta)."
        is DarkCloneSkill ->
            "Crea una copia que rebota por la arena hasta tocar al enemigo: lo golpea, le roba ${special.confidenceSteal.fmt()} de " +
                "confianza (que pasa al lanzador) y añade ${DuelBalance.DARK_SILENCE_SECONDS.fmt()} s a sus recargas en curso. Las copias se acumulan sin límite."
        is HeatLaserSkill ->
            "Proyectil. Al chocar con el borde de la pantalla, el suelo arde durante ${special.zoneSeconds.fmt()} s " +
                "(radio ${special.radiusFraction.fmt()} cuerpos) y aplica un golpe de fuego al enemigo que lo toque, como máximo cada ${special.hitCooldown.fmt()} s."
        is IceNeedleSkill ->
            "Proyectil. Al impactar, se divide en ${special.shards} esquirlas desviadas " +
                "±${round(degrees(special.spreadRadians)).toInt()}° que quedan clavadas en el borde durante ${special.stuckSeconds.fmt()} s. " +
                "Cada esquirla enfría al enemigo que la toca, sin causar daño, y se consume."
        is LightBeamSkill ->
            "1. Láser (${special.aimSeconds.fmt()} s, sin daño): el lanzador queda inmóvil mientras un láser lo une al borde de la pantalla siguiendo al enemigo. " +
                "Cada ataque enemigo que lo cruza puede ser absorbido (probabilidad: el extra de luz). " +
                "2. Rayo arcoíris: sale en la última dirección del láser hasta abandonar la pantalla. Golpea con toda su estela " +
                "(${DuelBalance.LIGHT_BEAM_TRAIL_BIRDS.fmt()} cuerpos de largo), una vez a cada enemigo, y absorbe igual que el láser. Cada ataque absorbido potencia el rayo: " +
                "+${pct(DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION)} del daño absorbido y ${DuelBalance.LIGHT_ABSORB_SIZE_FACTOR.fmt()} veces su anchura."
        is CharmSkill ->
            "Proyectil. Al impactar, roba vida y hechiza al enemigo durante ${special.seconds.fmt()} s: vuela hacia el lanzador a su velocidad. " +
                "Al terminar, sale despedido en una dirección aleatoria que lo aleja. El hechizo se rompe si choca con el lanzador."
        is GaleSkill ->
            "Un remolino nace junto al lanzador, crece durante ${special.chargeSeconds.fmt()} s (de ${special.startSize.fmt()} a " +
                "${special.maxSize.fmt()} veces su tamaño) y sale hacia el enemigo. Mientras crece y mientras vuela, " +
                "atrae al enemigo cercano hacia su centro; solo golpea en vuelo."
        // Corto alcance (activas de nivel 2) con movimiento propio.
        is HelixSkill ->
            "Dos proyectiles avanzan trenzados hacia la posición del enemigo (se separan hasta ${special.amplitude.fmt()} cuerpos " +
                "y se cruzan a mitad de camino y al final). Cada uno golpea por separado. Zona de golpe: ${pct(special.hitSize)} de lo normal."
        is SparkBurstSkill ->
            "Proyectil. Si llega al final de su alcance sin impactar, estalla en rayos que golpean a los enemigos a menos de " +
                "${special.burstRadius.fmt()} cuerpos." + hitSizeText(special.hitSize)
        is LingerSkill ->
            "Proyectil. Al final de su alcance se detiene ${special.lingerSeconds.fmt()} s, golpeando al contacto, y colapsa: " +
                "golpea a los enemigos dentro de ${special.collapseSize.fmt()} veces su zona de golpe." + hitSizeText(special.hitSize)
        is BoomerangSkill ->
            "Avanza hasta el final de su alcance describiendo una curva y regresa al lanzador curvándose hacia el lado contrario. " +
                "Si impacta a la ida, regresa sin golpear; si no, puede golpear a la vuelta. Sale a ${special.startSize.fmt()} veces su tamaño, " +
                "alcanza ${special.peakSize.fmt()} veces al final del recorrido y encoge al regresar." + hitSizeText(special.hitSize)
        is ShrinkingRockSkill ->
            "Proyectil que sale ${special.startSize.fmt()} veces más grande (dibujo y zona de golpe) y encoge hasta su tamaño normal " +
                "al final de su alcance: es más eficaz a corta distancia." + hitSizeText(special.hitSize)
        is TrailWaveSkill ->
            "Proyectil ondulante que deja una estela de ${special.trailBirds.fmt()} cuerpos que también golpea (una vez a cada enemigo). " +
                "Al final de su alcance se detiene y desaparece cuando la estela lo alcanza." + hitSizeText(special.hitSize)
        // Conos (activas de nivel 4): cada uno golpea a su manera.
        is FrontConeSkill -> coneText(element, special.lengthFactor) + (
            if (special.frostBurstAt != null) {
                " Una ventisca lo recorre en ${special.frontSeconds.fmt()} s y golpea por igual en todo el cono. " +
                    "A los ${special.frostBurstAt.fmt()} s del lanzamiento, el frío estalla en todo el cono: enfría a los enemigos que estén dentro " +
                    "y congela ${DuelBalance.POLAR_FREEZE_SECONDS.fmt()} s a los que ya estuvieran enfriados, que pierden el enfriado."
            } else {
                " Un frente de llamas lo recorre en ${special.frontSeconds.fmt()} s y golpea a los enemigos que alcanza."
            })
        is StormConeSkill -> coneText(element, special.lengthFactor) +
            " Los rayos lo recorren en ${special.travelSeconds.fmt()} s y golpean una vez a cada enemigo alcanzado."
        is InfinityWindSkill ->
            "Una ráfaga recorre en ${special.seconds.fmt()} s un infinito centrado en el lanzador (dos lóbulos de " +
                "${(DuelBalance.CONE_LENGTH_FRACTION * special.lobeFraction).fmt()} cuerpos; primero el delantero y después el trasero), " +
                "y el lanzador sale despedido hacia atrás. Golpea una vez al enemigo alcanzado y lo arrastra ${special.pushBirds.fmt()} cuerpos en el sentido del flujo."
        is PelletConeSkill ->
            "${channelText(DuelBalance.coneChannelSeconds(element))} y dispara ${special.volleys} perdigonadas, una cada ${special.interval.fmt()} s, " +
                "que avanzan como proyectiles. Cada una se dirige al enemigo sin salir del cono de la anterior, de modo que un enemigo " +
                "que se aleja deprisa puede esquivarlas. Cada impacto inflige el ${pct(special.pelletDamage)} de un golpe y otorga " +
                "1/${special.volleys} de la resistencia de un golpe de tierra."
        is SolarBurstSkill -> coneText(element, special.lengthFactor, special.warnSeconds) +
            " Unas líneas de luz lo marcan durante ${special.warnSeconds.fmt()} s; después, una onda lo recorre en ${special.waveSeconds.fmt()} s y golpea a los enemigos que alcanza."
        is ShadowTendrilsSkill -> coneText(element) +
            " De él brotan ${special.tendrils} zarcillos sinuosos en direcciones aleatorias (hasta el ${pct(special.reach)} del largo del cono), " +
            "que golpean a los enemigos que tocan. Cada golpe de oscuridad acumulado en el enemigo amplía la abertura " +
            "${round(degrees(DuelBalance.TENDRIL_ANGLE_PER_DARK_HIT)).toInt()}° (hasta ${DuelBalance.TENDRIL_MAX_DARK_HITS} golpes) y añade zarcillos."
        is FangsConeSkill -> coneText(element, special.lengthFactor) +
            " Tres garras espectrales se cierran sobre el cono a los ${special.snapSeconds.fmt()} s: el zarpazo golpea a los enemigos que estén dentro. " +
            "Si el enemigo ya sufre robo de vida, el acierto aumenta la curación y el daño restante se inflige y se cura de inmediato, en lugar de aplicar un robo nuevo."
        is SandSkill ->
            "Proyectil que otorga resistencia al impactar. Se abre al avanzar: en " +
                "${special.spreadBirds.fmt()} cuerpos, su zona de golpe crece hasta el ${pct(special.maxSize)} y su daño baja hasta el ${pct(special.minDamage)}."
        NightmareSkill ->
            "Proyectil. Tras impactar, regresa en línea recta hacia la posición que ocupaba el lanzador en ese momento y continúa " +
                "hasta salir de la pantalla, sin golpear. Si el lanzador lo atrapa, su siguiente ataque es crítico: +1 % de daño " +
                "por cada 1 % de confianza que le falte al enemigo (el crítico se consume aunque el ataque falle)."
        MegasparkSkill ->
            "Rayo que parte del borde de la pantalla, alineado con el objetivo, y viaja hasta el lanzador " +
                "${DuelBalance.MEGASPARK_SPEED_FACTOR.fmt()} veces más rápido que un proyectil. Golpea al enemigo que toque " +
                "cualquier punto del rayo. El enfriamiento empieza al golpear o al llegar al lanzador. " +
                "Cada rebote se produce en el lanzador: el rayo sale hacia el enemigo y, si quedan rebotes, vuelve desde el borde."
        is PrismSkill ->
            "Prisma alrededor del lanzador durante ${special.seconds.fmt()} s: devuelve al enemigo hasta ${special.reflections} proyectiles normales."
        JudgmentSkill -> "${areaText()} Además, elimina los ataques enemigos dentro del círculo."
        else -> when (skill.range) {
            SkillRange.touch -> "Al chocar con el enemigo: golpe de $name."
            SkillRange.defensive -> ringText(element, name)
            SkillRange.short -> "Proyectil de corto alcance (${DuelBalance.SHORT_RANGE_FRACTION.fmt()} cuerpos)."
            SkillRange.cone -> coneText(element) + " Golpea una vez a cada enemigo dentro."
            SkillRange.area -> areaText(element)
            else -> "Proyectil."
        }
    }
    // El aire, al disparar un proyectil, empuja hacia atrás a quien dispara.
    val recoil = if (element == PetElement.air && SkillUpgradeTree.upgradable(skill)) " Retroceso al disparar." else ""
    return when (skill.special) {
        is TornadoSkill, is PrismSkill, is DarkCloneSkill -> how
        else -> "$how$recoil\n$effect"
    }
}

/**
 * Lo que añade la mejora de un aura ([SkillUpgrade.coolingTouch]) del elemento [element]: el
 * efecto de la pasiva de nivel 1 de ese elemento, resumido.
 */
fun coolingTouchText(element: PetElement?): String = "En enfriamiento, al chocar: " + when (element) {
    PetElement.fire -> "quemadura"
    PetElement.water -> "enfriado (−${pct(1 - WATER_SLOW)} vuelo y ataque)"
    PetElement.air -> "golpe, +${pct(DuelBalance.AIR_FLIGHT_PER_HIT)} vuelo"
    PetElement.electric -> "parálisis ${PARALYSIS.fmt()} s, +${pct(DuelBalance.ELECTRIC_ATTACK_PER_HIT)} vel. ataque"
    PetElement.earth -> "golpe, +${pct(DuelBalance.RESISTANCE_PER_EARTH_HIT)} resistencia"
    PetElement.light -> "golpe, +confianza"
    PetElement.darkness -> "−${CONFIDENCE_LOSS.fmt()} confianza, +${DuelBalance.DARK_SILENCE_SECONDS.fmt()} s recargas"
    PetElement.blood -> "robo de vida"
    null -> "nada"
}

private fun areaText(element: PetElement? = null): String {
    val delay = DuelBalance.areaDelaySeconds(element)
    val first = "Golpe en el punto elegido (radio ${DuelBalance.AREA_RADIUS_FRACTION.fmt()} cuerpos) que impacta " +
        if (delay == 0.0) "al instante." else "a los ${delay.fmt()} s."
    val second = DuelBalance.areaSecondHitSeconds(element) ?: return first
    return when (element) {
        PetElement.water -> "$first Segundo golpe igual a los ${second.fmt()} s. Congela ${DuelBalance.POLAR_FREEZE_SECONDS.fmt()} s a quien ya estuviera enfriado."
        else -> "$first Réplica a los ${second.fmt()} s: radio × ${DuelBalance.areaSecondHitRadius(element).fmt()}, daño × ${DuelBalance.areaSecondHitDamage(element).fmt()}."
    }
}

/** El anillo (pasiva de nivel 2): qué hace al tocar al enemigo y al tocar un ataque. */
private fun ringText(element: PetElement, name: String): String {
    val onAttack = when (element) {
        PetElement.earth -> "lo bloquea."
        PetElement.fire ->
            "estalla en ese punto y aplica un golpe de fuego a los enemigos a menos de ${DuelBalance.TORCH_BURST_RADIUS_FRACTION.fmt()} cuerpos; el ataque continúa."
        PetElement.air ->
            "el lanzador sale despedido en dirección opuesta a ×${DuelBalance.ZEPHYR_LAUNCH_FACTOR.fmt()} su velocidad " +
                "(±${round(degrees(DuelBalance.ZEPHYR_LAUNCH_SPREAD)).toInt()}°)."
        PetElement.water -> "si es un proyectil, lo congela ${DuelBalance.CHILL_FREEZE_SECONDS.fmt()} s."
        PetElement.electric -> "devuelve un rayo hacia su origen (±${round(degrees(DuelBalance.STATIC_RAY_SPREAD)).toInt()}°)."
        PetElement.light ->
            "si la confianza supera el máximo, lo absorbe, cura su daño y la confianza vuelve al máximo; " +
                "si no, aumenta la confianza como un acierto de luz."
        PetElement.darkness ->
            "estalla hasta ×${DuelBalance.VEIL_BURST_RADIUS_FACTOR.fmt()} su radio y aplica un golpe de oscuridad a los enemigos alcanzados. " +
                "Al reactivarse, su radio aumenta ${DuelBalance.VEIL_GROWTH_PER_CATCH.fmt()} cuerpos (máx. +${DuelBalance.VEIL_MAX_GROWTH.fmt()})."
        PetElement.blood ->
            "lo atrapa: el lanzador recibe el ${pct(1 - DuelBalance.BIND_REFLECT_FRACTION)} de su daño y el ${pct(DuelBalance.BIND_REFLECT_FRACTION)} se devuelve a quien lo lanzó."
    }
    // Círculo polar: al enemigo que ya estaba enfriado, además lo congela.
    val freeze = if (element == PetElement.water) {
        " Si ya estaba enfriado, lo congela ${DuelBalance.POLAR_FREEZE_SECONDS.fmt()} s: queda inmóvil, sin atacar, y pierde el enfriado."
    } else ""
    return "Anillo de $name alrededor del lanzador (radio ${DuelBalance.AURA_RADIUS_FRACTION.fmt()} cuerpos).\n" +
        "Al tocar al enemigo: golpe de $name.$freeze\nAl tocar un ataque: $onAttack\n" +
        "Tras activarse, se desactiva durante el enfriamiento."
}

/** El efecto de un golpe de [element] (lo mismo en todas las habilidades de ese elemento). */
private fun elementEffectText(element: PetElement, projectile: Boolean): String {
    val tick = DuelBalance.DOT_TICK_SECONDS.toString().replace('.', ',')
    val dot = (DuelBalance.DOT_TICK_SECONDS * DuelBalance.DOT_BASE_TICKS).fmt()
    val perTick = pct(1.0 / DuelBalance.DOT_BASE_TICKS)
    return when (element) {
        PetElement.fire ->
            "Quemadura: el daño se inflige en $dot s (+$tick s y +$perTick de daño por cada acierto de fuego anterior). " +
                "Si el objetivo ya arde, el daño restante y el nuevo se infligen de inmediato."
        PetElement.water ->
            "Enfriado: −${pct(1 - WATER_SLOW)} de velocidad de vuelo y de ataque, que se disipa en $dot s. Acumulable hasta −${pct(DuelBalance.WATER_MAX_SLOW)}."
        PetElement.air ->
            "Por acierto: +${pct(DuelBalance.AIR_FLIGHT_PER_HIT)} de velocidad de vuelo y de los proyectiles de aire (máx. +${pct(DuelBalance.AIR_FLIGHT_MAX)})."
        PetElement.electric ->
            "Parálisis ${PARALYSIS.fmt()} s. Por acierto: +${pct(DuelBalance.ELECTRIC_ATTACK_PER_HIT)} de velocidad de ataque (máx. +${pct(DuelBalance.ELECTRIC_ATTACK_MAX)})."
        PetElement.earth ->
            "Por acierto: +${pct(DuelBalance.RESISTANCE_PER_EARTH_HIT)} de resistencia (máx. ${pct(DuelBalance.MAX_RESISTANCE)})."
        PetElement.light ->
            "Cada acierto de luz aumenta la confianza: +${DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN.fmt()} la primera vez, después " +
                "+${(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP).fmt()}, " +
                "+${(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + 2 * DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP).fmt()}… " +
                "Lo que supere el máximo es el extra de luz: el siguiente golpe de luz inflige ese porcentaje de daño adicional " +
                "(crítico) y la confianza vuelve al máximo." +
                if (projectile) " Los proyectiles de luz pueden absorber el ataque enemigo que tocan (probabilidad: el extra de luz, que se consume): " +
                    "su golpe suma el ${pct(DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION)} del daño absorbido y es ${DuelBalance.LIGHT_ABSORB_SIZE_FACTOR.fmt()} veces más ancho." else ""
        PetElement.darkness ->
            "−${CONFIDENCE_LOSS.fmt()} de confianza (probabilidad de acierto; máx. −${pct(1 - DuelBalance.MIN_CONFIDENCE_FRACTION)}). " +
                "+${DuelBalance.DARK_SILENCE_SECONDS.fmt()} s a sus recargas en curso."
        PetElement.blood ->
            "Robo de vida: el daño se inflige en $dot s y el lanzador se cura el ${pct(DuelBalance.BLOOD_HEAL_FRACTION)} " +
                "(+${pct(DuelBalance.BLOOD_HEAL_PER_HIT)} por cada acierto de sangre anterior, hasta el ${pct(DuelBalance.BLOOD_HEAL_MAX)})."
    }
}

private fun elementName(element: PetElement) = when (element) {
    PetElement.fire -> "fuego"
    PetElement.water -> "agua"
    PetElement.air -> "viento"
    PetElement.electric -> "electricidad"
    PetElement.earth -> "tierra"
    PetElement.light -> "luz"
    PetElement.darkness -> "oscuridad"
    PetElement.blood -> "sangre"
}

/** Los valores de los efectos básicos (los de las básicas del catálogo). */
private val WATER_SLOW = (PetSkillsCatalog.waterSlow.effect as? SlowEffect)?.speedFactor ?: 1.0
private val PARALYSIS = (PetSkillsCatalog.electricBolt.effect as? ParalyzeEffect)?.seconds ?: 0.0
private val CONFIDENCE_LOSS = (PetSkillsCatalog.darkShade.effect as? ConfidenceLossEffect)?.points ?: 0.0

/** [f] como porcentaje entero ("30 %"). */
private fun pct(f: Double) = "${round(f * 100).toInt()} %"

/** Radianes a grados (en común no hay Math.toDegrees). */
private fun degrees(radians: Double) = radians * 180.0 / kotlin.math.PI
