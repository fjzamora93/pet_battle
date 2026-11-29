package com.petbattle.features.combat.presentation.game

import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.shared_features.pet_skills.domain.entities.BurnEffect
import com.petbattle.shared_features.pet_skills.domain.entities.DirectDamageEffect
import com.petbattle.shared_features.pet_skills.domain.entities.KnockbackEffect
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

/** Bando de un pájaro en el duelo. */
enum class DuelSide { Player, Opponent }

/**
 * Un pájaro en vuelo dentro de la arena: posición, velocidad, vida y estados (quemado,
 * ralentizado). [cooldown] son los segundos que le faltan para volver a disparar.
 */
class DuelFlyer(val fighter: DuelFighter, val side: DuelSide, var x: Double, var y: Double) {
    var vx = 0.0
    var vy = 0.0
    var health = fighter.health
    var cooldown = 0.0

    /** Mira a la derecha (para reflejar el dibujo de perfil). */
    var facingRight = side == DuelSide.Player

    /** Segundos que quedan de parpadeo tras un golpe. */
    var flash = 0.0

    /** Quemadura: daño por segundo y segundos que le quedan. */
    var burnDps = 0.0
    var burnLeft = 0.0

    /** Ralentización: factor de velocidad y segundos que le quedan. */
    var slowFactor = 1.0
    var slowLeft = 0.0

    val alive get() = health > 0.0
    val healthFraction get() = (health / DuelBalance.MAX_HEALTH).coerceIn(0.0, 1.0)
    val isBurning get() = burnLeft > 0.0
    val isSlowed get() = slowLeft > 0.0
}

/** Un proyectil en línea recta, disparado por [owner] con [skill]. */
class DuelShot(val owner: DuelSide, val skill: PetSkillEntity, var x: Double, var y: Double, val vx: Double, val vy: Double) {
    var age = 0.0
    val angle get() = atan2(vy, vx)
}

/**
 * Algo que se ve un momento y desaparece: un impacto ([side] = quien disparó) o un número de
 * daño ([side] = quien lo recibe).
 */
class DuelEffect(val kind: Kind, val x: Double, val y: Double, val skill: PetSkillEntity? = null, val side: DuelSide? = null, val text: String = "") {
    enum class Kind { Impact, DamageText }

    var age = 0.0
    val life get() = if (kind == Kind.Impact) IMPACT_LIFE else TEXT_LIFE

    companion object {
        const val IMPACT_LIFE = 0.32
        const val TEXT_LIFE = 0.9
    }
}

/**
 * Simulación del combate 1 contra 1 (sin Compose: se prueba en commonTest). Los dos pájaros
 * vuelan solos y rebotan en los bordes de la arena; en cada rebote su velocidad sube o baja
 * un poco al azar (dentro de DuelBalance.MIN_SPEED..MAX_SPEED). Cada uno dispara su habilidad,
 * en línea recta, hacia donde está el otro **en ese momento**: como el otro sigue volando, puede
 * esquivarla. La confianza decide cuánto se desvía la puntería; el daño de combate, cuánto
 * quita cada golpe; la velocidad de ataque, cada cuánto dispara. Gana el primero que deja al
 * otro sin vida.
 */
