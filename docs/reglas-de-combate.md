# Reglas del sistema de combate

Este documento recoge las reglas del **combate** **tal y como están implementadas** en el
código. Cada vez que cambie una regla o un valor de balance, hay que actualizarlo aquí (ver
CLAUDE.md). Las reglas de cuidado de la mascota (necesidades, cría, rareza, tienda, ciclo del
día) están en [reglas-de-cuidado.md](reglas-de-cuidado.md). Lo que comparten los dos
sistemas (cómo los cuidados afectan a los stats de combate y cómo el combate desgasta las
necesidades) está en ambos documentos.

Última actualización: 2026-12-03.

Fuentes en el código:
- Combate 1 contra 1 (duelo): `features/combat/domain/DuelBalance.kt`,
  `features/combat/domain/DuelSetup.kt`, `features/combat/presentation/game/DuelGame.kt`.
- Habilidades, niveles y mejoras: `shared_features/pet_skills/domain/PetSkillsCatalog.kt`,
  `shared_features/pet_skills/domain/PetProgression.kt`, `shared_features/pet_skills/domain/SkillUpgrades.kt`.
- Modo de la partida, premios y puntos de habilidad: `shared_features/pet_status/domain/GameRules.kt`
  (`setGameMode`, `trainingOutcome`, `campaignOutcome`, `upgradeSkill`); rival del entrenamiento:
  `DuelSetup.normalOpponent`. Campaña: `shared_features/pet_skills/domain/CampaignCatalog.kt` y
  `features/combat/domain/CampaignBoss.kt`. El modo de pruebas no se guarda: `PetController.persistent`.
- Stats de combate: `shared_features/pet_combat/domain/PetCombatStatsRules.kt`
  (`PetCombatBalance`), `PetCombatStats.kt`.
- Recompensas: `shared_features/pet_status/domain/GameRules.kt`.

---

## 0. Combate (duelo)

El botón de las espadas del bioma (**"Combatir"**) abre un **duelo**: tu **equipo** (de 1 a 3
mascotas, que luchan por turnos) contra **un solo** pájaro rival. Cómo es el rival y qué se gana
dependen del **modo de la partida** (sección 1). Los **polluelos** no
combaten: con uno seleccionado, el botón solo avisa de que aún no sabe luchar.
Al salir del duelo se vuelve al bioma. En el reloj no hay combate.

**Tu equipo y tu rival** (`TeamPickerDialog`): antes de empezar, en **una misma pantalla**, se
ve a la izquierda **quién es el rival** (la misma ficha de la barra lateral: pájaro, nombre,
nivel, vida, stats y habilidades, más las mejoras de sus habilidades) y a la derecha se tocan
tus mascotas en el orden en que lucharán, **hasta 3** (`DuelSetup.MAX_TEAM`), con **total
libertad**: al abrirla no hay ninguna elegida, y la mascota seleccionada en el bioma no tiene por
qué luchar (se puede entrar al combate aunque la seleccionada sea un polluelo, si tienes alguna
adulta). Tocar una elegida la quita. El rival ya está decidido al abrir esta
pantalla y no cambia mientras eliges. El **play** empieza; la **X** vuelve al paso anterior. En
el duelo lucha
una cada vez: cuando la que lucha se queda sin vida, **sale la siguiente** por la izquierda (lo
que había dejado en la arena la que ha caído desaparece) y el rival **sigue con la vida que le
quede**. En la barra lateral, debajo de tu ficha, se ve quién espera.

**Los luchadores** (se fijan al empezar; lo que cambie después en la partida no les afecta):

| | Tu mascota | El rival |
|---|---|---|
| Especie | La suya | Una al azar de las **adultas** (todas tienen hoja de frames); puede repetir la tuya. En la partida normal, solo las que comparten algún elemento con tu equipo (sección 1) |
| Nivel | El suyo | **El mismo** que tu mascota de más nivel |
| Habilidades | Sus **dos huecos**: la automática equipada (columnas 0, 1, 3 y 4; sin ella, la básica de su elemento) y la activa (columnas 2, 5 y 6), si tiene | Una automática al azar (0, 1, 3 y 4) y una activa al azar (2, 5 y 6), **de una misma fila** de la cuadrícula, de uno de los **elementos de su especie** (sección 2: una paloma, solo luz y agua). En los entrenamientos las eliges tú y la especie sale entre las que tienen esos elementos |
| Stats de combate | Los de **ahora**, con lo que le resten sus necesidades (sección 3) | Al **máximo**: todas sus necesidades a 100 |
| Vida inicial | Su **satisfacción global** (0..100) | **100** (en la partida normal, algo más contra un equipo: sección 1) |

**Modos de combate:** al entrar se elige el modo en un modal que se pinta encima del fondo de la
arena (`DuelModeDialog`, `DuelMode`); su **X** de arriba (o atrás) sale al bioma sin luchar. En la
**partida normal** hay dos: **Entrenamiento** (rival ajustado a tu equipo; se ganan oro,
experiencia y puntos de habilidad, pero no se aprende nada) y **Campaña** (escenarios contra
jefes que enseñan habilidades; sección 1). En el **modo de pruebas**, estos tres:

