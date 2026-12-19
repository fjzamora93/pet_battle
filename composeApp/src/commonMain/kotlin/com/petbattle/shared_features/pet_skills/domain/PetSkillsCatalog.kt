package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.BindAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.CharmSkill
import com.petbattle.shared_features.pet_skills.domain.entities.GaleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.NightmareSkill
import com.petbattle.shared_features.pet_skills.domain.entities.LightBeamSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.LifeStealEffect
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DarkCloneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.VeilSkill
import com.petbattle.shared_features.pet_skills.domain.entities.JudgmentSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SacredAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BurnEffect
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrostTouchSkill
import com.petbattle.shared_features.pet_skills.domain.entities.KnockbackEffect
import com.petbattle.shared_features.pet_skills.domain.entities.HeatLaserSkill
import com.petbattle.shared_features.pet_skills.domain.entities.IceNeedleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.MegasparkSkill
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ParalyzeEffect
import com.petbattle.shared_features.pet_skills.domain.entities.TornadoSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_skills.domain.entities.SlowEffect
import com.petbattle.shared_features.pet_skills.domain.entities.GeomancySkill
import com.petbattle.shared_features.pet_skills.domain.entities.SandSkill
import com.petbattle.shared_features.pet_skills.domain.entities.LingerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.HelixSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShrinkingRockSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrontConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.StormConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.InfinityWindSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PelletConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SolarBurstSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShadowTendrilsSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FangsConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BoomerangSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SparkBurstSkill
import com.petbattle.shared_features.pet_skills.domain.entities.TrailWaveSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SpecialSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.entities.GameMode

/**
 * Qué habilidades puede aprender cada mascota. Las habilidades provienen de tres fuentes: su
 * elemento, su tipo, y una especie concreta *con* un tipo concreto (así un tipo puede
 * desarrollar habilidades distintas según la especie).
 *
 * Toda mascota conoce desde que nace **solo** el ataque básico de su elemento ([basicAttackFor];
 * activa de nivel 1). Las pasivas no vienen de base: se aprenden en la campaña (la pasiva 1, en
 * los jefes de nivel 1: ver CampaignCatalog.teaches). Las tablas de tipo y de especie+tipo siguen vacías.
 */
object PetSkillsCatalog {
    /** Fuego: el daño del golpe como quemadura de 3 s; si ya ardía, la quemadura estalla de golpe. */
    val fireBurn = PetSkillEntity(
        id = "fire_burn",
        name = "Bola de fuego",
        description = "Bola de fuego: quema. Si ya ardía, la quemadura estalla de golpe.",
        unlockLevel = 0,
        element = PetElement.fire,
        range = SkillRange.basic,
        effect = BurnEffect(damageMultiplier = 1.0, seconds = 3.0),
    )

    /** Agua: ralentiza al objetivo. */
    val waterSlow = PetSkillEntity(
        id = "water_slow",
        name = "Disparo de agua",
        description = "Disparo de agua: lo enfría, y vuela y ataca más lento.",
        unlockLevel = 0,
        element = PetElement.water,
        range = SkillRange.basic,
        effect = SlowEffect(speedFactor = 0.7, seconds = 3.0),
    )

    /** Aire: en el duelo, al disparar sale despedido hacia atrás quien dispara; en defensa, empuja al objetivo por su camino. */
    val airGust = PetSkillEntity(
        id = "air_gust",
        name = "Ráfaga",
        description = "Disparo de viento: te impulsa hacia atrás y ganas velocidad de vuelo y de proyectil.",
        unlockLevel = 0,
        element = PetElement.air,
        range = SkillRange.basic,
        effect = KnockbackEffect(distance = 30.0),
    )

    /** Electricidad: el daño y una parálisis muy breve. */
    val electricBolt = PetSkillEntity(
        id = "electric_bolt",
        name = "Rayo",
        description = "Disparo eléctrico: lo paraliza un instante y ganas velocidad de ataque.",
        unlockLevel = 0,
        element = PetElement.electric,
        range = SkillRange.basic,
        effect = ParalyzeEffect(seconds = 0.2),
    )

