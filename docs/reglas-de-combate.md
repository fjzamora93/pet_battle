# Reglas del sistema de combate

Este documento recoge las reglas del **combate** **tal y como están implementadas** en el
código. Cada vez que cambie una regla o un valor de balance, hay que actualizarlo aquí (ver
CLAUDE.md). Las reglas de cuidado de la mascota (necesidades, cría, rareza, tienda, ciclo del
día) están en [reglas-de-cuidado.md](reglas-de-cuidado.md). Lo que comparten los dos
sistemas (cómo los cuidados afectan a los stats de combate y cómo el combate desgasta las
necesidades) está en ambos documentos.

Última actualización: 2026-12-01.

Fuentes en el código:
- Combate 1 contra 1 (duelo): `features/combat/domain/DuelBalance.kt`,
  `features/combat/domain/DuelSetup.kt`, `features/combat/presentation/game/DuelGame.kt`.
- Combate (modo defensa): `features/defense/domain/DefenseRules.kt` (`DefenseBalance`),
  `features/defense/domain/entities/EnemyEntity.kt`, `features/defense/domain/CombatRules.kt`,
  `features/defense/presentation/game/DefenseGame.kt`.
- Habilidades y niveles: `shared_features/pet_skills/domain/PetSkillsCatalog.kt`,
  `shared_features/pet_skills/domain/PetProgression.kt`.
- Stats de combate: `shared_features/pet_combat/domain/PetCombatStatsRules.kt`
  (`PetCombatBalance`), `PetCombatStats.kt`.
- Recompensas: `shared_features/pet_status/domain/GameRules.kt`.

---

## 0. Combate 1 contra 1 (duelo)

El botón de las espadas del bioma (**"Combatir"**, donde antes se entraba al modo defensa) abre
ahora un **duelo**: la mascota seleccionada contra un pájaro rival. De momento el modo defensa
(secciones 1 y 2) sigue en el código, pero ya no hay botón que lleve a él. Los **polluelos** no
combaten: con uno seleccionado, el botón solo avisa de que aún no sabe luchar.
Al salir del duelo se vuelve al bioma. En el reloj no hay combate.

**Los luchadores** (se fijan al empezar; lo que cambie después en la partida no les afecta):

| | Tu mascota | El rival |
|---|---|---|
| Especie | La suya | Una al azar de las **adultas** (todas tienen hoja de frames); puede repetir la tuya |
| Nivel | El suyo | **El mismo** que tu mascota |
| Habilidades | Sus **dos huecos**: la automática equipada (columnas 0 a 3; sin ella, la básica de su elemento) y la manual (columnas 4 y 5), si tiene | Una automática al azar de las columnas 0 a 3 y una manual al azar de la 4 y la 5, **de una misma fila** de la cuadrícula (de cualquier elemento) |
| Stats de combate | Los de **ahora**, con lo que le resten sus necesidades (sección 3) | Al **máximo**: todas sus necesidades a 100 (social incluida) |
| Vida inicial | Su **satisfacción global** (0..100) | **100** |

**Modos de combate:** al entrar se elige el modo en un modal que se pinta encima del fondo de la
arena (`DuelModeDialog`, `DuelMode`); su **X** de arriba (o atrás) sale al bioma sin luchar.

| Modo | Tu mascota | Habilidades | Rival |
|---|---|---|---|
| **Combate normal** | Sus stats de ahora | Sus dos huecos | Al azar |
| **Entrenamiento básico** | Vida 100 y stats al máximo | Solo las automáticas (columnas 0 a 3): **nadie** tiene habilidad al tocar | Eliges su automática |
| **Entrenamiento completo** | Vida 100 y stats al máximo | Sus dos huecos | Eliges sus dos habilidades |

"Stats al máximo" es como si tuviera todas sus necesidades a 100 (los de su nivel), igual que el
rival; la partida guardada no cambia (`DuelSetup.player`, parámetro `testMode`). Al elegir las
habilidades del rival (`RivalSkillsDialog`, `DuelSetup.opponent` con `skills`) vale cualquier
elemento: una de las columnas 0 a 3 como automática y, si el modo lo permite, una de la 4 o la 5
como manual; sale una elección al azar. A la derecha de la cuadrícula están la X (regresa a
elegir el modo), lo elegido, "Al azar" (sortea otra) y un **play grande** para empezar. En los **dos entrenamientos**, el **rival** se dibuja con el
**modelo de referencia** (`BirdSheet.sheet`, en la arena y en la barra lateral); tu mascota
sigue con el de su especie. El oro y la XP se ganan igual en los tres modos.

