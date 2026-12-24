"""Hojas de las especies que completan la tabla de elementos y rarezas, pintadas por partes sobre un modelo que ya existe.

La forma es la de su modelo; cambian los colores, las marcas y, si acaso, una cresta dibujada:

- sobre la **golondrina** (el modelo del petirrojo), sin las cintas de la cola: colirrojo tizón, carbonero, herrerillo,
  herrerillo capuchino (con su cresta), oropéndola, gaviota reidora, mosquitero y ánade real (con su pico de pato);
- sobre la **lavandera**: alondra, con una crestita;
- sobre el **cernícalo**: halcón peregrino, camachuelo y quebrantahuesos;
- sobre la **paloma**: perdiz roja.

El treparriscos tiene la suya (treparriscos.py), y la cigüeña y la avutarda salen de esbeltas.py. Volando, todas llevan las
patas recogidas.

Uso (desde la raíz del repositorio), después de completar_vuelo.py y retoques.py:
    python3 tools/bird_sprites/nuevas_especies.py                 # todas
    python3 tools/bird_sprites/nuevas_especies.py carbonero       # solo esas
    OUT=dir python3 tools/bird_sprites/nuevas_especies.py         # a otra carpeta, para probar
Ver docs/sprites-de-pajaros.md.
"""
import os
import sys

import cv2
import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import completar_vuelo as flight  # noqa: E402
from completar_vuelo import poly, smoothstep  # noqa: E402
from pintura import blur, ellipse, lab_of, local_detail, pupils_of, resize_along, stroke, view_of  # noqa: E402
from recolor_species import CELL, DRAWABLE  # noqa: E402
from retoques import X, Y, cells, eyes_of, load  # noqa: E402

BLACK, WHITE = (34, 32, 38), (246, 245, 243)
# La x del centro de las vistas de frente y de espaldas.
MIDDLE = 88


def noise(seed, sx, sy):
    """Ruido suave de media 0 y desviación 1, alargado."""
    n = cv2.GaussianBlur(np.random.default_rng(seed).normal(0, 1, X.shape).astype(np.float32), (0, 0), sigmaX=sx, sigmaY=sy)
    return n / n.std()


def streaks(seed=4, sx=1.0, sy=2.6, level=0.9):
    """Motas alargadas hacia abajo, como las del plumaje rayado."""
    return smoothstep(level - 0.25, level + 0.25, noise(seed, sx, sy))


class Canvas:
    """Pinta una casilla por capas, conservando el sombreado y el plumón del modelo."""

    def __init__(self, cell, detail, flat=None):
        self.cell = cell
        solid = cell[..., 3] > 100
        self.y0, self.y1 = (f(np.nonzero(solid.any(1))[0]) for f in (min, max))
        inside = cv2.distanceTransform(solid.astype(np.uint8), cv2.DIST_L2, 5)
        self.low = smoothstep(14, 0, inside) * smoothstep(self.y0 + 0.4 * (self.y1 - self.y0), self.y1, Y)
        self.detail = detail * (1 - (0 if flat is None else flat))
        self.fluff = noise(5, 1.1, 1.1) * 1.6
        self.res = np.zeros((CELL, CELL, 3), np.float32)

    def __call__(self, mask, color, contrast=1.0, shadow=0.14):
        k = np.clip(1 + (self.detail * contrast + self.fluff) / 100 - self.low * shadow, 0.25, 1.35)[..., None]
        m = np.clip(mask, 0, 1)[..., None]
        self.res = self.res * (1 - m) + np.clip(np.array(color, np.float32) * k, 0, 255) * m

    def mix(self, *parts):
        """Varias partes que se tocan, (máscara, color, contraste), sin que se vea la base en las juntas."""
        total = sum(np.clip(m, 0, 1) for m, _, _ in parts)
        color = sum(np.clip(m, 0, 1)[..., None] * np.array(col, np.float32) for m, col, _ in parts) / np.maximum(total, 1e-3)[..., None]
        contrast = sum(np.clip(m, 0, 1) * k for m, _, k in parts) / np.maximum(total, 1e-3)
        self(smoothstep(0.02, 0.35, total), color, contrast)

    def keep(self, mask):
        """Deja como estaba lo de [mask] (los ojos)."""
        m = np.clip(mask, 0, 1)[..., None]
        self.res = self.res * (1 - m) + self.cell[..., :3] * m

    def done(self):
        return np.dstack([np.clip(self.res, 0, 255).round().astype(np.uint8), self.cell[..., 3]])


def crest(cell, feathers):
    """Dibuja una cresta por detrás de la cabeza: cada pluma es (raíz, curva, punta, grosor, color)."""
    S = 4
    layer, cover = np.zeros((CELL, CELL, 3), np.float32), np.zeros((CELL, CELL), np.float32)
    t = np.linspace(0, 1, 40)[:, None]
    for root, bend, tip, width, color in feathers:
        p0, p1, p2 = (np.array(p, np.float64) for p in (root, bend, tip))
        line = (1 - t) ** 2 * p0 + 2 * t * (1 - t) * p1 + t ** 2 * p2
        along = np.gradient(line, axis=0)
        along /= np.linalg.norm(along, axis=1, keepdims=True)
        half = (width * (1 - t ** 2.2) + 0.35) / 2
        side = np.stack([-along[:, 1], along[:, 0]], 1)
        for grow, shade in ((0.7, 0.62), (0, 1)):
            edge = np.concatenate([line + side * (half + grow), (line - side * (half + grow))[::-1]])
            m = np.zeros((CELL * S, CELL * S), np.uint8)
            cv2.fillPoly(m, [np.round((edge + 0.5) * S).astype(np.int32)], 255)
            m = cv2.resize(m, (CELL, CELL), interpolation=cv2.INTER_AREA).astype(np.float32) / 255
            layer = layer * (1 - m[..., None]) + np.array(color, np.float32) * shade * m[..., None]
            cover = m + cover * (1 - m)
    a = cell[..., 3:].astype(np.float32) / 255
    b = cover[..., None]
    out = a + b * (1 - a)
    rgb = (cell[..., :3] * a + layer * (1 - a)) / np.maximum(out, 1e-4)
    return np.clip(np.concatenate([rgb, out * 255], -1), 0, 255).round().astype(np.uint8)


# ---------------------------------------------------------------------------
# Modelo de la golondrina (el del petirrojo)

SWALLOW = {
    'blue': [(32, 43, 89), (54, 74, 138), (96, 114, 168), (40, 90, 170), (22, 22, 52), (120, 180, 225)],
    'red': [(190, 70, 45), (215, 90, 60), (130, 50, 38)],
    'cream': [(236, 216, 197), (200, 157, 136)],
    'dark': [(28, 26, 28), (58, 54, 58), (98, 92, 96)],
}
# Dormida: el ala plegada de perfil (en la casilla 0), cuánto se mueve en las demás, y el pico.
SWALLOW_SLEEP_WING = [(80, 118), (90, 110), (104, 108), (118, 113), (130, 125), (140, 139), (124, 139), (104, 134), (88, 127)]
SWALLOW_SLEEP_SHIFT = {0: (0, 0), 1: (0, 0), 6: (0, 0)}


