package com.petbattle.features.combat.domain

import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.decoyLabel
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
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
 * - cada **mejora** aprendida de una habilidad, 1 punto (las que podría tener a la vez una mascota normal: las ramas de más
 *   de una nacida de cría no cuentan, para que los rivales no suban con ellas).
 * La referencia son, entre todas tus mascotas (pueden ser de la misma o de varias), la **pasiva
 * de nivel más alto**, las **2 activas de nivel más alto** y las mejoras de las **2 habilidades
 * más mejoradas** (que no tienen por qué ser esas).
 *
 * **Sin tope de nivel, pero solo con lo ya enseñado**: un rival solo lleva habilidades que la
 * campaña ya ha enseñado ([taughtBefore]: las de los escenarios anteriores y, el jefe, también la
 * del suyo), de cualquier nivel. Como cada elemento enseña las suyas en orden, las de más nivel
 * que la del escenario solo pueden venir de su elemento secundario.
 *
 * Los jefes pueden llevar siempre sus tres huecos (pasiva, automática y manual). El **jefe**
 * ([boss]) tiene todos los puntos y los reparte en este orden:
 * 1. **La habilidad que enseña**, obligatoria, en su hueco (pasivo, automático o manual, según su
 *    columna). Es de una especie cuyo elemento **primario** es el de esa habilidad (siempre la
 *    misma para cada escenario: CampaignCatalog.bossSpecies). Cuesta su nivel, quepa o no. Los
 *    escenarios de nivel 1 enseñan dos (la pasiva 1 y la básica): lleva las dos y paga una.
 * 2. **La mejor pasiva**: la de más nivel ya enseñada, de sus elementos, que quepa en los puntos;
 *    si no cabe ninguna, la de nivel 1 de su elemento, gratis.
 * 3. **La mejor activa** (en el otro hueco): la de más nivel ya enseñada, de sus elementos, que
 *    quepa en los puntos y sea del otro grupo (activas 1-3 si la otra es de las 4-6, y al revés). Si la del escenario es pasiva, sus dos
 *    activas así (la primera, si no cabe ninguna, la básica de su elemento, gratis).
 * 4. Lo que quede, en **mejoras** (1 punto cada una) de sus dos activas, al azar (cada mejora,
 *    una vez y respetando las ramas: SkillUpgrades.unlockable); si aun así sobran, se quedan sin repartir.
 *
 * **Una rápida y una lenta**: de sus dos activas, una es de las activas 1, 2 y 3 (la automática) y la
 * otra de las 4, 5 y 6 (la manual; SkillRange.isManual), como todos los rivales.
 *
 * Los **escenarios intermedios** son **oleadas** de rivales ([stageWaves]): tantas como el nivel
 * de la habilidad del jefe que viene después (con un jefe de nivel 2, 2 oleadas). Cada oleada, de un
 * tipo al azar ([WaveKind]): un rival, dos o tres a la vez (más pequeños y con menos vida) o uno
 * gigante. Cada rival se monta como el jefe (pasos 2 a 4) con **la mitad de los puntos**
 * ([STAGE_POINTS_FACTOR]), una especie al azar y lo ya enseñado antes de ese jefe, sin conos ni
 * especiales (activas de niveles 4 y 6) y **solo de su elemento primario**: se dibujan como el señuelo de
 * ese elemento (DecoyKind.lookOf), para que se vea con qué atacan. Su vida es una parte de la tuya (la de tu mascota con más vida).
 *
 * Su nivel es el de tu mascota de más nivel, con todas sus necesidades al máximo; el jefe, con
 * 100 de vida y 12 más por nivel (DuelBalance.BOSS_HEALTH_PER_LEVEL; tus mascotas suman 10).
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
        val upgrades = adults.flatMap { pet ->
            pet.progression.upgradesFor(GameMode.normal).map { (id, known) -> PetSkillsCatalog.combatSkill(id)?.let { SkillUpgrades.assignable(it, known).size } ?: 0 }
        }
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
        return build(CampaignCatalog.bossSpecies(level), CampaignCatalog.teaches(level), taughtBefore(level + 1), difficultyPoints(pets), pets, nameOf, random)
    }

    /** Las habilidades que enseñan los escenarios anteriores al [level] (índice desde 0). */
    fun taughtBefore(level: Int): Set<PetSkillEntity> = (0 until level).flatMap { CampaignCatalog.teaches(it) }.toSet()

    /**
     * El rival del escenario intermedio que hay antes del jefe del escenario [level]: la mitad de
     * los puntos y solo lo enseñado antes de ese jefe.
     */
    fun stage(level: Int, pets: List<PetEntity>, nameOf: (PetSpecies) -> String, random: Random = Random.Default): DuelFighter {
        val points = (difficultyPoints(pets) * STAGE_POINTS_FACTOR).toInt()
        val rival = build(PetSpecies.adults.random(random), emptyList(), taughtBefore(level), points, pets, nameOf, random, simple = true)
        return rival.copy(name = "Señuelo de ${rival.element.decoyLabel()}", look = DecoyKind.lookOf(rival.element))
    }

    /** Número de oleadas del escenario intermedio antes del jefe del escenario [level]: el nivel de su habilidad. */
    fun waveCount(level: Int): Int = CampaignCatalog.levels[level].column

    /**
     * Las oleadas de un escenario intermedio antes del jefe del escenario [level] ([waveCount]),
     * cada una de un tipo al azar ([WaveKind]; antes de los primeros jefes, siempre un solo rival:
     * CampaignCatalog.isEasyStage); [playerHealth] es tu vida (la de tu mascota con más).
     */
    fun stageWaves(
        level: Int,
        pets: List<PetEntity>,
        playerHealth: Double,
        nameOf: (PetSpecies) -> String,
        random: Random = Random.Default,
        /** Cuántas (la campaña Beta tiene más). */
        count: Int = waveCount(level),
    ): List<List<DuelFighter>> = List(count) {
        val kind = if (CampaignCatalog.isEasyStage(level)) WaveKind.single else WaveKind.entries.random(random)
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
     * Monta un rival de [species] con [points] puntos de dificultad, solo con habilidades de
     * [taught] (y las de nivel 1 de su elemento, gratis, si no le cabe otra). [fixed] son las que
     * lleva sí o sí (las que enseña el jefe), en su hueco; las demás, las de más nivel que quepan.
     */
    private fun build(
        species: PetSpecies,
        fixed: List<PetSkillEntity>,
        taught: Set<PetSkillEntity>,
        points: Int,
        pets: List<PetEntity>,
        nameOf: (PetSpecies) -> String,
        random: Random,
        simple: Boolean = false,
    ): DuelFighter {
        // Los de las oleadas, sin conos ni especiales (activas de niveles 4 y 6): solo disparos, halos y
        // áreas, y de su elemento primario (el del señuelo con el que se dibujan).
        val own = DuelSetup.rowsOf(species).flatten().filter {
            it in taught && (!simple || (it.element == species.element && it.range != SkillRange.cone && it.range != SkillRange.special))
        }
        val (ownPassives, ownActives) = own.partition { PetSkillsCatalog.isPassive(it) }
        var left = points

        /** Al azar entre las más caras de [candidates] que caben en los puntos. */
        fun pickBest(candidates: List<PetSkillEntity>): PetSkillEntity? {
            val affordable = candidates.filter { it.column <= left }
            if (affordable.isEmpty()) return null
            return affordable.filter { it.column == affordable.maxOf { s -> s.column } }.random(random)
        }

        // 1. Las que enseña (si las hay) se pagan, quepan o no. Los escenarios de nivel 1 enseñan
        // dos (la pasiva 1 y la básica), pero solo se paga una: la otra va gratis, como siempre.
        left -= fixed.maxOfOrNull { it.column } ?: 0
        val fixedPassive = fixed.firstOrNull { PetSkillsCatalog.isPassive(it) }
        val fixedActive = fixed.firstOrNull { !PetSkillsCatalog.isPassive(it) }
        // 2. La pasiva: la que enseña, o la de más nivel ya enseñada que quepa (si no, la de nivel 1 de su elemento, gratis).
        val passive = fixedPassive ?: pickBest(ownPassives)?.also { left -= it.column } ?: rowTouch(species)
        // 3. La primera activa: la que enseña, o la de más nivel ya enseñada que quepa (si no, la básica, gratis).
        val first = fixedActive ?: pickBest(ownActives)?.also { left -= it.column } ?: rowBasic(species)
        // La segunda, igual, pero del otro grupo: una de recarga rápida (activas 1, 2 y 3, la
        // automática) y otra de recarga larga (activas 4, 5 y 6, la manual: SkillRange.isManual).
        val firstManual = first.range?.isManual == true
        val second = pickBest((ownActives - first).filter { (it.range?.isManual == true) != firstManual })
        second?.let { left -= it.column }
        // La primera va a su hueco (manual si es de las columnas pensadas como manuales) y la otra, al otro.
        val auto = if (firstManual) second ?: rowBasic(species) else first
        val manual = if (firstManual) first else second

        // Las mejoras, de una en una y al azar, en sus dos activas (cada mejora, una vez, y respetando
        // las ramas de su árbol: SkillUpgrades.unlockable).
        val upgradable = listOfNotNull(first, second)
        val upgrades = upgradable.associateWith { mutableListOf<SkillUpgrade>() }
        while (left > 0) {
            val withRoom = upgradable.filter { s -> SkillUpgrades.unlockable(s, upgrades.getValue(s)).isNotEmpty() }
            if (withRoom.isEmpty()) break // ya las tiene todas: se quedan sin repartir
            val s = withRoom.random(random)
            val chosen = upgrades.getValue(s)
            chosen += SkillUpgrades.unlockable(s, chosen).random(random)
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
            // Tu nivel, con algo más de vida por nivel que tus mascotas (las oleadas la cambian por una parte de la tuya).
            health = DuelBalance.maxHealth(bird.progression.level, DuelBalance.BOSS_HEALTH_PER_LEVEL),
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
