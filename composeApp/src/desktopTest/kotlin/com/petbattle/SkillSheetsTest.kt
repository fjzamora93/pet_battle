package com.petbattle

import com.petbattle.shared_features.pet_skills.presentation.ParticleSheet
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog

/**
 * Las hojas de partícula (`skill_<id>.png`, no los iconos): una por cada habilidad de la cuadrícula,
 * todas con [ParticleSheet.COLUMNS] frames cuadrados por fila y [ParticleSheet.ROWS] filas. Cada fila
 * está entera o vacía (una a medias parpadearía al pasar por un frame vacío). Las montan
 * tools/skill_sprites/generate_skills.py y forge_sheet.py.
 */
class SkillSheetsTest {
    private val sheets = File("src/commonMain/composeResources/drawable")
        .listFiles { f -> f.name.startsWith("skill_") && !f.name.startsWith("skill_icon_") && f.name.endsWith(".png") }!!
        .associate { it.nameWithoutExtension to Bitmap.makeFromImage(Image.makeFromEncoded(it.readBytes())) }

    /** Si el frame ([col], [row]) de lado [s] tiene algún píxel visible (muestreando cada 2 px). */
    private fun hasDrawing(sheet: Bitmap, s: Int, col: Int, row: Int): Boolean {
        for (y in row * s until (row + 1) * s step 2) for (x in col * s until (col + 1) * s step 2) {
            if ((sheet.getColor(x, y) ushr 24) > 40) return true
        }
        return false
    }

    @Test
    fun thereIsASheetPerSkill() {
        val skills = PetSkillsCatalog.combatGrid.flatten().map { "skill_${it.id}" }.toSet()
        assertEquals(64, skills.size)
        assertEquals(skills, sheets.keys)
    }

    @Test
    fun theSheetsAreGridsOfSquareFrames() {
        for ((name, sheet) in sheets) {
            val s = sheet.width / ParticleSheet.COLUMNS
            assertEquals(ParticleSheet.COLUMNS * s, sheet.width, name)
            assertEquals(ParticleSheet.ROWS * s, sheet.height, name)
        }
    }

    @Test
    fun everyRowIsWholeOrEmpty() {
        for ((name, sheet) in sheets) {
            val s = sheet.width / ParticleSheet.COLUMNS
            for (row in 0 until ParticleSheet.ROWS) {
                val drawn = (0 until ParticleSheet.COLUMNS).map { hasDrawing(sheet, s, it, row) }
                assertTrue(drawn.all { it } || drawn.none { it }, "$name: la fila $row está a medias ($drawn)")
            }
        }
    }
}
