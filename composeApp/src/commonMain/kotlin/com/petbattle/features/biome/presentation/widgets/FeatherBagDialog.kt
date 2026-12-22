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
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherRefusal
import com.petbattle.shared_features.pet_skills.domain.FeatherResult
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_status.domain.TrainingRules
import com.petbattle.design_system.components.formatDuration
import com.petbattle.design_system.components.upgradeColor
import com.petbattle.design_system.components.upgradeDescription
import com.petbattle.design_system.components.upgradeName
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import kotlin.random.Random

/**
 * La bolsa de plumas de colección (ver FeatherRules): las plumas acumuladas por especie y rareza.
 * Se toca una, se elige la mascota que la recibe (las que no pueden salen apagadas, con el motivo), la
 * habilidad (la del elemento primario del ave de la pluma y del nivel de su rareza) y la mejora que
 * aprende, de entre las que ya se pueden (en orden, siguiendo las ramas; cada una con lo que hace y lo
 * que tarda). Al dársela, la mascota empieza a entrenarla (con diamantes se acaba antes). En el modo de pruebas hay botones para conseguir
 * plumas de cada rareza (en la partida normal solo llegan como regalo).
 * Arriba, un botón cambia al **álbum** ([FeatherAlbum]): todas las plumas que se han conseguido.
 */
