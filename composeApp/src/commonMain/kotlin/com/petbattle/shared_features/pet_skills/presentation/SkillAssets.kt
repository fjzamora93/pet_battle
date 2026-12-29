package com.petbattle.shared_features.pet_skills.presentation

import com.petbattle.resources.skill_icon_fire_burn
import com.petbattle.resources.skill_icon_water_slow
import com.petbattle.resources.skill_icon_air_megaspark
import com.petbattle.resources.skill_icon_air_static
import com.petbattle.resources.skill_icon_air_tornado
import com.petbattle.resources.skill_icon_air_zephyr
import com.petbattle.resources.skill_icon_earth_bugs
import com.petbattle.resources.skill_icon_earth_petrify
import com.petbattle.resources.skill_icon_earth_sand
import com.petbattle.resources.skill_icon_earth_rock
import com.petbattle.resources.skill_icon_earth_stone
import com.petbattle.resources.skill_icon_fire_tongues
import com.petbattle.resources.skill_icon_fire_heat_laser
import com.petbattle.resources.skill_icon_fire_torch
import com.petbattle.resources.skill_icon_fire_tower
import com.petbattle.resources.skill_icon_water_glaciation
import com.petbattle.resources.skill_icon_water_healing
import com.petbattle.resources.skill_icon_water_ice_needle
import com.petbattle.resources.skill_icon_water_tide
import com.petbattle.resources.skill_icon_air_chain_lightning
import com.petbattle.resources.skill_icon_earth_meteor_shower
import com.petbattle.resources.skill_icon_fire_purgatory
import com.petbattle.resources.skill_icon_water_frost_touch
import com.petbattle.resources.skill_icon_blood_fang
import com.petbattle.resources.skill_icon_blood_charm
import com.petbattle.resources.skill_icon_blood_bind
import com.petbattle.resources.skill_icon_blood_hemorrhage
import com.petbattle.resources.skill_icon_blood_vampirism
import com.petbattle.resources.ui_element_blood
import com.petbattle.resources.skill_icon_darkness_orb
import com.petbattle.resources.skill_icon_darkness_nightmare
import com.petbattle.resources.skill_icon_darkness_drain
import com.petbattle.resources.skill_icon_darkness_shadows
import com.petbattle.resources.skill_icon_darkness_clone
import com.petbattle.resources.skill_icon_light_flash
import com.petbattle.resources.skill_icon_light_spear
import com.petbattle.resources.skill_icon_light_sacred_aura
import com.petbattle.resources.skill_icon_light_judgment
import com.petbattle.resources.skill_icon_light_prism
import com.petbattle.resources.ui_element_air
import com.petbattle.resources.ui_element_earth
import com.petbattle.resources.ui_element_fire
import com.petbattle.resources.ui_element_water
import com.petbattle.resources.ui_type_darkness
import com.petbattle.resources.ui_type_light
import com.petbattle.resources.Res
import com.petbattle.resources.skill_air_blizzard
import com.petbattle.resources.skill_air_chain_lightning
import com.petbattle.resources.skill_air_cone
import com.petbattle.resources.skill_air_cyclone
import com.petbattle.resources.skill_air_gale
import com.petbattle.resources.skill_air_gust
import com.petbattle.resources.skill_air_megaspark
import com.petbattle.resources.skill_air_static
import com.petbattle.resources.skill_air_tailwind
import com.petbattle.resources.skill_air_tornado
import com.petbattle.resources.skill_air_zephyr
import com.petbattle.resources.skill_blood_bind
import com.petbattle.resources.skill_blood_charm
import com.petbattle.resources.skill_blood_cone
import com.petbattle.resources.skill_blood_fang
import com.petbattle.resources.skill_blood_hemorrhage
import com.petbattle.resources.skill_blood_leech
import com.petbattle.resources.skill_blood_thorns
import com.petbattle.resources.skill_blood_vampirism
import com.petbattle.resources.skill_darkness_clone
import com.petbattle.resources.skill_darkness_cone
import com.petbattle.resources.skill_darkness_drain
import com.petbattle.resources.skill_darkness_gloom
import com.petbattle.resources.skill_darkness_nightmare
import com.petbattle.resources.skill_darkness_orb
import com.petbattle.resources.skill_darkness_shade
import com.petbattle.resources.skill_darkness_shadows
import com.petbattle.resources.skill_earth_bugs
import com.petbattle.resources.skill_earth_cone
import com.petbattle.resources.skill_earth_meteor_shower
import com.petbattle.resources.skill_earth_petrify
import com.petbattle.resources.skill_earth_rock
import com.petbattle.resources.skill_earth_sand
import com.petbattle.resources.skill_earth_shell
import com.petbattle.resources.skill_earth_stone
import com.petbattle.resources.skill_electric_bolt
import com.petbattle.resources.skill_electric_charge
import com.petbattle.resources.skill_electric_cone
import com.petbattle.resources.skill_electric_spark
import com.petbattle.resources.skill_electric_storm
import com.petbattle.resources.skill_fire_burn
import com.petbattle.resources.skill_fire_cone
import com.petbattle.resources.skill_fire_embers
import com.petbattle.resources.skill_fire_heat_laser
import com.petbattle.resources.skill_fire_purgatory
import com.petbattle.resources.skill_fire_tongues
import com.petbattle.resources.skill_fire_torch
import com.petbattle.resources.skill_fire_tower
import com.petbattle.resources.skill_light_cone
import com.petbattle.resources.skill_light_flash
import com.petbattle.resources.skill_light_glare
import com.petbattle.resources.skill_light_gleam
import com.petbattle.resources.skill_light_judgment
import com.petbattle.resources.skill_light_prism
import com.petbattle.resources.skill_light_sacred_aura
import com.petbattle.resources.skill_light_spear
import com.petbattle.resources.skill_water_cone
import com.petbattle.resources.skill_water_drench
import com.petbattle.resources.skill_water_frost_touch
import com.petbattle.resources.skill_water_glaciation
import com.petbattle.resources.skill_water_healing
import com.petbattle.resources.skill_water_ice_needle
import com.petbattle.resources.skill_water_slow
import com.petbattle.resources.skill_water_tide
import com.petbattle.resources.skill_icon_fire_cone
import com.petbattle.resources.skill_icon_water_cone
import com.petbattle.resources.skill_icon_air_cone
import com.petbattle.resources.skill_icon_electric_cone
import com.petbattle.resources.skill_icon_earth_cone
import com.petbattle.resources.skill_icon_blood_cone
import com.petbattle.resources.skill_icon_darkness_cone
import com.petbattle.resources.skill_icon_light_cone
import com.petbattle.resources.ui_element_electric
import com.petbattle.resources.skill_icon_electric_storm
import com.petbattle.resources.skill_icon_electric_spark
import com.petbattle.resources.skill_icon_air_cyclone
import com.petbattle.resources.skill_icon_air_gale
import com.petbattle.resources.skill_icon_air_blizzard
import com.petbattle.resources.skill_icon_air_gust
import com.petbattle.resources.skill_icon_electric_bolt
import com.petbattle.resources.skill_icon_blood_leech
import com.petbattle.resources.skill_icon_darkness_shade
import com.petbattle.resources.skill_icon_light_glare
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import org.jetbrains.compose.resources.DrawableResource

