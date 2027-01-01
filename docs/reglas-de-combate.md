# Reglas del sistema de combate

Este documento recoge las reglas del **combate** **tal y como están implementadas** en el
código. Cada vez que cambie una regla o un valor de balance, hay que actualizarlo aquí (ver
CLAUDE.md). Las reglas de cuidado de la mascota (necesidades, cría, rareza, tienda, ciclo del
día) están en [reglas-de-cuidado.md](reglas-de-cuidado.md). Lo que comparten los dos
sistemas (cómo los cuidados afectan a los stats de combate y cómo el combate desgasta las
necesidades) está en ambos documentos.

Última actualización: 2027-01-01 (el **señuelo** pasa a ser una **defensa de la torre**: se colocan mascotas del equipo en los puntos de apoyo de un mapa pagando oro de la partida, atacan solas y sin moverse, y el oro también compra las mejoras aprendidas; sin cartas; récord del equipo). 2026-12-27 (**marca de oscuridad**: las activas de oscuridad marcan 5 s, la confianza solo baja mientras dura y golpear a un marcado suelta un **pájaro oscuro**; Espectro pasa a ser **Ejército espectral**; en el libro, las activas van siempre al hueco seleccionado. Antes, el mismo día: en el combate, **tres pestañas verticales**: controles, stats y mejoras, donde se compran las de la Beta sin esperar a la pausa. Antes, el mismo día: el combate y el señuelo se manejan con **tres modos**, tocando la arena, sin joystick; **las mejoras aprendidas funcionan siempre**, sin puntos de habilidad; nueva **campaña Beta**; las cartas del señuelo, dos al azar. Antes, el 2026-12-26: las **activas 5** tienen su propio árbol: recarga al acertar, **Marcar** y **Réplica** con una zona para todo el combate; el Parásito pasa a ser **Círculo de runas**; nueva especie: el **trepador azul**. Antes, la activa 5 de aire, Ciclón, pasa a ser **Mariposas**: un remolino de 2 s que reparte su daño en 4 golpes y desvía al enemigo con cada uno. Antes, la **barra de energía** ya no tiene botón en los cuidados: se ofrece al ir a combatir sin energía o al tocar la Energía; recargas de 1,5 s (activa 2) y 2,5 s (activa 3); con el ataque automático, solo la de **recarga más larga** enfría a la otra; Lenguas de fuego y Marea ya no atraviesan sin Penetración; mejoras nuevas **Rebote extendido** y **Precisión** (activa 2); las mitades de la **Bifurcación II** no encogen más y se juntan al cruzarse; las nacidas de cría pueden seguir por todas las ramas heredadas; el señuelo usa las habilidades equipadas y los mandos del combate. Antes, árbol de mejoras nuevo en las activas 1, 2 y 3 (**Estallido** en el centro; Rebote, Penetración, Proyectil veloz y Réplica), con una sola mejora por rango. Antes, 2026-12-25: botón **Omitir tutorial** en las opciones. Antes, el mismo día: la **cría** hereda el nivel, las habilidades y las mejoras de sus dos padres, y su rareza, más alta, sube el tope de sus elementos secundarios; el modo de pruebas empieza eligiendo por qué jefe se va, con solo lo desbloqueado hasta él. Antes, el mismo día: los escenarios cambian de nombre: el altiplano es la alta montaña y el bosque, el bosque atlántico; los cinco biomas nuevos no son escenario de ningún jefe. Antes, el mismo día: cambios de elemento y rareza: **avión común** a aire ★ (y una de las iniciales, también en el tutorial, en vez de la lavandera), **lavandera** a luz ★★, **mito** a luz ★★★, **mosquitero** a aire ★★★ y **jilguero** a fuego ★★. Antes, el mismo día: **dos elementos secundarios** en las épicas y las legendarias; de los secundarios solo se usan activas hasta el nivel de la rareza, y la 6 es solo del primario; estados de las casillas del libro (`SkillStatus`); los disparos de las activas 1, 2 y 3 van a 800 en vez de 600. Antes, el mismo día: el **modo de pruebas** desbloquea todas las especies y los biomas, menos el de pago, también desde un punto de la campaña. Antes, el mismo día: el **zarapito real** sustituye al ánade real, con su mismo elemento, rareza y alcance. Antes, el mismo día: **45 especies**: el avión común (aire ★★) y la curruca capirotada (oscuridad ★★), nuevas, y la curruca de antes pasa a llamarse «Curruca cabecinegra». Antes, 2026-12-24: **cartas de especies** en vez de vencer al jefe o pagar por desbloquearlas, con nivel de especie; cuatro especies iniciales; huevos de 5 min y polluelos de 15; toda espera a 1 diamante por minuto; se empieza con 85 diamantes; sugerencia de barra de energía; el modo de pruebas pasa a las opciones, solo en compilaciones de depuración. Antes, el mismo día: 43 especies: al menos una de cada rareza por elemento; tutorial de dos jefes que acaba con el señuelo, una pluma y la primera mejora, con 70 diamantes para acelerar las esperas, que ya duran lo normal; un toque en el joystick ataca apuntando solo; resumen del combate más corto; vidas del señuelo bajo la mascota. Antes, el mismo día: un solo escenario, de un rival, antes del 2.º y del 3.º jefe; prácticas antes del primer combate del tutorial y equipo de varios en el tercer jefe; tiempo de combate y puntos de vida a la vista; la básica viene equipada; el libro esconde lo que no conoce ninguna mascota; velocidad del proyectil de cada habilidad; elementos en la elección de equipo. Antes, el mismo día: interruptor de ataque automático; los rivales de los escenarios intermedios se ven como señuelos y solo usan habilidades de su elemento; tutorial con los tres primeros jefes; el señuelo, rehecho. Antes, el 2026-12-23: el señuelo da ánimo por tiempo jugado (+10 cada 10 s) y sus primeras oleadas solo traen señuelos que la mascota puede romper; los tipos salen antes con más nivel. Antes, el 2026-12-22: el señuelo pasa a ser incremental: vidas, capas, 12 tipos con debilidades y resistencias, reloj creciente, modificadores, cartas y virutas, cambio de habilidades y reto diario. Antes, el mismo día: combatir vuelve abajo a la izquierda del bioma; la bolsa de plumas, botón Plumas fijo abajo de la pestaña Combate del cajón, junto al libro. Antes, el mismo día: pestañas de carpeta en la barra lateral del combate; la pluma recogida enseña el nombre de su rareza y sus estrellas en el color de la rareza. Antes, el mismo día: el botón de combatir y la bolsa de plumas pasan a la pestaña Combate del cajón del bioma, con los tres huecos de habilidades, que abren el libro; la pluma recogida enseña su rareza en estrellas. Antes, el mismo día: el nivel se ve en el escudo de encima de cada mascota y la experiencia y el entrenamiento, en la pestaña Info del cajón del bioma; la pluma del suelo es solo su sprite y al recogerla se ve en grande; volver desde el árbol lleva a la bolsa. Antes, el mismo día: las plumas pasan a ser un consumible por elemento y rareza (sin especie ni álbum); se gastan desde el árbol de mejoras, al que lleva la bolsa. Antes, el mismo día: en el libro, Equipar y Mejorar van bajo el nombre y Mejorar lleva los puntos libres: un solo botón al árbol. Antes, el mismo día: la pluma solo la recibe una mascota cuyo **elemento primario** sea el del ave que la soltó; el secundario no cuenta. Antes, el mismo día: el jugador **elige** qué mejora aprende con cada pluma (en orden, siguiendo las ramas) y todas las estrellas del árbol se leen siempre; regla escrita: la pluma mejora la habilidad del **elemento primario del ave que la soltó** y del nivel de su rareza; en el modo de pruebas cada ave suelta una pluma cada minuto. Antes, el mismo día: las mejoras van en **dos pasos**: una **pluma** de N estrellas **enseña** una mejora de una habilidad de nivel N (una a una, con su tiempo de entrenamiento, que se acelera con diamantes) y luego se le **asigna un punto** al momento; quitar el punto también es al momento (100 de oro). Las plumas ya no dan puntos. Antes, el mismo día: las mejoras se recuperan pagando **100 de oro por mejora**, una a una o todas con Reset; vencer a un jefe pone su especie **a la venta** en la tienda, y hay que comprarla; entrenar una mejora sube el ánimo. Antes, el mismo día: los puntos gastados ya no se recuperan gratis: el **Reset** del árbol devuelve los de todas las habilidades por **500 de oro**; las especies de pago **no** se desbloquean al vencer a su jefe; entrenando una mejora tampoco se juega al señuelo; la moneda de pago es el **diamante** ([diamantes-y-pagos.md](diamantes-y-pagos.md)). Antes, el mismo día: las mejoras de habilidad se **entrenan**: tardan de 5 min a 12 h según su profundidad, se empiezan con **doble toque** en la estrella, la mascota no combate mientras tanto y se pueden terminar ya con ámbar (hoy, diamantes); el cofre trae ámbar; especies de pago desbloqueables con ámbar. Antes, el 2026-12-21: activa 3: su rama de daño pasa a Rebote, Rebote II y III, Bifurcación y Bifurcación II. Antes, el mismo día: Velocidad del rayo: el rayo de la Megalochispa cruza recto y la da al tocar a su dueño; la II atraviesa al rival. Antes, el mismo día: modos de prueba: combate rápido, entrenamiento y campaña; se quitan el combate normal y el entrenamiento básico; nuevas mejoras tras Réplica: Bruma, Bruma oscura, Estática y Velocidad del rayo I y II. Antes, el mismo día: libro: abajo del detalle, Equipar y Mejorar habilidad; el botón de los puntos dice «N puntos de habilidad» y en el árbol tienen una «i» que explica cómo funcionan; descripciones de las habilidades breves y sin números. Antes, el mismo día: barra lateral del combate con dos pestañas, Controles (de entrada) y Stats: el interruptor del movimiento automático, con un joystick para mover a tu pájaro en manual (a 285 unidades/s al fondo, quieto si no se toca y parado en los bordes), y la barra de habilidades, que pasa de la arena a la barra lateral; el movimiento y qué habilidad (1 o 2) es la manual se recuerdan de un combate a otro. Antes, el mismo día: elección del rival sin la lista de especies que pueden salir; el play de la elección del rival y de la del equipo, solo el icono, más grande y sin marco. Antes, el mismo día: en los entrenamientos del modo de pruebas, el doble toque quita la pasiva o la manual elegidas del rival. Antes, el mismo día: vida por nivel: 100 + 10 por nivel, y la satisfacción global da la parte con la que se empieza; el jefe, a tu nivel, con 12 por nivel; el daño ya no sube con el nivel (5 por golpe, lo suben las mejoras); dos activas del mismo nivel pueden ir equipadas (lanzar la manual sigue dejando la automática en enfriamiento completo); los jefes llevan una activa de las 1-3 y otra de las 4-6, como los demás rivales; libro: el botón del árbol enseña los puntos libres, las mejoras equipadas en una tarjeta, el efecto del elemento en una caja azul, un toque en un hueco lo selecciona y doble toque lo vacía, sin el modal del hueco, y el doble toque en una habilidad la pone en el hueco libre o en el seleccionado; aviso de especie desbloqueada al vencer a un jefe; huevo: fila de especies del bioma por rareza (siluetas para las bloqueadas; elegibles solo en el modo de pruebas), botón Crear mascota a todo el ancho y sin textos de ayuda. Antes, el mismo día: huecos del libro llamados Pasiva, Habilidad 1 y Habilidad 2; la habilidad 2 está bloqueada, con candado, hasta aprender el primer cono (en el modo de pruebas, abierta); doble toque en una equipada la quita; huecos vacíos en gris; el árbol de mejoras va a la derecha del nombre; descripción por párrafos con el efecto del elemento en una caja aparte; árbol de mejoras con los puntos siempre a la vista, sin botones de zoom y con fondo de cielo estrellado y constelaciones; especies bloqueadas hasta vencer a su jefe (al empezar, las comunes); el charco se deja aunque ninguna quiera bañarse. Antes, el mismo día: libro de habilidades simplificado: sin cabeceras P1, P2, 1…6, las pasivas sobre morado, iconos más grandes, los tres huecos en una fila con un modal para quitar la habilidad, pasarla al otro hueco o intercambiar automática y manual, y el detalle con el botón del árbol, los números y la descripción; cajón del bioma con pestañas Necesidades, Combate e i, dos stats por fila y plumas y libro siempre a la vista; el nivel del modo de pruebas se cambia en la ficha de la insignia; barra lateral del combate sin cajas, con los stats en dos columnas y las habilidades en iconos; menos márgenes en los diálogos. Antes, el mismo día: árbol de mejoras a pantalla completa, con arrastre en los dos ejes y zoom, flecha para volver al libro y, en la partida normal, «?» en las mejoras sin desbloquear; en el modo de pruebas, todas las mejoras se desbloquean en cualquier orden; ficha de la mascota en un modal al tocar la insignia de nivel, con los biomas de su especie, el sueño y la comida en iconos; diálogos de modo de partida y de combate solo con sus botones. Antes, el mismo día: modo de pruebas: nada cuesta oro, tampoco los huevos; cajón de la derecha de todo el alto, que se abre y cierra solo en horizontal, y cámara horizontal que sigue a la mascota seleccionada; icono del señuelo de acero con contorno. Antes, el mismo día: pantalla del bioma: cajón a la derecha, abierto de entrada y que se cierra con una flecha, con los estados de la mascota, el libro de habilidades y la bolsa de plumas; el señuelo, en la tarjeta de los cuidados, con botones más pequeños que no tapan la barra de arriba; modo de pruebas: todos los biomas abiertos. Antes, el mismo día: señuelos de acero (3 de vida), hierro oxidado (2) y madera (1), que cambian de material al perder cada vida. Antes, el mismo día: escenarios de los jefes en los cinco biomas: aire y electricidad en el altiplano, agua y sangre en el humedal, tierra y oscuridad en el bosque, fuego en la pradera y luz en la costa. Antes, el mismo día: barras de energía (cofre de la rutina diaria): llenan la energía al momento, para poder luchar; ganar un duelo con una mascota bien cuidada es una de las tareas diarias. Antes: fuera el pico y las garras: el duelo solo tiene el frenesí, ×1 durante la gracia y +5 % por segundo después, con el mismo resultado; con menos de 10 de energía no se puede luchar; el señuelo ya no gasta energía. Antes, el mismo día: dormida no pelea: sale apagada en la elección de equipo; la energía solo baja sola despierta en su horario de sueño, así que la gastan sobre todo los duelos; la siesta la recupera en 30 min. Antes, el mismo día: cuidados con 4 necesidades: daño ← hambre ×2 + aseo, confianza ← ánimo ×2 + aseo, velocidad ← energía y clima; el pico y las garras ya no son necesidad: en el duelo empiezan siempre en 100; el duelo gasta 10 de energía y 10 de aseo, cumple el deseo de pelear y da +1 de vínculo a la ganadora; regalos según el vínculo). 2026-12-20 (mejoras en árbol de constelación (rango 0 Área de efecto, en el anillo Choque en recarga; rangos 1 y 2 por ramas de velocidad, daño y utilidad, con réplica; rango 3: Romper, Rebote y Alcance); cada pluma da 1 punto de habilidad; rivales y jefes eligen mejoras respetando las ramas; el pato mandarín pasa a ser el ánade real, con los mismos valores; mejoras sin árbol: todas al mismo nivel, 1 punto cada una y cada una una vez; todas las habilidades tienen Tamaño (+30 % de zona de golpe) y Enfriamiento (−20 % de recarga); los rivales y jefes reparten sus mejoras así; las plumas regaladas caen al suelo del bioma hasta que se recogen; minijuego del señuelo (sección 4); plumas de colección: en la partida normal las mejoras se desbloquean con plumas, que regalan las mascotas bien cuidadas; quitado el modo defensa; modo de pruebas: no se gana experiencia y el nivel se sube y baja a mano, con sus puntos de habilidad; puntos de habilidad: 1 por cada nivel que se sube, la única forma de ganarlos (ya no los dan el entrenamiento ni los intermedios de la campaña); experiencia del duelo proporcional al cuidado de la ganadora (× 1,5 con todo lleno, nada sin cuidar); +50 % de oro si todo el equipo entra bien cuidado; jefes de luz por la nueva rareza de cada especie (jilguero, mosquitero, garza bueyera y paloma blanca); 3 especies nuevas: chotacabras y cárabo común (oscuridad) y garza bueyera (luz); áreas: réplica de la Torre de fuego y la Tormenta eléctrica, Ciclón sin espera, Anillo de hielo (antes Glaciación) y Parásito (antes Bicho): ver habilidades.md; 16 especies nuevas con sus elementos y alcance; jefes de la campaña de la especie más común a la más rara de cada elemento; Destello: estallido al colapsar de 1,875 veces su zona de golpe (antes 1,25; probado a 2,5, demasiado); campaña: nuevo orden dentro de cada elemento (básica o pasiva 1, activa 2, pasiva 2, activas 3 a 6; 56 escenarios); mapa de la campaña en zigzag, con desplazamiento vertical; el modo de pruebas tiene campaña, con todo el mapa abierto y sin progreso ni aprendizaje; campaña: los rivales ya no tienen tope de nivel, pero solo llevan habilidades ya enseñadas; el jefe reparte sus puntos en la habilidad que enseña, la mejor pasiva, la mejor activa y mejoras; Tormenta en abanico × 1,05 de largo (3,15 lados); Fauces: si el enemigo ya sufre robo de vida, cuenta como acierto (+5 % de curación) y lo consume de golpe en vez de aplicar otro; Deflagración × 0,75 de largo (2,25 lados); la oscuridad lanza los zarcillos sin canalizar; canalización de los conos: fuego y aire al instante, sangre 1 s, los demás 0,6 s; Zarcillos de oscuridad: +10° de abertura y más zarcillos por cada golpe de oscuridad del enemigo, hasta 9; lanzar la manual deja la automática en enfriamiento completo; tamaño por activa ajustado por simulación en las activas 1 y 2; curación de la sangre: 10 % de lo que quita cada tick con el primer acierto, +5 % por cada acierto siguiente, hasta el 100 %; Arenal: ya no ciega; Arenal: se abre según viaja, hasta × 1,5 de zona de golpe y × 0,5 de daño a los 5 lados; Perdigonada: 10 perdigonadas, una cada 0,2 s, de 0,5 golpes y 1/10 de la resistencia de un golpe de tierra cada una; largo de los conos: Deflagración 1,95 lados, Nevada 4,35, Perdigonada 2,55, Estallido solar 3,6, Fauces 3,6; curación de la sangre: un 10 % fijo del daño de cada tick, sin contar la resistencia del rival (antes 50 % +5 % por acierto, sin tope); Fauces × 1,3 (3,9 lados) y Nevada × 1,25 (3,75 lados); sin frenesí si alguno de los que luchan lleva 3 habilidades equipadas; las auras de los dos bandos se evalúan a la vez (antes la de tu pájaro iba primero y, al tocarse dos anillos, solo se apagaba la suya); congelación de 1 s (antes 0,5) en el Círculo polar y la Nevada; congelar quita el enfriado entero; simulación de aura + largo alcance + cono (P2_3_4); Perdigonada: 0,6 golpes por perdigonada; zarcillos de oscuridad hasta 0,9 veces el cono; largo de cada cono ajustado: Deflagración 2,7 lados, Nevada 3,3, Tormenta en abanico 2,76, Perdigonada 2,4, Estallido solar 3,3, Fauces 2,85; Perdigonada: 0,5 golpes por perdigonada; Fauces 2,46 lados; zarcillos de oscuridad hasta 1,08 veces el cono; conos más cortos: Tormenta en abanico 2,55 lados, Fauces 2,25 lados, Corriente infinita con lóbulos de 2,55 lados y ráfaga de 0,55 lados de radio; Nevada: golpea igual en todo el cono y a los 2 s estalla el frío: sin daño, enfría y congela 0,5 s a quien ya estuviera enfriado; simulaciones de pasiva 1 y aura con el cono (P1_4, P2_4); Perdigonada: 8 perdigonadas, una cada 0,25 s, de 0,25 golpes cada una, que siguen al rival sin salirse del cono de la anterior; la resistencia de la tierra, una vez; los conos avanzan como un proyectil desde donde se lanzan y el pájaro solo se para 0,6 s (el de luz, mientras avisa); la Corriente infinita es una ráfaga que recorre el infinito; conos rehechos, cada elemento con el suyo (ver habilidades.md): Deflagración, Nevada, Corriente infinita (despide siempre hacia atrás a quien la lanza y arrastra al golpeado con el flujo), Tormenta en abanico, Perdigonada, Estallido solar, Zarcillos de oscuridad y Fauces; Marea: salpicón final de 0,4 lados que enfría sin daño; Chispazo: estallido de 0,34 lados (antes 0,38); alcance corto: 2,5 lados (antes 3); la primera mejora de las activas 2 es velocidad o alcance (+0,5 lados, hasta 3); recarga de las activas 2 (corto alcance): 1,3 s, antes 1; Ventisca: crece a la ida y encoge a la vuelta, más parabólica, zona de golpe × 0,92; el sonido de cada habilidad suena al golpear, no al lanzarla; activas 2 con movimiento propio por elemento y zonas de golpe ajustadas; la básica del fuego se llama Bola de fuego y la del agua Disparo de agua; la activa 2 del fuego es Lenguas de fuego y la del agua Marea). 2026-12-18 (Megalochispa: 1,1 veces más rápida que un proyectil; tierra: la activa 3 Enraizar pasa a ser Arenal, que además ciega 0,5 s al enemigo (confianza a 0, falla todo); la básica se llama ahora Enraizar; esquirlas de la Aguja de hielo del tamaño de un proyectil normal (antes 0,6); los ataques helados por el Círculo polar llevan encima el bloque de hielo; agua: la pasiva 1 (Calado) pasa a llamarse Enfriar y la 2 (Enfriar) Círculo polar; «empapar» pasa a ser «enfriar»; el Círculo polar congela 0,5 s (inmóvil y sin atacar) al rival que toca si ya estaba enfriado, con partícula nueva de nieve que gira, icono nuevo y capa de congelado; las descripciones de los anillos ya no empiezan por «Anillo de…»; Pesadilla: zona de golpe × 1,1; esquirlas de la Aguja de hielo clavadas 30 s; Vendaval y Pesadilla se ven más grandes que su zona de golpe; Vendaval: remolino que crece 2 s donde se lanzó, sale hacia el enemigo y lo atrae mientras crece y vuela; sin retroceso; Pesadilla: al golpear vuelve en línea recta hacia donde estaba su dueño y sigue hasta salir de la pantalla; atraparla hace crítico el siguiente ataque lanzado, que lo gasta acierte o falle; brillo mientras está guardado). 2026-12-17 (Lanza de luz: quieto con el láser 0,5 s (antes 1); Lanza de luz: el rayo arcoíris también absorbe, con toda su estela; Lanza de luz: el rayo golpea con toda su estela, una vez a cada enemigo; Lanza de luz: el pájaro se queda quieto mientras apunta, el láser persigue al enemigo y se fija al disparar, y la estela del rayo se diluye hacia atrás; Lanza de luz rehecha: láser fino de 1 s que marca la dirección y absorbe (sin daño), luego un rayo arcoíris que golpea una vez, atraviesa y deja estela hasta salir de la pantalla, con partícula nueva; oscuridad: sus activas crecen +0,5 % por cada 1 % de confianza que le falta al enemigo (× 1,4 al mínimo); la Pesadilla vuelve a su tamaño normal; esquirlas de la Aguja de hielo clavadas 15 s (antes 5); Pesadilla: murciélago espectral 1,4 veces más grande (dibujo, zona de golpe e impacto; probado a 2×, demasiado), con partícula nueva; recarga de las activas 3 (largo alcance): 2 s, antes 1,5; Encanto carmesí: atrae 1 s y luego el hechizado sale despedido lejos, al azar en los 180° contrarios; Dardo de sangre pasa a ser Encanto carmesí: hechiza 1,5 s y el enemigo vuela hacia quien lo lanzó; resumen del final con las estadísticas de los dos bandos, se cierra con Aceptar; las esquirlas de la Aguja de hielo no vuelven a tocar al que golpeó la aguja hasta alejarse un pájaro; Láser de calor deja fuego 5 s donde choca con el borde; Aguja de hielo se parte en 2 esquirlas que se clavan 5 s en el borde y enfrían sin daño). 2026-12-16 (Megalochispa: todo el rayo golpea; su recarga no corre hasta que golpea o vuelve al pájaro; Círculo polar congela 2 s; Megalochispa: rayo del borde de la pantalla hasta quien lo lanza, que rebota en su dueño; el Velo estalla al tocar un ataque y se apaga; las auras tienen una mejora (en enfriamiento, chocar aplica la pasiva 1 de su elemento); descripciones técnicas en el libro; las auras se apagan siempre al tocar un ataque y no tienen árbol; Aura sagrada: solo absorbe con extra de luz; la seleccionada viene ya en el equipo; se recuerdan las habilidades elegidas para el rival; romper/absorber se ve junto a la habilidad, no como stat; auras: anillo entero y segundo efecto siempre; su árbol, un nivel). 2026-12-15 (auras: golpe de la pasiva 1 y rebote al tocar al rival, segundo efecto al tocar ataques; Caparazón → Piel de piedra, Piel de piedra → Geomancia, Drenar → Velo; las pasivas no vienen de base: se aprenden en los jefes de nivel 1, que llevan la pasiva 1 y la básica de su elemento; fuego: un acierto mientras arde hace estallar la quemadura; largo alcance pasa a ser la activa 3 y el cono la 4; cuadrícula en dos tablas: pasivas P1 al chocar y P2 halos, activas 1 a 6; tres huecos: pasiva, automática y manual; el choque solo golpea con la pasiva al chocar (un golpe entero de su elemento); campaña: primero pasivas y luego activas, en escalera; modo de pruebas: necesidades siempre al máximo y rival con o sin pasiva; aire: retroceso al disparar, sin empujón; oscuridad: silencio 0,5 s; sangre: curación +5 % por acierto; luz: absorbe en vez de romper; electricidad +8 %; frenesí: gracia de 10 s y +5/s; luz: confianza extra; sangre y agua con los ticks del fuego; freno del agua acumulable, tope −50 %).

