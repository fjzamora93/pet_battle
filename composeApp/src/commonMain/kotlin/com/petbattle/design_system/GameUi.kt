package com.petbattle.design_system

import com.petbattle.core.ui.debugFontFamily
import com.petbattle.resources.ui_cards
import com.petbattle.resources.ui_pencil
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.resources.Res
import com.petbattle.resources.ui_arrow_down
import com.petbattle.resources.ui_biome
import com.petbattle.resources.ui_wash
import com.petbattle.resources.ui_close
import com.petbattle.resources.ui_coin
import com.petbattle.resources.ui_defend
import com.petbattle.resources.ui_combat
import com.petbattle.resources.ui_skills
import com.petbattle.resources.ui_egg
import com.petbattle.resources.ui_feed
import com.petbattle.resources.ui_level
import com.petbattle.resources.ui_play
import com.petbattle.resources.ui_plus
import com.petbattle.resources.ui_release
import com.petbattle.resources.ui_sleep
import com.petbattle.resources.ui_stat_climate
import com.petbattle.resources.ui_stat_energy
import com.petbattle.resources.ui_stat_fun
import com.petbattle.resources.ui_stat_hunger
import com.petbattle.resources.ui_stat_hygiene
import com.petbattle.resources.ui_stat_plumage
import com.petbattle.resources.ui_stat_social
import com.petbattle.resources.ui_stat_confidence
import com.petbattle.resources.ui_info
import com.petbattle.resources.ui_star
import com.petbattle.resources.ui_constellation
import com.petbattle.resources.ui_lock
import com.petbattle.resources.ui_tier_1
import com.petbattle.resources.ui_tier_2
import com.petbattle.resources.ui_tier_3
import com.petbattle.resources.ui_tier_4
import com.petbattle.resources.ui_tier_5
import com.petbattle.resources.ui_decoy
import com.petbattle.resources.ui_food_carrion
import com.petbattle.resources.ui_food_fruit
import com.petbattle.resources.ui_food_insects
import com.petbattle.resources.ui_food_nectar
import com.petbattle.resources.ui_food_fish
import com.petbattle.resources.ui_food_nuts
import com.petbattle.resources.ui_food_seeds
import com.petbattle.resources.ui_food_worms
import com.petbattle.resources.ui_element_air
import com.petbattle.resources.ui_element_electric
import com.petbattle.resources.ui_element_blood
import com.petbattle.resources.ui_element_earth
import com.petbattle.resources.ui_element_fire
import com.petbattle.resources.ui_element_water
import com.petbattle.resources.ui_feather_fire
import com.petbattle.resources.ui_feather_air
import com.petbattle.resources.ui_feather_water
import com.petbattle.resources.ui_feather_earth
import com.petbattle.resources.ui_feather_electric
import com.petbattle.resources.ui_feather_light
import com.petbattle.resources.ui_feather_darkness
import com.petbattle.resources.ui_feather_blood
import com.petbattle.resources.ui_type_darkness
import com.petbattle.resources.ui_type_elemental
import com.petbattle.resources.ui_type_light
import com.petbattle.resources.ui_combat_damage
import com.petbattle.resources.ui_combat_speed
import com.petbattle.resources.ui_combat_range
import com.petbattle.resources.ui_wake
import com.petbattle.resources.ui_diamond
import com.petbattle.resources.ui_shop
import com.petbattle.resources.ui_hourglass
import org.jetbrains.compose.resources.DrawableResource

/**
 * Estilo común de la interfaz del juego: paneles y botones de madera con contorno oscuro y
 * texto blanco con sombra, a juego con los iconos cartoon (tools/ui_icons/generate_ui_forge.py,
 * generados con Forge/Flux; generate_ui.py es el generador vectorial anterior).
 *
 * **Reglas de contraste** (para que todo se lea en cualquier pantalla):
 * - **Sobre madera** solo van títulos y etiquetas cortas con contorno (OutlinedText, [title]) o
 *   texto en tinta oscura ([ink]). Nunca texto pequeño blanco o dorado sin contorno.
 * - **Textos de lectura** (descripciones, avisos, pistas, listas): dentro de una superficie oscura
 *   (InsetPanel, [Surface]) con [bodyText] o [noteText]; ahí el dorado y los colores de rama se leen bien.
 * - **Texto apagado**: [TextMuted] (no bajar la opacidad del blanco por debajo de ~0,75).
 * - Los diálogos van con GameDialog (madera + superficie oscura) y los avisos de sí/no con ConfirmDialog.
 */
