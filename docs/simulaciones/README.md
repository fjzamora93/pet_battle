# Simulaciones de equilibrio del duelo 1v1

Última actualización: 2026-12-27.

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

> **El cono (activa 4) se simula siempre como manual**, como se usa en el juego: la IA lo lanza solo
> cuando el enemigo está a su alcance (y con un retraso al azar de hasta 1 s), nunca en cuanto se
> recarga. Si fuera la automática saldría esté donde esté el rival, y quien recarga antes (la
> electricidad, con su velocidad de ataque) lo lanzaría mucho más: se compararían peras con
> manzanas. Si el pájaro lleva otra activa, esa va como automática; si solo lleva el cono, no tiene
> automática. Los dos bandos usan la misma IA (`DuelGame.playerManualAi`). Hasta el paso 72, en
> `4`, `P1_4` y `P2_4` el cono iba como automática.
>
> **El área (activa 5) también va siempre como manual** desde el paso 96 (con la misma IA, que la
> lanza en cuanto está lista, apuntando al rival). Antes iba como automática en `5`, `P1_5` y `P2_5`.

| Disparador | Qué simula | Resultado (`composeApp/build/sim/`) |
|---|---|---|
| `RUN` | Todas las columnas (P1, P2 y 1–6), cada elemento contra cada rival, 20 duelos por pareja | `matchups.csv` |
| `RUN_P1`, `RUN_P2` | Solo la pasiva de nivel 1 (al chocar) o de nivel 2 (aura), cada pareja de elementos distintos, 100 duelos | `level_P1.csv`, `level_P2.csv` |
| `RUN_1` … `RUN_6` | Solo la activa de ese nivel (1 básica, 2 corto alcance, 3 largo alcance, 4 cono —como manual—, 5 área, 6 especial), 100 duelos por pareja | `level_1.csv` … `level_6.csv` |
| `RUN_P1_1` … `RUN_P1_6` (sin `P1_4`) | La pasiva de nivel 1 (al chocar) **y** la activa 1, 2, 3, 5 o 6 como automática (`simulateTouchWithActives`), 100 duelos por pareja | `level_P1_<n>.csv` |
| `RUN_P2_1` … `RUN_P2_6` | El aura (pasiva 2, sin mejoras) **y** la activa 1, 2, 3, 5 o 6 como automática, o el cono (4) como manual (`simulateTouchWithActives`), 100 duelos por pareja | `level_P2_<n>.csv` |
| `RUN_P2_3_4` | El aura **y** la de largo alcance como automática **y** el cono como manual, que lanza la IA del rival en los dos bandos (`simulateAuraWithLongAndCone`, `DuelGame.playerManualAi`), 300 duelos por pareja | `level_P2_3_4.csv` |
| `RUN_P2_2_4` | Lo mismo con la de corto alcance como automática (`simulateAuraWithShortAndCone`) | `level_P2_2_4.csv` |
| `RUN_P2_2v3_4` | Mismo elemento: aura + corto alcance + cono contra aura + largo alcance + cono (`simulateConeComboShortAgainstLongSameElement`), 600 duelos por elemento | `level_P2_2v3_4.csv` |
| `RUN_HYBRIDS` | Puro contra híbrido en cada elemento, con el combo de `P2_2_4`: el puro lleva aura + corto alcance + cono de su elemento; cada híbrido, su aura y el cono de otro elemento con su corto alcance, o el corto alcance de otro elemento con su cono (`simulatePureAgainstHybrids`), 300 duelos por híbrido (112 híbridos). **Solo se lanza cuando se pide**: no entra en `simular.sh --todo` | `level_hybrids.csv` |
| `RUN_P2_3_5`, `RUN_P2_2_5` | Como `P2_3_4` y `P2_2_4`, con el área como manual en lugar del cono (`simulateAuraWithActiveAndArea`), 300 duelos por pareja | `level_P2_3_5.csv`, `level_P2_2_5.csv` |
| `RUN_P2_2v3_5` | Como `P2_2v3_4`, con el área (`simulateAreaComboShortAgainstLongSameElement`) | `level_P2_2v3_5.csv` |

Lo más cómodo es el script `tools/simulations/simular.sh`, que lo hace todo en local (Gradle para
simular, Python para los PDF; las parejas se reparten entre varios hilos, con las mismas semillas y resultados que con uno solo): guarda los CSV anteriores en `composeApp/build/sim/antes/`,
simula las activas pedidas, enseña la tabla de victorias y la de balance comparadas con las
anteriores (`tools/simulations/resumen.py`) y regenera sus PDF. **Nunca se simula sin pasiva**: cada
activa va con la pasiva de su nivel, la que ya tiene el pájaro cuando la consigue: **la activa 1 con
la pasiva 1** (`P1_1`), **la activa 2 con las dos pasivas** (`P1_2` y `P2_2`, en el mismo PDF: en la
campaña se aprende antes que la pasiva 2 y luego se usa con ella) y **de la activa 3 en adelante solo con el aura** (`P2_<n>`); el cono, sin automática (`P2_4`) y con
la de largo alcance (`P2_3_4`) o la de corto alcance (`P2_2_4`) como automática. Un PDF por activa, `duelos-activa-<n>.pdf`. **300
duelos por pareja** (con 100, una casilla cerca del 45 o del 55 % cambia de lado por azar).

```sh
tools/simulations/simular.sh --todo                  # las seis activas (seis PDF)
tools/simulations/simular.sh 1 3                     # solo la activa 1 y la 3
tools/simulations/simular.sh --elemento fire 2       # la tabla, solo del fuego
tools/simulations/simular.sh --conjunto prueba P1_2 P2_3_4  # códigos sueltos en docs/simulaciones/prueba.pdf
```

### Balance de cada elemento (cómo leer los resultados)

Lo que de verdad importa no es la media de victorias, sino el **balance**: contra cada uno de los
otros siete elementos, un elemento es **fuerte** si gana más del 55 % de los duelos (+1),
**igualado** si gana del 45 al 55 % (no suma ni resta) y **débil** si gana menos del 45 % (−1). El
balance es la suma (de −7 a +7). Cada PDF de duelos (`duelos_nivel.py`) empieza con una página de
resumen (dos códigos por página) con el balance de cada elemento, contra quién es fuerte, con cuántos
está igualado, contra quién es débil y su media; detrás van los mapas de calor desglosados.
`resumen.py` (y por tanto `simular.sh`) enseña también una tabla con el balance de cada código.

A mano (no la ejecutes a la vez que otros tests: comparten `build/`):

```sh
touch composeApp/build/sim/RUN_P1 composeApp/build/sim/RUN_1   # o los que se quieran
./gradlew :composeApp:desktopTest --tests 'com.petbattle.SkillMatchupSimulation' --rerun
rm composeApp/build/sim/RUN*            # para que la suite normal no la repita
```

Mismo elemento, activa 2 contra activa 3 (`simulateShortAgainstLongSameElement`), en tres escenarios:
sin pasivas (`RUN_2v3`), los dos con la pasiva 1 de su elemento (`RUN_P1_2v3`) y los dos con la
pasiva 2, el aura (`RUN_P2_2v3`). El PDF lleva una página por escenario simulado:

```sh
touch composeApp/build/sim/RUN_2v3 composeApp/build/sim/RUN_P1_2v3 composeApp/build/sim/RUN_P2_2v3
./gradlew :composeApp:desktopTest --tests 'com.petbattle.SkillMatchupSimulation' --rerun -q
rm composeApp/build/sim/RUN*
python3 tools/simulations/mismo_elemento.py . docs/simulaciones/duelos-mismo-elemento-2-contra-3.pdf
```

Gráficas (PDF, en esta carpeta):

```sh
python3 tools/simulations/duelos_por_nivel.py . docs/simulaciones/duelos-por-nivel.pdf   # de matchups.csv
python3 tools/simulations/duelos_nivel.py . docs/simulaciones/duelos-activa-2.pdf P1_2 P2_2  # un PDF con varias páginas
python3 tools/simulations/duelos_sin_oscuridad.py . docs/simulaciones/duelos-sin-oscuridad.pdf  # las columnas simuladas, sin oscuridad
```

| PDF | Qué muestra |
|---|---|
| `combate-mas-intenso.pdf` | Informe inicial: cómo acortar los combates (propuesta del frenesí) |
| `duelos-por-nivel.pdf` | Mapas de calor de `matchups.csv`, una página por columna (de antes de las pasivas: está por regenerar) |
| `duelos-activa-<n>.pdf` (1, 2, 3, 5 y 6) | La activa *n* con la pasiva de su nivel (la 1 con la pasiva 1, las demás con el aura): primero el resumen de balance, luego el mapa de calor (300 duelos por pareja) |
| `duelos-activa-4.pdf` | El cono, solo con el aura: sin automática (`P2_4`) y con la de largo alcance (`P2_3_4`) o la de corto alcance (`P2_2_4`) como automática |
| `duelos-mismo-elemento-2-contra-3.pdf` | Dentro de cada elemento, su activa 2 contra su activa 3 (200 duelos por elemento), en tres páginas: sin pasivas, los dos con pasiva 1 y los dos con pasiva 2: cuánto gana cada una |
| `duelos-hibridos.pdf` | Puro contra híbrido (`RUN_HYBRIDS`): ¿sale a cuenta mezclar elementos? Resumen con dos mapas de calor (% del híbrido, cambiando el cono o el corto alcance), la lista de híbridos que no pierden contra su puro y una página por elemento. Se genera con `python3 tools/simulations/hibridos.py . docs/simulaciones/duelos-hibridos.pdf` |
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

> 2026-12-21: el pico y las garras se han quitado; el frenesí es ahora un multiplicador directo
> (×1 en la gracia, +5 %/s después) con el mismo resultado que el que se simuló aquí.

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

### 52. Activas 2 con movimiento propio (corto alcance)

Las ocho activas 2 se rehacen: mismo concepto (proyectil de corto alcance, 3 lados, recarga 1 s) pero
cada elemento lo mueve a su manera (`ShortShotSpecial`, ver habilidades.md): Lenguas de fuego y Marea
con estela que golpea, Ventisca en bumerán, Chispazo que estalla al final, Roca que sale grande y
encoge, Destello que se queda y colapsa, y Orbe oscuro y Colmillo en hélice (dos proyectiles).
Objetivo: sangre, oscuridad, electricidad y luz entre el 50 y el 60 %; tierra, agua, fuego y aire
entre el 40 y el 50 %. Solo se tocan las zonas de golpe y las trayectorias. Simulaciones: 2 contra 2
y pasiva 1 + activa 2 (`--conjunto duelos-activa-2-conjunto 2 P1_2`; sin la pasiva 2).

Punto de partida (las activas 2 de antes, rectas) y valores iniciales:

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 2 de antes | 36 | 61 | 58 | 43 | 33 | 41 | 72 | 56 |
| P1 + 2 de antes | 43 | 48 | 56 | 38 | 40 | 42 | 74 | 58 |
| 2, primeros valores | 29 | 42 | **98** | 44 | 36 | 33 | 66 | 51 |

El estallido del Chispazo (1 lado de radio) lo rompía todo. Iteraciones (cambios de cada una):

1. Chispazo: estallido 0,5 lados y zona × 0,9; Lenguas de fuego: estela 1,6 y zona × 1,2; Destello:
   se queda 0,6 s y zona × 1,2; Orbe oscuro: zona × 0,6; Roca: sale × 2,2. → 2: 44 / 36 / 72 / 46 /
   42 / 51 / 55 / 52.
2. Chispazo: estallido 0,3 y zona × 0,8; Ventisca: curva 0,08 y zona × 1,3; Marea: zona × 1,1. →
   2: 45 / 57 / 44 / 56 / 40 / 52 / 53 / 52.
3. Chispazo: estallido 0,4 y zona × 0,85; Ventisca: zona × 1,15; Marea: zona × 1; Roca: sale × 2,4.
   → 2 ya en rango; P1 + 2: aire 37, agua 38.
4. Chispazo: estallido 0,38; Ventisca: zona × 1,22; Marea: zona × 1,06. → 2: aire 52, agua 51.
5. Ventisca: zona × 1,19; Marea: zona × 1,04. → P1 + 2: aire 39, tierra 51.
6. Ventisca: zona × 1,21; Marea: estela 1,6 y zona × 1; Roca: sale × 2,35. → P1 + 2: tierra 51.
7. Roca: sale × 2,3.

Resultado final:

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 2 | 44 | 49 | 57 | 48 | 42 | 52 | 55 | 52 |
| P1 + 2 | 48 | 42 | 53 | 40 | 49 | 54 | 57 | 58 |

Lectura: todos dentro de su franja en las dos simulaciones. Los más justos son el agua con la pasiva
1 (40 %, en el borde) y la tierra sola (42 %); el ruido de una tanda a otra es de 1–2 puntos.

### 53. Mismo elemento: activa 2 contra activa 3 (solo medida)

Sin cambios de balance: nueva simulación que enfrenta, dentro de cada elemento, su activa 2 con su
activa 3, sin pasivas (200 duelos por elemento, alternando lados). % de victorias de la activa 2:

| Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|
| 59 | 67 | 54 | 67 | 73 | 76 | 50 | 82 |

