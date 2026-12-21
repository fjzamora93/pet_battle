# Prepara las fuentes de la costa (ver ../pintura.py): original.jpg volteada en horizontal, para
# que el mar quede a la izquierda y no en el mismo lado que el lago de la pradera. Sin cielo (se
# usa el común) y con la máscara del viento del fondo: los pinos de la derecha y el mar.
#
# Uso: python3 preparar.py   (y luego biome_layers.py <drawable> coast)
import os
import sys
import numpy as np

here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(here))
from pintura import cargar, canales, color_de_cielo, unido_arriba, huecos_de_cielo, opacidad, guardar_fuentes, guardar_viento

# Línea del horizonte del mar: por debajo ya no hay cielo.
SEA_HORIZON = 314
# Base de los árboles (x -> y): por debajo no se mueven. A la izquierda de TREES_LEFT solo hay
# mar, playa y colinas lejanas, que no se mecen.
TREE_BASE = [(480, 555), (700, 545), (950, 520), (1150, 500), (1284, 490)]
TREES_LEFT = 515
# Delante de las colinas lejanas (claras) solo cuenta lo oscuro: el pino pequeño.
HILLS = (TREES_LEFT, 720, 255, 345)  # x0, x1, y0, y1

a = cargar(here, flip=True)
R, G, B, luma, y, x = canales(a)
w = a.shape[1]

blue_min = np.where(y < 200, 150, np.where(y < 275, 180, 205))
color = color_de_cielo(a, SEA_HORIZON, blue_min)
sky = unido_arriba(color) | huecos_de_cielo(a, color)
# Arriba a la izquierda solo hay cielo (quita un par de pájaros lejanos pintados).
sky |= (y < 265) & (x < 600)
alpha = opacidad(sky)
guardar_fuentes(here, a, alpha)

base = np.interp(np.arange(w), *zip(*TREE_BASE))[None, :]
trees = (y < base) & (x >= TREES_LEFT) & ((alpha < 0.5) | (G >= B - 5) | (luma < 80))
x0, x1, y0, y1 = HILLS
trees &= ~((x < x1) & (y >= y0) & (y < y1)) | (luma < 100)
# Ni la arena de la playa ni las rocas claras de la orilla.
trees &= ~((alpha > 0.5) & (R > 150) & (R > B + 15))
water = (y >= SEA_HORIZON) & (y < 600) & (x < 560) & (B > R + 50) & (B > 150)
guardar_viento(here, trees, water)
print(f"cielo {sky.mean():.1%}, árboles {trees.mean():.1%}, mar {water.mean():.1%}")
