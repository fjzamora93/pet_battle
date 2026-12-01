package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.BindAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.LifeStealEffect
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DarkCloneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DrainAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.JudgmentSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SacredAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BurnEffect
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrostTouchSkill
import com.petbattle.shared_features.pet_skills.domain.entities.KnockbackEffect
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ParalyzeEffect
import com.petbattle.shared_features.pet_skills.domain.entities.TornadoSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_skills.domain.entities.SlowEffect
import com.petbattle.shared_features.pet_skills.domain.entities.StoneSkinSkill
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
        description = "Quema al enemigo: 120% del daño repartido en 3 s. Las quemaduras se suman.",
        unlockLevel = 0,
        element = PetElement.fire,
        range = SkillRange.basic,
        effect = BurnEffect(damageMultiplier = 1.2, seconds = 3.0),
    )

    /** Agua: ralentiza al objetivo. */
    val waterSlow = PetSkillEntity(
        id = "water_slow",
        name = "Marea",
        description = "Empapa al enemigo: vuela un 25% más lento 2 s y pierde un 2,5% de velocidad durante el resto del combate (se acumula).",
        unlockLevel = 0,
        element = PetElement.water,
        range = SkillRange.basic,
        effect = SlowEffect(speedFactor = 0.75, seconds = 2.0, permanentFraction = 0.025),
    )

    /** Aire: empuja al objetivo un poco hacia atrás por su camino. */
    val airGust = PetSkillEntity(
        id = "air_gust",
        name = "Ráfaga",
        description = "Empuja al enemigo un poco hacia atrás. Cada golpe sube tu velocidad de vuelo durante el resto del combate.",
        unlockLevel = 0,
        element = PetElement.air,
        range = SkillRange.basic,
        effect = KnockbackEffect(distance = 30.0),
    )

    /** Electricidad: el daño y una parálisis muy breve. */
    val electricBolt = PetSkillEntity(
        id = "electric_bolt",
        name = "Rayo",
        description = "Descarga que paraliza al enemigo 0,2 s. Cada golpe sube tu velocidad de ataque.",
        unlockLevel = 0,
        element = PetElement.electric,
        range = SkillRange.basic,
        effect = ParalyzeEffect(seconds = 0.2),
    )

    /** Sangre: el daño y le roba vida poco a poco (la mitad del daño, en 5 s). */
    val bloodLeech = PetSkillEntity(
        id = "blood_leech",
        name = "Sangría",
        description = "Golpe que le roba vida al enemigo: la mitad del daño, que pasa a ti poco a poco durante 5 s. Un golpe nuevo reinicia el robo (no se suma).",
        unlockLevel = 0,
        element = PetElement.blood,
        range = SkillRange.basic,
        effect = LifeStealEffect(fraction = 0.5, seconds = 5.0),
    )

    /** Oscuridad: le baja un poco la confianza (la probabilidad de acertar) durante el resto del combate y lo silencia 1 s. */
    val darkShade = PetSkillEntity(
        id = "darkness_shade",
        name = "Sombra",
        description = "Golpe que le quita al enemigo 5 puntos de confianza durante el resto del combate (se acumula) y retrasa 1 s la recarga de todas sus habilidades.",
        unlockLevel = 0,
        element = PetElement.darkness,
        range = SkillRange.basic,
        effect = ConfidenceLossEffect(points = 5.0),
    )

    /** Luz: el daño; en el duelo sus proyectiles rompen los ataques enemigos (ver DuelGame). */
    val lightGlare = PetSkillEntity(
        id = "light_glare",
        name = "Resplandor",
        description = "Golpe de luz. Rompe un ataque enemigo y sigue; al romper el segundo, se rompe.",
        unlockLevel = 0,
        element = PetElement.light,
        range = SkillRange.basic,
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

    // --- Habilidades de combate (cuadrícula 8 x 6: elemento x alcance) --------------------
    // La lógica propia de cada habilidad de las columnas 1 a 4 aún no está implementada (ver
    // docs/habilidades.md): en el duelo, las de las columnas 1 y 2 son disparos, las de la 3 un
    // halo alrededor del pájaro y las de la 4 un golpe en área donde se toca, todas con el
    // efecto básico de su elemento. Las especiales (columna 5) sí tienen la suya ([special]).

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
        PetElement.electric -> electricBolt.effect
        PetElement.earth -> earthRock.effect
        PetElement.blood -> bloodLeech.effect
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
        "water_healing", "Enfriar",
        "Envuelve al pájaro en un halo de frío: al tocarlo, el enemigo recibe un golpe y la ralentización del agua.",
        PetElement.water, SkillRange.defensive,
    )
    val glaciation = combat(
        "water_glaciation", "Glaciación",
        "Enfría la zona donde se toca: los enemigos que haya en ese círculo reciben un golpe y la ralentización del agua.",
        PetElement.water, SkillRange.area,
    )
    val staticShock = combat(
        "air_static", "Electricidad estática",
        "Un aura eléctrica rodea al pájaro: paraliza al enemigo que la toca.",
        PetElement.electric, SkillRange.defensive,
    )
    val megaspark = combat(
        "air_megaspark", "Megalochispa",
        "Lanza un rayo como proyectil, que recorre un largo trecho hasta el enemigo.",
        PetElement.electric, SkillRange.long,
    )
    val zephyr = combat(
        "air_zephyr", "Céfiro",
        "Un viento a tu alrededor: al tocarlo, el enemigo recibe daño y un empujón, y tú ganas velocidad de vuelo.",
        PetElement.air, SkillRange.defensive,
    )
    val blizzard = combat(
        "air_blizzard", "Ventisca",
        "Ráfaga de corto alcance que recarga más rápido.",
        PetElement.air, SkillRange.short,
    )
    val gale = combat(
        "air_gale", "Vendaval",
        "Ráfaga de largo alcance que cruza la pantalla.",
        PetElement.air, SkillRange.long,
    )
    val cyclone = combat(
        "air_cyclone", "Ciclón",
        "Golpe en área donde se toca que empuja hacia fuera a los enemigos del círculo.",
        PetElement.air, SkillRange.area,
    )
    val electricStorm = combat(
        "electric_storm", "Tormenta eléctrica",
        "Desata una tormenta eléctrica donde se toca: los enemigos del círculo reciben un golpe y quedan paralizados.",
        PetElement.electric, SkillRange.area,
    )
    val tornado = combat(
        "air_tornado", "Tornado",
        "Desata un tornado donde se toca que, durante unos segundos, atrae a su centro al enemigo cercano.",
        PetElement.air, SkillRange.special, TornadoSkill(),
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
        "earth_petrify", "Piel de piedra",
        "Una piel de piedra rodea al pájaro: mientras está entera no recibe daño. El primer golpe del enemigo no le hace nada, pero la rompe.",
        PetElement.earth, SkillRange.defensive, StoneSkinSkill,
    )
    val bugs = combat(
        "earth_bugs", "Bicho",
        "Golpe en área donde se toca: los enemigos del círculo reciben un golpe.",
        PetElement.earth, SkillRange.area,
    )

    // --- Especiales (columna 5): una por elemento, cada una con su propia lógica ------------

    val purgatory = combat(
        "fire_purgatory", "Purgatorio",
        "Crea unas llamas que rebotan por los bordes de la pantalla a la mitad de la velocidad del pájaro y queman al enemigo que tocan. No desaparecen y no hay límite de llamas.",
        PetElement.fire, SkillRange.special, PurgatorySkill(),
    )
    val chainLightning = combat(
        "air_chain_lightning", "Relámpago en cadena",
        "Lanza un orbe que rebota hasta 3 veces en los bordes. En cada rebote se enciende la cadena entera de relámpagos: del pájaro al primer rebote y de cada rebote al siguiente. El orbe y cada relámpago hacen un golpe y paralizan un instante al enemigo.",
        PetElement.electric, SkillRange.special, ChainLightningSkill(),
    )
    val frostTouch = combat(
        "water_frost_touch", "Toque helado",
        "Habilidad pasiva: dos virotes de hielo giran siempre alrededor del pájaro y golpean al enemigo que tocan, con la ralentización del agua. Al lanzarla, los virotes salen disparados hacia el punto tocado.",
        PetElement.water, SkillRange.special, FrostTouchSkill(),
    )
    val meteorShower = combat(
        "earth_meteor_shower", "Lluvia de meteoros",
        "Durante 5 s caen meteoritos en puntos al azar de la arena, uno cada 0,5 s (más rápido cuanto más rápido ataca el pájaro). Cada uno hace un golpe.",
        PetElement.earth, SkillRange.special, MeteorShowerSkill(),
    )

    // --- Sangre: roban vida poco a poco (robo de vida, ver LifeStealEffect) -------------------
    // Colmillo, Dardo de sangre y Hemorragia llevan el efecto básico de la sangre; Amarre y
    // Vampirismo tienen además su propia lógica en el duelo.

    val bloodFang = combat(
        "blood_fang", "Colmillo",
        "Lanza un colmillo de sangre de corto alcance que le roba vida al enemigo poco a poco.",
        PetElement.blood, SkillRange.short,
    )
    val bloodDart = combat(
        "blood_dart", "Dardo de sangre",
        "Dispara un dardo de sangre de largo alcance que le roba vida al enemigo poco a poco.",
        PetElement.blood, SkillRange.long,
    )
    val bind = combat(
        "blood_bind", "Amarre",
        "Un halo de sangre rodea al pájaro: cada ataque enemigo que le alcanza le devuelve al que lo lanzó la mitad del daño. Al tocar al enemigo le hace un golpe que le roba vida y se apaga durante su recarga.",
        PetElement.blood, SkillRange.defensive, BindAuraSkill(),
    )
    val hemorrhage = combat(
        "blood_hemorrhage", "Hemorragia",
        "Golpe en área donde se toca: los enemigos del círculo reciben un golpe y les roba vida poco a poco.",
        PetElement.blood, SkillRange.area,
    )
    val vampirism = combat(
        "blood_vampirism", "Vampirismo",
        "Dos virotes de sangre giran alrededor del pájaro y golpean al enemigo que tocan, robándole vida; al lanzarla, salen disparados hacia el punto tocado. Mientras el enemigo siga dentro del círculo rojo, el robo no se agota: los 5 s empiezan a contar cuando sale.",
        PetElement.blood, SkillRange.special, VampirismSkill(),
    )

    // --- Oscuridad: van bajando la confianza del enemigo (acumulable y durante el resto del combate) -------
    // y cada golpe lo silencia: retrasa 1 s la recarga de todas sus habilidades.
    // Sombra, Orbe oscuro, Pesadilla y Tinieblas llevan el efecto básico de la oscuridad; Drenar
    // y Espectro tienen además su propia lógica en el duelo.

    val darkOrb = combat(
        "darkness_orb", "Orbe oscuro",
        "Lanza un orbe oscuro de corto alcance que le quita al enemigo un poco de confianza durante el resto del combate y retrasa 1 s sus habilidades.",
        PetElement.darkness, SkillRange.short,
    )
    val nightmare = combat(
        "darkness_nightmare", "Pesadilla",
        "Lanza un murciélago de largo alcance que le quita al enemigo un poco de confianza durante el resto del combate y retrasa 1 s sus habilidades.",
        PetElement.darkness, SkillRange.long,
    )
    val drain = combat(
        "darkness_drain", "Drenar",
        "Un halo de oscuridad rodea al pájaro: al tocarlo, el enemigo recibe un golpe, le roba 5 de confianza y retrasa 1 s sus habilidades.",
        PetElement.darkness, SkillRange.defensive, DrainAuraSkill(),
    )
    val shadows = combat(
        "darkness_shadows", "Tinieblas",
        "Golpe en área donde se toca: los enemigos del círculo reciben un golpe, pierden confianza y retrasan 1 s sus habilidades.",
        PetElement.darkness, SkillRange.area,
    )
    val darkClone = combat(
        "darkness_clone", "Espectro",
        "Crea una copia negra del pájaro que rebota por los bordes hasta que toca al enemigo: le hace un golpe, le roba 5 de confianza y retrasa 1 s sus habilidades. Sin límite de copias.",
        PetElement.darkness, SkillRange.special, DarkCloneSkill(),
    )

    // --- Luz: sus proyectiles rompen los ataques enemigos (ver DuelGame) ----------------------

    val flash = combat(
        "light_flash", "Destello",
        "Lanza un destello de corto alcance.",
        PetElement.light, SkillRange.short,
    )
    val lightSpear = combat(
        "light_spear", "Lanza de luz",
        "Lanza una lanza de luz de largo alcance.",
        PetElement.light, SkillRange.long,
    )
    val sacredAura = combat(
        "light_sacred_aura", "Aura sagrada",
        "Un halo de luz rodea al pájaro y para los ataques enemigos (al segundo se apaga). Al tocar al enemigo no le hace daño: cura al pájaro lo que habría quitado el golpe.",
        PetElement.light, SkillRange.defensive, SacredAuraSkill,
    )
    val judgment = combat(
        "light_judgment", "Juicio",
        "Golpe en área donde se toca que, además, quita los ataques enemigos que haya en el círculo.",
        PetElement.light, SkillRange.area, JudgmentSkill,
    )
    val prism = combat(
        "light_prism", "Prisma",
        "Levanta un prisma alrededor del pájaro que devuelve al enemigo hasta 3 de sus proyectiles (no los de las habilidades especiales).",
        PetElement.light, SkillRange.special, PrismSkill(),
    )

    /**
     * La cuadrícula de habilidades: filas fuego, aire, electricidad, agua, tierra, sangre, oscuridad y luz;
     * columnas de alcance 0 (la básica del elemento) a 5. Una fila puede tener columnas vacías
     * (la electricidad no tiene de corto alcance): la columna de cada una es su [PetSkillEntity.range];
     * para buscar por columna, [skillAt].
     */
    val combatGrid: List<List<PetSkillEntity>> = listOf(
        listOf(fireBurn, fireball, heatLaser, torch, fireTower, purgatory),
        listOf(airGust, blizzard, gale, zephyr, cyclone, tornado),
        // Electricidad: la columna 1 (corto alcance) está vacía.
        listOf(electricBolt, megaspark, staticShock, electricStorm, chainLightning),
        listOf(waterSlow, waterShot, iceNeedle, healing, glaciation, frostTouch),
        listOf(earthRock, stone, roots, petrify, bugs, meteorShower),
        listOf(bloodLeech, bloodFang, bloodDart, bind, hemorrhage, vampirism),
        listOf(darkShade, darkOrb, nightmare, drain, shadows, darkClone),
        listOf(lightGlare, flash, lightSpear, sacredAura, judgment, prism),
    )

    /**
     * Huecos de habilidad de cada mascota: el automático ([AUTO_SLOT], columnas 0 a 3) y el
     * manual ([MANUAL_SLOT], columnas 4 y 5). Ver SkillRange.isManual.
     */
    const val MAX_EQUIPPED = 2
    const val AUTO_SLOT = 0
    const val MANUAL_SLOT = 1

    /** Hueco en el que va [skill]: el manual si es de la columna 4 o 5; si no, el automático. */
    fun slotOf(skill: PetSkillEntity): Int = if (skill.range?.isManual == true) MANUAL_SLOT else AUTO_SLOT

    val combatSkills: List<PetSkillEntity> = combatGrid.flatten()

    /** La habilidad de la fila [row] en la columna [range], o null si esa casilla está vacía. */
    fun skillAt(row: List<PetSkillEntity>, range: SkillRange): PetSkillEntity? = row.firstOrNull { it.range == range }

    /** Habilidad de combate por id (null si no existe). */
    fun combatSkill(id: String?): PetSkillEntity? = combatSkills.firstOrNull { it.id == id }

    /** Qué habilidades puede equipar: las de su elemento (de momento, todas: ver [ELEMENT_RESTRICTION_DISABLED]). */
    fun canEquip(skills: PetProgressionEntity, skill: PetSkillEntity) = ELEMENT_RESTRICTION_DISABLED || skill.element == skills.element

    /**
     * Temporal: mientras sea true, cualquier mascota puede equipar cualquier habilidad, sea del
     * elemento que sea. Para volver a la regla de "solo las de su elemento", ponerlo a false.
     */
    const val ELEMENT_RESTRICTION_DISABLED = true

    val byElement: Map<PetElement, List<PetSkillEntity>> = mapOf(
        PetElement.fire to listOf(fireBurn),
        PetElement.water to listOf(waterSlow),
        PetElement.air to listOf(airGust),
        PetElement.electric to listOf(electricBolt),
        PetElement.earth to listOf(earthRock),
        PetElement.blood to listOf(bloodLeech),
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

    /** La básica del elemento de la mascota: la automática si no tiene ninguna equipada en ese hueco. */
    fun basicAttackFor(skills: PetProgressionEntity): PetSkillEntity = byElement.getValue(skills.element).first()

    /**
     * Sus habilidades equipadas válidas (de su elemento), como mucho una por hueco y en orden de
     * hueco: la automática y luego la manual. Si una partida antigua tenía varias del mismo
     * hueco, se queda la primera.
     */
    fun equippedFor(skills: PetProgressionEntity): List<PetSkillEntity> {
        val valid = skills.equippedSkillIds.mapNotNull(::combatSkill).filter { canEquip(skills, it) }
        return listOfNotNull(
            valid.firstOrNull { slotOf(it) == AUTO_SLOT },
            valid.firstOrNull { slotOf(it) == MANUAL_SLOT },
        )
    }

    /** La que se lanza sola en el duelo: la equipada en el hueco automático o, si no, la básica. */
    fun autoSkillFor(skills: PetProgressionEntity): PetSkillEntity =
        equippedFor(skills).firstOrNull { slotOf(it) == AUTO_SLOT } ?: basicAttackFor(skills)

    /** La que el jugador lanza tocando la pantalla en el duelo (null si el hueco manual está vacío). */
    fun manualSkillFor(skills: PetProgressionEntity): PetSkillEntity? =
        equippedFor(skills).firstOrNull { slotOf(it) == MANUAL_SLOT }

    /**
     * Con qué ataca una mascota en el modo defensa: sus equipadas, por turnos (cada ataque, la
     * siguiente); sin ninguna, la básica de su elemento.
     */
    fun attacksFor(skills: PetProgressionEntity): List<PetSkillEntity> =
        equippedFor(skills).ifEmpty { listOf(basicAttackFor(skills)) }
}
