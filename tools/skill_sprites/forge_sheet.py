#!/usr/bin/env python3
"""
Monta la hoja de partícula de una habilidad a partir de frames generados con Forge (Flux).

Los frames fuente están en tools/skill_sprites/forge/<id>_<n>.png (1024 px, fondo blanco,
proyectil mirando a la derecha). El primero se generó con txt2img y los demás con img2img
sobre él (denoising 0,45) para que la forma se mantenga y solo cambien las llamas.

Uso:
    python3 tools/skill_sprites/forge_sheet.py fire_fireball

Hoja resultante (skill_<id>.png): 4 columnas x 2 filas de FRAME px (el juego deduce el tamaño
del frame del ancho de la hoja). Fila 0: proyectil en ping-pong 1,2,3,2. Fila 1: impacto,
dibujado con el mismo generador vectorial que el resto (generate_skills.py), con contorno.
"""
import os
import sys
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
sys.path.insert(0, str(HERE.parent / "ui_icons"))
import generate_skills as gs  # noqa: E402
from generate_ui_forge import cut_out  # noqa: E402

FRAME = 64     # px de cada frame en la hoja
MARGIN = 2     # px libres a cada lado del proyectil


def main():
    skill_id = sys.argv[1]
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

    order = [0, 1, 2, 1] if len(small) == 3 else [i % len(small) for i in range(4)]
    impact = dict((s[0], s[2]) for s in gs.SKILLS)[skill_id]
    sheet = Image.new("RGBA", (FRAME * 4, FRAME * 2), (0, 0, 0, 0))
    for col, i in enumerate(order):
        sheet.alpha_composite(small[i], (col * FRAME + (FRAME - size[0]) // 2, (FRAME - size[1]) // 2))
        sheet.alpha_composite(gs.render(impact, FRAME, col / 3, False, 0.03), (col * FRAME, FRAME))
    out = os.path.join(gs.OUT, f"skill_{skill_id}.png")
    sheet.save(out, optimize=True)
    print("ok", os.path.relpath(out, gs.ROOT), sheet.size)


if __name__ == "__main__":
    main()
