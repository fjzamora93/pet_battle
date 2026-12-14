# Habilidades de combate

Última actualización: 2026-12-14.

Catálogo de las 56 habilidades de combate (48 más las 8 básicas de la columna 0). Cada mascota
equipa **dos**: una automática y una activa (se lanza tocando la pantalla).

**Cómo leer este documento:**
- **Reglas comunes del duelo:** las unidades, la recarga de cada columna, cómo funcionan las
  columnas sin lógica propia y el efecto de cada elemento.
- **Catálogo:** una sección por elemento con una tabla de sus 7 habilidades (recarga, lo que
  hace hoy y su diseño) y, debajo, la ficha con todos los números de las que tienen lógica
  propia.

**Estado:** todas funcionan en el duelo. Las columnas 0, 1 y 3 (disparos de alcance normal,
corto y largo), los conos (columna 2), las de sangre, oscuridad y luz y las especiales (columna 6)
están hechas como se diseñaron, igual que las de agua y tierra de las columnas 4 y 5. A las de las
columnas 4 y 5 de fuego y aire les falta su lógica propia: hacen lo de su columna (halo o golpe en área) con el efecto de su
elemento, y lo que falta está marcado como *pendiente*. A Enraizar le falta sujetar al enemigo.

## La cuadrícula

Se abre con el **libro** del bioma (abajo a la derecha, encima del botón del huevo), **a pantalla
completa** con un botón **Volver** (también atrás), y se aplica a la mascota seleccionada; en el reloj, con el libro del final de la fila de acciones. Es una cuadrícula de **8 filas × 7 columnas**
(se desplaza si no cabe en alto):

- **Filas: elemento** — fuego, aire, electricidad, agua, tierra, luz, oscuridad y sangre. Todas
  las casillas están llenas.
- **Columnas:** la 0, la **básica** de su elemento; del 1 al 5, el alcance; y la 6, las
  especiales.

| Columna | Nombre | Para qué está pensada |
|---|---|---|
| 0 | Básica | La de su elemento, con la que nace (Llamarada, Ráfaga, Marea, Roca, Resplandor, Sombra, Sangría; lleva el icono del elemento). Con los huecos vacíos ataca con ella. |
| 1 | Corto alcance | Disparo que se apaga a poca distancia del pájaro (3 lados). |
| 2 | Cono | El pájaro se para y lanza un cono delante de sí: golpea al rival que esté dentro. |
| 3 | Largo alcance | Disparo que cruza la pantalla hasta chocar con el borde. |
| 4 | Defensiva | Un halo que rodea al propio pájaro y golpea a quien lo toca. |
| 5 | En área | Afectar a una zona, un círculo donde se toca la pantalla. |
| 6 | Especial | Una habilidad única de cada elemento, con su propia forma de funcionar (aquí no hay conceptos comunes entre elementos). |

**Cualquier habilidad puede ir en cualquiera de los dos huecos**: el **1, automático** (se lanza
sola cada vez que se recarga, hacia donde está el rival) y el **2, manual** (se lanza tocando la
pantalla, hacia el punto tocado). Pero **solo una de cada nivel** (columna): equipar una del
mismo nivel que la del otro hueco la quita (el detalle lo avisa); con el automático vacío se lanza
la básica, que cuenta como la de nivel 0. En el combate, la barra de abajo deja cambiar en
cualquier momento cuál es la manual (ver [reglas-de-combate.md](reglas-de-combate.md), sección 0).
Vale igual para los rivales. Las de las columnas 2, 5 y 6 están **pensadas como manuales**
y el resto como automáticas: el doble toque las pone ahí, y los rivales siguen esa idea. En las
descripciones, "donde apunta" es el punto tocado (manual) o donde está el rival (automática).

El botón **"i"** del libro explica cómo funcionan los dos huecos y qué hace cada columna.

**Detalle de una habilidad (al tocarla):** dice lo que hace en el duelo **con los números reales
de la mascota** (`duelSkillDetails`, en `features/combat/presentation/SkillDetails.kt`). Los
valores que dependen de sus stats de ahora se resaltan en azul claro: el **daño** (5 de vida por
golpe × su daño / daño máximo, por los golpes de la habilidad; el fuego, repartido en ticks),
el ritmo de los meteoritos y la **recarga** (la de su columna
÷ su velocidad de ataque). Los valores fijos de la habilidad (tiempos, radios, porcentajes) van
en el color normal. Si se cambia una regla o un número de una habilidad, hay que cambiarlo
también ahí.

**Equipar (2 huecos):** cada mascota tiene **2 huecos**, que se ven a la derecha de la cuadrícula
(en estrecho, debajo), encima del detalle: **1. Automática** y **2. Manual**. Arriba, "Volver",
los puntos de habilidad y la i.
- **Un toque** en una casilla muestra su descripción completa y dos botones, **1. Automática** y
  **2. Manual**, para ponerla en ese hueco (si ya la lleva en el otro, se cambia de hueco), y
  **Quitar** si ya la lleva. **Doble toque**: al hueco pensado para su columna. La nueva
  **sustituye** a la que hubiera. Las equipadas llevan aro dorado y el número de su hueco; tocar
  un hueco muestra la suya.
- **Cuáles se pueden equipar** depende del modo de la partida
  ([reglas-de-combate.md](reglas-de-combate.md), sección 1): en el **modo de pruebas**, todas;
  en la **partida normal**, solo las de sus elementos (primario y secundarios) que ya conoce. Al
  empezar conoce solo la básica de su elemento primario; las demás se aprenden en la campaña. Las
  bloqueadas se ven oscurecidas y el detalle explica por qué (`PetSkillsCatalog.canEquip`).
- **Mejoras:** el detalle de las habilidades de proyectil (columnas 0, 1 y 3; el cono no tiene) muestra su árbol
  de mejoras (velocidad, tamaño, rebote y romper, según la columna; 3 niveles de coste 1, 2 y 3
  puntos de habilidad, gratis en el modo de pruebas), con un botón **Reset** que las quita y devuelve sus puntos. Los puntos
  de habilidad se ven siempre arriba, encima de los huecos. Detalle en
  [reglas-de-combate.md](reglas-de-combate.md), sección 1.
- Sin automática equipada, se lanza sola la básica (se ve atenuada en el hueco 1). Sin nada en
  el hueco 2, no hay nada que lanzar al tocar.
- En el duelo la automática se lanza a su ritmo de ataque y la del hueco 2 al tocar, con una
  recarga mayor (ver [reglas-de-combate.md](reglas-de-combate.md), sección 0).

## Reglas comunes del duelo

Lo que vale para todas las habilidades en el duelo (combate 1 contra 1). Lo general del duelo
(vuelo, puntería, huecos, final) está en [reglas-de-combate.md](reglas-de-combate.md), sección 0.

### Unidades

- **1 golpe** = **5 de vida** × daño / daño máximo (`DuelBalance.HIT_DAMAGE`). La vida máxima es
  100, así que con el daño al máximo un golpe quita 5.
