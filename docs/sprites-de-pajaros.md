# Sprites de los pájaros

Última actualización: 2026-12-25 (segunda tanda de hojas de Meshy: avutarda, carpintero, cernícalo, curruca cabecinegra, focha, gorrión, halcón, herrerillo, jilguero, mito, quebrantahuesos y vencejo, y dos especies nuevas, el avión común y la curruca capirotada. Antes, el mismo día: hojas propias de Meshy para la alondra, el camachuelo, el capuchino, el carbonero, el chotacabras, el colirrojo, la estrilda y el treparriscos, con `hoja_nitida.py`). Antes, 2026-12-24 (13 especies nuevas, `nuevas_especies.py` y `esbeltas.py`; patas recogidas **dibujadas** en el vuelo; la gaviota, el mosquitero y el ánade real salen de la golondrina. Antes, el mismo día: alas completas en el vuelo de las especies estilizadas, `completar_vuelo.py`; gaviota reidora, garza bueyera y flamenco rehechos con el cuerpo de la abubilla, y los dos últimos con patas largas, `esbeltas.py`; hoja nueva del treparriscos; restos y huecos arreglados con `retoques.py`). Antes, 2026-12-21 (quitadas las animaciones de vuelo en diagonal, que solo usaba la exploración eliminada). Antes, 2026-12-20 (gaviota reidora, curruca, mito y ánade real —que sustituye al pato mandarín— rehechos con `pintar_por_partes.py` sobre bases de forma más parecida; antes, gaviota, pato mandarín y estrilda común por partes con `rasgos_especies.py`).

## Una hoja por especie

Cada especie se dibuja con su hoja (en el bioma, el reloj, el duelo y
las fichas), en `composeApp/src/commonMain/composeResources/drawable/`:

