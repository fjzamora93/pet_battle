package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.BindAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.CharmSkill
import com.petbattle.shared_features.pet_skills.domain.entities.GaleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.NightmareSkill
import com.petbattle.shared_features.pet_skills.domain.entities.LightBeamSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.LifeStealEffect
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SpectralArmySkill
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
 * activa de nivel 1), y la lleva ya equipada ([withBasicEquipped]). Las pasivas no vienen de base: se aprenden en la campaña (la pasiva 1, en
 * los jefes de nivel 1: ver CampaignCatalog.teaches). Las tablas de tipo y de especie+tipo siguen vacías.
 */
object PetSkillsCatalog {
    /**
     * Tamaño de la partícula y de la zona de golpe de algunas activas, por id (ajuste de balance
     * por simulación; ver docs/simulaciones/README.md). Las que no están, × 1.
     */
    private val HIT_SIZES: Map<String, Double> = mapOf(
        "air_gust" to 1.1,
        "darkness_shade" to 0.85,
        "electric_bolt" to 1.1,
        "water_tide" to 1.3,
        "light_flash" to 0.85,
        "darkness_orb" to 0.85,
        "blood_fang" to 1.1,
        "fire_tongues" to 0.9,
        "earth_stone" to 1.05,
    )

    private fun sizeOf(id: String) = HIT_SIZES[id] ?: 1.0

    /**
     * Velocidad del proyectil de las básicas (activa 1), por id (ajuste de balance por simulación).
     * Las que no están, × 1.
     */
    private val SPEEDS: Map<String, Double> = mapOf(
    )

    private fun speedOf(id: String) = SPEEDS[id] ?: 1.0

    /** Fuego: el daño del golpe como quemadura de 3 s; si ya ardía, la quemadura estalla de golpe. */
    val fireBurn = PetSkillEntity(
        id = "fire_burn",
        name = "Bola de fuego",
        description = "Bola de fuego. Aplica quemadura.\nCombustión: si el objetivo ya arde, el daño restante se inflige de inmediato.",
        unlockLevel = 0,
        element = PetElement.fire,
        range = SkillRange.basic,
        hitSize = sizeOf("fire_burn"),
        speedFactor = speedOf("fire_burn"),
        effect = BurnEffect(damageMultiplier = 1.0, seconds = 3.0),
    )

    /** Agua: ralentiza al objetivo. */
    val waterSlow = PetSkillEntity(
        id = "water_slow",
        name = "Disparo de agua",
        description = "Disparo de agua.\nEnfriado: reduce la velocidad de vuelo y de ataque del objetivo.",
        unlockLevel = 0,
        element = PetElement.water,
        range = SkillRange.basic,
        hitSize = sizeOf("water_slow"),
        speedFactor = speedOf("water_slow"),
        effect = SlowEffect(speedFactor = 0.7, seconds = 3.0),
    )

    /** Aire: al disparar sale despedido hacia atrás quien dispara. */
    val airGust = PetSkillEntity(
        id = "air_gust",
        name = "Ráfaga",
        description = "Disparo de viento con retroceso. Cada acierto aumenta la velocidad de vuelo y de proyectil.",
        unlockLevel = 0,
        element = PetElement.air,
        range = SkillRange.basic,
        hitSize = sizeOf("air_gust"),
        speedFactor = speedOf("air_gust"),
        effect = KnockbackEffect(distance = 30.0),
    )

    /** Electricidad: el daño y una parálisis muy breve. */
    val electricBolt = PetSkillEntity(
        id = "electric_bolt",
        name = "Rayo",
        description = "Disparo eléctrico. Paraliza brevemente al objetivo; cada acierto aumenta la velocidad de ataque.",
        unlockLevel = 0,
        element = PetElement.electric,
        range = SkillRange.basic,
        hitSize = sizeOf("electric_bolt"),
        speedFactor = speedOf("electric_bolt"),
        effect = ParalyzeEffect(seconds = 0.2),
    )

