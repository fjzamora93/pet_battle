package com.petbattle.features.combat.domain

import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.secondaryElements
import com.petbattle.shared_features.pet_skills.domain.secondaryMaxLevel
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.species_cards.domain.SpeciesBonus
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * Modos de combate que se eligen al entrar:
 * - [Normal] ("Entrenamiento", solo en la partida normal): eliges tu equipo y el rival sale ajustado
 *   a él (DuelSetup.normalOpponent).
 * - [Quick] ("Combate rápido", modo de pruebas): sin elegir nada, la mascota seleccionada contra un
 *   rival al azar de su nivel.
 * - [Training] ("Entrenamiento", modo de pruebas): eliges las habilidades del rival (también si
 *   lleva pasiva o no) y tu equipo; el rival es del nivel de la de más nivel de tu equipo y se dibuja
 *   con el modelo de referencia (tu mascota, con el suyo).
 * - [Campaign]: un escenario de la campaña, contra su jefe o sus oleadas (en el modo de pruebas, con
 *   todo el mapa abierto y sin progreso).
 * - [CampaignBeta]: lo mismo, con otras reglas (BetaCampaign): más oleadas, oro de combate y pausas entre ellas.
 * En el modo de pruebas tu equipo lucha siempre con la vida y los stats al máximo.
 */
enum class DuelMode {
    Normal, Quick, Training,

    /** Un escenario de la campaña, contra su jefe (ver CampaignBoss). */
    Campaign,

    /** Un escenario de la campaña con las reglas de la Beta (ver BetaCampaign). */
    CampaignBeta;

    /** Se elige un punto del mapa de la campaña, y ganarlo cuenta para su progreso. */
    val isCampaign: Boolean get() = this == Campaign || this == CampaignBeta

    /** Tu mascota lucha con la vida y los stats al máximo y el rival se dibuja con el modelo de referencia. */
    val maxStats: Boolean get() = this == Training

    /** Se eligen las habilidades del rival. */
    val pickRivalSkills: Boolean get() = this == Training
}

/**
 * Uno de los dos pájaros de un duelo, tal como sale al combate: quién es, sus habilidades
 * ([passiveSkill], la pasiva: al chocar o un halo; [autoSkill], que se lanza sola cada vez que se
 * recarga, y [manualSkill], que se lanza al tocar la pantalla o, en el rival, cuando decide su
 * IA; cualquiera puede faltar), sus stats de combate y con cuánta vida empieza ([health], su
 * satisfacción global). [element] decide la partícula de las que no tienen hoja propia (las básicas).
 */
data class DuelFighter(
    val name: String,
    val species: PetSpecies,
    val level: Int,
    val autoSkill: PetSkillEntity?,
    val manualSkill: PetSkillEntity?,
    val element: PetElement,
    val stats: PetCombatStats,
    val health: Double,
    /** Mejoras de sus habilidades de proyectil (por id; ver SkillUpgrades). */
    val upgrades: Map<String, List<SkillUpgrade>> = emptyMap(),
    /** La mascota de la partida que es (null en el rival). */
    val petId: String? = null,
    /** Su tamaño respecto a un pájaro normal: se ve y se le golpea en proporción (oleadas de la campaña). */
    val sizeFactor: Double = 1.0,
    /** Su velocidad de vuelo respecto a la normal (oleadas de la campaña). */
    val speedFactor: Double = 1.0,
    /** Su pasiva (hueco pasivo): una al chocar (nivel 1) o un halo (nivel 2); null, ninguna. */
    val passiveSkill: PetSkillEntity? = null,
    /** Es un señuelo (minijuego del señuelo): no ataca y cada golpe le quita 1 de vida. */
    val decoy: Boolean = false,
    /**
     * Con qué señuelo se dibuja (los rivales de los escenarios intermedios de la campaña); null, con el
     * pájaro de su especie. Es solo la apariencia: lucha igual que cualquier rival.
     */
    val look: DecoyKind? = null,
    /** Las mejoras del nivel de su especie (SpeciesLevels): solo las tienen tus mascotas; los rivales, nunca. */
    val bonus: SpeciesBonus = SpeciesBonus.none,
    /** La parte de [health] que viene de [bonus]. */
    val bonusHealth: Double = 0.0,
) {
    /** Su vida sin la del nivel de su especie: con la que se calcula la de los rivales, para que no suban con ella. */
    val baseHealth: Double get() = health - bonusHealth

    /** Sus habilidades activas: la automática y la manual, las que tenga. */
    val skills: List<PetSkillEntity> get() = listOfNotNull(autoSkill, manualSkill)
}