| Especie | Hoja | Fuente (`tools/bird_sprites/`) |
|---|---|---|
| Polluelo | `pet_reference.png` (el pájaro azul de referencia, más pequeño: `spriteScale` 0,6) | `referencia/fuente_meshy_chroma.png` |
| Arrendajo | `pet_blue_jay.png` | `arrendajo/fuente_meshy_negro.png` |
| Cuervo | `pet_crow.png` | `cuervo/fuente_meshy_negro.png` |
| Urraca | `pet_magpie.png` | `urraca/fuente_meshy_negro.png` |
| Abejaruco | `pet_bee_eater.png` | `abejaruco/fuente_meshy_negro.png` |
| Paloma blanca | `pet_white_dove.png` | `paloma/fuente_meshy_negro.png` |
| Cernícalo | `pet_kestrel.png` | `cernicalo/fuente_meshy_negro.png`, nítida a partir de `cernicalo/fuente_original.jpeg` (`hoja_nitida.py`) |
| Martín pescador | `pet_pescador.png` | `pescador/fuente_meshy_negro.png` |
| Mochuelo | `pet_mochuelo.png` | `mochuelo/fuente_meshy_negro.png` |
| Golondrina | `pet_golondrina.png` | `golondrina/fuente_meshy_negro.png` |
| Lavandera | `pet_lavandera.png` | `lavandera/fuente_meshy_negro.png` |
| Abubilla | `pet_abubilla.png` | `abubilla/fuente_meshy_negro.png` |
| Milano real | `pet_milano.png` | repintada de la hoja anterior del cernícalo, `cernicalo/hoja_base.png` (`recolor_species.py`) |
| Alcaudón | `pet_alcaudon.png` | repintada de la hoja de abejaruco (`recolor_species.py`) |
| Gorrión | `pet_gorrion.png` | `gorrion/fuente_meshy_negro.png`, nítida a partir de `gorrion/fuente_original.jpeg` (`hoja_nitida.py`) |
| Pájaro carpintero | `pet_carpintero.png` | `carpintero/fuente_meshy_negro.png`, nítida a partir de `carpintero/fuente_original.jpeg` (`hoja_nitida.py`) |
| Mito | `pet_mito.png` | `mito/fuente_meshy_negro.png`, nítida a partir de `mito/fuente_original.jpeg` (`hoja_nitida.py`) |
| Curruca cabecinegra | `pet_curruca.png` | `curruca/fuente_meshy_negro.png`, nítida a partir de `curruca/fuente_original.jpeg` (`hoja_nitida.py`) |
| Petirrojo | `pet_petirrojo.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Estrilda común | `pet_estrilda.png` | `estrilda/fuente_meshy_negro.png`, nítida a partir de `estrilda/fuente_original.jpeg` (`hoja_nitida.py`) |
| Vencejo | `pet_vencejo.png` | `vencejo/fuente_meshy_negro.png`, nítida a partir de `vencejo/fuente_original.jpeg` (`hoja_nitida.py`) |
| Jilguero | `pet_jilguero.png` | `jilguero/fuente_meshy_negro.png`, nítida a partir de `jilguero/fuente_original.jpeg` (`hoja_nitida.py`) |
| Mosquitero | `pet_mosquitero.png` | pintada sobre la hoja de la golondrina (`nuevas_especies.py`) |
| Mirlo | `pet_mirlo.png` | repintada de la hoja de referencia (`recolor_species.py`) |
| Flamenco | `pet_flamenco.png` | pintada sobre el cuerpo de la abubilla, con patas largas y pico dibujados (`esbeltas.py`) |
| Ánade real | `pet_anade.png` | pintada sobre la hoja de la golondrina, con pico de pato dibujado (`nuevas_especies.py`) |
| Focha común | `pet_focha.png` | `focha/fuente_meshy_negro.png`, nítida a partir de `focha/fuente_original.jpeg` (`hoja_nitida.py`) |
| Gaviota reidora | `pet_gaviota.png` | pintada sobre la hoja de la golondrina (`nuevas_especies.py`) |
| Chotacabras | `pet_chotacabras.png` | `chotacabras/fuente_meshy_negro.png`, nítida a partir de `chotacabras/fuente_original.jpeg` (`hoja_nitida.py`) |
| Cárabo común | `pet_carabo.png` | repintada de la hoja de mochuelo (`recolor_species.py`) |
| Garza bueyera | `pet_garza.png` | pintada sobre el cuerpo de la abubilla, con patas largas y pico dibujados (`esbeltas.py`) |
| Treparriscos | `pet_treparriscos.png` | `treparriscos/fuente_meshy_negro.png`, nítida a partir de `treparriscos/fuente_original.jpeg` (`hoja_nitida.py`) |
| Colirrojo tizón | `pet_colirrojo.png` | `colirrojo/fuente_meshy_negro.png`, nítida a partir de `colirrojo/fuente_original.jpeg` (`hoja_nitida.py`) |
| Carbonero | `pet_carbonero.png` | `carbonero/fuente_meshy_negro.png`, nítida a partir de `carbonero/fuente_original.jpeg` (`hoja_nitida.py`) |
| Herrerillo | `pet_herrerillo.png` | `herrerillo/fuente_meshy_negro.png`, nítida a partir de `herrerillo/fuente_original.jpeg` (`hoja_nitida.py`) |
| Herrerillo capuchino | `pet_capuchino.png` | `capuchino/fuente_meshy_negro.png`, nítida a partir de `capuchino/fuente_original.jpeg` (`hoja_nitida.py`) |
| Oropéndola | `pet_oropendola.png` | pintada sobre la hoja de la golondrina (`nuevas_especies.py`) |
| Alondra común | `pet_alondra.png` | `alondra/fuente_meshy_negro.png`, nítida a partir de `alondra/fuente_original.jpeg` (`hoja_nitida.py`) |
| Halcón peregrino | `pet_halcon.png` | `halcon/fuente_meshy_negro.png`, nítida a partir de `halcon/fuente_original.jpeg` (`hoja_nitida.py`) |
| Camachuelo | `pet_camachuelo.png` | `camachuelo/fuente_meshy_negro.png`, nítida a partir de `camachuelo/fuente_original.jpeg` (`hoja_nitida.py`) |
| Quebrantahuesos | `pet_quebrantahuesos.png` | `quebrantahuesos/fuente_meshy_negro.png`, nítida a partir de `quebrantahuesos/fuente_original.jpeg` (`hoja_nitida.py`) |
| Perdiz roja | `pet_perdiz.png` | pintada sobre la hoja de la paloma (`nuevas_especies.py`) |
| Cigüeña blanca | `pet_ciguena.png` | pintada sobre el cuerpo de la abubilla, con patas largas y pico dibujados (`esbeltas.py`) |
| Avutarda | `pet_avutarda.png` | `avutarda/fuente_meshy_negro.png`, nítida a partir de `avutarda/fuente_original.jpeg` (`hoja_nitida.py`) |
| Avión común | `pet_avion.png` | `avion/fuente_meshy_negro.png`, nítida a partir de `avion/fuente_original.jpeg` (`hoja_nitida.py`) |
| Curruca capirotada | `pet_curruca_capirotada.png` | `curruca_capirotada/fuente_meshy_negro.png`, nítida a partir de `curruca_capirotada/fuente_original.jpeg` (`hoja_nitida.py`) |

**Todas tienen la misma disposición** (la de la hoja de referencia, descrita abajo), así que las
animaciones valen para todas. En el código: `BirdSheet` (rejilla y hoja de referencia),
`BirdAnimation` (las animaciones) y `PetSpecies.sheet` (la hoja de cada especie), en
`shared_features/pet_species/presentation/PetSpeciesCatalog.kt`.

Los pájaros pequeños (mito, las dos currucas, avión, petirrojo, estrilda, jilguero, mosquitero, lavandera, golondrina, colirrojo,
treparriscos, alondra, camachuelo, carbonero y herrerillos) se dibujan a 0,8 del tamaño de los demás
(`PetSpecies.spriteScale`; el polluelo, a 0,6), y las grandes, más: halcón 1,12, quebrantahuesos 1,2, cigüeña y avutarda 1,25.

Para añadir una especie: una fuente de Meshy con la misma disposición, montarla con
`species_sheet_black.py` (abajo), o repintar una hoja que ya exista con `recolor_species.py`
(abajo), añadir el valor a `PetSpecies` con sus reglas (bioma, dieta,
elemento, rango) y su caso en `PetSpecies.sheet` y en `label`, y el fichero a la lista de
`BirdSheetsTest`.

## La hoja de referencia

### La hoja

Rejilla de **11 columnas × 8 filas** de casillas de **176 × 176 px** (1936 × 1408), una fila
por vista o acción, de 3 a 11 frames (las casillas sobrantes a la derecha quedan vacías). Es
la fuente de Meshy sin escalar: cada pájaro mide unos 110-130 px de alto. En todas las casillas
lo más bajo del pájaro queda a 8 px del borde de abajo y el cuerpo centrado. De perfil el
pájaro **mira a la izquierda** (el juego lo refleja para mirar a la derecha). La hoja **no trae
vistas en diagonal**: en diagonal se usa la de perfil.

| Fila | Vista | Contenido |
|---|---|---|
| 0 | Perfil | Volando: ciclo de aleteo de 8 frames (alas arriba en 0 y 4, abajo en 2 y 6) |
| 1 | Perfil | De pie, en reposo (0-7) |
| 2 | Perfil | Andando a saltitos (0-8) |
| 3 | De frente | Reposo (0-2, 5, 7, 9, 10), alas abiertas (3) y a medias (4), ojos cerrados (6), alas abiertas con los ojos cerrados, contento (8) |
| 4 | De espaldas | Reposo (0-1, 5-6, 9-10), alas abiertas (3, 8) y a medias (2, 4, 7) |
| 5 | Durmiendo | Tumbado de perfil (0, 1, 6), sentado de frente con los ojos cerrados (2), acurrucado (3, 4), tumbado de espaldas (5, 7) |
| 6 | De frente, patas recogidas | Volando: los frames 3, 4 y 0 de la fila 3 con las patas recogidas (las hace el montaje) |
| 7 | De espaldas, patas recogidas | Volando: los frames 3, 4, 0 y 2 de la fila 4 con las patas recogidas (las hace el montaje) |

### Animaciones

Cada animación dice hacia qué lado mira su dibujo (`facesRight`); para mirar al otro se refleja.

| Animación | Casillas (fila: columnas) | Ciclo | Mira a | Cuándo se usa |
|---|---|---|---|---|
| `Idle` | 3: 1 (fijo) | — | frente | De pie, despierta (bioma, fichas). Un solo frame: todos los de pie de la fuente mueven las patas, y quieta no debe moverlas (el juego ya le añade la respiración) |
| `FlyLeft` / `FlyRight` | 0: 0-7 | 0,5 s | izq. | Volando de lado (bioma, duelo); a la derecha, reflejada |
| `FlyFront` | 6: 0,1,2,1 | 0,4 s | frente | Duelo: hacia abajo; patas recogidas, como de perfil |
| `FlyBack` | 7: 0,1,2,3 | 0,4 s | espaldas | Duelo: hacia arriba; patas recogidas |
| `Cheer` | 3: 0,3,3,0,8,8,0 | 1,2 s, una vez | frente | Al tocarla (mimo) |
| `Peck` | 1: 0 (fijo) | — | izq. | Comiendo del suelo (el juego la inclina a golpes: la hoja no trae picoteo); fijo para que no mueva las patas |
| `Rest` | 5: 2,3,4,3 | 2,8 s | frente | De noche, despierta (descansando) |
| `Sleep` | 5: 0,1,6,1 | 3,6 s | izq. | Dormida |
| `Walk` | 2: 0-8 | 0,9 s | izq. | Aún no se usa |

Este modelo no tiene despegue ni aterrizaje: echa a volar y se posa sin animación de transición.
El test `BirdSheetsTest` comprueba que cada hoja mide lo esperado y que hay dibujo en todas las
casillas que usa cada animación.

### Cómo se monta (`tools/bird_sprites/reference_sheet_chroma.py`)

La fuente es `tools/bird_sprites/referencia/fuente_meshy_chroma.png` (la hoja de Meshy,
1536 × 864, pájaros sobre fondo verde chroma, sin rótulos, con 8 a 11 frames por fila):

```bash
python3 tools/bird_sprites/reference_sheet_chroma.py \
    tools/bird_sprites/referencia/fuente_meshy_chroma.png \
    composeApp/src/commonMain/composeResources/drawable/pet_reference.png
