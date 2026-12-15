package com.petbattle.features.combat.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.petbattle.features.combat.domain.DuelBalance
import com.petbattle.shared_features.pet_combat.domain.PetCombatStats
import com.petbattle.shared_features.pet_skills.domain.PetElement
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.entities.ChainLightningSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DarkCloneSkill
import com.petbattle.shared_features.pet_skills.domain.entities.DrainAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.FrostTouchSkill
import com.petbattle.shared_features.pet_skills.domain.entities.JudgmentSkill
import com.petbattle.shared_features.pet_skills.domain.entities.MeteorShowerSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.entities.PrismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.PurgatorySkill
import com.petbattle.shared_features.pet_skills.domain.entities.SacredAuraSkill
import com.petbattle.shared_features.pet_skills.domain.entities.StoneSkinSkill
import com.petbattle.shared_features.pet_skills.domain.entities.TornadoSkill
import com.petbattle.shared_features.pet_skills.domain.entities.VampirismSkill
import com.petbattle.shared_features.pet_skills.domain.entities.BindAuraSkill
import kotlin.math.round

/** Color de los valores que dependen de los stats de la mascota (cambian con ellos). */
val VariableValueColor = Color(0xFF7FE0FF)

/**
 * Lo que hace [skill] en el duelo con los números reales de una mascota con estos [stats]: el
 * daño (5 de vida por golpe con el daño al máximo, escalado por su daño de ahora) y la recarga
 * (la de su columna, dividida por su velocidad de ataque) van en [VariableValueColor], porque
 * cambian con los stats; los valores fijos de la habilidad (tiempos, radios, porcentajes) van en
 * el color normal del texto. Ver docs/habilidades.md.
 */