class Swallow:
    """Las partes de una casilla de la golondrina."""

    def __init__(self, cell, r, c, wings=True):
        self.r, self.c, self.view = r, c, view_of(r, c)
        lab = lab_of(cell[..., :3])
        alpha = cell[..., 3]
        self.y0 = y0 = np.nonzero((alpha > 100).any(1))[0].min()
        self.awake = []
        zero = np.zeros_like(X)
        if r != 5 and self.view == 'profile':
            p = [p for p in pupils_of(lab, alpha, y0 + 45, 7, 45, 20) if 42 < p[0] < 72 and p[1] > y0 + 20]
            p = min(p, key=lambda p: abs(p[1] - y0 - 28) + (p[0] < 47) * 9)
            self.ex, self.ey = p[0] + 5, p[1] + 1.2
            self.awake = [(self.ex, self.ey, 11.3)]
        elif self.view == 'front' and r != 5:
            self.ex, self.ey = MIDDLE, y0 + (38.5 if r == 3 else 36.5)
            p = [p for p in pupils_of(lab, alpha, y0 + 50, 7, 45, 20) if abs(p[1] - self.ey) < 5 and 9 < abs(p[0] - MIDDLE) < 24]
            if (r, c) not in ((3, 6), (3, 8)):
                self.awake = [(x + (-2.8 if x < MIDDLE else 3.2), y, 12.0) for x, y in p]
        else:
            self.ex, self.ey = {'profile': (62, 121), 'front': (76, 130), 'back': (MIDDLE, y0 + 20)}[self.view]
        ex, ey = self.ex, self.ey
        # Fuera las cintas de la cola.
        cell = cell.copy()
        thick = cv2.morphologyEx((alpha > 90).astype(np.uint8), cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7)))
        thick = cv2.dilate(thick, np.ones((3, 3), np.uint8))
        if self.view == 'back' and r != 5:
            ribbon = Y > y0 + 78
        elif self.view == 'profile':
            ribbon = (X > ex + 62) & (Y > ey + (28 if r != 5 else 12))
        else:
            ribbon = (np.abs(X - MIDDLE) > 38) & (Y > y0 + 45) & (r == 5)
            if self.view == 'back':
                ribbon |= (Y > y0 + 78) & (np.abs(X - MIDDLE) > 12)
        cell[..., 3] = np.where(ribbon & (thick == 0), 0, alpha)
        n, lbl, st, _ = cv2.connectedComponentsWithStats((cell[..., 3] > 40).astype(np.uint8), 8)
        cell[lbl != 1 + int(np.argmax(st[1:, 4]))] = 0
        self.cell = cell

        self.detail, k = local_detail(cell, SWALLOW)
        blue, red, cream, dark = (k[n] for n in ('blue', 'red', 'cream', 'dark'))
        side = np.abs(X - MIDDLE)
        L = lab[..., 0]
        self.eyes = zero
        for x, y, rad in self.awake:
            self.eyes = np.maximum(self.eyes, smoothstep(rad + 0.6, rad - 0.6, np.hypot(X - x, Y - y)))
        # Sin el borde rojizo de la cara.
        warm = cv2.dilate(((lab[..., 1] > 11) & (alpha > 60)).astype(np.uint8), cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (3, 3)))
        self.eyes = self.eyes * (1 - blur(warm, 0.5))
        # Los brillos claros de la cabeza no son barriga.
        low = ey + (14 if self.view == 'profile' else 11) if r != 5 else 124
        if self.view != 'back':
            stray = cream * smoothstep(low + 2, low - 2, Y)
            cream, red = cream - stray, np.clip(red + stray, 0, 1)
        wide = side[alpha > 100].max() > 55
        self.open = wide and r != 5 and self.view != 'profile'
        # El ala, la cola y el pico.
        if self.view == 'profile' and r != 5:
            dx, dy = ex - 62, ey - 88
            wing = poly([(x + dx, y + dy) for x, y in flight.MODELS['golondrina']['folded']])
            self.tail = smoothstep(ex + 60, ex + 64, X + 0.5 * (Y - ey - 45)) * smoothstep(ey + 36, ey + 40, Y + 0.0 * X)
            if (r, c) in ((2, 2), (2, 3)):
                wing = np.maximum(wing, smoothstep(ex + 36, ex + 40, X) * smoothstep(ey + 40, ey + 37, Y - 0.2 * (X - ex - 60)) * smoothstep(ey + 6, ey + 9, Y + 0.5 * np.clip(X - ex - 40, 0, 60)) * (1 - cream))
                self.tail = self.tail * (1 - wing)
            beak = smoothstep(ex - 13, ex - 15, X) * (1 - np.clip(red + blue, 0, 1)) * smoothstep(12, 10, np.abs(Y - ey - 6))
            beak = np.maximum(beak, smoothstep(ex - 20, ex - 23, X) * smoothstep(12, 10, np.abs(Y - ey - 6)))
            feet = smoothstep(ey + 57, ey + 59, Y) * smoothstep(ex + 52, ex + 48, X) * (1 - cream)
        elif self.view == 'profile':
            sx, sy = SWALLOW_SLEEP_SHIFT[c]
            wing = poly([(x + sx, y + sy) for x, y in SWALLOW_SLEEP_WING])
            wing = np.maximum(wing, blue * smoothstep(92, 96, X) * smoothstep(122, 126, Y + 0.0 * X))
            self.tail = smoothstep(134, 138, X) * smoothstep(136, 140, Y) * (1 - wing)
            beak = smoothstep(57, 54, X + 0.6 * (Y - 138)) * smoothstep(127, 130, Y) * (1 - np.clip(red + blue + cream, 0, 1))
            feet = smoothstep(147, 150, Y) * smoothstep(118, 114, X) * smoothstep(60, 64, X) * (1 - cream)
        elif self.view == 'front':
            bx, by = (MIDDLE, ey + 6.5) if r != 5 else (75, 139)
            beak = dark * smoothstep(12, 10, np.abs(X - bx)) * smoothstep(12, 10, np.abs(Y - by)) if r != 5 else dark * smoothstep(12, 9, np.abs(X - bx) + 0.3 * (Y - by)) * smoothstep(13, 11, np.abs(Y - by))
            self.beak_at = (bx, by)
            if r == 5:
                wing = np.maximum(smoothstep(116, 119, X), smoothstep(48, 45, X)) * smoothstep(110, 114, Y) * (1 - cream)
                self.tail = np.maximum(smoothstep(134, 137, X) * smoothstep(145, 148, Y), smoothstep(42, 39, X) * smoothstep(143, 145, Y))
                feet = smoothstep(145, 148, Y) * (1 - cream) * smoothstep(118, 114, X) * smoothstep(48, 52, X) * (1 - beak)
            else:
                wing = smoothstep(30, 32, side) * smoothstep(y0 + 34, y0 + 46, Y) * (1 - red) * (1 - cream)
                if self.open:
                    wing = np.maximum(wing, smoothstep(34, 36, side))
                self.tail = zero
                feet = smoothstep(y0 + 92, y0 + 94, Y) * (1 - cream) if r == 3 else smoothstep(158, 160, Y) * (1 - cream)
        else:
            inner = 31 if self.open else 23
            start = 24 if self.open else 40
            if r == 5:
                inner, start = (30, 46) if c == 5 else (33, 34)
            wing = smoothstep(inner - 1, inner + 1, side) * smoothstep(y0 + start - 4, y0 + start, Y + (0 if self.open else 0.4 * (side - inner))) * (1 - cream)
            self.tail = smoothstep(y0 + 68, y0 + 72, Y) * smoothstep(21, 19, side) * blue if c != 7 or r != 5 else smoothstep(133, 136, X) * smoothstep(y0 + 48, y0 + 52, Y)
            if (r, c) == (5, 7):
                wing = wing * (1 - self.tail)
            beak = feet = zero
        self.wing = wing if wings else zero
        self.beak, self.feet = beak * (1 - self.eyes), feet
        self.bars = blur(((L > 52) & (blue > 0.4)).astype(np.uint8), 0.6) * wing * (1 - smoothstep(0, 1, self.open))
        self.blue, self.red, self.cream, self.dark = blue, red, cream, dark

        # La cabeza: coronilla, cara, garganta y collar.
        rest = 1 - np.clip(self.wing + self.tail, 0, 1)
        if not wings:
            # Donde estaba el ala plegada: arriba, lomo; abajo, barriga.
            under = wing * smoothstep(ey + 25, ey + 36, Y - 0.35 * (X - ex - 30))
            cream = self.cream = np.clip(cream + under, 0, 1)
            blue = self.blue = np.clip(blue + wing, 0, 1) * (1 - under)
        if self.view == 'profile' and r != 5:
            nape = smoothstep(-3, 3, (Y - ey) + 0.55 * (X - ex - 26) + 2)
            throat = smoothstep(ey + 8, ey + 12, Y + 0.35 * (ex - X))
            band = smoothstep(ey + 14, ey + 18, Y) * smoothstep(ex + 22, ex + 18, X)
        elif self.view == 'profile':
            nape = smoothstep(-3, 3, (Y - 108) + 0.6 * (X - 92))
            throat, band = smoothstep(131, 135, Y + 0.3 * (62 - X)), smoothstep(126, 130, Y) * smoothstep(88, 84, X)
        elif self.view == 'front':
            nape = zero
            throat = smoothstep(ey + 11, ey + 14, Y + 0.12 * side) if r != 5 else smoothstep(138, 141, Y)
            band = smoothstep(ey + 9, ey + 13, Y) if r != 5 else smoothstep(136, 139, Y)
        else:
            nape = smoothstep(y0 + 21, y0 + 27, Y + 0.012 * side ** 2)
            throat = band = zero
        self.back = blue * rest * (1 - band) * nape
        self.crown = blue * rest * (1 - band) * (1 - nape)
        self.band = blue * rest * band
        self.face, self.throat = red * (1 - throat), red * throat
        if self.view == 'back':
            # Lo anaranjado de los hombros, del color del lomo.
            self.back = np.clip(self.back + red + dark * rest, 0, 1)
            self.face = zero
        self.lids = zero
        if not self.awake and self.view != 'back':
            # Las rayas de los ojos cerrados, no los contornos finos.
            thick = cv2.morphologyEx((dark > 0.5).astype(np.uint8), cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (3, 3)))
            top, bottom = (y0 + 35, y0 + 50) if r != 5 else (112, 143) if self.view == 'profile' else (121, 144)
            self.lids = blur(thick, 0.6) * (1 - self.beak) * (1 - self.feet) * smoothstep(0.5, 0.0, self.wing + self.tail) * smoothstep(top - 1, top + 1, Y) * smoothstep(bottom + 1, bottom - 1, Y)
            if self.view == 'profile':
                self.lids = self.lids * smoothstep(82, 78, X) * smoothstep(52, 55, X)
        if self.view == 'front':
            self.lids = self.lids * smoothstep(9, 11, np.abs(X - self.beak_at[0])) * smoothstep(36, 33, np.abs(X - self.beak_at[0] - (0 if r != 5 else 5)))

    def canvas(self):
        return Canvas(self.cell, self.detail)

    def base(self, p, body, crown, back, belly, wing, tail, bars=None):
        """Lo común: todo de [body] y, encima, cada parte."""
        p(np.ones_like(X), body, 1.0)
        p(self.cream, belly, 0.9)
        p(self.crown, crown, 1.0)
        p(self.back, back, 1.0)
        p(self.wing, wing, 1.5)
        if bars:
            p(self.bars * self.wing, bars, 0.2)
        p(self.tail, tail, 1.2)

    def finish(self, p, beak, feet, lid=(26, 24, 28)):
        p(self.beak, beak, 1.6, 0)
        p(self.feet, feet, 1.4, 0)
        p(self.lids, lid, 0.2, 0)
        p.keep(self.eyes)
        return p.done()

    def cheek(self):
        """La mejilla: lo de la cara por debajo del ojo y un poco por detrás."""
        ex, ey = self.ex, self.ey
        if self.view == 'profile' and self.r != 5:
            return ellipse(X, Y, ex + 7, ey + 13, 19, 11) * (1 - self.wing) * smoothstep(ex - 14, ex - 11, X)
        if self.view == 'profile':
            return ellipse(X, Y, 71, 128, 20, 11) * (1 - self.wing)
        if self.view == 'front':
            m = np.zeros_like(X)
            bx = self.beak_at[0]
            for s in (-1, 1):
                m = np.maximum(m, ellipse(X, Y, bx + s * (22 if self.r != 5 else 24), ey + (10 if self.r != 5 else 6), 14 if self.r != 5 else 17, 13))
            return m * (1 - self.wing) * (1 - self.beak)
        return np.zeros_like(X)

    def bib(self, size=1.0):
        """La garganta: una mancha que cuelga del pico (dormida no se ve)."""
        if self.r == 5:
            return np.zeros_like(X)
        ex, ey = self.ex, self.ey
        if self.view == 'profile' and self.r != 5:
            return ellipse(X, Y, ex - 9, ey + 22, 11 * size, 12 * size) * (1 - self.wing)
        if self.view == 'front':
            bx, by = self.beak_at
            return ellipse(X, Y, bx, by + 13, 13 * size, 11 * size)
        return np.zeros_like(X)

    def tie(self, width=5.0):
        """La corbata del carbonero: de la garganta al final de la barriga."""
        if self.r == 5:
            return np.zeros_like(X)
        ex, ey = self.ex, self.ey
        if self.view == 'profile' and self.r != 5:
            return stroke([(ex - 5, ey + 24), (ex + 1, ey + 40), (ex + 14, ey + 53), (ex + 28, ey + 62)], width) * self.cream
        if self.view == 'front':
            bx, by = self.beak_at
            return stroke([(bx, by + 10), (bx, by + 48)], width * 1.4)
        return np.zeros_like(X)

    def line(self, width=3.4):
        """La raya del ojo, del pico a la nuca (con los ojos cerrados basta la del párpado)."""
        if not self.awake:
            return np.zeros_like(X)
        ex, ey = self.ex, self.ey
        if self.view == 'profile' and self.r != 5:
            return stroke([(ex - 19, ey + 3), (ex, ey), (ex + 16, ey), (ex + 27, ey + 4)], width) * (1 - self.wing)
        if self.view == 'front' and self.r != 5:
            return np.maximum(*(stroke([(MIDDLE + s * 7, ey + 3), (MIDDLE + s * 20, ey), (MIDDLE + s * 34, ey + 1)], width) for s in (-1, 1)))
        return np.zeros_like(X)