Lectura: la activa 2 gana a la 3 de su elemento en casi todos (recarga de 1 s contra 2 s); solo
oscuridad queda igualada y electricidad, cerca. Más desigual en sangre (Colmillo 82 %), luz y tierra.

### 54. Ventisca: crece a la ida y encoge a la vuelta

Ventisca (aire, activa 2) sale a × 0,6 de su tamaño, crece a la ida hasta × 1,5 al final del alcance
y encoge a la vuelta otra vez a × 0,6 (dibujo y zona de golpe); su curva pasa de 0,08 a 0,14 (más
parabólica). Objetivo: aire entre 40 y 49 % en la columna 2 y en pasiva 1 + activa 2.

| Zona de golpe | Columna 2 | P1_2 |
|---|---|---|
| × 1,21 (antes, sin crecer) | 49 | 42 |
| × 1,21 | 69 | 60 |
| × 0,95 | 51 | 42 |
| **× 0,92** | **47** | **42** |

Se queda en × 0,92. Crecer al final del alcance la hace mucho más fuerte (+20 puntos con la misma
zona de golpe): pega más grande justo donde suele estar el enemigo.

### 55. Mismo elemento: activa 2 contra activa 3, con pasivas (solo medida)

Sin cambios de balance: la simulación del paso 53 con tres escenarios, en
`duelos-mismo-elemento-2-contra-3.pdf` (una página cada uno). % de victorias de la activa 2
(200 duelos por elemento y escenario, alternando lados; empates, medio):

| Escenario | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| Sin pasivas | 59 | 60 | 54 | 67 | 73 | 76 | 50 | 82 |
| Los dos con pasiva 1 | 52 | 68 | 56 | 70 | 72 | 66 | 50 | 81 |
| Los dos con pasiva 2 (aura) | 52 | 55 | 42 | 71 | 82 | 86 | 40 | 93 |

Lectura: las pasivas no le dan la vuelta. Con la pasiva 1 casi nada cambia (fuego y luz se igualan
algo); con el aura las diferencias crecen en tierra, luz y sangre (93 %), y solo electricidad y
oscuridad pasan a favor de la activa 3 (42 y 40 %). Aire sin pasivas baja de 67 a 60 respecto al
paso 53 por la Ventisca nueva (paso 54). Sangre con pasiva 1: 20 de 200 duelos acaban por tiempo.

### 56. Recarga de las activas 2: 1,3 s (antes 1; probado 1,5)

Para ver si así la activa 3 compensa frente a la 2 de su elemento (pasos 53 y 55).
`DuelBalance.SKILL_COOLDOWN_SECONDS[short]`. Primero se probó 1,5 s y luego se dejó en 1,3 s; no se
ha ajustado ninguna otra cosa (solo medida de lo que cambia).

Mismo elemento, % de victorias de la activa 2 contra la activa 3 (1 s → 1,5 s → **1,3 s**):

| Escenario | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| Sin pasivas | 59 → 33 → **38** | 60 → 34 → **42** | 54 → 20 → **28** | 67 → 39 → **48** | 73 → 33 → **52** | 76 → 41 → **52** | 50 → 24 → **28** | 82 → 40 → **67** |
| Los dos con pasiva 1 | 52 → 32 → **40** | 68 → 32 → **44** | 56 → 23 → **28** | 70 → 32 → **42** | 72 → 35 → **53** | 66 → 38 → **55** | 50 → 22 → **33** | 81 → 40 → **64** |
| Los dos con pasiva 2 (aura) | 52 → 24 → **34** | 55 → 30 → **42** | 42 → 18 → **30** | 71 → 33 → **44** | 82 → 42 → **53** | 86 → 44 → **62** | 40 → 16 → **30** | 93 → 60 → **74** |

Activa 2 contra los demás elementos (objetivo: fuego, aire, agua y tierra 40–49 %; electricidad,
luz, oscuridad y sangre 50–60 %):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 2 con 1 s | 44 | 47 | 57 | 48 | 43 | 52 | 55 | 53 |
| 2 con 1,5 s | 45 | 51 | 51 | 42 | 46 | 57 | 47 | 62 |
| **2 con 1,3 s** | 46 | **54** | 52 | 45 | 41 | 53 | 53 | 58 |
| P1_2 con 1 s | 47 | 42 | 54 | 40 | 50 | 52 | 56 | 58 |
| P1_2 con 1,5 s | 52 | 40 | 46 | 37 | 55 | 53 | 49 | 67 |
| **P1_2 con 1,3 s** | **52** | **39** | 50 | 41 | **50** | 50 | 54 | **64** |

Lectura: con 1,3 s la activa 2 y la 3 de cada elemento quedan mucho más igualadas (la 3 gana en
electricidad, oscuridad y fuego; la 2 sigue por delante en sangre). Contra los demás, la columna 2
casi no se mueve: solo aire sale de su rango (54). En pasiva 1 + activa 2 se salen por poco fuego
(52), aire (39) y tierra (50), y sangre sube a 64. Pendiente de decidir si se reajusta.

### 57. Alcance corto: 2,5 lados (antes 3)

Con la recarga de 1,3 s del paso 56, el alcance de las activas 2 baja de 3 a 2,5 lados
(`DuelBalance.SHORT_RANGE_FRACTION`); la mejora de alcance (primer nivel del árbol, junto a la de
velocidad) lo devuelve a 3. Las simulaciones van **sin mejoras** (2,5 lados). No se ha ajustado
nada más (solo medida).

Mismo elemento, % de victorias de la activa 2 contra la activa 3 (antes, con 3 lados y 1,3 s):

| Escenario | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| Sin pasivas | 22 (38) | 34 (42) | 30 (28) | 36 (48) | 27 (52) | 42 (52) | 19 (28) | 48 (67) |
| Los dos con pasiva 1 | 31 (40) | 30 (44) | 28 (28) | 28 (42) | 30 (53) | 41 (55) | 26 (33) | 50 (64) |
| Los dos con pasiva 2 (aura) | 19 (34) | 32 (42) | 25 (30) | 28 (44) | 32 (53) | 46 (62) | 21 (30) | 64 (74) |

Activa 2 contra los demás elementos (objetivo: fuego, aire, agua y tierra 40–49 %; electricidad,
luz, oscuridad y sangre 50–60 %):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 2 antes | 46 | 54 | 52 | 45 | 41 | 53 | 53 | 58 |
| **2 ahora** | 43 | **57** | **63** | **34** | **38** | 56 | 52 | 57 |
| P1_2 antes | 52 | 39 | 50 | 41 | 50 | 50 | 54 | 64 |
| **P1_2 ahora** | **53** | 43 | 57 | **29** | 47 | 56 | 50 | **66** |

Lectura: la activa 3 pasa a ganar a la 2 de su elemento en todos (solo sangre queda igualada, y por
delante con el aura). Entre elementos, la columna 2 se separa: el bumerán de aire y el estallido de
la electricidad pierden poco con menos alcance (57 y 63), y Marea y Roca, que dependen de recorrer
su camino, caen (34 y 38; Marea, 29 con la pasiva 1). Pendiente de decidir si se reajusta.

### 58. Marea con salpicón y Chispazo algo más pequeño

Con el alcance de 2,5 lados (paso 57) y la recarga de 1,3 s, las activas 3 quedan por encima de
las 2 de su elemento, que es lo buscado. Solo se ajustan agua (estaba en 34 %) y electricidad
(63 %). Marea: al acabar, la cabeza salpica (`TrailWaveSkill.splashBirds`); el salpicón, si el
tiro acertaba, enfría sin daño a quien no hubiera golpeado ya. Chispazo: radio del estallido
(`SparkBurstSkill.burstRadius`) de 0,38 a 0,34. Sin mejoras.

| Prueba | Col. 2 agua | P1_2 agua | Col. 2 elec. | P1_2 elec. |
|---|---|---|---|---|
| Antes (sin salpicón, 0,38) | 34 | 29 | 63 | 57 |
| Salpicón 0,6, estallido 0,34 | 50 | 45 | 54 | 49 |
| **Salpicón 0,4**, estallido 0,34 | **47** | **39** | **55** | **50** |

Resultado completo (salpicón 0,4):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 2 | 44 | 56 | 55 | 47 | 36 | 55 | 51 | 56 |
| P1_2 | 51 | 41 | 50 | 39 | 46 | 57 | 49 | 65 |

Se queda el salpicón de 0,4 lados (agua por encima de 40 en la columna 2; con la pasiva 1, en el
borde).

### 59. Conos rehechos (activa 4), con tamaños estándar (solo medida)

Cada elemento tiene su cono (ver [habilidades.md](../habilidades.md)): Deflagración, Nevada,
Corriente infinita, Tormenta en abanico, Perdigonada, Estallido solar, Zarcillos de oscuridad y
Fauces. Tamaños y daños estándar, sin ajustar: el ajuste se hará en una fase aparte.
`tools/simulations/simular.sh 4` (`duelos-activa-4.pdf`):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 4 antes | 33 | 29 | 62 | 25 | 58 | 51 | 52 | 91 | 10 |
| 4 ahora | 36 | 61 | 80 | 1 | 22 | 57 | 57 | 87 | 46 |

Muy descompensado: la Nevada (1 %) apenas hace daño y la Perdigonada (22 %) baja mucho; la
Tormenta en abanico (80 %) y las Fauces (87 %) dominan; la Corriente infinita sube de 29 a 61.
46 duelos llegan a los 120 s.

### 60. Conos que avanzan como un proyectil (solo medida)

Los conos dejan de ser un área que actúa de golpe: salen de donde se lanzan y avanzan más despacio
(Deflagración 1,1 s, Nevada 1,3 s, Tormenta en abanico 0,9 s, Perdigonada 0,8 s, onda del Estallido
solar 0,8 s; la Corriente infinita, una ráfaga que recorre el infinito en 1,6 s con 0,65 lados de
radio). Los de frente solo golpean al pasar. Las Fauces siguen golpeando de golpe (zarpazo a los
0,4 s). Sin ajustar tamaños:

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 4 antes | 36 | 61 | 80 | 1 | 22 | 57 | 57 | 87 | 46 |
| 4 ahora | 40 | 78 | 70 | 3 | 21 | 50 | 58 | 80 | 35 |

Sigue muy descompensado: la Nevada (3 %) y la Perdigonada (21 %) muy bajas; la Corriente infinita
(78 %), la sangre (80 %) y la Tormenta en abanico (70 %) altas. 35 duelos llegan a los 120 s.

### 61. Perdigonada en ráfaga (2026-12-19)

La Perdigonada deja de soltar todas las piedras a la vez: durante 2 s dispara **8 perdigonadas, una
cada 0,25 s**, desde donde esté el pájaro, que recorren el cono en 0,8 s. Cada una apunta al rival,
pero sin salirse del cono de la anterior (gira como mucho 0,45 rad); hace **0,25 golpes** y la
resistencia de la tierra se gana una sola vez por lanzamiento:

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 4 antes | 40 | 78 | 70 | 3 | 21 | 50 | 58 | 80 | 35 |
| 4 ahora | 39 | 78 | 69 | 3 | 27 | 48 | 56 | 80 | 19 |

La tierra sube del 21 al 27 %.

### 62. Nevada con estallido de frío; pasiva 1 y aura con el cono (2026-12-19)

La Nevada golpea igual en todo el cono (antes bajaba a × 0,4 al final) y la nieve que queda ya no
enfría; a los **2 s** de lanzarla **estalla el frío** en todo el cono: sin daño, enfría y **congela
0,5 s** (como el Círculo polar) a quien ya estuviera enfriado. Se añaden las combinaciones de la
pasiva 1 y del aura con el cono; los tres resultados van en un solo PDF
(`simular.sh --conjunto duelos-activa-4-conjunto 4 P1_4 P2_4`, `duelos-activa-4-conjunto.pdf`):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 4 antes | 39 | 78 | 69 | 3 | 27 | 48 | 56 | 80 | 19 |
| 4 ahora | 30 | 73 | 65 | 42 | 19 | 42 | 51 | 78 | 6 |
| P1_4 | 45 | 55 | 59 | 35 | 30 | 39 | 51 | 85 | 1 |
| P2_4 | 60 | 55 | 69 | 31 | 22 | 37 | 74 | 52 | 0 |

El agua pasa del 3 al 42 % sola (35 % con la pasiva 1 y 31 % con el aura); el fuego y la tierra
bajan (30 y 19 %), sobre todo porque antes ganaban casi siempre a la Nevada. Con pasiva, el aire
baja al 55 % y la sangre sigue alta con la pasiva 1 (85 %); con el aura, la oscuridad (74 %) y el
fuego (60 %) suben.

### 63. Conos más pequeños: electricidad, sangre y aire (2026-12-19)

