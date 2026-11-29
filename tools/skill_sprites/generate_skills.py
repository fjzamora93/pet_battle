#!/usr/bin/env python3
"""Genera los assets de las 16 habilidades de combate (ver docs/habilidades.md).

Uso:
    python3 tools/skill_sprites/generate_skills.py

Para cada habilidad dibuja, con las mismas formas vectoriales:
- su hoja de partícula `skill_<id>.png` (frames de 32 px, como las hojas de elemento: fila 0 el
  proyectil volando hacia la derecha en 4 frames, fila 1 el impacto en 4 frames);
- su icono `skill_icon_<id>.png` (192 px, con contorno oscuro como los iconos ui_*).

Además, `ui_skills.png`: el icono de dos espadas cruzadas del botón de habilidades.
Todo se dibuja a mayor tamaño y se reduce, para que los bordes salgan suaves. Solo necesita Pillow.
"""
import math
import os

from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
OUT = os.path.join(ROOT, "composeApp", "src", "commonMain", "composeResources", "drawable")

FRAME = 32  # px de un frame en la hoja (SkillSheet.FRAME en el juego)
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


# --- Formas de cada habilidad: draw(pen, t, icon) -------------------------------------------
# t es la fase de la animación (0..1). En las hojas el proyectil vuela hacia la derecha.

def fireball(pen, t, icon):
    tail = 0.55 + 0.1 * math.sin(t * 2 * math.pi)
    pen.poly([(-0.05, -0.38), (-0.05 - tail - 0.3, 0.0), (-0.05, 0.38)], FIRE[1])
    pen.poly([(-0.05, -0.22), (-0.05 - tail, 0.0), (-0.05, 0.22)], FIRE[2], edge=False)
    pen.ellipse(0.15, 0, 0.45, 0.45, FIRE[1])
    pen.ellipse(0.2, -0.04, 0.3, 0.3, FIRE[2], edge=False)
    pen.ellipse(0.25, -0.08, 0.14, 0.14, FIRE[3], edge=False)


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


def fire_tower(pen, t, icon):
    pen.poly([(-0.32, 0.9), (-0.22, -0.2), (0.22, -0.2), (0.32, 0.9)], FIRE[0])
    pen.poly([(-0.18, 0.85), (-0.1, -0.15), (0.1, -0.15), (0.18, 0.85)], FIRE[2], edge=False)
    flame(0, -0.05, 0.42, 0.85, t, FIRE, pen)


def water_shot(pen, t, icon):
    wob = 0.04 * math.sin(t * 2 * math.pi)
    pen.poly(teardrop(-0.05, 0, 0.42 + wob, 0.85, 0), WATER[1])
    pen.ellipse(-0.18, -0.14, 0.12, 0.08, WATER[3], edge=False)
    for i in range(3):
        pen.ellipse(-0.7 - i * 0.18, 0.25 * math.sin(t * 6 + i * 2), 0.06, 0.06, WATER[2], edge=False)


def ice_needle(pen, t, icon):
    pen.poly([(-0.9, 0), (-0.1, -0.2), (0.9, 0), (-0.1, 0.2)], ICE[1])
    pen.poly([(-0.6, 0), (-0.1, -0.08), (0.7, 0), (-0.1, 0.06)], ICE[3], edge=False)
    if t % 0.5 < 0.25:
        pen.poly(star(0.55, -0.25, 0.14, 0.04, 4), ICE[3], edge=False)


def healing(pen, t, icon):
    pen.ellipse(0, 0, 0.62, 0.62, HEAL[1])
    pen.ellipse(-0.1, -0.12, 0.42, 0.42, HEAL[2], edge=False)
    pen.poly([(-0.12, -0.42), (0.12, -0.42), (0.12, -0.12), (0.42, -0.12), (0.42, 0.12), (0.12, 0.12),
              (0.12, 0.42), (-0.12, 0.42), (-0.12, 0.12), (-0.42, 0.12), (-0.42, -0.12), (-0.12, -0.12)], HEAL[3])
    for i in range(4):
        a = t * 2 * math.pi + i * math.pi / 2
        pen.poly(star(0.82 * math.cos(a), 0.82 * math.sin(a), 0.14, 0.05, 4), HEAL[3], edge=False)