    /** Sangre: el daño de un golpe en ticks, como el fuego, y quien golpea se cura una parte de cada tick (50 %, +5 % por acierto). */
    val bloodLeech = PetSkillEntity(
        id = "blood_leech",
        name = "Sangría",
        description = "Disparo de sangre: le roba vida poco a poco.",
        unlockLevel = 0,
        element = PetElement.blood,
        range = SkillRange.basic,
        effect = LifeStealEffect,
    )

    /** Oscuridad: le baja un poco la confianza (la probabilidad de acertar) durante el resto del combate y lo silencia 0,5 s. */
    val darkShade = PetSkillEntity(
        id = "darkness_shade",
        name = "Sombra",
        description = "Disparo de sombra: le quita confianza y retrasa sus recargas.",
        unlockLevel = 0,
        element = PetElement.darkness,
        range = SkillRange.basic,
        effect = ConfidenceLossEffect(points = 5.0),
    )

    /** Luz: el daño; en el duelo cada acierto sube la confianza y lo que pasa de 100 es crítico y probabilidad de absorber (ver DuelGame). */
    val lightGlare = PetSkillEntity(
        id = "light_glare",
        name = "Resplandor",
        description = "Disparo de luz: sube tu confianza. Por encima de 100, el golpe es crítico y puede absorber ataques enemigos.",
        unlockLevel = 0,
        element = PetElement.light,
        range = SkillRange.basic,
    )

    /** Tierra: una roca simple y honesta. */
    val earthRock = PetSkillEntity(
        id = "earth_rock",
        name = "Enraizar",
        description = "Disparo de raíces: ganas resistencia.",
        unlockLevel = 0,
        element = PetElement.earth,
        range = SkillRange.basic,
    )

    // --- Habilidades de combate (cuadrícula 8 x 8: elemento x alcance) --------------------
    // Pasivas: las de nivel 1 aplican el efecto de su elemento al chocar y las de nivel 2 son un
    // halo alrededor del pájaro. Activas: las de niveles 2 y 3 son disparos, las de nivel 4 un cono
    // delante del pájaro y las de nivel 5 un golpe en área donde se toca, todas con el efecto
    // básico de su elemento (ver docs/habilidades.md). Las especiales (activas de nivel 6) y
    // algunas pasivas de nivel 2 tienen además su propia lógica ([special]).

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

    // --- Pasivas de nivel 1 (al chocar): el efecto básico de su elemento al tocar al rival ---
    // Las aplica DuelGame.touchEffect a quien choca. No vienen de base: se aprenden en la campaña.
    val fireEmbers = combat(
        "fire_embers", "Brasas",
        "Al chocar con el enemigo, lo quemas.",
        PetElement.fire, SkillRange.touch,
    )
    val airTailwind = combat(
        "air_tailwind", "Viento a favor",
        "Al chocar con el enemigo, le golpeas y ganas velocidad de vuelo y de proyectil.",
        PetElement.air, SkillRange.touch,
    )
    val electricCharge = combat(
        "electric_charge", "Descarga",
        "Al chocar con el enemigo, lo paralizas un instante y ganas velocidad de ataque.",
        PetElement.electric, SkillRange.touch,
    )
    val waterDrench = combat(
        "water_drench", "Enfriar",
        "Al chocar con el enemigo, lo enfrías: vuela y ataca más lento.",
        PetElement.water, SkillRange.touch,
    )
    val earthShell = combat(
        "earth_shell", "Piel de piedra",
        "Al chocar con el enemigo, le golpeas y ganas resistencia.",
        PetElement.earth, SkillRange.touch,
    )
    val lightGleam = combat(
        "light_gleam", "Fulgor",
        "Al chocar con el enemigo, le golpeas con luz y sube tu confianza.",
        PetElement.light, SkillRange.touch,
    )
    val darkGloom = combat(
        "darkness_gloom", "Penumbra",
        "Al chocar con el enemigo, le quitas confianza y retrasas sus recargas.",
        PetElement.darkness, SkillRange.touch,
    )
    val bloodThorns = combat(
        "blood_thorns", "Espinas",
        "Al chocar con el enemigo, le robas vida.",
        PetElement.blood, SkillRange.touch,
    )

