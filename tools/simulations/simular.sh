#!/usr/bin/env bash
# Lanza las simulaciones por columnas (SkillMatchupSimulation), enseña el resumen y regenera sus PDF.
# No usa nada externo: Gradle (Kotlin) para simular y Python (matplotlib) para los PDF.
# Guarda antes una copia de los CSV anteriores en composeApp/build/sim/antes/ para comparar.
# Uso: tools/simulations/simular.sh [--elemento fire] [--conjunto <nombre>] <código> [<código>...]
#   códigos: P1, P2, 1 a 6 (cada columna sola), P1_1 a P1_4 (pasiva 1 + activa), P2_1, P2_3 y P2_4 (aura + básica, largo alcance o cono), P2_3_4 (aura + largo alcance automática + cono manual).
# Con --conjunto <nombre>, en vez de un PDF por código hace uno solo, docs/simulaciones/<nombre>.pdf,
# con una página por código (p. ej. --conjunto duelos-activa-2-conjunto 2 P1_2).
# Ejemplo: tools/simulations/simular.sh --elemento fire P1 1 2 3 P1_1 P1_2 P1_3
set -euo pipefail
cd "$(dirname "$0")/../.."
filter=()
joint=""
while [[ "${1:-}" == --* ]]; do
  case "$1" in
    --elemento) filter=(--elemento "$2"); shift 2 ;;
    --conjunto) joint="$2"; shift 2 ;;
    *) echo "Opción desconocida: $1"; exit 1 ;;
  esac
done
[[ $# -gt 0 ]] || { sed -n '2,9p' "$0"; exit 1; }
sim=composeApp/build/sim
mkdir -p "$sim/antes"
rm -f "$sim"/RUN*
for c in "$@"; do
  [[ -f "$sim/level_$c.csv" ]] && cp "$sim/level_$c.csv" "$sim/antes/"
  touch "$sim/RUN_$c"
done
./gradlew :composeApp:desktopTest --tests 'com.petbattle.SkillMatchupSimulation' --rerun -q
rm -f "$sim"/RUN*   # para que la suite normal no las repita
python3 tools/simulations/resumen.py . "$@" --antes "$sim/antes" "${filter[@]}"
if [[ -n "$joint" ]]; then
  python3 tools/simulations/duelos_nivel.py . "docs/simulaciones/$joint.pdf" "$@"
  echo "PDF conjunto en docs/simulaciones/$joint.pdf."
  exit 0
fi
for c in "$@"; do
  case "$c" in
    P?_*) pdf="duelos-pasiva-${c:1:1}-activa-${c#P?_}.pdf" ;;
    P*) pdf="duelos-pasiva-${c#P}.pdf" ;;
    *) pdf="duelos-activa-$c.pdf" ;;
  esac
  python3 tools/simulations/duelos_nivel.py . "docs/simulaciones/$pdf" "$c"
done
echo "PDF regenerados en docs/simulaciones/."
