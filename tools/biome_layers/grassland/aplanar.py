# Aplana el suelo de la pradera: en la pintura original (primer_plano_original.png) el prado sube
# en cuesta hacia la izquierda y, a la derecha, por encima de la fila ~690 hay árboles, el pueblo
# y el lago. El suelo de los biomas empieza en GROUND_TOP (el 70 % de la altura), así que la franja
# entre esa línea y el borde del prado de la derecha se rellena con prado: el de la izquierda, a
# casi las mismas filas (casi a la misma distancia de la cámara: misma perspectiva y pincel),
# repetido en copias fundidas entre sí, con un borde de briznas arriba, y fundido con el prado de
# verdad de debajo.
# Lo que queda por encima de la línea (la cuesta, los árboles, el lago) va al fondo.
#
# Uso: python3 aplanar.py   (escribe primer_plano.png en esta carpeta)
import os
import sys
import numpy as np
from PIL import Image

here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(here))
from biome_layers import GROUND_TOP, TUFT_MAX, WIDTH, HEIGHT  # noqa: E402

# Borde de arriba del prado en la pintura original (y por columna), trazado a mano.
MEADOW_EDGE = [(0, 495), (200, 532), (400, 560), (560, 586), (700, 602), (800, 632),
               (950, 655), (1100, 672), (1284, 690)]
# Columnas de la izquierda de donde se copia el prado (sin las hierbas grandes de delante), y
# cuántas filas más abajo: en esas columnas, justo en la línea aún asoman las bases de los árboles.
SOURCE = (260, 560)
SOURCE_DOWN = 40
# Píxeles por debajo del borde del prado en que el relleno se funde con el prado de verdad.
FEATHER = 22.0

# Copias de la fuente a lo largo: se repiten cada PERIOD columnas y cada una se funde con la
# anterior en OVERLAP columnas (sin juntas ni simetrías de espejo).
OVERLAP = 70
# Borde de arriba del relleno: briznas de hasta CREST px por encima de la línea de recorte.
CREST = 22

src = np.array(Image.open(os.path.join(here, "primer_plano_original.png")).convert("RGBA")).astype(float)
out = src.copy()
line = GROUND_TOP * HEIGHT - TUFT_MAX - 4  # el relleno llega por encima de las briznas del terreno
ex, ey = zip(*MEADOW_EDGE)
edge = np.interp(np.arange(WIDTH), ex, ey)
lo, hi = SOURCE
period = (hi - lo) - OVERLAP
rng = np.random.default_rng(7)

# Silueta del borde de arriba: picos de briznas de distinta altura.
crest = np.zeros(WIDTH)
x = 0
while x < WIDTH:
    h = rng.uniform(0.3, 1.0) * CREST
    half = rng.uniform(2.0, 5.0)
    xs = np.arange(max(0, int(x - 2 * half)), min(WIDTH, int(x + 2 * half) + 1))
    crest[xs] = np.maximum(crest[xs], h * np.clip(1 - np.abs(xs - x) / half / 2, 0, 1))
    x += rng.integers(3, 8)
fill_top = line - crest


def meadow(y, x):
    """Prado de la fuente para la fila y, columna x (copias fundidas a lo largo)."""
    sy = min(HEIGHT - 1, y + SOURCE_DOWN)
    if x < lo + period:
        return src[sy, max(lo, x)]
    t = (x - lo) % period
    c = src[sy, lo + t]
    if t >= OVERLAP:
        return c
    w = t / OVERLAP  # al principio de cada copia, aún pesa la anterior
    return c * w + src[sy, lo + t + period] * (1 - w)


for x in range(WIDTH):
    if edge[x] <= line:
        continue  # ahí ya es prado desde antes de la línea
    for y in range(int(fill_top[x]), min(HEIGHT, int(edge[x] + FEATHER) + 1)):
        # Arriba, el borde de la brizna suavizado; abajo, fundido con el prado de verdad.
        top_w = np.clip(y - fill_top[x] + 0.5, 0, 1)
        low_w = np.clip((edge[x] + FEATHER - y) / FEATHER, 0, 1)
        w = top_w * low_w
        m = meadow(y, x)
        base = out[y, x]
        rgb = m[:3] * w + base[:3] * (1 - w) if base[3] > 0 else m[:3]
        out[y, x, :3] = rgb
        out[y, x, 3] = max(base[3], 255 * top_w)

# Algún hueco suelto de la pintura (por donde asomaba el lago) por debajo de la línea: también prado.
for y, x in zip(*np.where(out[int(line):, :, 3] < 250)):
    y += int(line)
    out[y, x] = meadow(y, x)
    out[y, x, 3] = 255

Image.fromarray(out.round().astype(np.uint8)).save(os.path.join(here, "primer_plano.png"), optimize=True)
print("primer_plano.png: prado plano desde la fila", round(GROUND_TOP * HEIGHT))
