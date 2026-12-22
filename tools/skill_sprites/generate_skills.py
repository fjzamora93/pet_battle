#!/usr/bin/env python3
"""Genera los assets de las habilidades de combate (ver docs/habilidades.md).

Uso:
    python3 tools/skill_sprites/generate_skills.py          # todo
    python3 tools/skill_sprites/generate_skills.py blood    # solo lo de un elemento
    python3 tools/skill_sprites/generate_skills.py cone     # solo los iconos de los conos
    python3 tools/skill_sprites/generate_skills.py absorb   # solo las hojas de luz cargada

Genera:
- el icono `skill_icon_<id>.png` de cada habilidad (192 px, con contorno oscuro como los iconos
  ui_*), dibujado aquí;
- las hojas de partícula `skill_<id>.png` (fila 0 proyectil, fila 1 impacto) y las de elemento
  `skill_<elemento>.png` (más la fila 2, capa de estado), cuyas animaciones están en
  particles.py: 6 frames de 128 px por fila (192 las grandes, particles.frame_for);
- las hojas auxiliares de luz cargada `skill_<id>_absorb.png` (una fila en bucle: se dibujan
  detrás de un proyectil de luz que ha absorbido un ataque; ver particles.ABSORB_SHEETS);
- las hojas de las mejoras del árbol `upgrade_<id>.png` (una fila en bucle: las brumas y las capas
  de Estática y Velocidad del rayo; ver particles.UPGRADE_SHEETS);
- `ui_skills.png`: el icono de dos espadas cruzadas del botón de habilidades.
Todo se dibuja a mayor tamaño y se reduce, para que los bordes salgan suaves. Solo necesita Pillow.
"""
import math
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import particles  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
OUT = os.path.join(ROOT, "composeApp", "src", "commonMain", "composeResources", "drawable")

ICON = 192
SS = 8  # sobremuestreo
OUTLINE = (58, 36, 22, 255)

FIRE = [(200, 40, 20), (255, 110, 30), (255, 190, 50), (255, 245, 170)]
WATER = [(20, 70, 170), (40, 130, 230), (120, 200, 255), (235, 250, 255)]
ICE = [(40, 120, 190), (120, 210, 245), (200, 240, 255), (255, 255, 255)]
ELECTRIC = [(200, 140, 0), (255, 210, 40), (255, 245, 150), (255, 255, 255)]
WIND = [(60, 150, 120), (130, 220, 180), (200, 250, 225), (255, 255, 255)]
STONE = [(70, 60, 55), (120, 110, 100), (165, 155, 145), (215, 210, 200)]
DIRT = [(80, 50, 25), (130, 85, 45), (180, 130, 75), (225, 190, 130)]
SAND = [(150, 105, 45), (210, 165, 85), (240, 210, 140), (255, 245, 210)]
LEAF = [(40, 90, 30), (80, 150, 50), (140, 200, 80), (210, 240, 150)]
HEAL = [(20, 120, 90), (60, 200, 150), (160, 240, 200), (255, 255, 255)]


class Pen:
    """Dibuja en coordenadas de unidad (-1..1, y hacia abajo) sobre un lienzo cuadrado."""

    def __init__(self, img, outline):
        self.d = ImageDraw.Draw(img)
        self.n = img.width
        self.outline = outline  # grosor del contorno en unidades (0 = sin contorno)

    def p(self, x, y):
        return ((x + 1) / 2 * self.n, (y + 1) / 2 * self.n)

    def w(self, u):
        return max(1, int(u / 2 * self.n))

    def ellipse(self, x, y, rx, ry, color, edge=True):
        a, b = self.p(x - rx, y - ry), self.p(x + rx, y + ry)
        if edge and self.outline:
            o = self.outline / 2 * self.n
            self.d.ellipse([a[0] - o, a[1] - o, b[0] + o, b[1] + o], fill=OUTLINE)
        self.d.ellipse([a, b], fill=tuple(color) + (255,) if len(color) == 3 else color)

    def poly(self, pts, color, edge=True):
        pp = [self.p(x, y) for x, y in pts]
        c = tuple(color) + (255,) if len(color) == 3 else color
        if edge and self.outline:
            self.d.polygon(pp, fill=c, outline=OUTLINE, width=self.w(self.outline * 2))
        else:
            self.d.polygon(pp, fill=c)

    def line(self, pts, color, width, edge=True):
        pp = [self.p(x, y) for x, y in pts]
        c = tuple(color) + (255,) if len(color) == 3 else color
        if edge and self.outline:
            self.d.line(pp, fill=OUTLINE, width=self.w(width + self.outline * 2), joint="curve")
        self.d.line(pp, fill=c, width=self.w(width), joint="curve")


def star(cx, cy, r_out, r_in, n, rot=0.0):
    pts = []
    for i in range(2 * n):
        r = r_out if i % 2 == 0 else r_in
        a = rot + math.pi * i / n
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a)))
    return pts


def teardrop(cx, cy, r, length, angle):
    """Gota con la punta hacia [angle] (radianes)."""
    pts = []
    for i in range(41):
        a = math.pi / 2 + math.pi * i / 40  # medio círculo trasero
        pts.append((cx + r * math.cos(a + angle + math.pi / 2 - math.pi / 2), cy + r * math.sin(a + angle)))
    tip = (cx + length * math.cos(angle), cy + length * math.sin(angle))
    back = [(cx + r * math.cos(angle + math.pi / 2 + math.pi * i / 40), cy + r * math.sin(angle + math.pi / 2 + math.pi * i / 40)) for i in range(41)]
    return [tip] + back


def flame(cx, cy, w, h, t, pal, pen):
    """Llama vertical con lenguas que tiemblan con la fase [t]."""
    for k, (scale, col) in enumerate([(1.0, pal[1]), (0.68, pal[2]), (0.36, pal[3])]):
        pts = []
        steps = 24
        for i in range(steps + 1):
            u = i / steps
            a = math.pi * u
            x = cx - w * scale * math.cos(a)
            y = cy + 0.15 * h * scale * math.sin(a)
            pts.append((x, y))
        # Lenguas por arriba.
        tongues = 3
        for i in range(tongues * 2 + 1):
            u = 1 - i / (tongues * 2)
            x = cx + w * scale * (2 * u - 1)
            wob = math.sin(t * 2 * math.pi + i * 1.7) * 0.08
            y = cy - (h * scale * (0.65 + 0.35 * (i % 2 == 1)) if i % 2 == 1 else h * scale * 0.35) + wob * scale
            pts.append((x, y))
        pen.poly(pts, col, edge=k == 0)


# --- Iconos de cada habilidad: draw(pen, t, icon) --------------------------------------------
# Las animaciones de las hojas de partícula están en particles.py.

def fireball(pen, t, icon):
    tail = 0.55 + 0.1 * math.sin(t * 2 * math.pi)
    pen.poly([(-0.05, -0.38), (-0.05 - tail - 0.3, 0.0), (-0.05, 0.38)], FIRE[1])
    pen.poly([(-0.05, -0.22), (-0.05 - tail, 0.0), (-0.05, 0.22)], FIRE[2], edge=False)
    pen.ellipse(0.15, 0, 0.45, 0.45, FIRE[1])
    pen.ellipse(0.2, -0.04, 0.3, 0.3, FIRE[2], edge=False)
    pen.ellipse(0.25, -0.08, 0.14, 0.14, FIRE[3], edge=False)


def fire_tongues(pen, t, icon):
    """Lenguas de fuego: una lengua de fuego que ondula en diagonal con su estela de llamitas."""
    for k, (x, y, r) in enumerate([(-0.72, 0.55, 0.12), (-0.5, 0.28, 0.16), (-0.25, 0.12, 0.2)]):
        pen.ellipse(x, y, r, r, FIRE[1])
        pen.ellipse(x + 0.02, y - 0.02, r * 0.55, r * 0.55, FIRE[2], edge=False)
    # Cabeza: llama alargada hacia arriba a la derecha.
    pen.poly([(-0.2, 0.25), (0.05, -0.05), (0.35, -0.35), (0.8, -0.72), (0.5, -0.2), (0.38, 0.05), (0.1, 0.3)], FIRE[0])
    pen.poly([(-0.05, 0.15), (0.15, -0.05), (0.4, -0.3), (0.68, -0.6), (0.45, -0.15), (0.3, 0.05), (0.08, 0.2)], FIRE[1], edge=False)
    pen.poly([(0.08, 0.08), (0.25, -0.08), (0.45, -0.3), (0.38, -0.05), (0.2, 0.08)], FIRE[2], edge=False)
    pen.ellipse(0.2, 0.0, 0.07, 0.07, FIRE[3], edge=False)


def heat_laser(pen, t, icon):
    thick = 0.16 + 0.04 * math.sin(t * 2 * math.pi)
    if icon:
        pen.line([(-0.85, 0.55), (0.85, -0.55)], FIRE[0], 0.42)
        pen.line([(-0.85, 0.55), (0.85, -0.55)], FIRE[1], 0.28, edge=False)
        pen.line([(-0.85, 0.55), (0.85, -0.55)], FIRE[3], 0.12, edge=False)
        pen.poly(star(0.75, -0.48, 0.28, 0.12, 6, t), FIRE[2])
    else:
        pen.line([(-0.95, 0), (0.75, 0)], FIRE[1], thick * 2.2, edge=False)
        pen.line([(-0.95, 0), (0.8, 0)], FIRE[3], thick, edge=False)
        pen.ellipse(0.8, 0, 0.18, 0.18, FIRE[3], edge=False)


def torch(pen, t, icon):
    flame(0, 0.55, 0.62, 1.3, t, FIRE, pen)


