# Habilidades de combate

Última actualización: 2026-11-30.

Catálogo de las 36 habilidades de combate (30 más las 6 básicas de la columna 0) que se pueden equipar a una mascota, hasta 3 a la vez. **Estado:** se
pueden ver, consultar y equipar, y cada una tiene su partícula. Las **especiales** (columna 5)
y las de **oscuridad y luz** ya tienen su lógica en el **duelo**; la de las columnas 1 a 4 de
fuego, aire, agua y tierra **aún no está implementada**. Lo que hace hoy el código está en
[reglas-de-combate.md](reglas-de-combate.md) (sección "Habilidades equipables"); este documento
describe el diseño de cada una.

## La cuadrícula

Se abre con el botón de las **dos espadas** en el detalle de una mascota (modo cuidado, abajo a
la derecha; en el reloj, al final de la fila de acciones). Es una cuadrícula de **6 × 6**
(se desplaza si no cabe en alto):

- **Filas: elemento** — fuego, aire, agua, tierra, oscuridad y luz.
- **Columnas:** la 0, la **básica** de su elemento; del 1 al 4, el alcance; y la 5, las
  especiales.

| Columna | Nombre | Para qué está pensada |
|---|---|---|
| 0 | Básica | La de su elemento, con la que nace (Llamarada, Ráfaga, Marea, Roca, Sombra, Resplandor; lleva el icono del elemento). Con los huecos vacíos ataca con ella. |
| 1 | Corto alcance | Que no se aleje mucho del pájaro. |
| 2 | Largo alcance | Un largo recorrido por la pantalla. |
| 3 | Defensiva | Envolver al propio pájaro. |
| 4 | En área | Afectar a una zona, como un círculo donde se lanza. |
| 5 | Especial | Una habilidad única de cada elemento, con su propia forma de funcionar (aquí no hay conceptos comunes entre elementos). |

El botón **"i"** de la cuadrícula muestra esta explicación.

**Equipar (hasta 3):** cada mascota tiene **3 huecos**, que se ven encima de la cuadrícula.
- **Un toque** en una casilla muestra su descripción completa. **Doble toque**, o el botón
  **Equipar** del detalle, la equipa en el primer hueco libre. Las equipadas llevan aro dorado
  y el número de su hueco.
- **Solo se equipan habilidades del mismo elemento que la mascota**; las demás se ven
  oscurecidas (se puede leer su descripción, pero no equiparlas). La misma no se equipa dos
  veces. La básica (columna 0) también se puede equipar en un hueco.
- Con los **3 huecos llenos**, intentar equipar otra (doble toque o botón) pregunta: *"Ya están
  todas las habilidades equipadas. ¿Deseas resetearlas?"*. Si se acepta, se vacían todos los
  huecos y la elegida queda en el primero. Si no, no cambia nada.
- En combate ataca con sus equipadas **por turnos**: cada ataque usa la siguiente (1, 2, 3, 1…).
  Lo que dura (halos, virotes, prisma, lluvia de meteoros) funciona mientras esa habilidad esté
  equipada. El turno de un halo (Drenar, Aura sagrada) no dispara nada. Sin nada equipado,
  ataca con la básica.

## Catálogo

### Fuego

| # | Habilidad | Qué hará |
|---|---|---|
| 1 | **Bola de fuego** | Lanza una bola de fuego a un enemigo cercano. |
| 2 | **Láser de calor** | Rayo de calor concentrado que cruza un buen trozo de la pantalla hasta el enemigo. |
| 3 | **Antorcha** | El pájaro se envuelve en llamas y quema a los enemigos que pasan cerca de él. |
| 4 | **Torre de fuego** | Columna de fuego en una zona: daña a todos los enemigos que haya en ese círculo. |

### Aire

