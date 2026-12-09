#!/usr/bin/env bash
set -euo pipefail

################################################################
# Config
################################################################

NAME="${1:-clones}"
CONFIG="${2:-1}" # 0 is
INPUT="${3:-data/input/accuracy/test.txt}"
STAGE="${4:-both}" # preprocess compare both

ROOT="$(
  cd -- "$(dirname -- "${BASH_SOURCE[0]}")/../.." \
    &>/dev/null && pwd
)"
DIR_SOURCERCC="${ROOT}/_tools/SourcererCC"
DIR_TOKENIZER="${DIR_SOURCERCC}/tokenizers/block-level"
FILE_PROJECTS="${DIR_TOKENIZER}/test-env/projects-list.txt"
DIR_DETECTOR="${DIR_SOURCERCC}/clone-detector"
FILE_CONV="${ROOT}/_tmp/restore-names.py"
DIR_OUT="${ROOT}/data/output/accuracy/"

if [[ -n "${TMPDIR:-}" ]]; then
  DIR_TMP="${TMPDIR}/tmp_${NAME}_$$"
else
  DIR_TMP="${ROOT}/scratch/tmp_${NAME}_$$"
  if [[ "$STAGE" == "both" ]]; then
    trap 'rm -rf "$DIR_TMP"' EXIT
  fi
fi

DIR_SCC_WORK="${DIR_TMP}/sourcerercc"
FILE_OUT="${DIR_OUT}/${NAME}.csv"

################################################################
# Script
################################################################

# Set to Java 8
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

mkdir -p "$DIR_OUT" "$DIR_SCC_WORK"

for i in "${!FOLDERS[@]}"; do
  folder="${FOLDERS[$i]}"
  name="$(basename "$folder")"
  dirSccWork="${DIR_SCC_WORK}/${i}_${name}"
  chunk="${DIR_TMP}/chunk_${i}.csv"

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

    (
      cd "$DIR_TOKENIZER" &&
        python tokenizer.py folderblocks &&
        cat blocks_tokens/* >"${dirSccWork}/blocks.file"
    ) &>/dev/null

    cp "${DIR_TOKENIZER}/file_block_stats/"*.stats "$dirSccWork/"

    rm -rf \
      "${DIR_TOKENIZER}/file_block_stats" \
      "${DIR_TOKENIZER}/bookkeeping_projs" \
      "${DIR_TOKENIZER}/blocks_tokens" \
      "${DIR_TOKENIZER}/logs"
  fi

  if [[ "$STAGE" == "compare" || "$STAGE" == "both" ]]; then
    rm -rf "${DIR_DETECTOR}/input/dataset/"*
    cp "${dirSccWork}/blocks.file" "${DIR_DETECTOR}/input/dataset/"

    (
      cd "$DIR_DETECTOR" &&
        export SCC_THRESHOLD="$CONFIG" &&
        python controller.py 1

      if [[ "$STAGE" == "both" ]]; then
        cat NODE_*/output*/query_* >"${dirSccWork}/results.pairs"
      fi

      rm -rf NODE_* index gtpm scriptinator_metadata.scc
    ) &>/dev/null

    rm -rf "${DIR_DETECTOR}/input/dataset/"*
  fi

  if [[ "$STAGE" == "both" ]]; then
    (
      cd "$dirSccWork" &&
        python3 "$FILE_CONV" "$dirSccWork" &&
        cp clones_with_names.csv "$chunk"
    ) &>/dev/null

    rm -rf "$dirSccWork"
  fi
done

if [[ "$STAGE" == "both" ]]; then
  mapfile -d '' CHUNKS < <(
    find "$DIR_TMP" -maxdepth 1 -name 'chunk_*.csv' -print0 | sort -zV
  )

  if [[ ${#CHUNKS[@]} -gt 0 ]]; then
    cat "${CHUNKS[0]}" >"$FILE_OUT"
    for f in "${CHUNKS[@]:1}"; do
      tail -n +2 "$f" >>"$FILE_OUT"
    done
  fi
fi

echo "Finished"