| Modo | Tu mascota | Habilidades | Rival |
|---|---|---|---|
| **Combate normal** | Sus stats de ahora | Sus dos huecos | Al azar |
| **Entrenamiento básico** | Vida 100 y stats al máximo | Solo las automáticas (columnas 0, 1, 3 y 4): **nadie** tiene activa | Eliges su automática |
| **Entrenamiento completo** | Vida 100 y stats al máximo | Sus dos huecos | Eliges sus dos habilidades |

"Stats al máximo" es como si tuviera todas sus necesidades a 100 (los de su nivel), igual que el
rival; la partida guardada no cambia (`DuelSetup.player`, parámetro `testMode`). Al elegir las
habilidades del rival (`RivalSkillsDialog`, `DuelSetup.opponent` con `skills`) se elige una
automática (columnas 0, 1, 3 y 4) y, si el modo lo permite, una activa (2, 5 y 6); sale
una elección al azar. Como el rival solo usa habilidades de los elementos de su especie, la manual
tiene que ser de un elemento que alguna especie lleve junto al de la automática (las demás se ven
apagadas, y si al cambiar la automática la manual deja de valer, se quita); la especie del rival
sale entre las que tienen los dos (`DuelSetup.speciesUsing`). A la derecha de la cuadrícula están
la X (regresa a elegir el modo), lo elegido, qué especies pueden salir, "Al azar" (sortea otra) y
un **play grande** para empezar. En los **dos entrenamientos**, el **rival** se dibuja con el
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
  - **Cualquier habilidad puede ir en cualquiera de los dos huecos.** La del hueco 1,
    **automática**, se lanza sola cada vez que se recarga, hacia **donde está el otro en ese
    momento**. Los disparos (columnas 0, 1 y 3) van en línea recta a **600** unidades/s: como el
    otro sigue volando, se pueden esquivar. El proyectil golpea si pasa a menos del **radio de
    golpe** del rival (**0,45 lados**, unas 67 unidades: casi todo su dibujo), contando **todo el
    recorrido** que ha hecho en el último fotograma (no solo dónde ha acabado: así no se cuelan
    los rápidos ni los que pasan rozando); si sale de la pantalla, se pierde.
  - La del hueco 2, **manual**, la lanza el jugador **tocando la pantalla**, hacia el punto
    tocado (en cuanto baja el dedo); el **cono** se lanza hacia ahí (el pájaro se para 0,6 s y
    lo lanza delante de sí) y un **halo** manual se vuelve a encender al tocar (ver
    [habilidades.md](habilidades.md)). Tiene la recarga de su columna (5 s las columnas 2 y 5 y 10 s la 6,
    con la velocidad de ataque al máximo). Paralizado no se puede lanzar. Al empezar está lista
    a los **1 s**.
  - **Barra de habilidades** (`SkillBar`, abajo, en el centro): se ven **las dos** habilidades,
    cada una con un aro que se llena mientras se recarga. La **manual** sale seleccionada (aro
    dorado, "Manual"; cuando está lista, *"¡Toca la pantalla!"*) y la otra, sin seleccionar
    ("Automática"). **En cualquier momento** se puede tocar la automática para hacerla manual: se
    cambian (cada una con lo que le quedaba de recarga; `DuelFlyer.selectManual`). Con **una sola
    habilidad**, tocarla la **alterna** entre manual y automática (como manual, nada se lanza solo).
  - **Recarga compartida:** si las dos son del **mismo nivel** (columna), al lanzar una la otra
    entra también en recarga (desde cero), para que no se lancen las dos a la vez.
  - El **rival** (la máquina) lanza su activa con reglas simples: en cuanto la tiene lista (más
    un retraso al azar de hasta **1 s**), **apuntando a donde está tu pájaro**; el **cono**, solo
    cuando tu pájaro está **a su alcance** (a menos de su largo, 3 lados, más el radio de golpe).
- **Recargas:** cada columna tiene la suya con la velocidad de ataque al máximo (**2 s** la
  básica, **1 s** la 1, **5 s** la 2 (el cono), **1,5 s** la 3, **5 s** la 4 y la 5, **10 s** la 6), dividida por la
  velocidad de ataque actual / la máxima: más lento, más recarga. Detalle por habilidad en
  [habilidades.md](habilidades.md). El primer ataque automático, a los **1–1,6 s**. Sin
  velocidad de ataque (agotado) no atacaría (hoy no ocurre: la velocidad nunca baja de 0).
- **Puntería:** la **confianza es la probabilidad de acertar** (`DuelGame.aimFrom`). Cada
  proyectil que se lanza (disparos y virotes, uno a uno) tira una vez: con 70 de confianza, el
  70 % va directo al rival, sin desvío; el resto sale desviado lo justo para pasar de largo y no
  le puede dar aunque se cruce con él. Si tiene rebotes, al rebotar se vuelve a tirar. Las llamas
  del Purgatorio, las copias del Espectro y el orbe del relámpago en cadena tiran igual al salir
  (si falla, salen desviados), pero como rebotan pueden acabar dándole.
