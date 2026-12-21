# Reglas de cuidado de la mascota

Este documento recoge las reglas de **cuidado** de la mascota (necesidades, cría, rareza,
tienda, pantalla del reloj y ciclo del día) **tal y como están implementadas** en el código. Cada vez que cambie
una regla o un valor de balance, hay que actualizarlo aquí (ver CLAUDE.md). Las reglas del
combate están en [reglas-de-combate.md](reglas-de-combate.md). Lo que comparten los dos
sistemas (cómo los cuidados afectan a los stats de combate y cómo el combate desgasta las
necesidades) está en ambos documentos.

Última actualización: 2026-12-21 (horario de sueño por especie: se duermen y despiertan solas a sus horas, la energía no baja sola en su horario de estar despierta y la siesta recupera la energía en 30 min, con +1 de vínculo si se completa; dormida no pelea; de noche ya no descansan todas; el vínculo solo baja con alguna necesidad a 0, así que desde todo a 100 no se pierde en al menos 12 h; huevo gratis si no queda ninguna mascota; comida más barata gratis si no hay ninguna adulta y no alcanza el oro. Antes, el mismo día: 4 necesidades: hambre, energía, ánimo y aseo, con el ritmo nuevo (−8, −4, −6 y −5 por hora); fuera el plumaje, el pico y las garras como necesidad y los mimos; peticiones con bocadillo; antojos; deseos; vínculo en corazones, que baja por descuido; regalos completos (plumas, monedas y manjar) según el vínculo; álbum de plumas; la comida cuesta oro (se empieza con 30); el duelo gasta energía y aseo; indicadores de bien cuidada en el bioma, el panel y la elección de equipo; daño ← hambre ×2 + aseo, confianza ← ánimo ×2 + aseo). 2026-12-20 (cada pluma de colección da 1 punto de habilidad en vez de desbloquear mejoras; el pato mandarín pasa a ser el ánade real, con las mismas reglas; nombre por defecto: el nombre común de la especie; rareza en estrellas al elegir especie en el modo de pruebas; minijuego del señuelo, sección 2; las plumas regaladas caen al suelo del bioma y se quedan hasta que se recogen; mejoras sin árbol, con Tamaño y Enfriamiento en todas; las plumas de 1★ también mejoran la pasiva 1; regalos: las mascotas bien cuidadas regalan plumas de colección de su especie, con una bolsa para dárselas a una mascota y desbloquear mejoras; quitado el modo defensa: el combate ya no desgasta necesidades ni hay reserva; modo de pruebas: no se gana experiencia, el nivel se sube y baja a mano en el panel de la mascota; rareza por especie, ya no al azar por mascota, y el polluelo crece con más probabilidad a las comunes; todos los biomas se pueden comprar y visitar, con un botón de biomas arriba a la izquierda; bien cuidada: +50 % de oro en el duelo y experiencia proporcional al cuidado; modo de pruebas: al comprar un huevo se elige su especie, y las adultas salen ya crecidas; 3 especies nuevas: chotacabras, cárabo común y garza bueyera; 16 especies nuevas: milano real, alcaudón, gorrión, pájaro carpintero, mito, curruca, petirrojo, estrilda común, vencejo, jilguero, mosquitero, mirlo, flamenco, pato mandarín, focha común y gaviota reidora; comida nueva: pescado). 2026-12-19 (sin frenesí si alguno de los que luchan lleva 3 habilidades equipadas; pantalla principal: cuidados juntos en una tarjeta, botón de combatir más grande con espadas sobre escudo, huevo junto al engranaje y el libro solo abajo a la derecha). 2026-12-15 (modo de pruebas: necesidades siempre al máximo).

Fuentes en el código:
- Necesidades de la mascota: `shared_features/pet_status/domain/PetNeedsBalance.kt`,
  `PetNeedsRules.kt`, `PetDerivedNeeds.kt`, `entities/PetNeedsEntity.kt`.
- Efecto en el combate: `shared_features/pet_combat/domain/PetCombatStatsRules.kt`
  (`PetCombatBalance`).
- Economía: `shared_features/pet_status/domain/GameRules.kt`; precios y saciedad de la comida:
  `shared_features/pet_food/domain/FoodBalance.kt`.
- Peticiones, antojos, deseos, vínculo, regalos y premios de los cuidados: `CareRequests.kt`,
  `CravingRules.kt`, `WishRules.kt`, `BondRules.kt`, `GiftRules.kt`, `CareRules.kt` (en
  `shared_features/pet_status/domain/`).
- Ciclo del día: `core/time/DayCycle.kt`; horario de sueño: `shared_features/pet_status/domain/SleepRules.kt`
  y `shared_features/pet_species/domain/SleepRhythm.kt`.

---

## 1. Necesidades de la mascota

Su mantenimiento. Todas van de 0 a 100. **El tiempo es absoluto y común**: todas las
mascotas viven en tiempo real a la vez, estén seleccionadas o no y en cualquier bioma (y
también mientras la app está cerrada).

Son **4 necesidades** que dependen del jugador, cada una con **una sola forma de cuidarla**, y 2
ambientales. El plumaje y el pico y las garras ya no son necesidades (el pico y las garras son
solo un estado del duelo, sección 2).

