#!/usr/bin/env python3
"""Animaciones de las hojas de partícula: las 35 habilidades y las 8 básicas de elemento.

Cada hoja tiene COLUMNS frames de FRAME px por fila (LARGE_FRAME px las que se dibujan grandes
en el duelo, ver frame_for; el juego deduce el lado del frame del ancho de la hoja):
- fila 0: el proyectil volando hacia la derecha, en bucle (t = i / COLUMNS);
- fila 1: el impacto, de principio a fin (t = (i + 0.5) / COLUMNS: ningún frame queda vacío);
- fila 2 (solo las de elemento): la capa de estado que se pinta encima del enemigo, en bucle.

Cada frame se dibuja en tres capas, con sobremuestreo y luego reducido:
- `under`: brillos y humo, sin contorno;
- `body`: las formas sólidas, a las que se añade el contorno oscuro del juego;
- `over`: destellos y reflejos encima del contorno.

Las coordenadas van en unidades de -1 a 1 (y hacia abajo), como en generate_skills.py.
"""
import math
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter

FRAME = 128          # px de cada frame en la hoja
LARGE_FRAME = 192    # px de cada frame en las hojas que se dibujan grandes (halos, zonas...)
COLUMNS = 6    # frames por fila (el juego lo lee de SkillSheet.COLUMNS / ParticleSheet.COLUMNS)
SS = 6         # sobremuestreo
OUTLINE = (58, 36, 22)
OUTLINE_PX = 2  # grosor del contorno en una hoja de 64 px (se escala con el lado del frame)

FIRE = [(200, 40, 20), (255, 110, 30), (255, 190, 50), (255, 245, 170)]
MAGMA = [(60, 25, 20), (100, 40, 30), (150, 60, 35), (190, 90, 50)]
SMOKE = [(70, 62, 60), (112, 104, 100), (160, 152, 148), (210, 205, 200)]
WATER = [(20, 70, 170), (40, 130, 230), (120, 200, 255), (235, 250, 255)]
ICE = [(40, 120, 190), (120, 210, 245), (200, 240, 255), (255, 255, 255)]
HEAL = [(20, 120, 90), (60, 200, 150), (160, 240, 200), (255, 255, 255)]
ELECTRIC = [(200, 140, 0), (255, 210, 40), (255, 245, 150), (255, 255, 255)]
VOLT = [(40, 70, 200), (90, 160, 255), (190, 225, 255), (255, 255, 255)]
WIND = [(60, 150, 120), (130, 220, 180), (200, 250, 225), (255, 255, 255)]
SKY = [(50, 120, 180), (110, 190, 235), (190, 235, 255), (255, 255, 255)]
STONE = [(70, 60, 55), (120, 110, 100), (165, 155, 145), (215, 210, 200)]
GRANITE = [(80, 82, 92), (125, 128, 140), (170, 172, 182), (225, 226, 232)]
DIRT = [(80, 50, 25), (130, 85, 45), (180, 130, 75), (225, 190, 130)]
SAND = [(150, 105, 45), (210, 165, 85), (240, 210, 140), (255, 245, 210)]
LEAF = [(40, 90, 30), (80, 150, 50), (140, 200, 80), (210, 240, 150)]

TAU = 2 * math.pi


def ease_out(u):
    u = min(1.0, max(0.0, u))
    return 1 - (1 - u) ** 2


def clamp01(u):
    return min(1.0, max(0.0, u))


def bump(u):
    """0 -> 1 -> 0 en u = 0..1."""
    return math.sin(math.pi * clamp01(u))


def rgba(c, a=1.0):
    return tuple(c[:3]) + (int(255 * clamp01(a)),)


def mix(c1, c2, u):
    u = clamp01(u)
    return tuple(int(c1[i] + (c2[i] - c1[i]) * u) for i in range(3))


def rot_pts(pts, ang, cx=0.0, cy=0.0):
    c, s = math.cos(ang), math.sin(ang)
    return [(cx + (x - cx) * c - (y - cy) * s, cy + (x - cx) * s + (y - cy) * c) for x, y in pts]


def move(pts, dx, dy):
    return [(x + dx, y + dy) for x, y in pts]


def ellipse_pts(cx, cy, rx, ry, rot=0.0, n=28):
    pts = [(rx * math.cos(TAU * i / n), ry * math.sin(TAU * i / n)) for i in range(n)]
    return move(rot_pts(pts, rot), cx, cy)


def star(cx, cy, r_out, r_in, n, rot=0.0):
    pts = []
    for i in range(2 * n):
        r = r_out if i % 2 == 0 else r_in
        a = rot + math.pi * i / n
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def flame_pts(cx, by, w, h, ph, lean=0.0):
    """Lengua de fuego hacia arriba: base redonda en (cx, by), punta a [h] por encima."""
    n = 16
    right, left = [], []
    for k in range(n + 1):
        s = k / n
        hw = w * math.cos(s * math.pi / 2) ** 0.8
        sway = lean * s * s * h + 0.07 * h * s * math.sin(TAU * ph + s * 3.5)
        y = by - s * h
        right.append((cx + sway + hw, y))
        left.append((cx + sway - hw, y))
    bottom = [(cx + w * math.cos(a), by + 0.55 * w * math.sin(a)) for a in [math.pi * i / 10 for i in range(11)]]
    return right + left[::-1] + bottom[::-1][1:-1][::-1]


def bolt(x0, y0, x1, y1, segs, amp, rnd):
    """Rayo quebrado entre dos puntos, con desvíos perpendiculares al azar."""
    dx, dy = x1 - x0, y1 - y0
    length = math.hypot(dx, dy) or 1
    nx, ny = -dy / length, dx / length
    pts = [(x0, y0)]
    for i in range(1, segs):
        u = i / segs
        o = rnd.uniform(-amp, amp) * (1 - abs(2 * u - 1) * 0.4)
        pts.append((x0 + dx * u + nx * o, y0 + dy * u + ny * o))
    pts.append((x1, y1))
    return pts


def wave_path(x0, x1, y, amp, ph, n=24, freq=1.5):
    return [(x0 + (x1 - x0) * i / n, y + amp * math.sin(TAU * (ph + freq * i / n))) for i in range(n + 1)]


def bezier(p0, p1, p2, n=20, upto=1.0):
    pts = []
    for i in range(n + 1):
        u = upto * i / n
        pts.append(((1 - u) ** 2 * p0[0] + 2 * (1 - u) * u * p1[0] + u * u * p2[0],
                    (1 - u) ** 2 * p0[1] + 2 * (1 - u) * u * p1[1] + u * u * p2[1]))
    return pts


def plus_pts(cx, cy, r, w):
    return [(cx - w, cy - r), (cx + w, cy - r), (cx + w, cy - w), (cx + r, cy - w), (cx + r, cy + w), (cx + w, cy + w),
            (cx + w, cy + r), (cx - w, cy + r), (cx - w, cy + w), (cx - r, cy + w), (cx - r, cy - w), (cx - w, cy - w)]


def rock_pts(cx, cy, r, rot, seed, n=8):
    rnd = random.Random(seed)
    pts = []
    for i in range(n):
        a = rot + TAU * i / n
        rr = r * rnd.uniform(0.78, 1.05)
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    return pts


def clean_blur(img, radius):
    """Desenfoque gaussiano premultiplicado: el color se desenfoca pesado por su alpha, así el borde
    mantiene su color en vez de oscurecerse."""
    import numpy as np
    arr = np.asarray(img, dtype=np.float32) / 255.0
    alpha = arr[..., 3:4]
    pre = Image.fromarray(np.uint8(np.clip(np.concatenate([arr[..., :3] * alpha, alpha], -1) * 255, 0, 255)), "RGBA")
    pre = np.asarray(pre.filter(ImageFilter.GaussianBlur(radius)), dtype=np.float32) / 255.0
    a = pre[..., 3:4]
    rgb = np.where(a > 1e-4, pre[..., :3] / np.maximum(a, 1e-4), 0)
    return Image.fromarray(np.uint8(np.clip(np.concatenate([rgb, a], -1) * 255, 0, 255)), "RGBA")


class Pen:
    """Capa de dibujo en unidades (-1..1). Cada forma se mezcla con alpha sobre lo anterior."""

    def __init__(self, n):
        self.n = n
        self.img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
        # Desenfoque limpio (premultiplicado): sin él, el borde de una forma desenfocada se
        # oscurece (se mezcla con el negro transparente del fondo). Solo lo activan las partículas
        # que lo necesitan (la arena) para no cambiar el aspecto de las demás.
        self.clean_blur = False

    def p(self, x, y):
        return ((x + 1) / 2 * self.n, (y + 1) / 2 * self.n)

    def u(self, v):
        return v / 2 * self.n

    def _layer(self, paint, blur):
        layer = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        paint(ImageDraw.Draw(layer))
        if blur and self.clean_blur:
            layer = clean_blur(layer, self.u(blur))
        elif blur:
            layer = layer.filter(ImageFilter.GaussianBlur(self.u(blur)))
        self.img.alpha_composite(layer)

    def circle(self, x, y, r, c, a=1.0, blur=0.0):
        self.ellipse(x, y, r, r, c, a, blur)

    def ellipse(self, x, y, rx, ry, c, a=1.0, blur=0.0):
        if rx <= 0 or ry <= 0 or a <= 0:
            return
        box = [self.p(x - rx, y - ry), self.p(x + rx, y + ry)]
        self._layer(lambda d: d.ellipse(box, fill=rgba(c, a)), blur)

    def poly(self, pts, c, a=1.0, blur=0.0):
        if a <= 0 or len(pts) < 3:
            return
        pp = [self.p(x, y) for x, y in pts]
        self._layer(lambda d: d.polygon(pp, fill=rgba(c, a)), blur)

    def line(self, pts, c, w, a=1.0, blur=0.0):
        if a <= 0 or len(pts) < 2 or w <= 0:
            return
        pp = [self.p(x, y) for x, y in pts]
        ww = max(1, int(self.u(w)))
        r = ww / 2

        def paint(d):
            d.line(pp, fill=rgba(c, a), width=ww, joint="curve")
            # Puntas redondeadas.
            for q in (pp[0], pp[-1]):
                d.ellipse([q[0] - r, q[1] - r, q[0] + r, q[1] + r], fill=rgba(c, a))
        self._layer(paint, blur)

    def taper(self, pts, c, w0, w1, a=1.0):
        """Trazo que adelgaza de [w0] a [w1] a lo largo del recorrido."""
        if a <= 0:
            return
        n = len(pts) - 1

        def paint(d):
            for i in range(n):
                w = w0 + (w1 - w0) * i / max(1, n - 1)
                ww = max(1, int(self.u(w)))
                q0, q1 = self.p(*pts[i]), self.p(*pts[i + 1])
                d.line([q0, q1], fill=rgba(c, a), width=ww)
                r = ww / 2
                d.ellipse([q1[0] - r, q1[1] - r, q1[0] + r, q1[1] + r], fill=rgba(c, a))
        self._layer(paint, 0)

    def glow(self, x, y, r, c, a=0.6):
        self.circle(x, y, r * 0.75, c, a, blur=r * 0.45)


class Layers:
    def __init__(self, n):
        self.under, self.body, self.over = Pen(n), Pen(n), Pen(n)
        self.alpha = 1.0  # opacidad global del frame (para los fundidos del final del impacto)


def render(fn, t, seed=0, size=FRAME):
    n = size * SS
    layers = Layers(n)
    fn(layers, t, random.Random(seed))
    under, body, over = (p.img.resize((size, size), Image.LANCZOS) for p in (layers.under, layers.body, layers.over))
    alpha = body.getchannel("A")
    # El contorno solo va por fuera: dentro de la forma se resta, para que las formas que se
    # desvanecen no se oscurezcan con el contorno que quedaría debajo.
    inside = alpha.point(lambda v: min(255, v * 4))
    outline = max(1, round(OUTLINE_PX * size / 64))
    ring = ImageChops.subtract(alpha.filter(ImageFilter.MaxFilter(2 * outline + 1)), inside)
    edge = Image.new("RGBA", (size, size), OUTLINE + (0,))
    edge.putalpha(ring)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for img in (under, edge, body, over):
        out.alpha_composite(img)
    if layers.alpha < 1:
        out.putalpha(out.getchannel("A").point(lambda v: int(v * layers.alpha)))
    return out


def sheet(rows, frame=FRAME):
    """Monta la hoja: [rows] es una lista de (función, en_bucle); cada frame mide [frame] px."""
    img = Image.new("RGBA", (frame * COLUMNS, frame * len(rows)), (0, 0, 0, 0))
    for r, (fn, loop) in enumerate(rows):
        for i in range(COLUMNS):
            t = i / COLUMNS if loop else (i + 0.5) / COLUMNS
            img.alpha_composite(render(fn, t, seed=i * 7 + r, size=frame), (i * frame, r * frame))
    return img


# =============================================================================================
# FUEGO
# =============================================================================================

def fire_proj(L, t, rnd):
    """Básica: gota de fuego con la cola de llamas hacia atrás."""
    L.under.glow(0.15, 0, 0.75, FIRE[1], 0.55)
    for k, (sc, col) in enumerate([(1.0, FIRE[0]), (0.72, FIRE[1]), (0.45, FIRE[2])]):
        tail = rot_pts(flame_pts(0.2, 0, 0.42 * sc, 1.05 * sc + 0.08 * math.sin(TAU * t), t + k * 0.2), -math.pi / 2, 0.2, 0)
        (L.body if k == 0 else L.over).poly(tail, col)
    L.over.ellipse(0.3, 0, 0.2, 0.15, FIRE[3])
    for k in range(3):
        u = (t + k / 3) % 1
        L.over.circle(-0.55 - 0.4 * u, 0.28 * math.sin(TAU * (u + k / 3)), 0.05 * (1 - u) + 0.02, FIRE[2], 1 - u)


def fire_hit(L, t, rnd):
    """Básica: estallido en estrella que se apaga en humo."""
    burst = clamp01(1 - (t - 0.55) / 0.35) if t > 0.55 else 1
    r = 0.3 + 0.6 * ease_out(t / 0.6)
    if burst > 0:
        L.under.glow(0, 0, r * 1.2, FIRE[1], 0.6 * burst)
        L.body.poly(star(0, 0, r, r * 0.5, 8, t * 0.6), FIRE[0], burst)
        L.over.poly(star(0, 0, r * 0.72, r * 0.36, 8, t * 0.6 + 0.2), FIRE[1], burst)
        L.over.circle(0, 0, r * 0.3, FIRE[3], burst)
    if t > 0.4:
        s = (t - 0.4) / 0.6
        for k, (x, y) in enumerate([(-0.25, -0.1), (0.2, -0.2), (0.0, 0.1)]):
            L.body.circle(x, y - 0.45 * s, 0.12 + 0.12 * s, SMOKE[1 + k % 2], 1 - s * 0.85)


def fire_status(L, t, rnd):
    """Capa de quemado: llamitas sueltas por el cuerpo que prenden y se apagan a destiempo, con chispas que suben."""
    # (x, base y, alto máximo, desfase): repartidas por el cuerpo, no un fuego encima.
    flames = [(-0.32, 0.05, 0.26, 0.0), (0.28, -0.12, 0.22, 0.5), (0.05, 0.32, 0.24, 0.25),
              (-0.12, -0.28, 0.2, 0.75), (0.38, 0.28, 0.2, 0.15), (-0.42, 0.34, 0.18, 0.6)]
    for k, (x, by, h, ph) in enumerate(flames):
        life = bump((t + ph) % 1.0)  # crece y se apaga una vez por vuelta del bucle
        if life < 0.08:
            continue
        hh = h * life
        for sc, col, layer in [(1.0, FIRE[1], L.body), (0.6, FIRE[2], L.over), (0.3, FIRE[3], L.over)]:
            layer.poly(flame_pts(x, by, 0.075 * sc * (0.6 + 0.4 * life), hh * sc + 0.01, t * 2 + k * 0.3), col)
    # Chispas que suben y se apagan.
    for k, (x, ph) in enumerate([(-0.2, 0.1), (0.2, 0.45), (0.0, 0.8), (0.35, 0.65)]):
        u = (t + ph) % 1.0
        L.over.circle(x + 0.05 * math.sin(TAU * (u + k * 0.3)), 0.1 - 0.7 * u, 0.025 * (1 - u) + 0.008, FIRE[3], 1 - u)

def fireball_hit(L, t, rnd):
    """Bola de fuego: explosión redonda con onda expansiva, ascuas y humo negro al final."""
    r = 0.22 + 0.55 * ease_out(t / 0.5)
    heat = clamp01(1 - t / 0.75)
    L.under.glow(0, 0, r * 1.5, FIRE[1], 0.7 * heat)
    ring = 0.3 + 0.75 * ease_out(t)
    L.over.line(ellipse_pts(0, 0, ring, ring * 0.9, n=36) + [(ring, 0)], FIRE[3], 0.05 * (1 - t), 0.9 * (1 - t))
    for k in range(8):
        a = TAU * k / 8 + 0.3
        rr = r * (0.75 + 0.12 * (k % 2))
        col = mix(FIRE[2], SMOKE[1], (t - 0.35) / 0.45) if t > 0.35 else FIRE[2]
        L.body.circle(rr * math.cos(a), rr * math.sin(a) - 0.25 * max(0, t - 0.5), r * 0.42, col, 1 - max(0, t - 0.7) / 0.3 * 0.8)
    L.body.circle(0, 0, r * 0.75, mix(FIRE[1], SMOKE[0], (t - 0.4) / 0.5), 1 - max(0, t - 0.7) / 0.3 * 0.8)
    L.over.circle(0, -0.05, r * 0.45 * heat, FIRE[3], heat)
    for k in range(6):
        a = TAU * k / 6 + 0.5
        d = 0.3 + 0.65 * ease_out(t)
        L.over.circle(d * math.cos(a), d * math.sin(a) + 0.3 * t * t, 0.05 * (1 - t) + 0.015, FIRE[2], 1 - t)


def heat_laser_proj(L, t, rnd):
    """Láser de calor: la punta del haz (el juego dibuja el haz por detrás, ver DuelRenderer.drawHeatLaser),
    limpia y sin contorno: el haz (halo naranja, amarillo y núcleo blanco) llega por la izquierda,
    apagándose hacia el borde del frame para fundirse con el del juego, y acaba en un punto
    blanco con su resplandor. Tiembla un poco."""
    L.under.clean_blur = L.over.clean_blur = True
    flick = 1 + 0.08 * math.sin(TAU * t * 2)
    th = 0.2 * flick
    L.under.glow(0.5, 0, 0.6, FIRE[1], 0.6)
    pieces = 10
    for i in range(pieces):
        x0, x1 = -0.95 + 1.5 * i / pieces, -0.95 + 1.5 * (i + 1) / pieces + 0.02
        f = (i + 0.5) / pieces
        L.under.line([(x0, 0), (x1, 0)], FIRE[1], th * 2.4, 0.5 * f, blur=0.08)
        L.over.line([(x0, 0), (x1, 0)], FIRE[2], th * 0.75, 0.95 * f, blur=0.02)
        L.over.line([(x0, 0), (x1, 0)], (255, 255, 255), th * 0.3, f, blur=0.01)
    L.over.circle(0.55, 0, 0.2 * flick, FIRE[2], 0.85, blur=0.05)
    L.over.circle(0.55, 0, 0.1 * flick, (255, 255, 255), blur=0.02)


def heat_laser_hit(L, t, rnd):
    """Láser de calor: impacto fulminante, sin contornos: un fogonazo blanco que ciega un instante,
    una onda de calor que se abre, chorros de llama que salen despedidos, brasas que saltan y caen
    y un humo que sube al final."""
    L.under.clean_blur = L.over.clean_blur = True
    # Mismas direcciones en todos los frames (si no, las brasas saltarían de sitio).
    rnd = random.Random(5)
    e = ease_out(t)
    fade = 1 - t
    flash = clamp01(1 - t * 3)
    L.under.glow(0, 0, 0.55 + 0.4 * e, FIRE[1], 0.75 * fade)
    # Onda de calor que se abre.
    L.under.circle(0, 0, 0.3 + 0.6 * e, FIRE[2], 0.25 * fade, blur=0.12)
    # Chorros de llama hacia fuera.
    for k in range(8):
        a = TAU * k / 8 + 0.3 + rnd.uniform(-0.15, 0.15)
        d0, d1 = 0.08, 0.25 + 0.6 * e * rnd.uniform(0.8, 1.1)
        pts = [((d0 + (d1 - d0) * s) * math.cos(a), (d0 + (d1 - d0) * s) * math.sin(a) - 0.2 * t * s) for s in [i / 6 for i in range(7)]]
        L.over.line(pts, FIRE[0] if t > 0.5 else FIRE[1], 0.16 * (1 - 0.6 * t), 0.7 * fade, blur=0.05)
        L.over.line(pts[:5], FIRE[2], 0.07 * (1 - t), 0.85 * fade, blur=0.025)
    # Bocanadas de llama.
    for k in range(5):
        a = TAU * k / 5 + 1.1
        d = 0.12 + 0.35 * e
        L.over.circle(d * math.cos(a), d * math.sin(a) - 0.12 * t, 0.2 + 0.08 * e, FIRE[1], 0.55 * fade, blur=0.06)
    # Fogonazo blanco.
    L.over.circle(0, 0, 0.32 * (1 - e) + 0.08, FIRE[3], 0.95 * fade, blur=0.04)
    L.over.circle(0, 0, 0.22 * flash + 0.02, (255, 255, 255), flash, blur=0.02)
    # Humo que sube al final.
    if t > 0.5:
        u = (t - 0.5) / 0.5
        for k in range(3):
            L.over.circle(-0.22 + 0.22 * k, -0.15 - 0.35 * u, 0.14 + 0.1 * u, SMOKE[1], 0.35 * (1 - u), blur=0.08)
    # Brasas que saltan y caen.
    for _ in range(9):
        a = rnd.uniform(0, TAU)
        d = (0.25 + 0.65 * e) * rnd.uniform(0.6, 1.0)
        L.over.circle(d * math.cos(a), d * math.sin(a) + 0.35 * t * t, 0.025, FIRE[3] if t < 0.5 else FIRE[2], fade)


def torch_proj(L, t, rnd):
    """Antorcha: aro de fuego alrededor del pájaro (centro libre) con lenguas que salen hacia fuera y giran."""
    r = 0.78
    rot = TAU * t / 10
    ring = ellipse_pts(0, 0, r, r, n=48) + [(r, 0)]
    L.under.line(ring, FIRE[1], 0.3, 0.5, blur=0.08)
    # Lenguas de fuego hacia fuera; las de arriba más altas, como si el calor subiera.
    for k in range(10):
        a = rot + TAU * k / 10
        up = 0.5 + 0.5 * max(0.0, -math.sin(a))
        h = (0.1 + 0.12 * up) * (0.85 + 0.15 * math.sin(TAU * (t * 2 + k * 0.37)))
        f = flame_pts(0, -r + 0.02, 0.07, h, t * 2 + k * 0.3, lean=-0.2 * math.cos(a))
        L.body.poly(rot_pts(f, a + math.pi / 2), FIRE[1])
        L.over.poly(rot_pts(flame_pts(0, -r, 0.035, h * 0.6, t * 2 + k * 0.3), a + math.pi / 2), FIRE[2])
    L.body.line(ring, FIRE[0], 0.12)
    L.over.line(ring, FIRE[2], 0.05)
    # Chispas que recorren el aro en sentido contrario.
    for k in range(3):
        a = -TAU * (t / 3 + k / 3)
        L.over.circle(r * math.cos(a), r * math.sin(a), 0.04, FIRE[3])


def torch_hit(L, t, rnd):
    """Antorcha: el suelo prende; tres llamas brotan a destiempo, crecen y se apagan en ascuas."""
    L.under.ellipse(0, 0.62, 0.7, 0.16, MAGMA[0], 0.5 * bump(t * 0.9 + 0.1))
    for k, (x, h, delay) in enumerate([(-0.45, 0.55, 0.15), (0.0, 0.85, 0.0), (0.45, 0.6, 0.25)]):
        life = clamp01((t - delay) / 0.75)
        if life <= 0 or life >= 1:
            continue
        hh = h * bump(life)
        for sc, col, layer in [(1.0, FIRE[0], L.body), (0.62, FIRE[2], L.over), (0.3, FIRE[3], L.over)]:
            layer.poly(flame_pts(x, 0.6, 0.2 * sc * (0.6 + 0.4 * bump(life)), hh * sc + 0.02, t * 2 + k), col)
    for k in range(5):
        u = clamp01(t * 1.2 - k * 0.08)
        L.over.circle(-0.5 + 0.25 * k + 0.1 * math.sin(k + t * 6), 0.5 - 1.2 * u, 0.04, FIRE[2], bump(u))


# =============================================================================================
# AGUA
# =============================================================================================

def water_proj(L, t, rnd):
    """Básica: gota de agua con su estela de gotitas."""
    wob = 0.04 * math.sin(TAU * t)
    body = rot_pts(flame_pts(0.25, 0, 0.36 + wob, 0.95 - wob, 0, 0), -math.pi / 2, 0.25, 0)
    L.body.poly([(x, y * (1 - wob)) for x, y in body], WATER[1])
    L.over.ellipse(0.25, -0.1, 0.22, 0.09, WATER[2])
    L.over.line([(0.08, -0.17), (0.38, -0.17)], WATER[3], 0.05)
    for k in range(3):
        u = (t + k / 3) % 1
        L.body.circle(-0.55 - 0.4 * u, 0.22 * math.sin(TAU * (u + k / 3)), 0.07 * (1 - u) + 0.025, WATER[2], 1 - u * 0.5)


def water_hit(L, t, rnd):
    """Básica: anillo de gotas que se abre desde una salpicadura central."""
    r = 0.15 + 0.75 * ease_out(t)
    for k in range(10):
        a = TAU * k / 10
        L.body.circle(r * math.cos(a), r * math.sin(a), 0.09 * (1 - t) + 0.03, WATER[2], 1 - t * 0.6)
    L.body.circle(0, 0, 0.35 * (1 - t) + 0.05, WATER[1], 1 - t * 0.5)
    L.over.circle(-0.05, -0.06, 0.15 * (1 - t), WATER[3])


def water_status(L, t, rnd):
    """Capa de enfriado: copos de nieve que caen despacio alrededor del pájaro, girando y con un
    brillo frío, y aparecen y se desvanecen al bajar."""
    L.over.clean_blur = True
    for k, x in enumerate([-0.42, -0.12, 0.18, 0.46, -0.27, 0.32]):
        u = (t + k * 0.17) % 1
        y = -0.45 + 0.9 * u
        sway = 0.06 * math.sin(TAU * (u + k * 0.3))
        alpha = min(1.0, u / 0.15) * (1 - max(0, u - 0.7) / 0.3)
        r = 0.085 + 0.025 * (k % 2)
        L.over.circle(x + sway, y, r * 1.3, ICE[1], 0.35 * alpha, blur=0.04)
        snowflake(L.over, x + sway, y, r, TAU * u * 0.5 + k, ICE[3], 0.022, alpha)
        L.over.circle(x + sway, y, 0.02, ICE[3], alpha)

def water_shot_proj(L, t, rnd):
    """Disparo de agua: chorro con la superficie ondulada, cabeza abultada y gotas que se sueltan."""
    n = 18
    top, bot = [], []
    for i in range(n + 1):
        u = i / n
        x = -1.0 + 1.45 * u
        w = 0.06 + 0.2 * u
        o = 0.05 * math.sin(TAU * (t * 2 - u * 1.5))
        top.append((x, -w + o))
        bot.append((x, w + o))
    L.body.poly(top + bot[::-1], WATER[1])
    L.body.circle(0.5, 0.0, 0.32 + 0.03 * math.sin(TAU * t), WATER[1])
    L.over.line([(x, y + 0.07) for x, y in top[6:]], WATER[2], 0.06)
    L.over.ellipse(0.55, -0.12, 0.13, 0.07, WATER[3])
    for k in range(3):
        u = (t + k / 3) % 1
        L.body.circle(-0.3 - 0.6 * u, (0.28 + 0.1 * k) * (1 if k % 2 else -1) * (0.4 + u), 0.05 * (1 - u) + 0.02, WATER[2])


def water_shot_hit(L, t, rnd):
    """Disparo de agua: corona de salpicadura que sube, gotas en parábola y onda en el charco."""
    base = 0.45
    L.body.ellipse(0, base, 0.3 + 0.35 * ease_out(t), 0.08 + 0.05 * t, WATER[1], 1 - max(0, t - 0.7) / 0.3 * 0.7)
    crown = bump(t / 0.7) if t < 0.7 else 0
    if crown > 0:
        pts = []
        for i in range(9):
            x = -0.35 + 0.7 * i / 8
            hgt = crown * (0.55 if i % 2 == 0 else 0.3) * (1 - abs(x) * 0.8)
            pts.append((x * (1 + 0.4 * t), base - hgt))
        L.body.poly([(-0.4 * (1 + 0.4 * t), base)] + pts + [(0.4 * (1 + 0.4 * t), base)], WATER[1])
        L.over.poly([(-0.22, base)] + [(x * 0.6, base - (base - y) * 0.6) for x, y in pts[2:-2]] + [(0.22, base)], WATER[2])
    for k in range(6):
        a = -math.pi / 2 + (k - 2.5) * 0.4
        v = 1.4
        x = math.cos(a) * v * t * 0.6
        y = base - 0.2 + math.sin(a) * v * t + 2.2 * t * t
        if y < base + 0.05:
            L.body.circle(x, y, 0.07, WATER[2])
    ring = clamp01((t - 0.4) / 0.6)
    if ring > 0:
        L.over.line(ellipse_pts(0, base, 0.3 + 0.55 * ring, 0.08 + 0.1 * ring, n=30) + [(0.3 + 0.55 * ring, base)], WATER[3], 0.035, 1 - ring)


def ice_needle_proj(L, t, rnd):
    """Aguja de hielo: cristal facetado con un destello que la recorre y escarcha detrás."""
    L.under.line([(-0.9, 0), (0.9, 0)], ICE[1], 0.3, 0.4, blur=0.1)
    L.body.poly([(-0.95, 0), (-0.1, -0.17), (0.95, 0), (-0.1, 0.17)], ICE[1])
    L.over.poly([(-0.85, 0), (-0.1, -0.15), (0.88, 0)], ICE[2])
    L.over.line([(-0.7, 0), (0.85, 0)], ICE[3], 0.035)
    gx = -0.7 + 1.4 * t
    L.over.poly(star(gx, -0.05, 0.16, 0.035, 4), ICE[3])
    for k in range(4):
        u = (t + k / 4) % 1
        x = -0.9 - 0.15 * u + 0.05 * k
        y = (0.3 if k % 2 else -0.3) * (0.4 + u)
        L.over.poly(star(x, y, 0.07 * (1 - u) + 0.02, 0.02, 4, u), ICE[3], 1 - u)


def ice_needle_hit(L, t, rnd):
    """Aguja de hielo: la aguja estalla en esquirlas angulosas que salen girando."""
    L.under.glow(0, 0, 0.6, ICE[2], 0.6 * (1 - t))
    L.body.circle(0, 0, 0.25 * (1 - t), ICE[2], 1 - t)
    for k in range(7):
        a = TAU * k / 7 + 0.2
        d = 0.08 + 0.75 * ease_out(t)
        cx, cy = d * math.cos(a), d * math.sin(a) + 0.25 * t * t
        size = 0.17 * (1 - 0.5 * t) * (1 if k % 2 else 0.75)
        shard = rot_pts([(cx - size, cy), (cx + size * 0.2, cy - size * 0.45), (cx + size, cy + size * 0.1)], a + t * 5 * (1 if k % 2 else -1), cx, cy)
        L.body.poly(shard, ICE[1] if k % 3 else ICE[2], 1 - max(0, t - 0.75) / 0.25)
    for k in range(3):
        a = TAU * k / 3 + 1.0
        d = 0.4 + 0.3 * t
        L.over.poly(star(d * math.cos(a), d * math.sin(a), 0.12 * bump(t), 0.03, 4), ICE[3])


