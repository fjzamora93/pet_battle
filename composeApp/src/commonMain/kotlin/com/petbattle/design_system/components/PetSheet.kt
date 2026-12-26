package com.petbattle.design_system.components

import com.petbattle.shared_features.species_cards.domain.SpeciesLevels
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_food.presentation.label
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_species.domain.SleepRhythm
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.SleepRules
import com.petbattle.shared_features.pet_status.domain.TrainingRules
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Ficha de la mascota (pestaña Info del panel de estados, StatsPanel): arriba su nivel y la barra de
 * experiencia (un polluelo, lo que le falta para crecer; una que entrena, lo que le falta a la mejora,
 * con el reloj de arena para terminar ya con diamantes si hay [onSpeedUp]); debajo, el nombre (con un lápiz
 * para cambiarlo, si hay [onRename]), especie, rareza,
 * elementos primario y secundarios (las habilidades están en el libro), los biomas de su especie, su
 * horario de sueño y, con iconos, lo que come (o, si es polluelo, cómo va a crecer).
 */
@Composable
fun PetSheet(
    pet: PetEntity,
    /** Modo de pruebas: sube (+1) o baja (−1) su nivel a mano; null en la partida normal. */
    onChangeLevel: ((Int) -> Unit)? = null,
    /** Abre la ventana de acelerar el crecimiento (polluelo) o el entrenamiento; null: sin reloj de arena. */
    onSpeedUp: (() -> Unit)? = null,
    /** Abre la ventana de cambiarle el nombre; null: sin lápiz. */
    onRename: (() -> Unit)? = null,
    /** El nivel de su especie (SpeciesCardRules.levelOf); null: no se enseña. */
    speciesLevel: Int? = null,
    /** Abre la información de su especie, con lo que da cada nivel. */
    onSpeciesInfo: (() -> Unit)? = null,
) {
    // Ya va sobre una superficie oscura: sin más cajas.
    Column {
        LevelLine(pet, onSpeedUp)
        // Modo de pruebas: el nivel se cambia a mano (no se gana experiencia), y con él los puntos de habilidad.
        if (onChangeLevel != null) {
            Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Nivel ${pet.progression.level} · ${pet.progression.skillPoints} pts", style = GameUi.text(13.sp), modifier = Modifier.weight(1f))
                WoodButton("−", if (pet.progression.level > 0) ({ onChangeLevel(-1) }) else null)
                WoodButton("+", if (pet.progression.level < PetProgression.MAX_LEVEL) ({ onChangeLevel(1) }) else null)
            }
        }
        Row(
            (if (onRename != null) Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Cambiar el nombre", onClick = onRename) else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SheetLine(null, "Nombre", pet.name)
            if (onRename != null) GameIconImage(GameIcon.Pencil, 24.dp, Modifier.padding(start = 6.dp), "Cambiar el nombre")
        }
        SheetLine(null, "Especie", pet.species.label)
        TierLine(pet.tier)
        // El nivel de su especie, que sube con las cartas (el polluelo aún no tiene especie).
        if (speciesLevel != null && !pet.species.isChick) {
            Row(
                if (onSpeciesInfo != null) Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClickLabel = "Ver las mejoras de su especie", onClick = onSpeciesInfo) else Modifier,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SheetLine(GameIcon.Cards, "Nivel de especie", "$speciesLevel de ${SpeciesLevels.MAX_LEVEL}")
                if (onSpeciesInfo != null) GameIconImage(GameIcon.Info, 22.dp, Modifier.padding(start = 6.dp), "Ver las mejoras de su especie")
            }
        }
        if (pet.species.isChick) {
            val destined = pet.destinedSpecies
            if (destined != null) {
                SheetLine(null, "Crecerá a", destined.label)
            } else {
                val favourites = pet.meals.filterValues { it > 0 && it == pet.meals.values.maxOrNull() }.keys
                SheetLine(null, "Favorita", favourites.joinToString { it.label.lowercase() }.ifEmpty { "todavía ninguna" })
            }
            SheetLine(null, "Comidas", "${GrowthRules.mealsEaten(pet)}")
            heritageNote(pet)?.let { Text(it, style = GameUi.noteText(12.sp), modifier = Modifier.padding(vertical = 2.dp)) }
        } else {
            val skills = pet.progression
            SheetLine(skills.element.gameIcon, "Elemento primario", skills.element.label)
            for (element in skills.secondaryElements) SheetLine(element.gameIcon, "Elemento secundario", element.label)
        }
        // Los biomas en los que puede vivir su especie (el polluelo, el suyo).
        val biomes = pet.species.biomes.ifEmpty { listOf(pet.biome) }
        SheetLine(GameIcon.Biome, "Bioma", biomes.joinToString { it.label.lowercase() })
        // Su horario de sueño (SleepRules): se duerme sola a esas horas.
        val rhythm = SleepRules.rhythmOf(pet)
        SheetLine(if (rhythm == SleepRhythm.nocturnal) GameIcon.Sleep else GameIcon.Wake, "Sueño", SleepRules.sleepHoursText(rhythm))
        // Lo que come, con el icono de cada comida (el polluelo, de todo).
        val foods = if (pet.species.isChick) Food.shop else pet.species.diet
        Row(Modifier.padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            GameIconImage(GameIcon.Feed, 22.dp, Modifier.padding(end = 2.dp))
            for (food in foods) GameIconImage(food.icon, 26.dp, contentDescription = food.label)
        }
    }
}

