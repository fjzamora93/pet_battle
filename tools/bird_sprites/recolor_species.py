"""Crea la hoja de una especie nueva repintando la hoja de otra que ya existe.

La especie nueva hereda la silueta, las animaciones y el sombreado de la hoja base: solo
cambian los colores. Cada especie (en SPECIES) dice de qué hoja parte y qué zonas de color
cambia: cada zona es un color de la base (su centro, en RGB) y el color que pasa a tener.

Cómo se repinta cada píxel opaco (en espacio Lab):
1. Se reparte entre las zonas según lo cerca que está de cada centro (peso gaussiano, SIGMA):
   así los bordes entre zonas quedan suaves, sin dientes.
2. Cada zona desplaza el color del píxel lo que va de su centro al color nuevo. El tono (a, b)
   se sustituye y el brillo (L) se lleva al del color nuevo conservando el sombreado: la
   diferencia con el centro se multiplica por `gain` (menos de 1 aplana, más de 1 marca).
   Las zonas con destino None no cambian (sirven para que su color no lo arrastre otra zona:
   los ojos, el contorno).
3. El blanco de los ojos y los reflejos se protegen: el cambio se apaga en lo claro y casi sin
   color. En las bases blancas (paloma, `eye_guard`) eso no sirve, porque el plumaje también
   es blanco: allí se protege solo lo claro pegado a la pupila (lo único oscuro de la hoja).

Los centros de las zonas salen de agrupar (k-medias en Lab) los colores opacos de cada hoja
base.

Uso (desde la raíz del repositorio):
    python3 tools/bird_sprites/recolor_species.py            # todas
    python3 tools/bird_sprites/recolor_species.py mirlo      # solo esas
    PREVIEW=dir python3 tools/bird_sprites/recolor_species.py   # además, una vista previa por especie
Ver docs/sprites-de-pajaros.md.
"""
import os
import sys

import cv2
import numpy as np
from PIL import Image

DRAWABLE = os.path.join(os.path.dirname(__file__), '..', '..', 'composeApp', 'src', 'commonMain',
                        'composeResources', 'drawable')
CELL = 176
# Anchura del reparto entre zonas (en unidades Lab).
SIGMA = 14.0


def zone(src, dst=None, gain=1.0, chroma=1.0):
    """Una zona: color de la base `src`, color nuevo `dst` (None: no cambia), cuánto se
    conserva el sombreado (`gain`) y cuánto de la variación de tono de la base (`chroma`)."""
    return dict(src=src, dst=dst, gain=gain, chroma=chroma)


