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
 * hace la habilidad, no cómo se ve. Ver docs/habilidades.md.
 */
fun duelSkillDescription(skill: PetSkillEntity): String =
    duelSkillParts(skill).let { (how, effect) -> if (effect == null) how else "$how\n$effect" }

/** Palabras como mucho de lo que hace una habilidad (sin contar el efecto de su elemento). */
const val MAX_DESCRIPTION_WORDS = 25

/**
 * La descripción de [skill] en dos partes: lo suyo (qué hace, a grandes rasgos) y el efecto de su
 * elemento, común a las de ese elemento (null si no lo lleva o si su texto ya lo explica).
 */
private fun duelSkillParts(skill: PetSkillEntity): Pair<String, String?> {
    val element = skill.element ?: return skill.description to null
    val name = elementName(element)
    // La Lanza de luz explica su absorción en su texto: no se repite.
    val effect = elementEffectText(element, projectile = SkillUpgrades.isProjectile(skill) && skill.special !is LightBeamSkill)
    // Los conos que se canalizan antes de salir (el fuego, el aire y la oscuridad salen al instante).
    val channel = if (DuelBalance.coneChannelSeconds(element) > 0.0) "Tras canalizar, lanza" else "Lanza"
    val how: String = when (val special = skill.special) {
        is PurgatorySkill -> "Crea una llama que rebota por la arena y quema al enemigo al tocarlo. Las llamas se acumulan."
        is ChainLightningSkill ->
            "Orbe que rebota en los bordes dejando nodos; cadenas de rayos los unen contigo y golpean y paralizan a quien crucen."
        is FrostTouchSkill ->
            "Virotes de hielo giran a tu alrededor y golpean al enemigo que los toca. Al lanzarla salen disparados; se regeneran con el tiempo."
        is MeteorShowerSkill -> "Durante un rato caen meteoritos en puntos al azar de la arena."
        is TornadoSkill -> "Crea un tornado en la zona elegida que atrae hacia su centro a los enemigos cercanos durante un rato."
        is VampirismSkill ->
            "Virotes de sangre giran a tu alrededor y salen disparados al lanzarla. Mientras el enemigo siga cerca, su robo de vida no se agota."
        is DarkCloneSkill -> "Crea una copia que rebota por la arena hasta tocar al enemigo: lo golpea y te pasa parte de su confianza."
        is HeatLaserSkill -> "Proyectil que, al chocar con el borde de la pantalla, deja el suelo ardiendo un rato y quema a quien lo toque."
        is IceNeedleSkill -> "Proyectil que al impactar se parte en esquirlas; quedan clavadas en el borde y enfrían, sin daño, al enemigo que las toque."
        is LightBeamSkill ->
            "Apunta un instante con un láser y dispara un rayo que cruza la pantalla. Los dos absorben ataques enemigos para hacerse más fuertes."
        is CharmSkill -> "Proyectil que roba vida y hechiza al enemigo: vuela hacia ti un momento y después sale despedido lejos."
        is GaleSkill -> "Remolino que crece junto a ti y sale hacia el enemigo, atrayéndolo hacia su centro. Solo golpea en vuelo."
        // Corto alcance (activas de nivel 2), cada una con su movimiento.
        is HelixSkill -> "Dos proyectiles de corto alcance avanzan trenzados hacia el enemigo; cada uno golpea por separado."
        is SparkBurstSkill -> "Proyectil de corto alcance que, si no acierta, estalla al final en rayos que golpean alrededor."
        is LingerSkill -> "Proyectil de corto alcance que se detiene al final, golpea al contacto y colapsa en un estallido de luz."
        is BoomerangSkill -> "Bumerán de corto alcance que crece a la ida y vuelve. Si falla a la ida, puede golpear a la vuelta."
        is ShrinkingRockSkill -> "Roca de corto alcance que sale grande y encoge al avanzar: de cerca es más fácil acertar."
        is TrailWaveSkill -> "Proyectil ondulante de corto alcance que deja una estela que también golpea."
        // Conos (activas de nivel 4): cada uno golpea a su manera.
        is FrontConeSkill -> if (special.frostBurstAt != null) {
            "$channel un cono de nieve que golpea y, poco después, estalla en frío: enfría y congela a quien ya estaba enfriado."
        } else {
            "$channel un frente de llamas en cono que quema a los enemigos que alcanza."
        }
        is StormConeSkill -> "$channel un abanico de rayos que golpea una vez a cada enemigo alcanzado."
        is InfinityWindSkill -> "Ráfaga en forma de infinito a tu alrededor que te impulsa hacia atrás y arrastra al enemigo que alcanza."
        is PelletConeSkill ->
            "Tras canalizar, dispara una ráfaga de perdigones que persiguen al enemigo. Cada uno hace poco daño y da algo de resistencia."
        is SolarBurstSkill -> "$channel un cono marcado con líneas de luz; luego lo barre una onda que golpea a los enemigos dentro."
        is ShadowTendrilsSkill ->
            "Cono del que brotan zarcillos que golpean al enemigo. Se abre más y saca más zarcillos cuanta más oscuridad lleve el enemigo."
        is FangsConeSkill -> "Tras canalizar, unas garras se cierran en cono ante ti. Si el enemigo ya sangra, le arrancas de golpe todo el robo de vida."
        is SandSkill -> "Puñado de arena que se abre al avanzar: cuanto más lejos llega, más fácil es acertar, pero menos daño hace."
        NightmareSkill ->
            "Proyectil que tras impactar vuelve hacia ti. Si lo atrapas, tu siguiente ataque es crítico, más cuanta menos confianza tenga el enemigo."
        MegasparkSkill -> "Rayo que cruza desde el borde de la pantalla hasta ti y golpea al enemigo que encuentre en medio. Puede rebotar en ti."
        is PrismSkill -> "Te rodea un prisma durante un rato que devuelve al enemigo algunos de sus proyectiles."
        JudgmentSkill -> "Golpea la zona elegida tras un breve retraso y elimina los ataques enemigos que haya dentro."
        else -> when (skill.range) {
            SkillRange.touch -> "Al chocar con el enemigo, le da un golpe de $name."
            SkillRange.defensive -> ringText(element)
            SkillRange.short -> "Proyectil de corto alcance."
            SkillRange.cone -> "$channel un cono que golpea una vez a cada enemigo dentro."
            SkillRange.area -> areaText(element)
            else -> "Proyectil de $name."
        }
    }
    // El aire, al disparar un proyectil, empuja hacia atrás a quien dispara.
    val recoil = if (element == PetElement.air && SkillUpgrades.isProjectile(skill)) " Retroceso al disparar." else ""
    return when (skill.special) {
        is TornadoSkill, is PrismSkill, is DarkCloneSkill -> how to null
        else -> "$how$recoil" to effect
    }
}

