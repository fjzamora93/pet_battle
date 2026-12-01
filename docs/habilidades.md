# Habilidades de combate

Última actualización: 2026-12-01.

Catálogo de las 47 habilidades de combate (39 más las 8 básicas de la columna 0). Cada mascota
equipa **dos**: una automática y una al tocar.

**Cómo leer este documento:**
- **Reglas comunes del duelo:** las unidades, la recarga de cada columna, cómo funcionan las
  columnas sin lógica propia y el efecto de cada elemento.
- **Catálogo:** una sección por elemento con una tabla de sus 6 habilidades (recarga, lo que
  hace hoy y su diseño) y, debajo, la ficha con todos los números de las que tienen lógica
  propia.

**Estado:** todas funcionan en el duelo. Las columnas 0, 1 y 2 (disparos de alcance normal,
corto y largo), las de sangre, oscuridad y luz y las especiales (columna 5) están hechas como se
diseñaron, igual que las de agua y tierra de las columnas 3 y 4. A las de las columnas 3 y 4 de
fuego y aire les falta su lógica propia: hacen lo de su columna (halo o golpe en área) con el efecto de su
elemento, y lo que falta está marcado como *pendiente*. A Enraizar le falta sujetar al enemigo.

## La cuadrícula

Se abre con el **libro** del bioma (abajo a la derecha, encima del menú de juego) y se aplica a la
mascota seleccionada; en el reloj, con el libro del final de la fila de acciones. Es una cuadrícula de **8 filas × 6 columnas**
(se desplaza si no cabe en alto):

- **Filas: elemento** — fuego, aire, electricidad, agua, tierra, sangre, oscuridad y luz. La electricidad
  no tiene habilidad en la columna 1 (corto alcance): esa casilla sale vacía.
- **Columnas:** la 0, la **básica** de su elemento; del 1 al 4, el alcance; y la 5, las
  especiales.

| Columna | Nombre | Para qué está pensada |
|---|---|---|
| 0 | Básica | La de su elemento, con la que nace (Llamarada, Ráfaga, Marea, Roca, Sangría, Sombra, Resplandor; lleva el icono del elemento). Con los huecos vacíos ataca con ella. |
| 1 | Corto alcance | Disparo que se apaga a poca distancia del pájaro (3 lados). |
| 2 | Largo alcance | Disparo que cruza la pantalla hasta chocar con el borde. |
| 3 | Defensiva | Un halo que rodea al propio pájaro y golpea a quien lo toca. |
| 4 | En área | Afectar a una zona, un círculo donde se toca la pantalla. |
| 5 | Especial | Una habilidad única de cada elemento, con su propia forma de funcionar (aquí no hay conceptos comunes entre elementos). |

Las columnas **0 a 3** van al hueco **automático** (se lanzan solas en el duelo); la **4** y la
**5**, al hueco **al tocar** (el jugador las lanza tocando la pantalla).

El botón **"i"** de la cuadrícula muestra esta explicación.

**Detalle de una habilidad (al tocarla):** dice lo que hace en el duelo **con los números reales
de la mascota** (`duelSkillDetails`, en `features/combat/presentation/SkillDetails.kt`). Los
valores que dependen de sus stats de ahora se resaltan en azul claro: el **daño** (5 de vida por
golpe × su daño / daño máximo, por los golpes de la habilidad; el fuego, ×1,2 repartido en 3 s),
el ritmo de los meteoritos y la **recarga** (la de su columna
÷ su velocidad de ataque). Los valores fijos de la habilidad (tiempos, radios, porcentajes) van
en el color normal. Si se cambia una regla o un número de una habilidad, hay que cambiarlo
también ahí.

**Equipar (2 huecos):** cada mascota tiene **2 huecos**, que se ven a la derecha de la cuadrícula, encima del detalle (la cuadrícula va arriba a la izquierda; la i y la X quedan siempre a la vista aunque se desplace):
**1. Automática** (columnas 0 a 3) y **2. Al tocar** (columnas 4 y 5).
- **Un toque** en una casilla muestra su descripción completa y a qué hueco va. **Doble toque**,
  o el botón **Equipar** del detalle, la equipa en el hueco de su columna, **sustituyendo** a la
  que hubiera. Las equipadas llevan aro dorado y el número de su hueco.
