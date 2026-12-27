package com.petbattle

import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.pet_status.domain.ChestReward
import com.petbattle.features.biome.presentation.widgets.DailyChestDialog
import com.petbattle.features.biome.presentation.WaitDialog
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.design_system.components.UpgradeConstellation
import com.petbattle.shared_features.pet_status.domain.PetNameError
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.features.biome.presentation.widgets.RenameDialog
import com.petbattle.design_system.components.SkillsDialog
import com.petbattle.design_system.components.SpeciesInfoDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.use
import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.design_system.GameUi
import com.petbattle.features.biome.presentation.BiomeScreen
import com.petbattle.features.biome.presentation.widgets.MigrateDialog
import com.petbattle.features.combat.presentation.CombatScreen
import com.petbattle.features.combat.presentation.duelSkillInfo
import com.petbattle.features.combat.presentation.game.DecoyRun
import com.petbattle.features.decoy.domain.DecoyCard
import com.petbattle.features.decoy.domain.DecoyChest
import com.petbattle.features.decoy.presentation.DecoyCardPicker
import com.petbattle.features.decoy.presentation.DecoyResult
import com.petbattle.features.decoy.presentation.DecoyPause
import com.petbattle.features.decoy.domain.DecoyRules
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.petbattle.features.decoy.presentation.DecoyScreen
import com.petbattle.features.decoy.presentation.widgets.DecoyHeartbeat
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.CombatMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.features.combat.domain.BetaCampaign
import com.petbattle.features.combat.domain.DuelSetup
import com.petbattle.features.combat.presentation.game.BetaRun
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.features.combat.presentation.widgets.BetaPause
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.CampaignStart
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.size
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/**
 * Capturas del tutorial (cada paso, con su franja y su flecha), de migrar, del combate (los tres
 * modos y los rivales con forma de señuelo) y del minijuego del señuelo, tocando los botones como
 * un jugador. Se guardan en build/visual/new-*.png para revisarlas a ojo.
 */
@OptIn(ExperimentalComposeUiApi::class)
class NewScreensVisualTest {
    private val now = System.currentTimeMillis()
    private val out = File("build/visual").apply { mkdirs() }

