package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.secondaryElements
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import com.petbattle.shared_features.pet_skills.domain.withUpgrades
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import kotlin.math.max
import kotlin.random.Random

/** Motivo por el que no se puede usar un nombre. La UI asigna un mensaje a cada caso. */
enum class PetNameError { empty, tooLong, taken }

/**
 * Reglas puras sobre toda la partida.
 * - El jugador elige bioma, nunca especie. Una mascota nueva es siempre un polluelo del bioma
 *   actual (hay que ponerle nombre); varias mascotas pueden convivir en el mismo bioma.
 * - Economía: el oro se gana en los duelos ([duelGold]). Un huevo cuesta [EGG_PRICE]
 *   (el primero es gratis) y desbloquear un bioma [BIOME_PRICE] (la pradera viene gratis).
 * - Solo se puede ir a biomas comprados; cada uno muestra las mascotas que viven allí.
 * - El tiempo es absoluto y común: todas las mascotas viven en tiempo real (sus necesidades
 *   avanzan igual estén seleccionadas o no, y en cualquier bioma).
 */
object GameRules {
    const val MAX_NAME_LENGTH = 20
    const val EGG_PRICE = 10
    const val BIOME_PRICE = 20

    /** Oro de cada duelo (combate 1 contra 1), sea de prueba o no: al ganarlo y al perderlo. */
    const val DUEL_WIN_GOLD = 10
    const val DUEL_LOSS_GOLD = 5

    /**
     * El oro que da un duelo según se haya ganado ([won]) o perdido; un 50 % más si todo el equipo
     * entró bien cuidado ([wellCaredTeam], ver PetCare.duelGold).
     */
    fun duelGold(won: Boolean, wellCaredTeam: Boolean = false) =
        PetCare.duelGold(if (won) DUEL_WIN_GOLD else DUEL_LOSS_GOLD, wellCaredTeam)

    /**
     * Si todo el equipo [team] (ids) está bien cuidado (PetCare.isWellCared) y da el oro de más.
     * Solo en la partida normal: en el modo de pruebas las necesidades están siempre al máximo.
     */
    fun wellCaredTeam(gameState: GameStateEntity, team: List<String>): Boolean =
        gameState.gameMode == GameMode.normal && team.isNotEmpty() &&
            team.all { id -> gameState.byId(id)?.let { PetCare.isWellCared(it.needs) } == true }

    /** Lo que dura la comida dejada en el suelo si nadie se la come. */
    const val GROUND_FOOD_LIFETIME_MS = 10_000L

    /** Lo que cuesta el próximo huevo (0 si aún no se ha usado el gratis). */
    fun eggPrice(gameState: GameStateEntity) = if (gameState.freeEggUsed) EGG_PRICE else 0

    /** Oro que falta para el próximo huevo (0 si alcanza). */
    fun goldMissingForEgg(gameState: GameStateEntity) = (eggPrice(gameState) - gameState.gold).coerceAtLeast(0)

    /** Se puede comprar si aún no es tuyo y alcanza el oro. */
    fun canBuyBiome(gameState: GameStateEntity, biome: Biome) =
        !gameState.isUnlocked(biome) && gameState.gold >= BIOME_PRICE

    /** Compra [biome] (sin viajar a él). No hace nada si ya está comprado o no alcanza el oro. */
    fun buyBiome(gameState: GameStateEntity, biome: Biome): GameStateEntity =
        if (!canBuyBiome(gameState, biome)) gameState
        else gameState.copy(gold = gameState.gold - BIOME_PRICE, unlockedBiomes = gameState.unlockedBiomes + biome)

    fun awardGold(gameState: GameStateEntity, amount: Int) =
        if (amount <= 0) gameState else gameState.copy(gold = gameState.gold + amount)

    fun normalizeName(raw: String) = raw.trim().replace(Regex("\\s+"), " ")

