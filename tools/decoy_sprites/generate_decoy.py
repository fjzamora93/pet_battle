"""Genera las hojas del señuelo (minijuego del señuelo) repintando la hoja de referencia.

Parte de `pet_reference.png` (las mismas casillas y animaciones que todos los pájaros, 176 × 176)
y la convierte en un pájaro de un material: el brillo de cada píxel se conserva (el sombreado del
modelo) y el color pasa al del material. Saca tres hojas, una por vida; al perder una vida, el
señuelo pasa a la hoja de la vida que le queda:
- `decoy_3.png`: acero inoxidable, plateado y pulido, con el cepillado del metal (3 de vida);
- `decoy_2.png`: hierro oxidado / cobre, con placas remachadas y manchas de óxido (2 de vida);
- `decoy_1.png`: madera tallada sin pintar, con sus vetas (1 de vida).
Los rasgos van simplificados, como en una figura tallada o fundida: el ojo entero (iris, pupila y
blanco) y el pico son del mismo material, solo con un surco alrededor del ojo, el blanco del ojo
más claro (un tono pálido del material) y el pico algo más oscuro. Además, `ui_decoy.png`: el icono del botón del señuelo (192 × 192), el de acero con
contorno oscuro (contrasta con la madera del botón).

Uso (desde la raíz del repositorio):
    python3 tools/decoy_sprites/generate_decoy.py
"""
import os

import numpy as np
from PIL import Image, ImageFilter

DRAWABLE = os.path.join(os.path.dirname(__file__), '..', '..', 'composeApp', 'src', 'commonMain',
                        'composeResources', 'drawable')
CELL = 176


def lerp(a, b, t):
    return np.asarray(a, np.float32) + (np.asarray(b, np.float32) - np.asarray(a, np.float32)) * t[..., None]


def wood_grain(h, w):
    """Vetas: bandas onduladas casi horizontales, de 0 (oscuro) a 1 (claro)."""
    y, x = np.mgrid[0:h, 0:w].astype(np.float32)
    rng = np.random.default_rng(7)
    phase = rng.uniform(0, 2 * np.pi, size=3)
    wave = (np.sin(x / 23.0 + phase[0]) * 3.0 + np.sin(x / 9.0 + phase[1]) * 1.2)
    rings = np.sin((y + wave) / 1.6 + np.sin(x / 41.0 + phase[2]) * 2.0)
    return (rings * 0.5 + 0.5) ** 2.2