Fuentes en el código:
- Combate 1 contra 1 (duelo): `features/combat/domain/DuelBalance.kt`,
  `features/combat/domain/DuelSetup.kt`, `features/combat/presentation/game/DuelGame.kt`.
- Habilidades, niveles y mejoras: `shared_features/pet_skills/domain/PetSkillsCatalog.kt`,
  `shared_features/pet_skills/domain/PetProgression.kt`, `shared_features/pet_skills/domain/SkillUpgrades.kt`.
- Modo de la partida, premios y mejoras: `shared_features/pet_status/domain/GameRules.kt`
  (`setGameMode`, `trainingOutcome`, `campaignOutcome`, `upgradeSkill`); entrenamiento de las mejoras:
  `shared_features/pet_status/domain/TrainingRules.kt`; rival del entrenamiento:
  `DuelSetup.normalOpponent`. Campaña: `shared_features/pet_skills/domain/CampaignCatalog.kt` y
  `features/combat/domain/CampaignBoss.kt`. El modo de pruebas no se guarda: `PetController.persistent`;
  punto de la campaña en el que empieza: `shared_features/pet_status/domain/CampaignStart.kt`.
- Cartas y nivel de especie: `shared_features/species_cards/domain/SpeciesCardRules.kt` y `SpeciesLevels.kt`.
- Stats de combate: `shared_features/pet_combat/domain/PetCombatStatsRules.kt`
  (`PetCombatBalance`), `PetCombatStats.kt`.
- Recompensas: `shared_features/pet_status/domain/GameRules.kt`.

---

## 0. Combate (duelo)

El botón de **combatir** del bioma (abajo a la izquierda, bajo los cuidados) abre un **duelo**: tu **equipo** (de 1 a 3
mascotas, que luchan por turnos) contra **un solo** pájaro rival. Cómo es el rival y qué se gana
dependen del **modo de la partida** (sección 1). Los **polluelos** no
combaten: con uno seleccionado, el botón solo avisa de que aún no sabe luchar.
Al salir del duelo se vuelve al bioma. En el reloj no hay combate.

**Tu equipo y tu rival** (`TeamPickerDialog`): antes de empezar, a **pantalla completa** y sin desplazar nada (con muchas
mascotas, las casillas se encogen y dejan solo retrato, elemento y nivel; el **play**, a la derecha), se
ve a la izquierda **quién es el rival** (la misma ficha de la barra lateral: pájaro, nombre,
nivel, vida, stats y habilidades, más las mejoras de sus habilidades) y a la derecha se tocan
tus mascotas en el orden en que lucharán, **hasta 3** (`DuelSetup.MAX_TEAM`), con **total
libertad**: al abrirla, la mascota seleccionada en el bioma ya viene elegida, la primera (si es
adulta y está despierta), pero no tiene por qué luchar: tocarla la quita (se puede entrar al combate
aunque la seleccionada sea un polluelo, si tienes alguna adulta). Tocar una elegida la quita.
**Dormida o con menos de 10 de energía no pelea**: sale apagada, con el motivo ("Está durmiendo: no
puede luchar" o "Sin energía: necesita dormir o una barra de energía"; tocar a la que no tiene energía sugiere darle una
barra, sección 4); si ninguna adulta puede, el botón de combatir lo
avisa y no se entra. Entrar al combate ya no despierta a nadie. El rival ya está decidido al abrir esta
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
| Habilidades | Sus **tres huecos**: la pasiva equipada (sin ella, ninguna), la automática equipada (activas de niveles 1, 2 y 3; sin ella, la básica de su elemento) y la manual (activas de niveles 4, 5 y 6), si tiene | Una pasiva al azar (P1 o P2), una automática al azar (activas 1, 2 y 3) y una manual al azar (4, 5 y 6), **de una misma fila** de la cuadrícula, de uno de los **elementos de su especie** (sección 2: una paloma, solo luz y agua). En los entrenamientos las eliges tú (también **sin pasiva**) y la especie sale entre las que tienen esos elementos |
| Stats de combate | Los de **ahora**, con lo que le resten sus necesidades (sección 3) | Al **máximo**: todas sus necesidades a 100 |
| Vida inicial | **100 + 10 por nivel** (`DuelBalance.maxHealth`; hasta 12 por nivel con el nivel de su especie, sección 5) × su **satisfacción global** (0..100 %) | **100** (en la partida normal, algo más contra un equipo: sección 1) |

**Modos de combate:** al entrar se elige el modo en un modal que se pinta encima del fondo de la
arena (`DuelModeDialog`, `DuelMode`), solo con sus botones, sin explicaciones; su **X** de arriba (o atrás) sale al bioma sin luchar. En la
**partida normal** hay tres: **Entrenamiento** (rival ajustado a tu equipo; se ganan oro,
experiencia, pero no se aprende nada), **Campaña** (escenarios contra
jefes que enseñan habilidades; sección 1) y **Campaña Beta** (la misma, con otras reglas de combate; sección 1). En el **modo de pruebas**, estos cuatro:

| Modo | Tu mascota | Habilidades | Rival |
|---|---|---|---|
| **Combate rápido** (`DuelMode.Quick`) | La que tengas en ese momento, sola: no se elige nada (ni equipo ni rival). Vida llena (100 + 10 por nivel) y stats al máximo | Sus tres huecos | Al azar, del **nivel de tu mascota** |
| **Entrenamiento** (`DuelMode.Training`) | Eliges el equipo. Vida llena (100 + 10 por nivel) y stats al máximo | Sus tres huecos | Eliges su pasiva (o ninguna), su automática y su manual (o ninguna). Su nivel es el de **la mascota de más nivel que lleves** (`DuelSetup.atLevel`; la vista previa del equipo se ajusta al cambiarlo) |
| **Campaña** | Vida llena (100 + 10 por nivel) y stats al máximo | Sus tres huecos | El jefe o las oleadas del punto elegido; el mapa entero está **abierto** (cualquier escenario). No cuenta para el progreso de la campaña ni enseña habilidades: solo da el oro, como un combate de pruebas |
| **Campaña Beta** (`DuelMode.CampaignBeta`) | Como en la campaña | Como en la campaña, pero **sin mejoras** al empezar: se compran | Las oleadas de la Beta (sección 1), también con el mapa abierto |

En el modo de pruebas tus mascotas tienen **siempre** los stats al máximo, también en el combate
normal: sus necesidades están siempre a 100 (`GameRules.withTestNeeds`, también en el modo
cuidado; ver [reglas-de-cuidado.md](reglas-de-cuidado.md)) y salen al duelo como si las tuvieran
a 100 (`DuelSetup.player`, parámetro `testMode`). "Stats al máximo" son los de su nivel, igual
que el rival. Al elegir las habilidades del rival (`RivalSkillsDialog`, `DuelSetup.opponent` con
`skills`, un `DuelLoadout`) se elige una **pasiva** (tocar la elegida la quita: el rival sale **sin
pasiva**), una automática (activas 1, 2 y 3) y una manual (4, 5 y 6). El
**doble toque** también quita la pasiva o la manual elegidas (la automática no: siempre lleva una). Sale la
**última elección** (se guarda en la partida, `GameStateEntity.rivalSkillIds`, y se recuerda de un
combate a otro); la
primera vez, una al azar. Como el rival solo usa habilidades de los elementos de su especie, la pasiva
y la manual tienen que ser de un elemento que alguna especie lleve junto con las demás (las otras
se ven apagadas, y si al cambiar la automática dejan de valer, se quitan); la especie del rival
sale entre las que tienen todas (`DuelSetup.speciesUsing`). A la derecha de la cuadrícula están
la X (regresa a elegir el modo), lo elegido, "Al azar" (sortea otra) y el **play**, grande y solo
el icono, sin marco (`PlayButton`; el mismo en la elección del equipo) para empezar. En el **entrenamiento**, el **rival** se dibuja con el
**modelo de referencia** (`BirdSheet.sheet`, en la arena y en la barra lateral); tu mascota
sigue con el de su especie. El oro y la XP se ganan igual en los tres modos.