def colirrojo(b):
    p = b.canvas()
    slate = (104, 108, 122)
    b.base(p, slate, slate, (92, 96, 110), (140, 143, 154), (70, 69, 78), (222, 96, 34), WHITE)
    p(np.clip(b.face + b.throat + b.band, 0, 1), BLACK, 0.7)
    p(b.bib(1.25) * (1 - b.crown), BLACK, 0.7)
    # Alrededor de los ojos cerrados, también negro.
    around = cv2.dilate(b.lids.astype(np.float32), cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (15, 15)))
    p(blur(around, 1) * (1 - b.cream) * (1 - b.wing), BLACK, 0.4)
    if b.view == 'back' and (b.r, b.c) != (5, 7):
        # El obispillo, también color brasa.
        p(b.cream * smoothstep(b.y0 + 60, b.y0 + 66, Y) * smoothstep(24, 18, np.abs(X - MIDDLE)), (222, 96, 34), 0.9)
    return b.finish(p, (44, 42, 48), (52, 48, 52), (168, 168, 178))


def carbonero(b):
    p = b.canvas()
    yellow = (246, 208, 62)
    b.base(p, BLACK, BLACK, (132, 148, 74), yellow, (92, 114, 140), (62, 78, 104), WHITE)
    p(np.clip(b.throat + b.band, 0, 1), BLACK, 0.7)
    p(b.tie(), BLACK, 0.7)
    p(b.bib(1.15), BLACK, 0.7)
    p(b.cheek() * (1 - b.cream), WHITE, 0.7)
    if b.view == 'back':
        p(ellipse(X, Y, MIDDLE, b.y0 + 27, 6, 4, 3), (228, 228, 190), 0.6)
    return b.finish(p, (40, 40, 46), (92, 102, 120), (40, 38, 46))


def herrerillo(b):
    p = b.canvas()
    blue, navy = (62, 134, 218), (36, 48, 88)
    b.base(p, WHITE, blue, (132, 164, 92), (250, 218, 84), (66, 122, 200), (70, 126, 204), WHITE)
    p(b.face, WHITE, 0.8)
    p(b.cheek() * (1 - b.cream), WHITE, 0.7)
    p(np.clip(b.throat * smoothstep(b.ey + 14, b.ey + 18, Y) + b.band, 0, 1) if b.r != 5 else b.band, navy, 0.7)
    p(b.bib(0.8), navy, 0.7)
    p(b.tie(2.2) * 0.8, navy, 0.7)
    p(b.line(), navy, 0.6)
    if b.view == 'back':
        p(smoothstep(4, 2, np.abs(Y - b.y0 - 23 + 0.02 * (X - MIDDLE) ** 2)) * b.blue * (1 - b.wing), WHITE, 0.6)
    return b.finish(p, (56, 60, 74), (84, 108, 146), (28, 34, 58))


def capuchino(b):
    p = b.canvas()
    brown, pale = (150, 118, 88), (238, 233, 224)
    b.base(p, pale, pale, brown, (232, 210, 180), (134, 106, 82), (126, 100, 78), (186, 160, 130))
    p(b.face, pale, 0.8)
    p(b.cheek() * (1 - b.cream), pale, 0.7)
    # La coronilla, moteada de negro.
    p(b.crown * streaks(9, 1.3, 1.5, 0.35), BLACK, 0.6)
    p(np.clip(b.throat * smoothstep(b.ey + 13, b.ey + 17, Y) + b.band, 0, 1) if b.r != 5 else b.band, BLACK, 0.7)
    p(b.bib(0.85), BLACK, 0.7)
    ex, ey = b.ex, b.ey
    if b.view == 'profile' and b.r != 5:
        # La raya que rodea la mejilla por detrás.
        p(stroke([(ex + 9, ey - 1), (ex + 21, ey + 1), (ex + 25, ey + 9), (ex + 20, ey + 17)], 3.2) * (1 - b.wing), BLACK, 0.6)
    elif b.view == 'front' and b.r != 5:
        for s in (-1, 1):
            p(stroke([(MIDDLE + s * 30, ey - 1), (MIDDLE + s * 33, ey + 8), (MIDDLE + s * 27, ey + 17)], 2.8), BLACK, 0.6)
    out = b.finish(p, (44, 42, 46), (104, 110, 124))
    # La cresta, de punta hacia atrás.
    if b.view == 'profile':
        x, y, k = (ex + 13, ey - 18, 1) if b.r != 5 else (80, 90, 0.9)
        shape = [((14, 10), (26, -2), (37, -9)), ((10, 7), (22, -8), (34, -19)), ((3, 4), (13, -13), (27, -29)), ((-5, 3), (2, -13), (15, -27)), ((-11, 4), (-7, -8), (3, -18))]
    else:
        x, y, k = (MIDDLE if b.r != 5 or b.view == 'back' else 86), b.y0 + 8, 1
        shape = [((-11, 5), (-13, -5), (-17, -13)), ((11, 5), (13, -5), (17, -13)), ((-6, 4), (-8, -11), (-9, -22)), ((6, 4), (8, -11), (9, -22)), ((0, 4), (0, -14), (1, -28))]
    feathers = []
    for i, pts in enumerate(shape):
        q = [(x + u * k, y + v * k) for u, v in pts]
        feathers.append((*q, 10 * k, BLACK))
        inner = [tuple(q[0]), tuple(q[1]), (q[2][0] * 0.78 + q[0][0] * 0.22, q[2][1] * 0.78 + q[0][1] * 0.22)]
        feathers.append((*inner, 4.6 * k, pale))
    return crest(out, feathers)


def oropendola(b):
    p = b.canvas()
    gold = (252, 202, 32)
    b.base(p, gold, gold, gold, (254, 212, 62), (42, 40, 46), (44, 42, 48), gold)
    p(np.clip(b.face + b.throat + b.band, 0, 1), gold, 0.8)
    if b.view == 'back' and b.r != 5 or (b.r, b.c) == (5, 5):
        # Las esquinas de la cola.
        p(b.tail * smoothstep(b.y0 + 94, b.y0 + 98, Y), gold, 0.6)
    # La brida negra, del pico al ojo.
    ex, ey = b.ex, b.ey
    if b.view == 'profile' and b.r != 5:
        p(stroke([(ex - 20, ey + 3), (ex - 8, ey)], 5.5), BLACK, 0.4)
    elif b.awake:
        p(np.maximum(*(stroke([(MIDDLE + s * 7, ey + 4), (MIDDLE + s * 13, ey + 1)], 5) for s in (-1, 1))), BLACK, 0.4)
    return b.finish(p, (206, 84, 74), (96, 100, 116), (44, 36, 24))