- **1 lado** = el lado del pájaro en la arena: ~**150 unidades** en una pantalla de 1080 px de
  alto (hasta 250 en pantallas pequeñas). La arena mide 900 unidades de alto. El **radio de
  golpe** de un pájaro es **0,45 lados** (~67 u: casi todo su dibujo; los rivales de las oleadas,
  en proporción a su tamaño). Los proyectiles lo comprueban a lo largo de todo su recorrido de
  cada fotograma.
- **v** = velocidad de ataque actual / la máxima de sus stats. Vale 1 con los stats a tope;
  menos si está cansado; más de 1 con la velocidad de ataque ganada con la electricidad.

### Recarga

Cada habilidad tiene la recarga de su **columna**, dividida por **v** (con la mitad de
velocidad, el doble). Constante: `DuelBalance.SKILL_COOLDOWN_SECONDS`.

La recarga es la de su **columna**, vaya en el hueco que vaya; empieza a contar al lanzarse sola
(automática) o al tocar la pantalla (manual), aunque la habilidad no pueda hacer nada en ese
momento. Un halo, además, solo se apaga cuando golpea.

| Columna | Pensada como | Recarga (v = 1) |
|---|---|---|
| 0 | Automática | **2 s** |
| 1 | Automática | **1 s** |
| 2 | Manual (el cono) | **5 s** |
| 3 | Automática | **1,5 s** |
| 4 | Automática (halo: se apaga al golpear durante la recarga; manual, tocar lo vuelve a encender) | **5 s** |
| 5 | Manual | **5 s** |
| 6 | Manual | **10 s** |

El primer ataque automático sale a los **1–1,6 s** de empezar y la manual está lista al **1 s**.
El rival (la máquina) lanza su activa con reglas simples: en cuanto la tiene lista, más un
retraso al azar de hasta **1 s**, **apuntando a tu pájaro**; el **cono**, solo cuando tu pájaro
está a su alcance (a menos de 3 lados más el radio de golpe).

### Formas de las columnas (para las que no tienen lógica propia)

- **Columnas 0, 1 y 3: disparo.** Un proyectil en línea recta a **600 u/s** hacia donde está el
  rival en ese momento. La **confianza** es la probabilidad de que vaya bien apuntado (si falla,
  sale desviado y no le da; ver [reglas-de-combate.md](reglas-de-combate.md), sección 0). Golpea si pasa a menos del radio de golpe
  del rival: **1 golpe** con el efecto de su elemento. Lo que cambia es el alcance:
  - **Columnas 0 (básica) y 3 (largo alcance):** siguen hasta **chocar con el borde** de la
    pantalla, y ahí se pierden.
  - **Columna 1 (corto alcance):** se apaga al recorrer **3 lados** (~450 u) desde donde salió,
    aunque no haya tocado nada (`SHORT_RANGE_FRACTION`). Recarga más rápido (1 s) a cambio.
- **Columna 2: cono** (activa). El pájaro (salvo el de aire, que sigue volando) **se para 0,6 s** y lanza delante de sí, hacia donde
  se toca la pantalla (el rival, hacia tu pájaro cuando lo tiene a su alcance), un cono de **3 lados** de largo y **~26°** a cada lado (crece desde el pico en 0,15 s).
  Si el rival está dentro (alguna parte de él: cuenta su radio de golpe) mientras dura, **1,5
  golpes** con el efecto de su elemento, **una vez** por cono. No tira la confianza (como las
  áreas). Se ve como un abanico del color del elemento con su partícula saliendo en oleadas
  (`CONE_SECONDS`, `CONE_LENGTH_FRACTION`, `CONE_HALF_ANGLE`, `CONE_DAMAGE_FACTOR`). No tiene árbol
  de mejoras.
- **Columna 4: halo.** Un anillo que rodea al pájaro, de radio **0,6 lados** + el radio de golpe
  del rival. Si el rival lo toca: **1 golpe** con el efecto de su elemento, y el halo se apaga
  durante su recarga (`AURA_RADIUS_FRACTION`, `AURA_DAMAGE_FACTOR`). Un proyectil de luz del
  rival que entra en el halo también lo apaga.
- **Columna 5: golpe en área.** Donde se toca aparece un aro que se cierra y, a los **0,4 s**,
  cae: **1,5 golpes** con el efecto de su elemento si el rival está a menos de **0,6 lados** + su
  radio de golpe del punto (`AREA_DELAY_SECONDS`, `AREA_DAMAGE_FACTOR`, `AREA_RADIUS_FRACTION`).

### Efecto de cada elemento

Lo aplican todos los golpes de sus habilidades, salvo donde la ficha de la habilidad diga otra
cosa.