### Resumen: qué mueve cada necesidad
| Necesidad | Baja con el tiempo | Se cuida con | Stat de combate |
|---|---|---|---|
| **Hambre** (saciedad) | −8/h | Comida de su dieta (sección 5; con su antojo, más) | Daño (peso 2) |
| **Energía** | **No baja sola** en su horario de estar despierta; −4/h si está despierta en su horario de sueño. La gastan el duelo (−10) y el señuelo (−5) | Dormir: de 0 a 100 en **30 min** (sola en su horario de sueño, o una siesta) | Velocidad |
| **Ánimo** | −6/h (+50 % por cada necesidad descuidada) | El señuelo (+2 por derribado) y las peticiones o deseos cumplidos (+5) | Confianza (peso 2) |
| **Aseo** | −5/h | Ducha: +45 cada 0,5 s | Daño y confianza (peso 1 en cada uno) |
| Social *(ambiental)* | No (se calcula) | Otra de su especie en el bioma: 100 · solo otras especies: 50 · sola: 0 | Ninguno (sí cuenta en la satisfacción) |
| Clima *(ambiental)* | No (se calcula) | — (siempre 100, pendiente de reglas) | Velocidad |

Valores en `PetNeedsBalance`. **Son un punto de partida provisional** (el ritmo de la propuesta:
2-4 visitas cortas al día): de 100 a pedir (50) el hambre tarda ~6 h, el ánimo ~8 h y el aseo
~10 h despierta.

Las **ambientales** no dependen de la interacción del jugador y no se guardan.

### Reglas de detalle
- **Modo de pruebas** (ver [reglas-de-combate.md](reglas-de-combate.md), sección 1): todas las
  mascotas tienen **siempre** sus 4 necesidades al **máximo**, también en el modo cuidado: cada vez
  que cambia la partida se vuelven a poner a 100 (`GameRules.withTestNeeds`, desde
  `PetController`). Dormir no se toca. Así sus stats de combate están siempre a tope, **no piden
  nada**, no tienen deseos ni regalos, la comida es gratis y el combate no gasta necesidades. En la
  partida normal todo funciona como se describe aquí.
- **Nombre**: si al comprar un huevo no se escribe ninguno, la mascota se llama como el nombre común
  de su especie ("Polluelo"; en el modo de pruebas, la adulta elegida: "Mito", "Cárabo común"…), que
  sale de pista en el campo; si ya hay otra con ese nombre, con un número detrás ("Mito 2").
  Máximo 20 caracteres (`GameRules.defaultName`, `MAX_NAME_LENGTH`).
- **Huevos en el modo de pruebas**: al comprar un huevo, el diálogo del nombre muestra además una
  cuadrícula con todas las especies (el polluelo primero, elegido por defecto), cada una con su
  rareza en estrellas, y debajo la rareza de la elegida. Si se elige una
  adulta, el huevo sale **ya de esa especie adulta**, en su nivel 0 y en el bioma actual (aunque no
  sea uno de los suyos); con el polluelo, todo sigue igual que en la partida normal. El precio,
  como siempre, y la rareza, la de su especie (`GameRules.hatch` con `species`, que la partida
  normal ignora).
- **Dormida** todo lo que baja con el tiempo baja al **40%**, y la energía se recupera. De noche
  ya no descansan todas: cada especie duerme a sus horas (abajo, "Horario de sueño").
- **Descuido**: hambre, energía o aseo por debajo de **20** cuentan como descuidadas; cada una hace
  que el ánimo baje un 50% más rápido. Las horas con alguna necesidad **a 0** bajan el **vínculo**
  (sección 1, "Vínculo").
- **El polluelo** no puede jugar al señuelo, así que su **ánimo no baja** con el tiempo.
- **Sin mimos**: tocar a una mascota solo la selecciona (ya no sube el ánimo).
- **Dar de comer**: se elige una comida y se deja en el suelo del bioma tocando la escena (se
  pueden dejar varias). En la partida normal **cuesta oro** (sección 5); sin oro suficiente no se
  deja. Van a por ella **todas las mascotas despiertas que la acepten** (de su dieta, o el manjar,
  que lo aceptan todas), tengan hambre o no: cada una vuela a la más cercana que quiera. Si
  alguna tiene **esa comida de antojo** (o de deseo), van solo las que la piden. **Se la queda la
  primera que llega** (aunque esté llena) y las demás desisten. Si nadie se la come, desaparece a
  los **10 segundos** (y el oro no se devuelve). La comida dejada no se guarda en la partida y se
  pierde al cambiar de bioma.
- **Qué le hace la comida** (quien la come siempre se la come):
  - de su dieta: sacia lo que dé esa comida (sección 5, de +20 a +35); con su **antojo**, × 1,6;
  - el **manjar** (sección 1, "Regalos"): +40 a cualquier especie, y cuenta como su antojo;
  - fuera de su dieta: no sacia ni hace nada más;
  - **comer no ensucia**;
  - el polluelo come de todo (nunca hay comida ajena para él);
  - con saciedad < 75 cuenta como "con hambre", solo cambia el mensaje.
- **Limpiar (ducha)**: con el agua en la mano se **mantiene pulsada** la mascota que se quiere
  duchar (cualquiera del bioma, no solo la seleccionada). Mientras dura le caen gotas, se queda
  quieta y se va limpiando: cada **0,5 s** de ducha equivalen a aseo +45, repartido de forma
  continua. Al soltar se para. Se puede si le falta aseo.
- **Dormida** no come, no se limpia, no pide nada y **no puede luchar** (sale apagada en la
  elección de equipo, "Está durmiendo: no puede luchar"; si todas las adultas duermen, el botón de
  combatir avisa). Se la despierta con el botón o eligiendo alimentar o limpiar. Es igual en el
  bioma y en el reloj.

### Horario de sueño
`SleepRules`, `SleepRhythm` (solo en la partida normal). Cada especie tiene un **ritmo de vida** que
dice a qué horas (hora local) **se duerme sola**:

