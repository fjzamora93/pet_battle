package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameBar
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.presentation.game.DuelFlyer
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import org.jetbrains.compose.resources.painterResource
import kotlin.math.ceil
import kotlin.math.roundToInt

/** Ancho de la barra lateral del duelo (fuera de la arena): estrecha, para que la arena mande. */
val DuelSidebarWidth = 150.dp

/**
 * Ficha de un luchador en la barra lateral del duelo: su pájaro, nombre y nivel, su vida, sus
 * dos habilidades (automática y al tocar) y sus stats de combate de ahora: daño por golpe
 * ([hitDamage]), confianza, velocidad de ataque (con lo que la cambie el duelo) y, si los tiene,
 * resistencia (tierra) y prisa (aire). La barra de vida grande va bajo el pájaro, en la arena.
 */
@Composable
fun FighterCard(flyer: DuelFlyer, hitDamage: Double, isPlayer: Boolean, modifier: Modifier = Modifier) {
    val fighter = flyer.fighter
    WoodPanel(modifier.width(DuelSidebarWidth - 12.dp)) {
        Column(Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BirdFrame(fighter.species, 32.dp)
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(
                        fighter.name, style = GameUi.text(12.sp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${if (isPlayer) "Tú" else "Rival"} · Nv.${fighter.level}",
                        style = GameUi.text(10.sp, if (isPlayer) GameUi.Gold else Color(0xFFFFB4A8)),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                GameBar(
                    flyer.healthFraction.toFloat(),
                    if (isPlayer) GameUi.Green else Color(0xFFE0533F),
                    Modifier.weight(1f),
                )
                Spacer(Modifier.width(4.dp))
                Text("${ceil(flyer.health).toInt()}", style = GameUi.text(11.sp))
            }
            SkillLine(fighter.autoSkill)
            fighter.manualSkill?.let { SkillLine(it) }
            StatLine("Daño por golpe", "${hitDamage.roundToInt()}")
            StatLine("Confianza", "${flyer.confidence.roundToInt()}")
            StatLine("Vel. ataque", "${(flyer.attackSpeedRatio * 100).roundToInt()} %")
            if (flyer.resistance > 0.0) StatLine("Resistencia", "${(flyer.resistance * 100).roundToInt()} %", GameUi.Gold)
            if (flyer.haste > 0.0) StatLine("Prisa", "+${(flyer.haste * 100).roundToInt()} %", GameUi.Gold)
        }
    }
}

/** Icono y nombre de una habilidad, en pequeño. */
@Composable
private fun SkillLine(skill: PetSkillEntity) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(16.dp)) }
        Spacer(Modifier.width(4.dp))
        Text(skill.name, style = GameUi.text(10.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Una línea "nombre ..... valor" de la ficha. */
@Composable
private fun StatLine(label: String, value: String, color: Color = Color.White) {
    Row {
        Text(label, style = GameUi.text(10.sp, Color(0xCCFFFFFF)), modifier = Modifier.weight(1f))
        Text(value, style = GameUi.text(10.sp, color))
    }
}

/** Cartel del final: quién ha ganado, el oro que se lleva tu mascota ([gold]) y el botón para salir. */
@Composable
fun DuelResult(playerWon: Boolean, winnerName: String, gold: Int, onExit: () -> Unit, modifier: Modifier = Modifier) {
    WoodPanel(modifier) {
        Column(
            Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                if (playerWon) "¡Victoria!" else "Derrota",
                style = GameUi.text(26.sp, if (playerWon) GameUi.Gold else Color.White),
            )
            Spacer(Modifier.height(4.dp))
            Text("$winnerName gana el combate", style = GameUi.text(16.sp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text("+$gold de oro", style = GameUi.text(16.sp, GameUi.Gold))
            Spacer(Modifier.height(12.dp))
            WoodButton("Salir", onExit)
        }
    }
}

/**
 * Habilidad manual del jugador (abajo, en el centro): su icono con un aro que se va llenando
 * mientras se recarga ([readyFraction] de 0 a 1) y, cuando está lista, la indicación de tocar la
 * pantalla. No recoge toques: los toques los recoge la arena, que la lanza hacia el punto tocado.
 */
@Composable
fun ManualSkillIndicator(skill: PetSkillEntity, readyFraction: Double, modifier: Modifier = Modifier) {
    val ready = readyFraction >= 1.0
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(50.dp).clip(CircleShape).background(GameUi.Inset)
                    .border(2.dp, if (ready) GameUi.Gold else GameUi.Outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                skill.icon?.let {
                    Image(painterResource(it), skill.name, Modifier.size(36.dp).alpha(if (ready) 1f else 0.45f))
                }
            }
            if (!ready) {
                Canvas(Modifier.size(58.dp)) {
                    val stroke = 4.dp.toPx()
                    drawArc(
                        GameUi.Gold, startAngle = -90f, sweepAngle = 360f * readyFraction.toFloat(), useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            if (ready) "¡Toca para lanzar ${skill.name}!" else skill.name,
            style = GameUi.text(13.sp, if (ready) GameUi.Gold else Color.White),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
