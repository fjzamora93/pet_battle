package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.BindAuraSkill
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
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ParalyzeEffect
import com.petbattle.shared_features.pet_skills.domain.entities.TornadoSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_skills.domain.entities.SlowEffect
import com.petbattle.shared_features.pet_skills.domain.entities.GeomancySkill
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
        name = "Llamarada",
        description = "Quema al enemigo: el daño de un golpe en 12 ticks de 0,25 s (3 s); cada acierto de fuego añade un tick a las siguientes. Si ya estaba ardiendo, estalla en llamas: le quita de golpe lo que le quedaba más toda la quemadura nueva, y suma 2 ticks en vez de 1.",
        unlockLevel = 0,
        element = PetElement.fire,
        range = SkillRange.basic,
        effect = BurnEffect(damageMultiplier = 1.0, seconds = 3.0),
    )

    /** Agua: ralentiza al objetivo. */
    val waterSlow = PetSkillEntity(
        id = "water_slow",
        name = "Marea",
        description = "Empapa al enemigo: vuela y ataca un 30% más lento, y se le va pasando poco a poco en 3 s en ticks de 0,25 s (+0,25 s por cada acierto de agua anterior). Se acumula: un mojado nuevo suma su freno al que le quedaba (hasta −50 %) y su tiempo al que faltaba.",
        unlockLevel = 0,
        element = PetElement.water,
        range = SkillRange.basic,
        effect = SlowEffect(speedFactor = 0.7, seconds = 3.0),
    )

    /** Aire: en el duelo, al disparar sale despedido hacia atrás quien dispara; en defensa, empuja al objetivo por su camino. */
    val airGust = PetSkillEntity(
        id = "air_gust",
        name = "Ráfaga",
        description = "Al disparar, sales despedido hacia atrás (en defensa, empuja al enemigo). Cada golpe sube tu velocidad de vuelo y la de tus disparos de aire durante el resto del combate.",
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

    /** Sangre: el daño de un golpe en ticks, como el fuego, y quien golpea se cura una parte de cada tick (50 %, +5 % por acierto). */
    val bloodLeech = PetSkillEntity(
        id = "blood_leech",
        name = "Sangría",
        description = "Le roba vida al enemigo: el daño de un golpe en 12 ticks de 0,25 s (3 s), y te curas el 50 % de cada tick (+5 % con cada acierto siguiente, sin tope). Cada acierto de sangre añade un tick a los siguientes. Se acumula: un robo nuevo suma lo que le quedaba al anterior.",
        unlockLevel = 0,
        element = PetElement.blood,
        range = SkillRange.basic,
        effect = LifeStealEffect,
    )

    /** Oscuridad: le baja un poco la confianza (la probabilidad de acertar) durante el resto del combate y lo silencia 0,5 s. */
    val darkShade = PetSkillEntity(
        id = "darkness_shade",
        name = "Sombra",
        description = "Golpe que le quita al enemigo 5 puntos de confianza durante el resto del combate (se acumula, hasta −80%) y retrasa 0,5 s la recarga de todas sus habilidades.",
        unlockLevel = 0,
        element = PetElement.darkness,
        range = SkillRange.basic,
        effect = ConfidenceLossEffect(points = 5.0),
    )

    /** Luz: el daño; en el duelo cada acierto sube la confianza y lo que pasa de 100 es crítico y probabilidad de absorber (ver DuelGame). */
    val lightGlare = PetSkillEntity(
        id = "light_glare",
        name = "Resplandor",
        description = "Golpe de luz. Cada acierto sube tu confianza; por encima de 100, el siguiente golpe es crítico y puede absorber ataques enemigos: el proyectil suma la mitad de su daño y crece un 50 %.",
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
        "Pasiva. Al chocar con el enemigo, le das un golpe de fuego: una quemadura como la de un acierto.",
        PetElement.fire, SkillRange.touch,
    )
    val airTailwind = combat(
        "air_tailwind", "Viento a favor",
        "Pasiva. Al chocar con el enemigo, le das un golpe de aire: daño, y sube tu velocidad de vuelo y la de tus disparos de aire.",
        PetElement.air, SkillRange.touch,
    )
    val electricCharge = combat(
        "electric_charge", "Descarga",
        "Pasiva. Al chocar con el enemigo, le das un golpe eléctrico: daño, parálisis de 0,2 s y sube tu velocidad de ataque.",
        PetElement.electric, SkillRange.touch,
    )
    val waterDrench = combat(
        "water_drench", "Calado",
        "Pasiva. Al chocar con el enemigo, le das un golpe de agua: daño y lo empapa (lo frena).",
        PetElement.water, SkillRange.touch,
    )
    val earthShell = combat(
        "earth_shell", "Piel de piedra",
        "Pasiva. Al chocar con el enemigo, le das un golpe de tierra: daño, y ganas resistencia.",
        PetElement.earth, SkillRange.touch,
    )
    val lightGleam = combat(
        "light_gleam", "Fulgor",
        "Pasiva. Al chocar con el enemigo, le das un golpe de luz: daño (crítico si tienes confianza de más), y sube tu confianza.",
        PetElement.light, SkillRange.touch,
    )
    val darkGloom = combat(
        "darkness_gloom", "Penumbra",
        "Pasiva. Al chocar con el enemigo, le das un golpe de oscuridad: daño, le quita 5 puntos de confianza y retrasa 0,5 s sus recargas.",
        PetElement.darkness, SkillRange.touch,
    )
    val bloodThorns = combat(
        "blood_thorns", "Espinas",
        "Pasiva. Al chocar con el enemigo, le das un golpe de sangre: le robas vida como con un acierto (te curas parte de cada tick).",
        PetElement.blood, SkillRange.touch,
    )

    val fireball = combat(
        "fire_fireball", "Bola de fuego",
        "Lanza una bola de fuego a un enemigo cercano. Corto alcance: no se aleja mucho del pájaro.",
        PetElement.fire, SkillRange.short,
    )
    // --- Conos (activas de nivel 4): el pájaro se para y lanza un cono delante de sí, con el efecto de su elemento.
    val fireCone = combat(
        "fire_cone", "Aliento de fuego",
        "Se para y escupe un cono de fuego delante de sí: quema al enemigo que esté dentro.",
        PetElement.fire, SkillRange.cone,
    )
    val waterCone = combat(
        "water_cone", "Rociada",
        "Se para y lanza un abanico de agua delante de sí: empapa y frena al enemigo que esté dentro.",
        PetElement.water, SkillRange.cone,
    )
    val airCone = combat(
        "air_cone", "Soplido",
        "Sopla un cono de viento delante de sí sin dejar de volar: golpea al enemigo que esté dentro.",
        PetElement.air, SkillRange.cone,
    )
    val electricCone = combat(
        "electric_cone", "Abanico eléctrico",
        "Se para y suelta un cono de chispas delante de sí: paraliza al enemigo que esté dentro.",
        PetElement.electric, SkillRange.cone,
    )
    val earthCone = combat(
        "earth_cone", "Esquirlas",
        "Se para y lanza un cono de esquirlas de piedra delante de sí: golpea al enemigo que esté dentro.",
        PetElement.earth, SkillRange.cone,
    )
    val bloodCone = combat(
        "blood_cone", "Salpicadura",
        "Se para y lanza un cono de sangre delante de sí: le roba vida al enemigo que esté dentro.",
        PetElement.blood, SkillRange.cone,
    )
    val darkCone = combat(
        "darkness_cone", "Aliento sombrío",
        "Se para y lanza un cono de sombras delante de sí: le quita confianza al enemigo que esté dentro.",
        PetElement.darkness, SkillRange.cone,
    )
    val lightCone = combat(
        "light_cone", "Abanico de luz",
        "Se para y lanza un cono de luz delante de sí: golpea al enemigo que esté dentro.",
        PetElement.light, SkillRange.cone,
    )

    val heatLaser = combat(
        "fire_heat_laser", "Láser de calor",
        "Dispara un rayo de calor concentrado que cruza un buen trozo de la pantalla hasta el enemigo.",
        PetElement.fire, SkillRange.long,
    )
    val torch = combat(
        "fire_torch", "Antorcha",
        "Aura: una placa que gira a su alrededor (hasta 4 con mejoras). Si toca al enemigo, le das un golpe de fuego (quemadura) y rebotáis. Si toca un ataque enemigo, puede estallar: el ataque te llega igual, pero el estallido quema a los enemigos cercanos.",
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
        "Aura: una placa que gira a su alrededor (hasta 4 con mejoras). Si toca al enemigo, le das un golpe de agua (ralentiza) y rebotáis. Si toca un proyectil enemigo, puede dejarlo helado un momento.",
        PetElement.water, SkillRange.defensive,
    )
    val glaciation = combat(
        "water_glaciation", "Glaciación",
        "Enfría la zona donde se toca: los enemigos que haya en ese círculo reciben un golpe y la ralentización del agua.",
        PetElement.water, SkillRange.area,
    )
    val staticShock = combat(
        "air_static", "Electricidad estática",
        "Aura: una placa que gira a su alrededor (hasta 4 con mejoras). Si toca al enemigo, le das un golpe eléctrico (parálisis) y rebotáis. Si toca un ataque enemigo, puede devolver un rayo hacia donde vino.",
        PetElement.electric, SkillRange.defensive,
    )
    val electricSpark = combat(
        "electric_spark", "Chispazo",
        "Suelta una chispa a un enemigo cercano. Corto alcance: no se aleja mucho del pájaro.",
        PetElement.electric, SkillRange.short,
    )
    val megaspark = combat(
        "air_megaspark", "Megalochispa",
        "Lanza un rayo como proyectil, que recorre un largo trecho hasta el enemigo.",
        PetElement.electric, SkillRange.long,
    )
    val zephyr = combat(
        "air_zephyr", "Céfiro",
        "Aura: una placa que gira a su alrededor (hasta 4 con mejoras). Si toca al enemigo, le das un golpe de aire y rebotáis. Si toca un ataque enemigo, puedes salir despedido al doble de velocidad hacia el otro lado.",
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
        "Golpe en área donde se toca (en defensa, empuja hacia fuera a los enemigos del círculo).",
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
        "earth_petrify", "Geomancia",
        "Aura: una placa que gira a su alrededor (hasta 4 con mejoras). Si toca al enemigo, le das un golpe de tierra y rebotáis. Si toca un ataque enemigo, puede bloquearlo entero.",
        PetElement.earth, SkillRange.defensive, GeomancySkill,
    )
    val bugs = combat(
        "earth_bugs", "Bicho",
        "Golpe en área donde se toca: los enemigos del círculo reciben un golpe.",
        PetElement.earth, SkillRange.area,
    )

    // --- Especiales (activas de nivel 6): una por elemento, cada una con su propia lógica ------------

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
        "Aura: una placa que gira a su alrededor (hasta 4 con mejoras). Si toca al enemigo, le das un golpe que roba vida y rebotáis. Si toca un ataque enemigo, puede atraparlo: la mitad de su daño vuelve a quien lo lanzó y la otra mitad la recibes tú.",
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
    // y cada golpe lo silencia: retrasa 0,5 s la recarga de todas sus habilidades.
    // Sombra, Orbe oscuro, Pesadilla y Tinieblas llevan el efecto básico de la oscuridad; Velo
    // y Espectro tienen además su propia lógica en el duelo.

    val darkOrb = combat(
        "darkness_orb", "Orbe oscuro",
        "Lanza un orbe oscuro de corto alcance que le quita al enemigo un poco de confianza durante el resto del combate y retrasa 0,5 s sus habilidades.",
        PetElement.darkness, SkillRange.short,
    )
    val nightmare = combat(
        "darkness_nightmare", "Pesadilla",
        "Lanza un murciélago de largo alcance que le quita al enemigo un poco de confianza durante el resto del combate y retrasa 0,5 s sus habilidades.",
        PetElement.darkness, SkillRange.long,
    )
    val drain = combat(
        "darkness_drain", "Velo",
        "Aura: una placa que gira a su alrededor (hasta 4 con mejoras). Si toca al enemigo, le das un golpe de oscuridad y rebotáis. Si toca un ataque enemigo, puede hacer crecer el aura el resto del combate (sin apagarse).",
        PetElement.darkness, SkillRange.defensive, VeilSkill,
    )
    val shadows = combat(
        "darkness_shadows", "Tinieblas",
        "Golpe en área donde se toca: los enemigos del círculo reciben un golpe, pierden confianza y retrasan 0,5 s sus habilidades.",
        PetElement.darkness, SkillRange.area,
    )
    val darkClone = combat(
        "darkness_clone", "Espectro",
        "Crea una copia negra del pájaro que rebota por los bordes hasta que toca al enemigo: le hace un golpe, le roba 5 de confianza y retrasa 0,5 s sus habilidades. Sin límite de copias.",
        PetElement.darkness, SkillRange.special, DarkCloneSkill(),
    )

    // --- Luz: sus aciertos suben la confianza; el extra sobre 100 absorbe y es crítico (ver DuelGame) ---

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
        "Aura: una placa que gira a su alrededor (hasta 4 con mejoras). Si toca al enemigo, le das un golpe de luz y rebotáis. Si toca un ataque enemigo, puede absorberlo y curarte su daño.",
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
     * La cuadrícula de habilidades: filas fuego, aire, electricidad, agua, tierra, luz, oscuridad y
     * sangre; en cada fila, primero las **pasivas** (nivel 1, al chocar; nivel 2, los halos) y luego
     * las **activas** (niveles 1 a 6), en el orden de SkillRange. Todas las casillas están llenas.
     * La columna de cada una es su [PetSkillEntity.range]; para buscar por columna, [skillAt].
     */
    val combatGrid: List<List<PetSkillEntity>> = listOf(
        listOf(fireEmbers, torch, fireBurn, fireball, heatLaser, fireCone, fireTower, purgatory),
        listOf(airTailwind, zephyr, airGust, blizzard, gale, airCone, cyclone, tornado),
        listOf(electricCharge, staticShock, electricBolt, electricSpark, megaspark, electricCone, electricStorm, chainLightning),
        listOf(waterDrench, healing, waterSlow, waterShot, iceNeedle, waterCone, glaciation, frostTouch),
        listOf(earthShell, petrify, earthRock, stone, roots, earthCone, bugs, meteorShower),
        listOf(lightGleam, sacredAura, lightGlare, flash, lightSpear, lightCone, judgment, prism),
        listOf(darkGloom, drain, darkShade, darkOrb, nightmare, darkCone, shadows, darkClone),
        listOf(bloodThorns, bind, bloodLeech, bloodFang, bloodDart, bloodCone, hemorrhage, vampirism),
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