def water_shot(pen, t, icon):
    wob = 0.04 * math.sin(t * 2 * math.pi)
    pen.poly(teardrop(-0.05, 0, 0.42 + wob, 0.85, 0), WATER[1])
    pen.ellipse(-0.18, -0.14, 0.12, 0.08, WATER[3], edge=False)
    for i in range(3):
        pen.ellipse(-0.7 - i * 0.18, 0.25 * math.sin(t * 6 + i * 2), 0.06, 0.06, WATER[2], edge=False)


def water_tide(pen, t, icon):
    """Marea: una corriente de agua que ondula en diagonal (bolas de agua con espuma, cada vez más
    pequeñas hacia la cola) hasta la cabeza, más grande, con su remolino de espuma."""
    trail = [(-0.75, 0.62, 0.11), (-0.58, 0.38, 0.14), (-0.32, 0.3, 0.17), (-0.12, 0.08, 0.2)]
    for x, y, r in trail:
        pen.ellipse(x, y, r, r, WATER[1])
        pen.ellipse(x + 0.02, y - 0.03, r * 0.55, r * 0.45, WATER[2], edge=False)
    pen.ellipse(0.3, -0.28, 0.42, 0.36, WATER[1])
    pen.ellipse(0.34, -0.33, 0.27, 0.2, WATER[2], edge=False)
    pen.ellipse(0.42, -0.44, 0.1, 0.05, WATER[3], edge=False)
    for k in range(5):
        a = 2 * math.pi * k / 5 + t * 2 * math.pi
        pen.ellipse(0.3 + 0.2 * math.cos(a), -0.28 + 0.15 * math.sin(a), 0.045, 0.045, WATER[3], edge=False)
    for x, y in ((0.72, -0.72), (0.8, -0.45)):
        pen.ellipse(x, y, 0.045, 0.045, WATER[2], edge=False)


def ice_needle(pen, t, icon):
    pen.poly([(-0.9, 0), (-0.1, -0.2), (0.9, 0), (-0.1, 0.2)], ICE[1])
    pen.poly([(-0.6, 0), (-0.1, -0.08), (0.7, 0), (-0.1, 0.06)], ICE[3], edge=False)
    if t % 0.5 < 0.25:
        pen.poly(star(0.55, -0.25, 0.14, 0.04, 4), ICE[3], edge=False)


def healing(pen, t, icon):
    """Círculo polar: anillo de escarcha con copos de nieve girando a su alrededor (centro libre)."""
    ring = [(0.62 * math.cos(a), 0.62 * math.sin(a)) for a in [2 * math.pi * i / 48 for i in range(49)]]
    pen.line(ring, ICE[1], 0.16)
    pen.line(ring, ICE[2], 0.07, edge=False)
    for k in range(5):
        a = t * 2 * math.pi + k * 2 * math.pi / 5
        x, y = 0.62 * math.cos(a), 0.62 * math.sin(a)
        rot = a * 2
        for i in range(6):
            b = rot + i * math.pi / 3
            pen.line([(x, y), (x + 0.24 * math.cos(b), y + 0.24 * math.sin(b))], ICE[1], 0.09)
        for i in range(6):
            b = rot + i * math.pi / 3
            pen.line([(x, y), (x + 0.21 * math.cos(b), y + 0.21 * math.sin(b))], ICE[3], 0.04, edge=False)


def bolt_points(x0, x1, y_amp, n, seed):
    pts = []
    for i in range(n + 1):
        u = i / n
        y = 0 if i in (0, n) else y_amp * (1 if (i + seed) % 2 else -1) * (0.6 + 0.4 * math.sin(seed * 3 + i))
        pts.append((x0 + (x1 - x0) * u, y))
    return pts


def static(pen, t, icon):
    seed = int(t * 4)
    pen.ellipse(0, 0, 0.22, 0.22, ELECTRIC[2])
    for k in range(4 if icon else 3):
        a = k * 2 * math.pi / (4 if icon else 3) + seed * 0.7
        pts = []
        for i in range(5):
            r = 0.2 + 0.17 * i
            off = (0.12 if (i + seed + k) % 2 else -0.12)
            pts.append((r * math.cos(a) - off * math.sin(a), r * math.sin(a) + off * math.cos(a)))
        pen.line(pts, ELECTRIC[1], 0.12)
        pen.line(pts, ELECTRIC[3], 0.05, edge=False)


def megaspark(pen, t, icon):
    seed = int(t * 4)
    if icon:
        pts = [(0.15, -0.95), (-0.45, 0.1), (-0.02, 0.1), (-0.25, 0.95), (0.5, -0.2), (0.05, -0.2), (0.35, -0.95)]
        pen.poly(pts, ELECTRIC[1])
        pen.poly([(0.17, -0.75), (-0.25, 0.02), (0.05, 0.02), (-0.08, 0.6), (0.3, -0.12), (0.0, -0.12), (0.25, -0.75)], ELECTRIC[3], edge=False)
    else:
        pts = bolt_points(-0.95, 0.8, 0.35, 6, seed)
        pen.line(pts, ELECTRIC[1], 0.26, edge=False)
        pen.line(pts, ELECTRIC[3], 0.1, edge=False)
        pen.ellipse(0.8, 0, 0.2, 0.2, ELECTRIC[3], edge=False)


def spark(pen, t, icon):
    """Chispazo (electricidad, corto alcance): una chispa pequeña de cuatro puntas con un rayito."""
    pen.poly(star(-0.1, 0.05, 0.62, 0.2, 4, 0.2), ELECTRIC[1])
    pen.poly(star(-0.1, 0.05, 0.3, 0.1, 4, 0.2), ELECTRIC[2], edge=False)
    pen.ellipse(-0.1, 0.05, 0.07, 0.07, ELECTRIC[3], edge=False)
    pts = bolt_points(0.25, 0.92, 0.16, 4, 2)
    pen.line([(x, y - 0.45) for x, y in pts], ELECTRIC[2], 0.1)

def spiral(pen, cx, cy, r, turns, rot, color, width, edge=True):
    pts = []
    for i in range(60):
        u = i / 59
        a = rot + u * turns * 2 * math.pi
        rr = r * u
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    pen.line(pts, color, width, edge)


def zephyr(pen, t, icon):
    rot = t * 2 * math.pi
    spiral(pen, 0, 0, 0.85, 1.6, rot, WIND[1], 0.16)
    spiral(pen, 0, 0, 0.85, 1.6, rot, WIND[3], 0.06, edge=False)
    for i in range(3):
        y = -0.5 + i * 0.5
        pen.line([(-0.95, y + 0.08), (-0.55, y)], WIND[2], 0.08)


def tornado(pen, t, icon):
    layers = 6
    for i in range(layers):
        u = i / (layers - 1)
        y = -0.75 + u * 1.45
        rx = 0.75 * (1 - u) + 0.12
        x = 0.12 * math.sin(t * 2 * math.pi + u * 4)
        pen.ellipse(x, y, rx, 0.14, [WIND[0], STONE[2], WIND[1], STONE[3], WIND[2], STONE[3]][i])
    pen.line([(-0.5, -0.75), (0.5, -0.78)], STONE[3], 0.06, edge=False)


def blizzard(pen, t, icon):
    """Ventisca (corto alcance): un bumerán de viento (en V, con el codo a la izquierda) con rayas de
    viento en sus aspas, dos marcas de giro alrededor y unos copos."""
    def quad(p0, p1, p2, n=14):
        return [((1 - u) ** 2 * p0[0] + 2 * (1 - u) * u * p1[0] + u * u * p2[0],
                 (1 - u) ** 2 * p0[1] + 2 * (1 - u) * u * p1[1] + u * u * p2[1]) for u in [k / n for k in range(n + 1)]]
    arms = quad((0.62, -0.62), (-0.55, -0.05), (0.62, 0.62))
    pen.line(arms, WIND[0], 0.34)
    pen.line(arms, WIND[1], 0.22, edge=False)
    pen.line(arms[2:-2], WIND[2], 0.07, edge=False)
    # Rayas de viento cruzando las aspas.
    for i in (3, 10):
        x, y = arms[i]
        pen.line([(x - 0.08, y - 0.1), (x + 0.1, y + 0.06)], WIND[3], 0.045, edge=False)
    # Gira: dos marcas curvas alrededor del bumerán.
    for start in (0.15, 1.15):
        arc = [(0.05 + 0.85 * math.cos(math.pi * (start + 0.45 * k / 10)), 0.85 * math.sin(math.pi * (start + 0.45 * k / 10))) for k in range(11)]
        pen.line(arc, WIND[2], 0.06)
    for x, y in [(-0.72, 0.62), (-0.7, -0.6)]:
        pen.poly(star(x, y, 0.12, 0.045, 6), (235, 248, 255))


def gale(pen, t, icon):
    """Vendaval (largo alcance): el remolino que crece quieto (tres remolinos cada vez más grandes,
    de abajo a la izquierda arriba a la derecha) hasta salir disparado."""
    for x, y, r in [(-0.66, 0.6, 0.15), (-0.3, 0.25, 0.24)]:
        pen.ellipse(x, y, r, r, WIND[1])
        spiral(pen, x, y, r * 0.85, 1.3, t * 2 * math.pi, WIND[3], 0.05, edge=False)
    cx, cy, r = 0.3, -0.28, 0.52
    pen.ellipse(cx, cy, r, r, WIND[1])
    spiral(pen, cx, cy, r * 0.88, 1.8, t * 2 * math.pi, WIND[3], 0.08, edge=False)
    spiral(pen, cx, cy, r * 0.5, 1.2, t * 2 * math.pi + 1.5, WIND[0], 0.05, edge=False)
    # Hacia dónde sale: dos rayitas delante del grande.
    for k in (-1, 1):
        pen.line([(cx + 0.55 + 0.1 * k, cy - 0.45 + 0.1 * k), (cx + 0.7 + 0.1 * k, cy - 0.6 + 0.1 * k)], WIND[2], 0.06)


