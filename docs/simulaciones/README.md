# Simulaciones de equilibrio del duelo 1v1

Última actualización: 2026-12-18.

Este documento explica cómo se simulan los duelos para medir el equilibrio entre elementos, qué
genera cada herramienta y el **historial de ajustes** de balance que se han hecho a partir de las
simulaciones, con los resultados que dio cada uno. Las reglas vigentes están en
[reglas-de-combate.md](../reglas-de-combate.md) y [habilidades.md](../habilidades.md); aquí solo se
recoge el porqué de los cambios y sus números.

## Cómo se simula

La simulación es `composeApp/src/desktopTest/kotlin/com/petbattle/SkillMatchupSimulation.kt`. No es
un test normal: cada parte solo corre si existe su fichero «disparador» en `composeApp/build/sim/`.

- Cada duelo enfrenta a dos pájaros con **los mismos stats** (un pájaro sano de nivel 5, 100 de
  vida) y **una sola habilidad**, la de esa columna de su elemento, sin mejoras y **nada más**:
  - una **activa** va como automática (aunque sea de las pensadas como manuales) y **sin pasiva**:
    chocar no hace nada;
  - una **pasiva** va en el hueco pasivo y **sin ninguna activa**: solo cuenta lo que hace al
    chocar (P1) o su aura (P2, sin mejoras).
- Se usa el mismo `DuelGame` que el juego, en pasos de 1/30 s, con el límite de tiempo del duelo
  (`FIGHT_TIME_LIMIT_SECONDS` = 120 s: gana quien tenga más vida; con la misma vida, el
  «jugador», así que entre dos que no se pueden hacer daño sale un 50 %).
- Se alterna quién es «jugador» y quién «rival», para que el lado no cuente.
- Se anotan los duelos que **llegan a los 120 s** (columna `timeouts`), y las gráficas los muestran.

| Disparador | Qué simula | Resultado (`composeApp/build/sim/`) |
|---|---|---|
| `RUN` | Todas las columnas (P1, P2 y 1–6), cada elemento contra cada rival, 20 duelos por pareja | `matchups.csv` |
| `RUN_P1`, `RUN_P2` | Solo la pasiva de nivel 1 (al chocar) o de nivel 2 (aura), cada pareja de elementos distintos, 100 duelos | `level_P1.csv`, `level_P2.csv` |
| `RUN_1` … `RUN_6` | Solo la activa de ese nivel (1 básica, 2 corto alcance, 3 largo alcance, 4 cono, 5 área, 6 especial), 100 duelos por pareja | `level_1.csv` … `level_6.csv` |
| `RUN_P1_1`, `RUN_P1_2`, `RUN_P1_3` | La pasiva de nivel 1 (al chocar) **y** la activa 1, 2 o 3 como automática (`simulateTouchWithActives`; el cono no), 100 duelos por pareja | `level_P1_1.csv` … `level_P1_3.csv` |
| `RUN_P2_1` | El aura (pasiva 2, sin mejoras) **y** la básica como automática (`simulateTouchWithActives`), 100 duelos por pareja | `level_P2_1.csv` |

Lo más cómodo es el script `tools/simulations/simular.sh`, que lo hace todo en local (Gradle para
simular, Python para los PDF; unos 20 s): guarda los CSV anteriores en `composeApp/build/sim/antes/`,
simula las columnas pedidas, enseña la tabla de victorias comparada con la anterior
(`tools/simulations/resumen.py`) y regenera sus PDF:

```sh
tools/simulations/simular.sh P1 1 2 3 P1_1 P1_2 P1_3                  # todos los elementos
tools/simulations/simular.sh --elemento fire P1 1 2 3 P1_1 P1_2 P1_3  # la tabla, solo del fuego
```

A mano (no la ejecutes a la vez que otros tests: comparten `build/`):

```sh
touch composeApp/build/sim/RUN_P1 composeApp/build/sim/RUN_1   # o los que se quieran
./gradlew :composeApp:desktopTest --tests 'com.petbattle.SkillMatchupSimulation' --rerun
rm composeApp/build/sim/RUN*            # para que la suite normal no la repita
```

Gráficas (PDF, en esta carpeta):

```sh
python3 tools/simulations/duelos_por_nivel.py . docs/simulaciones/duelos-por-nivel.pdf   # de matchups.csv
python3 tools/simulations/duelos_nivel.py . docs/simulaciones/duelos-pasiva-1.pdf P1      # de level_P1.csv
python3 tools/simulations/duelos_nivel.py . docs/simulaciones/duelos-activa-2.pdf 2       # de level_2.csv
python3 tools/simulations/duelos_nivel.py . docs/simulaciones/duelos-pasiva-1-activa-3.pdf P1_3  # de level_P1_3.csv
python3 tools/simulations/duelos_sin_oscuridad.py . docs/simulaciones/duelos-sin-oscuridad.pdf  # las columnas simuladas, sin oscuridad
```

| PDF | Qué muestra |
|---|---|
| `combate-mas-intenso.pdf` | Informe inicial: cómo acortar los combates (propuesta del frenesí) |
| `duelos-por-nivel.pdf` | Mapas de calor de `matchups.csv`, una página por columna (de antes de las pasivas: está por regenerar) |
| `duelos-pasiva-<n>.pdf` | Mapa de calor de la pasiva de nivel *n* sola (100 duelos por pareja) y % de victorias por elemento |
| `duelos-activa-<n>.pdf` | Lo mismo con la activa de nivel *n* sola |
| `duelos-pasiva-1-activa-<n>.pdf` | Lo mismo con la pasiva 1 y la activa *n* (1, 2 o 3) juntas |
| `duelos-sin-oscuridad.pdf` | Las columnas simuladas sin los duelos de la oscuridad (no se vuelve a simular): resumen de medias con y sin ella, y un mapa 7 × 7 por columna. Sirve para ver el equilibrio de los demás sin que la oscuridad hunda sus medias. Con un 3.er argumento se puede quitar otro elemento |

Los elementos van siempre en el orden de `PetElement`: fuego, aire, electricidad, agua, tierra,
luz, oscuridad y sangre.

## Historial de ajustes

Cada ajuste, por orden. Los porcentajes son de victorias de cada elemento en ese nivel (100 duelos
por pareja); el 50 % es el equilibrio. **Hasta el ajuste 12**, la cuadrícula no tenía pasivas: el
«nivel 0» era la básica (hoy activa 1), el 1 el corto alcance (activa 2), el 2 el cono (hoy activa 4)
y el 3 el largo alcance (hoy activa 3), y **todo pájaro aplicaba el efecto de su elemento al chocar**.
En los ajustes 13 y 14 la activa 3 era aún el **cono** y la 4 el **largo alcance**; desde el 15
es al revés (largo alcance, 3; cono, 4).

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

### 13. Cuadrícula en dos tablas: pasivas y activas

