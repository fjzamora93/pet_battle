package com.petbattle.shared_features.tutorial.domain

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.TrainingRules
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.learnedFor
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

    /** El huevo se está abriendo: se enseña a abrirlo ya con diamantes. */
    waitEgg,

    /** Darle al polluelo la comida de esta etapa. */
    feed,

    /** El polluelo está creciendo: se enseña a que crezca ya con diamantes. */
    waitGrowth,

    /** El pájaro duerme: hay que despertarlo para luchar. */
    wake,

    /** Superar los escenarios intermedios que hay antes del jefe. */
    stages,

    /** Vencer al jefe con el pájaro de esta etapa, para que aprenda su habilidad. */
    boss,

    /** Equipar la habilidad que ha aprendido. */
    equip,

    /** Tras los jefes: jugar la primera oleada del reto diario del señuelo, que da una pluma. */
    decoy,

    /** Gastar la pluma en el libro de habilidades: aprender la primera mejora de su habilidad 1. */
    learn,

    /** La mejora se está entrenando: terminarla ya con diamantes. */
    train,
}

/** Una etapa del tutorial: el pájaro que se cría ([species], el del jefe que toca) y lo que tiene que comer ([food]). */
data class TutorialStage(val index: Int, val species: PetSpecies, val food: Food)

/**
 * El **tutorial** de una partida nueva: los dos primeros pájaros se crían guiados, cada uno del elemento
 * de uno de los dos primeros jefes de la campaña, para que aprenda su habilidad. En cada etapa
 * ([stages]; GameStateEntity.tutorialStage dice en cuál se está) se coge un huevo gratis; el polluelo
 * **solo acepta la comida de la etapa** (gratis), que decide su especie. El huevo y el polluelo tardan lo de
 * siempre: se empieza con unos pocos diamantes ([STARTING_DIAMONDS]) y se enseña a gastarlos en acabar ya
 * esas esperas. Luego se vence al jefe (y a los escenarios de antes; al segundo jefe van los dos pájaros) y
 * se equipa lo aprendido.
 *
 * Después de los jefes, la **última etapa** ([UPGRADE_STAGE]) enseña a mejorar una habilidad: se juega el reto
 * diario del señuelo, cuya primera oleada da al momento una pluma común ([rewardFeather]); se cierra, se
 * gasta en el libro de habilidades y se termina el entrenamiento con diamantes.
 *
 * Mientras dura no se compran otros huevos ni se libera o se muda a los guiados, y luchar no
 * los deja sin energía ([MIN_ENERGY]). Las partidas de antes del tutorial no lo tienen.
 */
object TutorialRules {
    /** Valor de GameStateEntity.tutorialStage cuando ya no hay tutorial. */
    const val DONE = 3

    /** Como [DONE], pero porque se ha omitido ([skip]): aunque la partida siga sin empezar, no vuelve a tenerlo ([adopt]). */
    const val SKIPPED = 4

    /** El oro y los diamantes que se ganan al omitirlo en una compilación de depuración ([skip]), para probar el juego. */
    const val DEBUG_SKIP_GOLD = 1_000
    const val DEBUG_SKIP_DIAMONDS = 1_000

    /** La etapa de después de los jefes: el señuelo, la pluma y la primera mejora. */
    const val UPGRADE_STAGE = 2

    /**
     * Los pájaros cuya espera pagan los diamantes del principio: los dos del tutorial y dos más, del huevo a adulto.
     */
    const val STARTING_PETS = 4

    /**
     * Diamantes con los que empieza una partida con tutorial: lo que cuesta acelerar [STARTING_PETS] huevos y sus
     * polluelos (DiamondRules.speedUpCost) y el entrenamiento de la primera mejora, que también se enseña a acelerar.
     */
    val STARTING_DIAMONDS: Int =
        STARTING_PETS * (DiamondRules.speedUpCost(GameRules.EGG_INCUBATION_MS) + DiamondRules.speedUpCost(GrowthRules.GROWTH_MS)) +
            DiamondRules.speedUpCost(TrainingRules.durationOf(0))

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

    val stages: List<TutorialStage> = listOf(Food.fruit, Food.insects)
        .mapIndexed { i, food -> TutorialStage(i, CampaignCatalog.bossSpecies(i), food) }

    /** La etapa de los jefes en la que está [state]; null si no hay tutorial (o en el modo de pruebas) o si ya va por la última ([UPGRADE_STAGE]). */
    fun stageOf(state: GameStateEntity): TutorialStage? =
        if (state.gameMode != GameMode.normal) null else stages.getOrNull(state.tutorialStage)

    /** Si está en la última etapa ([UPGRADE_STAGE]). */
    fun isUpgradeStage(state: GameStateEntity) = state.gameMode == GameMode.normal && state.tutorialStage == UPGRADE_STAGE

    fun isActive(state: GameStateEntity) = stageOf(state) != null || isUpgradeStage(state)

    /** El pájaro (o huevo) guiado de la etapa de ahora; en la última, el que aprende la mejora: el del último jefe. */
    fun petOf(state: GameStateEntity): PetEntity? {
        stageOf(state)?.let { stage -> return state.pets.firstOrNull { it.tutorialStage == stage.index } }
        if (!isUpgradeStage(state)) return null
        val adults = state.pets.filter { !it.isEgg && !it.species.isChick }
        return adults.lastOrNull { it.tutorialStage != null } ?: adults.firstOrNull()
    }

    /** La pluma que da la primera oleada del señuelo en el tutorial: común (★) y del elemento de [pet], para mejorar su habilidad 1. */
    fun rewardFeather(pet: PetEntity) = FeatherRules.featherFor(upgradedSkill(pet))

