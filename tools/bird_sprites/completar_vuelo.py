"""Completa el vuelo de perfil (fila 0) de las especies estilizadas, sin cambiarles la forma.

En las fuentes de la golondrina, la abubilla, la lavandera y el martín pescador (y en las hojas que salen de
ellas) el ala de cerca se queda plegada en casi todos los frames de vuelo y, como mucho, asoma la de
detrás por encima de la cabeza. Aquí se montan los ocho frames con lo que ya tiene cada hoja:

- el **cuerpo**, el de la casilla de pie (1, 0), con las patas recogidas (el tarso pegado a la barriga, hacia atrás, y los dedos cerrados) y quitándole el ala plegada: el hueco se rellena con los colores
  del plumón de alrededor (degradado de Laplace);
- el **ala abierta**, la derecha de la vista de espaldas (4, 3), girada desde el hombro: alzada (0 y 4, con la
  de detrás asomando), a media altura (1, 3, 5 y 7) y bajada (2 y 6, reflejada: el borde de delante,
  hacia delante).

Las casillas de las que sale todo no se tocan, así que se puede volver a lanzar. En el arrendajo y los búhos,
que solo tienen algún frame plegado, se repite el suyo de la misma postura (REPEAT).

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/completar_vuelo.py              # todas
    python3 tools/bird_sprites/completar_vuelo.py lavandera    # solo esas
    OUT=dir python3 tools/bird_sprites/completar_vuelo.py      # a otra carpeta, para probar
Ver docs/sprites-de-pajaros.md.
"""
import os
import sys

import cv2
import numpy as np
from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from recolor_species import CELL, DRAWABLE  # noqa: E402

# Por modelo: ala plegada (en la casilla 1, 0), lo que se borra (la punta que sobresale), hombro, ala abierta
# (en la 4, 3), su raíz y su punta, y cuánto se agranda.
MODELS = {
    'golondrina': dict(
        folded=[(78, 103), (87, 98), (103, 99), (115, 105), (125, 117), (133, 127), (128, 133), (116, 134), (100, 131), (86, 124), (78, 113)],
        erase=None, shoulder=(99, 112),
        wing=[(119, 92), (123, 82), (145, 70), (172, 60), (173, 90), (150, 116), (128, 121), (116, 120), (119, 106)], root=(121, 101), tip=(163, 69), scale=1.22),
    'abubilla': dict(
        folded=[(83, 105), (92, 101), (106, 103), (119, 111), (133, 124), (146, 138), (136, 139), (122, 138), (104, 133), (89, 124), (83, 113)],
        erase=[(126, 117), (152, 128), (152, 145), (131, 134)], shoulder=(102, 113),
        wing=[(111, 93), (118, 84), (138, 71), (174, 62), (175, 90), (155, 119), (128, 127), (112, 123), (110, 108)], root=(113, 104), tip=(166, 71), scale=1.08),
    'lavandera': dict(
        folded=[(81, 105), (90, 99), (104, 99), (115, 104), (125, 114), (137, 127), (134, 134), (120, 135), (104, 132), (88, 123), (81, 112)],
        erase=None, shoulder=(101, 113),
        wing=[(118, 96), (121, 86), (145, 74), (174, 66), (174, 95), (150, 114), (126, 123), (118, 119), (119, 106)], root=(121, 104), tip=(163, 74), scale=1.25),
    'pescador': dict(
        folded=[(93, 107), (103, 103), (122, 105), (132, 113), (141, 127), (145, 138), (136, 140), (121, 136), (105, 129), (95, 117)],
        erase=None, shoulder=(110, 115),
        wing=[(121, 98), (124, 87), (145, 74), (174, 64), (174, 95), (150, 114), (128, 129), (119, 124), (122, 110)], root=(123, 106), tip=(163, 73), scale=1.25),
}
# Hoja -> modelo del que tiene la forma.
SPECIES = {
    'golondrina': 'golondrina', 'petirrojo': 'golondrina', 'jilguero': 'golondrina', 'vencejo': 'golondrina', 'chotacabras': 'golondrina',
    'abubilla': 'abubilla', 'carpintero': 'abubilla',
    'lavandera': 'lavandera', 'curruca': 'lavandera',
    'pescador': 'pescador',
}
# Los que solo tienen algún frame plegado: casilla de la fila 0 -> la suya que se repite.
REPEAT = {'blue_jay': {0: 4}, 'mochuelo': {0: 4, 5: 3, 7: 1}, 'carabo': {0: 4, 5: 3, 7: 1}}
# Los que volaban con las patas colgando.
TUCK = ('blue_jay', 'mochuelo', 'carabo')
# Los ocho frames: hacia dónde apunta el ala (grados, 90 hacia arriba) y cuánto sube el cuerpo.
FRAMES = [(84, 0), (38, 1), (-52, 3), (30, 2), (88, 0), (34, 1), (-56, 3), (28, 2)]


