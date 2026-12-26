package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_status.domain.TrainingRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.SkillTraining
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * Una pluma: un bien **consumible** que se acumula en la bolsa y se gasta para aprender mejoras. La
 * define solo su [element] (uno de los 8) y su [rarity] (de 1 a 5 estrellas, que es el nivel de las
 * habilidades a las que sirve). Dos plumas del mismo elemento y rareza son la misma.
 */
@Serializable
data class FeatherEntity(val element: PetElement, val rarity: Int)

/** Plumas iguales (mismo elemento y rareza) acumuladas en la bolsa: [count] de [feather]. */
@Serializable
data class FeatherStack(val feather: FeatherEntity, val count: Int)

/**
 * Un regalo que está en el suelo de [biome], en ([x], [y]) (fracciones de 0 a 1 del escenario),
 * hasta que se recoge con un toque (GiftRules.pickUp). No desaparece solo. Es una cosa de estas: una
 * pluma ([feather]), monedas ([coins] > 0) o un manjar ([rareTreat]). [giver]: el nombre
 * de quien lo regaló; [giverId], su id (mientras siga en el suelo, esa mascota no trae otro).
 */
@Serializable
data class GroundGift(
    val id: String,
    // Clave nueva: las plumas de antes (por especie) no se cargan.
    @SerialName("featherItem") val feather: FeatherEntity? = null,
    val biome: Biome,
    val x: Double,
    val y: Double,
    val giver: String,
    val giverId: String = "",
    val coins: Int = 0,
    val rareTreat: Boolean = false,
)

/** Lo que pasa al dar una pluma a una mascota (ver [FeatherRules.give]). */
sealed interface FeatherResult {
    /**
     * Se ha gastado la pluma y la mascota ha empezado a entrenar [upgrade] de la habilidad [skillId]:
     * la aprenderá en [endsAt] (TrainingRules; con diamantes, antes).
     */
    data class TrainingStarted(val skillId: String, val upgrade: SkillUpgrade, val endsAt: Long) : FeatherResult

    /** La mascota no puede recibirla ([FeatherRules.refusal]): no se gasta. */
    data object Incompatible : FeatherResult

    /** No hay esa pluma en la bolsa. */
    data object Missing : FeatherResult
}

/** Por qué una mascota no puede recibir una pluma (ver [FeatherRules.refusal]). */
enum class FeatherRefusal {
    /** Es un huevo o un polluelo. */
    notAdult,

    /** Su elemento **primario** no es el de la pluma (el secundario no cuenta). */
    wrongElement,

    /** Ya está entrenando una mejora (una a la vez). */
    training,

    /** No conoce la habilidad de ese elemento y del nivel de la pluma, o ya no le quedan mejoras por aprender. */
    noSkill,
}

/**
 * Plumas: un inventario de consumibles. Cada una **enseña una mejora** de habilidad (el primer paso
 * de las mejoras; el segundo, asignarle un punto de habilidad: SkillUpgrades) y se gasta al hacerlo.
 * Ver docs/reglas-de-combate.md y docs/reglas-de-cuidado.md.
 * - Hay 40 clases: 8 elementos × 5 rarezas ([all]). Se acumulan en la bolsa
 *   ([GameStateEntity.feathers]) por elemento y rareza.
 * - Un ave suelta plumas del **elemento primario de su especie** y de rareza al azar entre 1 y la de
 *   su especie, o la suya si es de cría y tiene más ([drop]).
 * - **Regla:** una pluma mejora las habilidades de **su elemento** y del **nivel igual a su rareza**
 *   ([fits]): una de fuego de 3 estrellas, la activa 3 de fuego. En los niveles 1 y 2 hay dos (la
 *   pasiva y la activa de ese nivel). El nivel 6 no tiene plumas (no hay rareza 6).
 * - Solo la puede gastar una mascota adulta cuyo **elemento primario** sea el de la pluma (el
 *   secundario no cuenta) y que conozca la habilidad. Se gasta desde el árbol de mejoras: el jugador
 *   **elige la mejora** que aprende, en orden (SkillUpgrades.learnable: el centro o una que salga de
 *   otra ya aprendida), y la mascota la entrena hasta aprenderla (TrainingRules).
 * - Las regala una mascota con vínculo y bien cuidada (GiftRules; en el modo de pruebas, una cada
 *   minuto): caen al suelo de su bioma ([GroundGift]) y se quedan ahí hasta que se recogen
 *   (GiftRules.pickUp); entonces van a la bolsa.
 */
