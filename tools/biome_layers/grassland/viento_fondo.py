# Saca la máscara de viento del fondo de la pradera (viento_fondo.png): qué se mueve del fondo.
#   rojo = árboles (se mecen); incluye el cielo transparente de alrededor, para que la silueta
#          pueda moverse hacia fuera. biome_layers.py le añade el peso por altura (la base quieta).
#   azul = agua (oleaje y destellos).
# Se puede retocar a mano después: biome_layers.py solo lee el png.
#
# Uso: python3 viento_fondo.py   (y luego biome_layers.py <drawable> grassland)
import os
import numpy as np
from PIL import Image

here = os.path.dirname(os.path.abspath(__file__))

# Base de los árboles (donde empieza el prado, x -> y): por debajo no se mueve nada.
TREE_BASE = [(0, 495), (150, 505), (300, 535), (430, 555), (800, 555)]
# A la izquierda de esta x todo lo que hay por encima de la base es bosque; hasta TREE_RIGHT solo
# lo que tiene color de árbol (oscuro o verde), porque ahí detrás empiezan las montañas.
FOREST_X = 735
TREE_RIGHT = 800
# Por encima de esta fila no hay montañas: el cielo junto al último árbol también cuenta.
MOUNTAINS_TOP = 285

fondo = Image.open(os.path.join(here, "fondo.png")).convert("RGBA")
primer = Image.open(os.path.join(here, "primer_plano.png")).convert("RGBA")
fondo.alpha_composite(primer)
a = np.array(fondo).astype(int)
R, G, B, A = (a[..., i] for i in range(4))
h, w = R.shape
y, x = np.mgrid[0:h, 0:w]

base = np.interp(np.arange(w), *zip(*TREE_BASE))[None, :]
luma = 0.3 * R + 0.59 * G + 0.11 * B
tree_color = (A > 40) & ((G > B + 8) | (luma < 70))
trees = (y < base) & ((x < FOREST_X) | ((x < TREE_RIGHT) & ((y < MOUNTAINS_TOP) | tree_color)))
water = (A > 200) & (B > R + 45) & (G > R + 30) & (y > 455) & (y < 575) & (x > 740)

out = np.zeros((h, w, 3), np.uint8)
out[..., 0] = trees * 255
out[..., 2] = water * 255
Image.fromarray(out).save(os.path.join(here, "viento_fondo.png"), optimize=True)
print(f"árboles {trees.mean():.1%}, agua {water.mean():.1%}")