def snowflake(pen, x, y, r, rot, c, w, a=1.0):
    """Copo de nieve de seis brazos con dos ramitas en cada uno."""
    for k in range(6):
        ang = rot + k * math.pi / 3
        ex, ey = x + r * math.cos(ang), y + r * math.sin(ang)
        pen.line([(x, y), (ex, ey)], c, w, a)
        bx, by = x + r * 0.55 * math.cos(ang), y + r * 0.55 * math.sin(ang)
        for sign in (-1, 1):
            b = ang + sign * math.pi / 4
            pen.line([(bx, by), (bx + r * 0.35 * math.cos(b), by + r * 0.35 * math.sin(b))], c, w * 0.8, a)


def healing_proj(L, t, rnd):
    """Círculo polar: nieve que gira alrededor del pájaro (centro libre). Una bruma helada en anillo,
    copos de varios tamaños que orbitan a distintas alturas (los de fuera más despacio) y motas de
    escarcha que brillan."""
    r = 0.78
    mist = [(r * math.cos(a), r * math.sin(a)) for a in [TAU * i / 60 for i in range(61)]]
    L.under.line(mist, ICE[2], 0.3, 0.3, blur=0.08)
    L.under.line(mist, ICE[3], 0.08, 0.25, blur=0.03)
    # Copos en órbita: (radio, tamaño, fase, vueltas por ciclo). Un ciclo entero vuelve al principio.
    flakes = [(0.84, 0.11, 0.00, 1), (0.70, 0.07, 0.13, 1), (0.80, 0.08, 0.30, 1), (0.66, 0.09, 0.45, 1),
              (0.88, 0.07, 0.58, 1), (0.74, 0.11, 0.72, 1), (0.82, 0.06, 0.86, 1), (0.68, 0.06, 0.93, 1)]
    for k, (rr, size, ph, turns) in enumerate(flakes):
        a = TAU * (ph + t * turns / 6)
        x, y = rr * math.cos(a), rr * math.sin(a)
        spin = TAU * t / 6 * (1 if k % 2 else -1) + ph * 3
        # Contorno fino propio (azul oscuro): el general es demasiado grueso para copos tan finos.
        snowflake(L.over, x, y, size * 1.05, spin, ICE[0], 0.05, 0.8)
        snowflake(L.over, x, y, size, spin, ICE[1], 0.03)
        snowflake(L.over, x, y, size * 0.9, spin, ICE[3], 0.014)
    # Escarcha: motas que se encienden y se apagan a destiempo.
    for k in range(10):
        a = TAU * (k / 10 + 0.05)
        rr = 0.72 + 0.12 * ((k * 7) % 3) / 2
        glow = bump((t + k * 0.37) % 1)
        L.over.circle(rr * math.cos(a), rr * math.sin(a), 0.025 * glow + 0.005, ICE[3], glow)


def healing_hit(L, t, rnd):
    """Círculo polar: ráfaga de nieve. Un aro de escarcha que se abre y copos que salen girando."""
    e = ease_out(t)
    fade = 1 - t
    L.under.glow(0, 0, 0.4 + 0.5 * e, ICE[2], 0.5 * fade)
    ring = [((0.2 + 0.7 * e) * math.cos(a), (0.2 + 0.7 * e) * math.sin(a)) for a in [TAU * i / 40 for i in range(41)]]
    L.under.line(ring, ICE[2], 0.06 * fade + 0.01, fade)
    for k in range(7):
        a = TAU * k / 7 + 0.3
        rr = 0.15 + 0.7 * e
        snowflake(L.over, rr * math.cos(a), rr * math.sin(a), 0.105 * (1 - 0.4 * t), t * 4 + k, ICE[0], 0.05, 0.8 * fade)
        snowflake(L.over, rr * math.cos(a), rr * math.sin(a), 0.1 * (1 - 0.4 * t), t * 4 + k, ICE[1], 0.03, fade)
        snowflake(L.over, rr * math.cos(a), rr * math.sin(a), 0.09 * (1 - 0.4 * t), t * 4 + k, ICE[3], 0.016, fade)


def frozen_status(L, t, rnd):
    """Capa de congelado (Círculo polar): bloque de hielo translúcido sobre el pájaro, con caras,
    aristas claras, carámbanos abajo y un destello que recorre la superficie."""
    block = [(-0.55, -0.5), (-0.2, -0.68), (0.35, -0.62), (0.62, -0.3), (0.58, 0.35), (0.3, 0.6),
             (-0.3, 0.62), (-0.62, 0.3)]
    L.over.poly(block, ICE[2], 0.38)
    # Caras: dos planos más claros que dan volumen.
    L.over.poly([(-0.55, -0.5), (-0.2, -0.68), (0.35, -0.62), (0.05, -0.3), (-0.35, -0.25)], ICE[3], 0.3)
    L.over.poly([(0.62, -0.3), (0.58, 0.35), (0.3, 0.6), (0.25, 0.1)], ICE[1], 0.2)
    L.over.line(block + [block[0]], ICE[1], 0.035, 0.9)
    for a, b in (((-0.35, -0.25), (0.05, -0.3)), ((0.05, -0.3), (0.25, 0.1)), ((0.25, 0.1), (0.3, 0.6))):
        L.over.line([a, b], ICE[3], 0.02, 0.7)
    # Carámbanos colgando del borde de abajo.
    for x, h in ((-0.35, 0.16), (-0.05, 0.22), (0.22, 0.14)):
        L.over.poly([(x - 0.05, 0.6), (x + 0.05, 0.6), (x, 0.6 + h)], ICE[2], 0.8)
    # Destello que cruza en diagonal.
    u = t
    x0 = -0.7 + 1.4 * u
    L.over.line([(x0 - 0.12, -0.45), (x0 + 0.12, 0.25)], ICE[3], 0.06, 0.6 * bump(u))
    L.over.poly(star(0.4, -0.45, 0.1, 0.03, 4), ICE[3], bump((t + 0.5) % 1))


# =============================================================================================
# AIRE
# =============================================================================================

def air_proj(L, t, rnd):
    """Básica: bola de viento con un remolino dentro y líneas de velocidad detrás."""
    L.under.glow(0.2, 0, 0.6, SKY[1], 0.5)
    L.body.circle(0.25, 0, 0.36, SKY[2])
    sw = [(0.25 + 0.25 * u * math.cos(TAU * (t + u * 0.9)), 0.25 * u * math.sin(TAU * (t + u * 0.9))) for u in [i / 16 for i in range(17)]]
    L.over.line(sw, SKY[1], 0.06)
    L.over.ellipse(0.17, -0.14, 0.1, 0.06, SKY[3])
    for k, y in enumerate([-0.22, 0.0, 0.22]):
        u = (t + k / 3) % 1
        x0 = -0.15 - 0.25 * u
        L.body.line([(x0 - 0.55, y), (x0, y)], SKY[2], 0.07, 1 - u * 0.4)


def air_hit(L, t, rnd):
    """Básica: anillo de viento discontinuo que se abre desde un soplo central."""
    r = 0.2 + 0.7 * ease_out(t)
    for k in range(8):
        a0 = TAU * k / 8 + t
        arc = [(r * math.cos(a0 + s * 0.45), r * math.sin(a0 + s * 0.45)) for s in [i / 6 for i in range(7)]]
        L.body.line(arc, SKY[2], 0.07 * (1 - t) + 0.03, 1 - t * 0.5)
    L.body.circle(0, 0, 0.3 * (1 - t), SKY[2], 1 - t)
    L.over.circle(-0.05, -0.05, 0.12 * (1 - t), SKY[3])


def air_status(L, t, rnd):
    """Capa de ráfaga: líneas de viento que cruzan el cuerpo del enemigo."""
    for k, (y, ln) in enumerate([(-0.08, 0.55), (0.14, 0.7), (0.36, 0.5)]):
        u = (t + k * 0.37) % 1
        x0 = -0.95 + 1.3 * u
        pts = [(x0 + ln * i / 8, y + 0.03 * math.sin(TAU * (i / 8 + u))) for i in range(9)]
        fade = 0.35 + 0.65 * bump(u)
        L.body.line(pts, SKY[2], 0.08, fade)
        L.over.line(pts[3:], SKY[3], 0.035, fade)


def gale_proj(L, t, rnd):
    """Vendaval: remolino pequeño. Embudo de anillos de viento que giran (más anchos arriba),
    bandas que suben en espiral, motas de polvo y hojitas en órbita y una sombra de polvo abajo.
    Se dibuja derecho (sin girar con la dirección): ver DuelRenderer."""
    top, bottom = -0.72, 0.68

    def width(u):
        # u: 0 arriba, 1 abajo. Ancho del embudo, con un leve vaivén que lo hace serpentear.
        return 0.55 * (1 - u) ** 1.1 + 0.07

    def sway(u):
        return 0.09 * math.sin(TAU * t + u * 4.0)

    L.under.glow(0, 0, 0.75, SKY[1], 0.35)
    L.under.ellipse(0.0, bottom + 0.04, 0.32, 0.08, DIRT[3], 0.45)
    # Cuerpo: velo de viento translúcido.
    right, left = [], []
    for i in range(17):
        u = i / 16
        y = top + (bottom - top) * u
        w = width(u)
        right.append((sway(u) + w, y))
        left.append((sway(u) - w, y))
    # Sin contorno (capa de abajo) y difuminado: es aire, no un sólido.
    L.under.poly(right + left[::-1], SKY[2], 0.55, blur=0.03)
    # Anillos que giran: cada uno es una elipse de la que se ve la mitad delantera más clara.
    for k in range(7):
        u = (k + 0.5) / 7
        y = top + (bottom - top) * u
        w = width(u)
        ph = TAU * (t * 2 + k * 0.17)
        back = [(sway(u) + w * math.cos(ph + a), y + w * 0.22 * math.sin(ph + a)) for a in [math.pi + i * math.pi / 10 for i in range(11)]]
        front = [(sway(u) + w * math.cos(ph + a), y + w * 0.22 * math.sin(ph + a)) for a in [i * math.pi / 10 for i in range(11)]]
        L.under.line(back, SKY[1], 0.035, 0.7)
        # La mitad delantera, con un contorno fino azul oscuro propio (el general es demasiado
        # grueso para trazos tan finos): es lo que da forma al remolino.
        L.over.line(front, SKY[0], 0.075, 0.85)
        L.over.line(front, SKY[2] if k % 2 else SKY[1], 0.045, 1.0)
        L.over.line(front[2:-2], SKY[3], 0.018, 0.9)
    # Bandas que suben en espiral por el embudo.
    for k in range(3):
        pts = []
        for i in range(13):
            u = 1 - i / 12
            y = top + (bottom - top) * u
            a = TAU * (t * 1.5 + k / 3 + u * 1.2)
            pts.append((sway(u) + width(u) * math.cos(a), y + width(u) * 0.2 * math.sin(a)))
        L.over.line(pts, WIND[3], 0.03, 0.6)
    # Motas de polvo y hojitas en órbita (detrás o delante según su lado de la órbita).
    for k in range(5):
        u = 0.15 + 0.17 * k
        y = top + (bottom - top) * u
        a = TAU * (t * 2 + k * 0.37)
        r = width(u) + 0.12
        x = sway(u) + r * math.cos(a)
        yy = y + r * 0.22 * math.sin(a)
        layer = L.over if math.sin(a) > 0 else L.under
        if k % 2:
            layer.ellipse(x, yy, 0.06, 0.03, LEAF[2])
        else:
            layer.circle(x, yy, 0.035, DIRT[3])


def gale_hit(L, t, rnd):
    """Vendaval: el remolino se deshace. Brazos de viento en espiral que se abren girando y hojitas
    y polvo que salen despedidos."""
    e = ease_out(t)
    fade = 1 - t
    L.under.glow(0, 0, 0.4 + 0.5 * e, SKY[1], 0.5 * fade)
    for k in range(5):
        a0 = TAU * k / 5 + t * 3
        pts = []
        for i in range(12):
            v = i / 11
            r = (0.08 + 0.8 * e) * v
            a = a0 + v * 2.2
            pts.append((r * math.cos(a), r * 0.75 * math.sin(a)))
        L.under.line(pts, SKY[1], 0.1 * fade + 0.02, 0.5 * fade, blur=0.02)
        L.over.line(pts, SKY[0], 0.07 * fade + 0.02, 0.85 * fade)
        L.over.line(pts, SKY[2], 0.045 * fade + 0.005, fade)
        L.over.line(pts[4:], SKY[3], 0.018, fade)
    L.under.circle(0, 0, 0.22 * (1 - e), SKY[3], fade)
    for k in range(6):
        a = TAU * k / 6 + 0.4
        r = 0.15 + 0.75 * e
        x, y = r * math.cos(a + t * 2), r * 0.8 * math.sin(a + t * 2)
        if k % 2:
            L.over.ellipse(x, y, 0.07 * fade + 0.01, 0.035 * fade + 0.005, LEAF[2], fade)
        else:
            L.over.circle(x, y, 0.04 * fade, DIRT[3], fade)


def static_aura_proj(L, t, rnd):
    """Electricidad estática: anillo eléctrico alrededor del pájaro (centro libre) con arcos que chisporrotean."""
    r = 0.8
    ring = ellipse_pts(0, 0, r, r, n=48) + [(r, 0)]
    L.under.line(ring, ELECTRIC[1], 0.24, 0.35, blur=0.07)
    L.body.line(ring, ELECTRIC[0], 0.06)
    L.over.line(ring, ELECTRIC[2], 0.025)
    # Arcos quebrados que saltan por el anillo; cambian en cada frame.
    arcs = random.Random(int(t * 60) + 3)
    for k in range(6):
        a0 = TAU * (k / 6 + t / 6)
        a1 = a0 + 0.55
        pts = []
        for i in range(7):
            u = i / 6
            a = a0 + (a1 - a0) * u
            rr = r + (arcs.uniform(-0.09, 0.09) if 0 < i < 6 else 0)
            pts.append((rr * math.cos(a), rr * math.sin(a)))
        L.body.line(pts, ELECTRIC[1], 0.07)
        L.over.line(pts, ELECTRIC[3], 0.025)
    for k in range(3):
        a = -TAU * (t / 3 + k / 3)
        L.over.circle(r * math.cos(a), r * math.sin(a), 0.045, ELECTRIC[3])


def electric_status(L, t, rnd):
    """Capa de electrocutado: chispas quebradas que saltan sobre el cuerpo del enemigo."""
    sparks = random.Random(int(t * 60) + 11)
    for k, (cx, cy) in enumerate([(-0.3, -0.1), (0.25, -0.25), (0.05, 0.25), (0.35, 0.2)]):
        if (k + int(t * 6)) % 2:
            continue
        a = sparks.uniform(0, TAU)
        x0, y0 = cx - 0.16 * math.cos(a), cy - 0.16 * math.sin(a)
        x1, y1 = cx + 0.16 * math.cos(a), cy + 0.16 * math.sin(a)
        pts = bolt(x0, y0, x1, y1, 4, 0.06, sparks)
        L.body.line(pts, ELECTRIC[1], 0.06)
        L.over.line(pts, ELECTRIC[3], 0.022)
    L.over.circle(0.0, -0.05, 0.03, ELECTRIC[3], 0.8)


def static_proj(L, t, rnd):
    """Electricidad estática: bola chisporroteante con arcos cortos que cambian en cada frame."""
    L.under.glow(0, 0, 0.75, ELECTRIC[1], 0.55)
    for k in range(6):
        a = TAU * k / 6 + rnd.uniform(-0.4, 0.4)
        r = rnd.uniform(0.55, 0.8)
        pts = bolt(0.15 * math.cos(a), 0.15 * math.sin(a), r * math.cos(a), r * math.sin(a), 4, 0.14, rnd)
        L.under.line(pts, ELECTRIC[1], 0.16, 0.6, blur=0.05)
        L.over.line(pts, ELECTRIC[1], 0.07)
        L.over.line(pts, ELECTRIC[3], 0.03)
        L.over.circle(pts[-1][0], pts[-1][1], 0.04, ELECTRIC[3])
    L.body.circle(0, 0, 0.25 + 0.03 * math.sin(TAU * t), ELECTRIC[1])
    L.over.circle(0, 0, 0.17, ELECTRIC[2])
    L.over.circle(-0.04, -0.04, 0.08, ELECTRIC[3])


def static_hit(L, t, rnd):
    """Electricidad estática: fogonazo con descargas ramificadas que parpadean."""
    flash = 1 - t
    L.under.glow(0, 0, 0.7, ELECTRIC[2], 0.8 * flash)
    L.over.circle(0, 0, 0.3 * flash, ELECTRIC[3], flash)
    n = 5 if t < 0.6 else 3
    for k in range(n):
        a = TAU * k / n + rnd.uniform(-0.3, 0.3)
        r = (0.3 + 0.6 * ease_out(t * 1.4)) * rnd.uniform(0.75, 1.0)
        pts = bolt(0.12 * math.cos(a), 0.12 * math.sin(a), r * math.cos(a), r * math.sin(a), 4, 0.15, rnd)
        L.under.line(pts, ELECTRIC[1], 0.18, 0.6 * (1 - t * 0.5), blur=0.05)
        L.over.line(pts, ELECTRIC[1], 0.08, 1 - t * 0.5)
        L.over.line(pts, ELECTRIC[3], 0.03, 1 - t * 0.5)
        if t > 0.3:
            L.over.poly(star(pts[-1][0], pts[-1][1], 0.1, 0.03, 4, t), ELECTRIC[2], 1 - t * 0.6)


def static_rebound_proj(L, t, rnd):
    """Electricidad estática: el rayo que devuelve el anillo al tocar un ataque. Un rayo gordo y
    quebrado que cruza el frame (la cola atrás, la cabeza delante), con un halo ancho, núcleo blanco,
    ramas que parpadean (cambian en cada frame) y una cabeza que chisporrotea."""
    L.under.clean_blur = L.over.clean_blur = True
    pts = bolt(-0.95, 0.0, 0.6, 0.0, 6, 0.28, rnd)
    # Halo ancho y difuso, más fuerte hacia la cabeza.
    L.under.line(pts, ELECTRIC[1], 0.55, 0.4, blur=0.12)
    L.under.line(pts[2:], ELECTRIC[2], 0.32, 0.55, blur=0.06)
    # Cuerpo: gordo, adelgazando hacia la cola.
    L.over.taper(pts, ELECTRIC[0], 0.14, 0.34)
    L.over.taper(pts, ELECTRIC[1], 0.1, 0.27)
    L.over.taper(pts, ELECTRIC[2], 0.05, 0.16)
    L.over.taper(pts, ELECTRIC[3], 0.025, 0.08)
    # Ramas cortas que salen del cuerpo hacia atrás.
    for i in rnd.sample(range(1, 5), 2):
        x, y = pts[i]
        side = rnd.choice((-1, 1))
        br = bolt(x, y, x - rnd.uniform(0.2, 0.35), y + side * rnd.uniform(0.25, 0.4), 3, 0.08, rnd)
        L.over.line(br, ELECTRIC[1], 0.06)
        L.over.line(br, ELECTRIC[3], 0.022)
    # Cabeza: bola brillante con chispas que saltan delante.
    hx, hy = pts[-1]
    L.under.glow(hx, hy, 0.4, ELECTRIC[2], 0.9)
    L.over.circle(hx, hy, 0.22 + 0.03 * math.sin(TAU * t * 2), ELECTRIC[1])
    L.over.circle(hx, hy, 0.15, ELECTRIC[2])
    L.over.circle(hx - 0.02, hy - 0.02, 0.08, ELECTRIC[3])
    for k in range(4):
        a = rnd.uniform(-1.3, 1.3)
        r = rnd.uniform(0.22, 0.36)
        sp = bolt(hx + 0.1 * math.cos(a), hy + 0.1 * math.sin(a), hx + r * math.cos(a), hy + r * math.sin(a), 3, 0.06, rnd)
        L.over.line(sp, ELECTRIC[1], 0.045)
        L.over.line(sp, ELECTRIC[3], 0.018)


def megaspark_proj(L, t, rnd):
    """
    Megalochispa: un **tramo de rayo** que se repite a lo largo de todo el rayo (DuelRenderer lo
    dibuja en mosaico desde el borde hasta la cabeza). Empieza y acaba a media altura en los dos
    bordes del frame, para que los tramos empalmen; sin cabeza. Zigzag marcado, halo ancho, núcleo
    blanco y una o dos ramas cortas que cambian en cada frame (parpadeo).
    """
    pts = bolt(-1.0, 0, 1.0, 0, 7, 0.38, rnd)
    L.under.line(pts, VOLT[1], 0.5, 0.55, blur=0.12)
    L.under.line(pts, VOLT[2], 0.26, 0.6, blur=0.05)
    L.over.line(pts, VOLT[1], 0.16)
    L.over.line(pts, VOLT[3], 0.07)
    for _ in range(rnd.randint(1, 2)):
        i = rnd.randint(2, 5)
        bx, by = pts[i]
        br = bolt(bx, by, bx + rnd.uniform(0.2, 0.4), by + rnd.choice((-1, 1)) * rnd.uniform(0.3, 0.5), 3, 0.1, rnd)
        L.over.line(br, VOLT[1], 0.08)
        L.over.line(br, VOLT[3], 0.03)


def megaspark_hit(L, t, rnd):
    """Megalochispa: un rayo cae del cielo sobre el punto, fogonazo y onda en el suelo."""
    ground = 0.45
    strike = t < 0.6
    if strike:
        pts = bolt(rnd.uniform(-0.25, 0.25), -1.05, 0, ground, 7, 0.22, rnd)
        L.under.line(pts, VOLT[1], 0.35, 0.6, blur=0.1)
        L.over.line(pts, VOLT[1], 0.13)
        L.over.line(pts, VOLT[3], 0.05)
    L.under.glow(0, ground, 0.6, VOLT[2], 0.9 * (1 - t))
    L.over.circle(0, ground, 0.22 * (1 - t), VOLT[3], 1 - t)
    ring = clamp01((t - 0.2) / 0.8)
    if ring > 0:
        L.body.line(ellipse_pts(0, ground, 0.2 + 0.65 * ring, 0.06 + 0.14 * ring, n=30) + [(0.2 + 0.65 * ring, ground)], VOLT[1], 0.06, 1 - ring * 0.7)
    for k in range(4):
        a = -math.pi / 2 + (k - 1.5) * 0.7
        d = 0.15 + 0.6 * t
        L.over.poly(star(d * math.cos(a), ground + d * math.sin(a) + 0.4 * t * t, 0.08, 0.025, 4), VOLT[2], 1 - t * 0.6)


def zephyr_proj(L, t, rnd):
    """Céfiro: corrientes de viento girando alrededor del pájaro (centro libre), con hojas en órbita."""
    r = 0.78
    L.under.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], WIND[2], 0.2, 0.3, blur=0.06)
    rot = TAU * t / 3
    for k in range(3):
        a0 = rot + TAU * k / 3
        # Cada corriente se abre un poco hacia fuera y engorda hacia la cabeza (sentido del giro).
        path = [((r - 0.08 + 0.14 * u) * math.cos(a0 + 1.8 * u), (r - 0.08 + 0.14 * u) * math.sin(a0 + 1.8 * u))
                for u in [i / 18 for i in range(19)]]
        L.body.taper(path, WIND[1], 0.03, 0.1)
        L.over.taper(path[6:], WIND[3], 0.01, 0.035)
    for k in range(2):
        a = TAU * (t / 2 + k / 2) + 0.9
        x, y = 0.9 * math.cos(a), 0.9 * math.sin(a)
        spin = TAU * t * (1 if k else -1)
        L.body.poly(ellipse_pts(x, y, 0.11, 0.05, spin, n=16), LEAF[2])
        L.over.line([(x - 0.07 * math.cos(spin), y - 0.07 * math.sin(spin)), (x + 0.07 * math.cos(spin), y + 0.07 * math.sin(spin))], LEAF[0], 0.018)


def zephyr_hit(L, t, rnd):
    """Céfiro: ráfaga en remolino que se abre en espiral y lanza hojas hacia fuera."""
    rot = t * 2.5
    r = 0.25 + 0.6 * ease_out(t)
    for k in range(3):
        a0 = rot + TAU * k / 3
        arc = [((0.3 + 0.7 * s) * r * math.cos(a0 + s * 2.2), (0.3 + 0.7 * s) * r * math.sin(a0 + s * 2.2)) for s in [i / 14 for i in range(15)]]
        L.body.line(arc, WIND[1], 0.08, 1 - max(0, t - 0.6) / 0.4)
        L.over.line(arc[4:], WIND[3], 0.03, 1 - max(0, t - 0.6) / 0.4)
    for k in range(4):
        a = TAU * k / 4 + 0.6
        d = 0.15 + 0.75 * ease_out(t)
        x, y = d * math.cos(a), d * math.sin(a)
        L.body.poly(ellipse_pts(x, y, 0.11, 0.05, a + t * 8, n=14), LEAF[2], 1 - max(0, t - 0.7) / 0.3)


def tornado_proj(L, t, rnd):
    """Tornado: embudo con bandas que bajan girando y piedrecitas en órbita."""
    top, bottom = -0.78, 0.72
    n = 14
    right, left = [], []
    for i in range(n + 1):
        u = i / n
        y = top + (bottom - top) * u
        w = 0.62 * (1 - u) ** 1.2 + 0.08
        sway = 0.1 * math.sin(TAU * t + u * 3.5)
        right.append((sway + w, y))
        left.append((sway - w, y))
    # Piedras por detrás del embudo (la mitad de la órbita que queda atrás).
    orbit = []
    for k in range(3):
        a = TAU * (t + k / 3)
        y = -0.35 + 0.45 * k
        w = 0.62 * (1 - (y - top) / (bottom - top)) ** 1.2 + 0.25
        orbit.append((w * math.cos(a), y + 0.08 * math.sin(a), math.sin(a) > 0))
    for x, y, front in orbit:
        if not front:
            L.body.circle(x, y, 0.06, STONE[1])
    L.body.poly(right + left[::-1], (165, 205, 185))
    for k in range(5):
        u = ((k + t * 2) / 5) % 1
        y = top + (bottom - top) * u
        w = 0.62 * (1 - u) ** 1.2 + 0.08
        sway = 0.1 * math.sin(TAU * t + u * 3.5)
        L.over.line([(sway - w * 0.85, y - 0.05), (sway + w * 0.85, y + 0.05)], WIND[3] if k % 2 else STONE[1], 0.05, 0.8)
    for x, y, front in orbit:
        if front:
            L.body.circle(x, y, 0.07, STONE[2])
    L.under.ellipse(0.05, bottom + 0.05, 0.3, 0.09, DIRT[3], 0.7)


def tornado_hit(L, t, rnd):
    """Tornado: remolino de polvo que gira y se abre, despidiendo piedras."""
    rot = t * 4
    r = 0.2 + 0.55 * ease_out(t)
    for k in range(8):
        a = rot + TAU * k / 8
        rr = r * (0.5 + 0.5 * k / 8)
        L.body.circle(rr * math.cos(a), rr * math.sin(a) * 0.6 + 0.1, 0.12 + 0.08 * t, DIRT[3] if k % 2 else STONE[3], 1 - max(0, t - 0.6) / 0.4)
    L.under.glow(0, 0.1, 0.6, DIRT[3], 0.5 * (1 - t))
    for k in range(4):
        a = TAU * k / 4 + 0.4
        d = 0.2 + 0.7 * t
        L.body.poly(rock_pts(d * math.cos(a), d * math.sin(a) * 0.6 + 0.1 + 0.3 * t * t, 0.07, t * 6, k, n=5), STONE[1], 1 - max(0, t - 0.7) / 0.3)


# =============================================================================================
# TIERRA
# =============================================================================================

def earth_status(L, t, rnd):
    """Capa de tierra: piedrecitas y polvo que botan a los pies del enemigo."""
    for k, x in enumerate([-0.45, -0.15, 0.15, 0.45]):
        u = (t + k * 0.29) % 1
        y = 0.9 - 0.25 * bump(u)
        L.body.poly(rock_pts(x, y, 0.08, TAU * u, k, n=6), STONE[2] if k % 2 else DIRT[2])
        L.under.circle(x, 0.94, 0.09 * (1 - bump(u)) + 0.03, DIRT[3], 0.7)


def stone_proj(L, t, rnd):
    """Roca: pedrusco facetado que da una vuelta entera, con polvo detrás."""
    rot = TAU * t
    for k in range(3):
        u = (t + k / 3) % 1
        L.under.circle(-0.5 - 0.45 * u, 0.25 * (k - 1), 0.1 * (1 - u) + 0.04, STONE[3], 0.75 * (1 - u))
    L.body.poly(rock_pts(0.15, 0, 0.5, rot, 21, n=7), STONE[1])
    L.over.poly(move(rock_pts(0.15, 0, 0.3, rot, 21, n=7), -0.08, -0.1), STONE[2])
    L.over.poly(move(rock_pts(0.15, 0, 0.12, rot, 21, n=7), -0.15, -0.18), STONE[3])
    crack = rot_pts([(0.15, -0.35), (0.22, -0.05), (0.08, 0.15), (0.2, 0.35)], rot, 0.15, 0)
    L.over.line(crack, STONE[0], 0.035)


def stone_hit(L, t, rnd):
    """Roca: el pedrusco se parte en trozos que caen con gravedad, con una nube de polvo."""
    for k, (x, y) in enumerate([(-0.25, 0.1), (0.2, 0.05), (0.0, 0.2)]):
        s = ease_out(t)
        L.under.circle(x * (1 + s), y - 0.15 * s, 0.15 + 0.2 * s, STONE[3], 0.75 * (1 - t))
    chunks = [(-1.9, 0.27, 0.2), (-1.2, 0.2, 0.16), (-0.6, 0.18, 0.13), (0.4, 0.22, 0.17), (1.1, 0.16, 0.12)]
    for k, (a, v, sz) in enumerate(chunks):
        x = math.cos(a - math.pi / 2 + math.pi / 2) * v * 3 * t * (1 if k % 2 else -1) * 0.6 + (k - 2) * 0.05
        y = -v * 3.5 * t + 2.3 * t * t
        L.body.poly(rock_pts(x, y, sz, t * (5 if k % 2 else -5), 30 + k, n=5), STONE[1 + k % 2], 1 - max(0, t - 0.8) / 0.2)
        L.over.poly(move(rock_pts(x, y, sz * 0.45, t * (5 if k % 2 else -5), 30 + k, n=5), -sz * 0.25, -sz * 0.25), STONE[3], 1 - max(0, t - 0.8) / 0.2)


def sand_proj(L, t, rnd):
    """Arenal: una nube de arena lanzada, sin contorno. Delante, el frente denso del puñado; detrás,
    la nube se abre en abanico y se deshace en volutas de polvo que se ensanchan y aclaran, con
    miles de granos dentro que avanzan, giran y se quedan atrás."""
    L.under.clean_blur = L.over.clean_blur = True
    # Volutas de polvo: nacen en el frente y se van quedando atrás, más grandes y más tenues.
    for k in range(9):
        u = ((k / 9) + t) % 1
        x = 0.5 - 1.15 * u
        spread = 0.06 + 0.3 * u
        y = spread * math.sin(k * 2.4 + TAU * t * 0.5) * 0.8
        r = 0.14 + 0.2 * u
        L.under.circle(x, y, r, SAND[1 if k % 2 else 2], 0.85 * (1 - u) ** 0.7, blur=0.07)
    # Cuerpo de la nube: un abanico que se abre hacia atrás.
    L.under.poly([(0.68, 0.0), (0.3, -0.2), (-0.3, -0.36), (-0.68, -0.38), (-0.68, 0.38), (-0.3, 0.36), (0.3, 0.2)],
                 SAND[2], 0.55, blur=0.12)
    L.under.ellipse(0.38, 0.0, 0.3, 0.2, SAND[2], 0.9, blur=0.06)
    L.under.ellipse(0.42, -0.03, 0.2, 0.12, SAND[3], 0.7, blur=0.05)
    # Granos: cada uno avanza con la nube y se queda atrás, abriéndose en abanico (los de detrás
    # más dispersos y pequeños); el frente es denso.
    r = random.Random(7)
    for _ in range(140):
        u0 = r.random()
        lane = r.uniform(-1, 1)
        u = (u0 + t) % 1
        u = u ** 1.3
        x = 0.68 - 1.45 * u + r.uniform(-0.05, 0.05)
        y = lane * (0.1 + 0.4 * u) + 0.04 * math.sin(TAU * (t + u0))
        size = r.uniform(0.018, 0.034) * (1.15 - 0.5 * u)
        shade = 0 if y > 0.18 * (0.3 + u) else r.randrange(1, 4)
        L.over.circle(x, y, size, SAND[shade], 1 - 0.75 * u)
    # Frente: núcleo apretado de granos que se arremolina.
    for _ in range(40):
        a0 = r.uniform(0, TAU)
        d = 0.2 * math.sqrt(r.random())
        a = a0 + TAU * t * 1.2
        L.over.circle(0.5 + d * math.cos(a), d * math.sin(a) * 0.7, r.uniform(0.02, 0.034), SAND[r.randrange(0, 3)])


