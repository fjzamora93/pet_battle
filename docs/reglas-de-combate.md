# Reglas del sistema de combate

Este documento recoge las reglas del **combate** **tal y como están implementadas** en el
código. Cada vez que cambie una regla o un valor de balance, hay que actualizarlo aquí (ver
CLAUDE.md). Las reglas de cuidado de la mascota (necesidades, cría, rareza, tienda, ciclo del
día) están en [reglas-de-cuidado.md](reglas-de-cuidado.md). Lo que comparten los dos
sistemas (cómo los cuidados afectan a los stats de combate y cómo el combate desgasta las
necesidades) está en ambos documentos.

Última actualización: 2026-11-30.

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
combaten: con uno seleccionado, el botón solo avisa de que aún no sabe luchar. También se entra
desde el **detalle de la mascota** (modo cuidado, el botón de las espadas encima del de
habilidades; no en el reloj). Al salir del duelo se vuelve a la pantalla desde la que se entró.

**Los luchadores** (se fijan al empezar; lo que cambie después en la partida no les afecta):

| | Tu mascota | El rival |
|---|---|---|
| Especie | La suya | Una al azar de las **adultas** (todas tienen hoja de frames); puede repetir la tuya |
| Nivel | El suyo | **El mismo** que tu mascota |
| Habilidades | Sus **equipadas** (hasta 3), por turnos; sin ninguna, la básica de su elemento | **3 distintas al azar de una misma fila** de la cuadrícula (de cualquier elemento), por turnos |
| Stats de combate | Los de **ahora**, con lo que le resten sus necesidades (sección 3) | Al **máximo**: todas sus necesidades a 100 (social incluida) |
| Vida inicial | Su **satisfacción global** (0..100) | **100** |

**Desarrollo** (automático: el jugador solo mira):
- La arena es la pantalla entera, con el fondo del bioma de tu mascota. Mide **900** unidades de
  alto y su ancho sigue la proporción de la pantalla.
- Los dos pájaros **vuelan siempre** en línea recta y **rebotan** en los bordes. En cada rebote
  su velocidad se multiplica por un valor al azar entre **0,75 y 1,3** (sube o baja), siempre
  entre **170 y 400** unidades/s, y la dirección se desvía hasta **±0,3 rad** (sin quedarse casi
  horizontal o vertical). Salen hacia el centro en una diagonal al azar.
- Cada uno **dispara su habilidad** en línea recta, a **600** unidades/s, hacia **donde está el
  otro en ese momento**: como el otro sigue volando, se puede esquivar. El proyectil golpea si
  pasa a menos de **50** unidades del centro del rival; si sale de la pantalla, se pierde.
- **Cada cuánto dispara:** su intervalo de defensa (1 / velocidad de ataque) × **1,5**; el primer
  disparo, a los **1–1,6 s**. Sin velocidad de ataque (agotado) no dispararía (hoy no ocurre:
  la velocidad nunca baja de 0).
- **Puntería:** la confianza desvía el disparo al azar hasta **±0,35 rad × (1 − confianza/100)**:
  con 100 de confianza apunta perfecto.
- **Daño de un golpe:** **12 × daño / daño máximo**. Como los dos tienen el mismo nivel, lo
  único que cuenta es cuánto le restan las necesidades (el rival, nada).
- **Habilidades:** cada uno ataca con las suyas **por turnos** (cada ataque, la siguiente).
- **Efecto de la habilidad** (el de su elemento, como en defensa): **tierra**, el daño de una
  vez; **agua**, el daño y vuela a la mitad de velocidad 2 s; **aire**, el daño y un empujón de
  **90** unidades (30 × 3) en la dirección del proyectil; **fuego**, sin daño instantáneo:
  **1,2 × el daño** repartido en 3 s (otra quemadura la renueva).
