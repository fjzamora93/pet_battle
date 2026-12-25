package com.petbattle.features.biome.presentation.game

import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petbattle.core.time.DayPhase
import com.petbattle.core.time.systemNowMillis
import com.petbattle.core.ui.WindPainter
import com.petbattle.core.ui.createWindPainter
import com.petbattle.core.ui.drawSpriteFrame
import com.petbattle.core.ui.hiddenPointer
import com.petbattle.design_system.GameIcon
import com.petbattle.design_system.GameUi
import com.petbattle.design_system.components.drawTrainingSparkles
import com.petbattle.design_system.components.formatDuration
import com.petbattle.design_system.components.tierShield
import com.petbattle.shared_features.pet_species.domain.SpeciesRarity
import com.petbattle.shared_features.pet_species.domain.isChick
import com.petbattle.shared_features.pet_status.domain.GrowthRules
import com.petbattle.resources.Res
import com.petbattle.resources.pet_egg
import com.petbattle.shared_features.biomes.domain.Biome
import com.petbattle.shared_features.biomes.domain.BiomeDecor
import com.petbattle.shared_features.biomes.presentation.BiomeSky
import com.petbattle.shared_features.biomes.presentation.BiomeWind
import com.petbattle.shared_features.biomes.presentation.BiomeTerrain
import com.petbattle.shared_features.biomes.presentation.backgroundLayers
import com.petbattle.shared_features.pet_food.domain.Food
import com.petbattle.shared_features.pet_food.presentation.icon
import com.petbattle.shared_features.pet_species.presentation.BirdAnimation
import com.petbattle.shared_features.pet_species.domain.PetSpecies
import com.petbattle.shared_features.pet_species.presentation.BirdSheet
import com.petbattle.shared_features.pet_species.presentation.sheet
import com.petbattle.shared_features.pet_species.presentation.spriteScale
import com.petbattle.shared_features.pet_status.domain.CareRequest
import com.petbattle.shared_features.pet_status.domain.BondRules
import com.petbattle.shared_features.pet_status.domain.GameRules
import com.petbattle.shared_features.pet_status.domain.RequestUrgency
import com.petbattle.shared_features.pet_status.presentation.icon
import com.petbattle.shared_features.pet_status.domain.entities.PetEntity
import com.petbattle.shared_features.pet_status.domain.wellbeing
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random
import org.jetbrains.compose.resources.imageResource

/** Altura (fracción del lienzo) del suelo más cercano, donde se posan los pájaros de delante. */
private const val FRONT_GROUND = 0.965f

/** Rapidez con la que la cámara alcanza a la mascota seleccionada (1/s: más alto, más pegada). */
private const val CAMERA_FOLLOW = 2.5

/** Margen (fracción del lienzo) por debajo del borde del terreno: ni al fondo pisan fuera de él. */
private const val TERRAIN_MARGIN = 0.012f

/** Cuánto encoge un pájaro por cada fracción del lienzo que se aleja hacia el fondo (perspectiva). */
private const val PERSPECTIVE = 1.6f

/** Distancia mínima en profundidad (0..1) para que dos pájaros posados no ocupen el mismo sitio. */
private const val DEPTH_GAP = 0.35

/**
 * El bioma con todas sus mascotas a la vez. Cada una descansa un rato y luego vuela
 * (batiendo las alas) hasta otro punto al azar del suelo. En vuelo pueden cruzarse, pero
 * al posarse no pueden quedar una encima de otra: si el sitio está ocupado, sigue de largo
 * o se da la vuelta. Tocar una mascota la selecciona ([onPetTapped]); tocar un huevo, [onEggTapped]. La que
 * entrena una mejora lleva alrededor las partículas de aprender (drawTrainingSparkles). La mascota activa
 * ([activeId]) se dibuja delante y con su nombre resaltado. Según el momento del día
 * ([dayPhase], hora local): por la mañana la imagen tal cual; por la tarde un filtro de
 * atardecer sutil; de noche la pantalla se oscurece y todas descansan (pose de dormir, sin
 * volar), aunque se puede seguir tocándolas. Fuera de la noche solo descansa la que se haya
 * acostado, sin cambiar la pantalla.
 * [walkStartInset] y [walkEndInset] dejan libre a cada lado el espacio que ocupen los botones,
 * y [depthRange] limita a qué profundidades (0 = delante, 1 = al fondo) se posan, vuelan y se
 * deja la comida (el modo cuidado la mantiene cerca para verla grande). Si [flightCeiling] es
 * mayor que 0, al volar ninguna sube (con su nombre) por encima de esa distancia desde arriba
 * del lienzo: el modo cuidado lo usa para que no se salga de lo visible ni pase bajo el HUD.
 * Con [showNames] a false no se dibuja el nombre sobre cada mascota. [maxFps] limita cuántas
 * veces por segundo se actualiza y se redibuja (el reloj va a 30 para ahorrar batería). Cada una se dibuja con la
 * hoja de su especie ([sheet], con la disposición de [BirdSheet]): de frente posadas y de perfil
 * al volar.
 *
 * Sin nada en la mano, tocar una mascota la selecciona ([onPetTapped]) y tocar el **suelo** (sin
 * tocar a ninguna; el cielo y el fondo no cuentan) lleva allí volando a la seleccionada, que se posa
 * (tocar el **agua natural** del bioma, [decor], avisa con [onWaterTapped]: es un charco que siempre está)
 * y se queda un rato (solo el movimiento: dormida, comiendo o bañándose no va).
 *
 * Con una herramienta en la mano ([handTool]) el cursor se convierte en ella y los toques
 * cambian: con agua, tocar el suelo pide un **charco** allí ([onPuddleDropped]); con comida, tocar
 * el suelo la deja allí ([onFoodDropped]). La comida del suelo ([groundFood]) atrae a todas las
 * mascotas despiertas que la quieran ([wantsFood]): vuelan hasta ella, la primera en llegar la
 * picotea y avisa con [onFoodEaten], y las demás desisten. Los charcos ([puddles]) atraen a las que
 * quieran bañarse ([wantsBath]), una por charco: se posa en medio, chapotea salpicando, se sacude y
 * avisa con [onBathed]; al empezar y al acabar avisa también con [onPuddleUsed] (para que no se seque).
 *
 * Sobre cada mascota va el **bocadillo** de lo que pide ([requestOf]: una necesidad, con su color de
 * urgencia, o un deseo), un **corazón** junto al nombre si está bien cuidada ([wellCared]) y, cada vez
 * que sube su cuenta en [celebrations], una **animación de alegría** (abre las alas, rebota y le salen
 * corazones): al cumplir una petición o un deseo.
 *
 * Con [camera], la escena tiene **cámara horizontal**: si por la derecha la tapa algo opaco de todo
 * el alto ([viewportEndInset], el cajón del bioma), el mundo se desplaza hacia la izquierda (hasta
 * ese ancho) siguiendo con suavidad a la mascota seleccionada, para que quede lo más centrada
 * posible entre [walkStartInset] y el cajón; lo que se sale por la derecha queda tras el cajón.
 */
