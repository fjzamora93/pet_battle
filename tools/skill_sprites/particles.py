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
LEAF = [(40, 90, 30), (80, 150, 50), (140, 200, 80), (210, 240, 150)]
TOXIC = [(70, 120, 20), (130, 200, 40), (200, 240, 90), (245, 255, 190)]
GAS = [(110, 70, 140), (150, 110, 180), (190, 160, 215)]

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


class Pen:
    """Capa de dibujo en unidades (-1..1). Cada forma se mezcla con alpha sobre lo anterior."""

    def __init__(self, n):
        self.n = n
        self.img = Image.new("RGBA", (n, n), (0, 0, 0, 0))

    def p(self, x, y):
        return ((x + 1) / 2 * self.n, (y + 1) / 2 * self.n)

    def u(self, v):
        return v / 2 * self.n

    def _layer(self, paint, blur):
        layer = Image.new("RGBA", (self.n, self.n), (0, 0, 0, 0))
        paint(ImageDraw.Draw(layer))
        if blur:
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
    """Láser de calor: haz con núcleo blanco, pulsos que avanzan y aire que tiembla alrededor."""
    th = 0.2 * (1 + 0.15 * math.sin(TAU * t))
    L.under.line([(-1.05, 0), (0.75, 0)], FIRE[0], th * 2.6, 0.55, blur=0.12)
    for side in (-1, 1):
        L.under.line(wave_path(-0.95, 0.6, side * 0.34, 0.05, t + (side > 0) * 0.5, freq=2.0), FIRE[2], 0.035, 0.5)
    L.body.line([(-1.05, 0), (0.72, 0)], FIRE[1], th)
    L.over.line([(-1.05, 0), (0.72, 0)], FIRE[3], th * 0.42)
    for k in range(3):
        x = -1 + 1.7 * ((t + k / 3) % 1)
        L.over.ellipse(x, 0, 0.12, th * 0.5, (255, 255, 255))
    L.under.glow(0.75, 0, 0.35, FIRE[2], 0.8)
    L.body.poly(star(0.75, 0, 0.3, 0.1, 4, t * math.pi / 2), FIRE[2])
    L.over.circle(0.75, 0, 0.1, (255, 255, 255))


def heat_laser_hit(L, t, rnd):
    """Láser de calor: punto al rojo que se funde en el suelo, ondas de calor y marca quemada."""
    rx = 0.22 + 0.4 * ease_out(t / 0.6)
    cool = clamp01((t - 0.3) / 0.7)
    col = mix(FIRE[2], FIRE[0], cool * 1.4) if cool < 0.7 else mix(FIRE[0], MAGMA[0], (cool - 0.7) / 0.3)
    L.under.glow(0, 0.35, rx * 1.6, FIRE[1], 0.7 * (1 - cool))
    L.body.ellipse(0, 0.35, rx, rx * 0.38, col)
    L.over.ellipse(0, 0.33, rx * 0.55 * (1 - cool), rx * 0.2 * (1 - cool), FIRE[3], 1 - cool)
    for k in range(3):
        x = -0.3 + 0.3 * k
        rise = 0.25 + 0.55 * t
        pts = [(x + 0.06 * math.sin(TAU * (t * 1.5 + s * 1.3 + k * 0.3)), 0.25 - s * rise) for s in [i / 10 for i in range(11)]]
        L.over.line(pts, FIRE[2] if t < 0.6 else SMOKE[2], 0.045, bump(t * 1.1) * 0.85)
    for k in range(4):
        if t > 0.5:
            break
        a = -math.pi / 2 + (k - 1.5) * 0.5
        d = 0.15 + 0.9 * t
        L.over.circle(d * math.cos(a), 0.3 + d * math.sin(a), 0.035, FIRE[3])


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


def tower_proj(L, t, rnd):
    """Torre de fuego: roca de magma con grietas incandescentes y estela de llamas."""
    for k, (sc, col) in enumerate([(1.0, FIRE[0]), (0.65, FIRE[1])]):
        tail = rot_pts(flame_pts(-0.05, 0, 0.36 * sc, 0.95 * sc + 0.1 * math.sin(TAU * t), t + k * 0.3), -math.pi / 2, -0.05, 0)
        L.under.poly(tail, col, 0.95)
    L.under.glow(0.2, 0, 0.55, FIRE[0], 0.6)
    rot = TAU * t / 2
    L.body.poly(rock_pts(0.2, 0, 0.4, rot, 11), MAGMA[1])
    L.body.poly(move(rock_pts(0.2, 0, 0.26, rot + 0.3, 12), -0.06, -0.07), MAGMA[2])
    for k in range(3):
        a = rot + TAU * k / 3
        L.over.line([(0.2, 0), (0.2 + 0.18 * math.cos(a), 0.18 * math.sin(a)),
                     (0.2 + 0.32 * math.cos(a + 0.4), 0.32 * math.sin(a + 0.4))], FIRE[2], 0.05)
    L.over.circle(0.2, 0, 0.07, FIRE[3])


