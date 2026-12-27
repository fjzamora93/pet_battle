# Propuesta: el señuelo incremental

Propuesta para rehacer el minijuego del señuelo como un juego de **oleadas infinitas que se
complican solas**, en el que la partida acaba cuando pierdes todas tus **vidas** (no al primer
fallo). Es el diseño de partida: lo que hace el código está en
[reglas-de-cuidado.md](reglas-de-cuidado.md), sección «El señuelo».

Fecha: 2026-12-22 (**implementada**, salvo la goma, los hitos, el reto en la rutina diaria y la
mejor oleada en la ficha: ver [reglas-pendientes.md](reglas-pendientes.md), sección 6).

> **Cambios del 2026-12-24** (mandan las reglas; lo de abajo es el diseño de antes): ya no hay
> **virutas** ni tandas de cartas compradas (cada 5 oleadas se elige una carta entre todas), **resistir** es
> fallar la mitad de los golpes, el modo normal empieza según la mascota y tiene cofre a las 10
> oleadas, y el reto diario son 20 oleadas cada 20 h, con cambio de mascota y cofre con pluma.

## 0. Cómo quedó (decisiones al implementarla)

- **Vidas:** 20 fijas. **Huidas:** quitan las capas que quedan (el gran señuelo, como mucho 10).
- **Resiste** = 0 capas (se lee mejor). Para que ningún elemento valga para todo, el **hierro
  resiste también la tierra** (si no, la tierra no la resistía nadie).
- **Cambio de habilidad** en la pausa (gratis, también la pasiva) y en plena oleada (solo activas,
  con la recarga entera).
- **Cartas propias del señuelo** (no las del árbol): Perforar, Afilado, Fragmentación, Reloj de
  arena, Corazón de madera, Doble filo, Imán de virutas y Plumas veloces.
- **Oleadas generadas** desde la primera (2026-12-23; antes, fijas hasta la 16): los tipos salen
  antes cuanto más nivel tiene la mascota, y **hasta la 11 solo salen los que puede romper** con sus
  activas; luego, cada vez más de los que no. El gran señuelo ya sale en la **10** (con 10 capas).
  La pausa **espera al jugador**.
- **Ánimo por tiempo jugado** (+10 cada 10 s de oleada), no por derribado.
- Hechos los 12 tipos con su hoja salvo la goma: madera, hierro, acero, hielo, fuego, piedra, sombra,
  papel, plomo, nido, espejo y gran señuelo.

---

## 1. La idea en una frase

Tu pájaro rebota por la arena lanzando sus habilidades a señuelos que llegan por **capas**, como
globos que hay que pinchar capa a capa. Cada oleada dura un poco más y trae señuelos más duros. Los
que siguen en pie al acabarse el tiempo **huyen y te quitan vidas**. Para no perder, hay que
**cambiar de habilidad** según lo que entra, porque cada señuelo es débil a unos elementos y
resiste a otros.

## 2. El bucle de una partida

1. **Antes de empezar** eliges la pasiva y las dos activas de entre las que **ha aprendido** tu
   mascota (no solo las equipadas).
2. **Oleada.** Entran los señuelos, corre el reloj y tu pájaro rebota y dispara como en el duelo
   (la automática sola, la manual tocando la arena; con el ataque automático, se toca para moverse).
3. **Fin de la oleada:**
   - Si derribas todos antes de tiempo, hay una **pausa corta**: cobras las virutas (sección 6),
     ves el aviso de lo que viene y puedes **cambiar habilidades**.
   - Si se acaba el tiempo, los que quedan huyen y cada uno te quita **tantas vidas como capas le
     quedaban**: un acero intacto (3 capas) te quita 3 y una madera, 1.
4. **Fin de la partida:** con 0 vidas. Empiezas con **20**. Algunas oleadas devuelven 1 vida
   (sección 7).

### El reloj crece con la dificultad

| Oleadas | Tiempo por oleada | Qué entra |
|---|---|---|
| 1–5 | 10 s + 1 s por oleada | Solo madera, hierro y acero, pocos |
| 6–10 | 15 s + 0,5 s por oleada | Aparecen hielo y fuego, mezclados |
| 11–20 | 18 s + 0,5 s por oleada | Mezclas de 3 tipos y el primer modificador (sección 5) |
| 21+ | 23 s (tope 30 s) | Todo, más rápidos, y un **gran señuelo** cada 10 oleadas |

