package com.petbattle.features.combat

import com.petbattle.features.combat.presentation.MAX_DESCRIPTION_WORDS
import com.petbattle.features.combat.presentation.duelSkillInfo
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import kotlin.test.Test
import kotlin.test.assertTrue

class SkillDescriptionsTest {
    /** Lo que hace cada habilidad, en pocas palabras y sin números (los números van en la ficha). */
    @Test
    fun everySkillDescriptionIsShortAndWithoutNumbers() {
        for (skill in PetSkillsCatalog.combatSkills) {
            val text = duelSkillInfo(skill, PetCombatStats(4.8, 6.0, 1.2, 1.4, 90.0)).description
            val words = text.split(Regex("\\s+")).count { it.isNotBlank() }
            assertTrue(words <= MAX_DESCRIPTION_WORDS, "${skill.name}: $words palabras: $text")
            assertTrue(text.none { it.isDigit() }, "${skill.name} lleva números: $text")
        }
    }
}
