package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.CampaignNode
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import kotlin.math.ceil
import kotlin.random.Random

/**
 * Modo de pruebas: la partida que **tendría supuestamente** quien acaba de llegar a un punto de la campaña
 * ([at]). Es un cálculo con estas suposiciones:
 * - **Mascotas**: las que ya se tienen (los huevos y los polluelos, crecidos) y, si faltan, otras hasta las que se
 *   suelen criar a esas alturas ([teamSize]): las cuatro iniciales y una del último elemento que ha entrado.
 * - **Combates**: cada punto superado cuesta [WINS_PER_NODE] victorias de media (se repite alguno para entrenar) y
 *   cada una da [XP_PER_WIN] de experiencia a una sola mascota: la de menos nivel de las que se tenían entonces. Los
 *   niveles salen de ahí con las reglas de siempre (PetProgression.gainXp), y con ellos los puntos de habilidad.
 * - **Habilidades**: cada jefe enseña la suya a una mascota que pueda aprenderla (la que menos sepa). Se equipan
 *   las de más nivel de cada hueco.
 * - **Mejoras**: todos los puntos de habilidad, gastados en las activas equipadas, respetando sus árboles.
 * - **Cartas y especies**: las cartas de cada jefe vencido y un paquete normal por cada [BOSSES_PER_PACK] jefes; las
 *   especies completas con ellas, compradas.
 * - **Biomas**: uno comprado por cada [BOSSES_PER_BIOME] jefes, en su orden, y los de sus mascotas (nunca el de pago).
 * - **Plumas**: además de las gastadas en las mejoras, [FEATHERS_PER_BOSS] sin gastar por cada jefe, de las que
 *   regalarían sus mascotas (FeatherRules.drop).
 * Solo está desbloqueado lo de esas alturas; con todo abierto se juega el otro modo de pruebas (GameMode.test).
 * Siempre sale lo mismo para el mismo punto. Lo que ya se tuviera de más, se conserva.
 */
object CampaignStart {
    /** Experiencia de una victoria: unos 25 golpes con la mascota bien cuidada. */
    const val XP_PER_WIN = 30
    const val WINS_PER_NODE = 1.5
    const val BOSSES_PER_PACK = 2
    const val BOSSES_PER_BIOME = 2
    const val FEATHERS_PER_BOSS = 1

    /** Oro que queda en el bolsillo por cada victoria, después de huevos, comida y especies. */
    const val GOLD_PER_WIN = 3

    /** Jefes vencidos desde los que se suele tener una mascota más (la primera, desde el principio). */
    private val TEAM_STEPS = listOf(0, 1, 3, 7, 15)

    /** Los puntos en los que se puede empezar: justo antes de cada jefe (y, al final, la campaña acabada). */
    val points: List<CampaignNode> = CampaignCatalog.nodes.filter { it.isBoss }

    /** Las mascotas que se suelen tener con [bosses] jefes vencidos. */
    fun teamSize(bosses: Int): Int = TEAM_STEPS.count { bosses >= it }.coerceAtMost(GameRules.MAX_PETS)