| Elemento | Efecto al golpear | Constantes |
|---|---|---|
| Tierra | El daño y **resistencia** para quien golpea: **+5 %** durante el resto del combate, hasta **80 %**. La resistencia es un stat de combate que empieza en 0 y quita ese porcentaje a todo el daño que recibe (golpes, quemaduras y zonas). Se ve en la ficha del luchador. | `RESISTANCE_PER_EARTH_HIT`, `MAX_RESISTANCE` |
| Agua | El daño y el **mojado**: **−30 % de velocidad de vuelo y de ataque** (las dos por igual) que se va pasando a ticks de **0,25 s** (el mismo sistema de ticks que el fuego y la sangre): empieza entero y cada tick quita una parte igual hasta desaparecer. Dura **12 ticks (3 s) más uno por cada acierto de agua anterior** de quien golpea (con 8 aciertos, el siguiente trae 20 ticks: 5 s), así que cuantos más aciertos, más tarda en volver a su ritmo. **Se acumula en freno y en tiempo**: un golpe nuevo **suma su −30 % al freno que le quedaba** en ese momento (si el anterior ya se había pasado a medias, −15 % + −30 % = −45 %), con un tope de **−50 %** (dos golpes seguidos ya lo dejan ahí), y **suma sus ticks a los que le quedaban** al anterior; desde ahí se va pasando a partes iguales en cada tick. Varios golpes seguidos lo dejan muy frenado y durante mucho más tiempo. No hay ralentización permanente. Al chocar, el agua también moja (con los ticks de sus aciertos, sin sumar uno). | `PetSkillsCatalog.waterSlow` (`SlowEffect`), `DOT_TICK_SECONDS`, `DOT_BASE_TICKS`, `WATER_MAX_SLOW`, `DuelGame.soak` |
| Fuego | Sin daño al momento: el daño del golpe repartido en una **quemadura** de **12 ticks** (uno cada **0,25 s**: 3 s; cada tick, 1/12 del golpe). Cada acierto de fuego de ese pájaro añade **un tick entero** (otro 1/12 del golpe, 0,25 s más) a sus quemaduras siguientes, durante el resto del combate (con 4 aciertos, la siguiente tiene 16 ticks: 16/12 del golpe en 4 s). Sigue habiendo **una sola quemadura**, pero la nueva **suma lo que le quedaba** a la anterior y lo reparte en sus ticks (quema más fuerte en el mismo tiempo; no se pierde daño). | `PetSkillsCatalog.fireBurn`, `DOT_TICK_SECONDS`, `DOT_BASE_TICKS` |
| Aire | El daño (en el duelo **no empuja al rival**; en defensa sí: 30 px en la dirección del golpe) y, para quien golpea, **+5 % de velocidad de vuelo** y **+5 % de velocidad de proyectil** durante el resto del combate, hasta **+200 %** cada una (40 golpes). La de proyectil solo la usan sus **disparos de aire** (Ráfaga, Ventisca y Vendaval); el cono, el halo, el golpe en área y el tornado no tienen proyectil. Las dos se ven en la ficha del luchador. **Retroceso:** al **disparar** un proyectil de aire (Ráfaga, Ventisca, Vendaval), el pájaro que dispara **sale despedido 100 unidades en sentido contrario** al disparo, en 0,25 s (aunque esté parado; un disparo nuevo lo reemplaza). El **cono de aire** (Soplido) **no lo para** (sigue volando mientras dura) ni lo despide. | `airGust`, `AIR_RECOIL_DISTANCE`, `AIR_RECOIL_SECONDS`, `AIR_FLIGHT_PER_HIT`, `AIR_FLIGHT_MAX`, `AIR_PROJECTILE_PER_HIT`, `AIR_PROJECTILE_MAX` |
| Electricidad | El daño, **parálisis de 0,2 s** (no se mueve ni ataca) y, para quien golpea, **+8 % de velocidad de ataque** durante el resto del combate, hasta **+80 %**: ataca y recarga antes. | `electricBolt` (`ParalyzeEffect`), `ELECTRIC_ATTACK_PER_HIT`, `ELECTRIC_ATTACK_MAX` |
| Sangre | **Robo de vida**, con el mismo sistema de ticks que el fuego: sin daño al momento, el daño del golpe se reparte en **12 ticks** (uno cada **0,25 s**: 3 s; cada tick, 1/12 del golpe; la resistencia se aplica en cada tick), y **quien golpea se cura el 50 % de lo que quita cada tick** con su primer acierto de sangre, y **+5 % más con cada acierto siguiente** (55 %, 60 %, 65 %…; sin tope: con 12 aciertos ya se cura más de lo que quita), sin pasar de la vida que tenía al empezar el duelo. Cada acierto de sangre de ese pájaro añade **un tick más** (otro 1/12 del golpe, 0,25 s más). **Se acumula**: un golpe nuevo suma lo que le quedaba al robo anterior y lo reparte en sus ticks (sigue habiendo uno solo). Mientras dura, se le ven **gotitas de sangre** encima. | `PetSkillsCatalog.bloodLeech` (`LifeStealEffect`), `DOT_TICK_SECONDS`, `DOT_BASE_TICKS`, `BLOOD_HEAL_FRACTION`, `BLOOD_HEAL_PER_HIT`, `DuelFlyer.bloodHeal`, `DuelGame.bleed` |
| Oscuridad | El daño y **−5 de confianza** durante el resto del combate; se acumula, pero como mucho le quita el **80 %**: no baja del **20 %** de su confianza máxima (la confianza es la probabilidad de acertar). `MIN_CONFIDENCE_FRACTION`. Además, **silencio**: suma **0,5 s** a la recarga en curso de **todas** sus habilidades (la automática, la manual aunque ya estuviera lista, el **halo** —si estaba encendido, se apaga 0,5 s y luego vuelve— y los virotes del Toque helado o del Vampirismo que falten). No es permanente: solo retrasa lo que ya se estaba recargando (una habilidad que se dispara cada 1 s espera 0,5 s más; a una de 10 s a la que le faltaban 7 s le faltan 8 s). Se le ve 1 s la capa de oscuridad. | `PetSkillsCatalog.darkShade`, `DARK_SILENCE_SECONDS` |
| Luz | El daño y la **confianza por encima de 100**: cada acierto de luz (y cada choque con el rival) le **sube la confianza**: la primera vez **+5**, y cada subida **5 más** que la anterior (+10, +15, +20…; `LIGHT_CONFIDENCE_FIRST_GAIN`, `LIGHT_CONFIDENCE_GAIN_STEP`). Lo que pase de 100 es el **extra de luz** (105 → 5 %), y sirve para dos cosas: (1) cuando un proyectil de luz choca con un ataque del rival, **tira una vez** con el extra como probabilidad de **absorberlo**: no lo rompe, lo **absorbe** (desaparece de la arena), la confianza **vuelve a 100** y el proyectil queda **cargado**: suma **el 50 % del daño de lo absorbido** (antes de resistencia; se acumula si absorbe más) al golpe que dará si acierta, y se hace **un 50 % más grande** (hitbox de impacto y alcance para absorber; no crece más con nuevas absorciones), con una partícula auxiliar de luz cargada que lo rodea (`LIGHT_ABSORB_DAMAGE_FRACTION`, `LIGHT_ABSORB_SIZE_FACTOR`); (2) si no se ha gastado absorbiendo, el siguiente **golpe de luz** que acierta es **crítico**: daño × (1 + extra) (105 → ×1,05; 110 → ×1,10) y la confianza **vuelve a 100**. El golpe crítico, ya gastado el extra, **vuelve a subir la confianza** (sin tope); absorber no la sube. Así: 105, crítico ×1,05 → 110, crítico ×1,10 → 115, crítico ×1,15 → 120… Un choque con el rival siempre sube (no hay golpe que gaste el extra). Ya **no hay probabilidad de romper propia de la luz**: sin extra, un proyectil de luz no absorbe nada. Los **proyectiles** de luz absorben a **0,3 lados** (0,45 si ya están cargados) + el tamaño de lo que tocan: proyectiles, orbes del relámpago en cadena, virotes, llamas del purgatorio, copias del Espectro y **meteoritos** mientras caen; **nunca se rompen**: siguen su camino. No absorben halos ni golpes en área. Cualquier proyectil puede romper con las **mejoras de romper** del árbol (+15 % cada una; en los de luz se suma al extra y absorben en vez de romper). En la ficha del luchador, la confianza (dorada por encima de 100) y "Absorber" ("Romper" si su automática no es de luz: extra + mejoras de su automática). | `LIGHT_CONFIDENCE_FIRST_GAIN`, `LIGHT_CONFIDENCE_GAIN_STEP`, `LIGHT_BREAK_RADIUS_FRACTION`, `LIGHT_ABSORB_DAMAGE_FRACTION`, `LIGHT_ABSORB_SIZE_FACTOR`, `DuelGame.gainLightConfidence`, `DuelGame.breakWithShots` |

## Catálogo

Una tabla por elemento con las 7 habilidades: su recarga, **lo que hace hoy** en el duelo y su
**diseño** (lo que se pensó para ella; si aún no está hecho, pone *pendiente*). Debajo de cada
tabla, la ficha de las que tienen lógica propia, con todos sus números.

### Fuego

Efecto del elemento: quemaduras en ticks (la nueva suma lo que le quedaba a la anterior; cada acierto añade un tick).

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Llamarada** | 2 s | Disparo: quemadura de 1 golpe (12 ticks) | Hecho: la básica del fuego. |
| 1 | **Bola de fuego** | 1 s | Disparo de corto alcance: quemadura de 1 golpe (12 ticks) | Hecho. |
| 2 | **Aliento de fuego** | 5 s | Cono (activa): se para 0,6 s y lanza un cono delante; al que esté dentro, quemadura de 1,5 golpes (12 ticks) | Hecho. |
| 3 | **Láser de calor** | 1,5 s | Disparo de largo alcance: quemadura de 1 golpe (12 ticks) | Hecho. |
| 4 | **Antorcha** | 5 s | Halo: quemadura de 1 golpe (12 ticks) | *Pendiente:* el pájaro se envuelve en llamas y quema a los que pasan cerca. |
| 5 | **Torre de fuego** | 5 s | Golpe en área: quemadura de 1,5 golpes (12 ticks) | *Pendiente:* columna de fuego que daña a todos los del círculo. |
| 6 | **Purgatorio** | 10 s | Llamas que rebotan por la arena y queman (ficha abajo) | Hecho. |

