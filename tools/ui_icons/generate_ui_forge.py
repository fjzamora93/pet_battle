#!/usr/bin/env python3
"""
Genera los iconos de la interfaz (ui_*.png) con Stable Diffusion WebUI Forge (modelo Flux)
a través de su API local, les quita el fondo y les añade el contorno marrón de GameUi.

Requisitos: Forge arrancado con --api en http://127.0.0.1:7860 (~/ai-images/arrancar.sh)
y el checkpoint flux1-dev cargado.

Uso:
    python3 tools/ui_icons/generate_ui_forge.py OUT_DIR [icono ...] [--seed N]

Sin nombres de icono genera todos. Cada icono tarda ~90 s en una RTX 4060.
"""
import argparse
import base64
import io
import json
import urllib.request
from collections import deque
from pathlib import Path

import numpy as np
from PIL import Image, ImageFilter

API = "http://127.0.0.1:7860/sdapi/v1/txt2img"
OUT = 192                    # lado del icono final (px), igual que generate_ui.py
OUTLINE = (0x3A, 0x24, 0x16)  # GameUi.Outline

# Plantilla de prompt: Flux obedece mejor a frases naturales que a listas de etiquetas.
STYLE = ("A flat 2D vector icon of {subject}, like a cartoon mobile game UI icon. "
         "Extremely simple and minimalist: only a few flat solid color fills and one small "
         "white highlight, crisp sharp edges, no gradients, no texture, no text, no letters. "
         "The icon floats alone, centered, filling most of the frame, with nothing under it "
         "and no shadow, on a plain pure white background.")

# Qué dibuja cada icono (nombre de fichero sin el prefijo "ui_").
ICONS = {
    "coin": "a round gold coin with a small simple leaf symbol in the middle",
    "egg": "a single light blue bird egg with a few small dark speckles",
    "biome": "a small green tree on a little round patch of grass",
    "menu": "a small brown twig bird nest holding one light blue egg",
    "level": "a plain empty golden shield badge with nothing inside it",
    "feed": "a simple red bowl filled with seeds",
    "sleep": "a yellow crescent moon",
    "wake": "a bright yellow sun with short rays",
    "clean": "a small wooden broom",
    "wash": "a silver shower head spraying blue water drops",
    "defend": "a blue round shield with a simple white bird wing emblem",
    "skills": "an open purple spell book with a small yellow sparkle above it",
    "release": "a small light blue bird flying upward with its wings spread",
    "plus": "a thick green plus sign",
    "arrow_down": "a thick white arrow pointing straight down",
    "close": "a thick red letter X cross mark",
    "play": "a green triangular play button pointing right",
    "stat_hunger": "a cooked chicken drumstick",
    "stat_energy": "a yellow lightning bolt",
    "stat_fun": "a red and yellow beach ball",
    "stat_hygiene": "a single blue water droplet",
    "stat_social": "two small round birds side by side",
    "stat_climate": "a red thermometer",
    "stat_plumage": "a single blue bird feather",
    "stat_digestion": "a pink cartoon stomach",
    "stat_beak": "an orange hooked bird of prey beak seen from the side",
    "stat_confidence": "a red heart",
    "info": "a blue circle with a white lowercase letter i inside",
    "combat_damage": "three diagonal red claw scratch marks",
    "combat_speed": "a white bird wing with speed lines behind it",
    "combat_range": "a red and white archery target with an arrow in the center",
    "element_fire": "a single orange and yellow flame",
    "element_air": "a light blue swirl of wind with curly lines",
    "element_water": "two blue curling ocean waves",
    "element_earth": "a brown rock with a small green sprout on top",
    "type_light": "a glowing yellow four pointed sparkle star",
    "type_darkness": "a purple crescent moon with a small dark star",
    "type_elemental": "a round orb split into four colored quarters red blue green and brown",
    "food_seeds": "a small pile of sunflower seeds",
    "food_nuts": "a brown acorn",
    "food_fruit": "a red cherry pair with a green leaf",
    "food_insects": "a small green beetle",
    "food_worms": "a pink earthworm",
    "food_nectar": "a pink flower with a drop of golden nectar",
    "food_carrion": "a raw red piece of meat on a white bone",
    "star": "a yellow five pointed star",
    "tier_1": "a plain empty gray shield badge with nothing inside it",
    "tier_2": "a plain empty green shield badge with nothing inside it",
    "tier_3": "a plain empty blue shield badge with nothing inside it",
    "tier_4": "a plain empty purple shield badge with nothing inside it",
    "tier_5": "a plain empty golden shield badge with nothing inside it",
}