**Cambio** (no de balance, pero cambia lo que se mide): la cuadrícula se separa en **pasivas**
(P1: al chocar, una nueva por elemento; P2: los halos, antes columna 4) y **activas** (1 a 6:
básica, corto alcance, cono, largo alcance, área y especial). Cada pájaro lleva tres huecos:
pasiva, automática y manual. El efecto al chocar **ya no es automático por elemento**: solo lo
aplica quien lleva una pasiva de nivel 1 (y la de sangre, Espinas, ahora roba vida al chocar;
antes la sangre no hacía nada al chocar). La simulación pasa a medir **cada habilidad sola**: las
activas, sin pasiva (sin efecto al chocar), y las pasivas, sin ninguna activa.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| **P1** (solo al chocar) | **86** | 36 | 36 | 36 | 36 | 36 | 36 | **100** | 1.891 |
| **P2** (solo el halo) | 57 | 42 | 47 | 48 | 46 | **7** | 66 | **86** | 959 |
| 1 antes (básica + choque) | 48 | 44 | 47 | 48 | 44 | 54 | 65 | 50 | 1 |
| **1 ahora** (solo básica) | **29** | 54 | 54 | 44 | 42 | 51 | 57 | **69** | 0 |
| 2 antes | 37 | 54 | 63 | 44 | 41 | 46 | 72 | 43 | 3 |
| **2 ahora** | **25** | **65** | 61 | 46 | 35 | 42 | 65 | **61** | 0 |
| 3 antes | 70 | 14 | 64 | 27 | 56 | 54 | 38 | 76 | 5 |
| **3 ahora** | **34** | **31** | 64 | 25 | 60 | 51 | 42 | **92** | 10 |
| 4 antes | 39 | 40 | 52 | 56 | 41 | 56 | 67 | 49 | 1 |
| **4 ahora** | **28** | 51 | 54 | 54 | 40 | 52 | 59 | **62** | 0 |

Lectura:

- **P1**: solo el fuego y la sangre hacen daño al chocar; los otros seis no pueden ganar (solo
  empatan entre ellos, que el desempate por lado deja en 50 %: de ahí su 36 %). La sangre gana
  incluso al fuego (se cura de lo que roba).
- **P2**: el Aura sagrada (luz) no golpea, solo protege: 7 %. Amarre (sangre) devuelve daño y roba
  vida: 86 %. Más de un tercio de los duelos llegan a los 120 s (los halos solo golpean si el
  rival los toca).
- **Activas**: sin el efecto al chocar, el **fuego cae** en todas (25–34 %: su quemadura al
  chocar le daba mucho) y la **sangre sube** (61–92 %: ya no sufre las quemaduras y frenos al
  chocar de los demás). La oscuridad baja algo (57–65 % en 1, 2 y 4). El aire mejora con el cono
  (14 → 31 %).

### 14. La pasiva al chocar da un golpe entero

**Problema:** con la P1 sola, solo el fuego y la sangre hacían daño; los demás no podían ganar.
**Cambio:** el choque con una P1 es **un golpe de su elemento**, como un acierto (`strike`): 1
golpe de daño con su efecto, lo que el elemento da a quien golpea, siempre acierta y cuenta como
acierto de su elemento (más ticks, curación de la sangre, crítico de la luz).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1 antes (solo efecto) | 86 | 36 | 36 | 36 | 36 | 36 | 36 | 100 | 1.891 |
| **P1 ahora** (golpe entero) | 51 | **25** | **25** | **23** | **86** | 66 | **25** | **100** | 452 |
| P2 (sin cambios) | 57 | 42 | 47 | 48 | 46 | 7 | 66 | 86 | 959 |

Lectura: **el choque es mutuo**, así que dos pasivas que solo hacen daño se quitan lo mismo y
acaban empatadas a vida (aire, electricidad, agua y oscuridad entre sí: 50 % por el desempate de
lado; de ahí su ~25 %). Ganan las que crecen con cada choque: la **sangre** (se cura, 100 %), la
**tierra** (acumula resistencia: gana a todos menos a la sangre, 86 %), la **luz** (críticos, 66 %)
y el **fuego** (las quemaduras se acumulan y añaden ticks, 51 %). Los efectos de ritmo (velocidad
de ataque, de vuelo, freno, silencio) no sirven sin activas, como se esperaba. Siguen 452 duelos
de 2.800 llegando a los 120 s: con los choques espaciados (0,8 s mínimo) el daño es lento.

### 15. Largo alcance pasa a activa 3 y cono a activa 4; pasiva 1 + activa

**Cambio** (no de balance): se cambian de columna el largo alcance (ahora **activa 3**, automática,
recarga 1,5 s, cuesta 3 puntos en la campaña) y el cono (ahora **activa 4**, manual, 5 s, cuesta
4). Los resultados de cada una sola no cambian (solo su número). Además se simula por primera vez
**cómo se juega**: la **pasiva 1** (al chocar) **con una activa** automática (1, 2 o 3; el cono se
deja fuera), cada pájaro con la de su elemento.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 1 sola (básica) | 29 | 54 | 54 | 44 | 42 | 51 | 57 | 69 | 0 |
| **P1 + 1** | **28** | 44 | 47 | 47 | 49 | 55 | 55 | **76** | 0 |
| 2 sola (corto alcance) | 25 | 65 | 61 | 46 | 35 | 42 | 65 | 61 | 0 |
| **P1 + 2** | **24** | 53 | 61 | 43 | 46 | 45 | 64 | **64** | 0 |
| 3 sola (largo alcance) | 28 | 51 | 54 | 54 | 40 | 52 | 59 | 62 | 0 |
| **P1 + 3** | **22** | 40 | 50 | 57 | 48 | 53 | 60 | **69** | 0 |
| 4 sola (cono; antes 3) | 34 | 31 | 64 | 25 | 60 | 51 | 42 | 92 | 10 |

Lectura:

- La pasiva **no salva al fuego** (22–28 %): las Brasas al chocar no compensan lo que pierde con
  los disparos.
- La **sangre** sube aún más (64–76 %): Espinas le cura en cada choque, además de sus aciertos.
- La **tierra** gana 7–11 puntos (46–49 %): el Caparazón le acumula resistencia en los choques.
- El **aire** pierde 10–12 puntos (40–53 %): Viento a favor le da vuelo y proyectil al chocar, pero
  el choque es mutuo y se lleva el golpe del rival.
- La **oscuridad** sigue alta (55–64 %); electricidad, agua y luz, cerca del 50 %.
- Ningún duelo llega a los 120 s: con una activa, el daño ya no depende solo de los choques.

### 16. El fuego estalla

**Problema:** el fuego era el más flojo en todo (22–35 %). Por golpe quitaba algo más que los
demás (los ticks de más), pero **acertaba menos** (6–7 aciertos por duelo frente a 9: el agua lo
frena, la electricidad lo paraliza, la oscuridad le hace fallar y el aire lo esquiva; su efecto no
estorba al rival) y su daño **llegaba tarde**: al perder, le quedaban 5–20 puntos de quemadura sin
hacer (contra la tierra, además, la resistencia acumulada recorta los ticks que van llegando).
**Cambio:** un acierto de fuego sobre un rival que **ya arde** hace **estallar** la quemadura
(`DuelGame.burn`): le quita de golpe lo que le quedaba más toda la quemadura nueva (con sus ticks de
más) y deja de arder, con una animación de estallido en llamas. El daño total es el mismo, pero
con más *burst*.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1 antes | 51 | 25 | 25 | 23 | 86 | 66 | 25 | 100 | 452 |
| **P1 ahora** | **54** | 24 | 24 | 23 | 86 | 65 | 24 | 100 | 452 |
| 1 antes | 29 | 54 | 54 | 44 | 42 | 51 | 57 | 69 | 0 |
| **1 ahora** | **35** | 53 | 52 | 43 | 41 | 50 | 57 | 67 | 0 |
| 2 antes | 25 | 65 | 61 | 46 | 35 | 42 | 65 | 61 | 0 |
| **2 ahora** | **32** | 63 | 61 | 46 | 34 | 42 | 64 | 59 | 0 |
| 3 antes | 28 | 51 | 54 | 54 | 40 | 52 | 59 | 62 | 0 |
| **3 ahora** | **32** | 50 | 53 | 54 | 39 | 52 | 59 | 61 | 0 |
| P1 + 1 antes | 28 | 44 | 47 | 47 | 49 | 55 | 55 | 76 | 0 |
| **P1 + 1 ahora** | **38** | 43 | 45 | 45 | 48 | 53 | 53 | 74 | 0 |
| P1 + 2 antes | 24 | 53 | 61 | 43 | 46 | 45 | 64 | 64 | 0 |
| **P1 + 2 ahora** | **38** | 51 | 59 | 40 | 44 | 43 | 63 | 61 | 0 |
| P1 + 3 antes | 22 | 40 | 50 | 57 | 48 | 53 | 60 | 69 | 0 |
| **P1 + 3 ahora** | **35** | 38 | 48 | 56 | 46 | 51 | 59 | 67 | 0 |