**Efectos que duran el resto del combate** (confianza perdida, ralentización permanente del
agua, velocidad ganada, resistencia…): duran solo **hasta que acaba ese duelo**. Al salir, la mascota está
como entró; no se guarda nada de eso en la partida.

**Desarrollo:**
- La arena es la pantalla entera, con el fondo del bioma de tu mascota. Mide **900** unidades de
  alto y su ancho sigue la proporción de la pantalla.
- Los dos pájaros **vuelan siempre** en línea recta y **rebotan** en los bordes. En cada rebote
  su velocidad se multiplica por un valor al azar entre **0,75 y 1,3** (sube o baja), siempre
  entre **170 y 400** unidades/s, y la dirección se desvía hasta **±0,3 rad** (sin quedarse casi
  horizontal o vertical). Salen hacia el centro en una diagonal al azar.
- **Dos huecos de habilidad:**
  - La **automática** (columnas 0 a 3) se lanza sola cada vez que se recarga, hacia **donde
    está el otro en ese momento**. Las de las columnas 0 a 2 son disparos en línea recta a
    **600** unidades/s: como el otro sigue volando, se pueden esquivar. El proyectil golpea si
    pasa a menos de **50** unidades del centro del rival; si sale de la pantalla, se pierde.
  - La **manual** (columnas 4 y 5) la lanza el jugador **tocando la pantalla**, hacia el punto
    tocado (en cuanto baja el dedo). Tiene su recarga (5 s la columna 4 y 10 s la 5,
    con la velocidad de ataque al máximo); abajo, en el centro, se ve su icono con un aro que se llena y,
    cuando está lista, *"¡Toca para lanzar …!"*. Paralizado no se puede lanzar. Al empezar está
    lista a los **1 s**.
  - El **rival** lanza su manual solo, hacia tu pájaro, en cuanto la tiene lista más un retraso
    al azar de hasta **1 s**.
- **Recargas:** cada columna tiene la suya con la velocidad de ataque al máximo (**2 s** la
  básica, **1 s** la 1, **1,5 s** la 2, **5 s** la 3 y la 4, **10 s** la 5), dividida por la
  velocidad de ataque actual / la máxima: más lento, más recarga. Detalle por habilidad en
  [habilidades.md](habilidades.md). El primer ataque automático, a los **1–1,6 s**. Sin
  velocidad de ataque (agotado) no atacaría (hoy no ocurre: la velocidad nunca baja de 0).
- **Puntería:** la confianza desvía el disparo al azar hasta **±0,35 rad × (1 − confianza/100)**:
  con 100 de confianza apunta perfecto.
- **Daño de un golpe:** **5 × daño / daño máximo**, menos la **resistencia** de quien lo recibe.
  Como los dos tienen el mismo nivel, lo único que cuenta es cuánto le restan las necesidades (el
  rival, nada) y la resistencia ganada en el duelo.
- **Efecto de la habilidad** (el de su elemento, como en defensa): **tierra**, el daño de una
  vez, y +5 % de **resistencia** durante el resto del combate a quien golpea (hasta 80 %: un nuevo stat de
  combate que empieza en 0 y reduce todo el daño que recibe); **agua**, el daño, −25 % de velocidad de vuelo 2 s y −2,5 % durante el resto del combate (se acumula);
  **aire**, el daño, un empujón de **90** unidades (30 × 3) en la dirección del proyectil y +5 %
  de velocidad de **vuelo** para quien golpea (tope +80 %); **electricidad**, el daño, parálisis
  de 0,2 s y +5 % de velocidad de **ataque** para quien golpea (tope +80 %); **fuego**, sin
  daño instantáneo:
  **1,2 × el daño** repartido en 3 s, y las quemaduras **se suman**; **sangre**, el daño y
  **robo de vida**: la mitad del daño pasa del enemigo a quien golpea a lo largo de 5 s (no se
  acumula: cada golpe lo reinicia con el daño del último); **oscuridad**, el daño,
  −5 de confianza, sin límite, y un **silencio** de 1 s (suma 1 s a la recarga en curso de todas
  sus habilidades; un halo encendido se apaga ese segundo); **luz**, el daño, y sus proyectiles pueden romper los ataques
  enemigos con los que chocan, con una probabilidad que empieza en 10 % y sube con cada acierto o
  rotura de luz (nunca se rompen ellos). Detalle en [habilidades.md](habilidades.md).
