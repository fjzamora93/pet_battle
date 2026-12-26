package com.petbattle.shared_features.pet_species.presentation

import androidx.compose.ui.graphics.FilterQuality
import com.petbattle.shared_features.pet_species.domain.SleepRhythm
import com.petbattle.resources.Res
import com.petbattle.resources.pet_abejaruco
import com.petbattle.resources.pet_arrendajo
import com.petbattle.resources.pet_cuervo
import com.petbattle.resources.pet_cernicalo
import com.petbattle.resources.pet_pescador
import com.petbattle.resources.pet_mochuelo
import com.petbattle.resources.pet_golondrina
import com.petbattle.resources.pet_lavandera
import com.petbattle.resources.pet_abubilla
import com.petbattle.resources.pet_trepador
import com.petbattle.resources.pet_urraca
import com.petbattle.resources.pet_polluelo
import com.petbattle.resources.pet_paloma
import com.petbattle.resources.pet_milano
import com.petbattle.resources.pet_alcaudon
import com.petbattle.resources.pet_gorrion
import com.petbattle.resources.pet_carpintero
import com.petbattle.resources.pet_mito
import com.petbattle.resources.pet_curruca
import com.petbattle.resources.pet_curruca_capirotada
import com.petbattle.resources.pet_petirrojo
import com.petbattle.resources.pet_estrilda
import com.petbattle.resources.pet_vencejo
import com.petbattle.resources.pet_zarapito
import com.petbattle.resources.pet_jilguero
import com.petbattle.resources.pet_mosquitero
import com.petbattle.resources.pet_mirlo
import com.petbattle.resources.pet_flamenco
import com.petbattle.resources.pet_focha
import com.petbattle.resources.pet_gaviota
import com.petbattle.resources.pet_chotacabras
import com.petbattle.resources.pet_carabo
import com.petbattle.resources.pet_garza
import com.petbattle.resources.pet_colirrojo
import com.petbattle.resources.pet_treparriscos
import com.petbattle.resources.pet_alondra
import com.petbattle.resources.pet_halcon
import com.petbattle.resources.pet_oropendola
import com.petbattle.resources.pet_perdiz
import com.petbattle.resources.pet_avion
import com.petbattle.resources.pet_avutarda
import com.petbattle.resources.pet_ciguena
import com.petbattle.resources.pet_camachuelo
import com.petbattle.resources.pet_quebrantahuesos
import com.petbattle.resources.pet_carbonero
import com.petbattle.resources.pet_herrerillo
import com.petbattle.resources.pet_capuchino
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import org.jetbrains.compose.resources.DrawableResource
import kotlin.math.floor
import kotlin.math.min

/**
 * Las hojas de los pájaros. Todas tienen **la misma disposición** que la del pájaro de
 * referencia (`pet_polluelo.png`, con la que se dibuja el polluelo), así que [BirdAnimation]
 * vale para todas: cada especie adulta tiene la suya (`pet_<especie>.png`, ver
 * [PetSpecies.sheet]). La de referencia se monta con tools/bird_sprites/reference_sheet_chroma.py
 * y las de las especies con tools/bird_sprites/species_sheet_black.py (ver
 * docs/sprites-de-pajaros.md).
 *
 * Rejilla de casillas de [FRAME_SIZE] px: 8 filas, una por vista o acción, de 3 a 11 frames
 * (las casillas sobrantes a la derecha quedan vacías). En todas las casillas lo más bajo del
 * pájaro queda a la misma altura, cerca del borde de abajo. De perfil, **mira a la izquierda**
 * (el juego lo refleja para mirar a la derecha). La hoja no trae vistas en diagonal: en
 * diagonal se usa la de perfil.
 *
 * | Fila | Vista | Contenido |
 * |---|---|---|
 * | 0 | Perfil | Volando: ciclo de aleteo de 8 frames (alas arriba en 0 y 4, abajo en 2 y 6) |
 * | 1 | Perfil | De pie, en reposo (0-7) |
 * | 2 | Perfil | Andando a saltitos (0-8) |
 * | 3 | De frente | Reposo (0-2, 5, 7, 9, 10), alas abiertas (3) y a medias (4), ojos cerrados (6), alas abiertas con los ojos cerrados, contento (8) |
 * | 4 | De espaldas | Reposo (0-1, 5-6, 9-10), alas abiertas (3, 8) y a medias (2, 4, 7) |
 * | 5 | Durmiendo | Tumbado de perfil (0, 1, 6), sentado de frente con los ojos cerrados (2), acurrucado (3, 4), tumbado de espaldas (5, 7) |
 * | 6 | De frente, patas recogidas | Volando: los frames 3, 4 y 0 de la fila 3 con las patas recogidas |
 * | 7 | De espaldas, patas recogidas | Volando: los frames 3, 4, 0 y 2 de la fila 4 con las patas recogidas |
 */
