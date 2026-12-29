#!/usr/bin/env python3
"""
Monta la hoja de partícula de una habilidad a partir de frames generados con Forge (Flux).

Los frames fuente están en tools/skill_sprites/forge/<id>_<n>.png (1024 px, fondo blanco,
proyectil mirando a la derecha). El primero se generó con txt2img y los demás con img2img
sobre él (denoising 0,45) para que la forma se mantenga y solo cambien las llamas.

Uso:
    python3 tools/skill_sprites/forge_sheet.py fire_burn

Hoja resultante (skill_<id>.png): particles.COLUMNS columnas y las filas de particles.ROWS, de
particles.FRAME px. Fila 0: el proyectil en bucle; entre cada par de frames de Forge se intercala
un fundido de los dos, para tener 6 frames distintos con solo 3 fuentes (1, 1-2, 2, 2-3, 3, 3-1),
y se añaden unas chispas que se desprenden por detrás. Las demás filas (impacto, estado,
estallido...), las de particles.py.
"""
import math
import os
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE.parent / "ui_icons"))
import generate_skills as gs  # noqa: E402
import particles as pt  # noqa: E402
from generate_ui_forge import cut_out  # noqa: E402

FRAME = pt.FRAME
COLUMNS = pt.COLUMNS
MARGIN = 2     # px libres a cada lado del proyectil


def embers(t):
    """Chispas que se quedan atrás del proyectil (en bucle con la fase [t])."""
    def draw(L, _t, rnd):
        for k in range(3):
            u = (t + k / 3) % 1
            y = 0.22 * math.sin(math.pi * 2 * (u + k / 3))
            L.over.circle(-0.55 - 0.4 * u, y, 0.05 * (1 - u) + 0.02, pt.FIRE[2], 1 - u)
    return draw


def main():
    skill_id = sys.argv[1]
    if skill_id in gs.scenario_sheets():
        # Su hoja ya viene de Scenario: no se pisa (borra scenario/skill_<id>.png para volver a Forge).
        print("se queda la hoja de Scenario:", skill_id)
        return
    sources = sorted((HERE / "forge").glob(f"{skill_id}_*.png"))
    frames = [cut_out(Image.open(f).convert("RGB")) for f in sources]
    # Recorte común a todos los frames: así el proyectil no "salta" entre uno y otro.
    boxes = [f.getchannel("A").point(lambda v: 255 if v > 20 else 0).getbbox() for f in frames]
    box = (min(b[0] for b in boxes), min(b[1] for b in boxes),
           max(b[2] for b in boxes), max(b[3] for b in boxes))
    w, h = box[2] - box[0], box[3] - box[1]
    scale = (FRAME - 2 * MARGIN) / max(w, h)
    size = (round(w * scale), round(h * scale))
    small = [f.crop(box).resize(size, Image.LANCZOS) for f in frames]

    # Frames de Forge con un fundido entre cada par consecutivo (en bucle).
    loop = []
    for i, f in enumerate(small):
        loop.append(f)
        loop.append(Image.blend(f, small[(i + 1) % len(small)], 0.5))
    loop = (loop * COLUMNS)[:COLUMNS]

    # Las demás filas (impacto, estado, estallido...), las de particles.py; la del proyectil, la de Forge.
    sheet = pt.skill_sheet(skill_id)
    for col in range(COLUMNS):
        t = col / COLUMNS
        sheet.alpha_composite(pt.render(embers(t), t), (col * FRAME, 0))
        sheet.alpha_composite(loop[col], (col * FRAME + (FRAME - size[0]) // 2, (FRAME - size[1]) // 2))
    out = os.path.join(gs.OUT, f"skill_{skill_id}.png")
    sheet.save(out, optimize=True)
    print("ok", os.path.relpath(out, gs.ROOT), sheet.size)


if __name__ == "__main__":
    main()
