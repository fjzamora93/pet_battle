package com.petbattle.features.biome.presentation.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.FeatherSlot
import com.petbattle.design_system.components.GameDialog
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.gameIcon
import com.petbattle.design_system.components.rarityColor
import com.petbattle.shared_features.pet_skills.domain.FeatherEntity
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import org.jetbrains.compose.resources.painterResource

/**
 * La bolsa de plumas (FeatherRules): un **inventario** de consumibles. Una cuadrícula con las 40
 * plumas que existen, una columna por elemento (su icono arriba) y una fila por rareza (de 1 a 5
 * estrellas, el color del marco); en cada casilla, cuántas hay (las que no hay, apagadas).
 *
 * Al tocar una se ve, al lado, para qué sirve, sin texto: la pluma → las habilidades de su elemento y
 * de su nivel que mejora → las mascotas que la pueden gastar (las de ese elemento primario). Tocar la
 * habilidad de una mascota abre su árbol de mejoras ([onOpenTree]), donde se gasta con **Aprender**.
 * En el modo de pruebas hay un botón para conseguir una de cada y otro para soltar una en el suelo.
 */
@Composable
fun FeatherBagDialog(
    gameState: GameStateEntity,
    /** Abre el árbol de mejoras de la habilidad (id) de la mascota (id). */
    onOpenTree: (String, String) -> Unit,
    onAddForTesting: (FeatherEntity) -> Unit,
    onDismiss: () -> Unit,
    /** Modo de pruebas: que la mascota seleccionada deje una pluma de regalo en el suelo. */
    onDropForTesting: (() -> Unit)? = null,
) {
    // De entrada, la primera que haya.
    var selected by remember { mutableStateOf(gameState.feathers.firstOrNull()?.feather) }
    GameDialog(onDismiss = onDismiss, title = "Plumas", maxWidth = 760.dp) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide = maxWidth >= 600.dp
            // Las casillas, tan grandes como quepan (hasta 44 dp): en vertical caben las 8 columnas.
            val cell = ((if (wide) maxWidth * 0.55f else maxWidth) - RarityLabelWidth - 4.dp * 8) / 8
            val grid = @Composable { FeatherGrid(gameState, selected, cell.coerceAtMost(44.dp)) { selected = it } }
            val uses = @Composable { selected?.let { FeatherUses(gameState, it, onOpenTree) } }
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    grid()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) { uses() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    grid()
                    uses()
                }
            }
        }
        if (gameState.gameMode == GameMode.test) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WoodButton("+1 de cada", { FeatherRules.all.forEach(onAddForTesting) }, icon = GameIcon.Plus, debug = true)
                onDropForTesting?.let { drop ->
                    WoodButton("Soltar en el suelo", {
                        drop()
                        onDismiss()
                    }, debug = true)
                }
            }
        }
    }
}

/** La cuadrícula: el icono de cada elemento arriba, las estrellas de cada rareza a la izquierda. */
@Composable
private fun FeatherGrid(gameState: GameStateEntity, selected: FeatherEntity?, cell: Dp, onSelect: (FeatherEntity) -> Unit) {
    val gap = 4.dp
    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(RarityLabelWidth))
            for (element in PetElement.entries) {
                Row(Modifier.width(cell), horizontalArrangement = Arrangement.Center) { GameIconImage(element.gameIcon, 20.dp) }
            }
        }
        for (rarity in SpeciesRarity.MIN..SpeciesRarity.MAX) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                RarityLabel(rarity)
                for (element in PetElement.entries) {
                    val feather = FeatherEntity(element, rarity)
                    val count = FeatherRules.countOf(gameState, feather)
                    FeatherSlot(
                        feather, count, size = cell,
                        selected = feather == selected,
                        onClick = { onSelect(feather) },
                    )
                }
            }
        }
    }
}

private val RarityLabelWidth = 26.dp

/** La rareza de una fila: su número con una estrella, del color de su marco. */
@Composable
private fun RarityLabel(rarity: Int) {
    Row(Modifier.width(RarityLabelWidth), verticalAlignment = Alignment.CenterVertically) {
        Text("$rarity", style = GameUi.text(14.sp, rarityColor(rarity)))
        GameIconImage(GameIcon.Star, 11.dp)
    }
}

/**
 * Para qué sirve [feather]: la pluma grande → las habilidades que mejora; debajo, las mascotas que la
 * pueden gastar, cada una con las habilidades en las que puede aprender ya algo (tocar una abre su
 * árbol). Las que no (entrenando, no la conocen o ya lo aprendieron todo), apagadas.
 */
@Composable
private fun FeatherUses(gameState: GameStateEntity, feather: FeatherEntity, onOpenTree: (String, String) -> Unit) {
    val count = FeatherRules.countOf(gameState, feather)
    val skills = PetSkillsCatalog.combatSkills.filter { FeatherRules.fits(feather, it) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FeatherSlot(feather, count.takeIf { it > 0 }, size = 60.dp)
        Column {
            Text("${feather.element.label} · nivel ${feather.rarity}", style = GameUi.text(16.sp, rarityColor(feather.rarity)))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                GameIconImage(GameIcon.Play, 16.dp)
                for (skill in skills) skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(32.dp)) }
            }
        }
    }
    val pets = gameState.pets.filter { !it.isEgg && !it.species.isChick && it.progression.element == feather.element }
    if (pets.isEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GameIconImage(feather.element.gameIcon, 18.dp)
            Text(" Ninguna mascota de ${feather.element.label.lowercase()}", style = GameUi.noteText(14.sp))
        }
        return
    }
    val shape = RoundedCornerShape(8.dp)
    for (pet in pets) {
        val usable = if (pet.isTraining) emptyList() else FeatherRules.skillsFor(gameState, pet, feather)
        Row(
            Modifier.fillMaxWidth().widthIn(max = 340.dp).clip(shape).background(GameUi.Raised)
                .border(2.dp, if (usable.isNotEmpty() && count > 0) GameUi.Gold else GameUi.SurfaceEdge, shape)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            BirdFrame(pet.species, 44.dp, Modifier.alpha(if (usable.isEmpty()) 0.4f else 1f))
            Text(
                pet.name, style = GameUi.text(14.sp, if (usable.isEmpty()) GameUi.TextMuted else GameUi.TextLight),
                modifier = Modifier.weight(1f),
            )
            if (pet.isTraining) GameIconImage(GameIcon.Hourglass, 22.dp)
            for (skill in usable) {
                skill.icon?.let {
                    Image(
                        painterResource(it), skill.name,
                        // Con marco de botón: se toca para abrir su árbol y gastar la pluma.
                        Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(GameUi.Wood)
                            .border(2.dp, GameUi.Gold, RoundedCornerShape(8.dp)).padding(3.dp)
                            .clickable { onOpenTree(pet.id, skill.id) },
                    )
                }
            }
        }
    }
}
