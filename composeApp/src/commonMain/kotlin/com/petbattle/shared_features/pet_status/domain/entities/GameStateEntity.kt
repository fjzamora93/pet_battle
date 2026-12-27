package com.petbattle.shared_features.pet_status.domain.entities

import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.domain.BiomeDecor
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_skills.domain.FeatherStack
import com.petbattle.shared_features.pet_skills.domain.GroundGift
import com.petbattle.shared_features.pet_food.domain.FoodBalance
import com.petbattle.shared_features.species_cards.domain.CardPack
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Modo de la partida. Se juega siempre en la normal; las compilaciones de depuración pueden activar el de pruebas en
 * las opciones (PetController.startTestMode), libre o desde un punto de la campaña (que es una partida normal: CampaignStart):
 * - [test] ("Modo de pruebas"): todas las habilidades disponibles para todas las mascotas, los
 *   entrenamientos del combate y las mejoras gratis (aunque tardan su tiempo, como en la normal), y
 *   todos los biomas abiertos, también el de pago (su compra se prueba empezando en un punto de la campaña).
 *   Empieza cada sesión con DiamondRules.TEST_MODE_DIAMONDS diamantes. **No se guarda nada**: se juega sobre una
 *   copia en memoria de la partida y al desactivarlo o cerrar el juego se pierde.
 * - [normal] ("Partida normal"): cada mascota solo puede usar las de sus elementos que haya aprendido
 *   (empieza con la básica de su elemento primario). En el combate elige entre el **entrenamiento**
 *   (oro y experiencia; rival ajustado a tu equipo) y la
 *   **campaña** (cada escenario enseña una habilidad: ver CampaignRules).
 */
@Serializable
enum class GameMode { test, normal }

/**
 * La partida: todas las mascotas criadas, repartidas por biomas, el bioma que se está
 * visitando, la mascota que se cuida en la pantalla principal (siempre de ese bioma), el oro
 * y los biomas comprados.
 */
@Serializable
data class GameStateEntity(
    val pets: List<PetEntity> = emptyList(),
    /** `null` si el bioma actual está vacío. */
    val activeId: String? = null,
    /** `null` solo en partidas antiguas sin migrar (ver GameRules.migrate). */
    val currentBiome: Biome? = null,
    /** Monedas de oro: se ganan en los duelos, los deseos y los regalos, y se gastan en huevos, biomas y comida. */
    val gold: Int = 0,
    /** Biomas comprados (el resto están bloqueados). */
    val unlockedBiomes: List<Biome> = emptyList(),
    /** El primer huevo es gratis; después cada uno cuesta. */
    val freeEggUsed: Boolean = false,
    /** Modo de la partida; null mientras no se ha elegido (al abrir la app se pregunta). */
    val gameMode: GameMode? = null,
    /**
     * Campaña (partida normal): cuántos puntos del recorrido (CampaignCatalog.nodes: jefes y
     * escenarios intermedios) se han superado. Se puede jugar cualquiera hasta el siguiente al
     * último superado (índice [campaignProgress], empezando en 0).
     */
    @SerialName("campaignNodes") val campaignProgress: Int = 0,
    /**
     * Obsoleto: el progreso de cuando los primeros jefes tenían dos escenarios intermedios. Solo se lee al
     * cargar (GameRules.migrate lo pasa a [campaignProgress]); siempre se guarda null.
     */
    @SerialName("campaignProgress") val oldCampaignProgress: Int? = null,
    /**
     * Las últimas habilidades elegidas para el rival en los modos que lo permiten (ids de la
     * pasiva, la automática y la manual; null si no llevaba). Se recuerdan de un combate a otro.
     */
    val rivalSkillIds: RivalSkillIds? = null,
    /**
     * La bolsa de plumas, acumuladas por elemento y rareza (ver FeatherRules). Clave nueva: las plumas
     * de antes eran por especie y no se cargan.
     */
    @SerialName("featherBag") val feathers: List<FeatherStack> = emptyList(),
    /**
     * Regalos que están en el suelo de los biomas hasta que se recogen (ver GiftRules). Clave nueva:
     * los de antes llevaban plumas por especie y no se cargan.
     */
    @SerialName("groundGiftsV2") val groundGifts: List<GroundGift> = emptyList(),
    /** Manjares guardados (regalos): se dejan en el suelo desde el menú de comida. */
    val rareTreats: Int = 0,
    /** Los controles del combate de la última vez (movimiento y qué habilidad es la manual; se recuerdan). */
    val combatControls: CombatControls = CombatControls(),
    /** Las opciones del minijuego del señuelo de la última vez (se recuerdan). */
    val decoySettings: DecoySettings = DecoySettings(),
    /** La rutina diaria de hoy (DailyRules); null hasta que se sortea la primera. */
    val daily: DailyRoutine? = null,
    /** Días seguidos con la rutina completa (se parte a la mitad por cada día perdido). */
    val streak: Int = 0,
    /** Último día (fecha local) en que se completó la rutina; -1 = nunca. */
    val lastCompletedDay: Long = -1,
    /** Cofres de la rutina por abrir: la racha con la que se ganó cada uno. */
    val chests: List<Int> = emptyList(),
    /** Barras de energía guardadas: al usar una, la mascota llena la energía al momento. */
    val energyBars: Int = 0,
    /** Huevos gratis ganados con la racha (además del primero). */
    val freeEggs: Int = 0,
    /** Diamantes, la moneda premium (ver DiamondRules): acelera esperas y compra lo más difícil de conseguir. */
    val diamonds: Int = 0,
    /** Especies compradas en la tienda (SpeciesShopRules), además de las iniciales. */
    val purchasedSpecies: List<PetSpecies> = emptyList(),
    /** Cartas reunidas de cada especie (SpeciesCardRules): para desbloquearla y, las de más, para subir su nivel. */
    val speciesCards: Map<PetSpecies, Int> = emptyMap(),
    /** Paquetes de cartas guardados sin abrir. */
    val cardPacks: Map<CardPack, Int> = emptyMap(),
    /** false solo en las partidas de antes de las cartas, hasta que se ponen al día al cargar (SpeciesCardRules.adopt). */
    val speciesCardsReady: Boolean = false,
    /** Etapa del tutorial (TutorialRules), desde 0; TutorialRules.DONE si no hay (las partidas de antes de que existiera) y SKIPPED si se ha omitido. */
    val tutorialStage: Int = TutorialRules.DONE,
    /** Los elementos que el jugador ha elegido en cada bioma; los que no están llevan los suyos (BiomeDecor.defaultFor). */
    val biomeDecor: Map<Biome, BiomeDecor> = emptyMap(),
) {
    val active: PetEntity? get() = pets.firstOrNull { it.id == activeId }

    fun byId(id: String) = pets.firstOrNull { it.id == id }

    /** Los elementos (arboleda, agua y forraje) que tiene [biome]. */
    fun decorOf(biome: Biome): BiomeDecor = biomeDecor[biome] ?: BiomeDecor.defaultFor(biome)

    fun petsIn(biome: Biome) = pets.filter { it.biome == biome }

    /**
     * Comprado; en el modo de pruebas, todos, también el de pago (no se guarda nada, así que da igual lo que se haga en ellos).
     */
    fun isUnlocked(biome: Biome) = biome in unlockedBiomes || gameMode == GameMode.test

    /** Mascotas del bioma que se está visitando. */
    val biomePets: List<PetEntity> get() = currentBiome?.let(::petsIn).orEmpty()

    /** Misma partida con la mascota que tiene el id de [pet] sustituida por [pet]. */
    fun replace(pet: PetEntity) = copy(pets = pets.map { if (it.id == pet.id) pet else it })

    companion object {
        /** Partida vacía sin bioma (solo como punto de partida de las migraciones y los tests). */
        val empty = GameStateEntity()

        /**
         * Partida nueva: en la pradera, que viene gratis, con el primer huevo gratis y algo de oro para
         * las primeras comidas (FoodBalance.STARTING_GOLD).
         */
        val newGame = GameStateEntity(
            currentBiome = Biome.grassland,
            unlockedBiomes = listOf(Biome.grassland),
            gold = FoodBalance.STARTING_GOLD,
            speciesCardsReady = true,
        )

        /** Una partida nueva de un jugador nuevo: empieza con el tutorial (TutorialRules) y sus diamantes. */
        val newGuidedGame = newGame.copy(tutorialStage = 0, diamonds = TutorialRules.STARTING_DIAMONDS)
    }
}

