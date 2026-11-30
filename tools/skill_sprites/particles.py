#!/usr/bin/env python3
"""Animaciones de las hojas de partícula: las 16 habilidades y las 4 básicas de elemento.

Cada hoja tiene COLUMNS frames de FRAME px por fila:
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

FRAME = 64     # px de cada frame en la hoja
COLUMNS = 6    # frames por fila (el juego lo lee de SkillSheet.COLUMNS / ParticleSheet.COLUMNS)
SS = 6         # sobremuestreo
OUTLINE = (58, 36, 22)
OUTLINE_PX = 2  # grosor del contorno en la hoja final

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
    ring = ImageChops.subtract(alpha.filter(ImageFilter.MaxFilter(2 * OUTLINE_PX + 1)), inside)
    edge = Image.new("RGBA", (size, size), OUTLINE + (0,))
    edge.putalpha(ring)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for img in (under, edge, body, over):
        out.alpha_composite(img)
    if layers.alpha < 1:
        out.putalpha(out.getchannel("A").point(lambda v: int(v * layers.alpha)))
    return out


def sheet(rows):
    """Monta la hoja: [rows] es una lista de (función, en_bucle)."""
    img = Image.new("RGBA", (FRAME * COLUMNS, FRAME * len(rows)), (0, 0, 0, 0))
    for r, (fn, loop) in enumerate(rows):
        for i in range(COLUMNS):
            t = i / COLUMNS if loop else (i + 0.5) / COLUMNS
            img.alpha_composite(render(fn, t, seed=i * 7 + r), (i * FRAME, r * FRAME))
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
    """Capa de quemado: tres llamas que tiemblan sobre el enemigo (arriba, como la original)."""
    for k, (x, h) in enumerate([(-0.38, 0.45), (0.0, 0.62), (0.38, 0.45)]):
        hh = h * (0.88 + 0.12 * math.sin(TAU * (t + k * 0.33)))
        for sc, col, layer in [(1.0, FIRE[0], L.body), (0.65, FIRE[2], L.over), (0.32, FIRE[3], L.over)]:
            layer.poly(flame_pts(x, -0.38, 0.2 * sc, hh * sc + 0.02, t + k * 0.3), col)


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
    """Antorcha: aro de fuego (el que envuelve al pájaro) con lenguas finas que suben y giran."""
    rot = TAU * t / 8
    r = 0.5
    L.under.line(ellipse_pts(0, 0, r, r, n=40) + [(r, 0)], FIRE[1], 0.4, 0.55, blur=0.1)
    # Lenguas de fuego que salen del aro; las de arriba más altas, como si el calor subiera.
    for k in range(8):
        a = rot + TAU * k / 8
        up = 0.5 + 0.5 * max(0.0, -math.sin(a))
        h = (0.22 + 0.22 * up) * (0.85 + 0.15 * math.sin(TAU * (t * 2 + k * 0.37)))
        f = flame_pts(0, -r + 0.02, 0.09, h, t * 2 + k * 0.3, lean=-0.25 * math.cos(a))
        L.body.poly(rot_pts(f, a + math.pi / 2), FIRE[1])
        L.over.poly(rot_pts(flame_pts(0, -r, 0.045, h * 0.6, t * 2 + k * 0.3), a + math.pi / 2), FIRE[2])
    ring = ellipse_pts(0, 0, r, r, n=40) + [(r, 0)]
    L.body.line(ring, FIRE[0], 0.17)
    L.over.line(ring, FIRE[2], 0.07)
    # Chispas que recorren el aro en sentido contrario.
    for k in range(3):
        a = -TAU * (t / 3 + k / 3)
        L.over.circle(r * math.cos(a), r * math.sin(a), 0.045, FIRE[3])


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
    """Capa de ralentizado: gotas que caen sobre un charco que se ondula."""
    L.body.ellipse(0, 0.52, 0.6, 0.1, WATER[1])
    L.over.ellipse(-0.1, 0.5, 0.35, 0.04, WATER[2])
    ring = (t * 2) % 1
    L.over.line(ellipse_pts(0.15, 0.52, 0.12 + 0.3 * ring, 0.03 + 0.06 * ring, n=24) + [(0.27 + 0.3 * ring, 0.52)], WATER[3], 0.03, 1 - ring)
    for k, x in enumerate([-0.42, -0.1, 0.25, 0.5]):
        u = (t + k * 0.27) % 1
        y = -0.2 + 0.65 * u * u
        L.body.poly(rot_pts(flame_pts(x, y, 0.06, 0.12, 0), 0, x, y), WATER[2], 1 - max(0, u - 0.85) / 0.15)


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
    """Curación: burbuja con una cruz dentro y tres burbujitas que la orbitan."""
    pulse = 1 + 0.06 * math.sin(TAU * t)
    L.under.glow(0, 0, 0.85, HEAL[1], 0.5)
    L.body.circle(0, 0, 0.5 * pulse, HEAL[1], 0.92)
    L.over.circle(0, 0, 0.4 * pulse, HEAL[2], 0.45)
    L.over.poly(plus_pts(0, 0, 0.27 * pulse, 0.09), HEAL[3])
    L.over.ellipse(-0.2, -0.26, 0.12, 0.06, HEAL[3], 0.9)
    for k in range(3):
        a = TAU * (t / 3 + k / 3)
        x, y = 0.72 * math.cos(a), 0.55 * math.sin(a)
        L.body.circle(x, y, 0.09, HEAL[2])
        L.over.circle(x - 0.03, y - 0.03, 0.03, HEAL[3])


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
    """Megalochispa: rayo azul largo y ramificado con una cabeza de plasma."""
    pts = bolt(-1.0, 0, 0.7, 0, 8, 0.32, rnd)
    L.under.line(pts, VOLT[1], 0.36, 0.5, blur=0.1)
    L.over.line(pts, VOLT[1], 0.14)
    L.over.line(pts, VOLT[3], 0.05)
    i = rnd.randint(2, 5)
    bx, by = pts[i]
    br = bolt(bx, by, bx + 0.35, by + rnd.choice((-1, 1)) * 0.4, 3, 0.1, rnd)
    L.over.line(br, VOLT[1], 0.07)
    L.over.line(br, VOLT[3], 0.025)
    L.under.glow(0.7, 0, 0.4, VOLT[2], 0.8)
    L.body.circle(0.7, 0, 0.18 + 0.03 * math.sin(TAU * t), VOLT[2])
    L.over.circle(0.7, 0, 0.1, VOLT[3])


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
    """Céfiro: tres corrientes de viento que acaban en rizo, con hojas dando vueltas."""
    for k, y in enumerate([-0.38, 0.0, 0.38]):
        ph = t + k * 0.33
        path = [(-0.95 + 1.2 * u, y + 0.08 * math.sin(TAU * (ph + u))) for u in [i / 14 for i in range(15)]]
        ex, ey = path[-1]
        curl = [(ex + 0.16 * math.sin(a), ey - 0.16 + 0.16 * math.cos(a)) for a in [math.pi * i / 10 for i in range(11)]]
        L.body.line(path + curl, WIND[1], 0.09)
        L.over.line(path[5:] + curl[:5], WIND[3], 0.03)
    for k in range(2):
        u = (t + k * 0.5) % 1
        x, y = 0.6 - 1.3 * u, (-0.2 if k else 0.22) + 0.15 * math.sin(TAU * u)
        leaf = ellipse_pts(x, y, 0.13, 0.06, TAU * u * (1 if k else -1), n=16)
        L.body.poly(leaf, LEAF[2])
        L.over.line([(x - 0.08 * math.cos(TAU * u), y - 0.08 * math.sin(TAU * u)), (x + 0.08 * math.cos(TAU * u), y + 0.08 * math.sin(TAU * u))], LEAF[0], 0.02)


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
    """Petrificación: orbe de granito con un aura grisácea y tres esquirlas en órbita."""
    L.under.glow(0, 0, 0.85, (190, 170, 230), 0.45 + 0.15 * math.sin(TAU * t))
    orbit = []
    for k in range(3):
        a = TAU * (t / 3 + k / 3)
        orbit.append((0.7 * math.cos(a), 0.3 * math.sin(a), math.sin(a) > 0, a))
    for x, y, front, a in orbit:
        if not front:
            L.body.poly(rot_pts([(x - 0.12, y), (x, y - 0.08), (x + 0.12, y), (x, y + 0.08)], a, x, y), GRANITE[1])
    L.body.circle(0, 0, 0.42, GRANITE[1])
    L.over.circle(-0.08, -0.1, 0.28, GRANITE[2])
    L.over.line([(0.05, -0.4), (0.0, -0.15), (0.12, 0.05), (0.02, 0.3)], GRANITE[0], 0.04)
    L.over.line([(0.0, -0.15), (-0.2, -0.05)], GRANITE[0], 0.03)
    L.over.poly(star(-0.2, -0.22, 0.12 * (0.6 + 0.4 * math.sin(TAU * t)), 0.03, 4), GRANITE[3])
    for x, y, front, a in orbit:
        if front:
            L.body.poly(rot_pts([(x - 0.14, y), (x, y - 0.09), (x + 0.14, y), (x, y + 0.09)], a, x, y), GRANITE[2])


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


def bug_proj(L, t, rnd):
    """Bicho: escarabajo que bate las alas y cabecea, con dos bichitos siguiéndole."""
    bob = 0.06 * math.sin(TAU * t + 0.6)
    flap = math.sin(TAU * t * 2)
    for k in range(2):
        ph = t + k * 0.5
        x, y = -0.7 + 0.1 * k + 0.06 * math.cos(TAU * ph), (0.45 if k else -0.45) + 0.08 * math.sin(TAU * ph)
        L.over.ellipse(x, y - 0.07, 0.07, 0.04 + 0.03 * abs(math.sin(TAU * ph * 2)), (230, 245, 255), 0.85)
        L.body.circle(x, y, 0.07, TOXIC[0])
    y0 = bob
    for sign in (-1, 1):
        for k in range(3):
            x = -0.2 + k * 0.2
            L.body.line([(x, y0 + 0.15), (x + 0.06, y0 + 0.36 + 0.04 * math.sin(TAU * t * 2 + k))], DIRT[0], 0.05)
    L.under.ellipse(-0.12, y0 - 0.35 - 0.12 * flap, 0.34, 0.14 + 0.06 * flap, (225, 240, 255), 0.75)
    L.body.ellipse(0.0, y0, 0.45, 0.3, TOXIC[1])
    L.over.ellipse(-0.08, y0 - 0.1, 0.25, 0.12, TOXIC[2])
    L.over.line([(-0.42, y0), (0.4, y0)], TOXIC[0], 0.03)
    for k in range(3):
        L.over.circle(-0.25 + k * 0.17, y0 + 0.12 - 0.05 * (k % 2), 0.035, TOXIC[3])
    L.body.circle(0.5, y0 - 0.02, 0.17, DIRT[0])
    L.over.circle(0.56, y0 - 0.06, 0.05, (255, 255, 255))
    for s in (-1, 1):
        L.body.line([(0.6, y0 - 0.08), (0.78, y0 - 0.2 + s * 0.08)], DIRT[0], 0.03)
    L.over.ellipse(0.0, y0 - 0.3 + 0.1 * flap, 0.3, 0.1 + 0.04 * flap, (235, 248, 255), 0.85)


def bug_hit(L, t, rnd):
    """Bicho: revienta en un pegote tóxico; goterones verdes que salen y una nube de gas morado."""
    gas = ease_out(t)
    for k, (x, y) in enumerate([(-0.3, 0.0), (0.25, -0.12), (0.05, 0.2), (-0.05, -0.3)]):
        L.under.circle(x * (0.5 + gas), y * (0.5 + gas), 0.2 + 0.25 * gas, GAS[k % 3], 0.65 * (1 - max(0, t - 0.5) / 0.5))
    if t < 0.25:
        L.over.circle(0, 0, 0.3 * (1 - t * 3), (255, 255, 255), 0.9)
    for k in range(7):
        a = TAU * k / 7 + 0.4
        d = 0.15 + 0.65 * ease_out(t * 1.2)
        x, y = d * math.cos(a), d * math.sin(a) + 0.3 * t * t
        r = 0.11 * (1 - 0.5 * t)
        L.body.poly(ellipse_pts(x, y, r * 1.5, r, a, n=14), TOXIC[1], 1 - max(0, t - 0.8) / 0.2)
        L.over.circle(x - r * 0.3, y - r * 0.3, r * 0.35, TOXIC[3], 1 - max(0, t - 0.8) / 0.2)
    if t > 0.4:
        u = (t - 0.4) / 0.6
        for k, x in enumerate([-0.25, 0.1, 0.35]):
            L.over.circle(x, 0.1 - 0.6 * u - 0.1 * k, 0.05, GAS[2], 1 - u)


# =============================================================================================
# Catálogo
# =============================================================================================

# id -> filas de la hoja (función, en_bucle). Las de elemento llevan además la capa de estado.
ELEMENT_SHEETS = {
    "fire": [(fire_proj, True), (fire_hit, False), (fire_status, True)],
    "water": [(water_proj, True), (water_hit, False), (water_status, True)],
    "air": [(air_proj, True), (air_hit, False), (air_status, True)],
    "earth": [(earth_proj, True), (earth_hit, False), (earth_status, True)],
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
    "air_static": [(static_proj, True), (static_hit, False)],
    "air_megaspark": [(megaspark_proj, True), (megaspark_hit, False)],
    "air_zephyr": [(zephyr_proj, True), (zephyr_hit, False)],
    "air_tornado": [(tornado_proj, True), (tornado_hit, False)],
    "earth_stone": [(stone_proj, True), (stone_hit, False)],
    "earth_roots": [(roots_proj, True), (roots_hit, False)],
    "earth_petrify": [(petrify_proj, True), (petrify_hit, False)],
    "earth_bugs": [(bug_proj, True), (bug_hit, False)],
}
