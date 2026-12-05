#!/usr/bin/env bash
set -euo pipefail

################################################################
# Config
################################################################

NAME="${1:-clones}"
CONFIG="${2:-0.50}" # 0 is 100% similar, difference threshold.
INPUT="${3:-}"
STAGE="${4:-both}" # preprocess or compare or both

ROOT="$(
  cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." \
    &>/dev/null && pwd
)"
DIR_NICAD="${ROOT}/_tools/Nicad"
FILE_CONV="${ROOT}/scripts/conversion/cnvNICAD.py"
DIR_OUT="${ROOT}/data/output/accuracy/nicad"

if [[ -n "${TMPDIR:-}" ]]; then
  DIR_TMP="${TMPDIR}/tmp_${NAME}_$$"
else
  DIR_TMP="${ROOT}/scratch/tmp_${NAME}_$$"
  if [[ "$STAGE" == "both" ]]; then
    trap 'rm -rf "$DIR_TMP"' EXIT
  fi
fi

DIR_NICADCLONES="${DIR_TMP}/nicadclones"
FILE_OUT="${DIR_OUT}/${NAME}.xml"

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
  dirNicadClones="${DIR_NICADCLONES}/${name}"
  chunk="${DIR_TMP}/chunk_${i}.xml"

  echo "Processing: $folder"

  if [[ "$STAGE" == "preprocess" || "$STAGE" == "both" ]]; then
    mkdir -p "$dirNicadClones"

    (
      cd "$DIR_NICAD" &&
        ./src/scripts/extract.sh \
          functions java "$folder" "" ""
    ) &>/dev/null

    mv "${folder}_functions.xml" \
      "${dirNicadClones}/${name}_functions.xml"

    (
      cd "$dirNicadClones" &&
        "${DIR_NICAD}/src/scripts/rename.sh" \
          functions java "${name}_functions.xml" blind
    ) &>/dev/null
  fi

  if [[ "$STAGE" == "compare" || "$STAGE" == "both" ]]; then
    blind_xml="${dirNicadClones}/${name}_functions-blind.xml"

    (
      cd "$DIR_NICAD" &&
        ./src/scripts/findclonepairs.sh \
          "$blind_xml" "$CONFIG" 1 5000
    ) &>/dev/null
  fi

  if [[ "$STAGE" == "both" ]]; then
    dir_xml="${dirNicadClones}/${name}_functions-blind-clones"
    xml="${dir_xml}/${name}_functions-blind-clones"
    xml="${xml}-${CONFIG}.xml"

    # Skip first 4 lines and remove last line
    tail -n +5 "$xml" | head -n -1 >"$chunk"
    rm -rf "$dirNicadClones"
  fi
done

if [[ "$STAGE" == "both" ]]; then
  {
    echo '<?xml version="1.0" encoding="UTF-8"?>'
    echo '<clones>'
    find "$DIR_TMP" -maxdepth 1 -name 'chunk_*.xml' \
      -print0 | sort -zV | xargs -0 cat
    echo '</clones>'
  } >"$FILE_OUT"

  python3 "$FILE_CONV" "$FILE_OUT"
  rm -f "$FILE_OUT"
fi

echo "Finished"
