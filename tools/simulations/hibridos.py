# Puro contra híbrido (SkillMatchupSimulation.simulatePureAgainstHybrids), con el combo de P2_2_4:
# aura + corto alcance (automática) + cono (manual). Para cada elemento, el puro lleva las tres de su
# elemento; cada híbrido lleva su aura y cambia una activa por la de otro elemento: el cono (activa 4)
# o el corto alcance (activa 2). Lee build/sim/level_hybrids.csv y saca un PDF: primero un resumen
# (dos mapas de calor con el % de victorias del híbrido y la lista de los que no pierden), luego una
# página por elemento con dos paneles (cono cambiado y corto alcance cambiado).
# Uso: python3 tools/simulations/hibridos.py <raíz del proyecto> <pdf de salida>
import csv, os, sys
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
from matplotlib.backends.backend_pdf import PdfPages

root = sys.argv[1] if len(sys.argv) > 1 else "."
out = sys.argv[2] if len(sys.argv) > 2 else "docs/simulaciones/duelos-hibridos.pdf"
order = ["fire", "air", "electric", "water", "earth", "light", "darkness", "blood"]
es = {"fire": "Fuego", "air": "Aire", "electric": "Electricidad", "water": "Agua", "earth": "Tierra",
      "light": "Luz", "darkness": "Oscuridad", "blood": "Sangre"}
# Activa 2 (corto alcance) y activa 4 (cono) de cada elemento, para las etiquetas.
short = {"fire": "Lenguas de fuego", "air": "Ventisca", "electric": "Chispazo", "water": "Marea",
         "earth": "Roca", "light": "Destello", "darkness": "Orbe oscuro", "blood": "Colmillo"}
cone = {"fire": "Deflagración", "air": "Corriente infinita", "electric": "Tormenta en abanico",
        "water": "Nevada", "earth": "Perdigonada", "light": "Estallido solar",
        "darkness": "Zarcillos de oscuridad", "blood": "Fauces"}
PURE, HYBRID = "#555555", "#2e86c1"


def hybrid_pct(r):
    wp, wh, d = int(r["winsPure"]), int(r["winsHybrid"]), int(r["draws"])
    return (wh + 0.5 * d) / (wp + wh + d) * 100


def label(r):
    b, e = r["base"], r["element"]
    return f"{short[b]} + {cone[e]}" if r["swapped"] == "4" else f"{short[e]} + {cone[b]}"


rows = list(csv.DictReader(open(os.path.join(root, "composeApp/build/sim/level_hybrids.csv"))))
n = sum(int(rows[0][k]) for k in ("winsPure", "winsHybrid", "draws"))
timeouts = sum(int(r["timeouts"]) for r in rows)


def heat(ax, swapped, title):
    m = np.full((8, 8), np.nan)
    for r in rows:
        if r["swapped"] == swapped:
            m[order.index(r["base"]), order.index(r["element"])] = hybrid_pct(r)
    ax.imshow(m, cmap="RdYlGn", vmin=0, vmax=100)
    for i in range(8):
        for j in range(8):
            if np.isnan(m[i, j]):
                ax.text(j, i, "—", ha="center", va="center", color="#999")
            else:
                v = m[i, j]
                ax.text(j, i, f"{v:.0f}", ha="center", va="center", fontsize=9,
                        fontweight="bold" if v >= 45 else "normal")
    ax.set_xticks(range(8)); ax.set_xticklabels([es[e] for e in order], rotation=45, ha="right", fontsize=8)
    ax.set_yticks(range(8)); ax.set_yticklabels([es[e] for e in order], fontsize=8)
    ax.set_ylabel("Elemento base (aura y la otra activa)", fontsize=8)
    ax.set_xlabel(title.split(":")[1].strip(), fontsize=8)
    ax.set_title(title.split(":")[0], fontsize=10)


