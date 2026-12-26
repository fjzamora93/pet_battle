package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.entities.PetProgressionEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.learnedFor
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity

/**
 * Las partidas de cuando las activas 1, 2, 3 y 5 tenían el árbol común pasan al suyo (SkillUpgrades.hasShotTree y
 * hasAreaTree), sin perder nada:
 * - lo **asignado** que sigue en el árbol se queda, lo que ha cambiado por otra cosa pasa a ella ([renamed]) y lo demás
 *   devuelve su punto;
 * - se saben **tantas** mejoras como antes: las que siguen y, por las que ya no están, otras del árbol nuevo, en orden;
 * - la que se estuviera entrenando pasa a otra del árbol nuevo, con el tiempo que le quedaba.
 *
 * Una partida ya puesta al día no cambia.
 */
object UpgradeMigration {
    fun migrate(pet: PetEntity): PetEntity {
        val progression = migrate(pet.progression)
        val training = pet.training?.let { t ->
            val skill = PetSkillsCatalog.combatSkill(t.skillId)
            if (skill == null || !ownTree(skill) || t.upgrade in SkillUpgrades.optionsFor(skill)) return@let t
            val known = progression.learnedFor(t.mode)[t.skillId].orEmpty()
            nextFor(skill, known, renamed(skill, t.upgrade))?.let { t.copy(upgrade = it) }
        }
        val parents = pet.parents.map { it.copy(progression = migrate(it.progression)) }
        return pet.copy(progression = progression, training = training, parents = parents)
    }

    fun migrate(p: PetProgressionEntity): PetProgressionEntity {
        var next = p
        for (id in p.upgrades.keys + p.learnedUpgrades.keys) {
            val skill = outdated(id, p.upgrades, p.learnedUpgrades) ?: continue
            val assigned = p.upgrades[id].orEmpty()
            val kept = SkillUpgrades.assignable(skill, assigned.map { renamed(skill, it) })
            next = next.copy(
                upgrades = next.upgrades.with(id, kept),
                skillPoints = next.skillPoints + (assigned.size - kept.size) * SkillUpgrades.UPGRADE_COST,
                learnedUpgrades = next.learnedUpgrades.with(id, learned(skill, p.learnedUpgrades[id].orEmpty() + assigned)),
            )
        }
        for (id in p.testUpgrades.keys + p.testLearnedUpgrades.keys) {
            val skill = outdated(id, p.testUpgrades, p.testLearnedUpgrades) ?: continue
            next = next.copy(
                testUpgrades = next.testUpgrades.with(id, SkillUpgrades.assignable(skill, p.testUpgrades[id].orEmpty().map { renamed(skill, it) })),
                testLearnedUpgrades = next.testLearnedUpgrades.with(id, learned(skill, p.testLearnedUpgrades[id].orEmpty())),
            )
        }
        return next
    }

    /** La habilidad [id] si es una activa 1, 2, 3 o 5 con alguna mejora que ya no está en su árbol; si no, null. */
    private fun outdated(id: String, vararg maps: Map<String, List<SkillUpgrade>>): PetSkillEntity? {
        val skill = PetSkillsCatalog.combatSkill(id)?.takeIf(::ownTree) ?: return null
        val options = SkillUpgrades.optionsFor(skill)
        return skill.takeIf { maps.any { map -> map[id].orEmpty().any { it !in options } } }
    }

    /** Si [skill] tiene un árbol propio, distinto del común. */
    private fun ownTree(skill: PetSkillEntity) = SkillUpgrades.hasShotTree(skill) || SkillUpgrades.hasAreaTree(skill)

    /**
     * En qué se ha convertido [upgrade] en el árbol nuevo de [skill]. Proyectiles: Área de efecto, en Estallido. Áreas:
     * Daño I, en Marcar, y Potencia I, en Réplica (en la de tierra, Gran círculo y, la II, Petrificación).
     */
    private fun renamed(skill: PetSkillEntity, upgrade: SkillUpgrade): SkillUpgrade {
        if (SkillUpgrades.hasShotTree(skill)) return if (upgrade == SkillUpgrade.areaOfEffect) SkillUpgrade.burst else upgrade
        val runes = skill.element == PetElement.earth
        return when (upgrade) {
            SkillUpgrade.damage -> SkillUpgrade.mark
            SkillUpgrade.effect, SkillUpgrade.replica -> if (runes) SkillUpgrade.bigCircle else SkillUpgrade.replica
            SkillUpgrade.effect2 -> if (runes) SkillUpgrade.petrification else upgrade
            else -> upgrade
        }
    }

    /** Tantas mejoras del árbol de [skill] como había en [old] (o las que quepan): primero las que siguen, con lo que las sostiene. */
    private fun learned(skill: PetSkillEntity, old: List<SkillUpgrade>): List<SkillUpgrade> {
        val wanted = old.distinct().map { renamed(skill, it) }
        val known = mutableListOf<SkillUpgrade>()
        repeat(wanted.size) { known += nextFor(skill, known, *wanted.toTypedArray()) ?: return known }
        return known
    }

    /** La siguiente que se puede aprender con [known] sabidas: mejor una de [preferred]; si no, la primera del árbol. */
    private fun nextFor(skill: PetSkillEntity, known: List<SkillUpgrade>, vararg preferred: SkillUpgrade): SkillUpgrade? {
        val open = SkillUpgrades.optionsFor(skill).filter { SkillUpgrades.canUnlock(skill, known, it) }
        return open.firstOrNull { it in preferred } ?: open.firstOrNull()
    }

    private fun Map<String, List<SkillUpgrade>>.with(id: String, upgrades: List<SkillUpgrade>) =
        if (upgrades.isEmpty()) this - id else this + (id to upgrades)
}
