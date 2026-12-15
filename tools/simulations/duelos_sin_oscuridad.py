# Duelos de cada columna simulada sin la oscuridad (docs/simulaciones/duelos-sin-oscuridad.pdf), a
# partir de composeApp/build/sim/level_<código>.csv (los genera SkillMatchupSimulation.simulateColumns).
# No vuelve a simular: quita de los resultados los duelos en los que juega la oscuridad, para que su
# dominio no hunda la media de los demás. Cada elemento se mide solo contra los otros seis.
# Página 1: resumen (media de cada elemento con y sin oscuridad, por nivel). Luego, una página por
# nivel con el mapa de calor 7 × 7 y la media sin oscuridad.
# Uso: python3 tools/simulations/duelos_sin_oscuridad.py <raíz del proyecto> <pdf de salida> [elemento a quitar]
import csv, os, sys
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.backends.backend_pdf import PdfPages
from matplotlib.colors import LinearSegmentedColormap

root = sys.argv[1]; out = sys.argv[2]
excluded = sys.argv[3] if len(sys.argv) > 3 else "darkness"
# Columnas de la cuadrícula: las pasivas (P1, P2) y las activas (1 a 6).
kinds = {"P1": "al chocar", "P2": "halo", "1": "básica", "2": "corto alcance", "3": "largo alcance",
         "4": "cono", "5": "área", "6": "especial"}
# El orden de PetElement.
all_els = ["fire", "air", "electric", "water", "earth", "light", "darkness", "blood"]
es = {"fire": "Fuego", "air": "Aire", "electric": "Electricidad", "water": "Agua", "earth": "Tierra",
      "blood": "Sangre", "darkness": "Oscuridad", "light": "Luz"}
els = [e for e in all_els if e != excluded]
cmap = LinearSegmentedColormap.from_list("rg", ["#c0392b", "#f5f0e6", "#27ae60"])


def load(level):
    """rate[(a, b)] = % de victorias de a contra b (empates, medio); y duelos por pareja y a 120 s."""
    path = os.path.join(root, f"composeApp/build/sim/level_{level}.csv")
    if not os.path.exists(path):
        return None
    rate, timeouts, per_pair = {}, {}, 0
    for r in csv.DictReader(open(path)):
        a, b = r["a"], r["b"]; wa, wb, d = int(r["winsA"]), int(r["winsB"]), int(r["draws"])
        n = wa + wb + d; per_pair = n
        rate[(a, b)] = (wa + 0.5 * d) / n * 100; rate[(b, a)] = 100 - rate[(a, b)]
        timeouts[(a, b)] = timeouts[(b, a)] = int(r.get("timeouts") or 0)
    return rate, timeouts, per_pair


def mean_of(rate, e, rivals):
    return float(np.mean([rate[(e, o)] for o in rivals if o != e]))


levels = {lv: data for lv in kinds if (data := load(lv)) is not None}

