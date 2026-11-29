package com.petbattle.features.exploration.domain

/**
 * Relieve de una habitación tal y como se ve en su imagen (vista cenital en ¾): para cada punto
 * de la pantalla, a qué altura está la superficie que se ve ahí. Es una rejilla de [rows] (una
 * cadena por fila, de arriba abajo) que cubre la habitación entera; cada carácter es un dígito
 * y la altura es dígito × [STEP] unidades. Las paredes de los acantilados llevan la altura del
 * suelo de abajo (la superficie de arriba empieza en su borde).
 *
 * Se genera con tools/exploration_maps/build_heights.py a partir de una imagen en grises por
 * habitación (ver docs/exploracion.md).
 */
class HeightGrid(private val rows: List<String>, private val roomWidth: Double, private val roomHeight: Double) {
    private val columns = rows.first().length

    init {
        require(rows.all { it.length == columns && it.all(Char::isDigit) }) { "Rejilla de alturas mal formada" }
    }

    /** Altura (unidades) de la superficie que se ve en (x, y); fuera de la habitación, la del borde. */
    fun heightAt(x: Double, y: Double): Double {
        val col = (x / roomWidth * columns).toInt().coerceIn(0, columns - 1)
        val row = (y / roomHeight * rows.size).toInt().coerceIn(0, rows.size - 1)
        return rows[row][col].digitToInt() * STEP
    }

    companion object {
        /** Unidades de altura por cada dígito de la rejilla. */
        const val STEP = 0.5
    }
}