def smoothstep(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def poly(points):
    m = np.zeros((CELL * 4, CELL * 4), np.uint8)
    cv2.fillPoly(m, [np.round(np.array(points, np.float32) * 4).astype(np.int32)], 255)
    return cv2.resize(m, (CELL, CELL), interpolation=cv2.INTER_AREA).astype(np.float32) / 255


def cell_of(sheet, r, c):
    """La casilla, en float y con el color multiplicado por la opacidad."""
    im = sheet[r * CELL:(r + 1) * CELL, c * CELL:(c + 1) * CELL].astype(np.float32) / 255
    im = im.copy()
    im[..., :3] *= im[..., 3:]
    return im


def over(top, bottom):
    return top + bottom * (1 - top[..., 3:])


def bare_body(cell, model):
    """El cuerpo sin el ala plegada: el hueco, con un degradado entre los colores que lo rodean."""
    out = cell.copy()
    if model['erase']:
        out *= (1 - poly(model['erase']))[..., None]
    hole = poly(model['folded']) > 0.02
    solid = out[..., 3] > 0.85
    rgb = np.where(solid[..., None], out[..., :3] / np.maximum(out[..., 3:], 1e-3), 0)
    known = solid & ~hole
    todo = solid & hole
    # Valor inicial, un desenfoque de lo conocido; y luego Laplace, sin contar lo de fuera del pájaro.
    k = known.astype(np.float32)
    near = cv2.GaussianBlur(rgb * k[..., None], (0, 0), 12) / np.maximum(cv2.GaussianBlur(k, (0, 0), 12), 1e-4)[..., None]
    rgb[todo] = near[todo]
    s = solid.astype(np.float32)
    for _ in range(900):
        num, den = np.zeros_like(rgb), np.zeros_like(s)
        for ax, d in ((0, 1), (0, -1), (1, 1), (1, -1)):
            w = np.roll(s, d, ax)
            num += np.roll(rgb, d, ax) * w[..., None]
            den += w
        rgb[todo] = (num / np.maximum(den, 1)[..., None])[todo]
    # Algo de grano, el del plumón de la barriga, para que no quede liso.
    rng = np.random.default_rng(7)
    grain = cv2.GaussianBlur(rng.normal(0, 1, s.shape).astype(np.float32), (0, 0), 1.1) * 0.03
    rgb[todo] *= (1 + grain[todo])[..., None]
    soft = cv2.GaussianBlur(poly(model['folded']), (0, 0), 0.8)[..., None] * s[..., None]
    fill = np.concatenate([np.clip(rgb, 0, 1) * out[..., 3:], out[..., 3:]], -1)
    # El borde del ala (medio transparente contra el fondo) toma el color de dentro.
    edge = hole & ~solid & (out[..., 3] > 0)
    inner = cv2.GaussianBlur(np.clip(rgb, 0, 1) * s[..., None], (0, 0), 2) / np.maximum(cv2.GaussianBlur(s, (0, 0), 2), 1e-3)[..., None]
    out = out * (1 - soft) + fill * soft
    out[edge, :3] = (inner * out[..., 3:])[edge]
    return out


def open_wing(sheet, model):
    """El ala derecha de la vista de espaldas, con el borde del hombro difuminado."""
    m = poly(model['wing'])
    inside = cv2.distanceTransform((m > 0.5).astype(np.uint8), cv2.DIST_L2, 5)
    return cell_of(sheet, 4, 3) * (m * smoothstep(0, 7, inside))[..., None]


def turned(wing, model, at, degrees, flip=False, scale=1.0):
    """El ala con la raíz en [at] y la punta hacia [degrees]; con [flip], reflejada por su eje."""
    root, tip = np.array(model['root'], np.float64), np.array(model['tip'], np.float64)
    a0 = np.arctan2(tip[1] - root[1], tip[0] - root[0])
    a1 = -np.radians(degrees)
    k = model['scale'] * scale

    def rot(a):
        return np.array([[np.cos(a), -np.sin(a)], [np.sin(a), np.cos(a)]])
    m = rot(a1) @ np.diag([1, -1 if flip else 1]) @ rot(-a0) * k
    t = np.array(at) - m @ root
    return np.clip(cv2.warpAffine(wing, np.concatenate([m, t[:, None]], 1), (CELL, CELL), flags=cv2.INTER_CUBIC), 0, 1)


def wings_at(wing, model, angle):
    """El ala de cerca hacia [angle] y, si va alzada, la de detrás (si no, None)."""
    sx, sy = model['shoulder']
    near = turned(wing, model, (sx - 3, sy - 3) if angle < 0 else (sx, sy), angle, flip=angle < 0)
    far = turned(wing, model, (sx - 11, sy - 6), angle + 16, scale=0.94) if angle > 60 else None
    return near, far


def belly_of(cell):
    """El cuerpo sin lo fino (patas), y hasta dónde baja en cada columna."""
    solid = (cell[..., 3] > (0.4 if cell.dtype == np.float32 else 100)).astype(np.uint8)
    body = cv2.morphologyEx(solid, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (31, 31)))
    floor = np.array([np.nonzero(body[:, c])[0].max() if body[:, c].any() else 0 for c in range(CELL)], np.float32)
    return body, floor


