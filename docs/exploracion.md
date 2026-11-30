# Modo exploración

Última actualización: 2026-11-30.

**De momento sin acceso:** el modo cuidado, desde donde se entraba (botón "Explorar"), ya no
existe. La pantalla sigue en el código (`ExplorationScreen`, `Screen.Exploration` en `App`) y
falta ponerle un botón en el bioma para volver a usarla.

La mascota seleccionada sale a volar por un mapa grande hecho de **habitaciones**. No está en
el reloj.

## Cómo se juega

- La mascota vuela siempre, con la vista de las **8 direcciones** según hacia dónde va (de
  frente, de espaldas, de perfil y las cuatro diagonales en ¾; la diagonal arriba-izquierda es
  la de arriba-derecha reflejada). El ángulo se mide con la vertical "real" (sin el
  aplastamiento de la vista ¾) y solo cambia de dirección al salirse más de 8° de su sector de
  45°, para que no parpadee entre dos. Quieta 1,5 s, se vuelve hacia la cámara. Se dibuja con
  la hoja de su especie (ver `docs/sprites-de-pajaros.md`). Se mueve:
  - **tocando o arrastrando** hacia donde ir (mientras se mantiene pulsado, el destino sigue
    al dedo o al ratón); tocar a menos de 0,6 unidades de un borde cuenta como querer salir
    por él;
  - con las **flechas o WASD** (escritorio o teclado físico); el teclado manda sobre el toque.
- Velocidad: 4,5 unidades por segundo en horizontal (una habitación mide 16 × 9 unidades: la
  cruza a lo ancho en unos 3,5 s) y **×0,75 en vertical**, porque en la vista cenital en ¾ el
  eje vertical de la pantalla está aplastado (así la velocidad parece la misma en todas las
  direcciones). Acelera y frena suavemente.
- **Tamaño**: el sprite del pájaro mide 1,2 unidades de lado (el pájaro en sí, algo menos):
  pequeño respecto a los árboles y los caminos del mapa.
- **Profundidad**: el pájaro se dibuja algo más pequeño arriba de la pantalla (×0,92, más al
  fondo) y algo más grande abajo (×1,08).
- **Cambio de habitación**: cuando el centro del pájaro cruza un borde y al otro lado hay
  habitación, fundido a negro (0,25 s + 0,25 s) y aparece en la vecina. Si las dos imágenes se
  **solapan** (ver abajo), en el mismo punto del mundo dentro de la nueva; si no, justo al otro
  lado del borde. Siempre a 0,6 unidades como mínimo de cualquier borde. Si no hay habitación,
  el borde hace de pared y sale el aviso "Por aquí aún no hay camino".
- **Altura de vuelo y sombra**: vuela a 1 unidad por encima del relieve (lo más alto del
  suelo en la franja de pantalla que tiene justo debajo) y su sombra cae en la superficie de
  debajo. Al pasar sobre un acantilado la sombra salta al suelo de abajo (más pequeña y clara
  cuanto más lejos cae) y después se va acercando: baja planeando (la altura se ajusta con un
  ritmo de 2 por segundo). Al llegar a una meseta, sube.
- **Aún no hay colisiones**: vuela por encima de árboles, rocas y agua, y siempre se dibuja
  por encima de todo.
- Explorar no cambia (de momento) ninguna necesidad ni da recompensas.

## Habitaciones

Cada habitación es una imagen **16:9** (las actuales, 1536 × 864) que se ve entera, ajustada a
la pantalla (con bandas oscuras si la pantalla no es 16:9). Se colocan en una cuadrícula por
su nombre: `map_<zona>_<x>_<y>.png`, con **x hacia la derecha** e **y hacia abajo**.

Habitaciones actuales del bosque (en cruz alrededor del claro central, donde se empieza):

| | | |
|---|---|---|
| | `forest_1_0`: ruinas y estanque con cascada | |
| `forest_0_1`: campamento con hoguera | **`forest_1_1`**: claro central | `forest_2_1`: río, puente de piedra y molino |
| | `forest_1_2`: caminos entre flores y rocas | |