La P2 (halos) y la activa 4 (cono) no cambian: con 5 s de recarga, la quemadura (3 s) ya se ha
apagado cuando llega el siguiente golpe, así que nunca estalla.

Lectura: el fuego sube **4–7 puntos con una activa sola** y **10–14 con la pasiva 1 + activa**
(Brasas al chocar más los disparos encadenan prendidas y estallidos). Sigue por debajo del 50 %
(32–38 %) y sigue siendo el último, pero ya cerca del siguiente: en P1 + 2 está a 2 puntos del
agua (40 %) y en P1 + 3, a 3 del aire (38 %).

### 17. El estallido suma 2 ticks

**Cambio:** un acierto de fuego que hace estallar una quemadura suma **2 ticks** (no 1) a las
quemaduras siguientes de ese pájaro (`FIRE_BURST_EXTRA_TICKS`). Solo cambian los duelos del fuego
(los demás dan lo mismo: mismas semillas).

| Columna | Fuego antes | Fuego ahora |
|---|---|---|
| P1 | 54 | **55** |
| 1 | 35 | **38** |
| 2 | 32 | **37** |
| 3 | 32 | **39** |
| P1 + 1 | 38 | **48** |
| P1 + 2 | 38 | **45** |
| P1 + 3 | 35 | **44** |

Lectura: con la pasiva 1 + activa (como se juega) el fuego queda casi en el equilibrio (44–48 %);
con una activa sola, aún bajo (37–39 %).

### 18. Las auras nuevas: placas y segundo efecto

**Cambio** (de reglas): las auras (pasiva 2) pasan a ser **placas que giran** (1 sin mejoras, un
cuarto del anillo). Si una toca al rival, le da el golpe de la pasiva 1 de su elemento, los dos
rebotan y el aura se apaga 5 s; si toca un ataque, un **33 %** de su segundo efecto (Geomancia
bloquea, Antorcha estalla, Céfiro despide, Enfriar hiela el proyectil, Electricidad estática
devuelve un rayo, Aura sagrada absorbe y cura, Velo crece, Amarre devuelve la mitad). Se quitan la
inmunidad de la antigua Piel de piedra, el robo de confianza de Drenar y el reflejo continuo del
Amarre. Se simula por primera vez **el aura con la básica** (`RUN_P2_1`,
`duelos-pasiva-2-activa-1.pdf`), y se repite el aura sola (`RUN_P2`).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2 sola (halo antiguo) | 57 | 42 | 47 | 48 | 46 | **7** | 66 | **86** | 959 |
| **P2 sola (aura nueva)** | 48 | 42 | 45 | 43 | 52 | **51** | 46 | 74 | 1569 |
| 1 sola (básica) | 38 | 53 | 52 | 43 | 41 | 50 | 56 | 67 | 0 |
| P1 + 1 | 48 | 41 | 44 | 44 | 46 | 52 | 52 | 73 | 0 |
| **P2 + 1** | 43 | 42 | 47 | 42 | **39** | **60** | **60** | 67 | 0 |

Lectura:

- El aura sola ya no tiene extremos salvo la sangre (74 %): la luz pasa del 7 al 51 % (ahora
  también golpea al tocar). Más de la mitad de los duelos (1569 de 2800) llegan a los 120 s: sin
  activas, solo hace daño al tocar con su placa.
- **P2 + 1** frente a **P1 + 1**: suben la **luz** (52 → 60: absorbe y se cura) y la
  **oscuridad** (52 → 60: el Velo crece sin apagarse y cada vez toca más); baja la **tierra** (46 →
  39: Geomancia bloquea, pero un solo bloqueo cada 5 s no compensa la resistencia que acumulaba la
  Piel de piedra al chocar) y el **fuego** (48 → 43: el estallido solo quema si el rival está
  cerca, y con la básica casi nunca lo está). Aire, electricidad y agua, casi igual (42–47 %).
- **Enfriar** (agua, 42 %) queda como Calado con la básica (44 %): en la simulación los pájaros no
  esquivan a propósito, así que helar el proyectil solo ayuda si el vuelo ya lo saca de la línea.
- Ningún duelo llega a los 120 s con la básica.

### 19. Auras: anillo entero y segundo efecto siempre

**Cambio** (de reglas): se deshace lo de las placas y la probabilidad del paso 18. El aura vuelve
a ser el **anillo entero** y **cualquier ataque** que lo toca activa su segundo efecto (100 %). Su
árbol se queda en un nivel: no apagarse con ataques (las simulaciones van sin mejoras).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2 sola (1 placa, 33 %) | 48 | 42 | 45 | 43 | 52 | 51 | 46 | 74 | 1569 |
| **P2 sola (anillo, 100 %)** | **81** | 29 | **72** | 29 | 33 | 32 | **85** | 37 | 484 |
| P2 + 1 (1 placa, 33 %) | 43 | 42 | 47 | 42 | 39 | 60 | 60 | 67 | 0 |
| **P2 + 1 (anillo, 100 %)** | **27** | 44 | 37 | **23** | 48 | **81** | **78** | 62 | 5 |
| P1 + 1 (referencia) | 48 | 41 | 44 | 44 | 46 | 52 | 52 | 73 | 0 |

Lectura:

- **Con la básica (como se juega):** se dispara la **luz** (81 %): el Aura sagrada absorbe cada
  disparo que la toca y se cura su daño. También la **oscuridad** (78 %): el Velo crece con cada
  disparo atrapado sin apagarse, llega pronto al máximo (+0,6 lados) y toca al rival a menudo.
- Se hunden el **agua** (23 %: helar el disparo 0,8 s no lo para, y gasta el aura) y el **fuego**
  (27 %: el estallido de la Antorcha solo quema a quien está cerca, y el aura se apaga 5 s sin
  pararle nada). La electricidad baja a 37 %. Tierra, aire y sangre, cerca del 50 % (44–62 %).
- **El aura sola** cambia mucho porque ahora el aura del rival cuenta como ataque en cuanto los
  anillos se tocan: ganan las que dañan a distancia al tocarse (fuego 81 %, electricidad 72 %,
  con su rayo devuelto) y el Velo (85 %). Muchos menos duelos llegan a 120 s (484).

### 20. Aura sagrada: absorber solo con extra de luz

**Cambio:** el Aura sagrada ya no absorbe todo lo que la toca. Con la confianza en 100 o menos, el
ataque sigue y ella sube la confianza como un acierto de luz (+5, +10, +15…). Por encima de 100,
lo absorbe, se cura su daño y la confianza vuelve a 100 (la próxima subida es la siguiente de la
escalera). Sigue apagándose 5 s cada vez que toca un ataque (sin la mejora). Solo cambian los
duelos de la luz (los demás, por las mismas semillas, casi igual).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2 sola, antes | 81 | 29 | 72 | 29 | 33 | 32 | 85 | 37 | 484 |
| **P2 sola, ahora** | 81 | 29 | 73 | 29 | 33 | 31 | 85 | 37 | 483 |
| P2 + 1, antes | 27 | 44 | 37 | 23 | 48 | **81** | 78 | 62 | 5 |
| **P2 + 1, ahora** | 30 | 46 | 40 | 24 | 52 | **63** | 79 | 67 | 0 |

