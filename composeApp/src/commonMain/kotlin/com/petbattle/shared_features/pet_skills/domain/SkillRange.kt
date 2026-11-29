package com.petbattle.shared_features.pet_skills.domain

/**
 * Alcance de una habilidad de combate: las cuatro columnas de la cuadrícula de habilidades
 * ([slot] es su número, de 1 a 4). Ver docs/habilidades.md.
 */
enum class SkillRange(val slot: Int) {
    /** Corto alcance: no se aleja mucho del pájaro. */
    short(1),

    /** Largo alcance: recorre un buen trozo de la pantalla. */
    long(2),

    /** Defensiva: envuelve al propio pájaro. */
    defensive(3),

    /** En área: afecta a una zona (un círculo) donde se lanza. */
    area(4),
}
