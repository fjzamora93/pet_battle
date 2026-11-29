# Escenarios generados con IA (Forge)

Última actualización: 2026-11-28.

Cómo generar las pantallas de un mapa con fondos pre-renderizados y cámara fija (estilo de
juego de finales de los 90) con el generador local **Forge**, de forma que encajen entre sí:
sales por un borde de una pantalla y entras por el borde contrario de la siguiente.

Arrancar Forge: `~/ai-images/arrancar.sh`. Se abre en http://127.0.0.1:7860 y la terminal
tiene que seguir abierta mientras se usa. La guía general de uso está en
`~/Documents/Generador de imagenes IA - Guia.md`.

---

## 1. Antes de generar: dibuja el mapa en papel

Decide cuántas pantallas tiene la zona y por qué bordes sale el camino en cada una.
Ejemplo de bosque de 5 pantallas:

```
            [3 Claro del lago]
                   |
[1 Entrada] — [2 Cruce de caminos] — [4 Árbol gigante]
                   |
            [5 Túnel de raíces]
```

| Pantalla | El camino sale por |
|---|---|
| 1 Entrada | abajo, derecha |
| 2 Cruce | izquierda, derecha, arriba, abajo |
| 3 Claro del lago | abajo |
| 4 Árbol gigante | izquierda |
| 5 Túnel de raíces | arriba |

Regla: si la pantalla A sale por la **derecha**, la pantalla B tiene que entrar por la
**izquierda**, más o menos a la misma altura.

---

## 2. Lo que hay que copiar y pegar

En la pestaña **txt2img** (o en **img2img → Sketch**, ver el punto 3):

### Prompt = bloque de estilo + bloque de la pantalla

Copia primero el bloque de estilo, que es siempre el mismo, y justo detrás, separado por una
coma, el bloque de la pantalla que quieras generar.

**Bloque de estilo (siempre igual):**

```
isometric video game background, high-angle three-quarter view from above, fixed camera, pre-rendered 3D CGI scenery, late 1990s PlayStation RPG, 3D render, rounded stylized shapes, chunky trees with soft round foliage, smooth plastic-like surfaces, bright saturated greens and warm earthy browns, soft low-resolution CG render, smooth gouraud shading, simple textures, soft ambient lighting, full-screen scene filling the whole frame, empty scene with no characters
```

Qué hace cada parte:

- `isometric ... high-angle three-quarter view from above, fixed camera`: cámara fija en picado
  de tres cuartos, con sensación isométrica.
- `pre-rendered 3D CGI scenery, late 1990s PlayStation RPG, 3D render`: aspecto de fondo
  renderizado en 3D de la época, no de dibujo.
- `rounded stylized shapes, chunky trees ..., smooth plastic-like surfaces`: naturaleza de
  formas redondeadas y algo de juguete.
- `bright saturated greens and warm earthy browns`: la paleta de colores.
- `soft low-resolution CG render, smooth gouraud shading, simple textures`: el acabado suave y
  sencillo de los renders de entonces.
- `full-screen scene filling the whole frame`: evita que salga una "islita" flotando.

Estilo de referencia: los fondos pre-renderizados de los RPG de PlayStation 1 de finales de
los 90, con cámara fija en picado (por ejemplo, *Digimon World 1*). El nombre del juego no se
pone en el prompt: el modelo apenas lo conoce y buscamos escenarios propios, no copiar sus
mapas.

**Bloques de cada pantalla (elige uno):**

1 — Entrada:
```
forest edge, wooden gate made of logs, dirt path entering from the bottom edge and leaving through the right edge, meadow flowers, tall old trees framing the sides
```

2 — Cruce de caminos:
```
dense ancient forest, dirt path crossing the scene from the left edge to the right edge, a second path going from the bottom edge to the top edge, giant mossy tree roots, ferns, small wooden signpost at the crossroads
```

3 — Claro del lago:
```
small clear pond in a forest clearing, stepping stones, lily pads, reeds, dirt path entering from the bottom edge, tall trees surrounding the clearing
```

4 — Árbol gigante:
```
enormous hollow ancient tree in the center with a doorway in its trunk, glowing mushrooms, moss, dirt path entering from the left edge and ending at the tree
```

5 — Túnel de raíces:
```
dark tunnel formed by huge twisted tree roots, fireflies, dim light, dirt path entering from the top edge
```