// Assets de las habilidades de combate (se generan con tools/skill_sprites/generate_skills.py).

/** Icono de la habilidad para la cuadrícula (192 px); null si no está en la cuadrícula. */
val PetSkillEntity.icon: DrawableResource?
    get() = when (id) {
        "fire_tongues" -> Res.drawable.skill_icon_fire_tongues
        "fire_heat_laser" -> Res.drawable.skill_icon_fire_heat_laser
        "fire_torch" -> Res.drawable.skill_icon_fire_torch
        "fire_tower" -> Res.drawable.skill_icon_fire_tower
        "water_tide" -> Res.drawable.skill_icon_water_tide
        "water_ice_needle" -> Res.drawable.skill_icon_water_ice_needle
        "water_healing" -> Res.drawable.skill_icon_water_healing
        "water_glaciation" -> Res.drawable.skill_icon_water_glaciation
        "air_static" -> Res.drawable.skill_icon_air_static
        "air_megaspark" -> Res.drawable.skill_icon_air_megaspark
        "air_zephyr" -> Res.drawable.skill_icon_air_zephyr
        "air_tornado" -> Res.drawable.skill_icon_air_tornado
        "air_blizzard" -> Res.drawable.skill_icon_air_blizzard
        "air_gale" -> Res.drawable.skill_icon_air_gale
        "air_cyclone" -> Res.drawable.skill_icon_air_cyclone
        "electric_storm" -> Res.drawable.skill_icon_electric_storm
        // Chispazo (electricidad, corto alcance): icono propio; su hoja, con el estallido de rayos, también.
        "electric_spark" -> Res.drawable.skill_icon_electric_spark
        // Enraizar (la básica de tierra) lleva su propio icono de raíz, no el del elemento.
        "earth_rock" -> Res.drawable.skill_icon_earth_rock
        "earth_stone" -> Res.drawable.skill_icon_earth_stone
        "earth_sand" -> Res.drawable.skill_icon_earth_sand
        "earth_petrify" -> Res.drawable.skill_icon_earth_petrify
        "earth_bugs" -> Res.drawable.skill_icon_earth_bugs
        // Bola de fuego y Disparo de agua (las básicas del fuego y del agua) llevan el suyo.
        "fire_burn" -> Res.drawable.skill_icon_fire_burn
        "water_slow" -> Res.drawable.skill_icon_water_slow
        // Las demás básicas (activas de nivel 1) también llevan su icono de disparo, distinto del de su
        // elemento (ese es el de la pasiva de nivel 1).
        "air_gust" -> Res.drawable.skill_icon_air_gust
        "electric_bolt" -> Res.drawable.skill_icon_electric_bolt
        "blood_leech" -> Res.drawable.skill_icon_blood_leech
        "darkness_shade" -> Res.drawable.skill_icon_darkness_shade
        "light_glare" -> Res.drawable.skill_icon_light_glare
        // Las pasivas de nivel 1 llevan el icono de su elemento.
        "fire_embers" -> Res.drawable.ui_element_fire
        "water_drench" -> Res.drawable.ui_element_water
        "air_tailwind" -> Res.drawable.ui_element_air
        "electric_charge" -> Res.drawable.ui_element_electric
        "earth_shell" -> Res.drawable.ui_element_earth
        "blood_thorns" -> Res.drawable.ui_element_blood
        "darkness_gloom" -> Res.drawable.ui_type_darkness
        "light_gleam" -> Res.drawable.ui_type_light
        "fire_purgatory" -> Res.drawable.skill_icon_fire_purgatory
        "air_chain_lightning" -> Res.drawable.skill_icon_air_chain_lightning
        "water_frost_touch" -> Res.drawable.skill_icon_water_frost_touch
        "earth_meteor_shower" -> Res.drawable.skill_icon_earth_meteor_shower
        "blood_fang" -> Res.drawable.skill_icon_blood_fang
        "blood_charm" -> Res.drawable.skill_icon_blood_charm
        "blood_bind" -> Res.drawable.skill_icon_blood_bind
        "blood_hemorrhage" -> Res.drawable.skill_icon_blood_hemorrhage
        "blood_vampirism" -> Res.drawable.skill_icon_blood_vampirism
        "darkness_orb" -> Res.drawable.skill_icon_darkness_orb
        "darkness_nightmare" -> Res.drawable.skill_icon_darkness_nightmare
        "darkness_drain" -> Res.drawable.skill_icon_darkness_drain
        "darkness_shadows" -> Res.drawable.skill_icon_darkness_shadows
        "darkness_clone" -> Res.drawable.skill_icon_darkness_clone
        "light_flash" -> Res.drawable.skill_icon_light_flash
        "light_spear" -> Res.drawable.skill_icon_light_spear
        "light_sacred_aura" -> Res.drawable.skill_icon_light_sacred_aura
        "light_judgment" -> Res.drawable.skill_icon_light_judgment
        "light_prism" -> Res.drawable.skill_icon_light_prism
        // Conos (activas de nivel 4): usan la partícula de su elemento.
        "fire_cone" -> Res.drawable.skill_icon_fire_cone
        "water_cone" -> Res.drawable.skill_icon_water_cone
        "air_cone" -> Res.drawable.skill_icon_air_cone
        "electric_cone" -> Res.drawable.skill_icon_electric_cone
        "earth_cone" -> Res.drawable.skill_icon_earth_cone
        "blood_cone" -> Res.drawable.skill_icon_blood_cone
        "darkness_cone" -> Res.drawable.skill_icon_darkness_cone
        "light_cone" -> Res.drawable.skill_icon_light_cone
        else -> null
    }