**Efectos que duran el resto del combate** (velocidad ganada, resistencia, frenesí…): duran solo **hasta que acaba ese duelo**. Al salir, la mascota está
como entró; no se guarda nada de eso en la partida.

**Desarrollo:**
- La arena es la pantalla entera, con el fondo del bioma de tu mascota. Mide **900** unidades de
  alto y su ancho sigue la proporción de la pantalla.
- Los dos pájaros **vuelan siempre** en línea recta y **rebotan** en los bordes. En cada rebote
  su velocidad se multiplica por un valor al azar entre **0,75 y 1,3** (sube o baja), siempre
  entre **170 y 400** unidades/s, y la dirección se desvía hasta **±0,3 rad** (sin quedarse casi
  horizontal o vertical). Salen hacia el centro en una diagonal al azar.
- **Quién maneja a tu pájaro** (`CombatMode`, `DuelGame.setMode`): en la pestaña Controles de la barra lateral, tres
  opciones de las que solo se elige **una** (`GameRadio`). Nunca se llevan a mano el movimiento y el ataque a la vez, y todo lo
  que se hace a mano se hace **tocando la arena** (`DuelGame.tap`); no hay joystick:

  | Modo | Vuela | Ataca | Tocar la arena |
  |---|---|---|---|
  | **Movimiento automático** (por defecto) | Solo | La habilidad manual, tú; la automática, sola | Lanza la manual **hacia ese punto** |
  | **Ataque automático** | Tú | Solo, con las dos habilidades | Vuela **hasta ese punto** |
  | **Combate automático** | Solo | Solo, con las dos habilidades | Nada |

  Se recuerda de un combate a otro (`CombatControls`) y vale para todo el equipo.
  - **Volar a un punto** (`DuelGame.flyTo`): va recto a **285** unidades/s (la media de 170 y 400, `MANUAL_FLIGHT_SPEED`) por su
    factor de vuelo de ahora (aire, agua, tamaño), y al llegar **se queda quieto**. Un anillo dorado marca el punto; otro toque
    lo cambia, y al cambiar de modo o de mascota se borra. Paralizado, canalizando un cono o justo después de
    chocar no avanza; el retroceso del aire lo mueve igual, y **hechizado** (Encanto carmesí) vuela hacia quien lo hechizó.
  - **Con las dos habilidades lanzándose solas**, solo la de **recarga más larga** deja a la otra en enfriamiento completo
    (con la misma recarga, ninguna): así las dos salen siempre. Vale también para los rivales.
  - Con el movimiento automático, si la mascota solo lleva **una activa**, es la manual.
- **Tres huecos de habilidad** (catálogo en [habilidades.md](habilidades.md)):
  - La del hueco 1, **pasiva** (solo pasivas), no se lanza: la de **nivel 1** actúa **al
    chocar** con el rival (le aplica el efecto de su elemento: ver "Choques" abajo) y la de
    **nivel 2** es un **aura**: un anillo alrededor del pájaro. Si toca al rival, le da el golpe
    de la pasiva 1 de su elemento, **los dos rebotan** y el aura se apaga durante su recarga (5 s);
    si toca un ataque del rival, salta **siempre** su **segundo efecto** propio (bloquear,
    absorber, devolver un rayo, estallar…; ver [habilidades.md](habilidades.md)), que también la
    apaga (a todas). El **Círculo polar** (agua), además, **congela 1 s** (inmóvil y sin atacar,
    `POLAR_FREEZE_SECONDS`) al rival que toca si ya estaba enfriado; al congelarlo **pierde el enfriado** entero (también con la Nevada). Sin nada equipado no tiene pasiva.
  - **Cualquier activa puede ir en cualquiera de los otros dos huecos.** La del hueco 2,
    **automática**, se lanza sola cada vez que se recarga, hacia **donde está el otro en ese
    momento**. Los disparos (activas 1, 2 y 3) van en línea recta a **800** unidades/s (`DuelBalance.SHOT_SPEED`): como el
    otro sigue volando, se pueden esquivar. El proyectil golpea si pasa a menos del **radio de
    golpe** del rival (**0,45 lados**, unas 67 unidades: casi todo su dibujo), contando **todo el
    recorrido** que ha hecho en el último fotograma (no solo dónde ha acabado: así no se cuelan
    los rápidos ni los que pasan rozando); si sale de la pantalla, se pierde.
  - La del hueco 3, **manual**, la lanza el jugador **tocando la pantalla**, hacia el punto
    tocado (en cuanto baja el dedo); el **cono** se lanza hacia ahí (el pájaro **canaliza**, parado: 0,6 s, la sangre 1 s; el fuego, el aire y la oscuridad lo lanzan al instante; y
    lo lanza delante de sí, y el cono avanza solo como un proyectil; ver [habilidades.md](habilidades.md)). Tiene la recarga de su columna
    (5 s las activas 4 y 5 y 10 s la 6,
    con la velocidad de ataque al máximo). Paralizado no se puede lanzar. Al empezar está lista
    a los **1 s**. **Lanzarla a mano deja la automática en enfriamiento completo**: su recarga
    empieza entera, como si la acabara de lanzar (`DuelGame.useManual`); la automática, en cambio,
    no enfría la manual (si se ataca en automático manda la de recarga más larga, arriba). Así se evita lanzar las dos sin parar, conviene poner como manual la de
    recarga más larga, hay que pensar cuándo lanzarla (también la IA) y hay menos habilidades a la
    vez en la pantalla. Vale también con dos activas del mismo nivel.
  - **Barra de habilidades** (`SkillBar`, abajo del todo en la pestaña Controles de la barra lateral): se ven **las dos** activas,
    cada una con un aro que se llena mientras se recarga. La **manual** sale seleccionada (aro
    dorado, "Manual"; cuando está lista, *"¡Toca la pantalla!"*) y la otra, sin seleccionar
    ("Automática"). **En cualquier momento** se puede tocar la automática para hacerla manual: se
    cambian (cada una con lo que le quedaba de recarga; `DuelFlyer.selectManual`). Con **una sola
    habilidad**, tocarla la **alterna** entre manual y automática (como manual, nada se lanza solo).
    Si la manual es **la misma** que la automática (p. ej. la básica en el hueco manual con el
    automático vacío, que también lanza la básica), cuenta como una sola habilidad y **empieza
    como manual**. Por defecto, la de la habilidad 1 es la automática y la 2 la manual; con las
    dos, **se recuerda** cuál dejó el jugador como manual (la 1 o la 2) para los siguientes
    combates y para las del equipo que salen después (`DuelGame.firstSlotManual`).
  - El **rival** (la máquina) lanza su manual con reglas simples: en cuanto la tiene lista (más
    un retraso al azar de hasta **1 s**), **apuntando a donde está tu pájaro**; el **cono**, solo
    cuando tu pájaro está **a su alcance** (a menos de su largo, 3 lados o menos según el cono, más el radio de golpe).
- **Recargas:** cada columna tiene la suya con la velocidad de ataque al máximo (**5 s** el aura,
  P2; **2 s** la básica, activa 1; **1,5 s** la 2; **2,5 s** la 3; **5 s** la 4 (el cono); **5 s** la 5;
  **10 s** la 6; la pasiva al chocar no tiene), dividida por la
  velocidad de ataque actual / la máxima: más lento, más recarga. Detalle por habilidad en
  [habilidades.md](habilidades.md). El primer ataque automático, a los **1–1,6 s**. Sin
  velocidad de ataque (agotado) no atacaría (hoy no ocurre: la velocidad nunca baja de 0).
- **Puntería:** la **confianza es la probabilidad de acertar** (`DuelGame.aimFrom`). Cada
  proyectil que se lanza (disparos y virotes, uno a uno) tira una vez: con 70 de confianza, el
  70 % va directo al rival, sin desvío; el resto sale desviado lo justo para pasar de largo y no
  le puede dar aunque se cruce con él. Si tiene rebotes, al rebotar se vuelve a tirar. Las llamas
  del Purgatorio y el orbe del relámpago en cadena tiran igual al salir
  (si falla, salen desviados), pero como rebotan pueden acabar dándole.
- **Daño de un golpe:** **5 × daño / daño máximo**, menos la **resistencia** de quien lo recibe.
  Como los dos tienen el mismo nivel, lo único que cuenta es cuánto le restan las necesidades (el
  rival, nada), su **frenesí** (abajo) y la resistencia ganada en el duelo.
