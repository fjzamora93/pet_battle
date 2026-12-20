package com.petbattle.shared_features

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
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgradeTree
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GameStateAndSkillsTest {
    private val now = 1_767_268_800_000L
    /** Partida nueva con oro de sobra y el bosque comprado, situada en el bosque. */
    /** Una partida nueva (en la pradera, el único bioma jugable de momento) con oro de sobra. */
    private val inGrassland = GameStateEntity.newGame.copy(gold = 1_000)
    private fun hatch(r: GameStateEntity, n: String) = GameRules.hatch(r, n, now)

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

    @Test fun restingInBattleRecoversEnergyUpToTheCap() {
        val r = withAdult(inGrassland, PetSpecies.whiteDove, "Una")
        val tired = GameRules.updateNeeds(r, "Una-id") { it.copy(energy = 50.0) }
        assertEquals(60.0, GameRules.restInBattle(tired, "Una-id", 10.0, cap = 80.0).byId("Una-id")!!.needs.energy)
        assertEquals(80.0, GameRules.restInBattle(tired, "Una-id", 100.0, cap = 80.0).byId("Una-id")!!.needs.energy)
        // Por encima del tope no recupera (ni baja).
        val full = GameRules.updateNeeds(r, "Una-id") { it.copy(energy = 90.0) }
        assertEquals(90.0, GameRules.restInBattle(full, "Una-id", 10.0, cap = 80.0).byId("Una-id")!!.needs.energy)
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
            it.copy(progression = it.progression.copy(element = PetElement.air, equippedSkillId = zephyr.id))
        }
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "m").let {
            it.copy(progression = it.progression.copy(equippedSkillId = stone.id))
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
        assertEquals(listOf(PetSkillsCatalog.byElement.getValue(element).first()), PetSkillsCatalog.attacksFor(pet.progression))
        val equipped = GameRules.equipSkill(r, pet.id, own.id)
        assertEquals(own.id, equipped.byId(pet.id)!!.progression.autoSkillId)
        assertEquals(listOf(own), PetSkillsCatalog.attacksFor(equipped.byId(pet.id)!!.progression))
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
        val tired = GameRules.updateActiveNeeds(r) { it.copy(satiety = 50.0, energy = 50.0, happiness = 50.0, hygiene = 50.0, plumage = 50.0, beakAndClaws = 50.0) }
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
        // El recorrido: el primer jefe y, antes de cada uno de los siguientes, dos intermedios.
        val nodes = CampaignCatalog.nodes
        assertEquals(CampaignCatalog.levels.size * 3 - 2, nodes.size)
        assertTrue(nodes[0].isBoss)
        assertEquals(listOf(false, false, true), nodes.subList(1, 4).map { it.isBoss })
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
        // Los dos intermedios: nada que aprender (ni puntos de habilidad: se ganan al subir de nivel).
        r = first
        for (node in 1..2) {
            val (next, learner) = GameRules.campaignOutcome(r, node, won = true, fought = listOf(swallow), winnerId = swallow)
            assertNull(learner)
            assertEquals(node + 1, next.campaignProgress)
            r = next
        }
        assertEquals(0, r.byId(swallow)!!.progression.skillPoints)
        // Jefe 2 (Viento a favor, nivel 1 del aire: Viento a favor o Ráfaga). Las dos podrían (el aire es
        // secundario de ambas y no saben ninguna); aprende solo una, la ganadora, una de las dos al azar.
        val air = listOf(PetSkillsCatalog.airTailwind, PetSkillsCatalog.airGust)
        val (second, learner) = GameRules.campaignOutcome(r, 3, won = true, fought = listOf(kestrel, swallow), winnerId = swallow, random = Random(1))
        assertEquals(swallow, learner!!.pet.id)
        assertTrue(learner.skill in air)
        assertTrue(air.none { PetSkillsCatalog.knows(second.byId(kestrel)!!.progression, it) })
        // Repetirlo: la golondrina aprende la que le falta.
        val (third, rest) = GameRules.campaignOutcome(second, 3, won = true, fought = listOf(swallow, kestrel), winnerId = swallow)
        assertEquals(swallow, rest!!.pet.id)
        assertEquals((air - learner.skill).single(), rest.skill)
        // Y otra vez: la golondrina ya sabe las dos, así que aprende el cernícalo.
        val (again, other) = GameRules.campaignOutcome(third, 3, won = true, fought = listOf(swallow, kestrel), winnerId = swallow)
        assertEquals(kestrel, other!!.pet.id)
        assertEquals(4, again.campaignProgress, "repetir no hace retroceder")
        // Solo las que han luchado: si el cernícalo no salió, no la aprende.
        val (_, onlyFought) = GameRules.campaignOutcome(r, 3, won = true, fought = listOf(swallow), winnerId = swallow)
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
                    skillUpgrades = mapOf(
                        fire[0].id to listOf(SkillUpgrade.speed, SkillUpgrade.bounce, SkillUpgrade.size),
                        fire[1].id to listOf(SkillUpgrade.range, SkillUpgrade.breaking),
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
            SkillUpgradeTree.upgradable(it) && f.upgrades[it.id].orEmpty().size < SkillUpgradeTree.levelsFor(it).size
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
                assertEquals(4, boss.level)
                assertEquals(DuelBalance.MAX_HEALTH, boss.health)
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
                assertTrue(used == points || (used < points && !roomLeft(boss)), "${skill.id}: $used")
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
                assertTrue(stageUsed == half || (stageUsed < half && !roomLeft(stage)), "intermedio ${skill.id}: $stageUsed")
            }
        }
    }

    @Test fun upgradesFollowTheTreeAndCostSkillPointsInANormalGame() {
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val burn = PetSkillsCatalog.fireBurn
        // Sin puntos, no.
        assertEquals(normal, GameRules.upgradeSkill(normal, id, burn.id, SkillUpgrade.speed))
        val rich = normal.replace(normal.byId(id)!!.let { it.copy(progression = it.progression.copy(skillPoints = 10)) })
        // Una opción que no es del nivel 1, no.
        assertEquals(rich, GameRules.upgradeSkill(rich, id, burn.id, SkillUpgrade.bounce))
        var state = GameRules.upgradeSkill(rich, id, burn.id, SkillUpgrade.speed)
        state = GameRules.upgradeSkill(state, id, burn.id, SkillUpgrade.bounce)
        state = GameRules.upgradeSkill(state, id, burn.id, SkillUpgrade.size)
        val p = state.byId(id)!!.progression
        assertEquals(listOf(SkillUpgrade.speed, SkillUpgrade.bounce, SkillUpgrade.size), p.skillUpgrades[burn.id])
        assertEquals(10 - 1 - 2 - 3, p.skillPoints)
        // Con los tres niveles comprados no hay más.
        assertEquals(state, GameRules.upgradeSkill(state, id, burn.id, SkillUpgrade.size))
        // Las que no son de proyectil no tienen árbol.
        assertTrue(!SkillUpgradeTree.upgradable(PetSkillsCatalog.torch))
        // En el modo de pruebas, gratis.
        val test = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.test)
        val free = GameRules.upgradeSkill(test, test.active!!.id, PetSkillsCatalog.fireTongues.id, SkillUpgrade.range)
        assertEquals(listOf(SkillUpgrade.range), free.active!!.progression.testSkillUpgrades[PetSkillsCatalog.fireTongues.id])
        assertTrue(free.active!!.progression.skillUpgrades.isEmpty(), "las de pruebas van aparte")
    }

    @Test fun obsoleteAuraUpgradesAreRemovedAndRefundedOnLoad() {
        // Partida con el árbol antiguo de las auras (placas y probabilidad: 1 + 2 + 3 puntos).
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val torch = PetSkillsCatalog.torch
        val old = listOf(SkillUpgrade.steadfast, SkillUpgrade.plate, SkillUpgrade.chance)
        val burn = PetSkillsCatalog.fireBurn
        val saved = normal.replace(normal.byId(id)!!.let {
            it.copy(progression = it.progression.copy(
                skillPoints = 2,
                skillUpgrades = mapOf(torch.id to old, burn.id to listOf(SkillUpgrade.size)),
                testSkillUpgrades = mapOf(torch.id to old),
            ))
        })
        val p = GameRules.migrate(saved).byId(id)!!.progression
        assertNull(p.skillUpgrades[torch.id], "se quitan las del aura")
        assertNull(p.testSkillUpgrades[torch.id])
        assertEquals(listOf(SkillUpgrade.size), p.skillUpgrades[burn.id], "las demás no se tocan")
        assertEquals(2 + 1 + 2 + 3, p.skillPoints, "y se devuelven sus puntos")
        // Una partida ya al día no cambia.
        assertEquals(GameRules.migrate(saved), GameRules.migrate(GameRules.migrate(saved)))
    }

    @Test fun resettingASkillRemovesItsUpgradesAndRefundsThePoints() {
        val normal = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.normal)
        val id = normal.active!!.id
        val burn = PetSkillsCatalog.fireBurn
        var state = normal.replace(normal.byId(id)!!.let { it.copy(progression = it.progression.copy(skillPoints = 4)) })
        state = GameRules.upgradeSkill(state, id, burn.id, SkillUpgrade.size)
        state = GameRules.upgradeSkill(state, id, burn.id, SkillUpgrade.speed)
        assertEquals(1, state.byId(id)!!.progression.skillPoints)
        // Reset: sin mejoras y con los 1 + 2 puntos de vuelta, para volver a asignarlos.
        state = GameRules.resetSkillUpgrades(state, id, burn.id)
        assertNull(state.byId(id)!!.progression.skillUpgrades[burn.id])
        assertEquals(4, state.byId(id)!!.progression.skillPoints)
        state = GameRules.upgradeSkill(state, id, burn.id, SkillUpgrade.speed)
        assertEquals(listOf(SkillUpgrade.speed), state.byId(id)!!.progression.skillUpgrades[burn.id])
        // Sin mejoras, no hace nada.
        assertEquals(normal, GameRules.resetSkillUpgrades(normal, id, burn.id))
        // En el modo de pruebas eran gratis: no devuelve nada.
        val test = GameRules.setGameMode(withAdult(inGrassland, PetSpecies.kestrel, "Fuego"), GameMode.test)
        val tid = test.active!!.id
        val upgraded = GameRules.upgradeSkill(test, tid, burn.id, SkillUpgrade.size)
        val reset = GameRules.resetSkillUpgrades(upgraded, tid, burn.id)
        assertNull(reset.byId(tid)!!.progression.testSkillUpgrades[burn.id])
        assertEquals(test.byId(tid)!!.progression.skillPoints, reset.byId(tid)!!.progression.skillPoints)
        // Cambiar de modo no mezcla las mejoras: las gratis no cuentan en la partida normal, y
        // volver al modo de pruebas las conserva.
        val backToNormal = GameRules.setGameMode(upgraded, GameMode.normal)
        assertTrue(backToNormal.byId(tid)!!.progression.skillUpgrades.isEmpty())
        assertEquals(normal, GameRules.resetSkillUpgrades(normal, id, burn.id))
        assertEquals(listOf(SkillUpgrade.size), GameRules.setGameMode(backToNormal, GameMode.test).byId(tid)!!.progression.testSkillUpgrades[burn.id])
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

    @Test fun onlyOneSkillOfEachLevelCanBeEquipped() {
        val r = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val id = r.active!!.id
        // Las activas de cada fila (0 básica, 1 corto, 2 cono, 3 largo...).
        val fire = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.fire }.filter { !PetSkillsCatalog.isPassive(it) }
        val air = PetSkillsCatalog.combatGrid.first { it.first().element == PetElement.air }.filter { !PetSkillsCatalog.isPassive(it) }
        fun p(state: GameStateEntity) = state.byId(id)!!.progression
        // Una de nivel 2 en cada hueco: la segunda quita a la primera.
        var state = GameRules.equipSkill(r, id, fire[1].id, PetSkillsCatalog.AUTO_SLOT)
        state = GameRules.equipSkill(state, id, air[1].id, PetSkillsCatalog.MANUAL_SLOT)
        assertNull(p(state).autoSkillId, "quita la otra de nivel 2")
        assertEquals(air[1].id, p(state).manualSkillId)
        // Una de nivel 1 (básica) de otro elemento en el manual no cabe con el automático vacío (lanza la básica)...
        assertEquals(state, GameRules.equipSkill(state, id, air[0].id, PetSkillsCatalog.MANUAL_SLOT))
        // ...pero su propia básica sí: es la misma, así que es una sola habilidad.
        val own = GameRules.equipSkill(state, id, fire[0].id, PetSkillsCatalog.MANUAL_SLOT)
        assertEquals(fire[0].id, p(own).manualSkillId)
        // Con otra de otro nivel en el automático, la de nivel 1 sí cabe en el manual.
        state = GameRules.equipSkill(state, id, fire[3].id, PetSkillsCatalog.AUTO_SLOT)
        state = GameRules.equipSkill(state, id, air[0].id, PetSkillsCatalog.MANUAL_SLOT)
        assertEquals(listOf(fire[3], air[0]), PetSkillsCatalog.equippedFor(p(state)))
        // Partidas con dos del mismo nivel: se queda la automática.
        val broken = state.replace(state.byId(id)!!.let { it.copy(progression = it.progression.copy(autoSkillId = fire[2].id, manualSkillId = air[2].id)) })
        val fixed = GameRules.migrate(broken).byId(id)!!.progression
        assertEquals(fire[2].id, fixed.autoSkillId)
        assertNull(fixed.manualSkillId)
        // En el duelo, nunca dos del mismo nivel.
        assertNull(DuelSetup.player(broken.byId(id)!!, broken).manualSkill)
    }

    @Test fun oldSavesPutTheirSkillsInTheSlotOfTheirColumn() {
        val row = PetSkillsCatalog.combatGrid.first { it.first().element == PetSpecies.magpie.element }
        val area = PetSkillsCatalog.skillAt(row, SkillRange.area)!!
        val short = PetSkillsCatalog.skillAt(row, SkillRange.short)!!
        val long = PetSkillsCatalog.skillAt(row, SkillRange.long)!!
        val halo = PetSkillsCatalog.skillAt(row, SkillRange.defensive)!!
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "m").let {
            it.copy(progression = it.progression.copy(equippedSkillIds = listOf(area.id, short.id, halo.id, long.id)))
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
        // Las pasivas no cuentan para la regla de una activa por nivel ni para el modo defensa.
        state = GameRules.equipSkill(state, id, PetSkillsCatalog.fireTongues.id)
        assertEquals(listOf(PetSkillsCatalog.fireTongues), PetSkillsCatalog.attacksFor(p(state)))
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
            it.copy(progression = it.progression.copy(autoSkillId = PetSkillsCatalog.petrify.id, manualSkillId = PetSkillsCatalog.bugs.id))
        }
        val migrated = GameRules.migrate(inGrassland.copy(pets = listOf(magpie))).byId("m")!!.progression
        assertEquals(PetSkillsCatalog.petrify.id, migrated.passiveSkillId)
        assertNull(migrated.autoSkillId)
        assertEquals(PetSkillsCatalog.bugs.id, migrated.manualSkillId)
    }

    @Test fun inTheTestModePetsAlwaysHaveTheirNeedsAtMax() {
        val r = withAdult(inGrassland, PetSpecies.kestrel, "Fuego")
        val id = r.active!!.id
        val tired = GameRules.updateNeeds(r, id) { it.copy(satiety = 10.0, energy = 20.0, hygiene = 5.0, plumage = 30.0) }
        val test = GameRules.withTestNeeds(GameRules.setGameMode(tired, GameMode.test)).byId(id)!!.needs
        assertEquals(PetNeedsBalance.MAX_STAT, test.satiety)
        assertEquals(PetNeedsBalance.MAX_STAT, test.energy)
        assertEquals(PetNeedsBalance.MAX_STAT, test.hygiene)
        assertEquals(PetNeedsBalance.MAX_STAT, test.plumage)
        // En la partida normal no cambia nada.
        val normal = GameRules.setGameMode(tired, GameMode.normal)
        assertEquals(normal, GameRules.withTestNeeds(normal))
    }

    @Test fun oldSavesWithASingleEquippedSkillKeepItInTheFirstSlot() {
        val stone = PetSkillsCatalog.stone
        val magpie = PetEntity.newborn("Urraca", PetSpecies.magpie, now, id = "m").let {
            it.copy(progression = it.progression.copy(equippedSkillId = stone.id))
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
        assertEquals(Food.entries.toSet(), PetSpecies.adults.flatMap { it.diet }.toSet())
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

    @Test fun atNightPetsRestWithoutFallingAsleep() {
        val tired = PetNeedsEntity.initial(now).copy(energy = 10.0)
        val later = now + 60_000L
        val day = PetNeedsRules.advanceTo(tired, later, isNight = { false })
        val night = PetNeedsRules.advanceTo(tired, later, isNight = { true })
        assertTrue(day.energy < 10.0) // de día el descanso no se recupera: baja poco a poco
        assertTrue(night.energy > 10.0) // de noche descansa...
        assertFalse(night.isSleeping) // ...pero sigue despierta: se puede jugar con ella
        assertTrue(PetNeedsRules.canFeed(night))
        // Y todo baja más despacio que de día.
        assertTrue(night.satiety > day.satiety)
    }

    @Test fun offlineCatchUpKnowsWhichHoursWereNight() {
        val hour = 3_600_000L
        val tired = PetNeedsEntity.initial(0).copy(energy = 0.0)
        // 2 horas fuera, solo la segunda de noche.
        val nightFrom = hour
        val result = PetNeedsRules.advanceTo(tired, 2 * hour, isNight = { it >= nightFrom })
        assertEquals(PetNeedsBalance.MAX_STAT, result.energy) // la hora de noche basta para descansar
        val allDay = PetNeedsRules.advanceTo(tired, 2 * hour, isNight = { false })
        assertEquals(0.0, allDay.energy)
    }

    @Test fun everyStoredNeedDecaysOverTimeAtItsOwnPace() {
        val full = PetNeedsEntity(
            satiety = 100.0, energy = 100.0, happiness = 100.0, hygiene = 100.0,
            beakAndClaws = 100.0, plumage = 100.0, lastUpdatedAt = now,
        )
        val n = PetNeedsRules.advanceTo(full, now + 3_600_000L)
        assertEquals(100 - PetNeedsBalance.SATIETY_DECAY_PER_HOUR, n.satiety, 1e-6)
        assertEquals(100 - PetNeedsBalance.ENERGY_DECAY_PER_HOUR, n.energy, 1e-6)
        assertEquals(100 - PetNeedsBalance.HAPPINESS_DECAY_PER_HOUR, n.happiness, 1e-6)
        assertEquals(100 - PetNeedsBalance.HYGIENE_DECAY_PER_HOUR, n.hygiene, 1e-6)
        assertEquals(100 - PetNeedsBalance.BEAK_DECAY_PER_HOUR, n.beakAndClaws, 1e-6)
        assertEquals(100 - PetNeedsBalance.PLUMAGE_DECAY_PER_HOUR, n.plumage, 1e-6)
    }

    @Test fun combatStatsAreTheirTotalScaledByThreeNeedsEach() {
        val base = PetEntity.newborn("A", PetSpecies.crow, now)
        fun pet(level: Int = 2, needs: PetNeedsEntity.() -> PetNeedsEntity = { this }) =
            base.copy(
                progression = base.progression.copy(level = level),
                needs = base.needs.copy(satiety = 100.0, energy = 100.0, happiness = 100.0, hygiene = 100.0).needs(),
            )
        // Todo al máximo: rinde el total.
        val full = PetCombatStatsRules.statsFor(pet())
        assertEquals(2.4, full.maxDamage, 1e-9)
        assertEquals(full.maxDamage, full.damage, 1e-9)
        assertEquals(full.maxAttacksPerSecond, full.attacksPerSecond, 1e-9)
        assertEquals(100.0, full.confidence, 1e-9)
        // Daño: hambre, plumaje (100) y pico y garras.
        val hungry = PetCombatStatsRules.statsFor(pet { copy(satiety = 40.0, beakAndClaws = 60.0) })
        assertEquals(2.4 * (40 + 100 + 60) / 300, hungry.damage, 1e-9)
        // Velocidad: descanso resta 0,5 % por punto que falta (el clima, 0,33 %, siempre lleno).
        val slow = PetCombatStatsRules.statsFor(pet { copy(energy = 50.0) })
        assertEquals(full.maxAttacksPerSecond * (1 - 0.5 * 0.5), slow.attacksPerSecond, 1e-9)
        // Sin energía no hay corte: ataca a la mitad de velocidad.
        val spent = PetCombatStatsRules.statsFor(pet { copy(energy = 0.0) })
        assertEquals(full.maxAttacksPerSecond * 0.5, spent.attacksPerSecond, 1e-9)
        assertFalse(spent.exhausted)
        // Confianza: diversión e higiene (la socialización no cuenta); es la probabilidad de acertar.
        val lonely = PetCombatStatsRules.statsFor(pet { copy(happiness = 70.0, hygiene = 80.0) })
        assertEquals((70.0 + 80) / 2, lonely.confidence, 1e-9)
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

    @Test fun combatCleaningAndFoodMoveTheirOwnNeeds() {
        val pet = PetNeedsEntity.initial(now).copy(hygiene = 50.0, plumage = 50.0, beakAndClaws = 50.0)
        // Combate: gasta descanso, ensucia, despeina y afila.
        val fired = PetNeedsRules.fire(pet)
        assertEquals(pet.energy - PetNeedsBalance.ENERGY_PER_SHOT, fired.energy)
        assertEquals(50.0 - PetNeedsBalance.HYGIENE_PER_SHOT, fired.hygiene)
        assertEquals(50.0 - PetNeedsBalance.PLUMAGE_PER_SHOT, fired.plumage)
        assertEquals(50.0 + PetNeedsBalance.BEAK_PER_SHOT, fired.beakAndClaws)
        // Limpieza: mejora toda la salud.
        val cleaned = PetNeedsRules.clean(pet)
        assertEquals(50.0 + PetNeedsBalance.CLEAN_HYGIENE, cleaned.hygiene)
        assertEquals(50.0 + PetNeedsBalance.CLEAN_PLUMAGE, cleaned.plumage)
        assertEquals(50.0 + PetNeedsBalance.CLEAN_BEAK, cleaned.beakAndClaws)
        // Se puede limpiar aunque solo le falte plumaje.
        assertTrue(PetNeedsRules.canClean(pet.copy(hygiene = 100.0, beakAndClaws = 100.0)))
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

    @Test fun speciesTraits() {
        // Cada adulta: un elemento primario y, de momento, un secundario distinto.
        for (s in PetSpecies.adults) {
            assertEquals(1, s.secondaryElements.size, s.name)
            assertFalse(s.element in s.secondaryElements, s.name)
        }
        assertEquals(PetElement.fire, PetSpecies.kestrel.element)
        assertEquals(PetElement.water, PetSpecies.blueJay.element)
        assertEquals(PetElement.blood, PetSpecies.crow.element)
        assertEquals(PetElement.water, PetSpecies.kingfisher.element)
        assertEquals(PetElement.darkness, PetSpecies.littleOwl.element)
        assertEquals(PetElement.electric, PetSpecies.swallow.element)
        assertEquals(PetElement.air, PetSpecies.wagtail.element)
        assertEquals(PetElement.earth, PetSpecies.magpie.element)
        assertEquals(PetElement.air, PetSpecies.beeEater.element)
        assertEquals(PetElement.light, PetSpecies.whiteDove.element)
    }

    @Test fun progressionLevelsUpAndCaps() {
        assertEquals(listOf(10, 20, 100, 0), listOf(0, 1, 9, 10).map(PetProgression::xpToNextLevel))
        var s = PetProgressionEntity.forSpecies(PetSpecies.kestrel)
        var kills = 0
        while (!PetProgression.isMaxLevel(s)) {
            s = PetProgression.gainXp(s, PetProgression.XP_PER_ENEMY); kills++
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
        val full = PetNeedsEntity(100.0, 100.0, 100.0, 100.0, beakAndClaws = 100.0, plumage = 100.0, lastUpdatedAt = now)
        // Experiencia proporcional al cuidado: × 1,5 con todo lleno, × 0,75 a la mitad, nada sin cuidar.
        assertEquals(15, PetCare.xpFor(10, full))
        val half = full.copy(satiety = 50.0, energy = 50.0, happiness = 50.0, hygiene = 50.0, plumage = 50.0, beakAndClaws = 50.0)
        assertEquals(8, PetCare.xpFor(10, half))
        val none = half.copy(satiety = 0.0, energy = 0.0, happiness = 0.0, hygiene = 0.0, plumage = 0.0, beakAndClaws = 0.0)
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
        assertEquals(PetSkillsCatalog.waterSlow, PetSkillsCatalog.basicAttackFor(sk(PetSpecies.blueJay)))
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
        assertEquals(PetNameError.tooLong, GameRules.validateName(gameState, "x".repeat(17)))
        assertNull(GameRules.validateName(gameState, "Luna"))
        assertFailsWith<IllegalArgumentException> { hatch(gameState, "kai") }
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
        assertEquals(0, r.gold)
        assertEquals(0, GameRules.eggPrice(r))
        assertTrue(GameRules.canHatch(r))
        val first = hatch(r, "Kai")
        assertEquals(0, first.gold)
        assertEquals(GameRules.EGG_PRICE, GameRules.eggPrice(first))
        assertFalse(GameRules.canHatch(first))
        assertEquals(GameRules.EGG_PRICE, GameRules.goldMissingForEgg(first))
        assertFailsWith<IllegalArgumentException> { hatch(first, "Luz") }
    }

    @Test fun noMoreThanFivePets() {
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
        var r = hatch(GameStateEntity.newGame, "Kai")
        r = GameRules.awardGold(r, 25)
        r = hatch(r, "Luz")
        assertEquals(15, r.gold)
        // Sin oro suficiente no se compra.
        assertFalse(GameRules.canBuyBiome(r, Biome.woodland))
        assertEquals(r, GameRules.buyBiome(r, Biome.woodland))
        assertEquals(r, GameRules.enterBiome(r, Biome.woodland), "sin comprar no se visita")
        // Con oro, cualquiera se compra y se visita.
        r = GameRules.awardGold(r, 100)
        for (biome in Biome.entries - Biome.grassland) assertTrue(GameRules.canBuyBiome(r, biome))
        val bought = GameRules.buyBiome(r, Biome.woodland)
        assertEquals(r.gold - GameRules.BIOME_PRICE, bought.gold)
        assertEquals(Biome.woodland, GameRules.enterBiome(bought, Biome.woodland).currentBiome)
        // Las partidas guardadas conservan el bioma de cada mascota.
        val old = GameStateEntity.empty.copy(
            pets = listOf(PetEntity.newborn("Kai", PetSpecies.crow, now, id = "kai", biome = Biome.tundra)),
            activeId = "kai", currentBiome = Biome.tundra, unlockedBiomes = listOf(Biome.grassland, Biome.tundra),
        )
        val migrated = GameRules.migrate(old)
        assertEquals(Biome.tundra, migrated.currentBiome)
        assertEquals(Biome.tundra, migrated.pets.single().biome)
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

    @Test fun chickEatsAnythingAndGrowsIntoABiomeSpeciesThatEatsItsFavourite() {
        val chick = hatch(inGrassland, "Kai")
        val (half, res) = feed(chick, Food.worms, GrowthRules.MEALS_TO_GROW - 1)
        assertEquals(FeedResult.eaten, res)
        assertTrue(half.active!!.species.isChick)
        assertEquals(GrowthRules.MEALS_TO_GROW - 1, half.active!!.meals[Food.worms])
        val (grown, last) = feed(half, Food.worms, 1)
        assertEquals(FeedResult.grew, last)
        val adult = grown.active!!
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
        // Empate gusanos/néctar en el bosque: solo encajan quienes comen gusanos (el cuervo, el
        // petirrojo, el mirlo y el cárabo; el abejaruco, que come néctar, no vive en el bosque).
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
        r = GameRules.spendEnergy(r, crow, 4.0)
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

    /** Un generador "aleatorio" que siempre saca [value] en nextDouble (0 = siempre acierta). */
    private fun fixedRandom(allBits: Boolean) = object : Random() {
        override fun nextBits(bitCount: Int) = if (allBits) -1 ushr (32 - bitCount) else 0
    }

    /** Dos adultos de [species] en [biome], con todas sus necesidades al máximo. */
    private fun happyPair(species: PetSpecies = PetSpecies.crow, biome: Biome = Biome.grassland): GameStateEntity {
        val full = PetNeedsEntity(100.0, 100.0, 100.0, 100.0, beakAndClaws = 100.0, plumage = 100.0, lastUpdatedAt = now)
        val pets = listOf("Kai", "Luz").map { PetEntity.newborn(it, species, now, id = it, biome = biome).copy(needs = full) }
        return GameStateEntity.newGame.copy(pets = pets, activeId = "Kai", currentBiome = biome, unlockedBiomes = Biome.entries.toList())
    }

    @Test fun aSatisfiedPairOfTheSameSpeciesMayLayAnEggOncePerDay() {
        val g = happyPair()
        assertTrue(g.pets.all { PetDerivedNeeds.satisfaction(it, g) > BreedingRules.SATISFACTION_TO_BREED })
        // Hoy (día 1) sale el 50%: ponen un huevo destinado a su especie.
        val (laid, events) = BreedingRules.step(g, now, today = 1, random = fixedRandom(false))
        val egg = laid.pets.single { it.isEgg }
        assertEquals(listOf<LifeEvent>(LifeEvent.EggLaid("Kai" to "Luz", egg.name)), events)
        assertEquals("Cría 1", egg.name)
        assertEquals(PetSpecies.crow, egg.destinedSpecies)
        assertEquals(now + BreedingRules.EGG_HATCH_MS, egg.hatchesAt)
        assertEquals(Biome.grassland, egg.biome)
        // El mismo día no lo vuelven a intentar.
        val (again, none) = BreedingRules.step(laid, now + 60_000, today = 1, random = fixedRandom(false))
        assertTrue(none.isEmpty())
        assertEquals(1, again.pets.count { it.isEgg })
        // Al día siguiente, sí (y el primer huevo, con más de 8 h, ya ha eclosionado).
        val (tomorrow, next) = BreedingRules.step(again, now + 86_400_000, today = 2, random = fixedRandom(false))
        assertEquals(listOf<LifeEvent>(LifeEvent.Hatched("Cría 1"), LifeEvent.EggLaid("Kai" to "Luz", "Cría 2")), next)
        assertEquals(1, tomorrow.pets.count { it.isEgg })
        assertEquals(4, tomorrow.pets.size)
        // Si no sale el 50%, no hay huevo, pero ya gastaron el intento de hoy.
        val (unlucky, _) = BreedingRules.step(g, now, today = 1, random = fixedRandom(true))
        assertTrue(unlucky.pets.none { it.isEgg })
        assertTrue(unlucky.pets.all { it.lastBreedingDay == 1L })
    }

    @Test fun noEggWithoutSatisfactionOrWithoutLivingTogether() {
        // Uno de los dos por debajo del 90%: ni lo intentan.
        val g = happyPair()
        val sad = g.replace(g.byId("Luz")!!.let { it.copy(needs = it.needs.copy(satiety = 0.0, happiness = 0.0)) })
        val (r1, e1) = BreedingRules.step(sad, now, today = 1, random = fixedRandom(false))
        assertTrue(e1.isEmpty())
        assertTrue(r1.pets.all { it.lastBreedingDay == -1L })
        // En biomas distintos no forman pareja.
        val apart = g.replace(g.byId("Luz")!!.copy(biome = Biome.coast))
        assertTrue(BreedingRules.step(apart, now, today = 1, random = fixedRandom(false)).second.isEmpty())
        // Especies distintas, tampoco.
        val mixed = g.replace(g.byId("Luz")!!.copy(species = PetSpecies.magpie))
        assertTrue(BreedingRules.step(mixed, now, today = 1, random = fixedRandom(false)).second.isEmpty())
    }

    @Test fun eggsHatchAfterEightHoursIntoChicksThatGrowIntoTheirParentsSpecies() {
        val (laid, _) = BreedingRules.step(happyPair(), now, today = 1, random = fixedRandom(false))
        val eggId = laid.pets.single { it.isEgg }.id
        // Un huevo no se puede seleccionar.
        assertEquals(laid, GameRules.switchTo(laid, eggId))
        // Aún no.
        val (early, noEvents) = BreedingRules.step(laid, now + BreedingRules.EGG_HATCH_MS - 1, today = 1, random = fixedRandom(true))
        assertTrue(noEvents.isEmpty())
        assertTrue(early.byId(eggId)!!.isEgg)
        // A las 8 horas eclosiona en un polluelo.
        val hatchTime = now + BreedingRules.EGG_HATCH_MS
        val (hatched, events) = BreedingRules.step(laid, hatchTime, today = 1, random = fixedRandom(true))
        val chick = hatched.byId(eggId)!!
        assertEquals(listOf<LifeEvent>(LifeEvent.Hatched("Cría 1")), events)
        assertFalse(chick.isEgg)
        assertTrue(chick.species.isChick)
        // Coma lo que coma (néctar, que un cuervo ni come), crece a cuervo como sus padres.
        var r = GameRules.switchTo(hatched, eggId)
        repeat(GrowthRules.MEALS_TO_GROW) {
            r = GameRules.updateActiveNeeds(r) { it.copy(satiety = 0.0) }
            r = GameRules.feedActive(r, Food.nectar, Random(7)).first
        }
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

    @Test fun anEggOfAPairHasTheRarityOfItsParentsSpecies() {
        val pair = happyPair(PetSpecies.redKite)
        val egg = BreedingRules.step(pair, now, today = 1, random = fixedRandom(false)).first.pets.single { it.isEgg }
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
