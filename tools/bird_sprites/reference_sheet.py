#!/usr/bin/env python3
"""Prepara la hoja del pájaro de referencia (el modelo que usan todas las mascotas) a partir de
la hoja de Meshy sobre fondo blanco.

Uso:
    # 1. Ampliar la fuente ×4 con Real-ESRGAN (unos minutos en CPU; ver upscale.py):
    python3 tools/bird_sprites/upscale.py RealESRGAN_x4plus.pth \\
        tools/bird_sprites/referencia/fuente_meshy.png /tmp/fuente_x4.png
    # 2. Montar la hoja (a SCALE × la resolución de la fuente) con la fuente y su ampliación:
    python3 tools/bird_sprites/reference_sheet.py tools/bird_sprites/referencia/fuente_meshy.png \\
        composeApp/src/commonMain/composeResources/drawable/pet_reference.png /tmp/fuente_x4.png

Sin la ampliación monta la hoja a la resolución de la fuente (más borrosa).

1. En la fuente: quita el fondo blanco (y las sombras grises suaves de debajo de los pájaros):
   es fondo todo lo claro y poco saturado conectado con el borde de la imagen, más los huecos
   claros de la franja de abajo de cada pájaro (entre las patas). Los blancos de los ojos,
   rodeados de pájaro y arriba, se conservan. Quita los rótulos de texto.
2. En la fuente: separa cada pájaro (aunque se toque con el vecino por la punta de las alas) y
   los agrupa por filas, de izquierda a derecha.
3. En la ampliación (reducida a SCALE ×): vuelve a quitar el fondo con más precisión y calcula
   un **mate suave** en el contorno: cada píxel del borde es una mezcla del pájaro (el color del
   pájaro más cercano por dentro) y el blanco del fondo; su opacidad es cuánto se aleja del
   blanco hacia ese color, y se le quita el blanco al color. Así el borde queda antialiasado,
   sin escalones ni halo blanco. Cada píxel va con el pájaro que lo tenía en la fuente, y se
   quitan las motas sueltas.
4. Los coloca en una rejilla regular de casillas de CELL × CELL px (a la escala de salida), una
   fila de la fuente por fila de la hoja (los huecos a la derecha quedan vacíos): las patas (lo
   más bajo del pájaro) a BOTTOM px del borde de abajo y el cuerpo centrado en horizontal. Los
   frames de MIRROR se reflejan, y los de SYMMETRIZE (de frente, con un ala montada sobre el
   vecino en la fuente) se rehacen reflejando su mitad buena.

Qué casillas forman cada animación se decide a mano en `BirdAnimation` (PetSpeciesCatalog.kt).
Con DEBUG=1 guarda además `<salida>_debug.png` con la fila y la columna de cada casilla.
"""
import os
import sys

import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

