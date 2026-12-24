package com.petbattle.shared_features.species_cards.domain

import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.secondaryElements
import com.petbattle.shared_features.pet_species.domain.PetSpecies

/**
 * Lo que mejora en combate a una mascota el **nivel de su especie** ([SpeciesLevels]): vida de más por cada
 * nivel de la mascota ([healthPerLevel]) y fracciones de más de daño, de resistencia de entrada, de velocidad
 * de sus proyectiles y de velocidad de ataque. Solo lo tienen las mascotas del jugador, nunca los rivales.
 */
data class SpeciesBonus(
    val healthPerLevel: Double = 0.0,
    val damage: Double = 0.0,
    val resistance: Double = 0.0,
    val projectileSpeed: Double = 0.0,
    val attackSpeed: Double = 0.0,
) {
    operator fun plus(o: SpeciesBonus) = SpeciesBonus(
        healthPerLevel + o.healthPerLevel, damage + o.damage, resistance + o.resistance,
        projectileSpeed + o.projectileSpeed, attackSpeed + o.attackSpeed,
    )

    companion object {
        val none = SpeciesBonus()
    }
}

/** Una mejora de un nivel de especie: qué da ([bonus]) y cómo se cuenta ([label], p. ej. "+2 % de daño"). */
data class SpeciesPerk(val label: String, val bonus: SpeciesBonus)

/**
 * El **nivel de especie**, de 0 a [MAX_LEVEL]: sube con las cartas que sobran después de desbloquearla
 * (SpeciesCardRules.levelOf). Cada nivel da una mejora **suave** a todas las mascotas de esa especie, y no
 * todas las especies mejoran igual: dos de los cinco niveles dependen de sus elementos.
 *
 * | Nivel | Mejora |
 * |---|---|
 * | 1 | +1 de vida por nivel de la mascota |
 * | 2 | +2 % de daño |
 * | 3 | la especialidad de su elemento primario ([specialityOf]) |
 * | 4 | otro +1 de vida por nivel de la mascota |
 * | 5 | la especialidad de su elemento secundario |
 */
object SpeciesLevels {
    const val MAX_LEVEL = 5

    private const val HEALTH = 1.0
    private const val DAMAGE = 0.02
    private const val SPECIALITY_DAMAGE = 0.03
    private const val RESISTANCE = 0.03
    private const val PROJECTILE_SPEED = 0.05
    private const val ATTACK_SPEED = 0.03

    /**
     * La especialidad de cada elemento: fuego y sangre, daño; tierra y agua, resistencia de entrada; aire y
     * luz, proyectiles más rápidos; electricidad y oscuridad, velocidad de ataque.
     */
    fun specialityOf(element: PetElement): SpeciesPerk = when (element) {
        PetElement.fire, PetElement.blood -> SpeciesPerk("+3 % de daño", SpeciesBonus(damage = SPECIALITY_DAMAGE))
        PetElement.earth, PetElement.water -> SpeciesPerk("+3 % de resistencia", SpeciesBonus(resistance = RESISTANCE))
        PetElement.air, PetElement.light -> SpeciesPerk("+5 % de velocidad de proyectil", SpeciesBonus(projectileSpeed = PROJECTILE_SPEED))
        PetElement.electric, PetElement.darkness -> SpeciesPerk("+3 % de velocidad de ataque", SpeciesBonus(attackSpeed = ATTACK_SPEED))
    }

    /** Las mejoras de [species], una por nivel (la primera, la del nivel 1). */
    fun perksOf(species: PetSpecies): List<SpeciesPerk> {
        val health = SpeciesPerk("+1 de vida por nivel", SpeciesBonus(healthPerLevel = HEALTH))
        return listOf(
            health,
            SpeciesPerk("+2 % de daño", SpeciesBonus(damage = DAMAGE)),
            specialityOf(species.element),
            health,
            specialityOf(species.secondaryElements.firstOrNull() ?: species.element),
        )
    }

    /** Todo lo que da [species] a [level]: la suma de las mejoras de sus niveles. */
    fun bonusOf(species: PetSpecies, level: Int): SpeciesBonus =
        perksOf(species).take(level.coerceIn(0, MAX_LEVEL)).fold(SpeciesBonus.none) { sum, perk -> sum + perk.bonus }
}