def legs_of(cell, hip=None):
    """La máscara (0 a 1) de las patas: lo fino de debajo de la barriga (con [hip], solo alrededor de esa columna)."""
    body, floor = belly_of(cell)
    ys, xs = np.nonzero(body)
    belly, left, right = ys.max(), xs.min(), xs.max()
    x, y = np.meshgrid(np.arange(CELL), np.arange(CELL))
    # De perfil, la cola sale por detrás: solo se mira debajo de la barriga.
    under = np.abs(x - (left + right) / 2) < (right - left) * 0.42
    if hip is not None:
        under &= np.abs(x - hip) < 24
    legs = under & (y > np.where(floor > 0, np.minimum(floor + 1, belly), belly)[None, :])
    mask = cv2.GaussianBlur(legs.astype(np.float32), (0, 0), 0.6)
    mask[legs & (y > belly + 1)] = 1
    return mask


def without_legs(cell, hip=None):
    """La casilla (premultiplicada, o en 0-255 sin multiplicar) sin las patas: es el hueco para dibujarlas recogidas."""
    keep = 1 - legs_of(cell, hip)
    out = cell.astype(np.float32).copy()
    if cell.dtype == np.float32:
        return out * keep[..., None]
    out[..., 3] *= keep
    return out.round().astype(np.uint8)


def leg_colors(sheet):
    """Los colores de las patas de la hoja (de la casilla de pie): sombra, medio y luz."""
    cell = cell_of(sheet, 1, 0)
    px = cell[(legs_of(cell) > 0.95) & (cell[..., 3] > 0.9)][:, :3]
    px = px[np.argsort(px.sum(1))]
    n = len(px)
    return [np.median(px[int(n * a):max(int(n * b), int(n * a) + 1)], 0) for a, b in ((0.05, 0.25), (0.4, 0.65), (0.8, 0.97))]


