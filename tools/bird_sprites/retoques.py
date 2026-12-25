"""Últimos retoques de algunas hojas ya pintadas: restos y huecos que dejó el recoloreado. No cambia la forma.

- **lavandera** y **martín pescador**: fuera los trozos sueltos de la casilla de al lado (LEFTOVERS).

Se puede volver a lanzar: compara con la hoja de la que sale cada una.

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/retoques.py              # todas
    python3 tools/bird_sprites/retoques.py lavandera    # solo esas
    OUT=dir python3 tools/bird_sprites/retoques.py      # a otra carpeta, para probar
Ver docs/sprites-de-pajaros.md.
"""
import os
import sys

import cv2
import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from completar_vuelo import over, poly, smoothstep  # noqa: E402
from pintura import blur, lab_of, view_of  # noqa: E402
from recolor_species import CELL, DRAWABLE  # noqa: E402

X, Y = np.meshgrid(np.arange(CELL, dtype=np.float32), np.arange(CELL, dtype=np.float32))


def load(name):
    return np.array(Image.open(os.path.join(DRAWABLE, f'pet_{name}.png')).convert('RGBA'))


def cells(sheet):
    """Las casillas con pájaro: (fila, columna, trozo)."""
    for r in range(sheet.shape[0] // CELL):
        for c in range(sheet.shape[1] // CELL):
            sl = (slice(r * CELL, (r + 1) * CELL), slice(c * CELL, (c + 1) * CELL))
            if (sheet[sl][..., 3] > 100).any():
                yield r, c, sl


def eyes_of(cell, r, c):
    """Los ojos abiertos de la paloma o el cernícalo (el mismo modelo): (x, y, radio)."""
    view = view_of(r, c)
    if r == 5 or view == 'back':
        return []
    dark = ((lab_of(cell[..., :3])[..., 0] < 30) & (cell[..., 3] > 200)).astype(np.uint8)
    dark = cv2.morphologyEx(dark, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7)))
    n, _, st, cen = cv2.connectedComponentsWithStats(dark, 8)
    pupils = sorted(tuple(cen[k]) for k in range(1, n) if 90 <= st[k, 4] < 700 and st[k, 3] >= 12 and cen[k][1] < 135)
    if view == 'profile':
        return [(x + 9.2, y - 1.2, 17.6) for x, y in pupils[:1]]
    return [(x + s * 4.4, y - 0.4, 15.2) for (x, y), s in zip(pupils, (-1, 1))] if len(pupils) == 2 else []


def eye_mask(eyes, extra=0.0):
    m = np.zeros_like(X)
    for x, y, r in eyes:
        m = np.maximum(m, smoothstep(r + extra + 0.5, r + extra - 0.7, np.hypot(X - x, Y - y)))
    return m


def mix(cell, rgb, mask):
    cell[..., :3] = (cell[..., :3] * (1 - mask[..., None]) + rgb * mask[..., None]).round().astype(np.uint8)


def focha():
    sheet, base = load('focha'), load('cernicalo')
    for r, c, sl in cells(sheet):
        eyes = eyes_of(base[sl], r, c)
        if not eyes:
            continue
        cell = sheet[sl].copy()
        if view_of(r, c) == 'profile':
            ex, ey, er = eyes[0]
            beak = smoothstep(ex - er - 2, ex - er - 4, X) * smoothstep(20, 18, np.abs(Y - ey - 4))
            # El pico, blanco y liso: con el brillo del original, algo desenfocado.
            light = blur(lab_of(base[sl][..., :3])[..., 0], 1.4)[..., None]
            bill = np.clip(np.array((236, 236, 232), np.float32) * np.clip(0.55 + light / 130, 0.5, 1.05), 0, 255)
            was = blur(cv2.morphologyEx((lab_of(cell[..., :3])[..., 0] > 70).astype(np.uint8), cv2.MORPH_CLOSE, np.ones((7, 7), np.uint8)), 0.6)
            mix(cell, bill, beak * was)
        mix(cell, base[sl][..., :3], eye_mask(eyes, -0.4))
        sheet[sl] = cell
    return sheet


# Trozos sueltos de la casilla de al lado que se colaron al cortar la fuente: hoja -> casilla -> polígonos.
WAGTAIL_LEFTOVERS = {(5, 1): [(0, 151), (30, 151), (46, 156), (46, 176), (0, 176)], (5, 7): [(0, 140), (43, 146), (56, 162), (56, 176), (0, 176)],
                     (2, 2): [(149, 96), (176, 96), (176, 114), (149, 114)]}
LEFTOVERS = {'lavandera': WAGTAIL_LEFTOVERS, 'pescador': {(5, 0): [(152, 138), (172, 138), (172, 153), (160, 153)]}}


def leftovers(name):
    """Quita los trozos sueltos (LEFTOVERS)."""
    sheet = load(name)
    for (r, c), points in LEFTOVERS[name].items():
        cell = sheet[r * CELL:(r + 1) * CELL, c * CELL:(c + 1) * CELL]
        cell[..., 3] = (cell[..., 3] * (1 - poly(points))).astype(np.uint8)
    return sheet


# La focha y la curruca (hoja_nitida.py) y la urraca (laminas_scenario.py) ya tienen hoja propia: no se retocan, para no pisarlas.
SPECIES = {name: (lambda name=name: leftovers(name)) for name in LEFTOVERS}


def main(names):
    for name in names or SPECIES:
        Image.fromarray(SPECIES[name]()).save(os.path.join(os.environ.get('OUT', DRAWABLE), f'pet_{name}.png'), optimize=True)
        print(name)


if __name__ == '__main__':
    main(sys.argv[1:])
