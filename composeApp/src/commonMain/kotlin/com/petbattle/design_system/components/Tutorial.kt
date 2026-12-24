package com.petbattle.design_system.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi

/** Lo que puede señalar el tutorial con una flecha ([tutorialTarget]). */
enum class TutorialTarget {
    /** El botón del huevo del bioma vacío, el de la tienda, el del huevo dentro de ella y el de incubar. */
    emptyEgg, shop, shopEgg, hatch,

    /** El botón de alimentar y la comida que toca en su menú. */
    feed, food,
    wake,
    fight,

    /** El botón del señuelo, entre los cuidados. */
    decoy,

    /** En el combate: el modo campaña y el play. */
    campaign, play,

    /** El libro de habilidades (dentro, SkillsBook señala la que hay que equipar). */
    book,
}

/** Lo que el tutorial señala ahora; lo pone la pantalla y lo lee cada botón ([tutorialTarget]). */
val LocalTutorialTargets = compositionLocalOf<Set<TutorialTarget>> { emptySet() }

/** De qué lado de lo que señala sale la flecha del tutorial. */
enum class ArrowSide(internal val x: Float, internal val y: Float, internal val degrees: Float) {
    above(0f, -1f, 0f), below(0f, 1f, 180f), left(-1f, 0f, -90f), right(1f, 0f, 90f)
}

/** Si el tutorial señala [target], le pone un aro dorado que late y una flecha que bota desde [side]. */
fun Modifier.tutorialTarget(target: TutorialTarget, side: ArrowSide = ArrowSide.above): Modifier = composed {
    tutorialPointer(target in LocalTutorialTargets.current, side)
}

/** El aro y la flecha de [tutorialTarget], si [active]. */
fun Modifier.tutorialPointer(active: Boolean, side: ArrowSide = ArrowSide.above): Modifier = if (!active) this else composed {
    val beat by rememberBeat()
    // Por encima de sus vecinos: la flecha se dibuja fuera de sus bordes.
    Modifier.zIndex(1f).drawWithContent {
        drawContent()
        val gap = 4.dp.toPx() * beat
        drawRoundRect(
            GameUi.Gold, Offset(-gap, -gap), Size(size.width + 2 * gap, size.height + 2 * gap),
            CornerRadius(minOf(18.dp.toPx(), size.minDimension / 2)), style = Stroke(4.dp.toPx()), alpha = 0.55f + 0.45f * beat,
        )
        val length = ArrowLength.toPx()
        val away = 6.dp.toPx() + 8.dp.toPx() * beat + length / 2
        drawTutorialArrow(
            Offset(center.x + side.x * (size.width / 2 + away), center.y + side.y * (size.height / 2 + away)), length, side.degrees,
        )
    }
}

private val ArrowLength: Dp = 40.dp

/** Va y viene de 0 a 1 sin parar. */
@Composable
private fun rememberBeat() = rememberInfiniteTransition().animateFloat(
    0f, 1f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse),
)

/** Una flecha gorda y dorada con contorno, centrada en [at], de [length] de largo; apunta abajo, girada [degrees]. */
private fun DrawScope.drawTutorialArrow(at: Offset, length: Float, degrees: Float) {
    val w = length * 0.8f
    val path = Path().apply {
        moveTo(at.x - w * 0.2f, at.y - length / 2)
        lineTo(at.x + w * 0.2f, at.y - length / 2)
        lineTo(at.x + w * 0.2f, at.y)
        lineTo(at.x + w / 2, at.y)
        lineTo(at.x, at.y + length / 2)
        lineTo(at.x - w / 2, at.y)
        lineTo(at.x - w * 0.2f, at.y)
        close()
    }
    rotate(degrees, at) {
        drawPath(path, GameUi.Outline, style = Stroke(6.dp.toPx(), join = StrokeJoin.Round))
        drawPath(path, GameUi.Gold)
    }
}

/** La flecha suelta, botando, para señalar un sitio de la escena (p. ej. el suelo donde dejar la comida). */
@Composable
fun TutorialArrow(modifier: Modifier = Modifier) {
    val beat by rememberBeat()
    Canvas(modifier.size(64.dp, 84.dp)) { drawTutorialArrow(Offset(center.x, center.y + 12.dp.toPx() * (beat - 0.5f)), 58.dp.toPx(), 0f) }
}

/** Lo que toca hacer ahora ([text]), siempre a la vista en una franja con borde dorado. */
@Composable
fun TutorialBanner(icon: GameIcon, text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier.widthIn(max = 420.dp).clip(shape).background(GameUi.Surface).border(2.dp, GameUi.Gold, shape).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GameIconImage(icon, 28.dp)
        Text(text, style = GameUi.text(15.sp))
    }
}

/** Un aviso del tutorial: [title], unas líneas con su icono ([lines]) y el botón para seguir ([button]). */
@Composable
fun TutorialDialog(title: String, lines: List<Pair<GameIcon, String>>, button: String = "¡Vamos!", onDismiss: () -> Unit) {
    GameDialog(
        onDismiss = onDismiss, title = title, maxWidth = 440.dp,
        actions = { WoodButton(button, onDismiss, icon = GameIcon.Play) },
    ) {
        for ((icon, text) in lines) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameIconImage(icon, 40.dp)
                Text(text, style = GameUi.bodyText(16.sp))
            }
        }
    }
}
