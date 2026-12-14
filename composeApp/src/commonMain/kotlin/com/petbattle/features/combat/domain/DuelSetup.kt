package com.petbattle.features.combat.domain

import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgradeTree
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.secondaryElements
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * Modos de combate que se eligen al entrar:
 * - [Normal] ("Combate normal" en el modo de pruebas; "Entrenamiento" en la partida normal): tu
 *   equipo con sus stats de ahora; rival al azar (o ajustado a tu equipo en la partida normal).
 * - [Campaign] (solo en la partida normal): un escenario de la campaña, contra su jefe.
 * - [BasicsOnly] ("Entrenamiento básico", modo de pruebas): solo las automáticas (columnas 0, 1, 3
 *   y 4), sin activas en ninguno de los dos; tu mascota con los stats al máximo y eliges la del rival.
 * - [Test] ("Entrenamiento completo"): tu mascota con los stats al máximo y eliges las dos del rival.
 * En los dos entrenamientos, el rival se dibuja con el modelo de referencia (tu mascota, con el suyo).
 */
enum class DuelMode {
    Normal, BasicsOnly, Test,

    /** Partida normal: un escenario de la campaña, contra su jefe (ver CampaignBoss). */
    Campaign;

    /** Tu mascota lucha con la vida y los stats al máximo. */
    val maxStats: Boolean get() = this == BasicsOnly || this == Test

    /** Se eligen las habilidades del rival. */
    val pickRivalSkills: Boolean get() = this == BasicsOnly || this == Test

    /** Hay habilidad al tocar (las activas: columnas 2, 5 y 6). */
    val manualSkills: Boolean get() = this != BasicsOnly
}

/**
 * Uno de los dos pájaros de un duelo, tal como sale al combate: quién es, sus dos habilidades
 * ([autoSkill], que se lanza sola cada vez que se recarga, y [manualSkill], que se lanza al tocar
 * la pantalla o, en el rival, cuando decide su IA), sus stats de combate y con cuánta vida
 * empieza ([health], su satisfacción global). [element] decide la partícula de las que no
 * tienen hoja propia (las básicas).
 */
data class DuelFighter(
    val name: String,
    val species: PetSpecies,
    val level: Int,
    val autoSkill: PetSkillEntity,
    val manualSkill: PetSkillEntity?,
    val element: PetElement,
    val stats: PetCombatStats,
    val health: Double,
    /** Mejoras de sus habilidades de proyectil (por id; ver SkillUpgradeTree). */
    val upgrades: Map<String, List<SkillUpgrade>> = emptyMap(),
    /** La mascota de la partida que es (null en el rival). */
    val petId: String? = null,
    /** Su tamaño respecto a un pájaro normal: se ve y se le golpea en proporción (oleadas de la campaña). */
    val sizeFactor: Double = 1.0,
    /** Su velocidad de vuelo respecto a la normal (oleadas de la campaña). */
    val speedFactor: Double = 1.0,
    /**
     * Su necesidad de pico y garras al empezar (0..100; el rival, a 100). Ya cuenta en [stats]; en
     * el duelo se va afilando (ver DuelBalance.SHARPEN_PER_SECOND y DuelFlyer.sharpness).
     */
    val beakAndClaws: Double = DuelBalance.SHARP_FULL,
) {
    /** Sus habilidades: la automática y, si tiene, la manual. */
    val skills: List<PetSkillEntity> get() = listOfNotNull(autoSkill, manualSkill)
}

/**
 * Cómo se preparan los dos pájaros de un duelo:
 *
 * - **Tu mascota** lucha con sus stats de ahora (con lo que le resten sus necesidades), con sus
 *   dos huecos (la automática equipada o la básica de su elemento, y la manual si tiene) y con
 *   tanta vida como su satisfacción global.
 * - En los **entrenamientos** ([player] con `testMode`), tu mascota sale como si tuviera todas sus
 *   necesidades al máximo: vida 100 y stats completos (los de su nivel), igual que el rival. No
 *   cambia la partida guardada.
 * - En los entrenamientos el jugador puede elegir también las dos habilidades del rival
 *   ([opponent] con `skills`); la especie del rival sale entre las que tienen esos tipos.
 * - **El rival** solo usa habilidades de los tipos de su especie ([typesOf]: una paloma, luz y
 *   agua). Es un pájaro de una especie al azar de [opponentSpecies], del mismo nivel, con todas
 *   sus necesidades al máximo (vida llena, stats completos) y, como tus huecos, una automática al
 *   azar de las automáticas (0, 1, 3 y 4) y una activa al azar (2, 5 y 6), las dos de una misma fila
 *   (uno de sus tipos) de la cuadrícula.
 */
object DuelSetup {
    /** Especies con las que puede tocar el rival: las adultas (todas tienen su hoja de frames). */
    val opponentSpecies: List<PetSpecies> get() = PetSpecies.adults

    /** Los tipos de [species]: su elemento (primario) y sus secundarios. */
    fun typesOf(species: PetSpecies): List<PetElement> = listOf(species.element) + species.secondaryElements

