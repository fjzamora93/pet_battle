package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherResult
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * La bolsa de plumas de colección (ver FeatherRules): las plumas acumuladas por especie y rareza.
 * Se toca una y se elige la mascota que la recibe (las que no tienen su elemento salen apagadas);
 * al dársela se cuenta el punto de habilidad que gana. En el modo de pruebas hay botones para conseguir
 * plumas de cada rareza (en la partida normal solo llegan como regalo).
 */
@Composable
fun FeatherBagDialog(
    gameState: GameStateEntity,
    onGive: (FeatherEntity, String) -> FeatherResult,
    onAddForTesting: (FeatherEntity) -> Unit,
    onDismiss: () -> Unit,
    /** Modo de pruebas: que la mascota seleccionada deje una pluma de regalo en el suelo. */
    onDropForTesting: (() -> Unit)? = null,
) {
    var selected by remember { mutableStateOf<FeatherEntity?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    // Si se acaban las plumas elegidas, se deselecciona.
    val chosen = selected?.takeIf { FeatherRules.countOf(gameState, it) > 0 }
    Dialog(onDismissRequest = onDismiss) {
        WoodPanel(Modifier.widthIn(max = 440.dp)) {
            Column(
                Modifier.padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bolsa de plumas", style = GameUi.text(18.sp), modifier = Modifier.weight(1f))
                    GameIconImage(GameIcon.Close, 28.dp, Modifier.clickable(onClick = onDismiss), "Cerrar")
                }
                Text(
                    "Cada pluma desbloquea una mejora al azar (de las que aún no tenga) para la mascota que la recibe: la especie decide el elemento y la rareza, la habilidad.",
                    style = GameUi.text(11.sp, GameUi.Gold),
                )
                if (gameState.gameMode == GameMode.test) {
                    TestFeathers(onAddForTesting)
                    onDropForTesting?.let { drop ->
                        WoodButton("Regalo en el suelo (mascota seleccionada)", {
                            drop()
                            onDismiss()
                        })
                    }
                }
                result?.let { Text(it, style = GameUi.text(13.sp), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                if (gameState.feathers.isEmpty()) {
                    Text(
                        "Aún no tienes plumas. Las mascotas bien cuidadas las regalan de vez en cuando: aparecen en el suelo de su bioma; tócalas para recogerlas.",
                        style = GameUi.text(13.sp),
                    )
                }
                for (stack in gameState.feathers) {
                    FeatherRow(stack.feather, stack.count, picked = stack.feather == chosen) {
                        selected = stack.feather
                        result = null
                    }
                }
                if (chosen != null) {
                    Text("¿A quién se la das?", style = GameUi.text(14.sp, GameUi.Gold), modifier = Modifier.padding(top = 6.dp))
                    for (pet in gameState.pets.filter { !it.isEgg }) {
                        val reason = refusal(pet, chosen)
                        PetChoice(pet, reason) {
                            result = describe(onGive(chosen, pet.id), pet)
                        }
                    }
                }
            }
        }
    }
}

/** Una línea de la bolsa: nombre, estrellas, cuántas hay y qué habilidad mejora. */
@Composable
private fun FeatherRow(feather: FeatherEntity, count: Int, picked: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (picked) GameUi.WoodDark else GameUi.Inset)
            .border(2.dp, if (picked) GameUi.Gold else GameUi.Outline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pluma de ${feather.species.label.lowercase()}", style = GameUi.text(13.sp))
            Row(Modifier.padding(start = 6.dp).weight(1f)) {
                repeat(feather.rarity) { GameIconImage(GameIcon.Star, 14.dp) }
            }
            Text("× $count", style = GameUi.text(13.sp, GameUi.Gold))
        }
        Text(
            "${FeatherRules.elementOf(feather).label}: +1 punto de habilidad para una mascota de este elemento",
            style = GameUi.text(11.sp, GameUi.Gold),
        )
    }
}

/** Una mascota a la que dar la pluma; apagada, con el motivo, si no puede recibirla. */
@Composable
private fun PetChoice(pet: PetEntity, reason: String?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GameUi.Inset)
            .border(2.dp, if (reason == null) GameUi.Gold else GameUi.Outline, shape)
            .then(if (reason == null) Modifier.clickable(onClick = onClick) else Modifier)
            .alpha(if (reason == null) 1f else 0.5f)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${pet.name} (${pet.species.label.lowercase()})", style = GameUi.text(13.sp), modifier = Modifier.weight(1f))
        if (reason != null) Text(reason, style = GameUi.text(11.sp))
    }
}

/** Modo de pruebas: un botón por rareza que mete en la bolsa una pluma de esa rareza de una especie al azar que pueda darla. */
@Composable
private fun TestFeathers(onAdd: (FeatherEntity) -> Unit) {
    Text("Modo de pruebas: conseguir una pluma de rareza…", style = GameUi.text(11.sp))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (rarity in 1..5) {
            WoodButton("$rarity", {
                val species = PetSpecies.adults.filter { it.rarity >= rarity }.random(Random.Default)
                onAdd(FeatherEntity(species, rarity))
            })
        }
    }
}

/** Por qué [pet] no puede recibir [feather], o null si puede. */
private fun refusal(pet: PetEntity, feather: FeatherEntity): String? = when {
    pet.species.isChick -> "es un polluelo"
    !FeatherRules.canReceive(pet, feather) -> "no es de ${FeatherRules.elementOf(feather).label.lowercase()}"
    else -> null
}

/** El aviso tras dar la pluma a [pet]. */
private fun describe(result: FeatherResult, pet: PetEntity): String = when (result) {
    is FeatherResult.PointGained ->
        "¡${pet.name} gana un punto de habilidad (tiene ${result.points})! Gástalo en el árbol de mejoras de su libro de habilidades."
    FeatherResult.Incompatible -> "${pet.name} no puede recibir esta pluma."
    FeatherResult.Missing -> "Ya no te quedan plumas de esas."
}
