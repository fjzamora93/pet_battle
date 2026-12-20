package com.petbattle.shared_features.pet_status.application

import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherResult
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_skills.domain.GroundFeather
import com.petbattle.shared_features.pet_status.domain.GiftRules
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.core.config.AppConfig
import com.petbattle.core.time.Clock
import com.petbattle.core.time.DayCycle
import com.petbattle.core.time.DayPhase
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_status.domain.BreedingRules
import com.petbattle.shared_features.pet_status.domain.FeedResult
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.PetNameError
import com.petbattle.shared_features.pet_status.domain.PetRepository
import com.petbattle.shared_features.pet_status.domain.PetNeedsRules
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.XpAward
import com.petbattle.shared_features.pet_status.domain.CampaignLearning
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import com.petbattle.shared_features.pet_status.domain.entities.RivalSkillIds
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * Orquesta todas las mascotas criadas: carga la partida, aplica la pérdida offline a
 * todas, ejecuta el tick en vivo (el tiempo es común: avanzan todas a la vez), traduce las
 * intenciones del jugador en
 * llamadas a [PetNeedsRules] / [GameRules] y guarda automáticamente cada cambio.
 *
 * [gameState] es `null` mientras se carga.
 */
class PetController(
    private val repository: PetRepository,
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val autoTick: Boolean = true,
    private val random: Random = Random.Default,
    /** Momento del día de un instante (hora local; sustituible en tests). */
    private val dayPhaseAt: (Long) -> DayPhase = DayCycle::phaseAt,
    /** Día (fecha local) de un instante, para la cría "una vez al día" (sustituible en tests). */
    private val dayAt: (Long) -> Long = DayCycle::dayAt,
) {
    /** Solo de noche descansan solas. */
    private val isNightAt: (Long) -> Boolean = { dayPhaseAt(it) == DayPhase.night }

    private val _gameState = MutableStateFlow<GameStateEntity?>(null)

    private val _dayPhase = MutableStateFlow(dayPhaseAt(clock.nowMillis()))

    /** Momento del día actual: cambia el filtro de la pantalla y, de noche, descansan. */
    val dayPhase: StateFlow<DayPhase> = _dayPhase.asStateFlow()
    val gameState: StateFlow<GameStateEntity?> = _gameState.asStateFlow()

    private val _events = Channel<LifeEvent>(Channel.BUFFERED)

    /** Lo que pasa en la vida de las mascotas (huevos puestos, eclosiones). Cada aviso se entrega una vez. */
    val events: Flow<LifeEvent> = _events.receiveAsFlow()

    private var ticker: Job? = null
    private var pendingSave: Job? = null

    /** Carga la partida (o una partida vacía) e inicia el tick en vivo. */
    suspend fun load() {
        val now = clock.nowMillis()
        val saved = repository.load()
        if (saved == null) {
            // Partida nueva: en la pradera, con el primer huevo gratis.
            _gameState.value = GameStateEntity.newGame
        } else {
            // Puesta al día offline de todas las mascotas (el tiempo es común para todas), y los
            // huevos que hayan eclosionado o las crías del día mientras la app estaba cerrada.
            val (gameState, events) = live(advanceAll(GameRules.migrate(saved), now), now)
            repository.save(gameState)
            _gameState.value = gameState
            events.forEach { _events.trySend(it) }
        }
        if (autoTick) startTicker()
    }

    // --- Intenciones del jugador ----------------------------------------------------

    /**
     * La mascota [petId] se come [food] (p. ej. la que encontró en el suelo); `null` si ahora no
     * puede comer.
     */
    fun feedPet(petId: String, food: Food): FeedResult? {
        val gameState = _gameState.value ?: return null
        val (next, result) = GameRules.feedPet(advanceAll(gameState, clock.nowMillis()), petId, food, random)
        if (result != null) set(next, saveNow = result == FeedResult.grew)
        return result
    }

    fun toggleSleep() = applyToActive(PetNeedsRules::toggleSleep, saveNow = true)

    /** Despierta a la mascota seleccionada si dormía (al elegir otra acción, como comer o limpiar). */
    fun wake() {
        if (_gameState.value?.active?.needs?.isSleeping == true) applyToActive(PetNeedsRules::wake, saveNow = true)
    }

    /**
     * Ducha a la mascota [petId] durante [seconds] segundos (mientras se mantiene pulsada);
     * `false` si ahora no se puede (dormida o ya limpia).
     */
    fun shower(petId: String, seconds: Double): Boolean {
        val gameState = _gameState.value ?: return false
        val now = clock.nowMillis()
        val current = advanceAll(gameState, now)
        val pet = current.byId(petId)?.takeIf { !it.isEgg } ?: return false
        if (!PetNeedsRules.canClean(pet.needs)) return false
        set(GameRules.updateNeeds(current, petId) { PetNeedsRules.shower(it, seconds) })
        return true
    }
    fun cuddle() = applyToActive(PetNeedsRules::cuddle)

    /**
     * Compra un huevo y cría un polluelo llamado [name] en el bioma actual; devuelve por qué se
     * rechazó el nombre. Quien llama debe comprobar antes que alcanza el oro (GameRules.canHatch).
     * [species] solo cuenta en el modo de pruebas (ver GameRules.hatch).
     */
    fun hatch(name: String, species: PetSpecies? = null): PetNameError? {
        val gameState = _gameState.value ?: return null
        if (!GameRules.canHatch(gameState)) return null
        GameRules.validateName(gameState, name)?.let { return it }
        val now = clock.nowMillis()
        set(GameRules.hatch(advanceAll(gameState, now), name, now, random, species), saveNow = true)
        return null
    }

    /** Libera para siempre a la mascota [petId]. */
    fun release(petId: String) {
        val gameState = _gameState.value ?: return
        val now = clock.nowMillis()
        set(GameRules.release(advanceAll(gameState, now), petId), saveNow = true)
    }

    /** Viaja a [biome] si está comprado (vacío si nunca has criado allí). */
    fun enterBiome(biome: Biome) {
        val gameState = _gameState.value ?: return
        val now = clock.nowMillis()
        set(GameRules.enterBiome(advanceAll(gameState, now), biome), saveNow = true)
    }

    /** Vuelve a una mascota ya criada; la actual empieza a descansar. */
    fun switchTo(petId: String) {
        val gameState = _gameState.value ?: return
        val now = clock.nowMillis()
        set(GameRules.switchTo(advanceAll(gameState, now), petId), saveNow = true)
    }

    /** Guarda las habilidades elegidas para el rival, para el siguiente combate. */
    fun rememberRivalSkills(ids: RivalSkillIds) {
        val gameState = _gameState.value ?: return
        if (gameState.rivalSkillIds == ids) return
        set(gameState.copy(rivalSkillIds = ids), saveNow = true)
    }

    /**
     * Un entrenamiento terminado del equipo [team] (ids): el oro, con el 50 % de más si todo el
     * equipo está bien cuidado (ver GameRules.trainingOutcome). Se guarda al momento.
     */
    fun rewardTraining(team: List<String>, won: Boolean) {
        val gameState = _gameState.value ?: return
        set(GameRules.trainingOutcome(gameState, team, won), saveNow = true)
    }

    /**
     * Premio de un combate del punto [node] del recorrido de la campaña (ver
     * GameRules.campaignOutcome); se guarda al momento. Devuelve quién ha aprendido qué habilidad
     * del jefe (null si ninguna o si no era un jefe).
     */
    fun rewardCampaign(node: Int, won: Boolean, fought: List<String>, winnerId: String?, team: List<String>): CampaignLearning? {
        val gameState = _gameState.value ?: return null
        val (next, learner) = GameRules.campaignOutcome(gameState, node, won, fought, winnerId, team = team)
        set(next, saveNow = true)
        return learner
    }

    /** Elige el modo de la partida (ver GameRules.setGameMode); se guarda al momento. */
    fun setGameMode(mode: GameMode) {
        val gameState = _gameState.value ?: return
        set(GameRules.setGameMode(gameState, mode), saveNow = true)
    }

    /** Da una pluma de la bolsa a la mascota [petId] (ver FeatherRules.give); se guarda al momento. */
    fun giveFeather(feather: FeatherEntity, petId: String): FeatherResult {
        val gameState = _gameState.value ?: return FeatherResult.Missing
        val (next, result) = FeatherRules.give(gameState, feather, petId)
        set(next, saveNow = true)
        return result
    }

    /** Recoge la pluma del suelo [id] y la mete en la bolsa (ver FeatherRules.pickUp); se guarda al momento. */
    fun pickUpFeather(id: String): GroundFeather? {
        val gameState = _gameState.value ?: return null
        val (next, picked) = FeatherRules.pickUp(gameState, id)
        set(next, saveNow = true)
        return picked
    }

    /** Modo de pruebas: deja en el suelo del bioma una pluma regalada por la mascota [petId], para probar la recogida. */
    fun dropFeatherForTesting(petId: String) {
        val gameState = _gameState.value?.takeIf { it.gameMode == GameMode.test } ?: return
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg && !it.species.isChick } ?: return
        set(FeatherRules.dropOnGround(gameState, pet, FeatherRules.drop(pet.species, random), clock.nowMillis(), random))
    }

    /** Modo de pruebas: mete [feather] en la bolsa (en la partida normal solo llegan como regalo). */
    fun addFeatherForTesting(feather: FeatherEntity) {
        val gameState = _gameState.value?.takeIf { it.gameMode == GameMode.test } ?: return
        set(FeatherRules.add(gameState, feather))
    }

    /** Compra una mejora de habilidad (ver GameRules.upgradeSkill); se guarda al momento. */
    fun upgradeSkill(petId: String, skillId: String, upgrade: SkillUpgrade) {
        val gameState = _gameState.value ?: return
        set(GameRules.upgradeSkill(gameState, petId, skillId, upgrade), saveNow = true)
    }

    /** Quita las mejoras de una habilidad y devuelve sus puntos (ver GameRules.resetSkillUpgrades); se guarda al momento. */
    fun resetSkillUpgrades(petId: String, skillId: String) {
        val gameState = _gameState.value ?: return
        set(GameRules.resetSkillUpgrades(gameState, petId, skillId), saveNow = true)
    }

    /** Oro ganado (p. ej. enemigos derrotados). */
    fun awardGold(amount: Int) {
        val gameState = _gameState.value ?: return
        set(GameRules.awardGold(gameState, amount))
    }

    /** Compra [biome] y viaja a él; `false` si no alcanza el oro (o ya estaba comprado). */
    fun buyBiome(biome: Biome): Boolean {
        val gameState = _gameState.value ?: return false
        if (!GameRules.canBuyBiome(gameState, biome)) return false
        val now = clock.nowMillis()
        set(GameRules.enterBiome(GameRules.buyBiome(advanceAll(gameState, now), biome), biome), saveNow = true)
        return true
    }

    /**
     * Experiencia de un duelo para la mascota [petId]: [baseXp] según lo bien cuidada que está, y
     * los puntos de habilidad de los niveles que suba (ver GameRules.awardDuelXp). Devuelve lo ganado.
     */
    fun awardDuelXp(petId: String, baseXp: Int): XpAward {
        val gameState = _gameState.value ?: return XpAward(0, 0)
        val (next, award) = GameRules.awardDuelXp(gameState, petId, baseXp)
        set(next, saveNow = true)
        return award
    }

    /** Guarda las opciones del señuelo (ver GameRules.setDecoySettings). */
    fun setDecoySettings(settings: DecoySettings) {
        val gameState = _gameState.value ?: return
        set(GameRules.setDecoySettings(gameState, settings), saveNow = true)
    }

    /** Fin de una partida del señuelo (ver GameRules.finishDecoy); se guarda al momento. */
    fun finishDecoy(petId: String, downed: Int) {
        val gameState = _gameState.value ?: return
        set(GameRules.finishDecoy(advanceAll(gameState, clock.nowMillis()), petId, downed), saveNow = true)
    }

    /** Modo de pruebas: sube o baja a mano el nivel de [petId] (ver GameRules.changeLevelForTesting). */
    fun changeLevelForTesting(petId: String, delta: Int) {
        val gameState = _gameState.value ?: return
        set(GameRules.changeLevelForTesting(gameState, petId, delta), saveNow = true)
    }

    /** Experiencia ganada por la mascota [petId], tal cual. */
    fun awardXp(petId: String, amount: Int) {
        val gameState = _gameState.value ?: return
        set(GameRules.awardXp(gameState, petId, amount))
    }


    /** Equipa la habilidad de combate [skillId] a la mascota [petId] (ver GameRules.equipSkill). */
    fun equipSkill(petId: String, skillId: String, slot: Int? = null) {
        val gameState = _gameState.value ?: return
        set(GameRules.equipSkill(gameState, petId, skillId, slot), saveNow = true)
    }

    /** Vacía el hueco [slot] de la mascota [petId] (ver GameRules.unequipSlot). */
    fun unequipSlot(petId: String, slot: Int) {
        val gameState = _gameState.value ?: return
        set(GameRules.unequipSlot(gameState, petId, slot), saveNow = true)
    }



    /** Ayuda de depuración: borra la partida (todas las mascotas criadas). */
    fun reset() {
        scope.launch {
            repository.clear()
            _gameState.value = GameStateEntity.newGame
        }
    }

    /**
     * En el **modo de pruebas** no se guarda nada: se juega sobre una copia en memoria de la
     * partida guardada y, al cerrar el juego, todo lo hecho se pierde (ver GameMode).
     */
    private val persistent: Boolean get() = _gameState.value?.gameMode != GameMode.test

    /** Escribe ahora cualquier cambio pendiente (app en pausa / ventana cerrándose). */
    fun flush() {
        pendingSave?.cancel()
        pendingSave = null
        if (!persistent) return
        val gameState = _gameState.value ?: return
        scope.launch { repository.save(gameState) }
    }

    fun dispose() {
        ticker?.cancel()
        flush()
    }

    // --- Internos -------------------------------------------------------------------

    /** Primero pone al día a todas las mascotas hasta "ahora" y luego aplica [action] a la activa. */
    private fun applyToActive(action: (PetNeedsEntity) -> PetNeedsEntity, saveNow: Boolean = false) {
        val gameState = _gameState.value ?: return
        val now = clock.nowMillis()
        _dayPhase.value = dayPhaseAt(now)
        set(GameRules.updateActiveNeeds(advanceAll(gameState, now), action), saveNow)
    }

    private fun advanceAll(gameState: GameStateEntity, now: Long) =
        GameRules.advanceAll(gameState, now, isNightAt)

    private fun set(state: GameStateEntity, saveNow: Boolean = false) {
        // En el modo de pruebas, las necesidades siempre al máximo (ver GameRules.withTestNeeds).
        val next = GameRules.withTestNeeds(state)
        if (next == _gameState.value) return
        _gameState.value = next
        if (saveNow) flush() else scheduleSave()
    }

    /**
     * Los ticks, una vez por segundo, ponen al día a todas las mascotas hasta "ahora",
     * eclosionan los huevos a los que les toca y hacen que las parejas intenten criar.
     */
    fun tick() {
        val gameState = _gameState.value ?: return
        val now = clock.nowMillis()
        _dayPhase.value = dayPhaseAt(now)
        val (next, events) = live(advanceAll(gameState, now), now)
        set(next, saveNow = events.isNotEmpty())
        events.forEach { _events.trySend(it) }
    }

    /** Eclosiones y crías del día (ver BreedingRules) y regalos de las bien cuidadas (ver GiftRules). */
    private fun live(gameState: GameStateEntity, now: Long): Pair<GameStateEntity, List<LifeEvent>> {
        val (bred, lifeEvents) = BreedingRules.step(gameState, now, dayAt(now), random)
        return GiftRules.step(bred, now, random) to lifeEvents
    }

    private fun startTicker() {
        if (ticker != null) return
        ticker = scope.launch {
            while (isActive) {
                delay(AppConfig.TICK_INTERVAL_MS)
                tick()
            }
        }
    }

    /** Guardado limitado: como máximo una escritura cada [AppConfig.SAVE_THROTTLE_MS]. */
    private fun scheduleSave() {
        if (pendingSave != null || !persistent) return
        pendingSave = scope.launch {
            delay(AppConfig.SAVE_THROTTLE_MS)
            pendingSave = null
            if (persistent) _gameState.value?.let { repository.save(it) }
        }
    }
}