/** Ids de las habilidades elegidas para el rival (ver [GameStateEntity.rivalSkillIds]). */
@Serializable
data class RivalSkillIds(val passive: String? = null, val auto: String? = null, val manual: String? = null)

/**
 * Quién maneja a tu pájaro en el combate y en el señuelo: solo se elige uno. Nunca se llevan a mano el
 * movimiento y el ataque a la vez: lo que queda a mano ([manualMovement], volar; sin [autoAttack], atacar)
 * se hace tocando la arena, y en [combat] no hay nada que tocar.
 */
enum class CombatMode(val label: String, val hint: String, val manualMovement: Boolean, val autoAttack: Boolean) {
    movement("Movimiento automático", "Toca para atacar", manualMovement = false, autoAttack = false),
    attack("Ataque automático", "Toca para moverte", manualMovement = true, autoAttack = true),
    combat("Combate automático", "Lucha solo", manualMovement = false, autoAttack = true),
}

/**
 * Preferencias de los controles del combate (pestaña Controles de la barra lateral):
 * [manualMovement], si tu pájaro se mueve a mano, tocando la arena, en vez de volar solo (por defecto, solo);
 * [firstSlotManual], si la habilidad 1 va como manual y la 2 como automática (por defecto, al revés);
 * [autoAttack], si las dos habilidades se lanzan solas (por defecto, la manual se lanza tocando).
 * Se guardan sueltos, como siempre, para leer las partidas antiguas; se usan con [mode].
 */
@Serializable
data class CombatControls(val manualMovement: Boolean = false, val firstSlotManual: Boolean = false, val autoAttack: Boolean = false) {
    constructor(mode: CombatMode, firstSlotManual: Boolean) : this(mode.manualMovement, firstSlotManual, mode.autoAttack)

    /** El modo elegido. Las partidas antiguas con todo a mano (ya no se puede) pasan a mover a mano. */
    val mode: CombatMode
        get() = when {
            manualMovement -> CombatMode.attack
            autoAttack -> CombatMode.combat
            else -> CombatMode.movement
        }
}

/**
 * Lo que recuerda el minijuego del señuelo (ver DecoyRules): el nivel de dificultad más alto que ha
 * superado cada mascota en el modo normal ([bestWave], por id de mascota), cuándo se empezó el último reto diario gratis ([dailyStartedAt], ms
 * epoch; 0, nunca): el siguiente, a las 20 h; y si el reto diario en marcha es el gratis ([packPending]), que es
 * el único cuyo cofre trae un paquete de cartas (los que se repiten con diamantes, no).
 */
@Serializable
data class DecoySettings(
    val bestWave: Map<String, Int> = emptyMap(),
    val dailyStartedAt: Long = 0,
    val packPending: Boolean = false,
)
