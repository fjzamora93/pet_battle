package com.petbattle.features.combat.presentation.widgets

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.upgradeColor
import com.petbattle.design_system.components.upgradeDescription
import com.petbattle.design_system.components.upgradeIcon
import com.petbattle.design_system.components.upgradeName
import com.petbattle.features.combat.domain.BetaCampaign
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import org.jetbrains.compose.resources.painterResource

/** Las habilidades que lleva la mascota que lucha: la pasiva y sus activas. */
private fun DuelGame.playerSkills(): List<PetSkillEntity> = (listOfNotNull(player.fighter.passiveSkill) + player.fighter.skills).distinct()

/** Si la mascota que lucha puede comprar ya alguna mejora (campaña Beta). */
fun DuelGame.canBuySomething(): Boolean {
    val run = beta ?: return false
    val id = player.fighter.petId
    return playerSkills().any { skill -> run.unlockedBy(id, skill).any { run.canBuy(id, skill, it) } }
}

/**
 * Las **mejoras** de la mascota que lucha, una fila por habilidad, y debajo lo que hace la que se toca. En la campaña Beta,
 * las que ha aprendido, para comprarlas con el oro del combate; en los demás combates, las que lleva, solo para verlas.
 * Está en la pestaña Mejoras de la barra lateral ([narrow]: el botón, debajo del texto) y en la pausa de la Beta (BetaPause).
 */
@Composable
fun CombatUpgrades(game: DuelGame, frame: Long, modifier: Modifier = Modifier, narrow: Boolean = false) {
    frame // lo que cambia en el juego se vuelve a pintar en cada fotograma
    val run = game.beta
    val player = game.player
    val id = player.fighter.petId
    var picked by remember(id) { mutableStateOf<Pair<PetSkillEntity, SkillUpgrade>?>(null) }
    val rows = game.playerSkills().map { skill ->
        skill to (run?.unlockedBy(id, skill) ?: SkillUpgrades.optionsFor(skill).filter { it in player.upgradesOf(skill) })
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((skill, options) in rows) {
            val owned = player.upgradesOf(skill)
            UpgradeRow(
                skill, options, owned, next = options.filter { run?.isNext(id, skill, it) == true }, gold = run?.gold,
                selected = picked?.takeIf { it.first == skill }?.second, narrow,
            ) { picked = skill to it }
        }
        if (narrow) Spacer(Modifier.weight(1f))
        val (skill, upgrade) = picked ?: run {
            Box(Modifier.fillMaxWidth().height(if (narrow) 24.dp else 62.dp), Alignment.CenterStart) {
                if (rows.any { it.second.isNotEmpty() }) Text("Toca una mejora.", style = GameUi.noteText(13.sp))
            }
            return@Column
        }
        val text = @Composable { m: Modifier ->
            Column(m) {
                Text(upgradeName(upgrade, skill), style = GameUi.text(13.sp, upgradeColor(upgrade.kind)), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(upgradeDescription(upgrade, skill), style = GameUi.bodyText(11.sp), maxLines = if (narrow) 5 else 3, overflow = TextOverflow.Ellipsis)
            }
        }
        val action = @Composable {
            when {
                run == null || id == null -> Unit
                upgrade in player.upgradesOf(skill) -> Text("Comprada", style = GameUi.text(13.sp, GameUi.Success))
                !run.isNext(id, skill, upgrade) -> Text("Antes, la anterior", style = GameUi.noteText(12.sp))
                else -> WoodButton(
                    "Comprar · ${BetaCampaign.priceOf(skill, upgrade)}",
                    if (run.canBuy(id, skill, upgrade)) ({ game.buyUpgrade(id, skill, upgrade) }) else null, icon = GameIcon.Coin,
                )
            }
        }
        if (narrow) {
            text(Modifier.fillMaxWidth())
            Box(Modifier.align(Alignment.CenterHorizontally)) { action() }
        } else {
            // Siempre con el mismo alto: la pausa no cambia de tamaño al tocar.
            Row(Modifier.fillMaxWidth().height(62.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                text(Modifier.weight(1f))
                action()
            }
        }
    }
}

/**
 * Una habilidad ([skill]) y sus mejoras [options] en fila: las [owned], llenas y con ✓; las demás, con su precio (en rojo si
 * no alcanza el [gold]) y apagadas si aún no les toca ([next]). Sin [gold] no hay nada que comprar: ni precios ni ✓.
 */
@Composable
private fun UpgradeRow(
    skill: PetSkillEntity, options: List<SkillUpgrade>, owned: List<SkillUpgrade>, next: List<SkillUpgrade>, gold: Int?,
    selected: SkillUpgrade?, narrow: Boolean, onSelect: (SkillUpgrade) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (narrow) 5.dp else 8.dp)) {
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(if (narrow) 30.dp else 40.dp)) }
        if (options.isEmpty()) Text(if (narrow) "Sin mejoras" else "${skill.name}: sin mejoras aprendidas", style = GameUi.noteText(12.sp))
        Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (upgrade in options) {
                val mine = upgrade in owned
                Column(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { onSelect(upgrade) }.alpha(if (mine || upgrade in next) 1f else 0.45f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(38.dp).clip(CircleShape).background(if (mine) upgradeColor(upgrade.kind) else GameUi.Inset)
                            .border(if (selected == upgrade) 3.dp else 2.dp, if (selected == upgrade) GameUi.Gold else upgradeColor(upgrade.kind), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { GameIconImage(upgradeIcon(upgrade, skill), 24.dp, contentDescription = upgradeName(upgrade, skill)) }
                    if (gold != null) {
                        val price = BetaCampaign.priceOf(skill, upgrade)
                        Text(
                            if (mine) "✓" else "$price",
                            style = GameUi.text(12.sp, if (mine) GameUi.Success else if (gold >= price) GameUi.Gold else GameUi.Danger),
                        )
                    }
                }
            }
        }
    }
}
