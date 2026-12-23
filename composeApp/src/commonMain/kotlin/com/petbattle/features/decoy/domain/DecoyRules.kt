package com.petbattle.features.decoy.domain

import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.SkillRange

/** Un señuelo de una oleada: su tipo, las capas con que sale y su tamaño (los del nido, pequeños). */
data class DecoySpec(val kind: DecoyKind, val layers: Int = kind.layers, val size: Double = kind.size)

/**
 * Una oleada del señuelo: los que salen ([decoys]), cuántos segundos dura ([seconds]), su
 * modificador ([modifier], si lleva) y lo rápido que vuelan todos ([speed], × la de su tipo).
 */
data class DecoyWave(
    val decoys: List<DecoySpec>,
    val seconds: Double,
    val modifier: DecoyModifier? = null,
    val speed: Double = 1.0,
) {
    /** Capas que hay que quitar para superarla. */
    val layers: Int get() = decoys.sumOf { it.layers }

    /** Los tipos que salen, sin repetir, en el orden en que aparecen. */
    val kinds: List<DecoyKind> get() = decoys.map { it.kind }.distinct()
}

/**
 * Lo que sabe hacer la mascota que juega: su [level] y los tipos que puede romper ([breakable]: los
 * que alguna de sus activas daña, ver [of]). Decide qué tipos salen y cuándo (DecoyRules.wave).
 */
data class DecoyProfile(val level: Int = 0, val breakable: Set<DecoyKind> = DecoyKind.entries.toSet()) {
    fun canBreak(kind: DecoyKind): Boolean = kind in breakable

    companion object {
        /**
         * El de una mascota de nivel [level] con estas activas ([actives]: elemento y alcance de cada
         * una): rompe un tipo si alguna le quita capas (no lo resiste ni le beneficia).
         */
        fun of(level: Int, actives: List<Pair<PetElement, SkillRange?>>): DecoyProfile = DecoyProfile(
            level,
            DecoyKind.entries.filter { k ->
                actives.any { (e, r) -> k.reactionTo(e, r) in setOf(DecoyReaction.Normal, DecoyReaction.Weak) }
            }.toSet(),
        )
    }
}

/** Modificador de una oleada (desde la 11, una de cada tres; ver DecoyRules.modifierFor). */
enum class DecoyModifier(val label: String, val hint: String) {
    wind("Viento", "Todo deriva hacia un lado, también tus ataques."),
    fog("Niebla", "Solo ves los señuelos que están cerca de tu pájaro."),
    night("Noche", "Es de noche: salen el doble de sombras."),
    stampede("Estampida", "El doble de señuelos, con la mitad de capas."),
    elemental("Oleada elemental", "Todos los señuelos son del mismo tipo."),
    countdown("Contrarreloj", "La mitad de tiempo, pero si los derribas todos recuperas 2 vidas."),
}

/** Carta de mejora de la partida (se elige una de tres cada 5 oleadas; ver DecoyRules.cardChoices). */
enum class DecoyCard(val label: String, val text: String, val maxCopies: Int = 1) {
    pierce("Perforar", "Cada proyectil atraviesa 1 señuelo más.", maxCopies = 2),
    sharpen("Afilado", "Los golpes eficaces quitan 3 capas en vez de 2."),
    shrapnel("Fragmentación", "Al derribar un señuelo, su metralla quita 1 capa a los que estén cerca."),
    hourglass("Reloj de arena", "+3 s en cada oleada.", maxCopies = 3),
    heart("Corazón de madera", "+3 vidas ahora.", maxCopies = 99),
    doubleEdge("Doble filo", "+50 % de velocidad de ataque, pero cada señuelo que huye quita 1 vida más."),
    magnet("Imán de virutas", "+50 % de virutas."),
    swiftFeathers("Plumas veloces", "+25 % de velocidad de vuelo."),
}