El reloj sube **más despacio** que el número de capas que entran, así que cada oleada pide un
poco más que la anterior. La progresión, en `DecoyRules.wave`, pasa a ser una **lista de oleadas
fijas** hasta la 20 (para enseñar cada tipo de uno en uno) y luego **generada** con un
presupuesto de capas que crece.

### Cambiar de habilidad dentro de la partida (regla 1)

- En la pausa entre oleadas, **gratis**: un selector con las habilidades aprendidas.
- **Durante** la oleada también se puede, desde la barra de controles. La habilidad nueva entra
  **en enfriamiento completo**, así que cambiar a lo loco no sale gratis.
- La pasiva solo se cambia en la pausa.

## 3. Capas, debilidades y resistencias (regla 2)

Cada golpe quita **1 capa** (como ahora), salvo que el señuelo sea débil o resistente al elemento
del golpe:

- **Débil:** quita **2 capas** de una vez y sale un destello naranja con «¡Eficaz!».
- **Resistente:** **no quita capa**: el golpe rebota con un «tink» gris. Así se ve enseguida que
  hay que cambiar.
- **Inmune y lo aprovecha** (casos marcados abajo): además de no hacerle nada, le da algo, como
  curarle una capa o acelerarlo.

| Señuelo | Capas | Débil a | Resiste | Peculiaridad |
|---|---|---|---|---|
| **Madera** | 1 | Fuego, Tierra | Agua | Es el más rápido de los de material |
| **Hierro oxidado** | 2 | Agua (se oxida), Electricidad | Aire | — |
| **Acero** | 3 | Electricidad | Fuego, Sangre, Oscuridad | Al perder una capa pasa a hierro y luego a madera (como ahora) |
| **Hielo** ✅ hoja | 2 | Fuego, Luz | Agua (**se cura 1 capa**), Aire | Al romperse deja una **placa de hielo** 3 s que frena a tu pájaro si la cruza |
| **Fuego** ✅ hoja | 2 | Agua, Tierra | Fuego (**se cura 1 capa**), Aire (**se acelera**) | Deja una **estela de brasas**: si tu pájaro la cruza, se le enfrían las habilidades un 20 % durante 2 s |

Con 8 elementos y estos 5 señuelos, **ningún elemento vale para todo**:

- El fuego arrasa la madera y el hielo, pero no le hace nada al acero y cura al de fuego.
- El agua va bien contra el hierro y el fuego, pero cura al hielo.
- La electricidad es lo único bueno contra el acero.

Por eso compensa aprender habilidades de los dos elementos de la mascota y cambiar entre ellas.

## 4. Más señuelos, para más adelante

Una vez montados los cinco primeros, estos dan variedad sin pedir reglas nuevas en el duelo:

| Señuelo | Idea | Contra él |
|---|---|---|
| **Piedra** | Lento, 4 capas, inmune al empuje | Tierra (débil), Agua |
| **Sombra** | Se vuelve **invisible** 2 s de cada 4; invisible no se le puede dar | La luz lo revela (y es débil) |
| **Papel / cometa** | 1 capa, muy rápido y en zigzag | Aire (débil), cualquier cosa que lo alcance |
| **Goma** | Devuelve los proyectiles (rebotan hacia tu pájaro y lo frenan un momento) | Los conos y las áreas, que no rebotan |
| **Espejo** | Refleja la luz; el resto lo rompe | Todo menos la luz |
| **Nido** | Al romperse suelta 3 señuelos pequeños de madera | Áreas |
| **Plomo** | Los proyectiles pequeños (activas 1 y 2) no le hacen nada | Activas 3 a 5 |
| **Gran señuelo** (cada 10 oleadas) | 20 capas, lento y grande. Al perder cada 5 capas suelta 2 señuelos del tipo de la oleada | Lo que haya en la oleada |

Cada uno sale **solo** en una oleada fija la primera vez (para enseñarlo, con su aviso) y después
entra en la mezcla.

## 5. Modificadores de oleada (para que no sea monótono)

