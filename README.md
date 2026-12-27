# Pet Battle

Port a **Kotlin Multiplatform + Compose Multiplatform** del juego Mini Pou
(Flutter): una mascota virtual con 14 especies de pájaro y un modo
**defender la torre** donde las mascotas que has criado combaten contra
gusanos (que, desde el nivel 8, pasan a ser mariposas) usando la habilidad de su elemento.

Objetivos: **Android** y **escritorio (JVM)**, probado en Ubuntu/Linux.

## Ejecutar

Requisitos: JDK 17 y, para Android, el Android SDK (`local.properties` con `sdk.dir`).

```bash
# Escritorio (Linux/Ubuntu)
./gradlew :composeApp:run

# Paquete de escritorio autónomo (incluye su propio runtime de Java)
./gradlew :composeApp:createDistributable
./composeApp/build/compose/binaries/main/app/pet-battle/bin/pet-battle

# Paquete .deb para Ubuntu
./gradlew :composeApp:packageDeb

# Android: móvil/tableta (flavor normal) y reloj Wear OS (flavor watch)
./gradlew :composeApp:assembleNormalDebug
# -> composeApp/build/outputs/apk/normal/debug/composeApp-normal-debug.apk
./gradlew :composeApp:assembleWatchDebug
# -> composeApp/build/outputs/apk/watch/debug/composeApp-watch-debug.apk

# Escritorio simulando el reloj (ventana pequeña, una sola pantalla con una mascota)
./gradlew :composeApp:run -Pwatch

# Tests (dominio + pruebas visuales que renderizan el bioma, el reloj y el duelo fuera de pantalla)
./gradlew :composeApp:desktopTest
```

La partida se guarda sola: en Android en SharedPreferences y en escritorio en
`~/.local/share/pet_battle/store.json`.

## Cómo se juega

- **Tutorial**: una partida nueva empieza guiada, con flechas y avisos: se crían dos pájaros (fuego y
  aire), acelerando el huevo y el polluelo con los 85 diamantes con los que se empieza, y cada uno vence a uno de los
  dos primeros jefes (contra el segundo, los dos juntos). Luego, la primera oleada del señuelo da una pluma para aprender
  la primera mejora de una habilidad. Antes del primer combate, unas prácticas enseñan a mover y a
  atacar a mano y en automático. Se puede omitir en las opciones (en depuración, con 1000 de oro y 1000 diamantes).
- **Combate**: tres modos, de los que se elige uno: **Movimiento automático** (se toca la pantalla para atacar), **Ataque automático**
  (se toca para moverse) y **Combate automático** (lucha solo).
- **Campaña Beta**: el recorrido y los premios de la campaña con otras reglas: más oleadas de enemigos con menos vida, oro por cada
  acierto para comprar en el combate las mejoras aprendidas y, después de cada oleada, una carta entre dos y cambiar de mascota.
- **El señuelo**: minijuego de oleadas. En el modo normal, las que aguante la mascota (cofre a las 10); el
  **reto diario**, 20 oleadas cada 20 h, cambiando de mascota, con un cofre que trae siempre una pluma. Se maneja como el combate, con las habilidades equipadas.
- **Biomas**: hay diez: **pradera**, **bosque atlántico**, **bosque mediterráneo**, **dehesa**, **estepa**, **ribera**,
  **humedal**, **costa**, **alta montaña** y **urbano**. Empiezas en la pradera, que viene gratis; los demás
  cuestan 20 de oro, y la alta montaña,
  150 **diamantes**. El polluelo crece a una especie del bioma donde vive (salvo que pagues con
  diamantes un huevo de una especie elegida). En cada bioma caben **5 mascotas**. Cada bioma tiene su
  paisaje, con el cielo y el terreno comunes, y se **decora** a gusto: arboleda (pinar o atlántica), agua
  (estanque o riachuelo, para bañarse) y forraje (gramíneas o trébol). Varias mascotas conviven en un bioma y puedes
  volver a cualquiera de los comprados cuando quieras.
