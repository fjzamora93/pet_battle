package com.petbattle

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
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.Test

/**
 * Capturas del tutorial (cada paso, con su franja y su flecha), de migrar, del combate (los dos
 * interruptores y los rivales con forma de señuelo) y del minijuego del señuelo, tocando los botones como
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

        /** Arrastra de ([x0], [y0]) a ([x1], [y1]) y lo mantiene [frames] fotogramas. */
        fun drag(x0: Int, y0: Int, x1: Int, y1: Int, frames: Int) {
            scene.sendPointerEvent(PointerEventType.Press, Offset(x0 * 2f, y0 * 2f))
            scene.sendPointerEvent(PointerEventType.Move, Offset(x1 * 2f, y1 * 2f))
            wait(frames)
            scene.sendPointerEvent(PointerEventType.Release, Offset(x1 * 2f, y1 * 2f))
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
        val training = com.petbattle.shared_features.pet_status.domain.TrainingRules.durationOf(com.petbattle.shared_features.pet_skills.domain.SkillUpgrade.areaOfEffect)
        play({
            SkillsDialog(last.active!!, { _, _ -> }, {}, gameMode = GameMode.normal, initialSelected = basic, initialTree = true, lessonUpgrade = basic, feathers = fed.feathers, diamonds = 8)
        }) {
            shot("tuto-17-arbol")
            tap(400, 200)
            shot("tuto-18-aprender")
        }
        val learning = controllerOf(fed).apply { learnUpgrade("Ala", basic.id, com.petbattle.shared_features.pet_skills.domain.SkillUpgrade.areaOfEffect) }.gameState.value!!.active!!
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
    fun rendersTheCombatWithItsSwitchesAndDecoyRivals() {
        val robin = adult(PetSpecies.robin, "Rojo", stage = 0)
        val guided = controllerOf(start.with(robin))
        play({ CombatScreen(guided, onExit = {}) }) {
            shot("combate-1-modo")
            tap(400, 230)
            shot("combate-2-mapa")
            tap(70, 140)
            shot("combate-2b-equipo")
            tap(506, 258)
            wait(30)
            shot("combate-2c-practicas-1")
            tap(500, 48)
            shot("combate-2c-practicas-2")
            tap(765, 99)
            shot("combate-2c-practicas-3")
            drag(709, 188, 735, 170, 45)
            shot("combate-2c-practicas-4")
            tap(500, 48)
            shot("combate-2c-practicas-5")
            tap(765, 60)
            shot("combate-2c-practicas-6")
            for (i in 1..12) {
                tap(120 + i * 35, 200)
                wait(20)
            }
            shot("combate-2c-practicas-7")
            tap(500, 48)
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
            tap(506, 258)
            wait(60)
            shot("combate-4-duelo")
            // Los dos interruptores: cada toque, uno.
            tap(740, 110)
            shot("combate-5-ataque")
            tap(740, 148)
            shot("combate-6-movimiento")
        }
    }

    @Test
    fun rendersTheDecoyGame() {
        val robin = adult(PetSpecies.robin, "Rojo")
        val gull = adult(PetSpecies.blackHeadedGull, "Mar")
        val controller = controllerOf(GameStateEntity.newGame.copy(gameMode = GameMode.normal, diamonds = 9).with(gull, robin))
        play({ DecoyScreen(controller, onExit = {}) }) {
            shot("decoy-1-normal")
            tap(520, 120)
            shot("decoy-2-diario")
            tap(320, 120)
            tap(480, 345)
            wait(30)
            shot("decoy-3-jugando")
            // El reloj de la oleada baja y, al final, late.
            for (i in 1..4) {
                wait(40)
                shot("decoy-4-reloj-$i")
            }
        }
        val run = DecoyRun({ _, _ -> error("sin señuelos") }, daily = true).apply { cardChoices = DecoyCard.entries }
        play({ Box(Modifier.fillMaxSize(), Alignment.Center) { DecoyCardPicker(run, 5, Modifier) } }) {
            shot("decoy-5-cartas")
            tap(400, 190)
            shot("decoy-6-carta-elegida")
        }
        run.wavesCleared = 20
        val chest = DecoyChest(15, energyBars = 1, feather = FeatherEntity(PetElement.fire, 3))
        play({ Box(Modifier.fillMaxSize(), Alignment.Center) { DecoyResult(run, chest, 0, {}, {}, Modifier) } }) {
            shot("decoy-7-cofre")
            for (y in 200..290 step 15) tap(400, y)
            shot("decoy-8-cofre-abierto")
        }
        play({ Row(verticalAlignment = Alignment.CenterVertically) { for (left in listOf(5.0, 2.95, 2.8, 1.9, 0.9)) DecoyHeartbeat(left, Modifier.padding(30.dp)) } }) { shot("decoy-9-latido") }
    }
}