/**
 * Minijuego del señuelo (ver docs/reglas-de-cuidado.md, «El señuelo»): oleadas sin fin de señuelos
 * por capas, con debilidades y resistencias por elemento (DecoyKind); se acaba al quedarse sin vidas.
 * - Empiezas con [START_LIVES] vidas. Los que siguen en pie al acabarse el tiempo huyen y quitan
 *   tantas vidas como capas les quedan ([escapeCost]).
 * - El reloj de cada oleada crece por tramos ([secondsFor]), más despacio que las capas que entran.
 * - Las oleadas se generan con un presupuesto de capas que crece poco a poco ([layerBudget]). Cada
 *   tipo aparece a partir de una oleada (antes cuanto más nivel tiene la mascota: [unlockWave]), y la
 *   primera vez sale en cantidad, para presentarlo. **Hasta la [UNFAIR_FROM] solo salen tipos que la
 *   mascota puede romper con alguna de sus activas** ([DecoyProfile]); después, cada vez más de los que
 *   no. Cada [BOSS_EVERY] oleadas sale el gran señuelo.
 * - Cada golpe quita 1 capa; si es débil, [WEAK_LAYERS] (con Afilado, 3); si resiste, ninguna. Tras
 *   un golpe el señuelo no pierde otra capa en [HIT_GRACE_SECONDS].
 * - Cada capa quitada da 1 viruta (con el Imán, 1,5); en la pausa se compran vidas
 *   ([LIFE_PRICE]) o una tanda más de cartas ([CARD_PRICE]). Cada [CARD_EVERY] oleadas se elige una
 *   carta de tres.
 * - Premio: **ánimo por tiempo jugado**, [HAPPINESS_PER_TICK] cada [HAPPINESS_TICK_SECONDS] s de
 *   oleada (no en las pausas), al momento. No gasta energía ni da oro ni XP.
 */
object DecoyRules {
    /** Vidas al empezar. */
    const val START_LIVES = 20

    /** Lo que tardan en salir de la pantalla los que huyen. */
    const val ESCAPE_SECONDS = 1.2

    /** Segundos tras un golpe en que el señuelo no puede volver a perder una capa. */
    const val HIT_GRACE_SECONDS = 0.3

    /** Capas que quita un golpe eficaz (débil), y con la carta Afilado. */
    const val WEAK_LAYERS = 2
    const val SHARP_WEAK_LAYERS = 3

    /** Lo más que quita en vidas el gran señuelo al huir (no acaba la partida de golpe). */
    const val BOSS_ESCAPE_MAX = 10

    /** Hasta esta oleada (sin incluirla) solo salen tipos que la mascota puede romper. */
    const val UNFAIR_FROM = 12

    /** Parte de los que no puede romper desde [UNFAIR_FROM]: sube esto por oleada, hasta [UNFAIR_MAX]. */
    const val UNFAIR_PER_WAVE = 0.03
    const val UNFAIR_MAX = 0.4

    /** Cada cuántas oleadas sale el gran señuelo (y se recupera 1 vida al superarla). */
    const val BOSS_EVERY = 10

    /** Cada cuántas oleadas superadas se elige una carta. */
    const val CARD_EVERY = 5

    /** Vidas que da la carta Corazón de madera, y las que devuelve superar una Contrarreloj. */
    const val HEART_LIVES = 3
    const val COUNTDOWN_LIVES = 2

    /** Segundos de más por cada Reloj de arena. */
    const val HOURGLASS_SECONDS = 3.0

    /** Precio en virutas de 1 vida y de una tanda más de cartas. */
    const val LIFE_PRICE = 15
    const val CARD_PRICE = 40

    /** Capas que pierde el gran señuelo entre cada par de señuelos que suelta, y cuántos suelta. */
    const val BOSS_DROP_EVERY = 5
    const val BOSS_DROP_COUNT = 2

    /** Señuelos de madera pequeños que suelta el nido, y su tamaño. */
    const val NEST_CHICKS = 3
    const val NEST_CHICK_SIZE = 0.7

    /** Ánimo (de 100) que da cada [HAPPINESS_TICK_SECONDS] s de oleada jugada. */
    const val HAPPINESS_PER_TICK = 10.0
    const val HAPPINESS_TICK_SECONDS = 10.0

    /** Segundos de la oleada número [number] (desde 1), sin modificador ni cartas. */
    fun secondsFor(number: Int): Double = when {
        number <= 5 -> 10.0 + (number - 1)
        number <= 10 -> 15.0 + 0.5 * (number - 6)
        number <= 20 -> 18.0 + 0.5 * (number - 11)
        else -> min(30.0, 23.0 + 0.25 * (number - 21))
    }

    /** Capas de la oleada número [number]: 3 en la primera y suben poco a poco (15 en la 10, 31 en la 20). */
    fun layerBudget(number: Int): Int = (3 + 1.1 * (number - 1) + 0.02 * (number - 1) * (number - 1)).roundToInt()

    /** Velocidad de vuelo de los señuelos en la oleada [number]: sube un 2 % por oleada desde la 21, hasta +40 %. */
    fun speedFor(number: Int): Double = 1.0 + (0.02 * (number - 20)).coerceIn(0.0, 0.4)