/**
 * Las tres habilidades con las que sale un pájaro: [passive] (hueco pasivo), [auto] (automática) y
 * [manual]; null, ese hueco vacío. La eligen el jugador para el rival en los entrenamientos y
 * las simulaciones.
 */
data class DuelLoadout(val passive: PetSkillEntity?, val auto: PetSkillEntity?, val manual: PetSkillEntity?) {
    val skills: List<PetSkillEntity> get() = listOfNotNull(passive, auto, manual)
}

/**
 * Cómo se preparan los dos pájaros de un duelo:
 *
 * - **Tu mascota** lucha con sus stats de ahora (con lo que le resten sus necesidades), con sus
 *   tres huecos (la pasiva equipada o la de nivel 1 de su elemento, la automática equipada o la
 *   básica de su elemento, y la manual si tiene) y con tanta vida como su satisfacción global.
 * - En los **entrenamientos** ([player] con `testMode`), tu mascota sale como si tuviera todas sus
 *   necesidades al máximo: vida 100 y stats completos (los de su nivel), igual que el rival. No
 *   cambia la partida guardada.
 * - En los entrenamientos el jugador puede elegir también las habilidades del rival
 *   ([opponent] con `skills`), con pasiva o sin ella; la especie del rival sale entre las que
 *   tienen esos tipos.
 * - **El rival** solo usa habilidades de los tipos de su especie ([typesOf]: una paloma, luz y
 *   agua). Es un pájaro de una especie al azar de [opponentSpecies], del mismo nivel, con todas
 *   sus necesidades al máximo (vida llena, stats completos) y, como tus huecos, una pasiva al
 *   azar, una automática al azar de las automáticas (niveles 1, 2 y 3) y una manual al azar (4, 5
 *   y 6), las tres de una misma fila (uno de sus tipos) de la cuadrícula, hasta donde le deja su rareza ([canUse]).
 */
object DuelSetup {
    /** Especies con las que puede tocar el rival: las adultas (todas tienen su hoja de frames). */
    val opponentSpecies: List<PetSpecies> get() = PetSpecies.adults

    /** Los tipos de [species]: su elemento (primario) y sus secundarios. */
    fun typesOf(species: PetSpecies): List<PetElement> = listOf(species.element) + species.secondaryElements

    /** Si [species] puede usar [skill]: la misma regla que tus mascotas (PetSkillsCatalog.canEverUse). */
    fun canUse(species: PetSpecies, skill: PetSkillEntity): Boolean =
        PetSkillsCatalog.canEverUse(species.element, species.secondaryElements, species.secondaryMaxLevel, skill)

    /**
     * Filas de la cuadrícula de los tipos de [species], solo con lo que puede usar ([canUse]: las de sus secundarios
     * llegan hasta el tope de su rareza): lo único que puede llevar como rival.
     */
    fun rowsOf(species: PetSpecies): List<List<PetSkillEntity>> =
        PetSkillsCatalog.combatGrid.filter { it.first().element in typesOf(species) }.map { row -> row.filter { canUse(species, it) } }

    /** La fila entera de su elemento primario: de donde sale lo que la de un secundario no puede dar. */
    private fun primaryRow(species: PetSpecies): List<PetSkillEntity> =
        PetSkillsCatalog.combatGrid.first { it.first().element == species.element }

    /** Especies rivales que pueden usar todas estas [skills] ([canUse]). */
    fun speciesUsing(skills: List<PetSkillEntity>): List<PetSpecies> =
        opponentSpecies.filter { sp -> skills.all { canUse(sp, it) } }