def tower_hit(L, t, rnd):
    """Torre de fuego: se abre un círculo de magma y de él sube una columna de fuego alta."""
    base = 0.68
    L.under.ellipse(0, base, 0.65 * ease_out(t / 0.3), 0.17 * ease_out(t / 0.3), FIRE[0], 0.85 * (1 - max(0, t - 0.8) / 0.2))
    L.body.ellipse(0, base, 0.5 * ease_out(t / 0.3), 0.12 * ease_out(t / 0.3), MAGMA[1])
    L.over.ellipse(0, base, 0.32 * ease_out(t / 0.3), 0.07 * ease_out(t / 0.3), FIRE[2])
    hgt = 1.7 * (ease_out((t - 0.1) / 0.35) if t < 0.65 else 1 - ease_out((t - 0.65) / 0.35) * 0.85)
    if t >= 0.1 and hgt > 0.05:
        L.under.glow(0, base - hgt / 2, 0.5, FIRE[1], 0.5)
        for sc, col, layer in [(1.0, FIRE[0], L.body), (0.62, FIRE[1], L.over), (0.3, FIRE[3], L.over)]:
            w = 0.3 * sc
            right = [(w + 0.06 * sc * math.sin(TAU * (t * 2 + s * 2.2)), base - s * hgt) for s in [i / 12 for i in range(13)]]
            left = [(-w + 0.06 * sc * math.sin(TAU * (t * 2 + s * 2.2 + 0.5)), base - s * hgt) for s in [i / 12 for i in range(13)]]
            top = [(0.0, base - hgt - 0.22 * sc)]
            layer.poly(right + top + left[::-1], col)
    if t > 0.55:
        u = (t - 0.55) / 0.45
        for k in range(5):
            x = (-0.5 + 0.25 * k) * (0.5 + u)
            L.over.circle(x, -0.7 + 1.3 * u * u + 0.1 * (k % 2), 0.04, FIRE[2], 1 - u)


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
    """Capa de ralentizado (mojado): solo gotas que le caen por encima y se desvanecen al bajar."""
    for k, x in enumerate([-0.42, -0.12, 0.18, 0.46, -0.27, 0.32]):
        u = (t + k * 0.17) % 1
        y = -0.35 + 0.85 * u * u
        alpha = min(1.0, u / 0.15) * (1 - max(0, u - 0.7) / 0.3)
        L.over.poly(rot_pts(flame_pts(x, y, 0.08 + 0.015 * (k % 2), 0.18, 0), 0, x, y), WATER[1], alpha)
        L.over.ellipse(x - 0.02, y - 0.05, 0.025, 0.035, WATER[3], alpha)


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


def healing_proj(L, t, rnd):
    """Curación: anillo de agua sanadora alrededor del pájaro (centro libre), con burbujas y cruces que lo recorren."""
    r = 0.8
    wavy = [((r + 0.03 * math.sin(6 * a + TAU * t)) * math.cos(a), (r + 0.03 * math.sin(6 * a + TAU * t)) * math.sin(a))
            for a in [TAU * i / 60 for i in range(61)]]
    L.under.line(wavy, HEAL[1], 0.26, 0.35, blur=0.07)
    L.body.line(wavy, HEAL[1], 0.09, 0.9)
    L.over.line(wavy, HEAL[3], 0.025, 0.7)
    for k in range(6):
        a = TAU * (k / 6 + t / 6)
        x, y = (r + 0.02) * math.cos(a), (r + 0.02) * math.sin(a)
        L.body.circle(x, y, 0.07, HEAL[2])
        L.over.circle(x - 0.025, y - 0.025, 0.022, HEAL[3])
    for k in range(3):
        a = -TAU * (k / 3 + t / 3) + 0.5
        L.body.poly(plus_pts(r * math.cos(a), r * math.sin(a), 0.1, 0.035), HEAL[2])
        L.over.poly(plus_pts(r * math.cos(a), r * math.sin(a), 0.06, 0.016), HEAL[3])