- **Elemento:** la regla es que solo se equipan habilidades del mismo elemento que la mascota
  (las demás se ven oscurecidas). **De momento está desactivada**: cualquier mascota equipa
  cualquier habilidad (`PetSkillsCatalog.ELEMENT_RESTRICTION_DISABLED`).
- Sin automática equipada, se lanza sola la básica (se ve atenuada en el hueco 1). Sin nada en
  el hueco 2, no hay nada que lanzar al tocar.
- En el duelo la automática se lanza a su ritmo de ataque y la del hueco 2 al tocar, con una
  recarga mayor (ver [reglas-de-combate.md](reglas-de-combate.md), sección 0). En defensa ataca
  con las dos por turnos.

## Reglas comunes del duelo

Lo que vale para todas las habilidades en el duelo (combate 1 contra 1). Lo general del duelo
(vuelo, puntería, huecos, final) está en [reglas-de-combate.md](reglas-de-combate.md), sección 0.
En **defensa** todas las habilidades son un disparo con su partícula y el efecto de su elemento.

### Unidades

- **1 golpe** = **5 de vida** × daño / daño máximo (`DuelBalance.HIT_DAMAGE`). La vida máxima es
  100, así que con el daño al máximo un golpe quita 5.
- **1 lado** = el lado del pájaro en la arena: ~**150 unidades** en una pantalla de 1080 px de
  alto (hasta 250 en pantallas pequeñas). La arena mide 900 unidades de alto. El **radio de
  golpe** de un pájaro es 1/3 de lado (~50 u).
- **v** = velocidad de ataque actual / la máxima de sus stats. Vale 1 con los stats a tope;
  menos si está cansado; más de 1 con la velocidad de ataque ganada con la electricidad.

### Recarga

Cada habilidad tiene la recarga de su **columna**, dividida por **v** (con la mitad de
velocidad, el doble). Constante: `DuelBalance.SKILL_COOLDOWN_SECONDS`.

| Columna | Hueco | Recarga (v = 1) | Cuándo empieza a contar |
|---|---|---|---|
| 0 | Automático | **2 s** | Al lanzarse sola |
| 1 | Automático | **1 s** | Al lanzarse sola |
| 2 | Automático | **1,5 s** | Al lanzarse sola |
| 3 | Automático | **5 s** | Cuando el halo golpea: se apaga (no se ve ni golpea) durante la recarga |
| 4 | Al tocar | **5 s** | Al tocar la pantalla, aunque la habilidad no pueda hacer nada en ese momento |
| 5 | Al tocar | **10 s** | Igual que la 4 |

El primer ataque automático sale a los **1–1,6 s** de empezar y la manual está lista al **1 s**.
El rival lanza su manual en cuanto la tiene lista, más un retraso al azar de hasta **1 s**,
apuntando a tu pájaro.

### Formas de las columnas (para las que no tienen lógica propia)

- **Columnas 0, 1 y 2: disparo.** Un proyectil en línea recta a **600 u/s** hacia donde está el
  rival en ese momento (desviado según la confianza). Golpea si pasa a menos del radio de golpe
  del rival: **1 golpe** con el efecto de su elemento. Lo que cambia es el alcance:
  - **Columnas 0 (básica) y 2 (largo alcance):** siguen hasta **chocar con el borde** de la
    pantalla, y ahí se pierden.
  - **Columna 1 (corto alcance):** se apaga al recorrer **3 lados** (~450 u) desde donde salió,
    aunque no haya tocado nada (`SHORT_RANGE_FRACTION`). Recarga más rápido (1 s) a cambio.
- **Columna 3: halo.** Un anillo que rodea al pájaro, de radio **0,6 lados** + el radio de golpe
  del rival. Si el rival lo toca: **1 golpe** con el efecto de su elemento, y el halo se apaga
  durante su recarga (`AURA_RADIUS_FRACTION`, `AURA_DAMAGE_FACTOR`). Un proyectil de luz del
  rival que entra en el halo también lo apaga.
- **Columna 4: golpe en área.** Donde se toca aparece un aro que se cierra y, a los **0,4 s**,
  cae: **1,5 golpes** con el efecto de su elemento si el rival está a menos de **0,6 lados** + su
  radio de golpe del punto (`AREA_DELAY_SECONDS`, `AREA_DAMAGE_FACTOR`, `AREA_RADIUS_FRACTION`).

