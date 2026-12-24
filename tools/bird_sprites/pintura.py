"""Funciones comunes de las herramientas que pintan una especie sobre la hoja de otra (esbeltas.py, treparriscos.py,
retoques.py): vistas de cada casilla, ojos, máscaras, detalle del plumaje y picos dibujados. Ver docs/sprites-de-pajaros.md.
"""
import cv2
import numpy as np

from completar_vuelo import smoothstep
from recolor_species import CELL

# Dormidas de frente (fila 5).
SLEEP_FRONT = (2, 3, 4)


def lab_of(rgb):
    return cv2.cvtColor(rgb.astype(np.float32) / 255, cv2.COLOR_RGB2LAB)


def view_of(r, c):
    if r == 5:
        return 'front' if c in SLEEP_FRONT else 'back' if c in (5, 7) else 'profile'
    return 'back' if r in (4, 7) else 'front' if r in (3, 6) else 'profile'


def blur(x, s):
    return cv2.GaussianBlur(x.astype(np.float32), (0, 0), s)


def ellipse(X, Y, x, y, rx, ry, soft=1.6):
    """Máscara de una elipse, con [soft] px de borde."""
    d = np.hypot((X - x) / rx, (Y - y) / ry)
    return smoothstep(1 + soft / ry, 1 - soft / ry, d)


def pupils_of(lab, alpha, limit, size=9, least=70, level=22):
    """Las pupilas (lo más oscuro que [level], redondo y por encima de [limit]), de izquierda a derecha. [size] es lo que
    tiene que caber dentro y [least], su área mínima."""
    dark = ((lab[..., 0] < level) & (alpha > 200)).astype(np.uint8)
    dark[int(limit):] = 0
    dark = cv2.morphologyEx(dark, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (size, size)))
    n, _, st, cen = cv2.connectedComponentsWithStats(dark, 8)
    return sorted(tuple(cen[k]) for k in range(1, n) if st[k, 4] >= least and 0.55 < st[k, 2] / st[k, 3] < 1.6)


def beak_axis(base, tip, X, Y):
    """Coordenadas a lo largo del pico (0 en la raíz) y a los lados."""
    d = np.array(tip, np.float32) - np.array(base, np.float32)
    d /= np.linalg.norm(d)
    return (X - base[0]) * d[0] + (Y - base[1]) * d[1], (Y - base[1]) * d[0] - (X - base[0]) * d[1], d


def resize_along(cell, base, tip, factor):
    """Encoge o alarga ([factor]) un pico o una cola a lo largo de su eje, desde su raíz: la punta sigue siendo la suya."""
    X, Y = np.meshgrid(np.arange(CELL, dtype=np.float32), np.arange(CELL, dtype=np.float32))
    t, side, d = beak_axis(base, tip, X, Y)
    grow = np.where((t > 0) & (np.abs(side) < 15), t / factor - t, 0).astype(np.float32)
    pre = cell.astype(np.float32)
    pre[..., :3] *= pre[..., 3:] / 255
    out = cv2.remap(pre, X + grow * d[0], Y + grow * d[1], cv2.INTER_LINEAR, borderValue=(0, 0, 0, 0))
    a = out[..., 3:]
    rgb = np.where(a > 0, out[..., :3] * 255 / np.maximum(a, 1), 0)
    out = np.clip(np.concatenate([rgb, a], -1), 0, 255).astype(np.uint8)
    return np.where((grow != 0)[..., None], out, cell)


def local_detail(cell, classes):
    """Cuánto brilla cada píxel frente a los de su mismo color ([classes]: nombre -> RGB), para conservar las plumas
    al pintar, y dónde está cada color (máscaras)."""
    L, solid = lab_of(cell[..., :3])[..., 0], cell[..., 3] > 100
    med = lab_of(cv2.medianBlur(cell[..., :3].copy(), 5))
    names = [n for n, cols in classes.items() for _ in cols]
    cents = lab_of(np.array([[col for cols in classes.values() for col in cols]], np.uint8))[0]
    kind = np.array(names)[((med[..., None, :] - cents) ** 2).sum(-1).argmin(-1)]
    ref, total, masks = np.zeros_like(L), np.zeros_like(L), {}
    for name in classes:
        m = ((kind == name) & solid).astype(np.float32)
        mean = blur(L * m, 7) / np.maximum(blur(m, 7), 1e-3)
        w = blur(m, 0.9) + 1e-5
        ref, total = ref + mean * w, total + w
        masks[name] = blur(m, 0.8)
    return np.clip(L - ref / total, -26, 22), masks


