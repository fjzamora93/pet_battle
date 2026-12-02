package com.petbattle.features.combat.domain

import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgradeTree
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * Los rivales de la campaña (partida normal): el **jefe** de cada escenario y los de los
 * **escenarios intermedios**. Su fuerza se calibra con **puntos de dificultad** (ocultos al
 * jugador), sacados de tus mascotas ([difficultyPoints]):
 * - cada habilidad aprendida vale su **nivel** (su columna: la básica 0, una de la columna 4, 4);
 * - cada **mejora** de una habilidad, 1 punto.
 * La referencia son las **2 habilidades de nivel más alto** entre todas tus mascotas (pueden ser
 * de la misma o de dos distintas) más las mejoras de las **2 habilidades más mejoradas** (que no
 * tienen por qué ser esas dos).
 *
 * **Ningún rival de un escenario usa habilidades de más nivel que la que enseña su jefe** (un jefe
 * de nivel 1 no lleva nada de nivel 2; los intermedios de antes de él, tampoco).
 *
 * El **jefe** ([boss]) tiene todos los puntos:
 * 1. Es de una especie cuyo elemento **primario** es el de la habilidad del escenario (siempre la
 *    misma para cada escenario: CampaignCatalog.bossSpecies), y la lleva equipada en su hueco
 *    (automática o manual, según su columna). Cuesta su nivel.
 * 2. Con lo que quede, la **otra habilidad** (en el otro hueco), de su elemento primario o del
 *    secundario, de un nivel que quepa en los puntos y no pase del de la del escenario (al azar
 *    entre las que, contando las mejoras que caben después, dejan menos puntos sin repartir).
 * 3. Lo que quede, en **mejoras** (1 punto cada una) de sus habilidades de proyectil, al azar,
 *    hasta llenar sus árboles.
 * 4. Si aun así sobran puntos (no tiene nivel para más), se quedan sin repartir. Si la habilidad
 *    del escenario ya pasa de tus puntos, el jefe sale con ella igualmente.
 *
 * **Una habilidad por nivel**: sus dos habilidades son de niveles distintos.
 *
 * El de un **escenario intermedio** ([stage]) se monta igual con **la mitad de los puntos**
 * ([STAGE_POINTS_FACTOR]) y **la mitad de vida** ([STAGE_HEALTH_FACTOR]), de una especie al azar y con dos habilidades cualesquiera de sus
 * elementos (la primera, la que más cueste de las que caben).
 *
 * Su nivel es el de tu mascota de más nivel, con todas sus necesidades al máximo (vida 100; los
 * intermedios, 50).
 */
object CampaignBoss {
    /** Los intermedios tienen esta parte de los puntos de dificultad del jefe. */
    const val STAGE_POINTS_FACTOR = 0.5

    /** Y esta parte de la vida (la mitad: 50). */
    const val STAGE_HEALTH_FACTOR = 0.5

    /** Puntos de dificultad de tus mascotas ([pets]; solo cuentan las adultas). */
    fun difficultyPoints(pets: List<PetEntity>): Int {
        val adults = pets.filter { !it.isEgg && !it.species.isChick }
        val levels = adults.flatMap { pet ->
            PetSkillsCatalog.combatSkills.filter { PetSkillsCatalog.knows(pet.progression, it) }.map { it.range?.slot ?: 0 }
        }
        val upgrades = adults.flatMap { pet -> pet.progression.skillUpgrades.values.map { it.size } }
        return levels.sortedDescending().take(2).sum() + upgrades.sortedDescending().take(2).sum()
    }

    /** Especies que pueden ser el jefe del escenario de [skill]: las de su elemento como primario. */
    fun bossSpecies(skill: PetSkillEntity): List<PetSpecies> = PetSpecies.adults.filter { it.element == skill.element }

    /**
     * El jefe del escenario [level] (índice desde 0) contra el jugador con [pets]; [nameOf] da el
     * nombre visible de su especie.
     */
    fun boss(level: Int, pets: List<PetEntity>, nameOf: (PetSpecies) -> String, random: Random = Random.Default): DuelFighter {
        val skill = CampaignCatalog.levels[level]
        return build(CampaignCatalog.bossSpecies(level), skill, skill.column, difficultyPoints(pets), pets, nameOf, random)
    }