### Efecto de cada elemento

Lo aplican todos los golpes de sus habilidades, salvo donde la ficha de la habilidad diga otra
cosa.

| Elemento | Efecto al golpear | Constantes |
|---|---|---|
| Tierra | El daño y **resistencia** para quien golpea: **+5 %** durante el resto del combate, hasta **80 %**. La resistencia es un stat de combate que empieza en 0 y quita ese porcentaje a todo el daño que recibe (golpes, quemaduras y zonas). Se ve en la ficha del luchador. | `RESISTANCE_PER_EARTH_HIT`, `MAX_RESISTANCE` |
| Agua | El daño y dos ralentizaciones de la velocidad de **vuelo**, que se suman: **−25 % durante 2 s** (un golpe nuevo la renueva, no se suma) y **−2,5 % durante el resto del combate**, que sí se acumula. Tras 10 golpes: 25 % permanente + 25 % temporal = **−50 %**. Nunca vuela a menos del **10 %** de su velocidad. | `PetSkillsCatalog.waterSlow` (`SlowEffect`), `MIN_FLIGHT_FACTOR` |
| Fuego | Sin daño al momento: una quemadura de **1,2 × el daño** repartida en **3 s**. **Se acumulan**: cada golpe añade una quemadura que quema a la vez que las que ya tenía. | `PetSkillsCatalog.fireBurn` |
| Aire | El daño, un **empujón** de **90** unidades en la dirección del golpe (en un golpe en área, hacia fuera del círculo) y, para quien golpea, **+5 % de velocidad de vuelo** durante el resto del combate, hasta **+80 %** (16 golpes). | `airGust`, `KNOCKBACK_SCALE`, `AIR_FLIGHT_PER_HIT`, `AIR_FLIGHT_MAX` |
| Electricidad | El daño, **parálisis de 0,2 s** (no se mueve ni ataca) y, para quien golpea, **+5 % de velocidad de ataque** durante el resto del combate, hasta **+80 %**: ataca y recarga antes. | `electricBolt` (`ParalyzeEffect`), `ELECTRIC_ATTACK_PER_HIT`, `ELECTRIC_ATTACK_MAX` |
| Sangre | El daño y **robo de vida**: le quita **la mitad del daño del golpe** a lo largo de **5 s** (sin contar su resistencia, que se aplica al ir quitándola), y esa vida pasa a quien golpea (sin pasar de la que tenía al empezar el duelo). **No se acumula**: cada golpe nuevo **reinicia** el robo (otros 5 s) con el daño de ese último golpe. Mientras dura, se le ven **gotitas de sangre** encima. | `PetSkillsCatalog.bloodLeech` (`LifeStealEffect`) |
| Oscuridad | El daño y **−5 de confianza** durante el resto del combate, sin límite: se acumula hasta dejarla en 0 (la confianza decide la puntería: a 0, el máximo desvío). Además, **silencio**: suma **1 s** a la recarga en curso de **todas** sus habilidades (la automática, la manual aunque ya estuviera lista, el **halo** —si estaba encendido, se apaga 1 s y luego vuelve— y los virotes del Toque helado o del Vampirismo que falten). No es permanente: solo retrasa lo que ya se estaba recargando (una habilidad que se dispara cada 1 s espera 1 s más; a una de 10 s a la que le faltaban 7 s le faltan 8 s). Se le ve 1 s la capa de oscuridad. | `PetSkillsCatalog.darkShade`, `DARK_SILENCE_SECONDS` |
| Luz | El daño. Además, sus **proyectiles** pueden **romper** los ataques del rival con los que chocan (a **0,3 lados** + el tamaño de lo que tocan): proyectiles, orbes del relámpago en cadena, virotes, llamas del purgatorio, copias del Espectro y **meteoritos** mientras caen. Con cada ataque con el que chocan **tiran una vez** con la **probabilidad de romper** del pájaro: empieza en **10 %** y sube **+5 %** cada vez que un ataque de luz acierta al rival o rompe algo, durante el resto del combate, hasta **100 %**. El proyectil de luz **nunca se rompe**: sigue su camino. No rompen halos ni golpes en área. La probabilidad se ve en la ficha del luchador ("Romper (luz)"). | `LIGHT_BREAK_BASE_CHANCE`, `LIGHT_BREAK_CHANCE_PER_HIT`, `LIGHT_BREAK_MAX_CHANCE`, `LIGHT_BREAK_RADIUS_FRACTION` |