    /** `null` si [raw] es un nombre válido para una mascota nueva en [gameState]. */
    fun validateName(gameState: GameStateEntity, raw: String): PetNameError? {
        val name = normalizeName(raw)
        if (name.isEmpty()) return PetNameError.empty
        if (name.length > MAX_NAME_LENGTH) return PetNameError.tooLong
        if (gameState.pets.any { it.name.equals(name, ignoreCase = true) }) return PetNameError.taken
        return null
    }

    /**
     * Nombre por defecto de una mascota nueva si no se escribe ninguno: [base] (el nombre común de
     * su especie), o con un número detrás ("Mito 2", "Mito 3"…) si ya hay otra que se llama así.
     */
    fun defaultName(gameState: GameStateEntity, base: String): String {
        val clean = normalizeName(base).take(MAX_NAME_LENGTH)
        if (validateName(gameState, clean) == null) return clean
        var n = 2
        while (true) {
            val suffix = " $n"
            val candidate = clean.take(MAX_NAME_LENGTH - suffix.length).trimEnd() + suffix
            if (validateName(gameState, candidate) == null) return candidate
            n++
        }
    }

    /** Hace falta estar en un bioma y tener oro para el huevo. */
    fun canHatch(gameState: GameStateEntity) =
        gameState.currentBiome != null && goldMissingForEgg(gameState) == 0 && !isFull(gameState)

    /** Máximo de mascotas que se pueden tener a la vez (huevos y polluelos incluidos). */
    const val MAX_PETS = 5

    /** Ya tiene [MAX_PETS] mascotas: no caben más (ni comprando huevos ni criando) hasta liberar alguna. */
    fun isFull(gameState: GameStateEntity) = gameState.pets.size >= MAX_PETS

    /**
     * Compra un huevo y añade el polluelo al bioma actual, activo. Quien llama debe validar antes. Solo en el modo de pruebas se puede
     * elegir la especie del huevo ([species]): sale ya adulta, en su nivel 0; en la partida normal
     * se ignora y siempre sale un polluelo.
     */
    fun hatch(
        gameState: GameStateEntity,
        name: String,
        now: Long,
        random: Random = Random.Default,
        species: PetSpecies? = null,
    ): GameStateEntity {
        val biome = requireNotNull(gameState.currentBiome) { "no biome chosen" }
        require(canHatch(gameState)) { "not enough gold or no room" }
        val error = validateName(gameState, name)
        require(error == null) { "invalid name: $error" }
        // El número de mascotas evita ids repetidos si se crían dos en el mismo milisegundo.
        val id = "chick-$now-${gameState.pets.size}"
        val chosen = species?.takeIf { gameState.gameMode == GameMode.test }
        val pet = (
            if (chosen == null) PetEntity.hatch(name = normalizeName(name), biome = biome, now = now, id = id)
            else PetEntity.newborn(normalizeName(name), chosen, now, id = id, biome = biome)
        )
        return gameState.copy(
            pets = gameState.pets + pet,
            activeId = pet.id,
            gold = gameState.gold - eggPrice(gameState),
            freeEggUsed = true,
        )
    }

    /** Viaja a [biome] (si está comprado): se activa su primera mascota, o ninguna si está vacío. */
    fun enterBiome(gameState: GameStateEntity, biome: Biome): GameStateEntity {
        if (biome == gameState.currentBiome || !gameState.isUnlocked(biome)) return gameState
        val first = gameState.petsIn(biome).firstOrNull { !it.isEgg }
        val moved = gameState.copy(currentBiome = biome, activeId = null)
        return if (first == null) moved else switchTo(moved, first.id)
    }

    /**
     * Libera a la mascota [petId]: desaparece para siempre (su nombre vuelve a quedar libre).
     * Si era la activa, pasa a serlo otra del mismo bioma, o ninguna.
     */
    fun release(gameState: GameStateEntity, petId: String): GameStateEntity {
        val pet = gameState.byId(petId) ?: return gameState
        val rest = gameState.copy(pets = gameState.pets - pet)
        if (petId != gameState.activeId) return rest
        val next = rest.petsIn(pet.biome).firstOrNull { !it.isEgg } ?: return rest.copy(activeId = null)
        return switchTo(rest.copy(activeId = null), next.id)
    }

