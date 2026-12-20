# Mapa de calor de los duelos de una columna de la cuadrícula (docs/simulaciones/duelos-pasiva-<n>.pdf
# duelos-activa-<n>.pdf o duelos-pasiva-1-activa-<n>.pdf), a partir de composeApp/build/sim/level_<código>.csv (lo genera
# SkillMatchupSimulation.simulateColumns o simulateTouchWithActives; ver docs/simulaciones/README.md).
# Cada pareja se simula una sola vez (alternando lados) y se pinta en las dos mitades, simétricas:
# la casilla dice cuánto gana el elemento de la FILA; la casilla opuesta es el resto hasta 100.
# Uso: python3 tools/simulations/duelos_nivel.py <raíz del proyecto> <pdf de salida> <código> [<código>...]
#   códigos: P1_1 a P1_6, P2_1 a P2_6, P2_3_4, P2_2_4 (y P1, P2, 1 a 6). Con varios, un PDF conjunto con una página por código.
# Al principio va el resumen de balance de cada código (ver balance_pages): contra cuántos elementos es
# fuerte (gana más del 60 %, +1), contra cuántos está igualado (del 40 al 60 %, 0) y contra cuántos es
# débil (gana menos del 40 %, −1); el balance es la suma. Después, las páginas desglosadas.
import csv, os, sys
import numpy as np
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.colors import LinearSegmentedColormap
from matplotlib.backends.backend_pdf import PdfPages

ELS = ["fire","air","electric","water","earth","light","darkness","blood"]
ES = {"fire":"Fuego","air":"Aire","electric":"Electricidad","water":"Agua","earth":"Tierra","blood":"Sangre","darkness":"Oscuridad","light":"Luz"}
# Por encima de STRONG % de victorias contra un elemento, es fuerte contra él; por debajo de WEAK, débil.
STRONG, WEAK = 55, 45


def rates(code):
    """rate[(a, b)]: % de victorias de a contra b en [code] (los empates cuentan medio)."""
    rate = {}
    for r in csv.DictReader(open(root + f"/composeApp/build/sim/level_{code}.csv")):
        a, b = r["a"], r["b"]; wa, wb, d = int(r["winsA"]), int(r["winsB"]), int(r["draws"])
        rate[(a, b)] = (wa + 0.5 * d) / (wa + wb + d) * 100; rate[(b, a)] = 100 - rate[(a, b)]
    return rate


def title_of(code):
    if "_" in code: return f"pasiva {code[1]} + activa " + " + ".join(code.split('_')[1:])
    if code.startswith("P"): return f"pasiva de nivel {code[1:]}"
    return f"activa de nivel {code}"


def balance(code):
    """Por elemento: (balance, fuertes, igualados, débiles, media), las listas con los rivales."""
    rate = rates(code); out = {}
    for e in ELS:
        others = [o for o in ELS if o != e]
        strong = [o for o in others if rate[(e, o)] > STRONG]
        weak = [o for o in others if rate[(e, o)] < WEAK]
        even = [o for o in others if o not in strong and o not in weak]
        out[e] = (len(strong) - len(weak), strong, even, weak, np.mean([rate[(e, o)] for o in others]))
    return out


def balance_table(ax, code):
    """Tabla del balance de [code] en [ax], ordenada de mejor a peor balance."""
    data = balance(code)
    order = sorted(ELS, key=lambda e: (data[e][0], data[e][4]), reverse=True)
    short = lambda xs: ", ".join(ES[x] for x in xs) or "—"
    rows = [[ES[e], f"{data[e][0]:+d}" if data[e][0] else "0", f"{len(data[e][1])}: {short(data[e][1])}", str(len(data[e][2])),
             f"{len(data[e][3])}: {short(data[e][3])}", f"{data[e][4]:.0f} %"] for e in order]
    ax.axis("off")
    t = ax.table(cellText=rows, colLabels=["Elemento", "Balance", f"Fuerte contra (> {STRONG} %, +1)",
                                           f"Igualado ({WEAK}–{STRONG} %)", f"Débil contra (< {WEAK} %, −1)", "Media"],
                 colWidths=[0.09, 0.06, 0.33, 0.11, 0.35, 0.06], loc="upper center", cellLoc="left")
    t.auto_set_font_size(False); t.set_fontsize(8); t.scale(1, 1.45)
    for (r, c), cell in t.get_celld().items():
        cell.set_edgecolor("#bbb")
        if r == 0:
            cell.set_text_props(fontweight="bold"); cell.set_facecolor("#ece6d8")
        elif c == 1:
            b = data[order[r - 1]][0]
            cell.set_facecolor("#a9dfbf" if b > 0 else "#f5b7b1" if b < 0 else "#f5f0e6")
            cell.set_text_props(fontweight="bold", ha="center")
        elif c in (3, 5):
            cell.set_text_props(ha="center")
    ax.set_title(f"{title_of(code)} ({code})", fontsize=11, fontweight="bold", loc="left")


