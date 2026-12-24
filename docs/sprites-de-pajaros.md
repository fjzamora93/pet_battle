# Sprites de los pájaros

Última actualización: 2026-12-24 (gaviota reidora rehecha sobre la paloma blanca, `gaviota.py`: aleteo completo y pico limpio de frente). Antes, 2026-12-21 (quitadas las animaciones de vuelo en diagonal, que solo usaba la exploración eliminada). Antes, 2026-12-20 (gaviota reidora, curruca, mito y ánade real —que sustituye al pato mandarín— rehechos con `pintar_por_partes.py` sobre bases de forma más parecida; antes, gaviota, pato mandarín y estrilda común por partes con `rasgos_especies.py`).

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
| Cernícalo | `pet_kestrel.png` | `cernicalo/fuente_meshy_negro.png` |
| Martín pescador | `pet_pescador.png` | `pescador/fuente_meshy_negro.png` |
| Mochuelo | `pet_mochuelo.png` | `mochuelo/fuente_meshy_negro.png` |
| Golondrina | `pet_golondrina.png` | `golondrina/fuente_meshy_negro.png` |
| Lavandera | `pet_lavandera.png` | `lavandera/fuente_meshy_negro.png` |
| Abubilla | `pet_abubilla.png` | `abubilla/fuente_meshy_negro.png` |
| Milano real | `pet_milano.png` | repintada de la hoja de cernícalo (`recolor_species.py`) |
| Alcaudón | `pet_alcaudon.png` | repintada de la hoja de abejaruco (`recolor_species.py`) |
| Gorrión | `pet_gorrion.png` | repintada de la hoja de cernícalo (`recolor_species.py`) |
| Pájaro carpintero | `pet_carpintero.png` | repintada de la hoja de abubilla (`recolor_species.py`) |
| Mito | `pet_mito.png` | pintada por partes sobre la hoja de referencia, a 0,8 y con la cola alargada (`pintar_por_partes.py`) |
| Curruca (cabecinegra) | `pet_curruca.png` | pintada por partes sobre la hoja de lavandera (`pintar_por_partes.py`) |
| Petirrojo | `pet_petirrojo.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Estrilda común | `pet_estrilda.png` | pintada por partes sobre la hoja de cernícalo (`rasgos_especies.py`) |
| Vencejo | `pet_vencejo.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Jilguero | `pet_jilguero.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Mosquitero | `pet_mosquitero.png` | repintada de la hoja de referencia (`recolor_species.py`) |
| Mirlo | `pet_mirlo.png` | repintada de la hoja de referencia (`recolor_species.py`) |
| Flamenco | `pet_flamenco.png` | repintada de la hoja de paloma (`recolor_species.py`) |
| Ánade real | `pet_anade.png` | pintada por partes sobre la hoja de referencia, con pico de pato dibujado (`pintar_por_partes.py`) |
| Focha común | `pet_focha.png` | repintada de la hoja de cernícalo (`recolor_species.py`) |
| Gaviota reidora | `pet_gaviota.png` | pintada sobre la hoja de la paloma blanca, con las alas marcadas a mano (`gaviota.py`) |
| Chotacabras | `pet_chotacabras.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Cárabo común | `pet_carabo.png` | repintada de la hoja de mochuelo (`recolor_species.py`) |
| Garza bueyera | `pet_garza.png` | repintada y reformada de la hoja del martín pescador (`garza_bueyera.py`) |

**Todas tienen la misma disposición** (la de la hoja de referencia, descrita abajo), así que las
animaciones valen para todas. En el código: `BirdSheet` (rejilla y hoja de referencia),
`BirdAnimation` (las animaciones) y `PetSpecies.sheet` (la hoja de cada especie), en
`shared_features/pet_species/presentation/PetSpeciesCatalog.kt`.

Los pájaros pequeños (mito, curruca, petirrojo, estrilda, jilguero, mosquitero, lavandera y
golondrina) se dibujan a 0,8 del tamaño de los demás (`PetSpecies.spriteScale`; el polluelo, a 0,6).
El mito ya está a 0,8 dentro de su hoja (para que le quepa la cola larga), así que se dibuja a 1.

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
de referencia porque ya tiene el pico y las patas naranjas; la focha, del cernícalo, cuyo pico
amarillo pasa a blanco). La silueta no cambia: el flamenco tiene la de su base. Repintar solo
sirve si la especie se parece de color a la base; si tiene marcas propias (capucha, franjas,
antifaz...), mejor pintarla por partes (`rasgos_especies.py`, abajo).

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

### Especies pintadas por partes (`tools/bird_sprites/rasgos_especies.py`)

Para especies con marcas propias que un repintado por colores no saca (hoy solo la estrilda
común), la herramienta pinta cada **parte del cuerpo** de la hoja del
**cernícalo** por separado y coloca las marcas según dónde están los ojos y el pico en cada
casilla:

1. **Partes.** En una copia suavizada (mediana de 7 px) de la hoja, cada píxel va a la clase de
   su color más parecido: gris (cabeza, cola y plumas de vuelo), rojizo (espalda y alas), crema
   (vientre), amarillo (pico, anillo del ojo y patas), oscuro y blanco (ojos). Las máscaras se
   difuminan un poco para que los bordes no tengan dientes.
