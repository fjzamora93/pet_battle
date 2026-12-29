package com.petbattle.features.combat.presentation.game

import com.petbattle.features.combat.domain.BetaCard
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.DecoyModifier
import com.petbattle.features.decoy.domain.DecoyReaction
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoySpec
import com.petbattle.features.decoy.domain.DecoyCard
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.ZoneKind
import com.petbattle.shared_features.pet_skills.domain.entities.ConeSpecial
import com.petbattle.shared_features.pet_skills.domain.entities.FrontConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.StormConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.InfinityWindSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PelletConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SolarBurstSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShadowTendrilsSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FangsConeSkill
import com.petbattle.shared_features.pet_skills.domain.entities.HeatLaserSkill
import com.petbattle.shared_features.pet_skills.domain.entities.CharmSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SandSkill
import com.petbattle.shared_features.pet_skills.domain.entities.LingerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SparkBurstSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShrinkingRockSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BoomerangSkill
import com.petbattle.shared_features.pet_skills.domain.entities.TrailWaveSkill
import com.petbattle.shared_features.pet_skills.domain.entities.HelixSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShortShotSpecial
import com.petbattle.shared_features.pet_skills.domain.entities.GaleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.NightmareSkill
import com.petbattle.shared_features.pet_skills.domain.entities.IceNeedleSkill
import com.petbattle.shared_features.pet_skills.domain.entities.LightBeamSkill
import com.petbattle.shared_features.pet_skills.domain.entities.MegasparkSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ShotSpecial
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.entities.BindAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.ConfidenceLossEffect
import com.petbattle.shared_features.pet_skills.domain.entities.LifeStealEffect
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.orbitingBolts
import com.petbattle.shared_features.pet_skills.domain.entities.SpectralArmySkill
import com.petbattle.shared_features.pet_skills.domain.entities.VeilSkill
import com.petbattle.shared_features.pet_skills.domain.entities.JudgmentSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.SacredAuraSkill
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
import com.petbattle.shared_features.pet_skills.domain.entities.ParalyzeEffect
import com.petbattle.shared_features.pet_skills.domain.entities.TornadoSkill
import com.petbattle.shared_features.pet_skills.domain.entities.GeomancySkill
import com.petbattle.shared_features.pet_status.domain.entities.CombatMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.random.Random

/** Bando de un pájaro en el duelo. */
enum class DuelSide { Player, Opponent }

/**
 * Un pájaro en vuelo dentro de la arena: posición, velocidad, vida y estados (quemado,
 * ralentizado, paralizado). [cooldown] son los segundos que le faltan para volver a lanzar su
 * habilidad automática; [manualCooldown], para poder lanzar la manual.
 */
class DuelFlyer(val fighter: DuelFighter, val side: DuelSide, var x: Double, var y: Double) {
    var vx = 0.0
    var vy = 0.0
    var health = fighter.health
    var cooldown = 0.0

    /**
     * Su habilidad **automática** ahora (null: ninguna). Empieza siendo la de su hueco 1, pero el
     * jugador puede cambiar en pleno combate cuál es la automática y cuál la manual ([selectManual]).
     * Si es la misma que la manual (p. ej. la básica en el hueco manual con el automático vacío, que
     * también lanza la básica), cuenta como **una sola** habilidad: empieza como manual.
     */
    var autoSkill: PetSkillEntity? = fighter.autoSkill.takeIf { it != fighter.manualSkill }
        private set

    /** Su habilidad **manual** ahora (la que se lanza tocando; null: ninguna). */
    var manualSkill: PetSkillEntity? = fighter.manualSkill
        private set

    /** Sus habilidades de ahora (la automática y la manual, las que tenga). */
    val skills: List<PetSkillEntity> get() = listOfNotNull(autoSkill, manualSkill)

    /**
     * El jugador elige [skill] como **manual** (en la barra de abajo del combate). Si era la
     * automática, se cambian: la manual pasa a automática (cada una con lo que le quedaba de
     * recarga). Si ya era la manual y no tiene automática, pasa a automática: con una sola
     * habilidad, se alterna entre manual y automática.
     */
    fun selectManual(skill: PetSkillEntity) {
        when (skill) {
            autoSkill -> {
                autoSkill = manualSkill
                manualSkill = skill
                val t = cooldown
                cooldown = manualCooldown
                manualCooldown = t
            }
            manualSkill -> if (autoSkill == null) {
                autoSkill = skill
                manualSkill = null
                cooldown = manualCooldown
                manualCooldown = 0.0
            }
        }
    }

    /**
     * Vida máxima: con la que empieza. Su barra mide en proporción a la de un pájaro sano (100):
     * a la mitad de vida, una barra la mitad de larga (DuelBalance.MAX_HEALTH).
     */
    val maxHealth = fighter.health

    /** Largo de su barra de vida respecto a la de un pájaro sano (100 de vida): de 0,1 a 2. */
    val healthBarScale: Float get() = (maxHealth / DuelBalance.MAX_HEALTH).toFloat().coerceIn(0.1f, 2f)

    /** Mira a la derecha (para reflejar el dibujo de perfil). */
    var facingRight = side == DuelSide.Player

    /** Segundos que le faltan para poder volver a lanzar su habilidad manual. */
    var manualCooldown = 0.0

    /** Segundos que quedan de parpadeo tras un golpe. */
    var flash = 0.0

    /** Señuelo: segundos en que aún no puede perder otra capa (DecoyRules.HIT_GRACE_SECONDS). */
    var decoyGrace = 0.0

    /**
     * En el señuelo y en la campaña Beta (1 en los demás duelos): factor de su velocidad de vuelo (cartas, placas de
     * hielo, el fuego acelerado) y de lo rápido que corren sus recargas (cartas, brasas). Ver DuelGame.updateDecoys.
     */
    var decoySpeed = 1.0
    var decoyAttackRate = 1.0

    /** Su quemadura activa (como mucho una: si le llega otra mientras arde, estalla; ver DuelGame.burn). */
    val burns = mutableListOf<DuelBurn>()

    /**
     * Robo de vida que sufre (sangre): ticks de daño como los de una quemadura; de cada tick, el
     * rival se cura su DuelFlyer.bloodHeal. Se acumula como el fuego (ver DuelGame.bleed).
     * Con [lifeStealAnchored] (Vampirismo), los ticks no se gastan mientras esté dentro del
     * círculo del Vampirismo del rival.
     */
    var bleed: DuelBurn? = null
    var lifeStealAnchored = false

    /**
     * Ralentización del agua (enfriado): lo que frena al recibir el golpe (1 − [slowFactor]), segundos
     * que dura entera ([slowSeconds]: sus ticks × DuelBalance.DOT_TICK_SECONDS) y segundos que
     * le quedan. Se va pasando por ticks, ver [temporarySlow]. No hay parte permanente.
     */
    var slowFactor = 1.0
    var slowSeconds = 0.0
    var slowLeft = 0.0

    /** La habilidad que lo ha enfriado la última vez: su hoja pinta el enfriado (fila de estado). */
    var slowSkill: PetSkillEntity? = null

    /**
     * Lo que frena ahora el agua (fracción): la entera (1 − [slowFactor], la suma de los enfriados al
     * recibir el último) por los ticks que le quedan sobre los que tenía. Con 30 % y 12 ticks: 30 %
     * los primeros 0,25 s, luego 27,5 %, 25 %... y 0 a los 3 s; con más ticks, baja más despacio.
     */
    val temporarySlow: Double
        get() {
            if (!isSlowed || slowSeconds <= 0.0) return 0.0
            val tick = DuelBalance.DOT_TICK_SECONDS
            val total = ceil(slowSeconds / tick - 1e-9)
            val left = ceil(slowLeft / tick - 1e-9)
            return (1 - slowFactor) * (left / total).coerceIn(0.0, 1.0)
        }

    /**
     * Fracción de su velocidad (de vuelo y de ataque, las dos por igual) que le deja el agua ahora:
     * 1 menos [temporarySlow].
     */
    val flightFactor: Double
        get() = 1 - temporarySlow

    /** Parálisis (electrocutado): mientras dura no se mueve ni ataca. */
    var paralyzedLeft = 0.0

    /**
     * Lo que le frenan ahora las Brumas del rival en las que está (SkillUpgrade.mist): la suma de
     * todas, hasta SkillUpgrades.MIST_MAX_SLOW. La calcula DuelGame.updateMists en cada paso.
     */
    var mistSlow = 0.0

    /**
     * Cargado de Estática (SkillUpgrade.staticCharge): no se gasta con el tiempo, solo cuando le
     * alcanza un ataque de agua del rival (ver DuelGame.upgradeHit).
     */
    var staticCharged = false

    /**
     * Velocidad del rayo (SkillUpgrade.lightningSpeed): segundos que le quedan con el vuelo
     * multiplicado. Con [lightningRam] (Velocidad del rayo II), chocar mientras dura paraliza y atraviesa.
     */
    var lightningLeft = 0.0
    var lightningRam = false
    val isLightningFast get() = lightningLeft > 0.0

    /**
     * Hechizado por el Encanto carmesí ([CharmSkill]): segundos que le quedan y quién lo ha
     * hechizado. Mientras dura, vuela hacia él (ver DuelGame.fly).
     */
    var charmLeft = 0.0
    var charmedBy: DuelFlyer? = null

    /** La habilidad con que lo han hechizado (para dibujar su hechizo). */
    var charmSkill: PetSkillEntity? = null
    val isCharmed get() = charmLeft > 0.0 && charmedBy != null

    /**
     * Distraído por las Mariposas (o rebotado por un Círculo de runas): segundos que le quedan volando en la dirección en
     * la que lo han desviado, aunque se mueva a mano (ver DuelGame.distract). Cada golpe de las Mariposas suma los suyos.
     */
    var distractedLeft = 0.0

    /** Segundos que le quedan parado tras chocar con un enemigo (luego sale rebotado). */
    var bumpLeft = 0.0

    /** Segundos hasta que puede volver a chocar. */
    var bumpCooldown = 0.0

    /**
     * Retroceso del aire (al disparar un proyectil de aire): velocidad del empujón (unidades por
     * segundo) y segundos que le quedan. Se suma a su vuelo; un disparo nuevo lo reemplaza.
     */
    var recoilVx = 0.0
    var recoilVy = 0.0
    var recoilLeft = 0.0

    /** Segundos que le quedan parado lanzando un cono (activa de nivel 4): mientras, no vuela. */
    var castingLeft = 0.0
    val isCasting get() = castingLeft > 0.0
    var paralysis: DuelParalysis? = null

    /** La habilidad que lo ha congelado o petrificado: su hoja pinta el bloque (fila del segundo estado). */
    var paralysisSkill: PetSkillEntity? = null

    /**
     * Toque helado y Vampirismo: segundos que faltan para que vuelva el siguiente virote que le
     * falta (vuelven de uno en uno, ver DuelBalance.BOLT_REGROW_SECONDS).
     */
    var boltRegrowIn = 0.0

    /** Su lluvia de meteoros: segundos que le quedan y hasta el próximo meteorito. */
    var meteorRainLeft = 0.0
    var meteorIn = 0.0

    val alive get() = health > 0.0
    val healthFraction get() = (health / maxHealth).coerceIn(0.0, 1.0)
    val isBurning get() = burns.isNotEmpty()
    val isSlowed get() = slowLeft > 0.0
    val isParalyzed get() = paralyzedLeft > 0.0
    val isRaining get() = meteorRainLeft > 0.0

    /** Confianza actual (0..máxima): la de sus stats, menos lo que le quite la oscuridad mientras dure su marca. */
    var confidence = fighter.stats.confidence

    /**
     * Resistencia (fracción del daño recibido que se ahorra), ganada golpeando con habilidades de
     * tierra: durante el resto del combate, hasta DuelBalance.MAX_RESISTANCE. Empieza en 0, o en la que dé el
     * nivel de su especie (SpeciesLevels).
     */
    var resistance = fighter.bonus.resistance

    /**
     * Multiplicador de daño del frenesí: ×1 durante la gracia y luego +DuelBalance.FRENZY_PER_SECOND
     * por segundo, sin tope (×2 a los 30 s). Solo dura el duelo.
     */
    var frenzy = 1.0

    /**
     * Velocidad de vuelo ganada golpeando con habilidades de aire (fracción, durante el resto del
     * combate): vuela × (1 + flightHaste). Ver DuelBalance.AIR_FLIGHT_PER_HIT.
     */
    var flightHaste = 0.0

    /**
     * Velocidad de proyectil ganada golpeando con habilidades de aire (fracción, durante el resto del
     * combate): sus disparos de aire van × (1 + projectileHaste). Sube igual que [flightHaste]
     * (DuelBalance.AIR_PROJECTILE_PER_HIT, hasta DuelBalance.AIR_PROJECTILE_MAX).
     */
    var projectileHaste = 0.0

    /**
     * Velocidad de ataque ganada golpeando con habilidades de electricidad (fracción, durante el
     * resto del combate): ataca y recarga × (1 + attackHaste). Ver DuelBalance.ELECTRIC_ATTACK_PER_HIT.
     * Empieza en la que dé el nivel de su especie (SpeciesLevels).
     */
    var attackHaste = fighter.bonus.attackSpeed

    val isBleeding get() = bleed != null

    /** Marca de oscuridad: los segundos que le quedan (0, sin marca). Ver DuelGame.darkHit. */
    var darkMark = 0.0

    /** La habilidad que le ha puesto la marca de oscuridad: su hoja la pinta (fila de estado). */
    var darkSkill: PetSkillEntity? = null

    /** Confianza que le ha quitado la oscuridad: le vuelve entera cuando se acaba la marca ([darkMark]). */
    var darkLoss = 0.0

    /** Pájaros oscuros que han soltado sus golpes sobre enemigos marcados en el combate: los que invoca el Ejército espectral. */
    var darkBirdsReleased = 0

    /** Golpes de oscuridad que ha recibido en el combate (abren los zarcillos de oscuridad del rival). */
    var darkHitsTaken = 0

    /** Segundos hasta que su halo (pasiva de nivel 2) vuelve a estar encendido. */
    var auraCooldown = 0.0

    /**
     * Luz: puntos de confianza que le dará la próxima subida (un acierto de luz o un choque siendo
     * de luz). Empieza en DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN y cada subida la aumenta en
     * DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP (+5, +10, +15…). Gastar el extra no la cambia.
     */
    var lightGain = DuelBalance.LIGHT_CONFIDENCE_FIRST_GAIN

    /**
     * Extra de luz (fracción): lo que su confianza pasa de la máxima (105 → 0,05). Es la
     * probabilidad de que un ataque de luz suyo rompa el ataque enemigo con el que choca y el daño
     * crítico de su siguiente golpe de luz (× 1 + extra). Solo lo consigue la luz.
     */
    val lightExtra: Double
        get() = max(0.0, confidence - fighter.stats.maxConfidence) / fighter.stats.maxConfidence

    /**
     * Lo que ha crecido el círculo de su Vampirismo (en lados): cada virote lanzado que acierta
     * lo agranda durante el resto del combate (DuelBalance.VAMPIRISM_RANGE_PER_HIT).
     */
    var vampirismBonus = 0.0

    /** Ataques enemigos contra los que ya ha tirado su aura (una tirada por ataque; se olvidan al apagarse). */
    val auraRolled = mutableSetOf<Any>()

    /** Velo: lo que ha crecido el anillo de su aura en este combate (en lados del pájaro). */
    var veilGrowth = 0.0

    /** Su prisma: proyectiles que aún puede devolver y segundos que le quedan. */
    var prismCharges = 0
    var prismLeft = 0.0

    /** Golpes que ha dado (solo cuenta los del jugador: cada uno da experiencia, ver CombatScreen). */
    var hitsLanded = 0

    /** Ha atrapado su Pesadilla (NightmareSkill): su siguiente ataque lanzado es crítico si golpea (ver DuelGame.attack). */
    var nightmareCrit = false

    /** Lo que vuela de más en una zona de electricidad suya (1 fuera; ver DuelGame.updateZones). */
    var zoneSpeed = 1.0

    /** Lo que falla de más en una zona de luz del rival (0 fuera; ver DuelGame.updateZones). */
    var zoneMiss = 0.0

    /** Probabilidad de acertar: su confianza sobre la máxima, menos lo que falla de más en una zona de luz. */
    val hitChance get() = ((confidence / fighter.stats.maxConfidence).coerceIn(0.0, 1.0) - zoneMiss).coerceAtLeast(0.0)
    val hasPrism get() = prismCharges > 0 && prismLeft > 0.0
    val isDarkened get() = darkMark > 0.0

    /**
     * Velocidad de ataque actual sobre la máxima de sus stats, con lo ganado con la electricidad:
     * 1 a tope, menos si está cansado, más con la electricidad.
     */
    val attackSpeedRatio: Double
        get() = fighter.stats.let {
            // El agua frena también el ataque (lo mismo que el vuelo: ver [flightFactor]).
            if (it.maxAttacksPerSecond <= 0.0) 0.0 else it.attacksPerSecond * (1 + attackHaste) * flightFactor / it.maxAttacksPerSecond
        }

    /** Ataques por segundo de ahora: los de sus stats, con lo ganado con la electricidad y lo que frena el agua. */
    val currentAttacksPerSecond: Double
        get() = fighter.stats.attacksPerSecond * (1 + attackHaste) * flightFactor * decoyAttackRate

    /**
     * Velocidad de vuelo de ahora sobre la normal (1 = 100 %): con el aire, lo que frena el agua, su
     * tamaño, las Brumas del rival en las que está, la Velocidad del rayo y su zona de electricidad.
     */
    val currentFlightFactor: Double
        get() = flightFactor * (1 + flightHaste) * fighter.speedFactor * (1 - mistSlow) * zoneSpeed *
            (if (isLightningFast) SkillUpgrades.LIGHTNING_SPEED_FACTOR else 1.0) * decoySpeed

    /** Ticks de más que llevan sus quemaduras siguientes: uno por acierto de fuego, dos si hizo estallar una. */
    var fireHits = 0

    /** Aciertos de agua que lleva: cada uno añade un tick a sus enfriados siguientes (ver DuelGame.soak). */
    var waterHits = 0

    /** Aciertos de sangre que lleva: cada uno añade un tick a sus robos de vida siguientes (ver DuelGame.bleed). */
    var bloodHits = 0

    /**
     * Parte del daño de cada tick de sangre que se cura: DuelBalance.BLOOD_HEAL_FRACTION con su
     * primer acierto de sangre, y DuelBalance.BLOOD_HEAL_PER_HIT más por cada acierto siguiente,
     * hasta DuelBalance.BLOOD_HEAL_MAX.
     */
    val bloodHeal: Double
        get() = min(DuelBalance.BLOOD_HEAL_MAX, DuelBalance.BLOOD_HEAL_FRACTION + DuelBalance.BLOOD_HEAL_PER_HIT * max(0, bloodHits - 1))

    /**
     * Recarga de [skill]: la de su columna (DuelBalance.SKILL_COOLDOWN_SECONDS) dividida por
     * [attackSpeedRatio] y por su mejora de Enfriamiento. Null si no tiene velocidad de ataque (agotado).
     */
    fun cooldownOf(skill: PetSkillEntity): Double? {
        val ratio = attackSpeedRatio
        if (ratio <= 0.0) return null
        val base = DuelBalance.cooldownFor(skill.range)
        return base / ratio * cooldownFactorOf(skill)
    }

    /** Sus mejoras, por habilidad: las suyas o, en la campaña Beta, las que lleve compradas (BetaRun.boughtBy). */
    var upgrades: Map<String, List<SkillUpgrade>> = fighter.upgrades

    /** Las mejoras del árbol de [skill] que lleva (ver SkillUpgrades). */
    fun upgradesOf(skill: PetSkillEntity?): List<SkillUpgrade> = skill?.let { upgrades[it.id] }.orEmpty()

    /**
     * Factor de tamaño de [skill] por sus mejoras (Área de efecto y zona de golpe) y por ser una
     * réplica (PetSkillEntity.scale); 1 sin ellas.
     */
    fun sizeOf(skill: PetSkillEntity?): Double =
        skill?.let { SkillUpgrades.sizeFactor(upgradesOf(it)) * it.scale } ?: 1.0

    /** Factor de recarga de [skill] por sus mejoras de velocidad (1 sin ellas). */
    fun cooldownFactorOf(skill: PetSkillEntity?): Double = SkillUpgrades.cooldownFactor(skill, upgradesOf(skill))

    /** Factor de daño de [skill] por sus mejoras de daño y por ser una réplica (PetSkillEntity.power). */
    fun damageFactorOf(skill: PetSkillEntity): Double = SkillUpgrades.damageFactor(upgradesOf(skill)) * skill.power

    /** Factor del efecto de su elemento de [skill] por sus mejoras de utilidad (1 sin ellas). */
    fun effectFactorOf(skill: PetSkillEntity?): Double = SkillUpgrades.effectFactor(upgradesOf(skill))

    /** Su pasiva al chocar (pasiva 1), si la lleva. */
    val touchSkill: PetSkillEntity? get() = fighter.passiveSkill?.takeIf { it.range == SkillRange.touch }

    /** Recarga de su habilidad automática. */
    val autoInterval: Double? get() = autoSkill?.let(::cooldownOf)

    /** Recarga de su habilidad manual (null sin manual o agotado). */
    val manualInterval: Double? get() = manualSkill?.let(::cooldownOf)

    /** Tiene habilidad manual y ya puede lanzarla (si no está paralizado). */
    val manualReady get() = manualSkill != null && manualCooldown <= 0.0

    /** Cuánto se ha recargado la manual: 0 recién lanzada, 1 lista. */
    val manualReadyFraction: Double
        get() {
            val total = manualInterval ?: return 0.0
            return if (total <= 0.0) 1.0 else (1 - manualCooldown / total).coerceIn(0.0, 1.0)
        }
}

/**
 * Daño por ticks (quemadura del fuego o robo de vida de la sangre): [perTick] de daño en cada
 * tick, uno cada DuelBalance.DOT_TICK_SECONDS, durante los [ticksLeft] ticks que le quedan. [skill]
 * es la habilidad que lo ha causado: su hoja pinta el estado (ardiendo, sangrando).
 */
class DuelBurn(val perTick: Double, var ticksLeft: Int, val skill: PetSkillEntity? = null) {
    /** Robo de vida: cuánto más se cura el que lo causó (su mejora de utilidad; 1 sin ella). */
    var healFactor = 1.0

    /** Segundos hasta el siguiente tick. */
    var nextTickIn = DuelBalance.DOT_TICK_SECONDS

    /** Daño que le queda por hacer. */
    val remaining get() = perTick * ticksLeft
}

/**
 * Un cono (activa de nivel 4) que lanza [owner] con [skill] hacia [angle] (radianes): sale de su pájaro y
 * dura DuelBalance.CONE_SECONDS; [hit] dice si ya ha golpeado al rival (solo una vez).
 */
/**
 * Lanza de luz, fase de **láser** (LightBeamSkill): sale de su dueño, que se queda quieto, hasta el
 * borde en la dirección [angle], que **persigue al enemigo** cada fotograma (con el desvío [missOffset]
 * del tiro fallado, 0 si acierta) y se fija al salir el rayo. Le quedan [left] segundos; mientras, cada ataque enemigo que lo cruza tira
 * una vez ([rolled]) para ser absorbido ([absorbed], [charged]). Al acabar, sale el rayo con los
 * datos del disparo ([sizeFactor], [bounces], [breakBonus], [canHit], [speed]).
 */
class DuelAimLaser(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    var angle: Double,
    val missOffset: Double,
    val seconds: Double,
    val sizeFactor: Double,
    val bounces: Int,
    val breakBonus: Double,
    val canHit: Boolean,
    val speed: Double,
) {
    var left = seconds
    val rolled = mutableSetOf<Any>()
    var absorbed = 0.0
    var charged = false

    /** Lanzado con el crítico de la Pesadilla: el rayo que sale lo lleva. */
    var critical = false
}

class DuelCone(
    val owner: DuelSide,
    val skill: PetSkillEntity,
    val angle: Double,
    val size: Double = 1.0,
    /** Desde dónde sale: todos los conos quedan fijos donde se lanzaron (avanzan como un proyectil). */
    val originX: Double = 0.0,
    val originY: Double = 0.0,
) {
    var age = 0.0

    /** Los enemigos que ya ha golpeado (a cada uno, una vez). */
    val struck = mutableSetOf<DuelFlyer>()

    /** Los ataques del rival que ya han tirado contra su mejora de Romper (cada uno, una vez). */
    val rolled = mutableSetOf<Any>()

    /** Nevada: si ya ha estallado el frío (FrontConeSkill.frostBurstAt). */
    var burst = false

    /** Perdigonada: las perdigonadas que ya ha disparado, en orden. */
    val pellets = mutableListOf<DuelPellet>()

    /**
     * Perdigonada: dónde estaba el pico respecto a su dueño al lanzarla (una réplica puede
     * lanzarla desde otro sitio); las perdigonadas siguientes salen de su dueño más esto.
     */
    var pelletOffsetX = 0.0
    var pelletOffsetY = 0.0

    /** Zarcillos de oscuridad: cada zarcillo (ángulo de salida, largo, amplitud, ondas, fase). */
    var tendrils: List<DuelTendril> = emptyList()

    /** Si queda fijo donde se lanzó en vez de seguir a su dueño: todos, porque avanzan como un proyectil. */
    val anchored get() = true

    /** Lanzado con el crítico de la Pesadilla: si golpea, es crítico. */
    var critical = false
}

/**
 * Un zarcillo de los Zarcillos de oscuridad: sale con ángulo [angle] respecto al cono, mide [length]
 * (unidades) y serpentea [amplitude] (unidades) a cada lado con [waves] ondas y fase [phase].
 */
class DuelTendril(val angle: Double, val length: Double, val amplitude: Double, val waves: Double, val phase: Double)

/**
 * Una perdigonada de la Perdigonada: sale de ([originX], [originY]) con ángulo [angle] cuando el cono
 * tiene [launchedAt] s y recorre su largo en PelletConeSkill.flightSeconds.
 */
class DuelPellet(val originX: Double, val originY: Double, val angle: Double, val launchedAt: Double) {
    /** Dónde y cuándo (edad del cono) dio a alguien, o null si aún no ha dado. */
    var hitAt: Triple<Double, Double, Double>? = null
}

/** Un proyectil en línea recta, disparado por [owner] con [skill]. */
class DuelShot(
    val owner: DuelSide,
    /** La habilidad que lo lanzó, con su daño (el de las bifurcadas baja al dividirse y se suma al unirse). */
    var skill: PetSkillEntity,
    var x: Double,
    var y: Double,
    var vx: Double,
    var vy: Double,
    /** Tamaño respecto a una partícula normal (mejoras de tamaño): se ve y golpea más grande. El remolino del Vendaval crece. */
    var sizeFactor: Double = 1.0,
    /** Rebotes que le quedan en el borde de la pantalla antes de perderse (mejoras de rebote). */
    var bouncesLeft: Int = 0,
    /** Probabilidad de romper que le dan sus mejoras de romper (se suma a la de luz, si es de luz). */
    val breakBonus: Double = 0.0,
    /**
     * Si puede dar al rival: al salir se tira la confianza de quien lo lanza; si falla, sale
     * desviado y no le da (aunque se cruce con él) hasta que rebote, que se vuelve a tirar.
     */
    var canHit: Boolean = true,
    /**
     * Megalochispa (MegasparkSkill): es un rayo; su cabeza ([x], [y]) golpea como un proyectil y
     * deja un trazo visual desde [trailX], [trailY]. Ver DuelGame.moveRay.
     */
    val ray: Boolean = false,
    /** Esquirla de una Aguja de hielo (IceNeedleSkill): no hace daño, solo enfría, y no se parte. */
    val shard: Boolean = false,
    /**
     * Rayo arcoíris de la Lanza de luz (LightBeamSkill): golpea con toda su estela (de la cabeza
     * hasta DuelBalance.LIGHT_BEAM_TRAIL_BIRDS pájaros atrás, sin pasar de [trailX], [trailY]),
     * una vez a cada enemigo ([beamStruck]), y sigue.
     */
    val beam: Boolean = false,
) {
    /** Rayo arcoíris: enemigos a los que ya ha golpeado (no los vuelve a golpear hasta rebotar). */
    val beamStruck = mutableSetOf<DuelFlyer>()

    /** Rayo arcoíris: ya ha golpeado a alguien. */
    val beamHit get() = beamStruck.isNotEmpty()

    /**
     * Rebote de un anillo (la Electricidad estática al tocar un ataque): el anillo que lo devolvió.
     * Solo cambia su dibujo (su partícula de rebote); golpea como el ataque que es.
     */
    var reboundOf: PetSkillEntity? = null

    /** Corto alcance que va recto (las mitades de la Bifurcación): ha rebotado con Rebote extendido y ya no se apaga a su alcance. */
    var extended = false

    /** Recorrido propio de los de corto alcance con movimiento propio (ShortShotSpecial); null: va recto. */
    var path: ShortPath? = null

    /** Rayo arcoíris: su cabeza ha salido de la pantalla y la estela se apaga; segundos que le quedan (−1: no). */
    var fadeLeft = -1.0

    /**
     * Láser de calor que ya ha salido de la pantalla: sigue de largo (sin golpear) hasta que su haz
     * sale entero; [exitX], [exitY] es por donde salió.
     */
    var leaving = false
    var exitX = 0.0
    var exitY = 0.0

    var age = 0.0

    /** Esquirla: el enemigo al que golpeó la aguja; no lo toca hasta que se separa de él. */
    var ignore: DuelFlyer? = null

    /** Esquirla clavada en el borde: segundos que le quedan ahí (0: no está clavada). */
    var stuckLeft = 0.0

    /** Rayo: de dónde sale el trazo visual de este tramo (el borde, o el pájaro si rebotó en él). */
    var trailX = x
    var trailY = y

    /** Rayo: si este tramo va hacia su dueño (si no, sale de él hacia el borde). */
    var inbound = true

    /** Veces que ya se ha dividido (Bifurcación): sus mejoras deciden si puede volver a hacerlo. */
    var forkDepth = 0

    /** Bifurcadas: cuándo se lanzó el proyectil del que vienen (DuelGame.time) y las que aún no se han separado de ella. */
    var launchedAt = 0.0

    /** Bifurcadas: el tamaño del proyectil del que vienen, antes de dividirse. */
    var fullSize = sizeFactor
    val touching = mutableSetOf<DuelShot>()

    /**
     * Rayo con Velocidad del rayo I (SkillUpgrade.lightningSpeed): no sigue a su dueño, cruza la
     * pantalla en línea recta hacia donde estaba al lanzarlo y sale por el otro lado.
     */
    var straight = false

    /** Rayo recto: ya ha tocado a su dueño en este tramo (le da la Velocidad del rayo una vez). */
    var ownerTouched = false

    /**
     * Penetración o Bifurcación (SkillUpgrade.pierce, split): ya ha golpeado y sigue volando. Cada vez que vuelve a
     * tocar a un enemigo acierta con [rehitChance]; si no, lo atraviesa sin golpearlo.
     */
    var pierced = false
    var rehitChance = 0.0

    /** Los enemigos que ya ha tocado y de los que aún no se ha separado: hasta entonces no los vuelve a tocar. */
    val passed = mutableSetOf<DuelFlyer>()

    /** Se ve semitransparente: ya ha golpeado y puede fallar el siguiente golpe. */
    val ghost get() = pierced && rehitChance < 1.0

    /** Señuelo: señuelos que ya ha atravesado con la carta Perforar (DecoyCard.pierce). */
    var decoyPierced = 0

    /** Segundos que le quedan helado (quieto) por un aura de Círculo polar. */
    var frozenLeft = 0.0

    /** El anillo que lo ha helado: su hoja pinta el bloque de hielo (fila del segundo estado). */
    var frozenSkill: PetSkillEntity? = null

    /**
     * Pesadilla que vuelve tras golpear: va en línea recta hacia donde estaba su dueño al impactar
     * y sigue hasta salir de la pantalla; no golpea por el camino. Ver DuelGame.returnNightmare.
     */
    var returning = false

    /** Lanzado con el crítico de la Pesadilla guardado: si golpea, es crítico (ver DuelGame.strike). */
    var critical = false

    /**
     * Remolino del Vendaval (GaleSkill) que aún crece, quieto: segundos que le quedan antes de salir
     * (0: ya vuela). Al salir lo hace a [launchSpeed]; [upgradeSize] es el tamaño de sus mejoras, que
     * multiplica lo que crece. Ver DuelGame.chargeWhirl.
     */
    var chargeLeft = 0.0
    var launchSpeed = 0.0
    var upgradeSize = 1.0

    /** De dónde salió (las de corto alcance se apagan a cierta distancia de aquí). */
    val startX = x
    val startY = y

    /** Ataques del rival contra los que ya ha tirado (los que pueden romper: ver DuelGame.breakWithShots). */
    val rolled = mutableSetOf<Any>()

    /**
     * Luz: daño que ha absorbido (la parte DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION de lo que ha
     * absorbido, antes de resistencia): se suma a su golpe si acierta. Ver DuelGame.breakWithShots.
     */
    var absorbed = 0.0

    /** Ha absorbido algo (aunque no hiciera daño): es más grande (DuelBalance.LIGHT_ABSORB_SIZE_FACTOR) y se ve cargado. */
    var isCharged = false

    /** Tamaño con el que golpea y se dibuja: el de sus mejoras, por el de la absorción si está cargado. */
    val hitSizeFactor get() = sizeFactor * (if (isCharged) DuelBalance.LIGHT_ABSORB_SIZE_FACTOR else 1.0)
    val angle get() = atan2(vy, vx)
}

