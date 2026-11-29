#!/usr/bin/env python3
"""Prepara la hoja del pájaro de referencia (`pet_reference.png`) a partir de la hoja de Meshy
sobre fondo verde chroma (`referencia/fuente_meshy_chroma.png`, 1536 × 864).

Uso:
    python3 tools/bird_sprites/reference_sheet_chroma.py \\
        tools/bird_sprites/referencia/fuente_meshy_chroma.png \\
        composeApp/src/commonMain/composeResources/drawable/pet_reference.png

1. Quita el verde (chroma key): la opacidad sale de cuánto domina el verde sobre el rojo y el
   azul (el pájaro es azul, el pico y las patas naranjas y los ojos blancos: ninguno es verde),
   y al color del contorno se le quita el tinte verde.
2. Separa cada pájaro y los agrupa por filas con las funciones de reference_sheet.py.
3. Los coloca en una rejilla de casillas de CELL × CELL px, una fila de la fuente por fila de
   la hoja: lo más bajo del pájaro a BOTTOM px del borde de abajo y el cuerpo centrado.
4. Añade al final las filas NO_FEET_ROWS: frames de vuelo de frente y de espaldas con las patas
   recogidas (se quitan las estiradas, se rellena el hueco con el plumón de alrededor y se
   vuelve a dibujar cada pata encogida y pegada a la barriga), en la misma posición.

Qué casillas forman cada animación se decide a mano en `BirdAnimation` (PetSpeciesCatalog.kt).
Con DEBUG=1 guarda además `<salida>_debug.png` con la fila y la columna de cada casilla.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

import reference_sheet as rs

GREEN_FROM = 30  # verde sobre max(rojo, azul) a partir del cual empieza a ser fondo...
GREEN_TO = 110  # ...y a partir del cual es fondo del todo
CELL = 176  # lado de cada casilla (px; la fuente no se escala)
BOTTOM = 8  # px entre lo más bajo del pájaro y el borde de abajo de la casilla
# Filas que se añaden al final con frames de vuelo con las patas recogidas (de frente y de
# espaldas la fuente las trae estiradas; de perfil ya vuela con ellas encogidas):
# (fila de origen, columnas).
NO_FEET_ROWS = [
    (3, [3, 4, 0]),  # fila 6: de frente, alas abiertas, a medias y abajo
    (4, [3, 4, 0, 2]),  # fila 7: de espaldas, alas abiertas, a medias, abajo y a medias
]
FEET_BAND = 34  # px del fondo de la casilla (por encima de BOTTOM) donde pueden estar las patas
TUCK_W, TUCK_H = 0.8, 0.55  # escala de cada pata al recogerla (ancho, alto)
TUCK_DOWN = 4  # px que la pata recogida asoma por debajo de la barriga
TUCK_CLOSE = 15  # px del cierre que tapa los huecos del cuerpo donde estaban las patas


def chroma_key(rgb):
    """RGBA sin el fondo verde, con el contorno suave y sin tinte verde."""
    a = rgb.astype(np.float32)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    rb = np.maximum(r, b)
    alpha = 1 - np.clip((g - rb - GREEN_FROM) / (GREEN_TO - GREEN_FROM), 0, 1)
    g = np.minimum(g, rb)  # despill: el verde no puede pasar del mayor de rojo y azul
    out = np.dstack([r, g, b, alpha * 255]).clip(0, 255).astype(np.uint8)
    out[alpha < 0.02] = 0
    return out


def feet_mask(cell):
    """Las patas: lo naranja de la franja de abajo de la casilla (el pico está arriba) y su borde."""
    a = cell.astype(np.int32)
    r, g, b, al = a[..., 0], a[..., 1], a[..., 2], a[..., 3]
    orange = (al > 0) & (r > 110) & (r - b > 90) & (r - g > 25)
    orange[: CELL - BOTTOM - FEET_BAND] = False
    return ndimage.binary_dilation(orange, iterations=2) & (al > 0)


def tucked_feet(cell, behind=False):
    """Casilla con las patas recogidas, como en vuelo: quita las patas estiradas, rellena con el
    plumón de alrededor el hueco que dejan dentro de la silueta del cuerpo y vuelve a dibujar
    cada pata encogida (TUCK_W × TUCK_H) y subida, pegada a la barriga. De espaldas
    ([behind]) se dibujan detrás del cuerpo, asomando solo un poco."""
    feet = feet_mask(cell)
    body = cell.copy()
    body[feet] = 0
    solid = body[..., 3] > 0
    # Silueta del cuerpo sin patas: se cierra para tapar los huecos que dejan donde se solapan.
    hull = ndimage.binary_closing(solid, structure=np.ones((TUCK_CLOSE, TUCK_CLOSE)), iterations=1)
    hull = ndimage.binary_fill_holes(hull)
    hole = hull & ~solid
    if hole.any():
        _, (iy, ix) = ndimage.distance_transform_edt(~solid, return_indices=True)
        fill = body[iy, ix]
        fill[..., 3] = 255
        body[hole] = fill[hole]
        # Suaviza el relleno para que no se vean rayas del vecino más cercano.
        soft = np.stack([ndimage.uniform_filter(body[..., c].astype(np.float32), 5) for c in range(3)], -1)
        body[hole, :3] = soft[hole].astype(np.uint8)

    out = Image.fromarray(body, "RGBA")
    legs = Image.fromarray(np.where(feet[..., None], cell, 0).astype(np.uint8), "RGBA")
    labels, n = ndimage.label(feet)
    layer = Image.new("RGBA", out.size, (0, 0, 0, 0))
    body_alpha = np.asarray(out)[..., 3] > 0
    for sl in ndimage.find_objects(labels):
        y0, y1, x0, x1 = sl[0].start, sl[0].stop, sl[1].start, sl[1].stop
        if (y1 - y0) * (x1 - x0) < 30:
            continue
        foot = legs.crop((x0, y0, x1, y1))
        w, h = max(1, round((x1 - x0) * TUCK_W)), max(1, round((y1 - y0) * TUCK_H))
        foot = foot.resize((w, h), Image.LANCZOS)
        cx = (x0 + x1) // 2
        # Fondo de la barriga en esa columna; la pata recogida se mete TUCK_UP px por encima.
        cols = body_alpha[:, max(0, cx - 2):cx + 3].any(axis=1)
        belly = np.nonzero(cols)[0].max() if cols.any() else y0
        layer.alpha_composite(foot, (cx - w // 2, belly - h + TUCK_DOWN))
    if behind:
        layer.alpha_composite(out)
        return np.asarray(layer)
    out.alpha_composite(layer)
    return np.asarray(out)


def add_no_feet_rows(grid):
    """Añade al final de la hoja las filas NO_FEET_ROWS, con las casillas en la misma posición."""
    src = np.asarray(grid)
    rows = len(src) // CELL
    out = np.zeros((src.shape[0] + len(NO_FEET_ROWS) * CELL, src.shape[1], 4), np.uint8)
    out[: src.shape[0]] = src
    for i, (row, cols) in enumerate(NO_FEET_ROWS):
        for j, col in enumerate(cols):
            cell = src[row * CELL:(row + 1) * CELL, col * CELL:(col + 1) * CELL]
            y, x = (rows + i) * CELL, j * CELL
            out[y:y + CELL, x:x + CELL] = tucked_feet(cell, behind=(row == 4))
    return Image.fromarray(out, "RGBA")


def main(src, out_png):
    rgba = chroma_key(np.asarray(Image.open(src).convert("RGB")))
    # Esta fuente no tiene pájaros solapados ni frames que reflejar o rehacer.
    rs.MANUAL_CUTS, rs.MIRROR, rs.SYMMETRIZE = [], set(), {}
    rs.CELL, rs.BOTTOM = CELL, BOTTOM
    owner, rows = rs.detect_frames(rgba[..., 3].copy())
    grid = add_no_feet_rows(rs.build_grid(rgba, owner, rows))
    grid.save(out_png, optimize=True)
    print(f"{out_png}: {grid.width}x{grid.height}, {len(rows)} filas, frames por fila {[len(r) for r in rows]}")
    if os.environ.get("DEBUG"):
        dbg = Image.new("RGBA", grid.size, (255, 0, 255, 255))
        dbg.alpha_composite(grid)
        d = ImageDraw.Draw(dbg)
        counts = [len(r) for r in rows] + [len(c) for _, c in NO_FEET_ROWS]
        for ri, n in enumerate(counts):
            for ci in range(n):
                d.rectangle([ci * CELL, ri * CELL, (ci + 1) * CELL - 1, (ri + 1) * CELL - 1], outline=(255, 255, 0, 255))
                d.text((ci * CELL + 4, ri * CELL + 3), f"{ri},{ci}", fill=(0, 0, 0, 255))
        dbg.save(os.path.splitext(out_png)[0] + "_debug.png")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    main(*sys.argv[1:])
