package com.petbattle

import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.BirdAnimation
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Las hojas de los pájaros (la de referencia y la de cada especie) casan con lo que declara
 * BirdAnimation: tienen dibujo en todos los frames de cada animación (si no, el pájaro
 * parpadearía al llegar a un frame vacío) y miden lo que montan tools/bird_sprites/
 * reference_sheet_chroma.py y species_sheet_black.py.
 */
class BirdSheetsTest {
    /** Ficheros de las hojas: la de referencia (polluelo) y una por especie adulta. */
    private val files = listOf(
        "pet_polluelo", "pet_arrendajo", "pet_cuervo", "pet_urraca", "pet_abejaruco", "pet_paloma", "pet_cernicalo",
        "pet_pescador", "pet_mochuelo", "pet_golondrina", "pet_lavandera", "pet_abubilla",
        "pet_milano", "pet_alcaudon", "pet_gorrion", "pet_carpintero", "pet_mito", "pet_petirrojo",
        "pet_estrilda", "pet_vencejo", "pet_jilguero", "pet_mosquitero", "pet_curruca", "pet_mirlo",
        "pet_flamenco", "pet_zarapito", "pet_focha", "pet_gaviota", "pet_chotacabras", "pet_carabo",
        "pet_garza", "pet_colirrojo", "pet_treparriscos", "pet_alondra", "pet_halcon", "pet_oropendola", "pet_perdiz",
        "pet_avutarda", "pet_ciguena", "pet_camachuelo", "pet_quebrantahuesos", "pet_carbonero", "pet_herrerillo", "pet_capuchino",
        "pet_avion", "pet_curruca_capirotada", "pet_trepador",
    )
    private val sheets = files.associateWith {
        Bitmap.makeFromImage(Image.makeFromEncoded(File("src/commonMain/composeResources/drawable/$it.png").readBytes()))
    }

    /** Si la casilla ([col], [row]) de [sheet] tiene algún píxel visible (muestreando cada 4 px). */
    private fun hasDrawing(sheet: Bitmap, col: Int, row: Int): Boolean {
        val s = BirdSheet.FRAME_SIZE
        for (y in row * s until (row + 1) * s step 4) for (x in col * s until (col + 1) * s step 4) {
            if ((sheet.getColor(x, y) ushr 24) > 40) return true
        }
        return false
    }

    @Test
    fun everySpeciesHasASheet() {
        assertEquals(PetSpecies.entries.size, files.size)
    }

    @Test
    fun theSheetsAreGridsOfFrames() {
        for ((name, sheet) in sheets) {
            assertEquals(11 * BirdSheet.FRAME_SIZE, sheet.width, name)
            assertEquals(8 * BirdSheet.FRAME_SIZE, sheet.height, name)
        }
    }

    @Test
    fun everyDeclaredFrameHasDrawing() {
        for ((name, sheet) in sheets) for (animation in BirdAnimation.entries) for (frame in 0 until animation.frames) {
            val (col, row) = animation.cell(frame)
            assertTrue(hasDrawing(sheet, col, row), "$name, $animation: frame $frame (casilla $col,$row) vacío")
        }
    }

    @Test
    fun framesAdvanceWithTime() {
        val idle = BirdAnimation.Idle
        // A mitad de ciclo, el frame de la mitad; y vuelve a empezar.
        assertEquals(idle.frames / 2, idle.loopFrame(idle.cycleSeconds / 2 + 1e-6))
        assertEquals(0, idle.loopFrame(idle.cycleSeconds + 1e-6))
        // Las de una sola vez se quedan en el último.
        assertEquals(BirdAnimation.Cheer.frames - 1, BirdAnimation.Cheer.onceFrame(99.0))
    }
}