/** Lo que pasará al crecer una cría de pareja: lo que hereda y que sus padres se van (InheritanceRules); null en las demás. */
fun heritageNote(pet: PetEntity): String? =
    if (!pet.isBredChild) null
    else "Al crecer heredará todo lo que saben ${pet.parents.joinToString(" y ") { it.name }}, y ellos se irán para siempre."

/** Rareza: su nombre y las estrellas (doradas las que tiene, apagadas las que no). */
@Composable
private fun TierLine(tier: Int) {
    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = GameUi.Gold)) { append("Rareza: ") }
                append(tierLabel(tier))
            },
            style = GameUi.text(13.sp),
            modifier = Modifier.padding(end = 6.dp),
        )
        for (i in SpeciesRarity.MIN..SpeciesRarity.MAX) {
            GameIconImage(GameIcon.Star, 18.dp, Modifier.alpha(if (i <= tier) 1f else 0.25f))
        }
    }
}

/**
 * Nivel (escudo del color de su rareza con el número) y barra de experiencia; un polluelo, lo que le
 * falta para crecer, y una que entrena, lo que le falta a la mejora, con el reloj de arena ([onSpeedUp]).
 */
@Composable
private fun LevelLine(pet: PetEntity, onSpeedUp: (() -> Unit)?) {
    val chick = pet.species.isChick
    val progression = pet.progression
    val now = rememberNowMillis()
    val (fraction, caption) = if (chick) {
        val left = GrowthRules.remainingMs(pet, now)
        // Hacen falta las dos cosas: el tiempo y haber comido.
        GrowthRules.progress(pet, now) to when {
            GrowthRules.hasEaten(pet) -> "Crece en ${formatDuration(left)}"
            GrowthRules.awaitsKnownMeal(pet) && left > 0 -> "Crece en ${formatDuration(left)}"
            GrowthRules.awaitsKnownMeal(pet) -> "Pide ${GrowthRules.requestedMeal(pet)?.label.orEmpty().lowercase()}"
            left > 0 -> "Crece en ${formatDuration(left)}, si come"
            else -> "Solo le falta comer"
        }
    } else if (pet.isTraining) {
        TrainingRules.progress(pet, now) to "Entrenando · ${formatDuration(TrainingRules.remainingMs(pet, now))}"
    } else if (PetProgression.isMaxLevel(progression)) {
        1f to "Nivel máximo"
    } else {
        PetProgression.levelProgress(progression).toFloat() to "${progression.xp} / ${PetProgression.xpToNextLevel(progression.level)} XP"
    }
    Row(Modifier.padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        PetShield(pet, 40.dp)
        Column(Modifier.weight(1f).padding(start = 6.dp)) {
            GameBar(fraction, if (chick || pet.isTraining) GameUi.Green else GameUi.Purple, Modifier.fillMaxWidth(), height = 12.dp)
            Text(caption, style = GameUi.text(12.sp), modifier = Modifier.padding(top = 1.dp))
        }
        if (onSpeedUp != null && (chick && GrowthRules.remainingMs(pet, now) > 0 || pet.isTraining)) {
            WoodIconButton(GameIcon.Hourglass, "Terminar ya", onSpeedUp, Modifier.padding(start = 4.dp), size = 36.dp, badge = GameIcon.Diamond)
        }
    }
}

/** Escudo del color de la rareza de [pet] con su nivel dentro (el polluelo, sin número: aún no tiene). */
@Composable
fun PetShield(pet: PetEntity, size: Dp) {
    Box(contentAlignment = Alignment.Center) {
        GameIconImage(tierShield(pet.tier), size)
        if (!pet.species.isChick) {
            OutlinedText("${pet.progression.level}", GameUi.title((size.value * 0.4f).sp), Modifier.offset(y = (-2).dp), outlineWidth = 4f)
        }
    }
}

/** Nombre de cada rareza. */
fun tierLabel(tier: Int) = when (tier) {
    1 -> "Común"
    2 -> "Poco común"
    3 -> "Raro"
    4 -> "Épico"
    else -> "Legendario"
}

/** Escudo del nivel del color de cada rareza. */
fun tierShield(tier: Int) = when (tier) {
    1 -> GameIcon.Tier1
    2 -> GameIcon.Tier2
    3 -> GameIcon.Tier3
    4 -> GameIcon.Tier4
    else -> GameIcon.Tier5
}

/** Una línea de la ficha: icono opcional, título en dorado y valor. */
@Composable
private fun SheetLine(icon: GameIcon?, title: String, value: String) {
    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) GameIconImage(icon, 22.dp, Modifier.padding(end = 6.dp))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = GameUi.Gold)) { append("$title: ") }
                append(value)
            },
            style = GameUi.text(13.sp),
        )
    }
}

/** Icono del juego de cada elemento (lo usan también la cuadrícula de habilidades y su diálogo). */
val PetElement.gameIcon get() = when (this) {
    PetElement.fire -> GameIcon.Fire
    PetElement.air -> GameIcon.Air
    PetElement.electric -> GameIcon.Electric
    PetElement.water -> GameIcon.Water
    PetElement.earth -> GameIcon.Earth
    PetElement.blood -> GameIcon.Blood
    // Los iconos de luz y oscuridad.
    PetElement.darkness -> GameIcon.Darkness
    PetElement.light -> GameIcon.Light
}
