package com.petbattle.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

/**
 * Efectos en Android con [SoundPool], que los carga todos al empezar desde los assets del APK
 * (los WAV no se comprimen al empaquetar, así que se pueden abrir con openFd).
 */
class AndroidSoundEffects(context: Context) : SoundEffectPlayer {
    private val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    // Id de cada efecto en el pool; los que no se pudieron cargar no están.
    private val ids: Map<SoundEffect, Int> = SoundEffect.entries.mapNotNull { effect ->
        try {
            context.assets.openFd("$ASSETS_ROOT/${effect.path}").use { fd -> effect to pool.load(fd, 1) }
        } catch (e: Exception) {
            println("No se pudo cargar el efecto ${effect.path}: $e")
            null
        }
    }.toMap()

    // Cuándo empezó cada efecto por última vez: dos disparos a la vez suenan como uno.
    private val lastPlayed = HashMap<SoundEffect, Long>()

    override fun play(effect: SoundEffect) {
        val id = ids[effect] ?: return
        val now = System.nanoTime()
        if (now - (lastPlayed[effect] ?: 0L) < RETRIGGER_NANOS) return
        lastPlayed[effect] = now
        pool.play(id, 1f, 1f, 1, 0, 1f)
    }

    override fun release() = pool.release()

    private companion object {
        // Carpeta de assets donde acaban los recursos del paquete com.petbattle.resources.
        const val ASSETS_ROOT = "composeResources/com.petbattle.resources"
        const val RETRIGGER_NANOS = 40_000_000L
    }
}