with PdfPages(out) as pdf:
    # --- Resumen -------------------------------------------------------------------------------
    fig = plt.figure(figsize=(11.7, 8.3))
    fig.suptitle(f"Media de victorias sin {es[excluded].lower()} (columnas {', '.join(map(str, levels))})",
                 fontsize=15, fontweight="bold", y=0.95)
    fig.text(0.5, 0.885,
             f"Sin volver a simular: se quitan los duelos contra {es[excluded].lower()} y cada elemento se mide "
             f"contra los otros {len(els) - 1}.\nEntre paréntesis, la media con {es[excluded].lower()} (contra los "
             f"otros {len(all_els) - 1}). Verde por encima del 50 %, rojo por debajo.",
             ha="center", fontsize=10, color="#555")
    ax = fig.add_axes([0.06, 0.1, 0.88, 0.7]); ax.axis("off")
    header = ["Elemento"] + [f"{lv}\n{kinds[lv]}" for lv in levels] + ["Media de\nlas columnas"]
    rows, colors = [], []
    for e in els:
        row, row_colors, vals = [es[e]], ["#ffffff"], []
        for lv, (rate, _, _) in levels.items():
            v = mean_of(rate, e, els); w = mean_of(rate, e, all_els); vals.append(v)
            row.append(f"{v:.0f} %  ({w:.0f} %)"); row_colors.append(cmap(v / 100))
        avg = float(np.mean(vals))
        row.append(f"{avg:.0f} %"); row_colors.append(cmap(avg / 100))
        rows.append(row); colors.append(row_colors)
    table = ax.table(cellText=rows, colLabels=header, cellColours=colors, loc="center", cellLoc="center")
    table.auto_set_font_size(False); table.set_fontsize(11); table.scale(1, 2.6)
    for (r, c), cell in table.get_celld().items():
        cell.set_edgecolor("#999")
        if r == 0:
            cell.set_facecolor("#3b3b3b"); cell.get_text().set_color("white"); cell.get_text().set_fontweight("bold")
        elif c == 0:
            cell.get_text().set_fontweight("bold")
    pdf.savefig(fig); plt.close(fig)

    # --- Una página por nivel --------------------------------------------------------------------
    n = len(els)
    for lv, (rate, timeouts, per_pair) in levels.items():
        fig = plt.figure(figsize=(11.7, 8.3))
        ax = fig.add_axes([0.13, 0.12, 0.6, 0.74])
        m = np.full((n, n), np.nan)
        for i in range(n):
            for j in range(n):
                if i != j: m[i, j] = rate[(els[i], els[j])]
        ax.imshow(np.ma.masked_invalid(m), cmap=cmap, vmin=0, vmax=100)
        for i in range(n):
            ax.add_patch(plt.Rectangle((i - 0.5, i - 0.5), 1, 1, color="#d9d9d9"))
            ax.text(i, i, "—", ha="center", va="center", fontsize=12, color="#777")
            for j in range(n):
                if i == j: continue
                t = timeouts[(els[i], els[j])]
                ax.text(j, i, f"{m[i, j]:.0f} %" + (f"\n{t} a 120 s" if t else ""),
                        ha="center", va="center", fontsize=10, fontweight="bold")
        ax.set_xticks(range(n), [es[e] for e in els], fontsize=9)
        ax.set_yticks(range(n), [es[e] for e in els], fontsize=9)
        for s in ax.spines.values(): s.set_visible(False)
        ax.tick_params(length=0)
        ax.set_ylabel("GANA (fila)", fontsize=11, fontweight="bold", color="#1e6b3a")
        ax.set_xlabel("CONTRA (columna)", fontsize=11, fontweight="bold", color="#8e2a1e")
        pairs = n * (n - 1) // 2
        late = sum(timeouts[(els[i], els[j])] for i in range(n) for j in range(i + 1, n))
        fig.suptitle(f"Columna {lv} ({kinds[lv]}) sin {es[excluded].lower()}\n{per_pair} duelos por pareja, "
                     f"{pairs * per_pair} en total · llegan a 120 s: {late}", fontsize=13, fontweight="bold")
        fig.text(0.13, 0.04, f"Los mismos duelos que duelos-{'pasiva-' + lv[1:] if lv.startswith('P') else 'activa-' + lv}.pdf, sin los de {es[excluded].lower()}. "
                 "La casilla dice cuánto gana el elemento de la fila; los empates cuentan medio.\n"
                 f"En la barra, la media sin {es[excluded].lower()}; la marca negra, la media con ella.",
                 fontsize=9, color="#555")
        avg = sorted(((mean_of(rate, e, els), mean_of(rate, e, all_els), e) for e in els), reverse=True)
        bx = fig.add_axes([0.79, 0.2, 0.18, 0.6])
        bx.barh(range(n), [v for v, _, _ in avg], color=[cmap(v / 100) for v, _, _ in avg], edgecolor="#555")
        bx.scatter([w for _, w, _ in avg], range(n), marker="|", s=180, color="black", zorder=3)
        bx.set_yticks(range(n), [es[e] for _, _, e in avg], fontsize=9); bx.invert_yaxis()
        bx.axvline(50, color="#777", ls="--", lw=1); bx.set_xlim(0, 100)
        for k, (v, _, _) in enumerate(avg): bx.text(v + 2, k, f"{v:.0f} %", va="center", fontsize=8.5)
        bx.set_title(f"Media sin {es[excluded].lower()}", fontsize=10, fontweight="bold")
        pdf.savefig(fig); plt.close(fig)

print("ok")