    fun player(pet: PetEntity, gameState: GameStateEntity, testMode: Boolean = false): DuelFighter {
        if (testMode) {
            val maxed = withMaxNeeds(pet)
            return player(maxed, gameState).copy(
                stats = PetCombatStatsRules.statsFor(maxed),
                health = DuelBalance.maxHealth(pet.progression.level) + bonusHealth(pet, gameState),
                bonusHealth = bonusHealth(pet, gameState),
            )
        }
        val p = pet.progression
        val satisfaction = (PetDerivedNeeds.satisfaction(pet, gameState) / 100.0).coerceIn(0.0, 1.0)
        val bonusHealth = bonusHealth(pet, gameState) * satisfaction
        // Solo lo que puede usar en el modo de la partida (en la normal, lo que conoce).
        fun usable(skill: PetSkillEntity?) = skill?.takeIf { PetSkillsCatalog.canEquip(p, it, gameState.gameMode) }
        val auto = usable(PetSkillsCatalog.autoSkillFor(p)) ?: PetSkillsCatalog.basicAttackFor(p)
        return DuelFighter(
            name = pet.name,
            species = pet.species,
            level = p.level,
            passiveSkill = usable(PetSkillsCatalog.passiveSkillFor(p)),
            autoSkill = auto,
            // Pueden ser del mismo nivel (si es la misma, es una sola habilidad: ver DuelFlyer.autoSkill).
            manualSkill = usable(PetSkillsCatalog.manualSkillFor(p)),
            element = p.element,
            stats = PetCombatStatsRules.statsFor(pet),
            // La vida máxima de su nivel (con la de más del nivel de su especie), por la satisfacción global (0..100 → 0..1).
            health = DuelBalance.maxHealth(p.level) * satisfaction + bonusHealth,
            bonusHealth = bonusHealth,
            bonus = SpeciesCardRules.bonusOf(gameState, pet.species),
            upgrades = p.upgradesFor(gameState.gameMode),
            petId = pet.id,
        )
    }

    /** Vida de más de [pet] por el nivel de su especie, con las necesidades al máximo. */
    private fun bonusHealth(pet: PetEntity, gameState: GameStateEntity): Double =
        SpeciesCardRules.bonusOf(gameState, pet.species).healthPerLevel * pet.progression.level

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
     *   equipo (sin contar el nivel de especie), +[RIVAL_HEALTH_PER_EXTRA_PET] por cada mascota de más (con 3, +40 %).
     * - **Especie**: al azar entre las que comparten algún tipo con alguna de tu equipo (para que
     *   haya algo que aprender); sus habilidades, de una fila de **sus** tipos, al azar.
     * - Se sortea cuántos niveles está por encima ([rollRivalSteps]: 0, 1 o 2).
     * - **Automática**: la columna automática más alta de tu equipo, subida esos niveles (por las
     *   columnas automáticas: niveles 1, 2 y 3).
     * - **Pasiva**: del nivel de pasiva más alto que lleve tu equipo (1 o 2); si nadie lleva, ninguna.
     * - **Activa**: si alguna de tu equipo lleva una, de la columna activa más alta del equipo.
     * - **Mejoras** de su automática: tantas como las más que lleve una automática de tu equipo,
     *   más los niveles de arriba, más una con un [RIVAL_EXTRA_UPGRADE_CHANCE]; elegidas al azar
     *   de su árbol, respetando las ramas (SkillUpgrades.randomPath).
     * Lo que la fila de un secundario no le da, por el tope de su rareza ([canUse]), lo lleva de su primario.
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

        // Lo que su secundario no le da (por el tope de su rareza) lo lleva de su primario: no sale más débil.
        val primary = primaryRow(species)

        /** La de [columns] en el puesto [index]: de su fila o de la de su primario; si faltara en las dos, la anterior de la lista. */
        fun pick(columns: List<SkillRange>, index: Int): PetSkillEntity? =
            (index.coerceIn(0, columns.lastIndex) downTo 0).firstNotNullOfOrNull {
                PetSkillsCatalog.skillAt(row, columns[it]) ?: PetSkillsCatalog.skillAt(primary, columns[it])
            }

        val steps = rollRivalSteps(random)
        val autoColumns = SkillRange.auto
        val highestAuto = fighters.maxOf { autoColumns.indexOf(it.autoSkill?.range ?: SkillRange.basic).coerceAtLeast(0) }
        val auto = pick(autoColumns, highestAuto + steps) ?: PetSkillsCatalog.skillAt(row, SkillRange.basic)!!
        val passiveColumns = SkillRange.passive
        // Si nadie de tu equipo lleva pasiva, el rival tampoco.
        val highestPassive = fighters.mapNotNull { f -> f.passiveSkill?.range?.let { passiveColumns.indexOf(it) } }.maxOrNull()
        val passive = highestPassive?.let { pick(passiveColumns, it) }
        val manualColumns = SkillRange.manual
        val highestManual = fighters.mapNotNull { f -> f.manualSkill?.range?.let { manualColumns.indexOf(it) } }.maxOrNull()
        val manual = highestManual?.let { pick(manualColumns, it) }

