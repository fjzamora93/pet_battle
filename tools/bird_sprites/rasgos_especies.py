"""Hojas de especies con rasgos propios pintados sobre la anatomía de una hoja base.

recolor_species.py solo cambia colores; aquí, además, se pinta por **partes del cuerpo**:
cada especie decide el color de cada parte y dónde van sus marcas (capucha, listas,
"velas", antifaz...), colocadas según dónde están los ojos y el pico en cada casilla.

1. **Partes** (`anatomy`): en una copia suavizada (mediana) de la hoja base, cada píxel va a
   la clase de su color más parecido (`CLASSES`: gris, rojizo, crema, amarillo, oscuro y
   blanco). Las máscaras se difuminan un poco para que los bordes entre partes no tengan dientes.
2. **Geometría** de cada casilla (`geometry`): caja del pájaro, ojos (lo oscuro y blanco gordo
   de arriba), pico (lo amarillo de arriba que no es el anillo del ojo) y vista (perfil, que
   mira a la izquierda; frente; o espaldas). Con eso sale la **cabeza** (un círculo) y el
   **cuerpo** (el centro y el radio de lo rojizo y crema).
3. **Pintado** (`shade`): cada píxel toma el color de su parte conservando el sombreado de la
   base (el brillo suavizado) y algo del detalle fino (plumas); las motas de la base se borran
   bajando ese detalle.

Hoy solo pinta la estrilda común; la curruca, el mito y el ánade real se
pintan con pintar_por_partes.py, sobre bases de forma más parecida.

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/rasgos_especies.py              # todas
    python3 tools/bird_sprites/rasgos_especies.py estrilda     # solo esas
    PREVIEW=dir python3 tools/bird_sprites/rasgos_especies.py  # además, vistas previas
Ver docs/sprites-de-pajaros.md.
"""
import os
import sys

import cv2
import numpy as np
from PIL import Image

from recolor_species import CELL, DRAWABLE

# Clases de color de la hoja del cernícalo (RGB de sus colores, agrupados con k-medias).
CLASSES = {
    'grey': [(147, 144, 163), (106, 93, 100), (120, 115, 130), (170, 168, 185)],
    'rufous': [(205, 132, 93), (138, 94, 75), (170, 110, 80)],
    'cream': [(236, 205, 169), (189, 151, 122), (220, 190, 160)],
    'yellow': [(192, 105, 10), (243, 184, 42)],
    'dark': [(44, 34, 34)],
    'white': [(227, 223, 223)],
}
# Vista de las casillas en las que no se ven los ojos ni el pico (dormido y parpadeo).
SLEEP_VIEW = {(5, 0): 'profile', (5, 1): 'profile', (5, 6): 'profile', (5, 2): 'front',
              (5, 3): 'front', (5, 4): 'front', (5, 5): 'back', (5, 7): 'back'}


def lab_of(rgb):
    return cv2.cvtColor(np.asarray(rgb, np.float32).reshape(-1, 1, 3) / 255, cv2.COLOR_RGB2LAB).reshape(-1, 3)


