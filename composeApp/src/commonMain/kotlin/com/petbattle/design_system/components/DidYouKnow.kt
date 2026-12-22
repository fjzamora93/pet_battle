package com.petbattle.design_system.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi

/** Curiosidades reales de los pájaros que se cuentan en el juego ("¿Sabías que…?", [DidYouKnow]). */
object BirdFacts {
    /**
     * El mito de las urracas y los objetos brillantes. En el juego son ellas las que traen los
     * diamantes (la moneda de pago), así que se cuenta la verdad junto a ellas.
     * Fuente: Shephard, Lea y Hempel de Ibarra (2014), "'The thieving magpie'? No evidence for
     * attraction to shiny objects", Animal Cognition (Universidad de Exeter).
     */
    const val MAGPIES_AND_SHINY_THINGS =
        "Que a las urracas les atraen los objetos brillantes es un mito. En un experimento de la " +
            "Universidad de Exeter (2014), las urracas no se acercaban más a los objetos brillantes: más bien " +
            "los evitaban, porque desconfían de las cosas nuevas. Las de este juego hacen una excepción con los diamantes."
}

/**
 * Una curiosidad ("**¿Sabías que…?**" y [fact]) en una superficie oscura, con el icono de la "i".
 * Para textos de lectura sobre madera (reglas de legibilidad de GameUi).
 */
@Composable
fun DidYouKnow(fact: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(GameUi.Surface)
            .border(1.dp, GameUi.SurfaceEdge, RoundedCornerShape(10.dp)).padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        GameIconImage(GameIcon.Info, 22.dp)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("¿Sabías que…?", style = GameUi.text(14.sp, GameUi.Gold))
            Text(fact, style = GameUi.noteText(13.sp))
        }
    }
}
