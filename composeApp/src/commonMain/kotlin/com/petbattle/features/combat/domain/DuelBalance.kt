package com.petbattle.features.combat.domain

import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.PetElement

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
     * Movimiento manual de tu pájaro (hasta el punto tocado): velocidad (unidades/s), la media del
     * rango de vuelo automático. Se multiplica por su factor de vuelo de ahora (aire, agua, tamaño),
     * como el vuelo automático.
     */
    const val MANUAL_FLIGHT_SPEED = (MIN_SPEED + MAX_SPEED) / 2

    /**
     * En cada rebote la velocidad se multiplica por un valor al azar de este rango (sube o
     * baja) y se ajusta a [MIN_SPEED]..[MAX_SPEED].
     */
    const val BOUNCE_SPEED_MIN_FACTOR = 0.75
    const val BOUNCE_SPEED_MAX_FACTOR = 1.3

    /** Desvío al azar de la dirección en cada rebote (radianes, a cada lado). */
    const val BOUNCE_ANGLE_JITTER = 0.3

    /**
     * Alcance de los proyectiles de corto alcance (activas de nivel 2), en lados de pájaro desde donde
     * salen: al recorrerlo se apagan. Los demás llegan hasta el borde de la pantalla.
     */
    const val SHORT_RANGE_FRACTION = 2.5

    /** Velocidad de los disparos (activas de niveles 1, 2 y 3), en unidades/s: más rápidos que los pájaros, pero esquivables. */
    const val SHOT_SPEED = 800.0

    /** Velocidad de los demás proyectiles (virotes y orbes de los especiales), en unidades/s. */
    const val PROJECTILE_SPEED = 600.0

    /** La velocidad normal del proyectil de una habilidad de la columna [range]. */
    fun projectileSpeedOf(range: SkillRange?): Double = when (range) {
        SkillRange.basic, SkillRange.short, SkillRange.long -> SHOT_SPEED
        else -> PROJECTILE_SPEED
    }

    /**
     * Vida de una mascota de nivel 0 con la satisfacción global al máximo (la barra llena); cada
     * nivel suma [HEALTH_PER_LEVEL] ([maxHealth]).
     */
    const val MAX_HEALTH = 100.0

    /** Vida que suma cada nivel (nivel 10: 200). */
    const val HEALTH_PER_LEVEL = 10.0

    /** Vida que suma cada nivel a los jefes de la campaña: algo más que a tus mascotas (ventaja del jefe). */
    const val BOSS_HEALTH_PER_LEVEL = 12.0

    /** Vida máxima de nivel [level], con [perLevel] por nivel (la de los jefes: [BOSS_HEALTH_PER_LEVEL]). */
    fun maxHealth(level: Int, perLevel: Double = HEALTH_PER_LEVEL): Double = MAX_HEALTH + perLevel * level.coerceAtLeast(0)

    /** Daño de un golpe con el daño de combate al máximo (se escala por daño / daño máximo). */
    const val HIT_DAMAGE = 5.0

    /**
     * Tiempo de cada combate (de cada oleada, si hay varias): si al acabar siguen los dos en pie,
     * gana el que más vida tenga (tu pájaro contra los rivales en pie, sumados; si empatan, tú).
     */
    const val FIGHT_TIME_LIMIT_SECONDS = 120.0

    // --- Frenesí ------------------------------------------------------------------------------

    /**
     * Gracia: durante los primeros segundos del duelo (de cada oleada) no hay frenesí. Después entra
     * el **frenesí**: el daño de cada pájaro crece sin tope.
     */
    const val FRENZY_GRACE_SECONDS = 10.0

    /**
     * Lo que crece el multiplicador de daño del frenesí por segundo, pasada la gracia: +5 % de daño
     * por segundo (×2 a los 30 s, ×3 a los 50 s; DuelFlyer.frenzy).
     */
    const val FRENZY_PER_SECOND = 0.05

    /**
     * Umbrales en los que la pantalla avisa (cambio de color y pulso).
     */
    val FRENZY_ALERT_MULTIPLIERS = listOf(2.0, 3.0, 5.0)

    /**
     * Recarga de cada habilidad según su columna de la cuadrícula, en segundos, con la velocidad
     * de ataque al máximo. Se divide por la velocidad de ataque actual / la máxima: más lenta, más
     * recarga (ver DuelFlyer.cooldownOf). En la pasiva de nivel 2 (los halos) es lo que el halo
     * tarda en volver tras golpear; la pasiva de nivel 1 (al chocar) no tiene recarga.
     */
    val SKILL_COOLDOWN_SECONDS: Map<SkillRange, Double> = mapOf(
        SkillRange.touch to 0.0,
        SkillRange.defensive to 5.0,
        SkillRange.basic to 2.0,
        SkillRange.short to 1.5,
        SkillRange.cone to 5.0,
        SkillRange.long to 2.5,
        SkillRange.area to 5.0,
        SkillRange.special to 10.0,
    )

    /** Recarga base (con la velocidad de ataque al máximo) de una habilidad de la columna [range]. */
    fun cooldownFor(range: SkillRange?): Double = SKILL_COOLDOWN_SECONDS.getValue(range ?: SkillRange.basic)

    // --- Conos (activas de nivel 4) ---------------------------------------------------------------

    /** Segundos que el pájaro canaliza (se queda parado) lanzando el cono, y lo que dura un cono sin lógica propia. */
    const val CONE_SECONDS = 0.6

    /** Canalización de las Fauces (sangre): más larga que la de los demás conos. */
    const val BLOOD_CONE_CHANNEL_SECONDS = 1.0

    /**
     * Segundos que canaliza (parado) quien lanza el cono de [element]: el fuego, el aire y la
     * oscuridad lo lanzan al instante; la sangre, [BLOOD_CONE_CHANNEL_SECONDS]; los demás, [CONE_SECONDS] (o lo que
     * avise el cono, [warnSeconds], si es más).
     */
    fun coneChannelSeconds(element: PetElement?, warnSeconds: Double = 0.0): Double = when (element) {
        PetElement.fire, PetElement.air, PetElement.darkness -> 0.0
        PetElement.blood -> BLOOD_CONE_CHANNEL_SECONDS
        else -> maxOf(CONE_SECONDS, warnSeconds)
    }

    /**
     * Zarcillos de oscuridad: cada golpe de oscuridad que ha recibido el enemigo los abre estos
     * radianes más (10°), hasta [TENDRIL_MAX_DARK_HITS] golpes (+90°). Salen más zarcillos en
     * proporción a la abertura.
     */
    const val TENDRIL_ANGLE_PER_DARK_HIT = 10.0 * kotlin.math.PI / 180

    /** Golpes de oscuridad que cuentan para abrir los zarcillos. */
    const val TENDRIL_MAX_DARK_HITS = 9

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
     * proyectil que puede romper (de luz con confianza extra, o con mejoras de romper) rompe lo del rival.
     */
    const val LIGHT_BREAK_RADIUS_FRACTION = 0.3

    /**
     * Luz: un proyectil de luz no rompe lo que le sale con su extra de luz, lo **absorbe**: suma
     * esta parte del daño de lo absorbido (antes de resistencia) al daño de su golpe, si llega a
     * acertar. Se suma con cada cosa que absorba.
     */
    const val LIGHT_ABSORB_DAMAGE_FRACTION = 0.5

    /**
     * Luz: un proyectil que ha absorbido algo se hace así de grande (× su tamaño): golpea con un
     * impacto (hitbox) un 50 % mayor y absorbe desde más lejos. No crece más con nuevas absorciones.
     */
    const val LIGHT_ABSORB_SIZE_FACTOR = 1.5

    /** Lanza de luz: segundos que tarda la estela del rayo en apagarse cuando su cabeza sale de la pantalla. */
    const val LIGHT_BEAM_FADE_SECONDS = 0.35

    /** Lanza de luz: largo de la estela del rayo arcoíris, en pájaros (la que se ve y la que golpea). */
    const val LIGHT_BEAM_TRAIL_BIRDS = 5.0

    /** Pájaros de haz que deja detrás la cabeza del Láser de calor (solo se ve: no golpea). */
    const val HEAT_LASER_TRAIL_BIRDS = 3.5

    /**
     * Luz: cada acierto de luz (o choque de un pájaro de luz con el rival) le **sube la confianza**.
     * La primera vez, [LIGHT_CONFIDENCE_FIRST_GAIN] puntos; cada subida siguiente,
     * [LIGHT_CONFIDENCE_GAIN_STEP] más que la anterior (+5, +10, +15…). Lo que pase de la confianza
     * máxima (100) es el **extra**: probabilidad de romper el ataque enemigo con el que choca un
     * ataque de luz y **daño crítico** (× 1 + extra) del siguiente golpe de luz. Romper o dar el
     * crítico lo gasta (la confianza vuelve a 100); el crítico, además, vuelve a subirla (sin tope),
     * y romper no. Ver DuelGame.gainLightConfidence.
     */
    const val LIGHT_CONFIDENCE_FIRST_GAIN = 5.0
    const val LIGHT_CONFIDENCE_GAIN_STEP = 5.0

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

    /** La Pesadilla golpea con una zona este tanto más grande que un proyectil normal (se dibuja aún mayor: ver DuelRenderer.drawnLarger). */
    const val NIGHTMARE_HIT_SIZE_FACTOR = 1.1

    /** La Megalochispa (electricidad, activa 3) viaja este tanto más rápido que un proyectil normal. */
    const val MEGASPARK_SPEED_FACTOR = 1.1

    /** Lo que crece el círculo de succión del Vampirismo (lados) por cada virote lanzado que acierta. */
    const val VAMPIRISM_RANGE_PER_HIT = 0.5

    /** Velocidad de vuelo que gana un pájaro por cada golpe de aire que da. */
    const val AIR_FLIGHT_PER_HIT = 0.05

    /** Tope de la velocidad de vuelo ganada con el aire (+200 %). */
    const val AIR_FLIGHT_MAX = 2.0

    /**
     * Velocidad de proyectil que gana un pájaro por cada golpe de aire que da (lo mismo que el vuelo),
     * hasta [AIR_PROJECTILE_MAX]. Solo la usan sus disparos de aire (Ráfaga, Ventisca y Vendaval).
     */
    const val AIR_PROJECTILE_PER_HIT = 0.05

    /** Tope de la velocidad de proyectil ganada con el aire (+200 %). */
    const val AIR_PROJECTILE_MAX = 2.0

    /** Velocidad de ataque que gana un pájaro por cada golpe de electricidad que da. */
    const val ELECTRIC_ATTACK_PER_HIT = 0.08

    /** Tope de la velocidad de ataque ganada con la electricidad (+80 %). */
    const val ELECTRIC_ATTACK_MAX = 0.8

    /** Resistencia que gana un pájaro por cada golpe de tierra que da (fracción del daño recibido). */
    const val RESISTANCE_PER_EARTH_HIT = 0.05

    /** Tope de la resistencia: nunca se ahorra más de esta fracción del daño. */
    const val MAX_RESISTANCE = 0.8


    /** Lo más baja que puede quedar la confianza por la oscuridad: esta parte de la máxima (como mucho, −80 %). */
    const val MIN_CONFIDENCE_FRACTION = 0.2

    /**
     * Oscuridad: sus activas (proyectiles, cono, área y copia) salen más grandes cuanto menos
     * confianza le queda al enemigo: +0,5 % de tamaño por cada 1 % de confianza que le falta (sobre
     * su máxima). Con la confianza en su mínimo ([MIN_CONFIDENCE_FRACTION], 20 %), × 1,4. Ver
     * DuelGame.darkGrowth.
     */
    const val DARK_GROWTH_PER_MISSING_CONFIDENCE = 0.5

    // --- Efectos por ticks (fuego, agua y sangre) ----------------------------------------------

    /**
     * Segundos entre dos ticks de cualquier efecto que dura en el tiempo: la quemadura del fuego,
     * el enfriado del agua y el robo de vida de la sangre. Todos usan el mismo sistema.
     */
    const val DOT_TICK_SECONDS = 0.25

    /**
     * Ticks de un efecto al empezar el combate (12 × 0,25 s = 3 s). Cada acierto anterior del mismo
     * elemento añade un tick más (0,25 s más). La sangre **se acumula** (un golpe nuevo suma lo que
     * le quedaba al anterior); el fuego **estalla**: un golpe sobre alguien que ya arde le quita de
     * golpe lo que quedaba más la quemadura nueva entera (DuelGame.burn). Fuego y sangre reparten el daño de un golpe entre estos ticks (cada tick,
     * 1/12); el agua frena entero al empezar y lo pierde a partes iguales en cada tick.
     */
    const val DOT_BASE_TICKS = 12

    /**
     * Ticks de más (además del normal) que gana el fuego para sus quemaduras siguientes con un acierto
     * que hace **estallar** una quemadura (DuelGame.burn): un estallido suma 2 ticks en vez de 1.
     */
    const val FIRE_BURST_EXTRA_TICKS = 1

    /**
     * Tope del freno del agua (fracción de la velocidad de vuelo y de ataque): los enfriados se
     * suman entre sí (el que queda más el nuevo), pero nunca frenan más que esto (−50 %).
     */
    const val WATER_MAX_SLOW = 0.5

    /**
     * Parte del daño de cada tick de sangre que se cura quien la lanzó, con su primer acierto de
     * sangre. Crece [BLOOD_HEAL_PER_HIT] con cada acierto siguiente (0,1, 0,15, 0,2…) hasta
     * [BLOOD_HEAL_MAX].
     */
    const val BLOOD_HEAL_FRACTION = 0.1

    /** Tope de la curación de la sangre (fracción de cada tick): como mucho, todo lo que quita. */
    const val BLOOD_HEAL_MAX = 1.0

    /** Lo que sube la curación de la sangre (fracción de cada tick) con cada acierto de sangre tras el primero. */
    const val BLOOD_HEAL_PER_HIT = 0.05

    /**
     * Distancia (unidades de arena) desde la que cae un meteorito hasta su punto, en diagonal
     * desde arriba a la izquierda: decide dónde está mientras cae (se dibuja y se puede romper ahí).
     */
    const val METEOR_FALL_DISTANCE = 420.0

    /**
     * Retroceso del aire: al disparar un proyectil de aire, el pájaro que lo lanza sale despedido
     * en sentido contrario al disparo esta distancia (unidades de arena). En el duelo el aire ya
     * no empuja al rival.
     */
    const val AIR_RECOIL_DISTANCE = 100.0

    /** Segundos que tarda en recorrer el retroceso del aire (a velocidad constante). */
    const val AIR_RECOIL_SECONDS = 0.25

    /** Segundos que dura el parpadeo al recibir un golpe. */
    const val HURT_FLASH = 0.25

    // --- Choques entre pájaros enemigos ---------------------------------------------------------

    /** Segundos que se quedan quietos los dos al chocar, antes de salir rebotados. */
    const val BUMP_STOP_SECONDS = 0.18

    /** Segundos tras un choque en los que no vuelven a chocar (para que no se queden pegados). */
    const val BUMP_COOLDOWN_SECONDS = 0.8

    // --- Hueco manual (activas de niveles 4, 5 y 6: se lanza al tocar la pantalla) -------------------------


    /** El rival lanza su manual cuando la tiene lista más un retraso al azar de hasta estos segundos. */
    const val OPPONENT_MANUAL_MAX_DELAY = 1.0

    // --- Halos (pasivas de nivel 2) y áreas (activas de nivel 5) sin lógica propia ------------------------------

    /** Radio del golpe en área (activas de nivel 5), en fracción del lado del pájaro. */
    const val AREA_RADIUS_FRACTION = 0.6

    /** Segundos desde que se toca hasta que cae el golpe en área (se ve el aro donde caerá). */
    const val AREA_DELAY_SECONDS = 0.4

    /** Daño del golpe en área, en golpes (con el efecto de su elemento). */
    const val AREA_DAMAGE_FACTOR = 1.5

    /**
     * Réplica de la Torre de fuego y la Tormenta eléctrica: segundos desde el primer estallido
     * hasta el segundo, que ocupa [AFTERSHOCK_RADIUS_FACTOR] del círculo y hace
     * [AFTERSHOCK_DAMAGE_FACTOR] veces el daño del primero.
     */
    const val AFTERSHOCK_DELAY_SECONDS = 0.6
    const val AFTERSHOCK_RADIUS_FACTOR = 0.5
    const val AFTERSHOCK_DAMAGE_FACTOR = 2.0

    /** Círculo de runas (tierra): segundos que siguen en pie las piedras, sin dejar salir ni entrar. */
    const val RUNE_CIRCLE_SECONDS = 2.0

    /** Círculo de runas: daño de quien choca desde fuera, respecto al de quien queda dentro. */
    const val RUNE_OUTSIDE_DAMAGE = 0.5

    /** Círculo de runas: segundos que vuela rebotado quien choca, aunque se mueva a mano. */
    const val RUNE_BOUNCE_SECONDS = 0.35

    /** Círculo de runas: hasta dónde llega el centro del pájaro atrapado, en fracción del radio (el resto lo ocupa su cuerpo). */
    const val RUNE_INNER_FRACTION = 0.7

    /**
     * Mariposas (aire): lo que dura el remolino y cada cuánto golpea, empezando al aparecer. El daño del golpe en área
     * ([AREA_DAMAGE_FACTOR]) y la prisa que da el aire se reparten entre sus [BUTTERFLY_TICKS] golpes.
     */
    const val BUTTERFLY_SECONDS = 2.0
    const val BUTTERFLY_TICK_SECONDS = 0.5
    const val BUTTERFLY_TICKS = 4

    /** Mariposas: en cada golpe, probabilidad de que el enemigo se vaya hacia el centro del remolino. Si no, sale en una dirección al azar. */
    const val BUTTERFLY_CENTER_CHANCE = 0.3

    /** Anillo de hielo: segundos desde que aparece (primer golpe) hasta el segundo golpe. */
    const val ICE_RING_SECOND_HIT_SECONDS = 2.0

    /**
     * Segundos desde que se toca hasta que cae el primer golpe del área de [element]: las mariposas
     * (aire) aparecen al instante; las demás, a los [AREA_DELAY_SECONDS].
     */
    fun areaDelaySeconds(element: PetElement?): Double =
        if (element == PetElement.air) 0.0 else AREA_DELAY_SECONDS

    /**
     * Segundos entre el primer golpe del área de [element] y el segundo, o null si solo golpea una
     * vez: la réplica del fuego y la electricidad y el segundo golpe del Anillo de hielo (agua).
     */
    fun areaSecondHitSeconds(element: PetElement?): Double? = when (element) {
        PetElement.fire, PetElement.electric -> AFTERSHOCK_DELAY_SECONDS
        PetElement.water -> ICE_RING_SECOND_HIT_SECONDS
        else -> null
    }

    /** Radio (sobre el del área) y daño (sobre el del primer golpe) del segundo golpe del área de [element]. */
    fun areaSecondHitRadius(element: PetElement?): Double =
        if (element == PetElement.fire || element == PetElement.electric) AFTERSHOCK_RADIUS_FACTOR else 1.0

    fun areaSecondHitDamage(element: PetElement?): Double =
        if (element == PetElement.fire || element == PetElement.electric) AFTERSHOCK_DAMAGE_FACTOR else 1.0

    // --- Habilidades especiales (activas de nivel 6; sus tiempos y ritmos van en PetSkillsCatalog) ---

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

    /**
     * Marca de oscuridad: segundos que dura la que dejan las activas de oscuridad y el pájaro oscuro (cada golpe
     * la renueva). La confianza que quita la oscuridad solo falta mientras dura: al acabarse, vuelve.
     */
    const val DARK_MARK_SECONDS = 5.0

    /** Daño del pájaro oscuro (sale de un enemigo marcado al golpearlo con oscuridad), en golpes. */
    const val DARK_BIRD_DAMAGE_FACTOR = 1.0

    /** Segundos de gracia del pájaro oscuro: recién salido, no puede golpear al enemigo del que ha salido. */
    const val DARK_BIRD_GRACE_SECONDS = 1.0

    /** Velocidad del pájaro oscuro (unidades por segundo), siempre la misma. */
    const val DARK_BIRD_SPEED = 420.0

    /** Tamaño del pájaro oscuro (dibujo y alcance del golpe) respecto al de quien lo soltó. */
    const val DARK_BIRD_SIZE = 0.7

    /** Distancia a la que golpea el pájaro oscuro, en fracción del lado del pájaro (× su tamaño). */
    const val DARK_BIRD_HIT_FRACTION = 0.6

    /**
     * Silencio de la oscuridad: cada golpe de oscuridad (también Velo) suma estos
     * segundos a la recarga en curso de todas las habilidades del que lo recibe (automática,
     * manual, halo que se esté recargando y virotes del Toque helado que falten). No es
     * permanente: solo retrasa lo que ya estaba recargándose.
     */
    const val DARK_SILENCE_SECONDS = 0.5

    /** Radio de los halos (pasivas de nivel 2: Velo, Aura sagrada y los demás), en fracción del lado del pájaro. */
    const val AURA_RADIUS_FRACTION = 0.6

    /** Daño de un aura (pasiva de nivel 2) al tocar al rival, en golpes. */
    const val AURA_DAMAGE_FACTOR = 1.0

    /**
     * Medio grosor del anillo de un aura, en fracción del lado del pájaro: algo lo toca si está a
     * menos de esto del anillo (DuelGame.auraRadius) o dentro.
     */
    const val AURA_BAND_FRACTION = 0.15

    /** Antorcha: radio del estallido del aura (en lados del pájaro): quema a los enemigos dentro. */
    const val TORCH_BURST_RADIUS_FRACTION = 1.0

    /** Céfiro: veces su velocidad con la que sale despedido. */
    const val ZEPHYR_LAUNCH_FACTOR = 2.0

    /** Céfiro: desvío máximo (radianes, a cada lado) respecto a la dirección contraria al ataque (~80°). */
    const val ZEPHYR_LAUNCH_SPREAD = 1.4

    /** Círculo polar: segundos que se queda helado (quieto) el proyectil enemigo que toca una placa. */
    const val CHILL_FREEZE_SECONDS = 2.0

    /** Círculo polar y Nevada: segundos que se queda congelado (inmóvil, sin atacar) el enemigo que ya estaba enfriado. */
    const val POLAR_FREEZE_SECONDS = 1.0

    /** Electricidad estática: desvío máximo del rayo devuelto (radianes, a cada lado: 20°). */
    const val STATIC_RAY_SPREAD = 0.349

    /** Aguja de hielo: lo que se mete hacia dentro una esquirla clavada en el borde (en lados del pájaro), para que se vea. */
    /**
     * Cuánto tiene que alejarse una esquirla de la Aguja de hielo (en lados del pájaro, además de
     * dejar de tocarlo) del rival al que golpeó la aguja antes de poder enfriarlo.
     */
    const val SHARD_SEPARATION_FRACTION = 1.0

    const val SHARD_STUCK_INSET_FRACTION = 0.2

    /** Velo: al tocar un ataque, el anillo estalla hasta este múltiplo de su radio y golpea a quien alcance. */
    const val VEIL_BURST_RADIUS_FACTOR = 2.0

    /** Velo: lo que crece el anillo (en lados del pájaro) cada vez que estalla, para cuando vuelva. */
    const val VEIL_GROWTH_PER_CATCH = 0.1

    /** Velo: lo más que puede crecer el anillo en un combate (en lados del pájaro). */
    const val VEIL_MAX_GROWTH = 0.6

    /** Amarre: parte del daño del ataque atrapado que vuelve a quien lo lanzó (el resto lo recibes tú). */
    const val BIND_REFLECT_FRACTION = 0.5

    /** Radio del prisma (a esa distancia devuelve los proyectiles), en fracción del lado del pájaro. */
    const val PRISM_RADIUS_FRACTION = 0.55

    /** Daño de cada rayo entre nodos del relámpago en cadena, en golpes. */
    const val CHAIN_LINE_DAMAGE_FACTOR = 1.0
}