- **Habilidades especiales** (columna 5): en lugar de disparar, cada "ataque" (al mismo ritmo
  que los disparos) hace lo de su habilidad. "Un golpe" es el daño de arriba (12 × daño / daño
  máximo); las distancias se miden en lados de pájaro (~150 unidades en una pantalla normal).
  - **Purgatorio (fuego):** si no tiene ya uno, crea unas llamas en su posición, hacia el
    rival. Rebotan en los bordes a **la mitad de la velocidad actual del pájaro** y duran
    **15 s**; mientras duran, sus ataques no hacen nada (**solo un purgatorio a la vez**). Si
    tocan al rival (radio **0,55** lados), le aplican la quemadura del fuego con **2,5 golpes**
    (o sea, 2,5 × 1,2 = 3 golpes repartidos en 3 s), como mucho una vez cada **0,5 s**.
  - **Toque helado (agua):** empieza con **2 virotes** girando a su alrededor (a **1,1** lados
    del centro, a 3 rad/s). El virote que toca al rival le hace **1,4 golpes** y lo **congela**:
    no se mueve ni ataca durante **0,6 s + 0,3 s por cada toque helado que ya hubiera
    recibido** en el duelo (máximo **3 s**). El virote se gasta y cada ataque repone uno.
  - **Lluvia de meteoros (tierra):** si no está activa, la activa **8 s**. Mientras dura cae un
    meteorito en un punto al azar de la arena cada intervalo de ataque / **3** (el primero,
    enseguida). Cada uno tarda **0,6 s** en caer (se ve su sombra y el aro de lo que alcanza) y
    hace **1,4 golpes** al rival si está a menos de **1** lado del punto. A tu pájaro no le hace
    nada.
  - **Relámpago en cadena (aire):** dispara un orbe como un proyectil normal, pero al llegar a
    un borde de la pantalla **rebota** (hasta **3 veces**; después se pierde por el borde). En
    cada rebote deja un nodo y un **relámpago** entre ese nodo y el anterior (el primero, desde
    donde salió), que dura **0,6 s**. El orbe hace **0,35 golpes** y cada relámpago **0,12
    golpes**; cada uno golpea una sola vez, y cada golpe **paraliza** al rival **0,2 s**.
  - Todas sus métricas (tiempos, tamaños, daño) y lo simulado están en la tabla de abajo.
- **Oscuridad y luz:** cada pájaro tiene en el duelo su **confianza** (empieza en la de sus stats;
  decide la puntería), un **daño extra** (empieza en 0) y su **velocidad de ataque** (empieza en
  la de sus stats). La oscuridad baja la confianza del rival y la luz su velocidad de ataque,
  **para siempre** (durante el duelo) y **acumulándose**. La velocidad nunca baja del **30 %**
  de la inicial. Al perder confianza / velocidad se le ve 1 s la capa de su elemento encima.
  - **Orbe oscuro, Pesadilla** (y la básica, Sombra): disparos normales; cada golpe, el daño y
    **−3 de confianza**. **Destello, Lanza de luz** (y Resplandor): el daño y **−3 %** de
    velocidad de ataque.
  - **Drenar / Aura sagrada:** un halo alrededor del pájaro (sus ataques no disparan). Si el
    rival lo toca, como mucho una vez por intervalo de ataque: **1 golpe** y le roba **6 de
    confianza** / **5 % de velocidad**. Lo robado se suma a lo suyo hasta su máximo; lo que no
    cabe se convierte en **daño extra para siempre** (+1 % por punto de confianza) / **cura**
    (1 de vida por cada 1 %, sin pasar de su vida inicial).
  - **Tinieblas / Juicio:** cada ataque cubre la zona donde está el rival (círculo de 1 lado de
    radio, **4 s**). Mientras está dentro pierde **4 de confianza/s** / **4 % de velocidad/s** y
    **0,3 golpes/s** de vida (esto último lo añadí para que un duelo con zonas pueda acabar).
  - **Clonación oscura:** si no tiene una, crea una copia negra que rebota por los bordes a su
    misma velocidad, **15 s** como máximo; **solo una**. Si toca al rival (a 0,6 lados):
    **1 golpe**, le roba confianza como Drenar y desaparece.
  - **Prisma:** si no tiene uno, lo levanta (**15 s** como máximo, **3 devoluciones**); con el
    prisma en pie dispara normal (con el efecto de la luz). Los **disparos normales** del rival
    que llegan a 0,75 lados se devuelven hacia él como si fueran suyos (con su efecto). No
    devuelve lo de las especiales (llamas, virotes, meteoritos, relámpagos, copias...).

