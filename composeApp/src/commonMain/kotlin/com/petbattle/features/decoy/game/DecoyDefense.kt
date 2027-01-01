package com.petbattle.features.decoy.game

import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.features.decoy.domain.DecoyDefenseRules
import com.petbattle.features.decoy.domain.DecoyDefenseRules.Attack
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.DecoyMap
import com.petbattle.features.decoy.domain.DecoyModifier
import com.petbattle.features.decoy.domain.DecoyProfile
import com.petbattle.features.decoy.domain.DecoyReaction
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoySpec
import com.petbattle.features.decoy.domain.DecoyWave
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.ParalyzeEffect
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.SlowEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Una mascota colocada en el punto de apoyo [perch] del mapa: no se mueve y ataca sola con todas sus habilidades
 * equipadas (la pasiva y las activas), cada una con su recarga. Empieza sin mejoras: se compran con el oro de la
 * partida ([bought]), de entre las que ya ha aprendido.
 */
class DecoyTower(val fighter: DuelFighter, val perch: Int) {
    val petId: String = fighter.petId ?: fighter.name

    /** Sus habilidades: la pasiva y las activas (sin repetir). */
    val skills: List<PetSkillEntity> = (listOfNotNull(fighter.passiveSkill) + fighter.skills).distinct()

    /** Las mejoras compradas en esta partida, por id de habilidad. */
    val bought = HashMap<String, List<SkillUpgrade>>()

    /** Segundos que faltan para que cada habilidad (por id) vuelva a estar lista. */
    val cooldowns = HashMap<String, Double>()

    /** Cuándo puede volver a golpear con la pasiva al chocar a cada señuelo. */
    val touchReady = HashMap<DecoyTarget, Double>()

    /** Hacia dónde mira (hacia su último objetivo) y segundos desde su último ataque (para animarlo). */
    var facingRight = true
    var castAge = 99.0

    /** Capas quitadas y señuelos derribados en la partida. */
    var hits = 0
    var downed = 0

    fun upgradesOf(skill: PetSkillEntity): List<SkillUpgrade> = bought[skill.id].orEmpty()
}

/** Un señuelo en el aire: sus capas, cómo vuela y lo que le han hecho. */
class DecoyTarget(val spec: DecoySpec, var x: Double, var y: Double) {
    val kind: DecoyKind get() = spec.kind
    var layers = spec.layers
    val maxLayers = spec.layers
    var vx = 0.0
    var vy = 0.0

    /** Segundos que faltan para que entre por la derecha; ya dentro, rebota en los bordes. */
    var delay = 0.0
    var entered = false

    /** Reloj propio (la sombra y el papel), con desfase al azar. */
    var clock = 0.0
    var revealed = false
    var hasteLeft = 0.0
    var drops = 0
    var nextTrick = 0.0
    var turnIn = 0.0

    /** Frenado (agua) y paralizado (electricidad), y la habilidad que lo hizo (su estado se pinta con su hoja). */
    var slowLeft = 0.0
    var slowFactor = 1.0
    var stunLeft = 0.0
    var statusSkill: PetSkillEntity? = null
    var statusLeft = 0.0

    /** Parpadeo al recibir un golpe, y si está huyendo. */
    var flash = 0.0
    var escaping = false

    val alive: Boolean get() = layers > 0
    val size: Double get() = spec.size

    /** Lo que se ve con sus capas (el acero se oxida; DecoyKind.shownAt). */
    val shown: DecoyKind get() = kind.shownAt(layers)

    /** La sombra escondida: 2 s de cada 4, si la luz no la ha descubierto. */
    val hidden: Boolean
        get() = kind == DecoyKind.shadow && !revealed && clock % DecoyDefense.SHADOW_CYCLE >= DecoyDefense.SHADOW_CYCLE - DecoyDefense.SHADOW_HIDDEN

    /** Si ya se le puede apuntar: dentro, a la vista y con capas. */
    val targetable: Boolean get() = alive && entered && !hidden && !escaping
}

/** Un proyectil de una mascota (o, con [lob], lo que cae y estalla en [tx], [ty]). */
class DecoyShot(
    val tower: DecoyTower,
    val skill: PetSkillEntity,
    var x: Double,
    var y: Double,
    var vx: Double,
    var vy: Double,
    val maxTravel: Double,
    val radius: Double,
    val lob: Boolean = false,
    val tx: Double = 0.0,
    val ty: Double = 0.0,
    val blastRadius: Double = 0.0,
) {
    var travelled = 0.0
    val hit = HashSet<DecoyTarget>()
    var bounces = 0
    var forks = 0
    var pierceChance = 0.0
    var dead = false
    val angle: Double get() = atan2(vy, vx)
}

