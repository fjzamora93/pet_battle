package com.petbattle.shared_features.pet_status.application

import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.shared_features.pet_status.domain.SpeciesShopRules
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherResult
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_skills.domain.GroundGift
import com.petbattle.shared_features.pet_status.domain.BondRules
import com.petbattle.shared_features.pet_status.domain.CareOutcome
import com.petbattle.shared_features.pet_status.domain.CareRules
import com.petbattle.shared_features.pet_status.domain.CravingRules
import com.petbattle.shared_features.pet_status.domain.WishRules
import com.petbattle.shared_features.pet_status.domain.GiftRules
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings
import com.petbattle.features.decoy.domain.DecoyChest
import com.petbattle.features.decoy.domain.DecoyRewards
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.shared_features.pet_status.domain.DailyRules
import com.petbattle.core.config.AppConfig
import com.petbattle.core.time.Clock
import com.petbattle.core.time.DayCycle
import com.petbattle.core.time.DayPhase
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.domain.BiomeDecor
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
import com.petbattle.shared_features.pet_status.domain.entities.CombatControls
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.diamonds.domain.DiamondOffer
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.CampaignStart
import com.petbattle.shared_features.species_cards.domain.CardDraw
import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.pet_status.domain.TrainingRules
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
    /** Hora local (0..23) de un instante: el momento del día y el horario de sueño (sustituible en tests). */
    private val hourAt: (Long) -> Int = DayCycle::hourAt,
    /** Día (fecha local) de un instante, para la cría "una vez al día" (sustituible en tests). */
    private val dayAt: (Long) -> Long = DayCycle::dayAt,
) {
    /** Momento del día de un instante (el filtro de la pantalla). */
    private val dayPhaseAt: (Long) -> DayPhase = { DayCycle.phaseOfHour(hourAt(it)) }

    private val _gameState = MutableStateFlow<GameStateEntity?>(null)

    private val _dayPhase = MutableStateFlow(dayPhaseAt(clock.nowMillis()))

    /** Momento del día actual: cambia el filtro de la pantalla (cada especie duerme a sus horas: SleepRules). */
    val dayPhase: StateFlow<DayPhase> = _dayPhase.asStateFlow()
    val gameState: StateFlow<GameStateEntity?> = _gameState.asStateFlow()

    private val _events = Channel<LifeEvent>(Channel.BUFFERED)

    /**
     * Lo que pasa en la vida de las mascotas (huevos puestos, eclosiones, peticiones y deseos
     * cumplidos, corazones de vínculo ganados o perdidos). Cada aviso se entrega una vez.
     */
    val events: Flow<LifeEvent> = _events.receiveAsFlow()

    /**
     * Fuera del bioma (combate y señuelo), las crías de una pareja esperan para crecer (GrowthRules.step): sus padres,
     * que se van en ese momento, pueden estar jugando.
     */
    var nestOnHold = false

    private var ticker: Job? = null
    private var pendingSave: Job? = null

    /** Carga la partida (o una partida vacía) e inicia el tick en vivo. */
    suspend fun load() {
        val now = clock.nowMillis()
        val saved = repository.load()
        if (saved == null) {
            // Partida nueva: en la pradera, con el tutorial.
            _gameState.value = GameStateEntity.newGuidedGame
        } else {
            // Puesta al día offline de todas las mascotas (el tiempo es común para todas), y los
            // huevos que hayan eclosionado o las crías del día mientras la app estaba cerrada.
            val (gameState, events) = live(advanceAll(TutorialRules.adopt(GameRules.migrate(saved)), now), now)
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
        val outcome = CareRules.feed(advanceAll(gameState, clock.nowMillis()), petId, food, random)
        if (outcome.value != null) apply(outcome, saveNow = outcome.events.isNotEmpty())
        return outcome.value
    }

    /**
     * Paga una ración de [food] para dejarla en el suelo (GameRules.payForFood: su precio, o un manjar
     * de los guardados); `false` si no alcanza.
     */
    fun payForFood(food: Food): Boolean {
        val gameState = _gameState.value ?: return false
        val next = GameRules.payForFood(gameState, food) ?: return false
        set(next)
        return true
    }

    /** Acuesta o despierta a la mascota seleccionada (si pedía dormir, se la premia: CareRules.toggleSleep). */
    fun toggleSleep() {
        val gameState = _gameState.value ?: return
        val id = gameState.activeId ?: return
        val now = clock.nowMillis()
        _dayPhase.value = dayPhaseAt(now)
        apply(CareRules.toggleSleep(advanceAll(gameState, now), id), saveNow = true)
    }

    /** Despierta a la mascota seleccionada si dormía (al elegir otra acción, como comer o limpiar). */
    fun wake() {
        if (_gameState.value?.active?.needs?.isSleeping == true) applyToActive(PetNeedsRules::wake, saveNow = true)
    }

    /** La mascota [petId] ha terminado de bañarse en un charco: aseo lleno; `false` si no se podía. */
    fun bathe(petId: String): Boolean {
        val gameState = _gameState.value ?: return false
        val outcome = CareRules.bathe(advanceAll(gameState, clock.nowMillis()), petId)
        if (outcome.value) apply(outcome)
        return outcome.value
    }

    /**
     * Compra un huevo llamado [name] para el bioma actual, que se incuba (GameRules.buyEgg): de sorpresa
     * ([chosen] null, con oro) o de una especie elegida (con diamantes). Devuelve por qué se rechazó el nombre.
     * Quien llama debe comprobar antes que se puede (GameRules.canBuyEgg).
     */
    fun buyEgg(name: String, chosen: PetSpecies? = null): PetNameError? {
        val gameState = _gameState.value ?: return null
        if (!GameRules.canBuyEgg(gameState, chosen)) return null
        GameRules.validateName(gameState, name)?.let { return it }
        val now = clock.nowMillis()
        set(GameRules.buyEgg(advanceAll(gameState, now), name, now, chosen), saveNow = true)
        return null
    }

    /** Cambia el nombre de [petId] (GameRules.renamePet). Devuelve por qué se rechazó, o null si vale. */
    fun renamePet(petId: String, name: String): PetNameError? {
        val gameState = _gameState.value ?: return null
        GameRules.validateName(gameState, name, except = petId)?.let { return it }
        set(GameRules.renamePet(gameState, petId, name), saveNow = true)
        return null
    }

    /** Hace eclosionar ya el huevo [petId] con diamantes (GameRules.hatchNow); false si no alcanza. */
    fun hatchNow(petId: String): Boolean = speedUp { state, now -> GameRules.hatchNow(state, petId, now) }

    /** Hace crecer ya al polluelo [petId] con diamantes (GrowthRules.finishNow); false si no alcanza. */
    fun growNow(petId: String): Boolean = speedUp { state, now -> GrowthRules.finishNow(state, petId, now) }

    /** Termina ya el entrenamiento de [petId] con diamantes (TrainingRules.finishNow); false si no alcanza. */
    fun finishTrainingNow(petId: String): Boolean = speedUp { state, now -> TrainingRules.finishNow(state, petId, now) }

    /** Aplica una aceleración pagada con diamantes y pone la partida al día al momento (para que termine ya). */
    private fun speedUp(action: (GameStateEntity, Long) -> GameStateEntity?): Boolean {
        val gameState = _gameState.value ?: return false
        val now = clock.nowMillis()
        val next = action(advanceAll(gameState, now), now) ?: return false
        set(next, saveNow = true)
        tick()
        return true
    }

    /** Compra [amount] diamantes (pago simulado: DiamondRules.purchase); se guarda al momento. */
    fun purchaseDiamonds(amount: Int) {
        val gameState = _gameState.value ?: return
        set(DiamondRules.purchase(gameState, amount), saveNow = true)
    }

    /** Compra con diamantes la oferta [offer] de la tienda (oro o barras de energía); false si no alcanza. */
    fun buyDiamondOffer(offer: DiamondOffer): Boolean {
        val gameState = _gameState.value ?: return false
        set(DiamondRules.buyOffer(gameState, offer) ?: return false, saveNow = true)
        return true
    }

    /** Paga diamantes para que el huevo [eggId] sea de la especie [species] (GameRules.chooseEggSpecies); false si no se puede. */
    fun chooseEggSpecies(eggId: String, species: PetSpecies): Boolean {
        val gameState = _gameState.value ?: return false
        set(GameRules.chooseEggSpecies(gameState, eggId, species) ?: return false, saveNow = true)
        return true
    }

    /** Compra en la tienda la especie [species] (con oro: SpeciesShopRules.buy); false si no se puede. */
    fun buySpecies(species: PetSpecies): Boolean {
        val gameState = _gameState.value ?: return false
        set(SpeciesShopRules.buy(gameState, species) ?: return false, saveNow = true)
        return true
    }

    /**
     * Cría **al momento** un polluelo llamado [name] en el bioma actual, sin incubar (GameRules.hatch):
     * en el modo de pruebas, con [species], sale ya adulta. La compra normal es [buyEgg]. Devuelve por
     * qué se rechazó el nombre. Quien llama debe comprobar antes que alcanza el oro (GameRules.canHatch).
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

    /** Muda a la mascota [petId] a [biome] y viaja allí con ella (GameRules.migratePet); false si no se puede. */
    fun migratePet(petId: String, biome: Biome): Boolean {
        val gameState = _gameState.value ?: return false
        if (!GameRules.canMigrate(gameState, petId, biome)) return false
        set(GameRules.migratePet(advanceAll(gameState, clock.nowMillis()), petId, biome), saveNow = true)
        return true
    }

    /** La pluma que da en el tutorial la primera oleada del señuelo (TutorialRules.giveFeather); se guarda al momento. */
    fun giveTutorialFeather() {
        val gameState = _gameState.value ?: return
        set(TutorialRules.giveFeather(gameState), saveNow = true)
    }

    /** Omite el tutorial (TutorialRules.skip); con [debugReward], con el oro y los diamantes de las compilaciones de depuración; con [nameOf], con el equipo de tres pájaros. */
    fun skipTutorial(debugReward: Boolean = false, nameOf: ((PetSpecies) -> String)? = null) {
        val gameState = _gameState.value ?: return
        set(TutorialRules.skip(gameState, debugReward, clock.nowMillis(), nameOf), saveNow = true)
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

    /** Guarda las preferencias de los controles del combate, para el siguiente. */
    fun rememberCombatControls(controls: CombatControls) {
        val gameState = _gameState.value ?: return
        if (gameState.combatControls == controls) return
        set(gameState.copy(combatControls = controls), saveNow = true)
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

    /** Elige el modo de la partida: el de pruebas, [startTestMode] libre; la normal, [stopTestMode] (ver GameRules.setGameMode). */
    fun setGameMode(mode: GameMode) {
        if (mode == GameMode.test) startTestMode(null)
        else if (!stopTestMode()) _gameState.value?.let { set(GameRules.setGameMode(it, mode), saveNow = true) }
    }

    /**
     * Activa el **modo de pruebas**: guarda la partida como está y, a partir de aquí, se juega sobre una copia que
     * **nunca se guarda**, hasta [stopTestMode] (o hasta cerrar el juego). Con [node], la copia es una partida
     * normal como si se acabara de llegar a ese punto de la campaña (CampaignStart); con null, la de pruebas libre, con
     * todo desbloqueado (GameMode.test). Si ya estaba activado, se empieza otra vez desde la partida de verdad.
     */
    fun startTestMode(node: Int?, nameOf: (PetSpecies) -> String = { it.name }) {
        val real = savedState ?: _gameState.value ?: return
        if (savedState == null) flush()
        pendingSave?.cancel()
        pendingSave = null
        savedState = real
        val now = clock.nowMillis()
        show(
            if (node == null) GameRules.withTestNeeds(GameRules.setGameMode(real, GameMode.test))
            else CampaignStart.at(real, node, now, nameOf),
        )
        _testing.value = true
    }

    /** Desactiva el modo de pruebas: vuelve la partida guardada, puesta al día. false si no estaba activado. */
    fun stopTestMode(): Boolean {
        val real = savedState ?: return false
        savedState = null
        _testing.value = false
        show(real)
        tick()
        flush()
        return true
    }

    /** Cambia de partida entera: sin los avisos de lo que cambia de una a otra. */
    private fun show(state: GameStateEntity) {
        _gameState.value = state
    }

    /** La partida de verdad mientras se está en el modo de pruebas (null si no). */
    private var savedState: GameStateEntity? = null

    private val _testing = MutableStateFlow(false)

    /** Si está activado el modo de pruebas ([startTestMode]). */
    val testing: StateFlow<Boolean> = _testing.asStateFlow()

    /** Lo que hay que guardar al cerrar: la partida, o la de verdad si se está en el modo de pruebas. */
    val stateToSave: GameStateEntity? get() = savedState ?: _gameState.value


    /** Desde el árbol: aprende [upgrade] gastando una pluma de la bolsa que sirva (FeatherRules.learn); se guarda al momento. */
    fun learnUpgrade(petId: String, skillId: String, upgrade: SkillUpgrade): FeatherResult {
        val gameState = _gameState.value ?: return FeatherResult.Missing
        val now = clock.nowMillis()
        val (next, result) = FeatherRules.learn(advanceAll(gameState, now), petId, skillId, upgrade, now)
        set(next, saveNow = true)
        return result
    }

    /** Recoge el regalo del suelo [id] (ver GiftRules.pickUp); se guarda al momento. */
    fun pickUpGift(id: String): GroundGift? {
        val gameState = _gameState.value ?: return null
        val (next, picked) = GiftRules.pickUp(gameState, id)
        set(next, saveNow = true)
        return picked
    }

    /** Abre el primer cofre de la rutina diaria (DailyRules.openChest); null si no hay. */
    fun openDailyChest(): ChestReward? {
        val gameState = _gameState.value ?: return null
        val (next, reward) = DailyRules.openChest(gameState, random) ?: return null
        set(next, saveNow = true)
        return reward
    }

    /** Compra con diamantes un paquete de cartas, que se guarda sin abrir (SpeciesCardRules.buyPack); false si no alcanzan. */
    fun buyCardPack(pack: CardPack): Boolean {
        val gameState = _gameState.value ?: return false
        set(SpeciesCardRules.buyPack(gameState, pack) ?: return false, saveNow = true)
        return true
    }

    /** Abre un paquete de cartas guardado (SpeciesCardRules.openPack): las cartas que han salido; null si no hay. */
    fun openCardPack(pack: CardPack): List<CardDraw>? {
        val gameState = _gameState.value ?: return null
        val (next, cards) = SpeciesCardRules.openPack(gameState, pack, random) ?: return null
        set(next, saveNow = true)
        return cards
    }

    /** Usa una barra de energía con la mascota [petId] (por defecto, la seleccionada; CareRules.useEnergyBar); false si no se puede. */
    fun useEnergyBar(petId: String? = null): Boolean {
        val gameState = _gameState.value ?: return false
        val id = petId ?: gameState.activeId ?: return false
        val next = CareRules.useEnergyBar(advanceAll(gameState, clock.nowMillis()), id) ?: return false
        set(next, saveNow = true)
        return true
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

    /** Modo de pruebas: pone una mejora (ver GameRules.upgradeSkill). */
    fun upgradeSkill(petId: String, skillId: String, upgrade: SkillUpgrade) {
        val gameState = _gameState.value ?: return
        set(GameRules.upgradeSkill(gameState, petId, skillId, upgrade), saveNow = true)
    }

    /** Modo de pruebas: quita una mejora (ver GameRules.removeUpgrade). */
    fun removeUpgrade(petId: String, skillId: String, upgrade: SkillUpgrade) {
        val gameState = _gameState.value ?: return
        set(GameRules.removeUpgrade(gameState, petId, skillId, upgrade), saveNow = true)
    }

    /** Modo de pruebas: quita todas las mejoras de [petId] (ver GameRules.resetUpgrades). */
    fun resetUpgrades(petId: String) {
        val gameState = _gameState.value ?: return
        set(GameRules.resetUpgrades(gameState, petId), saveNow = true)
    }

    /** Oro ganado (p. ej. enemigos derrotados). */
    fun awardGold(amount: Int) {
        val gameState = _gameState.value ?: return
        set(GameRules.awardGold(gameState, amount))
    }

    /** Pone, quita o cambia los elementos de [biome] (solo si es suyo). */
    fun decorateBiome(biome: Biome, decor: BiomeDecor) {
        val gameState = _gameState.value ?: return
        if (!gameState.isUnlocked(biome)) return
        set(gameState.copy(biomeDecor = gameState.biomeDecor + (biome to decor)), saveNow = true)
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
     * los niveles que suba (ver GameRules.awardDuelXp). Devuelve lo ganado.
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

    /** Día de hoy (días desde 1970, en UTC) para la semilla del reto diario del señuelo (DecoyRules.dailySeed). */
    fun decoyDay(): Long = clock.nowMillis() / 86_400_000L

    /** Empieza un reto diario del señuelo, gratis o con diamantes (ver GameRules.startDecoyDaily); false si no se puede. */
    fun startDecoyDaily(): Boolean {
        val gameState = _gameState.value ?: return false
        set(GameRules.startDecoyDaily(gameState, clock.nowMillis()) ?: return false, saveNow = true)
        return true
    }

    /** Otra tanda de segundos jugando al señuelo: ánimo para todas (ver GameRules.playDecoy); se guarda al momento. */
    fun playDecoy() {
        val gameState = _gameState.value ?: return
        set(GameRules.playDecoy(advanceAll(gameState, clock.nowMillis())), saveNow = true)
    }

    /**
     * Fin de una partida del señuelo, se acabe como se acabe (también al salir a mitad); se guarda al
     * momento. [downedBy]: las que han jugado y los que ha derribado cada una (CareRules.finishDecoy);
     * [wavesCleared], las oleadas superadas; [recordLevel], en el modo normal, el nivel de dificultad
     * superado, para el récord de la mascota [petId]. Devuelve el cofre ganado (DecoyRewards), ya
     * sumado a la partida, o null si no llega.
     */
    fun finishDecoy(petId: String, daily: Boolean, wavesCleared: Int, recordLevel: Int, downedBy: Map<String, Int>): DecoyChest? {
        val gameState = _gameState.value ?: return null
        val now = clock.nowMillis()
        val outcome = CareRules.finishDecoy(advanceAll(gameState, now), downedBy, now)
        var next = outcome.state
        if (!daily) next = next.copy(decoySettings = DecoyRules.recordRun(next.decoySettings, petId, recordLevel))
        val chest = DecoyRewards.chestFor(daily, wavesCleared, random, free = daily && next.decoySettings.packPending)
        if (chest != null) next = DecoyRewards.add(next, chest)
        // El paquete de cartas del reto gratis es solo de esa partida.
        if (daily) next = next.copy(decoySettings = next.decoySettings.copy(packPending = false))
        apply(outcome.copy(state = next), saveNow = true)
        return chest
    }

    /**
     * Lo que hay que guardar si se cierra el juego de golpe (una partida del señuelo a medias): lo pone
     * la pantalla que lo necesite y lo llama la ventana antes de cerrarse.
     */
    var beforeExit: (() -> Unit)? = null

    /**
     * Después de un duelo (ver CareRules.afterDuel): gasta lo suyo a las que han luchado ([fought]),
     * cumple su deseo de pelear y da vínculo a la ganadora ([winnerId], si [won]). Se guarda al momento.
     */
    fun afterDuel(fought: List<String>, winnerId: String?, won: Boolean) {
        val gameState = _gameState.value ?: return
        apply(CareRules.afterDuel(advanceAll(gameState, clock.nowMillis()), fought, winnerId, won), saveNow = true)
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

    /** Intercambia la automática y la manual de [petId] (ver GameRules.swapActiveSlots). */
    fun swapActiveSlots(petId: String) {
        val gameState = _gameState.value ?: return
        set(GameRules.swapActiveSlots(gameState, petId), saveNow = true)
    }

    /** Vacía el hueco [slot] de la mascota [petId] (ver GameRules.unequipSlot). */
    fun unequipSlot(petId: String, slot: Int) {
        val gameState = _gameState.value ?: return
        set(GameRules.unequipSlot(gameState, petId, slot), saveNow = true)
    }



    /** Ayuda de depuración: borra la partida (todas las mascotas criadas). */
    fun reset() {
        // Lo que iba a guardarse de la partida de antes ya no se guarda.
        pendingSave?.cancel()
        pendingSave = null
        scope.launch {
            repository.clear()
            savedState = null
            _testing.value = false
            _gameState.value = GameStateEntity.newGuidedGame
        }
    }

    /**
     * En el **modo de pruebas** no se guarda nada: se juega sobre una copia en memoria de la
     * partida guardada y, al desactivarlo o cerrar el juego, todo lo hecho se pierde ([startTestMode]).
     */
    private val persistent: Boolean get() = savedState == null && _gameState.value?.gameMode != GameMode.test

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

    /** Aplica el resultado de un cuidado y cuenta sus avisos. */
    private fun apply(outcome: CareOutcome<*>, saveNow: Boolean = false) {
        set(outcome.state, saveNow)
        outcome.events.forEach { _events.trySend(it) }
    }

    /** Pone al día a todas; en la partida normal, cada una con su horario de sueño (SleepRules). */
    private fun advanceAll(gameState: GameStateEntity, now: Long) =
        GameRules.advanceAll(gameState, now, hourAt.takeIf { gameState.gameMode == GameMode.normal })

    private fun set(state: GameStateEntity, saveNow: Boolean = false) {
        // En el modo de pruebas, las necesidades siempre al máximo (ver GameRules.withTestNeeds).
        // El tutorial pasa de etapa en cuanto se completa la de ahora.
        val next = TutorialRules.advance(GameRules.withTestNeeds(state))
        val previous = _gameState.value
        if (next == previous) return
        _gameState.value = next
        // Los corazones de vínculo que se ganan o se pierden, se cuentan (cambien por lo que cambien).
        if (previous != null) {
            restedChanges(previous, next).forEach { _events.trySend(it) }
            dailyChanges(previous, next).forEach { _events.trySend(it) }
            heartChanges(previous, next).forEach { _events.trySend(it) }
            exhaustedChanges(previous, next).forEach { _events.trySend(it) }
        }
        if (saveNow) flush() else scheduleSave()
    }

    /** Avisos de la rutina diaria: tareas que se acaban de completar y el cofre del día. */
    private fun dailyChanges(before: GameStateEntity, after: GameStateEntity): List<LifeEvent> {
        val now = after.daily ?: return emptyList()
        val old = before.daily?.takeIf { it.day == now.day } ?: return emptyList()
        val done = now.tasks.filter { t -> t.done && old.tasks.none { it.kind == t.kind && it.done } }
            .map { LifeEvent.DailyTaskDone(it.kind) }
        return if (now.completed && !old.completed) done + LifeEvent.DailyChestReady(after.streak) else done
    }

    /** Avisos de las mascotas que se han despertado descansadas de una siesta completa. */
    private fun restedChanges(before: GameStateEntity, after: GameStateEntity): List<LifeEvent> =
        after.pets.mapNotNull { pet ->
            val old = before.byId(pet.id)?.lastRestedAt ?: return@mapNotNull null
            if (pet.lastRestedAt > old) LifeEvent.Rested(pet.id, pet.name) else null
        }

    /** Avisos de las mascotas que se acaban de quedar sin energía (GameRules.isExhausted). */
    private fun exhaustedChanges(before: GameStateEntity, after: GameStateEntity): List<LifeEvent> =
        after.pets.filter { pet -> GameRules.isExhausted(pet) && before.byId(pet.id)?.let { !it.isEgg && !GameRules.isExhausted(it) && !it.needs.isSleeping } == true }
            .map { LifeEvent.Exhausted(it.id, it.name) }

    /** Avisos de las mascotas cuyo número de corazones ha cambiado de [before] a [after]. */
    private fun heartChanges(before: GameStateEntity, after: GameStateEntity): List<LifeEvent> =
        after.pets.mapNotNull { pet ->
            val old = before.byId(pet.id)?.let { BondRules.hearts(it.bond) } ?: return@mapNotNull null
            val now = BondRules.hearts(pet.bond)
            if (now == old) null else LifeEvent.HeartsChanged(pet.id, pet.name, now, gained = now > old)
        }

    /**
     * Los ticks, una vez por segundo, ponen al día a todas las mascotas hasta "ahora",
     * eclosionan los huevos a los que les toca, hacen crecer a los polluelos, terminan los
     * entrenamientos y hacen que las parejas críen.
     */
    fun tick() {
        val gameState = _gameState.value ?: return
        val now = clock.nowMillis()
        _dayPhase.value = dayPhaseAt(now)
        val (next, events) = live(advanceAll(gameState, now), now)
        set(next, saveNow = events.isNotEmpty())
        events.forEach { _events.trySend(it) }
    }

    /**
     * Eclosiones y crías del día (ver BreedingRules), crecimiento de los polluelos (GrowthRules),
     * entrenamientos terminados (TrainingRules), antojos de las que tienen hambre (CravingRules),
     * deseos (WishRules) y regalos (GiftRules).
     */
    private fun live(gameState: GameStateEntity, now: Long): Pair<GameStateEntity, List<LifeEvent>> {
        val today = dayAt(now)
        val (bred, breedEvents) = BreedingRules.step(gameState, now, today)
        val (grown, growEvents) = GrowthRules.step(bred, now, random, nestOnHold)
        val (trained, trainEvents) = TrainingRules.step(grown, now)
        val lifeEvents = breedEvents + growEvents + trainEvents
        val craving = CravingRules.step(trained, random)
        val (wished, wishEvents) = WishRules.step(craving, now, today, random)
        val daily = DailyRules.step(wished, today, random)
        return GiftRules.step(daily, now, random) to lifeEvents + wishEvents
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