def sand_hit(L, t, rnd):
    """Arenal: la arena revienta en una rociada dorada. Granos que salen en abanico y caen con
    gravedad, y una nube de polvo que se abre y se queda flotando."""
    L.under.clean_blur = L.over.clean_blur = True
    e = ease_out(t)
    fade = 1 - max(0, t - 0.6) / 0.4
    for k, (x, y) in enumerate([(-0.3, 0.05), (0.25, -0.05), (0.0, 0.15), (0.05, -0.2), (-0.1, -0.1)]):
        L.under.circle(x * (1 + 0.8 * e), y * (1 + 0.8 * e), 0.16 + 0.22 * e, SAND[1 + k % 2], 0.7 * (1 - t), blur=0.06)
    r = random.Random(5)
    for k in range(40):
        ang = -math.pi / 2 + r.uniform(-1.9, 1.9)
        v = r.uniform(0.4, 0.85)
        x = math.cos(ang) * v * e
        y = math.sin(ang) * v * e + 0.6 * t * t
        L.over.circle(x, y, r.uniform(0.022, 0.05) * (1 - 0.3 * t), SAND[r.randrange(0, 3)], fade)


def roots_proj(L, t, rnd):
    """Enraizar (la básica de tierra): una raíz gruesa y nudosa que avanza serpenteando, con la punta
    afilada delante, raicillas que salen hacia atrás, dos hojas que se mecen y terrones que se le
    caen por detrás."""
    n = 16
    x0, x1 = -0.8, 0.78
    wave = lambda u: 0.1 * math.sin(TAU * (t - u * 0.9)) * (1 - 0.6 * u)

    def at(u):
        return (x0 + (x1 - x0) * u, wave(u))
    pts = [at(i / n) for i in range(n + 1)]
    mid = 10
    # Terrones que se le caen por detrás (debajo de la raíz).
    for k in range(4):
        u = (t + k / 4) % 1
        L.under.circle(-0.78 - 0.25 * u, 0.05 + 0.35 * u * u + 0.08 * math.sin(k * 2.1), 0.07 * (1 - 0.5 * u), DIRT[1 + k % 2], 1 - u)
    # Raicillas: finas, salen del cuerpo hacia atrás y afuera (con contorno fino propio).
    for i, side, length in ((3, -1, 0.34), (5, 1, 0.38), (8, -1, 0.3), (10, 1, 0.26)):
        x, y = pts[i]
        sway = 0.12 * math.sin(TAU * t + i)
        rp = [(x, y), (x - 0.12, y + side * (0.13 + sway * 0.3)), (x - length, y + side * (0.2 + sway))]
        L.under.line(rp, DIRT[0], 0.085)
        L.under.taper(rp, DIRT[1], 0.055, 0.02)
    # Cuerpo: grueso en el medio, afilado en la punta y algo más fino en la cola.
    L.body.taper(pts[:mid + 1], DIRT[1], 0.14, 0.27)
    L.body.taper(pts[mid:], DIRT[1], 0.27, 0.02)
    # Brillo de la corteza por arriba y vetas oscuras cruzadas.
    L.over.taper([(x, y - 0.06) for x, y in pts[2:mid + 1]], DIRT[2], 0.04, 0.08)
    L.over.taper([(x, y - 0.06) for x, y in pts[mid:-2]], DIRT[2], 0.08, 0.02)
    for i in (4, 7, 11):
        x, y = pts[i]
        h = 0.07 + 0.03 * (i == 7)
        L.over.line([(x - 0.02, y - h), (x + 0.03, y + h)], DIRT[0], 0.022)
    # Un nudo en el lomo.
    kx, ky = pts[6]
    L.over.circle(kx, ky + 0.01, 0.055, DIRT[0])
    L.over.circle(kx - 0.01, ky - 0.005, 0.03, DIRT[2])
    # Dos hojas en tallitos que se mecen.
    for i, side in ((4, -1), (9, -1)):
        x, y = pts[i]
        a = -math.pi / 2 - 0.6 + 0.35 * math.sin(TAU * t + i)
        sx, sy = x + 0.14 * math.cos(a), y - 0.06 + 0.14 * math.sin(a)
        L.over.line([(x, y - 0.06), (sx, sy)], LEAF[0], 0.025)
        lx, ly = sx + 0.1 * math.cos(a), sy + 0.1 * math.sin(a)
        leaf = ellipse_pts(lx, ly, 0.13, 0.065, a, n=14)
        L.over.poly(ellipse_pts(lx, ly, 0.15, 0.085, a, n=14), LEAF[0])
        L.over.poly(leaf, LEAF[1])
        L.over.line([(sx, sy), (lx + 0.09 * math.cos(a), ly + 0.09 * math.sin(a))], LEAF[2], 0.018)


def roots_hit(L, t, rnd):
    """Enraizar (la básica de tierra): del suelo brotan raíces que se curvan hacia dentro y forman una jaula."""
    base = 0.7
    L.under.ellipse(0, base, 0.7 * ease_out(t / 0.3), 0.14, DIRT[1], 0.8)
    L.body.ellipse(0, base, 0.5 * ease_out(t / 0.3), 0.08, DIRT[0])
    roots = [(-0.6, (-0.75, -0.2), (-0.05, -0.75), 0.0), (0.6, (0.75, -0.2), (0.05, -0.75), 0.05),
             (-0.3, (-0.45, -0.4), (0.15, -0.55), 0.15), (0.3, (0.45, -0.4), (-0.15, -0.55), 0.2)]
    for k, (x0, ctrl, end, delay) in enumerate(roots):
        g = ease_out((t - delay) / 0.55)
        if g <= 0:
            continue
        end = (end[0] + 0.05 * math.sin(TAU * t * 1.5 + k), end[1])
        pts = bezier((x0, base), ctrl, end, n=16, upto=g)
        L.body.taper(pts, DIRT[1] if k < 2 else DIRT[2], 0.16, 0.05)
        if g > 0.9 and t > 0.6:
            x, y = pts[len(pts) // 2]
            leaf = 0.6 + 0.4 * clamp01((t - 0.6) / 0.4)
            L.body.poly(ellipse_pts(x + 0.1 * (1 if x0 > 0 else -1), y, 0.11 * leaf, 0.05 * leaf, 0.6 * (1 if x0 > 0 else -1), n=12), LEAF[2])
    for k in range(4):
        if t > 0.45:
            break
        a = -math.pi / 2 + (k - 1.5) * 0.6
        d = 0.2 + 1.0 * t
        L.body.circle(d * math.cos(a), base + d * math.sin(a) + 1.5 * t * t, 0.05, DIRT[2])


def petrify_proj(L, t, rnd):
    """Petrificación: anillo de polvo de piedra alrededor del pájaro (centro libre) con esquirlas de granito en órbita."""
    r = 0.8
    ring = ellipse_pts(0, 0, r, r, n=48) + [(r, 0)]
    L.under.line(ring, (190, 170, 230), 0.26, 0.35 + 0.1 * math.sin(TAU * t), blur=0.07)
    L.under.line(ring, GRANITE[1], 0.08, 0.5)
    for k in range(6):
        a = TAU * (k / 6 + t / 6)
        x, y = r * math.cos(a), r * math.sin(a)
        L.body.poly(rock_pts(x, y, 0.13, a, seed=k, n=7), GRANITE[1])
        L.over.poly(rock_pts(x - 0.025, y - 0.03, 0.065, a, seed=k + 10, n=6), GRANITE[2])
        # Guijarros entre esquirla y esquirla.
        b = a + TAU / 12
        L.body.circle(r * math.cos(b), r * math.sin(b), 0.035, GRANITE[2])
    for k in range(2):
        a = -TAU * (t / 2 + k / 2)
        L.over.poly(star(0.93 * math.cos(a), 0.93 * math.sin(a), 0.07, 0.02, 4), GRANITE[3])


def petrify_hit(L, t, rnd):
    """Petrificación: dos losas de piedra se cierran sobre el punto y quedan agrietadas."""
    close = ease_out(t / 0.45)
    gap = 0.85 * (1 - close)
    L.under.ellipse(0, 0.62, 0.7, 0.13, GRANITE[0], 0.5)
    for side in (-1, 1):
        x = side * gap
        slab = [(x, -0.55), (x + side * 0.35, -0.42), (x + side * 0.5, 0.05), (x + side * 0.4, 0.6), (x, 0.62)]
        if side < 0:
            slab = [(x + 0.02, p[1]) if i in (0, 4) else p for i, p in enumerate(slab)]
        L.body.poly(slab, GRANITE[1])
        L.over.poly([(x + side * 0.08, -0.42), (x + side * 0.3, -0.33), (x + side * 0.38, 0.0), (x + side * 0.08, 0.05)], GRANITE[2])
    if t > 0.5:
        u = clamp01((t - 0.5) / 0.3)
        crack = [(0.0, -0.5), (0.1, -0.25), (-0.06, 0.0), (0.12, 0.3), (0.0, 0.55)]
        L.over.line(crack[:1 + int(u * 4)], GRANITE[0], 0.05)
        L.over.poly(star(0.3, -0.35, 0.14 * bump((t - 0.5) / 0.5), 0.035, 4), GRANITE[3])
    if 0.35 < t < 0.95:
        u = (t - 0.35) / 0.6
        for side in (-1, 1):
            L.under.circle(side * (0.4 + 0.4 * u), 0.55 - 0.15 * u, 0.12 + 0.12 * u, GRANITE[3], 0.8 * (1 - u))


# =============================================================================================
# ESPECIALES (columna 5)
# =============================================================================================

HELL = [(80, 10, 40), (165, 25, 55), (235, 80, 50), (255, 195, 110)]
CHAIN = [(90, 40, 170), (165, 105, 245), (225, 195, 255), (255, 255, 255)]


def purgatory_proj(L, t, rnd):
    """Purgatorio: hoguera errante de llamas carmesí sobre un núcleo oscuro, con ascuas que suben."""
    L.under.glow(0, 0.05, 0.85, HELL[1], 0.55)
    L.under.ellipse(0, 0.42, 0.5, 0.12, (120, 40, 140), 0.5)
    for k, (x, h) in enumerate([(-0.32, 0.55), (0.32, 0.6), (-0.12, 0.85), (0.14, 0.8), (0.0, 1.0)]):
        hh = h * (0.85 + 0.15 * math.sin(TAU * (t + k * 0.23)))
        L.body.poly(flame_pts(x, 0.35, 0.22, hh, t + k * 0.3, lean=0.1 * math.sin(TAU * t)), HELL[1])
    for k, (x, h) in enumerate([(-0.16, 0.55), (0.16, 0.6), (0.0, 0.75)]):
        hh = h * (0.85 + 0.15 * math.sin(TAU * (t + k * 0.31 + 0.5)))
        L.over.poly(flame_pts(x, 0.33, 0.14, hh, t + k * 0.4), HELL[2])
    L.body.ellipse(0, 0.38, 0.38, 0.16, HELL[0])
    L.over.poly(flame_pts(0, 0.32, 0.08, 0.42, t), HELL[3])
    for k in range(3):
        u = (t + k / 3) % 1
        L.over.circle(-0.4 + 0.4 * k + 0.08 * math.sin(TAU * u), 0.1 - 0.95 * u, 0.04, HELL[3], 1 - u)


def purgatory_hit(L, t, rnd):
    """Purgatorio: un corro de llamas carmesí brota alrededor del punto y se apaga en humo morado."""
    L.under.glow(0, 0, 0.7, HELL[2], 0.7 * (1 - t))
    life = bump(t)
    r = 0.25 + 0.35 * ease_out(t)
    for k in range(6):
        a = TAU * k / 6 + 0.3
        f = flame_pts(0, -r + 0.05, 0.14, 0.45 * life + 0.05, t * 2 + k * 0.3)
        L.body.poly(rot_pts(f, a + math.pi / 2), HELL[1])
        L.over.poly(rot_pts(flame_pts(0, -r + 0.03, 0.07, 0.28 * life + 0.03, t * 2 + k * 0.3), a + math.pi / 2), HELL[3])
    L.body.circle(0, 0, 0.18 * (1 - t) + 0.04, HELL[0])
    if t > 0.45:
        u = (t - 0.45) / 0.55
        for k, (x, y) in enumerate([(-0.3, -0.1), (0.25, -0.2), (0.0, 0.15)]):
            L.under.circle(x, y - 0.4 * u, 0.12 + 0.12 * u, (120, 80, 140), 0.8 * (1 - u))


def frost_touch_proj(L, t, rnd):
    """Toque helado: virote de hielo con punta facetada, plumas de escarcha y estela de cristales."""
    L.under.line([(-0.85, 0), (0.85, 0)], ICE[1], 0.32, 0.45, blur=0.1)
    L.body.line([(-0.8, 0), (0.35, 0)], ICE[1], 0.1)
    for side in (-1, 1):
        L.body.poly([(-0.85, 0), (-0.55, side * 0.05), (-0.75, side * 0.28)], ICE[2])
        L.body.poly([(-0.55, 0), (-0.3, side * 0.05), (-0.48, side * 0.22)], ICE[2])
    head = [(0.25, 0), (0.48, -0.2), (0.92, 0), (0.48, 0.2)]
    L.body.poly(head, ICE[1])
    L.over.poly([(0.3, 0), (0.48, -0.17), (0.88, 0)], ICE[3])
    L.over.line([(-0.6, -0.02), (0.3, -0.02)], ICE[3], 0.03)
    L.over.poly(star(0.3 + 0.5 * t, -0.08, 0.13, 0.03, 4), ICE[3])
    for k in range(3):
        u = (t + k / 3) % 1
        L.over.poly(star(-0.85 - 0.15 * u, (0.3 if k % 2 else -0.3) * (0.5 + u), 0.07 * (1 - u) + 0.02, 0.02, 4, u), ICE[3], 1 - u)


def frost_touch_hit(L, t, rnd):
    """Toque helado: se forma un bloque de hielo hexagonal alrededor del punto, con escarcha y destellos."""
    g = ease_out(t / 0.4)
    L.under.glow(0, 0, 0.8, ICE[1], 0.5)
    r = 0.62 * g
    if r > 0.05:
        hexa = [(r * math.cos(math.pi / 6 + i * math.pi / 3), r * 1.05 * math.sin(math.pi / 6 + i * math.pi / 3)) for i in range(6)]
        L.body.poly(hexa, ICE[1], 0.85)
        L.over.poly([hexa[3], hexa[4], hexa[5], (0, 0)], ICE[2], 0.7)
        L.over.line([(-r * 0.5, -r * 0.6), (-r * 0.2, -r * 0.75)], ICE[3], 0.05)
    for k in range(6):
        a = TAU * k / 6
        ln = (0.15 + 0.3 * g) * (1 if k % 2 else 0.7)
        base = r * 0.95
        tip = (math.cos(a) * (base + ln), math.sin(a) * (base + ln))
        side = 0.07
        L.body.poly([(math.cos(a - side) * base, math.sin(a - side) * base), tip, (math.cos(a + side) * base, math.sin(a + side) * base)], ICE[2])
    if t > 0.5:
        u = (t - 0.5) / 0.5
        L.over.line([(0.05, -0.4), (-0.05, -0.1), (0.1, 0.15)][:2 + int(u * 1.5)], ICE[0], 0.04)
        for k, (x, y) in enumerate([(-0.35, -0.4), (0.4, -0.25), (0.2, 0.45)]):
            L.over.poly(star(x, y, 0.13 * bump(u + k * 0.2), 0.03, 4), ICE[3])


def meteor_proj(L, t, rnd):
    """Lluvia de meteoros: roca con cráteres que entra con una larga cola de fuego y polvo."""
    flick = 0.06 * math.sin(TAU * t)
    tail = [(-1.0, 0.0), (0.3, -0.3 - flick), (0.3, 0.3 + flick)]
    L.under.poly(tail, FIRE[0], 0.55, blur=0.05)
    L.under.poly([(-0.75, 0.0), (0.3, -0.2), (0.3, 0.2)], FIRE[1], 0.8)
    L.under.poly([(-0.35, 0.0), (0.3, -0.11), (0.3, 0.11)], FIRE[3], 0.9)
    for k in range(3):
        u = (t + k / 3) % 1
        L.over.circle(-0.3 - 0.6 * u, (0.25 if k % 2 else -0.22) * (1 - u * 0.5), 0.045 * (1 - u) + 0.015, FIRE[2], 1 - u)
    rot = TAU * t / 3
    L.body.poly(rock_pts(0.38, 0, 0.34, rot, 41, n=9), MAGMA[2])
    L.over.poly(move(rock_pts(0.38, 0, 0.2, rot, 41, n=9), -0.05, -0.07), DIRT[2])
    for k in range(3):
        a = rot + TAU * k / 3 + 0.4
        L.over.circle(0.38 + 0.17 * math.cos(a), 0.17 * math.sin(a), 0.055, MAGMA[1])
    L.over.ellipse(0.5, -0.03, 0.08, 0.18, FIRE[2], 0.7)


def meteor_hit(L, t, rnd):
    """Lluvia de meteoros: fogonazo, cráter en el suelo, onda expansiva y rocas que salen despedidas."""
    base = 0.3
    flash = clamp01(1 - t / 0.35)
    L.under.glow(0, base - 0.1, 0.8, FIRE[2], 0.8 * flash)
    ring = ease_out(t)
    L.over.line(ellipse_pts(0, base, 0.25 + 0.65 * ring, 0.08 + 0.18 * ring, n=32) + [(0.25 + 0.65 * ring, base)], DIRT[3], 0.05, 1 - ring)
    cr = 0.2 + 0.25 * ease_out(t / 0.3)
    L.body.ellipse(0, base, cr * 1.3, cr * 0.42, DIRT[1])
    L.over.ellipse(0, base + 0.02, cr * 0.95, cr * 0.26, MAGMA[0])
    L.over.ellipse(0, base + 0.02, cr * 0.5 * flash, cr * 0.14 * flash, FIRE[2])
    for k, (x, y) in enumerate([(-0.3, 0.0), (0.3, -0.05), (0.0, -0.2)]):
        s = ease_out(t)
        L.under.circle(x * (1 + s), base + y - 0.35 * s, 0.12 + 0.18 * s, DIRT[3], 0.7 * (1 - t))
    for k in range(5):
        a = -math.pi / 2 + (k - 2) * 0.55
        v = 1.1 + 0.15 * (k % 2)
        x = math.cos(a) * v * t
        y = base - 0.1 + math.sin(a) * v * t + 1.6 * t * t
        L.body.poly(rock_pts(x, y, 0.07, t * 6 + k, 50 + k, n=5), MAGMA[2] if k % 2 else DIRT[1], 1 - max(0, t - 0.8) / 0.2)


def chain_proj(L, t, rnd):
    """Relámpago en cadena: orbe de plasma violeta con tres nodos en órbita unidos por chispas."""
    L.under.glow(0, 0, 0.8, CHAIN[1], 0.6)
    rot = TAU * t / 3
    nodes = [(0.62 * math.cos(rot + TAU * k / 3), 0.62 * math.sin(rot + TAU * k / 3)) for k in range(3)]
    for k, (x, y) in enumerate(nodes):
        pts = bolt(0, 0, x, y, 4, 0.1, rnd)
        L.under.line(pts, CHAIN[1], 0.14, 0.6, blur=0.04)
        L.over.line(pts, CHAIN[2], 0.05)
    for x, y in nodes:
        L.body.circle(x, y, 0.1, CHAIN[1])
        L.over.circle(x - 0.02, y - 0.02, 0.05, CHAIN[3])
    L.body.circle(0, 0, 0.27 + 0.03 * math.sin(TAU * t), CHAIN[1])
    L.over.circle(0, 0, 0.18, CHAIN[2])
    L.over.circle(-0.04, -0.05, 0.08, CHAIN[3])


def chain_hit(L, t, rnd):
    """Relámpago en cadena: el nodo se enciende con un anillo violeta y chispas en cruz."""
    L.under.glow(0, 0, 0.7, CHAIN[1], 0.8 * (1 - t))
    ring = 0.2 + 0.6 * ease_out(t)
    L.body.line(ellipse_pts(0, 0, ring, ring, n=32) + [(ring, 0)], CHAIN[1], 0.08, 1 - t * 0.7)
    L.over.circle(0, 0, 0.22 * (1 - t) + 0.05, CHAIN[3], 1 - t * 0.5)
    for k in range(4):
        a = TAU * k / 4 + t * 1.5
        pts = bolt(0.1 * math.cos(a), 0.1 * math.sin(a), (ring + 0.15) * math.cos(a), (ring + 0.15) * math.sin(a), 3, 0.08, rnd)
        L.over.line(pts, CHAIN[2], 0.05, 1 - t * 0.6)
    L.over.poly(star(0, 0, 0.3 * (1 - t) + 0.08, 0.06, 4, math.pi / 4), CHAIN[3], 1 - t * 0.5)


# =============================================================================================
# OSCURIDAD (roba confianza) Y LUZ (roba velocidad de ataque)
# =============================================================================================

DARK = [(25, 12, 40), (70, 30, 105), (135, 75, 185), (205, 165, 240)]
LIGHT = [(205, 150, 35), (255, 210, 70), (255, 240, 170), (255, 255, 255)]
RAINBOW = [(255, 120, 120), (255, 200, 100), (250, 245, 120), (130, 230, 140), (120, 190, 255), (190, 140, 255)]


def wisp_path(x0, y0, length, ang, ph, amp=0.06, n=12):
    """Hilo de humo ondulado que sale de (x0, y0) hacia [ang]."""
    c, s = math.cos(ang), math.sin(ang)
    pts = []
    for i in range(n + 1):
        u = i / n
        o = amp * math.sin(TAU * (ph + u * 1.3)) * u
        pts.append((x0 + c * length * u - s * o, y0 + s * length * u + c * o))
    return pts


def darkness_proj(L, t, rnd):
    """Básica (Sombra): orbe de sombra con jirones de humo detrás."""
    L.under.glow(0.15, 0, 0.6, DARK[2], 0.5)
    for k, y in enumerate((-0.18, 0.0, 0.18)):
        L.under.taper(wisp_path(0.0, y, 0.95, math.pi, t + k * 0.33, 0.1), DARK[1], 0.16, 0.03, 0.85)
    L.body.circle(0.2, 0, 0.32, DARK[0])
    arc = [(0.2 + 0.22 * math.cos(a), 0.22 * math.sin(a)) for a in [TAU * (t + i / 20 * 0.6) for i in range(11)]]
    L.over.line(arc, DARK[2], 0.05)
    L.over.circle(0.27, -0.07, 0.07, DARK[3])


def darkness_hit(L, t, rnd):
    """Básica (Sombra): las motas de sombra se cierran hacia el centro y estallan en humo."""
    if t < 0.5:
        u = t / 0.5
        for k in range(8):
            a = TAU * k / 8 + u
            d = 0.85 * (1 - u) + 0.1
            L.body.circle(d * math.cos(a), d * math.sin(a), 0.06 + 0.04 * u, DARK[1])
        L.under.glow(0, 0, 0.4, DARK[2], 0.6 * u)
        L.body.circle(0, 0, 0.12 + 0.15 * u, DARK[0])
    else:
        u = (t - 0.5) / 0.5
        for k in range(6):
            a = TAU * k / 6 + 0.4
            d = 0.2 + 0.5 * ease_out(u)
            L.body.circle(d * math.cos(a), d * math.sin(a) - 0.2 * u, 0.15 + 0.08 * u, DARK[1 + k % 2], 1 - u * 0.8)
        L.over.circle(0, 0, 0.25 * (1 - u), DARK[3], 1 - u)


def darkness_status(L, t, rnd):
    """Capa de oscuridad (ha perdido confianza): jirones de sombra que suben enroscándose."""
    for k, x in enumerate((-0.45, 0.0, 0.45)):
        u = (t + k / 3) % 1
        y = 0.45 - 0.75 * u
        L.body.taper(wisp_path(x, y, 0.5, -math.pi / 2, t * 2 + k, 0.12, n=10), DARK[1], 0.18, 0.03, bump(u))
        L.over.circle(x + 0.05 * math.sin(TAU * u), y - 0.1, 0.03, DARK[3], bump(u))


def light_proj(L, t, rnd):
    """Básica (Resplandor): orbe radiante con rayos que giran."""
    L.under.glow(0.1, 0, 0.75, LIGHT[1], 0.6)
    for k in range(8):
        a = TAU * k / 8 + TAU * t / 8
        r1 = 0.32 + 0.12 * (k % 2)
        L.over.line([(0.1 + 0.22 * math.cos(a), 0.22 * math.sin(a)), (0.1 + (r1 + 0.18) * math.cos(a), (r1 + 0.18) * math.sin(a))], LIGHT[2], 0.04)
    L.body.circle(0.1, 0, 0.26, LIGHT[1])
    L.over.circle(0.1, 0, 0.17, LIGHT[2])
    L.over.circle(0.07, -0.04, 0.08, LIGHT[3])
    for k in range(3):
        u = (t + k / 3) % 1
        L.over.poly(star(-0.4 - 0.5 * u, (0.25 if k % 2 else -0.25) * (1 - u), 0.08 * (1 - u) + 0.02, 0.02, 4), LIGHT[2], 1 - u)


def light_hit(L, t, rnd):
    """Básica (Resplandor): fogonazo de rayos que se abre en un anillo dorado."""
    L.under.glow(0, 0, 0.8, LIGHT[1], 0.8 * (1 - t))
    for k in range(10):
        a = TAU * k / 10 + 0.2
        r0, r1 = 0.15 + 0.3 * t, 0.35 + 0.55 * ease_out(t)
        L.over.line([(r0 * math.cos(a), r0 * math.sin(a)), (r1 * math.cos(a), r1 * math.sin(a))], LIGHT[2], 0.05 * (1 - t) + 0.015, 1 - t * 0.7)
    ring = 0.2 + 0.6 * ease_out(t)
    L.body.line(ellipse_pts(0, 0, ring, ring, n=32) + [(ring, 0)], LIGHT[1], 0.06, 1 - t)
    L.over.circle(0, 0, 0.25 * (1 - t) + 0.04, LIGHT[3], 1 - t * 0.5)


def light_status(L, t, rnd):
    """Capa de luz (deslumbrado: ataca más despacio): aureola sobre la cabeza y estrellitas que giran."""
    L.body.line(ellipse_pts(0, -0.62, 0.3, 0.08, n=28) + [(0.3, -0.62)], LIGHT[1], 0.06)
    L.over.line(ellipse_pts(0, -0.63, 0.3, 0.08, n=28)[14:], LIGHT[3], 0.025)
    for k in range(3):
        a = TAU * (t + k / 3)
        x, y = 0.42 * math.cos(a), -0.45 + 0.12 * math.sin(a)
        L.over.poly(star(x, y, 0.09, 0.025, 4, a), LIGHT[2])


def dark_orb_proj(L, t, rnd):
    """Orbe oscuro: esfera negra con un remolino violeta dentro y dos motas en órbita."""
    L.under.glow(0, 0, 0.75, DARK[2], 0.55)
    L.body.circle(0, 0, 0.42, DARK[0])
    for k in range(2):
        sw = [((0.05 + 0.3 * u) * math.cos(TAU * (t + u * 0.8) + k * math.pi), (0.05 + 0.3 * u) * math.sin(TAU * (t + u * 0.8) + k * math.pi)) for u in [i / 14 for i in range(15)]]
        L.over.line(sw, DARK[2], 0.05)
    L.over.circle(0, 0, 0.08, DARK[3])
    for k in range(2):
        a = TAU * (t / 2 + k / 2)
        L.body.circle(0.62 * math.cos(a), 0.3 * math.sin(a), 0.08, DARK[1])


def dark_orb_hit(L, t, rnd):
    """Orbe oscuro: salpicadura de tinta oscura con gotas que caen."""
    r = 0.2 + 0.45 * ease_out(t / 0.5)
    L.under.glow(0, 0, 0.6, DARK[2], 0.6 * (1 - t))
    blob = [((r + 0.1 * math.sin(i * 2.7)) * math.cos(TAU * i / 12), (r + 0.1 * math.sin(i * 2.7)) * math.sin(TAU * i / 12)) for i in range(12)]
    L.body.poly(blob, DARK[0], 1 - max(0, t - 0.6) / 0.4)
    L.over.circle(-0.08, -0.08, r * 0.35, DARK[1], 1 - t)
    for k in range(6):
        a = TAU * k / 6 + 0.3
        d = r + 0.1 + 0.3 * t
        L.body.circle(d * math.cos(a), d * math.sin(a) + 0.4 * t * t, 0.06 * (1 - t) + 0.02, DARK[1])


def bat(L, cx, cy, s, span, alpha=1.0):
    """Murciélago visto desde arriba, volando hacia la derecha: alas festoneadas a los lados
    (arriba y abajo en la hoja) que se abren y cierran con [span] (0..1)."""
    for side in (-1, 1):
        w = side * (0.35 + 0.5 * span)
        wing = [(0.12, 0), (0.0, w * 0.55), (-0.1, w), (-0.22, w * 0.72), (-0.3, w * 0.8), (-0.36, w * 0.5), (-0.46, w * 0.5), (-0.3, 0)]
        L.body.poly([(cx + x * s, cy + y * s) for x, y in wing], DARK[0], alpha)
        L.over.line([(cx + 0.1 * s, cy), (cx - 0.1 * s, cy + w * s)], DARK[1], 0.03 * s, alpha)
    L.body.ellipse(cx - 0.05 * s, cy, 0.25 * s, 0.13 * s, DARK[0], alpha)
    L.body.circle(cx + 0.24 * s, cy, 0.12 * s, DARK[0], alpha)
    for side in (-1, 1):
        L.body.poly([(cx + 0.28 * s, cy + side * 0.05 * s), (cx + 0.44 * s, cy + side * 0.13 * s), (cx + 0.3 * s, cy + side * 0.12 * s)], DARK[0], alpha)
        L.over.circle(cx + 0.3 * s, cy + side * 0.05 * s, 0.03 * s, (255, 90, 200), alpha)


NIGHT_EYES = [(150, 20, 110), (255, 70, 190), (255, 190, 240)]


def shadow_bat(L, cx, cy, s, span, t, alpha=1.0, ghost=False):
    """Murciélago espectral visto desde arriba, volando hacia la derecha: alas rasgadas con tres
    dedos que se abren y cierran con [span] (0..1) y se deshacen en humo por las puntas, orejas,
    colmillos y ojos que brillan. [ghost]: solo la silueta difusa (para los ecos de detrás)."""
    def P(x, y):
        return (cx + x * s, cy + y * s)

    tips = []
    for side in (-1, 1):
        w = side * (0.3 + 0.62 * span)
        sweep = 0.12 * (1 - span)
        # Brazo hasta la muñeca y tres dedos; entre ellos, la membrana festoneada y rasgada.
        wrist = (0.02 - sweep, w * 0.55)
        fingers = [(-0.12 - sweep, w * 1.0), (-0.32 - sweep, w * 0.86), (-0.48 - sweep * 0.5, w * 0.52)]
        pts = [(0.14, side * 0.04), wrist, fingers[0]]
        for a, b in zip(fingers, fingers[1:] + [(-0.36, side * 0.08)]):
            mx, my = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2
            # Festón hacia dentro, con un desgarrón.
            pts += [(mx + (wrist[0] - mx) * 0.3, my + (wrist[1] - my) * 0.3),
                    (mx + (wrist[0] - mx) * 0.12 + 0.03, my + (wrist[1] - my) * 0.12), b]
        poly = [P(x, y) for x, y in pts]
        if ghost:
            L.under.poly(poly, DARK[2], alpha, blur=0.015)
            continue
        L.body.poly(poly, DARK[0], alpha)
        # Membrana translúcida: más clara entre los dedos.
        inner = [P(*wrist)] + [P(f[0] * 0.85 + wrist[0] * 0.15, f[1] * 0.85 + wrist[1] * 0.15) for f in fingers] + [P(-0.2, side * 0.12)]
        L.over.poly(inner, DARK[1], 0.45 * alpha)
        # Huesos y brillo violeta en el borde de ataque.
        for f in fingers:
            L.over.line([P(*wrist), P(*f)], DARK[1], 0.028 * s, alpha)
        L.over.line([P(0.14, side * 0.04), P(*wrist), P(*fingers[0])], DARK[2], 0.022 * s, 0.85 * alpha)
        tips += [P(*f) for f in fingers]
    if ghost:
        L.under.ellipse(cx, cy, 0.3 * s, 0.15 * s, DARK[2], alpha, blur=0.015)
        L.under.circle(cx + 0.24 * s, cy, 0.12 * s, DARK[2], alpha, blur=0.015)
        return
    # Las puntas se deshacen en humo.
    for k, (x, y) in enumerate(tips):
        u = (t * 2 + k / len(tips)) % 1
        L.under.circle(x - 0.12 * s * u, y + 0.04 * s * math.sin(TAU * u), 0.06 * s * (1 - u) + 0.02 * s, DARK[2], 0.55 * (1 - u))
    # Cuerpo, cabeza y orejas.
    L.body.ellipse(cx - 0.06 * s, cy, 0.26 * s, 0.14 * s, DARK[0], alpha)
    L.body.circle(cx + 0.22 * s, cy, 0.13 * s, DARK[0], alpha)
    for side in (-1, 1):
        L.body.poly([P(0.17, side * 0.08), P(0.08, side * 0.27), P(0.27, side * 0.11)], DARK[0], alpha)
        L.over.poly([P(0.17, side * 0.1), P(0.12, side * 0.21), P(0.23, side * 0.12)], DARK[1], 0.8 * alpha)
    # Pelo del lomo con brillo.
    L.over.ellipse(cx - 0.08 * s, cy - 0.04 * s, 0.14 * s, 0.04 * s, DARK[1], 0.7 * alpha)
    # Ojos que brillan (con resplandor) y colmillos.
    for side in (-1, 1):
        ex, ey = P(0.29, side * 0.055)
        L.under.circle(ex, ey, 0.09 * s, NIGHT_EYES[1], 0.6 * alpha, blur=0.04)
        L.over.ellipse(ex, ey, 0.04 * s, 0.028 * s, NIGHT_EYES[1], alpha)
        L.over.circle(ex + 0.012 * s, ey - 0.008 * s, 0.012 * s, NIGHT_EYES[2], alpha)
        L.over.poly([P(0.33, side * 0.025), P(0.4, side * 0.035), P(0.34, side * 0.045)], (245, 238, 230), alpha)


def nightmare_proj(L, t, rnd):
    """Pesadilla: un murciélago espectral grande que bate las alas, con ecos fantasma de sí mismo
    detrás, humo violeta que se arremolina en la estela y motas de pesadilla."""
    span = 0.5 + 0.5 * math.cos(TAU * t)
    # Aura oscura que late.
    L.under.ellipse(0.0, 0, 0.8, 0.62, DARK[1], 0.35 + 0.1 * math.sin(TAU * t), blur=0.14)
    # Estela de humo: volutas que se alejan y se abren.
    for k in range(4):
        u = (t + k / 4) % 1
        y = 0.22 * math.sin(TAU * (u * 0.8 + k / 4)) * (0.4 + u)
        L.under.circle(-0.35 - 0.6 * u, y, 0.13 * (1 - u) + 0.05, DARK[2] if k % 2 else DARK[1], 0.6 * (1 - u), blur=0.02)
    # Ecos fantasma: el mismo murciélago, más atrás y desvaneciéndose (con el aleteo retrasado).
    for k, (dx, a) in enumerate([(-0.38, 0.5), (-0.7, 0.28)]):
        lag = 0.5 + 0.5 * math.cos(TAU * (t - 0.12 * (k + 1)))
        shadow_bat(L, 0.15 + dx, 0, 0.95 * (1 - 0.12 * (k + 1)), lag, t, a, ghost=True)
    shadow_bat(L, 0.15, 0, 0.98, span, t)
    # Motas de pesadilla que titilan alrededor.
    for k, (x, y) in enumerate([(0.62, -0.5), (0.7, 0.45), (-0.2, -0.62), (-0.05, 0.6)]):
        u = (t * 2 + k / 4) % 1
        L.over.poly(star(x, y, 0.06 * bump(u) + 0.005, 0.02 * bump(u), 4, math.pi / 4), DARK[3], bump(u))


def nightmare_hit(L, t, rnd):
    """Pesadilla: estalla una nube de sombra; en ella se abren unos ojos enormes que miran y se
    cierran, mientras salen murcielaguitos en todas direcciones."""
    # Nube de sombra que se expande (anillo de volutas).
    r = 0.25 + 0.55 * ease_out(t)
    fade = 1 - max(0, t - 0.6) / 0.4
    L.under.circle(0, 0, r, DARK[0], 0.7 * fade, blur=0.08)
    for k in range(12):
        a = TAU * k / 12 + 0.8 * t
        L.under.circle(r * math.cos(a), r * math.sin(a), 0.12 * (1 - 0.5 * t) + 0.04, DARK[1 + k % 2], 0.6 * fade, blur=0.02)
    # Los ojos: se abren, miran y se cierran.
    open_ = bump(clamp01((t - 0.05) / 0.8)) ** 0.6
    if open_ > 0.02:
        for side in (-1, 1):
            ex = side * 0.24
            L.under.circle(ex, -0.02, 0.2, NIGHT_EYES[1], 0.55 * open_, blur=0.06)
            L.body.ellipse(ex, -0.02, 0.17, 0.11 * open_ + 0.005, NIGHT_EYES[0], 1.0)
            L.over.ellipse(ex, -0.02, 0.13, 0.08 * open_, NIGHT_EYES[1], 1.0)
            # Pupila de gato.
            L.over.ellipse(ex, -0.02, 0.025, 0.075 * open_, DARK[0], 1.0)
            L.over.circle(ex + 0.05, -0.05 * open_ - 0.02, 0.02 * open_, NIGHT_EYES[2], 1.0)
            # Ceja en ángulo, de enfado.
            L.over.line([(ex - side * 0.16, -0.2), (ex + side * 0.12, -0.14)], DARK[0], 0.05, open_)
    # Murcielaguitos que huyen.
    for k in range(5):
        a = TAU * k / 5 + 0.3
        d = 0.2 + 0.7 * ease_out(t)
        span = 0.5 + 0.5 * math.cos(TAU * (t * 3 + k * 0.25))
        shadow_bat(L, d * math.cos(a), d * math.sin(a) - 0.15 * t, 0.42, span, t, fade)


def drain_proj(L, t, rnd):
    """Drenar: halo de oscuridad (va alrededor del pájaro) con tentáculos que se mecen hacia dentro."""
    r = 0.82
    for k in range(24):
        a = TAU * k / 24 + TAU * t / 6
        L.under.circle(r * math.cos(a), r * math.sin(a), 0.1 + 0.03 * math.sin(TAU * t + k), DARK[1], 0.55)
    L.body.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], DARK[1], 0.07)
    L.over.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], DARK[2], 0.025)
    for k in range(6):
        a = TAU * k / 6 - TAU * t / 6
        L.body.taper(wisp_path(r * math.cos(a), r * math.sin(a), 0.22, a + math.pi, t * 2 + k * 0.3, 0.05, n=8), DARK[1], 0.08, 0.02)


