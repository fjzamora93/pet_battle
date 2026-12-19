package com.petbattle

import com.petbattle.features.defense.presentation.game.SkillSheet
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Image
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Las hojas de partícula (`skill_<elemento>.png` y `skill_<id>.png`, no los iconos) tienen
 * [SkillSheet.COLUMNS] frames cuadrados por fila (las de luz cargada, `skill_<id>_absorb.png`,
 * una sola fila), todos con dibujo (si no, la partícula
 * parpadearía al pasar por un frame vacío). Las montan tools/skill_sprites/generate_skills.py y
 * forge_sheet.py.
 */
class SkillSheetsTest {
    private val elements = setOf("skill_fire", "skill_water", "skill_air", "skill_electric", "skill_earth", "skill_blood", "skill_darkness", "skill_light")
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
    fun thereIsASheetPerElementAndSkill() {
        // 8 de elemento, 40 propias de habilidad (Ciclón y Tormenta eléctrica usan la de su elemento;
        // de las básicas solo tienen la suya Bola de fuego y Disparo de agua) y 3 de luz cargada
        // (Resplandor, Destello y Lanza de luz).
        // Más 1 de rebote (Electricidad estática) y 8 de los conos.
        assertEquals(8 + 40 + 3 + 1 + 8, sheets.size, sheets.keys.sorted().toString())
        assertEquals(3, sheets.keys.count { it.endsWith("_absorb") })
    }

    @Test
    fun theSheetsAreGridsOfSquareFrames() {
        for ((name, sheet) in sheets) {
            val s = sheet.width / SkillSheet.COLUMNS
            assertEquals(SkillSheet.COLUMNS * s, sheet.width, name)
            val rows = when {
                name in elements -> 3
                // Hojas propias con capa de estado (fila 2) sobre el pájaro afectado.
                name == "skill_blood_charm" || name == "skill_water_healing" || name == "skill_earth_sand" -> 3
                // Lenguas de fuego y Marea: la fila 2 es el trozo de estela.
                name == "skill_fire_tongues" || name == "skill_water_tide" -> 3
                // Deflagración: la fila 2 es el humo que deja el frente.
                name == "skill_fire_cone" -> 3
                name.endsWith("_absorb") || name.endsWith("_rebound") -> 1
                else -> 2
            }
            assertEquals(rows * s, sheet.height, name)
        }
    }

    @Test
    fun everyFrameHasDrawing() {
        for ((name, sheet) in sheets) {
            val s = sheet.width / SkillSheet.COLUMNS
            for (row in 0 until sheet.height / s) for (col in 0 until SkillSheet.COLUMNS) {
                assertTrue(hasDrawing(sheet, s, col, row), "$name: frame $col de la fila $row vacío")
            }
        }
    }
}