    /** Selecciona [petId] (y viaja a su bioma). Su tiempo ya corría: no se toca. */
    fun switchTo(gameState: GameStateEntity, petId: String): GameStateEntity {
        val pet = gameState.byId(petId) ?: return gameState
        // Los huevos no se pueden seleccionar.
        if (petId == gameState.activeId || pet.isEgg) return gameState
        return gameState.copy(activeId = petId, currentBiome = pet.biome)
    }

    /** Ofrece [food] a la mascota activa (ver [feedPet]). */
    fun feedActive(gameState: GameStateEntity, food: Food, random: Random): Pair<GameStateEntity, FeedResult?> {
        val pet = gameState.active ?: return gameState to null
        return feedPet(gameState, pet.id, food, random)
    }

    /**
     * La mascota [petId] se come [food]. Si es un polluelo, cuenta la comida y, al llegar a
     * GrowthRules.MEALS_TO_GROW, crece. `null` si ahora no puede comer (o no existe).
     */
    fun feedPet(gameState: GameStateEntity, petId: String, food: Food, random: Random): Pair<GameStateEntity, FeedResult?> {
        val pet = gameState.byId(petId) ?: return gameState to null
        if (pet.isEgg || !PetNeedsRules.canFeed(pet.needs)) return gameState to null
        val (needs, result) = PetNeedsRules.offerFood(pet.needs, food, pet.diet)
        if (result == null) return gameState to null
        // Siempre se la come: el polluelo cuenta cualquier comida para crecer.
        val fed = GrowthRules.recordMeal(pet.copy(needs = needs), food)
        if (GrowthRules.shouldGrow(fed)) return gameState.replace(GrowthRules.grow(fed, random)) to FeedResult.grew
        return gameState.replace(fed) to result
    }

    /**
     * Si la mascota irá a por [food] dejada en el suelo: despierta y si es de su dieta (los
     * polluelos comen de todo), tenga hambre o no (ver PetNeedsRules.offerFood).
     */
    fun wantsGroundFood(pet: PetEntity, food: Food) =
        !pet.isEgg && PetNeedsRules.canFeed(pet.needs) && food in pet.diet

