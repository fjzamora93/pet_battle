# Sprites de los pájaros

Última actualización: 2026-11-29.

## El pájaro de referencia

De momento **todas las mascotas se dibujan con el mismo modelo**, el pájaro azul de
`composeApp/src/commonMain/composeResources/drawable/pet_reference.png`, sea cual sea su especie
(en el bioma, el modo cuidado, la exploración, la defensa y las fichas). La especie sigue
contando para las reglas (dieta, bioma, combate, cría); solo cambia el dibujo. El polluelo se
dibuja con el mismo pájaro, más pequeño (`spriteScale`, 0,6).

En el código: `BirdSheet` (la hoja) y `BirdAnimation` (las animaciones), en
`shared_features/pet_species/presentation/PetSpeciesCatalog.kt`. `PetSpecies.sheet` devuelve la
misma hoja para todas: para volver a tener un dibujo por especie bastaría con cambiarlo ahí.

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
El test `BirdSheetsTest` comprueba que la hoja mide lo esperado y que hay dibujo en todas las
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

### Fuentes anteriores

`referencia/fuente_meshy.png` (8 direcciones sobre fondo blanco, con rótulos) y
`fuente_meshy_4direcciones.png` se montaban con `reference_sheet.py` (quitando el fondo blanco
y ampliando ×4 con Real-ESRGAN mediante `upscale.py`). Ya no se usan, pero `reference_sheet.py`
sigue haciendo falta: el nuevo montaje reutiliza sus funciones de separar y colocar pájaros.

## Hojas antiguas (sin usar)

Las hojas por especie (`pet_<especie>.png`, de 8 o 12 columnas con frames de 256 px),
`pet_care_bird_1.png` y sus herramientas (`build_grid.py`, `split_sheet.py`, `care_sheet.py`,
`extract_frames.py` y las carpetas de cada especie en `tools/bird_sprites/`) siguen en el
proyecto pero el juego ya no las usa.
