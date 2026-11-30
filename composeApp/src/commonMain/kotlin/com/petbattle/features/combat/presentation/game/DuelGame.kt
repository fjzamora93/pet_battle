package com.petbattle.features.combat.presentation.game

import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.shared_features.pet_skills.domain.entities.AttackSpeedLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.DarkCloneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DrainAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.JudgmentZoneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SacredAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShadowZoneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BurnEffect
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DirectDamageEffect
import com.petbattle.shared_features.pet_skills.domain.entities.FrostTouchSkill
import com.petbattle.shared_features.pet_skills.domain.entities.KnockbackEffect
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_skills.domain.entities.SkillEffectEntity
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
 * ralentizado, paralizado). [cooldown] son los segundos que le faltan para volver a disparar.
 */
class DuelFlyer(val fighter: DuelFighter, val side: DuelSide, var x: Double, var y: Double) {
    var vx = 0.0
    var vy = 0.0
    var health = fighter.health
    var cooldown = 0.0

    /** Mira a la derecha (para reflejar el dibujo de perfil). */
    var facingRight = side == DuelSide.Player

    /** Cuántos ataques lleva: decide cuál de sus habilidades usa el siguiente (por turnos). */
    var attackIndex = 0

    /** Segundos que quedan de parpadeo tras un golpe. */
    var flash = 0.0

    /** Quemadura: daño por segundo y segundos que le quedan. */
    var burnDps = 0.0
    var burnLeft = 0.0

    /** Ralentización: factor de velocidad y segundos que le quedan. */
    var slowFactor = 1.0
    var slowLeft = 0.0

    /** Parálisis (congelado o electrocutado): mientras dura no se mueve ni ataca. */
    var paralyzedLeft = 0.0
    var paralysis: DuelParalysis? = null

    /** Toques helados recibidos: cada uno alarga la siguiente congelación. */
    var frostStacks = 0

    /** Su lluvia de meteoros: segundos que le quedan y hasta el próximo meteorito. */
    var meteorRainLeft = 0.0
    var meteorIn = 0.0

    val alive get() = health > 0.0
    val healthFraction get() = (health / DuelBalance.MAX_HEALTH).coerceIn(0.0, 1.0)
    val isBurning get() = burnLeft > 0.0
    val isSlowed get() = slowLeft > 0.0
    val isParalyzed get() = paralyzedLeft > 0.0
    val isRaining get() = meteorRainLeft > 0.0

    /** Confianza actual (0..máxima): la de sus stats, menos lo que le quite la oscuridad. */
    var confidence = fighter.stats.confidence

    /** Daño extra para siempre (fracción) ganado con confianza robada que no le cabía. */
    var bonusDamage = 0.0

    /** Velocidad de ataque como fracción de la de sus stats (la luz la baja o la roba). */
    var attackSpeedFactor = 1.0

    /** Segundos que aún se ve la capa de oscuridad / de luz tras perder confianza / velocidad. */
    var darkMark = 0.0
    var lightMark = 0.0

    /** Segundos hasta que su halo (Drenar, Aura sagrada) puede volver a golpear. */
    var auraCooldown = 0.0

    /** Su prisma: segundos que le quedan y proyectiles que aún puede devolver. */
    var prismLeft = 0.0
    var prismCharges = 0

    /** Probabilidad de acertar: su confianza actual sobre la máxima. */
    val hitChance get() = (confidence / fighter.stats.maxConfidence).coerceIn(0.0, 1.0)
    val hasPrism get() = prismLeft > 0.0 && prismCharges > 0
    val isDarkened get() = darkMark > 0.0
    val isDazzled get() = lightMark > 0.0

    /** La mayor fracción de velocidad de ataque que puede tener: la de sus stats a tope. */
    val maxAttackSpeedFactor: Double
        get() = fighter.stats.let { if (it.attacksPerSecond <= 0.0) 1.0 else max(1.0, it.maxAttacksPerSecond / it.attacksPerSecond) }

    /** Segundos entre ataques en el duelo (null si está agotado). */
    val attackInterval: Double?
        get() = fighter.stats.fireInterval?.let { it * DuelBalance.FIRE_INTERVAL_SCALE / attackSpeedFactor }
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

