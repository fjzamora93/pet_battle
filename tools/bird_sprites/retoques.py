"""Últimos retoques de algunas hojas ya pintadas: restos y huecos que dejó el recoloreado. No cambia la forma.

- **flamenco** (sobre la paloma): el blanco de los ojos vuelve a ser blanco, y los restos blancos y grises que
  quedaban junto a los ojos, el moño y las plumas pasan a rosa;
- **focha** (sobre el cernícalo): los ojos, limpios (los de la base), y el pico sin motas negras;
- **lavandera**, **curruca** y **martín pescador**: fuera los trozos sueltos de la casilla de al lado (LEFTOVERS);
- **urraca**: en los frames de vuelo con el pico a medias, el de su frame 3, que está entero.

Se puede volver a lanzar: compara con la hoja de la que sale cada una.

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/retoques.py              # todas
    python3 tools/bird_sprites/retoques.py flamenco     # solo esas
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

PINK = (252, 170, 180)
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


def flamenco():
    sheet, base = load('flamenco'), load('white_dove')
    for r, c, sl in cells(sheet):
        cell, dove = sheet[sl].copy(), base[sl]
        lab = lab_of(dove[..., :3])
        L = lab[..., 0]
        eyes = eye_mask(eyes_of(dove, r, c), 0.6)
        red = cv2.dilate(((lab[..., 1] > 12) & (dove[..., 3] > 60)).astype(np.uint8), np.ones((3, 3), np.uint8)) > 0
        # Lo que se quedó sin teñir; arriba del todo, también los huecos oscuros entre las plumas.
        now = lab_of(cell[..., :3])
        plain = np.hypot(now[..., 1], now[..., 2]) < 17
        top = Y < (np.nonzero((dove[..., 3] > 100).any(1))[0].min() + 32 if r == 5 else 88)
        todo = plain & ~red & ((L > 45) | top)
        k = np.clip(1 + (np.maximum(L, 68) - 92) / 100, 0.7, 1.05)[..., None]
        mix(cell, np.clip(np.array(PINK, np.float32) * k, 0, 255), blur(cv2.dilate(todo.astype(np.uint8), np.ones((3, 3), np.uint8)), 0.6) * (1 - eyes) * ~red)
        mix(cell, dove[..., :3], eyes)
        sheet[sl] = cell
    return sheet


def focha():
    sheet, base = load('focha'), load('kestrel')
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


def magpie():
    sheet = load('magpie')

    def at(c):
        return (slice(0, CELL), slice(c * CELL, (c + 1) * CELL))

    def pre(cell):
        out = cell.astype(np.float32) / 255
        out[..., :3] *= out[..., 3:]
        return out

    def eye(cell):
        """El centro del ojo: el blanco, grande y a la izquierda (la pupila se confunde con la cara, oscura)."""
        lab = lab_of(cell[..., :3])
        white = ((lab[..., 0] > 80) & (np.hypot(lab[..., 1], lab[..., 2]) < 12) & (cell[..., 3] > 200) & (X < 82) & (Y > 84) & (Y < 128)).astype(np.uint8)
        white = cv2.morphologyEx(white, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))
        n, _, st, _ = cv2.connectedComponentsWithStats(white, 8)
        k = max(range(1, n), key=lambda k: st[k, 4])
        return st[k, 0] + st[k, 2] - 14, st[k, 1] + st[k, 3] / 2
    good = pre(sheet[at(3)])
    gx, gy = eye(sheet[at(3)])
    good *= (smoothstep(gx - 15, gx - 17, X) * smoothstep(17, 15, np.abs(Y - gy - 3)))[..., None]
    for c in (0, 1, 2, 4, 6):
        cell = pre(sheet[at(c)])
        x, y = eye(sheet[at(c)])
        # Fuera el pico viejo (lo que sale de la cara por delante) y encima el entero.
        cell *= (1 - smoothstep(x - 19, x - 20, X) * smoothstep(15, 13, np.abs(Y - y - 4)))[..., None]
        moved = cv2.warpAffine(good, np.float32([[1, 0, round(x - gx)], [0, 1, round(y - gy)]]), (CELL, CELL))
        cell = over(moved, cell)
        a = cell[..., 3:]
        rgb = np.where(a > 0, cell[..., :3] / np.maximum(a, 1e-4), 0)
        sheet[at(c)] = (np.clip(np.concatenate([rgb, a], -1), 0, 1) * 255).round().astype(np.uint8)
    return sheet


# Trozos sueltos de la casilla de al lado que se colaron al cortar la fuente: hoja -> casilla -> polígonos.
WAGTAIL_LEFTOVERS = {(5, 1): [(0, 151), (30, 151), (46, 156), (46, 176), (0, 176)], (5, 7): [(0, 140), (43, 146), (56, 162), (56, 176), (0, 176)],
                     (2, 2): [(149, 96), (176, 96), (176, 114), (149, 114)]}
LEFTOVERS = {'lavandera': WAGTAIL_LEFTOVERS, 'curruca': WAGTAIL_LEFTOVERS, 'pescador': {(5, 0): [(152, 138), (172, 138), (172, 153), (160, 153)]}}


def leftovers(name):
    """Quita los trozos sueltos (LEFTOVERS)."""
    sheet = load(name)
    for (r, c), points in LEFTOVERS[name].items():
        cell = sheet[r * CELL:(r + 1) * CELL, c * CELL:(c + 1) * CELL]
        cell[..., 3] = (cell[..., 3] * (1 - poly(points))).astype(np.uint8)
    return sheet


SPECIES = {'flamenco': flamenco, 'focha': focha, 'magpie': magpie, **{name: (lambda name=name: leftovers(name)) for name in LEFTOVERS}}


def main(names):
    for name in names or SPECIES:
        Image.fromarray(SPECIES[name]()).save(os.path.join(os.environ.get('OUT', DRAWABLE), f'pet_{name}.png'), optimize=True)
        print(name)


if __name__ == '__main__':
    main(sys.argv[1:])