| # | Habilidad | Qué hará |
|---|---|---|
| 1 | **Electricidad estática** | Descarga eléctrica de corto alcance contra el enemigo más cercano. |
| 2 | **Megalochispa** | Proyectil de rayo que recorre un largo trecho hasta el enemigo. |
| 3 | **Céfiro** | Viento a su alrededor: aumenta la velocidad de ataque del pájaro y de los que tiene cerca, y empuja hacia atrás a los enemigos cercanos. |
| 4 | **Tornado** | Genera un tornado en una zona que arrastra a los enemigos que pasan por ella. |

### Agua

| # | Habilidad | Qué hará |
|---|---|---|
| 1 | **Disparo de agua** | Chorro de agua contra un enemigo cercano. |
| 2 | **Aguja de hielo** | Aguja de hielo afilada que llega muy lejos. |
| 3 | **Curación** | Agua sanadora alrededor del pájaro: mejora todas sus necesidades y ralentiza a los enemigos cercanos. |
| 4 | **Glaciación** | Congela una zona: los enemigos que haya en ese círculo quedan paralizados. |

### Tierra

| # | Habilidad | Qué hará |
|---|---|---|
| 1 | **Roca** | Proyectil de piedra a corto alcance. |
| 2 | **Enraizar** | Raíces lanzadas a lo lejos que atrapan al enemigo y lo dejan sujeto un momento. |
| 3 | **Petrificación** | Convierte en piedra a los enemigos cercanos al pájaro: quedan paralizados por completo. |
| 4 | **Bicho** | Bichos que explotan al llegar a la zona objetivo y dañan a los enemigos de alrededor. |

### Oscuridad

Sus ataques van bajando la **confianza** (la probabilidad de acertar) del enemigo, para siempre
y acumulándose. La lleva el **cuervo**.

| # | Habilidad | Qué hace |
|---|---|---|
| 1 | **Orbe oscuro** | Orbe de corto alcance que le quita un poco de confianza. |
| 2 | **Pesadilla** | Lo mismo, a largo alcance: lanza un murciélago. |
| 3 | **Drenar** | Halo de oscuridad que, al tocar al enemigo, le roba confianza; si la del pájaro ya está al 100 %, lo robado se convierte en daño extra para siempre. |
| 4 | **Tinieblas** | Envuelve en tinieblas la zona del enemigo: mientras está dentro pierde confianza. |
| 5 | **Clonación oscura** | Copia negra del pájaro que rebota por los bordes (15 s como máximo, una a la vez); solo desaparece al golpear y roba confianza como Drenar. |

### Luz

Diseñada en espejo de oscuridad: sus ataques van bajando la **velocidad de ataque** del
enemigo, para siempre y acumulándose. La lleva la **paloma blanca**.

| # | Habilidad | Qué hace |
|---|---|---|
| 1 | **Destello** | Estrella de corto alcance que deslumbra: le quita un poco de velocidad de ataque. |
| 2 | **Lanza de luz** | Lo mismo, a largo alcance. |
| 3 | **Aura sagrada** | Halo de luz que, al tocar al enemigo, le roba velocidad de ataque; si la del pájaro ya está al máximo, lo robado le cura. |
| 4 | **Juicio** | Sello de luz en la zona del enemigo: mientras está dentro pierde velocidad de ataque. |
| 5 | **Prisma** | Escudo que devuelve al enemigo hasta 3 de sus disparos (15 s como máximo, uno a la vez). |

### Especiales (columna 5)

Cada elemento tiene la suya, con una lógica distinta (las de oscuridad y luz, Clonación oscura
y Prisma, están arriba). **Ya implementadas en el duelo**; las reglas exactas y sus números
están en [reglas-de-combate.md](reglas-de-combate.md) (sección 0).