    /** Sangre: el daño de un golpe en ticks, como el fuego, y quien golpea se cura una parte de cada tick (50 %, +5 % por acierto). */
    val bloodLeech = PetSkillEntity(
        id = "blood_leech",
        name = "Sangría",
        description = "Disparo de sangre. Roba vida de forma progresiva.",
        unlockLevel = 0,
        element = PetElement.blood,
        range = SkillRange.basic,
        hitSize = sizeOf("blood_leech"),
        speedFactor = speedOf("blood_leech"),
        effect = LifeStealEffect,
    )

    /**
     * Oscuridad: deja la marca de oscuridad, le baja un poco la confianza (la probabilidad de acertar) mientras dure
     * la marca y lo silencia 0,5 s.
     */
    val darkShade = PetSkillEntity(
        id = "darkness_shade",
        name = "Sombra",
        description = "Disparo de sombra. Marca al objetivo, reduce su confianza y retrasa sus recargas.",
        unlockLevel = 0,
        element = PetElement.darkness,
        range = SkillRange.basic,
        hitSize = sizeOf("darkness_shade"),
        speedFactor = speedOf("darkness_shade"),
        effect = ConfidenceLossEffect(points = 5.0),
    )

    /** Luz: el daño; en el duelo cada acierto sube la confianza y lo que pasa de 100 es crítico y probabilidad de absorber (ver DuelGame). */
    val lightGlare = PetSkillEntity(
        id = "light_glare",
        name = "Resplandor",
        description = "Disparo de luz. Aumenta la confianza; por encima de 100, el siguiente golpe de luz es crítico y puede absorber ataques enemigos.",
        unlockLevel = 0,
        element = PetElement.light,
        range = SkillRange.basic,
        hitSize = sizeOf("light_glare"),
        speedFactor = speedOf("light_glare"),
    )

    /** Tierra: una roca simple y honesta. */
    val earthRock = PetSkillEntity(
        id = "earth_rock",
        name = "Enraizar",
        description = "Disparo de raíces. Cada acierto aumenta la resistencia.",
        unlockLevel = 0,
        element = PetElement.earth,
        range = SkillRange.basic,
        hitSize = sizeOf("earth_rock"),
        speedFactor = speedOf("earth_rock"),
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
        hitSize = sizeOf(id),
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
        "Al chocar con el enemigo, aplica quemadura.",
        PetElement.fire, SkillRange.touch,
    )
    val airTailwind = combat(
        "air_tailwind", "Viento a favor",
        "Al chocar con el enemigo, lo golpea y aumenta la velocidad de vuelo y de proyectil.",
        PetElement.air, SkillRange.touch,
    )
    val electricCharge = combat(
        "electric_charge", "Descarga",
        "Al chocar con el enemigo, lo paraliza brevemente y aumenta la velocidad de ataque.",
        PetElement.electric, SkillRange.touch,
    )
    val waterDrench = combat(
        "water_drench", "Enfriar",
        "Al chocar con el enemigo, aplica enfriado: reduce su velocidad de vuelo y de ataque.",
        PetElement.water, SkillRange.touch,
    )
    val earthShell = combat(
        "earth_shell", "Piel de piedra",
        "Al chocar con el enemigo, lo golpea y aumenta la resistencia.",
        PetElement.earth, SkillRange.touch,
    )
    val lightGleam = combat(
        "light_gleam", "Fulgor",
        "Al chocar con el enemigo, lo golpea con luz y aumenta la confianza.",
        PetElement.light, SkillRange.touch,
    )
    val darkGloom = combat(
        "darkness_gloom", "Penumbra",
        "Al chocar con el enemigo, retrasa sus recargas y, si está marcado, reduce su confianza.",
        PetElement.darkness, SkillRange.touch,
    )
    val bloodThorns = combat(
        "blood_thorns", "Espinas",
        "Al chocar con el enemigo, le roba vida.",
        PetElement.blood, SkillRange.touch,
    )