def healing_hit(L, t, rnd):
    """Curación: aro que se abre en el suelo y burbujas y cruces que suben flotando."""
    ring = ease_out(t)
    L.under.glow(0, 0.1, 0.6, HEAL[1], 0.5 * bump(t))
    L.body.line(ellipse_pts(0, 0.55, 0.2 + 0.5 * ring, 0.06 + 0.1 * ring, n=30) + [(0.2 + 0.5 * ring, 0.55)], HEAL[1], 0.07, 1 - ring * 0.8)
    for k, (x, delay, plus) in enumerate([(-0.35, 0.0, True), (0.1, 0.1, False), (0.38, 0.05, True), (-0.1, 0.25, False), (0.25, 0.3, False)]):
        u = clamp01((t - delay) / 0.75)
        if u <= 0 or u >= 1:
            continue
        y = 0.5 - 1.2 * ease_out(u)
        xx = x + 0.07 * math.sin(TAU * u + k)
        if plus:
            L.body.poly(plus_pts(xx, y, 0.15, 0.05), HEAL[3], bump(u * 0.9 + 0.1))
        else:
            L.body.circle(xx, y, 0.08, HEAL[2], bump(u * 0.9 + 0.1))
            L.over.circle(xx - 0.025, y - 0.025, 0.025, HEAL[3])


def glaciation_proj(L, t, rnd):
    """Glaciación: copo de nieve que gira, con brillo pulsante y motas de hielo alrededor."""
    rot = t * math.pi / 3
    L.under.glow(0, 0, 0.9, ICE[1], 0.35 + 0.15 * math.sin(TAU * t))
    for i in range(6):
        a = rot + i * math.pi / 3
        x, y = 0.8 * math.cos(a), 0.8 * math.sin(a)
        L.body.line([(0, 0), (x, y)], ICE[1], 0.13)
        for s in (0.42, 0.62):
            bx, by = s * math.cos(a), s * math.sin(a)
            for sign in (-1, 1):
                b = a + sign * math.pi / 4
                L.body.line([(bx, by), (bx + 0.2 * math.cos(b), by + 0.2 * math.sin(b))], ICE[1], 0.08)
        L.over.line([(0.1 * math.cos(a), 0.1 * math.sin(a)), (0.75 * math.cos(a), 0.75 * math.sin(a))], ICE[3], 0.04)
    L.body.poly(star(0, 0, 0.22, 0.19, 6, rot), ICE[2])
    L.over.circle(0, 0, 0.08, ICE[3])


def glaciation_hit(L, t, rnd):
    """Glaciación: brotan del suelo cristales de hielo en abanico, con escarcha y destellos."""
    base = 0.62
    L.under.ellipse(0, base, 0.75 * ease_out(t / 0.4), 0.16, ICE[2], 0.7 * (1 - max(0, t - 0.8) / 0.2))
    spikes = [(-0.55, 0.45, 0.1), (-0.25, 0.75, 0.0), (0.05, 1.05, 0.05), (0.32, 0.8, 0.12), (0.58, 0.5, 0.18)]
    for k, (ang, ln, delay) in enumerate(spikes):
        g = ease_out((t - delay) / 0.45)
        if g <= 0:
            continue
        L_ = ln * g
        w = 0.13
        a = -math.pi / 2 + ang
        dx, dy = math.cos(a), math.sin(a)
        nx, ny = -dy, dx
        bx = 0.6 * ang
        tip = (bx + dx * L_, base + dy * L_)
        pts = [(bx + nx * w, base + ny * w), (bx + nx * w + dx * L_ * 0.8, base + ny * w + dy * L_ * 0.8), tip,
               (bx - nx * w + dx * L_ * 0.8, base - ny * w + dy * L_ * 0.8), (bx - nx * w, base - ny * w)]
        L.body.poly(pts, ICE[1])
        L.over.poly([pts[0], pts[1], tip, (bx + dx * L_ * 0.75, base + dy * L_ * 0.75), (bx, base)], ICE[2])
    if t > 0.5:
        u = (t - 0.5) / 0.5
        for k, (x, y) in enumerate([(-0.3, -0.2), (0.25, -0.4), (0.45, 0.0)]):
            L.over.poly(star(x, y, 0.13 * bump(u + k * 0.15), 0.03, 4), ICE[3])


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

