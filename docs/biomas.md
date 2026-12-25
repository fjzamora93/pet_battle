# Fondos de los biomas

Última actualización: 2026-12-25.

Cómo están hechos los fondos de los biomas y qué hace falta para rehacer uno o añadir otro. Hay
**diez biomas**. Cinco tienen ilustración propia, todas en el mismo estilo (pintado, no pixel art):
**pradera**, **bosque atlántico**, **costa**, **humedal** y **alta montaña**. Los otros cinco usan de momento
una **copia** de uno de esos (ver «Fondos provisionales»). Con ellos todas las especies tienen al menos un bioma (el
reparto está en `PetSpecies.biomes` y en [reglas-de-cuidado.md](reglas-de-cuidado.md)). Los
demás biomas (montaña, bosque de coníferas, prado y tundra) se quitaron; las partidas guardadas
que los usaban se migran al cargar.

## Fondos provisionales

Los ficheros de estos biomas ya existen con su nombre definitivo, pero son una copia idéntica de los
de otro. Para adaptar uno basta con reemplazar sus cuatro imágenes (`biome_<bioma>*.png`): el código no cambia.

| Bioma | Ficheros | Copia de | Qué debería tener su fondo |
|---|---|---|---|
| Bosque mediterráneo | `biome_mediterranean_forest*` | Bosque atlántico | Encinas, alcornoques y pinos, con jaras; más seco |
| Urbano | `biome_urban*` | Bosque atlántico | Un parque o jardín con casas detrás |
| Dehesa | `biome_dehesa*` | Pradera | Pasto dorado con encinas sueltas |
| Ribera | `biome_riverside*` | Pradera | Un río con chopos y sauces |
| Estepa | `biome_steppe*` | Humedal | Llanura de cereal, sin árboles ni agua |

Mientras sean copias no tienen carpeta en `tools/biome_layers/`; si se vuelve a sacar el fondo original,
hay que copiarlo de nuevo.

## Formato

Cada bioma tiene **dos capas propias**. El cielo y el viento son **comunes** a todos:

| Capa | Fichero | Qué es | En el juego |
|---|---|---|---|
| Cielo | `biome_sky.png` (común) | Cielo y nubes | Avanza sin parar (las nubes se mueven); le cae el filtro del momento del día |
| Fondo | `biome_<bioma>_background.png` | Todo lo que **no se pisa**: cuestas, árboles, montañas, agua… Cielo transparente | Quieto, salvo lo que marque su viento |
| Suelo | `biome_<bioma>_terrain.png` | El suelo donde se posan las mascotas: **plano** | Quieto; su hierba ondea con el viento |
| Viento | `biome_wind.png` (común) | Mapa de pesos del shader de viento | Mueve la hierba del suelo |
| Viento del fondo | `biome_<bioma>_background_wind.png` (opcional) | Mapa de lo que se mueve del fondo, a 1/4 de resolución: rojo = árboles, azul = agua | Los árboles se mecen y el agua se riza y destella |
| Miniatura | `biome_<bioma>.png` | Todo junto | En el selector de biomas |

- **Todas las capas miden 1284 x 832.**
- **El suelo ocupa siempre la misma franja**: desde el **70 %** de la altura (fila 582) hasta
  abajo (`GROUND_TOP` en `tools/biome_layers/biome_layers.py`). Por debajo de esa línea es suelo
  continuo y plano; el borde de arriba lleva briznas para que no se vea un corte recto. Así el
  mismo mapa de viento sirve para todos y las mascotas se posan igual en todos los biomas.
- **El fondo** puede tener cuestas, ocupar más o menos y subir tanto como haga falta: las
  mascotas no se posan en él. Tiene que estar entero también por debajo de la línea (tapado por
  el suelo), sin huecos.
- **El fondo se mueve solo donde lo marca su mapa de viento**, con el mismo shader que la
  hierba (`core/ui/WindShader.kt`, modo agua). Todos los biomas lo llevan:
  - **Árboles (rojo):** se mecen despacio hacia la izquierda, como sopla el viento. El peso es
    0 en la base de cada árbol y 1 a 420 px por encima (`TREE_SWAY_HEIGHT`), así que se doblan
    desde el tronco. El rojo cubre también el cielo transparente de alrededor, para que la
    silueta pueda moverse hacia fuera.
  - **Juncos y hierba alta (verde):** ondean como la hierba del suelo, a la mitad
    (`REED_SWAY`). En el humedal se apagan al llegar a la línea del suelo, para que no haya corte
    con el terreno.
  - **Agua (azul):** cada fila se desplaza un poco a un lado y a otro (oleaje) y el agua se
    aclara a ratos (destellos). La orilla no se mueve porque el oleaje es horizontal.
  - Las montañas, el pueblo y todo lo que no esté marcado se quedan quietos.
  - Sin shaders (Android anterior a 13), el fondo y el suelo se ven quietos.

## Cómo se sacan las capas

Herramienta: `tools/biome_layers/biome_layers.py` (Python con Pillow y NumPy).