def gaviota(b):
    p = b.canvas()
    white, pearl, brown, black = (247, 247, 246), (166, 180, 202), (92, 56, 42), (40, 41, 50)
    b.base(p, white, white, pearl, white, pearl, white, (226, 232, 240))
    ex, ey, side = b.ex, b.ey, np.abs(X - MIDDLE)
    head = (1 - b.wing) * (1 - b.beak)
    # La capucha, con la nuca blanca por detrás, y las puntas negras de las alas.
    if b.view == 'profile' and b.r != 5:
        hood = ellipse(X, Y, ex + 5, ey - 4, 27, 25, 1.4)
        nape = ellipse(X, Y, ex + 5, ey - 4, 38, 35, 3)
        p(b.back * nape, white, 0.8)
        tips = smoothstep(ex + 52, ex + 58, X + 0.35 * (Y - ey - 36)) if (b.r, b.c) not in ((2, 2), (2, 3)) else smoothstep(ex + 66, ex + 72, X)
    elif b.view == 'profile':
        hood = ellipse(X, Y, 66, 113, 31, 27, 1.4)
        p(b.back * ellipse(X, Y, 66, 113, 41, 36, 3), white, 0.8)
        tips = smoothstep(122, 128, X)
    elif b.view == 'front':
        bx = b.beak_at[0]
        line = ey + 16 if b.r != 5 else 141
        hood = smoothstep(1.2, -1.2, Y - line + 0.008 * (X - bx) ** 2)
        tips = smoothstep(b.y0 + 66, b.y0 + 72, Y) if not b.open else smoothstep(56, 62, side)
        if b.r == 5:
            tips = smoothstep(134, 140, Y)
    else:
        hood = smoothstep(1.2, -1.2, Y - b.y0 - 25 + 0.016 * (X - MIDDLE) ** 2)
        p(b.back * smoothstep(b.y0 + 39, b.y0 + 32, Y + 0.01 * side ** 2), white, 0.8)
        tips = smoothstep(56, 62, side) if b.open else smoothstep(b.y0 + 66, b.y0 + 72, Y) if b.r != 5 else smoothstep(b.y0 + (76 if b.c == 5 else 60), b.y0 + (81 if b.c == 5 else 65), Y)
    p(b.wing * tips, black, 1.5)
    p(hood * head, brown, 1.5)
    return b.finish(p, (206, 46, 44), (206, 50, 46), (30, 18, 16))


def mosquitero(b):
    p = b.canvas()
    olive, lemon, cream = (150, 160, 92), (244, 226, 128), (246, 240, 208)
    b.base(p, olive, olive, (140, 150, 86), cream, (124, 130, 84), (112, 116, 76), (198, 204, 128))
    # La cara, el cuello y el pecho, amarillo limón que se apaga hacia la barriga.
    p(np.clip(b.face + b.throat + b.band, 0, 1), lemon, 0.8)
    p(b.cheek() * (1 - b.cream), (206, 204, 122), 0.8)
    ex, ey = b.ex, b.ey
    if b.view == 'profile' and b.r != 5:
        p(ellipse(X, Y, ex + 2, ey + 24, 27, 15, 5) * (1 - b.wing) * (1 - b.crown) * (1 - b.back), lemon, 0.8)
        p(b.cream * smoothstep(ey + 52, ey + 30, Y + 0.3 * (X - ex)), lemon, 0.8)
    elif b.view == 'front':
        p(b.cream * smoothstep(ey + 44, ey + 22, Y), lemon, 0.8)
    # La raya oscura que atraviesa el ojo y, encima, la ceja clara.
    p(b.line(4.2), (88, 88, 52), 0.5)
    if b.awake and b.view == 'profile':
        brow = stroke([(ex - 17, ey - 4), (ex - 8, ey - 12), (ex + 5, ey - 14), (ex + 17, ey - 10), (ex + 26, ey - 3)], 4.4)
        p(blur(brow, 0.8) * smoothstep(ex + 28, ex + 12, X) * (1 - b.wing), (252, 244, 186), 0.8)
    elif b.awake:
        for i in (-1, 1):
            p(stroke([(MIDDLE + i * 7, ey - 5), (MIDDLE + i * 15, ey - 14), (MIDDLE + i * 26, ey - 14), (MIDDLE + i * 35, ey - 5)], 4.6), (252, 244, 186), 0.4)
    return b.finish(p, (120, 92, 66), (124, 96, 74), (62, 58, 36))


def over(cell, layer, cover):
    """[layer] (con su opacidad, [cover]) por encima de la casilla."""
    a, b = cell[..., 3:].astype(np.float32) / 255, cover[..., None]
    out = b + a * (1 - b)
    rgb = (layer * b + cell[..., :3] * a * (1 - b)) / np.maximum(out, 1e-4)
    return np.clip(np.concatenate([rgb, out * 255], -1), 0, 255).round().astype(np.uint8)


def filled(points):
    """La silueta de un polígono, con el borde suave."""
    m = np.zeros((CELL * 4, CELL * 4), np.uint8)
    cv2.fillPoly(m, [np.round((np.array(points) + 0.5) * 4).astype(np.int32)], 255)
    return cv2.resize(m, (CELL, CELL), interpolation=cv2.INTER_AREA).astype(np.float32) / 255


def duck_bill(cell, base, tip, thick, front=False):
    """El pico de pato: aplanado y de punta redonda, amarillo, con la uña negra. De [base] a [tip]."""
    base, tip = np.array(base, np.float32), np.array(tip, np.float32)
    length = np.linalg.norm(tip - base)
    u = (tip - base) / length
    v = np.array([-u[1], u[0]])
    if (v[1] < 0) != front and not front:
        v = -v
    along = (X - base[0]) * u[0] + (Y - base[1]) * u[1]
    across = (X - base[0]) * v[0] + (Y - base[1]) * v[1]
    t = np.linspace(0, 1, 48)
    # De perfil, alto en la base, se estrecha y acaba algo más ancho; de frente, una espátula.
    half = thick * (0.72 + 0.28 * np.cos(np.pi * np.clip(t * 1.5, 0, 1)) + 0.12 * np.sin(np.pi * np.clip((t - 0.5) * 2, 0, 1))) if not front else thick * (0.86 + 0.16 * np.sin(np.pi * t))
    half = half * np.sqrt(np.clip(1 - np.clip((t - 0.78) / 0.22, 0, 1) ** 2, 0, 1))
    line = base + (tip - base) * t[:, None]
    upper, lower = (0.9, 1.0) if not front else (1, 1)
    shape = lambda grow: filled(np.concatenate([line - v * (half * upper + grow)[:, None], (line + v * (half * lower + grow)[:, None])[::-1]]))
    whole, inside = shape(0.9), shape(-0.3)
    light = np.clip(1.06 - 0.16 * across / thick, 0.8, 1.2)[..., None]
    color = np.array((240, 190, 52), np.float32) * light
    if not front:
        # La boca: una línea fina por debajo de la mitad.
        color = color * (1 - 0.32 * smoothstep(1.1, 0.3, np.abs(across - thick * 0.34)) * smoothstep(length * 0.92, length * 0.8, along))[..., None]
    nail = smoothstep(length * 0.84, length * 0.9, along) * smoothstep(thick * 0.75, thick * 0.55, np.abs(across))
    color = color * (1 - nail[..., None]) + np.array(BLACK, np.float32) * nail[..., None]
    for i in ((-1, 1) if front else (0,)):
        # Los agujeros de la nariz.
        hole = np.hypot(along - length * 0.34, (across - i * thick * 0.4 + (0 if front else thick * 0.3)) * 1.3)
        color = color * (1 - 0.6 * smoothstep(1.7, 0.9, hole))[..., None]
    edge = np.array((150, 104, 24), np.float32)
    return over(cell, color * inside[..., None] + edge * (1 - inside[..., None]), whole)


