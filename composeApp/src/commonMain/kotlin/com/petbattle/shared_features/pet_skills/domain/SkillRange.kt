package com.petbattle.shared_features.pet_skills.domain

/**
 * Alcance de una habilidad de combate: las columnas de la cuadrícula de habilidades ([slot] es
 * su número, de 0 a 6). Ver docs/habilidades.md.
 *
 * Las columnas 0, 1, 3 y 4 van al hueco **automático** (se lanzan solas); las **activas** (2, el
 * cono, 5 y 6), al hueco **manual** (se lanzan al tocar la pantalla en el duelo): ver [isManual].
 */
enum class SkillRange(val slot: Int) {
    /** Básica: el ataque de su elemento con el que nace toda mascota (columna 0). */
    basic(0),

    /** Corto alcance: no se aleja mucho del pájaro. */
    short(1),

    /** Cono: el pájaro se para y lanza un cono delante de sí (golpea al rival que esté dentro). */
    cone(2),

    /** Largo alcance: recorre un buen trozo de la pantalla. */
    long(3),

    /** Defensiva (de zona): un halo que rodea al propio pájaro y golpea a quien lo toca. */
    defensive(4),

    /** En área: afecta a una zona (un círculo) donde se lanza. */
    area(5),

    /** Especial: una habilidad única por elemento, con su propia lógica (SpecialSkillEntity). */
    special(6);

    /** Activa: va en el hueco manual (columnas 2, 5 y 6): el jugador la lanza tocando la pantalla. */
    val isManual: Boolean get() = this == cone || slot >= area.slot

    companion object {
        /** Columnas del hueco automático, en orden. */
        val auto: List<SkillRange> get() = entries.filter { !it.isManual }

        /** Columnas activas (hueco manual), en orden. */
        val manual: List<SkillRange> get() = entries.filter { it.isManual }
    }
}