```

1. **Quita el verde** (chroma key): la opacidad sale de cuánto domina el verde sobre el rojo y
   el azul (el pájaro es azul, el pico y las patas naranjas y los ojos blancos: nada es verde),
   y al color del contorno se le quita el tinte verde (el verde no pasa del mayor de rojo y azul).
2. **Separa cada pájaro** y los agrupa por filas con las funciones de `reference_sheet.py`
   (en esta fuente no se toca ninguno).
3. **Los coloca en la rejilla** sin escalar, con lo más bajo del pájaro alineado y el cuerpo
   centrado.
4. **Añade las filas con las patas recogidas** (`NO_FEET_ROWS`, filas 6 y 7): copia los frames
   de vuelo de frente y de espaldas, les quita las patas estiradas (lo naranja de la franja de
   abajo, `FEET_BAND`, y su borde), rellena con el plumón de alrededor el hueco que dejan
   dentro de la silueta del cuerpo y vuelve a dibujar cada pata encogida (`TUCK_W` × `TUCK_H`)
   y pegada a la barriga, asomando `TUCK_DOWN` px. De espaldas se dibujan detrás del cuerpo.
   Todo en la misma posición que el original.

Con `DEBUG=1` guarda además `pet_reference_debug.png` con la fila y la columna de cada casilla,
útil para decidir qué casillas forman cada animación. Si llega una fuente nueva con otra
disposición, hay que revisar `CELL` (y `BirdSheet.FRAME_SIZE`, que debe valer lo mismo) y las
casillas de `BirdAnimation`.

### Hojas de las especies (`tools/bird_sprites/species_sheet_black.py`)

Las fuentes de las especies son hojas de Meshy de 1536 × 1152 sobre **fondo negro**, ya con la
misma disposición que la final (8 filas de 8, 8, 9, 11, 11, 8, 3 y 4 frames; las filas de patas
recogidas ya vienen hechas):

```bash
cd tools/bird_sprites
python3 species_sheet_black.py cuervo/fuente_meshy_negro.png \
    ../../composeApp/src/commonMain/composeResources/drawable/pet_crow.png