| Ritmo | Duerme sola | Especies |
|---|---|---|
| **Diurna** | 0:00–6:00 | Todas las demás (y el polluelo de la tienda) |
| **Crepuscular** | 1:00–4:00 y 13:00–16:00 | Mirlo, petirrojo, ánade real y flamenco |
| **Nocturna** | 12:00–18:00 | Mochuelo, cárabo común y chotacabras |

El polluelo de cría tiene el ritmo de la especie a la que crecerá. Se ve en su ficha (insignia de
nivel), con un sol o una luna y sus horas.

- **Al empezar su horario de sueño se duerme sola**, y al acabarlo **se despierta sola**, también
  con la app cerrada (la puesta al día va minuto a minuto con la hora de cada momento).
- **En su horario de estar despierta la energía no baja sola**: solo la gastan el duelo y el
  señuelo.
- **Se la puede despertar** en su horario de sueño sin castigo; entonces sigue despierta hasta su
  próximo horario de sueño, y mientras esté en él la energía le baja −4/h.
- **Se la puede dormir cuando quieras**: fuera de su horario es una **siesta**. Dormida recupera la
  energía en tiempo real (de 0 a 100 en **30 min**) y, de una siesta, **se despierta sola al
  llenarla**. Dormida en su horario sigue dormida aunque esté llena, hasta que acabe.
- **Descansada:** si se la acuesta cuando **pedía dormir** y se despierta sola (sin despertarla),
  gana **+1 de vínculo** (`BondRules.NAP_COMPLETED`, `PetEntity.napPending`) y sale el aviso con la
  animación de alegría.
- En el **modo de pruebas** no hay horario: solo se duerme y despierta a mano.

### Peticiones (la mascota pide)
`CareRequests`. Encima de la mascota sale un **bocadillo** con lo que quiere; **como mucho uno a
la vez**: la necesidad más baja que pida o, si no pide ninguna, su deseo. No piden los huevos ni
las dormidas.

| Petición | Sale cuando | Icono | Se cumple |
|---|---|---|---|
| Hambre | Hambre < 50 | Su antojo (o un cuenco) | Comiendo algo de su dieta (o el manjar) |
| Sueño | Energía < 50 | Luna | Acostándola |
| Baño | Aseo < 50 | Gotas | Duchándola |
| Practicar | Ánimo < 50 (no en el polluelo) | Diana | Derribando al menos un señuelo |

- **Urgencia:** el borde del bocadillo es blanco por debajo de 50, **ámbar** por debajo de 30 y
  **rojo** por debajo de 15. El de un deseo, dorado.
- **Cumplirla:** salta de alegría (con corazones), **+5 de ánimo** y **+1 de vínculo** (+2 si
  comió su antojo). Sale el aviso.
- **Ignorarla:** no pasa nada extra; la necesidad sigue bajando.
- Las peticiones se calculan (no se guardan).

### Antojos
`CravingRules`. Cuando la saciedad baja de **50**, la mascota pide **una comida concreta**: su
**antojo** (se guarda en `PetEntity.craving` y se quita al volver a 50 o más).
- Sale al azar de su dieta, con **peso 3 para su comida favorita** (la primera de su dieta) y 1
  para las demás.
- El **polluelo** de cría lo saca de la dieta de la especie a la que crecerá (es una pista); el de
  la tienda, de cualquier comida, con más peso para la que más ha comido.
- **Darle el antojo:** sacia × **1,6** y da +2 de vínculo (en vez de +1). Si se deja en el suelo,
  **va primero la que lo pidió**.

### Deseos
`WishRules`. Aparte de las necesidades, de vez en cuando una mascota **desea** algo (bocadillo
dorado). Solo en la partida normal.
- **Cuándo:** cada hora, un **15 %** de que salga uno si no tiene ya otro; **como mucho 3 al día**
  por mascota. **Caduca a las 4 h** (sin castigo). La primera tirada solo pone en marcha el reloj.
- **Cuáles** (al azar entre los que pueden salir):
  - **¡Quiero pelear!** (solo adultas): se cumple al **luchar un duelo** con ella, se gane o se
    pierda.
  - **Quiero un compañero** (solo si está sola en su bioma, social 0): se cumple solo en cuanto
    tiene compañía en el bioma.
  - **Antojo especial:** una comida concreta de su dieta aunque no tenga hambre; se cumple dándole
    esa comida (o el manjar).
- **Cumplirlo:** +5 de ánimo, **+2 de vínculo** y **+3 de oro**.

### Vínculo
`BondRules`. Cada mascota tiene un **vínculo** (`PetEntity.bond`) de 0 a **75 puntos**, que se ve en
**corazones** (0 a 5) en el panel de la mascota, con los puntos que faltan para el siguiente.

| Corazones | 1 | 2 | 3 | 4 | 5 |
|---|---|---|---|---|---|
| Puntos | 10 | 20 | 35 | 50 | 75 |

| Sube con | Puntos |
|---|---|
| Petición cumplida | +1 |
| Siesta completa (acostada cuando pedía dormir y despierta sola) | +1 |
| Antojo dado (con hambre) | +2 |
| Deseo cumplido | +2 |
| Duelo ganado (la ganadora) | +1 |
| Señuelo: 10 / 25 derribados (una vez por mascota cada 4 h) | +2 / +3 |

- **Baja por descuido:** **−1 por cada hora** en que alguna de sus 4 necesidades está **a 0**
  (`PetNeedsBalance.BOND_LOSS_THRESHOLD`; también con la app cerrada). Nunca baja de 0. Así,
  **desde todo a 100 no se puede perder vínculo en al menos 12 h**: el hambre, la que más rápido
  baja, tarda 12,5 h en vaciarse (lo comprueba un test; si se cambia el ritmo, hay que mantenerlo).
