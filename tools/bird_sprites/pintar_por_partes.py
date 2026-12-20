"""Hojas de especies pintadas por partes sobre la base que mejor les va de forma.

Como rasgos_especies.py (que pinta sobre el cernícalo), pero cada especie parte de la hoja de
forma más parecida y la herramienta busca en ella las partes (cabeza, alas, cola, pico, patas)
según cómo es esa base:

- **Gaviota reidora**, sobre el **martín pescador** (cabeza grande, cola corta; sus azules, naranjas
  y blancos separan bien alas, cuerpo y cuello). El pico se acorta y se pinta de rojo.
- **Curruca cabecinegra**, sobre la **lavandera** (fina, de cola larga y pico fino; su negro, blanco
  y gris separan bien capucha, garganta, espalda y alas).
- **Mito** y **ánade real**, sobre el **pájaro de referencia** (la bola de plumón): como es todo
  del mismo azul, las partes salen de la forma (el "cuerpo" es la silueta sin alas, cola, moño ni
  patas, que se quitan con una apertura morfológica) y de dónde están los ojos y el pico. Al mito
  se le alarga la cola de perfil; al ánade se le dibuja un pico de pato.

Cada parte toma su color conservando el sombreado de la base (ver rasgos_especies.Canvas).

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/pintar_por_partes.py              # todas
    python3 tools/bird_sprites/pintar_por_partes.py gaviota      # solo esas
    PREVIEW=dir python3 tools/bird_sprites/pintar_por_partes.py  # además, vistas previas
Ver docs/sprites-de-pajaros.md.
"""
import os
import sys

import cv2
import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from recolor_species import CELL, DRAWABLE  # noqa: E402
from rasgos_especies import Canvas, lab_of, smoothstep, soft  # noqa: E402
import garza_bueyera  # noqa: E402

# Casillas dormidas: hacia dónde mira cada una (no se ven los ojos).
SLEEP_VIEW = {0: 'profile', 1: 'profile', 6: 'profile', 2: 'front', 3: 'front', 4: 'front',
              5: 'back', 7: 'back'}


def view_of(r, c):
    if r == 5:
        return SLEEP_VIEW.get(c, 'profile')
    if r in (4, 7):
        return 'back'
    if r in (3, 6):
        return 'front'
    return 'profile'


def disk(r):
    return cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2 * r + 1, 2 * r + 1))