BG_MIN_BRIGHTNESS = 170  # el fondo y sus sombras: claros...
BG_MAX_SATURATION = 28  # ...y casi grises (máximo - mínimo de los canales)
SCALE = 2  # resolución de la hoja respecto a la fuente (con la ampliación ×4)
EDGE_IN = 2  # px de la fuente, hacia dentro del contorno, que pueden mezclarse con el fondo
EDGE_OUT = 1  # px de la fuente, hacia fuera del contorno, que aún pueden tener algo de pájaro
SPECK = 0.01  # piezas sueltas de un frame más pequeñas que esto × la mayor son motas
WHITE = np.array([1.0, 1.0, 1.0])
MIN_AREA = 600  # px del núcleo (tras erosionar): lo más pequeño son rótulos de texto o motas
LEGS_BAND = 0.25  # franja inferior de cada pájaro donde los huecos claros son fondo
JOIN = 6  # px: piezas a menos de esto (patas) son del mismo pájaro al buscar sus huecos
# Cortes a mano para pájaros que se solapan en la fuente (un ala encima del costado del vecino,
# sin ningún estrechamiento por donde separarlos): (x, y desde, y hasta) en píxeles de la fuente;
# esa columna (2 px) no es de ningún pájaro.
MANUAL_CUTS = [
    (1271, 0, 100),  # fila 0: el ala izquierda del frame 17 toca el costado del 16
    (1361, 0, 100),  # fila 0: las alas abiertas de los frames 17 y 18 se tocan
]
SPLIT_WIDTH = 1.6  # un recorte más ancho que esto x la mediana son dos pájaros juntos
LABEL_MAX_SATURATION = 45  # piezas con menos saturación media que esto son texto
ERODE = 8  # px que se erosiona la silueta para separar pájaros que se tocan
CELL = 112  # lado de cada casilla, en px de la fuente (en la hoja, CELL × la escala)
BOTTOM = 8  # px de la fuente entre las patas y el borde de abajo de la casilla
# Frames que la fuente trae mirando a la derecha cuando los de su fila miran a la izquierda (el
# juego los quiere todos a la izquierda y los refleja al girarse): se reflejan al montar.
MIRROR = set()
# Frames de frente (simétricos) con un ala estropeada porque en la fuente se monta sobre el
# vecino: se rehacen reflejando el lado bueno ("left" o "right", visto de frente) alrededor del
# centro del cuerpo.
SYMMETRIZE = {
    (0, 17): "right",  # alas abiertas: la izquierda se monta sobre el frame 16
    (0, 18): "right",  # alas abiertas: la izquierda toca la derecha del 17
}
BODY_BAND = (0.3, 0.75)  # franja (fracción del alto) cuyo centro de masas es el centro del cuerpo


def remove_background(rgb, k=1):
    """Máscara del fondo; [k] es la escala de la imagen respecto a la fuente."""
    r, g, b = (rgb[..., i].astype(np.int32) for i in range(3))
    mx = np.maximum(np.maximum(r, g), b)
    mn = np.minimum(np.minimum(r, g), b)
    candidate = (mn >= BG_MIN_BRIGHTNESS) & (mx - mn <= BG_MAX_SATURATION)
    labels, _ = ndimage.label(candidate)
    border = np.unique(np.concatenate([labels[0], labels[-1], labels[:, 0], labels[:, -1]]))
    bg = np.isin(labels, border[border > 0])

    # Huecos claros encerrados en la parte baja de cada pájaro (entre las patas): fondo.
    birds, n = ndimage.label(ndimage.binary_dilation(~bg, iterations=JOIN * k))
    for i, sl in enumerate(ndimage.find_objects(birds), start=1):
        top, bottom = sl[0].start, sl[0].stop
        legs_from = bottom - (bottom - top) * LEGS_BAND
        region = candidate[sl] & ~bg[sl] & (birds[sl] == i)
        holes, nh = ndimage.label(region)
        for h, centre in enumerate(ndimage.center_of_mass(region, holes, range(1, nh + 1)), start=1):
            if top + centre[0] >= legs_from:
                bg[sl][holes == h] = True
    return bg