- **Daño de un golpe:** **5 × daño / daño máximo**, menos la **resistencia** de quien lo recibe.
  Como los dos tienen el mismo nivel, lo único que cuenta es cuánto le restan las necesidades (el
  rival, nada) y la resistencia ganada en el duelo.
- **Efecto de la habilidad** (el de su elemento): **tierra**, el daño de una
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
  enemigos con los que chocan, con una probabilidad que empieza en 10 % (solo los pájaros que
  llevan alguna habilidad de luz; los demás, 0) y sube con cada acierto o rotura de luz (nunca se
  rompen ellos). Las **mejoras de romper** del árbol dan esa capacidad a cualquier proyectil.
  Detalle en [habilidades.md](habilidades.md).
- **Qué hace cada habilidad** (conos de la columna 2, halos de la 4, golpe en área de la 5, especiales,
  sangre, oscuridad y luz), con su daño, recarga, tamaño y efecto: en
  [habilidades.md](habilidades.md), sección "Qué hace cada habilidad en el duelo".
- **Choques:** cuando tu pájaro y un rival se tocan (sus radios de golpe se juntan), **no se
  hacen daño**, pero cada uno le aplica al otro el **efecto de su elemento** (el fuego sí prende:
  una quemadura como la de un golpe; el agua frena; la electricidad paraliza; la oscuridad quita
  confianza y silencia; la sangre, que solo roba vida, nada) y se lleva lo que su elemento da a
  quien golpea (aire: vuelo; electricidad: ataque; tierra: resistencia; luz: romper). Los dos se
  **quedan quietos un instante** (0,18 s), con un destello en el punto del choque, y **salen
  rebotados** cada uno hacia su lado; no vuelven a chocar hasta pasados 0,8 s
  (`BUMP_STOP_SECONDS`, `BUMP_COOLDOWN_SECONDS`).
- **Final:** gana el rival si deja sin vida a **todo tu equipo** (con oleadas, a todos los de todas
  las oleadas: sección 1); ganas tú si tu mascota que lucha lo deja sin vida (esa es **la ganadora**). Si caen los dos a la vez sin más en tu
  equipo, gana el que menos por debajo de cero ha quedado (con empate, tu mascota). Se anuncia el ganador y se
  vuelve al bioma solo a los **4 s** (o antes, con "Salir"). Una mascota con satisfacción 0
  pierde nada más empezar.
- **Se puede salir en cualquier momento** (botón de cerrar o atrás).
- **Recompensa:** cada duelo da **oro**: **10** si ganas y **5** si pierdes, también en los
  entrenamientos (`GameRules.duelGold`). Si ganas, **la ganadora** se lleva además la
  **experiencia** de todo el equipo (1 XP por cada golpe que haya dado cualquiera de tus
  mascotas, sección 5) y, en el entrenamiento de la partida normal, el **punto de habilidad**;
  las demás del equipo, nada (aunque hayan hecho casi todo el daño). En la campaña, la habilidad
  del jefe la aprende una de las que han luchado (sección 1).
  Todo sale en el cartel del final. Aparte de esto, el duelo no cambia la partida: no desgasta
  necesidades.
- **Pantalla:** la arena ocupa casi todo; a la derecha, fuera de ella, una **barra lateral**
  estrecha (180 dp; las fichas ocupan todo su ancho) con la ficha del rival (arriba) y la tuya (abajo). Cada ficha, de arriba abajo: nombre
  y nivel; **vida** (barra y "actual / máxima", que baja con cada golpe; la máxima es con la que empieza, y la barra es **más corta** si empieza con menos de 100: a la mitad de vida, la mitad de larga); con oleadas, encima, en cuál vas y cuántos rivales quedan; **stats** del
  momento con su icono (ataque = daño por golpe, velocidad de ataque = ataques por segundo, con lo ganado con la electricidad,
  confianza, resistencia, velocidad de vuelo ganada con el aire y **Romper**, la probabilidad de romper ataques de su
  automática (la de luz si es de luz, más sus mejoras de romper; 0 % si no tiene), estas tres siempre visibles aunque estén a 0); y sus dos
  **habilidades** de ahora. En la arena, cada pájaro lleva su **barra de vida** justo debajo
  (verde la tuya, roja la del rival), también **más corta** si empieza con menos de 100 de vida
  (y más larga con más, hasta el doble) y **tu pájaro** lleva encima la **flecha amarilla** de la
  mascota seleccionada, como en el bioma.

Con los mismos stats (medido con el golpe de 12; con el de 8 dura más) un duelo dura de media **~35 s** y cada uno gana la mitad de las veces;
con tu mascota algo desmejorada (vida 70, daño y confianza al 70–75 %) pierde casi siempre.

## 1. Modo de la partida, campaña, elementos y mejoras

**Modo de la partida.** **Cada vez que se abre el juego** un modal pregunta el modo
(`GameModeDialog`, `GameStateEntity.gameMode`; recuerda cuál fue el de la última vez normal).