    /** Una pantalla de 800 x 400 dp en la que se puede tocar ([tap], en dp) y sacar capturas ([shot]). */
    private inner class Player(private val scene: ImageComposeScene) {
        private var t = 0L

        fun wait(frames: Int = 12) = repeat(frames) {
            scene.render(t)
            t += 50_000_000L
            Thread.sleep(8)
        }

        fun tap(x: Int, y: Int) {
            val at = Offset(x * 2f, y * 2f)
            scene.sendPointerEvent(PointerEventType.Move, at)
            scene.sendPointerEvent(PointerEventType.Press, at)
            scene.render(t)
            t += 30_000_000L
            scene.sendPointerEvent(PointerEventType.Release, at)
            wait()
        }

        fun shot(name: String) =
            File(out, "new-$name.png").writeBytes(scene.render(t).encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    private fun play(content: @Composable () -> Unit, width: Int = 1600, steps: Player.() -> Unit) {
        ImageComposeScene(width, 800, Density(2f)).use { scene ->
            scene.setContent(content)
            Player(scene).apply { wait(20) }.steps()
        }
    }

    private fun controllerOf(state: GameStateEntity): PetController {
        val store = InMemoryKeyValueStore()
        runBlocking { LocalPetRepository(store).save(state) }
        val controller = PetController(
            LocalPetRepository(store), { System.currentTimeMillis() }, CoroutineScope(Dispatchers.Unconfined),
            autoTick = false, hourAt = { 12 },
        )
        runBlocking { controller.load() }
        return controller
    }

    private val start = GameStateEntity.newGuidedGame.copy(gameMode = GameMode.normal)
    private fun adult(species: PetSpecies, name: String, stage: Int? = null) =
        PetEntity.newborn(name, species, now, id = name, biome = Biome.grassland).copy(tutorialStage = stage)

    private fun GameStateEntity.with(vararg pets: PetEntity) = copy(pets = pets.toList(), activeId = pets.last { !it.isEgg }.id, freeEggUsed = true)

    /** Todos los avisos ya leídos, para ver la pantalla. */
    private fun read() = mutableStateListOf<String>().apply { for (s in 0..2) for (step in com.petbattle.shared_features.tutorial.domain.TutorialStep.entries) add("$s-$step") }

    /** Un huevo ya puesto, al tocar una especie; y el cofre de la rutina diaria, de cerrado a sus premios. */
    @Test
    fun rendersTheEggWaitAndTheDailyChest() {
        val now = System.currentTimeMillis()
        val egg = PetEntity.newborn("Pip", PetSpecies.chick, now, id = "pip", biome = Biome.grassland).copy(hatchesAt = now + 200_000)
        play({ WaitDialog(egg, 135, {}, {}, unlocked = PetSpecies.adults.toSet()) }) {
            wait(20)
            shot("egg-wait-1")
            tap(400, 230)
            wait(20)
            shot("egg-wait-2-elegida")
        }
        play({ DailyChestDialog({ ChestReward(gold = 15, energyBars = 2, diamonds = 5, packs = listOf(CardPack.normal)) }, {}) }) {
            wait(20)
            shot("daily-chest-1-cerrado")
            tap(400, 190)
            wait(12)
            shot("daily-chest-2-abriendose")
            wait(60)
            shot("daily-chest-3-premios")
        }
    }

    @Test
    fun rendersEveryTutorialStep() {
        val robin = adult(PetSpecies.robin, "Rojo", stage = 0)
        val chick = PetEntity.hatch("Rojo", Biome.grassland, now, id = "Rojo").copy(tutorialStage = 0, growsAt = now + 25_000)
        val taught = robin.copy(progression = robin.progression.copy(learnedSkillIds = listOf(PetSkillsCatalog.touchByElement.getValue(PetSkillsCatalog.fireBurn.element!!).id)))
        fun biome(name: String, state: GameStateEntity, seen: MutableList<String> = read(), steps: Player.() -> Unit = {}) {
            val controller = controllerOf(state)
            play({ BiomeScreen(controller, onFight = {}, onOptions = {}, tutorialSeen = seen) }) {
                steps()
                shot(name)
            }
        }
        biome("tuto-1-hola", start, mutableStateListOf())
        biome("tuto-2-huevo", start)
        biome("tuto-3-incubar", start) { tap(400, 258) }
        biome("tuto-4-espera", start.copy(pets = listOf(PetEntity.egg("Rojo", null, Biome.grassland, now, System.currentTimeMillis() + 9_000, id = "e").copy(tutorialStage = 0)), freeEggUsed = true))
        biome("tuto-5-comer-aviso", start.with(chick), mutableStateListOf())
        biome("tuto-6-comer", start.with(chick))
        biome("tuto-7-menu", start.with(chick)) { tap(32, 128) }
        biome("tuto-8-crece", start.with(chick.copy(growsAt = System.currentTimeMillis() + 22_000, destinedSpecies = PetSpecies.robin, meals = mapOf(Food.fruit to 1))))
        biome("tuto-8b-solo-comer", start.with(chick.copy(growsAt = now - 5_000)))
        biome("tuto-9-jefe", start.with(robin))
        biome("tuto-10-equipar", start.with(taught).copy(campaignProgress = 1))
        biome("tuto-11-tienda", start.with(taught).copy(campaignProgress = 1, tutorialStage = 1)) { tap(90, 34) }
        biome("tuto-4b-espera-aviso", start.copy(pets = listOf(PetEntity.egg("Rojo", null, Biome.grassland, now, System.currentTimeMillis() + 1_700_000, id = "e").copy(tutorialStage = 0)), freeEggUsed = true), mutableStateListOf())
        // La última etapa: el señuelo, la pluma y la mejora.
        val last = start.with(robin, adult(PetSpecies.houseMartin, "Ala", stage = 1)).copy(campaignProgress = 3, tutorialStage = 2)
        biome("tuto-13-senuelo-aviso", last, mutableStateListOf())
        biome("tuto-14-senuelo", last)
        val fed = last.copy(
            feathers = listOf(com.petbattle.shared_features.pet_skills.domain.FeatherStack(TutorialRules.rewardFeather(last.active!!)!!, 1)),
            decoySettings = last.decoySettings.copy(dailyStartedAt = System.currentTimeMillis()),
        )
        biome("tuto-15-libro", fed)
        biome("tuto-16-libro-abierto", fed) { tap(620, 360) }
        val basic = TutorialRules.upgradedSkill(last.active!!)
        val training = com.petbattle.shared_features.pet_status.domain.TrainingRules.durationOf(basic, com.petbattle.shared_features.pet_skills.domain.SkillUpgrade.burst)
        play({
            SkillsDialog(last.active!!, { _, _ -> }, {}, gameMode = GameMode.normal, initialSelected = basic, initialTree = true, lessonUpgrade = basic, feathers = fed.feathers, diamonds = 8)
        }) {
            shot("tuto-17-arbol")
            tap(400, 200)
            shot("tuto-18-aprender")
        }
        val learning = controllerOf(fed).apply { learnUpgrade("Ala", basic.id, com.petbattle.shared_features.pet_skills.domain.SkillUpgrade.burst) }.gameState.value!!.active!!
        println("entrenamiento de $training ms")
        for (tree in listOf(false, true)) play({
            SkillsDialog(learning, { _, _ -> }, {}, gameMode = GameMode.normal, initialSelected = basic, initialTree = tree, lessonUpgrade = basic, diamonds = 8)
        }) {
            if (tree) tap(400, 200)
            shot("tuto-19-terminar-$tree")
        }
        val decoy = controllerOf(last)
        play({ DecoyScreen(decoy, onExit = {}) }) { shot("tuto-20-reto") }
        play({ Box(Modifier.fillMaxSize(), Alignment.Center) { com.petbattle.features.decoy.presentation.TutorialFeather(fed.feathers.single().feather, Modifier) } }) { shot("tuto-21-pluma") }
        biome("tuto-12-despertar", start.with(robin.copy(needs = robin.needs.copy(isSleeping = true))))
    }

    /** Libro en el modo de pruebas: lo que se equipa va al hueco seleccionado, la habilidad 1, aunque la 2 esté vacía. */
    @Test
    fun theSkillsBookEquipsIntoTheSelectedSlot() {
        val oriole = adult(PetSpecies.goldenOriole, "Oro")
        val moved = oriole.copy(progression = oriole.progression.copy(manualSkillId = PetSkillsCatalog.judgment.id))
        for (pet in listOf(oriole, moved)) {
            val equipped = mutableListOf<Pair<String, Int>>()
            play({ SkillsDialog(pet, { id, slot -> equipped += id to slot }, {}, initialSelected = PetSkillsCatalog.judgment) }) {
                tap(540, 174) // Equipar
                // Con la habilidad 2 seleccionada, a la 2 (o nada, si ya está en ella).
                tap(682, 56)
                tap(728, 272)
                tap(540, 174)
                if (pet == moved) shot("libro-hueco-2")
            }
            assertEquals(listOf(PetSkillsCatalog.judgment.id to PetSkillsCatalog.AUTO_SLOT) +
                (if (pet == moved) emptyList() else listOf(PetSkillsCatalog.judgment.id to PetSkillsCatalog.MANUAL_SLOT)), equipped)
        }
    }

    @Test
    fun rendersTheMigrationAndTheInfoTab() {
        val gull = adult(PetSpecies.blackHeadedGull, "Mar")
        val state = GameStateEntity.newGame.copy(gameMode = GameMode.normal, unlockedBiomes = listOf(Biome.grassland, Biome.coast)).with(gull)
        val controller = controllerOf(state)
        play({ BiomeScreen(controller, onFight = {}, onOptions = {}) }) {
            tap(500, 330)
            shot("info")
        }
        play({ RenameDialog("Mar", submit = { PetNameError.taken }, onDismiss = {}) }) { shot("renombrar") }
        // El libro en la partida normal: lo que no conoce nadie, un misterio; lo del petirrojo, con candado para la gaviota.
        val robin = adult(PetSpecies.robin, "Rojo").let { it.copy(progression = it.progression.copy(learnedSkillIds = it.progression.learnedSkillIds + PetSkillsCatalog.fireEmbers.id)) }
        val family = GameRules.knownByAnyPet(state.with(gull, robin))
        play({ SkillsDialog(gull, { _, _ -> }, {}, gameMode = GameMode.normal, familySkills = family, initialSelected = PetSkillsCatalog.fireEmbers) }) { shot("libro") }
        // Los estados de las casillas en una épica (activa 4 de sus dos secundarios), en la partida normal y en la de pruebas.
        val oriole = adult(PetSpecies.goldenOriole, "Oro")
        for (mode in listOf(GameMode.normal, GameMode.test)) play({
            SkillsDialog(oriole, { _, _ -> }, {}, gameMode = mode, familySkills = GameRules.knownByAnyPet(state.with(oriole, robin)) + PetSkillsCatalog.combatSkills.take(30), initialSelected = PetSkillsCatalog.judgment)
        }) { shot("libro-estados-${mode.name}") }
        play({ SpeciesInfoDialog(PetSpecies.goldenOriole, state, onDismiss = {}) }) { shot("especie-dos-secundarios") }
        // En una pantalla muy ancha, los números siguen junto a su nombre.
        for (skill in listOf(PetSkillsCatalog.fireEmbers, PetSkillsCatalog.fireBurn)) play({
            SkillsDialog(robin, { _, _ -> }, {}, initialSelected = skill, info = { duelSkillInfo(it, PetCombatStats(4.8, 6.0, 1.2, 1.4, 90.0)) })
        }, width = 2600) { shot("libro-ancho-${skill.id}") }
        val taught = robin.copy(progression = robin.progression.copy(passiveSkillId = null))
        for ((i, selected) in listOf(null, PetSkillsCatalog.fireEmbers).withIndex()) play({
            SkillsDialog(taught, { _, _ -> }, {}, gameMode = GameMode.normal, familySkills = family, initialSelected = selected, lessonSkill = PetSkillsCatalog.fireEmbers)
        }) { shot("libro-leccion-${i + 1}") }
        play({ MigrateDialog(gull, state, onPick = {}, onLocked = {}, onDismiss = {}) }) { shot("migrar") }
    }

    @Test
    fun rendersTheCombatWithItsModesAndDecoyRivals() {
        val robin = adult(PetSpecies.robin, "Rojo", stage = 0)
        val guided = controllerOf(start.with(robin))
        play({ CombatScreen(guided, onExit = {}) }) {
            shot("combate-1-modo")
            tap(400, 230)
            shot("combate-2-mapa")
            tap(70, 140)
            shot("combate-2b-equipo")
            tap(736, 220)
            wait(30)
            shot("combate-2c-practicas-1")
            tap(460, 40)
            shot("combate-2c-practicas-2")
            // Ataque automático: se mueve tocando la arena.
            tap(710, 85)
            shot("combate-2c-practicas-3")
            tap(350, 120)
            shot("combate-2c-practicas-4")
            tap(200, 300)
            shot("combate-2c-practicas-5")
            // Movimiento automático: se ataca tocando la arena.
            tap(710, 40)
            shot("combate-2c-practicas-6")
            for (i in 1..12) {
                tap(120 + i * 35, 200)
                wait(20)
            }
            shot("combate-2c-practicas-7")
            tap(460, 40)
            shot("combate-2c-practicas-8-de-verdad")
        }
        // El segundo jefe del tutorial, el último: se puede llevar a los dos.
        val second = controllerOf(
            start.with(adult(PetSpecies.robin, "Rojo", 0), adult(PetSpecies.houseMartin, "Ala", 1)).copy(tutorialStage = 1, campaignProgress = 2),
        )
        play({ CombatScreen(second, onExit = {}) }) {
            tap(400, 230)
            shot("combate-7-mapa-jefe-2")
            tap(245, 140)
            shot("combate-7b-equipo-jefe-2")
        }
        // Una mascota con dos activas, en los escenarios intermedios.
        val row = PetSkillsCatalog.combatGrid.first { it.first().element == PetSkillsCatalog.fireBurn.element }
        val known = listOf(SkillRange.touch, SkillRange.short, SkillRange.cone).mapNotNull { PetSkillsCatalog.skillAt(row, it) }
        val veteran = robin.copy(
            tutorialStage = null,
            progression = robin.progression.copy(
                level = 6, learnedSkillIds = known.map { it.id }, passiveSkillId = known[0].id, autoSkillId = known[1].id, manualSkillId = known[2].id,
            ),
        )
        val controller = controllerOf(GameStateEntity.newGame.copy(gameMode = GameMode.normal, campaignProgress = 1).with(veteran))
        play({ CombatScreen(controller, onExit = {}) }) {
            tap(400, 230)
            tap(157, 140)
            shot("combate-3-equipo")
            tap(736, 220)
            wait(60)
            shot("combate-4-duelo")
            // Los dos interruptores: cada toque, uno.
            tap(740, 150)
            shot("combate-5-ataque")
            tap(740, 110)
            shot("combate-6-movimiento")
            tap(605, 330)
            shot("combate-7-mejoras")
        }
    }

    /** La campaña Beta: sus modos, el mapa y la pausa entre oleadas (la carta, el equipo y las compras). */
    @Test
    fun rendersTheBetaCampaign() {
        val state = CampaignStart.at(GameStateEntity.newGame.copy(gameMode = GameMode.normal), 80, now) { it.label }
        val controller = controllerOf(state)
        play({ CombatScreen(controller, onExit = {}) }) {
            shot("beta-1-modo")
            tap(400, 262)
            shot("beta-2-mapa")
            tap(116, 200)
            shot("beta-2b-equipo")
            tap(736, 220)
            wait(30)
            shot("beta-2c-duelo")
            tap(700, 155)
            wait(200)
            tap(605, 200)
            shot("beta-2d-stats")
            tap(605, 330)
            shot("beta-2e-mejoras")
            tap(690, 135)
            shot("beta-2f-mejora")
        }
        val members = state.pets.sortedByDescending { it.progression.level }.take(3)
        val team = members.map { DuelSetup.player(it, state) }
        val waves = BetaCampaign.waves(CampaignCatalog.nodes[80], state.pets, 100.0, { it.label }, kotlin.random.Random(1))
        val run = BetaRun(team, kotlin.random.Random(1))
        val game = DuelGame(team[0], waves[0][0], kotlin.random.Random(1), reserves = team.drop(1), waves = waves, beta = run)
        repeat(16) { run.hit() }
        game.opponents.forEach { it.health = 0.0 }
        game.update(1e-3)
        play({
            var frame by remember { mutableStateOf(0L) }
            LaunchedEffect(Unit) { while (true) withFrameNanos { frame = it } }
            Box(Modifier.size(604.dp, 384.dp), Alignment.Center) { BetaPause(game, run, frame) }
        }) {
            shot("beta-3-carta")
            tap(250, 200)
            shot("beta-4-carta-elegida")
            game.pickCard(run.cardChoices.first())
            wait()
            shot("beta-5-pausa")
            tap(245, 135)
            shot("beta-6-mejora")
            // Comprar, tocando el botón.
            tap(505, 270)
            assertTrue(run.gold < 16)
            shot("beta-6b-comprada")
            game.switchTo(team[1].petId!!)
            wait()
            shot("beta-7-otra")
        }
    }

    /** Con muchas mascotas, elegir equipo o con quién jugar al señuelo sigue cabiendo entero en la pantalla. */
    @Test
    fun rendersThePickersWithManyPets() {
        for (count in listOf(5, 12, 24, 50)) {
            val pets = List(count) { PetSpecies.adults[it % PetSpecies.adults.size] }.mapIndexed { i, species -> adult(species, "Mascota $i") }
                .mapIndexed { i, pet -> if (i == 1) pet.copy(needs = pet.needs.copy(isSleeping = true)) else if (i == 2) pet.copy(needs = pet.needs.copy(energy = 0.0)) else pet }
            val controller = controllerOf(GameStateEntity.newGame.copy(gameMode = GameMode.normal, campaignProgress = 1).with(*pets.toTypedArray()))
            play({ DecoyScreen(controller, onExit = {}) }) {
                shot("muchas-$count-senuelo")
                tap(155, 60)
                shot("muchas-$count-info")
            }
            play({ CombatScreen(controller, onExit = {}) }) {
                tap(400, 230)
                tap(157, 140)
                shot("muchas-$count-equipo")
            }
        }
    }

    /** El árbol de la activa 2 (con Rebote extendido y Precisión): tocar una estrella abre su cartel y tocar el cielo lo cierra. */
    @Test
    fun rendersTheUpgradeBannerAndClosesIt() {
        val skill = PetSkillsCatalog.combatSkills.first { it.range == SkillRange.short && it.element == PetElement.fire }
        play({
            UpgradeConstellation(
                skill, chosen = listOf(SkillUpgrade.burst), learned = listOf(SkillUpgrade.burst), free = false,
                onUnlock = {}, onRemove = {}, onReset = {}, onClose = {},
                learnFeather = FeatherRules.featherFor(skill), learnFeathers = 2, onLearn = {},
            )
        }) {
            shot("arbol-1")
            tap(400, 200)
            wait(30)
            shot("arbol-2-cartel")
            tap(120, 200)
            wait(30)
            shot("arbol-3-cerrado")
        }
    }

    @Test
    fun rendersTheDecoyGame() {
        val robin = adult(PetSpecies.robin, "Rojo")
        val gull = adult(PetSpecies.blackHeadedGull, "Mar")
        val controller = controllerOf(GameStateEntity.newGame.copy(gameMode = GameMode.normal, diamonds = 9).with(gull, robin))
        play({ DecoyScreen(controller, onExit = {}) }) {
            shot("decoy-1-normal")
            tap(93, 310)
            shot("decoy-2-diario")
            tap(93, 130)
            // Las habilidades equipadas abren su libro (y la X lo cierra).
            tap(430, 355)
            shot("decoy-2-libro")
            tap(772, 28)
            tap(736, 220)
            wait(30)
            shot("decoy-3-jugando")
            // Los mismos controles que en el combate.
            tap(710, 135)
            tap(350, 120)
            shot("decoy-3-moviendo")
            assertTrue(controller.gameState.value!!.combatControls.mode == CombatMode.attack)
            // El reloj de la oleada baja y, al final, late.
            for (i in 1..4) {
                wait(40)
                shot("decoy-4-reloj-$i")
            }
        }
        val run = DecoyRun({ _, _ -> error("sin señuelos") }, daily = true).apply { cardChoices = listOf(DecoyCard.hourglass, DecoyCard.doubleEdge) }
        play({ Box(Modifier.fillMaxSize(), Alignment.Center) { DecoyCardPicker(run, 5, Modifier) } }) {
            shot("decoy-5-cartas")
            tap(350, 190)
            shot("decoy-6-carta-elegida")
        }
        // La pausa con la oleada de más tipos distintos, todos nuevos: cabe sin desplazarse.
        val waves = (0..40).flatMap { seed -> (1..30).map { DecoyRules.wave(it, kotlin.random.Random(seed)) } }
        val worst = waves.maxBy { it.kinds.size }
        val pause = DecoyRun({ _, _ -> error("sin señuelos") }, daily = true).apply { cards += DecoyCard.entries }
        play({ Box(Modifier.fillMaxSize(), Alignment.Center) { DecoyPause(pause, 5, 7, worst, {}, Modifier) } }) { shot("decoy-6-pausa") }
        run.wavesCleared = 20
        val chest = DecoyChest(15, energyBars = 1, feather = FeatherEntity(PetElement.fire, 3))
        play({ Box(Modifier.fillMaxSize(), Alignment.Center) { DecoyResult(run, chest, 0, {}, {}, Modifier) } }) {
            shot("decoy-7-cofre")
            for (y in 200..290 step 15) tap(571, y)
            wait(60)
            shot("decoy-8-cofre-abierto")
        }
        play({ Row(verticalAlignment = Alignment.CenterVertically) { for (left in listOf(5.0, 2.95, 2.8, 1.9, 0.9)) DecoyHeartbeat(left, Modifier.padding(30.dp)) } }) { shot("decoy-9-latido") }
    }

    /** El árbol de la Torre de fuego con la descripción de Ola de calor abierta (la más larga de las activas 5). */
    @Test
    fun rendersTheHeatWaveOfTheAreaTree() {
        val chosen = listOf(SkillUpgrade.areaOfEffect)
        play({
            UpgradeConstellation(
                skill = PetSkillsCatalog.fireTower, chosen = chosen, learned = chosen, free = false,
                onUnlock = {}, onRemove = {}, onReset = {}, onClose = {}, diamonds = 135,
            )
        }) {
            tap(400, 132)
            wait(20)
            shot("tree-ola-de-calor")
        }
    }
}
