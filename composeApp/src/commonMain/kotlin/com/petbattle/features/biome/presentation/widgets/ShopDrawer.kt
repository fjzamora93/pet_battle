package com.petbattle.features.biome.presentation.widgets

import com.petbattle.design_system.components.CardPackImage
import androidx.compose.ui.text.style.TextOverflow
import com.petbattle.design_system.components.BiomeSpeciesRow
import com.petbattle.design_system.components.InsetPanel
import com.petbattle.design_system.components.SpeciesInfoDialog
import com.petbattle.design_system.components.SpeciesPortrait
import com.petbattle.design_system.components.SpeciesCardBar
import com.petbattle.design_system.components.speciesName
import com.petbattle.shared_features.species_cards.domain.CardPack
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.species_cards.presentation.label
import com.petbattle.design_system.components.TutorialTarget
import com.petbattle.design_system.components.ArrowSide
import com.petbattle.design_system.components.tutorialTarget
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
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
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
import com.petbattle.design_system.components.GameIconImage
import com.petbattle.design_system.components.SideFolderRail
import com.petbattle.design_system.components.rememberSideFolderState
import com.petbattle.design_system.components.sideFolderPage
import com.petbattle.design_system.components.GameTextField
import com.petbattle.design_system.components.OutlinedText
import com.petbattle.design_system.components.WoodButton
import com.petbattle.design_system.components.WoodIconButton
import com.petbattle.design_system.components.WoodPanel
import com.petbattle.design_system.components.formatDuration
import com.petbattle.design_system.components.tierLabel
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.domain.BiomeDecor
import com.petbattle.shared_features.biomes.presentation.label
import com.petbattle.shared_features.diamonds.domain.DiamondOffer
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.rarity
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.SpeciesShopRules
import com.petbattle.shared_features.pet_status.domain.SpeciesShopStatus
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity

/**
 * Lo que abre el panel de la derecha ([ShopDrawer]): las pestañas de la **tienda** ([inShop]) y,
 * aparte, los **biomas** (su propio botón en la barra de arriba): viajar o comprar uno, y decorar el actual.
 */
/** Ancho de la columna de pestañas de la tienda (como la del cajón de la mascota). */
private val ShopRailWidth = 54.dp

enum class ShopTab(val label: String, val icon: GameIcon, val inShop: Boolean = true) {
    // En este orden salen en la tienda: huevos, cartas, especies, diamantes y oro.
    eggs("Huevos", GameIcon.Egg),
    cards("Cartas", GameIcon.Cards),
    species("Especies", GameIcon.Star),
    diamonds("Diamantes", GameIcon.Diamond),
    resources("Oro", GameIcon.Coin),
    biomes("Biomas", GameIcon.Biome, inShop = false),
    decor("Decorar", GameIcon.Pencil, inShop = false),
}