/**
 * Algo que se ve un momento y desaparece: un impacto ([side] = quien disparó) o un número de
 * daño ([side] = quien lo recibe).
 */
class DuelEffect(
    val kind: Kind,
    val x: Double,
    val y: Double,
    val skill: PetSkillEntity? = null,
    val side: DuelSide? = null,
    val text: String = "",
    /** Lado del impacto en unidades de arena (null: el tamaño normal de una partícula). */
    val size: Double? = null,
    /** Escala del impacto de tamaño normal (los golpes de oscuridad más grandes, ver DuelGame.darkGrowth). */
    val scale: Double = 1.0,
    /** Color del texto (ARGB; null: el de siempre). Los avisos del señuelo («¡Eficaz!», «Resiste»…). */
    val color: Long? = null,
) {
    /**
     * [FireBurst]: estallido en llamas (una quemadura que se colapsa, ver DuelGame.burn, o la placa
     * de la Antorcha); [VeilBurst]: el anillo del Velo estalla hasta [size] de radio al tocar un
     * ataque ([side] es su dueño: va con él); [AuraBreak]: el
     * anillo de un aura se deshace al apagarse ([side] es su dueño: va con él).
     */
    enum class Kind { Impact, DamageText, HealText, FireBurst, VeilBurst, AuraBreak }

    var age = 0.0
    val life get() = when (kind) {
        Kind.Impact -> IMPACT_LIFE
        Kind.FireBurst, Kind.VeilBurst, Kind.AuraBreak -> BURST_LIFE
        else -> TEXT_LIFE
    }

    companion object {
        const val IMPACT_LIFE = 0.32
        const val BURST_LIFE = 0.5
        const val TEXT_LIFE = 0.9
    }
}

/**
 * Simulación del combate 1 contra 1 (sin Compose: se prueba en commonTest). Los dos pájaros
 * vuelan solos y rebotan en los bordes de la arena; en cada rebote su velocidad sube o baja
 * un poco al azar (dentro de DuelBalance.MIN_SPEED..MAX_SPEED). Cada uno lanza su habilidad
 * **automática** cada vez que se recarga (DuelFlyer.cooldownOf), hacia donde está el otro **en ese momento**: como el otro
 * sigue volando, puede esquivarla. La **manual** la lanza el jugador tocando la pantalla
 * ([tapManual], hacia el punto tocado) y el rival en cuanto la tiene lista (hacia tu pájaro; el
 * cono, solo si lo tiene a su alcance). La confianza es la probabilidad de acertar; el daño de
 * combate, cuánto quita cada golpe; la velocidad de ataque, cada cuánto ataca.
 *
 * Tu **equipo** puede tener hasta 3 mascotas: [player] es la que lucha ahora y [reserves], las
 * que esperan su turno, en orden. Cuando la que lucha se queda sin vida sale la siguiente (el
 * rival sigue con la vida que le quede). Gana el rival si acaba con todas; tú, si lo deja sin
 * vida la que esté luchando (la ganadora: [player] al acabar).
 *
 * Los rivales pueden venir en **oleadas** ([waves], los escenarios intermedios de la campaña):
 * cada oleada son uno o varios rivales a la vez ([opponents]); al acabar con todos sale la
 * siguiente, y se gana al acabar con la última. Sin [waves], un solo rival: [opponent].
 *
 * En la **campaña Beta** ([beta]) cada acierto da oro de combate y, entre oleadas, hay una pausa para elegir una carta
 * ([pickCard]), comprar mejoras ([buyUpgrade]) y cambiar de mascota ([switchTo]).
 */