/**
 * Hoja de partícula de la habilidad (`skill_<id>.png`): todas las habilidades tienen la suya, con las
 * filas de ParticleSheet (proyectil, impacto, estado, estela, especial, canalización, estallido y
 * segundo estado; las que no usa, transparentes). La generan tools/skill_sprites/generate_skills.py
 * y forge_sheet.py. Null si no está en la cuadrícula.
 */
val PetSkillEntity.particleSheet: DrawableResource?
    get() = when (id) {
        "fire_embers" -> Res.drawable.skill_fire_embers
        "fire_torch" -> Res.drawable.skill_fire_torch
        "fire_burn" -> Res.drawable.skill_fire_burn
        "fire_tongues" -> Res.drawable.skill_fire_tongues
        "fire_heat_laser" -> Res.drawable.skill_fire_heat_laser
        "fire_cone" -> Res.drawable.skill_fire_cone
        "fire_tower" -> Res.drawable.skill_fire_tower
        "fire_purgatory" -> Res.drawable.skill_fire_purgatory
        "air_tailwind" -> Res.drawable.skill_air_tailwind
        "air_zephyr" -> Res.drawable.skill_air_zephyr
        "air_gust" -> Res.drawable.skill_air_gust
        "air_blizzard" -> Res.drawable.skill_air_blizzard
        "air_gale" -> Res.drawable.skill_air_gale
        "air_cone" -> Res.drawable.skill_air_cone
        "air_cyclone" -> Res.drawable.skill_air_cyclone
        "air_tornado" -> Res.drawable.skill_air_tornado
        "water_drench" -> Res.drawable.skill_water_drench
        "water_healing" -> Res.drawable.skill_water_healing
        "water_slow" -> Res.drawable.skill_water_slow
        "water_tide" -> Res.drawable.skill_water_tide
        "water_ice_needle" -> Res.drawable.skill_water_ice_needle
        "water_cone" -> Res.drawable.skill_water_cone
        "water_glaciation" -> Res.drawable.skill_water_glaciation
        "water_frost_touch" -> Res.drawable.skill_water_frost_touch
        "earth_shell" -> Res.drawable.skill_earth_shell
        "earth_petrify" -> Res.drawable.skill_earth_petrify
        "earth_rock" -> Res.drawable.skill_earth_rock
        "earth_stone" -> Res.drawable.skill_earth_stone
        "earth_sand" -> Res.drawable.skill_earth_sand
        "earth_cone" -> Res.drawable.skill_earth_cone
        "earth_bugs" -> Res.drawable.skill_earth_bugs
        "earth_meteor_shower" -> Res.drawable.skill_earth_meteor_shower
        "electric_charge" -> Res.drawable.skill_electric_charge
        "air_static" -> Res.drawable.skill_air_static
        "electric_bolt" -> Res.drawable.skill_electric_bolt
        "electric_spark" -> Res.drawable.skill_electric_spark
        "air_megaspark" -> Res.drawable.skill_air_megaspark
        "electric_cone" -> Res.drawable.skill_electric_cone
        "electric_storm" -> Res.drawable.skill_electric_storm
        "air_chain_lightning" -> Res.drawable.skill_air_chain_lightning
        "light_gleam" -> Res.drawable.skill_light_gleam
        "light_sacred_aura" -> Res.drawable.skill_light_sacred_aura
        "light_glare" -> Res.drawable.skill_light_glare
        "light_flash" -> Res.drawable.skill_light_flash
        "light_spear" -> Res.drawable.skill_light_spear
        "light_cone" -> Res.drawable.skill_light_cone
        "light_judgment" -> Res.drawable.skill_light_judgment
        "light_prism" -> Res.drawable.skill_light_prism
        "darkness_gloom" -> Res.drawable.skill_darkness_gloom
        "darkness_drain" -> Res.drawable.skill_darkness_drain
        "darkness_shade" -> Res.drawable.skill_darkness_shade
        "darkness_orb" -> Res.drawable.skill_darkness_orb
        "darkness_nightmare" -> Res.drawable.skill_darkness_nightmare
        "darkness_cone" -> Res.drawable.skill_darkness_cone
        "darkness_shadows" -> Res.drawable.skill_darkness_shadows
        "darkness_clone" -> Res.drawable.skill_darkness_clone
        "blood_thorns" -> Res.drawable.skill_blood_thorns
        "blood_bind" -> Res.drawable.skill_blood_bind
        "blood_leech" -> Res.drawable.skill_blood_leech
        "blood_fang" -> Res.drawable.skill_blood_fang
        "blood_charm" -> Res.drawable.skill_blood_charm
        "blood_cone" -> Res.drawable.skill_blood_cone
        "blood_hemorrhage" -> Res.drawable.skill_blood_hemorrhage
        "blood_vampirism" -> Res.drawable.skill_blood_vampirism
        else -> null
    }

/** Nombre visible de cada alcance (columna de la cuadrícula). */
val SkillRange.label: String
    get() = when (this) {
        SkillRange.touch -> "Al chocar"
        SkillRange.defensive -> "Anillo"
        SkillRange.basic -> "Básica"
        SkillRange.short -> "Corto alcance"
        SkillRange.cone -> "Cono"
        SkillRange.long -> "Largo alcance"
        SkillRange.area -> "En área"
        SkillRange.special -> "Especial"
    }