    /** Capas del gran señuelo en la oleada [number]: 10 en la 10, 20 en la 20 y 5 más cada 10. */
    fun bossLayers(number: Int): Int = if (number <= 10) 10 else 20 + 5 * ((number - 20) / BOSS_EVERY)

    /** Oleada desde la que sale cada tipo con una mascota de nivel 0. */
    private fun baseUnlock(kind: DecoyKind): Int = when (kind) {
        DecoyKind.wood -> 1
        DecoyKind.iron -> 3
        DecoyKind.steel -> 5
        DecoyKind.ice -> 6
        DecoyKind.flame -> 7
        DecoyKind.stone -> 9
        DecoyKind.shadow -> 11
        DecoyKind.paper -> 12
        DecoyKind.lead -> 14
        DecoyKind.nest -> 15
        DecoyKind.mirror -> 16
        DecoyKind.boss -> BOSS_EVERY
    }

    /**
     * Oleada desde la que sale [kind] con una mascota de nivel [level]: una antes por nivel (más
     * variedad desde el principio), pero nunca antes de la 3 (salvo la madera, desde la 1).
     */
    fun unlockWave(kind: DecoyKind, level: Int): Int {
        val base = baseUnlock(kind)
        return max(min(base, 3), base - level)
    }

    /** Los tipos que pueden salir en las mezclas (todos menos el gran señuelo). */
    val mixPool: List<DecoyKind> = DecoyKind.entries.filter { it != DecoyKind.boss }

    /** El modificador de la oleada [number]: desde la 11, una de cada tres (no en las del gran señuelo). */
    fun modifierFor(number: Int, random: Random): DecoyModifier? =
        if (number >= 11 && (number - 11) % 3 == 0 && number % BOSS_EVERY != 0) DecoyModifier.entries[random.nextInt(DecoyModifier.entries.size)]
        else null

    private fun many(kind: DecoyKind, n: Int) = List(n) { DecoySpec(kind) }

    /** Parte de los señuelos de la oleada [number] que pueden ser de tipos que la mascota no rompe. */
    fun unfairShare(number: Int): Double =
        if (number < UNFAIR_FROM) 0.0 else min(UNFAIR_MAX, UNFAIR_PER_WAVE * (number - UNFAIR_FROM + 1))

    /** Una mezcla al azar de [budget] capas: de [fair] y, con probabilidad [unfairShare], de [unfair]. */
    private fun mix(budget: Int, fair: List<DecoyKind>, unfair: List<DecoyKind>, unfairShare: Double, random: Random): List<DecoySpec> {
        val out = mutableListOf<DecoySpec>()
        var left = budget
        while (left > 0) {
            val pool = if (unfair.isNotEmpty() && random.nextDouble() < unfairShare) unfair else fair
            // Si no cabe ninguno, el más pequeño que puede romper (se pasa un poco del presupuesto).
            val fits = pool.filter { it.layers <= left }.ifEmpty { fair.filter { it.layers <= left } }
                .ifEmpty { listOf(fair.minBy { it.layers }) }
            val k = fits[random.nextInt(fits.size)]
            out += DecoySpec(k)
            left -= k.layers
        }
        return out
    }