/**
 * El panel de la derecha, **de todo el alto**, que entra como un cajón: la **tienda** o los **biomas**.
 * Con el mismo sistema de pestañas de carpeta laterales que el cajón de la mascota (SideFolderRail):
 * a la izquierda, arriba la X y debajo las pestañas de la tienda (o las de los biomas), que se reparten
 * el alto. En la página, una cabecera con el nombre de la pestaña y lo que tienes (el oro,
 * sin más; los diamantes, con su "+", que lleva a comprarlos). Debajo, directamente lo que se compra:
 * - **Huevos**: sorpresa (oro) y a elegir (diamantes), para el bioma actual.
 *   Debajo, las especies que viven en él, con sus cartas (las bloqueadas, en silueta o translúcidas); al tocar una, su ventana.
 * - **Cartas**: los paquetes de cartas de especies (CardPack): los guardados, para abrir, y comprar más con diamantes.
 * - **Especies**: la colección (SpeciesCardRules): cuántas cartas hay de cada una, comprar las completas y su nivel.
 * - **Diamantes**: los paquetes (pago simulado: se dan al momento) y otra cantidad.
 * - **Oro**: oro y barras de energía, con diamantes (DiamondOffer).
 * - **Biomas** (fuera de la tienda): viajar a uno comprado o comprar otro.
 * - **Decorar** (junto a los biomas): la arboleda, el agua y el forraje del bioma actual (DecorPanel).
 * Tocar fuera del panel lo cierra. Con [guided] (el tutorial), solo está el huevo sorpresa gratis: ni otras pestañas ni nada que comprar. Textos, los justos: los precios y los iconos ya dicen casi todo.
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
    guided: Boolean = false,
    onBuyPack: (CardPack) -> Unit = {},
    onOpenPack: (CardPack) -> Unit = {},
    /** Cambiar los elementos del bioma actual. */
    onDecorate: (BiomeDecor) -> Unit = {},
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
        val pageWidth = min(maxWidth * 0.78f, 640.dp)
        AnimatedVisibility(
            open,
            enter = slideInHorizontally { it },
            exit = slideOutHorizontally { it },
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            // Pegado al borde y de todo el alto, como el cajón de la mascota: a la izquierda, sus pestañas
            // de carpeta (arriba la X, que ocupa solo lo suyo; las pestañas se reparten el resto del alto)
            // y a la derecha la página. Los márgenes del sistema, por dentro.
            val folder = rememberSideFolderState()
            // Las pestañas de su grupo: las de la tienda o las de los biomas.
            val tabs = ShopTab.entries.filter { it.inShop == tab.inShop && (!guided || it == ShopTab.eggs) }
            Row(
                Modifier
                    .fillMaxHeight()
                    // Los toques dentro del panel no lo cierran.
                    .clickable(remember { MutableInteractionSource() }, indication = null) {},
            ) {
                SideFolderRail(
                    count = tabs.size,
                    selected = tabs.indexOf(tab),
                    merged = true,
                    state = folder,
                    onSelect = { onTab(tabs[it]) },
                    modifier = Modifier.width(ShopRailWidth)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                        .padding(top = 8.dp, bottom = 8.dp),
                    top = { WoodIconButton(GameIcon.Close, "Cerrar", onClose, Modifier.padding(bottom = 6.dp), size = 34.dp) },
                ) { i, merged ->
                    GameIconImage(tabs[i].icon, 30.dp, Modifier.alpha(if (merged) 1f else 0.7f), tabs[i].label)
                }
                Column(
                    Modifier
                        .fillMaxHeight()
                        .width(pageWidth)
                        .sideFolderPage(folder, merged = true)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                        .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Cabecera: el nombre de la pestaña y lo que tienes.
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        GameIconImage(tab.icon, 30.dp)
                        val biome = gameState.currentBiome.takeIf { tab == ShopTab.eggs }
                        OutlinedText(tab.label, GameUi.title(20.sp), if (biome == null) Modifier.weight(1f) else Modifier)
                        // En los huevos, en la misma línea, el bioma en el que nacerán y lo que tardan.
                        if (biome != null) {
                            Row(Modifier.weight(1f).padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(biome.label, style = GameUi.text(14.sp, GameUi.Gold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                GameIconImage(GameIcon.Hourglass, 18.dp, Modifier.padding(start = 8.dp))
                                Text(formatDuration(GameRules.EGG_INCUBATION_MS), style = GameUi.noteText(12.sp), maxLines = 1)
                            }
                        }
                        Balance(GameIcon.Coin, gameState.gold, GameUi.Gold)
                        Balance(GameIcon.Diamond, gameState.diamonds, GameUi.Diamond, onPlus = { onTab(ShopTab.diamonds) }.takeIf { tab != ShopTab.diamonds && !guided })
                    }
                    Box(Modifier.fillMaxSize()) {
                        when (tab) {
                            ShopTab.diamonds -> DiamondShop(onPurchaseDiamonds)
                            ShopTab.resources -> ResourceShop(gameState, onBuyOffer)
                            ShopTab.eggs -> EggShop(gameState, onBuyEgg, guided)
                            ShopTab.cards -> CardShop(gameState, onBuyPack, onOpenPack)
                            ShopTab.species -> SpeciesShop(gameState, onBuySpecies)
                            ShopTab.biomes -> BiomeGrid(gameState, onPickBiome, Modifier.fillMaxSize())
                            ShopTab.decor -> gameState.currentBiome?.let { biome ->
                                DecorPanel(biome, gameState.decorOf(biome), onDecorate, Modifier.fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Saldo de una moneda en la cabecera; con [onPlus], un "+" que lleva a comprarla (solo los diamantes). */
@Composable
private fun Balance(icon: GameIcon, amount: Int, color: Color, onPlus: (() -> Unit)? = null) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(GameUi.Inset).border(2.dp, GameUi.Outline, RoundedCornerShape(50))
            .then(if (onPlus != null) Modifier.clickable(onClick = onPlus) else Modifier)
            .padding(start = 2.dp, end = if (onPlus != null) 2.dp else 8.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameIconImage(icon, 22.dp)
        Text(" $amount", style = GameUi.text(14.sp, color), maxLines = 1)
        if (onPlus != null) GameIconImage(GameIcon.Plus, 20.dp, Modifier.padding(start = 3.dp), contentDescription = "Comprar")
    }
}

/** Una tarjeta de oferta: [icon], [title], una nota corta opcional ([subtitle]) y, abajo, su botón ([button]). */
@Composable
private fun OfferCard(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    modifier: Modifier = Modifier,
    width: Dp = 130.dp,
    highlight: Color? = null,
    button: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier
            .width(width)
            .clip(shape)
            .background(GameUi.Raised)
            .border(2.dp, highlight ?: GameUi.SurfaceEdge, shape)
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        icon()
        Text(title, style = GameUi.text(14.sp), textAlign = TextAlign.Center, maxLines = 1)
        if (subtitle != null) Text(subtitle, style = GameUi.noteText(12.sp), textAlign = TextAlign.Center, maxLines = 2)
        button()
    }
}

/** Cuadrícula de tarjetas con scroll, que ocupa todo lo que le den. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OfferGrid(content: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { content() }
}

/** Título de un grupo de ofertas: icono y nombre, y a la derecha una nota corta ([note]). */
@Composable
private fun GroupTitle(icon: GameIcon, title: String, note: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GameIconImage(icon, 20.dp)
        Text(" $title", style = GameUi.text(14.sp, GameUi.Gold), modifier = Modifier.weight(1f))
        if (note != null) Text(note, style = GameUi.noteText(12.sp))
    }
}

/** Pestaña "Diamantes": los paquetes y otra cantidad. */
@Composable
private fun DiamondShop(onPurchase: (Int) -> Unit) {
    var custom by remember { mutableStateOf("") }
    val amount = custom.toIntOrNull()
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OfferGrid {
            for ((i, pack) in DiamondRules.packs.withIndex()) {
                OfferCard(
                    icon = {
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            // Más gemas cuanto más grande el paquete.
                            for (k in 0..minOf(i, 2)) GameIconImage(GameIcon.Diamond, (32 - k * 5).dp, Modifier.padding(start = (k * 12).dp, top = (k * 8).dp))
                        }
                    },
                    title = "${pack.amount}",
                    subtitle = null,
                    width = 118.dp,
                    highlight = GameUi.Diamond,
                ) { WoodButton(pack.price, { onPurchase(pack.amount) }) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GameTextField(
                value = custom,
                onValueChange = { text -> custom = text.filter(Char::isDigit).take(6) },
                placeholder = "Otra cantidad",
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
            Text("Máximo ${DiamondRules.MAX_PURCHASE}", style = GameUi.noteText(12.sp, GameUi.Danger))
        }
        Text("Pago simulado: se dan al momento, sin cobrar.", style = GameUi.debugText(11.sp))
    }
}

/** Pestaña "Oro": oro y barras de energía, a cambio de diamantes. */
@Composable
private fun ResourceShop(gameState: GameStateEntity, onBuy: (DiamondOffer) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OfferGrid {
            for (offer in DiamondOffer.entries.filter { it.gold > 0 }) {
                OfferCard(icon = { CoinPile(offer.gold) }, title = "${offer.gold}", subtitle = null) {
                    DiamondButton("", offer.cost, gameState.diamonds, { onBuy(offer) }, what = "${offer.gold} de oro.")
                }
            }
        }
        GroupTitle(GameIcon.Energy, "Barras de energía", "Tienes ${gameState.energyBars}")
        OfferGrid {
            for (offer in DiamondOffer.entries.filter { it.energyBars > 0 }) {
                OfferCard(icon = { GameIconImage(GameIcon.Energy, 44.dp) }, title = "× ${offer.energyBars}", subtitle = null) {
                    DiamondButton(
                        "", offer.cost, gameState.diamonds, { onBuy(offer) },
                        what = "${offer.energyBars} ${if (offer.energyBars == 1) "barra" else "barras"} de energía.",
                    )
                }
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
    Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
        for (i in 0 until coins) GameIconImage(GameIcon.Coin, 34.dp, Modifier.padding(start = (i * 8).dp, top = (i * 5).dp))
    }
}

/**
 * Pestaña "Huevos": el sorpresa (oro) y el elegido (diamantes; en el tutorial, [guided], no sale), dos tarjetas iguales que
 * se tocan enteras. Debajo, las especies del bioma con lo que les falta para desbloquearse o subir de nivel; tocar una abre
 * su información (SpeciesInfoDialog).
 */
@Composable
private fun EggShop(gameState: GameStateEntity, onBuyEgg: (Boolean) -> Unit, guided: Boolean) {
    val price = GameRules.eggPrice(gameState)
    val affordable = GameRules.goldMissingForEgg(gameState) == 0
    val biome = gameState.currentBiome
    val full = GameRules.isFull(gameState)
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EggCard(
                "Sorpresa", if (price == 0) "Gratis" else "$price", GameIcon.Coin, "?",
                if (affordable && !full) ({ onBuyEgg(false) }) else null,
                Modifier.tutorialTarget(TutorialTarget.shopEgg, ArrowSide.right),
            )
            if (!guided) EggCard("A elegir", "Elegir", GameIcon.Diamond, null, if (!full) ({ onBuyEgg(true) }) else null)
        }
        if (full) Text("Aquí ya viven ${GameRules.MAX_PETS}, el máximo de cada bioma: prueba en otro, o muda o libera alguna.", style = GameUi.noteText(12.sp, GameUi.Danger))
        if (!guided && biome != null) {
            var inspected by remember(biome) { mutableStateOf<PetSpecies?>(null) }
            GroupTitle(GameIcon.Star, "Especies de este bioma")
            BiomeSpeciesRow(
                biome = biome, unlocked = GameRules.unlockedSpecies(gameState), withChick = false,
                selected = null, onTap = { inspected = it }, collection = gameState, showProgress = true,
            )
            inspected?.let { SpeciesInfoDialog(it, gameState, onDismiss = { inspected = null }) }
        }
    }
}

/** Una de las dos tarjetas de huevo, del mismo tamaño: se toca entera ([onClick]; null, apagada). [mark], lo que lleva escrito el huevo. */
@Composable
private fun EggCard(title: String, action: String, currency: GameIcon, mark: String?, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier
            .width(170.dp)
            .alpha(if (onClick == null) 0.55f else 1f)
            .clip(shape)
            .background(GameUi.Raised)
            .border(2.dp, if (currency == GameIcon.Diamond) GameUi.Diamond else GameUi.Gold, shape)
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
            GameIconImage(GameIcon.Egg, 54.dp)
            if (mark != null) OutlinedText(mark, GameUi.title(22.sp), outlineWidth = 5f)
            else GameIconImage(currency, 24.dp, Modifier.align(Alignment.BottomEnd))
        }
        Text(title, style = GameUi.text(15.sp), maxLines = 1)
        WoodButton(action, onClick, Modifier.fillMaxWidth(), icon = currency)
    }
}

/**
 * Pestaña "Cartas": los tres paquetes ([CardPack]), cada uno con sus cartas, la probabilidad de cada rareza ([PackOdds]) y su botón:
 * abrir los que haya guardados o comprar otro con diamantes.
 */
@Composable
private fun CardShop(gameState: GameStateEntity, onBuy: (CardPack) -> Unit, onOpen: (CardPack) -> Unit) {
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Junta cartas para desbloquear especies y subirlas de nivel. También se ganan en la rutina, el señuelo y los jefes.", style = GameUi.noteText(12.sp))
        OfferGrid {
            for (pack in CardPack.entries) {
                val owned = SpeciesCardRules.packsOf(gameState, pack)
                OfferCard(
                    icon = { CardPackImage(pack, 84.dp) },
                    title = pack.label.removePrefix("Paquete ").replaceFirstChar(Char::uppercase),
                    subtitle = "${pack.cards} cartas" + if (pack.guaranteed > 1) ", una de ${pack.guaranteed}★ o más" else "",
                    width = 172.dp,
                    highlight = if (owned > 0) GameUi.Gold else null,
                ) {
                    PackOdds(pack)
                    if (owned > 0) WoodButton(if (owned == 1) "Abrir" else "Abrir ($owned)", { onOpen(pack) }, icon = GameIcon.Cards)
                    DiamondButton(if (owned > 0) "Otro" else "", pack.cost, gameState.diamonds, { onBuy(pack) }, what = "${pack.label} (${pack.cards} cartas).")
                }
            }
        }
    }
}

/**
 * La probabilidad de cada rareza en una carta de [pack], de ★1 a ★5. Se ve siempre, antes de comprar: Google Play obliga a
 * informar de las probabilidades de lo que se compra al azar.
 */
@Composable
private fun PackOdds(pack: CardPack) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Probabilidad por carta", style = GameUi.noteText(10.sp), maxLines = 1)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for ((i, chance) in pack.odds.withIndex()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${i + 1}★", style = GameUi.text(10.sp).copy(color = GameUi.Gold), maxLines = 1)
                    Text("$chance %", style = GameUi.text(10.sp), maxLines = 1)
                }
            }
        }
    }
}