SPECIES = {
    # --- Sangre ---
    # Milano real, del cernícalo: cuerpo rojizo intenso y cabeza gris blanquecina.
    'milano': dict(base='pet_kestrel.png', out='pet_milano.png', zones=[
        zone((210, 157, 120), (186, 84, 46)),
        zone((174, 114, 81), (140, 52, 30)),
        zone((133, 128, 144), (214, 212, 206), gain=0.8),
        zone((165, 164, 181), (232, 230, 224), gain=0.8),
        zone((237, 217, 194), (205, 120, 70)),
        zone((105, 83, 82), (90, 40, 28)),
        zone((237, 168, 32)),
        zone((38, 29, 30)),
    ]),
    # Alcaudón común, del abejaruco (por su antifaz negro): píleo castaño, partes de abajo
    # blancas y alas negras.
    'alcaudon': dict(base='pet_bee_eater.png', out='pet_alcaudon.png', zones=[
        zone((157, 70, 38), (150, 66, 40)),
        zone((204, 124, 70), (176, 92, 58)),
        zone((226, 197, 88), (238, 235, 228), chroma=0.2),
        zone((93, 167, 138), (52, 50, 52), chroma=0.1),
        zone((53, 126, 143), (232, 226, 218), chroma=0.1),
        zone((57, 81, 84), (32, 30, 32), chroma=0.1),
        zone((226, 229, 212)),
        zone((33, 27, 25)),
    ]),
    # --- Tierra ---
    # Gorrión, del cernícalo: píleo gris, dorso castaño, vientre gris claro y pico oscuro.
    'gorrion': dict(base='pet_kestrel.png', out='pet_gorrion.png', zones=[
        zone((210, 157, 120), (166, 104, 56)),
        zone((174, 114, 81), (112, 64, 32)),
        zone((133, 128, 144), (118, 106, 96)),
        zone((165, 164, 181), (150, 138, 126)),
        zone((237, 217, 194), (206, 202, 192), chroma=0.5),
        zone((105, 83, 82), (70, 50, 36)),
        zone((237, 168, 32), (70, 62, 58), gain=0.6),
        zone((38, 29, 30)),
    ]),
    # Pito real (pájaro carpintero), de la abubilla: verde, con el barrado negro y blanco de
    # las alas.
    'carpintero': dict(base='pet_abubilla.png', out='pet_carpintero.png', zones=[
        zone((231, 150, 91), (138, 172, 66)),
        zone((194, 110, 59), (200, 40, 40)),
        zone((226, 185, 153), (206, 214, 150)),
        zone((163, 137, 125), (120, 134, 92)),
        zone((114, 86, 77), (70, 90, 50)),
        zone((236, 230, 226)),
        zone((61, 50, 51)),
        zone((25, 23, 24)),
    ]),
    # --- Aire ---
    # Mito, de la lavandera: cabeza blanca con lista negra y escapulares rosadas.
    'mito': dict(base='pet_lavandera.png', out='pet_mito.png', zones=[
        zone((109, 105, 113), (176, 128, 138)),
        zone((140, 136, 143), (206, 166, 172)),
        zone((180, 173, 175), (228, 206, 206)),
        zone((213, 207, 206), (238, 228, 226)),
        zone((73, 70, 77), (86, 66, 72)),
        zone((241, 240, 238)),
        zone((43, 43, 49)),
        zone((19, 19, 23)),
    ]),
    # --- Fuego ---
    # Petirrojo, de la golondrina: cara y pecho naranjas, dorso pardo oliváceo y vientre
    # blanquecino.
    'petirrojo': dict(base='pet_golondrina.png', out='pet_petirrojo.png', zones=[
        zone((180, 74, 53), (230, 112, 40)),
        zone((103, 62, 63), (170, 80, 34)),
        zone((32, 43, 89), (88, 76, 50)),
        zone((54, 74, 138), (122, 106, 70)),
        zone((96, 114, 168), (152, 136, 100)),
        zone((19, 18, 38), (36, 30, 24)),
        zone((236, 216, 197), (234, 230, 224)),
        zone((200, 157, 136), (192, 182, 172)),
    ]),
    # Estrilda común, del pájaro de referencia: pardo grisáceo, pecho rosado y pico rojo.
    'estrilda': dict(base='pet_reference.png', out='pet_estrilda.png', zones=[
        zone((57, 191, 239), (152, 130, 114)),
        zone((33, 161, 207), (126, 104, 90)),
        zone((102, 214, 245), (196, 172, 158)),
        zone((38, 112, 147), (88, 72, 62)),
        zone((215, 240, 240), (238, 206, 202)),
        zone((226, 121, 20), (216, 32, 36)),
        zone((35, 27, 30)),
    ]),
    # --- Electricidad ---
    # Vencejo, de la golondrina: todo pardo negruzco, con la garganta clara.
    'vencejo': dict(base='pet_golondrina.png', out='pet_vencejo.png', zones=[
        zone((180, 74, 53), (176, 168, 158), chroma=0.1),
        zone((103, 62, 63), (76, 68, 62), chroma=0.1),
        zone((32, 43, 89), (44, 40, 38), chroma=0.1),
        zone((54, 74, 138), (62, 56, 52), chroma=0.1),
        zone((96, 114, 168), (90, 82, 76), chroma=0.1),
        zone((19, 18, 38), (22, 20, 20), chroma=0.1),
        zone((236, 216, 197), (66, 60, 56), chroma=0.1),
        zone((200, 157, 136), (84, 76, 70), chroma=0.1),
    ]),
    # --- Luz ---
    # Jilguero, de la golondrina: cara roja, cabeza y alas negras con amarillo, vientre ante.
    'jilguero': dict(base='pet_golondrina.png', out='pet_jilguero.png', zones=[
        zone((180, 74, 53), (206, 34, 42)),
        zone((103, 62, 63), (122, 26, 32)),
        zone((32, 43, 89), (30, 27, 26)),
        zone((54, 74, 138), (52, 46, 40)),
        zone((96, 114, 168), (236, 192, 30)),
        zone((19, 18, 38), (18, 16, 16)),
        zone((236, 216, 197), (242, 234, 218)),
        zone((200, 157, 136), (196, 154, 106)),
    ]),
    # Mosquitero, del pájaro de referencia: verde oliva, más claro y amarillento por debajo,
    # pico y patas oscuros.
    'mosquitero': dict(base='pet_reference.png', out='pet_mosquitero.png', zones=[
        zone((57, 191, 239), (150, 160, 82)),
        zone((33, 161, 207), (122, 132, 62)),
        zone((102, 214, 245), (204, 204, 124)),
        zone((38, 112, 147), (86, 92, 46)),
        zone((215, 240, 240), (240, 238, 204)),
        zone((226, 121, 20), (78, 62, 46), gain=0.6),
        zone((35, 27, 30)),
    ]),
    # --- Oscuridad ---
    # Curruca cabecinegra, de la urraca: gris oscuro, cabeza negra y vientre gris claro.
    'curruca': dict(base='pet_magpie.png', out='pet_curruca.png', zones=[
        zone((32, 41, 59), (92, 92, 98), chroma=0.2),
        zone((18, 22, 31), (34, 34, 38), chroma=0.2),
        zone((56, 69, 91), (124, 124, 130), chroma=0.2),
        zone((84, 106, 139), (150, 150, 156), chroma=0.2),
        zone((33, 60, 143), (110, 110, 116), chroma=0.2),
        zone((136, 146, 163), (170, 170, 174), chroma=0.2),
        zone((189, 192, 197), (196, 194, 192)),
        zone((234, 235, 237), (222, 220, 216)),
    ]),
    # Mirlo, del pájaro de referencia: negro, con el pico y las patas naranjas (el cuervo es
    # más grande y de pico gris).
    'mirlo': dict(base='pet_reference.png', out='pet_mirlo.png', zones=[
        zone((57, 191, 239), (40, 38, 40), gain=0.6, chroma=0.1),
        zone((33, 161, 207), (30, 28, 30), gain=0.6, chroma=0.1),
        zone((102, 214, 245), (58, 56, 58), gain=0.6, chroma=0.1),
        zone((38, 112, 147), (20, 19, 20), gain=0.6, chroma=0.1),
        zone((215, 240, 240), (92, 90, 92), chroma=0.1),
        zone((226, 121, 20), (246, 156, 16)),
        zone((35, 27, 30)),
    ]),
    # Chotacabras, de la golondrina (alas y cola largas): pardo grisáceo críptico, como la
    # corteza, con la garganta algo más clara.
    'chotacabras': dict(base='pet_golondrina.png', out='pet_chotacabras.png', zones=[
        zone((180, 74, 53), (168, 150, 124), chroma=0.2),
        zone((103, 62, 63), (96, 80, 64), chroma=0.2),
        zone((32, 43, 89), (74, 64, 54), chroma=0.15),
        zone((54, 74, 138), (110, 98, 82), chroma=0.15),
        zone((96, 114, 168), (148, 134, 112), chroma=0.15),
        zone((19, 18, 38), (40, 34, 28), chroma=0.15),
        zone((236, 216, 197), (176, 160, 136), chroma=0.3),
        zone((200, 157, 136), (136, 118, 96), chroma=0.3),
    ]),
    # Cárabo común, del mochuelo: pardo rojizo y ojos negros (el mochuelo los tiene amarillos).
    'carabo': dict(base='pet_mochuelo.png', out='pet_carabo.png', zones=[
        zone((119, 87, 72), (128, 78, 44)),
        zone((148, 116, 99), (160, 102, 58)),
        zone((175, 146, 129), (192, 138, 88)),
        zone((86, 60, 49), (88, 52, 30)),
        zone((205, 181, 166), (214, 178, 136)),
        zone((234, 221, 214), (236, 216, 188)),
        zone((242, 220, 121), (34, 24, 20), gain=0.4),
        zone((33, 23, 19)),
    ]),
    # --- Agua ---
    # Flamenco, de la paloma: rosa, con el pico oscuro.
    'flamenco': dict(base='pet_white_dove.png', out='pet_flamenco.png', eye_guard=True, zones=[
        zone((242, 244, 247), (246, 182, 190)),
        zone((222, 226, 233), (238, 160, 172)),
        zone((203, 205, 212), (224, 140, 152)),
        zone((179, 174, 181), (200, 116, 128)),
        zone((139, 134, 139), (160, 86, 98)),
        zone((223, 91, 97), (60, 44, 48)),
        zone((118, 58, 58), (30, 22, 24)),
        zone((27, 16, 16)),
    ]),
    # Pato mandarín, del arrendajo: flancos naranjas, pecho morado y cara blanca.
    'mandarin': dict(base='pet_blue_jay.png', out='pet_mandarin.png', zones=[
        zone((185, 136, 124), (222, 136, 54)),
        zone((159, 106, 97), (176, 92, 36)),
        zone((208, 174, 165), (240, 186, 120)),
        zone((104, 76, 77), (96, 50, 110)),
        zone((81, 112, 162), (40, 120, 110)),
        zone((234, 220, 215), (244, 242, 238)),
        zone((50, 47, 62)),
        zone((22, 21, 27)),
    ]),
    # Focha común, del cernícalo: gris pizarra casi negro, con el pico (y las patas) blancos.
    'focha': dict(base='pet_kestrel.png', out='pet_focha.png', highlight=88, zones=[
        zone((210, 157, 120), (58, 58, 64), gain=0.6, chroma=0.1),
        zone((174, 114, 81), (44, 44, 50), gain=0.6, chroma=0.1),
        zone((133, 128, 144), (40, 40, 46), gain=0.6, chroma=0.1),
        zone((165, 164, 181), (62, 62, 68), gain=0.6, chroma=0.1),
        zone((237, 217, 194), (76, 76, 82), gain=0.6, chroma=0.1),
        zone((105, 83, 82), (28, 28, 32), gain=0.6, chroma=0.1),
        zone((237, 168, 32), (242, 240, 234), gain=0.5, chroma=0),
        zone((38, 29, 30)),
    ]),
    # Gaviota reidora, de la lavandera: capucha parda, dorso gris perla y vientre blanco.
    'gaviota': dict(base='pet_lavandera.png', out='pet_gaviota.png', zones=[
        zone((43, 43, 49), (104, 66, 44)),
        zone((19, 19, 23), (66, 40, 26)),
        zone((73, 70, 77), (150, 154, 164)),
        zone((109, 105, 113), (172, 176, 186)),
        zone((140, 136, 143), (194, 198, 206)),
        zone((180, 173, 175), (218, 220, 226)),
        zone((213, 207, 206)),
        zone((241, 240, 238)),
    ]),
}