    /**
     * El rival del escenario intermedio que hay antes del jefe del escenario [level]: la mitad de
     * los puntos y nada de más nivel que la habilidad de ese jefe.
     */
    fun stage(level: Int, pets: List<PetEntity>, nameOf: (PetSpecies) -> String, random: Random = Random.Default): DuelFighter {
        val points = (difficultyPoints(pets) * STAGE_POINTS_FACTOR).toInt()
        return build(PetSpecies.adults.random(random), null, CampaignCatalog.levels[level].column, points, pets, nameOf, random, STAGE_HEALTH_FACTOR)
    }

    /**
     * Monta un rival de [species] con [points] puntos de dificultad, sin pasar de la columna
     * [maxColumn]. [fixed] es la habilidad que lleva sí o sí (la del jefe), en su hueco; sin ella,
     * la primera es la que más cueste de las que caben.
     */
    private fun build(
        species: PetSpecies,
        fixed: PetSkillEntity?,
        maxColumn: Int,
        points: Int,
        pets: List<PetEntity>,
        nameOf: (PetSpecies) -> String,
        random: Random,
        healthFactor: Double = 1.0,
    ): DuelFighter {
        val own = DuelSetup.rowsOf(species).flatten().filter { it.column <= maxColumn }
        var left = points

        /** Al azar entre las más caras de [candidates] que caben en los puntos. */
        fun pickBest(candidates: List<PetSkillEntity>): PetSkillEntity? {
            val affordable = candidates.filter { it.column <= left }
            if (affordable.isEmpty()) return null
            return affordable.filter { it.column == affordable.maxOf { s -> s.column } }.random(random)
        }

        val first = fixed ?: pickBest(own) ?: own.first { it.column == 0 }
        left -= first.column
        // La segunda: al azar entre las que dejan menos puntos sin repartir (contando el sitio que
        // queda en los árboles de mejoras): solo sobran si no tiene nivel para más.
        fun room(skill: PetSkillEntity) = if (SkillUpgradeTree.upgradable(skill)) SkillUpgradeTree.levelsFor(skill).size else 0
        // Una por nivel: la segunda no puede ser del mismo nivel que la primera.
        val options = (own - first).filter { it.column <= left && it.column != first.column }
        val second = options.groupBy { (left - it.column - room(first) - room(it)).coerceAtLeast(0) }
            .minByOrNull { it.key }?.value?.random(random)
        second?.let { left -= it.column }
        // La primera va a su hueco (manual si es de las columnas pensadas como manuales) y la otra, al otro.
        val firstManual = first.range?.isManual == true
        val auto = if (firstManual) second ?: rowBasic(species) else first
        val manual = if (firstManual) first else second

        // Las mejoras, de una en una, en las de proyectil que aún tengan sitio en su árbol.
        val upgradable = listOfNotNull(first, second).filter { SkillUpgradeTree.upgradable(it) }
        val upgrades = upgradable.associateWith { mutableListOf<SkillUpgrade>() }
        while (left > 0) {
            val withRoom = upgradable.filter { s -> upgrades.getValue(s).size < SkillUpgradeTree.levelsFor(s).size }
            if (withRoom.isEmpty()) break // no tiene nivel para más: se quedan sin repartir
            val s = withRoom.random(random)
            val chosen = upgrades.getValue(s)
            chosen += SkillUpgradeTree.levelsFor(s)[chosen.size].options.random(random)
            left--
        }

        val adults = pets.filter { !it.isEgg && !it.species.isChick }
        val lead = adults.maxByOrNull { it.progression.level }
        val bird = PetEntity.newborn(nameOf(species), species, now = 0L, id = "campaign-rival").let {
            DuelSetup.withMaxNeeds(it.copy(progression = it.progression.copy(level = lead?.progression?.level ?: 0)))
        }
        return DuelFighter(
            name = bird.name,
            species = species,
            level = bird.progression.level,
            autoSkill = auto,
            manualSkill = manual,
            element = species.element,
            stats = PetCombatStatsRules.statsFor(bird),
            health = DuelBalance.MAX_HEALTH * healthFactor,
            upgrades = upgrades.filterValues { it.isNotEmpty() }.mapKeys { it.key.id },
        )
    }

    /** La básica de su elemento primario. */
    private fun rowBasic(species: PetSpecies): PetSkillEntity =
        DuelSetup.rowsOf(species).first { it.first().element == species.element }.first()

    /** Nivel (columna) de una habilidad: lo que vale en puntos de dificultad. */
    private val PetSkillEntity.column: Int get() = range?.slot ?: 0
}