def anatomy(im):
    """Clase de cada píxel (nombre -> máscara bool) y el Lab de la hoja y de su versión suavizada."""
    lab = cv2.cvtColor(im[..., :3].astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    blur = cv2.medianBlur(im[..., :3], 7)
    labb = cv2.cvtColor(blur.astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    names, cents = [], []
    for name, cols in CLASSES.items():
        for c in cols:
            names.append(name)
            cents.append(c)
    d = ((labb[..., None, :] - lab_of(cents)[None, None]) ** 2).sum(-1)
    idx = np.array(names)[d.argmin(-1)]
    a = im[..., 3] > 100
    parts = {name: (idx == name) & a for name in CLASSES}
    return parts, lab, labb


class Cell:
    """Geometría de una casilla, en coordenadas de la casilla."""

    def __init__(self, r, c, alpha, parts):
        self.r, self.c = r, c
        sl = (slice(r * CELL, (r + 1) * CELL), slice(c * CELL, (c + 1) * CELL))
        al = alpha[sl] > 100
        ys, xs = np.nonzero(al)
        self.empty = not len(ys)
        if self.empty:
            return
        self.x0, self.x1, self.y0, self.y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1
        self.w, self.h = self.x1 - self.x0, self.y1 - self.y0
        # Ojos: lo oscuro y blanco gordo de los dos tercios de arriba (pupila y blanco del ojo).
        eyeish = (parts['dark'][sl] | parts['white'][sl]) & al
        eyeish[int(self.y0 + 0.7 * self.h):] = False
        n, l, s, cen = cv2.connectedComponentsWithStats(eyeish.astype(np.uint8), 8)
        blobs = [k for k in range(1, n) if s[k, 4] >= 60]
        self.eye_mask = np.isin(l, blobs)
        self.eyes = [tuple(cen[k]) for k in blobs]
        # Pico: lo amarillo de arriba más grande (lo pequeño junto al ojo es su anillo).
        yel = parts['yellow'][sl] & al
        n, l, s, cen = cv2.connectedComponentsWithStats(yel.astype(np.uint8), 8)
        cand = [k for k in range(1, n) if s[k, 4] >= 100 and s[k, 1] + s[k, 3] < self.y0 + 0.82 * self.h]
        self.beak_mask = np.zeros_like(al)
        self.beak = None
        if cand:
            k = max(cand, key=lambda k: s[k, 4])
            self.beak_mask = l == k
            self.beak = tuple(cen[k])
            self.beak_box = s[k, :4]
        # Vista.
        if (r, c) in SLEEP_VIEW:
            self.view = SLEEP_VIEW[(r, c)]
        elif r in (4, 7):
            self.view = 'back'
        elif r in (3, 6):
            self.view = 'front'
        else:
            self.view = 'profile'
        # Cuerpo: centro y radio de lo rojizo y crema.
        body = (parts['rufous'][sl] | parts['cream'][sl]) & al
        by, bx = np.nonzero(body)
        if len(by):
            self.body_c = (bx.mean(), by.mean())
            self.body_r = np.sqrt(len(by) / np.pi)
        else:
            self.body_c = ((self.x0 + self.x1) / 2, (self.y0 + self.y1) / 2)
            self.body_r = self.h / 2
        self._head()

    def _head(self):
        """Centro y radio de la cabeza (un círculo)."""
        ex = [e[0] for e in self.eyes]
        ey = [e[1] for e in self.eyes]
        if self.view == 'profile':
            if ex:
                self.head_c = (np.mean(ex) + 8, np.mean(ey) - 2)
            elif self.beak:
                self.head_c = (self.beak[0] + 30, self.beak[1] - 8)
            else:
                self.head_c = (self.x0 + 0.3 * self.w, self.y0 + 0.4 * self.h)
            self.head_r = 46
        elif self.view == 'front':
            if len(ex) >= 2 and max(ex) - min(ex) > 30:
                self.head_c = (np.mean(ex), np.mean(ey) - 8)
            elif self.beak:
                self.head_c = (self.beak[0], self.beak[1] - 20)
            else:
                self.head_c = ((self.x0 + self.x1) / 2, self.y0 + 0.45 * self.h)
            self.head_r = 50
        else:
            self.head_c = ((self.x0 + self.x1) / 2, self.y0 + 0.3 * self.h)
            self.head_r = 46

    def grid(self):
        """Coordenadas (x, y) de cada píxel de la casilla."""
        return np.mgrid[0:CELL, 0:CELL][::-1].astype(np.float32)


def cells(im, parts):
    rows, cols = im.shape[0] // CELL, im.shape[1] // CELL
    return [Cell(r, c, im[..., 3], parts) for r in range(rows) for c in range(cols)]


def soft(mask, sigma=1.2):
    return cv2.GaussianBlur(mask.astype(np.float32), (0, 0), sigma)


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0), 0, 1)
    return t * t * (3 - 2 * t)