- **Frenesí** (`DuelBalance.FRENZY_GRACE_SECONDS`, `FRENZY_PER_SECOND`; `DuelFlyer.frenzy`): un
  multiplicador del daño de cada pájaro que solo existe en el duelo. (Antes se contaba como "pico y
  garras" que se afilaban por encima de 100; se ha quitado y el resultado es el mismo.)
  - **Gracia (los primeros 10 s):** ×1 para todos.
  - **Después:** crece **sin tope**, **+5 % de daño por segundo** (a los 30 s, **×2**; a los 50 s,
    ×3; a los 90 s, ×5; al límite de 120 s, ×6,5). Multiplica todo lo que sale del daño de un golpe
    (golpes, conos, áreas, auras, especiales, quemaduras, robo de vida, reflejo del Amarre…) y va
    **antes de la resistencia** de quien lo recibe.
  - **Oleadas:** cada oleada vuelve a empezar: 10 s de gracia otra vez y tu pájaro vuelve a ×1; los
    nuevos rivales salen a ×1.
  - **Equipo:** la mascota que sale cuando cae otra lleva el frenesí de la que ha caído si era mayor
    que el suyo (el frenesí sigue, como la vida del rival).
  - **Sin frenesí con 3 habilidades:** si alguno de los que están en la arena lleva las **3
    habilidades** equipadas (pasiva, automática y manual), en ese combate no hay frenesí: todos se
    quedan en ×1 y no sale el aviso de arriba (`DuelGame.frenzyEnabled`).
  - **En el señuelo** no hay frenesí.
  - **En pantalla:** arriba, en el centro de la arena, un cartel: durante la gracia, *"Frenesí en
    7 s"* (los segundos que quedan); después, *"¡Frenesí! ×2,3"* con el mayor multiplicador de los
    que vuelan, en **dorado** hasta ×2, **naranja** desde ×2, **rojo** desde ×3 y **carmesí** desde
    ×5, con un **pulso** al pasar cada umbral. La arena se tiñe de ese color, más cuanto más alto
    (hasta un tope) y con un destello en cada umbral. En la ficha de cada uno, **Frenesí** (×1,00…,
    del color del frenesí por encima de ×1) y el **ataque** ya con el frenesí.
- **Efecto de la habilidad** (el de su elemento): **tierra**, el daño de una
  vez, y +5 % de **resistencia** durante el resto del combate a quien golpea (hasta 80 %: un nuevo stat de
  combate que empieza en 0 y reduce todo el daño que recibe); **agua**, el daño y −30 % de velocidad de vuelo **y de ataque** que se va pasando a ticks de 0,25 s en 3 s, +0,25 s por cada acierto de agua anterior; **se acumula** en freno y en tiempo: un enfriado nuevo **suma su −30 % al freno que le quedaba** (con un tope de −50 %: dos golpes seguidos ya lo dejan en −50 %) y sus ticks a los que le quedaban, y desde ahí se va pasando a partes iguales en cada tick (sin parte permanente); **congelarlo** (Círculo polar, Nevada) le **quita el enfriado** entero;
  **aire**, el daño (no empuja al rival: al **disparar** un proyectil de aire, es el que dispara quien
  sale despedido **100 unidades** hacia atrás, en 0,25 s; la Corriente infinita (el cono de aire) no lo para y también lo despide siempre hacia atrás; el Vendaval no lo despide) y +5 %
  de velocidad de **vuelo** y +5 % de **velocidad de proyectil** de sus disparos de aire para quien golpea (tope +200 % cada una); **electricidad**, el daño, parálisis
  de 0,2 s y +8 % de velocidad de **ataque** para quien golpea (tope +80 %); **fuego**, sin
  daño instantáneo: el daño del golpe en una quemadura de **12 ticks** de 0,25 s (3 s; cada uno, 1/12 del golpe), con un
  tick más por cada acierto de fuego anterior de ese pájaro; si le da otro acierto de fuego **mientras
  arde**, la quemadura **estalla en llamas**: le quita de golpe lo que le quedaba más toda la quemadura
  nueva y deja de arder (mismo daño total, todo a la vez; el siguiente acierto le vuelve a prender); un
  acierto que estalla suma **2 ticks** en vez de 1 a sus quemaduras siguientes; **sangre**, con los
  mismos ticks que el fuego: sin daño instantáneo, **robo de vida** del daño del golpe en 12 ticks
  de 0,25 s (+1 tick por cada acierto de sangre anterior), y quien golpea se cura el **10 % de lo que le
  quita cada tick** con su primer acierto de sangre, **+5 % con cada acierto siguiente** (15 %, 20 %…),
  **hasta el 100 %** (`BLOOD_HEAL_FRACTION`, `BLOOD_HEAL_PER_HIT`, `BLOOD_HEAL_MAX`); se acumula (un robo nuevo suma lo que le quedaba al anterior y lo reparte en sus ticks), salvo con las **Fauces** (cono de sangre): si el enemigo ya sufre robo de vida, el zarpazo cuenta como acierto de sangre (primero sube la curación, +5 %) y lo que le quedaba se inflige y se cura **de golpe**, sin robo nuevo; **oscuridad**, el daño,
  −5 de confianza (como mucho le quita el **80 %**: no baja del 20 % de la suya) y un **silencio** de 0,5 s (suma 0,5 s a la recarga en curso de todas
  sus habilidades; un aura encendida se apaga ese rato); **luz**, el daño y la **confianza por encima de 100**: cada acierto de luz (también el golpe al chocar de la pasiva Fulgor) le **sube la confianza**: la primera vez **+5**, y cada subida **5 más** que la anterior (+10, +15, +20…; `LIGHT_CONFIDENCE_FIRST_GAIN`, `LIGHT_CONFIDENCE_GAIN_STEP`). Lo que pase de 100 es el **extra de luz** (105 → 5 %), y sirve para dos cosas: (1) cuando un proyectil de luz choca con un ataque del rival, **tira una vez** con el extra como probabilidad de **absorberlo**: no lo rompe, lo **absorbe** (desaparece de la arena), la confianza **vuelve a 100** y el proyectil queda **cargado**: suma **el 50 % del daño de lo absorbido** (antes de resistencia; se acumula si absorbe más) al golpe que dará si acierta, y se hace **un 50 % más grande** (hitbox de impacto y alcance para absorber; no crece más con nuevas absorciones), con una partícula auxiliar de luz cargada que lo rodea (`LIGHT_ABSORB_DAMAGE_FRACTION`, `LIGHT_ABSORB_SIZE_FACTOR`); (2) si no se ha gastado absorbiendo, el siguiente **golpe de luz** que acierta es **crítico**: daño × (1 + extra) (105 → ×1,05; 110 → ×1,10) y la confianza **vuelve a 100**. El golpe crítico, ya gastado el extra, **vuelve a subir la confianza** (sin tope); absorber no la sube. Así: 105, crítico ×1,05 → 110, crítico ×1,10 → 115, crítico ×1,15 → 120… Un choque con el rival con Fulgor es un golpe de luz más (crítico con el extra, y vuelve a subir). Ya **no hay probabilidad de romper propia de la luz**: sin extra, un proyectil de luz no absorbe nada. Los proyectiles de luz nunca se rompen. Las **mejoras de romper** del árbol dan
  capacidad de romper a cualquier proyectil.
  Detalle en [habilidades.md](habilidades.md).
- **Qué hace cada habilidad** (pasivas al chocar y auras, conos, golpes en área, especiales,
  sangre, oscuridad y luz), con su daño, recarga, tamaño y efecto: en
  [habilidades.md](habilidades.md), sección "Qué hace cada habilidad en el duelo".
- **Choques:** cuando tu pájaro y un rival se tocan (sus radios de golpe se juntan), **no se
  hacen daño** por chocar. Pero cada uno que lleve una **pasiva de nivel 1** (P1, "al chocar") le
  da al otro **un golpe del elemento de esa pasiva**, como un acierto de una habilidad de ese
  elemento: 1 golpe de daño (el fuego, en quemadura; la sangre, robo de vida en ticks) con su
  efecto (el agua frena, la electricidad paraliza, la oscuridad quita confianza y silencia), y se
  lleva lo que ese elemento da a quien golpea (aire: vuelo y proyectil; electricidad: ataque;
  tierra: resistencia; luz: confianza y crítico). Siempre acierta y cuenta como acierto de su
  elemento (`DuelGame.touchEffect`). Sin pasiva, el choque no hace nada; con un aura (P2), tampoco, salvo con Choque en recarga (el centro de su árbol) mientras está en enfriamiento: aplica la pasiva 1 de su elemento. Los dos se
  **quedan quietos un instante** (0,18 s), con un destello en el punto del choque, y **salen
  rebotados** cada uno hacia su lado; no vuelven a chocar hasta pasados 0,8 s
  (`BUMP_STOP_SECONDS`, `BUMP_COOLDOWN_SECONDS`).
- **Final:** gana el rival si deja sin vida a **todo tu equipo** (con oleadas, a todos los de todas
  las oleadas: sección 1); ganas tú si tu mascota que lucha lo deja sin vida (esa es **la ganadora**). Si caen los dos a la vez sin más en tu
  equipo, gana el que menos por debajo de cero ha quedado (con empate, tu mascota). **Tiempo:** cada combate
  dura como mucho **120 s** (con oleadas, cada oleada tiene sus 120 s; `FIGHT_TIME_LIMIT_SECONDS`); en la
  barra lateral, arriba, se ve el tiempo que queda ("Tiempo 1:23", en rojo los últimos 10 s). Si se acaba
  con los dos en pie, **gana el que más vida tenga**: tu pájaro que lucha contra la suma de los rivales en
  pie (con empate, tú); no cuentan las mascotas que esperan ni las oleadas que faltan. Sale el
  **resumen del final** y se queda hasta que se pulsa **Aceptar**, que vuelve al bioma. Es corto, para que quepa
  sin desplazarlo: si se ha ganado; en una fila, el oro, la experiencia, si sube de nivel y lo que ha durado el
  combate; y una tabla con una fila para **tu equipo** y otra para **los rivales** (todas sus mascotas juntas): daño
  hecho (la vida que le han quitado al otro bando, contando quemaduras, sangrados y zonas, sin lo que pasa de cero),
  golpes acertados de los ataques lanzados (un ataque puede dar varios) y vida recuperada (`DuelSideStats`,
  `DuelGame.statsOf`). Una mascota con satisfacción 0
  pierde nada más empezar.
- **Se puede salir en cualquier momento** (botón de cerrar o atrás).
- **Recompensa:** cada duelo da **oro**: **10** si ganas y **5** si pierdes, también en los
  entrenamientos (`GameRules.duelGold`); en la partida normal, un **50 % más** (15 y 8) si todo el
  equipo que entra está **bien cuidado** (sección 4). Si ganas, **la ganadora** se lleva además la
  **experiencia** de todo el equipo (1 XP por cada golpe que haya dado cualquiera de tus
  mascotas, según lo bien cuidada que esté: sección 5) y, si sube de nivel, su **punto de
  habilidad**; las demás del equipo, nada (aunque hayan hecho casi todo el daño). En la campaña, la habilidad
  del jefe la aprende una de las que han luchado (sección 1).
  Todo sale en el resumen del final. Además, en la partida normal, cada mascota que ha luchado
  gasta **10 de energía y 10 de aseo**, cumple su deseo de pelear si lo tenía y la ganadora gana
  **+1 de vínculo** (sección 4).
- **Pantalla:** la arena ocupa casi todo; a la derecha, fuera de ella, una **barra lateral**
  estrecha (216 dp) con **tres pestañas verticales** a su izquierda, como las del cajón del bioma (`SideFolderTabs`: solo su icono; la
  elegida, con el borde dorado, se funde con su página). Arriba de la página, siempre, el tiempo (en la Beta, con el oro del combate) y, con
  oleadas, en cuál vas. Las pestañas: **Mejoras** (`CombatUpgrades`: las de la mascota que lucha; en la Beta se **compran** ahí, y una
  moneda en la pestaña avisa de que ya se puede), **Controles** (la de entrada: los tres modos, uno debajo del otro, con lo que hace tocar la arena
  y, abajo del todo, la barra de habilidades: la
  automática, en gris y con un velo oscuro encima, sin tapar el aro de su recarga; la manual, a todo color; tocar una
  la hace la manual) y **Stats**, con la
  ficha del rival (arriba) y la tuya (abajo), separadas por una raya. Cada ficha, de arriba abajo: pájaro, nombre y nivel en una fila; **vida** (barra y "actual / máxima", que baja con cada golpe; la máxima es con la que empieza, y la barra es **más corta** si empieza con menos de 100: a la mitad de vida, la mitad de larga); con oleadas, encima, en cuál vas y cuántos rivales quedan; **stats** del
  momento, **dos por fila**, solo con su icono y su valor, **todos con su valor de ahora** (ataque = daño por golpe, con el frenesí; **frenesí**, ×; velocidad de ataque = ataques por segundo,
  con lo ganado con la electricidad y lo que frena el agua; confianza, con lo que quita la oscuridad mientras dura su marca; resistencia; velocidad
  de vuelo en % de la normal, con el aire, el agua y su tamaño; **velocidad de proyectil** de sus disparos de aire en % de la normal, con lo ganado con el aire; en **dorado** si está por encima de como empezó y en **rojo** si por debajo); y sus
  **habilidades** de ahora en iconos (la pasiva, si lleva, y las dos activas). Romper no es un stat del
  pájaro sino de cada habilidad: si una lo tiene (la mejora de Romper, solo en el cono), debajo de su icono se ve "rompe N %" (o
  "absorbe N %" en las de luz: su extra de luz). En la arena, cada pájaro lleva su **barra de vida** justo debajo
  (verde la tuya, roja la del rival), también **más corta** si empieza con menos de 100 de vida
  (y más larga con más, hasta el doble) y **tu pájaro** lleva encima la **flecha amarilla** de la
  mascota seleccionada, como en el bioma. Al lado de cada barra, los **puntos de vida** que le quedan. Arriba, en
  el centro de la arena, un reloj con **lo que lleva el combate** (`FightClock`).

Con los mismos stats (medido con el golpe de 12; con el de 8 dura más, y **antes del frenesí**) un duelo dura de media **~35 s** y cada uno gana la mitad de las veces;
con tu mascota algo desmejorada (vida 70, daño y confianza al 70–75 %) pierde casi siempre.

**Tamaño de cada activa** (ajuste de balance, `PetSkillsCatalog.HIT_SIZES`): partícula y zona de golpe
de Ráfaga × 1,1, Rayo × 1,1 y Sombra × 0,85 (activa 1), y de Lenguas de fuego × 0,9, Marea × 1,3, Roca
× 1,05, Destello × 0,85, Orbe oscuro × 0,85 y Colmillo × 1,1 (activa 2); las demás, × 1 (detalle en
[habilidades.md](habilidades.md)).

## 1. Modo de la partida, campaña, elementos y mejoras

**Modo de pruebas** (`PetController.startTestMode`/`stopTestMode`, `TestModeDialog`). El juego se abre siempre en la
**partida normal**. En las compilaciones **de depuración**, las opciones (engranaje) llevan el interruptor **Activar modo de
pruebas**: nada de lo que pase con él se guarda, y al desactivarlo (o al cerrar el juego) vuelve la partida guardada tal
como estaba. Al activarlo se entra directamente a elegir **por qué jefe se va**, con el siguiente de tu partida ya marcado:
- **Un jefe** (o la campaña terminada): al tocarlo se ve cómo estaría la partida al llegar a él (equipo y niveles,
  habilidades, mejoras, plumas, oro, especies y biomas) y **Empezar** la abre ahí, con las reglas de la partida normal
  (`CampaignStart`). Solo está desbloqueado lo de esas alturas.
- **Todo desbloqueado** (el otro botón): el modo libre (`GameMode.test`), el de la tabla, con absolutamente todo abierto.

Lo que se supone al empezar en un punto (siempre sale lo mismo para el mismo punto; lo que ya se tuviera, se conserva):

| Qué | Suposición |
|---|---|
| Mascotas | Las que se tengan, ya crecidas, y si faltan, hasta **1, 2, 3, 4 y 5** con 0, 1, 3, 7 y 15 jefes vencidos: las cuatro iniciales y una del último elemento que ha salido |
| Nivel | **1,5 victorias por punto** del recorrido y **30 XP** por victoria, para la de menos nivel de las que se tenían entonces |
| Habilidades | Cada jefe enseña la suya a una mascota que pueda aprenderla (la que menos sepa); se equipan las de más nivel |
| Mejoras | Una aprendida por cada nivel: el 60 % en la automática y el resto en la manual |
| Cartas y especies | Las cartas de los jefes vencidos y un paquete normal por cada 2; las especies que se completan con ellas, compradas |
| Biomas | La pradera, uno más por cada 2 jefes vencidos y los de sus mascotas; el de pago no (se puede probar a comprarlo) |
| Plumas | Además de las gastadas en las mejoras, 1 sin gastar por cada jefe vencido, de las que regalarían sus mascotas |
| Resto | 3 de oro por victoria, 1000 diamantes y el tutorial acabado |

| | Modo de pruebas (todo desbloqueado) | Partida normal |
|---|---|---|
| Se guarda | **Nada**: se juega sobre una copia en memoria de la partida y al desactivarlo o cerrar el juego se pierde (`PetController.persistent`) | Todo |
| Habilidades | Todas, para todas las mascotas (cada una las equipa como quiera) | Solo las de sus elementos que conoce |
| Mejoras | Gratis, sin aprenderlas y en cualquier orden (aparte de las de la partida normal: `testUpgrades`) | Se aprenden con plumas (con su tiempo), por ramas; las aprendidas funcionan siempre |
| Combate | Combate rápido, entrenamiento y la campaña con todo abierto (sección 0) | **Entrenamiento**, **Campaña** o **Campaña Beta** (abajo) |
| Aprender | — | Solo en la campaña, venciendo a su jefe |

Al pasar a la partida normal, cada mascota se desequipa lo que no conoce (ataca con su básica).

**Elementos.** Cada especie tiene un **elemento primario** y una lista de **elementos
secundarios**: las comunes, poco comunes y raras, **uno**; las **épicas y legendarias, dos**. El primero de la lista es el
principal (decide la mejora de nivel 5 de la especie). Ya no hay "tipo" ni alineamiento (luz, oscuridad, elemental).

En la partida normal solo puede aprender y usar habilidades de sus elementos (`PetSkillsCatalog.canEverUse`):
- de su elemento **primario**, todas;
- de los **secundarios**, las dos pasivas y las **activas hasta el nivel de su rareza** (`secondaryMaxLevelFor`; la de la
  mascota, que en las de cría es más alta que la de su especie: reglas-de-cuidado.md, sección 4). La
  activa de **nivel 6 es solo del primario**, en cualquier rareza.

| Rareza | Elementos secundarios | Hasta qué activa de ellos |
|---|---|---|
| ★ Común | 1 | 1 |
| ★★ Poco común | 1 | 2 |
| ★★★ Rara | 1 | 3 |
| ★★★★ Épica | 2 | 4 |
| ★★★★★ Legendaria | 2 | 5 |

Los elementos secundarios los da la especie, no la rareza de la mascota: una común criada hasta ★★★★★ sigue con uno, pero usa
sus activas hasta la 5. Lo que hereda una cría (nivel, habilidades y mejoras de sus dos padres) está en
[reglas-de-cuidado.md](reglas-de-cuidado.md), sección 3.

Los rivales y los jefes siguen la misma regla (`DuelSetup.canUse`). Una partida guardada con alguna de un secundario por encima
del tope la conserva aprendida, pero ya no se puede usar: se desequipa y se devuelven sus puntos (`GameRules.migrate`). Todo elemento es el primario de alguna especie. Ver la
tabla de la sección 2.

**Entrenamiento (partida normal).** El combate de siempre, contra un rival igual de fuerte que
tu equipo o algo más (abajo). Se ganan oro y experiencia, pero **no se aprende ninguna
habilidad** (`GameRules.trainingOutcome`).

### Campaña (partida normal)

Al empezar, cada mascota solo conoce la **básica de su elemento primario**: **ninguna pasiva**
viene de base. La básica viene ya **equipada** en la habilidad 1 (`PetSkillsCatalog.withBasicEquipped`): si se
vacían los dos huecos de activas, vuelve a ella. Las demás se aprenden en la **campaña** (`CampaignCatalog`): un **jefe** por cada
habilidad de la cuadrícula salvo las básicas (56: la básica se enseña junto a la pasiva 1) y, entre un jefe y el siguiente, **dos escenarios intermedios**
que hay que superar para seguir (**uno** antes del 2.º y del 3.º jefe, `CampaignCatalog.stagesBefore`; en total, 164
puntos de recorrido: `CampaignCatalog.nodes`; las partidas de antes pasan al punto equivalente). Los intermedios solo dan oro y experiencia (como el
entrenamiento) y son **oleadas** de rivales (abajo). Al
vencer a un jefe:
- Se **aprende su habilidad** al momento: solo puede aprenderla una mascota que **haya luchado**
  contra él (que haya salido a la arena), que pueda usarla (de sus elementos y, si es de un secundario, sin pasar de su
  tope) y que aún no la conozca. Si varias
  pueden, la aprende **una sola**: la ganadora si puede y, si no, la primera que salió
  (`GameRules.campaignOutcome`). El cartel del final dice quién (*"¡X ha aprendido Y!"*) o, si
  ninguna podía, *"¡Ups! Parece que ninguno de tus pájaros podía aprender Y"* (en los jefes de nivel 1, *"…Brasas ni Bola de fuego"*).
- Los **jefes de nivel 1** (el primero de cada elemento, 8) llevan
  **siempre la pasiva 1 y la básica del elemento del escenario** (nunca de su elemento
  secundario), y se puede aprender **cualquiera de las dos** (`CampaignCatalog.teaches`): sin
  ninguna, una al azar; con una, la que falta; con las dos, nada. Los demás jefes enseñan solo la
  suya y ya pueden mezclar habilidades de sus elementos.
- La **primera** victoria contra cada jefe da **cartas de su especie**: la mitad de las que hacen falta para completarla
  (1, 2, 3, 4 o 5 según su rareza), y el resultado del duelo lo avisa. **No** se desbloquea sola: hay que completar sus
  cartas y **comprarla** con oro para que salga en tus biomas (reglas-de-cuidado.md, "Especies"). En la partida normal un
  polluelo solo puede crecer a especies desbloqueadas: las cuatro **iniciales** (petirrojo, avión común, gaviota reidora y
  gorrión) y las **compradas**. En el modo de pruebas, todas.
- Se **desbloquea el siguiente punto del recorrido** (`GameStateEntity.campaignProgress`, que
  cuenta los puntos superados, intermedios incluidos). Solo se puede jugar el siguiente al
  último superado; los ya superados se pueden **repetir** siempre (por ejemplo, para que la
  aprenda otra mascota).
- Además, el oro de siempre (10 / 5, o 15 / 8 con el equipo bien cuidado) y la experiencia para
  la ganadora.

**El mapa** (`CampaignMap`): a pantalla completa, el recorrido entero en **zigzag** (de izquierda
a derecha hasta el borde, baja una fila y vuelve hacia la izquierda), que se desplaza en
vertical; cuántos puntos caben en cada fila depende del ancho de la pantalla. Al abrirlo se
centra en el punto en que vas. Los **jefes** se ven en grande: el **pájaro** al que te enfrentarás (siempre la
misma especie para cada jefe: `CampaignCatalog.bossSpecies`) con un **icono pequeño de su
elemento** y su nombre, **sin decir qué habilidad enseña**. Los intermedios son marcadores
pequeños (1 y 2). Un camino los une: dorado lo recorrido, discontinuo lo que queda. Superados en
dorado, el siguiente resaltado en blanco, los demás oscurecidos. La X (o atrás) vuelve.

Perdiendo, solo el oro. Antes de luchar se ve al jefe en la misma pantalla en que se elige el
equipo (sección 0).

**Orden de los escenarios.** Dentro de cada elemento se aprenden en este orden: **básica o
pasiva 1** (el mismo escenario), **activa 2**, **pasiva 2** y las **activas 3 a 6** (así, para
aprender una habilidad antes se han superado los jefes de las anteriores de ese elemento, y el
jefe de la pasiva 2 ya puede llevar la activa 2 de su elemento). Los elementos
van **en escalera**: en cada vuelta, cada elemento que ya ha entrado enseña la siguiente de las
suyas, en el orden fuego, aire, agua, tierra, electricidad, luz, oscuridad y sangre. Empiezan los
cuatro clásicos; en la 2.ª vuelta entra la electricidad, en la 3.ª la luz, en la 4.ª la
oscuridad y en la 5.ª la sangre.

| Escenario | Habilidad que enseña | Elemento · nivel | Jefe (especie) |
|---|---|---|---|
| 1 | Brasas o Bola de fuego | Fuego · pasiva 1 o activa 1 | Petirrojo |
| 2 | Viento a favor o Ráfaga | Aire · pasiva 1 o activa 1 | Avión común |
| 3 | Enfriar o Disparo de agua | Agua · pasiva 1 o activa 1 | Gaviota reidora |
| 4 | Piel de piedra o Enraizar | Tierra · pasiva 1 o activa 1 | Gorrión |
| 5 | Lenguas de fuego | Fuego · activa 2 | Carbonero |
| 6 | Ventisca | Aire · activa 2 | Avión común |
| 7 | Marea | Agua · activa 2 | Gaviota reidora |
| 8 | Roca | Tierra · activa 2 | Perdiz roja |
| 9 | Descarga o Rayo | Electricidad · pasiva 1 o activa 1 | Herrerillo |
| 10 | Antorcha | Fuego · pasiva 2 | Colirrojo tizón |
| 11 | Céfiro | Aire · pasiva 2 | Alondra común |
| 12 | Círculo polar | Agua · pasiva 2 | Focha común |
| 13 | Geomancia | Tierra · pasiva 2 | Urraca |
| 14 | Chispazo | Electricidad · activa 2 | Herrerillo |
| 15 | Fulgor o Resplandor | Luz · pasiva 1 o activa 1 | Paloma blanca |
| 16 | Láser de calor | Fuego · activa 3 | Jilguero |
| 17 | Vendaval | Aire · activa 3 | Mosquitero |
| 18 | Aguja de hielo | Agua · activa 3 | Zarapito real |
| 19 | Arenal | Tierra · activa 3 | Herrerillo capuchino |
| 20 | Electricidad estática | Electricidad · pasiva 2 | Vencejo |
| 21 | Destello | Luz · activa 2 | Paloma blanca |
| 22 | Penumbra o Sombra | Oscuridad · pasiva 1 o activa 1 | Mirlo |
| 23 | Deflagración | Fuego · activa 4 | Cernícalo |
| 24 | Corriente infinita | Aire · activa 4 | Mosquitero |
| 25 | Nevada | Agua · activa 4 | Zarapito real |
| 26 | Perdigonada | Tierra · activa 4 | Avutarda |
| 27 | Megalochispa | Electricidad · activa 3 | Golondrina |
| 28 | Aura sagrada | Luz · pasiva 2 | Lavandera |
| 29 | Orbe oscuro | Oscuridad · activa 2 | Mirlo |
| 30 | Espinas o Sangría | Sangre · pasiva 1 o activa 1 | Cuervo |
| 31 | Torre de fuego | Fuego · activa 5 | Treparriscos |
| 32 | Mariposas | Aire · activa 5 | Halcón peregrino |
| 33 | Anillo de hielo | Agua · activa 5 | Martín pescador |
| 34 | Círculo de runas | Tierra · activa 5 | Trepador azul |
| 35 | Tormenta en abanico | Electricidad · activa 4 | Oropéndola |
| 36 | Lanza de luz | Luz · activa 3 | Mito |
| 37 | Velo | Oscuridad · pasiva 2 | Curruca capirotada |
| 38 | Colmillo | Sangre · activa 2 | Cuervo |
| 39 | Purgatorio | Fuego · activa 6 | Estrilda común |
| 40 | Tornado | Aire · activa 6 | Abejaruco |
| 41 | Toque helado | Agua · activa 6 | Flamenco |
| 42 | Lluvia de meteoros | Tierra · activa 6 | Abubilla |
| 43 | Tormenta eléctrica | Electricidad · activa 5 | Arrendajo |
| 44 | Estallido solar | Luz · activa 4 | Mito |
| 45 | Pesadilla | Oscuridad · activa 3 | Curruca cabecinegra |
| 46 | Amarre | Sangre · pasiva 2 | Camachuelo |
| 47 | Relámpago en cadena | Electricidad · activa 6 | Pájaro carpintero |
| 48 | Juicio | Luz · activa 5 | Garza bueyera |
| 49 | Zarcillos de oscuridad | Oscuridad · activa 4 | Mochuelo |
| 50 | Encanto carmesí | Sangre · activa 3 | Alcaudón |
| 51 | Prisma | Luz · activa 6 | Cigüeña blanca |
| 52 | Tinieblas | Oscuridad · activa 5 | Cárabo común |
| 53 | Fauces | Sangre · activa 4 | Alcaudón |
| 54 | Ejército espectral | Oscuridad · activa 6 | Chotacabras |
| 55 | Hemorragia | Sangre · activa 5 | Quebrantahuesos |
| 56 | Vampirismo | Sangre · activa 6 | Milano real |

**El jefe** (`CampaignBoss`): de una especie cuyo **elemento primario** es el de la
habilidad del escenario, y **lleva equipada esa habilidad**. Si hay varias especies de ese elemento, se
reparten sus 7 escenarios **en tramos seguidos, de la más común a la más rara** según la
rareza de cada especie (ver [reglas-de-cuidado.md](reglas-de-cuidado.md), sección 4;
`CampaignCatalog.bossOrder`): con 5 especies se repiten dos de ellas; con 6, solo
la primera, y con 7 (el fuego), ninguna. Así cada especie sale al menos una
vez y las raras (abejaruco, martín pescador, flamenco...) quedan para los escenarios avanzados. Su fuerza se
calibra con **puntos de dificultad**, ocultos al jugador:
- Cada habilidad aprendida vale **su nivel** dentro de su tabla (la pasiva de nivel 1 o la
  básica, 1 punto; un aura, 2; la activa de nivel 4, 4). Cada **mejora aprendida** de una habilidad,
  **1 punto**; de una nacida de cría solo cuentan las que podría llevar otra cualquiera (una rama).
- La referencia, entre todas tus mascotas (pueden ser de la misma o de varias), es la **pasiva de
  nivel más alto**, las **2 activas de nivel más alto** y las mejoras de las **2 habilidades más
  mejoradas** (que no tienen por qué ser esas). Por ejemplo, un aura, una activa de nivel 4 y otra
  de nivel 2, y dos con 3 y 2 mejoras: 2 + 4 + 2 + 3 + 2 = 13 puntos. Al empezar (solo la
  básica), 1 punto.
- **Sin tope de nivel, pero solo con lo ya enseñado:** el jefe solo lleva habilidades que la
  campaña ya ha enseñado (las de los escenarios anteriores y la del suyo; `CampaignBoss.taughtBefore`),
  de cualquier nivel. Como cada elemento enseña las suyas en orden, las de más nivel que la del
  escenario solo pueden venir de un **elemento secundario** (hasta el tope de su rareza). Sí puede llevar mejoras.
- Los jefes pueden llevar siempre **sus tres huecos** (pasiva, automática y manual). Con los puntos
  se monta su arsenal (`CampaignBoss.build`), en este orden:
  1. **La habilidad que enseña**, obligatoria, en su hueco (pasivo, manual si es de las activas 3, 5
     o 6, o automático). Cuesta su nivel, quepa o no (lo normal al aprender una de un nivel nuevo).
     Los escenarios de nivel 1 enseñan la pasiva 1 y la básica: lleva las dos y paga una.
  2. **La mejor pasiva**: la de más nivel ya enseñada, de su elemento primario o de los secundarios, que
     quepa en los puntos; si no cabe ninguna, la de nivel 1 de su elemento, gratis.
  3. **La mejor activa** (en el otro hueco): la de más nivel ya enseñada, de sus elementos, que
     quepa y sea **del otro grupo**: si la primera es de las activas 1, 2 y 3 (recarga rápida),
     de las 4, 5 y 6 (recarga larga), y al revés; si no cabe ninguna, la automática es la básica y
     no lleva manual. Si la del escenario es pasiva, sus dos
     activas así (la primera, si no cabe ninguna, la básica de su elemento, gratis).
  4. Lo que quede, en **mejoras** de sus dos activas (1 punto cada una), de una en una y al azar,
     cada mejora una vez y respetando las ramas del árbol y, en las activas 1, 2 y 3, una por rango (`SkillUpgrades.unlockable`). Si aun así
     sobran (ya no caben más), se quedan **sin repartir**. Los enemigos nunca llevan lo que da una **cría** (varias ramas) ni el nivel de especie.
- Su **nivel** es el de tu mascota de más nivel, con todas sus necesidades al máximo. El **jefe** tiene
  **100 + 12 de vida por nivel** (`DuelBalance.BOSS_HEALTH_PER_LEVEL`): algo más que tus mascotas
  (10 por nivel), pero pueden entrar varias en el mismo combate.
  No cambia con el número de mascotas de tu equipo.

**Escenario de cada jefe** (`CampaignCatalog.arenaBiome`): el jefe y sus intermedios se
luchan en un fondo según el elemento de la habilidad que enseña (se ve ya al elegir el equipo):

| Elemento | Escenario |
|---|---|
| Aire y electricidad | Alta montaña (`biome_highlands`) |
| Agua y sangre | Humedal (`biome_wetland`) |
| Tierra y oscuridad | Bosque atlántico (`biome_woodland`) |
| Fuego | Pradera (`biome_grassland`) |
| Luz | Costa (`biome_coast`) |

Fuera de la campaña, el combate es en el bioma de tu mascota.

**Escenarios intermedios: oleadas** (`CampaignBoss.stageWaves`). Hay **tantas oleadas como el
nivel de la habilidad del jefe que viene después** (con un jefe de nivel 2, 2 oleadas; de 1 a 6). Los de antes del
2.º y del 3.º jefe son más fáciles: **una oleada de un solo rival** (`CampaignCatalog.isEasyStage`). Cada oleada es de un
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
`STAGE_POINTS_FACTOR`) y solo con lo **ya enseñado antes de ese jefe** (sin tope de nivel): es de
una especie al azar y reparte como el jefe desde el paso 2 (la mejor pasiva, las mejores activas y
las mejoras), **sin conos ni especiales** (activas 4 y 6) y **solo con habilidades de su elemento
primario**. Al elegir el equipo se ve uno de la primera oleada y cuántas oleadas y rivales hay.