Objetivo: que ninguno de los tres pase del 65 % ni solo ni con pasiva. La Tormenta en abanico pasa a
× 0,85 de largo (2,55 lados) y las Fauces a × 0,75 (2,25 lados) (`ConeSpecial.lengthFactor`; la IA
del rival lo tiene en cuenta para lanzarlo); la Corriente infinita, lóbulos de × 0,85 (2,55 lados) y
ráfaga de 0,55 lados de radio (antes 0,65). Una pasada (`simular.sh --conjunto duelos-activa-4-conjunto 4 P1_4 P2_4`):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| 4 antes | 30 | 73 | 65 | 42 | 19 | 42 | 51 | 78 | 6 |
| 4 ahora | 44 | 64 | 51 | 52 | 31 | 55 | 65 | 39 | 28 |
| P1_4 antes | 45 | 55 | 59 | 35 | 30 | 39 | 51 | 85 | 1 |
| P1_4 ahora | 58 | 42 | 48 | 45 | 41 | 49 | 61 | 55 | 2 |
| P2_4 antes | 60 | 55 | 69 | 31 | 22 | 37 | 74 | 52 | 0 |
| P2_4 ahora | 70 | 50 | 62 | 36 | 25 | 44 | 81 | 32 | 0 |

Ninguno de los tres pasa del 65 % (aire 64 % solo; electricidad 62 % con el aura). La sangre se
queda corta (39 % sola, 32 % con el aura). Con el aura, la oscuridad (81 %) y el fuego (70 %) suben:
queda para otro paso.

### 64. Perdigonada, Fauces y Zarcillos con pasiva (2026-12-19)

Desde aquí los conos se miran solo con la pasiva 1 y con el aura (`simular.sh --conjunto
duelos-activa-4-conjunto P1_4 P2_4`). Objetivos: aire por debajo del 55 %; tierra por encima del
40 % en las dos; Fauces más grandes sin pasar del 65 %; oscuridad entre el 50 y el 65 %.

| Paso | Cambio | P1_4: Aire / Tierra / Oscur. / Sangre | P2_4: Aire / Tierra / Oscur. / Sangre |
|---|---|---|---|
| Antes (63) | — | 42 / 41 / 61 / 55 | 50 / 25 / 81 / 32 |
| 64a | Perdigonada 0,5 golpes; Fauces × 0,85; zarcillos 0,95 | 37 / 78 / 40 / 66 | 46 / 53 / 70 / 39 |
| 64b | Fauces × 0,82; zarcillos 1,02 | 38 / 79 / 47 / 61 | 47 / 53 / 73 / 37 |
| 64c | Zarcillos 1,06 | 37 / 79 / 49 / 61 | 46 / 53 / 75 / 36 |
| 64d | Zarcillos 1,08 (se queda) | 37 / 78 / 53 / 61 | 45 / 52 / 75 / 36 |

Final:

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1_4 | 49 | 37 | 41 | 39 | 78 | 42 | 53 | 61 | 1 |
| P2_4 | 64 | 45 | 55 | 33 | 52 | 39 | 75 | 36 | 0 |

El aire ya estaba por debajo del 55 % con pasiva, así que no se toca. Con 0,5 golpes la tierra pasa
del 40 % en las dos (78 % con la pasiva 1: alta), sin agrandarla. La oscuridad no cabe entre el 50 y
el 65 % en las dos solo con el tamaño: lo que la baja con el aura la hunde con la pasiva 1 (con 0,95,
40 % y 70 %); se deja en 53 % con la pasiva 1, y el 75 % con el aura queda para tratarlo aparte.

### 65. Largo de cada cono por rangos con pasiva (2026-12-19)

Rangos pedidos (`simular.sh --conjunto duelos-activa-4-conjunto P1_4 P2_4`): aire, fuego, tierra y
agua entre el 30 y el 52 % con la pasiva 1 y entre el 38 y el 52 % con el aura; sangre,
electricidad, luz y oscuridad al menos el 45 % con las dos y como mucho el 65 % con el aura (con la
pasiva 1 sin máximo). Solo se toca el tamaño: el largo de cada cono (`lengthFactor`, ahora en todos),
los lóbulos y la ráfaga del aire y el largo de los zarcillos.

| Tanda | Cambio | P1_4 (Fu/Ai/El/Ag/Ti/Lu/Os/Sa) | P2_4 (Fu/Ai/El/Ag/Ti/Lu/Os/Sa) |
|---|---|---|---|
| Antes (64) | — | 49/37/41/39/78/42/53/61 | 64/45/55/33/52/39/75/36 |
| 65a | Fuego × 0,85, agua × 1,1, eléc. × 0,95, tierra × 0,8, luz × 1,1, Fauces × 0,95 | 27/35/53/49/50/54/50/81 | 44/40/67/43/34/49/76/48 |
| 65b | Fuego × 0,9, tierra × 0,83, eléc. × 0,92, zarcillos 1,0 | 34/36/50/51/54/55/38/82 | 50/41/63/43/35/50/71/47 |
| 65c (se queda) | Tierra × 0,8, zarcillos 1,08 | 34/36/48/49/49/54/49/81 | 49/40/63/42/33/50/75/48 |

Dentro: fuego, aire, agua, electricidad, luz y sangre. **Fuera, y no se arreglan con el tamaño:**

- **Tierra**: con el aura se queda en 33–35 % (mínimo 38) y, si se agranda, con la pasiva 1 pasa del
  52 % (× 0,8: 50/34; × 0,83: 54/35). La pasiva 1 (Piel de piedra) le da mucho más que el aura.
- **Oscuridad**: con el aura 71–76 % (máximo 65) y, si se achica, con la pasiva 1 baja del 45 %
  (1,08: 50/76; 1,0: 38/71).

### 66. Tierra y oscuridad, mirando solo el aura (2026-12-19)

En el juego, cuando se consigue el cono ya se tiene la pasiva 2, así que la combinación pasiva 1 +
cono no es habitual: desde aquí, para los conos, **solo cuenta `P2_4`** (`P1_4` se sigue simulando
como referencia). Objetivos: tierra por encima del 35 % subiendo el daño de la Perdigonada;
oscuridad sin pasar del 65 % reduciendo los zarcillos.

| Tanda | Cambio | P2_4 (Fu/Ai/El/Ag/Ti/Lu/Os/Sa) | P1_4 (referencia) |
|---|---|---|---|
| Antes (65) | — | 49/40/63/42/33/50/75/48 | 34/36/48/49/49/54/49/81 |
| 66a | Perdigonada 0,6 golpes; zarcillos 0,85 | 51/42/65/44/41/52/57/48 | 36/37/50/51/61/55/28/82 |
| 66b | Zarcillos 0,93 | 50/40/64/43/40/51/65/47 | 36/36/50/50/60/54/33/81 |
| 66c (se queda) | Zarcillos 0,9 (margen) | 50/40/64/43/41/51/63/48 | 36/36/50/50/61/55/32/82 |

Con el aura todos quedan en su rango: los débiles entre el 40 y el 50 % y los fuertes entre el 48 y
el 64 %.

### 67. Aura + largo alcance + cono (2026-12-19)

Sin cambios de balance. La pasiva 1 con el cono deja de simularse: cuando se consigue el cono ya se
tiene la pasiva 2. Se añade lo que lleva un pájaro en ese momento: el aura, la de largo alcance
(activa 3) como automática y el cono como manual, que en los dos bandos lanza la IA del rival (el
cono, solo con el enemigo a su alcance; con su retraso al azar de hasta 1 s). `simular.sh --conjunto
duelos-activa-4-conjunto P2_4 P2_3_4`:

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_4 | 50 | 40 | 64 | 43 | 41 | 51 | 63 | 48 | 0 |
| P2_3_4 | 38 | 55 | 34 | 61 | 51 | 48 | 37 | 77 | 0 |

Con la de largo alcance cambia mucho: la sangre sube al 77 % y el agua al 61 %; la electricidad
(34 %) y la oscuridad (37 %) caen.

### 68. Congelar quita el enfriado (2026-12-19)

Al congelar (Círculo polar y estallido de la Nevada), el congelado pierde el enfriado entero (antes lo
conservaba, así que podía volver a congelarse enseguida y seguía frenado):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_4 antes | 50 | 40 | 64 | 43 | 41 | 51 | 63 | 48 | 0 |
| P2_4 ahora | 52 | 42 | 63 | 37 | 41 | 52 | 64 | 49 | 0 |
| P2_3_4 antes | 38 | 55 | 34 | 61 | 51 | 48 | 37 | 77 | 0 |
| P2_3_4 ahora | 42 | 57 | 36 | 37 | 55 | 52 | 40 | 80 | 0 |

El agua baja al 37 % en las dos; con la de largo alcance, la sangre (80 %) sigue muy alta y la
electricidad (36 %) y la oscuridad (40 %) bajas.

### 69. Congelación de 1 s (2026-12-19)

La congelación del Círculo polar y del estallido de la Nevada pasa de 0,5 a **1 s**
(`POLAR_FREEZE_SECONDS`). Se probó antes adelantar el estallido de la Nevada a 1 s y se descartó sin
simular (el frente tarda 1,3 s en llegar al final).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_4 antes | 52 | 42 | 63 | 37 | 41 | 52 | 64 | 49 | 0 |
| P2_4 ahora | 53 | 43 | 63 | 36 | 42 | 51 | 64 | 48 | 0 |
| P2_3_4 antes | 42 | 57 | 36 | 37 | 55 | 52 | 40 | 80 | 0 |
| P2_3_4 ahora | 40 | 57 | 36 | 42 | 54 | 51 | 39 | 79 | 0 |

Apenas cambia: el agua sube del 37 al 42 % con la de largo alcance y se queda en el 36 % solo con el
cono.

### 70. Sin frenesí con 3 habilidades; auras de los dos bandos a la vez (2026-12-19)

Las simulaciones son IA contra IA en igualdad: los dos vuelan igual (línea recta y rebotes), lanzan la
manual con la misma IA (`playerManualAi`) y cada pareja juega la mitad de los duelos en cada bando.
Para comprobarlo se simularon **duelos espejo** (mismo elemento y habilidades en los dos bandos, 480
por configuración): tu pájaro debe ganar ~50 %. Con el aura + cono ganaba solo el **31 %**: las
auras se evaluaban primero las de tu pájaro, así que al tocarse los dos anillos solo se apagaba el
suyo (el del rival ya no veía un anillo encendido) y, al golpear el aura al pájaro, el empujón del
primero separaba a los dos antes de mirar el segundo. Ahora se evalúan a la vez
(`updateAuras`, `auraCatches`). Espejos después: aura + cono 51 %, cono solo 53 %, aura + largo
alcance + cono 50 %, aura + largo alcance 57 % (queda por mirar).

Además, si alguno de los que luchan lleva **3 habilidades** equipadas no hay frenesí
(`frenzyEnabled`): solo afecta a `P2_3_4`.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_4 antes | 53 | 43 | 63 | 36 | 42 | 51 | 64 | 48 | 0 |
| P2_4 sin frenesí (no cambia) | 53 | 43 | 63 | 36 | 42 | 51 | 64 | 48 | 0 |
| P2_4 auras a la vez | 76 | 34 | 74 | 29 | 32 | 48 | 69 | 38 | 2 |
| P2_3_4 antes | 40 | 57 | 36 | 42 | 54 | 51 | 39 | 79 | 0 |
| P2_3_4 sin frenesí | 43 | 51 | 30 | 33 | 61 | 51 | 43 | 89 | 1 |
| P2_3_4 auras a la vez | 43 | 51 | 30 | 32 | 58 | 52 | 44 | 90 | 3 |

Los ajustes de los conos de los pasos 63–66 se hicieron con el fallo de las auras, que deformaba
`P2_4`: con él corregido, el fuego (76 %), la electricidad (74 %) y la oscuridad (69 %) se pasan, y
el agua (29 %) y la tierra (32 %) se quedan cortas. Sin frenesí, la sangre sube al 90 % con largo
alcance + cono.

### 71. Tope a la curación de la sangre; Fauces y Nevada más grandes (2026-12-19)

Objetivo: sangre entre el 51 y el 65 % en todas las simulaciones con el aura (`P2_1`, `P2_3`, `P2_4`,
`P2_3_4`) y agua por encima del 35 % con el cono. Palancas: tope de la curación (`BLOOD_HEAL_MAX`,
nuevo), curación de partida y crecimiento por acierto, largo de las Fauces y de la Nevada. Sangre en
`P2_4` / `P2_3_4` (y en `P2_1` / `P2_3` cuando se midió):

| Tanda | Curación (partida → tope) | Fauces | Nevada | Sangre P2_4 / P2_3_4 | P2_1 / P2_3 |
|---|---|---|---|---|---|
| Antes (70) | 50 % → sin tope | × 0,95 | × 1,1 | 38 / 90 | 73 / 63 |
| 71a | 50 % → 75 % | × 1,1 | × 1,25 | 59 / 90 | |
| 71b | 50 % → 50 % | × 1,1 | × 1,25 | 52 / 83 | |
| 71c | 30 % → 50 % | × 1,2 | × 1,25 | 62 / 84 | |
| 71d | 0 % (sin curación) | × 1,2 | × 1,25 | 35 / 51 | |
| 71e | 10 % → 20 % | × 1,35 | × 1,25 | 65 / 73 | |
| 71f | 5 % → 15 % | × 1,4 | × 1,25 | 66 / 69 | |
| 71g (se queda) | 5 % → 10 % | × 1,3 | × 1,25 | 53 / 64 | 50 / 39 |
| 71h | 5 % → 30 % | × 1,2 | × 1,25 | 48 / 73 | 56 / 45 |