def load(name):
    im = np.array(Image.open(os.path.join(DRAWABLE, name)).convert('RGBA'))
    lab = cv2.cvtColor(im[..., :3].astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    labb = cv2.cvtColor(cv2.medianBlur(im[..., :3], 5).astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    return im, lab, labb


def classify(labb, alpha, classes):
    """Clase de color más parecida de cada píxel (nombre -> máscara)."""
    names, cents = [], []
    for name, cols in classes.items():
        for col in cols:
            names.append(name)
            cents.append(col)
    d = ((labb[..., None, :] - lab_of(cents)[None, None]) ** 2).sum(-1)
    idx = np.array(names)[d.argmin(-1)]
    a = alpha > 100
    return {name: (idx == name) & a for name in classes}


class Cell:
    """Geometría de una casilla (coordenadas de la casilla): caja, vista, ojos y cabeza."""

    def __init__(self, r, c, alpha, eyes_mask):
        self.r, self.c = r, c
        self.sl = (slice(r * CELL, (r + 1) * CELL), slice(c * CELL, (c + 1) * CELL))
        al = alpha[self.sl] > 100
        ys, xs = np.nonzero(al)
        self.empty = not len(ys)
        if self.empty:
            return
        self.x0, self.x1, self.y0, self.y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
        self.w, self.h = self.x1 - self.x0, self.y1 - self.y0
        self.view = view_of(r, c)
        n, l, s, cen = cv2.connectedComponentsWithStats(eyes_mask[self.sl].astype(np.uint8), 8)
        blobs = sorted([k for k in range(1, n) if s[k, 4] >= 15], key=lambda k: -s[k, 4])[:2]
        self.eyes = [tuple(cen[k]) for k in blobs]
        self.eye_r = [max(4.0, np.sqrt(s[k, 4] / np.pi)) for k in blobs]

    def eye_center(self):
        """Centro de los ojos; dormido (sin ojos), donde estarían."""
        if self.eyes:
            return np.mean([e[0] for e in self.eyes]), np.mean([e[1] for e in self.eyes])
        if self.view == 'profile':
            return self.x0 + 0.3 * self.w, self.y0 + 0.5 * self.h
        return (self.x0 + self.x1) / 2, self.y0 + 0.5 * self.h

    def grid(self):
        return np.mgrid[0:CELL, 0:CELL][::-1].astype(np.float32)


def per_cell(cells, shape, fn):
    """Máscara float de toda la hoja rellena casilla a casilla con fn(cell, X, Y)."""
    res = np.zeros(shape[:2], np.float32)
    for cell in cells:
        if cell.empty:
            continue
        X, Y = cell.grid()
        res[cell.sl] = fn(cell, X, Y)
    return res


def cells_of(im, eyes_mask):
    rows, cols = im.shape[0] // CELL, im.shape[1] // CELL
    return [Cell(r, c, im[..., 3], eyes_mask) for r in range(rows) for c in range(cols)]


def mean_l(labb, mask):
    m = mask > 0.5 if mask.dtype != bool else mask
    return float(labb[..., 0][m].mean()) if m.any() else 60.0


def ring_around_eyes(cells, shape, inner, outer, only_back=False):
    """Anillo alrededor de cada ojo: de [inner] a [outer] px más allá de su radio. Con [only_back],
    solo la media luna de detrás (de perfil, a la derecha)."""
    def fn(c, X, Y):
        res = np.zeros_like(X)
        for (ex, ey), er in zip(c.eyes, c.eye_r):
            d = np.hypot(X - ex, Y - ey) - er
            m = smoothstep(inner - 1, inner + 0.5, d) * smoothstep(outer + 1, outer - 0.5, d)
            if only_back:
                m *= smoothstep(ex - 1, ex + 3, X) if c.view == 'profile' else 1
            res = np.maximum(res, m)
        return res
    return per_cell(cells, shape, fn)


# ---------------------------------------------------------------------------
# Gaviota reidora (sobre el martín pescador)

PESCADOR = {
    'blue': [(46, 116, 174), (36, 73, 117), (75, 165, 216), (60, 100, 160)],
    'orange': [(205, 108, 52), (232, 162, 104), (136, 74, 46)],
    'white': [(223, 226, 219), (240, 240, 236)],
    'dark': [(28, 29, 40)],
}


def cell_alpha(im, c):
    return im[c.sl][..., 3]


def shorten_beak(im, beak, cells, keep=0.62):
    """De perfil, quita la punta del pico (lo más a la izquierda) y deja [keep] de su largo; la
    punta nueva se redondea. Devuelve el pico que queda."""
    out = beak.copy()
    for c in cells:
        if c.empty or c.view != 'profile':
            continue
        b = beak[c.sl]
        ys, xs = np.nonzero(b)
        if not len(xs):
            continue
        x_tip, x_base = xs.min(), xs.max()
        cut = x_base - keep * (x_base - x_tip)
        X, Y = c.grid()
        # Punta redondeada: un semicírculo del grosor del pico donde se corta.
        col = b[:, int(cut)] if 0 <= int(cut) < CELL else b[:, x_base]
        yy = np.nonzero(col)[0]
        cy = yy.mean() + 1 if len(yy) else ys.mean()
        rr = max(2.5, (yy.max() - yy.min() + 1) / 2 if len(yy) else 3)
        # Lo que se quita: todo lo de delante del corte junto al pico (también su borde gris).
        band = (Y > ys.min() - 6) & (Y < ys.max() + 6) & (X > x_tip - 8)
        gone = (cell_alpha(im, c) > 0) & band & (X < cut) & (np.hypot(X - cut, Y - cy) > rr)
        cell = im[c.sl]
        cell[gone, 3] = 0
        im[c.sl] = cell
        out[c.sl] = b & ~gone
    return out


def gaviota():
    """Gaviota reidora (de verano): capucha marrón chocolate (cara, frente y garganta; la nuca,
    blanca), media luna blanca detrás del ojo, cuerpo, cuello y cola blancos, manto y alas gris
    perla con las puntas negras, y pico y patas rojos."""
    im, lab, labb = load('pet_pescador.png')
    beak, legs, eye_keep, _ = garza_bueyera.parts(im)
    cells = cells_of(im, eye_keep)
    beak = shorten_beak(im, beak, cells)
    parts = classify(labb, im[..., 3], PESCADOR)
    blue, orange, white = (soft(parts[k]) for k in ('blue', 'orange', 'white'))
    lb = mean_l(labb, parts['blue'])
    lo = mean_l(labb, parts['orange'])
    shape = im.shape

    def head_fn(c, X, Y):
        """Capucha: la cabeza (círculo junto a los ojos) sin la nuca; baja hasta la garganta."""
        ex, ey = c.eye_center()
        R = 0.36 * c.h
        if c.view == 'profile':
            hx, hy = ex + 0.25 * R, ey - 0.05 * R
            inside = smoothstep(R + 3, R - 3, np.hypot(X - hx, (Y - hy) * 0.95))
            # La nuca (detrás del ojo y abajo) queda blanca: borde en diagonal.
            back = smoothstep(0.55 * R, 0.4 * R, (X - ex) + 0.6 * (Y - ey))
            low = smoothstep(ey + 0.75 * R, ey + 0.6 * R, Y)
            return inside * back * low
        if c.view == 'front':
            hx, hy = ex, ey - 0.05 * R
            inside = smoothstep(R * 1.05 + 3, R * 1.05 - 3, np.hypot(X - hx, Y - hy))
            low = smoothstep(ey + 0.72 * R, ey + 0.58 * R, Y)
            return inside * low
        # De espaldas: solo la coronilla.
        top = c.y0 + 0.22 * c.h
        cx = (c.x0 + c.x1) / 2
        return smoothstep(top + 4, top - 4, Y) * smoothstep(0.32 * c.w, 0.22 * c.w, np.abs(X - cx))
    hood = per_cell(cells, shape, head_fn)

    def nape_fn(c, X, Y):
        """La cabeza entera (con la nuca): lo azul de ahí que no es capucha, blanco."""
        if c.view != 'profile':
            return np.zeros_like(X)
        ex, ey = c.eye_center()
        R = 0.36 * c.h
        return smoothstep(R * 1.25 + 3, R * 1.25 - 3, np.hypot(X - (ex + 0.4 * R), Y - ey))
    nape = per_cell(cells, shape, nape_fn)

    def tips_fn(c, X, Y):
        """Puntas de las alas (lo más lejano del cuerpo hacia atrás/abajo)."""
        if c.view == 'profile':
            # Mira a la izquierda: las puntas son lo de más a la derecha.
            x = c.x0 + 0.82 * c.w
            return smoothstep(x - 4, x + 6, X)
        if c.view == 'back':
            # Alas abiertas: los extremos; plegadas, lo de abajo (cruzadas sobre la cola).
            cx = (c.x0 + c.x1) / 2
            side = smoothstep(0.38 * c.w, 0.47 * c.w, np.abs(X - cx))
            return side
        cx = (c.x0 + c.x1) / 2
        return smoothstep(0.38 * c.w, 0.47 * c.w, np.abs(X - cx))
    tips = per_cell(cells, shape, tips_fn)

    def tail_fn(c, X, Y):
        """De espaldas, la cola (lo de abajo en el centro) es blanca."""
        if c.view != 'back':
            return np.zeros_like(X)
        cx = (c.x0 + c.x1) / 2
        return smoothstep(c.y0 + 0.62 * c.h, c.y0 + 0.72 * c.h, Y) * smoothstep(0.16 * c.w, 0.1 * c.w, np.abs(X - cx))
    tail = per_cell(cells, shape, tail_fn)

    cv = Canvas(im, lab, labb)
    plumage = np.clip(blue + orange + white, 0, 1)
    # Todo blanco (cuerpo, cuello, cola), con poco sombreado.
    cv.shade(plumage, (246, 246, 243), lo, 0.55, 0.12)
    # Manto y alas: lo azul, gris perla (la cola blanca); las puntas, negras.
    wing = blue * (1 - tail) * (1 - nape)
    cv.shade(wing, (178, 188, 200), lb, 0.75, 0.35)
    cv.shade(wing * tips, (32, 32, 36), lb, 0.5, 0.35)
    # Capucha marrón chocolate.
    cv.shade(plumage * hood, (90, 58, 42), lb, 0.6, 0.3)
    # Media luna blanca detrás del ojo.
    cres = ring_around_eyes(cells, shape, 1.0, 3.0, only_back=True) * hood
    cres *= per_cell(cells, shape, lambda c, X, Y: np.full_like(X, c.view == 'profile'))
    cv.shade(cres, (250, 250, 248), 60, 0.3, 0.1)
    # Pico y patas rojos.
    lbk = mean_l(labb, beak)
    cv.shade(soft(beak, 0.7), (190, 34, 40), lbk, 0.9, 0.5)
    cv.shade(soft(legs, 0.7), (204, 56, 54), mean_l(labb, legs), 0.8, 0.5)
    out = cv.result()
    out[eye_keep] = im[eye_keep]
    out[..., 3] = im[..., 3]
    return out


# ---------------------------------------------------------------------------
# Curruca cabecinegra (sobre la lavandera)

LAVANDERA = {
    'black': [(20, 19, 23), (48, 45, 51)],
    'darkgrey': [(80, 76, 83)],
    'grey': [(121, 115, 122), (162, 154, 158)],
    'white': [(203, 195, 196), (240, 236, 234)],
}


def lavandera_eyes(im, lab):
    """Ojos de la lavandera: discos negros rodeados casi del todo de blanco (la cara), en la parte
    de arriba del pájaro. Lo negro de la capucha y del babero toca poco blanco. Devuelve la
    máscara de los ojos (pupila y brillos)."""
    L = lab[..., 0]
    a = im[..., 3] > 200
    dark = (L < 22) & a
    light = (L > 60) & a
    res = np.zeros(a.shape, bool)
    for r in range(im.shape[0] // CELL):
        for c in range(im.shape[1] // CELL):
            sl = (slice(r * CELL, (r + 1) * CELL), slice(c * CELL, (c + 1) * CELL))
            ys = np.nonzero(a[sl].any(1))[0]
            if not len(ys) or view_of(r, c) == 'back' or r == 5:
                continue
            y0, y1 = ys.min(), ys.max() + 1
            n, l, st, cen = cv2.connectedComponentsWithStats(dark[sl].astype(np.uint8), 8)
            cand = []
            for k in range(1, n):
                area = st[k, 4]
                if area < 25 or area > 900 or cen[k][1] > y0 + 0.45 * (y1 - y0):
                    continue
                comp = (l == k).astype(np.uint8)
                ring = (cv2.dilate(comp, disk(3)) > 0) & (comp == 0)
                frac = light[sl][ring].mean() if ring.any() else 0
                w, h = st[k, 2], st[k, 3]
                if frac > 0.55 and 0.6 < w / max(1, h) < 1.6:
                    cand.append((frac * area, k))
            # De perfil se ve un ojo; de frente, dos.
            for _, k in sorted(cand, reverse=True)[:1 if view_of(r, c) == 'profile' else 2]:
                comp = l == k
                # Con los brillos de dentro (lo claro rodeado de pupila).
                filled = cv2.morphologyEx(comp.astype(np.uint8), cv2.MORPH_CLOSE, disk(3)) > 0
                hole = ndi_fill(filled)
                res[sl] |= hole
    return res


def ndi_fill(mask):
    """Rellena los huecos de [mask]."""
    m = mask.astype(np.uint8)
    h, w = m.shape
    flood = m.copy()
    ff = np.zeros((h + 2, w + 2), np.uint8)
    cv2.floodFill(flood, ff, (0, 0), 1)
    return (m > 0) | (flood == 0)


def curruca():
    """Curruca cabecinegra (macho): capucha negra hasta algo por debajo del ojo, anillo rojo
    alrededor del ojo, garganta blanca, espalda gris pizarra, alas pardo grisáceas, vientre
    blanquecino con los flancos grises, cola negruzca con los bordes blancos y patas pardas."""
    im, lab, labb = load('pet_lavandera.png')
    eyes = lavandera_eyes(im, lab)
    cells = cells_of(im, eyes)
    parts = classify(labb, im[..., 3], LAVANDERA)
    black, dgrey, grey, white = (soft(parts[k]) for k in ('black', 'darkgrey', 'grey', 'white'))
    lk, lg, lw = (mean_l(labb, parts[k]) for k in ('black', 'grey', 'white'))
    shape = im.shape

    def head_fn(c, X, Y):
        """Capucha negra: la cabeza por encima de una línea algo por debajo del ojo."""
        ex, ey = c.eye_center()
        er = np.mean(c.eye_r) if c.eye_r else 8
        R = max(3.4 * er, 0.27 * c.h)
        if c.view == 'back':
            top = c.y0 + 0.38 * c.h
            return smoothstep(top + 4, top - 4, Y)
        if c.view == 'profile':
            hx, hy = ex + 0.35 * R, ey - 0.1 * R
            inside = smoothstep(R * 1.15 + 3, R * 1.15 - 3, np.hypot(X - hx, Y - hy))
            # Borde de abajo: del pico por debajo del ojo, bajando un poco hacia la nuca.
            edge = ey + 0.75 * er + 0.25 * np.clip(X - ex, 0, None)
            return inside * smoothstep(edge + 3, edge - 3, Y)
        hx, hy = ex, ey - 0.15 * R
        inside = smoothstep(R * 1.25 + 3, R * 1.25 - 3, np.hypot(X - hx, Y - hy))
        edge = ey + 0.8 * er + 0.004 * (X - ex) ** 2
        return inside * smoothstep(edge + 3, edge - 3, Y)
    hood = per_cell(cells, shape, head_fn)

    def throat_fn(c, X, Y):
        """Debajo de la capucha, la garganta y el pecho (lo negro del babero pasa a blanco)."""
        if c.view == 'back':
            return np.zeros_like(X)
        ex, ey = c.eye_center()
        er = np.mean(c.eye_r) if c.eye_r else 8
        R = max(3.4 * er, 0.27 * c.h)
        if c.view == 'profile':
            # Detrás de la base del pico y delante del ala.
            zone = smoothstep(R * 1.3 + 4, R * 1.3 - 4, np.hypot(X - (ex + 0.5 * R), Y - (ey + 1.1 * R)))
            return zone * smoothstep(ex - 0.2 * R, ex + 0.1 * R, X)
        # De frente, por debajo del pico.
        zone = smoothstep(R * 1.4 + 4, R * 1.4 - 4, np.hypot(X - ex, Y - (ey + 1.2 * R)))
        return zone * smoothstep(ey + 2.0 * er, ey + 2.6 * er, Y)
    throat = per_cell(cells, shape, throat_fn) * (1 - hood)

    def tail_fn(c, X, Y):
        """La cola: de perfil, lo de más a la derecha y abajo; de espaldas, lo de abajo."""
        if c.view == 'profile':
            x = c.x0 + 0.68 * c.w
            return smoothstep(x - 4, x + 4, X)
        if c.view == 'back':
            return smoothstep(c.y0 + 0.62 * c.h, c.y0 + 0.7 * c.h, Y)
        return np.zeros_like(X)
    tail = per_cell(cells, shape, tail_fn)

    cv = Canvas(im, lab, labb)
    plumage = np.clip(black + dgrey + grey + white, 0, 1)
    # Vientre blanquecino y flancos grises.
    cv.shade(white, (232, 230, 226), lw, 0.8, 0.25)
    # Espalda gris pizarra (lo gris claro de la lavandera).
    cv.shade(grey, (112, 114, 122), lg, 0.8, 0.35)
    # Alas: lo negro y gris oscuro del cuerpo, pardo grisáceo.
    body_dark = np.clip(black + dgrey, 0, 1) * (1 - hood) * (1 - throat)
    cv.shade(body_dark, (82, 78, 78), lk, 0.8, 0.45)
    # Cola negruzca (sus bordes blancos se quedan).
    cv.shade(body_dark * tail, (40, 38, 42), lk, 0.6, 0.4)
    # Garganta blanca (el babero de la lavandera) y capucha negra: cada clase de la base con su
    # brillo de referencia, para que el sombreado no aclare ni oscurezca de más.
    # (La garganta solo aclara lo negro del babero: lo gris y blanco de ahí ya son claros.)
    cv.shade(np.clip(black + dgrey, 0, 1) * throat, (240, 239, 236), lk, 0.4, 0.12)
    # El borde gris del babero, también blanco.
    bib = cv2.dilate(((parts['black'] | parts['darkgrey']) & (throat > 0.5)).astype(np.uint8), disk(4)) > 0
    cv.shade(grey * soft(bib) * throat, (240, 239, 236), lg, 0.4, 0.12)
    for m, ref in ((np.clip(black + dgrey, 0, 1), lk), (grey, lg), (white, lw)):
        cv.shade(m * hood, (30, 29, 33), ref, 0.45, 0.3)
    # Anillo rojo del ojo (fino).
    ring = ring_around_eyes(cells, shape, 0.0, 2.0)
    cv.shade(ring, (214, 44, 40), 50, 0.4, 0.2)
    out = cv.result()
    out[eyes] = im[eyes]
    return out


# ---------------------------------------------------------------------------
# Mito y ánade real (sobre el pájaro de referencia)

# Radio de la apertura que deja el "cuerpo" (la bola) sin alas abiertas, cola, moño ni patas.
CORE_RADIUS = 22


class Ref:
    """Partes del pájaro de referencia: todo es del mismo azul, así que salen del color (naranja:
    pico y patas; blanco y negro: ojos) y de la forma (el cuerpo, con una apertura)."""

    def __init__(self, im, core_radius=CORE_RADIUS):
        self.im = im
        hsv = cv2.cvtColor(im[..., :3], cv2.COLOR_RGB2HSV)
        H, S, V = hsv[..., 0], hsv[..., 1], hsv[..., 2]
        a = im[..., 3] > 100
        self.a = a
        orange = (H >= 4) & (H <= 28) & (S > 110) & (V > 100) & a
        eyeish = (((S < 70) & (V > 165)) | (V < 75)) & a
        self.core = cv2.morphologyEx(a.astype(np.uint8), cv2.MORPH_OPEN, disk(core_radius)) > 0
        self.eyes = np.zeros_like(a)
        self.beak = np.zeros_like(a)
        for r in range(im.shape[0] // CELL):
            for c in range(im.shape[1] // CELL):
                sl = (slice(r * CELL, (r + 1) * CELL), slice(c * CELL, (c + 1) * CELL))
                ys = np.nonzero(a[sl].any(1))[0]
                if not len(ys):
                    continue
                y0, y1 = ys.min(), ys.max() + 1
                view = view_of(r, c)
                if view != 'back' and r != 5:
                    n, l, st, cen = cv2.connectedComponentsWithStats(eyeish[sl].astype(np.uint8), 8)
                    cand = [k for k in range(1, n) if st[k, 4] >= 60 and cen[k][1] < y0 + 0.7 * (y1 - y0)]
                    cand = sorted(cand, key=lambda k: -st[k, 4])[:1 if view == 'profile' else 2]
                    for k in cand:
                        self.eyes[sl] |= ndi_fill(l == k)
                n, l, st, cen = cv2.connectedComponentsWithStats(orange[sl].astype(np.uint8), 8)
                if r == 5:
                    # Dormido el pico queda bajo: de perfil, lo naranja de más a la izquierda; de
                    # frente, lo de más arriba (las patas quedan abajo).
                    cand = [k for k in range(1, n) if st[k, 4] >= 25]
                    if cand and view != 'back':
                        key = (lambda k: cen[k][0]) if view == 'profile' else (lambda k: cen[k][1])
                        self.beak[sl] |= l == min(cand, key=key)
                    continue
                cand = [k for k in range(1, n) if st[k, 4] >= 25 and cen[k][1] < y0 + 0.78 * (y1 - y0)]
                if cand:
                    self.beak[sl] |= l == max(cand, key=lambda k: st[k, 4])
        self.feet = orange & ~self.beak
        # Lo que se conserva del ojo: el ojo y su borde oscuro.
        self.eye_keep = cv2.dilate(self.eyes.astype(np.uint8), disk(1)) > 0


class RefCell(Cell):
    """Casilla del pájaro de referencia, con el centro y la caja de su cuerpo."""

    def __init__(self, r, c, ref):
        super().__init__(r, c, ref.im[..., 3], ref.eyes)
        if self.empty:
            return
        core = ref.core[self.sl]
        ys, xs = np.nonzero(core)
        if not len(ys):
            ys, xs = np.nonzero(ref.a[self.sl])
        self.cx, self.cy = xs.mean(), ys.mean()
        self.cx0, self.cx1, self.cy0, self.cy1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
        self.cw, self.ch = self.cx1 - self.cx0, self.cy1 - self.cy0
        by, bx = np.nonzero(ref.beak[self.sl])
        self.beak = (bx.mean(), by.mean()) if len(bx) else None
        self.beak_box = (bx.min(), bx.max() + 1, by.min(), by.max() + 1) if len(bx) else None

    def eye_center(self):
        if self.eyes:
            return super().eye_center()
        if self.beak is not None:
            # Sin ojos (dormido): junto al pico, por encima y (de perfil) detrás.
            bx, by = self.beak
            if self.view == 'profile':
                return bx + 0.14 * self.cw, by - 0.08 * self.ch
            return bx, by - 0.1 * self.ch
        if self.view == 'profile':
            return self.cx0 + 0.3 * self.cw, self.cy0 + 0.42 * self.ch
        return self.cx, self.cy0 + 0.42 * self.ch


def ref_cells(ref):
    rows, cols = ref.im.shape[0] // CELL, ref.im.shape[1] // CELL
    return [RefCell(r, c, ref) for r in range(rows) for c in range(cols)]


def drop_crest(im, ref, cells):
    """Quita el moño de plumas de la cabeza (lo que sobresale del cuerpo por arriba)."""
    for c in cells:
        if c.empty:
            continue
        # Lo de fuera del cuerpo por encima de él y cerca del centro (las alas abiertas salen por
        # los lados): con un margen, para que no queden restos finos.
        X, Y = c.grid()
        out = (im[c.sl][..., 3] > 0) & ~(cv2.erode(ref.core[c.sl].astype(np.uint8), disk(1)) > 0)
        mx = c.cx if c.view != 'profile' else c.cx - 0.05 * c.cw
        zone = (Y < c.cy0 + 0.25 * c.ch) & (np.abs(X - mx) < 0.32 * c.cw)
        cell = im[c.sl]
        cell[out & zone, 3] = 0
        im[c.sl] = cell
    ref.a = im[..., 3] > 100


def folded_wing(c, X, Y):
    """El ala plegada de perfil: una elipse en la parte de atrás del cuerpo."""
    if c.view != 'profile':
        return np.zeros_like(X)
    wx, wy = c.cx + 0.2 * c.cw, c.cy + 0.08 * c.ch
    return smoothstep(1.05, 0.9, np.hypot((X - wx) / (0.3 * c.cw), (Y - wy) / (0.22 * c.ch)))


def ref_fit(im, scale, shift_profile=0):
    """Encoge cada pájaro de la hoja ([scale], desde el centro de abajo) y, de perfil, lo mueve
    [shift_profile] px a la izquierda (sitio para una cola larga)."""
    res = np.zeros_like(im)
    for r in range(im.shape[0] // CELL):
        for c in range(im.shape[1] // CELL):
            sl = (slice(r * CELL, (r + 1) * CELL), slice(c * CELL, (c + 1) * CELL))
            cell = im[sl]
            a = cell[..., 3] > 0
            if not a.any():
                continue
            ys, xs = np.nonzero(a)
            bottom = ys.max() + 1
            cx = (xs.min() + xs.max() + 1) / 2
            dx = -shift_profile if view_of(r, c) == 'profile' else 0
            M = np.float32([[scale, 0, cx - scale * cx + dx], [0, scale, bottom - scale * bottom]])
            res[sl] = warp_rgba(cell, M)
    return res


def warp_rgba(cell, M):
    """Transformación afín de una casilla RGBA con el color premultiplicado (bordes limpios)."""
    f = cell.astype(np.float32)
    al = f[..., 3:4] / 255
    pre = np.concatenate([f[..., :3] * al, f[..., 3:4]], -1)
    w = cv2.warpAffine(pre, M, (CELL, CELL), flags=cv2.INTER_AREA, borderValue=0)
    out = np.zeros_like(cell)
    al2 = np.clip(w[..., 3:4] / 255, 1e-6, 1)
    out[..., :3] = np.clip(w[..., :3] / al2, 0, 255).astype(np.uint8)
    out[..., 3] = np.clip(w[..., 3], 0, 255).astype(np.uint8)
    return out


def stretch_tail(im, ref, cells, factor, lift=0.0):
    """De perfil, alarga la cola [factor] veces a lo largo de su eje (sin engordarla): la cola es
    lo que sobresale del cuerpo por detrás y abajo. Se dibuja detrás del cuerpo. [lift] la gira
    hacia arriba (radianes)."""
    for c in cells:
        if c.empty or c.view != 'profile':
            continue
        cell = im[c.sl].copy()
        out_core = ref.a[c.sl] & ~ref.core[c.sl]
        n, l, st, cen = cv2.connectedComponentsWithStats(out_core.astype(np.uint8), 8)
        cand = [k for k in range(1, n) if st[k, 4] >= 30 and cen[k][0] > c.cx + 0.15 * c.cw
                and cen[k][1] > c.cy - 0.05 * c.ch]
        if not cand:
            continue
        k = max(cand, key=lambda k: st[k, 0] + st[k, 2])
        tail = l == k
        ys, xs = np.nonzero(tail)
        pts = np.column_stack([xs, ys]).astype(np.float32)
        mean = pts.mean(0)
        axis = pts - mean
        _, _, vt = np.linalg.svd(axis, full_matrices=False)
        d = vt[0]
        if d[0] < 0:
            d = -d
        t = (pts - mean) @ d
        root = mean + d * t.min()
        # La cola (con un poco de cuerpo alrededor de su raíz, para que empalme) estirada.
        src_mask = cv2.dilate(tail.astype(np.uint8), disk(2)) > 0
        X, Y = c.grid()
        # Eje nuevo: el de la cola girado [lift] hacia arriba (de perfil la cola va a la derecha).
        ca, sa = np.cos(-lift), np.sin(-lift)
        d2 = np.array([d[0] * ca - d[1] * sa, d[0] * sa + d[1] * ca])
        tt = (X - root[0]) * d2[0] + (Y - root[1]) * d2[1]
        pp = -(X - root[0]) * d2[1] + (Y - root[1]) * d2[0]
        # Que la punta no se salga de la casilla (3 px de margen a la derecha y abajo).
        length = t.max() - t.min()
        room = min((CELL - 3 - root[0]) / max(d2[0], 1e-3),
                   (CELL - 3 - root[1]) / d2[1] if d2[1] > 1e-3 else 1e9)
        f = max(1.0, min(factor, room / max(length, 1.0)))
        ts = np.where(tt > 0, tt / f, tt)
        sx = (root[0] + ts * d[0] - pp * d[1]).astype(np.float32)
        sy = (root[1] + ts * d[1] + pp * d[0]).astype(np.float32)
        layer = cell.copy()
        layer[~src_mask] = 0
        f = layer.astype(np.float32)
        al = f[..., 3:4] / 255
        pre = np.concatenate([f[..., :3] * al, f[..., 3:4]], -1)
        w = cv2.remap(pre, sx, sy, cv2.INTER_LINEAR, borderValue=0)
        w[tt <= 0] = 0
        # Cuerpo (sin la cola original) encima de la cola estirada.
        body = cell.astype(np.float32)
        body[tail, 3] = 0
        ba = body[..., 3:4] / 255
        wa = w[..., 3:4] / 255
        rgb = body[..., :3] * ba + w[..., :3] * (1 - ba)
        alpha = ba + wa * (1 - ba)
        res = np.zeros_like(cell)
        res[..., :3] = np.clip(rgb / np.clip(alpha, 1e-6, 1), 0, 255).astype(np.uint8)
        res[..., 3] = np.clip(alpha[..., 0] * 255, 0, 255).astype(np.uint8)
        im[c.sl] = res


# Escala del mito en su hoja (ver mito()).
MITO_FIT = 0.8


def neutral_eyes(out, ref):
    """Quita el tinte azul del borde de los ojos de la referencia (lo deja gris)."""
    lab = cv2.cvtColor(out[..., :3].astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    m = ref.eye_keep
    lab[..., 1][m] *= 0.15
    lab[..., 2][m] *= 0.15
    rgb = (np.clip(cv2.cvtColor(lab, cv2.COLOR_LAB2RGB), 0, 1) * 255 + 0.5).astype(np.uint8)
    out[m, :3] = rgb[m]


def mito():
    """Mito: bolita blanca de cola muy larga. Cabeza blanca con una franja negra ancha por encima
    del ojo hasta la espalda, espalda negra con los hombros rosados, vientre blanco con los flancos
    rosados, alas negruzcas, cola negra (larga) con los bordes blancos, y pico y patas negros."""
    im, _, _ = load('pet_reference.png')
    # Más pequeño y, de perfil, algo a la izquierda: sitio para la cola larga (el juego lo dibuja
    # más grande, PetSpecies.spriteScale, así que el cuerpo se ve igual que antes).
    im = ref_fit(im, MITO_FIT, 14)
    ref = Ref(im, round(CORE_RADIUS * MITO_FIT))
    cells = ref_cells(ref)
    drop_crest(im, ref, cells)
    lab = cv2.cvtColor(im[..., :3].astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    labb = cv2.cvtColor(cv2.medianBlur(im[..., :3], 5).astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    shape = im.shape
    plumage = soft(ref.a & ~ref.beak & ~ref.feet & ~ref.eyes)
    lp = mean_l(labb, ref.a & ~ref.beak & ~ref.feet & ~ref.eyes)
    core = soft(ref.core, 2.0)
    wing_out = plumage * (1 - core)

    def stripe_fn(c, X, Y):
        """Franja negra por encima del ojo, hacia atrás (de frente, una por ojo, hacia fuera)."""
        ex, ey = c.eye_center()
        er = np.mean(c.eye_r) if c.eye_r else 12
        if c.view == 'profile':
            vc = ey - 1.15 * er - 0.12 * np.clip(X - ex, 0, None)
            hw = 0.5 * er + 0.12 * np.clip(X - ex, 0, None)
            return smoothstep(hw + 3, hw - 3, np.abs(Y - vc)) * smoothstep(ex - 1.4 * er, ex - 0.1 * er, X)
        if c.view == 'front':
            if len(c.eyes) >= 2:
                xs = sorted(e[0] for e in c.eyes)
                lx, rx = xs[0], xs[-1]
            else:
                lx, rx = ex - 1.5 * er, ex + 1.5 * er
            mid = (lx + rx) / 2
            u = np.where(X > mid, X - rx, lx - X)
            vc = ey - 1.2 * er - 0.5 * np.clip(u, 0, None)
            hw = 0.45 * er + 0.15 * np.clip(u + er, 0, None)
            return smoothstep(hw + 3, hw - 3, np.abs(Y - vc)) * smoothstep(-1.1 * er, -0.3 * er, u)
        # De espaldas: los lados de la cabeza negros y una raya blanca en el centro.
        top = c.cy0 + 0.42 * c.ch
        side = smoothstep(0.05 * c.cw, 0.12 * c.cw, np.abs(X - c.cx))
        return side * smoothstep(top + 8, top - 4, Y) * smoothstep(0.5 * c.cw, 0.4 * c.cw, np.abs(X - c.cx))
    stripe = per_cell(cells, shape, stripe_fn)

    def back_fn(c, X, Y):
        """Espalda negra (de perfil, lo de arriba detrás de la cabeza; de espaldas, el centro)."""
        if c.view == 'profile':
            ex, ey = c.eye_center()
            line = c.cy - 0.1 * c.ch + 0.3 * (X - c.cx)
            return smoothstep(line + 6, line - 6, Y) * smoothstep(ex + 0.1 * c.cw, ex + 0.35 * c.cw, X)
        if c.view == 'back':
            # Una mancha ovalada en el centro de la espalda, y la cola (abajo en el centro).
            body = smoothstep(1.15, 0.7, np.hypot((X - c.cx) / (0.2 * c.cw), (Y - (c.cy - 0.02 * c.ch)) / (0.28 * c.ch)))
            tail = smoothstep(c.cy + 0.22 * c.ch, c.cy + 0.3 * c.ch, Y) * smoothstep(0.14 * c.cw, 0.08 * c.cw, np.abs(X - c.cx))
            return np.maximum(body, tail)
        return np.zeros_like(X)
    back = per_cell(cells, shape, back_fn)

    def pink_fn(c, X, Y):
        """Rosado: hombros (encima del ala plegada; de espaldas, a los lados de la espalda) y
        flancos (lo de abajo del cuerpo, a los lados)."""
        if c.view == 'profile':
            wx, wy = c.cx + 0.12 * c.cw, c.cy - 0.02 * c.ch
            sh = smoothstep(1.1, 0.8, np.hypot((X - wx) / (0.25 * c.cw), (Y - wy) / (0.12 * c.ch)))
            fl = smoothstep(c.cy + 0.08 * c.ch, c.cy + 0.25 * c.ch, Y) * 0.6
            return np.maximum(sh, fl)
        if c.view == 'back':
            d = np.abs(X - c.cx)
            return smoothstep(0.2 * c.cw, 0.32 * c.cw, d) * smoothstep(c.cy - 0.25 * c.ch, c.cy - 0.05 * c.ch, Y)
        d = np.abs(X - c.cx)
        return smoothstep(0.22 * c.cw, 0.38 * c.cw, d) * smoothstep(c.cy, c.cy + 0.15 * c.ch, Y) * 0.7
    pink = per_cell(cells, shape, pink_fn)
    wing_in = per_cell(cells, shape, folded_wing)

    cv = Canvas(im, lab, labb)
    cv.shade(plumage, (246, 244, 242), lp, 0.55, 0.2)
    cv.shade(plumage * pink, (226, 176, 184), lp, 0.6, 0.25)
    # Alas: la plegada (de perfil, la parte de abajo de la elipse) y las abiertas, negruzcas con
    # los bordes algo más claros (el detalle de las plumas).
    fold = wing_in * per_cell(cells, shape, lambda c, X, Y: smoothstep(c.cy - 0.02 * c.ch, c.cy + 0.08 * c.ch, Y))
    cv.shade(np.clip(wing_out + fold, 0, 1), (52, 46, 50), lp, 0.7, 0.9)
    cv.shade(plumage * back, (30, 28, 32), lp, 0.5, 0.4)
    cv.shade(plumage * stripe, (28, 26, 30), lp, 0.5, 0.35)
    cv.shade(soft(ref.beak, 0.7), (36, 34, 36), 60, 0.6, 0.4)
    cv.shade(soft(ref.feet, 0.7), (64, 56, 58), 60, 0.6, 0.4)
    out = cv.result()
    out[ref.eye_keep] = im[ref.eye_keep]
    neutral_eyes(out, ref)
    out[..., 3] = im[..., 3]
    # Bordes blancos de la cola: lo exterior de lo que sobresale por detrás, al estirarla.
    stretch_tail(out, ref, cells, 2.6, lift=0.35)
    return out


def duck_bill(out, cells):
    """Dibuja un pico de pato (ancho, plano y de punta redonda, amarillo con la uña negra) donde
    estaba el pico de la referencia: de perfil, hacia delante (a la izquierda); de frente, una
    pala ancha. Con su sombreado (más claro arriba) y un borde oscuro."""
    yellow = np.array([226, 198, 58], np.float32)
    for c in cells:
        if c.empty or c.beak is None or c.view == 'back':
            continue
        X, Y = c.grid()
        bx0, bx1, by0, by1 = c.beak_box
        if c.view == 'profile':
            base = bx1 - 1
            L, Hh = 0.25 * c.cw, 0.085 * c.ch
            yc = (by0 + by1) / 2
            t = (base - X) / L                      # 0 en la base, 1 en la punta
            yline = yc + 0.18 * (base - X)          # baja un poco hacia la punta
            half = Hh * (1.05 - 0.2 * np.clip(t, 0, 1))
            body = (t >= 0) & (t <= 1) & (np.abs(Y - yline) <= half)
            tipx = base - L
            cap = np.hypot((X - tipx) / (0.9 * Hh), (Y - (yc + 0.18 * L)) / (0.85 * Hh)) <= 1
            m = (body | cap).astype(np.float32)
            v = np.clip((Y - (yline - half)) / (2 * half + 1e-3), 0, 1)
            nail = smoothstep(tipx + 0.12 * L, tipx + 0.02 * L, X)
        else:
            cx, cy = (bx0 + bx1) / 2, (by0 + by1) / 2 + 0.02 * c.ch
            rw, rh = 0.2 * c.cw, 0.085 * c.ch
            m = (np.hypot((X - cx) / rw, (Y - cy) / rh) <= 1).astype(np.float32)
            v = np.clip((Y - (cy - rh)) / (2 * rh), 0, 1)
            nail = smoothstep(cy + 0.6 * rh, cy + 0.95 * rh, Y) * smoothstep(0.45 * rw, 0.3 * rw, np.abs(X - cx))
        m = cv2.GaussianBlur(m, (0, 0), 0.7)
        edge = np.clip(m - cv2.erode(m, np.ones((3, 3), np.uint8)), 0, 1)
        shade = 1.12 - 0.35 * v
        col = yellow[None, None] * shade[..., None]
        col = col * (1 - nail[..., None]) + np.array([60, 52, 40], np.float32) * nail[..., None]
        col = col * (1 - 0.55 * edge[..., None])
        cell = out[c.sl].astype(np.float32)
        a0 = cell[..., 3:4] / 255
        mm = m[..., None]
        cell[..., :3] = cell[..., :3] * (1 - mm) + col * mm
        cell[..., 3:4] = (a0 + mm * (1 - a0)) * 255
        out[c.sl] = np.clip(cell, 0, 255).astype(np.uint8)


def anade():
    """Ánade real (macho): cabeza verde botella brillante, collar blanco, pecho castaño, cuerpo
    gris claro, espalda y alas pardo grisáceas con el espejuelo azul violáceo, obispillo negro,
    cola blanca, pico amarillo de pato y patas naranjas."""
    im, _, _ = load('pet_reference.png')
    ref = Ref(im)
    cells = ref_cells(ref)
    drop_crest(im, ref, cells)
    lab = cv2.cvtColor(im[..., :3].astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    labb = cv2.cvtColor(cv2.medianBlur(im[..., :3], 5).astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    shape = im.shape
    feathers = ref.a & ~ref.feet & ~ref.eyes
    plumage = soft(feathers)
    lp = mean_l(labb, feathers & ~ref.beak)
    core = soft(ref.core, 2.0)
    wing_out = plumage * (1 - core)

    def neck_line(c, X):
        """Altura del cuello (bajo la cabeza verde) en cada x."""
        ex, ey = c.eye_center()
        if c.beak_box is not None:
            y = c.beak_box[3] + 0.02 * c.ch
        else:
            y = ey + 0.3 * c.ch
        if c.view == 'profile':
            return y + 0.22 * np.clip(X - ex, 0, None)
        return y + 0.004 * (X - c.cx) ** 2

    def head_fn(c, X, Y):
        if c.view == 'back':
            top = c.cy0 + 0.36 * c.ch
            return smoothstep(top + 3, top - 3, Y)
        ex, ey = c.eye_center()
        y = neck_line(c, X)
        m = smoothstep(y + 2, y - 2, Y)
        if c.view == 'profile':
            # La cabeza, redonda hasta la nuca: detrás, la espalda.
            hx, hy, R = ex + 0.12 * c.cw, ey - 0.02 * c.ch, 0.4 * c.ch
            m *= smoothstep(R + 4, R - 4, np.hypot(X - hx, Y - hy))
        return m
    head = per_cell(cells, shape, head_fn)

    def collar_fn(c, X, Y):
        if c.view == 'back':
            top = c.cy0 + 0.36 * c.ch
            return smoothstep(2.5, 1.0, np.abs(Y - (top + 3)))
        ex, ey = c.eye_center()
        y = neck_line(c, X) + 3
        m = smoothstep(3.0, 1.5, np.abs(Y - y))
        if c.view == 'profile':
            hx, hy, R = ex + 0.12 * c.cw, ey - 0.02 * c.ch, 0.4 * c.ch
            m *= smoothstep(R + 6, R - 2, np.hypot(X - hx, Y - hy))
        return m
    collar = per_cell(cells, shape, collar_fn)

    def breast_fn(c, X, Y):
        if c.view == 'back':
            return np.zeros_like(X)
        y = neck_line(c, X) + 5
        below = smoothstep(y - 1, y + 1, Y)
        low = y + 0.2 * c.ch
        if c.view == 'profile':
            # Delante del cuerpo, algo por detrás del ojo.
            ex, _ = c.eye_center()
            front = smoothstep(ex + 0.3 * c.cw, ex + 0.15 * c.cw, X)
            return below * front * smoothstep(low + 3, low - 3, Y)
        return below * smoothstep(low + 3, low - 3, Y) * smoothstep(0.44 * c.cw, 0.34 * c.cw, np.abs(X - c.cx))
    breast = per_cell(cells, shape, breast_fn)

    def back_fn(c, X, Y):
        """Espalda y ala plegada, pardo grisáceas (de espaldas, el centro de arriba)."""
        if c.view == 'profile':
            ex, _ = c.eye_center()
            line = c.cy - 0.05 * c.ch + 0.25 * (X - c.cx)
            top = smoothstep(line + 6, line - 6, Y)
            return np.maximum(top, folded_wing(c, X, Y))
        if c.view == 'back':
            return smoothstep(1.1, 0.85, np.hypot((X - c.cx) / (0.3 * c.cw), (Y - (c.cy - 0.02 * c.ch)) / (0.3 * c.ch)))
        return np.zeros_like(X)
    back = per_cell(cells, shape, back_fn)

    def speculum_fn(c, X, Y):
        """Espejuelo: una franja azul (con un borde blanco a cada lado) en el ala."""
        if c.view == 'profile':
            wx, wy = c.cx + 0.2 * c.cw, c.cy + 0.08 * c.ch
            d = np.hypot((X - wx) / (0.3 * c.cw), (Y - wy) / (0.22 * c.ch))
            band = Y - (wy + 0.08 * c.ch)
            return np.where(d < 0.95, band, np.nan)
        return np.full_like(X, np.nan)
    sp = per_cell(cells, shape, lambda c, X, Y: np.nan_to_num(speculum_fn(c, X, Y), nan=99))
    spec = smoothstep(6.0, 4.5, np.abs(sp)) * (sp < 90)
    spec_edge = smoothstep(8.5, 7.0, np.abs(sp)) * (1 - smoothstep(6.0, 4.5, np.abs(sp))) * (sp < 90)

    def tail_fn(c, X, Y):
        """Cola: de perfil, lo que sobresale detrás; obispillo negro: la parte de atrás del cuerpo."""
        if c.view == 'profile':
            # Lo de atrás y abajo (un óvalo donde nace la cola).
            return smoothstep(1.1, 0.8, np.hypot((X - (c.cx1 - 0.05 * c.cw)) / (0.14 * c.cw), (Y - (c.cy + 0.12 * c.ch)) / (0.16 * c.ch)))
        if c.view == 'back':
            return smoothstep(c.cy + 0.22 * c.ch, c.cy + 0.28 * c.ch, Y) * smoothstep(0.14 * c.cw, 0.08 * c.cw, np.abs(X - c.cx))
        return np.zeros_like(X)
    rump = per_cell(cells, shape, tail_fn) * core

    def tail_out(c, X, Y):
        if c.view == 'profile':
            return smoothstep(c.cx + 0.3 * c.cw, c.cx + 0.4 * c.cw, X) * smoothstep(c.cy - 0.1 * c.ch, c.cy, Y)
        if c.view == 'back':
            return smoothstep(c.cy + 0.15 * c.ch, c.cy + 0.22 * c.ch, Y) * smoothstep(0.2 * c.cw, 0.12 * c.cw, np.abs(X - c.cx))
        return np.zeros_like(X)
    tail = per_cell(cells, shape, tail_out) * (1 - core)

    cv = Canvas(im, lab, labb)
    # Cuerpo gris claro.
    cv.shade(plumage, (200, 200, 196), lp, 0.6, 0.25)
    # Alas abiertas y espalda: pardo grisáceo.
    cv.shade(np.clip(wing_out + plumage * back, 0, 1), (146, 128, 108), lp, 0.7, 0.45)
    # Espejuelo azul con bordes blancos.
    wings = np.clip(wing_out + back, 0, 1) * plumage
    cv.shade(wings * spec_edge, (240, 240, 236), lp, 0.4, 0.2)
    cv.shade(wings * spec, (66, 70, 178), lp, 0.5, 0.25)
    # Pecho castaño.
    cv.shade(plumage * breast, (118, 62, 42), lp, 0.6, 0.25)
    # Obispillo negro y cola blanca.
    cv.shade(plumage * rump, (34, 34, 38), lp, 0.5, 0.3)
    cv.shade(plumage * tail, (232, 232, 228), lp, 0.45, 0.2)
    # Cabeza verde botella (con brillo) y collar blanco.
    cv.shade(plumage * head * core, (34, 104, 62), lp, 0.75, 0.35)
    cv.shade(plumage * collar * core, (248, 248, 246), lp, 0.3, 0.1)
    out = cv.result()
    out[ref.eye_keep] = im[ref.eye_keep]
    neutral_eyes(out, ref)
    out[..., 3] = im[..., 3]
    # El pico de la referencia (pequeño y naranja) sale del cuerpo: fuera, y luego el de pato.
    outside = ref.beak & ~ref.core
    out[outside, 3] = 0
    duck_bill(out, cells)
    return out


SPECIES = {
    'gaviota': ('pet_gaviota.png', gaviota),
    'curruca': ('pet_curruca.png', curruca),
    'mito': ('pet_mito.png', mito),
    'anade': ('pet_anade.png', anade),
}


def zoom(sheet, path, scale=1.6):
    """Vista previa grande de algunas casillas (perfil, frente, vuelo, espaldas y dormido)."""
    cellsv = [(1, 0), (3, 1), (0, 2), (3, 3), (4, 0), (5, 0), (5, 2), (7, 0)]
    canvas = Image.new('RGBA', (len(cellsv) * CELL, CELL), (110, 150, 110, 255))
    img = Image.fromarray(sheet)
    for j, (r, c) in enumerate(cellsv):
        canvas.alpha_composite(img.crop((c * CELL, r * CELL, (c + 1) * CELL, (r + 1) * CELL)), (j * CELL, 0))
    canvas.resize((int(canvas.width * scale), int(canvas.height * scale)), Image.LANCZOS).save(path)


def main(names):
    prev = os.environ.get('PREVIEW')
    for name in names or SPECIES:
        out_name, fn = SPECIES[name]
        sheet = fn()
        Image.fromarray(sheet).save(os.path.join(DRAWABLE, out_name), optimize=True)
        if prev:
            zoom(sheet, os.path.join(prev, f'{name}.png'))
        print(name, '->', out_name)


if __name__ == '__main__':
    main(sys.argv[1:])
