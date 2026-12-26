package com.petbattle.shared_features.pet_status.domain

import com.petbattle.shared_features.tutorial.domain.TutorialRules
import com.petbattle.shared_features.tutorial.domain.TutorialStep
import com.petbattle.shared_features.pet_skills.domain.entities.PetSkillEntity
import com.petbattle.shared_features.pet_skills.domain.secondaryElements
import com.petbattle.shared_features.pet_skills.domain.secondaryMaxLevelFor
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrades
import com.petbattle.shared_features.pet_skills.domain.FeatherRules
import com.petbattle.features.decoy.domain.DecoyRules
import com.petbattle.shared_features.pet_status.domain.entities.DecoySettings
import com.petbattle.shared_features.pet_skills.domain.upgradesFor
import com.petbattle.shared_features.pet_skills.domain.withUpgrades
import com.petbattle.shared_features.pet_skills.domain.SkillRange
import com.petbattle.shared_features.pet_skills.domain.SkillUpgrade
import com.petbattle.shared_features.pet_status.domain.entities.GameMode
import com.petbattle.shared_features.pet_status.domain.entities.DailyTaskKind
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.domain.FoodBalance
import com.petbattle.shared_features.pet_skills.domain.PetProgression
import com.petbattle.shared_features.pet_skills.domain.CampaignCatalog
import com.petbattle.shared_features.pet_skills.domain.PetSkillsCatalog
import com.petbattle.shared_features.pet_skills.domain.element
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.species_cards.domain.SpeciesCardRules
import com.petbattle.shared_features.pet_species.domain.biomes
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.entities.GameStateEntity
import com.petbattle.shared_features.pet_status.domain.entities.PetNeedsEntity
import com.petbattle.shared_features.pet_skills.domain.learnedOf
import com.petbattle.shared_features.diamonds.domain.DiamondRules
import kotlin.math.max
import kotlin.random.Random

/** Motivo por el que no se puede usar un nombre. La UI asigna un mensaje a cada caso. */
enum class PetNameError { empty, tooLong, taken }

