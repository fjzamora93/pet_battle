package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi

/**
 * Campo de texto del juego: [label] encima, la caja oscura con borde dorado (rojo con [isError]),
 * [placeholder] apagado cuando está vacío y [supporting] debajo (la pista o el error).
 */
@Composable
fun GameTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supporting: String? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val shape = RoundedCornerShape(10.dp)
    Column(modifier) {
        if (label != null) Text(label, style = GameUi.text(13.sp, GameUi.Gold), modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = GameUi.bodyText(17.sp),
            cursorBrush = SolidColor(GameUi.Gold),
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(Color(0xFF120B06))
                        .border(2.dp, if (isError) GameUi.Danger else GameUi.Gold.copy(alpha = 0.8f), shape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (value.isEmpty() && placeholder != null) Text(placeholder, style = GameUi.bodyText(17.sp, GameUi.TextMuted.copy(alpha = 0.8f)))
                    inner()
                }
            },
        )
        if (supporting != null) {
            Text(
                supporting,
                style = GameUi.noteText(12.sp, if (isError) GameUi.Danger else GameUi.TextMuted),
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
            )
        }
    }
}
