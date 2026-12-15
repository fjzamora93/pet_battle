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
 * - cada habilidad aprendida vale su **nivel** dentro de su tabla (SkillRange.level: la pasiva de
 *   nivel 1 o la básica, 1; un halo, 2; una activa de nivel 4, 4);
 * - cada **mejora** de una habilidad, 1 punto.
 * La referencia son, entre todas tus mascotas (pueden ser de la misma o de varias), la **pasiva
 * de nivel más alto**, las **2 activas de nivel más alto** y las mejoras de las **2 habilidades
 * más mejoradas** (que no tienen por qué ser esas).
 *
 * **Ningún rival de un escenario usa habilidades de más nivel que la que enseña su jefe** (se
 * compara el número de nivel, sea pasiva o activa: un jefe de una pasiva de nivel 2 no lleva
 * activas de nivel 3; los intermedios de antes de él, tampoco).
 *
 * El **jefe** ([boss]) tiene todos los puntos:
 * 1. Es de una especie cuyo elemento **primario** es el de la habilidad del escenario (siempre la
 *    misma para cada escenario: CampaignCatalog.bossSpecies), y la lleva equipada en su hueco
 *    (pasivo, automático o manual, según su columna). Cuesta su nivel.
 * 2. Si no es pasiva, una **pasiva**: la de más nivel que quepa en los puntos (de su elemento
 *    primario o del secundario); si no cabe ninguna, la de nivel 1 de su elemento, gratis.
 * 3. Con lo que quede, la **otra activa** (en el otro hueco), de su elemento primario o del
 *    secundario, de un nivel que quepa en los puntos (al azar entre las que, contando las mejoras
 *    que caben después, dejan menos puntos sin repartir). Si la del escenario es pasiva, sus dos
 *    activas: la primera, la de más nivel que quepa (o la básica de su elemento, gratis), y la
 *    segunda como esta.
 * 4. Lo que quede, en **mejoras** (1 punto cada una) de sus habilidades de proyectil, al azar,
 *    hasta llenar sus árboles.
 * 5. Si aun así sobran puntos (no tiene nivel para más), se quedan sin repartir. Si la habilidad
 *    del escenario ya pasa de tus puntos, el jefe sale con ella igualmente.
 *
 * **Una activa por nivel**: sus dos activas son de niveles distintos.
 *
 * Los **escenarios intermedios** son **oleadas** de rivales ([stageWaves]): tantas como el nivel
 * de la habilidad del jefe que viene después (con un jefe de nivel 2, 2 oleadas). Cada oleada, de un
 * tipo al azar ([WaveKind]): un rival, dos o tres a la vez (más pequeños y con menos vida) o uno
 * gigante. Cada rival se monta como el jefe con **la mitad de los puntos** ([STAGE_POINTS_FACTOR]),
 * el mismo tope de nivel, una especie al azar y habilidades cualesquiera de sus elementos (la
 * primera activa, la que más cueste de las que caben), sin conos ni especiales (activas de
 * niveles 4 y 6). Su vida es una parte de la tuya (la de tu mascota con más vida).
 *
 * Su nivel es el de tu mascota de más nivel, con todas sus necesidades al máximo (vida 100 el jefe).
 */
object CampaignBoss {
    /** Los intermedios tienen esta parte de los puntos de dificultad del jefe. */
    const val STAGE_POINTS_FACTOR = 0.5

    /**
     * Tipos de oleada de los escenarios intermedios: cuántos rivales a la vez, su vida (en parte de
     * la tuya), su tamaño (el de su dibujo y el de su radio de golpe), su velocidad de vuelo y su daño.
     */
    enum class WaveKind(val count: Int, val healthFraction: Double, val size: Double, val speed: Double = 1.0, val damage: Double = 1.0) {
        /** Un rival con la mitad de tu vida, de tu tamaño. */
        single(1, 0.5, 1.0),

        /** Dos a la vez, con el 30 % de tu vida cada uno y al 75 % de tamaño (más difíciles de golpear). */
        pair(2, 0.3, 0.75),

        /** Tres a la vez, con el 20 % de tu vida cada uno y a la mitad de tamaño. */
        trio(3, 0.2, 0.5),

        /** Uno gigante: el doble de tu vida, 1,5 veces más grande, y la mitad de rápido y de daño. */
        giant(1, 2.0, 1.5, speed = 0.5, damage = 0.5),
    }

    /** Puntos de dificultad de tus mascotas ([pets]; solo cuentan las adultas). */
    fun difficultyPoints(pets: List<PetEntity>): Int {
        val adults = pets.filter { !it.isEgg && !it.species.isChick }
        val known = adults.flatMap { pet -> PetSkillsCatalog.combatSkills.filter { PetSkillsCatalog.knows(pet.progression, it) } }
        val (passives, actives) = known.partition { PetSkillsCatalog.isPassive(it) }
        val upgrades = adults.flatMap { pet -> pet.progression.skillUpgrades.values.map { it.size } }
        return (passives.maxOfOrNull { it.column } ?: 0) +
            actives.map { it.column }.sortedDescending().take(2).sum() +
            upgrades.sortedDescending().take(2).sum()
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
        return build(PetSpecies.adults.random(random), null, CampaignCatalog.levels[level].column, points, pets, nameOf, random, simple = true)
    }

