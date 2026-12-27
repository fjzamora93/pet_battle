package com.petbattle.features.combat.presentation.game

import com.petbattle.features.combat.domain.BetaCampaign
import com.petbattle.features.combat.domain.BetaCard
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import kotlin.random.Random

/**
 * Lo que se lleva en un combate de la **campaña Beta** (BetaCampaign): el oro de combate, las mejoras compradas de cada
 * mascota y las cartas; y la pausa que hay después de cada oleada ([phase]). Lo usa DuelGame.
 *
 * [team] son las mascotas del equipo, con las mejoras que ya han aprendido: son las que se pueden comprar.
 */
class BetaRun(private val team: List<DuelFighter>, private val random: Random = Random.Default) {
    enum class Phase { Fighting, Pause }

    var phase = Phase.Fighting
        private set

    /** Oro de combate que queda por gastar. */
    var gold = 0
        private set

    /** Cartas cogidas (con repeticiones). */
    val cards = mutableListOf<BetaCard>()

    /** Cartas para elegir en esta pausa (vacía: ya elegida). */
    var cardChoices: List<BetaCard> = emptyList()
        internal set

    /** El jugador pide la siguiente oleada. */
    var wantsNext = false
        private set

    private val bought = HashMap<String, Map<String, List<SkillUpgrade>>>()

    private fun count(card: BetaCard): Int = cards.count { it == card }

    // Lo que dan las cartas a todo el equipo.
    val damage: Double get() = 1 + CLAWS * count(BetaCard.claws) + (if (BetaCard.doubleEdge in cards) EDGE_DAMAGE else 0.0)
    val attackRate: Double get() = 1 + RHYTHM * count(BetaCard.rhythm)
    val flight: Double get() = 1 + WINGS * count(BetaCard.wings)
    val resistance: Double get() = HIDE * count(BetaCard.hide) - (if (BetaCard.doubleEdge in cards) EDGE_RESISTANCE else 0.0)
    val healPerHit: Double get() = THIRST * count(BetaCard.thirst)

    /** Las mejoras que la mascota [petId] lleva compradas, por habilidad. */
    fun boughtBy(petId: String?): Map<String, List<SkillUpgrade>> = bought[petId].orEmpty()

    /** Las mejoras de [skill] que [petId] ha aprendido (compradas o no), en el orden del árbol. */
    fun unlockedBy(petId: String?, skill: PetSkillEntity): List<SkillUpgrade> {
        val learned = team.firstOrNull { it.petId == petId }?.upgrades?.get(skill.id).orEmpty()
        return SkillUpgrades.optionsFor(skill).filter { it in learned }
    }

    /** Si a [petId] ya le toca comprar [upgrade] de [skill]: aprendida, sin comprar y con la anterior de su rama comprada. */
    fun isNext(petId: String?, skill: PetSkillEntity, upgrade: SkillUpgrade): Boolean =
        upgrade in unlockedBy(petId, skill) && SkillUpgrades.canUnlock(skill, boughtBy(petId)[skill.id].orEmpty(), upgrade)

    /** Si se puede comprar ya, en la pausa o luchando: le toca ([isNext]) y alcanza el oro. */
    fun canBuy(petId: String?, skill: PetSkillEntity, upgrade: SkillUpgrade): Boolean =
        isNext(petId, skill, upgrade) && gold >= BetaCampaign.priceOf(skill, upgrade)

    /** Compra la mejora; devuelve si se ha podido (DuelGame.buyUpgrade la pone en la mascota). */
    internal fun buy(petId: String, skill: PetSkillEntity, upgrade: SkillUpgrade): Boolean {
        if (!canBuy(petId, skill, upgrade)) return false
        gold -= BetaCampaign.priceOf(skill, upgrade)
        val mine = boughtBy(petId)
        bought[petId] = mine + (skill.id to mine[skill.id].orEmpty() + upgrade)
        return true
    }

    /** Un acierto del equipo: su oro. */
    internal fun hit() {
        gold += BetaCampaign.GOLD_PER_HIT + LOOT * count(BetaCard.loot)
    }

    /** Oleada superada: a la pausa, con dos cartas para elegir. */
    internal fun pause() {
        phase = Phase.Pause
        cardChoices = BetaCampaign.cardChoices(cards, random)
    }

    /** Coge [card] de las que se ofrecen; devuelve si se ha podido (DuelGame.pickCard la aplica). */
    internal fun pick(card: BetaCard): Boolean {
        if (phase != Phase.Pause || card !in cardChoices) return false
        cards += card
        cardChoices = emptyList()
        return true
    }

    /** El jugador pide la siguiente oleada (en la pausa, después de elegir la carta). */
    fun next() {
        if (phase == Phase.Pause && cardChoices.isEmpty()) wantsNext = true
    }

    internal fun resume() {
        wantsNext = false
        phase = Phase.Fighting
    }

    companion object {
        /** Lo que da cada copia de cada carta (BetaCard.text lo cuenta). */
        const val CLAWS = 0.15
        const val RHYTHM = 0.15
        const val WINGS = 0.20
        const val HIDE = 0.10
        const val BANDAGE = 0.35
        const val THIRST = 1.0
        const val LOOT = 1
        const val EDGE_DAMAGE = 0.35
        const val EDGE_RESISTANCE = 0.15
    }
}