Se **dibujan como señuelos** (`DuelFighter.look`, `DecoyKind.lookOf`), aunque vuelan, atacan y se les
golpea como a cualquier rival: solo cambia su aspecto, siempre el que va con su elemento, y su nombre
("Señuelo de fuego"). Los jefes siguen siendo pájaros.

| Fuego | Agua | Aire | Tierra | Electricidad | Luz | Oscuridad | Sangre |
|---|---|---|---|---|---|---|---|
| Fuego | Hielo | Papel | Piedra | Acero | Espejo | Sombra | Hierro |

**Campaña Beta** (`BetaCampaign`, `BetaRun`; `DuelMode.CampaignBeta`). Es **el mismo recorrido** que la campaña, con el mismo
mapa, el mismo progreso y los mismos premios (oro, habilidad del jefe y cartas), pero otras reglas de combate. La campaña de
siempre no cambia, y durante el tutorial solo está ella.

- **Más oleadas, con menos vida.** Los enemigos se montan como en la campaña (con sus mejoras puestas desde el principio):

  | Punto | Oleadas | Vida de los de las oleadas | Vida del jefe |
  |---|---|---|---|
  | Intermedio | El nivel de la habilidad del jefe **+ 3** (de 4 a 9) | × 0,42, y **−0,03** por cada nivel de más (× 0,27 en el 6) | — |
  | Jefe | El nivel de su habilidad **+ 1** y, después, **el jefe solo** (de 3 a 8) | La misma | × 0,5 |

- **Oro de combate.** Cada acierto de tu equipo da **1** (`GOLD_PER_HIT`). Se ve en la barra lateral, solo vale en ese combate y
  no tiene que ver con el oro de la tienda.
- **Tus mascotas empiezan sin mejoras.** Con el oro de combate se compran las que **ya han aprendido**, en el orden del árbol, **en cualquier momento**: luchando,
  en la pestaña Mejoras (funcionan al instante), o en la pausa.
  Cuestan **4, 6, 8 y 10** de oro según su rango (0, 1, 2 y 3). Cada mascota, las suyas, y duran hasta el final del combate. Una nacida
  de cría puede comprar todas las ramas que heredó.
- **Pausa después de cada oleada** (menos la última; `BetaPause`). La arena se vacía y espera al jugador:
  1. **Una carta entre dos al azar** (`BetaCard`), que vale para todo el equipo hasta el final:

     | Carta | Qué da | Veces |
     |---|---|---|
     | Garras afiladas | +15 % de daño | 4 |
     | Ritmo | +15 % de velocidad de ataque | 4 |
     | Plumas veloces | +20 % de velocidad de vuelo | 2 |
     | Piel dura | +10 % de resistencia | 3 |
     | Descanso | Todo el equipo recupera el 35 % de su vida | Sin límite |
     | Sed de sangre | Cada acierto cura 1 de vida | 2 |
     | Botín | +1 de oro por acierto | 2 |
     | Doble filo | +35 % de daño, pero −15 % de resistencia | 1 |

  2. **Cambiar de mascota** (y comprar mejoras de la elegida): la que se va guarda su vida, sus mejoras y lo que lleve
     ganado, y puede volver. Las caídas no vuelven. Si cae la que lucha, sale la siguiente, como siempre.
- **Experiencia**: **0,8** por acierto en vez de 1 (`XP_FACTOR`), porque en un combate más largo se acierta más: por punto del
  recorrido se gana lo mismo que en la campaña.
- **Equilibrio** (todo en automático; [simulaciones](simulaciones/README.md), paso 100): se gana el **80 %** de los intermedios
  (66 % en la campaña) y el **84 %** de los jefes (87 %), y un combate dura unos 2 min.

**Tutorial** (compartido con reglas-de-cuidado.md). Una **partida normal nueva** empieza guiada (`TutorialRules`, `GameStateEntity.tutorialStage`): los **dos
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
  Lo criado y lo avanzado se queda, y ya no vuelve, ni al reabrir una partida sin mascotas. En las compilaciones **de
  depuración** da además **1000 de oro y 1000 diamantes** (`DEBUG_SKIP_GOLD`, `DEBUG_SKIP_DIAMONDS`), una sola vez.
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

**Mejoras: árbol de constelación** (`SkillUpgrade`, `SkillUpgrades`). Todas las habilidades de
combate tienen un árbol de mejoras. Cada mejora tiene un **rango** (su profundidad: 0 en el centro;
`SkillUpgrades.rankOf`) y un **tipo** (su rama). Cada una se **aprende** una vez, con una pluma, y desde entonces
**funciona siempre**: no hay puntos ni nada que equipar o quitar. Para aprenderla hay que tener **una de las anteriores de las que
sale** (`SkillUpgrades.parentsOf`, `canUnlock`). En el modo de pruebas se ponen y se quitan gratis y **en
cualquier orden**. Hay tres árboles: el de los **proyectiles** (activas 1, 2 y 3), el de las **áreas** (activas 5) y el de las demás.

**Árbol de los proyectiles: activas 1 y 2** (`SkillUpgrades.hasShotTree`; Rebote extendido y Precisión, solo la 2):

| Rango | Penetración | Daño | Utilidad |
|---|---|---|---|
| 0 (centro, sin tipo) | **Estallido** | ← el mismo | ← el mismo |
| 1 | **Penetración** | **Rebote** | **Réplica** |
| 2 | **Penetración II** · **Bifurcación** | **Rebote extendido** · **Precisión** (activa 2, tras Rebote) | **Réplica II** · según el elemento, **Bruma** (agua: 1 y 2), **Bruma oscura** (oscuridad: 2) o **Estática** (electricidad: 1 y 2) |

**Árbol de los proyectiles: activa 3** (largo alcance):

| Rango | Velocidad | Daño | Utilidad |
|---|---|---|---|
| 0 (centro, sin tipo) | **Estallido** | ← el mismo | ← el mismo |
| 1 | **Proyectil veloz**: +20 % | **Rebote** | **Réplica** |
| 2 | — | **Rebote II** · **Bifurcación** | **Réplica II** · **Velocidad del rayo I** (electricidad) |
| 3 | — | **Rebote III** (tras Rebote II) · **Bifurcación II** (tras Bifurcación) | **Velocidad del rayo II** (electricidad, tras la I) |

**Una sola por rango** (`SkillUpgrades.blockedBy`, `canAssign`; solo en el árbol de los proyectiles):
aprender una mejora deja **bloqueadas para siempre** las demás de su mismo rango. Con Réplica, por
ejemplo, no se puede aprender ni Rebote ni Penetración. Así, una activa 1 o 2 lleva como mucho 3
mejoras y una activa 3, 4. **Excepción, las nacidas de cría**
(`PetEntity.bornFromBreeding`): conservan a la vez todas las ramas que heredaron de sus padres
(`PetProgressionEntity.inheritedUpgrades`) y pueden **seguir hacia dentro** en cada una; abrir al lado una rama que no heredaron
sigue bloqueado. También se aplica en el modo de
pruebas y a los rivales y jefes.

**Árbol de las áreas: activas 5** (`SkillUpgrades.hasAreaTree`; se pueden llevar todas a la vez):