Ejemplo completo de lo que queda en la casilla Prompt para la pantalla 1:

```
isometric video game background, high-angle three-quarter view from above, fixed camera, pre-rendered 3D CGI scenery, late 1990s PlayStation RPG, 3D render, rounded stylized shapes, chunky trees with soft round foliage, smooth plastic-like surfaces, bright saturated greens and warm earthy browns, soft low-resolution CG render, smooth gouraud shading, simple textures, soft ambient lighting, full-screen scene filling the whole frame, empty scene with no characters, forest edge, wooden gate made of logs, dirt path entering from the bottom edge and leaving through the right edge, meadow flowers, tall old trees framing the sides
```

### Negative prompt (siempre igual)

```
cartoon, comic, line art, ink outlines, black outlines, cel shading, 2D illustration, drawing, floating island, diorama, white background, isolated on background, cutaway, miniature, tilt-shift, grid, tiles, pixel art, characters, people, animals, creatures, text, letters, UI, HUD, watermark, frame, border, photo, photorealistic, modern, low quality, fisheye
```

- La primera parte (`cartoon ... drawing`) impide que salga como dibujo animado 2D con
  contornos negros: sin ella, el prompt anterior da ese resultado.
- La segunda (`floating island ... tiles`) frena el defecto típico de la palabra "isometric",
  que hace que el modelo dibuje un diorama flotando sobre fondo blanco.

### Ajustes

| Ajuste | Valor |
|---|---|
| Checkpoint | `sd_xl_base_1.0` (el mismo para todas las pantallas) |
| Width × Height | **1152 × 896** (4:3) |
| Sampling method | DPM++ 2M, scheduler Karras |
| Sampling steps | 30 |
| CFG Scale | 6 |
| Batch count | 4 (genera 4 variantes y quédate con la mejor) |
| Seed | -1 al principio; cuando salga una que te guste, apunta su número y reutilízalo |

---

## 3. Controlar por dónde va el camino: boceto en img2img → Sketch

Solo con el prompt, la IA no siempre coloca el camino donde le dices. Para que las pantallas
encajen de verdad, dibuja tú la forma:

1. Abre la pestaña **img2img** y dentro la subpestaña **Sketch**.
2. Carga un lienzo blanco de 1152×896 (o haz el boceto en cualquier editor y súbelo).
3. Pinta manchas planas, sin detalle:
   - **marrón**: el camino, llegando hasta los bordes por donde sale (según la tabla del punto 1);
   - **verde oscuro**: masas de árboles;
   - **verde claro**: hierba o claros;
   - **azul**: agua;
   - **gris**: rocas.
4. Pega el mismo Prompt y Negative prompt del punto 2.
5. **Resize to** 1152 × 896 y **Denoising strength 0,65–0,75**:
   - con 0,6 se parece mucho al boceto, pero queda más "plano";
   - con 0,8 queda más bonito, pero puede mover el camino.
6. Generate.

Truco para que encajen: guarda los bocetos. Cuando hagas la pantalla vecina, copia la
posición exacta del camino en el borde que comparten.

---

## 4. Limitaciones conocidas

- A veces aparece algún animal, letrero con letras o el camino deformado: genera 4 variantes
  y elige la mejor.
- En las pruebas, más o menos 1 de cada 4 imágenes baja la cámara y sale a ras de suelo en vez
  de en picado: descártala.
- Los colores salen algo más apagados que en los juegos de referencia; si quieres más
  saturación, añade al final del prompt `(vivid colors:1.3)`.
- La perspectiva no sale idéntica entre pantallas. Para fijar la cámara exacta haría falta
  **ControlNet** (viene integrado en Forge, pero sus modelos se descargan aparte; todavía no
  están instalados).
- No uses nombres de juegos existentes en el prompt: el modelo base apenas los conoce y
  además buscamos escenarios propios.
- Cada pantalla necesita después una **máscara de colisión** (por dónde se puede andar), que
  se pinta a mano encima de la imagen.

---

## 5. Dónde quedan las imágenes

```
~/ai-images/forge/outputs/txt2img-images/<fecha>/
~/ai-images/forge/outputs/img2img-images/<fecha>/
```

Cada PNG guarda el prompt, la seed y los ajustes usados. Arrastrándolo a la pestaña
**PNG Info** de Forge se recuperan, y con **Send to txt2img** se vuelve a cargar todo.
