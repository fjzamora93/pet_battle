# Simulaciones de equilibrio del duelo 1v1

Última actualización: 2026-12-15.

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

## Pendiente

- **Sangre**: dominante en todas las columnas que se miden solas (61–100 %) y aún más con la
  pasiva 1 (64–76 %).
- **Fuego**: casi en el equilibrio con la pasiva 1 + activa (44–48 %), aún bajo con una activa sola (37–39 %).
- **Tierra P1** (Piel de piedra, antes Caparazón, 86 %): la resistencia acumulada en choques mutuos la hace casi
  imbatible sola.
- **Megalochispa** (activa 3 de electricidad, rayo al revés, uno a la vez): 63 %, algo alta.
- **Auras con la básica (P2 + 1)**: luz (67 %) y sangre (74 %) altas; agua (27 %) y fuego (33 %) muy bajos.
- **Oscuridad**: aún por encima en las activas 1, 2 y 3 (57–65 %; 55–64 % con la pasiva 1).
- **Aire**: bajo con el cono (activa 4, 31 %) y con la pasiva 1 + largo alcance (40 %).
- **Electricidad**: alta con el corto alcance y el cono (activas 2 y 4, 61–64 %).
- Falta simular las activas 5 y 6 solas, la pasiva 2 con la activa 2, las auras con mejoras y combinaciones con manual.