ZOOM = 6


def draw_strokes(im, strokes):
    """Pinta sobre [im] (premultiplicada) trazos redondeados: (puntos, grosor, color)."""
    for points, width, color in strokes:
        m = np.zeros((CELL * ZOOM, CELL * ZOOM), np.uint8)
        pts = np.round((np.array(points, np.float32) + 0.5) * ZOOM).astype(np.int32)
        cv2.polylines(m, [pts], False, 255, max(1, int(round(width * ZOOM))), cv2.LINE_AA)
        a = cv2.resize(m, (CELL, CELL), interpolation=cv2.INTER_AREA).astype(np.float32)[..., None] / 255
        im = np.concatenate([np.array(color, np.float32) * a, a], -1) + im * (1 - a)
    return im


def folded_foot(floor, x0, colors, shade, size):
    """Los trazos de una pata recogida: el tarso pegado a la barriga, hacia atrás desde [x0], y los dedos cerrados."""
    dark, mid, light = (np.array(c) * shade for c in colors)
    edge = dark * 0.78
    xs = np.linspace(x0, x0 + 15 * size, 9)
    line = np.stack([xs, np.interp(xs, np.arange(CELL), floor) + 0.6], 1)
    # La espinilla no se dobla con la barriga: es la cuerda, un poco hundida en el plumón.
    t = np.linspace(0, 1, 9)[:, None]
    line = (line[0] * (1 - t) + line[-1] * t) * 0.65 + line * 0.35
    ankle = line[-1]
    ahead = line[-1] - line[-3]
    base = np.arctan2(ahead[1], ahead[0])
    toes = []
    # De la de detrás a la de delante: cada dedo sale hacia atrás y se cierra hacia la barriga por debajo.
    for turn, length in ((-0.25, 7.5), (0.25, 8.0), (0.75, 6.5)):
        a = base + turn
        u = np.linspace(0, 1, 7)[:, None]
        way = ankle + u * length * size * np.array([np.cos(a), np.sin(a)]) + (u ** 2) * size * np.array([-1.2, 2.0])
        toes.append(way)
    out = [(line, 3.8 * size, edge), (line, 3.0 * size, mid)]
    for w in toes:
        out += [(w, 4.6 * size, edge), (w, 3.8 * size, mid), (w[1:-2] - [0.2, 0.7 * size], 1.5 * size, mid * 0.45 + light * 0.55), (w[-1:].repeat(2, 0) + [0.5, 0.5], 1.6 * size, edge * 0.55)]
    out.append((line[1:-1] - [0, 0.5 * size], 1.1 * size, mid * 0.5 + light * 0.5))
    return out


def fold_profile(cell, colors, x0, size=1.12):
    """La casilla de perfil, ya sin patas, con las dos recogidas: la de detrás asoma algo más adelante y en sombra."""
    _, floor = belly_of(cell)
    k = np.exp(-0.5 * (np.arange(-9, 10) / 3.0) ** 2)
    floor = np.convolve(np.pad(floor, 9, mode='edge'), k / k.sum(), 'valid')
    far = draw_strokes(np.zeros_like(cell), folded_foot(floor + 0.5, x0 - 8 * size, colors, 0.72, size * 0.92))
    im = over(cell, far)
    near = draw_strokes(np.zeros_like(cell), folded_foot(floor - 1.2, x0, colors, 1.0, size))
    # El arranque del tarso se pierde en el plumón, y el pie deja algo de sombra en la barriga.
    near *= smoothstep(x0 - 1, x0 + 7, np.arange(CELL))[None, :, None]
    im[..., :3] *= (1 - 0.25 * cv2.GaussianBlur(near[..., 3], (0, 0), 1.8))[..., None]
    return over(near, im)