def gust_shot(pen, t, icon):
    """Ráfaga (la básica del aire): un disparo de viento, una bola con su remolino y estelas detrás."""
    for i, y in enumerate([-0.28, 0.0, 0.28]):
        x0 = -0.92 + 0.12 * abs(i - 1)
        pts = [(x0 + 0.75 * u, y + 0.05 * math.sin(u * 7 + i)) for u in [k / 8 for k in range(9)]]
        pen.line(pts, WIND[1 if i != 1 else 2], 0.1)
    pen.ellipse(0.25, 0, 0.45, 0.45, WIND[1])
    pen.ellipse(0.27, -0.03, 0.33, 0.33, WIND[2], edge=False)
    spiral(pen, 0.27, -0.03, 0.3, 1.6, t * 2 * math.pi, WIND[0], 0.06, edge=False)


def bolt_shot(pen, t, icon):
    """Rayo (la básica de la electricidad): un rayo en zigzag disparado hacia la derecha, con la punta
    brillante y chispas de estela."""
    pts = [(-0.85, 0.35), (-0.35, -0.05), (-0.2, 0.22), (0.25, -0.2), (0.38, 0.05), (0.82, -0.38)]
    pen.line(pts, ELECTRIC[1], 0.24)
    pen.line(pts, ELECTRIC[3], 0.08, edge=False)
    pen.poly(star(0.8, -0.38, 0.3, 0.1, 4, 0.3), ELECTRIC[2])
    pen.ellipse(0.8, -0.38, 0.07, 0.07, ELECTRIC[3], edge=False)
    for x, y in [(-0.55, 0.65), (-0.2, 0.55), (-0.75, -0.2)]:
        pen.poly(star(x, y, 0.1, 0.035, 4), ELECTRIC[2], edge=False)


def glare_shot(pen, t, icon):
    """Resplandor (la básica de la luz): una bola de luz disparada, con rayos de estela y destellos."""
    pen.poly([(-0.02, -0.36), (-0.95, 0.0), (-0.02, 0.36)], LIGHT[1])
    pen.poly([(-0.02, -0.2), (-0.7, 0.0), (-0.02, 0.2)], LIGHT[2], edge=False)
    pen.ellipse(0.25, 0, 0.42, 0.42, LIGHT[1])
    pen.ellipse(0.27, -0.02, 0.3, 0.3, LIGHT[2], edge=False)
    pen.ellipse(0.3, -0.06, 0.15, 0.15, LIGHT[3], edge=False)
    pen.poly(star(0.6, -0.6, 0.2, 0.05, 4), LIGHT[3])
    pen.poly(star(-0.45, 0.6, 0.14, 0.04, 4), LIGHT[2])


def shade_shot(pen, t, icon):
    """Sombra (la básica de la oscuridad): un orbe oscuro disparado, con jirones de sombra detrás."""
    for i, (y, amp) in enumerate([(-0.25, 0.1), (0.05, 0.14), (0.3, 0.1)]):
        pts = [(-0.95 + 0.95 * u, y + amp * math.sin(u * 8 + i * 1.7)) for u in [k / 12 for k in range(13)]]
        pen.line(pts, DARK[1 if i != 1 else 2], 0.12 - 0.02 * abs(i - 1))
    pen.ellipse(0.25, 0, 0.44, 0.44, DARK[0])
    pen.ellipse(0.25, 0, 0.3, 0.3, DARK[1], edge=False)
    # Los ojos violetas de la sombra.
    pen.ellipse(0.16, -0.05, 0.06, 0.08, DARK[3], edge=False)
    pen.ellipse(0.36, -0.05, 0.06, 0.08, DARK[3], edge=False)


def leech_shot(pen, t, icon):
    """Sangría (la básica de la sangre): una gota de sangre disparada (con la punta hacia atrás) y
    gotitas de estela."""
    pen.poly(teardrop(0.28, 0, 0.42, 0.95, math.pi), BLOOD[1])
    pen.ellipse(0.38, -0.14, 0.12, 0.08, BLOOD[3], edge=False)
    for i, (x, y, r) in enumerate([(-0.78, -0.3, 0.07), (-0.62, 0.32, 0.09), (-0.88, 0.1, 0.05)]):
        blood_drop(pen, x, y, r, BLOOD[2])


def electric_element(pen, t, icon):
    """Icono del elemento electricidad (y de su pasiva 1, Descarga): un rayo dentro de un círculo."""
    pen.ellipse(0, 0, 0.82, 0.82, (70, 60, 120))
    pen.ellipse(0, 0, 0.7, 0.7, (95, 85, 160), edge=False)
    pts = [(0.12, -0.72), (-0.38, 0.08), (-0.02, 0.08), (-0.2, 0.72), (0.4, -0.12), (0.05, -0.12), (0.3, -0.72)]
    pen.poly(pts, ELECTRIC[1])
    pen.poly([(0.13, -0.55), (-0.2, 0.02), (0.03, 0.02), (-0.06, 0.45), (0.25, -0.06), (0.0, -0.06), (0.22, -0.55)], ELECTRIC[3], edge=False)


def rock_points(cx, cy, r, rot):
    pts = []
    for i in range(8):
        a = rot + i * math.pi / 4
        rr = r * (0.82 + 0.18 * math.sin(i * 2.3))
        pts.append((cx + rr * math.cos(a), cy + rr * math.sin(a)))
    return pts


def stone(pen, t, icon):
    rot = t * math.pi / 2
    pen.poly(rock_points(0.05, 0, 0.62, rot), DIRT[1])
    pen.poly(rock_points(-0.08, -0.12, 0.34, rot + 0.4), DIRT[2], edge=False)
    pen.ellipse(-0.18, -0.22, 0.1, 0.07, DIRT[3], edge=False)
    if not icon:
        for i in range(2):
            pen.ellipse(-0.75 - i * 0.18, 0.2 * (i - 0.5), 0.07, 0.07, DIRT[2], edge=False)


def roots(pen, t, icon):
    """Enraizar (la básica de tierra): una raíz gruesa y curva en diagonal, con la punta afilada
    arriba a la derecha, raicillas, un nudo y una hoja."""
    n = 24
    spine = [(-0.72 + 1.42 * u, 0.7 - 1.42 * u + 0.18 * math.sin(math.pi * u)) for u in [i / n for i in range(n + 1)]]

    def width(u):
        # Gruesa en la cola y el medio, afilándose hasta la punta.
        return 0.17 if u < 0.55 else 0.17 * (1 - (u - 0.55) / 0.45) + 0.005

    def outline(offset):
        left, right = [], []
        for i, (x, y) in enumerate(spine):
            j0, j1 = max(0, i - 1), min(n, i + 1)
            dx, dy = spine[j1][0] - spine[j0][0], spine[j1][1] - spine[j0][1]
            d = math.hypot(dx, dy)
            nx, ny = -dy / d, dx / d
            w = width(i / n) * offset
            left.append((x + nx * w, y + ny * w))
            right.append((x - nx * w, y - ny * w))
        return left, right

    # Raicillas (debajo del cuerpo), curvadas.
    for i, (dx, dy) in ((5, (-0.32, 0.18)), (9, (0.3, 0.16)), (13, (-0.3, -0.12))):
        x, y = spine[i]
        d = math.hypot(dx, dy)
        nx, ny = -dy / d * 0.05, dx / d * 0.05
        pen.poly([(x + nx, y + ny), (x + dx * 0.55 + nx * 0.6, y + dy * 0.4 + ny * 0.6), (x + dx, y + dy * 1.1),
                  (x + dx * 0.55 - nx * 0.6, y + dy * 0.4 - ny * 0.6), (x - nx, y - ny)], DIRT[1])
    left, right = outline(1.0)
    pen.poly(left + right[::-1], DIRT[1])
    # Brillo de la corteza por un lado y vetas.
    hl, _ = outline(0.55)
    inner = [(x, y) for x, y in spine]
    pen.poly(hl[2:18] + inner[2:18][::-1], DIRT[2], edge=False)
    for i in (4, 8, 15):
        l2, r2 = outline(0.8)
        pen.line([l2[i], r2[i + 1]], DIRT[0], 0.03, edge=False)
    kx, ky = spine[11]
    pen.ellipse(kx, ky, 0.07, 0.07, DIRT[0], edge=False)
    pen.ellipse(kx - 0.01, ky - 0.01, 0.035, 0.035, DIRT[2], edge=False)
    # Hoja en un tallito, a la izquierda del cuerpo.
    x, y = spine[16]
    sx, sy = x - 0.24, y - 0.16
    pen.line([(x - 0.05, y - 0.02), (sx, sy)], LEAF[0], 0.045)
    ang = math.atan2(sy - y, sx - x)
    cx, cy = sx + 0.2 * math.cos(ang), sy + 0.2 * math.sin(ang)
    ca, sa = math.cos(ang), math.sin(ang)
    leaf = [(cx + 0.22 * math.cos(k / 16 * 2 * math.pi) * ca - 0.1 * math.sin(k / 16 * 2 * math.pi) * sa,
             cy + 0.22 * math.cos(k / 16 * 2 * math.pi) * sa + 0.1 * math.sin(k / 16 * 2 * math.pi) * ca) for k in range(16)]
    pen.poly(leaf, LEAF[1])
    pen.line([(sx, sy), (cx + 0.15 * ca, cy + 0.15 * sa)], LEAF[2], 0.025, edge=False)


