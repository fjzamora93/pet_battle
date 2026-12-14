# Simulaciones de equilibrio del duelo 1v1

Última actualización: 2026-12-14.

Este documento explica cómo se simulan los duelos para medir el equilibrio entre elementos, qué
genera cada herramienta y el **historial de ajustes** de balance que se han hecho a partir de las
simulaciones, con los resultados que dio cada uno. Las reglas vigentes están en
[reglas-de-combate.md](../reglas-de-combate.md) y [habilidades.md](../habilidades.md); aquí solo se
recoge el porqué de los cambios y sus números.

## Cómo se simula

La simulación es `composeApp/src/desktopTest/kotlin/com/petbattle/SkillMatchupSimulation.kt`. No es
un test normal: cada parte solo corre si existe su fichero «disparador» en `composeApp/build/sim/`.

- Cada duelo enfrenta a dos pájaros con **los mismos stats** (un pájaro sano de nivel 5, 100 de
  vida) y **una sola habilidad**, la de ese nivel de su elemento, como automática y sin mejoras.
- Se usa el mismo `DuelGame` que el juego, en pasos de 1/30 s, con el límite de tiempo del duelo
  (`FIGHT_TIME_LIMIT_SECONDS` = 120 s: gana quien tenga más vida).
- Se alterna quién es «jugador» y quién «rival», para que el lado no cuente.
- Se anotan los duelos que **llegan a los 120 s** (columna `timeouts`), y las gráficas los muestran.

| Disparador | Qué simula | Resultado (`composeApp/build/sim/`) |
|---|---|---|
| `RUN` | Todos los niveles (columnas 0–6), cada elemento contra cada rival, 20 duelos por pareja | `matchups.csv` |
| `RUN_LEVEL0` | Nivel 0 (básicas), cada pareja de elementos distintos, 100 duelos | `level0.csv` |
| `RUN_LEVEL1` | Nivel 1 (corto alcance), 100 duelos por pareja | `level1.csv` |
| `RUN_LEVEL2` | Nivel 2 (conos), 100 duelos por pareja | `level2.csv` |
| `RUN_LEVEL3` | Nivel 3 (largo alcance), 100 duelos por pareja | `level3.csv` |

Para lanzarla (no la ejecutes a la vez que otros tests: comparten `build/`):

```sh
touch composeApp/build/sim/RUN_LEVEL0   # o los que se quieran
./gradlew :composeApp:desktopTest --tests 'com.petbattle.SkillMatchupSimulation' --rerun
rm composeApp/build/sim/RUN*            # para que la suite normal no la repita
```

Gráficas (PDF, en esta carpeta):

```sh
python3 tools/simulations/duelos_por_nivel.py . docs/simulaciones/duelos-por-nivel.pdf   # de matchups.csv
python3 tools/simulations/duelos_nivel_0.py . docs/simulaciones/duelos-nivel-<n>.pdf <n>  # de level<n>.csv
python3 tools/simulations/duelos_sin_oscuridad.py . docs/simulaciones/duelos-sin-oscuridad.pdf  # niveles 0-3 sin oscuridad
```

| PDF | Qué muestra |
|---|---|
| `combate-mas-intenso.pdf` | Informe inicial: cómo acortar los combates (propuesta del frenesí) |
| `duelos-por-nivel.pdf` | Mapas de calor de `matchups.csv`, una página por nivel |
| `duelos-nivel-<n>.pdf` | Mapa de calor del nivel *n* (100 duelos por pareja) y % de victorias por elemento |
| `duelos-sin-oscuridad.pdf` | Los niveles 0–3 sin los duelos de la oscuridad (no se vuelve a simular): resumen de medias con y sin ella, y un mapa 7 × 7 por nivel. Sirve para ver el equilibrio de los demás sin que la oscuridad hunda sus medias. Con un 3.er argumento se puede quitar otro elemento |