    val fireTongues = combat(
        "fire_tongues", "Lenguas de fuego",
        "Lengua de fuego que ondula y deja una estela que también quema. Corto alcance.",
        PetElement.fire, SkillRange.short, TrailWaveSkill(trailBirds = 1.6, hitSize = 1.2),
    )
    // --- Conos (activas de nivel 4): se lanzan delante del pájaro y dan a quien esté dentro; cada
    // elemento tiene su forma y su momento de golpear (ConeSpecial).
    val fireCone = combat(
        "fire_cone", "Deflagración",
        "Te paras y la llama avanza en abanico como una alfombra: quema a quien alcanza el frente.",
        PetElement.fire, SkillRange.cone, FrontConeSkill(frontSeconds = 1.1, lingerSeconds = 0.5, lengthFactor = 0.65),
    )
    val waterCone = combat(
        "water_cone", "Nevada",
        "Te paras y soplas nieve en abanico, que golpea y enfría; a los 2 s estalla el frío y congela a quien siga enfriado.",
        PetElement.water, SkillRange.cone, FrontConeSkill(frontSeconds = 1.3, lingerSeconds = 0.7, frostBurstAt = 2.0, lengthFactor = 1.45),
    )
    val airCone = combat(
        "air_cone", "Corriente infinita",
        "Sin pararte, el aire traza un infinito a tu alrededor: tú sales despedido hacia atrás y el enemigo que toca sigue el flujo.",
        PetElement.air, SkillRange.cone, InfinityWindSkill(lobeFraction = 0.85, gustBirds = 0.55),
    )
    val electricCone = combat(
        "electric_cone", "Tormenta en abanico",
        "Te paras y sueltas rayos que restallan en abanico un rato: paraliza a quien esté dentro.",
        PetElement.electric, SkillRange.cone, StormConeSkill(lengthFactor = 0.92),
    )
    val earthCone = combat(
        "earth_cone", "Perdigonada",
        "Disparas una perdigonada tras otra durante 2 s; cada una sigue al rival, sin salirse del cono de la anterior.",
        PetElement.earth, SkillRange.cone, PelletConeSkill(lengthFactor = 0.85),
    )
    val bloodCone = combat(
        "blood_cone", "Fauces",
        "Te paras y unas fauces espectrales se cierran delante de ti: el mordisco roba vida a quien esté dentro.",
        PetElement.blood, SkillRange.cone, FangsConeSkill(lengthFactor = 1.2),
    )
    val darkCone = combat(
        "darkness_cone", "Zarcillos de oscuridad",
        "Te paras y salen zarcillos de oscuridad serpenteando, cada vez por un sitio: quitan confianza a quien tocan.",
        PetElement.darkness, SkillRange.cone, ShadowTendrilsSkill(reach = 0.9),
    )
    val lightCone = combat(
        "light_cone", "Estallido solar",
        "Te paras y unas líneas de luz avisan del abanico; al momento estalla: golpea a quien esté dentro.",
        PetElement.light, SkillRange.cone, SolarBurstSkill(lengthFactor = 1.2),
    )