#### Purgatorio

- **Al lanzarlo** crea unas llamas en su posición que salen hacia el punto tocado. **No hay
  límite**: cada lanzamiento añade unas más.
- **Las llamas** rebotan en los bordes a **la mitad de la velocidad de vuelo actual** del pájaro y
  **no desaparecen nunca** (solo si las absorbe un proyectil de luz o las rompe uno con mejoras de romper).
- **Al tocar al rival:** quemadura de **2,5 golpes** (en ticks), como mucho una vez cada
  **0,5 s** por cada llama.

| Métrica | Valor | Constante |
|---|---|---|
| Velocidad | 0,5 × la del pájaro | `PurgatorySkill.speedFactor` |
| Radio de contacto | 0,35 lados + el radio de golpe del rival | `PURGATORY_RADIUS_FRACTION` |
| Daño por toque | Quemadura de 2,5 golpes | `PURGATORY_DAMAGE_FACTOR` |
| Tiempo entre toques | 0,5 s | `PurgatorySkill.hitCooldown` |

### Aire

Efecto del elemento: velocidad de vuelo y de proyectil (la de sus disparos de aire) para quien golpea; al disparar, el que dispara sale despedido hacia atrás (retroceso). No empuja al rival (en defensa, sí).

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Ráfaga** | 2 s | Disparo: 1 golpe y vuelo; retroceso al disparar | Hecho: la básica del aire. |
| 1 | **Ventisca** | 1 s | Disparo de corto alcance (con la partícula de Ráfaga): 1 golpe y vuelo; retroceso al disparar | Hecho. |
| 2 | **Soplido** | 5 s | Cono (activa): **sin pararse** (sigue volando) lanza un cono delante; al que esté dentro, 1,5 golpes y vuelo | Hecho. |
| 3 | **Vendaval** | 1,5 s | Disparo de largo alcance (con la partícula de Ráfaga): 1 golpe y vuelo; retroceso al disparar | Hecho. |
| 4 | **Céfiro** | 5 s | Halo: 1 golpe y vuelo | Hecho. |
| 5 | **Ciclón** | 5 s | Golpe en área donde tocas: 1,5 golpes y vuelo (en defensa, empuja hacia fuera del círculo) | Hecho. |
| 6 | **Tornado** | 10 s | Tornado que atrae al rival a su centro (ficha abajo) | Hecho. |

#### Tornado

- **Al lanzarlo** desata un tornado en el punto tocado durante **4 s**.
- **Mientras dura** atrae hacia su centro al rival que esté a menos de **1,2 lados**, a **160**
  unidades por segundo (también si está paralizado). **No hace daño**: sirve para meterlo en
  tus otros ataques.

| Métrica | Valor | Constante |
|---|---|---|
| Duración | 4 s | `TornadoSkill.seconds` |
| Radio | 1,2 lados | `TornadoSkill.radiusFraction` |
| Velocidad a la que atrae | 160 u/s | `TornadoSkill.pullSpeed` |

### Electricidad

Efecto del elemento: parálisis de 0,2 s y velocidad de ataque para quien golpea. Es el primario
de la **golondrina**.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Rayo** | 2 s | Disparo (con la partícula de Electricidad estática): 1 golpe, parálisis y velocidad de ataque | Hecho: la básica de la electricidad. |
| 1 | **Chispazo** | 1 s | Disparo de corto alcance (con la partícula de la electricidad): 1 golpe, parálisis y velocidad de ataque | Hecho: sin diseño propio, un disparo de la columna 1. |
| 2 | **Abanico eléctrico** | 5 s | Cono (activa): se para 0,6 s y lanza un cono delante; al que esté dentro, 1,5 golpes, parálisis y velocidad de ataque | Hecho. |
| 3 | **Megalochispa** | 1,5 s | Disparo de largo alcance: 1 golpe, parálisis y velocidad de ataque | Hecho. |
| 4 | **Electricidad estática** | 5 s | Halo eléctrico: 1 golpe y paraliza a quien lo toca | Hecho. |
| 5 | **Tormenta eléctrica** | 5 s | Golpe en área donde tocas: 1,5 golpes y parálisis | Hecho. |
| 6 | **Relámpago en cadena** | 10 s | Orbe que rebota y deja relámpagos que paralizan (ficha abajo) | Hecho. |

#### Relámpago en cadena

- **Al lanzarlo** dispara un orbe hacia el punto tocado. Al llegar a un borde **rebota**, hasta
  **3 veces**, y deja un nodo en cada rebote.
- **En cada rebote se enciende la cadena entera** durante **0,6 s**: un relámpago desde el
  pájaro (donde esté en ese momento) hasta el primer nodo y uno de cada nodo al siguiente.
  Primer rebote: pájaro → nodo 1. Segundo: pájaro → nodo 1 → nodo 2. Tercero: pájaro → nodo 1 →
  nodo 2 → nodo 3.
- **Daño:** **1 golpe** el orbe (y el orbe desaparece) o **1 golpe** cada relámpago (cada uno
  golpea una vez). En los dos casos **paraliza** al rival **0,2 s** y te da velocidad de ataque.

| Métrica | Valor | Constante |
|---|---|---|
| Rebotes | 3 | `ChainLightningSkill.bounces` |
| Duración de cada relámpago | 0,6 s | `ChainLightningSkill.lineSeconds` |
| Daño del orbe / de cada relámpago | 1 golpe | `CHAIN_BOLT_DAMAGE_FACTOR`, `CHAIN_LINE_DAMAGE_FACTOR` |
| Parálisis por golpe | 0,2 s | `ChainLightningSkill.stunSeconds` |

### Agua

Efecto del elemento: −30 % de vuelo y de ataque que se pasa a ticks de 0,25 s en 3 s, +0,25 s por cada acierto de agua anterior; se acumula: un mojado nuevo suma su freno al que quedaba (hasta −50 %) y sus ticks a los que quedaban.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Marea** | 2 s | Disparo: 1 golpe y ralentiza | Hecho: la básica del agua. |
| 1 | **Disparo de agua** | 1 s | Disparo de corto alcance: 1 golpe y ralentiza | Hecho. |
| 2 | **Rociada** | 5 s | Cono (activa): se para 0,6 s y lanza un cono delante; al que esté dentro, 1,5 golpes y ralentiza | Hecho. |
| 3 | **Aguja de hielo** | 1,5 s | Disparo de largo alcance: 1 golpe y ralentiza | Hecho. |
| 4 | **Enfriar** | 5 s | Halo: 1 golpe y ralentiza | Hecho. |
| 5 | **Glaciación** | 5 s | Golpe en área donde se toca: 1,5 golpes y ralentiza | Hecho. |
| 6 | **Toque helado** | 10 s | Pasiva: virotes que giran alrededor; al lanzarla, se disparan (ficha abajo) | Hecho. |

