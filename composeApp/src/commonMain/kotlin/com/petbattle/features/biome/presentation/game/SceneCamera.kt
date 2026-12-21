package com.petbattle.features.biome.presentation.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue

/**
 * Cámara horizontal de la escena del bioma: cuántos píxeles se ha desplazado el mundo hacia la
 * izquierda ([offsetPx], de 0 a lo que tape el cajón de la derecha). La mueve BiomeScene para que
 * la mascota seleccionada quede lo más centrada posible en la parte visible; quien dibuja cosas
 * del mundo por encima de la escena (los regalos del suelo) las desplaza lo mismo.
 */
class SceneCamera {
    var offsetPx by mutableFloatStateOf(0f)
}