def earth_proj(L, t, rnd):
    """Básica: terrón de barro con una mata de hierba, dando tumbos."""
    rot = TAU * t / 2
    for k in range(2):
        u = (t + k / 2) % 1
        L.under.circle(-0.45 - 0.45 * u, 0.15 * (1 if k else -1), 0.12 * (1 - u) + 0.04, DIRT[3], 0.7 * (1 - u))
    L.body.poly(rock_pts(0.15, 0, 0.42, rot, 3, n=10), DIRT[1])
    L.over.poly(move(rock_pts(0.15, 0, 0.26, rot + 0.5, 4, n=9), -0.06, -0.08), DIRT[2])
    for k in range(3):
        a = rot + TAU * k / 3 + 0.8
        L.over.circle(0.15 + 0.22 * math.cos(a), 0.22 * math.sin(a), 0.05, DIRT[0])
    gx, gy = 0.15 + 0.38 * math.cos(rot - math.pi / 2), 0.38 * math.sin(rot - math.pi / 2)
    for k in (-1, 0, 1):
        a = rot - math.pi / 2 + k * 0.35
        L.body.line([(gx, gy), (gx + 0.2 * math.cos(a), gy + 0.2 * math.sin(a))], LEAF[2], 0.05)


def earth_hit(L, t, rnd):
    """Básica: el terrón revienta en grumos de tierra y una nube de polvo."""
    L.under.circle(0, 0.1, 0.3 + 0.35 * ease_out(t), DIRT[3], 0.6 * (1 - t))
    for k in range(6):
        a = -math.pi / 2 + (k - 2.5) * 0.55
        v = 0.9 + 0.2 * (k % 2)
        x = math.cos(a) * v * t
        y = 0.1 + math.sin(a) * v * t + 1.3 * t * t
        L.body.poly(rock_pts(x, y, 0.1 * (1 - 0.4 * t), t * 4 + k, k, n=6), DIRT[1 + k % 2], 1 - max(0, t - 0.75) / 0.25)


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


def roots_proj(L, t, rnd):
    """Enraizar: raíz que serpentea hacia delante, con espinas y hojas que se mecen."""
    n = 18
    pts = [(-1.0 + 1.75 * i / n, 0.16 * math.sin(TAU * (t - i / n * 1.2)) * (0.4 + 0.6 * i / n)) for i in range(n + 1)]
    L.body.taper(pts, DIRT[1], 0.2, 0.05)
    L.over.taper([(x, y - 0.03) for x, y in pts[:-3]], DIRT[2], 0.07, 0.02)
    for i in (4, 8, 12, 15):
        x, y = pts[i]
        side = -1 if i % 8 == 0 else 1
        L.body.poly([(x - 0.05, y), (x + 0.05, y), (x + 0.03, y + side * 0.17)], DIRT[0])
    for i, side in ((6, -1), (11, 1), (14, -1)):
        x, y = pts[i]
        sway = 0.35 * math.sin(TAU * t + i)
        a = -math.pi / 2 * side + sway - 0.5
        lx, ly = x + 0.17 * math.cos(a), y + 0.17 * math.sin(a)
        L.body.poly(ellipse_pts(lx, ly, 0.14, 0.065, a, n=14), LEAF[1])
        L.over.line([(x, y), (lx + 0.08 * math.cos(a), ly + 0.08 * math.sin(a))], LEAF[3], 0.02)


def roots_hit(L, t, rnd):
    """Enraizar: del suelo brotan raíces que se curvan hacia dentro y forman una jaula."""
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


def schematic_bug(L, cx, cy, size, rot, ph, alpha=1.0):
    """Bicho esquemático, como el icono bug_report de Material: una silueta de un solo color
    (cuerpo ovalado, cabeza, dos antenas y tres patas por lado) con dos franjas recortadas en el
    cuerpo. Mira hacia [rot] (0 = arriba); las patas se mueven con la fase [ph]."""
    s = size
    col = TOXIC[1]

    def tr(pts):
        return move(rot_pts(pts, rot), cx, cy)

    for k, y in enumerate((-0.1, 0.14, 0.38)):
        swing = 0.08 * math.sin(TAU * ph + k * 2.1)
        for side in (-1, 1):
            tilt = (k - 1) * 0.16
            L.body.line(tr([(side * 0.25 * s, y * s), (side * 0.6 * s, (y + tilt + side * swing) * s)]), col, 0.11 * s, alpha)
    for side in (-1, 1):
        L.body.line(tr([(side * 0.08 * s, -0.48 * s), (side * 0.26 * s, -0.74 * s)]), col, 0.09 * s, alpha)
    L.body.poly(tr(ellipse_pts(0, -0.4 * s, 0.22 * s, 0.17 * s, n=20)), col, alpha)
    L.body.poly(tr(ellipse_pts(0, 0.12 * s, 0.33 * s, 0.44 * s, n=28)), col, alpha)
    for y in (0.02, 0.26):
        L.over.line(tr([(-0.17 * s, y * s), (0.17 * s, y * s)]), TOXIC[0], 0.09 * s, alpha)
    L.over.poly(tr(ellipse_pts(-0.13 * s, -0.42 * s, 0.06 * s, 0.05 * s, n=12)), TOXIC[3], 0.9 * alpha)