| Rango | Velocidad | Daño | Utilidad |
|---|---|---|---|
| 0 (centro, sin tipo) | **Área de efecto**: +15 % | ← el mismo | ← el mismo |
| 1 | **Recarga I**: cada acierto le resta 0,75 s | **Marcar** | **Réplica** (en la Torre de fuego, **Ola de calor**) · en la de tierra, **Gran círculo** |
| 2 | **Recarga II**: 1,5 s en total | — | **Bruma oscura** (oscuridad, tras Réplica) · **Petrificación** (tierra, tras Gran círculo) |

**Árbol de las demás** (pasivas y activas 4 y 6; se pueden llevar todas a la vez):

| Rango | Velocidad | Daño | Utilidad |
|---|---|---|---|
| 0 (centro, sin tipo) | **Área de efecto**: zona de golpe y partícula +15 % (`AREA_SIZE`). En el anillo (pasiva 2), en su lugar, **Choque en recarga** | ← el mismo | ← el mismo |
| 1 | **Recarga I**: recarga −10 % | **Daño I**: daño +10 % | **Potencia I**: efecto del elemento +10 % |
| 2 (rama 1) | **Recarga II**: recarga −20 % en total | **Daño II**: daño +20 % en total | **Potencia II**: efecto +20 % en total |
| 2 (rama 2) | — | **Zona de golpe**: +10 %, se suma al Área de efecto | **Réplica** (solo activa 4) |
| 3 | — | — | **Romper** (activa 4), tras Potencia II **o** Réplica |

- **Estallido** (`SkillUpgrade.burst`, `DuelGame.directHit`): al golpear, el proyectil **estalla**: su
  impacto se ve más grande y hace el mismo golpe (daño y efecto) a los **demás** enemigos que haya a
  **0,9 lados** del golpeado (`BURST_RADIUS`, más el radio de golpe de cada uno). El golpeado solo recibe
  el golpe **una vez**, así que contra un solo rival no cambia el daño: sirve en las oleadas de la
  campaña y en el señuelo. Vale para cada golpe directo del proyectil (también el del rayo de la
  Megalochispa y el de la Lanza de luz). En una réplica o en las mitades de la Bifurcación de la activa 3, el estallido
  es más pequeño, como ellas.
- **Penetración** (`SkillUpgrade.pierce`, `DuelShot.pierced`): al golpear, el proyectil **sigue su
  camino**, **semitransparente**. Cada vez que después toca a un enemigo tiene un **50 %** de acertar
  (`PIERCE_CHANCE`); si falla, lo atraviesa. A uno ya tocado no lo vuelve a tocar hasta separarse de
  él. Con **Penetración II** (`pierce2`) acierta **siempre** (y ya no se ve semitransparente). El
  bumerán de la Ventisca sigue su recorrido y puede volver a golpear a la vuelta, también al mismo.
  Lenguas de fuego y Marea se acaban en el primer golpe, como las demás; con ella atraviesan, también con la estela.
- **Bifurcación** de las activas 1 y 2 (`SkillUpgrade.split`, `DuelGame.splitShots`): al golpear, el
  proyectil **se divide en dos** que salen rectos por la **espalda** del golpeado, a **90°** uno de otro
  (45° a cada lado, `SPLIT_ANGLE`), con todo el daño y el mismo tamaño. Cada mitad tiene el mismo **50 %** de
  acertar, se ve semitransparente y sigue también tras golpear; no se vuelve a dividir. Las de corto
  alcance recorren otra vez su alcance desde ahí, en línea recta.
- **Partidas de antes** (`UpgradeMigration`): al cargar, en los proyectiles Área de efecto pasa a ser Estallido; en las áreas,
  Daño I pasa a ser Marcar y Potencia I, Réplica (en la de tierra, Gran círculo, y Potencia II, Petrificación). Lo que
  sigue en el árbol se queda; lo demás se cambia. Se saben **tantas** mejoras como
  antes: por las que ya no están, otras del árbol nuevo. La que se estuviera entrenando pasa a otra, con el tiempo que le quedaba.
- El rango 2 de la rama 1 **sustituye** al rango 1 (−20 % / +20 % en total, no −30 % / +30 %);
  la Zona de golpe **se suma** al Área de efecto (+25 % en total).
- **Efecto del elemento** (Potencia, `DuelFlyer.effectFactorOf`), sobre el valor base de la
  habilidad: electricidad, la parálisis; tierra, la resistencia por acierto (5 % → 5,5 %); fuego, el
  daño del estallido de combustión; agua, el enfriado (30 % → 33 %); aire, la velocidad de vuelo y
  de proyectil por acierto; luz, la confianza por acierto; oscuridad, la confianza que quita;
  sangre, la curación del robo de vida.
- **Réplica** (`SkillUpgrades.replicaChance`, `DuelGame.scheduleReplica`): a veces, cada lanzamiento se
  repite **0,5 s** después (`REPLICA_DELAY`). Una réplica no vuelve a replicarse.
  - **Activas 1, 2 y 3**: con un **25 %** (`SHOT_REPLICA_CHANCE`; **50 %** con **Réplica II**, `replica2`), un
    **segundo proyectil** con **todo el daño** y la **mitad de tamaño**, que sale de donde esté el
    pájaro en la **misma dirección** que el primero (no vuelve a apuntar) y siempre puede golpear.
  - **Activas 4 (cono) y 5 (área)**: con un **20 %** (`REPLICA_CHANCE`), el lanzamiento se repite **en la
    misma zona** con la **mitad de tamaño y de daño**; si la habilidad ya tenía su propia réplica
    (Torre de fuego, Tormenta eléctrica), la copia también la hace.
  - En las **activas 5**, además, **cada lanzamiento** (acierte o no, pero no las réplicas ni el segundo de Marcar) deja al
    caer una **zona** del tamaño del área para **todo el combate**, que actúa sobre quien la toca (`SkillUpgrades.zoneOf`,
    `DuelZone`, `DuelGame.updateZones`). Varias zonas iguales no se suman, salvo las Brumas:

  | Habilidad | Lo que hace la zona de su Réplica |
  |---|---|
  | Hemorragia | Nube de sangre: quien la dejó se cura un **50 %** más con lo que sangra un enemigo que está dentro (`BLOOD_ZONE_HEAL`) |
  | Juicio | Zona de luz: el enemigo que apunta desde dentro falla **20 puntos** más (`LIGHT_ZONE_MISS`). No cuenta en las áreas y los conos, que no tiran la confianza |
  | Tormenta eléctrica | Electricidad: quien la dejó vuela un **50 %** más rápido dentro (`STATIC_ZONE_SPEED`) |
  | Torre de fuego | Ola de calor: el enemigo golpeado dentro recibe un **30 %** más de daño (`HEAT_ZONE_DAMAGE`) |
  | Anillo de hielo y Mariposas | Una **Bruma** (−5 % de vuelo, se acumulan), como la de las activas de agua |

- **Recarga** de las activas 5 (`SkillUpgrades.hitRecharge`): su recarga no cambia, pero cada lanzamiento que alcanza a alguien le
  resta **0,75 s** (`HIT_RECHARGE_1`) o, con la II, **1,5 s** en total (`HIT_RECHARGE_2`). Una vez por lanzamiento, aunque golpee
  varias veces o a varios; las réplicas no cuentan.
- **Marcar** (`SkillUpgrade.mark`, `DuelMark`, `DuelGame.updateMarks`; activas 5): cada enemigo alcanzado queda marcado y, a los
  **3 s** (`MARK_SECONDS`), la habilidad **vuelve a caer donde esté**. A él no le hace nada; a los demás enemigos, el ataque
  entero. Ese segundo lanzamiento no marca, no deja zona y no resta recarga. Si el marcado cae antes, no sale. Contra un solo
  rival no hace nada: sirve en las oleadas y en el señuelo.
- **Gran círculo** (`SkillUpgrade.bigCircle`; Círculo de runas): el círculo es un **40 %** más grande (`BIG_CIRCLE_SIZE`; con Área
  de efecto, +55 %).
- **Petrificación** (`SkillUpgrade.petrification`; Círculo de runas): al acabar el círculo, quien seguía atrapado se queda **de
  piedra 1 s** (`PETRIFY_SECONDS`): ni se mueve ni ataca.
- **Choque en recarga** (centro del anillo, `SkillUpgrade.coolingTouch`): mientras el aura está en
  enfriamiento, chocar con el rival le aplica la **pasiva 1 de su elemento** (Brasas, Penumbra…;
  `DuelGame.coolingTouchOf`). El anillo no tiene Área de efecto.
- **Romper** (`SkillUpgrades.BREAK_CHANCE`; solo el **cono**): cada ataque del rival que está dentro del
  cono mientras dura tiene un **15 %** de romperse (tira una vez; `DuelGame.breakWithCones`).
- **Rebote** (`SkillUpgrades.BOUNCES`): al tocar el borde de la pantalla el proyectil rebota **una
  vez** en vez de perderse y vuelve a tirar la confianza para ver si puede dar al rival. La
  condición siempre es tocar el borde: el **corto alcance** solo rebota si llega al borde antes de
  acabar su recorrido (el resto del camino sale reflejado en ese borde, `ShortPath.reflect`); si
  no, se acaba como siempre. La Megalochispa rebota en su dueño. En la activa 3, los rebotes de
  Rebote, Rebote II y Rebote III **se suman** (hasta 3, `SkillUpgrades.bounces`).
- **Rebote extendido** (`SkillUpgrade.bounceFar`; activa 2): tras rebotar, el proyectil sigue **hasta el siguiente borde**, sin
  límite de alcance, y ahí acaba a su manera (el bumerán vuelve desde ahí).
- **Precisión** (`SkillUpgrade.precision`, `DuelGame.reaim`; activa 2): a la **mitad** del recorrido (`REAIM_AT`) vuelve a apuntar
  a donde esté entonces el enemigo más cercano; tras un rebote, otra vez a la mitad de lo que le queda. Si iba fallado, se vuelve a tirar
  la confianza. No alarga su alcance. Las mitades de la Bifurcación no vuelven a apuntar.
- **Bifurcación** de la activa 3 (`SkillUpgrade.fork`, `DuelGame.forkShots`): al tocar el borde,
  el proyectil **se divide en dos** que salen rebotados y abiertos **25°** a cada lado
  (`FORK_ANGLE`), cada uno con la **mitad de daño** (`FORK_POWER`, como una réplica) y la **mitad de
  zona de golpe** (`FORK_SIZE`). Dividirse **no gasta rebotes**: cada mitad se lleva los que le
  quedaban. Cada una vuelve a tirar la confianza y **pueden acertar las dos**. Con **Bifurcación
  II** (`fork2`) las mitades vuelven a dividirse en el siguiente borde: cuatro proyectiles con
  **un cuarto** del daño del original, pero **sin encoger más** (la mitad de tamaño). Además, si dos trozos de la misma habilidad
  **se cruzan**, aunque sean de lanzamientos distintos, **se juntan** en uno (`DuelGame.mergeForks`): suman su daño y su tamaño (como mucho,
  2 veces el original, `MERGE_MAX_SIZE`) y siguen la dirección del lanzado más tarde (si son del mismo, una de las dos al azar). Los
  recién divididos no se juntan hasta separarse. Primero se divide (mientras pueda) y
  luego rebota. En la Megalochispa, la división va donde rebotaría: al llegar a su dueño salen dos
  rayos abiertos hacia el rival; con Velocidad del rayo I, en el borde, dos rayos rectos hacia su
  dueño. La Lanza de luz y el Láser de calor también se dividen (cada mitad, con su haz desde el borde).
- **Bruma / Bruma oscura** (`SkillUpgrade.mist`, `DuelMist`): cada acierto deja, donde estaba el
  rival, una niebla (oscura en la oscuridad) que dura **todo el combate**, de **0,8 pájaros** de
  radio (`MIST_RADIUS`). El rival que está dentro vuela un **5 %** más despacio (`MIST_SLOW`) por
  cada niebla que lo cubre: se superponen y se acumulan, hasta un **−50 %** (`MIST_MAX_SLOW`).
  A su dueño no le afectan.
- **Estática** (`SkillUpgrade.staticCharge`): un acierto de esa habilidad eléctrica **marca** al
  rival (partículas de estática encima) hasta que se consume. Si, marcado, recibe un **ataque de
  agua** (solo las activas 1 y 2 de agua, `SkillUpgrades.isWaterAttack`; el hielo y la nieve no),
  la marca se gasta y recibe **un golpe más** (el daño de golpe del atacante: `HIT_DAMAGE`, 5, ×
  su ratio de daño × frenesí, menos su resistencia) y la **parálisis** de la activa 1 eléctrica.
  Busca el combo con un compañero o con una habilidad de agua.
- **Velocidad del rayo I** (`SkillUpgrade.lightningSpeed`, `DuelShot.straight`,
  `DuelGame.moveStraightRay`): el rayo de la Megalochispa **ya no sigue a su dueño**: sale del
  borde y cruza la pantalla en **línea recta** hacia donde estaba su dueño al lanzarlo, hasta salir
  por el otro lado. Si en algún momento su trazo **toca a su dueño**, este se envuelve en rayos y
  **triplica** su vuelo (`LIGHTNING_SPEED_FACTOR`) durante **2 s** (`LIGHTNING_SPEED_SECONDS`;
  una vez por cruce; si ya la tenía, empieza de nuevo). Acertar al rival no la da, y golpearlo
  acaba el rayo como siempre. Con **Rebote**, al salir vuelve a cruzar desde ese borde, recto hacia
  donde esté su dueño entonces. También mueve el triple en manual.
- **Velocidad del rayo II** (`SkillUpgrade.lightningRam`): mientras dura la Velocidad del rayo,
  chocar con el rival, además de aplicarle su pasiva como siempre, lo **paraliza** como la activa
  1 eléctrica y, como excepción, **lo atraviesa**: no hay rebote ni parada, cada uno sigue con su
  vuelo (`DuelGame.passThrough`; solo esperan la recarga del choque para no volver a chocar).
- **Tamaño** en cada tipo de habilidad (`DuelFlyer.sizeOf`): proyectiles, su dibujo y su impacto;
  anillo, su radio (`auraRadius`); cono, su largo; área, su círculo (también el Juicio); la pasiva 1,
  la distancia a la que el choque cuenta; y en las especiales con objetos propios, su radio de golpe
  (llamas del Purgatorio, virotes del Toque helado y del Vampirismo, meteoritos, tornado, orbe y
  rayos del Relámpago en cadena, pájaros oscuros del Ejército espectral). **Recarga** (`DuelFlyer.cooldownFactorOf`):
  la recarga de la habilidad (la del anillo al apagarse, la de la manual y la automática), y también
  el ritmo de los meteoritos, el de los virotes que vuelven y, en la pasiva 1, el tiempo hasta poder
  volver a chocar.
- **En el libro:** al tocar una habilidad, el detalle muestra bajo el nombre **Equipar** y
  **Mejoras**, que abre la
  constelación: ocupa **toda la pantalla** en lugar del libro, con una flecha para volver y una **"i"** que explica cómo se aprenden.
  Se mueve arrastrando en vertical y en horizontal y se acerca o aleja pellizcando
  o con la rueda del ratón (sin botones). De fondo, un **cielo nocturno**: muchas estrellas pequeñas
  y unas pocas constelaciones de líneas finas en los bordes, que se mueve un poco al arrastrar.
  Cada nodo lleva su color de rama (velocidad y penetración cian, daño naranja, utilidad verde, centro dorado),
  y los aprendidos brillan. Tocar fuera cierra el cartel de la elegida. Al tocar uno se ve abajo qué hace y si está aprendido
  (`UpgradeConstellation`). En el modo de pruebas, el cartel lleva los botones de ponerla y quitarla, y el árbol, el de quitarlas todas. **Todas se leen siempre**
  (icono, nombre y qué hace), aprendidas o no, para decidir cuál aprender; las sin aprender salen
  apagadas. En la **partida normal**, si una sin aprender ya se puede aprender (sale del centro o de
  una aprendida), su detalle tiene el botón **Aprender · <tiempo>**, que gasta una pluma de la bolsa
  que sirva (`FeatherRules.learn`, dice cuál y cuántas hay); si no hay, qué pluma hace falta; si la
  mascota ya está aprendiendo otra, que espere; si no sale de una aprendida, que antes va la anterior;
  en las de nivel 6, que no se aprenden con plumas.
- Las que **bloquea** otra de su rango salen apagadas y con un **candado**; al tocarlas se ve cuál las bloquea. Antes de
  aprender una, el detalle dice cuáles bloqueará.
- Las partidas guardadas con el sistema de mejoras anterior al árbol las pierden al cargar (no hay partidas
  en producción).

Las de corto alcance recorren **2,5 lados** y acaban antes de llegar al borde (si
salen de la pantalla, se pierden, salvo con Rebote).