| Elemento | Habilidad | Qué hace |
|---|---|---|
| Fuego | **Purgatorio** | Crea unas llamas que rebotan contra los bordes de la pantalla al 50 % de la velocidad del pájaro y duran 15 s; queman al enemigo que tocan. Solo puede tener un purgatorio a la vez. |
| Aire | **Relámpago en cadena** | Lanza un proyectil que no desaparece en el borde de la pantalla: rebota hasta 3 veces. En cada rebote deja un nodo y un relámpago entre ese nodo y el anterior. Lo que toque (proyectil o relámpago) hace daño y paraliza al enemigo muy brevemente. |
| Agua | **Toque helado** | Dos virotes de hielo giran alrededor del pájaro. Al tocar al enemigo le hacen daño y lo congelan por completo; cada toque acumulado alarga la congelación. |
| Tierra | **Lluvia de meteoros** | Mientras está activa, caen meteoritos en puntos al azar de la pantalla al triple de la velocidad de ataque del pájaro. |

## Implementación

- **Datos:** `PetSkillsCatalog.combatGrid` (las 30, con su elemento y su `SkillRange`; las que
  tienen lógica propia en el duelo llevan además su `SpecialSkillEntity`, con sus tiempos y
  ritmos) y
  `PetProgressionEntity.equippedSkillIds` (las equipadas, en orden de hueco, guardadas en la
  partida; hasta `PetSkillsCatalog.MAX_EQUIPPED` = 3). Las partidas antiguas tenían una sola, en
  `equippedSkillId`: al cargar pasa al primer hueco.
- **Regla de equipar:** `PetSkillsCatalog.canEquip` / `GameRules.equipSkill` / `GameRules.resetSkills`;
  con qué ataca, `PetSkillsCatalog.attacksFor`.
- **Assets:** `skill_<id>.png` (partícula: fila 0 proyectil, fila 1 impacto) y
  `skill_icon_<id>.png` (icono de la cuadrícula), generados con
  `python3 tools/skill_sprites/generate_skills.py`, que también dibuja `ui_skills.png` (las espadas)
  y las hojas básicas de cada elemento, `skill_<elemento>.png` (con una fila 2 más: la capa de
  estado que se pinta sobre el enemigo quemado, ralentizado, etc.). Solo necesita Pillow (y numpy
  para la bola de fuego).
