# Duelos dentro de cada elemento: su activa 2 (corto alcance) contra su activa 3 (largo alcance)
# (SkillMatchupSimulation.simulateShortAgainstLongSameElement), en tres escenarios: sin pasivas
# (build/sim/level_2v3.csv), los dos con la pasiva 1 de su elemento (level_P1_2v3.csv) y los dos con
# la pasiva 2, el aura (level_P2_2v3.csv). Un PDF con una página por escenario simulado (los que no
# tienen CSV se saltan): una barra por elemento con el % de victorias de cada una (empates, medio).
# Uso: python3 tools/simulations/mismo_elemento.py <raíz del proyecto> <pdf de salida>
# (duelos_nivel.py importa page() para la página de mismo elemento con el cono, P2_2v3_4.)
import csv, os, sys
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.backends.backend_pdf import PdfPages

root = sys.argv[1] if len(sys.argv) > 1 else "."; out = sys.argv[2] if len(sys.argv) > 2 else ""
es = {"fire": "Fuego", "air": "Aire", "electric": "Electricidad", "water": "Agua", "earth": "Tierra",
      "light": "Luz", "darkness": "Oscuridad", "blood": "Sangre"}
# Nombre de la activa 2 y de la 3 de cada elemento, para las etiquetas.
names = {"fire": ("Lenguas de fuego", "Láser de calor"), "air": ("Ventisca", "Vendaval"),
         "electric": ("Chispazo", "Megalochispa"), "water": ("Marea", "Aguja de hielo"),
         "earth": ("Roca", "Arenal"), "light": ("Destello", "Lanza de luz"),
         "darkness": ("Orbe oscuro", "Pesadilla"), "blood": ("Colmillo", "Encanto carmesí")}
# Escenarios: CSV y cómo se llama en el título.
scenarios = [("level_2v3.csv", "sin pasivas"),
             ("level_P1_2v3.csv", "los dos con la pasiva 1 de su elemento"),
             ("level_P2_2v3.csv", "los dos con la pasiva 2 (aura) de su elemento")]


def page(pdf, rows, label, short_label="activa 2, corto alcance", long_label="activa 3, largo alcance"):
    fig, ax = plt.subplots(figsize=(11.7, 8.3))
    fig.subplots_adjust(left=0.33, right=0.95, top=0.85, bottom=0.12)
    total = 0
    for k, r in enumerate(rows):
        ws, wl, d, t = int(r["winsShort"]), int(r["winsLong"]), int(r["draws"]), int(r["timeouts"])
        n = ws + wl + d; total += n
        short = (ws + 0.5 * d) / n * 100
        ax.barh(k, short, color="#2e86c1")
        ax.barh(k, 100 - short, left=short, color="#e67e22")
        ax.text(2, k, f"{short:.0f} %", va="center", color="white", fontweight="bold")
        ax.text(98, k, f"{100 - short:.0f} %", va="center", ha="right", color="white", fontweight="bold")
        extra = (f" · {d} emp." if d else "") + (f" · {t} a 120 s" if t else "")
        e = r["element"]
        ax.text(-1, k, f"{es[e]}\n{names[e][0]} (2) contra {names[e][1]} (3){extra}", va="center", ha="right", fontsize=9)
    ax.set_yticks([]); ax.invert_yaxis(); ax.set_xlim(0, 100)
    ax.axvline(50, color="#333", ls="--", lw=1)
    for s in ("top", "right", "left"): ax.spines[s].set_visible(False)
    ax.set_xlabel(f"% de victorias (azul: {short_label} · naranja: {long_label}; los empates cuentan medio)")
    fig.suptitle(f"Mismo elemento: activa 2 contra activa 3, {label}\n{n} duelos por elemento (alternando lados), {total} en total",
                 fontsize=13, fontweight="bold")
    pdf.savefig(fig)
    plt.close(fig)


if __name__ == "__main__":
  with PdfPages(out) as pdf:
    for name, label in scenarios:
        path = os.path.join(root, "composeApp/build/sim", name)
        if os.path.exists(path):
            page(pdf, list(csv.DictReader(open(path))), label)