        // Mejoras: tantas como las más que lleve una automática del equipo, más los niveles de arriba y, a veces, una más.
        val upgrades = run {
            val base = fighters.maxOf { f -> f.autoSkill?.let { f.upgrades[it.id] }.orEmpty().size }
            val extra = if (random.nextDouble() < RIVAL_EXTRA_UPGRADE_CHANCE) 1 else 0
            // Al azar por el árbol, respetando las ramas (SkillUpgrades.randomPath).
            val chosen = SkillUpgrades.randomPath(auto, (base + steps + extra).coerceAtLeast(0), random)
            mapOf(auto.id to chosen)
        }
        val lead = fighters.maxBy { it.level }
        val health = fighters.maxOf { it.baseHealth } * (1 + RIVAL_HEALTH_PER_EXTRA_PET * (fighters.size - 1))
        return DuelFighter(
            name = nameOf(species),
            species = species,
            level = lead.level,
            passiveSkill = passive,
            autoSkill = auto,
            manualSkill = manual,
            element = auto.element ?: species.element,
            stats = lead.stats,
            health = health,
            upgrades = upgrades,
        )
    }

    /**
     * Un rival para [pet]; [nameOf] da el nombre visible de su especie. [skills] fija sus
     * habilidades (pasiva, automática, manual; cualquiera puede faltar): las elige el jugador en los
     * entrenamientos, y la especie sale entre las que las tienen en sus tipos ([speciesUsing]). Si
     * es null, especie al azar y habilidades al azar de una de sus filas ([randomOpponentSkills]).
     */
    fun opponent(
        pet: PetEntity,
        nameOf: (PetSpecies) -> String,
        random: Random = Random.Default,
        skills: DuelLoadout? = null,
    ): DuelFighter {
        val species = if (skills == null) opponentSpecies.random(random)
        else speciesUsing(skills.skills).ifEmpty { opponentSpecies }.random(random)
        val (passive, auto, manual) = skills ?: randomOpponentSkills(species, random)
        // Un pájaro del mismo nivel y con todas las necesidades al máximo.
        val rival = PetEntity.newborn(nameOf(species), species, now = 0L, id = "duel-rival").let {
            withMaxNeeds(it.copy(progression = it.progression.copy(level = pet.progression.level)))
        }
        return DuelFighter(
            name = rival.name,
            species = species,
            level = rival.progression.level,
            passiveSkill = passive,
            autoSkill = auto,
            manualSkill = manual,
            element = (auto ?: manual ?: passive)?.element ?: species.element,
            stats = PetCombatStatsRules.statsFor(rival),
            health = DuelBalance.maxHealth(rival.progression.level),
        )
    }

    /**
     * [rival] (uno de [opponent]) con el nivel [level]: su vida y sus stats, los de su especie a ese
     * nivel con todas las necesidades al máximo; la especie y las habilidades no cambian. En el
     * entrenamiento del modo de pruebas, el nivel de la de más nivel de tu equipo.
     */
    fun atLevel(rival: DuelFighter, level: Int): DuelFighter {
        if (level == rival.level) return rival
        val pet = PetEntity.newborn(rival.name, rival.species, now = 0L, id = "duel-rival").let {
            withMaxNeeds(it.copy(progression = it.progression.copy(level = level)))
        }
        return rival.copy(level = level, stats = PetCombatStatsRules.statsFor(pet), health = DuelBalance.maxHealth(level))
    }

    /**
     * Habilidades al azar para un rival de [species]: una pasiva, una automática y una manual de
     * una misma fila de sus tipos (sin especie, la de una especie rival al azar); el hueco para el que su
     * secundario no tenga ninguna que pueda usar, de la de su primario.
     */
    fun randomOpponentSkills(
        species: PetSpecies? = null,
        random: Random = Random.Default,
    ): DuelLoadout {
        val bird = species ?: opponentSpecies.random(random)
        val row = rowsOf(bird).random(random)
        fun inSlot(slot: Int) = row.filter { PetSkillsCatalog.slotOf(it) == slot }
            .ifEmpty { primaryRow(bird).filter { PetSkillsCatalog.slotOf(it) == slot } }.random(random)
        return DuelLoadout(
            passive = inSlot(PetSkillsCatalog.PASSIVE_SLOT),
            auto = inSlot(PetSkillsCatalog.AUTO_SLOT),
            manual = inSlot(PetSkillsCatalog.MANUAL_SLOT),
        )
    }

    /** [pet] con todas sus necesidades al máximo y despierto (para el rival y los entrenamientos). */
    internal fun withMaxNeeds(pet: PetEntity): PetEntity {
        val max = PetNeedsBalance.MAX_STAT
        return pet.copy(
            needs = pet.needs.copy(
                satiety = max, energy = max, happiness = max, hygiene = max, isSleeping = false,
            ),
        )
    }
}
