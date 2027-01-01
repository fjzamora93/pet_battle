# Reglas de cuidado de la mascota

Este documento recoge las reglas de **cuidado** de la mascota (necesidades, cría, rareza,
tienda, pantalla del reloj y ciclo del día) **tal y como están implementadas** en el código. Cada vez que cambie
una regla o un valor de balance, hay que actualizarlo aquí (ver CLAUDE.md). Las reglas del
combate están en [reglas-de-combate.md](reglas-de-combate.md). Lo que comparten los dos
sistemas (cómo los cuidados afectan a los stats de combate y cómo el combate desgasta las
necesidades) está en ambos documentos.

Última actualización: 2027-01-01 (el **señuelo** pasa a ser una **defensa de la torre**: se colocan mascotas del equipo en los puntos de apoyo de un mapa pagando oro de la partida, atacan solas y sin moverse, y el oro también compra las mejoras aprendidas; sin cartas; récord del equipo. Antes, el mismo día: omitir el tutorial da un equipo de 3 pájaros adultos; en depuración, botón de resetear la partida. Antes, el 2026-12-27: el señuelo y las prácticas se manejan con **tres modos**, sin joystick; **las mejoras aprendidas funcionan siempre**, sin puntos de habilidad; las cartas del señuelo, dos al azar. Antes, el 2026-12-26: nueva especie: el **trepador azul**, épica de tierra. Antes, la **barra de energía** ya no tiene botón en los cuidados: se ofrece al ir a combatir sin energía o al tocar la Energía; tocar una mascota abre sus **Necesidades**, y tocar una necesidad la explica; la cría hereda todas las mejoras asignadas de los dos; ventanas de huevos sin desplazamiento vertical; los cofres se abren con una animación; el señuelo usa las habilidades equipadas y los mandos del combate. Antes, herencia de las mejoras que se bloquean entre sí. Antes, 2026-12-25: botón **Omitir tutorial** en las opciones. Antes, el mismo día: **cría**: siempre hay huevo, la cría nace con una estrella más que su mejor padre, hereda todo lo de los dos y ellos se van; el **máximo de 5 mascotas** es por bioma; el modo de pruebas empieza eligiendo jefe, con solo lo desbloqueado hasta él, y el de todo desbloqueado abre también el bioma de pago. Antes, el mismo día: **elementos de los biomas**: arboleda, agua y forraje a elegir en la pestaña Decorar; el estanque y el riachuelo sirven para bañarse. Antes, el mismo día: **diez biomas**: nuevos el bosque mediterráneo, la dehesa, la estepa, la ribera y el urbano; el bosque pasa a llamarse bosque atlántico y el altiplano, alta montaña; reparto de especies rehecho. Antes, el mismo día: cambios de elemento y rareza: **avión común** a aire ★ (y una de las iniciales, también en el tutorial, en vez de la lavandera), **lavandera** a luz ★★, **mito** a luz ★★★, **mosquitero** a aire ★★★ y **jilguero** a fuego ★★. Antes, el mismo día: el polluelo con la especie ya decidida pide en su bocadillo una comida concreta, sin el texto de que le falta comer; dos elementos secundarios en las épicas y las legendarias. Antes, el mismo día: el **modo de pruebas** desbloquea todas las especies y los biomas, menos el de pago, también desde un punto de la campaña; flechas en la fila de especies del huevo. Antes, el mismo día: el **zarapito real** sustituye al ánade real, con dieta y biomas propios; los ánades de las partidas guardadas pasan a zarapitos. Antes, el mismo día: **45 especies**: el avión común (aire ★★) y la curruca capirotada (oscuridad ★★), nuevas, y la curruca de antes pasa a llamarse «Curruca cabecinegra». Antes, 2026-12-24: **cartas de especies** en vez de vencer al jefe o pagar por desbloquearlas, con nivel de especie; cuatro especies iniciales; huevos de 5 min y polluelos de 15; toda espera a 1 diamante por minuto; se empieza con 85 diamantes; sugerencia de barra de energía; el modo de pruebas pasa a las opciones, solo en compilaciones de depuración. Antes, el mismo día: 43 especies: al menos una de cada rareza por elemento; tutorial de dos jefes que acaba con el señuelo, una pluma y la primera mejora, con 70 diamantes para acelerar las esperas, que ya duran lo normal; vidas del señuelo bajo la mascota. Antes, el mismo día: para crecer, el polluelo necesita que pase su tiempo y haber comido; huevos del tutorial de 10 s; cuentas atrás encima del huevo y del polluelo; cambiar el nombre desde Info; prácticas antes del primer combate. Antes, el mismo día: tutorial de los tres primeros pájaros; botón Migrar; el petirrojo y la gaviota reidora también viven en la pradera; el señuelo, rehecho: sin virutas, resistir es fallar la mitad, carta a elegir cada 5 oleadas, dificultad según la mascota, ánimo para todas y reto diario de 20 oleadas cada 20 h con cambio de mascota y cofre con pluma. Antes, el 2026-12-23: cada comida llena como poco un tercio de la barra de hambre; comer sin más y el baño ya no avisan; el señuelo da ánimo por tiempo jugado (+10 cada 10 s) y sus primeras oleadas solo traen señuelos que la mascota puede romper. Antes, el 2026-12-22: el señuelo pasa a ser incremental: vidas, capas, 12 tipos con debilidades y resistencias, reloj creciente, modificadores, cartas y virutas, cambio de habilidades y reto diario. Antes, el mismo día: la pestaña elegida lleva el borde dorado de acento; la tienda usa las mismas pestañas de carpeta laterales. Antes, el mismo día: combatir vuelve abajo a la izquierda, bajo los cuidados; la pestaña Combate lleva fijos abajo Libro de habilidades y Plumas; las pestañas del cajón se reparten todo el alto. Antes, el mismo día: las pestañas del cajón pasan a ser de carpeta; la pluma recogida enseña el nombre de su rareza y sus estrellas en el color de la rareza. Antes, el mismo día: el cajón lleva sus pestañas en vertical, con icono, a su izquierda y la flecha de plegarlo arriba; Liberar solo al fondo de Info; Combate trae los tres huecos de habilidades —tocarlos abre el libro— y los botones de combatir y de la bolsa de plumas, que dejan la columna de cuidados y la esquina; tocar una mascota abre su Info; tocar el suelo lleva allí a la seleccionada; la tienda va en el orden huevos, especies, diamantes y oro; la pluma recogida enseña su rareza en estrellas. Antes, el mismo día: sobre cada mascota, el escudo de su rareza con su nivel y su nombre, más grandes en la seleccionada; la barra de nivel de arriba desaparece y su ficha pasa al cajón, con tres pestañas: Necesidades —con la i de las explicaciones—, Combate e Info; la pluma del suelo es solo su sprite y al recogerla se ve en grande; volver desde el árbol lleva a la bolsa; todo gasto de diamantes se confirma en una ventana. Antes, el mismo día: las plumas pasan a ser un consumible: cada una es un elemento (8, con su sprite) y una rareza (5, el color del marco); la bolsa es una cuadrícula 8 × 5 con cuántas hay, y se gastan desde el árbol de mejoras; sin álbum. Antes, el mismo día: repaso de la interfaz: menús y diálogos a todo el alto de la pantalla; la tienda tiene cuatro pestañas (Diamantes, Oro, Huevos, Especies) en una sola fila con los saldos y la X, y los biomas van en su propio panel; solo el contador de diamantes lleva "+"; textos recortados. Antes, el mismo día: la pluma solo la recibe una mascota cuyo **elemento primario** sea el del ave que la soltó; el secundario no cuenta. Antes, el mismo día: el jugador elige la mejora que enseña cada pluma, en orden; regla: la pluma mejora la habilidad del **elemento primario del ave que la soltó** y del nivel de su rareza; en el modo de pruebas cada ave suelta una pluma cada minuto. Antes, el mismo día: las plumas ya no dan puntos de habilidad: una pluma de N estrellas **enseña** una mejora de una habilidad de nivel N, con su tiempo de entrenamiento; asignar o quitar el punto es al momento. Antes, el mismo día: especies en dos pasos: vencer a su jefe la pone a la venta y hay que comprarla (con oro según su rareza, o diamantes las de pago); a un huevo que ya tienes se le puede fijar la especie con diamantes; entrenar una mejora **sube** el ánimo (+10/h). Antes, el mismo día: la moneda de pago pasa a ser el **diamante**, con su propio documento, [diamantes-y-pagos.md](diamantes-y-pagos.md); la ficha de la urraca lleva un "¿Sabías que…?"; las especies de pago solo se desbloquean comprándolas; la que entrena una mejora no juega al señuelo, ni lo pide, ni desea pelear. Antes, el mismo día: **ámbar**, la moneda de pago: tienda unificada con pestañas, paquetes de pago simulado, oro y barras de energía con ámbar, un bioma (altiplano) y tres especies de pago, huevo a elegir; **esperas**: los huevos de la tienda se incuban (30 min, el primero 30 s), el polluelo crece por **tiempo** (1 h) y no por comidas, y las mejoras de habilidad se entrenan; todo se puede acelerar con ámbar; el cofre trae algo de ámbar; el modo de pruebas empieza con 1000. Antes, el 2026-12-21: elección del rival sin la lista de especies que pueden salir; el play de la elección del rival y de la del equipo, solo el icono, más grande y sin marco. Antes, el mismo día: en los entrenamientos del modo de pruebas, el doble toque quita la pasiva o la manual elegidas del rival. Antes, el mismo día: vida por nivel: 100 + 10 por nivel, y la satisfacción global da la parte con la que se empieza; el jefe, a tu nivel, con 12 por nivel; el daño ya no sube con el nivel (5 por golpe, lo suben las mejoras); dos activas del mismo nivel pueden ir equipadas (lanzar la manual sigue dejando la automática en enfriamiento completo); los jefes llevan una activa de las 1-3 y otra de las 4-6, como los demás rivales; libro: el botón del árbol enseña los puntos libres, las mejoras equipadas en una tarjeta, el efecto del elemento en una caja azul, un toque en un hueco lo selecciona y doble toque lo vacía, sin el modal del hueco, y el doble toque en una habilidad la pone en el hueco libre o en el seleccionado; aviso de especie desbloqueada al vencer a un jefe; huevo: fila de especies del bioma por rareza (siluetas para las bloqueadas; elegibles solo en el modo de pruebas), botón Crear mascota a todo el ancho y sin textos de ayuda. Antes, el mismo día: huecos del libro llamados Pasiva, Habilidad 1 y Habilidad 2; la habilidad 2 está bloqueada, con candado, hasta aprender el primer cono (en el modo de pruebas, abierta); doble toque en una equipada la quita; huecos vacíos en gris; el árbol de mejoras va a la derecha del nombre; descripción por párrafos con el efecto del elemento en una caja aparte; árbol de mejoras con los puntos siempre a la vista, sin botones de zoom y con fondo de cielo estrellado y constelaciones; especies bloqueadas hasta vencer a su jefe (al empezar, las comunes); el charco se deja aunque ninguna quiera bañarse. Antes, el mismo día: libro de habilidades simplificado: sin cabeceras P1, P2, 1…6, las pasivas sobre morado, iconos más grandes, los tres huecos en una fila con un modal para quitar la habilidad, pasarla al otro hueco o intercambiar automática y manual, y el detalle con el botón del árbol, los números y la descripción; cajón del bioma con pestañas Necesidades, Combate e i, dos stats por fila y plumas y libro siempre a la vista; el nivel del modo de pruebas se cambia en la ficha de la insignia; barra lateral del combate sin cajas, con los stats en dos columnas y las habilidades en iconos; menos márgenes en los diálogos. Antes, el mismo día: árbol de mejoras a pantalla completa, con arrastre en los dos ejes y zoom, flecha para volver al libro y, en la partida normal, «?» en las mejoras sin desbloquear; en el modo de pruebas, todas las mejoras se desbloquean en cualquier orden; ficha de la mascota en un modal al tocar la insignia de nivel, con los biomas de su especie, el sueño y la comida en iconos; diálogos de modo de partida y de combate solo con sus botones. Antes, el mismo día: modo de pruebas: nada cuesta oro, tampoco los huevos; cajón de la derecha de todo el alto, que se abre y cierra solo en horizontal, y cámara horizontal que sigue a la mascota seleccionada; icono del señuelo de acero con contorno; la ficha de la mascota se abre tocando su insignia de nivel, sin flecha. Antes, el mismo día: pantalla del bioma: cajón a la derecha, abierto de entrada y que se cierra con una flecha, con los estados de la mascota, el libro de habilidades y la bolsa de plumas; el señuelo, en la tarjeta de los cuidados, con botones más pequeños que no tapan la barra de arriba; modo de pruebas: todos los biomas abiertos. Antes, el mismo día: señuelos de acero (3 de vida), hierro oxidado (2) y madera (1), que cambian de material al perder cada vida. Antes, el mismo día: cinco biomas: pradera, bosque, costa, humedal y altiplano, todos ilustrados; fuera la montaña, el prado, el bosque de coníferas y la tundra, con las especies repartidas de nuevo y las partidas guardadas migradas. Antes, el mismo día: baño en el charco en lugar de la ducha: con el agua se deja un charco en el suelo, la mascota va sola a bañarse y queda con el aseo lleno; se seca a los 15 s. Antes, el mismo día: vínculo: con 3 corazones, trucos en el bioma (voltereta, giro y bailecito); con 5, el escudo de nivel va sobre un corazón. Antes, el mismo día: equilibrio de la comida: las caras sacian más por ración (20, 35, 50 y 60) y alimentar una mascota cuesta de 8 a 11 de oro al día; rutina diaria con 3 tareas, racha y cofres (oro, barras de energía, manjares y huevos gratis); barras de energía, que llenan la energía al momento. Antes, el mismo día: energía: dormida recupera 1 por minuto (30 min = 3 duelos) y despierta en su horario de sueño pierde 1 cada 10 s, pidiendo dormir en rojo y con aviso; con menos de 10 de energía no se puede luchar; el señuelo no gasta energía; fuera el pico y las garras: el duelo solo tiene el frenesí. Antes, el mismo día: horario de sueño por especie: se duermen y despiertan solas a sus horas, la energía no baja sola en su horario de estar despierta y la siesta recupera la energía en 30 min, con +1 de vínculo si se completa; dormida no pelea; de noche ya no descansan todas; el vínculo solo baja con alguna necesidad a 0, así que desde todo a 100 no se pierde en al menos 12 h; huevo gratis si no queda ninguna mascota; comida más barata gratis si no hay ninguna adulta y no alcanza el oro. Antes, el mismo día: 4 necesidades: hambre, energía, ánimo y aseo, con el ritmo nuevo (−8, −4, −6 y −5 por hora); fuera el plumaje, el pico y las garras como necesidad y los mimos; peticiones con bocadillo; antojos; deseos; vínculo en corazones, que baja por descuido; regalos completos (plumas, monedas y manjar) según el vínculo; álbum de plumas; la comida cuesta oro (se empieza con 30); el duelo gasta energía y aseo; indicadores de bien cuidada en el bioma, el panel y la elección de equipo; daño ← hambre ×2 + aseo, confianza ← ánimo ×2 + aseo). 2026-12-20 (cada pluma de colección da 1 punto de habilidad en vez de desbloquear mejoras; el pato mandarín pasa a ser el ánade real, con las mismas reglas; nombre por defecto: el nombre común de la especie; rareza en estrellas al elegir especie en el modo de pruebas; minijuego del señuelo, sección 2; las plumas regaladas caen al suelo del bioma y se quedan hasta que se recogen; mejoras sin árbol, con Tamaño y Enfriamiento en todas; las plumas de 1★ también mejoran la pasiva 1; regalos: las mascotas bien cuidadas regalan plumas de colección de su especie, con una bolsa para dárselas a una mascota y desbloquear mejoras; quitado el modo defensa: el combate ya no desgasta necesidades ni hay reserva; modo de pruebas: no se gana experiencia, el nivel se sube y baja a mano en el panel de la mascota; rareza por especie, ya no al azar por mascota, y el polluelo crece con más probabilidad a las comunes; todos los biomas se pueden comprar y visitar, con un botón de biomas arriba a la izquierda; bien cuidada: +50 % de oro en el duelo y experiencia proporcional al cuidado; modo de pruebas: al comprar un huevo se elige su especie, y las adultas salen ya crecidas; 3 especies nuevas: chotacabras, cárabo común y garza bueyera; 16 especies nuevas: milano real, alcaudón, gorrión, pájaro carpintero, mito, curruca, petirrojo, estrilda común, vencejo, jilguero, mosquitero, mirlo, flamenco, pato mandarín, focha común y gaviota reidora; comida nueva: pescado). 2026-12-19 (sin frenesí si alguno de los que luchan lleva 3 habilidades equipadas; pantalla principal: cuidados juntos en una tarjeta, botón de combatir más grande con espadas sobre escudo, huevo junto al engranaje y el libro solo abajo a la derecha). 2026-12-15 (modo de pruebas: necesidades siempre al máximo).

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
- Rutina diaria y racha: `shared_features/pet_status/domain/DailyRules.kt`.
- Cartas y nivel de especie: `shared_features/species_cards/domain/SpeciesCardRules.kt` y `SpeciesLevels.kt`.
- Diamantes, tienda de pago y aceleradores: `shared_features/diamonds/domain/DiamondRules.kt` (ver
  [diamantes-y-pagos.md](diamantes-y-pagos.md)); esperas del
  polluelo y de las mejoras: `GrowthRules.kt` y `TrainingRules.kt` (en `shared_features/pet_status/domain/`).