def anade(b):
    p = b.canvas()
    green, chestnut, grey, brown = (24, 112, 78), (126, 66, 42), (214, 214, 214), (142, 130, 120)
    b.base(p, grey, grey, brown, grey, (150, 138, 128), (238, 238, 236), (176, 166, 156))
    ex, ey, side = b.ex, b.ey, np.abs(X - MIDDLE)
    body = (1 - b.wing) * (1 - b.tail)
    # Cuánto se baja desde la cabeza: hasta 0, verde; luego el collar blanco y, debajo, el pecho castaño.
    if b.view == 'profile' and b.r != 5:
        down = Y + 0.5 * (X - ex) - ey - 21 + 0.006 * (X - ex - 2) ** 2
        breast = smoothstep(26, 18, down + 0.35 * np.clip(X - ex - 4, 0, 60))
    elif b.view == 'profile':
        down = (np.hypot((X - 64) / 33, (Y - 114) / 29) - 1) * 30
        breast = smoothstep(14, 9, down) * smoothstep(118, 124, Y)
        # Lo que asoma por encima del ala es lomo.
        p(smoothstep(4, 5, down) * smoothstep(124, 118, Y) * body, brown, 1.0)
    elif b.view == 'front':
        bx = b.beak_at[0]
        down = Y - (ey + 19 if b.r != 5 else 144) + 0.007 * (X - bx) ** 2
        breast = smoothstep(24, 18, down + 0.004 * (X - bx) ** 2)
    else:
        down = Y - b.y0 - 30 + 0.014 * (X - MIDDLE) ** 2
        breast = np.zeros_like(X)
        # El obispillo negro, encima de la cola blanca.
        if b.r != 5:
            p(ellipse(X, Y, MIDDLE, b.y0 + 66, 20, 9, 5) * (1 - b.wing), (52, 50, 58), 1.2)
    p(smoothstep(3, 5, down) * breast * body, chestnut, 0.9)
    p(smoothstep(-1, 0.6, down) * smoothstep(5.2, 3.6, down) * body, WHITE, 0.4)
    head = smoothstep(0.8, -0.8, down) * (1 - b.wing)
    p(head, green, 1.3)
    # El brillo de la cabeza, más azulado por arriba.
    p(head * smoothstep(b.y0 + 24, b.y0 + 4, Y) * 0.55, (44, 146, 112), 1.0)
    if b.view == 'profile' and b.r != 5:
        # Lo negro de debajo de la cola.
        p(ellipse(X, Y, ex + 54, ey + 47, 10, 7, 4) * (1 - b.wing) * (1 - 0.8 * b.tail), (58, 56, 64), 1.0)
    # El espejuelo azul entre dos rayas blancas.
    if b.open and b.view == 'back':
        solid = b.cell[..., 3] > 120
        low = np.where(solid.any(0), CELL - 1 - np.argmax(solid[::-1], 0), 0)[None, :]
        # El borde de las plumas, alisado: el espejuelo no sigue cada punta.
        rise = cv2.GaussianBlur(low.astype(np.float32), (0, 0), sigmaX=5) - Y
        span = smoothstep(33, 36, side) * smoothstep(60, 56, side)
        p(span * b.wing * smoothstep(3, 6, rise) * smoothstep(20, 17, rise), WHITE, 1.4)
        p(span * b.wing * smoothstep(6, 8.5, rise) * smoothstep(17, 14.5, rise), (52, 86, 178), 1.6)
    elif b.view == 'profile' and b.r != 5:
        mark = [(ex + 31, ey + 34), (ex + 41, ey + 39), (ex + 54, ey + 43)]
        p(blur(stroke(mark, 9.5), 0.9) * b.wing * smoothstep(ex + 53, ex + 47, X), WHITE, 1.5)
        p(blur(stroke(mark, 5.4), 0.7) * b.wing * smoothstep(ex + 51, ex + 45, X), (52, 86, 178), 1.6)
    elif b.view == 'profile':
        mark = [(103, 125), (113, 129), (126, 134)]
        p(blur(stroke(mark, 9.5), 0.9) * b.wing * smoothstep(125, 119, X), WHITE, 1.5)
        p(blur(stroke(mark, 5.4), 0.7) * b.wing * smoothstep(123, 117, X), (52, 86, 178), 1.6)
    if b.r != 5:
        p(b.beak, green, 0.4, 0)
    elif b.view == 'profile':
        # Dormido, el pico fino del modelo no asoma por detrás del suyo.
        tip = smoothstep(47, 45, X + 0.5 * (Y - 140)) * smoothstep(130, 133, Y)
        b.cell[..., 3] = (b.cell[..., 3] * (1 - tip)).astype(np.uint8)
        p.cell = b.cell
        p(b.beak, green, 0.4, 0)
    p(b.feet, (240, 132, 38), 1.4, 0)
    p(b.lids, (8, 40, 28), 0.2, 0)
    p.keep(b.eyes)
    out = p.done()
    if b.view == 'profile':
        return duck_bill(out, (ex - 14, ey + 5), (ex - 41, ey + 11), 8.2) if b.r != 5 else duck_bill(out, (60, 133), (36, 146), 8)
    if b.view == 'front':
        bx, by = b.beak_at
        return duck_bill(out, (bx, by - 5), (bx, by + 11), 11, front=True)
    return out


# ---------------------------------------------------------------------------
# Modelo de la lavandera

WAGTAIL = {
    'dark': [(20, 19, 23), (48, 45, 51)],
    'grey': [(85, 80, 88), (121, 115, 122), (162, 154, 158)],
    'white': [(203, 195, 196), (240, 236, 234)],
}


def alondra(cell, r, c, wings=True):
    view = view_of(r, c)
    lab, alpha = lab_of(cell[..., :3]), cell[..., 3]
    y0 = np.nonzero((alpha > 100).any(1))[0].min()
    ex, ey, eyes = MIDDLE, y0 + 34, []
    if view == 'profile' and r != 5:
        found = [q for q in pupils_of(lab, alpha, y0 + 50) if 45 < q[0] < 80]
        ex, ey = found[0] if found else (63.0, 101.0)
        eyes = [(ex, ey)]
        dx, dy = ex - 59.5, ey - 93
        cell = resize_along(cell, (129 + dx, 134 + dy), (174 + dx, 157 + dy), 0.72)
        cell[(X > 146) & (Y > 90) & (Y < 116) & (c == 2)] = 0
    elif view == 'profile':
        ex, ey = 72, 124
    elif view == 'front' and r != 5:
        eyes = [q for q in pupils_of(lab, alpha, y0 + 0.62 * 105) if y0 + 26 < q[1] < y0 + 46 and 10 < abs(q[0] - MIDDLE) < 26][:2]
    detail, k = local_detail(cell, WAGTAIL)
    dark, grey, white = k['dark'], k['grey'], k['white']
    side = np.abs(X - MIDDLE)
    p = Canvas(cell, detail)
    back, buff, belly, deep = (158, 122, 84), (232, 210, 174), (244, 234, 214), (84, 62, 44)
    marks = streaks(4, 1.0, 2.4, 0.75)
    p(np.ones_like(X), back, 1.5)
    p(white, belly, 1.0)
    # La cabeza y el pecho, ante; el píleo, pardo y rayado.
    if view == 'profile':
        head = smoothstep(ey + 40, ey + 24, Y) * smoothstep(ex + 34, ex + 24, X) if r != 5 else smoothstep(146, 136, Y) * smoothstep(100, 92, X)
        throat = dark * (smoothstep(ey + 9, ey + 11, Y) * smoothstep(ex + 30, ex + 26, X) if r != 5 else 0)
        crown = dark * (smoothstep(ey + 8, ey + 4, Y) * smoothstep(ex - 12, ex - 8, X) if r != 5 else smoothstep(118, 114, Y - 0.35 * (X - 80)) * smoothstep(125, 118, X))
        beak = dark * (smoothstep(ex - 13, ex - 15, X) if r != 5 else smoothstep(56, 52, X + 0.7 * (Y - 138)) * smoothstep(126, 130, Y))
        tail = smoothstep(ex + 62, ex + 66, X) * smoothstep(ey + 34, ey + 38, Y) if r != 5 else smoothstep(134, 138, X) * smoothstep(136, 140, Y)
        feet = smoothstep(y0 + 85, y0 + 88, Y) * smoothstep(ex + 58, ex + 52, X) * (1 - white) if r != 5 else np.zeros_like(X)
        breast = ellipse(X, Y, ex - 2, ey + 28, 20, 14, 5) if r != 5 else np.zeros_like(X)
        cheek = ellipse(X, Y, ex + 15, ey + 7, 11, 8, 4) if r != 5 else np.zeros_like(X)
    elif view == 'front':
        bx, by = (MIDDLE, y0 + (41 if r == 3 else 38)) if r != 5 else ({2: 75, 3: 75, 4: 68}[c], 139)
        head = smoothstep(y0 + 66, y0 + 54, Y) * smoothstep(38, 33, side)
        throat = dark * smoothstep(by + 5, by + 8, Y) * smoothstep(30, 27, np.abs(X - bx)) * (r != 5)
        crown = dark * smoothstep(y0 + 27, y0 + 23, Y - 0.1 * side) if r != 5 else dark * smoothstep(y0 + 36, y0 + 30, Y - 0.1 * side)
        beak = dark * smoothstep(12, 10, np.abs(X - bx)) * smoothstep(12, 10, np.abs(Y - by)) * (1 - throat)
        tail = np.zeros_like(X)
        feet = smoothstep(y0 + 91, y0 + 93, Y) * (1 - white) * (r != 5)
        breast = ellipse(X, Y, bx, by + 20, 27, 12, 5) if r != 5 else np.zeros_like(X)
        cheek = np.maximum(ellipse(X, Y, bx - 27, by + 6, 7, 8, 4), ellipse(X, Y, bx + 27, by + 6, 7, 8, 4)) if r != 5 else np.zeros_like(X)
    else:
        head = throat = beak = feet = breast = cheek = np.zeros_like(X)
        crown = dark * smoothstep(y0 + 32, y0 + 28, Y)
        tail = smoothstep(21, 19, side) * smoothstep(y0 + 66, y0 + 70, Y) * (1 - white) * (0 if (r, c) == (5, 7) else 1)
    p(white * head, buff, 0.8)
    p(throat, buff, 0.5)
    p(cheek * (1 - crown), (196, 162, 120), 0.7)
    p(breast * marks * (1 - dark * (1 - throat)), deep, 0.5)
    p(crown, (150, 112, 74), 1.4)
    p(crown * streaks(8, 1.1, 1.8, 0.55), deep, 0.6)
    # Las plumas del lomo y de las alas, con el centro oscuro; las franjas blancas, ante.
    under = np.zeros_like(X)
    if view == 'front' and r != 5:
        under = smoothstep(30, 27, side) * smoothstep(y0 + 62, y0 + 68, Y) * (1 - feet)
    elif view == 'profile':
        under = smoothstep(ex + 44, ex + 36, X) * smoothstep(ey + 34, ey + 38, Y) * (1 - feet) if r != 5 else smoothstep(146, 149, Y) * smoothstep(128, 122, X)
    p(under * (1 - white), (222, 204, 178), 0.6)
    flank = grey * (1 - crown) * (1 - tail) * (1 - under)
    p(flank * streaks(6, 1.3, 2.2, 0.8) * 0.8, deep, 0.8)
    folded = np.zeros_like(X)
    if view == 'profile' and r != 5:
        folded = poly([(x + ex - 59.5, y + ey - 93) for x, y in flight.MODELS['lavandera']['folded']])
    elif view == 'profile':
        folded = smoothstep(92, 96, X) * smoothstep(110, 114, Y) * smoothstep(146, 142, Y)
    elif view == 'back':
        folded = smoothstep(22, 24, side) * smoothstep(y0 + 40, y0 + 46, Y)
    elif r != 5:
        folded = smoothstep(31, 33, side) * smoothstep(y0 + 42, y0 + 48, Y)
    p(folded * dark, (112, 84, 58), 1.6)
    p(folded * white, buff, 0.5)
    if (alpha[:, :30] > 100).any() and view != 'profile':
        p(smoothstep(33, 36, side) * white, (202, 172, 132), 1.6)
    elif view == 'back':
        p(white * smoothstep(y0 + 60, y0 + 50, Y), buff, 0.8)
    if not wings:
        p(folded, back, 0.2)
    p(tail * (1 - white), deep, 1.4)
    p(tail * white, WHITE, 0.5)
    p(beak, (128, 102, 84), 1.6, 0)
    p(feet, (198, 148, 124), 1.4, 0)
    if not eyes and view != 'back':
        lids = dark * (1 - beak) * (1 - crown) * (smoothstep(18, 16, np.abs(Y - ey - 5)) * smoothstep(16, 14, np.abs(X - 70)) if view == 'profile'
                                                   else smoothstep(9, 11, np.abs(X - bx)) * smoothstep(38, 34, np.abs(X - bx - (4 if r == 5 else 0))) * smoothstep(by - 18, by - 15, Y) * smoothstep(by + 6, by + 3, Y))
        p(lids, (46, 34, 28), 0.2, 0)
    # El ojo, con su anillo claro.
    ring = np.zeros_like(X)
    for x, y in eyes:
        d = np.hypot(X - x, Y - y)
        p(smoothstep(13.6, 12.4, d), (250, 240, 220), 0.3, 0)
        ring = np.maximum(ring, smoothstep(10.6, 9.4, d))
    p.keep(ring)
    out = p.done()
    # La crestita, levantada.
    brown, light = (140, 104, 68), (196, 160, 116)
    if view == 'profile':
        x, y = (ex + 12, ey - 25) if r != 5 else (78, 92)
        shape = [((11, 10), (22, 3), (30, 1)), ((3, 8), (14, -5), (26, -8)), ((-6, 8), (0, -9), (16, -15))]
    else:
        x, y = (MIDDLE if r != 5 or view == 'back' else 86), y0 + 6
        shape = [((-7, 6), (-12, -2), (-10, -10)), ((7, 6), (12, -2), (13, -9)), ((0, 6), (-3, -8), (4, -16))]
    return crest(out, [(*[(x + u, y + v) for u, v in pts], w, col) for pts in shape for w, col in ((12, brown), (4, light))])


