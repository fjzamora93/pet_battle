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
        add(SkillStat("Daño", hits?.let { (hit * it).fmt() + if (ticks) " en ${dotSeconds.fmt()} s" else "" } ?: "—"))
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


/** Cómo se lanza un cono: te paras (el de aire no) y sale delante, avanzando solo, con su largo y su abertura. */
private fun coneText(element: PetElement, lengthFactor: Double = 1.0): String =
    (if (element == PetElement.air) "Sin detenerte, lanzas" else "Te detienes ${DuelBalance.CONE_SECONDS.fmt()} s y lanzas") +
        " un cono que avanza delante de ti (${(DuelBalance.CONE_LENGTH_FRACTION * lengthFactor).fmt()} cuerpos, " +
        "${round(degrees(DuelBalance.CONE_HALF_ANGLE * 2)).toInt()}°)."

/** Zona de golpe de un proyectil de corto alcance, si no es la normal. */
private fun hitSizeText(hitSize: Double): String = if (hitSize == 1.0) "" else " Zona de golpe: ${pct(hitSize)} de lo normal."

/**
 * Descripción técnica de [skill] en el duelo, con los números de DuelBalance y de su lógica
 * propia: primero cómo se lanza o se activa y luego el efecto de su elemento. El daño, el
 * enfriamiento, la velocidad y el rango van aparte ([duelSkillStats]). Ver docs/habilidades.md.
 */