| | Modo de pruebas | Partida normal |
|---|---|---|
| Se guarda | **Nada**: se juega sobre una copia en memoria de la partida y al cerrar el juego se pierde (`PetController.persistent`) | Todo |
| Habilidades | Todas, para todas las mascotas (cada una las equipa como quiera) | Solo las de sus elementos que conoce |
| Mejoras | Todas disponibles, gratis (aparte de las de la partida normal: `testSkillUpgrades`) | Cuestan puntos de habilidad |
| Combate | Combate normal y los dos entrenamientos (sección 0); rival al azar | **Entrenamiento** o **Campaña** (abajo) |
| Aprender | — | Solo en la campaña, venciendo a su jefe |
| Puntos de habilidad | — | 1 por entrenamiento ganado |

Al pasar a la partida normal, cada mascota se desequipa lo que no conoce (ataca con su básica).

**Elementos.** Cada especie tiene un **elemento primario** y una lista de **elementos
secundarios** (de momento, uno). Ya no hay "tipo" ni alineamiento (luz, oscuridad, elemental). En la partida normal solo puede aprender y usar habilidades de
sus elementos; las demás están bloqueadas. Todo elemento es el primario de alguna especie. Ver la
tabla de la sección 2.

**Entrenamiento (partida normal).** El combate de siempre, contra un rival igual de fuerte que
tu equipo o algo más (abajo). Se ganan oro, experiencia y **puntos de habilidad**, pero **no se
aprende ninguna habilidad** (`GameRules.trainingOutcome`).

### Campaña (partida normal)

Al empezar, cada mascota solo conoce la **básica de su elemento primario**. Las demás se aprenden en
la **campaña** (`CampaignCatalog`): un **jefe** por cada habilidad de la cuadrícula (56) y, entre
un jefe y el siguiente, **dos escenarios intermedios** que hay que superar para seguir (en total,
166 puntos de recorrido: `CampaignCatalog.nodes`). Los intermedios solo dan oro, experiencia y
**puntos de habilidad** (como el entrenamiento) y son **oleadas** de rivales (abajo). Al
vencer a un jefe:
- Se **aprende su habilidad** al momento: solo puede aprenderla una mascota que **haya luchado**
  contra él (que haya salido a la arena), que sea de sus elementos y que aún no la conozca. Si varias
  pueden, la aprende **una sola**: la ganadora si puede y, si no, la primera que salió
  (`GameRules.campaignOutcome`). El cartel del final dice quién (*"¡X ha aprendido Y!"*) o, si
  ninguna podía, *"¡Ups! Parece que ninguno de tus pájaros podía aprender la habilidad de Y"*.
- Se **desbloquea el siguiente punto del recorrido** (`GameStateEntity.campaignProgress`, que
  cuenta los puntos superados, intermedios incluidos). Solo se puede jugar el siguiente al
  último superado; los ya superados se pueden **repetir** siempre (por ejemplo, para que la
  aprenda otra mascota).
- Además, el oro de siempre (10 / 5) y la experiencia para la ganadora. Puntos de habilidad, no
  (los dan el entrenamiento y los intermedios).

**El mapa** (`CampaignMap`): a pantalla completa, un mapa que se desplaza de lado con el
recorrido entero. Los **jefes** se ven en grande: el **pájaro** al que te enfrentarás (siempre la
misma especie para cada jefe: `CampaignCatalog.bossSpecies`) con un **icono pequeño de su
elemento** y su nombre, **sin decir qué habilidad enseña**. Los intermedios son marcadores
pequeños (1 y 2). Un camino los une: dorado lo recorrido, discontinuo lo que queda. Superados en
dorado, el siguiente resaltado en blanco, los demás oscurecidos. La X (o atrás) vuelve.

Perdiendo, solo el oro. Antes de luchar se ve al jefe en la misma pantalla en que se elige el
equipo (sección 0).

**Orden de los escenarios.** No van por elemento: empiezan los cuatro clásicos (fuego, aire,
agua, tierra) al nivel 0; en cada vuelta suben un nivel y entra un elemento nuevo (la
electricidad, luego la oscuridad, la luz y la sangre); después se intercalan en tramos. Dentro de
un elemento siempre de menos a más nivel, así que para aprender una habilidad antes se han
superado los jefes de las de menos nivel de ese elemento. "Nivel" es la columna de la cuadrícula.

