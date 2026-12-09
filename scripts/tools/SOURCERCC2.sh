#!/usr/bin/env bash
set -euo pipefail

################################################################
# Config
################################################################

NAME="${1:-SCtest}"
THETA="${2:-0}"
INPUT="${3:-data/input/accuracy/test.txt}"
STAGE="${4:-both}"     # preprocess compare both
METRIC="${5:-overlap}" # overlap jaccard

ROOT="$(
  cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." \
    &>/dev/null && pwd
)"
DIR_SOURCERCC="${ROOT}/_tools/SourcererCC"
DIR_TOKENIZER="${DIR_SOURCERCC}/tokenizers/block-level"
FILE_PROJECTS="${DIR_TOKENIZER}/test-env/projects-list.txt"
DIR_DETECTOR="${DIR_SOURCERCC}/clone-detector"
JAR_FILE="${DIR_DETECTOR}/dist/noindex.CloneDetector.jar"
FILE_CONV="${ROOT}/_tmp/restore-names.py"
DIR_OUT="${ROOT}/data/output/accuracy"

if [[ -n "${TMPDIR:-}" ]]; then
  DIR_TMP="${TMPDIR}/tmp_${NAME}_$$"
else
  DIR_TMP="${ROOT}/scratch/tmp_${NAME}_$$"
fi

if [[ "$STAGE" == "both" ]]; then
  trap 'rm -rf "$DIR_TMP"' EXIT
fi

DIR_SCC_WORK="${DIR_TMP}/sourcerercc"
FILE_OUT="${DIR_OUT}/${NAME}.csv"

################################################################
# Script
################################################################

export JAVA_HOME="${HOME}/Main/Thesis/java8"
export PATH="${JAVA_HOME}/bin:${PATH}"

FOLDERS=()
if [[ -d "$INPUT" ]]; then
  FOLDERS=("$(realpath "$INPUT")")
elif [[ -f "$INPUT" ]]; then
  mapfile -t FOLDERS <"$INPUT"
  for i in "${!FOLDERS[@]}"; do
    FOLDERS[$i]="${ROOT}/${FOLDERS[$i]}"
  done
fi

mkdir -p "$DIR_OUT" "$DIR_SCC_WORK" "${DIR_DETECTOR}/input/dataset"

for i in "${!FOLDERS[@]}"; do
  folder="${FOLDERS[$i]}"
  name="$(basename "$folder")"
  dirSccWork="${DIR_SCC_WORK}/${i}_${name}"

  echo "Processing: $folder"

  if [[ "$STAGE" == "preprocess" || "$STAGE" == "both" ]]; then
    mkdir -p "$dirSccWork"

    rm -rf \
      "${DIR_TOKENIZER}/file_block_stats" \
      "${DIR_TOKENIZER}/bookkeeping_projs" \
      "${DIR_TOKENIZER}/blocks_tokens" \
      "${DIR_TOKENIZER}/logs" \
      "${DIR_TOKENIZER}/blocks.file"

    printf '%s\n' "$folder" >"$FILE_PROJECTS"

    pushd "$DIR_TOKENIZER" >/dev/null
    python tokenizer.py folderblocks &>/dev/null
    cat blocks_tokens/* >"${dirSccWork}/blocks.file"
    mv file_block_stats/*.stats "$dirSccWork/"
    popd >/dev/null
  fi

  if [[ "$STAGE" == "compare" || "$STAGE" == "both" ]]; then
    rm -f "${DIR_DETECTOR}/input/dataset/"*
    ln -sf "${dirSccWork}/blocks.file" "${DIR_DETECTOR}/input/dataset/${name}-clone-INPUT.txt"

    pushd "$DIR_DETECTOR" >/dev/null
    rm -rf outputnew*
    java -XX:+TieredCompilation -XX:TieredStopAtLevel=1 \
      -cp "${JAR_FILE}:lib/*" com.mondego.noindex.CloneDetector "$name" "$THETA" "$METRIC" &>/dev/null

    if [[ "$STAGE" == "both" ]]; then
      mv outputnew*/"${name}clones_NO_FILTER.txt" "${dirSccWork}/results.pairs"
    fi
    rm -rf outputnew*
    popd >/dev/null

    rm -f "${DIR_DETECTOR}/input/dataset/${name}-clone-INPUT.txt"
  fi
done

if [[ "$STAGE" == "both" ]]; then
  python3 "$FILE_CONV" "$DIR_SCC_WORK" "$FILE_OUT"
fi

echo "Finished"
