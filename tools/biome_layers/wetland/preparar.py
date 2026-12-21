# Prepara las fuentes del humedal (ver ../pintura.py): original.jpg tal cual (el agua queda a la
# izquierda, al otro lado del lago de la pradera). Sin cielo (se usa el común) y con la máscara
# del viento del fondo: los canales y charcas (agua) y los juncos y la hierba alta (verde), que
# ondean menos que la hierba del suelo y se apagan al llegar a su borde para que no haya corte.
#
# Uso: python3 preparar.py   (y luego biome_layers.py <drawable> wetland)
import os
import sys
import numpy as np

here = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.dirname(here))
from pintura import cargar, canales, color_de_cielo, unido_arriba, huecos_de_cielo, opacidad, guardar_fuentes, guardar_viento

# Horizonte (las colinas lejanas): por debajo ya no hay cielo.
HORIZON = 318
# Lo más alto de las colinas lejanas.
HILLS_TOP = 296
# Franja de los juncos (filas) y cuántas filas antes de la línea del suelo dejan de moverse.
REEDS = (380, 600)
REED_FADE = 70
GROUND_LINE = 582

a = cargar(here)
R, G, B, luma, y, x = canales(a)

blue_min = np.where(y < 200, 150, np.where(y < 275, 180, 205))
color = color_de_cielo(a, HORIZON, blue_min)
sky = unido_arriba(color) | huecos_de_cielo(a, color)
# Por encima de las colinas lejanas solo hay cielo (quita la base gris de alguna nube).
sky |= y < HILLS_TOP
alpha = opacidad(sky)
guardar_fuentes(here, a, alpha)

# Agua: los canales reflejan el cielo (gris azulado claro).
water = (y > HORIZON + 8) & (y < 600) & (B >= R + 8) & (B >= G - 8) & (luma > 95)
reeds = (y > REEDS[0]) & (y < REEDS[1]) & ~water & (G > B + 15)
reeds = reeds * np.clip((GROUND_LINE - y) / REED_FADE, 0, 1)
guardar_viento(here, np.zeros_like(water), water, reeds)
print(f"cielo {sky.mean():.1%}, agua {water.mean():.1%}, juncos {(reeds > 0).mean():.1%}")