def drain_hit(L, t, rnd):
    """Drenar: la confianza robada (motas claras) se va absorbida hacia el centro."""
    L.under.glow(0, 0, 0.5, DARK[2], 0.5 * bump(t))
    for k in range(8):
        a = TAU * k / 8 + t * 2
        d = 0.9 * (1 - ease_out(t)) + 0.05
        L.over.circle(d * math.cos(a), d * math.sin(a), 0.06, DARK[3], 1 - max(0, t - 0.8) / 0.2)
        L.under.line([(d * math.cos(a), d * math.sin(a)), ((d + 0.25) * math.cos(a - 0.3), (d + 0.25) * math.sin(a - 0.3))], DARK[2], 0.05, 0.6 * (1 - t))
    L.body.circle(0, 0, 0.1 + 0.15 * bump(t), DARK[0])


def bird_silhouette(L, cx, cy, s, flap, col, layer):
    """Pájaro esquemático de perfil mirando a la derecha (para la copia oscura); el ala sube y
    baja con [flap] (-1..1)."""
    layer.poly([(cx - 0.62 * s, cy - 0.02 * s), (cx - 0.25 * s, cy - 0.06 * s), (cx - 0.25 * s, cy + 0.14 * s), (cx - 0.6 * s, cy + 0.14 * s)], col)
    layer.ellipse(cx, cy + 0.05 * s, 0.38 * s, 0.24 * s, col)
    layer.circle(cx + 0.32 * s, cy - 0.15 * s, 0.17 * s, col)
    layer.poly([(cx + 0.45 * s, cy - 0.2 * s), (cx + 0.66 * s, cy - 0.12 * s), (cx + 0.45 * s, cy - 0.07 * s)], col)
    tip = (cx - 0.3 * s, cy - 0.55 * flap * s)
    layer.poly([(cx - 0.18 * s, cy - 0.02 * s), (cx + 0.18 * s, cy - 0.02 * s), tip], col)


def clone_proj(L, t, rnd):
    """Clonación oscura: silueta negra de pájaro con borde violeta y rastro de sombra."""
    flap = math.sin(TAU * t)
    for k in range(3):
        u = (t + k / 3) % 1
        L.under.circle(-0.5 - 0.4 * u, 0.1 * math.sin(TAU * (u + k / 3)), 0.12 * (1 - u) + 0.03, DARK[1], 0.6 * (1 - u))
    L.under.glow(0.05, 0, 0.6, DARK[2], 0.5)
    bird_silhouette(L, 0.05, 0.05 * math.sin(TAU * t), 1.0, flap, DARK[0], L.body)
    L.over.circle(0.4, -0.12 + 0.05 * math.sin(TAU * t), 0.04, (255, 90, 200))


def clone_hit(L, t, rnd):
    """Clonación oscura: la copia se rompe en plumas negras y humo."""
    L.under.circle(0, 0, 0.3 + 0.35 * ease_out(t), DARK[1], 0.6 * (1 - t))
    for k in range(6):
        a = TAU * k / 6 + 0.2
        d = 0.15 + 0.6 * ease_out(t)
        x, y = d * math.cos(a), d * math.sin(a) + 0.3 * t * t
        L.body.poly(ellipse_pts(x, y, 0.14, 0.05, a + t * 4, n=12), DARK[0], 1 - max(0, t - 0.75) / 0.25)
        L.over.line([(x - 0.1 * math.cos(a + t * 4), y - 0.1 * math.sin(a + t * 4)), (x + 0.1 * math.cos(a + t * 4), y + 0.1 * math.sin(a + t * 4))], DARK[2], 0.02, 1 - t)


def flash_proj(L, t, rnd):
    """Destello: estrella de cuatro puntas que gira, con destellos alrededor."""
    L.under.glow(0, 0, 0.8, LIGHT[1], 0.6)
    rot = t * math.pi / 2
    L.body.poly(star(0, 0, 0.62, 0.16, 4, rot), LIGHT[1])
    L.over.poly(star(0, 0, 0.42, 0.1, 4, rot), LIGHT[2])
    L.over.poly(star(0, 0, 0.3, 0.12, 4, rot + math.pi / 4), LIGHT[3], 0.8)
    for k in range(3):
        a = TAU * (t + k / 3)
        L.over.poly(star(0.7 * math.cos(a), 0.7 * math.sin(a), 0.08, 0.02, 4), LIGHT[3], bump((t * 2 + k / 3) % 1))


def flash_hit(L, t, rnd):
    """Destello: un fogonazo en estrella que crece y se apaga, deslumbrando."""
    L.under.glow(0, 0, 0.9, LIGHT[2], 0.9 * (1 - t))
    s = 0.3 + 0.6 * ease_out(t)
    L.body.poly(star(0, 0, s, s * 0.18, 4, t * 0.5), LIGHT[1], 1 - t * 0.8)
    L.over.poly(star(0, 0, s * 0.7, s * 0.12, 4, t * 0.5 + math.pi / 4), LIGHT[3], 1 - t)
    L.over.line(ellipse_pts(0, 0, s * 0.9, s * 0.9, n=32) + [(s * 0.9, 0)], LIGHT[2], 0.03, 1 - t)


# Bandas del arcoíris (de rojo a violeta), las mismas que la estela que dibuja el juego.
RAINBOW = [(255, 77, 77), (255, 159, 61), (255, 225, 77), (95, 224, 106), (77, 184, 255), (106, 107, 255), (179, 92, 255)]


def spear_proj(L, t, rnd):
    """Lanza de luz: la cabeza del rayo arcoíris (la estela la dibuja el juego detrás). Un núcleo de
    luz blanca con un cristal facetado, destello de lente en cruz, un halo de anillos del arcoíris
    que gira y laten, el abanico del arcoíris que se abre hacia atrás (donde empalma con la estela)
    y chispas de colores."""
    cx = 0.25
    pulse = 0.5 + 0.5 * math.sin(TAU * t)
    # Abanico del arcoíris hacia atrás, que se funde con la estela.
    for i, c in enumerate(RAINBOW):
        off = (i - 3) * 0.075
        L.under.poly([(cx, off * 0.4 - 0.02), (-1.0, off * 2.2 - 0.06), (-1.0, off * 2.2 + 0.06), (cx, off * 0.4 + 0.02)], c, 0.75)
    L.under.line([(-1.0, 0), (cx, 0)], (255, 255, 255), 0.06, 0.7)
    # Resplandor y halo de anillos del arcoíris.
    L.under.glow(cx, 0, 0.75, LIGHT[2], 0.6 + 0.2 * pulse)
    for i, c in enumerate(RAINBOW):
        r = 0.3 + 0.045 * i + 0.03 * pulse
        ring = ellipse_pts(cx, 0, r, r * 0.92, rot=TAU * t / 6, n=40)
        L.under.line(ring + [ring[0]], c, 0.035, 0.55)
    # Destello de lente en cruz.
    L.over.ellipse(cx, 0, 0.62 + 0.08 * pulse, 0.035, (255, 255, 255), 0.9)
    L.over.ellipse(cx, 0, 0.03, 0.38 + 0.06 * pulse, (255, 255, 255), 0.8)
    # Núcleo: cristal facetado (con contorno) y estrella blanca encima.
    L.over.poly([(cx + 0.26, 0), (cx, -0.15), (cx - 0.16, 0), (cx, 0.15)], LIGHT[2])
    L.over.poly([(cx + 0.24, 0), (cx, -0.13), (cx, 0)], (255, 255, 255))
    L.over.poly([(cx - 0.14, 0), (cx, 0.13), (cx, 0)], PRISM[3], 0.8)
    L.over.poly(star(cx, 0, 0.2 + 0.04 * pulse, 0.05, 4, TAU * t / 8), (255, 255, 255), 0.95)
    # Chispas de colores alrededor.
    for k in range(5):
        u = (t + k / 5) % 1
        a = TAU * k / 5 + TAU * t / 3
        d = 0.45 + 0.25 * u
        L.over.poly(star(cx + d * math.cos(a), d * math.sin(a) * 0.8, 0.06 * (1 - u) + 0.015, 0.015, 4), RAINBOW[(k * 2) % 7], 1 - u)


def spear_hit(L, t, rnd):
    """Lanza de luz: el rayo estalla en luz. Un fogonazo blanco, anillos del arcoíris que se
    abren, esquirlas de prisma de todos los colores que salen disparadas y destellos en cruz."""
    flash = clamp01(1 - t / 0.45)
    if flash > 0:
        L.under.glow(0, 0, 0.9, LIGHT[2], 0.8 * flash)
        r = 0.18 + 0.3 * ease_out(t / 0.45)
        L.under.circle(0, 0, r * 1.3, LIGHT[2], 0.7 * flash, blur=0.06)
        L.over.circle(0, 0, r * 0.7, (255, 255, 255), flash, blur=0.03)
    fade = 1 - max(0.0, t - 0.55) / 0.45
    # Anillos del arcoíris.
    for i, c in enumerate(RAINBOW):
        r = 0.15 + 0.7 * ease_out(t) + 0.035 * i
        ring = ellipse_pts(0, 0, r, r, n=44)
        L.under.line(ring + [ring[0]], c, 0.04, 0.8 * fade)
    # Esquirlas de prisma.
    for k in range(10):
        a = TAU * k / 10 + 0.2
        d = 0.15 + 0.75 * ease_out(t)
        x, y = d * math.cos(a), d * math.sin(a)
        L.under.circle(x, y, 0.07, RAINBOW[k % 7], 0.5 * fade, blur=0.02)
        L.over.poly(rot_pts([(x + 0.12, y), (x, y - 0.05), (x - 0.07, y), (x, y + 0.05)], a, x, y), RAINBOW[k % 7], fade)
        L.over.poly(rot_pts([(x + 0.1, y), (x, y - 0.025), (x, y)], a, x, y), (255, 255, 255), 0.8 * fade)
    # Destellos en cruz.
    for k in range(4):
        a = TAU * k / 4 + math.pi / 4
        d = 0.55 * ease_out(t)
        L.over.poly(star(d * math.cos(a), d * math.sin(a), 0.12 * bump(t), 0.025, 4), (255, 255, 255), bump(t))


def sacred_aura_proj(L, t, rnd):
    """Aura sagrada: halo dorado (alrededor del pájaro) con rombos que giran y rayos cortos."""
    r = 0.82
    L.under.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], LIGHT[1], 0.22, 0.4, blur=0.06)
    L.body.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], LIGHT[0], 0.06)
    L.over.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], LIGHT[2], 0.025)
    for k in range(8):
        a = TAU * k / 8 + TAU * t / 8
        x, y = r * math.cos(a), r * math.sin(a)
        L.body.poly(rot_pts([(x - 0.08, y), (x, y - 0.06), (x + 0.08, y), (x, y + 0.06)], a + math.pi / 2, x, y), LIGHT[1])
        ln = 0.1 + 0.06 * math.sin(TAU * t + k)
        L.over.line([((r + 0.08) * math.cos(a + 0.4), (r + 0.08) * math.sin(a + 0.4)), ((r + 0.08 + ln) * math.cos(a + 0.4), (r + 0.08 + ln) * math.sin(a + 0.4))], LIGHT[2], 0.03)


def sacred_aura_hit(L, t, rnd):
    """Aura sagrada: motas de luz robada que se juntan en el centro y suben."""
    L.under.glow(0, 0, 0.5, LIGHT[1], 0.6 * bump(t))
    for k in range(8):
        a = TAU * k / 8 - t * 2
        d = 0.9 * (1 - ease_out(t)) + 0.05
        L.over.poly(star(d * math.cos(a), d * math.sin(a) - 0.3 * t, 0.07, 0.02, 4), LIGHT[2], 1 - max(0, t - 0.8) / 0.2)
    L.body.poly(plus_pts(0, -0.4 * t, 0.12 * bump(t) + 0.02, 0.04 * bump(t) + 0.01), LIGHT[1])


def prism_proj(L, t, rnd):
    """Prisma: escudo de cristal hexagonal (alrededor del pájaro) con caras de colores que giran."""
    rot = TAU * t / 6
    r0, r1 = 0.72, 0.88
    for i in range(6):
        a0, a1 = rot + TAU * i / 6, rot + TAU * (i + 1) / 6
        face = [(r0 * math.cos(a0), r0 * math.sin(a0)), (r1 * math.cos(a0), r1 * math.sin(a0)),
                (r1 * math.cos(a1), r1 * math.sin(a1)), (r0 * math.cos(a1), r0 * math.sin(a1))]
        L.body.poly(face, RAINBOW[i], 0.8)
        L.over.line([face[1], face[2]], (255, 255, 255), 0.025, 0.9)
    L.under.circle(0, 0, 0.72, (220, 240, 255), 0.18)
    L.over.poly(star(r1 * math.cos(rot * 3), r1 * math.sin(rot * 3), 0.12, 0.03, 4), (255, 255, 255))


def prism_hit(L, t, rnd):
    """Prisma: devuelve el disparo con un estallido de esquirlas de colores."""
    L.under.glow(0, 0, 0.6, (220, 240, 255), 0.7 * (1 - t))
    for k in range(6):
        a = TAU * k / 6 + 0.3
        d = 0.1 + 0.7 * ease_out(t)
        cx, cy = d * math.cos(a), d * math.sin(a)
        sz = 0.14 * (1 - 0.5 * t)
        L.body.poly(rot_pts([(cx - sz, cy), (cx, cy - sz * 0.6), (cx + sz, cy)], a + t * 5, cx, cy), RAINBOW[k], 1 - max(0, t - 0.75) / 0.25)
    L.over.poly(star(0, 0, 0.3 * (1 - t) + 0.05, 0.06, 4, 0.4), (255, 255, 255), 1 - t * 0.5)


# =============================================================================================
# SANGRE (robo de vida). Partículas sencillas: gotas, salpicaduras y un halo de espinas.
# =============================================================================================

BLOOD = [(80, 0, 12), (150, 10, 25), (210, 35, 45), (255, 140, 140)]


def drop_pts(cx, cy, r, ang=0.0, n=20):
    """Gota con la punta hacia [ang] (radianes)."""
    pts = []
    for i in range(n):
        a = TAU * i / n
        # La punta: estira el lado que mira a [ang].
        k = 1 + 1.1 * max(0.0, math.cos(a)) ** 6
        pts.append((r * k * math.cos(a), r * math.sin(a) * (1 - 0.25 * max(0.0, math.cos(a)))))
    return move(rot_pts(pts, ang), cx, cy)


def blood_proj(L, t, rnd):
    """Básica (Sangría): una gota de sangre que vuela, con gotitas detrás."""
    L.under.glow(0.1, 0, 0.55, BLOOD[2], 0.45)
    for k in range(3):
        u = (t + k / 3) % 1
        L.body.circle(-0.35 - 0.5 * u, (0.15 if k % 2 else -0.12) * (1 - u), 0.09 * (1 - u) + 0.03, BLOOD[1])
    L.body.poly(drop_pts(0.15, 0, 0.3, 0.0), BLOOD[1])
    L.over.circle(0.12, -0.1, 0.08, BLOOD[3], 0.8)


def blood_hit(L, t, rnd):
    """Básica (Sangría): salpicadura de gotas que salen en todas direcciones y caen."""
    L.under.glow(0, 0, 0.6, BLOOD[2], 0.5 * (1 - t))
    L.body.circle(0, 0, 0.28 * (1 - t) + 0.05, BLOOD[1], 1 - t * 0.6)
    for k in range(8):
        a = TAU * k / 8 + 0.3
        d = 0.15 + 0.6 * ease_out(t)
        L.body.poly(drop_pts(d * math.cos(a), d * math.sin(a) + 0.35 * t * t, 0.08 * (1 - t) + 0.03, a), BLOOD[1 + k % 2])


def blood_status(L, t, rnd):
    """Capa de ensangrentado: gotas de sangre finas y con volumen (borde oscuro, centro más claro y
    un brillo blanco), sin el contorno grueso del juego, que brotan del cuerpo, resbalan dejando un
    reguero fino y caen; abajo salpican en gotitas. Van desfasadas para que el bucle no se note."""
    L.over.clean_blur = True

    def drop(x, y, r, a=1.0, stretch=1.0):
        """Gota con la punta hacia arriba ([stretch] la alarga al caer)."""
        pts = [(px, py * stretch) for px, py in drop_pts(0, 0, r, -math.pi / 2)]
        L.over.poly(move(pts, x, y), BLOOD[0], a, blur=0.004)
        L.over.poly(move([(px * 0.78, py * 0.78) for px, py in pts], x, y + r * 0.08), BLOOD[1], a)
        L.over.poly(move([(px * 0.45, py * 0.45) for px, py in pts], x - r * 0.1, y + r * 0.2), BLOOD[2], 0.8 * a, blur=0.006)
        L.over.ellipse(x - r * 0.3, y - r * 0.15, r * 0.18, r * 0.28, BLOOD[3], 0.9 * a)

    for k, x in enumerate((-0.38, -0.14, 0.1, 0.32, -0.25, 0.2)):
        u = (t + k / 6) % 1
        r = 0.055 + 0.015 * (k % 3)
        y0 = -0.3 + 0.1 * (k % 2)
        if u < 0.3:
            # Brota: la gota crece pegada al cuerpo.
            v = u / 0.3
            drop(x, y0, r * (0.4 + 0.6 * v), min(1.0, v * 2))
        elif u < 0.85:
            # Resbala y cae acelerando, alargándose, con un reguero fino detrás.
            v = (u - 0.3) / 0.55
            y = y0 + 0.85 * v * v
            L.over.line([(x, y0), (x, y - r)], BLOOD[1], r * 0.35 * (1 - v) + 0.008, 0.7 * (1 - v), blur=0.004)
            drop(x, y, r, 1.0, 1 + 0.5 * v)
        else:
            # Salpica: gotitas que saltan y se apagan.
            v = (u - 0.85) / 0.15
            yb = y0 + 0.85
            for j in (-1, 1):
                L.over.circle(x + j * 0.08 * v, yb - 0.07 * math.sin(math.pi * v), 0.02 * (1 - v) + 0.008, BLOOD[1], 1 - v)
            L.over.ellipse(x, yb + 0.01, 0.06 + 0.05 * v, 0.018, BLOOD[0], 0.7 * (1 - v), blur=0.006)

def fang_hit(L, t, rnd):
    """Colmillo: estalla con un mordisco de sangre: fogonazo carmesí, un anillo de bruma roja que
    se abre, gotas grandes que salen disparadas dejando un rastro y caen, y salpicaduras finas."""
    L.under.clean_blur = True
    e = ease_out(t)
    fade = 1 - t
    L.under.glow(0, 0, 0.7, BLOOD[2], 0.6 * fade)
    L.under.circle(0, 0, 0.25 + 0.55 * e, BLOOD[1], 0.35 * fade, blur=0.1)
    # Fogonazo central que se apaga rápido.
    L.body.circle(0, 0, 0.3 * (1 - e) + 0.04, BLOOD[2], fade)
    L.over.circle(-0.04, -0.05, 0.12 * (1 - e) + 0.02, BLOOD[3], fade)
    # Dos marcas de colmillo que se abren en X.
    if t < 0.5:
        u = t / 0.5
        for sgn in (-1, 1):
            a = sgn * 0.6 + math.pi / 2
            L.over.taper([(-0.5 * math.cos(a) * (0.5 + u), -0.5 * math.sin(a) * (0.5 + u)), (0.5 * math.cos(a) * (0.5 + u), 0.5 * math.sin(a) * (0.5 + u))], BLOOD[3], 0.06, 0.005, 1 - u)
    # Gotas grandes con rastro.
    for k in range(7):
        a = TAU * k / 7 + 0.25
        d = 0.15 + 0.7 * e
        x, y = d * math.cos(a), d * math.sin(a) + 0.45 * t * t
        px, py = (d * 0.6) * math.cos(a), (d * 0.6) * math.sin(a) + 0.3 * t * t
        L.under.line([(px, py), (x, y)], BLOOD[1], 0.04 * fade + 0.01, 0.6 * fade)
        L.body.poly(drop_pts(x, y, 0.07 * (1 - 0.6 * t) + 0.02, math.atan2(y - py, x - px)), BLOOD[1 + k % 2])
        L.over.circle(x - 0.015, y - 0.02, 0.018 * fade, BLOOD[3], fade)
    # Salpicaduras finas.
    for k in range(10):
        a = rnd.uniform(0, TAU)
        d = (0.3 + 0.6 * rnd.random()) * e
        L.over.circle(d * math.cos(a), d * math.sin(a) + 0.3 * t * t, 0.025 * fade + 0.01, BLOOD[2], fade)


def fang_proj(L, t, rnd):
    """Colmillo: un colmillo curvo de sangre con estela."""
    L.under.glow(0, 0, 0.6, BLOOD[2], 0.45)
    for k in range(2):
        u = (t + k / 2) % 1
        L.under.circle(-0.5 - 0.35 * u, 0.08 * (k - 0.5), 0.1 * (1 - u) + 0.03, BLOOD[2], 0.6 * (1 - u))
    outer = [(-0.35 + 0.95 * u, -0.25 + 0.3 * math.sin(math.pi * u * 0.9)) for u in [i / 12 for i in range(13)]]
    inner = [(-0.35 + 0.75 * u, -0.05 + 0.12 * math.sin(math.pi * u)) for u in [i / 12 for i in range(13)]]
    L.body.poly(outer + inner[::-1], BLOOD[1])
    L.over.line(outer[2:9], BLOOD[3], 0.04)


# Encanto carmesí: la magia de seducción del vampiro, de rosa a carmesí.
CHARM = [(120, 10, 55), (200, 40, 95), (255, 110, 160), (255, 215, 232)]


def heart_pts(cx, cy, r, ang=math.pi / 2, n=40):
    """Corazón de radio [r] con la punta hacia [ang] (radianes; pi/2 = hacia abajo)."""
    pts = []
    for i in range(n):
        a = TAU * i / n
        x = 16 * math.sin(a) ** 3
        y = -(13 * math.cos(a) - 5 * math.cos(2 * a) - 2 * math.cos(3 * a) - math.cos(4 * a))
        pts.append((x / 17 * r, (y / 17 + 0.12) * r))
    return move(rot_pts(pts, ang - math.pi / 2), cx, cy)


def heartbeat(t):
    """Latido (lub-dub) en un ciclo de t = 0..1: dos golpes seguidos y una pausa."""
    return max(bump(t / 0.2), 0.6 * bump((t - 0.3) / 0.2))


def bat_wing(root, ang, span, flap, mirror=False):
    """Ala de murciélago que sale de [root] hacia [ang] (radianes), de largo [span]: brazo hasta la
    muñeca, tres dedos y la membrana festoneada entre ellos. Sin [mirror], el borde de ataque (el
    brazo) queda a la izquierda de [ang]. [flap] (0..1) la abre o la pliega. Devuelve
    (membrana, huesos), con los huesos como pares de puntos."""
    open_y = 0.35 + 0.65 * flap
    open_x = 0.85 + 0.15 * flap
    sy = 1 if mirror else -1  # el lado del borde de ataque
    local = {
        "wrist": (0.42, 0.5), "f1": (1.0, 0.32), "f2": (0.98, -0.12), "f3": (0.66, -0.4), "body": (0.12, -0.3),
    }
    c, s_ = math.cos(ang), math.sin(ang)

    def tr(p):
        x, y = p[0] * span * open_x, p[1] * span * open_y * -sy
        return (root[0] + x * c - y * s_, root[1] + x * s_ + y * c)

    def scallop(a, b):
        # Festón: el borde de la membrana se mete hacia la muñeca entre dos dedos.
        mx, my = (a[0] + b[0]) / 2, (a[1] + b[1]) / 2
        w = local["wrist"]
        return (mx + (w[0] - mx) * 0.32, my + (w[1] - my) * 0.32)

    order = ["f1", "f2", "f3", "body"]
    pts = [(0.0, 0.0), local["wrist"], local["f1"]]
    for a, b in zip(order, order[1:]):
        pts += [scallop(local[a], local[b]), local[b]]
    membrane = [tr(p) for p in pts]
    bones = [(tr((0.0, 0.0)), tr(local["wrist"]))] + [(tr(local["wrist"]), tr(local[f])) for f in ("f1", "f2", "f3")]
    return membrane, bones


