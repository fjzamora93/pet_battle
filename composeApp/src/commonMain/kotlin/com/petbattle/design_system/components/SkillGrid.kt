package com.petbattle.design_system.components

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
 * La cuadrícula de habilidades de combate (7 filas x 6 columnas): cabecera de columnas (0 a 5)
 * y una fila por elemento con su icono; las casillas vacías dejan su hueco. La usan el libro de habilidades del modo cuidado y la elección de las
 * habilidades del rival en los entrenamientos del combate.
 *
 * [enabled] decide qué casillas se ven oscurecidas; [slotOf], en qué hueco está cada una (null si
 * no está elegida: aro dorado y el número del hueco si lo está); [selected], la tocada (aro blanco).
 */
@Composable
fun SkillGrid(
    tile: Dp,
    selected: PetSkillEntity?,
    enabled: (PetSkillEntity) -> Boolean,
    slotOf: (PetSkillEntity) -> Int?,
    onSelect: (PetSkillEntity) -> Unit,
    onDoubleTap: (PetSkillEntity) -> Unit = {},
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(30.dp))
            for (range in SkillRange.entries) {
                Text(
                    "${range.slot}", style = GameUi.text(13.sp, GameUi.Gold), textAlign = TextAlign.Center,
                    modifier = Modifier.width(tile),
                )
            }
        }
        for (row in PetSkillsCatalog.combatGrid) {
            val element = row.first().element!!
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                GameIconImage(element.gameIcon, 30.dp, contentDescription = element.label)
                for (range in SkillRange.entries) {
                    // Una casilla vacía (p. ej. la electricidad no tiene de corto alcance) deja su hueco.
                    val skill = PetSkillsCatalog.skillAt(row, range)
                    if (skill == null) {
                        Spacer(Modifier.size(tile))
                        continue
                    }
                    SkillTile(
                        skill = skill,
                        size = tile,
                        enabled = enabled(skill),
                        slot = slotOf(skill),
                        selected = skill == selected,
                        onTap = { onSelect(skill) },
                        onDoubleTap = { onDoubleTap(skill) },
                    )
                }
            }
        }
    }
}

/**
 * Casilla de una habilidad: oscurecida si no está habilitada; si está en un hueco, aro dorado y
 * el número de su hueco ([slot], desde 0).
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
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(size)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(GameUi.WoodDark, GameUi.Inset)))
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
        skill.icon?.let { Image(painterResource(it), skill.name, Modifier.size(size * 0.72f)) }
        // Deshabilitada: velo oscuro por encima.
        if (!enabled) Box(Modifier.matchParentSize().background(Color(0xB0101010)))
        slot?.let {
            Box(
                Modifier.align(Alignment.TopEnd).padding(2.dp).size(16.dp).clip(CircleShape).background(GameUi.Gold),
                contentAlignment = Alignment.Center,
            ) {
                Text("${it + 1}", style = GameUi.text(10.sp, GameUi.WoodDark))
            }
        }
    }
}