- **Qué hace cada habilidad** (halos de la columna 3, golpe en área de la columna 4, especiales,
  sangre, oscuridad y luz), con su daño, recarga, tamaño y efecto: en
  [habilidades.md](habilidades.md), sección "Qué hace cada habilidad en el duelo".
- **Final:** el primero que se queda **sin vida pierde**. Si caen los dos a la vez, gana el
  que menos por debajo de cero ha quedado (con empate, tu mascota). Se anuncia el ganador y se
  vuelve al bioma solo a los **4 s** (o antes, con "Salir"). Una mascota con satisfacción 0
  pierde nada más empezar.
- **Se puede salir en cualquier momento** (botón de cerrar o atrás).
- **Recompensa:** cada duelo da **oro**: **10** si gana tu mascota y **5** si pierde, también en
  los entrenamientos (`GameRules.duelGold`). Se suma al acabar y sale en el cartel del final.
  Cada golpe que da tu mascota le da además **1 XP** (sección 5). Aparte del oro y la XP, el
  duelo no cambia la partida: no desgasta necesidades.
- **Pantalla:** la arena ocupa casi todo; a la derecha, fuera de ella, una **barra lateral**
  estrecha (180 dp; las fichas ocupan todo su ancho) con la ficha del rival (arriba) y la tuya (abajo). Cada ficha, de arriba abajo: nombre
  y nivel; **vida** (barra grande y "actual / 100", que baja con cada golpe); **stats** del
  momento con su icono (ataque = daño por golpe, velocidad de ataque = ataques por segundo, con lo ganado con la electricidad,
  confianza, resistencia y velocidad de vuelo ganada con el aire, estas dos siempre visibles aunque estén a 0); y sus dos
  **habilidades**. En la arena, cada pájaro lleva su **barra de vida** justo debajo
  (verde la tuya, roja la del rival) y **tu pájaro** lleva encima la **flecha amarilla** de la
  mascota seleccionada, como en el bioma.

Con los mismos stats (medido con el golpe de 12; con el de 8 dura más) un duelo dura de media **~35 s** y cada uno gana la mitad de las veces;
con tu mascota algo desmejorada (vida 70, daño y confianza al 70–75 %) pierde casi siempre.

## 1. Desarrollo de una partida (modo defensa)

1. **Preparación.** Combaten las mascotas **adultas** de **cualquier bioma** (los polluelos
   no). Esperan en la **reserva**: un panel lateral de ancho fijo con una tarjeta por
   **especie** que aún tiene mascotas sin colocar (y cuántas). Las que están en el mapa **no
   aparecen** en la reserva. Al tocar una especie se abre, por encima del mapa, un cajón con sus
   mascotas de la reserva **ordenadas por rareza** (y luego por nivel), cada una con su escudo de
   rareza, nivel, stats de combate y descanso. Al elegir una, la mascota pasa a ser el
   **cursor** (con su alcance y su huella en verde si se puede soltar ahí, en rojo si no) y el
   siguiente toque en hierba la coloca. Tocar un pájaro colocado lo recoge: el siguiente toque
   en hierba lo mueve, y el botón **"Descansar"** lo devuelve a la reserva. No aparecen enemigos.
2. **Jugar.** El botón de jugar (esquina inferior derecha) se activa con al menos un pájaro
   colocado y empieza el combate. **Colocar, mover y retirar se puede en cualquier momento**,
   también en combate. En combate, ese mismo botón **acelera la partida**: x1 → x2 → x3 → x4 y
   vuelta a x1 (todo va más rápido: enemigos, disparos, cansancio y descanso).
3. **Combate.** Aparece un enemigo cada **2,2 s**, alternando entre los caminos del mapa (este
   mapa solo tiene uno).
   Cada enemigo que llega a la salida quita **1 vida** de **10**. Con 0 vidas se pierde.
   No hay victoria: la partida dura lo que se aguante.
4. **Reintentar** vuelve a la preparación con los pájaros donde estaban.

