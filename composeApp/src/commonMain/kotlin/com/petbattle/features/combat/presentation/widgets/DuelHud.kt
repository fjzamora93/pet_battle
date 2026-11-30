package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameBar
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.DuelFighter
import com.petbattle.shared_features.pet_skills.presentation.icon
import org.jetbrains.compose.resources.painterResource
import kotlin.math.ceil

/**
 * Ficha de un luchador: su pájaro, nombre y nivel, las habilidades con las que ataca (sus
 * iconos; el nombre si solo es una) y su barra de vida ([health] de 0 a 100: la satisfacción global con la que empezó, menos el daño).
 */
@Composable
fun FighterCard(fighter: DuelFighter, health: Double, modifier: Modifier = Modifier, isPlayer: Boolean) {
    WoodPanel(modifier.width(230.dp)) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            BirdFrame(fighter.species, 44.dp)
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "${fighter.name} · Nv.${fighter.level}", style = GameUi.text(14.sp),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    for (skill in fighter.skills) {
                        skill.icon?.let {
                            Image(painterResource(it), skill.name, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                    }
                    fighter.skills.singleOrNull()?.let {
                        Text(it.name, style = GameUi.text(11.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GameBar(
                        (health / 100.0).toFloat(),
                        if (isPlayer) GameUi.Green else Color(0xFFE0533F),
                        Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("${ceil(health).toInt()}", style = GameUi.text(12.sp))
                }
            }
        }
    }
}

/** Cartel del final: quién ha ganado y el botón para salir del combate. */
@Composable
fun DuelResult(playerWon: Boolean, winnerName: String, onExit: () -> Unit, modifier: Modifier = Modifier) {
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
            Spacer(Modifier.height(12.dp))
            WoodButton("Salir", onExit)
        }
    }
}