| Escenario | Habilidad que enseña | Elemento · nivel | Jefe (especie) |
|---|---|---|---|
| 1 | Llamarada | Fuego · 0 | Cernícalo |
| 2 | Ráfaga | Aire · 0 | Abejaruco o lavandera |
| 3 | Marea | Agua · 0 | Arrendajo o martín pescador |
| 4 | Roca | Tierra · 0 | Urraca o abubilla |
| 5 | Bola de fuego | Fuego · 1 | Cernícalo |
| 6 | Ventisca | Aire · 1 | Abejaruco o lavandera |
| 7 | Disparo de agua | Agua · 1 | Arrendajo o martín pescador |
| 8 | Roca (corto alcance) | Tierra · 1 | Urraca o abubilla |
| 9 | Rayo | Electricidad · 0 | Golondrina |
| 10 | Aliento de fuego | Fuego · 2 | Cernícalo |
| 11 | Soplido | Aire · 2 | Abejaruco o lavandera |
| 12 | Rociada | Agua · 2 | Arrendajo o martín pescador |
| 13 | Esquirlas | Tierra · 2 | Urraca o abubilla |
| 14 | Chispazo | Electricidad · 1 | Golondrina |
| 15 | Sombra | Oscuridad · 0 | Mochuelo |
| 16 | Láser de calor | Fuego · 3 | Cernícalo |
| 17 | Vendaval | Aire · 3 | Abejaruco o lavandera |
| 18 | Aguja de hielo | Agua · 3 | Arrendajo o martín pescador |
| 19 | Enraizar | Tierra · 3 | Urraca o abubilla |
| 20 | Abanico eléctrico | Electricidad · 2 | Golondrina |
| 21 | Orbe oscuro | Oscuridad · 1 | Mochuelo |
| 22 | Resplandor | Luz · 0 | Paloma blanca |
| 23 | Antorcha | Fuego · 4 | Cernícalo |
| 24 | Céfiro | Aire · 4 | Abejaruco o lavandera |
| 25 | Enfriar | Agua · 4 | Arrendajo o martín pescador |
| 26 | Piel de piedra | Tierra · 4 | Urraca o abubilla |
| 27 | Megalochispa | Electricidad · 3 | Golondrina |
| 28 | Aliento sombrío | Oscuridad · 2 | Mochuelo |
| 29 | Destello | Luz · 1 | Paloma blanca |
| 30 | Sangría | Sangre · 0 | Cuervo |
| 31 | Colmillo | Sangre · 1 | Cuervo |
| 32 | Salpicadura | Sangre · 2 | Cuervo |
| 33 | Pesadilla | Oscuridad · 3 | Mochuelo |
| 34 | Abanico de luz | Luz · 2 | Paloma blanca |
| 35 | Torre de fuego | Fuego · 5 | Cernícalo |
| 36 | Ciclón | Aire · 5 | Abejaruco o lavandera |
| 37 | Glaciación | Agua · 5 | Arrendajo o martín pescador |
| 38 | Bicho | Tierra · 5 | Urraca o abubilla |
| 39 | Electricidad estática | Electricidad · 4 | Golondrina |
| 40 | Dardo de sangre | Sangre · 3 | Cuervo |
| 41 | Drenar | Oscuridad · 4 | Mochuelo |
| 42 | Lanza de luz | Luz · 3 | Paloma blanca |
| 43 | Tormenta eléctrica | Electricidad · 5 | Golondrina |
| 44 | Amarre | Sangre · 4 | Cuervo |
| 45 | Aura sagrada | Luz · 4 | Paloma blanca |
| 46 | Purgatorio | Fuego · 6 | Cernícalo |
| 47 | Tornado | Aire · 6 | Abejaruco o lavandera |
| 48 | Toque helado | Agua · 6 | Arrendajo o martín pescador |
| 49 | Lluvia de meteoros | Tierra · 6 | Urraca o abubilla |
| 50 | Tinieblas | Oscuridad · 5 | Mochuelo |
| 51 | Hemorragia | Sangre · 5 | Cuervo |
| 52 | Juicio | Luz · 5 | Paloma blanca |
| 53 | Relámpago en cadena | Electricidad · 6 | Golondrina |
| 54 | Espectro | Oscuridad · 6 | Mochuelo |
| 55 | Vampirismo | Sangre · 6 | Cuervo |
| 56 | Prisma | Luz · 6 | Paloma blanca |

**El jefe** (`CampaignBoss`): de una especie cuyo **elemento primario** es el de la
habilidad del escenario (si hay varias, se reparten entre los escenarios de ese elemento), y **lleva equipada esa habilidad**. Su fuerza se
calibra con **puntos de dificultad**, ocultos al jugador:
- Cada habilidad aprendida vale **su nivel** (la de la columna 4, 4 puntos; la básica, 0). Cada
  **mejora** de una habilidad, **1 punto**.
- La referencia son las **2 habilidades de nivel más alto** entre todas tus mascotas (pueden ser
  de la misma o de dos distintas) más las mejoras de las **2 habilidades más mejoradas** (que no
  tienen por qué ser esas dos). Por ejemplo, una habilidad de nivel 4 y otra de nivel 3, y dos con
  3 y 2 mejoras: 4 + 3 + 3 + 2 = 12 puntos.
- **Tope de nivel:** el jefe **no puede usar habilidades de más nivel que la que enseña** (un
  jefe de nivel 1 no lleva nada de nivel 2). Sí puede llevar mejoras.
- Con esos puntos se monta su arsenal: primero la habilidad del escenario (cuesta su nivel), en
  su hueco (el manual si es de las columnas 2, 5 o 6; si no, el automático); con lo que quede, la
  **otra habilidad** (en el otro hueco), de su elemento primario o del secundario, de un nivel que
  quepa, no pase del tope y **no sea del mismo nivel** que la primera (al azar entre las que, contando las mejoras que caben después, dejan
  menos puntos sin repartir); lo que quede, en **mejoras** de sus habilidades de proyectil, de una
  en una y al azar, hasta llenar sus árboles. Si aun así sobran (no tiene nivel para más), se
  quedan **sin repartir**. Si la habilidad del escenario ya vale más que tus puntos (lo normal al
  aprender una de un nivel nuevo), el jefe sale con ella igualmente.
