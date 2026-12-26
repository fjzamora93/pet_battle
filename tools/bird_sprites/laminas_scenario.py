#!/usr/bin/env python3
"""Repasa las láminas generadas con Scenario (GPT Image 2.5) antes de montarlas y las monta en el juego.

Uso:
    python3 tools/bird_sprites/laminas_scenario.py [especie...]

Cada especie parte de `<especie>/lamina_scenario_<n>.png` (2048x1536, la misma rejilla de poses que el gorrión o el mito) y
nunca de una versión ya retocada. Se arreglan los fallos sueltos del modelo (FIXES), se guarda `<especie>/fuente_scenario.png`
y se monta con species_sheet_black.py con LAMINA.
"""
import os
import sys

import numpy as np
from PIL import Image
from scipy import ndimage

import species_sheet_black as black

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "../../composeApp/src/commonMain/composeResources/drawable")
SOLID = 13  # el halo que deja el modelo alrededor de un pájaro claro llega a 12 o así
BLACK = {"arrendajo", "urraca", "cuervo", "mirlo", "oropendola", "alcaudon"}  # con mucho plumaje casi negro, van con BLACK_SOLID y su propio repaso
BLACK_SOLID = 10
LIGHT_BODY = {"oropendola", "alcaudon"}  # solo las alas y la cola son negras: van con SOLID, que deja fuera las motas del halo
SHEETS = {  # lámina buena de cada especie
    "arrendajo": 1, "urraca": 1, "cuervo": 2, "abejaruco": 1, "ciguena": 1, "flamenco": 1, "garza": 1, "milano": 1,
    "perdiz": 1, "gaviota": 2, "zarapito": 1, "paloma": 1, "oropendola": 1, "mirlo": 1, "alcaudon": 1, "trepador": 2,
}
# Las zancudas van más altas (si no, las patas largas las dejarían pequeñas); a lo ancho de la casilla no caben más.
HEIGHTS = {"ciguena": 150, "flamenco": 150, "garza": 145, "zarapito": 145}


def offset(img, source, target, reach=8):
    """Desplazamiento (dx, dy) que mejor encaja la caja [source] (x0, y0, x1, y1) cerca del punto [target]."""
    x0, y0, x1, y1 = source
    piece = img[y0:y1, x0:x1].astype(np.float32)
    best = None
    for y in range(target[1] - reach, target[1] + reach + 1):
        for x in range(target[0] - reach, target[0] + reach + 1):
            error = np.abs(img[y:y + y1 - y0, x:x + x1 - x0] - piece).mean()
            if best is None or error < best[0]:
                best = (error, x - x0, y - y0)
    return best[1:]


def copy(img, source, dx, dy, feather=0):
    """Copia la caja [source] desplazada, con el borde difuminado [feather] px."""
    x0, y0, x1, y1 = source
    h, w = y1 - y0, x1 - x0
    ramp = lambda n: np.minimum(np.arange(n), np.arange(n)[::-1])
    mask = np.ones((h, w)) if not feather else np.minimum.outer(ramp(h), np.full(w, h + w))
    if feather:
        mask = np.clip((np.minimum(mask, ramp(w)[None, :]) + 1) / feather, 0, 1)
    part = img[y0:y1, x0:x1].copy()
    dest = img[y0 + dy:y1 + dy, x0 + dx:x1 + dx]
    dest[:] = dest * (1 - mask[..., None]) + part * mask[..., None]


def jay(img):
    """El parche azul sale descolorido al andar (frames 2 y 4) y en el vuelo (frame 2)."""
    for body, target, patch in (((20, 245, 195, 345), (210, 245), (80, 308, 146, 346)),
                                ((402, 245, 580, 345), (594, 245), (464, 308, 530, 346))):
        copy(img, patch, *offset(img, body, target), feather=5)
    img[20:200, 205:392] = img[20:200, 975:1162]  # el frame 6 del vuelo es la misma pose


def magpie(img):
    """Restos sueltos: una pluma blanca tras la cabeza (despegue) y una punta de cola a la izquierda (dormir)."""
    nape = img[450:490, 484:499]
    nape[nape.max(axis=-1) > 60] = 0  # solo lo claro: la nuca es casi negra
    img[1112:1135, 400:421] = 0
    img[1112:1135, 1352:1376] = 0


def bee_eater(img):
    """El primer frame del vuelo salió sin el ala de detrás: es la misma pose que el quinto. Y una mota al dormir de espaldas."""
    img[20:190, 8:203] = img[20:190, 778:973]
    img[1105:1135, 1366:1383] = 0


def kite(img):
    """Puntas de cola sueltas a la izquierda, dormido."""
    img[1080:1100, 400:421] = 0
    img[1080:1100, 1336:1368] = 0


def flamingo(img):
    """Una mota del halo entre las patas, en el primer frame de pie."""
    gap = img[335:380, 90:110]
    gap[gap.max(axis=-1) < 40] = 0