- Al ganar o perder un corazón sale un aviso.
- **Qué desbloquea hoy:** con **2 corazones** empieza a traer **regalos** (abajo), y cuantos más
  tiene, más probables. Trucos (3), accesorios (4) y el borde de corazón del escudo (5) están
  pendientes ([propuesta-cuidados.md](propuesta-cuidados.md)).
- **No afecta a los stats de combate.**

### Regalos
`GiftRules`. Cada **8 h**, cada adulta de la partida normal tira un dado si tiene **2 corazones o
más**, está **bien cuidada** (sección 2) y **no tiene un regalo suyo sin recoger**:

| Corazones | 2 | 3 | 4 | 5 |
|---|---|---|---|---|
| Probabilidad | 30 % | 40 % | 50 % | 60 % |

| Regalo | Probabilidad | Qué es |
|---|---|---|
| Pluma de colección | 40 % | Una pluma de su especie (sección 4): a la bolsa y al álbum |
| Monedas | 40 % | De 5 a 10 de oro |
| Manjar | 20 % | Comida rara que se guarda (`GameStateEntity.rareTreats`) y sale en el selector de comida con su cantidad. Gratis. La acepta cualquier especie: +40 de hambre y cumple cualquier antojo o antojo especial |

El regalo **cae al suelo del bioma** junto a la mascota, con un brillo dorado que late
(`GameStateEntity.groundGifts`), y se queda ahí **hasta que se recoge** con un toque. Al
recogerlo sale el aviso ("¡X te ha regalado…!"). Funciona igual con la app cerrada. La primera
tirada solo pone en marcha el reloj.

### En el panel de la mascota
Plegado solo muestra su nombre. Al desplegarlo aparece su especie y todo lo demás: la
pestaña **Necesidades** (sus **corazones de vínculo**; si está **bien cuidada** —"♥ Bien
cuidada"— o qué le falta —"Le falta: …"—; hambre, energía, ánimo y aseo; y, al final,
**Ambientales**: social y clima), la pestaña **Combate**, el botón **i** y el botón de liberarla.
El botón **i** explica qué sube y qué baja cada necesidad y el vínculo.

En el bioma, junto al nombre de cada mascota **bien cuidada** sale un **corazón rosa** (solo en la
partida normal).

La **insignia de nivel** (arriba, en el centro) abre la ficha de la mascota: su **elemento
primario** y sus **elementos secundarios** (ya no hay "tipo"), su habilidad, dónde vive y qué
come. Los biomas en los que podría vivir no se muestran de momento (siguen en `PetSpecies.biomes`).

## 2. Cuidados y combate (compartido con reglas-de-combate.md)

**Cómo afectan los cuidados al combate.** Cada mascota tiene cuatro stats de combate. Daño,
velocidad y confianza rinden su **total** (según el nivel) menos lo que restan sus
necesidades (todas al 100% = rinde el total). El rango es fijo por especie. En el **modo de
pruebas** las necesidades están siempre al máximo, así que sus stats están siempre a tope (y en
el duelo sale con vida 100).

| Stat de combate | Necesidades (peso) | Por cada punto que le falta |
|---|---|---|
| **Daño** (por golpe) | Hambre (×2), aseo (×1) | Hambre: **−0,67 %** del daño total; aseo: **−0,33 %** |
| **Velocidad** (ataques/s) | Energía, clima | Energía: **−0,5 %** (−0,0071 ataques/s). Clima: **−0,33 %** (−0,0048 ataques/s). Sin corte: con energía a 0, la **mitad** |
| **Confianza** (% de acierto) | Ánimo (×2), aseo (×1) (la social no cuenta) | Ánimo: **−0,67 puntos** de acierto; aseo: **−0,33** |
| **Rango** (alcance) | — (no depende de las necesidades) | — |

**Cómo se calcula (daño y confianza):** actual = total × la media ponderada de sus necesidades
(daño: (2 × hambre + aseo) / 300; confianza: (2 × ánimo + aseo) / 300;
`PetCombatBalance.MAIN_NEED_WEIGHT`, `HYGIENE_WEIGHT`). El efecto es **lineal**.

**Cómo se calcula (velocidad):** actual = total × (1 − 0,5 × lo que falta de energía −
⅓ × lo que falta de clima), con lo que falta como fracción (0 = llena, 1 = a cero) y sin
bajar de 0.
- Hambre a 70 (faltan 30) y lo demás lleno → daño al **80 %**. Con nivel 5 (total 6):
  6 × 240 / 300 = **4,8**.
- Aseo a 50 y lo demás lleno → daño y confianza al **83 %**.
- Energía a 50 → velocidad al **75 %**.
- El hambre entera a 0 → pierde **dos tercios** del daño; el aseo a 0, un tercio del daño y un
  tercio de la confianza; la energía a 0, **la mitad** de la velocidad.
- La **socialización no influye en el combate** (sigue contando para la satisfacción global,
  es decir, para la cría y para la vida con la que empieza el duelo).

- **Sin energía no se agota**: sigue atacando, a la mitad de velocidad (si el clima está lleno).
- El **clima** vale siempre 100 (pendiente de reglas).
- **Bien cuidada** (`PetCare`): sus 4 necesidades (hambre, energía, ánimo y aseo; no social ni
  clima) **todas por encima de 70**. Si todo el equipo que entra a un duelo lo está, el duelo da un
  **50 % más de oro** (10 → 15, 5 → 8). Solo en la partida normal. Se ve con el corazón junto al
  nombre en el bioma, en el panel de la mascota y en la **elección de equipo** (cada mascota dice si
  está bien cuidada o qué le falta, y una nota dice si el equipo se lleva el +50 %). Es también la
  condición de los regalos.