**Movimiento de las activas 2 (corto alcance).** Cada elemento mueve su proyectil a su manera
(`ShortShotSpecial`): Lenguas de fuego y Marea ondulan y dejan una estela que también golpea (se
acaban en el primer golpe, salvo con Penetración) y que, al estallar la cabeza al final (solo se ve), la va alcanzando; el
salpicón final de Marea (0,4 lados) enfría sin daño a quien no hubiera golpeado ya; Ventisca es un bumerán
que vuelve a su dueño en parábola, creciendo a la ida (de × 0,6 a × 1,5) y encogiendo a la vuelta
(si no golpeó a la ida, puede golpear a la vuelta); Chispazo estalla en rayos
al final (0,34 lados de radio); la Roca sale 2,3 veces más grande y encoge; Destello se queda 0,6 s
al final y colapsa con un estallido de 1,875 veces su zona de golpe; Orbe oscuro y Colmillo lanzan dos proyectiles en
hélice hacia donde estaba el enemigo, y cada uno golpea por su cuenta. Su zona de golpe se ajusta
por elemento. Los detalles y números, en [habilidades.md](habilidades.md).

- Megalochispa (rayo al revés) viaja **1,1 veces más rápido** que un proyectil normal (`DuelBalance.MEGASPARK_SPEED_FACTOR`); con Rebote, rebota en su dueño en vez de en el borde; y su recarga no empieza hasta que el rayo golpea al rival o llega a él (ver [habilidades.md](habilidades.md)).
- Las esquirlas de la Aguja de hielo se quedan clavadas en el borde 30 s (`IceNeedleSkill.stuckSeconds`).
- **Arenal** (tierra, activa 3): un puñado de arena que golpea con el efecto de la tierra (daño y resistencia para quien lo lanza); ya no ciega. Según viaja, la arena se abre: a lo largo de 5 lados de recorrido su zona de golpe (y su dibujo) crece hasta × 1,5 y su daño baja hasta × 0,5 (`SandSkill.spreadBirds`, `maxSize`, `minDamage`); luego se queda así.
- **Mariposas** (aire, activa 5): un remolino que dura **2 s** y golpea al aparecer y cada 0,5 s (4 golpes que se reparten el daño de un golpe
  en área). Cada golpe le **cambia la dirección** al enemigo: un **30 %** de las veces hacia el centro del remolino y las demás, al azar. Si se
  mueve a mano, además deja de avanzar 0,5 s por golpe (se suman).
- **Círculo de runas** (tierra, activa 5; antes, Parásito): al caer (0,4 s), nueve piedras cierran el círculo durante **2 s**
  (`RUNE_CIRCLE_SECONDS`, `DuelGame.updateRunes`). El enemigo que queda **dentro** (con su centro en el círculo) recibe **todo el
  daño de golpe** (1,5 golpes) y no puede salir: **rebota** por dentro. El que choca **desde fuera** rebota en dirección contraria
  y recibe **la mitad** (`RUNE_OUTSIDE_DAMAGE`), una sola vez. También frena a quien se mueve a mano. Quien lo lanza lo cruza sin más.
- **Encanto carmesí** (sangre, activa 3): además del robo de vida, el enemigo al que golpea queda **hechizado 1 s** (`CharmSkill.seconds`): su vuelo gira hacia quien lo lanzó, a su misma velocidad. Al acabarse, sale volando en una dirección al azar dentro de los 180° que se alejan de quien lo atraía (`DuelGame.releaseCharm`). Se rompe al chocar con él (rebotan, como siempre) o si este cae; otro acierto lo renueva.
- **Vendaval** (aire, activa 3, `GaleSkill`): al lanzarlo nace un **remolino quieto donde está el pájaro**, de 0,6 veces una partícula, que **crece 2 s** (`chargeSeconds`) hasta **1,3 veces** (`maxSize`, por sus mejoras de tamaño); mientras crece no golpea. Al acabar sale hacia donde esté **en ese momento** el enemigo más cercano a su dueño, apuntando como un disparo normal (si falla la tirada de confianza sale desviado lo justo para pasar de largo), pero **siempre puede golpear**: mientras crece y mientras vuela **atrae** hacia su centro al enemigo que esté a menos de 1,4 veces su radio más el del enemigo (`pullRadiusFactor`), a 150 unidades/s en el centro y cada vez menos hasta 0 en el borde (`pullSpeed`), así que un tiro que iba a rozarlo puede acabar acertando. Si su dueño cae mientras crece, desaparece. Su velocidad es la de un proyectil de aire (con la velocidad de proyectil ganada) y **no hay retroceso**. La recarga (2 s) corre desde que nace (`DuelGame.chargeWhirl`, `DuelGame.whirlPull`).
- **Pesadilla** (oscuridad, activa 3): golpea con una zona **1,1 veces** la de un proyectil normal (`NIGHTMARE_HIT_SIZE_FACTOR`; se dibuja 1,5 veces). Al golpear no desaparece: **vuelve** en línea recta hacia donde estaba quien la lanzó **en el momento del impacto** (la dirección se fija: no lo sigue), a la misma velocidad, y **sigue recta hasta salir de la pantalla**, donde se deshace; por el camino no golpea. Si su dueño la toca, la **atrapa** y su **siguiente ataque lanzado** (de cualquier habilidad) es **crítico**; se gasta al lanzarlo, **acierte o falle**. Lo llevan los disparos, rayos, áreas y conos que salgan de ese ataque; si golpean, hacen daño × (1 + confianza que le falta al enemigo), así que con el enemigo al 20 % de confianza hacen un 80 % más (`DuelFlyer.nightmareCrit`, `DuelShot.critical`, `DuelGame.returnNightmare`). Las especiales con lógica propia (llamas, virotes, meteoros, copias, cadena…) lo gastan sin crítico. Se multiplica con el crítico de luz. Mientras tiene el crítico guardado, el pájaro lleva detrás un halo magenta que late, con tres motas girando.
- **Lanza de luz** (luz, activa 3): al lanzarla, el pájaro se queda **quieto 0,5 s** (`LightBeamSkill.aimSeconds`) mientras un **láser fino** apunta al enemigo y lo persigue (con el desvío del tiro si falló); la dirección se fija al salir el rayo. No hace daño, pero es cuando absorbe: cada ataque enemigo que lo toca tira una vez el extra de luz y, si sale, desaparece y carga el rayo (+50 % de su daño, ×1,5). Luego sale un **rayo arcoíris** desde donde esté el pájaro: deja una estela de 5 pájaros (`LIGHT_BEAM_TRAIL_BIRDS`) que se diluye hacia atrás y **golpea con toda ella**, una vez a cada enemigo que la toque (sin tirar la puntería; los rebotes la renuevan) y se apaga al salir de la pantalla (`LIGHT_BEAM_FADE_SECONDS` 0,35 s). El rayo también absorbe con toda su estela, igual que el láser (una tirada por ataque), y lo absorbido carga sus golpes siguientes.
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

**Aprender una mejora** (`SkillUpgrades.learnable`). Se aprenden **una a una**, cada mascota las suyas, con una pluma, como arriba.
**El jugador elige cuál**, pero en orden: el centro, o una que salga de otra ya aprendida. Para decidir, todas las estrellas del
árbol se leen siempre. Las aprendidas se guardan en `PetProgressionEntity.learnedUpgrades` y **todas funcionan en combate** (en la campaña Beta,
se compran en cada combate).
- **Una sola rama:** en las activas 1, 2 y 3, **una sola de cada rango** (`SkillUpgrades.canAssign`): aprender una **bloquea para
  siempre** las demás de su rango. Solo una **nacida de cría** puede tener varias ramas: las que heredó de sus padres.
- **Modo de pruebas:** se ponen y se quitan gratis, sin aprenderlas y en cualquier orden, y se guardan aparte (`testUpgrades`,
  `testLearnedUpgrades`), sin tocar las de la normal; las plumas siguen enseñando con su tiempo, para probarlo.
- **Partidas de antes** (con puntos; `LearnedUpgradesMigration`): al cargar se quedan las que tenían punto y, después, las demás
  aprendidas que quepan en la misma rama. Las que ya no caben **devuelven su pluma**.

**Entrenamiento: aprender una mejora** (`TrainingRules`, `PetEntity.training`). Lo que enseña una
pluma no se aprende al momento: la mascota lo **entrena** durante un tiempo que crece con el
**rango** de la mejora (su profundidad en el árbol). 

| Rango | 0 (centro) | 1 | 2 | 3 |
|---|---|---|---|---|
| Tiempo | 5 min | 30 min | 2 h | 6 h |

- Empieza al gastar la pluma (botón **Aprender** del árbol, al que también lleva la bolsa). Los tiempos son los
  mismos en los dos modos, y en los dos se puede **terminar ya con diamantes** (en el de pruebas se
  empieza con 1000).
- **Una a la vez** por mascota: mientras entrena una, no puede gastar otra pluma (la bolsa la muestra con el reloj de arena).
  Otras mascotas sí pueden entrenar a la vez.
- **Mientras entrena no combate** (`GameRules.canFight`): sale apagada en la elección del equipo
  ("Está entrenando una mejora"). Tampoco **juega al señuelo** (su botón sale apagado, con un reloj de
  arena), ni lo pide ni desea pelear; sí se la puede **cuidar**. Entrenar la entretiene: su **ánimo
  sube +10 por hora** en vez de bajar, y con él su confianza (sección 4; reglas-de-cuidado.md).
- Al acabar el tiempo (también con la app cerrada) la mejora queda **aprendida**, ya funciona, y sale un
  aviso.
- **Terminar ya** con diamantes, según lo que falte ([diamantes-y-pagos.md](diamantes-y-pagos.md), sección 5;
  1 por minuto: 5 min = 5, 30 min = 30, 2 h = 120): desde la estrella que se entrena, desde la tarjeta "Entrenando …" del
  libro (botón **Ya**) o desde el reloj de arena de la pestaña Info del cajón del bioma (todo gasto de
  diamantes se confirma antes en una ventana).
- Se ve: en el árbol, la estrella late con un aura de chispas y un arco dorado que se va llenando,
  con lo que falta debajo; al aprenderla, un destello. En el libro, una tarjeta bajo los huecos; en el
  bioma, chispas alrededor de la mascota y "Entrenando · …" en la pestaña Info de su panel.
- No se puede cancelar (la pluma ya se gastó).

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
  primario o de uno secundario, al azar; una paloma, luz o agua). Lo que un secundario no le da por el tope de su rareza
  lo lleva de su primario, para no salir más débil. En el entrenamiento no se
  aprenden.
- Se sortea cuántos **niveles por encima** sale (`DuelSetup.rollRivalSteps`): **igualado**
  (62 %), **uno por encima** (30 %) o, más raro, **dos por encima** (8 %).
- **Automática**: la columna automática **más alta** de tu equipo, subida esos niveles por las
  columnas automáticas (activas 1 → 2 → 4).
- **Pasiva**: la del nivel de pasiva más alto que lleve tu equipo (P1 o P2), de su fila; si nadie de tu equipo lleva pasiva, ninguna.
- **Manual**: si alguna de tu equipo lleva una, de la columna manual más alta del equipo.
- **Mejoras** de su automática: tantas como las que lleve la automática más mejorada
  de tu equipo, **más una por cada nivel por encima**, y con un **25 %** una más
  (`RIVAL_EXTRA_UPGRADE_CHANCE`). Se eligen al azar, cada una una vez y respetando las ramas del
  árbol (`SkillUpgrades.randomPath`).

## 2. Elementos de cada especie

| Especie | Elemento primario | Elementos secundarios | Alcance (px) |
|---|---|---|---|
| Cernícalo | Fuego | Aire | 350 |
| Arrendajo | Electricidad | Agua, Tierra | 340 |
| Martín pescador | Agua | Aire, Electricidad | 300 |
| Cuervo | Sangre | Oscuridad | 380 |
| Mochuelo | Oscuridad | Tierra | 300 |
| Urraca | Tierra | Sangre | 370 |
| Abubilla | Tierra | Fuego, Luz | 310 |
| Abejaruco | Aire | Electricidad, Fuego | 310 |
| Lavandera | Luz | Aire | 300 |
| Golondrina | Electricidad | Aire | 310 |
| Paloma blanca | Luz | Agua | 330 |
| Milano real | Sangre | Aire, Oscuridad | 375 |
| Alcaudón | Sangre | Tierra | 305 |
| Gorrión | Tierra | Aire | 300 |
| Pájaro carpintero | Electricidad | Tierra, Oscuridad | 330 |
| Mito | Luz | Aire | 300 |
| Curruca cabecinegra | Oscuridad | Aire | 300 |
| Petirrojo | Fuego | Tierra | 300 |
| Estrilda común | Fuego | Luz, Sangre | 300 |
| Vencejo | Electricidad | Aire | 310 |
| Jilguero | Fuego | Luz | 300 |
| Mosquitero | Aire | Luz | 300 |
| Mirlo | Oscuridad | Tierra | 320 |
| Flamenco | Agua | Luz, Fuego | 375 |
| Zarapito real | Agua | Fuego | 345 |
| Focha común | Agua | Oscuridad | 345 |
| Gaviota reidora | Agua | Aire | 350 |
| Chotacabras | Oscuridad | Aire, Sangre | 320 |
| Cárabo común | Oscuridad | Sangre, Aire | 350 |
| Garza bueyera | Luz | Agua, Tierra | 365 |
| Colirrojo tizón | Fuego | Oscuridad | 300 |
| Treparriscos | Fuego | Tierra, Aire | 300 |
| Alondra común | Aire | Luz | 305 |
| Halcón peregrino | Aire | Sangre, Electricidad | 355 |
| Oropéndola | Electricidad | Luz, Agua | 315 |
| Perdiz roja | Tierra | Fuego | 335 |
| Avutarda | Tierra | Luz, Aire | 375 |
| Cigüeña blanca | Luz | Aire, Agua | 375 |
| Camachuelo | Sangre | Luz | 300 |
| Quebrantahuesos | Sangre | Fuego, Tierra | 375 |
| Carbonero | Fuego | Electricidad | 300 |
| Herrerillo | Electricidad | Agua | 300 |
| Herrerillo capuchino | Tierra | Electricidad | 300 |
| Avión común | Aire | Agua | 300 |
| Curruca capirotada | Oscuridad | Luz | 300 |
| Trepador azul | Tierra | Aire, Fuego | 300 |

El **alcance** depende del tamaño del pájaro real (`PetCombatBalance.range`): el cuervo es el
que más llega (380) y los pequeños se quedan en 300; el milano real, el flamenco, la avutarda, la cigüeña y el quebrantahuesos, aunque son
mayores, se quedan por debajo del cuervo (375). Los pájaros pequeños (mito, las dos currucas, avión, petirrojo,
estrilda, jilguero, mosquitero, lavandera, golondrina, colirrojo, treparriscos, alondra, camachuelo, carbonero
y los dos herrerillos) además se dibujan a 0,8 del tamaño de los
demás (`spriteScale`; el polluelo, a 0,6), y las grandes, algo mayores (halcón 1,12, quebrantahuesos 1,2, avutarda y
cigüeña 1,25); solo cambia el dibujo, no la zona de golpe.

Todo elemento es el **primario** de al menos una especie (lo necesitan los jefes de la campaña). El
polluelo no combate: al crecer toma los elementos de su especie adulta. En partidas antiguas, al
cargar, las adultas toman los elementos actuales de su especie.

## 3. Stats de combate

Cada mascota tiene tres **stats de combate**. No se guardan: se calculan en cada momento.
Tienen un **total** (el máximo; no depende del nivel: el nivel sube la **vida**, 100 + 10 por nivel) y un valor **actual**, que es el total menos lo
que restan **sus necesidades** según lo que les falte (todas al 100% = rinde el total). En el
duelo se suman la resistencia, la velocidad de vuelo ganada, la confianza extra de la luz y la probabilidad de romper, que
solo existen durante el combate (ver [habilidades.md](habilidades.md)).

| Stat de combate | Total | Necesidades que lo suben o bajan | Por cada punto que le falta a una de ellas |
|---|---|---|---|
| **Daño** (por golpe) | **5** en todos los niveles (`PetCombatBalance.BASE_DAMAGE`; lo suben las mejoras de cada habilidad) | Hambre (×2), aseo (×1) | Hambre: **−0,67 %** del daño total; aseo: **−0,33 %** |
| **Velocidad** (ataques/s) | **1 / 0,7 s ≈ 1,43** (no depende del nivel) | Energía, clima | Energía: **−0,5 %** (−0,0071 ataques/s). Clima: **−0,33 %** (−0,0048 ataques/s). Sin corte: con energía a 0, la **mitad** |
| **Confianza** (% de acierto) | **100** | Ánimo (×2), aseo (×1) (la social no cuenta) | Ánimo: **−0,67 puntos** de acierto; aseo: **−0,33** |

**Cómo se calcula (daño y confianza):** actual = total × la media ponderada de sus necesidades
(daño: (2 × hambre + aseo) / 300; confianza: (2 × ánimo + aseo) / 300;
`PetCombatBalance.MAIN_NEED_WEIGHT`, `HYGIENE_WEIGHT`). El efecto es **lineal**.