- Ciclo del día: `core/time/DayCycle.kt`; horario de sueño: `shared_features/pet_status/domain/SleepRules.kt`
  y `shared_features/pet_species/domain/SleepRhythm.kt`.

---

## 1. Necesidades de la mascota

Su mantenimiento. Todas van de 0 a 100. **El tiempo es absoluto y común**: todas las
mascotas viven en tiempo real a la vez, estén seleccionadas o no y en cualquier bioma (y
también mientras la app está cerrada).

Son **4 necesidades** que dependen del jugador, cada una con **una sola forma de cuidarla**, y 2
ambientales. El plumaje y el pico y las garras ya no existen.

### Resumen: qué mueve cada necesidad
| Necesidad | Baja con el tiempo | Se cuida con | Stat de combate |
|---|---|---|---|
| **Hambre** (saciedad) | −8/h | Comida de su dieta (sección 5; con su antojo, más) | Daño (peso 2) |
| **Energía** | **No baja sola** en su horario de estar despierta; **−1 cada 10 s** si está despierta en su horario de sueño. La gasta el duelo (−10); con menos de 10 no puede luchar | Dormir: **+1 por minuto** (sola en su horario de sueño, o una siesta) | Velocidad |
| **Ánimo** | −6/h (+50 % por cada necesidad descuidada); **entrenando una mejora no baja: sube +10/h** | El señuelo (+10 cada 10 s jugando, a **todas** las mascotas), las peticiones o deseos cumplidos (+5) y entrenar una mejora | Confianza (peso 2) |
| **Aseo** | −5/h | Baño en el charco: aseo lleno | Daño y confianza (peso 1 en cada uno) |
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
  nada**, no tienen deseos ni regalos, **nada cuesta oro** (la comida, los huevos y los biomas, todos
  abiertos salvo el **de pago**, sección 5) y el combate no gasta necesidades. Cada vez que se entra
  en él se empieza con **1000 diamantes** (`DiamondRules.TEST_MODE_DIAMONDS`; como todo el modo, no se
  guarda). Las **esperas** (incubar, crecer, entrenar) corren igual que en la partida normal y se
  aceleran con esos diamantes. En la
  partida normal todo funciona como se describe aquí.
- **Nombre**: si al comprar un huevo no se escribe ninguno, la mascota se llama como el nombre común
  de su especie ("Polluelo"; en el modo de pruebas, la adulta elegida: "Mito", "Cárabo común"…), que
  sale de pista en el campo; si ya hay otra con ese nombre, con un número detrás ("Mito 2").
  Máximo 20 caracteres (`GameRules.defaultName`, `MAX_NAME_LENGTH`).
- **Diálogo del huevo** (`PetNameDialog`): arriba, una fila con un **huevo sorpresa** (primero) y
  las **especies que viven en ese bioma**, de la más común a la más rara, con su rareza en estrellas
  y su precio en diamantes (con desplazamiento horizontal y flechas a los lados si no caben). Las aún **bloqueadas** (sección 3)
  salen como una **silueta negra** sin nombre y no se pueden elegir. Debajo, el campo del nombre,
  cuánto se incuba y el botón:
  - con el **huevo sorpresa** elegido (por defecto si se abre desde la tarjeta "Huevo sorpresa" de la tienda):
    **Incubar huevo · N de oro** (o *gratis*); su comida favorita decidirá la especie (sección 3);
  - con una **especie** elegida: el botón verde **Incubar huevo · N diamantes** (huevo a elegir,
    sección 5); el polluelo crecerá seguro a esa especie.

  Sin botón de cancelar: se cierra con la X o atrás.
- **Huevos en el modo de pruebas**: además, un interruptor **Adulta al instante (pruebas)**: con él,
  en vez de la fila sale una **cuadrícula con desplazamiento vertical** con el **polluelo** delante
  y todas las desbloqueadas, y el botón **Crear mascota** la añade **al momento**, sin incubar (si es
  una adulta, en su nivel 0 y en el bioma actual; `GameRules.hatch` con `species`). Sin él, el huevo
  se compra como en la partida normal (incubándose).
- **Dormida** todo lo que baja con el tiempo baja al **40%**, y la energía se recupera. De noche
  ya no descansan todas: cada especie duerme a sus horas (abajo, "Horario de sueño").
- **Descuido**: hambre, energía o aseo por debajo de **20** cuentan como descuidadas; cada una hace
  que el ánimo baje un 50% más rápido. Las horas con alguna necesidad **a 0** bajan el **vínculo**
  (sección 1, "Vínculo").
- **El polluelo** no puede jugar al señuelo, así que su **ánimo no baja** con el tiempo.
- **Entrenando una mejora**, el ánimo **sube** (+10/h) en vez de bajar: entrenar cuenta como
  entretenimiento (no juega al señuelo, ni lo pide, ni desea pelear; sección 2).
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
  - de su dieta: sacia lo que dé esa comida (sección 5, de +34 a +60: **como poco un tercio de la
    barra**); con su **antojo**, × 1,6;
  - el **manjar** (sección 1, "Regalos"): +60 a cualquier especie, y cuenta como su antojo;
  - fuera de su dieta: no sacia ni hace nada más;
  - **comer no ensucia**;
  - el polluelo come de todo (nunca hay comida ajena para él);
  - con saciedad < 75 cuenta como "con hambre"; comer sin más **no avisa** (solo avisan el antojo
    y la comida que no es de su dieta).
- **Limpiar (baño en el charco)**: con el agua en la mano, **tocar el suelo deja un charco** ahí
  (gratis; `GroundPuddles`). Las mascotas **van solas** a bañarse (`GameRules.wantsBath`):
  - la **seleccionada**, si le falta algo de aseo;
  - las **demás**, solo si **piden un baño** (su bocadillo, aseo por debajo de 50);
  - ninguna dormida ni los huevos. El charco **se deja siempre**, aunque ninguna quiera bañarse:
    se queda en el suelo hasta que se seca (o hasta que llegue alguna que lo quiera).
  - **Una por charco:** vuela al charco libre más cercano y se posa en medio; si está ocupado, las
    demás esperan a que quede libre. Comer va antes: la que va a por comida no va al charco.
  - **El baño dura 2,6 s:** chapotea aleteando, hundida un poco y salpicando gotas, y los últimos
    0,6 s se sacude. Al acabar, **aseo lleno** (100) de una vez (`CareRules.bathe`), sin aviso (se
    ve). Si pedía un baño, cuenta como petición cumplida (con su premio).
  - **El charco se seca a los 15 s** de dejarlo o de que alguna empezara o terminara de bañarse en
    él (`GameRules.PUDDLE_DRY_MS`), encogiendo los últimos 2 s. Como mucho hay **2** a la vez
    (`MAX_PUDDLES`): uno más seca el más antiguo. No se guardan en la partida ni viajan de bioma.
  - **Cómo se ve:** dibujado por código (un óvalo irregular, distinto en cada charco), más pequeño
    al fondo. Refleja el cielo del bioma del revés, moviéndose con las nubes, y del revés y tenues
    a los pájaros que tiene encima o justo detrás; tiene orilla de tierra mojada, brillo y ondas
    (más y más rápidas mientras alguna se baña). De noche se oscurece solo a medias.
  - Tras bañarse, 2 s sin volver a un charco.
  - **Agua natural:** si el bioma tiene **estanque o riachuelo** (sección 5, Decorar), basta con **tocarlo**, sin
    coger el agua: durante 15 s (lo que dura un charco) van a bañarse allí la seleccionada, si le falta aseo, y las que lo
    pidan. Las reglas son las del charco: de una en una y con el mismo aseo. No se bañan solas si no se toca.