def glaciation(pen, t, icon):
    rot = t * math.pi / 3
    for i in range(6):
        a = rot + i * math.pi / 3
        x, y = 0.85 * math.cos(a), 0.85 * math.sin(a)
        pen.line([(0, 0), (x, y)], ICE[1], 0.16)
        for s in (0.45, 0.65):
            bx, by = s * math.cos(a), s * math.sin(a)
            for sign in (-1, 1):
                b = a + sign * math.pi / 4
                pen.line([(bx, by), (bx + 0.22 * math.cos(b), by + 0.22 * math.sin(b))], ICE[1], 0.1)
    for i in range(6):
        a = rot + i * math.pi / 3
        pen.line([(0, 0), (0.8 * math.cos(a), 0.8 * math.sin(a))], ICE[3], 0.06, edge=False)
    pen.ellipse(0, 0, 0.2, 0.2, ICE[2])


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
    wob = math.sin(t * 2 * math.pi) * 0.08
    pts = [(-0.9, 0.5), (-0.5, 0.1 + wob), (-0.1, 0.35 - wob), (0.3, -0.05 + wob), (0.75, -0.35)]
    pen.line(pts, DIRT[1], 0.2)
    pen.line([(-0.5, 0.1 + wob), (-0.35, -0.35)], DIRT[1], 0.12)
    pen.line([(0.3, -0.05 + wob), (0.5, 0.35)], DIRT[1], 0.12)
    for (x, y, a) in [(-0.35, -0.42, -0.6), (0.52, 0.42, 0.8), (0.8, -0.45, -0.3), (-0.1, 0.42, 1.2)]:
        pen.poly(teardrop(x, y, 0.1, 0.24, a), LEAF[2])


def petrify(pen, t, icon):
    pen.poly([(-0.55, 0.7), (-0.7, 0.0), (-0.35, -0.55), (0.0, -0.8), (0.4, -0.5), (0.7, 0.05), (0.5, 0.7)], STONE[1])
    pen.poly([(-0.3, 0.55), (-0.45, 0.0), (-0.2, -0.4), (0.05, -0.55), (0.25, -0.3), (0.1, 0.1)], STONE[2], edge=False)
    crack = [(0.0, -0.75), (-0.08, -0.3), (0.12, 0.0), (-0.05, 0.35), (0.08, 0.68)]
    pen.line(crack, STONE[0], 0.07, edge=False)
    if t % 0.5 < 0.25:
        pen.poly(star(0.45, -0.55, 0.16, 0.05, 4), STONE[3], edge=False)


def bug(pen, t, icon):
    flap = 0.18 * math.sin(t * 2 * math.pi * 2)
    for sign in (-1, 1):
        for k in range(3):
            x = -0.25 + k * 0.25
            pen.line([(x, 0.1), (x + 0.1 * sign * 0, 0.1 + 0.55 * sign)], DIRT[0], 0.07)
    pen.ellipse(-0.2, -0.38 - flap, 0.35, 0.18, (220, 240, 255, 200), edge=False)
    pen.ellipse(0.1, -0.4 + flap, 0.35, 0.18, (220, 240, 255, 200), edge=False)
    pen.ellipse(0.0, 0.1, 0.5, 0.36, LEAF[1])
    pen.line([(0.0, -0.22), (0.0, 0.44)], LEAF[0], 0.05, edge=False)
    pen.ellipse(0.55, 0.05, 0.2, 0.18, DIRT[0])
    pen.ellipse(0.62, 0.0, 0.05, 0.05, (255, 255, 255), edge=False)
    for k in range(3):
        pen.ellipse(-0.25 + k * 0.2, 0.05 + 0.1 * (k % 2), 0.05, 0.05, LEAF[3], edge=False)