- Su **nivel** es el de tu mascota de más nivel, con todas sus necesidades al máximo (vida 100).
  No cambia con el número de mascotas de tu equipo.

**Escenario de cada jefe** (`CampaignCatalog.arenaBiome`): el jefe y sus dos intermedios se
luchan en un fondo según el elemento de la habilidad que enseña (se ve ya al elegir el equipo):

| Elemento | Escenario |
|---|---|
| Agua | Costa (`biome_coast`) |
| Aire | Tierras altas (`biome_highlands`) |
| Tierra | Bosque (`biome_woodland`) |
| Oscuridad y luz | Tundra (`biome_tundra`) |
| Fuego | Bosque de coníferas (`biome_conifer_forest`) |
| El resto (electricidad, sangre) | Montaña (`biome_mountain`) |

Fuera de la campaña, el combate es en el bioma de tu mascota.

**Escenarios intermedios: oleadas** (`CampaignBoss.stageWaves`). Hay **1 oleada + el nivel de la
habilidad del jefe que viene después** (con un jefe de nivel 2, 3 oleadas). Cada oleada es de un
tipo al azar (`WaveKind`); "tu vida" es la de tu mascota con más vida:

| Tipo | Rivales a la vez | Vida de cada uno | Tamaño | Otros |
|---|---|---|---|---|
| Uno | 1 | 50 % de la tuya | El tuyo | — |
| Pareja | 2 | 30 % de la tuya | 75 % (más difícil de golpear) | — |
| Trío | 3 | 20 % de la tuya | 50 % | — |
| Gigante | 1 | 200 % de la tuya | 150 % (más fácil de golpear) | La mitad de velocidad de vuelo y de daño |

El tamaño cambia su dibujo y su radio de golpe. Al acabar con todos los de una oleada sale la
siguiente por la derecha (lo que habían dejado en la arena los anteriores desaparece; tu pájaro
sigue como estaba); se gana al acabar con la última. Cada rival se monta como el jefe que viene
después con **la mitad de sus puntos de dificultad** (redondeando hacia abajo;
`STAGE_POINTS_FACTOR`) y **el mismo tope de nivel**: es de una especie al azar y lleva dos
habilidades cualesquiera de sus elementos (la primera, la de más nivel que quepa; luego la segunda
y las mejoras, como el jefe), **sin conos ni especiales** (columnas 2 y 6). Al elegir el equipo se
ve uno de la primera oleada y cuántas oleadas y rivales hay.

**Puntos de habilidad (partida normal).** Cada **entrenamiento** ganado da **1 punto de
habilidad**, siempre a la mascota ganadora (`GameRules.SKILL_POINTS_PER_WIN`); sale en el cartel del final. Sirven para
comprar mejoras.

**Árbol de mejoras.** Las habilidades **de proyectil** (columnas 0, 1 y 3; el cono no) tienen un árbol de
mejoras en el detalle del libro de habilidades. Va por niveles, con coste creciente; en cada
nivel se elige **una** de dos mejoras. Cada columna tiene el suyo (`SkillUpgradeTree.levelsFor`):

| Nivel | Coste | Columna 0 (básica) | Columna 1 (corto alcance) | Columna 3 (largo alcance) |
|---|---|---|---|---|
| 1 | 1 punto | Velocidad · Tamaño | Velocidad · Tamaño | Velocidad · Tamaño |
| 2 | 2 puntos | +1 rebote · Velocidad | Romper · Velocidad | +1 rebote · Velocidad |
| 3 | 3 puntos | Tamaño · Romper | Tamaño · Romper | +1 rebote · Romper |

Las de corto alcance no tienen rebote: se apagan a los 3 lados, antes de llegar al borde.

- **Velocidad:** el proyectil va un 25 % más rápido por cada una.
- **Tamaño:** el proyectil se ve un 30 % más grande y su impacto es un 30 % más ancho por cada una.
- **Rebote:** al llegar al borde de la pantalla rebota en vez de perderse (uno por cada una), y
  vuelve a tirar la confianza para ver si puede dar al rival.
- **Romper:** **+15 %** de probabilidad de romper los ataques del rival con los que choca el
  proyectil, como los de luz (`SkillUpgradeTree.BREAK_PER_UPGRADE`). En una de luz se suma a su
  probabilidad de luz. Romper con una mejora no sube la probabilidad de luz.
- Las mejoras son de cada habilidad y de cada mascota, y se guardan en la partida. En el modo de
  pruebas son gratis y se guardan aparte (`testSkillUpgrades`), sin tocar las de la normal.
- **Reset:** con alguna mejora comprada, el botón "Reset" del árbol las quita todas de esa
  habilidad y devuelve los puntos que costaron (1 + 2 + 3), para volver a asignarlos libremente
  (`GameRules.resetSkillUpgrades`). En el modo de pruebas no devuelve nada (no costaron).
- Los **puntos de habilidad** de la mascota se ven siempre en el libro de habilidades, encima de
  los huecos (en estrecho, arriba a la izquierda).