def balance_pages(codes):
    """Páginas de resumen (dos códigos por página): el balance de cada elemento en cada código."""
    figs = []
    for k in range(0, len(codes), 2):
        fig = plt.figure(figsize=(11.7, 8.3))
        fig.suptitle("Resumen: balance de cada elemento", fontsize=14, fontweight="bold")
        fig.text(0.05, 0.9, f"Contra cada rival: fuerte si gana más del {STRONG} % de los duelos (+1), igualado del {WEAK} al {STRONG} % (0) "
                 f"y débil si gana menos del {WEAK} % (−1).\nEl balance es la suma: lo que de verdad importa. Las páginas siguientes tienen el detalle.",
                 fontsize=9.5, color="#444")
        for i, code in enumerate(codes[k:k + 2]):
            balance_table(fig.add_axes([0.04, 0.46 - i * 0.42, 0.92, 0.38]), code)
        figs.append(fig)
    return figs


def page(code):
    """Página (figura) con el mapa de calor y la clasificación de la columna [code]."""
    # Qué habilidad de cada elemento lucha en cada columna de la cuadrícula (sola: sin nada más).
    kind = {"P1": "solo la pasiva al chocar", "P2": "solo el halo", "1": "solo la básica", "2": "solo la de corto alcance",
            "3": "solo la de largo alcance", "4": "solo el cono (manual: solo con el rival a su alcance)", "5": "solo la de área", "6": "solo la especial",
            # La pasiva de nivel 1 combinada con una activa automática (SkillMatchupSimulation.simulateTouchWithActives).
            "P1_1": "la pasiva al chocar y la básica", "P1_2": "la pasiva al chocar y la de corto alcance",
            "P1_3": "la pasiva al chocar y la de largo alcance", "P1_4": "la pasiva al chocar y el cono (manual)",
            "P1_5": "la pasiva al chocar y la de área", "P1_6": "la pasiva al chocar y la especial",
            # El aura (pasiva 2, sin mejoras) con cada activa.
            "P2_1": "el anillo y la básica", "P2_2": "el anillo y la de corto alcance", "P2_3": "el anillo y la de largo alcance",
            "P2_4": "el anillo y el cono (manual)", "P2_5": "el anillo y la de área (manual)", "P2_6": "el anillo y la especial",
            # El aura con la de largo alcance (automática) y el cono (manual).
            "P2_3_4": "el anillo, la de largo alcance y el cono (manual)",
            # El aura con la de corto alcance (automática) y el cono (manual).
            "P2_2_4": "el anillo, la de corto alcance y el cono (manual)",
            # Lo mismo con el área (manual).
            "P2_3_5": "el anillo, la de largo alcance y la de área (manual)",
            "P2_2_5": "el anillo, la de corto alcance y la de área (manual)"}[code]
    title = title_of(code)
    els = ELS; es = ES

    # rate[(a, b)] = % de victorias de a contra b (los empates cuentan medio).
    rate = {}; draws = {}; total = 0
    # Duelos que acabaron por el límite de tiempo (120 s: gana quien tenga más vida).
    timeouts = {}
    for r in csv.DictReader(open(root + f"/composeApp/build/sim/level_{code}.csv")):
        a, b = r["a"], r["b"]; wa, wb, d = int(r["winsA"]), int(r["winsB"]), int(r["draws"])
        n = wa + wb + d; total += n
        rate[(a, b)] = (wa + 0.5 * d) / n * 100; rate[(b, a)] = 100 - rate[(a, b)]
        draws[(a, b)] = draws[(b, a)] = d
        timeouts[(a, b)] = timeouts[(b, a)] = int(r.get("timeouts") or 0)
    per_pair = n

    cmap = LinearSegmentedColormap.from_list("rg", ["#c0392b", "#f5f0e6", "#27ae60"])
    fig = plt.figure(figsize=(11.7, 8.3))
    ax = fig.add_axes([0.13, 0.12, 0.6, 0.76])
    m = np.full((8, 8), np.nan)
    for i in range(8):
        for j in range(8):
            if i != j: m[i, j] = rate[(els[i], els[j])]
    ax.imshow(np.ma.masked_invalid(m), cmap=cmap, vmin=0, vmax=100)
    for i in range(8):
        # Contra sí mismo: no se juega.
        ax.add_patch(plt.Rectangle((i - 0.5, i - 0.5), 1, 1, color="#d9d9d9"))
        ax.text(i, i, "—", ha="center", va="center", fontsize=12, color="#777")
        for j in range(8):
            if i == j: continue
            d = draws[(els[i], els[j])]
            t = timeouts[(els[i], els[j])]
            txt = f"{m[i,j]:.0f} %" + (f"\n({d} emp.)" if d else "") + (f"\n{t} a 120 s" if t else "")
            ax.text(j, i, txt, ha="center", va="center", fontsize=10, fontweight="bold")
    ax.set_xticks(range(8), [es[e] for e in els], fontsize=9)
    ax.set_yticks(range(8), [es[e] for e in els], fontsize=9)
    for s in ax.spines.values(): s.set_visible(False)
    ax.tick_params(length=0)
    ax.set_ylabel("GANA (fila)", fontsize=11, fontweight="bold", color="#1e6b3a")
    ax.set_xlabel("CONTRA (columna)", fontsize=11, fontweight="bold", color="#8e2a1e")
    fig.suptitle(f"Duelos de {title} ({kind} de cada elemento)\n{per_pair} duelos por pareja, {total} en total · "
                 f"llegan a 120 s: {sum(timeouts.values()) // 2} (se acaba el tiempo y gana quien tenga más vida)",
                 fontsize=13, fontweight="bold")
    ex = rate[("water", "fire")]
    fig.text(0.13, 0.04, f"Ejemplo: en la fila Agua, columna Fuego pone {ex:.0f} %: Agua gana el {ex:.0f} % de los duelos y Fuego el {100 - ex:.0f} % (fila Fuego, columna Agua).\n"
             "Cada pareja se juega una sola vez (en la mitad de los duelos se cambian los lados) y vale para las dos casillas; los empates cuentan medio.",
             fontsize=9, color="#555")

    # Clasificación: media de victorias de cada elemento contra los otros siete.
    avg = sorted(((np.mean([rate[(e, o)] for o in els if o != e]), e) for e in els), reverse=True)
    bx = fig.add_axes([0.79, 0.2, 0.18, 0.6])
    bx.barh(range(8), [v for v, _ in avg], color=[cmap(v / 100) for v, _ in avg], edgecolor="#555")
    bx.set_yticks(range(8), [es[e] for _, e in avg], fontsize=9); bx.invert_yaxis()
    bx.axvline(50, color="#777", ls="--", lw=1); bx.set_xlim(0, 100)
    for k, (v, _) in enumerate(avg): bx.text(v + 2, k, f"{v:.0f} %", va="center", fontsize=8.5)
    bx.set_title("Media de victorias", fontsize=10, fontweight="bold")
    return fig


root = sys.argv[1]; out = sys.argv[2]
codes = sys.argv[3:] or ["1"]
# Los códigos con "v" (P2_2v3_4) son de mismo elemento: activa 2 contra activa 3, con su propia página.
mirror = [c for c in codes if "v" in c]
codes = [c for c in codes if "v" not in c]
with PdfPages(out) as pdf:
    for fig in balance_pages(codes):
        pdf.savefig(fig)
        plt.close(fig)
    for code in codes:
        fig = page(code)
        pdf.savefig(fig)
        plt.close(fig)
    for code in mirror:
        import mismo_elemento
        rows = list(csv.DictReader(open(os.path.join(root, "composeApp/build/sim", f"level_{code}.csv"))))
        manual = "área" if code.endswith("_5") else "cono"
        mismo_elemento.page(pdf, rows, f"con aura y {manual} (automática: la 2 o la 3)",
                            short_label=f"{manual} con la activa 2",
                            long_label=f"{manual} con la activa 3")
