"""Genera las hojas del señuelo de madera (minijuego del señuelo) repintando la hoja de referencia.

Parte de `pet_reference.png` (las mismas casillas y animaciones que todos los pájaros, 176 × 176)
y la convierte en un pájaro de madera tallada: el brillo de cada píxel se conserva (el sombreado
del modelo) y el color pasa a una paleta de madera con vetas. Saca tres hojas, una por vida:
- `decoy_1.png`: madera clara sin pintar (1 de vida);
- `decoy_2.png`: pintado (cabeza verde, cuerpo pardo, pecho crema), algo gastado (2 de vida);
- `decoy_3.png`: pintado y con refuerzos de metal (bandas grises con remaches) (3 de vida).
Además, `ui_decoy.png`: el icono del botón del señuelo (192 × 192).
El ojo (lo muy oscuro y lo muy claro sin color) queda como un ojo pintado y el pico, en madera
oscura.

Uso (desde la raíz del repositorio):
    python3 tools/decoy_sprites/generate_decoy.py
"""
import os

import numpy as np
from PIL import Image

DRAWABLE = os.path.join(os.path.dirname(__file__), '..', '..', 'composeApp', 'src', 'commonMain',
                        'composeResources', 'drawable')
CELL = 176


def wood_grain(h, w):
    """Vetas: bandas onduladas casi horizontales, de 0 (oscuro) a 1 (claro)."""
    y, x = np.mgrid[0:h, 0:w].astype(np.float32)
    rng = np.random.default_rng(7)
    phase = rng.uniform(0, 2 * np.pi, size=3)
    wave = (np.sin(x / 23.0 + phase[0]) * 3.0 + np.sin(x / 9.0 + phase[1]) * 1.2)
    rings = np.sin((y + wave) / 1.6 + np.sin(x / 41.0 + phase[2]) * 2.0)
    return (rings * 0.5 + 0.5) ** 2.2


def lerp(a, b, t):
    return a + (b - a) * t[..., None]


def main():
    src = Image.open(os.path.join(DRAWABLE, 'pet_reference.png')).convert('RGBA')
    rgba = np.asarray(src).astype(np.float32) / 255.0
    rgb, alpha = rgba[..., :3], rgba[..., 3]
    h, w = alpha.shape
    lum = rgb @ np.array([0.299, 0.587, 0.114], dtype=np.float32)
    sat = rgb.max(-1) - rgb.min(-1)
    # El cuerpo de la referencia es azul: lo naranja (pico, patas) se distingue por el rojo.
    orange = (rgb[..., 0] > rgb[..., 2] + 0.15)
    eye_dark = lum < 0.16
    eye_white = (lum > 0.82) & (sat < 0.12)
    grain = wood_grain(h, w)

    # Sombreado normalizado (el azul de la referencia va de ~0,35 a ~0,85 de brillo).
    shade = np.clip((lum - 0.25) / 0.6, 0, 1)
    light = np.array([0.86, 0.70, 0.48], dtype=np.float32)
    dark = np.array([0.45, 0.30, 0.17], dtype=np.float32)
    raw = lerp(dark, light, shade * 0.8 + grain * 0.2)
    raw *= (0.88 + 0.12 * grain)[..., None]

    def finish(body):
        out = body.copy()
        out[orange] = lerp(np.array([0.30, 0.18, 0.09]), np.array([0.55, 0.36, 0.18]), shade)[orange]
        out[eye_dark] = np.array([0.08, 0.06, 0.05])
        out[eye_white] = np.array([0.93, 0.88, 0.70])
        return out

    # Pintado: por alturas dentro de cada casilla (cabeza arriba, pecho abajo), con desgaste.
    yy = (np.mgrid[0:h, 0:w][0] % CELL) / CELL
    head = np.clip((0.60 - yy) / 0.06, 0, 1)
    belly = np.clip((yy - 0.72) / 0.06, 0, 1)
    paint_body = lerp(np.array([0.25, 0.16, 0.10]), np.array([0.62, 0.44, 0.27]), shade)
    paint_head = lerp(np.array([0.06, 0.22, 0.14]), np.array([0.20, 0.52, 0.32]), shade)
    paint_belly = lerp(np.array([0.55, 0.48, 0.36]), np.array([0.93, 0.86, 0.68]), shade)
    painted = lerp(paint_body, paint_head, head)
    painted = lerp(painted, paint_belly, belly * (1 - head))
    # Desgaste: donde la veta es más clara asoma la madera.
    wear = np.clip((grain - 0.78) / 0.2, 0, 1) * 0.6
    painted = lerp(painted, raw, wear)

    # Metal: dos bandas verticales por casilla, centradas en el cuerpo, con remaches.
    xx = (np.mgrid[0:h, 0:w][1] % CELL) / CELL
    metal = np.zeros_like(alpha)
    for c in (0.40, 0.62):
        metal = np.maximum(metal, np.clip(1 - np.abs(xx - c) / 0.028, 0, 1))
    metal = (metal > 0.35).astype(np.float32)
    steel = lerp(np.array([0.30, 0.32, 0.36]), np.array([0.78, 0.80, 0.84]), shade)
    rivet_rows = np.abs(((yy * 10) % 1) - 0.5) < 0.12
    rivets = metal.astype(bool) & rivet_rows & (np.abs(xx - 0.40) < 0.012) | \
        metal.astype(bool) & rivet_rows & (np.abs(xx - 0.62) < 0.012)
    reinforced = lerp(painted, steel, metal * (alpha > 0.5) * (~eye_dark) * (~eye_white) * (~orange))
    reinforced[rivets] = np.array([0.92, 0.92, 0.95])

    for name, body in (('decoy_1.png', raw), ('decoy_2.png', painted), ('decoy_3.png', reinforced)):
        out = np.concatenate([np.clip(finish(body), 0, 1), alpha[..., None]], axis=-1)
        Image.fromarray((out * 255).astype(np.uint8), 'RGBA').save(os.path.join(DRAWABLE, name))
        print('escrita', name)

    # El icono del botón del señuelo (ui_decoy.png, 192 × 192): el primer frame del pintado, recortado.
    painted_sheet = Image.open(os.path.join(DRAWABLE, 'decoy_2.png'))
    cell = painted_sheet.crop((0, 0, CELL, CELL))
    cell = cell.crop(cell.getbbox())
    side = max(cell.size)
    square = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    square.paste(cell, ((side - cell.width) // 2, (side - cell.height) // 2))
    square.resize((192, 192), Image.LANCZOS).save(os.path.join(DRAWABLE, 'ui_decoy.png'))
    print('escrita ui_decoy.png')


if __name__ == '__main__':
    main()