2. **Geometría de cada casilla.** Caja del pájaro, ojos (lo oscuro y blanco grande de arriba),
   pico (lo amarillo grande de arriba) y vista (perfil mirando a la izquierda, frente o
   espaldas, según la fila; dormido, por casilla). De ahí salen la **cabeza** (un círculo junto a
   los ojos; dormido, los dos tercios de arriba) y el **cuerpo** (centro y radio de lo rojizo y
   crema). Las **puntas** son lo gris lejos del cuerpo (cola y plumas de vuelo; de espaldas,
   también lo de abajo). Las marcas de la cara usan coordenadas relativas a cada ojo.
3. **Pintado.** Cada parte toma su color conservando el sombreado de la base (brillo suavizado) y
   algo del detalle fino; bajando ese detalle se borran las motas del cernícalo. Los ojos no se
   tocan.

- **Estrilda común**: parda con barrado fino ondulado, antifaz rojo del pico a detrás del ojo,
  pico rojo, garganta blanquecina, vientre rosado con una mancha roja y cola parda oscura.

```bash
python3 tools/bird_sprites/rasgos_especies.py              # todas
python3 tools/bird_sprites/rasgos_especies.py estrilda     # solo esa
PREVIEW=/tmp/prev python3 tools/bird_sprites/rasgos_especies.py   # y una vista previa por especie
```

### Gaviota reidora (`tools/bird_sprites/gaviota.py`)

Sale de la hoja de la **paloma blanca**, que es el mismo modelo que el cuervo y la urraca: el ala se separa
bien del cuerpo en los ocho frames de vuelo (arriba en 0 y 4, abajo en 2 y 6) y el pico de frente es un cono
limpio, ya rojo. Antes salía del martín pescador, que tenía el ala pegada a la cabeza en el frame 4, ninguna en el 0 y
el pico de frente a trozos. Se le pinta la capucha marrón chocolate (con el moño), el lomo y las alas gris
perla con las puntas negras, y el pico (de perfil, 1,32 veces más largo) y las patas de un rojo más oscuro.

Como en la paloma todo es blanco, las alas no se encuentran por color: van **marcadas a mano**, con un polígono
por pose (`WINGS`, `FRONT_BACK`, `SLEEP_SIDES`), colocado según el ojo (perfil) o la caja del pájaro (frente y espaldas).
Si se rehace la hoja de la paloma, hay que revisarlos.

```bash
python3 tools/bird_sprites/gaviota.py              # o con una ruta de salida, para probar
```

### Especies pintadas por partes sobre su mejor base (`tools/bird_sprites/pintar_por_partes.py`)

Como `rasgos_especies.py`, pero cada especie parte de la hoja **de forma más parecida** (no siempre
del cernícalo, que hacía a todas rechonchas y con pico ganchudo) y busca en ella las partes según
cómo es esa base. Cada parte toma su color conservando el sombreado de la base.

- **Curruca cabecinegra**, sobre la **lavandera**: capucha negra hasta algo por debajo del ojo,
  anillo rojo alrededor del ojo, garganta blanca (el babero de la lavandera), espalda gris pizarra,
  alas pardo grisáceas, vientre blanquecino y cola negruzca con los bordes blancos. Los ojos son los
  discos negros rodeados casi del todo de blanco (lo negro de la capucha y del babero toca poco blanco).
- **Mito**, sobre el **pájaro de referencia** (la bola de plumón): cabeza blanca con una franja
  negra ancha por encima del ojo hasta la espalda, espalda negra, hombros y flancos rosados, alas
  negruzcas, pico y patas negros y **cola muy larga**: de perfil se estira × 2,6 a lo largo de su eje
  (sin engordarla), girada un poco hacia arriba y sin salirse de la casilla. Para que quepa, el
  pájaro se dibuja a 0,8 en su casilla y, de perfil, 14 px a la izquierda (`ref_fit`).
- **Ánade real** (macho), sobre el **pájaro de referencia**: cabeza verde botella, collar blanco,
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
python3 tools/bird_sprites/pintar_por_partes.py mito         # solo esa
PREVIEW=/tmp/prev python3 tools/bird_sprites/pintar_por_partes.py   # y una vista previa por especie
```

### La garza bueyera (`tools/bird_sprites/garza_bueyera.py`)

La garza es larga y estilizada: no basta con repintar. Se parte del **martín pescador** (ya tiene
el pico largo de daga) y la herramienta, además de repintarlo de blanco:

- **Pico amarillo.** En el martín pescador el pico y las pupilas son del mismo negro, así que el
  pico se busca por posición: los ojos son lo oscuro "gordo" (a 4,5 px o más del borde) o los
  brillos rodeados de pupila, en la mitad de arriba del pájaro y como mucho dos por casilla. De
  perfil (mira a la izquierda), el pico es lo oscuro sin color alargado más a la izquierda; de
  frente, lo oscuro sin color centrado entre los ojos. De espaldas no se ve.
- **Patas amarillas**: lo naranja fino de la franja de abajo que llega al suelo.
- **Forma**: en cada casilla el pájaro se estrecha (× 0,86) y se alarga (× 1,12), y en las vistas
  de pie y de vuelo de perfil (filas 0 a 3) las patas se estiran × 3,2. Lo más bajo del pájaro se
  queda donde estaba; si no cabe en la casilla, se encoge entero.

```bash
python3 tools/bird_sprites/garza_bueyera.py
```
