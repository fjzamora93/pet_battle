package com.petbattle

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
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
import com.petbattle.design_system.components.GameModeDialog
import com.petbattle.design_system.components.OptionsDialog
import com.petbattle.features.biome.presentation.BiomeScreen
import com.petbattle.features.combat.presentation.CombatScreen
import com.petbattle.features.defense.presentation.DefenseScreen
import com.petbattle.features.exploration.presentation.ExplorationScreen
import com.petbattle.features.watch.presentation.WatchScreen
import com.petbattle.shared_features.pet_status.application.PetController

private enum class Screen { Biome, Combat, Defense, Exploration }

private val AppColors = lightColorScheme(
    primary = Color(0xFF1F6B4F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFA6F2CB),
    secondaryContainer = Color(0xFFCDE9DA),
    surface = Color(0xFFF5FBF6),
)

/**
 * Raíz: decide qué pantalla se ve (bioma, combate, defensa o exploración), cada una con su
 * música en bucle. El botón de combatir del bioma lleva al combate 1 contra 1; el modo defensa y
 * la exploración siguen aquí, pero sin botón que lleve a ellos.
 * En la variante [AppVariant.watch] hay una sola pantalla, WatchScreen (el bioma con una sola
 * mascota visible), y no se sale de ella.
 */
@Composable
fun App(controller: PetController, music: MusicController, variant: AppVariant = AppVariant.normal) {
    var screen by remember { mutableStateOf(Screen.Biome) }
    var optionsOpen by remember { mutableStateOf(false) }
    val soundEnabled by music.soundEnabled.collectAsState()

    LaunchedEffect(screen) {
        music.setTrack(if (screen == Screen.Defense || screen == Screen.Combat) MusicTrack.randomBattle() else MusicTrack.MainTheme)
    }

    MaterialTheme(colorScheme = AppColors) {
        Surface {
            if (variant == AppVariant.watch) {
                WatchScreen(controller, onOptions = { optionsOpen = true })
            } else {
                when (screen) {
                    Screen.Biome -> BiomeScreen(
                        controller,
                        onDefend = { screen = Screen.Combat },
                        onOptions = { optionsOpen = true },
                    )
                    Screen.Exploration -> ExplorationScreen(controller, onExit = { screen = Screen.Biome })
                    Screen.Combat -> CombatScreen(controller, onExit = { screen = Screen.Biome }, onSound = music::playEffect)
                    Screen.Defense -> DefenseScreen(controller, onExit = { screen = Screen.Biome })
                }
            }
            // Cada vez que se abre el juego se pregunta el modo (se puede cambiar en cada sesión).
            val loaded by controller.gameState.collectAsState()
            var modePicked by remember { mutableStateOf(false) }
            if (loaded != null && !modePicked) {
                GameModeDialog(current = loaded?.gameMode, onPick = { mode ->
                    controller.setGameMode(mode)
                    modePicked = true
                })
            }
            if (optionsOpen) {
                OptionsDialog(soundEnabled, music::setSoundEnabled, onDismiss = { optionsOpen = false })
            }
        }
    }
}
