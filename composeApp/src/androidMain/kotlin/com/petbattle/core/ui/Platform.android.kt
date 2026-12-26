package com.petbattle.core.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import android.graphics.Typeface
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.window.DialogProperties

@Composable
actual fun PlatformBackHandler(onBack: () -> Unit) = BackHandler(onBack = onBack)

// Android no trae Courier New: este nombre le da su equivalente de máquina de escribir.
actual val debugFontFamily: FontFamily = FontFamily(Typeface.create("courier new", Typeface.BOLD))

actual fun Modifier.hiddenPointer(hidden: Boolean): Modifier = this

@Composable
actual fun isRoundScreen(): Boolean = androidx.compose.ui.platform.LocalConfiguration.current.isScreenRound

actual fun gameDialogProperties(dismissible: Boolean, dismissOnClickOutside: Boolean): DialogProperties = DialogProperties(
    dismissOnBackPress = dismissible,
    dismissOnClickOutside = dismissOnClickOutside,
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
)