#### Toque helado

**Habilidad pasiva.**
- **Siempre** tiene **2 virotes** girando a su alrededor, desde el principio del duelo.
- **Al tocar al rival**, el virote hace **1 golpe** con el efecto del agua (el mojado) y se
  gasta.
- **Al lanzarla** (tocar la pantalla), los virotes que estén girando salen **disparados** hacia el
  punto tocado, como proyectiles normales: 1 golpe con el efecto del agua al acertar.
- **Los virotes que faltan** (gastados o disparados) vuelven a aparecer **de uno en uno, uno cada
  5 s** (÷ la velocidad de ataque): si se lanzan los dos, uno vuelve a los 5 s y el otro a los 10 s.

| Métrica | Valor | Constante |
|---|---|---|
| Virotes | 2 | `FrostTouchSkill.bolts` |
| Órbita | 0,8 lados del centro, 3 rad/s | `ICE_BOLT_ORBIT_FRACTION`, `ICE_BOLT_ANGULAR_SPEED` |
| Radio del virote | 0,12 lados + el radio de golpe del rival | `ICE_BOLT_RADIUS_FRACTION` |
| Daño | 1 golpe con el efecto del agua | (golpe normal) |
| Vuelta de los virotes | De uno en uno, uno cada 5 s / v | `BOLT_REGROW_SECONDS` |

### Tierra

Efecto del elemento: el daño y **resistencia** para quien golpea.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Roca** | 2 s | Disparo: 1 golpe y resistencia | Hecho: la básica de la tierra. |
| 1 | **Roca** (corto alcance) | 1 s | Disparo de corto alcance: 1 golpe y resistencia | Hecho. |
| 2 | **Esquirlas** | 5 s | Cono (activa): se para 0,6 s y lanza un cono delante; al que esté dentro, 1,5 golpes y resistencia | Hecho. |
| 3 | **Enraizar** | 1,5 s | Disparo de largo alcance: 1 golpe y resistencia | Hecho el alcance. *Pendiente:* que las raíces sujeten al enemigo un momento. |
| 4 | **Piel de piedra** | 5 s | Halo que protege de todo el daño (ficha abajo) | Hecho. |
| 5 | **Bicho** | 5 s | Golpe en área donde se toca: 1,5 golpes y resistencia | Hecho. |
| 6 | **Lluvia de meteoros** | 10 s | 5 s de meteoritos al azar (ficha abajo) | Hecho. |

#### Piel de piedra

- Es un **halo** (columna 4) que rodea al pájaro. Al tocar al rival **no le hace nada** (0 de daño).
- **Mientras está entera, el pájaro no recibe daño** de nada (golpes, quemaduras, zonas).
- **El primer golpe** del rival no le hace nada, pero **rompe la piel**: a partir de ahí sí recibe
  daño, hasta que la piel vuelve al cabo de su recarga (**5 s** / v).

#### Lluvia de meteoros

- **Al lanzarla:** durante **5 s** cae un meteorito en un punto **al azar** de la arena cada
  **0,5 s** (dividido por v: más rápido cuanto más rápido ataca).
- **Cada meteorito** tarda **0,5 s** en caer y hace **1 golpe** al rival si está a menos de
  **0,6 lados** del punto. A tu pájaro no le hace nada.

| Métrica | Valor | Constante |
|---|---|---|
| Duración de la lluvia | 5 s | `MeteorShowerSkill.seconds` |
| Un meteorito cada | 0,5 s / v | `MeteorShowerSkill.everySeconds` |
| Tiempo de caída | 0,5 s | `METEOR_FALL_SECONDS` |
| Radio del golpe | 0,6 lados | `METEOR_BLAST_FRACTION` |
| Daño | 1 golpe | `METEOR_DAMAGE_FACTOR` |

### Luz

Efecto del elemento: el daño, y cada acierto sube la confianza; lo que pasa de 100 es
probabilidad de absorber ataques enemigos (el proyectil suma el 50 % de su daño y crece un 50 %)
y daño crítico (ver la tabla de efectos). Es el primario de la **paloma blanca**.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Resplandor** | 2 s | Disparo: 1 golpe; sube la confianza o, con extra, crítico (y puede absorber) | Hecho. |
| 1 | **Destello** | 1 s | Disparo de corto alcance: 1 golpe; sube la confianza o, con extra, crítico (y puede absorber) | Hecho. |
| 2 | **Abanico de luz** | 5 s | Cono (activa): se para 0,6 s y lanza un cono delante; al que esté dentro, 1,5 golpes | Hecho. |
| 3 | **Lanza de luz** | 1,5 s | Disparo de largo alcance: 1 golpe; sube la confianza o, con extra, crítico (y puede absorber) | Hecho. |
| 4 | **Aura sagrada** | 5 s | Halo que, con el extra de luz, para un ataque y te cura su daño (ficha abajo) | Hecho. |
| 5 | **Juicio** | 5 s | Golpe en área donde se toca: 1,5 golpes; quita los ataques enemigos del círculo | Hecho. |
| 6 | **Prisma** | 10 s | Devuelve hasta 3 proyectiles del rival (ficha abajo) | Hecho. |

#### Aura sagrada

- Es un **halo** (columna 4) que rodea al pájaro. **Solo actúa sobre los ataques del rival**: al
  tocar al rival no hace nada.
- Con cada ataque del rival que le llega **tira una vez** con el **extra de luz** del pájaro (lo
  que su confianza pasa de 100; sin extra, no para nada). Si sale, **lo para**, le **cura el daño
  que le habría hecho** (sin pasar de la vida con la que empezó), **gasta el extra** (la confianza
  vuelve a 100) y **se apaga** hasta su recarga (5 s / v). Si no sale, no hace nada: el ataque sigue.

#### Prisma

- **Solo se activa al lanzarlo** (tocar la pantalla): levanta un prisma alrededor del pájaro que
  dura **3 s** y **devuelve hasta 3 proyectiles** del rival, como si fueran suyos. Cae al acabar
  el tiempo o al gastar las devoluciones; luego hay que esperar su recarga (10 s / v, contada
  desde que se lanzó). No devuelve los de las especiales.

| Habilidad | Métrica | Valor | Constante |
|---|---|---|---|
| **Toda la luz** | Subida de confianza por acierto | +5 la primera, +5 más cada vez (+10, +15…), también en los críticos; sin tope | `LIGHT_CONFIDENCE_*` |
| | Extra (confianza − 100) | Probabilidad de absorber y crítico × (1 + extra); se gasta al absorber o al dar el crítico (y el crítico vuelve a subirla) | `DuelFlyer.lightExtra` |
| | Proyectil cargado (al absorber) | +50 % del daño de lo absorbido (se acumula) y ×1,5 de tamaño (impacto y alcance para absorber; una vez) | `LIGHT_ABSORB_DAMAGE_FRACTION`, `LIGHT_ABSORB_SIZE_FACTOR` |
| | Partícula de luz cargada | `skill_light_glare_absorb.png`, `skill_light_flash_absorb.png`, `skill_light_spear_absorb.png` (una fila en bucle, detrás del proyectil) | `particles.ABSORB_SHEETS`, `absorbSheet` |
| **Aura sagrada** | Radio | 0,6 lados | `AURA_RADIUS_FRACTION` |
| | Ataques que para | 1 por encendido, con el extra de luz como probabilidad | `DuelFlyer.lightExtra` |
| **Prisma** | Duración | 3 s | `PrismSkill.seconds` |
| | Devoluciones | 3 | `PrismSkill.reflections` |
| | Radio | 0,55 lados | `PRISM_RADIUS_FRACTION` |