fun duelSkillDetails(skill: PetSkillEntity, stats: PetCombatStats): AnnotatedString {
    val damageRatio = if (stats.maxDamage <= 0.0) 1.0 else (stats.damage / stats.maxDamage).coerceIn(0.0, 1.0)
    val hit = DuelBalance.HIT_DAMAGE * damageRatio
    val speed = if (stats.maxAttacksPerSecond <= 0.0) 0.0 else stats.attacksPerSecond / stats.maxAttacksPerSecond
    val cooldown = if (speed <= 0.0) null else DuelBalance.cooldownFor(skill.range) / speed
    val element = skill.element

    return buildAnnotatedString {
        /** Un valor que depende de los stats: resaltado. */
        fun v(value: Double, unit: String = "") {
            withStyle(SpanStyle(color = VariableValueColor, fontWeight = FontWeight.ExtraBold)) { append(value.fmt() + unit) }
        }

        /** "X de daño" con el efecto del elemento (fuego y sangre reparten el daño en ticks). */
        fun damage(golpes: Double) {
            if (element == PetElement.fire) {
                append("quema ")
                v(hit * golpes)
                append(" de daño en 12 ticks de 0,25 s (3 s); cada acierto de fuego añade un tick más a tus quemaduras; si ya estaba ardiendo, estalla: le quita de golpe lo que le quedaba más toda la quemadura nueva, y suma 2 ticks en vez de 1")
            } else if (element == PetElement.blood) {
                append("le roba ")
                v(hit * golpes)
                append(" de vida en 12 ticks de 0,25 s (3 s) y te curas el 50 % de cada tick (+5 % con cada acierto de sangre siguiente, sin tope); cada acierto de sangre añade un tick más (un robo nuevo suma lo que le quedaba al anterior)")
            } else {
                v(hit * golpes)
                append(" de daño")
            }
        }

        /** Lo que añade el elemento a cada golpe (salvo fuego y sangre, que ya van en el daño). */
        fun elementEffect() {
            when (element) {
                PetElement.water -> append(". Ralentiza su vuelo y su ataque un 30 %, que se le pasa poco a poco en ticks de 0,25 s durante 3 s (+0,25 s por cada acierto de agua anterior). Se acumula: un mojado nuevo suma su freno al que le quedaba (hasta −50 %) y sus ticks a los que faltaban")
                PetElement.air -> append(". No lo empuja: al disparar un proyectil de aire eres tú quien sale despedido hacia atrás (100 unidades). Te da +5 % de velocidad de vuelo y +5 % de velocidad de tus disparos de aire (hasta +200 % cada una)")
                PetElement.electric -> append(". Lo paraliza 0,2 s y te da +8 % de velocidad de ataque (hasta +80 %)")
                PetElement.earth -> append(". Te da +5 % de resistencia (hasta 80 %)")
                PetElement.darkness -> append(". Le quita 5 de confianza (como mucho, −80 % de la suya) y retrasa 0,5 s la recarga de todas sus habilidades")
                PetElement.light -> append(
                    ". Cada acierto te sube la confianza: +5 la primera vez, y cada subida 5 más que la anterior (+10, +15…). " +
                        "Lo que pase de 100 es tu extra de luz: tu siguiente golpe de luz es crítico (con 105, × 1,05); vuelves a 100 y ese golpe te la vuelve a subir. No hay tope",
                )
                else -> Unit
            }
        }

        when (val special = skill.special) {
            is PurgatorySkill -> {
                append("Crea unas llamas que rebotan por la arena a la mitad de tu velocidad y no desaparecen (sin límite). Al tocar al rival le ")
                damage(DuelBalance.PURGATORY_DAMAGE_FACTOR)
                append(", como mucho cada ${special.hitCooldown.fmt()} s.")
            }
            is ChainLightningSkill -> {
                append("Lanza un orbe que rebota ${special.bounces} veces; en cada rebote se enciende la cadena de relámpagos desde ti. El orbe y cada relámpago hacen ")
                v(hit * DuelBalance.CHAIN_BOLT_DAMAGE_FACTOR)
                append(" de daño y lo paralizan ${special.stunSeconds.fmt()} s. Te dan +5 % de velocidad de ataque.")
            }
            is TornadoSkill -> {
                append("Desata un tornado donde apunta durante ${special.seconds.fmt()} s que atrae a su centro al rival que esté a menos de ${special.radiusFraction.fmt()} lados. No hace daño.")
            }
            is FrostTouchSkill -> {
                append("Pasiva: ${special.bolts} virotes giran a tu alrededor; el que toca al rival hace ")
                damage(1.0)
                elementEffect()
                append(". Al lanzarla, los virotes salen disparados hacia donde apunta. Los que faltan vuelven de uno en uno, uno cada ")
                if (speed > 0.0) v(DuelBalance.BOLT_REGROW_SECONDS / speed, " s") else append("—")
                append(".")
            }
            is VampirismSkill -> {
                append("Pasiva: ${special.bolts} virotes de sangre giran a tu alrededor; el que toca al rival hace ")
                damage(1.0)
                elementEffect()
                append(". Mientras siga a menos de ${special.rangeFraction.fmt()} lados de ti (el círculo rojo), el robo no se agota: sus ticks empiezan a gastarse cuando sale. Al lanzarla, los virotes que haya salen disparados, muy rápidos y más grandes, hacia donde apunta; cada uno que acierta agranda el círculo ${DuelBalance.VAMPIRISM_RANGE_PER_HIT.fmt()} lados durante el resto del combate. Los que faltan vuelven de uno en uno, uno cada ")
                if (speed > 0.0) v(DuelBalance.BOLT_REGROW_SECONDS / speed, " s") else append("—")
                append(".")
            }
            is BindAuraSkill -> {
                append("Halo a tu alrededor: cada ataque del rival que te alcanza te hace todo su daño, pero le devuelve el ${(special.reflectFraction * 100).fmt()} % (sin robo de vida). Recibir ataques no lo apaga. Al tocar al rival le hace ")
                v(hit * DuelBalance.AURA_DAMAGE_FACTOR)
                append(" de daño")
                elementEffect()
                append(", y se apaga. Vuelve a los ")
                cooldown?.let { v(it, " s") }
                append(".")
            }
            is MeteorShowerSkill -> {
                append("Durante ${special.seconds.fmt()} s cae un meteorito al azar cada ")
                if (speed > 0.0) v(special.everySeconds / speed, " s") else append("—")
                append("; cada uno hace ")
                damage(DuelBalance.METEOR_DAMAGE_FACTOR)
                elementEffect()
                append(".")
            }
            StoneSkinSkill -> {
                append("Mientras la piel está entera no recibes ningún daño; el primer golpe del rival no te hace nada, pero la rompe. Vuelve a los ")
                cooldown?.let { v(it, " s") }
                append(".")
                return@buildAnnotatedString
            }
            is DrainAuraSkill -> {
                append("Halo a tu alrededor: al tocarlo, el rival recibe ")
                v(hit * DuelBalance.AURA_DAMAGE_FACTOR)
                append(" de daño, te roba ${special.confidenceSteal.fmt()} de confianza y retrasa 0,5 s la recarga de todas sus habilidades.")
            }
            SacredAuraSkill -> {
                append("Halo a tu alrededor. Con cada ataque enemigo que le llega tira con tu extra de luz (lo que tu confianza pasa de 100: con 110, un 10 %): si sale, lo para, te cura el daño que te habría hecho, gasta el extra (vuelves a 100) y se apaga hasta su recarga; si no, el ataque sigue. Al tocar al rival no hace nada.")
            }
            JudgmentSkill -> {
                append("Golpe en área donde apunta: a los 0,4 s hace ")
                damage(DuelBalance.AREA_DAMAGE_FACTOR)
                append(" en un círculo de 0,6 lados y quita los ataques enemigos que haya dentro.")
            }
            is DarkCloneSkill -> {
                append("Crea una copia negra que rebota hasta tocar al rival (sin límite de copias): le hace ")
                v(hit * DuelBalance.CLONE_DAMAGE_FACTOR)
                append(" de daño, le roba ${special.confidenceSteal.fmt()} de confianza y retrasa 0,5 s la recarga de todas sus habilidades.")
            }
            is PrismSkill -> {
                append("Levanta un prisma durante ${special.seconds.fmt()} s que devuelve hasta ${special.reflections} proyectiles del rival (no los de las especiales).")
            }
            else -> when (skill.range) {
                SkillRange.touch -> {
                    // Pasiva al chocar: un golpe de su elemento, como un acierto.
                    append("Pasiva: al chocar con el rival le das un golpe: ")
                    damage(1.0)
                    elementEffect()
                    append(". Cuenta como un acierto de su elemento.")
                    return@buildAnnotatedString
                }
                SkillRange.defensive -> {
                    append("Halo a tu alrededor: al tocarlo el rival, ")
                    damage(DuelBalance.AURA_DAMAGE_FACTOR)
                    elementEffect()
                    append(". Después se apaga ")
                    cooldown?.let { v(it, " s") }
                    append(".")
                    return@buildAnnotatedString
                }
                SkillRange.cone -> {
                    append("Se para ${DuelBalance.CONE_SECONDS.fmt()} s y lanza un cono hacia donde apunta, de ${DuelBalance.CONE_LENGTH_FRACTION.fmt()} lados de largo: si el rival está dentro, ")
                    damage(DuelBalance.CONE_DAMAGE_FACTOR)
                    elementEffect()
                    append(" (una vez por cono; no depende de la confianza).")
                }
                SkillRange.area -> {
                    append("Golpe en área donde apunta: a los 0,4 s hace ")
                    damage(DuelBalance.AREA_DAMAGE_FACTOR)
                    append(" en un círculo de 0,6 lados")
                    elementEffect()
                    append(".")
                }
                else -> {
                    append(
                        when (skill.range) {
                            SkillRange.short -> "Disparo de corto alcance (se apaga a 3 lados): "
                            SkillRange.long -> "Disparo de largo alcance (llega al borde): "
                            else -> "Disparo: "
                        },
                    )
                    damage(1.0)
                    elementEffect()
                    append(".")
                    if (element == PetElement.light) append(" Con cada ataque enemigo con el que choca tira con tu extra de luz (con 105 de confianza, un 5 %): si sale, lo absorbe y vuelves a 100: tu proyectil suma la mitad de su daño a su golpe y se hace un 50 % más grande (más fácil acertar y absorber). Nunca se rompe a sí mismo.")
                }
            }
        }
        // El Vampirismo no tiene recarga: se lanza cuando hay virotes girando.
        if (skill.special is VampirismSkill) {
            append("\nSin recarga: se lanzan los virotes que haya (uno o los dos).")
            return@buildAnnotatedString
        }
        append("\nRecarga: ")
        if (cooldown != null) v(cooldown, " s") else append("—")
        append(".")
    }
}

/** Con un decimal (sin él si es entero) y coma decimal. */
private fun Double.fmt(): String {
    val r = round(this * 10) / 10
    return if (r == r.toLong().toDouble()) r.toLong().toString() else r.toString().replace('.', ',')
}