Final (71g):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_1 | 40 | 48 | 49 | 26 | 53 | 73 | 61 | 50 | 0 |
| P2_3 | 55 | 49 | 56 | 40 | 49 | 58 | 54 | 39 | 0 |
| P2_4 | 71 | 29 | 70 | 39 | 27 | 47 | 65 | 53 | 0 |
| P2_3_4 | 45 | 52 | 33 | 43 | 60 | 55 | 47 | 64 | 4 |

El agua queda por encima del 35 % con el cono (39 y 43 %). **La sangre no cabe en la franja en las
cuatro** solo con la curación y el tamaño de las Fauces: con largo alcance + cono gana siempre unos
25–28 puntos más que con solo el largo alcance, así que lo que mete una en la franja saca a la otra
(71g: 39 % con largo alcance; 71h: 73 % con largo alcance + cono). La curación pesa mucho y no de
forma lineal (sin curación 51 % y con el 30 % 84 % en `P2_3_4`).

### 72. Curación de la sangre fija y sin resistencia (2026-12-19)

La curación de la sangre pasa a ser un **10 % fijo** del daño de cada tick (no crece con los
aciertos) y se cuenta sobre el daño del tick **antes de la resistencia** del rival (antes, 5 % +5 % por
acierto hasta el 10 %, sobre lo que de verdad le quitaba):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_1 | 40 | 48 | 49 | 26 | 52 | 73 | 61 | 51 | 0 |
| P2_3 | 55 | 49 | 56 | 40 | 49 | 58 | 54 | 40 | 0 |
| P2_4 | 71 | 29 | 70 | 39 | 27 | 47 | 65 | 53 | 0 |
| P2_3_4 | 45 | 52 | 33 | 43 | 60 | 55 | 47 | 64 | 4 |

Casi igual que el paso 71 (la sangre ya se curaba el 10 % desde el segundo acierto y la resistencia
suele ser poca). La sangre sigue baja con el aura + largo alcance (40 %).

### 73. El cono se simula siempre como manual (2026-12-19)

Sin cambios de balance. Hasta aquí, en `4`, `P1_4` y `P2_4` el cono iba como **automática**: salía en
cuanto se recargaba, estuviera donde estuviera el rival, y quien recarga antes (la electricidad, con
su velocidad de ataque) lo lanzaba mucho más. En el juego el cono se usa como manual, así que ahora
**siempre va como manual** en las simulaciones (la IA lo lanza solo con el enemigo a su alcance); si
el pájaro lleva otra activa, esa va como automática. Los pasos 59–72 de `P2_4` (y `4`, `P1_4`) se
hicieron con el cono como automática.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_4 cono automático | 71 | 29 | 70 | 39 | 27 | 47 | 65 | 53 | 0 |
| P2_4 cono manual | 85 | 48 | 54 | 25 | 28 | 41 | 54 | 66 | 0 |
| P2_3_4 (ya era manual) | 45 | 52 | 33 | 43 | 60 | 55 | 47 | 64 | 4 |

Con el cono como manual, la electricidad baja del 70 al 54 % con el aura y el cono (era su recarga
rápida); el fuego sube al 85 % y el agua (25 %) y la tierra (28 %) se quedan cortas.

### 74. Tamaño de los conos con el cono como manual (2026-12-19)

Se reajusta el largo de los conos mirando **solo `P2_4`** (aura + cono, el cono como manual), con los
rangos acordados: aire, fuego, tierra y agua entre el 38 y el 52 %; sangre, electricidad, luz y
oscuridad entre el 45 y el 65 %. Luego se simula `P2_3_4` (con la de largo alcance) **sin corregir
nada** por ella, solo para verlo.

| Tanda | Cambio | P2_4 (Fu/Ai/El/Ag/Ti/Lu/Os/Sa) |
|---|---|---|
| Antes (73) | — | 85/48/54/25/28/41/54/66 |
| 74a | Fuego × 0,7, agua × 1,45, tierra × 1,0, luz × 1,2, Fauces × 1,2 | 54/43/48/40/63/46/53/53 |
| 74b (se queda) | Fuego × 0,65, tierra × 0,85 | 52/47/54/42/42/48/59/56 |

Largos finales: Deflagración × 0,65 (1,95 lados), Nevada × 1,45 (4,35), Tormenta en abanico × 0,92
(2,76), Perdigonada × 0,85 (2,55), Estallido solar × 1,2 (3,6), Fauces × 1,2 (3,6), Zarcillos 0,9 y
Corriente infinita con lóbulos de 2,55 lados y ráfaga de 0,55.

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_4 | 52 | 47 | 54 | 42 | 42 | 48 | 59 | 56 | 0 |
| P2_3_4 (sin corregir) | 32 | 48 | 32 | 57 | 67 | 57 | 48 | 58 | 0 |

Con el aura y el cono, todos en su rango (el fuego justo en el borde). Con la de largo alcance, el
fuego (32 %) y la electricidad (32 %) se quedan muy cortos y la tierra (67 %) y el agua (57 %) se
pasan de su máximo del 52 %.

### 75. Perdigonada con media resistencia (2026-12-20)

La Perdigonada sigue dando la resistencia de la tierra una sola vez por lanzamiento, pero ahora la
**mitad** de la de un golpe de tierra (`PelletConeSkill.resistanceFactor` = 0,5). Nada más cambia
(`simular.sh --conjunto duelos-activa-4-conjunto P2_4 P2_3_4`):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_4 antes | 52 | 47 | 54 | 42 | 42 | 48 | 59 | 56 | 0 |
| P2_4 ahora | 53 | 48 | 54 | 43 | **36** | 49 | 59 | 57 | 0 |
| P2_3_4 antes | 32 | 48 | 32 | 57 | 67 | 57 | 48 | 58 | 0 |
| P2_3_4 ahora | 33 | 49 | 33 | 59 | **59** | 59 | 49 | 60 | 0 |

La tierra baja 6 puntos con el aura y el cono (queda por debajo de su mínimo del 38 %) y 8 con la de
largo alcance (sigue por encima de su máximo del 52 %).

### 76. Perdigonada: 10 perdigonadas con su parte de resistencia (2026-12-20)

En vez de la media resistencia del paso 75: **10 perdigonadas** (antes 8), una cada **0,2 s** (siguen
siendo 2 s), de **0,5 golpes** cada una (antes 0,6) y cada una que da gana **1/10 de la resistencia**
de un golpe de tierra (si dan todas, la de un golpe entero; antes, la de un golpe entero con la
primera). La ficha de la habilidad enseña el daño de cada perdigonada (antes, el de un cono entero).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_4 (74) | 52 | 47 | 54 | 42 | 42 | 48 | 59 | 56 | 0 |
| P2_4 (75, media resistencia) | 53 | 48 | 54 | 43 | 36 | 49 | 59 | 57 | 0 |
| **P2_4 ahora** | 53 | 47 | 54 | 43 | **37** | 49 | 59 | 57 | 0 |
| P2_3_4 (74) | 32 | 48 | 32 | 57 | 67 | 57 | 48 | 58 | 0 |
| P2_3_4 (75, media resistencia) | 33 | 49 | 33 | 59 | 59 | 59 | 49 | 60 | 0 |
| **P2_3_4 ahora** | 33 | 49 | 33 | 58 | **60** | 58 | 48 | 60 | 0 |

Casi igual que con la media resistencia: la tierra, 37 % con el aura y el cono (mínimo 38) y 60 %
con la de largo alcance (máximo 52).

### 77. Arenal que se abre según viaja (2026-12-20)

Para bajar la tierra con la activa 3: el Arenal crece y pierde daño según viaja. A lo largo de
**5 lados** de recorrido su zona de golpe (y su dibujo) pasa de × 1 a **× 1,5** y su daño de × 1 a
**× 0,5** (`SandSkill.spreadBirds`, `maxSize`, `minDamage`); después se queda así. La fila «antes»
se ha simulado con el código de ahora sin este cambio (la de P1_3 del PDF anterior era antigua).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1_3 antes | 65 | 46 | 64 | 53 | 44 | 39 | 60 | 28 | 0 |
| P1_3 ahora | 65 | 45 | 62 | 52 | **52** | 38 | 60 | 26 | 0 |
| P2_3 antes | 55 | 49 | 56 | 40 | 49 | 58 | 54 | 40 | 0 |
| P2_3 ahora | 55 | 48 | 54 | 38 | **56** | 56 | 53 | 40 | 0 |
| P2_3_4 antes | 33 | 49 | 33 | 58 | 60 | 58 | 48 | 60 | 0 |
| P2_3_4 ahora | 33 | 49 | 32 | 57 | **63** | 57 | 49 | 59 | 0 |

Sale al revés de lo buscado: la tierra **sube** 8, 7 y 3 puntos. Con la zona de golpe más grande
acierta más a menudo, y cada acierto le da resistencia y ciega al rival; eso pesa más que la mitad
de daño.

### 78. Arenal sin cegar (2026-12-20)

Sobre el paso 77 (se abre según viaja), el Arenal **deja de cegar** (se quita el cegado del juego:
era lo único que cegaba).

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1_3 (77) | 65 | 45 | 62 | 52 | 52 | 38 | 60 | 26 | 0 |
| P1_3 ahora | 65 | 45 | 63 | 54 | **46** | 38 | 61 | 27 | 0 |
| P2_3 (77) | 55 | 48 | 54 | 38 | 56 | 56 | 53 | 40 | 0 |
| P2_3 ahora | 56 | 47 | 56 | 39 | **48** | 58 | 56 | 40 | 0 |
| P2_3_4 (77) | 33 | 49 | 32 | 57 | 63 | 57 | 49 | 59 | 0 |
| P2_3_4 ahora | 33 | 49 | 33 | 57 | **61** | 57 | 50 | 59 | 0 |

La tierra baja 6, 8 y 2 puntos: con las pasivas y la activa 3 vuelve a su franja (46 y 48 %), pero
con el aura, la de largo alcance y el cono sigue alta (61 %).

### 79. Balance por elemento en los PDF; todas las columnas de nuevo (2026-12-20)

Sin cambios de balance. Los PDF de duelos empiezan con una página de resumen con el **balance** de
cada elemento (+1 por rival al que gana más del 60 %, −1 por el que gana menos del 40 %; ver «Balance
de cada elemento» arriba) y se vuelven a simular todas las columnas con el código de ahora (varias
no se simulaban desde antes de los cambios de la sangre, pasos 71 y 72, y del Arenal). Balance:

| Código | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1 | +2 | −4 | −4 | −4 | +6 | +3 | −4 | +5 |
| P2 | +5 | −3 | +3 | −3 | −3 | −3 | +7 | −3 |
| 1 | −2 | +2 | 0 | −1 | −2 | +1 | +6 | −4 |
| 2 | 0 | +4 | +2 | 0 | −5 | +3 | +1 | −5 |
| 5 | −1 | −1 | +7 | −7 | +1 | +3 | −4 | +2 |
| 6 | +7 | −6 | +3 | −1 | −3 | −6 | +1 | +5 |
| P1_1 | 0 | −1 | 0 | −1 | −1 | +2 | +5 | −4 |
| P1_2 | +1 | +1 | 0 | −2 | +2 | +4 | +1 | −7 |
| P1_3 | +4 | −1 | +3 | +1 | −1 | −3 | +3 | −6 |
| P2_1 | −2 | −1 | −1 | −6 | −1 | +6 | +4 | +1 |
| P2_3 | +1 | −2 | +3 | −3 | +1 | +2 | +2 | −4 |
| P2_4 | +1 | −1 | +2 | −2 | −3 | −2 | +4 | +1 |
| P2_3_4 | −6 | 0 | −5 | +2 | +2 | +2 | +2 | +3 |

% de victorias de las que cambian respecto a su última simulación (las demás salen igual):

| Columna | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| 1 | 39 | 57 | 55 | 45 | 43 | 54 | 67 | 39 (antes 65) |
| 2 | 48 | 61 | 57 | 51 | 39 | 58 | 52 | 34 (antes 56) |
| 5 | 44 | 49 | 72 | 20 | 58 | 60 | 41 | 56 (antes 89) |
| P1_1 | 51 | 45 | 48 | 47 | 48 | 57 | 65 | 38 (antes 71) |
| P1_2 | 55 | 47 | 53 | 45 | 51 | 62 | 54 | 33 (antes 65) |

Lectura: con la curación de la sangre fija (paso 72), la sangre se hunde en las columnas sin aura
con la básica o la de corto alcance (balance −4 a −7). Los peores balances: sangre con pasiva 1 +
activa 2 (−7), agua con la de área (−7), aire y luz con la especial (−6), agua con el aura y la
básica (−6), y fuego y electricidad con el aura, la de largo alcance y el cono (−6 y −5).

### 80. Vuelve la curación de la sangre de antes; balance con franja de 45 a 55 (2026-12-20)

