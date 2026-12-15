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
import com.petbattle.resources.skill_air_chain_lightning
import com.petbattle.resources.skill_earth_meteor_shower
import com.petbattle.resources.skill_fire_purgatory
import com.petbattle.resources.skill_water_frost_touch
import com.petbattle.resources.skill_icon_air_chain_lightning
import com.petbattle.resources.skill_icon_earth_meteor_shower
import com.petbattle.resources.skill_icon_fire_purgatory
import com.petbattle.resources.skill_icon_water_frost_touch
import com.petbattle.resources.skill_blood_fang
import com.petbattle.resources.skill_icon_blood_fang
import com.petbattle.resources.skill_blood_dart
import com.petbattle.resources.skill_icon_blood_dart
import com.petbattle.resources.skill_blood_bind
import com.petbattle.resources.skill_icon_blood_bind
import com.petbattle.resources.skill_blood_hemorrhage
import com.petbattle.resources.skill_icon_blood_hemorrhage
import com.petbattle.resources.skill_blood_vampirism
import com.petbattle.resources.skill_icon_blood_vampirism
import com.petbattle.resources.ui_element_blood
import com.petbattle.resources.skill_darkness_orb
import com.petbattle.resources.skill_icon_darkness_orb
import com.petbattle.resources.skill_darkness_nightmare
import com.petbattle.resources.skill_icon_darkness_nightmare
import com.petbattle.resources.skill_darkness_drain
import com.petbattle.resources.skill_icon_darkness_drain
import com.petbattle.resources.skill_darkness_shadows
import com.petbattle.resources.skill_icon_darkness_shadows
import com.petbattle.resources.skill_darkness_clone
import com.petbattle.resources.skill_icon_darkness_clone
import com.petbattle.resources.skill_light_flash
import com.petbattle.resources.skill_icon_light_flash
import com.petbattle.resources.skill_light_spear
import com.petbattle.resources.skill_light_spear_absorb
import com.petbattle.resources.skill_light_flash_absorb
import com.petbattle.resources.skill_light_glare_absorb
import com.petbattle.resources.skill_icon_light_spear
import com.petbattle.resources.skill_light_sacred_aura
import com.petbattle.resources.skill_icon_light_sacred_aura
import com.petbattle.resources.skill_light_judgment
import com.petbattle.resources.skill_icon_light_judgment
import com.petbattle.resources.skill_light_prism
import com.petbattle.resources.skill_icon_light_prism
import com.petbattle.resources.ui_element_air
import com.petbattle.resources.ui_element_earth
import com.petbattle.resources.ui_element_fire
import com.petbattle.resources.ui_element_water
import com.petbattle.resources.ui_type_darkness
import com.petbattle.resources.ui_type_light
import com.petbattle.resources.Res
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
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import org.jetbrains.compose.resources.DrawableResource

// Assets de las habilidades de combate (se generan con tools/skill_sprites/generate_skills.py).

