package com.petbattle.shared_features.pet_skills.domain

/**
 * Alcance de una habilidad de combate: las columnas de la cuadrícula de habilidades. Ver
 * docs/habilidades.md. La cuadrícula son **dos tablas**:
 *
 * - **Pasivas** ([isPassive]): nivel 1, [touch] (el efecto de su elemento al chocar) y nivel 2,
 *   [defensive] (los halos). Van al hueco **pasivo**.
 * - **Activas**: nivel 1 [basic], 2 [short], 3 [long], 4 [cone], 5 [area] y 6 [special]. Las de
 *   niveles 1, 2 y 3 van al hueco **automático** (se lanzan solas); las de 4, 5 y 6, al **manual**
 *   (se lanzan al tocar la pantalla en el duelo): ver [isManual].
 *
 * [level] es su número dentro de su tabla (de 1 en adelante); también es lo que vale en los puntos
 * de dificultad de la campaña.
 */
enum class SkillRange(val level: Int, val isPassive: Boolean = false) {
    /** Pasiva de nivel 1: al chocar con el rival, le aplica el efecto básico de su elemento. */
    touch(1, isPassive = true),

    /** Pasiva de nivel 2 (de zona): un halo que rodea al propio pájaro y golpea a quien lo toca. */
    defensive(2, isPassive = true),

    /** Básica: el ataque de su elemento con el que nace toda mascota (activa de nivel 1). */
    basic(1),

    /** Corto alcance: no se aleja mucho del pájaro. */
    short(2),

    /** Largo alcance: recorre un buen trozo de la pantalla. */
    long(3),

    /** Cono: el pájaro se para y lanza un cono delante de sí (golpea al rival que esté dentro). */
    cone(4),

    /** En área: afecta a una zona (un círculo) donde se lanza. */
    area(5),

    /** Especial: una habilidad única por elemento, con su propia lógica (SpecialSkillEntity). */
    special(6);

    /** Va en el hueco manual (niveles 4, 5 y 6 de las activas): el jugador la lanza tocando la pantalla. */
    val isManual: Boolean get() = this == cone || this == area || this == special

    /** Nombre corto de su columna: "P1", "P2" las pasivas y "1" a "6" las activas. */
    val code: String get() = if (isPassive) "P$level" else "$level"

    companion object {
        /** Columnas de la tabla de pasivas, en orden. */
        val passive: List<SkillRange> get() = entries.filter { it.isPassive }

        /** Columnas de la tabla de activas, en orden. */
        val active: List<SkillRange> get() = entries.filter { !it.isPassive }

        /** Columnas del hueco automático, en orden. */
        val auto: List<SkillRange> get() = active.filter { !it.isManual }

        /** Columnas activas del hueco manual, en orden. */
        val manual: List<SkillRange> get() = entries.filter { it.isManual }
    }
}