Se deshace el paso 72 (y el tope del 71): la sangre vuelve a curarse el **50 % de lo que quita cada
tick** con su primer acierto, **+5 % por cada acierto siguiente**, sin tope (`BLOOD_HEAL_FRACTION`
0,5, `BLOOD_HEAL_PER_HIT` 0,05). Además, el balance se cuenta ahora con **igualado del 45 al 55 %**
(antes 40–60): fuerte por encima del 55 % (+1) y débil por debajo del 45 % (−1). Todas las columnas
de nuevo:

| Columna (% de victorias) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1 | 55 | 24 | 24 | 23 | 85 | 65 | 24 | 100 | 452 |
| P2 | 88 | 29 | 75 | 29 | 29 | 29 | 93 | 29 | 1097 |
| 1 | 36 | 53 | 51 | 42 | 40 | 49 | 64 | 65 | 0 |
| 2 | 44 | 56 | 55 | 47 | 36 | 55 | 51 | 56 | 1 |
| 5 | 42 | 46 | 65 | 17 | 54 | 52 | 36 | 89 | 0 |
| 6 | 98 | 7 | 65 | 46 | 29 | 12 | 58 | 84 | 391 |
| P1_1 | 46 | 40 | 42 | 44 | 44 | 52 | 62 | 71 | 0 |
| P1_2 | 51 | 41 | 50 | 39 | 46 | 57 | 49 | 65 | 0 |
| P1_3 | 60 | 39 | 57 | 48 | 42 | 34 | 57 | 63 | 0 |
| P2_1 | 38 | 45 | 46 | 24 | 49 | 69 | 58 | 71 | 0 |
| P2_3 | 53 | 43 | 53 | 36 | 45 | 55 | 53 | 61 | 0 |
| P2_4 | 48 | 45 | 48 | 40 | 34 | 40 | 52 | 92 | 0 |
| P2_3_4 | 30 | 46 | 28 | 50 | 57 | 50 | 45 | 93 | 0 |

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1 | +2 | −4 | −4 | −4 | +5 | +2 | −4 | +7 |
| P2 | +5 | −3 | +3 | −3 | −3 | −3 | +7 | −3 |
| 1 | −6 | +2 | +2 | −2 | −6 | 0 | +5 | +5 |
| 2 | −4 | +3 | +2 | −2 | −6 | +2 | +2 | +3 |
| 5 | −1 | −2 | +5 | −7 | +1 | +1 | −4 | +7 |
| 6 | +7 | −6 | +3 | −1 | −3 | −6 | +1 | +5 |
| P1_1 | −1 | −3 | −3 | −2 | −3 | +2 | +4 | +6 |
| P1_2 | +1 | −4 | −1 | −4 | −1 | +3 | 0 | +6 |
| P1_3 | +3 | −4 | +2 | 0 | −3 | −5 | +2 | +5 |
| P2_1 | −6 | −2 | −1 | −6 | 0 | +5 | +3 | +7 |
| P2_3 | +3 | −2 | 0 | −5 | −2 | +1 | 0 | +5 |
| P2_4 | −1 | −1 | +2 | −3 | −5 | −1 | +2 | +7 |
| P2_3_4 | −6 | 0 | −5 | 0 | +2 | +1 | +1 | +7 |

Lectura: la sangre vuelve a estar arriba en casi todo (+5 a +7), y con el cono, muy por encima
(92–93 %). Con la franja más estrecha salen más fuertes y débiles: fuego y tierra −6 con la básica,
agua −7 con la de área y −6 con el aura y la básica.

### 81. Sangre: curación del 10 % que crece hasta el 100 % (2026-12-20)

La sangre se cura el **10 %** de lo que quita cada tick con su primer acierto (antes 50 %), **+5 % por
cada acierto siguiente**, con **tope del 100 %** (`BLOOD_HEAL_FRACTION` 0,1, `BLOOD_HEAL_PER_HIT`
0,05, `BLOOD_HEAL_MAX` 1). Todas las columnas de nuevo; balance con la franja de 45 a 55:

| Columna (% de victorias) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1 | 56 | 24 | 24 | 23 | 87 | 66 | 24 | 96 | 450 |
| P2 | 88 | 29 | 75 | 29 | 29 | 29 | 93 | 29 | 1097 |
| 1 | 39 | 54 | 53 | 44 | 41 | 53 | 66 | 50 | 0 |
| 2 | 46 | 60 | 57 | 48 | 37 | 57 | 51 | 43 | 1 |
| 5 | 43 | 46 | 67 | 18 | 57 | 54 | 38 | 77 | 0 |
| 6 | 99 | 7 | 65 | 46 | 29 | 13 | 58 | 83 | 383 |
| P1_1 | 49 | 42 | 45 | 46 | 45 | 55 | 64 | 53 | 0 |
| P1_2 | 54 | 45 | 52 | 43 | 49 | 60 | 52 | 46 | 0 |
| P1_3 | 63 | 42 | 61 | 51 | 45 | 36 | 59 | 43 | 0 |
| P2_1 | 39 | 47 | 48 | 25 | 51 | 72 | 60 | 57 | 0 |
| P2_3 | 55 | 45 | 55 | 38 | 47 | 57 | 54 | 48 | 0 |
| P2_4 | 52 | 46 | 52 | 41 | 36 | 45 | 57 | 70 | 0 |
| P2_3_4 | 31 | 47 | 31 | 53 | 58 | 52 | 47 | 80 | 0 |

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1 | +2 | −4 | −4 | −4 | +5 | +2 | −4 | +7 |
| P2 | +5 | −3 | +3 | −3 | −3 | −3 | +7 | −3 |
| 1 | −6 | +3 | +3 | −1 | −6 | +1 | +5 | +1 |
| 2 | −3 | +5 | +2 | −1 | −5 | +3 | +2 | −3 |
| 5 | −1 | −2 | +5 | −7 | +1 | +1 | −4 | +7 |
| 6 | +7 | −6 | +3 | −1 | −3 | −6 | +1 | +5 |
| P1_1 | 0 | −3 | −2 | −2 | −3 | +3 | +5 | +2 |
| P1_2 | +3 | −3 | 0 | −3 | 0 | +4 | +2 | −3 |
| P1_3 | +4 | −4 | +4 | +2 | −1 | −5 | +3 | −3 |
| P2_1 | −6 | −2 | 0 | −6 | +1 | +7 | +4 | +2 |
| P2_3 | +4 | −1 | +2 | −4 | −1 | +2 | +1 | −3 |
| P2_4 | 0 | −1 | +2 | −3 | −5 | −1 | +3 | +5 |
| P2_3_4 | −6 | 0 | −5 | 0 | +2 | +1 | +1 | +7 |

Lectura: la sangre queda entre medias en las columnas de activas sueltas (balance de −3 a +2), pero
sigue arriba con el cono (+5 y +7; 70 y 80 %), con la de área (+7) y con la especial (+5).

### 82. Simulaciones agrupadas por activa (2026-12-20)

Sin cambios de balance. Ya no se simulan las pasivas solas ni las activas solas: **cada activa con
las dos pasivas**, en un solo PDF (`duelos-activa-<n>.pdf`), y **el cono solo con el aura**, sin y con
la de largo alcance (`duelos-activa-4.pdf`). Se añaden `P2_2`, `P1_5`, `P2_5`, `P1_6` y `P2_6`
(`simular.sh --todo`). Las demás salen igual que en el paso 81.

| Código (% de victorias) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P2_2 | 52 | 53 | 53 | 26 | 38 | 68 | 65 | 44 | 1 |
| P1_5 | 55 | 36 | 58 | 45 | 57 | 42 | 28 | 78 | 0 |
| P2_5 | 76 | 73 | 70 | 8 | 27 | 42 | 64 | 40 | 0 |
| P1_6 | 97 | 0 | 64 | 46 | 33 | 20 | 56 | 84 | 22 |
| P2_6 | 93 | 7 | 69 | 39 | 29 | 13 | 62 | 87 | 419 |

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1_1 | 0 | −3 | −2 | −2 | −3 | +3 | +5 | +2 |
| P2_1 | −6 | −2 | 0 | −6 | +1 | +7 | +4 | +2 |
| P1_2 | +3 | −3 | 0 | −3 | 0 | +4 | +2 | −3 |
| P2_2 | 0 | +2 | 0 | −7 | −4 | +7 | +4 | −2 |
| P1_3 | +4 | −4 | +4 | +2 | −1 | −5 | +3 | −3 |
| P2_3 | +4 | −1 | +2 | −4 | −1 | +2 | +1 | −3 |
| P2_4 | 0 | −1 | +2 | −3 | −5 | −1 | +3 | +5 |
| P2_3_4 | −6 | 0 | −5 | 0 | +2 | +1 | +1 | +7 |
| P1_5 | +2 | −4 | +3 | −2 | +2 | −3 | −5 | +7 |
| P2_5 | +6 | +3 | +4 | −7 | −5 | −1 | +3 | −3 |
| P1_6 | +7 | −7 | +3 | −1 | −3 | −5 | +1 | +5 |
| P2_6 | +6 | −6 | +3 | −1 | −3 | −6 | +1 | +6 |

Lectura: con el aura, el agua es débil contra casi todos con la básica, la de corto alcance y la de
área (−6, −7, −7) y la luz fuerte contra todos con la básica y la de corto alcance (+7). La especial
sigue muy rota (fuego +7/+6, aire −7/−6; con el aura, 419 duelos llegan a los 120 s).

### 83. Intento de equilibrar por balance la activa 1 con el tamaño (2026-12-20) — atascado

Objetivo (balance, franja 45–55), en todas las combinaciones: agua, fuego, tierra y aire entre −4
y +1; sangre, oscuridad, electricidad y luz entre −1 y +4. Solo se puede tocar el tamaño de la
partícula y de su zona de golpe (nuevo `PetSkillEntity.hitSize`, por id en
`PetSkillsCatalog.HIT_SIZES`; vacío = todo × 1), nunca las pasivas. Para que el balance no dependa
del ruido se probó con 300 duelos por pareja (con 100, una casilla cerca del 45 o del 55 % cambia
de lado por azar).

Partida (300 duelos): P1_1 aire −6, oscuridad +5; P2_1 fuego −5, agua −7, luz +7.

| Tamaño probado | P1_1 | P2_1 |
|---|---|---|
| Agua × 1 / × 1,15 / × 1,35 | agua +1 / +5 / +7 | agua −7 / −6 / −1 |
| Luz × 0,8 / × 0,9 / × 1 / × 1,1 | luz −6 / −5 / +1 / +6 | luz +1 / +5 / +7 / +7 |

Atascado en la **activa 1**: el agua y la luz van en sentidos opuestos con cada pasiva. El agua
necesita crecer para no ser débil con el aura (−4 o más), pero con la pasiva 1 enseguida pasa de
+1; la luz tendría que encoger para no pasar de +4 con el aura, pero con la pasiva 1 baja de −1.
Ningún tamaño de la básica cumple las dos. Se deja todo a × 1 (sin cambios).

### 84. Activa 1: también la velocidad del proyectil (2026-12-20) — atascado

Sobre el paso 83, en la activa 1 (y solo en ella) se puede mover también la velocidad del proyectil
de cada básica (nuevo `PetSkillEntity.speedFactor`, por id en `PetSkillsCatalog.SPEEDS`; vacío = × 1).
300 duelos por pareja. Lo que hace falta: agua con P1_1 ≤ +1 y con P2_1 ≥ −4; luz con P1_1 ≥ −1 y con
P2_1 ≤ +4.

| Agua (tamaño, velocidad) | P1_1 | P2_1 |
|---|---|---|
| × 1, × 1 | +1 | −7 |
| × 1, × 1,4 | +6 | 0 |
| × 0,8, × 1,5 | +3 | −6 |
| × 1,3, × 0,7 | −1 | −7 |
| × 1,35, × 1 (paso 83) | +7 | −1 |

| Luz (tamaño, velocidad) | P1_1 | P2_1 |
|---|---|---|
| × 1, × 1 | +1 | +7 |
| × 1,15, × 0,7 | −3 | +6 |
| × 0,8, × 1,4 | +3 | +7 |
| × 1, × 0,6 | −7 | −2 |
| × 1,2, × 0,5 | −5 | +2 |

Sigue atascado en la activa 1: la velocidad hace lo mismo que el tamaño (más o menos fuerza en las
dos combinaciones a la vez). El agua solo deja de ser débil con el aura cuando ya domina con la
pasiva 1, y la luz solo baja de +4 con el aura cuando ya es débil con la pasiva 1. Se deja todo a × 1.

### 85. Siempre con la pasiva de su nivel; activas 1 y 2 equilibradas por tamaño (2026-12-20)

Nueva regla: **nunca sin pasiva**, y cada activa con la pasiva de su nivel (la activa 1 con la pasiva
1; las demás con el aura). 300 duelos por pareja. Objetivo de balance (45–55): agua, fuego, tierra y
aire entre −4 y +1; sangre, oscuridad, electricidad y luz entre −1 y +4. Solo se toca el tamaño de
cada activa (`PetSkillsCatalog.HIT_SIZES`), en orden de nivel.