/**
 * Pestaña "Especies": la **colección** (SpeciesCardRules, SpeciesShopRules), de la más común a la más rara. Sin ninguna
 * carta, una silueta negra; con alguna, su nombre, su dibujo translúcido y su barra; completa, su precio en oro; y las
 * que ya son tuyas, su nivel de especie. Tocar una abre su información (SpeciesInfoDialog).
 */
@Composable
private fun SpeciesShop(gameState: GameStateEntity, onBuy: (PetSpecies) -> Unit) {
    var inspected by remember { mutableStateOf<PetSpecies?>(null) }
    val collection = remember { PetSpecies.adults.sortedBy { it.rarity } }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OfferGrid {
            for (species in collection) {
                val status = SpeciesShopRules.statusOf(gameState, species)
                val hidden = status == SpeciesShopStatus.hidden
                OfferCard(
                    icon = { SpeciesPortrait(gameState, species, 48.dp) },
                    title = speciesName(gameState, species, short = true),
                    subtitle = tierLabel(species.rarity),
                    width = 118.dp,
                    highlight = when (status) {
                        SpeciesShopStatus.owned -> GameUi.Green
                        SpeciesShopStatus.forSale -> GameUi.Gold
                        else -> null
                    },
                    modifier = Modifier.clickable { inspected = species },
                ) {
                    if (hidden) GameIconImage(GameIcon.Lock, 24.dp)
                    else SpeciesCardBar(species, SpeciesCardRules.cardsOf(gameState, species), Modifier.fillMaxWidth())
                    if (status == SpeciesShopStatus.owned) {
                        Text("Nivel ${SpeciesCardRules.levelOf(gameState, species)}", style = GameUi.text(13.sp, GameUi.Success))
                    }
                    if (status == SpeciesShopStatus.forSale) {
                        WoodButton("${SpeciesShopRules.price(species)}", if (SpeciesShopRules.canBuy(gameState, species)) ({ onBuy(species) }) else null, icon = GameIcon.Coin)
                    }
                }
            }
        }
    }
    inspected?.let { SpeciesInfoDialog(it, gameState, onDismiss = { inspected = null }) }
}