@Composable
fun BiomeScene(
    biome: Biome,
    pets: List<PetEntity>,
    activeId: String?,
    onPetTapped: (String) -> Unit,
    /** Se ha tocado un huevo (id): para ver lo que le falta y hacerlo eclosionar ya. */
    onEggTapped: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    dayPhase: DayPhase = DayPhase.morning,
    walkStartInset: Dp = 0.dp,
    walkEndInset: Dp = 0.dp,
    depthRange: ClosedFloatingPointRange<Double> = 0.0..1.0,
    flightCeiling: Dp = 0.dp,
    showNames: Boolean = true,
    /** Tope de fotogramas por segundo (null: los de la pantalla). El reloj usa 30. */
    maxFps: Int? = null,
    handTool: HandTool? = null,
    groundFood: List<GroundFood> = emptyList(),
    wantsFood: (PetEntity, Food) -> Boolean = { _, _ -> false },
    /** Con el agua en la mano se ha tocado el suelo en (x, profundidad): el sitio de un charco. */
    onPuddleDropped: (x: Double, depth: Double) -> Unit = { _, _ -> },
    /** Se ha tocado el agua natural del bioma en (x, profundidad): a bañarse allí la que quiera. */
    onWaterTapped: (x: Double, depth: Double) -> Unit = { _, _ -> },
    /** Los elementos del bioma (arboleda, agua y forraje). */
    decor: BiomeDecor = BiomeDecor(),
    /** Si la mascota irá a bañarse a un charco. */
    wantsBath: (PetEntity) -> Boolean = { false },
    /** Una mascota empieza o termina de bañarse en el charco (id): vuelve a contar su secado. */
    onPuddleUsed: (puddleId: Long) -> Unit = {},
    /** Una mascota ha terminado de bañarse en un charco. */
    onBathed: (puddleId: Long, petId: String) -> Unit = { _, _ -> },
    onFoodDropped: (food: Food, x: Double, depth: Double) -> Unit = { _, _, _ -> },
    onFoodEaten: (foodId: Long, petId: String) -> Unit = { _, _ -> },
    requestOf: (PetEntity) -> CareRequest? = { null },
    wellCared: (PetEntity) -> Boolean = { false },
    /** Cuántas veces se ha celebrado algo de cada mascota (por id): al subir, se alegra. */
    celebrations: Map<String, Int> = emptyMap(),
    /** Charcos del suelo, para bañarse (con el cielo y los pájaros reflejados). */
    puddles: List<GroundPuddle> = emptyList(),
    /**
     * Mascotas quietas en un sitio fijo (id -> x, profundidad), sin echar a volar: para las
     * capturas de prueba.
     */
    pinned: Map<String, Pair<Double, Double>> = emptyMap(),
    /** Cámara que sigue a la seleccionada (null: escena fija). */
    camera: SceneCamera? = null,
    /** Lo que tapa la escena por la derecha (todo el alto): hasta ahí puede desplazarse la cámara. */
    viewportEndInset: Dp = 0.dp,
) {
    val layers = rememberBackdropLayers(biome)
    val decorImages = rememberDecorImages(decor)
    val currentDecor by rememberUpdatedState(decorImages)
    val birdSheets = PetSpecies.entries.associateWith { imageResource(it.sheet) }
    val eggImage = imageResource(Res.drawable.pet_egg)
    val foodImages = Food.entries.associateWith { imageResource(it.icon.res) }
    val waterImage = imageResource(GameIcon.Wash.res)
    val hourglassImage = imageResource(GameIcon.Hourglass.res)
    val hungryImage = imageResource(GameIcon.Feed.res)
    // Iconos de los bocadillos: las comidas (antojos) y los de cada petición o deseo.
    val bubbleImages = (BubbleIcons + Food.entries.map { it.icon }).distinct().associateWith { imageResource(it.res) }
    // Los escudos de cada rareza, para el nivel de encima de cada mascota.
    val shieldImages = (SpeciesRarity.MIN..SpeciesRarity.MAX).associateWith { imageResource(tierShield(it).res) }
    val state = remember(biome) { BiomeSceneState() }
    state.depthRange = depthRange
    state.showNames = showNames
    state.pinned = pinned
    val currentPets by rememberUpdatedState(pets)
    val currentActive by rememberUpdatedState(activeId)
    val currentPhase by rememberUpdatedState(dayPhase)
    val onTap by rememberUpdatedState(onPetTapped)
    val onEggTap by rememberUpdatedState(onEggTapped)
    val currentTool by rememberUpdatedState(handTool)
    val currentFood by rememberUpdatedState(groundFood)
    val currentWants by rememberUpdatedState(wantsFood)
    val currentPuddles by rememberUpdatedState(puddles)
    val currentWantsBath by rememberUpdatedState(wantsBath)
    val onPuddleDrop by rememberUpdatedState(onPuddleDropped)
    val onWaterTap by rememberUpdatedState(onWaterTapped)
    val onPuddleUse by rememberUpdatedState(onPuddleUsed)
    val onBath by rememberUpdatedState(onBathed)
    val onDropped by rememberUpdatedState(onFoodDropped)
    val onEaten by rememberUpdatedState(onFoodEaten)
    val currentCelebrations by rememberUpdatedState(celebrations)
    val textMeasurer = rememberTextMeasurer()
    var frame by remember { mutableLongStateOf(0L) }
    val density = LocalDensity.current
    val viewStartPx by rememberUpdatedState(with(density) { walkStartInset.toPx() })
    val viewEndPx by rememberUpdatedState(with(density) { viewportEndInset.toPx() })
    val currentCamera by rememberUpdatedState(camera)

    LaunchedEffect(state, maxFps) {
        var last = 0L
        // Con tope de fps, los fotogramas que llegan antes de tiempo se saltan.
        val minStep = maxFps?.let { 1_000_000_000L / it - 2_000_000L } ?: 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L && now - last < minStep) return@withFrameNanos
                val dt = if (last == 0L) 0.0 else (now - last) / 1e9
                last = now
                state.celebrate(currentCelebrations)
                val eaten = state.update(min(dt, 0.1), currentPets, currentPhase, currentFood, currentWants, currentPuddles, currentWantsBath)
                eaten.forEach { (foodId, petId) -> onEaten(foodId, petId) }
                state.bathsStarted.forEach { onPuddleUse(it) }
                state.bathsDone.forEach { (puddleId, petId) ->
                    onPuddleUse(puddleId)
                    onBath(puddleId, petId)
                }
                currentCamera?.let { cam ->
                    cam.offsetPx = state.followActive(cam.offsetPx, currentActive, viewStartPx, viewEndPx, min(dt, 0.1))
                }
                frame++
            }
        }
    }

    Canvas(
        modifier
            .hiddenPointer(handTool != null)
            // Sigue al puntero (sin consumir nada) para dibujar la herramienta en su sitio.
            .pointerInput(state) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull() ?: continue
                        state.pointer = change.position
                        state.pointerIsTouch = change.type != PointerType.Mouse
                        // Con ratón se ve mientras esté sobre la escena; con el dedo, mientras toca.
                        state.pointerVisible = when {
                            event.type == PointerEventType.Exit -> false
                            change.type == PointerType.Mouse -> true
                            else -> change.pressed
                        }
                    }
                }
            }
            .pointerInput(state) {
                detectTapGestures { screenPos ->
                    // Del punto de la pantalla al del mundo (desplazado por la cámara).
                    val pos = screenPos + Offset(currentCamera?.offsetPx ?: 0f, 0f)
                    when (val tool = currentTool) {
                        // Con el agua, un charco donde se toque el suelo.
                        HandTool.Water -> {
                            val (x, depth) = state.groundSpotAt(pos)
                            // En el agua natural no hace falta charco.
                            if (state.isInWater(currentDecor, pos.x, pos.y)) onWaterTap(x, depth) else onPuddleDrop(x, depth)
                        }
                        is HandTool.FoodItem -> {
                            val (x, depth) = state.groundSpotAt(pos)
                            onDropped(tool.food, x, depth)
                        }
                        null -> {
                            // Tocar el suelo (sin tocar a ninguna) lleva allí a la seleccionada.
                            val id = state.petAt(pos, currentActive) ?: run {
                                val active = currentActive?.let { a -> currentPets.firstOrNull { it.id == a } }
                                if (state.isInWater(currentDecor, pos.x, pos.y)) {
                                    // El agua natural: va a bañarse si le falta aseo (y las que lo pidan); si no, solo se mete.
                                    val (x, depth) = state.groundSpotAt(pos)
                                    onWaterTap(x, depth)
                                    if (active != null && currentWantsBath(active)) return@detectTapGestures
                                }
                                if (active != null) state.goToGround(active, pos)
                                return@detectTapGestures
                            }
                            // Los huevos no se pueden seleccionar ni mimar: tocarlos enseña lo que les falta.
                            if (currentPets.firstOrNull { it.id == id }?.isEgg == true) {
                                onEggTap(id)
                                return@detectTapGestures
                            }
                            state.onTapped(id, currentPets)
                            onTap(id)
                        }
                    }
                }
            },
    ) {
        frame // se lee para que cada frame se redibuje
        // El mundo, desplazado por la cámara; la herramienta en la mano va luego en la pantalla, sin desplazar.
        val cameraX = camera?.offsetPx ?: 0f
        drawContext.transform.translate(-cameraX, 0f)
        drawLayeredBackdrop(layers, state.time, state.look)
        val ground = layers.terrain
        // El techo (con el hueco del nombre, si se dibuja) en píxeles de este lienzo.
        state.ceilingPx = if (flightCeiling > 0.dp) (flightCeiling + if (showNames) NAME_ROOM else 0.dp).toPx() else 0f
        state.layout(
            size, walkStartInset.toPx(), walkEndInset.toPx(),
            terrainSolid = layers.terrainSolid,
            imageWidth = ground.width, imageHeight = ground.height,
        )
        // Recorte con el que se dibuja el terreno: para repintar su hierba delante de cada una.
        val wind = layers.wind
        val crop = layerCrop(layers.terrain)
        // De atrás adelante: las que están más cerca tapan a las del fondo.
        val ordered = pets.sortedByDescending { state.actors[it.id]?.depth ?: 0.0 }
        // Los elementos del bioma: la arboleda y el agua, detrás de todas; las matas se intercalan por profundidad.
        val decorGround = state.decorGround(size)
        drawDecorBehind(decorImages, decorGround, state.time)
        val tufts = (if (decorImages.forage != null) Tufts else emptyList()).toMutableList()
        fun drawTuftsBehind(depth: Double) {
            while (tufts.isNotEmpty() && tufts.first().depth >= depth) decorImages.forage?.let { drawTuft(it, tufts.removeAt(0), decorGround, state.time) }
        }
        // Los charcos van pegados al suelo: debajo de todo lo demás.
        val now = systemNowMillis()
        for (puddle in puddles.filter { !it.natural }.sortedByDescending { it.depth }) drawPuddle(state, puddle, layers, ordered, birdSheets, now)
        // La comida del suelo se intercala por profundidad con las mascotas.
        val foods = groundFood.sortedByDescending { it.depth }.toMutableList()
        fun drawFoodsBehind(depth: Double) {
            while (foods.isNotEmpty() && foods.first().depth >= depth) {
                val item = foods.removeAt(0)
                drawGroundFood(state, item, foodImages.getValue(item.food), now)
            }
        }
        for (pet in ordered) {
            val actor = state.actors[pet.id] ?: continue
            drawTuftsBehind(actor.depth)
            drawFoodsBehind(actor.depth)
            if (pet.isEgg) drawEgg(state, actor, pet, eggImage, now)
            else drawActor(state, actor, pet, birdSheets.getValue(pet.species))
            // La hierba que nace por delante de ella la tapa (y deja ver entre las briznas).
            // Dentro de un charco no hay hierba delante que la tape (taparía el agua).
            val inPuddle = puddles.any { puddleShape(state, it, now).reach(state.centerXAt(actor.x), actor.groundY) < 1.1 }
            val inWater = decorImages.water?.rect(decorGround)?.contains(Offset(state.centerXAt(actor.x), actor.groundY)) == true
            if (!actor.moving && state.isInWater(decorImages, state.centerXAt(actor.x), actor.groundY)) {
                drawWading(state.centerXAt(actor.x), actor.groundY, actor.rect.width, state.time)
            }
            if (wind != null && crop != null && !inPuddle && !inWater) drawGrassInFront(wind, crop, state.time, actor.grassRect(), actor.groundY)
        }
        drawTuftsBehind(Double.NEGATIVE_INFINITY)
        drawFoodsBehind(Double.NEGATIVE_INFINITY)
        for (pet in ordered) {
            val actor = state.actors[pet.id] ?: continue
            drawBathSplash(state, actor)
            drawHearts(actor)
            // La que entrena una mejora, envuelta en las partículas de aprender.
            if (pet.isTraining) {
                val r = actor.rect
                drawTrainingSparkles(r.center, r.width * 0.55f, state.time, seed = pet.id.hashCode() and 7)
            }
            drawZzz(textMeasurer, state, actor)
            val label = if (pet.isEgg) "Huevo" else pet.name
            // El escudo de su rareza con el nivel dentro (el polluelo, sin número; el huevo, sin escudo).
            val shield = if (pet.isEgg) null else shieldImages.getValue(pet.tier.coerceIn(SpeciesRarity.MIN, SpeciesRarity.MAX))
            val level = if (pet.isEgg || pet.species.isChick) null else pet.progression.level
            if (showNames) drawName(textMeasurer, actor, label, active = pet.id == activeId, heart = !pet.isEgg && wellCared(pet), shield = shield, level = level)
            // Lo que falta para que se abra el huevo o crezca el polluelo, siempre a la vista.
            val wait = waitLabel(pet, now)
            if (wait != null) drawCountdown(textMeasurer, actor, if (wait.second) hungryImage else hourglassImage, wait.first, nameRoom = showNames)
            requestOf(pet)?.let { request ->
                bubbleImages[request.icon]?.let { drawBubble(state, actor, request, it, nameRoom = showNames, countdown = wait != null) }
            }
        }
        drawContext.transform.translate(cameraX, 0f)
        // La herramienta en la mano, donde esté el puntero (con el dedo, algo por encima para verla).
        val tool = handTool
        if (tool != null && state.pointerVisible) {
            val image = when (tool) {
                HandTool.Water -> waterImage
                is HandTool.FoodItem -> foodImages.getValue(tool.food)
            }
            val side = 56.dp.toPx()
            val lift = if (state.pointerIsTouch) 52.dp.toPx() else 0f
            val p = state.pointer
            drawImage(
                image,
                dstOffset = IntOffset((p.x - side / 2).roundToInt(), (p.y - side / 2 - lift).roundToInt()),
                dstSize = IntSize(side.roundToInt(), side.roundToInt()),
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}

/** Una mascota en escena: posición, vuelo y animaciones (nunca se persiste). */
private class Actor(var x: Double, var depth: Double, val phase: Double) {
    var target = x

    /** Profundidad a la que vuela (0 = delante, 1 = al fondo) y a qué ritmo cambia. */
    var targetDepth = depth
    var depthSpeed = 0.0
    var moving = false
    var lift = 0.0 // 0 = posada, 1 = altura de vuelo
    var facingRight = Random.nextBoolean()
    var restFor = 1.0 + Random.nextDouble() * 4
    var nextTurnIn = 2.0 + Random.nextDouble() * 4
    var sleepT = 0.0
    var saturation = 1.0
    var reactT = -1.0 // segundos de reacción al toque, <0 = sin reaccionar
    var bounceT = -1.0

    /** Charco al que va (o en el que se está bañando) y cuánto lleva bañándose, <0 = no se baña. */
    var puddleId: Long? = null
    var bathT = -1.0

    /**
     * Segundos que le quedan sin volver a un charco tras bañarse: su aseo tarda algún fotograma en
     * llegar a la escena y, mientras, parecería que aún quiere bañarse.
     */
    var bathCooldown = 0.0

    /** Truco que está haciendo (con 3 corazones o más) y cuánto lleva, <0 = ninguno. */
    var trick = Trick.Flip
    var trickT = -1.0

    /** Va al punto del suelo que ha tocado el jugador (al posarse, se queda más rato). */
    var sent = false

    /** Comida del suelo a la que va (o que está comiendo) y dónde está. */
    var foodId: Long? = null
    var foodX = 0.0
    var eatT = -1.0 // segundos picoteando, <0 = no está comiendo
    val hearts = mutableListOf<Heart>()
    var rect = Rect.Zero

    /** Altura en pantalla del suelo bajo ella en el último frame (aunque vuele). */
    var groundY = 0f

    class Heart(var age: Double = 0.0)

    /** Zona donde se repinta la hierba de delante: algo más ancha que el sprite (el rebote la ensancha hasta un 18 %). */
    fun grassRect() = rect.let { Rect(it.left - it.width * 0.12f, it.top, it.right + it.width * 0.12f, it.bottom + 2f) }

    /** Squash & stretch: (1.18, .82) -> (.9, 1.12) -> (1, 1) con overshoot. */
    fun bounceScale(): Pair<Float, Float> {
        val t = bounceT
        if (t < 0) return 1f to 1f
        fun lerpPair(a: Pair<Float, Float>, b: Pair<Float, Float>, k: Double) =
            (a.first + (b.first - a.first) * k.toFloat()) to (a.second + (b.second - a.second) * k.toFloat())
        val squash = 1.18f to 0.82f
        val stretch = 0.9f to 1.12f
        return when {
            t < 0.07 -> lerpPair(1f to 1f, squash, t / 0.07)
            t < 0.17 -> lerpPair(squash, stretch, (t - 0.07) / 0.1)
            else -> {
                val k = ((t - 0.17) / 0.18).coerceIn(0.0, 1.0)
                // Asentamiento elástico.
                val e = 1 - kotlin.math.cos(k * kotlin.math.PI * 2.5) * (1 - k)
                lerpPair(stretch, 1f to 1f, e)
            }
        }
    }
}

/** Estado de toda la escena, guiado por frames. Las posiciones x van de 0 a 1 en la zona de paseo. */
private class BiomeSceneState {
    var time = 0.0
    val actors = mutableMapOf<String, Actor>()

    // Medidas del último frame dibujado (ver layout).
    var slotSide = 0f // lado del sprite de un adulto
    var walkLeft = 0f
    var walkWidth = 1f
    var frontY = 0f // suelo más cercano (profundidad 0)
    var backY = 0f // suelo más lejano (profundidad 1) de referencia: el borde del terreno
    var canvasHeight = 1f
    var canvasWidth = 0f

    /**
     * Siguiente posición de la cámara ([offset] px hacia la izquierda) tras [dt] segundos: se acerca
     * con suavidad a la que deja centrada a la mascota [activeId] entre [startPx] y el borde de lo
     * que tapa la derecha ([endPx]), sin pasar de 0 ni de [endPx] (así nunca se ve el final del mundo).
     */
    fun followActive(offset: Float, activeId: String?, startPx: Float, endPx: Float, dt: Double): Float {
        val actor = activeId?.let(actors::get)
        val target = if (actor == null || canvasWidth <= 0f) 0f else {
            val center = (startPx + canvasWidth - endPx) / 2
            (centerXAt(actor.x) - center).coerceIn(0f, endPx)
        }
        val next = offset + (target - offset) * (1 - kotlin.math.exp(-CAMERA_FOLLOW * dt)).toFloat()
        return next.coerceIn(0f, max(0f, endPx))
    }


    /** Centro en pantalla de la plaza de una mascota en la posición [x] (0..1) de la zona de paseo. */
    fun centerXAt(x: Double) = walkLeft + x.toFloat() * walkWidth + slotSide / 2

    /**
     * Altura del suelo a la profundidad [depth] (0 = delante, 1 = al fondo), entre el suelo de
     * delante y el borde del terreno (plano: igual en cualquier x).
     */
    fun groundYAt(depth: Double) = frontY + (backY - frontY) * depth.toFloat()

    /** El suelo de este fotograma, para colocar los elementos del bioma. */
    fun decorGround(size: Size) = DecorGround(size, backY, frontY, slotSide, ::scaleAt)

    /** Si el punto ([x], [y]) del mundo cae en el agua natural del bioma. */
    fun isInWater(decor: DecorImages, x: Float, y: Float): Boolean =
        decor.water?.contains(decorGround(Size(canvasWidth, canvasHeight)), x, y) == true

    /** Escala por perspectiva a la profundidad [depth]: más lejos, más pequeño. */
    fun scaleAt(depth: Double) = (1f - (frontY - backY) * depth.toFloat() / canvasHeight * PERSPECTIVE).coerceAtLeast(0.6f)

    /** Profundidades permitidas (ver BiomeScene). */
    var depthRange: ClosedFloatingPointRange<Double> = 0.0..1.0

    /** Mascotas quietas en un sitio fijo (ver BiomeScene.pinned). */
    var pinned: Map<String, Pair<Double, Double>> = emptyMap()

    /** Si se dibuja el nombre sobre cada mascota (ver BiomeScene). */
    var showNames = true

    /** Techo en píxeles del lienzo (0 = sin techo); lo fija el dibujo en cada frame. */
    var ceilingPx = 0f

    /**
     * Profundidad máxima (dentro de [depthRange]) a la que una mascota posada queda entera por
     * debajo del techo: en pantallas altas el suelo del fondo sube tanto que, posada al fondo, ya
     * pasaría bajo el HUD.
     */
    private fun maxDepthUnderCeiling(): Double {
        val end = depthRange.endInclusive
        if (ceilingPx <= 0f || canvasHeight <= 1f) return end
        var d = end
        // De atrás adelante, hasta que la cabeza quede por debajo del techo.
        while (d > depthRange.start) {
            val top = groundYAt(d) - slotSide * scaleAt(d)
            if (top >= ceilingPx) return d
            d -= 0.01
        }
        return depthRange.start
    }

    /** Profundidad al azar dentro de [depthRange] (y bajo el techo). */
    private fun randomDepth(): Double {
        val end = maxDepthUnderCeiling()
        return depthRange.start + Random.nextDouble() * (end - depthRange.start)
    }

    /** Distancia mínima (en fracción de la zona de paseo) entre dos mascotas posadas. */
    var gap = 0.15

    /**
     * Medidas de este frame. [terrainSolid] es la altura (fracción de una imagen de
     * [imageWidth] x [imageHeight]) donde empieza el suelo continuo; se lleva a la pantalla con
     * el mismo recorte con el que se dibuja el fondo, y es el límite del fondo: no lo pisan.
     */
    fun layout(
        size: Size,
        startInset: Float,
        endInset: Float,
        terrainSolid: Float,
        imageWidth: Int,
        imageHeight: Int,
    ) {
        val raw = min(size.width * 0.3f, size.height * 0.24f)
        slotSide = raw
        val margin = slotSide * 0.1f
        walkLeft = startInset + margin
        walkWidth = max(1f, size.width - startInset - endInset - 2 * margin - slotSide)
        canvasHeight = size.height
        canvasWidth = size.width
        frontY = size.height * FRONT_GROUND
        val k = max(size.width / imageWidth, size.height / imageHeight)
        val cropTop = (imageHeight - size.height / k) / 2
        val terrainTop = (terrainSolid * imageHeight - cropTop) * k
        backY = min(frontY, terrainTop + size.height * TERRAIN_MARGIN)
        gap = (slotSide * 0.85f / walkWidth).toDouble()
    }

    // Puntero sobre la escena: para dibujar la herramienta que se lleva en la mano.
    var pointer = Offset.Zero
    var pointerVisible = false
    var pointerIsTouch = false

    /** Baños que han empezado (id del charco) y terminado (charco, mascota) en el último frame. */
    val bathsStarted = mutableListOf<Long>()
    val bathsDone = mutableListOf<Pair<Long, String>>()

    /** Posición (x 0..1, profundidad 0..1) del suelo bajo el punto de pantalla [pos]. */
    fun groundSpotAt(pos: Offset): Pair<Double, Double> {
        val x = ((pos.x - walkLeft - slotSide / 2) / walkWidth).toDouble().coerceIn(0.0, 1.0)
        val back = backY
        // Por encima del borde del fondo (el cielo) cae al fondo; por debajo del suelo, delante.
        val depth = if (frontY - back < 1f) 0.0 else ((frontY - pos.y) / (frontY - back)).toDouble().coerceIn(0.0, 1.0)
        return x to depth.coerceIn(depthRange.start, maxDepthUnderCeiling())
    }

    // Aspecto del momento del día, con transición suave al cambiar de franja.
    var look = DayLook.Midday

    /** Dormida: descansa (pose de dormir, sin volar). De noche ya no descansan todas: cada especie duerme a sus horas. */
    fun isResting(pet: PetEntity) = pet.needs.isSleeping

    /**
     * Avanza [dt] segundos. Devuelve la comida que se ha terminado de comer en este frame
     * (id de la comida, id de la mascota).
     */
    fun update(
        dt: Double,
        pets: List<PetEntity>,
        phase: DayPhase,
        foods: List<GroundFood> = emptyList(),
        wantsFood: (PetEntity, Food) -> Boolean = { _, _ -> false },
        puddles: List<GroundPuddle> = emptyList(),
        wantsBath: (PetEntity) -> Boolean = { false },
    ): List<Pair<Long, String>> {
        val eaten = mutableListOf<Pair<Long, String>>()
        val foodIds = foods.map { it.id }.toSet()
        val puddleIds = puddles.map { it.id }.toSet()
        bathsStarted.clear()
        bathsDone.clear()
        time += dt
        val ids = pets.map { it.id }.toSet()
        actors.keys.retainAll(ids)
        for (pet in pets) if (pet.id !in actors) {
            val depth = randomDepth()
            actors[pet.id] = Actor(spawnSpot(depth), depth, Random.nextDouble() * 10)
        }

        look = lerp(look, DayLook.of(phase), (dt * 2.5).coerceIn(0.0, 1.0).toFloat())

        // Posadas por encima del techo (aparecieron antes del primer dibujo, o cambió el tamaño
        // de la pantalla): se adelantan lo justo.
        if (ceilingPx > 0f) {
            for (a in actors.values) if (!a.moving) {
                val max = maxDepthUnderCeiling()
                if (a.depth > max) {
                    a.depth = max
                    a.targetDepth = max
                }
            }
        }

        val ease = (dt * 4).coerceIn(0.0, 1.0)
        for (pet in pets) {
            val a = actors.getValue(pet.id)
            pinned[pet.id]?.let { (x, depth) ->
                a.x = x
                a.target = x
                a.depth = depth
                a.targetDepth = depth
                a.moving = false
                a.restFor = Double.MAX_VALUE
            }
            val asleep = isResting(pet)
            a.sleepT += ((if (asleep) 1.0 else 0.0) - a.sleepT) * ease
            val targetSat = 0.3 + 0.7 * pet.needs.wellbeing.coerceIn(0.0, 1.0)
            a.saturation += (targetSat - a.saturation) * ease
            a.lift += ((if (a.moving) 1.0 else 0.0) - a.lift) * (dt * 5).coerceIn(0.0, 1.0)

            // La comida a la que iba ya no está (se la comió otra o caducó).
            if (a.foodId != null && a.foodId !in foodIds) {
                a.foodId = null
                a.eatT = -1.0
            }
            // Otra llegó antes y ya se la está comiendo: sigue su vuelo y se posa donde pueda.
            if (a.foodId != null && a.eatT < 0 && isBeingEatenByOther(a.foodId!!, a)) a.foodId = null
            // El charco al que iba (o en el que se bañaba) se ha secado.
            if (a.puddleId != null && a.puddleId !in puddleIds) {
                a.puddleId = null
                a.bathT = -1.0
            }
            a.bathCooldown = max(0.0, a.bathCooldown - dt)
            if (a.bathT >= 0) {
                a.bathT += dt
                if (a.bathT >= BATH_DURATION) {
                    a.puddleId?.let { bathsDone += it to pet.id }
                    a.puddleId = null
                    a.bathT = -1.0
                    a.bathCooldown = BATH_COOLDOWN
                    a.restFor = 2.0 + Random.nextDouble() * 3
                }
            } else if (a.eatT >= 0) {
                a.eatT += dt
                if (a.eatT >= EAT_DURATION) {
                    a.foodId?.let { eaten += it to pet.id }
                    a.foodId = null
                    a.eatT = -1.0
                    a.restFor = 2.0 + Random.nextDouble() * 3
                }
            } else if (pet.isEgg) a.moving = false // los huevos no se mueven
            else if (a.moving) fly(a, dt)
            else if (!asleep && a.reactT < 0 && a.trickT >= 0) {
                a.trickT += dt
                if (a.trickT > a.trick.seconds) {
                    a.trickT = -1.0
                    a.restFor = 1.5 + Random.nextDouble() * 2
                }
            } else if (!asleep && a.reactT < 0) {
                a.restFor -= dt
                a.nextTurnIn -= dt
                if (a.nextTurnIn <= 0) {
                    a.nextTurnIn = 2.5 + Random.nextDouble() * 4
                    a.facingRight = !a.facingRight
                }
                if (a.restFor <= 0) {
                    // Con vínculo, a veces hace un truco antes de echar a volar.
                    if (BondRules.hearts(pet.bond) >= BondRules.TRICK_MIN_HEARTS && Random.nextDouble() < BondRules.TRICK_CHANCE) {
                        a.trick = Trick.entries.random()
                        a.trickT = 0.0
                    } else {
                        takeOff(a)
                    }
                }
            }
            // Cualquier otra cosa (volar, comer, bañarse, alegrarse, dormir) corta el truco.
            if (a.moving || a.eatT >= 0 || a.bathT >= 0 || a.reactT >= 0 || asleep) a.trickT = -1.0

            if (a.reactT >= 0) a.reactT += dt
            // La reacción dura lo que su animación (abrir las alas contenta).
            if (a.reactT > BirdAnimation.Cheer.cycleSeconds || asleep) a.reactT = -1.0
            if (a.bounceT >= 0) a.bounceT += dt
            if (a.bounceT > BOUNCE_DURATION) a.bounceT = -1.0
            a.hearts.forEach { it.age += dt }
            a.hearts.removeAll { it.age > HEART_LIFE }
        }

        // Cada mascota libre va a por la comida que quiera más cercana que nadie esté comiendo.
        // Varias pueden ir a por la misma: se la queda la primera que llega.
        val beingEaten = actors.values.filter { it.eatT >= 0 }.mapNotNull { it.foodId }.toSet()
        val available = foods.filter { it.id !in beingEaten }
        if (available.isNotEmpty()) {
            for (pet in pets) {
                if (isResting(pet)) continue
                val a = actors[pet.id]?.takeIf { it.foodId == null && it.eatT < 0 && it.puddleId == null } ?: continue
                val food = available
                    .filter { wantsFood(pet, it.food) }
                    .minByOrNull { abs(it.x - a.x) + abs(it.depth - a.depth) * 0.3 }
                    ?: continue
                goToFood(a, food)
            }
        }

        // Cada mascota libre que quiera bañarse va al charco libre más cercano: uno por charco (las
        // demás esperan a que quede libre).
        if (puddles.isNotEmpty()) {
            val taken = actors.values.mapNotNull { it.puddleId }.toMutableSet()
            for (pet in pets) {
                if (isResting(pet) || !wantsBath(pet)) continue
                val a = actors[pet.id]?.takeIf { it.foodId == null && it.eatT < 0 && it.puddleId == null && it.bathCooldown <= 0 } ?: continue
                val puddle = puddles
                    .filter { it.id !in taken }
                    .minByOrNull { abs(it.x - a.x) + abs(it.depth - a.depth) * 0.3 }
                    ?: continue
                taken += puddle.id
                goToPuddle(a, puddle)
            }
        }
        return eaten
    }

    /**
     * Lleva a [pet] (la seleccionada) volando hasta el punto del **suelo** tocado ([pos]) y se posa allí
     * un rato. Solo si se ha tocado el terreno (no el cielo ni el fondo, por encima de [backY]) y está
     * despierta y sin comer ni bañarse (un huevo no se mueve). Devuelve si va.
     */
    fun goToGround(pet: PetEntity, pos: Offset): Boolean {
        if (pet.isEgg || isResting(pet) || pos.y < backY) return false
        val a = actors[pet.id] ?: return false
        if (a.eatT >= 0 || a.bathT >= 0) return false
        val (x, depth) = groundSpotAt(pos)
        a.foodId = null
        a.puddleId = null
        a.reactT = -1.0
        a.trickT = -1.0
        a.sent = true
        a.target = x
        a.targetDepth = depth
        val flightTime = max(abs(a.target - a.x) / SPEED, 0.5)
        a.depthSpeed = abs(a.targetDepth - a.depth) / flightTime
        startFlight(a)
        if (a.target != a.x) a.facingRight = a.target > a.x
        return true
    }

    /** Vuela hasta el centro del charco [puddle] para bañarse. */
    private fun goToPuddle(a: Actor, puddle: GroundPuddle) {
        a.puddleId = puddle.id
        a.reactT = -1.0
        a.target = puddle.x
        a.targetDepth = puddle.depth
        val flightTime = max(abs(a.target - a.x) / SPEED, 0.5)
        a.depthSpeed = abs(a.targetDepth - a.depth) / flightTime
        startFlight(a)
        if (a.target != a.x) a.facingRight = a.target > a.x
    }

    /** Alguna mascota distinta de [self] ya está comiéndose la comida [foodId]. */
    private fun isBeingEatenByOther(foodId: Long, self: Actor) =
        actors.values.any { it !== self && it.foodId == foodId && it.eatT >= 0 }

    /** Vuela hasta posarse junto a [food] (al lado por el que llega), mirando hacia ella. */
    private fun goToFood(a: Actor, food: GroundFood) {
        val side = if (food.x >= a.x) -1.0 else 1.0
        a.foodId = food.id
        a.foodX = food.x
        a.reactT = -1.0
        a.target = (food.x + side * gap * 0.35).coerceIn(0.0, 1.0)
        a.targetDepth = food.depth
        val flightTime = max(abs(a.target - a.x) / SPEED, 0.5)
        a.depthSpeed = abs(a.targetDepth - a.depth) / flightTime
        startFlight(a)
        a.facingRight = a.target > a.x
    }

    /** Echa a volar hacia el destino ya elegido (si ya volaba, solo cambia de rumbo). */
    private fun startFlight(a: Actor) {
        a.moving = true
    }

    /** Se posa donde está. */
    private fun land(a: Actor) {
        a.moving = false
    }

    /** Elige un destino al azar (suficientemente lejos) y despega. */
    private fun takeOff(a: Actor) {
        var target = Random.nextDouble()
        repeat(5) { if (abs(target - a.x) < gap) target = Random.nextDouble() }
        a.target = target
        // También cambia de profundidad, al ritmo justo para llegar a la vez que en horizontal.
        a.targetDepth = randomDepth()
        val flightTime = max(abs(target - a.x) / SPEED, 0.5)
        a.depthSpeed = abs(a.targetDepth - a.depth) / flightTime
        startFlight(a)
        a.facingRight = target > a.x
    }

    private fun fly(a: Actor, dt: Double) {
        val depthStep = a.depthSpeed * dt
        a.depth = if (abs(a.targetDepth - a.depth) > depthStep) a.depth + sign(a.targetDepth - a.depth) * depthStep else a.targetDepth
        val step = SPEED * dt
        val dir = sign(a.target - a.x)
        if (dir != 0.0) a.facingRight = dir > 0
        if (abs(a.target - a.x) > step) {
            a.x += dir * step
            return
        }
        a.x = a.target
        // Se posa cuando llega también a su profundidad.
        if (a.depth != a.targetDepth) return
        // Si otra llegó antes a su comida, se posa como cualquier otra vez.
        if (a.foodId != null && isBeingEatenByOther(a.foodId!!, a)) a.foodId = null
        // Si venía a bañarse, se posa en medio del charco y empieza a chapotear.
        if (a.puddleId != null) {
            land(a)
            a.bathT = 0.0
            bathsStarted += a.puddleId!!
            return
        }
        // Si venía a por comida, se posa a su lado aunque haya otra cerca, y empieza a picotear.
        if (a.foodId != null) {
            land(a)
            a.facingRight = a.foodX > a.x
            a.eatT = 0.0
            return
        }
        // Al posarse no puede quedar encima de otra: sigue de largo o se da la vuelta.
        if (!isFree(a.x, a.depth, a)) {
            val spot = freeSpotFrom(a.x, a.depth, if (dir == 0.0) 1.0 else dir, a)
            if (spot != null) {
                a.target = spot
                return
            }
        }
        land(a)
        // Si la llevó el jugador, se queda más rato donde la dejó.
        a.restFor = if (a.sent) 10.0 + Random.nextDouble() * 5 else 3.0 + Random.nextDouble() * 5
        a.sent = false
    }

    /** Nadie posado cerca de ([x], [depth]): ni en horizontal ni en profundidad. */
    private fun isFree(x: Double, depth: Double, self: Actor?) =
        actors.values.none { it !== self && !it.moving && abs(it.x - x) < gap && abs(it.depth - depth) < DEPTH_GAP }

    /** Primer hueco libre (a la profundidad [depth]) avanzando en [dir]; si no hay, el primero en sentido contrario. */
    private fun freeSpotFrom(from: Double, depth: Double, dir: Double, self: Actor?): Double? {
        for (d in listOf(dir, -dir)) {
            var k = 1
            while (true) {
                val c = from + d * k * gap * 0.5
                if (c < 0.0 || c > 1.0) break
                if (isFree(c, depth, self)) return c
                k++
            }
        }
        return null
    }

    private fun spawnSpot(depth: Double): Double {
        repeat(30) {
            val c = Random.nextDouble()
            if (isFree(c, depth, null)) return c
        }
        return Random.nextDouble()
    }

    /** Mascota bajo [pos]: si se solapan varias, la más cercana (es la que se ve delante). */
    @Suppress("UNUSED_PARAMETER")
    fun petAt(pos: Offset, activeId: String?): String? =
        actors.entries.filter { it.value.rect.contains(pos) }.minByOrNull { it.value.depth }?.key

    fun onTapped(id: String, pets: List<PetEntity>) {
        val a = actors[id] ?: return
        a.bounceT = 0.0
        val pet = pets.firstOrNull { it.id == id } ?: return
        // Tocarla la selecciona (rebota y, despierta y sin descansar, abre las alas); ya no sube el ánimo.
        if (!isResting(pet)) a.reactT = 0.0
    }

    /** Lo último que se ha visto de [celebrate] (por id). */
    private val celebrated = mutableMapOf<String, Int>()

    /**
     * Las mascotas cuya cuenta de [counts] ha subido desde la última vez se alegran: abren las alas,
     * rebotan y les salen corazones (al cumplir una petición o un deseo).
     */
    fun celebrate(counts: Map<String, Int>) {
        for ((id, count) in counts) {
            val seen = celebrated[id]
            celebrated[id] = count
            if (seen == null || count <= seen) continue
            val a = actors[id] ?: continue
            a.reactT = 0.0
            a.bounceT = 0.0
            repeat(3) { a.hearts += Actor.Heart(age = -it * 0.25) }
        }
    }

    companion object {
        const val SPEED = 0.16 // fracción de la zona de paseo por segundo
        const val BOUNCE_DURATION = 0.35
        const val HEART_LIFE = 0.9

        /** Segundos que dura un baño en el charco; los últimos [BATH_SHAKE], sacudiéndose. */
        const val BATH_DURATION = 2.6
        const val BATH_SHAKE = 0.6

        /** Ver Actor.bathCooldown. */
        const val BATH_COOLDOWN = 2.0
        const val EAT_DURATION = 1.6 // segundos picoteando antes de acabarse la comida
    }
}

// Salpicaduras de barro en la rejilla de diseño de 64 unidades del frame (pose de pie).
private val DirtSplats = listOf(28 to 40, 36 to 37, 22 to 31, 32 to 45, 41 to 47, 24 to 44, 17 to 27, 45 to 53)
private val SplatShape = listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1, 2 to 1, 3 to 1, 1 to 2, 2 to 2, 3 to 2)
private val SplatCore = listOf(1 to 1, 2 to 1, 2 to 2)

/**
 * La cuenta atrás que va encima de [pet] en [now] (el huevo, lo que tarda en abrirse; el polluelo, en crecer) y
 * si además le falta comer (GrowthRules.hasEaten); null, si no espera nada. Al polluelo con la especie ya decidida no
 * se le escribe que le falta comer: lo pide en su bocadillo, con la comida concreta (GrowthRules.requestedMeal).
 */
private fun waitLabel(pet: PetEntity, now: Long): Pair<String, Boolean>? {
    if (pet.isEgg) return "Se abre en ${formatDuration((pet.hatchesAt ?: now) - now)}" to false
    if (!pet.species.isChick) return null
    val left = GrowthRules.remainingMs(pet, now)
    return when {
        GrowthRules.hasEaten(pet) -> "Crece en ${formatDuration(left)}" to false
        GrowthRules.awaitsKnownMeal(pet) -> if (left > 0) "Crece en ${formatDuration(left)}" to false else null
        left > 0 -> "Crece en ${formatDuration(left)}, si come" to true
        else -> "¡Solo le falta comer!" to true
    }
}

/** Un huevo en su nido: quieto, y en su última hora se balancea porque va a eclosionar. */
private fun DrawScope.drawEgg(state: BiomeSceneState, a: Actor, pet: PetEntity, image: ImageBitmap, now: Long) {
    val side = state.slotSide * 0.55f * state.scaleAt(a.depth)
    val groundY = state.groundYAt(a.depth)
    a.groundY = groundY
    val slotLeft = state.walkLeft + a.x.toFloat() * state.walkWidth
    val left = slotLeft + (state.slotSide - side) / 2
    val topY = groundY - side
    a.rect = Rect(left, topY, left + side, topY + side)
    val remaining = pet.hatchesAt!! - now
    val wobble = if (remaining < 3_600_000L) sin((state.time + a.phase) * 9).toFloat() * 7f else 0f
    rotate(wobble, pivot = Offset(left + side / 2, groundY)) {
        drawImage(
            image,
            dstOffset = IntOffset(left.roundToInt(), topY.roundToInt()),
            dstSize = IntSize(side.roundToInt(), side.roundToInt()),
        )
    }
}

private fun DrawScope.drawActor(state: BiomeSceneState, a: Actor, pet: PetEntity, sheet: ImageBitmap, reflection: Boolean = false) {
    // Los sprites son de alta resolución: se escalan libremente con suavizado.
    // Más lejos (al fondo), más pequeño y más arriba en la pantalla.
    val perspective = state.scaleAt(a.depth)
    val side = state.slotSide * pet.species.spriteScale * perspective
    val slotLeft = state.walkLeft + a.x.toFloat() * state.walkWidth
    // Truco en marcha (con 3 corazones): salto, desplazamiento, giro y volteo del sprite.
    val pose = when {
        a.bathT >= 0 -> bathPose(a.bathT)
        a.trickT >= 0 -> a.trick.pose(a.trickT, a.facingRight)
        else -> TrickPose.None
    }
    val left = slotLeft + (state.slotSide - side) / 2 + pose.dx * side
    val groundY = state.groundYAt(a.depth)
    if (!reflection) a.groundY = groundY
    val flap = if (a.lift > 0.01) sin((state.time + a.phase) * 9).toFloat() * side * 0.03f else 0f
    var liftPx = (a.lift.toFloat() * state.slotSide * perspective * 0.35f) + flap * a.lift.toFloat()
    if (state.ceilingPx > 0f) {
        // Con techo, no sube más allá (el techo ya deja sitio para el nombre, si se dibuja).
        liftPx = liftPx.coerceAtMost(max(0f, groundY - side - state.ceilingPx))
    }
    liftPx += pose.lift * side
    val topY = groundY - side - liftPx
    if (!reflection) a.rect = Rect(left, topY, left + side, topY + side)

    // Sombra en el suelo (más pequeña cuanto más alto vuela); el reflejo no la lleva.
    val shadow = side * (0.6f - 0.25f * a.lift.toFloat())
    if (!reflection) drawOval(Color(0x26000000), Offset(left + side / 2 - shadow / 2, groundY - side * 0.04f), Size(shadow, side * 0.08f))

    val asleep = state.isResting(pet)
    val t = state.time + a.phase
    val animation = when {
        // Volando: de perfil, hacia donde va.
        a.lift > 0.05 -> BirdAnimation.flySideways(a.facingRight)
        // Comiendo: agachada mirando al suelo (y picotea, ver abajo).
        a.eatT >= 0 -> BirdAnimation.Peck
        // Bañándose: aletea chapoteando y al final se sacude de pie.
        a.bathT >= 0 -> if (a.bathT < BiomeSceneState.BATH_DURATION - BiomeSceneState.BATH_SHAKE) BirdAnimation.Cheer else BirdAnimation.Idle
        // Al tocarla, abre las alas contenta.
        a.reactT >= 0 -> BirdAnimation.Cheer
        // Haciendo un truco: con las alas abiertas (o de pie, según el truco).
        a.trickT >= 0 -> a.trick.animation
        // Dormida: tumbada, muy lento. De noche despierta: sentada, descansando.
        pet.needs.isSleeping -> BirdAnimation.Sleep
        asleep -> BirdAnimation.Rest
        else -> BirdAnimation.Idle
    }
    val frame = when (animation) {
        BirdAnimation.Cheer -> when {
            // Chapoteando: las alas arriba y abajo, deprisa.
            a.bathT >= 0 -> animation.loopFrame(a.bathT * 2)
            a.trickT >= 0 -> a.trick.frame(a.trickT)
            else -> animation.onceFrame(a.reactT)
        }
        BirdAnimation.Peck -> animation.loopFrame(a.eatT)
        else -> animation.loopFrame(t)
    }
    val (col, row) = animation.cell(frame)
    // Las vistas de lado se reflejan para mirar hacia donde va; las de frente, no.
    val flip = animation.flipFor(a.facingRight)

    // Respiración idle: más lenta y profunda mientras duerme.
    val speed = 2.2 - a.sleepT * 1.2
    val amount = (0.02 + a.sleepT * 0.02) * (1 - a.lift)
    val b = (sin(t * speed) * amount).toFloat()
    val (bx, by) = a.bounceScale()
    // Desaturado si está mal (el filtro del momento del día solo cae sobre el cielo).
    val filter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(a.saturation.toFloat()) })
    val pivot = Offset(left + side / 2, topY + side)
    val dirtiness = ((60 - pet.needs.hygiene) / 60).coerceIn(0.0, 1.0)

    // Comiendo: picotea inclinándose hacia delante (hacia donde mira) a golpes.
    val peck = if (a.eatT >= 0) (max(0.0, sin(a.eatT * 2 * kotlin.math.PI * 2.2)) * 24).toFloat() else 0f
    val center = Offset(left + side / 2, topY + side / 2)
    rotate(pose.rotation, if (pose.aroundCenter) center else pivot) {
    scale(pose.scaleX, 1f, center) {
    rotate(if (a.facingRight) peck else -peck, pivot) {
    scale(bx * (1 + b), by * (1 - b), pivot) {
        val bounds = Rect(left, topY, left + side, topY + side)
        drawIntoCanvas { it.saveLayer(bounds, Paint()) }
        drawSpriteFrame(sheet, BirdSheet.FRAME_SIZE, col, row, Offset(left, topY), side, flipX = flip, colorFilter = filter, filterQuality = BirdSheet.FILTER)
        if (dirtiness > 0) {
            // SrcAtop: la suciedad solo cae sobre los píxeles del propio pájaro.
            val texel = side / BirdSheet.DESIGN_GRID
            val alpha = (0.55 + dirtiness * 0.4).toFloat()
            val count = ceil(dirtiness * DirtSplats.size).toInt()
            fun splat(points: List<Pair<Int, Int>>, color: Color, sx: Int, sy: Int) {
                for ((dx, dy) in points) {
                    var x = (sx + dx) * texel
                    if (flip) x = side - x - texel
                    drawRect(color.copy(alpha = alpha), Offset(left + x, topY + (sy + dy) * texel), Size(texel, texel), blendMode = BlendMode.SrcAtop)
                }
            }
            for (i in 0 until count) {
                val (sx, sy) = DirtSplats[i]
                splat(SplatShape, Color(0xFF8A5E34), sx, sy)
                splat(SplatCore, Color(0xFF5A3A1E), sx, sy)
            }
        }
        drawIntoCanvas { it.restore() }
    }
    }
    }
    }
}

