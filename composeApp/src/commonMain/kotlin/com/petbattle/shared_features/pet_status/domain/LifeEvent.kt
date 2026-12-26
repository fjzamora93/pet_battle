package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_status.domain.entities.DailyTaskKind
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_species.domain.PetSpecies

import com.petbattle.shared_features.pet_status.domain.entities.WishKind

/** Algo que ha pasado en la vida de las mascotas y conviene contar al jugador. */
sealed interface LifeEvent {
    /** Una pareja ha puesto un huevo. */
    data class EggLaid(val parents: Pair<String, String>, val eggName: String) : LifeEvent

    /** Un huevo ha eclosionado. */
    data class Hatched(val name: String) : LifeEvent

    /** El polluelo [name] ([petId]) ha crecido a la especie adulta [species] (GrowthRules). */
    data class Grew(val petId: String, val name: String, val species: PetSpecies) : LifeEvent

    /**
     * La cría [name] ([petId]) ha crecido a [species] con [tier] estrellas y la herencia de sus padres [parents], que se
     * han ido para siempre (InheritanceRules): nivel [level], [skills] habilidades aprendidas y [upgrades] mejoras.
     */
    data class LeftTheNest(
        val petId: String, val name: String, val species: PetSpecies, val parents: List<String>,
        val tier: Int, val level: Int, val skills: Int, val upgrades: Int,
    ) : LifeEvent

    /** [name] ([petId]) ha terminado de entrenar la mejora [upgrade] de la habilidad [skillId] (TrainingRules). */
    data class TrainingDone(val petId: String, val name: String, val skillId: String, val upgrade: SkillUpgrade) : LifeEvent

    /**
     * Se ha cumplido la petición de necesidad [need] de [name] ([petId]); [craved]: comió su antojo.
     * Se celebra con una animación de alegría (CareRules).
     */
    data class NeedFulfilled(val petId: String, val name: String, val need: NeedRequest, val craved: Boolean = false) : LifeEvent

    /** Se ha cumplido el deseo [kind] de [name] ([petId]), que da [gold] de oro (CareRules). */
    data class WishFulfilled(val petId: String, val name: String, val kind: WishKind, val gold: Int) : LifeEvent

    /** [name] ([petId]) se ha despertado sola de una siesta completa: está descansada (+vínculo). */
    data class Rested(val petId: String, val name: String) : LifeEvent

    /** [name] ([petId]) se ha quedado sin energía (GameRules.isExhausted): se sugiere una barra de energía. */
    data class Exhausted(val petId: String, val name: String) : LifeEvent

    /** Se ha completado la tarea [kind] de la rutina diaria. */
    data class DailyTaskDone(val kind: DailyTaskKind) : LifeEvent

    /** Las tres tareas del día hechas: hay un cofre por abrir (racha de [streak] días). */
    data class DailyChestReady(val streak: Int) : LifeEvent

    /** El vínculo de [name] ([petId]) ha pasado a [hearts] corazones ([gained]: ha subido; si no, ha bajado). */
    data class HeartsChanged(val petId: String, val name: String, val hearts: Int, val gained: Boolean) : LifeEvent
}