- **Oro**: se empieza con **30**. Cada combate da oro (**10** si ganas, **5** si pierdes); también
  los deseos cumplidos y los regalos. Un huevo sorpresa cuesta **10 de oro** (el primero es gratis, y también si no te queda ninguna mascota) y
  la comida, de **1 a 4** (las caras sacian más por ración: 20, 35, 50 y 60; mantener una mascota
  cuesta de 8 a 11 de oro al día; gratis en el reloj y en el modo de pruebas).
- **Rutina diaria**: el botón de la estrella muestra 3 tareas del día; hacerlas todas da un cofre
  (oro y un extra: barras de energía, un manjar o más oro) y alarga la **racha**, con premios a los
  3, 7 y 14 días (y un huevo gratis cada 7 días después). Perder un día deja la racha a la mitad.
  Las **barras de energía** llenan la energía de la mascota al momento: se ofrecen al querer combatir sin energía o al tocar su Energía. El cofre trae también un
  par de diamantes y un paquete de cartas.
- **Tienda** (botón del puesto de mercado, o los contadores de oro y diamantes): pestañas de huevos,
  cartas, especies, diamantes y oro.
- **Diamantes**: la moneda de pago, que traen las urracas (de momento, **pago simulado**: los
  diamantes comprados se dan al momento, sin cobrar). Todo el sistema, en `docs/diamantes-y-pagos.md`. Sirve para terminar ya las esperas, comprar oro y barras de energía, el bioma del
  alta montaña, paquetes de cartas de especies y huevos de una especie elegida. El modo de pruebas empieza cada vez con 1000.
- **Esperas**: los huevos se incuban 5 min; el polluelo crece a los 15, si ha comido; las
  mejoras de habilidad que enseña una pluma se aprenden en 5 min a 6 h (la mascota no combate mientras). Tocar el huevo
  o el reloj de arena de la pestaña Info del cajón deja acabarlas con diamantes: **1 por minuto** que falte.
  Mientras entrena, la mascota no combate ni juega al señuelo, pero su ánimo sube. Al acabar,
  la mejora funciona siempre. En las activas 1, 2 y 3, aprender una rama bloquea las otras.
- **Especies**: cuatro se tienen desde el principio (petirrojo, avión común, gaviota reidora y gorrión); las demás se
  desbloquean juntando sus **cartas** (paquetes normales, especiales y legendarios, comprados con diamantes o ganados
  jugando, y la primera victoria contra su jefe) y luego comprándolas con oro. Las cartas de más suben el **nivel de la
  especie**, con mejoras suaves en combate.
- **Modo de pruebas**: en las compilaciones de depuración, un interruptor de las opciones; permite empezar en cualquier
  punto de la campaña y no guarda nada. En el escritorio, `:composeApp:run` ya va en depuración. Con diamantes también se puede fijar la especie de un huevo que ya tienes.
- **Polluelos**: toda mascota nace como polluelo (hay que ponerle nombre). Come de todo y,
  pasados 15 minutos, crece en una especie adulta de su bioma que coma su comida favorita (la
  que más veces le has dado). Si hay empate, o ninguna especie del bioma come eso, se elige
  al azar entre las del bioma.
- **Cría**: dos adultos de la misma especie en el mismo bioma, con la satisfacción global
  por encima del 90 %, ponen un huevo (como mucho uno al día), que eclosiona a los 5 min en un polluelo de
  su especie con una estrella más que el mejor de los dos. Al crecer hereda su nivel, sus habilidades y
  sus mejoras (todas las ramas de los dos), y sus padres se van para siempre.
- **Rareza**: de 1 a 5 estrellas (común, poco común, raro, épico, legendario); la de cada especie es la mínima y sube criando;
  las comunes salen más al crecer un polluelo (ver `docs/reglas-de-cuidado.md`).