class DuelGame(
    player: DuelFighter,
    opponent: DuelFighter,
    private val random: Random = Random.Default,
    reserves: List<DuelFighter> = emptyList(),
    waves: List<List<DuelFighter>> = listOf(listOf(opponent)),
    /**
     * Minijuego del señuelo: los rivales son señuelos (no atacan, cada golpe les quita capas según
     * su tipo), las oleadas las crea [DecoyRun] y cada una dura lo que diga
     * DecoyRules.secondsFor. Sin frenesí. Null en los duelos.
     */
    val decoyRun: DecoyRun? = null,
    /** Campaña Beta: el oro, las mejoras compradas y las cartas de este combate. Null en los demás. */
    val beta: BetaRun? = null,
) {
    var width = DuelBalance.ARENA_HEIGHT * 16 / 9
        private set
    val height = DuelBalance.ARENA_HEIGHT

    /** Tu mascota que lucha ahora (cambia cuando cae y sale la siguiente del equipo). */
    var player = withBeta(DuelFlyer(player, DuelSide.Player, width * 0.25, height * 0.5))
        private set

    /** Las de tu equipo que esperan su turno, en orden. */
    private val waiting = ArrayDeque(reserves)
    val reservesLeft: List<DuelFighter> get() = waiting.toList()

    /** Campaña Beta: las que han luchado y esperan, tal como estaban al dejar la arena (por id). */
    private val bench = HashMap<String, DuelFlyer>()

    /** [f], uno de tu equipo, con las mejoras compradas y lo que dan las cartas de la campaña Beta (en los demás combates, igual). */
    private fun withBeta(f: DuelFlyer): DuelFlyer = f.also {
        if (beta == null) return@also
        it.upgrades = beta.boughtBy(it.fighter.petId)
        it.resistance += beta.resistance
    }

    /** El pájaro de [fighter] que sale a la arena: como la dejó, si ya había luchado, o nuevo. */
    private fun flyerOf(fighter: DuelFighter): DuelFlyer =
        fighter.petId?.let(bench::remove)?.also { it.x = width * 0.25; it.y = height * 0.5 }
            ?: withBeta(DuelFlyer(fighter, DuelSide.Player, width * 0.25, height * 0.5))

    /** Golpes de las de tu equipo que ya han caído. */
    private var retiredHits = 0

    /** Golpes que ha dado todo tu equipo (las que han caído y la de ahora). */
    val teamHits: Int get() = retiredHits + player.hitsLanded

    /** Mascotas de tu equipo que han salido a luchar (sus ids, en orden): las que han jugado. */
    val fought: MutableList<String> = listOfNotNull(this.player.fighter.petId).toMutableList()
    /** Los rivales de la oleada de ahora (los que caen se quitan). */
    val opponents: MutableList<DuelFlyer> = spawn(waves.first())

    init {
        // Señuelo: lo que lleva cada uno de la primera oleada (en el orden de DecoyRun.fighters).
        decoyRun?.let { run -> opponents.forEachIndexed { i, o -> run.wave.decoys.getOrNull(i)?.let { run.states[o] = decoyState(it) } } }
        decoyRun?.let(::countDecoyPlayer)
    }

    /** Oleadas que faltan por salir (sin contar la de ahora). */
    private val pendingWaves = ArrayDeque(waves.drop(1))

    /** Todos los rivales de todas las oleadas (para cargar sus dibujos al empezar). */
    val allOpponentFighters: List<DuelFighter> = waves.flatten()

    /** Número total de oleadas y la que va ahora (desde 1). */
    val waveCount = waves.size
    var wave = 1
        private set

    /** El último rival que quedaba en pie (para el cartel y la ficha cuando ya no queda ninguno). */
    private var lastOpponent: DuelFlyer = opponents.first()

    /** El rival principal: el primero que sigue en pie de la oleada de ahora. */
    val opponent: DuelFlyer get() = opponents.firstOrNull { it.alive } ?: lastOpponent

    val flyers get() = listOf(player) + opponents

    /**
     * Aviso de cada golpe que llega a un pájaro (de cualquiera): la habilidad y su elemento (el del
     * pájaro si no tiene), para su sonido. Al lanzar no suena nada (salen demasiados ataques y se
     * confunden); y la misma habilidad no vuelve a avisar hasta pasados IMPACT_SOUND_GAP segundos,
     * para que los golpes en área o seguidos no se amontonen.
     */
    var onImpact: ((PetSkillEntity, PetElement) -> Unit)? = null
    private val lastImpactSound = mutableMapOf<String, Double>()

    /** Coloca a los rivales de una oleada a la derecha, repartidos en alto. */
    private fun spawn(wave: List<DuelFighter>): MutableList<DuelFlyer> =
        wave.mapIndexed { i, fighter ->
            DuelFlyer(fighter, DuelSide.Opponent, width * 0.75, height * (i + 1) / (wave.size + 1))
        }.toMutableList()

    /** Los enemigos de un bando: los rivales en pie para el jugador, o el jugador para los rivales. */
    fun enemiesOf(side: DuelSide): List<DuelFlyer> =
        // Señuelo: a la sombra escondida no se le puede dar.
        if (side == DuelSide.Player) opponents.filter { it.alive && decoyRun?.states?.get(it)?.hidden != true } else listOf(player)

    /** Radio de golpe de [f]: el de un pájaro normal por su tamaño (los señuelos, algo mayor: DecoyRules.HITBOX_FACTOR). */
    fun hitRadiusOf(f: DuelFlyer): Double =
        hitRadius * f.fighter.sizeFactor * (if (f.fighter.decoy) DecoyRules.HITBOX_FACTOR else 1.0)

    /** El primer enemigo de [side] al que toca algo en ([x], [y]) de radio [extra] (cuenta su radio de golpe). */
    private fun enemyAt(side: DuelSide, x: Double, y: Double, extra: Double): DuelFlyer? =
        enemiesOf(side).firstOrNull { hypot(it.x - x, it.y - y) <= hitRadiusOf(it) + extra }

    val shots = mutableListOf<DuelShot>()
    val effects = mutableListOf<DuelEffect>()

    // Lo que dejan en la arena las habilidades especiales.
    val purgatories = mutableListOf<DuelPurgatory>()

    /** Láseres de la Lanza de luz que aún no han disparado su rayo. */
    val aimLasers = mutableListOf<DuelAimLaser>()

    /** Zonas de fuego que deja el Láser de calor al chocar con el borde. */
    val fireZones = mutableListOf<DuelFireZone>()

    /** Brumas de la mejora de Bruma: duran todo el combate (también entre oleadas y relevos). */
    val mists = mutableListOf<DuelMist>()

    /** Zonas de la Réplica de las activas 5: duran todo el combate, como las Brumas. */
    val zones = mutableListOf<DuelZone>()

    /** Enemigos marcados (mejora Marcar) a la espera del segundo lanzamiento. */
    val marks = mutableListOf<DuelMark>()
    val iceBolts = mutableListOf<DuelIceBolt>()
    val meteors = mutableListOf<DuelMeteor>()
    val chainBolts = mutableListOf<DuelChainBolt>()
    val chainLines = mutableListOf<DuelChainLine>()
    /** Pájaros oscuros que rebotan por la arena (salen de los enemigos marcados por la oscuridad). */
    val darkBirds = mutableListOf<DuelDarkBird>()

    /** Ejércitos espectrales que aún están soltando sus pájaros oscuros. */
    val armies = mutableListOf<DuelSpectralArmy>()

    /** Tornados (aire, especial) que atraen al rival a su centro. */
    val tornadoes = mutableListOf<DuelTornado>()

    /** Golpes en área (activas de nivel 5 sin lógica propia) que aún no han caído. */
    val blasts = mutableListOf<DuelBlast>()

    /** Conos (activas de nivel 4) que se están lanzando ahora. */
    val cones = mutableListOf<DuelCone>()

    /** Segundos de combate (también para animar). */
    var time = 0.0
        private set

    /** El ganador, en cuanto uno se queda sin vida; mientras tanto, null. */
    var winner: DuelSide? = null
        private set

    val finished get() = winner != null

    /** Estadísticas de cada bando para el resumen del final. */
    val playerStats = DuelSideStats()
    val opponentStats = DuelSideStats()

    /** Segundos que ha durado el combate entero (todas las oleadas). */
    var totalFightSeconds = 0.0
        private set

    fun statsOf(side: DuelSide) = if (side == DuelSide.Player) playerStats else opponentStats

    /**
     * Segundos de lucha de la oleada de ahora (todo el duelo, si no hay oleadas): al llegar a
     * DuelBalance.FIGHT_TIME_LIMIT_SECONDS se acaba el combate y gana el que más vida tenga. También
     * es el reloj del frenesí (la gracia, ver [graceLeft]).
     */
    var fightClock = 0.0
        private set

    /** Segundos que quedan antes de que se acabe el tiempo. */
    val timeLeft: Double get() = max(0.0, DuelBalance.FIGHT_TIME_LIMIT_SECONDS - fightClock)

    init {
        // Salen hacia el centro, en una diagonal al azar, cada uno a su velocidad.
        launch(this.player, towardsRight = true)
        this.player.cooldown = DuelBalance.FIRST_SHOT_DELAY + random.nextDouble(0.0, 0.6)
        this.player.manualCooldown = DuelBalance.FIRST_SHOT_DELAY
        opponents.forEach(::startOpponent)
    }

    /** Un rival que sale a la arena: hacia el centro, con su primer ataque al cabo de un rato. */
    private fun startOpponent(f: DuelFlyer) {
        launch(f, towardsRight = false)
        f.cooldown = DuelBalance.FIRST_SHOT_DELAY + random.nextDouble(0.0, 0.6)
        f.manualCooldown = DuelBalance.FIRST_SHOT_DELAY + random.nextDouble(0.0, DuelBalance.OPPONENT_MANUAL_MAX_DELAY)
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
        // El toque helado y el vampirismo empiezan con todos sus virotes girando. Va aquí, después de [birdSize]:
        // un bloque init anterior los colocaría con el tamaño aún sin inicializar (0).
        for (f in flyers) for (skill in f.skills) {
            val bolts = skill.special.orbitingBolts ?: continue
            repeat(bolts) { addIceBolt(f, bolts, skill) }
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

    /** Combate de prácticas (tutorial): nadie pierde vida del todo, no corre el tiempo ni hay frenesí. */
    var practice = false

    fun update(dt: Double) {
        if (dt <= 0.0) return
        time += dt
        if (practice) {
            flyers.forEach { it.health = it.maxHealth }
            fightClock = 0.0
        }
        effects.forEach { it.age += dt }
        effects.removeAll { it.age >= it.life }
        if (finished) return
        if (beta != null) {
            // Entre oleadas, la arena espera a que el jugador pida la siguiente.
            if (beta.phase == BetaRun.Phase.Pause) {
                if (beta.wantsNext) nextBetaWave(beta)
                return
            }
            player.decoySpeed = beta.flight
            player.decoyAttackRate = beta.attackRate
        }
        fightClock += dt
        totalFightSeconds += dt
        // Vida de cada pájaro al empezar el paso, para medir al final el daño y la curación.
        val before = flyers.associateWith { max(0.0, it.health) }

        // En el señuelo no hay frenesí.
        if (decoyRun == null) growFrenzy(dt)
        val escaping = decoyRun?.phase == DecoyRun.Phase.Escaping
        updateMists(dt)
        updateZones(dt)
        for (f in flyers) {
            if (escaping && f.side == DuelSide.Opponent) {
                // Los señuelos que quedan salen en línea recta de la pantalla, sin rebotar.
                f.x += f.vx * dt
                f.y += f.vy * dt
                tickStatus(f, dt)
                continue
            }
            // Paralizado, lanzando un cono o justo después de chocar, se queda quieto.
            if (!f.isParalyzed && !f.isCasting && f.bumpLeft <= 0.0) fly(f, dt)
            recoil(f, dt)
            tickStatus(f, dt)
        }
        bumpCollisions()
        for (f in flyers) {
            // Megalochispa: mientras su rayo no ha llegado a su dueño, su recarga no corre.
            if (!rayOut(f, f.manualSkill)) f.manualCooldown = max(0.0, f.manualCooldown - dt * f.decoyAttackRate)
            if (f.isParalyzed) continue // paralizado: tampoco ataca
            // Señuelo: entre oleadas y mientras huyen, no se ataca.
            if (decoyRun != null && decoyRun.phase != DecoyRun.Phase.Fighting) continue
            if (!rayOut(f, f.autoSkill)) f.cooldown -= dt * f.decoyAttackRate
            val auto = f.autoSkill ?: continue // sin automática (la única está como manual)
            if (f.cooldown <= 0.0) {
                val interval = f.autoInterval
                if (interval == null) {
                    f.cooldown = Double.MAX_VALUE // agotado: no dispara
                } else {
                    val target = other(f)
                    attack(f, auto, target.x, target.y)
                    f.cooldown = interval
                    coolManual(f, interval)
                }
            }
        }
        // Los rivales lanzan su manual con reglas simples: en cuanto la tienen lista, hacia donde
        // está tu pájaro; el cono, solo si tu pájaro está a su alcance.
        for (o in opponents.toList()) if (o.alive && wantsManual(o, player)) useManual(o, player.x, player.y)
        // En las simulaciones, tu pájaro la lanza con la misma IA ([playerManualAi]).
        if (playerManualAi && player.alive) {
            opponents.firstOrNull { it.alive }?.let { t -> if (wantsManual(player, t)) useManual(player, t.x, t.y) }
        } else if (autoAttack && player.alive && (decoyRun == null || decoyRun.phase == DecoyRun.Phase.Fighting)) {
            // Ataque automático: también la manual se lanza sola, al rival más cercano (en el señuelo, solo durante la oleada).
            other(player).let { t -> if (t.alive && wantsManual(player, t)) useManual(player, t.x, t.y) }
        }
        // Las placas de las auras atrapan lo que les llega antes de que se mueva y golpee.
        auraCatches()
        moveShots(dt)
        updatePurgatories(dt)
        updateFireZones(dt)
        updateAimLasers(dt)
        updateIceBolts(dt)
        updateMeteors(dt)
        updateChains(dt)
        updateAuras(dt)
        updateArmies(dt)
        updateDarkBirds(dt)
        updateTornadoes(dt)
        updateReplicas(dt)
        updateBlasts(dt)
        updateMarks(dt)
        updateCones(dt)
        breakWithShots()
        breakWithCones()
        for ((f, health) in before) {
            val change = max(0.0, f.health) - health
            if (change > 0.0) statsOf(f.side).healed += change
            if (change < 0.0) statsOf(rivalOf(f.side)).damageDealt -= change
            if (health > 0.0 && !f.alive) statsOf(rivalOf(f.side)).knockouts++
        }
        if (decoyRun != null) updateDecoys(decoyRun, dt) else checkWinner()
    }

    /** Segundos que quedan de la oleada del señuelo. */
    val decoyTimeLeft: Double get() = max(0.0, (decoyRun?.wave?.seconds ?: 0.0) - fightClock)

    /** Hoja de dibujo del señuelo [f] ahora (la del tipo que se ve con sus capas); null si no es un señuelo. */
    fun decoySheetOf(f: DuelFlyer): String? = decoyRun?.states?.get(f)?.shown(ceil(f.health - 1e-9).toInt())?.sheet

    /** Lo que lleva un señuelo nuevo de [spec], con el reloj desfasado al azar (no se esconden todas a la vez). */
    private fun decoyState(spec: DecoySpec) = DecoyRun.DecoyState(spec.kind, spec.layers).apply {
        clock = random.nextDouble(0.0, DecoyRun.SHADOW_CYCLE)
        nextTrick = random.nextDouble(0.0, DecoyRun.ZIGZAG_EVERY)
    }

    /**
     * Saca señuelos de [specs] (con la velocidad de la oleada): repartidos en alto a la derecha o,
     * con ([x], [y]), alrededor de ese punto (los que suelta el nido o el gran señuelo).
     */
    private fun spawnDecoys(run: DecoyRun, specs: List<DecoySpec>, x: Double? = null, y: Double? = null): List<DuelFlyer> =
        specs.mapIndexed { i, spec ->
            val px = x?.let { it + random.nextDouble(-0.5, 0.5) * birdSize } ?: (width * 0.75)
            val py = y?.let { it + random.nextDouble(-0.5, 0.5) * birdSize } ?: (height * (i + 1) / (specs.size + 1))
            DuelFlyer(run.decoyFor(spec, run.wave.speed), DuelSide.Opponent, px, py).also {
                clampInside(it)
                startOpponent(it)
                run.states[it] = decoyState(spec)
            }
        }

    /**
     * Un golpe de [element] con [skill] a un señuelo: según su tipo (el que se ve con sus capas) le
     * quita 1 capa o 2 si es débil (3 con Afilado). Si resiste, solo acierta la mitad de las veces
     * (DecoyRules.RESISTED_HIT_CHANCE) y, a algunos, el golpe fallado los acelera. La luz deja a la
     * sombra a la vista.
     */
    private fun decoyHit(run: DecoyRun, target: DuelFlyer, skill: PetSkillEntity, element: PetElement) {
        val st = run.states[target]
        val layersLeft = ceil(target.health - 1e-9).toInt()
        val kind = st?.shown(layersLeft) ?: DecoyKind.wood
        if (element == PetElement.light && st != null) st.revealed = true
        val reaction = kind.reactionTo(element, skill.range?.takeIf { !it.isPassive })
        if (reaction.resists && random.nextDouble() >= DecoyRules.RESISTED_HIT_CHANCE) {
            if (reaction == DecoyReaction.Hasted) {
                st?.hasteLeft = DecoyRun.HASTE_SECONDS
                decoyText(target, "¡Más rápido!", 0xFFFF7A3AL)
            } else {
                decoyText(target, "Resiste", 0xFFB8B8B8L)
            }
            return
        }
        if (reaction == DecoyReaction.Weak) decoyText(target, "¡Eficaz!", 0xFFFFA43AL)
        target.health -= min(DecoyRules.layersFor(reaction, run.has(DecoyCard.sharpen)), layersLeft)
        target.flash = DuelBalance.HURT_FLASH
    }

    private fun decoyText(target: DuelFlyer, text: String, color: Long) {
        effects += DuelEffect(DuelEffect.Kind.DamageText, target.x, target.y, text = text, color = color)
    }

    /** Señuelo: la mascota que lucha ahora cuenta como participante (aunque aún no haya derribado ninguno). */
    private fun countDecoyPlayer(run: DecoyRun) {
        player.fighter.petId?.let { run.downedBy[it] = run.downedBy[it] ?: 0 }
    }

    /**
     * El jugador deja la partida del señuelo: se acaba aquí, con todo lo conseguido hasta ahora.
     */
    fun stopDecoy() {
        val run = decoyRun ?: return
        if (run.phase != DecoyRun.Phase.Over) endDecoy(run)
    }

    /** Se acaba la partida del señuelo (no la "pierde" tu pájaro: el resumen es el del señuelo). */
    private fun endDecoy(run: DecoyRun) {
        run.phase = DecoyRun.Phase.Over
        winner = DuelSide.Player
        clearArena()
    }

    /** Oleada del señuelo superada o aguantada: a la pausa o, si era la última del reto diario, al final. */
    private fun decoyWaveDone(run: DecoyRun) {
        run.wavesCleared++
        if (run.daily && run.wavesCleared >= run.goal) endDecoy(run) else toDecoyPause(run)
    }

    /**
     * Entre oleadas del señuelo, cambia las habilidades de tu pájaro o el pájaro entero: sale [fighter]
     * en el mismo sitio y con el mismo rumbo, listo para atacar. Lo lanzado antes se va de la arena.
     */
    fun decoySwapPlayer(fighter: DuelFighter) {
        if (decoyRun == null || decoyRun.phase == DecoyRun.Phase.Over) return
        clearPlayerAttacks()
        val old = player
        destination = null
        player = DuelFlyer(fighter, DuelSide.Player, old.x, old.y).apply {
            vx = old.vx
            vy = old.vy
            facingRight = old.facingRight
            hitsLanded = old.hitsLanded
        }
        player.cooldown = DuelBalance.FIRST_SHOT_DELAY
        player.manualCooldown = 0.0
        applySlotPreference(player)
        for (skill in player.fighter.skills) {
            val bolts = skill.special.orbitingBolts ?: continue
            repeat(bolts) { addIceBolt(player, bolts, skill) }
        }
    }

    /** Quita de la arena todo lo que ha lanzado tu pájaro. */
    private fun clearPlayerAttacks() {
        val mine = DuelSide.Player
        shots.removeAll { it.owner == mine }
        purgatories.removeAll { it.owner == mine }
        fireZones.removeAll { it.owner == mine }
        aimLasers.removeAll { it.owner == mine }
        iceBolts.removeAll { it.owner == mine }
        meteors.removeAll { it.owner == mine }
        chainBolts.removeAll { it.owner == mine }
        chainLines.removeAll { it.owner == mine }
        armies.removeAll { it.owner == mine }
        darkBirds.removeAll { it.owner == mine }
        tornadoes.removeAll { it.owner == mine }
        blasts.removeAll { it.owner == mine }
        marks.removeAll { it.owner == mine }
        cones.removeAll { it.owner == mine }
        replicas.clear()
    }

    /**
     * El señuelo ([decoyRun]) en cada paso: lo propio de cada tipo (brasas, quiebros, el gran
     * señuelo que suelta otros), el viento, las placas de hielo y las brasas, los derribados (con lo
     * que dejan) y las fases: oleada superada → pausa; se acaba el tiempo → huida (quita vidas) →
     * pausa o, sin vidas, final; y de la pausa a la siguiente oleada cuando lo pide el jugador.
     */
    private fun updateDecoys(run: DecoyRun, dt: Double) {
        val fighting = run.phase == DecoyRun.Phase.Fighting
        val spawned = mutableListOf<DuelFlyer>()
        for (o in opponents) {
            val st = run.states[o] ?: continue
            st.clock += dt
            st.hasteLeft = max(0.0, st.hasteLeft - dt)
            o.decoySpeed = if (st.hasteLeft > 0.0) DecoyRun.HASTE_FACTOR else 1.0
            if (!fighting || !o.alive) continue
            st.nextTrick -= dt
            if (st.nextTrick <= 0.0) when (st.kind) {
                DecoyKind.flame -> {
                    run.hazards += DecoyRun.Hazard(DecoyRun.Hazard.Kind.Ember, o.x, o.y, DecoyRun.EMBER_SECONDS)
                    st.nextTrick = DecoyRun.EMBER_EVERY
                }
                DecoyKind.paper -> {
                    // Quiebro: gira al azar sin cambiar de velocidad.
                    val speed = hypot(o.vx, o.vy)
                    val angle = atan2(o.vy, o.vx) + random.nextDouble(-DecoyRun.ZIGZAG_ANGLE, DecoyRun.ZIGZAG_ANGLE)
                    o.vx = cos(angle) * speed
                    o.vy = sin(angle) * speed
                    st.nextTrick = DecoyRun.ZIGZAG_EVERY
                }
                else -> st.nextTrick = Double.MAX_VALUE
            }
            if (st.kind == DecoyKind.boss) {
                // Cada BOSS_DROP_EVERY capas perdidas suelta señuelos de los tipos de la oleada.
                val lost = st.maxLayers - ceil(o.health - 1e-9).toInt()
                val pool = run.wave.kinds.filter { it != DecoyKind.boss }.ifEmpty { listOf(DecoyKind.wood) }
                while (lost >= (st.drops + 1) * DecoyRules.BOSS_DROP_EVERY) {
                    st.drops++
                    spawned += spawnDecoys(run, List(DecoyRules.BOSS_DROP_COUNT) { DecoySpec(pool[random.nextInt(pool.size)]) }, o.x, o.y)
                }
            }
        }
        // Viento: todo deriva hacia un lado (los pájaros y lo que vuela).
        if (fighting && run.wind != 0.0) {
            for (f in flyers) {
                f.x += run.wind * dt
                clampInside(f)
            }
            for (s in shots) s.x += run.wind * dt
        }
        // Placas de hielo y brasas: se apagan solas; tu pájaro, al pisarlas, se frena o se le enfrían las habilidades.
        run.hazards.forEach { it.left -= dt }
        run.hazards.removeAll { it.left <= 0.0 }
        run.iceSlowLeft = max(0.0, run.iceSlowLeft - dt)
        run.emberLeft = max(0.0, run.emberLeft - dt)
        if (fighting) {
            for (h in run.hazards) {
                val radius = birdSize * (if (h.kind == DecoyRun.Hazard.Kind.Ice) DecoyRun.ICE_PLATE_RADIUS else DecoyRun.EMBER_RADIUS)
                if (hypot(player.x - h.x, player.y - h.y) > radius + hitRadius * 0.5) continue
                if (h.kind == DecoyRun.Hazard.Kind.Ice) run.iceSlowLeft = DecoyRun.ICE_SLOW_SECONDS
                else run.emberLeft = DecoyRun.EMBER_COOL_SECONDS
            }
        }
        player.decoySpeed = run.flightBonus * (if (run.iceSlowLeft > 0.0) 1 - DecoyRun.ICE_SLOW else 1.0)
        player.decoyAttackRate = run.attackBonus * (if (run.emberLeft > 0.0) 1 - DecoyRun.EMBER_COOL else 1.0)

        // Los derribados: lo que dejan (placa de hielo, los pequeños del nido, la metralla).
        val fallen = opponents.filter { !it.alive }
        for (d in fallen) {
            run.downed++
            player.fighter.petId?.let { run.downedBy[it] = (run.downedBy[it] ?: 0) + 1 }
            effects += DuelEffect(DuelEffect.Kind.Impact, d.x, d.y, side = DuelSide.Player, scale = 1.6)
            lastOpponent = d
            when (run.states.remove(d)?.kind) {
                DecoyKind.ice -> run.hazards += DecoyRun.Hazard(DecoyRun.Hazard.Kind.Ice, d.x, d.y, DecoyRun.ICE_PLATE_SECONDS)
                DecoyKind.nest -> spawned += spawnDecoys(
                    run, List(DecoyRules.NEST_CHICKS) { DecoySpec(DecoyKind.wood, 1, DecoyRules.NEST_CHICK_SIZE) }, d.x, d.y,
                )
                else -> Unit
            }
            if (run.has(DecoyCard.shrapnel)) {
                for (o in opponents) {
                    if (!o.alive || o in fallen || hypot(o.x - d.x, o.y - d.y) > birdSize * DecoyRun.SHRAPNEL_RADIUS) continue
                    o.health -= 1.0
                    o.flash = DuelBalance.HURT_FLASH
                }
            }
        }
        opponents.removeAll(fallen)
        opponents += spawned

        when (run.phase) {
            DecoyRun.Phase.Fighting -> when {
                opponents.isEmpty() -> {
                    val gained = DecoyRules.livesForClearing(run.level, run.wave.modifier)
                    run.lives += gained
                    run.lastGained = gained
                    run.lastLost = 0
                    decoyWaveDone(run)
                }
                fightClock >= run.wave.seconds -> {
                    run.phase = DecoyRun.Phase.Escaping
                    run.timer = DecoyRules.ESCAPE_SECONDS
                    var lost = 0
                    // Cada uno huye alejándose del centro, lo bastante rápido para salir a tiempo, y quita sus vidas.
                    val speed = width / DecoyRules.ESCAPE_SECONDS
                    for (o in opponents) {
                        val kind = run.states[o]?.kind ?: DecoyKind.wood
                        val cost = DecoyRules.escapeCost(kind, ceil(o.health - 1e-9).toInt(), run.has(DecoyCard.doubleEdge))
                        lost += cost
                        effects += DuelEffect(DuelEffect.Kind.DamageText, o.x, o.y, text = "−$cost ♥")
                        var dx = o.x - width / 2
                        var dy = o.y - height / 2
                        val d = hypot(dx, dy)
                        if (d < 1e-6) { dx = 1.0; dy = 0.0 } else { dx /= d; dy /= d }
                        o.vx = dx * speed
                        o.vy = dy * speed
                        if (abs(o.vx) > 1e-6) o.facingRight = o.vx > 0
                    }
                    run.lives = max(0, run.lives - lost)
                    run.lastLost = lost
                    run.lastGained = 0
                }
            }
            DecoyRun.Phase.Escaping -> {
                run.timer -= dt
                if (run.timer <= 0.0) {
                    opponents.firstOrNull()?.let { lastOpponent = it }
                    opponents.clear()
                    run.states.clear()
                    // Aguantada con vidas: cuenta como pasada y sigue.
                    if (run.lives <= 0) endDecoy(run) else decoyWaveDone(run)
                }
            }
            DecoyRun.Phase.Pause -> if (run.wantsNext) {
                run.wantsNext = false
                run.advance()
                countDecoyPlayer(run)
                opponents.clear()
                run.states.clear()
                opponents += spawnDecoys(run, run.wave.decoys)
                wave++
                fightClock = 0.0
                run.wind = if (run.wave.modifier == DecoyModifier.wind) {
                    height * DecoyRun.WIND_FRACTION * (if (random.nextBoolean()) 1 else -1)
                } else 0.0
                run.phase = DecoyRun.Phase.Fighting
            }
            DecoyRun.Phase.Over -> Unit
        }
    }

    /** Pasa a la pausa entre oleadas: limpia la arena y, si toca, saca las cartas para elegir una. */
    private fun toDecoyPause(run: DecoyRun) {
        run.phase = DecoyRun.Phase.Pause
        run.hazards.clear()
        run.iceSlowLeft = 0.0
        run.emberLeft = 0.0
        run.wind = 0.0
        clearPlayerAttacks()
        if (DecoyRules.cardAfter(run.round)) run.cardChoices = DecoyRules.cardChoices(run.cards, run.random)
    }

    private fun rivalOf(side: DuelSide) = if (side == DuelSide.Player) DuelSide.Opponent else DuelSide.Player

    companion object {
        /**
         * Lado del pájaro (unidades) para una pantalla de [pixelsPerUnit] píxeles por unidad: el
         * de su hoja a escala 1:1 ([framePixels] px), que es lo más grande que se ve nítido, sin
         * pasar de DuelBalance.MAX_BIRD_SIZE.
         */
        fun birdSizeFor(pixelsPerUnit: Double, framePixels: Int): Double =
            if (pixelsPerUnit <= 0.0) DuelBalance.DEFAULT_BIRD_SIZE
            else min(DuelBalance.MAX_BIRD_SIZE, framePixels / pixelsPerUnit)

        /** Segundos mínimos entre dos sonidos de golpe de la misma habilidad (ver [onImpact]). */
        private const val IMPACT_SOUND_GAP = 0.12

        /** La parálisis de la electricidad (la de su básica): la de la Estática y la Velocidad del rayo II. */
        private val ELECTRIC_PARALYSIS = (PetSkillsCatalog.electricBolt.effect as? ParalyzeEffect)?.seconds ?: 0.0
    }

    /** El enemigo de [f]: el jugador para los rivales; para el jugador, el rival en pie más cercano. */
    fun other(f: DuelFlyer): DuelFlyer =
        if (f.side == DuelSide.Opponent) player
        else opponents.filter { it.alive }.minByOrNull { hypot(it.x - f.x, it.y - f.y) } ?: opponent

    fun flyer(side: DuelSide) = if (side == DuelSide.Player) player else opponent

    /**
     * Si tu pájaro se mueve a mano (tocando la arena) en vez de volar solo. En manual va hasta el
     * último punto tocado ([flyTo]) y se queda quieto en él. Al volver a automático sigue con la velocidad que llevaba
     * antes de pasar a manual. Vale también para las mascotas del equipo que salen después.
     */
    var manualMovement = false

    /** El punto al que vuela tu pájaro con el movimiento manual (unidades de arena); null: quieto. */
    var destination: Pair<Double, Double>? = null
        private set

    /**
     * Con el movimiento manual, tu pájaro vuela hasta ([x], [y]) (unidades de arena; pegado al borde, lo más cerca que
     * cabe). Devuelve si va: volando solo o con el duelo acabado, no.
     */
    fun flyTo(x: Double, y: Double): Boolean {
        if (!manualMovement || finished) return false
        val m = edgeMargin
        destination = x.coerceIn(m, max(m, width - m)) to y.coerceIn(m, max(m, height - m))
        return true
    }

    /**
     * Pone el modo elegido en la barra lateral ([CombatMode]): qué hace solo tu pájaro y qué hace al tocar la arena
     * ([tap]). Al cambiar, se queda quieto hasta que se toque. Si se ataca a mano y solo lleva una activa, es la manual.
     */
    fun setMode(mode: CombatMode) {
        manualMovement = mode.manualMovement
        autoAttack = mode.autoAttack
        onlySkillManual = !mode.autoAttack
        destination = null
        applySlotPreference(player)
    }

    /** El jugador toca la arena en ([x], [y]): lo que lleva a mano, moverse ([flyTo]) o atacar ([tapManual]). Devuelve si ha hecho algo. */
    fun tap(x: Double, y: Double): Boolean = if (beta?.phase == BetaRun.Phase.Pause) false else if (manualMovement) flyTo(x, y) else tapManual(x, y)

    /** Si la única activa de tu pájaro se lanza tocando ([setMode]). Sin elegir modo, se lanza sola. */
    private var onlySkillManual = false

    /**
     * Si la primera habilidad (la del hueco 1, la automática de partida) va como **manual** y la
     * segunda como automática. Por defecto, no (la 1 automática y la 2 manual). Se aplica a tu
     * pájaro de ahora y a los del equipo que salen después; solo si lleva las dos.
     */
    var firstSlotManual = false
        set(value) {
            field = value
            applySlotPreference(player)
        }

    /** Pone en [f] como manual la habilidad que diga [firstSlotManual] (si lleva las dos); con una sola, según [onlySkillManual]. */
    private fun applySlotPreference(f: DuelFlyer) {
        val first = f.fighter.autoSkill ?: return
        val second = f.fighter.manualSkill?.takeIf { it != first }
        if (second == null) {
            if (onlySkillManual && f.manualSkill == null) f.selectManual(first)
            return
        }
        val wanted = if (firstSlotManual) first else second
        if (f.manualSkill != wanted) f.selectManual(wanted)
    }

    /** Si la primera habilidad de tu pájaro de ahora es la manual (con las dos equipadas). */
    val playerFirstSlotManual: Boolean
        get() = player.fighter.autoSkill.let { it != null && it == player.manualSkill && player.autoSkill != null }

    /**
     * Avanza en línea recta; al tocar un borde rebota y cambia un poco de velocidad. Hechizado
     * (Encanto carmesí), antes gira hacia quien lo hechizó, sin cambiar de velocidad. Tu pájaro
     * con el movimiento manual ([manualMovement]) va al punto tocado (hechizado o distraído por las
     * Mariposas, no; luego sigue hacia él).
     */
    private fun fly(f: DuelFlyer, dt: Double) {
        if (manualMovement && f === player && !f.isCharmed && f.distractedLeft <= 0.0) {
            steerFly(f, dt)
            return
        }
        f.charmedBy?.takeIf { f.isCharmed }?.let { charmer ->
            val dx = charmer.x - f.x
            val dy = charmer.y - f.y
            val distance = hypot(dx, dy)
            if (distance > 1e-6) {
                val speed = hypot(f.vx, f.vy)
                f.vx = dx / distance * speed
                f.vy = dy / distance * speed
            }
        }
        // La prisa del aire le hace volar más rápido (sin tocar la velocidad guardada, que sigue
        // acotada en los rebotes).
        val factor = f.currentFlightFactor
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
     * Un paso del movimiento manual de [f]: hacia [destination], a DuelBalance.MANUAL_FLIGHT_SPEED
     * por su factor de vuelo; al llegar se queda quieto. No toca su velocidad guardada
     * ([DuelFlyer.vx], [DuelFlyer.vy]), que sigue usando el Purgatorio y con la que
     * vuelve a volar en automático.
     */
    private fun steerFly(f: DuelFlyer, dt: Double) {
        val (x, y) = destination ?: return
        val dx = x - f.x
        val dy = y - f.y
        val distance = hypot(dx, dy)
        val step = DuelBalance.MANUAL_FLIGHT_SPEED * f.currentFlightFactor * dt
        if (abs(dx) > 1.0) f.facingRight = dx > 0
        if (step >= distance) {
            f.x = x
            f.y = y
            destination = null
        } else {
            f.x += dx / distance * step
            f.y += dy / distance * step
        }
        clampInside(f)
    }

    /** Un paso del retroceso del aire de [f] (ver DuelFlyer.recoilLeft): se mueve aunque esté parado. */
    private fun recoil(f: DuelFlyer, dt: Double) {
        if (f.recoilLeft <= 0.0) return
        val step = min(dt, f.recoilLeft)
        f.x += f.recoilVx * step
        f.y += f.recoilVy * step
        f.recoilLeft -= step
        clampInside(f)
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
        f.decoyGrace = max(0.0, f.decoyGrace - dt)
        if (f.darkMark > 0.0) {
            f.darkMark = max(0.0, f.darkMark - dt)
            // Se acaba la marca de oscuridad: recupera la confianza que le quitó.
            if (f.darkMark == 0.0) {
                f.confidence += f.darkLoss
                f.darkLoss = 0.0
            }
        }
        f.auraCooldown = max(0.0, f.auraCooldown - dt)
        f.prismLeft = max(0.0, f.prismLeft - dt)
        f.castingLeft = max(0.0, f.castingLeft - dt)
        f.bumpLeft = max(0.0, f.bumpLeft - dt)
        f.distractedLeft = max(0.0, f.distractedLeft - dt)
        f.lightningLeft = max(0.0, f.lightningLeft - dt)
        f.bumpCooldown = max(0.0, f.bumpCooldown - dt)
        if (f.isParalyzed) {
            f.paralyzedLeft = max(0.0, f.paralyzedLeft - dt)
            if (!f.isParalyzed) f.paralysis = null
        }
        if (f.isSlowed) f.slowLeft = max(0.0, f.slowLeft - dt)
        // El hechizo se acaba con el tiempo (y entonces sale despedido lejos de quien lo atraía) o
        // si quien lo lanzó ya no está en la arena.
        f.charmedBy?.let { charmer ->
            f.charmLeft = max(0.0, f.charmLeft - dt)
            when {
                !charmer.alive || charmer !in flyers -> breakCharm(f)
                f.charmLeft <= 0.0 -> {
                    releaseCharm(f, charmer)
                    breakCharm(f)
                }
            }
        }
        if (f.isBleeding) drainLife(f, dt)
        // Cada quemadura quema por su cuenta: se suman.
        val burns = f.burns.iterator()
        while (burns.hasNext()) {
            val b = burns.next()
            // Un tick cada DuelBalance.DOT_TICK_SECONDS (varios, si el paso es largo).
            b.nextTickIn -= dt
            while (b.nextTickIn <= 0.0 && b.ticksLeft > 0) {
                hurt(f, b.perTick)
                b.ticksLeft--
                b.nextTickIn += DuelBalance.DOT_TICK_SECONDS
            }
            if (b.ticksLeft <= 0) burns.remove()
        }
    }

    /**
     * El jugador toca la pantalla en ([x], [y]) (unidades de arena): si su habilidad manual está
     * lista, la lanza hacia ese punto. Devuelve si la ha lanzado.
     */
    fun tapManual(x: Double, y: Double): Boolean =
        // Con el ataque automático no se lanza a mano. Señuelo: entre oleadas y mientras huyen, tampoco.
        if (autoAttack || decoyRun != null && decoyRun.phase != DecoyRun.Phase.Fighting) false else useManual(player, x, y)

    /**
     * Si en las simulaciones tu pájaro lanza su manual solo, con la misma IA que el rival (y el
     * mismo retraso al azar). En el juego, false: la lanzas tú.
     */
    var playerManualAi = false

    /**
     * **Ataque automático** de tu pájaro ([setMode]): sus dos habilidades se lanzan
     * solas, cada una al recargarse (el cono, solo con el rival a su alcance). Apagado, la manual se lanza
     * tocando. Encendido, solo la de **más** enfriamiento pone en enfriamiento a la otra ([coolAuto], [coolManual]):
     * así ninguna se queda sin salir, estén en el hueco que estén. Apagado, la manual enfría a la otra, y no al revés.
     */
    var autoAttack = false

    /** La IA de la manual de [f] contra [target]: el cono solo si lo tiene a su alcance; las demás, siempre que estén listas. */
    private fun wantsManual(f: DuelFlyer, target: DuelFlyer): Boolean {
        val skill = f.manualSkill ?: return false
        if (skill.range != SkillRange.cone) return true
        val reach = birdSize * DuelBalance.CONE_LENGTH_FRACTION * ((skill.special as? ConeSpecial)?.lengthFactor ?: 1.0) + hitRadiusOf(target)
        return hypot(target.x - f.x, target.y - f.y) <= reach
    }

    /** [f] lanza su habilidad manual hacia ([x], [y]) si la tiene lista y no está paralizado. */
    private fun useManual(f: DuelFlyer, x: Double, y: Double): Boolean {
        val skill = f.manualSkill ?: return false
        val interval = f.manualInterval ?: return false
        if (finished || f.isParalyzed || !manualReady(f)) return false
        attack(f, skill, x, y)
        // El rival no la lanza siempre en el mismo instante en que la tiene lista.
        val delay = if (f.side == DuelSide.Opponent || playerManualAi) random.nextDouble(0.0, DuelBalance.OPPONENT_MANUAL_MAX_DELAY) else 0.0
        // El Vampirismo no tiene recarga: se lanza cuando hay virotes (los que haya).
        f.manualCooldown = if (skill.special is VampirismSkill) delay else interval + delay
        coolAuto(f)
        return true
    }

    /** Si [f] lanza solas sus dos habilidades: los rivales, siempre; tu pájaro, con el ataque automático (o en las simulaciones). */
    private fun firesAlone(f: DuelFlyer): Boolean = f.side == DuelSide.Opponent || autoAttack || playerManualAi

    /** Lo que tarda de verdad la manual de [f] en volver a estar lista: su recarga o, en el Vampirismo, lo que tarda en salir otro virote. */
    private fun manualRecharge(f: DuelFlyer): Double? {
        val interval = f.manualInterval ?: return null
        if (f.manualSkill?.special !is VampirismSkill) return interval
        return DuelBalance.BOLT_REGROW_SECONDS / f.attackSpeedRatio * f.cooldownFactorOf(f.manualSkill)
    }

    /**
     * [f] acaba de lanzar la manual: deja la automática en enfriamiento completo (empieza su recarga entera). Si la
     * lanza el jugador, siempre. Si se lanzan solas las dos ([firesAlone]), únicamente cuando la manual es la de más
     * enfriamiento: si no, la reiniciaría una y otra vez y no saldría nunca. Agotada, sigue sin disparar.
     */
    private fun coolAuto(f: DuelFlyer) {
        val autoInterval = f.autoInterval ?: return
        if (f.cooldown == Double.MAX_VALUE) return
        if (firesAlone(f) && (manualRecharge(f) ?: return) <= autoInterval) return
        f.cooldown = max(f.cooldown, autoInterval)
    }

    /**
     * [f] acaba de lanzar la automática, con [autoInterval] de recarga: si se lanzan solas las dos ([firesAlone]) y es la
     * de más enfriamiento, deja la manual en enfriamiento completo (al revés que [coolAuto]). Con la misma recarga, ninguna enfría a la otra.
     */
    private fun coolManual(f: DuelFlyer, autoInterval: Double) {
        if (!firesAlone(f)) return
        val recharge = manualRecharge(f) ?: return
        if (autoInterval > recharge) f.manualCooldown = max(f.manualCooldown, recharge)
    }

    /**
     * Lo que ensancha el impacto de [s]: los virotes de Vampirismo lanzados son más grandes; los
     * demás crecen con su tamaño (mejoras de tamaño y, en los de luz cargados, la absorción).
     */
    private fun shotExtraRadius(s: DuelShot): Double =
        if (s.skill.special is VampirismSkill) birdSize * DuelBalance.VAMPIRISM_BOLT_EXTRA_RADIUS_FRACTION
        else hitRadius * (s.hitSizeFactor * hitBoxOf(s.skill) * sandSize(s) - 1)

    /**
     * Arenal: cuánto se ha abierto la arena de [s] (0 al salir, 1 tras SandSkill.spreadBirds lados
     * de recorrido; [DuelShot.age] solo avanza mientras se mueve). 0 en los demás.
     */
    fun sandSpread(s: DuelShot): Double {
        val rules = s.skill.special as? SandSkill ?: return 0.0
        return (s.age * hypot(s.vx, s.vy) / (birdSize * rules.spreadBirds)).coerceIn(0.0, 1.0)
    }

    /** Arenal: lo que ha crecido la zona de golpe (y el dibujo) de [s], de × 1 a × SandSkill.maxSize. 1 en los demás. */
    fun sandSize(s: DuelShot): Double {
        val rules = s.skill.special as? SandSkill ?: return 1.0
        return 1 + (rules.maxSize - 1) * sandSpread(s)
    }

    /** Arenal: lo que queda del daño de [s], de × 1 a × SandSkill.minDamage. 1 en los demás. */
    private fun sandDamage(s: DuelShot): Double {
        val rules = s.skill.special as? SandSkill ?: return 1.0
        return 1 - (1 - rules.minDamage) * sandSpread(s)
    }

    /** Cuánto más grande golpea [skill] que su tamaño (la Pesadilla, DuelBalance.NIGHTMARE_HIT_SIZE_FACTOR). */
    private fun hitBoxOf(skill: PetSkillEntity): Double = skill.hitSize * when (val special = skill.special) {
        NightmareSkill -> DuelBalance.NIGHTMARE_HIT_SIZE_FACTOR
        // Los de corto alcance con movimiento propio: su zona de golpe (ShortShotSpecial.hitSize).
        is ShortShotSpecial -> special.hitSize
        else -> 1.0
    }

    /** Virotes que tiene girando ahora [f] con [skill] (Toque helado, Vampirismo). */
    private fun boltsReady(f: DuelFlyer, skill: PetSkillEntity): Int = iceBolts.count { it.owner == f.side && it.skill == skill }

    /**
     * Si [f] puede lanzar ya su habilidad manual. El Vampirismo, en cuanto tiene al menos un
     * virote girando (lanza los que haya); las demás, al acabar su recarga.
     */
    fun manualReady(f: DuelFlyer): Boolean {
        val skill = f.manualSkill ?: return false
        if (skill.special is VampirismSkill) return f.manualCooldown <= 0.0 && boltsReady(f, skill) > 0
        return f.manualReady
    }

    /** Cuánto se ha recargado la automática de [f] (0 recién lanzada, 1 a punto de salir). */
    fun autoReadyFraction(f: DuelFlyer): Double {
        val total = f.autoInterval ?: return 0.0
        return if (total <= 0.0) 1.0 else (1 - f.cooldown / total).coerceIn(0.0, 1.0)
    }

    /**
     * Cuánto le falta a la manual de [f] (0 recién lanzada, 1 lista). El Vampirismo está listo con
     * un virote girando; sin ninguno, va al ritmo al que vuelve el siguiente.
     */
    fun manualReadyFraction(f: DuelFlyer): Double {
        val skill = f.manualSkill ?: return 0.0
        if (skill.special !is VampirismSkill) return f.manualReadyFraction
        if (boltsReady(f, skill) > 0) return 1.0
        val regrow = if (f.attackSpeedRatio > 0.0) DuelBalance.BOLT_REGROW_SECONDS / f.attackSpeedRatio else return 0.0
        return (1 - f.boltRegrowIn / regrow).coerceIn(0.0, 1.0)
    }

    /**
     * Un ataque de [f] con [skill] apuntando a ([aimX], [aimY]): un disparo normal, el halo (que
     * no hace nada al lanzarse: golpea solo, ver [updateAuras]), un golpe en área o, si tiene
     * lógica propia, lo que haga la suya (ver docs/reglas-de-combate.md, sección 0).
     */
    private fun attack(f: DuelFlyer, skill: PetSkillEntity, aimX: Double, aimY: Double) {
        statsOf(f.side).attacks++
        // Crítico de la Pesadilla guardado: se gasta con este ataque, acierte o falle. Lo llevan
        // los disparos, rayos, áreas y conos que salgan ahora (ver [markCritical]).
        if (f.nightmareCrit) {
            f.nightmareCrit = false
            val before = listOf(shots.size, aimLasers.size, blasts.size, cones.size)
            launchAttack(f, skill, aimX, aimY)
            markCritical(before)
        } else {
            launchAttack(f, skill, aimX, aimY)
        }
        scheduleReplica(f, skill, aimX, aimY)
    }

    /**
     * Una réplica pendiente de la mejora de Réplica (SkillUpgrade.replica) de [flyer]: sale cuando
     * [left] llega a 0. [skill] es ya la copia (con la mitad de daño y, en las activas 4 y 5, de
     * tamaño). Las activas 1, 2 y 3 vuelven a disparar con [angle] desde donde esté el pájaro; las 4
     * y 5 repiten el lanzamiento en la misma zona: apuntando a ([aimX], [aimY]) desde ([originX], [originY]).
     */
    private class PendingReplica(
        var left: Double,
        val flyer: DuelFlyer,
        val skill: PetSkillEntity,
        val aimX: Double,
        val aimY: Double,
        val angle: Double,
        val originX: Double,
        val originY: Double,
    )

    private val replicas = mutableListOf<PendingReplica>()

    /** Ángulo del último disparo de [fire] (el segundo proyectil de la Réplica sale igual). */
    private var lastFireAngle = 0.0

    /**
     * Mejora de Réplica: tras lanzar [skill], con su probabilidad (SkillUpgrades.replicaChance), se
     * programa la réplica (SkillUpgrades.REPLICA_DELAY s después). Una réplica no tiene réplica propia
     * (la de las habilidades que ya replican, como la Torre de fuego, sí sale: es de la habilidad). Su daño y su
     * tamaño, SkillUpgrades.replicaPower (según la habilidad) y REPLICA_SIZE.
     */
    private fun scheduleReplica(f: DuelFlyer, skill: PetSkillEntity, aimX: Double, aimY: Double) {
        if (skill.power < 1.0 || skill.scale < 1.0) return
        val chance = SkillUpgrades.replicaChance(skill, f.upgradesOf(skill))
        if (chance <= 0.0 || random.nextDouble() >= chance) return
        val delay = SkillUpgrades.REPLICA_DELAY
        val copy = skill.replica(SkillUpgrades.replicaPower(skill), SkillUpgrades.REPLICA_SIZE)
        replicas += if (SkillUpgrades.isProjectile(skill)) {
            PendingReplica(delay, f, copy, aimX, aimY, lastFireAngle, f.x, f.y)
        } else {
            PendingReplica(delay, f, copy, aimX, aimY, atan2(aimY - f.y, aimX - f.x), f.x, f.y)
        }
    }

    /** Saca las réplicas a las que les toca (ver [PendingReplica]). */
    private fun updateReplicas(dt: Double) {
        if (replicas.isEmpty()) return
        val due = replicas.filter { it.left - dt <= 0.0 }
        replicas.forEach { it.left -= dt }
        replicas.removeAll(due)
        for (p in due) {
            val f = p.flyer
            if (!f.alive || winner != null) continue
            if (decoyRun != null && decoyRun.phase != DecoyRun.Phase.Fighting) continue
            when {
                SkillUpgrades.isProjectile(p.skill) -> fire(f, f.x + cos(p.angle), f.y + sin(p.angle), p.skill, fixedAngle = p.angle)
                p.skill.range == SkillRange.cone -> castCone(f, p.skill, p.aimX, p.aimY, p.originX, p.originY, replica = true)
                else -> launchAttack(f, p.skill, p.aimX, p.aimY)
            }
        }
    }

    /** Marca como críticos los disparos, láseres, áreas y conos creados desde [before] (tamaños de antes). */
    private fun markCritical(before: List<Int>) {
        shots.drop(before[0]).forEach { it.critical = true }
        aimLasers.drop(before[1]).forEach { it.critical = true }
        blasts.drop(before[2]).forEach { it.critical = true }
        cones.drop(before[3]).forEach { it.critical = true }
    }

    /** Lo que hace el ataque de [f] con [skill] (ver [attack]). */
    private fun launchAttack(f: DuelFlyer, skill: PetSkillEntity, aimX: Double, aimY: Double) {
        when (val special = skill.special) {
            null -> when (skill.range) {
                // Las pasivas no se lanzan (no van en los huecos de activas).
                SkillRange.touch, SkillRange.defensive -> Unit
                SkillRange.area -> blasts += DuelBlast(f.side, skill, aimX.coerceIn(0.0, width), aimY.coerceIn(0.0, height), darkGrowth(f, skill) * f.sizeOf(skill))
                SkillRange.cone -> castCone(f, skill, aimX, aimY)
                else -> fire(f, aimX, aimY, skill)
            }
            // Unas llamas más, sin límite.
            is PurgatorySkill -> {
                val angle = aimAngle(f, aimX, aimY)
                purgatories += DuelPurgatory(f.side, skill, f.x, f.y, cos(angle), sin(angle), f.sizeOf(skill))
            }
            // Repone un virote gastado.
            is FrostTouchSkill, is VampirismSkill -> fireIceBolts(f, skill, aimX, aimY)
            // La activa si no lo está ya; el primer meteorito cae enseguida.
            // La piel de piedra es pasiva: no hace nada al lanzarse.
            GeomancySkill -> Unit
            is ShotSpecial -> fire(f, aimX, aimY, skill)
            // Los conos con lógica propia (ConeSpecial).
            is ConeSpecial -> castCone(f, skill, aimX, aimY)
            is MeteorShowerSkill -> if (!f.isRaining) {
                f.meteorRainLeft = special.seconds
                f.meteorIn = 0.0
            }
            // El halo es su ataque: no dispara.
            VeilSkill, SacredAuraSkill, is BindAuraSkill -> Unit
            // Golpe en área normal (al caer, además, quita los ataques enemigos del círculo).
            JudgmentSkill -> blasts += DuelBlast(f.side, skill, aimX.coerceIn(0.0, width), aimY.coerceIn(0.0, height), f.sizeOf(skill))
            // Un tornado en el punto tocado.
            is TornadoSkill -> tornadoes += DuelTornado(f.side, skill, aimX.coerceIn(0.0, width), aimY.coerceIn(0.0, height), special.seconds, f.sizeOf(skill))
            // Tantos pájaros oscuros como haya soltado en el combate, repartidos en su tiempo; sin ninguno, una Pesadilla.
            is SpectralArmySkill ->
                if (f.darkBirdsReleased > 0) {
                    armies += DuelSpectralArmy(
                        f, skill, f.darkBirdsReleased, special.seconds / f.darkBirdsReleased,
                        size = f.sizeOf(skill), damage = f.damageFactorOf(skill),
                    )
                } else fire(f, aimX, aimY, PetSkillsCatalog.nightmare)
            // Levanta el prisma durante su tiempo, con todas sus devoluciones.
            is PrismSkill -> {
                f.prismCharges = special.reflections
                f.prismLeft = special.seconds
            }
            is ChainLightningSkill -> {
                val angle = aimAngle(f, aimX, aimY)
                chainBolts += DuelChainBolt(
                    f.side, skill, f.x, f.y,
                    cos(angle) * DuelBalance.PROJECTILE_SPEED, sin(angle) * DuelBalance.PROJECTILE_SPEED,
                    special.bounces, f.sizeOf(skill),
                )
            }
        }
    }

    /** Hacia dónde apunta [f] desde donde está: ver [aimFrom]. */
    private fun aimAngle(f: DuelFlyer, x: Double, y: Double): Double = aimFrom(f, f.x, f.y, x, y).first

    /**
     * Apuntar desde ([fromX], [fromY]) hacia ([x], [y]): la **confianza de [f] es su probabilidad de
     * acertar**. Se tira una vez: si sale, va directo, sin desvío; si no, sale desviado lo justo
     * para pasar de largo (fuera del radio de golpe, más un margen). Devuelve el ángulo y si acierta.
     */
    private fun aimFrom(f: DuelFlyer, fromX: Double, fromY: Double, x: Double, y: Double, extra: Double = 0.0): Pair<Double, Boolean> {
        val straight = atan2(y - fromY, x - fromX)
        if (random.nextDouble() < f.hitChance) return straight to true
        val distance = hypot(x - fromX, y - fromY).coerceAtLeast(1.0)
        val cone = asin(((hitRadius + extra) / distance).coerceAtMost(1.0))
        val off = cone + DuelBalance.MISS_ANGLE_MARGIN * (1 + random.nextDouble())
        return (straight + if (random.nextBoolean()) off else -off) to false
    }

    /**
     * Dispara hacia ([x], [y]); la puntería se desvía al azar tanto más cuanto menos confianza
     * tiene.
     */
    private fun fire(f: DuelFlyer, x: Double, y: Double, skill: PetSkillEntity, fixedAngle: Double? = null) {
        // Con las mejoras compradas de esa habilidad: más rápido o más grande.
        val upgrades = f.upgradesOf(skill)
        // La oscuridad sale más grande cuanto menos confianza le queda al enemigo ([darkGrowth]).
        val sizeFactor = f.sizeOf(skill) * darkGrowth(f, skill)
        // La Roca sale más grande (ShrinkingRockSkill.startSize) y el bumerán más pequeño (BoomerangSkill.startSize):
        // el tiro fallado se desvía lo justo para ese tamaño.
        val startSize = when (val special = skill.special) {
            is ShrinkingRockSkill -> special.startSize
            is BoomerangSkill -> special.startSize
            else -> 1.0
        }
        // El segundo proyectil de la Réplica sale con el ángulo del primero, sin volver a apuntar.
        val (angle, hits) = if (fixedAngle != null) fixedAngle to true
        else aimFrom(f, f.x, f.y, x, y, extra = hitRadius * (sizeFactor * startSize * hitBoxOf(skill) - 1))
        lastFireAngle = angle
        // Los disparos de aire van más rápido con lo ganado con el aire ([DuelFlyer.projectileHaste]).
        val haste = if (skill.element == PetElement.air) 1 + f.projectileHaste else 1.0
        // La Megalochispa viaja más rápido que un proyectil normal (DuelBalance.MEGASPARK_SPEED_FACTOR).
        // Y cada habilidad, con su propia velocidad (PetSkillEntity.speedFactor: ajuste de las básicas).
        val own = (if (skill.special is MegasparkSkill) DuelBalance.MEGASPARK_SPEED_FACTOR else 1.0) * skill.speedFactor
        val speed = DuelBalance.projectileSpeedOf(skill.range) * SkillUpgrades.speedFactor(upgrades) * haste * own * (1 + f.fighter.bonus.projectileSpeed)
        // Rebotes en el borde (Rebote) y probabilidad de romper (Romper).
        val bounces = SkillUpgrades.bounces(upgrades)
        val breakBonus = SkillUpgrades.breakChance(upgrades)
        // Lanza de luz: primero el láser que marca la dirección; el rayo sale al acabar (updateAimLasers).
        (skill.special as? LightBeamSkill)?.let { rules ->
            // El pájaro se queda quieto mientras apunta (como al lanzar un cono).
            f.castingLeft = rules.aimSeconds
            aimLasers += DuelAimLaser(
                f.side, skill, angle, angle - atan2(y - f.y, x - f.x), rules.aimSeconds, sizeFactor, bounces,
                breakBonus, hits, speed,
            )
            return
        }
        (skill.special as? GaleSkill)?.let { rules ->
            // Vendaval: el remolino nace aquí, quieto y pequeño; sale al acabar de crecer (chargeWhirl).
            val upgrade = f.sizeOf(skill)
            shots += DuelShot(
                f.side, skill, f.x, f.y, 0.0, 0.0,
                sizeFactor = upgrade * rules.startSize,
                canHit = false,
                bouncesLeft = bounces,
                breakBonus = breakBonus,
            ).also {
                it.chargeLeft = rules.chargeSeconds
                it.launchSpeed = speed
                it.upgradeSize = upgrade
            }
            return
        }
        (skill.special as? ShortShotSpecial)?.let { rules ->
            // Corto alcance con movimiento propio: recorre su camino (moveShortPath) y lo acaba a su manera (endShortPath).
            val range = birdSize * DuelBalance.SHORT_RANGE_FRACTION
            // La hélice va hacia donde está ahora el enemigo (entre un pájaro y el alcance corto); los demás, todo el alcance.
            val length = if (rules is HelixSkill) hypot(x - f.x, y - f.y).coerceIn(birdSize, range) else range
            val sides = if (rules is HelixSkill) listOf(1.0, -1.0) else listOf(if (random.nextBoolean()) 1.0 else -1.0)
            for (side in sides) {
                shots += DuelShot(
                    f.side, skill, f.x, f.y, cos(angle) * speed, sin(angle) * speed,
                    sizeFactor = sizeFactor * startSize,
                    canHit = hits,
                    bouncesLeft = bounces,
                    breakBonus = breakBonus,
                ).also {
                    it.upgradeSize = sizeFactor
                    it.path = ShortPath(f.x, f.y, angle, length, speed, side)
                        .also { p -> if (SkillUpgrade.precision in upgrades) p.reaimAt = length * SkillUpgrades.REAIM_AT }
                }
            }
            if (skill.element == PetElement.air) airRecoil(f, angle)
            return
        }
        if (skill.special is MegasparkSkill) {
            // Megalochispa: el rayo sale del borde, donde acabaría un disparo recto, y viaja hacia quien lo lanza.
            val (ex, ey) = edgeFrom(f.x, f.y, angle)
            shots += DuelShot(
                f.side, skill, ex, ey, -cos(angle) * speed, -sin(angle) * speed,
                sizeFactor = sizeFactor,
                canHit = hits,
                ray = true,
                bouncesLeft = bounces,
                breakBonus = breakBonus,
            ).also { it.straight = SkillUpgrade.lightningSpeed in upgrades }
            return
        }
        shots += DuelShot(
            f.side, skill, f.x, f.y, cos(angle) * speed, sin(angle) * speed,
            sizeFactor = sizeFactor,
            canHit = hits,
            bouncesLeft = bounces,
            breakBonus = breakBonus,
        )
        // Aire: el que dispara sale despedido en sentido contrario al disparo.
        if (skill.element == PetElement.air) airRecoil(f, angle)
    }

    /** Retroceso del aire: [f] sale despedido en sentido contrario a su disparo (hacia [angle]). */
    private fun airRecoil(f: DuelFlyer, angle: Double) {
        val speedBack = DuelBalance.AIR_RECOIL_DISTANCE / DuelBalance.AIR_RECOIL_SECONDS
        f.recoilVx = -cos(angle) * speedBack
        f.recoilVy = -sin(angle) * speedBack
        f.recoilLeft = DuelBalance.AIR_RECOIL_SECONDS
    }

    /**
     * Si [f] tiene en la arena un rayo de Megalochispa de [skill]: hasta que no llega a él o golpea
     * al rival (y desaparece), esa habilidad no empieza a recargarse. Así nunca hay más de uno a la vez.
     */
    private fun rayOut(f: DuelFlyer, skill: PetSkillEntity?): Boolean =
        skill?.special is MegasparkSkill && shots.any { it.ray && it.owner == f.side && it.skill == skill }

    /** Dónde llega al borde de la arena (un poco por dentro) una línea recta desde ([x], [y]) con ángulo [angle]. */
    private fun edgeFrom(x: Double, y: Double, angle: Double): Pair<Double, Double> {
        val c = cos(angle)
        val sn = sin(angle)
        val inset = 1.0
        val tx = when {
            c > 1e-9 -> (width - inset - x) / c
            c < -1e-9 -> (inset - x) / c
            else -> Double.MAX_VALUE
        }
        val ty = when {
            sn > 1e-9 -> (height - inset - y) / sn
            sn < -1e-9 -> (inset - y) / sn
            else -> Double.MAX_VALUE
        }
        val t = max(0.0, min(tx, ty))
        return (x + c * t).coerceIn(inset, width - inset) to (y + sn * t).coerceIn(inset, height - inset)
    }

    /**
     * Un rayo de Megalochispa ([DuelShot.ray]). Golpea con **todo el trazo** de su tramo (de donde
     * salió a la cabeza). Golpear al rival es como llegar a su dueño: el rayo se acaba y empieza
     * su recarga (los rebotes solo sirven si falla).
     * - **Hacia su dueño** ([DuelShot.inbound]): la cabeza lo sigue. Al llegar, si le quedan
     *   rebotes, **rebota en él**: gasta uno y sale hacia el rival más cercano (con la puntería de su
     *   dueño); si no, desaparece.
     * - **Hacia fuera:** en línea recta. Al llegar al borde, si le quedan rebotes vuelve hacia su
     *   dueño desde ahí; si no, desaparece.
     * - **Recto** ([DuelShot.straight], Velocidad del rayo I): ver [moveStraightRay].
     * Devuelve si hay que quitarlo.
     */
    private fun moveRay(s: DuelShot, dt: Double, spawned: MutableList<DuelShot>): Boolean {
        val owner = flyer(s.owner)
        if (!owner.alive) return true
        val step = if (s.frozenLeft > 0.0) 0.0 else dt
        s.frozenLeft = max(0.0, s.frozenLeft - dt)
        s.age += step
        if (s.straight) return moveStraightRay(s, owner, step, spawned)
        val speed = hypot(s.vx, s.vy)
        if (s.inbound) {
            val dx = owner.x - s.x
            val dy = owner.y - s.y
            val d = hypot(dx, dy)
            if (d <= speed * step + hitRadiusOf(owner) * 0.5) {
                if (canFork(s)) {
                    // Bifurcación: en vez de rebotar en su dueño, salen dos rayos abiertos hacia el rival.
                    val aim = enemiesOf(s.owner).minByOrNull { hypot(it.x - owner.x, it.y - owner.y) } ?: return true
                    val (angle, _) = aimFrom(owner, owner.x, owner.y, aim.x, aim.y, extra = shotExtraRadius(s))
                    spawned += forkShots(s, owner.x, owner.y, angle, speed).onEach { it.inbound = false }
                    return true
                }
                if (s.bouncesLeft <= 0) return true
                // Rebota en su dueño: sale hacia el rival más cercano, con su puntería.
                s.bouncesLeft--
                val aim = enemiesOf(s.owner).minByOrNull { hypot(it.x - owner.x, it.y - owner.y) } ?: return true
                val (angle, hits) = aimFrom(owner, owner.x, owner.y, aim.x, aim.y, extra = shotExtraRadius(s))
                s.x = owner.x; s.y = owner.y
                s.trailX = owner.x; s.trailY = owner.y
                s.vx = cos(angle) * speed
                s.vy = sin(angle) * speed
                s.inbound = false
                s.canHit = hits
                return false
            }
            if (d > 1e-6) {
                s.vx = dx / d * speed
                s.vy = dy / d * speed
            }
        }
        s.x += s.vx * step
        s.y += s.vy * step
        if (s.canHit) {
            // Golpea con todo el trazo de este tramo (de donde salió a la cabeza).
            val struck = enemiesOf(s.owner).firstOrNull {
                distanceToSegment(it.x, it.y, s.trailX, s.trailY, s.x, s.y) <= hitRadiusOf(it) + shotExtraRadius(s)
            }
            if (struck != null) {
                directHit(s, struck, s.vx, s.vy)
                // Golpear al rival es como llegar a su dueño: el rayo se acaba (sin rebotar) y
                // empieza la recarga.
                return true
            }
        }
        if (!s.inbound && (s.x < 0.0 || s.x > width || s.y < 0.0 || s.y > height)) {
            if (s.bouncesLeft <= 0) return true
            // Le quedan rebotes: vuelve hacia su dueño desde el borde.
            s.x = s.x.coerceIn(1.0, width - 1.0)
            s.y = s.y.coerceIn(1.0, height - 1.0)
            s.trailX = s.x; s.trailY = s.y
            s.inbound = true
            s.canHit = random.nextDouble() < owner.hitChance
        }
        return false
    }

    /**
     * Rayo de Megalochispa con Velocidad del rayo I: no cambia de dirección; cruza la pantalla en
     * línea recta (hacia donde estaba su dueño al lanzarlo) hasta salir por el otro lado. Si su
     * trazo **toca a su dueño**, este gana la Velocidad del rayo (una vez por tramo, [lightningCharge]).
     * Golpear al rival lo acaba, como siempre. Al salir, si le quedan rebotes (Rebote), vuelve a
     * cruzar desde ese borde, recto hacia donde esté su dueño entonces (con Bifurcación, en dos
     * rayos abiertos). Devuelve si hay que quitarlo.
     */
    private fun moveStraightRay(s: DuelShot, owner: DuelFlyer, step: Double, spawned: MutableList<DuelShot>): Boolean {
        s.x += s.vx * step
        s.y += s.vy * step
        if (!s.ownerTouched &&
            distanceToSegment(owner.x, owner.y, s.trailX, s.trailY, s.x, s.y) <= hitRadiusOf(owner) + shotExtraRadius(s)
        ) {
            s.ownerTouched = true
            lightningCharge(owner, s.skill)
        }
        if (s.canHit) {
            val struck = enemiesOf(s.owner).firstOrNull {
                distanceToSegment(it.x, it.y, s.trailX, s.trailY, s.x, s.y) <= hitRadiusOf(it) + shotExtraRadius(s)
            }
            if (struck != null) {
                directHit(s, struck, s.vx, s.vy)
                return true
            }
        }
        if (s.x < 0.0 || s.x > width || s.y < 0.0 || s.y > height) {
            if (canFork(s)) {
                // Bifurcación: desde el borde salen dos rayos rectos, abiertos, hacia donde está su dueño.
                val x = s.x.coerceIn(1.0, width - 1.0)
                val y = s.y.coerceIn(1.0, height - 1.0)
                spawned += forkShots(s, x, y, atan2(owner.y - y, owner.x - x), hypot(s.vx, s.vy)).onEach { it.straight = true }
                return true
            }
            if (s.bouncesLeft <= 0) return true
            // Rebote: vuelve a cruzar desde el borde, recto hacia donde está ahora su dueño.
            s.bouncesLeft--
            s.x = s.x.coerceIn(1.0, width - 1.0)
            s.y = s.y.coerceIn(1.0, height - 1.0)
            s.trailX = s.x; s.trailY = s.y
            val speed = hypot(s.vx, s.vy)
            val d = hypot(owner.x - s.x, owner.y - s.y)
            if (d > 1e-6) {
                s.vx = (owner.x - s.x) / d * speed
                s.vy = (owner.y - s.y) / d * speed
            }
            s.ownerTouched = false
            s.canHit = random.nextDouble() < owner.hitChance
        }
        return false
    }

    /**
     * Velocidad del rayo I: [f] se envuelve en rayos y multiplica su vuelo por
     * SkillUpgrades.LIGHTNING_SPEED_FACTOR durante SkillUpgrades.LIGHTNING_SPEED_SECONDS (si ya la
     * tenía, empieza de nuevo). Con la II, mientras dura, chocar paraliza y atraviesa ([bumpCollisions]).
     */
    private fun lightningCharge(f: DuelFlyer, skill: PetSkillEntity) {
        val upgrades = f.upgradesOf(skill)
        if (SkillUpgrade.lightningSpeed !in upgrades) return
        f.lightningLeft = SkillUpgrades.LIGHTNING_SPEED_SECONDS
        f.lightningRam = SkillUpgrade.lightningRam in upgrades
    }

    /**
     * Mueve un proyectil de corto alcance con movimiento propio [s] por su recorrido [p] durante
     * [step] segundos (ver ShortShotSpecial). Devuelve true si ha acabado (el bumerán ha vuelto).
     */
    private fun moveShortPath(s: DuelShot, p: ShortPath, rules: ShortShotSpecial, step: Double): Boolean {
        when (p.phase) {
            ShortPath.Phase.Out -> {
                p.traveled = min(p.length, p.traveled + p.speed * step)
                val u = (p.traveled / p.reach).coerceAtMost(1.0)
                val along = p.traveled - p.legFrom
                // Lo que se separa de la línea recta (hacia su izquierda si es positivo).
                val lateral = when (rules) {
                    // Hélice: se separa, se cruza a medio camino y otra vez al final (una onda entera).
                    is HelixSkill -> p.side * min(rules.amplitude * birdSize, p.legSpan * 0.35) * sin(2 * PI * along / p.legSpan)
                    // Lengua y ola: ondulan desde que salen.
                    is TrailWaveSkill -> rules.amplitude * birdSize * sin(2 * PI * along / (rules.wavelength * birdSize))
                    // Bumerán: una curva suave (parábola) hacia un lado; si ha vuelto a apuntar, recto.
                    is BoomerangSkill -> if (p.legFrom > 0.0) 0.0 else p.side * rules.curve * p.reach * 4 * u * (1 - u)
                    else -> 0.0
                }
                val (px, py) = p.reflect(p.originX + p.dirX * along - p.dirY * lateral, p.originY + p.dirY * along + p.dirX * lateral)
                moveShotTo(s, p, px, py)
                // La Roca encoge desde su tamaño de salida hasta el normal al final del alcance.
                (rules as? ShrinkingRockSkill)?.let { s.sizeFactor = s.upgradeSize * (it.startSize + (1 - it.startSize) * u) }
                // El bumerán crece a la ida hasta su tamaño máximo al final del alcance.
                (rules as? BoomerangSkill)?.let { s.sizeFactor = s.upgradeSize * (it.startSize + (it.peakSize - it.startSize) * u) }
                // La estela crece con lo recorrido hasta su largo (TrailWaveSkill.trailBirds).
                if (rules is TrailWaveSkill) {
                    p.trail += s.x to s.y
                    p.trailLength = min(p.traveled, rules.trailBirds * birdSize)
                    p.prune(p.trailLength + birdSize)
                }
                if (p.traveled >= p.reaimAt) reaim(s, p, rules)
            }
            ShortPath.Phase.Back -> {
                // Vuelta del bumerán: hacia donde esté ahora su dueño, curvándose hacia el otro lado.
                val owner = flyer(s.owner)
                val dx = owner.x - p.backX
                val dy = owner.y - p.backY
                val d = hypot(dx, dy).coerceAtLeast(1.0)
                p.backTraveled += p.speed * step
                val v = p.backTraveled / d
                if (v >= 1.0 || !owner.alive) return true
                val boomerang = rules as BoomerangSkill
                val lateral = p.side * boomerang.curve * d * 4 * v * (1 - v)
                moveShotTo(s, p, p.backX + dx * v - dy / d * lateral, p.backY + dy * v + dx / d * lateral)
                // A la vuelta encoge otra vez hasta su tamaño de salida.
                s.sizeFactor = s.upgradeSize * (boomerang.peakSize + (boomerang.startSize - boomerang.peakSize) * v)
            }
            ShortPath.Phase.Linger -> p.lingerLeft -= step
            // La cabeza está parada y la cola la alcanza.
            ShortPath.Phase.Drain -> p.trailLength -= p.speed * step
        }
        return false
    }

    /**
     * Mejora de **Precisión**: [s] vuelve a apuntar, desde donde está, al enemigo que tenga más cerca. Si iba bien
     * dirigido, va directo; si iba desviado, se vuelve a tirar la confianza de su dueño.
     */
    private fun reaim(s: DuelShot, p: ShortPath, rules: ShortShotSpecial) {
        p.reaimAt = Double.MAX_VALUE
        val aim = enemiesOf(s.owner).filter { it !in s.passed && it !in s.beamStruck }.minByOrNull { hypot(it.x - s.x, it.y - s.y) } ?: return
        val (angle, hits) = if (s.canHit) atan2(aim.y - s.y, aim.x - s.x) to true
        else aimFrom(flyer(s.owner), s.x, s.y, aim.x, aim.y, extra = shotExtraRadius(s))
        p.restart(s.x, s.y, angle)
        s.canHit = hits
        // La hélice se cruza y acaba en el enemigo, sin pasar del alcance corto.
        if (rules is HelixSkill) {
            val left = birdSize * DuelBalance.SHORT_RANGE_FRACTION - p.traveled
            val distance = hypot(aim.x - s.x, aim.y - s.y).coerceAtLeast(birdSize * 0.5)
            p.legSpan = if (p.extended) distance else min(distance, max(left, birdSize * 0.5))
            if (!p.extended) p.length = p.traveled + p.legSpan
        }
    }

    /**
     * [s] acaba de rebotar en el borde: con **Rebote extendido** sigue, desde ahí, hasta el siguiente borde; con
     * **Precisión**, vuelve a apuntar a la mitad de lo que le queda.
     */
    private fun afterShortBounce(s: DuelShot, p: ShortPath) {
        val upgrades = flyer(s.owner).upgradesOf(s.skill)
        var left = p.length - p.traveled
        if (SkillUpgrade.bounceFar in upgrades) {
            val angle = atan2(if (p.mirrorY != null) -p.dirY else p.dirY, if (p.mirrorX != null) -p.dirX else p.dirX)
            p.restart(s.x, s.y, angle)
            p.extended = true
            p.length = Double.MAX_VALUE
            val (ex, ey) = edgeFrom(s.x, s.y, angle)
            left = hypot(ex - s.x, ey - s.y)
        }
        if (SkillUpgrade.precision in upgrades) p.reaimAt = p.traveled + left * SkillUpgrades.REAIM_AT
    }

    /** Lleva [s] a ([x], [y]) y deja en su velocidad hacia dónde se ha movido (para dibujarlo y empujar). */
    private fun moveShotTo(s: DuelShot, p: ShortPath, x: Double, y: Double) {
        val d = hypot(x - s.x, y - s.y)
        if (d > 1e-9) {
            s.vx = (x - s.x) / d * p.speed
            s.vy = (y - s.y) / d * p.speed
        }
        s.x = x
        s.y = y
    }

    /**
     * Fin de fase de un proyectil de corto alcance con movimiento propio [s] (ver ShortShotSpecial).
     * Devuelve true si desaparece.
     */
    private fun endShortPath(s: DuelShot, p: ShortPath, rules: ShortShotSpecial): Boolean {
        // Fuera de la pantalla, se pierde; con la mejora de Rebote, el resto del recorrido sale reflejado
        // en ese borde (como en un espejo) y vuelve a tirar la confianza.
        val outside = s.x < 0.0 || s.x > width || s.y < 0.0 || s.y > height
        if (outside && p.extended && p.phase == ShortPath.Phase.Out) {
            // Rebote extendido: acaba en el borde, a su manera (si va hacia dentro, solo lo roza al ondular).
            val leaving = s.x < 0.0 && p.dirX < 0 || s.x > width && p.dirX > 0 || s.y < 0.0 && p.dirY < 0 || s.y > height && p.dirY > 0
            s.x = s.x.coerceIn(0.0, width)
            s.y = s.y.coerceIn(0.0, height)
            if (leaving) p.length = p.traveled
        } else if (outside) {
            if (s.bouncesLeft <= 0 || p.phase == ShortPath.Phase.Back) return true
            if (s.x < 0.0) p.mirrorX = 0.0 else if (s.x > width) p.mirrorX = width
            if (s.y < 0.0) p.mirrorY = 0.0 else if (s.y > height) p.mirrorY = height
            s.x = s.x.coerceIn(0.0, width)
            s.y = s.y.coerceIn(0.0, height)
            s.vx = if (p.mirrorX != null) -s.vx else s.vx
            s.vy = if (p.mirrorY != null) -s.vy else s.vy
            s.bouncesLeft--
            s.canHit = random.nextDouble() < flyer(s.owner).hitChance
            // La estela empieza de nuevo desde el borde (si no, cruzaría la pantalla).
            p.trail.clear()
            p.trail += s.x to s.y
            afterShortBounce(s, p)
        }
        when (p.phase) {
            ShortPath.Phase.Out -> if (p.outDone) when (rules) {
                is HelixSkill, is ShrinkingRockSkill -> {
                    effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = s.skill, side = s.owner, scale = s.sizeFactor)
                    return true
                }
                is SparkBurstSkill -> {
                    sparkBurst(s, rules)
                    return true
                }
                is LingerSkill -> {
                    p.phase = ShortPath.Phase.Linger
                    p.lingerLeft = rules.lingerSeconds
                }
                is BoomerangSkill -> startBoomerangBack(s, p)
                is TrailWaveSkill -> {
                    p.phase = ShortPath.Phase.Drain
                    trailHeadBurst(s, rules)
                }
            }
            ShortPath.Phase.Linger -> if (p.lingerLeft <= 0.0) {
                lightCollapse(s, rules as LingerSkill)
                return true
            }
            ShortPath.Phase.Drain -> if (p.trailLength <= 0.0) return true
            ShortPath.Phase.Back -> Unit
        }
        return false
    }

    /**
     * El bumerán [s] empieza a volver hacia su dueño desde donde está. Si ya ha golpeado ([hit]),
     * vuelve sin golpear; si no, a la vuelta se vuelve a tirar la confianza. Con Penetración, si ya ha
     * golpeado, puede volver a hacerlo a la vuelta (DuelShot.rehitChance), también al que golpeó a la ida.
     */
    private fun startBoomerangBack(s: DuelShot, p: ShortPath, hit: Boolean = false) {
        if (s.pierced) s.passed.clear()
        else s.canHit = !hit && random.nextDouble() < flyer(s.owner).hitChance
        p.phase = ShortPath.Phase.Back
        p.backX = s.x
        p.backY = s.y
        p.backTraveled = 0.0
    }

    /**
     * Lenguas de fuego y Marea al final de su alcance: la cabeza estalla (su impacto, solo visual) y
     * deja de verse. Marea salpica (TrailWaveSkill.splashBirds): si el tiro acertaba, enfría sin daño
     * a los enemigos del salpicón que todavía no ha golpeado.
     */
    private fun trailHeadBurst(s: DuelShot, rules: TrailWaveSkill) {
        if (rules.splashBirds <= 0.0) {
            effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = s.skill, side = s.owner, scale = s.sizeFactor)
            return
        }
        val radius = birdSize * rules.splashBirds
        effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = s.skill, side = s.owner, size = (radius + hitRadius) * 2)
        val slow = s.skill.effect as? SlowEffect ?: return
        if (!s.canHit) return
        for (e in enemiesOf(s.owner)) {
            if (e in s.beamStruck || e in s.passed || hypot(e.x - s.x, e.y - s.y) > radius + hitRadiusOf(e)) continue
            soak(e, flyer(s.owner), slow, s.skill)
        }
    }

    /** Chispazo al final de su alcance: estalla en rayos y golpea a los enemigos cercanos (SparkBurstSkill.burstRadius), si acertaba. */
    private fun sparkBurst(s: DuelShot, rules: SparkBurstSkill) {
        val radius = birdSize * rules.burstRadius
        effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = s.skill, side = s.owner, size = (radius + hitRadius) * 2)
        if (!s.canHit) return
        for (e in enemiesOf(s.owner).filter { hypot(it.x - s.x, it.y - s.y) <= radius + hitRadiusOf(it) }) {
            if (!rehits(s)) continue
            strike(e, s.owner, s.skill, e.x - s.x, e.y - s.y, showImpact = false, critical = s.critical)
        }
    }

    /** Destello que colapsa tras quedarse quieto: un estallido (LingerSkill.collapseSize veces su zona de golpe), si acertaba. */
    private fun lightCollapse(s: DuelShot, rules: LingerSkill) {
        effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = s.skill, side = s.owner, scale = rules.collapseSize * s.hitSizeFactor)
        if (!s.canHit) return
        val extra = shotExtraRadius(s) + hitRadius * s.hitSizeFactor * hitBoxOf(s.skill) * (rules.collapseSize - 1)
        for (e in enemiesOf(s.owner).filter { hypot(it.x - s.x, it.y - s.y) <= hitRadiusOf(it) + extra }) {
            if (!rehits(s)) continue
            strike(e, s.owner, s.skill, e.x - s.x, e.y - s.y, bonusDamage = s.absorbed, critical = s.critical)
        }
    }

    /**
     * Lenguas de fuego y Marea (TrailWaveSkill): golpean con toda su estela (de la cola a la cabeza), si acertaban. Como los
     * demás proyectiles, se acaban en el primer golpe: la cabeza se para ahí y la estela se apaga sin golpear más. Con
     * Penetración siguen, y cada enemigo que vuelva a tocar la estela (otro, o el mismo tras separarse de ella;
     * [DuelShot.beamStruck]) se tira con DuelShot.rehitChance. Con Bifurcación, el primer golpe hace salir las dos mitades (que devuelve).
     */
    private fun trailHits(s: DuelShot, p: ShortPath): List<DuelShot> {
        if (!s.canHit) return emptyList()
        val upgrades = flyer(s.owner).upgradesOf(s.skill)
        val chance = SkillUpgrades.pierceChance(upgrades)
        val halves = mutableListOf<DuelShot>()
        val points = p.trailPoints()
        for (e in enemiesOf(s.owner)) {
            val reach = hitRadiusOf(e) + shotExtraRadius(s)
            val distance = if (points.size < 2) hypot(e.x - s.x, e.y - s.y)
            else points.zipWithNext().minOf { (a, b) -> distanceToSegment(e.x, e.y, a.first, a.second, b.first, b.second) }
            if (e in s.beamStruck) {
                if (chance > 0.0 && distance > reach + birdSize * DuelBalance.SHARD_SEPARATION_FRACTION) {
                    s.beamStruck -= e
                    s.passed += e
                }
                continue
            }
            if (distance > reach) continue
            s.beamStruck += e
            // Si ya ha golpeado, cada contacto se tira; si falla, lo atraviesa.
            if (!rehits(s)) continue
            directHit(s, e, s.vx, s.vy)
            val decoys = decoyRun
            if (SkillUpgrade.split in upgrades && !s.pierced) {
                halves += splitShots(s, e, p.angle)
            } else if (decoys != null && s.decoyPierced < decoys.pierce) {
                // Señuelo con Perforar: atraviesa uno más.
                s.decoyPierced++
                continue
            } else if (chance > 0.0) {
                s.pierced = true
                s.rehitChance = chance
                continue
            }
            // Se acaba aquí: la cabeza se para y la estela se apaga sin golpear.
            s.canHit = false
            p.phase = ShortPath.Phase.Drain
            break
        }
        return halves
    }

    /** Si [s] acierta al tocar a un enemigo: siempre, salvo que ya haya golpeado (DuelShot.pierced): entonces, con DuelShot.rehitChance. */
    private fun rehits(s: DuelShot): Boolean = !s.pierced || s.rehitChance >= 1.0 || random.nextDouble() < s.rehitChance

    /**
     * El golpe directo del proyectil [s] a [struck], yendo hacia ([dirX], [dirY]). Con la mejora de **Estallido**
     * (SkillUpgrade.burst) estalla: su impacto se ve más grande y golpea igual a los **demás** enemigos que haya a
     * SkillUpgrades.BURST_RADIUS pájaros del golpeado (a este, solo una vez: el golpe directo). En una réplica o en
     * las mitades de la Bifurcación de la activa 3, el estallido es más pequeño, como ellas.
     */
    private fun directHit(s: DuelShot, struck: DuelFlyer, dirX: Double, dirY: Double, scale: Double = 1.0) {
        val bursts = SkillUpgrades.bursts(flyer(s.owner).upgradesOf(s.skill))
        // El impacto de la oscuridad crece con su proyectil ([darkGrowth]).
        val impactScale = if (s.skill.element == PetElement.darkness) s.sizeFactor else scale
        val atX = struck.x
        val atY = struck.y
        val others = if (!bursts) emptyList() else {
            val radius = birdSize * SkillUpgrades.BURST_RADIUS * flyer(s.owner).sizeOf(s.skill) * SkillUpgrades.FORK_SIZE.pow(s.forkDepth)
            effects += DuelEffect(DuelEffect.Kind.Impact, atX, atY, skill = s.skill, side = s.owner, size = (radius + hitRadius) * 2)
            enemiesOf(s.owner).filter { it !== struck && hypot(it.x - atX, it.y - atY) <= radius + hitRadiusOf(it) }
        }
        // El Arenal hace menos daño cuanto más ha viajado ([sandDamage]).
        strike(
            struck, s.owner, s.skill, dirX, dirY, damageFactor = sandDamage(s), showImpact = !bursts,
            bonusDamage = s.absorbed, impactScale = impactScale, critical = s.critical,
        )
        for (e in others) {
            strike(e, s.owner, s.skill, e.x - atX, e.y - atY, showImpact = false, bonusDamage = s.absorbed, critical = s.critical)
        }
    }

    /**
     * Mejora de **Bifurcación** de las activas 1 y 2 (SkillUpgrade.split): las dos mitades de [s] al golpear a [struck].
     * Salen rectas por su espalda (iba hacia [angle]), a SkillUpgrades.SPLIT_ANGLE a cada lado, con todo el daño y el
     * mismo tamaño y los rebotes que le quedaran; al volver a tocar a un enemigo aciertan con el acierto de la
     * Penetración (siempre, si una cría lleva también la II). No se vuelven a dividir.
     * Las de corto alcance recorren otra vez su alcance desde ahí.
     */
    private fun splitShots(s: DuelShot, struck: DuelFlyer, angle: Double): List<DuelShot> {
        val back = hitRadiusOf(struck)
        val speed = s.path?.speed ?: hypot(s.vx, s.vy)
        val chance = SkillUpgrades.pierceChance(flyer(s.owner).upgradesOf(s.skill))
        return listOf(-1.0, 1.0).map { side ->
            val a = angle + side * SkillUpgrades.SPLIT_ANGLE
            DuelShot(
                s.owner, s.skill, struck.x + cos(angle) * back, struck.y + sin(angle) * back, cos(a) * speed, sin(a) * speed,
                sizeFactor = s.sizeFactor, breakBonus = s.breakBonus, bouncesLeft = s.bouncesLeft,
            ).also {
                it.pierced = true
                it.rehitChance = chance
                it.passed += struck
                it.absorbed = s.absorbed
                it.isCharged = s.isCharged
                it.critical = s.critical
                it.upgradeSize = s.upgradeSize
            }
        }
    }

    /**
     * Rayo arcoíris de la Lanza de luz: golpea a cada enemigo que toque su estela (el tramo de la
     * cabeza hasta DuelBalance.LIGHT_BEAM_TRAIL_BIRDS pájaros atrás, sin pasar de donde salió o del
     * último rebote), una vez a cada uno ([DuelShot.beamStruck]). No tira la puntería: su dirección
     * ya llevaba el desvío del tiro fallado.
     */
    private fun beamTrailHits(s: DuelShot) {
        val (tailX, tailY) = beamTail(s)
        for (e in enemiesOf(s.owner)) {
            if (e in s.beamStruck) continue
            if (distanceToSegment(e.x, e.y, tailX, tailY, s.x, s.y) > hitRadiusOf(e) + shotExtraRadius(s)) continue
            s.beamStruck += e
            directHit(s, e, s.vx, s.vy, scale = s.hitSizeFactor)
        }
    }

    /** Final de la estela del rayo arcoíris [s]: DuelBalance.LIGHT_BEAM_TRAIL_BIRDS pájaros detrás de la cabeza, sin pasar de donde salió o del último rebote. */
    private fun beamTail(s: DuelShot): Pair<Double, Double> {
        val full = hypot(s.x - s.trailX, s.y - s.trailY)
        val length = birdSize * DuelBalance.LIGHT_BEAM_TRAIL_BIRDS
        val k = if (full > length) length / full else 1.0
        return (s.x + (s.trailX - s.x) * k) to (s.y + (s.trailY - s.y) * k)
    }

    private fun moveShots(dt: Double) {
        val reflected = mutableListOf<DuelShot>()
        val it = shots.iterator()
        while (it.hasNext()) {
            val s = it.next()
            if (s.ray) {
                if (moveRay(s, dt, reflected)) it.remove()
                continue
            }
            if (s.returning) {
                if (returnNightmare(s, dt)) it.remove()
                continue
            }
            if (s.chargeLeft > 0.0) {
                if (chargeWhirl(s, dt)) it.remove()
                continue
            }
            // El remolino del Vendaval atrae también mientras vuela.
            (s.skill.special as? GaleSkill)?.let { whirlPull(s, it, dt) }
            // Láser de calor que ya ha salido: sigue de largo hasta que su haz sale entero de la pantalla.
            if (s.leaving) {
                s.x += s.vx * dt
                s.y += s.vy * dt
                val trail = min(birdSize * DuelBalance.HEAT_LASER_TRAIL_BIRDS, hypot(s.exitX - s.trailX, s.exitY - s.trailY))
                if (hypot(s.x - s.exitX, s.y - s.exitY) >= trail) it.remove()
                continue
            }
            // Rayo arcoíris que ya ha salido de la pantalla: su estela se apaga y desaparece (y,
            // mientras, sigue golpeando a quien la toque).
            if (s.fadeLeft >= 0.0) {
                beamTrailHits(s)
                s.fadeLeft -= dt
                if (s.fadeLeft <= 0.0) it.remove()
                continue
            }
            // Esquirla clavada en el borde: quieta hasta que se acaba su tiempo (sigue enfriando a quien la toque).
            if (s.stuckLeft > 0.0) {
                s.stuckLeft -= dt
                if (s.stuckLeft <= 0.0) {
                    it.remove()
                    continue
                }
            }
            // Helado por Círculo polar: se queda quieto (pero sigue golpeando a quien lo toque).
            val step = if (s.frozenLeft > 0.0 || s.stuckLeft > 0.0) 0.0 else dt
            s.frozenLeft = max(0.0, s.frozenLeft - dt)
            s.age += step
            val fromX = s.x
            val fromY = s.y
            // Corto alcance con movimiento propio: sigue su camino (moveShortPath); los demás, recto.
            val path = s.path
            val pathRules = s.skill.special as? ShortShotSpecial
            if (path != null && pathRules != null) {
                if (moveShortPath(s, path, pathRules, step)) {
                    it.remove()
                    continue
                }
            } else {
                s.x += s.vx * step
                s.y += s.vy * step
            }
            // Golpea si en este fotograma ha pasado cerca de un enemigo (a lo largo de todo su
            // recorrido, no solo donde ha acabado: así no se cuela entre dos fotogramas).
            val enemies = enemiesOf(s.owner)
            // Una esquirla no toca al que golpeó la aguja hasta haberse separado de él.
            // Separarse es alejarse de verdad (DuelBalance.SHARD_SEPARATION_FRACTION de pájaro más allá
            // de tocarlo): si no, el rival, que sigue volando, la vuelve a tocar en el fotograma siguiente.
            // Ese fotograma su recorrido aún empieza cerca de él: no cuenta el tramo, solo dónde ha acabado.
            val separated = s.ignore?.takeIf {
                hypot(it.x - s.x, it.y - s.y) > hitRadiusOf(it) + shotExtraRadius(s) + birdSize * DuelBalance.SHARD_SEPARATION_FRACTION
            }
            if (separated != null) s.ignore = null
            val prismed = enemies.firstOrNull { it.hasPrism && hypot(it.x - s.x, it.y - s.y) <= birdSize * DuelBalance.PRISM_RADIUS_FRACTION }
            // El rayo arcoíris golpea con toda su estela ([beamTrailHits]); su cabeza sigue hasta salir de la pantalla.
            if (s.beam) beamTrailHits(s)
            // Lenguas de fuego y Marea golpean con toda su estela (trailHits).
            val trailing = path != null && pathRules is TrailWaveSkill
            if (trailing) reflected += trailHits(s, path!!)
            // Penetración: a los que ya ha tocado no los vuelve a tocar hasta separarse de ellos (igual que la esquirla).
            val apart = s.passed.filter {
                hypot(it.x - s.x, it.y - s.y) > hitRadiusOf(it) + shotExtraRadius(s) + birdSize * DuelBalance.SHARD_SEPARATION_FRACTION
            }
            val struck = if (!s.canHit || s.beam || trailing) null else enemies.firstOrNull {
                it != s.ignore && it != separated && it !in s.passed &&
                    distanceToSegment(it.x, it.y, fromX, fromY, s.x, s.y) <= hitRadiusOf(it) + shotExtraRadius(s) &&
                    // Si ya ha golpeado, cada contacto se tira; si falla, lo atraviesa.
                    (rehits(s) || !s.passed.add(it))
            }
            if (!trailing) s.passed.removeAll(apart.toSet())
            val target = prismed ?: struck ?: player
            if (prismed != null) {
                // El prisma lo devuelve hacia quien lo disparó, como si fuera suyo.
                val shooter = flyer(s.owner)
                val angle = atan2(shooter.y - s.y, shooter.x - s.x)
                val speed = DuelBalance.projectileSpeedOf(s.skill.range)
                reflected += DuelShot(
                    target.side, s.skill, s.x, s.y,
                    cos(angle) * speed, sin(angle) * speed,
                )
                val prism = target.fighter.skills.firstOrNull { it.special is PrismSkill } ?: s.skill
                effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = prism, side = target.side)
                target.prismCharges--
                it.remove()
            } else if (struck != null) {
                if (s.shard) {
                    // Esquirla de la Aguja de hielo: sin daño, solo el efecto del agua.
                    (s.skill.effect as? SlowEffect)?.let { soak(struck, flyer(s.owner), it, s.skill) }
                    effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = s.skill, side = s.owner)
                } else {
                    directHit(s, struck, s.vx, s.vy)
                    // Encanto carmesí: lo hechiza y vuela hacia quien lo lanzó.
                    (s.skill.special as? CharmSkill)?.let { charm(struck, flyer(s.owner), s.skill, it) }
                    // Aguja de hielo: se parte en esquirlas que salen desviadas.
                    (s.skill.special as? IceNeedleSkill)?.let { reflected += shardsOf(s, struck, it) }
                }
                // Un virote de Vampirismo lanzado que acierta agranda el círculo de succión.
                if (s.skill.special is VampirismSkill) flyer(s.owner).vampirismBonus += DuelBalance.VAMPIRISM_RANGE_PER_HIT
                val upgrades = flyer(s.owner).upgradesOf(s.skill)
                val pierce = SkillUpgrades.pierceChance(upgrades)
                // Pesadilla: no se pierde, vuelve a donde está ahora su dueño.
                if (s.skill.special is NightmareSkill) {
                    val owner = flyer(s.owner)
                    val speed = hypot(s.vx, s.vy)
                    val angle = atan2(owner.y - s.y, owner.x - s.x)
                    s.returning = true
                    s.vx = cos(angle) * speed
                    s.vy = sin(angle) * speed
                    s.frozenLeft = 0.0
                } else if (SkillUpgrade.split in upgrades && !s.pierced) {
                    // Bifurcación (activas 1 y 2): se divide en dos que salen por la espalda del golpeado.
                    reflected += splitShots(s, struck, atan2(s.vy, s.vx))
                    it.remove()
                } else if (pierce > 0.0 && (decoyRun == null || s.decoyPierced >= decoyRun.pierce)) {
                    // Penetración: sigue su camino (el bumerán también) y puede volver a golpear.
                    s.pierced = true
                    s.rehitChance = pierce
                    s.passed += struck
                } else if (path != null && pathRules is BoomerangSkill) {
                    // Bumerán: tras golpear sigue su camino (o empieza ya la vuelta) sin volver a golpear.
                    s.canHit = false
                    if (path.phase == ShortPath.Phase.Out) startBoomerangBack(s, path, hit = true)
                } else if (decoyRun != null && s.decoyPierced < decoyRun.pierce) {
                    // Señuelo con Perforar: sigue adelante y no vuelve a tocar al que acaba de atravesar.
                    s.decoyPierced++
                    s.ignore = struck
                } else {
                    it.remove()
                }
            } else if (path != null && pathRules != null) {
                // Corto alcance con movimiento propio: cada uno acaba a su manera.
                if (endShortPath(s, path, pathRules)) it.remove()
            } else if (s.skill.range == SkillRange.short && !s.extended &&
                hypot(s.x - s.startX, s.y - s.startY) >=
                birdSize * DuelBalance.SHORT_RANGE_FRACTION
            ) {
                // Corto alcance (activas de nivel 2): se apaga al llegar a su alcance.
                effects += DuelEffect(DuelEffect.Kind.Impact, s.x, s.y, skill = s.skill, side = s.owner)
                it.remove()
            } else if (s.shard && (s.x < 0.0 || s.x > width || s.y < 0.0 || s.y > height)) {
                // Esquirla de la Aguja de hielo: se queda clavada en el borde un rato (IceNeedleSkill.stuckSeconds).
                // Con la punta en el borde: el cuerpo, un poco hacia dentro (para que se vea).
                val speed = hypot(s.vx, s.vy).coerceAtLeast(1e-6)
                val inset = birdSize * DuelBalance.SHARD_STUCK_INSET_FRACTION
                s.x = s.x.coerceIn(0.0, width) - s.vx / speed * inset
                s.y = s.y.coerceIn(0.0, height) - s.vy / speed * inset
                s.stuckLeft = (s.skill.special as? IceNeedleSkill)?.stuckSeconds ?: 0.0
                s.ignore = null
                if (s.stuckLeft <= 0.0) it.remove()
            } else if (s.beam && s.bouncesLeft <= 0 && !canFork(s) && (s.x < 0.0 || s.x > width || s.y < 0.0 || s.y > height)) {
                // Rayo arcoíris: la cabeza ha salido; la estela se queda y se apaga en un momento.
                s.x = s.x.coerceIn(0.0, width)
                s.y = s.y.coerceIn(0.0, height)
                s.fadeLeft = DuelBalance.LIGHT_BEAM_FADE_SECONDS
            } else if (s.x < 0.0 || s.x > width || s.y < 0.0 || s.y > height) {
                // Láser de calor: el suelo arde donde choca con el borde.
                (s.skill.special as? HeatLaserSkill)?.let { rules ->
                    fireZones += DuelFireZone(s.owner, s.skill, s.x.coerceIn(0.0, width), s.y.coerceIn(0.0, height), rules.zoneSeconds)
                }
                if (canFork(s)) {
                    // Bifurcación: se divide en dos que salen rebotados y abiertos.
                    var vx = s.vx
                    var vy = s.vy
                    if (s.x < 0.0 && vx < 0 || s.x > width && vx > 0) vx = -vx
                    if (s.y < 0.0 && vy < 0 || s.y > height && vy > 0) vy = -vy
                    reflected += forkShots(s, s.x.coerceIn(0.0, width), s.y.coerceIn(0.0, height), atan2(vy, vx), hypot(vx, vy))
                    it.remove()
                } else if (s.bouncesLeft > 0) {
                    // Mejora de rebote: rebota en el borde en vez de perderse.
                    if (s.x < 0.0 && s.vx < 0 || s.x > width && s.vx > 0) s.vx = -s.vx
                    if (s.y < 0.0 && s.vy < 0 || s.y > height && s.vy > 0) s.vy = -s.vy
                    s.x = s.x.coerceIn(0.0, width)
                    s.y = s.y.coerceIn(0.0, height)
                    s.bouncesLeft--
                    // Las mitades de una activa 2 con Rebote extendido: hasta el siguiente borde.
                    s.extended = SkillUpgrade.bounceFar in flyer(s.owner).upgradesOf(s.skill)
                    if (s.beam) {
                        s.trailX = s.x
                        s.trailY = s.y
                        s.beamStruck.clear()
                    }
                    // Láser de calor: su haz (solo se dibuja) vuelve a salir del punto del rebote.
                    if (s.skill.special is HeatLaserSkill) {
                        s.trailX = s.x
                        s.trailY = s.y
                    }
                    // Tras rebotar se vuelve a tirar la confianza: si sale, ya puede dar al rival.
                    s.canHit = random.nextDouble() < flyer(s.owner).hitChance
                } else if (s.skill.special is HeatLaserSkill) {
                    // Láser de calor: no se corta en el borde; su haz sigue hasta salir de la pantalla.
                    s.leaving = true
                    s.exitX = s.x.coerceIn(0.0, width)
                    s.exitY = s.y.coerceIn(0.0, height)
                } else {
                    it.remove() // chocó con el borde de la pantalla: se pierde
                }
            }
        }
        shots += reflected
        mergeForks(dt)
    }

    /**
     * Mejora de **Bifurcación II**: dos proyectiles bifurcados del mismo dueño y habilidad que se cruzan **se unen** en
     * uno, con la suma de sus daños y de sus tamaños (hasta SkillUpgrades.MERGE_MAX_SIZE). Sigue el camino del que se
     * lanzó más tarde; si vienen del mismo lanzamiento, el de uno de los dos al azar. Las que acaban de separarse
     * no cuentan hasta que dejan de tocarse ([DuelShot.touching]).
     */
    private fun mergeForks(dt: Double) {
        fun flying(s: DuelShot) = s.forkDepth > 0 && !s.leaving && !s.returning && s.fadeLeft < 0.0 && s.chargeLeft <= 0.0
        val forked = shots.filter { flying(it) && SkillUpgrade.fork2 in flyer(it.owner).upgradesOf(it.skill) }
        if (forked.size < 2) return
        val gone = mutableSetOf<DuelShot>()
        for (i in forked.indices) for (j in i + 1 until forked.size) {
            val a = forked[i]
            val b = forked[j]
            if (a in gone || b in gone || a.owner != b.owner || a.skill != b.skill) continue
            // Lo más cerca que han pasado en este fotograma: así no se cruzan entre dos sin verse.
            val dx = b.x - a.x
            val dy = b.y - a.y
            val distance = distanceToSegment(0.0, 0.0, dx - (b.vx - a.vx) * dt, dy - (b.vy - a.vy) * dt, dx, dy)
            val touch = hitRadius * 0.5 * (a.hitSizeFactor + b.hitSizeFactor) * hitBoxOf(a.skill)
            if (b in a.touching) {
                if (hypot(dx, dy) > touch) {
                    a.touching -= b
                    b.touching -= a
                }
                continue
            }
            if (distance > touch) continue
            val newer = when {
                a.launchedAt > b.launchedAt -> a
                b.launchedAt > a.launchedAt -> b
                else -> if (random.nextBoolean()) a else b
            }
            val other = if (newer === a) b else a
            newer.skill = newer.skill.replica((newer.skill.power + other.skill.power) / newer.skill.power)
            newer.sizeFactor = min(newer.sizeFactor + other.sizeFactor, SkillUpgrades.MERGE_MAX_SIZE * max(newer.fullSize, other.fullSize))
            newer.canHit = newer.canHit || other.canHit
            newer.bouncesLeft = max(newer.bouncesLeft, other.bouncesLeft)
            newer.forkDepth = max(newer.forkDepth, other.forkDepth)
            newer.absorbed += other.absorbed
            newer.isCharged = newer.isCharged || other.isCharged
            newer.critical = newer.critical || other.critical
            newer.beamStruck += other.beamStruck
            gone += other
        }
        shots.removeAll { it in gone }
    }

    /** Si [s] puede dividirse aún (Bifurcación): le quedan divisiones según las mejoras de su dueño. */
    private fun canFork(s: DuelShot): Boolean =
        s.forkDepth < SkillUpgrades.forks(flyer(s.owner).upgradesOf(s.skill))

    /**
     * Bifurcación: las dos mitades de [s] que salen de ([x], [y]) hacia [angle] ± SkillUpgrades.FORK_ANGLE
     * a [speed]. Cada una, con la mitad de daño (SkillUpgrades.FORK_POWER, como una réplica) y, solo la primera vez,
     * de zona de golpe (SkillUpgrades.FORK_SIZE), los rebotes que le quedaban y una división más hecha; cada
     * una vuelve a tirar la confianza para ver si puede dar al rival, y pueden acertar las dos.
     */
    private fun forkShots(s: DuelShot, x: Double, y: Double, angle: Double, speed: Double): List<DuelShot> {
        val owner = flyer(s.owner)
        val skill = s.skill.replica(SkillUpgrades.FORK_POWER)
        // Al volver a dividirse (Bifurcación II) ya no pierden tamaño.
        val size = if (s.forkDepth == 0) SkillUpgrades.FORK_SIZE else 1.0
        effects += DuelEffect(DuelEffect.Kind.Impact, x, y, skill = s.skill, side = s.owner)
        return listOf(-1.0, 1.0).map { side ->
            val a = angle + side * SkillUpgrades.FORK_ANGLE
            DuelShot(
                s.owner, skill, x, y, cos(a) * speed, sin(a) * speed,
                sizeFactor = s.sizeFactor * size,
                bouncesLeft = s.bouncesLeft,
                breakBonus = s.breakBonus,
                canHit = random.nextDouble() < owner.hitChance,
                ray = s.ray,
                beam = s.beam,
            ).also {
                it.forkDepth = s.forkDepth + 1
                it.absorbed = s.absorbed * SkillUpgrades.FORK_POWER
                it.critical = s.critical
                it.isCharged = s.isCharged
                it.upgradeSize = s.upgradeSize * size
                it.fullSize = s.fullSize.takeIf { _ -> s.forkDepth > 0 } ?: s.sizeFactor
                it.launchedAt = if (s.forkDepth == 0) time - s.age else s.launchedAt
            }
        }.also { (one, two) ->
            one.touching += two
            two.touching += one
        }
    }

    /**
     * Mueve una Pesadilla que vuelve ([DuelShot.returning]): en línea recta, en la dirección que
     * tomó al golpear (hacia donde estaba su dueño). Si en este fotograma pasa por su dueño, la
     * atrapa (su siguiente ataque es crítico); si sale de la pantalla, se deshace. Devuelve si hay
     * que quitarla.
     */
    private fun returnNightmare(s: DuelShot, dt: Double): Boolean {
        val owner = flyer(s.owner)
        val fromX = s.x
        val fromY = s.y
        s.x += s.vx * dt
        s.y += s.vy * dt
        s.age += dt
        if (owner.alive && distanceToSegment(owner.x, owner.y, fromX, fromY, s.x, s.y) <= hitRadiusOf(owner) + shotExtraRadius(s)) {
            owner.nightmareCrit = true
            effects += DuelEffect(DuelEffect.Kind.Impact, owner.x, owner.y, skill = s.skill, side = s.owner, scale = 0.6)
            return true
        }
        return s.x < 0.0 || s.x > width || s.y < 0.0 || s.y > height
    }

    /**
     * Remolino del Vendaval que crece ([DuelShot.chargeLeft]): se queda quieto, crece de
     * GaleSkill.startSize a maxSize y atrae; al acabar sale hacia el enemigo más cercano a su dueño,
     * apuntando como un disparo normal (la confianza decide si va directo o desviado) pero pudiendo
     * golpear siempre: la atracción puede meter en él a un enemigo al que iba a rozar. Devuelve si hay
     * que quitarlo (su dueño ha caído).
     */
    private fun chargeWhirl(s: DuelShot, dt: Double): Boolean {
        val rules = s.skill.special as GaleSkill
        val owner = flyer(s.owner)
        if (!owner.alive) return true
        s.age += dt
        s.chargeLeft = max(0.0, s.chargeLeft - dt)
        val grown = 1 - s.chargeLeft / rules.chargeSeconds
        s.sizeFactor = s.upgradeSize * (rules.startSize + (rules.maxSize - rules.startSize) * grown)
        whirlPull(s, rules, dt)
        if (s.chargeLeft > 0.0) return false
        val target = other(owner)
        val (angle, _) = aimFrom(owner, s.x, s.y, target.x, target.y, extra = shotExtraRadius(s))
        s.vx = cos(angle) * s.launchSpeed
        s.vy = sin(angle) * s.launchSpeed
        s.canHit = true
        return false
    }

    /**
     * El remolino [s] atrae hacia su centro a los enemigos que estén a menos de
     * GaleSkill.pullRadiusFactor veces su radio (más el suyo): a GaleSkill.pullSpeed en el centro y
     * cada vez menos hacia el borde de esa zona. No es absoluta: un pájaro rápido que pasa por el
     * borde se escapa; uno que queda muy cerca de su camino acaba dentro.
     */
    private fun whirlPull(s: DuelShot, rules: GaleSkill, dt: Double) {
        val radius = hitRadius * s.sizeFactor * rules.pullRadiusFactor
        for (target in enemiesOf(s.owner)) {
            val dx = s.x - target.x
            val dy = s.y - target.y
            val distance = hypot(dx, dy)
            val reach = radius + hitRadiusOf(target)
            if (distance >= reach || distance < 1.0) continue
            val step = min(distance, rules.pullSpeed * (1 - distance / reach) * dt)
            target.x += dx / distance * step
            target.y += dy / distance * step
            clampInside(target)
        }
    }

    /** Las esquirlas en que se parte la aguja [s] al golpear a [struck] (IceNeedleSkill). */
    private fun shardsOf(s: DuelShot, struck: DuelFlyer, rules: IceNeedleSkill): List<DuelShot> {
        val speed = hypot(s.vx, s.vy)
        val angle = s.angle
        return (0 until rules.shards).map { i ->
            // Repartidas entre −spread y +spread (con 2: una a cada lado).
            val off = if (rules.shards == 1) 0.0 else -rules.spreadRadians + 2 * rules.spreadRadians * i / (rules.shards - 1)
            DuelShot(
                s.owner, s.skill, s.x, s.y, cos(angle + off) * speed, sin(angle + off) * speed,
                sizeFactor = rules.sizeFactor, shard = true,
            ).also { it.ignore = struck }
        }
    }

    /**
     * Lanza de luz, fase de láser: va de su dueño al borde y gira cada fotograma hacia el enemigo
     * más cercano ([other]), con el desvío del tiro si falló; al salir el rayo se queda fijo. Cada
     * ataque enemigo que lo cruza (a DuelBalance.LIGHT_BREAK_RADIUS_FRACTION de la línea) tira una
     * vez con la probabilidad de romper de la luz (extra de luz + mejoras de romper): si sale, el
     * láser lo absorbe como un proyectil de luz (lo quita, carga el rayo y gasta el extra). Al
     * acabarse sale el rayo arcoíris desde donde esté su dueño.
     */
    private fun updateAimLasers(dt: Double) {
        val it = aimLasers.iterator()
        while (it.hasNext()) {
            val l = it.next()
            val owner = flyer(l.owner)
            if (!owner.alive) {
                it.remove()
                continue
            }
            val target = other(owner)
            if (target.alive) l.angle = atan2(target.y - owner.y, target.x - owner.x) + l.missOffset
            val (ex, ey) = edgeFrom(owner.x, owner.y, l.angle)
            val reach = birdSize * DuelBalance.LIGHT_BREAK_RADIUS_FRACTION
            val length = hypot(ex - owner.x, ey - owner.y)
            val steps = max(1, ceil(length / reach).toInt())
            val enemySide = if (l.owner == DuelSide.Player) DuelSide.Opponent else DuelSide.Player
            for (i in 0..steps) {
                val px = owner.x + (ex - owner.x) * i / steps
                val py = owner.y + (ey - owner.y) * i / steps
                for (thing in enemyAttacksNear(enemySide, px, py, reach)) {
                    if (!l.rolled.add(thing.ref)) continue
                    if (random.nextDouble() >= owner.lightExtra + l.breakBonus) continue
                    thing.remove?.invoke() ?: continue
                    effects += DuelEffect(DuelEffect.Kind.Impact, thing.x, thing.y, skill = l.skill, side = l.owner)
                    l.absorbed += thing.damage * DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION
                    l.charged = true
                    spendLightExtra(owner)
                }
            }
            l.left -= dt
            if (l.left > 0.0) continue
            it.remove()
            shots += DuelShot(
                l.owner, l.skill, owner.x, owner.y, cos(l.angle) * l.speed, sin(l.angle) * l.speed,
                sizeFactor = l.sizeFactor, bouncesLeft = l.bounces, breakBonus = l.breakBonus,
                canHit = l.canHit, beam = true,
            ).also {
                it.absorbed = l.absorbed
                it.isCharged = l.charged
                it.critical = l.critical
            }
        }
    }

    /**
     * Zonas de fuego del Láser de calor: se consumen y queman (un golpe de fuego) al enemigo que
     * toque su círculo, como mucho una vez cada HeatLaserSkill.hitCooldown por zona y enemigo.
     */
    private fun updateFireZones(dt: Double) {
        val it = fireZones.iterator()
        while (it.hasNext()) {
            val z = it.next()
            z.left -= dt
            z.age += dt
            if (z.left <= 0.0) {
                it.remove()
                continue
            }
            val rules = z.skill.special as? HeatLaserSkill ?: continue
            for (k in z.cooldowns.keys.toList()) z.cooldowns[k] = z.cooldowns.getValue(k) - dt
            val radius = birdSize * rules.radiusFraction
            for (e in enemiesOf(z.owner)) {
                if ((z.cooldowns[e] ?: 0.0) > 0.0) continue
                if (hypot(e.x - z.x, e.y - z.y) > radius + hitRadiusOf(e)) continue
                strike(e, z.owner, z.skill, e.x - z.x, e.y - z.y, showImpact = false)
                z.cooldowns[e] = rules.hitCooldown
            }
        }
    }

    /** Daño de un golpe de [attacker] al empezar el duelo: el de un golpe a tope escalado por su daño actual. */
    fun hitDamage(attacker: DuelFighter): Double {
        val stats = attacker.stats
        val fraction = if (stats.maxDamage <= 0.0) 1.0 else (stats.damage / stats.maxDamage).coerceIn(0.0, 1.0)
        return DuelBalance.HIT_DAMAGE * fraction * (1 + attacker.bonus.damage)
    }

    /** Daño de un golpe de [attacker] ahora: el de [hitDamage] por su frenesí (DuelFlyer.frenzy). */
    fun hitDamage(attacker: DuelFlyer): Double {
        val stats = attacker.fighter.stats
        val base = if (stats.maxDamage <= 0.0) 1.0 else stats.damage / stats.maxDamage
        return DuelBalance.HIT_DAMAGE * base.coerceIn(0.0, 1.0) * (1 + attacker.fighter.bonus.damage) * attacker.frenzy *
            (if (beta != null && attacker.side == DuelSide.Player) beta.damage else 1.0)
    }

    /** Segundos de gracia que quedan antes de que empiece el frenesí. */
    val graceLeft: Double get() = max(0.0, DuelBalance.FRENZY_GRACE_SECONDS - fightClock)

    /** El mayor frenesí de los que están en la arena (el que muestra el aviso de arriba). */
    val arenaFrenzy: Double get() = flyers.filter { it.alive }.maxOfOrNull { it.frenzy } ?: 1.0

    /**
     * Si hay frenesí en este combate: no lo hay si alguno de los que están en la arena lleva **3
     * habilidades** equipadas (pasiva, automática y manual).
     */
    val frenzyEnabled: Boolean
        get() = flyers.none { it.fighter.passiveSkill != null && it.fighter.autoSkill != null && it.fighter.manualSkill != null }

    /**
     * Hace crecer el frenesí de todos los que vuelan ([dt] segundos): nada durante la gracia, ni nunca
     * si no hay frenesí ([frenzyEnabled]).
     */
    private fun growFrenzy(dt: Double) {
        // El reloj es el del combate ([fightClock], que avanza en [update]).
        if (fightClock < DuelBalance.FRENZY_GRACE_SECONDS || !frenzyEnabled) return
        for (f in flyers) if (f.alive) f.frenzy += DuelBalance.FRENZY_PER_SECOND * dt
    }

    /**
     * Un golpe de [skill] (de [by]) a [target]: el daño de un golpe × [damageFactor] con
     * [effect] (por defecto, el de la habilidad). ([dirX], [dirY]) es hacia dónde iba, para el
     * empujón del aire.
     * [earthBonus]: cuánta resistencia de tierra gana [by] (1: la de un golpe de tierra; 0: ninguna); [airBonus], lo
     * mismo con la prisa del aire.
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
        bonusDamage: Double = 0.0,
        impactScale: Double = 1.0,
        critical: Boolean = false,
        earthBonus: Double = 1.0,
        airBonus: Double = 1.0,
    ) {
        if (showImpact) effects += DuelEffect(DuelEffect.Kind.Impact, target.x, target.y, skill = skill, side = by, scale = impactScale)
        val attacker = flyer(by)
        if (time - (lastImpactSound[skill.id] ?: Double.NEGATIVE_INFINITY) >= IMPACT_SOUND_GAP) {
            lastImpactSound[skill.id] = time
            onImpact?.invoke(skill, skill.element ?: attacker.fighter.element)
        }
        // Señuelo: cada golpe le quita capas según su tipo (con un momento de gracia), sin efectos ni daño.
        if (decoyRun != null && target.side == DuelSide.Opponent) {
            if (target.decoyGrace > 0.0 || !target.alive) return
            target.decoyGrace = DecoyRules.HIT_GRACE_SECONDS
            attacker.hitsLanded++
            statsOf(by).hits++
            decoyHit(decoyRun, target, skill, skill.element ?: attacker.fighter.element)
            return
        }
        attacker.hitsLanded++
        statsOf(by).hits++
        // Campaña Beta: cada acierto da oro de combate (y vida, con su carta).
        if (beta != null && by == DuelSide.Player) {
            beta.hit()
            if (beta.healPerHit > 0.0 && attacker.alive) heal(attacker, beta.healPerHit)
        }
        // Luz: con extra de confianza, el golpe es crítico (× 1 + extra) y lo gasta (vuelve a 100);
        // después, todo acierto de luz (crítico o no) le sube la confianza (ver gainLightConfidence).
        var multiplier = 1.0
        if (skill.element == PetElement.light) {
            val extra = attacker.lightExtra
            if (extra > 0.0) {
                multiplier = 1 + extra
                spendLightExtra(attacker)
            }
            gainLightConfidence(attacker, attacker.effectFactorOf(skill))
        }
        // Lanzado con la Pesadilla atrapada ([critical]): crítico, con tanto daño de más como
        // confianza le falta al enemigo (al 20 % de su confianza, +80 %).
        if (critical) multiplier *= 1 + missingConfidence(target)
        // El daño (con el crítico de luz) más lo absorbido ([bonusDamage], proyectiles de luz
        // cargados), menos lo que ahorra la resistencia del que lo recibe.
        // Con las mejoras de daño de la habilidad (y la mitad en una réplica: damageFactorOf).
        // Ola de calor: golpeado dentro de una zona ardiente, recibe más.
        if (inZone(target, by, ZoneKind.heat)) multiplier *= 1 + SkillUpgrades.HEAT_ZONE_DAMAGE
        val damage = (hitDamage(attacker) * damageFactor * multiplier * attacker.damageFactorOf(skill) + bonusDamage) * (1 - target.resistance)
        // Mejora de utilidad: el efecto de su elemento, × esto (sobre el valor base de la habilidad).
        val boost = attacker.effectFactorOf(skill)
        target.flash = DuelBalance.HURT_FLASH
        // Aire: cada golpe le da velocidad de vuelo a quien lo lanza (hasta el tope).
        if (skill.element == PetElement.air) {
            attacker.flightHaste = min(DuelBalance.AIR_FLIGHT_MAX, attacker.flightHaste + DuelBalance.AIR_FLIGHT_PER_HIT * airBonus * boost)
            attacker.projectileHaste = min(DuelBalance.AIR_PROJECTILE_MAX, attacker.projectileHaste + DuelBalance.AIR_PROJECTILE_PER_HIT * airBonus * boost)
        }
        // Electricidad: cada golpe le da velocidad de ataque a quien lo lanza (hasta el tope).
        if (skill.element == PetElement.electric) {
            attacker.attackHaste = min(DuelBalance.ELECTRIC_ATTACK_MAX, attacker.attackHaste + DuelBalance.ELECTRIC_ATTACK_PER_HIT)
        }
        // Tierra: cada golpe le da resistencia a quien lo lanza, durante el resto del combate (hasta el tope).
        if (skill.element == PetElement.earth && earthBonus > 0.0) {
            attacker.resistance = min(DuelBalance.MAX_RESISTANCE, attacker.resistance + DuelBalance.RESISTANCE_PER_EARTH_HIT * earthBonus * boost)
        }
        // Daño de un estallido de fuego, si lo ha habido (lo que se enseña en vez del golpe).
        var burst: Double? = null
        when (effect) {
            DirectDamageEffect -> target.health -= damage
            is BurnEffect -> {
                // Sin daño instantáneo: el daño del golpe se reparte en una quemadura (la
                // resistencia se aplica al quemar, en [hurt]). Ver [burn].
                val raw = damage / (1 - target.resistance).coerceAtLeast(1e-9)
                burst = burn(target, attacker, raw * effect.damageMultiplier, skill, combustion = boost)
                // Cada acierto de fuego añade un tick a sus quemaduras siguientes; uno que estalla, dos
                // (DuelBalance.FIRE_BURST_EXTRA_TICKS de más).
                attacker.fireHits += 1 + (if (burst != null) DuelBalance.FIRE_BURST_EXTRA_TICKS else 0)
            }
            is SlowEffect -> {
                target.health -= damage
                soak(target, attacker, effect, skill, boost)
                attacker.waterHits++
            }
            is KnockbackEffect -> {
                // En el duelo el aire no empuja al rival: el que sale despedido es quien dispara
                // (retroceso, ver [fire]).
                target.health -= damage
            }
            is ConfidenceLossEffect -> {
                target.health -= damage
                darkHit(target, by, skill, effect.points * boost)
            }
            is ParalyzeEffect -> {
                target.health -= damage
                paralyze(target, effect.seconds * boost, DuelParalysis.Shocked)
            }
            LifeStealEffect -> if (skill.special is FangsConeSkill && target.isBleeding) {
                // Fauces sobre un enemigo que ya sufre robo de vida: cuenta como acierto de sangre
                // (primero sube la curación) y lo que le quedaba se inflige y se cura de golpe; no
                // le aplica otro robo.
                attacker.bloodHits++
                target.bleed?.healFactor = boost
                burst = bloodBurst(target)
            } else {
                // Sin daño instantáneo, como el fuego: el daño del golpe se reparte en ticks que
                // le roban vida (la resistencia se aplica en cada tick, en [hurt]). Ver [bleed].
                val raw = damage / (1 - target.resistance).coerceAtLeast(1e-9)
                bleed(target, attacker, raw, vampiric = skill.special is VampirismSkill, skill = skill)
                target.bleed?.healFactor = boost
                attacker.bloodHits++
            }
        }
        val shown = burst ?: if (effect is BurnEffect) damage * effect.damageMultiplier else damage
        effects += DuelEffect(
            DuelEffect.Kind.DamageText, target.x, target.y - birdSize * 0.45,
            side = target.side, text = "-${shown.toInt().coerceAtLeast(1)}",
        )
        upgradeHit(target, attacker, skill)
    }

    /**
     * Lo que hacen al acertar las mejoras de utilidad de rango 3 y 4 (las que salen de Réplica):
     * - **Estática**: un ataque de agua (activas de agua 1 y 2) sobre un enemigo cargado le da un
     *   golpe más (de quien lo lanza, con su resistencia) y la parálisis de la electricidad, y le
     *   gasta la carga; un acierto con Estática lo carga.
     * - **Bruma**: deja una niebla donde está el enemigo, para todo el combate.
     * (La Velocidad del rayo no va al acertar sino cuando el rayo toca a su dueño: [moveStraightRay].)
     */
    private fun upgradeHit(target: DuelFlyer, attacker: DuelFlyer, skill: PetSkillEntity) {
        val upgrades = attacker.upgradesOf(skill)
        if (target.staticCharged && SkillUpgrades.isWaterAttack(skill) && target.alive) {
            target.staticCharged = false
            val damage = hitDamage(attacker) * (1 - target.resistance)
            target.health -= damage
            paralyze(target, ELECTRIC_PARALYSIS, DuelParalysis.Shocked)
            effects += DuelEffect(DuelEffect.Kind.Impact, target.x, target.y, skill = PetSkillsCatalog.electricBolt, side = attacker.side)
            effects += DuelEffect(
                DuelEffect.Kind.DamageText, target.x + birdSize * 0.3, target.y - birdSize * 0.7,
                side = target.side, text = "-${damage.toInt().coerceAtLeast(1)}",
            )
        }
        if (SkillUpgrade.staticCharge in upgrades && skill.element == PetElement.electric) target.staticCharged = true
        if (SkillUpgrade.mist in upgrades) mists += DuelMist(attacker.side, target.x, target.y, dark = skill.element == PetElement.darkness)
    }

    /** Radio de una Bruma (unidades). */
    val mistRadius: Double get() = birdSize * SkillUpgrades.MIST_RADIUS

    /**
     * Las Brumas: crecen en edad (solo para dibujarlas) y cada pájaro recibe lo que le frenan las
     * del rival que lo cubren (su centro dentro del círculo): cada una, SkillUpgrades.MIST_SLOW,
     * hasta SkillUpgrades.MIST_MAX_SLOW.
     */
    private fun updateMists(dt: Double) {
        for (m in mists) m.age += dt
        val r = mistRadius
        for (f in flyers) {
            val inside = mists.count { it.owner != f.side && hypot(f.x - it.x, f.y - it.y) <= r }
            f.mistSlow = min(SkillUpgrades.MIST_MAX_SLOW, inside * SkillUpgrades.MIST_SLOW)
        }
    }

    /** Si [f] toca una zona de tipo [kind] de [owner]. */
    private fun inZone(f: DuelFlyer, owner: DuelSide, kind: ZoneKind): Boolean =
        zones.any { it.owner == owner && it.kind == kind && hypot(f.x - it.x, f.y - it.y) <= it.radius + hitRadiusOf(f) }

    /**
     * Las zonas de la Réplica de las activas 5: crecen en edad (solo para dibujarlas) y cambian lo que vuela quien las
     * dejó (electricidad) o lo que falla su enemigo (luz) mientras las toca. Varias iguales no se suman. Las de sangre y
     * las ardientes actúan al curarse ([bloodZoneHeal]) y al golpear ([strike]).
     */
    private fun updateZones(dt: Double) {
        for (z in zones) z.age += dt
        for (f in flyers) {
            f.zoneSpeed = if (inZone(f, f.side, ZoneKind.static)) 1 + SkillUpgrades.STATIC_ZONE_SPEED else 1.0
            f.zoneMiss = if (inZone(f, rivalOf(f.side), ZoneKind.light)) SkillUpgrades.LIGHT_ZONE_MISS else 0.0
        }
    }

    /** Cuánto más se cura el rival de [f] con lo que [f] sangra: más, dentro de una nube de sangre suya. */
    private fun bloodZoneHeal(f: DuelFlyer): Double =
        if (inZone(f, rivalOf(f.side), ZoneKind.blood)) 1 + SkillUpgrades.BLOOD_ZONE_HEAL else 1.0

    /**
     * Si alguno se ha quedado sin vida, el otro gana. Si caen los dos a la vez, gana el que
     * menos por debajo de cero ha quedado (y, si empatan, tu mascota).
     */
    private fun checkWinner() {
        // Rivales que caen (si quedan otros de su oleada): se quitan de la arena.
        if (opponents.any { it.alive }) {
            opponents.firstOrNull { it.alive }?.let { lastOpponent = it }
            opponents.removeAll { !it.alive }
        }
        // Cae tu mascota y quedan otras en el equipo: sale la siguiente.
        if (!player.alive && opponents.any { it.alive } && waiting.isNotEmpty()) {
            nextPlayer()
            return
        }
        // Cae la oleada entera y quedan más: sale la siguiente.
        if (player.alive && opponents.none { it.alive } && pendingWaves.isNotEmpty()) {
            if (beta == null) nextWave()
            else {
                clearArena()
                destination = null
                beta.pause()
            }
            return
        }
        val p = player.alive
        val o = opponents.any { it.alive }
        winner = when {
            // Se acaba el tiempo: gana el que más vida tenga (tu pájaro contra los rivales en pie, sumados).
            p && o && timeLeft <= 0.0 ->
                if (player.health >= opponents.filter { it.alive }.sumOf { it.health }) DuelSide.Player else DuelSide.Opponent
            p && o -> null
            p -> DuelSide.Player
            o -> DuelSide.Opponent
            else -> if (player.health >= opponent.health) DuelSide.Player else DuelSide.Opponent
        }
        if (!o) opponents.firstOrNull()?.let { lastOpponent = it }
        if (winner != null) clearArena()
    }

    /** Al acabar: quita de la arena todos los ataques y deja a los pájaros quietos. */
    private fun clearArena() {
        run {
            shots.clear()
            purgatories.clear()
            fireZones.clear()
            aimLasers.clear()
            iceBolts.clear()
            meteors.clear()
            chainBolts.clear()
            chainLines.clear()
            armies.clear()
            darkBirds.clear()
            tornadoes.clear()
            blasts.clear()
            marks.clear()
            cones.clear()
            replicas.clear()
            flyers.forEach {
                it.castingLeft = 0.0
                it.recoilLeft = 0.0
                it.prismCharges = 0
                it.prismLeft = 0.0
                it.health = max(0.0, it.health)
                it.meteorRainLeft = 0.0
            }
        }
    }

    /**
     * Choques entre pájaros enemigos: cuando tu pájaro y un rival se tocan, no se hacen daño, pero
     * cada uno le aplica al otro el efecto de su pasiva al chocar, si la lleva ([touchEffect]), los
     * dos se quedan quietos un instante (DuelBalance.BUMP_STOP_SECONDS) con un destello en el punto
     * del choque, y salen rebotados en sentidos opuestos.
     */
    private fun bumpCollisions() {
        val p = player
        if (!p.alive || p.bumpCooldown > 0.0) return
        for (o in opponents) {
            if (!o.alive || o.bumpCooldown > 0.0) continue
            var dx = o.x - p.x
            var dy = o.y - p.y
            var distance = hypot(dx, dy)
            // La pasiva al chocar con la mejora de Tamaño alcanza más lejos.
            val touch = hitRadiusOf(p) * p.sizeOf(p.touchSkill) + hitRadiusOf(o) * o.sizeOf(o.touchSkill)
            if (distance > touch) continue
            if (distance < 1e-6) {
                dx = 1.0; dy = 0.0; distance = 1.0
            }
            val nx = dx / distance
            val ny = dy / distance
            // Al llegar a quien lo hechizó, el hechizo se rompe.
            if (p.charmedBy == o) breakCharm(p)
            if (o.charmedBy == p) breakCharm(o)
            touchEffect(p, o, nx, ny)
            touchEffect(o, p, -nx, -ny)
            // Velocidad del rayo II: con la Velocidad del rayo encima, el choque además paraliza y,
            // en vez de rebotar, lo atraviesa.
            val pRams = p.isLightningFast && p.lightningRam
            val oRams = o.isLightningFast && o.lightningRam
            if (pRams) paralyze(o, ELECTRIC_PARALYSIS, DuelParalysis.Shocked)
            if (oRams) paralyze(p, ELECTRIC_PARALYSIS, DuelParalysis.Shocked)
            if (pRams || oRams) passThrough(p, o) else bounceApart(p, o, touch)
            // El destello del choque, con la partícula del elemento de cada uno.
            val mx = (p.x + o.x) / 2
            val my = (p.y + o.y) / 2
            for (f in listOf(p, o)) {
                effects += DuelEffect(DuelEffect.Kind.Impact, mx, my, skill = PetSkillsCatalog.byElement[f.fighter.element]?.firstOrNull(), side = f.side)
            }
            return
        }
    }

    /**
     * Velocidad del rayo II: [a] y [b] se cruzan sin rebotar ni pararse (cada uno sigue con su
     * velocidad); solo esperan DuelBalance.BUMP_COOLDOWN_SECONDS para no volver a chocar mientras
     * se atraviesan.
     */
    private fun passThrough(a: DuelFlyer, b: DuelFlyer) {
        for (f in listOf(a, b)) f.bumpCooldown = DuelBalance.BUMP_COOLDOWN_SECONDS * f.cooldownFactorOf(f.touchSkill)
    }

    /**
     * [a] y [b] rebotan como en un choque: se separan hasta estar a [touch] (si estaban más cerca),
     * salen cada uno hacia su lado con su velocidad, se quedan quietos un instante
     * (DuelBalance.BUMP_STOP_SECONDS) y no vuelven a chocar hasta DuelBalance.BUMP_COOLDOWN_SECONDS.
     */
    private fun bounceApart(a: DuelFlyer, b: DuelFlyer, touch: Double = hypot(b.x - a.x, b.y - a.y)) {
        var dx = b.x - a.x
        var dy = b.y - a.y
        var distance = hypot(dx, dy)
        if (distance < 1e-6) {
            dx = 1.0; dy = 0.0; distance = 1.0
        }
        val nx = dx / distance
        val ny = dy / distance
        val push = max(0.0, touch - distance) / 2
        a.x -= nx * push; a.y -= ny * push
        b.x += nx * push; b.y += ny * push
        clampInside(a)
        clampInside(b)
        val sa = hypot(a.vx, a.vy).coerceAtLeast(DuelBalance.MIN_SPEED)
        val sb = hypot(b.vx, b.vy).coerceAtLeast(DuelBalance.MIN_SPEED)
        a.vx = -nx * sa; a.vy = -ny * sa
        b.vx = nx * sb; b.vy = ny * sb
        if (abs(a.vx) > 1e-6) a.facingRight = a.vx > 0
        if (abs(b.vx) > 1e-6) b.facingRight = b.vx > 0
        for (f in listOf(a, b)) {
            f.bumpLeft = DuelBalance.BUMP_STOP_SECONDS
            // Con la mejora de Enfriamiento de su pasiva al chocar, puede volver a chocar antes.
            f.bumpCooldown = DuelBalance.BUMP_COOLDOWN_SECONDS * f.cooldownFactorOf(f.touchSkill)
        }
    }

    /**
     * Quemadura de [by] sobre [target] con el daño de [hit] (un golpe; ver [dot]: 12 ticks más uno por
     * cada acierto de fuego que ya lleve [by]). Si [target] **ya estaba ardiendo**, la quemadura se
     * **colapsa**: estalla en llamas y le quita **de golpe** lo que le quedaba a la anterior más toda
     * la nueva (el mismo daño total, pero todo a la vez; cuantos más ticks, más estallido), y deja de
     * arder. Devuelve el daño del estallido (con la resistencia), o null si solo empieza a arder.
     */
    private fun burn(target: DuelFlyer, by: DuelFlyer, hit: Double, skill: PetSkillEntity, combustion: Double = 1.0): Double? {
        val next = dot(0.0, hit, by.fireHits, skill)
        if (!target.isBurning) {
            target.burns += next
            return null
        }
        // Combustión: con la mejora de utilidad de la habilidad, el estallido hace más daño ([combustion]).
        val total = (target.burns.sumOf { it.remaining } + next.remaining) * combustion
        target.burns.clear()
        val before = target.health
        hurt(target, total)
        effects += DuelEffect(DuelEffect.Kind.FireBurst, target.x, target.y, skill = skill, side = by.side)
        return before - target.health
    }

    /**
     * Robo de vida de [by] sobre [target] con el daño de [hit] (un golpe): los mismos ticks que una
     * quemadura (ver [dot]); de cada tick, [by] se cura su DuelFlyer.bloodHeal (ver [drainLife]). Se acumula con el que le quedaba. Con [vampiric] (o si ya lo era el que tenía),
     * no se gasta mientras esté dentro del círculo del Vampirismo del rival.
     */
    private fun bleed(target: DuelFlyer, by: DuelFlyer, hit: Double, vampiric: Boolean, skill: PetSkillEntity) {
        target.lifeStealAnchored = vampiric || (target.isBleeding && target.lifeStealAnchored)
        target.bleed = dot(target.bleed?.remaining ?: 0.0, hit, by.bloodHits, skill)
    }

    /**
     * Sistema de ticks común a fuego y sangre: el daño de [hit] se reparte en ticks de
     * DuelBalance.DOT_TICK_SECONDS; cada tick quita 1/12 del golpe (DuelBalance.DOT_BASE_TICKS).
     * Tiene 12 ticks más uno por cada acierto ([hits]) del mismo elemento que ya lleve el que
     * golpea (con 4 aciertos, 16 ticks: 16/12 del golpe en 4 s). **Se acumula**: lo que quedaba
     * por hacer ([leftover]) se suma y se reparte en los ticks nuevos (pega más fuerte, en el mismo tiempo).
     */
    private fun dot(leftover: Double, hit: Double, hits: Int, skill: PetSkillEntity): DuelBurn {
        val ticks = DuelBalance.DOT_BASE_TICKS + hits
        return DuelBurn(hit / DuelBalance.DOT_BASE_TICKS + leftover / ticks, ticks, skill)
    }

    /**
     * Enfriado de [by] sobre [target]: lo frena (vuelo y ataque) lo que diga [effect] y se le va pasando
     * a ticks de DuelBalance.DOT_TICK_SECONDS. Trae DuelBalance.DOT_BASE_TICKS (3 s) más uno por
     * cada acierto de agua que ya lleve [by]. **Se acumula** en las dos cosas: el freno nuevo se suma
     * al que le quedaba ahora (con −30 % y −30 %, hasta DuelBalance.WATER_MAX_SLOW, −50 %)
     * y sus ticks se suman a los que le quedaban; desde ahí baja a partes iguales en cada tick.
     */
    private fun soak(target: DuelFlyer, by: DuelFlyer, effect: SlowEffect, skill: PetSkillEntity, boost: Double = 1.0) {
        target.slowSkill = skill
        val tick = DuelBalance.DOT_TICK_SECONDS
        val ticks = DuelBalance.DOT_BASE_TICKS + by.waterHits
        // Los ticks enteros que le quedaban (el que está en curso cuenta entero).
        val leftTicks = if (target.isSlowed) ceil(target.slowLeft / tick - 1e-9) else 0.0
        // Con la mejora de utilidad, el freno de la habilidad es mayor ([boost]: −30 % pasa a −33 %).
        val slow = min(DuelBalance.WATER_MAX_SLOW, target.temporarySlow + (1 - effect.speedFactor) * boost)
        target.slowFactor = 1 - slow
        target.slowSeconds = (leftTicks + ticks) * tick
        target.slowLeft = target.slowSeconds
    }

    /**
     * Al chocar, si [from] lleva una **pasiva de nivel 1** (SkillRange.touch), le da a [to] **un
     * golpe** de su elemento, como un acierto de una de sus habilidades ([strike]): el daño de un
     * golpe con el efecto de su elemento (el fuego y la sangre, en ticks) y lo que ese elemento da a
     * quien golpea (aire: vuelo; electricidad: ataque; tierra: resistencia; luz: confianza y
     * crítico). Cuenta como acierto de su elemento. Con un aura (nivel 2) solo si tiene el centro de
     * su árbol (SkillUpgrade.coolingTouch) y se está recargando: entonces aplica la pasiva de nivel 1
     * de su elemento. Si no, no hace nada. ([dirX], [dirY]) es hacia dónde estaba [to].
     */
    private fun touchEffect(from: DuelFlyer, to: DuelFlyer, dirX: Double, dirY: Double) {
        val passive = from.fighter.passiveSkill?.takeIf { it.range == SkillRange.touch } ?: coolingTouchOf(from) ?: return
        strike(to, from.side, passive, dirX, dirY, showImpact = false)
    }

    /** La pasiva de nivel 1 que aplica el aura de [f] al chocar mientras se recarga, si tiene esa mejora. */
    private fun coolingTouchOf(f: DuelFlyer): PetSkillEntity? {
        val aura = auraOf(f) ?: return null
        if (f.auraCooldown <= 0.0 || !SkillUpgrades.coolingTouch(f.upgradesOf(aura))) return null
        return PetSkillsCatalog.touchByElement[aura.element]
    }

    /**
     * Sale la siguiente oleada de rivales por la derecha. Lo que habían dejado en la arena los de
     * la anterior desaparece; tu pájaro sigue como estaba.
     */
    private fun nextWave() {
        lastOpponent = opponents.firstOrNull() ?: lastOpponent
        val theirs = DuelSide.Opponent
        shots.removeAll { it.owner == theirs }
        replicas.removeAll { it.flyer.side == theirs }
        purgatories.removeAll { it.owner == theirs }
        fireZones.removeAll { it.owner == theirs }
        aimLasers.removeAll { it.owner == theirs }
        iceBolts.removeAll { it.owner == theirs }
        meteors.removeAll { it.owner == theirs }
        chainBolts.removeAll { it.owner == theirs }
        chainLines.removeAll { it.owner == theirs }
        armies.removeAll { it.owner == theirs }
        darkBirds.removeAll { it.owner == theirs }
        tornadoes.removeAll { it.owner == theirs }
        blasts.removeAll { it.owner == theirs }
        marks.removeAll { it.owner == theirs }
        cones.removeAll { it.owner == theirs }
        opponents.clear()
        opponents += spawn(pendingWaves.removeFirst())
        wave++
        // Cada oleada tiene su propio tiempo y es un combate nuevo para el frenesí: vuelve la gracia
        // y tu pájaro pierde lo que tuviera de frenesí.
        fightClock = 0.0
        player.frenzy = 1.0
        for (o in opponents) {
            clampInside(o)
            startOpponent(o)
            for (skill in o.skills) {
                val bolts = skill.special.orbitingBolts ?: continue
                repeat(bolts) { addIceBolt(o, bolts, skill) }
            }
        }
    }

    /**
     * Sale la siguiente mascota del equipo: entra por la izquierda, como al empezar. Lo que había
     * dejado en la arena la que ha caído (proyectiles, llamas, virotes, conos...) desaparece.
     */
    private fun nextPlayer() {
        retiredHits += player.hitsLanded
        val mine = DuelSide.Player
        shots.removeAll { it.owner == mine }
        purgatories.removeAll { it.owner == mine }
        fireZones.removeAll { it.owner == mine }
        aimLasers.removeAll { it.owner == mine }
        iceBolts.removeAll { it.owner == mine }
        meteors.removeAll { it.owner == mine }
        chainBolts.removeAll { it.owner == mine }
        chainLines.removeAll { it.owner == mine }
        armies.removeAll { it.owner == mine }
        darkBirds.removeAll { it.owner == mine }
        tornadoes.removeAll { it.owner == mine }
        blasts.removeAll { it.owner == mine }
        marks.removeAll { it.owner == mine }
        cones.removeAll { it.owner == mine }
        val fallenFrenzy = player.frenzy
        player = flyerOf(waiting.removeFirst())
        destination = null // iba la que ha caído
        // Sale con el frenesí de la que ha caído: el frenesí del duelo sigue (como la vida del rival),
        // y no llega en desventaja frente al rival.
        player.frenzy = max(player.frenzy, fallenFrenzy)
        player.fighter.petId?.let { if (it !in fought) fought += it }
        clampInside(player)
        launch(player, towardsRight = true)
        player.cooldown = DuelBalance.FIRST_SHOT_DELAY + random.nextDouble(0.0, 0.6)
        player.manualCooldown = DuelBalance.FIRST_SHOT_DELAY
        // La que sale lleva como manual la misma habilidad (1 o 2) que eligió el jugador.
        applySlotPreference(player)
        for (skill in player.fighter.skills) {
            val bolts = skill.special.orbitingBolts ?: continue
            repeat(bolts) { addIceBolt(player, bolts, skill) }
        }
    }

    // --- Campaña Beta ------------------------------------------------------------------------

    /** Una mascota del equipo en la pausa: su vida de ahora y si es la que lucha ([active]) o ha caído ([alive]). */
    class TeamMember(val fighter: DuelFighter, val health: Double, val active: Boolean) {
        val alive: Boolean get() = health > 0.0
    }

    /** La que lucha y las que esperan, con su vida (las caídas ya no salen). */
    val team: List<TeamMember>
        get() = listOf(TeamMember(player.fighter, player.health, active = true)) +
            waiting.map { TeamMember(it, it.petId?.let(bench::get)?.health ?: it.health, active = false) }

    /** En la pausa, coge [card]: lo que da vale para todo el equipo (Descanso cura al momento). */
    fun pickCard(card: BetaCard) {
        val run = beta ?: return
        val before = run.resistance
        if (!run.pick(card)) return
        for (f in bench.values + player) {
            f.resistance += run.resistance - before
            if (card == BetaCard.bandage) heal(f, f.maxHealth * BetaRun.BANDAGE)
        }
    }

    /** Compra (también luchando: vale desde ese momento) [upgrade] de [skill] para la mascota [petId] del equipo (BetaRun.canBuy). */
    fun buyUpgrade(petId: String, skill: PetSkillEntity, upgrade: SkillUpgrade) {
        val run = beta ?: return
        if (!run.buy(petId, skill, upgrade)) return
        (if (player.fighter.petId == petId) player else bench[petId])?.upgrades = run.boughtBy(petId)
    }

    /** En la pausa, sale a luchar la mascota [petId], que espera; la que luchaba ocupa su puesto, con la vida que tenga. */
    fun switchTo(petId: String) {
        if (beta?.phase != BetaRun.Phase.Pause) return
        val place = waiting.indexOfFirst { it.petId == petId }
        if (place < 0) return
        val old = player
        retiredHits += old.hitsLanded
        old.hitsLanded = 0
        player = flyerOf(waiting[place])
        old.fighter.petId?.let { bench[it] = old }
        waiting[place] = old.fighter
        clampInside(player)
        applySlotPreference(player)
    }

    /** Acaba la pausa: sale la siguiente oleada contra la mascota elegida. */
    private fun nextBetaWave(run: BetaRun) {
        run.resume()
        player.fighter.petId?.let { if (it !in fought) fought += it }
        launch(player, towardsRight = true)
        player.cooldown = DuelBalance.FIRST_SHOT_DELAY
        player.manualCooldown = min(player.manualCooldown, DuelBalance.FIRST_SHOT_DELAY)
        for (skill in player.fighter.skills) {
            val bolts = skill.special.orbitingBolts ?: continue
            repeat(bolts) { addIceBolt(player, bolts, skill) }
        }
        nextWave()
    }

    // --- Habilidades especiales --------------------------------------------------------------

    /** Paraliza a [target] [seconds] s. Congelarlo ([DuelParalysis.Frozen]) le quita además el enfriado entero. */
    private fun paralyze(target: DuelFlyer, seconds: Double, kind: DuelParalysis, skill: PetSkillEntity? = null) {
        target.paralyzedLeft = max(target.paralyzedLeft, seconds)
        target.paralysis = kind
        target.paralysisSkill = skill
        if (kind == DuelParalysis.Frozen) {
            target.slowLeft = 0.0
            target.slowSeconds = 0.0
            target.slowFactor = 1.0
        }
    }

    /** Purgatorio: rebota por los bordes a una fracción de la velocidad de su dueño y quema al tocar. */
    private fun updatePurgatories(dt: Double) {
        for (p in purgatories) {
            val radius = birdSize * DuelBalance.PURGATORY_RADIUS_FRACTION * p.size
            p.age += dt
            p.hitCooldown = max(0.0, p.hitCooldown - dt)
            val owner = flyer(p.owner)
            val rules = p.skill.special as PurgatorySkill
            val speed = hypot(owner.vx, owner.vy) * rules.speedFactor
            p.x += p.dirX * speed * dt
            p.y += p.dirY * speed * dt
            if (p.x < radius && p.dirX < 0 || p.x > width - radius && p.dirX > 0) p.dirX = -p.dirX
            if (p.y < radius && p.dirY < 0 || p.y > height - radius && p.dirY > 0) p.dirY = -p.dirY
            p.x = p.x.coerceIn(radius, max(radius, width - radius))
            p.y = p.y.coerceIn(radius, max(radius, height - radius))
            val target = if (p.hitCooldown <= 0.0) enemyAt(p.owner, p.x, p.y, radius) else null
            if (target != null) {
                strike(target, p.owner, p.skill, p.dirX, p.dirY, damageFactor = DuelBalance.PURGATORY_DAMAGE_FACTOR)
                p.hitCooldown = rules.hitCooldown
            }
        }
    }

    /** Añade un virote (toque helado o vampirismo; [bolts] en total), repartido entre los que ya giran. */
    private fun addIceBolt(f: DuelFlyer, bolts: Int, skill: PetSkillEntity) {
        val mine = iceBolts.filter { it.owner == f.side && it.skill == skill }
        val angle = mine.firstOrNull()?.let { it.angle + 2 * PI * mine.size / bolts } ?: random.nextDouble(0.0, 2 * PI)
        iceBolts += DuelIceBolt(f.side, skill, angle, f.sizeOf(skill)).also { placeIceBolt(it) }
    }

    private fun placeIceBolt(b: DuelIceBolt) {
        val owner = flyer(b.owner)
        val orbit = birdSize * DuelBalance.ICE_BOLT_ORBIT_FRACTION
        b.x = owner.x + cos(b.angle) * orbit
        b.y = owner.y + sin(b.angle) * orbit
    }

    /**
     * Toque helado al lanzarse: los virotes que giran alrededor de [f] salen disparados hacia
     * ([aimX], [aimY]) como proyectiles normales (con el efecto del agua). Cada uno vuelve a
     * aparecer al cabo de la recarga de la habilidad.
     */
    private fun fireIceBolts(f: DuelFlyer, skill: PetSkillEntity, aimX: Double, aimY: Double) {
        val mine = iceBolts.filter { it.owner == f.side && it.skill == skill }
        // Los de Vampirismo salen mucho más rápidos.
        val speed = DuelBalance.PROJECTILE_SPEED * (if (skill.special is VampirismSkill) DuelBalance.VAMPIRISM_BOLT_SPEED_FACTOR else 1.0)
        for (b in mine) {
            // Cada virote tira la confianza por su cuenta.
            val (angle, hits) = aimFrom(f, b.x, b.y, aimX, aimY)
            shots += DuelShot(f.side, skill, b.x, b.y, cos(angle) * speed, sin(angle) * speed, canHit = hits)
            iceBolts.remove(b)
        }
    }

    /**
     * Toque helado y Vampirismo (pasivas): los virotes giran alrededor de su dueño; el que toca al
     * rival le hace un golpe con el efecto de su elemento (la ralentización del agua o el robo de
     * vida de la sangre) y se gasta. Los que faltan vuelven al cabo de la recarga.
     */
    private fun updateIceBolts(dt: Double) {
        for (f in flyers) {
            val skill = f.fighter.skills.firstOrNull { it.special.orbitingBolts != null } ?: continue
            val bolts = skill.special.orbitingBolts!!
            // Los que faltan vuelven de uno en uno: uno cada BOLT_REGROW_SECONDS (÷ la velocidad de ataque).
            val regrow = if (f.attackSpeedRatio > 0.0) DuelBalance.BOLT_REGROW_SECONDS / f.attackSpeedRatio * f.cooldownFactorOf(skill) else Double.MAX_VALUE
            if (iceBolts.count { it.owner == f.side && it.skill == skill } >= bolts) {
                f.boltRegrowIn = regrow
            } else {
                f.boltRegrowIn -= dt
                if (f.boltRegrowIn <= 0.0) {
                    addIceBolt(f, bolts, skill)
                    f.boltRegrowIn += regrow
                }
            }
        }
        val it = iceBolts.iterator()
        while (it.hasNext()) {
            val b = it.next()
            val reach = birdSize * DuelBalance.ICE_BOLT_RADIUS_FRACTION * b.size
            b.angle += DuelBalance.ICE_BOLT_ANGULAR_SPEED * dt
            placeIceBolt(b)
            val target = enemyAt(b.owner, b.x, b.y, reach) ?: continue
            strike(target, b.owner, b.skill, -sin(b.angle), cos(b.angle))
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
            val ratio = f.attackSpeedRatio
            if (skill == null || rules == null || ratio <= 0.0) {
                f.meteorRainLeft = 0.0
                continue
            }
            // Uno cada everySeconds con la velocidad de ataque a tope; más lento si es menor.
            val every = rules.everySeconds / ratio * f.cooldownFactorOf(skill)
            f.meteorRainLeft = max(0.0, f.meteorRainLeft - dt)
            f.meteorIn -= dt
            while (f.meteorIn <= 0.0 && every > 0.0) {
                val m = edgeMargin
                meteors += DuelMeteor(
                    f.side, skill,
                    random.nextDouble(m, max(m + 1, width - m)), random.nextDouble(m, max(m + 1, height - m)),
                    f.sizeOf(skill),
                )
                f.meteorIn += every
            }
        }
        val it = meteors.iterator()
        while (it.hasNext()) {
            val m = it.next()
            val blast = birdSize * DuelBalance.METEOR_BLAST_FRACTION * m.size
            m.age += dt
            if (m.age < DuelBalance.METEOR_FALL_SECONDS) continue
            effects += DuelEffect(DuelEffect.Kind.Impact, m.x, m.y, skill = m.skill, side = m.owner)
            for (target in enemiesOf(m.owner).filter { hypot(it.x - m.x, it.y - m.y) <= blast }) {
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
     * rebotes; en cada uno deja un nodo y enciende la cadena entera: un rayo del pájaro (donde
     * está en ese momento) al primer nodo y uno de cada nodo al siguiente. El proyectil y cada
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
                    c.nodes += c.x to c.y
                    effects += DuelEffect(DuelEffect.Kind.Impact, c.x, c.y, skill = c.skill, side = c.owner)
                    // Se enciende la cadena entera: del pájaro (donde está ahora) al primer nodo, y
                    // de cada nodo al siguiente, hasta el de este rebote.
                    val owner = flyer(c.owner)
                    val points = listOf(owner.x to owner.y) + c.nodes
                    for ((a, b) in points.zipWithNext()) {
                        chainLines += DuelChainLine(c.owner, c.skill, a.first, a.second, b.first, b.second, rules.lineSeconds, c.size)
                    }
                }
            } else if (c.x < -birdSize || c.x > width + birdSize || c.y < -birdSize || c.y > height + birdSize) {
                it.remove() // sin rebotes: se pierde por el borde
                continue
            }
            val target = enemyAt(c.owner, c.x, c.y, hitRadius * (c.size - 1))
            if (target != null) {
                // El orbe golpea y desaparece.
                strike(target, c.owner, c.skill, c.vx, c.vy, damageFactor = DuelBalance.CHAIN_BOLT_DAMAGE_FACTOR, effect = DirectDamageEffect)
                paralyze(target, rules.stunSeconds, DuelParalysis.Shocked)
                it.remove()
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
            val target = if (l.hasHit) null else enemiesOf(l.owner).firstOrNull {
                distanceToSegment(it.x, it.y, l.x1, l.y1, l.x2, l.y2) <= hitRadiusOf(it) + hitRadius * (l.size - 1)
            }
            if (target != null) {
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

    /**
     * Golpe de oscuridad de [skill], lanzada por [by], sobre [target]:
     * - si ya tenía la **marca de oscuridad**, suelta un pájaro oscuro ([releaseDarkBird]);
     * - las activas le dejan la marca (o la renuevan); las pasivas, no;
     * - con la marca puesta, le quita hasta [points] de confianza, que vuelve al acabarse la marca;
     * - lo silencia (ver [silence]).
     */
    private fun darkHit(target: DuelFlyer, by: DuelSide, skill: PetSkillEntity, points: Double) {
        if (target.isDarkened) {
            flyer(by).darkBirdsReleased++
            releaseDarkBird(by, skill, target.x, target.y, from = target)
        }
        if (!PetSkillsCatalog.isPassive(skill)) {
            target.darkMark = DuelBalance.DARK_MARK_SECONDS
            target.darkSkill = skill
        }
        target.darkHitsTaken++
        silence(target, DuelBalance.DARK_SILENCE_SECONDS)
        if (!target.isDarkened) return
        // Como mucho le deja en DuelBalance.MIN_CONFIDENCE_FRACTION de su confianza máxima (−80 %).
        val floor = target.fighter.stats.maxConfidence * DuelBalance.MIN_CONFIDENCE_FRACTION
        val lost = min(points, max(0.0, target.confidence - floor))
        target.confidence -= lost
        target.darkLoss += lost
    }

    /**
     * Suelta un pájaro oscuro de [by] en ([x], [y]), hacia un lado al azar (en diagonal, para que recorra la
     * arena). [from] es el enemigo del que sale (null: lo invoca el Ejército espectral).
     */
    private fun releaseDarkBird(by: DuelSide, skill: PetSkillEntity, x: Double, y: Double, from: DuelFlyer? = null, size: Double = 1.0, damage: Double = 1.0) {
        val angle = PI / 4 + PI / 2 * random.nextInt(4) + (random.nextDouble() - 0.5) * PI / 4
        darkBirds += DuelDarkBird(by, skill, from, x, y, cos(angle), sin(angle), DuelBalance.DARK_BIRD_SIZE * size, damage)
    }

    /** Ejército espectral: cada uno va soltando sus pájaros oscuros desde donde esté quien lo lanzó, mientras siga vivo. */
    private fun updateArmies(dt: Double) {
        for (a in armies) {
            a.nextIn -= dt
            while (a.nextIn <= 0.0 && a.left > 0) {
                releaseDarkBird(a.owner, a.skill, a.caster.x, a.caster.y, size = a.size, damage = a.damage)
                a.left--
                a.nextIn += a.interval
            }
        }
        armies.removeAll { it.left <= 0 || !it.caster.alive }
    }

    /**
     * Los pájaros oscuros rebotan por los bordes hasta tocar a un enemigo de quien los soltó (al enemigo del que
     * salieron, solo pasada su gracia): 1 golpe de daño y le ponen o le renuevan la marca de oscuridad. No es el
     * golpe de una habilidad: ni suelta otro pájaro ni quita confianza.
     */
    private fun updateDarkBirds(dt: Double) {
        val m = edgeMargin
        val it = darkBirds.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b.age += dt
            b.x += b.dirX * DuelBalance.DARK_BIRD_SPEED * dt
            b.y += b.dirY * DuelBalance.DARK_BIRD_SPEED * dt
            if (b.x < m && b.dirX < 0 || b.x > width - m && b.dirX > 0) b.dirX = -b.dirX
            if (b.y < m && b.dirY < 0 || b.y > height - m && b.dirY > 0) b.dirY = -b.dirY
            b.x = b.x.coerceIn(m, max(m, width - m))
            b.y = b.y.coerceIn(m, max(m, height - m))
            val target = enemiesOf(b.owner).firstOrNull { e ->
                !(b.inGrace && e === b.from) &&
                    hypot(e.x - b.x, e.y - b.y) <= birdSize * DuelBalance.DARK_BIRD_HIT_FRACTION * e.fighter.sizeFactor * b.size
            } ?: continue
            val damage = hitDamage(flyer(b.owner)) * DuelBalance.DARK_BIRD_DAMAGE_FACTOR * b.damage * (1 - target.resistance)
            target.health -= damage
            target.flash = DuelBalance.HURT_FLASH
            target.darkMark = DuelBalance.DARK_MARK_SECONDS
            target.darkSkill = b.skill
            effects += DuelEffect(DuelEffect.Kind.Impact, target.x, target.y, skill = b.skill, side = b.owner)
            effects += DuelEffect(
                DuelEffect.Kind.DamageText, target.x + birdSize * 0.3, target.y - birdSize * 0.7,
                side = target.side, text = "-${damage.toInt().coerceAtLeast(1)}",
            )
            it.remove()
        }
    }

    /**
     * Silencio: suma [seconds] a la recarga en curso de todas las habilidades de [target]: la
     * automática, la manual (aunque ya estuviera lista), el halo (si estaba encendido, se apaga
     * esos segundos) y los virotes que le falten (Toque helado, Vampirismo).
     */
    private fun silence(target: DuelFlyer, seconds: Double) {
        target.cooldown += seconds
        target.manualCooldown += seconds
        target.auraCooldown += seconds
        target.boltRegrowIn += seconds
    }

    // --- Sangre --------------------------------------------------------------------------------

    /** Si [target] está dentro del círculo del Vampirismo de su rival. */
    fun inVampirismRange(target: DuelFlyer): Boolean {
        val owner = other(target)
        val radius = vampirismRadius(owner) ?: return false
        return hypot(target.x - owner.x, target.y - owner.y) <= radius
    }

    /**
     * Radio (unidades) del círculo de succión del Vampirismo de [owner]: el de la habilidad más lo
     * que ha crecido con sus virotes lanzados que han acertado; null si no lo lleva.
     */
    fun vampirismRadius(owner: DuelFlyer): Double? {
        val rules = owner.fighter.skills.firstNotNullOfOrNull { it.special as? VampirismSkill } ?: return null
        return birdSize * (rules.rangeFraction + owner.vampirismBonus)
    }

    /**
     * Un paso del robo de vida de [f]: en cada tick (uno cada DuelBalance.DOT_TICK_SECONDS) pierde
     * su daño (menos lo que ahorre su resistencia; nada con la piel de piedra) y el rival se cura
     * su DuelFlyer.bloodHeal de lo que le ha quitado (crece con cada acierto de sangre), sin pasar
     * de la vida que tenía al empezar el duelo. Los ticks no se gastan si está anclado dentro del círculo del Vampirismo.
     */
    private fun drainLife(f: DuelFlyer, dt: Double) {
        val b = f.bleed ?: return
        b.nextTickIn -= dt
        while (b.nextTickIn <= 0.0 && b.ticksLeft > 0) {
            val before = f.health
            hurt(f, b.perTick)
            val thief = other(f)
            val healed = (before - f.health) * thief.bloodHeal * b.healFactor * bloodZoneHeal(f)
            thief.health = min(max(thief.health, thief.fighter.health), thief.health + healed)
            if (!(f.lifeStealAnchored && inVampirismRange(f))) b.ticksLeft--
            b.nextTickIn += DuelBalance.DOT_TICK_SECONDS
        }
        if (b.ticksLeft <= 0) {
            f.bleed = null
            f.lifeStealAnchored = false
        }
    }

    /**
     * Fauces: el robo de vida que sufre [f] se consume de golpe. Pierde todo lo que le quedaba (con
     * su resistencia, como en cada tick) y el rival se cura su DuelFlyer.bloodHeal de lo quitado.
     * Devuelve el daño hecho (lo que se enseña).
     */
    private fun bloodBurst(f: DuelFlyer): Double {
        val b = f.bleed ?: return 0.0
        val before = f.health
        hurt(f, b.remaining)
        val thief = other(f)
        val healed = (before - f.health) * thief.bloodHeal * b.healFactor * bloodZoneHeal(f)
        thief.health = min(max(thief.health, thief.fighter.health), thief.health + healed)
        f.bleed = null
        f.lifeStealAnchored = false
        return before - f.health
    }

    /**
     * Cuánto más grande sale una activa de oscuridad ([skill]) de [f]: +DuelBalance.DARK_GROWTH_PER_MISSING_CONFIDENCE
     * por cada parte de confianza que le falta a su enemigo (sobre su máxima; × 1,4 con la mínima).
     * Las de otros elementos, 1.
     */
    /** La parte de su confianza máxima que le falta a [f] (0 a tope, 0,8 al mínimo). */
    private fun missingConfidence(f: DuelFlyer): Double {
        val max = f.fighter.stats.maxConfidence
        return if (max <= 0.0) 0.0 else (1 - f.confidence / max).coerceIn(0.0, 1.0)
    }

    fun darkGrowth(f: DuelFlyer, skill: PetSkillEntity): Double {
        if (skill.element != PetElement.darkness) return 1.0
        val enemy = other(f)
        val max = enemy.fighter.stats.maxConfidence
        if (max <= 0.0) return 1.0
        val missing = (1 - enemy.confidence / max).coerceIn(0.0, 1.0)
        return 1 + DuelBalance.DARK_GROWTH_PER_MISSING_CONFIDENCE * missing
    }

    /** Encanto carmesí: [target] queda hechizado por [by] (ver [CharmSkill]); uno nuevo lo renueva. */
    private fun charm(target: DuelFlyer, by: DuelFlyer, skill: PetSkillEntity, rules: CharmSkill) {
        target.charmedBy = by
        target.charmSkill = skill
        target.charmLeft = max(target.charmLeft, rules.seconds)
    }

    /**
     * Al acabarse el hechizo, [f] sale volando en una dirección al azar dentro de los 180° que se
     * alejan de [charmer] (hasta 90° a cada lado de la contraria a la atracción), a su velocidad.
     */
    private fun releaseCharm(f: DuelFlyer, charmer: DuelFlyer) {
        val away = atan2(f.y - charmer.y, f.x - charmer.x)
        val angle = away + random.nextDouble(-PI / 2, PI / 2)
        val speed = hypot(f.vx, f.vy)
        f.vx = cos(angle) * speed
        f.vy = sin(angle) * speed
    }

    private fun breakCharm(f: DuelFlyer) {
        f.charmLeft = 0.0
        f.charmedBy = null
        f.charmSkill = null
    }

    /** [amount] de daño a [target] que no viene de un golpe (quemaduras, zonas): menos lo que ahorra su resistencia. */
    private fun hurt(target: DuelFlyer, amount: Double) {
        // A los señuelos solo les quitan vida los golpes.
        if (decoyRun != null && target.side == DuelSide.Opponent) return
        target.health -= amount * (1 - target.resistance)
    }

    /** Apaga el aura de [f] durante su recarga ([showBreak]: con el anillo deshaciéndose). */
    private fun breakAura(f: DuelFlyer, showBreak: Boolean = true) {
        val aura = auraOf(f) ?: return
        if (showBreak) effects += DuelEffect(DuelEffect.Kind.AuraBreak, f.x, f.y, skill = aura, side = f.side)
        f.auraCooldown = f.cooldownOf(aura) ?: Double.MAX_VALUE
        f.auraRolled.clear()
    }

    /** [f] recupera [amount] de vida, sin pasar de la que tenía al empezar el duelo. */
    private fun heal(f: DuelFlyer, amount: Double) {
        val before = f.health
        f.health = min(max(f.health, f.fighter.health), f.health + amount)
        val healed = f.health - before
        if (healed > 0.0) {
            effects += DuelEffect(
                DuelEffect.Kind.HealText, f.x, f.y - birdSize * 0.45,
                side = f.side, text = "+${healed.toInt().coerceAtLeast(1)}",
            )
        }
    }

    // --- Auras (pasivas de nivel 2) ---------------------------------------------------------------

    /** Radio del anillo de placas del aura de [f] (crece con el Velo). */
    fun auraRadius(f: DuelFlyer): Double = birdSize * (DuelBalance.AURA_RADIUS_FRACTION + f.veilGrowth) * f.sizeOf(auraOf(f))

    /** Si el aura de [f] está encendida (la lleva y no se está recargando). */
    fun auraActive(f: DuelFlyer): Boolean = f.alive && auraOf(f) != null && f.auraCooldown <= 0.0

    /**
     * Auras que tocan al **pájaro** rival (el anillo entero): le aplican el efecto de su pasiva de nivel
     * 1 (un golpe de su elemento, solo a él), los dos rebotan como en un choque y el aura se apaga
     * durante su recarga (el que la ha gastado queda en desventaja hasta que vuelva).
     */
    private fun updateAuras(@Suppress("UNUSED_PARAMETER") dt: Double) {
        // Los dos bandos a la vez: primero se mira a quién toca cada aura y luego se golpea (si no,
        // el empujón del primero separaría a los dos antes de mirar el segundo y lo dejaría sin golpear).
        val hits = flyers.filter { auraActive(it) }.mapNotNull { f ->
            val reach = auraRadius(f) + birdSize * DuelBalance.AURA_BAND_FRACTION
            enemiesOf(f.side).firstOrNull { e -> hypot(e.x - f.x, e.y - f.y) <= reach + hitRadiusOf(e) }?.let { f to it }
        }
        for ((f, target) in hits) {
            val skill = auraOf(f) ?: continue
            // Círculo polar: si ya estaba enfriado (antes de este golpe), además lo congela.
            val freezes = skill.element == PetElement.water && target.isSlowed
            breakAura(f)
            strike(target, f.side, skill, target.x - f.x, target.y - f.y, damageFactor = DuelBalance.AURA_DAMAGE_FACTOR)
            bounceApart(f, target)
            if (freezes) paralyze(target, DuelBalance.POLAR_FREEZE_SECONDS, DuelParalysis.Frozen, skill)
        }
    }

    /**
     * Ataques enemigos que tocan el anillo de un aura (proyectiles, orbes, virotes, llamas, copias,
     * meteoritos y el aura del rival): cada uno activa **siempre** (una vez por ataque) el **segundo
     * efecto** del aura ([auraCatch]) y el aura se apaga durante su recarga.
     */
    private fun auraCatches() {
        // Las auras encendidas al empezar: si dos se tocan, las dos lo notan aunque una se apague antes.
        val active = flyers.filter { auraActive(it) }
        for (f in active) {
            val skill = auraOf(f) ?: continue
            val band = birdSize * DuelBalance.AURA_BAND_FRACTION
            val outer = auraRadius(f) + band
            val touching = enemiesOf(f.side).map { it.side }.distinct().flatMap { side ->
                enemyAttacksNear(side, f.x, f.y, outer)
            }.toMutableList()
            // El aura del rival también cuenta como un ataque, si los anillos se tocan.
            for (e in enemiesOf(f.side).filter { it in active }) {
                val d = hypot(e.x - f.x, e.y - f.y)
                if (d > outer + auraRadius(e) + band) continue
                val ux = (e.x - f.x) / max(d, 1e-6)
                val uy = (e.y - f.y) / max(d, 1e-6)
                touching += EnemyAttack(e, f.x + ux * auraRadius(f), f.y + uy * auraRadius(f), hitDamage(e), e.side, e.x, e.y)
            }
            for (thing in touching) {
                if (!f.auraRolled.add(thing.ref)) continue
                auraCatch(f, skill, thing)
                // El Velo ya se ve estallar (DuelEffect.Kind.VeilBurst): sin el anillo deshaciéndose.
                breakAura(f, showBreak = skill.element != PetElement.darkness)
                break
            }
        }
    }

    /**
     * El segundo efecto del aura [aura] de [f] con el ataque enemigo [thing] que ha tocado su anillo:
     * - **Geomancia** (tierra): lo bloquea entero (desaparece).
     * - **Antorcha** (fuego): el aura estalla en ese punto; el ataque sigue, pero el estallido quema a los
     *   enemigos que estén cerca (DuelBalance.TORCH_BURST_RADIUS_FRACTION).
     * - **Céfiro** (aire): sale despedido al doble de velocidad hacia el lado contrario del ataque
     *   (con un ángulo al azar de ese lado).
     * - **Círculo polar** (agua): el proyectil se queda helado un momento (más fácil de esquivar).
     * - **Electricidad estática**: devuelve un rayo hacia donde vino el ataque (±20°).
     * - **Aura sagrada** (luz): con extra de luz (confianza por encima de 100), lo absorbe, se cura
     *   su daño y la confianza vuelve a 100 (la próxima subida será mayor); sin extra, no lo para
     *   pero sube la confianza como un acierto de luz.
     * - **Velo** (oscuridad): no lo para, pero el anillo estalla: se abre hasta
     *   DuelBalance.VEIL_BURST_RADIUS_FACTOR veces su radio y golpea (con el efecto de la oscuridad) a
     *   los enemigos que alcanza. Cuando vuelva a encenderse será más grande
     *   (DuelBalance.VEIL_GROWTH_PER_CATCH, hasta DuelBalance.VEIL_MAX_GROWTH).
     * - **Amarre** (sangre): lo atrapa; la mitad de su daño vuelve a quien lo lanzó y la otra mitad
     *   la recibe él.
     */
    private fun auraCatch(f: DuelFlyer, aura: PetSkillEntity, thing: EnemyAttack) {
        val source = flyer(thing.owner)
        when (aura.element) {
            PetElement.earth -> thing.remove?.invoke()
            PetElement.fire -> {
                effects += DuelEffect(DuelEffect.Kind.FireBurst, thing.x, thing.y, skill = aura, side = f.side)
                val radius = birdSize * DuelBalance.TORCH_BURST_RADIUS_FRACTION
                for (e in enemiesOf(f.side).filter { hypot(it.x - thing.x, it.y - thing.y) <= radius + hitRadiusOf(it) }) {
                    strike(e, f.side, aura, e.x - thing.x, e.y - thing.y, showImpact = false)
                }
            }
            PetElement.air -> {
                val away = atan2(f.y - thing.fromY, f.x - thing.fromX)
                val angle = away + random.nextDouble(-DuelBalance.ZEPHYR_LAUNCH_SPREAD, DuelBalance.ZEPHYR_LAUNCH_SPREAD)
                val speed = hypot(f.vx, f.vy).coerceAtLeast(DuelBalance.MIN_SPEED) * DuelBalance.ZEPHYR_LAUNCH_FACTOR
                f.vx = cos(angle) * speed
                f.vy = sin(angle) * speed
                if (abs(f.vx) > 1e-6) f.facingRight = f.vx > 0
            }
            PetElement.water -> thing.shot?.let {
                it.frozenLeft = DuelBalance.CHILL_FREEZE_SECONDS
                it.frozenSkill = aura
            }
            PetElement.electric -> {
                val back = atan2(thing.fromY - thing.y, thing.fromX - thing.x) +
                    random.nextDouble(-DuelBalance.STATIC_RAY_SPREAD, DuelBalance.STATIC_RAY_SPREAD)
                val ray = PetSkillsCatalog.electricBolt
                val speed = DuelBalance.projectileSpeedOf(ray.range)
                shots += DuelShot(
                    f.side, ray, thing.x, thing.y,
                    cos(back) * speed, sin(back) * speed,
                ).also { it.reboundOf = aura }
            }
            PetElement.light -> {
                val remove = thing.remove
                if (f.lightExtra > 0.0 && remove != null) {
                    // Con extra de luz: lo absorbe, se cura su daño y gasta el extra (vuelve a 100);
                    // la próxima subida de confianza será la siguiente de la escalera.
                    remove()
                    heal(f, thing.damage * (1 - f.resistance))
                    spendLightExtra(f)
                    f.lightGain += DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP
                } else {
                    // Sin extra (confianza de 100 o menos): no lo para; sube la confianza como un
                    // acierto de luz, para poder absorber el siguiente.
                    gainLightConfidence(f)
                }
            }
            PetElement.darkness -> {
                val radius = auraRadius(f) * DuelBalance.VEIL_BURST_RADIUS_FACTOR
                effects += DuelEffect(DuelEffect.Kind.VeilBurst, f.x, f.y, skill = aura, side = f.side, size = radius)
                for (e in enemiesOf(f.side).filter { hypot(it.x - f.x, it.y - f.y) <= radius + hitRadiusOf(it) }) {
                    strike(e, f.side, aura, e.x - f.x, e.y - f.y, damageFactor = DuelBalance.AURA_DAMAGE_FACTOR, showImpact = false)
                }
                f.veilGrowth = min(DuelBalance.VEIL_MAX_GROWTH, f.veilGrowth + DuelBalance.VEIL_GROWTH_PER_CATCH)
            }
            PetElement.blood -> thing.remove?.let {
                it()
                val back = thing.damage * DuelBalance.BIND_REFLECT_FRACTION
                hurt(f, thing.damage - back)
                hurt(source, back)
                effects += DuelEffect(DuelEffect.Kind.Impact, source.x, source.y, skill = aura, side = f.side)
                for ((who, amount) in listOf(f to thing.damage - back, source to back)) {
                    effects += DuelEffect(
                        DuelEffect.Kind.DamageText, who.x, who.y - birdSize * 0.45,
                        side = who.side, text = "-${(amount * (1 - who.resistance)).toInt().coerceAtLeast(1)}",
                    )
                }
            }
            null -> Unit
        }
    }

    /** Probabilidad de romper de [s]: el extra de luz de su dueño (si es de luz) más la de sus mejoras de romper. */
    private fun breakChanceOf(s: DuelShot): Double =
        (if (s.skill.element == PetElement.light) flyer(s.owner).lightExtra else 0.0) + s.breakBonus

    /**
     * Los proyectiles que pueden romper (los de luz y los que tienen mejoras de romper), con cada
     * ataque del rival con el que chocan (proyectiles, orbes del relámpago en cadena, virotes,
     * llamas del purgatorio, pájaros oscuros, meteoritos que caen), tiran una vez con su
     * probabilidad ([breakChanceOf]). Si sale, lo quitan de la arena. Los de luz no lo rompen: lo
     * **absorben** (su dueño gasta el extra de luz: la confianza vuelve a 100): el proyectil suma
     * DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION de su daño al golpe que dará si acierta y se hace
     * más grande (DuelBalance.LIGHT_ABSORB_SIZE_FACTOR: más fácil acertar y absorber). El que rompe
     * o absorbe nunca se rompe: sigue su camino. El rayo arcoíris de la Lanza de luz absorbe con
     * toda su estela ([beamTail]), como su láser.
     */
    private fun breakWithShots() {
        for (breaker in shots.toList()) {
            if (breaker !in shots) continue
            // Solo los de luz y los que tienen mejoras de romper (aunque su probabilidad esté a 0, tiran).
            val light = breaker.skill.element == PetElement.light
            if (!light && breaker.breakBonus <= 0.0) continue
            val owner = flyer(breaker.owner)
            // Su alcance crece con su tamaño (mejoras de tamaño y, si ya está cargado, la absorción).
            val reach = birdSize * DuelBalance.LIGHT_BREAK_RADIUS_FRACTION * breaker.hitSizeFactor
            // Dónde mira: la cabeza; el rayo arcoíris, puntos a lo largo de toda su estela.
            val points = if (!breaker.beam) listOf(breaker.x to breaker.y) else {
                val (tx, ty) = beamTail(breaker)
                val steps = max(1, ceil(hypot(breaker.x - tx, breaker.y - ty) / reach).toInt())
                (0..steps).map { i -> breaker.x + (tx - breaker.x) * i / steps to breaker.y + (ty - breaker.y) * i / steps }
            }
            val near = points.flatMap { (px, py) -> enemyAttacksNear(other(owner).side, px, py, reach) }
            for (thing in near) {
                if (breaker !in shots) break
                if (thing.ref === breaker || !breaker.rolled.add(thing.ref)) continue
                if (random.nextDouble() >= breakChanceOf(breaker)) continue
                thing.remove?.invoke()
                effects += DuelEffect(DuelEffect.Kind.Impact, thing.x, thing.y, skill = breaker.skill, side = breaker.owner)
                if (light) {
                    breaker.absorbed += thing.damage * DuelBalance.LIGHT_ABSORB_DAMAGE_FRACTION
                    breaker.isCharged = true
                    spendLightExtra(owner)
                }
            }
        }
    }

    /**
     * Conos con la mejora de Romper (SkillUpgrade.breaking): cada ataque del rival que está dentro
     * del cono mientras dura tira **una vez** la probabilidad de romperse (SkillUpgrades.BREAK_CHANCE;
     * en un cono de luz, más su extra de luz, que se gasta si lo consigue). Si sale, desaparece.
     */
    private fun breakWithCones() {
        for (c in cones.toList()) {
            val owner = flyer(c.owner)
            val bonus = SkillUpgrades.breakChance(owner.upgradesOf(c.skill))
            if (bonus <= 0.0) continue
            val light = c.skill.element == PetElement.light
            val (ox, oy) = coneOrigin(c)
            for (thing in enemyAttacksNear(other(owner).side, ox, oy, coneLength(c))) {
                if (!pointInCone(c, thing.x, thing.y) || !c.rolled.add(thing.ref)) continue
                val chance = bonus + if (light) owner.lightExtra else 0.0
                if (random.nextDouble() >= chance) continue
                thing.remove?.invoke() ?: continue
                effects += DuelEffect(DuelEffect.Kind.Impact, thing.x, thing.y, skill = c.skill, side = c.owner)
                if (light && owner.lightExtra > 0.0) spendLightExtra(owner)
            }
        }
    }

    /** Si el punto ([x], [y]) está dentro del cono [c]. */
    private fun pointInCone(c: DuelCone, x: Double, y: Double): Boolean {
        val (ox, oy) = coneOrigin(c)
        val distance = hypot(x - ox, y - oy)
        if (distance > coneLength(c)) return false
        if (distance < 1e-6) return true
        var off = abs(atan2(y - oy, x - ox) - c.angle) % (2 * PI)
        if (off > PI) off = 2 * PI - off
        return off <= DuelBalance.CONE_HALF_ANGLE
    }

    /**
     * Luz: [f] acierta (también con un crítico, ya gastado el extra) o choca con el rival: sube su
     * confianza lo que toque (DuelFlyer.lightGain), sin tope, y la próxima subida será
     * DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP mayor. Lo que pase de 100 es su extra de luz.
     */
    private fun gainLightConfidence(f: DuelFlyer, boost: Double = 1.0) {
        // Con la mejora de utilidad, la subida es mayor ([boost]); la siguiente crece igual.
        f.confidence += f.lightGain * boost
        f.lightGain += DuelBalance.LIGHT_CONFIDENCE_GAIN_STEP
    }

    /** Luz: [f] gasta su extra (un crítico o una rotura): la confianza vuelve a la máxima. No cambia la próxima subida. */
    private fun spendLightExtra(f: DuelFlyer) {
        // Con lo que la oscuridad le había quitado del extra: no vuelve al acabarse la marca.
        if (f.confidence > f.fighter.stats.maxConfidence) {
            f.confidence = f.fighter.stats.maxConfidence
            f.darkLoss = 0.0
        }
    }

    /**
     * Un ataque del rival que se puede romper: dónde está, el daño que haría ([damage], antes de
     * la resistencia) y cómo quitarlo de la arena. [ref] lo identifica (para tirar una sola vez).
     */
    private class EnemyAttack(
        val ref: Any,
        val x: Double,
        val y: Double,
        val damage: Double,
        /** Bando que lo lanzó. */
        val owner: DuelSide,
        /** Un punto de donde viene (para devolverlo o salir despedido hacia el otro lado). */
        val fromX: Double,
        val fromY: Double,
        /** El proyectil, si lo es (se puede helar). */
        val shot: DuelShot? = null,
        /** Cómo quitarlo de la arena (null: no se puede, p. ej. el aura del rival). */
        val remove: (() -> Unit)? = null,
    )

    /**
     * Los ataques del bando [enemy] a menos de [reach] (más su tamaño) de ([x], [y]): proyectiles,
     * orbes del relámpago en cadena, virotes, llamas del purgatorio, pájaros oscuros y
     * meteoritos que caen.
     */
    private fun enemyAttacksNear(enemy: DuelSide, x: Double, y: Double, reach: Double): List<EnemyAttack> {
        fun touches(ox: Double, oy: Double, extra: Double = 0.0) = hypot(ox - x, oy - y) <= reach + extra
        val hit = hitDamage(flyer(enemy))
        fun burn(skill: PetSkillEntity) = (skill.effect as? BurnEffect)?.damageMultiplier ?: 1.0
        val found = mutableListOf<EnemyAttack>()
        // De dónde viene: el proyectil, de detrás de su vuelo; lo demás, de su dueño.
        val owner = flyer(enemy)
        shots.filter { it.owner == enemy && touches(it.x, it.y) }
            .forEach { s -> found += EnemyAttack(s, s.x, s.y, hit * burn(s.skill), enemy, s.x - s.vx, s.y - s.vy, shot = s) { shots.remove(s) } }
        chainBolts.filter { it.owner == enemy && touches(it.x, it.y) }
            .forEach { c -> found += EnemyAttack(c, c.x, c.y, hit * DuelBalance.CHAIN_BOLT_DAMAGE_FACTOR, enemy, owner.x, owner.y) { chainBolts.remove(c) } }
        iceBolts.filter { it.owner == enemy && touches(it.x, it.y, birdSize * DuelBalance.ICE_BOLT_RADIUS_FRACTION * it.size) }
            .forEach { b -> found += EnemyAttack(b, b.x, b.y, hit * burn(b.skill), enemy, owner.x, owner.y) { iceBolts.remove(b) } }
        purgatories.filter { it.owner == enemy && touches(it.x, it.y, birdSize * DuelBalance.PURGATORY_RADIUS_FRACTION * it.size) }
            .forEach { p -> found += EnemyAttack(p, p.x, p.y, hit * DuelBalance.PURGATORY_DAMAGE_FACTOR * burn(p.skill), enemy, owner.x, owner.y) { purgatories.remove(p) } }
        darkBirds.filter { it.owner == enemy && !it.inGrace && touches(it.x, it.y, birdSize * DuelBalance.HIT_RADIUS_FRACTION * it.size) }
            .forEach { b -> found += EnemyAttack(b, b.x, b.y, hit * DuelBalance.DARK_BIRD_DAMAGE_FACTOR * b.damage, enemy, owner.x, owner.y) { darkBirds.remove(b) } }
        meteors.filter { it.owner == enemy && meteorPosition(it).let { (mx, my) -> touches(mx, my) } }
            .forEach { m -> val (mx, my) = meteorPosition(m); found += EnemyAttack(m, mx, my, hit * DuelBalance.METEOR_DAMAGE_FACTOR, enemy, owner.x, owner.y) { meteors.remove(m) } }
        return found
    }

    /**
     * Dónde está un meteorito mientras cae: baja en diagonal desde arriba a la izquierda hasta su
     * punto (x, y) en DuelBalance.METEOR_FALL_SECONDS.
     */
    fun meteorPosition(m: DuelMeteor): Pair<Double, Double> {
        val u = (m.age / DuelBalance.METEOR_FALL_SECONDS).coerceIn(0.0, 1.0)
        val fall = (1 - u) * DuelBalance.METEOR_FALL_DISTANCE
        return (m.x - fall * 0.45) to (m.y - fall * 0.9)
    }

    /**
     * El halo que rodea a [f]: su pasiva si es de nivel 2 (SkillRange.defensive), o null. Tras
     * golpear (o romperse) vuelve solo al acabar su recarga.
     */
    fun auraOf(f: DuelFlyer): PetSkillEntity? = f.fighter.passiveSkill?.takeIf { it.range == SkillRange.defensive }

    /**
     * Golpes en área: al cabo de DuelBalance.areaDelaySeconds caen y golpean al rival si está
     * dentro del círculo, con el efecto de su elemento. Las que golpean dos veces
     * (DuelBalance.areaSecondHitSeconds) vuelven a golpear al cabo de ese tiempo: la réplica del
     * fuego y la electricidad (en la mitad del círculo, con el doble de daño) y el segundo golpe
     * del Anillo de hielo (igual que el primero). Las Mariposas ([updateButterflies]) y el Círculo de
     * runas ([updateRunes]) van aparte.
     */
    private fun updateBlasts(dt: Double) {
        val it = blasts.iterator()
        while (it.hasNext()) {
            val b = it.next()
            val element = b.skill.element
            val radius = birdSize * DuelBalance.AREA_RADIUS_FRACTION * b.size
            b.age += dt
            if (b.isButterflies) {
                if (updateButterflies(b, radius, dt)) it.remove()
                continue
            }
            if (b.isRunes) {
                if (updateRunes(b, radius, dt)) it.remove()
                continue
            }
            val second = DuelBalance.areaSecondHitSeconds(element)
            if (b.hits == 0) {
                if (b.age < DuelBalance.areaDelaySeconds(element)) continue
                b.hits = 1
                b.firstHitAge = b.age
                blastHit(b, radius, DuelBalance.AREA_DAMAGE_FACTOR)
                leaveZone(b, radius)
                if (second == null) it.remove()
            } else if (second != null && b.age - b.firstHitAge >= second) {
                blastHit(
                    b, radius * DuelBalance.areaSecondHitRadius(element),
                    DuelBalance.AREA_DAMAGE_FACTOR * DuelBalance.areaSecondHitDamage(element),
                )
                it.remove()
            }
        }
    }

    /** Los enemigos a los que puede dar el área [b]: todos menos, en el segundo lanzamiento de Marcar, el marcado. */
    private fun targetsOf(b: DuelBlast): List<DuelFlyer> = enemiesOf(b.owner).filter { it !== b.spared }

    /** Réplica: al caer, el lanzamiento [b] deja su zona (SkillUpgrades.zoneOf), del tamaño del área ([radius]). */
    private fun leaveZone(b: DuelBlast, radius: Double) {
        if (!b.original || SkillUpgrade.replica !in flyer(b.owner).upgradesOf(b.skill)) return
        when (val kind = SkillUpgrades.zoneOf(b.skill)) {
            null -> Unit
            ZoneKind.mist -> mists += DuelMist(b.owner, b.x, b.y, dark = false)
            else -> zones += DuelZone(b.owner, b.skill, kind, b.x, b.y, radius)
        }
    }

    /**
     * El área [b] acaba de alcanzar a [target]. Con el primer acierto de cada lanzamiento, su dueño recupera parte de la
     * recarga de esa habilidad (SkillUpgrades.hitRecharge). Con Marcar, cada enemigo alcanzado queda marcado una vez.
     */
    private fun onBlastHit(b: DuelBlast, target: DuelFlyer) {
        if (!b.original) return
        val owner = flyer(b.owner)
        val upgrades = owner.upgradesOf(b.skill)
        if (b.reached.isEmpty()) {
            val seconds = SkillUpgrades.hitRecharge(b.skill, upgrades)
            if (owner.autoSkill?.id == b.skill.id && owner.cooldown != Double.MAX_VALUE) owner.cooldown = max(0.0, owner.cooldown - seconds)
            if (owner.manualSkill?.id == b.skill.id) owner.manualCooldown = max(0.0, owner.manualCooldown - seconds)
        }
        if (b.reached.add(target) && SkillUpgrade.mark in upgrades) marks += DuelMark(b.owner, b.skill, target)
    }

    /** Marcar: al acabar la cuenta, la habilidad vuelve a caer donde esté el marcado, sin hacerle nada. Si ha caído antes, no. */
    private fun updateMarks(dt: Double) {
        val it = marks.iterator()
        while (it.hasNext()) {
            val m = it.next()
            m.left -= dt
            val owner = flyer(m.owner)
            if (!m.target.alive || m.target !in flyers) {
                it.remove()
            } else if (m.left <= 0.0) {
                it.remove()
                blasts += DuelBlast(m.owner, m.skill, m.target.x, m.target.y, darkGrowth(owner, m.skill) * owner.sizeOf(m.skill), spared = m.target)
            }
        }
    }

    /**
     * Círculo de runas (tierra): al caer, los enemigos con el centro dentro quedan **atrapados** y reciben el golpe entero.
     * Las piedras siguen en pie DuelBalance.RUNE_CIRCLE_SECONDS: los atrapados rebotan por dentro y los que llegan desde
     * fuera rebotan hacia atrás, con DuelBalance.RUNE_OUTSIDE_DAMAGE del daño (una vez cada uno). Quien las levantó pasa
     * sin más. Con Petrificación, al acabar, los atrapados se quedan de piedra. Devuelve si ya se ha acabado.
     */
    private fun updateRunes(b: DuelBlast, radius: Double, dt: Double): Boolean {
        val falls = b.hits == 0
        if (falls) {
            if (b.age < DuelBalance.areaDelaySeconds(b.skill.element)) return false
            b.hits = 1
            b.firstHitAge = b.age
            effects += DuelEffect(DuelEffect.Kind.Impact, b.x, b.y, skill = b.skill, side = b.owner, size = radius * 2)
        }
        for (f in targetsOf(b)) {
            val dx = f.x - b.x
            val dy = f.y - b.y
            val distance = hypot(dx, dy)
            val nx = if (distance > 1e-6) dx / distance else 1.0
            val ny = if (distance > 1e-6) dy / distance else 0.0
            if (falls && distance <= radius) {
                b.trapped += f
                runeHit(b, f, 1.0)
            }
            // Lo que se aleja del centro.
            val outwards = f.vx * nx + f.vy * ny
            if (f in b.trapped) {
                // Al caer puede estar más cerca del borde que el tope: vuelve poco a poco, sin saltos.
                val limit = max(radius * DuelBalance.RUNE_INNER_FRACTION, distance - birdSize * dt)
                if (distance > limit) {
                    f.x = b.x + nx * limit
                    f.y = b.y + ny * limit
                    if (outwards > 0.0) turnBack(f, nx, ny, outwards)
                }
            } else if (distance <= radius + hitRadiusOf(f)) {
                if (f !in b.reached) runeHit(b, f, DuelBalance.RUNE_OUTSIDE_DAMAGE)
                val edge = radius + hitRadiusOf(f)
                f.x = b.x + nx * edge
                f.y = b.y + ny * edge
                clampInside(f)
                if (outwards < 0.0) turnBack(f, nx, ny, outwards)
                // Con el movimiento manual, su velocidad guardada no apunta a donde iba: sale recto hacia fuera.
                if (manualMovement && f === player) {
                    val speed = hypot(f.vx, f.vy)
                    f.vx = nx * speed
                    f.vy = ny * speed
                    f.distractedLeft = max(f.distractedLeft, DuelBalance.RUNE_BOUNCE_SECONDS)
                }
            }
        }
        if (b.age - b.firstHitAge < DuelBalance.RUNE_CIRCLE_SECONDS) return false
        if (SkillUpgrade.petrification in flyer(b.owner).upgradesOf(b.skill)) {
            for (f in b.trapped) if (f.alive && f in flyers) paralyze(f, SkillUpgrades.PETRIFY_SECONDS, DuelParalysis.Petrified, b.skill)
        }
        return true
    }

    /** Un golpe del Círculo de runas [b] a [f], con [share] de su daño y de la resistencia que da la tierra. */
    private fun runeHit(b: DuelBlast, f: DuelFlyer, share: Double) {
        strike(
            f, b.owner, b.skill, f.x - b.x, f.y - b.y,
            damageFactor = DuelBalance.AREA_DAMAGE_FACTOR * share, showImpact = false, critical = b.critical, earthBonus = share,
        )
        onBlastHit(b, f)
        // El segundo lanzamiento de Marcar no pasa por [onBlastHit]: así tampoco se hiere dos veces.
        b.reached += f
    }

    /** [f] rebota contra una pared de normal ([nx], [ny]), con [along] de velocidad hacia ella, y un pequeño desvío al azar. */
    private fun turnBack(f: DuelFlyer, nx: Double, ny: Double, along: Double) {
        val angle = atan2(f.vy - 2 * along * ny, f.vx - 2 * along * nx) + random.nextDouble(-DuelBalance.BOUNCE_ANGLE_JITTER, DuelBalance.BOUNCE_ANGLE_JITTER)
        val speed = hypot(f.vx, f.vy)
        f.vx = cos(angle) * speed
        f.vy = sin(angle) * speed
        if (abs(f.vx) > 1e-6) f.facingRight = f.vx > 0
    }

    /**
     * Mariposas (aire): un remolino que dura DuelBalance.BUTTERFLY_SECONDS. Golpea al aparecer y cada
     * DuelBalance.BUTTERFLY_TICK_SECONDS a los enemigos que tenga dentro, con su parte del daño, y cada golpe los
     * [distract]. Devuelve si ya se ha acabado (las mariposas se dispersan).
     */
    private fun updateButterflies(b: DuelBlast, radius: Double, dt: Double): Boolean {
        val share = 1.0 / DuelBalance.BUTTERFLY_TICKS
        // El paso en que aparece no cuenta como tiempo pasado: el primer golpe es inmediato.
        if (b.hits == 0) {
            b.age = max(0.0, b.age - dt)
            leaveZone(b, radius)
        }
        while (b.hits < DuelBalance.BUTTERFLY_TICKS && b.age >= b.hits * DuelBalance.BUTTERFLY_TICK_SECONDS - 1e-9) {
            b.hits++
            for (target in targetsOf(b).filter { hypot(it.x - b.x, it.y - b.y) <= radius + hitRadiusOf(it) }) {
                strike(
                    target, b.owner, b.skill, target.x - b.x, target.y - b.y,
                    damageFactor = DuelBalance.AREA_DAMAGE_FACTOR * share, showImpact = false, airBonus = share,
                )
                onBlastHit(b, target)
                if (target.alive) distract(target, b)
            }
        }
        if (b.age < DuelBalance.BUTTERFLY_SECONDS - 1e-9) return false
        effects += DuelEffect(DuelEffect.Kind.Impact, b.x, b.y, skill = b.skill, side = b.owner, size = radius * 2)
        return true
    }

    /**
     * Un golpe de las Mariposas [b] desvía a [f]: con DuelBalance.BUTTERFLY_CENTER_CHANCE, hacia el centro del
     * remolino; si no, en una dirección al azar. No cambia su velocidad. Si se mueve a mano, no puede corregir el rumbo
     * hasta que pase el tiempo de un golpe; los de varios golpes se suman.
     */
    private fun distract(f: DuelFlyer, b: DuelBlast) {
        val toCenter = random.nextDouble() < DuelBalance.BUTTERFLY_CENTER_CHANCE && hypot(b.x - f.x, b.y - f.y) > 1e-6
        val angle = if (toCenter) atan2(b.y - f.y, b.x - f.x) else keepDiagonal(random.nextDouble(-PI, PI))
        val speed = hypot(f.vx, f.vy)
        f.vx = cos(angle) * speed
        f.vy = sin(angle) * speed
        f.distractedLeft += DuelBalance.BUTTERFLY_TICK_SECONDS
    }

    /**
     * Un golpe del área [b] en un círculo de [radius]: [hits] golpes a cada enemigo dentro. El
     * Anillo de hielo (agua) congela además a quien ya estaba enfriado antes del golpe.
     */
    private fun blastHit(b: DuelBlast, radius: Double, hits: Double) {
        effects += DuelEffect(DuelEffect.Kind.Impact, b.x, b.y, skill = b.skill, side = b.owner, size = radius * 2)
        val iceRing = b.skill.range == SkillRange.area && b.skill.element == PetElement.water
        val inside = targetsOf(b).filter { hypot(it.x - b.x, it.y - b.y) <= radius + hitRadiusOf(it) }
        for (target in inside) {
            val freezes = iceRing && target.isSlowed
            strike(
                target, b.owner, b.skill, target.x - b.x, target.y - b.y,
                damageFactor = hits, showImpact = false, critical = b.critical,
            )
            if (freezes) paralyze(target, DuelBalance.POLAR_FREEZE_SECONDS, DuelParalysis.Frozen, b.skill)
            onBlastHit(b, target)
        }
        // Juicio: quita además los ataques del rival que haya en el círculo.
        if (b.skill.special == JudgmentSkill) {
            val enemySide = if (b.owner == DuelSide.Player) DuelSide.Opponent else DuelSide.Player
            enemyAttacksNear(enemySide, b.x, b.y, radius).forEach { it.remove?.invoke() }
        }
    }

    /**
     * Cono (activa de nivel 4): [f] canaliza (se para) DuelBalance.coneChannelSeconds y lanza
     * delante de sí, hacia ([aimX], [aimY]), un cono de su elemento. Los de fuego y aire salen al
     * instante: sigue volando.
     */
    private fun castCone(
        f: DuelFlyer,
        skill: PetSkillEntity,
        aimX: Double,
        aimY: Double,
        fromX: Double = f.x,
        fromY: Double = f.y,
        replica: Boolean = false,
    ) {
        val angle = atan2(aimY - fromY, aimX - fromX)
        val rules = skill.special as? ConeSpecial
        // Canaliza (parado) mientras lo lanza (el Estallido solar, al menos mientras avisa); los de fuego y aire no. Luego el cono sigue solo.
        // La réplica (mejora de Réplica) sale sola desde donde se lanzó el original: el pájaro no se para.
        if (!replica) {
            val channel = DuelBalance.coneChannelSeconds(skill.element, (rules as? SolarBurstSkill)?.warnSeconds ?: 0.0)
            if (channel > 0.0) f.castingLeft = channel
            f.facingRight = cos(angle) >= 0.0
        }
        val cone = DuelCone(f.side, skill, angle, darkGrowth(f, skill) * f.sizeOf(skill), fromX, fromY)
        val full = birdSize * DuelBalance.CONE_LENGTH_FRACTION * cone.size
        when (rules) {
            // La Corriente infinita despide siempre hacia atrás a quien la lanza.
            is InfinityWindSkill -> if (!replica) airRecoil(f, angle)
            is PelletConeSkill -> {
                cone.pelletOffsetX = fromX - flyer(f.side).x
                cone.pelletOffsetY = fromY - flyer(f.side).y
            }
            is ShadowTendrilsSkill -> {
                // Cada golpe de oscuridad que lleva el enemigo abre los zarcillos 10° (hasta +90°) y
                // salen más, en proporción: no más anchos, sino más zarcillos.
                val baseHalf = DuelBalance.CONE_HALF_ANGLE * 1.2
                val half = tendrilHalfAngle(f)
                val count = max(rules.tendrils, round(rules.tendrils * half / baseHalf).toInt())
                cone.tendrils = List(count) { i ->
                // Repartidos por la abertura (algo más allá: es un cono deformado), cada uno a su aire.
                val spread = (i + 0.5) / count * 2 - 1
                DuelTendril(
                    angle = (spread + (random.nextDouble() - 0.5) * 0.5 * rules.tendrils / count) * half,
                    length = full * rules.reach * (0.75 + 0.25 * random.nextDouble()),
                    amplitude = birdSize * (0.15 + 0.2 * random.nextDouble()),
                    waves = 1.0 + 1.5 * random.nextDouble(),
                    phase = random.nextDouble() * 2 * PI,
                )
                }
            }
            else -> Unit
        }
        cones += cone
    }

    /**
     * Semiabertura (radianes) de los zarcillos de oscuridad que lanza [f]: la del cono algo más allá
     * (es un cono deformado) más 5° por cada golpe de oscuridad que lleva el enemigo (10° de abertura
     * entera; ver DuelBalance.TENDRIL_ANGLE_PER_DARK_HIT).
     */
    fun tendrilHalfAngle(f: DuelFlyer): Double =
        DuelBalance.CONE_HALF_ANGLE * 1.2 +
            min(other(f).darkHitsTaken, DuelBalance.TENDRIL_MAX_DARK_HITS) * DuelBalance.TENDRIL_ANGLE_PER_DARK_HIT / 2

    /** Duración total del cono [c]. */
    fun coneSeconds(c: DuelCone): Double = (c.skill.special as? ConeSpecial)?.seconds ?: DuelBalance.CONE_SECONDS

    /** Desde dónde sale el cono [c]: de su dueño o, si queda fijo ([DuelCone.anchored]), de donde se lanzó. */
    fun coneOrigin(c: DuelCone): Pair<Double, Double> =
        if (c.anchored) c.originX to c.originY else flyer(c.owner).let { it.x to it.y }

    /** Largo entero del cono [c] (unidades). */
    fun coneFullLength(c: DuelCone): Double =
        birdSize * DuelBalance.CONE_LENGTH_FRACTION * c.size * ((c.skill.special as? ConeSpecial)?.lengthFactor ?: 1.0)

    /**
     * Hasta dónde ha llegado el cono [c] (unidades): avanza desde el pico como un proyectil hasta su
     * largo entero. Los de frente (Nevada y Deflagración) frenan un poco al final; la onda del
     * Estallido solar no sale hasta acabar el aviso.
     */
    fun coneLength(c: DuelCone): Double {
        val u = when (val rules = c.skill.special) {
            is FrontConeSkill -> (c.age / rules.frontSeconds).coerceIn(0.0, 1.0).let { 1 - (1 - it) * (1 - it) * 0.5 - (1 - it) * 0.5 }
            is StormConeSkill -> c.age / rules.travelSeconds
            is SolarBurstSkill -> (c.age - rules.warnSeconds) / rules.waveSeconds
            else -> c.age / DuelBalance.CONE_GROW_SECONDS
        }
        return coneFullLength(c) * u.coerceIn(0.0, 1.0)
    }

    /** Ancho (unidades) de la franja del frente que golpea en los conos que avanzan (Nevada, Deflagración, Estallido solar). */
    fun coneBand(): Double = birdSize * 0.5

    /** Parámetro (0..2π, ver [infinityPoint]) por donde va la ráfaga de la Corriente infinita [c]: empieza en el centro hacia delante. */
    fun infinityGustT(c: DuelCone, rules: InfinityWindSkill): Double =
        -PI / 2 + 2 * PI * (c.age / rules.seconds).coerceIn(0.0, 1.0)

    /** Puntos (unidades) de un zarcillo [t] del cono [c] hasta la fracción [upto] de su largo. */
    fun tendrilPoints(c: DuelCone, t: DuelTendril, upto: Double, steps: Int = 16): List<Pair<Double, Double>> {
        val (ox, oy) = coneOrigin(c)
        val a = c.angle + t.angle
        val dirX = cos(a)
        val dirY = sin(a)
        return (0..steps).map { i ->
            val u = upto * i / steps
            val d = t.length * u
            // Serpentea más cuanto más lejos del pico.
            val side = t.amplitude * u * sin(2 * PI * t.waves * u + t.phase)
            ox + dirX * d - dirY * side to oy + dirY * d + dirX * side
        }
    }

    /**
     * Punto (local, en unidades) de la Corriente infinita en el parámetro [t] (0..2π): una
     * lemniscata de semilargo [a] sobre el eje x. Se recorre en el sentido en que crece [t].
     */
    fun infinityPoint(a: Double, t: Double): Pair<Double, Double> {
        val d = 1 + sin(t) * sin(t)
        return a * cos(t) / d to a * sin(t) * cos(t) / d
    }

    /**
     * Conos: salen del pájaro que los lanza (lo siguen si lo empujan) y, mientras duran, golpean
     * **una vez** al rival que esté dentro (alguna parte de él: su radio de golpe cuenta), con
     * DuelBalance.CONE_DAMAGE_FACTOR golpes y el efecto de su elemento. No tiran la confianza:
     * como las áreas, dan a quien está dentro.
     */
    private fun updateCones(dt: Double) {
        val it = cones.iterator()
        while (it.hasNext()) {
            val c = it.next()
            c.age += dt
            if (c.age >= coneSeconds(c)) {
                it.remove()
                continue
            }
            when (val rules = c.skill.special) {
                is FrontConeSkill -> updateFrontCone(c, rules)
                is InfinityWindSkill -> updateInfinity(c, rules)
                is PelletConeSkill -> updatePellets(c, rules)
                is SolarBurstSkill -> if (c.age >= rules.warnSeconds) frontStrike(c)
                is ShadowTendrilsSkill -> updateTendrils(c, rules)
                is FangsConeSkill -> if (c.age >= rules.snapSeconds && c.age < rules.snapSeconds + 0.1) coneStrikeInside(c)
                // Tormenta en abanico (y cualquier cono sin lógica propia): da a quien esté dentro mientras dura.
                else -> coneStrikeInside(c)
            }
        }
    }

    /** Golpe del cono [c] a [target] (una vez): CONE_DAMAGE_FACTOR × [damage] golpes y el efecto de su elemento. */
    private fun coneStrike(c: DuelCone, target: DuelFlyer, damage: Double = 1.0) {
        if (!c.struck.add(target)) return
        val (ox, oy) = coneOrigin(c)
        strike(
            target, c.owner, c.skill, target.x - ox, target.y - oy,
            damageFactor = DuelBalance.CONE_DAMAGE_FACTOR * damage, impactScale = c.size, critical = c.critical,
        )
    }

    /** Golpea a los enemigos que estén dentro del cono [c] y que no hubiera golpeado. */
    private fun coneStrikeInside(c: DuelCone) {
        for (e in enemiesOf(c.owner)) if (e !in c.struck && inCone(c, e)) coneStrike(c, e)
    }

    /** Si [target] está bajo el frente del cono [c] (la franja de [coneBand] que acaba en lo que ha avanzado). */
    private fun underFront(c: DuelCone, target: DuelFlyer): Boolean {
        val (ox, oy) = coneOrigin(c)
        return inCone(c, target) && hypot(target.x - ox, target.y - oy) + hitRadiusOf(target) >= coneLength(c) - coneBand()
    }

    /** Golpea a los enemigos que alcanza el frente del cono [c] (y que no hubiera golpeado). */
    private fun frontStrike(c: DuelCone) {
        for (e in enemiesOf(c.owner)) if (e !in c.struck && underFront(c, e)) coneStrike(c, e)
    }

    /**
     * Nevada y Deflagración: golpea a quien alcanza el frente (igual en todo el cono). La Nevada,
     * a los FrontConeSkill.frostBurstAt s, estalla de frío en todo el cono ([frostBurst]).
     */
    private fun updateFrontCone(c: DuelCone, rules: FrontConeSkill) {
        if (c.age < rules.frontSeconds) {
            for (e in enemiesOf(c.owner)) if (e !in c.struck && underFront(c, e)) coneStrike(c, e)
        }
        val burstAt = rules.frostBurstAt ?: return
        if (!c.burst && c.age >= burstAt) {
            c.burst = true
            frostBurst(c)
        }
    }

    /**
     * Estallido de frío de la Nevada [c]: sin daño, enfría a los enemigos que estén en el cono y, a
     * los que ya estaban enfriados, además los congela DuelBalance.POLAR_FREEZE_SECONDS (como el
     * Círculo polar).
     */
    private fun frostBurst(c: DuelCone) {
        val owner = flyer(c.owner)
        val effect = c.skill.effect as? SlowEffect ?: return
        for (e in enemiesOf(c.owner).filter { inCone(c, it) }) {
            val freezes = e.isSlowed
            soak(e, owner, effect, c.skill)
            if (freezes) paralyze(e, DuelBalance.POLAR_FREEZE_SECONDS, DuelParalysis.Frozen, c.skill)
            effects += DuelEffect(DuelEffect.Kind.Impact, e.x, e.y, skill = c.skill, side = c.owner, scale = c.size)
        }
    }

    /**
     * Corriente infinita: la ráfaga recorre el infinito; golpea al enemigo que alcanza su cabeza y lo
     * arrastra en el sentido del flujo (la tangente del infinito donde va la ráfaga).
     */
    private fun updateInfinity(c: DuelCone, rules: InfinityWindSkill) {
        val a = coneFullLength(c) * rules.lobeFraction
        val cosA = cos(c.angle)
        val sinA = sin(c.angle)
        val t = infinityGustT(c, rules)
        val (lx, ly) = infinityPoint(a, t)
        val gx = c.originX + lx * cosA - ly * sinA
        val gy = c.originY + lx * sinA + ly * cosA
        val gust = birdSize * rules.gustBirds * c.size
        for (e in enemiesOf(c.owner)) {
            if (e in c.struck || hypot(e.x - gx, e.y - gy) > gust + hitRadiusOf(e)) continue
            coneStrike(c, e)
            // Sentido del flujo: la tangente donde va la ráfaga, vuelta a coordenadas de la arena.
            val (x2, y2) = infinityPoint(a, t + 0.01)
            val tx = x2 - lx
            val ty = y2 - ly
            val len = hypot(tx, ty).coerceAtLeast(1e-9)
            val fx = (tx * cosA - ty * sinA) / len
            val fy = (tx * sinA + ty * cosA) / len
            val speed = birdSize * rules.pushBirds / rules.pushSeconds
            e.recoilVx = fx * speed
            e.recoilVy = fy * speed
            e.recoilLeft = rules.pushSeconds
        }
    }

    /**
     * Perdigonada: dispara una perdigonada cada PelletConeSkill.interval s (desde donde está su
     * dueño) apuntando al rival más cercano, pero sin salirse del cono de la anterior (la anterior
     * queda en su centro): si el rival se aparta deprisa, se le escapan. Cada perdigonada avanza como
     * un proyectil y golpea al primer enemigo que alcanza con PelletConeSkill.pelletDamage golpes y la
     * parte de la resistencia de la tierra que le toca (1 / PelletConeSkill.volleys de la de un golpe).
     */
    private fun updatePellets(c: DuelCone, rules: PelletConeSkill) {
        while (c.pellets.size < rules.volleys && c.age >= c.pellets.size * rules.interval) {
            val owner = flyer(c.owner)
            val ox = if (c.pellets.isEmpty()) c.originX else owner.x + c.pelletOffsetX
            val oy = if (c.pellets.isEmpty()) c.originY else owner.y + c.pelletOffsetY
            val previous = c.pellets.lastOrNull()?.angle ?: c.angle
            val target = enemiesOf(c.owner).minByOrNull { hypot(it.x - ox, it.y - oy) }
            val angle = if (c.pellets.isEmpty() || target == null) previous else {
                // Lo que habría que girar para apuntarle, recortado al cono de la anterior.
                var turn = (atan2(target.y - oy, target.x - ox) - previous) % (2 * PI)
                if (turn > PI) turn -= 2 * PI
                if (turn < -PI) turn += 2 * PI
                previous + turn.coerceIn(-DuelBalance.CONE_HALF_ANGLE, DuelBalance.CONE_HALF_ANGLE)
            }
            c.pellets += DuelPellet(ox, oy, angle, c.pellets.size * rules.interval)
        }
        for (p in c.pellets) {
            if (p.hitAt != null) continue
            val reach = pelletReach(c, rules, p)
            if (c.age - p.launchedAt > rules.flightSeconds) continue
            // Como un proyectil: solo cuenta el tramo por donde va ahora, no lo que ya dejó atrás.
            val back = max(0.0, reach - birdSize * 0.5)
            val endX = p.originX + cos(p.angle) * reach
            val endY = p.originY + sin(p.angle) * reach
            val fromX = p.originX + cos(p.angle) * back
            val fromY = p.originY + sin(p.angle) * back
            val target = enemiesOf(c.owner)
                .filter { distanceToSegment(it.x, it.y, fromX, fromY, endX, endY) <= hitRadiusOf(it) }
                .minByOrNull { hypot(it.x - p.originX, it.y - p.originY) } ?: continue
            p.hitAt = Triple(target.x, target.y, c.age)
            strike(
                target, c.owner, c.skill, cos(p.angle), sin(p.angle),
                damageFactor = rules.pelletDamage, showImpact = false, critical = c.critical, earthBonus = 1.0 / rules.volleys,
            )
        }
    }

    /** Hasta dónde ha llegado la perdigonada [p] de la Perdigonada [c] (unidades). */
    fun pelletReach(c: DuelCone, rules: PelletConeSkill, p: DuelPellet): Double =
        coneFullLength(c) * ((c.age - p.launchedAt) / rules.flightSeconds).coerceIn(0.0, 1.0)

    /** Zarcillos de oscuridad: golpea al enemigo que toque la parte ya crecida de cualquier zarcillo. */
    private fun updateTendrils(c: DuelCone, rules: ShadowTendrilsSkill) {
        val grown = min(1.0, c.age / rules.growSeconds)
        for (e in enemiesOf(c.owner)) {
            if (e in c.struck) continue
            val touched = c.tendrils.any { t ->
                tendrilPoints(c, t, grown).zipWithNext().any { (p, q) ->
                    distanceToSegment(e.x, e.y, p.first, p.second, q.first, q.second) <= hitRadiusOf(e) + birdSize * 0.08
                }
            }
            if (touched) coneStrike(c, e)
        }
    }

    /** Si [target] está dentro del cono [c] (alguna parte de él: cuenta su radio de golpe). */
    private fun inCone(c: DuelCone, target: DuelFlyer): Boolean {
        val (ox, oy) = coneOrigin(c)
        val dx = target.x - ox
        val dy = target.y - oy
        val distance = hypot(dx, dy)
        val radius = hitRadiusOf(target)
        if (distance > coneLength(c) + radius) return false
        var off = abs(atan2(dy, dx) - c.angle) % (2 * PI)
        if (off > PI) off = 2 * PI - off
        val margin = if (distance <= radius) PI else asin((radius / distance).coerceAtMost(1.0))
        return off <= DuelBalance.CONE_HALF_ANGLE + margin
    }

    /**
     * Tornado: mientras dura, atrae hacia su centro al rival que esté dentro de su radio (también
     * si está paralizado). No hace daño.
     */
    private fun updateTornadoes(dt: Double) {
        val it = tornadoes.iterator()
        while (it.hasNext()) {
            val t = it.next()
            t.age += dt
            if (t.done) {
                it.remove()
                continue
            }
            val rules = t.skill.special as TornadoSkill
            for (target in enemiesOf(t.owner)) {
                val dx = t.x - target.x
                val dy = t.y - target.y
                val distance = hypot(dx, dy)
                if (distance > birdSize * rules.radiusFraction * t.size || distance < 1.0) continue
                val step = min(distance, rules.pullSpeed * dt)
                target.x += dx / distance * step
                target.y += dy / distance * step
                clampInside(target)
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
