"""Hojas de la garza bueyera, el flamenco, la cigüeña y la avutarda, con el cuerpo de la abubilla.

De la abubilla se aprovecha el cuerpo (cabeza redonda, cuello marcado y cuerpo fino) y se le quita lo suyo: la
cresta, las franjas de las alas, el pico y las patas. Encima, cada especie lleva su plumaje y su pico, dibujado:

- **garza bueyera**: blanca, con la coronilla, el pecho y el lomo canela, y pico de daga amarillo;
- **flamenco**: rosa, con las puntas de las alas negras y el pico grueso y doblado, de punta negra;
- **cigüeña blanca**: blanca, con las plumas de vuelo negras, y el pico y las patas rojos;
- **avutarda**: cabeza gris con bigotes blancos, collar y lomo canela barrados de negro y barriga blanca.

Todas comparten las **patas largas**: el cuerpo va [LIFT] px más arriba en la casilla y las patas se
dibujan hasta el suelo (no se estira nada). Volando las llevan recogidas (de perfil solo asoman por debajo de la cola) y
dormidas no se ven.

Uso (desde la raíz del repositorio), después de completar_vuelo.py:
    python3 tools/bird_sprites/esbeltas.py              # todas
    python3 tools/bird_sprites/esbeltas.py garza        # solo esas
    OUT=dir python3 tools/bird_sprites/esbeltas.py      # a otra carpeta, para probar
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
from pintura import bill, blur, ellipse, lab_of, local_detail, pupils_of, resize_along, stroke, view_of  # noqa: E402
from recolor_species import CELL, DRAWABLE  # noqa: E402
from retoques import X, Y, cells, load  # noqa: E402

CLASSES = {
    'orange': [(228, 130, 62), (200, 100, 45), (160, 80, 45)],
    'cream': [(240, 205, 165), (225, 175, 130)],
    'dark': [(35, 32, 35), (62, 55, 58)],
    'white': [(238, 232, 232), (200, 192, 194)],
    'brown': [(125, 95, 82)],
}
# Cuánto sube el cuerpo de las de patas largas.
LIFT = 30
GROUND = 164
# Centro de la x de las vistas de frente y de espaldas.
MIDDLE = 88
# Dormida: centro y radios de la cabeza, sitio del pico, y raíz y punta de la cola.
SLEEP_HEAD = {0: (66, 118, 30, 27), 1: (66, 119, 30, 27), 6: (65, 118, 30, 27), 2: (81, 124, 36, 31), 3: (79, 127, 36, 31), 4: (80, 127, 36, 31),
              5: (88, 84, 25, 22), 7: (87, 108, 28, 22)}
SLEEP_BILL = {0: (50, 135), 1: (50, 136), 6: (48, 136), 2: (76, 138), 3: (73, 141), 4: (72, 141)}
SLEEP_TAIL = {0: ((130, 145), (173, 166)), 1: ((130, 146), (173, 166)), 6: ((130, 146), (173, 166)), 2: ((128, 149), (166, 165)),
              3: ((126, 149), (168, 165)), 4: ((126, 149), (171, 165)), 7: ((132, 151), (170, 165))}


class Bird:
    """Una casilla de la abubilla ya sin cresta, pico ni patas, con las máscaras de sus partes."""

    def __init__(self, cell, r, c, tail):
        self.r, self.c, self.view = r, c, view_of(r, c)
        alpha = cell[..., 3]
        lab = lab_of(cell[..., :3])
        self.y0 = y0 = np.nonzero((alpha > 100).any(1))[0].min()
        zero = np.zeros_like(X)
        self.pupils = []
        if self.view == 'profile' and r != 5:
            found = [p for p in pupils_of(lab, alpha, 112, 7, 45, 28) if 48 < p[0] < 76 and p[1] > 84]
            self.pupils = found[:1]
            self.eye = found[0]
            hx, hy, rx, ry = self.eye[0] + 5, self.eye[1] - 1, 23, 23
        elif self.view == 'front' and r != 5:
            hx, hy, rx, ry = MIDDLE, y0 + (59 if r == 3 else 53), 30 if r == 3 else 29, 34 if r == 3 else 31
            self.pupils = [p for p in pupils_of(lab, alpha, hy + 14, 7, 45, 28) if hy - 12 < p[1] < hy + 12 and 8 < abs(p[0] - MIDDLE) < 26]
            self.eye = (MIDDLE, hy)
        elif r == 5:
            hx, hy, rx, ry = SLEEP_HEAD[c]
            self.eye = (hx, hy)
        else:
            hx, hy, rx, ry = MIDDLE, y0 + 34, 20, 20
            self.eye = (hx, hy)
        self.head = head = ellipse(X, Y, hx, hy, rx, ry, 1.2)
        self.hx, self.hy, self.rx, self.ry = hx, hy, rx, ry

        # Fuera la cresta (lo que sobresale de la cabeza por arriba y por los lados)...
        low = hy + (4 if self.view == 'profile' and r != 5 else -6 if r == 5 else 0 if self.view == 'back' else -8)
        far = hx + 42 if self.view == 'profile' else CELL
        gone = (Y < low) & (X < far) & (np.abs(X - hx) < 46)
        if self.view != 'profile' and r != 5:
            # ... sin tocar las alas abiertas.
            gone &= np.abs(X - hx) < 38
            gone &= ~((np.abs(X - hx) > rx + 1) & (Y > (y0 + 42 if self.view == 'front' else y0 + 36)))
        a = np.where(gone, 0, alpha / 255.0)
        # ... y el pico (de perfil).
        if self.view == 'profile':
            front = hx - rx * (0.72 if r != 5 else 0.55)
            if r == 5:
                # La barbilla queda detrás: el corte sigue la curva del pecho.
                a = np.where((X < 49 + 0.4 * np.maximum(Y - 138, 0)) & (Y > hy + 6), 0, a)
            else:
                a = np.where((X < front) & (Y < hy + 31) & (Y > hy - 30), 0, a)
        a = np.maximum(a, head * np.where(self.view == 'profile', 1, Y < hy + 8))
        # Las patas: lo fino de debajo del cuerpo.
        if r in (1, 2, 3, 6):
            belly = 149 if r in (1, 2) else 154 if r == 3 else y0 + 101
            thick = cv2.morphologyEx((a > 0.4).astype(np.uint8), cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (19, 19)))
            under = (Y > belly - 5) & (thick == 0) & ((X < 118) | (self.view != 'profile'))
            a = np.where(under, 0, a)
            if r in (1, 2):
                # Lo que quede por debajo de la barriga también es pata.
                a = np.where((Y > belly + 1) & (X < 116), 0, a)
        if (r, c) == (2, 2):
            # Un trozo suelto pegado al ala.
            a = np.where((X > 148) & (Y > 98) & (Y < 109), 0, a)
        if r == 5:
            # Las espinas finas que asoman por la nuca y junto a la cola.
            wide = cv2.morphologyEx((a > 0.4).astype(np.uint8), cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7)))
            a = np.where((X > 105) & (Y < 156) & (cv2.dilate(wide, np.ones((3, 3), np.uint8)) == 0), 0, a)
        # Solo el pájaro: fuera los restos sueltos.
        n, lbl, st, _ = cv2.connectedComponentsWithStats((a > 0.15).astype(np.uint8), 8)
        a = a * (lbl == 1 + int(np.argmax(st[1:, 4])))
        cell = np.dstack([cell[..., :3], (np.clip(a, 0, 1) * 255).astype(np.uint8)])

        self.detail, kinds = local_detail(cell, CLASSES)
        self.kinds = kinds
        solid = a > 0.4
        # La cola, más corta.
        self.tail = zero
        plumes = np.clip(kinds['dark'] + kinds['white'] + kinds['brown'], 0, 1)
        feathers = cv2.morphologyEx((plumes > 0.5).astype(np.uint8), cv2.MORPH_CLOSE, np.ones((9, 9), np.uint8))
        feathers = cv2.morphologyEx(feathers, cv2.MORPH_OPEN, np.ones((5, 5), np.uint8)).astype(np.float32)
        if self.view == 'profile' and r != 5:
            dx, dy = self.eye[0] - 62, self.eye[1] - 94
            root, tip = (126 + dx * 0.6, 138), (174, 165)
            along = (X - root[0]) * 0.87 + (Y - root[1]) * 0.49
            across = np.abs((Y - root[1]) * 0.87 - (X - root[0]) * 0.49)
            self.tail = smoothstep(-4, 2, along) * smoothstep(13, 11, across)
            wing = np.maximum(feathers * (X > self.eye[0] + 20) * (Y > np.where(X > self.eye[0] + 42, hy - 12, hy + 6)), poly([(x + dx, y + dy) for x, y in flight.MODELS['abubilla']['folded']]))
            self.wing = blur(wing, 0.8) * (1 - self.tail) * (1 - head)
            self.tail_line = (root, tip)
        elif r == 5:
            self.tail_line = SLEEP_TAIL.get(c)
            if self.view == 'profile':
                self.wing = blur(feathers * (X > 80) * (Y > 104) * ((X > 104) | (Y < 146)), 0.8) * (1 - head)
            elif self.view == 'front':
                self.wing = blur(feathers * ((X > 112) | (X < 48)) * (Y > 112), 0.8)
            else:
                self.wing = blur(feathers * (np.abs(X - hx) > 16) * (Y > hy - 4) * ((np.abs(X - hx) > 30) | (Y < y0 + 81) | (c != 5)), 0.8)
            if self.tail_line:
                root, tip = self.tail_line
                self.tail = smoothstep(root[0] - 1, root[0] + 5, X) * smoothstep(root[1] - 9, root[1] - 6, Y - 0.3 * (X - root[0]))
                self.wing = self.wing * (1 - self.tail)
        else:
            self.tail_line = None
            side = np.abs(X - MIDDLE)
            inner = 27 if self.view == 'front' else np.where(Y < y0 + 88, 14 if (r, c) not in ((4, 3), (4, 8), (7, 0)) else 22, 21)
            start = y0 + (56 if self.view == 'front' else 44)
            if self.view == 'front' and np.nonzero(solid.any(0))[0].max() > 140:
                start = y0 + 24
            if (r, c) in ((4, 3), (4, 8), (7, 0)):
                start = y0 + 26
            if self.view == 'back':
                # Las esquinas de la cola no son ala.
                feathers = feathers * ((side > 30) | (Y < y0 + 91))
            self.wing = blur(feathers * (side > inner) * (Y > start), 0.8) * (1 - head)
        if r in (4, 7) or (r, c) == (5, 5):
            top = y0 + (88 if r != 5 else 78)
            self.tail = smoothstep(top - 1, top + 3, Y) * smoothstep(30, 28, np.abs(X - MIDDLE)) * (1 - self.wing)
        self.cell, self.tail_factor, self.barred = cell, tail, self.wing

        # Los ojos abiertos y las rayas de los cerrados.
        eyes, rim = zero, zero
        for px, py in self.pupils[:2]:
            if self.view == 'profile':
                ex, ey, er = px + 2.4, py + 0.4, 9.2
            else:
                ex, ey, er = px + (0.8 if px > MIDDLE else -0.8), py - 0.6, 11.6
            d = np.hypot(X - ex, Y - ey)
            eyes = np.maximum(eyes, smoothstep(er + 0.5, er - 0.7, d))
            rim = np.maximum(rim, smoothstep(er - 1, er, d) * smoothstep(er + 1.7, er + 0.7, d))
        self.eyes, self.rim, self.lids = eyes, rim, zero
        dark = smoothstep(34, 24, lab_of(cell[..., :3])[..., 0])
        if r == 5 and self.view == 'profile':
            self.lids = dark * (X > 51) * (X < 73) * (Y > hy + 1) * (Y < hy + 17)
        elif r == 5 and self.view == 'front':
            bx = SLEEP_BILL[c][0]
            self.lids = dark * (np.abs(X - bx) > 9) * (np.abs(X - hx) < 33) * (Y > hy + 3) * (Y < hy + 17)
        elif self.view == 'front' and not self.pupils:
            self.lids = dark * (np.abs(X - MIDDLE) > 7) * (np.abs(X - MIDDLE) < 28) * (Y > hy - 5) * (Y < hy + 10)

    def tips(self):
        """Las puntas de las alas."""
        side = np.abs(X - MIDDLE)
        if self.view == 'profile':
            if self.r == 5:
                return smoothstep(118, 130, X + 0.4 * (Y - 130))
            return smoothstep(self.eye[0] + 56, self.eye[0] + 66, X + 0.3 * (Y - self.eye[1] - 30))
        if self.r == 5 and self.view == 'front':
            return smoothstep(138, 146, Y)
        wide = np.abs(np.nonzero(self.wing > 0.5)[1] - MIDDLE).max() if (self.wing > 0.5).any() else 0
        if (self.r, self.c) in ((3, 3), (3, 8), (4, 3), (4, 8), (6, 0), (7, 0)):
            return smoothstep(wide - 24, wide - 14, side)
        bottom = np.nonzero((self.wing > 0.5).any(1))[0].max() if wide else CELL
        return smoothstep(bottom - 19, bottom - 9, Y) * (smoothstep(28, 34, side) if (self.r, self.c) == (5, 5) else 1)


class Paint:
    """El color de una casilla, por capas."""

    def __init__(self, bird):
        self.bird = bird
        self.res = np.zeros((CELL, CELL, 3), np.float32)
        solid = bird.cell[..., 3] > 100
        inside = cv2.distanceTransform(solid.astype(np.uint8), cv2.DIST_L2, 5)
        bottom = np.nonzero(solid.any(1))[0].max()
        self.low = smoothstep(14, 0, inside) * smoothstep(bird.y0 + 0.4 * (bottom - bird.y0), bottom, Y)
        # En la cabeza (donde estaba la cresta) y en las franjas del ala, casi sin el detalle de la abubilla.
        calm = np.maximum(bird.head * smoothstep(bird.hy + 8, bird.hy - 4, Y), np.maximum(0.55 * bird.wing, 0.9 * bird.barred * (1 - bird.wing)))
        calm = np.maximum(calm, bird.tail * 0.6)
        if bird.view == 'back':
            calm = np.maximum(calm, bird.head)
            calm = np.maximum(calm, 0.85 * smoothstep(26, 22, np.abs(X - MIDDLE)) * np.clip(bird.kinds['dark'] + bird.kinds['white'], 0, 1))
        self.detail = bird.detail * (1 - calm)
        rng = np.random.default_rng(5)
        self.fluff = blur(rng.normal(0, 1, X.shape), 1.1) * 4

    def __call__(self, mask, color, contrast=1.0, shadow=0.12):
        k = np.clip(1 + (self.detail * contrast + self.fluff) / 100 - self.low * shadow, 0.2, 1.3)[..., None]
        m = np.clip(mask, 0, 1)[..., None]
        self.res = self.res * (1 - m) + np.clip(np.array(color, np.float32) * k, 0, 255) * m


def finish(bird, paint, iris, lid, rim):
    """Los ojos de la abubilla (con el iris de [iris]), su aro ([rim]) y las rayas ([lid]) de los cerrados; y la cola, a su largo."""
    paint(bird.rim, rim, 0, 0)
    paint(bird.lids, lid, 0, 0)
    e = bird.eyes[..., None]
    rgb = bird.cell[..., :3].astype(np.float32)
    lab = lab_of(bird.cell[..., :3])
    chroma = np.hypot(lab[..., 1], lab[..., 2])
    warm = (smoothstep(14, 24, chroma) * smoothstep(60, 50, lab[..., 0]))[..., None]
    rgb = rgb * (1 - warm) + np.array(iris, np.float32) * (lab[..., :1] / 34) * warm
    # Lo anaranjado del borde del ojo.
    edge = np.clip(blur(smoothstep(8, 14, chroma) * smoothstep(48, 56, lab[..., 0]), 0.6) * 1.4, 0, 1)[..., None]
    rgb = rgb * (1 - edge) + 246 * edge
    res = paint.res * (1 - e) + np.clip(rgb, 0, 255) * e
    out = np.dstack([np.clip(res, 0, 255).round().astype(np.uint8), bird.cell[..., 3]])
    if bird.tail_line:
        out = resize_along(out, *bird.tail_line, bird.tail_factor)
    elif bird.tail.any():
        top = bird.y0 + (90 if bird.r != 5 else 80)
        area = np.abs(X - MIDDLE) < 31
        src = np.where((Y > top) & area, top + (Y - top) / bird.tail_factor, Y).astype(np.float32)
        pre = out.astype(np.float32)
        pre[..., :3] *= pre[..., 3:] / 255
        pre = cv2.remap(pre, X, src, cv2.INTER_LINEAR, borderValue=(0, 0, 0, 0))
        rgb = np.where(pre[..., 3:] > 0, pre[..., :3] * 255 / np.maximum(pre[..., 3:], 1), 0)
        out = np.clip(np.concatenate([rgb, pre[..., 3:]], -1), 0, 255).astype(np.uint8)
    return out


# ---------------------------------------------------------------------------
# Patas

def draw_leg(cell, hip, knee, ankle, toes, color, width):
    """Una pata: muslo, rodilla, tarso y dedos ([toes]: dónde acaba cada uno)."""
    m = stroke([hip, knee, ankle], width)
    m = np.maximum(m, stroke([knee, (knee[0], knee[1] + 0.1)], width * 1.55))
    for toe in toes:
        m = np.maximum(m, stroke([ankle, toe], width * 0.85))
    light = stroke([(x - width * 0.22, y) for x, y in (hip, knee, ankle)], width * 0.3)
    rgb = np.array(color, np.float32) * (0.92 + 0.22 * light[..., None])
    a = cell[..., 3:].astype(np.float32) / 255
    m = m[..., None]
    out = m + a * (1 - m)
    res = (np.clip(rgb, 0, 255) * m + cell[..., :3] * a * (1 - m)) / np.maximum(out, 1e-4)
    return np.concatenate([res, out * 255], -1).round().astype(np.uint8)


def legs_layer(r, c, color, long, y0):
    """Las patas de la casilla ([r], [c]), para poner detrás del cuerpo."""
    layer = np.zeros((CELL, CELL, 4), np.uint8)
    lift = LIFT if long else 0
    width = 3.6 if long else 3.2
    far = tuple(v * 0.8 for v in color)
    view = view_of(r, c)
    if r == 5:
        return layer
    if view == 'profile':
        hip = 143 - lift
        if r == 0 and long:
            # Volando, estiradas hacia atrás por debajo de la cola, como las zancudas de verdad.
            for dy, tone in ((-4, far), (1, color)):
                y = hip + dy - flight.FRAMES[c][1]
                layer = draw_leg(layer, (98, y - 6), (127, y + 8), (155, y + 21), [(166, y + 25), (164, y + 28)], tone, width)
            return layer
        # Al andar, una adelante y otra atrás; la que va adelante, en el aire.
        swing = np.sin(c / 9 * 2 * np.pi) if r == 2 else 0
        for base, s, tone in ((101, -swing, far), (86, swing, color)):
            step = s * (11 if long else 7)
            up = max(0.0, np.cos(c / 9 * 2 * np.pi) * (1 if base == 86 else -1)) * (7 if long else 4) if r == 2 else 0
            foot = (base - step - (2 if long else 4), GROUND - up)
            knee = ((base + foot[0]) / 2 + (5 if long else 2) + up * 0.3, (hip + foot[1]) / 2 + (2 if long else 3))
            toes = [(foot[0] - 9, foot[1] + 1.5), (foot[0] - 7, foot[1] - 1), (foot[0] + 5, foot[1] + 1)]
            layer = draw_leg(layer, (base, hip), knee, foot, toes, tone, width)
        return layer
    hip = (y0 + (106 if r == 3 else 98) if view == 'front' else y0 + 92) - lift
    ground = GROUND
    if long and r in (6, 7):
        # Volando de cara o de espaldas: encogidas, solo asoman los dedos.
        for s in (-1, 1):
            x = MIDDLE + s * 10
            toes = [(x + d * 4.6, hip + (9 if d == 0 else 7.5)) for d in (-1, 0, 1)]
            layer = draw_leg(layer, (x, hip - 4), (x, hip), (x, hip + 2), toes, color, 4.6)
        return layer
    elif view == 'back' and not long:
        return layer
    for s in (-1, 1):
        x = MIDDLE + s * 9
        foot = (x + s * 2, ground)
        knee = (x + s * 1.5, (hip + ground) / 2)
        reach = 6.5 if long else 6
        toes = [(foot[0] + d * reach, foot[1] + (2.5 if d == 0 else 1)) for d in (-1, 0, 1)]
        layer = draw_leg(layer, (x, hip), knee, foot, toes, color, width)
    return layer


# ---------------------------------------------------------------------------
# Especies

def bills(cell, bird, profile, front, color, end=None, black_from=0.6):
    """El pico: [profile] y [front] son (curva, punta, grosor), desde la cara."""
    if bird.view == 'back':
        return cell
    r, c = bird.r, bird.c
    if bird.view == 'profile':
        bend, tip, width = profile
        x, y = SLEEP_BILL[c] if r == 5 else (bird.eye[0] - 11, bird.eye[1] + 6)
        if r == 5:
            # Dormida, apoyado hacia abajo.
            a = np.radians(-28)

            def turn(p):
                return p[0] * np.cos(a) - p[1] * np.sin(a), p[0] * np.sin(a) + p[1] * np.cos(a)
            bend, tip = [turn((p[0] * 0.8, p[1] * 0.8)) for p in (bend, tip)]
    else:
        bend, tip, width = front
        x, y = SLEEP_BILL[c] if r == 5 else (MIDDLE, bird.hy + (2 if r == 3 else 3))
    return bill(cell, (x, y), (x + bend[0], y + bend[1]), (x + tip[0], y + tip[1]), width, color, end, black_from)


def fuzzy():
    """Las coordenadas con un borde irregular, de plumón."""
    f = blur(np.random.default_rng(3).normal(0, 1, X.shape), 1.6) * 8
    return X + f, Y + f


def garza(bird):
    paint = Paint(bird)
    white, buff = (249, 247, 242), (236, 168, 96)
    paint(np.ones_like(X), white, 0.8, 0.16)
    paint(bird.wing, (242, 242, 241), 1.1, 0.12)
    paint(bird.tail, white, 0.9)
    fx, fy = fuzzy()
    if bird.view == 'profile':
        crown = bird.head * smoothstep(2, -4, fy - (bird.hy - (8 if bird.r != 5 else 9)) - 0.12 * (bird.hx - X))
        chest = ellipse(fx, fy, bird.hx + 3, bird.hy + 37, 14, 12, 4) if bird.r != 5 else np.zeros_like(X)
        mantle = ellipse(fx, fy, bird.hx + 30, bird.hy + (19 if bird.r != 5 else 1), 15, 7, 3) if bird.r != 5 else np.zeros_like(X)
        paint(np.maximum(chest, mantle) * (1 - bird.eyes), buff, 0.9)
    elif bird.view == 'front':
        crown = bird.head * smoothstep(2, -4, fy - (bird.hy - 14) - 0.008 * (X - bird.hx) ** 2)
        if bird.r != 5:
            paint(ellipse(fx, fy, MIDDLE, bird.hy + 33, 16, 10, 4), buff, 0.9)
    else:
        crown = bird.head * smoothstep(3, -4, fy - (bird.hy + 5) - 0.012 * (X - MIDDLE) ** 2)
        paint(ellipse(fx, fy, MIDDLE, bird.hy + 36, 12, 18, 4) * (1 - bird.wing), buff, 0.9)
    paint(crown, buff, 1.0)
    out = finish(bird, paint, (120, 74, 20), (58, 50, 46), (178, 172, 166))
    return bills(out, bird, ((-20, 1), (-42, 7), 5.4), ((0, 10), (-1, 25), 5.4), (250, 190, 46))


def flamenco(bird):
    paint = Paint(bird)
    paint(np.ones_like(X), (252, 172, 182), 1.0, 0.16)
    paint(bird.wing, (244, 128, 146), 1.2, 0.08)
    paint(bird.wing * bird.tips(), (66, 40, 50), 1.0)
    paint(bird.tail, (246, 146, 160), 0.9)
    out = finish(bird, paint, (150, 90, 20), (74, 34, 44), (214, 118, 134))
    return bills(out, bird, ((-24, -3), (-25, 20), 7.4), ((0, 10), (-1, 21), 7.0), (252, 214, 206), (44, 34, 40), 0.55)


def ciguena(bird):
    paint = Paint(bird)
    white, black = (249, 248, 245), (42, 42, 50)
    paint(np.ones_like(X), white, 0.8, 0.16)
    # Las plumas de vuelo: el borde de atrás del ala, más ancho hacia la punta.
    if bird.view == 'profile' and bird.r != 5:
        quills = smoothstep(-3, 3, (Y - bird.eye[1] - 33) + 0.32 * (X - bird.eye[0] - 45))
    elif bird.view == 'profile':
        quills = smoothstep(-3, 3, (Y - 134) + 0.5 * (X - 120))
    elif (bird.r, bird.c) in ((3, 3), (3, 8), (4, 3), (4, 8), (6, 0), (7, 0)):
        side = np.abs(X - MIDDLE)
        rows = np.where(bird.wing > 0.5, Y, np.nan)
        rows = np.where(np.isnan(rows).all(0), 999, np.nanmin(np.where(np.isnan(rows), 999, rows), 0))
        lead = blur(np.tile(np.minimum(rows, 175).astype(np.float32), (CELL, 1)), 1.5)
        quills = np.maximum(smoothstep(11, 15, Y - lead), smoothstep(66, 72, side))
    else:
        bottom = np.nonzero((bird.wing > 0.5).any(1))[0].max() if (bird.wing > 0.5).any() else CELL
        quills = smoothstep(bottom - 30, bottom - 24, Y)
    paint(bird.wing, white, 1.0, 0.1)
    paint(bird.wing * quills, black, 1.3)
    paint(bird.tail, white, 0.9)
    for px, py in bird.pupils[:2]:
        # La piel oscura de alrededor del ojo.
        paint(smoothstep(12.4, 11.2, np.hypot(X - px - (2.4 if bird.view == 'profile' else 0.8 if px > MIDDLE else -0.8), Y - py)), (70, 62, 64), 0.4, 0)
    out = finish(bird, paint, (70, 44, 30), (52, 44, 46), (70, 62, 64))
    return bills(out, bird, ((-22, 1), (-45, 6), 6.0), ((0, 10), (-1, 26), 5.8), (222, 62, 44))


def avutarda(bird):
    paint = Paint(bird)
    grey, rufous, black, white = (200, 202, 208), (206, 132, 72), (52, 42, 40), (248, 246, 241)
    fx, fy = fuzzy()
    paint(np.ones_like(X), white, 0.8, 0.16)
    # El barrado negro del lomo, ondulado.
    wave = Y + 0.25 * X + 2.2 * blur(np.random.default_rng(8).normal(0, 1, X.shape), 3) * 9
    bars = smoothstep(0.35, 0.7, np.sin(wave * 2 * np.pi / 7.5)) * smoothstep(-0.4, 0.3, blur(np.random.default_rng(9).normal(0, 1, X.shape), 2.2) * 7)
    chest = np.zeros_like(X)
    if bird.view == 'profile' and bird.r != 5:
        chest = ellipse(fx, fy, bird.hx + 5, bird.hy + 34, 20, 11, 4) * (1 - bird.head)
        mantle = np.maximum(bird.wing, ellipse(fx, fy, bird.hx + 27, bird.hy + 21, 15, 9, 3))
    elif bird.view == 'front' and bird.r != 5:
        chest = ellipse(fx, fy, MIDDLE, bird.hy + 34, 30, 9, 4) * (1 - bird.head)
        mantle = bird.wing
    elif bird.view == 'back':
        mantle = np.maximum(bird.wing, smoothstep(bird.hy + 18, bird.hy + 24, fy))
    else:
        mantle = bird.wing
    paint(np.maximum(chest, mantle), rufous, 1.0)
    paint(mantle * bars, black, 0.6)
    # El ala abierta: blanca en medio y con las puntas negras.
    if (bird.r, bird.c) in ((3, 3), (3, 8), (4, 3), (4, 8), (6, 0), (7, 0)):
        side = np.abs(X - MIDDLE)
        paint(bird.wing * smoothstep(38, 46, side), white, 1.2)
        paint(bird.wing * bird.tips(), black, 1.2)
    paint(bird.tail, rufous, 0.9)
    paint(bird.tail * bars, black, 0.6)
    paint(bird.head, grey, 0.8)
    out = finish(bird, paint, (124, 74, 30), (56, 48, 48), (140, 140, 148))
    out = bills(out, bird, ((-10, 0), (-19, 5), 5.6), ((0, 6), (0, 13), 5.6), (150, 152, 160))
    # Los bigotes blancos, desde la base del pico hacia atrás.
    if bird.view == 'profile' and bird.r != 5:
        x, y = bird.eye[0] - 11, bird.eye[1] + 11
        lines = [[(x, y), (x + 6, y + 7), (x + 17, y + 12)], [(x - 1, y + 2), (x + 3, y + 10), (x + 11, y + 17)]]
    elif bird.view == 'front' and bird.r != 5:
        y = bird.hy + 10
        lines = [[(MIDDLE + s * 5, y), (MIDDLE + s * 13, y + 7), (MIDDLE + s * 24, y + 11 + d)] for s in (-1, 1) for d in (0, 6)]
    else:
        lines = []
    for line in lines:
        m = stroke(line, 2.6)[..., None] * (out[..., 3:] > 0)
        out[..., :3] = (out[..., :3] * (1 - m) + np.array((255, 254, 250)) * m).round()
    return out


# Especie: cómo se pinta, cuánto queda de la cola, color de las patas y si son largas.
SPECIES = {
    'garza': (garza, 0.55, (222, 160, 60), True),
    'flamenco': (flamenco, 0.5, (240, 120, 140), True),
    'ciguena': (ciguena, 0.5, (214, 66, 48), True),
    'avutarda': (avutarda, 0.75, (134, 124, 104), True),
}


def build(name):
    painter, tail, legs, long = SPECIES[name]
    base = load('abubilla')
    out = np.zeros_like(base)
    tops = {}
    for r, c, sl in cells(base):
        if r:
            bird = Bird(base[sl].copy(), r, c, tail)
            tops[(r, c)] = bird.y0
            out[sl] = painter(bird)
    # El vuelo de perfil: el cuerpo de pie, sin el ala plegada (ya pintado de cuerpo: no hay hueco que rellenar), y el ala abierta de espaldas, ya pintados.
    bird = Bird(base[CELL:2 * CELL, :CELL].copy(), 1, 0, tail)
    bird.wing = bird.wing * 0
    flying = out.copy()
    flying[CELL:2 * CELL, :CELL] = painter(bird)
    out[:CELL, :8 * CELL] = flight.flight_row(flying, {**flight.MODELS['abubilla'], 'folded': [(0, 0), (1, 0), (1, 1)]}, fold=False)
    for r, c, sl in cells(out):
        cell = out[sl].copy()
        if long and r != 5:
            cell = np.roll(cell, -LIFT, 0)
        under = legs_layer(r, c, legs, long, tops.get((r, c), 0))
        a, b = cell[..., 3:].astype(np.float32) / 255, under[..., 3:].astype(np.float32) / 255
        alpha = a + b * (1 - a)
        rgb = (cell[..., :3] * a + under[..., :3] * b * (1 - a)) / np.maximum(alpha, 1e-4)
        out[sl] = np.clip(np.concatenate([rgb, alpha * 255], -1), 0, 255).round().astype(np.uint8)
    return out


def main(names):
    for name in names or SPECIES:
        Image.fromarray(build(name)).save(os.path.join(os.environ.get('OUT', DRAWABLE), f'pet_{name}.png'), optimize=True)
        print(name)


if __name__ == '__main__':
    main(sys.argv[1:])
