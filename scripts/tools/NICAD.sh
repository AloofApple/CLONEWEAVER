#!/usr/bin/env bash
set -euo pipefail

################################################################
# CONFIG
################################################################

NAME="${1:-NICADtest}"
CONFIG="${2:-1.00}" # 0 is 100% similar, difference threshold.
INPUT="${3:-data/input/accuracy/test.txt}"
STAGE="${4:-both}" # preprocess compare both

ROOT="$(
  cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." \
    &>/dev/null && pwd
)"
DIR_NICAD="${ROOT}/_tools/Nicad"
FILE_CONV="${ROOT}/scripts/conversion/cnvNICAD.py"
DIR_OUT="${ROOT}/data/output/accuracy"

if [[ -n "${TMPDIR:-}" ]]; then
  DIR_TMP="${TMPDIR}/tmp_${NAME}_$$"
else
  DIR_TMP="${ROOT}/scratch/tmp_${NAME}_$$"
fi

if [[ "$STAGE" == "both" ]]; then
  trap 'rm -rf "$DIR_TMP"' EXIT
fi

DIR_NICADCLONES="${DIR_TMP}/nicadclones"
FILE_OUT="${DIR_OUT}/${NAME}.csv"

################################################################
# Script
################################################################

FOLDERS=()
if [[ -d "$INPUT" ]]; then
  FOLDERS=("$(realpath "$INPUT")")
elif [[ -f "$INPUT" ]]; then
  mapfile -t FOLDERS <"$INPUT"
  for i in "${!FOLDERS[@]}"; do
    FOLDERS[$i]="${ROOT}/${FOLDERS[$i]}"
  done
fi

mkdir -p "$DIR_OUT" "$DIR_NICADCLONES"

for i in "${!FOLDERS[@]}"; do
  folder="${FOLDERS[$i]}"
  name="$(basename "$folder")"
  dirNicadClones="${DIR_NICADCLONES}/${i}_${name}"

  echo "Processing: $folder"

  if [[ "$STAGE" == "preprocess" || "$STAGE" == "both" ]]; then
    mkdir -p "$dirNicadClones"

    pushd "$DIR_NICAD" >/dev/null
    ./src/scripts/extract.sh functions java "$folder" "" "" &>/dev/null
    popd >/dev/null

    mv "${folder}_functions.xml" "${dirNicadClones}/${name}_functions.xml"

    pushd "$dirNicadClones" >/dev/null
    "${DIR_NICAD}/src/scripts/rename.sh" \
      functions java "${name}_functions.xml" blind &>/dev/null
    popd >/dev/null
  fi

  if [[ "$STAGE" == "compare" || "$STAGE" == "both" ]]; then
    blind_xml="${dirNicadClones}/${name}_functions-blind.xml"

    pushd "$DIR_NICAD" >/dev/null
    ./src/scripts/findclonepairs.sh "$blind_xml" "$CONFIG" 1 5000 &>/dev/null
    popd >/dev/null
  fi
done

if [[ "$STAGE" == "both" ]]; then
  python3 "$FILE_CONV" "$DIR_NICADCLONES" "$FILE_OUT" "$CONFIG"
fi

echo "Finished"
