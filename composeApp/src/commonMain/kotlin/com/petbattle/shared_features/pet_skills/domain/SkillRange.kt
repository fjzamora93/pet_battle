package com.petbattle.shared_features.pet_skills.domain

/**
 * Alcance de una habilidad de combate: las columnas de la cuadrícula de habilidades ([slot] es
 * su número, de 0 a 5). Ver docs/habilidades.md.
 */
enum class SkillRange(val slot: Int) {
    /** Básica: el ataque de su elemento con el que nace toda mascota (columna 0). */
    basic(0),

    /** Corto alcance: no se aleja mucho del pájaro. */
    short(1),

    /** Largo alcance: recorre un buen trozo de la pantalla. */
    long(2),

    /** Defensiva: envuelve al propio pájaro. */
    defensive(3),

    /** En área: afecta a una zona (un círculo) donde se lanza. */
    area(4),

    /** Especial: una habilidad única por elemento, con su propia lógica (SpecialSkillEntity). */
    special(5),
}
