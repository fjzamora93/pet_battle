# Reglas de cuidado de la mascota

Este documento recoge las reglas de **cuidado** de la mascota (necesidades, cría, rareza,
tienda, pantalla del reloj y ciclo del día) **tal y como están implementadas** en el código. Cada vez que cambie
una regla o un valor de balance, hay que actualizarlo aquí (ver CLAUDE.md). Las reglas del
combate están en [reglas-de-combate.md](reglas-de-combate.md). Lo que comparten los dos
sistemas (cómo los cuidados afectan a los stats de combate y cómo el combate desgasta las
necesidades) está en ambos documentos.

Última actualización: 2026-12-20 (cada pluma de colección da 1 punto de habilidad en vez de desbloquear mejoras; el pato mandarín pasa a ser el ánade real, con las mismas reglas; nombre por defecto: el nombre común de la especie; rareza en estrellas al elegir especie en el modo de pruebas; minijuego del señuelo, sección 2; las plumas regaladas caen al suelo del bioma y se quedan hasta que se recogen; mejoras sin árbol, con Tamaño y Enfriamiento en todas; las plumas de 1★ también mejoran la pasiva 1; regalos: las mascotas bien cuidadas regalan plumas de colección de su especie, con una bolsa para dárselas a una mascota y desbloquear mejoras; quitado el modo defensa: el combate ya no desgasta necesidades ni hay reserva; modo de pruebas: no se gana experiencia, el nivel se sube y baja a mano en el panel de la mascota; rareza por especie, ya no al azar por mascota, y el polluelo crece con más probabilidad a las comunes; todos los biomas se pueden comprar y visitar, con un botón de biomas arriba a la izquierda; bien cuidada: +50 % de oro en el duelo y experiencia proporcional al cuidado; modo de pruebas: al comprar un huevo se elige su especie, y las adultas salen ya crecidas; 3 especies nuevas: chotacabras, cárabo común y garza bueyera; 16 especies nuevas: milano real, alcaudón, gorrión, pájaro carpintero, mito, curruca, petirrojo, estrilda común, vencejo, jilguero, mosquitero, mirlo, flamenco, pato mandarín, focha común y gaviota reidora; comida nueva: pescado). 2026-12-19 (sin frenesí si alguno de los que luchan lleva 3 habilidades equipadas; pantalla principal: cuidados juntos en una tarjeta, botón de combatir más grande con espadas sobre escudo, huevo junto al engranaje y el libro solo abajo a la derecha). 2026-12-15 (modo de pruebas: necesidades siempre al máximo).

Fuentes en el código:
- Necesidades de la mascota: `shared_features/pet_status/domain/PetNeedsBalance.kt`,
  `PetNeedsRules.kt`, `PetDerivedNeeds.kt`, `entities/PetNeedsEntity.kt`.
- Efecto en el combate: `shared_features/pet_combat/domain/PetCombatStatsRules.kt`
  (`PetCombatBalance`).
- Economía: `shared_features/pet_status/domain/GameRules.kt`.
- Ciclo del día: `core/time/DayCycle.kt`.

---

## 1. Necesidades de la mascota

Su mantenimiento. Todas van de 0 a 100. **El tiempo es absoluto y común**: todas las
mascotas viven en tiempo real a la vez, estén seleccionadas o no y en cualquier bioma (y
también mientras la app está cerrada).

### Resumen: qué mueve cada necesidad
| Necesidad | Grupo | Baja con el tiempo | Mejora con | Empeora con | Stat de combate (por punto que falta) |
|---|---|---|---|---|---|
| Hambre (saciedad) | — | −18/h | Comida de su dieta: +25 | El tiempo | Daño: −0,33 % |
| Descanso (energía) | — | −4/h despierta | Dormir o la noche: de 0 a 100 en ~10 s | El tiempo | Velocidad: −0,5 % (a 0: la mitad) |
| Diversión | — | −12/h (+50% por cada necesidad básica descuidada) | Interacción directa (mimos): +10 por toque | El tiempo | Confianza: −0,5 puntos |
| Higiene | **Salud** | −8/h | Ducha: +45 cada 0,5 s | El tiempo | Confianza: −0,5 puntos |
| Plumaje | **Salud** | −3/h | Ducha: +20 cada 0,5 s | El tiempo | Daño: −0,33 % |
| Pico y garras | **Salud** | −6/h | Ducha: +15 cada 0,5 s | El tiempo | Daño: −0,33 % |
| Social | **Ambientales** | No (se calcula) | Otra de su especie en el bioma: 100 · solo otras especies: 50 | Estar sola: 0 | Ninguno (no influye en el combate; sí en la satisfacción) |
| Clima | **Ambientales** | No (se calcula) | — | — (siempre 100, pendiente de reglas) | Velocidad: −0,33 % |

