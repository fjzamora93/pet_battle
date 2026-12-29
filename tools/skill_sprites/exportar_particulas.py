#!/usr/bin/env python3
"""Copia las partículas de las habilidades de combate a docs/particulas/, clasificadas por nivel.

Uso:
    python3 tools/skill_sprites/exportar_particulas.py

Lee la cuadrícula de habilidades (PetSkillsCatalog.kt) y, para cada habilidad, copia de
composeResources/drawable su hoja de partícula (una por habilidad, con las filas de particles.ROWS) y
su icono, con un LEEME.md que dice qué lleva cada fila. Borra y rehace la carpeta entera: hay que
lanzarlo cada vez que cambie una partícula (generate_skills.py) o la cuadrícula. Necesita Pillow
(importa particles.py).
"""
import os
import re
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import particles  # noqa: E402
from generate_skills import scenario_sheets  # noqa: E402

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
KT = os.path.join(ROOT, "composeApp", "src", "commonMain", "kotlin", "com", "petbattle", "shared_features", "pet_skills")
CATALOG = os.path.join(KT, "domain", "PetSkillsCatalog.kt")
ASSETS = os.path.join(KT, "presentation", "SkillAssets.kt")
DRAWABLE = os.path.join(ROOT, "composeApp", "src", "commonMain", "composeResources", "drawable")
OUT = os.path.join(ROOT, "docs", "particulas")

# Columnas de la cuadrícula (en orden) y filas (elementos, en orden).
COLUMNS = [
    "1 - Pasiva 1 (al chocar)", "2 - Pasiva 2 (anillo)", "3 - Activa 1 (básica)", "4 - Activa 2 (corto alcance)",
    "5 - Activa 3 (largo alcance)", "6 - Activa 4 (cono)", "7 - Activa 5 (área)", "8 - Activa 6 (especial)",
]
# En el orden de las filas de PetSkillsCatalog.combatGrid (el orden en que se aprenden en la campaña).
ELEMENTS = [("fire", "Fuego"), ("air", "Aire"), ("water", "Agua"), ("earth", "Tierra"),
            ("electric", "Electricidad"), ("light", "Luz"), ("darkness", "Oscuridad"), ("blood", "Sangre")]
# Nombre de cada fila de la hoja (particles.ROWS), para los LEEME.
ROW_NAMES = {
    "projectile": "proyectil", "impact": "impacto", "status": "estado", "trail": "estela",
    "special": "especial", "channel": "canalización", "burst": "estallido", "status2": "segundo estado",
}

# Lo que el duelo dibuja por código de cada habilidad: solo avisos de juego (aros de alcance...), nunca
# una partícula. Ver DuelRenderer.kt.
AVISOS = {
    "air_tornado": "el aro de hasta dónde atrae.",
    "blood_vampirism": "el círculo de succión.",
    "earth_meteor_shower": "la sombra del meteorito y el aro de hasta dónde golpea.",
    "air_cone": "el camino que le falta a la ráfaga, muy tenue.",
}
AREA = "el aro de lo que alcanzará el área y su sombra, mientras cae."


def parse_catalog():
    """(id, nombre) de cada `val` del catálogo y la cuadrícula (lista de filas de nombres de val)."""
    text = open(CATALOG, encoding="utf-8").read()
    skills = {}
    for m in re.finditer(r'val (\w+) = PetSkillEntity\(\s*id = "([^"]+)",\s*name = "([^"]+)"', text):
        skills[m.group(1)] = (m.group(2), m.group(3))
    for m in re.finditer(r'val (\w+) = combat\(\s*"([^"]+)", "([^"]+)"', text):
        skills[m.group(1)] = (m.group(2), m.group(3))
    grid_text = text[text.index("val combatGrid"):]
    grid_text = grid_text[:grid_text.index("\n    )\n")]
    rows = [[v.strip() for v in row.split(",") if v.strip()] for row in re.findall(r"listOf\(([^()]*)\)", grid_text)]
    return skills, rows


def parse_icons():
    """Id de habilidad → nombre del drawable de su icono."""
    text = open(ASSETS, encoding="utf-8").read()
    start = text.index("val PetSkillEntity.icon:")
    block = text[start:text.index("else ->", start)]
    return dict(re.findall(r'"([^"]+)" -> Res\.drawable\.(\w+)', block))


