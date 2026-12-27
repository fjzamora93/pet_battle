package com.petbattle.features.combat.domain

import com.petbattle.shared_features.pet_skills.domain.CampaignNode
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Carta de la campaña Beta: después de cada oleada se elige una entre dos al azar (BetaCampaign.cardChoices). Vale para
 * todo el equipo y hasta el final del combate.
 */
enum class BetaCard(val label: String, val text: String, val maxCopies: Int = 1) {
    claws("Garras afiladas", "+15 % de daño.", maxCopies = 4),
    rhythm("Ritmo", "+15 % de velocidad de ataque.", maxCopies = 4),
    wings("Plumas veloces", "+20 % de velocidad de vuelo.", maxCopies = 2),
    hide("Piel dura", "+10 % de resistencia.", maxCopies = 3),
    bandage("Descanso", "Todo el equipo recupera el 35 % de su vida.", maxCopies = 99),
    thirst("Sed de sangre", "Cada acierto cura 1 de vida.", maxCopies = 2),
    loot("Botín", "+1 de oro por acierto.", maxCopies = 2),
    doubleEdge("Doble filo", "+35 % de daño, pero −15 % de resistencia."),
}

/**
 * La **campaña Beta**: el mismo recorrido que la campaña (CampaignCatalog.nodes, con su mismo progreso y sus premios),
 * con otras reglas de combate. La de siempre sigue igual (CampaignBoss).
 * - **Más oleadas y enemigos con menos vida** ([waves]): un intermedio tiene [STAGE_EXTRA_WAVES] más que en la campaña y
 *   un jefe viene detrás de unas cuantas ([BOSS_EXTRA_WAVES] más que el nivel de su habilidad). Los de las oleadas tienen
 *   la vida × [WAVE_HEALTH] (menos cuantas más oleadas: [WAVE_HEALTH_PER_WAVE]) y el jefe, × [BOSS_HEALTH]. Llevan sus mejoras puestas desde el principio, como en la
 *   campaña, y nunca lo que da una cría ni el nivel de especie.
 * - **Oro de combate**: cada acierto da [GOLD_PER_HIT]. Solo vale en ese combate, para comprar las mejoras que la mascota
 *   ya ha aprendido ([priceOf]), en cualquier momento: empieza sin ninguna.
 * - **Después de cada oleada**, una pausa: una carta entre dos ([cardChoices]) y cambiar de mascota (BetaRun).
 *
 * Los números salen de la simulación (BetaSimulation; docs/simulaciones/README.md).
 */
object BetaCampaign {
    const val STAGE_EXTRA_WAVES = 3
    const val BOSS_EXTRA_WAVES = 1
    const val WAVE_HEALTH = 0.42
    const val WAVE_HEALTH_PER_WAVE = 0.03
    const val BOSS_HEALTH = 0.5

    /** Vida de los de las oleadas del escenario [level], respecto a la campaña: cuantas más oleadas trae, menos cada uno. */
    private fun waveHealth(level: Int): Double = WAVE_HEALTH - WAVE_HEALTH_PER_WAVE * (CampaignBoss.waveCount(level) - 1)

    /** Oro de combate de cada acierto. */
    const val GOLD_PER_HIT = 1

    /** Lo que cuesta cada mejora según su rango en el árbol (el centro, el 0). */
    private val PRICES = listOf(4, 6, 8, 10)

    /** Cartas entre las que se elige después de cada oleada. */
    const val CARD_CHOICES = 2

    /** Experiencia de cada acierto, respecto a la de los demás combates: en un combate más largo se acierta más. */
    const val XP_FACTOR = 0.8

    fun priceOf(skill: PetSkillEntity, upgrade: SkillUpgrade): Int = PRICES[SkillUpgrades.rankOf(skill, upgrade).coerceIn(PRICES.indices)]

    /** La experiencia de [hits] aciertos del equipo. */
    fun xpFor(hits: Int): Int = (hits * PetProgression.XP_PER_DUEL_HIT * XP_FACTOR).roundToInt()

    /** [CARD_CHOICES] cartas distintas al azar de las que aún se pueden coger con [owned]. */
    fun cardChoices(owned: List<BetaCard>, random: Random): List<BetaCard> =
        BetaCard.entries.filter { c -> owned.count { it == c } < c.maxCopies }.shuffled(random).take(CARD_CHOICES)

    /** Cuántas oleadas tiene el punto [node], con la del jefe. */
    fun waveCount(node: CampaignNode): Int =
        CampaignBoss.waveCount(node.level) + if (node.isBoss) BOSS_EXTRA_WAVES + 1 else STAGE_EXTRA_WAVES

    /**
     * Las oleadas del punto [node] contra el jugador con [pets]: las de la campaña (CampaignBoss.stageWaves), más y con
     * menos vida; en un jefe, él solo en la última. [playerHealth] es la vida de tu mascota con más.
     */
    fun waves(
        node: CampaignNode,
        pets: List<PetEntity>,
        playerHealth: Double,
        nameOf: (PetSpecies) -> String,
        random: Random = Random.Default,
    ): List<List<DuelFighter>> {
        val count = waveCount(node) - if (node.isBoss) 1 else 0
        val small = CampaignBoss.stageWaves(node.level, pets, playerHealth, nameOf, random, count)
            .map { wave -> wave.map { it.copy(health = it.health * waveHealth(node.level)) } }
        if (!node.isBoss) return small
        val boss = CampaignBoss.boss(node.level, pets, nameOf, random)
        return small + listOf(listOf(boss.copy(health = boss.health * BOSS_HEALTH)))
    }
}
