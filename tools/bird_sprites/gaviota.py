"""Hoja de la gaviota reidora (de verano), pintada sobre la de la paloma blanca.

La paloma es el mismo modelo que el cuervo y la urraca: el ala se separa bien del cuerpo en los ocho
frames de vuelo (arriba en 0 y 4, abajo en 2 y 6) y el pico de frente es un cono limpio, ya rojo. Se le
pinta encima:

- la **capucha** marrón chocolate (cara, frente, garganta y moño), sin tocar los ojos ni el pico;
- el **manto** (lomo) y las **alas** gris perla, con las **puntas negras**;
- cuello, pecho y cola blancos, y pico y patas de un rojo más oscuro; de perfil, el pico algo más largo.

Como en la paloma todo es blanco, las alas no se pueden buscar por color: van marcadas a mano, con un
polígono por pose (WINGS), y se colocan según el ojo (perfil) o la caja del pájaro (frente y espaldas).

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/gaviota.py [salida.png]
Ver docs/sprites-de-pajaros.md.
"""
import os
import sys

import cv2
import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from recolor_species import CELL, DRAWABLE  # noqa: E402

HOOD = (92, 56, 40)
PEARL = (166, 178, 194)
BLACK = (44, 45, 54)
WHITE = (247, 247, 246)
RED = (190, 40, 42)
# Brillo (L de Lab) medio del plumón de la paloma: lo que se toma como "sin sombra".
BASE_L = 92.0

# Alas de perfil: polígono, raíz, punta y la casilla de la que se midió (para colocarla en otras parecidas).
UP = ([(94, 28), (95, 85), (95, 110), (99, 122), (108, 131), (118, 131), (128, 126), (138, 118), (146, 100), (146, 28)], (110, 125), (116, 42))
DOWN = ([(87, 113), (94, 105), (108, 105), (122, 111), (134, 121), (146, 139), (153, 157), (149, 170), (112, 170), (103, 156), (93, 139), (87, 126)], (95, 110), (134, 166))
FOLDED = ([(99, 106), (108, 101), (122, 103), (133, 99), (143, 107), (147, 125), (143, 136), (136, 142), (125, 141), (113, 137), (105, 129), (99, 118)], (102, 104), (143, 142))
WINGS = {
    (0, 0): UP, (0, 4): UP,
    (0, 1): ([(94, 113), (105, 104), (115, 97), (132, 87), (160, 74), (172, 86), (168, 102), (155, 120), (143, 127), (126, 134), (110, 139), (99, 132)], (100, 125), (162, 86)),
    (0, 2): DOWN, (0, 6): ([(x - 1, y - 4) for x, y in DOWN[0]], (94, 106), (133, 162)),
    (0, 3): ([(91, 116), (105, 106), (115, 98), (135, 89), (162, 81), (170, 95), (164, 112), (150, 126), (130, 134), (114, 141), (99, 134)], (98, 125), (161, 92)),
    (0, 5): ([(89, 114), (106, 104), (120, 98), (140, 90), (164, 83), (170, 97), (160, 118), (136, 132), (114, 139), (99, 135), (91, 126)], (97, 125), (162, 92)),
    (0, 7): ([(92, 119), (109, 106), (125, 99), (160, 89), (168, 104), (152, 122), (136, 133), (114, 141), (99, 136)], (99, 126), (159, 99)),
    (2, 2): ([(98, 104), (106, 97), (118, 88), (135, 79), (162, 72), (170, 88), (156, 108), (140, 115), (128, 117), (118, 123), (107, 122), (99, 113)], (104, 112), (158, 83)),
    (2, 3): ([(99, 98), (111, 90), (125, 82), (156, 74), (164, 90), (152, 109), (135, 116), (121, 122), (107, 119)], (104, 107), (154, 86)),
    (2, 4): ([(104, 98), (117, 91), (135, 85), (161, 82), (168, 98), (150, 111), (138, 116), (121, 123), (107, 119)], (108, 108), (157, 93)),
    (5, 0): ([(103, 113), (114, 104), (135, 104), (150, 114), (161, 130), (158, 141), (140, 143), (120, 138), (106, 126)], (106, 112), (160, 143)),
    (5, 1): ([(91, 115), (104, 104), (125, 106), (145, 114), (160, 130), (166, 146), (150, 149), (125, 144), (100, 131), (92, 123)], (95, 112), (164, 148)),
    (5, 6): ([(99, 120), (109, 110), (135, 108), (150, 124), (161, 140), (155, 147), (130, 146), (108, 139)], (102, 115), (159, 146)),
}
# El ala de detrás, que asoma por delante del pecho en los saltitos.
FAR_WING = {(2, 3): [(20, 107), (37, 108), (43, 128), (20, 134)], (2, 4): [(20, 105), (37, 108), (42, 128), (20, 134)]}
# Alas de frente y de espaldas (la izquierda; la derecha, reflejada): x desde el centro, y desde lo más alto.
F_FOLDED = ([(-62, 57), (-42, 58), (-39, 78), (-41, 98), (-62, 100)], (-42, 58), (-46, 93))
F_HALF = ([(-72, 57), (-42, 55), (-38, 68), (-38, 82), (-42, 100), (-72, 104)], (-40, 60), (-59, 98))
F_OPEN = ([(-88, 26), (-62, 34), (-42, 52), (-41, 78), (-43, 95), (-88, 98)], (-40, 72), (-82, 42))
B_FOLDED = ([(-62, 45), (-30, 55), (-30, 90), (-62, 95)], (-42, 50), (-44, 88))
B_HALF = ([(-80, 45), (-26, 55), (-30, 85), (-80, 100)], (-30, 58), (-64, 88))
B_OPEN = ([(-90, 15), (-60, 30), (-38, 52), (-38, 90), (-90, 95)], (-38, 70), (-79, 30))
FRONT_BACK = {
    (3, 2): F_HALF, (3, 3): F_OPEN, (3, 4): F_HALF, (3, 8): F_OPEN, (6, 0): F_OPEN, (6, 1): F_HALF,
    (4, 2): B_HALF, (4, 3): B_OPEN, (4, 4): B_HALF, (4, 7): B_HALF, (4, 8): B_OPEN,
    (7, 0): B_OPEN, (7, 1): B_HALF, (7, 3): B_HALF,
}
# Dormida: centro y radio de la capucha (sin ojos abiertos con que colocarla) y, de frente, los costados.
SLEEP_HOOD = {(5, 0): (55, 108, 44), (5, 1): (47, 106, 44), (5, 6): (50, 108, 44),
              (5, 2): (81, 97, 50), (5, 3): (84, 100, 51), (5, 4): (79, 98, 50)}