/** Cómo se mueve el sprite en un instante de un truco (en lados del sprite y grados). */
private class TrickPose(
    val lift: Float = 0f,
    val dx: Float = 0f,
    val rotation: Float = 0f,
    /** Si gira alrededor del centro del cuerpo (la voltereta) o de las patas (el balanceo). */
    val aroundCenter: Boolean = false,
    /** Ancho del sprite: al cruzar 0 se ve reflejado, como si se diera la vuelta. */
    val scaleX: Float = 1f,
) {
    companion object {
        val None = TrickPose()
    }
}

/**
 * Trucos (con [BondRules.TRICK_MIN_HEARTS] corazones): los mismos para todas las especies y hechos
 * solo moviendo los fotogramas de siempre (sin dibujos nuevos). Duran [seconds] y usan [animation].
 */
private enum class Trick(val seconds: Double, val animation: BirdAnimation) {
    /** Voltereta: salta, da una vuelta entera en el aire hacia donde mira y cae. */
    Flip(1.0, BirdAnimation.Cheer),

    /** Giro: se da la vuelta sobre sí misma dos veces, con un saltito en cada una. */
    Spin(0.9, BirdAnimation.Idle),

    /** Bailecito: saltitos de lado a lado, balanceándose, con las alas abiertas. */
    Dance(1.6, BirdAnimation.Cheer),
    ;