def value_noise(h, w, cell, seed):
    """Ruido suave (0..1): una rejilla aleatoria de [cell] px ampliada con suavizado."""
    rng = np.random.default_rng(seed)
    small = rng.random((h // cell + 2, w // cell + 2)).astype(np.float32)
    img = Image.fromarray((small * 255).astype(np.uint8)).resize(((w // cell + 2) * cell, (h // cell + 2) * cell), Image.BICUBIC)
    return np.asarray(img, np.float32)[:h, :w] / 255.0


def fractal_noise(h, w, seed):
    """Ruido de varias escalas (manchas grandes con borde irregular), 0..1."""
    n = value_noise(h, w, 24, seed) * 0.55 + value_noise(h, w, 9, seed + 1) * 0.3 + value_noise(h, w, 4, seed + 2) * 0.15
    return np.clip(n, 0, 1)


def grow(mask, px):
    """[mask] ensanchada [px] píxeles."""
    img = Image.fromarray((mask * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(2 * px + 1))
    return np.asarray(img) > 127


def shrink(mask, px):
    """[mask] estrechada [px] píxeles."""
    img = Image.fromarray((mask * 255).astype(np.uint8)).filter(ImageFilter.MinFilter(2 * px + 1))
    return np.asarray(img) > 127


def blobs(mask):
    """Las manchas conexas de [mask] (cada una como máscara), de la más grande a la más pequeña."""
    left = mask.copy()
    out = []
    while left.any():
        seed = np.zeros_like(left)
        iy, ix = np.argwhere(left)[0]
        seed[iy, ix] = True
        while True:
            g = seed.copy()
            g[1:] |= seed[:-1]
            g[:-1] |= seed[1:]
            g[:, 1:] |= seed[:, :-1]
            g[:, :-1] |= seed[:, 1:]
            g &= left
            if (g == seed).all():
                break
            seed = g
        out.append(seed)
        left &= ~seed
    return sorted(out, key=lambda b: -b.sum())


def eye_ovals(white, dark, solid):
    """Óvalo de cada ojo: el blanco más la pupila y el contorno pegados, en cada casilla."""
    h, w = white.shape
    eye = np.zeros_like(white)
    yy, xx = np.mgrid[0:CELL, 0:CELL]
    for cy in range(0, h, CELL):
        for cx in range(0, w, CELL):
            cw = white[cy:cy + CELL, cx:cx + CELL]
            cd = dark[cy:cy + CELL, cx:cx + CELL]
            for blob in blobs(cw):
                if blob.sum() < 15:
                    continue  # brillos sueltos, no un ojo
                # Lo oscuro a menos de 6 px del blanco: pupila y contorno.
                part = blob | (cd & grow(blob, 6))
                ys, xs = np.nonzero(part)
                y0, y1, x0, x1 = ys.min(), ys.max(), xs.min(), xs.max()
                ry, rx = (y1 - y0) / 2 + 0.5, (x1 - x0) / 2 + 0.5
                oval = ((yy - (y0 + y1) / 2) / ry) ** 2 + ((xx - (x0 + x1) / 2) / rx) ** 2 <= 1
                eye[cy:cy + CELL, cx:cx + CELL] |= oval
    return eye & solid


def main():
    src = Image.open(os.path.join(DRAWABLE, 'pet_reference.png')).convert('RGBA')
    rgba = np.asarray(src).astype(np.float32) / 255.0
    rgb, alpha = rgba[..., :3], rgba[..., 3]
    h, w = alpha.shape
    lum = (rgb * np.array([0.299, 0.587, 0.114], dtype=np.float32)).sum(-1)
    sat = rgb.max(-1) - rgb.min(-1)
    solid = alpha > 0.5
    # El cuerpo de la referencia es azul: lo naranja (pico, patas) se distingue por el rojo.
    beak = (rgb[..., 0] > rgb[..., 2] + 0.15) & solid
    # El ojo: en cada casilla, cada mancha del blanco del ojo con la pupila y el contorno oscuros
    # que tiene pegados, rellena como el óvalo que la encierra (iris incluido).
    white = (lum > 0.82) & (sat < 0.12) & solid
    dark = lum < 0.16
    eye = eye_ovals(white, dark, solid)
    groove = grow(eye, 2) & solid & ~eye
    # El blanco del ojo, más claro que el resto del óvalo (suavizado en el borde), para que el ojo
    # se lea y no quede plano.
    sclera = np.asarray(Image.fromarray((white & eye).astype(np.uint8) * 255).filter(ImageFilter.GaussianBlur(0.8)),
                        np.float32) / 255.0 * eye

    # Sombreado normalizado (el azul de la referencia va de ~0,35 a ~0,85 de brillo). Dentro del
    # ojo, uno fijo y algo convexo (de arriba a abajo), como un botón tallado.
    shade = np.clip((lum - 0.25) / 0.6, 0, 1)
    yy = np.mgrid[0:h, 0:w][0].astype(np.float32)
    # Más claro arriba y más oscuro abajo dentro de cada ojo (abombado): por la distancia al borde
    # de arriba del ojo.
    eye_top = np.zeros_like(eye)
    eye_top[1:] = eye[1:] & ~eye[:-1]
    above = np.maximum.accumulate(np.where(eye_top, yy, -1), axis=0)
    depth = np.clip((yy - above) / 18.0, 0, 1)
    shade = np.where(eye, 0.85 - 0.4 * depth, shade)
    shade = np.where(groove, shade * 0.4, shade)
    shade = np.where(beak, shade * 0.75, shade)

    xx_cell = (np.mgrid[0:h, 0:w][1] % CELL).astype(np.float32)
    yy_cell = (np.mgrid[0:h, 0:w][0] % CELL).astype(np.float32)

    # 1 de vida: madera tallada.
    grain = wood_grain(h, w)
    wood = lerp([0.42, 0.28, 0.16], [0.86, 0.70, 0.48], shade * 0.82 + grain * 0.18)
    wood *= (0.9 + 0.1 * grain)[..., None]

    # 2 de vida: hierro oxidado y cobre. Cobre con brillo metálico, manchas de óxido mate y placas
    # remachadas (juntas cada 26 px de la casilla, con un remache en cada cruce).
    copper = lerp([0.28, 0.12, 0.06], [0.86, 0.50, 0.30], shade)
    spec = np.clip((shade - 0.78) / 0.22, 0, 1) ** 2
    copper = lerp(copper, [1.0, 0.82, 0.62], spec * 0.7)
    rust_n = fractal_noise(h, w, 11)
    rust = np.clip((rust_n - 0.46) / 0.12, 0, 1)
    rust_col = lerp([0.25, 0.10, 0.04], [0.62, 0.30, 0.12], shade * 0.8 + value_noise(h, w, 3, 5) * 0.2)
    iron = lerp(copper, rust_col, rust * 0.85)
    pits = (value_noise(h, w, 2, 9) > 0.86) & (rust > 0.3)
    iron[pits] *= 0.7
    P = 34  # lado de cada placa
    sx = ((xx_cell + 5) % P) - P / 2
    sy = ((yy_cell + 11) % P) - P / 2
    seams = ((np.abs(sx) < 0.7) | (np.abs(sy) < 0.7)) & ~eye & ~groove & ~beak
    iron[seams] *= 0.72
    # Remaches en las esquinas de cada placa, un poco hacia dentro.
    rx = (np.abs(np.abs(sx) - 4) < 1.6)
    ry = (np.abs(np.abs(sy) - 4) < 1.6)
    rivets = rx & ry & ~eye & ~groove & ~beak
    rivet_light = (sx + sy) < 0
    iron[rivets] = lerp([0.30, 0.15, 0.08], [0.95, 0.70, 0.50], shade)[rivets]

    # 3 de vida: acero inoxidable. Plateado con el reflejo del entorno en bandas (oscuro y claro
    # alternos, como el metal pulido), cepillado horizontal fino y brillo blanco en lo más claro.
    env = 0.5 + 0.5 * np.sin(shade * np.pi * 2.6 - 0.9)
    tone = np.clip(shade * 0.45 + env * 0.55, 0, 1) ** 1.3
    brushed = np.asarray(Image.fromarray((np.random.default_rng(3).random((h, w)) * 255).astype(np.uint8))
                         .filter(ImageFilter.BoxBlur(0)).resize((w // 12, h), Image.BILINEAR).resize((w, h), Image.BILINEAR),
                         np.float32) / 255.0
    tone = np.clip(tone + (brushed - 0.5) * 0.12, 0, 1)
    steel = lerp([0.16, 0.18, 0.22], [0.95, 0.96, 0.98], tone)
    steel = lerp(steel, [1.0, 1.0, 1.0], np.clip((shade - 0.86) / 0.14, 0, 1) ** 1.5 * 0.85)
    # Un toque frío en las sombras (refleja el cielo).
    steel = lerp(steel, [0.42, 0.50, 0.62], np.clip(0.4 - tone, 0, 0.4))

    pale = {'decoy_1.png': [0.97, 0.90, 0.76], 'decoy_2.png': [1.0, 0.84, 0.70], 'decoy_3.png': [1.0, 1.0, 1.0]}
    for name, body in (('decoy_1.png', wood), ('decoy_2.png', iron), ('decoy_3.png', steel)):
        body = lerp(body, pale[name], sclera * 0.6)
        out = np.concatenate([np.clip(body, 0, 1), alpha[..., None]], axis=-1)
        Image.fromarray((out * 255).astype(np.uint8)).save(os.path.join(DRAWABLE, name))
        print('escrita', name)

    # El icono del botón del señuelo (ui_decoy.png, 192 × 192): el primer frame del de acero, recortado
    # y con un contorno oscuro grueso, como los demás iconos: el plateado destaca sobre la madera del
    # botón (el de madera se perdía en ella).
    sheet = Image.open(os.path.join(DRAWABLE, 'decoy_3.png'))
    cell = sheet.crop((0, 0, CELL, CELL))
    cell = cell.crop(cell.getbbox())
    pad = 10
    side = max(cell.size) + 2 * pad
    square = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    square.paste(cell, ((side - cell.width) // 2, (side - cell.height) // 2))
    a = np.asarray(square, np.float32) / 255.0
    solid = a[..., 3] > 0.5
    ring = grow(solid, 7) & ~solid
    outline = np.zeros_like(a)
    outline[..., :3] = [0.17, 0.10, 0.06]
    outline[..., 3] = ring | solid
    # El pájaro encima del contorno.
    k = a[..., 3:4]
    out = outline.copy()
    out[..., :3] = a[..., :3] * k + outline[..., :3] * (1 - k)
    out[..., 3] = np.maximum(outline[..., 3], a[..., 3])
    icon = Image.fromarray((np.clip(out, 0, 1) * 255).astype(np.uint8))
    icon.resize((192, 192), Image.LANCZOS).save(os.path.join(DRAWABLE, 'ui_decoy.png'))
    print('escrita ui_decoy.png')


if __name__ == '__main__':
    main()