```

1. **Quita el negro**. No basta con un umbral de brillo porque el cuervo es casi negro: es
   pájaro lo que pasa de `SOLID` (14) y está unido a algo claro (más de `SEED`, 40), con los
   huecos rellenos; las sombras difusas del fondo, más oscuras, quedan fuera. En los `EDGE`
   (2) px del contorno la opacidad sale de comparar el brillo con el del pájaro más cercano por
   dentro, y al color se le quita el negro.
2. **Escala** la hoja para que la mediana del alto de los pájaros sea la de la referencia
   (`REF_HEIGHT`, 115 px), salvo que alguno no quepa en la casilla (el abejaruco, por la cola).
3. **Coloca cada pájaro** en la rejilla como `reference_sheet_chroma.py` (sin añadir filas).

Las fuentes del martín pescador, el mochuelo, la golondrina, la lavandera y la abubilla llegaron ya con el
fondo **transparente** (`fuente_meshy_original.png` en su carpeta): para montarlas igual que las
demás se pusieron antes sobre negro (`fuente_meshy_negro.png`), y luego, el mismo comando.

Un tercer argumento opcional cambia `SOLID` para esa fuente: el arrendajo se monta con **26**
(`... arrendajo/fuente_meshy_negro.png .../pet_blue_jay.png 26`) porque su fondo trae manchas
más claras que se pegaban a la cola; el resto, con el valor por defecto.

Falla si no salen los frames por fila esperados (`EXPECTED_ROWS`). Con `DEBUG=1` guarda además
`<salida>_debug.png` sobre fondo claro con la fila y la columna de cada casilla.

### Fuentes pequeñas o en JPEG (`tools/bird_sprites/hoja_nitida.py`)

Si la fuente llega pequeña o comprimida (todas las que en la tabla vienen de una
`fuente_original.jpeg`: JPEG de 1152 × 864, con pájaros de unos 68 px cuando la hoja del juego los lleva a 115), ampliarla sin
más la deja borrosa y con los cuadros del JPEG a la vista. Antes de montarla se le da nitidez con **Real-ESRGAN**:

```bash
cd tools/bird_sprites
python3 hoja_nitida.py RealESRGAN_x4plus.pth carbonero/fuente_original.jpeg carbonero/fuente_meshy_negro.png
python3 species_sheet_black.py carbonero/fuente_meshy_negro.png \
    ../../composeApp/src/commonMain/composeResources/drawable/pet_carbonero.png 5