1. En `tools/biome_layers/<bioma>/` van dos pinturas de 1284 x 832:
   - `fondo.png`: lo más lejano, con el cielo transparente.
   - `primer_plano.png` (opcional): lo de delante, transparente donde se ve el fondo. Por debajo
     del 70 % tiene que ser suelo continuo y plano (si no, la herramienta avisa). Sin él, el
     terreno sale del propio fondo.
2. `python3 tools/biome_layers/biome_layers.py composeApp/src/commonMain/composeResources/drawable <bioma>`
   escribe el fondo (las dos pinturas juntas), el suelo (el primer plano por debajo de la línea,
   con briznas en el borde) y la miniatura.
3. Para que el fondo se mueva: `tools/biome_layers/<bioma>/viento_fondo.png`, una máscara de
   1284 x 832 con los árboles en rojo (con el cielo de alrededor), los juncos en verde y el agua
   en azul. Puede pintarse a mano o sacarse con un script. Con ella, el paso 2 escribe también
   `biome_<bioma>_background_wind.png` (añade el peso por altura de los árboles, reduce y suaviza).
4. En `BiomeCatalog.kt`, `Biome.backgroundLayers` devuelve sus
   `BiomeLayers(terrain, background, backgroundWind)`.

**Desde una sola pintura** (costa, bosque atlántico, humedal y alta montaña): basta con que por debajo de la línea del 70 %
sea suelo continuo de lado a lado. `tools/biome_layers/pintura.py` tiene lo común y cada bioma su
`preparar.py`, que:

- lee `original.jpg` (la pintura tal cual) y la escala a 1284 x 832 (volteada si hace falta);
- **quita el cielo** (se usa el común): el azul (más claro cuanto más abajo, para no confundirlo
  con las colinas lejanas, de un azul más apagado) y las nubes, unidos al borde de arriba y por
  encima del horizonte; también los huecos de azul limpio entre las ramas;
- escribe la pintura sin cielo como `fondo.png` (sin primer plano: el terreno sale de ella, y el
  corte del suelo no se ve porque debajo está la misma imagen) y la máscara `viento_fondo.png`.

Después, el paso 2 de arriba.

El cielo y el viento comunes se sacan con `... biome_layers.py <drawable> comun` (el cielo sale de
`tools/biome_layers/cielo.png`). Si cambia la línea del suelo, hay que volver a sacar el viento y
las capas de todos los biomas.

### Pradera

La pintura original (`grassland/primer_plano_original.png`) tenía el prado en cuesta y, a la
derecha, árboles, el pueblo y el lago por encima de la fila ~690. `grassland/aplanar.py` rellena
la franja que faltaba entre la línea del suelo y el prado con el prado de la izquierda (a casi la
misma altura, para que tenga la misma perspectiva), en copias fundidas entre sí y con un borde de
briznas contra el lago. El resultado es `grassland/primer_plano.png`. La cuesta y los árboles
quedan en el fondo.

La máscara del viento del fondo la saca `grassland/viento_fondo.py`. Los árboles son la región por
encima de su base (una línea a mano, `TREE_BASE`), a la izquierda de las montañas. En la franja
donde se juntan con ellas (`FOREST_X` a `TREE_RIGHT`) solo cuenta lo que tiene color de árbol. El
agua es el azul turquesa del lago.

### Costa

`original.jpg` **volteada en horizontal**, para que el mar quede a la izquierda y no en el mismo
lado que el lago de la pradera. Además del cielo, quita un par de pájaros lejanos pintados.
Máscara: los pinos de la derecha (por encima de `TREE_BASE`, sin la arena ni las colinas lejanas
de detrás del pino pequeño) y el mar (azul por debajo del horizonte).

### Bosque atlántico

`original.jpg` tal cual. El cielo es el claro de arriba y los huecos entre las hojas. Máscara:
todo el bosque por encima del suelo (`TREE_BASE`) se mece, más cuanto más alto; sin agua.

### Humedal

`original.jpg` tal cual (el agua queda a la izquierda, como en la costa, pero en un plano medio
y no hasta el horizonte). Por encima de las colinas lejanas (`HILLS_TOP`) todo es cielo (quita la
base gris de alguna nube). Máscara: los canales y charcas (gris azulado claro, reflejan el cielo)
y los juncos y la hierba alta de la marisma, en verde, apagándose los últimos 70 px antes de la
línea del suelo (`REED_FADE`).

### Alta montaña

`original.jpg` tal cual. Aquí el cielo **no se separa por color**: la nieve de las cumbres, y su
sombra azulada, se confunden con las nubes y el cielo. Se quita todo lo que queda por encima de la
silueta de las montañas (`SKYLINE`, trazada a mano), afinada columna a columna: el salto de
claridad más marcado a menos de 14 px de la trazada; luego baja donde el borde quedó sobre un trozo
de cielo y se quitan los pinchos sueltos de una o dos columnas. Máscara: la hierba de la ladera de
la derecha (verde), apagándose antes de la línea del suelo. Las cumbres y el valle no se mueven. El
río, la nieve y las rocas de abajo quedan en el terreno, donde se posan las mascotas.

