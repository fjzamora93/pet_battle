package com.petbattle

import com.petbattle.shared_features.pet_species.presentation.BirdAnimation
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La hoja del pájaro de referencia casa con lo que declara BirdAnimation: tiene dibujo en todos
 * los frames de cada animación (si no, el pájaro parpadearía al llegar a un frame vacío) y mide
 * lo que monta tools/bird_sprites/reference_sheet_chroma.py.
 */
class BirdSheetsTest {
    private val sheet = Bitmap.makeFromImage(
        Image.makeFromEncoded(File("src/commonMain/composeResources/drawable/pet_reference.png").readBytes()),
    )

    /** Si la casilla ([col], [row]) tiene algún píxel visible (muestreando cada 4 px). */
    private fun hasDrawing(col: Int, row: Int): Boolean {
        val s = BirdSheet.FRAME_SIZE
        for (y in row * s until (row + 1) * s step 4) for (x in col * s until (col + 1) * s step 4) {
            if ((sheet.getColor(x, y) ushr 24) > 40) return true
        }
        return false
    }

    @Test
    fun theSheetIsAGridOfFrames() {
        assertEquals(11 * BirdSheet.FRAME_SIZE, sheet.width)
        assertEquals(8 * BirdSheet.FRAME_SIZE, sheet.height)
    }

    @Test
    fun everyDeclaredFrameHasDrawing() {
        for (animation in BirdAnimation.entries) for (frame in 0 until animation.frames) {
            val (col, row) = animation.cell(frame)
            assertTrue(hasDrawing(col, row), "$animation: frame $frame (casilla $col,$row) vacío")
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