```

El **5** del final (`solid`) es para estas fuentes, de fondo limpio: conserva las capuchas y gargantas casi negras, no deja motas entre
las plumas y vacía el hueco de entre las patas. El capuchino lleva además **135** detrás (`alto`), para que la cresta no lo encoja.
El cernícalo, el halcón y el quebrantahuesos se montan con `HUECOS=1` delante: vacía las manchas casi negras que quedan entre las patas (no usarlo con
pájaros negros). Al quebrantahuesos, que dormía con el ojo abierto en el primer frame, se le ha copiado a mano la casilla (5, 1) en la (5, 0).

`hoja_nitida.py` reconstruye los contornos de cada pájaro a ×4, los mezcla con un 25 % del original sin ruido (para que las plumas jaspeadas no
queden duras) y guarda la hoja al doble de tamaño; el montaje la reduce a la del juego. Los pesos no se guardan en el repositorio
(de dónde bajarlos, en `upscale.py`). Tarda unos minutos por hoja sin tarjeta gráfica. Necesita además `torch` y `scipy`.
Las fuentes van en su carpeta de `tools/bird_sprites/`, **nunca en `drawable/`**: lo que hay ahí se empaqueta en el juego.

### Fuentes anteriores

`referencia/fuente_meshy.png` (8 direcciones sobre fondo blanco, con rótulos) y
`fuente_meshy_4direcciones.png` se montaban con `reference_sheet.py` (quitando el fondo blanco
y ampliando ×4 con Real-ESRGAN mediante `upscale.py`). Ya no se usan, pero `reference_sheet.py`
sigue haciendo falta: el nuevo montaje reutiliza sus funciones de separar y colocar pájaros.

## El señuelo (minijuego del señuelo)

`decoy_1.png`, `decoy_2.png` y `decoy_3.png` (y el icono `ui_decoy.png`) salen de
`tools/decoy_sprites/generate_decoy.py`, que repinta la hoja de referencia (`pet_reference.png`)
en un material: mismas casillas (176 × 176) y animaciones que cualquier pájaro, conservando su
sombreado. Una hoja por vida que le queda al señuelo: 3, acero inoxidable (plateado, con el reflejo
en bandas del metal pulido y cepillado fino); 2, hierro oxidado / cobre (placas remachadas de 34 px
y manchas de óxido mate); 1, madera tallada con vetas. Rasgos simplificados: el ojo (iris, pupila y
blanco) es un óvalo del mismo material, abombado y con un surco alrededor; el blanco del ojo, en un
tono más claro del material para que el ojo se lea, y el pico algo más oscuro. El icono es el de acero con un contorno oscuro (el de madera no contrastaba con el botón). Es el
sprite provisional: faltan las animaciones propias de golpe, rotura y huida (ver
[propuesta-cuidados.md](propuesta-cuidados.md), sección 6). Para cambiarlo, se edita el script y se
vuelve a lanzar desde la raíz del repositorio.

## Hojas antiguas (sin usar)

Las herramientas de las hojas por especie anteriores (de 8 o 12 columnas con frames de 256 px:
`build_grid.py`, `split_sheet.py`, `care_sheet.py`, `extract_frames.py` y lo que hay en las carpetas
de cada especie en `tools/bird_sprites/` aparte de `fuente_meshy_negro.png`) siguen en el proyecto
pero el juego ya no las usa. Sus hojas (`pet_care_bird_1.png`, `pet_vanilla_chick.png`) y las de
las especies retiradas se han borrado (2026-12-21).

### Especies repintadas (`tools/bird_sprites/recolor_species.py`)

Sin una fuente de Meshy nueva, una especie puede salir de **repintar la hoja de otra**: hereda su
silueta, sus animaciones y su sombreado, y solo cambian los colores. Por eso se elige como base
la especie de forma más parecida (el alcaudón, del abejaruco por su antifaz; el mirlo, del pájaro
de referencia porque ya tiene el pico y las patas naranjas). El milano sale de la hoja **anterior** del cernícalo,
guardada en `cernicalo/hoja_base.png`. La silueta no cambia. Repintar solo
sirve si la especie se parece de color a la base; si tiene marcas propias (capucha, franjas,
antifaz...), mejor pintarla por partes (`pintar_por_partes.py`, abajo).

```bash
python3 tools/bird_sprites/recolor_species.py            # todas
python3 tools/bird_sprites/recolor_species.py mirlo      # solo esa
PREVIEW=/tmp/prev python3 tools/bird_sprites/recolor_species.py   # y una vista previa por especie
```

Cada especie de `SPECIES` dice su hoja base, la hoja nueva y sus **zonas de color**: un color de
la base (el centro de la zona, sacado agrupando con k-medias en Lab los colores de la hoja) y el
color que pasa a tener. Cada píxel se reparte entre las zonas según lo cerca que está de cada
centro (peso gaussiano, así los bordes quedan suaves) y cada zona le cambia el tono por el nuevo y
lleva su brillo al del color nuevo conservando el sombreado (`gain` lo aplana o lo marca;
`chroma` cuánto conserva de la variación de tono de la base). Las zonas sin color nuevo no
cambian (ojos, contorno). El blanco de los ojos y los reflejos (claro y sin color) se protegen;
en una base blanca (la paloma) se protege solo lo claro pegado a la pupila (`eye_guard`).

### `tools/bird_sprites/rasgos_especies.py`

Pintaba la estrilda sobre el cernícalo; ya no pinta ninguna especie (la estrilda tiene hoja propia). Se conserva porque
`pintar_por_partes.py` usa sus funciones.

### Alas del vuelo (`tools/bird_sprites/completar_vuelo.py`)

En las fuentes de la golondrina, la abubilla, la lavandera y el martín pescador el ala de cerca salía plegada en casi todo el
vuelo de perfil (fila 0). La herramienta monta los ocho frames de esas hojas y de las que salen de ellas (hoy, solo el
petirrojo) **sin cambiar la forma del pájaro**, solo con lo que ya hay en la suya:

- el cuerpo, el de la casilla de pie (1, 0), sin el ala plegada: el hueco se rellena con los colores de alrededor;
- el ala abierta, la derecha de la vista de espaldas (4, 3), girada desde el hombro: alzada (0 y 4, con la de detrás asomando),
  a media altura (1, 3, 5 y 7) y bajada (2 y 6).

Los polígonos (ala plegada, ala abierta, hombro) van medidos a mano por modelo, en `MODELS`. En el arrendajo, el mochuelo y el
cárabo solo había algún frame plegado: repiten el suyo de la misma postura (`REPEAT`).

**Patas en vuelo**: van **recogidas, no quitadas**. Se borra la pata estirada y se dibuja doblada, con sus mismos colores:
de perfil, el tarso pegado a la barriga hacia atrás con los dedos cerrados (`fold_profile`); de frente, los dedos de la casilla
de pie subidos contra la barriga (`fold_front`). También en el arrendajo, el mochuelo y el cárabo (`TUCK`).

### Retoques (`tools/bird_sprites/retoques.py`)

Restos que dejó el recoloreado: el pico a
medias de la urraca en vuelo y los trozos sueltos de la casilla de al lado en la lavandera y el martín pescador.

### Orden

Cada herramienta lee la hoja de la que sale la suya, así que, para rehacerlo todo, van en este orden:

```bash
python3 tools/bird_sprites/recolor_species.py      # solo si cambia una base
python3 tools/bird_sprites/pintar_por_partes.py
python3 tools/bird_sprites/completar_vuelo.py
python3 tools/bird_sprites/retoques.py
python3 tools/bird_sprites/nuevas_especies.py
python3 tools/bird_sprites/esbeltas.py
```

Necesitan `numpy`, `pillow` y `opencv-python-headless`. Lo que comparten las que dibujan (color, ojos, pico, alargar una parte)
está en `pintura.py`. `recolor_species.py` aún sabe hacer el flamenco sobre la paloma, pero la hoja del juego es la de `esbeltas.py`.

### Especies nuevas por partes (`tools/bird_sprites/nuevas_especies.py`)

Pinta por partes sobre una hoja que ya existe: la forma es la de su modelo y cambian los colores, las marcas y, si acaso, una
cresta dibujada.

- sobre la **golondrina** (el modelo del petirrojo), sin las cintas de la cola: oropéndola, gaviota reidora, **mosquitero** (verde oliva, ceja clara y pecho limón)
  y **ánade real** macho (cabeza verde, collar blanco, pecho castaño, espejuelo azul, patas naranjas y pico de pato dibujado);
- sobre la **paloma**: perdiz roja.

```bash
python3 tools/bird_sprites/nuevas_especies.py              # todas
python3 tools/bird_sprites/nuevas_especies.py oropendola   # solo esas
```

`recolor_species.py` y `pintar_por_partes.py` aún saben hacer las versiones antiguas del mosquitero y del ánade real, sobre el
pájaro de referencia: si se lanzan enteros, hay que volver a lanzar después `nuevas_especies.py mosquitero anade`.

### Garza bueyera, flamenco y cigüeña (`tools/bird_sprites/esbeltas.py`)

Salen del cuerpo de la **abubilla** (cabeza redonda, cuello marcado y cuerpo fino): se le quitan la cresta, el pico, las patas y las
franjas de las alas, se le acorta la cola y se pinta encima cada especie, con su pico dibujado:

- **garza bueyera**: blanca, con la coronilla, el pecho y el lomo canela de la época de cría, y pico de daga amarillo;
- **flamenco**: rosa, con las puntas de las alas negras, y pico grueso, doblado y de punta negra;
- **cigüeña blanca**: blanca, con las plumas de vuelo negras y el pico y las patas rojos.

Todas comparten el modelo de **patas largas**: no se estira nada, el cuerpo va 30 px más arriba en su casilla
(`LIFT`) y las patas se dibujan hasta el suelo, detrás del cuerpo. Al andar dan pasos; volando de perfil van estiradas hacia atrás; de
frente y de espaldas, encogidas; y dormidas no se ven. El vuelo de perfil se monta con `completar_vuelo.py`.

```bash
python3 tools/bird_sprites/esbeltas.py              # todas
python3 tools/bird_sprites/esbeltas.py garza        # solo esas
OUT=dir python3 tools/bird_sprites/esbeltas.py      # a otra carpeta, para probar
```

### Especies pintadas por partes sobre su mejor base (`tools/bird_sprites/pintar_por_partes.py`)

Cada especie parte de la hoja **de forma más parecida** (no siempre
del cernícalo, que hacía a todas rechonchas y con pico ganchudo) y busca en ella las partes según
cómo es esa base. Cada parte toma su color conservando el sombreado de la base.

- **Curruca cabecinegra** (**ya no se usa**: tiene hoja propia de Meshy), sobre la **lavandera**: capucha negra hasta algo por debajo del ojo,
  anillo rojo alrededor del ojo, garganta blanca (el babero de la lavandera), espalda gris pizarra,
  alas pardo grisáceas, vientre blanquecino y cola negruzca con los bordes blancos. Los ojos son los
  discos negros rodeados casi del todo de blanco (lo negro de la capucha y del babero toca poco blanco).
- **Mito** (**ya no se usa**: tiene hoja propia de Meshy), sobre el **pájaro de referencia** (la bola de plumón): cabeza blanca con una franja
  negra ancha por encima del ojo hasta la espalda, espalda negra, hombros y flancos rosados, alas
  negruzcas, pico y patas negros y **cola muy larga**: de perfil se estira × 2,6 a lo largo de su eje
  (sin engordarla), girada un poco hacia arriba y sin salirse de la casilla. Para que quepa, el
  pájaro se dibuja a 0,8 en su casilla y, de perfil, 14 px a la izquierda (`ref_fit`).
- **Ánade real** (macho; **ya no se usa**: la hoja del juego es la de `nuevas_especies.py`), sobre el **pájaro de referencia**: cabeza verde botella, collar blanco,
  pecho castaño, cuerpo gris claro, espalda y alas pardo grisáceas con el espejuelo azul (con borde
  blanco) en el ala plegada, obispillo negro, cola blanca, patas naranjas (las de la referencia) y un
  **pico de pato dibujado** (ancho, plano, de punta redonda, amarillo con la uña negra) en lugar del
  pico pequeño de la referencia.

En el pájaro de referencia todo es del mismo azul, así que las partes salen de la forma: el
**cuerpo** es la silueta sin alas abiertas, cola, moño ni patas (una apertura morfológica de radio
22, `CORE_RADIUS`); los ojos, lo blanco y negro grande de arriba; el pico, lo naranja de arriba (dormido,
lo naranja más a la izquierda de perfil o más arriba de frente); y el ala plegada de perfil, una
elipse en la parte de atrás del cuerpo. Al mito y al ánade se les quita el moño de la cabeza.

```bash
python3 tools/bird_sprites/pintar_por_partes.py              # todas
python3 tools/bird_sprites/pintar_por_partes.py anade        # solo esa
PREVIEW=/tmp/prev python3 tools/bird_sprites/pintar_por_partes.py   # y una vista previa por especie
```
