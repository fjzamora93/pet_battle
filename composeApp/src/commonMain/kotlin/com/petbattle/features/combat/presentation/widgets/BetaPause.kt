package com.petbattle.features.combat.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.CardFace
import com.petbattle.design_system.components.CardPicker
import com.petbattle.design_system.components.GameBar
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.features.combat.domain.BetaCard
import com.petbattle.features.combat.presentation.game.BetaRun
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.shared_features.pet_skills.presentation.icon

/** El dibujo y el color de cada carta de la campaña Beta. */
private val BetaCard.face: CardFace
    get() = when (this) {
        BetaCard.claws -> CardFace(label, text, GameIcon.Damage, Color(0xFF9A3B4E))
        BetaCard.rhythm -> CardFace(label, text, GameIcon.Hourglass, Color(0xFF2F6F7A))
        BetaCard.wings -> CardFace(label, text, GameIcon.Speed, Color(0xFF34699A))
        BetaCard.hide -> CardFace(label, text, GameIcon.Defend, Color(0xFF7A5A2A))
        BetaCard.bandage -> CardFace(label, text, GameIcon.Confidence, Color(0xFF3F7A45))
        BetaCard.thirst -> CardFace(label, text, GameIcon.Blood, Color(0xFF8E2F2F))
        BetaCard.loot -> CardFace(label, text, GameIcon.Coin, Color(0xFF8A6A1E))
        BetaCard.doubleEdge -> CardFace(label, text, GameIcon.Combat, Color(0xFF5A4796))
    }

/**
 * La pausa entre oleadas de la campaña Beta (BetaRun): primero, elegir una carta de dos; después, a la izquierda **quién
 * sale** a la siguiente (se toca) y, a la derecha, las mejoras que ha aprendido, para comprarlas con el oro del combate.
 */
@Composable
fun BetaPause(game: DuelGame, run: BetaRun, frame: Long, modifier: Modifier = Modifier) {
    frame // lo que cambia en el juego se vuelve a pintar en cada fotograma
    val choices = run.cardChoices
    if (choices.isNotEmpty()) {
        CardPicker(
            "Oleada ${game.wave} superada: elige una carta", choices.map { it.face }, game.wave,
            onPick = { game.pickCard(choices[it]) }, modifier,
        )
        return
    }
    val fighter = game.player.fighter
    WoodPanel(modifier.widthIn(max = 600.dp)) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedText("Antes de la oleada ${game.wave + 1}", GameUi.title(18.sp), Modifier.weight(1f))
                BetaGold(run.gold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InsetPanel(Modifier.width(168.dp)) {
                    Text("Sale a luchar", style = GameUi.text(13.sp, GameUi.Gold))
                    // En el orden de siempre, aunque se cambie quién sale.
                    for (member in game.team.sortedBy { it.fighter.petId }) TeamRow(member) { member.fighter.petId?.let(game::switchTo) }
                }
                InsetPanel(Modifier.weight(1f)) {
                    Text("Mejoras de ${fighter.name}", style = GameUi.text(13.sp, GameUi.Gold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    CombatUpgrades(game, frame)
                }
            }
            WoodButton("Siguiente oleada", run::next, Modifier.align(Alignment.CenterHorizontally), icon = GameIcon.Play)
        }
    }
}

/** El oro de combate que queda ([gold]; el número, no BetaRun: así Compose ve cuándo cambia). */
@Composable
fun BetaGold(gold: Int, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        GameIconImage(GameIcon.Coin, 20.dp, contentDescription = "Oro del combate")
        OutlinedText("$gold", GameUi.title(16.sp, GameUi.Gold), outlineWidth = 4f)
    }
}

/** Una mascota del equipo, con la vida que le queda; la que sale, con el marco dorado. */
@Composable
private fun TeamRow(member: DuelGame.TeamMember, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(GameUi.Raised)
            .border(if (member.active) 3.dp else 1.dp, if (member.active) GameUi.Gold else GameUi.SurfaceEdge, shape)
            .clickable(enabled = !member.active, onClick = onClick).padding(5.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BirdFrame(member.fighter.species, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(member.fighter.name, style = GameUi.text(12.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            val fraction = (member.health / member.fighter.health).toFloat().coerceIn(0f, 1f)
            GameBar(fraction, if (fraction < 0.35f) GameUi.Danger else GameUi.Success, Modifier.fillMaxWidth(), height = 9.dp)
        }
    }
}