    /** La habilidad que se mejora: la básica de [pet] (la 1). */
    fun upgradedSkill(pet: PetEntity): PetSkillEntity = PetSkillsCatalog.basicAttackFor(pet.progression)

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
        if (isUpgradeStage(state)) return upgradeStepOf(state)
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

    /** Lo que toca en la última etapa; null si ya ha aprendido la mejora (o si no queda ningún pájaro que pueda). */
    private fun upgradeStepOf(state: GameStateEntity): TutorialStep? {
        val pet = petOf(state) ?: return null
        val learned = pet.progression.learnedFor(GameMode.normal).values.any { it.isNotEmpty() }
        return when {
            pet.isTraining -> TutorialStep.train
            learned -> null
            pet.needs.isSleeping -> TutorialStep.wake
            state.decoySettings.dailyStartedAt > 0L && hasFeather(state, pet) -> TutorialStep.learn
            else -> TutorialStep.decoy
        }
    }

    private fun hasFeather(state: GameStateEntity, pet: PetEntity) = state.feathers.any { it.feather == rewardFeather(pet) && it.count > 0 }

    /** Da la pluma de la primera oleada del señuelo ([rewardFeather]): solo si aún no ha aprendido la mejora. */
    fun giveFeather(state: GameStateEntity): GameStateEntity {
        val pet = petOf(state)
        val feather = pet?.let(::rewardFeather) ?: return state
        // Puede que ya tuviera una de antes (entonces, con el reto empezado, ya toca aprender): se da igual.
        val due = isUpgradeStage(state) && stepOf(state).let { it == TutorialStep.decoy || it == TutorialStep.learn }
        return if (due) FeatherRules.add(state, feather) else state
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
        if (stepOf(rested) != null) return rested
        val next = rested.copy(tutorialStage = rested.tutorialStage + 1)
        // El reto diario del señuelo se ha dejado a medias porque lo pedía el tutorial: vuelve a estar gratis.
        return if (isActive(next)) next else next.copy(decoySettings = next.decoySettings.copy(dailyStartedAt = 0L))
    }

    /**
     * Una partida guardada **sin empezar** (sin haber cogido ningún huevo ni avanzado en la campaña), de
     * antes de que hubiera tutorial, lo tiene igual que una nueva (con sus diamantes). Las demás, y las que lo han
     * omitido, se quedan como están.
     */
    fun adopt(state: GameStateEntity): GameStateEntity =
        if (state.tutorialStage != SKIPPED && state.pets.isEmpty() && !state.freeEggUsed && state.campaignProgress == 0) {
            state.copy(tutorialStage = 0, diamonds = state.diamonds.coerceAtLeast(STARTING_DIAMONDS))
        } else {
            state
        }

    /** Los pájaros que se tienen al omitir el tutorial con el botón de las opciones ([skip] con nombres). */
    const val SKIP_PETS = 3

    /**
     * Omite el tutorial (el botón de las opciones, y siempre en el reloj, que no tiene combates): lo criado y lo avanzado
     * se queda. Con [nameOf] (el botón de las opciones; el nombre de cada especie), si el tutorial seguía en marcha, se
     * completa el equipo hasta [SKIP_PETS] pájaros adultos de las especies iniciales, nacidos en [now]. Con
     * [debugReward] (compilaciones de depuración) da además [DEBUG_SKIP_GOLD] y [DEBUG_SKIP_DIAMONDS], una sola vez:
     * solo si el tutorial seguía en marcha.
     */
    fun skip(
        state: GameStateEntity,
        debugReward: Boolean = false,
        now: Long = 0L,
        nameOf: ((PetSpecies) -> String)? = null,
    ): GameStateEntity {
        val active = isActive(state)
        val rewarded = debugReward && active
        val team = if (active && nameOf != null) withStarterPets(state, now, nameOf) else state
        return team.copy(
            tutorialStage = SKIPPED,
            gold = state.gold + if (rewarded) DEBUG_SKIP_GOLD else 0,
            diamonds = state.diamonds + if (rewarded) DEBUG_SKIP_DIAMONDS else 0,
            // Como al acabarlo ([advance]): el reto diario que pedía la última etapa vuelve a estar gratis.
            decoySettings = if (isUpgradeStage(state)) state.decoySettings.copy(dailyStartedAt = 0L) else state.decoySettings,
        )
    }

    /** [state] con pájaros adultos de las especies iniciales que no tenga, hasta [SKIP_PETS], en la pradera. */
    private fun withStarterPets(state: GameStateEntity, now: Long, nameOf: (PetSpecies) -> String): GameStateEntity {
        var next = state
        for (species in SpeciesCardRules.starters) {
            if (next.pets.count { !it.isBredChild } >= SKIP_PETS) break
            if (next.pets.any { it.species == species }) continue
            val biome = if (Biome.grassland in species.biomes) Biome.grassland else species.biomes.first()
            val pet = PetEntity.newborn(GameRules.defaultName(next, nameOf(species)), species, now, id = "skip-${species.name}", biome = biome)
            next = next.copy(pets = next.pets + pet, unlockedBiomes = (next.unlockedBiomes + biome).distinct())
        }
        val first = next.pets.firstOrNull() ?: return next
        return if (next.activeId != null && next.pets.any { it.id == next.activeId }) next
        else next.copy(activeId = first.id, currentBiome = next.currentBiome ?: first.biome)
    }

    /** Si ahora se puede coger el huevo gratis de la etapa. */
    fun canTakeEgg(state: GameStateEntity) =
        stepOf(state) == TutorialStep.buyEgg && state.currentBiome != null && !GameRules.isFull(state)
}
