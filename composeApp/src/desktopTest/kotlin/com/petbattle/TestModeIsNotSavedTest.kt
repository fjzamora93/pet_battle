package com.petbattle

import com.petbattle.core.persistence.InMemoryKeyValueStore
import com.petbattle.core.time.DayPhase
import com.petbattle.shared_features.pet_status.application.PetController
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * El modo de pruebas no guarda nada: lo que se hace en él se pierde al cerrar el juego, y la
 * partida normal sigue como estaba.
 */
class TestModeIsNotSavedTest {
    private fun controller(store: InMemoryKeyValueStore) = PetController(
        LocalPetRepository(store), { System.currentTimeMillis() }, CoroutineScope(Dispatchers.Unconfined),
        autoTick = false, dayPhaseAt = { DayPhase.morning },
    )

    @Test
    fun whatHappensInTestModeIsLostAndTheNormalGameStaysAsItWas() {
        val store = InMemoryKeyValueStore()
        // Partida normal con una mascota, guardada.
        val normal = controller(store)
        runBlocking { normal.load() }
        normal.setGameMode(GameMode.normal)
        normal.hatch("Kai")
        normal.flush()

        // Se abre el juego en modo de pruebas: se cría otra y se gasta oro, pero no se guarda.
        val test = controller(store)
        runBlocking { test.load() }
        test.setGameMode(GameMode.test)
        test.awardGold(50)
        test.hatch("Luz")
        assertEquals(2, test.gameState.value!!.pets.size)
        test.flush()
        test.dispose()

        // Al volver a abrir, la partida normal sigue como estaba.
        val again = controller(store)
        runBlocking { again.load() }
        val state = again.gameState.value!!
        assertEquals(listOf("Kai"), state.pets.map { it.name })
        assertEquals(GameMode.normal, state.gameMode)
        assertTrue(state.gold < 50)
    }
}