Lectura: con la básica la luz baja de 81 a **63 %**. Sigue por encima del equilibrio: como el
aura se apaga 5 s cada vez, la mitad de los toques solo cargan la confianza, pero esa confianza
también le da críticos a su básica. Sola (sin activas) no cambia: casi no le llegan proyectiles.

### 21. El Velo estalla y Megalochispa es un rayo al revés

**Cambios:** (1) el Velo (oscuridad, P2), al tocar un ataque, **estalla**: golpe de oscuridad a
los rivales hasta 2 veces su radio (`VEIL_BURST_RADIUS_FACTOR`), se **apaga** como las demás y
vuelve 0,1 lados más grande (antes no se apagaba nunca y crecía sin parar). (2) Megalochispa
(electricidad, activa 3) es un **rayo** que sale del borde de la pantalla en línea con el blanco y
viaja hasta quien lo lanza a 3 veces la velocidad de un proyectil; golpea una vez al rival que
toque cualquier punto del rayo (`MegasparkSkill`). Las auras simuladas no llevan su mejora nueva.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2 sola, antes | 81 | 29 | 73 | 29 | 33 | 31 | 85 | 37 | 483 |
| **P2 sola, ahora** | 78 | 29 | 70 | 29 | 34 | 32 | 88 | 41 | 472 |
| P2 + 1, antes | 30 | 46 | 40 | 24 | 52 | 63 | **79** | 67 | 0 |
| **P2 + 1, ahora** | 33 | 49 | 42 | 27 | 57 | 67 | **50** | 74 | 0 |
| 3 sola, antes | 39 | 49 | 52 | 53 | 38 | 51 | 58 | 60 | 0 |
| **3 sola, ahora** | 33 | 43 | **100** | 45 | 32 | 45 | 49 | 52 | 0 |

Lectura: con la básica, el Velo baja de 79 a **50 %** (equilibrio). Solo (sin activas) casi no le
llegan ataques: sigue decidiéndolo el choque (88 %, casi todo por tiempo). Megalochispa gana
**todos** sus duelos: el rayo barre la línea entera hasta su dueño, así que es casi imposible de
esquivar. Falta ajustarla (más recarga, menos velocidad o menos daño).

### 22. Megalochispa a velocidad normal y golpe solo con la punta; Enfriar congela 2 s

**Cambios:** Megalochispa viaja a la velocidad de un proyectil (antes ×3) y solo golpea la punta
(el trazo es visual); sus rebotes son en su dueño y, como un proyectil, no rebota tras acertar.
Enfriar deja el proyectil helado **2 s** (antes 0,8 s; `CHILL_FREEZE_SECONDS`).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 sola, antes (paso 21) | 33 | 43 | **100** | 45 | 32 | 45 | 49 | 52 | 0 |
| **3 sola, ahora** | 34 | 44 | **94** | 47 | 32 | 45 | 51 | 53 | 0 |
| P2 sola, antes | 78 | 29 | 70 | 29 | 34 | 32 | 88 | 41 | 472 |
| **P2 sola, ahora** | 78 | 29 | 70 | 29 | 34 | 32 | 88 | 41 | 474 |
| P2 + 1, antes | 33 | 49 | 42 | 27 | 57 | 67 | 50 | 74 | 0 |
| **P2 + 1, ahora** | 33 | 49 | 42 | **28** | 57 | 67 | 50 | 74 | 0 |

Lectura: Megalochispa apenas baja (94 %). Medido aparte (20 duelos de 30 s contra un rival que no
esquiva a propósito), acierta el **57 %** de sus rayos, frente al 29 % del Láser de calor y el 25 % del
Vendaval: el rayo sale del borde que hay **detrás** del rival, y cuanto más lejos está el rival de
quien lo lanza (lo difícil para un disparo normal), más cerca está del borde y antes le llega. Además,
cada acierto eléctrico acorta su recarga. Enfriar casi no cambia: en estos duelos le llegan pocos
proyectiles al anillo (sin activas) o la básica decide igual (con ella).

### 23. Megalochispa: un solo rayo a la vez

**Cambio:** la recarga de Megalochispa no corre mientras su rayo está en la arena; empieza cuando
llega a su dueño (con rebotes, al acabar el último tramo). Así nunca hay más de uno a la vez.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 sola, antes (paso 22) | 34 | 44 | **94** | 47 | 32 | 45 | 51 | 53 | 0 |
| **3 sola, ahora** | 44 | 52 | **25** | 55 | 44 | 53 | 62 | 65 | 0 |

Lectura: se pasa al otro lado: de 94 a **25 %**. Cada rayo tarda en cruzar la arena hasta su dueño
y solo después empiezan los 1,5 s de recarga, así que dispara mucho menos que los demás largos
alcances (y su ventaja de puntería no lo compensa).

### 24. Megalochispa: todo el rayo golpea y golpear lo acaba

**Cambio:** vuelve a golpear todo el trazo (del borde a la cabeza), no solo la punta. Golpear al
rival es como llegar a su dueño: el rayo se acaba y empieza la recarga (antes había que esperar a
que llegara al pájaro). Sigue habiendo un solo rayo a la vez.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 sola, antes (paso 23) | 44 | 52 | **25** | 55 | 44 | 53 | 62 | 65 | 0 |
| **3 sola, ahora** | 37 | 47 | **63** | 51 | 37 | 48 | 57 | 59 | 0 |

Lectura: Megalochispa sube a **63 %**: por encima del equilibrio, pero lejos del 94 % de cuando
podía haber varios rayos a la vez. Al acertar, la recarga empieza antes que en un disparo normal
(no espera a que nada vuelva), y el trazo entero facilita el acierto.

### 25. Nueva simulación: anillo (pasiva 2) + largo alcance (activa 3)

Sin cambios de balance: se añade la combinación `P2_3` (`simular.sh P2_3`, PDF
`duelos-pasiva-2-activa-3.pdf`), con los anillos sin mejora y Megalochispa ya con un rayo a la vez.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| **P2 + 3** | **30** | 49 | 46 | 42 | 46 | **65** | 55 | **67** | 0 |
| P2 + 1 (paso 22) | 33 | 49 | 42 | 28 | 57 | 67 | 50 | 74 | 0 |

Lectura: luz (65 %) y sangre (67 %) siguen altas y fuego (30 %) muy bajo, como con la básica. El
agua mejora mucho con el largo alcance (42 % frente a 28 %) y la tierra baja (46 % frente a 57 %).

### 26. Láser de calor deja fuego en el borde; Aguja de hielo se parte en esquirlas

