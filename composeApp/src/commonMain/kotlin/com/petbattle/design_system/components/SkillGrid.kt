package com.petbattle.design_system.components

import com.petbattle.design_system.GameIcon
import androidx.compose.ui.zIndex
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.presentation.icon
import com.petbattle.shared_features.pet_skills.presentation.label
import org.jetbrains.compose.resources.painterResource

/**
 * La cuadrícula de habilidades de combate: una fila por elemento (con su icono) y dos tablas
 * separadas por un hueco: a la izquierda las **pasivas** (al chocar y los halos), con un fondo
 * morado que las distingue, y a la derecha las **activas** (niveles 1 a 6), sin cabeceras. Las
 * casillas vacías dejan su hueco. La usan el libro de habilidades del modo cuidado y la elección de las habilidades del
 * rival en los entrenamientos del combate.
 *
 * [enabled] decide qué casillas se ven oscurecidas; [slotOf], en qué hueco está cada una (null si
 * no está elegida: aro dorado y el número del hueco si lo está); [selected], la tocada (aro blanco).
 * [hidden], las que aún son un misterio (un signo de interrogación); [locked], las que se ven con un
 * candado encima; [pointed], la que señala el tutorial con una flecha.
 */
@Composable
fun SkillGrid(
    tile: Dp,
    selected: PetSkillEntity?,
    enabled: (PetSkillEntity) -> Boolean,
    slotOf: (PetSkillEntity) -> Int?,
    onSelect: (PetSkillEntity) -> Unit,
    onDoubleTap: (PetSkillEntity) -> Unit = {},
    hidden: (PetSkillEntity) -> Boolean = { false },
    locked: (PetSkillEntity) -> Boolean = { false },
    pointed: PetSkillEntity? = null,
) {
    val gap = 5.dp
    // Separación entre la tabla de pasivas y la de activas.
    val tableGap = 14.dp

    /** Una fila de casillas (o de cabeceras) con la separación entre las dos tablas. */
    @Composable
    fun Columns(cell: @Composable (SkillRange) -> Unit) {
        // Por encima de la tabla de activas: la flecha del tutorial sale de sus bordes.
        Row(Modifier.zIndex(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (range in SkillRange.passive) cell(range)
        }
        Spacer(Modifier.width(tableGap))
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (range in SkillRange.active) cell(range)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in PetSkillsCatalog.combatGrid) {
            val element = row.first().element!!
            Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                GameIconImage(element.gameIcon, 30.dp, contentDescription = element.label)
                Columns { range ->
                    // Una casilla vacía (hoy no hay ninguna) deja su hueco.
                    val skill = PetSkillsCatalog.skillAt(row, range)
                    if (skill == null) {
                        Spacer(Modifier.size(tile))
                    } else {
                        SkillTile(
                            skill = skill,
                            size = tile,
                            enabled = enabled(skill),
                            slot = slotOf(skill),
                            selected = skill == selected,
                            onTap = { onSelect(skill) },
                            onDoubleTap = { onDoubleTap(skill) },
                            hidden = hidden(skill),
                            locked = locked(skill),
                            modifier = Modifier.tutorialPointer(skill == pointed, ArrowSide.right),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Casilla de una habilidad: oscurecida si no está habilitada; si está en un hueco, aro dorado y
 * el número de su hueco ([slot], desde 0). [hidden], solo un signo de interrogación; [locked], con un
 * candado encima.
 */
@Composable
private fun SkillTile(
    skill: PetSkillEntity,
    size: Dp,
    enabled: Boolean,
    slot: Int?,
    selected: Boolean,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    hidden: Boolean,
    locked: Boolean,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .size(size)
            .clip(shape)
            // Las pasivas, sobre morado; las activas, sobre madera oscura.
            .background(Brush.verticalGradient(if (PetSkillsCatalog.isPassive(skill)) PassiveBackground else ActiveBackground))
            .border(
                width = if (slot != null || selected) 3.dp else 2.dp,
                color = when {
                    slot != null -> GameUi.Gold
                    selected -> Color.White
                    else -> GameUi.Outline
                },
                shape = shape,
            )
            .pointerInput(skill.id) {
                detectTapGestures(onTap = { onTap() }, onDoubleTap = { onDoubleTap() })
            },
        contentAlignment = Alignment.Center,
    ) {
        if (hidden) {
            Box(Modifier.matchParentSize().background(Color(0x80101010)))
            OutlinedText("?", GameUi.title((size.value * 0.5f).sp, GameUi.TextMuted), outlineWidth = 4f)
            return@Box
        }
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(size * 0.9f)) }
        // Deshabilitada: velo oscuro por encima (más suave con el candado, para que se reconozca).
        if (!enabled) Box(Modifier.matchParentSize().background(if (locked) Color(0x60101010) else Color(0xB0101010)))
        if (locked) GameIconImage(GameIcon.Lock, size * 0.42f, Modifier.align(Alignment.BottomEnd), "Bloqueada")
        slot?.let {
            Box(
                Modifier.align(Alignment.TopEnd).padding(2.dp).size(16.dp).clip(CircleShape).background(GameUi.Gold),
                contentAlignment = Alignment.Center,
            ) {
                Text("${it + 1}", style = GameUi.ink(11.sp))
            }
        }
    }
}

/** Fondo de las casillas de las pasivas (morado) y de las activas (madera oscura). */
private val PassiveBackground = listOf(Color(0xFF5B3E8E), Color(0xFF2A1C45))
private val ActiveBackground = listOf(GameUi.WoodDark, GameUi.Inset)
