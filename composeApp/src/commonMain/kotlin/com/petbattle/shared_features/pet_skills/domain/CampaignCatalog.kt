package com.petbattle.shared_features.pet_skills.domain

import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_species.domain.PetSpecies

/**
 * Un punto del recorrido de la campaña: un **jefe** ([isBoss], que enseña la habilidad del
 * escenario [level]) o uno de los **escenarios intermedios** que hay antes de él ([stage], 1 o 2),
 * que solo dan oro, experiencia y puntos de habilidad. [index] es su puesto en el recorrido.
 */
data class CampaignNode(val index: Int, val level: Int, val isBoss: Boolean, val stage: Int = 0)

/**
 * La **campaña** de la partida normal: un jefe por cada habilidad de la cuadrícula ([levels]),
 * que enseña esa habilidad al vencerlo, y entre un jefe y el siguiente, **dos escenarios
 * intermedios** ([nodes]). Se juegan en orden: cada punto del recorrido se desbloquea al superar
 * el anterior, y los ya superados se pueden repetir. Ver docs/reglas-de-combate.md, "Campaña".
 *
 * El orden no es lineal por elemento: empiezan los cuatro clásicos (fuego, aire, agua, tierra),
 * luego entra la electricidad, después la oscuridad y la luz, y la sangre al final de la primera
 * vuelta; a partir de ahí se intercalan en tramos. Dentro de un elemento, siempre de la columna
 * más baja a la más alta (para aprender una, antes se han superado las de menos nivel).
 */
object CampaignCatalog {
    /** Cada escenario: el elemento y la columna (nivel) de la habilidad que enseña. */
    private val order: List<Pair<PetElement, Int>> = run {
        val f = PetElement.fire
        val a = PetElement.air
        val w = PetElement.water
        val e = PetElement.earth
        val el = PetElement.electric
        val d = PetElement.darkness
        val l = PetElement.light
        val b = PetElement.blood
        listOf(
            // 1.ª vuelta: los cuatro clásicos, nivel 0.
            f to 0, a to 0, w to 0, e to 0,
            // Nivel 1 de los clásicos y entra la electricidad.
            f to 1, a to 1, w to 1, e to 1, el to 0,
            // Nivel 2 y entra la oscuridad.
            f to 2, a to 2, w to 2, e to 2, el to 1, d to 0,
            // Nivel 3 y entra la luz.
            f to 3, a to 3, w to 3, e to 3, el to 2, d to 1, l to 0,
            // Todas +1 y entra la sangre.
            f to 4, a to 4, w to 4, e to 4, el to 3, d to 2, l to 1, b to 0,
            // Tramos intercalados hasta completar la cuadrícula.
            b to 1, b to 2, d to 3, l to 2, f to 5, a to 5,
            w to 5, e to 5, el to 4, b to 3, d to 4, l to 3,
            el to 5, b to 4, l to 4, f to 6, a to 6,
            w to 6, e to 6, d to 5, b to 5, l to 5, el to 6,
            d to 6, b to 6, l to 6,
        )
    }

    /** Las habilidades que enseña cada escenario, en orden (el escenario n es levels[n - 1]). */
    val levels: List<PetSkillEntity> = order.map { (element, column) ->
        val row = PetSkillsCatalog.combatGrid.first { it.first().element == element }
        requireNotNull(PetSkillsCatalog.skillAt(row, SkillRange.entries.first { it.slot == column })) { "$element $column" }
    }

    /** Escenarios intermedios entre un jefe y el siguiente. */
    const val STAGES_BETWEEN_BOSSES = 2

    /** El recorrido entero: el primer jefe y, antes de cada uno de los siguientes, sus dos intermedios. */
    val nodes: List<CampaignNode> = buildList {
        for (level in levels.indices) {
            if (level > 0) for (stage in 1..STAGES_BETWEEN_BOSSES) add(CampaignNode(size, level, isBoss = false, stage = stage))
            add(CampaignNode(size, level, isBoss = true))
        }
    }

    /**
     * El escenario (bioma) donde se lucha el jefe del escenario [level] y los intermedios de antes
     * de él, según el elemento de la habilidad que enseña: el agua en la costa, el aire en las
     * tierras altas, la tierra en el bosque, la oscuridad y la luz en la tundra, el fuego en el
     * bosque de coníferas y el resto (electricidad y sangre) en la montaña.
     */
    fun arenaBiome(level: Int): Biome = when (levels[level].element) {
        PetElement.water -> Biome.coast
        PetElement.air -> Biome.highlands
        PetElement.earth -> Biome.woodland
        PetElement.darkness, PetElement.light -> Biome.tundra
        PetElement.fire -> Biome.coniferForest
        else -> Biome.mountain
    }

    /**
     * La especie del jefe del escenario [level]: una de las que tienen su elemento como primario,
     * siempre la misma para cada escenario (se ve en el mapa antes de luchar).
     */
    fun bossSpecies(level: Int): PetSpecies {
        val candidates = PetSpecies.adults.filter { it.element == levels[level].element }
        return candidates[level % candidates.size]
    }
}