- **La suciedad se ve:** con el aseo por debajo de **60**, el sprite lleva manchas de barro, más
  cuantas menos le quedan (hasta 8 a aseo 0).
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
| **Crepuscular** | 1:00–4:00 y 13:00–16:00 | Mirlo, petirrojo, zarapito real y flamenco |
| **Nocturna** | 12:00–18:00 | Mochuelo, cárabo común y chotacabras |

El polluelo de cría tiene el ritmo de la especie a la que crecerá. Se ve en su ficha (pestaña Info
del panel de la mascota), en "Sueño", con un sol o una luna y sus horas.

- **Al empezar su horario de sueño se duerme sola**, y al acabarlo **se despierta sola**, también
  con la app cerrada (la puesta al día va minuto a minuto con la hora de cada momento).
- **En su horario de estar despierta la energía no baja sola**: solo la gasta el duelo (−10). El
  señuelo no la gasta.
- **Se la puede despertar** en su horario de sueño (por ejemplo, para luchar); entonces sigue
  despierta hasta su próximo horario de sueño, pero mientras esté en él **pierde 1 de energía cada
  10 s** (`PetNeedsBalance.ENERGY_DECAY_PER_HOUR`; de 100 a 0 en menos de 17 min), **pide dormir**
  con el bocadillo en rojo y, al despertarla, sale el aviso de que necesita dormir. Volver a
  dormirla no da premio (no se puede ganar vínculo despertándola y durmiéndola).
- **Se la puede dormir cuando quieras**: fuera de su horario es una **siesta**. Dormida recupera la
  energía en tiempo real, **1 punto por minuto** (`SLEEP_ENERGY_REGEN_PER_HOUR`; 30 min dan 30, lo
  justo para 3 duelos) y, de una siesta, **se despierta sola al llenarla**. Dormida en su horario
  sigue dormida aunque esté llena, hasta que acabe.
- **Para luchar** hace falta estar despierta y con al menos **10 de energía** (lo que gasta un duelo;
  `PetNeedsBalance.MIN_FIGHT_ENERGY`, `GameRules.canFight`).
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
| Sueño | Energía < 50, o despierta en su horario de sueño (siempre en rojo) | Luna | Acostándola (solo da premio si le faltaba energía) |
| Baño | Aseo < 50 | Gotas | Bañándose en un charco |
| Practicar | Ánimo < 50 (no en el polluelo ni mientras entrena una mejora) | Diana | Derribando al menos un señuelo |

- **Urgencia:** el borde del bocadillo es blanco por debajo de 50, **ámbar** por debajo de 30 y
  **rojo** por debajo de 15. El de un deseo, dorado.
- **Cumplirla:** salta de alegría (con corazones), **+5 de ánimo** y **+1 de vínculo** (+2 si
  comió su antojo). Sale el aviso.
- **Ignorarla:** no pasa nada extra; la necesidad sigue bajando.
- Las peticiones se calculan (no se guardan).

### Antojos
`CravingRules`. Cuando la saciedad baja de **50**, la mascota pide **una comida concreta**: su
**antojo** (se guarda en `PetEntity.craving` y se quita al volver a 50 o más). El polluelo con la especie ya decidida lo tiene
desde que nace hasta que come.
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
  - **¡Quiero pelear!** (solo adultas, y no mientras entrenan una mejora, que no pueden combatir): se cumple al **luchar un duelo** con ella, se gane o se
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
| Señuelo: 10 / 25 derribados en la partida (solo las que han jugado; una vez por mascota cada 4 h) | +2 / +3 |

- **Baja por descuido:** **−1 por cada hora** en que alguna de sus 4 necesidades está **a 0**
  (`PetNeedsBalance.BOND_LOSS_THRESHOLD`; también con la app cerrada). Nunca baja de 0. Así,
  **desde todo a 100 no se puede perder vínculo en al menos 12 h**: el hambre, la que más rápido
  baja, tarda 12,5 h en vaciarse (lo comprueba un test; si se cambia el ritmo, hay que mantenerlo).
- Al ganar o perder un corazón sale un aviso.
- **Qué desbloquea** (solo se ve; nada cambia los stats):
  - **2 corazones:** empieza a traer **regalos** (abajo), y cuantos más tiene, más probables.
  - **3 corazones: trucos.** En el bioma, cada vez que termina de descansar y va a echar a volar,
    con un **35 %** de probabilidad (`BondRules.TRICK_CHANCE`) hace antes un truco al azar: una
    **voltereta** (salta y da una vuelta entera en el aire), un **giro** (se da la vuelta sobre sí
    misma dos veces) o un **bailecito** (saltitos de lado a lado con las alas abiertas). Son los
    mismos para todas las especies y están hechos moviendo sus fotogramas de siempre (sin dibujos
    nuevos). Volar, comer, tocarla o dormirse cortan el truco. También en el reloj.
- **No afecta a los stats de combate.**

### Regalos
`GiftRules`. (En el modo de pruebas no hay estos regalos: cada adulta suelta una pluma cada minuto,
sección 4.) Cada **8 h**, cada adulta de la partida normal tira un dado si tiene **2 corazones o
más**, está **bien cuidada** (sección 2) y **no tiene un regalo suyo sin recoger**:

| Corazones | 2 | 3 | 4 | 5 |
|---|---|---|---|---|
| Probabilidad | 30 % | 40 % | 50 % | 60 % |

| Regalo | Probabilidad | Qué es |
|---|---|---|
| Pluma | 40 % | Una pluma de su elemento primario (sección 4): a la bolsa |
| Monedas | 40 % | De 5 a 10 de oro |
| Manjar | 20 % | Comida rara que se guarda (`GameStateEntity.rareTreats`) y sale en el selector de comida con su cantidad. Gratis. La acepta cualquier especie: +40 de hambre y cumple cualquier antojo o antojo especial |

El regalo **cae al suelo del bioma** junto a la mascota, con un brillo dorado que late
(`GameStateEntity.groundGifts`), y se queda ahí **hasta que se recoge** con un toque. Al
recogerlo sale el aviso ("¡X te ha regalado…!"). Funciona igual con la app cerrada. La primera
tirada solo pone en marcha el reloj.

### Rutina diaria y racha
`DailyRules` (solo en la partida normal). Botón de la **estrella** arriba a la izquierda (con una
moneda encima si hay un cofre por abrir).
- **Cada día** (fecha local) salen **3 tareas** al azar de esta lista; con solo polluelos, solo las
  que se pueden hacer sin luchar (sin las marcadas con *):

  | Tarea | Cuenta |
  |---|---|
  | Cumple 3 peticiones | Cada petición de necesidad cumplida |
  | Dale su antojo 2 veces | Cada antojo dado con hambre |
  | Derriba 15 señuelos en una partida * | La mejor partida del día |
  | Completa una siesta * | Acostada cuando pedía dormir y despierta sola |
  | Gana un duelo con una mascota bien cuidada * | La ganadora, bien cuidada al entrar |
  | Cumple un deseo | Cada deseo cumplido |
  | Da de comer 5 veces | Cada comida de su dieta |

  Al completar una sale un aviso, y al completar las tres, otro.
- **Las tres hechas:** la **racha** sube 1 y se gana un **cofre**, que se guarda hasta abrirlo en la
  ventana de la rutina: se toca, tiembla, salta la tapa y salen los premios uno a uno (`DailyChestDialog`, `TreasureChest`). Trae **15 de oro** y un extra al azar: **2 barras de energía** (50 %), **un
  manjar** (25 %) o **10 de oro más** (25 %). Además, siempre, **2 diamantes** (`DailyRules.CHEST_DIAMONDS`)
  y **un paquete de cartas normal**.
- **Premios de racha** (en el cofre del día que se alcanza): **3 días**, 3 barras de energía; **7**,
  un **huevo gratis**, **5 diamantes** y un **paquete de cartas especial**; **14**, 3 manjares, 30 de oro, **10 diamantes** y un
  **paquete legendario**; después, **cada 7 días** (21, 28…), un huevo gratis, **5 diamantes** y un paquete especial. Los huevos gratis se guardan (`GameStateEntity.freeEggs`) y se gastan al comprar el siguiente.
- **Perder un día deja la racha a la mitad**, no a 0 (por cada día perdido, otra vez a la mitad).
- **Barras de energía** (`GameStateEntity.energyBars`): dar una a una mascota le **llena la energía al
  momento** y la despierta (`CareRules.useEnergyBar`); no se ofrece si ya la tiene llena. No cuenta como
  petición cumplida.
- **Sin energía** (despierta y con menos de 10; `GameRules.isExhausted`): un aviso lo dice, sin ventana. La **barra de energía**,
  que se la llena de golpe, se ofrece en dos sitios: al **intentar que combata** (al tocarla en la elección de equipo, o al
  querer combatir si ninguna puede por falta de energía; `EnergyBarDialog`) y al **tocar su Energía** en la pestaña Necesidades,
  aunque no esté a cero (`EnergyBarOffer`). Si no quedan, deja comprar una y dársela en el mismo toque (5 diamantes).
- En el reloj no se ve la rutina ni se usan barras, pero lo que se hace allí (comer, peticiones,
  deseos) cuenta para las tareas.

### En el panel de la mascota
En el bioma está en el cajón de la derecha (sección 6), con sus pestañas en vertical a su izquierda y
sin el nombre (que ya sale sobre la mascota); en el reloj, plegado solo es una flecha y las pestañas
van en fila arriba. Tres pestañas:
**Necesidades** (sus **corazones de vínculo**, la satisfacción global, si está **bien cuidada**
—"♥ Bien cuidada"— o qué le falta —"Le falta: …"—, y hambre, energía, ánimo, aseo, social y
clima, dos por fila; **tocar una** abre una ventana corta con cómo sube, cómo baja y en qué perjudica si baja, y en la Energía,
además, la barra de energía; `NeedInfoDialog`), **Combate**
(sus stats y, en el bioma, debajo, sus **tres huecos de habilidades** —Pasiva, Habilidad 1 y
Habilidad 2, con el icono de la equipada, gris si está vacío y con **candado** si aún está bloqueado;
tocar cualquiera abre el libro de habilidades en esa— y, **fijos abajo** (no se desplazan con lo
demás), dos botones rectangulares en una fila de todo el ancho: **Libro de habilidades** y **Plumas**,
la bolsa) e **Info** (su ficha, abajo, y al fondo de todo los botones de **migrar** y **liberarla**: solo ahí). Sin ninguna mascota, el cajón no sale.

En el bioma, junto al nombre de cada mascota **bien cuidada** sale un **corazón rosa** (solo en la
partida normal).

La pestaña **Info** es la ficha de la mascota (`PetSheet`; en el modo de pruebas, con los botones − y
+ para cambiar su nivel a mano): arriba, el escudo de su rareza con su **nivel** y la barra de
**experiencia** ("XP actual / la del siguiente nivel"; el polluelo, "Crece en …", y la que entrena una
mejora, "Entrenando · …", las dos con un **reloj de arena** que abre la espera para acelerarla con
diamantes); debajo, su **nombre** (con un **lápiz**: abre una ventana para cambiarlo, con las mismas reglas
que al ponerlo: ni vacío, ni muy largo, ni repetido; `GameRules.renamePet`), especie, rareza,
su **elemento primario** y los **secundarios** (las habilidades están en el libro), **Bioma** (los
biomas en los que puede vivir su especie, `PetSpecies.biomes`), **Sueño** (su horario de sueño) y,
con sus iconos, las comidas que come. Al fondo, juntos, **Migrar** y **Liberar**.

**Migrar** (`GameRules.migratePet`, `MigrateDialog`): muda a la mascota a otro bioma en el que pueda
vivir su especie (`PetSpecies.biomes`; un polluelo, a cualquiera). Es **gratis** y al momento. Los
biomas que aún no se han comprado salen con candado y su precio, y tocarlos abre el panel de Biomas. Los
pájaros del tutorial no se mudan ni se liberan hasta que acaba.