def body_center(alpha):
    """La x del centro del cuerpo (sin alas, cola ni patas)."""
    core = cv2.morphologyEx((alpha > 100).astype(np.uint8), cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (45, 45)))
    return np.nonzero(core)[1].mean()


def stroke(points, width):
    """Máscara de una línea quebrada de puntas redondas."""
    S = 4
    m = np.zeros((CELL * S, CELL * S), np.uint8)
    pts = np.round((np.array(points, np.float32) + 0.5) * S).astype(np.int32)
    for a, b in zip(pts[:-1], pts[1:]):
        cv2.line(m, tuple(int(v) for v in a), tuple(int(v) for v in b), 255, max(1, round(width * S)), cv2.LINE_AA)
        for p in (a, b):
            cv2.circle(m, tuple(int(v) for v in p), max(1, round(width * S / 2)), 255, -1, cv2.LINE_AA)
    return cv2.resize(m, (CELL, CELL), interpolation=cv2.INTER_AREA).astype(np.float32) / 255


def bill(cell, start, bend, tip, width, color, end=None, black_from=0.6):
    """Dibuja el pico: una curva de [start] a [tip] que pasa por [bend], cada vez más fina, de [color]
    y, desde [black_from] del camino, de [end]."""
    t = np.linspace(0, 1, 70)[:, None]
    p0, p1, p2 = (np.array(p, np.float64) for p in (start, bend, tip))
    line = (1 - t) ** 2 * p0 + 2 * t * (1 - t) * p1 + t ** 2 * p2
    S = 3
    gx, gy = np.meshgrid((np.arange(CELL * S) + 0.5) / S - 0.5, (np.arange(CELL * S) + 0.5) / S - 0.5)
    best = np.full(gx.shape, -9.0)
    side, way = np.zeros(gx.shape), np.zeros(gx.shape)
    along = np.gradient(line, axis=0)
    along /= np.linalg.norm(along, axis=1, keepdims=True)
    for (x, y), (dx, dy), k in zip(line, along, t[:, 0]):
        half = width * (1 - k) ** 0.8 + 0.8
        d = 1 - np.hypot(gx - x, gy - y) / half
        near = d > best
        best = np.where(near, d, best)
        side = np.where(near, ((gx - x) * -dy + (gy - y) * dx) / half, side)
        way = np.where(near, k, way)
    m = cv2.resize((best > 0).astype(np.float32), (CELL, CELL), interpolation=cv2.INTER_AREA)[..., None]
    side = cv2.resize(side.astype(np.float32), (CELL, CELL), interpolation=cv2.INTER_AREA)
    way = cv2.resize(way.astype(np.float32), (CELL, CELL), interpolation=cv2.INTER_AREA)
    paint = np.zeros((CELL, CELL, 3), np.float32) + np.array(color, np.float32)
    if end:
        k = smoothstep(black_from - 0.06, black_from + 0.06, way)[..., None]
        paint = paint * (1 - k) + np.array(end, np.float32) * k
    # Lo claro admite menos brillo que lo oscuro.
    strong = 0.75 if max(color) < 90 else 0.22
    # Brillo por arriba y la línea de la boca en medio.
    light = 1 + strong * np.exp(-((side - 0.45) / 0.28) ** 2) - 0.3 * np.exp(-((side + 0.1) / 0.12) ** 2)
    a = cell[..., 3:].astype(np.float32) / 255
    out = m + a * (1 - m)
    rgb = np.clip(paint * light[..., None], 0, 255) * m + cell[..., :3] * a * (1 - m)
    res = np.concatenate([rgb / np.maximum(out, 1e-4), out * 255], -1)
    return np.clip(res, 0, 255).round().astype(np.uint8)