    val heatLaser = combat(
        "fire_heat_laser", "Láser de calor",
        "Rayo de calor de largo alcance: quema. Donde choca con el borde, el suelo arde un rato.",
        PetElement.fire, SkillRange.long, HeatLaserSkill(),
    )
    val torch = combat(
        "fire_torch", "Antorcha",
        "Si toca al enemigo, lo quema. Si toca un ataque, estalla y quema a los enemigos cercanos; el ataque sigue.",
        PetElement.fire, SkillRange.defensive,
    )
    val fireTower = combat(
        "fire_tower", "Torre de fuego",
        "Columna de fuego donde apuntas: quema a quien esté en el círculo.",
        PetElement.fire, SkillRange.area,
    )
    val tide = combat(
        "water_tide", "Marea",
        "Ola que avanza ondulando y deja una estela que también enfría. Corto alcance.",
        PetElement.water, SkillRange.short, TrailWaveSkill(trailBirds = 1.6, amplitude = 0.3, wavelength = 1.5, splashBirds = 0.4),
    )
    val iceNeedle = combat(
        "water_ice_needle", "Aguja de hielo",
        "Aguja de hielo de largo alcance: enfría. Al golpear, se parte en dos esquirlas que se clavan en el borde y enfrían sin daño.",
        PetElement.water, SkillRange.long, IceNeedleSkill(),
    )
    val healing = combat(
        "water_healing", "Círculo polar",
        "Si toca al enemigo, lo enfría; si ya estaba enfriado, lo congela: no se mueve medio segundo. Si toca un proyectil, lo congela un momento.",
        PetElement.water, SkillRange.defensive,
    )
    val glaciation = combat(
        "water_glaciation", "Glaciación",
        "Zona helada donde apuntas: enfría a quien esté en el círculo.",
        PetElement.water, SkillRange.area,
    )
    val staticShock = combat(
        "air_static", "Electricidad estática",
        "Si toca al enemigo, lo paraliza un instante. Si toca un ataque, devuelve un rayo hacia donde vino.",
        PetElement.electric, SkillRange.defensive,
    )
    val electricSpark = combat(
        "electric_spark", "Chispazo",
        "Chispa de corto alcance que, al acabar su recorrido, estalla en rayos: paraliza un instante.",
        PetElement.electric, SkillRange.short, SparkBurstSkill(burstRadius = 0.34, hitSize = 0.85),
    )
    val megaspark = combat(
        "air_megaspark", "Megalochispa",
        "Rayo que viaja desde el borde de la pantalla hasta ti: golpea a quien toque y paraliza un instante.",
        PetElement.electric, SkillRange.long, MegasparkSkill,
    )
    val zephyr = combat(
        "air_zephyr", "Céfiro",
        "Si toca al enemigo, le golpea y ganas velocidad. Si toca un ataque, sales despedido al doble de velocidad hacia el otro lado.",
        PetElement.air, SkillRange.defensive,
    )
    val blizzard = combat(
        "air_blizzard", "Ventisca",
        "Remolino que va y vuelve a ti como un bumerán: ganas velocidad.",
        PetElement.air, SkillRange.short, BoomerangSkill(curve = 0.14, startSize = 0.6, peakSize = 1.5, hitSize = 0.92),
    )
    val gale = combat(
        "air_gale", "Vendaval",
        "Remolino que crece un momento donde estás y sale hacia el enemigo, atrayéndolo: ganas velocidad.",
        PetElement.air, SkillRange.long, GaleSkill(),
    )
    val cyclone = combat(
        "air_cyclone", "Ciclón",
        "Golpe de viento en una zona donde apuntas.",
        PetElement.air, SkillRange.area,
    )
    val electricStorm = combat(
        "electric_storm", "Tormenta eléctrica",
        "Tormenta donde apuntas: paraliza a quien esté en el círculo.",
        PetElement.electric, SkillRange.area,
    )
    val tornado = combat(
        "air_tornado", "Tornado",
        "Tornado donde apuntas: atrae al enemigo a su centro.",
        PetElement.air, SkillRange.special, TornadoSkill(),
    )
    val stone = combat(
        "earth_stone", "Roca",
        "Piedra de corto alcance que sale grande y encoge: ganas resistencia.",
        PetElement.earth, SkillRange.short, ShrinkingRockSkill(startSize = 2.3),
    )
    val sand = combat(
        "earth_sand", "Arenal",
        "Puñado de arena: ganas resistencia y ciega al enemigo un instante (falla sus ataques).",
        PetElement.earth, SkillRange.long, SandSkill(),
    )
    val petrify = combat(
        "earth_petrify", "Geomancia",
        "Si toca al enemigo, le golpea y ganas resistencia. Si toca un ataque, lo bloquea.",
        PetElement.earth, SkillRange.defensive, GeomancySkill,
    )
    val bugs = combat(
        "earth_bugs", "Bicho",
        "Bichos que revientan donde apuntas: golpean a quien esté en el círculo.",
        PetElement.earth, SkillRange.area,
    )

