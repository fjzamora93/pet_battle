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

    /**
     * Distancia al centro a la que un proyectil le golpea, en fracción del lado del pájaro (casi
     * medio lado: el dibujo entero; antes un tercio, y se colaban los que pasaban rozando). Los
     * proyectiles comprueban todo su recorrido de cada fotograma, no solo dónde acaban.
     */
    const val HIT_RADIUS_FRACTION = 0.45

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

    /**
     * Alcance de los proyectiles de corto alcance (columna 1), en lados de pájaro desde donde
     * salen: al recorrerlo se apagan. Los demás llegan hasta el borde de la pantalla.
     */
    const val SHORT_RANGE_FRACTION = 3.0

    /** Velocidad de los proyectiles (unidades/s): más rápidos que los pájaros, pero esquivables. */
    const val PROJECTILE_SPEED = 600.0

    /** Vida de una mascota con la satisfacción global al máximo (la barra llena). */
    const val MAX_HEALTH = 100.0

    /** Daño de un golpe con el daño de combate al máximo (se escala por daño / daño máximo). */
    const val HIT_DAMAGE = 5.0

    /**
     * Recarga de cada habilidad según su columna de la cuadrícula (índice = SkillRange.slot), en
     * segundos, con la velocidad de ataque al máximo. Se divide por la velocidad de ataque
     * actual / la máxima: más lenta, más recarga (ver DuelFlyer.cooldownOf). En la columna 4 es
     * lo que el halo tarda en volver tras golpear.
     */
    val SKILL_COOLDOWN_SECONDS = listOf(2.0, 1.0, 5.0, 1.5, 5.0, 5.0, 10.0)

    // --- Conos (columna 2) ------------------------------------------------------------------

    /** Segundos que el pájaro se queda parado lanzando el cono (lo que dura el cono). */
    const val CONE_SECONDS = 0.6

    /** Segundos que tarda el cono en alcanzar su largo entero (crece desde el pico). */
    const val CONE_GROW_SECONDS = 0.15

    /** Largo del cono, en lados de pájaro desde el centro del que lo lanza. */
    const val CONE_LENGTH_FRACTION = 3.0

    /** Mitad de la abertura del cono (radianes): ~26° a cada lado. */
    const val CONE_HALF_ANGLE = 0.45

    /** Daño del cono al rival que esté dentro, en golpes (una vez por cono). */
    const val CONE_DAMAGE_FACTOR = 1.5

    /** Segundos antes del primer disparo de cada uno (más un poco al azar). */
    const val FIRST_SHOT_DELAY = 1.0

    /**
     * La confianza es la probabilidad de acertar (DuelGame.aimFrom): un disparo que falla sale
     * desviado lo justo para pasar fuera del radio de golpe, más este margen (radianes, entre 1 y
     * 2 veces), para que se vea que falla.
     */
    const val MISS_ANGLE_MARGIN = 0.12

    /**
     * Distancia (en fracción del lado del pájaro, más el radio de lo que toca) a la que un
     * proyectil de luz rompe lo del rival.
     */
    const val LIGHT_BREAK_RADIUS_FRACTION = 0.3

    /**
     * Probabilidad con la que un proyectil de luz (o el Aura sagrada) rompe un ataque enemigo con
     * el que choca: empieza en esta, y cada vez que un ataque de luz acierta al rival o rompe algo,
     * el pájaro gana [LIGHT_BREAK_CHANCE_PER_HIT] durante el resto del combate, hasta
     * [LIGHT_BREAK_MAX_CHANCE]. Se tira una sola vez por cada par (proyectil de luz, ataque).
     */
    const val LIGHT_BREAK_BASE_CHANCE = 0.10
    const val LIGHT_BREAK_CHANCE_PER_HIT = 0.05
    const val LIGHT_BREAK_MAX_CHANCE = 1.0

    /**
     * Toque helado y Vampirismo: cada virote que falta vuelve a aparecer al cabo de estos segundos
     * (÷ la velocidad de ataque), uno detrás de otro.
     */
    const val BOLT_REGROW_SECONDS = 5.0

    /** Virotes de Vampirismo lanzados: velocidad (× la de un proyectil) y tamaño (× el de una partícula). */
    const val VAMPIRISM_BOLT_SPEED_FACTOR = 1.8
    const val VAMPIRISM_BOLT_SIZE_FACTOR = 1.8

    /** Lo que ensancha el impacto de un virote de Vampirismo lanzado (fracción del lado del pájaro). */
    const val VAMPIRISM_BOLT_EXTRA_RADIUS_FRACTION = 0.15

    /** Lo que crece el círculo de succión del Vampirismo (lados) por cada virote lanzado que acierta. */
    const val VAMPIRISM_RANGE_PER_HIT = 0.5

    /** Velocidad de vuelo que gana un pájaro por cada golpe de aire que da. */
    const val AIR_FLIGHT_PER_HIT = 0.05

    /** Tope de la velocidad de vuelo ganada con el aire (+80 %). */
    const val AIR_FLIGHT_MAX = 0.8

    /** Velocidad de ataque que gana un pájaro por cada golpe de electricidad que da. */
    const val ELECTRIC_ATTACK_PER_HIT = 0.05

    /** Tope de la velocidad de ataque ganada con la electricidad (+80 %). */
    const val ELECTRIC_ATTACK_MAX = 0.8

    /** Resistencia que gana un pájaro por cada golpe de tierra que da (fracción del daño recibido). */
    const val RESISTANCE_PER_EARTH_HIT = 0.05

    /** Tope de la resistencia: nunca se ahorra más de esta fracción del daño. */
    const val MAX_RESISTANCE = 0.8

    /**
     * Lo más lento que puede volar un pájaro por las ralentizaciones del agua (temporal más
     * permanente): esta fracción de su velocidad. Sin ella, con 40 golpes de agua se pararía.
     */
    const val MIN_FLIGHT_FACTOR = 0.1

    /**
     * Distancia (unidades de arena) desde la que cae un meteorito hasta su punto, en diagonal
     * desde arriba a la izquierda: decide dónde está mientras cae (se dibuja y se puede romper ahí).
     */
    const val METEOR_FALL_DISTANCE = 420.0

    /** El empujón del aire (px de mapa de defensa) se multiplica por esto en la arena. */
    const val KNOCKBACK_SCALE = 3.0

    /** Segundos que dura el parpadeo al recibir un golpe. */
    const val HURT_FLASH = 0.25

    // --- Choques entre pájaros enemigos ---------------------------------------------------------

    /** Segundos que se quedan quietos los dos al chocar, antes de salir rebotados. */
    const val BUMP_STOP_SECONDS = 0.18

    /** Segundos tras un choque en los que no vuelven a chocar (para que no se queden pegados). */
    const val BUMP_COOLDOWN_SECONDS = 0.8

    // --- Espectro (copias de oscuridad) ---------------------------------------------------------

    /** Segundos hasta que una copia recién creada lanza por primera vez la otra habilidad de su dueño. */
    const val CLONE_FIRST_CAST_SECONDS = 0.6

    // --- Hueco manual (activas, columnas 2, 5 y 6: se lanza al tocar la pantalla) -------------------------


    /** El rival lanza su manual cuando la tiene lista más un retraso al azar de hasta estos segundos. */
    const val OPPONENT_MANUAL_MAX_DELAY = 1.0

    // --- Halos (columna 4) y áreas (columna 5) sin lógica propia ------------------------------

    /** Radio del golpe en área (columna 5), en fracción del lado del pájaro. */
    const val AREA_RADIUS_FRACTION = 0.6

    /** Segundos desde que se toca hasta que cae el golpe en área (se ve el aro donde caerá). */
    const val AREA_DELAY_SECONDS = 0.4

    /** Daño del golpe en área, en golpes (con el efecto de su elemento). */
    const val AREA_DAMAGE_FACTOR = 1.5

    // --- Habilidades especiales (columna 6; sus tiempos y ritmos van en PetSkillsCatalog) ---

    /** Radio de las llamas del purgatorio (para rebotar y tocar), en fracción del lado del pájaro. */
    const val PURGATORY_RADIUS_FRACTION = 0.35

    /** Daño de la quemadura de cada toque del purgatorio, en golpes (× el 120 % del fuego). */
    const val PURGATORY_DAMAGE_FACTOR = 2.5

    /** Distancia de los virotes del toque helado al centro de su pájaro, en fracción de su lado. */
    const val ICE_BOLT_ORBIT_FRACTION = 0.8

    /** Velocidad de giro de los virotes del toque helado (radianes/s). */
    const val ICE_BOLT_ANGULAR_SPEED = 3.0

    /** Radio de un virote (para tocar), en fracción del lado del pájaro. */
    const val ICE_BOLT_RADIUS_FRACTION = 0.12


    /** Segundos que tarda un meteorito en caer desde que aparece su sombra. */
    const val METEOR_FALL_SECONDS = 0.5

    /** Radio del golpe de un meteorito, en fracción del lado del pájaro. */
    const val METEOR_BLAST_FRACTION = 0.6

    /** Daño de un meteorito, en golpes. */
    const val METEOR_DAMAGE_FACTOR = 1.0

    /** Daño del proyectil del relámpago en cadena, en golpes. */
    const val CHAIN_BOLT_DAMAGE_FACTOR = 1.0

    // --- Oscuridad y luz -----------------------------------------------------------------

    /** Segundos que se ve la capa de oscuridad sobre un pájaro tras perder confianza. */
    const val STATUS_MARK_SECONDS = 1.0

    /**
     * Silencio de la oscuridad: cada golpe de oscuridad (también Drenar y Espectro) suma estos
     * segundos a la recarga en curso de todas las habilidades del que lo recibe (automática,
     * manual, halo que se esté recargando y virotes del Toque helado que falten). No es
     * permanente: solo retrasa lo que ya estaba recargándose.
     */
    const val DARK_SILENCE_SECONDS = 1.0

    /** Radio de los halos (columna 4: Drenar, Aura sagrada y los demás), en fracción del lado del pájaro. */
    const val AURA_RADIUS_FRACTION = 0.6

    /** Daño de un halo (columna 4) al tocar al rival, en golpes (lo que cura el Aura sagrada). */
    const val AURA_DAMAGE_FACTOR = 1.0

    /** Distancia a la que la copia del Espectro golpea al rival, en fracción del lado del pájaro. */
    const val CLONE_HIT_FRACTION = 0.45

    /** Daño del golpe de la copia del Espectro, en golpes. */
    const val CLONE_DAMAGE_FACTOR = 1.0

    /** Radio del prisma (a esa distancia devuelve los proyectiles), en fracción del lado del pájaro. */
    const val PRISM_RADIUS_FRACTION = 0.55

    /** Daño de cada rayo entre nodos del relámpago en cadena, en golpes. */
    const val CHAIN_LINE_DAMAGE_FACTOR = 1.0
}
