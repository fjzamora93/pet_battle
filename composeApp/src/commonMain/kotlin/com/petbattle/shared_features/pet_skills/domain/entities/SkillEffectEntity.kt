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
 * Ralentización (agua): se mueve a [speedFactor] de su velocidad durante [seconds]. En el duelo frena
 * también el ataque, se va pasando a ticks y dura un tick más por cada acierto de agua anterior
 * (ver DuelGame.soak); en defensa es fija.
 */
data class SlowEffect(val speedFactor: Double, val seconds: Double) : SkillEffectEntity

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
 * Sangre (robo de vida): en el duelo, sin daño instantáneo; el daño del golpe se reparte en ticks
 * como una quemadura (DuelBalance.DOT_TICK_SECONDS, DuelBalance.DOT_BASE_TICKS) y quien golpea se
 * cura una parte de cada tick (DuelBalance.BLOOD_HEAL_FRACTION, +DuelBalance.BLOOD_HEAL_PER_HIT por acierto). Se acumula. En defensa es un golpe normal.
 */
data object LifeStealEffect : SkillEffectEntity
