package com.petbattle.shared_features.pet_skills.domain.entities

/**
 * Lo que hace una habilidad al enemigo al que golpea, además de (o en lugar de) el daño
 * normal. Solo datos: las reglas de combate (feature defense) lo interpretan.
 */
sealed interface SkillEffectEntity

/** Golpe normal: todo el daño se aplica de una vez (tierra). */
data object DirectDamageEffect : SkillEffectEntity

/** Quemadura (fuego): sin daño instantáneo; daño × [damageMultiplier] durante [seconds]. */
data class BurnEffect(val damageMultiplier: Double, val seconds: Double) : SkillEffectEntity

/**
 * Ralentización (agua): se mueve a [speedFactor] de su velocidad durante [seconds] y, en el
 * duelo, pierde además [permanentFraction] de su velocidad de vuelo durante el resto del combate (se acumula).
 * En defensa solo cuenta la parte temporal.
 */
data class SlowEffect(val speedFactor: Double, val seconds: Double, val permanentFraction: Double = 0.0) : SkillEffectEntity

/** Empujón (aire): lo empuja [distance] px de mapa hacia atrás por su camino. */
data class KnockbackEffect(val distance: Double) : SkillEffectEntity

/**
 * Electricidad: el daño y lo paraliza [seconds] (no se mueve ni ataca). En defensa es un golpe
 * normal.
 */
data class ParalyzeEffect(val seconds: Double) : SkillEffectEntity

/**
 * Oscuridad: el daño y le baja la confianza [points] puntos (de 0 a 100) durante el resto del combate; se
 * acumula. En el duelo, además, lo silencia (DuelBalance.DARK_SILENCE_SECONDS). Los enemigos de defensa no tienen confianza: allí es un golpe normal.
 */
data class ConfidenceLossEffect(val points: Double) : SkillEffectEntity

/**
 * Sangre (robo de vida): el daño y, además, le va quitando [fraction] × el daño del golpe a lo
 * largo de [seconds] segundos, que pasan a quien golpea. No se acumula: cada golpe nuevo reinicia
 * la transferencia con el daño de ese último golpe. En defensa es un golpe normal.
 */
data class LifeStealEffect(val fraction: Double, val seconds: Double) : SkillEffectEntity
