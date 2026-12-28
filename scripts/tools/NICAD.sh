#!/usr/bin/env bash
set -euo pipefail

################################################################
# CONFIG
################################################################

NAME="${1:-NICADtest}"
CONFIG="${2:-1.00}" # 0 is 100% similar, difference threshold.
INPUT="${3:-data/input/accuracy/test.txt}"
STAGE="${4:-both}" # preprocess compare both
NORM="${5:-blind}" # none blind consistent

ROOT="$(
  cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." \
    &>/dev/null && pwd
)"
DIR_NICAD="${DIR_TOOLS:-${ROOT}/_tools}/Nicad"
FILE_CONV="${ROOT}/scripts/conversion/cnvNICAD.py"
DIR_OUT="${ROOT}/data/output/accuracy"

DIR_TMP="${TMPDIR:-${ROOT}/scratch}/tmp_${NAME}"
DIR_CLONES="${DIR_TMP}/nicadclones"
FILE_OUT="${DIR_OUT}/${NAME}.csv"

if [[ "$STAGE" == "both" ]]; then
  trap 'rm -rf "$DIR_TMP"' EXIT
fi

################################################################
# HELPERS
################################################################

preprocess() {
  cd "$DIR_NICAD"
  ./src/scripts/extract.sh \
    functions java "$folder" "" "" &>/dev/null
  mv "${folder}_functions.xml" \
    "${dirWork}/${name}_functions.xml"

  if [[ "$NORM" != "none" ]]; then
    cd "$dirWork"
    "${DIR_NICAD}/src/scripts/rename.sh" \
      functions java "${name}_functions.xml" "$NORM" &>/dev/null
  fi
}

compare() {
  if [[ "$NORM" == "none" ]]; then
    targetXml="${dirWork}/${name}_functions.xml"
  else
    targetXml="${dirWork}/${name}_functions-${NORM}.xml"
  fi

  cd "$DIR_NICAD"
  ./src/scripts/findclonepairs.sh \
    "$targetXml" "$CONFIG" 1 5000 &>/dev/null
}

################################################################
# SCRIPT
################################################################

if [[ -d "$INPUT" ]]; then
  FOLDERS=("$(realpath "$INPUT")")
else
  FOLDERS=()
  for line in $(cat "$INPUT"); do
    FOLDERS+=("${ROOT}/${line}")
  done
fi

mkdir -p "$DIR_OUT" "$DIR_CLONES"

for i in "${!FOLDERS[@]}"; do
  folder="${FOLDERS[$i]}"
  name="$(basename "$folder")"
  dirWork="${DIR_CLONES}/${i}_${name}"
  mkdir -p "$dirWork"

  echo "Processing: $folder"

  if [[ "$STAGE" != "compare" ]]; then
    preprocess
  fi

  if [[ "$STAGE" != "preprocess" ]]; then
    compare
  fi
done

if [[ "$STAGE" == "both" ]]; then
  python3 "$FILE_CONV" "$DIR_CLONES" "$FILE_OUT" "$CONFIG" "$NORM"
fi

echo "Finished"
