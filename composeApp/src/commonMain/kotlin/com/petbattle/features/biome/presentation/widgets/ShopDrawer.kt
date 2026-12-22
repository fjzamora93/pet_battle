package com.petbattle.features.biome.presentation.widgets

import com.petbattle.shared_features.pet_status.domain.SpeciesShopRules
import com.petbattle.shared_features.pet_status.domain.SpeciesShopStatus
import com.petbattle.design_system.components.BirdSilhouette
import com.petbattle.design_system.components.BirdFacts
import com.petbattle.design_system.components.DidYouKnow
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.DiamondButton
import com.petbattle.design_system.components.BirdFrame
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.GameTextField
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.design_system.components.formatDuration
import com.petbattle.design_system.components.tierLabel
import com.petbattle.shared_features.diamonds.domain.DiamondOffer
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity

/** Secciones de la tienda (pestañas), en el orden en que salen. */
enum class ShopTab(val label: String, val icon: GameIcon) {
    eggs("Huevos", GameIcon.Egg),
    biomes("Biomas", GameIcon.Biome),
    species("Especies", GameIcon.Star),
    resources("Recursos", GameIcon.Coin),
    diamonds("Diamantes", GameIcon.Diamond),
}

/**
 * La **tienda**: un panel que entra por la derecha (como un cajón) con todo lo que se compra,
 * agrupado en secciones como en las tiendas de los juegos de cartas y de estrategia (una sola tienda,
 * y los "+" de los contadores de oro y diamantes llevan a su sección):
 * - **Huevos**: el huevo sorpresa (oro) y el huevo a elegir (diamantes), para el bioma actual.
 * - **Biomas**: viajar a uno comprado o comprar otro (con oro; el exclusivo, con diamantes).
 * - **Especies**: las que se compran (con oro o, las de pago, con diamantes) cuando se vence a su jefe (SpeciesShopRules).
 * - **Recursos**: oro y barras de energía, con diamantes (DiamondOffer).
 * - **Diamantes**: comprar diamantes (de momento, pago simulado: se da al momento).
 * Arriba, lo que tienes de oro y de diamantes. Tocar fuera del panel lo cierra.
 */
@Composable
fun ShopDrawer(
    open: Boolean,
    tab: ShopTab,
    gameState: GameStateEntity,
    onTab: (ShopTab) -> Unit,
    /** Comprar un huevo: false, sorpresa; true, eligiendo la especie. */
    onBuyEgg: (choose: Boolean) -> Unit,
    onPickBiome: (Biome) -> Unit,
    onBuySpecies: (PetSpecies) -> Unit,
    onBuyOffer: (DiamondOffer) -> Unit,
    onPurchaseDiamonds: (Int) -> Unit,
    onClose: () -> Unit,
) {
    AnimatedVisibility(open, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x88000000))
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClose),
        )
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            open,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            WoodPanel(
                Modifier
                    .fillMaxHeight()
                    .width(min(maxWidth * 0.72f, 600.dp))
                    .safeDrawingPadding()
                    .padding(8.dp)
                    // Los toques dentro del panel no lo cierran.
                    .clickable(remember { MutableInteractionSource() }, indication = null) {},
            ) {
                Column(Modifier.fillMaxSize().padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GameIconImage(GameIcon.Shop, 36.dp)
                        OutlinedText("Tienda", GameUi.title(22.sp), Modifier.padding(start = 6.dp).weight(1f))
                        // Lo que tienes, siempre a la vista.
                        Balance(GameIcon.Coin, gameState.gold, GameUi.Gold)
                        Spacer(Modifier.width(6.dp))
                        Balance(GameIcon.Diamond, gameState.diamonds, GameUi.Diamond)
                        Spacer(Modifier.width(8.dp))
                        WoodIconButton(GameIcon.Close, "Cerrar", onClose, size = 40.dp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (t in ShopTab.entries) TabButton(t, t == tab, { onTab(t) }, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GameUi.Surface)
                            .border(1.dp, GameUi.SurfaceEdge, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                    ) {
                        when (tab) {
                            ShopTab.eggs -> EggShop(gameState, onBuyEgg)
                            ShopTab.biomes -> BiomeGrid(gameState, onPickBiome, Modifier.fillMaxSize())
                            ShopTab.species -> SpeciesShop(gameState, onBuySpecies)
                            ShopTab.resources -> ResourceShop(gameState, onBuyOffer)
                            ShopTab.diamonds -> DiamondShop(onPurchaseDiamonds)
                        }
                    }
                }
            }
        }
    }
}