- **Experiencia según el cuidado:** la experiencia del duelo se multiplica por **1,5 × el nivel
  de cuidado** de la ganadora (la media de sus 4 necesidades, de 0 a 1): con todo lleno, × 1,5; a
  la mitad, × 0,75; sin cuidar, nada (`PetCare.xpFor`). Los puntos de habilidad se ganan al subir
  de nivel, así que cuidar también acelera las mejoras.
- **Regalos:** una adulta con vínculo y bien cuidada trae regalos, entre ellos **plumas de
  colección** de su especie, que dan puntos de habilidad para las mejoras de combate (secciones 1 y 4).
- En el **combate 1 contra 1 (duelo)**, la **vida** de la mascota es su **satisfacción global**
  (la media de sus 4 necesidades, social y clima): descuidada, empieza el duelo con menos vida,
  además de con menos daño, velocidad y confianza. El rival tiene siempre todas sus necesidades al
  máximo.
- **Pico y garras:** ya no son una necesidad, sino un estado **solo del duelo** que empieza siempre
  en **100** (`SHARP_FULL`). Durante los primeros **10 s** (la gracia) no pasan de 100; después
  siguen a **+5 por segundo**, y entra el **frenesí**: su daño se multiplica por afilado / 100 (×2
  a los 30 s), salvo si alguno de los que luchan lleva 3 habilidades equipadas: entonces no hay
  frenesí y no pasan de 100. Detalle en [reglas-de-combate.md](reglas-de-combate.md), sección 0.

**Cómo afecta el combate a los cuidados** (`CareRules.afterDuel`, solo en la partida normal):
- Cada mascota que ha luchado un **duelo** (también en la campaña y los entrenamientos) gasta
  **10 de energía** y **10 de aseo** (`PetNeedsBalance.DUEL_ENERGY_COST`, `DUEL_HYGIENE_COST`), se
  gane o se pierda.
- Si tenía el deseo **¡Quiero pelear!**, se cumple (+5 de ánimo, +2 de vínculo, +3 de oro).
- La ganadora gana **+1 de vínculo**.
- El **señuelo** gasta 5 de energía y da ánimo (abajo).

Los totales de cada stat, el rango por especie y el resto del combate están en
[reglas-de-combate.md](reglas-de-combate.md).

**El señuelo (minijuego)** (`DecoyRules`, `DecoyScreen`; compartido con reglas-de-cuidado.md y
reglas-de-combate.md). Juego de puntería con las habilidades equipadas, en la arena del duelo
(`DuelGame` con `DecoyRun`). Se abre con el botón del señuelo de la barra de acciones del bioma
(no con un polluelo ni dormida).
- **Antes de empezar** se eligen los **señuelos de la primera oleada** (1 a 10) y la **vida
  mínima** de cada uno (1, 2 o 3). Se recuerdan en la partida (`GameStateEntity.decoySettings`).
- **Oleadas** (`DecoyRules.wave`): primero sube la vida, de la mínima a 3, y luego un señuelo más
  (con 3 y mínima 2: 3 × 2, 3 × 3, 4 × 2, 4 × 3…). Sin final.
- Cada oleada dura **10 s**. Si se derriban todos, pausa de 1,5 s con el aviso de la siguiente. Si
  queda alguno, **huye** de la pantalla (1,2 s) y se acaba la partida.
- Tu mascota sale como al duelo (sus stats según sus cuidados; en el modo de pruebas, al máximo)
  con sus tres huecos: la automática dispara sola al señuelo más cercano, la manual se lanza
  tocando la pantalla y la pasiva actúa al chocar. **La confianza cuenta** (falla igual que en el duelo).
- Los señuelos vuelan como un rival (con los stats de tu mascota) pero **no atacan**. **Cada golpe
  les quita 1 de vida**, sea cual sea su daño, y tras un golpe no pierden otra en 0,3 s
  (`HIT_GRACE_SECONDS`), para que una ráfaga o una estela no lo derribe de una vez. Las quemaduras,
  sangrados y demás efectos que duran no les quitan vida. Sin frenesí.
- El señuelo se ve de madera según la vida que le queda: 1 madera clara, 2 pintado, 3 pintado con
  refuerzos de metal (`decoy_1..3.png`, `tools/decoy_sprites/generate_decoy.py`).
- **Al acabar**: derribados, oleada a la que se llegó y **récord** de la mascota
  (`PetEntity.decoyRecord`). En la partida normal da **+2 de ánimo por derribado** (sin pasar de
  100) y gasta **5 de energía** (`GameRules.finishDecoy`). Si pedía **practicar** y derriba al menos
  uno, cuenta como petición cumplida; y con **10 / 25 derribados** gana **+2 / +3 de vínculo**, una
  vez por mascota cada 4 h (`CareRules.finishDecoy`). No da oro ni experiencia. Es la forma de
  probar las habilidades equipadas (el libro no tiene botón para probarlas).

## 3. Especies y cría

### Especies

Toda mascota nace **polluelo** (come de todo, vive en cualquier bioma y no combate). A las
**10 comidas** crece a una especie adulta de su bioma cuya dieta incluya su comida favorita (la
que más veces ha comido); con empate, o si encajan varias, se sortea entre ellas; si ninguna de
su bioma la come, entre todas las del bioma. **El sorteo pesa la rareza** de cada especie
(sección 4; `SpeciesRarity.growthWeight`): común 100, poco común 50, rara 25, épica 10 y
legendaria 4. Así, entre una común y una legendaria que encajen, la común sale 25 veces más.