    /** Fotograma de [animation] a los [t] segundos. */
    fun frame(t: Double): Int = when (this) {
        Flip -> animation.onceFrame(t / seconds * animation.cycleSeconds)
        else -> animation.loopFrame(t)
    }

    fun pose(t: Double, facingRight: Boolean): TrickPose {
        val k = (t / seconds).coerceIn(0.0, 1.0)
        val dir = if (facingRight) 1f else -1f
        return when (this) {
            Flip -> {
                // La vuelta, en la parte alta del salto (suavizada al empezar y al acabar).
                val r = ((k - 0.15) / 0.7).coerceIn(0.0, 1.0)
                val turn = r * r * (3 - 2 * r)
                TrickPose(lift = (sin(PI * k) * 0.6).toFloat(), rotation = (360 * turn).toFloat() * dir, aroundCenter = true)
            }
            Spin -> TrickPose(
                lift = (abs(sin(2 * PI * 2 * k)) * 0.08).toFloat(),
                scaleX = cos(2 * PI * 2 * k).toFloat(),
            )
            Dance -> TrickPose(
                lift = (abs(sin(2 * PI * 4 * k)) * 0.1).toFloat(),
                dx = (sin(2 * PI * 2 * k) * 0.12).toFloat(),
                rotation = (-sin(2 * PI * 2 * k) * 12).toFloat(),
            )
        }
    }
}

