package com.petbattle.design_system.components

import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.features.combat.presentation.game.DuelGame
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.petbattle.features.combat.presentation.widgets.CombatLessonStep
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_status.domain.entities.CombatControls
import com.petbattle.shared_features.pet_status.domain.entities.CombatMode
import org.jetbrains.compose.resources.painterResource

/** Ancho de la barra lateral del duelo (fuera de la arena): estrecha, para que la arena mande. */
val DuelSidebarWidth = 180.dp

/**
 * La barra lateral del combate y del señuelo, a la derecha y fuera de la arena, a todo el alto. Con [tabbed] (el combate) lleva
 * dentro unas pestañas laterales (SideFolderTabs): más ancha, lo que ocupan sus lengüetas, y pegada al borde derecho.
 */
@Composable
fun DuelSidebar(tabbed: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        // El margen del sistema (muesca, barra de navegación) va por fuera del ancho de la barra:
        // el contenido usa siempre todo su ancho.
        Modifier.fillMaxHeight().background(GameUi.Surface).safeDrawingPadding()
            .width(if (tabbed) DuelSidebarWidth + SideFolderTabsRail else DuelSidebarWidth)
            .padding(start = if (tabbed) 3.dp else 6.dp, end = if (tabbed) 0.dp else 6.dp, top = 4.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

/**
 * Los **controles** de tu pájaro en la barra lateral (en el combate, su pestaña; en el señuelo, toda la barra), de arriba abajo:
 * - los tres **modos** ([CombatMode]), de los que solo se elige uno: movimiento automático (se ataca tocando la
 *   arena), ataque automático (se mueve tocando la arena) o combate automático (las dos cosas, solas);
 * - abajo del todo, la **barra de habilidades** ([SkillBar]): atacando a mano, la que se toca pasa a ser la manual y
 *   la otra, la automática.
 *
 * Cambian [game] al momento y avisan con [onControls] de cómo quedan, para recordarlos en el siguiente combate.
 * Con [lesson] (el combate de prácticas del tutorial) solo responde el modo que pide ese paso, señalado
 * con una flecha; al elegirlo, avisa con [onLessonDone].
 */
@Composable
fun DuelControls(
    game: DuelGame,
    frame: Long,
    onControls: (CombatControls) -> Unit,
    modifier: Modifier = Modifier,
    lesson: CombatLessonStep? = null,
    onLessonDone: () -> Unit = {},
) {
    var mode by remember(game) { mutableStateOf(CombatControls(game.manualMovement, game.firstSlotManual, game.autoAttack).mode) }
    fun changed() = onControls(CombatControls(mode, game.firstSlotManual))
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (option in CombatMode.entries) {
            val asked = lesson?.asks == option
            GameRadio(
                option.label, option.hint, selected = mode == option,
                onSelect = {
                    if (mode != option) {
                        mode = option
                        game.setMode(option)
                        changed()
                    }
                    if (asked) onLessonDone()
                },
                Modifier.tutorialPointer(asked, ArrowSide.below),
                enabled = lesson == null || asked,
            )
        }
        Spacer(Modifier.weight(1f))
        SkillBar(
            game, frame,
            onSelect = { skill ->
                if (lesson != null) return@SkillBar
                game.player.selectManual(skill)
                // Se recuerda cuál (la 1 o la 2) quedó como manual.
                game.firstSlotManual = game.playerFirstSlotManual
                changed()
            },
            autoAttack = mode.autoAttack,
        )
    }
}

/**
 * Barra de habilidades del jugador (abajo en los controles de la barra
 * lateral): sus dos habilidades, siempre en el mismo
 * orden (las de sus huecos 1 y 2). La **manual** sale seleccionada (aro dorado y "Manual"; cuando
 * está lista, "¡Toca la pantalla!"); la otra, sin seleccionar ("Automática"), en gris y con un velo
 * encima: no se lanza tocando. Cada una con un aro
 * que se llena mientras se recarga. Tocar la automática la hace manual (y la otra pasa a
 * automática; [onSelect], ver DuelFlyer.selectManual); si solo hay una, es la manual y no cambia. Con el **ataque automático** ([autoAttack]) las dos salen como
 * automáticas y no se tocan.
 */
@Composable
private fun SkillBar(game: DuelGame, frame: Long, onSelect: (PetSkillEntity) -> Unit, autoAttack: Boolean) {
    frame // se vuelve a pintar en cada fotograma
    val f = game.player
    val order = listOfNotNull(f.fighter.autoSkill, f.fighter.manualSkill).distinct()
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Top) {
        for (skill in order) {
            val manual = skill == f.manualSkill
            val fraction = if (manual) game.manualReadyFraction(f) else game.autoReadyFraction(f)
            SkillButton(skill, manual && !autoAttack, fraction, onClick = if (autoAttack || manual) null else ({ onSelect(skill) }))
        }
    }
}

/** Una habilidad de la barra: su icono con el aro de recarga y si es la manual o la automática. */
@Composable
private fun SkillButton(skill: PetSkillEntity, manual: Boolean, readyFraction: Double, onClick: (() -> Unit)?) {
    val ready = readyFraction >= 1.0
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(enabled = onClick != null) { onClick?.invoke() }.padding(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(if (manual) GameUi.WoodDark else GameUi.Inset)
                    .border(if (manual) 3.dp else 2.dp, if (manual) GameUi.Gold else GameUi.Outline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                skill.icon?.let {
                    // La automática, en gris: se ve que no es la que se maneja.
                    Image(
                        painterResource(it), skill.name, Modifier.size(38.dp).alpha(if (ready || !manual) 1f else 0.45f),
                        colorFilter = if (manual) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }),
                    )
                }
                if (!manual) Box(Modifier.matchParentSize().background(Color(0x8C101010)))
            }
            if (!ready) {
                Canvas(Modifier.size(62.dp)) {
                    val stroke = 4.dp.toPx()
                    drawArc(
                        if (manual) GameUi.Gold else Color(0xCCFFFFFF), startAngle = -90f,
                        sweepAngle = 360f * readyFraction.toFloat(), useCenter = false,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        style = Stroke(stroke, cap = StrokeCap.Round),
                    )
                }
            }
        }
        // Sobre la arena (cualquier fondo): con contorno. Estrecha (cabe en la barra lateral), en dos líneas si hace falta.
        OutlinedText(
            when {
                manual && ready -> "¡Toca la pantalla!"
                manual -> "Manual"
                else -> "Automática"
            },
            GameUi.title(12.sp, if (manual) GameUi.Gold else GameUi.TextLight),
            Modifier.widthIn(max = 80.dp),
            maxLines = 2, overflow = TextOverflow.Ellipsis, outlineWidth = 4f, textAlign = TextAlign.Center,
        )
    }
}