## 2. Cuidados y combate (compartido con reglas-de-combate.md)

**Cómo afectan los cuidados al combate.** Cada mascota tiene cuatro stats de combate. Daño,
velocidad y confianza rinden su **total** (el mismo en todos los niveles) menos lo que restan sus
necesidades (todas al 100% = rinde el total). El rango es fijo por especie. La **vida** con la que
empieza el duelo es **100 + 10 por nivel** por su satisfacción global. En el **modo de pruebas** las
necesidades están siempre al máximo, así que sus stats están siempre a tope (y en el duelo sale
con la vida llena).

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
  nombre en el bioma, en el panel de la mascota y en la **elección de equipo** (una nota dice si el
  equipo se lleva el +50 %; de cada mascota se ven su especie, su nivel y sus elementos). Es también la
  condición de los regalos.
- **Experiencia según el cuidado:** la experiencia del duelo se multiplica por **1,5 × el nivel
  de cuidado** de la ganadora (la media de sus 4 necesidades, de 0 a 1): con todo lleno, × 1,5; a
  la mitad, × 0,75; sin cuidar, nada (`PetCare.xpFor`).
- **Regalos:** una adulta con vínculo y bien cuidada trae regalos, entre ellos **plumas** de su
  elemento primario, que se gastan para aprender mejoras de combate (secciones 1 y 4).
- En el **combate 1 contra 1 (duelo)**, la **vida** de la mascota es su **satisfacción global**
  (la media de sus 4 necesidades, social y clima): descuidada, empieza el duelo con menos vida,
  además de con menos daño, velocidad y confianza. El rival tiene siempre todas sus necesidades al
  máximo.
- **Frenesí:** el pico y las garras ya no existen. En el duelo, pasados los primeros **10 s** (la
  gracia), el daño de cada pájaro crece **+5 % por segundo** (×2 a los 30 s), salvo si alguno de los
  que luchan lleva 3 habilidades equipadas. Detalle en [reglas-de-combate.md](reglas-de-combate.md),
  sección 0.
- **Energía para luchar:** con menos de **10** no puede luchar (igual que dormida). Con poca sí
  lucha, pero más lenta (cada punto que falta, −0,5 % de velocidad: con 10, al 55 %).

**Cómo afecta el combate a los cuidados** (`CareRules.afterDuel`, solo en la partida normal):
- Cada mascota que ha luchado un **duelo** (también en la campaña y los entrenamientos) gasta
  **10 de energía** y **10 de aseo** (`PetNeedsBalance.DUEL_ENERGY_COST`, `DUEL_HYGIENE_COST`), se
  gane o se pierda.
- Si tenía el deseo **¡Quiero pelear!**, se cumple (+5 de ánimo, +2 de vínculo, +3 de oro).
- La ganadora gana **+1 de vínculo**.
- El **señuelo** no gasta energía; da ánimo (abajo).

Los totales de cada stat, el rango por especie y el resto del combate están en
[reglas-de-combate.md](reglas-de-combate.md).

**El señuelo (minijuego)** (`DecoyRules`, `DecoyRewards`, `DecoyScreen`; compartido con reglas-de-cuidado.md y
reglas-de-combate.md). Oleadas de señuelos por capas, con debilidades y resistencias por elemento, como **defensa de la torre**. Se abre con el botón del señuelo de la barra de acciones del bioma
(no con un polluelo ni dormida). Mientras la seleccionada **entrena una mejora**
([reglas-de-combate.md](reglas-de-combate.md), sección 1) el botón sale **apagado**, con un reloj de
arena: no puede jugar, aunque sí cuidarse. No le hace falta: **entrenar la entretiene** y su ánimo
sube mientras tanto (abajo).
- **Entrenando una mejora** (compartido con reglas-de-combate.md; `GameRules.advanceAll`): el ánimo no
  baja con el tiempo, **sube +10 por hora** entrenada (`PetNeedsBalance.TRAINING_HAPPINESS_PER_HOUR`),
  y con él su **confianza** en el combate. Al acabar, vuelve a bajar como siempre.
- **Defensa de la torre** (`DecoyDefense`, `DecoyDefenseRules`; módulo `features/decoy`, aparte del
  combate): no hay movimiento ni ataques a mano. Se **colocan mascotas** del equipo en los **puntos de
  apoyo** del mapa y atacan solas, **sin moverse**; los señuelos vuelan libres. Todo se maneja tocando:
  una mascota de la fila de arriba y luego un punto de apoyo libre (se marcan con aros dorados); tocar
  una colocada la selecciona (se ve su alcance) y abre a la derecha sus mejoras.
- **Mapas** (`DecoyMap`, `DecoyMaps`): de momento dibujados por código, a la espera de hacerlos con
  Scenario. **Arboleda** (9 puntos de apoyo) y **Roquedal** (8); cada punto es **suelo**, **rama** o
  **roca**, y se guarda en fracciones del ancho y del alto para que el mapa se estire con la pantalla.
  El normal va alternando los mapas con cada partida; el reto diario usa el del día (`dailySeed`).
- **Oro de la partida** (solo vale dentro de ella): se empieza con **55** (`START_GOLD`); cada capa
  quitada da **1** y cada oleada superada o aguantada, **12 + nivel** (`waveGold`). Se gasta en:
  - **Colocar** otra mascota: **20** la primera y **15 más** cada una de las siguientes (`placeCost`).
    Cada mascota se coloca una sola vez y no se puede mover.
  - **Comprar mejoras** de sus habilidades, solo las que esa mascota **ya ha aprendido** y en el orden
    de su rama: **10 / 15 / 20 / 25** según su rango en el árbol (`upgradePrice`). Valen solo en la
    partida.
- **Cómo atacan** (`DecoyDefenseRules.cooldownOf`, `rangeOf`, `attackOf`): cada habilidad equipada
  (la pasiva y las activas) dispara sola al señuelo **más cercano** a su alcance, prefiriendo los que son
  débiles a su elemento y evitando los que lo resisten. Recargas y alcances por columna (en lados de pájaro):

  | Columna | Ataque | Recarga | Alcance |
  |---|---|---|---|
  | Pasiva 1 (choque) | Golpea a los que pasan rozando | 0,8 s por señuelo | 1 |
  | Pasiva 2 (halo) | Pulso alrededor | 2 s | 1,8 |
  | Activa 1 (básica) | Proyectil | 1 s | 4,2 |
  | Activa 2 (corta) | Proyectil | 0,8 s | 2,8 |
  | Activa 3 (larga) | Proyectil | 1,2 s | 6,5 |
  | Activa 4 (cono) | Cono delante, al momento | 2 s | 3,2 |
  | Activa 5 (área) | Cae y estalla (radio 1,4) | 2,5 s | 5,5 |
  | Activa 6 (especial) | Cae y estalla (radio 2) | 3 s | 6 |

  La recarga sube si la mascota está cansada (velocidad de ataque por debajo del máximo, por sus
  cuidados). Las mejoras compradas cuentan: recarga, velocidad del proyectil, tamaño (agranda halos y
  conos), rebote, bifurcación, penetración, duración de los efectos y **daño** (cada punto de más es una
  probabilidad de quitar una capa extra). **La confianza cuenta**: si falla, «Falla». El frenado del
  agua frena al señuelo y la parálisis de la electricidad lo para (como mucho 1,5 s); su estado se pinta
  con la hoja de la habilidad que lo puso.
- **Dos modos**, que se eligen con dos botones grandes; la **i** de cada uno explica sus reglas. Luego se
  ve el equipo en una fila y las habilidades de la mascota tocada en otra; tocar un hueco abre su **libro**:

  | | Normal | Reto diario |
  |---|---|---|
  | Equipo | Todas las mascotas que pueden jugar | Igual |
  | Oleadas | Sin final | **20** (`DAILY_WAVES`), las mismas para todos ese día (`dailySeed`) |
  | Empieza en | El nivel de dificultad que toca al equipo (abajo) | El nivel 1 |
  | Cofre | Desde **10** oleadas (`NORMAL_GOAL`), y se puede seguir | Desde **5** oleadas, mejor cuantas más |
  | Pluma en el cofre | No | **Siempre una** |
  | Récord | El nivel más alto superado, **del equipo** (`DecoyRules.TEAM_RECORD`) | No tiene |
  | Cuántas veces | Las que se quiera | Una gratis cada **20 h** (con cuenta atrás en su botón); antes, por **2 diamantes** cada vez |

  Las 20 h (`DAILY_COOLDOWN_MS`) cuentan desde que se **empieza** el reto gratis; los pagados no tocan
  la espera. En el tutorial solo juega la mascota de la lección.
- **Dificultad del modo normal** (`DecoyRules.startLevel`): empieza **10 niveles** (`WARMUP_LEVELS`) por
  debajo del que le toca al equipo, para calentar, y como poco en el 1. El que le toca es el mayor
  entre el **récord** del equipo y el que se espera por su **puntuación** (`expectedLevel`: la
  puntuación misma). La puntuación del equipo (`teamScore`) es la media de las **3 mejores** (`scoreOf`: sus
  puntos de dificultad de la campaña —mejores habilidades y mejoras— más su nivel) más cuántas son
  (hasta 3). Cada oleada sube un nivel. Los números salen de una simulación
  ([simulaciones](simulaciones/README.md), paso 102).
- **Vidas:** se empieza con **20**. Al acabarse el tiempo de una oleada, los señuelos que siguen en
  pie **huyen** por la izquierda (1,2 s) y cada uno quita **tantas vidas como capas le quedan** (el gran
  señuelo, como mucho 10; `DecoyRules.escapeCost`). Con vidas, se sigue; con 0, se acaba la partida.
  El marcador de la derecha lleva la oleada, el tiempo, las vidas y el oro.
- **Reloj**: baja a la vista en el marcador. En los últimos **3 segundos** el número sale en grande y en
  rojo en la arena, **late** como un corazón y crece con cada segundo (`DecoyHeartbeat`).
- **Oleadas** (`DecoyRules.wave`; lo que sigue va por **nivel de dificultad**, que en el reto diario es
  el número de oleada). El reloj crece por tramos: 1–5, 10 s + 1 s por nivel; 6–10, 15 s + 0,5 s;
  11–20, 18 s + 0,5 s; desde el 21, 23 s + 0,25 s (tope 30 s). Los señuelos **entran por la derecha**,
  repartidos en el primer 35 % del reloj, y luego vuelan por toda la arena, rebotando en los bordes y
  cambiando de rumbo al azar cada 1,2–2,6 s. Las oleadas se **generan** con un presupuesto de capas
  (`DecoyDefenseRules.layerBudget`): el del señuelo de una mascota (`DecoyRules.layerBudget`: 3 en el 1,
  15 en el 10, 31 en el 20) **× 1,6**, y desde el nivel **12**, además, un **5 % más por nivel**
  (`GROWTH_FROM`, `GROWTH_PER_LEVEL`), para que sigan apretando cuando el equipo ya lo tiene todo.
  Cada tipo sale a partir de un nivel (madera 1, hierro 3, acero 5, hielo 6, fuego 7, piedra 9, sombra
  11, papel 12, plomo 14, nido 15, espejo 16), **uno antes por cada nivel de la mascota**, pero nunca
  antes del 3 (`DecoyRules.unlockWave`); la primera vez sale en cantidad (la mitad de las capas), con
  su aviso. Hasta el **11** solo salen tipos que **no resisten** alguna de las activas del equipo
  (`DecoyProfile`), y la oleada elemental y la noche también respetan eso. Desde el 12, una parte
  creciente puede ser de tipos que la resisten (3 % más por nivel, hasta el 40 %). Cada **10 niveles**,
  el **gran señuelo** (10 capas en el 10, 20 en el 20 y 5 más cada 10). Desde el 21 los señuelos vuelan
  un 2 % más rápido por nivel (hasta +40 %).