/** Comida en el suelo: cae desde un poco más arriba al dejarla y se desvanece al caducar. */
private fun DrawScope.drawGroundFood(state: BiomeSceneState, food: GroundFood, image: ImageBitmap, now: Long) {
    val age = (now - food.droppedAt).coerceAtLeast(0L)
    val side = state.slotSide * 0.3f * state.scaleAt(food.depth)
    val groundY = state.groundYAt(food.depth)
    val fall = (1f - (age / 250f).coerceAtMost(1f)).let { it * it } * side * 1.5f
    val left = state.centerXAt(food.x) - side / 2
    val top = groundY - side * 0.85f - fall
    val remaining = GameRules.GROUND_FOOD_LIFETIME_MS - age
    val alpha = (remaining / 2_000f).coerceIn(0f, 1f) // los dos últimos segundos se desvanece
    drawOval(Color(0x33000000).copy(alpha = 0.2f * alpha), Offset(left + side * 0.1f, groundY - side * 0.08f), Size(side * 0.8f, side * 0.16f))
    drawImage(
        image,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(side.roundToInt(), side.roundToInt()),
        alpha = alpha,
        filterQuality = FilterQuality.Medium,
    )
}

/**
 * Gotas del baño: mientras chapotea saltan del charco en arco a los dos lados; al sacudirse salen
 * despedidas del cuerpo hacia los lados.
 */
