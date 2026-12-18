package com.petbattle.core.audio

import com.petbattle.resources.Res
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.ByteArrayInputStream
import java.util.concurrent.ConcurrentHashMap
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.SourceDataLine

/**
 * Efectos en escritorio: todos los WAV se cargan al empezar (en segundo plano) y suenan por una
 * sola [SourceDataLine] que un hilo propio va llenando con la mezcla de los que estén sonando.
 * Abrir una línea por efecto en Linux tarda y se entrecorta; así solo hay una, siempre abierta.
 */
class DesktopSoundEffects : SoundEffectPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Se llenan en segundo plano y se leen desde el hilo principal.
    private val samples = ConcurrentHashMap<SoundEffect, ShortArray>()
    private val voices = ArrayList<Voice>()
    private val lock = Object()
    @Volatile private var closed = false
    @Volatile private var line: SourceDataLine? = null

    /** Un efecto sonando: sus muestras y por dónde va. */
    private class Voice(val effect: SoundEffect, val pcm: ShortArray, var position: Int = 0)

    init {
        scope.launch {
            for (effect in SoundEffect.entries) {
                try {
                    samples[effect] = decodeEffect(Res.readBytes(effect.path))
                } catch (e: Exception) {
                    println("No se pudo cargar el efecto ${effect.path}: $e")
                }
            }
            try {
                line = AudioSystem.getSourceDataLine(EFFECT_FORMAT).apply {
                    // Un segundo de búfer: con uno pequeño (p. ej. 2 KB), en Linux con PipeWire la línea
                    // no llega a consumir nada, `write` se bloquea para siempre y los efectos callan.
                    open(EFFECT_FORMAT, EFFECT_FORMAT.frameSize * EFFECT_FORMAT.sampleRate.toInt())
                    start()
                }
                Thread(::mixLoop, "efectos").apply { isDaemon = true; priority = Thread.MAX_PRIORITY }.start()
            } catch (e: Exception) {
                // Equipos sin dispositivo de audio: el juego sigue sin efectos.
                println("No se pudo abrir el audio de los efectos: $e")
            }
        }
    }

    override fun play(effect: SoundEffect) {
        val pcm = samples[effect] ?: return
        synchronized(lock) {
            // Si el mismo efecto acaba de empezar no se repite (dos disparos a la vez suenan como uno),
            // y nunca más de MAX_VOICES a la vez.
            if (voices.any { it.effect == effect && it.position < RETRIGGER_FRAMES }) return
            if (voices.size >= MAX_VOICES) voices.removeAt(0)
            voices += Voice(effect, pcm)
            lock.notify()
        }
    }

    override fun release() {
        closed = true
        synchronized(lock) { lock.notify() }
        line?.run { stop(); flush(); close() }
        line = null
    }

    /** Mezcla los efectos activos por trozos y los envía a la línea; sin ninguno, espera. */
    private fun mixLoop() {
        val mix = IntArray(CHUNK_FRAMES)
        val bytes = ByteArray(CHUNK_FRAMES * 2)
        try {
            while (!closed) {
                synchronized(lock) {
                    while (voices.isEmpty() && !closed) lock.wait()
                    mix.fill(0)
                    val it = voices.iterator()
                    while (it.hasNext()) {
                        val v = it.next()
                        val n = minOf(CHUNK_FRAMES, v.pcm.size - v.position)
                        for (i in 0 until n) mix[i] += v.pcm[v.position + i]
                        v.position += n
                        if (v.position >= v.pcm.size) it.remove()
                    }
                }
                for (i in 0 until CHUNK_FRAMES) {
                    val s = mix[i].coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    bytes[2 * i] = s.toByte()
                    bytes[2 * i + 1] = (s shr 8).toByte()
                }
                val out = line ?: return
                // Solo QUEUE_BYTES en cola: el búfer es grande, pero llenarlo entero retrasaría los
                // efectos nuevos (se mezclan en lo que aún no se ha escrito). Con menos, PipeWire se
                // queda sin datos y se entrecorta.
                while (!closed && out.bufferSize - out.available() > QUEUE_BYTES) Thread.sleep(2)
                out.write(bytes, 0, bytes.size)
            }
        } catch (_: Exception) {
            // La línea se cerró mientras escribía: fin del hilo.
        }
    }

    private companion object {
        // Trozos de ~12 ms: poco retraso entre el ataque y su sonido.
        const val CHUNK_FRAMES = 256
        const val MAX_VOICES = 6
        // ~150 ms de sonido en cola mientras suenan efectos.
        const val QUEUE_BYTES = 6_600
        // ~40 ms
        const val RETRIGGER_FRAMES = 900
    }
}

/** El formato en que se generan los efectos (tools/sounds/generate_sfx.py): 22 050 Hz, mono, 16 bits. */
internal val EFFECT_FORMAT = AudioFormat(22050f, 16, 1, true, false)

/** Lee un WAV y lo pasa a muestras de 16 bits en [EFFECT_FORMAT]. */
internal fun decodeEffect(bytes: ByteArray): ShortArray {
    val pcm = AudioSystem.getAudioInputStream(ByteArrayInputStream(bytes)).use { src ->
        val stream = if (src.format.matches(EFFECT_FORMAT)) src else AudioSystem.getAudioInputStream(EFFECT_FORMAT, src)
        stream.use { it.readBytes() }
    }
    return ShortArray(pcm.size / 2) { i ->
        ((pcm[2 * i].toInt() and 0xFF) or (pcm[2 * i + 1].toInt() shl 8)).toShort()
    }
}
