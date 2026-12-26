package com.petbattle.shared_features

import com.petbattle.shared_features.diamonds.domain.DiamondRules

import com.petbattle.shared_features.pet_status.domain.TrainingRules

import com.petbattle.shared_features.pet_skills.domain.secondaryElements
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.domain.CampaignBoss
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.core.time.DayCycle
import com.petbattle.shared_features.pet_combat.domain.PetCombatBalance
import com.petbattle.shared_features.pet_combat.domain.PetCombatStatsRules
import com.petbattle.core.time.DayPhase
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.domain.FoodBalance
import com.petbattle.shared_features.pet_status.domain.FeedResult
import com.petbattle.shared_features.pet_status.domain.BreedingRules
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.LifeEvent
import com.petbattle.shared_features.pet_status.domain.PetCare
import com.petbattle.shared_features.pet_status.domain.XpAward
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_status.domain.PetDerivedNeeds
import com.petbattle.shared_features.pet_status.domain.PetNeedsBalance
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.PetNeedsRules
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.entities.ShotSpecial
import com.petbattle.shared_features.pet_skills.domain.entities.ConeSpecial
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillStatus
import com.petbattle.shared_features.pet_skills.domain.FeatherRefusal
import com.petbattle.shared_features.pet_skills.domain.learnedFor
import com.petbattle.shared_features.pet_skills.domain.learnedOf
import com.petbattle.shared_features.pet_skills.domain.withLearned
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.domain.entities.BurnEffect
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.pet_status.domain.PetNameError
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.UpgradeMigration
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.UpgradeKind
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherResult
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.FeatherStack
import com.petbattle.features.decoy.domain.DecoyRewards
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.DecoyProfile
import com.petbattle.features.decoy.domain.DecoyReaction
import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings
import com.petbattle.shared_features.pet_status.domain.GiftRules
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameStateAndSkillsTest {
    private val now = 1_767_268_800_000L
    /** Partida nueva con oro de sobra y el bosque comprado, situada en el bosque atlántico. */
    /** Una partida nueva (en la pradera, el único bioma jugable de momento) con oro de sobra. */
    private val inGrassland = GameStateEntity.newGame.copy(gold = 1_000)
    private fun hatch(r: GameStateEntity, n: String) = GameRules.hatch(r, n, now)

    /**
     * Le da la mejora ya aprendida (como si se la hubiera enseñado una pluma) y le asigna el punto
     * (GameRules.upgradeSkill). Si no se puede asignar, devuelve [state] tal cual.
     */
    private fun upgradeNow(state: GameStateEntity, petId: String, skillId: String, upgrade: SkillUpgrade): GameStateEntity {
        val pet = state.byId(petId) ?: return state
        val p = pet.progression
        val learned = p.learnedFor(state.gameMode)
        val taught = state.replace(pet.copy(progression = p.withLearned(state.gameMode, learned + (skillId to (learned[skillId].orEmpty() + upgrade).distinct()))))
        val assigned = GameRules.upgradeSkill(taught, petId, skillId, upgrade)
        return if (assigned == taught) state else assigned
    }

    /** Añade directamente un adulto de [s] (en el primer bioma de su especie) y lo activa. */
    private fun withAdult(r: GameStateEntity, s: PetSpecies, n: String): GameStateEntity {
        val pet = PetEntity.newborn(n, s, now, id = "$n-id")
        return r.copy(pets = r.pets + pet, activeId = pet.id, currentBiome = pet.biome)
    }

    /** Da de comer [food] [times] veces a la mascota activa (con hambre siempre). */
    private fun feed(r: GameStateEntity, food: Food, times: Int, random: Random = Random(1)): Pair<GameStateEntity, FeedResult?> {
        var gameState = r
        var result: FeedResult? = null
        repeat(times) {
            gameState = GameRules.updateActiveNeeds(gameState) { it.copy(satiety = 0.0) }
            val (next, res) = GameRules.feedActive(gameState, food, random)
            gameState = next
            result = res
        }
        return gameState to result
    }

    @Test fun awakePetsGoForGroundFoodTheyLikeEvenWhenFull() {
        val dove = withAdult(inGrassland, PetSpecies.whiteDove, "Paloma").active!!
        val liked = dove.diet.first()
        val disliked = Food.entries.first { it !in dove.diet }
        val hungry = dove.copy(needs = dove.needs.copy(satiety = 0.0))
        assertTrue(GameRules.wantsGroundFood(hungry, liked))
        assertFalse(GameRules.wantsGroundFood(hungry, disliked))
        assertFalse(GameRules.wantsGroundFood(hungry.copy(needs = hungry.needs.copy(isSleeping = true)), liked))
        // Sin hambre también va.
        val full = dove.copy(needs = dove.needs.copy(satiety = 100.0))
        assertTrue(GameRules.wantsGroundFood(full, liked))
        assertFalse(GameRules.wantsGroundFood(full, disliked))
        // Los polluelos comen de todo.
        val chick = hatch(inGrassland, "Pio").active!!
        val hungryChick = chick.copy(needs = chick.needs.copy(satiety = 0.0))
        assertTrue(Food.entries.all { GameRules.wantsGroundFood(hungryChick, it) })
    }

    @Test fun feedPetFeedsThatPetNotTheActiveOne() {
        val first = withAdult(inGrassland, PetSpecies.whiteDove, "Una")
        val both = withAdult(first, PetSpecies.whiteDove, "Otra")
        val hungry = GameRules.updateNeeds(both, "Una-id") { it.copy(satiety = 0.0) }
        val (next, result) = GameRules.feedPet(hungry, "Una-id", PetSpecies.whiteDove.diet.first(), Random(1))
        assertEquals(FeedResult.eaten, result)
        assertTrue(next.byId("Una-id")!!.needs.satiety > 0.0)
        assertEquals(hungry.byId("Otra-id"), next.byId("Otra-id"))
    }

    @Test fun combatSkillGridIsOneRowPerElementWithItsPassivesAndItsActives() {
        val grid = PetSkillsCatalog.combatGrid
        // Una fila por elemento, en el orden en que se aprenden en la campaña.
        assertEquals(
            listOf(
                PetElement.fire, PetElement.air, PetElement.water, PetElement.earth,
                PetElement.electric, PetElement.light, PetElement.darkness, PetElement.blood,
            ),
            grid.map { it.first().element },
        )
        for (row in grid) {
            // Todas las columnas, en el orden de SkillRange (primero las pasivas, luego las activas) y sin repetir.
            assertEquals(SkillRange.entries.toList(), row.map { it.range!! })
            assertTrue(row.all { it.element == row.first().element })
            // La primera es la pasiva al chocar de su elemento; la activa de nivel 1, la básica. La
            // especial siempre tiene lógica propia; la pasiva al chocar, la básica y las de corto y
            // largo alcance, solo de disparo; los conos, la suya de cono.
            assertEquals(PetSkillsCatalog.touchByElement.getValue(row.first().element!!), row.first())
            assertEquals(SkillRange.touch, row.first().range)
            assertEquals(PetSkillsCatalog.byElement.getValue(row.first().element!!).first(), PetSkillsCatalog.skillAt(row, SkillRange.basic))
            assertEquals(SkillRange.special, row.last().range)
            assertTrue(row.last().special != null)
            val plain = listOf(SkillRange.touch, SkillRange.basic, SkillRange.short, SkillRange.long)
            assertTrue(row.filter { it.range in plain }.all { it.special == null || it.special is ShotSpecial })
            assertTrue(PetSkillsCatalog.skillAt(row, SkillRange.cone)!!.special is ConeSpecial)
            // Las pasivas solo van en el hueco pasivo.
            assertTrue(row.all { PetSkillsCatalog.isPassive(it) == (PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.PASSIVE_SLOT) })
        }
        // Las pasivas, P1 y P2; las activas, 1 a 6.
        assertEquals(listOf("P1", "P2", "1", "2", "3", "4", "5", "6"), SkillRange.entries.map { it.code })
        // Cada especial es distinta.
        assertEquals(grid.size, grid.map { it.last().special!!::class }.toSet().size)
        assertEquals(64, PetSkillsCatalog.combatSkills.map { it.id }.toSet().size)
        // Todo elemento tiene su ataque básico.
        assertTrue(PetElement.entries.all { PetSkillsCatalog.byElement[it]?.isNotEmpty() == true })
    }

    @Test fun oldSavesGiveCrowsAndDovesTheirNewElementAndUnequipSkillsOfTheOldOne() {
        val stone = PetSkillsCatalog.stone
        val zephyr = PetSkillsCatalog.zephyr
        val crow = PetEntity.newborn("Cuervo", PetSpecies.crow, now, id = "c").let {
            it.copy(progression = it.progression.copy(element = PetElement.earth, equippedSkillId = stone.id))
        }
        val dove = PetEntity.newborn("Paloma", PetSpecies.whiteDove, now, id = "d").let {
            it.copy(progression = it.progression.copy(element = PetElement.air, equippedSkillId = zephyr.id, autoSkillId = null))
        }
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "m").let {
            it.copy(progression = it.progression.copy(equippedSkillId = stone.id, autoSkillId = null))
        }
        val migrated = GameRules.migrate(inGrassland.copy(pets = listOf(crow, dove, magpie)))
        assertEquals(PetElement.blood, migrated.byId("c")!!.progression.element)
        // Y sus tipos secundarios (el cuervo, oscuridad).
        assertEquals(listOf(PetElement.darkness), migrated.byId("c")!!.progression.secondaryElements)
        assertEquals(PetElement.light, migrated.byId("d")!!.progression.element)
        // La urraca sigue de tierra y con su habilidad.
        assertEquals(PetElement.earth, migrated.byId("m")!!.progression.element)
        assertEquals(stone.id, migrated.byId("m")!!.progression.autoSkillId)
    }

    @Test fun petsOnlyEquipSkillsOfTheirElementAndAttackWithThem() {
        val r = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val pet = r.active!!
        val element = pet.progression.element
        val own = PetSkillsCatalog.combatSkills.first { it.element == element && it.range == SkillRange.long }
        val other = PetSkillsCatalog.combatSkills.first { it.element != element && !PetSkillsCatalog.isPassive(it) }
        // Sin equipar: ataca con la básica de su elemento.
        assertEquals(PetSkillsCatalog.byElement.getValue(element).first(), PetSkillsCatalog.autoSkillFor(pet.progression))
        val equipped = GameRules.equipSkill(r, pet.id, own.id)
        assertEquals(own.id, equipped.byId(pet.id)!!.progression.autoSkillId)
        assertEquals(own, PetSkillsCatalog.autoSkillFor(equipped.byId(pet.id)!!.progression))
        // La misma dos veces, no.
        assertEquals(equipped, GameRules.equipSkill(equipped, pet.id, own.id))
        // Sin modo elegido (o en el de pruebas), cualquier mascota equipa cualquier habilidad.
        val any = GameRules.equipSkill(equipped, pet.id, other.id)
        assertTrue(other in PetSkillsCatalog.equippedFor(any.byId(pet.id)!!.progression))
    }

    @Test fun inANormalGamePetsOnlyUseWhatTheyKnowAndTrainingGivesPointsButTeachesNothing() {
        val r = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val pet = r.active!!
        val p = pet.progression
        // Tipos: fuego (primario) y aire (secundario).
        assertEquals(listOf(PetElement.fire, PetElement.air), PetSkillsCatalog.typesOf(p))
        // Solo conoce la básica de su tipo primario.
        assertTrue(PetSkillsCatalog.knows(p, PetSkillsCatalog.fireBurn))
        assertTrue(!PetSkillsCatalog.knows(p, PetSkillsCatalog.fireTongues))
        assertEquals(r, GameRules.equipSkill(r, pet.id, PetSkillsCatalog.fireTongues.id), "no equipa lo que no conoce")
        // Descuidada (todo a 50): solo el oro de siempre.
        val tired = GameRules.updateActiveNeeds(r) { it.copy(satiety = 50.0, energy = 50.0, happiness = 50.0, hygiene = 50.0) }
        val lost = GameRules.trainingOutcome(tired, listOf(pet.id), won = false)
        assertEquals(tired.gold + GameRules.DUEL_LOSS_GOLD, lost.gold)
        // Ganado: oro, sin puntos de habilidad (se ganan al subir de nivel) y sin aprender nada.
        val won = GameRules.trainingOutcome(tired, listOf(pet.id), won = true)
        assertEquals(tired.gold + GameRules.DUEL_WIN_GOLD, won.gold)
        assertEquals(0, won.byId(pet.id)!!.progression.skillPoints)
        assertEquals(p.learnedSkillIds, won.byId(pet.id)!!.progression.learnedSkillIds)
    }

    @Test fun theCampaignHasOneScenarioPerSkillInOrderWithinEachElement() {
        val levels = CampaignCatalog.levels
        // Una por habilidad, sin repetir, salvo las básicas (las enseña el escenario de la pasiva 1).
        assertEquals(PetSkillsCatalog.combatSkills.filter { it.range != SkillRange.basic }.toSet(), levels.toSet())
        assertTrue(CampaignCatalog.levels.indices.flatMap { CampaignCatalog.teaches(it) }.toSet() == PetSkillsCatalog.combatSkills.toSet())
        assertEquals(levels.size, levels.toSet().size)
        // Empieza por los cuatro clásicos, con su pasiva de nivel 1.
        assertEquals(listOf(PetElement.fire, PetElement.air, PetElement.water, PetElement.earth), levels.take(4).map { it.element })
        assertTrue(levels.take(4).all { it.range == SkillRange.touch })
        // Dentro de cada elemento: pasiva 1 (con la básica), activa 2, pasiva 2 y activas 3 a 6.
        val order = listOf(SkillRange.touch, SkillRange.short, SkillRange.defensive, SkillRange.long, SkillRange.cone, SkillRange.area, SkillRange.special)
        for (element in PetElement.entries) {
            val columns = levels.filter { it.element == element }.map { it.range!! }
            assertEquals(order, columns, element.name)
        }
        // Todo escenario tiene algún jefe posible (una especie con ese elemento como primario).
        assertTrue(levels.all { CampaignBoss.bossSpecies(it).isNotEmpty() })
    }

    @Test fun winningAScenarioUnlocksTheNextAndTeachesItsSkillToOnePetThatFought() {
        // Un cernícalo (fuego/aire) y una golondrina (electricidad/aire) en la partida normal.
        var r = GameRules.setGameMode(withAdult(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), PetSpecies.swallow, "Ala"), GameMode.normal)
        val kestrel = "Fuego-id"
        val swallow = "Ala-id"
        // El recorrido: el primer jefe; antes del 2.º y del 3.º, un intermedio, y antes de cada uno de los demás, dos.
        val nodes = CampaignCatalog.nodes
        assertEquals(CampaignCatalog.levels.size * 3 - 4, nodes.size)
        assertTrue(nodes[0].isBoss)
        assertEquals(listOf(false, true, false, true, false, false, true), nodes.subList(1, 8).map { it.isBoss })
        assertTrue(GameRules.campaignUnlocked(r, 0))
        assertFalse(GameRules.campaignUnlocked(r, 1), "solo el primero al empezar")
        // Perder: solo oro, nada se desbloquea.
        val (lost, nobody) = GameRules.campaignOutcome(r, 0, won = false, fought = listOf(kestrel), winnerId = kestrel)
        assertNull(nobody)
        assertEquals(0, lost.campaignProgress)
        // Jefe 1 (Brasas, nivel 1 del fuego: enseña Brasas o Bola de fuego). La golondrina no es de fuego;
        // el cernícalo nace sabiendo solo Bola de fuego (sin pasiva): aprende la que le falta, Brasas.
        assertFalse(PetSkillsCatalog.knows(r.byId(kestrel)!!.progression, PetSkillsCatalog.fireEmbers), "las pasivas no vienen de base")
        val (first, embers) = GameRules.campaignOutcome(r, 0, won = true, fought = listOf(kestrel, swallow), winnerId = swallow, random = Random(1))
        assertEquals(kestrel, embers!!.pet.id)
        assertEquals(PetSkillsCatalog.fireEmbers, embers.skill)
        assertTrue(PetSkillsCatalog.knows(first.byId(kestrel)!!.progression, PetSkillsCatalog.fireEmbers))
        assertEquals(1, first.campaignProgress)
        // Repetirlo: el cernícalo ya sabe las dos y la golondrina ninguna puede: nadie aprende nada.
        assertNull(GameRules.campaignOutcome(first, 0, won = true, fought = listOf(kestrel, swallow), winnerId = kestrel).second)
        // El intermedio: nada que aprender (ni puntos de habilidad: se ganan al subir de nivel).
        r = first
        for (node in 1..1) {
            val (next, learner) = GameRules.campaignOutcome(r, node, won = true, fought = listOf(swallow), winnerId = swallow)
            assertNull(learner)
            assertEquals(node + 1, next.campaignProgress)
            r = next
        }
        assertEquals(0, r.byId(swallow)!!.progression.skillPoints)
        // Jefe 2 (Viento a favor, nivel 1 del aire: Viento a favor o Ráfaga). Las dos podrían (el aire es
        // secundario de ambas y no saben ninguna); aprende solo una, la ganadora, una de las dos al azar.
        val air = listOf(PetSkillsCatalog.airTailwind, PetSkillsCatalog.airGust)
        val (second, learner) = GameRules.campaignOutcome(r, 2, won = true, fought = listOf(kestrel, swallow), winnerId = swallow, random = Random(1))
        assertEquals(swallow, learner!!.pet.id)
        assertTrue(learner.skill in air)
        assertTrue(air.none { PetSkillsCatalog.knows(second.byId(kestrel)!!.progression, it) })
        // Repetirlo: la golondrina aprende la que le falta.
        val (third, rest) = GameRules.campaignOutcome(second, 2, won = true, fought = listOf(swallow, kestrel), winnerId = swallow)
        assertEquals(swallow, rest!!.pet.id)
        assertEquals((air - learner.skill).single(), rest.skill)
        // Y otra vez: la golondrina ya sabe las dos, así que aprende el cernícalo.
        val (again, other) = GameRules.campaignOutcome(third, 2, won = true, fought = listOf(swallow, kestrel), winnerId = swallow)
        assertEquals(kestrel, other!!.pet.id)
        assertEquals(3, again.campaignProgress, "repetir no hace retroceder")
        // Solo las que han luchado: si el cernícalo no salió, no la aprende.
        val (_, onlyFought) = GameRules.campaignOutcome(r, 2, won = true, fought = listOf(swallow), winnerId = swallow)
        assertEquals(swallow, onlyFought!!.pet.id)
        // Los demás jefes enseñan solo la suya (el 5.º, Lenguas de fuego).
        assertEquals(listOf(PetSkillsCatalog.fireTongues), CampaignCatalog.teaches(4))
        // El jefe de cada escenario es siempre el mismo y de su elemento como primario.
        for (level in CampaignCatalog.levels.indices) {
            assertEquals(CampaignCatalog.levels[level].element, CampaignCatalog.bossSpecies(level).element)
        }
    }

    @Test fun campaignBossesGoFromCommonToRareAndAllSpeciesAppear() {
        // El orden de rareza incluye a todas las adultas, una vez.
        assertEquals(PetSpecies.adults.toSet(), CampaignCatalog.bossOrder.toSet())
        assertEquals(CampaignCatalog.bossOrder.size, CampaignCatalog.bossOrder.distinct().size)
        // Todas salen de jefe alguna vez.
        val bosses = CampaignCatalog.levels.indices.map { CampaignCatalog.bossSpecies(it) }
        assertEquals(PetSpecies.adults.toSet(), bosses.toSet())
        // El primer jefe de cada elemento es su especie más común (el gorrión, el mirlo...) y las
        // raras salen al final (el flamenco, el último de agua).
        val firstOf = CampaignCatalog.levels.indices.groupBy { CampaignCatalog.levels[it].element }
        assertEquals(PetSpecies.sparrow, CampaignCatalog.bossSpecies(firstOf.getValue(PetElement.earth).first()))
        assertEquals(PetSpecies.blackbird, CampaignCatalog.bossSpecies(firstOf.getValue(PetElement.darkness).first()))
        assertEquals(PetSpecies.flamingo, CampaignCatalog.bossSpecies(firstOf.getValue(PetElement.water).last()))
    }

    @Test fun firstLevelBossesAlwaysCarryThePassive1AndTheBasicOfTheirElement() {
        // Una mascota nueva y otra con más puntos: llevan siempre las dos que enseñan; la manual,
        // solo algo ya enseñado.
        val fresh = PetEntity.newborn("Fuego", PetSpecies.kestrel, now, id = "k")
        val strong = fresh.copy(progression = fresh.progression.copy(level = 10, learnedSkillIds = listOf(PetSkillsCatalog.fireTongues.id, PetSkillsCatalog.torch.id)))
        val firstLevel = CampaignCatalog.levels.indices.filter { CampaignCatalog.levels[it].range?.level == 1 }
        assertEquals(8, firstLevel.size, "el primero de cada elemento")
        for (level in firstLevel) for (pets in listOf(listOf(fresh), listOf(strong))) repeat(30) { n ->
            val boss = CampaignBoss.boss(level, pets, { it.name }, Random(n))
            val taught = CampaignCatalog.teaches(level)
            assertEquals(taught, listOf(boss.passiveSkill, boss.autoSkill), "escenario ${level + 1}")
            assertTrue(boss.manualSkill == null || boss.manualSkill in CampaignBoss.taughtBefore(level + 1), "escenario ${level + 1}")
        }
    }

    @Test fun theBossUsesTheSkillToLearnIsOfItsPrimaryElementAndSpendsAllTheDifficultyPoints() {
        // Las activas del fuego (0 básica, 1 corto, 3 cono).
        val fire = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.fire }.filter { !PetSkillsCatalog.isPassive(it) }
        // Un cernícalo con la pasiva de nivel 1 (aprendida: no viene de base), las activas de niveles 1, 2 y 4 de fuego y 3 y 2
        // mejoras: puntos = 1 (pasiva) + 4 + 2 (las dos activas de más nivel) + 3 + 2 = 12.
        val pet = PetEntity.newborn("Fuego", PetSpecies.kestrel, now, id = "k").let {
            it.copy(
                progression = it.progression.copy(
                    level = 4,
                    learnedSkillIds = listOf(PetSkillsCatalog.fireEmbers.id, fire[1].id, fire[3].id),
                    upgrades = mapOf(
                        fire[0].id to listOf(SkillUpgrade.burst, SkillUpgrade.pierce, SkillUpgrade.split),
                        fire[1].id to listOf(SkillUpgrade.burst, SkillUpgrade.replica),
                    ),
                ),
            )
        }
        val points = 12
        assertEquals(points, CampaignBoss.difficultyPoints(listOf(pet)))
        /** Todas sus habilidades: la pasiva y las activas. */
        fun all(f: com.petbattle.features.combat.domain.DuelFighter) = f.skills + listOfNotNull(f.passiveSkill)
        /** Lo que vale su arsenal y si sus árboles de mejoras aún tienen sitio. */
        fun spent(f: com.petbattle.features.combat.domain.DuelFighter) = all(f).sumOf { it.range!!.level } + f.upgrades.values.sumOf { it.size }
        fun roomLeft(f: com.petbattle.features.combat.domain.DuelFighter) = f.skills.any {
            SkillUpgrades.unlockable(it, f.upgrades[it.id].orEmpty()).isNotEmpty()
        }
        for (level in CampaignCatalog.levels.indices) {
            val skill = CampaignCatalog.levels[level]
            repeat(5) { seed ->
                val boss = CampaignBoss.boss(level, listOf(pet), nameOf = { it.name }, random = Random(seed))
                // Su elemento primario es el de la habilidad, y la lleva equipada.
                assertEquals(skill.element, boss.species.element)
                assertTrue(skill in all(boss), skill.id)
                // Lleva pasiva y automática siempre.
                assertTrue(boss.passiveSkill?.range?.isPassive == true && boss.autoSkill != null, skill.id)
                assertTrue(all(boss).all { it.element in DuelSetup.typesOf(boss.species) })
                // Una activa de recarga rápida (1, 2 y 3) en la automática y, si lleva manual, de recarga larga (4, 5 y 6).
                assertTrue(boss.autoSkill?.range?.isManual != true, skill.id)
                assertTrue(boss.manualSkill?.range?.isManual != false, skill.id)
                assertEquals(4, boss.level)
                // Nivel 4: 100 + 12 × 4 (algo más que tus mascotas, que suman 10 por nivel).
                assertEquals(148.0, boss.health, 1e-9)
                // Solo lo ya enseñado (las de nivel 1 que lleva gratis si no le alcanza para otra, aparte).
                val taught = CampaignBoss.taughtBefore(level + 1)
                assertTrue(all(boss).all { it in taught || it.range!!.level == 1 }, skill.id)
                // La pasiva, la mejor ya enseñada de sus elementos que quepa (o la que enseña).
                if (!PetSkillsCatalog.isPassive(skill) && skill.range!!.level > 1) {
                    val best = DuelSetup.rowsOf(boss.species).flatten()
                        .filter { PetSkillsCatalog.isPassive(it) && it in taught && it.range!!.level <= points - skill.range!!.level }
                        .maxOfOrNull { it.range!!.level } ?: 1
                    assertEquals(best, boss.passiveSkill!!.range!!.level, "pasiva ${skill.id}")
                }
                // Gasta los puntos salvo que no tenga nivel para más.
                val used = spent(boss)
                // (La básica que lleva gratis si no le cabe otra activa cuenta en [spent]: puede pasar en 1.)
                assertTrue(used in points..points + 1 || (used < points && !roomLeft(boss)), "${skill.id}: $used")
                // Los intermedios de antes de él: la mitad de puntos y el mismo tope de nivel.
                val stage = CampaignBoss.stage(level, listOf(pet), nameOf = { it.name }, random = Random(seed))
                // Una por nivel, también los rivales.
                assertTrue(boss.manualSkill == null || boss.manualSkill!!.range != boss.autoSkill!!.range, skill.id)
                // Sus oleadas: tantas como el nivel de la habilidad del jefe, cada una de un tipo, sin conos ni especiales.
                val waves = CampaignBoss.stageWaves(level, listOf(pet), playerHealth = 80.0, nameOf = { it.name }, random = Random(seed))
                assertEquals(skill.range!!.level, waves.size)
                for (wave in waves) {
                    val kind = CampaignBoss.WaveKind.entries.first { it.count == wave.size && it.size == wave.first().sizeFactor }
                    assertTrue(wave.all { it.health == 80.0 * kind.healthFraction && it.speedFactor == kind.speed })
                    assertTrue(wave.flatMap { it.skills }.none { it.range == SkillRange.cone || it.range == SkillRange.special })
                }
                assertTrue(all(stage).all { it in CampaignBoss.taughtBefore(level) || it.range!!.level == 1 }, "intermedio ${skill.id}")
                val half = (points * CampaignBoss.STAGE_POINTS_FACTOR).toInt()
                val stageUsed = spent(stage)
                // Las de nivel 1 que lleva gratis si no le cabe otra (pasiva y básica) cuentan en [spent]: puede pasar en 2.
                assertTrue(stageUsed in half..half + 2 || (stageUsed < half && !roomLeft(stage)), "intermedio ${skill.id}: $stageUsed")
            }
        }
    }

    @Test fun upgradesFormAConstellationTreeAndCostOnePointEachInANormalGame() {
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val burn = PetSkillsCatalog.fireBurn
        // Activas 1 y 2: Estallido, y de él Rebote, Penetración y Réplica con las suyas.
        val shots = listOf(
            SkillUpgrade.burst, SkillUpgrade.bounce, SkillUpgrade.pierce, SkillUpgrade.replica,
            SkillUpgrade.pierce2, SkillUpgrade.split, SkillUpgrade.replica2,
        )
        // Activa 3: Estallido, y de él la rama de rebotes, la velocidad y Réplica.
        val long = listOf(
            SkillUpgrade.burst, SkillUpgrade.longBounce, SkillUpgrade.projectileSpeed, SkillUpgrade.replica,
            SkillUpgrade.longBounce2, SkillUpgrade.fork, SkillUpgrade.replica2, SkillUpgrade.longBounce3, SkillUpgrade.fork2,
        )
        // Las propias de cada elemento, todas desde Réplica (y la Velocidad del rayo II, de la I).
        val own = mapOf(
            PetSkillsCatalog.waterSlow to listOf(SkillUpgrade.mist), PetSkillsCatalog.tide to listOf(SkillUpgrade.mist),
            PetSkillsCatalog.darkOrb to listOf(SkillUpgrade.mist), PetSkillsCatalog.electricBolt to listOf(SkillUpgrade.staticCharge),
            PetSkillsCatalog.combatSkills.first { it.range == SkillRange.short && it.element == PetElement.electric } to listOf(SkillUpgrade.staticCharge),
            PetSkillsCatalog.megaspark to listOf(SkillUpgrade.lightningSpeed, SkillUpgrade.lightningRam),
        )
        for (skill in PetSkillsCatalog.combatSkills.filter(SkillUpgrades::hasShotTree)) {
            // De Rebote, solo en la activa 2, salen Rebote extendido y Precisión.
            val second = if (skill.range == SkillRange.short) listOf(SkillUpgrade.bounceFar, SkillUpgrade.precision) else emptyList()
            val expected = (if (skill.range == SkillRange.long) long else shots) + second + own[skill].orEmpty()
            assertEquals(expected.toSet(), SkillUpgrades.optionsFor(skill).toSet(), skill.id)
        }
        assertEquals(3, SkillUpgrades.bounces(listOf(SkillUpgrade.longBounce, SkillUpgrade.longBounce2, SkillUpgrade.longBounce3)))
        assertEquals(2, SkillUpgrades.forks(listOf(SkillUpgrade.longBounce, SkillUpgrade.fork, SkillUpgrade.fork2)))
        // Las demás: su árbol de siempre. Aura: su centro es Choque en recarga; sin réplica ni rango 3.
        val common = listOf(
            SkillUpgrade.cooldown, SkillUpgrade.damage, SkillUpgrade.effect,
            SkillUpgrade.cooldown2, SkillUpgrade.damage2, SkillUpgrade.hitbox, SkillUpgrade.effect2,
        )
        assertEquals(listOf(SkillUpgrade.coolingTouch) + common, SkillUpgrades.optionsFor(PetSkillsCatalog.torch))
        // Cono: réplica y Romper.
        val cone = PetSkillsCatalog.combatSkills.first { it.range == SkillRange.cone }
        assertEquals((common + SkillUpgrade.areaOfEffect + SkillUpgrade.replica + SkillUpgrade.breaking).toSet(), SkillUpgrades.optionsFor(cone).toSet())
        // Áreas: recargas, Marcar y Réplica (con Bruma oscura, la de oscuridad); la de tierra, Gran círculo y Petrificación.
        for (area in PetSkillsCatalog.combatSkills.filter { it.range == SkillRange.area }) {
            val utility = when (area.element) {
                PetElement.earth -> listOf(SkillUpgrade.bigCircle, SkillUpgrade.petrification)
                PetElement.darkness -> listOf(SkillUpgrade.replica, SkillUpgrade.mist)
                else -> listOf(SkillUpgrade.replica)
            }
            val expected = listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.cooldown, SkillUpgrade.cooldown2, SkillUpgrade.mark) + utility
            assertEquals(expected.toSet(), SkillUpgrades.optionsFor(area).toSet(), area.id)
            assertEquals(
                setOf(SkillUpgrade.cooldown, SkillUpgrade.mark, utility.first()),
                SkillUpgrades.unlockable(area, listOf(SkillUpgrade.areaOfEffect)).toSet(), "salen del centro",
            )
            // Réplica no se queda sin sostén aunque no haya Potencia.
            assertTrue(!SkillUpgrades.canRemove(area, listOf(SkillUpgrade.areaOfEffect, utility.first()), SkillUpgrade.areaOfEffect))
            assertEquals(1.0, SkillUpgrades.cooldownFactor(area, expected))
        }
        // En el cono, Réplica sigue saliendo de Potencia.
        assertTrue(!SkillUpgrades.canUnlock(cone, listOf(SkillUpgrade.areaOfEffect), SkillUpgrade.replica))
        // En todas: el centro el primero, y cada una sale de otra de su árbol, de un rango menos.
        for (skill in PetSkillsCatalog.combatSkills) {
            val options = SkillUpgrades.optionsFor(skill)
            assertEquals(0, SkillUpgrades.rankOf(skill, options.first()), skill.id)
            assertTrue(SkillUpgrade.range !in options, "Alcance ya no está")
            for (u in options.drop(1)) {
                val parents = SkillUpgrades.parentsOf(skill, u).filter { it in options }
                assertTrue(parents.isNotEmpty() && parents.all { SkillUpgrades.rankOf(skill, it) == SkillUpgrades.rankOf(skill, u) - 1 }, "${skill.id}: $u")
            }
        }
        // Los nodos de unión: basta con una de las dos de rango 2.
        val viaReplica = listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.effect, SkillUpgrade.replica)
        assertTrue(SkillUpgrades.canUnlock(cone, viaReplica, SkillUpgrade.breaking))
        assertTrue(!SkillUpgrades.canUnlock(cone, viaReplica.dropLast(1), SkillUpgrade.breaking))
        assertTrue(SkillUpgrades.canUnlock(PetSkillsCatalog.torch, listOf(SkillUpgrade.coolingTouch, SkillUpgrade.cooldown), SkillUpgrade.cooldown2))
        // Sin puntos, no.
        assertEquals(normal, upgradeNow(normal, id, burn.id, SkillUpgrade.burst))
        val rich = normal.replace(normal.byId(id)!!.let { it.copy(progression = it.progression.copy(skillPoints = 10)) })
        // Sin la anterior de su rama, no; una que no es de esa habilidad, tampoco.
        assertEquals(rich, upgradeNow(rich, id, burn.id, SkillUpgrade.bounce))
        assertEquals(rich, upgradeNow(rich, id, burn.id, SkillUpgrade.areaOfEffect))
        // En el modo de pruebas, cualquiera y en cualquier orden.
        assertTrue(SkillUpgrades.canUnlock(burn, emptyList(), SkillUpgrade.bounce, anyOrder = true))
        assertTrue(!SkillUpgrades.canUnlock(burn, listOf(SkillUpgrade.bounce), SkillUpgrade.bounce, anyOrder = true))
        // Por orden de rama, cada una una vez, por 1 punto.
        var state = upgradeNow(rich, id, burn.id, SkillUpgrade.burst)
        state = upgradeNow(state, id, burn.id, SkillUpgrade.replica)
        assertEquals(state, upgradeNow(state, id, burn.id, SkillUpgrade.replica), "ya la tiene")
        assertEquals(state, upgradeNow(state, id, burn.id, SkillUpgrade.pierce2), "le falta Penetración")
        state = upgradeNow(state, id, burn.id, SkillUpgrade.replica2)
        val p = state.byId(id)!!.progression
        assertEquals(listOf(SkillUpgrade.burst, SkillUpgrade.replica, SkillUpgrade.replica2), p.upgrades[burn.id])
        assertEquals(10 - 3, p.skillPoints)
        // En el modo de pruebas, gratis y en cualquier orden.
        val test = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.test)
        val tongues = PetSkillsCatalog.fireTongues.id
        val free = upgradeNow(test, test.active!!.id, tongues, SkillUpgrade.burst)
        assertEquals(listOf(SkillUpgrade.burst), free.active!!.progression.testUpgrades[tongues])
        assertTrue(free.active!!.progression.upgrades.isEmpty(), "las de pruebas van aparte")
        // Penetración II sin Penetración: vale.
        val skipped = upgradeNow(free, free.active!!.id, tongues, SkillUpgrade.pierce2)
        assertEquals(listOf(SkillUpgrade.burst, SkillUpgrade.pierce2), skipped.active!!.progression.testUpgrades[tongues])
        // Pero también una por rango.
        assertEquals(skipped, upgradeNow(skipped, free.active!!.id, tongues, SkillUpgrade.split))
    }

    @Test fun choosingAnUpgradeOfTheProjectilesBlocksTheOthersOfItsRankUntilItsPointIsRecovered() {
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val burn = PetSkillsCatalog.fireBurn
        val rich = normal.replace(normal.byId(id)!!.let { it.copy(progression = it.progression.copy(skillPoints = 10)) }).copy(gold = 1000)
        val center = upgradeNow(rich, id, burn.id, SkillUpgrade.burst)
        val first = listOf(SkillUpgrade.bounce, SkillUpgrade.pierce, SkillUpgrade.replica)
        assertEquals(first, SkillUpgrades.unlockable(burn, listOf(SkillUpgrade.burst)))
        val replica = upgradeNow(center, id, burn.id, SkillUpgrade.replica)
        for (other in first - SkillUpgrade.replica) {
            assertEquals(SkillUpgrade.replica, SkillUpgrades.blockedBy(burn, listOf(SkillUpgrade.burst, SkillUpgrade.replica), other))
            assertEquals(replica, upgradeNow(replica, id, burn.id, other), "bloqueada: $other")
        }
        // Aprenderla sí se puede, aunque esté bloqueada.
        assertTrue(SkillUpgrade.pierce in SkillUpgrades.learnable(burn, listOf(SkillUpgrade.burst, SkillUpgrade.replica)))
        // Al recuperar su punto se desbloquean.
        val back = GameRules.refundUpgrade(replica, id, burn.id, SkillUpgrade.replica)
        assertTrue(SkillUpgrade.pierce in upgradeNow(back, id, burn.id, SkillUpgrade.pierce).byId(id)!!.progression.upgrades[burn.id]!!)
        // En la activa 3, igual; en las demás no se bloquea nada.
        val mega = PetSkillsCatalog.megaspark
        val lightning = listOf(SkillUpgrade.burst, SkillUpgrade.replica, SkillUpgrade.lightningSpeed)
        assertEquals(SkillUpgrade.lightningSpeed, SkillUpgrades.blockedBy(mega, lightning, SkillUpgrade.replica2))
        assertEquals(listOf(SkillUpgrade.lightningRam), SkillUpgrades.unlockable(mega, lightning))
        assertNull(SkillUpgrades.blockedBy(PetSkillsCatalog.torch, listOf(SkillUpgrade.coolingTouch, SkillUpgrade.damage), SkillUpgrade.effect))
    }

    @Test fun oldSavesMoveToTheNewTreeOfTheProjectilesWithoutLosingAnything() {
        val burn = PetSkillsCatalog.fireBurn
        val laser = PetSkillsCatalog.combatSkills.first { it.element == PetElement.fire && it.range == SkillRange.long }
        val old = listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.damage, SkillUpgrade.effect, SkillUpgrade.replica)
        val oldLong = listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.longBounce, SkillUpgrade.fork, SkillUpgrade.cooldown)
        val pet = PetEntity.newborn("Fuego", PetSpecies.kestrel, now, id = "k").let {
            it.copy(
                training = com.petbattle.shared_features.pet_status.domain.entities.SkillTraining(burn.id, SkillUpgrade.range, GameMode.normal, now, now + 1000),
                progression = it.progression.copy(
                    skillPoints = 1, learnedSkillIds = listOf(laser.id),
                    upgrades = mapOf(burn.id to old, laser.id to oldLong),
                    learnedUpgrades = mapOf(burn.id to old + SkillUpgrade.hitbox),
                    testUpgrades = mapOf(burn.id to old),
                ),
            )
        }
        val saved = inGrassland.copy(pets = listOf(pet), gameMode = GameMode.normal)
        val moved = GameRules.migrate(saved)
        val p = moved.byId("k")!!.progression
        // Área de efecto pasa a Estallido; Réplica sigue; Daño I y Potencia I devuelven su punto (y la Recarga I del láser).
        assertEquals(listOf(SkillUpgrade.burst, SkillUpgrade.replica), p.upgrades[burn.id])
        assertEquals(listOf(SkillUpgrade.burst, SkillUpgrade.longBounce, SkillUpgrade.fork), p.upgrades[laser.id])
        assertEquals(1 + 2 + 1, p.skillPoints)
        // Sabe tantas como antes, en orden, y entre ellas las asignadas.
        for ((skill, count) in listOf(burn to 5, laser to 4)) {
            val learned = p.learnedOf(GameMode.normal, skill.id)
            assertEquals(count, learned.size, "${skill.id}: $learned")
            learned.forEachIndexed { i, u -> assertTrue(u.parents.isEmpty() || u.parents.any { it in learned.take(i) }, "$learned") }
        }
        assertEquals(listOf(SkillUpgrade.burst, SkillUpgrade.replica), p.testUpgrades[burn.id])
        // La que entrenaba pasa a otra del árbol nuevo que aún no sabe, con el mismo tiempo.
        val training = moved.byId("k")!!.training!!
        assertTrue(training.upgrade in SkillUpgrades.learnable(burn, p.learnedOf(GameMode.normal, burn.id)))
        assertEquals(now + 1000, training.endsAt)
        // Una vez puesta al día, no cambia más.
        assertEquals(moved, GameRules.migrate(moved))
    }

    @Test fun oldSavesMoveToTheNewTreeOfTheAreasWithoutLosingAnything() {
        val storm = PetSkillsCatalog.electricStorm
        val runes = PetSkillsCatalog.runeCircle
        val dark = PetSkillsCatalog.shadows
        val center = SkillUpgrade.areaOfEffect
        val old = mapOf(
            storm.id to listOf(center, SkillUpgrade.cooldown, SkillUpgrade.damage, SkillUpgrade.hitbox, SkillUpgrade.effect, SkillUpgrade.replica),
            runes.id to listOf(center, SkillUpgrade.effect, SkillUpgrade.effect2),
            dark.id to listOf(center, SkillUpgrade.effect, SkillUpgrade.replica, SkillUpgrade.mist),
        )
        val pet = PetEntity.newborn("Trueno", PetSpecies.kestrel, now, id = "k").let {
            it.copy(
                training = com.petbattle.shared_features.pet_status.domain.entities.SkillTraining(runes.id, SkillUpgrade.damage, GameMode.normal, now, now + 1000),
                progression = it.progression.copy(skillPoints = 1, upgrades = old),
            )
        }
        val moved = UpgradeMigration.migrate(pet)
        val p = moved.progression
        // Daño I pasa a Marcar y Potencia I, a Réplica (en la tierra, Gran círculo y Petrificación); lo demás devuelve su punto.
        assertEquals(setOf(center, SkillUpgrade.cooldown, SkillUpgrade.mark, SkillUpgrade.replica), p.upgrades[storm.id]!!.toSet())
        assertEquals(listOf(center, SkillUpgrade.bigCircle, SkillUpgrade.petrification), p.upgrades[runes.id])
        assertEquals(listOf(center, SkillUpgrade.replica, SkillUpgrade.mist), p.upgrades[dark.id])
        assertEquals(1 + 2 + 0 + 1, p.skillPoints)
        assertEquals(SkillUpgrade.mark, moved.training!!.upgrade)
        assertEquals(moved, UpgradeMigration.migrate(moved))
    }

    @Test fun theUpgradeFactorsFollowTheirBranch() {
        val none = emptyList<SkillUpgrade>()
        assertEquals(1.0, SkillUpgrades.sizeFactor(none))
        assertEquals(1.15, SkillUpgrades.sizeFactor(listOf(SkillUpgrade.areaOfEffect)), 1e-9)
        assertEquals(1.25, SkillUpgrades.sizeFactor(listOf(SkillUpgrade.areaOfEffect, SkillUpgrade.damage, SkillUpgrade.hitbox)), 1e-9)
        // El rango 2 sustituye al 1 (en total, no se suma).
        assertEquals(0.9, SkillUpgrades.cooldownFactor(null, listOf(SkillUpgrade.cooldown)), 1e-9)
        assertEquals(0.8, SkillUpgrades.cooldownFactor(null, listOf(SkillUpgrade.cooldown, SkillUpgrade.cooldown2)), 1e-9)
        assertEquals(1.2, SkillUpgrades.damageFactor(listOf(SkillUpgrade.damage, SkillUpgrade.damage2)), 1e-9)
        assertEquals(1.1, SkillUpgrades.effectFactor(listOf(SkillUpgrade.effect)), 1e-9)
        assertEquals(1.2, SkillUpgrades.speedFactor(listOf(SkillUpgrade.projectileSpeed)), 1e-9)
        // Réplica: en los proyectiles, 25 % (50 % con la II) y con todo el daño; en las demás, 20 % y la mitad.
        val replica = listOf(SkillUpgrade.replica)
        assertEquals(0.25, SkillUpgrades.replicaChance(PetSkillsCatalog.fireBurn, replica), 1e-9)
        assertEquals(0.25, SkillUpgrades.replicaChance(PetSkillsCatalog.megaspark, replica), 1e-9)
        assertEquals(0.5, SkillUpgrades.replicaChance(PetSkillsCatalog.fireBurn, replica + SkillUpgrade.replica2), 1e-9)
        assertEquals(0.2, SkillUpgrades.replicaChance(PetSkillsCatalog.electricCone, replica), 1e-9)
        assertEquals(1.0, SkillUpgrades.replicaPower(PetSkillsCatalog.fireBurn))
        assertEquals(0.5, SkillUpgrades.replicaPower(PetSkillsCatalog.electricCone))
        // El camino al azar de los rivales respeta las ramas.
        repeat(30) { seed ->
            val path = SkillUpgrades.randomPath(PetSkillsCatalog.torch, 8, Random(seed))
            assertEquals(8, path.size)
            path.forEachIndexed { i, u -> assertTrue(u.parents.isEmpty() || u.parents.any { it in path.take(i) }, "$seed: $path") }
            // En los proyectiles, una de cada rango: dos si va por Rebote (no sigue) y tres por las otras ramas.
            val shot = SkillUpgrades.randomPath(PetSkillsCatalog.fireBurn, 10, Random(seed))
            assertEquals(if (SkillUpgrade.bounce in shot) 2 else 3, shot.size, "$shot")
        }
    }

    @Test fun aFeatherTeachesTheUpgradeTheUserPicksInTheSkillOfItsBirdsPrimaryElementAndItsLevel() {
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val burn = PetSkillsCatalog.fireBurn // la básica de fuego: nivel 1, la conoce siempre
        val points = normal.byId(id)!!.progression.skillPoints
        val feather = FeatherEntity(PetElement.fire, 1)
        assertEquals(PetElement.fire, FeatherRules.drop(PetSpecies.robin, Random(1)).element, "un ave suelta plumas de su elemento primario")
        assertEquals(feather, FeatherRules.featherFor(burn))
        assertTrue(FeatherRules.fits(feather, burn))
        assertFalse(FeatherRules.fits(FeatherEntity(PetElement.fire, 2), burn), "otra rareza, otro nivel")
        val state = FeatherRules.add(FeatherRules.add(normal, feather), feather)
        assertEquals(listOf(FeatherStack(feather, 2)), state.feathers, "se acumulan")
        assertEquals(listOf(burn), FeatherRules.skillsFor(state, state.byId(id)!!, feather), "solo las de su nivel que conoce")
        // Al principio solo se puede aprender el centro; lo que no sale de una aprendida, no.
        assertEquals(listOf(SkillUpgrade.burst), FeatherRules.learnable(state, state.byId(id)!!, burn))
        assertEquals(FeatherResult.Incompatible, FeatherRules.give(state, feather, id, burn.id, SkillUpgrade.bounce, now).second)
        val (given, result) = FeatherRules.give(state, feather, id, burn.id, SkillUpgrade.burst, now)
        assertEquals(FeatherResult.TrainingStarted(burn.id, SkillUpgrade.burst, now + TrainingRules.durationOf(0)), result)
        assertEquals(points, given.byId(id)!!.progression.skillPoints, "ya no da puntos")
        assertEquals(1, FeatherRules.countOf(given, feather), "se gasta una")
        // Mientras entrena no puede aprender otra.
        assertEquals(FeatherRefusal.training, FeatherRules.refusal(given, given.byId(id)!!, feather))
        // Al terminar, la sabe (sin punto asignado) y ya elige entre las tres ramas.
        val learned = TrainingRules.step(given, now + TrainingRules.durationOf(0)).first
        val pet = learned.byId(id)!!
        assertEquals(listOf(SkillUpgrade.burst), pet.progression.learnedOf(GameMode.normal, burn.id))
        assertTrue(pet.progression.upgrades[burn.id].isNullOrEmpty())
        assertEquals(setOf(SkillUpgrade.bounce, SkillUpgrade.pierce, SkillUpgrade.replica), FeatherRules.learnable(learned, pet, burn).toSet())
        // Desde el árbol: gasta una pluma de la bolsa que sirva.
        val (again, second) = FeatherRules.learn(learned, id, burn.id, SkillUpgrade.pierce, now)
        assertEquals(SkillUpgrade.pierce, (second as FeatherResult.TrainingStarted).upgrade)
        assertEquals(0, FeatherRules.countOf(again, feather))
        assertEquals(FeatherResult.Missing, FeatherRules.learn(again, id, burn.id, SkillUpgrade.bounce, now).second)
        // Una pluma de rareza 2 no vale: no conoce la habilidad de fuego de nivel 2.
        assertEquals(FeatherRefusal.noSkill, FeatherRules.refusal(learned, pet, FeatherEntity(PetElement.fire, 2)))
        // Una mascota sin ese elemento no puede recibirla.
        val withWater = withAdult(given, PetSpecies.coot, "Agua")
        assertEquals(FeatherRefusal.wrongElement, FeatherRules.refusal(withWater, withWater.active!!, feather))
        // Solo cuenta el elemento primario: el cernícalo (fuego, con aire de secundario) no recibe plumas de aire.
        assertTrue(PetElement.air in PetSkillsCatalog.typesOf(pet.progression))
        val airFeather = FeatherEntity(PetElement.air, 1)
        assertEquals(FeatherRefusal.wrongElement, FeatherRules.refusal(learned, pet, airFeather))
        // Sin plumas en la bolsa, nada.
        assertEquals(FeatherResult.Missing, FeatherRules.give(normal, feather, id, burn.id, SkillUpgrade.burst, now).second)
    }

    @Test fun inTestModeEveryBirdDropsAFeatherEveryMinute() {
        val test = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.test)
        val started = GiftRules.step(test, now, Random(1))
        assertTrue(started.groundGifts.isEmpty(), "la primera vez solo pone el reloj")
        assertTrue(GiftRules.step(started, now + 59_000, Random(1)).groundGifts.isEmpty())
        val one = GiftRules.step(started, now + GiftRules.TEST_FEATHER_INTERVAL_MS, Random(1))
        assertEquals(PetElement.fire, one.groundGifts.single().feather!!.element)
        // Aunque no se recoja, al minuto siguiente suelta otra.
        assertEquals(2, GiftRules.step(one, now + 2 * GiftRules.TEST_FEATHER_INTERVAL_MS, Random(1)).groundGifts.size)
    }

    @Test fun assigningAPointIsInstantButOnlyForLearnedUpgrades() {
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val burn = PetSkillsCatalog.fireBurn
        val rich = normal.replace(normal.byId(id)!!.let { it.copy(progression = it.progression.copy(skillPoints = 3)) })
        // Sin aprender, no se asigna.
        assertEquals(rich, GameRules.upgradeSkill(rich, id, burn.id, SkillUpgrade.burst))
        val feather = FeatherEntity(PetElement.fire, 1)
        val taught = TrainingRules.step(
            FeatherRules.give(FeatherRules.add(rich, feather), feather, id, burn.id, SkillUpgrade.burst, now).first,
            now + 24 * 3_600_000L,
        ).first
        val assigned = GameRules.upgradeSkill(taught, id, burn.id, SkillUpgrade.burst).byId(id)!!
        assertEquals(listOf(SkillUpgrade.burst), assigned.progression.upgrades[burn.id])
        assertEquals(2, assigned.progression.skillPoints)
        assertNull(assigned.training, "asignar no lleva tiempo")
        // Quitar el punto: al momento, con oro; sigue aprendida.
        val refunded = GameRules.refundUpgrade(taught.replace(assigned), id, burn.id, SkillUpgrade.burst).byId(id)!!
        assertEquals(3, refunded.progression.skillPoints)
        assertEquals(listOf(SkillUpgrade.burst), refunded.progression.learnedOf(GameMode.normal, burn.id))
    }

    @Test fun levelSixSkillsCannotBeTaughtWithFeathers() {
        val special = PetSkillsCatalog.combatSkills.first { it.range == SkillRange.special }
        assertFalse(SkillUpgrades.learnableWithFeathers(special))
        assertTrue(SkillUpgrades.learnable(special, emptyList()).isEmpty())
        assertTrue(PetSkillsCatalog.combatSkills.filter { it.range != null && it.range!!.level <= 5 }.all(SkillUpgrades::learnableWithFeathers))
    }

    @Test fun featherRarityIsAtMostThatOfItsSpecies() {
        val random = Random(7)
        val drops = List(500) { FeatherRules.drop(PetSpecies.flamingo, random).rarity }
        assertEquals((1..PetSpecies.flamingo.rarity).toSet(), drops.toSet())
        assertTrue(List(50) { FeatherRules.drop(PetSpecies.robin, random).rarity }.all { it == 1 })
    }

    @Test fun bondedWellCaredAdultsLeaveGiftsOnTheGroundUntilPickedUp() {
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        // La primera vez solo pone el reloj en marcha.
        var state = GiftRules.step(normal, now, Random(1))
        assertTrue(state.groundGifts.isEmpty())
        assertEquals(now, state.active!!.lastGiftRollAt)
        // Antes de 8 h, nada.
        assertEquals(state, GiftRules.step(state, now + GiftRules.ROLL_INTERVAL_MS - 1, Random(1)))
        // Sin vínculo (menos de 2 corazones), nunca trae nada.
        var t = now
        repeat(20) {
            t += GiftRules.ROLL_INTERVAL_MS
            state = GiftRules.step(state, t, Random(it))
        }
        assertTrue(state.groundGifts.isEmpty())
        // Con 2 corazones y bien cuidada, alguna vez deja un regalo en el suelo de su bioma; mientras
        // siga ahí, no trae otro. Recogerlo lo pasa a la bolsa, al oro o a la despensa.
        state = state.replace(state.active!!.copy(bond = 20.0))
        var picked = 0
        var feathers = 0
        repeat(60) {
            t += GiftRules.ROLL_INTERVAL_MS
            state = GiftRules.step(state, t, Random(100 + it))
            assertTrue(state.groundGifts.size <= 1, "un solo regalo pendiente por mascota")
            state.groundGifts.firstOrNull()?.let { gift ->
                assertTrue(gift.biome == state.active!!.biome && gift.giver == "Fuego" && gift.giverId == state.active!!.id)
                val (next, ground) = GiftRules.pickUp(state, gift.id)
                assertEquals(gift, ground)
                assertNull(GiftRules.pickUp(next, gift.id).second)
                when {
                    gift.feather != null -> {
                        assertEquals(PetSpecies.kestrel.element, gift.feather!!.element)
                        assertEquals(FeatherRules.countOf(state, gift.feather!!) + 1, FeatherRules.countOf(next, gift.feather!!))
                        feathers++
                    }
                    gift.coins > 0 -> assertEquals(state.gold + gift.coins, next.gold)
                    else -> assertEquals(state.rareTreats + 1, next.rareTreats)
                }
                state = next
                picked++
            }
        }
        assertTrue(picked in 5..59, "regalos: $picked")
        assertTrue(feathers in 1 until picked, "plumas: $feathers de $picked")
        // Mal cuidada, nunca.
        val hungry = state.replace(state.active!!.let { it.copy(needs = it.needs.copy(satiety = 10.0)) })
        assertTrue(GiftRules.step(hungry, t + GiftRules.ROLL_INTERVAL_MS, Random(0)).groundGifts.isEmpty())
        // En el modo de pruebas no hay regalos de la partida normal: solo plumas cada minuto (otro test).
        val test = normal.copy(gameMode = GameMode.test)
        assertTrue(GiftRules.step(test, now, Random(1)).groundGifts.isEmpty())
    }

    @Test fun decoyWavesGrowWithTheClockAndKindsHaveWeaknesses() {
        // El reloj crece por tramos y más despacio que las capas.
        assertEquals(listOf(10.0, 14.0, 15.0, 17.0, 18.0, 22.5, 23.0, 30.0), listOf(1, 5, 6, 10, 11, 20, 21, 99).map(DecoyRules::secondsFor))
        val r = Random(1)
        assertEquals(List(3) { DecoyKind.wood }, DecoyRules.wave(1, r).decoys.map { it.kind })
        val boss = DecoyRules.wave(10, r)
        assertEquals(DecoyKind.boss, boss.decoys.first().kind)
        assertEquals(10, boss.decoys.first().layers)
        assertNull(boss.modifier, "las del gran señuelo no llevan modificador")
        assertNull(DecoyRules.wave(12, r).modifier)
        assertNotNull(DecoyRules.wave(11, r).modifier)
        assertTrue((1..60).zipWithNext().all { (a, b) -> DecoyRules.layerBudget(b) >= DecoyRules.layerBudget(a) }, "el presupuesto de capas crece")
        assertEquals(3, DecoyRules.layerBudget(1))
        // Una mascota que solo tiene aire: hasta la 12, solo tipos que puede romper (nada de hierro,
        // hielo, fuego ni piedra, que resisten el aire); después, cada vez más de los que no.
        val airOnly = DecoyProfile.of(0, listOf(PetElement.air to SkillRange.basic, PetElement.air to SkillRange.short))
        assertFalse(airOnly.canBreak(DecoyKind.iron))
        for (n in 1 until DecoyRules.UNFAIR_FROM) {
            repeat(5) { seed ->
                val w = DecoyRules.wave(n, Random(seed * 31 + n), airOnly)
                assertTrue(w.decoys.all { airOnly.canBreak(it.kind) || it.kind == DecoyKind.boss }, "oleada $n: ${w.kinds}")
            }
        }
        assertTrue((30..40).any { n -> DecoyRules.wave(n, Random(n), airOnly).decoys.any { !airOnly.canBreak(it.kind) } })
        // Con un solo elemento que la madera resiste (agua), la primera oleada trae lo primero que sí rompe.
        val waterOnly = DecoyProfile.of(0, listOf(PetElement.water to SkillRange.basic))
        assertTrue(DecoyRules.wave(1, Random(3), waterOnly).decoys.all { waterOnly.canBreak(it.kind) })
        // Más nivel, más variedad desde antes (pero nunca antes de la 3).
        assertEquals(6, DecoyRules.unlockWave(DecoyKind.ice, 0))
        assertEquals(3, DecoyRules.unlockWave(DecoyKind.ice, 5))
        assertEquals(1, DecoyRules.unlockWave(DecoyKind.wood, 9))
        // El reto diario: la misma semilla da las mismas oleadas.
        val seed = DecoyRules.dailySeed(20_000)
        assertEquals(DecoyRules.wave(33, Random(seed)), DecoyRules.wave(33, Random(seed)))
        // Débil, resiste y acelera.
        assertEquals(DecoyReaction.Weak, DecoyKind.wood.reactionTo(PetElement.fire, SkillRange.basic))
        assertEquals(DecoyReaction.Resisted, DecoyKind.wood.reactionTo(PetElement.water, SkillRange.basic))
        assertEquals(DecoyReaction.Resisted, DecoyKind.ice.reactionTo(PetElement.water, SkillRange.basic))
        assertEquals(DecoyReaction.Hasted, DecoyKind.flame.reactionTo(PetElement.air, SkillRange.long))
        assertEquals(DecoyReaction.Resisted, DecoyKind.lead.reactionTo(PetElement.earth, SkillRange.short))
        assertEquals(DecoyReaction.Normal, DecoyKind.lead.reactionTo(PetElement.earth, SkillRange.long))
        assertEquals(DecoyReaction.Normal, DecoyKind.lead.reactionTo(PetElement.earth, null), "las pasivas sí le hacen")
        assertEquals(listOf(DecoyKind.steel, DecoyKind.iron, DecoyKind.wood), listOf(3, 2, 1).map(DecoyKind.steel::shownAt))
        assertEquals(2, DecoyRules.layersFor(DecoyReaction.Weak, sharpened = false))
        assertEquals(3, DecoyRules.layersFor(DecoyReaction.Weak, sharpened = true))
        assertEquals(1, DecoyRules.layersFor(DecoyReaction.Resisted, sharpened = true))
        // Ningún elemento vale para todo: cada uno es resistido (o beneficia) a algún tipo.
        for (e in PetElement.entries) {
            assertTrue(DecoyKind.entries.any { it.reactionTo(e, null).resists }, "$e")
        }
        // Huidas: las capas que quedan (el gran señuelo, con tope), y una más con Doble filo.
        assertEquals(3, DecoyRules.escapeCost(DecoyKind.steel, 3, doubleEdge = false))
        assertEquals(DecoyRules.BOSS_ESCAPE_MAX + 1, DecoyRules.escapeCost(DecoyKind.boss, 18, doubleEdge = true))
        // Récord por mascota, solo del modo normal: no baja.
        val s0 = DecoySettings()
        val s1 = DecoyRules.recordRun(DecoyRules.recordRun(s0, "a", 7), "a", 4)
        assertEquals(7, s1.bestWave["a"])
        // Se empieza siempre por debajo del récord (o de lo que se espera por su puntuación), para calentar.
        assertEquals(1, DecoyRules.startLevel(score = 0, best = 0))
        assertEquals(30 - DecoyRules.WARMUP_LEVELS, DecoyRules.startLevel(score = 0, best = 30))
        assertTrue((0..60).zipWithNext().all { (a, b) -> DecoyRules.startLevel(b, 0) >= DecoyRules.startLevel(a, 0) })
        // Jugando: +10 de ánimo cada 10 s (sin pasar de 100), sin gastar energía; al acabar, el récord.
        val withPet = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val id = withPet.active!!.id
        val before = withPet.active!!.needs
        val played = GameRules.playDecoy(withPet).byId(id)!!
        assertEquals(minOf(100.0, before.happiness + DecoyRules.HAPPINESS_PER_TICK), played.needs.happiness, 1e-9)
        assertEquals(before.energy, played.needs.energy, 1e-9)
        val after = GameRules.finishDecoy(withPet, id, 7).byId(id)!!
        assertEquals(before.happiness, after.needs.happiness, 1e-9, "el ánimo ya se dio jugando")
        assertEquals(7, after.decoyRecord)
        assertEquals(7, GameRules.finishDecoy(GameRules.finishDecoy(withPet, id, 7), id, 3).byId(id)!!.decoyRecord, "el récord no baja")
    }

    @Test fun theDailyDecoyIsFreeEveryTwentyHoursAndCostsDiamondsBefore() {
        val hour = 3_600_000L
        val start = 1_000 * hour
        val state = GameRules.setGameMode(inGrassland, GameMode.normal).copy(diamonds = 3)
        val first = GameRules.startDecoyDaily(state, start)!!
        assertEquals(3, first.diamonds, "el primero, gratis")
        assertEquals(20 * hour, DecoyRules.dailyRemainingMs(first.decoySettings, start))
        // Antes de las 20 h, 2 diamantes, y la espera no se reinicia.
        val again = GameRules.startDecoyDaily(first, start + 5 * hour)!!
        assertEquals(1, again.diamonds)
        assertEquals(15 * hour, DecoyRules.dailyRemainingMs(again.decoySettings, start + 5 * hour))
        assertNull(GameRules.startDecoyDaily(again, start + 6 * hour), "sin diamantes, no")
        assertEquals(1, GameRules.startDecoyDaily(again, start + 20 * hour)!!.diamonds, "a las 20 h, gratis otra vez")
    }

    @Test fun decoyChestsGiveAFeatherOnlyInTheDailyAndRarerWithMoreWaves() {
        for (waves in 5..20) assertEquals(1.0, DecoyRewards.rarityChances(waves).sum(), 1e-9, "oleadas $waves")
        // Cuantas más oleadas, más probable cada rareza alta; la legendaria, rarísima.
        for ((a, b) in (5..20).zipWithNext()) {
            assertTrue(DecoyRewards.rarityChances(b).drop(2).sum() > DecoyRewards.rarityChances(a).drop(2).sum())
        }
        assertTrue(DecoyRewards.rarityChances(20)[4] in 0.001..0.03)
        val r = Random(5)
        assertNull(DecoyRewards.chestFor(daily = true, wavesCleared = 4, random = r))
        assertNull(DecoyRewards.chestFor(daily = false, wavesCleared = DecoyRules.NORMAL_GOAL - 1, random = r))
        assertNull(DecoyRewards.chestFor(daily = false, wavesCleared = 40, random = r)!!.feather, "el normal no da plumas")
        val rolls = List(4_000) { DecoyRewards.chestFor(daily = true, wavesCleared = 20, random = r)!!.feather!! }
        assertEquals(PetElement.entries.toSet(), rolls.map { it.element }.toSet())
        assertTrue(rolls.none { it.rarity == 1 })
        assertTrue(rolls.count { it.rarity == 5 } in 40..130, "legendarias: ${rolls.count { it.rarity == 5 }}")
        // La pluma va a la bolsa.
        val chest = DecoyRewards.chestFor(daily = true, wavesCleared = 5, random = r)!!
        val added = DecoyRewards.add(inGrassland, chest)
        assertEquals(inGrassland.gold + chest.gold, added.gold)
        assertEquals(1, added.feathers.size)
    }

    @Test fun decoyMoodIsForEveryPet() {
        val one = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val two = withAdult(one, PetSpecies.magpie, "Tierra")
        val low = two.copy(pets = two.pets.map { it.copy(needs = it.needs.copy(happiness = 20.0)) })
        val played = GameRules.playDecoy(low)
        assertEquals(2, played.pets.size)
        assertTrue(played.pets.all { it.needs.happiness == 20.0 + DecoyRules.HAPPINESS_PER_TICK })
    }

    @Test fun resettingSkillPointsCostsGoldAndRefundsTheUpgradesOfEverySkill() {
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val burn = PetSkillsCatalog.fireBurn
        // Otra habilidad que conoce (de fuego, con árbol), para ver que el reset las toca todas.
        val basic = PetSkillsCatalog.fireTongues
        var state = normal.replace(normal.byId(id)!!.let { it.copy(progression = it.progression.copy(skillPoints = 4, learnedSkillIds = listOf(basic.id))) })
        state = upgradeNow(state, id, burn.id, SkillUpgrade.burst)
        state = upgradeNow(state, id, burn.id, SkillUpgrade.pierce)
        state = upgradeNow(state, id, basic.id, SkillUpgrade.burst)
        assertEquals(1, state.byId(id)!!.progression.skillPoints)
        assertEquals(3, GameRules.refundableSkillPoints(state, state.byId(id)!!))
        // Cuesta 100 de oro por mejora: 3 mejoras, 300. Sin oro suficiente no se puede.
        assertEquals(3 * GameRules.SKILL_REFUND_GOLD, GameRules.skillResetPrice(state, state.byId(id)!!))
        val poor = state.copy(gold = 3 * GameRules.SKILL_REFUND_GOLD - 1)
        assertFalse(GameRules.canResetSkillPoints(poor, id))
        assertEquals(poor, GameRules.resetSkillPoints(poor, id))
        // Con oro: quita las mejoras de todas sus habilidades, devuelve los 3 puntos y cobra el oro.
        val rich = state.copy(gold = 3 * GameRules.SKILL_REFUND_GOLD + 7)
        val reset = GameRules.resetSkillPoints(rich, id)
        assertTrue(reset.byId(id)!!.progression.upgrades.isEmpty())
        assertEquals(4, reset.byId(id)!!.progression.skillPoints)
        assertEquals(7, reset.gold)
        // Sin mejoras, no hay nada que resetear.
        assertFalse(GameRules.canResetSkillPoints(reset, id))
        // Una a una: solo las de fuera (el centro sostiene a la Penetración), por 100 de oro cada una.
        val one = state.copy(gold = GameRules.SKILL_REFUND_GOLD)
        assertFalse(GameRules.canRefundUpgrade(one, id, burn.id, SkillUpgrade.burst), "el centro sostiene a otra")
        val refunded = GameRules.refundUpgrade(one, id, burn.id, SkillUpgrade.pierce)
        assertEquals(listOf(SkillUpgrade.burst), refunded.byId(id)!!.progression.upgrades[burn.id])
        assertEquals(2, refunded.byId(id)!!.progression.skillPoints)
        assertEquals(0, refunded.gold)
        assertFalse(GameRules.canRefundUpgrade(refunded, id, burn.id, SkillUpgrade.burst), "sin oro no")
        // Ya sin nada que dependa de él, el centro también se recupera.
        val center = GameRules.refundUpgrade(refunded.copy(gold = 100), id, burn.id, SkillUpgrade.burst)
        assertNull(center.byId(id)!!.progression.upgrades[burn.id])
        assertEquals(3, center.byId(id)!!.progression.skillPoints)
        // En el modo de pruebas es gratis y no devuelve puntos (las mejoras no costaron).
        val test = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.test)
        val tid = test.active!!.id
        val upgraded = upgradeNow(test, tid, burn.id, SkillUpgrade.burst)
        val testReset = GameRules.resetSkillPoints(upgraded.copy(gold = 0), tid)
        assertTrue(testReset.byId(tid)!!.progression.testUpgrades.isEmpty())
        assertEquals(test.byId(tid)!!.progression.skillPoints, testReset.byId(tid)!!.progression.skillPoints)
        // Cambiar de modo no mezcla las mejoras: las gratis no cuentan en la partida normal, y
        // volver al modo de pruebas las conserva.
        val backToNormal = GameRules.setGameMode(upgraded, GameMode.normal)
        assertTrue(backToNormal.byId(tid)!!.progression.upgrades.isEmpty())
        assertEquals(listOf(SkillUpgrade.burst), GameRules.setGameMode(backToNormal, GameMode.test).byId(tid)!!.progression.testUpgrades[burn.id])
    }

    @Test fun anySkillGoesInEitherSlotTheFirstAutomaticAndTheSecondManual() {
        val r = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val id = r.active!!.id
        // Las activas de su fila (0 básica, 1 corto, 2 largo, 3 cono, 4 área, 5 especial).
        val row = PetSkillsCatalog.combatGrid.first { it.first().element == r.active!!.progression.element }.filter { !PetSkillsCatalog.isPassive(it) }
        fun equipped(state: GameStateEntity) = state.byId(id)!!.progression
        // Sin nada: se lanza sola la básica y no tiene manual.
        assertEquals(row[0], PetSkillsCatalog.autoSkillFor(equipped(r)))
        assertNull(PetSkillsCatalog.manualSkillFor(equipped(r)))
        // Sin decir hueco, va al pensado para su columna: el cono (activa) al manual, la de corto alcance al automático.
        var state = GameRules.equipSkill(r, id, row[3].id)
        assertEquals(row[3], PetSkillsCatalog.manualSkillFor(equipped(state)))
        state = GameRules.equipSkill(state, id, row[1].id)
        assertEquals(row[1], PetSkillsCatalog.autoSkillFor(equipped(state)))
        // Pero cualquiera va en cualquier hueco: un cono automático y una especial... o un disparo manual.
        state = GameRules.equipSkill(state, id, row[3].id, PetSkillsCatalog.AUTO_SLOT)
        assertEquals(row[3], PetSkillsCatalog.autoSkillFor(equipped(state)))
        assertNull(PetSkillsCatalog.manualSkillFor(equipped(state)), "pasa de hueco: no la lleva dos veces")
        state = GameRules.equipSkill(state, id, row[2].id, PetSkillsCatalog.MANUAL_SLOT)
        assertEquals(listOf(row[3], row[2]), PetSkillsCatalog.equippedFor(equipped(state)))
        assertEquals(PetSkillsCatalog.AUTO_SLOT, PetSkillsCatalog.equippedSlot(equipped(state), row[3]))
        assertEquals(PetSkillsCatalog.MANUAL_SLOT, PetSkillsCatalog.equippedSlot(equipped(state), row[2]))
        // Quitar la automática: vuelve a la básica.
        state = GameRules.unequipSlot(state, id, PetSkillsCatalog.AUTO_SLOT)
        assertEquals(row[0], PetSkillsCatalog.autoSkillFor(equipped(state)))
        // En el duelo, cada una en su hueco.
        val fighter = DuelSetup.player(state.byId(id)!!, state)
        assertEquals(row[0], fighter.autoSkill)
        assertEquals(row[2], fighter.manualSkill)
    }

    @Test fun theSecondSkillSlotIsLockedUntilTheFirstConeInTheNormalGame() {
        val r = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = r.active!!.id
        val fire = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.fire }.filter { !PetSkillsCatalog.isPassive(it) }
        val basic = fire[0]
        // Sin ningún cono aprendido: la habilidad 2 está bloqueada y no se puede equipar nada en ella.
        assertFalse(GameRules.isManualSlotUnlocked(r))
        assertEquals(r, GameRules.equipSkill(r, id, basic.id, PetSkillsCatalog.MANUAL_SLOT))
        // Al aprender un cono (cualquier mascota), se desbloquea.
        val pet = r.active!!
        val learned = r.replace(pet.copy(progression = pet.progression.copy(learnedSkillIds = pet.progression.learnedSkillIds + fire[3].id)))
        assertTrue(GameRules.isManualSlotUnlocked(learned))
        assertEquals(fire[3].id, GameRules.equipSkill(learned, id, fire[3].id, PetSkillsCatalog.MANUAL_SLOT).byId(id)!!.progression.manualSkillId)
        // En el modo de pruebas, desbloqueada desde el principio.
        assertTrue(GameRules.isManualSlotUnlocked(GameRules.setGameMode(r, GameMode.test)))
    }

    @Test fun aChickOnlyGrowsIntoUnlockedSpecies() {
        val normal = GameRules.setGameMode(inGrassland, GameMode.normal)
        val start = GameRules.unlockedSpecies(normal)
        val grown = (0 until 500).map { GrowthRules.adultFor(Biome.grassland, mapOf(Food.insects to 10), Random(it), start) }.toSet()
        assertTrue(grown.isNotEmpty() && grown.all { it in start }, "$grown")
        // En el modo de pruebas, todas.
        assertEquals(PetSpecies.adults.toSet(), GameRules.unlockedSpecies(GameRules.setGameMode(inGrassland, GameMode.test)))
        assertTrue(PetSpecies.littleOwl in GameRules.unlockedSpecies(normal.copy(purchasedSpecies = listOf(PetSpecies.littleOwl))))
    }

    @Test fun autoAndManualCanBeSwapped() {
        val r = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val id = r.active!!.id
        val fire = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.fire }.filter { !PetSkillsCatalog.isPassive(it) }
        fun p(state: GameStateEntity) = state.byId(id)!!.progression
        var state = GameRules.equipSkill(r, id, fire[3].id, PetSkillsCatalog.AUTO_SLOT)
        // Con el manual vacío no hay nada que intercambiar.
        assertEquals(state, GameRules.swapActiveSlots(state, id))
        state = GameRules.equipSkill(state, id, fire[4].id, PetSkillsCatalog.MANUAL_SLOT)
        val swapped = GameRules.swapActiveSlots(state, id)
        assertEquals(fire[4].id, p(swapped).autoSkillId)
        assertEquals(fire[3].id, p(swapped).manualSkillId)
    }

    @Test fun twoSkillsOfTheSameLevelCanBeEquipped() {
        val r = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val id = r.active!!.id
        val fire = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.fire }.filter { !PetSkillsCatalog.isPassive(it) }
        val air = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.air }.filter { !PetSkillsCatalog.isPassive(it) }
        fun p(state: GameStateEntity) = state.byId(id)!!.progression
        // Una de nivel 2 en cada hueco: caben las dos.
        var state = GameRules.equipSkill(r, id, fire[1].id, PetSkillsCatalog.AUTO_SLOT)
        state = GameRules.equipSkill(state, id, air[1].id, PetSkillsCatalog.MANUAL_SLOT)
        assertEquals(fire[1].id, p(state).autoSkillId)
        assertEquals(air[1].id, p(state).manualSkillId)
        // Una básica de otro elemento en el manual, con el automático vacío (que lanza la básica propia), también.
        val basics = GameRules.equipSkill(GameRules.unequipSlot(state, id, PetSkillsCatalog.AUTO_SLOT), id, air[0].id, PetSkillsCatalog.MANUAL_SLOT)
        assertEquals(air[0].id, p(basics).manualSkillId)
        // Las partidas guardadas con dos del mismo nivel las conservan, y en el duelo salen las dos.
        val kept = GameRules.migrate(state).byId(id)!!
        assertEquals(air[1].id, kept.progression.manualSkillId)
        assertEquals(air[1], DuelSetup.player(kept, state).manualSkill)
    }

    @Test fun oldSavesPutTheirSkillsInTheSlotOfTheirColumn() {
        val row = PetSkillsCatalog.combatGrid.first { it.first().element == PetSpecies.magpie.element }
        val area = PetSkillsCatalog.skillAt(row, SkillRange.area)!!
        val short = PetSkillsCatalog.skillAt(row, SkillRange.short)!!
        val long = PetSkillsCatalog.skillAt(row, SkillRange.long)!!
        val halo = PetSkillsCatalog.skillAt(row, SkillRange.defensive)!!
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "m").let {
            it.copy(progression = it.progression.copy(equippedSkillIds = listOf(area.id, short.id, halo.id, long.id), autoSkillId = null))
        }
        val migrated = GameRules.migrate(inGrassland.copy(pets = listOf(magpie))).byId("m")!!.progression
        assertEquals(short.id, migrated.autoSkillId)
        assertEquals(area.id, migrated.manualSkillId)
        // El halo, al hueco pasivo.
        assertEquals(halo.id, migrated.passiveSkillId)
        assertTrue(migrated.equippedSkillIds.isEmpty())
    }

    @Test fun passivesOnlyGoInThePassiveSlotAndPetsAreBornWithoutAny() {
        val r = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val id = r.active!!.id
        fun p(state: GameStateEntity) = state.byId(id)!!.progression
        // Sin nada equipado, sin pasiva: no vienen de base (se aprenden en la campaña).
        assertNull(PetSkillsCatalog.passiveSkillFor(p(r)))
        assertFalse(PetSkillsCatalog.knows(p(r), PetSkillsCatalog.fireEmbers))
        assertNull(DuelSetup.player(r.byId(id)!!, r).passiveSkill)
        // Un halo va al hueco pasivo (sin decir hueco) y no cabe en los de activas.
        var state = GameRules.equipSkill(r, id, PetSkillsCatalog.torch.id)
        assertEquals(PetSkillsCatalog.torch.id, p(state).passiveSkillId)
        assertEquals(PetSkillsCatalog.PASSIVE_SLOT, PetSkillsCatalog.equippedSlot(p(state), PetSkillsCatalog.torch))
        assertEquals(state, GameRules.equipSkill(state, id, PetSkillsCatalog.torch.id, PetSkillsCatalog.AUTO_SLOT))
        assertEquals(state, GameRules.equipSkill(state, id, PetSkillsCatalog.fireTongues.id, PetSkillsCatalog.PASSIVE_SLOT))
        // Las pasivas no cuentan para la regla de una activa por nivel.
        state = GameRules.equipSkill(state, id, PetSkillsCatalog.fireTongues.id)
        assertEquals(PetSkillsCatalog.fireTongues, PetSkillsCatalog.autoSkillFor(p(state)))
        assertEquals(PetSkillsCatalog.torch, DuelSetup.player(state.byId(id)!!, state).passiveSkill)
        // Quitarla: se queda sin pasiva.
        state = GameRules.unequipSlot(state, id, PetSkillsCatalog.PASSIVE_SLOT)
        assertNull(p(state).passiveSkillId)
        assertNull(PetSkillsCatalog.passiveSkillFor(p(state)))
    }

    @Test fun inTheNormalGameSavesLoseTheTouchPassiveTheyWereBornWith() {
        val kestrel = PetEntity.newborn("Fuego", PetSpecies.kestrel, now, id = "k").let {
            it.copy(progression = it.progression.copy(passiveSkillId = PetSkillsCatalog.fireEmbers.id))
        }
        val normal = GameRules.migrate(inGrassland.copy(pets = listOf(kestrel), gameMode = GameMode.normal)).byId("k")!!.progression
        assertNull(normal.passiveSkillId, "no la ha aprendido")
        val learned = kestrel.copy(progression = kestrel.progression.copy(learnedSkillIds = listOf(PetSkillsCatalog.fireEmbers.id)))
        val kept = GameRules.migrate(inGrassland.copy(pets = listOf(learned), gameMode = GameMode.normal)).byId("k")!!.progression
        assertEquals(PetSkillsCatalog.fireEmbers.id, kept.passiveSkillId)
    }

    @Test fun savesFromBeforeThePassiveSlotMoveTheirHaloToIt() {
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "m").let {
            it.copy(progression = it.progression.copy(autoSkillId = PetSkillsCatalog.petrify.id, manualSkillId = PetSkillsCatalog.runeCircle.id))
        }
        val migrated = GameRules.migrate(inGrassland.copy(pets = listOf(magpie))).byId("m")!!.progression
        assertEquals(PetSkillsCatalog.petrify.id, migrated.passiveSkillId)
        assertEquals(PetSkillsCatalog.basicAttackFor(migrated).id, migrated.autoSkillId, "en el hueco libre, su básica")
        assertEquals(PetSkillsCatalog.runeCircle.id, migrated.manualSkillId)
    }

    @Test fun inTheTestModePetsAlwaysHaveTheirNeedsAtMax() {
        val r = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val id = r.active!!.id
        val tired = GameRules.updateNeeds(r, id) { it.copy(satiety = 10.0, energy = 20.0, hygiene = 5.0, happiness = 30.0) }
        val test = GameRules.withTestNeeds(GameRules.setGameMode(tired, GameMode.test)).byId(id)!!.needs
        assertEquals(PetNeedsBalance.MAX_STAT, test.satiety)
        assertEquals(PetNeedsBalance.MAX_STAT, test.energy)
        assertEquals(PetNeedsBalance.MAX_STAT, test.hygiene)
        assertEquals(PetNeedsBalance.MAX_STAT, test.happiness)
        // En la partida normal no cambia nada.
        val normal = GameRules.setGameMode(tired, GameMode.normal)
        assertEquals(normal, GameRules.withTestNeeds(normal))
    }

    @Test fun oldSavesWithASingleEquippedSkillKeepItInTheFirstSlot() {
        val stone = PetSkillsCatalog.stone
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "m").let {
            it.copy(progression = it.progression.copy(equippedSkillId = stone.id, autoSkillId = null))
        }
        val migrated = GameRules.migrate(inGrassland.copy(pets = listOf(magpie))).byId("m")!!.progression
        assertEquals(stone.id, migrated.autoSkillId)
        assertEquals(null, migrated.equippedSkillId)
    }

    @Test fun everyDuelGivesGoldMoreForAWin() {
        assertEquals(10, GameRules.duelGold(won = true))
        assertEquals(5, GameRules.duelGold(won = false))
        val r = inGrassland
        assertEquals(r.gold + 10, GameRules.awardGold(r, GameRules.duelGold(won = true)).gold)
    }

    @Test fun everySpeciesHasDietAndEveryFoodHasSpecies() {
        for (s in PetSpecies.entries) assertTrue(s.diet.isNotEmpty(), s.name)
        assertEquals(Food.shop.toSet(), PetSpecies.adults.flatMap { it.diet }.toSet())
    }

    @Test fun foodIsAlwaysEatenButOnlyItsOwnFoodSatiates() {
        val diet = PetSpecies.whiteDove.diet
        val hungry = PetNeedsEntity.initial(now).copy(satiety = 20.0)
        // Su comida con hambre: sacia.
        val (good, eaten) = PetNeedsRules.offerFood(hungry, Food.seeds, diet)
        assertEquals(FeedResult.eaten, eaten)
        assertTrue(good.satiety > hungry.satiety)
        // Comida que no es de su dieta: se la come, pero no sacia.
        val (bad, disliked) = PetNeedsRules.offerFood(hungry, Food.carrion, diet)
        assertEquals(FeedResult.disliked, disliked)
        assertEquals(hungry, bad)
        // Su comida sin hambre: sacia igual.
        val full = hungry.copy(satiety = 70.0 + 20.0)
        val (over, overate) = PetNeedsRules.offerFood(full, Food.seeds, diet)
        assertEquals(FeedResult.overate, overate)
        assertTrue(over.satiety > full.satiety)
        // Dormida no come.
        val asleep = hungry.copy(isSleeping = true)
        assertEquals(asleep to null, PetNeedsRules.offerFood(asleep, Food.seeds, diet))
    }

    @Test fun theDayHasFourSixHourPhasesByLocalTime() {
        val hour = 3_600_000L
        val midnightUtc = 1_767_225_600_000L // 2026-01-01T00:00Z
        assertEquals(0, DayCycle.hourOf(midnightUtc, 0))
        assertEquals(1, DayCycle.hourOf(midnightUtc, 1 * 3_600_000)) // UTC+1
        assertEquals(23, DayCycle.hourOf(midnightUtc, -1 * 3_600_000)) // UTC-1
        assertEquals(14, DayCycle.hourOf(midnightUtc + 14 * hour, 0))
        val expected = mapOf(
            0 to DayPhase.night, 5 to DayPhase.night,
            6 to DayPhase.morning, 11 to DayPhase.morning,
            12 to DayPhase.midday, 17 to DayPhase.midday,
            18 to DayPhase.evening, 23 to DayPhase.evening,
        )
        for ((h, phase) in expected) assertEquals(phase, DayCycle.phaseOfHour(h), "hora $h")
    }

    @Test fun everyStoredNeedDecaysOverTimeAtItsOwnPace() {
        val full = PetNeedsEntity(
            satiety = 100.0, energy = 100.0, happiness = 100.0, hygiene = 100.0, lastUpdatedAt = now,
        )
        val n = PetNeedsRules.advanceTo(full, now + 3_600_000L)
        assertEquals(100 - PetNeedsBalance.SATIETY_DECAY_PER_HOUR, n.satiety, 1e-6)
        // La energía no baja sola en su horario de estar despierta (SleepRules).
        assertEquals(100.0, n.energy, 1e-6)
        assertEquals(100 - PetNeedsBalance.HAPPINESS_DECAY_PER_HOUR, n.happiness, 1e-6)
        assertEquals(100 - PetNeedsBalance.HYGIENE_DECAY_PER_HOUR, n.hygiene, 1e-6)
    }

    @Test fun combatStatsAreTheirTotalScaledByTheirNeeds() {
        val base = PetEntity.newborn("A", PetSpecies.crow, now)
        fun pet(level: Int = 2, needs: PetNeedsEntity.() -> PetNeedsEntity = { this }) =
            base.copy(
                progression = base.progression.copy(level = level),
                needs = base.needs.copy(satiety = 100.0, energy = 100.0, happiness = 100.0, hygiene = 100.0).needs(),
            )
        // Todo al máximo: rinde el total.
        val full = PetCombatStatsRules.statsFor(pet())
        // El daño total no depende del nivel.
        assertEquals(PetCombatBalance.BASE_DAMAGE, full.maxDamage, 1e-9)
        assertEquals(full.maxDamage, PetCombatStatsRules.statsFor(pet(level = 9)).maxDamage, 1e-9)
        assertEquals(full.maxDamage, full.damage, 1e-9)
        assertEquals(full.maxAttacksPerSecond, full.attacksPerSecond, 1e-9)
        assertEquals(100.0, full.confidence, 1e-9)
        // Daño: hambre (cuenta doble) y aseo (a medias con la confianza).
        val hungry = PetCombatStatsRules.statsFor(pet { copy(satiety = 40.0, hygiene = 70.0) })
        assertEquals(PetCombatBalance.BASE_DAMAGE * (2 * 40 + 70) / 300, hungry.damage, 1e-9)
        // Velocidad: descanso resta 0,5 % por punto que falta (el clima, 0,33 %, siempre lleno).
        val slow = PetCombatStatsRules.statsFor(pet { copy(energy = 50.0) })
        assertEquals(full.maxAttacksPerSecond * (1 - 0.5 * 0.5), slow.attacksPerSecond, 1e-9)
        // Sin energía no hay corte: ataca a la mitad de velocidad.
        val spent = PetCombatStatsRules.statsFor(pet { copy(energy = 0.0) })
        assertEquals(full.maxAttacksPerSecond * 0.5, spent.attacksPerSecond, 1e-9)
        assertFalse(spent.exhausted)
        // Confianza: ánimo (cuenta doble) y aseo (la socialización no cuenta); es la probabilidad de acertar.
        val lonely = PetCombatStatsRules.statsFor(pet { copy(happiness = 70.0, hygiene = 80.0) })
        assertEquals((2 * 70.0 + 80) / 3, lonely.confidence, 1e-9)
        assertEquals(lonely.confidence / 100, lonely.hitChance, 1e-9)
        // Rango: fijo por especie, no depende de las necesidades.
        assertEquals(full.range, lonely.range)
        assertEquals(PetCombatBalance.range(PetSpecies.crow), full.range)
    }

    @Test fun rangeGrowsWithTheSizeOfTheSpecies() {
        val r = { s: PetSpecies -> PetCombatBalance.range(s) }
        assertTrue(r(PetSpecies.crow) > r(PetSpecies.kestrel))
        assertTrue(r(PetSpecies.kestrel) > r(PetSpecies.beeEater))
        assertEquals(r(PetSpecies.crow), PetCombatStatsRules.maxRange)
        assertEquals(PetCombatBalance.range(PetSpecies.wagtail), PetSpecies.adults.minOf { r(it) })
    }

    @Test fun cleaningAndFoodMoveTheirOwnNeeds() {
        val pet = PetNeedsEntity.initial(now).copy(hygiene = 50.0)
        // Limpieza: solo el aseo.
        val cleaned = PetNeedsRules.clean(pet)
        assertEquals(PetNeedsBalance.MAX_STAT, cleaned.hygiene)
        assertEquals(pet.copy(hygiene = cleaned.hygiene), cleaned)
        // Limpia del todo, no hace falta.
        assertFalse(PetNeedsRules.canClean(pet.copy(hygiene = 100.0)))
        // Comer no ensucia.
        val hungry = pet.copy(satiety = 20.0)
        assertEquals(hungry.hygiene, PetNeedsRules.offerFood(hungry, Food.seeds, PetSpecies.whiteDove.diet).first.hygiene)
        assertEquals(hungry.hygiene, PetNeedsRules.offerFood(hungry, Food.carrion, PetSpecies.whiteDove.diet).first.hygiene)
    }

    @Test fun socializationDependsOnWhoLivesInTheBiome() {
        var g = hatch(inGrassland, "Kai")
        val kai = g.active!!.id
        assertEquals(0.0, PetDerivedNeeds.socialization(g.byId(kai)!!, g)) // sola
        val crow = PetEntity.newborn("Cuervo", PetSpecies.crow, now, id = "crow", biome = Biome.grassland)
        g = g.copy(pets = g.pets + crow)
        assertEquals(50.0, PetDerivedNeeds.socialization(g.byId(kai)!!, g)) // otra especie
        g = hatch(g, "Luz") // otro polluelo
        assertEquals(100.0, PetDerivedNeeds.socialization(g.byId(kai)!!, g)) // misma especie
    }

    @Test fun everySpeciesHasBiomesAndEveryBiomeHasSpecies() {
        for (s in PetSpecies.entries) assertTrue(s.biomes.isNotEmpty(), s.name)
        val covered = PetSpecies.adults.flatMap { it.biomes }.toSet()
        assertEquals(Biome.entries.toSet(), covered)
    }

    @Test fun everyElementHasASpeciesOfEachRarity() {
        for (element in PetElement.entries) for (rarity in 1..5) {
            val species = PetSpecies.adults.filter { it.element == element && it.rarity == rarity }
            assertTrue(species.isNotEmpty(), "$element ★$rarity")
            // Una sola legendaria por elemento.
            if (rarity == 5) assertEquals(1, species.size, "$element")
        }
        assertEquals(46, PetSpecies.adults.size)
    }

    @Test fun secondaryElementsReachOnlyTheActiveOfItsRarityAndNeverLevelSix() {
        for (s in PetSpecies.adults) {
            val p = PetProgressionEntity.forSpecies(s)
            for (skill in PetSkillsCatalog.combatSkills) {
                val level = skill.range!!.level
                val expected = when {
                    skill.element == s.element -> true
                    skill.element !in s.secondaryElements -> false
                    PetSkillsCatalog.isPassive(skill) -> true
                    else -> level <= s.rarity && level < 6
                }
                assertEquals(expected, PetSkillsCatalog.canEverUse(p, skill), "${s.name} ${skill.id}")
                // Aunque la tuviera aprendida, si pasa del tope no la conoce.
                if (!expected) assertFalse(PetSkillsCatalog.knows(p.copy(learnedSkillIds = listOf(skill.id)), skill))
                assertEquals(expected, DuelSetup.canUse(s, skill), "los rivales, con la misma regla")
            }
        }
    }

    @Test fun everySkillOfTheBookHasAStatusForEachPet() {
        // Gorrión: tierra y, de aire (secundario), solo hasta la activa 1.
        val sparrow = PetProgressionEntity.forSpecies(PetSpecies.sparrow)
        fun status(skill: PetSkillEntity, discovered: Set<PetSkillEntity>, mode: GameMode = GameMode.normal) = PetSkillsCatalog.statusFor(sparrow, skill, mode, discovered)
        val all = PetSkillsCatalog.combatSkills.toSet()
        assertEquals(SkillStatus.unlocked, status(PetSkillsCatalog.earthRock, emptySet()), "su básica")
        assertEquals(SkillStatus.undiscovered, status(PetSkillsCatalog.airGust, emptySet()))
        assertEquals(SkillStatus.locked, status(PetSkillsCatalog.airGust, all))
        assertEquals(SkillStatus.undiscoveredDisabled, status(PetSkillsCatalog.blizzard, emptySet()), "de su secundario, por encima de su tope")
        assertEquals(SkillStatus.disabled, status(PetSkillsCatalog.blizzard, all))
        assertEquals(SkillStatus.disabled, status(PetSkillsCatalog.fireBurn, all), "de otro elemento")
        // En el modo de pruebas, todas a la vista: apagadas las que nunca podría usar, pero se pueden equipar.
        assertEquals(SkillStatus.unlocked, status(PetSkillsCatalog.meteorShower, emptySet(), GameMode.test))
        assertEquals(SkillStatus.disabled, status(PetSkillsCatalog.tornado, emptySet(), GameMode.test))
        assertTrue(PetSkillsCatalog.canEquip(sparrow, PetSkillsCatalog.tornado, GameMode.test))
    }

    @Test fun savesLoseTheSecondarySkillsAboveTheirCapAndGetTheirPointsBack() {
        val sparrow = PetEntity.newborn("Pardo", PetSpecies.sparrow, now, id = "g").let {
            it.copy(
                progression = it.progression.copy(
                    learnedSkillIds = listOf(PetSkillsCatalog.airGust.id, PetSkillsCatalog.airCone.id),
                    autoSkillId = PetSkillsCatalog.airGust.id, manualSkillId = PetSkillsCatalog.airCone.id,
                    upgrades = mapOf(PetSkillsCatalog.airCone.id to listOf(SkillUpgrade.areaOfEffect)),
                ),
            )
        }
        val p = GameRules.migrate(inGrassland.copy(pets = listOf(sparrow), gameMode = GameMode.normal)).byId("g")!!.progression
        assertEquals(1, p.secondaryMaxLevel)
        assertEquals(PetSkillsCatalog.airGust.id, p.autoSkillId)
        assertNull(p.manualSkillId)
        assertEquals(1, p.skillPoints)
        assertTrue(p.upgrades.isEmpty())
    }

    @Test fun speciesTraits() {
        // Cada adulta: un elemento primario y uno secundario distinto; las épicas y las legendarias, dos.
        for (s in PetSpecies.adults) {
            assertEquals(if (s.rarity >= 4) 2 else 1, s.secondaryElements.size, s.name)
            assertEquals(s.secondaryElements.size + 1, (s.secondaryElements + s.element).toSet().size, s.name)
        }
        assertEquals(PetElement.fire, PetSpecies.kestrel.element)
        assertEquals(PetElement.electric, PetSpecies.blueJay.element)
        assertEquals(PetElement.blood, PetSpecies.crow.element)
        assertEquals(PetElement.water, PetSpecies.kingfisher.element)
        assertEquals(PetElement.darkness, PetSpecies.littleOwl.element)
        assertEquals(PetElement.electric, PetSpecies.swallow.element)
        assertEquals(PetElement.light, PetSpecies.wagtail.element)
        assertEquals(PetElement.light, PetSpecies.longTailedTit.element)
        assertEquals(PetElement.fire, PetSpecies.goldfinch.element)
        assertEquals(PetElement.air, PetSpecies.houseMartin.element)
        assertEquals(PetElement.air, PetSpecies.chiffchaff.element)
        assertEquals(PetElement.earth, PetSpecies.magpie.element)
        assertEquals(PetElement.air, PetSpecies.beeEater.element)
        assertEquals(PetElement.light, PetSpecies.whiteDove.element)
    }

    @Test fun progressionLevelsUpAndCaps() {
        assertEquals(listOf(10, 20, 100, 0), listOf(0, 1, 9, 10).map(PetProgression::xpToNextLevel))
        var s = PetProgressionEntity.forSpecies(PetSpecies.kestrel)
        var kills = 0
        while (!PetProgression.isMaxLevel(s)) {
            s = PetProgression.gainXp(s, 1); kills++
        }
        assertEquals(550, kills)
        assertEquals(s, PetProgression.gainXp(s, 5))
        val one = PetProgression.gainXp(PetProgressionEntity.forSpecies(PetSpecies.crow), 9)
        assertEquals(0 to 9, one.level to one.xp)
        val two = PetProgression.gainXp(one, 1)
        assertEquals(1 to 0, two.level to two.xp)
        // Cada nivel da un punto de habilidad: al máximo (10), 10 puntos.
        assertEquals(0, one.skillPoints)
        assertEquals(PetProgression.SKILL_POINTS_PER_LEVEL, two.skillPoints)
        assertEquals(PetProgression.MAX_LEVEL * PetProgression.SKILL_POINTS_PER_LEVEL, s.skillPoints)
    }

    @Test fun duelXpAndGoldDependOnCare() {
        val full = PetNeedsEntity(100.0, 100.0, 100.0, 100.0, lastUpdatedAt = now)
        // Experiencia proporcional al cuidado: × 1,5 con todo lleno, × 0,75 a la mitad, nada sin cuidar.
        assertEquals(15, PetCare.xpFor(10, full))
        val half = full.copy(satiety = 50.0, energy = 50.0, happiness = 50.0, hygiene = 50.0)
        assertEquals(8, PetCare.xpFor(10, half))
        val none = half.copy(satiety = 0.0, energy = 0.0, happiness = 0.0, hygiene = 0.0)
        assertEquals(0, PetCare.xpFor(10, none))
        // Bien cuidada: todas por encima de 70 (basta con que una no lo esté).
        assertTrue(PetCare.isWellCared(full))
        assertFalse(PetCare.isWellCared(full.copy(hygiene = 70.0)))
        // Oro: +50 % (redondeando hacia arriba) con todo el equipo bien cuidado.
        assertEquals(15, GameRules.duelGold(won = true, wellCaredTeam = true))
        assertEquals(8, GameRules.duelGold(won = false, wellCaredTeam = true))
        // En la partida: la ganadora sube de nivel y gana su punto de habilidad.
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val cared = GameRules.updateActiveNeeds(normal) { full.copy(lastUpdatedAt = it.lastUpdatedAt) }
        val (leveled, award) = GameRules.awardDuelXp(cared, id, 7)
        assertEquals(XpAward(11, 1), award) // 7 × 1,5 = 10,5 → 11: sube al nivel 1 (cuesta 10)
        assertEquals(1, leveled.byId(id)!!.progression.level)
        // El oro de más, solo si todo el equipo está bien cuidado (y solo en la partida normal).
        assertTrue(GameRules.wellCaredTeam(cared, listOf(id)))
        assertEquals(cared.gold + 15, GameRules.trainingOutcome(cared, listOf(id), won = true).gold)
        val test = cared.copy(gameMode = GameMode.test)
        assertFalse(GameRules.wellCaredTeam(test, listOf(id)))
    }

    @Test fun skillsCatalog() {
        val sk = { s: PetSpecies -> PetProgressionEntity.forSpecies(s) }
        assertEquals(PetSkillsCatalog.fireBurn, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.kestrel)))
        assertEquals(PetSkillsCatalog.waterSlow, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.kingfisher)))
        assertEquals(PetSkillsCatalog.airGust, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.beeEater)))
        assertEquals(PetSkillsCatalog.earthRock, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.magpie)))
        assertEquals(PetSkillsCatalog.bloodLeech, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.crow)))
        assertEquals(PetSkillsCatalog.darkShade, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.littleOwl)))
        assertEquals(PetSkillsCatalog.electricBolt, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.swallow)))
        assertEquals(PetSkillsCatalog.lightGlare, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.whiteDove)))
        assertEquals(BurnEffect(1.0, 3.0), PetSkillsCatalog.fireBurn.effect)

        // Las de su elemento, según el nivel al que se desbloquean.
        val early = PetSkillEntity("early", "Pronto", "", 0)
        val late = PetSkillEntity("late", "Tarde", "", 5)
        fun unlocked(k: PetProgressionEntity) = PetSkillsCatalog.unlockedFor(
            PetSpecies.crow, k, elementTable = mapOf(PetElement.blood to listOf(early, late)),
        ).map { it.id }
        assertEquals(listOf("early"), unlocked(sk(PetSpecies.crow)))
        assertEquals(listOf("early", "late"), unlocked(sk(PetSpecies.crow).copy(level = 5)))
        assertEquals(emptyList(), unlocked(sk(PetSpecies.magpie).copy(level = 10)))
    }

    @Test fun hatchingNeedsABiomeAndAValidUniqueName() {
        assertFalse(GameRules.canHatch(GameStateEntity.empty))
        assertFailsWith<IllegalArgumentException> { hatch(GameStateEntity.empty, "Kai") }
        val gameState = hatch(inGrassland, "  Kai  ")
        val kai = gameState.active!!
        assertEquals("Kai", kai.name)
        assertTrue(kai.species.isChick)
        assertEquals(Biome.grassland, kai.biome)
        assertEquals(PetNameError.empty, GameRules.validateName(gameState, "  "))
        assertEquals(PetNameError.taken, GameRules.validateName(gameState, "kai"))
        assertEquals(PetNameError.tooLong, GameRules.validateName(gameState, "x".repeat(GameRules.MAX_NAME_LENGTH + 1)))
        assertNull(GameRules.validateName(gameState, "Luna"))
        assertFailsWith<IllegalArgumentException> { hatch(gameState, "kai") }
    }

    @Test fun withoutANameThePetTakesItsSpeciesCommonNameNumberedIfTaken() {
        assertEquals("Mito", GameRules.defaultName(inGrassland, "Mito"))
        val one = hatch(inGrassland, GameRules.defaultName(inGrassland, "Mito"))
        assertEquals("Mito 2", GameRules.defaultName(one, "Mito"))
        val two = hatch(one, GameRules.defaultName(one, "Mito"))
        assertEquals("Mito 3", GameRules.defaultName(two, "Mito"))
        // El nombre común más largo cabe, con su número.
        val carpintero = hatch(inGrassland, GameRules.defaultName(inGrassland, "Pájaro carpintero"))
        assertEquals("Pájaro carpintero 2", GameRules.defaultName(carpintero, "Pájaro carpintero"))
    }

    @Test fun severalPetsShareTheGrassland() {
        var r = hatch(inGrassland, "Kai")
        r = hatch(r, "Luz")
        r = hatch(r, "Nieve")
        assertEquals(Biome.grassland, r.currentBiome)
        assertEquals(listOf("Kai", "Luz", "Nieve"), r.biomePets.map { it.name })
        // No hay otro bioma al que ir.
        assertEquals(r, GameRules.enterBiome(r, Biome.woodland))
    }

    @Test fun newGameStartsInTheFreeGrasslandWithAFreeEgg() {
        val r = GameStateEntity.newGame
        assertEquals(Biome.grassland, r.currentBiome)
        assertEquals(listOf(Biome.grassland), r.unlockedBiomes)
        // Algo de oro para las primeras comidas del primer polluelo.
        assertEquals(FoodBalance.STARTING_GOLD, r.gold)
        assertEquals(0, GameRules.eggPrice(r))
        assertTrue(GameRules.canHatch(r))
        assertEquals(FoodBalance.STARTING_GOLD, hatch(r, "Kai").gold)
        // Sin oro, tras el gratis no se puede comprar otro.
        val first = hatch(r.copy(gold = 0), "Kai")
        assertEquals(0, first.gold)
        assertEquals(GameRules.EGG_PRICE, GameRules.eggPrice(first))
        assertFalse(GameRules.canHatch(first))
        assertEquals(GameRules.EGG_PRICE, GameRules.goldMissingForEgg(first))
        assertFailsWith<IllegalArgumentException> { hatch(first, "Luz") }
        // Si las libera todas y se queda sin oro, el huevo vuelve a ser gratis.
        val alone = first.copy(pets = emptyList(), activeId = null)
        assertEquals(0, GameRules.eggPrice(alone))
        assertTrue(GameRules.canHatch(alone))
    }

    @Test fun noMoreThanFivePetsInABiome() {
        var r = inGrassland
        for (i in 1..GameRules.MAX_PETS) r = hatch(r, "P$i")
        assertEquals(GameRules.MAX_PETS, r.pets.size)
        // Llena: no se compran más huevos aunque haya oro.
        assertTrue(GameRules.isFull(r))
        assertFalse(GameRules.canHatch(r))
        assertFailsWith<IllegalArgumentException> { hatch(r, "Sexta") }
        // Liberando una, vuelve a caber.
        r = GameRules.release(r, r.pets.first().id)
        assertTrue(GameRules.canHatch(r))
    }

    @Test fun eggsCostGoldAndEveryBiomeCanBeBoughtAndVisited() {
        var r = hatch(GameStateEntity.newGame.copy(gold = 0), "Kai")
        r = GameRules.awardGold(r, 25)
        r = hatch(r, "Luz")
        assertEquals(15, r.gold)
        // Sin oro suficiente no se compra.
        assertFalse(GameRules.canBuyBiome(r, Biome.woodland))
        assertEquals(r, GameRules.buyBiome(r, Biome.woodland))
        assertEquals(r, GameRules.enterBiome(r, Biome.woodland), "sin comprar no se visita")
        // Con oro, cualquiera se compra y se visita, menos el de pago, que va con diamantes.
        r = GameRules.awardGold(r, 100)
        for (biome in Biome.entries - Biome.grassland - DiamondRules.premiumBiome) assertTrue(GameRules.canBuyBiome(r, biome))
        assertFalse(GameRules.canBuyBiome(r, DiamondRules.premiumBiome))
        val premium = GameRules.buyBiome(r.copy(diamonds = DiamondRules.PREMIUM_BIOME_PRICE), DiamondRules.premiumBiome)
        assertEquals(0, premium.diamonds)
        assertEquals(r.gold, premium.gold)
        assertTrue(premium.isUnlocked(DiamondRules.premiumBiome))
        val bought = GameRules.buyBiome(r, Biome.woodland)
        assertEquals(r.gold - GameRules.BIOME_PRICE, bought.gold)
        assertEquals(Biome.woodland, GameRules.enterBiome(bought, Biome.woodland).currentBiome)
        // Las partidas guardadas conservan el bioma de cada mascota.
        val old = GameStateEntity.empty.copy(
            pets = listOf(PetEntity.newborn("Kai", PetSpecies.crow, now, id = "kai", biome = Biome.coast)),
            activeId = "kai", currentBiome = Biome.coast, unlockedBiomes = listOf(Biome.grassland, Biome.coast),
        )
        val migrated = GameRules.migrate(old)
        assertEquals(Biome.coast, migrated.currentBiome)
        assertEquals(Biome.coast, migrated.pets.single().biome)
    }

    @Test fun inTestModeNothingCostsGoldAndEveryBiomeIsOpen() {
        // En el modo de pruebas no se guarda nada: todos los biomas abiertos, sin comprarlos (también el de pago).
        val test = GameStateEntity.newGame.copy(gameMode = GameMode.test)
        assertEquals(Biome.entries.toList(), Biome.entries.filter(test::isUnlocked))
        assertFalse(GameRules.canBuyBiome(test, Biome.coast))
        // Nada cuesta oro: tampoco los huevos (ya usado el gratis y con mascotas).
        val withPets = test.copy(freeEggUsed = true, gold = 0, pets = listOf(PetEntity.hatch("Kai", Biome.grassland, now = 0L, id = "kai")))
        assertEquals(0, GameRules.eggPrice(withPets))
        assertEquals(0, GameRules.goldMissingForEgg(withPets))
        val normal = GameStateEntity.newGame.copy(gameMode = GameMode.normal)
        assertEquals(listOf(Biome.grassland), Biome.entries.filter(normal::isUnlocked))
    }

    @Test fun savesWithRetiredBiomesMoveEachPetToABiomeOfItsSpecies() {
        val now = 0L
        // Una partida de antes, con biomas que ya no existen: el prado (una focha y un mirlo), la tundra y la montaña.
        val state = GameStateEntity.empty.copy(
            pets = listOf(
                PetEntity.newborn("Focha", PetSpecies.coot, now, id = "focha", biome = Biome.grassland),
                PetEntity.newborn("Mirlo", PetSpecies.blackbird, now, id = "mirlo", biome = Biome.grassland),
                PetEntity.newborn("Gaviota", PetSpecies.blackHeadedGull, now, id = "gaviota", biome = Biome.coast),
                PetEntity.newborn("Vencejo", PetSpecies.swift, now, id = "vencejo", biome = Biome.highlands),
            ),
            activeId = "focha", currentBiome = Biome.grassland, unlockedBiomes = listOf(Biome.grassland, Biome.coast),
        )
        val raw = LocalPetRepository.encode(state).replace("\"grassland\"", "\"meadow\"").replace("\"coast\"", "\"tundra\"")
            .replace("\"highlands\"", "\"mountain\"")
        val loaded = GameRules.migrate(assertNotNull(LocalPetRepository.decode(raw), "la partida antigua se sigue leyendo"))
        // El prado pasa a la pradera: el mirlo se queda ahí, pero la focha (del humedal, la ribera y los parques) se muda.
        assertEquals(Biome.wetland, loaded.byId("focha")!!.biome)
        assertEquals(Biome.grassland, loaded.byId("mirlo")!!.biome)
        // La tundra pasa a la costa, que también es de la gaviota.
        assertEquals(Biome.coast, loaded.byId("gaviota")!!.biome)
        // La montaña pasa a la alta montaña.
        assertEquals(Biome.highlands, loaded.byId("vencejo")!!.biome)
        assertEquals(Biome.grassland, loaded.currentBiome)
        assertTrue(Biome.wetland in loaded.unlockedBiomes, "el bioma al que se muda queda comprado")
    }

    @Test fun releasingRemovesThePetForGoodAndActivatesAnotherOfTheBiome() {
        var r = hatch(inGrassland, "Kai")
        val kai = r.active!!.id
        r = hatch(r, "Luz")
        val luz = r.active!!.id
        r = GameRules.release(r, luz)
        assertNull(r.byId(luz))
        assertEquals(kai, r.activeId)
        assertNull(GameRules.validateName(r, "Luz"))
        r = GameRules.release(r, kai)
        assertTrue(r.pets.isEmpty())
        assertNull(r.active)
        assertEquals(Biome.grassland, r.currentBiome)
    }

    @Test fun chickEatsAnythingAndGrowsWithTimeIntoABiomeSpeciesThatEatsItsFavourite() {
        val chick = hatch(inGrassland, "Kai")
        val (half, res) = feed(chick, Food.worms, 9)
        assertEquals(FeedResult.eaten, res)
        assertTrue(half.active!!.species.isChick)
        assertEquals(9, half.active!!.meals[Food.worms])
        // Comer ya no la hace crecer: crece con el tiempo. Al nacer se le pone la hora de crecer.
        val (timed, none) = GrowthRules.step(half, now, Random(1))
        assertTrue(none.isEmpty())
        assertEquals(now + GrowthRules.GROWTH_MS, timed.active!!.growsAt)
        assertTrue(GrowthRules.step(timed, now + GrowthRules.GROWTH_MS - 1, Random(1)).first.active!!.species.isChick)
        // Hacen falta las dos cosas: con el tiempo cumplido pero sin haber comido, no crece.
        val hungry = timed.copy(pets = timed.pets.map { it.copy(meals = emptyMap()) })
        assertTrue(GrowthRules.step(hungry, now + GrowthRules.GROWTH_MS * 3, Random(1)).first.active!!.species.isChick)
        val (grown, events) = GrowthRules.step(timed, now + GrowthRules.GROWTH_MS, Random(1))
        val adult = grown.active!!
        assertEquals(listOf<LifeEvent>(LifeEvent.Grew(adult.id, "Kai", adult.species)), events)
        assertFalse(adult.species.isChick)
        // Una especie de su bioma (el del polluelo) que come su comida favorita.
        assertTrue(half.active!!.biome in adult.biomes, adult.species.name)
        assertTrue(Food.worms in adult.diet, adult.species.name)
        assertEquals("Kai", adult.name)
        assertEquals(0, adult.progression.level)
        assertTrue(adult.meals.isEmpty())
    }

    @Test fun growthFavoursCommonSpecies() {
        // En la pradera, comiendo insectos: las comunes salen mucho más que las legendarias.
        val picks = (0 until 4000).map { GrowthRules.adultFor(Biome.grassland, mapOf(Food.insects to 10), Random(it)) }
        val common = picks.count { it.rarity == 1 }
        val legendary = picks.count { it.rarity == SpeciesRarity.MAX }
        assertTrue(common > 10 * legendary, "comunes $common, legendarias $legendary")
        assertTrue(legendary > 0, "pero alguna legendaria sale")
    }

    @Test fun growthTiesAndImpossibleDietsPickAtRandomWithinTheBiome() {
        // Empate gusanos/néctar en el bosque atlántico: solo encajan quienes comen gusanos (el cuervo, el
        // petirrojo, el mirlo y el cárabo; el abejaruco, que come néctar, no vive ahí).
        val tie = mapOf(Food.worms to 5, Food.nectar to 5)
        val woodlandWorms = setOf(PetSpecies.crow, PetSpecies.robin, PetSpecies.blackbird, PetSpecies.tawnyOwl)
        val seen = (0 until 2000).map { GrowthRules.adultFor(Biome.woodland, tie, Random(it)) }.toSet()
        assertEquals(woodlandWorms, seen)
        // Nadie en la costa come néctar: cualquiera de la costa.
        val coast = PetSpecies.adults.filter { Biome.coast in it.biomes }.toSet()
        val anyCoast = (0 until 4000).map { GrowthRules.adultFor(Biome.coast, mapOf(Food.nectar to 10), Random(it)) }.toSet()
        assertEquals(coast, anyCoast)
    }

    @Test fun retiredSpeciesAreMigratedToApprovedOnes() {
        val old = """{"v":1,"roster":{"pets":[{"id":"p-1","name":"Rojo","species":"cardinal",
            "status":{"satiety":80.0,"energy":100.0,"happiness":80.0,"hygiene":80.0,"lastUpdatedAt":1},
            "skills":{"element":"fire","type":"elemental"}}],"activeId":"p-1"}}"""
        assertEquals(PetSpecies.kestrel, LocalPetRepository.decode(old)!!.active!!.species)
        // El ánade real pasó a ser el zarapito.
        val mallard = old.replace("cardinal", "mallard").replace("\"fire\"", "\"water\"")
        assertEquals(PetSpecies.curlew, LocalPetRepository.decode(mallard)!!.active!!.species)
    }

    @Test fun renamedSkillsKeepTheirLearnedAndEquippedSlots() {
        // Dardo de sangre (blood_dart) pasó a ser Encanto carmesí (blood_charm).
        var gameState = withAdult(GameStateEntity.empty, PetSpecies.crow, "Kai")
        val pet = gameState.active!!
        gameState = gameState.copy(pets = listOf(pet.copy(progression = pet.progression.copy(autoSkillId = "blood_charm"))))
        val old = LocalPetRepository.encode(gameState).replace("\"blood_charm\"", "\"blood_dart\"")
        assertTrue(old.contains("\"blood_dart\""))
        assertEquals("blood_charm", LocalPetRepository.decode(old)!!.active!!.progression.autoSkillId)
    }

    @Test fun oldSavesWithoutBiomesAreMigrated() {
        val old = """{"v":1,"roster":{"pets":[{"id":"crow-1","name":"Kai","species":"crow",
            "status":{"satiety":80.0,"energy":100.0,"happiness":80.0,"hygiene":80.0,"lastUpdatedAt":1},
            "skills":{"element":"earth","type":"darkness"}}],"activeId":"crow-1"}}"""
        val gameState = GameRules.migrate(LocalPetRepository.decode(old)!!)
        assertEquals(PetSpecies.crow.biomes.first(), gameState.active!!.biome)
        assertEquals(gameState.active!!.biome, gameState.currentBiome)
        // Conserva sus biomas, la pradera es gratis y ya no le toca huevo gratis.
        assertTrue(gameState.isUnlocked(gameState.active!!.biome))
        assertTrue(gameState.isUnlocked(Biome.grassland))
        assertTrue(gameState.freeEggUsed)
    }

    @Test fun eachPetKeepsItsOwnLevelAndStatus() {
        var r = withAdult(GameStateEntity.empty, PetSpecies.crow, "Kai")
        val crow = r.active!!.id
        r = GameRules.awardXp(r, crow, 10)
        r = withAdult(r, PetSpecies.whiteDove, "Luz")
        assertEquals(0, r.active!!.progression.level)
        assertEquals(100.0, r.active!!.needs.energy)
        r = GameRules.updateNeeds(r, crow) { it.copy(energy = 96.0) }
        assertEquals(96.0, r.byId(crow)!!.needs.energy)
        r = GameRules.switchTo(r, crow)
        assertEquals(1, r.active!!.progression.level)
        assertEquals(96.0, r.active!!.needs.energy)
    }

    @Test fun timeIsAbsoluteAndCommonForEveryPet() {
        var r = withAdult(GameStateEntity.empty, PetSpecies.crow, "Kai")
        val kai = r.active!!.id
        r = withAdult(r, PetSpecies.whiteDove, "Luz") // Kai deja de estar seleccionada
        val later = now + 2 * 3_600_000L
        r = GameRules.advanceAll(r, later)
        // Las dos han vivido las mismas 2 horas, seleccionadas o no.
        for (pet in r.pets) {
            assertEquals(later, pet.needs.lastUpdatedAt)
            assertEquals(80.0 - 2 * PetNeedsBalance.SATIETY_DECAY_PER_HOUR, pet.needs.satiety, 1e-6)
        }
        // Volver a seleccionarla no le "devuelve" el tiempo.
        val before = r.byId(kai)!!.needs
        r = GameRules.switchTo(r, kai)
        assertEquals(before, r.active!!.needs)
    }

    /** Dos adultos de [species] en [biome], con todas sus necesidades al máximo. */
    private fun happyPair(species: PetSpecies = PetSpecies.crow, biome: Biome = Biome.grassland): GameStateEntity {
        val full = PetNeedsEntity(100.0, 100.0, 100.0, 100.0, lastUpdatedAt = now)
        val pets = listOf("Kai", "Luz").map { PetEntity.newborn(it, species, now, id = it, biome = biome).copy(needs = full) }
        return GameStateEntity.newGame.copy(pets = pets, activeId = "Kai", currentBiome = biome, unlockedBiomes = Biome.entries.toList())
    }

    @Test fun aSatisfiedPairOfTheSameSpeciesAlwaysLaysAnEgg() {
        val g = happyPair()
        assertTrue(g.pets.all { PetDerivedNeeds.satisfaction(it, g) > BreedingRules.SATISFACTION_TO_BREED })
        // Siempre ponen un huevo destinado a su especie.
        val (laid, events) = BreedingRules.step(g, now, today = 1)
        val egg = laid.pets.single { it.isEgg }
        assertEquals(listOf<LifeEvent>(LifeEvent.EggLaid("Kai" to "Luz", egg.name)), events)
        assertEquals("Cría 1", egg.name)
        assertEquals(PetSpecies.crow, egg.destinedSpecies)
        assertEquals(now + BreedingRules.EGG_HATCH_MS, egg.hatchesAt)
        assertEquals(Biome.grassland, egg.biome)
        // Con una cría por crecer no ponen otro, ni el mismo día ni al siguiente (cuando ya ha eclosionado).
        val (again, none) = BreedingRules.step(laid, now + 60_000, today = 1)
        assertTrue(none.isEmpty())
        assertEquals(1, again.pets.count { it.isEgg })
        val (tomorrow, next) = BreedingRules.step(again, now + 86_400_000, today = 2)
        assertEquals(listOf<LifeEvent>(LifeEvent.Hatched("Cría 1")), next)
        assertEquals(3, tomorrow.pets.size)
    }

    @Test fun noEggWithoutSatisfactionOrWithoutLivingTogether() {
        // Uno de los dos por debajo del 90%: ni lo intentan.
        val g = happyPair()
        val sad = g.replace(g.byId("Luz")!!.let { it.copy(needs = it.needs.copy(satiety = 0.0, happiness = 0.0)) })
        val (r1, e1) = BreedingRules.step(sad, now, today = 1)
        assertTrue(e1.isEmpty())
        assertTrue(r1.pets.all { it.lastBreedingDay == -1L })
        // En biomas distintos no forman pareja.
        val apart = g.replace(g.byId("Luz")!!.copy(biome = Biome.coast))
        assertTrue(BreedingRules.step(apart, now, today = 1).second.isEmpty())
        // Especies distintas, tampoco.
        val mixed = g.replace(g.byId("Luz")!!.copy(species = PetSpecies.magpie))
        assertTrue(BreedingRules.step(mixed, now, today = 1).second.isEmpty())
    }

    @Test fun eggsHatchIntoChicksThatGrowIntoTheirParentsSpecies() {
        val (laid, _) = BreedingRules.step(happyPair(), now, today = 1)
        val eggId = laid.pets.single { it.isEgg }.id
        // Un huevo no se puede seleccionar.
        assertEquals(laid, GameRules.switchTo(laid, eggId))
        // Aún no.
        val (early, noEvents) = BreedingRules.step(laid, now + BreedingRules.EGG_HATCH_MS - 1, today = 1)
        assertTrue(noEvents.isEmpty())
        assertTrue(early.byId(eggId)!!.isEgg)
        // Pasado su tiempo, eclosiona en un polluelo.
        val hatchTime = now + BreedingRules.EGG_HATCH_MS
        val (hatched, events) = BreedingRules.step(laid, hatchTime, today = 1)
        val chick = hatched.byId(eggId)!!
        assertEquals(listOf<LifeEvent>(LifeEvent.Hatched("Cría 1")), events)
        assertFalse(chick.isEgg)
        assertTrue(chick.species.isChick)
        // Coma lo que coma (néctar, que un cuervo ni come), crece a cuervo como sus padres.
        var r = GameRules.switchTo(hatched, eggId)
        repeat(10) {
            r = GameRules.updateActiveNeeds(r) { it.copy(satiety = 0.0) }
            r = GameRules.feedActive(r, Food.nectar, Random(7)).first
        }
        r = GrowthRules.step(r, hatchTime, Random(7)).first
        r = GrowthRules.step(r, hatchTime + GrowthRules.GROWTH_MS, Random(7)).first
        assertEquals(PetSpecies.crow, r.byId(eggId)!!.species)
        assertNull(r.byId(eggId)!!.destinedSpecies)
    }

    @Test fun rarityIsThatOfTheSpecies() {
        // Una legendaria por elemento primario, y todas las rarezas entre 1 y 5.
        for (element in PetElement.entries) {
            val ofElement = PetSpecies.adults.filter { it.element == element }
            assertEquals(1, ofElement.count { it.rarity == SpeciesRarity.MAX }, "una legendaria de $element")
            assertTrue(ofElement.any { it.rarity == SpeciesRarity.MIN }, "alguna común de $element")
        }
        assertTrue(PetSpecies.adults.all { it.rarity in SpeciesRarity.MIN..SpeciesRarity.MAX })
        // La mascota toma la de su especie; el polluelo comprado, común.
        assertEquals(5, PetEntity.newborn("Fla", PetSpecies.flamingo, now).tier)
        assertEquals(1, GameRules.hatch(GameStateEntity.newGame, "Kai", now).active!!.tier)
    }

    @Test fun inTestModeTheEggCanBeOfAnyAdultSpecies() {
        val test = GameStateEntity.newGame.copy(gameMode = GameMode.test)
        val owl = GameRules.hatch(test, "Kai", now, species = PetSpecies.tawnyOwl).active!!
        assertEquals(PetSpecies.tawnyOwl, owl.species)
        assertEquals(test.currentBiome, owl.biome) // nace en el bioma actual, aunque no sea el suyo
        assertEquals(PetSpecies.chick, GameRules.hatch(test, "Kai", now).active!!.species)
        // En la partida normal la especie elegida se ignora: siempre polluelo.
        val normal = GameStateEntity.newGame.copy(gameMode = GameMode.normal)
        assertEquals(PetSpecies.chick, GameRules.hatch(normal, "Kai", now, species = PetSpecies.tawnyOwl).active!!.species)
    }

    @Test fun anEggOfALegendaryPairIsLegendary() {
        val pair = happyPair(PetSpecies.redKite)
        val egg = BreedingRules.step(pair, now, today = 1).first.pets.single { it.isEgg }
        assertEquals(PetSpecies.redKite.rarity, egg.tier)
    }

    @Test fun repositoryRoundTrips() = runTest {
        val repo = LocalPetRepository(InMemoryKeyValueStore())
        assertNull(repo.load())
        val gameState = hatch(inGrassland, "Luz")
        repo.save(gameState)
        assertEquals(gameState, repo.load())
        assertNull(LocalPetRepository.decode("{not json"))
        assertNull(LocalPetRepository.decode("""{"v":99,"roster":{}}"""))
        assertTrue(LocalPetRepository.encode(gameState).contains("\"status\""))
    }
}