Los porcentajes son sobre el **total** del stat (ver la sección 2).

Las **ambientales** no dependen de la interacción del jugador y no se guardan.

### Reglas de detalle
- **Modo de pruebas** (ver [reglas-de-combate.md](reglas-de-combate.md), sección 1): todas las
  mascotas tienen **siempre** sus necesidades al **máximo** (hambre, descanso, diversión, higiene,
  plumaje y pico y garras a 100), también en el modo cuidado: cada vez que cambia la partida se
  vuelven a poner a 100 (`GameRules.withTestNeeds`, desde `PetController`). Dormir no se toca.
  Así sus stats de combate están siempre a tope. En la partida normal todo funciona como se
  describe aquí.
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
- **Descansando** (dormida o de noche) todo lo que baja con el tiempo baja al **40%**, y el
  descanso se recupera en vez de bajar.
- **Descuido**: hambre, descanso o higiene por debajo de **20** cuentan como descuidadas;
  cada una hace que la diversión baje un 50% más rápido.
- **Dar de comer**: se elige una comida y se deja en el suelo del bioma tocando la escena (se
  pueden dejar varias). Van a por ella **todas las mascotas despiertas que tengan esa comida en
  su dieta**, tengan hambre o no: cada una vuela a la más cercana que quiera. **Se la queda la
  primera que llega** (aunque esté llena) y las demás desisten. Si nadie se la come, desaparece
  a los **10 segundos**. La comida dejada no se guarda en la partida y se pierde al cambiar de
  bioma.
- **Qué le hace la comida** (quien la come siempre se la come):
  - de su dieta: sacia +25 (tenga hambre o no; con saciedad < 75 cuenta como "con hambre",
    solo cambia el mensaje);
  - fuera de su dieta: no sacia ni hace nada más;
  - **comer no ensucia**;
  - el polluelo come de todo (nunca hay comida ajena para él);
  - como solo van a por comida de su dieta, dejándola en el suelo nunca comen comida ajena;
    pero sí pueden **comer sin hambre** (se la queda quien llegue antes).
- **Limpiar (ducha)**: con el agua en la mano se **mantiene pulsada** la mascota que se quiere
  duchar (cualquiera del bioma, no solo la seleccionada). Mientras dura le caen gotas, se queda
  quieta y se va limpiando: cada **0,5 s** de ducha equivalen a un lavado completo (higiene +45,
  plumaje +20, pico y garras +15), repartido de forma continua. Al soltar se para. Mejora a la
  vez las tres; se puede si a cualquiera de ellas le falta algo.
- **Dormida** no come, no se limpia ni se deja mimar. **No se despierta sola**: sigue dormida
  aunque ya tenga el descanso lleno, hasta que se la despierta con el botón o se elige otra
  acción con ella (alimentar, limpiar o, en el bioma, defender), que la despierta
  automáticamente. Es igual en el bioma y en el reloj. De noche descansa pero sigue
  despierta (se puede interactuar).

### En el panel de la mascota
Plegado solo muestra su nombre. Al desplegarlo aparece su especie y todo lo demás: la
pestaña **Necesidades**
(hambre, descanso y diversión; **Salud**: higiene, plumaje, pico y garras; y, al
final, **Ambientales**: social y clima), la pestaña **Combate**, el botón **i** y el botón
de liberarla. En la pestaña **Necesidades**, el botón **i** explica qué sube y qué baja cada
necesidad.

La **insignia de nivel** (arriba, en el centro) abre la ficha de la mascota: su **elemento
primario** y sus **elementos secundarios** (ya no hay "tipo"), su habilidad, dónde vive y qué
come. Los biomas en los que podría vivir no se muestran de momento (siguen en `PetSpecies.biomes`).

## 2. Cuidados y combate (compartido con reglas-de-combate.md)

**Cómo afectan los cuidados al combate.** Cada mascota tiene cuatro stats de combate. Daño,
velocidad y confianza rinden su **total** (según el nivel) menos lo que restan sus
necesidades (todas al 100% = rinde el total). El rango es fijo por especie. En el **modo de
pruebas** las necesidades están siempre al máximo, así que sus stats están siempre a tope (y en
el duelo sale con vida 100).