### Métricas de las habilidades especiales (duelo)

Valores actuales, **pendientes de probar en juego** (los primeros números de daño y tamaño
salen de simulaciones, no de partidas). Referencias para leerlos:
- **1 golpe** = 12 de vida × daño / daño máximo (`DuelBalance.HIT_DAMAGE`); la vida máxima es 100.
- **1 lado** = el lado del pájaro en la arena: ~**150 unidades** en una pantalla de 1080 px de
  alto (hasta 250 en pantallas pequeñas). La arena mide 900 unidades de alto.
- **Radio de golpe del pájaro** = 1/3 de lado (~50 u). Un proyectil normal va a 600 u/s.
- **Intervalo de ataque** = 1 / velocidad de ataque × 1,5 (con 1,4 ataques/s: **~1,07 s**).

Dónde se cambia cada valor: `SpecialSkillEntity.kt` (los de la habilidad, por defecto de cada
clase) y `DuelBalance.kt` (los del duelo).

| Habilidad | Métrica | Valor | Constante |
|---|---|---|---|
| **Purgatorio** | Duración | **15 s** | `PurgatorySkill.seconds` |
| | Velocidad | **0,5 ×** la del pájaro (170–400 u/s → 85–200 u/s) | `PurgatorySkill.speedFactor` |
| | Cuántos a la vez | **1** (mientras dura, los ataques no hacen nada) | (regla) |
| | Radio de contacto | **0,55 lados** (~83 u); se dibuja a 1,3 lados | `PURGATORY_RADIUS_FRACTION` |
| | Daño por toque | Quemadura de **2,5 golpes × 1,2 = 3 golpes** (36 de vida) en 3 s | `PURGATORY_DAMAGE_FACTOR` |
| | Recarga entre toques | **0,5 s** | `PurgatorySkill.hitCooldown` |
| **Toque helado** | Virotes | **2** (empieza con ellos; cada ataque repone uno gastado) | `FrostTouchSkill.bolts` |
| | Órbita | a **1,1 lados** del centro (~165 u), **3 rad/s** (una vuelta cada ~2,1 s) | `ICE_BOLT_ORBIT_FRACTION`, `ICE_BOLT_ANGULAR_SPEED` |
| | Radio del virote | **0,12 lados** (~18 u) + el radio de golpe del rival | `ICE_BOLT_RADIUS_FRACTION` |
| | Daño por toque | **1,4 golpes** (~17 de vida) | `ICE_BOLT_DAMAGE_FACTOR` |
| | Congelación | **0,6 s + 0,3 s** por toque ya recibido, máx. **3 s** (0,6 → 0,9 → 1,2 …) | `FrostTouchSkill.freezeSeconds`, `freezePerStack`, `maxFreezeSeconds` |
| **Lluvia de meteoros** | Duración de la lluvia | **8 s** (se reactiva en el siguiente ataque) | `MeteorShowerSkill.seconds` |
| | Ritmo | **3 ×** la velocidad de ataque: uno cada ~0,36 s (~22 por lluvia) | `MeteorShowerSkill.rateMultiplier` |
| | Tiempo de caída | **0,6 s** (con sombra y aro de alcance) | `METEOR_FALL_SECONDS` |
| | Radio del golpe | **1 lado** (~150 u) desde el punto de caída | `METEOR_BLAST_FRACTION` |
| | Daño | **1,4 golpes** (~17 de vida); a tu pájaro no le afecta | `METEOR_DAMAGE_FACTOR` |
| **Relámpago en cadena** | Velocidad del orbe | **600 u/s** (la de un proyectil) | `PROJECTILE_SPEED` |
| | Rebotes | **3** (luego se pierde por el borde) | `ChainLightningSkill.bounces` |
| | Duración de cada relámpago | **0,6 s** | `ChainLightningSkill.lineSeconds` |
| | Daño del orbe | **0,35 golpes** (~4 de vida), una vez | `CHAIN_BOLT_DAMAGE_FACTOR` |
| | Daño de cada relámpago | **0,12 golpes** (~1,4 de vida), una vez cada uno | `CHAIN_LINE_DAMAGE_FACTOR` |
| | Parálisis por golpe | **0,2 s** | `ChainLightningSkill.stunSeconds` |