## Catálogo

Una tabla por elemento con las 6 habilidades: su recarga, **lo que hace hoy** en el duelo y su
**diseño** (lo que se pensó para ella; si aún no está hecho, pone *pendiente*). Debajo de cada
tabla, la ficha de las que tienen lógica propia, con todos sus números.

### Fuego

Efecto del elemento: quemaduras que se acumulan.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Llamarada** | 2 s | Disparo: quemadura de 1,2 golpes en 3 s | Hecho: la básica del fuego. |
| 1 | **Bola de fuego** | 1 s | Disparo de corto alcance: quemadura de 1,2 golpes en 3 s | Hecho. |
| 2 | **Láser de calor** | 1,5 s | Disparo de largo alcance: quemadura de 1,2 golpes en 3 s | Hecho. |
| 3 | **Antorcha** | 5 s | Halo: quemadura de 1,2 golpes en 3 s | *Pendiente:* el pájaro se envuelve en llamas y quema a los que pasan cerca. |
| 4 | **Torre de fuego** | 5 s | Golpe en área: quemadura de 1,5 × 1,2 = 1,8 golpes en 3 s | *Pendiente:* columna de fuego que daña a todos los del círculo. |
| 5 | **Purgatorio** | 10 s | Llamas que rebotan por la arena y queman (ficha abajo) | Hecho. |

#### Purgatorio

- **Al lanzarlo** crea unas llamas en su posición que salen hacia el punto tocado. **No hay
  límite**: cada lanzamiento añade unas más.
- **Las llamas** rebotan en los bordes a **la mitad de la velocidad de vuelo actual** del pájaro y
  **no desaparecen nunca** (solo si las rompe un proyectil de luz).
- **Al tocar al rival:** quemadura de **2,5 × 1,2 = 3 golpes** en 3 s, como mucho una vez cada
  **0,5 s** por cada llama.

| Métrica | Valor | Constante |
|---|---|---|
| Velocidad | 0,5 × la del pájaro | `PurgatorySkill.speedFactor` |
| Radio de contacto | 0,35 lados + el radio de golpe del rival | `PURGATORY_RADIUS_FRACTION` |
| Daño por toque | Quemadura de 2,5 golpes × 1,2 | `PURGATORY_DAMAGE_FACTOR` |
| Tiempo entre toques | 0,5 s | `PurgatorySkill.hitCooldown` |

### Aire

Efecto del elemento: empujón y velocidad de vuelo para quien golpea.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Ráfaga** | 2 s | Disparo: 1 golpe, empujón y vuelo | Hecho: la básica del aire. |
| 1 | **Ventisca** | 1 s | Disparo de corto alcance (con la partícula de Ráfaga): 1 golpe, empujón y vuelo | Hecho. |
| 2 | **Vendaval** | 1,5 s | Disparo de largo alcance (con la partícula de Ráfaga): 1 golpe, empujón y vuelo | Hecho. |
| 3 | **Céfiro** | 5 s | Halo: 1 golpe, empujón y vuelo | Hecho. |
| 4 | **Ciclón** | 5 s | Golpe en área donde tocas: 1,5 golpes y empuja hacia fuera del círculo | Hecho. |
| 5 | **Tornado** | 10 s | Tornado que atrae al rival a su centro (ficha abajo) | Hecho. |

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

Efecto del elemento: parálisis de 0,2 s y velocidad de ataque para quien golpea. No tiene
habilidad de corto alcance (columna 1).

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Rayo** | 2 s | Disparo (con la partícula de Electricidad estática): 1 golpe, parálisis y velocidad de ataque | Hecho: la básica de la electricidad. |
| 1 | — | — | Vacía | — |
| 2 | **Megalochispa** | 1,5 s | Disparo de largo alcance: 1 golpe, parálisis y velocidad de ataque | Hecho. |
| 3 | **Electricidad estática** | 5 s | Halo eléctrico: 1 golpe y paraliza a quien lo toca | Hecho. |
| 4 | **Tormenta eléctrica** | 5 s | Golpe en área donde tocas: 1,5 golpes y parálisis | Hecho. |
| 5 | **Relámpago en cadena** | 10 s | Orbe que rebota y deja relámpagos que paralizan (ficha abajo) | Hecho. |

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