SLEEP_SIDES = {
    (5, 2): ([(18, 112), (34, 114), (36, 130), (41, 150), (30, 160), (18, 160)], [(128, 118), (139, 111), (156, 114), (156, 160), (126, 160)]),
    (5, 3): ([(18, 112), (34, 118), (38, 134), (44, 150), (18, 160)], [(121, 132), (128, 114), (142, 106), (158, 114), (158, 162), (128, 160)]),
    (5, 4): ([(18, 108), (33, 108), (32, 130), (40, 150), (18, 160)], [(127, 130), (130, 112), (145, 106), (158, 112), (158, 162), (128, 160)]),
}


def smoothstep(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def poly(points):
    """Máscara (0 a 1, con el borde suavizado) de un polígono en la casilla."""
    m = np.zeros((CELL * 4, CELL * 4), np.uint8)
    cv2.fillPoly(m, [np.round(np.array(points, np.float32) * 4).astype(np.int32)], 255)
    m = cv2.resize(m, (CELL, CELL), interpolation=cv2.INTER_AREA).astype(np.float32) / 255
    return cv2.GaussianBlur(m, (0, 0), 0.9)


def wing_masks(points, root, tip, X, Y, start=0.7):
    """El ala y su punta negra: lo que pasa de [start] del camino de la raíz a la punta."""
    d = np.array(tip, np.float32) - np.array(root, np.float32)
    t = ((X - root[0]) * d[0] + (Y - root[1]) * d[1]) / (d @ d)
    w = poly(points)
    return w, w * smoothstep(start - 0.07, start + 0.07, t)


def open_eyes(lab, alpha, front):
    """Los ojos abiertos: círculos (x, y, radio). Se busca la pupila (lo oscuro y gordo) y, a su alrededor, el
    ojo mide siempre lo mismo: de perfil, la pupila mira hacia delante; de frente, hacia el pico."""
    dark = ((lab[..., 0] < 30) & (alpha > 200)).astype(np.uint8)
    dark = cv2.morphologyEx(dark, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7)))
    n, _, st, cen = cv2.connectedComponentsWithStats(dark, 8)
    pupils = sorted(tuple(cen[k]) for k in range(1, n) if st[k, 4] >= 90 and st[k, 3] >= 12)
    if not front:
        return [(x + 9.2, y - 1.2, 17.6) for x, y in pupils[:1]]
    if len(pupils) != 2:
        return []
    return [(x + s * 4.4, y - 0.4, 15.2) for (x, y), s in zip(pupils, (-1, 1))]