def _lab(rgb):
    return cv2.cvtColor(np.asarray(rgb, np.float32).reshape(-1, 1, 3) / 255.0,
                        cv2.COLOR_RGB2LAB).reshape(-1, 3)


def recolor(base: Image.Image, zones, eye_guard=False, highlight=78) -> Image.Image:
    im = np.array(base.convert('RGBA'))
    rgb = im[..., :3].astype(np.float32) / 255.0
    lab = cv2.cvtColor(rgb, cv2.COLOR_RGB2LAB)
    src = _lab([z['src'] for z in zones])
    dst = _lab([z['dst'] if z['dst'] is not None else z['src'] for z in zones])
    d2 = ((lab[..., None, :] - src[None, None]) ** 2).sum(-1)
    w = np.exp(-(d2 - d2.min(-1, keepdims=True)) / (2 * SIGMA ** 2))
    w /= w.sum(-1, keepdims=True)
    shift = np.zeros_like(lab)
    for i, z in enumerate(zones):
        if z['dst'] is None:
            continue
        s = np.empty_like(lab)
        s[..., 0] = dst[i, 0] + (lab[..., 0] - src[i, 0]) * z['gain'] - lab[..., 0]
        s[..., 1:] = dst[i, 1:] + (lab[..., 1:] - src[i, 1:]) * z['chroma'] - lab[..., 1:]
        shift += w[..., i:i + 1] * s
    chroma = np.hypot(lab[..., 1], lab[..., 2])
    if eye_guard:
        # Base blanca: el blanco de los ojos se distingue del plumaje porque rodea la pupila
        # (lo único oscuro de la hoja); se protege lo claro y sin color pegado a ella. Sirve si
        # el color nuevo es claro (en uno oscuro se notaría el borde del ojo).
        dark = (lab[..., 0] < 25) & (im[..., 3] > 200)
        near = cv2.dilate(dark.astype(np.uint8), np.ones((9, 9), np.uint8)) > 0
        protect = (near & (lab[..., 0] > 60) & (chroma < 10)).astype(np.float32)
        protect = cv2.GaussianBlur(protect, (5, 5), 0)
    else:
        # El blanco de los ojos y los reflejos (claros y sin color) no se tocan: a partir del
        # brillo `highlight` (súbelo si la base tiene plumas claras sin color que deban cambiar).
        protect = np.clip((lab[..., 0] - highlight) / 6, 0, 1) * np.clip((9 - chroma) / 4, 0, 1)
    shift *= (1 - protect)[..., None]
    out = cv2.cvtColor(lab + shift, cv2.COLOR_LAB2RGB)
    im[..., :3] = np.clip(out * 255 + 0.5, 0, 255).astype(np.uint8)
    return Image.fromarray(im)