class DuelGame(
    player: DuelFighter,
    opponent: DuelFighter,
    private val random: Random = Random.Default,
) {
    var width = DuelBalance.ARENA_HEIGHT * 16 / 9
        private set
    val height = DuelBalance.ARENA_HEIGHT

    val player = DuelFlyer(player, DuelSide.Player, width * 0.25, height * 0.5)
    val opponent = DuelFlyer(opponent, DuelSide.Opponent, width * 0.75, height * 0.5)
    val flyers get() = listOf(player, opponent)

    val shots = mutableListOf<DuelShot>()
    val effects = mutableListOf<DuelEffect>()

    /** Segundos de combate (también para animar). */
    var time = 0.0
        private set

    /** El ganador, en cuanto uno se queda sin vida; mientras tanto, null. */
    var winner: DuelSide? = null
        private set

    val finished get() = winner != null

    init {
        // Salen hacia el centro, en una diagonal al azar, cada uno a su velocidad.
        launch(this.player, towardsRight = true)
        launch(this.opponent, towardsRight = false)
        flyers.forEach { it.cooldown = DuelBalance.FIRST_SHOT_DELAY + random.nextDouble(0.0, 0.6) }
    }

    private fun launch(f: DuelFlyer, towardsRight: Boolean) {
        val tilt = random.nextDouble(0.35, 0.9) * (if (random.nextBoolean()) 1 else -1)
        val angle = if (towardsRight) tilt else PI - tilt
        val speed = random.nextDouble(DuelBalance.MIN_SPEED, DuelBalance.MAX_SPEED)
        f.vx = cos(angle) * speed
        f.vy = sin(angle) * speed
    }

    /** Lado de cada pájaro (unidades); lo fija la pantalla con [resize]. */
    var birdSize = DuelBalance.DEFAULT_BIRD_SIZE
        private set

    private val edgeMargin get() = birdSize * DuelBalance.EDGE_MARGIN_FRACTION
    private val hitRadius get() = birdSize * DuelBalance.HIT_RADIUS_FRACTION

    /**
     * La arena se adapta a la proporción de la pantalla ([aspect] = ancho / alto) y los pájaros
     * miden [birdSize] unidades (ver [birdSizeFor]).
     */
    fun resize(aspect: Double, birdSize: Double = this.birdSize) {
        if (aspect <= 0.0 || !aspect.isFinite() || birdSize <= 0.0) return
        this.birdSize = birdSize
        val newWidth = height * aspect
        if (newWidth != width) {
            // Recoloca a los pájaros en la misma fracción del ancho.
            flyers.forEach { it.x = it.x / width * newWidth }
            width = newWidth
        }
        flyers.forEach { clampInside(it) }
    }

    fun update(dt: Double) {
        if (dt <= 0.0) return
        time += dt
        effects.forEach { it.age += dt }
        effects.removeAll { it.age >= it.life }
        if (finished) return

        for (f in flyers) {
            fly(f, dt)
            tickStatus(f, dt)
        }
        for (f in flyers) {
            f.cooldown -= dt
            if (f.cooldown <= 0.0) {
                val interval = f.fighter.stats.fireInterval
                if (interval == null) {
                    f.cooldown = Double.MAX_VALUE // agotado: no dispara
                } else {
                    fire(f, other(f))
                    f.cooldown = interval * DuelBalance.FIRE_INTERVAL_SCALE
                }
            }
        }
        moveShots(dt)
        checkWinner()
    }

    companion object {
        /**
         * Lado del pájaro (unidades) para una pantalla de [pixelsPerUnit] píxeles por unidad: el
         * de su hoja a escala 1:1 ([framePixels] px), que es lo más grande que se ve nítido, sin
         * pasar de DuelBalance.MAX_BIRD_SIZE.
         */
        fun birdSizeFor(pixelsPerUnit: Double, framePixels: Int): Double =
            if (pixelsPerUnit <= 0.0) DuelBalance.DEFAULT_BIRD_SIZE
            else min(DuelBalance.MAX_BIRD_SIZE, framePixels / pixelsPerUnit)
    }

    fun other(f: DuelFlyer) = if (f.side == DuelSide.Player) opponent else player

    /** Avanza en línea recta; al tocar un borde rebota y cambia un poco de velocidad. */
    private fun fly(f: DuelFlyer, dt: Double) {
        val factor = if (f.isSlowed) f.slowFactor else 1.0
        f.x += f.vx * factor * dt
        f.y += f.vy * factor * dt
        val m = edgeMargin
        var bounced = false
        if (f.x < m && f.vx < 0 || f.x > width - m && f.vx > 0) {
            f.vx = -f.vx
            bounced = true
        }
        if (f.y < m && f.vy < 0 || f.y > height - m && f.vy > 0) {
            f.vy = -f.vy
            bounced = true
        }
        clampInside(f)
        if (bounced) bounce(f)
        if (abs(f.vx) > 1e-6) f.facingRight = f.vx > 0
    }

    /**
     * Tras rebotar: nueva velocidad (la de antes por un factor al azar, dentro del rango) y un
     * pequeño desvío de dirección, sin quedarse casi en horizontal o en vertical (no se atasca
     * rebotando entre dos bordes opuestos).
     */
    private fun bounce(f: DuelFlyer) {
        val speed = (hypot(f.vx, f.vy) *
            random.nextDouble(DuelBalance.BOUNCE_SPEED_MIN_FACTOR, DuelBalance.BOUNCE_SPEED_MAX_FACTOR))
            .coerceIn(DuelBalance.MIN_SPEED, DuelBalance.MAX_SPEED)
        var angle = atan2(f.vy, f.vx) + random.nextDouble(-DuelBalance.BOUNCE_ANGLE_JITTER, DuelBalance.BOUNCE_ANGLE_JITTER)
        angle = keepDiagonal(angle)
        f.vx = cos(angle) * speed
        f.vy = sin(angle) * speed
    }

    /** Mantiene el ángulo a más de ~15° de los ejes, en el mismo cuadrante. */
    private fun keepDiagonal(angle: Double): Double {
        val minTilt = PI / 12
        val c = cos(angle)
        val s = sin(angle)
        val horizontal = atan2(abs(s), abs(c)).coerceIn(minTilt, PI / 2 - minTilt)
        return atan2(sin(horizontal) * (if (s < 0) -1 else 1), cos(horizontal) * (if (c < 0) -1 else 1))
    }

    private fun clampInside(f: DuelFlyer) {
        val m = edgeMargin
        f.x = f.x.coerceIn(m, max(m, width - m))
        f.y = f.y.coerceIn(m, max(m, height - m))
    }

    private fun tickStatus(f: DuelFlyer, dt: Double) {
        f.flash = max(0.0, f.flash - dt)
        if (f.isSlowed) f.slowLeft = max(0.0, f.slowLeft - dt)
        if (f.isBurning) {
            val step = min(dt, f.burnLeft)
            f.health -= f.burnDps * step
            f.burnLeft -= step
        }
    }

    /**
     * Dispara a la posición actual de [target]; la puntería se desvía al azar tanto más cuanto
     * menos confianza tiene.
     */
    private fun fire(f: DuelFlyer, target: DuelFlyer) {
        val error = DuelBalance.MAX_AIM_ERROR * (1 - f.fighter.stats.hitChance)
        val angle = atan2(target.y - f.y, target.x - f.x) + random.nextDouble(-1.0, 1.0) * error
        shots += DuelShot(
            f.side, f.fighter.skill, f.x, f.y,
            cos(angle) * DuelBalance.PROJECTILE_SPEED, sin(angle) * DuelBalance.PROJECTILE_SPEED,
        )
    }

    private fun moveShots(dt: Double) {
        val it = shots.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.age += dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            val target = if (s.owner == DuelSide.Player) opponent else player
            if (hypot(target.x - s.x, target.y - s.y) <= hitRadius) {
                hit(target, s)
                it.remove()
            } else if (s.x < -birdSize || s.x > width + birdSize ||
                s.y < -birdSize || s.y > height + birdSize
            ) {
                it.remove() // se perdió: lo esquivó
            }
        }
    }

    /** Daño de un golpe de [attacker]: el de un golpe a tope escalado por su daño actual. */
    fun hitDamage(attacker: DuelFighter): Double {
        val stats = attacker.stats
        val fraction = if (stats.maxDamage <= 0.0) 1.0 else (stats.damage / stats.maxDamage).coerceIn(0.0, 1.0)
        return DuelBalance.HIT_DAMAGE * fraction
    }

    /** Aplica el golpe de [shot] a [target] según el efecto de la habilidad. */
    private fun hit(target: DuelFlyer, shot: DuelShot) {
        val attacker = other(target).fighter
        val damage = hitDamage(attacker)
        target.flash = DuelBalance.HURT_FLASH
        effects += DuelEffect(DuelEffect.Kind.Impact, target.x, target.y, skill = shot.skill, side = shot.owner)
        when (val effect = shot.skill.effect) {
            DirectDamageEffect -> target.health -= damage
            is BurnEffect -> {
                // Sin daño instantáneo: todo se reparte en la quemadura (se renueva al volver a quemar).
                target.burnDps = damage * effect.damageMultiplier / effect.seconds
                target.burnLeft = effect.seconds
            }
            is SlowEffect -> {
                target.health -= damage
                target.slowFactor = effect.speedFactor
                target.slowLeft = effect.seconds
            }
            is KnockbackEffect -> {
                target.health -= damage
                // Lo empuja en la dirección del proyectil.
                val len = hypot(shot.vx, shot.vy).takeIf { it > 0 } ?: 1.0
                val push = effect.distance * DuelBalance.KNOCKBACK_SCALE
                target.x += shot.vx / len * push
                target.y += shot.vy / len * push
                clampInside(target)
            }
        }
        val shown = if (shot.skill.effect is BurnEffect) damage * (shot.skill.effect as BurnEffect).damageMultiplier else damage
        effects += DuelEffect(
            DuelEffect.Kind.DamageText, target.x, target.y - birdSize * 0.45,
            side = target.side, text = "-${shown.toInt().coerceAtLeast(1)}",
        )
    }

    /**
     * Si alguno se ha quedado sin vida, el otro gana. Si caen los dos a la vez, gana el que
     * menos por debajo de cero ha quedado (y, si empatan, tu mascota).
     */
    private fun checkWinner() {
        val p = player.alive
        val o = opponent.alive
        winner = when {
            p && o -> null
            p -> DuelSide.Player
            o -> DuelSide.Opponent
            else -> if (player.health >= opponent.health) DuelSide.Player else DuelSide.Opponent
        }
        if (winner != null) {
            shots.clear()
            flyers.forEach { it.health = max(0.0, it.health) }
        }
    }
}