def gull(img):
    """En el vuelo, los frames 2 y 4 salieron con el ala plegada: son la misma pose que el 6 y el 8."""
    for source, target in ((976, 209), (1361, 592)):
        img[50:190, target - 2:target + 190] = 0
        img[50:190, target + 5:target + 181] = img[50:190, source:source + 176].copy()


def oriole(img):
    """La lámina 1 frunce los ojos al cerrarlos: la fila de dormir y los parpadeos de frente salen de la 2 (que perdió el aleteo).
    Y la punta del ala de detrás, que asoma sobre la frente al volar."""
    other = np.asarray(Image.open(os.path.join(HERE, "oropendola/lamina_scenario_2.png")).convert("RGB"))
    img[1000:1185] = other[1000:1185]
    for x, y in ((1631, 656), (1248, 656)):  # centro y coronilla de cada cabeza
        source_x = {1631: 1625, 1248: 1242}[x]
        oval(img, other, (source_x - 36, 650, source_x + 36, 712), x - source_x, y - 645)
    forehead = img[55:92, 812:834]
    forehead[(forehead[..., 0].astype(int) - forehead[..., 2]) < 60] = 0  # lo que no es amarillo
    clean_halo(img[:1000])
    clean_halo(img[1000:1185], reach=10, fill=True)  # la cola negra, contra el ala
    clean_halo(img[1185:])


def clean_halo(img, reach=4, fill=False):
    """Borra el halo casi negro de fuera del pájaro: motas sueltas que, junto a un ala negra, pasarían por plumaje.
    [reach]: hasta qué ancho (la mitad) lo negro de entre dos partes claras se da por plumaje. [fill]: lo negro de
    dentro es plumaje y no fondo (los pájaros echados; de pie, es el hueco de entre las patas)."""
    bright = np.pad(img.max(axis=-1) > 16, 12)
    bird = ndimage.binary_fill_holes(ndimage.binary_closing(bright, iterations=reach))
    bird = ndimage.binary_dilation(ndimage.binary_opening(bird, iterations=1), iterations=2)[12:-12, 12:-12]
    img[~bird] = 0
    inner = fill & ndimage.binary_erosion(bird, iterations=4) & (img.max(axis=-1) <= 16)
    img[inner] = 18  # que el recorte no lo tome por fondo


def oval(img, source, box, dx, dy):
    """Copia de [source] el óvalo inscrito en [box], desplazado y con el borde difuminado."""
    x0, y0, x1, y1 = box
    h, w = y1 - y0, x1 - x0
    yy, xx = np.mgrid[0:h, 0:w]
    radius = np.hypot((xx - w / 2 + 0.5) / (w / 2), (yy - h / 2 + 0.5) / (h / 2))
    mask = np.clip((1 - radius) / 0.2, 0, 1)[..., None]
    dest = img[y0 + dy:y1 + dy, x0 + dx:x1 + dx]
    dest[:] = dest * (1 - mask) + source[y0:y1, x0:x1] * mask


def shrike(img):
    """El ala de detrás asoma sobre la cabeza en dos frames del vuelo, y al abrir las alas de frente guiña un ojo."""
    for x0, x1 in ((74, 97), (840, 865)):
        crown = img[34:62, x0:x1]
        crown[(crown[..., 0].astype(int) - crown[..., 2]) < 45] = 0  # lo que no es rojizo
    face = (48, 645, 134, 692)
    oval(img, img.copy(), face, *offset(img, (55, 632, 128, 662), (606, 633)))


def nuthatch(img):
    """El parpadeo de perfil sale de la lámina 1 (que perdió el aleteo), y un resto pegado al ala al dormir de espaldas."""
    other = np.asarray(Image.open(os.path.join(HERE, "trepador/lamina_scenario_1.png")).convert("RGB"))
    oval(img, other, (1198, 470, 1240, 506), -4, 0)
    img[1133:1144, 1098:1110] = 0


FIXES = {"arrendajo": jay, "urraca": magpie, "abejaruco": bee_eater, "milano": kite, "flamenco": flamingo, "gaviota": gull,
         "oropendola": oriole, "alcaudon": shrike, "trepador": nuthatch}

if __name__ == "__main__":
    for name in sys.argv[1:] or SHEETS:
        folder = os.path.join(HERE, name)
        sheet = np.asarray(Image.open(f"{folder}/lamina_scenario_{SHEETS[name]}.png").convert("RGB")).copy()
        FIXES.get(name, lambda _: None)(sheet)
        Image.fromarray(sheet).save(f"{folder}/fuente_scenario.png", optimize=True)
        os.environ["LAMINA"] = "negro" if name in BLACK else "claro"
        black.main(f"{folder}/fuente_scenario.png", os.environ.get("SALIDA", OUT) + f"/pet_{name}.png", BLACK_SOLID if name in BLACK - LIGHT_BODY else SOLID, HEIGHTS.get(name, black.REF_HEIGHT))