def winged_heart(L, cx, cy, r, ang, t, flap, alpha=1.0, glossy=True):
    """Corazón de sangre con alas de murciélago, la punta hacia [ang]; [flap] abre las alas."""
    perp = ang - math.pi / 2  # hacia la "izquierda" de la dirección (arriba si vuela a la derecha)
    for side in (1, -1):
        # Raíz del ala en cada lóbulo; el ala sale hacia fuera y hacia atrás, con el brazo (borde
        # de ataque) por delante: la de un lado es el reflejo de la del otro.
        root = (cx - 0.3 * r * math.cos(ang) + side * 0.35 * r * math.cos(perp),
                cy - 0.3 * r * math.sin(ang) + side * 0.35 * r * math.sin(perp))
        wing_ang = perp - 0.5 if side > 0 else perp + math.pi + 0.5
        membrane, bones = bat_wing(root, wing_ang, 1.9 * r, flap, mirror=side < 0)
        L.body.poly(membrane, CHARM[0], alpha)
        L.over.poly(membrane[:3] + [membrane[-1]], CHARM[1], 0.35 * alpha)
        for k, (a, b) in enumerate(bones):
            L.over.line([a, b], BLOOD[0], 0.03 if k == 0 else 0.018, alpha)
        L.over.line([bones[0][0], bones[0][1], bones[1][1]], CHARM[2], 0.012, 0.6 * alpha)
    L.body.poly(heart_pts(cx, cy, r, ang), BLOOD[2], alpha)
    if glossy:
        # Sombra del lado de la punta y brillo en un lóbulo.
        L.over.poly(heart_pts(cx + 0.12 * r * math.cos(ang), cy + 0.12 * r * math.sin(ang), r * 0.62, ang), BLOOD[1], 0.55 * alpha)
        hx = cx - 0.35 * r * math.cos(ang) + 0.38 * r * math.cos(perp)
        hy = cy - 0.35 * r * math.sin(ang) + 0.38 * r * math.sin(perp)
        L.over.ellipse(hx, hy, 0.2 * r, 0.11 * r, CHARM[3], 0.9 * alpha)
        L.over.circle(hx + 0.18 * r * math.cos(ang), hy + 0.18 * r * math.sin(ang), 0.05 * r, (255, 255, 255), alpha)


def sparkle(L, x, y, r, a=1.0, c=None):
    """Destello de cuatro puntas."""
    L.over.poly(star(x, y, r, r * 0.28, 4, math.pi / 4), c or CHARM[3], a)


def charm_proj(L, t, rnd):
    """Encanto carmesí: corazón de sangre con alas de murciélago que late y bate las alas, la punta
    hacia delante. Detrás, dos hilos carmesí entrelazados (el lazo que atrae), ondas de atracción
    que se alejan y corazoncitos que se desprenden."""
    beat = heartbeat(t)
    r = 0.34 * (1 + 0.12 * beat)
    # Resplandor rosa que late con el corazón.
    L.under.glow(0.15, 0, 0.75, CHARM[1], 0.4 + 0.25 * beat)
    # Ondas de atracción: arcos que salen hacia atrás y se apagan.
    for k in range(2):
        u = (t + k / 2) % 1
        d = 0.1 + 0.75 * u
        arc = [(0.1 - d * math.cos(a), d * 0.9 * math.sin(a)) for a in [-0.8 + 1.6 * i / 14 for i in range(15)]]
        L.under.line(arc, CHARM[2], 0.05 * (1 - u) + 0.015, 0.75 * (1 - u))
    # Dos hilos entrelazados hacia atrás (rosa y carmesí), que se afinan.
    for k in range(2):
        ph = t + k * 0.5
        pts = [(0.0 - 0.95 * u, 0.16 * math.sin(TAU * (ph - 1.2 * u)) * (0.3 + 0.7 * u)) for u in [i / 22 for i in range(23)]]
        L.body.taper(pts, CHARM[1] if k == 0 else BLOOD[1], 0.07, 0.015)
    # Corazoncitos que se desprenden del lazo y se desvanecen.
    for k in range(3):
        u = (t + k / 3) % 1
        x = -0.3 - 0.6 * u
        y = 0.18 * math.sin(TAU * (t + k / 3) * 1.0 + k) + (0.12 if k % 2 else -0.12) * u
        L.body.poly(heart_pts(x, y, 0.075 * (1 - 0.5 * u), math.pi / 2), CHARM[2], 1 - u)
    # Corazón alado.
    flap = 0.5 + 0.5 * math.cos(TAU * t)
    winged_heart(L, 0.2, 0, r, 0.0, t, flap)
    # Destellos que titilan alrededor.
    for k, (x, y) in enumerate([(0.55, -0.42), (0.62, 0.38), (-0.05, -0.5)]):
        sparkle(L, x, y, 0.07 * bump((t * 2 + k / 3) % 1), bump((t * 2 + k / 3) % 1))


def charm_hit(L, t, rnd):
    """Encanto carmesí: el hechizo prende. Un aro rosa que se cierra (atrae hacia dentro),
    corazoncitos que giran en espiral hacia el centro y, al final, un corazón que estalla en
    gotas de sangre y destellos."""
    pull = ease_out(t / 0.6)
    # Aro que se cierra.
    if t < 0.7:
        r = 0.9 * (1 - pull) + 0.15
        ring = ellipse_pts(0, 0, r, r, n=40)
        L.under.line(ring + [ring[0]], CHARM[1], 0.1, 0.5 * (1 - t / 0.7), blur=0.03)
        L.over.line(ring + [ring[0]], CHARM[3], 0.025, 0.8 * (1 - t / 0.7))
    # Corazoncitos en espiral hacia el centro.
    for k in range(6):
        a = TAU * k / 6 + 2.4 * pull
        d = 0.85 * (1 - pull) + 0.08
        if t < 0.65:
            L.body.poly(heart_pts(d * math.cos(a), d * math.sin(a), 0.1 * (1 - 0.4 * pull), a + math.pi), CHARM[2] if k % 2 else BLOOD[2])
    # Al juntarse: un corazón que late y estalla.
    if t >= 0.45:
        u = (t - 0.45) / 0.55
        L.under.glow(0, 0, 0.7, CHARM[1], 0.6 * (1 - u))
        L.body.poly(heart_pts(0, 0, 0.32 * (0.6 + 0.6 * ease_out(u)), math.pi / 2), BLOOD[2], 1 - u)
        L.over.poly(heart_pts(0, -0.02, 0.18 * (0.6 + 0.6 * ease_out(u)), math.pi / 2), CHARM[2], 0.8 * (1 - u))
        for k in range(8):
            a = TAU * k / 8 + 0.4
            d = 0.25 + 0.55 * ease_out(u)
            L.body.poly(drop_pts(d * math.cos(a), d * math.sin(a) + 0.2 * u * u, 0.06 * (1 - u) + 0.02, a), BLOOD[1 + k % 2], 1 - u)
        for k in range(4):
            a = TAU * k / 4
            sparkle(L, 0.55 * math.cos(a) * ease_out(u), 0.55 * math.sin(a) * ease_out(u), 0.1 * bump(u), bump(u))
    else:
        L.under.glow(0, 0, 0.45, CHARM[1], 0.4 * pull)


def charm_status(L, t, rnd):
    """Encanto carmesí, capa de hechizado (encima del pájaro, que queda en el centro): tres
    corazones que giran sobre su cabeza como un halo y laten, con destellos."""
    L.under.ellipse(0, -0.64, 0.55, 0.14, CHARM[1], 0.3, blur=0.06)
    hearts = []
    for k in range(3):
        a = TAU * (t / 3 + k / 3)
        depth = 0.5 + 0.5 * math.sin(a)  # 1 delante, 0 detrás
        hearts.append((depth, k, a))
    # Primero los de detrás.
    for depth, k, a in sorted(hearts):
        x = 0.55 * math.cos(a)
        y = -0.64 + 0.13 * math.sin(a)
        beat = heartbeat((t * 2 + k / 3) % 1)
        rr = (0.09 + 0.06 * depth) * (1 + 0.15 * beat)
        L.body.poly(heart_pts(x, y, rr, math.pi / 2), mix(CHARM[1], BLOOD[2], depth), 0.55 + 0.45 * depth)
        L.over.circle(x - rr * 0.35, y - rr * 0.38, rr * 0.18, CHARM[3], 0.5 + 0.5 * depth)
    for k in range(2):
        u = (t + k / 2) % 1
        sparkle(L, (-0.62 if k else 0.66), -0.86 + 0.12 * k, 0.07 * bump(u), bump(u))


def bind_proj(L, t, rnd):
    """Amarre: halo de espinas de sangre (va alrededor del pájaro; el centro queda libre)."""
    r = 0.8
    L.under.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], BLOOD[2], 0.12, 0.35, blur=0.05)
    L.body.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], BLOOD[1], 0.06)
    for k in range(12):
        a = TAU * k / 12 + TAU * t / 12
        base = [((r - 0.03) * math.cos(a - 0.08), (r - 0.03) * math.sin(a - 0.08)), ((r - 0.03) * math.cos(a + 0.08), (r - 0.03) * math.sin(a + 0.08))]
        tip = ((r + 0.14) * math.cos(a + 0.06), (r + 0.14) * math.sin(a + 0.06))
        L.body.poly(base + [tip], BLOOD[0])
    L.over.line(ellipse_pts(0, 0, r, r, n=48)[30:44], BLOOD[3], 0.02)


def bind_hit(L, t, rnd):
    """Amarre: el halo se cierra de golpe en un aro de sangre y salpica."""
    r = 0.85 * (1 - ease_out(t)) + 0.15
    L.under.glow(0, 0, 0.6, BLOOD[2], 0.5 * (1 - t))
    L.body.line(ellipse_pts(0, 0, r, r, n=36) + [(r, 0)], BLOOD[1], 0.08, 1 - max(0, t - 0.7) / 0.3)
    for k in range(6):
        a = TAU * k / 6 + 0.5
        d = r + 0.15 * t
        L.body.poly(drop_pts(d * math.cos(a), d * math.sin(a), 0.06, a + math.pi), BLOOD[2], 1 - t)


def vampirism_proj(L, t, rnd):
    """Vampirismo: virote de sangre grande y vistoso: punta de colmillo, dos cintas de sangre en
    espiral alrededor del asta, núcleo brillante y una estela de gotas (distinto del dardo, que es
    fino y recto)."""
    # Aura carmesí que late.
    L.under.glow(0.05, 0, 0.95, BLOOD[2], 0.45 + 0.15 * math.sin(TAU * t))
    L.under.line([(-0.95, 0), (0.7, 0)], BLOOD[0], 0.38, 0.35, blur=0.12)
    # Asta.
    L.body.line([(-0.7, 0), (0.3, 0)], BLOOD[0], 0.16)
    L.over.line([(-0.55, -0.03), (0.25, -0.03)], BLOOD[2], 0.04)
    # Dos cintas de sangre que giran en espiral alrededor del asta.
    for k in range(2):
        ph = t + k * 0.5
        pts = [(-0.85 + 1.1 * u, 0.24 * math.sin(TAU * (ph + 1.4 * u)) * (0.4 + 0.6 * u)) for u in [i / 20 for i in range(21)]]
        L.body.line(pts, BLOOD[1 + k], 0.07)
        L.over.line(pts[8:], BLOOD[3], 0.022, 0.8)
    # Punta de colmillo: dos medias lunas que se cierran en una punta.
    for side in (-1, 1):
        L.body.poly([(0.2, 0), (0.42, side * 0.32), (0.98, 0), (0.5, side * 0.12)], BLOOD[2])
    L.body.poly([(0.25, 0), (0.55, -0.1), (0.95, 0), (0.55, 0.1)], BLOOD[1])
    L.over.poly([(0.35, -0.02), (0.55, -0.08), (0.88, 0)], BLOOD[3])
    # Núcleo brillante.
    L.over.circle(0.32, 0, 0.09 + 0.02 * math.sin(TAU * 2 * t), (255, 220, 220))
    # Estela de gotas.
    for k in range(4):
        u = (t + k / 4) % 1
        L.body.poly(drop_pts(-0.75 - 0.2 * u, (0.3 if k % 2 else -0.3) * u, 0.06 * (1 - u) + 0.02, math.pi), BLOOD[1], 1 - u)


def vampirism_hit(L, t, rnd):
    """Vampirismo: la sangre se va absorbida hacia el centro."""
    L.under.glow(0, 0, 0.5, BLOOD[2], 0.5 * bump(t))
    for k in range(8):
        a = TAU * k / 8 + t * 2
        d = 0.9 * (1 - ease_out(t)) + 0.05
        L.body.poly(drop_pts(d * math.cos(a), d * math.sin(a), 0.06, a + math.pi), BLOOD[1 + k % 2], 1 - max(0, t - 0.8) / 0.2)
    L.body.circle(0, 0, 0.1 + 0.15 * bump(t), BLOOD[0])

# =============================================================================================
# Catálogo
# =============================================================================================

# id -> filas de la hoja (función, en_bucle). Las de elemento llevan además la capa de estado.
# =============================================================================================
# LUZ CARGADA (absorción): partícula auxiliar que se dibuja detrás de un proyectil de luz que ha
# absorbido un ataque enemigo (DuelShot.isCharged). Se dibuja un 50 % más grande, como su hitbox.
# Una sola fila de 6 frames en bucle. Paleta de luz con un toque de prisma (lo absorbido).
# =============================================================================================

PRISM = [(255, 140, 140), (255, 215, 110), (140, 235, 150), (130, 195, 255), (200, 150, 255)]


def _absorbed_shards(L, t, r0, r1, n=5, flat=1.0):
    """Esquirlas de colores (lo absorbido) que giran en espiral hacia el centro."""
    for k in range(n):
        u = (t + k / n) % 1
        a = TAU * k / n + TAU * t * 0.5 + u * 2.2
        r = r1 - (r1 - r0) * ease_out(u)
        x, y = r * math.cos(a), r * math.sin(a) * flat
        L.over.poly(star(x, y, 0.07 * (1 - u) + 0.03, 0.02, 4, a), PRISM[k % len(PRISM)], 1 - u * 0.6)


def glare_absorb(L, t, rnd):
    """Resplandor cargado: corona de rayos que gira y laten, con esquirlas absorbidas."""
    pulse = 0.5 + 0.5 * math.sin(TAU * t)
    L.under.glow(0.05, 0, 0.6, LIGHT[1], 0.5 + 0.2 * pulse)
    for k in range(12):
        a = TAU * k / 12 - TAU * t / 12
        r0 = 0.5
        r1 = 0.78 + (0.12 if k % 2 == 0 else 0.0) + 0.05 * pulse
        L.body.line([(0.05 + r0 * math.cos(a), r0 * math.sin(a)), (0.05 + r1 * math.cos(a), r1 * math.sin(a))], LIGHT[1], 0.05)
    ring = ellipse_pts(0.05, 0, 0.5, 0.5, n=36)
    L.body.line(ring + [ring[0]], LIGHT[0], 0.06)
    L.over.line(ring + [ring[0]], LIGHT[3], 0.02, 0.9)
    _absorbed_shards(L, t, 0.15, 0.85)


def flash_absorb(L, t, rnd):
    """Destello cargado: estrella de ocho puntas que gira detrás, con anillo y esquirlas."""
    pulse = 0.5 + 0.5 * math.sin(TAU * t)
    L.under.glow(0, 0, 0.6, LIGHT[2], 0.45 + 0.2 * pulse)
    L.body.poly(star(0, 0, 0.92 + 0.04 * pulse, 0.3, 8, TAU * t / 8), LIGHT[1], 0.85)
    L.over.poly(star(0, 0, 0.7, 0.26, 8, TAU * t / 8 + math.pi / 8), LIGHT[2], 0.7)
    ring = ellipse_pts(0, 0, 0.62, 0.62, n=36)
    L.over.line(ring + [ring[0]], LIGHT[3], 0.025, 0.8)
    _absorbed_shards(L, t, 0.12, 0.9)


def spear_absorb(L, t, rnd):
    """Lanza cargada: vaina de luz alargada a lo largo de la lanza, con energía que corre hacia
    atrás y esquirlas absorbidas."""
    pulse = 0.5 + 0.5 * math.sin(TAU * t)
    L.under.line([(-0.8, 0), (0.8, 0)], LIGHT[1], 0.4 + 0.06 * pulse, 0.5, blur=0.08)
    sheath = ellipse_pts(0.0, 0, 0.98, 0.3 + 0.03 * pulse, n=40)
    L.body.line(sheath + [sheath[0]], LIGHT[0], 0.06)
    L.over.line(sheath + [sheath[0]], LIGHT[3], 0.02, 0.9)
    for k in range(4):
        u = (t + k / 4) % 1
        x = 0.8 - 1.7 * u
        y = (0.18 if k % 2 else -0.18) * (1 - abs(x) / 1.1)
        L.over.line([(x, y), (x - 0.25, y)], LIGHT[2], 0.04, 1 - u)
    _absorbed_shards(L, t, 0.1, 0.75, n=4, flat=0.35)


# Hojas auxiliares de luz cargada (`skill_<id>_absorb.png`): una por cada habilidad de luz que
# dispara proyectiles (Resplandor, Destello y Lanza de luz).
# =============================================================================================
# CORTO ALCANCE (activas de nivel 2) CON MOVIMIENTO PROPIO, Y LAS BÁSICAS QUE HEREDAN SU NOMBRE
# =============================================================================================

def water_bolt_proj(L, t, rnd):
    """Disparo de agua (la básica del agua): bala de agua en forma de lágrima con una corriente en
    espiral dentro, espuma en la cabeza, un anillo de rocío detrás y gotas que se sueltan."""
    L.under.glow(0.25, 0, 0.75, WATER[2], 0.45)
    n = 20
    top, bot = [], []
    for i in range(n + 1):
        u = i / n
        x = -0.95 + 1.4 * u
        w = 0.04 + 0.24 * u ** 1.4
        o = 0.05 * math.sin(TAU * (t * 2 - u * 1.6)) * (1 - u)
        top.append((x, -w + o))
        bot.append((x, w + o))
    L.body.poly(top + bot[::-1], WATER[1])
    L.body.circle(0.48, 0.0, 0.34 + 0.025 * math.sin(TAU * t), WATER[1])
    # Corriente en espiral dentro de la cabeza (gira).
    sw = [(0.46 + 0.24 * u * math.cos(TAU * (-t + u * 1.1)), 0.24 * u * math.sin(TAU * (-t + u * 1.1))) for u in [i / 18 for i in range(19)]]
    L.over.line(sw, WATER[2], 0.05)
    # Brillo largo por el lomo y espuma en la cabeza.
    L.over.line([(x, y + 0.06) for x, y in top[7:]], WATER[2], 0.05)
    L.over.ellipse(0.55, -0.15, 0.14, 0.07, WATER[3])
    L.over.circle(0.72, 0.05, 0.035, WATER[3])
    # Anillo de rocío detrás de la cabeza.
    for k in range(5):
        a = TAU * (k / 5 + t * 0.5)
        L.over.circle(0.12 + 0.05 * math.cos(a), 0.3 * math.sin(a), 0.03, WATER[3], 0.5 + 0.5 * math.cos(a))
    # Gotas que se sueltan por detrás.
    for k in range(4):
        u = (t + k / 4) % 1
        side = 1 if k % 2 else -1
        L.body.circle(-0.25 - 0.65 * u, side * (0.16 + 0.22 * u), 0.055 * (1 - u) + 0.02, WATER[2])


def tongue_proj(L, t, rnd):
    """Lenguas de fuego: la cabeza de la lengua, una llama alargada que apunta hacia delante, sin
    contorno y con los bordes difuminados (como su estela, para que se fundan): capas que
    parpadean, algo transparentes, y un núcleo claro."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0.15, 0, 0.85, FIRE[1], 0.55)

    def tongue(length, width, wob, c, a, blur, x0=0.55):
        upper, lower = [], []
        for i in range(9):
            u = i / 8
            x = x0 - u * length
            w = width * (1 - u) ** 0.8
            f = wob * math.sin(TAU * (u * 2.2 - t * 2)) + rnd.uniform(-0.03, 0.03)
            upper.append((x, -w + f))
            lower.append((x, w + f * 0.6))
        front = [(x0 + 0.3 * width * math.cos(b), width * math.sin(b)) for b in [math.pi * (-0.5 + k / 10) for k in range(11)]]
        L.over.poly(upper[::-1] + front + lower, c, a, blur=blur)

    tongue(1.5, 0.4, 0.08, FIRE[0], 0.75, 0.06)
    tongue(1.25, 0.32, 0.07, FIRE[1], 0.85, 0.045)
    tongue(0.95, 0.22, 0.05, FIRE[2], 0.9, 0.035, 0.58)
    tongue(0.5, 0.11, 0.02, FIRE[3], 0.95, 0.025, 0.62)
    for k in range(3):
        u = (t + k / 3) % 1
        L.over.circle(-0.7 - 0.25 * u, 0.25 * math.sin(TAU * (u + k / 3)), 0.04 * (1 - u) + 0.015, FIRE[2], 1 - u, blur=0.01)


def tongue_trail(L, t, rnd):
    """Lenguas de fuego: un trozo de estela (el juego lo repite a lo largo del camino): una llamita
    blanda que parpadea, sin contorno para que los trozos se fundan en una estela continua."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0, 0, 0.75, FIRE[1], 0.6)
    pts = []
    for k in range(12):
        a = TAU * k / 12
        r = 0.42 + (0.1 if k % 2 else -0.02) + rnd.uniform(-0.05, 0.05)
        pts.append((r * math.cos(a), r * math.sin(a)))
    L.over.poly(pts, FIRE[0], 0.85, blur=0.03)
    L.over.circle(0.0, 0.0, 0.34, FIRE[1], 0.95, blur=0.03)
    L.over.circle(0.04, -0.02, 0.22 + rnd.uniform(-0.03, 0.03), FIRE[2], blur=0.02)
    L.over.circle(0.06, -0.03, 0.1, FIRE[3], blur=0.02)


def tide_hit(L, t, rnd):
    """Marea: salpicón blando, como su estela: el agua se abre en gotas y espuma sin contorno que
    salen hacia fuera y caen, con un charco translúcido que se desvanece."""
    L.under.clean_blur = L.over.clean_blur = True
    e = ease_out(t)
    fade = 1 - 0.8 * t
    L.under.ellipse(0, 0.25, 0.3 + 0.45 * e, 0.12 + 0.12 * e, WATER[1], 0.5 * fade, blur=0.05)
    L.over.circle(0, 0, 0.3 * (1 - e) + 0.06, WATER[2], 0.85 * fade, blur=0.04)
    for k in range(9):
        a = TAU * k / 9 + 0.2
        d = 0.15 + 0.6 * e
        x, y = d * math.cos(a), d * math.sin(a) * 0.8 + 0.45 * t * t
        r = (0.1 + 0.04 * (k % 3)) * (1 - 0.6 * t)
        L.over.circle(x, y, r, WATER[1], 0.8 * fade, blur=0.03)
        L.over.circle(x - r * 0.25, y - r * 0.3, r * 0.45, WATER[3], 0.8 * fade)
    for k in range(5):
        a = rnd.uniform(0, TAU)
        d = 0.2 + 0.4 * e
        L.over.circle(d * math.cos(a), d * math.sin(a) * 0.6, 0.05 * fade + 0.01, WATER[3], 0.7 * fade, blur=0.02)


def tide_proj(L, t, rnd):
    """Marea: la cabeza de la corriente, como su estela pero más grande y alargada hacia delante:
    agua sin contorno con los bordes difuminados, un remolino de espuma que gira dentro y gotas
    que salpican por delante (la ondulación la pone el movimiento)."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0.1, 0, 0.85, WATER[2], 0.55)
    L.over.ellipse(0.05, 0.0, 0.62, 0.42, WATER[0], 0.8, blur=0.05)
    L.over.ellipse(0.08, -0.01, 0.54, 0.35, WATER[1], blur=0.035)
    L.over.ellipse(0.14, -0.06, 0.36, 0.2, WATER[2], blur=0.03)
    L.over.ellipse(0.26, -0.13, 0.14, 0.06, WATER[3], 0.9, blur=0.015)
    # Espuma que gira dentro (como la de la estela, pero en remolino).
    for k in range(7):
        a = TAU * (k / 7 - t * 0.6)
        r = 0.18 + 0.16 * (k % 3) / 2
        L.over.circle(0.06 + r * math.cos(a), 0.7 * r * math.sin(a), 0.055 + 0.015 * (k % 2), WATER[3], 0.85)
    # Gotas que salpican por delante y caen hacia atrás.
    for k in range(4):
        u = (t + k / 4) % 1
        side = 1 if k % 2 else -1
        L.over.circle(0.55 - 0.5 * u, side * (0.32 + 0.2 * u), 0.05 * (1 - u) + 0.015, WATER[2], 1 - u)


def tide_trail(L, t, rnd):
    """Marea: un trozo de estela (el juego lo repite a lo largo del camino): agua con espuma, sin
    contorno para que los trozos se fundan en una estela continua."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0, 0, 0.7, WATER[2], 0.5)
    L.over.ellipse(0, 0.04, 0.46, 0.32, WATER[0], 0.8, blur=0.03)
    L.over.ellipse(0, 0.02, 0.4, 0.26, WATER[1], blur=0.02)
    L.over.ellipse(0.02, -0.04, 0.26, 0.14, WATER[2], blur=0.02)
    for k in range(5):
        a = TAU * (k / 5 + t * 0.3)
        L.over.circle(0.26 * math.cos(a), -0.04 + 0.14 * math.sin(a), 0.06, WATER[3], 0.9)


# Hojitas del viento (Ventisca): dos verdes y el nervio claro.
LEAF = [(110, 175, 70), (160, 200, 80), (225, 245, 180)]


def leaf(pen, x, y, r, rot, c, a=1.0):
    """Hojita en punta (largo [r]) girada [rot], con su nervio central claro."""
    pts = [(r * math.cos(u * math.pi), 0.55 * r * math.sin(u * math.pi) * (1 if i < 9 else -1)) for i, u in
           enumerate([j / 8 for j in range(9)] + [1 - j / 8 for j in range(9)])]
    pen.poly(move(rot_pts(pts, rot), x, y), c, a, blur=0.006)
    pen.line(move(rot_pts([(-r * 1.25, 0), (r * 0.8, 0)], rot), x, y), LEAF[2], 0.012, a * 0.8)


def whirl_top_proj(L, t, rnd):
    """Ventisca: un remolino de aire visto desde arriba (el bumerán), etéreo: sin contorno, brazos
    de viento translúcidos y difuminados en espiral alrededor de un ojo claro casi transparente,
    jirones finos que se deshacen y hojitas arrastradas que giran (el juego además lo hace girar)."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0, 0, 0.85, SKY[1], 0.35)
    L.under.circle(0, 0, 0.42, SKY[2], 0.25, blur=0.08)
    for k in range(4):
        a0 = TAU * k / 4 - TAU * t / 4
        arm = [(0.8 * u * math.cos(a0 + 2.6 * u), 0.8 * u * math.sin(a0 + 2.6 * u)) for u in [0.2 + 0.8 * i / 18 for i in range(19)]]
        L.under.line(arm, SKY[1], 0.2, 0.3, blur=0.06)
        L.over.line(arm, SKY[2], 0.08, 0.45, blur=0.025)
        L.over.line(arm[:13], SKY[3], 0.03, 0.6, blur=0.01)
    # Jirones finos entre los brazos, más tenues.
    for k in range(4):
        a0 = TAU * (k + 0.5) / 4 - TAU * t / 4
        wisp = [(0.7 * u * math.cos(a0 + 2.2 * u), 0.7 * u * math.sin(a0 + 2.2 * u)) for u in [0.35 + 0.65 * i / 12 for i in range(13)]]
        L.over.line(wisp, SKY[3], 0.025, 0.3, blur=0.015)
    L.over.circle(0, 0, 0.16, SKY[3], 0.55, blur=0.06)
    # Hojitas que el viento arrastra en órbita, girando sobre sí mismas.
    for k in range(5):
        a = TAU * (k / 5) - TAU * t / 5 * 2
        r = 0.55 + 0.12 * math.sin(k * 1.7)
        leaf(L.over, r * math.cos(a), r * math.sin(a), 0.14, a + TAU * t * (1 if k % 2 else -1), LEAF[k % 2], 0.85)

def spark_burst_hit(L, t, rnd):
    """Chispazo: estalla en rayos ramificados finos que restallan hasta el borde del frame (el juego
    lo dibuja del tamaño del estallido), con un fogonazo blanco en el centro que se apaga rápido y
    chispas que saltan. Sin contornos: solo luz."""
    L.under.clean_blur = L.over.clean_blur = True
    flash = 1 - t
    L.under.glow(0, 0, 0.5, ELECTRIC[1], 0.6 * flash)
    L.over.circle(0, 0, 0.22 * (1 - t) ** 2 + 0.03, ELECTRIC[3], flash, blur=0.03)
    n = 9 if t < 0.5 else 6
    reach = 0.5 + 0.45 * ease_out(min(1, t * 2.5))
    for k in range(n):
        a = TAU * k / n + rnd.uniform(-0.3, 0.3)
        r = reach * rnd.uniform(0.75, 1.0)
        pts = bolt(0.06 * math.cos(a), 0.06 * math.sin(a), r * math.cos(a), r * math.sin(a), 7, 0.12, rnd)
        fade = (1 - t * 0.7) * (0.6 + 0.4 * rnd.random())
        L.under.line(pts, ELECTRIC[1], 0.1, 0.5 * fade, blur=0.04)
        L.over.line(pts, ELECTRIC[2], 0.04, fade)
        L.over.line(pts, ELECTRIC[3], 0.015, fade)
        for _ in range(2):
            mx, my = pts[rnd.randrange(2, 6)]
            b = a + rnd.choice((-1, 1)) * rnd.uniform(0.5, 1.0)
            br = bolt(mx, my, mx + 0.25 * math.cos(b), my + 0.25 * math.sin(b), 3, 0.06, rnd)
            L.over.line(br, ELECTRIC[2], 0.025, fade * 0.8)
        L.over.circle(pts[-1][0], pts[-1][1], 0.03, ELECTRIC[3], fade, blur=0.01)
    # Chispas sueltas que saltan.
    for _ in range(6):
        a = rnd.uniform(0, TAU)
        r = rnd.uniform(0.2, 0.95) * reach
        L.over.circle(r * math.cos(a), r * math.sin(a), 0.02, ELECTRIC[3], flash)


def spark_proj(L, t, rnd):
    """Chispazo: una chispa de plasma sin contorno: núcleo blanco que vibra, halo amarillo y arcos
    finos y quebrados que saltan en todas direcciones y cambian en cada frame, con chispas que se
    quedan atrás."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0.1, 0, 0.7, ELECTRIC[1], 0.6)
    for k in range(7):
        a = rnd.uniform(0, TAU)
        r = rnd.uniform(0.4, 0.85)
        pts = bolt(0.1 + 0.08 * math.cos(a), 0.08 * math.sin(a), 0.1 + r * math.cos(a), r * math.sin(a), 5, 0.1, rnd)
        L.under.line(pts, ELECTRIC[1], 0.09, 0.5, blur=0.03)
        L.over.line(pts, ELECTRIC[2], 0.035)
        L.over.line(pts, ELECTRIC[3], 0.014)
    L.over.circle(0.1, 0, 0.2 + rnd.uniform(-0.03, 0.03), ELECTRIC[1], 0.9, blur=0.05)
    L.over.circle(0.1, 0, 0.12, ELECTRIC[2], blur=0.03)
    L.over.circle(0.1, 0, 0.07, ELECTRIC[3], blur=0.01)
    for k in range(4):
        u = (t + k / 4) % 1
        L.over.circle(-0.2 - 0.6 * u, 0.22 * math.sin(TAU * (u + k / 4)), 0.03 * (1 - u) + 0.01, ELECTRIC[3], 1 - u)