    /** Número de oleadas del escenario intermedio antes del jefe del escenario [level]: el nivel de su habilidad. */
    fun waveCount(level: Int): Int = CampaignCatalog.levels[level].column

    /**
     * Las oleadas de un escenario intermedio antes del jefe del escenario [level] ([waveCount]),
     * cada una de un tipo al azar ([WaveKind]); [playerHealth] es tu vida (la de tu mascota con más).
     */
    fun stageWaves(
        level: Int,
        pets: List<PetEntity>,
        playerHealth: Double,
        nameOf: (PetSpecies) -> String,
        random: Random = Random.Default,
    ): List<List<DuelFighter>> = List(waveCount(level)) {
        val kind = WaveKind.entries.random(random)
        List(kind.count) {
            val rival = stage(level, pets, nameOf, random)
            rival.copy(
                health = (playerHealth * kind.healthFraction).coerceAtLeast(1.0),
                sizeFactor = kind.size,
                speedFactor = kind.speed,
                stats = rival.stats.copy(damage = rival.stats.damage * kind.damage),
            )
        }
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
        simple: Boolean = false,
    ): DuelFighter {
        // Los de las oleadas, sin conos ni especiales (activas de niveles 4 y 6): solo disparos, halos y áreas.
        val own = DuelSetup.rowsOf(species).flatten().filter {
            it.column <= maxColumn && (!simple || (it.range != SkillRange.cone && it.range != SkillRange.special))
        }
        val (ownPassives, ownActives) = own.partition { PetSkillsCatalog.isPassive(it) }
        var left = points

        /** Al azar entre las más caras de [candidates] que caben en los puntos. */
        fun pickBest(candidates: List<PetSkillEntity>): PetSkillEntity? {
            val affordable = candidates.filter { it.column <= left }
            if (affordable.isEmpty()) return null
            return affordable.filter { it.column == affordable.maxOf { s -> s.column } }.random(random)
        }

        // La del escenario (si la hay) se paga entera, quepa o no.
        fixed?.let { left -= it.column }
        // Jefe de nivel 1: siempre la pasiva 1 y la básica de su elemento (el del escenario), sin
        // mezclar con su secundario: son las dos que se pueden aprender (CampaignCatalog.teaches).
        val firstLevel = fixed != null && maxColumn == 1
        // La pasiva: la del escenario, o la más cara que quepa (si no, la de nivel 1 de su elemento, gratis).
        val passive = if (fixed != null && PetSkillsCatalog.isPassive(fixed)) fixed
        else if (firstLevel) rowTouch(species)
        else pickBest(ownPassives)?.also { left -= it.column } ?: rowTouch(species)
        // La primera activa: la del escenario, o la más cara que quepa (si no, la básica, gratis).
        val first = if (fixed != null && !PetSkillsCatalog.isPassive(fixed)) fixed
        else if (firstLevel) rowBasic(species)
        else pickBest(ownActives)?.also { left -= it.column } ?: rowBasic(species)
        // La segunda: al azar entre las que dejan menos puntos sin repartir (contando el sitio que
        // queda en los árboles de mejoras): solo sobran si no tiene nivel para más.
        fun room(skill: PetSkillEntity) = if (SkillUpgradeTree.upgradable(skill)) SkillUpgradeTree.levelsFor(skill).size else 0
        // Una por nivel: la segunda no puede ser del mismo nivel que la primera.
        val options = (ownActives - first).filter { it.column <= left && it.range != first.range }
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
            passiveSkill = passive,
            autoSkill = auto,
            manualSkill = manual,
            element = species.element,
            stats = PetCombatStatsRules.statsFor(bird),
            health = DuelBalance.MAX_HEALTH,
            upgrades = upgrades.filterValues { it.isNotEmpty() }.mapKeys { it.key.id },
        )
    }

    /** La básica de su elemento primario. */
    private fun rowBasic(species: PetSpecies): PetSkillEntity = PetSkillsCatalog.byElement.getValue(species.element).first()

    /** La pasiva de nivel 1 (al chocar) de su elemento primario. */
    private fun rowTouch(species: PetSpecies): PetSkillEntity =
        PetSkillsCatalog.touchByElement.getValue(species.element)

    /** Nivel de una habilidad dentro de su tabla (SkillRange.level): lo que vale en puntos de dificultad. */
    private val PetSkillEntity.column: Int get() = range?.level ?: 1
}