    /** Aplica [change] al estado de la mascota [petId] (no hace nada si no existe o es un huevo). */
    fun updateNeeds(
        gameState: GameStateEntity,
        petId: String,
        change: (PetNeedsEntity) -> PetNeedsEntity,
    ): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        return gameState.replace(pet.copy(needs = change(pet.needs)))
    }

    /**
     * Pone al día partidas antiguas: sin bioma actual, se coloca al jugador en el de su mascota
     * activa (o en la pradera); se dan por comprados la pradera y los biomas donde ya vive
     * alguna mascota, y si ya había mascotas el huevo gratis se considera usado. Las adultas toman el elemento actual
     * de su especie (el cuervo pasó a oscuridad y la paloma blanca a luz); si su habilidad
     * equipada ya no es de su elemento, se desequipa. En la partida normal, se quita la pasiva
     * equipada que no conozca ([withoutUnknownPassive]).
     */
    fun migrate(gameState: GameStateEntity): GameStateEntity {
        val pets = gameState.pets
            .map(::withSpeciesElement)
            .map(::withValidEquipped)
            .map { if (gameState.gameMode == GameMode.normal) withoutUnknownPassive(it) else it }
        val wanted = gameState.currentBiome ?: (gameState.active ?: gameState.pets.firstOrNull())?.biome ?: Biome.grassland
        val current = wanted
        val unlocked = (gameState.unlockedBiomes + Biome.grassland + current + gameState.pets.map { it.biome }).distinct()
        return gameState.copy(
            pets = pets,
            currentBiome = current,
            unlockedBiomes = unlocked,
            freeEggUsed = gameState.freeEggUsed || gameState.pets.isNotEmpty(),
        )
    }

    /**
     * Partida normal: si lleva equipada una pasiva que no conoce, se le quita. Antes, toda mascota
     * nacía sabiendo la pasiva 1 de su elemento; ahora las pasivas se aprenden en la campaña.
     */
    private fun withoutUnknownPassive(pet: PetEntity): PetEntity {
        val passive = PetSkillsCatalog.combatSkill(pet.progression.passiveSkillId) ?: return pet
        if (PetSkillsCatalog.knows(pet.progression, passive)) return pet
        return pet.copy(progression = pet.progression.copy(passiveSkillId = null))
    }

    /**
     * [pet] con el elemento (tipo primario) y los tipos secundarios actuales de su especie (solo
     * adultas: el polluelo no combate).
     */
    private fun withSpeciesElement(pet: PetEntity): PetEntity {
        if (pet.isEgg || pet.species == PetSpecies.chick) return pet
        val p = pet.progression
        if (p.element == pet.species.element && p.secondaryElements == pet.species.secondaryElements) return pet
        return pet.copy(progression = p.copy(element = pet.species.element, secondaryElements = pet.species.secondaryElements))
    }

    /**
     * [pet] con sus habilidades equipadas en sus tres huecos. Las partidas anteriores las guardaban
     * en una lista (o una sola, en un campo aún más antiguo) con el hueco decidido por la columna:
     * pasan a su hueco por defecto (PetSkillsCatalog.slotOf), la primera de cada uno. Antes de
     * existir el hueco pasivo, los halos iban en el automático o el manual: pasan al pasivo (si
     * estaba vacío). Se quitan las que ya no existen o no caben en su hueco.
     */
    private fun withValidEquipped(pet: PetEntity): PetEntity {
        val old = pet.progression
        fun valid(id: String?) = id?.takeIf { PetSkillsCatalog.combatSkill(it) != null }
        var passive = valid(old.passiveSkillId)
        var auto = valid(old.autoSkillId)
        var manual = valid(old.manualSkillId)?.takeIf { it != auto }
        val legacy = old.equippedSkillIds.ifEmpty { listOfNotNull(old.equippedSkillId) }.mapNotNull(PetSkillsCatalog::combatSkill)
        if (auto == null && manual == null && legacy.isNotEmpty()) {
            auto = legacy.firstOrNull { PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.AUTO_SLOT }?.id
            manual = legacy.firstOrNull { PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.MANUAL_SLOT }?.id
            if (passive == null) passive = legacy.firstOrNull { PetSkillsCatalog.slotOf(it) == PetSkillsCatalog.PASSIVE_SLOT }?.id
        }
        // Las pasivas que estuvieran en los huecos de activas pasan al pasivo (o se quitan).
        for (id in listOfNotNull(auto, manual)) {
            if (!PetSkillsCatalog.isPassive(PetSkillsCatalog.combatSkill(id)!!)) continue
            if (passive == null) passive = id
            if (auto == id) auto = null
            if (manual == id) manual = null
        }
        if (passive != null && !PetSkillsCatalog.isPassive(PetSkillsCatalog.combatSkill(passive)!!)) passive = null
        // Una por nivel: si la manual es del mismo nivel que la automática (con el automático vacío,
        // la básica) y no es esa misma, se quita la manual.
        val autoSkill = PetSkillsCatalog.combatSkill(auto)
        val manualSkill = PetSkillsCatalog.combatSkill(manual)
        val effectiveAuto = autoSkill ?: PetSkillsCatalog.basicAttackFor(old)
        if (manualSkill != null && manualSkill != effectiveAuto && manualSkill.range == effectiveAuto.range) manual = null
        val next = old.copy(
            passiveSkillId = passive, autoSkillId = auto, manualSkillId = manual,
            equippedSkillIds = emptyList(), equippedSkillId = null,
        )
        return if (next == old) pet else pet.copy(progression = next)
    }

    /** Aplica [change] a la mascota activa (no hace nada si no hay). */
    fun updateActive(gameState: GameStateEntity, change: (PetEntity) -> PetEntity): GameStateEntity {
        val active = gameState.active ?: return gameState
        return gameState.replace(change(active))
    }

    /** Aplica [change] al estado de la mascota activa. */
    fun updateActiveNeeds(
        gameState: GameStateEntity,
        change: (PetNeedsEntity) -> PetNeedsEntity,
    ) = updateActive(gameState) { it.copy(needs = change(it.needs)) }

    /**
     * Pone al día a **todas** las mascotas hasta [now]: el tiempo es absoluto y común, estén
     * seleccionadas o no. [isNight] dice qué instantes son de noche (de noche descansan).
     */
    fun advanceAll(gameState: GameStateEntity, now: Long, isNight: (Long) -> Boolean = { false }) =
        gameState.copy(pets = gameState.pets.map { pet ->
            // Un huevo aún no vive: sus necesidades empiezan al eclosionar.
            if (pet.isEgg) pet.copy(needs = pet.needs.copy(lastUpdatedAt = now))
            else pet.copy(needs = PetNeedsRules.advanceTo(pet.needs, now, isNight = isNight))
        })


    /** Da [amount] XP a la mascota [petId] (cualquiera, activa o en reposo), tal cual. */
    fun awardXp(gameState: GameStateEntity, petId: String, amount: Int): GameStateEntity {
        val pet = gameState.byId(petId) ?: return gameState
        return gameState.replace(pet.copy(progression = PetProgression.gainXp(pet.progression, amount)))
    }

    /**
     * Experiencia de un duelo para la mascota [petId]: [baseXp] multiplicada por lo bien cuidada
     * que está (PetCare.xpFor: proporcional al cuidado, de nada a × 1,5). Cada nivel que sube le da
     * PetProgression.SKILL_POINTS_PER_LEVEL puntos de habilidad. Solo en la partida normal: en el
     * modo de pruebas no se gana experiencia (el nivel se cambia a mano, [changeLevelForTesting]).
     * Devuelve la partida y lo ganado.
     */
    fun awardDuelXp(gameState: GameStateEntity, petId: String, baseXp: Int): Pair<GameStateEntity, XpAward> {
        if (gameState.gameMode != GameMode.normal) return gameState to XpAward(0, 0)
        val pet = gameState.byId(petId) ?: return gameState to XpAward(0, 0)
        val xp = PetCare.xpFor(baseXp, pet.needs)
        val before = pet.progression
        val after = PetProgression.gainXp(before, xp)
        return gameState.replace(pet.copy(progression = after)) to XpAward(xp, after.skillPoints - before.skillPoints)
    }


    /** Guarda las opciones del señuelo de esta vez (se recuerdan para la siguiente). */
    fun setDecoySettings(gameState: GameStateEntity, settings: DecoySettings): GameStateEntity =
        gameState.copy(decoySettings = DecoyRules.clamp(settings))

    /**
     * Fin de una partida del señuelo de [petId] con [downed] señuelos derribados: +ánimo por cada uno
     * (DecoyRules.HAPPINESS_PER_DECOY, sin pasar de 100), −DecoyRules.ENERGY_COST de energía y, si es
     * su mejor partida, su récord. No da oro ni experiencia.
     */
    fun finishDecoy(gameState: GameStateEntity, petId: String, downed: Int): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        val needs = pet.needs.copy(
            happiness = DecoyRules.happinessFor(pet.needs.happiness, downed, PetNeedsBalance.MAX_STAT),
            energy = max(0.0, pet.needs.energy - DecoyRules.ENERGY_COST),
        )
        return gameState.replace(pet.copy(needs = needs, decoyRecord = max(pet.decoyRecord, downed)))
    }

    /**
     * **Modo de pruebas:** sube ([delta] > 0) o baja ([delta] < 0) a mano el nivel de la mascota
     * [petId], entre 0 y PetProgression.MAX_LEVEL. Sus puntos de habilidad suben o bajan igual
     * (PetProgression.SKILL_POINTS_PER_LEVEL por nivel, sin bajar de 0) y la experiencia vuelve a 0.
     * En la partida normal, en huevos y en polluelos no hace nada.
     */
    fun changeLevelForTesting(gameState: GameStateEntity, petId: String, delta: Int): GameStateEntity {
        if (gameState.gameMode != GameMode.test) return gameState
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg && !it.species.isChick } ?: return gameState
        val p = pet.progression
        val level = (p.level + delta).coerceIn(0, PetProgression.MAX_LEVEL)
        if (level == p.level) return gameState
        val points = (p.skillPoints + (level - p.level) * PetProgression.SKILL_POINTS_PER_LEVEL).coerceAtLeast(0)
        return gameState.replace(pet.copy(progression = p.copy(level = level, xp = 0, skillPoints = points)))
    }

    /**
     * Equipa la habilidad de combate [skillId] a la mascota [petId] en el hueco [slot]
     * (PetSkillsCatalog.PASSIVE_SLOT, AUTO_SLOT o MANUAL_SLOT; por defecto, el de su columna:
     * PetSkillsCatalog.slotOf), sustituyendo a la que hubiera en él. Las pasivas solo van en el
     * pasivo; cualquier activa puede ir en cualquiera de los dos de activas, y si ya la llevaba en
     * el otro, se cambia de hueco. **Solo una activa de cada nivel**: si la del otro hueco es del
     * mismo nivel, se quita. No hace nada si no existe, no la puede usar en el modo de la partida
     * (PetSkillsCatalog.canEquip: en la normal, solo las que conoce), no cabe en ese hueco
     * (PetSkillsCatalog.fitsInSlot) o ya está en ese hueco.
     */
    fun equipSkill(
        gameState: GameStateEntity,
        petId: String,
        skillId: String,
        slot: Int? = null,
    ): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        val skill = PetSkillsCatalog.combatSkill(skillId) ?: return gameState
        if (!PetSkillsCatalog.canEquip(pet.progression, skill, gameState.gameMode)) return gameState
        val target = slot ?: PetSkillsCatalog.slotOf(skill)
        val p = pet.progression
        if (!PetSkillsCatalog.fitsInSlot(p, skill, target)) return gameState
        val replaced = PetSkillsCatalog.replacedBy(p, skill, target)?.id
        fun keep(id: String?) = id.takeIf { it != skill.id && it != replaced }
        val next = when (target) {
            PetSkillsCatalog.PASSIVE_SLOT -> p.copy(passiveSkillId = skill.id)
            PetSkillsCatalog.AUTO_SLOT -> p.copy(autoSkillId = skill.id, manualSkillId = keep(p.manualSkillId))
            else -> p.copy(manualSkillId = skill.id, autoSkillId = keep(p.autoSkillId))
        }
        return if (next == p) gameState else gameState.replace(pet.copy(progression = next))
    }

    /** Vacía el hueco [slot] de la mascota [petId] (el pasivo vuelve a la pasiva de nivel 1 y el automático, a la básica). */
    fun unequipSlot(gameState: GameStateEntity, petId: String, slot: Int): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        val p = pet.progression
        val next = when (slot) {
            PetSkillsCatalog.PASSIVE_SLOT -> p.copy(passiveSkillId = null)
            PetSkillsCatalog.AUTO_SLOT -> p.copy(autoSkillId = null)
            else -> p.copy(manualSkillId = null)
        }
        return if (next == p) gameState else gameState.replace(pet.copy(progression = next))
    }

    /**
     * En el **modo de pruebas** las mascotas tienen siempre todas sus necesidades al máximo (también
     * en el modo cuidado): se aplica cada vez que cambia la partida (PetController). Los huevos y
     * si duerme no se tocan. En la partida normal no hace nada.
     */
    fun withTestNeeds(gameState: GameStateEntity): GameStateEntity {
        if (gameState.gameMode != GameMode.test) return gameState
        val max = PetNeedsBalance.MAX_STAT
        val pets = gameState.pets.map { pet ->
            if (pet.isEgg) return@map pet
            val n = pet.needs
            val full = n.copy(satiety = max, energy = max, happiness = max, hygiene = max, beakAndClaws = max, plumage = max)
            if (full == n) pet else pet.copy(needs = full)
        }
        return if (pets == gameState.pets) gameState else gameState.copy(pets = pets)
    }

    // --- Modo de la partida, aprendizaje y mejoras de habilidades ---------------------------

    /**
     * Elige el modo de la partida. Al pasar a la normal, cada mascota se queda solo con las
     * equipadas que conoce (las demás se desequipan: ataca con la básica). Las mejoras de cada
     * modo van aparte (ver upgradesFor): cambiar de modo no las toca.
     */
    fun setGameMode(gameState: GameStateEntity, mode: GameMode): GameStateEntity {
        var next = gameState.copy(gameMode = mode)
        if (mode == GameMode.normal) {
            next = next.copy(
                pets = next.pets.map { pet ->
                    val p = pet.progression
                    fun known(id: String?) = id?.takeIf { s -> PetSkillsCatalog.combatSkill(s)?.let { PetSkillsCatalog.knows(p, it) } == true }
                    pet.copy(
                        progression = p.copy(
                            passiveSkillId = known(p.passiveSkillId),
                            autoSkillId = known(p.autoSkillId),
                            manualSkillId = known(p.manualSkillId),
                        ),
                    )
                },
            )
        }
        return next
    }

    /**
     * Resultado de un **entrenamiento** (o de un combate del modo de pruebas) ganado o perdido por
     * el equipo [team] (ids): solo el oro (GameRules.duelGold, con el 50 % de más si todo el equipo
     * está bien cuidado). En el entrenamiento **no se aprende** nada (las habilidades se aprenden en
     * la campaña, [campaignOutcome]) y no da puntos de habilidad: se ganan al subir de nivel.
     */
    fun trainingOutcome(gameState: GameStateEntity, team: List<String>, won: Boolean): GameStateEntity =
        awardGold(gameState, duelGold(won, wellCaredTeam(gameState, team)))

    /** Si el punto [node] del recorrido de la campaña (índice desde 0) se puede jugar: los superados y el siguiente. */
    fun campaignUnlocked(gameState: GameStateEntity, node: Int) =
        node in CampaignCatalog.nodes.indices && node <= gameState.campaignProgress

    /**
     * Resultado de un combate del punto [node] del recorrido de la campaña: el oro (como en
     * cualquier combate, con el 50 % de más si todo el equipo [team] está bien cuidado) y, si se ha
     * ganado, el siguiente punto desbloqueado y además, en un **jefe**, una habilidad de las que enseña (CampaignCatalog.teaches: la suya o, en
     *   los jefes de nivel 1, su pasiva 1 o su básica), aprendida **por una sola mascota**: de las
     *   que han salido a luchar contra él ([fought], en el orden en que salieron), la ganadora si
     *   puede aprender alguna y si no, la primera que pueda (que sea de sus elementos y aún no la
     *   conozca). Si puede aprender varias, una al azar ([random]): sin ninguna de las dos de un
     *   jefe de nivel 1, cualquiera; con una, la que le falta.
     * Devuelve la partida y quién ha aprendido qué (null si nadie, o si no era un jefe).
     */
    fun campaignOutcome(
        gameState: GameStateEntity,
        node: Int,
        won: Boolean,
        fought: List<String>,
        winnerId: String?,
        random: Random = Random.Default,
        team: List<String> = fought,
    ): Pair<GameStateEntity, CampaignLearning?> {
        val withGold = awardGold(gameState, duelGold(won, wellCaredTeam(gameState, team)))
        val point = CampaignCatalog.nodes.getOrNull(node)
        if (!won || point == null) return withGold to null
        val progressed = withGold.copy(campaignProgress = maxOf(withGold.campaignProgress, node + 1))
        if (!point.isBoss) return progressed to null
        val skills = CampaignCatalog.teaches(point.level)
        fun learnable(pet: PetEntity): List<PetSkillEntity> =
            if (pet.isEgg || pet.species.isChick) emptyList()
            else skills.filter { PetSkillsCatalog.isOfItsTypes(pet.progression, it) && !PetSkillsCatalog.knows(pet.progression, it) }
        val candidates = fought.distinct().mapNotNull { progressed.byId(it) }.filter { learnable(it).isNotEmpty() }
        val learner = candidates.firstOrNull { it.id == winnerId } ?: candidates.firstOrNull() ?: return progressed to null
        val skill = learnable(learner).random(random)
        val learned = learner.copy(
            progression = learner.progression.copy(learnedSkillIds = (learner.progression.learnedSkillIds + skill.id).distinct()),
        )
        return progressed.replace(learned) to CampaignLearning(learned, skill)
    }

    /**
     * Desbloquea la mejora [upgrade] del árbol de la habilidad [skillId] de la mascota [petId],
     * pagando SkillUpgrades.UPGRADE_COST punto de habilidad (en el modo de pruebas, gratis). No hace
     * nada si no puede usar la habilidad, la mejora no es de su árbol, ya la tiene, le falta la
     * anterior de su rama (SkillUpgrades.canUnlock) o no le alcanzan los puntos.
     */
    fun upgradeSkill(gameState: GameStateEntity, petId: String, skillId: String, upgrade: SkillUpgrade): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        val skill = PetSkillsCatalog.combatSkill(skillId) ?: return gameState
        val p = pet.progression
        if (!SkillUpgrades.hasTree(skill) || !PetSkillsCatalog.canEquip(p, skill, gameState.gameMode)) return gameState
        val mode = gameState.gameMode
        val upgrades = p.upgradesFor(mode)
        val chosen = upgrades[skillId].orEmpty()
        if (!SkillUpgrades.canUnlock(skill, chosen, upgrade)) return gameState
        val cost = if (gameState.gameMode == GameMode.normal) SkillUpgrades.UPGRADE_COST else 0
        if (p.skillPoints < cost) return gameState
        val progression = p.copy(skillPoints = p.skillPoints - cost).withUpgrades(mode, upgrades + (skillId to chosen + upgrade))
        return gameState.replace(pet.copy(progression = progression))
    }

    /**
     * Resetea las mejoras de la habilidad [skillId] de la mascota [petId]: las quita y, en la
     * partida normal, le devuelve los puntos de habilidad que costaron (en la de pruebas eran
     * gratis), para volver a asignarlos libremente.
     */
    fun resetSkillUpgrades(gameState: GameStateEntity, petId: String, skillId: String): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        val p = pet.progression
        val mode = gameState.gameMode
        val upgrades = p.upgradesFor(mode)
        val chosen = upgrades[skillId].orEmpty()
        val skill = PetSkillsCatalog.combatSkill(skillId)
        if (chosen.isEmpty() || skill == null) return gameState
        val refund = if (mode == GameMode.normal) SkillUpgrades.costOf(chosen) else 0
        val progression = p.copy(skillPoints = p.skillPoints + refund).withUpgrades(mode, upgrades - skillId)
        return gameState.replace(pet.copy(progression = progression))
    }

}

/** Lo que se aprende al vencer a un jefe de la campaña: [pet] (ya con ella) ha aprendido [skill]. */
data class CampaignLearning(val pet: PetEntity, val skill: PetSkillEntity)

/** Lo que gana una mascota con la experiencia de un duelo: [xp] y los puntos de habilidad de los niveles que ha subido. */
data class XpAward(val xp: Int, val skillPoints: Int)