/** Lo que se ve un momento: un impacto, un cono, un estallido o un pulso, con la hoja de [skill]. */
class DecoyEffect(
    val kind: Kind,
    val skill: PetSkillEntity,
    val x: Double,
    val y: Double,
    val size: Double,
    val life: Double,
    val angle: Double = 0.0,
) {
    enum class Kind { Impact, Cone, Blast, Pulse }

    var age = 0.0
    val t: Double get() = (age / life).coerceIn(0.0, 1.0)
}

/** Un texto que sube y se desvanece («¡Eficaz!», «Resiste», «Falla»). */
class DecoyText(val text: String, val color: Long, val x: Double, var y: Double) {
    var age = 0.0
}

/** Placa de hielo (al romperse uno de hielo) o brasa (estela del de fuego): frenan a las mascotas que tienen cerca. */
class DecoyHazard(val kind: Kind, val x: Double, val y: Double, var left: Double) {
    enum class Kind { Ice, Ember }

    val life = left
}

/**
 * Una partida del señuelo como **defensa de la torre** (DecoyDefenseRules): el jugador coloca sus mascotas ([team]) en
 * los puntos de apoyo de [map] pagando oro ([place]) y les compra mejoras ([buy]); ellas atacan solas. Las oleadas
 * (DecoyRules.wave, con más capas: DecoyDefenseRules.layerBudget) entran por la derecha y vuelan libres hasta que se
 * acaba el reloj; entonces las que quedan huyen por la izquierda y quitan vidas. Sin vidas, se acaba.
 *
 * [daily]: reto diario (DecoyRules.DAILY_WAVES oleadas, desde el nivel 1). En el modo normal, sin fin desde [startLevel].
 * [profile]: lo que sabe hacer el equipo, para qué tipos salen (DecoyRules.wave). Todo es determinista con [random].
 */
