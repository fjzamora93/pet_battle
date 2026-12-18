package com.petbattle

import com.petbattle.core.audio.MusicTrack
import com.petbattle.core.audio.SoundEffect
import com.petbattle.core.audio.decodeEffect
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import kotlin.test.assertEquals
import com.petbattle.core.audio.decodeToPcm
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Todas las pistas y efectos existen y el reproductor de escritorio los sabe decodificar. */
class MusicTracksTest {
    private val res = File("src/commonMain/composeResources")

    @Test fun everyTrackDecodesOnDesktop() {
        for (track in MusicTrack.entries) {
            val file = File(res, track.path)
            assertTrue(file.exists(), "Falta ${track.path}")
            val pcm = decodeToPcm(file.readBytes())
            assertTrue(pcm.frameLength > 44_100, "${track.path} dura menos de un segundo")
        }
    }

    @Test fun everyEffectDecodesOnDesktop() {
        for (effect in SoundEffect.entries) {
            val file = File(res, effect.path)
            assertTrue(file.exists(), "Falta ${effect.path}")
            val samples = decodeEffect(file.readBytes())
            assertTrue(samples.size in 2_000..22_050, "${effect.path} debería durar menos de un segundo")
        }
    }

    @Test fun everySkillThatIsLaunchedHasItsOwnSound() {
        // Las que se lanzan: las básicas y las activas de la cuadrícula (las pasivas no suenan).
        val launched = (PetSkillsCatalog.byElement.values.flatten() + PetSkillsCatalog.combatSkills)
            .filterNot { PetSkillsCatalog.isPassive(it) }.map { it.id }.toSet()
        assertEquals(launched, SoundEffect.entries.map { it.id }.toSet())
    }
}