/** Las áreas (activas de nivel 5) sin lógica propia: cuándo golpean y, si la tienen, su réplica o su segundo golpe. */
private fun areaText(element: PetElement): String {
    val delayed = DuelBalance.areaDelaySeconds(element) > 0.0
    val hit = if (delayed) "Golpea la zona elegida tras un breve retraso" else "Golpea al instante la zona elegida"
    return when {
        element == PetElement.water -> "Golpea dos veces la zona elegida, con una pausa entre ambas. Congela a quien ya estaba enfriado."
        DuelBalance.areaSecondHitSeconds(element) != null -> "$hit y, enseguida, con una réplica más pequeña y más fuerte en el mismo sitio."
        DuelBalance.areaLingerSeconds(element) != null -> "$hit. Si no alcanza a nadie, los parásitos rondan la zona y atacan al primero que entre."
        else -> "$hit."
    }
}

/** El anillo (pasiva de nivel 2): golpea al enemigo al tocarlo y cada elemento hace algo con los ataques que toca. */
private fun ringText(element: PetElement): String = when (element) {
    PetElement.fire -> "Anillo de fuego que golpea al enemigo al tocarlo. Si toca un ataque, estalla y quema a los enemigos cercanos. Se apaga mientras se recarga."
    PetElement.air -> "Anillo de viento que golpea al enemigo al tocarlo. Si toca un ataque, te impulsa lejos de él. Se apaga mientras se recarga."
    PetElement.water -> "Anillo de agua que golpea al enemigo y congela al que ya estaba enfriado. Congela los proyectiles que toca. Se apaga mientras se recarga."
    PetElement.earth -> "Anillo de tierra que golpea al enemigo al tocarlo y bloquea los ataques que toca. Se apaga mientras se recarga."
    PetElement.electric -> "Anillo eléctrico que golpea al enemigo al tocarlo. Si toca un ataque, devuelve un rayo hacia quien lo lanzó. Se apaga mientras se recarga."
    PetElement.light -> "Anillo de luz que golpea al enemigo. Con extra de luz absorbe los ataques que toca y te cura; sin él, sube tu confianza."
    PetElement.darkness -> "Anillo de oscuridad que golpea al enemigo. Si toca un ataque, estalla dañando alrededor y se apaga; vuelve algo más grande."
    PetElement.blood -> "Anillo de sangre que golpea al enemigo. Atrapa los ataques que toca: recibes parte del daño y el resto vuelve a quien lo lanzó."
}

/** El efecto de un golpe de [element] (lo mismo en todas las habilidades de ese elemento). */
private fun elementEffectText(element: PetElement, projectile: Boolean): String {
    val tick = DuelBalance.DOT_TICK_SECONDS.toString().replace('.', ',')
    val dot = (DuelBalance.DOT_TICK_SECONDS * DuelBalance.DOT_BASE_TICKS).fmt()
    val perTick = pct(1.0 / DuelBalance.DOT_BASE_TICKS)
    return when (element) {
        PetElement.fire ->
            "Quemadura: el daño se inflige en $dot s (+$tick s y +$perTick de daño por cada acierto de fuego anterior).\n" +
                "Combustión: si ya arde, todo el daño que queda se inflige de golpe."
        PetElement.water ->
            "Enfriado: −${pct(1 - WATER_SLOW)} de velocidad de vuelo y de ataque, que se disipa en $dot s. Acumulable hasta −${pct(DuelBalance.WATER_MAX_SLOW)}."
        PetElement.air ->
            "Por acierto: +${pct(DuelBalance.AIR_FLIGHT_PER_HIT)} de velocidad de vuelo y de los proyectiles de aire (máx. +${pct(DuelBalance.AIR_FLIGHT_MAX)})."
        PetElement.electric ->
            "Parálisis ${PARALYSIS.fmt()} s. Por acierto: +${pct(DuelBalance.ELECTRIC_ATTACK_PER_HIT)} de velocidad de ataque (máx. +${pct(DuelBalance.ELECTRIC_ATTACK_MAX)})."
        PetElement.earth ->
            "Por acierto: +${pct(DuelBalance.RESISTANCE_PER_EARTH_HIT)} de resistencia (máx. ${pct(DuelBalance.MAX_RESISTANCE)})."
        PetElement.light ->
            "Cada acierto de luz sube la confianza, cada vez más (+${DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN.fmt()}, " +
                "+${(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP).fmt()}, " +
                "+${(DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN + 2 * DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP).fmt()}…). " +
                "Lo que pase del máximo es daño de más en el siguiente golpe de luz." +
                if (projectile) "\nY es también la probabilidad de absorber el ataque enemigo que toque." else ""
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
