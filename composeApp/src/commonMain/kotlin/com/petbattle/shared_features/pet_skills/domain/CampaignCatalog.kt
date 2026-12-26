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
 * intermedios** ([nodes]; antes de los primeros, solo uno: [stagesBefore]). Se juegan en orden: cada punto del recorrido se desbloquea al superar
 * el anterior, y los ya superados se pueden repetir. Ver docs/reglas-de-combate.md, "Campaña".
 *
 * Dentro de un elemento se aprenden en este orden ([steps]): la **básica y la pasiva 1** (el mismo
 * escenario, se aprende una de las dos), la **activa 2**, la **pasiva 2** y las activas 3 a 6. Así
 * cada jefe de pasiva 2 ya tiene una activa de nivel 2 de su elemento. Los elementos van en escalera: en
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

    /**
     * El orden en que enseña sus habilidades cada elemento. El primer paso (la pasiva 1) enseña
     * también la básica (ver [teaches]), así que la básica no tiene escenario propio.
     */
    private val steps: List<SkillRange> = listOf(
        SkillRange.touch, SkillRange.short, SkillRange.defensive, SkillRange.long,
        SkillRange.cone, SkillRange.area, SkillRange.special,
    )

    /** Las habilidades que enseña cada escenario, en orden (el escenario n es levels[n - 1]). */
    val levels: List<PetSkillEntity> = run {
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
     * **nivel 1** (el primero de cada elemento) llevan la pasiva 1 y la básica de su elemento, y se
     * puede aprender cualquiera de las dos; los demás, solo la suya.
     */
    fun teaches(level: Int): List<PetSkillEntity> {
        val skill = levels[level]
        if (skill.range?.level != 1) return listOf(skill)
        val row = PetSkillsCatalog.combatGrid.first { it.first().element == skill.element }
        return listOfNotNull(PetSkillsCatalog.skillAt(row, SkillRange.touch), PetSkillsCatalog.skillAt(row, SkillRange.basic))
    }

    /** Escenarios intermedios entre un jefe y el siguiente. */
    const val STAGES_BETWEEN_BOSSES = 2

    /** Los tres primeros jefes (los dos del tutorial y el siguiente) van más seguidos: el 2.º y el 3.º, con un solo intermedio delante. */
    private const val EASY_BOSSES = 3

    /** Cuántos escenarios intermedios hay antes del jefe del escenario [level] (el primero no tiene). */
    fun stagesBefore(level: Int): Int = when {
        level == 0 -> 0
        level < EASY_BOSSES -> 1
        else -> STAGES_BETWEEN_BOSSES
    }

    /** Si los intermedios de antes del jefe del escenario [level] son de un solo rival (los de los primeros jefes). */
    fun isEasyStage(level: Int): Boolean = level < EASY_BOSSES

    /**
     * El progreso [old] (puntos superados) del recorrido de antes, con dos intermedios también antes del
     * 2.º y del 3.er jefe, en el de ahora: esos segundos intermedios ya no cuentan.
     */
    fun fromOldProgress(old: Int): Int = old - (if (old >= 3) 1 else 0) - (if (old >= 6) 1 else 0)

    /** El recorrido entero: el primer jefe y, antes de cada uno de los siguientes, sus intermedios ([stagesBefore]). */
    val nodes: List<CampaignNode> = buildList {
        for (level in levels.indices) {
            for (stage in 1..stagesBefore(level)) add(CampaignNode(size, level, isBoss = false, stage = stage))
            add(CampaignNode(size, level, isBoss = true))
        }
    }

    /**
     * El escenario (bioma) donde se lucha el jefe del escenario [level] y los intermedios de antes
     * de él, según el elemento de la habilidad que enseña: el aire y la electricidad en la
     * alta montaña, el agua y la sangre en el humedal, la tierra y la oscuridad en el bosque
     * atlántico, el fuego en la pradera y la luz en la costa.
     */
    fun arenaBiome(level: Int): Biome = when (levels[level].element) {
        PetElement.air, PetElement.electric -> Biome.highlands
        PetElement.water, PetElement.blood -> Biome.wetland
        PetElement.earth, PetElement.darkness -> Biome.woodland
        PetElement.fire -> Biome.grassland
        PetElement.light, null -> Biome.coast
    }

    /**
     * Las especies adultas de la más común a la más rara: dentro de cada elemento, los jefes
     * empiezan por las comunes y dejan las raras (martín pescador, flamenco, abejaruco...) para los
     * escenarios avanzados. Sigue la rareza de cada especie (PetSpecies.rarity).
     */
    val bossOrder: List<PetSpecies> = listOf(
        // Fuego
        PetSpecies.robin, PetSpecies.greatTit, PetSpecies.blackRedstart, PetSpecies.goldfinch, PetSpecies.kestrel, PetSpecies.wallcreeper, PetSpecies.waxbill,
        // Aire
        PetSpecies.houseMartin, PetSpecies.skylark, PetSpecies.chiffchaff, PetSpecies.peregrineFalcon, PetSpecies.beeEater,
        // Electricidad
        PetSpecies.blueTit, PetSpecies.swift, PetSpecies.swallow, PetSpecies.goldenOriole, PetSpecies.blueJay, PetSpecies.woodpecker,
        // Agua
        PetSpecies.blackHeadedGull, PetSpecies.coot, PetSpecies.curlew,
        PetSpecies.kingfisher, PetSpecies.flamingo,
        // Tierra
        PetSpecies.sparrow, PetSpecies.redLeggedPartridge, PetSpecies.magpie, PetSpecies.crestedTit, PetSpecies.greatBustard, PetSpecies.nuthatch, PetSpecies.hoopoe,
        // Luz
        PetSpecies.whiteDove, PetSpecies.wagtail, PetSpecies.longTailedTit, PetSpecies.cattleEgret, PetSpecies.whiteStork,
        // Oscuridad
        PetSpecies.blackbird, PetSpecies.blackcap, PetSpecies.warbler, PetSpecies.littleOwl, PetSpecies.tawnyOwl, PetSpecies.nightjar,
        // Sangre
        PetSpecies.crow, PetSpecies.bullfinch, PetSpecies.shrike, PetSpecies.beardedVulture, PetSpecies.redKite,
    )

    /**
     * La especie del jefe del escenario [level], siempre la misma (se ve en el mapa antes de
     * luchar): una de las que tienen su elemento como primario. Los escenarios del elemento se
     * reparten en tramos seguidos entre sus especies, en el orden de [bossOrder]: con 3 especies
     * y 7 escenarios, la común sale en los 3 primeros, la siguiente en 2 y la rara en los 2
     * últimos. Así cada especie sale al menos una vez y se repiten lo menos posible.
     */
    fun bossSpecies(level: Int): PetSpecies {
        val element = levels[level].element
        val candidates = PetSpecies.adults.filter { it.element == element }
            .sortedBy { bossOrder.indexOf(it).let { i -> if (i < 0) Int.MAX_VALUE else i } }
        val ofElement = levels.indices.filter { levels[it].element == element }
        val step = ofElement.indexOf(level)
        return candidates[step * candidates.size / ofElement.size]
    }
}
