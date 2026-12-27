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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillStatus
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
 * [statusOf] es el estado de cada una (SkillStatus), que decide cómo se ve; [slotOf], en qué hueco está cada una (null si
 * no está elegida: aro dorado y el número del hueco si lo está); [selected], la tocada (aro blanco).
 * [pointed], la que señala el tutorial con una flecha.
 */
@Composable
fun SkillGrid(
    tile: Dp,
    selected: PetSkillEntity?,
    statusOf: (PetSkillEntity) -> SkillStatus,
    slotOf: (PetSkillEntity) -> Int?,
    onSelect: (PetSkillEntity) -> Unit,
    onDoubleTap: (PetSkillEntity) -> Unit = {},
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
                            status = statusOf(skill),
                            slot = slotOf(skill),
                            selected = skill == selected,
                            onTap = { onSelect(skill) },
                            onDoubleTap = { onDoubleTap(skill) },
                            modifier = Modifier.tutorialPointer(skill == pointed, ArrowSide.right),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Casilla de una habilidad según su [status]: la desbloqueada, a todo color; la que falta por aprender, algo oscurecida
 * y con un candado; la que nunca podrá usar, **en gris** y opaca; y la que no conoce nadie, solo un «?» (sobre el color de
 * su casilla o en gris, según si la podrá aprender). Si está en un hueco, aro dorado y la etiqueta de su hueco ([slot]): «P»
 * la pasiva y «1» o «2» las activas, como se llaman sus huecos.
 */
@Composable
private fun SkillTile(
    skill: PetSkillEntity,
    size: Dp,
    status: SkillStatus,
    slot: Int?,
    selected: Boolean,
    onTap: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .size(size)
            .clip(shape)
            // Las pasivas, sobre morado; las activas, sobre madera oscura.
            .background(
                Brush.verticalGradient(
                    when {
                        status.isDisabled -> DisabledBackground
                        PetSkillsCatalog.isPassive(skill) -> PassiveBackground
                        else -> ActiveBackground
                    },
                ),
            )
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
        if (status.isHidden) {
            OutlinedText("?", GameUi.title((size.value * 0.5f).sp, if (status.isDisabled) DisabledMark else GameUi.TextLight), outlineWidth = 4f)
            return@Box
        }
        // La que nunca podrá usar, sin color y apagada; no lleva candado: no hay nada que abrir.
        skill.icon?.let {
            Image(
                painterResource(it), skill.name,
                Modifier.size(size * 0.9f).alpha(if (status.isDisabled) DISABLED_ALPHA else 1f),
                colorFilter = if (status.isDisabled) GrayFilter else null,
            )
        }
        if (status == SkillStatus.locked) Box(Modifier.matchParentSize().background(Color(0x60101010)))
        if (status == SkillStatus.locked) GameIconImage(GameIcon.Lock, size * 0.42f, Modifier.align(Alignment.BottomEnd), "Bloqueada")
        slot?.let {
            Box(
                Modifier.align(Alignment.TopEnd).padding(2.dp).size(16.dp).clip(CircleShape).background(GameUi.Gold),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (it == PetSkillsCatalog.PASSIVE_SLOT) "P" else "$it", style = GameUi.ink(11.sp))
            }
        }
    }
}

/** Fondo de las casillas de las pasivas (morado) y de las activas (madera oscura). */
private val PassiveBackground = listOf(Color(0xFF5B3E8E), Color(0xFF2A1C45))
private val ActiveBackground = listOf(GameUi.WoodDark, GameUi.Inset)

/** Las que nunca podrá usar: casilla gris, dibujo sin color y medio transparente, y el «?» apagado. */
private val DisabledBackground = listOf(Color(0xFF4A4A4E), Color(0xFF323236))
private val DisabledMark = Color(0xFF7A7A80)
private const val DISABLED_ALPHA = 0.35f
private val GrayFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