- **Capas y elementos** (`DecoyKind`): cada golpe quita **1 capa**, sea cual sea su daño; si el
  señuelo es **débil** al elemento del golpe, **2** («¡Eficaz!»); si lo **resiste**, el golpe solo
  acierta el **50 %** de las veces (`RESISTED_HIT_CHANCE`; si falla, «Resiste») y quita 1. Ninguno es
  inmune a nada. Las quemaduras, sangrados y demás efectos que duran no le quitan capas. El elemento
  del golpe es el de la habilidad (o el de la mascota, si no tiene). Su **zona de golpe** es un 60 %
  de su lado (`HIT_RADIUS`).

  | Señuelo | Capas | Débil a | Resiste | Otras |
  |---|---|---|---|---|
  | Madera | 1 | Fuego, Tierra | Agua | El más rápido de los de material (× 1,15) |
  | Hierro | 2 | Agua, Electricidad | Aire, Tierra | Con 1 capa se ve y reacciona como madera |
  | Acero | 3 | Electricidad | Fuego, Sangre, Oscuridad | Se oxida: con 2 capas es hierro y con 1, madera (× 0,9) |
  | Hielo | 2 | Fuego, Luz | Aire, Agua | Al romperse deja una **placa de hielo** 3 s: las mascotas cercanas atacan un 40 % más despacio |
  | Fuego | 2 | Agua, Tierra | Fuego, Aire (si el de aire falla, además lo **acelera**: × 1,6, 3 s) | Deja **brasas** (una cada 0,45 s, 2,5 s): las mascotas cercanas recargan un 20 % más despacio |
  | Piedra | 4 | Tierra, Agua | Aire, Electricidad | Lenta (× 0,6) |
  | Sombra | 2 | Luz | Oscuridad | **Invisible 2 s de cada 4**: entonces no se le puede dar; un golpe de luz la deja a la vista para siempre |
  | Papel | 1 | Aire, Fuego | — | Muy rápido (× 1,6) y en zigzag (gira al azar cada 0,5 s) |
  | Plomo | 3 | — | Las **activas 1 y 2** (básicas y cortas), sean del elemento que sean | Lento (× 0,8) |
  | Nido | 2 | Fuego | — | Al romperse suelta **3 de madera pequeños** (1 capa, × 0,7 de tamaño) |
  | Espejo | 2 | Tierra | Luz | — |
  | Gran señuelo | 10–20+ | — | — | Doble de grande y lento (× 0,5); cada 5 capas que pierde suelta 2 señuelos de los tipos de la oleada |

  Se ven sus capas debajo (bolitas; el gran señuelo, una barra).
- **Modificadores** (`DecoyModifier`): desde el nivel 11, uno de cada tres (no los del gran
  señuelo) lleva uno, avisado en la pausa: **Viento** (todo deriva hacia un lado, también los
  proyectiles, a medias), **Niebla** (solo se ve cerca de las mascotas colocadas), **Noche** (salen el
  doble de sombras, al menos 2 más), **Estampida** (el doble de señuelos con la mitad de capas),
  **Oleada elemental** (todos del mismo tipo) y **Contrarreloj** (la mitad de tiempo; derribarlos todos
  devuelve 2 vidas).
- **Antes de la primera oleada y entre oleadas** la partida espera al jugador: se colocan mascotas y se
  compran mejoras, con el aviso de la siguiente oleada (sus tipos, con los elementos que les hacen más y
  los que resisten, y su modificador) y lo que falta para el cofre; el botón «¡Empezar!» / «Siguiente»
  está siempre a la vista. Hace falta al menos una mascota colocada. Durante la oleada también se puede
  colocar y comprar. Superar las del gran señuelo devuelve **1 vida**. No hay cartas.
- Las mascotas salen como al duelo (sus stats según sus cuidados; en el modo de pruebas, al máximo).
  Los proyectiles, impactos, conos, estallidos y pulsos se pintan con las hojas de partículas de cada
  habilidad (`ParticleSheet`); por código solo van los puntos de apoyo, los aros y el alcance.
- Cada tipo tiene su hoja, repintada sobre la hoja de referencia (`decoy_1..3.png` madera, hierro y
  acero; `decoy_ice`, `decoy_fire`, `decoy_stone`, `decoy_shadow`, `decoy_paper`, `decoy_lead`,
  `decoy_nest`, `decoy_mirror` y `decoy_boss`; `tools/decoy_sprites/generate_decoy.py`). Las
  placas de hielo y las brasas se dibujan donde caen.
- **Al acabar**, sea sin vidas, superando el reto o **saliendo con la X** (en cualquier momento), se
  guarda **todo lo conseguido** hasta entonces, cofre incluido:
  - **Ánimo**: **+10 cada 10 s de oleada** (no en las pausas), al momento y para **todas** las
    mascotas, jueguen o no (sin pasar de 100; `GameRules.playDecoy`). No gasta energía ni da experiencia.
  - **Vínculo**: con **10 / 25 derribados** en la partida, **+2 / +3**, solo a las que **han jugado**
    y una vez por mascota cada 4 h (`CareRules.finishDecoy`; han jugado las que se han colocado). Si alguna pedía **practicar** y ha
    derribado al menos uno, cuenta como petición cumplida.
  - El cofre se abre con una **animación**: tiembla, salta la tapa y salen los premios uno a uno (`TreasureChest`, el mismo de la rutina diaria).
  - **Cofre normal** (`DecoyRewards`): **15 de oro** y un extra: barra de energía (40 %), manjar (20 %)
    o 5 de oro más (40 %). Un **10 %** de las veces, además, un **paquete de cartas normal**.
  - **Paquete de cartas del reto diario**: solo en el intento **gratis** de cada 20 h (no al repetirlo con diamantes), uno
    **normal**, o **especial** superando las 20 oleadas.
  - **Cofre del reto diario**: 5 de oro + 1 por cada 2 oleadas, el mismo extra y **una pluma** de un
    elemento al azar. Su rareza depende de las oleadas superadas (entre medias, en línea recta):

    | Oleadas | ★ | ★★ | ★★★ | ★★★★ | ★★★★★ |
    |---|---|---|---|---|---|
    | 5 | 55 % | 36 % | 8 % | 0,9 % | 0,1 % |
    | 10 | 30 % | 46 % | 20 % | 3,6 % | 0,4 % |
    | 15 | 12 % | 44 % | 34 % | 9 % | 1 % |
    | 20 | 0 % | 32 % | 50 % | 16 % | 2 % |

## 3. Especies y cría

### Tutorial (compartido con reglas-de-combate.md)

Una **partida normal nueva** empieza guiada (`TutorialRules`, `GameStateEntity.tutorialStage`): los **dos
primeros pájaros** se crían del elemento de uno de los dos primeros jefes de la campaña, para que cada
uno aprenda su habilidad, y después se enseña a mejorarla. Las partidas ya empezadas, el modo de pruebas y el reloj no lo tienen; una
guardada sin empezar (sin mascotas), sí.

| Etapa | Come | Crece a | Elemento |
|---|---|---|---|
| 1 | Fruta | Petirrojo | Fuego |
| 2 | Insectos | Avión común | Aire |
| 3 | — | (el avión común aprende su primera mejora) | — |

- **Pasos** de las dos primeras etapas (`TutorialStep`): coger el huevo (**gratis**), abrirlo, darle su comida
  (**gratis**), que crezca (haber comido, como todos),
  despertarlo si duerme, superar el escenario de antes del jefe (el primero no tiene), vencer al jefe con
  él y equipar lo aprendido.
- **Diamantes**: se empieza con **85** (`TutorialRules.STARTING_DIAMONDS`): lo que cuesta acelerar **4 huevos y sus 4 polluelos**
  (20 cada pájaro) y la primera mejora (5). El huevo y el polluelo tardan **lo de siempre** (5 y 15 min) y el tutorial
  señala el botón de acabar ya cada espera: 5 y 15 diamantes. También se puede esperar. Con los dos pájaros y la mejora
  del final se gastan 45, y quedan 40 para otros dos.
- **Última etapa** (`UPGRADE_STAGE`): con el pájaro del segundo jefe, se juega el **reto diario del señuelo** (gratis
  las veces que haga falta, solo con él). Superar la **primera oleada** da al momento una **pluma común** (★) de su
  elemento, que se enseña en grande; hay que cerrar el señuelo, abrir el **libro de habilidades**, aprender la primera
  mejora de su habilidad básica (la del centro del árbol) y **terminar su entrenamiento** (5 min) con 5 diamantes. Con
  eso acaba el tutorial. Esa pluma solo la da el tutorial, y el reto de ese día vuelve a quedar gratis.
- **Omitir tutorial**: mientras dura, las opciones (engranaje) llevan el botón **Omitir tutorial** (`TutorialRules.skip`).
  Lo criado y lo avanzado se queda, y ya no vuelve, ni al reabrir una partida sin mascotas. Completa el equipo hasta
  **3 pájaros** (`SKIP_PETS`) con adultos de las especies iniciales que no se tengan (petirrojo, avión común, gaviota
  reidora, gorrión), en la pradera. En las compilaciones **de depuración** da además **1000 de oro y 1000 diamantes**
  (`DEBUG_SKIP_GOLD`, `DEBUG_SKIP_DIAMONDS`), una sola vez. En el reloj se omite solo y sin pájaros de más.
- **Resetear partida** (solo en depuración): las opciones llevan el botón rojo **Resetear partida**; tras confirmarlo,
  se borra la partida guardada y empieza una nueva, con el tutorial (`PetController.reset`).
- **Qué lo indica**: una franja con lo que toca, una **flecha** en el botón que hay que tocar y, la
  primera vez que se llega a cada paso, un aviso. En las esperas, en vez de la franja, el botón que las
  acaba con diamantes (la cuenta atrás va encima del huevo o del polluelo). Para equipar, la flecha del libro señala primero la **habilidad**
  aprendida (no se abre ya elegida) y, al tocarla, el botón **Equipar**.
- **Prácticas** antes del primer combate (`CombatLessonStep`; una sola vez, sin contar para nada: nadie
  pierde vida ni corre el tiempo), paso a paso: ver el **combate automático**; elegir **Ataque automático** y
  moverse tocando la pantalla (2 toques); elegir **Movimiento automático** y atacar tocándola (otros 2). Solo responde lo que
  toca en cada paso. Al acabar empieza el combate de verdad.
- **Lo que no se puede** mientras dura: dar al polluelo otra comida que la de su etapa (y no crece hasta
  que come), comprar nada en la tienda (solo está el huevo sorpresa gratis) ni liberar o mudar a los guiados. Los guiados no bajan de **60 de
  energía**, para no tener que parar a dormir.
- **Combate**: solo se abre la campaña y, en ella, el punto que toca. Contra el primer
  jefe lucha solo el pájaro guiado; contra el **segundo** pueden ir los dos (el guiado no se puede quitar) y
  una flecha señala al otro para añadirlo antes de empezar. Los rivales salen con menos vida y daño: los de los escenarios intermedios, la **mitad** de
  los dos; los jefes, el **30 %** de la vida y el **20 %** del daño. Un pájaro recién crecido casi nunca
  les ganaría si no (≈1 %); así gana entre el 94 y el 100 % ([simulaciones](simulaciones/README.md),
  paso 98).
- Las dos especies ya se pueden **elegir y consultar** en el panel de comprar huevos desde el principio:
  son de las cuatro iniciales.

### Especies

Toda mascota nace **polluelo** (come de todo, vive en cualquier bioma y no combate). Para crecer
hacen falta **dos cosas**: que pase su **tiempo** (**15 minutos**, que corren desde que nace; `GrowthRules.GROWTH_MS`) y que
haya **comido** al menos una vez (`GrowthRules.hasEaten`). La cuenta atrás sale encima de él ("Crece en …", y "si come" o
"¡Solo le falta comer!" mientras no ha comido) y en la pestaña Info de su panel. Si su especie **ya está decidida** (de una
pareja o de un huevo elegido), esos avisos no salen: hasta que come, pide en su bocadillo **una comida concreta** de la dieta de esa
especie, aunque no tenga hambre y antes que cualquier otra cosa (`GrowthRules.requestedMeal`). Le vale cualquier comida para crecer;
la que pide cuenta como su antojo. Cumplidas las dos, crece a una especie adulta **desbloqueada** de su bioma cuya dieta incluya su comida favorita (la
que más veces ha comido); con empate, o si encajan varias, se sortea entre ellas; si ninguna de
su bioma la come, entre todas las del bioma. **El sorteo pesa la rareza** de cada especie
(sección 4; `SpeciesRarity.growthWeight`): común 100, poco común 50, rara 25, épica 10 y
legendaria 4. Así, entre una común y una legendaria que encajen, la común sale 25 veces más.