def panel(ax, sub, title):
    for k, r in enumerate(sub):
        h = hybrid_pct(r); p = 100 - h
        d, t = int(r["draws"]), int(r["timeouts"])
        ax.barh(k, p, color=PURE)
        ax.barh(k, h, left=p, color=HYBRID)
        ax.text(2, k, f"{p:.0f} %", va="center", color="white", fontweight="bold")
        ax.text(98, k, f"{h:.0f} %", va="center", ha="right", color="white", fontweight="bold")
        extra = (f" · {d} emp." if d else "") + (f" · {t} a 120 s" if t else "")
        ax.text(-1, k, f"{es[r['element']]}: {label(r)}{extra}", va="center", ha="right", fontsize=9)
    ax.set_yticks([]); ax.invert_yaxis(); ax.set_xlim(0, 100)
    for x, style in ((50, "--"), (45, ":"), (55, ":")):
        ax.axvline(x, color="#333", ls=style, lw=1)
    for s in ("top", "right", "left"): ax.spines[s].set_visible(False)
    ax.set_title(title, fontsize=11, loc="left")


with PdfPages(out) as pdf:
    # Resumen: dos mapas de calor y la lista de híbridos que no pierden contra su puro.
    fig = plt.figure(figsize=(11.7, 8.3))
    a1 = fig.add_axes([0.10, 0.12, 0.38, 0.68]); a2 = fig.add_axes([0.55, 0.12, 0.38, 0.68])
    heat(a1, "4", "Cambiando el cono: elemento del cono")
    heat(a2, "2", "Cambiando el corto alcance: elemento del corto alcance")
    fig.text(0.05, 0.04, f"Cada casilla: % de victorias del híbrido contra el puro de su elemento base (empates, medio). "
             f"Verde: el híbrido gana; rojo: gana el puro. {timeouts} duelos llegaron a los 120 s.", fontsize=8)
    fig.suptitle("Puro contra híbrido, por elemento: ¿sale a cuenta mezclar?\n"
                 f"Combo P2_2_4 (aura + corto alcance automática + cono manual) · {n} duelos por híbrido, alternando lados",
                 fontsize=13, fontweight="bold")
    pdf.savefig(fig); plt.close(fig)
    # Los híbridos que no pierden contra su puro (desde el 45 %), de mejor a peor.
    good = sorted((r for r in rows if hybrid_pct(r) >= 45), key=hybrid_pct, reverse=True)
    fig, ax = plt.subplots(figsize=(11.7, 8.3))
    fig.subplots_adjust(left=0.40, right=0.95, top=0.88, bottom=0.07)
    for k, r in enumerate(good):
        h = hybrid_pct(r)
        ax.barh(k, h, color="#1e8449" if h > 55 else "#d4ac0d")
        ax.text(h + 0.5, k, f"{h:.0f} %", va="center", fontsize=7)
        ax.text(-1, k, f"{es[r['base']]} ({'cono' if r['swapped'] == '4' else 'corto alcance'} de {es[r['element']].lower()}): {label(r)}",
                va="center", ha="right", fontsize=7)
    ax.set_yticks([]); ax.invert_yaxis(); ax.set_xlim(0, 100)
    ax.axvline(50, color="#333", ls="--", lw=1)
    for s_ in ("top", "right", "left"): ax.spines[s_].set_visible(False)
    ax.set_xlabel("% de victorias del híbrido contra el puro de su elemento base")
    nb = sum(hybrid_pct(r) > 55 for r in rows)
    fig.suptitle(f"Híbridos que no pierden contra su puro: {nb} mejores (> 55 %, verde) y "
                 f"{len(good) - nb} igualados (45–55 %, amarillo), de {len(rows)}", fontsize=13, fontweight="bold")
    pdf.savefig(fig); plt.close(fig)
    # Una página por elemento.
    for b in order:
        fig, (top, bottom) = plt.subplots(2, 1, figsize=(11.7, 8.3))
        fig.subplots_adjust(left=0.36, right=0.95, top=0.86, bottom=0.08, hspace=0.35)
        panel(top, [r for r in rows if r["base"] == b and r["swapped"] == "4"],
              f"Con el cono de otro elemento (aura y {short[b]} de {es[b].lower()})")
        panel(bottom, [r for r in rows if r["base"] == b and r["swapped"] == "2"],
              f"Con el corto alcance de otro elemento (aura y {cone[b]} de {es[b].lower()})")
        bottom.set_xlabel(f"% de victorias (gris: {es[b].lower()} puro · azul: híbrido; los empates cuentan medio)")
        fig.suptitle(f"{es[b]} puro (aura + {short[b]} + {cone[b]}) contra {es[b].lower()} híbrido\n"
                     f"Combo P2_2_4 · {n} duelos por híbrido, alternando lados", fontsize=13, fontweight="bold")
        pdf.savefig(fig); plt.close(fig)
print(f"PDF en {out}.")