def bug_proj(L, t, rnd):
    """Bicho: un enjambre de tres bichos esquemáticos que avanza, cada uno a su compás."""
    for k, (x, y, s) in enumerate([(0.45, 0.0, 0.58), (-0.42, -0.5, 0.46), (-0.42, 0.5, 0.46)]):
        bob = 0.06 * math.sin(TAU * (t + k / 3))
        schematic_bug(L, x, y + bob, s, math.pi / 2 + 0.12 * math.sin(TAU * (t + k / 3)), t * 2 + k / 3)


def bug_hit(L, t, rnd):
    """Bicho: de un agujero salen varios bichos corriendo y, uno tras otro, revientan."""
    hole = clamp01(1 - (t - 0.7) / 0.3)
    L.under.ellipse(0, 0.05, 0.22, 0.1, DIRT[0], 0.8 * hole)
    bugs = [(-2.4, 0.45), (-0.7, 0.55), (0.9, 0.62), (2.5, 0.75)]  # (ángulo de salida, cuándo revienta)
    for k, (a, pop) in enumerate(bugs):
        run = ease_out(min(t, pop) / pop)
        d = 0.12 + 0.55 * run
        x, y = d * math.sin(a), 0.05 - d * math.cos(a) * 0.8
        if t < pop:
            schematic_bug(L, x, y, 0.3 + 0.16 * run, a, t * 4 + k)
            continue
        u = clamp01((t - pop) / 0.3)
        L.under.glow(x, y, 0.3, TOXIC[2], 0.7 * (1 - u))
        L.body.poly(star(x, y, 0.1 + 0.22 * ease_out(u), 0.05 + 0.08 * u, 7, k), TOXIC[2], 1 - u * 0.5)
        L.over.poly(star(x, y, 0.06 + 0.12 * ease_out(u), 0.03 + 0.04 * u, 7, k + 0.2), TOXIC[3], 1 - u * 0.5)
        for j in range(4):
            b = TAU * j / 4 + k
            dd = 0.08 + 0.25 * u
            L.body.circle(x + dd * math.cos(b), y + dd * math.sin(b) + 0.1 * u * u, 0.035, GAS[j % 3], 1 - u)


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


def nightmare_proj(L, t, rnd):
    """Pesadilla: un murciélago que bate las alas, con estela de humo violeta."""
    span = 0.5 + 0.5 * math.cos(TAU * t)
    for k in range(2):
        u = (t + k / 2) % 1
        L.under.circle(-0.55 - 0.35 * u, 0.1 * (k - 0.5), 0.1 * (1 - u) + 0.04, DARK[2], 0.6 * (1 - u))
    L.under.glow(0, 0, 0.6, DARK[2], 0.45)
    bat(L, 0.1, 0, 1.05, span)


def nightmare_hit(L, t, rnd):
    """Pesadilla: el murciélago se deshace en humo y salen murcielaguitos en todas direcciones."""
    L.under.circle(0, 0, 0.25 + 0.35 * ease_out(t), DARK[1], 0.6 * (1 - t))
    for k in range(4):
        a = TAU * k / 4 + 0.6
        d = 0.15 + 0.65 * ease_out(t)
        span = 0.5 + 0.5 * math.cos(TAU * (t * 3 + k * 0.25))
        bat(L, d * math.cos(a), d * math.sin(a) - 0.2 * t, 0.4, span, 1 - max(0, t - 0.75) / 0.25)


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


def shadows_proj(L, t, rnd):
    """Tinieblas: charco de oscuridad (la zona) que se arremolina, con ojos que parpadean."""
    L.under.circle(0, 0, 0.88, DARK[0], 0.55, blur=0.08)
    L.under.circle(0, 0, 0.62, DARK[1], 0.45, blur=0.06)
    for k in range(3):
        a0 = TAU * (t / 3 + k / 3)
        arc = [((0.25 + 0.5 * u) * math.cos(a0 + u * 2.4), (0.25 + 0.5 * u) * math.sin(a0 + u * 2.4)) for u in [i / 14 for i in range(15)]]
        L.over.line(arc, DARK[2], 0.04, 0.8)
    for k, (x, y) in enumerate([(-0.35, -0.2), (0.3, 0.25)]):
        open_ = abs(math.sin(math.pi * ((t + k * 0.5) % 1)))
        for dx in (-0.07, 0.07):
            L.over.ellipse(x + dx, y, 0.045, 0.04 * open_ + 0.005, (255, 90, 200))


