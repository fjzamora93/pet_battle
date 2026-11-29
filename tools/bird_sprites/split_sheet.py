#!/usr/bin/env python3
"""Trocea una hoja de sprites de pájaro sobre fondo oscuro (por ejemplo, las que genera Meshy:
una animación por fila, pájaros mirando a la izquierda) en una imagen transparente por
animación, en el formato del modo `frames` de build_grid.py: rejilla de 4 columnas de casillas
cuadradas, frames en orden de lectura y mirando a la derecha.

Uso:
    python3 tools/bird_sprites/split_sheet.py HOJA.png CARPETA vuelo=0 reposo=1 andar=2 \\
        mirar_arriba=3 descansar=4 dormir=4 despegue=5 aterrizaje=6,7

Cada argumento `nombre=filas` dice qué filas de la hoja (contadas desde 0, de arriba abajo)
forman la animación `nombre`; varias filas se encadenan en orden y una fila puede repetirse en
varias animaciones (p. ej. si la hoja no trae "dormir"). El fondo se quita con extract_frames.py
(los huecos oscuros dentro del pájaro, como el ojo, se conservan). Todas las animaciones usan
el mismo tamaño de casilla, con cada pájaro centrado y apoyado en el borde de abajo, para que
build_grid.py los escale igual.
"""
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from extract_frames import extract  # noqa: E402

COLUMNS = 4
PAD = 8  # margen alrededor del pájaro más grande


def main(sheet, folder, specs):
    rows = extract(sheet)
    print(f"{sheet}: {len(rows)} filas, frames por fila {[len(r) for r in rows]}")
    animations = {}
    for spec in specs:
        name, row_list = spec.split("=")
        animations[name] = [im for r in row_list.split(",") for im in rows[int(r)]]
    cell = max(max(im.width, im.height) for frames in animations.values() for im in frames) + 2 * PAD
    os.makedirs(folder, exist_ok=True)
    for name, frames in animations.items():
        n_rows = -(-len(frames) // COLUMNS)
        out = Image.new("RGBA", (COLUMNS * cell, n_rows * cell), (0, 0, 0, 0))
        for i, im in enumerate(frames):
            # La hoja los trae mirando a la izquierda; build_grid.py los quiere a la derecha.
            im = im.transpose(Image.FLIP_LEFT_RIGHT)
            x = (i % COLUMNS) * cell + (cell - im.width) // 2
            y = (i // COLUMNS) * cell + cell - PAD - im.height
            out.alpha_composite(im, (x, y))
        path = os.path.join(folder, f"{name}.png")
        out.save(path, optimize=True)
        print(f"  {path}: {len(frames)} frames, casillas de {cell} px")


if __name__ == "__main__":
    if len(sys.argv) < 4:
        sys.exit(__doc__)
    main(sys.argv[1], sys.argv[2], sys.argv[3:])
