package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlinx.serialization.Serializable
import kotlin.random.Random

/** Una pluma de colección: de una especie ([species]) y con una rareza de 1 a 5 estrellas ([rarity]). */
@Serializable
data class FeatherEntity(val species: PetSpecies, val rarity: Int)

/** Plumas iguales acumuladas en la bolsa: [count] de [feather]. */
@Serializable
data class FeatherStack(val feather: FeatherEntity, val count: Int)

/**
 * Un regalo que está en el suelo de [biome], en ([x], [y]) (fracciones de 0 a 1 del escenario),
 * hasta que se recoge con un toque (GiftRules.pickUp). No desaparece solo. Es una cosa de estas: una
 * pluma de colección ([feather]), monedas ([coins] > 0) o un manjar ([rareTreat]). [giver]: el nombre
 * de quien lo regaló; [giverId], su id (mientras siga en el suelo, esa mascota no trae otro).
 */
@Serializable
data class GroundGift(
    val id: String,
    val feather: FeatherEntity? = null,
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
    /** La mascota ha ganado un punto de habilidad (ahora tiene [points]); se ha gastado la pluma. */
    data class PointGained(val points: Int) : FeatherResult

    /** La mascota no tiene el elemento de la pluma (o es huevo o polluelo): no se gasta. */
    data object Incompatible : FeatherResult

    /** No hay esa pluma en la bolsa. */
    data object Missing : FeatherResult
}

/**
 * Plumas de colección: cada una da **un punto de habilidad** a la mascota que la recibe, para gastarlo
 * libremente en el árbol de mejoras de cualquiera de sus habilidades (SkillUpgrades).
 * Ver docs/reglas-de-combate.md y docs/reglas-de-cuidado.md.
 * - Una especie de rareza N da plumas de rareza entre 1 y N, al azar ([drop]).
 * - Se acumulan en la bolsa de la partida ([GameStateEntity.feathers]).
 * - Las regala una mascota con vínculo y bien cuidada (GiftRules): caen al suelo de su bioma
 *   ([GroundGift]) y se quedan ahí hasta que se recogen (GiftRules.pickUp); entonces van a la bolsa.
 * - Cada pluma conseguida se apunta además en el **álbum** ([GameStateEntity.featherAlbum]), que no
 *   baja al gastarlas.
 * - Una pluma se da a **una** mascota adulta que tenga el elemento de la pluma (el primario de su
 *   especie) entre los suyos ([canReceive]): gana 1 punto de habilidad y se gasta la pluma.
 */
object FeatherRules {
    /** Elemento de la pluma: el primario de su especie. */
    fun elementOf(feather: FeatherEntity): PetElement = feather.species.element

    /** Una pluma que suelta un ave de [species]: rareza al azar entre 1 y la de la especie. */
    fun drop(species: PetSpecies, random: Random): FeatherEntity =
        FeatherEntity(species, random.nextInt(SpeciesRarity.MIN, species.rarity.coerceAtLeast(SpeciesRarity.MIN) + 1))

    /** Si [pet] puede recibir [feather]: adulta y con el elemento de la pluma entre sus tipos. */
    fun canReceive(pet: PetEntity, feather: FeatherEntity): Boolean =
        !pet.isEgg && !pet.species.isChick && elementOf(feather) in PetSkillsCatalog.typesOf(pet.progression)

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

    /** La partida con una pluma más de [feather] en la bolsa (y apuntada en el álbum). */
    fun add(gameState: GameStateEntity, feather: FeatherEntity): GameStateEntity =
        gameState.copy(feathers = plusOne(gameState.feathers, feather), featherAlbum = plusOne(gameState.featherAlbum, feather))

    /** [stacks] con una más de [feather], ordenadas por especie y rareza. */
    private fun plusOne(stacks: List<FeatherStack>, feather: FeatherEntity): List<FeatherStack> {
        val next = if (stacks.any { it.feather == feather }) {
            stacks.map { if (it.feather == feather) it.copy(count = it.count + 1) else it }
        } else {
            stacks + FeatherStack(feather, 1)
        }
        return next.sortedWith(compareBy({ it.feather.species.ordinal }, { it.feather.rarity }))
    }

    /** Cuántas plumas de [feather] se han conseguido en total (el álbum: aunque ya se hayan gastado). */
    fun collectedOf(gameState: GameStateEntity, feather: FeatherEntity): Int =
        gameState.featherAlbum.firstOrNull { it.feather == feather }?.count ?: 0

    /** La partida con una pluma menos de [feather] (si se acaba, desaparece de la bolsa). */
    private fun remove(gameState: GameStateEntity, feather: FeatherEntity): GameStateEntity =
        gameState.copy(
            feathers = gameState.feathers
                .map { if (it.feather == feather) it.copy(count = it.count - 1) else it }
                .filter { it.count > 0 },
        )

    /**
     * Da una pluma [feather] de la bolsa a la mascota [petId]: gana un punto de habilidad y se gasta
     * la pluma. Si no puede recibirla, no cambia nada.
     */
    fun give(gameState: GameStateEntity, feather: FeatherEntity, petId: String): Pair<GameStateEntity, FeatherResult> {
        if (countOf(gameState, feather) <= 0) return gameState to FeatherResult.Missing
        val pet = gameState.byId(petId)
        if (pet == null || !canReceive(pet, feather)) return gameState to FeatherResult.Incompatible
        val p = pet.progression.let { it.copy(skillPoints = it.skillPoints + POINTS_PER_FEATHER) }
        val state = remove(gameState, feather).replace(pet.copy(progression = p))
        return state to FeatherResult.PointGained(p.skillPoints)
    }

    /** Puntos de habilidad que da cada pluma. */
    const val POINTS_PER_FEATHER = 1
}