def matte(rgb, bg, k=1):
    """Imagen RGBA con el contorno antialiasado (mate suave): en la franja del contorno (EDGE_IN
    px hacia dentro y EDGE_OUT hacia fuera, × [k]) cada píxel P se toma como mezcla del blanco W
    y del color F del pájaro más cercano por dentro: opacidad = cuánto avanza de W hacia F
    (proyección), y el color sin el blanco. Dentro, opaco; fuera, transparente."""
    c = rgb.astype(np.float64) / 255
    fg = ~bg
    inside = ndimage.binary_erosion(fg, iterations=EDGE_IN * k)
    band = ndimage.binary_dilation(fg, iterations=EDGE_OUT * k) & ~inside
    alpha = inside.astype(np.float64)
    if inside.any():
        _, (iy, ix) = ndimage.distance_transform_edt(~inside, return_indices=True)
        f = c[iy, ix]  # color del pájaro más cercano por dentro
        wf = f - WHITE
        wp = c - WHITE
        den = np.maximum((wf * wf).sum(axis=2), 1e-4)
        a = np.clip((wp * wf).sum(axis=2) / den, 0, 1)
        # Un píxel casi del color del fondo y casi tan claro como él no tiene pájaro.
        alpha = np.where(band, a, alpha)
        safe = np.maximum(alpha, 1e-3)[..., None]
        unmixed = np.clip(WHITE + (c - WHITE) / safe, 0, 1)
        # Con poca opacidad el color despejado es ruidoso: se acerca al del pájaro de al lado.
        trust = np.clip(alpha * 2, 0, 1)[..., None]
        color = np.where(band[..., None], unmixed * trust + f * (1 - trust), c)
    else:
        color = c
    out = np.dstack([color * 255, alpha * 255]).round().astype(np.uint8)
    out[alpha <= 0] = 0
    return out


def grow(cores, mask):
    """Reparte los píxeles de [mask] entre los núcleos etiquetados de [cores] haciéndolos crecer
    a la vez solo por dentro de la silueta: cada píxel va con el núcleo al que llega antes por
    dentro del dibujo (no en línea recta). Así la punta de un ala que roza al vecino sigue con
    su pájaro, y los que se tocan se separan por el contacto, que es lo más estrecho."""
    owner = np.where(mask, cores, 0)
    while True:
        grown = ndimage.grey_dilation(owner, size=(3, 3))
        new = mask & (owner == 0) & (grown > 0)
        if not new.any():
            return owner
        owner[new] = grown[new]


def boxes_of(owner):
    boxes = []
    for i, sl in enumerate(ndimage.find_objects(owner), start=1):
        if sl is None:
            continue
        ys, xs = np.nonzero(owner[sl] == i)
        y0, y1 = sl[0].start + ys.min(), sl[0].start + ys.max() + 1
        x0, x1 = sl[1].start + xs.min(), sl[1].start + xs.max() + 1
        boxes.append((x0, y0, x1, y1, i))
    return boxes


def remove_labels(rgba):
    """Quita los rótulos de texto de la fuente: piezas sueltas grises o negras (los pájaros son
    de colores; lo oscuro del pájaro, como las pupilas, va dentro de su pieza)."""
    mask = rgba[..., 3] > 40
    labels, n = ndimage.label(mask, structure=np.ones((3, 3)))
    rgb = rgba[..., :3].astype(np.int32)
    saturation = rgb.max(axis=2) - rgb.min(axis=2)
    mean_sat = ndimage.mean(saturation, labels, range(1, n + 1))
    gray = [i + 1 for i, m in enumerate(mean_sat) if m < LABEL_MAX_SATURATION]
    rgba[np.isin(labels, gray)] = 0
    return rgba


