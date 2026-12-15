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
 * Dentro de un elemento se aprenden **primero las pasivas y luego las activas**, de menos a más
 * nivel: P1, P2 y las activas 1 a 6 (el orden de SkillRange). Los elementos van en escalera: en
 * cada vuelta, cada elemento que ya ha entrado enseña la siguiente de las suyas. Empiezan los
 * cuatro clásicos (fuego, aire, agua y tierra); en la 2.ª vuelta entra la electricidad, en la 3.ª
 * la luz, en la 4.ª la oscuridad y en la 5.ª la sangre.
 */
object CampaignCatalog {
    /** En qué vuelta entra cada elemento (desde 0), en el orden en que se juegan dentro de una vuelta. */
    private val entryRound: List<Pair<PetElement, Int>> = listOf(
        PetElement.fire to 0, PetElement.air to 0, PetElement.water to 0, PetElement.earth to 0,
        PetElement.electric to 1, PetElement.light to 2, PetElement.darkness to 3, PetElement.blood to 4,
    )

    /** Las habilidades que enseña cada escenario, en orden (el escenario n es levels[n - 1]). */
    val levels: List<PetSkillEntity> = run {
        val steps = SkillRange.entries
        val rounds = steps.size + entryRound.maxOf { it.second }
        buildList {
            for (round in 0 until rounds) for ((element, entry) in entryRound) {
                val step = round - entry
                if (step !in steps.indices) continue
                val row = PetSkillsCatalog.combatGrid.first { it.first().element == element }
                add(requireNotNull(PetSkillsCatalog.skillAt(row, steps[step])) { "$element ${steps[step]}" })
            }
        }
    }

    /**
     * Las habilidades que puede aprender quien vence al jefe del escenario [level]. Los jefes de
     * **nivel 1** (los de la pasiva 1 y la activa 1 de cada elemento) llevan la pasiva 1 y la
     * básica de su elemento, y se puede aprender cualquiera de las dos; los demás, solo la suya.
     */
    fun teaches(level: Int): List<PetSkillEntity> {
        val skill = levels[level]
        if (skill.range?.level != 1) return listOf(skill)
        val row = PetSkillsCatalog.combatGrid.first { it.first().element == skill.element }
        return listOfNotNull(PetSkillsCatalog.skillAt(row, SkillRange.touch), PetSkillsCatalog.skillAt(row, SkillRange.basic))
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
