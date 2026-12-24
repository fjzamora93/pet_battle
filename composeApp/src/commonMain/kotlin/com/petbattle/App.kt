package com.petbattle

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
import com.petbattle.design_system.components.GameModeDialog
import com.petbattle.design_system.components.OptionsDialog
import com.petbattle.features.biome.presentation.BiomeScreen
import com.petbattle.features.combat.presentation.CombatScreen
import com.petbattle.features.watch.presentation.WatchScreen
import com.petbattle.shared_features.pet_status.application.PetController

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
 * mascota visible), y no se sale de ella.
 */
@Composable
fun App(controller: PetController, music: MusicController, variant: AppVariant = AppVariant.normal) {
    var screen by remember { mutableStateOf(Screen.Biome) }
    var optionsOpen by remember { mutableStateOf(false) }
    // Los avisos del tutorial ya leídos: no se repiten al volver de un combate.
    val tutorialSeen = remember { mutableStateListOf<String>() }
    val soundEnabled by music.soundEnabled.collectAsState()

    LaunchedEffect(screen) {
        music.setTrack(if (screen == Screen.Combat) MusicTrack.randomBattle() else MusicTrack.MainTheme)
    }

    MaterialTheme(colorScheme = AppColors) {
        Surface {
            if (variant == AppVariant.watch) {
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
            }
            // Cada vez que se abre el juego se pregunta el modo (se puede cambiar en cada sesión).
            val loaded by controller.gameState.collectAsState()
            var modePicked by remember { mutableStateOf(false) }
            if (loaded != null && !modePicked) {
                GameModeDialog(onPick = { mode ->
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