private fun DrawScope.drawBathSplash(state: BiomeSceneState, a: Actor) {
    if (a.bathT < 0) return
    val r = a.rect
    val drop = 6.dp.toPx() * state.scaleAt(a.depth)
    // Cada gota: borde azul y centro claro, para que se vea tanto sobre el agua como sobre la hierba.
    fun drop(x: Float, y: Float, w: Float, h: Float, alpha: Float) {
        drawOval(Color(0xFF3E8FC8).copy(alpha = alpha), Offset(x - w / 2, y - h / 2), Size(w, h))
        drawOval(Color(0xFFE8F7FF).copy(alpha = alpha), Offset(x - w * 0.3f, y - h * 0.3f), Size(w * 0.6f, h * 0.6f))
    }
    val shakeFrom = BiomeSceneState.BATH_DURATION - BiomeSceneState.BATH_SHAKE
    if (a.bathT < shakeFrom) {
        for (i in 0 until 14) {
            // Cada gota repite su arco a su ritmo, desfasada de las demás.
            val period = 0.45 + (i % 4) * 0.07
            val k = ((a.bathT / period + i * 0.37) % 1.0).toFloat()
            val dir = if (i % 2 == 0) 1f else -1f
            val spread = 0.25f + (i * 0.29f) % 0.35f
            val x = r.center.x + dir * r.width * (0.12f + spread * k)
            val y = a.groundY - r.height * (0.15f + 0.3f * (i % 3) / 2f) * sin(PI * k).toFloat()
            drop(x, y, drop, drop * 1.3f, 0.95f * (1f - k * 0.6f))
        }
    } else {
        val k = ((a.bathT - shakeFrom) / BiomeSceneState.BATH_SHAKE).toFloat()
        for (i in 0 until 10) {
            val dir = if (i % 2 == 0) 1f else -1f
            val height = 0.3f + (i * 0.17f) % 0.45f
            val x = r.center.x + dir * r.width * (0.2f + 0.55f * k * (0.7f + (i % 3) * 0.15f))
            val y = r.top + r.height * height + r.height * 0.25f * k * k
            drop(x, y, drop * 1.3f, drop, 1f - k)
        }
    }
}

/**
 * Cómo se mueve en el baño a los [t] segundos: chapoteando se hunde un poco y se balancea; al final
 * se sacude de lado a lado muy deprisa.
 */
private fun bathPose(t: Double): TrickPose {
    val shakeFrom = BiomeSceneState.BATH_DURATION - BiomeSceneState.BATH_SHAKE
    return if (t < shakeFrom) {
        TrickPose(lift = (-0.05 + abs(sin(t * 9)) * 0.04).toFloat(), rotation = (sin(t * 7) * 7).toFloat())
    } else {
        val k = (t - shakeFrom) / BiomeSceneState.BATH_SHAKE
        TrickPose(rotation = (sin(k * PI * 8) * 12 * (1 - k)).toFloat(), aroundCenter = true)
    }
}

