package com.petbattle.design_system.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_food.presentation.label
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_species.domain.diet
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.BondRules
import com.petbattle.shared_features.pet_status.domain.BondRules.hearts
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.SleepRules
import com.petbattle.shared_features.pet_species.domain.SleepRhythm
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Nivel de la mascota seleccionada (arriba en el centro): insignia con el número y barra de
 * experiencia (su nombre está en el panel de estados). Un polluelo muestra en su lugar el
 * huevo y cuánto le falta para crecer. El escudo toma el color de su rareza (tier). La
 * flechita de al lado despliega su ficha: especie, rareza (estrellas),
 * elemento, tipo, habilidad, bioma, biomas posibles y dieta.
 */
@Composable
fun LevelBadge(pet: PetEntity, modifier: Modifier = Modifier) {
    var showInfo by remember { mutableStateOf(false) }
    val arrow by animateFloatAsState(if (showInfo) 180f else 0f)
    val chick = pet.species.isChick
    val progression = pet.progression
    val (fraction, caption) = if (chick) {
        val eaten = GrowthRules.mealsEaten(pet)
        eaten.toFloat() / GrowthRules.MEALS_TO_GROW to "Crecimiento $eaten / ${GrowthRules.MEALS_TO_GROW}"
    } else if (PetProgression.isMaxLevel(progression)) {
        1f to "Nivel máximo"
    } else {
        PetProgression.levelProgress(progression).toFloat() to "${progression.xp} / ${PetProgression.xpToNextLevel(progression.level)} XP"
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Con el vínculo al máximo, el escudo va sobre un corazón (sin cambiar el tamaño del hueco).
            val heartFrame = !chick && pet.hearts >= BondRules.MAX_HEARTS
            Box(if (heartFrame) Modifier.drawBehind { drawHeartFrame() } else Modifier, contentAlignment = Alignment.Center) {
                // El escudo toma el color de su rareza (tier).
                GameIconImage(if (chick) GameIcon.Egg else tierShield(pet.tier), 50.dp)
                if (!chick) OutlinedText("${progression.level}", GameUi.title(20.sp), Modifier.offset(y = (-2).dp), outlineWidth = 5f)
            }
            Column(Modifier.offset(x = (-6).dp)) {
                GameBar(fraction, if (chick) GameUi.Green else GameUi.Purple, Modifier.width(170.dp), height = 16.dp)
                // Sobre la escena (cualquier fondo): con contorno.
                OutlinedText(caption, GameUi.title(13.sp), Modifier.padding(start = 8.dp, top = 1.dp), outlineWidth = 4f)
            }
            GameIconImage(
                GameIcon.ArrowDown, 26.dp,
                Modifier.clip(RoundedCornerShape(50)).clickable { showInfo = !showInfo }.rotate(arrow),
                if (showInfo) "Ocultar ficha" else "Ver ficha",
            )
        }
        AnimatedVisibility(showInfo) { PetSheet(pet) }
    }
}

/**
 * Corazón rosa detrás del escudo de nivel (vínculo al máximo): más grande que el escudo, para que
 * asomen sus dos lóbulos por arriba y la punta por abajo, con el mismo contorno oscuro que la madera.
 */
private fun DrawScope.drawHeartFrame() {
    val w = size.width * 1.5f
    val h = size.height * 1.45f
    val left = (size.width - w) / 2
    val top = (size.height - h) / 2 - size.height * 0.04f
    // Contorno del corazón (de 0 a 1 en cada eje).
    fun heart(inset: Float) = Path().apply {
        fun p(x: Float, y: Float) = Offset(left + inset + x * (w - 2 * inset), top + inset + y * (h - 2 * inset))
        val start = p(0.5f, 0.97f)
        moveTo(start.x, start.y)
        fun c(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
            val a = p(x1, y1)
            val b = p(x2, y2)
            val e = p(x3, y3)
            cubicTo(a.x, a.y, b.x, b.y, e.x, e.y)
        }
        c(0.15f, 0.72f, 0f, 0.47f, 0f, 0.3f)
        c(0f, 0.12f, 0.14f, 0.02f, 0.28f, 0.02f)
        c(0.38f, 0.02f, 0.46f, 0.08f, 0.5f, 0.17f)
        c(0.54f, 0.08f, 0.62f, 0.02f, 0.72f, 0.02f)
        c(0.86f, 0.02f, 1f, 0.12f, 1f, 0.3f)
        c(1f, 0.47f, 0.85f, 0.72f, 0.5f, 0.97f)
        close()
    }
    val outline = 3.dp.toPx()
    drawPath(heart(0f), GameUi.Outline, style = Stroke(width = outline * 2))
    drawPath(heart(0f), Brush.verticalGradient(listOf(HeartLight, HeartDark), top, top + h))
    // Brillo en el lóbulo izquierdo.
    drawOval(Color.White.copy(alpha = 0.45f), Offset(left + w * 0.12f, top + h * 0.1f), Size(w * 0.16f, h * 0.1f))
}