def detect_frames(alpha):
    mask = alpha > 40
    for x, y0, y1 in MANUAL_CUTS:
        mask[y0:y1, x - 1:x + 1] = False
    # Algunos pájaros se tocan con la punta de las alas: se separan erosionando la silueta
    # (se rompen los contactos finos), se etiquetan los núcleos grandes y se reparten los
    # píxeles entre ellos creciendo por dentro de la silueta (grow).
    core = ndimage.binary_erosion(mask, iterations=ERODE)
    labels, n = ndimage.label(core)
    areas = ndimage.sum(core, labels, range(1, n + 1))
    big = np.isin(labels, [i + 1 for i, a in enumerate(areas) if a >= MIN_AREA])
    labels = np.where(big, labels, 0)
    owner = grow(labels, mask)
    boxes = boxes_of(owner)
    # Dos pájaros con las alas muy juntas pueden quedar en un solo núcleo: en un recorte mucho
    # más ancho que los demás se erosiona más y más hasta que se separan dos núcleos, y se
    # reparten los píxeles entre ellos (grow).
    median_w = np.median([b[2] - b[0] for b in boxes])
    for x0, y0, x1, y1, i in boxes:
        if x1 - x0 <= SPLIT_WIDTH * median_w:
            continue
        own = owner[y0:y1, x0:x1] == i
        for extra in range(1, 40):
            cores, n = ndimage.label(ndimage.binary_erosion(own, iterations=ERODE + extra))
            sizes = ndimage.sum(cores > 0, cores, range(1, n + 1))
            big = [k + 1 for k, a in enumerate(sizes) if a >= MIN_AREA / 4]
            if len(big) >= 2:
                break
        else:
            continue
        nearest = grow(np.where(np.isin(cores, big), cores, 0), own)
        first = True
        for k in big:
            part = own & (nearest == k)
            if not first:
                owner[y0:y1, x0:x1][part] = owner.max() + 1
            first = False
    boxes = boxes_of(owner)
    # Filas: se agrupan por el centro vertical (un salto grande entre centros abre fila nueva).
    boxes.sort(key=lambda b: (b[1] + b[3]) / 2)
    rows, last = [], None
    for b in boxes:
        cy = (b[1] + b[3]) / 2
        if last is None or cy - last > 60:
            rows.append([])
        rows[-1].append(b)
        last = cy
    return owner, [sorted(r) for r in rows]


def drop_specks(piece):
    """Quita las piezas sueltas (motas, restos de fondo o del vecino) de un frame."""
    solid = piece[..., 3] > 127
    labels, n = ndimage.label(ndimage.binary_dilation(solid, iterations=1), structure=np.ones((3, 3)))
    if n > 1:
        sizes = ndimage.sum(solid, labels, range(1, n + 1))
        keep = [i + 1 for i, a in enumerate(sizes) if a >= SPECK * sizes.max()]
        piece[~np.isin(labels, keep)] = 0
    return piece


def body_centre(piece):
    """Columna del centro del cuerpo: centro de masas de la franja BODY_BAND (sin cresta, alas
    de arriba ni patas)."""
    h, w = piece.shape[:2]
    band = piece[int(h * BODY_BAND[0]):int(h * BODY_BAND[1]), :, 3].astype(np.float64)
    return (band.sum(axis=0) * np.arange(w)).sum() / band.sum()


def mirror_axis(piece):
    """Eje de simetría de un frame de frente: la columna sobre la que, reflejada, la cara y el
    cuerpo (filas del 20 al 80 %, hasta un cuarto del ancho a cada lado) coinciden mejor
    consigo mismos (en color y opacidad)."""
    h, w = piece.shape[:2]
    img = piece[int(h * 0.2):int(h * 0.8)].astype(np.float64)
    reach = int(w * 0.25)
    best, best_c = None, w // 2
    for c in range(int(w * 0.3), int(w * 0.7) + 1):
        d = min(reach, c, w - 1 - c)
        left = img[:, c - d:c][:, ::-1]
        right = img[:, c + 1:c + 1 + d]
        score = np.abs(left - right).mean()
        if best is None or score < best:
            best, best_c = score, c
    return best_c


def symmetrize(piece, good):
    """Rehace un frame de frente reflejando su mitad buena ([good]: "left" o "right")."""
    c = mirror_axis(piece)
    if good == "right":
        half = piece[:, c:]
        return np.ascontiguousarray(np.hstack([half[:, :0:-1], half]))
    half = piece[:, :c + 1]
    return np.ascontiguousarray(np.hstack([half, half[:, -2::-1]]))


