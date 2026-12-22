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
 * a qué elementos es débil (un golpe quita 2 capas), cuáles resiste (no le quita ninguna) y cuáles
 * además le benefician (le curan una capa o lo aceleran).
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
    /** Elementos que, además de no hacerle nada, le curan una capa (sin pasar de las de salida). */
    val healedBy: Set<PetElement> = emptySet(),
    /** Elementos que, además de no hacerle nada, lo aceleran un rato. */
    val hastedBy: Set<PetElement> = emptySet(),
    /** Alcances de las activas que no le hacen nada (el plomo: las activas 1 y 2). */
    val immuneRanges: Set<SkillRange> = emptySet(),
    /** Lo que se cuenta de él en el aviso de la oleada en que sale por primera vez. */
    val hint: String,
) {
    wood("Madera", 1, speed = 1.15, weak = setOf(fire, earth), resists = setOf(water), hint = "Débil al fuego y a la tierra; el agua no le hace nada."),
    iron("Hierro", 2, weak = setOf(water, electric), resists = setOf(air, earth), hint = "El agua lo oxida y la electricidad lo atraviesa; el aire y la tierra no le hacen nada."),
    steel(
        "Acero", 3, speed = 0.9, weak = setOf(electric), resists = setOf(fire, blood, darkness),
        hint = "Solo la electricidad le hace daño de verdad; resiste fuego, sangre y oscuridad. Se oxida a hierro y luego a madera.",
    ),
    ice(
        "Hielo", 2, weak = setOf(fire, light), resists = setOf(air, water), healedBy = setOf(water),
        hint = "Débil al fuego y a la luz; el agua lo cura. Al romperse deja una placa que te frena.",
    ),
    flame(
        "Fuego", 2, speed = 1.05, weak = setOf(water, earth), resists = setOf(fire, air), healedBy = setOf(fire), hastedBy = setOf(air),
        hint = "Débil al agua y a la tierra; el fuego lo cura y el aire lo acelera. Deja brasas que enfrían tus habilidades.",
    ),
    stone("Piedra", 4, speed = 0.6, weak = setOf(earth, water), resists = setOf(air, electric), hint = "Lenta y dura: la tierra y el agua la rompen; el aire y la electricidad, no."),
    shadow(
        "Sombra", 2, speed = 1.1, weak = setOf(light), resists = setOf(darkness),
        hint = "Se vuelve invisible 2 s de cada 4 y entonces no se le puede dar. La luz la deja a la vista para siempre.",
    ),
    paper("Papel", 1, speed = 1.6, weak = setOf(air, fire), hint = "Muy rápido y en zigzag; el aire y el fuego lo deshacen."),
    lead(
        "Plomo", 3, speed = 0.8, immuneRanges = setOf(SkillRange.basic, SkillRange.short),
        hint = "Las activas 1 y 2 no le hacen nada: hacen falta las de nivel 3 en adelante (o las pasivas).",
    ),
    nest("Nido", 2, speed = 0.9, weak = setOf(fire), hint = "Al romperse suelta 3 señuelos pequeños de madera."),
    mirror("Espejo", 2, resists = setOf(light), weak = setOf(earth), hint = "Refleja la luz; todo lo demás lo rompe (la tierra, de dos en dos)."),
    boss(
        "Gran señuelo", 20, speed = 0.5, size = 2.0,
        hint = "Enorme y con 20 capas: cada 5 capas que pierde suelta 2 señuelos.",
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
        range != null && range in immuneRanges -> DecoyReaction.Resisted
        element in healedBy -> DecoyReaction.Healed
        element in hastedBy -> DecoyReaction.Hasted
        element in resists -> DecoyReaction.Resisted
        element in weak -> DecoyReaction.Weak
        else -> DecoyReaction.Normal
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

/** Lo que le pasa a un señuelo con un golpe (ver DecoyKind.reactionTo). */
enum class DecoyReaction { Normal, Weak, Resisted, Healed, Hasted }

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