| Stat de combate | Necesidades que lo suben o bajan | Por cada punto que le falta a una de ellas |
|---|---|---|
| **Daño** (por golpe) | Hambre (saciedad), plumaje, pico y garras | **−0,33 %** del daño total (−0,004 × nivel de daño; nivel 0: −0,0033) |
| **Velocidad** (ataques/s) | Descanso (energía), clima | Descanso: **−0,5 %** (−0,0071 ataques/s). Clima: **−0,33 %** (−0,0048 ataques/s). Sin corte: con descanso a 0, la **mitad** |
| **Confianza** (% de acierto) | Diversión, higiene (la social no cuenta) | **−0,5 puntos** de acierto |
| **Rango** (alcance) | — (no depende de las necesidades) | — |

**Cómo se calcula (daño y confianza):** actual = total × la media de sus necesidades
(daño: (hambre + plumaje + pico y garras) / 300; confianza: (diversión + higiene) / 200). El
efecto es **lineal**: cada punto que falta quita **1/3 de punto porcentual** del daño y **medio
punto** de confianza, sea cual sea la necesidad y su nivel.

**Cómo se calcula (velocidad):** actual = total × (1 − 0,5 × lo que falta de descanso −
⅓ × lo que falta de clima), con lo que falta como fracción (0 = llena, 1 = a cero) y sin
bajar de 0. Cada punto que falta de descanso quita **0,5 %**; de clima, **0,33 %**. Con
descanso a 0 (y el clima lleno) ataca a la **mitad**; no hay corte.
- Hambre a 70 (faltan 30) y lo demás lleno → daño al **90 %**. Con nivel 5 (total 6):
  6 × 270 / 300 = **5,4**.
- Las tres necesidades del daño a 50 → al **50 %**; las dos de la confianza a 50 → **50**.
- Descanso a 50 → velocidad al **75 %**.
- Una necesidad del daño entera a 0 → pierde **un tercio**; una de la confianza, **la mitad**;
  el descanso a 0, **la mitad** de la velocidad.
- La **socialización no influye en el combate** (sigue contando para la satisfacción global,
  es decir, para la cría y para la vida con la que empieza el duelo).

- **Sin energía no se agota**: sigue atacando, a la mitad de velocidad (si el clima está lleno).
- El **clima** vale siempre 100 (pendiente de reglas).
- **Bien cuidada** (`PetCare`): sus necesidades que dependen del jugador (hambre, descanso,
  diversión, higiene, plumaje y pico y garras; no social ni clima) **todas por encima de 70**. Si
  todo el equipo que entra a un duelo lo está, el duelo da un **50 % más de oro** (10 → 15,
  5 → 8). Solo en la partida normal.
- **Experiencia según el cuidado:** la experiencia del duelo se multiplica por **1,5 × el nivel
  de cuidado** de la ganadora (la media de esas necesidades, de 0 a 1): con todo lleno, × 1,5; a
  la mitad, × 0,75; sin cuidar, nada (`PetCare.xpFor`). Los puntos de habilidad se ganan al subir
  de nivel, así que cuidar también acelera las mejoras.
- **Regalos:** una adulta bien cuidada regala de vez en cuando **plumas de colección** de su
  especie, que dan puntos de habilidad para las mejoras de combate (detalle en la sección 4).
- En el **combate 1 contra 1 (duelo)**, la **vida** de la mascota es su **satisfacción global**
  (la media de todas sus necesidades): descuidada, empieza el duelo con menos vida, además de
  con menos daño, velocidad y confianza. El rival tiene siempre todas sus necesidades al máximo.
- En el **duelo**, el **pico y las garras** se afilan solos: durante los
  primeros **10 s** (la gracia), **+10 por segundo**, no pasan de 100, así que el que venía con el pico gastado recupera
  el daño que le faltaba por eso (a 0, llega justo a 100 a los 10 s). Después siguen por encima de
  100, a **+5 por segundo**, y entra el **frenesí**: su daño se multiplica por afilado / 100 (×2 a los 30 s), salvo si alguno de los que luchan
  lleva 3 habilidades equipadas: entonces no hay frenesí y no pasan de 100. Detalle en
  [reglas-de-combate.md](reglas-de-combate.md), sección 0.

**Cómo afecta el combate a los cuidados:** el **duelo** no las toca (el afilado del pico y las
garras solo dura el duelo: al salir, la necesidad está como entró). El combate no desgasta
ninguna necesidad.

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
  100) y gasta **5 de energía** (`GameRules.finishDecoy`). No da oro ni experiencia.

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
  descanso, diversión, higiene, plumaje, pico y garras, social y clima), en %. Se ve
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
- **Cómo llegan (provisional, hasta el vínculo):** cada 8 h, cada adulta de la partida normal tira
  un dado; si en ese momento está **bien cuidada**, con un **30 %** regala una pluma de su especie
  (`GiftRules.ROLL_INTERVAL_MS`, `GIFT_CHANCE`, `PetEntity.lastGiftRollAt`). La pluma **cae al
  suelo de su bioma** (con un brillo dorado que late) y se queda ahí **hasta que se recoge** con un
  toque; no desaparece sola (`GameStateEntity.groundFeathers`). Al recogerla sale el aviso
  ("¡X te ha regalado una pluma de…!") y pasa a la bolsa. La primera tirada solo pone en marcha el reloj.