    /** La partida [saved] como si se acabara de llegar al punto [node] del recorrido; [nameOf], el nombre de cada especie. */
    fun at(saved: GameStateEntity, node: Int, now: Long, nameOf: (PetSpecies) -> String): GameStateEntity {
        val progress = node.coerceIn(0, CampaignCatalog.nodes.size)
        val beaten = CampaignCatalog.nodes.take(progress).filter { it.isBoss }.map { it.level }
        val random = Random(progress)

        // Cartas: las de los jefes vencidos y los paquetes ganados hasta aquí, en orden y siempre con los mismos
        // sorteos: en un punto posterior se tiene al menos lo del anterior.
        val packs = Random(0)
        var state = saved
        for ((i, level) in beaten.withIndex()) {
            val species = CampaignCatalog.bossSpecies(level)
            state = SpeciesCardRules.addCards(state, species, SpeciesCardRules.bossCards(species))
            if ((i + 1) % BOSSES_PER_PACK == 0) state = SpeciesCardRules.openPack(SpeciesCardRules.addPacks(state, CardPack.normal), CardPack.normal, packs)!!.first
        }
        val complete = SpeciesShopRules.shopSpecies.filter { SpeciesCardRules.isComplete(state, it) }
        val species = (state.purchasedSpecies + complete).distinct()

        val biomes = listOf(Biome.grassland) +
            Biome.entries.filter { it != Biome.grassland && !DiamondRules.isPremium(it) }.take(beaten.size / BOSSES_PER_BIOME)

        // Mascotas: las de antes, ya crecidas, y las que falten.
        val pets = grown(saved, random, SpeciesCardRules.starters + species, now).toMutableList()
        for (candidate in candidates(beaten.size)) {
            if (pets.size >= teamSize(beaten.size)) break
            if (pets.any { it.species == candidate }) continue
            val name = GameRules.defaultName(state.copy(pets = pets), nameOf(candidate))
            pets += PetEntity.newborn(name, candidate, now, id = "start-${candidate.name}", biome = candidate.biomes.firstOrNull { it in biomes } ?: candidate.biomes.first { it != DiamondRules.premiumBiome })
        }

        // La campaña, punto a punto: experiencia y habilidades.
        val skills = pets.map { it.progression }.toMutableList()
        var wins = 0.0
        for ((index, point) in CampaignCatalog.nodes.take(progress).withIndex()) {
            val bosses = CampaignCatalog.nodes.take(index).count { it.isBoss }
            // Las que se tenían al llegar a ese punto (las de antes de empezar, desde el principio).
            val fighters = pets.indices.take(maxOf(teamSize(bosses), minOf(saved.pets.size, pets.size)))
            wins += WINS_PER_NODE
            while (wins >= 1) {
                wins--
                val i = fighters.minWith(compareBy({ skills[it].level }, { skills[it].xp }))
                skills[i] = PetProgression.gainXp(skills[i], XP_PER_WIN)
            }
            if (point.isBoss) teach(point.level, skills, fighters)
        }
        val trained = pets.mapIndexed { i, pet ->
            pet.copy(progression = equipped(skills[i]), needs = fullNeeds(now), training = null)
        }.let { list ->
            // La habilidad 2 (los conos y demás) solo se lleva cuando alguna ha aprendido un cono.
            val open = GameRules.isManualSlotUnlocked(state.copy(gameMode = GameMode.normal, pets = list))
            list.map { pet ->
                val p = if (open) pet.progression else pet.progression.copy(manualSkillId = null)
                pet.copy(progression = upgraded(p, random))
            }
        }

        val drops = Random(1)
        repeat(beaten.size * FEATHERS_PER_BOSS) { i ->
            val giver = trained[i % trained.size]
            state = FeatherRules.add(state, FeatherRules.drop(giver.species, drops, giver.tier))
        }
        val active = trained.firstOrNull { it.id == saved.activeId } ?: trained.first()
        return state.copy(
            pets = trained,
            activeId = active.id,
            currentBiome = active.biome,
            gold = maxOf(saved.gold, (progress * WINS_PER_NODE * GOLD_PER_WIN).toInt()),
            diamonds = maxOf(saved.diamonds, DiamondRules.TEST_MODE_DIAMONDS),
            unlockedBiomes = (saved.unlockedBiomes + biomes + trained.map { it.biome }).distinct(),
            freeEggUsed = true,
            gameMode = GameMode.normal,
            campaignProgress = progress,
            purchasedSpecies = species,
            tutorialStage = TutorialRules.DONE,
        )
    }

    private fun fullNeeds(now: Long) = PetNeedsBalance.MAX_STAT.let { PetNeedsEntity(satiety = it, energy = it, happiness = it, hygiene = it, lastUpdatedAt = now) }