| Especie | Biomas | Dieta | Elemento | Rareza |
|---|---|---|---|---|
| Arrendajo | Bosque, coníferas | Frutos secos, semillas, insectos | Agua | ★★ |
| Cuervo | Pradera, bosque, tundra, costa | Carroña, semillas, insectos, gusanos, frutos secos | Sangre | ★ |
| Urraca | Pradera, tierras altas | Carroña, insectos, fruta | Tierra | ★★★ |
| Abejaruco | Prado, pradera, montaña | Insectos, néctar | Aire | ★★★★★ |
| Paloma blanca | Tierras altas, costa | Semillas | Luz | ★★★★★ |
| Cernícalo | Pradera, tierras altas, montaña, costa | Carroña, insectos | Fuego | ★★★ |
| Martín pescador | Pradera, prado, costa | Pescado, insectos, gusanos | Agua | ★★★ |
| Mochuelo | Pradera, tierras altas | Insectos, gusanos, carroña | Oscuridad | ★★★ |
| Golondrina | Pradera, prado, costa | Insectos | Electricidad | ★ |
| Lavandera | Pradera, prado, costa | Insectos, semillas | Aire | ★ |
| Abubilla | Pradera, prado, tierras altas | Insectos, gusanos | Tierra | ★★★★★ |
| Milano real | Pradera, tierras altas, montaña | Carroña, pescado | Sangre | ★★★★★ |
| Alcaudón | Pradera, prado, tierras altas | Insectos | Sangre | ★★★ |
| Gorrión | Pradera, prado, bosque, costa | Semillas, insectos | Tierra | ★ |
| Pájaro carpintero | Bosque, coníferas | Insectos, frutos secos | Electricidad | ★★★★★ |
| Mito | Bosque, coníferas | Insectos | Aire | ★★★ |
| Curruca | Prado, bosque, costa | Insectos, fruta | Oscuridad | ★★ |
| Petirrojo | Bosque, coníferas, prado | Insectos, gusanos, fruta | Fuego | ★ |
| Estrilda común | Prado, costa | Semillas | Fuego | ★★★★★ |
| Vencejo | Pradera, tierras altas, montaña, costa | Insectos | Electricidad | ★★★ |
| Jilguero | Pradera, prado, bosque | Semillas | Luz | ★ |
| Mosquitero | Bosque, prado, coníferas | Insectos | Luz | ★★ |
| Mirlo | Bosque, prado, pradera | Gusanos, fruta, insectos | Oscuridad | ★ |
| Flamenco | Costa | Pescado | Agua | ★★★★★ |
| Ánade real | Bosque, prado | Semillas, frutos secos, insectos | Agua | ★★★★ |
| Focha común | Prado, costa | Semillas, insectos | Agua | ★ |
| Gaviota reidora | Costa, tundra | Pescado, carroña, gusanos | Agua | ★ |
| Chotacabras | Prado, bosque, coníferas, tierras altas | Insectos | Oscuridad | ★★★★★ |
| Cárabo común | Bosque, coníferas | Carroña, gusanos, insectos | Oscuridad | ★★★★ |
| Garza bueyera | Pradera, prado, costa | Insectos, gusanos, pescado | Luz | ★★★ |

Todos los biomas se pueden jugar (sección 5), así que cada especie sale en los suyos.

Las comidas son semillas, frutos secos, fruta, insectos, gusanos, néctar, carroña y **pescado**
(este último lo comen el martín pescador, el milano real, el flamenco, la gaviota reidora y la garza bueyera).

Al cargar una partida, las adultas toman el elemento actual de su especie (el cuervo fue de
tierra, luego de oscuridad y ahora de sangre; la paloma blanca era de aire); si su habilidad equipada ya no es de su elemento, se
desequipa y vuelven a atacar con la básica.

Las especies retiradas (cardenal, pinzón, zorzal, petirrojo americano, ampelis, carbonero, colibrí y
chucao) se convierten al cargar una partida en una de estas del mismo elemento: cardenal y
pinzón en cernícalo, zorzal en arrendajo, petirrojo americano en urraca y el resto en abejaruco.

### Cría

- **Satisfacción global**: la media de **todas** las necesidades de la mascota (hambre,
  energía, ánimo, aseo, social y clima), en %. Se ve
  en el panel de la mascota.
- **Pareja**: dos adultos de la **misma especie** que viven en el **mismo bioma** (si hay más,
  se emparejan de dos en dos; los huevos y los polluelos no cuentan).
- **Una vez al día** (fecha local), la primera vez que **los dos** superan el **90 %** de
  satisfacción, tienen un **50 %** de probabilidad de poner un **huevo**. Salga o no, ese día ya
  no lo vuelven a intentar. Con el máximo de mascotas (**5**, sección 5) no se pone ningún huevo.
- El **huevo** aparece en el bioma de los padres con un nombre automático ("Cría 1", "Cría 2"…).
  No se puede seleccionar ni cuidar, y sus necesidades no corren hasta que nace. En su última
  hora se balancea.
- A las **8 horas** eclosiona en un **polluelo** con la **especie destinada** de sus padres:
  crecerá a esa especie (a las 10 comidas, como cualquier polluelo) coma lo que coma.
- Los huevos de la tienda siguen igual: sus polluelos crecen según la comida favorita.
- Todo esto ocurre también con la app cerrada (al volver se ponen al día eclosiones y crías).