def sand(pen, t, icon):
    """Arenal: una duna abajo y un chorro de arena que sale de ella en abanico hacia arriba."""
    pen.poly([(-0.9, 0.75), (-0.5, 0.35), (-0.05, 0.2), (0.45, 0.4), (0.9, 0.75)], SAND[1])
    pen.poly([(-0.6, 0.6), (-0.4, 0.42), (-0.05, 0.32), (0.25, 0.42), (0.1, 0.6)], SAND[2], edge=False)
    # Granos en abanico (más grandes cerca de la duna), con un leve vaivén al animarse.
    sway = 0.04 * math.sin(t * 2 * math.pi)
    for k, (a, d, r) in enumerate([(-2.0, 0.35, 0.09), (-1.75, 0.55, 0.08), (-1.5, 0.4, 0.09), (-1.3, 0.62, 0.075),
                                   (-1.1, 0.42, 0.085), (-0.95, 0.75, 0.065), (-1.6, 0.8, 0.06), (-2.2, 0.62, 0.07),
                                   (-1.35, 0.95, 0.05), (-0.8, 0.95, 0.05), (-1.9, 0.95, 0.05)]):
        x = -0.05 + d * math.cos(a) + sway
        y = 0.25 + d * math.sin(a)
        pen.ellipse(x, y, r, r, SAND[1 + k % 2])


def petrify(pen, t, icon):
    pen.poly([(-0.55, 0.7), (-0.7, 0.0), (-0.35, -0.55), (0.0, -0.8), (0.4, -0.5), (0.7, 0.05), (0.5, 0.7)], STONE[1])
    pen.poly([(-0.3, 0.55), (-0.45, 0.0), (-0.2, -0.4), (0.05, -0.55), (0.25, -0.3), (0.1, 0.1)], STONE[2], edge=False)
    crack = [(0.0, -0.75), (-0.08, -0.3), (0.12, 0.0), (-0.05, 0.35), (0.08, 0.68)]
    pen.line(crack, STONE[0], 0.07, edge=False)
    if t % 0.5 < 0.25:
        pen.poly(star(0.45, -0.55, 0.16, 0.05, 4), STONE[3], edge=False)


# --- Iconos de las especiales (columna 5) ----------------------------------------------------

HELL = [(80, 10, 40), (165, 25, 55), (235, 80, 50), (255, 195, 110)]
CHAIN = [(90, 40, 170), (165, 105, 245), (225, 195, 255), (255, 255, 255)]


def purgatory(pen, t, icon):
    """Tres llamas carmesí sobre un aro oscuro."""
    pen.ellipse(0, 0.62, 0.78, 0.22, HELL[0])
    pen.ellipse(0, 0.58, 0.55, 0.13, (120, 40, 140), edge=False)
    flame(-0.42, 0.62, 0.3, 0.95, 0.3, HELL, pen)
    flame(0.42, 0.62, 0.3, 0.95, 0.6, HELL, pen)
    flame(0, 0.62, 0.42, 1.45, 0.0, HELL, pen)


def frost_touch(pen, t, icon):
    """Dos virotes de hielo girando en un aro, uno a cada lado."""
    r = 0.55
    pts = [(r * math.cos(a), r * math.sin(a)) for a in [math.pi * 2 * i / 48 for i in range(49)]]
    pen.line(pts, ICE[0], 0.08)
    pen.line(pts, ICE[2], 0.035, edge=False)
    for ang in (-math.pi / 4, 3 * math.pi / 4):
        c, s_ = math.cos(ang), math.sin(ang)
        # Virote tangente al aro (hacia donde gira).
        tx, ty = -s_, c
        cx, cy = r * c, r * s_

        def at(u, v):
            return (cx + tx * u + c * v, cy + ty * u + s_ * v)
        pen.line([at(-0.6, 0), at(0.3, 0)], ICE[1], 0.16)
        pen.poly([at(0.15, 0), at(0.36, -0.2), at(0.78, 0), at(0.36, 0.2)], ICE[2])
        pen.poly([at(0.22, 0), at(0.36, -0.15), at(0.7, 0)], ICE[3], edge=False)
        for side in (-1, 1):
            pen.poly([at(-0.7, 0), at(-0.42, side * 0.05), at(-0.62, side * 0.3)], ICE[2])
    pen.ellipse(0, 0, 0.2, 0.2, ICE[2])


def meteor_shower(pen, t, icon):
    """Tres meteoritos cayendo en diagonal con su cola de fuego."""
    for (x, y, r) in [(-0.45, -0.35, 0.2), (0.45, -0.05, 0.24), (-0.05, 0.5, 0.3)]:
        dx, dy = -0.7, -0.7
        pen.poly([(x + dx * 1.4 * r / 0.3, y + dy * 1.4 * r / 0.3), (x - r * 0.75, y + r * 0.6), (x + r * 0.6, y - r * 0.75)], FIRE[1])
        pen.poly([(x + dx * 0.9 * r / 0.3, y + dy * 0.9 * r / 0.3), (x - r * 0.4, y + r * 0.3), (x + r * 0.3, y - r * 0.4)], FIRE[3], edge=False)
        pen.poly(rock_points(x, y, r, 0.3), (150, 60, 35))
        pen.ellipse(x - r * 0.25, y - r * 0.25, r * 0.4, r * 0.3, DIRT[2], edge=False)
        pen.ellipse(x + r * 0.3, y + r * 0.2, r * 0.18, r * 0.18, (100, 40, 30), edge=False)


def chain_lightning(pen, t, icon):
    """Tres nodos violeta unidos por relámpagos."""
    nodes = [(-0.6, 0.55), (0.0, -0.6), (0.62, 0.45)]
    for (x1, y1), (x2, y2) in zip(nodes, nodes[1:]):
        mid = []
        for i in range(6):
            u = i / 5
            off = 0 if i in (0, 5) else (0.12 if i % 2 else -0.12)
            nx, ny = -(y2 - y1), (x2 - x1)
            ln = math.hypot(nx, ny)
            mid.append((x1 + (x2 - x1) * u + nx / ln * off, y1 + (y2 - y1) * u + ny / ln * off))
        pen.line(mid, CHAIN[1], 0.14)
        pen.line(mid, CHAIN[3], 0.05, edge=False)
    for x, y in nodes:
        pen.ellipse(x, y, 0.2, 0.2, CHAIN[1])
        pen.ellipse(x - 0.04, y - 0.04, 0.1, 0.1, CHAIN[2], edge=False)


# --- Iconos de oscuridad y luz ----------------------------------------------------------------

DARK = [(25, 12, 40), (70, 30, 105), (135, 75, 185), (205, 165, 240)]
LIGHT = [(205, 150, 35), (255, 210, 70), (255, 240, 170), (255, 255, 255)]
EYES = (255, 90, 200)


def ring_points(r, n=48, cx=0.0, cy=0.0):
    return [(cx + r * math.cos(math.pi * 2 * i / n), cy + r * math.sin(math.pi * 2 * i / n)) for i in range(n + 1)]


def dark_orb(pen, t, icon):
    """Esfera negra con un remolino violeta."""
    pen.ellipse(0, 0, 0.7, 0.7, DARK[0])
    for k in range(2):
        pts = [((0.08 + 0.5 * u) * math.cos(u * 4.5 + k * math.pi), (0.08 + 0.5 * u) * math.sin(u * 4.5 + k * math.pi)) for u in [i / 30 for i in range(31)]]
        pen.line(pts, DARK[2], 0.08, edge=False)
    pen.ellipse(0, 0, 0.12, 0.12, DARK[3], edge=False)


def nightmare(pen, t, icon):
    """Murciélago de frente con las alas abiertas."""
    for side in (-1, 1):
        wing = [(0.12 * side, -0.1), (0.55 * side, -0.45), (0.95 * side, -0.25), (0.8 * side, 0.0), (0.65 * side, 0.05),
                (0.55 * side, 0.25), (0.4 * side, 0.15), (0.25 * side, 0.35), (0.1 * side, 0.15)]
        pen.poly(wing, DARK[0])
    pen.ellipse(0, 0.05, 0.2, 0.32, DARK[0])
    for side in (-1, 1):
        pen.poly([(0.06 * side, -0.3), (0.2 * side, -0.55), (0.18 * side, -0.25)], DARK[0])
        pen.ellipse(0.08 * side, -0.12, 0.05, 0.05, EYES, edge=False)


def drain(pen, t, icon):
    """Halo oscuro con tentáculos que apuntan hacia dentro."""
    pen.line(ring_points(0.72), DARK[1], 0.16)
    pen.line(ring_points(0.72), DARK[2], 0.05, edge=False)
    for k in range(6):
        a = math.pi * 2 * k / 6 + 0.3
        pts = [((0.72 - 0.45 * u) * math.cos(a + 0.5 * u), (0.72 - 0.45 * u) * math.sin(a + 0.5 * u)) for u in [i / 10 for i in range(11)]]
        pen.line(pts, DARK[1], 0.1)
    pen.ellipse(0, 0, 0.16, 0.16, DARK[3])


def dark_clone(pen, t, icon):
    """Un pájaro gris y, delante, su copia negra con ojos violeta."""
    for dx, dy, col, wing in ((0.22, 0.22, (110, 100, 120), (140, 130, 150)), (-0.2, -0.18, DARK[0], DARK[1])):
        pen.poly([(dx - 0.25, dy - 0.05), (dx - 0.8, dy - 0.2), (dx - 0.72, dy + 0.2), (dx - 0.25, dy + 0.18)], col)
        pen.ellipse(dx, dy + 0.05, 0.45, 0.3, col)
        pen.ellipse(dx + 0.38, dy - 0.2, 0.22, 0.22, col)
        pen.poly([(dx + 0.55, dy - 0.3), (dx + 0.85, dy - 0.18), (dx + 0.55, dy - 0.08)], col)
        pen.ellipse(dx - 0.08, dy + 0.02, 0.28, 0.15, wing, edge=False)
    pen.ellipse(-0.2 + 0.44, -0.18 - 0.24, 0.06, 0.06, EYES, edge=False)