class Canvas:
    """Acumula el color nuevo (Lab) de la hoja por capas, cada una con su peso."""

    def __init__(self, im, lab, labb):
        self.im, self.lab, self.labb = im, lab, labb
        self.out = lab.copy()

    def shade(self, weight, rgb, l_ref, gain=1.0, detail=0.6):
        """Pinta con peso [weight] (0..1, por píxel) el color [rgb] (uno, o un array H×W×3)
        conservando el sombreado: brillo = el del color + (brillo suavizado − [l_ref]) × [gain]
        + detalle fino × [detail]."""
        t = np.asarray(rgb, np.float32)
        if t.ndim == 1:
            tl = lab_of(t)[0]
            tl = np.broadcast_to(tl, self.lab.shape)
        else:
            tl = cv2.cvtColor(t / 255, cv2.COLOR_RGB2LAB)
        new = np.empty_like(self.lab)
        new[..., 0] = np.clip(tl[..., 0] + (self.labb[..., 0] - l_ref) * gain
                              + (self.lab[..., 0] - self.labb[..., 0]) * detail, 0, 100)
        new[..., 1:] = tl[..., 1:]
        w = np.clip(weight, 0, 1)[..., None]
        self.out = self.out * (1 - w) + new * w

    def result(self):
        im = self.im.copy()
        im[..., :3] = (np.clip(cv2.cvtColor(self.out, cv2.COLOR_LAB2RGB), 0, 1) * 255 + 0.5).astype(np.uint8)
        return im


def per_cell(im, fn):
    """Una máscara float de toda la hoja, rellena casilla a casilla con fn(cell, X, Y)."""
    res = np.zeros(im.shape[:2], np.float32)
    for cell in CELLS:
        if cell.empty:
            continue
        X, Y = cell.grid()
        sl = (slice(cell.r * CELL, (cell.r + 1) * CELL), slice(cell.c * CELL, (cell.c + 1) * CELL))
        res[sl] = fn(cell, X, Y)
    return res


def mean_l(lab, mask):
    return float(lab[..., 0][mask].mean())


CELLS = []


def load(base):
    global CELLS
    im = np.array(Image.open(os.path.join(DRAWABLE, base)).convert('RGBA'))
    parts, lab, labb = anatomy(im)
    CELLS = cells(im, parts)
    return im, parts, lab, labb


def common_masks(im, parts):
    """Máscaras de partes que usan todas las especies: cabeza, ojos, pico y patas."""
    head = per_cell(im, lambda c, X, Y: smoothstep(c.head_r + 4, c.head_r - 4,
                                                    np.hypot(X - c.head_c[0], Y - c.head_c[1])))
    eyes = per_cell(im, lambda c, X, Y: c.eye_mask.astype(np.float32))
    eyes = cv2.dilate(eyes, np.ones((3, 3), np.uint8))
    beak = per_cell(im, lambda c, X, Y: c.beak_mask.astype(np.float32))
    beak = cv2.dilate(beak, np.ones((3, 3), np.uint8)) * parts['yellow']
    # Dormido no se detecta el pico (está pegado al cuerpo): lo amarillo de los tres cuartos de
    # arriba o, de perfil, lo de delante (las patas recogidas quedan más abajo y atrás).
    def sleep_beak(c, X, Y):
        if c.r != 5:
            return 0 * X
        m = Y < c.y0 + 0.75 * c.h
        if c.view == 'profile':
            # De perfil, el pico apoyado queda delante, a la izquierda.
            m |= X < c.x0 + 0.25 * c.w
        return m.astype(np.float32)
    sleep = per_cell(im, sleep_beak)
    beak = np.maximum(beak, sleep * parts['yellow'])
    # El anillo amarillo del ojo (pegado a él).
    ring = parts['yellow'] & (cv2.dilate(eyes, np.ones((9, 9), np.uint8)) > 0) & (beak == 0)
    legs = parts['yellow'] & (beak == 0) & ~ring
    return head, eyes, beak, ring, legs


def wing_tips(im, parts, t0, t1):
    """Puntas de lo gris fuera del cuerpo (cola y plumas de vuelo): 0 junto al cuerpo y 1 en lo
    más lejano; se pasa de 0 a 1 entre las fracciones [t0] y [t1] de lo que va del borde del
    cuerpo a lo más lejano de la casilla."""
    def fn(c, X, Y):
        sl = (slice(c.r * CELL, (c.r + 1) * CELL), slice(c.c * CELL, (c.c + 1) * CELL))
        d = np.hypot(X - c.body_c[0], Y - c.body_c[1])
        # Lo de la cabeza (el penacho) no cuenta.
        head = head_cell(c, X, Y)
        # De espaldas, además, la cola (lo de abajo): las puntas de las alas cruzadas encima.
        tail = smoothstep(c.y0 + 0.82 * c.h, c.y0 + 0.9 * c.h, Y) if c.view == 'back' else 0
        g = parts['grey'][sl] & (head < 0.5)
        far = d[g].max() if g.any() else c.body_r * 2
        t = (d - c.body_r) / max(1.0, far - c.body_r)
        return np.maximum(smoothstep(t0, t1, t), tail) * (1 - head)
    return per_cell(im, fn)


