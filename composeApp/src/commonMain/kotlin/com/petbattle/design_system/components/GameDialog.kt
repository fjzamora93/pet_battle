package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.safeDrawingPadding
import com.petbattle.core.ui.gameDialogProperties
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi

/**
 * La ventana de diálogo del juego: marco de madera, [title] con contorno arriba (con la X de
 * cerrar si se puede cerrar) y el contenido sobre una **superficie oscura** (InsetPanel), donde se
 * lee bien todo el texto. [actions], los botones de abajo (sobre la madera). Con [onDismiss] null no
 * se puede cerrar sin elegir.
 */
@Composable
fun GameDialog(
    onDismiss: (() -> Unit)?,
    title: String? = null,
    maxWidth: Dp = 400.dp,
    scrollable: Boolean = true,
    surface: Boolean = true,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = gameDialogProperties(dismissible = onDismiss != null),
    ) {
        // Todo el alto que deja el sistema (sin márgenes de más): en el móvil en horizontal es poco.
        WoodPanel(Modifier.safeDrawingPadding().padding(4.dp).widthIn(max = maxWidth)) {
            Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (title != null || onDismiss != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedText(
                            title.orEmpty(),
                            GameUi.title(18.sp),
                            Modifier.weight(1f).padding(start = 4.dp),
                        )
                        if (onDismiss != null) WoodIconButton(GameIcon.Close, "Cerrar", onDismiss, size = 32.dp)
                    }
                }
                val body: @Composable ColumnScope.() -> Unit = {
                    Column(
                        if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        content = content,
                    )
                }
                if (surface) InsetPanel(Modifier.fillMaxWidth().weight(1f, fill = false), content = body)
                else Box(Modifier.weight(1f, fill = false)) { Column { body() } }
                if (actions != null) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
            }
        }
    }
}

/**
 * Pregunta de sí o no ([title] y [message]) con GameDialog: "Cancelar" y [confirmLabel]; con
 * [danger], el botón de confirmar es de madera roja (acciones que no se pueden deshacer). Con
 * [onConfirm] null, el botón de confirmar sale apagado (p. ej. si no alcanza el oro).
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: (() -> Unit)?,
    onDismiss: () -> Unit,
    danger: Boolean = false,
) {
    GameDialog(
        onDismiss = onDismiss,
        title = title,
        maxWidth = 360.dp,
        actions = {
            WoodButton("Cancelar", onDismiss)
            WoodButton(confirmLabel, onConfirm, danger = danger)
        },
    ) {
        Text(message, style = GameUi.bodyText(15.sp), textAlign = TextAlign.Start)
        Spacer(Modifier)
    }
}