object GameUi {
    val Outline = Color(0xFF3A2416)
    val WoodLight = Color(0xFFDDA05C)
    val WoodDark = Color(0xFFAF6E35)
    val Wood = Brush.verticalGradient(listOf(WoodLight, WoodDark))

    /** Madera roja de los botones de acciones que no se pueden deshacer (liberar…). */
    val DangerWood = Brush.verticalGradient(listOf(Color(0xFFE0674F), Color(0xFFA8341F)))

    val Inset = Color(0xCC2E1E14) // fondo oscuro de contadores y barras

    /** Superficie oscura y casi opaca para leer sobre ella (InsetPanel, cuerpo de GameDialog). */
    val Surface = Color(0xF2211710)

    /** Fila o tarjeta sobre [Surface] (un poco más clara), p. ej. cada opción de una lista. */
    val Raised = Color(0xFF3B2819)

    /** Borde fino de [Surface], un poco más claro que ella. */
    val SurfaceEdge = Color(0x66FFE2B8)

    val Gold = Color(0xFFFFC93C)
    val Green = Color(0xFF5DBB46)
    val Purple = Color(0xFF9B62DA)

    /** Azul de los diamantes (la moneda premium), para cantidades y precios sobre superficies oscuras. */
    val Diamond = Color(0xFF7FDBFF)

    /** Texto claro principal sobre superficies oscuras (contraste ~15:1 sobre [Surface]). */
    val TextLight = Color(0xFFFFF6E6)

    /** Texto secundario sobre superficies oscuras (~10:1): pistas, notas, valores apagados. */
    val TextMuted = Color(0xFFD8C8AE)

    /** Rojo de avisos y errores sobre superficies oscuras (~6:1). */
    val Danger = Color(0xFFFF8F7E)

    /** Verde de lo conseguido sobre superficies oscuras (~8:1). */
    val Success = Color(0xFF9BE37A)

    /** Rojo de los textos de depuración ([debugText]): no se usa para nada más. */
    val Debug = Color(0xFFFF3B30)

    /** Tinta oscura para texto directamente sobre madera (~7:1 sobre la madera clara). */
    val Ink = Color(0xFF2A1608)

    val PanelShape = RoundedCornerShape(16.dp)

    /** Texto blanco grueso con sombra marcada, para etiquetas cortas y números. */
    fun text(size: TextUnit = 16.sp, color: Color = Color.White) = TextStyle(
        color = color,
        fontSize = size,
        fontWeight = FontWeight.ExtraBold,
        shadow = Shadow(Color(0xF0000000), Offset(1.5f, 1.8f), 1.2f),
    )

    /** Títulos (para OutlinedText, que les pone contorno oscuro): grandes y gruesos. */
    fun title(size: TextUnit = 20.sp, color: Color = Color.White) = TextStyle(
        color = color,
        fontSize = size,
        fontWeight = FontWeight.ExtraBold,
    )

    /**
     * Texto de lectura (descripciones largas sobre una superficie oscura): peso medio, sin sombra y
     * con algo de interlineado, para que se lea nítido. [text] es para títulos y etiquetas.
     */
    fun bodyText(size: TextUnit = 14.sp, color: Color = TextLight) = TextStyle(
        color = color,
        fontSize = size,
        fontWeight = FontWeight.Medium,
        lineHeight = size * 1.35f,
    )

    /** Notas y pistas sobre una superficie oscura: como [bodyText], en [TextMuted]. */
    fun noteText(size: TextUnit = 13.sp, color: Color = TextMuted) = bodyText(size, color)

    /**
     * **Regla de oro**: todo texto que solo se ve en depuración (o en el modo de pruebas) va con este estilo, rojo y en
     * Courier New, para que no se confunda con el juego. Con [DebugText] sale solo en las compilaciones de depuración.
     */
    fun debugText(size: TextUnit = 12.sp) = TextStyle(
        color = Debug,
        fontSize = size,
        fontFamily = debugFontFamily,
        fontWeight = FontWeight.Bold,
        lineHeight = size * 1.25f,
    )