# ---------------------------------------------------------------------------
# Modelo del cernícalo

KESTREL = {
    'grey': [(133, 128, 144), (165, 164, 181), (108, 104, 122)],
    'rufous': [(210, 130, 85), (174, 104, 72), (225, 150, 110)],
    'cream': [(237, 217, 194), (222, 190, 150), (246, 236, 222)],
    'brown': [(112, 90, 90), (138, 114, 112), (90, 70, 68)],
    'yellow': [(240, 172, 30), (200, 120, 16)],
    'dark': [(38, 29, 30)],
}


class Kestrel:
    """Las partes de una casilla del cernícalo, sin sus motas."""

    def __init__(self, cell, r, c):
        self.r, self.c, self.view, self.cell = r, c, view_of(r, c), cell
        alpha = cell[..., 3]
        self.y0 = y0 = np.nonzero((alpha > 100).any(1))[0].min()
        zero = np.zeros_like(X)
        self.awake = eyes_of(cell, r, c)
        self.eyes = zero
        for x, y, rad in self.awake:
            self.eyes = np.maximum(self.eyes, smoothstep(rad + 0.4, rad - 0.8, np.hypot(X - x, Y - y)))
        self.detail, k = local_detail(cell, KESTREL)
        # Cada mota, del color de lo que la rodea.
        names = [n for n in KESTREL if n != 'dark']
        soft = np.stack([blur(k[n], 2.6) * (0.6 if n == 'brown' else 1) for n in names])
        kind = soft.argmax(0)
        part = {n: blur((kind == i).astype(np.float32), 0.9) for i, n in enumerate(names)}
        self.spots = k['dark'] * (1 - self.eyes)
        lab = lab_of(cell[..., :3])
        chroma = np.hypot(lab[..., 1], lab[..., 2])
        # El pico y las patas, por el amarillo de verdad.
        gold = blur(((lab[..., 2] > 45) & (chroma > 50)).astype(np.uint8), 0.7)
        gold = np.clip(cv2.dilate(gold, np.ones((3, 3), np.uint8)), 0, 1) * (1 - self.eyes)
        side = np.abs(X - MIDDLE)
        if self.view == 'profile' and r != 5:
            self.ex, self.ey, _ = self.awake[0] if self.awake else (64, 101, 0)
        elif self.view == 'front' and r != 5:
            self.ex, self.ey = MIDDLE - 1, y0 + (53 if r == 3 else 51)
        else:
            self.ex, self.ey = {'profile': (62, 128), 'front': (78, 124), 'back': (MIDDLE, y0 + 20)}[self.view]
        ex, ey = self.ex, self.ey
        if self.view == 'profile' and r != 5:
            at = smoothstep(ex - 12, ex - 15, X) * smoothstep(17, 15, np.abs(Y - ey - 5))
            self.beak = at * np.clip(gold + self.spots, 0, 1)
            self.tail = smoothstep(ex + 62, ex + 66, X) * smoothstep(ey + 32, ey + 37, Y) * (1 - part['rufous'])
        elif self.view == 'profile':
            self.beak = gold * smoothstep(66, 63, X) * smoothstep(149, 146, Y + 0.2 * X - 10)
            self.tail = smoothstep(148, 152, X) * smoothstep(130, 134, Y)
        elif self.view == 'front':
            by = ey + 13 if r != 5 else 138
            self.beak = np.clip(gold + self.spots * (np.abs(X - ex) < 9), 0, 1) * smoothstep(14, 12, np.abs(X - ex)) * smoothstep(13, 11, np.abs(Y - by))
            self.tail = zero
        else:
            self.beak = zero
            self.tail = smoothstep(16, 14, side) * smoothstep(y0 + 74, y0 + 78, Y) * (0 if (r, c) == (5, 7) else 1)
        self.feet = np.clip(gold - self.beak, 0, 1) * smoothstep(y0 + 80, y0 + 84, Y)
        free = (1 - self.tail)
        head, belly, mantle, quills = (part[n] * free for n in ('grey', 'cream', 'rufous', 'brown'))
        # Lo gris y lo crema del ala no son cabeza ni barriga: [plumes] son plumas de vuelo y [cloak], lomo.
        plumes = cloak = zero
        if self.view == 'profile' and r != 5:
            cloak = smoothstep(ex + 34, ex + 38, X) * smoothstep(ey - 12, ey - 6, Y) * smoothstep(ey + 24, ey + 20, Y)
            plumes = smoothstep(ex + 48, ex + 52, X) * smoothstep(ey + 40, ey + 34, Y - 0.4 * (X - ex - 60))
            if r == 0:
                plumes = np.maximum(plumes, smoothstep(-6, 6, (X - 78) - 1.1 * (Y - 62)) * smoothstep(82, 74, Y) * (c in (0, 4)))
            head = head * smoothstep(ex + 52, ex + 48, X)
            quills = np.clip(quills + part['grey'] * free * smoothstep(ex + 48, ex + 52, X), 0, 1)
        elif self.view == 'profile':
            # Con la caída del hombro, no en vertical: la nuca se funde con el lomo.
            cloak = smoothstep(120, 132, X + 0.55 * (Y - 75) + 2 * noise(4, 4, 9)) * smoothstep(136, 132, Y)
            plumes = smoothstep(128, 132, X) * smoothstep(118, 122, Y)
        elif self.view == 'front':
            plumes = smoothstep(45, 48, side) * (r != 5)
            cloak = smoothstep(46, 49, side) * smoothstep(132, 128, Y) * (r == 5)
        else:
            skull = smoothstep(40, 36, side) * smoothstep(y0 + 42, y0 + 36, Y)
            cloak = (1 - skull) * smoothstep(y0 + 60, y0 + 54, Y) * smoothstep(48, 44, side)
            plumes = (1 - skull) * (1 - cloak)
        if self.view == 'back':
            head, belly = np.clip(head + belly, 0, 1), zero
        elif r != 5 and self.view == 'profile':
            # La brida, entre el ojo y el pico, es cabeza.
            lores = belly * smoothstep(ey + 1, ey - 3, Y)
            head, belly = np.clip(head + lores, 0, 1), belly - lores
        elif r == 5:
            nape = belly * smoothstep(118, 113, Y)
            mantle, belly = np.clip(mantle + nape, 0, 1), belly - nape
        odd = head + belly
        head, belly = (m * (1 - np.maximum(plumes, cloak)) for m in (head, belly))
        mantle = np.clip(mantle + odd * cloak * (1 - plumes), 0, 1)
        quills = np.clip(quills + odd * plumes, 0, 1)
        # Lo pardo de debajo de la barriga es su sombra.
        if self.view != 'back':
            shade = (smoothstep(ex + 40, ex + 34, X) * smoothstep(ey + 40, ey + 46, Y) if self.view == 'profile' and r != 5 else
                     smoothstep(38, 34, side) * smoothstep(ey + 40, ey + 46, Y) if r != 5 else smoothstep(150, 154, Y) * smoothstep(124, 118, X))
            belly = np.clip(belly + (mantle + quills + head) * shade, 0, 1)
            head, mantle, quills = (m * (1 - shade) for m in (head, mantle, quills))
        self.head, self.belly, self.mantle, self.quills = head, belly, mantle, quills
        self.open = bool((alpha[:, :30] > 100).any()) and r != 5 and self.view != 'profile'
        self.lids = zero
        if not self.awake and self.view != 'back':
            d = blur((lab[..., 0] < 30).astype(np.uint8), 0.5)
            if self.view == 'profile':
                self.lids = d * smoothstep(92, 88, X) * smoothstep(y0 + 50, y0 + 58, Y) * (1 - self.beak) * smoothstep(143, 139, Y)
            else:
                self.lids = d * smoothstep(38, 34, np.abs(X - ex - (5 if r == 5 else 0))) * smoothstep(9, 11, np.abs(X - ex)) * smoothstep(21, 18, np.abs(Y - (ey + 5 if r == 5 else ey + 2)))

    def canvas(self, flat):
        """[flat]: cuánto se borran las motas (0, nada; 1, del todo)."""
        plain = flat * np.clip(1 - self.quills - self.tail - self.beak - self.feet - 0.6 * self.head, 0, 1)
        return Canvas(self.cell, np.where(self.detail < 0, self.detail * (1 - plain), self.detail))

    def finish(self, p, beak, feet, lid=(24, 22, 26)):
        p(self.beak, beak, 1.1, 0)
        p(self.feet, feet, 1.1, 0.05)
        p(self.lids, lid, 0.2, 0)
        p.keep(self.eyes)
        return p.done()


