package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.BurnEffect
import com.petbattle.shared_features.pet_skills.domain.entities.KnockbackEffect
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.SlowEffect
import com.petbattle.shared_features.pet_species.domain.PetSpecies

/**
 * Qué habilidades puede aprender cada mascota. Las habilidades provienen de tres fuentes: su
 * elemento, su tipo, y una especie concreta *con* un tipo concreto (así un tipo puede
 * desarrollar habilidades distintas según la especie).
 *
 * Toda mascota conoce la habilidad de su elemento desde el nivel 0: es su ataque básico
 * ([basicAttackFor]). Las tablas de tipo y de especie+tipo siguen vacías.
 */
object PetSkillsCatalog {
    /** Fuego: 1,2x el daño del golpe, aplicado como quemadura durante 3 segundos. */
    val fireBurn = PetSkillEntity(
        id = "fire_burn",
        name = "Llamarada",
        description = "Quema al enemigo: 120% del daño repartido en 3 s.",
        unlockLevel = 0,
        effect = BurnEffect(damageMultiplier = 1.2, seconds = 3.0),
    )

    /** Agua: ralentiza al objetivo. */
    val waterSlow = PetSkillEntity(
        id = "water_slow",
        name = "Marea",
        description = "Empapa al enemigo: va a la mitad de velocidad 2 s.",
        unlockLevel = 0,
        effect = SlowEffect(speedFactor = 0.5, seconds = 2.0),
    )

    /** Aire: empuja al objetivo un poco hacia atrás por su camino. */
    val airGust = PetSkillEntity(
        id = "air_gust",
        name = "Ráfaga",
        description = "Empuja al enemigo un poco hacia atrás.",
        unlockLevel = 0,
        effect = KnockbackEffect(distance = 30.0),
    )

    /** Tierra: una roca simple y honesta. */
    val earthRock = PetSkillEntity(
        id = "earth_rock",
        name = "Roca",
        description = "Golpe normal, sin efectos.",
        unlockLevel = 0,
    )

    // --- Habilidades de combate (cuadrícula 4 x 4: elemento x alcance) --------------------
    // Su lógica propia aún no está implementada (ver docs/habilidades.md): de momento, equipada,
    // solo cambia la partícula del ataque y aplica el efecto básico de su elemento.

    private fun combat(id: String, name: String, description: String, element: PetElement, range: SkillRange) =
        PetSkillEntity(
            id = id, name = name, description = description, unlockLevel = 0,
            effect = basicEffect(element), element = element, range = range,
        )

    private fun basicEffect(element: PetElement) = when (element) {
        PetElement.fire -> fireBurn.effect
        PetElement.water -> waterSlow.effect
        PetElement.air -> airGust.effect
        PetElement.earth -> earthRock.effect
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

    /** La cuadrícula de habilidades: filas fuego, aire, agua y tierra; columnas de alcance 1 a 4. */
    val combatGrid: List<List<PetSkillEntity>> = listOf(
        listOf(fireball, heatLaser, torch, fireTower),
        listOf(staticShock, megaspark, zephyr, tornado),
        listOf(waterShot, iceNeedle, healing, glaciation),
        listOf(stone, roots, petrify, bugs),
    )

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

    /**
     * La habilidad con la que ataca una mascota: la equipada, si tiene una válida (de su
     * elemento); si no, la básica de su elemento.
     */
    fun basicAttackFor(skills: PetProgressionEntity): PetSkillEntity =
        combatSkill(skills.equippedSkillId)?.takeIf { canEquip(skills, it) }
            ?: byElement.getValue(skills.element).first()
}