def longer_beak(cell, red, factor=1.32):
    """De perfil, alarga el pico hacia delante [factor] veces."""
    n, lbl, st, _ = cv2.connectedComponentsWithStats(red.astype(np.uint8), 8)
    # El pico, no las patas: lo rojo más a la izquierda por encima de la barriga.
    cand = [k for k in range(1, n) if st[k, 4] > 60 and st[k, 1] < 125]
    if not cand:
        return cell
    x, y, w, h, _ = st[min(cand, key=lambda k: st[k, 0])]
    base = x + 0.72 * w
    X, Y = np.meshgrid(np.arange(CELL, dtype=np.float32), np.arange(CELL, dtype=np.float32))
    src = np.where(X < base, base - (base - X) / factor, X).astype(np.float32)
    pre = cell.astype(np.float32)
    pre[..., :3] *= pre[..., 3:] / 255
    out = cv2.remap(pre, src, Y, cv2.INTER_CUBIC, borderValue=(0, 0, 0, 0))
    a = np.clip(out[..., 3:], 0, 255)
    rgb = np.where(a > 0, out[..., :3] * 255 / np.maximum(a, 1), 0)
    out = np.clip(np.concatenate([rgb, a], -1), 0, 255).astype(np.uint8)
    res = cell.copy()
    y0, y1 = y - 3, y + h + 3
    res[y0:y1, :int(base)] = out[y0:y1, :int(base)]
    return res