/** Icono de la habilidad para la cuadrícula (192 px); null si no está en la cuadrícula. */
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
        "air_blizzard" -> Res.drawable.skill_icon_air_blizzard
        "air_gale" -> Res.drawable.skill_icon_air_gale
        "air_cyclone" -> Res.drawable.skill_icon_air_cyclone
        "electric_storm" -> Res.drawable.skill_icon_electric_storm
        // Chispazo (electricidad, corto alcance): usa la partícula de la electricidad.
        "electric_spark" -> Res.drawable.skill_icon_electric_spark
        "earth_stone" -> Res.drawable.skill_icon_earth_stone
        "earth_roots" -> Res.drawable.skill_icon_earth_roots
        "earth_petrify" -> Res.drawable.skill_icon_earth_petrify
        "earth_bugs" -> Res.drawable.skill_icon_earth_bugs
        // Las básicas (activas de nivel 1) y las pasivas de nivel 1 llevan el icono de su elemento.
        "fire_burn" -> Res.drawable.ui_element_fire
        "water_slow" -> Res.drawable.ui_element_water
        "air_gust" -> Res.drawable.ui_element_air
        "electric_bolt" -> Res.drawable.ui_element_electric
        "earth_rock" -> Res.drawable.ui_element_earth
        "blood_leech" -> Res.drawable.ui_element_blood
        "darkness_shade" -> Res.drawable.ui_type_darkness
        "light_glare" -> Res.drawable.ui_type_light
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
        "blood_dart" -> Res.drawable.skill_icon_blood_dart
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
 * Hoja de partícula de la habilidad (como las de elemento: fila 0 proyectil, fila 1 impacto,
 * 6 frames por fila); null si no tiene propia y se usa la de su elemento (las básicas y Ventisca,
 * Vendaval, Ciclón y Tormenta eléctrica).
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
        "fire_purgatory" -> Res.drawable.skill_fire_purgatory
        "air_chain_lightning" -> Res.drawable.skill_air_chain_lightning
        "water_frost_touch" -> Res.drawable.skill_water_frost_touch
        "earth_meteor_shower" -> Res.drawable.skill_earth_meteor_shower
        "blood_fang" -> Res.drawable.skill_blood_fang
        "blood_dart" -> Res.drawable.skill_blood_dart
        "blood_bind" -> Res.drawable.skill_blood_bind
        "blood_hemorrhage" -> Res.drawable.skill_blood_hemorrhage
        "blood_vampirism" -> Res.drawable.skill_blood_vampirism
        "darkness_orb" -> Res.drawable.skill_darkness_orb
        "darkness_nightmare" -> Res.drawable.skill_darkness_nightmare
        "darkness_drain" -> Res.drawable.skill_darkness_drain
        "darkness_shadows" -> Res.drawable.skill_darkness_shadows
        "darkness_clone" -> Res.drawable.skill_darkness_clone
        "light_flash" -> Res.drawable.skill_light_flash
        "light_spear" -> Res.drawable.skill_light_spear
        "light_sacred_aura" -> Res.drawable.skill_light_sacred_aura
        "light_judgment" -> Res.drawable.skill_light_judgment
        "light_prism" -> Res.drawable.skill_light_prism
        else -> null
    }

/**
 * Hoja auxiliar de luz cargada (una fila de 6 frames en bucle): se dibuja detrás de un proyectil
 * de luz que ha absorbido un ataque enemigo (DuelShot.isCharged). Null si la habilidad no dispara
 * proyectiles de luz.
 */
val PetSkillEntity.absorbSheet: DrawableResource?
    get() = when (id) {
        "light_glare" -> Res.drawable.skill_light_glare_absorb
        "light_flash" -> Res.drawable.skill_light_flash_absorb
        "light_spear" -> Res.drawable.skill_light_spear_absorb
        else -> null
    }

/** Nombre visible de cada alcance (columna de la cuadrícula). */
val SkillRange.label: String
    get() = when (this) {
        SkillRange.touch -> "Al chocar"
        SkillRange.defensive -> "Halo"
        SkillRange.basic -> "Básica"
        SkillRange.short -> "Corto alcance"
        SkillRange.cone -> "Cono"
        SkillRange.long -> "Largo alcance"
        SkillRange.area -> "En área"
        SkillRange.special -> "Especial"
    }

/** Explicación de cada alcance (el botón "i" de la cuadrícula). */
val SkillRange.explanation: String
    get() = when (this) {
        SkillRange.touch -> "Pasiva: al chocar con el rival, le aplica el efecto de su elemento (sin golpe). Nace con la de su elemento: si el hueco pasivo está vacío, lleva esa."
        SkillRange.defensive -> "Pasiva: un halo que rodea al pájaro y golpea a quien lo toca; al golpear se apaga hasta su recarga."
        SkillRange.basic -> "Disparo de su elemento, con el que nace. Si el hueco automático está vacío, se lanza ella."
        SkillRange.short -> "Disparo que se apaga a poca distancia del pájaro (3 lados); recarga rápida."
        SkillRange.cone -> "El pájaro se para y lanza un cono hacia donde apunta: golpea al rival que esté dentro. Pensada como manual."
        SkillRange.long -> "Disparo que cruza la pantalla hasta el borde."
        SkillRange.area -> "Golpe en una zona (un círculo) donde apunta. Pensada como manual."
        SkillRange.special -> "Única de cada elemento, con su propia forma de funcionar. Pensada como manual."
    }