| Nivel | Tandas | Balance final (Fu/Ai/El/Ag/Ti/Lu/Os/Sa) |
|---|---|---|
| Activa 1 (P1_1) | Partida: aire −6, oscuridad +5. Ráfaga × 1,1 y Sombra × 0,95 → electricidad −2, oscuridad +5. **Sombra × 0,85 y Rayo × 1,1** | −2 / −2 / +4 / −1 / −1 / −1 / +3 / 0 ✔ |
| Activa 2 (P2_2) | Partida: agua −7, luz +6, oscuridad +5, sangre −2. Marea × 1,3, Destello × 0,85, Orbe × 0,85, Colmillo × 1,1 → fuego +3. **Lenguas de fuego × 0,9 y Roca × 1,05** | 0 / +1 / +2 / −4 / −2 / −1 / +3 / +1 ✔ |
| Activa 3 (P2_3) | Ya en rango sin tocar nada | +1 / −2 / +2 / −4 / −1 / +1 / +3 / 0 ✔ |
| Activa 4 (P2_4 / P2_3_4) | Partida: P2_4 fuego +2, sangre +5; P2_3_4 fuego −6, electricidad −5, sangre +7. Probado: Fauces × 1 y × 0,9, Tormenta × 1,15 y × 1,03, Perdigonada × 0,8 | **Atascado** |

Activa 4, lo probado (P2_4 / P2_3_4):

| Cambio | Fuego | Elec. | Sangre |
|---|---|---|---|
| Partida | +2 / −6 | 0 / −5 | +5 / +7 |
| Fauces × 1, Tormenta × 1,15 | +1 / −6 | +7 / −3 | −1 / +6 |
| Fauces × 0,9, Tormenta × 1,03, Perdigonada × 0,8 | +2 / −6 | +5 / −4 | −1 / +6 |

Atasco del cono: con la de largo alcance (P2_3_4) el fuego (−6) y la electricidad (−5) se hunden y la
sangre (+6/+7) domina casi sin depender del tamaño de su cono; para subirlos o bajarlos ahí, en P2_4
se salen por el otro lado (electricidad +5/+7, sangre −1). Los conos se dejan como estaban.

Resultado de todas (`simular.sh --todo`, ya con los tamaños de las activas 1 y 2):

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1_1 | −2 | −2 | +4 | −1 | −1 | −1 | +3 | 0 |
| P2_2 | 0 | +1 | +2 | −4 | −2 | −1 | +3 | +1 |
| P2_3 | +1 | −2 | +2 | −4 | −1 | +1 | +3 | 0 |
| P2_4 | +2 | −1 | 0 | −4 | −4 | −1 | +3 | +5 |
| P2_3_4 | −6 | +1 | −5 | −1 | +2 | +2 | 0 | +7 |
| P2_5 | +5 | +4 | +5 | −7 | −5 | −1 | +2 | −3 |
| P2_6 | +6 | −6 | +3 | −1 | −3 | −6 | +1 | +6 |

### 86. Activas 2 y 3 también con la pasiva 1 (2026-12-20)

Las activas 2 y 3 se simulan con las dos pasivas. Con los tamaños del paso 85 (balance 45–55):

| Balance | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1_2 | −2 | −3 | +4 | +6 | +1 | −5 | −6 | +5 |
| P2_2 | 0 | +1 | +2 | −4 | −2 | −1 | +3 | +1 |
| P1_3 | +5 | −4 | +4 | +1 | −2 | −4 | +3 | −3 |
| P2_3 | +1 | −2 | +2 | −4 | −1 | +1 | +3 | 0 |

Con la pasiva 1 se salen del rango: en la activa 2 agua (+6), luz (−5), oscuridad (−6) y sangre (+5); en
la activa 3 fuego (+5), luz (−4) y sangre (−3).

### 87. La manual enfría la automática (2026-12-20)

Lanzar la manual deja la automática en enfriamiento; al revés, no. En las simulaciones solo hay
automática y manual a la vez en P2_3_4 (P2_4 sale idéntica). Primero se probó con 1 s y luego con la
recarga entera de la automática, que es lo que queda (`DuelGame.useManual`).

| P2_3_4, % medio | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| Sin bloqueo | 29 | 49 | 32 | 53 | 57 | 55 | 48 | 78 | 2 |
| Bloqueo de 1 s | 31 | 49 | 32 | 47 | 58 | 57 | 49 | 77 | 4 |
| **Recarga entera** | 32 | 44 | 42 | 52 | 55 | 57 | 39 | 79 | 10 |

Balance con la recarga entera: −5 / −1 / −3 / +1 / +2 / +3 / −4 / +7 (antes −6 / +1 / −5 / −1 / +2 / +2 /
0 / +7). Con 1 s casi no cambia nada: de media cada cono retrasa la automática unos 0,25 s.

Control de la electricidad (sin la velocidad de ataque que gana al acertar, `ELECTRIC_ATTACK_PER_HIT`
a 0): sin bloqueo 8 %, con la recarga entera 13 % (+5); con su velocidad de ataque, 32 → 42 % (+10). La
mitad de su mejora viene de su recarga cada vez más corta y la otra mitad de lo que pierden los rivales.
La oscuridad es la que más pierde (48 → 39 %) y hay más duelos que llegan a los 120 s (2 → 10; 7 de
ellos, tierra contra oscuridad).

### 88. Canalización de los conos y zarcillos que se abren (2026-12-20)

Fuego sin canalizar (como el aire), sangre canaliza 1 s (antes 0,6) y los Zarcillos de oscuridad se
abren 10° por cada golpe de oscuridad del enemigo (hasta 9, +90°) con más zarcillos.

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P2_4 antes | +2 | −1 | 0 | −4 | −4 | −1 | +3 | +5 |
| P2_4 ahora | +1 | +1 | +1 | −4 | −6 | −1 | +2 | +6 |
| P2_3_4 antes | −5 | −1 | −3 | +1 | +2 | +3 | −4 | +7 |
| P2_3_4 ahora | −6 | −1 | −3 | +1 | +2 | +3 | −3 | +7 |

Las medias casi no cambian, pero sí algunas parejas: fuego contra tierra 33 → 69 % (P2_4) y 16 → 42 %
(P2_3_4); fuego contra aire 58 → 37 % (P2_4); sangre contra oscuridad 52 → 71 % (P2_4), aunque la
sangre canaliza más y los zarcillos se abren.

**Por qué la sangre gana a la oscuridad (P2_4):** con una prueba solo de esa pareja (300 duelos, mismas
semillas) se vio que lo decide la canalización de 1 s de la sangre, no los zarcillos. Con la sangre a 0,6 s
la oscuridad gana 126 de 300 (143 sin abrir los zarcillos); con 1 s, 87 (73 sin abrir). El cono de la
oscuridad acierta un 75 % con la sangre a 0,6 s y un 58–60 % con 1 s. La IA lanza los zarcillos con el
rival a menos de 3 lados más su radio (el largo de un cono sin `lengthFactor`), pero cada zarcillo llega
a 0,9 × (0,75–1) del cono: unos 2–2,7 lados. Lanzados a 3 lados o más, aciertan un 69 % si la sangre
vuela (se acerca y entra) y un 46 % si está quieta canalizando.

### 89. La oscuridad sin canalizar y Deflagración más larga (2026-12-20)

Zarcillos de oscuridad sin canalización (como el fuego y el aire) y Deflagración × 0,75 de largo (2,25
lados; antes × 0,65).

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P2_4 antes | +1 | +1 | +1 | −4 | −6 | −1 | +2 | +6 |
| P2_4 ahora | +5 | −1 | 0 | −4 | −6 | −2 | +3 | +5 |
| P2_3_4 antes | −6 | −1 | −3 | +1 | +2 | +3 | −3 | +7 |
| P2_3_4 ahora | −4 | −3 | −4 | 0 | 0 | +3 | +1 | +7 |

El fuego pasa de 51 a 62 % con el cono solo, pero con largo alcance sigue en 40 %. La oscuridad sube de
38 a 47 % con largo alcance (más contra electricidad, agua y tierra); contra la sangre sigue igual
(27 % y 24 %).

### 90. Fauces consume el robo de vida (2026-12-20)

Si el enemigo ya sufre robo de vida, las Fauces lo consumen de golpe (daño y curación restantes) en vez de
aplicar otro, y no cuentan como acierto de sangre. Hipótesis: con el cono solo apenas cambia (solo
interactúa con el anillo); con el Encanto carmesí pierde la sangría constante.

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P2_4 antes | +5 | −1 | 0 | −4 | −6 | −2 | +3 | +5 |
| P2_4 ahora | +5 | −1 | 0 | −4 | −6 | −2 | +3 | +5 |
| P2_3_4 antes | −4 | −3 | −4 | 0 | 0 | +3 | +1 | +7 |
| P2_3_4 ahora | −2 | −3 | −2 | +2 | +2 | +5 | +1 | −3 |

Se cumple: con el cono solo la sangre se queda en 69–70 %; con largo alcance cae de 77 a 43 %. La luz sube
a +5 solo por ganar ahora a la sangre (22 → 68 %); contra los demás no cambia. Contra la oscuridad sigue
en 91 %.

### 91. Fauces: el zarpazo que consume el robo cuenta como acierto (2026-12-20)

Como el paso 90, pero el zarpazo que consume el robo de vida sí cuenta como acierto de sangre: primero
sube la curación (+5 %) y luego se cura de golpe; sigue sin aplicar un robo nuevo.

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P2_4 | +5 | −1 | 0 | −4 | −6 | −2 | +3 | +5 |
| P2_3_4 antes | −2 | −3 | −2 | +2 | +2 | +5 | +1 | −3 |
| P2_3_4 ahora | −3 | −3 | −3 | +1 | +2 | +4 | +1 | +1 |

Con largo alcance la sangre pasa de 43 a 54 % (77 % antes del paso 90); con el cono solo no cambia.

### 92. Nueva simulación: aura + corto alcance + cono (P2_2_4) (2026-12-20)

El aura, la activa 2 como automática y el cono como manual, en el mismo PDF que el resto del cono.

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P2_2_4 | −4 | +1 | −4 | +3 | −4 | 0 | +1 | +7 |
| % medio | 39 | 48 | 38 | 61 | 39 | 48 | 49 | 78 |

La sangre gana a todos (68–94 %). Counters extremos: aire contra sangre 6 %, aire contra agua 10 %.

### 93. Tormenta en abanico más larga (2026-12-20)

Se alarga el cono de electricidad hasta que con la activa 2 o con la 3 quede en 0 (o +1/+2). Tandas
(P2_3_4 / P2_2_4): × 0,92 (partida) −3 / −4; × 1,05 +1 / 0 ✔; × 1,2 +2 / +4. Se deja en **× 1,05**
(3,15 lados).

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P2_4 | +5 | −2 | +3 | −4 | −6 | −3 | +3 | +4 |
| P2_3_4 | −3 | −4 | +1 | +1 | +1 | +3 | +1 | 0 |
| P2_2_4 | −5 | 0 | 0 | +3 | −5 | −1 | +1 | +7 |

Con el cono solo, la electricidad pasa de 0 a +3 (de 50 a 63 %).

### 94. Nuevo orden de la campaña y cono con la activa 2 contra la 3 del mismo elemento (2026-12-20)

Sin cambios de balance. La campaña enseña ahora en cada elemento básica o pasiva 1, **activa 2**,
pasiva 2 y activas 3 a 6, así que cambia qué pasiva se simula con cada activa: **la activa 2 con
las dos pasivas** (`P1_2` y `P2_2`) y **de la 3 en adelante solo con el aura** (`P2_<n>`); ya no se
hace `P1_3` (`simular.sh`).

Nueva página en `duelos-activa-4.pdf`: dentro de cada elemento, aura + activa 2 (automática) + cono
contra aura + activa 3 (automática) + cono (`P2_2v3_4`,
`SkillMatchupSimulation.simulateConeComboShortAgainstLongSameElement`; 600 duelos por elemento,
alternando lados). % de victorias del combo con la activa 2 / con la 3:

| Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|
| 22 / 78 | 21 / 79 | 21 / 79 | 44 / 56 | 52 / 48 | 44 / 56 | 17 / 83 | **90 / 10** |

Con el cono, la activa 3 es la mejor automática en seis elementos. Las excepciones son la tierra,
donde están igualadas (12 duelos acaban por tiempo), y la sangre, donde Colmillo + Fauces gana el
90 % a Encanto carmesí + Fauces.

### 95. Destello: estallido más grande (2026-12-20)

El estallido del Destello al colapsar pasa de 1,25 a **2,5 veces** su zona de golpe (el doble de
radio). La oscuridad se deja como está: su fuerza con el Velo es de su sinergia con la pasiva 2.

| % victorias | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1_2 antes | 47 | 44 | 57 | 61 | 52 | 43 | 39 | 57 |
| **P1_2 ahora** | 43 | 41 | 53 | 58 | 48 | **68** | 36 | 54 |
| P2_2 antes | 48 | 51 | 55 | 44 | 42 | 48 | 59 | 54 |
| **P2_2 ahora** | 44 | 47 | 50 | 41 | 38 | **74** | 55 | 50 |
| P2_2_4 antes | 37 | 46 | 51 | 59 | 36 | 46 | 49 | 76 |
| **P2_2_4 ahora** | 35 | 42 | 48 | 56 | 33 | **65** | 47 | 74 |