def head_area(im):
    """Zona de la cabeza: el círculo de la cabeza; dormido, todo lo de arriba (ahí la cabeza
    se hunde en el cuerpo y el círculo cortaría las alas)."""
    return per_cell(im, head_cell)


def head_cell(c, X, Y):
    if c.r == 5:
        return smoothstep(c.y0 + 0.7 * c.h, c.y0 + 0.6 * c.h, Y)
    r = c.head_r - (8 if c.r == 0 else 0)
    return smoothstep(r + 4, r - 4, np.hypot(X - c.head_c[0], Y - c.head_c[1]))


# ---------------------------------------------------------------------------
# Especies


def eye_frame(c, X, Y, R):
    """Coordenadas de la cara relativas a cada ojo, en radios de cabeza [R]: u hacia atrás (de
    perfil, a la derecha; de frente, hacia fuera de la cara, cada ojo su mitad) y v hacia
    abajo. Devuelve (u, v, hay_ojo); sin ojos, se usa dónde estaría (dormido)."""
    if c.view == 'profile':
        if c.eyes:
            ex, ey = np.mean([e[0] for e in c.eyes]), np.mean([e[1] for e in c.eyes])
        else:
            # Dormido: los ojos cerrados quedan a algo más de media altura.
            ex, ey = c.head_c[0] - 8, c.y0 + 0.52 * c.h
        return (X - ex) / R, (Y - ey) / R, True
    if c.view == 'front':
        cx, cy = c.head_c
        if len(c.eyes) >= 2 and max(e[0] for e in c.eyes) - min(e[0] for e in c.eyes) > 30:
            xs = sorted(e[0] for e in c.eyes)
            l, r = xs[0], xs[-1]
            ey = np.mean([e[1] for e in c.eyes])
        else:
            cx = (c.x0 + c.x1) / 2 if c.r == 5 else cx
            ey = c.y0 + 0.52 * c.h if c.r == 5 else cy + 8
            l, r = cx - 26, cx + 26
        right = X > (l + r) / 2
        u = np.where(right, X - r, l - X) / R
        return u, (Y - ey) / R, True
    return None, None, False