object FeatherRules {
    /** Las 40 plumas que existen: cada elemento con sus 5 rarezas. */
    val all: List<FeatherEntity> = PetElement.entries.flatMap { e -> (SpeciesRarity.MIN..SpeciesRarity.MAX).map { FeatherEntity(e, it) } }

    /** Una pluma que suelta un ave de [species] con [tier] estrellas: de su elemento primario y de rareza al azar entre 1 y [tier]. */
    fun drop(species: PetSpecies, random: Random, tier: Int = species.rarity): FeatherEntity =
        FeatherEntity(species.element, random.nextInt(SpeciesRarity.MIN, tier.coerceAtLeast(SpeciesRarity.MIN) + 1))

    /** La pluma que hace falta para aprender las mejoras de [skill] (su elemento y su nivel), o null si no se aprenden con plumas. */
    fun featherFor(skill: PetSkillEntity): FeatherEntity? {
        val element = skill.element ?: return null
        val level = skill.range?.level ?: return null
        return if (SkillUpgrades.learnableWithFeathers(skill)) FeatherEntity(element, level) else null
    }

    /**
     * Las habilidades de [pet] a las que [feather] puede enseñar una mejora: si el elemento primario de
     * [pet] es el de la pluma, las de ese elemento y de nivel igual a su rareza que conoce (en el
     * modo de pruebas, todas) y que aún tienen mejoras por aprender.
     */
    fun skillsFor(gameState: GameStateEntity, pet: PetEntity, feather: FeatherEntity): List<PetSkillEntity> {
        val p = pet.progression
        return PetSkillsCatalog.combatSkills.filter { skill ->
            skill.element == feather.element && skill.range?.level == feather.rarity &&
                SkillUpgrades.learnableWithFeathers(skill) &&
                skill.element == p.element && PetSkillsCatalog.canEquip(p, skill, gameState.gameMode) &&
                learnable(gameState, pet, skill).isNotEmpty()
        }
    }

    /**
     * Las mejoras de [skill] que [pet] puede aprender ya (SkillUpgrades.learnable sobre las que sabe en
     * el modo de la partida).
     */
    fun learnable(gameState: GameStateEntity, pet: PetEntity, skill: PetSkillEntity): List<SkillUpgrade> =
        SkillUpgrades.learnable(skill, pet.progression.learnedOf(gameState.gameMode, skill.id))

    /** Si [feather] sirve para [skill]: del mismo elemento y de rareza igual a su nivel. */
    fun fits(feather: FeatherEntity, skill: PetSkillEntity): Boolean = featherFor(skill) == feather

    /** Las plumas de la bolsa que sirven para [skill] ([fits]); la primera es la que gasta aprender desde el árbol. */
    fun feathersFor(gameState: GameStateEntity, skill: PetSkillEntity): List<FeatherStack> =
        gameState.feathers.filter { fits(it.feather, skill) }

    /** Por qué [pet] no puede recibir [feather] ahora, o null si puede. */
    fun refusal(gameState: GameStateEntity, pet: PetEntity, feather: FeatherEntity): FeatherRefusal? = when {
        pet.isEgg || pet.species.isChick -> FeatherRefusal.notAdult
        feather.element != pet.progression.element -> FeatherRefusal.wrongElement
        pet.isTraining -> FeatherRefusal.training
        skillsFor(gameState, pet, feather).isEmpty() -> FeatherRefusal.noSkill
        else -> null
    }

    /**
     * Deja en el suelo del bioma de [giver] la pluma [feather] que regala, en un sitio al azar de la
     * franja del suelo, hasta que se recoja.
     */
    fun dropOnGround(gameState: GameStateEntity, giver: PetEntity, feather: FeatherEntity, now: Long, random: Random): GameStateEntity =
        dropGift(gameState, giver, now, random) { it.copy(feather = feather) }

