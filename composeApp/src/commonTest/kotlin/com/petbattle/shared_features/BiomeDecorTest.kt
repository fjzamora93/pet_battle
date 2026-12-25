package com.petbattle.shared_features

import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.domain.BiomeDecor
import com.petbattle.shared_features.biomes.domain.Forage
import com.petbattle.shared_features.biomes.domain.Grove
import com.petbattle.shared_features.biomes.domain.WaterFeature
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.data.LocalPetRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Los elementos de cada bioma (arboleda, agua y forraje): los de serie, los elegidos y cómo se guardan. */
class BiomeDecorTest {
    @Test
    fun eachBiomeKeepsItsOwnDecorAndTheRestTheDefaultOne() {
        val chosen = BiomeDecor(Grove.pine, WaterFeature.stream, null)
        val state = GameStateEntity.newGame.copy(biomeDecor = mapOf(Biome.coast to chosen))
        assertEquals(chosen, state.decorOf(Biome.coast))
        for (biome in Biome.entries - Biome.coast) assertEquals(BiomeDecor.defaultFor(biome), state.decorOf(biome))
        // Quitarlo todo también es una elección: no vuelve lo de serie.
        assertEquals(BiomeDecor(), state.copy(biomeDecor = mapOf(Biome.urban to BiomeDecor())).decorOf(Biome.urban))
    }

    @Test
    fun theDecorIsSavedAndOldSavesGetTheDefaultOne() {
        val state = GameStateEntity.newGame.copy(biomeDecor = mapOf(Biome.wetland to BiomeDecor(null, WaterFeature.pond, Forage.clover)))
        assertEquals(state.biomeDecor, assertNotNull(LocalPetRepository.decode(LocalPetRepository.encode(state))).biomeDecor)
        val old = assertNotNull(LocalPetRepository.decode(LocalPetRepository.encode(GameStateEntity.newGame).replace(Regex("\"biomeDecor\":\\{[^}]*},?"), "")))
        assertEquals(BiomeDecor.defaultFor(Biome.highlands), old.decorOf(Biome.highlands))
    }

    @Test
    fun theMeadowOfTheTutorialHasNoWaterToBatheIn() {
        // Ahí se enseña a bañar con un charco.
        assertNull(BiomeDecor.defaultFor(Biome.grassland).water)
    }
}
