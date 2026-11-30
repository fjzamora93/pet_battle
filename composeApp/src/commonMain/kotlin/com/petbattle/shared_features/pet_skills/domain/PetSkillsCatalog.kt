package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.AttackSpeedLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.DarkCloneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DrainAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.JudgmentZoneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SacredAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShadowZoneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BurnEffect
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrostTouchSkill
import com.petbattle.shared_features.pet_skills.domain.entities.KnockbackEffect
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_skills.domain.entities.SlowEffect
import com.petbattle.shared_features.pet_skills.domain.entities.SpecialSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies

/**
 * Qué habilidades puede aprender cada mascota. Las habilidades provienen de tres fuentes: su
 * elemento, su tipo, y una especie concreta *con* un tipo concreto (así un tipo puede
 * desarrollar habilidades distintas según la especie).
 *
 * Toda mascota conoce la habilidad de su elemento desde el nivel 0: es su ataque básico
 * ([basicAttackFor]; columna 0 de la cuadrícula). Las tablas de tipo y de especie+tipo siguen vacías.
 */
object PetSkillsCatalog {
    /** Fuego: 1,2x el daño del golpe, aplicado como quemadura durante 3 segundos. */
    val fireBurn = PetSkillEntity(
        id = "fire_burn",
        name = "Llamarada",
        description = "Quema al enemigo: 120% del daño repartido en 3 s.",
        unlockLevel = 0,
        element = PetElement.fire,
        range = SkillRange.basic,
        effect = BurnEffect(damageMultiplier = 1.2, seconds = 3.0),
    )

    /** Agua: ralentiza al objetivo. */
    val waterSlow = PetSkillEntity(
        id = "water_slow",
        name = "Marea",
        description = "Empapa al enemigo: va a la mitad de velocidad 2 s.",
        unlockLevel = 0,
        element = PetElement.water,
        range = SkillRange.basic,
        effect = SlowEffect(speedFactor = 0.5, seconds = 2.0),
    )

    /** Aire: empuja al objetivo un poco hacia atrás por su camino. */
    val airGust = PetSkillEntity(
        id = "air_gust",
        name = "Ráfaga",
        description = "Empuja al enemigo un poco hacia atrás.",
        unlockLevel = 0,
        element = PetElement.air,
        range = SkillRange.basic,
        effect = KnockbackEffect(distance = 30.0),
    )

    /** Oscuridad: le baja un poco la confianza (la probabilidad de acertar) para siempre. */
    val darkShade = PetSkillEntity(
        id = "darkness_shade",
        name = "Sombra",
        description = "Golpe que le quita al enemigo 3 puntos de confianza para siempre (se acumula).",
        unlockLevel = 0,
        element = PetElement.darkness,
        range = SkillRange.basic,
        effect = ConfidenceLossEffect(points = 3.0),
    )

    /** Luz: le baja un poco la velocidad de ataque para siempre. */
    val lightGlare = PetSkillEntity(
        id = "light_glare",
        name = "Resplandor",
        description = "Golpe que deslumbra al enemigo: ataca un 3% más despacio para siempre (se acumula).",
        unlockLevel = 0,
        element = PetElement.light,
        range = SkillRange.basic,
        effect = AttackSpeedLossEffect(fraction = 0.03),
    )

    /** Tierra: una roca simple y honesta. */
    val earthRock = PetSkillEntity(
        id = "earth_rock",
        name = "Roca",
        description = "Golpe normal, sin efectos.",
        unlockLevel = 0,
        element = PetElement.earth,
        range = SkillRange.basic,
    )

    // --- Habilidades de combate (cuadrícula 6 x 5: elemento x alcance) --------------------
    // La lógica propia de las columnas 1 a 4 aún no está implementada (ver docs/habilidades.md):
    // de momento, equipadas, solo cambian la partícula del ataque y aplican el efecto básico de
    // su elemento. Las especiales (columna 5) sí tienen la suya en el duelo ([special]).

    private fun combat(
        id: String,
        name: String,
        description: String,
        element: PetElement,
        range: SkillRange,
        special: SpecialSkillEntity? = null,
    ) = PetSkillEntity(
        id = id, name = name, description = description, unlockLevel = 0,
        effect = basicEffect(element), element = element, range = range, special = special,
    )