def shadows_hit(L, t, rnd):
    """Tinieblas: la niebla oscura se extiende desde el punto y se disipa."""
    r = 0.25 + 0.65 * ease_out(t)
    for k in range(9):
        a = TAU * k / 9 + t
        L.under.circle(r * 0.8 * math.cos(a), r * 0.8 * math.sin(a), 0.2 + 0.1 * t, DARK[1], 0.7 * (1 - t))
    L.body.circle(0, 0, 0.3 * (1 - t) + 0.05, DARK[0], 1 - t * 0.5)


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


def spear_proj(L, t, rnd):
    """Lanza de luz: lanza dorada con punta de cristal y estela de chispas."""
    L.under.line([(-0.95, 0), (0.9, 0)], LIGHT[1], 0.3, 0.45, blur=0.08)
    L.body.line([(-0.85, 0), (0.35, 0)], LIGHT[0], 0.09)
    L.over.line([(-0.8, -0.015), (0.35, -0.015)], LIGHT[2], 0.03)
    L.body.poly([(0.28, 0), (0.45, -0.17), (0.95, 0), (0.45, 0.17)], LIGHT[1])
    L.over.poly([(0.33, 0), (0.45, -0.13), (0.9, 0)], LIGHT[3])
    L.body.poly([(0.22, -0.16), (0.32, 0), (0.22, 0.16), (0.16, 0)], LIGHT[0])
    for k in range(4):
        u = (t + k / 4) % 1
        L.over.poly(star(-0.85 - 0.12 * u, (0.22 if k % 2 else -0.22) * (0.4 + u), 0.07 * (1 - u) + 0.02, 0.02, 4), LIGHT[2], 1 - u)


def spear_hit(L, t, rnd):
    """Lanza de luz: cae un pilar de luz sobre el punto y deja un anillo en el suelo."""
    base = 0.45
    pillar = bump(t / 0.7) if t < 0.7 else 0
    if pillar > 0:
        L.under.poly([(-0.25 * pillar, -1.0), (0.25 * pillar, -1.0), (0.18 * pillar, base), (-0.18 * pillar, base)], LIGHT[1], 0.7, blur=0.03)
        L.over.poly([(-0.08 * pillar, -1.0), (0.08 * pillar, -1.0), (0.06 * pillar, base), (-0.06 * pillar, base)], LIGHT[3], 0.9)
    ring = ease_out(t)
    L.body.line(ellipse_pts(0, base, 0.2 + 0.55 * ring, 0.06 + 0.12 * ring, n=30) + [(0.2 + 0.55 * ring, base)], LIGHT[1], 0.05, 1 - ring * 0.7)
    for k in range(4):
        a = -math.pi / 2 + (k - 1.5) * 0.6
        d = 0.15 + 0.6 * t
        L.over.poly(star(d * math.cos(a), base + d * math.sin(a), 0.08, 0.02, 4), LIGHT[2], 1 - t)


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


def judgment_proj(L, t, rnd):
    """Juicio: sello de luz (la zona): doble círculo con una estrella de seis puntas que gira."""
    L.under.circle(0, 0, 0.88, LIGHT[1], 0.25, blur=0.06)
    for r, w in ((0.85, 0.05), (0.7, 0.03)):
        L.body.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], LIGHT[0], w)
        L.over.line(ellipse_pts(0, 0, r, r, n=48) + [(r, 0)], LIGHT[2], w * 0.4)
    rot = TAU * t / 6
    pts = [(0.68 * math.cos(rot + TAU * i / 6), 0.68 * math.sin(rot + TAU * i / 6)) for i in range(6)]
    for tri in (pts[0::2], pts[1::2]):
        L.over.line(tri + [tri[0]], LIGHT[1], 0.035)
    for k in range(6):
        a = -rot + TAU * k / 6
        L.over.circle(0.78 * math.cos(a), 0.78 * math.sin(a), 0.035, LIGHT[3])