**Cambios:** el Láser de calor (fuego, activa 3), al chocar con el borde, deja el suelo ardiendo
**15 s** (círculo de 0,6 lados; un golpe de fuego al rival que lo toque, como mucho una vez por
segundo y zona; `HeatLaserSkill`). La Aguja de hielo (agua, activa 3), al golpear, se parte en
**2 esquirlas** (±34°) que empapan sin daño a quien choque con ellas (`IceNeedleSkill`). Se
repiten todas las simulaciones; solo cambian las que llevan la activa 3. Primeras cifras de las
activas 5 y 6 solas.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1 sola | 55 | 24 | 24 | 23 | 85 | 65 | 24 | 100 | 452 |
| P2 sola | 78 | 29 | 70 | 29 | 34 | 32 | 88 | 41 | 474 |
| 1 sola | 38 | 53 | 52 | 43 | 41 | 50 | 56 | 67 | 0 |
| 2 sola | 37 | 63 | 59 | 45 | 34 | 41 | 63 | 58 | 0 |
| 3 sola, antes | 37 | 47 | 63 | 51 | 37 | 48 | 57 | 59 | 0 |
| **3 sola, ahora** | **86** | 34 | 51 | **72** | 27 | 37 | 45 | 49 | 0 |
| 4 sola | 34 | 31 | 64 | 25 | 60 | 51 | 42 | 92 | 10 |
| 5 sola | 43 | 47 | 65 | 20 | 55 | 52 | 29 | 89 | 0 |
| 6 sola | 98 | 7 | 65 | 46 | 29 | 12 | 57 | 84 | 393 |
| P1 + 1 | 48 | 41 | 44 | 44 | 46 | 52 | 52 | 73 | 0 |
| P1 + 2 | 45 | 50 | 58 | 40 | 43 | 42 | 62 | 60 | 0 |
| P1 + 3, antes | 44 | 37 | 47 | 55 | 44 | 49 | 58 | 66 | 0 |
| **P1 + 3, ahora** | **85** | 27 | 50 | 63 | 34 | 38 | 47 | 56 | 0 |
| P2 + 1 | 33 | 49 | 42 | 28 | 57 | 67 | 50 | 74 | 0 |
| P2 + 3, antes | 30 | 49 | 46 | 42 | 46 | 65 | 55 | 67 | 0 |
| **P2 + 3, ahora** | **77** | 35 | 38 | 64 | 34 | 54 | 43 | 56 | 0 |

Lectura: el Láser de calor se pasa mucho (37 → **86 %** solo; 77–85 % con pasiva): las zonas duran
15 s y se van acumulando por los bordes (con un disparo cada 1,5 s, hasta unas 10 a la vez), y el
rival, que rebota en los bordes, pasa por ellas sin parar; cada toque es una quemadura más (y un
estallido si ya ardía). La Aguja de hielo sube a **72 %** sola: las esquirlas alargan el empapado
(menos velocidad de vuelo y de ataque) sin hacer daño. Los demás bajan por los duelos que pierden
contra estos dos. Fuera de la activa 3, siguen destacando la especial de fuego (Purgatorio, 98 %,
casi todo por tiempo), la sangre en las activas 4, 5 y 6 (84–92 %) y la tierra y la sangre en P1.

### 27. Láser de calor: el fuego dura 5 s

**Cambio:** las zonas de fuego del Láser de calor duran **5 s** (antes 15; `HeatLaserSkill.zoneSeconds`).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 sola, antes | **86** | 34 | 51 | 72 | 27 | 37 | 45 | 49 | 0 |
| **3 sola, ahora** | **61** | 37 | 55 | 75 | 29 | 41 | 48 | 53 | 0 |
| P1 + 3, antes | 85 | 27 | 50 | 63 | 34 | 38 | 47 | 56 | 0 |
| **P1 + 3, ahora** | **65** | 30 | 53 | 66 | 37 | 41 | 49 | 60 | 0 |
| P2 + 3, antes | 77 | 35 | 38 | 64 | 34 | 54 | 43 | 56 | 0 |
| **P2 + 3, ahora** | **52** | 38 | 40 | 67 | 38 | 58 | 46 | 61 | 0 |

Lectura: el fuego baja de 86 a **61 %** sola (52–65 % con pasiva): aún algo alto, pero razonable.
La Aguja de hielo queda la más alta de la activa 3 (75 %; 66–67 % con pasiva).

### 28. Las esquirlas de la Aguja de hielo se clavan 5 s en el borde

**Cambio:** las esquirlas ya no desaparecen al llegar al borde: se quedan clavadas **5 s**
(`IceNeedleSkill.stuckSeconds`) y empapan, sin daño, al rival que las toque.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 sola | 61 | 38 | 55 | **75** | 29 | 41 | 48 | 53 | 0 |
| P1 + 3 | 65 | 30 | 53 | **66** | 37 | 41 | 49 | 59 | 0 |
| P2 + 3 | 52 | 38 | 40 | **66** | 38 | 58 | 46 | 61 | 0 |

Lectura: no cambia nada (±1). Las esquirlas solo salen cuando la aguja acierta, y el rival casi
nunca pasa por el punto exacto del borde donde se clavan en esos 5 s.

### 29. Corregido: las esquirlas volvían a empapar al rival que golpeó la aguja

Medido con una sonda (100 duelos de agua contra cada elemento, activa 3): de 9,8–14 agujas
acertadas por duelo, **9–14 esquirlas acertaban "en vuelo"** (casi una por aguja), todas al mismo
rival que golpeó la aguja y a los 2 fotogramas de salir. Las clavadas en el borde, 0,1–0,2. El
rival quedaba empapado el 75–86 % del tiempo (frenado medio 29–38 %) frente al 52–74 % (14–26 %)
sin esquirlas. Causa: la esquirla dejaba de ignorar a ese rival en cuanto dejaba de tocarlo, y si
el rival volaba hacia delante (±60° de la aguja) la volvía a tocar al fotograma siguiente. Como el
empapado se suma (ticks y freno hasta −50 %), era como empapar dos veces por acierto.
Arreglo: tiene que alejarse un pájaro más allá de tocarlo (`SHARD_SEPARATION_FRACTION` = 1); el
fotograma en que se separa no cuenta el tramo. Después: 0 esquirlas en vuelo y 0,3–0,6 clavadas
por duelo. Test `iceNeedleShardsDoNotSoakAgainTheRivalTheyCameOutOf` (rival en 24 direcciones).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 (antes) | 61 | 38 | 55 | 75 | 29 | 41 | 48 | 53 | 0 |
| 3 | 65 | 41 | 59 | **52** | 32 | 44 | 51 | 56 | 0 |
| P1 + 3 (antes) | — | — | — | 66 | — | — | — | — | — |
| P1 + 3 | 67 | 31 | 54 | **52** | 39 | 43 | 52 | 62 | 0 |
| P2 + 3 (antes) | 52 | 38 | 40 | 66 | 38 | 58 | 46 | 61 | 0 |
| P2 + 3 | 56 | 42 | 43 | **44** | 41 | 62 | 51 | 63 | 0 |

Lectura: el agua vuelve a donde estaba sin esquirlas (49–52 %); las esquirlas clavadas apenas
cuentan. El Láser de calor (65 %) queda el más alto de la activa 3.

### 30. Dardo de sangre pasa a ser Encanto carmesí (hechiza 1,5 s y atrae)

El Encanto carmesí roba vida como el dardo y además hechiza 1,5 s al que golpea: su vuelo gira
hacia quien lo lanzó (`CharmSkill`). 100 duelos por pareja.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 (antes) | 65 | 41 | 59 | 52 | 32 | 44 | 51 | 56 | 0 |
| 3 | 60 | 37 | 53 | 46 | 29 | 41 | 48 | **84** | 0 |
| P1 + 3 (antes) | 67 | 31 | 54 | 52 | 39 | 43 | 52 | 62 | 0 |
| P1 + 3 | 65 | 28 | 50 | 48 | 38 | 40 | 50 | **81** | 0 |
| P2 + 3 (antes) | 56 | 42 | 43 | 44 | 41 | 62 | 51 | 63 | 0 |
| P2 + 3 | 53 | 39 | 40 | 42 | 38 | 59 | 49 | **81** | 0 |

Sangre en la activa 3 por pareja: gana 94 a aire, 93 a electricidad, 91 a tierra, 85 a luz,
82 a agua, 76 a fuego y 69 a oscuridad. Lectura: la atracción es una ventaja muy grande
(56 → 84 %); falta medir por qué antes de ajustarla.

### 31. Encanto carmesí: 1 s de atracción y luego sale despedido lejos

