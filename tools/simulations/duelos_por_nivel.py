# Mapas de calor de los duelos por nivel (docs/simulaciones/duelos-por-nivel.pdf), a partir de
# composeApp/build/sim/matchups.csv (lo genera SkillMatchupSimulation; ver docs/habilidades.md).
# Uso: python3 tools/simulations/duelos_por_nivel.py <raíz del proyecto> <pdf de salida>
import csv, re, sys
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.backends.backend_pdf import PdfPages
from matplotlib.colors import LinearSegmentedColormap

root = sys.argv[1]; out = sys.argv[2]
els = ["fire","air","electric","water","earth","light","darkness","blood"]
es = {"fire":"Fuego","air":"Aire","electric":"Electricidad","water":"Agua","earth":"Tierra","blood":"Sangre","darkness":"Oscuridad","light":"Luz"}
# Columnas de la cuadrícula, en orden: las pasivas (P1, P2) y las activas (1 a 6).
codes = ["P1","P2","1","2","3","4","5","6"]
cols = ["Pasiva al chocar","Pasiva: halo","Básica","Corto alcance","Largo alcance","Cono","En área","Especial"]

# Nombres de cada habilidad, sacados del catálogo.
src = open(root+"/composeApp/src/commonMain/kotlin/com/petbattle/shared_features/pet_skills/domain/PetSkillsCatalog.kt").read()
names = {}
for m in re.finditer(r'val (\w+) = (?:combat\(\s*"[^"]+",\s*"([^"]+)"|PetSkillEntity\(\s*id = "[^"]+",\s*name = "([^"]+)")', src):
    names[m.group(1)] = m.group(2) or m.group(3)
grid = src[src.index("val combatGrid"):]
grid = grid[grid.index("= listOf(")+len("= listOf("):grid.index("\n    )\n")]
rows = [re.findall(r'\w+', r) for r in re.findall(r'listOf\(([^)]*)\)', grid)]
first = {"fireEmbers":"fire","airTailwind":"air","electricCharge":"electric","waterDrench":"water","earthShell":"earth","bloodThorns":"blood","darkGloom":"darkness","lightGleam":"light"}
skill = {first[r[0]]: [names[x] for x in r] for r in rows}

data = {}
# Duelos que acabaron por el límite de tiempo (120 s: gana quien tenga más vida), por casilla.
timeouts = {}
for r in csv.DictReader(open(root+"/composeApp/build/sim/matchups.csv")):
    key = (codes.index(r["level"]), r["element"], r["rival"])
    data[key] = (int(r["wins"]), int(r["losses"]), int(r["draws"]))
    timeouts[key] = int(r.get("timeouts") or 0)

cmap = LinearSegmentedColormap.from_list("rg", ["#c0392b", "#f5f0e6", "#27ae60"])
def rate(w, l, d): return (w + 0.5 * d) / (w + l + d)

