package com.petbattle.shared_features.pet_status.domain.entities

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Una mascota criada: quién es ([id], [name], [species]), dónde vive ([biome]), cómo está
 * ([needs]) y cómo ha progresado ([progression]). Necesidades y progresión son
 * entidades separadas con sus propias reglas. Mientras es polluelo, [meals] cuenta lo que
 * ha comido para decidir en qué especie se convierte (crece pasado su tiempo, [growsAt], si ha comido).
 */
@Serializable
data class PetEntity(
    val id: String,
    val name: String,
    val species: PetSpecies,
    // Claves JSON antiguas ("status", "skills") para no romper partidas guardadas.
    @SerialName("status") val needs: PetNeedsEntity,
    @SerialName("skills") val progression: PetProgressionEntity,
    /** Partidas antiguas sin bioma: el primero de su especie. */
    val biome: Biome = species.biomes.first(),
    /** Veces que ha comido cada comida siendo polluelo. */
    val meals: Map<Food, Int> = emptyMap(),
    /**
     * Especie en la que crecerá este polluelo, decida lo que decida su comida. La tienen los
     * nacidos de una pareja (la de sus padres); `null` = la decide la comida (GrowthRules).
     */
    val destinedSpecies: PetSpecies? = null,
    /** Huevo o polluelo de cría: sus dos padres, que le dejan su herencia al crecer (InheritanceRules); vacío en los demás. */
    val parents: List<PetParent> = emptyList(),
    /** La rareza con la que nació si es de cría (BreedingRules.childTier); 0 en las demás, que tienen la de su especie. */
    val bornTier: Int = 0,
    /**
     * Si **nació de una pareja** (cría), también ya de adulta. Le cambia algunas reglas: puede llevar a la vez las ramas de mejoras que
     * heredó ([inheritedFor]).
     */
    val bornFromBreeding: Boolean = false,
    /** Si no es `null`, aún es un huevo: eclosiona en este instante (ms epoch). */
    val hatchesAt: Long? = null,
    /**
     * Polluelo: instante (ms epoch) desde el que puede crecer a su especie adulta, si ha comido (GrowthRules). `null` hasta que
     * se fija, al nacer (o al cargar una partida de antes de que el crecimiento fuera por tiempo).
     */
    val growsAt: Long? = null,
    /** La mejora de habilidad que está entrenando (TrainingRules); null si no entrena ninguna. */
    val training: SkillTraining? = null,
    /** Último día (fecha local, ver DayCycle.dayAt) en que crió con su pareja. */
    val lastBreedingDay: Long = -1,
    /** Última vez (ms epoch) que se tiró el dado de su regalo (GiftRules); 0 = aún nunca. */
    val lastGiftRollAt: Long = 0,
    /** Su récord en el minijuego del señuelo: señuelos derribados en una partida. */
    val decoyRecord: Int = 0,
    /** Puntos de vínculo (BondRules): suben cuidándola y bajan si se la descuida. Los corazones se calculan. */
    val bond: Double = 0.0,
    /** Su antojo mientras tiene hambre (CravingRules); null si no tiene hambre. */
    val craving: Food? = null,
    /** Su deseo de ahora (WishRules); null si no desea nada. */
    val wish: PetWish? = null,
    /** Día local (DayCycle.dayAt) de los deseos de [wishesToday]. */
    val wishDay: Long = -1,
    /** Deseos que ha tenido ese día (como mucho WishRules.MAX_WISHES_PER_DAY). */
    val wishesToday: Int = 0,
    /** Última vez (ms epoch) que se tiró el dado de un deseo; 0 = aún nunca. */
    val lastWishRollAt: Long = 0,
    /** Última vez (ms epoch) que el señuelo le dio vínculo (una vez cada BondRules.DECOY_BOND_INTERVAL_MS). */
    val lastDecoyBondAt: Long = 0,
    /**
     * Se la acostó cuando pedía dormir: si se despierta sola (sin despertarla), está descansada y gana
     * vínculo (GameRules.advanceAll, SleepRules).
     */
    val napPending: Boolean = false,
    /** Última vez (ms epoch) que se despertó descansada de una siesta completa; 0 = aún nunca. */
    val lastRestedAt: Long = 0,
    /** Etapa del tutorial en la que se crió (TutorialRules), guiada; null si no es de las guiadas. */
    val tutorialStage: Int? = null,
) {
    /**
     * Rareza, de 1 a 5 estrellas. La de su especie (PetSpecies.rarity) es la mínima: las de cría nacen con más
     * ([bornTier]). En un huevo o polluelo con la especie decidida cuenta ya la de la especie a la que crecerá.
     */
    val tier: Int get() = maxOf((destinedSpecies ?: species).rarity, bornTier)

    /** Huevo o polluelo de una pareja, aún sin crecer: no ocupa sitio (GameRules.isFull), porque sus padres se irán. */
    val isBredChild: Boolean get() = parents.isNotEmpty()

    /** Las mejoras de la habilidad [skillId] que heredó y no se bloquean entre sí (SkillUpgrades.blockedBy); vacío si no nació de cría. */
    fun inheritedFor(mode: GameMode?, skillId: String): List<SkillUpgrade> =
        if (!bornFromBreeding) emptyList()
        else (if (mode == GameMode.normal) progression.inheritedUpgrades else progression.testInheritedUpgrades)[skillId].orEmpty()

    /** Todavía es un huevo: no se puede seleccionar ni cuidar, y no vive el tiempo. */
    val isEgg: Boolean get() = hatchesAt != null

    /** Está entrenando una mejora de habilidad: no puede combatir hasta que termine (TrainingRules). */
    val isTraining: Boolean get() = training != null

    /**
     * Biomas donde vive la mascota, según su especie. Se calcula (no se guarda) para que
     * cambiar el mapeo especie -> biomas actualice también las partidas guardadas.
     */
    val biomes: List<Biome> get() = species.biomes

    /** Comidas que acepta, según su especie (calculado, igual que [biomes]). */
    val diet: List<Food> get() = species.diet

    companion object {
        /** Una mascota nueva de nivel 0 de [species] (en los juegos normales, siempre polluelo). */
        fun newborn(
            name: String,
            species: PetSpecies,
            now: Long,
            id: String? = null,
            biome: Biome = species.biomes.first(),
        ) = PetEntity(
            id = id ?: "${species.name}-$now",
            name = name,
            species = species,
            needs = PetNeedsEntity.initial(now),
            progression = PetProgressionEntity.forSpecies(species),
            biome = biome,
            // Un polluelo empieza a crecer al nacer (GrowthRules).
            growsAt = if (species.isChick) now + GrowthRules.GROWTH_MS else null,
        )

        /**
         * Un huevo en [biome] (puesto por una pareja de [parents] o comprado): eclosiona en [hatchesAt] en
         * un polluelo que crecerá a [parents] (null: a la especie que decida su comida). [id] debe ser
         * único en la partida.
         */
        fun egg(name: String, parents: PetSpecies?, biome: Biome, now: Long, hatchesAt: Long, id: String) =
            newborn(name, PetSpecies.chick, now, id = id, biome = biome)
                // Empieza a crecer al eclosionar (BreedingRules), no al ponerse.
                .copy(destinedSpecies = parents, hatchesAt = hatchesAt, growsAt = null)

        /** Un polluelo recién nacido en [biome]; [id] debe ser único en la partida. */
        fun hatch(name: String, biome: Biome, now: Long, id: String) =
            newborn(name, PetSpecies.chick, now, id = id, biome = biome)
    }
}