def estrilda():
    """Estrilda común: parda con un barrado fino por todo el cuerpo, antifaz rojo por el ojo
    (del pico a detrás del ojo), pico rojo como de cera, mejillas y garganta blanquecinas,
    vientre rosado con una mancha roja en el centro y cola pardo oscura."""
    im, parts, lab, labb = load('pet_cernicalo.png')
    head, eyes, beak, ring, legs = common_masks(im, parts)
    cv = Canvas(im, lab, labb)
    grey, rufous, cream = (soft(parts[k]) for k in ('grey', 'rufous', 'cream'))
    tips = wing_tips(im, parts, 0.2, 0.6)
    ha = head_area(im)
    lg, lr, lc = (mean_l(labb, parts[k]) for k in ('grey', 'rufous', 'cream'))
    plumage = np.clip(grey + rufous + cream, 0, 1)
    # Todo pardo grisáceo; las alas y la espalda algo más cálidas; la cola, oscura.
    cv.shade(grey, (150, 128, 108), lg, 0.8, 0.3)
    cv.shade(rufous, (140, 110, 84), lr, 0.8, 0.15)
    cv.shade(grey * tips, (84, 66, 56), lg, 0.7, 0.3)
    # Vientre: rosado, más blanco arriba (garganta) y con una mancha roja en el centro.
    def belly_red(c, X, Y):
        if c.view == 'back':
            return np.zeros_like(X)
        bx, by = c.body_c
        if c.view == 'profile':
            cx, cy = bx - 0.2 * c.body_r, by + 0.6 * c.body_r
            return smoothstep(1.1, 0.2, np.hypot((X - cx) / (0.6 * c.body_r), (Y - cy) / (0.25 * c.body_r)))
        cy = by + 0.4 * c.body_r
        return smoothstep(1.1, 0.2, np.hypot((X - bx) / (0.22 * c.body_r), (Y - cy) / (0.3 * c.body_r)))
    def throat(c, X, Y):
        if c.view == 'back':
            return np.zeros_like(X)
        y = (c.beak[1] if c.beak else c.head_c[1] + 0.3 * c.head_r) + 0.35 * c.head_r
        return smoothstep(y + 10, y - 6, Y)
    cv.shade(cream, (228, 190, 178), lc, 0.7, 0.15)
    cv.shade(cream * per_cell(im, throat), (246, 240, 232), lc, 0.6, 0.15)
    cv.shade(cream * per_cell(im, belly_red) * 0.85, (208, 70, 74), lc, 0.7, 0.15)
    # Barrado fino y ondulado (más suave en el vientre).
    def bars(c, X, Y):
        wave = np.sin((Y + 2.0 * np.sin(X / 5.0) + 1.5 * np.sin(X / 2.3 + Y / 9.0)) * 2 * np.pi / 4.5)
        # Trozos cortos (no rayas enteras): se cortan con otra onda a lo ancho.
        cut = smoothstep(-0.2, 0.4, np.sin(X / 3.1 + 1.7 * np.sin(Y / 4.0)))
        return smoothstep(0.6, 0.95, wave) * cut
    br = per_cell(im, bars)
    cv.shade((grey * (1 - tips) + rufous) * br * 0.35, (86, 66, 52), lg, 0.6, 0.2)
    cv.shade(cream * br * 0.15, (150, 112, 100), lc, 0.6, 0.2)
    # Antifaz rojo: del pico a algo detrás del ojo, por el ojo.
    def mask(c, X, Y):
        u, v, ok = eye_frame(c, X, Y, c.head_r)
        if not ok:
            return np.zeros_like(X)
        if c.view == 'front':
            band = smoothstep(0.24, 0.16, np.abs(v - 0.02 - 0.12 * np.clip(u, 0, None)))
            return band * smoothstep(0.65, 0.45, u) * smoothstep(-0.75, -0.55, u)
        band = smoothstep(0.2, 0.13, np.abs(v - 0.04 + 0.05 * u))
        # Con el ala alzada, más corto: que no la cruce.
        end = 0.3 if (c.r, c.c) == (0, 0) else 0.75
        return band * smoothstep(end, end - 0.2, u) * smoothstep(-0.95, -0.75, u)
    mk = per_cell(im, mask) * plumage * ha
    cv.shade(mk, (206, 30, 40), lg, 0.5, 0.2)
    # Pico rojo de cera, brillante; patas pardo rosadas.
    cv.shade(soft(beak > 0), (226, 36, 44), 70, 1.0, 0.5)
    cv.shade(soft(ring) * 0.9, (206, 30, 40), 70, 0.8, 0.5)
    cv.shade(soft(legs), (176, 120, 110), 70, 0.8, 0.5)
    out = cv.result()
    keep = eyes > 0
    out[keep] = im[keep]
    return out


# La estrilda ya tiene hoja propia de Meshy (hoja_nitida.py): no se pinta, para no pisarla. Las funciones de este fichero
# las sigue usando pintar_por_partes.py.
SPECIES = {}


def preview(sheet, path):
    cellsv = [(1, 0), (0, 0), (0, 2), (2, 4), (3, 0), (3, 3), (4, 0), (5, 0), (5, 2), (5, 5), (6, 0), (7, 0)]
    canvas = Image.new('RGBA', (len(cellsv) * CELL, CELL), (96, 128, 96, 255))
    img = Image.fromarray(sheet)
    for j, (r, c) in enumerate(cellsv):
        canvas.alpha_composite(img.crop((c * CELL, r * CELL, (c + 1) * CELL, (r + 1) * CELL)), (j * CELL, 0))
    canvas.save(path)


def main(names):
    prev = os.environ.get('PREVIEW')
    for name in names or SPECIES:
        out_name, fn = SPECIES[name]
        sheet = fn()
        Image.fromarray(sheet).save(os.path.join(DRAWABLE, out_name), optimize=True)
        if prev:
            preview(sheet, os.path.join(prev, f'{name}.png'))
        print(name, '->', out_name)


if __name__ == '__main__':
    main(sys.argv[1:])
