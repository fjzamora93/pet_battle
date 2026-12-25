# Saca las imágenes del juego a partir de las láminas de Scenario de esta carpeta (no gasta CU):
#
#   biome_sky.png                     cielo común                                  <- cielo.png
#   biome_terrain.png                 terreno común, desde la línea del suelo       <- terreno.png
#   biome_<bioma>_background.png      fondo de cada bioma                           <- fondos/<bioma>.png
#   biome_<bioma>_background_wind.png qué se mueve del fondo (solo si se mueve algo) <- se calcula
#   biome_<bioma>.png                 cielo + fondo + terreno (miniatura y fondo de los combates)
#   decor_grove_<x>.png, decor_forage_<x>.png  tiras de celdas iguales, una pieza por celda, con el
#                                     centro del tronco en el centro de la celda y la base abajo
#   decor_water_<x>.png y _map.png    el agua, recortada, y su mapa (azul = agua: se riza y se puede bañar uno)
#
# Uso (con un Python que tenga Pillow, numpy y scipy): python exportar.py [carpeta drawable]
import os
import sys
import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage
from montar import DRAWABLE, GROUND, H, HERE, W, blank, load, pieces, terrain

# Lo que se mueve de cada fondo: agua (se busca por su color entre dos alturas, en fracción de la
# imagen) y juncos (toda la franja que no es agua).
WATER = {"grassland": (.49, .60), "wetland": (.40, .66), "riverside": (.50, .66), "coast": (.38, .66)}
REEDS = {"wetland": (.46, .60), "riverside": (.575, .61)}
CELL = {"grove": 640, "forage": 260}  # alto de la celda (px)
WATER_WIDTH = 1100


def strip(name, height):
    """Las piezas de una lámina en celdas iguales, todas a la misma escala."""
    items = pieces(name)
    scale = height / max(p.height for p in items)
    placed = []
    for p in items:
        p = p.resize((max(1, round(p.width * scale)), max(1, round(p.height * scale))), Image.LANCZOS)
        a = np.array(p)[..., 3].astype(float)
        foot = a[int(p.height * .93):].sum(axis=0)
        placed.append((p, int((foot * np.arange(p.width)).sum() / foot.sum())))
    half = max(max(cx, p.width - cx) for p, cx in placed) + 2
    out = Image.new("RGBA", (half * 2 * len(placed), height))
    for i, (p, cx) in enumerate(placed):
        out.paste(p, (half * (2 * i + 1) - cx, height - p.height))
    print(name, out.size, "alturas", [round(p.height / height, 3) for p, _ in placed])
    return out


def blueness(img):
    """Cuánto tira a azul cada píxel (0 a 1), para encontrar el agua."""
    a = np.array(img).astype(float)
    r, g, b = a[..., 0], a[..., 1], a[..., 2]
    return np.clip((b - np.maximum(r, g * .93)) / 40, 0, 1) * (a[..., 3] > 200)


def smooth_mask(mask, only_biggest):
    """Máscara sin motas ni agujeros pequeños; con [only_biggest], solo la mancha mayor (que no cuenten los montes azulados)."""
    m = ndimage.binary_closing(ndimage.binary_opening(mask, iterations=1), iterations=5)
    labels, n = ndimage.label(m)
    sizes = ndimage.sum(m, labels, range(1, n + 1))
    if only_biggest:
        return labels == 1 + int(np.argmax(sizes))
    return np.isin(labels, [i + 1 for i in range(n) if sizes[i] > 500])


def quarter(rgb, blur=1.2):
    img = Image.fromarray((np.clip(rgb, 0, 1) * 255).round().astype(np.uint8))
    return img.resize((img.width // 4, img.height // 4), Image.BOX).filter(ImageFilter.GaussianBlur(blur))


def background_wind(name, img):
    """Mapa del fondo: azul = agua, verde = juncos. None si no se mueve nada."""
    if name not in WATER and name not in REEDS:
        return None
    wind = np.zeros((H, W, 3))
    rows = np.arange(H)[:, None] / H
    if name in WATER:
        top, bottom = WATER[name]
        wind[..., 2] = smooth_mask((blueness(img) > .3) & (rows > top) & (rows < bottom), only_biggest=name != "wetland")
    if name in REEDS:
        top, bottom = REEDS[name]
        # Se apagan en los bordes de la franja, para que no haya corte.
        fade = np.clip(np.minimum(rows - top, bottom - rows) / .02, 0, 1)
        wind[..., 1] = .5 * fade * (wind[..., 2] < .5)
    return quarter(wind)


def water(name):
    img = load(name)
    img = img.crop(img.getchannel("A").point(lambda v: 255 * (v > 60)).getbbox())
    img = img.resize((WATER_WIDTH, round(WATER_WIDTH * img.height / img.width)), Image.LANCZOS)
    a = np.array(img).astype(float)
    # El agua es lo que no es hierba (verde) ni piedra (gris): donde el azul supera al rojo.
    mask = ndimage.binary_closing((a[..., 2] > a[..., 0] + 18) & (a[..., 2] > a[..., 1] * .8) & (a[..., 3] > 200), iterations=6, border_value=0)
    labels, n = ndimage.label(mask)
    biggest = 1 + int(np.argmax(ndimage.sum(mask, labels, range(1, n + 1))))
    wind = np.zeros(mask.shape + (3,))
    wind[..., 2] = ndimage.binary_erosion(ndimage.binary_fill_holes(labels == biggest), iterations=2, border_value=1)
    return img, quarter(wind)


def main(out):
    sky = load("cielo").resize((W, H), Image.LANCZOS).convert("RGB")
    ground = terrain()
    sky.save(f"{out}/biome_sky.png", optimize=True)
    ground.save(f"{out}/biome_terrain.png", optimize=True)
    folder = os.path.join(HERE, "fondos")
    for file in sorted(os.listdir(folder)):
        name = file[:-4]
        back = load(f"fondos/{name}").resize((W, H), Image.LANCZOS)
        # Entero por debajo de la línea del suelo: lo tapa el terreno, pero sin huecos en el borde.
        a = np.array(back)
        a[int(H * .6):, :, 3] = 255
        back = Image.fromarray(a)
        back.save(f"{out}/biome_{name}_background.png", optimize=True)
        wind = background_wind(name, back)
        path = f"{out}/biome_{name}_background_wind.png"
        if wind:
            wind.save(path, optimize=True)
        full = sky.convert("RGBA")
        full.alpha_composite(back)
        full.alpha_composite(ground)
        full.convert("RGB").save(f"{out}/biome_{name}.png", optimize=True)
        print(name, "con viento" if wind else "quieto")
    for name, source in (("pine", "pinar"), ("atlantic", "atlantico")):
        strip(source, CELL["grove"]).save(f"{out}/decor_grove_{name}.png", optimize=True)
    for name, source in (("grasses", "gramineas"), ("clover", "trebol")):
        strip(source, CELL["forage"]).save(f"{out}/decor_forage_{name}.png", optimize=True)
    for name, source in (("pond", "estanque"), ("stream", "riachuelo")):
        img, wind = water(source)
        img.save(f"{out}/decor_water_{name}.png", optimize=True)
        wind.save(f"{out}/decor_water_{name}_map.png", optimize=True)
        print(name, img.size, wind.size)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else DRAWABLE)