private val HeartLight = Color(0xFFFF8FB0)
private val HeartDark = Color(0xFFE0356A)

/**
 * Ficha de la mascota: especie, elemento, tipo, habilidad, dónde vive, sus biomas posibles y
 * su dieta (o, si es polluelo, cómo va a crecer).
 */
@Composable
private fun PetSheet(pet: PetEntity) {
    // Altura limitada con scroll: en un móvil en horizontal no cabe entera.
    // Sobre una superficie oscura, para que se lea.
    InsetPanel(Modifier.padding(top = 6.dp).width(300.dp).heightIn(max = 250.dp), padding = PaddingValues(0.dp)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp)) {
            SheetLine(null, "Especie", pet.species.label)
            TierLine(pet.tier)
            if (pet.species.isChick) {
                val destined = pet.destinedSpecies
                if (destined != null) {
                    // Hijo de una pareja: su especie ya está decidida, coma lo que coma.
                    Text(
                        "Nació de una pareja: aún no tiene elementos, pero al crecer será como sus padres.",
                        style = GameUi.noteText(13.sp),
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    SheetLine(null, "Crecerá a", destined.label)
                    SheetLine(null, "Comidas", "${GrowthRules.mealsEaten(pet)} / ${GrowthRules.MEALS_TO_GROW}")
                } else {
                    val favourites = pet.meals.filterValues { it > 0 && it == pet.meals.values.maxOrNull() }.keys
                    Text(
                        "Aún no tiene elementos: al crecer será una especie de su bioma que coma su comida favorita.",
                        style = GameUi.noteText(13.sp),
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    SheetLine(null, "Comidas", "${GrowthRules.mealsEaten(pet)} / ${GrowthRules.MEALS_TO_GROW}")
                    SheetLine(null, "Favorita", favourites.joinToString { it.label.lowercase() }.ifEmpty { "todavía ninguna" })
                }
            } else {
                val skills = pet.progression
                // Lo que lleva al duelo: su pasiva, la automática (o la básica) y la manual.
                val attacks = listOfNotNull(
                    PetSkillsCatalog.combatSkill(skills.passiveSkillId),
                    PetSkillsCatalog.autoSkillFor(skills),
                    PetSkillsCatalog.manualSkillFor(skills),
                )
                SheetLine(skills.element.gameIcon, "Elemento primario", skills.element.label)
                SheetLine(
                    skills.secondaryElements.firstOrNull()?.gameIcon, "Elementos secundarios",
                    skills.secondaryElements.joinToString { it.label }.ifEmpty { "ninguno" },
                )
                if (attacks.size == 1) {
                    SheetLine(skills.element.gameIcon, "Habilidad", "${attacks[0].name}: ${attacks[0].description}")
                } else {
                    SheetLine(skills.element.gameIcon, "Habilidades", attacks.joinToString { it.name })
                }
            }
            SheetLine(GameIcon.Biome, "Vive en", pet.biome.label.lowercase())
            // Su horario de sueño (SleepRules): se duerme sola a esas horas.
            val rhythm = SleepRules.rhythmOf(pet)
            SheetLine(
                if (rhythm == SleepRhythm.nocturnal) GameIcon.Sleep else GameIcon.Wake,
                rhythm.label,
                "duerme " + SleepRules.sleepHoursText(rhythm),
            )
            if (pet.species.isChick) {
                SheetLine(GameIcon.Feed, "Come", "de todo")
            } else {
                SheetLine(GameIcon.Feed, "Come", pet.species.diet.joinToString { it.label.lowercase() })
            }
        }
    }
}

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