    /** Filas de la cuadrícula de los tipos de [species]: las únicas que puede usar como rival. */
    fun rowsOf(species: PetSpecies): List<List<PetSkillEntity>> =
        PetSkillsCatalog.combatGrid.filter { it.first().element in typesOf(species) }

    /** Especies rivales que pueden usar todas estas [skills] (todas de sus tipos). */
    fun speciesUsing(skills: List<PetSkillEntity>): List<PetSpecies> =
        opponentSpecies.filter { sp -> skills.all { it.element in typesOf(sp) } }

    fun player(pet: PetEntity, gameState: GameStateEntity, testMode: Boolean = false): DuelFighter {
        if (testMode) {
            val maxed = withMaxNeeds(pet)
            return player(maxed, gameState).copy(
                stats = PetCombatStatsRules.statsFor(maxed),
                health = DuelBalance.MAX_HEALTH,
            )
        }
        val p = pet.progression
        // Solo lo que puede usar en el modo de la partida (en la normal, lo que conoce).
        fun usable(skill: PetSkillEntity?) = skill?.takeIf { PetSkillsCatalog.canEquip(p, it, gameState.gameMode) }
        val auto = usable(PetSkillsCatalog.autoSkillFor(p)) ?: PetSkillsCatalog.basicAttackFor(p)
        return DuelFighter(
            name = pet.name,
            species = pet.species,
            level = p.level,
            autoSkill = auto,
            // Una por nivel: la manual no puede ser de otro nivel igual que la automática (si es la
            // misma, es una sola habilidad: ver DuelFlyer.autoSkill).
            manualSkill = usable(PetSkillsCatalog.manualSkillFor(p))?.takeIf { it == auto || it.range != auto.range },
            element = p.element,
            stats = PetCombatStatsRules.statsFor(pet),
            health = PetDerivedNeeds.satisfaction(pet, gameState).coerceIn(0.0, DuelBalance.MAX_HEALTH),
            upgrades = p.upgradesFor(gameState.gameMode),
            petId = pet.id,
            beakAndClaws = pet.needs.beakAndClaws,
        )
    }

    /** Probabilidad de que el rival de la partida normal esté un nivel por encima (columna y mejora). */
    const val RIVAL_ONE_UP_CHANCE = 0.30

    /** Probabilidad, más baja, de que esté dos niveles por encima (el resto, igualado). */
    const val RIVAL_TWO_UP_CHANCE = 0.08

    /** Probabilidad de que lleve además una mejora más en su automática. */
    const val RIVAL_EXTRA_UPGRADE_CHANCE = 0.25

    /** Vida de más del rival por cada mascota de tu equipo después de la primera (+20 %). */
    const val RIVAL_HEALTH_PER_EXTRA_PET = 0.20

    /** Máximo de mascotas en tu equipo. */
    const val MAX_TEAM = 3

    /**
     * Cuántos niveles por encima de tu equipo sale el rival de la partida normal: 0 (igualado),
     * 1 ([RIVAL_ONE_UP_CHANCE]) o 2 ([RIVAL_TWO_UP_CHANCE]). Nunca por debajo.
     */
    fun rollRivalSteps(random: Random): Int {
        val r = random.nextDouble()
        return when {
            r < RIVAL_TWO_UP_CHANCE -> 2
            r < RIVAL_TWO_UP_CHANCE + RIVAL_ONE_UP_CHANCE -> 1
            else -> 0
        }
    }