El hechizo dura 1 s (antes 1,5) y, al acabarse, el hechizado sale volando en una dirección al azar
dentro de los 180° que se alejan de quien lo atraía (a su velocidad). Motivo: atraerlo da más
aciertos y, con ellos, más curación.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 (antes) | 60 | 37 | 53 | 46 | 29 | 41 | 48 | 84 | 0 |
| 3 | 64 | 40 | 57 | 52 | 32 | 43 | 51 | **61** | 0 |
| P1 + 3 (antes) | 65 | 28 | 50 | 48 | 38 | 40 | 50 | 81 | 0 |
| P1 + 3 | 66 | 29 | 52 | 51 | 40 | 42 | 51 | **69** | 0 |
| P2 + 3 (antes) | 53 | 39 | 40 | 42 | 38 | 59 | 49 | 81 | 0 |
| P2 + 3 | 56 | 40 | 39 | 44 | 41 | 62 | 51 | **66** | 0 |

Sangre en la activa 3 por pareja: 77 a aire, 71 a tierra, 69 a luz, 64 a electricidad, 54 a
fuego, 52 a oscuridad y 40 a agua. Lectura: vuelve cerca de donde estaba el dardo (56 %), algo
por encima; con pasiva sigue alta (66–69 %).

### 32. Recarga de las activas 3 (largo alcance): 2 s

Antes 1,5 s (`DuelBalance.SKILL_COOLDOWN_SECONDS`). Motivo: con el Encanto carmesí las atracciones
se encadenaban. Afecta a las ocho activas 3.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 (antes) | 64 | 40 | 57 | 52 | 32 | 43 | 51 | 61 | 0 |
| 3 | 64 | 45 | 64 | 41 | 35 | 43 | 48 | **60** | 0 |
| P1 + 3 (antes) | 66 | 29 | 52 | 51 | 40 | 42 | 51 | 69 | 0 |
| P1 + 3 | 64 | 34 | 60 | 43 | 39 | 46 | 43 | **72** | 0 |
| P2 + 3 (antes) | 56 | 40 | 39 | 44 | 41 | 62 | 51 | 66 | 0 |
| P2 + 3 | 56 | 39 | 48 | 33 | 48 | 65 | 46 | **65** | 0 |

Sangre en la activa 3 por pareja: 71 a tierra, 68 a aire, 66 a luz, 61 a agua, 59 a electricidad,
57 a oscuridad y 40 a fuego. Lectura: a la sangre apenas le cambia (60–72 %). Lo que más se mueve
es el resto: sube la electricidad (57 → 64) y baja el agua (52 → 41). Sin medir aún por qué.

### 33. Esquirlas clavadas 15 s; Pesadilla el doble de grande

Dos cambios a la vez: las esquirlas de la Aguja de hielo se quedan clavadas 15 s (antes 5) y el
murciélago de la Pesadilla es el doble de grande (dibujo y zona de golpe, `NightmareSkill.shotSize` = 2).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 (antes) | 64 | 45 | 64 | 41 | 35 | 43 | 48 | 60 | 0 |
| 3 | 56 | 39 | 57 | 39 | 29 | 35 | **93** | 52 | 0 |
| P1 + 3 (antes) | 64 | 34 | 60 | 43 | 39 | 46 | 43 | 72 | 0 |
| P1 + 3 | 56 | 28 | 52 | 41 | 33 | 36 | **92** | 63 | 0 |
| P2 + 3 (antes) | 56 | 39 | 48 | 33 | 48 | 65 | 46 | 65 | 0 |
| P2 + 3 | 49 | 33 | 42 | 34 | 41 | 54 | **90** | 56 | 0 |

Oscuridad en la activa 3 por pareja: 100 a aire, 98 a tierra, 97 a sangre, 96 a agua, 95 a
electricidad, 92 a luz y 75 a fuego. Agua: 41 → 39 (las esquirlas de 15 s no la mueven). Lectura:
el doble de zona de golpe es demasiado para la oscuridad (48 → 90–93 %); los demás bajan lo que
pierden contra ella.

### 34. Pesadilla: 1,4 veces más grande (antes 2)

El murciélago a 2× se veía demasiado grande y disparaba la oscuridad. `NightmareSkill.shotSize` = 1,4.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 3 (antes) | 56 | 39 | 57 | 39 | 29 | 35 | 93 | 52 | 0 |
| 3 | 59 | 42 | 60 | 40 | 30 | 38 | **75** | 56 | 0 |
| P1 + 3 (antes) | 56 | 28 | 52 | 41 | 33 | 36 | 92 | 63 | 0 |
| P1 + 3 | 60 | 30 | 54 | 42 | 34 | 40 | **72** | 67 | 0 |
| P2 + 3 (antes) | 49 | 33 | 42 | 34 | 41 | 54 | 90 | 56 | 0 |
| P2 + 3 | 53 | 35 | 44 | 35 | 46 | 62 | **61** | 63 | 0 |

Oscuridad en la activa 3 por pareja: 90 a tierra, 86 a agua, 81 a aire, 75 a electricidad, 70 a
sangre, 69 a luz y 55 a fuego. Lectura: sigue alta (con tamaño 1 estaba en 48 %).

### 35. La oscuridad crece con la confianza perdida del enemigo; Pesadilla a su tamaño normal

Todas las activas de oscuridad (proyectiles, cono, área y copia) salen +0,5 % más grandes por cada
1 % de confianza que le falta al enemigo (× 1,4 con la mínima; `DuelGame.darkGrowth`). La Pesadilla
vuelve al tamaño normal (antes 1,4 fijo). Todas las columnas; solo cambia la oscuridad (el resto,
±3 de ruido o lo que pierde contra ella).

| Columna | Oscuridad antes | Oscuridad ahora |
|---|---|---|
| P1 / P2 (pasivas) | 24 / 88 | 24 / 88 (no les afecta) |
| 1 | 56 | **64** |
| 2 | 63 | **72** |
| 3 (antes con 1,4 fijo) | 75 | **55** |
| 4 | 42 | **52** |
| 5 | 29 | **36** |
| 6 | 57 | 58 |
| P1 + 1 | 52 | **62** |
| P1 + 2 | 62 | **74** |
| P1 + 3 | 72 | **53** |
| P2 + 1 | 50 | **56** |
| P2 + 3 | 61 | **50** |

Lectura: en la activa 3 queda en el equilibrio (50–55 %), y sube a la oscuridad baja del cono y el
área (4 y 5: 52 y 36 %). En las activas 1 y 2 ya estaba por encima y ahora más (64–74 %).

### 36. Lanza de luz rehecha: láser de 1 s y rayo arcoíris

La Lanza de luz (activa 3) marca la dirección 1 s con un láser que solo absorbe y luego dispara un
rayo que golpea una vez y atraviesa (`LightBeamSkill`). Columnas 3, P1 + 3 y P2 + 3.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 3 antes | 63 | 44 | 63 | 42 | 33 | 42 | 55 | 59 |
| 3 ahora | 68 | 49 | 66 | 47 | 40 | **6** | 61 | 63 |
| P1 + 3 antes | 63 | 32 | 57 | 44 | 36 | 45 | 53 | 69 |
| P1 + 3 ahora | 68 | 38 | 60 | 49 | 43 | **10** | 59 | 73 |
| P2 + 3 antes | 54 | 38 | 47 | 37 | 46 | 64 | 50 | 64 |
| P2 + 3 ahora | 60 | 44 | 53 | 42 | 54 | **21** | 57 | 68 |