def flash(pen, t, icon):
    """Estrella de cuatro puntas brillante."""
    pen.poly(star(0, 0, 0.92, 0.22, 4, -math.pi / 2), LIGHT[1])
    pen.poly(star(0, 0, 0.6, 0.15, 4, -math.pi / 2), LIGHT[2], edge=False)
    pen.poly(star(0.55, -0.55, 0.22, 0.06, 4, -math.pi / 2), LIGHT[3])


def light_spear(pen, t, icon):
    """Rayo arcoíris en diagonal que sale de una estrella de luz (abajo a la izquierda)."""
    ox, oy = -0.62, 0.62
    ang = -math.pi / 4
    nx, ny = -math.sin(ang), math.cos(ang)
    bands = particles.RAINBOW
    w = 0.075
    # Contorno del rayo entero y sus bandas, de rojo a violeta.
    half = w * len(bands) / 2
    ex, ey = ox + 1.75 * math.cos(ang), oy + 1.75 * math.sin(ang)
    pen.poly([(ox + nx * half, oy + ny * half), (ex + nx * half, ey + ny * half),
              (ex - nx * half, ey - ny * half), (ox - nx * half, oy - ny * half)], bands[3])
    for i, c in enumerate(bands):
        off = -half + w * (i + 0.5)
        pen.line([(ox + nx * off, oy + ny * off), (ex + nx * off, ey + ny * off)], c, w * 1.05, edge=False)
    pen.line([(ox, oy), (ex, ey)], (255, 255, 255), 0.035, edge=False)
    # Estrella de luz en el origen.
    pen.poly(star(ox, oy, 0.36, 0.1, 4, math.pi / 4), LIGHT[2])
    pen.poly(star(ox, oy, 0.24, 0.06, 4, math.pi / 4), LIGHT[3], edge=False)


def sacred_aura(pen, t, icon):
    """Aureola dorada con rayos."""
    for k in range(12):
        a = math.pi * 2 * k / 12
        r1 = 0.95 if k % 2 == 0 else 0.85
        pen.line([(0.72 * math.cos(a), 0.72 * math.sin(a)), (r1 * math.cos(a), r1 * math.sin(a))], LIGHT[1], 0.07)
    pen.line(ring_points(0.58), LIGHT[0], 0.16)
    pen.line(ring_points(0.58), LIGHT[2], 0.06, edge=False)


def prism(pen, t, icon):
    """Prisma triangular que abre un rayo de luz en colores."""
    colors = [(255, 120, 120), (255, 200, 100), (250, 245, 120), (130, 230, 140), (120, 190, 255), (190, 140, 255)]
    pen.line([(-0.95, 0.1), (-0.15, 0.05)], (255, 255, 255), 0.08)
    for k, c in enumerate(colors):
        pen.line([(0.1, 0.05), (0.92, -0.35 + k * 0.15)], c, 0.07, edge=False)
    pen.poly([(-0.05, -0.65), (0.5, 0.55), (-0.6, 0.55)], (200, 235, 255))
    pen.poly([(-0.05, -0.45), (0.1, 0.45), (-0.4, 0.45)], (240, 250, 255), edge=False)


BLOOD = [(80, 0, 12), (150, 10, 25), (210, 35, 45), (255, 150, 150)]


def blood_drop(pen, cx, cy, r, color, edge=True):
    """Gota de sangre con la punta hacia arriba."""
    pts = []
    for i in range(32):
        a = math.pi * 2 * i / 32
        k = 1 + 1.2 * max(0.0, -math.sin(a)) ** 5
        pts.append((cx + r * math.cos(a) * (1 - 0.3 * max(0.0, -math.sin(a))), cy + r * math.sin(a) * k))
    pen.poly(pts, color, edge)


def blood_element(pen, t, icon):
    """Icono del elemento sangre (y de su pasiva 1, Espinas): una gota grande con brillo."""
    blood_drop(pen, 0, 0.18, 0.62, BLOOD[1])
    pen.ellipse(-0.2, 0.18, 0.1, 0.16, BLOOD[3], edge=False)


def blood_fang(pen, t, icon):
    """Colmillo curvo con una gota en la punta."""
    # Media luna gruesa: de la base (arriba a la izquierda) a la punta (abajo a la derecha).
    outer = [(-0.7 + 1.25 * u, -0.6 + 1.0 * math.sin(math.pi / 2 * u)) for u in [i / 16 for i in range(17)]]
    inner = [(-0.3 + 0.85 * u, -0.6 + 0.5 * math.sin(math.pi / 2 * u) + 0.5 * u * u) for u in [i / 16 for i in range(17)]]
    pen.poly(outer + inner[::-1], (245, 238, 225))
    blood_drop(pen, 0.62, 0.72, 0.17, BLOOD[1])


def blood_charm(pen, t, icon):
    """Encanto carmesí: corazón de sangre con alas de murciélago, una gota en la punta y destellos."""
    charm = [(120, 10, 55), (200, 40, 95), (255, 110, 160), (255, 215, 232)]
    heart = particles.heart_pts(0, -0.02, 0.5, math.pi / 2)
    # Alas de murciélago abiertas a los dos lados (las mismas que en la partícula).
    for side in (1, -1):
        root = (side * 0.22, -0.18)
        ang = -0.4 if side > 0 else math.pi + 0.4
        membrane, bones = particles.bat_wing(root, ang, 0.82, 1.0, mirror=side > 0)
        pen.poly(membrane, charm[0])
        for k, (p0, p1) in enumerate(bones):
            pen.line([p0, p1], charm[1] if k == 0 else BLOOD[0], 0.045 if k == 0 else 0.025, edge=False)
    pen.poly(heart, BLOOD[2])
    pen.poly(particles.heart_pts(0, 0.06, 0.32, math.pi / 2), BLOOD[1], edge=False)
    pen.ellipse(-0.2, -0.2, 0.11, 0.065, charm[3], edge=False)
    pen.ellipse(-0.1, -0.24, 0.03, 0.03, (255, 255, 255), edge=False)
    blood_drop(pen, 0, 0.72, 0.1, BLOOD[1])
    for x, y, r in [(0.62, -0.82, 0.1), (-0.7, 0.55, 0.08)]:
        pen.poly(star(x, y, r, r * 0.28, 4, math.pi / 4), charm[3], edge=False)


def blood_bind(pen, t, icon):
    """Aro de espinas de sangre."""
    pen.line(ring_points(0.62), BLOOD[1], 0.14)
    for k in range(10):
        a = math.pi * 2 * k / 10
        pen.poly([(0.6 * math.cos(a - 0.12), 0.6 * math.sin(a - 0.12)), (0.92 * math.cos(a + 0.05), 0.92 * math.sin(a + 0.05)),
                  (0.6 * math.cos(a + 0.12), 0.6 * math.sin(a + 0.12))], BLOOD[0])
    pen.line(ring_points(0.62), BLOOD[2], 0.04, edge=False)


def blood_vampirism(pen, t, icon):
    """Dos colmillos con una gota de sangre debajo."""
    for side in (-1, 1):
        pen.poly([(0.42 * side - 0.18, -0.75), (0.42 * side + 0.18, -0.75), (0.42 * side, 0.05)], (245, 238, 225))
    blood_drop(pen, 0, 0.45, 0.3, BLOOD[1])
    pen.ellipse(-0.08, 0.45, 0.05, 0.09, BLOOD[3], edge=False)


# Iconos de las áreas (activas de nivel 5): cada uno con el concepto de su partícula (la carga en
# anillo y el golpe que llena el círculo; ver particles.py, "ÁREAS").
TOXIC = [(70, 120, 20), (130, 200, 40), (200, 240, 90), (245, 255, 190)]
GAS = [(110, 70, 140), (150, 110, 180), (190, 160, 215)]


def _area_ring(pen, color, inner, cy=0.62, rx=0.82, ry=0.24):
    """El círculo del área visto de lado, abajo: una elipse de trazo grueso con su brillo."""
    pts = [(rx * math.cos(math.pi * 2 * i / 48), cy + ry * math.sin(math.pi * 2 * i / 48)) for i in range(49)]
    pen.line(pts, color, 0.1)
    pen.line(pts, inner, 0.035, edge=False)


def tower_area(pen, t, icon):
    """Torre de fuego: una columna de fuego que brota del círculo de llamas y sube hasta arriba."""
    _area_ring(pen, FIRE[0], FIRE[2])
    for x in (-0.6, 0.6):
        flame(x, 0.66, 0.16, 0.42, t + x, FIRE, pen)
    flame(0, 0.7, 0.42, 1.65, t, FIRE, pen)
    for x, y, r in [(-0.55, -0.45, 0.06), (0.5, -0.65, 0.05), (0.62, -0.1, 0.045)]:
        pen.ellipse(x, y, r, r * 1.2, FIRE[3], edge=False)


def _tapered(pen, pts, color, w0, w1, edge=True):
    for i in range(len(pts) - 1):
        pen.line(pts[i:i + 2], color, w0 + (w1 - w0) * i / max(1, len(pts) - 2), edge=edge)


def _leaf(pen, x, y, r, rot):
    pts = [(r * math.cos(u * math.pi), 0.6 * r * math.sin(u * math.pi) * (1 if i < 13 else -1))
           for i, u in enumerate([j / 12 for j in range(13)] + [1 - j / 12 for j in range(13)])]
    c, s = math.cos(rot), math.sin(rot)
    pen.poly([(x + px * c - py * s, y + px * s + py * c) for px, py in pts], LEAF[1])
    pen.line([(x - r * 0.8 * c, y - r * 0.8 * s), (x + r * 0.8 * c, y + r * 0.8 * s)], LEAF[3], 0.02, edge=False)