/** Saldo de una moneda en la cabecera de la tienda. */
@Composable
private fun Balance(icon: GameIcon, amount: Int, color: Color) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(GameUi.Inset).border(2.dp, GameUi.Outline, RoundedCornerShape(50))
            .padding(start = 2.dp, end = 10.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameIconImage(icon, 26.dp)
        Text(" $amount", style = GameUi.text(15.sp, color))
    }
}

/** Pestaña: madera clara si está activa, oscura si no; el icono y, debajo, el nombre con contorno. */
@Composable
private fun TabButton(tab: ShopTab, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) GameUi.WoodLight else GameUi.Inset)
            .border(3.dp, if (selected) GameUi.Gold else GameUi.Outline, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GameIconImage(tab.icon, 28.dp)
        OutlinedText(tab.label, GameUi.title(12.sp), outlineWidth = 3.5f, maxLines = 1)
    }
}

/** Una tarjeta de oferta de la tienda: [icon] grande, [title], [subtitle] y, abajo, su botón ([button]). */
@Composable
private fun OfferCard(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    width: Dp = 160.dp,
    highlight: Color? = null,
    button: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .width(width)
            .clip(shape)
            .background(GameUi.Raised)
            .border(2.dp, highlight ?: GameUi.SurfaceEdge, shape)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        icon()
        Text(title, style = GameUi.text(15.sp), textAlign = TextAlign.Center)
        if (subtitle != null) Text(subtitle, style = GameUi.noteText(12.sp), textAlign = TextAlign.Center)
        button()
    }
}