### Métricas de oscuridad y luz (duelo)

Valores iniciales, **sin simular ni probar** (no he ajustado nada: quedan para que los pruebes).
Mismas referencias que la tabla de arriba (1 golpe ≈ 12 de vida; 1 lado ≈ 150 u).

| Habilidad | Métrica | Valor | Constante |
|---|---|---|---|
| **Sombra, Orbe oscuro, Pesadilla** | Daño | 1 golpe | (golpe normal) |
| | Confianza que quita | **3 puntos** por golpe (de 100), para siempre | `PetSkillsCatalog.darkShade` (`ConfidenceLossEffect.points`) |
| **Resplandor, Destello, Lanza de luz** | Daño | 1 golpe | (golpe normal) |
| | Velocidad que quita | **3 %** de la inicial por golpe, para siempre | `PetSkillsCatalog.lightGlare` (`AttackSpeedLossEffect.fraction`) |
| *(común)* | Velocidad de ataque mínima | **30 %** de la inicial | `MIN_ATTACK_SPEED_FACTOR` |
| | Capa de estado visible | **1 s** tras perder confianza o velocidad | `STATUS_MARK_SECONDS` |
| **Drenar** | Radio del halo | **0,9 lados** (~135 u) + el radio de golpe del rival | `AURA_RADIUS_FRACTION` |
| | Recarga | un intervalo de ataque (~1,07 s) | (regla) |
| | Daño | **1 golpe** | `AURA_DAMAGE_FACTOR` |
| | Confianza robada | **6 puntos** | `DrainAuraSkill.confidenceSteal` |
| | Daño extra por punto sobrante | **+1 %** para siempre | `DrainAuraSkill.damagePerExtraPoint` |
| **Tinieblas** | Radio | **1 lado** (~150 u) | `ZONE_RADIUS_FRACTION` |
| | Duración | **4 s** (una nueva en cada ataque) | `ShadowZoneSkill.seconds` |
| | Confianza que quita | **4 puntos/s** dentro | `ShadowZoneSkill.confidencePerSecond` |
| | Daño dentro | **0,3 golpes/s** (~3,6 de vida/s) | `ZONE_DAMAGE_PER_SECOND` |
| **Clonación oscura** | Duración máxima | **15 s**; una a la vez | `DarkCloneSkill.seconds` |
| | Velocidad | **1 ×** la del pájaro | `DarkCloneSkill.speedFactor` |
| | Distancia de golpe | **0,6 lados** (~90 u) | `CLONE_HIT_FRACTION` |
| | Daño | **1 golpe** | `CLONE_DAMAGE_FACTOR` |
| | Robo | **6 puntos**, +1 % de daño por punto sobrante | `DarkCloneSkill.confidenceSteal`, `damagePerExtraPoint` |
| **Aura sagrada** | Radio, recarga, daño | como Drenar | `AURA_RADIUS_FRACTION`, `AURA_DAMAGE_FACTOR` |
| | Velocidad robada | **5 %** de la inicial del rival | `SacredAuraSkill.attackSpeedSteal` |
| | Curación por lo sobrante | **1 de vida** por cada 1 % (5 por toque si ya va al máximo) | `SacredAuraSkill.healPerExtraPercent` |
| **Juicio** | Radio, duración, daño dentro | como Tinieblas (1 lado, **4 s**, 0,3 golpes/s) | `ZONE_RADIUS_FRACTION`, `JudgmentZoneSkill.seconds`, `ZONE_DAMAGE_PER_SECOND` |
| | Velocidad que quita | **4 %/s** dentro | `JudgmentZoneSkill.attackSpeedPerSecond` |
| **Prisma** | Duración máxima | **15 s**; uno a la vez | `PrismSkill.seconds` |
| | Devoluciones | **3** disparos normales | `PrismSkill.reflections` |
| | Radio | **0,75 lados** (~113 u) | `PRISM_RADIUS_FRACTION` |