### Oscuridad

Efecto del elemento: −5 de confianza durante el resto del combate (hasta −80 %), y silencio de 0,5 s (+0,5 s a la recarga en curso de todas sus habilidades). Lo aplican todas, también Drenar y Espectro. Es el primario del **mochuelo** (y el secundario del cuervo).

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Sombra** | 2 s | Disparo: 1 golpe, −5 de confianza y silencio 0,5 s | Hecho. |
| 1 | **Orbe oscuro** | 1 s | Disparo de corto alcance: 1 golpe, −5 de confianza y silencio 0,5 s | Hecho. |
| 2 | **Aliento sombrío** | 5 s | Cono (activa): se para 0,6 s y lanza un cono delante; al que esté dentro, 1,5 golpes, −5 de confianza y silencio 0,5 s | Hecho. |
| 3 | **Pesadilla** | 1,5 s | Disparo de largo alcance (un murciélago): 1 golpe, −5 de confianza y silencio 0,5 s | Hecho. |
| 4 | **Drenar** | 5 s | Halo que roba confianza (ficha abajo) | Hecho. |
| 5 | **Tinieblas** | 5 s | Golpe en área donde se toca: 1,5 golpes, −5 de confianza y silencio 0,5 s | Hecho. |
| 6 | **Espectro** | 10 s | Copias negras que rebotan y roban confianza (ficha abajo) | Hecho. |

#### Drenar

- Es un **halo** (columna 4). Al tocarlo el rival: **1 golpe** y le **roba 5 de confianza**, que
  pasan tal cual al pájaro, y lo **silencia 0,5 s**. Después se apaga durante su recarga (5 s / v).

#### Espectro

- **Al lanzarlo** crea una copia negra del pájaro que sale hacia el punto tocado y rebota por los
  bordes a su misma velocidad de vuelo. **Sin límite de copias**: cada lanzamiento añade una.
- **Cada copia dura hasta que toca al rival** (a **0,45 lados**): **1 golpe**, le roba 5 de
  confianza y lo silencia 0,5 s como Drenar, y desaparece.
- **Mientras vive, lanza la otra habilidad de su dueño** (la que lleve en el otro hueco), desde
  donde está y hacia el rival más cercano: la primera vez a los **0,6 s** de salir y después al
  ritmo de su recarga (`CLONE_FIRST_CAST_SECONDS`). No lanza conos ni halos.

| Habilidad | Métrica | Valor | Constante |
|---|---|---|---|
| **Drenar** | Radio del halo | 0,6 lados + el radio de golpe del rival | `AURA_RADIUS_FRACTION` |
| | Daño | 1 golpe | `AURA_DAMAGE_FACTOR` |
| | Confianza robada | 5 puntos | `DrainAuraSkill.confidenceSteal` |
| **Espectro** | Velocidad | 1 × la del pájaro | `DarkCloneSkill.speedFactor` |
| | Distancia de golpe | 0,45 lados | `CLONE_HIT_FRACTION` |
| | Daño | 1 golpe | `CLONE_DAMAGE_FACTOR` |
| | Confianza robada | 5 puntos | `DarkCloneSkill.confidenceSteal` |
| **Drenar y Espectro** | Silencio | +0,5 s a las recargas en curso | `DARK_SILENCE_SECONDS` |

### Sangre

Efecto del elemento: robo de vida (el daño del golpe en 12 ticks de 0,25 s, +1 tick por cada
acierto de sangre anterior; quien golpea se cura el 50 % de cada tick, +5 % con cada acierto siguiente, sin tope; se acumula). Es el primario del **cuervo**.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Sangría** | 2 s | Disparo: 1 golpe y robo de vida | Hecho: la básica de la sangre. |
| 1 | **Colmillo** | 1 s | Disparo de corto alcance: 1 golpe y robo de vida | Hecho. |
| 2 | **Salpicadura** | 5 s | Cono (activa): se para 0,6 s y lanza un cono delante; al que esté dentro, 1,5 golpes y robo de vida | Hecho. |
| 3 | **Dardo de sangre** | 1,5 s | Disparo de largo alcance: 1 golpe y robo de vida | Hecho. |
| 4 | **Amarre** | 5 s | Halo que devuelve la mitad del daño (ficha abajo) | Hecho. |
| 5 | **Hemorragia** | 5 s | Golpe en área donde se toca: 1,5 golpes y robo de vida | Hecho. |
| 6 | **Vampirismo** | Sin recarga | Pasiva: virotes de sangre y círculo de succión (ficha abajo) | Hecho. |

#### Amarre

- Es un **halo** (columna 4). Mientras está encendido, **cada ataque del rival que alcanza al
  pájaro** le hace todo su daño, pero le **devuelve el 50 %** de ese daño al que lo lanzó (con su
  resistencia; sin robo de vida). En la quemadura del fuego, el 50 % de toda la quemadura, al
  momento.
- **Recibir ataques no lo apaga.** Lo apagan **tocar al rival** (entonces le hace **1 golpe** con
  el robo de vida normal y se apaga durante su recarga, 5 s / v), los proyectiles de luz (como a
  todos los halos) y el silencio de la oscuridad (0,5 s).

#### Vampirismo

**Habilidad pasiva**, como el Toque helado:
- **Siempre** tiene **2 virotes de sangre** girando a su alrededor. El que **toca al rival** le
  hace **1 golpe** con el robo de vida y se gasta. Los que faltan vuelven de uno en uno, uno cada
  5 s / v.
- **Al lanzarla** salen disparados hacia el punto tocado **los virotes que haya** (uno o los dos).
  **No tiene recarga**: se puede lanzar en cuanto hay al menos un virote girando. Los virotes
  lanzados van **1,8 veces más rápidos** que un proyectil normal, se ven **1,8 veces más
  grandes** y su impacto es algo más ancho (+0,15 lados). Su partícula es propia: punta de
  colmillo con dos cintas de sangre en espiral y un núcleo brillante (el Dardo de sangre es un
  dardo fino y recto).
- **Círculo de succión** (un trazo fino rojo alrededor del pájaro, a **1,6 lados** del centro; más
  ancho que la órbita de los virotes, a 0,8). **Cada virote lanzado que acierta** lo agranda
  **0,5 lados** durante el resto del combate: tras varios aciertos ocupa toda la arena. si el robo de vida de un virote está activo,
  **mientras el rival siga dentro del círculo el robo no se agota** (sigue succionando al mismo
  ritmo) y sus **ticks** solo empiezan a gastarse cuando sale. Si vuelve a entrar antes de que acabe,
  se para otra vez. Un golpe de sangre normal mientras dura suma su robo al que había, pero no le quita
  esto. Mientras succiona, el círculo se marca más.

