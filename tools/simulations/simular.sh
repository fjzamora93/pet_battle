#!/usr/bin/env bash
# Lanza las simulaciones por columnas (SkillMatchupSimulation), enseña el resumen y regenera sus PDF.
# No usa nada externo: Gradle (Kotlin) para simular y Python (matplotlib) para los PDF.
# Guarda antes una copia de los CSV anteriores en composeApp/build/sim/antes/ para comparar.
# Uso: tools/simulations/simular.sh [--elemento fire] <código> [<código>...]
#   códigos: P1, P2, 1 a 6 (cada columna sola), P1_1, P1_2, P1_3 (pasiva 1 + activa), P2_1 y P2_3 (aura + básica o largo alcance).
# Ejemplo: tools/simulations/simular.sh --elemento fire P1 1 2 3 P1_1 P1_2 P1_3
set -euo pipefail
cd "$(dirname "$0")/../.."
filter=()
if [[ "${1:-}" == "--elemento" ]]; then filter=(--elemento "$2"); shift 2; fi
[[ $# -gt 0 ]] || { sed -n '2,7p' "$0"; exit 1; }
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
for c in "$@"; do
  case "$c" in
    P?_*) pdf="duelos-pasiva-${c:1:1}-activa-${c#P?_}.pdf" ;;
    P*) pdf="duelos-pasiva-${c#P}.pdf" ;;
    *) pdf="duelos-activa-$c.pdf" ;;
  esac
  python3 tools/simulations/duelos_nivel.py . "docs/simulaciones/$pdf" "$c"
done
echo "PDF regenerados en docs/simulaciones/."