@Composable
fun FeatherBagDialog(
    gameState: GameStateEntity,
    /** Da la pluma a la mascota (id) para que aprenda la mejora de su habilidad (id). */
    onGive: (FeatherEntity, String, String, SkillUpgrade) -> FeatherResult,
    onAddForTesting: (FeatherEntity) -> Unit,
    onDismiss: () -> Unit,
    /** Modo de pruebas: que la mascota seleccionada deje una pluma de regalo en el suelo. */
    onDropForTesting: (() -> Unit)? = null,
) {
    var selected by remember { mutableStateOf<FeatherEntity?>(null) }
    var result by remember { mutableStateOf<String?>(null) }
    // Mascota elegida para la pluma: falta elegir la habilidad.
    var petFor by remember { mutableStateOf<String?>(null) }
    var album by remember { mutableStateOf(false) }
    // Si se acaban las plumas elegidas, se deselecciona.
    val chosen = selected?.takeIf { FeatherRules.countOf(gameState, it) > 0 }
    GameDialog(onDismiss = onDismiss, title = if (album) "Álbum de plumas" else "Bolsa de plumas", maxWidth = 460.dp) {
        WoodButton(if (album) "Ver la bolsa" else "Ver el álbum", { album = !album }, icon = GameIcon.Plumage)
        if (album) {
            FeatherAlbum(gameState)
            return@GameDialog
        }
        Text(
            "Cada pluma mejora la habilidad del elemento primario del ave que la soltó, del mismo nivel que sus estrellas, " +
                "y solo la recibe una mascota con ese mismo elemento primario. " +
                "Tú eliges la mejora, en orden: el centro del árbol o una que salga de otra ya aprendida. " +
                "La mascota tarda un rato en aprenderla (mientras, no combate); después le asignas un punto de habilidad en su árbol.",
            style = GameUi.bodyText(14.sp),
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
        result?.let { Text(it, style = GameUi.bodyText(15.sp, GameUi.Success), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
        if (gameState.feathers.isEmpty()) {
            Text(
                "Aún no tienes plumas. Las mascotas bien cuidadas las regalan de vez en cuando: aparecen en el suelo de su bioma; tócalas para recogerlas.",
                style = GameUi.noteText(14.sp),
            )
        }
        for (stack in gameState.feathers) {
            FeatherRow(stack.feather, stack.count, picked = stack.feather == chosen) {
                selected = stack.feather
                petFor = null
                result = null
            }
        }
        if (chosen != null) {
            Text("¿A quién se la das?", style = GameUi.text(15.sp, GameUi.Gold), modifier = Modifier.padding(top = 6.dp))
            for (pet in gameState.pets.filter { !it.isEgg }) {
                val reason = FeatherRules.refusal(gameState, pet, chosen)?.let { describe(it, chosen) }
                PetChoice(pet, reason, picked = pet.id == petFor) { petFor = pet.id }
                if (pet.id == petFor && reason == null) {
                    SkillChoices(gameState, pet, chosen) { skill, upgrade ->
                        result = describe(onGive(chosen, pet.id, skill.id, upgrade), pet)
                        petFor = null
                    }
                }
            }
        }
    }
}

/**
 * El álbum: una página (fila) por especie adulta con una casilla por cada rareza que puede dar (de 1 a
 * la suya) y cuántas se han conseguido de cada una, aunque ya se hayan gastado. Las que faltan, apagadas.
 */
@Composable
private fun FeatherAlbum(gameState: GameStateEntity) {
    val species = PetSpecies.adults.sortedWith(compareBy({ it.element.ordinal }, { it.rarity }))
    val slots = species.sumOf { it.rarity }
    val filled = species.sumOf { sp -> (1..sp.rarity).count { FeatherRules.collectedOf(gameState, FeatherEntity(sp, it)) > 0 } }
    Text("Casillas conseguidas: $filled de $slots", style = GameUi.text(14.sp, GameUi.Gold))
    Text(
        "Cada especie da plumas de 1 estrella hasta su rareza. Se cuentan todas las que has conseguido, aunque ya las hayas dado.",
        style = GameUi.noteText(13.sp),
    )
    val shape = RoundedCornerShape(8.dp)
    for (sp in species) {
        Row(
            Modifier.fillMaxWidth().clip(shape).background(GameUi.Raised).padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(sp.label, style = GameUi.text(13.sp), modifier = Modifier.weight(1f))
            for (rarity in 1..sp.rarity) {
                val count = FeatherRules.collectedOf(gameState, FeatherEntity(sp, rarity))
                Column(
                    Modifier.padding(start = 4.dp).alpha(if (count > 0) 1f else 0.35f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row { repeat(rarity) { GameIconImage(GameIcon.Star, 9.dp) } }
                    Text(if (count > 0) "× $count" else "—", style = GameUi.text(11.sp, if (count > 0) GameUi.Gold else GameUi.TextMuted))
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
            .background(GameUi.Raised)
            .border(2.dp, if (picked) GameUi.Gold else GameUi.SurfaceEdge, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pluma de ${feather.species.label.lowercase()}", style = GameUi.text(14.sp))
            Row(Modifier.padding(start = 6.dp).weight(1f)) {
                repeat(feather.rarity) { GameIconImage(GameIcon.Star, 14.dp) }
            }
            Text("× $count", style = GameUi.text(14.sp, GameUi.Gold))
        }
        Text(
            "${FeatherRules.elementOf(feather).label}: mejora la habilidad de nivel ${feather.rarity} de este elemento",
            style = GameUi.noteText(13.sp),
        )
    }
}

/** Una mascota a la que dar la pluma; apagada, con el motivo, si no puede recibirla. */
@Composable
private fun PetChoice(pet: PetEntity, reason: String?, picked: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GameUi.Raised)
            .border(if (picked) 3.dp else 2.dp, if (reason == null) GameUi.Gold else GameUi.SurfaceEdge, shape)
            .then(if (reason == null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "${pet.name} (${pet.species.label.lowercase()})",
            style = GameUi.text(14.sp, if (reason == null) GameUi.TextLight else GameUi.TextMuted),
            modifier = Modifier.weight(1f),
        )
        if (reason != null) Text(reason, style = GameUi.noteText(13.sp, GameUi.Danger))
    }
}

/** Modo de pruebas: un botón por rareza que mete en la bolsa una pluma de esa rareza de una especie al azar que pueda darla. */
@Composable
private fun TestFeathers(onAdd: (FeatherEntity) -> Unit) {
    Text("Modo de pruebas: conseguir una pluma de rareza…", style = GameUi.noteText(13.sp))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (rarity in 1..5) {
            WoodButton("$rarity", {
                val species = PetSpecies.adults.filter { it.rarity >= rarity }.random(Random.Default)
                onAdd(FeatherEntity(species, rarity))
            })
        }
    }
}

/**
 * Las habilidades de [pet] a las que [feather] puede enseñar (FeatherRules.skillsFor) y, de cada una,
 * las mejoras que ya puede aprender (en orden), con lo que hacen y lo que tardan; al tocar una se da
 * la pluma. El árbol entero, con todas las descripciones, está en el libro de habilidades.
 */
@Composable
private fun SkillChoices(
    gameState: GameStateEntity,
    pet: PetEntity,
    feather: FeatherEntity,
    onPick: (PetSkillEntity, SkillUpgrade) -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Column(Modifier.fillMaxWidth().padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (skill in FeatherRules.skillsFor(gameState, pet, feather)) {
            Text("${skill.name}: ¿qué mejora aprende?", style = GameUi.text(14.sp, GameUi.Gold))
            for (upgrade in FeatherRules.learnable(gameState, pet, skill)) {
                Column(
                    Modifier.fillMaxWidth().clip(shape).background(GameUi.Raised)
                        .border(2.dp, upgradeColor(upgrade.kind), shape).clickable { onPick(skill, upgrade) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    Text(
                        "${upgradeName(upgrade, skill)} · ${formatDuration(TrainingRules.durationOf(upgrade))}",
                        style = GameUi.text(14.sp, upgradeColor(upgrade.kind)),
                    )
                    Text(upgradeDescription(upgrade, skill), style = GameUi.noteText(13.sp))
                }
            }
        }
    }
}

/** Por qué no se le puede dar [feather], en palabras. */
private fun describe(refusal: FeatherRefusal, feather: FeatherEntity): String = when (refusal) {
    FeatherRefusal.notAdult -> "es un polluelo"
    FeatherRefusal.wrongElement -> "su elemento primario no es ${FeatherRules.elementOf(feather).label.lowercase()}"
    FeatherRefusal.training -> "ya está entrenando"
    FeatherRefusal.noSkill -> "no conoce la habilidad de nivel ${feather.rarity} o ya la sabe entera"
}

/** El aviso tras dar la pluma a [pet]. */
private fun describe(result: FeatherResult, pet: PetEntity): String = when (result) {
    is FeatherResult.TrainingStarted -> {
        val skill = PetSkillsCatalog.combatSkill(result.skillId)
        "¡${pet.name} empieza a entrenar ${upgradeName(result.upgrade, skill)}${skill?.let { " (${it.name})" } ?: ""}! " +
            "Cuando la aprenda, asígnale un punto en su árbol de mejoras."
    }
    FeatherResult.Incompatible -> "${pet.name} no puede recibir esta pluma."
    FeatherResult.Missing -> "Ya no te quedan plumas de esas."
}
