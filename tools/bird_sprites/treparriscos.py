"""Hoja del treparriscos (`pet_treparriscos.png`, *Tichodroma muraria*), pintada sobre la de la lavandera.

La lavandera ya tiene el cuerpo redondeado, sin moño, y la garganta negra. Se le cambia lo que hace
inconfundible al treparriscos:

- el **pico**: muy largo, fino y curvado hacia abajo (dibujado; dormido, el suyo alargado);
- el **plumaje**: cabeza, lomo y vientre grises, y las **alas carmesí** con las plumas de vuelo negras y
  lunares blancos;
- la cola, más corta.

El vuelo de perfil (fila 0) se monta como en las demás especies estilizadas (completar_vuelo.py), con el ala ya
pintada; por eso hay que lanzarlo con la hoja de la lavandera al día.

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/treparriscos.py [salida.png]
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
from pintura import bill, blur, body_center, lab_of, local_detail, pupils_of, resize_along, view_of  # noqa: E402
from recolor_species import CELL, DRAWABLE  # noqa: E402
from retoques import X, Y, cells, load  # noqa: E402

HEAD = (152, 155, 166)
FACE = (204, 206, 214)
BACK = (138, 141, 153)
BELLY = (126, 128, 139)
BLACK = (40, 38, 44)
CRIMSON = (206, 26, 60)
WHITE = (246, 244, 244)
BILL = (46, 44, 52)
FEET = (58, 53, 58)
CLASSES = {
    'dark': [(20, 19, 23), (48, 45, 51)],
    'grey': [(85, 80, 88), (121, 115, 122), (162, 154, 158)],
    'white': [(203, 195, 196), (240, 236, 234)],
}
# Centro del ojo de la casilla (1, 0), con la que se midió el perfil.
EYE = (59.5, 93.0)
# De perfil, el pájaro se mueve a la derecha: sitio para el pico.
SHIFT = 12
# Alas abiertas (la derecha): raíz y punta, x desde el centro del cuerpo e y desde lo más alto.
OPEN = {(3, 3): ((33, 46), (78, 22)), (3, 8): ((33, 46), (78, 22)), (6, 0): ((31, 43), (63, 25)),
        (4, 3): ((33, 53), (76, 25)), (4, 8): ((33, 53), (76, 25)), (7, 0): ((31, 47), (66, 24))}
HALF = {(3, 2), (3, 4), (6, 1), (4, 2), (4, 4), (4, 7), (7, 1), (7, 3)}
# Dormido de perfil: raíz y punta del pico, raíz y punta de la cola, y cuánto se mueve el ala de la casilla 0.
SLEEP = {0: ((50, 137), (25, 158), (136, 143), (166, 166), 0), 1: ((46, 138), (25, 152), (140, 146), (175, 166), -9),
         6: ((46, 138), (22, 156), None, None, -2)}
SLEEP_WING = [(94, 126), (101, 113), (116, 109), (133, 116), (149, 138), (141, 146), (122, 144), (104, 139)]
# Dormido de frente: de dónde sale el pico.
SLEEP_BILL = {2: (75, 134), 3: (75, 133), 4: (68, 133)}


def open_wing_paint(root, tip):
    """Colores de un ala abierta (la derecha): cuánto tiene de negro y los lunares blancos."""
    d = np.array(tip, np.float32) - np.array(root, np.float32)
    size = np.hypot(*d)
    rho = np.hypot(X - root[0], Y - root[1]) / size
    theta = np.degrees(np.arctan2(Y - root[1], X - root[0]) - np.arctan2(d[1], d[0]))
    # Las plumas de fuera son las más largas; el negro empieza más lejos en ellas.
    reach = np.interp(theta, [0, 40, 80, 110], [1.0, 0.84, 0.62, 0.5])
    black = smoothstep(0.52, 0.66, rho / reach)
    spots = np.zeros_like(X)
    a0 = np.degrees(np.arctan2(d[1], d[0]))
    for angle, far in ((7, 0.76), (20, 0.72), (34, 0.66), (49, 0.58)):
        a = np.radians(a0 + angle)
        x, y = root[0] + np.cos(a) * far * size, root[1] + np.sin(a) * far * size
        spots = np.maximum(spots, smoothstep(size * 0.056 + 0.6, size * 0.056 - 0.6, np.hypot(X - x, Y - y)))
    return black, spots


def paint_cell(cell, r, c, wings=True):
    view = view_of(r, c)
    alpha = cell[..., 3]
    ys, _ = np.nonzero(alpha > 100)
    y0, h = ys.min(), ys.max() + 1 - ys.min()
    zero = np.zeros_like(X)
    eye = None
    if view == 'profile' and r != 5:
        L0 = lab_of(cell[..., :3])[..., 0]
        # El ojo de la lavandera toca a veces lo negro: el brillo de la pupila lo sitúa.
        found = [p for p in pupils_of(lab_of(cell[..., :3]), alpha, y0 + 0.5 * h) if 45 < p[0] < 80]
        eye = found[0] if found else (63.0, 101.0)
        ex, ey = eye
        # Fuera el pico viejo; la cola, más corta.
        gone = smoothstep(ex - 15.5, ex - 17, X) * smoothstep(ey - 6, ey - 4, Y) * smoothstep(ey + 20, ey + 17, Y)
        cell[..., 3] = (alpha * (1 - gone * (L0 < 75))).astype(np.uint8)
        dx, dy = ex - EYE[0], ey - EYE[1]
        cell = resize_along(cell, (129 + dx, 134 + dy), (174 + dx, 157 + dy), 0.66)
        cell[(X > 146) & (Y > 90) & (Y < 116)] = 0
    elif r == 5 and view == 'profile':
        base, tip, tail, tail_tip, slide = SLEEP[c]
        cell = resize_along(cell, base, tip, 1.35)
        if tail:
            cell = resize_along(cell, tail, tail_tip, 0.75)
    alpha = cell[..., 3]
    cx = body_center(alpha)
    L = lab_of(cell[..., :3])[..., 0]
    detail, kinds = local_detail(cell, CLASSES)
    dark, white = kinds['dark'], kinds['white']
    side = np.abs(X - cx)

    # Las alas: dónde están, qué parte es negra y qué lunares blancos tienen.
    wing, black, spots = zero, zero, white
    if view == 'profile':
        if r == 5:
            wing = poly([(x + SLEEP[c][4], y) for x, y in SLEEP_WING])
            black = smoothstep(122, 134, X - SLEEP[c][4] + 0.5 * (Y - 128))
        else:
            wing = poly([(x + dx, y + dy) for x, y in flight.MODELS['lavandera']['folded']])
            black = smoothstep(ex + 50, ex + 60, X + 0.75 * (Y - ey - 25))
            if (r, c) == (2, 2):
                # El ala entreabierta.
                wing = np.maximum(wing, smoothstep(ex + 48, ex + 52, X) * smoothstep(ey + 32, ey + 28, Y - 0.35 * (X - ex - 60)))
    elif r == 5 and view == 'front':
        feathers = cv2.morphologyEx(((dark + kinds['grey']) > 0.5).astype(np.uint8), cv2.MORPH_CLOSE, np.ones((9, 9), np.uint8))
        wing = blur(feathers, 0.7) * np.maximum(smoothstep(113, 117, X) * smoothstep(113, 119, Y), smoothstep(48, 44, X) * smoothstep(124, 128, Y))
        black = smoothstep(134, 142, Y)
    elif (r, c) in OPEN:
        wing = smoothstep(30, 33, side)
        root, tip = OPEN[(r, c)]
        right = open_wing_paint((cx + root[0], y0 + root[1]), (cx + tip[0], y0 + tip[1]))
        # La izquierda, la misma reflejada alrededor del cuerpo.
        mirror = np.float32([[-1, 0, 2 * cx], [0, 1, 0]])
        left = [cv2.warpAffine(m.astype(np.float32), mirror, (CELL, CELL)) for m in right]
        black, spots = (np.where(X > cx, a, b) for a, b in zip(right, left))
    else:
        inner, start, band = (30, 40, 57) if view == 'front' else (26, 40, 56)
        if (r, c) in HALF:
            inner = 30 if view == 'front' else 25
        if r in (6, 7):
            band -= 8
        if r == 5:
            inner, start, band = (28, 42, 58) if c == 5 else (31, 32, 50)
        wing = smoothstep(inner - 1.5, inner + 1.5, side) * smoothstep(y0 + start, y0 + start + 6, Y)
        if view == 'front':
            # La barriga (blanca) no es ala.
            wing = wing * np.maximum(1 - white, smoothstep(inner + 5, inner + 7, side))
        black = smoothstep(y0 + band + 1, y0 + band + 9, Y + 0.25 * (side - inner))

    if view == 'profile' and (r, c) != (2, 2):
        # Los lunares, solo por dentro del ala: el filo blanco de la lavandera se queda sin él.
        spots = spots * smoothstep(3, 5, cv2.distanceTransform((wing > 0.5).astype(np.uint8), cv2.DIST_L2, 5))
    if not wings:
        # Para el vuelo: solo el cuerpo.
        wing = zero

    # Lo negro que se queda: la garganta, la cola, los párpados y las patas.
    if view == 'profile':
        if r == 5:
            keep = smoothstep(47, 50, X) * smoothstep(y0 + 36, y0 + 39, Y) * smoothstep(92, 88, X)
            along = (Y - SLEEP[c][0][1]) - (X - SLEEP[c][0][0]) * -0.85
            keep = np.maximum(keep, smoothstep(4, 1, X - SLEEP[c][0][0]) * smoothstep(-10, -7, along))
            keep = np.maximum(keep, smoothstep(130, 134, X))
        else:
            keep = np.maximum(smoothstep(ex + 27, ex + 24, X) * smoothstep(ey + 9, ey + 11, Y), smoothstep(ex + 60, ex + 66, X))
        feet = smoothstep(y0 + 0.87 * h, y0 + 0.89 * h, Y) * smoothstep(118, 114, X)
        face = smoothstep(y0 + 0.5 * h, y0 + 0.36 * h, Y - 0.25 * (X - 60))
    elif view == 'front':
        lid = (y0 + 41, 9) if r == 5 else (y0 + 33, 8)
        bx = SLEEP_BILL[c][0] if r == 5 else cx
        keep = smoothstep(lid[0], lid[0] + 3, Y) * smoothstep(lid[1], lid[1] + 2, np.abs(X - bx))
        keep = np.maximum(keep, smoothstep(y0 + 48, y0 + 50, Y))
        feet = smoothstep(y0 + 0.865 * h, y0 + 0.88 * h, Y) * (r != 5)
        face = smoothstep(y0 + 0.56 * h, y0 + 0.44 * h, Y)
    else:
        keep = smoothstep(22, 20, side) * smoothstep(y0 + 0.5 * h, y0 + 0.54 * h, Y) * (0 if c == 7 and r == 5 else 1)
        feet, face = zero, smoothstep(y0 + 0.42 * h, y0 + 0.34 * h, Y)
    eyes = zero
    if view != 'back' and r != 5:
        # De frente, las dos pupilas (no los mechones negros de la coronilla ni la garganta).
        pupils = [p for p in pupils_of(lab_of(cell[..., :3]), alpha, y0 + 0.62 * h) if y0 + 26 < p[1] < y0 + 46 and 10 < abs(p[0] - cx) < 26]
        for px, py in ([eye] if view == 'profile' else pupils[:2]):
            eyes = np.maximum(eyes, smoothstep(10.6, 9.4, np.hypot(X - px, Y - py)))

    res = cell[..., :3].astype(np.float32)
    low = smoothstep(12, 0, cv2.distanceTransform((alpha > 100).astype(np.uint8), cv2.DIST_L2, 5)) * smoothstep(y0 + 0.4 * h, y0 + 0.9 * h, Y)

    def paint(mask, color, contrast, shadow=0.0):
        nonlocal res
        k = np.clip(1 + detail / 100 * contrast - low * shadow, 0.2, 1.4)[..., None]
        m = np.clip(mask, 0, 1)[..., None]
        res = res * (1 - m) + np.clip(np.array(color, np.float32) * k, 0, 255) * m

    paint(zero + 1, BACK, 1.6, 0.15)
    paint(white, BELLY, 1.0, 0.2)
    paint(white * face, FACE, 0.8)
    paint(dark, HEAD, 2.2)
    paint((dark + kinds['grey'] * (view == 'back') * smoothstep(y0 + 0.66 * h, y0 + 0.7 * h, Y)) * keep, BLACK, 1.6)
    if view != 'front':
        # Las esquinas de la cola, blancas.
        tail = smoothstep(ex + 62, ex + 66, X) if view == 'profile' and r != 5 else smoothstep(132, 136, X) if view == 'profile' else keep
        paint(white * tail * smoothstep(y0 + (0.78 if view == 'back' else 0.5) * h, y0 + (0.84 if view == 'back' else 0.55) * h, Y), WHITE, 0.5)
    paint(wing, CRIMSON, 2.4)
    paint(wing * black, BLACK, 1.8)
    paint(wing * spots, WHITE, 0.3)
    paint((dark + kinds['grey']) * feet, FEET, 1.5)
    res = res * (1 - eyes[..., None]) + cell[..., :3] * eyes[..., None]
    out = np.dstack([np.clip(res, 0, 255).round().astype(np.uint8), alpha])

    # El pico nuevo.
    if view == 'profile' and r != 5:
        out = bill(out, (ex - 10, ey + 6), (ex - 36, ey + 5), (ex - 55, ey + 17), 4.4, BILL)
    elif view == 'front':
        x, y = SLEEP_BILL[c] if r == 5 else (cx, y0 + (37 if r == 3 else 36))
        out = bill(out, (x, y), (x + 1, y + 14), (x - 5, y + (24 if r == 5 else 29)), 5.2, BILL)
    return out


def build():
    sheet = load('lavandera')
    body = paint_cell(sheet[CELL:2 * CELL, :CELL].copy(), 1, 0, wings=False)
    for r, c, sl in cells(sheet):
        if r:
            sheet[sl] = paint_cell(sheet[sl].copy(), r, c)
    # El vuelo: el cuerpo sin el rojo del ala plegada, y el ala abierta ya pintada.
    base = sheet.copy()
    base[CELL:2 * CELL, :CELL] = body
    sheet[:CELL, :8 * CELL] = flight.flight_row(base, flight.MODELS['lavandera'])
    sheet = flight.fold_front(sheet)
    # Todo el perfil de pie, a la derecha: el pico queda dentro de la casilla.
    for r in range(3):
        for c in range(sheet.shape[1] // CELL):
            sl = (slice(r * CELL, (r + 1) * CELL), slice(c * CELL, (c + 1) * CELL))
            moved = np.zeros_like(sheet[sl])
            moved[:, SHIFT:] = sheet[sl][:, :-SHIFT]
            sheet[sl] = moved
    return sheet


if __name__ == '__main__':
    out = sys.argv[1] if len(sys.argv) > 1 else os.path.join(DRAWABLE, 'pet_treparriscos.png')
    Image.fromarray(build()).save(out, optimize=True)
    print('->', out)