- **La pluma:** de una especie y con una rareza **entre 1 y la de la especie**, al azar
  (`FeatherRules.drop`): las comunes solo dan plumas de 1 estrella; las legendarias, de 1 a 5.
- **La bolsa** (botón de la pluma, arriba a la izquierda del bioma): las plumas se **acumulan** por
  especie y rareza (`GameStateEntity.feathers`). Se toca una y se elige **qué mascota** la recibe:
  solo las adultas que tienen el **elemento de la pluma** (el primario de su especie) como
  primario o secundario; las demás salen apagadas, con el motivo. Al dársela gana **1 punto de
  habilidad** (`FeatherRules.give`, `FeatherResult.PointGained`) y se gasta la pluma.
- **Modo de pruebas:** la bolsa tiene botones para conseguir una pluma de cada rareza (de una
  especie al azar que pueda darla) y otro para que la mascota seleccionada deje una pluma de
  regalo en el suelo (para probar la recogida). No hay regalos solos.

## 5. Tienda y biomas

- El oro se gana en combate (**10 monedas** por duelo ganado y **5** por duelo perdido, un 50 %
  más con el equipo bien cuidado; ver la sección 2 y
  [reglas-de-combate.md](reglas-de-combate.md)).
- Con el oro: un **huevo** cuesta **10** (el primero es gratis). Se compra con el **botón del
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
  el agua se llevan en la mano como en el bioma; tocar a la mascota la mima.
- **Movimiento:** se posa y vuela algo al fondo (profundidad 0,45–0,85), para que la fila de
  botones no le tape las patas, y al volar no sube por encima de la fila de arriba. En el reloj
  redondo no se acerca a las esquinas (se quedarían fuera de la esfera). No se dibuja su nombre
  encima: ya sale en el panel.
- **Lo que no hay:** combate, exploración, cambio de bioma ni el botón de liberar.
- **Sin mascotas en el bioma:** se puede comprar un huevo desde ahí mismo (el primero es gratis).

Las reglas de necesidades, cría, rareza y economía son las mismas en el reloj y en el bioma.

## 7. Ciclo del día (hora local)

Cuatro franjas de 6 horas. Cada una cambia el aspecto del **cielo** con un filtro (una matriz
de color y un degradado); el fondo, el suelo y los pájaros conservan siempre sus colores. El
cambio entre franjas es gradual.

| Momento | Horas | Aspecto | Mascotas |
|---|---|---|---|
| Noche | 0:00–6:00 | Cielo oscuro y azulado | **Descansan** sin dormirse (recuperan descanso, todo baja al 40%); se puede seguir interactuando con ellas |
| Mañana | 6:00–12:00 | El alba: cielo rosa coral | Activas |
| Mediodía | 12:00–18:00 | El cielo tal cual | Activas |
| Tarde | 18:00–24:00 | Cielo de atardecer anaranjado | Activas |

Dormir a una mascota a mano solo cambia su animación (y la hace descansar); dormida no come,
no se limpia ni se deja mimar, y no se despierta sola (ni siquiera con el descanso lleno): solo
al despertarla o al elegir otra acción con ella.

Con la app cerrada, al volver se simula lo ocurrido minuto a minuto (sabiendo qué horas
fueron de noche), con un máximo de 7 días.

## 8. Interferencias conocidas (pendientes de equilibrar)

1. Como todas viven a la vez, cuantas más mascotas, más trabajo de cuidado: una mascota
   olvidada en otro bioma sigue pasando hambre.
2. El hambre es lo que más aprieta: de 80 a descuidada en unas 3 h despierta.
3. Entre "tener hambre" (< 75) y alimentar (+25) el margen es estrecho: con 76 ya cuenta como
   comer sin hambre. Una mascota recién nacida (80) siempre empieza "sin hambre".
4. *(Compartida)* El descanso se rellena casi al instante (10 s durmiendo, o al llegar la
   noche): pese a que ahora baja con el tiempo (−4/h), sigue siendo fácil de mantener.
5. *(Compartida)* El clima siempre vale 100: un tercio de la velocidad no se puede perder.
