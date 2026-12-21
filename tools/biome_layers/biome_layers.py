# Capas de los biomas ilustrados (el estilo de la pradera). Cada bioma tiene solo dos capas
# propias; el cielo y el viento son comunes a todos:
#
#   biome_sky.png                cielo común (se desplaza sin parar).            <- cielo.png
#   biome_wind.png               mapa de viento común (ver abajo).               <- se calcula
#   biome_<bioma>_background.png el fondo: todo lo que no se pisa (cuestas,
#                                árboles, agua...). Opaco por abajo.             <- fondo + primer plano
#   biome_<bioma>_terrain.png    el suelo donde se posan: PLANO, siempre en la
#                                misma franja (de GROUND_TOP hacia abajo).       <- primer plano, recortado
#   biome_<bioma>_background_wind.png  (opcional) qué se mueve del fondo (ver abajo).  <- viento_fondo.png
#   biome_<bioma>.png            todo junto (miniatura del selector de biomas).
#
# Fuentes de cada bioma, en <bioma>/ (todas de WIDTH x HEIGHT):
#   fondo.png        lo más lejano (montañas, mar...), con el cielo transparente.
#   primer_plano.png (opcional) lo de delante (prado, árboles, rocas...), transparente donde se ve
#                    el fondo. Sin él, el terreno sale del propio fondo (biomas de una sola pintura).
#                    Lo que queda por debajo de GROUND_TOP tiene que ser suelo continuo y plano:
#                    es donde se posan las mascotas.
#   viento_fondo.png (opcional) máscara de lo que se mueve en el fondo: rojo = árboles (con el
#                    cielo transparente de su alrededor, para que la silueta se mueva), verde =
#                    juncos y hierba alta (0 a 1), azul = agua.
#                    Puede pintarse a mano o sacarse con un script del bioma (ver grassland/).
#
# El terreno es el primer plano por debajo de GROUND_TOP, con el borde de arriba en briznas (no
# un corte recto). Lo de encima (también lo del primer plano) va al fondo; como el fondo está
# entero debajo del terreno y ninguno de los dos se desplaza, el corte no se ve.
#
# Mapa de viento (común, a 1/4 de resolución; el juego lo muestrea suavizado). Solo sopla sobre
# el terreno: verde = cuánto ondea la hierba (0 en el borde, 1 abajo del todo), azul = cuánto
# sobresale (para tapar a los pájaros que tiene detrás; ver core/ui/WindShader.kt). Rojo (los
# árboles) a 0: los árboles van en el fondo, que lleva su propio mapa.
#
# Viento del fondo (por bioma, también a 1/4): rojo = cuánto se mece (0 en la base de cada árbol,
# 1 a TREE_SWAY_HEIGHT px por encima, así se doblan desde el tronco), verde = juncos y hierba alta
# (ondean como la hierba del suelo, a REED_SWAY), azul = agua (en el juego, oleaje y destellos).
# Sale de viento_fondo.png, suavizado.
#
# Uso (con un Python que tenga Pillow y numpy):
#   python3 biome_layers.py <carpeta drawable> comun          # cielo y viento comunes
#   python3 biome_layers.py <carpeta drawable> <bioma>        # capas de un bioma (p. ej. grassland)
import os
import sys
import numpy as np
from PIL import Image, ImageFilter

WIDTH, HEIGHT = 1284, 832

# Altura (fracción de la imagen) del borde del suelo plano: la misma en todos los biomas. Si se
# cambia, hay que volver a sacar el viento y las capas de todos los biomas.
GROUND_TOP = 0.70

# Briznas del borde del terreno: alto máximo y separación (px de imagen).
TUFT_MAX = 14.0
TUFT_SPACING = (3, 7)

# Lo que sobresale la hierba en el borde de abajo (px de imagen), en el canal azul dividido entre
# GRASS_HEIGHT_MAX (el mismo valor que usa el shader).
GRASS_HEIGHT_FRONT = 40.0
GRASS_HEIGHT_MAX = 64.0

# Altura (px de imagen) a la que un árbol ya se mece del todo, desde su base.
TREE_SWAY_HEIGHT = 420.0
# Cuánto ondean los juncos y la hierba alta del fondo (canal verde) respecto a la hierba del suelo.
REED_SWAY = 0.5

here = os.path.dirname(os.path.abspath(__file__))


def load(path):
    img = Image.open(path).convert("RGBA")
    if img.size != (WIDTH, HEIGHT):
        sys.exit(f"{path}: mide {img.size[0]}x{img.size[1]}, tiene que medir {WIDTH}x{HEIGHT}")
    return img


def ground_top_y():
    return GROUND_TOP * HEIGHT


