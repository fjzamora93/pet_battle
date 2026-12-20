# Sprites de los pájaros

Última actualización: 2026-12-20.

## Una hoja por especie

Cada especie se dibuja con su hoja (en el bioma, el reloj, la exploración, la defensa y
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
| Mito | `pet_mito.png` | repintada de la hoja de lavandera (`recolor_species.py`) |
| Curruca | `pet_curruca.png` | repintada de la hoja de urraca (`recolor_species.py`) |
| Petirrojo | `pet_petirrojo.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Estrilda común | `pet_estrilda.png` | repintada de la hoja de referencia (`recolor_species.py`) |
| Vencejo | `pet_vencejo.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Jilguero | `pet_jilguero.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Mosquitero | `pet_mosquitero.png` | repintada de la hoja de referencia (`recolor_species.py`) |
| Mirlo | `pet_mirlo.png` | repintada de la hoja de referencia (`recolor_species.py`) |
| Flamenco | `pet_flamenco.png` | repintada de la hoja de paloma (`recolor_species.py`) |
| Pato mandarín | `pet_mandarin.png` | repintada de la hoja de arrendajo (`recolor_species.py`) |
| Focha común | `pet_focha.png` | repintada de la hoja de cernícalo (`recolor_species.py`) |
| Gaviota reidora | `pet_gaviota.png` | repintada de la hoja de lavandera (`recolor_species.py`) |
| Chotacabras | `pet_chotacabras.png` | repintada de la hoja de golondrina (`recolor_species.py`) |
| Cárabo común | `pet_carabo.png` | repintada de la hoja de mochuelo (`recolor_species.py`) |
| Garza bueyera | `pet_garza.png` | repintada y reformada de la hoja del martín pescador (`garza_bueyera.py`) |

**Todas tienen la misma disposición** (la de la hoja de referencia, descrita abajo), así que las
animaciones valen para todas. En el código: `BirdSheet` (rejilla y hoja de referencia),
`BirdAnimation` (las animaciones) y `PetSpecies.sheet` (la hoja de cada especie), en
`shared_features/pet_species/presentation/PetSpeciesCatalog.kt`.

Los pájaros pequeños (mito, curruca, petirrojo, estrilda, jilguero, mosquitero, lavandera y
golondrina) se dibujan a 0,8 del tamaño de los demás (`PetSpecies.spriteScale`; el polluelo, a 0,6).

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
| `Idle` | 3: 1 (fijo) | — | frente | De pie, despierta (bioma, cuidado, defensa, fichas). Un solo frame: todos los de pie de la fuente mueven las patas, y quieta no debe moverlas (el juego ya le añade la respiración) |
| `FlyLeft` / `FlyRight` | 0: 0-7 | 0,5 s | izq. | Volando de lado (bioma, cuidado, exploración); a la derecha, reflejada |
| `FlyFront` | 6: 0,1,2,1 | 0,4 s | frente | Exploración: hacia abajo (y quieta en el aire); patas recogidas, como de perfil |
| `FlyBack` | 7: 0,1,2,3 | 0,4 s | espaldas | Exploración: hacia arriba; patas recogidas |
| `FlyDownLeft` / `FlyDownRight` / `FlyUp` | 0: 0-7 | 0,5 s | izq. | Exploración: diagonales (el perfil, mirando hacia donde va) |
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

## Hojas antiguas (sin usar)

`pet_care_bird_1.png`, `pet_vanilla_chick.png` y las herramientas de las hojas por especie
anteriores (de 8 o 12 columnas con frames de 256 px: `build_grid.py`, `split_sheet.py`,
`care_sheet.py`, `extract_frames.py` y lo que hay en las carpetas de cada especie en
`tools/bird_sprites/` aparte de `fuente_meshy_negro.png`) siguen en el proyecto pero el juego ya
no las usa. Las hojas de las especies retiradas se han borrado.

### Especies repintadas (`tools/bird_sprites/recolor_species.py`)

Sin una fuente de Meshy nueva, una especie puede salir de **repintar la hoja de otra**: hereda su
silueta, sus animaciones y su sombreado, y solo cambian los colores. Por eso se elige como base
la especie de forma más parecida (el alcaudón, del abejaruco por su antifaz; el mirlo, del pájaro
de referencia porque ya tiene el pico y las patas naranjas; la focha, del cernícalo, cuyo pico
amarillo pasa a blanco). La silueta no cambia: el flamenco, el pato y la gaviota tienen la de su
base.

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