def paint_cell(cell, r, c):
    alpha = cell[..., 3]
    ys, xs = np.nonzero(alpha > 100)
    if not len(ys):
        return cell
    front, back = r in (3, 6) or (r, c) in ((5, 2), (5, 3), (5, 4)), r in (4, 7) or (r, c) in ((5, 5), (5, 7))
    X, Y = np.meshgrid(np.arange(CELL, dtype=np.float32), np.arange(CELL, dtype=np.float32))
    lab = cv2.cvtColor(cell[..., :3].astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
    centers = open_eyes(lab, alpha, front) if not back else []
    if not front and not back and r != 5:
        red = (lab[..., 1] > 22) & (alpha > 60)
        for ex, ey, er in centers:
            red &= np.hypot(X - ex, Y - ey) > er
        cell = longer_beak(cell, red)
        alpha = cell[..., 3]
        lab = cv2.cvtColor(cell[..., :3].astype(np.float32) / 255, cv2.COLOR_RGB2LAB)
        centers = open_eyes(lab, alpha, front)
    # Los ojos, tal cual, con el borde suave; y un aro oscuro alrededor, que tape el filo claro de la paloma.
    eyes, rim = np.zeros(alpha.shape, np.float32), np.zeros(alpha.shape, np.float32)
    for ex, ey, er in centers:
        d = np.hypot(X - ex, Y - ey)
        eyes = np.maximum(eyes, smoothstep(er + 0.4, er - 0.8, d))
        rim = np.maximum(rim, smoothstep(er - 1.2, er - 0.2, d) * smoothstep(er + 1.7, er + 0.7, d))
    # Lo rojo (pico y patas), con su borde.
    red = (smoothstep(9, 20, lab[..., 1]) * (1 - eyes)).astype(np.float32)
    # También sus brillos, que son casi blancos.
    red = cv2.morphologyEx(red, cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (9, 9))) * (1 - eyes)
    rim *= 1 - red
    x0, x1, y0 = xs.min(), xs.max() + 1, ys.min()
    cx = (x0 + x1) / 2
    zero = np.zeros(alpha.shape, np.float32)
    wing, tips, mantle, hood, tail = zero, zero, zero, zero, zero

    if back:
        mantle = zero + 1
        half = (x1 - x0) / 2
        # Coronilla marrón, nuca blanca y el resto gris.
        d = np.hypot((X - cx) * 0.62, Y - (y0 - 2))
        hood = smoothstep(29, 26, d)
        mantle = smoothstep(34, 41, d)
        if (r, c) != (5, 7):
            wide, top = (23, y0 + 77) if r == 5 else (15.5, y0 + 74)
            tail = smoothstep(wide + 1, wide - 1, np.abs(X - cx)) * smoothstep(top - 1, top + 5, Y - 0.018 * (X - cx) ** 2)
        if r == 5:
            low = y0 + (104 if c == 5 else 92)
            tips = smoothstep(low - 8, low, Y) * smoothstep(half - 23, half - 17, np.abs(X - cx))
    if front or back:
        if r != 5:
            points, root, tip = FRONT_BACK.get((r, c), B_FOLDED if back else F_FOLDED)
            for s in (1, -1):
                w, t = wing_masks([(cx + s * x, y0 + y) for x, y in points], (cx + s * root[0], y0 + root[1]), (cx + s * tip[0], y0 + tip[1]), X, Y,
                                  0.72)
                wing, tips = np.maximum(wing, w), np.maximum(tips, t)
        elif front:
            for p in SLEEP_SIDES[(r, c)]:
                w = poly(p)
                wing, tips = np.maximum(wing, w), np.maximum(tips, w * smoothstep(140, 149, Y))
    else:
        if (r, c) in WINGS:
            points, root, tip = WINGS[(r, c)]
        else:
            # De pie: la misma ala plegada, movida con el ojo.
            dx, dy = centers[0][0] - FOLDED_EYE[0], centers[0][1] - FOLDED_EYE[1]
            points, root, tip = [(x + dx, y + dy) for x, y in FOLDED[0]], (FOLDED[1][0] + dx, FOLDED[1][1] + dy), (FOLDED[2][0] + dx, FOLDED[2][1] + dy)
        wing, tips = wing_masks(points, root, tip, X, Y)
        if (r, c) in FAR_WING:
            wing = np.maximum(wing, poly(FAR_WING[(r, c)]) * (1 - red))
        # El manto: una franja gris por el lomo, desde la nuca hasta la cola.
        ex, ey = centers[0][:2] if centers else SLEEP_HOOD[(r, c)][:2]
        bx, by = ex + 26, ey + 10
        body = cv2.morphologyEx((alpha > 100).astype(np.uint8), cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (45, 45)))
        inner = cv2.GaussianBlur(cv2.distanceTransform(body, cv2.DIST_L2, 5), (0, 0), 3)
        angle = np.degrees(np.arctan2(Y - by, X - bx))
        mantle = cv2.GaussianBlur(body.astype(np.float32), (0, 0), 1.2) * smoothstep(20, 13, inner) * smoothstep(-66, -46, angle) * smoothstep(30, 10, angle)
    # Capucha: de perfil, un círculo alrededor del ojo; de frente, desde la frente hasta la garganta. Y el moño.
    if not back:
        if (r, c) in SLEEP_HOOD:
            hx, hy, hr = SLEEP_HOOD[(r, c)]
        elif front:
            hx, hy = (np.mean([p[0] for p in centers]), np.mean([p[1] for p in centers]) - 14) if len(centers) > 1 else (cx, y0 + 40)
            hr = 46
        else:
            hx, hy, hr = centers[0][0] - 1, centers[0][1] - 6, 39
        hood = smoothstep(hr + 1.6, hr - 1.6, np.hypot(X - hx, Y - hy))
        lo, hi = (0.62, 0.8) if r != 5 else (0.62, 0.7) if front else (0.72, 0.8) if c == 1 else (0.82, 0.92)
        hood = np.maximum(hood, smoothstep(hy - hr * lo, hy - hr * hi, Y) * (1 - wing if r == 0 else 1))

    # Pintado: cada parte toma su color y conserva las sombras y las plumas de la paloma.
    L = lab[..., 0].copy()
    if (r, c) in ((0, 0), (0, 4)):
        # Un resto oscuro de la hoja de la paloma entre el moño y el ala alzada.
        L[(L < 70) & (Y < 88) & (X > 78) & (X < 102)] = 78
    out = cell[..., :3].astype(np.float32)

    def shade(mask, color, contrast):
        nonlocal out
        k = np.clip(1 + (L - BASE_L) / 100 * contrast, 0.12, 1.3)[..., None]
        out = out * (1 - mask[..., None]) + np.clip(np.array(color, np.float32) * k, 0, 255) * mask[..., None]

    plumage = (1 - red) * (1 - eyes)
    # Las pestañas (los ojos cerrados) y las cejas se quedan como están, pero más oscuras sobre la capucha.
    shade(plumage * smoothstep(55, 75, L), WHITE, 1.05)
    shade(plumage * mantle * (1 - tail), PEARL, 1.5)
    shade(plumage * wing * (1 - tail), PEARL, 1.9)
    shade(plumage * tips * (1 - tail), BLACK, 2.6)
    shade(plumage * hood, HOOD, 3.0)
    # Pico y patas: rojo oscuro con el brillo del original.
    k = np.clip(L / 60, 0.25, 1.35)[..., None]
    out = out * (1 - red[..., None]) + np.clip(np.array(RED, np.float32) * k, 0, 255) * red[..., None]
    out = out * (1 - rim[..., None]) + np.array((34, 20, 16), np.float32) * rim[..., None]
    res = cell.copy()
    res[..., :3] = np.clip(out, 0, 255).astype(np.uint8)
    return res


# Centro del ojo de la casilla (1, 0), con la que se midió el ala plegada.
FOLDED_EYE = (66.5, 97.0)


def main(out):
    im = np.array(Image.open(os.path.join(DRAWABLE, 'pet_white_dove.png')).convert('RGBA'))
    res = im.copy()
    for r in range(im.shape[0] // CELL):
        for c in range(im.shape[1] // CELL):
            sl = (slice(r * CELL, (r + 1) * CELL), slice(c * CELL, (c + 1) * CELL))
            res[sl] = paint_cell(im[sl].copy(), r, c)
    Image.fromarray(res).save(out, optimize=True)
    print('->', out)


if __name__ == '__main__':
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(DRAWABLE, 'pet_gaviota.png'))
