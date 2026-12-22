package com.petbattle.design_system.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.petbattle.core.time.systemNowMillis
import kotlinx.coroutines.delay

/**
 * La hora de ahora (ms epoch), que se vuelve a leer cada [intervalMs]: para las cuentas atrás de las
 * esperas (huevos, crecimiento y entrenamientos), que tienen que avanzar aunque la partida no cambie.
 */
@Composable
fun rememberNowMillis(intervalMs: Long = 1_000L): Long {
    var now by remember { mutableLongStateOf(systemNowMillis()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            delay(intervalMs)
            now = systemNowMillis()
        }
    }
    return now
}

/** Lo que falta de una espera, legible: "2 h 05 min", "12 min 30 s", "45 s". */
fun formatDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0) + 999) / 1_000
    val h = totalSeconds / 3_600
    val m = (totalSeconds % 3_600) / 60
    val s = totalSeconds % 60
    return when {
        // Las duraciones redondas (precios de espera, "Se incuban 30 min") no arrastran ceros.
        h > 0 && m == 0L -> "$h h"
        h > 0 -> "$h h ${m.toString().padStart(2, '0')} min"
        m > 0 && s == 0L -> "$m min"
        m > 0 -> "$m min ${s.toString().padStart(2, '0')} s"
        else -> "$s s"
    }
}