Las esquinas (p. ej. `forest_2_0`) no existen: desde el norte, el este, el sur o el oeste solo
se puede volver al centro.

### Solapes

Las imágenes vecinas no empiezan donde acaba la otra: son vistas del mismo bosque que se
**solapan** (la franja de abajo del mapa norte es la de arriba del central, la izquierda del
este es la derecha del central...). Por eso cada salida tiene un desplazamiento: el punto
(x, y) del central es el (x + dx, y + dy) de la vecina. Medidos con
`tools/exploration_maps/match_rooms.py` (busca trozos de una imagen en la otra; ida y vuelta
dan lo mismo con el signo cambiado):

| Salida del claro central | dx | dy |
|---|---|---|
| Arriba → norte | −0,29 | +5,06 |
| Derecha → este | −9,62 | 0 |
| Abajo → sur | +0,05 | −7,02 |
| Izquierda → oeste | +8,85 | −0,57 |

Como se entra lejos del borde, al salir por un lado y volver por el contrario no se rebota.
En el oeste el solape varía algo con la altura (la perspectiva no es idéntica): ±0,2.

### Relieve (alturas)

Cada habitación tiene una **imagen de alturas** en `tools/exploration_maps/alturas/<mapa>.png`:
en grises, con el mismo encuadre que el mapa. Cada gris es un nivel (nivel = gris / 28, de 0 a
9) y la altura en el juego es nivel × 0,5 unidades. Se pinta la superficie que se ve en cada
punto: lo alto de una meseta con su nivel y la **pared de un acantilado con el nivel del suelo
de abajo**. Los niveles de ahora (en todos, el suelo del claro central es el 2):

- 0: fondo de barrancos, ríos y pies de los acantilados de abajo.
- 2: el suelo de los caminos (claro central, campamento, puentes, la parte baja del norte).
- 3-4: escaleras y lo alto de las rocas del fondo.
- 6: la meseta de las ruinas del norte.

Las actuales son un **borrador**: se generaron a partir de polígonos trazados a ojo
(`alturas/borrador.json`) y conviene retocarlas a mano en cualquier editor. Después:

```bash
python3 tools/exploration_maps/build_heights.py build
```

genera la rejilla del juego (32 × 18 celdas de 0,5 unidades,
`features/exploration/domain/maps/ForestHeights.kt`) y guarda `alturas/<mapa>_vista.png`, el
mapa con los niveles coloreados y numerados encima para revisarlos. (`build_heights.py draft`
vuelve a generar las imágenes desde los polígonos y **sobrescribe** los retoques.)

### Añadir una habitación

1. Copia la imagen a `composeApp/src/commonMain/composeResources/drawable/` con su nombre
   (`map_forest_<x>_<y>.png`).
2. Añade su línea en `forestRooms` (`features/exploration/presentation/ExplorationRooms.kt`):
   `RoomCoord(2, 0) to Res.drawable.map_forest_2_0,`. Queda conectada sola con las que tenga
   al lado.
3. Si se solapa con una vecina, mide el desplazamiento y añádelo a `forestOverlaps`:
   `python3 tools/exploration_maps/match_rooms.py ORIGEN.png DESTINO.png BORDE`.
4. Pinta su imagen de alturas en `tools/exploration_maps/alturas/` y ejecuta
   `build_heights.py build` (sin ella, la habitación es llana).

## Código

- `features/exploration/domain/ExplorationWorld.kt`: la cuadrícula de habitaciones, sus
  vecinas y sus solapes.
- `features/exploration/domain/HeightGrid.kt`: el relieve de una habitación; los datos, en
  `domain/maps/ForestHeights.kt` (generado).
- `features/exploration/presentation/game/ExplorationGame.kt`: vuelo, bordes, fundido, altura
  y sombra (valores de esta página en su `companion object`).
- `features/exploration/presentation/ExplorationScreen.kt`: dibujo, toque y teclado.
- `features/exploration/presentation/ExplorationRooms.kt`: las habitaciones del bosque.