def fold_front(sheet):
    """El vuelo de frente (fila 6): los pies de verdad (los de la fila 3), encogidos contra la barriga."""
    stand = cell_of(sheet, 3, 0)
    legs = legs_of(stand)
    feet = stand * legs[..., None]
    ys = np.nonzero((feet[..., 3] > 0.5).any(1))[0]
    sole = ys.max()
    # Solo los dedos: la pata queda dentro del plumón.
    y = np.arange(CELL)[:, None]
    feet *= smoothstep(sole - 9.5, sole - 7.5, y)[..., None]
    for c in range(3):
        sl = (slice(6 * CELL, 7 * CELL), slice(c * CELL, (c + 1) * CELL))
        cell = cell_of(sheet, 6, c)
        if not (cell[..., 3] > 0.4).any():
            continue
        body, _ = belly_of(cell)
        im = without_legs(cell)
        up = int(sole - np.nonzero(body.any(1))[0].max() - 4)
        toes = np.roll(feet, -up, 0)
        shadow = cv2.GaussianBlur(toes[..., 3], (0, 0), 1.6)
        im[..., :3] *= (1 - 0.35 * shadow)[..., None]
        sheet[sl] = to_bytes(over(toes, im))
    return sheet


def to_bytes(im):
    a = im[..., 3:]
    rgb = np.where(a > 0, im[..., :3] / np.maximum(a, 1e-4), 0)
    return (np.clip(np.concatenate([rgb, a], -1), 0, 1) * 255).round().astype(np.uint8)


def hip_of(sheet):
    """Entre las dos patas, de pie: desde ahí se recogen."""
    cell = cell_of(sheet, 1, 0)
    xs = np.nonzero((legs_of(cell) > 0.9) & (cell[..., 3] > 0.5))[1]
    return float(np.median(xs)) - 3


def flight_row(sheet, model, fold=True):
    """Los ocho frames de perfil. Con [fold], con las patas recogidas (las esbeltas ponen las suyas: esbeltas.py)."""
    body = bare_body(cell_of(sheet, 1, 0), model)
    body = without_legs(body)
    if fold:
        body = fold_profile(body, leg_colors(sheet), hip_of(sheet))
    wing = open_wing(sheet, model)
    row = []
    for angle, lift in FRAMES:
        near, far = wings_at(wing, model, angle)
        im = body.copy()
        # La sombra del ala sobre el cuerpo.
        shadow = cv2.GaussianBlur(near[..., 3], (0, 0), 3)
        im[..., :3] *= (1 - 0.22 * shadow)[..., None]
        im = over(near, im)
        if far is not None:
            far[..., :3] *= 0.72
            im = over(im, far)
        if lift:
            im = np.roll(im, -lift, 0)
        row.append(to_bytes(im))
    return np.concatenate(row, 1)


def main(names):
    out_dir = os.environ.get('OUT', DRAWABLE)
    for name in names or [*SPECIES, *REPEAT]:
        file = f'pet_{name}.png'
        sheet = np.array(Image.open(os.path.join(DRAWABLE, file)).convert('RGBA'))
        if name in SPECIES:
            sheet[:CELL, :8 * CELL] = flight_row(sheet, MODELS[SPECIES[name]])
            sheet = fold_front(sheet)
        for to, source in REPEAT.get(name, {}).items():
            sheet[:CELL, to * CELL:(to + 1) * CELL] = sheet[:CELL, source * CELL:(source + 1) * CELL]
        if name in TUCK:
            for c in range(8):
                cell = without_legs(cell_of(sheet, 0, c), hip_of(sheet))
                sheet[:CELL, c * CELL:(c + 1) * CELL] = to_bytes(fold_profile(cell, leg_colors(sheet), hip_of(sheet)))
            sheet = fold_front(sheet)
        Image.fromarray(sheet).save(os.path.join(out_dir, file), optimize=True)
        print(name)


if __name__ == '__main__':
    main(sys.argv[1:])