private fun DrawScope.drawHearts(a: Actor) {
    for (heart in a.hearts) {
        // Los que aún esperan su turno (edad negativa) no se ven.
        if (heart.age < 0) continue
        val k = (heart.age / BiomeSceneState.HEART_LIFE).toFloat()
        val s = 26f * density / 2
        translate(a.rect.center.x - s / 2, a.rect.top - 70f * density / 2 * k - s / 2) {
            val path = Path().apply {
                moveTo(s / 2, s * 0.9f)
                cubicTo(-s * 0.1f, s * 0.45f, s * 0.2f, -s * 0.1f, s / 2, s * 0.28f)
                cubicTo(s * 0.8f, -s * 0.1f, s * 1.1f, s * 0.45f, s / 2, s * 0.9f)
                close()
            }
            drawPath(path, Color(0xFFFF4F79).copy(alpha = 1 - k))
        }
    }
}

private fun DrawScope.drawZzz(textMeasurer: TextMeasurer, state: BiomeSceneState, a: Actor) {
    if (a.sleepT <= 0.5) return
    val side = a.rect.width
    for (i in 0 until 3) {
        val phase = ((state.time * 0.5 + i / 3.0) % 1.0).toFloat()
        drawText(
            textMeasurer, "z",
            topLeft = Offset(a.rect.left + side * (0.7f + phase * 0.25f), a.rect.top + side * 0.15f - phase * side * 0.4f),
            style = TextStyle(color = Color.White, fontSize = (side * 0.18f / density).sp, fontWeight = FontWeight.ExtraBold),
        )
    }
}

/** Lo que ocupa el nombre (con el escudo de la seleccionada, el más grande) por encima del frame de la mascota. */
private val NAME_ROOM = 36.dp

/**
 * Encima de cada mascota: el escudo de su rareza ([shield]) con su nivel dentro ([level]; null, sin
 * número) y, a su lado, el nombre. Los de la seleccionada ([active]) se ven algo más grandes (y el
 * nombre en dorado). Bien cuidada ([heart]): un corazón brillante tras el nombre.
 */
private fun DrawScope.drawName(
    textMeasurer: TextMeasurer, a: Actor, name: String, active: Boolean, heart: Boolean = false,
    shield: ImageBitmap? = null, level: Int? = null,
) {
    val style = TextStyle(
        color = if (active) Color(0xFFFFE066) else Color.White,
        fontSize = if (active) 16.sp else 13.sp,
        fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
    )
    val layout = textMeasurer.measure(name, style)
    val shieldSize = (if (active) 30.dp else 23.dp).toPx()
    val gap = if (shield != null) 3.dp.toPx() else 0f
    val shieldWidth = if (shield != null) shieldSize else 0f
    val rowHeight = max(layout.size.height.toFloat(), if (shield != null) shieldSize else 0f)
    val left = a.rect.center.x - (shieldWidth + gap + layout.size.width) / 2
    // El polluelo es pequeño: la etiqueta va pegada a su cabeza, no en lo alto del frame.
    val top = a.rect.top + a.rect.height * 0.15f - rowHeight - 6.dp.toPx()
    if (shield != null) {
        val size = IntSize(shieldSize.roundToInt(), shieldSize.roundToInt())
        drawImage(
            shield, srcSize = IntSize(shield.width, shield.height),
            dstOffset = IntOffset(left.roundToInt(), (top + (rowHeight - shieldSize) / 2).roundToInt()), dstSize = size,
            filterQuality = FilterQuality.Medium,
        )
        if (level != null) {
            val numberStyle = TextStyle(color = Color.White, fontSize = if (active) 13.sp else 10.sp, fontWeight = FontWeight.ExtraBold)
            val number = textMeasurer.measure("$level", numberStyle)
            val nx = left + (shieldSize - number.size.width) / 2
            val ny = top + (rowHeight - number.size.height) / 2 - shieldSize * 0.05f
            // Contorno oscuro alrededor del número, para que se lea sobre cualquier escudo.
            val o = 1.2.dp.toPx()
            for ((dx, dy) in listOf(-o to 0f, o to 0f, 0f to -o, 0f to o, -o to -o, o to o, -o to o, o to -o)) {
                drawText(textMeasurer, "$level", Offset(nx + dx, ny + dy), numberStyle.copy(color = Color(0xFF2A1A10)))
            }
            drawText(textMeasurer, "$level", Offset(nx, ny), numberStyle)
        }
    }
    val x = left + shieldWidth + gap
    val y = top + (rowHeight - layout.size.height) / 2
    drawText(textMeasurer, name, Offset(x + 1.5f, y + 1.5f), style.copy(color = Color(0xAA000000)))
    drawText(textMeasurer, name, Offset(x, y), style)
    // Bien cuidada: un corazón brillante junto al nombre.
    if (heart) {
        val s = 14.dp.toPx()
        val hx = x + layout.size.width + 3.dp.toPx()
        val hy = y + (layout.size.height - s) / 2
        drawHeart(Offset(hx + 1f, hy + 1.5f), s, Color(0xAA000000))
        drawHeart(Offset(hx, hy), s, Color(0xFFFF4F79))
        drawHeart(Offset(hx + s * 0.22f, hy + s * 0.18f), s * 0.3f, Color(0xCCFFFFFF))
    }
}

/**
 * La cuenta atrás [text] de un huevo o un polluelo con su [icon], encima de él (y de su nombre, con [nameRoom]):
 * con el mismo aspecto que la franja del tutorial (TutorialBanner).
 */
private fun DrawScope.drawCountdown(textMeasurer: TextMeasurer, a: Actor, icon: ImageBitmap, text: String, nameRoom: Boolean) {
    if (a.rect.isEmpty) return
    val layout = textMeasurer.measure(text, GameUi.text(15.sp))
    val pad = 9.dp.toPx()
    val gap = 6.dp.toPx()
    val iconSide = 24.dp.toPx()
    val plate = Size(iconSide + gap + layout.size.width + pad * 2, max(iconSide, layout.size.height.toFloat()) + 8.dp.toPx())
    val bottom = a.rect.top + a.rect.height * 0.15f - (if (nameRoom) NAME_ROOM + 2.dp else 6.dp).toPx()
    val topLeft = Offset(a.rect.center.x - plate.width / 2, bottom - plate.height)
    val corner = CornerRadius(12.dp.toPx())
    drawRoundRect(GameUi.Surface, topLeft, plate, corner)
    drawRoundRect(GameUi.Gold, topLeft, plate, corner, style = Stroke(2.dp.toPx()))
    drawImage(
        icon, srcSize = IntSize(icon.width, icon.height),
        dstOffset = IntOffset((topLeft.x + pad).roundToInt(), (topLeft.y + (plate.height - iconSide) / 2).roundToInt()),
        dstSize = IntSize(iconSide.roundToInt(), iconSide.roundToInt()), filterQuality = FilterQuality.Medium,
    )
    drawText(layout, topLeft = Offset(topLeft.x + pad + iconSide + gap, topLeft.y + (plate.height - layout.size.height) / 2))
}

/** Un corazón de lado [s] con la esquina de arriba a la izquierda en [topLeft]. */
private fun DrawScope.drawHeart(topLeft: Offset, s: Float, color: Color) {
    translate(topLeft.x, topLeft.y) {
        val path = Path().apply {
            moveTo(s / 2, s * 0.9f)
            cubicTo(-s * 0.1f, s * 0.45f, s * 0.2f, -s * 0.1f, s / 2, s * 0.28f)
            cubicTo(s * 0.8f, -s * 0.1f, s * 1.1f, s * 0.45f, s / 2, s * 0.9f)
            close()
        }
        drawPath(path, color)
    }
}

/** Iconos de los bocadillos que no son comida (ver CareRequest.icon). */
private val BubbleIcons = listOf(GameIcon.Feed, GameIcon.Sleep, GameIcon.Wash, GameIcon.Decoy, GameIcon.Combat, GameIcon.Social)

/**
 * El bocadillo de lo que pide [a] ([request]), por encima de su cabeza (y de su nombre, si se dibuja:
 * [nameRoom]), con un leve vaivén. El borde dice la urgencia de una necesidad (blanco, ámbar o rojo);
 * los deseos van en dorado.
 */
private fun DrawScope.drawBubble(state: BiomeSceneState, a: Actor, request: CareRequest, icon: ImageBitmap, nameRoom: Boolean, countdown: Boolean) {
    if (a.rect.isEmpty) return
    val r = 19.dp.toPx()
    val bob = sin(state.time * 2.4 + a.phase).toFloat() * 2.dp.toPx()
    val cx = a.rect.center.x + a.rect.width * 0.18f
    val bottom = a.rect.top + a.rect.height * 0.15f - (if (nameRoom) NAME_ROOM.toPx() else 0f) - (if (countdown) 44.dp else 6.dp).toPx() + bob
    val cy = bottom - r
    val (fill, edge) = when (request) {
        is CareRequest.Wish -> Color(0xFFFFF4C9) to Color(0xFFE0A21A)
        is CareRequest.Need -> when (request.urgency) {
            RequestUrgency.mild -> Color(0xFFFFFFFF) to Color(0xFF3A2416)
            RequestUrgency.high -> Color(0xFFFFE7B8) to Color(0xFFF29A1F)
            RequestUrgency.critical -> Color(0xFFFFD3CC) to Color(0xFFE5484D)
        }
    }
    // El rabito, apuntando a la mascota.
    val tail = Path().apply {
        moveTo(cx - r * 0.35f, cy + r * 0.75f)
        lineTo(cx - r * 0.55f, cy + r * 1.45f)
        lineTo(cx + r * 0.1f, cy + r * 0.9f)
        close()
    }
    drawCircle(Color(0x55000000), r, Offset(cx + 1.5f, cy + 2f))
    drawPath(tail, edge)
    drawCircle(edge, r, Offset(cx, cy))
    drawCircle(fill, r - 2.5.dp.toPx(), Offset(cx, cy))
    val side = (r * 1.25f).roundToInt()
    drawImage(
        icon,
        dstOffset = IntOffset((cx - side / 2f).roundToInt(), (cy - side / 2f).roundToInt()),
        dstSize = IntSize(side, side),
        filterQuality = FilterQuality.Medium,
    )
}

/**
 * Dibuja [image] cubriendo todo el lienzo (recortando lo que sobre, centrado), con el aspecto
 * [look] del momento del día (matriz de color + degradado de cielo). Para las miniaturas.
 */