- Lo que come decide **a qué especie** crece (su comida favorita). Con una comida basta para poder crecer;
  comer más no lo adelanta.
- **Acelerar el crecimiento**: el reloj de arena de la pestaña Info de su panel (tocar al polluelo
  abre su Info) abre la espera, con una barra, lo que falta y el botón **Terminar ya** que cuesta diamantes
  según lo que falte (sección 5, "Acelerar esperas"). Acelera el tiempo: si ya ha comido, crece al momento; si
  no, en cuanto coma.
- Partidas guardadas de antes de este cambio: al cargar, al polluelo le queda la parte del tiempo
  proporcional a las comidas que le faltaban de las 10 de antes; a ninguno le queda más que lo que tarda ahora.

**Especies iniciales** (`SpeciesCardRules.starters`): **petirrojo** (fuego), **avión común** (aire), **gaviota reidora** (agua)
y **gorrión** (tierra), una de cada uno de los cuatro primeros elementos de la campaña y con alguna en cada bioma. Las
demás, también las otras comunes (el cuervo, por ejemplo), empiezan bloqueadas. La lavandera fue una de ellas: en las partidas
guardadas que ya criaban alguna sigue desbloqueada y con su nivel de especie (`SpeciesCardRules.adopt`).

**Cartas de especies** (`SpeciesCardRules`; en los documentos de cuidado, combate y pagos). Cada especie se
desbloquea **juntando sus cartas**, que salen de los paquetes y de vencer por primera vez a su jefe:

1. **Bloqueada**, sin ninguna carta: silueta negra, sin nombre.
2. **En camino**, con alguna: ya se ven su nombre y su dibujo **translúcido**, y una **barra** que se llena.
3. **Completa**: se puede **comprar** en la tienda, con oro, para criarla.
4. **Comprada**: sale de los polluelos y se elige en los huevos. Las **cartas de más** suben el **nivel de la especie**.

| Rareza | ★ | ★★ | ★★★ | ★★★★ | ★★★★★ |
|---|---|---|---|---|---|
| Cartas para completarla | 2 | 3 | 5 | 7 | 10 |
| Cartas que da su jefe (solo la primera victoria) | 1 | 2 | 3 | 4 | 5 |
| Precio al completarla | 25 de oro | 50 | 100 | 200 | 400 |

El polluelo solo crece a las desbloqueadas (iniciales y compradas), con la regla de arriba (bioma, comida favorita y
rareza). Los hijos de una pareja crecen a la especie de sus padres. En el **modo de pruebas** se
tienen todas. Las partidas guardadas de antes conservan lo que tenían: las especies de sus mascotas y las compradas siguen
siendo suyas, y las de los jefes ya vencidos quedan completas, a la venta.

De dónde salen los **paquetes** gratis: el cofre de la rutina, los premios de racha y el señuelo (secciones 1 y 2). Sus
cartas, probabilidades y precios, en [diamantes-y-pagos.md](diamantes-y-pagos.md), sección 6.

**Nivel de especie** (`SpeciesLevels`; compartido por los documentos de cuidado y combate): de 0 a **5**. Cada nivel cuesta
**2, 4, 6, 8 y 10** cartas de más (30 en total; en las iniciales cuentan todas). Mejora a **todas las mascotas de esa
especie del jugador**, nunca a los rivales ni a los jefes, y es suave a propósito:

| Nivel | Mejora |
|---|---|
| 1 | +1 de vida por nivel de la mascota (de 10 a 11) |
| 2 | +2 % de daño |
| 3 | La especialidad de su elemento **primario** |
| 4 | +1 de vida por nivel (de 11 a 12) |
| 5 | La especialidad de su elemento **secundario** (el primero, si tiene dos) |

| Elemento | Especialidad |
|---|---|
| Fuego, sangre | +3 % de daño |
| Tierra, agua | +3 % de resistencia (daño que no recibe) |
| Aire, luz | +5 % de velocidad de los proyectiles |
| Electricidad, oscuridad | +3 % de velocidad de ataque |

Una mascota de nivel 10 con su especie al máximo tiene 220 de vida en vez de 200. El rival del entrenamiento se
calcula con la vida **sin** esta mejora, así que no se endurece por tenerla.

| Especie | Biomas | Dieta | Elemento | Rareza |
|---|---|---|---|---|
| Arrendajo | Bosque atlántico, bosque mediterráneo, dehesa, urbano | Frutos secos, semillas, insectos | Electricidad | ★★★★ |
| Cuervo | Pradera, bosque atlántico, bosque mediterráneo, dehesa, estepa, costa, alta montaña | Carroña, semillas, insectos, gusanos, frutos secos | Sangre | ★ |
| Urraca | Pradera, urbano, dehesa, ribera, estepa | Carroña, insectos, fruta | Tierra | ★★★ |
| Abejaruco | Dehesa, ribera, pradera, estepa | Insectos, néctar | Aire | ★★★★★ |
| Paloma blanca | Urbano, costa, pradera, estepa | Semillas | Luz | ★ |
| Cernícalo | Pradera, urbano, estepa, dehesa, costa, alta montaña | Carroña, insectos | Fuego | ★★★ |
| Martín pescador | Ribera, humedal, costa | Pescado, insectos, gusanos | Agua | ★★★★ |
| Mochuelo | Dehesa, estepa, pradera, bosque mediterráneo | Insectos, gusanos, carroña | Oscuridad | ★★★ |
| Golondrina | Pradera, urbano, humedal, ribera, dehesa, costa | Insectos | Electricidad | ★★★ |
| Lavandera | Ribera, urbano, pradera, humedal, costa, alta montaña | Insectos, semillas | Luz | ★★ |
| Abubilla | Dehesa, pradera, urbano, bosque mediterráneo | Insectos, gusanos | Tierra | ★★★★★ |
| Milano real | Pradera, dehesa, estepa, bosque mediterráneo, alta montaña | Carroña, pescado | Sangre | ★★★★★ |
| Alcaudón | Dehesa, bosque mediterráneo, pradera, estepa | Insectos | Sangre | ★★★ |
| Gorrión | Urbano, pradera, dehesa, estepa, costa | Semillas, insectos | Tierra | ★ |
| Pájaro carpintero | Bosque atlántico, bosque mediterráneo, dehesa, ribera, urbano | Insectos, frutos secos | Electricidad | ★★★★★ |
| Mito | Bosque atlántico, ribera, bosque mediterráneo, urbano | Insectos | Luz | ★★★ |
| Curruca cabecinegra | Bosque mediterráneo, dehesa, urbano, costa | Insectos, fruta | Oscuridad | ★★ |
| Petirrojo | Bosque atlántico, pradera, urbano, ribera, bosque mediterráneo, dehesa | Insectos, gusanos, fruta | Fuego | ★ |
| Estrilda común | Humedal, ribera, pradera | Semillas | Fuego | ★★★★★ |
| Vencejo | Urbano, pradera, costa, alta montaña | Insectos | Electricidad | ★★ |
| Jilguero | Pradera, urbano, dehesa, estepa, ribera, bosque mediterráneo | Semillas | Fuego | ★★ |
| Mosquitero | Bosque atlántico, ribera, humedal, urbano, bosque mediterráneo | Insectos | Aire | ★★★ |
| Mirlo | Urbano, bosque atlántico, pradera, ribera, bosque mediterráneo, dehesa | Gusanos, fruta, insectos | Oscuridad | ★ |
| Flamenco | Humedal, costa | Pescado | Agua | ★★★★★ |
| Zarapito real | Humedal, costa, pradera | Gusanos, insectos | Agua | ★★★ |
| Focha común | Humedal, ribera, urbano | Semillas, insectos | Agua | ★★ |
| Gaviota reidora | Costa, humedal, pradera, urbano, ribera | Pescado, carroña, gusanos | Agua | ★ |
| Chotacabras | Bosque mediterráneo, bosque atlántico, dehesa, pradera | Insectos | Oscuridad | ★★★★★ |
| Cárabo común | Bosque atlántico, bosque mediterráneo, ribera, urbano, dehesa | Carroña, gusanos, insectos | Oscuridad | ★★★★ |
| Garza bueyera | Humedal, pradera, dehesa, ribera | Insectos, gusanos, pescado | Luz | ★★★★ |
| Colirrojo tizón | Urbano, alta montaña, costa | Insectos, fruta | Fuego | ★★ |
| Treparriscos | Alta montaña, costa | Insectos, gusanos | Fuego | ★★★★ |
| Alondra común | Estepa, pradera, costa, alta montaña | Semillas, insectos | Aire | ★★ |
| Halcón peregrino | Costa, alta montaña, urbano, humedal | Carroña | Aire | ★★★★ |
| Oropéndola | Ribera, dehesa, bosque mediterráneo, bosque atlántico, pradera | Fruta, insectos | Electricidad | ★★★★ |
| Perdiz roja | Estepa, pradera, dehesa, bosque mediterráneo | Semillas, insectos | Tierra | ★★ |
| Avutarda | Estepa, dehesa | Semillas, insectos | Tierra | ★★★★ |
| Cigüeña blanca | Urbano, dehesa, pradera, humedal, ribera | Insectos, gusanos, pescado | Luz | ★★★★★ |
| Camachuelo | Bosque atlántico, pradera, alta montaña, ribera, urbano | Semillas, fruta | Sangre | ★★ |
| Quebrantahuesos | Alta montaña | Carroña | Sangre | ★★★★ |
| Carbonero | Bosque atlántico, pradera, bosque mediterráneo, dehesa, ribera, urbano | Insectos, semillas, frutos secos | Fuego | ★ |
| Herrerillo | Bosque atlántico, pradera, bosque mediterráneo, dehesa, ribera, urbano | Insectos, semillas | Electricidad | ★ |
| Herrerillo capuchino | Bosque mediterráneo, alta montaña, bosque atlántico | Insectos, semillas | Tierra | ★★★ |
| Avión común | Urbano, pradera, costa, alta montaña, ribera | Insectos | Aire | ★ |
| Curruca capirotada | Bosque atlántico, ribera, urbano, bosque mediterráneo, dehesa | Fruta, insectos | Oscuridad | ★★ |
| Trepador azul | Bosque atlántico, bosque mediterráneo, dehesa, ribera | Frutos secos, insectos, semillas | Tierra | ★★★★ |

Por elemento y rareza (en cada casilla hay al menos una; una sola legendaria por elemento):

| Elemento | ★ | ★★ | ★★★ | ★★★★ | ★★★★★ |
|---|---|---|---|---|---|
| Fuego | Petirrojo, Carbonero | Colirrojo tizón, Jilguero | Cernícalo | Treparriscos | Estrilda común |
| Aire | Avión común | Alondra común | Mosquitero | Halcón peregrino | Abejaruco |
| Electricidad | Herrerillo | Vencejo | Golondrina | Oropéndola, Arrendajo | Pájaro carpintero |
| Agua | Gaviota reidora | Focha común | Zarapito real | Martín pescador | Flamenco |
| Tierra | Gorrión | Perdiz roja | Urraca, Herrerillo capuchino | Avutarda, Trepador azul | Abubilla |
| Luz | Paloma blanca | Lavandera | Mito | Garza bueyera | Cigüeña blanca |
| Oscuridad | Mirlo | Curruca capirotada, Curruca cabecinegra | Mochuelo | Cárabo común | Chotacabras |
| Sangre | Cuervo | Camachuelo | Alcaudón | Quebrantahuesos | Milano real |

Hay **diez biomas**: pradera, bosque atlántico, bosque mediterráneo, dehesa, estepa, ribera,
humedal, costa, alta montaña y urbano. Todos se pueden jugar (sección 5) y cada especie vive en al
menos uno, así que todas salen en los suyos. El primero de cada fila es su bioma por defecto. El
reparto sigue los hábitats de la península ibérica con criterio **optimista**: si una especie se ve con
cierta frecuencia en un bioma, vale para ella aunque no sea el suyo típico. Qué es cada uno:

| Bioma | Qué incluye | Especies |
|---|---|---|
| Pradera | Campo verde y abierto; también la campiña: setos, huertas y cultivos | 29 |
| Bosque atlántico | Robledales, hayedos y castañares del norte | 15 |
| Bosque mediterráneo | Bosque cerrado de encinas, alcornoques y pinos, con jaras | 21 |
| Dehesa | Pasto con encinas sueltas | 26 |
| Estepa | Llanura de cereal, seca y sin árboles | 13 |
| Ribera | Ríos y sotos de chopos y sauces | 23 |
| Humedal | Marismas, lagunas y carrizales | 12 |
| Costa | Playas, acantilados y prados junto al mar | 17 |
| Alta montaña | Prados alpinos, roquedos y pinares de altura | 13 |
| Urbano | Pueblos, ciudades, parques y jardines | 27 |