def summary(fn):
    """La primera frase del docstring de una función de partícula."""
    doc = " ".join((fn.__doc__ or "").split())
    return doc.split(". ")[0].rstrip(".") + "." if doc else ""


def copy(name, folder, as_name):
    src = os.path.join(DRAWABLE, name + ".png")
    if os.path.exists(src):
        shutil.copyfile(src, os.path.join(folder, as_name))
        return True
    return False


def main():
    skills, rows = parse_catalog()
    icons = parse_icons()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    os.makedirs(OUT)
    index = ["# Partículas de las habilidades", "",
             "Generado por `tools/skill_sprites/exportar_particulas.py` (no editar a mano: se borra y rehace).",
             "Cada habilidad tiene **una hoja** (`skill_<id>.png`) con 6 frames por fila y las mismas 8 filas:",
             "", "| Fila | Qué lleva |", "|---|---|",
             "| 0 | Proyectil (el anillo de las pasivas 2, la carga de un área), en bucle |",
             "| 1 | Impacto, una vez |",
             "| 2 | Estado que pone sobre el golpeado (ardiendo, enfriado, marcado, sangrando), en bucle |",
             "| 3 | Estela, o el tramo que se repite a lo largo de un haz o un camino, en bucle |",
             "| 4 | Especial: luz cargada, rebote, la zona que deja en el suelo..., en bucle |",
             "| 5 | Canalización: lo que se ve antes de lanzarla, en bucle |",
             "| 6 | Estallido (la quemadura que se colapsa, el frío de la Nevada), una vez |",
             "| 7 | Segundo estado (congelado, petrificado, hechizado, crítico guardado), en bucle |",
             "", "Las filas que no usa son transparentes. En el duelo todo sale de la hoja; por código solo se",
             "dibujan los avisos de juego (aros de alcance, la mira de Marcar...).", ""]
    count = 0
    for c, column in enumerate(COLUMNS):
        index += [f"## {column}", "", "| Elemento | Habilidad | Filas | Hoja | Icono |", "|---|---|---|---|---|"]
        scenario = scenario_sheets()
        for r, (element, label) in enumerate(ELEMENTS):
            sid, name = skills[rows[r][c]]
            folder_name = f"{r + 1} {label} - {name}"
            folder = os.path.join(OUT, column, folder_name)
            os.makedirs(folder)
            rel = f"{column}/{folder_name}".replace(" ", "%20")
            own = copy(f"skill_{sid}", folder, "particula.png")
            used = particles.rows_of(sid)
            notes = ["`particula.png`: su hoja. Filas que usa:", ""]
            if sid in scenario:
                notes = ["`particula.png`: su hoja, **hecha con Scenario** (`scenario_sheet.py`); lo de abajo es"
                         " lo que dibuja la versión procedural de cada fila, que sirvió de referencia. Filas que usa:", ""]
            for i, row in enumerate(particles.ROWS):
                if row in used:
                    fn = used[row]
                    what = summary(fn) if fn else "frames de Forge (forge_sheet.py)."
                    notes.append(f"- Fila {i}, {ROW_NAMES[row]}: {what}")
            if len(notes) == 2:
                notes = ["`particula.png`: su hoja, vacía (no se ve nada de ella en el duelo)."]
            icon = icons.get(sid)
            if icon and copy(icon, folder, "icono.png"):
                notes += ["", "`icono.png`: el del libro de habilidades (no sale en el duelo)."]
            avisos = ([AREA] if column.startswith("7") else []) + ([AVISOS[sid]] if sid in AVISOS else [])
            if avisos:
                notes += ["", "Avisos dibujados por código (no son partículas): " + " ".join(avisos)]
            with open(os.path.join(folder, "LEEME.md"), "w", encoding="utf-8") as f:
                f.write(f"# {name} ({label}, {column[4:]})\n\n`{sid}`\n\n" + "\n".join(notes) + "\n")
            filas = ", ".join(str(i) for i, row in enumerate(particles.ROWS) if row in used) or "—"
            sheet = f"![]({rel}/particula.png)" if own else ""
            ic = f"![]({rel}/icono.png)" if icon else ""
            index.append(f"| {label} | [{name}]({rel}/LEEME.md) | {filas} | {sheet} | {ic} |")
            count += 1
        index.append("")
    with open(os.path.join(OUT, "README.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(index))
    print(f"{count} habilidades en {os.path.relpath(OUT, ROOT)}")


if __name__ == "__main__":
    main()