def cyclone_area(pen, t, icon):
    """Ciclón: tres brazos de viento que giran en espiral desde un ojo claro, con hojas arrastradas."""
    for k in range(3):
        a0 = math.pi * 2 * k / 3 + 0.4
        pts = [((0.16 + 0.74 * u) * math.cos(a0 + 2.3 * u), (0.16 + 0.74 * u) * math.sin(a0 + 2.3 * u)) for u in [i / 20 for i in range(21)]]
        _tapered(pen, pts, WIND[1], 0.2, 0.05)
        _tapered(pen, pts[:17], WIND[3], 0.06, 0.015, edge=False)
    pen.ellipse(0, 0, 0.17, 0.17, WIND[3])
    _leaf(pen, 0.66, -0.6, 0.2, 0.9)
    _leaf(pen, -0.7, 0.55, 0.17, -0.5)


def storm_area(pen, t, icon):
    """Tormenta eléctrica: tres rayos caen del cielo sobre el círculo y saltan chispas donde dan."""
    _area_ring(pen, ELECTRIC[0], ELECTRIC[2])
    # Rayos en zigzag (de arriba al círculo): el de en medio, más grande y por delante.
    for x, top, s in [(-0.5, -0.72, 0.8), (0.5, -0.78, 0.8), (0.0, -0.98, 1.15)]:
        bolt = [(x + 0.05 * s, top), (x + 0.3 * s, top), (x + 0.1 * s, -0.12), (x + 0.28 * s, -0.12),
                (x - 0.08 * s, 0.62), (x + 0.0 * s, 0.08), (x - 0.18 * s, 0.08)]
        pen.poly(bolt, ELECTRIC[1])
        pen.poly([(x + 0.12 * s, top + 0.08), (x + 0.2 * s, top + 0.08), (x + 0.03 * s, -0.06), (x + 0.14 * s, -0.06),
                  (x - 0.02 * s, 0.3), (x + 0.0 * s, 0.03), (x - 0.06 * s, 0.03)], ELECTRIC[3], edge=False)
    for x in (-0.55, 0.42, -0.08):
        pen.poly(star(x, 0.62, 0.13, 0.04, 4), (255, 255, 255), edge=False)


def glaciation_area(pen, t, icon):
    """Anillo de hielo: brotan del centro cristales de hielo afilados en todas direcciones."""
    for k in range(8):
        a = math.pi * 2 * k / 8 - math.pi / 2
        length = 0.92 if k % 2 == 0 else 0.62
        w = 0.17 if k % 2 == 0 else 0.13
        c, s = math.cos(a), math.sin(a)
        px, py = -s * w, c * w
        mx, my = length * 0.35 * c, length * 0.35 * s
        pen.poly([(px * 0.3, py * 0.3), (mx + px, my + py), (length * c, length * s), (mx - px, my - py), (-px * 0.3, -py * 0.3)], ICE[1])
        pen.poly([(mx * 0.6, my * 0.6), (mx + px * 0.35, my + py * 0.35), (length * 0.85 * c, length * 0.85 * s)], ICE[3], edge=False)
    pen.poly(star(0, 0, 0.2, 0.17, 6, math.pi / 6), ICE[2])
    pen.poly(star(0.55, -0.15, 0.13, 0.03, 4), (255, 255, 255), edge=False)
    pen.poly(star(-0.3, 0.5, 0.1, 0.025, 4), (255, 255, 255), edge=False)


def _bug_icon(pen, x, y, s, rot):
    """Bicho esquemático (como el de su partícula): cuerpo, cabeza, antenas y tres patas por lado."""
    c, si = math.cos(rot), math.sin(rot)

    def tr(px, py):
        return (x + (px * c - py * si) * s, y + (px * si + py * c) * s)
    for k, yy in enumerate((-0.1, 0.14, 0.38)):
        for side in (-1, 1):
            pen.line([tr(side * 0.25, yy), tr(side * 0.62, yy + (k - 1) * 0.18)], TOXIC[0], 0.11 * s)
    for side in (-1, 1):
        pen.line([tr(side * 0.08, -0.48), tr(side * 0.28, -0.78)], TOXIC[0], 0.09 * s)
    hx, hy = tr(0, -0.4)
    pen.ellipse(hx, hy, 0.22 * s, 0.2 * s, TOXIC[1])
    bx, by = tr(0, 0.12)
    pen.ellipse(bx, by, 0.36 * s, 0.4 * s, TOXIC[1])
    for yy in (0.02, 0.26):
        pen.line([tr(-0.2, yy), tr(0.2, yy)], TOXIC[0], 0.08 * s, edge=False)
    gx, gy = tr(-0.12, -0.02)
    pen.ellipse(gx, gy, 0.07 * s, 0.1 * s, TOXIC[3], edge=False)


def bugs_area(pen, t, icon):
    """Parásito: una nube tóxica en el centro y tres bichos que corren alrededor."""
    for x, y, r, col in [(-0.16, 0.08, 0.26, TOXIC[1]), (0.18, 0.1, 0.24, TOXIC[1]), (0.0, -0.1, 0.25, TOXIC[2]), (0.04, 0.22, 0.17, GAS[1])]:
        pen.ellipse(x, y, r, r * 0.9, col)
    pen.ellipse(-0.08, -0.08, 0.12, 0.08, TOXIC[3], edge=False)
    for k in range(3):
        a = math.pi * 2 * k / 3 - math.pi / 2
        _bug_icon(pen, 0.64 * math.cos(a), 0.64 * math.sin(a), 0.5, a + math.pi)


def judgment_area(pen, t, icon):
    """Juicio: una columna de luz baja del cielo sobre el sello dorado."""
    _area_ring(pen, LIGHT[0], LIGHT[2], cy=0.6, rx=0.85, ry=0.26)
    pen.poly([(-0.34, -1.0), (0.34, -1.0), (0.26, 0.6), (-0.26, 0.6)], LIGHT[2])
    pen.poly([(-0.14, -1.0), (0.14, -1.0), (0.1, 0.55), (-0.1, 0.55)], LIGHT[3], edge=False)
    pen.ellipse(0, 0.6, 0.3, 0.09, LIGHT[3], edge=False)
    for x, y, r in [(-0.62, -0.35, 0.14), (0.6, -0.6, 0.12), (0.62, 0.1, 0.09)]:
        pen.poly(star(x, y, r, r * 0.25, 4), LIGHT[1])
        pen.poly(star(x, y, r * 0.6, r * 0.15, 4), LIGHT[3], edge=False)


def shadows_area(pen, t, icon):
    """Tinieblas: un remolino de oscuridad con jirones en espiral y ojos que miran desde dentro."""
    pen.ellipse(0, 0, 0.82, 0.82, DARK[0])
    pen.ellipse(0, 0, 0.6, 0.6, DARK[1], edge=False)
    for k in range(4):
        a0 = math.pi * 2 * k / 4
        pts = [((0.12 + 0.72 * u) * math.cos(a0 - 2.0 * u), (0.12 + 0.72 * u) * math.sin(a0 - 2.0 * u)) for u in [i / 16 for i in range(17)]]
        _tapered(pen, pts, DARK[2], 0.07, 0.015, edge=False)
    pen.ellipse(0, 0, 0.16, 0.16, DARK[0], edge=False)
    for cx, cy in ((-0.32, -0.18), (0.3, 0.28)):
        for side in (-1, 1):
            pen.ellipse(cx + 0.08 * side, cy, 0.065, 0.045, EYES, edge=False)


def hemorrhage_area(pen, t, icon):
    """Hemorragia: la sangre revienta desde el centro en una salpicadura con gotas que salen."""
    pts = []
    for i in range(20):
        a = math.pi * 2 * i / 20
        r = 0.5 if i % 2 == 0 else 0.3 + 0.06 * ((i * 7) % 3)
        pts.append((r * math.cos(a), r * math.sin(a)))
    pen.poly(pts, BLOOD[1])
    pen.ellipse(0, 0, 0.26, 0.26, BLOOD[2], edge=False)
    for k in range(6):
        a = math.pi * 2 * k / 6 + 0.25
        d = 0.72
        pen.poly(teardrop(d * math.cos(a), d * math.sin(a), 0.1, 0.24, a + math.pi), BLOOD[1])
        pen.ellipse(d * math.cos(a) - 0.03, d * math.sin(a) - 0.03, 0.03, 0.03, BLOOD[3], edge=False)
    pen.ellipse(-0.1, -0.1, 0.07, 0.07, BLOOD[3], edge=False)


def cone_icon(pal, sparks=None):
    """Cono (columna 2): un abanico que sale de abajo a la izquierda, con las capas del color de
    su elemento y unas motas por dentro. [sparks] dibuja algo propio del elemento en cada mota."""
    def draw(pen, t, icon):
        ox, oy = -0.78, 0.62
        ang = -0.62  # hacia arriba a la derecha
        for k, (length, half, col) in enumerate([(1.6, 0.5, pal[0]), (1.35, 0.38, pal[1]), (1.0, 0.24, pal[2])]):
            pts = [(ox, oy)]
            for i in range(13):
                a = ang - half + 2 * half * i / 12
                pts.append((ox + length * math.cos(a), oy + length * math.sin(a)))
            pen.poly(pts, col, edge=k == 0)
        for d, da in [(0.55, 0.05), (0.9, -0.2), (1.1, 0.22), (1.3, -0.05)]:
            x, y = ox + d * math.cos(ang + da), oy + d * math.sin(ang + da)
            if sparks:
                sparks(pen, x, y)
            else:
                pen.ellipse(x, y, 0.07, 0.07, pal[3], edge=False)
    return draw


def _drop(pen, x, y):
    pen.poly(teardrop(x, y, 0.07, 0.16, -0.62 + math.pi), WATER[3], edge=False)


def _spark(pen, x, y):
    pen.poly(star(x, y, 0.13, 0.05, 4), (255, 255, 255), edge=False)


def _pebble(pen, x, y):
    pen.poly(star(x, y, 0.1, 0.07, 5, 0.3), STONE[3])