| Habilidad | Métrica | Valor | Constante |
|---|---|---|---|
| **Todas** | Robo de vida | El daño del golpe en 12 ticks de 0,25 s; cura el 50 % de cada tick, +5 % por acierto (sin tope) | `LifeStealEffect` (`bloodLeech`) |
| **Amarre** | Radio del halo | 0,6 lados + el radio de golpe del rival | `AURA_RADIUS_FRACTION` |
| | Daño devuelto | 50 % | `BindAuraSkill.reflectFraction` |
| | Daño al tocar | 1 golpe | `AURA_DAMAGE_FACTOR` |
| **Vampirismo** | Virotes | 2 | `VampirismSkill.bolts` |
| | Órbita | 0,8 lados del centro, 3 rad/s | `ICE_BOLT_ORBIT_FRACTION`, `ICE_BOLT_ANGULAR_SPEED` |
| | Círculo de succión | 1,6 lados del centro (al empezar) | `VampirismSkill.rangeFraction` |
| | Vuelta de los virotes | De uno en uno, uno cada 5 s / v | `BOLT_REGROW_SECONDS` |
| | Crecimiento del círculo | +0,5 lados por cada virote lanzado que acierta | `VAMPIRISM_RANGE_PER_HIT` |
| | Virotes lanzados | 1,8 × la velocidad y el tamaño; impacto +0,15 lados | `VAMPIRISM_BOLT_SPEED_FACTOR`, `VAMPIRISM_BOLT_SIZE_FACTOR`, `VAMPIRISM_BOLT_EXTRA_RADIUS_FRACTION` |

## Simulación por niveles

`docs/simulaciones/duelos-por-nivel.pdf`: para cada nivel (columna), cada habilidad base contra
las del mismo nivel de los otros elementos (sin mejoras, como automática, con los mismos stats:
daño 6/6, 1,4 ataques/s, confianza 100, vida 100), **20 duelos por pareja** (empate si nadie gana
en 120 s). La primera página es la media de cada elemento por nivel; las siguientes, la tabla
entera de cada nivel. Es una aproximación (±11 puntos por casilla). Para repetirla:

```bash
mkdir -p composeApp/build/sim && touch composeApp/build/sim/RUN
./gradlew :composeApp:desktopTest --tests "com.petbattle.SkillMatchupSimulation"
rm composeApp/build/sim/RUN
python3 tools/simulations/duelos_por_nivel.py . docs/simulaciones/duelos-por-nivel.pdf
```

`docs/simulaciones/duelos-nivel-0.pdf`: solo el nivel 0 (la básica de cada elemento), con los mismos
stats, **100 duelos por pareja** de elementos distintos (28 parejas, 2800 duelos; empate si nadie gana en 120 s). Cada pareja se juega
una sola vez y **en la mitad de los duelos se cambian los lados**; el mapa es simétrico, con las dos mitades
sacadas de los mismos duelos: la casilla dice cuánto gana el elemento de la fila, y la opuesta es el
resto hasta 100 (los empates cuentan medio). A la derecha, la media de victorias de cada elemento. Para repetirla:

```bash
mkdir -p composeApp/build/sim && touch composeApp/build/sim/RUN_LEVEL0
./gradlew :composeApp:desktopTest --tests "com.petbattle.SkillMatchupSimulation"
rm composeApp/build/sim/RUN_LEVEL0
python3 tools/simulations/duelos_nivel_0.py . docs/simulaciones/duelos-nivel-0.pdf
```

## Simulaciones antiguas

Hechas con valores que **ya no están** (golpe de 12, radios mayores, sin recargas por columna y
con las especiales lanzadas en cada ataque); se guardan solo como referencia. 300 duelos por
fila, los dos pájaros con stats al máximo (daño 6/6, 1,4 ataques/s, confianza 100; pájaro de
150 u y arena 16:9):

| Especial | Contra Roca: gana / dura | Contra Bola de fuego: gana / dura |
|---|---|---|
| Purgatorio | 46 % / 35 s | 56 % / 39 s |
| Relámpago en cadena | 46 % / 43 s | 58 % / 45 s |
| Toque helado | 51 % / 41 s | 62 % / 43 s |
| Lluvia de meteoros | 50 % / 35 s | 62 % / 38 s |
| *(referencia)* Roca contra Roca | 48 % / 36 s | — |

## Implementación

- **Datos:** `PetSkillsCatalog.combatGrid` (las 56, con su elemento y su `SkillRange`; las que
  tienen lógica propia en el duelo llevan además su `SpecialSkillEntity`, con sus tiempos y
  ritmos) y
  `PetProgressionEntity.equippedSkillIds` (las equipadas, en orden de hueco, guardadas en la
  partida; como mucho una por hueco, `PetSkillsCatalog.MAX_EQUIPPED` = 2). Las partidas antiguas
  tenían una sola, en `equippedSkillId`: al cargar pasa a su hueco.
- **Regla de equipar:** `PetSkillsCatalog.canEquip`, `slotOf` (hueco de cada columna,
  `SkillRange.isManual`) y `GameRules.equipSkill`; en el duelo, `PetSkillsCatalog.autoSkillFor`
  y `manualSkillFor`; en defensa, `PetSkillsCatalog.attacksFor`.
- **Assets:** `skill_<id>.png` (partícula: fila 0 proyectil, fila 1 impacto) y
  `skill_icon_<id>.png` (icono de la cuadrícula), generados con
  `python3 tools/skill_sprites/generate_skills.py` (con un elemento como argumento, p. ej.
  `blood`, solo regenera lo de ese elemento; con `cone`, solo los iconos de los conos, que no
  tienen hoja propia: usan la de su elemento), que también dibuja `ui_skills.png` (las espadas)
  y las hojas básicas de cada elemento, `skill_<elemento>.png` (con una fila 2 más: la capa de
  estado que se pinta sobre el enemigo quemado, ralentizado, etc.). Solo necesita Pillow (y numpy
  para la bola de fuego).
- **Formato de las hojas:** **6 frames por fila**, de **128 px** (o **192 px** las que se dibujan
  grandes en el duelo: halos, columna 5, Purgatorio y Prisma; `particles.LARGE_SHEETS`) (`SkillSheet.COLUMNS` en defensa y
  `ParticleSheet.COLUMNS` en el duelo; el lado del frame se deduce del ancho). El proyectil y la
  capa de estado van en bucle; el impacto se reproduce una vez (en defensa, 0,05 s por frame).
  `SkillSheetsTest` comprueba que todas las hojas tienen ese formato y que ningún frame está vacío.