def preview(base, sheet, path):
    """Vista previa: perfil, frente, vuelo, espaldas y dormida de la base (arriba) y de la nueva."""
    cells = [(1, 0), (3, 1), (0, 2), (4, 1), (5, 0)]
    canvas = Image.new('RGBA', (len(cells) * CELL, 2 * CELL), (96, 128, 96, 255))
    for j, (r, c) in enumerate(cells):
        box = (c * CELL, r * CELL, (c + 1) * CELL, (r + 1) * CELL)
        canvas.alpha_composite(base.crop(box), (j * CELL, 0))
        canvas.alpha_composite(sheet.crop(box), (j * CELL, CELL))
    canvas.save(path)


def main(names):
    prev = os.environ.get('PREVIEW')
    for name in names or SPECIES:
        spec = SPECIES[name]
        base = Image.open(os.path.join(DRAWABLE, spec['base'])).convert('RGBA')
        sheet = recolor(base, spec['zones'], spec.get('eye_guard', False), spec.get('highlight', 78))
        sheet.save(os.path.join(DRAWABLE, spec['out']), optimize=True)
        if prev:
            preview(base, sheet, os.path.join(prev, f'{name}.png'))
        print(name, '->', spec['out'])


if __name__ == '__main__':
    main(sys.argv[1:])
