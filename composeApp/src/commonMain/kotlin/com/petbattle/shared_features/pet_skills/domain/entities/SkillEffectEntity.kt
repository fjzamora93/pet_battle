package com.petbattle.shared_features.pet_skills.domain.entities

/**
 * Lo que hace una habilidad al enemigo al que golpea, además de (o en lugar de) el daño
 * normal. Solo datos: el duelo (DuelGame) lo interpreta.
 */
sealed interface SkillEffectEntity

/** Golpe normal: todo el daño se aplica de una vez (tierra). */
data object DirectDamageEffect : SkillEffectEntity

/** Quemadura (fuego): sin daño instantáneo; daño × [damageMultiplier] durante [seconds]. */
data class BurnEffect(val damageMultiplier: Double, val seconds: Double) : SkillEffectEntity

/**
 * Ralentización (agua): se mueve a [speedFactor] de su velocidad durante [seconds]. Frena
 * también el ataque, se va pasando a ticks y dura un tick más por cada acierto de agua anterior
 * (ver DuelGame.soak).
 */
data class SlowEffect(val speedFactor: Double, val seconds: Double) : SkillEffectEntity

/**
 * Aire: en el duelo no empuja al rival (el que sale despedido es quien dispara: retroceso, ver
 * DuelGame); [distance] ya no se usa.
 */
data class KnockbackEffect(val distance: Double) : SkillEffectEntity

/**
 * Electricidad: el daño y lo paraliza [seconds] (no se mueve ni ataca).
 */
data class ParalyzeEffect(val seconds: Double) : SkillEffectEntity

/**
 * Oscuridad: el daño y le baja la confianza [points] puntos (de 0 a 100) mientras dure la marca de
 * oscuridad que dejan sus activas (DuelBalance.DARK_MARK_SECONDS); se acumula. Además, lo silencia (DuelBalance.DARK_SILENCE_SECONDS).
 */
data class ConfidenceLossEffect(val points: Double) : SkillEffectEntity

/**
 * Sangre (robo de vida): en el duelo, sin daño instantáneo; el daño del golpe se reparte en ticks
 * como una quemadura (DuelBalance.DOT_TICK_SECONDS, DuelBalance.DOT_BASE_TICKS) y quien golpea se
 * cura una parte de cada tick (DuelBalance.BLOOD_HEAL_FRACTION, fija y sin contar la resistencia). Se acumula.
 */
data object LifeStealEffect : SkillEffectEntity
