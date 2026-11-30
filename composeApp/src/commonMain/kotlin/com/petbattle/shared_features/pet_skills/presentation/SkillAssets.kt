package com.petbattle.shared_features.pet_skills.presentation

import com.petbattle.resources.skill_air_megaspark
import com.petbattle.resources.skill_air_static
import com.petbattle.resources.skill_air_tornado
import com.petbattle.resources.skill_air_zephyr
import com.petbattle.resources.skill_earth_bugs
import com.petbattle.resources.skill_earth_petrify
import com.petbattle.resources.skill_earth_roots
import com.petbattle.resources.skill_earth_stone
import com.petbattle.resources.skill_fire_fireball
import com.petbattle.resources.skill_fire_heat_laser
import com.petbattle.resources.skill_fire_torch
import com.petbattle.resources.skill_fire_tower
import com.petbattle.resources.skill_icon_air_megaspark
import com.petbattle.resources.skill_icon_air_static
import com.petbattle.resources.skill_icon_air_tornado
import com.petbattle.resources.skill_icon_air_zephyr
import com.petbattle.resources.skill_icon_earth_bugs
import com.petbattle.resources.skill_icon_earth_petrify
import com.petbattle.resources.skill_icon_earth_roots
import com.petbattle.resources.skill_icon_earth_stone
import com.petbattle.resources.skill_icon_fire_fireball
import com.petbattle.resources.skill_icon_fire_heat_laser
import com.petbattle.resources.skill_icon_fire_torch
import com.petbattle.resources.skill_icon_fire_tower
import com.petbattle.resources.skill_icon_water_glaciation
import com.petbattle.resources.skill_icon_water_healing
import com.petbattle.resources.skill_icon_water_ice_needle
import com.petbattle.resources.skill_icon_water_shot
import com.petbattle.resources.skill_water_glaciation
import com.petbattle.resources.skill_water_healing
import com.petbattle.resources.skill_water_ice_needle
import com.petbattle.resources.skill_water_shot
import com.petbattle.resources.Res
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import org.jetbrains.compose.resources.DrawableResource

// Assets de las habilidades de combate (se generan con tools/skill_sprites/generate_skills.py).

/** Icono de la habilidad para la cuadrícula (192 px); null si no es de combate. */
val PetSkillEntity.icon: DrawableResource?
    get() = when (id) {
        "fire_fireball" -> Res.drawable.skill_icon_fire_fireball
        "fire_heat_laser" -> Res.drawable.skill_icon_fire_heat_laser
        "fire_torch" -> Res.drawable.skill_icon_fire_torch
        "fire_tower" -> Res.drawable.skill_icon_fire_tower
        "water_shot" -> Res.drawable.skill_icon_water_shot
        "water_ice_needle" -> Res.drawable.skill_icon_water_ice_needle
        "water_healing" -> Res.drawable.skill_icon_water_healing
        "water_glaciation" -> Res.drawable.skill_icon_water_glaciation
        "air_static" -> Res.drawable.skill_icon_air_static
        "air_megaspark" -> Res.drawable.skill_icon_air_megaspark
        "air_zephyr" -> Res.drawable.skill_icon_air_zephyr
        "air_tornado" -> Res.drawable.skill_icon_air_tornado
        "earth_stone" -> Res.drawable.skill_icon_earth_stone
        "earth_roots" -> Res.drawable.skill_icon_earth_roots
        "earth_petrify" -> Res.drawable.skill_icon_earth_petrify
        "earth_bugs" -> Res.drawable.skill_icon_earth_bugs
        else -> null
    }

/**
 * Hoja de partícula de la habilidad (como las de elemento: fila 0 proyectil, fila 1 impacto,
 * 6 frames de 64 px por fila); null si no tiene propia y se usa la de su elemento.
 */
val PetSkillEntity.particleSheet: DrawableResource?
    get() = when (id) {
        "fire_fireball" -> Res.drawable.skill_fire_fireball
        "fire_heat_laser" -> Res.drawable.skill_fire_heat_laser
        "fire_torch" -> Res.drawable.skill_fire_torch
        "fire_tower" -> Res.drawable.skill_fire_tower
        "water_shot" -> Res.drawable.skill_water_shot
        "water_ice_needle" -> Res.drawable.skill_water_ice_needle
        "water_healing" -> Res.drawable.skill_water_healing
        "water_glaciation" -> Res.drawable.skill_water_glaciation
        "air_static" -> Res.drawable.skill_air_static
        "air_megaspark" -> Res.drawable.skill_air_megaspark
        "air_zephyr" -> Res.drawable.skill_air_zephyr
        "air_tornado" -> Res.drawable.skill_air_tornado
        "earth_stone" -> Res.drawable.skill_earth_stone
        "earth_roots" -> Res.drawable.skill_earth_roots
        "earth_petrify" -> Res.drawable.skill_earth_petrify
        "earth_bugs" -> Res.drawable.skill_earth_bugs
        else -> null
    }

/** Nombre visible de cada alcance (columna de la cuadrícula). */
val SkillRange.label: String
    get() = when (this) {
        SkillRange.short -> "Corto alcance"
        SkillRange.long -> "Largo alcance"
        SkillRange.defensive -> "Defensiva"
        SkillRange.area -> "En área"
    }

/** Explicación de cada alcance (el botón "i" de la cuadrícula). */
val SkillRange.explanation: String
    get() = when (this) {
        SkillRange.short -> "Pensada para que no se aleje mucho del pájaro."
        SkillRange.long -> "Pensada para un largo recorrido por la pantalla."
        SkillRange.defensive -> "Pensada para envolver al propio pájaro."
        SkillRange.area -> "Pensada para afectar a una zona, como un círculo donde se lanza."
    }