El mapa es siempre el mismo, sea cual sea el bioma: el **bosque del río** (`map_defense_1`),
de 1536 × 1536 px de mapa. Tiene **un solo camino** de unos **6165 px** que entra por la
izquierda, sube a rodear el anillo de arriba, vuelve, cruza el puente, rodea el anillo de abajo
a la izquierda y sale por la derecha. En pantalla, el mapa **llena** el espacio que deja la reserva (sin
bandas): lo que no cabe se ve **arrastrando** el mapa (o con la rueda del ratón). Las mascotas
se colocan en hierba, arbustos o árboles;
no en el camino, el río ni las rocas. Cómo se generan la ruta y las zonas colocables a partir
de la imagen: ver [mapas-de-defensa.md](mapas-de-defensa.md).

## 2. Enemigos

La dificultad depende solo del **tiempo de combate**:

| Qué | Regla |
|---|---|
| Nivel | Empiezan en nivel 1 y suben **+1 cada 20 s** (solo afecta a los que nacen desde ese momento). |
| Vida | **1,2 × nivel** (nivel 1 = 1,2; nivel 5 = 6). |
| Velocidad | Base 36 px/s, **+20% cada 10 s** (lineal), para todos los del mapa a la vez. |
| Tipo | **Gusanos** hasta el nivel 7. Desde el **nivel 8** (a los 140 s) dejan de salir gusanos y solo salen **mariposas**. |

Gusanos y mariposas siguen las mismas reglas de vida, velocidad y recompensa; la mariposa
solo cambia de aspecto: vuela sobre el camino y, al morir, cae y se posa en la hierba.

Los enemigos no atacan a las mascotas: solo avanzan hacia la salida.

## 3. Stats de combate

Cada mascota tiene cuatro **stats de combate**. No se guardan: se calculan en cada momento.
Daño, velocidad y confianza tienen un **total** (el máximo, según el nivel) y un valor
**actual**, que es el total menos lo que restan **tres necesidades** según lo que les falte
(todas al 100% = rinde el total). El **rango** es fijo por especie.

| Stat de combate | Total | Necesidades que lo suben o bajan | Por cada punto que le falta a una de ellas |
|---|---|---|---|
| **Daño** (por golpe) | Nivel 0 → 1; nivel N → **1,2 × N** | Hambre (saciedad), plumaje, pico y garras | **−0,33 %** del daño total (−0,004 × N de daño; nivel 0: −0,0033) |
| **Velocidad** (ataques/s) | **1 / 0,7 s ≈ 1,43** (no depende del nivel) | Descanso (energía), digestión, clima | Descanso: **−0,5 %** (−0,0071 ataques/s). Digestión y clima: **−0,33 %** (−0,0048 ataques/s). Sin corte: con descanso a 0, la **mitad** |
| **Confianza** (% de acierto) | **100** | Diversión, social, higiene | **−0,33 puntos** de acierto |
| **Rango** (alcance, px de mapa) | Fijo por especie, según su tamaño | — (no depende de las necesidades) | — |

**Cómo se calcula (daño y confianza):** actual = total × (necesidad 1 + necesidad 2 +
necesidad 3) / 300. Las tres pesan lo mismo (un tercio cada una) y el efecto es **lineal**:
cada punto que falta quita **1/3 de punto porcentual** del total, sea cual sea la necesidad
y su nivel.

**Cómo se calcula (velocidad):** actual = total × (1 − 0,5 × lo que falta de descanso −
⅓ × lo que falta de digestión − ⅓ × lo que falta de clima), con lo que falta como fracción
(0 = llena, 1 = a cero) y sin bajar de 0. El descanso pesa más: cada punto que falta quita
**0,5 %**; digestión y clima, **0,33 %**. Con descanso a 0 (y lo demás lleno) ataca a la
**mitad**; no hay corte.
- Hambre a 70 (faltan 30) y lo demás lleno → daño al **90 %**. Con nivel 5 (total 6):
  6 × 270 / 300 = **5,4**.
- Las tres necesidades del daño (o de la confianza) a 50 → al **50 %**. Las tres de la
  velocidad a 50 → al **41,7 %** (1 − 0,25 − 0,167 − 0,167).
- Una necesidad entera a 0 (faltan 100) → el stat pierde **un tercio** (el descanso,
  **la mitad** de la velocidad).
- Descanso a 50 y digestión a 20 → velocidad al 1 − 0,25 − 0,267 = **48,3 %**.
- Social solo vale 0, 50 o 100: estar sola quita **33,3 puntos** de confianza y convivir
  solo con otras especies, **16,7**.

