package com.petbattle.shared_features.pet_food.domain

/**
 * Precio y saciedad de cada comida. Solo datos: modifícalos con libertad. Equilibrio (2026-12-21,
 * detalle en docs/reglas-de-cuidado.md, sección 5):
 * - Una mascota pierde unos 163 de hambre al día (18 h despierta a −8/h y 6 h dormida al 40 %).
 * - **Las caras no salen más a cuenta por punto de hambre, sino por comodidad**: sacian más por
 *   ración (menos veces al día) a un precio por punto algo mayor. Así, alimentar una mascota cuesta
 *   **de 8 a 11 de oro al día** según lo que coma (≈ un duelo ganado), y su dieta no la hace mucho más
 *   cara de mantener: semillas 8 raciones al día, pescado menos de 3.
 */
object FoodBalance {
    /** Oro que cuesta dejar una ración de [food] en el suelo (el manjar no se compra: 0). */
    fun price(food: Food): Int = when (food) {
        Food.seeds, Food.insects -> 1
        Food.worms, Food.fruit -> 2
        Food.nuts, Food.carrion -> 3
        Food.fish, Food.nectar -> 4
        Food.rareTreat -> 0
    }

    /** Hambre que sacia una ración de [food] de su dieta (20, 17,5, 16,7 y 15 por moneda). */
    fun satiety(food: Food): Double = when (food) {
        Food.seeds, Food.insects -> 20.0
        Food.worms, Food.fruit -> 35.0
        Food.nuts, Food.carrion -> 50.0
        Food.fish, Food.nectar -> 60.0
        Food.rareTreat -> RARE_TREAT_SATIETY
    }

    /** Darle su antojo sacia esto veces más (con semillas, 20 → 32). */
    const val CRAVING_MULTIPLIER = 1.6

    /** El manjar sacia esto, lo coma quien lo coma (y cumple cualquier antojo): como la mejor comida. */
    const val RARE_TREAT_SATIETY = 60.0

    /** Oro con el que empieza una partida nueva: para las primeras comidas del primer polluelo. */
    const val STARTING_GOLD = 30
}