    val fireTongues = combat(
        "fire_tongues", "Lenguas de fuego",
        "Lengua de fuego ondulante de corto alcance. Deja una estela que también quema.",
        PetElement.fire, SkillRange.short, TrailWaveSkill(trailBirds = 1.6, hitSize = 1.2),
    )
    // --- Conos (activas de nivel 4): se lanzan delante del pájaro y dan a quien esté dentro; cada
    // elemento tiene su forma y su momento de golpear (ConeSpecial).
    val fireCone = combat(
        "fire_cone", "Deflagración",
        "Un frente de llamas recorre el cono y quema a los enemigos que alcanza.",
        PetElement.fire, SkillRange.cone, FrontConeSkill(frontSeconds = 1.1, lingerSeconds = 0.5, lengthFactor = 0.75),
    )
    val waterCone = combat(
        "water_cone", "Nevada",
        "Canaliza y lanza una nevada en cono que golpea y enfría. A los 2 s el frío estalla y congela a los enemigos ya enfriados.",
        PetElement.water, SkillRange.cone, FrontConeSkill(frontSeconds = 1.3, lingerSeconds = 0.7, frostBurstAt = 2.0, lengthFactor = 1.45),
    )
    val airCone = combat(
        "air_cone", "Corriente infinita",
        "Una ráfaga traza un infinito alrededor del lanzador, que sale despedido hacia atrás; el enemigo alcanzado es arrastrado por el flujo.",
        PetElement.air, SkillRange.cone, InfinityWindSkill(lobeFraction = 0.85, gustBirds = 0.55),
    )
    val electricCone = combat(
        "electric_cone", "Tormenta en abanico",
        "Canaliza y lanza rayos en cono que paralizan a los enemigos alcanzados.",
        PetElement.electric, SkillRange.cone, StormConeSkill(lengthFactor = 1.05),
    )
    val earthCone = combat(
        "earth_cone", "Perdigonada",
        "Canaliza y dispara perdigonadas durante 2 s; cada una se dirige al enemigo sin salir del cono de la anterior.",
        PetElement.earth, SkillRange.cone, PelletConeSkill(lengthFactor = 0.85),
    )
    val bloodCone = combat(
        "blood_cone", "Fauces",
        "Canaliza y unas garras espectrales desgarran el cono: roban vida a los enemigos que estén dentro. Si ya sufren robo de vida, lo consumen de inmediato.",
        PetElement.blood, SkillRange.cone, FangsConeSkill(lengthFactor = 1.2),
    )
    val darkCone = combat(
        "darkness_cone", "Zarcillos de oscuridad",
        "Zarcillos de oscuridad sinuosos que reducen la confianza de los enemigos que tocan. Se abren más con cada golpe de oscuridad acumulado en el enemigo.",
        PetElement.darkness, SkillRange.cone, ShadowTendrilsSkill(reach = 0.9),
    )
    val lightCone = combat(
        "light_cone", "Estallido solar",
        "Canaliza mientras unas líneas de luz marcan el cono; después estalla y golpea a los enemigos que estén dentro.",
        PetElement.light, SkillRange.cone, SolarBurstSkill(lengthFactor = 1.2),
    )

