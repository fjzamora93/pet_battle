package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.GameTextField
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.message
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.PetNameError

/** Cambiar el nombre de una mascota ([current]): [submit] lo guarda y devuelve por qué no vale, o null si vale (y se cierra). */
@Composable
fun RenameDialog(current: String, submit: (String) -> PetNameError?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(current) }
    var error by remember { mutableStateOf<PetNameError?>(null) }
    fun save() {
        error = submit(name)
        if (error == null) onDismiss()
    }
    GameDialog(
        onDismiss = onDismiss, title = "Cambiar el nombre", maxWidth = 360.dp,
        actions = { WoodButton("Guardar", ::save, icon = GameIcon.Pencil) },
    ) {
        GameTextField(
            value = name,
            onValueChange = {
                if (it.length <= GameRules.MAX_NAME_LENGTH) name = it
                error = null
            },
            label = "Nombre",
            isError = error != null,
            supporting = error?.message,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { save() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