### Rango por especie (las grandes llegan más lejos)
| Especie | Tamaño aprox. | Rango |
|---|---|---|
| Cuervo | 45 cm | 380 |
| Urraca | 45 cm | 370 |
| Cernícalo | 34 cm | 350 |
| Arrendajo | 34 cm | 340 |
| Paloma blanca | 30 cm | 330 |
| Abejaruco | 28 cm | 310 |

- Con el daño total, una mascota de nivel N mata de un golpe a enemigos de nivel ≤ N.
- La confianza **es** la probabilidad de acertar cada disparo.
- Las mascotas disparan solas al enemigo **más adelantado** dentro de **su rango**.

En el juego, el panel de la mascota tiene una pestaña **Combate** con daño, velocidad y
confianza como "actual / total", y el rango (con una barra que lo compara con el de más
alcance). Su botón **i** explica cómo se calcula cada stat.

### Elemento y tipo de cada especie
| Especie | Elemento | Tipo |
|---|---|---|
| Cernícalo | Fuego | Elemental |
| Arrendajo | Agua | Elemental |
| Cuervo | Oscuridad | Oscuridad |
| Urraca | Tierra | Elemental |
| Abejaruco | Aire | Elemental |
| Paloma blanca | Luz | Luz |

El polluelo no combate (al crecer toma el elemento de su especie adulta). Los elementos
**oscuridad** y **luz** son distintos de los **tipos** del mismo nombre (que siguen sin
habilidades propias). En partidas antiguas, al cargar, las adultas toman el elemento actual de
su especie y se les desequipa la habilidad si ya no es de su elemento.

### Habilidades por elemento (ataque básico, desde el nivel 0)
| Elemento | Habilidad | Efecto |
|---|---|---|
| Fuego | Llamarada | Quema: 120% del daño repartido en 3 s (las quemaduras se acumulan). |
| Agua | Marea | Golpe normal y ralentiza un 25 % durante 2 s (no se acumula: gana el más fuerte). En el duelo, además, −2,5 % de vuelo durante el resto del combate. |
| Aire | Ráfaga | Golpe normal y empuja 30 px hacia atrás por su camino. En el duelo, además, cada golpe de aire da velocidad de vuelo a quien lo da (ver [habilidades.md](habilidades.md)). |
| Electricidad | Rayo | Golpe normal (en defensa). En el duelo paraliza 0,2 s y cada golpe da velocidad de ataque a quien lo da (ver [habilidades.md](habilidades.md)). |
| Tierra | Roca | Golpe normal, sin efectos. En el duelo, cada golpe de tierra da resistencia a quien lo da (ver [habilidades.md](habilidades.md)). |
| Sangre | Sangría | Golpe normal y **robo de vida**: la mitad del daño pasa del enemigo a quien golpea a lo largo de 5 s (no se acumula: cada golpe lo reinicia). No la lleva de serie ninguna especie. En defensa, golpe normal. |
| Oscuridad | Sombra | Golpe normal y le quita **5 puntos de confianza** durante el resto del combate (se acumula). En el duelo, además, lo **silencia 1 s** (ver [habilidades.md](habilidades.md)). En defensa, golpe normal. |
| Luz | Resplandor | Golpe normal. En el duelo sus proyectiles rompen ataques enemigos (ver [habilidades.md](habilidades.md)). |

Las tablas de habilidades por tipo y por especie+tipo existen pero están vacías.

### Habilidades equipables
Cada mascota tiene **2 huecos** para las 47 habilidades de combate de la cuadrícula (8
elementos × 6 columnas, con la columna 1 de la electricidad vacía: la básica y los 5 alcances; catálogo y diseño en
[habilidades.md](habilidades.md)), que se equipan desde el botón de las dos espadas del modo
cuidado (doble toque o el botón Equipar):
- **Hueco 1, automático:** una de las columnas **0 a 3**. En el duelo se lanza sola. Vacío, se
  lanza la básica de su elemento.
- **Hueco 2, al tocar:** una de las columnas **4 y 5**. En el duelo se lanza tocando la pantalla
  (sección 0). Vacío, no hay nada que lanzar.
- Cada habilidad va al hueco de su columna y **sustituye** a la que hubiera en él.
- Solo se equipan las de **su mismo elemento**; las demás se ven deshabilitadas. **De momento
  esta restricción está desactivada**: cualquier mascota equipa cualquier habilidad
  (`PetSkillsCatalog.ELEMENT_RESTRICTION_DISABLED`).