Desde la oleada 11, una de cada tres oleadas lleva un **modificador**, avisado en la pausa:

- **Viento:** todo deriva hacia un lado, también tus proyectiles.
- **Niebla:** solo se ven los señuelos cerca de tu pájaro.
- **Noche:** los de sombra salen el doble.
- **Estampida:** el doble de señuelos con la mitad de capas.
- **Oleada elemental:** todos los señuelos son del mismo tipo, así que hay que llevar el elemento
  correcto.
- **Contrarreloj:** la mitad de tiempo, pero derribarlos todos devuelve 2 vidas.

## 6. Mejoras de la partida (roguelite)

Para que cada partida sea distinta:

- Cada capa que quitas da **virutas** (solo valen dentro de la partida).
- Cada **5 oleadas**, en la pausa, eliges **1 de 2 cartas** al azar que duran hasta el final de
  la partida. Ejemplos:
  - **Perforar:** cada proyectil atraviesa 1 señuelo más.
  - **Afilado:** los golpes eficaces quitan 3 capas en vez de 2.
  - **Fragmentación:** al derribar un señuelo, su metralla quita 1 capa a los que estén cerca.
  - **Reloj de arena:** +3 s en cada oleada.
  - **Corazón de madera:** +3 vidas.
  - **Doble filo:** +50 % de velocidad de ataque, pero las huidas quitan 1 vida más.
  - **Imán de virutas.**
- Con las virutas se **compran** cartas extra o se **recuperan vidas** en la pausa.

Las cartas pueden aprovechar las mejoras que ya existen en el árbol (Rebote, Bifurcación,
Réplica…) en versión temporal.

## 7. Premios y metas

- **Ánimo:** como ahora, por señuelo derribado (con tope).
- **Récord por mascota** (la oleada más alta), con la mejor partida en la ficha.
- **Hitos:** llegar a la oleada 10, 20 y 30 por primera vez da un cofre de la rutina diaria
  (oro, barras de energía…). Una sola vez por mascota, para que no sea una forma de sacar oro.
- **Vidas de vuelta:** las oleadas 10, 20, 30… devuelven 1 vida al superarlas.
- **Reto diario:** la misma serie de oleadas y modificadores para todos ese día (semilla fija),
  como tarea de la rutina diaria.

## 8. Cómo encaja con lo que ya hay

- **Motor:** se sigue jugando en el duelo (`DuelGame` con `DecoyRun`). Lo nuevo:
  - el tipo de cada señuelo (material o elemento) con su tabla de débil / resiste;
  - las capas que quedan en vez de la vida;
  - las vidas del jugador y el cambio de habilidad en caliente;
  - las placas de hielo y las brasas, como zonas parecidas a las de fuego del Láser de calor.
- **Sprites:** todos salen de la hoja de referencia repintada en `tools/decoy_sprites/generate_decoy.py`.
  - Hechas: `decoy_ice.png` (hielo azul translúcido con facetas, grietas blancas y escarcha en el
    borde) y `decoy_fire.png` (roca volcánica con grietas de lava y ojos de brasa).
  - Faltan su placa de hielo y su estela de brasas, que serían partículas.
  - El brillo de la lava podría **latir** al dibujarlo, sin hoja nueva.
- **Fases para hacerlo:**
  1. Capas, tipos y tabla de debilidades con los 5 señuelos, vidas y huidas que quitan vidas.
     Reloj creciente.
  2. Selección de habilidades al entrar (de las aprendidas) y cambio en la pausa y en caliente.
  3. Hielo y fuego con sus peculiaridades (placa y brasas).
  4. Cartas y virutas.
  5. Modificadores, gran señuelo y más tipos.
  6. Récords, hitos y reto diario.

## 9. Por decidir

- ¿Vidas al empezar: 20 o según el nivel de la mascota?
- ¿Las huidas quitan las capas que quedan (lo propuesto) o siempre 1?
- ¿«Resiste» es 0 capas o una probabilidad de quitarla (p. ej. 25 %)? Con 0 se lee mejor; con
  probabilidad, se frustra menos.
- ¿Cambiar de habilidad en mitad de la oleada, o solo en la pausa?
- ¿Las cartas usan las mejoras del árbol o son propias del señuelo?