    private fun basicEffect(element: PetElement) = when (element) {
        PetElement.fire -> fireBurn.effect
        PetElement.water -> waterSlow.effect
        PetElement.air -> airGust.effect
        PetElement.earth -> earthRock.effect
        PetElement.darkness -> darkShade.effect
        PetElement.light -> lightGlare.effect
    }

    val fireball = combat(
        "fire_fireball", "Bola de fuego",
        "Lanza una bola de fuego a un enemigo cercano. Corto alcance: no se aleja mucho del pájaro.",
        PetElement.fire, SkillRange.short,
    )
    val heatLaser = combat(
        "fire_heat_laser", "Láser de calor",
        "Dispara un rayo de calor concentrado que cruza un buen trozo de la pantalla hasta el enemigo.",
        PetElement.fire, SkillRange.long,
    )
    val torch = combat(
        "fire_torch", "Antorcha",
        "El pájaro se envuelve en llamas y quema a los enemigos que pasan cerca de él.",
        PetElement.fire, SkillRange.defensive,
    )
    val fireTower = combat(
        "fire_tower", "Torre de fuego",
        "Levanta una columna de fuego en una zona: daña a todos los enemigos que haya en ese círculo.",
        PetElement.fire, SkillRange.area,
    )
    val waterShot = combat(
        "water_shot", "Disparo de agua",
        "Lanza un chorro de agua a un enemigo cercano. Corto alcance.",
        PetElement.water, SkillRange.short,
    )
    val iceNeedle = combat(
        "water_ice_needle", "Aguja de hielo",
        "Dispara una aguja de hielo afilada que llega muy lejos.",
        PetElement.water, SkillRange.long,
    )
    val healing = combat(
        "water_healing", "Curación",
        "Envuelve al pájaro en agua sanadora: mejora todas sus necesidades y ralentiza a los enemigos cercanos.",
        PetElement.water, SkillRange.defensive,
    )
    val glaciation = combat(
        "water_glaciation", "Glaciación",
        "Congela una zona: los enemigos que haya en ese círculo quedan paralizados.",
        PetElement.water, SkillRange.area,
    )
    val staticShock = combat(
        "air_static", "Electricidad estática",
        "Una descarga eléctrica de corto alcance contra el enemigo más cercano.",
        PetElement.air, SkillRange.short,
    )
    val megaspark = combat(
        "air_megaspark", "Megalochispa",
        "Lanza un rayo como proyectil, que recorre un largo trecho hasta el enemigo.",
        PetElement.air, SkillRange.long,
    )
    val zephyr = combat(
        "air_zephyr", "Céfiro",
        "Un viento a su alrededor que aumenta la velocidad de ataque del pájaro y de los que tiene cerca, y empuja hacia atrás a los enemigos cercanos.",
        PetElement.air, SkillRange.defensive,
    )
    val tornado = combat(
        "air_tornado", "Tornado",
        "Genera un tornado en una zona que arrastra a los enemigos que pasan por ella.",
        PetElement.air, SkillRange.area,
    )
    val stone = combat(
        "earth_stone", "Roca",
        "Lanza un proyectil de piedra a corto alcance.",
        PetElement.earth, SkillRange.short,
    )
    val roots = combat(
        "earth_roots", "Enraizar",
        "Lanza unas raíces a lo lejos que atrapan al enemigo y lo dejan sujeto un momento.",
        PetElement.earth, SkillRange.long,
    )
    val petrify = combat(
        "earth_petrify", "Petrificación",
        "Convierte en piedra a los enemigos cercanos al pájaro: quedan paralizados por completo.",
        PetElement.earth, SkillRange.defensive,
    )
    val bugs = combat(
        "earth_bugs", "Bicho",
        "Lanza unos bichos que explotan al llegar a la zona objetivo y dañan a los enemigos de alrededor.",
        PetElement.earth, SkillRange.area,
    )

    // --- Especiales (columna 5): una por elemento, cada una con su propia lógica ------------