La única especie de un solo bioma es el **quebrantahuesos** (alta montaña). En todos vive al menos una
de las cuatro especies iniciales, para que siempre pueda crecer un polluelo.

En las partidas guardadas, los biomas retirados pasan a otro: la montaña a la alta montaña, el prado a
la pradera, el bosque de coníferas al bosque atlántico y la tundra a la costa. La adulta que quede en un bioma que no es de su especie se muda al primero de los
suyos, que queda comprado.

Las comidas son semillas, frutos secos, fruta, insectos, gusanos, néctar, carroña y **pescado**
(este último lo comen el martín pescador, el milano real, el flamenco, la gaviota reidora, la garza bueyera y la cigüeña).

Al cargar una partida, las adultas toman el elemento actual de su especie (el cuervo fue de
tierra, luego de oscuridad y ahora de sangre; la paloma blanca era de aire; el arrendajo, de agua); si su habilidad equipada ya no es de su elemento, se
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
- **Siempre crían**: en cuanto **los dos** están **felices** (más del **90 %** de satisfacción), ponen un **huevo**, sin
  tiradas. Como mucho uno al día (fecha local), y no otro mientras tengan una cría por crecer. Los pájaros guiados del
  tutorial no crían.
- **Sin límite de sitio**: criar no mira el máximo de mascotas del bioma (sección 5), y la cría no ocupa sitio hasta que crece.
- **Rareza**: la de la cría es la **más alta de sus padres + 1**, hasta 5 (`BreedingRules.childTier`; sección 4).
- **Herencia** (`InheritanceRules`): al crecer, la cría se queda con lo mejor de los dos:

  | Qué | Qué hereda |
  |---|---|
  | Nivel | El del padre de más nivel, con su experiencia |
  | Habilidades | Todas las que supieran entre los dos |
  | Mejoras | Todas las aprendidas de los dos, aunque sean de ramas que se bloquean entre sí (activas 1, 2 y 3): es la única forma de tener varias ramas. Queda marcada como nacida de cría (`PetEntity.bornFromBreeding`) y puede seguir hacia dentro en todas esas ramas, pero no abrir otras nuevas al lado ([reglas-de-combate.md](reglas-de-combate.md), sección 1). La que alguno estuviera entrenando cuenta como aprendida |
  | Vínculo y récord del señuelo | Los más altos |
  | Habilidades equipadas | Las del padre de más nivel; sus huecos vacíos, con las del otro |

- **Los padres se van**: en ese momento los dos se **liberan solos**, para siempre, con una ventana de despedida
  (`LeftTheNestDialog`; en el reloj, un aviso). Si uno era la mascota seleccionada, pasa a serlo la cría. Se avisa antes, en
  la ventana del huevo y en la ficha del polluelo. Si se libera a un padre antes, la cría hereda lo que sabía al irse. En
  mitad de un combate o del señuelo no crece ninguna cría: espera a volver al bioma (`PetController.nestOnHold`).
- El **huevo** aparece en el bioma de los padres con un nombre automático ("Cría 1", "Cría 2"…).
  No se puede seleccionar ni cuidar, y sus necesidades no corren hasta que nace. Cuando le
  queda poco se balancea.
- A los **5 minutos** (como todos los huevos) eclosiona en un **polluelo** con la **especie destinada** de sus padres:
  crecerá a esa especie (a los 15 min y tras haber comido, como cualquier polluelo) coma lo que coma.
- Los huevos de la **tienda** (sección 5) también se incuban y eclosionan aquí: los de sorpresa crecen
  según la comida favorita y los de una especie elegida, a esa especie.
- **Elegir la especie de un huevo que ya tienes** (`GameRules.chooseEggSpecies`): en la misma ventana
  del huevo, debajo, la fila de especies de su bioma; tocar una **desbloqueada** y pagar su precio en
  diamantes (el del huevo a elegir: ★ 10 … ★★★★★ 150) hace que su polluelo crezca **exactamente** a
  esa especie, coma lo que coma. Solo los comprados: los de una pareja son
  siempre de la especie de sus padres. No cambia lo que le falta de incubar.
- **Acelerar la eclosión**: tocar un huevo abre la espera con el botón **Terminar ya** (diamantes según lo
  que falte; sección 5). Vale para cualquier huevo, también los de una pareja.
- Todo esto ocurre también con la app cerrada (al volver se ponen al día eclosiones y crías).

## 4. Rareza (tier)

La **rareza** (de 1 a 5 estrellas) de cada especie (`PetSpecies.rarity`; tabla de la sección 3) es la **mínima** de sus
mascotas: las que nacen de una pareja tienen más (`PetEntity.tier`). Colorea el escudo de su nivel (encima de la mascota en
el bioma) y se ve (con sus estrellas) en su ficha. Decide **lo fácil que es conseguirla** al crecer un polluelo (sección 3)
y, con la de la propia mascota, **de qué rareza** pueden ser las plumas que regala (abajo) y hasta qué nivel usa las activas
de sus elementos secundarios (reglas-de-combate.md, sección 1).

| Estrellas | Rareza | Escudo |
|---|---|---|
| 1 | Común | Gris |
| 2 | Poco común | Verde |
| 3 | Raro | Azul |
| 4 | Épico | Morado |
| 5 | Legendario | Dorado |

- Dentro de cada elemento primario va de la más común a la más rara, con **una legendaria por
  elemento** (el mismo orden que siguen los jefes de la campaña: `CampaignCatalog.bossOrder`).
  En total: 9 comunes, 10 poco comunes, 9 raras, 10 épicas y 8 legendarias.
- **El polluelo** cuenta como común; el **huevo o polluelo de una pareja** muestra ya la rareza
  con la que crecerá.
- **Cría**: la cría tiene **una estrella más** que el que más tenga de sus padres (★★★★ y ★ → ★★★★★), sin pasar de 5. Así,
  criando, cualquier especie puede llegar a legendaria. No cambia sus elementos: una común criada sigue con uno secundario.
- No hay tiradas al comprar huevos ni al criar.

**Plumas (partida normal)** (`FeatherRules`, `GiftRules`; compartido con reglas-de-cuidado.md y
reglas-de-combate.md). Las plumas son un **bien consumible**: se acumulan en un inventario y se
**gastan** para aprender mejoras de habilidad. Ya no hay colección ni álbum.
- **Qué es una pluma:** solo un **elemento** (uno de los 8) y una **rareza** (de 1 a 5 estrellas):
  40 clases (`FeatherRules.all`). Dos plumas del mismo elemento y rareza son la misma. Cada elemento
  tiene su sprite (`ui_feather_<elemento>`, `tools/ui_icons/generate_ui.py`) y la rareza la marca el
  **color del marco** (`FeatherSlot`, `rarityColor`): gris, verde, azul, morado y dorado, como los
  escudos de nivel.
- **Regla:** una pluma sirve para las habilidades de **su elemento** y del **nivel igual a su
  rareza** (`FeatherRules.featherFor`/`fits`): una de fuego de 3 estrellas, la activa 3 de fuego; en
  los niveles 1 y 2, la pasiva o la activa de ese nivel. Solo la gasta una mascota adulta cuyo
  **elemento primario** sea el de la pluma (el secundario no cuenta) y que conozca esa habilidad. Las
  habilidades de nivel 6 no tienen plumas (no hay rareza 6).
- **Cómo llegan:** como **regalo** de una adulta con vínculo y bien cuidada (`GiftRules`): una pluma
  del **elemento primario de su especie** y de rareza **entre 1 y la suya** (la de su especie, o más si es de cría), al azar
  (`FeatherRules.drop`; las comunes solo dan de 1 estrella, las legendarias de 1 a 5). Cae al suelo
  del bioma **solo con su sprite** (sin marco ni nada que diga su rareza, que se ve en la bolsa) y,
  al recogerla, va a la bolsa y se abre una ventana con la pluma **en grande**, ya con el marco de su
  rareza; debajo, el **nombre de su rareza** (Común, Poco común, Rara, Épica o Legendaria) y sus
  **estrellas**, los dos **del color de la rareza** (`rarityColor`, `rarityTint`), y la X arriba
  para cerrarla (`FeatherPickupDialog`).
- **La bolsa** (botón **Plumas**, fijo abajo de la pestaña Combate del cajón de la derecha del bioma, junto al libro;
  `FeatherBagDialog`): una cuadrícula con las 40 plumas, una columna por elemento (su icono arriba) y
  una fila por rareza; en cada casilla, cuántas hay (las que no hay, apagadas). Al tocar una se ve, sin
  textos, para qué sirve: la pluma → las habilidades que mejora → las mascotas de ese elemento
  primario, cada una con un botón por habilidad en la que puede aprender algo ya (las que entrenan,
  con el reloj de arena, y las que no pueden, apagadas). Ese botón abre el **árbol de mejoras** de esa
  habilidad de esa mascota; al volver atrás desde el árbol (la flecha o el botón atrás) se vuelve a
  la bolsa.
- **Gastarla:** en el árbol de mejoras, al tocar una estrella que ya se puede aprender sale la pluma
  que gasta (con cuántas hay) y el botón **Aprender · tiempo** (`FeatherRules.learn`); si no hay, "Te
  falta esta pluma". El jugador **elige la mejora**, en orden: el centro o una que salga de otra ya
  aprendida; una a una. La mascota tarda en aprenderla (de 5 min a 6 h según lo profunda que sea;
  con diamantes, al momento) y mientras no combate ni juega con el señuelo, pero sí se la cuida y su
  ánimo sube. Al acabar, la mejora ya funciona.
- **Modo de pruebas:** la bolsa tiene un botón **+1 de cada** (una de las 40) y otro para que la
  mascota seleccionada suelte una en el suelo. Además, **cada ave adulta suelta una pluma cada
  minuto** (`GiftRules.testStep`, `TEST_FEATHER_INTERVAL_MS`), sin condiciones y aunque tenga otras en
  el suelo (el modo de pruebas no se guarda). No hay monedas ni manjares de regalo.
- Las partidas guardadas con plumas por especie las pierden (se guardan con otra clave).

## 5. Tienda y biomas

- Una partida nueva empieza con **30 de oro** (`FoodBalance.STARTING_GOLD`), para poder comprar
  comida hasta que el polluelo crezca y pueda luchar.
- El oro se gana en combate (**10 monedas** por duelo ganado y **5** por duelo perdido, un 50 %
  más con el equipo bien cuidado; ver la sección 2 y
  [reglas-de-combate.md](reglas-de-combate.md)), con los **deseos** cumplidos (+3), los **regalos**
  de monedas (5 a 10) y el **cofre** de la rutina diaria (sección 1).
- **La comida cuesta oro** (partida normal; `FoodBalance`, `GameRules.foodPrice`): se paga al
  dejarla en el suelo. Las mejores sacian más **por ración** y son más caras:

  | Comida | Precio | Sacia | Por moneda | Raciones al día | Oro al día |
  |---|---|---|---|---|---|
  | Semillas, insectos | 1 | +34 | 34 | ~4,8 | ~5 |
  | Gusanos, fruta | 2 | +40 | 20 | ~4,1 | ~8 |
  | Frutos secos, carroña | 3 | +50 | 16,7 | ~3,3 | ~10 |
  | Pescado, néctar | 4 | +60 | 15 | ~2,7 | ~11 |
  | Manjar (solo de regalo y del cofre) | Gratis | +60 | — | — | — |

  El selector de comida muestra el precio de cada una ("Gratis" si sale gratis) y, si hay
  manjares, cuántos quedan. En el modo de pruebas y en el reloj la comida es gratis.