object BirdSheet {
    /** La hoja del pájaro de referencia (la del polluelo). */
    val sheet: DrawableResource = Res.drawable.pet_polluelo

    /** Lado de una casilla en píxeles de la hoja (la fuente de Meshy sin escalar, ver docs). */
    const val FRAME_SIZE = 176

    /**
     * Cuánto queda el cuerpo del pájaro por debajo del centro de su casilla, en fracción del lado:
     * en todas las especies el centro de lo que se ve está unos 21 px (de 176) más abajo. Para
     * pintar el pájaro centrado en un punto (el duelo), la casilla se sube esto.
     */
    const val BODY_OFFSET_Y = 21f / FRAME_SIZE

    /**
     * Rejilla lógica de diseño de un frame: las coordenadas de detalles superpuestos (p. ej.
     * las manchas de suciedad) se expresan en esta rejilla de 64 unidades.
     */
    const val DESIGN_GRID = 64

    /** Los sprites de pájaro se escalan con suavizado (no son pixel art de texel grande). */
    val FILTER = FilterQuality.Medium
}

/**
 * Las animaciones de los pájaros (las mismas casillas en todas las hojas): qué casillas de [BirdSheet] (fila [row], columnas
 * [columns] en orden; pueden repetirse para ir y volver), cuántos segundos dura cada ciclo y
 * hacia qué lado mira el dibujo ([facesRight]: true a la derecha, false a la izquierda, null
 * de frente o de espaldas). Para mirar al otro lado se refleja ([flipFor]).
 */
enum class BirdAnimation(
    val row: Int,
    val columns: List<Int>,
    val cycleSeconds: Double,
    val facesRight: Boolean? = null,
) {
    /**
     * De pie, de frente, despierta: un frame fijo. En la fuente todos los frames de pie mueven
     * las patas, y quieta en el suelo no debe moverlas (el juego ya le añade la respiración).
     */
    Idle(3, listOf(1), 3.2),

    /**
     * Volando hacia la cámara (hacia abajo en el duelo): alas abiertas, a medias y abajo,
     * con las patas recogidas (fila 6), como de perfil.
     */
    FlyFront(6, listOf(0, 1, 2, 1), 0.4),

    /** Volando de espaldas (hacia arriba en el duelo), con las patas recogidas (fila 7). */
    FlyBack(7, listOf(0, 1, 2, 3), 0.4),

    /** Volando de perfil hacia la izquierda. */
    FlyLeft(0, (0..7).toList(), 0.5, facesRight = false),

    /** Volando de perfil hacia la derecha (la misma fila, reflejada). */
    FlyRight(0, (0..7).toList(), 0.5, facesRight = false),

    /** Andando de perfil a saltitos (aún no se usa). */
    Walk(2, (0..8).toList(), 0.9, facesRight = false),

    /** Reacción al tocarla (mimo), una sola vez: abre las alas contenta y vuelve. */
    Cheer(3, listOf(0, 3, 3, 0, 8, 8, 0), 1.2),

    /**
     * Comiendo: de pie de perfil, un frame fijo para que no mueva las patas (el picoteo lo hace
     * el juego inclinándola hacia delante).
     */
    Peck(1, listOf(0), 0.8, facesRight = false),

    /** Descansando de noche: sentada de frente, ahuecada y con los ojos cerrados. */
    Rest(5, listOf(2, 3, 4, 3), 2.8),

    /** Dormida, tumbada de perfil. */
    Sleep(5, listOf(0, 1, 6, 1), 3.6, facesRight = false);

    val frames: Int get() = columns.size

    /** Casilla (columna, fila) de la hoja del frame [frame]. */
    fun cell(frame: Int): Pair<Int, Int> = columns[frame] to row

    /** Frame de la animación en bucle en el instante [time] (s). */
    fun loopFrame(time: Double): Int = floor(time / cycleSeconds * frames).toInt().mod(frames)

    /** Frame de la animación de una sola vez tras [elapsed] s: se queda en el último. */
    fun onceFrame(elapsed: Double): Int =
        min(frames - 1, floor(elapsed / cycleSeconds * frames).toInt()).coerceAtLeast(0)

    /** Si hay que reflejar el dibujo para que mire a la derecha ([right]) o a la izquierda. */
    fun flipFor(right: Boolean): Boolean = facesRight != null && facesRight != right

    companion object {
        /** Volando de perfil hacia la derecha ([right]) o hacia la izquierda. */
        fun flySideways(right: Boolean) = if (right) FlyRight else FlyLeft
    }
}