/** Sección "Huevos": el sorpresa (oro) y el elegido (diamantes), para el bioma actual. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EggShop(gameState: GameStateEntity, onBuyEgg: (Boolean) -> Unit) {
    val price = GameRules.eggPrice(gameState)
    val missing = GameRules.goldMissingForEgg(gameState)
    val biome = gameState.currentBiome
    val full = GameRules.isFull(gameState)
    val cheapest = biome?.let { b ->
        GameRules.unlockedSpecies(gameState).filter { b in it.biomes }.minOfOrNull(DiamondRules::chosenEggPrice)
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (biome != null) "Huevos para ${biome.label.lowercase()}. Se incuban ${formatDuration(GameRules.incubationMs(gameState))} antes de eclosionar."
            else "Huevos",
            style = GameUi.bodyText(14.sp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OfferCard(
                icon = {
                    Box(contentAlignment = Alignment.Center) {
                        GameIconImage(GameIcon.Egg, 64.dp)
                        OutlinedText("?", GameUi.title(26.sp), outlineWidth = 5f)
                    }
                },
                title = "Huevo sorpresa",
                subtitle = "Lo que coma decidirá su especie.",
            ) {
                WoodButton(
                    if (price == 0) "Gratis" else "$price",
                    if (missing == 0 && !full) ({ onBuyEgg(false) }) else null,
                    icon = GameIcon.Coin,
                )
                if (missing > 0) Text("Te faltan $missing de oro", style = GameUi.noteText(12.sp, GameUi.Danger))
            }
            OfferCard(
                icon = {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        GameIconImage(GameIcon.Egg, 64.dp)
                        GameIconImage(GameIcon.Diamond, 28.dp)
                    }
                },
                title = "Huevo a elegir",
                subtitle = "Eliges la especie (de las desbloqueadas de este bioma)" + (cheapest?.let { ". Desde $it diamantes." } ?: "."),
                highlight = GameUi.Diamond,
            ) {
                WoodButton(
                    "Elegir",
                    if (!full) ({ onBuyEgg(true) }) else null,
                    icon = GameIcon.Diamond,
                )
            }
        }
        if (full) {
            Text(
                "Tienes el máximo de ${GameRules.MAX_PETS} mascotas (los huevos cuentan). Libera a alguna para hacer sitio.",
                style = GameUi.noteText(13.sp, GameUi.Danger),
            )
        }
    }
}

/**
 * Sección "Especies" (SpeciesShopRules): todas menos las comunes, de la más común a la más rara. Las
 * que aún no están a la venta (no se ha vencido a su jefe) salen como una **silueta negra**; las que
 * sí, con su precio en oro (o en diamantes, las de pago); las compradas, como desbloqueadas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeciesShop(gameState: GameStateEntity, onBuy: (PetSpecies) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Vence a su jefe en la campaña para ponerla a la venta, y cómprala para que salga en tus biomas: " +
                "en los polluelos y en los huevos a elegir.",
            style = GameUi.bodyText(14.sp),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (species in SpeciesShopRules.shopSpecies) {
                val status = SpeciesShopRules.statusOf(gameState, species)
                val price = SpeciesShopRules.price(species)
                val hidden = status == SpeciesShopStatus.hidden
                OfferCard(
                    icon = { if (hidden) BirdSilhouette(64.dp, species = species) else BirdFrame(species, 64.dp) },
                    title = if (hidden) "???" else species.label,
                    subtitle = if (hidden) "${tierLabel(species.rarity)} · vence a su jefe"
                    else "${tierLabel(species.rarity)} · ${species.biomes.joinToString { it.label.lowercase() }}",
                    highlight = when {
                        status == SpeciesShopStatus.owned -> GameUi.Green
                        price.inDiamonds -> GameUi.Diamond
                        else -> null
                    },
                ) {
                    when {
                        status == SpeciesShopStatus.owned -> Text("Desbloqueada", style = GameUi.text(14.sp, GameUi.Success))
                        hidden -> Text("Bloqueada", style = GameUi.text(14.sp, GameUi.TextMuted))
                        price.inDiamonds -> DiamondButton("", price.diamonds, gameState.diamonds, { onBuy(species) })
                        else -> {
                            WoodButton("${price.gold}", if (gameState.gold >= price.gold) ({ onBuy(species) }) else null, icon = GameIcon.Coin)
                            if (gameState.gold < price.gold) Text("Te faltan ${price.gold - gameState.gold} de oro", style = GameUi.noteText(12.sp, GameUi.Danger))
                        }
                    }
                }
            }
        }
    }
}

/** Sección "Recursos": oro y barras de energía a cambio de diamantes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResourceShop(gameState: GameStateEntity, onBuy: (DiamondOffer) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Oro", style = GameUi.text(15.sp, GameUi.Gold))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (offer in DiamondOffer.entries.filter { it.gold > 0 }) {
                OfferCard(
                    icon = { CoinPile(offer.gold) },
                    title = "${offer.gold} de oro",
                    subtitle = null,
                    width = 140.dp,
                ) { DiamondButton("", offer.cost, gameState.diamonds, { onBuy(offer) }) }
            }
        }
        Text("Barras de energía", style = GameUi.text(15.sp, GameUi.Gold))
        Text("Llenan al momento la energía de la mascota seleccionada (botón del rayo).", style = GameUi.noteText(13.sp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (offer in DiamondOffer.entries.filter { it.energyBars > 0 }) {
                OfferCard(
                    icon = { GameIconImage(GameIcon.Energy, 56.dp) },
                    title = if (offer.energyBars == 1) "1 barra" else "${offer.energyBars} barras",
                    subtitle = "Tienes ${gameState.energyBars}",
                    width = 140.dp,
                ) { DiamondButton("", offer.cost, gameState.diamonds, { onBuy(offer) }) }
            }
        }
    }
}

/** Montón de monedas: más monedas cuanto más oro. */
@Composable
private fun CoinPile(gold: Int) {
    val coins = when {
        gold >= 500 -> 3
        gold >= 150 -> 2
        else -> 1
    }
    Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
        for (i in 0 until coins) {
            GameIconImage(GameIcon.Coin, 44.dp, Modifier.padding(start = (i * 10).dp, top = (i * 6).dp).alpha(1f))
        }
    }
}