/**
 * Reglas puras sobre toda la partida.
 * - El jugador elige bioma, nunca especie. Una mascota nueva es siempre un polluelo del bioma
 *   actual (hay que ponerle nombre); varias mascotas pueden convivir en el mismo bioma.
 * - Economía: el oro se gana en los duelos ([duelGold]), los deseos y los regalos. Un huevo cuesta
 *   [EGG_PRICE] (el primero es gratis), desbloquear un bioma [BIOME_PRICE] (la pradera viene gratis;
 *   el de pago, diamantes: DiamondRules.premiumBiome) y cada ración de comida su precio ([foodPrice]). En el
 *   modo de pruebas **nada cuesta oro** (huevos y comida gratis, y todos los biomas abiertos).
 * - Un huevo comprado no eclosiona al momento: se incuba ([EGG_INCUBATION_MS]) y el polluelo crece con el
 *   tiempo (GrowthRules). Las dos esperas se pueden acelerar con diamantes.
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

    /** Un charco se seca a los 15 s de dejarlo o de que alguna lo usara por última vez. */
    const val PUDDLE_DRY_MS = 15_000L

    /** Charcos a la vez en el bioma: al dejar uno más, se seca el más antiguo. */
    const val MAX_PUDDLES = 2

    /**
     * Si la mascota irá a bañarse a un charco: despierta y con algo de suciedad, si es la
     * seleccionada ([isActive]); las demás, solo si piden un baño (su bocadillo).
     */
    fun wantsBath(pet: PetEntity, isActive: Boolean) =
        !pet.isEgg && PetNeedsRules.canClean(pet.needs) && (isActive || CareRequests.isAsking(pet, NeedRequest.bath))

    /**
     * Oro que cuesta dejar en el suelo una ración de [food] (FoodBalance.price). En el modo de
     * pruebas, gratis. El manjar no se paga con oro: se gasta uno de los guardados. **Rescate:** si no
     * tiene ninguna mascota que pueda luchar (la única forma segura de ganar oro) y no le alcanza, las
     * comidas más baratas son gratis; así nunca se queda atascado con un polluelo y sin oro.
     */
    fun foodPrice(gameState: GameStateEntity, food: Food): Int {
        if (gameState.gameMode == GameMode.test || food == Food.rareTreat) return 0
        // Tutorial: la comida que le toca al polluelo es gratis.
        if (TutorialRules.stepOf(gameState) == TutorialStep.feed && food == TutorialRules.stageOf(gameState)?.food) return 0
        val price = FoodBalance.price(food)
        val cheapest = Food.shop.minOf { FoodBalance.price(it) }
        if (price == cheapest && gameState.gold < price && !canEarnGold(gameState)) return 0
        return price
    }

    /**
     * [pet] puede luchar ahora: adulta, despierta y con al menos PetNeedsBalance.MIN_FIGHT_ENERGY de
     * energía (lo que gasta un duelo).
     */
    fun canFight(pet: PetEntity) =
        !pet.isEgg && !pet.species.isChick && !pet.isTraining && !pet.needs.isSleeping && pet.needs.energy >= PetNeedsBalance.MIN_FIGHT_ENERGY

    /** Por qué [pet] no puede luchar ahora (null si puede). */
    fun whyCantFight(pet: PetEntity): String? = when {
        pet.isEgg || pet.species.isChick -> "Aún no sabe luchar"
        pet.isTraining -> "Está entrenando una mejora"
        pet.needs.isSleeping -> "Está durmiendo: no puede luchar"
        pet.needs.energy < PetNeedsBalance.MIN_FIGHT_ENERGY -> "Sin energía: necesita dormir o una barra de energía"
        else -> null
    }

    /**
     * [pet] se ha quedado **sin energía**: una adulta despierta que por eso no puede luchar, o un polluelo a cero.
     * Se le sugiere una barra de energía (CareRules.useEnergyBar), que se la llena de golpe.
     */
    fun isExhausted(pet: PetEntity): Boolean = !pet.isEgg && !pet.needs.isSleeping &&
        (if (pet.species.isChick) pet.needs.energy <= 0.0 else pet.needs.energy < PetNeedsBalance.MIN_FIGHT_ENERGY)

    /** Tiene alguna adulta, que puede luchar y ganar oro (los huevos y los polluelos no luchan). */
    fun canEarnGold(gameState: GameStateEntity) = gameState.pets.any { !it.isEgg && !it.species.isChick }

    /**
     * Paga una ración de [food] para dejarla en el suelo: resta su precio, o un manjar de los
     * guardados. Devuelve null si no alcanza el oro (o no quedan manjares).
     */
    fun payForFood(gameState: GameStateEntity, food: Food): GameStateEntity? {
        if (food == Food.rareTreat) {
            return if (gameState.rareTreats > 0) gameState.copy(rareTreats = gameState.rareTreats - 1) else null
        }
        val price = foodPrice(gameState, food)
        if (gameState.gold < price) return null
        return gameState.copy(gold = gameState.gold - price)
    }

    /**
     * Lo que cuesta el próximo huevo: 0 si aún no se ha usado el gratis, si no tiene ninguna mascota
     * (ni huevos: quien las libera todas y se queda sin oro puede volver a empezar) o si tiene un huevo
     * gratis de la racha (GameStateEntity.freeEggs). Los del tutorial también son gratis. En el modo de pruebas nada cuesta oro: siempre 0.
     */
    fun eggPrice(gameState: GameStateEntity) =
        if (gameState.gameMode == GameMode.test || !gameState.freeEggUsed || gameState.pets.isEmpty() || gameState.freeEggs > 0 ||
            TutorialRules.isActive(gameState)
        ) 0 else EGG_PRICE

    /** Oro que falta para el próximo huevo (0 si alcanza). */
    fun goldMissingForEgg(gameState: GameStateEntity) = (eggPrice(gameState) - gameState.gold).coerceAtLeast(0)

    /** Diamantes que cuesta [biome] si es el de pago (DiamondRules.premiumBiome); null si se paga con oro ([BIOME_PRICE]). */
    fun biomeDiamondPrice(biome: Biome): Int? = DiamondRules.PREMIUM_BIOME_PRICE.takeIf { DiamondRules.isPremium(biome) }

    /** Se puede comprar si aún no es tuyo y alcanza el oro (o los diamantes, si es el de pago). */
    fun canBuyBiome(gameState: GameStateEntity, biome: Biome): Boolean {
        if (gameState.isUnlocked(biome)) return false
        val diamonds = biomeDiamondPrice(biome)
        return if (diamonds != null) gameState.diamonds >= diamonds else gameState.gold >= BIOME_PRICE
    }

    /** Compra [biome] (sin viajar a él). No hace nada si ya está comprado o no alcanza el oro (o los diamantes). */
    fun buyBiome(gameState: GameStateEntity, biome: Biome): GameStateEntity {
        if (!canBuyBiome(gameState, biome)) return gameState
        val diamonds = biomeDiamondPrice(biome)
        val paid = if (diamonds != null) gameState.copy(diamonds = gameState.diamonds - diamonds) else gameState.copy(gold = gameState.gold - BIOME_PRICE)
        return paid.copy(unlockedBiomes = gameState.unlockedBiomes + biome)
    }

    fun awardGold(gameState: GameStateEntity, amount: Int) =
        if (amount <= 0) gameState else gameState.copy(gold = gameState.gold + amount)

    fun normalizeName(raw: String) = raw.trim().replace(Regex("\\s+"), " ")

    /** `null` si [raw] es un nombre válido para una mascota nueva en [gameState]. */
    fun validateName(gameState: GameStateEntity, raw: String, except: String? = null): PetNameError? {
        val name = normalizeName(raw)
        if (name.isEmpty()) return PetNameError.empty
        if (name.length > MAX_NAME_LENGTH) return PetNameError.tooLong
        if (gameState.pets.any { it.id != except && it.name.equals(name, ignoreCase = true) }) return PetNameError.taken
        return null
    }

    /** Cambia el nombre de [petId] por [raw]. Si no vale ([validateName]; el suyo de ahora sí vale), no cambia nada. */
    fun renamePet(gameState: GameStateEntity, petId: String, raw: String): GameStateEntity {
        val pet = gameState.byId(petId) ?: return gameState
        if (validateName(gameState, raw, except = petId) != null) return gameState
        return gameState.replace(pet.copy(name = normalizeName(raw)))
    }

    /**
     * Las habilidades que conoce alguna de tus mascotas (en la partida normal, el libro solo enseña estas:
     * las demás salen como un signo de interrogación).
     */
    fun knownByAnyPet(gameState: GameStateEntity): Set<PetSkillEntity> =
        gameState.pets.filter { !it.isEgg && !it.species.isChick }
            .flatMap { pet -> PetSkillsCatalog.combatSkills.filter { PetSkillsCatalog.knows(pet.progression, it) } }.toSet()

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

    /** Lo que se incuba un huevo antes de eclosionar: el mismo tiempo para todos (también el primero y los de una pareja). */
    const val EGG_INCUBATION_MS = 5L * 60_000

    /**
     * Si se puede comprar un huevo en el bioma actual: sitio libre y, de sorpresa ([chosen] null), oro
     * para él ([eggPrice]); de una especie elegida, que sea de este bioma y esté desbloqueada
     * ([unlockedSpecies]) y alcancen los diamantes (DiamondRules.chosenEggPrice). Durante el tutorial,
     * solo el huevo gratis de cada etapa (TutorialRules.canTakeEgg).
     */
    fun canBuyEgg(gameState: GameStateEntity, chosen: PetSpecies? = null): Boolean {
        val biome = gameState.currentBiome ?: return false
        if (TutorialRules.isActive(gameState)) return chosen == null && TutorialRules.canTakeEgg(gameState)
        if (isFull(gameState)) return false
        if (chosen == null) return goldMissingForEgg(gameState) == 0
        return biome in chosen.biomes && chosen in unlockedSpecies(gameState) &&
            gameState.diamonds >= DiamondRules.chosenEggPrice(chosen)
    }

    /**
     * Compra un huevo llamado [name] para el bioma actual: se incuba ([EGG_INCUBATION_MS]) y eclosiona en un
     * polluelo (BreedingRules). De sorpresa ([chosen] null) se paga con oro ([eggPrice]: el primero o los
     * de la racha, gratis) y su comida decidirá la especie; de una especie elegida se paga con diamantes
     * (DiamondRules.chosenEggPrice) y crecerá a esa. No cambia la seleccionada (un huevo no se selecciona).
     * Quien llama debe validar antes ([canBuyEgg] y [validateName]).
     */
    fun buyEgg(gameState: GameStateEntity, name: String, now: Long, chosen: PetSpecies? = null): GameStateEntity {
        val biome = requireNotNull(gameState.currentBiome) { "no biome chosen" }
        require(canBuyEgg(gameState, chosen)) { "can't buy this egg" }
        val error = validateName(gameState, name)
        require(error == null) { "invalid name: $error" }
        val egg = PetEntity.egg(
            name = normalizeName(name), parents = chosen, biome = biome, now = now,
            hatchesAt = now + EGG_INCUBATION_MS, id = "egg-$now-${gameState.pets.size}",
        )
        // El del tutorial: gratis, sin gastar los huevos gratis de la racha.
        TutorialRules.stageOf(gameState)?.let { stage ->
            return gameState.copy(pets = gameState.pets + egg.copy(tutorialStage = stage.index), freeEggUsed = true)
        }
        val withEgg = gameState.copy(pets = gameState.pets + egg)
        if (chosen != null) return withEgg.copy(diamonds = gameState.diamonds - DiamondRules.chosenEggPrice(chosen))
        return withEgg.copy(
            gold = gameState.gold - eggPrice(gameState),
            freeEggUsed = true,
            // Un huevo gratis de la racha (DailyRules) se gasta si no tocaba ya el gratis de siempre.
            freeEggs = if (gameState.gameMode != GameMode.test && gameState.freeEggUsed && gameState.pets.isNotEmpty() && gameState.freeEggs > 0) gameState.freeEggs - 1 else gameState.freeEggs,
        )
    }

    /** Diamantes que cuesta que el huevo [egg] eclosione ya. */
    fun hatchNowCost(egg: PetEntity, now: Long) = DiamondRules.speedUpCost((egg.hatchesAt ?: now) - now)

    /**
     * Hace eclosionar ya el huevo [petId] pagando en diamantes lo que le falta ([hatchNowCost]); eclosiona en
     * el siguiente paso de la vida (BreedingRules.step). null si no es un huevo o no alcanzan los diamantes.
     */
    fun hatchNow(gameState: GameStateEntity, petId: String, now: Long): GameStateEntity? {
        val egg = gameState.byId(petId)?.takeIf { it.isEgg } ?: return null
        val paid = DiamondRules.spend(gameState, hatchNowCost(egg, now)) ?: return null
        return paid.replace(egg.copy(hatchesAt = now))
    }

    /**
     * Si se puede pagar para que el huevo [eggId] sea de la especie [species] ([chooseEggSpecies]): es un
     * huevo, la especie está desbloqueada ([unlockedSpecies]) y vive en el bioma del huevo, aún no es la
     * suya y alcanzan los diamantes (DiamondRules.chosenEggPrice). Los de una pareja son siempre de la especie
     * de sus padres: no se cambian.
     */
    fun canChooseEggSpecies(gameState: GameStateEntity, eggId: String, species: PetSpecies): Boolean {
        val egg = gameState.byId(eggId)?.takeIf { it.isEgg && !it.isBredChild && !TutorialRules.isGuided(gameState, it) } ?: return false
        return species in unlockedSpecies(gameState) && egg.biome in species.biomes &&
            egg.destinedSpecies != species && gameState.diamonds >= DiamondRules.chosenEggPrice(species)
    }

    /**
     * Hace que el huevo [eggId] que ya tienes (comprado) sea **exactamente** de la
     * especie [species], pagando DiamondRules.chosenEggPrice en diamantes: su polluelo crecerá a ella coma
     * lo que coma. Sigue incubándose igual. null si no se puede ([canChooseEggSpecies]).
     */
    fun chooseEggSpecies(gameState: GameStateEntity, eggId: String, species: PetSpecies): GameStateEntity? {
        if (!canChooseEggSpecies(gameState, eggId, species)) return null
        val egg = gameState.byId(eggId)!!
        return gameState.copy(diamonds = gameState.diamonds - DiamondRules.chosenEggPrice(species))
            .replace(egg.copy(destinedSpecies = species))
    }

    /** Máximo de mascotas que caben en **cada bioma** (huevos y polluelos incluidos, menos los de una pareja). */
    const val MAX_PETS = 5

    /**
     * En [biome] (por defecto, el que se está visitando) ya viven [MAX_PETS] mascotas: no caben más huevos comprados ni
     * mudanzas hasta liberar o mudar alguna; en los demás biomas, sí. Las crías de una pareja no cuentan hasta que
     * crecen (y entonces se van sus padres), y criar no mira este límite (BreedingRules).
     */
    fun isFull(gameState: GameStateEntity, biome: Biome? = gameState.currentBiome): Boolean =
        gameState.pets.count { it.biome == biome && !it.isBredChild } >= MAX_PETS

    /**
     * Añade **al momento** un polluelo al bioma actual, activo, pagando el huevo con oro (sin incubar:
     * la compra normal es [buyEgg]). Lo usa el modo de pruebas para sacar una adulta al instante
     * ([species]: sale ya adulta, en su nivel 0; en la partida normal se ignora y sale un polluelo).
     * Quien llama debe validar antes.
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
            // Un huevo gratis de la racha (DailyRules) se gasta si no tocaba ya el gratis de siempre.
            freeEggs = if (gameState.gameMode != GameMode.test && gameState.freeEggUsed && gameState.pets.isNotEmpty() && gameState.freeEggs > 0) gameState.freeEggs - 1 else gameState.freeEggs,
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
     * Si era la activa, pasa a serlo otra del mismo bioma, o ninguna. Si tenía una cría por crecer, le
     * guarda su herencia (InheritanceRules.remember).
     */
    fun release(gameState: GameStateEntity, petId: String): GameStateEntity {
        // Los pájaros guiados no se liberan durante el tutorial.
        val pet = gameState.byId(petId)?.takeIf { !TutorialRules.isGuided(gameState, it) } ?: return gameState
        val rest = InheritanceRules.remember(gameState.copy(pets = gameState.pets - pet), pet)
        if (petId != gameState.activeId) return rest
        val next = rest.petsIn(pet.biome).firstOrNull { !it.isEgg } ?: return rest.copy(activeId = null)
        return switchTo(rest.copy(activeId = null), next.id)
    }

    /** Biomas aptos para [pet]: los de su especie (o los de la especie a la que crecerá, si ya se sabe). */
    fun habitatsOf(pet: PetEntity): List<Biome> = (pet.destinedSpecies ?: pet.species).biomes

    /** Si [petId] se puede mudar a [biome]: apto para su especie, comprado, distinto del suyo y con sitio (y no es un huevo). */
    fun canMigrate(gameState: GameStateEntity, petId: String, biome: Biome): Boolean {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg && !TutorialRules.isGuided(gameState, it) } ?: return false
        return biome != pet.biome && biome in habitatsOf(pet) && gameState.isUnlocked(biome) && !isFull(gameState, biome)
    }

    /** Muda a [petId] a [biome], gratis, y viaja allí con ella. Si no se puede ([canMigrate]), no cambia nada. */
    fun migratePet(gameState: GameStateEntity, petId: String, biome: Biome): GameStateEntity {
        if (!canMigrate(gameState, petId, biome)) return gameState
        val pet = gameState.byId(petId)!!
        return gameState.replace(pet.copy(biome = biome)).copy(activeId = petId, currentBiome = biome)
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
     * La mascota [petId] se come [food] (con su antojo, si lo es: PetNeedsRules.offerFood). Si es un
     * polluelo, cuenta la comida (decidirá su especie al crecer: GrowthRules). Si deja de tener
     * hambre, pierde el antojo. `null` si ahora no puede comer (o no existe). Los premios por cumplir
     * lo que pedía están en CareRules.feed.
     */
    fun feedPet(gameState: GameStateEntity, petId: String, food: Food, random: Random): Pair<GameStateEntity, FeedResult?> {
        val pet = gameState.byId(petId) ?: return gameState to null
        if (pet.isEgg || !PetNeedsRules.canFeed(pet.needs)) return gameState to null
        // Tutorial: el polluelo solo acepta la comida de su etapa.
        if (!TutorialRules.accepts(gameState, pet, food)) return gameState to null
        val (needs, result) = PetNeedsRules.offerFood(pet.needs, food, pet.diet, pet.craving)
        if (result == null) return gameState to null
        val craving = pet.craving.takeIf { needs.satiety < CareRequests.THRESHOLD }
        // Siempre se la come: el polluelo cuenta cualquier comida (su favorita decide su especie).
        val fed = GrowthRules.recordMeal(pet.copy(needs = needs, craving = craving), food)
        return gameState.replace(TutorialRules.fed(gameState, fed, food)) to result
    }

    /**
     * Si la mascota irá a por [food] dejada en el suelo: despierta y si es de su dieta (los
     * polluelos comen de todo; el manjar, cualquiera), tenga hambre o no (ver PetNeedsRules.offerFood).
     */
    fun wantsGroundFood(pet: PetEntity, food: Food) =
        !pet.isEgg && PetNeedsRules.canFeed(pet.needs) && PetNeedsRules.accepts(food, pet.diet)

    /**
     * Como [wantsGroundFood], pero con las demás mascotas del bioma ([others]): si alguna despierta
     * tiene [food] de antojo (o de deseo) y [pet] no, va primero la que lo pidió y [pet] no va.
     */
    fun wantsGroundFood(pet: PetEntity, food: Food, others: List<PetEntity>): Boolean {
        if (!wantsGroundFood(pet, food)) return false
        fun craves(p: PetEntity) = p.craving == food || p.wish?.food == food
        if (craves(pet)) return true
        return others.none { it.id != pet.id && wantsGroundFood(it, food) && craves(it) }
    }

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
     * activa (o en la pradera); la adulta que vive en un bioma que ya no es de su especie (al
     * cambiar los biomas) pasa al primero de los suyos; se dan por comprados la pradera y los
     * biomas donde ya vive alguna mascota, y si ya había mascotas el huevo gratis se considera usado. Las adultas toman el elemento actual
     * de su especie (el cuervo pasó a oscuridad y la paloma blanca a luz); si su habilidad
     * equipada ya no es de su elemento, se desequipa. En la partida normal, se quita la pasiva
     * equipada que no conozca ([withoutUnknownPassive]) y las activas que ya no pueda usar ([withoutUnusable]). Las adultas llevan siempre su básica equipada si
     * no llevan otra ([withBasic]). El progreso de la campaña de cuando los primeros jefes tenían dos
     * escenarios intermedios pasa al recorrido de ahora (CampaignCatalog.fromOldProgress). Las partidas de
     * antes de las cartas de especies conservan las que ya tenían (SpeciesCardRules.adopt). Las mejoras del árbol de
     * antes de las activas 1, 2 y 3 pasan al de ahora (UpgradeMigration). A las nacidas de cría se les pone su marca (InheritanceRules.markBred).
     */
    fun migrate(gameState: GameStateEntity): GameStateEntity {
        val pets = gameState.pets
            .map(::inOwnBiome)
            .map(::withSpeciesElement)
            .map(::withValidEquipped)
            .map { if (gameState.gameMode == GameMode.normal) withoutUnusable(withoutUnknownPassive(it)) else it }
            .map(::withBasic)
            .map(UpgradeMigration::migrate)
            .map(InheritanceRules::markBred)
        val wanted = gameState.currentBiome ?: (gameState.active ?: gameState.pets.firstOrNull())?.biome ?: Biome.grassland
        val current = wanted
        val unlocked = (gameState.unlockedBiomes + Biome.grassland + current + pets.map { it.biome }).distinct()
        return gameState.copy(
            pets = pets,
            currentBiome = current,
            unlockedBiomes = unlocked,
            freeEggUsed = gameState.freeEggUsed || gameState.pets.isNotEmpty(),
            campaignProgress = gameState.oldCampaignProgress?.let(CampaignCatalog::fromOldProgress) ?: gameState.campaignProgress,
            oldCampaignProgress = null,
        ).let(SpeciesCardRules::adopt)
    }

    /** [pet] con la básica de su elemento equipada si no lleva otra activa en su hueco (PetSkillsCatalog.withBasicEquipped). */
    private fun withBasic(pet: PetEntity): PetEntity =
        if (pet.isEgg || pet.species.isChick) pet else pet.copy(progression = PetSkillsCatalog.withBasicEquipped(pet.progression))

    /** La mascota en un bioma de su especie: si el suyo ya no lo es, en el primero de los suyos. */
    private fun inOwnBiome(pet: PetEntity): PetEntity =
        if (pet.biome in pet.biomes) pet else pet.copy(biome = pet.biomes.first())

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
        val next = p.copy(
            element = pet.species.element, secondaryElements = pet.species.secondaryElements,
            secondaryMaxLevel = secondaryMaxLevelFor(pet.tier),
        )
        return if (next == p) pet else pet.copy(progression = next)
    }

    /**
     * Partida normal: quita de sus huecos las activas que ya no puede usar (PetSkillsCatalog.canEverUse: de un
     * secundario, por encima de su tope) y le devuelve los puntos que tuviera asignados en ellas. No las olvida.
     */
    private fun withoutUnusable(pet: PetEntity): PetEntity {
        if (pet.isEgg || pet.species.isChick) return pet
        val p = pet.progression
        fun usable(id: String?) = PetSkillsCatalog.combatSkill(id)?.let { PetSkillsCatalog.canEverUse(p, it) } == true
        val kept = p.upgrades.filterKeys(::usable)
        val points = (p.upgrades - kept.keys).values.sumOf { it.size } * SkillUpgrades.UPGRADE_COST
        val next = p.copy(
            autoSkillId = p.autoSkillId?.takeIf(::usable), manualSkillId = p.manualSkillId?.takeIf(::usable),
            upgrades = kept, skillPoints = p.skillPoints + points,
        )
        return if (next == p) pet else pet.copy(progression = next)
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
     * seleccionadas o no. Con [hourAt] (la hora local de un instante; solo en la partida normal) cada
     * una sigue su horario de sueño (SleepRules); sin él, solo duermen a mano. Las horas con alguna
     * necesidad vacía le bajan el vínculo (BondRules.neglect). Si se despierta sola de una siesta que
     * se le dio cuando pedía dormir ([PetEntity.napPending]), está descansada: +BondRules.NAP_COMPLETED
     * de vínculo y se anota en [PetEntity.lastRestedAt]. El ánimo del polluelo no baja (aún no sabe usar
     * el señuelo, que es lo que lo sube). Mientras **entrena** una mejora, el ánimo no baja: sube
     * PetNeedsBalance.TRAINING_HAPPINESS_PER_HOUR por cada hora entrenada (entrenar la entretiene).
     */
    fun advanceAll(gameState: GameStateEntity, now: Long, hourAt: ((Long) -> Int)? = null): GameStateEntity {
        var napsDone = 0
        val advanced = gameState.copy(pets = gameState.pets.map { pet ->
            // Un huevo aún no vive: sus necesidades empiezan al eclosionar.
            if (pet.isEgg) return@map pet.copy(needs = pet.needs.copy(lastUpdatedAt = now))
            val rhythm = SleepRules.rhythmOf(pet)
            val sleepHourAt: (Long) -> Boolean =
                if (hourAt == null) ({ false }) else ({ SleepRules.isSleepHour(rhythm, hourAt(it)) })
            val (advanced, empty, wokeUp) = PetNeedsRules.advance(pet.needs, now, sleepHourAt, schedule = hourAt != null)
            val needs = when {
                pet.species.isChick -> advanced.copy(happiness = pet.needs.happiness)
                pet.training != null -> advanced.copy(happiness = trainingHappiness(pet, now))
                else -> advanced
            }
            var next = BondRules.neglect(pet.copy(needs = needs), empty)
            if (wokeUp && pet.napPending) {
                next = BondRules.gain(next, BondRules.NAP_COMPLETED).copy(napPending = false, lastRestedAt = now)
                napsDone++
            } else if (pet.napPending && !needs.isSleeping) {
                // Se la despertó antes de tiempo: ya no cuenta como siesta completa.
                next = next.copy(napPending = false)
            }
            next
        })
        // Las siestas completas cuentan para la rutina diaria.
        return if (napsDone > 0) DailyRules.record(advanced, DailyTaskKind.nap, napsDone) else advanced
    }


    /**
     * El ánimo de [pet], que entrena, al llegar a [now]: el de antes más
     * PetNeedsBalance.TRAINING_HAPPINESS_PER_HOUR por las horas entrenadas en ese rato (desde su última
     * puesta al día y hasta que acabe el entrenamiento). Si acabó por el camino (p. ej. con la app
     * cerrada), el rato de después baja como siempre (PetNeedsBalance.HAPPINESS_DECAY_PER_HOUR).
     */
    private fun trainingHappiness(pet: PetEntity, now: Long): Double {
        val t = pet.training ?: return pet.needs.happiness
        fun hours(from: Long, to: Long) = (to - from).coerceAtLeast(0) / 3_600_000.0 * PetNeedsBalance.TIME_SCALE
        val trained = hours(maxOf(pet.needs.lastUpdatedAt, t.startedAt), minOf(now, t.endsAt))
        val after = hours(maxOf(pet.needs.lastUpdatedAt, t.endsAt), now)
        return (pet.needs.happiness + PetNeedsBalance.TRAINING_HAPPINESS_PER_HOUR * trained -
            PetNeedsBalance.HAPPINESS_DECAY_PER_HOUR * after).coerceIn(0.0, 100.0)
    }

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
     * Fin de una partida del señuelo de [petId] con [downed] señuelos derribados: si es su mejor
     * partida, su récord. El ánimo lo da [playDecoy] mientras juega. No da oro ni experiencia. Los
     * premios de petición y vínculo están en CareRules.finishDecoy.
     */
    fun finishDecoy(gameState: GameStateEntity, petId: String, downed: Int): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        return gameState.replace(pet.copy(decoyRecord = max(pet.decoyRecord, downed)))
    }

    /**
     * DecoyRules.HAPPINESS_TICK_SECONDS s más jugando al señuelo: +DecoyRules.HAPPINESS_PER_TICK de ánimo
     * para **todas** las mascotas (jueguen o no), al momento (sin pasar de 100; no gasta energía).
     */
    fun playDecoy(gameState: GameStateEntity): GameStateEntity = gameState.copy(
        pets = gameState.pets.map { pet ->
            if (pet.isEgg) pet
            else pet.copy(needs = pet.needs.copy(happiness = DecoyRules.happinessFor(pet.needs.happiness, 1, PetNeedsBalance.MAX_STAT)))
        },
    )

    /**
     * Empieza un reto diario del señuelo en [now]: gratis si han pasado las 20 h (y vuelven a contar
     * desde ahora) o pagando DecoyRules.DAILY_RETRY_DIAMONDS diamantes (sin tocar la espera). null si
     * no alcanzan.
     */
    fun startDecoyDaily(gameState: GameStateEntity, now: Long): GameStateEntity? =
        // En el tutorial, siempre gratis.
        if (DecoyRules.dailyRemainingMs(gameState.decoySettings, now) == 0L || TutorialRules.isActive(gameState)) {
            gameState.copy(decoySettings = gameState.decoySettings.copy(dailyStartedAt = now, packPending = true))
        } else {
            DiamondRules.spend(gameState, DecoyRules.DAILY_RETRY_DIAMONDS)
                ?.let { it.copy(decoySettings = it.decoySettings.copy(packPending = false)) }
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
     * Si se puede usar el hueco de la **habilidad 2** (el manual): en la partida normal, solo cuando
     * alguna mascota ya ha aprendido su primer cono (SkillRange.cone, en la campaña); en el modo de
     * pruebas, siempre.
     */
    fun isManualSlotUnlocked(gameState: GameStateEntity): Boolean =
        gameState.gameMode != GameMode.normal || gameState.pets.any { pet ->
            pet.progression.learnedSkillIds.any { PetSkillsCatalog.combatSkill(it)?.range == SkillRange.cone }
        }

    /**
     * Equipa la habilidad de combate [skillId] a la mascota [petId] en el hueco [slot]
     * (PetSkillsCatalog.PASSIVE_SLOT, AUTO_SLOT o MANUAL_SLOT; por defecto, el de su columna:
     * PetSkillsCatalog.slotOf), sustituyendo a la que hubiera en él. Las pasivas solo van en el
     * pasivo; cualquier activa puede ir en cualquiera de los dos de activas, y si ya la llevaba en
     * el otro, se cambia de hueco (pueden ir dos del mismo nivel). No hace nada si no existe, no la puede usar en el modo de la partida
     * (PetSkillsCatalog.canEquip: en la normal, solo las que conoce), no cabe en ese hueco
     * (PetSkillsCatalog.fitsInSlot), ya está en ese hueco o es el de la habilidad 2 y aún está
     * bloqueado ([isManualSlotUnlocked]).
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
        // La habilidad 2 está bloqueada hasta aprender el primer cono (partida normal).
        if (target == PetSkillsCatalog.MANUAL_SLOT && !isManualSlotUnlocked(gameState)) return gameState
        fun keep(id: String?) = id.takeIf { it != skill.id }
        val next = when (target) {
            PetSkillsCatalog.PASSIVE_SLOT -> p.copy(passiveSkillId = skill.id)
            PetSkillsCatalog.AUTO_SLOT -> p.copy(autoSkillId = skill.id, manualSkillId = keep(p.manualSkillId))
            else -> p.copy(manualSkillId = skill.id, autoSkillId = keep(p.autoSkillId))
        }.let(PetSkillsCatalog::withBasicEquipped)
        return if (next == p) gameState else gameState.replace(pet.copy(progression = next))
    }

    /**
     * Intercambia las habilidades de los huecos automático y manual de la mascota [petId] (las dos
     * llevan una). No hace nada si falta alguna.
     */
    fun swapActiveSlots(gameState: GameStateEntity, petId: String): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        val p = pet.progression
        if (p.autoSkillId == null || p.manualSkillId == null) return gameState
        return gameState.replace(pet.copy(progression = p.copy(autoSkillId = p.manualSkillId, manualSkillId = p.autoSkillId)))
    }

    /** Vacía el hueco [slot] de la mascota [petId] (el automático nunca se queda vacío: vuelve a la básica de su elemento). */
    fun unequipSlot(gameState: GameStateEntity, petId: String, slot: Int): GameStateEntity {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return gameState
        val p = pet.progression
        val next = when (slot) {
            PetSkillsCatalog.PASSIVE_SLOT -> p.copy(passiveSkillId = null)
            PetSkillsCatalog.AUTO_SLOT -> p.copy(autoSkillId = null)
            else -> p.copy(manualSkillId = null)
        }.let(PetSkillsCatalog::withBasicEquipped)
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
            val full = n.copy(satiety = max, energy = max, happiness = max, hygiene = max)
            if (full == n) pet else pet.copy(needs = full)
        }
        return if (pets == gameState.pets) gameState else gameState.copy(pets = pets)
    }

    // --- Modo de la partida, aprendizaje y mejoras de habilidades ---------------------------

    /**
     * Elige el modo de la partida (el de pruebas, con DiamondRules.TEST_MODE_DIAMONDS diamantes). Al pasar a la normal, cada mascota se queda solo con las
     * equipadas que conoce (las demás se desequipan; sin otra, lleva la básica). Las mejoras de cada
     * modo van aparte (ver upgradesFor): cambiar de modo no las toca.
     */
    fun setGameMode(gameState: GameStateEntity, mode: GameMode): GameStateEntity {
        // El modo de pruebas empieza cada sesión con sus diamantes (no se guarda nada).
        var next = gameState.copy(gameMode = mode, diamonds = if (mode == GameMode.test) DiamondRules.TEST_MODE_DIAMONDS else gameState.diamonds)
        if (mode == GameMode.normal) {
            next = next.copy(
                pets = next.pets.map { pet ->
                    val p = pet.progression
                    fun known(id: String?) = id?.takeIf { s -> PetSkillsCatalog.combatSkill(s)?.let { PetSkillsCatalog.knows(p, it) } == true }
                    withBasic(
                        pet.copy(
                            progression = p.copy(
                                passiveSkillId = known(p.passiveSkillId),
                                autoSkillId = known(p.autoSkillId),
                                manualSkillId = known(p.manualSkillId),
                            ),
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

    /**
     * Especies a las que puede crecer un polluelo (GrowthRules.adultFor) y que se pueden elegir en un
     * huevo. En la partida normal, las **iniciales** (SpeciesCardRules.starters; hay alguna en cada bioma) y las
     * **compradas** en la tienda tras reunir sus cartas (SpeciesShopRules). En el modo de pruebas libre, todas.
     */
    fun unlockedSpecies(gameState: GameStateEntity): Set<PetSpecies> =
        if (gameState.gameMode != GameMode.normal) PetSpecies.adults.toSet()
        else SpeciesCardRules.starters + gameState.purchasedSpecies

    /** Si el punto [node] del recorrido de la campaña (índice desde 0) se puede jugar: los superados y el siguiente. */
    fun campaignUnlocked(gameState: GameStateEntity, node: Int) =
        node in CampaignCatalog.nodes.indices && node <= gameState.campaignProgress

    /**
     * Resultado de un combate del punto [node] del recorrido de la campaña: el oro (como en
     * cualquier combate, con el 50 % de más si todo el equipo [team] está bien cuidado) y, si se ha
     * ganado, el siguiente punto desbloqueado y además, en un **jefe**, cartas de su especie la primera vez
     *   (SpeciesCardRules.bossReward) y una habilidad de las que enseña (CampaignCatalog.teaches: la suya o, en
     *   los jefes de nivel 1, su pasiva 1 o su básica), aprendida **por una sola mascota**: de las
     *   que han salido a luchar contra él ([fought], en el orden en que salieron), la ganadora si
     *   puede aprender alguna y si no, la primera que pueda (que sea de sus elementos y aún no la
     *   conozca). Si puede aprender varias, una al azar ([random]): sin ninguna de las dos de un
     *   jefe de nivel 1, cualquiera; con una, la que le falta.
     * En el **tutorial**, la habilidad del jefe de la etapa es para el pájaro guiado, si va en el equipo
     * (aunque no haya llegado a salir): si la aprendiera otro, la etapa no acabaría.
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
        // La primera victoria contra un jefe da cartas de su especie.
        val rewarded = SpeciesCardRules.bossReward(gameState, node)?.let { (species, cards) -> SpeciesCardRules.addCards(withGold, species, cards) } ?: withGold
        val progressed = rewarded.copy(campaignProgress = maxOf(withGold.campaignProgress, node + 1))
        if (!point.isBoss) return progressed to null
        val skills = CampaignCatalog.teaches(point.level)
        fun learnable(pet: PetEntity): List<PetSkillEntity> =
            if (pet.isEgg || pet.species.isChick) emptyList()
            else skills.filter { PetSkillsCatalog.canEverUse(pet.progression, it) && !PetSkillsCatalog.knows(pet.progression, it) }
        val guided = TutorialRules.petOf(gameState)?.takeIf { point.level == it.tutorialStage && it.id in team && learnable(it).isNotEmpty() }
        val candidates = fought.distinct().mapNotNull { progressed.byId(it) }.filter { learnable(it).isNotEmpty() }
        val learner = guided?.let { progressed.byId(it.id) } ?: candidates.firstOrNull { it.id == winnerId } ?: candidates.firstOrNull() ?: return progressed to null
        val skill = learnable(learner).random(random)
        val learned = learner.copy(
            progression = learner.progression.copy(learnedSkillIds = (learner.progression.learnedSkillIds + skill.id).distinct()),
        )
        return progressed.replace(learned) to CampaignLearning(learned, skill)
    }

    /**
     * **Asigna** un punto de habilidad a la mejora [upgrade] del árbol de la habilidad [skillId] de la
     * mascota [petId]: al momento, pagando SkillUpgrades.UPGRADE_COST punto. En la partida normal la
     * mejora tiene que estar **aprendida** (con una pluma y su entrenamiento: FeatherRules.give) y tener
     * asignada alguna de las anteriores de su rama, y en las activas 1, 2 y 3 ninguna otra del mismo rango
     * (SkillUpgrades.canAssign; las nacidas de cría, con sus ramas heredadas a la vez). En el modo de pruebas es gratis y en cualquier orden, pero también una por rango. Se puede aunque la mascota esté entrenando otra.
     */
    fun canUpgradeSkill(gameState: GameStateEntity, petId: String, skillId: String, upgrade: SkillUpgrade): Boolean {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg && !it.species.isChick } ?: return false
        val skill = PetSkillsCatalog.combatSkill(skillId) ?: return false
        val p = pet.progression
        val mode = gameState.gameMode
        if (!SkillUpgrades.hasTree(skill) || !PetSkillsCatalog.canEquip(p, skill, mode)) return false
        val normal = mode == GameMode.normal
        val chosen = p.upgradesFor(mode)[skillId].orEmpty()
        if (!SkillUpgrades.canAssign(skill, chosen, upgrade, anyOrder = !normal, inherited = pet.inheritedFor(mode, skillId))) return false
        if (normal && upgrade !in p.learnedOf(mode, skillId)) return false
        return !normal || p.skillPoints >= SkillUpgrades.UPGRADE_COST
    }

    /** Asigna el punto ([canUpgradeSkill]); si no se puede, no cambia nada. */
    fun upgradeSkill(gameState: GameStateEntity, petId: String, skillId: String, upgrade: SkillUpgrade): GameStateEntity {
        if (!canUpgradeSkill(gameState, petId, skillId, upgrade)) return gameState
        val pet = gameState.byId(petId)!!
        val mode = gameState.gameMode
        val p = pet.progression
        val upgrades = p.upgradesFor(mode)
        val cost = if (mode == GameMode.normal) SkillUpgrades.UPGRADE_COST else 0
        val next = p.copy(skillPoints = p.skillPoints - cost).withUpgrades(mode, upgrades + (skillId to upgrades[skillId].orEmpty() + upgrade))
        return gameState.replace(pet.copy(progression = next))
    }

    /**
     * Oro que cuesta **recuperar el punto de una mejora** asignada ([refundUpgrade]); resetearlas
     * todas ([resetSkillPoints]) cuesta lo mismo por cada una. Los puntos gastados solo se recuperan
     * así, pagando: se piensa bien en qué gastarlos (y, si falta oro, se compra con diamantes).
     */
    const val SKILL_REFUND_GOLD = 100

    /** Oro que cuesta recuperar [count] mejoras: [SKILL_REFUND_GOLD] cada una en la partida normal; gratis en la de pruebas. */
    fun refundPrice(gameState: GameStateEntity, count: Int) =
        if (gameState.gameMode == GameMode.normal) count * SKILL_REFUND_GOLD else 0

    /** Cuántas mejoras quitaría resetear a [pet]: las asignadas de **todas** sus habilidades (del modo actual). */
    fun resettableUpgrades(gameState: GameStateEntity, pet: PetEntity): Int =
        pet.progression.upgradesFor(gameState.gameMode).values.sumOf { it.size }

    /**
     * Puntos de habilidad que devolvería resetear a [pet] ([resetSkillPoints]): los de las mejoras de
     * **todas** sus habilidades. En el modo de pruebas, 0 (eran gratis).
     */
    fun refundableSkillPoints(gameState: GameStateEntity, pet: PetEntity): Int =
        if (gameState.gameMode != GameMode.normal) 0 else resettableUpgrades(gameState, pet) * SkillUpgrades.UPGRADE_COST

    /** Si [pet] tiene algo que resetear: alguna mejora asignada (del modo actual). */
    fun hasSkillUpgrades(gameState: GameStateEntity, pet: PetEntity): Boolean = resettableUpgrades(gameState, pet) > 0

    /** Lo que cuesta resetear a [pet]: [refundPrice] de todas sus mejoras ([resettableUpgrades]). */
    fun skillResetPrice(gameState: GameStateEntity, pet: PetEntity) = refundPrice(gameState, resettableUpgrades(gameState, pet))

    /** Si se puede resetear a [petId]: tiene algo que resetear y alcanza el oro ([skillResetPrice]). */
    fun canResetSkillPoints(gameState: GameStateEntity, petId: String): Boolean {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return false
        return hasSkillUpgrades(gameState, pet) && gameState.gold >= skillResetPrice(gameState, pet)
    }

    /**
     * **Resetea los puntos de habilidad** de la mascota [petId], pagando [skillResetPrice] de oro
     * ([SKILL_REFUND_GOLD] por mejora): quita el punto de las mejoras de **todas** sus habilidades y le
     * devuelve los puntos ([refundableSkillPoints]), para volver a repartirlos. Al momento; las mejoras
     * siguen aprendidas y el entrenamiento en curso sigue. No hace nada si no se puede ([canResetSkillPoints]).
     */
    fun resetSkillPoints(gameState: GameStateEntity, petId: String): GameStateEntity {
        if (!canResetSkillPoints(gameState, petId)) return gameState
        val pet = gameState.byId(petId)!!
        val p = pet.progression
        val progression = p.copy(skillPoints = p.skillPoints + refundableSkillPoints(gameState, pet)).withUpgrades(gameState.gameMode, emptyMap())
        return gameState.copy(gold = gameState.gold - skillResetPrice(gameState, pet)).replace(pet.copy(progression = progression))
    }

    /**
     * Si se puede **recuperar** la mejora [upgrade] de la habilidad [skillId] de [petId] ([refundUpgrade]):
     * la tiene aprendida, ninguna otra que tenga depende solo de ella (SkillUpgrades.canRemove; en el
     * modo de pruebas, cualquiera) y alcanza el oro ([refundPrice] de una).
     */
    fun canRefundUpgrade(gameState: GameStateEntity, petId: String, skillId: String, upgrade: SkillUpgrade): Boolean {
        val pet = gameState.byId(petId)?.takeIf { !it.isEgg } ?: return false
        val chosen = pet.progression.upgradesFor(gameState.gameMode)[skillId].orEmpty()
        if (upgrade !in chosen) return false
        val skill = PetSkillsCatalog.combatSkill(skillId) ?: return false
        if (gameState.gameMode == GameMode.normal && !SkillUpgrades.canRemove(skill, chosen, upgrade)) return false
        return gameState.gold >= refundPrice(gameState, 1)
    }

    /**
     * **Recupera** el punto de la mejora [upgrade] de la habilidad [skillId] de [petId]: al momento, se lo
     * quita (sigue aprendida, para volver a asignárselo cuando se quiera) y se lo devuelve, pagando [SKILL_REFUND_GOLD] de oro (en el modo de pruebas, gratis y sin punto: no
     * costó). No hace nada si no se puede ([canRefundUpgrade]).
     */
    fun refundUpgrade(gameState: GameStateEntity, petId: String, skillId: String, upgrade: SkillUpgrade): GameStateEntity {
        if (!canRefundUpgrade(gameState, petId, skillId, upgrade)) return gameState
        val pet = gameState.byId(petId)!!
        val mode = gameState.gameMode
        val p = pet.progression
        val upgrades = p.upgradesFor(mode)
        val rest = upgrades[skillId].orEmpty() - upgrade
        val points = if (mode == GameMode.normal) SkillUpgrades.UPGRADE_COST else 0
        val progression = p.copy(skillPoints = p.skillPoints + points)
            .withUpgrades(mode, if (rest.isEmpty()) upgrades - skillId else upgrades + (skillId to rest))
        return gameState.copy(gold = gameState.gold - refundPrice(gameState, 1)).replace(pet.copy(progression = progression))
    }

}

/** Lo que se aprende al vencer a un jefe de la campaña: [pet] (ya con ella) ha aprendido [skill]. */
data class CampaignLearning(val pet: PetEntity, val skill: PetSkillEntity)

/** Lo que gana una mascota con la experiencia de un duelo: [xp] y los puntos de habilidad de los niveles que ha subido. */
data class XpAward(val xp: Int, val skillPoints: Int)
