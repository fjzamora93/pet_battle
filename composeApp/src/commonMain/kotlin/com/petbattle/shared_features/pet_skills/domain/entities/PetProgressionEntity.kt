package com.petbattle.shared_features.pet_skills.domain.entities

import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.secondaryElements
import com.petbattle.shared_features.pet_skills.domain.secondaryMaxLevelFor
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import kotlinx.serialization.Serializable

/**
 * Lo que una mascota puede hacer en combate y cuánto ha crecido: su elemento (tipo primario),
 * sus tipos secundarios y su tipo de alineamiento (que deciden las habilidades que puede
 * aprender), su nivel y su XP, y en la partida normal las habilidades que ha aprendido, sus
 * puntos de habilidad y las mejoras compradas. Separado del estado diario
 * (hambre, cansancio...): las habilidades solo cambian peleando.
 */
@Serializable
data class PetProgressionEntity(
    /** Elemento primario. */
    val element: PetElement,
    /** Elementos secundarios (uno o dos, según su rareza; ver PetSpecies.secondaryElements). */
    val secondaryElements: List<PetElement> = emptyList(),
    /** Hasta qué nivel de activa puede usar de los secundarios (secondaryMaxLevelFor, según su rareza; se pone al día al cargar). */
    val secondaryMaxLevel: Int = PetSkillsCatalog.MAX_SECONDARY_LEVEL,
    /**
     * Partida normal: habilidades aprendidas (ids). La básica de su elemento primario la conoce
     * siempre, aunque no esté aquí; las pasivas, solo si las ha aprendido. Se aprenden en la campaña (ver GameRules.campaignOutcome).
     */
    val learnedSkillIds: List<String> = emptyList(),
    /**
     * Puntos de habilidad: 1 por cada nivel que sube (PetProgression.SKILL_POINTS_PER_LEVEL). Se
     * asignan a las mejoras ya aprendidas ([learnedUpgrades]) en la partida normal.
     */
    val skillPoints: Int = 0,
    /**
     * Partida normal: mejoras **asignadas** de cada habilidad (por id), las que tienen su punto de
     * habilidad y funcionan en combate: nodos de su árbol de constelación (ver SkillUpgrades). Las
     * mejoras del sistema anterior (`skillUpgrades`, `unlockedUpgrades`) ya no se leen.
     */
    val upgrades: Map<String, List<SkillUpgrade>> = emptyMap(),
    /** Modo de pruebas: sus mejoras, gratis y aparte de las de la partida normal (no se mezclan). */
    val testUpgrades: Map<String, List<SkillUpgrade>> = emptyMap(),
    /**
     * Partida normal: mejoras **aprendidas** de cada habilidad (por id): las desbloqueadas con una
     * pluma y ya entrenadas (FeatherRules.give, TrainingRules). Solo a estas se les puede asignar un
     * punto ([upgrades]); quitar el punto no las olvida. Las asignadas también cuentan como aprendidas
     * (las de partidas anteriores a este sistema).
     */
    val learnedUpgrades: Map<String, List<SkillUpgrade>> = emptyMap(),
    /** Modo de pruebas: sus mejoras aprendidas con plumas, aparte (ahí se asignan aunque no se hayan aprendido). */
    val testLearnedUpgrades: Map<String, List<SkillUpgrade>> = emptyMap(),
    /**
     * Nacida de cría: las mejoras que **heredó** de sus padres (InheritanceRules), por id de habilidad. No se bloquean
     * entre sí en el árbol de las activas 1, 2 y 3 (SkillUpgrades.blockedBy). Las que aprenda después no se añaden.
     */
    val inheritedUpgrades: Map<String, List<SkillUpgrade>> = emptyMap(),
    /** Modo de pruebas: las heredadas de sus mejoras, aparte. */
    val testInheritedUpgrades: Map<String, List<SkillUpgrade>> = emptyMap(),
    val level: Int = 0,
    /** Experiencia acumulada hacia el siguiente nivel (se reinicia al subir de nivel). */
    val xp: Int = 0,
    /**
     * Hueco 1, **pasivo** (id de PetSkillsCatalog.combatSkills): solo pasivas (al chocar o halo).
     * Null: no lleva ninguna pasiva.
     */
    val passiveSkillId: String? = null,
    /**
     * Hueco 2, **automático**: se lanza sola en el duelo. Cualquier activa puede ir aquí; de entrada, la
     * básica de su elemento (PetSkillsCatalog.withBasicEquipped). Null: ataca con ella igualmente.
     */
    val autoSkillId: String? = null,
    /**
     * Hueco 3, **manual**: se lanza tocando la pantalla. Cualquier activa puede ir aquí (no la
     * misma que en el automático). Null: vacío.
     */
    val manualSkillId: String? = null,
    /**
     * Obsoleto: las equipadas de partidas anteriores, cuando el hueco lo decidía la columna. Solo
     * se lee al cargar (GameRules.migrate las pasa a [autoSkillId] y [manualSkillId]).
     */
    val equippedSkillIds: List<String> = emptyList(),
    /**
     * Obsoleto: la única habilidad equipada de las partidas más antiguas. Solo se lee al cargar
     * (GameRules.migrate); siempre se guarda null.
     */
    val equippedSkillId: String? = null,
) {
    companion object {
        /** Nivel 0 con los rasgos naturales de [species] (con [tier] estrellas) y, si es adulta, la básica de su elemento ya equipada. */
        fun forSpecies(species: PetSpecies, tier: Int = species.rarity) =
            PetProgressionEntity(element = species.element, secondaryElements = species.secondaryElements, secondaryMaxLevel = secondaryMaxLevelFor(tier))
                .let { if (species.isChick) it else PetSkillsCatalog.withBasicEquipped(it) }
    }
}