    /** Las especies con las que se completa el equipo, en orden: las iniciales y la común del último elemento que ha entrado. */
    private fun candidates(bosses: Int): List<PetSpecies> {
        val starters = SpeciesCardRules.starters.toList()
        val seen = CampaignCatalog.levels.take(bosses).mapNotNull { it.element }.distinct()
        val latest: PetElement? = seen.lastOrNull { element -> starters.none { it.element == element } }
        return starters + listOfNotNull(latest?.let { e -> CampaignCatalog.bossOrder.first { it.element == e } })
    }

    /**
     * Las mascotas de [saved] ya adultas: los huevos y los polluelos crecen a su especie (la decidida, o la que toque
     * entre [unlocked]); los de una pareja, no: siguen sus padres, que se irían al crecer ellos.
     */
    private fun grown(saved: GameStateEntity, random: Random, unlocked: Set<PetSpecies>, now: Long): List<PetEntity> =
        saved.pets.filter { !it.isBredChild }.map { pet ->
            val born = if (pet.isEgg) pet.copy(hatchesAt = null, needs = PetNeedsEntity.initial(now)) else pet
            if (born.species.isChick) GrowthRules.grow(born, random, unlocked) else born
        }

    /** La habilidad del jefe del escenario [level], para la de [fighters] que pueda aprenderla y menos sepa. */
    private fun teach(level: Int, skills: MutableList<PetProgressionEntity>, fighters: List<Int>) {
        val taught = CampaignCatalog.teaches(level)
        fun learnable(p: PetProgressionEntity) = taught.firstOrNull { PetSkillsCatalog.canEverUse(p, it) && !PetSkillsCatalog.knows(p, it) }
        val i = fighters.filter { learnable(skills[it]) != null }.minByOrNull { skills[it].learnedSkillIds.size } ?: return
        val p = skills[i]
        skills[i] = p.copy(learnedSkillIds = p.learnedSkillIds + learnable(p)!!.id)
    }

    /** [p] con la habilidad de más nivel que sabe en cada hueco (a igual nivel, la de su elemento primario). */
    private fun equipped(p: PetProgressionEntity): PetProgressionEntity {
        val known = PetSkillsCatalog.combatSkills.filter { PetSkillsCatalog.knows(p, it) }
        fun best(slot: Int): PetSkillEntity? = known.filter { PetSkillsCatalog.slotOf(it) == slot }
            .maxWithOrNull(compareBy({ it.range?.level ?: 0 }, { it.element == p.element }))
        return PetSkillsCatalog.withBasicEquipped(
            p.copy(
                passiveSkillId = best(PetSkillsCatalog.PASSIVE_SLOT)?.id,
                autoSkillId = best(PetSkillsCatalog.AUTO_SLOT)?.id,
                manualSkillId = best(PetSkillsCatalog.MANUAL_SLOT)?.id,
            ),
        )
    }

    /** [p] con todos sus puntos de habilidad gastados: más de la mitad en la automática y el resto en la manual. */
    private fun upgraded(p: PetProgressionEntity, random: Random): PetProgressionEntity {
        val actives = listOfNotNull(PetSkillsCatalog.autoSkillFor(p), PetSkillsCatalog.manualSkillFor(p)).filter(SkillUpgrades::learnableWithFeathers)
        var next = p
        fun spend(skill: PetSkillEntity, points: Int) {
            val before = next.upgrades[skill.id].orEmpty()
            val after = SkillUpgrades.randomPath(skill, points, random, from = before)
            next = next.copy(
                skillPoints = next.skillPoints - (after.size - before.size) * SkillUpgrades.UPGRADE_COST,
                upgrades = next.upgrades + (skill.id to after),
                learnedUpgrades = next.learnedUpgrades + (skill.id to (next.learnedUpgrades[skill.id].orEmpty() + after).distinct()),
            )
        }
        actives.firstOrNull()?.let { spend(it, if (actives.size > 1) ceil(p.skillPoints * 0.6).toInt() else p.skillPoints) }
        actives.drop(1).forEach { spend(it, next.skillPoints) }
        return next
    }
}