    val purgatory = combat(
        "fire_purgatory", "Purgatorio",
        "Crea unas llamas que rebotan por los bordes de la pantalla a la mitad de la velocidad del pájaro y duran 15 s, quemando al enemigo que tocan. Solo puede tener un purgatorio a la vez.",
        PetElement.fire, SkillRange.special, PurgatorySkill(),
    )
    val chainLightning = combat(
        "air_chain_lightning", "Relámpago en cadena",
        "Lanza un rayo que no se pierde en el borde de la pantalla: rebota hasta 3 veces y en cada rebote une con un relámpago el nuevo punto y el anterior. Lo que toque recibe daño y queda paralizado un instante.",
        PetElement.air, SkillRange.special, ChainLightningSkill(),
    )
    val frostTouch = combat(
        "water_frost_touch", "Toque helado",
        "Dos virotes de hielo giran alrededor del pájaro. Al tocar al enemigo le hacen daño y lo congelan por completo; cada toque acumulado lo deja congelado más tiempo.",
        PetElement.water, SkillRange.special, FrostTouchSkill(),
    )
    val meteorShower = combat(
        "earth_meteor_shower", "Lluvia de meteoros",
        "Mientras está activa, caen meteoritos en puntos al azar de la pantalla, al triple de la velocidad de ataque del pájaro.",
        PetElement.earth, SkillRange.special, MeteorShowerSkill(),
    )

    // --- Oscuridad: van bajando la confianza del enemigo (acumulable y para siempre) -------
    // Orbe oscuro y Pesadilla llevan el efecto básico de la oscuridad; Drenar, Tinieblas y
    // Clonación oscura tienen además su propia lógica en el duelo.

    val darkOrb = combat(
        "darkness_orb", "Orbe oscuro",
        "Lanza un orbe oscuro de corto alcance que le quita al enemigo un poco de confianza para siempre.",
        PetElement.darkness, SkillRange.short,
    )
    val nightmare = combat(
        "darkness_nightmare", "Pesadilla",
        "Lanza un murciélago de largo alcance que le quita al enemigo un poco de confianza para siempre.",
        PetElement.darkness, SkillRange.long,
    )
    val drain = combat(
        "darkness_drain", "Drenar",
        "Un halo de oscuridad rodea al pájaro: al tocar al enemigo le roba confianza. Si su propia confianza ya está al 100%, lo robado se convierte en daño extra para siempre.",
        PetElement.darkness, SkillRange.defensive, DrainAuraSkill(),
    )
    val shadows = combat(
        "darkness_shadows", "Tinieblas",
        "Envuelve en tinieblas la zona donde está el enemigo: mientras esté dentro, pierde confianza para siempre.",
        PetElement.darkness, SkillRange.area, ShadowZoneSkill(),
    )
    val darkClone = combat(
        "darkness_clone", "Clonación oscura",
        "Crea una copia negra del pájaro que rebota por los bordes hasta 15 s. Solo desaparece al golpear al enemigo, y le roba confianza como Drenar. Solo puede haber una a la vez.",
        PetElement.darkness, SkillRange.special, DarkCloneSkill(),
    )

    // --- Luz: van bajando la velocidad de ataque del enemigo (acumulable y para siempre) ---

    val flash = combat(
        "light_flash", "Destello",
        "Lanza un destello de corto alcance que deslumbra al enemigo: ataca un poco más despacio para siempre.",
        PetElement.light, SkillRange.short,
    )
    val lightSpear = combat(
        "light_spear", "Lanza de luz",
        "Lanza una lanza de luz de largo alcance que deslumbra al enemigo: ataca un poco más despacio para siempre.",
        PetElement.light, SkillRange.long,
    )
    val sacredAura = combat(
        "light_sacred_aura", "Aura sagrada",
        "Un halo de luz rodea al pájaro: al tocar al enemigo le roba velocidad de ataque. Si la suya ya está al máximo, lo robado le cura.",
        PetElement.light, SkillRange.defensive, SacredAuraSkill(),
    )
    val judgment = combat(
        "light_judgment", "Juicio",
        "Marca con un círculo de luz la zona donde está el enemigo: mientras esté dentro, ataca cada vez más despacio para siempre.",
        PetElement.light, SkillRange.area, JudgmentZoneSkill(),
    )
    val prism = combat(
        "light_prism", "Prisma",
        "Levanta un prisma alrededor del pájaro que devuelve al enemigo hasta 3 de sus disparos, durante 15 s como máximo. Solo puede haber uno a la vez.",
        PetElement.light, SkillRange.special, PrismSkill(),
    )