- **Animaciones** (`tools/skill_sprites/particles.py`): cada frame se dibuja en tres capas (brillo
  y humo detrás, formas sólidas con el contorno oscuro del juego, destellos encima). Cada
  habilidad tiene su propio proyectil y, sobre todo, su propio impacto:

  | Habilidad | Proyectil | Impacto |
  |---|---|---|
  | Bola de fuego | Bola de llamas (Forge) con chispas detrás | Explosión redonda con onda expansiva y humo negro |
  | Láser de calor | Haz con núcleo blanco, pulsos que avanzan y aire que tiembla | Punto al rojo que se funde en el suelo y se enfría en una marca quemada |
  | Antorcha | Aro de fuego alrededor del pájaro con lenguas que salen hacia fuera y giran | El suelo prende: tres llamas brotan a destiempo y se apagan en ascuas |
  | Torre de fuego | Roca de magma con grietas incandescentes | Círculo de magma del que sube una columna de fuego |
  | Disparo de agua | Chorro ondulado con cabeza abultada | Corona de salpicadura, gotas en parábola y onda en el charco |
  | Aguja de hielo | Cristal facetado con un destello que lo recorre | Estalla en esquirlas angulosas que salen girando |
  | Enfriar | Anillo de agua alrededor del pájaro, con burbujas y cruces que lo recorren | Aro en el suelo; burbujas y cruces que suben flotando |
  | Glaciación | Copo de nieve girando | Brotan cristales de hielo en abanico |
  | Electricidad estática | Bola amarilla con arcos cortos que cambian en cada frame | Fogonazo con descargas ramificadas |
  | Megalochispa | Rayo azul largo y ramificado | Cae un rayo del cielo y deja una onda en el suelo |
  | Céfiro | Tres corrientes de viento girando alrededor del pájaro, con hojas en órbita | Remolino que se abre en espiral y lanza hojas |
  | Tornado | Embudo con bandas que bajan y piedras en órbita | Remolino de polvo que despide piedras |
  | Roca | Pedrusco facetado dando vueltas | Se parte en trozos que caen con gravedad |
  | Enraizar | Raíz que serpentea con espinas y hojas | Brotan raíces que se cierran en una jaula |
  | Piel de piedra | Anillo de polvo de piedra alrededor del pájaro con esquirlas de granito en órbita | Dos losas se cierran sobre el punto y se agrietan |
  | Bicho | Enjambre de tres bichos esquemáticos (como el icono `bug_report` de Material: silueta de un color con cabeza, antenas, tres patas por lado y franjas) | De un agujero salen cuatro bichos corriendo y revientan uno tras otro en estallidos tóxicos |
  | Purgatorio | Hoguera errante de llamas carmesí sobre un núcleo oscuro | Corro de llamas carmesí que brota y se apaga en humo morado |
  | Relámpago en cadena | Orbe de plasma violeta con tres nodos en órbita | El nodo se enciende con un anillo violeta (se ve en cada rebote) |
  | Toque helado | Virote de hielo con punta facetada y plumas de escarcha | Se forma un bloque de hielo hexagonal alrededor del punto |
  | Lluvia de meteoros | Roca con cráteres y larga cola de fuego | Fogonazo, cráter, onda expansiva y rocas despedidas |

  | Colmillo | Colmillo curvo de sangre con estela | Salpicadura de gotas |
  | Dardo de sangre | Dardo largo y fino que gotea | Salpicadura de gotas |
  | Amarre | Halo de espinas de sangre que gira | El aro se cierra de golpe y salpica |
  | Hemorragia | Charco de sangre arremolinado | Salpicadura que se extiende |
  | Vampirismo | Virote de sangre con punta afilada | Gotas absorbidas hacia el centro |
  | Orbe oscuro | Esfera negra con remolino violeta y dos motas en órbita | Salpicadura de tinta oscura |
  | Pesadilla | Murciélago visto desde arriba batiendo las alas | Se deshace en humo y salen murcielaguitos |
  | Drenar | Halo de niebla oscura con tentáculos hacia dentro | Motas claras absorbidas hacia el centro |
  | Tinieblas | Charco de oscuridad arremolinado con ojos que parpadean | Niebla oscura que se extiende |
  | Espectro | Silueta negra de pájaro con estela de sombra | Se rompe en plumas negras |
  | Destello | Estrella dorada de cuatro puntas que gira | Fogonazo en estrella |
  | Lanza de luz | Lanza dorada con punta de cristal | Pilar de luz que cae y anillo en el suelo |
  | Aura sagrada | Halo dorado con rombos que giran y rayos | Motas de luz que se juntan |
  | Juicio | Sello: doble círculo con estrella de seis puntas | Columna de luz y anillos |
  | Prisma | Escudo hexagonal de cristal con caras de colores | Esquirlas de colores |

  Las de sangre son sencillas (gotas y salpicaduras). Hoja de elemento `skill_blood.png` (gota
  que vuela; salpicadura; capa: gotitas de sangre, mientras le roban vida) e icono
  `ui_element_blood.png` (el de Sangría y el del elemento).

  Hojas de elemento nuevas: `skill_darkness.png` (orbe de sombra; implosión; capa: jirones de
  sombra que suben) y `skill_light.png` (orbe radiante; fogonazo de rayos; capa: aureola y
  estrellitas que giran).

  En el duelo, las especiales usan la fila 0 de su hoja para lo que dejan en la arena (las
  llamas, los virotes, los meteoritos al caer, el orbe, el halo, la zona, el prisma), y los
  relámpagos entre nodos se dibujan con código (`DuelRenderer`), en el mismo violeta, igual que
  el círculo de succión del Vampirismo (trazo fino rojo). La copia
  del Espectro es la hoja del propio pájaro teñida de negro. Los halos, zonas y prisma
  dejan el centro libre (van alrededor del pájaro o sobre la zona); en defensa, donde aún no
  tienen su lógica, esa misma fila vuela como proyectil.

- **Hojas hechas con Forge** (`FORGE_SHEETS` en `generate_skills.py`, que no las toca): de
  momento solo la **bola de fuego**. Su proyectil son 3 frames generados con Forge/Flux
  (`tools/skill_sprites/forge/fire_fireball_<n>.png`: el primero con txt2img y los otros con
  img2img sobre él, para que solo cambien las llamas); entre cada par se intercala un fundido de
  los dos para llegar a 6 frames distintos (1, 1-2, 2, 2-3, 3, 3-1). La monta
  `python3 tools/skill_sprites/forge_sheet.py fire_fireball`, que recorta el fondo blanco, añade
  las chispas y dibuja el impacto con `particles.py`.
- **Duelo (combate 1 contra 1):** la lógica está en `DuelGame` y `DuelSpecials.kt`; los
  valores, en `DuelBalance` y `SpecialSkillEntity.kt`. Lo que hace cada habilidad está en el
  catálogo de arriba.
- **Halos (columna 4):** la fila 0 de las siete (Antorcha, Enfriar, Céfiro, Piel de piedra,
  Amarre, Drenar, Aura sagrada) es un anillo con el centro libre. En el duelo se pinta en dos pasadas:
  la mitad de arriba por debajo del pájaro y la de abajo por encima, para que lo rodee.
- **Defensa:** todas, también las especiales, solo cambian la partícula y aplican el efecto
  básico de su elemento (sangre, oscuridad y luz son allí un golpe normal: las mascotas de
  defensa no tienen vida que recuperar y los enemigos no tienen confianza ni disparan).
- **Pendiente:** lo marcado como *pendiente* en el catálogo (columnas 4 y 5 de fuego y aire, y
  que Enraizar sujete) y el de las especiales en defensa (ver
  [reglas-pendientes.md](reglas-pendientes.md)).