**Cómo se calcula (velocidad):** actual = total × (1 − 0,5 × lo que falta de energía −
⅓ × lo que falta de clima), con lo que falta como fracción (0 = llena, 1 = a cero) y sin
bajar de 0. Cada punto que falta de energía quita **0,5 %**; de clima, **0,33 %**. Con
energía a 0 (y el clima lleno) ataca a la **mitad**; no hay corte.
- Hambre a 70 (faltan 30) y lo demás lleno → daño al **80 %**. Con nivel 5 (total 6):
  6 × 240 / 300 = **4,8**.
- Aseo a 50 y lo demás lleno → daño y confianza al **83 %**.
- Energía a 50 → velocidad al **75 %**.
- El hambre a 0 → pierde **dos tercios** del daño; el ánimo a 0, dos tercios de la confianza; el
  aseo a 0, un tercio de cada uno; la energía a 0, **la mitad** de la velocidad.
- La **socialización no influye en el combate** (sigue contando para la satisfacción global,
  es decir, para la cría y para la vida con la que empieza el duelo).

- La confianza **es** la probabilidad de acertar: con 70, acierta 7 de cada 10 proyectiles (sección 0).

En el juego, el panel de la mascota tiene una pestaña **Combate** con daño, velocidad de ataque
y confianza como "actual / total". Su botón **i** explica cómo se calcula cada stat.

### Habilidades por elemento (básica y pasiva 1)

Toda mascota nace conociendo **solo su ataque básico** (activa de nivel 1) de su elemento
primario. Su **pasiva al chocar** (pasiva de nivel 1: Brasas, Viento a favor, Descarga, Enfriar,
Piel de piedra, Espinas, Penumbra o Fulgor; al chocar con el rival le da un golpe con el efecto de
abajo; ver sección 0, "Choques") **no viene de base**: se aprende en los jefes de nivel 1 de la
campaña (sección 1):

| Elemento | Habilidad | Efecto |
|---|---|---|
| Fuego | Bola de fuego | Quema: el daño de un golpe en 12 ticks de 0,25 s (3 s), +1 tick por cada acierto de fuego anterior; si ya ardía, la quemadura estalla: le quita de golpe lo que le quedaba más toda la nueva (y suma 2 ticks en vez de 1). |
| Agua | Disparo de agua | Golpe normal y enfriado: −30 % de vuelo y de ataque que se va pasando en 12 ticks de 0,25 s (3 s), +1 tick por cada acierto de agua anterior; se acumula: un enfriado nuevo suma su freno al que quedaba (hasta −50 %) y sus ticks a los que quedaban. |
| Aire | Ráfaga | Golpe normal (en el duelo no empuja: al disparar, el que dispara sale despedido hacia atrás); cada golpe de aire da velocidad de vuelo y de proyectil a quien lo da (ver [habilidades.md](habilidades.md)). |
| Electricidad | Rayo | Paraliza 0,2 s y cada golpe da velocidad de ataque a quien lo da (ver [habilidades.md](habilidades.md)). |
| Tierra | Enraizar | Golpe normal; cada golpe de tierra da resistencia a quien lo da (ver [habilidades.md](habilidades.md)). |
| Sangre | Sangría | **Robo de vida** sin daño al momento: el daño del golpe en 12 ticks de 0,25 s (3 s), +1 tick por cada acierto de sangre anterior; quien golpea se cura el 10 % de cada tick, +5 % con cada acierto de sangre siguiente (hasta el 100 %); se acumula como la quemadura. Es el elemento primario del cuervo y secundario de la urraca. |
| Oscuridad | Sombra | Golpe normal, le deja la **marca de oscuridad** 5 s, le quita **5 puntos de confianza** mientras dure la marca (se acumula; al acabarse la recupera entera) y lo **silencia 0,5 s**. Golpear con oscuridad a un enemigo **ya marcado** suelta un **pájaro oscuro**, que rebota hasta golpear (1 golpe) y volver a marcar (ver [habilidades.md](habilidades.md)). Además, sus activas (proyectiles, cono y área) salen **+0,5 % más grandes por cada 1 % de confianza que le falta al enemigo** (× 1,4 con la confianza al mínimo, 20 %; `DuelGame.darkGrowth`). |
| Luz | Resplandor | Golpe normal; cada acierto sube la confianza, y lo que pasa de 100 es crítico y probabilidad de absorber ataques enemigos (el proyectil suma el 50 % de su daño y crece un 50 %) (ver [habilidades.md](habilidades.md)). |


### Habilidades equipables
Cada mascota tiene **3 huecos** para las habilidades de combate de la cuadrícula (8 elementos ×
8 columnas en dos tablas, pasivas P1 y P2 y activas 1 a 6, todas llenas; catálogo y diseño en
[habilidades.md](habilidades.md)), que se equipan desde el libro de habilidades (doble toque o el
botón **Equipar** del detalle, bajo su nombre, que la pone en el mismo hueco que el doble toque; al lado,
**Mejorar** abre su árbol). En el libro, la cuadrícula no lleva cabeceras: las **pasivas** se
distinguen por su fondo **morado**. Arriba, los tres huecos en una fila (**Pasiva**, **Habilidad 1**
y **Habilidad 2**, con el icono de la equipada o, vacíos, en **gris**) y una "i" pequeña que explica
cómo funcionan (la habilidad 1 es la automática y la 2 la manual del duelo). En la partida normal, las
casillas se ven según su estado para la elegida (tabla de abajo). Entre los números de cada
habilidad que lanza un proyectil sale su **velocidad** (800 unidades/s los disparos de las activas 1, 2 y 3, y 600 los virotes y orbes de los especiales, por la de la habilidad
y sus mejoras; `projectileSpeed`).

Estados de una casilla (`SkillStatus`, `PetSkillsCatalog.statusFor`):

| Estado | Cuándo | Cómo se ve |
|---|---|---|
| `undiscovered` | No la conoce ninguna mascota (`GameRules.knownByAnyPet`); esta podrá aprenderla | «?» sobre el color de su casilla |
| `undiscoveredDisabled` | No la conoce ninguna y esta nunca podrá usarla | «?» apagado, en gris |
| `locked` | La conoce otra; esta aún no, pero puede aprenderla | Su dibujo, algo oscurecido y con **candado** |
| `disabled` | Descubierta, pero esta nunca podrá usarla (otro elemento, o por encima del tope) | En **gris**, apagada; el detalle dice por qué |
| `unlocked` | La conoce esta mascota | A todo color; se puede equipar |

En el **modo de pruebas** todas están descubiertas y aprendidas: se ven a color las que podría usar y en gris las que no, pero
**todas** se pueden tocar y equipar.

Los huecos:
- **Hueco 1, pasivo:** solo pasivas (una al chocar, P1, o un aura, P2). En el duelo no se lanza:
  actúa sola. Vacío, no lleva ninguna pasiva.
- **Hueco 2, automático:** en el duelo se lanza sola. Vacío, se lanza la básica de su elemento.
- **Hueco 3, manual:** en el duelo se lanza tocando la pantalla (sección 0). Vacío, no hay nada
  que lanzar. En la **partida normal** está **bloqueado** (con un candado, sin poder equipar nada en
  él) hasta que alguna mascota aprende su **primer cono** (activa 4) en la campaña
  (`GameRules.isManualSlotUnlocked`); en el modo de pruebas está abierto desde el principio.
- Las pasivas **solo** van en el hueco pasivo y las activas **solo** en los otros dos, pero
  **cualquier activa puede ir en cualquiera de ellos** (no la misma en los dos), **de cualquier
  nivel**: pueden ir dos del mismo nivel (p. ej. dos de nivel 4; `PetSkillsCatalog.fitsInSlot`).
  Lanzar la manual a mano deja la automática en enfriamiento completo (sección 0). Los **rivales y
  jefes** llevan siempre **una activa de las 1, 2 y 3** (recarga rápida, la automática) y **otra de
  las 4, 5 y 6** (recarga larga, la manual; `SkillRange.isManual`).
- En el detalle (icono y nombre en una fila con el botón del **árbol de mejoras** a la derecha; sus números clave dos por fila; su descripción, con un
  espacio entre párrafos; el **efecto de su elemento**, común a las de ese elemento, en una caja
  azul aparte; y las **Mejoras aprendidas** en otra tarjeta, en lista) hay, si no está equipada,
  "Equipar:" con un botón para cada hueco donde cabe.
- **Un toque en un hueco** lo **selecciona** (aro blanco; de entrada, el de la habilidad 1) y enseña
  su habilidad; **doble toque** en un hueco lo **vacía**. **Doble toque en una habilidad** de la
  cuadrícula (o **Equipar**): la pasiva va al hueco pasivo y la activa, **siempre al hueco de activas
  seleccionado** (sustituye a la que hubiera; si ya estaba en el otro, se **intercambian**). El doble
  toque la **quita** si ya está en ese hueco. En la casilla sale su hueco: P, 1 o 2. Se guardan en
  `passiveSkillId`, `autoSkillId` y `manualSkillId`; las partidas anteriores pasan cada una al hueco
  de su columna (las auras que estuvieran en el automático o el manual, al pasivo).
- Los **rivales** y los jefes siguen la idea de las columnas: una pasiva, una automática de las
  activas 1, 2 y 3 y una manual de las 4, 5 y 6.
- **Cuáles se pueden equipar** depende del modo de la partida (sección 1): en el de pruebas,
  todas; en la normal, solo las que conoce (las demás se ven oscurecidas).
- **Provisional:** a algunas áreas (activa 5: Tinieblas y Hemorragia) les falta su lógica propia: hacen un golpe en área
  con el efecto básico de su elemento (ver habilidades.md).

## 4. Cuidados y combate (compartido con reglas-de-cuidado.md)

**Cómo afectan los cuidados al combate:**
- Cada stat rinde su total por la media ponderada de sus necesidades (tabla de
  la sección 3): **daño** ← hambre (×2) y aseo; **velocidad** ← energía y clima; **confianza** ←
  ánimo (×2) y aseo. Son las 4 necesidades del cuidado: hambre, energía, ánimo y aseo.
- **Cada punto que falta** de hambre quita **0,67 %** del daño (30 puntos = −20 %) y cada uno de
  ánimo, **0,67 puntos** de confianza; cada punto de aseo, **0,33** de cada uno. En la velocidad,
  cada punto de **energía** quita **0,5 %** y cada uno de clima **0,33 %**.
- **Sin energía no se agota**: sigue atacando, a la mitad de velocidad (si el clima está lleno).
- La **socialización no influye en el combate**: estar sola no baja la confianza (solo cuenta
  para la satisfacción global, y con ella para la vida con la que empieza el duelo).
- El **clima** vale siempre 100 (pendiente de reglas).
- En el **modo de pruebas** las necesidades están **siempre al máximo**, también en el modo
  cuidado (`GameRules.withTestNeeds`): sus stats de combate están siempre a tope.

- El **pico y las garras** ya no existen: el duelo solo tiene el **frenesí**, que multiplica el
  daño a partir de los 10 s (sección 0).
- **Barras de energía** (del cofre de la rutina diaria; reglas-de-cuidado.md, sección 1): usar una
  llena la energía de la mascota al momento, así que puede volver a luchar sin dormir.
- **Rutina diaria:** "gana un duelo con una mascota bien cuidada" es una de las tareas que pueden
  salir (cuenta la ganadora, bien cuidada al entrar).
- **Energía para luchar:** con menos de **10** (`PetNeedsBalance.MIN_FIGHT_ENERGY`, lo que gasta un
  duelo) **no puede luchar**, igual que dormida: sale apagada en la elección de equipo ("Sin
  energía: necesita dormir o una barra de energía"; `GameRules.canFight`). Con poca energía sí lucha, pero más lenta (con 10,
  a un 55 % de velocidad).
- **Sin energía** (despierta y con menos de 10; `GameRules.isExhausted`): un aviso lo dice, sin ventana. La **barra de energía**,
  que se la llena de golpe, se ofrece en dos sitios: al **intentar que combata** (al tocarla en la elección de equipo, o al
  querer combatir si ninguna puede por falta de energía; `EnergyBarDialog`) y al **tocar su Energía** en la pestaña Necesidades,
  aunque no esté a cero (`EnergyBarOffer`). Si no quedan, deja comprar una y dársela en el mismo toque (5 diamantes).
- **Entrenando una mejora** (aprendiéndola con una pluma, sección 1) tampoco puede luchar; mientras, su **ánimo sube +10/h** (entrenar
  la entretiene), así que vuelve con más confianza.

- **Bien cuidada** (`PetCare`): una mascota con sus 4 necesidades (hambre, energía, ánimo y aseo;
  no social ni clima) **todas por encima de 70**. En la elección de equipo, una nota dice si el equipo se
  lleva el +50 % (de cada mascota se ven su especie, su nivel y sus **elementos**). Si todo el equipo que entra al duelo lo está, el duelo da un **50 % más de oro** (10 → 15,
  5 → 8, redondeando hacia arriba; `PetCare.duelGold`). Solo en la partida normal.
- **Experiencia según el cuidado:** la del duelo se multiplica por **1,5 × el nivel de cuidado**
  de la ganadora (la media de esas necesidades, de 0 a 1; `PetCare.xpFor`, redondeando): con todo
  lleno, × 1,5; a la mitad, × 0,75; sin cuidar, nada.

**Cómo afecta el combate a los cuidados** (`CareRules.afterDuel`, solo en la partida normal):
- Cada mascota que ha luchado un **duelo** (campaña y entrenamientos incluidos) gasta **10 de
  energía** y **10 de aseo** (`PetNeedsBalance.DUEL_ENERGY_COST`, `DUEL_HYGIENE_COST`), se gane o se
  pierda. Valores provisionales.
- Si tenía el deseo **¡Quiero pelear!**, se cumple aunque pierda (+5 de ánimo, +2 de vínculo, +3
  de oro).
- La ganadora gana **+1 de vínculo** (el vínculo no afecta a los stats de combate).
- El frenesí solo dura el duelo.
- El **señuelo** no gasta energía.

Cómo sube y baja cada necesidad fuera del combate está en
[reglas-de-cuidado.md](reglas-de-cuidado.md).

**El señuelo (minijuego)** (`DecoyRules`, `DecoyRewards`, `DecoyScreen`; compartido con reglas-de-cuidado.md y
reglas-de-combate.md). Oleadas de señuelos por capas, con debilidades y resistencias por elemento, como **defensa de la torre**. Se abre con el botón del señuelo de la barra de acciones del bioma
(no con un polluelo ni dormida).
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

## 5. Recompensas y progresión

- Cada duelo da **oro** (10 si ganas, 5 si pierdes; en qué se gasta: ver la tienda en
  [reglas-de-cuidado.md](reglas-de-cuidado.md)), con un **50 % más** si todo el equipo entra bien
  cuidado (sección 4). En la partida normal, la **campaña** enseña la habilidad del jefe a una de
  las mascotas que lucharon y, la primera vez, da cartas de su especie (sección 1).
- **Experiencia:** si ganas, la mascota ganadora recibe **1 XP por cada golpe** que haya dado
  tu equipo entero en el duelo (`PetProgression.XP_PER_DUEL_HIT`; en la campaña Beta, 0,8), **multiplicada por lo bien
  cuidada que está** (× 1,5 × su nivel de cuidado: con todo lleno, × 1,5; sin cuidar, nada;
  `GameRules.awardDuelXp`, sección 4), también en el modo de pruebas (donde las necesidades están
  siempre llenas: × 1,5). Perdiendo, o saliendo antes de acabar, nadie gana experiencia.
- Subir del nivel n al n+1 cuesta **10 × (n + 1)** XP (10, 20, 30…). La XP vuelve a 0 al
  subir. Nivel máximo: **10**.
- **Cada nivel sube la vida máxima en 10** (100 en nivel 0, 200 en nivel 10; `DuelBalance.maxHealth`).
  El daño no sube con el nivel: lo suben las mejoras. Subir de nivel no da puntos de habilidad: las mejoras solo se aprenden con plumas.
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

- **Diamantes:** el combate no da diamantes; solo el cofre de la rutina diaria (2, y algo más en los
  premios de racha) y la tienda ([diamantes-y-pagos.md](diamantes-y-pagos.md)). Sirven, entre otras
  cosas, para terminar ya el entrenamiento de una mejora (aprenderla).

## 6. Interferencias conocidas (pendientes de equilibrar)

1. *(Compartida)* La energía solo baja combatiendo (−10 por duelo) o despierta en su horario de
   sueño (−1 cada 10 s). Dormida recupera 1 por minuto (30 min = 3 duelos). Cada especie duerme sola
   a sus horas, y dormida o con menos de 10 no pelea (ver reglas-de-cuidado.md, "Horario de sueño").
2. *(Compartida)* El clima siempre vale 100: un tercio de la velocidad no se puede perder.
