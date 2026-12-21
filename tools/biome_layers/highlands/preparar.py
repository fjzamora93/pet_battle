# Prepara las fuentes del altiplano (ver ../pintura.py): original.jpg tal cual. Aquí el cielo no se
# puede separar por color, porque la nieve de las cumbres (y su sombra azulada) se confunde con
# las nubes y el cielo; se quita todo lo que queda por encima de la silueta de las montañas
# (SKYLINE, trazada a mano y afinada columna a columna buscando el borde más marcado cerca).
# Máscara del viento del fondo: la hierba de la ladera de la derecha (verde, apagándose al llegar
# a la línea del suelo). El río no: casi todo queda por debajo de la línea, en el terreno.
#
# Uso: python3 preparar.py   (y luego biome_layers.py <drawable> highlands)
import os
import sys
import numpy as np

here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(here))
from pintura import cargar, canales, opacidad, guardar_fuentes, guardar_viento

# Silueta aproximada de las montañas contra el cielo (x -> y).
SKYLINE = [
    (0, 140), (40, 160), (70, 185), (100, 203), (135, 211), (152, 201), (170, 195), (182, 185), (190, 178), (215, 158),
    (250, 155), (290, 140), (305, 132), (330, 140), (360, 157), (390, 195), (410, 205),
    (435, 215), (455, 222), (475, 216), (496, 209), (507, 214), (542, 204), (565, 235), (590, 268),
    (620, 285), (660, 287), (720, 277), (780, 270), (845, 260), (875, 265), (900, 255),
    (940, 242), (970, 242), (1027, 205), (1090, 240), (1120, 265), (1140, 265), (1175, 245),
    (1215, 265), (1270, 275), (1284, 278),
]
# Cuánto se puede apartar el borde de verdad de la silueta trazada (px).
SNAP = 14
# Franja de la ladera con hierba (filas) y cuántas filas antes de la línea del suelo deja de
# moverse lo de detrás (para que no haya corte con el terreno).
SLOPE = (420, 600)
FADE = 70
GROUND_LINE = 582

a = cargar(here)
R, G, B, luma, y, x = canales(a)
h, w = luma.shape

# Afinar la silueta: en cada columna, el salto de claridad más fuerte cerca de la trazada
# (media de unas filas por encima contra unas por debajo), y luego suavizada.
rough = np.interp(np.arange(w), *zip(*SKYLINE))
edge = np.zeros(w)
for cx in range(w):
    col = np.abs(a[:, cx, :]).astype(float)
    best, best_y = -1.0, rough[cx]
    for cy in range(max(4, int(rough[cx]) - SNAP), min(h - 4, int(rough[cx]) + SNAP)):
        jump = np.abs(col[cy - 4:cy].mean(axis=0) - col[cy:cy + 4].mean(axis=0)).sum()
        if jump > best:
            best, best_y = jump, cy
    edge[cx] = best_y
# Mediana corrida: quita saltos sueltos de una columna.
k = 3
padded = np.pad(edge, k, mode="edge")
edge = np.array([np.median(padded[i:i + 2 * k + 1]) for i in range(w)])
# Segunda pasada: si el borde quedó sobre un trozo de cielo, baja mientras el color siga siendo
# el del cielo de justo encima.
for cx in range(w):
    e = int(edge[cx])
    ref = a[max(0, e - 6), cx].astype(float)
    steps = 0
    while steps < 14 and np.abs(a[e, cx] - ref).sum() < 30:
        e += 1
        steps += 1
    edge[cx] = e
# Tercera pasada (pinchos de una o dos columnas que se quedaron en el borde de una nube): mientras
# el píxel del borde tenga el color del cielo de una columna vecina a esa misma altura, es cielo.
for _ in range(2):
    for cx in range(3, w - 3):
        e = int(edge[cx])
        while e < h - 1:
            sides = [cx + d for d in (-3, 3) if e < edge[cx + d]]
            if not any(np.abs(a[e, cx] - a[e, sx]).sum() < 40 for sx in sides):
                break
            e += 1
        edge[cx] = e
# Y los hilos de una o dos columnas que queden: no más altos que sus vecinas a 3 px.
for d in (1, 2, 3):
    lower = np.minimum(np.roll(edge, d), np.roll(edge, -d))
    edge = np.maximum(edge, np.where(lower - edge > 3, lower, edge))
sky = y < edge[None, :]
alpha = opacidad(sky)
guardar_fuentes(here, a, alpha)

fade = np.clip((GROUND_LINE - y) / FADE, 0, 1)
slope = (y > SLOPE[0]) & (y < SLOPE[1]) & (x > 760) & (G > R + 15) & (G > B + 10)
guardar_viento(here, np.zeros_like(sky), np.zeros_like(sky), slope * fade)
print(f"cielo {sky.mean():.1%}, ladera {slope.mean():.1%}")