Los elementos van siempre en el orden de `PetElement`: fuego, aire, electricidad, agua, tierra,
luz, oscuridad y sangre.

## Historial de ajustes

Cada ajuste, por orden. Los porcentajes son de victorias de cada elemento en ese nivel (100 duelos
por pareja); el 50 % es el equilibrio.

### 1. Frenesí (pico y garras se afilan en el duelo)

**Problema:** combates largos, sobre todo entre elementos defensivos (tierra contra tierra llegaba
al límite de tiempo). **Cambio:** pico y garras se afilan durante el duelo; por encima de 100 el
daño se multiplica (frenesí). Primero con una gracia inicial en la que todos llegan a 100 sin
ventaja para el que ya venía afilado. Detalle en el informe `combate-mas-intenso.pdf`.

- El frenesí iba demasiado rápido: se **bajó a la mitad** (+5/s) y la gracia se fijó en **10 s**.
  Durante la gracia se afila a +10/s (lo justo para que todos lleguen a 100 a los 10 s).
- Resultado: ×2 a los 30 s, ×3 a los 50 s, ×5 a los 90 s. Casi ningún duelo de los niveles 0–3
  llega a los 120 s (entre 0 y 9 de 2.800 por nivel).

### 2. Luz: confianza extra en vez de «romper»

**Cambio:** se quitó la probabilidad fija de romper de la luz. Cada acierto de luz sube la
confianza (+5, +10, +15…, sin tope); lo que pasa de 100 es el extra de luz: probabilidad de romper
ataques y golpe crítico. Romper o hacer un crítico la devuelve a 100 (el crítico también la vuelve
a subir).

### 3. Fuego por ticks

**Cambio:** la quemadura va en ticks de 0,25 s: 12 ticks (3 s) con el daño de un golpe, +1 tick por
cada acierto de fuego anterior; una quemadura nueva suma lo que le quedaba a la anterior.

### 4. Silencio de la oscuridad: de 1 s a 0,75 s

**Problema:** la oscuridad dominaba los niveles 0 y 1 (75–77 %): cada golpe retrasa todas las
recargas del rival. **Cambio:** silencio de 0,75 s. **Resultado:** apenas cambia (nivel 0: 75 %,
nivel 1: 74 % en `matchups.csv`). El problema sigue abierto (ver «Pendiente»).

### 5. Sangre y agua con el sistema de ticks del fuego

**Problema:** la sangre dominaba el nivel 2 (84 %): hacía el daño entero al momento y además robaba
la mitad en 5 s. **Cambio:** un sistema de ticks común (`DOT_TICK_SECONDS` = 0,25 s,
`DOT_BASE_TICKS` = 12) para fuego, sangre y agua. La sangre deja de hacer daño al momento: reparte
el daño del golpe en ticks como el fuego, se acumula, y quien golpea se cura el 50 % de cada tick
(`BLOOD_HEAL_FRACTION`). El agua pasa de ticks de 0,5 s a ticks de 0,25 s.

| Nivel | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 0 antes | 56 | 42 | 41 | 39 | 51 | 44 | 75 | 52 |
| 0 después | 57 | 42 | 43 | 33 | 52 | 47 | 76 | 50 |
| 1 después | 48 | 42 | 60 | 30 | 52 | 39 | 82 | 49 |
| 2 antes | 68 | 23 | 47 | 27 | 55 | 49 | 47 | 84 |
| 2 después | 73 | 25 | 50 | 23 | 61 | 55 | 48 | 65 |
| 3 después | 49 | 42 | 47 | 38 | 53 | 45 | 78 | 47 |

La sangre queda en la media; el agua se queda como el elemento más flojo en todos los niveles.

### 6. Tierra +4 % y freno del agua acumulable

**Cambio:** la tierra da **+4 %** de resistencia por golpe (antes +5 %; tope 80 %). El freno del agua
**se acumula**: un mojado nuevo suma su −30 % al freno que le quedaba (dos golpes seguidos: −60 %),
con un tope de **−80 %** (`WATER_MAX_SLOW`), además de sumar sus ticks.

