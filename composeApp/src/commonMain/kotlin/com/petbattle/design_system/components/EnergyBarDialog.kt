package com.petbattle.design_system.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.shared_features.diamonds.domain.DiamondOffer
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * [pet] se ha quedado **sin energía** (GameRules.isExhausted): se sugiere una barra de energía, que se la llena de
 * golpe. Si quedan ([energyBars]), se usa una ([onUse]); si no, se compra y se usa en el mismo toque
 * (DiamondOffer.energyBar, [onBuy]). También se puede dejar que duerma.
 */
@Composable
fun EnergyBarDialog(pet: PetEntity, energyBars: Int, diamonds: Int, onUse: () -> Unit, onBuy: () -> Unit, onDismiss: () -> Unit) {
    GameDialog(onDismiss = onDismiss, title = "¡${pet.name} está sin energía!", maxWidth = 380.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BirdFrame(pet.species, 72.dp)
                GameIconImage(GameIcon.Energy, 52.dp)
            }
            Text("Una barra de energía se la llena de golpe. Si no, la recupera durmiendo.", style = GameUi.bodyText(14.sp), textAlign = TextAlign.Center)
            EnergyBarOffer(pet, energyBars, diamonds, onUse, onBuy)
        }
    }
}

/**
 * El botón de dar a [pet] una barra de energía, con las que quedan; sin ninguna, el de comprarla y darla en el mismo
 * toque. Lo llevan la ventana de quedarse sin energía y la de la necesidad Energía (NeedInfoDialog).
 */
@Composable
fun EnergyBarOffer(pet: PetEntity, energyBars: Int, diamonds: Int, onUse: () -> Unit, onBuy: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (energyBars > 0) {
            WoodButton("Dar una barra de energía", onUse, icon = GameIcon.Energy)
            Text("Tienes $energyBars", style = GameUi.noteText(13.sp))
        } else {
            Text("No te quedan barras.", style = GameUi.noteText(13.sp))
            DiamondButton("Comprar y dar una", DiamondOffer.energyBar.cost, diamonds, onBuy, what = "Una barra de energía para ${pet.name}.")
        }
    }
}
