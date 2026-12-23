package com.petbattle.features.combat.presentation.game

import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.decoy.domain.DecoyCard
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.DecoyProfile
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoySpec
import com.petbattle.features.decoy.domain.DecoyWave
import kotlin.random.Random

/**
 * Estado de una partida del señuelo dentro del duelo (DuelGame con [DuelGame.decoyRun]): la oleada
 * de ahora, las vidas, las virutas, las cartas, lo que lleva cada señuelo y las placas de hielo y
 * brasas de la arena. Las reglas, en DecoyRules y DecoyKind.
 * [decoyFor] crea el luchador de un señuelo (con la velocidad de la oleada); [random] decide las
 * oleadas (con la semilla del día en el reto diario: [dailyDay]).
 */
class DecoyRun(
    val decoyFor: (spec: DecoySpec, speed: Double) -> DuelFighter,
    val random: Random = Random.Default,
    val dailyDay: Long? = null,
    /** Lo que sabe hacer la mascota al empezar: decide qué tipos salen y cuándo (DecoyRules.wave). */
    profile: DecoyProfile = DecoyProfile(),
) {
    /** Lo que sabe hacer la mascota ahora (cambia al cambiar de habilidades: ver [reprofile]). */
    var profile: DecoyProfile = profile
        private set

    enum class Phase {
        /** Hay señuelos en el aire y corre el reloj de la oleada. */
        Fighting,

        /** Se acabó el tiempo: los que quedan salen de la pantalla (y quitan vidas). */
        Escaping,

        /** Entre oleadas: se eligen cartas, se compra y se cambian habilidades; sigue al pulsar [next]. */
        Pause,

        /** Sin vidas: partida terminada. */
        Over,
    }

    /** Lo que lleva cada señuelo en el aire. */
    class DecoyState(val kind: DecoyKind, val maxLayers: Int) {
        /** Reloj propio (para la invisibilidad de la sombra y el zigzag del papel), con desfase al azar. */
        var clock = 0.0

        /** La sombra ha recibido un golpe de luz: ya no se esconde. */
        var revealed = false

        /** Segundos que le quedan acelerado (el fuego con el aire). */
        var hasteLeft = 0.0

        /** Gran señuelo: tandas de señuelos que ya ha soltado. */
        var drops = 0

        /** Segundos hasta su próxima brasa (fuego) o su próximo quiebro (papel). */
        var nextTrick = 0.0

        /** Lo que se ve con [layers] capas (el acero se oxida; ver DecoyKind.shownAt). */
        fun shown(layers: Int) = kind.shownAt(layers)

        /** La sombra está escondida: 2 s de cada 4, si no la ha revelado la luz. */
        val hidden: Boolean get() = kind == DecoyKind.shadow && !revealed && clock % SHADOW_CYCLE >= SHADOW_CYCLE - SHADOW_HIDDEN
    }

    /** Placa de hielo (al romperse un señuelo de hielo) o brasa (estela del de fuego) en la arena. */
    class Hazard(val kind: Kind, val x: Double, val y: Double, var left: Double) {
        enum class Kind { Ice, Ember }

        /** Segundos con que sale (para que se apague poco a poco al dibujarla). */
        val life = left
    }

    var phase = Phase.Fighting
        internal set

    /** La oleada de ahora, desde 0 (la número [waveIndex] + 1). */
    var waveIndex = 0
        internal set

    /** Oleadas superadas (o aguantadas: las que se acaban con vidas). */
    var wavesCleared = 0
        internal set

    /** Señuelos derribados en toda la partida (los pequeños del nido y los del gran señuelo, también). */
    var downed = 0
        internal set

    var lives = DecoyRules.START_LIVES
        internal set

    /** Virutas (con decimales por el Imán; se muestran redondeadas hacia abajo). */
    var shavings = 0.0
        internal set

    /** Cartas cogidas en la partida (con repeticiones). */
    val cards = mutableListOf<DecoyCard>()

    /** Cartas para elegir en esta pausa (vacía: ninguna pendiente). */
    var cardChoices: List<DecoyCard> = emptyList()
        internal set

    /** Segundos que quedan de la huida. */
    var timer = 0.0
        internal set

    /** Vidas perdidas en la última huida, y recuperadas al superar la última oleada (para el aviso). */
    var lastLost = 0
        internal set
    var lastGained = 0
        internal set

    /** Segundos de oleada jugados que aún no han dado ánimo, y el ánimo ganado en la partida (DecoyRules.HAPPINESS_PER_TICK). */
    var playedSeconds = 0.0
    var moodGained = 0.0

    /** Viento de la oleada (unidades por segundo hacia la derecha; negativo, a la izquierda). */
    var wind = 0.0
        internal set

    val states = HashMap<DuelFlyer, DecoyState>()
    val hazards = mutableListOf<Hazard>()

    /** Segundos que le quedan a tu pájaro frenado por una placa de hielo, y con las habilidades enfriadas por una brasa. */
    var iceSlowLeft = 0.0
        internal set
    var emberLeft = 0.0
        internal set

    /** La oleada de ahora y la siguiente (para el aviso de la pausa). */
    var wave: DecoyWave = waveFor(0)
        private set
    var nextWave: DecoyWave = waveFor(1)
        private set

    /** Tipos que ya han salido en la partida (los demás, en el aviso de la pausa, salen como nuevos). */
    val seen: MutableSet<DecoyKind> = wave.kinds.toMutableSet()

    private fun waveFor(index: Int): DecoyWave =
        DecoyRules.wave(index + 1, random, profile, bonusSeconds = DecoyRules.HOURGLASS_SECONDS * count(DecoyCard.hourglass))

    /** Copias de [card] que lleva. */
    fun count(card: DecoyCard): Int = cards.count { it == card }

    fun has(card: DecoyCard): Boolean = card in cards

    /** Proyectiles que atraviesan un señuelo más (Perforar). */
    val pierce: Int get() = count(DecoyCard.pierce)

    /** Velocidad de ataque y de vuelo de tu pájaro por las cartas. */
    val attackBonus: Double get() = if (has(DecoyCard.doubleEdge)) 1.5 else 1.0
    val flightBonus: Double get() = if (has(DecoyCard.swiftFeathers)) 1.25 else 1.0

    /**
     * Las habilidades han cambiado: las oleadas que faltan se preparan con [profile] (en la pausa,
     * también la siguiente, que aún no ha salido).
     */
    fun reprofile(profile: DecoyProfile) {
        this.profile = profile
        if (phase == Phase.Pause) nextWave = waveFor(waveIndex + 1)
    }

    /** Pasa a la oleada siguiente (al acabar la pausa): la de ahora pasa a ser [nextWave]. */
    internal fun advance() {
        waveIndex++
        wave = nextWave
        nextWave = waveFor(waveIndex + 1)
        seen += wave.kinds
    }

    /** Los señuelos de la oleada de ahora. */
    fun fighters(): List<Pair<DecoySpec, DuelFighter>> = wave.decoys.map { it to decoyFor(it, wave.speed) }

    /** Suma virutas por [layers] capas quitadas (con el Imán, la mitad más). */
    internal fun earn(layers: Int) {
        shavings += layers * (if (has(DecoyCard.magnet)) 1.5 else 1.0)
    }

    /** Coge [card] de las que se ofrecen (Corazón de madera da sus vidas al momento). */
    fun pick(card: DecoyCard) {
        if (phase != Phase.Pause || card !in cardChoices) return
        cards += card
        if (card == DecoyCard.heart) lives += DecoyRules.HEART_LIVES
        cardChoices = emptyList()
        // El Reloj de arena ya cuenta en la siguiente oleada.
        nextWave = nextWave.copy(seconds = nextWave.seconds + if (card == DecoyCard.hourglass) DecoyRules.HOURGLASS_SECONDS else 0.0)
    }

    /** Compra 1 vida con virutas (en la pausa). */
    fun buyLife(): Boolean {
        if (phase != Phase.Pause || shavings < DecoyRules.LIFE_PRICE) return false
        shavings -= DecoyRules.LIFE_PRICE
        lives++
        return true
    }

    /** Compra una tanda más de cartas (en la pausa, sin otra pendiente). */
    fun buyCards(): Boolean {
        if (phase != Phase.Pause || cardChoices.isNotEmpty() || shavings < DecoyRules.CARD_PRICE) return false
        val choices = DecoyRules.cardChoices(cards, random)
        if (choices.isEmpty()) return false
        shavings -= DecoyRules.CARD_PRICE
        cardChoices = choices
        return true
    }

    /** El jugador pide la siguiente oleada (en la pausa; si hay cartas pendientes, se renuncia a ellas). */
    var wantsNext = false
        internal set

    fun next() {
        if (phase == Phase.Pause) {
            cardChoices = emptyList()
            wantsNext = true
        }
    }

    companion object {
        /** Ciclo de la sombra: de cada [SHADOW_CYCLE] s, [SHADOW_HIDDEN] escondida. */
        const val SHADOW_CYCLE = 4.0
        const val SHADOW_HIDDEN = 2.0

        /** Placa de hielo: segundos que dura, lo que frena a tu pájaro y cuánto le dura al salir. */
        const val ICE_PLATE_SECONDS = 3.0
        const val ICE_SLOW = 0.4
        const val ICE_SLOW_SECONDS = 1.0

        /** Brasas: una cada tanto del señuelo de fuego, lo que duran, y lo que enfrían (20 %, 2 s). */
        const val EMBER_EVERY = 0.45
        const val EMBER_SECONDS = 2.5
        const val EMBER_COOL = 0.2
        const val EMBER_COOL_SECONDS = 2.0

        /** Radio de una placa o una brasa en pájaros. */
        const val ICE_PLATE_RADIUS = 0.9
        const val EMBER_RADIUS = 0.35

        /** Fuego acelerado por el aire: cuánto y cuánto dura. */
        const val HASTE_FACTOR = 1.6
        const val HASTE_SECONDS = 3.0

        /** Papel: cada cuánto quiebra y cuánto gira como mucho. */
        const val ZIGZAG_EVERY = 0.5
        const val ZIGZAG_ANGLE = 1.1

        /** Radio de la metralla de Fragmentación en pájaros. */
        const val SHRAPNEL_RADIUS = 1.6

        /** Fuerza del viento (unidades por segundo, por cada unidad de alto de la arena). */
        const val WIND_FRACTION = 0.08
    }
}