    // Lo que dejan en la arena las habilidades especiales.
    val purgatories = mutableListOf<DuelPurgatory>()
    val iceBolts = mutableListOf<DuelIceBolt>()
    val meteors = mutableListOf<DuelMeteor>()
    val chainBolts = mutableListOf<DuelChainBolt>()
    val chainLines = mutableListOf<DuelChainLine>()
    val zones = mutableListOf<DuelZone>()
    val clones = mutableListOf<DuelClone>()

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

    init {
        // El toque helado empieza con todos sus virotes girando. Va aquí, después de [birdSize]:
        // un bloque init anterior los colocaría con el tamaño aún sin inicializar (0).
        for (f in flyers) for (skill in f.fighter.skills) {
            val frost = skill.special as? FrostTouchSkill ?: continue
            repeat(frost.bolts) { addIceBolt(f, frost, skill) }
        }
    }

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
            if (!f.isParalyzed) fly(f, dt)
            tickStatus(f, dt)
        }
        for (f in flyers) {
            if (f.isParalyzed) continue // paralizado: tampoco ataca
            f.cooldown -= dt
            if (f.cooldown <= 0.0) {
                val interval = f.attackInterval
                if (interval == null) {
                    f.cooldown = Double.MAX_VALUE // agotado: no dispara
                } else {
                    attack(f, other(f))
                    f.cooldown = interval
                }
            }
        }
        moveShots(dt)
        updatePurgatories(dt)
        updateIceBolts(dt)
        updateMeteors(dt)
        updateChains(dt)
        updateAuras(dt)
        updateZones(dt)
        updateClones(dt)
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

    fun flyer(side: DuelSide) = if (side == DuelSide.Player) player else opponent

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
        f.darkMark = max(0.0, f.darkMark - dt)
        f.lightMark = max(0.0, f.lightMark - dt)
        f.auraCooldown = max(0.0, f.auraCooldown - dt)
        if (f.prismLeft > 0.0) {
            f.prismLeft = max(0.0, f.prismLeft - dt)
            if (f.prismLeft <= 0.0) f.prismCharges = 0
        }
        if (f.isParalyzed) {
            f.paralyzedLeft = max(0.0, f.paralyzedLeft - dt)
            if (!f.isParalyzed) f.paralysis = null
        }
        if (f.isSlowed) f.slowLeft = max(0.0, f.slowLeft - dt)
        if (f.isBurning) {
            val step = min(dt, f.burnLeft)
            f.health -= f.burnDps * step
            f.burnLeft -= step
        }
    }

    /**
     * Un ataque de [f] con la siguiente de sus habilidades (por turnos): un disparo normal o, si
     * tiene lógica propia, lo que haga la suya (ver docs/reglas-de-combate.md, sección 0).
     */
    private fun attack(f: DuelFlyer, target: DuelFlyer) {
        val skills = f.fighter.skills
        val skill = skills[f.attackIndex % skills.size]
        f.attackIndex++
        when (val special = skill.special) {
            null -> fire(f, target, skill)
            // Solo un purgatorio a la vez: mientras dure, el ataque no hace nada.
            is PurgatorySkill -> if (purgatories.none { it.owner == f.side }) {
                val angle = aimAngle(f, target)
                purgatories += DuelPurgatory(f.side, skill, f.x, f.y, cos(angle), sin(angle), special.seconds)
            }
            // Repone un virote gastado.
            is FrostTouchSkill -> if (iceBolts.count { it.owner == f.side && it.skill == skill } < special.bolts) addIceBolt(f, special, skill)
            // La activa si no lo está ya; el primer meteorito cae enseguida.
            is MeteorShowerSkill -> if (!f.isRaining) {
                f.meteorRainLeft = special.seconds
                f.meteorIn = 0.0
            }
            // El halo es su ataque: no dispara.
            is DrainAuraSkill, is SacredAuraSkill -> Unit
            // Cubre la zona donde está el rival ahora.
            is ShadowZoneSkill -> zones += DuelZone(f.side, skill, target.x, target.y, special.seconds)
            is JudgmentZoneSkill -> zones += DuelZone(f.side, skill, target.x, target.y, special.seconds)
            // Solo una copia a la vez: mientras dure, el ataque no hace nada.
            is DarkCloneSkill -> if (clones.none { it.owner == f.side }) {
                val angle = aimAngle(f, target)
                clones += DuelClone(f.side, skill, f.x, f.y, cos(angle), sin(angle), special.seconds)
            }
            // Sin prisma, lo levanta; con él en pie, dispara normal (con el efecto de la luz).
            is PrismSkill -> if (!f.hasPrism) {
                f.prismLeft = special.seconds
                f.prismCharges = special.reflections
            } else {
                fire(f, target, skill)
            }
            is ChainLightningSkill -> {
                val angle = aimAngle(f, target)
                chainBolts += DuelChainBolt(
                    f.side, skill, f.x, f.y,
                    cos(angle) * DuelBalance.PROJECTILE_SPEED, sin(angle) * DuelBalance.PROJECTILE_SPEED,
                    special.bounces,
                )
            }
        }
    }

    /** Hacia dónde apunta [f]: a [target], desviado al azar tanto más cuanto menos confianza tiene. */
    private fun aimAngle(f: DuelFlyer, target: DuelFlyer): Double {
        val error = DuelBalance.MAX_AIM_ERROR * (1 - f.hitChance)
        return atan2(target.y - f.y, target.x - f.x) + random.nextDouble(-1.0, 1.0) * error
    }

    /**
     * Dispara a la posición actual de [target]; la puntería se desvía al azar tanto más cuanto
     * menos confianza tiene.
     */
    private fun fire(f: DuelFlyer, target: DuelFlyer, skill: PetSkillEntity) {
        val angle = aimAngle(f, target)
        shots += DuelShot(
            f.side, skill, f.x, f.y,
            cos(angle) * DuelBalance.PROJECTILE_SPEED, sin(angle) * DuelBalance.PROJECTILE_SPEED,
        )
    }

    private fun moveShots(dt: Double) {
        val reflected = mutableListOf<DuelShot>()
        val it = shots.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.age += dt
            s.x += s.vx * dt
            s.y += s.vy * dt
            val target = if (s.owner == DuelSide.Player) opponent else player
            val distance = hypot(target.x - s.x, target.y - s.y)
            if (target.hasPrism && distance <= birdSize * DuelBalance.PRISM_RADIUS_FRACTION) {
                // El prisma lo devuelve hacia quien lo disparó, como si fuera suyo.
                val shooter = flyer(s.owner)
                val angle = atan2(shooter.y - s.y, shooter.x - s.x)
                reflected += DuelShot(
                    target.side, s.skill, s.x, s.y,
                    cos(angle) * DuelBalance.PROJECTILE_SPEED, sin(angle) * DuelBalance.PROJECTILE_SPEED,
                )
                val prism = target.fighter.skills.firstOrNull { it.special is PrismSkill } ?: s.skill
                effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = prism, side = target.side)
                target.prismCharges--
                if (target.prismCharges <= 0) target.prismLeft = 0.0
                it.remove()
            } else if (distance <= hitRadius) {
                strike(target, s.owner, s.skill, s.vx, s.vy)
                it.remove()
            } else if (s.x < -birdSize || s.x > width + birdSize ||
                s.y < -birdSize || s.y > height + birdSize
            ) {
                it.remove() // se perdió: lo esquivó
            }
        }
        shots += reflected
    }

    /** Daño de un golpe de [attacker]: el de un golpe a tope escalado por su daño actual. */
    fun hitDamage(attacker: DuelFighter): Double {
        val stats = attacker.stats
        val fraction = if (stats.maxDamage <= 0.0) 1.0 else (stats.damage / stats.maxDamage).coerceIn(0.0, 1.0)
        return DuelBalance.HIT_DAMAGE * fraction
    }

    /**
     * Un golpe de [skill] (de [by]) a [target]: el daño de un golpe × [damageFactor] con
     * [effect] (por defecto, el de la habilidad). ([dirX], [dirY]) es hacia dónde iba, para el
     * empujón del aire.
     */
    private fun strike(
        target: DuelFlyer,
        by: DuelSide,
        skill: PetSkillEntity,
        dirX: Double,
        dirY: Double,
        damageFactor: Double = 1.0,
        effect: SkillEffectEntity = skill.effect,
        showImpact: Boolean = true,
    ) {
        val damage = hitDamage(flyer(by).fighter) * (1 + flyer(by).bonusDamage) * damageFactor
        target.flash = DuelBalance.HURT_FLASH
        if (showImpact) effects += DuelEffect(DuelEffect.Kind.Impact, target.x, target.y, skill = skill, side = by)
        when (effect) {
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
                val len = hypot(dirX, dirY).takeIf { it > 0 } ?: 1.0
                val push = effect.distance * DuelBalance.KNOCKBACK_SCALE
                target.x += dirX / len * push
                target.y += dirY / len * push
                clampInside(target)
            }
            is ConfidenceLossEffect -> {
                target.health -= damage
                loseConfidence(target, effect.points)
            }
            is AttackSpeedLossEffect -> {
                target.health -= damage
                loseAttackSpeed(target, effect.fraction)
            }
        }
        val shown = if (effect is BurnEffect) damage * effect.damageMultiplier else damage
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
            purgatories.clear()
            iceBolts.clear()
            meteors.clear()
            chainBolts.clear()
            chainLines.clear()
            zones.clear()
            clones.clear()
            flyers.forEach {
                it.prismLeft = 0.0
                it.prismCharges = 0
                it.health = max(0.0, it.health)
                it.meteorRainLeft = 0.0
            }
        }
    }

    // --- Habilidades especiales --------------------------------------------------------------

    private fun paralyze(target: DuelFlyer, seconds: Double, kind: DuelParalysis) {
        target.paralyzedLeft = max(target.paralyzedLeft, seconds)
        target.paralysis = kind
    }

    /** Purgatorio: rebota por los bordes a una fracción de la velocidad de su dueño y quema al tocar. */
    private fun updatePurgatories(dt: Double) {
        val radius = birdSize * DuelBalance.PURGATORY_RADIUS_FRACTION
        val it = purgatories.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.age += dt
            p.hitCooldown = max(0.0, p.hitCooldown - dt)
            if (p.done) {
                it.remove()
                continue
            }
            val owner = flyer(p.owner)
            val rules = p.skill.special as PurgatorySkill
            val speed = hypot(owner.vx, owner.vy) * rules.speedFactor
            p.x += p.dirX * speed * dt
            p.y += p.dirY * speed * dt
            if (p.x < radius && p.dirX < 0 || p.x > width - radius && p.dirX > 0) p.dirX = -p.dirX
            if (p.y < radius && p.dirY < 0 || p.y > height - radius && p.dirY > 0) p.dirY = -p.dirY
            p.x = p.x.coerceIn(radius, max(radius, width - radius))
            p.y = p.y.coerceIn(radius, max(radius, height - radius))
            val target = other(owner)
            if (p.hitCooldown <= 0.0 && hypot(target.x - p.x, target.y - p.y) <= hitRadius + radius) {
                strike(target, p.owner, p.skill, p.dirX, p.dirY, damageFactor = DuelBalance.PURGATORY_DAMAGE_FACTOR)
                p.hitCooldown = rules.hitCooldown
            }
        }
    }

    /** Añade un virote del toque helado, repartido entre los que ya giran. */
    private fun addIceBolt(f: DuelFlyer, rules: FrostTouchSkill, skill: PetSkillEntity) {
        val mine = iceBolts.filter { it.owner == f.side && it.skill == skill }
        val angle = mine.firstOrNull()?.let { it.angle + 2 * PI * mine.size / rules.bolts } ?: random.nextDouble(0.0, 2 * PI)
        iceBolts += DuelIceBolt(f.side, skill, angle).also { placeIceBolt(it) }
    }

    private fun placeIceBolt(b: DuelIceBolt) {
        val owner = flyer(b.owner)
        val orbit = birdSize * DuelBalance.ICE_BOLT_ORBIT_FRACTION
        b.x = owner.x + cos(b.angle) * orbit
        b.y = owner.y + sin(b.angle) * orbit
    }

    /**
     * Toque helado: los virotes giran alrededor de su dueño; el que toca al rival le hace daño y
     * lo congela (más tiempo cuantos más toques lleve acumulados) y se gasta.
     */
    private fun updateIceBolts(dt: Double) {
        val reach = hitRadius + birdSize * DuelBalance.ICE_BOLT_RADIUS_FRACTION
        val it = iceBolts.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.angle += DuelBalance.ICE_BOLT_ANGULAR_SPEED * dt
            placeIceBolt(b)
            val target = other(flyer(b.owner))
            if (hypot(target.x - b.x, target.y - b.y) > reach) continue
            val rules = b.skill.special as FrostTouchSkill
            strike(
                target, b.owner, b.skill, -sin(b.angle), cos(b.angle),
                damageFactor = DuelBalance.ICE_BOLT_DAMAGE_FACTOR, effect = DirectDamageEffect,
            )
            val seconds = min(rules.maxFreezeSeconds, rules.freezeSeconds + rules.freezePerStack * target.frostStacks)
            target.frostStacks++
            paralyze(target, seconds, DuelParalysis.Frozen)
            it.remove()
        }
    }

    /**
     * Lluvia de meteoros: mientras está activa, cada pájaro que la tiene suelta meteoritos en
     * puntos al azar; cada uno cae en DuelBalance.METEOR_FALL_SECONDS y daña al rival si cae
     * cerca de él.
     */
    private fun updateMeteors(dt: Double) {
        for (f in flyers) {
            if (!f.isRaining) continue
            val skill = f.fighter.skills.firstOrNull { it.special is MeteorShowerSkill }
            val rules = skill?.special as? MeteorShowerSkill
            val interval = f.attackInterval
            if (skill == null || rules == null || interval == null) {
                f.meteorRainLeft = 0.0
                continue
            }
            val every = interval / rules.rateMultiplier
            f.meteorRainLeft = max(0.0, f.meteorRainLeft - dt)
            f.meteorIn -= dt
            while (f.meteorIn <= 0.0 && every > 0.0) {
                val m = edgeMargin
                meteors += DuelMeteor(
                    f.side, skill,
                    random.nextDouble(m, max(m + 1, width - m)), random.nextDouble(m, max(m + 1, height - m)),
                )
                f.meteorIn += every
            }
        }
        val blast = birdSize * DuelBalance.METEOR_BLAST_FRACTION
        val it = meteors.iterator()
        while (it.hasNext()) {
            val m = it.next()
            m.age += dt
            if (m.age < DuelBalance.METEOR_FALL_SECONDS) continue
            effects += DuelEffect(DuelEffect.Kind.Impact, m.x, m.y, skill = m.skill, side = m.owner)
            val target = other(flyer(m.owner))
            if (hypot(target.x - m.x, target.y - m.y) <= blast) {
                strike(
                    target, m.owner, m.skill, target.x - m.x, target.y - m.y,
                    damageFactor = DuelBalance.METEOR_DAMAGE_FACTOR, effect = DirectDamageEffect, showImpact = false,
                )
            }
            it.remove()
        }
    }

    /**
     * Relámpago en cadena: el proyectil rebota en los bordes de la pantalla hasta agotar sus
     * rebotes; en cada uno deja un nodo y un rayo hasta el nodo anterior. El proyectil y cada
     * rayo golpean al rival una vez: daño y una parálisis breve.
     */
    private fun updateChains(dt: Double) {
        val it = chainBolts.iterator()
        while (it.hasNext()) {
            val c = it.next()
            c.age += dt
            c.x += c.vx * dt
            c.y += c.vy * dt
            val rules = c.skill.special as ChainLightningSkill
            if (c.bouncesLeft > 0) {
                var bounced = false
                if (c.x < 0 && c.vx < 0 || c.x > width && c.vx > 0) {
                    c.vx = -c.vx
                    bounced = true
                }
                if (c.y < 0 && c.vy < 0 || c.y > height && c.vy > 0) {
                    c.vy = -c.vy
                    bounced = true
                }
                if (bounced) {
                    c.x = c.x.coerceIn(0.0, width)
                    c.y = c.y.coerceIn(0.0, height)
                    c.bouncesLeft--
                    chainLines += DuelChainLine(c.owner, c.skill, c.nodeX, c.nodeY, c.x, c.y, rules.lineSeconds)
                    effects += DuelEffect(DuelEffect.Kind.Impact, c.x, c.y, skill = c.skill, side = c.owner)
                    c.nodeX = c.x
                    c.nodeY = c.y
                }
            } else if (c.x < -birdSize || c.x > width + birdSize || c.y < -birdSize || c.y > height + birdSize) {
                it.remove() // sin rebotes: se pierde por el borde
                continue
            }
            val target = other(flyer(c.owner))
            if (!c.hasHit && hypot(target.x - c.x, target.y - c.y) <= hitRadius) {
                c.hasHit = true
                strike(target, c.owner, c.skill, c.vx, c.vy, damageFactor = DuelBalance.CHAIN_BOLT_DAMAGE_FACTOR, effect = DirectDamageEffect)
                paralyze(target, rules.stunSeconds, DuelParalysis.Shocked)
            }
        }
        val lines = chainLines.iterator()
        while (lines.hasNext()) {
            val l = lines.next()
            l.age += dt
            if (l.age >= l.life) {
                lines.remove()
                continue
            }
            val target = other(flyer(l.owner))
            if (!l.hasHit && distanceToSegment(target.x, target.y, l.x1, l.y1, l.x2, l.y2) <= hitRadius) {
                l.hasHit = true
                val rules = l.skill.special as ChainLightningSkill
                strike(
                    target, l.owner, l.skill, l.x2 - l.x1, l.y2 - l.y1,
                    damageFactor = DuelBalance.CHAIN_LINE_DAMAGE_FACTOR, effect = DirectDamageEffect,
                )
                paralyze(target, rules.stunSeconds, DuelParalysis.Shocked)
            }
        }
    }

    // --- Oscuridad y luz ----------------------------------------------------------------------

    /** Le quita a [target] hasta [points] de confianza para siempre; devuelve lo que perdió. */
    private fun loseConfidence(target: DuelFlyer, points: Double): Double {
        val lost = min(points, target.confidence)
        target.confidence -= lost
        if (lost > 0.0) target.darkMark = DuelBalance.STATUS_MARK_SECONDS
        return lost
    }

    /** Le quita a [target] hasta [fraction] de velocidad de ataque para siempre; devuelve lo que perdió. */
    private fun loseAttackSpeed(target: DuelFlyer, fraction: Double): Double {
        val lost = min(fraction, max(0.0, target.attackSpeedFactor - DuelBalance.MIN_ATTACK_SPEED_FACTOR))
        target.attackSpeedFactor -= lost
        if (lost > 0.0) target.lightMark = DuelBalance.STATUS_MARK_SECONDS
        return lost
    }

    /**
     * [thief] le roba [points] de confianza a [target]: lo que le cabe (hasta su máxima) lo
     * suma a la suya y el resto lo convierte en daño extra para siempre.
     */
    private fun stealConfidence(thief: DuelFlyer, target: DuelFlyer, points: Double, damagePerExtraPoint: Double) {
        val stolen = loseConfidence(target, points)
        val kept = min(stolen, max(0.0, thief.fighter.stats.maxConfidence - thief.confidence))
        thief.confidence += kept
        thief.bonusDamage += (stolen - kept) * damagePerExtraPoint
    }

    /**
     * [thief] le roba [fraction] de velocidad de ataque a [target]: lo que le cabe (hasta su
     * máxima) lo suma a la suya y el resto le cura ([healPerExtraPercent] de vida por cada 1 %),
     * sin pasar de la vida con la que empezó.
     */
    private fun stealAttackSpeed(thief: DuelFlyer, target: DuelFlyer, fraction: Double, healPerExtraPercent: Double) {
        val stolen = loseAttackSpeed(target, fraction)
        val kept = min(stolen, max(0.0, thief.maxAttackSpeedFactor - thief.attackSpeedFactor))
        thief.attackSpeedFactor += kept
        val heal = (stolen - kept) * 100 * healPerExtraPercent
        thief.health = min(max(thief.health, thief.fighter.health), thief.health + heal)
    }

    /**
     * Drenar y Aura sagrada: el halo golpea al rival que lo toca (como mucho una vez por
     * intervalo de ataque) y le roba confianza o velocidad de ataque.
     */
    private fun updateAuras(dt: Double) {
        val reach = birdSize * DuelBalance.AURA_RADIUS_FRACTION + hitRadius
        for (f in flyers) {
            val skill = f.fighter.skills.firstOrNull { it.special is DrainAuraSkill || it.special is SacredAuraSkill } ?: continue
            val special = skill.special
            val target = other(f)
            if (f.auraCooldown > 0.0 || hypot(target.x - f.x, target.y - f.y) > reach) continue
            f.auraCooldown = f.attackInterval ?: Double.MAX_VALUE
            strike(
                target, f.side, skill, target.x - f.x, target.y - f.y,
                damageFactor = DuelBalance.AURA_DAMAGE_FACTOR, effect = DirectDamageEffect,
            )
            when (special) {
                is DrainAuraSkill -> stealConfidence(f, target, special.confidenceSteal, special.damagePerExtraPoint)
                is SacredAuraSkill -> stealAttackSpeed(f, target, special.attackSpeedSteal, special.healPerExtraPercent)
                else -> Unit
            }
        }
    }

    /**
     * Tinieblas y Juicio: mientras el rival está dentro de la zona pierde confianza o velocidad
     * de ataque (por segundo) y un poco de vida.
     */
    private fun updateZones(dt: Double) {
        val radius = birdSize * DuelBalance.ZONE_RADIUS_FRACTION
        val it = zones.iterator()
        while (it.hasNext()) {
            val z = it.next()
            z.age += dt
            if (z.done) {
                it.remove()
                continue
            }
            val target = other(flyer(z.owner))
            if (hypot(target.x - z.x, target.y - z.y) > radius) continue
            target.health -= hitDamage(flyer(z.owner).fighter) * (1 + flyer(z.owner).bonusDamage) * DuelBalance.ZONE_DAMAGE_PER_SECOND * dt
            when (val special = z.skill.special) {
                is ShadowZoneSkill -> loseConfidence(target, special.confidencePerSecond * dt)
                is JudgmentZoneSkill -> loseAttackSpeed(target, special.attackSpeedPerSecond * dt)
                else -> Unit
            }
        }
    }

    /**
     * Clonación oscura: la copia rebota por los bordes a la velocidad de su dueño; al tocar al
     * rival le hace daño, le roba confianza como Drenar y desaparece.
     */
    private fun updateClones(dt: Double) {
        val m = edgeMargin
        val it = clones.iterator()
        while (it.hasNext()) {
            val c = it.next()
            c.age += dt
            if (c.done) {
                it.remove()
                continue
            }
            val owner = flyer(c.owner)
            val rules = c.skill.special as DarkCloneSkill
            val speed = hypot(owner.vx, owner.vy) * rules.speedFactor
            c.x += c.dirX * speed * dt
            c.y += c.dirY * speed * dt
            if (c.x < m && c.dirX < 0 || c.x > width - m && c.dirX > 0) c.dirX = -c.dirX
            if (c.y < m && c.dirY < 0 || c.y > height - m && c.dirY > 0) c.dirY = -c.dirY
            c.x = c.x.coerceIn(m, max(m, width - m))
            c.y = c.y.coerceIn(m, max(m, height - m))
            val target = other(owner)
            if (hypot(target.x - c.x, target.y - c.y) <= birdSize * DuelBalance.CLONE_HIT_FRACTION) {
                strike(target, c.owner, c.skill, c.dirX, c.dirY, damageFactor = DuelBalance.CLONE_DAMAGE_FACTOR, effect = DirectDamageEffect)
                stealConfidence(owner, target, rules.confidenceSteal, rules.damagePerExtraPoint)
                it.remove()
            }
        }
    }

    private fun distanceToSegment(px: Double, py: Double, x1: Double, y1: Double, x2: Double, y2: Double): Double {
        val dx = x2 - x1
        val dy = y2 - y1
        val len2 = dx * dx + dy * dy
        val u = if (len2 <= 0.0) 0.0 else (((px - x1) * dx + (py - y1) * dy) / len2).coerceIn(0.0, 1.0)
        return hypot(px - (x1 + u * dx), py - (y1 + u * dy))
    }
}