**Rival del entrenamiento** (`DuelSetup.normalOpponent`): siempre **uno solo**, y siempre
**igual de fuerte que tu mejor equipo posible o algo más** (nunca más débil). Como se ve antes de
elegir el equipo, se ajusta a **tus mascotas más fuertes** (las de más nivel, hasta 3; con
empate, la seleccionada primero), no a las que acabes eligiendo. Como puedes llevar hasta 3
mascotas, puedes organizarte para ganar a rivales más fuertes; de momento la subida es suave.
En lo que sigue, "tu equipo" son esas mascotas más fuertes.
- **Stats y nivel**: los de la mascota de **más nivel** de tu equipo. **Vida**: la mayor de tu
  equipo, **+20 %** por cada mascota de más (con 3, +40 %; `RIVAL_HEALTH_PER_EXTRA_PET`).
- **Especie**: al azar entre las adultas que **comparten algún elemento** con alguna de tu equipo
  Como todo rival, solo usa habilidades **de los elementos de su especie** (una fila de su elemento
  primario o de su secundario, al azar; una paloma, luz o agua). En el entrenamiento no se
  aprenden.
- Se sortea cuántos **niveles por encima** sale (`DuelSetup.rollRivalSteps`): **igualado**
  (62 %), **uno por encima** (30 %) o, más raro, **dos por encima** (8 %).
- **Automática**: la columna automática **más alta** de tu equipo, subida esos niveles por las
  columnas automáticas (0 → 1 → 3 → 4).
- **Activa**: si alguna de tu equipo lleva una, de la columna activa más alta del equipo.
- **Mejoras** de su automática (si es de proyectil): las que lleve la automática más mejorada
  de tu equipo, **más una por cada nivel por encima**, y con un **25 %** una más
  (`RIVAL_EXTRA_UPGRADE_CHANCE`). Se eligen al azar en cada nivel del árbol.
- Si a su fila le falta esa columna (la electricidad no tiene la 1), usa la anterior del mismo hueco.

## 2. Elementos de cada especie

| Especie | Elemento primario | Elementos secundarios |
|---|---|---|
| Cernícalo | Fuego | Aire |
| Arrendajo | Agua | Electricidad |
| Martín pescador | Agua | Aire |
| Cuervo | Sangre | Oscuridad |
| Mochuelo | Oscuridad | Tierra |
| Urraca | Tierra | Sangre |
| Abubilla | Tierra | Fuego |
| Abejaruco | Aire | Electricidad |
| Lavandera | Aire | Agua |
| Golondrina | Electricidad | Aire |
| Paloma blanca | Luz | Agua |

Todo elemento es el **primario** de al menos una especie (lo necesitan los jefes de la campaña). El
polluelo no combate: al crecer toma los elementos de su especie adulta. En partidas antiguas, al
cargar, las adultas toman los elementos actuales de su especie.

## 3. Stats de combate

Cada mascota tiene tres **stats de combate**. No se guardan: se calculan en cada momento.
Tienen un **total** (el máximo, según el nivel) y un valor **actual**, que es el total menos lo
que restan **sus necesidades** según lo que les falte (todas al 100% = rinde el total). En el
duelo se suman la resistencia, la velocidad de vuelo ganada y la probabilidad de romper, que
solo existen durante el combate (ver [habilidades.md](habilidades.md)).

| Stat de combate | Total | Necesidades que lo suben o bajan | Por cada punto que le falta a una de ellas |
|---|---|---|---|
| **Daño** (por golpe) | Nivel 0 → 1; nivel N → **1,2 × N** | Hambre (saciedad), plumaje, pico y garras | **−0,33 %** del daño total (−0,004 × N de daño; nivel 0: −0,0033) |
| **Velocidad** (ataques/s) | **1 / 0,7 s ≈ 1,43** (no depende del nivel) | Descanso (energía), clima | Descanso: **−0,5 %** (−0,0071 ataques/s). Clima: **−0,33 %** (−0,0048 ataques/s). Sin corte: con descanso a 0, la **mitad** |
| **Confianza** (% de acierto) | **100** | Diversión, higiene (la social no cuenta) | **−0,5 puntos** de acierto |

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

- La confianza **es** la probabilidad de acertar: con 70, acierta 7 de cada 10 proyectiles (sección 0).

En el juego, el panel de la mascota tiene una pestaña **Combate** con daño, velocidad de ataque
y confianza como "actual / total". Su botón **i** explica cómo se calcula cada stat.