Balance de la luz: P1_2 −5 → **+6**, P2_2 −1 → **+7**, P2_2_4 −1 → **+5**. En el espejo del cono
(`P2_2v3_4`), la luz con el Destello pasa del 44 al **64 %** contra la Lanza de luz.

Se pasa de largo: se deja en el punto intermedio, **1,875 veces** (×1,5 de radio respecto al original).

| % victorias | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| **P1_2 (1,875)** | 45 | 43 | 55 | 60 | 51 | **52** | 37 | 56 |
| **P2_2 (1,875)** | 46 | 50 | 53 | 43 | 41 | **58** | 57 | 52 |
| **P2_2_4 (1,875)** | 36 | 44 | 49 | 58 | 35 | **53** | 48 | 76 |

Balance de la luz: P1_2 **−1**, P2_2 **+4**, P2_2_4 **+1** (con 1,25: −5, −1, −1; con 2,5: +6, +7,
+5). Espejo del cono: Destello 51 % contra Lanza de luz.

### 96. El área como manual y sus combos, como el cono (P2_3_5, P2_2_5, P2_2v3_5) (2026-12-20)

Sin cambios de balance. El área (activa 5) pasa a simularse como manual, igual que el cono, y
`duelos-activa-5.pdf` lleva el mismo juego de páginas que el del nivel 4: aura + área (`P2_5`), aura +
largo alcance (automática) + área (`P2_3_5`), aura + corto alcance (automática) + área (`P2_2_5`) y la
página de mismo elemento (`P2_2v3_5`). 300 duelos por pareja (P2_5, 100).

| % victorias | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P2_5 antes (automática) | 76 | 72 | 75 | 7 | 27 | 41 | 62 | 41 |
| P2_5 (manual) | 80 | 75 | 73 | 10 | 28 | 35 | 60 | 40 |
| P2_3_5 | 59 | 67 | 63 | 16 | 59 | 42 | 44 | 50 |
| P2_2_5 | 56 | 67 | 58 | 27 | 57 | 38 | 43 | 54 |

| Balance (45–55) | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P2_5 | +6 | +5 | +4 | −7 | −5 | −3 | +1 | −1 |
| P2_3_5 | +4 | +4 | +5 | −7 | +2 | −3 | −4 | −1 |
| P2_2_5 | +4 | +5 | +4 | −7 | +1 | −3 | −4 | 0 |

Mismo elemento (`P2_2v3_5`), % del combo con la activa 2 / con la 3:

| Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|
| 39 / 61 | 44 / 56 | 30 / 70 | 61 / 39 | 64 / 36 | 70 / 30 | 23 / 77 | 71 / 29 |

El agua se queda muy abajo en las tres (10–27 %). Fuego, aire y electricidad salen altos en las tres.
La tierra sube mucho con una automática (del 28 a casi el 60 %). En el espejo de la tierra, 469 de
los 600 duelos acaban por tiempo.

### 97. El señuelo: zona de golpe y dificultad inicial (2026-12-24)

`DecoySimulation` (disparador `RUN_DECOY`): mascotas de cinco etapas × 8 elementos × 3 partidas, con la
manual lanzada por la IA y cartas al azar. Dos medidas, media (mediana): el **nivel** al que llegan
empezando en el 1, y las **oleadas** que aguantan empezando donde les toca (`DecoyRules.startLevel`).

| Etapa (puntuación, nivel inicial) | Zona × 1,0: nivel | oleadas | Zona × 1,8: nivel | oleadas |
|---|---|---|---|---|
| Inicio (1, 1) | 7,2 (6,7) | 7,1 (6,8) | 8,9 (8,8) | 9,1 (8,8) |
| Nivel 3 (7, 1) | 9,8 (9,5) | 9,8 (9,8) | 13,1 (12,3) | 14,8 (12,7) |
| Nivel 6 (15, 1) | 8,0 (7,8) | 8,8 (8,2) | 9,8 (9,5) | 9,4 (8,8) |
| Nivel 10 (25, 3) | 13,0 (13,0) | 10,4 (10,7) | 19,9 (15,7) | 20,5 (14,5) |
| Nivel 15 (36, 5) | 11,5 (10,7) | 10,2 (7,5) | 21,5 (13,3) | 12,2 (8,5) |

- **Elegido**: zona de golpe **× 1,8**, nivel esperado **9 + puntuación / 6** y **10** de calentamiento: la
  mediana aguanta entre 8 y 15 oleadas, alrededor de las 10 del cofre.
- **Descartado**: 5 + puntuación / 2 con 5 de calentamiento: muchas mascotas solo duraban de 1 a 5 oleadas.

### 98. Rivales del tutorial (2026-12-24)

`TutorialSimulation` (disparador `RUN_TUTORIAL`): los pájaros guiados, de nivel 0 y en automático, 200
combates por caso. % de victorias según la vida y el daño del rival respecto a los normales.

| Vida × daño | Jefe 1 | Jefe 2 | Jefe 3 |
|---|---|---|---|
| 1,0 × 1,0 | 1,5 | 0 | 0,5 |
| 0,6 × 0,6 | 32,5 | 20 | 11,5 |
| 0,5 × 0,5 | 55,5 | 45,5 | 29,5 |
| 0,4 × 0,4 | 80 | 78,5 | 51,5 |
| 0,4 × 0,3 | 90,5 | 90 | 68 |
| 0,4 × 0,2 | 96 | 99 | 87,5 |
| 0,3 × 0,3 | 96 | 97 | 79 |
| **0,3 × 0,2** (elegido) | **99** | **100** | **94** |
| 0,25 × 0,2 | 99,5 | 100 | 95,5 |

| Vida × daño | Intermedios de la etapa 2 | Etapa 3 |
|---|---|---|
| 1,0 × 1,0 | 49,5 | 76,5 |
| 0,6 × 0,6 | 84 | 97,5 |
| **0,5 × 0,5** (elegido) | **93,5** | **99,5** |
| 0,5 × 0,4 | 96 | 100 |

Desde entonces el tutorial solo tiene los dos primeros jefes (y sus factores no cambian); las columnas del tercero quedan como referencia.

Fuera del tutorial los rivales no cambian: un pájaro de nivel 0 sigue sin poder con un jefe.

El mismo día, los intermedios de las etapas 2 y 3 pasan de dos escenarios a **uno, con una sola oleada de un rival**
(antes, cualquier tipo de oleada): con × 0,5 se ganan el **99,5 %** (etapa 2) y el **100 %** (etapa 3) de las veces y, sin rebajar, el 78 y el 90 %. Los jefes no cambian.

### 99. Todas las columnas de nuevo, sin mejoras (2026-12-26)

Sin cambios de balance: se repite todo tras los ajustes hechos desde el paso 96. Los que afectan a un
pájaro **sin mejoras**: recarga de la activa 2 de 1,3 a 1,5 s y de la 3 de 2 a 2,5 s; proyectiles de las
activas 1 a 3 de 600 a 800; Lenguas de fuego y Marea ya no atraviesan; solo la recarga más larga enfría
a la otra; **Mariposas** en lugar de Ciclón y **Círculo de runas** en lugar de Parásito. 300 duelos por pareja.

| % victorias | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre | A 120 s |
|---|---|---|---|---|---|---|---|---|---|
| P1_1 | 44 | 49 | 55 | 57 | 45 | 50 | 52 | 47 | 0 |
| P1_2 | 46 | 42 | 62 | 53 | 50 | 54 | 35 | 57 | 0 |
| P2_2 | 47 | 45 | 60 | 39 | 39 | 64 | 56 | 51 | 1 |
| P2_3 | 48 | 39 | 69 | 38 | 45 | 56 | 55 | 51 | 0 |
| P2_4 | 60 | 45 | 65 | 35 | 31 | 41 | 57 | 67 | 0 |
| P2_3_4 | 38 | 40 | 61 | 57 | 50 | 60 | 47 | 47 | 5 |
| P2_2_4 | 35 | 40 | 52 | 52 | 34 | 59 | 47 | 80 | 12 |
| P2_5 | 84 | 48 | 79 | 21 | 9 | 44 | 69 | 47 | 0 |
| P2_3_5 | 56 | 42 | 75 | 36 | 36 | 45 | 54 | 58 | 31 |
| P2_2_5 | 63 | 35 | 69 | 32 | 31 | 51 | 49 | 69 | 20 |
| P2_6 | 93 | 7 | 72 | 37 | 30 | 16 | 60 | 87 | 1249 |

Balance (45–55); entre paréntesis, el último medido (pasos 85, 93, 95 y 96):

| Balance | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1_1 | −4 (−2) | 0 (−2) | +3 (+4) | +4 (−1) | −3 (−1) | 0 (−1) | +3 (+3) | −3 (0) |
| P1_2 | −3 | −5 | +6 | +1 | +1 | +1 (−1) | −6 | +5 |
| P2_2 | −1 | −3 | +5 | −5 | −4 | +5 (+4) | +3 | 0 |
| P2_3 | −1 (+1) | −4 (−2) | +6 (+2) | −6 (−4) | −1 (−1) | +1 (+1) | +4 (+3) | +1 (0) |
| P2_4 | +4 (+5) | −3 (−2) | +5 (+3) | −4 (−4) | −6 (−6) | −3 (−3) | +3 (+3) | +4 (+4) |
| P2_3_4 | −5 (−3) | −4 (−4) | +3 (+1) | +2 (+1) | +1 (+1) | +1 (+3) | +2 (+1) | 0 (0) |
| P2_2_4 | −6 | −3 | +1 | +2 | −6 | +5 (+1) | 0 | +7 |
| P2_5 | +6 (+6) | 0 (+5) | +6 (+4) | −5 (−7) | −7 (−5) | −2 (−3) | +3 (+1) | −1 (−1) |
| P2_3_5 | +3 (+4) | −4 (+4) | +7 (+5) | −6 (−7) | −4 (+2) | 0 (−3) | +1 (−4) | +3 (−1) |
| P2_2_5 | +5 (+4) | −7 (+5) | +6 (+4) | −3 (−7) | −5 (+1) | +1 (−3) | −1 (−4) | +4 (0) |
| P2_6 | +6 (+6) | −6 (−6) | +3 (+3) | −1 (−1) | −3 (−3) | −6 (−6) | +1 (+1) | +6 (+6) |
| **Suma** | +4 | **−39** | **+51** | −21 | **−37** | +3 | +13 | +26 |

(En P1_2, P2_2 y P2_2_4 el paso 95 solo dio el balance de la luz.)

- **Electricidad**: balance positivo en las once columnas (de +1 a +7); es el problema más claro.
- **Aire y tierra**: los más flojos. Con las activas 5 nuevas pierden lo que ganaban: aire con Mariposas,
  de 75 a 48 % (67 → 42 % y 67 → 35 % con automática); tierra con Círculo de runas, de 28 a 9 %
  (59 → 36 % y 57 → 31 %).
- **Agua**: sigue baja, sobre todo en las activas 3 y 5 (aunque en la 5 sube de 10 a 21 % y de 16 a 36 %).
- **Sangre**: Colmillo + Fauces gana a todos (72–98 %).
- **Activa 6**: igual de rota que en el paso 85. El 15 % de los duelos acaba por tiempo; el Tornado no
  gana más que por tiempo, contra la luz.
- **Parejas extremas**: aire contra sangre con el cono (4 % solo, 2 % con la activa 2); tierra contra aire
  con el cono (4 %); luz contra oscuridad con las activas 2 y 3 (80–94 %).

**De dónde viene** (volviendo a poner cada valor de antes, por separado; no se queda):

| % victorias | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| P1_2 ahora | 46 | 42 | 62 | 53 | 50 | 54 | 35 | 57 |
| P1_2 con recargas de 1,3 y 2 s | 46 | 42 | 63 | 57 | 48 | 53 | 35 | 55 |
| P1_2 con proyectiles a 600 | 46 | 42 | 53 | 57 | 55 | 54 | 35 | 58 |
| P2_2 ahora | 47 | 45 | 60 | 39 | 39 | 64 | 56 | 51 |
| P2_2 con recargas de 1,3 y 2 s | 43 | 48 | 61 | 41 | 42 | 62 | 49 | 54 |
| P2_2 con proyectiles a 600 | 51 | 48 | 56 | 36 | 37 | 61 | 61 | 49 |
| P2_3 ahora | 48 | 39 | 69 | 38 | 45 | 56 | 55 | 51 |
| P2_3 con recargas de 1,3 y 2 s | 46 | 41 | 63 | 49 | 46 | 48 | 57 | 49 |
| P2_3 con proyectiles a 600 | 56 | 40 | 60 | 29 | 47 | 60 | 54 | 53 |

La electricidad es la que más gana con los proyectiles rápidos (4–9 puntos) y, en la activa 3, también con
la recarga más larga (6). La recarga de 2,5 s le quita 11 puntos al agua en la activa 3; los proyectiles
rápidos le dan 9.

Mismo elemento, % del combo con la activa 2 / con la 3 (600 duelos por elemento):

