# Utilidades para preparar un bioma a partir de una sola pintura (costa, bosque, humedal): cada
# bioma tiene su preparar.py, que la usa así:
#   1. cargar(...)        original.jpg, volteada si hace falta y a 1284 x 832.
#   2. cielo(...)         máscara del cielo a quitar (se usa el cielo común).
#   3. guardar_fuentes()  fondo.png: la pintura sin cielo (sin primer_plano.png: el terreno sale
#                         del propio fondo). Por debajo de la línea del suelo ya es suelo continuo,
#                         y el corte no se ve porque debajo está la misma imagen.
#   4. guardar_viento()   viento_fondo.png: rojo = árboles, verde = juncos y hierba alta del
#                         fondo, azul = agua (ver biome_layers.py).
import os
import numpy as np
from PIL import Image, ImageFilter

WIDTH, HEIGHT = 1284, 832


def cargar(here, flip=False):
    """Pintura del bioma (RGB, enteros): original.jpg, volteada si hace falta y a 1284 x 832."""
    img = Image.open(os.path.join(here, "original.jpg")).convert("RGB")
    if flip:
        img = img.transpose(Image.FLIP_LEFT_RIGHT)
    return np.array(img.resize((WIDTH, HEIGHT), Image.LANCZOS)).astype(int)


def canales(a):
    """R, G, B, luminancia y coordenadas (y, x) de cada píxel."""
    R, G, B = a[..., 0], a[..., 1], a[..., 2]
    y, x = np.mgrid[0:a.shape[0], 0:a.shape[1]]
    return R, G, B, 0.3 * R + 0.59 * G + 0.11 * B, y, x


def color_de_cielo(a, horizon, blue_min):
    """
    Píxeles con color de cielo por encima de [horizon]: azul (con al menos [blue_min] de azul, que
    puede variar por fila: el cielo se aclara hacia abajo y así no se confunde con las colinas
    lejanas, de un azul más apagado) o nubes (claras y sin tono cálido).
    """
    R, G, B, _, y, _ = canales(a)
    lo = np.minimum(np.minimum(R, G), B)
    hi = np.maximum(np.maximum(R, G), B)
    color = ((B >= blue_min) & (B > G + 12) & (B > R + 25)) | ((R >= 150) & (B >= R) & (B >= 200)) \
        | ((lo >= 170) & (hi - lo < 70))
    return color & (y < horizon)


def unido_arriba(mask):
    """La parte de [mask] unida al borde de arriba (relleno por vecinos)."""
    region = np.zeros_like(mask)
    region[0] = mask[0]
    while True:
        grown = region.copy()
        grown[1:] |= region[:-1]
        grown[:-1] |= region[1:]
        grown[:, 1:] |= region[:, :-1]
        grown[:, :-1] |= region[:, 1:]
        grown &= mask
        if (grown == region).all():
            return region
        region = grown


def huecos_de_cielo(a, color):
    """Huecos de cielo entre ramas (no unidos al borde): solo el azul limpio, que no sale en los árboles."""
    R, G, B, _, _, _ = canales(a)
    return color & (B > 190) & (B > R + 90) & (B > G + 30)


def opacidad(sky):
    """Opacidad de la pintura sin [sky], con el borde suavizado para que la silueta no quede dentada."""
    alpha = 1 - np.array(Image.fromarray((sky * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.7))) / 255
    alpha[sky & (alpha > 0.5)] = 0
    return alpha


def guardar_fuentes(here, a, alpha):
    painting = Image.fromarray(np.dstack([a, (alpha * 255).round()]).astype(np.uint8))
    painting.save(os.path.join(here, "fondo.png"), optimize=True)


def guardar_viento(here, trees, water, reeds=None):
    out = np.zeros(trees.shape + (3,), np.uint8)
    out[..., 0] = trees * 255
    if reeds is not None:
        out[..., 1] = (np.asarray(reeds, float) * 255).round()
    out[..., 2] = water * 255
    Image.fromarray(out).save(os.path.join(here, "viento_fondo.png"), optimize=True)
