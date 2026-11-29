#!/usr/bin/env python3
"""Prepara la hoja de una especie (`pet_<especie>.png`) a partir de una hoja de Meshy sobre
fondo negro con la misma disposición que la del pájaro de referencia (8 filas: 8, 8, 9, 11, 11,
8, 3 y 4 frames; las filas 6 y 7, con las patas recogidas, ya vienen hechas).

Uso:
    python3 tools/bird_sprites/species_sheet_black.py <fuente.png> <salida.png> [solid]

[solid] cambia SOLID para esa fuente: si el fondo trae manchas más claras de lo normal que se
pegan a algún pájaro, se sube (el arrendajo usa 26). Bajarlo solo hace falta para pájaros
muy oscuros (el cuervo, con el valor por defecto).

1. Quita el fondo negro. No vale un umbral de brillo, porque hay pájaros casi negros (el
   cuervo): se toma como pájaro todo lo que pasa de SOLID y está unido a algo claro
   (de SEED para arriba), con los huecos del cuerpo rellenos. Las sombras difusas del fondo
   (más oscuras que SOLID) quedan fuera. En el contorno (EDGE px) la opacidad sale de
   comparar el brillo del píxel con el del pájaro más cercano por dentro (sobre negro,
   observado = opacidad × color), y se le quita el negro al color (se divide por la opacidad).
2. Escala la hoja para que los pájaros midan lo mismo que en la de referencia (la mediana de
   alto de los frames, REF_HEIGHT px), salvo que alguno no quepa en la casilla: entonces lo
   justo para que quepa.
3. Separa cada pájaro y lo coloca en la rejilla con las funciones de reference_sheet.py, igual
   que reference_sheet_chroma.py: casillas de CELL px, lo más bajo del pájaro a BOTTOM px del
   borde de abajo y el cuerpo centrado.

Comprueba que salen las mismas filas y frames por fila que en la de referencia (EXPECTED_ROWS):
si no, falla, porque BirdAnimation usa las mismas casillas para todas las especies.
Con DEBUG=1 guarda además `<salida>_debug.png` sobre fondo claro, con la fila y la columna de
cada casilla.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

import reference_sheet as rs

SEED = 40  # brillo (máximo de los canales) a partir del cual es pájaro seguro
SOLID = 14  # brillo a partir del cual es pájaro si está unido a algo claro (las sombras no llegan)
EDGE = 2  # px del contorno donde la opacidad se calcula (mezcla con el negro)
MIN_PIECE = 400  # px: piezas claras más pequeñas son motas, no pájaros
REF_HEIGHT = 115  # mediana del alto de los pájaros en pet_reference.png (px)
CELL = 176  # lado de cada casilla (igual que BirdSheet.FRAME_SIZE)
BOTTOM = 8  # px entre lo más bajo del pájaro y el borde de abajo de la casilla
EXPECTED_ROWS = [8, 8, 9, 11, 11, 8, 3, 4]  # frames por fila de la hoja de referencia


def black_key(rgb, solid=SOLID):
    """RGBA sin el fondo negro, con el contorno suave y sin el oscurecimiento del negro."""
    a = rgb.astype(np.float32)
    m = a.max(axis=-1)
    seed = m > SEED
    labels, n = ndimage.label(seed)
    sizes = ndimage.sum(seed, labels, range(1, n + 1))
    seed = np.isin(labels, [i + 1 for i, s in enumerate(sizes) if s >= MIN_PIECE])
    # Lo oscuro (pero no negro) unido a una pieza clara es pájaro.
    labels, n = ndimage.label(m > solid)
    keep = np.unique(labels[seed])
    body = np.isin(labels, keep[keep > 0])
    body = ndimage.binary_fill_holes(body)
    inner = ndimage.binary_erosion(body, iterations=EDGE)
    band = ndimage.binary_dilation(body, iterations=EDGE) & ~inner
    # Color del pájaro en el contorno: el del píxel de dentro más cercano.
    _, (iy, ix) = ndimage.distance_transform_edt(~inner, return_indices=True)
    inside = a[iy, ix]
    alpha = np.where(inner, 1.0, 0.0)
    ratio = a.sum(axis=-1) / np.maximum(inside.sum(axis=-1), 1)
    alpha = np.where(band, np.clip(ratio, 0, 1), alpha)
    colour = np.where(band[..., None], np.clip(a / np.maximum(alpha, 1e-3)[..., None], 0, 255), a)
    out = np.dstack([colour, alpha * 255]).clip(0, 255).astype(np.uint8)
    out[alpha < 0.05] = 0
    return out


def frame_scale(alpha):
    """Escala para que la mediana del alto de los pájaros sea REF_HEIGHT, sin que el más ancho
    o el más alto se salga de la casilla (el abejaruco, con su cola larga, la limita)."""
    rs.MANUAL_CUTS = []
    _, rows = rs.detect_frames(alpha.copy())
    boxes = [b for r in rows for b in r]
    heights = [y1 - y0 for _, y0, _, y1, _ in boxes]
    widest = max(x1 - x0 for x0, _, x1, _, _ in boxes) + 2
    fit = min((CELL - 2) / widest, (CELL - BOTTOM - 2) / (max(heights) + 2))
    return min(REF_HEIGHT / np.median(heights), fit)


def main(src, out_png, solid=SOLID):
    rgba = black_key(np.asarray(Image.open(src).convert("RGB")), int(solid))
    scale = frame_scale(rgba[..., 3])
    img = Image.fromarray(rgba, "RGBA")
    img = img.resize((round(img.width * scale), round(img.height * scale)), Image.LANCZOS)
    rgba = np.asarray(img).copy()
    rgba[rgba[..., 3] < 13] = 0
    # Esta fuente no tiene pájaros solapados ni frames que reflejar o rehacer.
    rs.MANUAL_CUTS, rs.MIRROR, rs.SYMMETRIZE = [], set(), {}
    rs.CELL, rs.BOTTOM = CELL, BOTTOM
    owner, rows = rs.detect_frames(rgba[..., 3].copy())
    counts = [len(r) for r in rows]
    if counts != EXPECTED_ROWS:
        sys.exit(f"{src}: frames por fila {counts}, se esperaban {EXPECTED_ROWS}")
    grid = rs.build_grid(rgba, owner, rows)
    grid.save(out_png, optimize=True)
    print(f"{out_png}: {grid.width}x{grid.height}, escala {scale:.2f}, frames por fila {counts}")
    if os.environ.get("DEBUG"):
        dbg = Image.new("RGBA", grid.size, (200, 225, 190, 255))
        dbg.alpha_composite(grid)
        d = ImageDraw.Draw(dbg)
        for ri, n in enumerate(counts):
            for ci in range(n):
                d.rectangle([ci * CELL, ri * CELL, (ci + 1) * CELL - 1, (ri + 1) * CELL - 1], outline=(255, 0, 255, 255))
                d.text((ci * CELL + 4, ri * CELL + 3), f"{ri},{ci}", fill=(0, 0, 0, 255))
        dbg.save(os.path.splitext(out_png)[0] + "_debug.png")


if __name__ == "__main__":
    if len(sys.argv) not in (3, 4):
        sys.exit(__doc__)
    main(*sys.argv[1:])
