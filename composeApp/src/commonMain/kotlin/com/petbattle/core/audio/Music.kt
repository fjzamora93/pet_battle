package com.petbattle.core.audio

import com.petbattle.core.persistence.KeyValueStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Pistas de música del juego; [path] es la ruta dentro de composeResources. */
enum class MusicTrack(val path: String) {
    /** Pantalla principal (la mascota en su bioma). */
    MainTheme("files/sounds/main_theme.ogg"),

    /** Modo defensa: cada partida suena una de las tres al azar ([randomBattle]). */
    Battle1("files/sounds/battle_1.ogg"),
    Battle2("files/sounds/battle_2.ogg"),
    Battle3("files/sounds/battle_3.ogg");

    companion object {
        private val battleTracks = listOf(Battle1, Battle2, Battle3)

        fun randomBattle(): MusicTrack = battleTracks.random()
    }
}

/**
 * Reproductor de música de cada plataforma. Las pistas siempre suenan en bucle.
 * Todas las llamadas llegan desde el hilo principal.
 */
interface MusicPlayer {
    /** Pone [track] en marcha; si ya era la pista actual, la reanuda donde se quedó. */
    fun play(track: MusicTrack)

    /** Detiene la música conservando la posición. */
    fun pause()

    /** Libera los recursos de audio (al cerrar la app). */
    fun release()
}

/**
 * Efecto de sonido corto de una habilidad de combate: suena al lanzarla. [id] es el de la
 * habilidad (PetSkillEntity.id) y su fichero, `files/sounds/sfx/<id>.wav`. Los genera
 * tools/sounds/generate_sfx.py, uno por cada habilidad que se lanza (las pasivas no suenan).
 */
data class SoundEffect(val id: String) {
    val path: String get() = "files/sounds/sfx/$id.wav"

    companion object {
        /** Todos los que hay (los reproductores los cargan al empezar); un test comprueba que cuadran con el catálogo. */
        val entries: List<SoundEffect> = listOf(
            "fire_burn", "fire_cone", "fire_fireball", "fire_heat_laser", "fire_purgatory", "fire_tower",
            "water_cone", "water_frost_touch", "water_glaciation", "water_ice_needle", "water_shot", "water_slow",
            "air_blizzard", "air_chain_lightning", "air_cone", "air_cyclone", "air_gale", "air_gust", "air_megaspark", "air_tornado",
            "electric_bolt", "electric_cone", "electric_spark", "electric_storm",
            "earth_bugs", "earth_cone", "earth_meteor_shower", "earth_rock", "earth_sand", "earth_stone",
            "light_cone", "light_flash", "light_glare", "light_judgment", "light_prism", "light_spear",
            "darkness_clone", "darkness_cone", "darkness_nightmare", "darkness_orb", "darkness_shade", "darkness_shadows",
            "blood_charm", "blood_cone", "blood_fang", "blood_hemorrhage", "blood_leech", "blood_vampirism",
        ).map(::SoundEffect)

        private val byId = entries.associateBy { it.id }

        /** El efecto de la habilidad [id], o null si no tiene. */
        fun of(id: String): SoundEffect? = byId[id]
    }
}

/**
 * Reproductor de efectos de cada plataforma: cada [play] suena una vez, encima de la música y de
 * otros efectos. Todas las llamadas llegan desde el hilo principal.
 */
interface SoundEffectPlayer {
    fun play(effect: SoundEffect)

    /** Libera los recursos de audio (al cerrar la app). */
    fun release()
}

/** Efectos mudos, para tests o plataformas sin audio. */
object SilentSoundEffects : SoundEffectPlayer {
    override fun play(effect: SoundEffect) = Unit
    override fun release() = Unit
}

/** Reproductor mudo, para tests o plataformas sin audio. */
object SilentMusicPlayer : MusicPlayer {
    override fun play(track: MusicTrack) = Unit
    override fun pause() = Unit
    override fun release() = Unit
}

/**
 * Decide qué suena y cuándo: la pista de la pantalla actual y los efectos ([playEffect]), solo
 * si el sonido está activado (opción guardada en [store]) y la app está en primer plano.
 */
class MusicController(
    private val player: MusicPlayer,
    private val store: KeyValueStore,
    private val scope: CoroutineScope,
    private val effects: SoundEffectPlayer = SilentSoundEffects,
) {
    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private var track: MusicTrack? = null
    private var inForeground = true
    // Hasta leer la opción guardada no suena nada (podría estar desactivada).
    private var loaded = false

    suspend fun load() {
        _soundEnabled.value = store.getString(KEY_SOUND) != "false"
        loaded = true
        apply()
    }

    /** Cambia la pista según la pantalla visible. */
    fun setTrack(track: MusicTrack) {
        this.track = track
        apply()
    }

    fun setSoundEnabled(enabled: Boolean) {
        _soundEnabled.value = enabled
        apply()
        scope.launch { store.setString(KEY_SOUND, enabled.toString()) }
    }

    /** La app pasa a segundo plano (true) o vuelve (false). */
    fun setInBackground(background: Boolean) {
        inForeground = !background
        apply()
    }

    /** Suena [effect] una vez (si el sonido está activado y la app en primer plano). */
    fun playEffect(effect: SoundEffect) {
        if (loaded && inForeground && _soundEnabled.value) effects.play(effect)
    }

    fun release() {
        player.release()
        effects.release()
    }

    private fun apply() {
        val current = track
        if (loaded && inForeground && _soundEnabled.value && current != null) player.play(current) else player.pause()
    }

    private companion object {
        const val KEY_SOUND = "sound_enabled"
    }
}