- **Equilibrio de la comida** (2026-12-23; `FoodBalance`): **cada comida llena como poco un tercio
  de la barra** (`MIN_SATIETY`, 34), para que se note. Una mascota pierde unos **163 de hambre al
  día** (18 h despierta a −8/h y 6 h dormida al 40 %). Con estos precios, alimentarla cuesta **de 5 a
  11 de oro al día** según lo que coma: menos que **un duelo ganado** (10, o 15 bien cuidada).
  Las comidas caras **no salen más a cuenta por punto de hambre, sino por comodidad**: con pescado
  basta una ración por visita (menos de 3 al día) y con semillas hacen falta 5. Así la dieta de una
  especie apenas cambia lo que cuesta mantenerla (el flamenco, que solo come pescado, 11 al día; la
  paloma, que solo come semillas, 5).
  - **Ingresos de referencia** (al día): duelos (10 / 5, o 15 / 8 bien cuidadas), el cofre de la
    rutina (15 + su extra, unos 20 de media), deseos (+3 cada uno, hasta 3 por mascota) y regalos de
    monedas (5 a 10, con vínculo).
  - **Ejemplos:** con 1-2 mascotas sobra oro para huevos (10) y biomas (20). Con 5 mascotas comiendo
    lo más cómodo (~55 al día), un jugador que hace la rutina y 3 duelos al día (~60-65) se mantiene
    justo: la comida es el gasto principal y empuja a luchar o a comer más barato.
- **Sin forma de ganar oro:** si no tiene **ninguna adulta** (los polluelos no luchan) y no le
  alcanza el oro, las **comidas más baratas** (semillas e insectos) son **gratis**
  (`GameRules.foodPrice`, `canEarnGold`). Así nunca se queda atascado con un polluelo y sin oro.
- **Tienda** (`ShopDrawer`, botón del **puesto de mercado** arriba a la izquierda): un panel lateral a
  todo el alto con las mismas **pestañas de carpeta** laterales que el cajón: arriba la X y debajo
  las pestañas con icono que se reparten el alto, en este orden: **Huevos**,
  **Cartas**, **Especies**, **Diamantes** y **Oro** (oro y barras de energía); en la página, una cabecera con el nombre de la
  pestaña y el oro y los diamantes que se tienen. Las compras van
  arriba del todo, con lo mínimo de texto. El contador de **oro** de la barra de arriba abre la pestaña
  Oro (tocando el contador, sin "+"); el de **diamantes** lleva un **"+"** y abre la de Diamantes. Si al
  comprar faltan diamantes, la tienda salta a la pestaña Diamantes. El botón de **biomas** abre aparte
  el panel de **Biomas**, con la misma X y el mismo encabezado (saldos) y dos pestañas: **Biomas** y **Decorar**. El botón de la tienda abre la última
  pestaña vista (de entrada, Huevos). Detalle en [diamantes-y-pagos.md](diamantes-y-pagos.md).
- **Huevos** (pestaña Huevos, o el diálogo del huevo, sección 1; su botón dice lo que tarda y lo que cuesta). Nacen en el **bioma actual** y no
  salen al momento: se **incuban** (`GameRules.EGG_INCUBATION_MS`) **5 minutos**, todos: el primero, los del
  tutorial y los de una pareja (`BreedingRules.EGG_HATCH_MS`). Luego eclosionan en un
  polluelo (sección 3) y la espera se puede acelerar con diamantes.
  - **Huevo sorpresa**: **10 de oro** (el primero es gratis, y también **si no queda ninguna
    mascota**, ni huevos: quien las libera todas sin oro puede volver a empezar; los huevos gratis de
    la racha, también; `GameRules.eggPrice`). Su comida favorita decidirá la especie.
  - **La fila de especies del bioma**: al coger un huevo salen todas las del bioma actual; las bloqueadas, en **silueta** (las
    que ya tienen alguna carta, translúcidas). En la **tienda**, cada una lleva su nivel (o "Bloqueada") y su barra de cartas, y tocarla abre una
    ventana con su información (`SpeciesInfoDialog`). En la **ventana del huevo**, solo su rareza y su precio, y debajo, de la elegida, sus
    elementos y su comida (`SpeciesTraits`): todo cabe sin desplazarse, salvo la fila, en horizontal.
  - **Huevo a elegir**: se elige la especie entre las **desbloqueadas** de ese bioma y se paga con
    **diamantes** según su rareza (`DiamondRules.chosenEggPrice`): ★ 10, ★★ 20, ★★★ 40, ★★★★ 80,
    ★★★★★ 150. El polluelo crecerá seguro a esa especie. No gasta el huevo gratis.
- **Máximo de mascotas: 5 en cada bioma** (`GameRules.MAX_PETS`, `isFull`; huevos y polluelos incluidos, menos las crías de
  una pareja). Con 5, en ese bioma no se compran más huevos ni se muda nadie a él hasta liberar o mudar a alguna; en los
  demás, sí. La cría no lo tiene en cuenta (sección 3).
- **Biomas** (panel de Biomas): hay diez (sección de especies) y **todos se
  pueden jugar**. La pradera viene gratis; los demás cuestan **20** de oro cada uno, y
  la **alta montaña** es el **bioma de pago**: **150 diamantes** (`DiamondRules.premiumBiome`,
  `PREMIUM_BIOME_PRICE`; su precio sale con el icono del diamante). Tocar uno comprado viaja a él y uno sin
  comprar lo compra y viaja (si no alcanza, avisa de lo que falta). En el **modo de pruebas** están
  todos abiertos, también el de pago (`GameStateEntity.isUnlocked`). Las partidas guardadas que ya tenían la alta montaña (antes, altiplano) la conservan. Cada
  mascota sigue viviendo en su bioma; los huevos nacen en el bioma en que se está, y el polluelo crece
  a una especie de ese bioma (sección 3).
- **Decorar** (pestaña del panel de biomas): los **elementos** del bioma actual, que se ponen, se quitan y se cambian
  cuando se quiera, **gratis** (`BiomeDecor`, `PetController.decorateBiome`). Cada bioma guarda los suyos:
  - **Arboleda:** nada, pinar o atlántica (roble, haya, abedul y avellano).
  - **Agua:** nada, estanque o riachuelo. Sirve para bañarse (sección 2).
  - **Forraje:** nada, gramíneas o trébol y alfalfa.

  La arboleda y el forraje solo adornan. Cada bioma trae unos de serie (`BiomeDecor.defaultFor`); la pradera, sin
  agua, porque en el tutorial se enseña a bañar con un charco.

### Diamantes (moneda de pago)
Los **diamantes** (`GameStateEntity.diamonds`) son la moneda de pago: aceleran las esperas (huevos,
polluelos y mejoras) y compran oro, barras de energía, **paquetes de cartas**, el bioma de pago y huevos de una
especie elegida. Acabar ya **cualquier espera** cuesta **1 diamante por minuto**, redondeado hacia arriba. Todo el sistema (cómo se consiguen, precios, tienda, pago simulado y lo pendiente)
está en [diamantes-y-pagos.md](diamantes-y-pagos.md).

## 6. Pantalla del reloj (una sola mascota)

Ya **no hay modo cuidado** (la pantalla de detalle de una mascota): en el móvil y el escritorio
todo se hace desde el **bioma**. A la derecha, un **cajón** (`PetDrawer`) de todo el alto de la
pantalla y pegado a su borde, abierto de entrada, con la mascota seleccionada en una sola superficie
oscura: la **página de una carpeta**. A su izquierda, **siempre a la vista** (abierto o cerrado), sus
**pestañas de carpeta**, en vertical y con icono (`sideFolderTab`): arriba del todo la **flecha** (más
pequeña) que lo cierra y lo vuelve a abrir en horizontal, y debajo **Necesidades** (el cuenco),
**Combate** (las espadas sobre el escudo) e **Info** (la i), que se reparten todo el alto. Con el
cajón abierto, la elegida, con el **borde dorado** de acento, es del color de la página y se funde con ella (el borde de la página se corta ahí); las demás quedan más
oscuras y metidas, detrás. Tocar una con el cajón cerrado lo abre en ella. En
Necesidades, el vínculo, la satisfacción global, si está bien cuidada y las necesidades **dos por
fila** (hambre y energía, ánimo y aseo, social y clima); en Combate, sus stats también dos por fila, debajo sus **tres huecos de habilidades** (tocar
uno abre el libro) y, fijos abajo, **Libro de habilidades** y **Plumas**; en Info, su nivel y
experiencia, su ficha (sección 1) y, al fondo, **Migrar** y **Liberar**. **Tocar una mascota** la selecciona y
abre sus **Necesidades**. **Tocar el suelo** (sin nada en la mano y sin tocar a ninguna; el cielo y el fondo
no cuentan) lleva allí volando a la seleccionada, que se posa y se queda un rato: solo el movimiento
(dormida, comiendo o bañándose no va). Las mascotas pasean
también por detrás del cajón: una **cámara horizontal** (`SceneCamera`) desplaza el bioma, como
mucho lo que tapa el cajón, para dejar a la seleccionada lo más centrada posible en lo que se ve
(con el cajón cerrado, la cámara vuelve a su sitio). Abajo a la
izquierda, los **cuidados** (alimentar, dormir, limpiar y el minijuego
del **señuelo**) van juntos en una tarjeta, con botones pequeños, y debajo, más grande, el botón de
**combatir** (espadas cruzadas sobre un escudo); si no cabe todo, los botones de la tarjeta se
encogen para no tapar la barra de arriba. Arriba a la izquierda:
engranaje, **tienda**, biomas, rutina diaria y los contadores de **oro** y **diamantes** (tocarlos abre la
tienda en su pestaña; solo el de diamantes lleva "+"). Ya no hay barra de nivel arriba: **encima de
cada mascota**, en la escena, va el **escudo de su rareza con su nivel dentro** (el polluelo, sin
número; el huevo, sin escudo) y, al lado, su **nombre** (con el corazón si está
bien cuidada); los de la **seleccionada**, algo más grandes y el nombre en dorado. Encima de
cada huevo y de cada polluelo, su **cuenta atrás**, con el aspecto de la franja del tutorial; tocar un huevo abre su
espera.

En el flavor de **reloj** hay una sola pantalla (`WatchScreen`): el **bioma con una sola
mascota visible**, la seleccionada, sin ampliar el fondo (a la resolución de su hoja, para que no
se pixele) y a **30 fotogramas por segundo**. Sus necesidades y stats son los de la mascota.

- **Arriba, en el centro:** el engranaje de opciones, un **desplegable para cambiar de mascota**
  (muestra la seleccionada; al tocarlo lista las del bioma con su nombre y tocar una la
  selecciona) y el panel desplegable de estados (plegado es solo una flecha).
- **Abajo, en fila:** alimentar, limpiar, dormir/despertar y el libro de habilidades. La comida y
  el agua se llevan en la mano como en el bioma (el agua deja un charco y va a bañarse si le falta
  aseo). La comida es **gratis** (en el reloj no se gana
  oro). Los **bocadillos** de las peticiones y deseos salen igual que en el bioma.
- **Movimiento:** se posa y vuela algo al fondo (profundidad 0,45–0,85), para que la fila de
  botones no le tape las patas, y al volar no sube por encima de la fila de arriba. En el reloj
  redondo no se acerca a las esquinas (se quedarían fuera de la esfera). No se dibuja su nombre
  encima: ya sale en el panel.
- **Lo que no hay:** combate, señuelo, cambio de bioma ni el botón de liberar.
- **Sin mascotas en el bioma:** se puede comprar un huevo desde ahí mismo (el primero es gratis), con
  el mismo diálogo que en el bioma (también a elegir con diamantes). Se incuba igual. En el reloj no hay
  tienda; solo se puede acelerar el entrenamiento de una mejora, desde el libro.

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
3. *(Compartida)* La energía solo baja combatiendo (−10 por duelo) o despierta en su horario de
   sueño (−1 cada 10 s). Quien lucha mucho necesita dormir: 1 por minuto, así que tras 3 duelos
   seguidos hacen falta 30 min de siesta, y mientras tanto no puede luchar.
4. *(Compartida)* El clima siempre vale 100: un tercio de la velocidad no se puede perder.
5. **Coste de la comida frente a los ingresos:** equilibrado en la sección 5 (de 8 a 11 de oro por
   mascota y día). Con 5 mascotas es el gasto principal: si se juega poco (sin duelos), solo el cofre
   y los deseos no alcanzan para todas.
6. En el **reloj** la petición de practicar (ánimo bajo) no se puede cumplir: hay que jugar al
   señuelo en el móvil.
7. Los **deseos** de pelear y de antojo especial se suman al trabajo de cuidado; con varias
   mascotas pueden salir muchos a la vez (hasta 3 al día cada una).
