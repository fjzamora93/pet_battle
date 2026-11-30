package com.petbattle.core.config

/**
 * Para qué dispositivo se ha compilado la app. En Android lo fija el flavor de Gradle
 * (`normal` o `watch`); en escritorio es [normal] salvo que se arranque con `-Pwatch`.
 */
enum class AppVariant {
    /** Móvil, tableta o escritorio: todas las pantallas (bioma, combate, defensa y exploración). */
    normal,

    /** Reloj: una sola pantalla, el bioma con una sola mascota visible (WatchScreen). */
    watch;

    companion object {
        /** Lee el nombre de la variante ("normal" o "watch"); cualquier otra cosa es [normal]. */
        fun parse(name: String?): AppVariant = entries.firstOrNull { it.name == name } ?: normal
    }
}
