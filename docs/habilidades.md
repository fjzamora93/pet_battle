# Habilidades de combate

Última actualización: 2026-11-30.

Catálogo de las 16 habilidades de combate que se pueden equipar a una mascota. **Estado:** se
pueden ver, consultar y equipar, y cada una tiene su partícula; su **lógica propia aún no está
implementada**. Lo que hace hoy el código está en
[reglas-de-combate.md](reglas-de-combate.md) (sección "Habilidades equipables"); este documento
describe el diseño de cada una.

## La cuadrícula

Se abre con el botón de las **dos espadas** en el detalle de una mascota (modo cuidado, abajo a
la derecha; en el reloj, al final de la fila de acciones). Es una cuadrícula de **4 × 4**:

- **Filas: elemento** — fuego, aire, agua y tierra.
- **Columnas: alcance** — del 1 al 4.

| Alcance | Nombre | Para qué está pensada |
|---|---|---|
| 1 | Corto alcance | Que no se aleje mucho del pájaro. |
| 2 | Largo alcance | Un largo recorrido por la pantalla. |
| 3 | Defensiva | Envolver al propio pájaro. |
| 4 | En área | Afectar a una zona, como un círculo donde se lanza. |

El botón **"i"** de la cuadrícula muestra esta explicación. Al tocar una habilidad se ve su
descripción completa y, si es del elemento de la mascota, el botón **Equipar**: queda como su
habilidad principal (aro dorado en la cuadrícula). **Solo se equipan habilidades del mismo
elemento que la mascota**; las demás se ven oscurecidas (se puede leer su descripción, pero no
equiparlas).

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

## Implementación

- **Datos:** `PetSkillsCatalog.combatGrid` (las 16, con su elemento y su `SkillRange`) y
  `PetProgressionEntity.equippedSkillId` (la equipada, guardada en la partida).
- **Regla de equipar:** `PetSkillsCatalog.canEquip` / `GameRules.equipSkill`.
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
  | Bicho | Escarabajo que bate las alas, con dos bichitos detrás | Revienta en goterones tóxicos y una nube de gas morado |

- **Hojas hechas con Forge** (`FORGE_SHEETS` en `generate_skills.py`, que no las toca): de
  momento solo la **bola de fuego**. Su proyectil son 3 frames generados con Forge/Flux
  (`tools/skill_sprites/forge/fire_fireball_<n>.png`: el primero con txt2img y los otros con
  img2img sobre él, para que solo cambien las llamas); entre cada par se intercala un fundido de
  los dos para llegar a 6 frames distintos (1, 1-2, 2, 2-3, 3, 3-1). La monta
  `python3 tools/skill_sprites/forge_sheet.py fire_fireball`, que recorta el fondo blanco, añade
  las chispas y dibuja el impacto con `particles.py`.
- **Duelo (combate 1 contra 1):** tu mascota ataca con la equipada (o la básica de su
  elemento) y el rival con una al azar de las 16, de cualquier elemento. Igual que en defensa,
  solo cambia la partícula y el efecto es el básico de su elemento (ver
  [reglas-de-combate.md](reglas-de-combate.md), sección 0).
- **Pendiente:** el comportamiento de cada habilidad descrito arriba (alcances, auras, áreas,
  parálisis, curación…). Hoy, equipada, solo cambia la partícula del ataque y aplica el efecto
  básico de su elemento (ver [reglas-pendientes.md](reglas-pendientes.md)).
