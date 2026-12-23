package com.petbattle.shared_features.pet_food.domain

/**
 * Precio y saciedad de cada comida. Solo datos: modifícalos con libertad. Equilibrio (2026-12-21,
 * detalle en docs/reglas-de-cuidado.md, sección 5):
 * - Una mascota pierde unos 163 de hambre al día (18 h despierta a −8/h y 6 h dormida al 40 %).
 * - **Cada comida llena como poco un tercio de la barra** (2026-12-23). Las caras no salen más a
 *   cuenta por punto de hambre, sino por comodidad: sacian más por ración (menos veces al día) a un
 *   precio por punto mayor. Alimentar una mascota cuesta **de 5 a 11 de oro al día** según lo que
 *   coma: semillas 5 raciones al día, pescado menos de 3.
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

    /**
     * Hambre que sacia una ración de [food] de su dieta: **como poco un tercio de la barra** (34 de
     * 100), para que cada comida se note (34, 20, 16,7 y 15 por moneda).
     */
    fun satiety(food: Food): Double = when (food) {
        Food.seeds, Food.insects -> MIN_SATIETY
        Food.worms, Food.fruit -> 40.0
        Food.nuts, Food.carrion -> 50.0
        Food.fish, Food.nectar -> 60.0
        Food.rareTreat -> RARE_TREAT_SATIETY
    }

    /** Lo menos que sacia una comida: un tercio de la barra de hambre (de 100). */
    const val MIN_SATIETY = 34.0

    /** Darle su antojo sacia esto veces más (con semillas, 34 → 54,4). */
    const val CRAVING_MULTIPLIER = 1.6

    /** El manjar sacia esto, lo coma quien lo coma (y cumple cualquier antojo): como la mejor comida. */
    const val RARE_TREAT_SATIETY = 60.0

    /** Oro con el que empieza una partida nueva: para las primeras comidas del primer polluelo. */
    const val STARTING_GOLD = 30
}