def common(out_dir):
    sky = load(os.path.join(here, "cielo.png")).convert("RGB")
    sky.save(os.path.join(out_dir, "biome_sky.png"), optimize=True)

    top = ground_top_y()
    y = np.arange(HEIGHT, dtype=float)[:, None]
    depth = np.clip((y - top) / (HEIGHT - top), 0, 1)  # 0 = borde del suelo, 1 = abajo
    wind = np.zeros((HEIGHT, WIDTH, 3))
    wind[..., 1] = depth ** 0.8
    wind[..., 2] = GRASS_HEIGHT_FRONT * depth / GRASS_HEIGHT_MAX
    small = (WIDTH // 4, HEIGHT // 4)
    img = Image.fromarray((wind * 255).round().astype(np.uint8)).resize(small, Image.BILINEAR)
    img.save(os.path.join(out_dir, "biome_wind.png"), optimize=True)
    print(f"cielo {WIDTH}x{HEIGHT}, viento {small[0]}x{small[1]}")


def tuft_edge(seed):
    """Altura (fila) del borde del terreno en cada columna: la línea plana con briznas encima."""
    rng = np.random.default_rng(seed)
    heights = np.zeros(WIDTH)
    x = 0
    while x < WIDTH:
        h = rng.uniform(0.25, 1.0) * TUFT_MAX
        half = rng.uniform(1.5, 3.5)
        xs = np.arange(max(0, int(x - half * 2)), min(WIDTH, int(x + half * 2) + 1))
        # Cada brizna, un pico estrecho (triangular).
        heights[xs] = np.maximum(heights[xs], h * np.clip(1 - np.abs(xs - x) / half / 2, 0, 1))
        x += rng.integers(*TUFT_SPACING)
    return ground_top_y() - heights


def biome(out_dir, name):
    src = os.path.join(here, name)
    back = load(os.path.join(src, "fondo.png"))
    # Sin primer plano (biomas de una sola pintura), el terreno sale del propio fondo.
    front_path = os.path.join(src, "primer_plano.png")
    front = load(front_path) if os.path.exists(front_path) else back.copy()

    # Fondo: todo junto (lo de delante también), opaco por abajo para que no haya huecos.
    background = back.copy()
    background.alpha_composite(front)
    bg = np.array(background)
    if (bg[int(ground_top_y()):, :, 3] < 250).any():
        sys.exit(f"{name}: el fondo tiene huecos por debajo de GROUND_TOP")

    # Terreno: el primer plano por debajo del borde con briznas (borde suavizado medio píxel).
    edge = tuft_edge(seed=sum(map(ord, name)))
    y = np.arange(HEIGHT, dtype=float)[:, None] + 0.5
    cut = np.clip(y - edge[None, :] + 0.5, 0, 1)
    terrain = np.array(front).astype(float)
    terrain[..., 3] *= cut
    if (terrain[int(ground_top_y()) + 1:, :, 3] < 250).any():
        sys.exit(f"{name}: el primer plano tiene huecos por debajo de GROUND_TOP (tiene que ser suelo continuo)")
    terrain_img = Image.fromarray(terrain.round().astype(np.uint8))

    background.save(os.path.join(out_dir, f"biome_{name}_background.png"), optimize=True)
    terrain_img.save(os.path.join(out_dir, f"biome_{name}_terrain.png"), optimize=True)
    mask_path = os.path.join(src, "viento_fondo.png")
    if os.path.exists(mask_path):
        background_wind(load(mask_path)).save(os.path.join(out_dir, f"biome_{name}_background_wind.png"), optimize=True)
    full = load(os.path.join(here, "cielo.png"))
    full.alpha_composite(background)
    full.alpha_composite(terrain_img)
    full.convert("RGB").save(os.path.join(out_dir, f"biome_{name}.png"), optimize=True)
    print(f"{name}: capas {WIDTH}x{HEIGHT}, suelo desde la fila {ground_top_y():.0f}")


def background_wind(mask):
    """Mapa de viento del fondo a partir de la máscara (rojo = árboles, azul = agua)."""
    m = np.array(mask).astype(float) / 255
    trees = m[..., 0] > 0.5
    y = np.arange(HEIGHT, dtype=float)[:, None]
    # Base de cada columna: la fila más baja con árbol (las columnas sin árboles no importan).
    rows = np.where(trees, y, -1)
    base = rows.max(axis=0)[None, :] + 1
    wind = np.zeros((HEIGHT, WIDTH, 3))
    wind[..., 0] = trees * np.clip((base - y) / TREE_SWAY_HEIGHT, 0, 1)
    wind[..., 1] = m[..., 1] * REED_SWAY
    wind[..., 2] = m[..., 2] > 0.5
    small = (WIDTH // 4, HEIGHT // 4)
    img = Image.fromarray((wind * 255).round().astype(np.uint8)).resize(small, Image.BOX)
    return img.filter(ImageFilter.GaussianBlur(1.5))


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__ or "uso: biome_layers.py <carpeta drawable> comun|<bioma>")
    out, what = sys.argv[1], sys.argv[2]
    common(out) if what == "comun" else biome(out, what)