Efecto del elemento: −25 % de vuelo 2 s y −2,5 % durante el resto del combate.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Marea** | 2 s | Disparo: 1 golpe y ralentiza | Hecho: la básica del agua. |
| 1 | **Disparo de agua** | 1 s | Disparo de corto alcance: 1 golpe y ralentiza | Hecho. |
| 2 | **Aguja de hielo** | 1,5 s | Disparo de largo alcance: 1 golpe y ralentiza | Hecho. |
| 3 | **Enfriar** | 5 s | Halo: 1 golpe y ralentiza (temporal y permanente) | Hecho. |
| 4 | **Glaciación** | 5 s | Golpe en área donde se toca: 1,5 golpes y ralentiza (temporal y permanente) | Hecho. |
| 5 | **Toque helado** | 10 s | Pasiva: virotes que giran alrededor; al lanzarla, se disparan (ficha abajo) | Hecho. |

#### Toque helado

**Habilidad pasiva.**
- **Siempre** tiene **2 virotes** girando a su alrededor, desde el principio del duelo.
- **Al tocar al rival**, el virote hace **1 golpe** con el efecto del agua (la ralentización
  temporal y la permanente) y se gasta.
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
| 2 | **Enraizar** | 1,5 s | Disparo de largo alcance: 1 golpe y resistencia | Hecho el alcance. *Pendiente:* que las raíces sujeten al enemigo un momento. |
| 3 | **Piel de piedra** | 5 s | Halo que protege de todo el daño (ficha abajo) | Hecho. |
| 4 | **Bicho** | 5 s | Golpe en área donde se toca: 1,5 golpes y resistencia | Hecho. |
| 5 | **Lluvia de meteoros** | 10 s | 5 s de meteoritos al azar (ficha abajo) | Hecho. |

#### Piel de piedra

- Es un **halo** (columna 3) que rodea al pájaro. Al tocar al rival **no le hace nada** (0 de daño).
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

### Sangre

Efecto del elemento: robo de vida (la mitad del daño, en 5 s; un golpe nuevo lo reinicia, no se
suma). No la lleva de serie ninguna especie.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Sangría** | 2 s | Disparo: 1 golpe y robo de vida | Hecho: la básica de la sangre. |
| 1 | **Colmillo** | 1 s | Disparo de corto alcance: 1 golpe y robo de vida | Hecho. |
| 2 | **Dardo de sangre** | 1,5 s | Disparo de largo alcance: 1 golpe y robo de vida | Hecho. |
| 3 | **Amarre** | 5 s | Halo que devuelve la mitad del daño (ficha abajo) | Hecho. |
| 4 | **Hemorragia** | 5 s | Golpe en área donde se toca: 1,5 golpes y robo de vida | Hecho. |
| 5 | **Vampirismo** | Sin recarga | Pasiva: virotes de sangre y círculo de succión (ficha abajo) | Hecho. |

#### Amarre

- Es un **halo** (columna 3). Mientras está encendido, **cada ataque del rival que alcanza al
  pájaro** le hace todo su daño, pero le **devuelve el 50 %** de ese daño al que lo lanzó (con su
  resistencia; sin robo de vida). En la quemadura del fuego, el 50 % de toda la quemadura, al
  momento.
- **Recibir ataques no lo apaga.** Lo apagan **tocar al rival** (entonces le hace **1 golpe** con
  el robo de vida normal y se apaga durante su recarga, 5 s / v), los proyectiles de luz (como a
  todos los halos) y el silencio de la oscuridad (1 s).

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
  ritmo) y los **5 s** solo empiezan a contar cuando sale. Si vuelve a entrar antes de que acabe,
  se para otra vez. Un golpe de sangre normal mientras dura reinicia el robo, pero no le quita
  esto. Mientras succiona, el círculo se marca más.