def judgment_hit(L, t, rnd):
    """Juicio: columna de luz que baja sobre el punto, con anillos que se abren."""
    w = 0.35 * bump(t)
    L.under.poly([(-w, -1.0), (w, -1.0), (w * 0.8, 0.4), (-w * 0.8, 0.4)], LIGHT[1], 0.6, blur=0.04)
    L.over.poly([(-w * 0.35, -1.0), (w * 0.35, -1.0), (w * 0.3, 0.4), (-w * 0.3, 0.4)], LIGHT[3], 0.9)
    for k in range(2):
        u = clamp01(t * 1.3 - k * 0.3)
        L.body.line(ellipse_pts(0, 0.4, 0.15 + 0.6 * u, 0.05 + 0.13 * u, n=30) + [(0.15 + 0.6 * u, 0.4)], LIGHT[1], 0.05, 1 - u)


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
    """Capa de sangre (le están robando vida): gotitas que caen alrededor del pájaro."""
    for k, x in enumerate((-0.4, -0.1, 0.2, 0.45)):
        u = (t + k / 4) % 1
        y = -0.3 + 0.8 * u
        L.body.poly(drop_pts(x, y, 0.1, -math.pi / 2), BLOOD[1 + k % 2], bump(u))
        L.over.circle(x - 0.03, y - 0.03, 0.025, BLOOD[3], bump(u))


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


def dart_proj(L, t, rnd):
    """Dardo de sangre: dardo largo y fino con una estela que gotea."""
    L.under.line([(-0.9, 0), (0.6, 0)], BLOOD[2], 0.2, 0.4, blur=0.08)
    L.body.line([(-0.7, 0), (0.45, 0)], BLOOD[1], 0.07)
    L.body.poly([(0.35, -0.12), (0.92, 0), (0.35, 0.12)], BLOOD[2])
    for side in (-1, 1):
        L.body.poly([(-0.75, 0), (-0.55, side * 0.03), (-0.68, side * 0.2)], BLOOD[0])
    for k in range(3):
        u = (t + k / 3) % 1
        L.body.poly(drop_pts(-0.3 - 0.5 * u, 0.08 + 0.3 * u, 0.04, math.pi / 2), BLOOD[1], 1 - u)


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


def hemorrhage_proj(L, t, rnd):
    """Hemorragia: charco de sangre (la zona) que se arremolina."""
    L.under.circle(0, 0, 0.85, BLOOD[0], 0.5, blur=0.08)
    L.under.circle(0, 0, 0.6, BLOOD[1], 0.45, blur=0.06)
    for k in range(3):
        a0 = TAU * (t / 3 + k / 3)
        arc = [((0.2 + 0.5 * u) * math.cos(a0 + u * 2.2), (0.2 + 0.5 * u) * math.sin(a0 + u * 2.2)) for u in [i / 14 for i in range(15)]]
        L.over.line(arc, BLOOD[2], 0.05, 0.8)
    for k in range(3):
        u = (t + k / 3) % 1
        a = TAU * k / 3 + 0.7
        L.over.circle(0.45 * math.cos(a), 0.45 * math.sin(a), 0.05 * bump(u) + 0.01, BLOOD[3], bump(u))


def hemorrhage_hit(L, t, rnd):
    """Hemorragia: la sangre salpica desde el punto y se extiende."""
    r = 0.25 + 0.6 * ease_out(t)
    for k in range(10):
        a = TAU * k / 10 + 0.2
        L.body.poly(drop_pts(r * math.cos(a), r * math.sin(a), 0.1 * (1 - t) + 0.03, a), BLOOD[1 + k % 2], 1 - max(0, t - 0.6) / 0.4)
    L.under.circle(0, 0, r * 0.8, BLOOD[0], 0.6 * (1 - t))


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
ABSORB_SHEETS = {
    "light_glare": [(glare_absorb, True)],
    "light_flash": [(flash_absorb, True)],
    "light_spear": [(spear_absorb, True)],
}


ELEMENT_SHEETS = {
    "fire": [(fire_proj, True), (fire_hit, False), (fire_status, True)],
    "water": [(water_proj, True), (water_hit, False), (water_status, True)],
    "air": [(air_proj, True), (air_hit, False), (air_status, True)],
    "earth": [(earth_proj, True), (earth_hit, False), (earth_status, True)],
    "blood": [(blood_proj, True), (blood_hit, False), (blood_status, True)],
    "darkness": [(darkness_proj, True), (darkness_hit, False), (darkness_status, True)],
    "light": [(light_proj, True), (light_hit, False), (light_status, True)],
    # Electricidad: el proyectil y el impacto de la electricidad estática y su capa de electrocutado.
    "electric": [(static_proj, True), (static_hit, False), (electric_status, True)],
}