def _ember(pen, x, y):
    pen.ellipse(x, y, 0.07, 0.09, FIRE[3], edge=False)


def _eye(pen, x, y):
    pen.ellipse(x, y, 0.06, 0.04, EYES, edge=False)


def _gleam(pen, x, y):
    pen.poly(star(x, y, 0.14, 0.04, 4), (255, 255, 255), edge=False)


# Iconos de los conos (activas de nivel 4): cada uno con su concepto (ConeSpecial). Salen de abajo a
# la izquierda (el pájaro) hacia arriba a la derecha.
CONE_O = (-0.78, 0.62)
CONE_ANG = -0.62


def _cone_at(d, da):
    """Punto a [d] del pico, desviado [da] radianes del eje del cono."""
    return CONE_O[0] + d * math.cos(CONE_ANG + da), CONE_O[1] + d * math.sin(CONE_ANG + da)


def _snowflake(pen, x, y, r, rot, color):
    for k in range(6):
        a = rot + k * math.pi / 3
        pen.line([(x, y), (x + r * math.cos(a), y + r * math.sin(a))], color, 0.035)


def snow_cone(pen, t, icon):
    """Nevada: copos de nieve nítidos que se abren en abanico, más pequeños al final."""
    for d, da, r in [(0.45, 0.0, 0.34), (1.15, -0.3, 0.3), (1.2, 0.34, 0.24)]:
        x, y = _cone_at(d, da)
        arms = [[(x, y), (x + r * math.cos(0.3 + k * math.pi / 3), y + r * math.sin(0.3 + k * math.pi / 3))] for k in range(6)]
        tips = []
        for k in range(6):
            a = 0.3 + k * math.pi / 3
            bx, by = x + r * 0.6 * math.cos(a), y + r * 0.6 * math.sin(a)
            for sign in (-1, 1):
                ba = a + sign * 0.8
                tips.append([(bx, by), (bx + r * 0.3 * math.cos(ba), by + r * 0.3 * math.sin(ba))])
        for seg in arms + tips:
            pen.line(seg, ICE[0], 0.12)
        for seg in arms:
            pen.line(seg, (255, 255, 255), 0.06, edge=False)
        for seg in tips:
            pen.line(seg, (255, 255, 255), 0.05, edge=False)
    for d, da in [(0.85, 0.42), (0.8, -0.4), (1.6, 0.0)]:
        x, y = _cone_at(d, da)
        pen.ellipse(x, y, 0.05, 0.05, (255, 255, 255))


def storm_cone(pen, t, icon):
    """Tormenta en abanico: rayos quebrados que salen del pico y se abren en abanico."""
    for k, da in enumerate((-0.42, -0.14, 0.14, 0.42)):
        pts = []
        for i in range(7):
            d = 1.55 * i / 6
            x, y = _cone_at(d, da)
            off = 0 if i in (0, 6) else (0.09 if (i + k) % 2 else -0.09)
            nx, ny = -math.sin(CONE_ANG + da), math.cos(CONE_ANG + da)
            pts.append((x + nx * off, y + ny * off))
        pen.line(pts, ELECTRIC[1], 0.09)
        pen.line(pts, ELECTRIC[3], 0.03, edge=False)
    pen.poly(star(CONE_O[0] + 0.05, CONE_O[1] - 0.05, 0.2, 0.08, 4), ELECTRIC[3])


def infinity_cone(pen, t, icon):
    """Corriente infinita: un infinito de viento con flechas que marcan el sentido del flujo y una hojita."""
    def pt(u, a=0.82):
        d = 1 + math.sin(u) ** 2
        return a * math.cos(u) / d, 0.9 * a * math.sin(u) * math.cos(u) / d
    path = [pt(2 * math.pi * i / 60) for i in range(61)]
    pen.line(path, WIND[1], 0.16)
    pen.line(path, WIND[3], 0.05, edge=False)
    for u in (0.5, math.pi + 0.5):
        (x1, y1), (x2, y2) = pt(u), pt(u + 0.25)
        a = math.atan2(y2 - y1, x2 - x1)
        pen.poly([(x2 + 0.16 * math.cos(a), y2 + 0.16 * math.sin(a)),
                  (x2 + 0.11 * math.cos(a + 2.4), y2 + 0.11 * math.sin(a + 2.4)),
                  (x2 + 0.11 * math.cos(a - 2.4), y2 + 0.11 * math.sin(a - 2.4))], WIND[3])
    leaf = [(0.0 + 0.16 * math.cos(math.pi * i / 10), -0.55 + 0.08 * math.sin(math.pi * i / 10)) for i in range(11)] + \
           [(0.0 + 0.16 * math.cos(math.pi * i / 10), -0.55 - 0.08 * math.sin(math.pi * i / 10)) for i in range(10, -1, -1)]
    pen.poly([(x * math.cos(0.5) - (y + 0.55) * math.sin(0.5), x * math.sin(0.5) + (y + 0.55) * math.cos(0.5) - 0.55) for x, y in leaf], LEAF[2])


def deflagration_cone(pen, t, icon):
    """Deflagración: un frente de llamas en arco al final del abanico, con humo detrás."""
    for d, da in [(0.45, 0.1), (0.7, -0.2), (0.6, 0.3)]:
        x, y = _cone_at(d, da)
        pen.ellipse(x, y, 0.17, 0.15, (110, 100, 100))
    for da in (-0.45, -0.15, 0.15, 0.45):
        x, y = _cone_at(1.25, da)
        flame(x, y + 0.12, 0.16, 0.5, t + da, FIRE, pen)


def pellet_cone(pen, t, icon):
    """Perdigonada: piedras que salen del pico abiertas en abanico, con rayas de velocidad."""
    for k, (d, da, r) in enumerate([(0.7, -0.3, 0.12), (0.85, 0.05, 0.13), (1.25, -0.15, 0.14), (1.35, 0.3, 0.13), (1.05, 0.38, 0.11), (1.5, 0.0, 0.12)]):
        x, y = _cone_at(d, da)
        tx, ty = _cone_at(d - 0.35, da)
        pen.line([(tx, ty), (x, y)], DIRT[3], 0.03, edge=False)
        pen.poly(rock_points(x, y, r, k), STONE[1 + k % 2])
    pen.ellipse(CONE_O[0] + 0.05, CONE_O[1] - 0.05, 0.16, 0.13, DIRT[2])


def solar_cone(pen, t, icon):
    """Estallido solar: un abanico de rayos dorados que nace de un destello de sol."""
    pts = [CONE_O] + [_cone_at(1.55, -0.5 + i / 12) for i in range(13)]
    pen.poly(pts, LIGHT[2])
    for da in (-0.36, -0.12, 0.12, 0.36):
        pen.line([CONE_O, _cone_at(1.5, da)], LIGHT[3], 0.04, edge=False)
    pen.poly(star(CONE_O[0] + 0.08, CONE_O[1] - 0.08, 0.3, 0.12, 8), LIGHT[1])
    pen.ellipse(CONE_O[0] + 0.08, CONE_O[1] - 0.08, 0.1, 0.1, LIGHT[3], edge=False)


def tendrils_cone(pen, t, icon):
    """Zarcillos de oscuridad: tres tentáculos de sombra que serpentean desde el pico."""
    for k, (da, amp, ph) in enumerate(((-0.35, 0.12, 0.0), (0.0, 0.15, 1.8), (0.35, 0.12, 3.5))):
        pts = []
        for i in range(21):
            u = i / 20
            x, y = _cone_at(1.5 * u, da)
            side = amp * u * math.sin(2 * math.pi * 1.5 * u + ph)
            nx, ny = -math.sin(CONE_ANG + da), math.cos(CONE_ANG + da)
            pts.append((x + nx * side, y + ny * side))
        for i in range(len(pts) - 1):
            pen.line(pts[i:i + 2], DARK[1], 0.16 * (1 - 0.75 * i / 20))
        pen.line(pts[:16], DARK[3], 0.025, edge=False)


def fangs_cone(pen, t, icon):
    """Fauces: tres zarpazos de garra de rapaz, curvos y afilados en las puntas, con gotas."""
    for k in range(3):
        off = (k - 1) * 0.36
        pts = []
        for j in range(15):
            u = j / 14
            x = -0.55 + 1.05 * u - off * 0.7
            y = -0.55 + 1.05 * u + off * 0.7 - 0.2 * math.sin(math.pi * u)
            pts.append((x, y))
        for j in range(len(pts) - 1):
            w = 0.04 + 0.16 * math.sin(math.pi * (j + 0.5) / (len(pts) - 1))
            pen.line(pts[j:j + 2], BLOOD[1], w)
        for j in range(len(pts) - 1):
            w = 0.015 + 0.05 * math.sin(math.pi * (j + 0.5) / (len(pts) - 1))
            pen.line(pts[j:j + 2], (255, 225, 220), w, edge=False)
    for x, y, r in [(0.62, 0.05, 0.06), (0.7, 0.35, 0.045), (-0.1, 0.62, 0.05)]:
        blood_drop(pen, x, y, r, BLOOD[1])


CONES = [
    ("fire_cone", deflagration_cone),
    ("water_cone", snow_cone),
    ("air_cone", infinity_cone),
    ("electric_cone", storm_cone),
    ("earth_cone", pellet_cone),
    ("blood_cone", fangs_cone),
    ("darkness_cone", tendrils_cone),
    ("light_cone", solar_cone),
]