/** Nombre visible de cada especie. */
val PetSpecies.label: String
    get() = when (this) {
        PetSpecies.chick -> "Polluelo"
        PetSpecies.blueJay -> "Arrendajo"
        PetSpecies.crow -> "Cuervo"
        PetSpecies.magpie -> "Urraca"
        PetSpecies.beeEater -> "Abejaruco"
        PetSpecies.whiteDove -> "Paloma blanca"
        PetSpecies.kestrel -> "Cernícalo"
        PetSpecies.kingfisher -> "Martín pescador"
        PetSpecies.littleOwl -> "Mochuelo"
        PetSpecies.swallow -> "Golondrina"
        PetSpecies.wagtail -> "Lavandera"
        PetSpecies.hoopoe -> "Abubilla"
        PetSpecies.redKite -> "Milano real"
        PetSpecies.shrike -> "Alcaudón"
        PetSpecies.sparrow -> "Gorrión"
        PetSpecies.woodpecker -> "Pájaro carpintero"
        PetSpecies.longTailedTit -> "Mito"
        PetSpecies.warbler -> "Curruca cabecinegra"
        PetSpecies.robin -> "Petirrojo"
        PetSpecies.waxbill -> "Estrilda común"
        PetSpecies.swift -> "Vencejo"
        PetSpecies.goldfinch -> "Jilguero"
        PetSpecies.chiffchaff -> "Mosquitero"
        PetSpecies.blackbird -> "Mirlo"
        PetSpecies.flamingo -> "Flamenco"
        PetSpecies.curlew -> "Zarapito real"
        PetSpecies.coot -> "Focha común"
        PetSpecies.blackHeadedGull -> "Gaviota reidora"
        PetSpecies.nightjar -> "Chotacabras"
        PetSpecies.tawnyOwl -> "Cárabo común"
        PetSpecies.cattleEgret -> "Garza bueyera"
        PetSpecies.blackRedstart -> "Colirrojo tizón"
        PetSpecies.wallcreeper -> "Treparriscos"
        PetSpecies.skylark -> "Alondra común"
        PetSpecies.peregrineFalcon -> "Halcón peregrino"
        PetSpecies.goldenOriole -> "Oropéndola"
        PetSpecies.redLeggedPartridge -> "Perdiz roja"
        PetSpecies.greatBustard -> "Avutarda"
        PetSpecies.whiteStork -> "Cigüeña blanca"
        PetSpecies.bullfinch -> "Camachuelo"
        PetSpecies.beardedVulture -> "Quebrantahuesos"
        PetSpecies.greatTit -> "Carbonero"
        PetSpecies.blueTit -> "Herrerillo"
        PetSpecies.crestedTit -> "Herrerillo capuchino"
        PetSpecies.houseMartin -> "Avión común"
        PetSpecies.blackcap -> "Curruca capirotada"
        PetSpecies.nuthatch -> "Trepador azul"
    }

/** Nombre para las casillas de una línea, donde las que comparten la primera palabra no se distinguirían. */
val PetSpecies.shortLabel: String
    get() = when (this) {
        PetSpecies.warbler -> "Cabecinegra"
        PetSpecies.blackcap -> "Capirotada"
        PetSpecies.crestedTit -> "Capuchino"
        else -> label
    }