    /** Texto en tinta oscura directamente sobre madera. */
    fun ink(size: TextUnit = 14.sp, bold: Boolean = true) = TextStyle(
        color = Ink,
        fontSize = size,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        lineHeight = size * 1.3f,
    )
}


/** Iconos de la interfaz (ui_*.png). */
enum class GameIcon(val res: DrawableResource) {
    Coin(Res.drawable.ui_coin), Egg(Res.drawable.ui_egg), Biome(Res.drawable.ui_biome),
    Level(Res.drawable.ui_level), Feed(Res.drawable.ui_feed),
    Sleep(Res.drawable.ui_sleep), Wake(Res.drawable.ui_wake),
    Defend(Res.drawable.ui_defend), Combat(Res.drawable.ui_combat), Wash(Res.drawable.ui_wash), Skills(Res.drawable.ui_skills), Release(Res.drawable.ui_release), Plus(Res.drawable.ui_plus),
    ArrowDown(Res.drawable.ui_arrow_down), Close(Res.drawable.ui_close), Play(Res.drawable.ui_play),
    Hunger(Res.drawable.ui_stat_hunger), Energy(Res.drawable.ui_stat_energy), Fun(Res.drawable.ui_stat_fun),
    Hygiene(Res.drawable.ui_stat_hygiene), Social(Res.drawable.ui_stat_social), Climate(Res.drawable.ui_stat_climate),
    Plumage(Res.drawable.ui_stat_plumage),
    Confidence(Res.drawable.ui_stat_confidence), Info(Res.drawable.ui_info),
    Damage(Res.drawable.ui_combat_damage), Speed(Res.drawable.ui_combat_speed), Range(Res.drawable.ui_combat_range),
    Fire(Res.drawable.ui_element_fire), Air(Res.drawable.ui_element_air), Electric(Res.drawable.ui_element_electric),
    Water(Res.drawable.ui_element_water), Earth(Res.drawable.ui_element_earth), Blood(Res.drawable.ui_element_blood),
    Light(Res.drawable.ui_type_light), Darkness(Res.drawable.ui_type_darkness),
    Elemental(Res.drawable.ui_type_elemental),
    Seeds(Res.drawable.ui_food_seeds), Nuts(Res.drawable.ui_food_nuts), Fruit(Res.drawable.ui_food_fruit),
    Insects(Res.drawable.ui_food_insects), Worms(Res.drawable.ui_food_worms), Nectar(Res.drawable.ui_food_nectar),
    Carrion(Res.drawable.ui_food_carrion), Fish(Res.drawable.ui_food_fish),
    Star(Res.drawable.ui_star), Constellation(Res.drawable.ui_constellation), Lock(Res.drawable.ui_lock),
    Tier1(Res.drawable.ui_tier_1), Tier2(Res.drawable.ui_tier_2), Tier3(Res.drawable.ui_tier_3),
    Tier4(Res.drawable.ui_tier_4), Tier5(Res.drawable.ui_tier_5),
    Decoy(Res.drawable.ui_decoy),
    /** Los diamantes, la moneda premium (DiamondRules). */
    Diamond(Res.drawable.ui_diamond),
    Shop(Res.drawable.ui_shop),
    /** Las esperas: incubación, crecimiento y entrenamientos. */
    Hourglass(Res.drawable.ui_hourglass),
    /** Las cartas de especies (SpeciesCardRules). */
    Cards(Res.drawable.ui_cards),
    /** Editar (el nombre de la mascota). */
    Pencil(Res.drawable.ui_pencil),
    /** Las plumas, una por elemento (la rareza la marca el marco: FeatherSlot). */
    FeatherFire(Res.drawable.ui_feather_fire), FeatherAir(Res.drawable.ui_feather_air),
    FeatherElectric(Res.drawable.ui_feather_electric), FeatherWater(Res.drawable.ui_feather_water),
    FeatherEarth(Res.drawable.ui_feather_earth), FeatherLight(Res.drawable.ui_feather_light),
    FeatherDarkness(Res.drawable.ui_feather_darkness), FeatherBlood(Res.drawable.ui_feather_blood),
}
