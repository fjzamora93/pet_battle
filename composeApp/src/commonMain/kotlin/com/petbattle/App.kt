package com.petbattle

import com.petbattle.design_system.components.LocalDebug
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_species.presentation.label
import androidx.compose.runtime.mutableStateListOf
import com.petbattle.features.decoy.presentation.DecoyScreen
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.petbattle.core.audio.MusicController
import com.petbattle.core.audio.MusicTrack
import com.petbattle.core.config.AppVariant
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.TestModeDialog
import com.petbattle.design_system.components.OptionsDialog
import com.petbattle.features.biome.presentation.BiomeScreen
import com.petbattle.features.combat.presentation.CombatScreen
import com.petbattle.features.watch.presentation.WatchScreen
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.tutorial.domain.TutorialRules

private enum class Screen { Biome, Combat, Decoy }

/**
 * Colores de Material a juego con el tema del juego (design_system/GameUi): solo los usan los
 * pocos elementos de Material que quedan (iconos, indicadores); la interfaz va con los componentes
 * de design_system/components.
 */
private val AppColors = darkColorScheme(
    primary = GameUi.Gold,
    onPrimary = GameUi.Ink,
    secondary = GameUi.Green,
    surface = Color(0xFF2E1E14),
    onSurface = GameUi.TextLight,
    background = Color(0xFF2E1E14),
    onBackground = GameUi.TextLight,
    error = GameUi.Danger,
)

/**
 * Raíz: decide qué pantalla se ve (bioma, combate o señuelo), cada una con su música en
 * bucle. El botón de combatir del bioma lleva al combate y el del señuelo, a practicar.
 * En la variante [AppVariant.watch] hay una sola pantalla, WatchScreen (el bioma con una sola
 * mascota visible), y no se sale de ella. Con [debug] (compilación de depuración), las opciones llevan además el
 * interruptor del modo de pruebas y el botón de resetear la partida, y omitir el tutorial da oro y diamantes.
 */
@Composable
fun App(controller: PetController, music: MusicController, variant: AppVariant = AppVariant.normal, debug: Boolean = false) {
    var screen by remember { mutableStateOf(Screen.Biome) }
    var optionsOpen by remember { mutableStateOf(false) }
    // Eligiendo por qué jefe se va, donde empieza el modo de pruebas.
    var pickingTest by remember { mutableStateOf(false) }
    val testing by controller.testing.collectAsState()
    // Los avisos del tutorial ya leídos: no se repiten al volver de un combate.
    val tutorialSeen = remember { mutableStateListOf<String>() }
    val soundEnabled by music.soundEnabled.collectAsState()

    LaunchedEffect(screen) {
        music.setTrack(if (screen == Screen.Combat) MusicTrack.randomBattle() else MusicTrack.MainTheme)
    }

    // Las crías de una pareja solo crecen (y sus padres se van) a la vista, en el bioma.
    LaunchedEffect(screen) { controller.nestOnHold = screen != Screen.Biome }

    MaterialTheme(colorScheme = AppColors) {
        CompositionLocalProvider(LocalDebug provides debug) { Surface {
            // Al entrar o salir del modo de pruebas la partida es otra: las pantallas empiezan de cero.
            key(testing) { if (variant == AppVariant.watch) {
                WatchScreen(controller, onOptions = { optionsOpen = true })
            } else {
                when (screen) {
                    Screen.Biome -> BiomeScreen(
                        controller,
                        onFight = { screen = Screen.Combat },
                        onOptions = { optionsOpen = true },
                        onDecoy = { screen = Screen.Decoy },
                        tutorialSeen = tutorialSeen,
                    )
                    Screen.Decoy -> DecoyScreen(controller, onExit = { screen = Screen.Biome }, onSound = music::playEffect)
                    Screen.Combat -> CombatScreen(controller, onExit = { screen = Screen.Biome }, onSound = music::playEffect, tutorialSeen = tutorialSeen)
                }
            } }
            // Siempre se juega la partida normal (las recién empezadas aún no tienen modo).
            val loaded by controller.gameState.collectAsState()
            LaunchedEffect(loaded != null) { if (loaded != null && loaded?.gameMode != GameMode.normal && !testing) controller.setGameMode(GameMode.normal) }
            if (optionsOpen) {
                OptionsDialog(
                    soundEnabled, music::setSoundEnabled, onDismiss = { optionsOpen = false },
                    testing = testing.takeIf { debug },
                    onTesting = { on ->
                        optionsOpen = false
                        if (on) pickingTest = true else controller.stopTestMode()
                    },
                    onSkipTutorial = {
                        optionsOpen = false
                        controller.skipTutorial(debugReward = debug) { it.label }
                    }.takeIf { loaded?.let(TutorialRules::isActive) == true },
                    onReset = {
                        optionsOpen = false
                        tutorialSeen.clear()
                        screen = Screen.Biome
                        controller.reset()
                    }.takeIf { debug },
                )
            }
            if (pickingTest) {
                loaded?.let { TestModeDialog(
                    it,
                    onPick = { node ->
                        pickingTest = false
                        controller.startTestMode(node) { it.label }
                    },
                    onDismiss = { pickingTest = false },
                ) }
            }
        } }
    }
}
