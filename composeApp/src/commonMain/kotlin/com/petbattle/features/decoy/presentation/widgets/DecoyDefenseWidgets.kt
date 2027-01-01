package com.petbattle.features.decoy.presentation.widgets

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.DecoyKindPortrait
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.upgradeColor
import com.petbattle.design_system.components.upgradeDescription
import com.petbattle.design_system.components.upgradeIcon
import com.petbattle.design_system.components.upgradeName
import com.petbattle.features.decoy.domain.DecoyDefenseRules
import com.petbattle.features.decoy.domain.DecoyKind
import com.petbattle.features.decoy.domain.DecoyWave
import com.petbattle.features.decoy.game.DecoyDefense
import com.petbattle.features.decoy.game.DecoyTower
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import org.jetbrains.compose.resources.painterResource

/**
 * La fila del equipo, arriba del mapa: cada mascota con lo que cuesta colocarla. Tocar una sin colocar la elige para
 * colocarla ([onPick], marco dorado mientras está elegida: [placing]); tocar una ya colocada la enseña ([onPlaced]).
 * Si son muchas, la fila se desplaza en horizontal.
 */
@Composable
fun DecoyTeamStrip(
    game: DecoyDefense,
    team: List<PetEntity>,
    frame: Long,
    placing: String?,
    onPick: (String) -> Unit,
    onPlaced: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    frame
    val full = game.towers.size >= game.map.perches.size
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(GameUi.Surface.copy(alpha = 0.85f))
            .horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (pet in team) {
            val placed = game.towerOf(pet.id) != null
            val affordable = game.gold >= game.placeCost && !full
            val chosen = placing == pet.id
            val shape = RoundedCornerShape(10.dp)
            Column(
                Modifier.clip(shape)
                    .border(if (chosen) 3.dp else 1.dp, if (chosen) GameUi.Gold else GameUi.Outline, shape)
                    .clickable { if (placed) onPlaced(pet.id) else onPick(pet.id) }
                    .padding(horizontal = 4.dp, vertical = 1.dp)
                    .alpha(if (placed || affordable) 1f else 0.6f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BirdFrame(pet.species, 38.dp)
                if (placed) {
                    Text("✓", style = GameUi.text(12.sp, GameUi.Success))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GameIconImage(GameIcon.Coin, 12.dp)
                        Text(" ${game.placeCost}", style = GameUi.text(12.sp, if (affordable) GameUi.Gold else GameUi.Danger))
                    }
                }
            }
        }
    }
}

/**
 * Una mascota colocada, en la barra lateral: sus habilidades, cada una con las mejoras que ha aprendido (con su precio, o
 * ✓ las compradas), y debajo lo que hace la tocada y el botón para comprarla con el oro de la partida.
 */
@Composable
fun DecoyTowerPanel(game: DecoyDefense, tower: DecoyTower, frame: Long, onClose: () -> Unit, modifier: Modifier = Modifier) {
    frame
    var picked by remember(tower) { mutableStateOf<Pair<PetSkillEntity, SkillUpgrade>?>(null) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tower.fighter.name, style = GameUi.text(14.sp, GameUi.Gold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            WoodIconButton(GameIcon.Close, "Cerrar", onClose, size = 26.dp)
        }
        Text("Derribados: ${tower.downed}", style = GameUi.noteText(11.sp))
        for (skill in tower.skills) {
            val options = game.learnedOf(tower, skill)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(28.dp)) }
                if (options.isEmpty()) Text("Sin mejoras", style = GameUi.noteText(11.sp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (upgrade in options) {
                        val mine = upgrade in tower.upgradesOf(skill)
                        val next = game.isNext(tower, skill, upgrade)
                        val selected = picked == skill to upgrade
                        Column(
                            Modifier.clip(RoundedCornerShape(6.dp)).clickable { picked = skill to upgrade }.alpha(if (mine || next) 1f else 0.45f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier.size(26.dp).clip(CircleShape).background(if (mine) upgradeColor(upgrade.kind) else GameUi.Inset)
                                    .border(if (selected) 2.dp else 1.dp, if (selected) GameUi.Gold else upgradeColor(upgrade.kind), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { GameIconImage(upgradeIcon(upgrade, skill), 16.dp, contentDescription = upgradeName(upgrade, skill)) }
                            val price = DecoyDefenseRules.upgradePrice(skill, upgrade)
                            Text(
                                if (mine) "✓" else "$price",
                                style = GameUi.text(10.sp, if (mine) GameUi.Success else if (game.gold >= price) GameUi.Gold else GameUi.Danger),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        val (skill, upgrade) = picked ?: run {
            Text("Toca una mejora.", style = GameUi.noteText(12.sp))
            return@Column
        }
        Text(upgradeName(upgrade, skill), style = GameUi.text(12.sp, upgradeColor(upgrade.kind)), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(upgradeDescription(upgrade, skill), style = GameUi.bodyText(11.sp), maxLines = 3, overflow = TextOverflow.Ellipsis)
        when {
            upgrade in tower.upgradesOf(skill) -> Text("Comprada", style = GameUi.text(12.sp, GameUi.Success))
            !game.isNext(tower, skill, upgrade) -> Text("Antes, la anterior", style = GameUi.noteText(11.sp))
            else -> WoodButton(
                "Comprar · ${DecoyDefenseRules.upgradePrice(skill, upgrade)}",
                if (game.canBuy(tower, skill, upgrade)) ({ game.buy(tower, skill, upgrade) }) else null,
                Modifier.fillMaxWidth(), icon = GameIcon.Coin,
            )
        }
    }
}

/**
 * Lo que trae una oleada, en poco sitio (la barra lateral): el retrato de cada tipo con cuántos salen (en dorado, los que
 * aún no han salido) y su modificador.
 */
@Composable
fun DecoyWaveCompact(wave: DecoyWave, seen: Set<DecoyKind>) {
    for (row in wave.kinds.chunked(3)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            for (kind in row) {
                val count = wave.decoys.count { it.kind == kind }
                Row(Modifier.width(50.dp), verticalAlignment = Alignment.CenterVertically) {
                    DecoyKindPortrait(kind, 26.dp)
                    Text("×$count", style = GameUi.text(11.sp, if (kind in seen) Color.White else GameUi.Gold))
                }
            }
        }
    }
    wave.modifier?.let { Text(it.label, style = GameUi.text(12.sp, Color(0xFF9AD0FF))) }
}
