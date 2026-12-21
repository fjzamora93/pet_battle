# Prepara las fuentes del bosque (ver ../pintura.py): original.jpg tal cual. Sin cielo (se usa el
# común: el claro de arriba y los huecos entre las hojas) y con la máscara del viento del fondo:
# todo el bosque por encima del suelo se mece, más cuanto más alto.
#
# Uso: python3 preparar.py   (y luego biome_layers.py <drawable> woodland)
import os
import sys
import numpy as np

here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(here))
from pintura import cargar, canales, color_de_cielo, unido_arriba, huecos_de_cielo, opacidad, guardar_fuentes, guardar_viento

# Por debajo de esta fila ya no se ve cielo (el fondo del bosque).
HORIZON = 270
# Base de los árboles (x -> y): el suelo del bosque, por debajo no se mueve nada.
TREE_BASE = [(0, 565), (640, 575), (1284, 575)]

a = cargar(here)
R, G, B, luma, y, x = canales(a)
w = a.shape[1]

color = color_de_cielo(a, HORIZON, 150)
sky = unido_arriba(color) | huecos_de_cielo(a, color)
alpha = opacidad(sky)
guardar_fuentes(here, a, alpha)

base = np.interp(np.arange(w), *zip(*TREE_BASE))[None, :]
trees = y < base
guardar_viento(here, trees, np.zeros_like(trees))
print(f"cielo {sky.mean():.1%}, árboles {trees.mean():.1%}")