| Nivel | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 0 antes | 57 | 42 | 43 | 33 | 52 | 47 | 76 | 50 |
| **0 después** | 53 | 39 | 40 | **70** | 36 | 41 | 74 | 47 |
| 1 antes | 48 | 42 | 60 | 30 | 52 | 39 | 82 | 49 |
| **1 después** | 43 | 38 | 54 | **70** | 36 | 36 | 80 | 43 |
| 2 antes | 73 | 25 | 50 | 23 | 61 | 55 | 48 | 65 |
| **2 después** | 75 | 25 | 52 | 30 | 44 | 56 | 50 | 69 |
| 3 antes | 49 | 42 | 47 | 38 | 53 | 45 | 78 | 47 |
| **3 después** | 45 | 38 | 43 | **84** | 34 | 39 | 74 | 42 |

Duelos que llegan a 120 s: 0 en los niveles 0, 1 y 3; 6 en el nivel 2.

El freno acumulable da la vuelta al agua: pasa de la más floja a dominar los niveles 0, 1 y 3
(70–84 %), porque con disparos seguidos deja al rival casi parado (−80 % de vuelo **y** de
ataque). En el nivel 2 (conos, que golpean menos a menudo) apenas se nota (30 %). La tierra baja a
34–44 %.

### 7. Tope del freno del agua: de −80 % a −50 %

**Problema:** con el tope en −80 % el agua dominaba los niveles 0, 1 y 3. **Cambio:**
`WATER_MAX_SLOW` = 0,5. Dos golpes seguidos ya llegan al tope (−30 % + −30 %, que se queda en −50 %).

| Nivel | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 0 (tope −80 %) | 53 | 39 | 40 | 70 | 36 | 41 | 74 | 47 |
| **0 (tope −50 %)** | 56 | 43 | 42 | **51** | 39 | 43 | 76 | 50 |
| 1 (tope −80 %) | 43 | 38 | 54 | 70 | 36 | 36 | 80 | 43 |
| **1 (tope −50 %)** | 46 | 41 | 58 | **52** | 38 | 38 | 81 | 46 |
| 2 (tope −80 %) | 75 | 25 | 52 | 30 | 44 | 56 | 50 | 69 |
| **2 (tope −50 %)** | 75 | 26 | 51 | **27** | 44 | 56 | 50 | 70 |
| 3 (tope −80 %) | 45 | 38 | 43 | 84 | 34 | 39 | 74 | 42 |
| **3 (tope −50 %)** | 48 | 42 | 45 | **63** | 37 | 42 | 78 | 46 |

Duelos que llegan a 120 s: 0 en los niveles 0, 1 y 3; 5 en el nivel 2.

El agua queda equilibrada en los niveles 0 y 1 (51–52 %), algo alta en el 3 (63 %) y baja en el 2
(27 %, los conos golpean poco y el freno no llega a acumularse).

### 8. Tierra otra vez a +5 %

**Problema:** con +4 % la tierra quedaba floja en todos los niveles (37–44 %). **Cambio:**
`RESISTANCE_PER_EARTH_HIT` vuelve a 0,05.

| Nivel | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 0 | 54 | 41 | 40 | 50 | **49** | 43 | 76 | 48 |
| 1 | 45 | 40 | 57 | 51 | **47** | 37 | 81 | 44 |
| 2 | 73 | 26 | 49 | 26 | **59** | 54 | 49 | 65 |
| 3 | 45 | 39 | 43 | 61 | **50** | 41 | 78 | 44 |

Duelos que llegan a 120 s: 2 en el nivel 0, 0 en el 1 y el 3, 7 en el 2.