| Escenario | Fuego | Aire | Elec. | Agua | Tierra | Luz | Oscur. | Sangre |
|---|---|---|---|---|---|---|---|---|
| Sin pasivas | 25 / 75 | 34 / 66 | 23 / 77 | 47 / 53 | 34 / 66 | 48 / 52 | 10 / 90 | 70 / 30 |
| Pasiva 1 | 25 / 75 | 36 / 64 | 24 / 76 | 48 / 52 | 36 / 64 | 47 / 53 | 13 / 87 | 70 / 30 |
| Aura | 19 / 81 | 32 / 68 | 17 / 83 | 48 / 52 | 47 / 53 | 52 / 48 | 8 / 92 | 70 / 30 |
| Aura + cono | 20 / 80 | 24 / 76 | 17 / 83 | 51 / 49 | 52 / 48 | 49 / 51 | 11 / 89 | 85 / 15 |
| Aura + área | 25 / 75 | 28 / 72 | 28 / 72 | 58 / 42 | 55 / 45 | 57 / 43 | 15 / 85 | 59 / 41 |

La activa 3 sigue siendo mejor que la 2 en fuego, aire, electricidad y oscuridad; en la sangre, al revés.
Con el aura y el área, 452 de los 600 espejos de la tierra acaban por tiempo.

### Paso 100: la campaña Beta (2026-12-27)

`BetaSimulation` (se lanza con el fichero `composeApp/build/sim/RUN_BETA`, con el número de combates por punto dentro; tarda 1 min).
Los **164 puntos** del recorrido, 6 combates en cada uno y en cada campaña, con la partida que se tendría al llegar
(`CampaignStart.at`), las tres mascotas de más nivel y **todo en automático**. En la Beta, el jugador simulado coge una carta al azar,
compra siempre lo más barato y cambia de mascota si a la suya le queda menos del 35 % de vida. Es la primera medida con todas las mejoras
aprendidas funcionando.

| Ajuste | Intermedios | Jefes |
|---|---|---|
| Campaña (no se toca) | 66 % | 87 % |
| Beta, 1.ª: oleadas +3 y el jefe +2, vida × 0,4, jefe × 0,6 | 77 % | 70 % (nivel 6: 50 %) |
| **Beta, 2.ª (la del juego)**: el jefe +1, vida × 0,42 y −0,03 por nivel, jefe × 0,5 | **80 %** | **84 %** |

Con precios de 10, 15, 20 y 25 (en una primera prueba) solo se compraba **1** mejora por combate: bajan a **4, 6, 8 y 10**.

Por nivel de la habilidad del jefe, victorias campaña / Beta, y en la Beta lo que se gana y se compra:

| Nivel | Intermedios | Oro | Compradas | Segundos | Jefes | Oro | Compradas | Segundos |
|---|---|---|---|---|---|---|---|---|
| 1 | 93 / 94 % | 33 | 3,7 | 104 | 77 / 90 % | 20 | 1,8 | 78 |
| 2 | 78 / 88 % | 48 | 5,6 | 123 | 92 / 90 % | 37 | 3,9 | 115 |
| 3 | 66 / 78 % | 57 | 6,1 | 136 | 90 / 85 % | 51 | 5,1 | 136 |
| 4 | 51 / 74 % | 64 | 7,2 | 138 | 89 / 81 % | 52 | 5,6 | 138 |
| 5 | 58 / 74 % | 60 | 7,4 | 123 | 79 / 79 % | 63 | 6,8 | 121 |
| 6 | 43 / 64 % | 73 | 7,8 | 140 | 94 / 71 % | 90 | 7,0 | 159 |

Aciertos por combate: 31 en la campaña y 40 en la Beta de media, así que cada uno da **0,8** de experiencia. Los dos últimos tramos
(desde el punto 120) son los más difíciles en las dos: 25–50 % en los intermedios.

### Paso 101: marca de oscuridad, pájaros oscuros y Ejército espectral (2026-12-27)

La confianza que quita la oscuridad ya no dura todo el combate, solo mientras el enemigo lleva la marca (5 s); a cambio, cada golpe
sobre un marcado suelta un pájaro oscuro (1 golpe). El Espectro pasa a Ejército espectral. % de victorias de la **oscuridad** contra cada
elemento, antes (paso 99) → ahora, 300 duelos por pareja, sin mejoras:

| Código | Fuego | Aire | Electricidad | Agua | Tierra | Luz | Sangre | Media |
|---|---|---|---|---|---|---|---|---|
| `P1_1` | 58 → 57 | 55 → 58 | 51 → 54 | 58 → 56 | 63 → 53 | 30 → 49 | 50 → 50 | 52 → 54 |
| `P1_2` | 41 → 39 | 48 → 55 | 30 → 25 | 40 → 29 | 38 → 37 | 15 → 32 | 35 → 34 | 35 → 36 |
| `P2_2` | 51 → 50 | 58 → 58 | 46 → 35 | 72 → 58 | 81 → 61 | 20 → 35 | 62 → 53 | 56 → 50 |
| `P2_3` | 57 → 64 | 60 → 56 | 47 → 34 | 76 → 65 | 69 → 52 | 14 → 35 | 63 → 52 | 55 → 51 |
| `P2_4` | 70 → 75 | 79 → 79 | 32 → 19 | 64 → 70 | 65 → 49 | 58 → 53 | 28 → 21 | 57 → 52 |
| `P2_2_4` | 63 → 60 | 66 → 74 | 39 → 20 | 55 → 48 | 66 → 33 | 16 → 27 | 27 → 14 | 47 → 39 |
| `P2_3_4` | 64 → 76 | 56 → 70 | 45 → 30 | 60 → 55 | 56 → 36 | 6 → 35 | 43 → 34 | 47 → 48 |
| `P2_5` | 25 → 44 | 86 → 83 | 30 → 37 | 93 → 88 | 97 → 95 | 73 → 70 | 75 → 71 | 69 → 70 |
| `P2_2_5` | 35 → 57 | 59 → 60 | 33 → 33 | 73 → 75 | 79 → 75 | 26 → 46 | 35 → 42 | 49 → 55 |
| `P2_3_5` | 49 → 62 | 63 → 63 | 32 → 40 | 73 → 73 | 81 → 80 | 28 → 57 | 49 → 60 | 54 → 62 |
| `P2_6` | 0 → 0 | 100 → 100 | 10 → 11 | 98 → 83 | 95 → 92 | 100 → 100 | 13 → 4 | 60 → 56 |

- La media se mueve entre **−8 y +8 puntos** y se queda entre 36 y 70 %: **no se ajusta ningún número**.
- **Mejora contra la luz** (hasta +29 puntos), que era su peor rival: el daño de los pájaros no depende de la confianza.
- **Empeora contra la tierra y la electricidad** con activas rápidas: ya no acumula la confianza perdida para todo el duelo.
- Lo más flojo es el combo de corto alcance y cono (`P2_2_4`, 39 %).
- Oscuridad contra oscuridad, la activa 2 sigue muy por debajo de la 3: gana del 11 al 16 % según el combo (antes, del 8 al 15 %).

Con un elemento escrito dentro del disparador (p. ej. `echo darkness > composeApp/build/sim/RUN_P2_3`) solo se repiten sus parejas
y las demás se dejan como estaban: once códigos en 1 min.

### Paso 102: el señuelo como defensa de la torre (2027-01-01)

`DecoyDefenseSimulation` (disparador `RUN_DECOY_DEFENSE`): el equipo de ocho puntos de la campaña (`CampaignStart`)
juega el modo normal 4 veces con un jugador automático. Coloca primero las mejores mascotas en los puntos de apoyo
más centrados y ahorra hasta tener 3; luego compra la mejora más barata. Se mide cuántas oleadas aguanta
empezando en el 1 y empezando donde le toca (`DecoyRules.startLevel`), media (mínimo). Escribe
`build/sim/decoy_defense.csv`.

Ajustes previos, probados por el camino:
- Con las recargas del duelo y poco oro, los equipos fuertes duraban **menos** (unas 6 oleadas): pocos golpes y
  sin ahorrar para colocar. Se les dieron recargas propias por columna (`DecoyDefenseRules.cooldownOf`) y
  más oro: 55 al empezar, 12 + nivel por oleada y mejoras de 10 a 25.
- Así, el equipo completo llegaba a unas **88 oleadas** (bola de nieve). Desde el nivel **12**, las capas crecen
  un **5 % más por nivel** (`GROWTH_FROM`, `GROWTH_PER_LEVEL`).

Nivel esperado del equipo (`expectedLevel`), con 10 de calentamiento:

| Punto | Mascotas | Puntuación | Desde el 1 | Con 3 + puntuación: empieza, oleadas | Con la puntuación: empieza, oleadas |
|---|---|---|---|---|---|
| 0 | 1 | 1 | 7,8 (7) | 1 · 7,0 (7) | 1 · 7,0 (7) |
| 1 | 2 | 5 | 14,0 (10) | 1 · 13,3 (11) | 1 · 13,3 (11) |
| 2 | 2 | 6 | 17,5 (12) | 1 · 16,8 (13) | 1 · 16,8 (13) |
| 4 | 3 | 11 | 22,3 (17) | 4 · 15,0 (13) | 1 · 17,8 (13) |
| 6 | 3 | 14 | 16,0 (11) | 7 · 7,3 (3) | 4 · 9,5 (5) |
| 9 | 4 | 15 | 21,0 (15) | 8 · 9,0 (2) | 5 · 17,3 (12) |
| 13 | 4 | 18 | 27,5 (13) | 11 · 14,0 (2) | 8 · 16,8 (4) |
| 55 | 5 | 30 | 52,3 (40) | 23 · 20,3 (15) | 20 · 31,0 (21) |

- **Elegido**: nivel esperado = **puntuación del equipo** (`teamScore`: media de las 3 mejores + cuántas son).
  La media aguanta entre 9,5 y 31 oleadas desde donde empieza, alrededor de las 10 del cofre o más.
- **Descartado**: 3 + puntuación: varios equipos medios se quedaban de media en 7–9 oleadas, con partidas de 2.
- El punto 6 (3 mascotas) es el más flojo; hay que volver a mirarlo al afinar los mapas y las habilidades.

## Pendiente

Lo más reciente (pasos 99 y 100) manda sobre los números de los puntos de abajo:

- **Campaña y Beta, desde el punto 120**: los intermedios se ganan poco en automático (25–50 %).
- **Electricidad**: bajarla (balance positivo en las once columnas, +51 en total).
- **Aire** (Mariposas) y **tierra** (Círculo de runas): subir sus activas 5, sobre todo con automática; el aire, además, en las activas 2, 3 y 4.
- **Agua**: subir las activas 3 y 5.
- **Sangre**: Colmillo + Fauces (80 %).
- **Activa 6**: rehacer el equilibrio entera (fuego 93 %, sangre 87 %; aire 7 %, luz 16 %).

Anteriores:

- **Luz (activa 3)**: la Lanza de luz rehecha (quieta 0,5 s al apuntar): 37 % sola, 41 % con la pasiva 1 y 57 % con el anillo.
- **Sangre**: dominante en todas las columnas que se miden solas (61–100 %) y aún más con la
  pasiva 1 (64–76 %). Con el Encanto carmesí (activa 3): 60 % sola y 65–72 % con pasiva.
- **Fuego**: casi en el equilibrio con la pasiva 1 + activa (44–48 %), aún bajo con una activa sola (37–39 %).
- **Tierra P1** (Piel de piedra, antes Caparazón, 86 %): la resistencia acumulada en choques mutuos la hace casi
  imbatible sola.
- **Láser de calor** (65 %, zonas de 5 s) algo alto en la activa 3.
- **Auras con la básica (P2 + 1)**: luz (67 %) y sangre (74 %) altas; agua (27 %) y fuego (33 %) muy bajos.
- **Oscuridad**: con el crecimiento por confianza perdida, alta en las activas 1 y 2 (64–72 %; 62–74 % con la pasiva 1); en la 3, con la zona de golpe × 1,1 de la Pesadilla, 55–60 %.
- **Sangre** (paso 71): con largo alcance + cono gana unos 25–28 puntos más que con solo largo alcance; con la curación baja se queda en 39 % con el aura + largo alcance y 50 % con el aura + básica.
- **Conos (activa 4)** (paso 74): en rango con el aura y el cono; con la de largo alcance, fuego 32 % y electricidad 32 % (muy cortos), tierra 67 % y agua 57 % (se pasan).
- **Electricidad con largo alcance + cono** (33 %): es el elemento que menos gana al añadir su cono como manual (contra rivales con solo largo alcance pasa del 50 al 88 %; los demás suben 43–59 puntos, ella 38). La Tormenta en abanico es de los conos más cortos (2,76 lados, frente a 3,75 de la Nevada y 3,9 de las Fauces) y solo se lanza con el rival a su alcance; con el cono como automática (70 %) brilla porque su velocidad de ataque le acorta la recarga y lo lanza más a menudo. Quitar el frenesí le resta unos 5 puntos (32 % → 37 % con él).
- **Espejos con aura + largo alcance**: tu pájaro gana el 57 % (debería ser ~50 %): queda por mirar si hay otra diferencia de bando.
- **Aire**: con el Vendaval rehecho, 57 % sola y 42–48 % con pasiva.
- Falta simular la pasiva 2 con la activa 2, las auras con mejoras y combinaciones con manual.