## 4. Rareza (tier)

La **rareza** (de 1 a 5 estrellas) es **de cada especie**, no de cada mascota
(`PetSpecies.rarity`; tabla de la sección 3). Colorea el escudo de su nivel y se ve (con sus
estrellas) en su ficha. Decide **lo fácil que es conseguirla** al crecer un polluelo (sección 3)
y **qué plumas de colección** puede regalar (abajo).

| Estrellas | Rareza | Escudo |
|---|---|---|
| 1 | Común | Gris |
| 2 | Poco común | Verde |
| 3 | Raro | Azul |
| 4 | Épico | Morado |
| 5 | Legendario | Dorado |

- Dentro de cada elemento primario va de la más común a la más rara, con **una legendaria por
  elemento** (el mismo orden que siguen los jefes de la campaña: `CampaignCatalog.bossOrder`).
  En total: 9 comunes, 3 poco comunes, 8 raras, 2 épicas y 8 legendarias.
- **El polluelo** cuenta como común; el **huevo o polluelo de una pareja** muestra ya la rareza
  de la especie a la que crecerá.
- **Cría**: dos de la misma especie crían esa especie, así que su cría tiene su misma rareza.
- No hay tiradas al comprar huevos ni al criar.

**Plumas de colección (partida normal)** (`FeatherRules`, `GiftRules`; compartido con
reglas-de-cuidado.md y reglas-de-combate.md). Cada pluma da **1 punto de habilidad**
(`FeatherRules.POINTS_PER_FEATHER`), que se suma a los que dan los niveles y se gasta libremente
en el árbol de mejoras de cualquier habilidad. La rareza de la pluma ya solo es de colección.
- **Cómo llegan:** como **regalo** de una adulta con vínculo y bien cuidada (sección 1,
  "Regalos"): caen al suelo del bioma y se recogen con un toque.
- **La pluma:** de una especie y con una rareza **entre 1 y la de la especie**, al azar
  (`FeatherRules.drop`): las comunes solo dan plumas de 1 estrella; las legendarias, de 1 a 5.
- **La bolsa** (botón de la pluma, arriba a la izquierda del bioma): las plumas se **acumulan** por
  especie y rareza (`GameStateEntity.feathers`). Se toca una y se elige **qué mascota** la recibe:
  solo las adultas que tienen el **elemento de la pluma** (el primario de su especie) como
  primario o secundario; las demás salen apagadas, con el motivo. Al dársela gana **1 punto de
  habilidad** (`FeatherRules.give`, `FeatherResult.PointGained`) y se gasta la pluma.
- **El álbum** (en la bolsa, botón "Ver el álbum"): todas las especies, ordenadas por elemento y
  rareza, con una casilla por cada rareza de pluma que pueden dar (de 1 a la suya) y cuántas se
  han conseguido de cada una, aunque ya se hayan usado (`GameStateEntity.featherAlbum`); las que
  faltan salen apagadas. Arriba, "Casillas conseguidas X de Y".
- **Modo de pruebas:** la bolsa tiene botones para conseguir una pluma de cada rareza (de una
  especie al azar que pueda darla) y otro para que la mascota seleccionada deje una pluma de
  regalo en el suelo (para probar la recogida). No hay regalos solos.

## 5. Tienda y biomas

- Una partida nueva empieza con **30 de oro** (`FoodBalance.STARTING_GOLD`), para poder comprar
  comida hasta que el polluelo crezca y pueda luchar.
- El oro se gana en combate (**10 monedas** por duelo ganado y **5** por duelo perdido, un 50 %
  más con el equipo bien cuidado; ver la sección 2 y
  [reglas-de-combate.md](reglas-de-combate.md)), con los **deseos** cumplidos (+3) y con los
  **regalos** de monedas (5 a 10).
- **La comida cuesta oro** (partida normal; `FoodBalance`, `GameRules.foodPrice`): se paga al
  dejarla en el suelo. Las mejores sacian más y son más caras. **Valores provisionales**:

  | Comida | Precio | Sacia |
  |---|---|---|
  | Semillas, insectos | 1 | +20 |
  | Gusanos, fruta | 2 | +25 |
  | Frutos secos, carroña | 3 | +30 |
  | Pescado, néctar | 4 | +35 |
  | Manjar (solo de regalo) | Gratis | +40 |

  El selector de comida muestra el precio de cada una y, si hay manjares, cuántos quedan. En el
  modo de pruebas y en el reloj la comida es gratis. Falta una propuesta para equilibrar el coste
  de la comida con lo que se ingresa ([reglas-pendientes.md](reglas-pendientes.md)).
- **Sin forma de ganar oro:** si no tiene **ninguna adulta** (los polluelos no luchan) y no le
  alcanza el oro, las **comidas más baratas** (semillas e insectos) son **gratis**
  (`GameRules.foodPrice`, `canEarnGold`). Así nunca se queda atascado con un polluelo y sin oro.
- Con el oro: un **huevo** cuesta **10** (el primero es gratis, y también **si no queda ninguna
  mascota**, ni huevos: quien las libera todas sin oro puede volver a empezar; `GameRules.eggPrice`). Se compra con el **botón del
  huevo** (arriba a la izquierda, junto al engranaje) o tocando el contador de oro:
  directamente, y nace en el **bioma actual**.
- **Máximo de mascotas: 5** (`GameRules.MAX_PETS`; huevos y polluelos incluidos). Con 5, al
  intentar comprar un huevo sale el aviso de que has llegado a la capacidad máxima y necesitas
  liberar a alguna para hacer sitio; tampoco se crían huevos nuevos.
