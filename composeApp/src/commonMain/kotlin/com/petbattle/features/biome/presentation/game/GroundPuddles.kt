package com.petbattle.features.biome.presentation.game

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import com.petbattle.core.time.systemNowMillis
import com.petbattle.shared_features.pet_status.domain.GameRules
import kotlinx.coroutines.delay

/**
 * Los charcos del bioma (no se guardan en la partida, como la comida del suelo). Se dejan con el
 * agua en la mano ([drop]); cada uno se seca a los GameRules.PUDDLE_DRY_MS de dejarlo o de su
 * último uso ([used]). Como mucho hay GameRules.MAX_PUDDLES: uno más seca el más antiguo.
 */
@Stable
class GroundPuddles {
    val items = mutableStateListOf<GroundPuddle>()
    private var nextId = 1L

    fun drop(x: Double, depth: Double, now: Long = systemNowMillis()) {
        while (items.count { !it.natural } >= GameRules.MAX_PUDDLES) items.remove(items.first { !it.natural })
        items += GroundPuddle(nextId++, x, depth, createdAt = now, dryAt = now + GameRules.PUDDLE_DRY_MS)
    }

    /**
     * Se ha tocado el agua natural del bioma: durante lo que dura un charco, a bañarse allí la que quiera. Si ya
     * hay un sitio así, solo se alarga (puede haber una bañándose).
     */
    fun callToWater(x: Double, depth: Double, now: Long = systemNowMillis()) {
        val i = items.indexOfFirst { it.natural }
        if (i >= 0) used(items[i].id, now)
        else items += GroundPuddle(nextId++, x, depth, createdAt = now, dryAt = now + GameRules.PUDDLE_DRY_MS, natural = true)
    }

    /** Alguna empieza o termina de bañarse en el charco [id]: vuelve a contar su secado. */
    fun used(id: Long, now: Long = systemNowMillis()) {
        val i = items.indexOfFirst { it.id == id }
        if (i >= 0) items[i] = items[i].copy(dryAt = now + GameRules.PUDDLE_DRY_MS)
    }
}

/** [GroundPuddles] de la pantalla: se vacían al cambiar [scope] (el bioma) y se secan solos. */
@Composable
fun rememberGroundPuddles(scope: Any?): GroundPuddles {
    val puddles = remember(scope) { GroundPuddles() }
    for (item in puddles.items) {
        key(item.id) {
            LaunchedEffect(item.id, item.dryAt) {
                delay((item.dryAt - systemNowMillis()).coerceAtLeast(0))
                puddles.items.removeAll { it.id == item.id }
            }
        }
    }
    return puddles
}
