package com.petbattle.features.combat.domain

/**
 * Valores de equilibrio del combate 1 contra 1 (duelo). Solo datos: modifícalos con libertad.
 * Las distancias van en unidades de arena: la arena mide siempre [ARENA_HEIGHT] de alto y su
 * ancho se ajusta a la proporción de la pantalla.
 */
object DuelBalance {
    /** Alto de la arena en unidades (el ancho depende de la pantalla). */
    const val ARENA_HEIGHT = 900.0

    /**
     * Lado de cada pájaro antes de conocer la pantalla. En pantalla se dibuja a la resolución
     * de su hoja (un píxel de la hoja = un píxel de pantalla, el mayor tamaño sin perder
     * nitidez), sin pasar de [MAX_BIRD_SIZE] (ver DuelGame.birdSizeFor).
     */
    const val DEFAULT_BIRD_SIZE = 150.0

    /** Lado máximo de un pájaro (unidades): en pantallas pequeñas, ~28 % del alto. */
    const val MAX_BIRD_SIZE = 250.0

    /** Distancia al centro a la que un proyectil le golpea, en fracción del lado del pájaro. */
    const val HIT_RADIUS_FRACTION = 1.0 / 3.0

    /** Margen entre el centro del pájaro y el borde al rebotar, en fracción de su lado. */
    const val EDGE_MARGIN_FRACTION = 0.4

    /** Rango de velocidades de vuelo (unidades/s). */
    const val MIN_SPEED = 170.0
    const val MAX_SPEED = 400.0

    /**
     * En cada rebote la velocidad se multiplica por un valor al azar de este rango (sube o
     * baja) y se ajusta a [MIN_SPEED]..[MAX_SPEED].
     */
    const val BOUNCE_SPEED_MIN_FACTOR = 0.75
    const val BOUNCE_SPEED_MAX_FACTOR = 1.3

    /** Desvío al azar de la dirección en cada rebote (radianes, a cada lado). */
    const val BOUNCE_ANGLE_JITTER = 0.3

    /** Velocidad de los proyectiles (unidades/s): más rápidos que los pájaros, pero esquivables. */
    const val PROJECTILE_SPEED = 600.0

    /** Vida de una mascota con la satisfacción global al máximo (la barra llena). */
    const val MAX_HEALTH = 100.0

    /** Daño de un golpe con el daño de combate al máximo (se escala por daño / daño máximo). */
    const val HIT_DAMAGE = 12.0

    /** Los disparos del duelo son más lentos que en defensa: intervalo × este factor. */
    const val FIRE_INTERVAL_SCALE = 1.5

    /** Segundos antes del primer disparo de cada uno (más un poco al azar). */
    const val FIRST_SHOT_DELAY = 1.0

    /** Error de puntería máximo (radianes, a cada lado) con la confianza a 0; a 100, ninguno. */
    const val MAX_AIM_ERROR = 0.35

    /** El empujón del aire (px de mapa de defensa) se multiplica por esto en la arena. */
    const val KNOCKBACK_SCALE = 3.0

    /** Segundos que dura el parpadeo al recibir un golpe. */
    const val HURT_FLASH = 0.25

    // --- Habilidades especiales (columna 5; sus tiempos y ritmos van en PetSkillsCatalog) ---

    /** Radio de las llamas del purgatorio (para rebotar y tocar), en fracción del lado del pájaro. */
    const val PURGATORY_RADIUS_FRACTION = 0.55

    /** Daño de la quemadura de cada toque del purgatorio, en golpes (× el 120 % del fuego). */
    const val PURGATORY_DAMAGE_FACTOR = 2.5

    /** Distancia de los virotes del toque helado al centro de su pájaro, en fracción de su lado. */
    const val ICE_BOLT_ORBIT_FRACTION = 1.1

    /** Velocidad de giro de los virotes del toque helado (radianes/s). */
    const val ICE_BOLT_ANGULAR_SPEED = 3.0

    /** Radio de un virote (para tocar), en fracción del lado del pájaro. */
    const val ICE_BOLT_RADIUS_FRACTION = 0.12

    /** Daño de un virote, en golpes. */
    const val ICE_BOLT_DAMAGE_FACTOR = 1.4

    /** Segundos que tarda un meteorito en caer desde que aparece su sombra. */
    const val METEOR_FALL_SECONDS = 0.6

    /** Radio del golpe de un meteorito, en fracción del lado del pájaro. */
    const val METEOR_BLAST_FRACTION = 1.0

    /** Daño de un meteorito, en golpes. */
    const val METEOR_DAMAGE_FACTOR = 1.4

    /** Daño del proyectil del relámpago en cadena, en golpes. */
    const val CHAIN_BOLT_DAMAGE_FACTOR = 0.35

    // --- Oscuridad y luz -----------------------------------------------------------------

    /** Lo más que puede bajar la velocidad de ataque con la luz (fracción de la inicial). */
    const val MIN_ATTACK_SPEED_FACTOR = 0.3

    /** Segundos que se ve la capa de oscuridad o de luz sobre un pájaro tras perder confianza o velocidad. */
    const val STATUS_MARK_SECONDS = 1.0

    /** Radio del halo de Drenar y del Aura sagrada, en fracción del lado del pájaro. */
    const val AURA_RADIUS_FRACTION = 0.9

    /** Daño del halo de Drenar y del Aura sagrada al tocar al rival, en golpes. */
    const val AURA_DAMAGE_FACTOR = 1.0

    /** Radio de las zonas de Tinieblas y Juicio, en fracción del lado del pájaro. */
    const val ZONE_RADIUS_FRACTION = 1.0

    /** Daño por segundo de las zonas de Tinieblas y Juicio al rival que está dentro, en golpes. */
    const val ZONE_DAMAGE_PER_SECOND = 0.3

    /** Distancia a la que la copia de Clonación oscura golpea al rival, en fracción del lado del pájaro. */
    const val CLONE_HIT_FRACTION = 0.6

    /** Daño del golpe de la copia de Clonación oscura, en golpes. */
    const val CLONE_DAMAGE_FACTOR = 1.0

    /** Radio del prisma (a esa distancia devuelve los proyectiles), en fracción del lado del pájaro. */
    const val PRISM_RADIUS_FRACTION = 0.75

    /** Daño de cada rayo entre nodos del relámpago en cadena, en golpes. */
    const val CHAIN_LINE_DAMAGE_FACTOR = 0.12
}