    /**
     * El rival de la **partida normal** contra tu [team] (cada mascota con su luchador, en orden;
     * hasta [MAX_TEAM]). Siempre es **uno solo**, igual de fuerte o algo más que tu equipo:
     * - **Stats y nivel**: los de la mascota de más nivel del equipo. **Vida**: la mayor del
     *   equipo, +[RIVAL_HEALTH_PER_EXTRA_PET] por cada mascota de más (con 3, +40 %).
     * - **Especie**: al azar entre las que comparten algún tipo con alguna de tu equipo (para que
     *   haya algo que aprender); sus habilidades, de una fila de **sus** tipos, al azar.
     * - Se sortea cuántos niveles está por encima ([rollRivalSteps]: 0, 1 o 2).
     * - **Automática**: la columna automática más alta de tu equipo, subida esos niveles (por las
     *   columnas automáticas: 0, 1, 3 y 4).
     * - **Activa**: si alguna de tu equipo lleva una, de la columna activa más alta del equipo.
     * - **Mejoras** de su automática (si es de proyectil): las más que lleve una automática de tu
     *   equipo, más los niveles de arriba, más una con un [RIVAL_EXTRA_UPGRADE_CHANCE] (al azar en
     *   cada nivel del árbol).
     * Si a su fila le faltara esa columna (hoy están todas llenas), usaría la anterior del mismo hueco.
     */
    fun normalOpponent(
        team: List<Pair<PetEntity, DuelFighter>>,
        nameOf: (PetSpecies) -> String,
        random: Random = Random.Default,
    ): DuelFighter {
        require(team.isNotEmpty())
        val fighters = team.map { it.second }
        val types = team.flatMap { PetSkillsCatalog.typesOf(it.first.progression) }.toSet()
        val species = opponentSpecies.filter { sp -> typesOf(sp).any { it in types } }
            .ifEmpty { opponentSpecies }.random(random)
        val row = rowsOf(species).random(random)

        /** La de [columns] en el puesto [index] o, si a la fila le falta, la anterior de la lista. */
        fun pick(columns: List<SkillRange>, index: Int): PetSkillEntity? =
            (index.coerceIn(0, columns.lastIndex) downTo 0).firstNotNullOfOrNull { PetSkillsCatalog.skillAt(row, columns[it]) }

        val steps = rollRivalSteps(random)
        val autoColumns = SkillRange.auto
        val highestAuto = fighters.maxOf { autoColumns.indexOf(it.autoSkill.range ?: SkillRange.basic).coerceAtLeast(0) }
        val auto = pick(autoColumns, highestAuto + steps) ?: row.first()
        val manualColumns = SkillRange.manual
        val highestManual = fighters.mapNotNull { f -> f.manualSkill?.range?.let { manualColumns.indexOf(it) } }.maxOrNull()
        val manual = highestManual?.let { pick(manualColumns, it) }

        // Mejoras: las más que lleve una automática del equipo, más los niveles de arriba y, a veces, una más.
        val upgrades = if (SkillUpgradeTree.upgradable(auto)) {
            val base = fighters.maxOf { it.upgrades[it.autoSkill.id].orEmpty().size }
            val extra = if (random.nextDouble() < RIVAL_EXTRA_UPGRADE_CHANCE) 1 else 0
            val levels = SkillUpgradeTree.levelsFor(auto)
            val chosen = levels.take((base + steps + extra).coerceIn(0, levels.size)).map { it.options.random(random) }
            mapOf(auto.id to chosen)
        } else {
            emptyMap()
        }
        val lead = fighters.maxBy { it.level }
        val health = fighters.maxOf { it.health } * (1 + RIVAL_HEALTH_PER_EXTRA_PET * (fighters.size - 1))
        return DuelFighter(
            name = nameOf(species),
            species = species,
            level = lead.level,
            autoSkill = auto,
            manualSkill = manual,
            element = auto.element ?: species.element,
            stats = lead.stats,
            health = health,
            upgrades = upgrades,
        )
    }

    /**
     * Un rival para [pet]; [nameOf] da el nombre visible de su especie. [skills] fija sus dos
     * habilidades (automática, manual): las elige el jugador en los entrenamientos, y la especie
     * sale entre las que las tienen en sus tipos ([speciesUsing]). Si es null, especie al azar y
     * habilidades al azar de una de sus filas ([randomOpponentSkills]).
     */
    fun opponent(
        pet: PetEntity,
        nameOf: (PetSpecies) -> String,
        random: Random = Random.Default,
        skills: Pair<PetSkillEntity, PetSkillEntity?>? = null,
    ): DuelFighter {
        val species = if (skills == null) opponentSpecies.random(random)
        else speciesUsing(listOfNotNull(skills.first, skills.second)).ifEmpty { opponentSpecies }.random(random)
        val (auto, manual) = skills ?: randomOpponentSkills(species, random)
        // Un pájaro del mismo nivel y con todas las necesidades al máximo.
        val rival = PetEntity.newborn(nameOf(species), species, now = 0L, id = "duel-rival").let {
            withMaxNeeds(it.copy(progression = it.progression.copy(level = pet.progression.level)))
        }
        return DuelFighter(
            name = rival.name,
            species = species,
            level = rival.progression.level,
            autoSkill = auto,
            manualSkill = manual,
            element = auto.element ?: species.element,
            stats = PetCombatStatsRules.statsFor(rival),
            health = DuelBalance.MAX_HEALTH,
        )
    }

    /**
     * Dos habilidades al azar para un rival de [species]: una automática y una manual de una
     * misma fila de sus tipos (sin especie, la de una especie rival al azar).
     */
    fun randomOpponentSkills(
        species: PetSpecies? = null,
        random: Random = Random.Default,
    ): Pair<PetSkillEntity, PetSkillEntity> {
        val row = rowsOf(species ?: opponentSpecies.random(random)).random(random)
        val auto = row.filter { PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.AUTO_SLOT }.random(random)
        val manual = row.filter { PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.MANUAL_SLOT }.random(random)
        return auto to manual
    }

    /** [pet] con todas sus necesidades al máximo y despierto (para el rival y los entrenamientos). */
    internal fun withMaxNeeds(pet: PetEntity): PetEntity {
        val max = PetNeedsBalance.MAX_STAT
        return pet.copy(
            needs = pet.needs.copy(
                satiety = max, energy = max, happiness = max, hygiene = max,
                beakAndClaws = max, plumage = max, isSleeping = false,
            ),
        )
    }
}
