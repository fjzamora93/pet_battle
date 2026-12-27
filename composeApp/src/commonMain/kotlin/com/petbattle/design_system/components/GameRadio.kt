package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi

/**
 * Opción de un grupo en el que solo se elige una: un aro (con el centro dorado en la elegida), su nombre y,
 * debajo, una nota corta ([note]). Se toca toda la fila.
 */
@Composable
fun GameRadio(label: String, note: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.fillMaxWidth().clip(shape)
            .background(if (selected) GameUi.Inset else Color.Transparent)
            .border(1.5.dp, if (selected) GameUi.Gold else Color.Transparent, shape)
            .selectable(selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(20.dp).border(2.dp, if (selected) GameUi.Gold else GameUi.TextLight, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(10.dp).background(GameUi.Gold, CircleShape))
        }
        Column(Modifier.weight(1f)) {
            // Si no cabe en la barra lateral, encoge en vez de cortarse.
            BasicText(
                label, style = GameUi.text(12.sp, if (selected) GameUi.Gold else GameUi.TextLight), maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp, stepSize = 0.25.sp),
            )
            Text(note, style = GameUi.noteText(12.sp), maxLines = 1)
        }
    }
}