**Electricidad:** nunca dominó salvo en el nivel 1 (59 % al principio, 57 % ahora). En el nivel 0
ha ido bajando poco a poco (51 % → 47 % con el cambio de la luz → 43 % con el frenesí → 40 %). Su
efecto es una bola de nieve lenta (+5 % de velocidad de ataque por golpe, tope a los 16 golpes) y
el frenesí acorta los duelos antes de que rinda. Además, la oscuridad la anula (le gana el 80–83 %:
el silencio retrasa cada recarga y se come la velocidad de ataque ganada) y el agua frena también
el ataque.

### 9. Electricidad +8 % y la luz absorbe en vez de romper

**Problema:** la electricidad estaba floja en los niveles 0 y 3 (40–43 %): su bola de nieve de
velocidad de ataque no rendía antes de que el frenesí cerrara el duelo. La luz también iba por
debajo (37–54 %). **Cambio:**

- Electricidad: **+8 %** de velocidad de ataque por golpe (`ELECTRIC_ATTACK_PER_HIT`; tope +80 %, a
  los 10 golpes).
- Luz: un proyectil de luz que «rompería» un ataque enemigo (con su extra de luz) ahora lo
  **absorbe**: suma el **50 %** de su daño al golpe que dará si acierta (se acumula) y se hace un
  **50 % más grande** (impacto y alcance para absorber), con una partícula auxiliar de luz cargada
  (`LIGHT_ABSORB_DAMAGE_FRACTION`, `LIGHT_ABSORB_SIZE_FACTOR`).

| Nivel | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 0 antes | 54 | 41 | 40 | 50 | 49 | 43 | 76 | 48 |
| **0 después** | 50 | 37 | **50** | 48 | 45 | **54** | 73 | 44 |
| 1 antes | 45 | 40 | 57 | 51 | 47 | 37 | 81 | 44 |
| **1 después** | 42 | 36 | **64** | 49 | 45 | **47** | 79 | 39 |
| 2 antes | 73 | 26 | 49 | 26 | 59 | 54 | 49 | 65 |
| **2 después** | 70 | 23 | **66** | 24 | 57 | 51 | 45 | 64 |
| 3 antes | 45 | 39 | 43 | 61 | 50 | 41 | 78 | 44 |
| **3 después** | 40 | 36 | **51** | 57 | 45 | **55** | 76 | 41 |

Duelos que llegan a 120 s: 2 en el nivel 0, 0 en el 1 y el 3, 7 en el 2.

La electricidad sube a la media en los niveles 0 y 3, pero se pasa en el 1 (64 %) y el 2 (66 %).
La luz sube 7–14 puntos en los niveles 0, 1 y 3 (47–55 %).

### 10. Sangre: curación creciente

**Cambio:** quien golpea con sangre se cura el 50 % de cada tick con su primer acierto, y **+5 %
con cada acierto siguiente** (55 %, 60 %…), sin tope (`BLOOD_HEAL_PER_HIT`, `DuelFlyer.bloodHeal`).

| Nivel | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 0 antes | 50 | 37 | 50 | 48 | 45 | 54 | 73 | 44 |
| **0 después** | 48 | 36 | 49 | 47 | 44 | 53 | 73 | **51** |
| 1 antes | 42 | 36 | 64 | 49 | 45 | 47 | 79 | 39 |
| **1 después** | 39 | 35 | 64 | 48 | 44 | 45 | 79 | **47** |
| 2 antes | 70 | 23 | 66 | 24 | 57 | 51 | 45 | 64 |
| **2 después** | 68 | 23 | 64 | 23 | 53 | 49 | 45 | **74** |
| 3 antes | 40 | 36 | 51 | 57 | 45 | 55 | 76 | 41 |
| **3 después** | 38 | 34 | 50 | 55 | 44 | 54 | 75 | **49** |

Duelos que llegan a 120 s: 2 en el nivel 0, 0 en el 1 y el 3, 7 en el 2.