    // --- Especiales (activas de nivel 6): una por elemento, cada una con su propia lógica ------------

    val purgatory = combat(
        "fire_purgatory", "Purgatorio",
        "Llamas que rebotan por la arena y queman al enemigo que tocan. Se acumulan.",
        PetElement.fire, SkillRange.special, PurgatorySkill(),
    )
    val chainLightning = combat(
        "air_chain_lightning", "Relámpago en cadena",
        "Orbe que rebota 3 veces y une cada rebote con relámpagos que paralizan.",
        PetElement.electric, SkillRange.special, ChainLightningSkill(),
    )
    val frostTouch = combat(
        "water_frost_touch", "Toque helado",
        "Dos virotes de hielo giran a tu alrededor y enfrían al que tocan. Al lanzarla, salen disparados.",
        PetElement.water, SkillRange.special, FrostTouchSkill(),
    )
    val meteorShower = combat(
        "earth_meteor_shower", "Lluvia de meteoros",
        "Durante unos segundos caen meteoritos al azar por la arena.",
        PetElement.earth, SkillRange.special, MeteorShowerSkill(),
    )

    // --- Sangre: roban vida poco a poco (robo de vida, ver LifeStealEffect) -------------------
    // Colmillo y Hemorragia llevan el efecto básico de la sangre; Encanto carmesí, Amarre y
    // Vampirismo tienen además su propia lógica en el duelo.

    val bloodFang = combat(
        "blood_fang", "Colmillo",
        "Dos colmillos que se trenzan hacia donde estaba el enemigo: roban vida.",
        PetElement.blood, SkillRange.short, HelixSkill(),
    )
    val bloodCharm = combat(
        "blood_charm", "Encanto carmesí",
        "Corazón alado de largo alcance: roba vida y hechiza al enemigo, que vuela hacia ti un momento.",
        PetElement.blood, SkillRange.long, CharmSkill(),
    )
    val bind = combat(
        "blood_bind", "Amarre",
        "Si toca al enemigo, le roba vida. Si toca un ataque, lo atrapa: la mitad del daño vuelve a quien lo lanzó.",
        PetElement.blood, SkillRange.defensive, BindAuraSkill(),
    )
    val hemorrhage = combat(
        "blood_hemorrhage", "Hemorragia",
        "Charco de sangre donde apuntas: roba vida a quien esté en el círculo.",
        PetElement.blood, SkillRange.area,
    )
    val vampirism = combat(
        "blood_vampirism", "Vampirismo",
        "Dos virotes de sangre giran a tu alrededor y roban vida. Al lanzarlos salen disparados; mientras el enemigo siga en tu círculo, el robo no se agota.",
        PetElement.blood, SkillRange.special, VampirismSkill(),
    )

    // --- Oscuridad: van bajando la confianza del enemigo (acumulable y durante el resto del combate) -------
    // y cada golpe lo silencia: retrasa 0,5 s la recarga de todas sus habilidades.
    // Sombra, Orbe oscuro, Pesadilla y Tinieblas llevan el efecto básico de la oscuridad; Pesadilla,
    // Velo y Espectro tienen además su propia lógica en el duelo.

