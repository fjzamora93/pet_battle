#!/usr/bin/env python3
"""Relieve de las habitaciones del modo exploración: de una imagen en grises por habitación a
la rejilla de alturas que usa el juego (HeightGrid).

Uso:
    # Rejillas para el juego a partir de las imágenes de alturas (tools/exploration_maps/alturas):
    python3 tools/exploration_maps/build_heights.py build

    # Primera versión de las imágenes de alturas a partir de los polígonos de borrador.json
    # (SOBRESCRIBE las imágenes: solo para empezar; después se retocan a mano):
    python3 tools/exploration_maps/build_heights.py draft

Imágenes de alturas: `alturas/<mapa>.png`, en grises y del tamaño que se quiera (se escalan a la
rejilla), con el mismo encuadre que la imagen del mapa. Cada gris es un nivel: nivel =
round(gris / 28), de 0 (negro) a 9 (blanco); la altura en el juego es nivel × 0,5 unidades
(HeightGrid.STEP). Se pinta la superficie que se ve en cada punto: lo alto de una meseta con
su nivel, y la pared de un acantilado con el nivel del suelo de abajo. Con `build` también se
guarda `alturas/<mapa>_vista.png`: el mapa con los niveles coloreados encima, para revisarlos.

La rejilla generada va en
composeApp/src/commonMain/kotlin/com/petbattle/features/exploration/domain/maps/ForestHeights.kt.
"""
import glob
import json
import os
import sys

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
HEIGHTS = os.path.join(HERE, "alturas")
MAPS = os.path.join(ROOT, "composeApp/src/commonMain/composeResources/drawable")
OUT = os.path.join(ROOT, "composeApp/src/commonMain/kotlin/com/petbattle/features/exploration/domain/maps/ForestHeights.kt")

ROOM_W, ROOM_H = 16.0, 9.0
COLUMNS, ROWS = 32, 18  # rejilla del juego: celdas de 0,5 x 0,5 unidades
GRAY_PER_LEVEL = 28
DRAFT_SIZE = (512, 288)

KOTLIN = '''package com.petbattle.features.exploration.domain.maps

import com.petbattle.features.exploration.domain.RoomCoord

// Fichero generado por tools/exploration_maps/build_heights.py: no editar a mano (se retocan
// las imágenes de tools/exploration_maps/alturas y se vuelve a generar).

/**
 * Relieve de cada habitación del bosque: {{ROWS}} filas de {{COLUMNS}} dígitos (nivel de altura;
 * ver HeightGrid).
 */
internal val FOREST_HEIGHT_ROWS: Map<RoomCoord, List<String>> = mapOf(
{{ENTRIES}}
)
'''


def draft():
    spec = json.load(open(os.path.join(HEIGHTS, "borrador.json")))
    sx, sy = DRAFT_SIZE[0] / ROOM_W, DRAFT_SIZE[1] / ROOM_H
    for name, room in spec.items():
        if name.startswith("_"):
            continue
        img = Image.new("L", DRAFT_SIZE, room["base"] * GRAY_PER_LEVEL)
        d = ImageDraw.Draw(img)
        for poly in room["polygons"]:
            d.polygon([(x * sx, y * sy) for x, y in poly["points"]], fill=poly["level"] * GRAY_PER_LEVEL)
        path = os.path.join(HEIGHTS, f"{name}.png")
        img.save(path)
        print(f"  {path}")


def levels_of(path):
    # El gris del centro de cada celda (sin mezclar: los acantilados son escalones nítidos).
    img = Image.open(path).convert("L").resize((COLUMNS, ROWS), Image.NEAREST)
    return np.clip(np.rint(np.asarray(img, dtype=np.float64) / GRAY_PER_LEVEL), 0, 9).astype(int)


def preview(name, levels):
    """El mapa con cada nivel de un color, semitransparente, para revisar el relieve."""
    base = Image.open(os.path.join(MAPS, f"{name}.png")).convert("RGBA")
    colors = [(40, 40, 160), (40, 120, 200), (40, 170, 120), (120, 200, 60), (220, 200, 40),
              (240, 140, 40), (230, 60, 40), (200, 40, 120), (150, 40, 180), (255, 255, 255)]
    over = Image.new("RGBA", (COLUMNS, ROWS))
    for r in range(ROWS):
        for c in range(COLUMNS):
            over.putpixel((c, r), colors[levels[r, c]] + (110,))
    base.alpha_composite(over.resize(base.size, Image.NEAREST))
    d = ImageDraw.Draw(base)
    cw, ch = base.width / COLUMNS, base.height / ROWS
    for r in range(ROWS):
        for c in range(COLUMNS):
            d.text((c * cw + cw / 2 - 3, r * ch + ch / 2 - 6), str(levels[r, c]), fill=(255, 255, 255, 255))
    base.convert("RGB").save(os.path.join(HEIGHTS, f"{name}_vista.png"))


def build():
    entries = []
    for path in sorted(glob.glob(os.path.join(HEIGHTS, "map_forest_*.png"))):
        name = os.path.splitext(os.path.basename(path))[0]
        if name.endswith("_vista"):
            continue
        x, y = (int(v) for v in name.split("_")[-2:])
        levels = levels_of(path)
        preview(name, levels)
        rows = "".join(f'        "{"".join(str(v) for v in row)}",\n' for row in levels)
        entries.append(f"    RoomCoord({x}, {y}) to listOf(\n{rows}    ),")
        print(f"  {name}: niveles {sorted(set(levels.flatten().tolist()))}")
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w") as f:
        f.write(KOTLIN.replace("{{ROWS}}", str(ROWS)).replace("{{COLUMNS}}", str(COLUMNS)).replace("{{ENTRIES}}", "\n".join(entries)))
    print(f"  {OUT}")


if __name__ == "__main__":
    if len(sys.argv) != 2 or sys.argv[1] not in ("build", "draft"):
        sys.exit(__doc__)
    draft() if sys.argv[1] == "draft" else build()