La sangre sube 7–10 puntos y queda en la media en los niveles 0, 1 y 3 (47–51 %), pero en el nivel 2
(conos) pasa a dominar (74 %).

### 11. Aire con retroceso y silencio de la oscuridad a 0,5 s

**Problema:** el aire iba flojo en todos los niveles (23–36 %): su empujón alejaba al rival y le
costaba volver a acertarle. La oscuridad seguía dominando los niveles 0, 1 y 3 (73–79 %).
**Cambio:**

- Aire: ya no empuja al rival en el duelo. Al **disparar** un proyectil de aire, el que dispara
  sale despedido **180 unidades** hacia atrás en 0,25 s (`AIR_RECOIL_DISTANCE`,
  `AIR_RECOIL_SECONDS`). El cono de aire no lo para ni lo despide.
- Oscuridad: silencio de **0,5 s** (`DARK_SILENCE_SECONDS`).

| Nivel | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 0 antes | 48 | 36 | 49 | 47 | 44 | 53 | 73 | 51 |
| **0 después** | 49 | **49** | 46 | 46 | 43 | 53 | **64** | 50 |
| 1 antes | 39 | 35 | 64 | 48 | 44 | 45 | 79 | 47 |
| **1 después** | 35 | **68** | 60 | 42 | 40 | 43 | **70** | 42 |
| 2 antes | 68 | 23 | 64 | 23 | 53 | 49 | 45 | 74 |
| **2 después** | 70 | **14** | 64 | 27 | 56 | 54 | **38** | 76 |
| 3 antes | 38 | 34 | 50 | 55 | 44 | 54 | 75 | 49 |
| **3 después** | 36 | **49** | 50 | 55 | 40 | 54 | **67** | 49 |

Duelos que llegan a 120 s: 1 en el nivel 0, 3 en el 1, 5 en el 2 y 1 en el 3.

El aire queda en la media con la básica y el largo alcance (49 %), se pasa con el corto alcance
(68 %) y se hunde con el cono (14 %). Hipótesis, sin comprobar: con el corto alcance, el retroceso
lo saca del alcance corto del rival; con el cono, al no pararse, el cono se mueve con él y el rival
se le escapa. La oscuridad baja
9 puntos, pero sigue alta en los niveles 0, 1 y 3 (64–70 %).

### 12. Retroceso del aire: de 180 a 100 unidades

**Cambio:** `AIR_RECOIL_DISTANCE` = 100.

| Nivel | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 0 (180) | 49 | 49 | 46 | 46 | 43 | 53 | 64 | 50 |
| **0 (100)** | 48 | **44** | 47 | 48 | 44 | 54 | 65 | 50 |
| 1 (180) | 35 | 68 | 60 | 42 | 40 | 43 | 70 | 42 |
| **1 (100)** | 37 | **54** | 63 | 44 | 41 | 46 | 72 | 43 |
| 2 (sin cambios: el cono no tiene retroceso) | 70 | 14 | 64 | 27 | 56 | 54 | 38 | 76 |
| 3 (180) | 36 | 49 | 50 | 55 | 40 | 54 | 67 | 49 |
| **3 (100)** | 39 | **40** | 52 | 56 | 41 | 56 | 67 | 49 |

Duelos que llegan a 120 s: 1 en el nivel 0, 3 en el 1, 5 en el 2 y 1 en el 3.

Con menos retroceso, el aire baja: 44 % (básica), 54 % (corto alcance) y 40 % (largo alcance).

## Pendiente

- **Oscuridad**: aún alta en los niveles 0, 1 y 3 (65–72 %) con el silencio de 0,5 s.
- **Aire**: hundido con el cono (14 %); algo bajo con la básica y el largo alcance (40–44 %).
- **Electricidad**: alta en los niveles 1 y 2 (63–64 %).
- **Nivel 2**: la sangre (76 %) y el fuego (70 %) por encima; el aire (14 %) y el agua (27 %) por debajo.