/** Hoja con la que se dibuja la especie (todas con la disposición de [BirdSheet]). */
val PetSpecies.sheet: DrawableResource
    get() = when (this) {
        PetSpecies.chick -> BirdSheet.sheet
        PetSpecies.blueJay -> Res.drawable.pet_arrendajo
        PetSpecies.crow -> Res.drawable.pet_cuervo
        PetSpecies.magpie -> Res.drawable.pet_urraca
        PetSpecies.beeEater -> Res.drawable.pet_abejaruco
        PetSpecies.whiteDove -> Res.drawable.pet_paloma
        PetSpecies.kestrel -> Res.drawable.pet_cernicalo
        PetSpecies.kingfisher -> Res.drawable.pet_pescador
        PetSpecies.littleOwl -> Res.drawable.pet_mochuelo
        PetSpecies.swallow -> Res.drawable.pet_golondrina
        PetSpecies.wagtail -> Res.drawable.pet_lavandera
        PetSpecies.hoopoe -> Res.drawable.pet_abubilla
        PetSpecies.redKite -> Res.drawable.pet_milano
        PetSpecies.shrike -> Res.drawable.pet_alcaudon
        PetSpecies.sparrow -> Res.drawable.pet_gorrion
        PetSpecies.woodpecker -> Res.drawable.pet_carpintero
        PetSpecies.longTailedTit -> Res.drawable.pet_mito
        PetSpecies.warbler -> Res.drawable.pet_curruca
        PetSpecies.robin -> Res.drawable.pet_petirrojo
        PetSpecies.waxbill -> Res.drawable.pet_estrilda
        PetSpecies.swift -> Res.drawable.pet_vencejo
        PetSpecies.goldfinch -> Res.drawable.pet_jilguero
        PetSpecies.chiffchaff -> Res.drawable.pet_mosquitero
        PetSpecies.blackbird -> Res.drawable.pet_mirlo
        PetSpecies.flamingo -> Res.drawable.pet_flamenco
        PetSpecies.curlew -> Res.drawable.pet_zarapito
        PetSpecies.coot -> Res.drawable.pet_focha
        PetSpecies.blackHeadedGull -> Res.drawable.pet_gaviota
        PetSpecies.nightjar -> Res.drawable.pet_chotacabras
        PetSpecies.tawnyOwl -> Res.drawable.pet_carabo
        PetSpecies.cattleEgret -> Res.drawable.pet_garza
        PetSpecies.blackRedstart -> Res.drawable.pet_colirrojo
        PetSpecies.wallcreeper -> Res.drawable.pet_treparriscos
        PetSpecies.skylark -> Res.drawable.pet_alondra
        PetSpecies.peregrineFalcon -> Res.drawable.pet_halcon
        PetSpecies.goldenOriole -> Res.drawable.pet_oropendola
        PetSpecies.redLeggedPartridge -> Res.drawable.pet_perdiz
        PetSpecies.greatBustard -> Res.drawable.pet_avutarda
        PetSpecies.whiteStork -> Res.drawable.pet_ciguena
        PetSpecies.bullfinch -> Res.drawable.pet_camachuelo
        PetSpecies.beardedVulture -> Res.drawable.pet_quebrantahuesos
        PetSpecies.greatTit -> Res.drawable.pet_carbonero
        PetSpecies.blueTit -> Res.drawable.pet_herrerillo
        PetSpecies.crestedTit -> Res.drawable.pet_capuchino
        PetSpecies.houseMartin -> Res.drawable.pet_avion
        PetSpecies.blackcap -> Res.drawable.pet_curruca_capirotada
        PetSpecies.nuthatch -> Res.drawable.pet_trepador
    }

/**
 * Tamaño relativo al dibujarla: el polluelo es el más pequeño, los pájaros pequeños (pocos
 * centímetros: mito, curruca, petirrojo...) se dibujan algo menores que el resto de adultos.
 * Las grandes de verdad (halcón, quebrantahuesos, avutarda y cigüeña), algo mayores.
 */
val PetSpecies.spriteScale: Float
    get() = when (this) {
        PetSpecies.chick -> 0.6f
        PetSpecies.longTailedTit,
        PetSpecies.warbler,
        PetSpecies.robin,
        PetSpecies.waxbill,
        PetSpecies.goldfinch,
        PetSpecies.chiffchaff,
        PetSpecies.wagtail,
        PetSpecies.swallow,
        PetSpecies.blackRedstart,
        PetSpecies.wallcreeper,
        PetSpecies.skylark,
        PetSpecies.bullfinch,
        PetSpecies.greatTit,
        PetSpecies.blueTit,
        PetSpecies.crestedTit,
        PetSpecies.houseMartin,
        PetSpecies.blackcap,
        PetSpecies.nuthatch,
        -> 0.8f
        PetSpecies.peregrineFalcon -> 1.12f
        PetSpecies.beardedVulture -> 1.2f
        PetSpecies.greatBustard, PetSpecies.whiteStork -> 1.25f
        else -> 1f
    }

/** Nombre del ritmo de vida (SleepRhythm), para la ficha. */
val SleepRhythm.label: String
    get() = when (this) {
        SleepRhythm.diurnal -> "Diurna"
        SleepRhythm.crepuscular -> "Crepuscular"
        SleepRhythm.nocturnal -> "Nocturna"
    }
