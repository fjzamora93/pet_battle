#!/usr/bin/env python3
"""Da nitidez a una hoja de Meshy pequeña o en JPEG sobre fondo negro, antes de montarla con
species_sheet_black.py.

Uso (desde tools/bird_sprites):
    python3 hoja_nitida.py PESOS.pth ENTRADA.jpeg SALIDA.png

PESOS: RealESRGAN_x4plus.pth (ver upscale.py; el modelo para dibujos alisa demasiado el plumaje).

1. Recorta cada pájaro (lo negro no se procesa: ahorra más de la mitad del tiempo) y lo amplía ×4 con
   Real-ESRGAN, que reconstruye los contornos y quita los cuadros del JPEG.
2. Lo mezcla con el original sin ruido (SOFT), para que las plumas jaspeadas no queden duras.
3. Guarda la hoja a ×SCALE: los pájaros quedan algo mayores que en la hoja del juego, que se saca reduciendo.
"""
import sys

import cv2
import numpy as np
import torch
from PIL import Image
from scipy import ndimage

import upscale

SCALE = 2  # tamaño de la salida respecto a la entrada
SOFT = 0.25  # cuánto queda del original sin ruido
THRESHOLD = 16  # brillo a partir del cual hay dibujo
PAD = 10  # px de negro alrededor de cada recorte


def main(weights, src, dst):
    img = Image.open(src).convert("RGB")
    a = np.asarray(img)
    clean = cv2.fastNlMeansDenoisingColored(a[..., ::-1].copy(), None, 4, 6, 5, 15)[..., ::-1]
    size = (img.width * SCALE, img.height * SCALE)
    soft = np.asarray(Image.fromarray(clean).resize(size, Image.LANCZOS), dtype=np.float32)
    out = np.zeros_like(soft)
    net = upscale.load(weights)
    # Cada grupo de píxeles con dibujo (un pájaro, o varios si se tocan), con su margen.
    blobs, _ = ndimage.label(ndimage.binary_dilation(a.max(axis=-1) > THRESHOLD, iterations=3))
    for ys, xs in ndimage.find_objects(blobs):
        if (ys.stop - ys.start) * (xs.stop - xs.start) < 200:
            continue
        y0, y1 = max(0, ys.start - PAD), min(img.height, ys.stop + PAD)
        x0, x1 = max(0, xs.start - PAD), min(img.width, xs.stop + PAD)
        big = upscale.upscale(net, img.crop((x0, y0, x1, y1)))
        sharp = np.asarray(big.resize(((x1 - x0) * SCALE, (y1 - y0) * SCALE), Image.LANCZOS), dtype=np.float32)
        box = np.s_[y0 * SCALE:y1 * SCALE, x0 * SCALE:x1 * SCALE]
        mixed = sharp * (1 - SOFT) + soft[box] * SOFT
        out[box] = np.maximum(out[box], mixed)
    Image.fromarray(out.clip(0, 255).round().astype(np.uint8)).save(dst, optimize=True)


if __name__ == "__main__":
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    torch.set_num_threads(max(1, torch.get_num_threads()))
    main(*sys.argv[1:])