fun DrawScope.drawBiomeBackdrop(image: ImageBitmap, look: DayLook = DayLook.Midday) {
    drawBackdropLayer(image, look)
    drawDayGradient(look)
}

/** Carga las capas de [biome], con su viento. */
@Composable
internal fun rememberBackdropLayers(biome: Biome): BackdropLayers {
    val terrain = imageResource(BiomeTerrain)
    // Dónde empieza el suelo continuo de la capa de terreno (se mide una vez por imagen).
    val solid = remember(terrain) { solidRowFraction(terrain) }
    val windMap = imageResource(BiomeWind)
    val wind = remember(terrain, windMap) { createWindPainter(terrain, windMap) }
    val background = imageResource(biome.backgroundLayers.background)
    // Los fondos en los que no se mueve nada no tienen mapa.
    val backMap = biome.backgroundLayers.wind?.let { imageResource(it) }
    val backWind = remember(background, backMap) { backMap?.let { createWindPainter(background, it, water = true) } }
    return BackdropLayers(imageResource(BiomeSky), background, terrain, solid, wind, backWind)
}

/** El suelo de una escena quieta sin mascotas (la vista previa de los elementos), con las medidas de BiomeSceneState.layout. */
internal fun DrawScope.previewGround(layers: BackdropLayers): DecorGround {
    val state = BiomeSceneState()
    state.layout(size, 0f, 0f, layers.terrainSolid, layers.terrain.width, layers.terrain.height)
    return state.decorGround(size)
}

/** Imágenes de un fondo por capas (ver BiomeLayers), de atrás adelante. */
class BackdropLayers(
    val sky: ImageBitmap,
    val background: ImageBitmap,
    val terrain: ImageBitmap,
    /** Altura (fracción de [terrain]) donde empieza el suelo continuo (ver [solidRowFraction]). */
    val terrainSolid: Float,
    /** Viento sobre la hierba del terreno; null = terreno quieto (sin shaders en la plataforma). */
    val wind: WindPainter? = null,
    /** Viento del fondo (árboles que se mecen, juncos que ondean, agua que se riza); null = quieto. */
    val backgroundWind: WindPainter? = null,
)

/**
 * Repinta, dentro de [rect] (sobre una mascota o un charco recién dibujados), la hierba del
 * terreno que nace por delante de su suelo ([groundY]) y sobresale por encima: así la tapan las
 * briznas que tiene delante (con el mismo vaivén del viento). [crop] es el recorte con el que se
 * dibuja el terreno.
 */
private fun DrawScope.drawGrassInFront(wind: WindPainter, crop: IntRect, time: Double, rect: Rect, groundY: Float) {
    if (rect.isEmpty) return
    val srcPerDst = crop.width.toFloat() / size.width
    val groundInImage = crop.top + groundY * srcPerDst
    drawRect(
        wind.brush(crop.left.toFloat(), crop.top.toFloat(), srcPerDst, time.toFloat(), grassFrontOf = groundInImage),
        topLeft = rect.topLeft,
        size = rect.size,
    )
}

/**
 * Primera fila (fracción de la altura) en la que [image] es casi del todo opaca: donde empieza
 * el suelo continuo de una capa de terreno, por debajo de las puntas de hierba.
 */
fun solidRowFraction(image: ImageBitmap): Float {
    val pixels = image.toPixelMap()
    val columns = (0 until image.width step 8).toList()
    for (y in 0 until image.height) {
        val opaque = columns.count { pixels[it, y].alpha > 0.8f }
        if (opaque >= columns.size * 0.98) return y.toFloat() / image.height
    }
    return 1f
}

/** Segundos que tarda el cielo en recorrer su propio ancho: las nubes avanzan sin parar. */
private const val SKY_LOOP_S = 240.0

/**
 * Dibuja un fondo por capas según [time] (segundos de escena): el cielo avanza sin parar en
 * horizontal (las nubes se mueven y la imagen se repite al llegar al borde), el fondo detrás (con
 * sus árboles meciéndose y su agua rizándose, si tiene [BackdropLayers.backgroundWind]) y el
 * terreno delante; si tiene viento ([BackdropLayers.wind]), su hierba ondea.
 * El filtro del momento del día ([look]: matriz de color y degradado del cielo) se aplica
 * **solo al cielo**: el fondo y el terreno conservan siempre sus colores.
 */
fun DrawScope.drawLayeredBackdrop(
    layers: BackdropLayers,
    time: Double,
    look: DayLook = DayLook.Midday,
) {
    drawScrollingLayer(layers.sky, look, progress = time / SKY_LOOP_S)
    drawDayGradient(look, ground = false)
    val backWind = layers.backgroundWind
    if (backWind != null) {
        val crop = layerCrop(layers.background)
        drawRect(backWind.brush(crop.left.toFloat(), crop.top.toFloat(), crop.width.toFloat() / size.width, time.toFloat()))
    } else {
        drawBackdropLayer(layers.background, DayLook.Midday)
    }
    val wind = layers.wind
    if (wind != null) {
        val crop = layerCrop(layers.terrain)
        drawRect(wind.brush(crop.left.toFloat(), crop.top.toFloat(), crop.width.toFloat() / size.width, time.toFloat()))
    } else {
        drawBackdropLayer(layers.terrain, DayLook.Midday)
    }
}

/**
 * Dibuja [image] a la altura de una capa sin ampliar, desplazada hacia la izquierda [progress]
 * veces su ancho y repetida a continuación. Las copias se alternan normal / en espejo: así cada
 * junta une un borde consigo mismo y el bucle no tiene corte aunque la imagen no sea cíclica
 * (p. ej. una nube cortada en el borde).
 */
private fun DrawScope.drawScrollingLayer(
    image: ImageBitmap,
    look: DayLook,
    progress: Double,
    filter: FilterQuality = FilterQuality.Medium,
) {
    val k = max(size.width / image.width, size.height / image.height)
    val w = (image.width * k).roundToInt()
    val h = (image.height * k).roundToInt()
    val top = ((size.height - h) / 2).roundToInt()
    // El patrón (normal + espejo) se repite cada dos anchos.
    val offset = ((progress % 2.0) * w).roundToInt()
    val colorFilter = if (look.isNeutral) null else look.colorFilter()
    var x = -offset
    var mirrored = false
    while (x < size.width) {
        if (x + w > 0) {
            val dst = IntOffset(x, top)
            if (mirrored) {
                scale(-1f, 1f, pivot = Offset(x + w / 2f, top + h / 2f)) {
                    drawImage(image, dstOffset = dst, dstSize = IntSize(w, h), filterQuality = filter, colorFilter = colorFilter)
                }
            } else {
                drawImage(image, dstOffset = dst, dstSize = IntSize(w, h), filterQuality = filter, colorFilter = colorFilter)
            }
        }
        x += w
        mirrored = !mirrored
    }
}

/**
 * Dibuja [image] cubriendo el lienzo (recortada al centro, ver [layerCrop]), con el suavizado
 * [filter]. Aplica la matriz de color de [look] (el degradado del cielo lo añade quien llama).
 */
private fun DrawScope.drawBackdropLayer(
    image: ImageBitmap,
    look: DayLook,
    filter: FilterQuality = FilterQuality.Medium,
) {
    val crop = layerCrop(image)
    drawImage(
        image,
        srcOffset = crop.topLeft,
        srcSize = crop.size,
        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        filterQuality = filter,
        colorFilter = if (look.isNeutral) null else look.colorFilter(),
    )
}

/** Parte de [image] (en sus píxeles) que cubre el lienzo, centrada (como BiomeSceneState.layout). */
private fun DrawScope.layerCrop(image: ImageBitmap): IntRect {
    val k = max(size.width / image.width, size.height / image.height)
    val srcW = (size.width / k).roundToInt().coerceAtMost(image.width)
    val srcH = (size.height / k).roundToInt().coerceAtMost(image.height)
    val left = ((image.width - srcW) / 2).coerceIn(0, image.width - srcW)
    val top = ((image.height - srcH) / 2).coerceIn(0, image.height - srcH)
    return IntRect(IntOffset(left, top), IntSize(srcW, srcH))
}

/**
 * Forma en pantalla del charco [puddle] en el instante [now]: centrado en su sitio del suelo, más
 * pequeño al fondo; crece al aparecer y encoge al secarse (GroundPuddle.sizeAt).
 */
private fun puddleShape(state: BiomeSceneState, puddle: GroundPuddle, now: Long): PuddleShape {
    val halfWidth = state.slotSide * PUDDLE_WIDTH / 2 * state.scaleAt(puddle.depth) * puddle.sizeAt(now)
    val center = Offset(state.centerXAt(puddle.x), state.groundYAt(puddle.depth))
    return PuddleShape(center, halfWidth, puddleHalfHeight(halfWidth), puddle.id.toInt())
}

/**
 * Un charco: el agua (con el cielo reflejado), los pájaros que tiene detrás o encima reflejados
 * del revés y, encima, sus orillas, el brillo y las ondas.
 */
private fun DrawScope.drawPuddle(
    state: BiomeSceneState,
    puddle: GroundPuddle,
    layers: BackdropLayers,
    pets: List<PetEntity>,
    sheets: Map<PetSpecies, ImageBitmap>,
    now: Long,
) {
    val shape = puddleShape(state, puddle, now)
    if (shape.halfWidth < 1f) return
    // Con alguna bañándose dentro, el agua se agita: más ondas, que salen de ella.
    val agitated = state.actors.values.any { it.puddleId == puddle.id && it.bathT >= 0 }
    val water = drawPuddleWater(shape, layers.sky, state.look, state.time)
    // Reflejos: los pájaros que no están por delante del charco, del revés bajo sus patas y tenues.
    clipPath(water) {
        for (pet in pets) {
            if (pet.isEgg) continue
            val a = state.actors[pet.id] ?: continue
            if (a.depth < puddle.depth - 0.05 || a.rect.isEmpty) continue
            val groundY = state.groundYAt(a.depth)
            val flipped = Rect(a.rect.left, 2 * groundY - a.rect.bottom, a.rect.right, 2 * groundY - a.rect.top)
            if (!flipped.overlaps(shape.bounds)) continue
            drawIntoCanvas { it.saveLayer(flipped.inflate(flipped.width * 0.2f), Paint().apply { alpha = 0.5f }) }
            scale(1f, -1f, pivot = Offset(0f, groundY)) {
                drawActor(state, a, pet, sheets.getValue(pet.species), reflection = true)
            }
            drawIntoCanvas { it.restore() }
        }
    }
    drawPuddleSurface(shape, water, state.time, agitated)
}
