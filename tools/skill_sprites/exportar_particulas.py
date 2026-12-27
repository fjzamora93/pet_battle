#!/usr/bin/env python3
"""Copia las partículas de las habilidades de combate a docs/particulas/, clasificadas por nivel.

Uso:
    python3 tools/skill_sprites/exportar_particulas.py

Lee la cuadrícula de habilidades (PetSkillsCatalog.kt) y qué imagen usa cada una (SkillAssets.kt), y
copia de composeResources/drawable, para cada habilidad, su icono, su hoja propia (si la tiene), la
de su elemento y la de luz cargada (si la tiene), con un LEEME.md. Borra y rehace la carpeta entera:
hay que lanzarlo cada vez que cambie una partícula (generate_skills.py) o la cuadrícula.
Solo necesita Python (sin dependencias).
"""
import os
import re
import shutil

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
STATUS = {"fire": "ardiendo", "air": "—", "electric": "paralizado", "water": "enfriado", "earth": "—",
          "light": "—", "darkness": "oscurecido", "blood": "sangrando"}

# Lo que el duelo dibuja por código (no son imágenes), por id de habilidad. Ver DuelRenderer.kt.
DRAWN = {
    "fire_torch": "Estallido de fuego donde el anillo toca un ataque (FireBurst).",
    "darkness_drain": "Estallido del anillo al tocar un ataque: se abre hasta 2 veces su radio y se desvanece (VeilBurst, con la fila 0 de su hoja).",
    "air_megaspark": "El rayo entero: la fila 0 de su hoja (un tramo que empalma) se repite en mosaico desde el borde hasta la cabeza, más un fogonazo en la cabeza (drawRay).",
    "fire_heat_laser": "Zona de fuego donde choca con el borde: resplandor naranja y llamas de la fila 2 de la hoja de fuego (drawFireZone).",
    "water_ice_needle": "Las esquirlas en que se parte son su misma fila 0, al 60 % de tamaño (más grandes mientras están clavadas en el borde).",
    "light_spear": "Primero, durante 0,5 s, un láser fino dibujado por código (blanco cálido; arcoíris si ya absorbió algo) persigue al enemigo. Luego sale el rayo: la cabeza es su fila 0 y la estela arcoíris, que se diluye hacia atrás, se dibuja por código (drawAimLaser, drawBeam).",
    "blood_charm": "Su hoja tiene fila 2: los corazones que giran sobre el hechizado. El hilo que lo une a quien lo hechizó (carmesí, ondulante, con halo rosa) se dibuja por código, y por él viajan corazones alados de su fila 0 en pequeño (drawCharmLink).",
    "air_tornado": "El aro de hasta dónde atrae.",
    "air_chain_lightning": "Los rayos entre nodos.",
    "water_frost_touch": "Los virotes que giran usan la fila 0.",
    "blood_vampirism": "El círculo de succión.",
    "darkness_clone": "Los pájaros oscuros son el pájaro que los suelta, oscurecido; al golpear, la fila de impacto.",
    "light_prism": "El prisma alrededor del pájaro.",
}
RING = "Anillo: en el duelo solo se pinta la fila 0, girando alrededor del pájaro; al apagarse se abre y se desvanece (AuraBreak)."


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


def parse_assets():
    """Por cada propiedad (icon, particleSheet, absorbSheet, reboundSheet): id de habilidad → nombre del drawable."""
    text = open(ASSETS, encoding="utf-8").read()
    maps = {}
    for prop in ("icon", "particleSheet", "absorbSheet", "reboundSheet"):
        start = text.index(f"val PetSkillEntity.{prop}:")
        block = text[start:text.index("else ->", start)]
        maps[prop] = dict(re.findall(r'"([^"]+)" -> Res\.drawable\.(\w+)', block))
    return maps


def copy(name, folder, as_name):
    src = os.path.join(DRAWABLE, name + ".png")
    if os.path.exists(src):
        shutil.copyfile(src, os.path.join(folder, as_name))
        return True
    return False


def main():
    skills, rows = parse_catalog()
    assets = parse_assets()
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    os.makedirs(OUT)
    index = ["# Partículas de las habilidades", "",
             "Generado por `tools/skill_sprites/exportar_particulas.py` (no editar a mano: se borra y rehace).",
             "Cada hoja tiene 6 frames por fila: fila 0, el proyectil (o el anillo de las pasivas 2); fila 1, el",
             "impacto; fila 2 (las hojas de elemento y alguna propia, como Encanto carmesí), la capa de estado sobre el pájaro golpeado.", ""]
    count = 0
    for c, column in enumerate(COLUMNS):
        index += [f"## {column}", "", "| Elemento | Habilidad | Hoja propia | Icono |", "|---|---|---|---|"]
        for r, (element, label) in enumerate(ELEMENTS):
            sid, name = skills[rows[r][c]]
            folder_name = f"{r + 1} {label} - {name}"
            folder = os.path.join(OUT, column, folder_name)
            os.makedirs(folder)
            rel = f"{column}/{folder_name}".replace(" ", "%20")
            notes = []
            own = assets["particleSheet"].get(sid)
            if own and copy(own, folder, "particula_propia.png"):
                notes.append("- `particula_propia.png`: su hoja (fila 0 proyectil o anillo, fila 1 impacto).")
            copy(f"skill_{element}", folder, "particula_elemento.png")
            notes.append(f"- `particula_elemento.png`: la del elemento ({label.lower()}); "
                         + ("se usa en lugar de una propia; " if not own else "")
                         + f"su fila 2 es la capa de estado ({STATUS[element]}).")
            absorb = assets["absorbSheet"].get(sid)
            if absorb and copy(absorb, folder, "particula_luz_cargada.png"):
                notes.append("- `particula_luz_cargada.png`: la que rodea al proyectil cuando ha absorbido un ataque.")
            rebound = assets["reboundSheet"].get(sid)
            if rebound and copy(rebound, folder, "particula_rebote.png"):
                notes.append("- `particula_rebote.png`: la del rayo que devuelve el anillo al tocar un ataque.")
            icon = assets["icon"].get(sid)
            if icon and copy(icon, folder, "icono.png"):
                notes.append("- `icono.png`: el del libro de habilidades (no sale en el duelo).")
            drawn = [d for d in ([RING] if c == 1 else []) + ([DRAWN[sid]] if sid in DRAWN else [])]
            if drawn:
                notes.append("- Dibujado por código: " + " ".join(drawn))
            with open(os.path.join(folder, "LEEME.md"), "w", encoding="utf-8") as f:
                f.write(f"# {name} ({label}, {column[4:]})\n\n`{sid}`\n\n" + "\n".join(notes) + "\n")
            sheet = f"![]({rel}/particula_propia.png)" if own else "(la del elemento)"
            ic = f"![]({rel}/icono.png)" if icon else ""
            index.append(f"| {label} | [{name}]({rel}/LEEME.md) | {sheet} | {ic} |")
            count += 1
        index.append("")
    with open(os.path.join(OUT, "README.md"), "w", encoding="utf-8") as f:
        f.write("\n".join(index))
    print(f"{count} habilidades en {os.path.relpath(OUT, ROOT)}")


if __name__ == "__main__":
    main()
