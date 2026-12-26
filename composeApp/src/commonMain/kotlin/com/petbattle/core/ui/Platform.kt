package com.petbattle.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.window.DialogProperties

/** Gesto/botón de atrás del sistema (Android); no hace nada en escritorio. */
@Composable
expect fun PlatformBackHandler(onBack: () -> Unit)

/** Oculta el puntero del ratón sobre este elemento si [hidden] (escritorio); Android no tiene puntero. */
expect fun Modifier.hiddenPointer(hidden: Boolean): Modifier

/** Courier New (o la que más se le parezca): la letra de los textos de depuración (GameUi.debugText). */
expect val debugFontFamily: FontFamily

/** Si la pantalla es redonda (esfera de reloj): hay que dejar libres sus esquinas. */
@Composable
expect fun isRoundScreen(): Boolean

/**
 * Propiedades de los diálogos del juego: sin el ancho de la plataforma y **sin sus márgenes** (en
 * Android, la ventana del diálogo llega hasta los bordes y el diálogo deja libres él mismo las barras
 * del sistema), para que pueda usar todo el alto. Con [dismissible], se cierra con atrás o tocando fuera.
 */
expect fun gameDialogProperties(dismissible: Boolean = true, dismissOnClickOutside: Boolean = dismissible): DialogProperties