| Habilidad | Métrica | Valor | Constante |
|---|---|---|---|
| **Todas** | Robo de vida | 50 % del daño del golpe en 5 s | `LifeStealEffect` (`bloodLeech`) |
| **Amarre** | Radio del halo | 0,6 lados + el radio de golpe del rival | `AURA_RADIUS_FRACTION` |
| | Daño devuelto | 50 % | `BindAuraSkill.reflectFraction` |
| | Daño al tocar | 1 golpe | `AURA_DAMAGE_FACTOR` |
| **Vampirismo** | Virotes | 2 | `VampirismSkill.bolts` |
| | Órbita | 0,8 lados del centro, 3 rad/s | `ICE_BOLT_ORBIT_FRACTION`, `ICE_BOLT_ANGULAR_SPEED` |
| | Círculo de succión | 1,6 lados del centro (al empezar) | `VampirismSkill.rangeFraction` |
| | Vuelta de los virotes | De uno en uno, uno cada 5 s / v | `BOLT_REGROW_SECONDS` |
| | Crecimiento del círculo | +0,5 lados por cada virote lanzado que acierta | `VAMPIRISM_RANGE_PER_HIT` |
| | Virotes lanzados | 1,8 × la velocidad y el tamaño; impacto +0,15 lados | `VAMPIRISM_BOLT_SPEED_FACTOR`, `VAMPIRISM_BOLT_SIZE_FACTOR`, `VAMPIRISM_BOLT_EXTRA_RADIUS_FRACTION` |

### Oscuridad

Efecto del elemento: −5 de confianza durante el resto del combate, sin límite, y silencio de 1 s (+1 s a la recarga en curso de todas sus habilidades). Lo aplican todas, también Drenar y Espectro. La lleva el **cuervo**.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Sombra** | 2 s | Disparo: 1 golpe, −5 de confianza y silencio 1 s | Hecho. |
| 1 | **Orbe oscuro** | 1 s | Disparo de corto alcance: 1 golpe, −5 de confianza y silencio 1 s | Hecho. |
| 2 | **Pesadilla** | 1,5 s | Disparo de largo alcance (un murciélago): 1 golpe, −5 de confianza y silencio 1 s | Hecho. |
| 3 | **Drenar** | 5 s | Halo que roba confianza (ficha abajo) | Hecho. |
| 4 | **Tinieblas** | 5 s | Golpe en área donde se toca: 1,5 golpes, −5 de confianza y silencio 1 s | Hecho. |
| 5 | **Espectro** | 10 s | Copias negras que rebotan y roban confianza (ficha abajo) | Hecho. |

#### Drenar

- Es un **halo** (columna 3). Al tocarlo el rival: **1 golpe** y le **roba 5 de confianza**, que
  pasan tal cual al pájaro, y lo **silencia 1 s**. Después se apaga durante su recarga (5 s / v).

#### Espectro

- **Al lanzarlo** crea una copia negra del pájaro que sale hacia el punto tocado y rebota por los
  bordes a su misma velocidad de vuelo. **Sin límite de copias**: cada lanzamiento añade una.
- **Cada copia dura hasta que toca al rival** (a **0,45 lados**): **1 golpe**, le roba 5 de
  confianza y lo silencia 1 s como Drenar, y desaparece.

| Habilidad | Métrica | Valor | Constante |
|---|---|---|---|
| **Drenar** | Radio del halo | 0,6 lados + el radio de golpe del rival | `AURA_RADIUS_FRACTION` |
| | Daño | 1 golpe | `AURA_DAMAGE_FACTOR` |
| | Confianza robada | 5 puntos | `DrainAuraSkill.confidenceSteal` |
| **Espectro** | Velocidad | 1 × la del pájaro | `DarkCloneSkill.speedFactor` |
| | Distancia de golpe | 0,45 lados | `CLONE_HIT_FRACTION` |
| | Daño | 1 golpe | `CLONE_DAMAGE_FACTOR` |
| | Confianza robada | 5 puntos | `DarkCloneSkill.confidenceSteal` |
| **Drenar y Espectro** | Silencio | +1 s a las recargas en curso | `DARK_SILENCE_SECONDS` |

### Luz

Efecto del elemento: el daño, y sus proyectiles pueden romper ataques enemigos (por
probabilidad: ver la tabla de efectos). La lleva la **paloma blanca**.