- Las equipadas se guardan en la partida (en orden de hueco). Las partidas antiguas con más de
  una por hueco se quedan con la primera de cada uno.
- **En defensa** ataca con las dos por turnos (sin ninguna, con la básica).
- **Provisional:** la lógica propia de cada habilidad está pendiente, salvo la de las
  **especiales** (columna 5) y las de **sangre, oscuridad y luz** en el **duelo**. En el duelo, las
  demás de la columna 3 son un halo y las de la 4 un golpe en área, con el efecto básico de su
  elemento (sección 0). En defensa todas se comportan como un disparo con su partícula y el
  efecto básico de su elemento.

## 4. Cuidados y combate (compartido con reglas-de-cuidado.md)

**Cómo afectan los cuidados al combate:**
- Cada stat (salvo el rango) rinde su total por la media de sus tres necesidades (tabla de
  la sección 3): **daño** ← hambre, plumaje, pico y garras; **velocidad** ← descanso,
  digestión, clima; **confianza** ← diversión, social, higiene.
- **Cada punto que falta** en cualquiera de esas necesidades quita **1/3 de punto
  porcentual** del total del stat (lineal: 30 puntos de hambre que faltan = −10 % de daño).
  Excepción: cada punto de **descanso** quita **0,5 %** de velocidad.
- **Sin energía no se agota**: sigue atacando, a la mitad de velocidad (si digestión y clima
  están llenos).
- Una mascota **sola en su bioma** tiene social 0 y su confianza no pasa de ~67 aunque esté
  perfecta; con otra de su especie en el bioma, social vale 100 (con solo otras especies, 50).
- El **clima** vale siempre 100 (pendiente de reglas).

**Cómo afecta el combate a los cuidados:** el **duelo** no las toca. En defensa, **cada disparo** gasta **1 de descanso**, resta
**0,5** de higiene y de plumaje, y afila **+0,5** el pico y las garras. Una mascota retirada a la
**reserva** en plena partida **descansa**: recupera **5 de descanso por segundo** de partida,
pero **solo hasta el descanso con el que entró al combate** (la primera vez que se colocó en esa
partida; si entró con 80, ese es su máximo). Reintentar empieza una partida nueva: el tope pasa
a ser el descanso que tenga en ese momento.

Cómo sube y baja cada necesidad fuera del combate está en
[reglas-de-cuidado.md](reglas-de-cuidado.md).

## 5. Recompensas y progresión

- Cada enemigo derrotado da **1 XP** a la mascota que la remata (también por quemadura) y
  **1 moneda de oro** al jugador (en qué se gasta: ver la tienda en
  [reglas-de-cuidado.md](reglas-de-cuidado.md)).
- En el **duelo**, cada golpe que da tu mascota le da **1 XP** al momento (también en el modo de
  prueba, y aunque salga antes de acabar). Subir de nivel en mitad del duelo no cambia sus
  stats en ese duelo: se fijan al empezar (`PetProgression.XP_PER_DUEL_HIT`).
- Subir del nivel n al n+1 cuesta **10 × (n + 1)** XP (10, 20, 30…). La XP vuelve a 0 al
  subir. Nivel máximo: **10**. El nuevo daño se aplica al instante, en mitad del combate.

## 6. Interferencias conocidas (pendientes de equilibrar)

1. La dificultad del combate solo depende del reloj: siempre se acaba perdiendo.
   Con el bosque del río (camino de ~6165 px, casi 4 veces el del mapa anterior) un enemigo a
   36 px/s tarda casi 3 minutos en cruzar: las primeras oleadas son mucho más fáciles que antes.
2. *(Compartida)* El descanso se rellena casi al instante (10 s durmiendo, o al llegar la
   noche): pese a que ahora baja con el tiempo (−4/h), sigue siendo fácil de mantener.
3. *(Compartida)* Una mascota sola en su bioma tiene social 0, así que su confianza no pasa
   de ~67 aunque esté perfecta: conviene tener compañía.
4. *(Compartida)* El clima siempre vale 100: un tercio de la velocidad no se puede perder.
5. *(Compartida)* La digestión solo sube comiendo bien (+8 por comida con hambre) y baja
   −5/h: sin comidas bien medidas tiende a bajar, y con ella la velocidad.
6. *(Compartida)* Limpiar a menudo compensa de sobra lo que el combate ensucia y despeina
   (0,5 por disparo frente a +45 / +20 por cada 0,5 s de ducha).