- **Formato de las hojas:** **6 frames de 64 px por fila** (`SkillSheet.COLUMNS` en defensa y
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
  | Antorcha | Aro de fuego con lenguas que giran | El suelo prende: tres llamas brotan a destiempo y se apagan en ascuas |
  | Torre de fuego | Roca de magma con grietas incandescentes | Círculo de magma del que sube una columna de fuego |
  | Disparo de agua | Chorro ondulado con cabeza abultada | Corona de salpicadura, gotas en parábola y onda en el charco |
  | Aguja de hielo | Cristal facetado con un destello que lo recorre | Estalla en esquirlas angulosas que salen girando |
  | Curación | Burbuja con una cruz y burbujitas en órbita | Aro en el suelo; burbujas y cruces que suben flotando |
  | Glaciación | Copo de nieve girando | Brotan cristales de hielo en abanico |
  | Electricidad estática | Bola amarilla con arcos cortos que cambian en cada frame | Fogonazo con descargas ramificadas |
  | Megalochispa | Rayo azul largo y ramificado | Cae un rayo del cielo y deja una onda en el suelo |
  | Céfiro | Corrientes de viento en rizo con hojas | Remolino que se abre en espiral y lanza hojas |
  | Tornado | Embudo con bandas que bajan y piedras en órbita | Remolino de polvo que despide piedras |
  | Roca | Pedrusco facetado dando vueltas | Se parte en trozos que caen con gravedad |
  | Enraizar | Raíz que serpentea con espinas y hojas | Brotan raíces que se cierran en una jaula |
  | Petrificación | Orbe de granito con esquirlas en órbita | Dos losas se cierran sobre el punto y se agrietan |
  | Bicho | Enjambre de tres bichos esquemáticos (como el icono `bug_report` de Material: silueta de un color con cabeza, antenas, tres patas por lado y franjas) | De un agujero salen cuatro bichos corriendo y revientan uno tras otro en estallidos tóxicos |
  | Purgatorio | Hoguera errante de llamas carmesí sobre un núcleo oscuro | Corro de llamas carmesí que brota y se apaga en humo morado |
  | Relámpago en cadena | Orbe de plasma violeta con tres nodos en órbita | El nodo se enciende con un anillo violeta (se ve en cada rebote) |
  | Toque helado | Virote de hielo con punta facetada y plumas de escarcha | Se forma un bloque de hielo hexagonal alrededor del punto |
  | Lluvia de meteoros | Roca con cráteres y larga cola de fuego | Fogonazo, cráter, onda expansiva y rocas despedidas |

  | Orbe oscuro | Esfera negra con remolino violeta y dos motas en órbita | Salpicadura de tinta oscura |
  | Pesadilla | Murciélago visto desde arriba batiendo las alas | Se deshace en humo y salen murcielaguitos |
  | Drenar | Halo de niebla oscura con tentáculos hacia dentro | Motas claras absorbidas hacia el centro |
  | Tinieblas | Charco de oscuridad arremolinado con ojos que parpadean | Niebla oscura que se extiende |
  | Clonación oscura | Silueta negra de pájaro con estela de sombra | Se rompe en plumas negras |
  | Destello | Estrella dorada de cuatro puntas que gira | Fogonazo en estrella |
  | Lanza de luz | Lanza dorada con punta de cristal | Pilar de luz que cae y anillo en el suelo |
  | Aura sagrada | Halo dorado con rombos que giran y rayos | Motas de luz que se juntan |
  | Juicio | Sello: doble círculo con estrella de seis puntas | Columna de luz y anillos |
  | Prisma | Escudo hexagonal de cristal con caras de colores | Esquirlas de colores |

  Hojas de elemento nuevas: `skill_darkness.png` (orbe de sombra; implosión; capa: jirones de
  sombra que suben) y `skill_light.png` (orbe radiante; fogonazo de rayos; capa: aureola y
  estrellitas que giran).

  En el duelo, las especiales usan la fila 0 de su hoja para lo que dejan en la arena (las
  llamas, los virotes, los meteoritos al caer, el orbe, el halo, la zona, el prisma), y los
  relámpagos entre nodos se dibujan con código (`DuelRenderer`), en el mismo violeta. La copia
  de Clonación oscura es la hoja del propio pájaro teñida de negro. Los halos, zonas y prisma
  dejan el centro libre (van alrededor del pájaro o sobre la zona); en defensa, donde aún no
  tienen su lógica, esa misma fila vuela como proyectil.

- **Hojas hechas con Forge** (`FORGE_SHEETS` en `generate_skills.py`, que no las toca): de
  momento solo la **bola de fuego**. Su proyectil son 3 frames generados con Forge/Flux
  (`tools/skill_sprites/forge/fire_fireball_<n>.png`: el primero con txt2img y los otros con
  img2img sobre él, para que solo cambien las llamas); entre cada par se intercala un fundido de
  los dos para llegar a 6 frames distintos (1, 1-2, 2, 2-3, 3, 3-1). La monta
  `python3 tools/skill_sprites/forge_sheet.py fire_fireball`, que recorta el fondo blanco, añade
  las chispas y dibuja el impacto con `particles.py`.
- **Duelo (combate 1 contra 1):** tu mascota ataca con sus equipadas por turnos (o con la básica
  de su elemento) y el rival con 3 distintas al azar de una misma fila (de cualquier elemento). Las especiales y las de
  oscuridad y luz hacen lo suyo (`DuelGame`, `DuelSpecials.kt`); con las demás, igual que en defensa,
  solo cambia la partícula y el efecto es el básico de su elemento (ver
  [reglas-de-combate.md](reglas-de-combate.md), sección 0).
- **Defensa:** todas, también las especiales, solo cambian la partícula y aplican el efecto
  básico de su elemento (el de oscuridad y luz es allí un golpe normal: los enemigos no tienen
  confianza ni atacan).
- **Pendiente:** el comportamiento de las habilidades de las columnas 1 a 4 descrito arriba
  (alcances, auras, áreas, parálisis, curación…) y el de las especiales en defensa (ver
  [reglas-pendientes.md](reglas-pendientes.md)).