def tongue_hit(L, t, rnd):
    """Lenguas de fuego: estallido blando y algo transparente, como su estela: bocanadas de llama
    que se abren y se deshacen en humo, con brasas que saltan. Sin contornos."""
    L.under.clean_blur = L.over.clean_blur = True
    e = ease_out(t)
    fade = 1 - t
    L.under.glow(0, 0, 0.6 + 0.3 * e, FIRE[1], 0.6 * fade)
    for k in range(7):
        a = TAU * k / 7 + 0.4
        d = 0.15 + 0.45 * e
        x, y = d * math.cos(a), d * math.sin(a) - 0.15 * t
        r = 0.18 + 0.12 * e
        L.over.circle(x, y, r, FIRE[0] if t > 0.5 else FIRE[1], 0.6 * fade, blur=0.06)
        L.over.circle(x * 0.8, y * 0.8, r * 0.6, FIRE[2], 0.7 * fade * (1 - t), blur=0.04)
    L.over.circle(0, 0, 0.3 * (1 - e) + 0.05, FIRE[3], 0.9 * fade, blur=0.04)
    # Humo que sube al final.
    if t > 0.45:
        u = (t - 0.45) / 0.55
        for k in range(4):
            L.over.circle(-0.3 + 0.2 * k, -0.2 - 0.3 * u, 0.15 + 0.1 * u, (110, 100, 100), 0.35 * (1 - u), blur=0.08)
    for k in range(8):
        a = rnd.uniform(0, TAU)
        d = 0.3 + 0.6 * e
        L.over.circle(d * math.cos(a), d * math.sin(a) + 0.3 * t * t, 0.025, FIRE[2], fade)


def flash_star_proj(L, t, rnd):
    """Destello: una estrella de luz etérea, sin contorno: un brillo blando con rayos finos y
    difuminados que laten y giran despacio, un núcleo blanco y destellos tenues del arcoíris en
    órbita (el juego le pone un halo de arcoíris alrededor cuando se queda quieta)."""
    L.under.clean_blur = L.over.clean_blur = True
    pulse = 0.5 + 0.5 * math.sin(TAU * t * 2)
    L.under.glow(0, 0, 0.9, LIGHT[1], 0.45 + 0.15 * pulse)
    L.under.circle(0, 0, 0.4, LIGHT[2], 0.35, blur=0.1)
    rot = t * math.pi / 2
    for k in range(8):
        a = rot / 2 + TAU * k / 8
        r = (0.95 if k % 2 == 0 else 0.65) * (0.85 + 0.15 * pulse)
        L.under.line([(0, 0), (r * math.cos(a), r * math.sin(a))], LIGHT[2], 0.09, 0.35, blur=0.03)
        L.over.line([(0, 0), (r * 0.8 * math.cos(a), r * 0.8 * math.sin(a))], LIGHT[3], 0.025, 0.55, blur=0.01)
    L.over.poly(star(0, 0, 0.42, 0.12, 4, rot), LIGHT[2], 0.55, blur=0.04)
    L.over.poly(star(0, 0, 0.28, 0.09, 4, rot + math.pi / 4), LIGHT[3], 0.6, blur=0.025)
    L.over.circle(0, 0, 0.12, LIGHT[3], 0.95, blur=0.03)
    for k in range(4):
        a = TAU * (t + k / 4)
        L.over.circle(0.72 * math.cos(a), 0.72 * math.sin(a), 0.06, RAINBOW[(k * 2) % len(RAINBOW)], 0.45, blur=0.03)

def flash_collapse_hit(L, t, rnd):
    """Destello: colapsa. Un halo tenue de arcoíris se cierra hacia el centro con los rayos y acaba
    en un fogonazo pequeño y blando que se deshace en una onda de luz."""
    L.under.clean_blur = L.over.clean_blur = True
    if t < 0.55:
        u = t / 0.55
        r = 0.85 * (1 - ease_out(u)) + 0.15
        for k, c in enumerate(RAINBOW):
            a0 = TAU * k / len(RAINBOW) + u * 2
            arc = [(r * math.cos(a0 + i / 6 * 0.9), r * math.sin(a0 + i / 6 * 0.9)) for i in range(7)]
            L.under.line(arc, c, 0.12, 0.25, blur=0.04)
            L.over.line(arc, c, 0.035, 0.4, blur=0.015)
        L.under.glow(0, 0, 0.5, LIGHT[1], 0.4 + 0.3 * u)
        L.over.poly(star(0, 0, 0.45 * (1 - u) + 0.15, 0.08, 4, u * 2), LIGHT[3], 0.7, blur=0.03)
    else:
        u = (t - 0.55) / 0.45
        L.under.glow(0, 0, 0.6, LIGHT[2], 0.8 * (1 - u))
        L.over.circle(0, 0, 0.2 + 0.25 * ease_out(u), LIGHT[3], 0.8 * (1 - u), blur=0.05)
        L.over.line(ellipse_pts(0, 0, 0.3 + 0.3 * u, 0.3 + 0.3 * u, n=32) + [(0.3 + 0.3 * u, 0)], LIGHT[2], 0.05, 0.6 * (1 - u), blur=0.02)

# --- Conos (activas de nivel 4): cada elemento con su identidad. Fila 0: la partícula que el juego
# repite por el cono (DuelRenderer.drawCones); fila 1: el impacto; la Deflagración, fila 2: el humo.

def snowflake_proj(L, t, rnd):
    """Nevada: un copo de nieve nítido (nada de vapor): estrella de seis brazos blanca con ramitas,
    un filo azul hielo que la recorta del fondo, un brillo frío detrás y un destello que la cruza.
    Gira 60° en el ciclo (vuelve a la misma forma)."""
    L.under.clean_blur = L.over.clean_blur = True
    rot = t * math.pi / 3
    L.under.glow(0, 0, 0.6, ICE[1], 0.35)
    # Filo azul debajo y el copo blanco encima: se lee sobre el cielo y sobre las hojas.
    snowflake(L.under, 0, 0, 0.62, rot, ICE[0], 0.11, 0.85)
    snowflake(L.over, 0, 0, 0.6, rot, (255, 255, 255), 0.06)
    L.over.poly(star(0, 0, 0.16, 0.07, 6, rot), (255, 255, 255))
    L.over.circle(0, 0, 0.05, ICE[1])
    g = bump(t)
    L.over.poly(star(0.28, -0.3, 0.14 * g, 0.025, 4), (255, 255, 255), g)


def snow_hit(L, t, rnd):
    """Nevada al golpear: una ráfaga de copos nítidos y granos de hielo que salen despedidos,
    girando y cayendo, con un destello frío que se apaga (sin nube de vapor)."""
    L.under.clean_blur = L.over.clean_blur = True
    e = ease_out(t)
    fade = 1 - 0.85 * t
    L.under.glow(0, 0, 0.35 + 0.25 * e, ICE[1], 0.5 * fade)
    for k in range(7):
        a = TAU * k / 7 + 0.3
        d = 0.12 + 0.6 * e
        x, y = d * math.cos(a), d * math.sin(a) + 0.18 * t * t
        r = 0.13 if k % 2 else 0.09
        snowflake(L.under, x, y, r * 1.05, a + t * 3, ICE[0], 0.05, fade)
        snowflake(L.over, x, y, r, a + t * 3, (255, 255, 255), 0.028, fade)
    for k in range(9):
        a = TAU * k / 9 + 0.7
        d = 0.08 + 0.75 * e
        L.over.circle(d * math.cos(a), d * math.sin(a) + 0.25 * t * t, 0.03, (255, 255, 255), fade)
    L.over.poly(star(0, 0, 0.3 * (1 - e) + 0.05, 0.06, 6), (255, 255, 255), fade)


def storm_flare_proj(L, t, rnd):
    """Tormenta en abanico: el chispazo de luz donde nacen y acaban los rayos: núcleo blanco, halo
    amarillo y chispitas que saltan (cambian en cada frame)."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0, 0, 0.7, ELECTRIC[1], 0.7)
    L.over.circle(0, 0, 0.18 + rnd.uniform(-0.03, 0.03), ELECTRIC[2], 0.9, blur=0.04)
    L.over.circle(0, 0, 0.09, ELECTRIC[3], blur=0.015)
    for k in range(5):
        a = rnd.uniform(0, TAU)
        r = rnd.uniform(0.3, 0.6)
        pts = bolt(0, 0, r * math.cos(a), r * math.sin(a), 3, 0.08, rnd)
        L.over.line(pts, ELECTRIC[2], 0.03)
        L.over.line(pts, ELECTRIC[3], 0.012)


def wind_leaf_proj(L, t, rnd):
    """Corriente infinita: una racha de viento (trazos finos, blancos y translúcidos que se afinan
    hacia atrás) que arrastra una hojita dando vueltas. Apunta a la derecha (el juego la gira con el flujo)."""
    L.under.clean_blur = L.over.clean_blur = True
    for k, (y, ln) in enumerate(((-0.18, 0.9), (0.0, 1.2), (0.17, 0.8))):
        x0 = 0.55 - ln
        pts = [(x0 + ln * i / 10, y + 0.04 * math.sin(TAU * (i / 10 + t + k * 0.3))) for i in range(11)]
        L.under.line(pts, SKY[2], 0.08, 0.25, blur=0.03)
        L.over.taper(pts, SKY[3], 0.008, 0.035, 0.7)
    leaf(L.over, 0.2 + 0.06 * math.sin(TAU * t), 0.05 * math.cos(TAU * t), 0.15, TAU * t, LEAF[0], 0.95)


def wind_hit(L, t, rnd):
    """Corriente infinita al golpear: un golpe de aire que se abre en arcos y suelta hojitas."""
    L.under.clean_blur = L.over.clean_blur = True
    e = ease_out(t)
    fade = 1 - 0.8 * t
    for k in range(3):
        r = 0.2 + 0.6 * e - 0.12 * k
        if r > 0:
            L.over.line(ellipse_pts(0, 0, r, r * 0.8, n=24)[2:12], SKY[3], 0.03, 0.6 * fade, blur=0.01)
    for k in range(5):
        a = TAU * k / 5 + 0.4
        d = 0.15 + 0.6 * e
        leaf(L.over, d * math.cos(a), d * math.sin(a) + 0.2 * t * t, 0.12, a + t * 6, LEAF[k % 2], fade)


def flame_wall_proj(L, t, rnd):
    """Deflagración: un trozo del frente de llamas, que apunta hacia arriba (el juego lo gira hacia
    fuera del cono): lenguas de llama blandas, sin contorno y algo transparentes, que se retuercen."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0, 0.15, 0.7, FIRE[1], 0.5)
    for k, (x, h) in enumerate(((-0.3, 0.6), (0.0, 0.85), (0.3, 0.65))):
        ph = TAU * (t + k * 0.33)
        for c, w, a, b in ((FIRE[0], 0.28, 0.7, 0.05), (FIRE[1], 0.22, 0.85, 0.035), (FIRE[2], 0.13, 0.9, 0.025)):
            L.over.poly(flame_pts(x, 0.45, w, h * (0.9 + 0.1 * math.sin(ph)) * (w / 0.28) ** 0.3, ph), c, a, blur=b)
    for k in range(3):
        u = (t + k / 3) % 1
        L.over.circle(-0.25 + 0.25 * k, 0.2 - 0.6 * u, 0.025 * (1 - u) + 0.01, FIRE[3], 1 - u)


def smoke_puff_proj(L, t, rnd):
    """Deflagración: el humo que deja el frente: bocanadas grises, blandas y translúcidas."""
    L.under.clean_blur = L.over.clean_blur = True
    for k in range(4):
        a = TAU * k / 4 + TAU * t * 0.25
        L.over.circle(0.25 * math.cos(a), 0.2 * math.sin(a) - 0.05 * t, 0.32, (80, 70, 70), 0.55, blur=0.08)
    L.over.circle(0, 0, 0.3, (120, 105, 100), 0.5, blur=0.07)


def pebble_proj(L, t, rnd):
    """Perdigonada: una piedra de grava que gira, con un rastro de polvo detrás."""
    L.under.glow(-0.2, 0, 0.35, DIRT[1], 0.3)
    for k in range(3):
        u = (t + k / 3) % 1
        L.under.circle(-0.25 - 0.4 * u, 0.05 * (k - 1), 0.08 * (1 - u) + 0.02, DIRT[2], 0.5 * (1 - u))
    L.body.poly(rock_pts(0.05, 0, 0.26, TAU * t, 7), STONE[1])
    L.over.poly(rock_pts(0.0, -0.06, 0.12, TAU * t, 3), STONE[3], 0.8)


def gravel_hit(L, t, rnd):
    """Perdigonada al golpear: la grava rebota en trocitos y deja una nube de polvo."""
    e = ease_out(t)
    fade = 1 - t
    L.under.circle(0, 0, 0.25 + 0.35 * e, DIRT[2], 0.45 * fade, blur=0.08)
    for k in range(7):
        a = TAU * k / 7 + 0.2
        d = 0.12 + 0.6 * e
        L.body.poly(rock_pts(d * math.cos(a), d * math.sin(a) + 0.35 * t * t, 0.07 * (1 - 0.5 * t), a, k), STONE[1 + k % 2])


def sun_flare_proj(L, t, rnd):
    """Estallido solar: un destello de sol etéreo, sin contorno: brillo blando, rayos finos que
    laten y un núcleo blanco."""
    L.under.clean_blur = L.over.clean_blur = True
    pulse = 0.5 + 0.5 * math.sin(TAU * t)
    L.under.glow(0, 0, 0.85, LIGHT[1], 0.5 + 0.2 * pulse)
    for k in range(12):
        a = TAU * k / 12 + t * 0.5
        r = (0.9 if k % 2 == 0 else 0.55) * (0.85 + 0.15 * pulse)
        L.under.line([(0, 0), (r * math.cos(a), r * math.sin(a))], LIGHT[2], 0.06, 0.4, blur=0.02)
    L.over.circle(0, 0, 0.22, LIGHT[2], 0.8, blur=0.05)
    L.over.circle(0, 0, 0.11, LIGHT[3], blur=0.02)


def solar_hit(L, t, rnd):
    """Estallido solar al golpear: un fogonazo blando que se abre en un anillo de luz."""
    L.under.clean_blur = L.over.clean_blur = True
    e = ease_out(t)
    fade = 1 - 0.8 * t
    L.under.glow(0, 0, 0.6 + 0.3 * e, LIGHT[1], 0.8 * fade)
    L.over.circle(0, 0, 0.3 * (1 - e) + 0.08, LIGHT[3], fade, blur=0.04)
    L.over.line(ellipse_pts(0, 0, 0.25 + 0.5 * e, 0.25 + 0.5 * e, n=32) + [(0.25 + 0.5 * e, 0)], LIGHT[2], 0.04, 0.7 * fade, blur=0.015)