    val darkOrb = combat(
        "darkness_orb", "Orbe oscuro",
        "Dos orbes que se trenzan hacia donde estaba el enemigo: quitan confianza y retrasan sus recargas.",
        PetElement.darkness, SkillRange.short, HelixSkill(hitSize = 0.6),
    )
    val nightmare = combat(
        "darkness_nightmare", "Pesadilla",
        "Murciélago espectral de largo alcance: quita confianza y retrasa sus recargas. Al golpear, vuelve a donde estabas; si lo atrapas, tu siguiente golpe es crítico.",
        PetElement.darkness, SkillRange.long, NightmareSkill,
    )
    val drain = combat(
        "darkness_drain", "Velo",
        "Si toca al enemigo, le quita confianza. Si toca un ataque, estalla y golpea a los enemigos cercanos; al volver, es más grande.",
        PetElement.darkness, SkillRange.defensive, VeilSkill,
    )
    val shadows = combat(
        "darkness_shadows", "Tinieblas",
        "Tinieblas donde apuntas: quitan confianza a quien esté en el círculo.",
        PetElement.darkness, SkillRange.area,
    )
    val darkClone = combat(
        "darkness_clone", "Espectro",
        "Una copia de sombra rebota por la arena hasta tocar al enemigo: le quita confianza.",
        PetElement.darkness, SkillRange.special, DarkCloneSkill(),
    )

    // --- Luz: sus aciertos suben la confianza; el extra sobre 100 absorbe y es crítico (ver DuelGame) ---

    val flash = combat(
        "light_flash", "Destello",
        "Destello de corto alcance que se queda un instante al final y colapsa: sube tu confianza.",
        PetElement.light, SkillRange.short, LingerSkill(lingerSeconds = 0.6, hitSize = 1.2),
    )
    val lightSpear = combat(
        "light_spear", "Lanza de luz",
        "Apunta con un láser que persigue al enemigo y absorbe ataques; al medio segundo dispara un rayo arcoíris que golpea y absorbe con toda su estela.",
        PetElement.light, SkillRange.long, LightBeamSkill(),
    )
    val sacredAura = combat(
        "light_sacred_aura", "Aura sagrada",
        "Si toca al enemigo, le golpea y sube tu confianza. Si toca un ataque con tu confianza por encima de 100, lo absorbe y te cura su daño; si no, sube tu confianza.",
        PetElement.light, SkillRange.defensive, SacredAuraSkill,
    )
    val judgment = combat(
        "light_judgment", "Juicio",
        "Golpe de luz en una zona donde apuntas; borra los ataques enemigos que haya dentro.",
        PetElement.light, SkillRange.area, JudgmentSkill,
    )
    val prism = combat(
        "light_prism", "Prisma",
        "Un prisma a tu alrededor devuelve hasta 3 proyectiles enemigos.",
        PetElement.light, SkillRange.special, PrismSkill(),
    )

    /**
     * La cuadrícula de habilidades: filas fuego, aire, electricidad, agua, tierra, luz, oscuridad y
     * sangre; en cada fila, primero las **pasivas** (nivel 1, al chocar; nivel 2, los halos) y luego
     * las **activas** (niveles 1 a 6), en el orden de SkillRange. Todas las casillas están llenas.
     * La columna de cada una es su [PetSkillEntity.range]; para buscar por columna, [skillAt].
     */
    val combatGrid: List<List<PetSkillEntity>> = listOf(
        listOf(fireEmbers, torch, fireBurn, fireTongues, heatLaser, fireCone, fireTower, purgatory),
        listOf(airTailwind, zephyr, airGust, blizzard, gale, airCone, cyclone, tornado),
        listOf(electricCharge, staticShock, electricBolt, electricSpark, megaspark, electricCone, electricStorm, chainLightning),
        listOf(waterDrench, healing, waterSlow, tide, iceNeedle, waterCone, glaciation, frostTouch),
        listOf(earthShell, petrify, earthRock, stone, sand, earthCone, bugs, meteorShower),
        listOf(lightGleam, sacredAura, lightGlare, flash, lightSpear, lightCone, judgment, prism),
        listOf(darkGloom, drain, darkShade, darkOrb, nightmare, darkCone, shadows, darkClone),
        listOf(bloodThorns, bind, bloodLeech, bloodFang, bloodCharm, bloodCone, hemorrhage, vampirism),
    )