    val heatLaser = combat(
        "fire_heat_laser", "Láser de calor",
        "Rayo de calor de largo alcance que quema. Al chocar con el borde de la pantalla, prende el suelo durante unos segundos.",
        PetElement.fire, SkillRange.long, HeatLaserSkill(),
    )
    val torch = combat(
        "fire_torch", "Antorcha",
        "Al tocar al enemigo, lo quema. Al tocar un ataque, estalla y quema a los enemigos cercanos; el ataque continúa.",
        PetElement.fire, SkillRange.defensive,
    )
    val fireTower = combat(
        "fire_tower", "Torre de fuego",
        "Columna de fuego en el punto elegido: estalla y quema a los enemigos dentro del círculo. Poco después, una réplica en la mitad del círculo con el doble de daño.",
        PetElement.fire, SkillRange.area,
    )
    val tide = combat(
        "water_tide", "Marea",
        "Ola ondulante de corto alcance. Deja una estela que también enfría.",
        PetElement.water, SkillRange.short, TrailWaveSkill(trailBirds = 1.6, amplitude = 0.3, wavelength = 1.5, splashBirds = 0.4),
    )
    val iceNeedle = combat(
        "water_ice_needle", "Aguja de hielo",
        "Aguja de hielo de largo alcance que enfría. Al impactar se divide en dos esquirlas que se clavan en el borde y enfrían al contacto, sin causar daño.",
        PetElement.water, SkillRange.long, IceNeedleSkill(),
    )
    val healing = combat(
        "water_healing", "Círculo polar",
        "Al tocar al enemigo, lo enfría; si ya estaba enfriado, lo congela. Al tocar un proyectil, lo congela brevemente.",
        PetElement.water, SkillRange.defensive,
    )
    val glaciation = combat(
        "water_glaciation", "Anillo de hielo",
        "Anillo de hielo en el punto elegido: golpea y enfría a los enemigos dentro del círculo al aparecer y otra vez a los 2 s. Congela a quien ya estuviera enfriado.",
        PetElement.water, SkillRange.area,
    )
    val staticShock = combat(
        "air_static", "Electricidad estática",
        "Al tocar al enemigo, lo paraliza brevemente. Al tocar un ataque, devuelve un rayo hacia su origen.",
        PetElement.electric, SkillRange.defensive,
    )
    val electricSpark = combat(
        "electric_spark", "Chispazo",
        "Chispa de corto alcance que estalla en rayos al final de su recorrido. Paraliza brevemente.",
        PetElement.electric, SkillRange.short, SparkBurstSkill(burstRadius = 0.34, hitSize = 0.85),
    )
    val megaspark = combat(
        "air_megaspark", "Megalochispa",
        "Rayo que recorre la pantalla desde el borde hasta el lanzador: golpea y paraliza brevemente a quien toque.",
        PetElement.electric, SkillRange.long, MegasparkSkill,
    )
    val zephyr = combat(
        "air_zephyr", "Céfiro",
        "Al tocar al enemigo, lo golpea y aumenta la velocidad. Al tocar un ataque, impulsa al lanzador en dirección opuesta al doble de velocidad.",
        PetElement.air, SkillRange.defensive,
    )
    val blizzard = combat(
        "air_blizzard", "Ventisca",
        "Remolino que va y vuelve como un bumerán. Aumenta la velocidad.",
        PetElement.air, SkillRange.short, BoomerangSkill(curve = 0.14, startSize = 0.6, peakSize = 1.5, hitSize = 0.92),
    )
    val gale = combat(
        "air_gale", "Vendaval",
        "Remolino que crece junto al lanzador y sale hacia el enemigo, atrayéndolo. Aumenta la velocidad.",
        PetElement.air, SkillRange.long, GaleSkill(),
    )
    // Antes, Ciclón: conserva su id, que es el de las partidas guardadas y el de sus imágenes.
    val butterflies = combat(
        "air_cyclone", "Mariposas",
        "Remolino de mariposas en el punto elegido: golpea a los enemigos durante 2 s y los distrae, cambiando su dirección con cada golpe.",
        PetElement.air, SkillRange.area,
    )
    val electricStorm = combat(
        "electric_storm", "Tormenta eléctrica",
        "Rayo en el punto elegido: estalla y paraliza a los enemigos dentro del círculo. Poco después, una réplica en la mitad del círculo con el doble de daño.",
        PetElement.electric, SkillRange.area,
    )
    val tornado = combat(
        "air_tornado", "Tornado",
        "Tornado en el punto elegido: atrae al enemigo hacia su centro.",
        PetElement.air, SkillRange.special, TornadoSkill(),
    )
    val stone = combat(
        "earth_stone", "Roca",
        "Piedra de corto alcance que sale grande y encoge al avanzar. Aumenta la resistencia.",
        PetElement.earth, SkillRange.short, ShrinkingRockSkill(startSize = 2.3),
    )
    val sand = combat(
        "earth_sand", "Arenal",
        "Puñado de arena que aumenta la resistencia. Al avanzar se abre: su zona de golpe crece y su daño disminuye.",
        PetElement.earth, SkillRange.long, SandSkill(),
    )
    val petrify = combat(
        "earth_petrify", "Geomancia",
        "Al tocar al enemigo, lo golpea y aumenta la resistencia. Al tocar un ataque, lo bloquea.",
        PetElement.earth, SkillRange.defensive, GeomancySkill,
    )
    /** Conserva el id de la que había antes (Parásito): las partidas la siguen teniendo. */
    val runeCircle = combat(
        "earth_bugs", "Círculo de runas",
        "Un círculo de piedras en el punto elegido durante 2 s: golpea a quien queda dentro y no lo deja salir. Quien choca desde fuera rebota y recibe la mitad del daño.",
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
        "Dos virotes de hielo orbitan alrededor del lanzador y enfrían al que tocan. Al lanzar la habilidad, salen hacia el punto elegido.",
        PetElement.water, SkillRange.special, FrostTouchSkill(),
    )
    val meteorShower = combat(
        "earth_meteor_shower", "Lluvia de meteoros",
        "Durante unos segundos caen meteoritos en puntos aleatorios de la arena.",
        PetElement.earth, SkillRange.special, MeteorShowerSkill(),
    )