def generate(prompt: str, seed: int) -> Image.Image:
    """Pide una imagen 1024x1024 a Forge con los ajustes recomendados para Flux dev."""
    body = {
        "prompt": prompt, "negative_prompt": "", "steps": 24, "sampler_name": "Euler",
        "scheduler": "Simple", "cfg_scale": 1, "distilled_cfg_scale": 4.5,
        "width": 1024, "height": 1024, "seed": seed,
    }
    req = urllib.request.Request(API, json.dumps(body).encode(),
                                 {"Content-Type": "application/json"})
    data = json.load(urllib.request.urlopen(req, timeout=900))
    return Image.open(io.BytesIO(base64.b64decode(data["images"][0]))).convert("RGB")


def background_mask(img: Image.Image, tol: int = 28) -> np.ndarray:
    """Relleno por inundación desde los bordes: el blanco conectado al borde es fondo."""
    a = np.asarray(img).astype(np.int16)
    h, w, _ = a.shape
    near_white = (255 - a).max(axis=2) <= tol
    bg = np.zeros((h, w), bool)
    q = deque()
    border = [(y, x) for x in range(w) for y in (0, h - 1)] + \
             [(y, x) for y in range(h) for x in (0, w - 1)]
    for y, x in border:
        if near_white[y, x] and not bg[y, x]:
            bg[y, x] = True
            q.append((y, x))
    while q:
        y, x = q.popleft()
        for ny, nx in ((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)):
            if 0 <= ny < h and 0 <= nx < w and not bg[ny, nx] and near_white[ny, nx]:
                bg[ny, nx] = True
                q.append((ny, nx))
    return bg


def cut_out(img: Image.Image) -> Image.Image:
    """Quita el fondo blanco. Erosiona un poco la silueta para no arrastrar halo claro."""
    bg = background_mask(img)
    alpha = Image.fromarray(np.where(bg, 0, 255).astype(np.uint8))
    alpha = alpha.filter(ImageFilter.MinFilter(7)).filter(ImageFilter.GaussianBlur(1.2))
    rgba = img.convert("RGBA")
    rgba.putalpha(alpha)
    return rgba


def finalize(rgba: Image.Image) -> Image.Image:
    """Recorta, centra en 192x192 y añade el contorno marrón alrededor de la silueta."""
    box = rgba.getchannel("A").point(lambda v: 255 if v > 20 else 0).getbbox()
    rgba = rgba.crop(box)
    inner = 168  # deja margen para el contorno
    scale = inner / max(rgba.size)
    rgba = rgba.resize((max(1, round(rgba.width * scale)), max(1, round(rgba.height * scale))),
                       Image.LANCZOS)
    base = Image.new("RGBA", (OUT, OUT), (0, 0, 0, 0))
    base.alpha_composite(rgba, ((OUT - rgba.width) // 2, (OUT - rgba.height) // 2))
    solid = base.getchannel("A").point(lambda v: 255 if v > 90 else 0)
    ring = solid.filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(0.8))
    out = Image.new("RGBA", (OUT, OUT), OUTLINE + (0,))
    out.putalpha(ring)
    out.alpha_composite(base)
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("out_dir")
    ap.add_argument("icons", nargs="*")
    ap.add_argument("--seed", type=int, default=4)
    ap.add_argument("--raw-dir", help="carpeta donde guardar también la imagen sin procesar")
    args = ap.parse_args()
    out_dir = Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    names = args.icons or list(ICONS)
    for name in names:
        raw = generate(STYLE.format(subject=ICONS[name]), args.seed)
        if args.raw_dir:
            Path(args.raw_dir).mkdir(parents=True, exist_ok=True)
            raw.save(Path(args.raw_dir) / f"ui_{name}.png")
        finalize(cut_out(raw)).save(out_dir / f"ui_{name}.png")
        print("ok", name, flush=True)


if __name__ == "__main__":
    main()