    /**
     * Huecos de habilidad de cada mascota: el **pasivo** ([PASSIVE_SLOT]: solo pasivas), el
     * **automático** ([AUTO_SLOT]: se lanza sola) y el **manual** ([MANUAL_SLOT]: se lanza tocando).
     * Cualquier activa puede ir en cualquiera de los dos últimos; las pasivas, solo en el pasivo.
     */
    const val MAX_EQUIPPED = 3
    const val PASSIVE_SLOT = 0
    const val AUTO_SLOT = 1
    const val MANUAL_SLOT = 2

    /** Si [skill] es pasiva (columnas P1 y P2). */
    fun isPassive(skill: PetSkillEntity): Boolean = skill.range?.isPassive == true

    /**
     * Hueco **por defecto** de [skill], según su columna: el pasivo para las pasivas, el manual para
     * las activas de niveles 4, 5 y 6 (SkillRange.isManual) y el automático para las demás. Lo usan
     * los rivales y el doble toque; el jugador puede poner una activa en el otro hueco de activas.
     */
    fun slotOf(skill: PetSkillEntity): Int = when {
        isPassive(skill) -> PASSIVE_SLOT
        skill.range?.isManual == true -> MANUAL_SLOT
        else -> AUTO_SLOT
    }

    /**
     * Si [skill] puede ir en el hueco [slot]: las pasivas solo en el pasivo y las activas solo en
     * los de activas, sin romper la regla de **una activa por nivel**: no puede haber dos activas
     * equipadas del mismo nivel. La del otro hueco, si es del mismo nivel, se quita al equiparla
     * (GameRules.equipSkill). Con el automático vacío se lanza la básica, que cuenta como la de
     * nivel 1: en el hueco manual solo cabe una de nivel 1 si el automático lleva una de otro
     * nivel, o si es esa misma básica (entonces es una sola habilidad).
     */
    fun fitsInSlot(skills: PetProgressionEntity, skill: PetSkillEntity, slot: Int): Boolean {
        if (isPassive(skill) != (slot == PASSIVE_SLOT)) return false
        if (slot != MANUAL_SLOT || skill.range != SkillRange.basic) return true
        val auto = combatSkill(skills.autoSkillId) ?: return skill == basicAttackFor(skills)
        return auto != skill && auto.range != SkillRange.basic
    }

    /** La equipada en el otro hueco de activas que se quitaría al poner [skill] en [slot] (la del mismo nivel), o null. */
    fun replacedBy(skills: PetProgressionEntity, skill: PetSkillEntity, slot: Int): PetSkillEntity? {
        if (slot == PASSIVE_SLOT) return null
        val other = combatSkill(if (slot == AUTO_SLOT) skills.manualSkillId else skills.autoSkillId) ?: return null
        return other.takeIf { it != skill && it.range == skill.range }
    }

    /** En qué hueco lleva [skill] la mascota (null si no la lleva). */
    fun equippedSlot(skills: PetProgressionEntity, skill: PetSkillEntity): Int? = when (skill.id) {
        skills.passiveSkillId -> PASSIVE_SLOT
        skills.autoSkillId -> AUTO_SLOT
        skills.manualSkillId -> MANUAL_SLOT
        else -> null
    }

    val combatSkills: List<PetSkillEntity> = combatGrid.flatten()

    /** La habilidad de la fila [row] en la columna [range], o null si esa casilla está vacía. */
    fun skillAt(row: List<PetSkillEntity>, range: SkillRange): PetSkillEntity? = row.firstOrNull { it.range == range }

