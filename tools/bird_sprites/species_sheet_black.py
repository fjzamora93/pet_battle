#!/usr/bin/env python3
"""Prepara la hoja de una especie (`pet_<especie>.png`) a partir de una hoja de Meshy sobre
fondo negro con la misma disposición que la del pájaro de referencia (8 filas: 8, 8, 9, 11, 11,
8, 3 y 4 frames; las filas 6 y 7, con las patas recogidas, ya vienen hechas).

Uso:
    python3 tools/bird_sprites/species_sheet_black.py <fuente.png> <salida.png> [solid] [alto]

[solid] cambia SOLID para esa fuente: si el fondo trae manchas más claras de lo normal que se
pegan a algún pájaro, se sube (el primer arrendajo usaba 26). Bajarlo solo hace falta para pájaros
muy oscuros (el cuervo, con el valor por defecto).
Las fuentes de hoja_nitida.py tienen el fondo limpio y van con 5 (CLEAN o menos): ahí también se cierran los cortes finos
de lo casi negro (gargantas, patas) y se vacía el hueco que queda entre las patas cuando los dedos se tocan.
[alto] cambia REF_HEIGHT: para las especies con cresta, que si no saldrían pequeñas.
Con HUECOS=1 vacía además lo casi negro de entre las patas (cernícalo, halcón y quebrantahuesos); no vale para pájaros negros.
Con LAMINA (laminas_scenario.py) abre el hueco de entre las patas: "negro" (pájaros negros) cose además los cortes finos entre el ala y
el cuerpo; "claro" los busca según la fila, también entre las patas largas.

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
CLEAN = 8  # hasta este SOLID, la fuente tiene el fondo limpio (hoja_nitida.py)
DARK_PIECE = 60  # px: manchas casi negras más pequeñas son restos del contorno, no plumaje
LEGS = 0.72  # parte del alto del pájaro por debajo de la cual un hueco negro es el de entre las patas
REF_HEIGHT = 115  # mediana del alto de los pájaros en pet_polluelo.png (px)
CELL = 176  # lado de cada casilla (igual que BirdSheet.FRAME_SIZE)
BOTTOM = 8  # px entre lo más bajo del pájaro y el borde de abajo de la casilla
EXPECTED_ROWS = [8, 8, 9, 11, 11, 8, 3, 4]  # frames por fila de la hoja de referencia


def black_key(rgb, solid=SOLID, between=False):
    """RGBA sin el fondo negro, con el contorno suave y sin el oscurecimiento del negro."""
    a = rgb.astype(np.float32)
    m = a.max(axis=-1)
    seed = m > SEED
    labels, n = ndimage.label(seed)
    sizes = ndimage.sum(seed, labels, range(1, n + 1))
    seed = np.isin(labels, [i + 1 for i, s in enumerate(sizes) if s >= MIN_PIECE])
    # Lo oscuro (pero no negro) unido a una pieza clara es pájaro.
    dark = m > solid
    if solid <= CLEAN:
        dark = ndimage.binary_closing(dark, iterations=3)
    labels, n = ndimage.label(dark)
    keep = np.unique(labels[seed])
    body = np.isin(labels, keep[keep > 0])
    drawn = body
    body = ndimage.binary_fill_holes(body)
    if solid <= CLEAN:
        body = open_legs(trim_fringe(body, m), drawn)
        if between:
            body &= ~leg_gaps(body, m)
    elif os.environ.get("LAMINA") == "negro":
        body = open_legs(sew(body), drawn, strict=True)
    elif os.environ.get("LAMINA") == "claro":
        body = open_gaps(body, drawn, m)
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


def trim_fringe(body, m):
    """[body] sin la franja casi negra de fuera del contorno (motas entre las plumas): de lo más oscuro que SOLID solo se
    quedan las manchas con cuerpo (capuchas, gargantas) y, abajo, lo que une las patas."""
    clear = ndimage.binary_fill_holes(body & (m > SOLID))
    extra = body & ~clear
    # Plumaje oscuro: casi negro, pero no negro del todo como el fondo, y más grueso que la franja del contorno.
    dark = ndimage.binary_closing(extra & (m > 4), iterations=2) & extra
    core, n = ndimage.label(ndimage.binary_opening(dark, iterations=2))
    big = 1 + np.flatnonzero(ndimage.sum(core > 0, core, range(1, n + 1)) >= DARK_PIECE)
    thick = ndimage.binary_dilation(np.isin(core, big), iterations=2) & extra
    # Negro del todo, pero metido dentro del pájaro: rodeado casi entero por él (una muesca entre plumas no lo está).
    labels, _ = ndimage.label(extra & ~thick)
    for i, (ys, xs) in enumerate(ndimage.find_objects(labels), 1):
        box = np.s_[max(0, ys.start - 1):ys.stop + 1, max(0, xs.start - 1):xs.stop + 1]
        piece = labels[box] == i
        rim = ndimage.binary_dilation(piece) & ~piece
        if (clear | thick)[box][rim].mean() > 0.8:
            thick[box] |= piece
    legs = np.zeros_like(body)
    for ys, xs in ndimage.find_objects(ndimage.label(body)[0]):
        legs[ys.start + int(0.8 * (ys.stop - ys.start)):ys.stop, xs] = True
    # Entre las patas, lo negro del todo es fondo.
    gap = legs & (m <= 4) & ~clear
    legs &= extra & (m > 5) & ndimage.binary_dilation(clear, iterations=2)
    return (ndimage.binary_closing(clear | thick, iterations=1) & body & ~gap) | legs


def open_legs(body, drawn, strict=False):
    """[body] sin los huecos de fondo que encierran las patas cuando los dedos se tocan. Con [strict], solo los que llegan casi al
    suelo y no son alargados: las rendijas negras de la base de la cola y las de los pájaros echados son plumaje."""
    birds, _ = ndimage.label(body)
    boxes = ndimage.find_objects(birds)
    holes, _ = ndimage.label(body & ~drawn)
    body = body.copy()
    for i, (ys, xs) in enumerate(ndimage.find_objects(holes), 1):
        hole = holes[ys, xs] == i
        bird = boxes[birds[ys, xs][hole][0] - 1][0]
        if strict:
            box = boxes[birds[ys, xs][hole][0] - 1]
            tall, wide = bird.stop - bird.start, box[1].stop - box[1].start
            if wide > 1.6 * tall or ys.stop < bird.start + 0.9 * tall or xs.stop - xs.start > 2 * (ys.stop - ys.start):
                continue
        if hole.sum() >= 12 and ys.start > bird.start + LEGS * (bird.stop - bird.start):
            body[ys, xs] &= ~hole
    return body


def sew(body):
    """[body] con los cortes finos de encima de las patas cerrados (el ala negra pegada al cuerpo negro)."""
    closed = ndimage.binary_fill_holes(ndimage.binary_closing(body, iterations=4))
    out = body.copy()
    birds, _ = ndimage.label(body)
    for i, (ys, xs) in enumerate(ndimage.find_objects(birds), 1):
        h, w = ys.stop - ys.start, xs.stop - xs.start
        # Solo la parte del cuerpo: ni las patas ni las puntas de las alas y la cola.
        box = np.s_[ys.start + int(0.35 * h):ys.start + int(LEGS * h), xs.start + int(0.1 * w):xs.stop - int(0.1 * w)]
        inside = ndimage.binary_erosion(ndimage.binary_closing(np.pad(birds[ys, xs] == i, 12), iterations=10), iterations=3)
        full = np.zeros_like(body)
        full[ys, xs] = inside[12:-12, 12:-12]
        out[box] |= closed[box] & full[box]
    return out


def open_gaps(body, drawn, m):
    """[body] sin los huecos cerrados que son fondo (casi negros) entre las patas, también las largas. Dónde pueden estar depende de
    la fila de la lámina: volando de perfil, atrás; de pie y volando de frente, abajo; dormidos no hay (y lo negro son los ojos)."""
    birds, _ = ndimage.label(body)
    boxes = ndimage.find_objects(birds)
    holes, _ = ndimage.label(body & ~drawn)
    body = body.copy()
    for i, (ys, xs) in enumerate(ndimage.find_objects(holes), 1):
        hole = holes[ys, xs] == i
        by, bx = boxes[birds[ys, xs][hole][0] - 1]
        row = int((by.start + by.stop) / 2 / body.shape[0] * len(EXPECTED_ROWS))
        top = (ys.start - by.start) / (by.stop - by.start)
        left = (xs.start - bx.start) / (bx.stop - bx.start)
        if row == 0:
            legs = left > 0.55 and top > 0.55
        elif row == 5:
            legs = False
        else:
            # Lo pequeño a media altura son manchas negras del plumaje (la perdiz).
            legs = top > (0.75 if hole.sum() < 40 else 0.5)
        if legs and hole.sum() >= 6 and np.median(m[ys, xs][hole]) <= 12:
            body[ys, xs] &= ~hole
    return body


def leg_gaps(body, m):
    """Los huecos entre las patas donde el fondo no es negro del todo: manchas gruesas casi negras de la parte de abajo de cada
    pájaro. Solo a petición (HUECOS), porque en un pájaro negro se comería plumaje."""
    low = np.zeros_like(body)
    birds, _ = ndimage.label(body)
    for i, (ys, xs) in enumerate(ndimage.find_objects(birds), 1):
        top = ys.start + int(0.78 * (ys.stop - ys.start))
        low[top:ys.stop, xs] |= birds[top:ys.stop, xs] == i
    black = low & (m <= 13)
    core = ndimage.binary_opening(black, iterations=2)
    return ndimage.binary_dilation(core, iterations=3) & black


def frame_scale(alpha, height=REF_HEIGHT):
    """Escala para que la mediana del alto de los pájaros sea REF_HEIGHT, sin que el más ancho
    o el más alto se salga de la casilla (el abejaruco, con su cola larga, la limita)."""
    rs.MANUAL_CUTS = []
    _, rows = rs.detect_frames(alpha.copy())
    boxes = [b for r in rows for b in r]
    heights = [y1 - y0 for _, y0, _, y1, _ in boxes]
    widest = max(x1 - x0 for x0, _, x1, _, _ in boxes) + 2
    fit = min((CELL - 2) / widest, (CELL - BOTTOM - 2) / (max(heights) + 2))
    return min(height / np.median(heights), fit)


def main(src, out_png, solid=SOLID, height=REF_HEIGHT):
    rgba = black_key(np.asarray(Image.open(src).convert("RGB")), int(solid), bool(os.environ.get("HUECOS")))
    scale = frame_scale(rgba[..., 3], float(height))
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
    if len(sys.argv) not in (3, 4, 5):
        sys.exit(__doc__)
    main(*sys.argv[1:])
