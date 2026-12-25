# Montaje de los biomas por piezas, para revisarlos en un PDF. Las imágenes del juego las saca exportar.py, y
# el juego coloca las piezas según la pantalla (BiomeDecorLayer.kt); aquí van en la escena de 1284 x 832.
#
#   cielo (común) + fondo (de cada bioma) + arboleda (a elegir) + terreno (común)
#   + agua (a elegir) + forraje (a elegir)
#
# Recorta las piezas de las láminas de Scenario, las coloca por profundidad (más al fondo, más
# pequeñas), les pone una sombra de contacto y escribe los montajes y un PDF con las capas por
# separado y combinadas. No gasta CU: todo sale de los PNG de esta carpeta (prompts en prompts.py).
#
# Uso (con un Python que tenga Pillow, numpy, scipy y reportlab):
#   python montar.py <carpeta de salida> <PDF>
import os
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", "..", ".."))
DRAWABLE = os.path.join(ROOT, "composeApp/src/commonMain/composeResources/drawable")
W, H = 1284, 832
GROUND = int(0.70 * H)  # borde del suelo, el mismo que en biome_layers.py

BIOMES = {"grassland": "Pradera", "woodland": "Bosque atlántico", "mediterranean_forest": "Bosque mediterráneo", "dehesa": "Dehesa", "steppe": "Estepa",
          "riverside": "Ribera", "wetland": "Humedal", "coast": "Costa", "highlands": "Alta montaña", "urban": "Urbano"}
WATERS = {"estanque": "Estanque", "riachuelo": "Riachuelo"}
GROVES = {"pinar": "Pinar", "atlantico": "Bosque atlántico"}
FORAGES = {"gramineas": "Gramíneas", "trebol": "Trébol y alfalfa"}

# Arboleda: (árbol de la lámina, x del tronco, y de la base, altura en px, claridad), de atrás a delante.
# Los de atrás van algo más oscuros, para dar profundidad.
GROVE_LAYOUT = {
    "pinar": [(2, 40, 590, 400, .62), (1, 190, 588, 330, .66), (2, 330, 588, 350, .68), (4, 455, 590, 370, .72),
              (3, 262, 596, 170, .85), (0, 105, 600, 510, 1), (4, 300, 602, 455, 1), (1, 505, 600, 270, 1), (3, 415, 606, 165, 1), (3, 15, 606, 190, 1)],
    # Sin el quinto árbol de la lámina (salió un castaño de Indias, que es de jardín).
    "atlantico": [(2, 60, 588, 400, .62), (1, 205, 588, 350, .7), (2, 330, 588, 370, .66), (3, 270, 596, 170, .8), (3, 470, 592, 190, .75),
                  (2, 45, 600, 500, 1), (0, 235, 604, 400, 1), (1, 415, 600, 390, 1), (3, 530, 604, 170, 1), (3, 95, 608, 160, 1)],
}
# Forraje: (mata, x, y de la base, altura respecto a la lámina). Los mismos sitios para los dos,
# para que se puedan cambiar; el centro del suelo queda libre para las mascotas.
FORAGE_LAYOUT = [(1, 610, 606, .16), (4, 690, 600, .16), (2, 1010, 602, .17), (5, 1090, 608, .17), (0, 1180, 604, .17), (3, 1245, 612, .19),
                 (1, 590, 640, .2), (5, 1225, 668, .22), (4, 40, 668, .24), (2, 130, 700, .24),
                 (1, 60, 770, .32), (5, 1235, 775, .32), (3, 25, 845, .4), (4, 175, 838, .38), (1, 1130, 846, .38), (3, 1262, 850, .42)]
# Agua: borde derecho, base y ancho. El riachuelo entra y sale por el borde de la pantalla.
WATER_LAYOUT = {"estanque": (1130, 770, 560), "riachuelo": (W, 800, 640)}


def load(name):
    """Lámina a resolución completa, sin el velo casi transparente que deja el modelo."""
    img = np.array(Image.open(os.path.join(HERE, name + ".png")).convert("RGBA")).astype(float)
    img[..., 3] = np.clip((img[..., 3] - 24) / (240 - 24), 0, 1) * 255
    return Image.fromarray(img.round().astype(np.uint8))


def pieces(name):
    """Las piezas sueltas de una lámina, recortadas, de izquierda a derecha."""
    img = load(name)
    alpha = np.array(img)[..., 3]
    labels, count = ndimage.label(alpha > 60)
    sizes = ndimage.sum(alpha > 60, labels, range(1, count + 1))
    boxes = ndimage.find_objects(labels)
    found = []
    for i in range(count):
        if sizes[i] < 3000:
            continue
        rows, cols = boxes[i]
        crop = np.array(img)[rows, cols].copy()
        # Solo esta pieza (y sus bordes suaves), no los trozos de la vecina que entren en el recorte.
        own = ndimage.binary_dilation(labels[rows, cols] == i + 1, iterations=3)
        crop[..., 3] = crop[..., 3] * own
        found.append((cols.start, Image.fromarray(crop)))
    return [p for _, p in sorted(found, key=lambda f: f[0])]