    // --- Sangre: roban vida poco a poco (robo de vida, ver LifeStealEffect) -------------------
    // Colmillo y Hemorragia llevan el efecto básico de la sangre; Encanto carmesí, Amarre y
    // Vampirismo tienen además su propia lógica en el duelo.

    val bloodFang = combat(
        "blood_fang", "Colmillo",
        "Dos colmillos que avanzan trenzados hacia la posición del enemigo. Roban vida.",
        PetElement.blood, SkillRange.short, HelixSkill(),
    )
    val bloodCharm = combat(
        "blood_charm", "Encanto carmesí",
        "Corazón alado de largo alcance: roba vida y hechiza al enemigo, que vuela brevemente hacia el lanzador.",
        PetElement.blood, SkillRange.long, CharmSkill(),
    )
    val bind = combat(
        "blood_bind", "Amarre",
        "Al tocar al enemigo, le roba vida. Al tocar un ataque, lo atrapa y devuelve la mitad del daño a quien lo lanzó.",
        PetElement.blood, SkillRange.defensive, BindAuraSkill(),
    )
    val hemorrhage = combat(
        "blood_hemorrhage", "Hemorragia",
        "Charco de sangre en el punto elegido: roba vida a los enemigos dentro del círculo.",
        PetElement.blood, SkillRange.area,
    )
    val vampirism = combat(
        "blood_vampirism", "Vampirismo",
        "Dos virotes de sangre orbitan alrededor del lanzador y roban vida. Al lanzar la habilidad, salen hacia el punto elegido; mientras el enemigo siga dentro del círculo, el robo no se agota.",
        PetElement.blood, SkillRange.special, VampirismSkill(),
    )

    // --- Oscuridad: sus activas dejan la marca de oscuridad y, mientras dura, van bajando la confianza del
    // enemigo; golpear a uno ya marcado suelta un pájaro oscuro (ver DuelGame.darkHit) -------
    // y cada golpe lo silencia: retrasa 0,5 s la recarga de todas sus habilidades.
    // Sombra, Orbe oscuro, Pesadilla y Tinieblas llevan el efecto básico de la oscuridad; Pesadilla,
    // Velo y Ejército espectral tienen además su propia lógica en el duelo.

