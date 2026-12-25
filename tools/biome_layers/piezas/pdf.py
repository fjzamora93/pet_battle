# El PDF de la simulación: capas por separado, montaje paso a paso y todas las combinaciones.
import io
import os
from PIL import Image, ImageDraw
from reportlab.lib.colors import HexColor
from reportlab.lib.utils import ImageReader
from reportlab.pdfgen import canvas
from montar import BIOMES, DRAWABLE, FORAGES, GROVES, HERE, WATERS, compose
from prompts import B, BACKGROUNDS, BG, P, PIECE, SIZE, STYLE

PAGE = (1190, 842)  # A3 apaisado reducido: caben cuatro montajes grandes
INK, SOFT, LINE = HexColor("#1f2a1c"), HexColor("#5b6757"), HexColor("#cfd8c8")
# CU gastados por tandas (una sola generación por pieza, sin repeticiones).
COST = {"Primera tanda: terreno, pradera, arboledas, estanque y forrajes": 95, "Cielo nuevo": 14, "Riachuelo": 13, "Los otros ocho fondos": 112}
BUDGET = 500


def checker(layer):
    """La capa sobre un tablero gris, para que se vea lo transparente."""
    board = Image.new("RGB", layer.size, (236, 236, 236))
    draw = ImageDraw.Draw(board)
    for y in range(0, layer.height, 32):
        for x in range((y // 32 % 2) * 32, layer.width, 64):
            draw.rectangle([x, y, x + 31, y + 31], fill=(212, 212, 212))
    board.paste(layer, (0, 0), layer)
    return board


class Book:
    def __init__(self, path):
        self.c = canvas.Canvas(path, pagesize=PAGE)
        self.c.setTitle("Biomas por piezas: simulación")
        self.n = 0

    def page(self, title, note=""):
        if self.n:
            self.c.showPage()
        self.n += 1
        self.text(40, 46, title, 24, bold=True)
        if note:
            self.text(40, 68, note, 12, SOFT)
        self.text(PAGE[0] - 60, 826, str(self.n), 10, SOFT)

    def text(self, x, y, s, size=12, color=INK, bold=False):
        self.c.setFillColor(color)
        self.c.setFont("Helvetica-Bold" if bold else "Helvetica", size)
        self.c.drawString(x, PAGE[1] - y, s)

    def image(self, img, x, y, w, label=None):
        h = w * img.height / img.width
        small = img.convert("RGB").resize((round(w * 1.7), round(h * 1.7)), Image.LANCZOS) if img.width > w * 1.7 else img.convert("RGB")
        data = io.BytesIO()
        small.save(data, "JPEG", quality=90)
        self.c.drawImage(ImageReader(data), x, PAGE[1] - y - h, w, h)
        self.c.setStrokeColor(LINE)
        self.c.rect(x, PAGE[1] - y - h, w, h)
        if label:
            self.text(x, y + h + 15, label, 12, bold=True)
        return h

    def paragraph(self, x, y, s, width, size=10.5, color=INK, leading=14):
        line = ""
        for word in s.split():
            if self.c.stringWidth(line + " " + word, "Helvetica", size) > width:
                self.text(x, y, line, size, color)
                y, line = y + leading, word
            else:
                line = (line + " " + word).strip()
        self.text(x, y, line, size, color)
        return y + leading


def bird(name, water=False):
    """Un pájaro del juego de perfil; en el agua, sin las patas."""
    s = Image.open(os.path.join(DRAWABLE, f"pet_{name}.png")).convert("RGBA").crop((0, 176, 176, 352))
    s = s.crop(s.getbbox())
    return s.crop((0, 0, s.width, int(s.height * .84))) if water else s


def with_birds(layers, biome, trees, food):
    img = compose(layers, biome, trees, food, "estanque").convert("RGBA")
    for name, x, y, height, water in (("mirlo", 250, 680, 120, False), ("gorrion", 800, 735, 112, True), ("petirrojo", 440, 775, 135, False)):
        s = bird(name, water)
        s = s.resize((round(s.width * height / s.height), height), Image.LANCZOS)
        d = ImageDraw.Draw(img, "RGBA")
        if water:
            d.ellipse([x - 62, y - 9, x + 62, y + 9], fill=(225, 245, 250, 110))
        img.alpha_composite(s, (x - s.width // 2, y - height))
    return img.convert("RGB")


def write(layers, path):
    b = Book(path)
    spent = sum(COST.values())
    b.page("Biomas por piezas intercambiables", f"Los diez biomas del juego. Gastado en Scenario: {spent} CU de {BUDGET}.")
    b.image(compose(layers, "highlands", "pinar", "trebol", "riachuelo"), 40, 90, 700)
    b.text(770, 110, "Cómo se monta, de atrás a delante", 15, bold=True)
    y = 138
    for s in ("1. Cielo: el mismo en todos los biomas.", "2. Fondo: lo único propio de cada bioma.", "3. Terreno: el mismo en todos los biomas.",
              "4. Arboleda: pinar o bosque atlántico.", "5. Agua: estanque o riachuelo.", "6. Forraje: gramíneas o trébol y alfalfa."):
        b.text(770, y, s, 13)
        y += 22
    y = b.paragraph(770, y + 14, "La arboleda, el agua y el forraje se pueden también quitar: 27 combinaciones en cada bioma, 270 en total.", 370, 13, leading=18)
    b.text(770, y + 16, "Gasto en Scenario", 15, bold=True)
    y += 42
    for k, v in COST.items():
        end = b.paragraph(770, y, k, 290, 12, leading=15)
        b.text(1090, y, f"{v} CU", 12)
        y = end + 5
    b.text(770, y + 8, "Total", 13, bold=True)
    b.text(1090, y + 8, f"{spent} CU", 13, bold=True)

    b.page("1. Capas comunes", "Iguales en todos los biomas.")
    b.image(layers["cielo"], 40, 90, 540, "Cielo nuevo")
    b.image(checker(layers["terreno"]), 610, 90, 540, "Terreno: plano, neutro y sin flores")

    names = list(BIOMES.items())
    b.page("2. Los diez fondos", "Lo único que cambia de un bioma a otro. Transparentes por encima del horizonte.")
    for i, (k, name) in enumerate(names):
        b.image(checker(layers["fondo"][k]), 40 + 282 * (i % 4), 85 + 235 * (i // 4), 268, name)
    b.page("3. Los diez biomas, sin elementos", "Cielo, fondo y terreno.")
    for i, (k, name) in enumerate(names):
        b.image(compose(layers, k), 40 + 282 * (i % 4), 85 + 235 * (i // 4), 268, name)

    labels = {"pinar": "Pinar", "atlantico": "Bosque atlántico", **WATERS, "gramineas": "Gramíneas", "trebol": "Trébol y alfalfa"}
    b.page("4. Piezas, como salen de Scenario", "Sueltas y con fondo transparente: cada árbol y cada mata se coloca por separado.")
    for i, k in enumerate(labels):
        w, h = SIZE[k]
        b.image(checker(Image.open(os.path.join(HERE, k + ".png")).convert("RGBA").resize((1284, round(1284 * h / w)))), 40 + 375 * (i % 3), 90 + 290 * (i // 3), 360, labels[k])

    b.page("5. Montaje paso a paso", "La misma escena, añadiendo un elemento cada vez.")
    steps = [("Base", {}), ("+ arboleda", dict(trees="pinar")), ("+ riachuelo", dict(trees="pinar", stream="riachuelo")), ("+ forraje", dict(trees="pinar", stream="riachuelo", food="gramineas"))]
    for i, (label, kw) in enumerate(steps):
        b.image(compose(layers, "grassland", **kw), 40 + 565 * (i % 2), 90 + 365 * (i // 2), 525, label)

    mixes = [("pinar", "estanque", "gramineas"), ("atlantico", "riachuelo", "trebol"), ("pinar", "riachuelo", "trebol"), ("atlantico", "estanque", "gramineas")]
    for n, (k, name) in enumerate(names):
        b.page(f"{6 + n}. {name}")
        for i, (g, w, f) in enumerate(mixes):
            b.image(compose(layers, k, g, f, w), 40 + 565 * (i % 2), 70 + 375 * (i // 2), 535, f"{GROVES[g]} + {WATERS[w].lower()} + {FORAGES[f].lower()}")

    b.page("16. Con pájaros", "Prueba de escala con sprites del juego: el gorrión está en el agua.")
    b.image(with_birds(layers, "wetland", "atlantico", "gramineas"), 130, 90, 930)

    note = "Scenario, modelo gpt-image-2-5, calidad high, fondo transparent (el cielo, opaque)."
    b.page("17. Prompts", note)
    y = 96
    own = {"Bloque común, al principio de todos menos el cielo": STYLE, "Bloque de pieza suelta, detrás del común": PIECE, "Bloque de fondo, detrás del común (todos menos la pradera)": BG,
           **{f"Pieza: {k}": v.replace(STYLE, "").replace(PIECE, "") for k, v in P.items()},
           "Fondo: pradera": BACKGROUNDS["pradera"].replace(STYLE, ""), **{f"Fondo: {k}": v for k, v in B.items()}}
    for title, text in own.items():
        if y > 745:
            b.page("17. Prompts (sigue)", note)
            y = 96
        b.text(40, y, title, 11, bold=True)
        y = b.paragraph(40, y + 14, text, 1110, 9, leading=11.5) + 9
    b.c.save()