SKILL_SHEETS = {
    "fire_fireball": [(None, True), (fireball_hit, False)],  # proyectil de Forge (forge_sheet.py)
    "fire_heat_laser": [(heat_laser_proj, True), (heat_laser_hit, False)],
    "fire_torch": [(torch_proj, True), (torch_hit, False)],
    "fire_tower": [(tower_proj, True), (tower_hit, False)],
    "water_shot": [(water_shot_proj, True), (water_shot_hit, False)],
    "water_ice_needle": [(ice_needle_proj, True), (ice_needle_hit, False)],
    "water_healing": [(healing_proj, True), (healing_hit, False)],
    "water_glaciation": [(glaciation_proj, True), (glaciation_hit, False)],
    # Electricidad estática es un halo (columna 3): su fila 0 es un anillo alrededor del pájaro.
    "air_static": [(static_aura_proj, True), (static_hit, False)],
    "air_megaspark": [(megaspark_proj, True), (megaspark_hit, False)],
    "air_zephyr": [(zephyr_proj, True), (zephyr_hit, False)],
    "air_tornado": [(tornado_proj, True), (tornado_hit, False)],
    "earth_stone": [(stone_proj, True), (stone_hit, False)],
    "earth_roots": [(roots_proj, True), (roots_hit, False)],
    "earth_petrify": [(petrify_proj, True), (petrify_hit, False)],
    "earth_bugs": [(bug_proj, True), (bug_hit, False)],
    # Especiales (columna 5).
    "fire_purgatory": [(purgatory_proj, True), (purgatory_hit, False)],
    "water_frost_touch": [(frost_touch_proj, True), (frost_touch_hit, False)],
    "earth_meteor_shower": [(meteor_proj, True), (meteor_hit, False)],
    "air_chain_lightning": [(chain_proj, True), (chain_hit, False)],
    # Oscuridad y luz. En el duelo, la fila 0 de los halos (drenar, aura sagrada), las zonas
    # (tinieblas, juicio) y el prisma se dibuja alrededor del pájaro o sobre la zona, así que
    # dejan el centro libre.
    # Sangre. Amarre (halo) y Hemorragia (zona) dejan el centro libre, como los demás halos y zonas.
    "blood_fang": [(fang_proj, True), (blood_hit, False)],
    "blood_dart": [(dart_proj, True), (blood_hit, False)],
    "blood_bind": [(bind_proj, True), (bind_hit, False)],
    "blood_hemorrhage": [(hemorrhage_proj, True), (hemorrhage_hit, False)],
    "blood_vampirism": [(vampirism_proj, True), (vampirism_hit, False)],
    "darkness_orb": [(dark_orb_proj, True), (dark_orb_hit, False)],
    "darkness_nightmare": [(nightmare_proj, True), (nightmare_hit, False)],
    "darkness_drain": [(drain_proj, True), (drain_hit, False)],
    "darkness_shadows": [(shadows_proj, True), (shadows_hit, False)],
    "darkness_clone": [(clone_proj, True), (clone_hit, False)],
    "light_flash": [(flash_proj, True), (flash_hit, False)],
    "light_spear": [(spear_proj, True), (spear_hit, False)],
    "light_sacred_aura": [(sacred_aura_proj, True), (sacred_aura_hit, False)],
    "light_judgment": [(judgment_proj, True), (judgment_hit, False)],
    "light_prism": [(prism_proj, True), (prism_hit, False)],
}

# Hojas que en el duelo se dibujan mucho más grandes que un proyectil: los halos (columna 3,
# alrededor del pájaro), las de la columna 4 (su impacto cubre todo el círculo) y las especiales
# que ocupan sitio (purgatorio, prisma). Van a LARGE_FRAME para que no se vean pixeladas.
LARGE_SHEETS = {
    "fire_torch", "water_healing", "air_zephyr", "earth_petrify", "darkness_drain", "light_sacred_aura", "air_static",
    "fire_tower", "water_glaciation", "air_tornado", "earth_bugs", "darkness_shadows", "light_judgment",
    "fire_purgatory", "light_prism", "blood_vampirism", "blood_bind", "blood_hemorrhage",
}


def frame_for(sheet_id):
    """Lado del frame (px) de la hoja [sheet_id] (id de habilidad o de elemento)."""
    return LARGE_FRAME if sheet_id in LARGE_SHEETS else FRAME