fun duelSkillDescription(skill: PetSkillEntity): String {
    val element = skill.element ?: return skill.description
    val name = elementName(element)
    // La Lanza de luz explica su absorción (la del láser) en su texto: no se repite.
    val effect = elementEffectText(element, projectile = SkillUpgradeTree.upgradable(skill) && skill.special !is LightBeamSkill)
    val how: String = when (val special = skill.special) {
        is PurgatorySkill ->
            "Crea una llama que rebota por la arena al ${pct(special.speedFactor)} de tu velocidad. Sin límite de llamas. " +
                "Al tocar al enemigo: quemadura del ${pct(DuelBalance.PURGATORY_DAMAGE_FACTOR)} del daño (como mucho cada ${special.hitCooldown.fmt()} s)."
        is ChainLightningSkill ->
            "Orbe que rebota ${special.bounces} veces en los bordes. Cada rebote deja un nodo y enciende ${special.lineSeconds.fmt()} s " +
                "una cadena de rayos (tú → nodos). Orbe y rayos golpean y paralizan ${special.stunSeconds.fmt()} s."
        is FrostTouchSkill ->
            "${special.bolts} virotes de hielo orbitan a tu alrededor; el que toca al enemigo lo golpea y se gasta. " +
                "Al lanzarla, salen disparados al punto elegido. Cada virote reaparece tras el enfriamiento."
        is MeteorShowerSkill ->
            "Durante ${special.seconds.fmt()} s cae un meteorito cada ${special.everySeconds.fmt()} s en un punto al azar " +
                "(radio ${DuelBalance.METEOR_BLAST_FRACTION.fmt()} cuerpos)."
        is TornadoSkill ->
            "Tornado en el punto elegido durante ${special.seconds.fmt()} s: atrae a su centro a los enemigos a menos de " +
                "${special.radiusFraction.fmt()} cuerpos. No hace daño."
        is VampirismSkill ->
            "${special.bolts} virotes de sangre orbitan a tu alrededor; al lanzarla, salen disparados al punto elegido. " +
                "Mientras el enemigo siga a menos de ${special.rangeFraction.fmt()} cuerpos, el robo de vida no se agota " +
                "(+${DuelBalance.VAMPIRISM_RANGE_PER_HIT.fmt()} cuerpos por virote lanzado que acierta)."
        is DarkCloneSkill ->
            "Crea una copia que rebota por la arena hasta tocar al enemigo: lo golpea, le roba ${special.confidenceSteal.fmt()} de " +
                "confianza (se suma a la tuya) y añade ${DuelBalance.DARK_SILENCE_SECONDS.fmt()} s a sus recargas en curso. Sin límite de copias."
        is HeatLaserSkill ->
            "Proyectil. Al chocar con el borde de la pantalla, el suelo arde ${special.zoneSeconds.fmt()} s " +
                "(radio ${special.radiusFraction.fmt()} cuerpos): golpe de fuego al enemigo que lo toque, como mucho cada ${special.hitCooldown.fmt()} s."
        is IceNeedleSkill ->
            "Proyectil. Al golpear, se parte en ${special.shards} esquirlas que salen desviadas " +
                "±${round(degrees(special.spreadRadians)).toInt()}° y se quedan clavadas en el borde ${special.stuckSeconds.fmt()} s. " +
                "Una esquirla no hace daño: aplica enfriado al enemigo que la toque y se gasta."
        is LightBeamSkill ->
            "1. Láser (${special.aimSeconds.fmt()} s): te quedas quieto y un láser va de ti al borde, persiguiendo al enemigo. " +
                "No hace daño. Cada ataque enemigo que lo cruza puede ser absorbido (probabilidad: tu extra de luz). " +
                "2. Rayo arcoíris: sale por la última línea del láser hasta salir de la pantalla. Golpea con toda su estela " +
                "(${DuelBalance.LIGHT_BEAM_TRAIL_BIRDS.fmt()} pájaros de largo), una vez a cada enemigo que la toque, y también absorbe con toda ella, como el láser. Lo absorbido carga el rayo: " +
                "+${pct(DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION)} del daño absorbido y ${DuelBalance.LIGHT_ABSORB_SIZE_FACTOR.fmt()} veces más ancho."
        is CharmSkill ->
            "Proyectil. Al golpear, roba vida y hechiza al enemigo ${special.seconds.fmt()} s: vuela hacia ti a su velocidad. " +
                "Al acabarse, sale volando en una dirección al azar que lo aleja de ti. El hechizo se rompe al chocar contigo."
        is GaleSkill ->
            "Nace un remolino donde estás que crece ${special.chargeSeconds.fmt()} s (de ${special.startSize.fmt()} a " +
                "${special.maxSize.fmt()} veces su tamaño) y sale hacia donde esté el enemigo. Mientras crece y mientras vuela, " +
                "atrae al enemigo cercano hacia su centro. Mientras crece no golpea."
        // Corto alcance (activas de nivel 2) con movimiento propio.
        is HelixSkill ->
            "Dos proyectiles que van hacia donde estaba el enemigo trenzándose (se separan hasta ${special.amplitude.fmt()} cuerpos " +
                "y se cruzan a medio camino y al final). Cada uno golpea por su cuenta. Zona de golpe: ${pct(special.hitSize)} de lo normal."
        is SparkBurstSkill ->
            "Proyectil. Si llega al final de su alcance sin golpear, estalla en rayos: golpea a los enemigos a menos de " +
                "${special.burstRadius.fmt()} cuerpos." + hitSizeText(special.hitSize)
        is LingerSkill ->
            "Proyectil. Al final de su alcance se queda ${special.lingerSeconds.fmt()} s (sigue golpeando a quien lo toque) y colapsa: " +
                "golpea a quien esté a ${special.collapseSize.fmt()} veces su zona de golpe." + hitSizeText(special.hitSize)
        is BoomerangSkill ->
            "Bumerán: va hasta el final de su alcance curvándose y vuelve a ti curvándose hacia el otro lado. Si golpea a la ida, " +
                "vuelve sin golpear; si no, a la vuelta puede golpear. Sale a ${special.startSize.fmt()} veces su tamaño, crece hasta " +
                "${special.peakSize.fmt()} veces al final del alcance y a la vuelta encoge otra vez." + hitSizeText(special.hitSize)
        is ShrinkingRockSkill ->
            "Proyectil que sale ${special.startSize.fmt()} veces más grande (dibujo y zona de golpe) y encoge hasta su tamaño normal " +
                "al final de su alcance: pega mejor de cerca." + hitSizeText(special.hitSize)
        is TrailWaveSkill ->
            "Proyectil que ondula y deja una estela de ${special.trailBirds.fmt()} cuerpos que también golpea (una vez a cada enemigo). " +
                "Al final de su alcance se para y la estela lo alcanza; cuando llega la cola, se acaba." + hitSizeText(special.hitSize)
        // Conos (activas de nivel 4): cada uno golpea a su manera.
        is FrontConeSkill -> coneText(element, special.lengthFactor) + (
            if (special.frostBurstAt != null) {
                " Una ventisca avanza en ${special.frontSeconds.fmt()} s hasta el final y golpea a quien pilla al pasar, igual en todo el cono. " +
                    "A los ${special.frostBurstAt.fmt()} s de lanzarla estalla el frío en todo el cono: sin daño, enfría a quien esté dentro " +
                    "y, si ya estaba enfriado, lo congela ${DuelBalance.POLAR_FREEZE_SECONDS.fmt()} s (y pierde el enfriado)."
            } else {
                " Un frente de llamas recorre el cono en ${special.frontSeconds.fmt()} s y golpea a quien pilla al pasar."
            })
        is StormConeSkill -> coneText(element, special.lengthFactor) + " Los rayos avanzan restallando ${special.travelSeconds.fmt()} s hasta el final y golpean una vez a quien alcancen."
        is InfinityWindSkill ->
            "Sin detenerte, sueltas una ráfaga que recorre un infinito donde estás (dos lóbulos de ${(DuelBalance.CONE_LENGTH_FRACTION * special.lobeFraction).fmt()} cuerpos, " +
                "primero el de delante y luego el de detrás, en ${special.seconds.fmt()} s) y sales despedido hacia atrás. Golpea una vez " +
                "al enemigo que alcanza y lo arrastra ${special.pushBirds.fmt()} cuerpos en el sentido del flujo."
        is PelletConeSkill -> "Disparas ${special.volleys} perdigonadas, una cada ${special.interval.fmt()} s, que avanzan como un proyectil. " +
            "Cada una apunta al rival, pero sin salirse del cono de la anterior: si se aparta deprisa, se le escapan. " +
            "Cada una que da hace ${pct(special.pelletDamage)} de un golpe; la resistencia de la tierra la ganas una vez."
        is SolarBurstSkill -> coneText(element, special.lengthFactor) + " Avisa ${special.warnSeconds.fmt()} s con líneas de luz y después una onda recorre el cono en ${special.waveSeconds.fmt()} s: golpea a quien pilla."
        is ShadowTendrilsSkill -> coneText(element) + " Salen ${special.tendrils} zarcillos serpenteando, cada vez por un sitio " +
            "(hasta ${pct(special.reach)} del cono), y golpean a quien toquen."
        is FangsConeSkill -> coneText(element, special.lengthFactor) + " Tres uñas de rapaz desgarran el cono de golpe a los ${special.snapSeconds.fmt()} s: el zarpazo golpea a quien esté dentro."
        is SandSkill ->
            "Proyectil. Al golpear, además de darte resistencia, ciega al enemigo ${special.blindSeconds.fmt()} s: " +
                "su confianza cuenta como 0 y falla todos sus ataques."
        NightmareSkill ->
            "Proyectil. Al golpear, vuelve en línea recta hacia donde estabas en ese momento (no te sigue) y sigue " +
                "hasta salir de la pantalla; por el camino no golpea. Si lo atrapas, tu siguiente ataque (acierte o falle) " +
                "es crítico: +1 % de daño por cada 1 % de confianza que le falte al enemigo."
        MegasparkSkill ->
            "Rayo que sale del borde de la pantalla, en línea con el blanco, y viaja hasta ti " +
                "${DuelBalance.MEGASPARK_SPEED_FACTOR.fmt()} veces más rápido que un proyectil. Golpea al enemigo que toque " +
                "cualquier punto del rayo. El enfriamiento empieza al golpear o al llegar a ti. " +
                "Cada rebote es en ti: sale disparado hacia el enemigo y, si le quedan rebotes, vuelve desde el borde."
        is PrismSkill ->
            "Prisma a tu alrededor durante ${special.seconds.fmt()} s: devuelve al enemigo hasta ${special.reflections} proyectiles normales."
        JudgmentSkill -> "${areaText()} Además, elimina los ataques enemigos dentro del círculo."
        else -> when (skill.range) {
            SkillRange.touch -> "Al chocar con el enemigo: golpe de $name."
            SkillRange.defensive -> ringText(element, name)
            SkillRange.short -> "Proyectil de corto alcance (${DuelBalance.SHORT_RANGE_FRACTION.fmt()} cuerpos)."
            SkillRange.cone -> coneText(element) + " Golpea una vez a cada enemigo dentro."
            SkillRange.area -> areaText()
            else -> "Proyectil."
        }
    }
    // El aire, al disparar un proyectil, te empuja hacia atrás.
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

private fun areaText() =
    "Golpe en el punto elegido: radio ${DuelBalance.AREA_RADIUS_FRACTION.fmt()} cuerpos, impacta a los ${DuelBalance.AREA_DELAY_SECONDS.fmt()} s."

/** El anillo (pasiva de nivel 2): qué hace al tocar al enemigo y al tocar un ataque. */
private fun ringText(element: PetElement, name: String): String {
    val onAttack = when (element) {
        PetElement.earth -> "lo bloquea."
        PetElement.fire ->
            "estalla en ese punto: golpe de fuego a los enemigos a menos de ${DuelBalance.TORCH_BURST_RADIUS_FRACTION.fmt()} cuerpo; el ataque sigue."
        PetElement.air ->
            "sales despedido a ×${DuelBalance.ZEPHYR_LAUNCH_FACTOR.fmt()} tu velocidad en dirección opuesta " +
                "(±${round(degrees(DuelBalance.ZEPHYR_LAUNCH_SPREAD)).toInt()}°)."
        PetElement.water -> "si es un proyectil, lo congela ${DuelBalance.CHILL_FREEZE_SECONDS.fmt()} s."
        PetElement.electric -> "devuelve un rayo hacia su origen (±${round(degrees(DuelBalance.STATIC_RAY_SPREAD)).toInt()}°)."
        PetElement.light ->
            "con confianza por encima del máximo, lo absorbe, te curas su daño y la confianza vuelve al máximo; " +
                "si no, sube tu confianza como un acierto de luz."
        PetElement.darkness ->
            "estalla hasta ×${DuelBalance.VEIL_BURST_RADIUS_FACTOR.fmt()} su radio: golpe de oscuridad a los enemigos alcanzados. " +
                "Al reactivarse, su radio es +${DuelBalance.VEIL_GROWTH_PER_CATCH.fmt()} cuerpos mayor (máx. +${DuelBalance.VEIL_MAX_GROWTH.fmt()})."
        PetElement.blood ->
            "lo atrapa: recibes el ${pct(1 - DuelBalance.BIND_REFLECT_FRACTION)} de su daño y el ${pct(DuelBalance.BIND_REFLECT_FRACTION)} va a quien lo lanzó."
    }
    // Círculo polar: al enemigo que ya estaba enfriado, además lo congela.
    val freeze = if (element == PetElement.water) {
        " Si ya estaba enfriado, además lo congela ${DuelBalance.POLAR_FREEZE_SECONDS.fmt()} s: no se mueve ni ataca, y pierde el enfriado."
    } else ""
    return "Anillo de $name a tu alrededor (radio ${DuelBalance.AURA_RADIUS_FRACTION.fmt()} cuerpos).\n" +
        "Toca al enemigo: golpe de $name.$freeze\nToca un ataque: $onAttack\n" +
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
                "Si el objetivo ya arde, lo que quedaba y la nueva se infligen de golpe."
        PetElement.water ->
            "Enfriado: −${pct(1 - WATER_SLOW)} de velocidad de vuelo y de ataque, que se disipa en $dot s. Acumulable hasta −${pct(DuelBalance.WATER_MAX_SLOW)}."
        PetElement.air ->
            "Por acierto: +${pct(DuelBalance.AIR_FLIGHT_PER_HIT)} de velocidad de vuelo y de tus proyectiles de aire (máx. +${pct(DuelBalance.AIR_FLIGHT_MAX)})."
        PetElement.electric ->
            "Parálisis ${PARALYSIS.fmt()} s. Por acierto: +${pct(DuelBalance.ELECTRIC_ATTACK_PER_HIT)} de velocidad de ataque (máx. +${pct(DuelBalance.ELECTRIC_ATTACK_MAX)})."
        PetElement.earth ->
            "Por acierto: +${pct(DuelBalance.RESISTANCE_PER_EARTH_HIT)} de resistencia (máx. ${pct(DuelBalance.MAX_RESISTANCE)})."
        PetElement.light ->
            "Cada acierto de luz te sube la confianza: +${DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN.fmt()} la primera vez, luego " +
                "+${(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP).fmt()}, " +
                "+${(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + 2 * DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP).fmt()}… " +
                "Lo que pase de tu máximo es tu extra de luz: tu siguiente golpe de luz hace ese porcentaje más de daño " +
                "(crítico) y tu confianza vuelve al máximo." +
                if (projectile) " Tus proyectiles de luz pueden absorber el ataque enemigo que tocan (probabilidad: tu extra de luz; lo gasta): " +
                    "su golpe suma el ${pct(DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION)} del daño absorbido y es ${DuelBalance.LIGHT_ABSORB_SIZE_FACTOR.fmt()} veces más ancho." else ""
        PetElement.darkness ->
            "−${CONFIDENCE_LOSS.fmt()} de confianza (probabilidad de acierto; máx. −${pct(1 - DuelBalance.MIN_CONFIDENCE_FRACTION)}). " +
                "+${DuelBalance.DARK_SILENCE_SECONDS.fmt()} s a sus recargas en curso."
        PetElement.blood ->
            "Robo de vida: el daño se inflige en $dot s y te curas el ${pct(DuelBalance.BLOOD_HEAL_FRACTION)} " +
                "del daño (aunque el rival tenga resistencia)."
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