### Habilidades por elemento (ataque básico, desde el nivel 0)
| Elemento | Habilidad | Efecto |
|---|---|---|
| Fuego | Llamarada | Quema: 120% del daño repartido en 3 s (las quemaduras se acumulan). |
| Agua | Marea | Golpe normal, ralentiza un 25 % durante 2 s (no se acumula: gana el más fuerte) y −2,5 % de vuelo durante el resto del combate. |
| Aire | Ráfaga | Golpe normal y empujón; cada golpe de aire da velocidad de vuelo a quien lo da (ver [habilidades.md](habilidades.md)). |
| Electricidad | Rayo | Paraliza 0,2 s y cada golpe da velocidad de ataque a quien lo da (ver [habilidades.md](habilidades.md)). |
| Tierra | Roca | Golpe normal; cada golpe de tierra da resistencia a quien lo da (ver [habilidades.md](habilidades.md)). |
| Sangre | Sangría | Golpe normal y **robo de vida**: la mitad del daño pasa del enemigo a quien golpea a lo largo de 5 s (no se acumula: cada golpe lo reinicia). Es el elemento primario del cuervo y secundario de la urraca. |
| Oscuridad | Sombra | Golpe normal y le quita **5 puntos de confianza** durante el resto del combate (se acumula) y lo **silencia 1 s** (ver [habilidades.md](habilidades.md)). |
| Luz | Resplandor | Golpe normal; sus proyectiles pueden romper ataques enemigos (ver [habilidades.md](habilidades.md)). |


### Habilidades equipables
Cada mascota tiene **2 huecos** para las habilidades de combate de la cuadrícula (8 elementos ×
7 columnas, todas llenas; catálogo y diseño en
[habilidades.md](habilidades.md)), que se equipan desde el libro de habilidades (doble toque o
el botón Equipar):
- **Cualquier habilidad puede ir en cualquier hueco** (no la misma en los dos), también **dos del
  mismo nivel** (columna): en el combate **comparten la recarga** (al lanzar una, la otra también
  se recarga), para que no se lancen las dos a la vez. Vale igual para los rivales.
- **Hueco 1, automático:** en el duelo se lanza sola. Vacío, se lanza la básica de su elemento.
- **Hueco 2, manual:** en el duelo se lanza tocando la pantalla
  (sección 0). Vacío, no hay nada que lanzar.
- En el detalle hay un botón para cada hueco (y "Quitar"); el doble toque la pone en el hueco
  pensado para su columna (el manual para las columnas 2, 5 y 6; el automático para las demás).
  La nueva **sustituye** a la que hubiera en él. Se guardan en `autoSkillId` y `manualSkillId`;
  las partidas anteriores pasan cada una al hueco de su columna.
- Los **rivales** y los jefes siguen la idea de las columnas: automática de las 0, 1, 3 y 4, y
  manual de las 2, 5 y 6.
- **Cuáles se pueden equipar** depende del modo de la partida (sección 1): en el de pruebas,
  todas; en la normal, solo las que conoce (las demás se ven oscurecidas).
- Las equipadas se guardan en la partida (en orden de hueco). Las partidas antiguas con más de
  una por hueco se quedan con la primera de cada uno.
- **Provisional:** a algunas de las columnas 4 y 5 les falta su lógica propia: hacen lo de su
  columna (halo o golpe en área) con el efecto básico de su elemento (ver habilidades.md).

## 4. Cuidados y combate (compartido con reglas-de-cuidado.md)

**Cómo afectan los cuidados al combate:**
- Cada stat rinde su total por la media de sus necesidades (tabla de
  la sección 3): **daño** ← hambre, plumaje, pico y garras; **velocidad** ← descanso,
  clima; **confianza** ← diversión, higiene.
- **Cada punto que falta** quita **1/3 de punto porcentual** del daño (lineal: 30 puntos de
  hambre que faltan = −10 % de daño) y **medio punto** de confianza. En la velocidad, cada punto
  de **descanso** quita **0,5 %** y cada uno de clima **0,33 %**.
- **Sin energía no se agota**: sigue atacando, a la mitad de velocidad (si el clima está lleno).
- La **socialización no influye en el combate**: estar sola no baja la confianza (solo cuenta
  para la satisfacción global, y con ella para la vida con la que empieza el duelo).
- El **clima** vale siempre 100 (pendiente de reglas).

**Cómo afecta el combate a los cuidados:** el **duelo** no las toca.

Cómo sube y baja cada necesidad fuera del combate está en
[reglas-de-cuidado.md](reglas-de-cuidado.md).

## 5. Recompensas y progresión

- Cada duelo da **oro** (10 si ganas, 5 si pierdes; en qué se gasta: ver la tienda en
  [reglas-de-cuidado.md](reglas-de-cuidado.md)). En la partida normal, el **entrenamiento** ganado
  da a la ganadora **puntos de habilidad**, y la **campaña** enseña la habilidad del jefe a una de
  las mascotas que lucharon (sección 1).
- **Experiencia:** si ganas, la mascota ganadora recibe **1 XP por cada golpe** que haya dado
  tu equipo entero en el duelo (`PetProgression.XP_PER_DUEL_HIT`), también en el modo de
  pruebas. Perdiendo, o saliendo antes de acabar, nadie gana experiencia.
- Subir del nivel n al n+1 cuesta **10 × (n + 1)** XP (10, 20, 30…). La XP vuelve a 0 al
  subir. Nivel máximo: **10**.

## 6. Interferencias conocidas (pendientes de equilibrar)

1. *(Compartida)* El descanso se rellena casi al instante (10 s durmiendo, o al llegar la
   noche): pese a que ahora baja con el tiempo (−4/h), sigue siendo fácil de mantener.
2. *(Compartida)* El clima siempre vale 100: un tercio de la velocidad no se puede perder.
