#!/usr/bin/env bash
# Lanza las simulaciones de duelos (SkillMatchupSimulation), enseña el resumen y regenera sus PDF.
# No usa nada externo: Gradle (Kotlin) para simular y Python (matplotlib) para los PDF.
# Guarda antes una copia de los CSV anteriores en composeApp/build/sim/antes/ para comparar.
# Uso: tools/simulations/simular.sh [--elemento fire] <activa> [<activa>...]   (o --todo: de la 1 a la 6)
#   Nunca sin pasiva: cada activa (1 a 6) se simula con la pasiva de su nivel, la que ya tiene el
#   pájaro cuando la consigue: la activa 1 con la pasiva 1 (P1_1), la 2 con las dos pasivas (P1_2 y P2_2) y las demás con el aura (P2_<n>).
#   Cada una va en un PDF, docs/simulaciones/duelos-activa-<n>.pdf (con su resumen de balance al
#   principio). El cono (4), sin automática (P2_4) y con la de largo alcance (P2_3_4) o la de corto
#   alcance (P2_2_4) como automática, y una página de mismo elemento: el cono con la activa 2
#   contra el cono con la activa 3 (P2_2v3_4). El área (5), igual: P2_5, P2_3_5, P2_2_5 y P2_2v3_5.
# Con --conjunto <nombre> <código>..., simula esos códigos tal cual (P1_2, P2_3_4…) en un PDF
# docs/simulaciones/<nombre>.pdf (para pruebas sueltas).
# Ejemplo: tools/simulations/simular.sh 1 3        tools/simulations/simular.sh --todo
set -euo pipefail
cd "$(dirname "$0")/../.."
filter=()
joint=""
all=""
while [[ "${1:-}" == --* ]]; do
  case "$1" in
    --elemento) filter=(--elemento "$2"); shift 2 ;;
    --conjunto) joint="$2"; shift 2 ;;
    --todo) all="1"; shift ;;
    *) echo "Opción desconocida: $1"; exit 1 ;;
  esac
done
if [[ -n "$all" ]]; then set -- 1 2 3 4 5 6; fi
[[ $# -gt 0 ]] || { sed -n '2,11p' "$0"; exit 1; }

# Los códigos de cada activa: con la pasiva de su nivel; el cono, sin y con automática.
codes_of() {
  case "$1" in
    1) echo "P1_1" ;;
    4) echo "P2_4 P2_3_4 P2_2_4 P2_2v3_4" ;;
    5) echo "P2_5 P2_3_5 P2_2_5 P2_2v3_5" ;;   # el área, como el cono: manual, sola y con la 3 o la 2
    2) echo "P1_2 P2_2" ;;   # la activa 2 se aprende antes que la pasiva 2, y se sigue usando con ella
    [2-6]) echo "P2_$1" ;;
    *) echo "Activa desconocida: $1" >&2; exit 1 ;;
  esac
}

sim=composeApp/build/sim
mkdir -p "$sim/antes"
rm -f "$sim"/RUN*
all_codes=()
if [[ -n "$joint" ]]; then
  all_codes=("$@")
else
  for a in "$@"; do for c in $(codes_of "$a"); do all_codes+=("$c"); done; done
fi
for c in "${all_codes[@]}"; do
  [[ -f "$sim/level_$c.csv" ]] && cp "$sim/level_$c.csv" "$sim/antes/"
  touch "$sim/RUN_$c"
done
./gradlew :composeApp:desktopTest --tests 'com.petbattle.SkillMatchupSimulation' --rerun -q
rm -f "$sim"/RUN*   # para que la suite normal no las repita
# El resumen, sin los de mismo elemento (P2_2v3_4: otro formato de CSV).
summary_codes=(); for c in "${all_codes[@]}"; do [[ $c == *v* ]] || summary_codes+=("$c"); done
python3 tools/simulations/resumen.py . "${summary_codes[@]}" --antes "$sim/antes" "${filter[@]}"
if [[ -n "$joint" ]]; then
  python3 tools/simulations/duelos_nivel.py . "docs/simulaciones/$joint.pdf" "${all_codes[@]}"
  echo "PDF en docs/simulaciones/$joint.pdf."
  exit 0
fi
for a in "$@"; do
  # shellcheck disable=SC2046
  python3 tools/simulations/duelos_nivel.py . "docs/simulaciones/duelos-activa-$a.pdf" $(codes_of "$a")
done
echo "PDF regenerados en docs/simulaciones/ (duelos-activa-<n>.pdf)."