    /** Habilidad de combate por id (null si no existe). */
    fun combatSkill(id: String?): PetSkillEntity? = combatSkills.firstOrNull { it.id == id }

    /**
     * Qué habilidades puede equipar y usar según el modo de la partida: en el de pruebas (o sin
     * elegir), todas; en la partida normal, solo las que conoce ([knows]).
     */
    fun canEquip(skills: PetProgressionEntity, skill: PetSkillEntity, mode: GameMode? = GameMode.test): Boolean =
        mode != GameMode.normal || knows(skills, skill)

    /** Sus tipos: el primario (su elemento) y los secundarios. */
    fun typesOf(skills: PetProgressionEntity): List<PetElement> = listOf(skills.element) + skills.secondaryElements

    /** Si [skill] es de uno de sus tipos (la puede aprender en la partida normal). */
    fun isOfItsTypes(skills: PetProgressionEntity, skill: PetSkillEntity): Boolean = skill.element in typesOf(skills)

    /**
     * Partida normal: si la conoce. La básica de su tipo primario, siempre; las demás (también
     * las pasivas), si las ha aprendido.
     */
    fun knows(skills: PetProgressionEntity, skill: PetSkillEntity): Boolean =
        skill == basicAttackFor(skills) ||
            (skill.id in skills.learnedSkillIds && isOfItsTypes(skills, skill))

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

    /** Todo lo que una mascota podría llegar a aprender, desbloqueado o no (las de su elemento). */
    fun allFor(
        species: PetSpecies,
        skills: PetProgressionEntity,
        elementTable: Map<PetElement, List<PetSkillEntity>> = byElement,
    ): List<PetSkillEntity> = elementTable[skills.element].orEmpty()

    /** Habilidades ya disponibles en el nivel actual de la mascota. */
    fun unlockedFor(
        species: PetSpecies,
        skills: PetProgressionEntity,
        elementTable: Map<PetElement, List<PetSkillEntity>> = byElement,
    ) = allFor(species, skills, elementTable).filter { skills.level >= it.unlockLevel }

    /** La básica del elemento de la mascota: la automática si no tiene ninguna equipada en ese hueco. */
    fun basicAttackFor(skills: PetProgressionEntity): PetSkillEntity = byElement.getValue(skills.element).first()

    /** Pasivas de nivel 1 (al chocar) de cada elemento. */
    val touchByElement: Map<PetElement, PetSkillEntity> = combatGrid.associate { row -> row.first().element!! to row.first() }

    /** Sus habilidades activas equipadas, en orden de hueco: la automática (si tiene) y luego la manual (si tiene). */
    fun equippedFor(skills: PetProgressionEntity): List<PetSkillEntity> =
        listOfNotNull(combatSkill(skills.autoSkillId), combatSkill(skills.manualSkillId))

    /** La pasiva que lleva al duelo: la equipada en el hueco pasivo (sin ella, ninguna). */
    fun passiveSkillFor(skills: PetProgressionEntity): PetSkillEntity? = combatSkill(skills.passiveSkillId)

    /** La que se lanza sola en el duelo: la equipada en el hueco automático o, si no, la básica. */
    fun autoSkillFor(skills: PetProgressionEntity): PetSkillEntity =
        combatSkill(skills.autoSkillId) ?: basicAttackFor(skills)

    /** La que el jugador lanza tocando la pantalla en el duelo (null si el hueco manual está vacío). */
    fun manualSkillFor(skills: PetProgressionEntity): PetSkillEntity? = combatSkill(skills.manualSkillId)

    /**
     * Con qué ataca una mascota en el modo defensa: sus activas equipadas, por turnos (cada ataque,
     * la siguiente); sin ninguna, la básica de su elemento. Las pasivas no cuentan.
     */
    fun attacksFor(skills: PetProgressionEntity): List<PetSkillEntity> =
        equippedFor(skills).ifEmpty { listOf(basicAttackFor(skills)) }
}