def halcon(b):
    p = b.canvas(0.8)
    slate, hood, pale = (112, 124, 146), (58, 64, 82), (244, 238, 228)
    p(np.ones_like(X), slate, 1.0)
    p.mix((b.belly, pale, 0.8), (b.mantle, slate, 1.0), (b.quills, (74, 80, 98), 1.4), (b.head, hood, 1.0), (b.tail, (92, 102, 124), 0.9))
    # El barrado fino del pecho y la barriga.
    ex, ey = b.ex, b.ey
    wave = Y + 1.6 * noise(3, 5, 5) + (0.10 * (X - ex) if b.view == 'profile' else -0.006 * (X - ex) ** 2)
    low = smoothstep(ey + 24, ey + 30, Y) if b.r != 5 else smoothstep(140, 145, Y)
    p(b.belly * low * smoothstep(0.35, 0.75, np.sin(wave * 2 * np.pi / 6.2)) * smoothstep(-0.7, 0.1, noise(12, 3, 1)), hood, 0.4)
    # Las mejillas blancas y la bigotera.
    if b.view == 'profile' and b.r != 5:
        p(ellipse(X, Y, ex + 4, ey + 17, 24, 11, 2.5) * smoothstep(ex - 19, ex - 15, X), pale, 0.6)
        p(ellipse(X, Y, ex - 5, ey + 21, 6.5, 13, 2), hood, 0.6)
    elif b.view == 'front' and b.r != 5:
        p(ellipse(X, Y, ex, ey + 18, 37, 12, 3), pale, 0.6)
        for s in (-1, 1):
            p(ellipse(X, Y, ex + s * 21, ey + 19, 6, 12, 2), hood, 0.6)
    p(b.tail * smoothstep(0.2, 0.6, np.sin((Y if b.view == 'back' else X * 0.75 + Y * 0.65) * 2 * np.pi / 7)), hood, 0.5)
    ring = np.zeros_like(X)
    for x, y, rad in b.awake:
        # El anillo amarillo del ojo.
        ring = np.maximum(ring, smoothstep(rad + 1.9, rad + 0.9, np.hypot(X - x, Y - y)))
    p(ring, (246, 194, 40), 0.2, 0)
    out = b.finish(p, (246, 196, 52), (246, 190, 40))
    return out


def camachuelo(b):
    p = b.canvas(1.0)
    rose, grey = (232, 88, 78), (146, 152, 168)
    p(np.ones_like(X), rose, 0.9)
    p.mix((b.belly + b.head, rose, 0.9), (b.mantle, grey, 0.9), (b.quills, (44, 42, 54), 1.6), (b.tail, (40, 38, 50), 1.0))
    ex, ey = b.ex, b.ey
    # El capirote negro llega hasta el ojo; por debajo, la mejilla roja.
    if b.view == 'profile' and b.r != 5:
        cap = smoothstep(3, -3, (Y - ey - 2) + 0.42 * (X - ex - 12))
        chin = np.maximum(ellipse(X, Y, ex - 17, ey + 12, 9, 10), ellipse(X, Y, ex - 17, ey - 7, 9, 9))
        p(b.head * smoothstep(-3, 3, (Y - ey + 14) + 0.6 * (X - ex - 34)) * smoothstep(ex + 12, ex + 20, X), grey, 0.9)
    elif b.view == 'front' and b.r != 5:
        cap = smoothstep(3, -3, Y - ey - 3 + 0.2 * np.abs(X - ex))
        chin = np.maximum(ellipse(X, Y, ex, ey + 14, 11, 9), ellipse(X, Y, ex, ey - 2, 9, 11))
    elif b.view == 'back':
        cap, chin = np.ones_like(X), np.zeros_like(X)
    else:
        cap = smoothstep(3, -3, Y - (112 if b.view == 'profile' else 110) + 0.25 * (X - 70) * (b.view == 'profile'))
        chin = np.zeros_like(X)
    p(np.clip(b.head * 2.4, 0, 1) * cap, (42, 40, 50), 0.9)
    p(chin, (42, 40, 50), 0.7)
    # La franja blanca del ala.
    if b.view == 'profile' and b.r != 5:
        p(stroke([(ex + 30, ey + 28), (ex + 44, ey + 33), (ex + 58, ey + 34)], 5) * np.clip(b.mantle + b.quills, 0, 1), WHITE, 0.6)
    elif b.view == 'back':
        if b.open:
            far = np.abs(X - MIDDLE) + 0.5 * (Y - b.y0 - 40)
            p(smoothstep(3.6, 1.6, np.abs(far - 52)) * b.quills * smoothstep(37, 41, np.abs(X - MIDDLE)), (232, 232, 236), 2.0)
    if b.view == 'back' and (b.r, b.c) != (5, 7):
        p(ellipse(X, Y, MIDDLE, b.y0 + 73, 17, 7, 3) * (1 - b.tail), WHITE, 0.7)
    return b.finish(p, (92, 90, 102), (150, 112, 104), (22, 20, 26))


def quebrantahuesos(b):
    p = b.canvas(1.0)
    rust, cream, slate = (232, 152, 84), (250, 232, 200), (66, 66, 78)
    p(np.ones_like(X), rust, 0.9)
    p.mix((b.belly, rust, 0.9), (b.mantle, slate, 1.0), (b.quills, (46, 46, 56), 1.5), (b.head, cream, 0.8), (b.tail, (48, 48, 58), 1.0))
    # Las plumas del lomo, con el raquis claro.
    p(b.mantle * streaks(6, 0.8, 2.4, 1.4) * 0.7, (206, 196, 186), 0.5)
    ex, ey = b.ex, b.ey
    # El antifaz negro y las barbas.
    if b.view == 'profile' and b.r != 5:
        x, y, rad = b.awake[0]
        p(smoothstep(rad + 3.4, rad + 2.2, np.hypot(X - x, Y - y)) * smoothstep(x + 4, x - 6, X), BLACK, 0.5, 0)
        p(stroke([(x - 14, y - 8), (x - 4, y - 19), (x + 8, y - 21)], 3.2), BLACK, 0.5, 0)
        beard = [((x - 20, y + 13), (x - 23, y + 30)), ((x - 17, y + 14), (x - 17, y + 32)), ((x - 14, y + 15), (x - 12, y + 29))]
    elif b.view == 'front' and b.r != 5:
        for x, y, rad in b.awake:
            p(smoothstep(rad + 3.2, rad + 2.0, np.hypot(X - x, Y - y)) * smoothstep(24, 14, np.abs(X - ex)), BLACK, 0.5, 0)
        beard = [((ex + s * 4, ey + 18), (ex + s * 5, ey + 34 - 3 * abs(s))) for s in (-1, 0, 1)]
    elif b.view == 'front':
        beard = [((ex + s * 4, 145), (ex + s * 6, 158)) for s in (-1, 0, 1)]
    else:
        beard = []
    for root, tip in beard:
        p(poly([(root[0] - 3.6, root[1] - 2), (root[0] + 3.6, root[1] - 2), (root[0] * 0.4 + tip[0] * 0.6 + 2, root[1] * 0.4 + tip[1] * 0.6), tip, (root[0] * 0.4 + tip[0] * 0.6 - 2, root[1] * 0.4 + tip[1] * 0.6)]), BLACK, 0.3, 0)
    out = b.finish(p, (88, 88, 100), (148, 148, 158))
    # El borde rojo del ojo.
    if b.awake:
        q = Canvas(out, np.zeros_like(X))
        q.keep(np.ones_like(X))
        for x, y, rad in b.awake:
            d = np.hypot(X - x, Y - y)
            q(smoothstep(rad - 1.6, rad - 0.9, d) * smoothstep(rad + 0.7, rad, d) * 0.75, (206, 40, 36), 0, 0)
        out = q.done()
    return out


# ---------------------------------------------------------------------------
# Modelo de la paloma