| Col. | Habilidad | Recarga | Qué hace hoy | Diseño |
|---|---|---|---|---|
| 0 | **Resplandor** | 2 s | Disparo: 1 golpe; puede romper ataques enemigos | Hecho. |
| 1 | **Destello** | 1 s | Disparo de corto alcance: 1 golpe; puede romper ataques enemigos | Hecho. |
| 2 | **Lanza de luz** | 1,5 s | Disparo de largo alcance: 1 golpe; puede romper ataques enemigos | Hecho. |
| 3 | **Aura sagrada** | 5 s | Halo que, por probabilidad, para un ataque y te cura su daño (ficha abajo) | Hecho. |
| 4 | **Juicio** | 5 s | Golpe en área donde se toca: 1,5 golpes; quita los ataques enemigos del círculo | Hecho. |
| 5 | **Prisma** | 10 s | Devuelve hasta 3 proyectiles del rival (ficha abajo) | Hecho. |

#### Aura sagrada

- Es un **halo** (columna 3) que rodea al pájaro. **Solo actúa sobre los ataques del rival**: al
  tocar al rival no hace nada.
- Con cada ataque del rival que le llega **tira una vez** con la probabilidad de romper del pájaro
  (la de la luz). Si sale, **lo para**, le **cura el daño que le habría hecho** (sin pasar de la
  vida con la que empezó), gana probabilidad como cualquier rotura de luz y **se apaga** hasta su
  recarga (5 s / v). Si no sale, no hace nada: el ataque sigue.

#### Prisma

- **Solo se activa al lanzarlo** (tocar la pantalla): levanta un prisma alrededor del pájaro que
  dura **3 s** y **devuelve hasta 3 proyectiles** del rival, como si fueran suyos. Cae al acabar
  el tiempo o al gastar las devoluciones; luego hay que esperar su recarga (10 s / v, contada
  desde que se lanzó). No devuelve los de las especiales.

| Habilidad | Métrica | Valor | Constante |
|---|---|---|---|
| **Resplandor, Destello, Lanza de luz** | Probabilidad de romper | 10 % al empezar, +5 % por acierto o rotura de luz, hasta 100 % | `LIGHT_BREAK_*` |
| **Aura sagrada** | Radio | 0,6 lados | `AURA_RADIUS_FRACTION` |
| | Ataques que para | 1 por encendido, con la probabilidad de romper | `LIGHT_BREAK_*` |
| **Prisma** | Duración | 3 s | `PrismSkill.seconds` |
| | Devoluciones | 3 | `PrismSkill.reflections` |
| | Radio | 0,55 lados | `PRISM_RADIUS_FRACTION` |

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

- **Datos:** `PetSkillsCatalog.combatGrid` (las 47, con su elemento y su `SkillRange`; las que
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
  `blood`, solo regenera lo de ese elemento), que también dibuja `ui_skills.png` (las espadas)
  y las hojas básicas de cada elemento, `skill_<elemento>.png` (con una fila 2 más: la capa de
  estado que se pinta sobre el enemigo quemado, ralentizado, etc.). Solo necesita Pillow (y numpy
  para la bola de fuego).
- **Formato de las hojas:** **6 frames por fila**, de **128 px** (o **192 px** las que se dibujan
  grandes en el duelo: halos, columna 4, Purgatorio y Prisma; `particles.LARGE_SHEETS`) (`SkillSheet.COLUMNS` en defensa y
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
- **Halos (columna 3):** la fila 0 de las siete (Antorcha, Enfriar, Céfiro, Piel de piedra,
  Amarre, Drenar, Aura sagrada) es un anillo con el centro libre. En el duelo se pinta en dos pasadas:
  la mitad de arriba por debajo del pájaro y la de abajo por encima, para que lo rodee.
- **Defensa:** todas, también las especiales, solo cambian la partícula y aplican el efecto
  básico de su elemento (sangre, oscuridad y luz son allí un golpe normal: las mascotas de
  defensa no tienen vida que recuperar y los enemigos no tienen confianza ni disparan).
- **Pendiente:** lo marcado como *pendiente* en el catálogo (columnas 3 y 4 de fuego y aire, y
  que Enraizar sujete) y el de las especiales en defensa (ver
  [reglas-pendientes.md](reglas-pendientes.md)).
