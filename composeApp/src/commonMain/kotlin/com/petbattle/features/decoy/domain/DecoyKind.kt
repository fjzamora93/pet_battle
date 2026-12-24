package com.petbattle.features.decoy.domain

import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetElement.air
import com.petbattle.shared_features.pet_skills.domain.PetElement.blood
import com.petbattle.shared_features.pet_skills.domain.PetElement.darkness
import com.petbattle.shared_features.pet_skills.domain.PetElement.earth
import com.petbattle.shared_features.pet_skills.domain.PetElement.electric
import com.petbattle.shared_features.pet_skills.domain.PetElement.fire
import com.petbattle.shared_features.pet_skills.domain.PetElement.light
import com.petbattle.shared_features.pet_skills.domain.PetElement.water
import com.petbattle.shared_features.pet_skills.domain.SkillRange

/**
 * Tipo de señuelo (ver docs/reglas-de-cuidado.md, «El señuelo»): cuántas capas trae, cómo vuela y
 * a qué elementos es débil (un golpe quita 2 capas), cuáles resiste (el golpe solo acierta la mitad
 * de las veces: DecoyRules.RESISTED_HIT_CHANCE) y cuáles, además, lo aceleran cuando fallan.
 */
enum class DecoyKind(
    /** Nombre en pantalla. */
    val label: String,
    /** Capas con las que sale. */
    val layers: Int,
    /** Velocidad de vuelo respecto a la normal. */
    val speed: Double = 1.0,
    /** Tamaño respecto a un pájaro normal (se ve y se le golpea en proporción). */
    val size: Double = 1.0,
    val weak: Set<PetElement> = emptySet(),
    val resists: Set<PetElement> = emptySet(),
    /** Elementos que resiste y que, cuando el golpe falla, además lo aceleran un rato. */
    val hastedBy: Set<PetElement> = emptySet(),
    /** Alcances de las activas que resiste, sean del elemento que sean (el plomo: las activas 1 y 2). */
    val resistedRanges: Set<SkillRange> = emptySet(),
    /** Lo que hace de especial, si hace algo: se cuenta en el aviso de la oleada en que sale por primera vez. */
    val note: String? = null,
) {
    wood("Madera", 1, speed = 1.15, weak = setOf(fire, earth), resists = setOf(water)),
    iron("Hierro", 2, weak = setOf(water, electric), resists = setOf(air, earth)),
    steel("Acero", 3, speed = 0.9, weak = setOf(electric), resists = setOf(fire, blood, darkness)),
    ice(
        "Hielo", 2, weak = setOf(fire, light), resists = setOf(air, water),
        note = "Al romperse deja hielo que te frena.",
    ),
    flame(
        "Fuego", 2, speed = 1.05, weak = setOf(water, earth), resists = setOf(fire, air), hastedBy = setOf(air),
        note = "Al romperse deja brasas que retrasan tus habilidades.",
    ),
    stone("Piedra", 4, speed = 0.6, weak = setOf(earth, water), resists = setOf(air, electric)),
    shadow(
        "Sombra", 2, speed = 1.1, weak = setOf(light), resists = setOf(darkness),
        note = "Se esconde a ratos; la luz la descubre.",
    ),
    paper("Papel", 1, speed = 1.6, weak = setOf(air, fire), note = "Muy rápido."),
    lead(
        "Plomo", 3, speed = 0.8, resistedRanges = setOf(SkillRange.basic, SkillRange.short),
        note = "Resiste las activas 1 y 2.",
    ),
    nest("Nido", 2, speed = 0.9, weak = setOf(fire), note = "Al romperse suelta 3 pequeños."),
    mirror("Espejo", 2, resists = setOf(light), weak = setOf(earth)),
    boss(
        "Gran señuelo", 20, speed = 0.5, size = 2.0,
        note = "Cada 5 capas que pierde suelta 2 señuelos.",
    ),
    ;

    /**
     * El tipo que se ve con [layersLeft] capas: el acero se oxida a hierro (2) y a madera (1); el
     * hierro, a madera (1). Los demás no cambian.
     */
    fun shownAt(layersLeft: Int): DecoyKind = when (this) {
        steel -> when {
            layersLeft >= 3 -> steel
            layersLeft == 2 -> iron
            else -> wood
        }
        iron -> if (layersLeft >= 2) iron else wood
        else -> this
    }

    /** Lo que le hace un golpe de [element] con una activa de [range] (null: pasiva o sin alcance). */
    fun reactionTo(element: PetElement, range: SkillRange?): DecoyReaction = when {
        range != null && range in resistedRanges -> DecoyReaction.Resisted
        element in hastedBy -> DecoyReaction.Hasted
        element in resists -> DecoyReaction.Resisted
        element in weak -> DecoyReaction.Weak
        else -> DecoyReaction.Normal
    }

    companion object {
        /**
         * El señuelo con el que se dibuja un rival de los escenarios intermedios de la campaña que ataca
         * con [element] (CampaignBoss.stage): el que más se le parece.
         */
        fun lookOf(element: PetElement): DecoyKind = when (element) {
            fire -> flame
            water -> ice
            air -> paper
            earth -> stone
            electric -> steel
            light -> mirror
            darkness -> shadow
            blood -> iron
        }
    }

    /** Nombre del fichero de su hoja de dibujo (en composeResources/drawable). */
    val sheet: String get() = when (this) {
        wood -> "decoy_1"
        iron -> "decoy_2"
        steel -> "decoy_3"
        flame -> "decoy_fire"
        else -> "decoy_$name"
    }
}

/**
 * Cómo recibe un señuelo un golpe (ver DecoyKind.reactionTo). [resists]: solo acierta la mitad de las
 * veces (DecoyRules.RESISTED_HIT_CHANCE); con [Hasted], además, si falla lo acelera.
 */
enum class DecoyReaction(val resists: Boolean = false) { Normal, Weak, Resisted(resists = true), Hasted(resists = true) }

/** Nombre en pantalla de un elemento (para los avisos del señuelo). */
fun PetElement.decoyLabel(): String = when (this) {
    fire -> "fuego"
    air -> "aire"
    electric -> "electricidad"
    water -> "agua"
    earth -> "tierra"
    light -> "luz"
    darkness -> "oscuridad"
    blood -> "sangre"
}