def build_grid(rgba, owner, rows, k=1):
    """Hoja de casillas de CELL × [k] px; [rgba] y [owner] a escala [k] de la fuente."""
    cell, bottom = CELL * k, BOTTOM * k
    columns = max(len(r) for r in rows)
    out = Image.new("RGBA", (columns * cell, len(rows) * cell), (0, 0, 0, 0))
    for ri, row in enumerate(rows):
        for ci, (x0, y0, x1, y1, label) in enumerate(row):
            # El recorte, con un margen para el contorno suave.
            x0, y0 = max(0, x0 * k - k), max(0, y0 * k - k)
            x1, y1 = min(owner.shape[1], x1 * k + k), min(owner.shape[0], y1 * k + k)
            piece = rgba[y0:y1, x0:x1].copy()
            piece[owner[y0:y1, x0:x1] != label] = 0  # solo este pájaro, sin trozos del vecino
            piece = drop_specks(piece)
            ys, xs = np.nonzero(piece[..., 3])
            piece = piece[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
            if (ri, ci) in MIRROR:
                piece = piece[:, ::-1].copy()
            if (ri, ci) in SYMMETRIZE:
                piece = symmetrize(piece, SYMMETRIZE[(ri, ci)])
            h, w = piece.shape[:2]
            if w > cell or h > cell - bottom:
                sys.exit(f"El frame {ri},{ci} ({w}x{h}) no cabe en una casilla de {cell}")
            left = int(round(cell / 2 - body_centre(piece)))
            left = min(max(left, 0), cell - w)
            top = cell - bottom - h
            out.alpha_composite(Image.fromarray(piece, "RGBA"), (ci * cell + left, ri * cell + top))
    return out


def upscaled_owner(owner, fg, k):
    """Dueño de cada píxel de la imagen a escala [k]: el del píxel de la fuente que lo contiene;
    los del contorno que en la fuente eran fondo, el del más cercano (si está a menos de 3 px de
    la fuente; más lejos son restos)."""
    up = np.kron(owner, np.ones((k, k), dtype=owner.dtype))[:fg.shape[0], :fg.shape[1]]
    dist, (iy, ix) = ndimage.distance_transform_edt(up == 0, return_indices=True)
    near = up[iy, ix]
    return np.where(fg & (dist <= 3 * k), np.where(up > 0, up, near), 0)


def main(src, out_png, upscaled=None):
    rgb = np.asarray(Image.open(src).convert("RGB"))
    rgba = remove_labels(matte(rgb, remove_background(rgb)))
    owner, rows = detect_frames(rgba[..., 3])
    k = 1
    if upscaled:
        # La ampliación ×4, reducida a SCALE × la fuente: se recorta de ahí, con su propio mate.
        k = SCALE
        hi = Image.open(upscaled).convert("RGB").resize((rgb.shape[1] * k, rgb.shape[0] * k), Image.LANCZOS)
        hi = np.asarray(hi)
        bg = remove_background(hi, k)
        rgba = matte(hi, bg, k)
        owner = upscaled_owner(owner, rgba[..., 3] > 0, k)
    grid = build_grid(rgba, owner, rows, k)
    grid.save(out_png, optimize=True)
    print(f"{out_png}: {grid.width}x{grid.height}, {len(rows)} filas, frames por fila {[len(r) for r in rows]}")
    CELL_OUT = CELL * k
    if os.environ.get("DEBUG"):
        dbg = Image.new("RGBA", grid.size, (255, 0, 255, 255))
        dbg.alpha_composite(grid)
        d = ImageDraw.Draw(dbg)
        for ri, r in enumerate(rows):
            for ci in range(len(r)):
                d.rectangle([ci * CELL_OUT, ri * CELL_OUT, (ci + 1) * CELL_OUT - 1, (ri + 1) * CELL_OUT - 1], outline=(255, 255, 0, 255))
                d.text((ci * CELL_OUT + 4, ri * CELL_OUT + 3), f"{ri},{ci}", fill=(0, 0, 0, 255))
        dbg.save(os.path.splitext(out_png)[0] + "_debug.png")


if __name__ == "__main__":
    if len(sys.argv) not in (3, 4):
        sys.exit(__doc__)
    main(*sys.argv[1:])
