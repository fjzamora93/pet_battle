# Resumen en texto de las simulaciones por columnas: % de victorias de cada elemento (los empates
# cuentan medio) y duelos que llegan a 120 s, a partir de composeApp/build/sim/level_<código>.csv.
# Con --antes <carpeta> compara con los CSV guardados en esa carpeta (p. ej. una copia anterior).
# Con --elemento fire solo enseña ese elemento.
# Después, el balance de cada elemento: +1 por rival al que gana más del 55 %, −1 por el que gana menos
# del 45 % (igualados, del 45 al 55 %, no cuentan).
# Uso: python3 tools/simulations/resumen.py <raíz> <código> [<código>...] [--antes <carpeta>] [--elemento <e>]
import csv, os, sys

args = sys.argv[1:]
root = args.pop(0)
before = None; only = None
if "--antes" in args:
    i = args.index("--antes"); before = args[i + 1]; del args[i:i + 2]
if "--elemento" in args:
    i = args.index("--elemento"); only = args[i + 1]; del args[i:i + 2]
order = ["fire", "air", "electric", "water", "earth", "light", "darkness", "blood"]
es = {"fire": "Fuego", "air": "Aire", "electric": "Elec.", "water": "Agua", "earth": "Tierra",
      "light": "Luz", "darkness": "Oscur.", "blood": "Sangre"}
shown = [only] if only else order


def pct(path):
    wins = {e: 0.0 for e in order}; games = {e: 0 for e in order}; timeouts = 0
    for r in csv.DictReader(open(path)):
        a, b = r["a"], r["b"]; wa, wb, d = int(r["winsA"]), int(r["winsB"]), int(r["draws"])
        timeouts += int(r.get("timeouts") or 0)
        wins[a] += wa + d / 2; wins[b] += wb + d / 2
        games[a] += wa + wb + d; games[b] += wa + wb + d
    return {e: round(100 * wins[e] / games[e]) for e in order}, timeouts


print("| Columna | " + " | ".join(es[e] for e in shown) + " | A 120 s |")
print("|---|" + "---|" * (len(shown) + 1))
for code in args:
    if before:
        old = os.path.join(before, f"level_{code}.csv")
        if os.path.exists(old):
            p, t = pct(old)
            print(f"| {code} antes | " + " | ".join(str(p[e]) for e in shown) + f" | {t} |")
    p, t = pct(os.path.join(root, "composeApp/build/sim", f"level_{code}.csv"))
    print(f"| {code}{' ahora' if before else ''} | " + " | ".join(str(p[e]) for e in shown) + f" | {t} |")


def balance(path):
    rate = {}
    for r in csv.DictReader(open(path)):
        a, b = r["a"], r["b"]; wa, wb, d = int(r["winsA"]), int(r["winsB"]), int(r["draws"])
        rate[(a, b)] = 100 * (wa + d / 2) / (wa + wb + d); rate[(b, a)] = 100 - rate[(a, b)]
    return {e: sum((rate[(e, o)] > 55) - (rate[(e, o)] < 45) for o in order if o != e) for e in order}


print()
print("| Balance | " + " | ".join(es[e] for e in shown) + " |")
print("|---|" + "---|" * len(shown))
for code in args:
    if before:
        old = os.path.join(before, f"level_{code}.csv")
        if os.path.exists(old):
            b = balance(old)
            print(f"| {code} antes | " + " | ".join(f"{b[e]:+d}" for e in shown) + " |")
    b = balance(os.path.join(root, "composeApp/build/sim", f"level_{code}.csv"))
    print(f"| {code}{' ahora' if before else ''} | " + " | ".join(f"{b[e]:+d}" for e in shown) + " |")