**Simulaciones** (300 duelos por fila, los dos pájaros con stats al máximo: daño 6/6, 1,4
ataques/s, confianza 100; pájaro de 150 u y arena 16:9):

| Especial | Contra Roca: gana / dura | Contra Bola de fuego: gana / dura |
|---|---|---|
| Purgatorio | 46 % / 35 s | 56 % / 39 s |
| Relámpago en cadena | 46 % / 43 s | 58 % / 45 s |
| Toque helado | 51 % / 41 s | 62 % / 43 s |
| Lluvia de meteoros | 50 % / 35 s | 62 % / 38 s |
| *(referencia)* Roca contra Roca | 48 % / 36 s | — |

Con los primeros valores (todos los daños a 1 golpe, radios pequeños y parálisis de 0,35 s)
salía: purgatorio 0 %, meteoros 0 %, toque helado 12 % y relámpago en cadena 99 %. El
relámpago es muy sensible a su daño y a la parálisis (con 0,4 golpes por orbe ya gana el
63–73 %), porque cada disparo tiene cuatro ocasiones de acertar y las parálisis encadenadas
dejan al rival sin atacar.
- **Final:** el primero que se queda **sin vida pierde**. Si caen los dos a la vez, gana el
  que menos por debajo de cero ha quedado (con empate, tu mascota). Se anuncia el ganador y se
  vuelve al bioma solo a los **4 s** (o antes, con "Salir"). Una mascota con satisfacción 0
  pierde nada más empezar.
- **Se puede salir en cualquier momento** (botón de cerrar o atrás).
- El duelo **no cambia la partida**: no da XP ni oro y no desgasta necesidades.

Con los mismos stats un duelo dura de media **~35 s** y cada uno gana la mitad de las veces;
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
| Agua | Marea | Golpe normal y ralentiza a la mitad durante 2 s (no se acumula: gana el más fuerte). |
| Aire | Ráfaga | Golpe normal y empuja 30 px hacia atrás por su camino. |
| Tierra | Roca | Golpe normal, sin efectos. |
| Oscuridad | Sombra | Golpe normal y le quita **3 puntos de confianza** para siempre (se acumula). En defensa, golpe normal. |
| Luz | Resplandor | Golpe normal y le quita un **3 % de velocidad de ataque** para siempre (se acumula). En defensa, golpe normal. |

Las tablas de habilidades por tipo y por especie+tipo existen pero están vacías.

### Habilidades equipables
Cada mascota puede equipar **hasta 3** de las 36 habilidades de combate de la cuadrícula
(6 elementos × 6 columnas: la básica y los 5 alcances; catálogo y diseño en
[habilidades.md](habilidades.md)), desde el botón de las dos espadas del modo cuidado: doble
toque o el botón Equipar, en el primer hueco libre. Con los 3 huecos llenos se pregunta si se
resetean (se vacían todos y la elegida queda en el primero).
- Solo se equipan las de **su mismo elemento**; las demás se ven deshabilitadas.
- Las equipadas se guardan en la partida (en orden de hueco).
- **Ataca con ellas por turnos**, en el duelo y en defensa: cada ataque, la siguiente (1, 2, 3,
  1…). Lo que dura (halos, virotes, prisma, lluvia) funciona mientras esté equipada; el turno de
  un halo no dispara. Sin ninguna equipada, la básica de su elemento.
- **Provisional:** con una habilidad equipada, su **partícula** sustituye a la del elemento (el
  proyectil y el impacto se dibujan con su propia hoja), pero el efecto es el básico de su
  elemento (la tabla de arriba). La lógica propia de cada habilidad está pendiente, salvo la de
  las **especiales** (columna 5) y las de **oscuridad y luz** en el **duelo** (sección 0); en
  defensa también se comportan como las demás.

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
   (0,5 por disparo frente a +45 / +20 por cada 2 s de ducha).