with PdfPages(out) as pdf:
    # Una página por nivel.
    for lv in range(len(codes)):
        m = np.zeros((8, 8)); draws = np.zeros((8, 8), dtype=int)
        for i, a in enumerate(els):
            for j, b in enumerate(els):
                w, l, d = data[(lv, a, b)]
                m[i, j] = rate(w, l, d) * 100; draws[i, j] = d
        fig, ax = plt.subplots(figsize=(11.7, 8.3))
        im = ax.imshow(m, cmap=cmap, vmin=0, vmax=100)
        import textwrap
        labels = [f"{es[e]}\n{skill[e][lv]}" for e in els]
        xlabels = [f"{es[e]}\n" + "\n".join(textwrap.wrap(skill[e][lv], 11)) for e in els]
        ax.set_xticks(range(8), xlabels, fontsize=7.5, rotation=0)
        ax.set_yticks(range(8), labels, fontsize=8)
        ax.set_xlabel("ELEMENTO RIVAL  →", fontsize=12, fontweight="bold", color="#8e2a1e")
        ax.set_ylabel("←  TU ELEMENTO", fontsize=12, fontweight="bold", color="#1e6b3a")
        for i in range(8):
            for j in range(8):
                if i == j:
                    # Contra sí mismo: no cuenta.
                    ax.add_patch(plt.Rectangle((j - 0.5, i - 0.5), 1, 1, color="#d9d9d9"))
                    ax.text(j, i, "—", ha="center", va="center", fontsize=12, color="#777")
                    continue
                t = timeouts[(lv, els[i], els[j])]
                txt = f"{m[i,j]:.0f} %" + (f"\n({draws[i,j]} emp.)" if draws[i,j] else "") + (f"\n{t} a 120 s" if t else "")
                ax.text(j, i, txt, ha="center", va="center", fontsize=8.5, fontweight="bold")
        avg = [np.mean([m[i, j] for j in range(8) if j != i]) for i in range(8)]
        best = els[int(np.argmax(avg))]; worst = els[int(np.argmin(avg))]
        ax.set_title(f"COLUMNA {codes[lv]} · {cols[lv].upper()}\nCada casilla: % de veces que TU ELEMENTO (fila) gana al ELEMENTO RIVAL (columna)\n"
                     f"Mejor media: {es[best]} ({max(avg):.0f} %) · peor: {es[worst]} ({min(avg):.0f} %) · "
                     f"duelos que llegan a 120 s: {sum(v for k, v in timeouts.items() if k[0] == lv and k[1] != k[2])}", fontsize=11)
        fig.colorbar(im, ax=ax, fraction=0.04, label="% de victorias de tu elemento (verde: gana; rojo: pierde)")
        ex = m[els.index("fire"), els.index("water")]
        fig.text(0.05, 0.02, f"Ejemplo: fila Fuego, columna Agua = {ex:.0f} % significa que, con la habilidad de este nivel, el Fuego le ganó al Agua el {ex:.0f} % de los duelos.\n"
                 "20 duelos por pareja, mismos stats, sin mejoras, la habilidad lanzada como automática. A los 120 s se acaba el tiempo y gana quien tenga más vida: «N a 120 s» dice cuántos duelos de la casilla acabaron así.", fontsize=8)
        pdf.savefig(fig); plt.close(fig)
    # Última página: resumen por niveles.
    summary = np.zeros((8, len(codes)))
    for i, e in enumerate(els):
        for lv in range(len(codes)):
            vals = [rate(*data[(lv, e, r)]) for r in els if r != e]
            summary[i, lv] = np.mean(vals) * 100
    fig, ax = plt.subplots(figsize=(11.7, 8.3))
    im = ax.imshow(summary, cmap=cmap, vmin=0, vmax=100, aspect="auto")
    ax.set_xticks(range(len(codes)), [f"{codes[i]}\n{cols[i]}" for i in range(len(codes))], fontsize=9)
    ax.set_yticks(range(8), [es[e] for e in els], fontsize=11)
    for i in range(8):
        for j in range(len(codes)):
            ax.text(j, i, f"{summary[i,j]:.0f} %", ha="center", va="center", fontsize=11, fontweight="bold")
    ax.set_title("RESUMEN · Media de victorias de cada elemento contra los otros 7, en cada nivel\n(fila = elemento · columna = nivel de la habilidad)", fontsize=13, fontweight="bold")
    ax.set_ylabel("ELEMENTO", fontsize=12, fontweight="bold")
    ax.set_xlabel("NIVEL DE LA HABILIDAD", fontsize=12, fontweight="bold")
    fig.subplots_adjust(bottom=0.17)
    fig.colorbar(im, ax=ax, fraction=0.03, label="% de victorias (empate = media victoria)")
    fig.text(0.05, 0.02,
        "Cada pájaro lleva solo la habilidad base de ese nivel (sin mejoras), lanzada como automática, con los mismos stats (daño 6/6, 1,4 ataques/s, confianza 100) y 100 de vida.\n"
        "A los 120 s se acaba el tiempo y gana quien tenga más vida (las páginas de cada nivel dicen cuántos duelos acabaron así). Con 20 duelos por pareja es solo una aproximación: cada casilla de las páginas anteriores tiene un margen de unos ±11 puntos.",
        fontsize=8)
    pdf.savefig(fig); plt.close(fig)
print("ok")
