package com.petbattle.shared_features.tutorial.domain

import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/** Lo que toca hacer ahora en el tutorial ([TutorialRules.stepOf]). */
enum class TutorialStep {
    /** Coger el huevo gratis de esta etapa. */
    buyEgg,

    /** El huevo se está abriendo. */
    waitEgg,

    /** Darle al polluelo la comida de esta etapa. */
    feed,

    /** El polluelo está creciendo. */
    waitGrowth,

    /** El pájaro duerme: hay que despertarlo para luchar. */
    wake,

    /** Superar los escenarios intermedios que hay antes del jefe. */
    stages,

    /** Vencer al jefe con el pájaro de esta etapa, para que aprenda su habilidad. */
    boss,

    /** Equipar la habilidad que ha aprendido. */
    equip,
}

/** Una etapa del tutorial: el pájaro que se cría ([species], el del jefe que toca) y lo que tiene que comer ([food]). */
data class TutorialStage(val index: Int, val species: PetSpecies, val food: Food)

/**
 * El **tutorial** de una partida nueva: los tres primeros pájaros se crían guiados, cada uno del elemento
 * de uno de los tres primeros jefes de la campaña, para que aprenda su habilidad. En cada etapa
 * ([stages]; GameStateEntity.tutorialStage dice en cuál se está) se coge un huevo gratis, que se abre en
 * [EGG_MS]; el polluelo **solo acepta la comida de la etapa** (gratis), que decide su especie, y crece a
 * los [GROWTH_MS] de nacer si ya la ha comido (GrowthRules); luego se vence al jefe (y a los escenarios de antes) y se equipa lo
 * aprendido. Mientras dura no se compran otros huevos ni se libera o se muda a los guiados, y luchar no
 * los deja sin energía ([MIN_ENERGY]). Las partidas de antes del tutorial no lo tienen.
 */
object TutorialRules {
    /** Valor de GameStateEntity.tutorialStage cuando ya no hay tutorial. */
    const val DONE = 3

    /** Lo que tarda en abrirse un huevo del tutorial, y lo que tarda en crecer el polluelo desde que nace (si ha comido). */
    const val EGG_MS = 10_000L
    const val GROWTH_MS = 30_000L

    /** Los pájaros guiados no bajan de esta energía durante el tutorial. */
    const val MIN_ENERGY = 60.0

    /**
     * Vida y daño de los rivales de la campaña durante el tutorial, respecto a los normales: un pájaro recién
     * crecido casi nunca ganaría a un jefe. Así gana el 94-100 % de las veces (docs/simulaciones/README.md).
     */
    const val STAGE_HEALTH_FACTOR = 0.5
    const val STAGE_DAMAGE_FACTOR = 0.5
    const val BOSS_HEALTH_FACTOR = 0.3
    const val BOSS_DAMAGE_FACTOR = 0.2

    val stages: List<TutorialStage> = listOf(Food.fruit, Food.seeds, Food.fish)
        .mapIndexed { i, food -> TutorialStage(i, CampaignCatalog.bossSpecies(i), food) }

    /** La etapa en la que está [state]; null si no hay tutorial (o en el modo de pruebas). */
    fun stageOf(state: GameStateEntity): TutorialStage? =
        if (state.gameMode != GameMode.normal) null else stages.getOrNull(state.tutorialStage)

    fun isActive(state: GameStateEntity) = stageOf(state) != null

    /** El pájaro (o huevo) guiado de la etapa de ahora. */
    fun petOf(state: GameStateEntity): PetEntity? =
        stageOf(state)?.let { stage -> state.pets.firstOrNull { it.tutorialStage == stage.index } }

    /** Si [pet] es uno de los guiados mientras dura el tutorial: ni se libera ni se muda. */
    fun isGuided(state: GameStateEntity, pet: PetEntity) = isActive(state) && pet.tutorialStage != null