    val darkOrb = combat(
        "darkness_orb", "Orbe oscuro",
        "Dos orbes que avanzan trenzados hacia la posición del enemigo. Reducen su confianza y retrasan sus recargas.",
        PetElement.darkness, SkillRange.short, HelixSkill(hitSize = 0.6),
    )
    val nightmare = combat(
        "darkness_nightmare", "Pesadilla",
        "Murciélago espectral de largo alcance: reduce la confianza y retrasa las recargas. Tras golpear, regresa hacia el lanzador; si lo atrapa, su siguiente golpe es crítico.",
        PetElement.darkness, SkillRange.long, NightmareSkill,
    )
    val drain = combat(
        "darkness_drain", "Velo",
        "Al tocar a un enemigo marcado, reduce su confianza. Al tocar un ataque, estalla y golpea a los enemigos cercanos; al reactivarse, es más grande.",
        PetElement.darkness, SkillRange.defensive, VeilSkill,
    )
    val shadows = combat(
        "darkness_shadows", "Tinieblas",
        "Tinieblas en el punto elegido: reducen la confianza de los enemigos dentro del círculo.",
        PetElement.darkness, SkillRange.area,
    )
    // Conserva el id de cuando era el Espectro (está en las partidas guardadas y en sus imágenes y sonido).
    val spectralArmy = combat(
        "darkness_clone", "Ejército espectral",
        "Durante 5 segundos invoca tantos pájaros oscuros como hayas soltado en el combate. Sin ninguno, lanza una Pesadilla.",
        PetElement.darkness, SkillRange.special, SpectralArmySkill(),
    )

    // --- Luz: sus aciertos suben la confianza; el extra sobre 100 absorbe y es crítico (ver DuelGame) ---

    val flash = combat(
        "light_flash", "Destello",
        "Destello de corto alcance que se detiene al final de su recorrido y colapsa. Aumenta la confianza.",
        PetElement.light, SkillRange.short, LingerSkill(lingerSeconds = 0.6, hitSize = 1.2),
    )
    val lightSpear = combat(
        "light_spear", "Lanza de luz",
        "Un láser sigue al enemigo y absorbe ataques; a los 0,5 s dispara un rayo arcoíris que golpea y absorbe con toda su estela.",
        PetElement.light, SkillRange.long, LightBeamSkill(),
    )
    val sacredAura = combat(
        "light_sacred_aura", "Aura sagrada",
        "Al tocar al enemigo, lo golpea y aumenta la confianza. Al tocar un ataque con la confianza por encima de 100, lo absorbe y cura su daño; si no, aumenta la confianza.",
        PetElement.light, SkillRange.defensive, SacredAuraSkill,
    )
    val judgment = combat(
        "light_judgment", "Juicio",
        "Golpe de luz en el punto elegido; elimina los ataques enemigos que haya dentro.",
        PetElement.light, SkillRange.area, JudgmentSkill,
    )
    val prism = combat(
        "light_prism", "Prisma",
        "Un prisma alrededor del lanzador devuelve hasta 3 proyectiles enemigos.",
        PetElement.light, SkillRange.special, PrismSkill(),
    )