    /** Deja en el suelo del bioma de [giver] un regalo (lo que ponga [what]) en un sitio al azar de la franja del suelo. */
    fun dropGift(
        gameState: GameStateEntity,
        giver: PetEntity,
        now: Long,
        random: Random,
        what: (GroundGift) -> GroundGift,
    ): GameStateEntity {
        val ground = GroundGift(
            id = "gift-$now-${giver.id}",
            biome = giver.biome,
            x = random.nextDouble(0.12, 0.88),
            y = random.nextDouble(0.70, 0.88),
            giver = giver.name,
            giverId = giver.id,
        )
        return gameState.copy(groundGifts = gameState.groundGifts + what(ground))
    }

    /** Cuántas plumas de [feather] hay en la bolsa. */
    fun countOf(gameState: GameStateEntity, feather: FeatherEntity): Int =
        gameState.feathers.firstOrNull { it.feather == feather }?.count ?: 0

    /** La partida con una pluma más de [feather] en la bolsa. */
    fun add(gameState: GameStateEntity, feather: FeatherEntity): GameStateEntity =
        gameState.copy(feathers = plusOne(gameState.feathers, feather))

    /** [stacks] con una más de [feather], ordenadas por elemento y rareza. */
    private fun plusOne(stacks: List<FeatherStack>, feather: FeatherEntity): List<FeatherStack> {
        val next = if (stacks.any { it.feather == feather }) {
            stacks.map { if (it.feather == feather) it.copy(count = it.count + 1) else it }
        } else {
            stacks + FeatherStack(feather, 1)
        }
        return next.sortedWith(compareBy({ it.feather.element.ordinal }, { it.feather.rarity }))
    }

    /** La partida con una pluma menos de [feather] (si se acaba, desaparece de la bolsa). */
    private fun remove(gameState: GameStateEntity, feather: FeatherEntity): GameStateEntity =
        gameState.copy(
            feathers = gameState.feathers
                .map { if (it.feather == feather) it.copy(count = it.count - 1) else it }
                .filter { it.count > 0 },
        )

    /**
     * Da una pluma [feather] de la bolsa a la mascota [petId] para que aprenda la mejora [upgrade] de su
     * habilidad [skillId] (una de [skillsFor] y una de las que ya puede aprender, [learnable]) en [now]:
     * se gasta la pluma y la mascota empieza a entrenarla (TrainingRules.durationOf). Si no puede, no
     * cambia nada.
     */
    fun give(
        gameState: GameStateEntity,
        feather: FeatherEntity,
        petId: String,
        skillId: String,
        upgrade: SkillUpgrade,
        now: Long,
    ): Pair<GameStateEntity, FeatherResult> {
        if (countOf(gameState, feather) <= 0) return gameState to FeatherResult.Missing
        val pet = gameState.byId(petId)
        if (pet == null || refusal(gameState, pet, feather) != null) return gameState to FeatherResult.Incompatible
        val skill = skillsFor(gameState, pet, feather).firstOrNull { it.id == skillId } ?: return gameState to FeatherResult.Incompatible
        if (upgrade !in learnable(gameState, pet, skill)) return gameState to FeatherResult.Incompatible
        val mode = gameState.gameMode ?: GameMode.test
        val training = SkillTraining(skill.id, upgrade, mode, startedAt = now, endsAt = now + TrainingRules.durationOf(skill, upgrade))
        val state = remove(gameState, feather).replace(pet.copy(training = training))
        return state to FeatherResult.TrainingStarted(skill.id, upgrade, training.endsAt)
    }

    /**
     * Desde el árbol de mejoras: aprende [upgrade] de la habilidad [skillId] de [petId] gastando la
     * primera pluma de la bolsa que sirva ([feathersFor]). Como [give].
     */
    fun learn(gameState: GameStateEntity, petId: String, skillId: String, upgrade: SkillUpgrade, now: Long): Pair<GameStateEntity, FeatherResult> {
        val skill = PetSkillsCatalog.combatSkill(skillId) ?: return gameState to FeatherResult.Incompatible
        val feather = feathersFor(gameState, skill).firstOrNull()?.feather ?: return gameState to FeatherResult.Missing
        return give(gameState, feather, petId, skillId, upgrade, now)
    }
}