SKILLS = [
    ("fire_burn", fireball),
    ("fire_tongues", fire_tongues),
    ("fire_heat_laser", heat_laser),
    ("fire_torch", torch),
    ("fire_tower", tower_area),
    ("water_slow", water_shot),
    ("water_tide", water_tide),
    ("water_ice_needle", ice_needle),
    ("water_healing", healing),
    ("water_glaciation", glaciation_area),
    ("air_static", static),
    ("air_megaspark", megaspark),
    ("air_zephyr", zephyr),
    ("air_tornado", tornado),
    ("earth_rock", roots),
    ("earth_stone", stone),
    ("earth_sand", sand),
    ("earth_petrify", petrify),
    ("earth_bugs", bugs_area),
    ("fire_purgatory", purgatory),
    ("water_frost_touch", frost_touch),
    ("earth_meteor_shower", meteor_shower),
    ("air_chain_lightning", chain_lightning),
    ("air_blizzard", blizzard),
    # Las básicas de aire, electricidad, luz, oscuridad y sangre: su icono propio de disparo (antes,
    # el de su elemento, el mismo que su pasiva 1).
    ("air_gust", gust_shot),
    ("electric_bolt", bolt_shot),
    ("light_glare", glare_shot),
    ("darkness_shade", shade_shot),
    ("blood_leech", leech_shot),
    ("air_gale", gale),
    ("air_cyclone", cyclone_area),
    ("electric_storm", storm_area),
    ("electric_spark", spark),
    ("blood_fang", blood_fang),
    ("blood_charm", blood_charm),
    ("blood_bind", blood_bind),
    ("blood_hemorrhage", hemorrhage_area),
    ("blood_vampirism", blood_vampirism),
    ("darkness_orb", dark_orb),
    ("darkness_nightmare", nightmare),
    ("darkness_drain", drain),
    ("darkness_shadows", shadows_area),
    ("darkness_clone", dark_clone),
    ("light_flash", flash),
    ("light_spear", light_spear),
    ("light_sacred_aura", sacred_aura),
    ("light_judgment", judgment_area),
    ("light_prism", prism),
] + CONES


# Habilidades cuya hoja de partícula se genera con Forge (tools/skill_sprites/forge_sheet.py).
FORGE_SHEETS = {"fire_burn"}


def render(fn, size, t, icon, outline):
    big = Image.new("RGBA", (size * SS, size * SS), (0, 0, 0, 0))
    fn(Pen(big, outline), t, icon)
    return big.resize((size, size), Image.LANCZOS)


def crossed_swords():
    big = Image.new("RGBA", (ICON * SS, ICON * SS), (0, 0, 0, 0))
    pen = Pen(big, 0.035)
    steel, shine, hilt, gold = (190, 200, 215), (245, 250, 255), (120, 70, 35), (240, 190, 60)
    for sign in (-1, 1):
        # Hoja de abajo-lado a arriba-lado opuesto.
        def rot(x, y):
            c, s = math.cos(sign * math.pi / 4), math.sin(sign * math.pi / 4)
            return (x * c - y * s, x * s + y * c)
        blade = [rot(-0.09, 0.35), rot(-0.09, -0.75), rot(0, -0.92), rot(0.09, -0.75), rot(0.09, 0.35)]
        pen.poly(blade, steel)
        pen.poly([rot(0.0, 0.3), rot(0.0, -0.78), rot(0.05, -0.72), rot(0.05, 0.3)], shine, edge=False)
        pen.poly([rot(-0.28, 0.35), rot(0.28, 0.35), rot(0.28, 0.46), rot(-0.28, 0.46)], gold)
        pen.poly([rot(-0.07, 0.46), rot(0.07, 0.46), rot(0.07, 0.78), rot(-0.07, 0.78)], hilt)
        cx, cy = rot(0, 0.86)
        pen.ellipse(cx, cy, 0.1, 0.1, gold)
    return big.resize((ICON, ICON), Image.LANCZOS)


def shield_swords():
    """Icono de combate (botón de combatir de la pantalla principal): dos espadas cruzadas sobre un
    escudo con borde dorado, cuartelado en rojo y azul y con un brillo."""
    N = ICON * SS
    big = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    pen = Pen(big, 0.035)
    gold, gold_dark = (240, 190, 60), (170, 115, 30)
    red, blue = (195, 45, 45), (45, 95, 185)

    def shield(scale, dy=0.0):
        """Contorno de escudo clásico: arriba casi recto y abajo en punta."""
        top = [(-0.7 + 1.4 * i / 12, -0.7 + 0.06 * math.sin(math.pi * i / 12)) for i in range(13)]
        side = []
        for i in range(1, 17):
            u = i / 16
            side.append((0.7 * (1 - u ** 2.2), -0.7 + 1.55 * u ** 0.85))
        pts = top + side + [(-x, y) for x, y in reversed(side[:-1])]
        return [(x * scale, y * scale + dy) for x, y in pts]

    pen.poly(shield(1.0, 0.0), gold)
    # Interior: cuartelado pintado en una capa y recortado con la forma del escudo.
    inner = shield(0.84, -0.02)
    mask = Image.new("L", (N, N), 0)
    ImageDraw.Draw(mask).polygon([pen.p(x, y) for x, y in inner], fill=255)
    layer = Image.new("RGBA", (N, N), blue + (255,))
    lp = Pen(layer, 0)
    lp.poly([(-1, -1), (0, -1), (0, 0.05), (-1, 0.05)], red, edge=False)
    lp.poly([(0, 0.05), (1, 0.05), (1, 1), (0, 1)], red, edge=False)
    lp.line([(0, -1), (0, 1)], gold_dark, 0.06, edge=False)
    lp.line([(-1, 0.05), (1, 0.05)], gold_dark, 0.06, edge=False)
    lp.poly([(-0.55, -0.62), (-0.1, -0.66), (-0.52, -0.2)], (255, 255, 255, 70), edge=False)
    big.paste(layer, (0, 0), mask)

    # Las espadas, encima.
    steel, shine, hilt = (205, 212, 225), (245, 248, 255), (120, 70, 35)
    for sign in (-1, 1):
        def rot(x, y):
            c, s = math.cos(sign * math.pi / 4), math.sin(sign * math.pi / 4)
            return (x * c - y * s, x * s + y * c)
        blade = [rot(-0.075, 0.42), rot(-0.075, -0.8), rot(0, -0.96), rot(0.075, -0.8), rot(0.075, 0.42)]
        pen.poly(blade, steel)
        pen.poly([rot(0.0, 0.38), rot(0.0, -0.82), rot(0.035, -0.77), rot(0.035, 0.38)], shine, edge=False)
        pen.poly([rot(-0.25, 0.42), rot(0.25, 0.42), rot(0.25, 0.52), rot(-0.25, 0.52)], gold)
        pen.poly([rot(-0.06, 0.52), rot(0.06, 0.52), rot(0.06, 0.8), rot(-0.06, 0.8)], hilt)
        cx, cy = rot(0, 0.87)
        pen.ellipse(cx, cy, 0.09, 0.09, gold)
    return big.resize((ICON, ICON), Image.LANCZOS)


def main(only=None):
    """Genera todo; con [only] (un elemento, p. ej. "blood"), solo lo de ese elemento."""
    def wanted(name):
        # "cone": solo los iconos de los conos.
        if only == "cone":
            return name.endswith("_cone")
        return only is None or name == only or name.startswith(only + "_")

    for skill_id, icon in SKILLS:
        if wanted(skill_id):
            render(icon, ICON, 0.1, True, 0.035).save(os.path.join(OUT, f"skill_icon_{skill_id}.png"), optimize=True)
    for skill_id, rows in particles.SKILL_SHEETS.items():
        if skill_id in FORGE_SHEETS or not wanted(skill_id):
            continue  # su hoja la monta forge_sheet.py con frames de Forge
        particles.sheet(rows, particles.frame_for(skill_id)).save(os.path.join(OUT, f"skill_{skill_id}.png"), optimize=True)
    # Hojas auxiliares de luz cargada (absorción): `python3 generate_skills.py absorb` genera solo estas.
    for skill_id, rows in particles.ABSORB_SHEETS.items():
        if only == "absorb" or wanted(skill_id):
            particles.sheet(rows, particles.frame_for(skill_id)).save(os.path.join(OUT, f"skill_{skill_id}_absorb.png"), optimize=True)
    for skill_id, rows in particles.REBOUND_SHEETS.items():
        if wanted(skill_id):
            particles.sheet(rows, particles.frame_for(skill_id)).save(os.path.join(OUT, f"skill_{skill_id}_rebound.png"), optimize=True)
    # Hojas de las mejoras del árbol (Bruma, Estática, Velocidad del rayo): `generate_skills.py upgrade`.
    for upgrade_id, rows in particles.UPGRADE_SHEETS.items():
        if only in (None, "upgrade"):
            particles.sheet(rows, particles.frame_for(upgrade_id)).save(os.path.join(OUT, f"upgrade_{upgrade_id}.png"), optimize=True)
    if only == "upgrade":
        print(f"Generado (upgrade) en {os.path.relpath(OUT, ROOT)}")
        return
    if only == "absorb":
        print(f"Generado (absorb) en {os.path.relpath(OUT, ROOT)}")
        return
    for element, rows in particles.ELEMENT_SHEETS.items():
        if wanted(element):
            particles.sheet(rows, particles.frame_for(element)).save(os.path.join(OUT, f"skill_{element}.png"), optimize=True)
    # Iconos de elemento dibujados aquí (los usan también sus pasivas 1: Descarga y Espinas).
    for element, fn in (("electric", electric_element), ("blood", blood_element)):
        if wanted(element):
            render(fn, ICON, 0.1, True, 0.035).save(os.path.join(OUT, f"ui_element_{element}.png"), optimize=True)
    if only is None:
        crossed_swords().save(os.path.join(OUT, "ui_skills.png"), optimize=True)
    # Icono de combatir (pantalla principal): `python3 generate_skills.py combat` genera solo este.
    if only in (None, "combat"):
        shield_swords().save(os.path.join(OUT, "ui_combat.png"), optimize=True)
    print(f"Generado ({only or 'todo'}) en {os.path.relpath(OUT, ROOT)}")


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else None)