Sonda de la activa 3 sola (40 duelos por pareja, 1,4 ataques/s): la Lanza acierta el **18 %** de sus
disparos (0,9 de daño/s), cuando las demás aciertan un 28–37 % (59 % la Megalochispa) y hacen
1,35–2 de daño/s. El rival tiene 1 s para salirse de la línea antes de que salga el rayo, y sin
aciertos tampoco sube la confianza, así que casi no hay extra para absorber.

Lectura: así la luz queda muy por debajo (6–21 %); el resto sube 3–7 puntos solo por ganarle a ella.

### 37. Lanza de luz: quieto mientras apunta y láser que persigue

El pájaro se queda quieto el segundo de láser; el láser gira cada fotograma hacia el enemigo (con
el desvío del tiro fallado) y la dirección se fija al salir el rayo. Columnas 3, P1 + 3 y P2 + 3.

| Columna | Luz antes (paso 36) | Luz ahora |
|---|---|---|
| 3 | 6 | **8** |
| P1 + 3 | 10 | 9 |
| P2 + 3 | 21 | 22 |

Sonda de la activa 3 sola (40 duelos por pareja): la Lanza acierta el **29 %** (antes 18 %; las
demás 32–40 %, la Megalochispa 61 %) y hace 1,13 de daño/s (las demás 1,44–2,08). Pero **recibe
2,57 de daño/s** (las demás 1,36–1,99): quieto un segundo de cada dos es un blanco fácil, y lo que
absorbe no lo compensa.

### 38. Lanza de luz: la estela del rayo golpea

El rayo arcoíris golpea con toda su estela (5 pájaros detrás de la cabeza, `LIGHT_BEAM_TRAIL_BIRDS`),
una vez a cada enemigo que la toque y sin tirar la puntería. Columnas 3, P1 + 3 y P2 + 3.

| Columna | Luz antes (paso 37) | Luz ahora |
|---|---|---|
| 3 | 8 | **16** |
| P1 + 3 | 9 | **17** |
| P2 + 3 | 22 | **37** |

Lectura: dobla, pero sigue muy por debajo (16–17 % sola o con la pasiva 1; 37 % con el anillo). El
resto baja 0–7 puntos (el aire, 7 con el anillo).

### 39. Lanza de luz: el rayo también absorbe

El rayo arcoíris absorbe con toda su estela, como su láser (una tirada por ataque con el extra de
luz); lo absorbido carga sus golpes siguientes. Columnas 3, P1 + 3 y P2 + 3.

| Columna | Luz antes (paso 38) | Luz ahora |
|---|---|---|
| 3 | 16 | 16 |
| P1 + 3 | 17 | **21** |
| P2 + 3 | 37 | **41** |

Lectura: poco efecto. Absorber depende del extra de luz (confianza por encima de 100), que solo se
gana acertando y se gasta al absorber o al dar un crítico: con la activa 3 sola casi nunca hay.

### 40. Lanza de luz: quieto con el láser 0,5 s (antes 1)

El láser (y el tiempo que el pájaro se queda quieto) baja a 0,5 s (`LightBeamSkill.aimSeconds`).
Columnas 3, P1 + 3 y P2 + 3.

| Columna | Luz antes (paso 39) | Luz ahora |
|---|---|---|
| 3 | 16 | **37** |
| P1 + 3 | 21 | **41** |
| P2 + 3 | 41 | **57** |

Lectura: el tiempo parado era lo que la hundía. Queda como antes de rehacerla (42 / 45 / 64 en el
paso 35), algo por debajo sola o con la pasiva 1. El resto baja 1–6 puntos (la tierra, 4–6).

### 41. Pesadilla: vuelve y, si la atrapa, crítico

La Pesadilla (oscuridad, activa 3) vuelve al golpear al punto donde estaba su dueño en ese momento;
si la atrapa, su siguiente golpe es crítico con +1 % de daño por cada 1 % de confianza que le falta
al enemigo. Se volvieron a simular todas las columnas; solo cambian las que llevan la activa 3.

| Columna | Oscuridad antes (paso 40) | Oscuridad ahora |
|---|---|---|
| 3 | 54 | **59** |
| P1 + 3 | 52 | **60** |
| P2 + 3 | 49 | **54** |

Lectura: sube 5–8 puntos y pasa a estar algo por encima del equilibrio. El resto baja 0–2 puntos.
Estado del resto de columnas (sin cambios): P1 — sangre 100, tierra 85; P2 — oscuridad 88, fuego 78;
1 — sangre 65, oscuridad 64; 2 — oscuridad 72; 4 — sangre 91; 5 — sangre 89, agua 17; 6 — fuego 98,
aire 7, luz 12; P1 + 1 — sangre 71; P1 + 2 — oscuridad 74; P2 + 1 — sangre 73, luz 67, agua 27.

### 42. Pesadilla: vuelta recta hasta el borde y crítico gastado al lanzar

La Pesadilla vuelve en línea recta hacia donde estaba su dueño al golpear y sigue hasta salir de la
pantalla (antes se deshacía en ese punto). El crítico se gasta con el siguiente ataque lanzado,
acierte o falle (antes, con el siguiente golpe que acertara). Columnas 3, P1 + 3 y P2 + 3.

| Columna | Oscuridad antes (paso 41) | Oscuridad ahora |
|---|---|---|
| 3 | 59 | **57** |
| P1 + 3 | 60 | **56** |
| P2 + 3 | 54 | **52** |

Lectura: baja 2–4 puntos (un crítico que falla se pierde) y queda cerca del equilibrio. El resto
cambia 0–1 puntos.

### 43. Vendaval rehecho: remolino que crece y atrae

El Vendaval (aire, activa 3) deja de ser un disparo al momento: nace un remolino donde está el
pájaro, crece 2 s y sale hacia el enemigo, atrayéndolo mientras crece y vuela, y puede golpear
aunque falle la tirada (sale desviado). Sin retroceso. Columnas 3, P1 + 3 y P2 + 3.

Primero con un remolino de hasta **2,2 veces**, radio de atracción 1,6 y 250 u/s: aire **87 / 73 / 74 %**.
Pruebas en la columna 3 (aire): bajar la atracción a 120 u/s, 86; con radio 1,3, 83; sin atracción,
82; tamaño 1,8, 76; tamaño 1,4 sin atracción, 58, y con 120 u/s, 60; tamaño 1,0 sin atracción, 32.
**Lo que manda es el tamaño**: en la simulación la atracción apenas cambia nada (±3 puntos, el ruido),
porque los pájaros vuelan rápido y casi nunca se quedan cerca de su camino. Se deja en **1,3 veces,
radio 1,4 y 150 u/s**.

| Columna | Aire antes (paso 42) | Aire ahora |
|---|---|---|
| 3 | 45 | **57** |
| P1 + 3 | 33 | **42** |
| P2 + 3 | 36 | **48** |

Lectura: el aire pasa de muy bajo a casi el equilibrio con la activa 3 (algo alto sola, algo bajo
con la pasiva 1). El resto baja 0–5 puntos (la oscuridad, 5 sola).

### 44. Pesadilla: zona de golpe × 1,2

El murciélago se dibuja 1,5 veces más grande (solo el dibujo) y su zona de golpe crece 1,2 veces
(`NIGHTMARE_HIT_SIZE_FACTOR`). Columnas 3, P1 + 3 y P2 + 3.

| Columna | Oscuridad antes (paso 43) | Oscuridad ahora |
|---|---|---|
| 3 | 52 | **68** |
| P1 + 3 | 52 | **66** |
| P2 + 3 | 48 | **59** |

Lectura: sube 11–16 puntos; con el crítico de la Pesadilla atrapada, cada acierto de más pesa mucho.
El resto baja 0–4 puntos.

### 45. Pesadilla: zona de golpe × 1,1; esquirlas de la Aguja de hielo 30 s