    /**
     * La oleada número [number] (desde 1) para una mascota como [profile]. [random] decide las mezclas
     * y los modificadores (en el reto diario, con la semilla del día). [bonusSeconds]: lo que añaden
     * las cartas.
     */
    fun wave(number: Int, random: Random, profile: DecoyProfile = DecoyProfile(), bonusSeconds: Double = 0.0): DecoyWave {
        val modifier = modifierFor(number, random)
        val unlocked = mixPool.filter { unlockWave(it, profile.level) <= number }
        // Los que puede romper (siempre hay alguno: si no ha salido ninguno aún, el primero que pueda).
        val fair = unlocked.filter(profile::canBreak).ifEmpty {
            listOf(mixPool.filter(profile::canBreak).minByOrNull { baseUnlock(it) } ?: DecoyKind.wood)
        }
        val unfair = unlocked.filterNot(profile::canBreak)
        val share = unfairShare(number)
        val budget = layerBudget(number)
        var decoys = when {
            number % BOSS_EVERY == 0 ->
                listOf(DecoySpec(DecoyKind.boss, bossLayers(number))) + mix(max(2, budget - bossLayers(number)), fair, unfair, share, random)
            else -> {
                // Un tipo nuevo sale en cantidad (la mitad de las capas), para presentarlo.
                val newcomer = fair.filter { unlockWave(it, profile.level) == number && it != DecoyKind.wood }.maxByOrNull { baseUnlock(it) }
                if (newcomer != null) {
                    val n = max(1, budget / 2 / newcomer.layers)
                    many(newcomer, n) + mix(max(0, budget - n * newcomer.layers), fair, unfair, share, random)
                } else {
                    mix(budget, fair, unfair, share, random)
                }
            }
        }
        when (modifier) {
            DecoyModifier.stampede -> decoys = (decoys + decoys).map { it.copy(layers = max(1, it.layers / 2)) }
            DecoyModifier.elemental -> {
                // Siempre de uno que pueda romper.
                val k = fair[random.nextInt(fair.size)]
                val total = decoys.sumOf { it.layers }
                decoys = List(max(2, total / k.layers)) { DecoySpec(k) }
            }
            DecoyModifier.night -> if (DecoyKind.shadow in fair || number >= UNFAIR_FROM) {
                val shadows = decoys.count { it.kind == DecoyKind.shadow }
                decoys = decoys + many(DecoyKind.shadow, max(2, shadows))
            }
            else -> Unit
        }
        var seconds = secondsFor(number)
        if (modifier == DecoyModifier.countdown) seconds /= 2
        return DecoyWave(decoys, seconds + bonusSeconds, modifier, speedFor(number))
    }

    /** Vidas que quita al huir un señuelo con [layersLeft] capas (el gran señuelo, como mucho [BOSS_ESCAPE_MAX]). */
    fun escapeCost(kind: DecoyKind, layersLeft: Int, doubleEdge: Boolean): Int =
        (if (kind == DecoyKind.boss) min(BOSS_ESCAPE_MAX, layersLeft) else layersLeft) + (if (doubleEdge) 1 else 0)

    /** Capas que quita un golpe con esta reacción (con o sin Afilado). */
    fun layersFor(reaction: DecoyReaction, sharpened: Boolean): Int = when (reaction) {
        DecoyReaction.Normal -> 1
        DecoyReaction.Weak -> if (sharpened) SHARP_WEAK_LAYERS else WEAK_LAYERS
        else -> 0
    }

    /** Vidas que devuelve superar la oleada [number] (las del gran señuelo, 1; la Contrarreloj, 2). */
    fun livesForClearing(number: Int, modifier: DecoyModifier?): Int =
        (if (number % BOSS_EVERY == 0) 1 else 0) + (if (modifier == DecoyModifier.countdown) COUNTDOWN_LIVES else 0)

    /** Si tras superar la oleada [number] toca elegir carta. */
    fun cardAfter(number: Int): Boolean = number % CARD_EVERY == 0

    /** Tres cartas al azar (distintas) de las que aún se pueden coger con [owned]. */
    fun cardChoices(owned: List<DecoyCard>, random: Random): List<DecoyCard> =
        DecoyCard.entries.filter { c -> owned.count { it == c } < c.maxCopies }.shuffled(random).take(3)

    /** Semilla del reto diario del día [day] (días desde 1970): la misma para todos ese día. */
    fun dailySeed(day: Long): Int = (day * 2654435761L xor 0x5DEECE66DL).toInt()

    /** [settings] saneadas: sin récords negativos. */
    fun clamp(settings: DecoySettings) = settings.copy(
        bestWave = settings.bestWave.mapValues { max(0, it.value) },
        dailyBest = settings.dailyBest.mapValues { max(0, it.value) },
    )

    /**
     * [settings] tras una partida de [petId] que ha llegado a superar [wavesCleared] oleadas: guarda
     * la mejor (la del reto diario [dailyDay], si lo era; un día nuevo empieza de cero).
     */
    fun recordRun(settings: DecoySettings, petId: String, wavesCleared: Int, dailyDay: Long?): DecoySettings =
        if (dailyDay == null) {
            settings.copy(bestWave = settings.bestWave + (petId to max(settings.bestWave[petId] ?: 0, wavesCleared)))
        } else {
            val best = if (settings.dailyDay == dailyDay) settings.dailyBest else emptyMap()
            settings.copy(dailyDay = dailyDay, dailyBest = best + (petId to max(best[petId] ?: 0, wavesCleared)))
        }

    /** Ánimo tras [ticks] tandas de [HAPPINESS_TICK_SECONDS] s jugadas sobre [happiness] (sin pasar de [max]). */
    fun happinessFor(happiness: Double, ticks: Int, max: Double): Double =
        min(max, happiness + HAPPINESS_PER_TICK * ticks)
}