/**
 * Banner de la sección "Diamantes": una **urraca** junto a un montón de diamantes (en el juego, son
 * ellas las que los recogen y te los traen), qué hacen los diamantes y, al lado, el "¿Sabías que…?"
 * del mito de las urracas y los objetos brillantes.
 */
@Composable
private fun MagpieBanner() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFF16304A), Color(0xFF241A10))))
            .border(1.dp, GameUi.Diamond.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(width = 120.dp, height = 84.dp)) {
                BirdFrame(PetSpecies.magpie, 84.dp, Modifier.align(Alignment.CenterStart))
                // Los diamantes que trae, a sus patas.
                GameIconImage(GameIcon.Diamond, 34.dp, Modifier.align(Alignment.BottomEnd))
                GameIconImage(GameIcon.Diamond, 26.dp, Modifier.align(Alignment.BottomEnd).padding(end = 26.dp, bottom = 2.dp))
                GameIconImage(GameIcon.Diamond, 22.dp, Modifier.align(Alignment.TopEnd).padding(end = 6.dp, top = 14.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Las urracas te traen diamantes", style = GameUi.text(16.sp, GameUi.Diamond))
                Text(
                    "Los diamantes aceleran las esperas y compran lo más difícil de conseguir.",
                    style = GameUi.bodyText(14.sp),
                )
            }
        }
        DidYouKnow(BirdFacts.MAGPIES_AND_SHINY_THINGS)
    }
}

/**
 * Sección "Diamantes": los paquetes y una cantidad a elegir. El pago aún es **simulado**: se elige cuánto
 * comprar y se da al momento (los precios en euros son los que tendrá).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiamondShop(onPurchase: (Int) -> Unit) {
    var custom by remember { mutableStateOf("") }
    val amount = custom.toIntOrNull()
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MagpieBanner()
        Text("Pago simulado: los diamantes se dan al momento, sin cobrar nada.", style = GameUi.noteText(12.sp, GameUi.Diamond))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((i, pack) in DiamondRules.packs.withIndex()) {
                OfferCard(
                    icon = {
                        Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                            // Más gemas cuanto más grande el paquete.
                            for (k in 0..minOf(i, 2)) GameIconImage(GameIcon.Diamond, (40 - k * 6).dp, Modifier.padding(start = (k * 14).dp, top = (k * 10).dp))
                        }
                    },
                    title = "${pack.amount}",
                    subtitle = null,
                    width = 120.dp,
                    highlight = GameUi.Diamond,
                ) { WoodButton(pack.price, { onPurchase(pack.amount) }) }
            }
        }
        Text("Otra cantidad", style = GameUi.text(15.sp, GameUi.Gold))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameTextField(
                value = custom,
                onValueChange = { text -> custom = text.filter(Char::isDigit).take(6) },
                placeholder = "Cantidad",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            WoodButton(
                "Comprar",
                if (amount != null && amount in 1..DiamondRules.MAX_PURCHASE) ({
                    onPurchase(amount)
                    custom = ""
                }) else null,
                icon = GameIcon.Diamond,
            )
        }
        if (amount != null && amount > DiamondRules.MAX_PURCHASE) {
            Text("Como mucho ${DiamondRules.MAX_PURCHASE} de una vez", style = GameUi.noteText(12.sp, GameUi.Danger))
        }
    }
}
