package com.petbattle.features.combat.presentation

import com.petbattle.design_system.components.SkillInfo
import com.petbattle.design_system.components.SkillStat
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.ParalyzeEffect
import com.petbattle.shared_features.pet_skills.domain.entities.SlowEffect
import com.petbattle.shared_features.pet_skills.domain.entities.SpectralArmySkill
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

    // Golpes que hace cada impacto (null: no hace daño).
    val hits: Double? = when (skill.special) {
        is PurgatorySkill -> DuelBalance.PURGATORY_DAMAGE_FACTOR
        is ChainLightningSkill -> DuelBalance.CHAIN_BOLT_DAMAGE_FACTOR
        is MeteorShowerSkill -> DuelBalance.METEOR_DAMAGE_FACTOR
        is SpectralArmySkill -> DuelBalance.DARK_BIRD_DAMAGE_FACTOR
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
    // Las Mariposas lo reparten entre sus golpes.
    val butterflies = range == SkillRange.area && skill.element == PetElement.air

    return buildList {
        // La Perdigonada: el daño de cada perdigonada (no el del cono entero).
        val pellets = skill.special as? PelletConeSkill
        if (pellets != null) add(SkillStat("Daño por perdigonada", (hit * pellets.pelletDamage).fmt()))
        else add(SkillStat("Daño", hits?.let { (hit * it).fmt() + if (ticks) " en ${dotSeconds.fmt()} s" else if (butterflies) " en ${DuelBalance.BUTTERFLY_SECONDS.fmt()} s" else "" } ?: "—"))
        when {
            skill.special is VampirismSkill -> add(SkillStat("Enfriamiento", "sin"))
            range != SkillRange.touch && speed > 0.0 ->
                add(SkillStat("Enfriamiento", (DuelBalance.cooldownFor(range) / speed).fmt() + " s"))
        }
        projectileSpeed(skill, upgrades)?.let { add(SkillStat("Vel. proyectil", "$it")) }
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

/**
 * A qué velocidad va el proyectil de [skill] con sus [upgrades], en unidades de la arena por segundo (la
 * arena mide DuelBalance.ARENA_HEIGHT de alto): la normal, por la de la habilidad y la de sus mejoras. Null si
 * no lanza ninguno. Los especiales que sí lanzan algo (virotes y el orbe de relámpagos) también la tienen.
 */
fun projectileSpeed(skill: PetSkillEntity, upgrades: List<SkillUpgrade> = emptyList()): Int? {
    val factor = when {
        skill.special is MegasparkSkill -> DuelBalance.MEGASPARK_SPEED_FACTOR
        skill.special is VampirismSkill -> DuelBalance.VAMPIRISM_BOLT_SPEED_FACTOR
        skill.special is FrostTouchSkill || skill.special is ChainLightningSkill || SkillUpgrades.isProjectile(skill) -> 1.0
        else -> return null
    }
    val upgraded = if (SkillUpgrades.isProjectile(skill)) SkillUpgrades.speedFactor(upgrades) * skill.speedFactor else 1.0
    return round(DuelBalance.projectileSpeedOf(skill.range) * factor * upgraded).toInt()
}

/** Lo que enseña el libro de habilidades de [skill]: descripción técnica, números clave y texto de su mejora de aura. */
fun duelSkillInfo(skill: PetSkillEntity, stats: PetCombatStats, upgrades: List<SkillUpgrade> = emptyList()): SkillInfo {
    val (how, effect) = duelSkillParts(skill)
    return SkillInfo(how, duelSkillStats(skill, stats, upgrades), elementEffect = effect)
}

/** Con un decimal (sin él si es entero) y coma decimal. */
private fun Double.fmt(): String {
    val r = round(this * 10) / 10
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString().replace('.', ',')
}


/**
 * Descripción de [skill] en el duelo: primero qué hace (breve, como mucho
 * [MAX_DESCRIPTION_WORDS] palabras, sin números: el daño, el enfriamiento, la velocidad y el
 * rango van en la ficha, [duelSkillStats]) y luego, aparte, el efecto de su elemento. Dice lo que
 * hace la habilidad: ni cómo se ve ni lo que no hace. Ver docs/habilidades.md.
 */
fun duelSkillDescription(skill: PetSkillEntity): String =
    duelSkillParts(skill).let { (how, effect) -> if (effect == null) how else "$how\n$effect" }

/** Palabras como mucho de lo que hace una habilidad (sin contar el efecto de su elemento). */
const val MAX_DESCRIPTION_WORDS = 20

/**
 * La descripción de [skill] en dos partes: lo suyo (qué hace, a grandes rasgos) y el efecto de su
 * elemento, común a las de ese elemento (null si no lo lleva o si su texto ya lo explica).
 */
private fun duelSkillParts(skill: PetSkillEntity): Pair<String, String?> {
    val element = skill.element ?: return skill.description to null
    val name = elementName(element)
    // La Lanza de luz explica su absorción en su texto: no se repite.
    val effect = elementEffectText(element, projectile = SkillUpgrades.isProjectile(skill) && skill.special !is LightBeamSkill)
    val how: String = when (val special = skill.special) {
        is PurgatorySkill -> "Llama que rebota por la arena y quema al contacto. Se acumulan."
        is ChainLightningSkill -> "Orbe que rebota y deja nodos unidos por rayos, que golpean y paralizan."
        is FrostTouchSkill -> "Virotes de hielo giran a tu alrededor. Al lanzarla, salen disparados."
        is MeteorShowerSkill -> "Lluvia de meteoritos en puntos al azar."
        is TornadoSkill -> "Tornado que atrae a los enemigos cercanos."
        is VampirismSkill -> "Virotes de sangre te rodean y salen disparados al lanzarla. Cerca del enemigo, tu robo de vida se mantiene."
        is SpectralArmySkill -> "Durante ${special.seconds.fmt()} s invoca tantos pájaros oscuros como hayas soltado en el combate. Sin ninguno, lanza una Pesadilla."
        is HeatLaserSkill -> "Proyectil que deja el suelo ardiendo donde choca con el borde."
        is IceNeedleSkill -> "Proyectil que al impactar se parte en esquirlas de hielo, que enfrían y se clavan en el borde."
        is LightBeamSkill -> "Apunta con un láser y dispara un rayo que cruza la pantalla. Absorbe ataques enemigos para hacerse más fuerte."
        is CharmSkill -> "Proyectil que hechiza al enemigo: vuela hacia ti y sale despedido."
        is GaleSkill -> "Remolino que crece, sale hacia el enemigo y lo atrae."
        // Corto alcance (activas de nivel 2), cada una con su movimiento.
        is HelixSkill -> "Dos proyectiles trenzados de corto alcance."
        is SparkBurstSkill -> "Proyectil de corto alcance que al final estalla en rayos."
        is LingerSkill -> "Proyectil de corto alcance que al final se detiene y estalla."
        is BoomerangSkill -> "Bumerán de corto alcance que crece a la ida y vuelve."
        is ShrinkingRockSkill -> "Roca de corto alcance, más grande cuanto más cerca."
        is TrailWaveSkill -> "Proyectil ondulante de corto alcance. Su estela también golpea."
        // Conos (activas de nivel 4): cada uno golpea a su manera.
        is FrontConeSkill -> if (special.frostBurstAt != null) {
            "Cono de nieve que golpea y después estalla en frío: congela a los ya enfriados."
        } else {
            "Cono de llamas."
        }
        is StormConeSkill -> "Abanico de rayos."
        is InfinityWindSkill -> "Ráfaga a tu alrededor que te impulsa hacia atrás y arrastra al enemigo."
        is PelletConeSkill -> "Ráfaga de perdigones que persiguen al enemigo. Cada acierto te da resistencia."
        is SolarBurstSkill -> "Onda de luz en cono."
        is ShadowTendrilsSkill -> "Cono de zarcillos, más grande cuanta más oscuridad lleve el enemigo."
        is FangsConeSkill -> "Garras en cono. Si el enemigo ya sangra, le arrancas de golpe todo el robo de vida."
        is SandSkill -> "Arena que se abre al avanzar: más daño de cerca, más zona de lejos."
        NightmareSkill -> "Proyectil que tras impactar vuelve hacia ti. Si lo atrapas, tu siguiente ataque es crítico."
        MegasparkSkill -> "Rayo que cruza desde el borde de la pantalla hasta ti."
        is PrismSkill -> "Prisma que devuelve proyectiles al enemigo."
        JudgmentSkill -> "Golpea la zona elegida y elimina los ataques enemigos que haya dentro."
        else -> when (skill.range) {
            SkillRange.touch -> "Golpe de $name al chocar con el enemigo."
            SkillRange.defensive -> ringText(element)
            SkillRange.short -> "Proyectil de corto alcance."
            SkillRange.cone -> "Cono de $name."
            SkillRange.area -> areaText(element)
            else -> "Proyectil de $name."
        }
    }
    return when (skill.special) {
        is TornadoSkill, is PrismSkill -> how to null
        else -> how to effect
    }
}

/** Las áreas (activas de nivel 5) sin lógica propia. */
private fun areaText(element: PetElement): String = when {
    element == PetElement.water -> "Golpea dos veces la zona elegida. Congela a los ya enfriados."
    DuelBalance.areaSecondHitSeconds(element) != null -> "Golpea dos veces la zona elegida: la segunda, más pequeña y más fuerte."
    element == PetElement.earth -> "Piedras que atrapan y golpean a quien está dentro. Quien choca desde fuera rebota y recibe la mitad de daño."
    element == PetElement.air -> "Golpea varias veces la zona elegida y desvía al enemigo con cada golpe."
    else -> "Golpea la zona elegida."
}

/** El anillo (pasiva de nivel 2): golpea al enemigo al tocarlo y cada elemento hace algo con los ataques que toca. */
private fun ringText(element: PetElement): String = "Anillo que golpea al contacto. " + when (element) {
    PetElement.fire -> "Al tocar un ataque, estalla y quema alrededor."
    PetElement.air -> "Al tocar un ataque, te aleja de él."
    PetElement.water -> "Congela los proyectiles y a los enemigos ya enfriados."
    PetElement.earth -> "Bloquea ataques."
    PetElement.electric -> "Al tocar un ataque, devuelve un rayo."
    PetElement.light -> "Al tocar un ataque sube tu confianza o, con extra de luz, te cura."
    PetElement.darkness -> "Al tocar un ataque, estalla y vuelve más grande."
    PetElement.blood -> "Atrapa ataques: recibes parte del daño y devuelve el resto."
}

/** El efecto de un golpe de [element] (lo mismo en todas las habilidades de ese elemento), muy escueto. */
private fun elementEffectText(element: PetElement, projectile: Boolean): String {
    val tick = DuelBalance.DOT_TICK_SECONDS.toString().replace('.', ',')
    val dot = (DuelBalance.DOT_TICK_SECONDS * DuelBalance.DOT_BASE_TICKS).fmt()
    val perTick = pct(1.0 / DuelBalance.DOT_BASE_TICKS)
    return when (element) {
        PetElement.fire ->
            "Quemadura: daño en $dot s (+$tick s y +$perTick de daño por acierto).\n" +
                "Combustión: si ya arde, todo el daño que queda, de golpe."
        PetElement.water ->
            "Enfriado: −${pct(1 - WATER_SLOW)} de vuelo y de ataque durante $dot s (acumulable hasta −${pct(DuelBalance.WATER_MAX_SLOW)})."
        PetElement.air ->
            "+${pct(DuelBalance.AIR_FLIGHT_PER_HIT)} de vuelo y de velocidad de proyectil por acierto (hasta +${pct(DuelBalance.AIR_FLIGHT_MAX)})."
        PetElement.electric ->
            "Paraliza ${PARALYSIS.fmt()} s. +${pct(DuelBalance.ELECTRIC_ATTACK_PER_HIT)} de velocidad de ataque por acierto (hasta +${pct(DuelBalance.ELECTRIC_ATTACK_MAX)})."
        PetElement.earth ->
            "+${pct(DuelBalance.RESISTANCE_PER_EARTH_HIT)} de resistencia por acierto (hasta ${pct(DuelBalance.MAX_RESISTANCE)})."
        PetElement.light ->
            "Cada acierto sube tu confianza (+${DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN.fmt()}, " +
                "+${(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP).fmt()}, " +
                "+${(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + 2 * DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP).fmt()}…). " +
                "La que sobra es daño extra." +
                if (projectile) "\nLa confianza es también la probabilidad de absorber ataques." else ""
        PetElement.darkness ->
            "+${DuelBalance.DARK_SILENCE_SECONDS.fmt()} s a sus recargas. Las activas dejan una marca ${DuelBalance.DARK_MARK_SECONDS.fmt()} s; mientras dura:\n" +
                "· −${CONFIDENCE_LOSS.fmt()} de confianza por golpe (hasta −${pct(1 - DuelBalance.MIN_CONFIDENCE_FRACTION)}).\n" +
                "· Cada golpe suelta un pájaro oscuro que rebota hasta golpear y marcar."
        PetElement.blood ->
            "Robo de vida: daño en $dot s; te curas el ${pct(DuelBalance.BLOOD_HEAL_FRACTION)} " +
                "(+${pct(DuelBalance.BLOOD_HEAL_PER_HIT)} por acierto, hasta el ${pct(DuelBalance.BLOOD_HEAL_MAX)})."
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