DOVE = {'white': [(242, 244, 247), (222, 226, 233), (203, 205, 212), (179, 174, 181)], 'red': [(223, 91, 97), (170, 60, 66)], 'dark': [(27, 16, 16), (90, 60, 60)]}


def perdiz(cell, r, c):
    view = view_of(r, c)
    lab, alpha = lab_of(cell[..., :3]), cell[..., 3]
    y0 = np.nonzero((alpha > 100).any(1))[0].min()
    awake = eyes_of(cell, r, c)
    eyes = ring = brow = np.zeros_like(X)
    for x, y, rad in awake:
        d = np.hypot(X - x, Y - y)
        eyes = np.maximum(eyes, smoothstep(rad + 0.4, rad - 0.8, d))
        ring = np.maximum(ring, smoothstep(rad + 2.6, rad + 1.4, d))
        # La ceja blanca, siguiendo el ojo por arriba.
        brow = np.maximum(brow, smoothstep(rad + 2.0, rad + 3.0, d) * smoothstep(rad + 6.4, rad + 5.2, d) * smoothstep(y - 5, y - 9, Y))
    detail, k = local_detail(cell, DOVE)
    red = np.clip(cv2.dilate(blur((lab[..., 1] > 16).astype(np.uint8), 0.6), np.ones((3, 3), np.uint8)), 0, 1) * (1 - eyes)
    if view == 'back':
        red = red * smoothstep(y0 + 80, y0 + 84, Y)
    p = Canvas(cell, detail)
    brown, blue, buff, chestnut = (166, 130, 100), (158, 172, 194), (240, 188, 120), (168, 76, 44)
    p(np.ones_like(X), brown, 1.3)
    side = np.abs(X - MIDDLE)
    zero = np.zeros_like(X)
    flank, wing = zero, zero
    raised = r == 0
    if view == 'profile' and r != 5:
        ex, ey = awake[0][:2] if awake else (64, 97)
        tail = smoothstep(ex + 62, ex + 66, X - 0.35 * (Y - ey - 45)) * smoothstep(ey + 32, ey + 36, Y)
        if r == 0 and c in (2, 6):
            # El ala bajada tapa la raíz de la cola.
            tail = tail * smoothstep(ex + 84, ex + 90, X)
        reach = ex + (40 if r == 0 and c in (2, 6) else 58)
        under = smoothstep(-3, 3, (Y - ey - 22) - 0.32 * (X - ex)) * (1 - tail) * smoothstep(reach + 4, reach - 2, X)
        wing = ellipse(X, Y, ex + 46, ey + 24, 25, 17, 2) if not raised and c != 2 else zero
        p(under * (1 - wing), buff, 0.9)
        breast = ellipse(X, Y, ex - 2, ey + 34, 30, 15, 5) * under
        p(breast * (1 - wing), blue, 0.8)
        flank = ellipse(X, Y, ex + 30, ey + 46, 31, 15, 2) * (1 - wing) * (1 - tail) * under
        throat, gx, gy, rx, ry = 1, ex - 4, ey + 11, 25, 17
        crown = smoothstep(ey - 12, ey - 17, Y - 0.25 * (X - ex)) * smoothstep(ex + 46, ex + 14, X)
    elif view == 'front' and r != 5:
        ex, ey = 87, y0 + 52
        tail = zero
        belly = smoothstep(ey + 14, ey + 18, Y) * smoothstep(40, 38, side)
        p(belly, buff, 0.9)
        p(ellipse(X, Y, ex, ey + 32, 32, 13, 5) * belly, blue, 0.8)
        flank = belly * smoothstep(20, 23, side) * smoothstep(ey + 27, ey + 31, Y)
        throat, gx, gy, rx, ry = 1, ex, ey + 14, 26, 15
        crown = smoothstep(ey - 16, ey - 22, Y) * smoothstep(40, 38, side)
    elif view == 'back':
        ex, ey = MIDDLE, y0 + 40
        tail = smoothstep(16, 14, side) * smoothstep(y0 + 78, y0 + 82, Y) * (0 if c == 7 and r == 5 else 1)
        throat, gx, gy, rx, ry = 0, ex, ey, 1, 1
        crown = smoothstep(y0 + 38, y0 + 24, Y) * smoothstep(40, 26, side)
        if not (alpha[:, :36] > 100).any():
            flank = smoothstep(26, 30, side) * smoothstep(y0 + 88, y0 + 92, Y) * (1 - tail)
    else:
        ex, ey = (66, 128) if view == 'profile' else (78, 122)
        tail = smoothstep(150, 154, X) * smoothstep(134, 138, Y) if view == 'profile' else zero
        belly = smoothstep(138, 144, Y) * (smoothstep(118, 112, X) if view == 'profile' else 1)
        p(belly, blue, 0.8)
        flank = (ellipse(X, Y, 104, 152, 26, 12, 2) * smoothstep(138, 142, Y) if view == 'profile' else np.maximum(ellipse(X, Y, 120, 150, 14, 14, 2), ellipse(X, Y, 40, 150, 10, 13, 2)))
        throat, (gx, gy, rx, ry) = 1, ((50, 136, 27, 15) if view == 'profile' else (78, 139, 28, 14))
        crown = smoothstep(112, 94, Y) * smoothstep(120, 84, X) if view == 'profile' else smoothstep(108, 92, Y) * smoothstep(52, 34, np.abs(X - 84))
    # Los flancos: barras blancas, negras y castañas.
    way = X + 0.35 * Y if view != 'front' else X - 0.5 * np.sign(X - ex) * Y
    turn = np.mod(way + 0.8 * noise(3, 4, 4), 10.5) / 10.5
    p(flank, (236, 232, 222), 0.7)
    p(flank * smoothstep(0.42, 0.5, turn) * smoothstep(0.7, 0.62, turn), BLACK, 0.5)
    p(flank * smoothstep(0.62, 0.7, turn), chestnut, 0.7)
    p(wing, (158, 122, 92), 1.4)
    p(crown, (150, 104, 74), 1.1)
    p(brow * (1 - eyes), WHITE, 0.5)
    if throat:
        # La garganta blanca, su collar negro y las motas que caen de él.
        free = (1 - wing) * smoothstep(-2, 2, Y - (ey - 3 if awake and view == 'profile' else ey - 8 if awake else ey + 15 if r != 5 else 131))
        d = np.hypot((X - gx) / rx, (Y - gy) / ry)
        collar = smoothstep(1.42, 1.34, d) * free
        p(smoothstep(1.95, 1.85, d) * smoothstep(1.2, 1.4, d) * smoothstep(gy, gy + 5, Y) * free * streaks(4, 1.1, 1.9, 0.75), BLACK, 0.5)
        p(collar, BLACK, 0.6)
        p(smoothstep(1.08, 1.0, d) * free, WHITE, 0.6)
    p(tail, (196, 98, 58), 0.9)
    p(ring, (216, 44, 44), 0.2, 0)
    lids = zero
    if not awake and view != 'back':
        d = blur((lab[..., 0] < 42).astype(np.uint8), 0.5) * (1 - red)
        lids = d * (smoothstep(94, 90, X) if view == 'profile' else smoothstep(40, 36, np.abs(X - ex - 3))) * smoothstep(y0 + 36, y0 + 44, Y) * smoothstep(146, 142, Y)
    p(lids, (30, 24, 26), 0.2, 0)
    p(red, (222, 48, 46), 1.2, 0)
    p.keep(eyes)
    return p.done()


# ---------------------------------------------------------------------------

def swallow_sheet(painter):
    return 'golondrina', lambda cell, r, c, wings=True: painter(Swallow(cell, r, c, wings)), 'golondrina'


# Hoja -> modelo del que sale, cómo se pinta una casilla y, si el vuelo de perfil se monta, con qué modelo de ala.
SPECIES = {
    'colirrojo': swallow_sheet(colirrojo),
    'carbonero': swallow_sheet(carbonero),
    'herrerillo': swallow_sheet(herrerillo),
    'capuchino': swallow_sheet(capuchino),
    'oropendola': swallow_sheet(oropendola),
    'gaviota': swallow_sheet(gaviota),
    'mosquitero': swallow_sheet(mosquitero),
    'anade': swallow_sheet(anade),
    'alondra': ('lavandera', alondra, 'lavandera'),
    'halcon': ('kestrel', lambda cell, r, c: halcon(Kestrel(cell, r, c)), None),
    'camachuelo': ('kestrel', lambda cell, r, c: camachuelo(Kestrel(cell, r, c)), None),
    'quebrantahuesos': ('kestrel', lambda cell, r, c: quebrantahuesos(Kestrel(cell, r, c)), None),
    'perdiz': ('white_dove', perdiz, None),
}


def build(name):
    model, painter, wings = SPECIES[name]
    base = load(model)
    out = np.zeros_like(base)
    for r, c, sl in cells(base):
        if r or not wings:
            out[sl] = painter(base[sl].copy(), r, c)
    if wings:
        # El vuelo: el cuerpo de pie, pintado sin el ala plegada, y el ala abierta de espaldas.
        flying = out.copy()
        flying[CELL:2 * CELL, :CELL] = painter(base[CELL:2 * CELL, :CELL].copy(), 1, 0, False)
        out[:CELL, :8 * CELL] = flight.flight_row(flying, {**flight.MODELS[wings], 'folded': [(0, 0), (1, 0), (1, 1)]})
        out = flight.fold_front(out)
    return out


def main(names):
    for name in names or SPECIES:
        Image.fromarray(build(name)).save(os.path.join(os.environ.get('OUT', DRAWABLE), f'pet_{name}.png'), optimize=True)
        print(name)


if __name__ == '__main__':
    main(sys.argv[1:])