- **Cuidados**: 4 necesidades (hambre, energía, ánimo y aseo). La mascota **pide** lo que le
  falta con un bocadillo (comida con su antojo, dormir, baño o practicar en el señuelo) y a veces
  tiene **deseos**; cumplirlos sube su ánimo y su **vínculo** (corazones), que baja si se la
  descuida. Con vínculo y bien cuidada deja **regalos** en el suelo (plumas, monedas o un manjar).
  Para bañarla, con el agua en la mano se toca el suelo: aparece un **charco** y va sola a bañarse.
- **Habilidades**: los tres huecos de la pestaña Combate del cajón del bioma abren el libro con las
  habilidades de combate de la mascota seleccionada.
- **Reloj**: una sola pantalla, el bioma con una sola mascota visible (se cambia con un
  desplegable), a 30 fps; con alimentar, limpiar, dormir y habilidades. No hay combate.
- **Progresión**: la mascota que gana un duelo se lleva 1 XP por golpe de su equipo, según lo
  bien cuidada que esté; pasar del nivel n al n+1 cuesta 10·(n+1) XP.
  Máximo nivel 10.
- **Necesidades y stats de combate**: cada stat de combate rinde su total (según
  el nivel) por la media de sus necesidades: daño ← hambre (×2) y aseo; velocidad ← energía y
  clima; confianza (% de acierto) ← ánimo (×2) y aseo (la socialización no influye en el combate).
  Sin energía ataca a la mitad de velocidad. Cada duelo gasta 10 de energía y 10 de aseo.
- **Sueño**: cada especie (diurna, crepuscular o nocturna) se duerme y se despierta sola a sus
  horas; despierta en su horario, la energía no baja sola (despierta en su horario de sueño, baja
  muy rápido). Dormida recupera 1 de energía por minuto. Dormida o con menos de 10 no pelea. Detalle completo en
  `docs/reglas-de-combate.md` (combate) y `docs/reglas-de-cuidado.md` (cuidados).
- **Habilidades por elemento**: fuego quema (120% del daño en 3 s), agua
  ralentiza, aire empuja hacia atrás, tierra golpea normal.

## Arquitectura

```
composeApp/src/
  commonMain/kotlin/com/petbattle/
    core/                      reloj, almacenamiento, utilidades de dibujo
    design_system/             estilo común (GameUi) y components/: los componentes
                               compartidos entre pantallas
    shared_features/
      pet_species/             especie, catálogo de sprites
      pet_skills/              domain/entities (PetSkillsEntity, PetSkillEntity,
                               SkillEffectEntity), rasgos, progresión, catálogo
      pet_status/              domain/entities (PetEntity, PetStatusEntity,
                               GameStateEntity), reglas, efectos de combate,
                               repositorio y controlador (StateFlow)
    features/
      biome/                   pantalla del bioma (escena en Canvas + UI)
      watch/                   pantalla única del reloj: el bioma con una sola mascota
  androidMain/                 MainActivity, SharedPreferences
  androidNormal/ androidWatch/ manifiesto de cada flavor (móvil en horizontal / Wear OS)
  desktopMain/                 ventana, almacenamiento en fichero
  commonTest/ desktopTest/     tests
```

Dependencias en un solo sentido: `pet_species ← pet_skills ← pet_status ← features`.
El dominio es Kotlin puro (sin Compose), por eso se prueba sin interfaz.

Equivalencias con la versión Flutter: Flame → bucle de juego propio con
`withFrameNanos` + `Canvas`; Riverpod → controlador con `StateFlow`;
freezed/json → `data class` + kotlinx.serialization.

Los sprites (pájaros, habilidades) y el mapa provienen del proyecto
Flutter, donde se generan con scripts en `tool/`. Los enemigos (gusano y mariposa) se
generan con `tools/enemy_sprites/enemy_sheet.py` a partir de los dibujos de esa carpeta.