# Impactos: estallido con la paleta y la forma de cada familia.
def burst(pal, kind):
    def draw(pen, t, icon):
        r = 0.25 + 0.65 * t
        alpha = int(255 * (1 - 0.6 * t))
        if kind == "star":
            pen.poly(star(0, 0, r, r * 0.45, 8, t), pal[1] + (alpha,), edge=False)
            pen.poly(star(0, 0, r * 0.6, r * 0.28, 8, t + 0.3), pal[3] + (alpha,), edge=False)
        elif kind == "splash":
            for i in range(7):
                a = i * 2 * math.pi / 7
                pen.ellipse(r * math.cos(a), r * math.sin(a), 0.14 * (1 - t) + 0.05, 0.14 * (1 - t) + 0.05, pal[2] + (alpha,), edge=False)
            pen.ellipse(0, 0, r * 0.45, r * 0.3, pal[1] + (alpha,), edge=False)
        elif kind == "spark":
            for i in range(6):
                a = i * math.pi / 3 + t
                pen.line([(0.15 * math.cos(a), 0.15 * math.sin(a)), (r * math.cos(a), r * math.sin(a))], pal[1] + (alpha,), 0.1, edge=False)
            pen.ellipse(0, 0, 0.25 * (1 - t) + 0.08, 0.25 * (1 - t) + 0.08, pal[3] + (alpha,), edge=False)
        else:  # dust
            for i in range(6):
                a = i * math.pi / 3 + 0.4
                pen.ellipse(r * 0.8 * math.cos(a), r * 0.6 * math.sin(a) + 0.1, 0.22, 0.18, pal[2] + (alpha,), edge=False)
            pen.ellipse(0, 0.1, r * 0.5, r * 0.35, pal[1] + (alpha,), edge=False)
    return draw


SKILLS = [
    ("fire_fireball", fireball, burst(FIRE, "star")),
    ("fire_heat_laser", heat_laser, burst(FIRE, "spark")),
    ("fire_torch", torch, burst(FIRE, "star")),
    ("fire_tower", fire_tower, burst(FIRE, "star")),
    ("water_shot", water_shot, burst(WATER, "splash")),
    ("water_ice_needle", ice_needle, burst(ICE, "spark")),
    ("water_healing", healing, burst(HEAL, "splash")),
    ("water_glaciation", glaciation, burst(ICE, "splash")),
    ("air_static", static, burst(ELECTRIC, "spark")),
    ("air_megaspark", megaspark, burst(ELECTRIC, "spark")),
    ("air_zephyr", zephyr, burst(WIND, "dust")),
    ("air_tornado", tornado, burst(WIND, "dust")),
    ("earth_stone", stone, burst(DIRT, "dust")),
    ("earth_roots", roots, burst(LEAF, "dust")),
    ("earth_petrify", petrify, burst(STONE, "dust")),
    ("earth_bugs", bug, burst(LEAF, "star")),
]


# Habilidades cuya hoja de partícula se genera con Forge (tools/skill_sprites/forge_sheet.py).
FORGE_SHEETS = {"fire_fireball"}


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


def main():
    for skill_id, projectile, impact in SKILLS:
        if skill_id in FORGE_SHEETS:
            # Su hoja la monta forge_sheet.py con frames de Forge; aquí solo se hace el icono.
            render(projectile, ICON, 0.1, True, 0.035).save(os.path.join(OUT, f"skill_icon_{skill_id}.png"), optimize=True)
            continue
        sheet = Image.new("RGBA", (FRAME * 4, FRAME * 2), (0, 0, 0, 0))
        for i in range(4):
            sheet.alpha_composite(render(projectile, FRAME, i / 4, False, 0.0), (i * FRAME, 0))
            sheet.alpha_composite(render(impact, FRAME, i / 3, False, 0.0), (i * FRAME, FRAME))
        sheet.save(os.path.join(OUT, f"skill_{skill_id}.png"), optimize=True)
        render(projectile, ICON, 0.1, True, 0.035).save(os.path.join(OUT, f"skill_icon_{skill_id}.png"), optimize=True)
    crossed_swords().save(os.path.join(OUT, "ui_skills.png"), optimize=True)
    print(f"{len(SKILLS)} habilidades + ui_skills.png en {os.path.relpath(OUT, ROOT)}")


if __name__ == "__main__":
    main()
