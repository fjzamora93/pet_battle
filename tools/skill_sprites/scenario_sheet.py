"""Monta una hoja de partículas a partir de una imagen generada con Scenario.

La imagen trae la hoja entera en una cuadrícula de 6 columnas × 8 filas (en cualquier tamaño,
normalmente 1536×2048, casillas de 256 px). Este script:

- la reduce al lado de frame del juego (128 px, o 192 las de `particles.LARGE_SHEETS`),
- deja transparentes las filas que la habilidad no usa (según `particles.rows_of`),
- borra el ruido casi transparente que dejan los modelos en el fondo,
- y la guarda en `scenario/skill_<id>.png` y en los recursos del juego.

Uso: python3 tools/skill_sprites/scenario_sheet.py <skill_id> <imagen.png> [--sin-instalar]

Con `--de <otro_id>` (p. ej. Brasas, que solo usa estado y estallido) se recortan esas filas de
la hoja ya montada de otra habilidad, sin gastar créditos.
"""
import argparse
import os

from PIL import Image

import particles

HERE = os.path.dirname(os.path.abspath(__file__))
DRAWABLE = os.path.join(HERE, "..", "..", "composeApp", "src", "commonMain", "composeResources", "drawable")
OUT = os.path.join(HERE, "scenario")
COLS, ROWS = 6, 8
# Por debajo de este alfa, el píxel se considera fondo.
NOISE_ALPHA = 6


def frame_of(skill_id):
    return 192 if skill_id in particles.LARGE_SHEETS else 128


def used_rows(skill_id):
    """Índices de las filas que la habilidad usa."""
    rows = particles.rows_of(skill_id)
    used = {particles.ROWS.index(name) for name, fn in rows.items() if fn is not None}
    # La bola de fuego hace su proyectil con Forge: su fila 0 también se usa.
    if skill_id == "fire_burn":
        used.add(0)
    return used


def _drawn(cell):
    """Si el frame tiene dibujo visible: alfa > 40 (como `SkillSheetsTest`) en al menos el 1 % del frame.

    Con unos pocos píxeles sueltos no basta: el test muestrea cada 2 px y podría no verlos.
    """
    hist = cell.getchannel("A").histogram()
    return sum(hist[41:]) >= cell.width * cell.height // 100


def fill_empty_frames(sheet, f, used):
    """Rellena los frames vacíos de una fila usada con una copia tenue del frame vecino.

    A veces el modelo apaga del todo el último frame de una fila de una sola vez (impacto,
    estallido); el juego pide que cada fila esté entera o vacía.
    """
    for r in used:
        cells = [(c * f, r * f, (c + 1) * f, (r + 1) * f) for c in range(COLS)]
        full = [_drawn(sheet.crop(b)) for b in cells]
        if not any(full):
            continue
        for c in range(COLS):
            if full[c]:
                continue
            # El vecino más cercano con dibujo, mejor el anterior.
            near = min((k for k in range(COLS) if full[k]), key=lambda k: (abs(k - c), k > c))
            ghost = sheet.crop(cells[near])
            ghost.putalpha(ghost.getchannel("A").point(lambda v: v // 2))
            # Se pone debajo de lo poco que quede en el frame, sin borrarlo.
            sheet.paste(Image.alpha_composite(ghost, sheet.crop(cells[c])), cells[c][:2])
    return sheet


def build(skill_id, src):
    f = frame_of(skill_id)
    im = Image.open(src).convert("RGBA").resize((COLS * f, ROWS * f), Image.LANCZOS)
    used = used_rows(skill_id)
    # Fondo limpio: el ruido de alfa bajo se borra.
    a = im.getchannel("A").point(lambda v: 0 if v < NOISE_ALPHA else v)
    im.putalpha(a)
    sheet = Image.new("RGBA", im.size, (0, 0, 0, 0))
    for r in sorted(used):
        sheet.paste(im.crop((0, r * f, COLS * f, (r + 1) * f)), (0, r * f))
    return fill_empty_frames(sheet, f, used)


def copy_rows(skill_id, other_id):
    """Hoja de `skill_id` con las filas que usa sacadas de la hoja montada de `other_id`."""
    src = Image.open(os.path.join(OUT, f"skill_{other_id}.png")).convert("RGBA")
    fo, f = src.width // COLS, frame_of(skill_id)
    sheet = Image.new("RGBA", (COLS * f, ROWS * f), (0, 0, 0, 0))
    for r in sorted(used_rows(skill_id)):
        row = src.crop((0, r * fo, COLS * fo, (r + 1) * fo)).resize((COLS * f, f), Image.LANCZOS)
        sheet.paste(row, (0, r * f))
    return fill_empty_frames(sheet, f, used_rows(skill_id))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("skill_id")
    ap.add_argument("image", nargs="?")
    ap.add_argument("--de", dest="other")
    ap.add_argument("--sin-instalar", action="store_true")
    args = ap.parse_args()
    sheet = copy_rows(args.skill_id, args.other) if args.other else build(args.skill_id, args.image)
    os.makedirs(OUT, exist_ok=True)
    name = f"skill_{args.skill_id}.png"
    sheet.save(os.path.join(OUT, name))
    if not args.sin_instalar:
        sheet.save(os.path.join(DRAWABLE, name))
    print(name, sheet.size, "filas", sorted(used_rows(args.skill_id)))


if __name__ == "__main__":
    main()