    /**
     * La cuadrícula de habilidades: filas fuego, aire, agua, tierra, oscuridad y luz; columnas
     * de alcance 0 (la básica del elemento) a 5.
     */
    val combatGrid: List<List<PetSkillEntity>> = listOf(
        listOf(fireBurn, fireball, heatLaser, torch, fireTower, purgatory),
        listOf(airGust, staticShock, megaspark, zephyr, tornado, chainLightning),
        listOf(waterSlow, waterShot, iceNeedle, healing, glaciation, frostTouch),
        listOf(earthRock, stone, roots, petrify, bugs, meteorShower),
        listOf(darkShade, darkOrb, nightmare, drain, shadows, darkClone),
        listOf(lightGlare, flash, lightSpear, sacredAura, judgment, prism),
    )

    /** Huecos de habilidad de cada mascota: puede equipar hasta tantas a la vez. */
    const val MAX_EQUIPPED = 3

    val combatSkills: List<PetSkillEntity> = combatGrid.flatten()

    /** Habilidad de combate por id (null si no existe). */
    fun combatSkill(id: String?): PetSkillEntity? = combatSkills.firstOrNull { it.id == id }

    /** Solo se equipan habilidades del mismo elemento que la mascota. */
    fun canEquip(skills: PetProgressionEntity, skill: PetSkillEntity) = skill.element == skills.element

    val byElement: Map<PetElement, List<PetSkillEntity>> = mapOf(
        PetElement.fire to listOf(fireBurn),
        PetElement.water to listOf(waterSlow),
        PetElement.air to listOf(airGust),
        PetElement.earth to listOf(earthRock),
        PetElement.darkness to listOf(darkShade),
        PetElement.light to listOf(lightGlare),
    )

    val byType: Map<PetType, List<PetSkillEntity>> = emptyMap()

    /** Habilidades que un tipo solo desarrolla en una especie dada. */
    val bySpeciesType: Map<Pair<PetSpecies, PetType>, List<PetSkillEntity>> = emptyMap()

    /** Todo lo que una mascota podría llegar a aprender, desbloqueado o no. */
    fun allFor(
        species: PetSpecies,
        skills: PetProgressionEntity,
        elementTable: Map<PetElement, List<PetSkillEntity>> = byElement,
        typeTable: Map<PetType, List<PetSkillEntity>> = byType,
        speciesTypeTable: Map<Pair<PetSpecies, PetType>, List<PetSkillEntity>> = bySpeciesType,
    ): List<PetSkillEntity> = linkedSetOf<PetSkillEntity>().apply {
        addAll(elementTable[skills.element].orEmpty())
        addAll(typeTable[skills.type].orEmpty())
        addAll(speciesTypeTable[species to skills.type].orEmpty())
    }.toList()

    /** Habilidades ya disponibles en el nivel actual de la mascota. */
    fun unlockedFor(
        species: PetSpecies,
        skills: PetProgressionEntity,
        elementTable: Map<PetElement, List<PetSkillEntity>> = byElement,
        typeTable: Map<PetType, List<PetSkillEntity>> = byType,
        speciesTypeTable: Map<Pair<PetSpecies, PetType>, List<PetSkillEntity>> = bySpeciesType,
    ) = allFor(species, skills, elementTable, typeTable, speciesTypeTable)
        .filter { skills.level >= it.unlockLevel }

    /** La básica del elemento de la mascota: con ella ataca si no tiene nada equipado. */
    fun basicAttackFor(skills: PetProgressionEntity): PetSkillEntity = byElement.getValue(skills.element).first()

    /** Sus habilidades equipadas válidas (de su elemento, sin repetir, hasta [MAX_EQUIPPED]), en orden de hueco. */
    fun equippedFor(skills: PetProgressionEntity): List<PetSkillEntity> =
        skills.equippedSkillIds.mapNotNull(::combatSkill).filter { canEquip(skills, it) }.distinct().take(MAX_EQUIPPED)

    /**
     * Con qué ataca una mascota: sus equipadas, por turnos (cada ataque, la siguiente); sin
     * ninguna, la básica de su elemento.
     */
    fun attacksFor(skills: PetProgressionEntity): List<PetSkillEntity> =
        equippedFor(skills).ifEmpty { listOf(basicAttackFor(skills)) }
}