    /**
     * La cuadrícula de habilidades: filas en el orden en que se aprenden en la campaña (fuego, aire,
     * agua, tierra, electricidad, luz, oscuridad y sangre); en cada fila, primero las **pasivas** (nivel 1, al chocar; nivel 2, los halos) y luego
     * las **activas** (niveles 1 a 6), en el orden de SkillRange. Todas las casillas están llenas.
     * La columna de cada una es su [PetSkillEntity.range]; para buscar por columna, [skillAt].
     */
    val combatGrid: List<List<PetSkillEntity>> = listOf(
        listOf(fireEmbers, torch, fireBurn, fireTongues, heatLaser, fireCone, fireTower, purgatory),
        listOf(airTailwind, zephyr, airGust, blizzard, gale, airCone, butterflies, tornado),
        listOf(waterDrench, healing, waterSlow, tide, iceNeedle, waterCone, glaciation, frostTouch),
        listOf(earthShell, petrify, earthRock, stone, sand, earthCone, runeCircle, meteorShower),
        listOf(electricCharge, staticShock, electricBolt, electricSpark, megaspark, electricCone, electricStorm, chainLightning),
        listOf(lightGleam, sacredAura, lightGlare, flash, lightSpear, lightCone, judgment, prism),
        listOf(darkGloom, drain, darkShade, darkOrb, nightmare, darkCone, shadows, spectralArmy),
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
     * Si [skill] puede ir en el hueco [slot]: las pasivas solo en el pasivo y las activas en
     * cualquiera de los dos de activas, de cualquier nivel (pueden ir dos del mismo nivel: cada
     * una tiene su propia recarga).
     */
    @Suppress("UNUSED_PARAMETER")
    fun fitsInSlot(skills: PetProgressionEntity, skill: PetSkillEntity, slot: Int): Boolean =
        isPassive(skill) == (slot == PASSIVE_SLOT)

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

    /** El nivel más alto de activa que se puede usar de un elemento secundario: la de nivel 6 es solo del primario. */
    const val MAX_SECONDARY_LEVEL = 5

    /**
     * Si puede llegar a usar [skill] quien tiene [element] de primario y [secondary] de secundarios: todas las de su
     * primario y, de los secundarios, las pasivas y las activas hasta el nivel [secondaryMaxLevel].
     */
    fun canEverUse(element: PetElement, secondary: List<PetElement>, secondaryMaxLevel: Int, skill: PetSkillEntity): Boolean =
        skill.element == element ||
            (skill.element in secondary && (isPassive(skill) || (skill.range?.level ?: 0) <= minOf(secondaryMaxLevel, MAX_SECONDARY_LEVEL)))

    /** Si la mascota puede llegar a aprender y usar [skill] en la partida normal. */
    fun canEverUse(skills: PetProgressionEntity, skill: PetSkillEntity): Boolean =
        canEverUse(skills.element, skills.secondaryElements, skills.secondaryMaxLevel, skill)

    /**
     * El estado de [skill] para la mascota (SkillStatus). [discovered]: las que conoce alguna de tus mascotas
     * (null: todas a la vista). En el modo de pruebas están todas descubiertas y aprendidas, pero se sigue viendo cuáles
     * no podría usar nunca en la partida normal.
     */
    fun statusFor(skills: PetProgressionEntity, skill: PetSkillEntity, mode: GameMode?, discovered: Set<PetSkillEntity>? = null): SkillStatus {
        val usable = canEverUse(skills, skill)
        if (mode != GameMode.normal) return if (usable) SkillStatus.unlocked else SkillStatus.disabled
        return when {
            knows(skills, skill) -> SkillStatus.unlocked
            discovered != null && skill !in discovered -> if (usable) SkillStatus.undiscovered else SkillStatus.undiscoveredDisabled
            usable -> SkillStatus.locked
            else -> SkillStatus.disabled
        }
    }

    /** Si [skill] es de uno de sus tipos (aunque pase de su tope: ver [canEverUse]). */
    fun isOfItsTypes(skills: PetProgressionEntity, skill: PetSkillEntity): Boolean = skill.element in typesOf(skills)

    /**
     * Partida normal: si la conoce. La básica de su tipo primario, siempre; las demás (también
     * las pasivas), si las ha aprendido y puede usarlas ([canEverUse]).
     */
    fun knows(skills: PetProgressionEntity, skill: PetSkillEntity): Boolean =
        skill == basicAttackFor(skills) ||
            (skill.id in skills.learnedSkillIds && canEverUse(skills, skill))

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

    /** [skills] con la básica de su elemento en el hueco automático si está vacío (y no la lleva en el manual). */
    fun withBasicEquipped(skills: PetProgressionEntity): PetProgressionEntity {
        val basic = basicAttackFor(skills).id
        return if (skills.autoSkillId != null || skills.manualSkillId == basic) skills else skills.copy(autoSkillId = basic)
    }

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
}