La zona de golpe × 1,2 del paso 44 subía demasiado la oscuridad: se baja a **× 1,1**. A la vez, las
esquirlas de la Aguja de hielo (agua, activa 3) se quedan clavadas **30 s** en el borde (antes 15).
Se simularon juntos. Columnas 3, P1 + 3 y P2 + 3.

| Columna | Oscuridad (paso 43 / 44 / ahora) | Agua (antes / ahora) |
|---|---|---|
| 3 | 52 / 68 / **60** | 40 / **43** |
| P1 + 3 | 52 / 66 / **59** | 42 / **43** |
| P2 + 3 | 48 / 59 / **55** | 37 / **38** |

Lectura: la oscuridad queda 7–8 puntos por encima del paso 43 (algo alta sola o con la pasiva 1).
El agua apenas sube (1–3 puntos, casi ruido): sigue baja con la activa 3.

### 46. Agua: Enfriar y Círculo polar (congela)

Cambio de nombres (la pasiva 1 de agua, Calado, pasa a ser **Enfriar**; la pasiva 2, Enfriar, pasa a
ser **Círculo polar**; «empapar» pasa a ser «enfriar») y una regla nueva: el Círculo polar, al tocar
a un rival que ya estaba enfriado, lo **congela 0,5 s** (parálisis). Todas las columnas.

Solo cambian, y en 1 punto (ruido), las que llevan el anillo con una activa: agua 27 → **28** (P2 + 1)
y 38 → **39** (P2 + 3); P2 sola queda igual (29). Lectura: el anillo se apaga 5 s al tocar al rival
y el enfriado dura 3 s, así que solo congela si una habilidad de agua lo ha enfriado justo antes, y
medio segundo quieto apenas pesa. El agua sigue baja en las columnas con el anillo.

### 47. Aguja de hielo: esquirlas del tamaño de un proyectil normal

Las esquirlas de la Aguja de hielo (agua, activa 3) pasan de 0,6 a **1,0** veces un proyectil
(`IceNeedleSkill.sizeFactor`: se ven y tocan más grandes). Columnas 3, P1 + 3 y P2 + 3.

| Columna | Agua antes (paso 46) | Agua ahora |
|---|---|---|
| 3 | 43 | **51** |
| P1 + 3 | 43 | **48** |
| P2 + 3 | 39 | **46** |

Lectura: el agua llega casi al equilibrio con la activa 3. El resto baja 0–2 puntos.

### 48. Tierra: Arenal (ciega 0,5 s)

La activa 3 de tierra, Enraizar (un disparo de largo alcance sin más), pasa a ser **Arenal**:
además del efecto de la tierra, **ciega 0,5 s** al enemigo (`SandSkill.blindSeconds`: su confianza
cuenta como 0 y falla todos sus ataques). Columnas 1, 3, P1 + 1, P1 + 3, P2 + 1 y P2 + 3 (las de
la 1 no cambian: control).

| Columna | Tierra antes (paso 47) | Tierra ahora |
|---|---|---|
| 3 | 29 | **36** |
| P1 + 3 | 37 | **42** |
| P2 + 3 | 43 | **49** |

Lectura: el cegado da a la tierra 5–7 puntos con la activa 3, aunque sigue por debajo del resto en
la columna 3 (36 %; luz 34 %). Los demás elementos bajan 0–2 puntos.

### 49. Megalochispa: 1,25 veces más rápida

El rayo de la Megalochispa (electricidad, activa 3) viaja 1,25 veces más rápido que un proyectil
normal (`DuelBalance.MEGASPARK_SPEED_FACTOR`). Columnas 3, P1 + 3 y P2 + 3.

| Columna | Electricidad antes (paso 48) | Electricidad ahora |
|---|---|---|
| 3 | 58 | **75** |
| P1 + 3 | 52 | **68** |
| P2 + 3 | 44 | **59** |

Lectura: la velocidad pesa mucho: la electricidad pasa a ser la primera en las tres columnas
(75 % en la 3, muy por encima del resto, 51–55 %). Los demás bajan 1–3 puntos (tierra 34 / 40 / 46,
luz 32 / 34 / 51).

### 50. Megalochispa: 1,15 veces más rápida (antes 1,25)

Demasiado con 1,25: `DuelBalance.MEGASPARK_SPEED_FACTOR` baja a **1,15**. Columnas 3, P1 + 3 y
P2 + 3.

| Columna | Electricidad sin ajuste (paso 48) | Con 1,25 (paso 49) | Con 1,15 |
|---|---|---|---|
| 3 | 58 | 75 | **66** |
| P1 + 3 | 52 | 68 | **60** |
| P2 + 3 | 44 | 59 | **55** |

Lectura: la electricidad sigue primera en la columna 3 (66 %; fuego 57, oscuridad 56) y en P2 + 3
(55 %, muy cerca del resto); en P1 + 3 queda tercera (60 %, por detrás de sangre 62 y fuego 61).
Los demás recuperan 1–3 puntos.

### 51. Megalochispa: 1,1 veces más rápida (antes 1,15)

`DuelBalance.MEGASPARK_SPEED_FACTOR` baja a **1,1**. Columnas 3, P1 + 3 y P2 + 3.

| Columna | Sin ajuste (paso 48) | 1,25 (paso 49) | 1,15 (paso 50) | **1,1** |
|---|---|---|---|---|
| 3 | 58 | 75 | 66 | **69** |
| P1 + 3 | 52 | 68 | 60 | **57** |
| P2 + 3 | 44 | 59 | 55 | **51** |

Lectura: en P1 + 3 y P2 + 3 baja como se esperaba (57 y 51 %, en la media). En la columna 3 sube
3 puntos respecto a 1,15 aunque el rayo va más lento: la velocidad no actúa de forma lineal (cambia
cuándo llega el rayo respecto a los esquives y la recarga, que no corre hasta que golpea o vuelve),
y en esa columna la electricidad sigue primera (69 %; fuego y oscuridad 56).

## Pendiente

- **Luz (activa 3)**: la Lanza de luz rehecha (quieta 0,5 s al apuntar): 37 % sola, 41 % con la pasiva 1 y 57 % con el anillo.
- **Sangre**: dominante en todas las columnas que se miden solas (61–100 %) y aún más con la
  pasiva 1 (64–76 %). Con el Encanto carmesí (activa 3): 60 % sola y 65–72 % con pasiva.
- **Fuego**: casi en el equilibrio con la pasiva 1 + activa (44–48 %), aún bajo con una activa sola (37–39 %).
- **Tierra P1** (Piel de piedra, antes Caparazón, 86 %): la resistencia acumulada en choques mutuos la hace casi
  imbatible sola.
- **Láser de calor** (65 %, zonas de 5 s) algo alto en la activa 3.
- **Activa 6**: Purgatorio 98 % y sangre 84 %; aire (7 %) y luz (12 %) muy bajos.
- **Activa 5**: sangre 89 %; agua (20 %) y oscuridad (29 %) bajos.
- **Auras con la básica (P2 + 1)**: luz (67 %) y sangre (74 %) altas; agua (27 %) y fuego (33 %) muy bajos.
- **Oscuridad**: con el crecimiento por confianza perdida, alta en las activas 1 y 2 (64–72 %; 62–74 % con la pasiva 1); en la 3, con la zona de golpe × 1,1 de la Pesadilla, 55–60 %.
- **Aire**: bajo con el cono (activa 4, 29 %); con el Vendaval rehecho, 57 % sola y 42–48 % con pasiva.
- **Electricidad**: alta con el corto alcance y el cono (activas 2 y 4, 61–64 %).
- Falta simular la pasiva 2 con la activa 2, las auras con mejoras y combinaciones con manual.
