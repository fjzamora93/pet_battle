#!/usr/bin/env python3
"""Mide cuánto se solapan dos habitaciones vecinas del modo exploración.

Uso:
    python3 tools/exploration_maps/match_rooms.py ORIGEN.png DESTINO.png BORDE

Las imágenes de las habitaciones no empiezan donde acaba la de al lado: son vistas del mismo
bosque que se solapan (p. ej. la franja de abajo del mapa norte es la de arriba del central).
Este script busca en DESTINO varios trozos de ORIGEN cercanos al BORDE (Top, Bottom, Left o
Right) por el que se sale, y da el desplazamiento (dx, dy) en unidades de habitación (16 x 9)
tal que un punto (x, y) de ORIGEN es el (x + dx, y + dy) de DESTINO: es el que se copia a
`forestOverlaps` (ExplorationRooms.kt). Algunos trozos (hierba, hojas) se parecen a muchos
sitios: se queda con el grupo más numeroso de coincidencias que dicen lo mismo (a menos de
CLUSTER unidades) y da su media. Si ningún grupo tiene al menos 3, no se fía.
"""
import sys

import cv2
import numpy as np

ROOM_W, ROOM_H = 16.0, 9.0
PATCH = 120  # lado de cada trozo buscado, en píxeles de la imagen
MIN_SCORE = 0.45  # parecido mínimo (correlación normalizada) para tener en cuenta una coincidencia
CLUSTER = 0.5  # unidades: coincidencias más cercanas que esto dicen lo mismo


def main(src_path, dst_path, edge):
    src = cv2.imread(src_path)
    dst = cv2.imread(dst_path)
    h, w = src.shape[:2]
    # Trozos en una franja junto al borde (a 1/8 y 1/4 del lado), repartidos a lo largo.
    centres = []
    for depth in (0.12, 0.25):
        for t in np.linspace(0.15, 0.85, 6):
            if edge == "Top":
                centres.append((t * w, depth * h))
            elif edge == "Bottom":
                centres.append((t * w, (1 - depth) * h))
            elif edge == "Left":
                centres.append((depth * w, t * h))
            else:
                centres.append(((1 - depth) * w, t * h))
    found = []
    for cx, cy in centres:
        x0, y0 = int(cx - PATCH / 2), int(cy - PATCH / 2)
        patch = src[y0:y0 + PATCH, x0:x0 + PATCH]
        res = cv2.matchTemplate(dst, patch, cv2.TM_CCOEFF_NORMED)
        _, score, _, (mx, my) = cv2.minMaxLoc(res)
        dx, dy = (mx - x0) / w * ROOM_W, (my - y0) / h * ROOM_H
        mark = "" if score >= MIN_SCORE else "  (descartada)"
        print(f"  trozo ({cx / w * ROOM_W:5.2f}, {cy / h * ROOM_H:5.2f}): dx={dx:6.2f} dy={dy:6.2f} parecido={score:.2f}{mark}")
        if score >= MIN_SCORE:
            found.append((dx, dy))
    pts = np.array(found)
    near = [np.linalg.norm(pts - p, axis=1) < CLUSTER for p in pts]
    best = max(near, key=lambda m: m.sum())
    if best.sum() < 3:
        sys.exit("Ninguna coincidencia fiable: no parecen solaparse.")
    dx, dy = pts[best].mean(axis=0)
    print(f"Desplazamiento: dx={dx:.2f} dy={dy:.2f} ({best.sum()} de {len(found)} coincidencias)")


if __name__ == "__main__":
    if len(sys.argv) != 4 or sys.argv[3] not in ("Top", "Bottom", "Left", "Right"):
        sys.exit(__doc__)
    main(*sys.argv[1:])
