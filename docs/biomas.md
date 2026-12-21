# Fondos de los biomas

Última actualización: 2026-12-21.

Cómo están hechos los fondos de los biomas y qué hace falta para rehacer uno. Todos se van a
rehacer, uno a uno, en el estilo de la **pradera** (ilustración pintada, no pixel art). Hechos:
**pradera**. Pendientes: el bosque (aún en pixel art y con su propio cielo) y los que todavía son
una sola imagen (montaña, bosque de coníferas, prado, tundra, tierras altas y costa).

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
  hierba (`core/ui/WindShader.kt`, modo agua):
  - **Árboles (rojo):** se mecen despacio hacia la izquierda, como sopla el viento. El peso es
    0 en la base de cada árbol y 1 a 420 px por encima (`TREE_SWAY_HEIGHT`), así que se doblan
    desde el tronco. El rojo cubre también el cielo transparente de alrededor, para que la
    silueta pueda moverse hacia fuera.
  - **Agua (azul):** cada fila se desplaza un poco a un lado y a otro (oleaje) y el agua se
    aclara a ratos (destellos). La orilla no se mueve porque el oleaje es horizontal.
  - Las montañas, el pueblo y todo lo que no esté marcado se quedan quietos.
  - Sin mapa, el fondo entero queda quieto.

## Cómo se sacan las capas

Herramienta: `tools/biome_layers/biome_layers.py` (Python con Pillow y NumPy).

1. En `tools/biome_layers/<bioma>/` van dos pinturas de 1284 x 832:
   - `fondo.png`: lo más lejano, con el cielo transparente.
   - `primer_plano.png`: lo de delante, transparente donde se ve el fondo. Por debajo del 70 %
     tiene que ser suelo continuo y plano (si no, la herramienta avisa).
2. `python3 tools/biome_layers/biome_layers.py composeApp/src/commonMain/composeResources/drawable <bioma>`
   escribe el fondo (las dos pinturas juntas), el suelo (el primer plano por debajo de la línea,
   con briznas en el borde) y la miniatura.
3. Opcional, para que el fondo se mueva: `tools/biome_layers/<bioma>/viento_fondo.png`, una
   máscara de 1284 x 832 con los árboles en rojo (con el cielo de alrededor) y el agua en azul.
   Puede pintarse a mano o sacarse con un script. Con ella, el paso 2 escribe también
   `biome_<bioma>_background_wind.png` (añade el peso por altura de los árboles, reduce y suaviza).
4. En `BiomeCatalog.kt`, `Biome.backgroundLayers` devuelve sus
   `BiomeLayers(terrain, background, backgroundWind = ...)`.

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

## Pendiente: la costa

La costa de hoy (`biome_coast.png`) es una sola imagen en pixel art. Hay que pintarla de nuevo en
el estilo de la pradera. **Las pinturas no se pueden hacer con las herramientas del repositorio**:
hay que generarlas (con el generador de imágenes, ver [escenarios-con-ia.md](escenarios-con-ia.md))
o pintarlas. Lo que hace falta:

- **Una pintura de 1284 x 832** (o más grande con la misma proporción, 1,54:1), con la misma
  cámara que la pradera: a la altura de una persona, mirando al frente, con el horizonte hacia
  el 35-40 % de la altura.
- **Abajo, del 70 % hacia abajo y de lado a lado: suelo plano y continuo**, por ejemplo hierba
  rala de lo alto de un acantilado, con alguna flor de costa (armeria rosa) y matas de hierba
  delante. Nada de cuestas ni rocas grandes en esa franja.
- **Detrás** (es el fondo, puede ser como se quiera): el mar abierto, acantilados claros a los
  lados, algún farallón en el agua, espuma en las rocas, quizá una playa al fondo.
- **Sin cielo propio** o con un cielo que se pueda quitar: se usa el común. Si sale con cielo,
  se recorta (cielo transparente).
- Si se pueden separar, mejor en dos pinturas (fondo y primer plano, como en la pradera); si no,
  con una sola basta: el suelo se recorta por la línea del 70 % y lo demás es el fondo.

Prompt orientativo (estilo de la pradera):

```
hand-painted anime background art, lush and detailed painterly landscape, soft natural light,
coastal clifftop on a sunny day, flat grassy clifftop meadow filling the bottom third of the
image from edge to edge, short wind-swept grass with pink sea thrift flowers and a few tall grass
blades in the foreground, behind it the open turquoise sea, white chalk cliffs on both sides,
a tall sea stack with foam around it, gentle waves, distant headland, eye-level view looking
straight ahead, horizon at 40% of the height, clear sky, no people, no animals, no text
```