def blank():
    return Image.new("RGBA", (W, H))


def place(layer, piece, x, y, height, light=1.0, shadow=0.35, base=0.4):
    """Pega [piece] con el centro de su base en ([x], [y]) y la altura dada, con su sombra de contacto."""
    size = (max(1, round(piece.width * height / piece.height)), round(height))
    piece = piece.resize(size, Image.LANCZOS)
    a = np.array(piece).astype(float)
    if light != 1:
        a[..., :3] *= light
    # Centro del tronco: donde pesa la franja de abajo, no el centro de la copa.
    foot = a[int(size[1] * .93):, :, 3].sum(axis=0)
    cx = int((foot * np.arange(size[0])).sum() / max(1, foot.sum()))
    if shadow:
        half = max(6, size[0] * base / 2)
        mark = blank()
        ImageDraw.Draw(mark).ellipse([x - half, y - half * .16 - 2, x + half, y + half * .1 + 3], fill=(18, 34, 10, int(255 * shadow)))
        layer.alpha_composite(mark.filter(ImageFilter.GaussianBlur(4)))
    tile = Image.fromarray(a.round().astype(np.uint8))
    canvas = blank()
    canvas.paste(tile, (int(x - cx), int(y - size[1])))
    layer.alpha_composite(canvas)


def grove(name):
    trees, layer = pieces(name), blank()
    for i, x, y, height, light in GROVE_LAYOUT[name]:
        place(layer, trees[i], x, y, height, light, base=.45)
    return layer


def forage(name):
    clumps, layer = pieces(name), blank()
    for i, x, y, scale in sorted(FORAGE_LAYOUT, key=lambda f: f[2]):
        place(layer, clumps[i], x, y, clumps[i].height * scale, base=.7, shadow=.3)
    return layer


def water(name):
    piece, layer = load(name), blank()
    piece = piece.crop(piece.getchannel("A").point(lambda v: 255 * (v > 60)).getbbox())
    right, bottom, width = WATER_LAYOUT[name]
    tile = piece.resize((width, round(width * piece.height / piece.width)), Image.LANCZOS)
    layer.paste(tile, (right - width, bottom - tile.height))
    return layer


def drawable(name):
    return Image.open(os.path.join(DRAWABLE, name + ".png")).convert("RGBA")


def terrain():
    """El terreno común, con el borde a la altura de siempre."""
    img = load("terreno").resize((W, H), Image.LANCZOS)
    top = int(np.median(np.argmax(np.array(img)[..., 3] > 200, axis=0)))
    # La lámina lo trae unas filas más arriba: se baja y se estira lo que falta por abajo.
    strip = img.crop((0, top - 20, W, H)).resize((W, H - GROUND + 20), Image.LANCZOS)
    layer = blank()
    layer.paste(strip, (0, GROUND - 20))
    return layer


def build():
    return {
        "cielo": load("cielo").resize((W, H), Image.LANCZOS), "terreno": terrain(), "agua": {w: water(w) for w in WATERS},
        "fondo": {b: load("fondos/" + b).resize((W, H), Image.LANCZOS) for b in BIOMES},
        "arboleda": {g: grove(g) for g in GROVES}, "forraje": {f: forage(f) for f in FORAGES},
    }


def compose(layers, biome, trees=None, food=None, stream=None, pets=()):
    """Monta la escena de atrás a delante. [pets]: (sprite, x, y de las patas, lado, ¿en el agua?)."""
    img = layers["cielo"].copy()
    for layer in (layers["fondo"][biome], layers["terreno"], layers["arboleda"].get(trees), layers["agua"].get(stream)):
        if layer:
            img.alpha_composite(layer)
    if food:
        img.alpha_composite(layers["forraje"][food])
    for sprite, x, y, side in pets:
        canvas = blank()
        canvas.paste(sprite.resize((side, side), Image.LANCZOS), (x - side // 2, y - side))
        img.alpha_composite(canvas)
    return img.convert("RGB")


def main(out, pdf):
    os.makedirs(out, exist_ok=True)
    layers = build()
    for b in BIOMES:
        for g in GROVES:
            for w in WATERS:
                for f in FORAGES:
                    compose(layers, b, g, f, w).save(f"{out}/{b}-{g}-{w}-{f}.jpg", quality=88)
    from pdf import write
    write(layers, pdf)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