class DecoyDefense(
    val map: DecoyMap,
    val team: List<DuelFighter>,
    private val random: Random = Random.Default,
    val daily: Boolean = false,
    val startLevel: Int = 1,
    val profile: DecoyProfile = DecoyProfile(),
) {
    enum class Phase {
        /** Antes de la primera oleada: se colocan las mascotas. */
        Setup,

        /** Corre el reloj de la oleada. */
        Fighting,

        /** Se acabó el tiempo: los que quedan huyen (y quitan vidas). */
        Escaping,

        /** Entre oleadas; sigue al pedir la siguiente ([next]). */
        Pause,

        /** Partida terminada. */
        Over,
    }

    var width = DuelBalance.ARENA_HEIGHT * 16 / 9
        private set
    val height = DuelBalance.ARENA_HEIGHT

    /** Ajusta el ancho de la arena a la pantalla ([aspect], ancho / alto): el mapa se estira con ella. */
    fun resize(aspect: Double) {
        width = height * aspect.coerceIn(1.2, 3.0)
    }

    /** Reloj de la partida (para animar), en segundos. */
    var time = 0.0
        private set

    var phase = Phase.Setup
        private set

    var waveIndex = 0
        private set
    val round: Int get() = waveIndex + 1
    val level: Int get() = startLevel + waveIndex

    /** Oleadas para el cofre (en el reto diario, además, todas las que tiene). */
    val goal: Int get() = if (daily) DecoyRules.DAILY_WAVES else DecoyRules.NORMAL_GOAL

    var wavesCleared = 0
        private set

    /** Nivel de dificultad más alto superado en la partida (0: ninguno). */
    val levelReached: Int get() = if (wavesCleared == 0) 0 else startLevel + wavesCleared - 1

    var downed = 0
        private set

    /** Señuelos derribados por cada mascota colocada (por id): las que han jugado. */
    val downedBy = LinkedHashMap<String, Int>()

    var lives = DecoyRules.START_LIVES
        private set
    var gold = DecoyDefenseRules.START_GOLD
        private set

    /** Segundos que quedan de la oleada (o de la huida). */
    var timeLeft = 0.0
        private set

    /** Vidas perdidas en la última huida y ganadas en la última oleada (para la pausa). */
    var lastLost = 0
        private set
    var lastGained = 0
        private set

    /** Segundos de oleada jugados que aún no han dado ánimo, y el ánimo ganado (los lleva la pantalla). */
    var playedSeconds = 0.0
    var moodGained = 0.0

    /** Viento de la oleada (unidades/s hacia la derecha; negativo, a la izquierda). */
    var wind = 0.0
        private set

    var wave: DecoyWave = waveFor(0)
        private set
    var nextWave: DecoyWave = waveFor(1)
        private set

    /** Tipos que ya han salido (los demás, en el aviso, salen como nuevos). */
    val seen: MutableSet<DecoyKind> = mutableSetOf()

    val towers = mutableListOf<DecoyTower>()
    val decoys = mutableListOf<DecoyTarget>()
    val shots = mutableListOf<DecoyShot>()
    val effects = mutableListOf<DecoyEffect>()
    val texts = mutableListOf<DecoyText>()
    val hazards = mutableListOf<DecoyHazard>()

    /** Aviso de cada golpe (la habilidad y su elemento), para su sonido. */
    var onImpact: ((PetSkillEntity, PetElement) -> Unit)? = null

    private fun waveFor(index: Int): DecoyWave =
        DecoyRules.wave(startLevel + index, random, profile, budgetFactor = DecoyDefenseRules.budgetFactor(startLevel + index))

    val finished: Boolean get() = phase == Phase.Over

    // --- Colocar y mejorar ----------------------------------------------------------------------

    /** Dónde está el punto de apoyo [perch] (unidades de arena). */
    fun perchX(perch: Int): Double = map.perches[perch].x * width
    fun perchY(perch: Int): Double = map.perches[perch].y * height

    /** Centro del cuerpo de una mascota colocada (un poco por encima de sus patas). */
    fun towerX(t: DecoyTower): Double = perchX(t.perch)
    fun towerY(t: DecoyTower): Double = perchY(t.perch) - DecoyDefenseRules.BIRD_SIZE * 0.4

    fun towerAt(perch: Int): DecoyTower? = towers.firstOrNull { it.perch == perch }
    fun towerOf(petId: String): DecoyTower? = towers.firstOrNull { it.petId == petId }

    /** Lo que cuesta colocar la siguiente mascota. */
    val placeCost: Int get() = DecoyDefenseRules.placeCost(towers.size)

    /** Si se puede colocar ya la mascota [petId] en [perch]: libre, sin colocar aún y con oro. */
    fun canPlace(petId: String, perch: Int): Boolean =
        phase != Phase.Over && perch in map.perches.indices && towerAt(perch) == null && towerOf(petId) == null &&
            team.any { it.petId == petId } && gold >= placeCost

    /** Coloca la mascota [petId] en [perch]; devuelve si se ha podido. */
    fun place(petId: String, perch: Int): Boolean {
        if (!canPlace(petId, perch)) return false
        gold -= placeCost
        val tower = DecoyTower(team.first { it.petId == petId }, perch)
        towers += tower
        downedBy.getOrPut(tower.petId) { 0 }
        return true
    }

    /** Las mejoras de [skill] que la mascota de [tower] ha aprendido (las que se pueden comprar), en el orden del árbol. */
    fun learnedOf(tower: DecoyTower, skill: PetSkillEntity): List<SkillUpgrade> {
        val learned = tower.fighter.upgrades[skill.id].orEmpty()
        return SkillUpgrades.optionsFor(skill).filter { it in learned }
    }

    /** Si ya le toca comprar [upgrade]: aprendida, sin comprar y con la anterior de su rama comprada. */
    fun isNext(tower: DecoyTower, skill: PetSkillEntity, upgrade: SkillUpgrade): Boolean =
        upgrade in learnedOf(tower, skill) && upgrade !in tower.upgradesOf(skill) &&
            SkillUpgrades.canUnlock(skill, tower.upgradesOf(skill), upgrade)

    fun canBuy(tower: DecoyTower, skill: PetSkillEntity, upgrade: SkillUpgrade): Boolean =
        phase != Phase.Over && isNext(tower, skill, upgrade) && gold >= DecoyDefenseRules.upgradePrice(skill, upgrade)

    /** Compra la mejora; devuelve si se ha podido. */
    fun buy(tower: DecoyTower, skill: PetSkillEntity, upgrade: SkillUpgrade): Boolean {
        if (!canBuy(tower, skill, upgrade)) return false
        gold -= DecoyDefenseRules.upgradePrice(skill, upgrade)
        tower.bought[skill.id] = tower.upgradesOf(skill) + upgrade
        return true
    }

    /** Si hay algo que comprar ya: colocar otra mascota o alguna mejora. */
    fun canSpend(): Boolean =
        (towers.size < min(team.size, map.perches.size) && gold >= placeCost) ||
            towers.any { t -> t.skills.any { s -> learnedOf(t, s).any { canBuy(t, s, it) } } }

    // --- Oleadas ----------------------------------------------------------------------------------

    /** El jugador pide empezar (en la preparación) o la siguiente oleada (en la pausa). Hace falta alguna mascota colocada. */
    fun next() {
        if (towers.isEmpty()) return
        when (phase) {
            Phase.Setup -> startWave()
            Phase.Pause -> {
                waveIndex++
                wave = nextWave
                nextWave = waveFor(waveIndex + 1)
                startWave()
            }
            else -> Unit
        }
    }

    /** El jugador lo deja (o sale): se acaba con lo conseguido. */
    fun stop() {
        phase = Phase.Over
        shots.clear()
    }

    private fun startWave() {
        phase = Phase.Fighting
        seen += wave.kinds
        timeLeft = wave.seconds
        wind = if (wave.modifier == DecoyModifier.wind) (if (random.nextBoolean()) 1 else -1) * WIND_FRACTION * height else 0.0
        decoys.clear()
        shots.clear()
        hazards.clear()
        for (t in towers) {
            t.cooldowns.clear()
            t.touchReady.clear()
        }
        // Van entrando por la derecha, repartidos en la primera parte del reloj.
        val order = wave.decoys.shuffled(random)
        val spread = wave.seconds * DecoyDefenseRules.SPAWN_SHARE
        order.forEachIndexed { i, spec ->
            decoys += newDecoy(spec, width + DecoyDefenseRules.BIRD_SIZE * spec.size, height * (0.12 + 0.6 * random.nextDouble())).apply {
                delay = if (order.size <= 1) 0.0 else spread * i / (order.size - 1)
                val angle = PI + (random.nextDouble() * 2 - 1) * 0.5
                vx = cos(angle)
                vy = sin(angle)
            }
        }
    }

    private fun newDecoy(spec: DecoySpec, x: Double, y: Double) = DecoyTarget(spec, x, y).apply {
        clock = random.nextDouble() * SHADOW_CYCLE
        turnIn = DecoyDefenseRules.TURN_MIN + random.nextDouble() * (DecoyDefenseRules.TURN_MAX - DecoyDefenseRules.TURN_MIN)
        nextTrick = random.nextDouble() * ZIGZAG_EVERY
    }

    // --- Bucle ------------------------------------------------------------------------------------

    fun update(dt: Double) {
        time += dt
        effects.forEach { it.age += dt }
        effects.removeAll { it.age >= it.life }
        texts.forEach {
            it.age += dt
            it.y -= 40 * dt
        }
        texts.removeAll { it.age >= TEXT_SECONDS }
        hazards.forEach { it.left -= dt }
        hazards.removeAll { it.left <= 0 }
        for (t in towers) t.castAge += dt
        when (phase) {
            Phase.Fighting -> {
                timeLeft -= dt
                moveDecoys(dt)
                actTowers(dt)
                moveShots(dt)
                decoys.removeAll { !it.alive }
                when {
                    decoys.isEmpty() -> clearWave()
                    timeLeft <= 0 -> startEscape()
                }
            }
            Phase.Escaping -> {
                timeLeft -= dt
                moveDecoys(dt)
                moveShots(dt)
                if (timeLeft <= 0) endEscape()
            }
            else -> Unit
        }
    }

    private fun moveDecoys(dt: Double) {
        val top = height * 0.06
        val bottom = height * map.groundY
        for (d in decoys) {
            d.flash = max(0.0, d.flash - dt)
            d.statusLeft -= dt
            if (d.statusLeft <= 0) d.statusSkill = null
            if (d.delay > 0) {
                d.delay -= dt
                continue
            }
            d.clock += dt
            d.hasteLeft -= dt
            d.slowLeft -= dt
            if (d.slowLeft <= 0) d.slowFactor = 1.0
            val margin = DecoyDefenseRules.BIRD_SIZE * d.size * 0.5
            if (d.escaping) {
                d.x += d.vx * dt
                d.y += d.vy * dt
                continue
            }
            if (d.stunLeft > 0) {
                d.stunLeft -= dt
                continue
            }
            var angle = atan2(d.vy, d.vx)
            d.turnIn -= dt
            if (d.turnIn <= 0) {
                angle += (random.nextDouble() * 2 - 1) * DecoyDefenseRules.TURN_ANGLE
                d.turnIn = DecoyDefenseRules.TURN_MIN + random.nextDouble() * (DecoyDefenseRules.TURN_MAX - DecoyDefenseRules.TURN_MIN)
            }
            if (d.kind == DecoyKind.paper) {
                d.nextTrick -= dt
                if (d.nextTrick <= 0) {
                    angle += (random.nextDouble() * 2 - 1) * ZIGZAG_ANGLE
                    d.nextTrick = ZIGZAG_EVERY
                }
            }
            if (d.kind == DecoyKind.flame) {
                d.nextTrick -= dt
                if (d.nextTrick <= 0) {
                    hazards += DecoyHazard(DecoyHazard.Kind.Ember, d.x, d.y, EMBER_SECONDS)
                    d.nextTrick = EMBER_EVERY
                }
            }
            val speed = DecoyDefenseRules.DECOY_SPEED * d.kind.speed * wave.speed * d.slowFactor *
                (if (d.hasteLeft > 0) HASTE_FACTOR else 1.0)
            d.vx = cos(angle)
            d.vy = sin(angle)
            d.x += d.vx * speed * dt + wind * dt
            d.y += d.vy * speed * dt
            // Entra por la derecha; ya dentro, rebota en los bordes (el de abajo, el suelo).
            if (!d.entered && d.x < width - margin) d.entered = true
            if (d.entered) {
                if (d.x < margin) { d.x = margin; d.vx = abs(d.vx) }
                if (d.x > width - margin) { d.x = width - margin; d.vx = -abs(d.vx) }
            }
            if (d.y < top + margin) { d.y = top + margin; d.vy = abs(d.vy) }
            if (d.y > bottom - margin) { d.y = bottom - margin; d.vy = -abs(d.vy) }
        }
    }

    /** Lo que frenan a [t] las placas de hielo y las brasas que tiene cerca (1: nada). */
    private fun rateOf(t: DecoyTower): Double {
        val x = towerX(t)
        val y = towerY(t)
        val b = DecoyDefenseRules.BIRD_SIZE
        var rate = 1.0
        if (hazards.any { it.kind == DecoyHazard.Kind.Ice && hypot(it.x - x, it.y - y) < b * ICE_RADIUS }) rate *= 1 - ICE_SLOW
        if (hazards.any { it.kind == DecoyHazard.Kind.Ember && hypot(it.x - x, it.y - y) < b * EMBER_RADIUS }) rate *= 1 - EMBER_COOL
        return rate
    }

    /** Recarga de [skill] en [t]: la de su columna (DecoyDefenseRules.cooldownOf), por lo cansada que está y por sus mejoras; null si no puede atacar. */
    fun intervalOf(t: DecoyTower, skill: PetSkillEntity): Double? {
        val stats = t.fighter.stats
        if (stats.maxAttacksPerSecond <= 0.0 || stats.attacksPerSecond <= 0.0) return null
        val ratio = stats.attacksPerSecond / stats.maxAttacksPerSecond
        return DecoyDefenseRules.cooldownOf(skill.range) / ratio * SkillUpgrades.cooldownFactor(skill, t.upgradesOf(skill))
    }

    /** Alcance de [skill] en [t] (unidades de arena). */
    fun rangeOf(t: DecoyTower, skill: PetSkillEntity): Double {
        val attack = DecoyDefenseRules.attackOf(skill.range)
        // El tamaño solo agranda los halos y los conos (en los demás, la partícula y su estallido).
        val size = if (attack == Attack.Pulse || attack == Attack.Cone) SkillUpgrades.sizeFactor(t.upgradesOf(skill)) else 1.0
        return DecoyDefenseRules.rangeOf(skill.range) * DecoyDefenseRules.BIRD_SIZE * size * skill.hitSize
    }

    private fun actTowers(dt: Double) {
        for (t in towers) {
            val rate = rateOf(t)
            val x = towerX(t)
            val y = towerY(t)
            for (skill in t.skills) {
                val interval = intervalOf(t, skill) ?: continue
                val attack = DecoyDefenseRules.attackOf(skill.range)
                val range = rangeOf(t, skill)
                if (attack == Attack.Touch) {
                    // Sobre una copia: al romperse, el nido y el gran señuelo sueltan señuelos nuevos.
                    for (d in decoys.toList()) {
                        if (!d.targetable || hypot(d.x - x, d.y - y) > range + hitRadius(d)) continue
                        if ((t.touchReady[d] ?: 0.0) > time) continue
                        t.touchReady[d] = time + interval / rate
                        hit(t, skill, d)
                    }
                    continue
                }
                val left = (t.cooldowns[skill.id] ?: 0.0) - dt * rate
                if (left > 0) {
                    t.cooldowns[skill.id] = left
                    continue
                }
                val target = targetFor(t, skill, x, y, range)
                if (target == null) {
                    t.cooldowns[skill.id] = 0.0
                    continue
                }
                t.cooldowns[skill.id] = interval
                t.facingRight = target.x >= x
                t.castAge = 0.0
                fire(t, skill, attack, target, x, y, range)
            }
        }
    }

    /** Radio de golpe de [d]. */
    fun hitRadius(d: DecoyTarget): Double = DecoyDefenseRules.BIRD_SIZE * d.size * DecoyDefenseRules.HIT_RADIUS

    /**
     * El señuelo al que apunta [t] con [skill]: el más cercano a su alcance, con preferencia por los que son débiles a
     * su elemento y evitando los que lo resisten.
     */
    private fun targetFor(t: DecoyTower, skill: PetSkillEntity, x: Double, y: Double, range: Double): DecoyTarget? {
        val element = skill.element ?: t.fighter.element
        return decoys.filter { it.targetable && hypot(it.x - x, it.y - y) <= range + hitRadius(it) }
            .minByOrNull { d ->
                val reaction = d.shown.reactionTo(element, skill.range)
                hypot(d.x - x, d.y - y) * when {
                    reaction == DecoyReaction.Weak -> 0.7
                    reaction.resists -> 1.6
                    else -> 1.0
                }
            }
    }

    private fun fire(t: DecoyTower, skill: PetSkillEntity, attack: Attack, target: DecoyTarget, x: Double, y: Double, range: Double) {
        val ups = t.upgradesOf(skill)
        val b = DecoyDefenseRules.BIRD_SIZE
        when (attack) {
            Attack.Shot, Attack.Lob -> {
                val speed = DuelBalance.projectileSpeedOf(skill.range) * skill.speedFactor * SkillUpgrades.speedFactor(ups)
                // Apunta adonde estará (no esquivan, pero vuelan).
                val lead = hypot(target.x - x, target.y - y) / speed
                val tx = target.x + target.vx * currentSpeed(target) * lead
                val ty = target.y + target.vy * currentSpeed(target) * lead
                val angle = atan2(ty - y, tx - x)
                val size = SkillUpgrades.sizeFactor(ups) * skill.hitSize
                shots += if (attack == Attack.Lob) {
                    val radius = (if (skill.range == SkillRange.special) DecoyDefenseRules.SPECIAL_RADIUS else DecoyDefenseRules.AREA_RADIUS) * b * size
                    DecoyShot(t, skill, x, y, cos(angle) * speed * 0.7, sin(angle) * speed * 0.7, range * 2, b * 0.3 * size, lob = true, tx = tx, ty = ty, blastRadius = radius)
                } else {
                    DecoyShot(t, skill, x, y, cos(angle) * speed, sin(angle) * speed, range * 1.3, b * 0.25 * size).apply {
                        bounces = SkillUpgrades.bounces(ups)
                        forks = SkillUpgrades.forks(ups)
                        pierceChance = SkillUpgrades.pierceChance(ups)
                    }
                }
            }
            Attack.Cone -> {
                val angle = atan2(target.y - y, target.x - x)
                val half = DecoyDefenseRules.CONE_ANGLE / 2 * SkillUpgrades.sizeFactor(ups)
                effects += DecoyEffect(DecoyEffect.Kind.Cone, skill, x, y, range, DecoyDefenseRules.CONE_SECONDS, angle)
                for (d in decoys.toList()) {
                    if (!d.targetable) continue
                    val dist = hypot(d.x - x, d.y - y)
                    if (dist > range + hitRadius(d)) continue
                    val diff = abs(angleDiff(atan2(d.y - y, d.x - x), angle))
                    if (diff <= half) hit(t, skill, d)
                }
            }
            Attack.Pulse -> {
                effects += DecoyEffect(DecoyEffect.Kind.Pulse, skill, x, y, range, PULSE_SECONDS)
                for (d in decoys.toList()) if (d.targetable && hypot(d.x - x, d.y - y) <= range + hitRadius(d)) hit(t, skill, d)
            }
            Attack.Touch -> Unit
        }
    }

    private fun currentSpeed(d: DecoyTarget): Double =
        if (d.stunLeft > 0 || d.delay > 0) 0.0
        else DecoyDefenseRules.DECOY_SPEED * d.kind.speed * wave.speed * d.slowFactor * (if (d.hasteLeft > 0) HASTE_FACTOR else 1.0)

    private fun moveShots(dt: Double) {
        val spawned = mutableListOf<DecoyShot>()
        for (s in shots) {
            if (s.dead) continue
            val fromX = s.x
            val fromY = s.y
            val step = hypot(s.vx, s.vy) * dt
            if (s.lob) {
                val left = hypot(s.tx - s.x, s.ty - s.y)
                if (left <= step) {
                    s.x = s.tx
                    s.y = s.ty
                    blast(s)
                    s.dead = true
                    continue
                }
                s.x += s.vx * dt
                s.y += s.vy * dt
                continue
            }
            s.x += s.vx * dt + wind * 0.5 * dt
            s.y += s.vy * dt
            s.travelled += step
            for (d in decoys.toList()) {
                if (!d.targetable || d in s.hit) continue
                if (segmentDistance(d.x, d.y, fromX, fromY, s.x, s.y) > hitRadius(d) + s.radius) continue
                s.hit += d
                hit(s.tower, s.skill, d)
                if (s.forks > 0) {
                    s.forks--
                    for (turn in listOf(-FORK_ANGLE, FORK_ANGLE)) {
                        val a = s.angle + turn
                        val speed = hypot(s.vx, s.vy)
                        spawned += DecoyShot(s.tower, s.skill, s.x, s.y, cos(a) * speed, sin(a) * speed, s.maxTravel * 0.6, s.radius * 0.8).also { it.hit += s.hit }
                    }
                }
                if (random.nextDouble() < s.pierceChance) continue
                if (s.bounces > 0) {
                    val next = decoys.filter { it.targetable && it !in s.hit }.minByOrNull { hypot(it.x - s.x, it.y - s.y) }
                    if (next != null) {
                        s.bounces--
                        val a = atan2(next.y - s.y, next.x - s.x)
                        val speed = hypot(s.vx, s.vy)
                        s.vx = cos(a) * speed
                        s.vy = sin(a) * speed
                        s.travelled = 0.0
                        break
                    }
                }
                s.dead = true
                break
            }
            if (s.travelled > s.maxTravel || s.x < -50 || s.x > width + 50 || s.y < -50 || s.y > height + 50) s.dead = true
        }
        shots += spawned
        shots.removeAll { it.dead }
    }

    /** Lo que cae estalla: golpea a todos los que tiene dentro. */
    private fun blast(s: DecoyShot) {
        effects += DecoyEffect(DecoyEffect.Kind.Blast, s.skill, s.x, s.y, s.blastRadius, BLAST_SECONDS)
        for (d in decoys.toList()) if (d.targetable && hypot(d.x - s.x, d.y - s.y) <= s.blastRadius + hitRadius(d)) hit(s.tower, s.skill, d, impact = false)
    }

    /**
     * Un golpe de [skill] de [t] a [d]: puede fallar (la confianza de la mascota); si el señuelo lo resiste, solo acierta
     * la mitad de las veces; si es débil, quita 2 capas. La mejora de daño da una capa de más a veces.
     */
    private fun hit(t: DecoyTower, skill: PetSkillEntity, d: DecoyTarget, impact: Boolean = true) {
        if (!d.targetable) return
        val element = skill.element ?: t.fighter.element
        onImpact?.invoke(skill, element)
        if (impact) effects += DecoyEffect(DecoyEffect.Kind.Impact, skill, d.x, d.y, DecoyDefenseRules.BIRD_SIZE * d.size, IMPACT_SECONDS)
        if (random.nextDouble() >= t.fighter.stats.hitChance) {
            texts += DecoyText("Falla", MISS_COLOR, d.x, d.y - hitRadius(d))
            return
        }
        val reaction = d.shown.reactionTo(element, skill.range)
        if (reaction.resists && random.nextDouble() >= DecoyRules.RESISTED_HIT_CHANCE) {
            texts += DecoyText("Resiste", RESIST_COLOR, d.x, d.y - hitRadius(d))
            if (reaction == DecoyReaction.Hasted) d.hasteLeft = HASTE_SECONDS
            return
        }
        val ups = t.upgradesOf(skill)
        var layers = DecoyRules.layersFor(reaction)
        if (random.nextDouble() < SkillUpgrades.damageFactor(ups) - 1) layers++
        if (reaction == DecoyReaction.Weak) texts += DecoyText("¡Eficaz!", WEAK_COLOR, d.x, d.y - hitRadius(d))
        if (element == PetElement.light) d.revealed = true
        when (val e = skill.effect) {
            is SlowEffect -> {
                d.slowFactor = min(d.slowFactor, e.speedFactor)
                d.slowLeft = e.seconds * SkillUpgrades.effectFactor(ups)
                d.statusSkill = skill
                d.statusLeft = d.slowLeft
            }
            is ParalyzeEffect -> {
                d.stunLeft = min(DecoyDefenseRules.MAX_STUN, e.seconds * SkillUpgrades.effectFactor(ups))
                d.statusSkill = skill
                d.statusLeft = d.stunLeft
            }
            else -> {
                d.statusSkill = skill
                d.statusLeft = STATUS_SECONDS
            }
        }
        removeLayers(d, layers, t)
    }

    private fun removeLayers(d: DecoyTarget, layers: Int, t: DecoyTower) {
        val before = d.layers
        d.layers = max(0, before - layers)
        val removed = before - d.layers
        gold += removed * DecoyDefenseRules.GOLD_PER_LAYER
        t.hits += removed
        d.flash = 0.15
        // El gran señuelo suelta señuelos de la oleada cada tantas capas que pierde.
        if (d.kind == DecoyKind.boss) {
            val kinds = wave.kinds.filter { it != DecoyKind.boss }.ifEmpty { listOf(DecoyKind.wood) }
            while ((d.maxLayers - d.layers) / DecoyRules.BOSS_DROP_EVERY > d.drops) {
                d.drops++
                repeat(DecoyRules.BOSS_DROP_COUNT) { spawnAt(DecoySpec(kinds[random.nextInt(kinds.size)]), d.x, d.y) }
            }
        }
        if (d.layers > 0) return
        downed++
        t.downed++
        downedBy[t.petId] = (downedBy[t.petId] ?: 0) + 1
        when (d.kind) {
            DecoyKind.nest -> repeat(DecoyRules.NEST_CHICKS) {
                spawnAt(DecoySpec(DecoyKind.wood, size = DecoyRules.NEST_CHICK_SIZE), d.x, d.y)
            }
            DecoyKind.ice -> hazards += DecoyHazard(DecoyHazard.Kind.Ice, d.x, d.y, ICE_SECONDS)
            else -> Unit
        }
    }

    /** Un señuelo nuevo que sale de [x], [y] (los del nido y los del gran señuelo), ya dentro. */
    private fun spawnAt(spec: DecoySpec, x: Double, y: Double) {
        val angle = random.nextDouble() * 2 * PI
        decoys += newDecoy(spec, x, y).apply {
            entered = true
            vx = cos(angle)
            vy = sin(angle)
        }
    }

    /** Derribados todos: superada, con su oro y las vidas que dé. */
    private fun clearWave() {
        wavesCleared++
        lastLost = 0
        lastGained = DecoyRules.livesForClearing(level, wave.modifier)
        lives += lastGained
        gold += DecoyDefenseRules.waveGold(level)
        toPause()
    }

    private fun startEscape() {
        phase = Phase.Escaping
        timeLeft = DecoyRules.ESCAPE_SECONDS
        for (d in decoys) {
            d.escaping = true
            d.delay = 0.0
            val margin = DecoyDefenseRules.BIRD_SIZE * d.size
            d.vx = -(max(0.0, d.x) + margin) / DecoyRules.ESCAPE_SECONDS
            d.vy = 0.0
        }
    }

    /** Se acabó la huida: quitan vidas; con vidas, aguantada. */
    private fun endEscape() {
        lastLost = decoys.filter { it.alive }.sumOf { DecoyRules.escapeCost(it.kind, it.layers) }
        lives = max(0, lives - lastLost)
        decoys.clear()
        shots.clear()
        if (lives <= 0) {
            phase = Phase.Over
            return
        }
        wavesCleared++
        lastGained = DecoyRules.livesForClearing(level, null)
        lives += lastGained
        gold += DecoyDefenseRules.waveGold(level)
        toPause()
    }

    private fun toPause() {
        decoys.clear()
        shots.clear()
        phase = if (daily && wavesCleared >= goal) Phase.Over else Phase.Pause
    }

    companion object {
        /** La sombra: de cada [SHADOW_CYCLE] s, [SHADOW_HIDDEN] escondida. */
        const val SHADOW_CYCLE = 4.0
        const val SHADOW_HIDDEN = 2.0

        /** Placa de hielo: lo que dura, su radio (en lados de pájaro) y lo que frena a las mascotas de dentro. */
        const val ICE_SECONDS = 3.0
        const val ICE_RADIUS = 1.6
        const val ICE_SLOW = 0.4

        /** Brasas: cada cuánto, lo que duran, su radio y lo que retrasan las recargas de las mascotas cercanas. */
        const val EMBER_EVERY = 0.45
        const val EMBER_SECONDS = 2.5
        const val EMBER_RADIUS = 0.8
        const val EMBER_COOL = 0.2

        /** Fuego acelerado por el aire. */
        const val HASTE_FACTOR = 1.6
        const val HASTE_SECONDS = 3.0

        /** Papel: cada cuánto quiebra y cuánto gira como mucho. */
        const val ZIGZAG_EVERY = 0.5
        const val ZIGZAG_ANGLE = 1.1

        /** Fuerza del viento por unidad de alto de la arena. */
        const val WIND_FRACTION = 0.08

        /** Ángulo con que salen las dos mitades de una bifurcación. */
        const val FORK_ANGLE = 0.45

        /** Lo que dura cada cosa que se ve un momento (s). */
        const val IMPACT_SECONDS = 0.4
        const val BLAST_SECONDS = 0.5
        const val PULSE_SECONDS = 0.45
        const val STATUS_SECONDS = 1.2
        const val TEXT_SECONDS = 0.8

        const val WEAK_COLOR = 0xFFFFD54A
        const val RESIST_COLOR = 0xFFB0BEC5
        const val MISS_COLOR = 0xFFE0E0E0

        /** Diferencia entre dos ángulos, entre -π y π. */
        fun angleDiff(a: Double, b: Double): Double {
            var d = a - b
            while (d > PI) d -= 2 * PI
            while (d < -PI) d += 2 * PI
            return d
        }

        /** Distancia de ([px], [py]) al segmento de ([ax], [ay]) a ([bx], [by]). */
        fun segmentDistance(px: Double, py: Double, ax: Double, ay: Double, bx: Double, by: Double): Double {
            val dx = bx - ax
            val dy = by - ay
            val len2 = dx * dx + dy * dy
            if (len2 <= 1e-9) return hypot(px - ax, py - ay)
            val t = (((px - ax) * dx + (py - ay) * dy) / len2).coerceIn(0.0, 1.0)
            return hypot(px - (ax + t * dx), py - (ay + t * dy))
        }
    }
}
