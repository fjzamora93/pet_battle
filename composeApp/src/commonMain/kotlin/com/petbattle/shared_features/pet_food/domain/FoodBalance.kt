package com.petbattle.shared_features.pet_food.domain

/**
 * Precio y saciedad de cada comida. Solo datos: modifícalos con libertad. Las mejores comidas
 * (las que más sacian) son más caras. **Provisional**: falta una propuesta que equilibre el coste
 * de las comidas con los ingresos del juego (ver docs/propuesta-cuidados.md).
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

    /** Hambre que sacia una ración de [food] de su dieta. */
    fun satiety(food: Food): Double = when (food) {
        Food.seeds, Food.insects -> 20.0
        Food.worms, Food.fruit -> 25.0
        Food.nuts, Food.carrion -> 30.0
        Food.fish, Food.nectar -> 35.0
        Food.rareTreat -> RARE_TREAT_SATIETY
    }

    /** Darle su antojo sacia esto veces más (con semillas, 20 → 32). */
    const val CRAVING_MULTIPLIER = 1.6

    /** El manjar sacia esto, lo coma quien lo coma (y cumple cualquier antojo). */
    const val RARE_TREAT_SATIETY = 40.0

    /** Oro con el que empieza una partida nueva: para las primeras comidas del primer polluelo. */
    const val STARTING_GOLD = 30
}