- **Biomas**: **todos se pueden jugar**. La pradera viene gratis y cada uno de los demás cuesta
  **20** de oro. El **botón de biomas** (arriba a la izquierda, junto al huevo) abre el menú de
  huevos y biomas por la pestaña de biomas: tocar uno comprado viaja a él y uno sin comprar lo
  compra y viaja (si no alcanza el oro, avisa de lo que falta). Cada mascota sigue viviendo en su
  bioma; los huevos nacen en el bioma en que se está, y el polluelo crece a una especie de ese
  bioma (sección 3).

## 6. Pantalla del reloj (una sola mascota)

Ya **no hay modo cuidado** (la pantalla de detalle de una mascota): en el móvil y el escritorio
todo se hace desde el **bioma**. Las habilidades de la mascota seleccionada se abren con el
**libro**, solo, abajo a la derecha. Abajo a la izquierda, los **cuidados** (alimentar, dormir y
limpiar) van juntos en una tarjeta y, debajo, más grande para que destaque, el botón de
**combatir** (dos espadas cruzadas sobre un escudo). Arriba a la izquierda: engranaje, huevo,
monedas y el nivel de la mascota seleccionada.

En el flavor de **reloj** hay una sola pantalla (`WatchScreen`): el **bioma con una sola
mascota visible**, la seleccionada, sin ampliar el fondo (a la resolución de su hoja, para que no
se pixele) y a **30 fotogramas por segundo**. Sus necesidades y stats son los de la mascota.

- **Arriba, en el centro:** el engranaje de opciones, un **desplegable para cambiar de mascota**
  (muestra la seleccionada; al tocarlo lista las del bioma con su nombre y tocar una la
  selecciona) y el panel desplegable de estados (plegado es solo una flecha).
- **Abajo, en fila:** alimentar, limpiar, dormir/despertar y el libro de habilidades. La comida y
  el agua se llevan en la mano como en el bioma. La comida es **gratis** (en el reloj no se gana
  oro). Los **bocadillos** de las peticiones y deseos salen igual que en el bioma.
- **Movimiento:** se posa y vuela algo al fondo (profundidad 0,45–0,85), para que la fila de
  botones no le tape las patas, y al volar no sube por encima de la fila de arriba. En el reloj
  redondo no se acerca a las esquinas (se quedarían fuera de la esfera). No se dibuja su nombre
  encima: ya sale en el panel.
- **Lo que no hay:** combate, exploración, cambio de bioma ni el botón de liberar.
- **Sin mascotas en el bioma:** se puede comprar un huevo desde ahí mismo (el primero es gratis).

Las reglas de necesidades, cría y rareza son las mismas en el reloj y en el bioma. En el reloj no
se ven los regalos del suelo (se recogen en el móvil) y no se pueden cumplir la petición de
practicar ni el deseo de pelear (no hay señuelo ni combate).

## 7. Ciclo del día (hora local)

Cuatro franjas de 6 horas. Cada una cambia el aspecto del **cielo** con un filtro (una matriz
de color y un degradado); el fondo, el suelo y los pájaros conservan siempre sus colores. El
cambio entre franjas es gradual.

| Momento | Horas | Aspecto | Mascotas |
|---|---|---|---|
| Noche | 0:00–6:00 | Cielo oscuro y azulado | Duermen las diurnas (y las crepusculares de 1:00 a 4:00) |
| Mañana | 6:00–12:00 | El alba: cielo rosa coral | Todas despiertas |
| Mediodía | 12:00–18:00 | El cielo tal cual | Duermen las nocturnas (y las crepusculares de 13:00 a 16:00) |
| Tarde | 18:00–24:00 | Cielo de atardecer anaranjado | Todas despiertas |

Quién duerme y cuándo lo dice el horario de sueño de cada especie (sección 1); el momento del día
solo cambia el cielo.

Con la app cerrada, al volver se simula lo ocurrido minuto a minuto (sabiendo la hora de cada
momento, y con ella quién dormía), con un máximo de 7 días.

## 8. Interferencias conocidas (pendientes de equilibrar)

1. Como todas viven a la vez, cuantas más mascotas, más trabajo de cuidado: una mascota
   olvidada en otro bioma sigue pasando hambre (y pierde vínculo si se descuida).
2. Entre "tener hambre" (< 75) y alimentar (+20 a +35) el margen es estrecho: una recién nacida
   (80) siempre empieza "sin hambre". La petición de hambre sale por debajo de 50.
3. *(Compartida)* La energía solo baja combatiendo (−10 por duelo), con el señuelo (−5) o
   despierta en su horario de sueño: quien no lucha casi nunca pide dormir. Una siesta la llena en
   30 min y, mientras, la mascota no puede luchar. El sueño por especie y la siesta en tiempo real están pendientes.
4. *(Compartida)* El clima siempre vale 100: un tercio de la velocidad no se puede perder.
5. **Coste de la comida frente a los ingresos:** los precios son provisionales y no están
   equilibrados con lo que se gana (duelos, deseos, regalos). Una mascota pierde unos 163 de
   hambre al día (18 h despierta a −8/h y 6 h dormida al 40 %): unas 8 semillas (8 de oro) o 4,7
   pescados (19 de oro) al día, frente a 10-15 de oro por duelo ganado.
6. En el **reloj** la petición de practicar (ánimo bajo) no se puede cumplir: hay que jugar al
   señuelo en el móvil.
7. Los **deseos** de pelear y de antojo especial se suman al trabajo de cuidado; con varias
   mascotas pueden salir muchos a la vez (hasta 3 al día cada una).
