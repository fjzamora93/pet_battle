package com.petbattle.features.biome.presentation

import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.components.formatDuration
import com.petbattle.design_system.components.gameIcon
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_food.presentation.label
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_skills.presentation.label
import com.petbattle.shared_features.pet_species.presentation.label
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.shared_features.tutorial.domain.TutorialStage
import com.petbattle.shared_features.tutorial.domain.TutorialStep

/** Un aviso del tutorial (TutorialDialog): su título y sus líneas, cada una con su icono. */
data class TutorialMessage(val title: String, val lines: List<Pair<GameIcon, String>>)

/** Los textos del tutorial (TutorialRules) en el bioma: cortos, y solo lo que hace falta para seguir. */
object TutorialTexts {
    /** El aviso que se abre al llegar al paso [step] de [stage] con el pájaro [pet]; null si basta con la franja ([banner]). */
    fun message(stage: TutorialStage, step: TutorialStep, pet: PetEntity?): TutorialMessage? {
        val element = stage.species.element
        val elementName = element.label.lowercase()
        val boss = stage.species.label.lowercase()
        return when (step) {
            TutorialStep.buyEgg -> TutorialMessage(
                when (stage.index) {
                    0 -> "¡Te damos la bienvenida!"
                    1 -> "Tu segundo pájaro"
                    else -> "Tu tercer pájaro"
                },
                listOf(
                    GameIcon.Egg to "Coge un huevo. ¡Es gratis!",
                    element.gameIcon to "Criarás un pájaro de $elementName para vencer al próximo jefe: $boss.",
                ),
            )
            TutorialStep.feed -> TutorialMessage(
                "¡Ha nacido ${pet?.name.orEmpty()}!",
                listOf(
                    GameIcon.Feed to "Lo que come un polluelo decide su especie.",
                    stage.food.icon to "Dale ${stage.food.label.lowercase()}: crecerá a $boss, de $elementName.",
                ),
            )
            TutorialStep.stages -> TutorialMessage(
                "El camino hasta el jefe",
                listOf(GameIcon.Decoy to "Antes del jefe hay un combate contra un señuelo. ¡Supéralo!"),
            )
            TutorialStep.boss -> TutorialMessage(
                "¡A por el jefe!",
                listOf(
                    GameIcon.Combat to if (stage == TutorialRules.stages.last()) "Esta vez pueden luchar varios de tus pájaros." else "Gana el combate con ${pet?.name.orEmpty()}.",
                    GameIcon.Skills to "Un pájaro aprende la habilidad del jefe si es de su mismo elemento.",
                ),
            )
            TutorialStep.equip -> TutorialMessage(
                "¡Has vencido al jefe!",
                listOf(GameIcon.Skills to "${pet?.name.orEmpty()} ha aprendido ${learnedName(stage, pet)}. Abre su libro, tócala y equípala."),
            )
            TutorialStep.waitEgg, TutorialStep.waitGrowth, TutorialStep.wake -> null
        }
    }

    /** El aviso del final. */
    val done = TutorialMessage(
        "¡Tutorial completado!",
        listOf(
            GameIcon.Egg to "Ahora eliges tú: cría los pájaros que quieras.",
            GameIcon.Combat to "Sigue la campaña: cada jefe enseña una habilidad.",
            GameIcon.Confidence to "Cuida sus necesidades: un pájaro bien cuidado lucha mejor.",
        ),
    )

    /**
     * Lo que toca hacer en [step], para la franja de arriba: con su icono. [holdingFood], si ya tiene la
     * comida en la mano; [now], para las cuentas atrás.
     */
    fun banner(stage: TutorialStage, step: TutorialStep, pet: PetEntity?, holdingFood: Boolean, now: Long): Pair<GameIcon, String> {
        val name = pet?.name.orEmpty()
        val food = stage.food.label.lowercase()
        return when (step) {
            TutorialStep.buyEgg -> GameIcon.Egg to "Coge el huevo gratis"
            TutorialStep.waitEgg -> GameIcon.Hourglass to "El huevo se abre en ${formatDuration((pet?.hatchesAt ?: now) - now)}"
            TutorialStep.feed -> stage.food.icon to if (holdingFood) "Toca el suelo para dejar la comida" else "Dale $food a $name"
            TutorialStep.waitGrowth -> GameIcon.Hourglass to "$name crece en ${formatDuration(pet?.let { GrowthRules.remainingMs(it, now) } ?: 0)}"
            TutorialStep.wake -> GameIcon.Wake to "Despierta a $name"
            TutorialStep.stages -> GameIcon.Combat to "Supera el siguiente combate de la campaña"
            TutorialStep.boss -> GameIcon.Combat to "Vence al jefe con $name"
            TutorialStep.equip -> GameIcon.Skills to "Equipa ${learnedName(stage, pet)}"
        }
    }

    private fun learnedName(stage: TutorialStage, pet: PetEntity?) = pet?.let { TutorialRules.learned(it, stage) }?.name.orEmpty()
}