    /** [pet] es un polluelo del tutorial que aún no ha comido la comida de su etapa. */
    fun waitsForFood(state: GameStateEntity, pet: PetEntity) =
        isGuided(state, pet) && pet.species.isChick && !pet.isEgg && !GrowthRules.hasEaten(pet)

    /** Puesto en el recorrido de la campaña (CampaignCatalog.nodes) del jefe de [stage]. */
    fun bossNode(stage: TutorialStage): Int = CampaignCatalog.nodes.first { it.isBoss && it.level == stage.index }.index

    /** La habilidad del jefe de [stage] que ya ha aprendido [pet] (la básica la sabe de siempre: no cuenta). */
    fun learned(pet: PetEntity, stage: TutorialStage): PetSkillEntity? =
        CampaignCatalog.teaches(stage.index).firstOrNull { it.range != SkillRange.basic && PetSkillsCatalog.knows(pet.progression, it) }

    /** Lo que toca hacer; null si no hay tutorial o si la etapa ya está completa ([advance] pasa a la siguiente). */
    fun stepOf(state: GameStateEntity): TutorialStep? {
        val stage = stageOf(state) ?: return null
        val pet = petOf(state) ?: return TutorialStep.buyEgg
        if (pet.isEgg) return TutorialStep.waitEgg
        if (pet.species.isChick) return if (!GrowthRules.hasEaten(pet)) TutorialStep.feed else TutorialStep.waitGrowth
        val skill = learned(pet, stage)
        return when {
            skill != null -> if (PetSkillsCatalog.equippedSlot(pet.progression, skill) == null) TutorialStep.equip else null
            pet.needs.isSleeping -> TutorialStep.wake
            // Con el jefe vencido por otro pájaro, hay que volver a vencerlo con el de la etapa.
            state.campaignProgress < bossNode(stage) -> TutorialStep.stages
            else -> TutorialStep.boss
        }
    }

    /** El polluelo guiado [pet] acaba de comer [food]: con la comida de la etapa, crecerá a la especie de su jefe. */
    fun fed(state: GameStateEntity, pet: PetEntity, food: Food): PetEntity {
        val stage = stageOf(state)
        if (stage == null || !isGuided(state, pet) || !pet.species.isChick || food != stage.food) return pet
        return pet.copy(destinedSpecies = stage.species)
    }

    /** Si [pet] acepta [food]: los guiados sin comer, solo la de su etapa. */
    fun accepts(state: GameStateEntity, pet: PetEntity, food: Food) = !waitsForFood(state, pet) || food == stageOf(state)?.food

    /** La partida al día: pasa de etapa si la de ahora está completa y mantiene la energía de los guiados. */
    fun advance(state: GameStateEntity): GameStateEntity {
        if (!isActive(state)) return state
        val rested = state.copy(
            pets = state.pets.map { pet ->
                if (pet.tutorialStage == null || pet.isEgg || pet.needs.energy >= MIN_ENERGY) pet
                else pet.copy(needs = pet.needs.copy(energy = MIN_ENERGY))
            },
        )
        return if (stepOf(rested) == null) rested.copy(tutorialStage = rested.tutorialStage + 1) else rested
    }

    /**
     * Una partida guardada **sin empezar** (sin haber cogido ningún huevo ni avanzado en la campaña), de
     * antes de que hubiera tutorial, lo tiene igual que una nueva. Las demás se quedan como están.
     */
    fun adopt(state: GameStateEntity): GameStateEntity =
        if (state.pets.isEmpty() && !state.freeEggUsed && state.campaignProgress == 0) state.copy(tutorialStage = 0) else state

    /** Deja el tutorial (en el reloj, que no tiene combates). */
    fun skip(state: GameStateEntity): GameStateEntity = state.copy(tutorialStage = DONE)

    /** Si ahora se puede coger el huevo gratis de la etapa. */
    fun canTakeEgg(state: GameStateEntity) =
        stepOf(state) == TutorialStep.buyEgg && state.currentBiome != null && !GameRules.isFull(state)
}