def tendril_tip_proj(L, t, rnd):
    """Zarcillos de oscuridad: la punta de un zarcillo (mira a la derecha): un garfio de sombra que
    se retuerce, con un brillo violeta y jirones que se deshacen."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(0, 0, 0.55, DARK[2], 0.5)
    wob = 0.08 * math.sin(TAU * t)
    hook = [(-0.4, 0.12), (0.0, 0.1 + wob), (0.3, -0.02 + wob), (0.45, -0.18 + wob), (0.35, -0.05 + wob), (0.05, -0.08), (-0.4, -0.1)]
    L.over.poly(hook, DARK[0], 0.95, blur=0.02)
    L.over.line([(-0.3, 0.0), (0.1, -0.01 + wob), (0.38, -0.12 + wob)], DARK[2], 0.03, 0.8, blur=0.01)
    for k in range(3):
        u = (t + k / 3) % 1
        L.over.circle(-0.2 - 0.4 * u, 0.15 * math.sin(TAU * (u + k / 3)), 0.06 * (1 - u) + 0.02, DARK[1], 0.6 * (1 - u), blur=0.02)


def talons_proj(L, t, rnd):
    """Fauces: una uña de rapaz espectral (mira a la derecha, con el gancho hacia abajo): ancha en
    la base, curva y muy afilada, color hueso con el filo carmesí, una bruma roja detrás y un
    destello que recorre el filo. El juego pone una en la punta de cada zarpazo."""
    L.under.clean_blur = L.over.clean_blur = True
    L.under.glow(-0.1, 0, 0.65, BLOOD[1], 0.55)
    # La uña: una línea central que se curva hacia abajo y un grosor que se afila hasta la punta.
    def center(u):
        return -0.55 + 1.05 * u, -0.12 + 0.55 * u ** 2

    top, bottom = [], []
    for j in range(21):
        u = j / 20
        x, y = center(u)
        x2, y2 = center(min(1.0, u + 0.01))
        x1, y1 = center(max(0.0, u - 0.01))
        dx, dy = x2 - x1, y2 - y1
        n = math.hypot(dx, dy) or 1
        nx, ny = -dy / n, dx / n
        w = 0.2 * (1 - u) ** 0.9 + 0.004
        # El lomo, más abombado; el filo, casi recto.
        top.append((x - nx * w * 1.1, y - ny * w * 1.1))
        bottom.append((x + nx * w * 0.7, y + ny * w * 0.7))
    shape = top + bottom[::-1]
    L.under.poly(shape, BLOOD[0], 0.9, blur=0.03)
    L.over.poly(shape, (245, 228, 222), 0.95, blur=0.006)
    L.over.line(bottom, BLOOD[1], 0.045, 0.9, blur=0.008)
    # Brillo del lomo y un destello que va y viene por el filo.
    L.over.line(top[2:14], (255, 255, 255), 0.03, 0.8, blur=0.006)
    u = bump(t)
    gx, gy = top[int(3 + 12 * t) % 21]
    L.over.poly(star(gx, gy, 0.14 * u, 0.025, 4), (255, 255, 255), u)


# =============================================================================================
# ÁREAS (activas de nivel 5)
# =============================================================================================
# Fila 0 (carga, en bucle): el juego la pinta del tamaño del aro que se cierra antes del golpe, así
# que va en anillo, cerca del borde (radio ~0,8), con el centro casi libre (ahí está el rival). La de las
# Mariposas es distinta: es el remolino mientras dura, y llena el círculo.
# Fila 1 (golpe): se pinta del tamaño del círculo que golpea (su borde es el borde del frame), así
# que llena el frame. Todo con luz y bruma, sin el contorno grueso, como los conos.

def _soft(L):
    L.under.clean_blur = L.over.clean_blur = True


def _ring_haze(L, col, a, r=0.82, w=0.22):
    """Bruma en anillo: discos difuminados en corro. Se encogen y se meten hacia dentro lo justo
    para que el difuminado no toque el borde del frame (si no, se ve un cuadrado)."""
    w = min(w, 0.14)
    r = min(r, 0.97 - 1.8 * w)
    for k in range(14):
        ang = TAU * k / 14
        L.under.circle(r * math.cos(ang), r * math.sin(ang), w, col, a, blur=w * 0.4)


def _spiral_arm(a0, r0, r1, turn, n=18):
    return [((r0 + (r1 - r0) * u) * math.cos(a0 + turn * u), (r0 + (r1 - r0) * u) * math.sin(a0 + turn * u))
            for u in [i / n for i in range(n + 1)]]


# --- Fuego: Torre de fuego --------------------------------------------------------------------

def tower_charge(L, t, rnd):
    """Torre de fuego (carga): un anillo de calor con lenguas de fuego que lamen hacia dentro y
    ascuas que giran hacia el centro, donde el aire empieza a brillar."""
    _soft(L)
    _ring_haze(L, FIRE[0], 0.28)
    L.under.circle(0, 0, 0.55, FIRE[1], 0.12, blur=0.25)
    ring = [(0.8 * math.cos(TAU * i / 48), 0.8 * math.sin(TAU * i / 48)) for i in range(49)]
    L.under.line(ring, FIRE[1], 0.09, 0.55, blur=0.05)
    L.over.line(ring, FIRE[2], 0.025, 0.8)
    for k in range(10):
        ang = TAU * k / 10 + TAU * t / 10
        life = bump((t + k * 0.37) % 1)
        h = 0.16 + 0.14 * life
        pts = rot_pts(flame_pts(0, 0, 0.06, h, t * 2 + k * 0.3), ang - math.pi / 2)
        pts = move([(x, y) for x, y in pts], 0.8 * math.cos(ang), 0.8 * math.sin(ang))
        L.over.poly(pts, FIRE[1], 0.85 * life, blur=0.01)
        L.over.poly(move([(0.55 * (x - 0.8 * math.cos(ang)) + 0.8 * math.cos(ang), 0.55 * (y - 0.8 * math.sin(ang)) + 0.8 * math.sin(ang)) for x, y in pts], 0, 0), FIRE[3], 0.8 * life, blur=0.008)
    for k in range(8):
        u = (t + k / 8) % 1
        ang = TAU * k / 8 + 2.2 * u
        d = 0.85 - 0.55 * u
        L.over.circle(d * math.cos(ang), d * math.sin(ang), 0.028 * (1 - u) + 0.01, FIRE[2 + k % 2], bump(u))


def tower_blast(L, t, rnd):
    """Torre de fuego (golpe): brota una columna de fuego que llena el círculo y sube hasta salirse
    por arriba, con un aro de llamas en la base, ascuas que suben y humo al apagarse."""
    _soft(L)
    rise = ease_out(t / 0.3)
    heat = clamp01(1 - (t - 0.55) / 0.45)
    if t < 0.25:
        L.over.circle(0, 0.3, 0.35 * (1 - t / 0.25) + 0.05, FIRE[3], 1 - t / 0.25, blur=0.12)
    L.under.circle(0, 0.1, 0.95, FIRE[0], 0.35 * heat, blur=0.3)
    base = 0.75
    top = base - 1.9 * rise
    for k, (w, col, a) in enumerate([(0.5, FIRE[0], 0.75), (0.38, FIRE[1], 0.85), (0.24, FIRE[2], 0.9), (0.11, FIRE[3], 0.95)]):
        sway = 0.04 * math.sin(TAU * (t * 2 + k * 0.2))
        pts = flame_pts(sway, base, w * (0.6 + 0.4 * heat), (base - top) * (0.95 - 0.08 * k), t * 3 + k * 0.25)
        (L.under if k == 0 else L.over).poly(pts, col, a * heat, blur=0.03 + 0.02 * (3 - k))
    # Aro de llamas en la base.
    for k in range(9):
        x = -0.75 + 1.5 * k / 8
        life = bump(clamp01(t * 1.6 - abs(x) * 0.4))
        h = (0.35 - 0.25 * abs(x)) * life
        L.over.poly(flame_pts(x, base + 0.05, 0.08, h + 0.01, t * 2 + k * 0.4), FIRE[1], 0.85 * heat, blur=0.012)
        L.over.poly(flame_pts(x, base + 0.05, 0.04, h * 0.55 + 0.01, t * 2 + k * 0.4), FIRE[3], 0.8 * heat, blur=0.01)
    for k in range(10):
        u = clamp01(t * 1.3 - k * 0.04)
        x = rnd.uniform(-0.45, 0.45)
        L.over.circle(x + 0.1 * math.sin(TAU * (u + k * 0.2)), base - 1.7 * u, 0.025 * (1 - u) + 0.008, FIRE[2 + k % 2], bump(u))
    if t > 0.5:
        s = (t - 0.5) / 0.5
        for k, x in enumerate((-0.28, 0.05, 0.3)):
            L.under.circle(x, -0.2 - 0.6 * s - 0.1 * k, 0.16 + 0.2 * s, SMOKE[1 + k % 2], 0.55 * (1 - s), blur=0.08)


# --- Aire: Mariposas --------------------------------------------------------------------------

# Colores de las mariposas: borde oscuro, ala, mancha clara.
BUTTERFLIES = [
    [(150, 60, 20), (255, 150, 50), (255, 225, 130)],
    [(80, 40, 150), (180, 120, 255), (235, 210, 255)],
    [(20, 80, 160), (80, 180, 255), (205, 240, 255)],
    [(150, 30, 90), (255, 120, 180), (255, 215, 235)],
]


def butterfly(pen, x, y, r, rot, flap, cols, a=1.0):
    """Mariposa vista desde arriba en ([x], [y]), de alas de largo [r], volando hacia [rot]; [flap] (0..1) es lo abiertas
    que lleva las alas. [cols]: borde, ala y mancha."""
    edge, wing, spot = cols
    open_ = 0.35 + 0.65 * flap
    for side in (-1, 1):
        # Ala de delante (grande) y de detrás (pequeña), de fuera adentro: borde, ala y mancha.
        for cx, cy, rx, ry, tilt in ((0.24, 0.52, 0.42, 0.56, -0.5), (-0.3, 0.4, 0.32, 0.4, 0.6)):
            for k, col in ((1.0, edge), (0.76, wing), (0.34, spot)):
                pts = ellipse_pts(cx * r, cy * r, rx * r * k, ry * r * k, tilt, 20)
                pts = [(px, side * max(0.0, py) * open_) for px, py in pts]
                pen.poly(move(rot_pts(pts, rot), x, y), col, a)
    body = rot_pts([(-0.5 * r, 0), (0.5 * r, 0)], rot)
    pen.line(move(body, x, y), (50, 32, 28), 0.16 * r, a)
    for side in (-1, 1):
        pen.line(move(rot_pts([(0.45 * r, 0), (0.85 * r, side * 0.25 * r)], rot), x, y), (50, 32, 28), 0.05 * r, a)


def butterflies_whirl(L, t, rnd):
    """Mariposas (mientras dura, en bucle): un remolino de viento suave con cuatro coronas de mariposas que dan vueltas en
    el mismo sentido, aleteando. Cada corona gira un tercio de vuelta por bucle y es de un color: el bucle no salta."""
    _soft(L)
    L.under.circle(0, 0, 0.85, WIND[1], 0.12, blur=0.2)
    for k in range(3):
        a0 = TAU * (k / 3 + t / 3)
        arm = _spiral_arm(a0, 0.95, 0.12, -3.2, 28)
        L.under.line(arm, WIND[1], 0.1, 0.3, blur=0.04)
        L.over.taper(arm, WIND[3], 0.03, 0.006, 0.7)
        L.over.taper(_spiral_arm(a0 + 0.7, 0.8, 0.3, -2.0, 16), WIND[2], 0.012, 0.004, 0.55)
    for ring, (d, r, cols) in enumerate([(0.78, 0.19, 0), (0.7, 0.14, 3), (0.48, 0.17, 1), (0.22, 0.15, 2)]):
        for k in range(3):
            ang = TAU * (k / 3 + t / 3) + (0.0, 1.05, 0.5, 1.4)[ring]
            dd = d + 0.04 * math.sin(TAU * (t + ring * 0.3))
            flap = 0.5 + 0.5 * math.cos(TAU * (2 * t + ring * 0.25))
            butterfly(L.over, dd * math.cos(ang), dd * math.sin(ang), r, ang + math.pi / 2 + 0.25, flap, BUTTERFLIES[cols])


def butterflies_scatter(L, t, rnd):
    """Mariposas (al acabar): el remolino se deshace y las mariposas se dispersan hacia fuera, apagándose."""
    _soft(L)
    e = ease_out(t)
    fade = clamp01(1 - (t - 0.35) / 0.6)
    for k in range(3):
        a0 = TAU * k / 3 + 1.5 * t
        L.over.taper(_spiral_arm(a0, 0.3 + 0.65 * e, 0.12 + 0.5 * e, -2.4 + 1.2 * e), WIND[3], 0.028, 0.005, 0.6 * (1 - e))
    for k in range(12):
        ang = TAU * k / 12 + 0.9 * e + 0.25 * (k % 3)
        d = (0.25 + 0.17 * (k % 4)) + 0.5 * e
        flap = 0.5 + 0.5 * math.cos(TAU * (3 * t + k * 0.37))
        r = 0.16 - 0.02 * (k % 3)
        d = min(d, 1 - r)
        butterfly(L.over, d * math.cos(ang), d * math.sin(ang), r, ang + 0.7 * (1 - e), flap, BUTTERFLIES[k % 4], fade)


# --- Electricidad: Tormenta eléctrica ---------------------------------------------------------

STORM = [(70, 60, 110), (105, 95, 150), (150, 140, 190)]


def storm_charge(L, t, rnd):
    """Tormenta eléctrica (carga): el aire se carga en anillo: una bruma tormentosa con arcos
    eléctricos que saltan por el borde (distintos en cada frame) y chispas que se acercan al centro."""
    _soft(L)
    _ring_haze(L, STORM[1], 0.3, r=0.8, w=0.2)
    L.under.circle(0, 0, 0.6, ELECTRIC[1], 0.08, blur=0.3)
    for k in range(6):
        a = rnd.uniform(0, TAU)
        span = rnd.uniform(0.4, 0.8)
        pts = [(0.8 * math.cos(a + span * i / 6) + rnd.uniform(-0.05, 0.05), 0.8 * math.sin(a + span * i / 6) + rnd.uniform(-0.05, 0.05)) for i in range(7)]
        L.under.line(pts, ELECTRIC[1], 0.07, 0.45, blur=0.03)
        L.over.line(pts, ELECTRIC[2], 0.025)
        L.over.line(pts, ELECTRIC[3], 0.01)
    for k in range(3):
        a = rnd.uniform(0, TAU)
        pts = bolt(0.85 * math.cos(a), 0.85 * math.sin(a), 0.5 * math.cos(a), 0.5 * math.sin(a), 4, 0.06, rnd)
        L.over.line(pts, ELECTRIC[2], 0.02, 0.8)
    for k in range(8):
        u = (t + k / 8) % 1
        ang = TAU * k / 8 + 1.3 * u
        d = 0.85 - 0.45 * u
        L.over.circle(d * math.cos(ang), d * math.sin(ang), 0.022, ELECTRIC[3], bump(u))


def storm_blast(L, t, rnd):
    """Tormenta eléctrica (golpe): caen tres rayos del cielo, uno tras otro, sobre el círculo; cada
    uno deja un fogonazo y descargas que corren por el suelo hasta el borde, con chispas."""
    _soft(L)
    fade = clamp01(1 - (t - 0.55) / 0.45)
    L.under.circle(0, 0, 0.9, STORM[0], 0.25 * fade, blur=0.25)
    for k, (x, at) in enumerate([(0.0, 0.0), (-0.35, 0.18), (0.38, 0.32)]):
        if t < at:
            continue
        u = (t - at) / (1 - at)
        life = clamp01(1 - u * 2.2)
        y = 0.25 * (k - 1) * 0.6
        if life > 0:
            pts = bolt(x + rnd.uniform(-0.1, 0.1), -1.0, x, y, 9, 0.12, rnd)
            L.under.line(pts, ELECTRIC[1], 0.16, 0.5 * life, blur=0.06)
            L.over.line(pts, ELECTRIC[2], 0.06, life)
            L.over.line(pts, ELECTRIC[3], 0.025, life)
            for _ in range(2):
                mx, my = pts[rnd.randrange(2, 7)]
                b = math.pi / 2 + rnd.choice((-1, 1)) * rnd.uniform(0.4, 1.0)
                L.over.line(bolt(mx, my, mx + 0.25 * math.cos(b), my + 0.25 * math.sin(b), 3, 0.05, rnd), ELECTRIC[2], 0.02, life * 0.8)
        flash = clamp01(1 - u * 3)
        L.over.circle(x, y, 0.28 * flash + 0.04, ELECTRIC[3], flash, blur=0.06)
        L.under.circle(x, y, 0.45, ELECTRIC[1], 0.5 * clamp01(1 - u * 1.5), blur=0.15)
        reach = 0.3 + 0.6 * ease_out(u * 2)
        for j in range(5):
            a = TAU * j / 5 + k
            r = reach * rnd.uniform(0.7, 1.0)
            ex, ey = x + r * math.cos(a), y + r * math.sin(a)
            if math.hypot(ex, ey) > 0.95:
                s = 0.95 / math.hypot(ex, ey)
                ex, ey = ex * s, ey * s
            pts = bolt(x, y, ex, ey, 5, 0.07, rnd)
            L.over.line(pts, ELECTRIC[2], 0.02, 0.8 * clamp01(1 - u * 1.4))
    for _ in range(8):
        a = rnd.uniform(0, TAU)
        r = rnd.uniform(0.2, 0.95)
        L.over.circle(r * math.cos(a), r * math.sin(a), 0.018, ELECTRIC[3], fade)


# --- Agua: Anillo de hielo -------------------------------------------------------------------------

def _shard(pen, x, y, ang, length, width, col, a=1.0):
    """Cristal de hielo afilado que apunta hacia [ang]: rombo alargado."""
    c, s = math.cos(ang), math.sin(ang)
    px, py = -s * width / 2, c * width / 2  # medio ancho, perpendicular
    mx, my = x + length * 0.3 * c, y + length * 0.3 * s
    pts = [(x + px * 0.4, y + py * 0.4), (mx + px, my + py), (x + length * c, y + length * s),
           (mx - px, my - py), (x - px * 0.4, y - py * 0.4)]
    pen.poly(pts, col, a, blur=0.004)


def glaciation_charge(L, t, rnd):
    """Anillo de hielo (carga): un círculo de escarcha que se dibuja en el aire: anillo helado con un
    trazado hexagonal tenue, copos que giran hacia dentro y motas de hielo que destellan."""
    _soft(L)
    _ring_haze(L, ICE[1], 0.18, r=0.8, w=0.2)
    ring = [(0.8 * math.cos(TAU * i / 60), 0.8 * math.sin(TAU * i / 60)) for i in range(61)]
    L.under.line(ring, ICE[1], 0.07, 0.45, blur=0.04)
    L.over.line(ring, (255, 255, 255), 0.015, 0.85)
    rot = TAU * t / 6
    hexa = [(0.68 * math.cos(rot + TAU * i / 6), 0.68 * math.sin(rot + TAU * i / 6)) for i in range(7)]
    L.over.line(hexa, ICE[2], 0.012, 0.55)
    for k in range(6):
        ang = rot + TAU * k / 6
        _shard(L.over, 0.8 * math.cos(ang), 0.8 * math.sin(ang), ang + math.pi, 0.16, 0.06, ICE[2], 0.85)
    for k in range(7):
        u = (t + k / 7) % 1
        ang = TAU * k / 7 + 1.5 * u
        d = 0.88 - 0.4 * u
        snowflake(L.over, d * math.cos(ang), d * math.sin(ang), 0.05, ang + 4 * u, (255, 255, 255), 0.012, bump(u))
    for k in range(4):
        g = bump((t * 2 + k / 4) % 1)
        ang = TAU * k / 4 + 0.4
        L.over.poly(star(0.8 * math.cos(ang), 0.8 * math.sin(ang), 0.09 * g, 0.015, 4), (255, 255, 255), g)


def glaciation_blast(L, t, rnd):
    """Anillo de hielo (golpe): brotan del centro cristales de hielo afilados en todas direcciones hasta
    el borde, translúcidos y con el filo blanco; luego se rompen en copos que se dispersan."""
    _soft(L)
    grow = ease_out(t / 0.35)
    melt = clamp01((t - 0.55) / 0.45)
    L.under.circle(0, 0, 0.9, ICE[1], 0.25 * (1 - melt), blur=0.25)
    if t < 0.3:
        L.over.circle(0, 0, 0.3 * (1 - t / 0.3) + 0.05, (255, 255, 255), 1 - t / 0.3, blur=0.08)
    for k in range(8):
        ang = TAU * k / 8 + 0.25 + 0.12 * math.sin(k * 2.3)
        length = (0.6 + 0.32 * ((k * 5) % 3) / 2) * grow
        width = 0.3 - 0.08 * (k % 2)
        a = 0.85 * (1 - melt)
        d0 = 0.06 + 0.3 * melt
        x0, y0 = d0 * math.cos(ang), d0 * math.sin(ang)
        _shard(L.under, x0, y0, ang, length * 1.04, width * 1.25, ICE[0], a * 0.6)
        _shard(L.over, x0, y0, ang, length, width, ICE[1], a * 0.75)
        _shard(L.over, x0, y0, ang, length * 0.8, width * 0.4, ICE[3], a * 0.8)
    for k in range(10):
        ang = TAU * k / 10 + 0.5
        d = 0.2 + 0.75 * ease_out(clamp01((t - 0.35) / 0.65))
        if t > 0.35:
            snowflake(L.over, d * math.cos(ang), d * math.sin(ang), 0.06, ang + 6 * t, (255, 255, 255), 0.014, 1 - melt * 0.8)
    for k in range(3):
        g = bump(clamp01((t - 0.2 - k * 0.12) / 0.3))
        ang = TAU * k / 3 + 1.1
        L.over.poly(star(0.5 * math.cos(ang), 0.5 * math.sin(ang), 0.14 * g, 0.02, 4), (255, 255, 255), g)


# --- Tierra: Círculo de runas --------------------------------------------------------------------

RUNE = [(150, 70, 20), (240, 140, 40), (255, 205, 110), (255, 246, 214)]

# Trazos de cada runa, en una casilla de -1 a 1.
RUNES = [
    [[(-0.4, 1), (-0.4, -1), (0.5, -0.4), (-0.4, 0.2)]],
    [[(0, 1), (0, -1)], [(-0.6, -0.3), (0, -1), (0.6, -0.3)]],
    [[(-0.5, 1), (-0.5, -1)], [(0.5, 1), (0.5, -1)], [(-0.5, -0.3), (0.5, 0.3)]],
    [[(0, -1), (0.6, 0), (0, 1), (-0.6, 0), (0, -1)]],
    [[(-0.5, -1), (0.5, 1)], [(0.5, -1), (-0.5, 1)]],
    [[(-0.3, 1), (-0.3, -1)], [(-0.3, -0.9), (0.6, -0.4)], [(-0.3, -0.2), (0.6, 0.3)]],
    [[(0.5, -1), (-0.4, -0.2), (0.4, 0.2), (-0.5, 1)]],
]


def _rune_stone(L, x, y, h, k, glow, alpha=1.0):
    """Una piedra hincada de alto [h] con el pie en ([x], [y]) y la runa [k] tallada, encendida según [glow]."""
    if h <= 0.01:
        return
    w = 0.125
    lean = 0.02 * ((k * 5) % 3 - 1)
    L.under.ellipse(x, y + 0.01, w * 1.35, 0.045, (25, 18, 12), 0.45 * alpha, blur=0.02)
    out = [(x - w * 1.08, y + 0.02), (x - w + lean, y - h * 0.78), (x - w * 0.35 + lean, y - h - 0.015),
           (x + w * 0.62 + lean, y - h * 0.9), (x + w * 1.08, y + 0.02)]
    L.under.poly(out, (34, 27, 22), alpha)
    body = [(x - w * 0.88, y), (x - w * 0.8 + lean, y - h * 0.75), (x - w * 0.28 + lean, y - h * 0.94),
            (x + w * 0.48 + lean, y - h * 0.85), (x + w * 0.88, y)]
    L.over.poly(body, STONE[1], alpha)
    # Cara iluminada a la izquierda y sombra a la derecha.
    L.over.poly([body[0], body[1], body[2], (x - w * 0.35, y)], STONE[2], alpha)
    L.over.poly([(x + w * 0.45, y), (x + w * 0.35 + lean, y - h * 0.84), body[3], body[4]], STONE[0], 0.75 * alpha)
    s = min(w * 0.55, h * 0.3)
    for stroke in RUNES[k % len(RUNES)]:
        pts = [(x + lean * 0.5 + px * s, y - h * 0.46 + py * s * 1.25) for px, py in stroke]
        L.over.line(pts, RUNE[1], 0.055, 0.55 * glow * alpha, blur=0.02)
        L.over.line(pts, mix(RUNE[1], RUNE[3], glow), 0.026, alpha)


def _rune_ring(L, height, glow, alpha=1.0, n=9):
    """El corro de piedras, de las de atrás a las de delante; [height] y [glow], por piedra."""
    order = sorted(range(n), key=lambda k: math.sin(TAU * k / n + 0.2))
    for k in order:
        a = TAU * k / n + 0.2
        _rune_stone(L, 0.79 * math.cos(a), 0.79 * math.sin(a) + 0.12, 0.33 * height(k), k, glow(k), alpha)


def runes_ring(L, t, rnd):
    """Círculo de runas (en pie): nueve piedras hincadas en corro, con el centro libre, unidas por un aro de luz en el
    suelo; las runas laten por turnos y sueltan motas de luz."""
    _soft(L)
    ring = ellipse_pts(0, 0, 0.79, 0.79, n=60)
    ring.append(ring[0])
    L.under.line(ring, RUNE[1], 0.09, 0.3 + 0.1 * math.sin(TAU * t), blur=0.04)
    L.under.line(ring, RUNE[2], 0.02, 0.75)
    _rune_ring(L, lambda k: 1.0, lambda k: 0.45 + 0.55 * (0.5 + 0.5 * math.sin(TAU * (t - k * 2 / 9))))
    for k in range(9):
        u = (t + k * 0.37) % 1
        a = TAU * k / 9 + 0.5
        L.over.circle(0.74 * math.cos(a), 0.74 * math.sin(a) - 0.3 * u, 0.018, RUNE[2], 0.9 * bump(u), blur=0.005)


def runes_rise(L, t, rnd):
    """Círculo de runas (golpe): las piedras salen del suelo de golpe, con una onda de luz que se cierra hacia dentro y
    polvo y cascotes que saltan."""
    _soft(L)
    fade = clamp01(1 - (t - 0.6) / 0.4)
    e = ease_out(t / 0.5)
    r = 0.79 * (1 - 0.75 * e)
    wave = ellipse_pts(0, 0, r, r, n=48)
    wave.append(wave[0])
    L.under.circle(0, 0, 0.8, RUNE[1], 0.35 * (1 - e), blur=0.15)
    L.over.line(wave, RUNE[2], 0.07 * (1 - e) + 0.015, fade * (1 - 0.6 * e), blur=0.02)
    for k in range(12):
        a = TAU * k / 12 + 0.1
        d = 0.74 + 0.06 * e
        L.under.circle(d * math.cos(a), d * math.sin(a) + 0.1 - 0.05 * e, 0.08 + 0.05 * e, (176, 152, 120), 0.6 * fade, blur=0.06)
    for k in range(10):
        a = TAU * k / 10 + 0.4
        d = 0.76 + 0.14 * e
        y = d * math.sin(a) - 0.45 * bump(clamp01(t / 0.8)) + 0.12
        L.over.poly(rock_pts(d * math.cos(a), y, 0.035, 5 * t, seed=k, n=6), STONE[1 + k % 2], fade)


def stone_status(L, t, rnd):
    """Capa de petrificado (Círculo de runas): el pájaro, dentro de un bloque de piedra tosca con grietas; una runa late
    en el centro y cae algo de polvillo."""
    _soft(L)
    block = [(-0.5, -0.46), (-0.24, -0.66), (0.2, -0.68), (0.52, -0.42), (0.64, 0.05), (0.52, 0.5), (0.18, 0.64),
             (-0.28, 0.62), (-0.6, 0.36), (-0.64, -0.08)]
    L.under.ellipse(0, 0.64, 0.6, 0.09, (25, 18, 12), 0.45, blur=0.03)
    L.under.poly([(x * 1.06, y * 1.06) for x, y in block], (34, 27, 22), 0.95)
    L.over.poly(block, STONE[1], 0.9)
    # Facetas: luz arriba a la izquierda, sombra abajo a la derecha.
    L.over.poly([(-0.5, -0.46), (-0.24, -0.66), (0.2, -0.68), (0.06, -0.32), (-0.3, -0.24)], STONE[3], 0.75)
    L.over.poly([(-0.5, -0.46), (-0.3, -0.24), (-0.36, 0.2), (-0.6, 0.36), (-0.64, -0.08)], STONE[2], 0.85)
    L.over.poly([(0.52, -0.42), (0.64, 0.05), (0.52, 0.5), (0.3, 0.22), (0.34, -0.2)], STONE[0], 0.55)
    L.over.poly([(0.52, 0.5), (0.18, 0.64), (-0.28, 0.62), (-0.1, 0.36), (0.3, 0.22)], STONE[0], 0.7)
    for crack in ([(0.2, -0.68), (0.12, -0.45), (0.24, -0.28), (0.16, -0.1)], [(-0.6, 0.36), (-0.38, 0.3), (-0.26, 0.42), (-0.1, 0.36)],
                  [(0.64, 0.05), (0.46, 0.08), (0.38, 0.22)]):
        L.over.line(crack, (34, 27, 22), 0.028, 0.9)
    glow = 0.5 + 0.5 * math.sin(TAU * t)
    for stroke in RUNES[3] + [[(-0.25, 0), (0.25, 0)]]:
        pts = [(px * 0.2, py * 0.24) for px, py in stroke]
        L.over.line(pts, RUNE[1], 0.09, 0.3 + 0.4 * glow, blur=0.035)
        L.over.line(pts, mix(RUNE[1], RUNE[3], glow), 0.035)
    for k in range(4):
        u = (t + k / 4) % 1
        L.over.circle(-0.45 + 0.3 * k, 0.5 + 0.35 * u, 0.02, STONE[2], 0.8 * (1 - u), blur=0.005)


# --- Luz: Juicio ------------------------------------------------------------------------------

def judgment_charge(L, t, rnd):
    """Juicio (carga): un sello de luz que se traza en el aire: doble círculo dorado fino, estrella
    de seis puntas que gira despacio, runas que destellan y un resplandor tenue."""
    _soft(L)
    _ring_haze(L, LIGHT[1], 0.16, r=0.78, w=0.2)
    rot = TAU * t / 6
    for r, w in ((0.86, 0.02), (0.72, 0.014)):
        ring = [(r * math.cos(TAU * i / 72), r * math.sin(TAU * i / 72)) for i in range(73)]
        L.under.line(ring, LIGHT[1], w * 4, 0.4, blur=0.03)
        L.over.line(ring, LIGHT[2], w)
    for tri in (0, 1):
        pts = [(0.72 * math.cos(rot + tri * math.pi / 3 + TAU * i / 3), 0.72 * math.sin(rot + tri * math.pi / 3 + TAU * i / 3)) for i in range(4)]
        L.under.line(pts, LIGHT[1], 0.05, 0.3, blur=0.02)
        L.over.line(pts, LIGHT[2], 0.012, 0.8)
    for k in range(12):
        ang = -rot + TAU * k / 12
        g = 0.5 + 0.5 * bump((t * 2 + k / 12) % 1)
        L.over.poly(star(0.79 * math.cos(ang), 0.79 * math.sin(ang), 0.035 * g + 0.01, 0.012, 4, ang), LIGHT[3], g)
    for k in range(3):
        g = bump((t + k / 3) % 1)
        ang = TAU * k / 3 + 0.5
        L.over.poly(star(0.86 * math.cos(ang), 0.86 * math.sin(ang), 0.12 * g, 0.018, 4), (255, 255, 255), g)


def judgment_blast(L, t, rnd):
    """Juicio (golpe): baja del cielo una columna de luz que llena el círculo y, al tocar el centro,
    suelta una onda dorada hasta el borde, rayos y destellos que se apagan."""
    _soft(L)
    beam = clamp01(1 - (t - 0.45) / 0.4)
    drop = ease_out(t / 0.18)
    bottom = -1 + 1.6 * drop
    w = 0.45 * (0.6 + 0.4 * beam)
    for k, (ww, col, a) in enumerate([(1.6, LIGHT[1], 0.35), (1.0, LIGHT[2], 0.55), (0.45, (255, 255, 255), 0.9)]):
        pts = [(-w * ww, -1.05), (w * ww, -1.05), (w * ww * 0.8, bottom), (-w * ww * 0.8, bottom)]
        (L.under if k == 0 else L.over).poly(pts, col, a * beam, blur=0.04 + 0.04 * (2 - k))
    if t > 0.15:
        u = (t - 0.15) / 0.85
        r = 0.2 + 0.78 * ease_out(u)
        ring = [(r * math.cos(TAU * i / 72), r * math.sin(TAU * i / 72)) for i in range(73)]
        # Se apaga sin llegar a desaparecer: el último frame aún deja ver el aro.
        L.under.line(ring, LIGHT[1], 0.14, 0.5 * (1 - u) + 0.1, blur=0.05)
        L.over.line(ring, LIGHT[2], 0.03, 1 - 0.8 * u)
        L.over.circle(0, 0.0, 0.35 * (1 - u) + 0.05, (255, 255, 255), clamp01(1 - u * 1.5), blur=0.1)
        for k in range(10):
            ang = TAU * k / 10 + 0.15
            L.over.line([(0.15 * math.cos(ang), 0.15 * math.sin(ang)), (r * 0.95 * math.cos(ang), r * 0.95 * math.sin(ang))], LIGHT[2], 0.015, 0.6 * (1 - u))
        for k in range(6):
            g = bump(clamp01((u - k * 0.08) / 0.5))
            ang = TAU * k / 6 + 0.4
            L.over.poly(star(0.6 * r * math.cos(ang), 0.6 * r * math.sin(ang), 0.1 * g, 0.016, 4), (255, 255, 255), g)


# --- Oscuridad: Tinieblas ---------------------------------------------------------------------

def shadows_charge(L, t, rnd):
    """Tinieblas (carga): un remolino de niebla oscura en anillo, con jirones que se enroscan hacia
    dentro y ojos que se abren y cierran en la bruma."""
    _soft(L)
    _ring_haze(L, DARK[0], 0.45, r=0.8, w=0.22)
    _ring_haze(L, DARK[1], 0.2, r=0.68, w=0.14)
    for k in range(5):
        a0 = TAU * (k / 5 - t / 5)
        arm = _spiral_arm(a0, 0.92, 0.5, -1.4, 14)
        L.under.line(arm, DARK[1], 0.09, 0.5, blur=0.04)
        L.over.taper(arm, DARK[2], 0.025, 0.005, 0.75)
    for k, ang in enumerate((0.6, 2.4, 4.3)):
        open_ = clamp01(math.sin(math.pi * ((t + k / 3) % 1)) * 1.4 - 0.2)
        x, y = 0.78 * math.cos(ang - TAU * t / 5), 0.78 * math.sin(ang - TAU * t / 5)
        for dx in (-0.06, 0.06):
            L.over.ellipse(x + dx, y, 0.04, 0.032 * open_ + 0.003, (255, 90, 200), 0.95, blur=0.004)
            L.under.circle(x + dx, y, 0.06, (255, 60, 190), 0.4 * open_, blur=0.03)


def shadows_blast(L, t, rnd):
    """Tinieblas (golpe): la oscuridad revienta desde el centro y se extiende hasta el borde en
    bocanadas de niebla, con jirones que se retuercen hacia fuera y ojos que se abren un instante."""
    _soft(L)
    e = ease_out(t / 0.5)
    fade = clamp01(1 - (t - 0.5) / 0.5)
    L.under.circle(0, 0, 0.3 + 0.6 * e, DARK[0], 0.55 * fade, blur=0.18)
    for k in range(11):
        ang = TAU * k / 11 + 0.7 * t
        d = (0.15 + 0.65 * e) * (0.8 + 0.2 * ((k * 3) % 4) / 3)
        L.under.circle(d * math.cos(ang), d * math.sin(ang), 0.16 + 0.12 * e, DARK[1 + k % 2 * 0], 0.6 * fade, blur=0.08)
    for k in range(7):
        ang = TAU * k / 7 + 0.3
        pts = wisp_path(0.1 * math.cos(ang), 0.1 * math.sin(ang), 0.3 + 0.6 * e, ang, t * 2 + k * 0.3, amp=0.07)
        L.over.taper(pts, DARK[2], 0.05 * fade + 0.005, 0.004, 0.8 * fade)
    L.over.circle(0, 0, 0.25 * (1 - e) + 0.05, DARK[3], 0.8 * fade, blur=0.08)
    for k, (x, y) in enumerate([(-0.4, -0.25), (0.35, 0.3), (0.3, -0.45)]):
        open_ = bump(clamp01((t - 0.15 - k * 0.1) / 0.45))
        for dx in (-0.07, 0.07):
            L.over.ellipse(x + dx, y, 0.05, 0.04 * open_ + 0.002, (255, 90, 200), open_, blur=0.004)
            L.under.circle(x + dx, y, 0.08, (255, 60, 190), 0.45 * open_, blur=0.04)


# --- Sangre: Hemorragia -----------------------------------------------------------------------

def _drop(L, x, y, r, ang, a=1.0):
    """Gota de sangre con volumen, sin contorno grueso: filo oscuro, cuerpo y un brillo."""
    L.under.poly(drop_pts(x, y, r * 1.15, ang), BLOOD[0], a, blur=0.004)
    L.over.poly(drop_pts(x, y, r, ang), BLOOD[2], a, blur=0.003)
    L.over.circle(x - r * 0.3, y - r * 0.3, r * 0.25, BLOOD[3], 0.85 * a)


def hemorrhage_charge(L, t, rnd):
    """Hemorragia (carga): un remolino de bruma carmesí en anillo, con hilos de sangre que se
    enroscan hacia dentro y gotas que giran por el borde."""
    _soft(L)
    _ring_haze(L, BLOOD[0], 0.4, r=0.8, w=0.2)
    _ring_haze(L, BLOOD[1], 0.18, r=0.66, w=0.12)
    for k in range(4):
        a0 = TAU * (k / 4 + t / 4)
        arm = _spiral_arm(a0, 0.9, 0.5, 1.5, 14)
        L.under.line(arm, BLOOD[1], 0.08, 0.5, blur=0.03)
        L.over.taper(arm, BLOOD[2], 0.03, 0.006, 0.85)
    for k in range(8):
        ang = TAU * (k / 8 + t / 8)
        d = 0.8 + 0.06 * math.sin(TAU * (t * 2 + k / 8))
        _drop(L, d * math.cos(ang), d * math.sin(ang), 0.045, ang + math.pi / 2 + math.pi, 0.95)


def hemorrhage_blast(L, t, rnd):
    """Hemorragia (golpe): un fogonazo carmesí y la sangre revienta hacia el borde en bruma y gotas
    grandes con rastro, con salpicaduras finas que se apagan."""
    _soft(L)
    e = ease_out(t / 0.5)
    fade = clamp01(1 - (t - 0.55) / 0.45)
    L.under.circle(0, 0, 0.3 + 0.6 * e, BLOOD[0], 0.5 * fade, blur=0.18)
    L.under.circle(0, 0, 0.2 + 0.45 * e, BLOOD[1], 0.35 * fade, blur=0.12)
    if t < 0.3:
        L.over.circle(0, 0, 0.3 * (1 - t / 0.3) + 0.05, BLOOD[3], 1 - t / 0.3, blur=0.08)
    for k in range(10):
        ang = TAU * k / 10 + 0.25
        d = 0.12 + 0.75 * e * (0.8 + 0.2 * ((k * 7) % 3) / 2)
        x, y = d * math.cos(ang), d * math.sin(ang) + 0.12 * t * t
        tail = [(x - 0.25 * e * math.cos(ang), y - 0.25 * e * math.sin(ang)), (x, y)]
        L.under.line(tail, BLOOD[1], 0.05, 0.6 * fade, blur=0.01)
        _drop(L, x, y, 0.07 * (1 - 0.4 * t) + 0.02, ang - math.pi / 2, fade)
    for k in range(16):
        ang = TAU * k / 16 + 0.6
        d = 0.2 + 0.78 * ease_out(t / 0.7) * (0.6 + 0.4 * ((k * 5) % 4) / 3)
        L.over.circle(d * math.cos(ang), d * math.sin(ang), 0.018, BLOOD[2], fade)


# --- Mejoras del árbol (rama de utilidad) ------------------------------------------------------

MIST = [(150, 185, 210), (195, 220, 238), (235, 245, 252)]
DARK_MIST = [(35, 20, 55), (75, 45, 105), (125, 90, 165)]


def _mist(L, t, pal, a):
    """Bruma en bucle: bocanadas difuminadas que giran despacio alrededor del centro y laten un
    poco, sin contorno ni bordes, para que varias superpuestas se fundan."""
    _soft(L)
    L.under.circle(0, 0, 0.62, pal[0], 0.35 * a, blur=0.3)
    for k in range(9):
        ang = TAU * (k / 9 + t / 9)
        d = 0.38 + 0.12 * math.sin(TAU * (t + k / 4))
        r = 0.26 + 0.05 * math.sin(TAU * (t * 2 + k / 3))
        L.under.circle(d * math.cos(ang), d * math.sin(ang) * 0.8, r, pal[1], 0.4 * a, blur=0.16)
    for k in range(5):
        ang = -TAU * (k / 5 + t / 5) + 0.6
        d = 0.2 + 0.08 * math.sin(TAU * (t + k / 5))
        L.over.circle(d * math.cos(ang), d * math.sin(ang) * 0.8, 0.18, pal[2], 0.28 * a, blur=0.12)


def mist_cloud(L, t, rnd):
    """Bruma (agua): niebla blanca azulada que queda en el sitio del acierto."""
    _mist(L, t, MIST, 1.0)


def dark_mist_cloud(L, t, rnd):
    """Bruma oscura (oscuridad): niebla violeta oscura, con algún jirón que se retuerce."""
    _mist(L, t, DARK_MIST, 1.1)
    for k in range(3):
        ang = TAU * (k / 3 + t / 3)
        pts = wisp_path(0.15 * math.cos(ang), 0.15 * math.sin(ang), 0.45, ang, t * 2 + k, amp=0.06)
        L.over.taper(pts, DARK[2], 0.03, 0.004, 0.45)


def static_mark(L, t, rnd):
    """Estática: el enemigo cargado. Arcos azules cortos que saltan por el contorno del cuerpo y
    chispitas que lo rodean (azul, para no confundirlo con el electrocutado amarillo)."""
    arcs = random.Random(int(t * 60) + 21)
    L.under.circle(0, 0, 0.55, VOLT[1], 0.28, blur=0.2)
    for k in range(5):
        a0 = TAU * (k / 5 + t / 5) + arcs.uniform(-0.2, 0.2)
        r = 0.5 + arcs.uniform(-0.05, 0.05)
        pts = bolt(r * math.cos(a0), r * math.sin(a0), r * math.cos(a0 + 0.6), r * math.sin(a0 + 0.6), 4, 0.07, arcs)
        L.under.line(pts, VOLT[1], 0.13, 0.7, blur=0.04)
        L.over.line(pts, VOLT[2], 0.04)
        L.over.line(pts, VOLT[3], 0.014)
    for k in range(6):
        a = TAU * (k / 6 - t / 3)
        d = 0.62 + 0.04 * math.sin(TAU * (t * 3 + k / 2))
        if (k + int(t * 6)) % 3:
            L.over.poly(star(d * math.cos(a), d * math.sin(a), 0.06, 0.018, 4, a), VOLT[3], 0.9)


def lightning_cloak(L, t, rnd):
    """Velocidad del rayo: el pájaro envuelto en un manto de rayos amarillos que restallan a su
    alrededor (como la Estática, pero más grande, más denso y amarillo) y estelas hacia atrás."""
    arcs = random.Random(int(t * 60) + 37)
    L.under.circle(0, 0, 0.7, ELECTRIC[1], 0.3, blur=0.25)
    for k in range(9):
        a0 = TAU * (k / 9 + t / 4) + arcs.uniform(-0.25, 0.25)
        r0, r1 = arcs.uniform(0.3, 0.5), arcs.uniform(0.72, 0.92)
        a1 = a0 + arcs.uniform(-0.5, 0.5)
        pts = bolt(r0 * math.cos(a0), r0 * math.sin(a0), r1 * math.cos(a1), r1 * math.sin(a1), 5, 0.1, arcs)
        # Sin contorno: solo luz (resplandor, trazo amarillo y alma blanca).
        L.under.line(pts, ELECTRIC[1], 0.16, 0.6, blur=0.05)
        L.over.line(pts, ELECTRIC[2], 0.035)
        L.over.line(pts, ELECTRIC[3], 0.014)
    # Estelas de velocidad: rayas que se alejan hacia atrás (a la izquierda: el pájaro mira a la derecha).
    for k in range(4):
        y = -0.35 + 0.23 * k
        x = -0.35 - 0.5 * ((t + k * 0.27) % 1)
        L.under.line([(x, y), (x - 0.3, y)], ELECTRIC[2], 0.05, 0.6, blur=0.02)
    for k in range(5):
        a = TAU * (k / 5 + t)
        L.over.circle(0.85 * math.cos(a), 0.85 * math.sin(a), 0.04, ELECTRIC[3])


# =============================================================================================
# PARTÍCULAS QUE ANTES DIBUJABA EL JUEGO POR CÓDIGO
# Todo lo que se ve en el duelo sale de una hoja (ver docs/habilidades.md, «Hojas de partícula»).
# Los «tramos» (tile) son trozos horizontales que empalman por los dos lados: el juego los repite a
# lo largo de un haz, una estela o un camino, girados en su dirección.
# =============================================================================================

def _band(L, c, w, a=1.0, blur=0.0, layer="over", y=0.0):
    """Una banda horizontal que cruza el frame entero (y se sale), para los tramos que empalman."""
    getattr(L, layer).line([(-1.4, y), (1.4, y)], c, w, a, blur=blur)


def fire_burst(L, t, rnd):
    """Estallido en llamas (una quemadura que se colapsa, o la Antorcha al tocar un ataque): un
    fogonazo blanco, un resplandor que se abre, bocanadas de llama de amarillo a rojo, lenguas de
    fuego que brotan hacia fuera (sobre todo hacia arriba), humo que sube al final y brasas."""
    _soft(L)
    e = 1 - (1 - t) ** 2
    fade = 1 - t
    fix = random.Random(11)
    L.under.circle(0, 0, 0.3 + 0.3 * e, FIRE[1], 0.5 * fade, blur=0.15)
    for k in range(11):
        a = TAU * k / 11 + fix.uniform(-0.25, 0.25)
        reach = (0.13 + 0.28 * e) * fix.uniform(0.15, 1.1)
        x, y = math.cos(a) * reach, math.sin(a) * reach * 0.8 - 0.3 * t * t
        r = (0.1 + 0.13 * e) * fix.uniform(0.8, 1.2)
        hot = clamp01(1 - t * 1.6)
        L.over.circle(x, y, r, mix(FIRE[1], FIRE[2], hot), 0.8 * fade, blur=r * 0.5)
    for k in range(8):
        up = k < 6
        a = -math.pi / 2 + (k - 2.5) * 0.5 + fix.uniform(-0.12, 0.12) if up else math.pi / 2 + (k - 6.5) * 1.1
        grow = clamp01(t / 0.25)
        h = (0.46 if up else 0.3) * (0.5 + 0.5 * grow) * (1 - 0.35 * t) * fix.uniform(0.85, 1.15)
        d = 0.08 + 0.26 * e
        bx, by = math.cos(a) * d, math.sin(a) * d
        flame = move(rot_pts(flame_pts(0, 0, h * 0.26, h, t * 2 + k * 0.3), a + math.pi / 2), bx, by)
        inner = move(rot_pts(flame_pts(0, 0, h * 0.14, h * 0.65, t * 2 + k * 0.3), a + math.pi / 2), bx, by)
        L.over.poly(flame, FIRE[1], 0.85 * fade, blur=0.02)
        L.over.poly(inner, FIRE[2], 0.9 * fade, blur=0.015)
    flash = clamp01(1 - t * 2.5)
    core = 0.16 + 0.24 * (1 - e)
    L.over.circle(0, 0, core, mix(FIRE[2], (255, 255, 255), flash), fade, blur=core * 0.5)
    if t > 0.45:
        u = (t - 0.45) / 0.55
        for k in range(4):
            L.over.circle(-0.27 + 0.18 * k + math.sin(k * 2.1) * 0.08, -0.25 - 0.4 * u, 0.15 + 0.11 * u, SMOKE[1], 0.4 * (1 - u), blur=0.08)
    for k in range(14):
        a = fix.uniform(0, TAU)
        d = (0.2 + 0.5 * e) * fix.uniform(0.5, 1.0)
        L.over.circle(math.cos(a) * d, math.sin(a) * d + 0.25 * t * t, 0.022 * (1 - 0.5 * t) + 0.008,
                      FIRE[2] if t < 0.5 else FIRE[1], fade)


def heat_beam_tile(L, t, rnd):
    """Láser de calor, tramo del haz (estela): halo naranja difuminado, haz amarillo y núcleo
    blanco, que tiembla un poco. El juego lo repite de la cabeza hacia atrás, cada vez más tenue."""
    _soft(L)
    w = 1 + 0.08 * math.sin(TAU * t * 2)
    _band(L, FIRE[1], 1.0 * w, 0.45, blur=0.2, layer="under")
    _band(L, FIRE[1], 0.7 * w, 0.4, blur=0.08, layer="under")
    _band(L, FIRE[2], 0.38 * w, 0.95, blur=0.03)
    _band(L, (255, 255, 255), 0.15 * w, 1.0, blur=0.01)


def heat_zone(L, t, rnd):
    """Láser de calor, el suelo que arde donde choca con el borde: un resplandor naranja y llamas
    repartidas por el círculo (una en el centro y un anillo), cada una con su fase."""
    _soft(L)
    L.under.circle(0, 0, 0.62, (255, 138, 42), 0.5, blur=0.16)
    L.under.circle(0, 0, 0.45, (255, 74, 16), 0.25, blur=0.12)
    spots = [(0.0, 0.0, 0.3)] + [(0.5 * math.cos(TAU * i / 6), 0.5 * math.sin(TAU * i / 6), 0.22) for i in range(6)]
    for k, (x, y, h) in enumerate(spots):
        life = 0.55 + 0.45 * bump((t + k * 0.29) % 1.0)
        for sc, col in ((1.0, FIRE[1]), (0.6, FIRE[2]), (0.3, FIRE[3])):
            L.over.poly(flame_pts(x, y + h * 0.3, 0.09 * sc, h * life * sc + 0.01, t * 2 + k * 0.4), col, 0.95)


def fire_column(L, t, rnd):
    """Torre de fuego antes de estallar (canalización): una columna de llamas estrecha que sube
    desde su base, a 0,72 (el juego la estira hasta su alto y apoya la base en el centro del área)."""
    _soft(L)
    flick = math.sin(TAU * t * 3)
    L.under.ellipse(0, 0.7, 0.35, 0.12, FIRE[1], 0.5, blur=0.07)
    for w, h, c, a in ((0.38, 1.6, (229, 72, 27), 0.85), (0.27, 1.38, (255, 154, 31), 0.95), (0.14, 1.04, (255, 241, 176), 1.0)):
        L.over.poly(flame_pts(0.0, 0.72, w * (1 + 0.06 * flick), h, t * 3, lean=0.02 * flick), c, a, blur=0.03)
    for i in range(5):
        k = (t + i * 0.21) % 1.0
        L.over.circle(0.3 * math.sin(i * 2.3 + TAU * t), 0.68 - 1.6 * k, 0.025, (255, 201, 74), 1 - k)


def heat_replica_zone(L, t, rnd):
    """Torre de fuego, zona de su Réplica: suelo que arde con ondas de calor que suben y brasas."""
    _soft(L)
    pulse = 0.85 + 0.15 * math.sin(TAU * t)
    L.under.circle(0, 0, 0.62, (255, 176, 74), 0.45 * pulse, blur=0.16)
    L.under.circle(0, 0, 0.45, (229, 72, 27), 0.28, blur=0.12)
    for i in range(5):
        u = (t + i * 0.2) % 1.0
        y = 0.64 - 1.28 * u
        half = 0.6 * math.sqrt(max(0.0, 1 - (y / 0.8) ** 2))
        pts = [(-half + 2 * half * k / 12, y + 0.04 * math.sin(k * 1.1 + TAU * t + i)) for k in range(13)]
        L.over.line(pts, (255, 224, 160), 0.035, 0.5 * math.sin(u * math.pi), blur=0.01)
    for i in range(6):
        u = (t + i * 0.19) % 1.0
        L.over.circle(0.56 * (((i * 5 + 1) * 0.37) % 1 * 2 - 1), 0.4 - 0.88 * u, 0.022, (255, 201, 74), 1 - u)


def flame_wall_front(L, t, rnd):
    """Deflagración: el frente de llamas con su resplandor y unas brasas que saltan por delante."""
    flame_wall_proj(L, t, rnd)
    L.under.circle(0, -0.05, 0.75, (255, 164, 58), 0.3, blur=0.25)
    for k in range(4):
        u = (t + k / 4) % 1
        L.over.circle(-0.45 + 0.3 * k, -0.4 - 0.45 * u, 0.03 * (1 - u) + 0.008, (255, 210, 122), 1 - u)


# --- Luz ----------------------------------------------------------------------------------------

LASER_GLOW = (255, 233, 168)
LASER_CORE = (255, 255, 244)
BEAM_RAINBOW = [(255, 77, 77), (255, 159, 61), (255, 225, 77), (95, 224, 106), (77, 184, 255), (106, 107, 255), (179, 92, 255)]


def aim_laser_tile(L, t, rnd):
    """Lanza de luz, el láser con que apunta (canalización): una línea fina de luz cálida con su
    halo y una mota que corre por ella."""
    _soft(L)
    _band(L, LASER_GLOW, 1.1, 0.55, blur=0.2, layer="under")
    _band(L, LASER_CORE, 0.28, 1.0, blur=0.02)
    x = -1.2 + 2.4 * (t % 1.0)
    L.over.circle(x, 0, 0.2, LASER_CORE, 0.9, blur=0.06)


def rainbow_beam_tile(L, t, rnd):
    """Lanza de luz, la estela del rayo arcoíris: bandas de colores con un halo blanco y un núcleo que
    reluce (el juego la repite de la cabeza hacia atrás, cada vez más fina y transparente). Con la
    luz cargada, el láser de apuntar usa este mismo tramo, más fino."""
    _soft(L)
    shimmer = 0.08 * math.sin(TAU * t * 2)
    _band(L, (255, 255, 255), 1.3, 0.28, blur=0.15, layer="under")
    band = 1.15 / len(BEAM_RAINBOW)
    for i, c in enumerate(BEAM_RAINBOW):
        _band(L, c, band * 1.2, 0.8 + shimmer, y=-0.575 + band * (i + 0.5))
    _band(L, (255, 255, 255), band * 0.9, 0.8, blur=0.02)


def linger_rainbow(L, t, rnd):
    """Destello quieto al final de su alcance (canaliza antes de colapsar): un halo de arcoíris
    sutil, anchos anillos muy transparentes que giran despacio y laten."""
    _soft(L)
    pulse = 0.5 + 0.5 * math.sin(TAU * t)
    r = 0.6 + 0.04 * pulse
    n = 42
    for width, a in ((0.26, 0.08), (0.18, 0.1), (0.1, 0.13), (0.04, 0.18)):
        for i in range(n):
            a0 = TAU * (i / n + t / 7)
            a1 = TAU * ((i + 1.15) / n + t / 7)
            c = BEAM_RAINBOW[int(i * len(BEAM_RAINBOW) / n)]
            L.over.line([(r * math.cos(a0), r * math.sin(a0)), (r * math.cos(a1), r * math.sin(a1))], c, width, a * (0.8 + 0.2 * pulse), blur=width * 0.3)


def light_zone(L, t, rnd):
    """Juicio, zona de su Réplica: suelo iluminado con rayos que giran despacio y motas que suben."""
    _soft(L)
    pulse = 0.85 + 0.15 * math.sin(TAU * t)
    L.under.circle(0, 0, 0.62, (255, 246, 200), 0.5 * pulse, blur=0.16)
    L.under.circle(0, 0, 0.45, (255, 215, 90), 0.25 * pulse, blur=0.12)
    L.over.line(ellipse_pts(0, 0, 0.8, 0.8, n=48) + [(0.8, 0)], (255, 240, 176), 0.03, 0.45, blur=0.01)
    for i in range(8):
        a = TAU * (i / 8 + t / 8)
        L.over.line([(0.28 * math.cos(a), 0.28 * math.sin(a)), (0.72 * math.cos(a), 0.72 * math.sin(a))], (255, 246, 200), 0.045, 0.35 * pulse, blur=0.015)
    for i in range(6):
        u = (t + i * 0.17) % 1.0
        L.over.circle(0.6 * (((i * 7 + 3) * 0.41) % 1 * 2 - 1), 0.36 - 0.72 * u, 0.024, (255, 255, 255), 0.8 * (1 - u))


def solar_warn_tile(L, t, rnd):
    """Estallido solar, el aviso mientras canaliza: una línea dorada fina que parpadea (el juego la
    repite del pico al final del cono, en varias direcciones)."""
    _soft(L)
    flicker = 0.75 + 0.25 * math.sin(TAU * t * 3)
    _band(L, LASER_GLOW, 0.6, 0.35 * flicker, blur=0.15, layer="under")
    _band(L, LASER_GLOW, 0.16, 0.95 * flicker, blur=0.01)


def solar_wave_tile(L, t, rnd):
    """Estallido solar, un trozo de la onda de luz: en lo alto (y < 0) el frente blanco; debajo, el
    arcoíris de un prisma del rojo al violeta y un resplandor dorado que se apaga hacia atrás. El juego
    lo repite a lo largo del arco del frente, con lo alto hacia fuera."""
    _soft(L)
    L.under.poly([(-1.4, -0.55), (1.4, -0.55), (1.4, 0.6), (-1.4, 0.6)], (255, 244, 194), 0.22, blur=0.15)
    for j, c in enumerate(BEAM_RAINBOW[:6]):
        _band(L, c, 0.2, 0.55, blur=0.04, y=-0.35 + 0.22 * j)
    _band(L, (255, 255, 255), 0.3, 0.95, blur=0.08, y=-0.6)
    _band(L, (255, 255, 255), 0.08, 1.0, y=-0.52)


# --- Sangre -------------------------------------------------------------------------------------

def charm_thread_tile(L, t, rnd):
    """Encanto carmesí, el hilo que une al hechizado con quien lo hechizó: hilo carmesí con halo rosa."""
    _soft(L)
    _band(L, (255, 110, 160), 1.3, 0.35, blur=0.15, layer="under")
    _band(L, (212, 42, 90), 0.38, 1.0, blur=0.01)
    L.over.circle(-1.2 + 2.4 * t, 0, 0.12, CHARM[3], 0.6, blur=0.04)


def blood_zone(L, t, rnd):
    """Hemorragia, zona de su Réplica: una nube de sangre que gira despacio."""
    L.under.circle(0, 0, 0.6, (142, 15, 30), 0.4, blur=0.16)
    _mist(L, t, [(94, 8, 18), (160, 20, 40), (210, 60, 80)], 0.9)


def fang_mist(L, t, rnd):
    """Fauces, mientras canaliza el zarpazo: una bruma carmesí que crece en el cono."""
    _soft(L)
    for k in range(5):
        a = TAU * (k / 5 + t / 5)
        L.over.circle(0.2 * math.cos(a), 0.16 * math.sin(a), 0.35, (176, 16, 42), 0.28, blur=0.15)
    L.under.circle(0, 0, 0.5, (120, 10, 30), 0.28, blur=0.2)


def slash_tile(L, t, rnd):
    """Fauces, un tramo del arañazo: rojo oscuro por fuera, rojo vivo y el filo blanco en el centro
    (el juego lo repite a lo largo del arañazo, más grueso en el medio)."""
    _soft(L)
    _band(L, (122, 10, 28), 1.5, 0.55, blur=0.06, layer="under")
    _band(L, (224, 32, 60), 0.85, 1.0, blur=0.02)
    _band(L, (255, 255, 255), 0.3, 0.9, blur=0.01)


# --- Oscuridad ----------------------------------------------------------------------------------

def nightmare_glow(L, t, rnd):
    """Pesadilla atrapada (el crítico guardado, segundo estado sobre su dueño): un halo magenta que late
    detrás del pájaro y tres motas que giran a su alrededor."""
    _soft(L)
    pulse = 0.5 + 0.5 * math.sin(TAU * t)
    r = 0.55 + 0.08 * pulse
    L.under.circle(0, 0, r, (192, 60, 255), 0.5 + 0.2 * pulse, blur=0.17)
    for i in range(3):
        a = TAU * (t + i / 3)
        L.over.circle(r * 0.85 * math.cos(a), r * 0.85 * math.sin(a), 0.07, (255, 184, 255), 0.6 + 0.4 * pulse, blur=0.02)


def dark_bird_halo(L, t, rnd):
    """Pájaro oscuro: el halo violeta que lo envuelve (el pájaro es la sombra del que lo soltó)."""
    _soft(L)
    pulse = 0.9 + 0.1 * math.sin(TAU * t)
    L.under.circle(0, 0, 0.55 * pulse, (180, 92, 255), 0.65, blur=0.2)


def tendril_tile(L, t, rnd):
    """Zarcillos de oscuridad, un tramo del tentáculo: halo violeta, cuerpo de sombra y una veta clara."""
    _soft(L)
    _band(L, (106, 44, 154), 1.4, 0.3, blur=0.12, layer="under")
    _band(L, (26, 8, 38), 0.9, 0.95, blur=0.02)
    _band(L, (155, 95, 208), 0.22, 0.7, y=0.04 * math.sin(TAU * t))


# --- Aire y electricidad ------------------------------------------------------------------------

def _jag_band(L, rnd, pal, widths, amp, segs=7):
    """Un rayo quebrado que cruza el frame de lado a lado (los dos extremos a media altura, para que
    los tramos empalmen): halo, cuerpo y alma."""
    pts = [(-1.3, 0.0)]
    for i in range(1, segs):
        pts.append((-1.3 + 2.6 * i / segs, rnd.uniform(-amp, amp)))
    pts.append((1.3, 0.0))
    L.under.line(pts, pal[0], widths[0], 0.4, blur=widths[0] * 0.2)
    L.over.line(pts, pal[1], widths[1], 0.95)
    L.over.line(pts, pal[2], widths[2], 1.0)


def chain_bolt_tile(L, t, rnd):
    """Relámpago en cadena, un tramo del rayo entre dos nodos (cambia de forma en cada frame)."""
    _soft(L)
    _jag_band(L, rnd, [(165, 105, 245), (165, 105, 245), (244, 235, 255)], (0.7, 0.3, 0.12), 0.3)


def storm_bolt_tile(L, t, rnd):
    """Tormenta en abanico, un tramo de rayo: halo amarillo ancho y tenue, cuerpo amarillo y núcleo blanco."""
    _soft(L)
    _jag_band(L, rnd, [(255, 225, 77), (255, 238, 136), (255, 255, 255)], (0.8, 0.32, 0.13), 0.15)


def spark_flash(L, t, rnd):
    """Megalochispa, el fogonazo en la cabeza del rayo."""
    _soft(L)
    pulse = 0.9 + 0.1 * math.sin(TAU * t * 2)
    L.under.circle(0, 0, 0.55 * pulse, (127, 182, 255), 0.6, blur=0.2)
    L.over.circle(0, 0, 0.28 * pulse, (255, 255, 255), 1.0, blur=0.1)


def static_zone(L, t, rnd):
    """Tormenta eléctrica, zona de su Réplica: suelo azul con chispas quebradas que saltan."""
    _soft(L)
    L.under.circle(0, 0, 0.62, (127, 196, 255), 0.35, blur=0.16)
    L.under.circle(0, 0, 0.45, (61, 116, 224), 0.25, blur=0.12)
    L.over.line(ellipse_pts(0, 0, 0.8, 0.8, n=48) + [(0.8, 0)], (169, 219, 255), 0.025, 0.4, blur=0.01)
    for i in range(5):
        a0 = rnd.uniform(0, TAU)
        a1 = a0 + 0.7 + rnd.uniform(0, 1.2)
        d0, d1 = 0.24 + 0.48 * rnd.random(), 0.24 + 0.48 * rnd.random()
        pts = bolt(d0 * math.cos(a0), d0 * math.sin(a0), d1 * math.cos(a1), d1 * math.sin(a1), 4, 0.1, rnd)
        L.under.line(pts, (143, 211, 255), 0.07, 0.4, blur=0.02)
        L.over.line(pts, (255, 255, 255), 0.025, 0.85)


def falling_bolt(L, t, rnd):
    """Tormenta eléctrica antes de estallar (canalización): un rayo que cae de lo alto del frame hasta
    su punta, a 0,78, quebrado (el juego lo estira desde el cielo hasta el centro del área)."""
    _soft(L)
    pts = [(0.0, -1.1)]
    for i in range(1, 9):
        pts.append((rnd.uniform(-0.22, 0.22), -1.1 + 1.88 * i / 9))
    pts.append((0.0, 0.78))
    L.under.line(pts, (143, 211, 255), 0.3, 0.35, blur=0.08)
    L.over.line(pts, (255, 242, 122), 0.13, 0.8)
    L.over.line(pts, (255, 255, 255), 0.06, 1.0)
    L.over.circle(0, 0.78, 0.12, (255, 247, 192), 0.6, blur=0.04)


def wind_current_tile(L, t, rnd):
    """Corriente infinita, un tramo de la estela: una corriente de aire azul pálido con alma blanca."""
    _soft(L)
    _band(L, (221, 244, 255), 0.9, 0.55, blur=0.1, y=0.05 * math.sin(TAU * t))
    _band(L, (255, 255, 255), 0.3, 0.75, blur=0.02, y=0.05 * math.sin(TAU * t))


def wind_swirl(L, t, rnd):
    """Corriente infinita, el remolino de la cabeza: un resplandor y tres arcos que giran."""
    _soft(L)
    L.under.circle(0, 0, 0.55, (234, 248, 255), 0.45, blur=0.2)
    for j in range(3):
        r = 0.32 + 0.12 * j
        a0 = TAU * (t / 3 + j / 3)
        pts = [(r * math.cos(a0 + 2.45 * k / 16), r * math.sin(a0 + 2.45 * k / 16)) for k in range(17)]
        L.over.line(pts, (255, 255, 255), 0.07 - 0.015 * j, 0.85)


# --- Agua ---------------------------------------------------------------------------------------

def snow_grains(L, t, rnd):
    """Nevada, un puñado de granos de nieve del frente (el juego los reparte por la franja que avanza)."""
    fix = random.Random(5)
    for k in range(9):
        x, y = fix.uniform(-0.7, 0.7), fix.uniform(-0.7, 0.7)
        x += 0.08 * math.sin(TAU * (t + k / 9))
        r = fix.uniform(0.05, 0.09)
        L.under.circle(x, y, r * 1.5, (140, 203, 240), 0.6)
        L.over.circle(x, y, r, (255, 255, 255), 1.0)


def frost_warning(L, t, rnd):
    """Nevada, el aviso del estallido de frío: una mota de escarcha que se enciende y parpadea."""
    _soft(L)
    flicker = 0.6 + 0.4 * math.sin(TAU * t * 2)
    L.under.circle(0, 0, 0.5, ICE[2], 0.4 * flicker, blur=0.22)
    L.over.poly(star(0, 0, 0.3, 0.08, 6, TAU * t / 6), ICE[3], 0.8 * flicker)


def frost_burst(L, t, rnd):
    """Nevada, el estallido de frío: nubes heladas difusas que se encienden y se deshacen creciendo,
    con esquirlas de hielo que salen despedidas."""
    _soft(L)
    fix = random.Random(9)
    # Sin llegar a apagarse del todo en el último frame (se ve una vez entera: no debe quedar vacío).
    a = math.sin(math.pi * (0.08 + 0.84 * t))
    for k in range(5):
        x, y = fix.uniform(-0.25, 0.25), fix.uniform(-0.25, 0.25)
        r = (0.22 + 0.13 * fix.random()) * (0.7 + 0.5 * t)
        L.under.circle(x, y, r, (255, 255, 255), 0.45 * a, blur=r * 0.3)
        L.over.circle(x, y, r * 0.7, ICE[2], 0.3 * a, blur=r * 0.25)
    for k in range(8):
        ang = TAU * k / 8 + fix.uniform(-0.2, 0.2)
        d = 0.2 + 0.55 * ease_out(t)
        ln = 0.12 + 0.1 * fix.random()
        p0 = (d * math.cos(ang), d * math.sin(ang))
        p1 = ((d + ln) * math.cos(ang), (d + ln) * math.sin(ang))
        L.over.line([p0, p1], (140, 203, 240), 0.07, 0.8 * (1 - 0.75 * t))
        L.over.line([p0, p1], (255, 255, 255), 0.035, 1 - 0.75 * t)


# --- Tierra -------------------------------------------------------------------------------------

def dust_streak(L, t, rnd):
    """Perdigonada, el reguero de polvo de una perdigonada: de transparente (izquierda, la cola) a
    polvo (derecha, la cabeza)."""
    _soft(L)
    for i in range(10):
        u = i / 9
        L.over.circle(-0.85 + 1.4 * u, 0.04 * math.sin(TAU * (t + u)), 0.12 + 0.12 * u, (168, 138, 94), 0.08 + 0.4 * u, blur=0.08)


# Hojas de las mejoras (una fila en bucle), `upgrade_<id>.png`: las brumas se pintan sobre el
# suelo de la arena y las otras dos encima del pájaro (ver DuelRenderer).
UPGRADE_SHEETS = {
    "mist": [(mist_cloud, True)],
    "dark_mist": [(dark_mist_cloud, True)],
    "static": [(static_mark, True)],
    "lightning": [(lightning_cloak, True)],
}


# =============================================================================================
# HOJAS DE PARTÍCULA: una por habilidad (`skill_<id>.png`), todas con las mismas filas
# =============================================================================================

# Filas de toda hoja, en orden (el juego las lee de ParticleSheet, en DuelRenderer.kt). Las que una
# habilidad no usa quedan transparentes.
ROWS = (
    "projectile",  # 0: el proyectil en bucle (o el anillo de las pasivas 2, la carga de un área)
    "impact",      # 1: el impacto, una vez
    "status",      # 2: el estado que pone sobre el pájaro golpeado (ardiendo, enfriado...), en bucle
    "trail",       # 3: la estela o el tramo que se repite detrás (o a lo largo de un camino), en bucle
    "special",     # 4: su partícula propia: luz cargada, rebote, zona que deja en el suelo..., en bucle
    "channel",     # 5: la canalización: lo que se ve antes de lanzarla, en bucle
    "burst",       # 6: el estallido (la quemadura que se colapsa, el frío de la Nevada), una vez
    "status2",     # 7: el segundo estado (congelado, petrificado, hechizado...), en bucle
)
# Las filas que se ven una sola vez (de principio a fin); las demás van en bucle.
ONCE = {"impact", "burst"}

# Lo común a todas las habilidades de un elemento: el estado que pone, el estallido del fuego y el
# halo de los pájaros oscuros que suelta la oscuridad. Cada habilidad lleva su copia en su hoja.
ELEMENT_ROWS = {
    "fire": {"status": fire_status, "burst": fire_burst},
    "water": {"status": water_status},
    "darkness": {"status": darkness_status, "special": dark_bird_halo},
    "blood": {"status": blood_status},
}

# Lo propio de cada habilidad, por fila (la cuadrícula entera: 8 elementos × 8 alcances).
SKILL_ROWS = {
    # Fuego.
    "fire_embers": {},
    "fire_torch": {"projectile": torch_proj, "impact": torch_hit},
    "fire_burn": {"projectile": None, "impact": fireball_hit},  # proyectil de Forge (forge_sheet.py)
    "fire_tongues": {"projectile": tongue_proj, "impact": tongue_hit, "trail": tongue_trail},
    "fire_heat_laser": {"projectile": heat_laser_proj, "impact": heat_laser_hit, "trail": heat_beam_tile, "special": heat_zone},
    "fire_cone": {"projectile": flame_wall_front, "impact": tongue_hit, "trail": smoke_puff_proj},
    "fire_tower": {"projectile": tower_charge, "impact": tower_blast, "special": heat_replica_zone, "channel": fire_column},
    "fire_purgatory": {"projectile": purgatory_proj, "impact": purgatory_hit},
    # Aire.
    "air_tailwind": {},
    "air_zephyr": {"projectile": zephyr_proj, "impact": zephyr_hit},
    "air_gust": {"projectile": air_proj, "impact": air_hit},
    "air_blizzard": {"projectile": whirl_top_proj, "impact": air_hit},
    "air_gale": {"projectile": gale_proj, "impact": gale_hit},
    "air_cone": {"projectile": wind_leaf_proj, "impact": wind_hit, "trail": wind_current_tile, "special": wind_swirl},
    "air_cyclone": {"projectile": butterflies_whirl, "impact": butterflies_scatter},
    "air_tornado": {"projectile": tornado_proj, "impact": tornado_hit},
    # Agua.
    "water_drench": {},
    "water_healing": {"projectile": healing_proj, "impact": healing_hit, "status2": frozen_status},
    "water_slow": {"projectile": water_bolt_proj, "impact": water_shot_hit},
    "water_tide": {"projectile": tide_proj, "impact": tide_hit, "trail": tide_trail},
    "water_ice_needle": {"projectile": ice_needle_proj, "impact": ice_needle_hit},
    "water_cone": {"projectile": snowflake_proj, "impact": snow_hit, "trail": snow_grains, "special": frost_warning,
                   "burst": frost_burst, "status2": frozen_status},
    "water_glaciation": {"projectile": glaciation_charge, "impact": glaciation_blast, "status2": frozen_status},
    "water_frost_touch": {"projectile": frost_touch_proj, "impact": frost_touch_hit},
    # Tierra.
    "earth_shell": {},
    "earth_petrify": {"projectile": petrify_proj, "impact": petrify_hit},
    "earth_rock": {"projectile": roots_proj, "impact": roots_hit},
    "earth_stone": {"projectile": stone_proj, "impact": stone_hit},
    "earth_sand": {"projectile": sand_proj, "impact": sand_hit},
    "earth_cone": {"projectile": pebble_proj, "impact": gravel_hit, "trail": dust_streak},
    "earth_bugs": {"projectile": runes_ring, "impact": runes_rise, "status2": stone_status},
    "earth_meteor_shower": {"projectile": meteor_proj, "impact": meteor_hit},
    # Electricidad.
    "electric_charge": {},
    "air_static": {"projectile": static_aura_proj, "impact": static_hit, "special": static_rebound_proj},
    "electric_bolt": {"projectile": static_proj, "impact": static_hit},
    "electric_spark": {"projectile": spark_proj, "impact": spark_burst_hit},
    "air_megaspark": {"projectile": megaspark_proj, "impact": megaspark_hit, "special": spark_flash},
    "electric_cone": {"projectile": storm_flare_proj, "impact": spark_burst_hit, "trail": storm_bolt_tile},
    "electric_storm": {"projectile": storm_charge, "impact": storm_blast, "special": static_zone, "channel": falling_bolt},
    "air_chain_lightning": {"projectile": chain_proj, "impact": chain_hit, "trail": chain_bolt_tile},
    # Luz.
    "light_gleam": {},
    "light_sacred_aura": {"projectile": sacred_aura_proj, "impact": sacred_aura_hit},
    "light_glare": {"projectile": light_proj, "impact": light_hit, "special": glare_absorb},
    "light_flash": {"projectile": flash_star_proj, "impact": flash_collapse_hit, "special": flash_absorb, "channel": linger_rainbow},
    "light_spear": {"projectile": spear_proj, "impact": spear_hit, "trail": rainbow_beam_tile, "special": spear_absorb,
                    "channel": aim_laser_tile},
    "light_cone": {"projectile": sun_flare_proj, "impact": solar_hit, "trail": solar_wave_tile, "channel": solar_warn_tile},
    "light_judgment": {"projectile": judgment_charge, "impact": judgment_blast, "special": light_zone},
    "light_prism": {"projectile": prism_proj, "impact": prism_hit},
    # Oscuridad.
    "darkness_gloom": {},
    "darkness_drain": {"projectile": drain_proj, "impact": drain_hit},
    "darkness_shade": {"projectile": darkness_proj, "impact": darkness_hit},
    "darkness_orb": {"projectile": dark_orb_proj, "impact": dark_orb_hit},
    "darkness_nightmare": {"projectile": nightmare_proj, "impact": nightmare_hit, "status2": nightmare_glow},
    "darkness_cone": {"projectile": tendril_tip_proj, "impact": darkness_hit, "trail": tendril_tile},
    "darkness_shadows": {"projectile": shadows_charge, "impact": shadows_blast},
    "darkness_clone": {"projectile": clone_proj, "impact": clone_hit},
    # Sangre.
    "blood_thorns": {},
    "blood_bind": {"projectile": bind_proj, "impact": bind_hit},
    "blood_leech": {"projectile": blood_proj, "impact": blood_hit},
    "blood_fang": {"projectile": fang_proj, "impact": fang_hit},
    "blood_charm": {"projectile": charm_proj, "impact": charm_hit, "trail": charm_thread_tile, "status2": charm_status},
    "blood_cone": {"projectile": talons_proj, "impact": fang_hit, "trail": slash_tile, "channel": fang_mist},
    "blood_hemorrhage": {"projectile": hemorrhage_charge, "impact": hemorrhage_blast, "special": blood_zone},
    "blood_vampirism": {"projectile": vampirism_proj, "impact": vampirism_hit},
}

# Elemento de cada habilidad (las de electricidad que se llaman air_*: Estática, Megalochispa y
# Relámpago en cadena).
ELECTRIC_IDS = {"air_static", "air_megaspark", "air_chain_lightning"}


def element_of(skill_id):
    return "electric" if skill_id in ELECTRIC_IDS else skill_id.split("_")[0]


def rows_of(skill_id):
    """Las filas de la hoja de [skill_id]: lo de su elemento y, encima, lo suyo. {fila: función}."""
    rows = dict(ELEMENT_ROWS.get(element_of(skill_id), {}))
    rows.update(SKILL_ROWS[skill_id])
    return rows


# Hojas que en el duelo se dibujan mucho más grandes que un proyectil: los halos (columna 3,
# alrededor del pájaro), las de la columna 4 (su impacto cubre todo el círculo) y las especiales
# que ocupan sitio (purgatorio, prisma). Van a LARGE_FRAME para que no se vean pixeladas.
LARGE_SHEETS = {
    "mist", "dark_mist", "static", "lightning",
    "blood_cone",
    "earth_sand",
    "darkness_nightmare", "air_gale",
    "fire_torch", "water_healing", "air_zephyr", "earth_petrify", "darkness_drain", "light_sacred_aura", "air_static",
    "fire_tower", "water_glaciation", "air_tornado", "earth_bugs", "darkness_shadows", "light_judgment",
    "air_cyclone", "electric_storm",
    "fire_purgatory", "light_prism", "blood_vampirism", "blood_bind", "blood_hemorrhage",
}


def frame_for(sheet_id):
    """Lado del frame (px) de la hoja [sheet_id] (id de habilidad o de elemento)."""
    return LARGE_FRAME if sheet_id in LARGE_SHEETS else FRAME


def skill_sheet(skill_id, rows=None):
    """La hoja de [skill_id]: COLUMNS frames por fila y una fila por cada una de ROWS (las que no
    usa, transparentes). [rows] ({fila: función}) sustituye a las suyas (forge_sheet.py)."""
    rows = rows_of(skill_id) if rows is None else rows
    frame = frame_for(skill_id)
    img = Image.new("RGBA", (frame * COLUMNS, frame * len(ROWS)), (0, 0, 0, 0))
    for r, name in enumerate(ROWS):
        fn = rows.get(name)
        if fn is None:
            continue
        for i in range(COLUMNS):
            t = (i + 0.5) / COLUMNS if name in ONCE else i / COLUMNS
            img.alpha_composite(render(fn, t, seed=i * 7 + r, size=frame), (i * frame, r * frame))
    return img
