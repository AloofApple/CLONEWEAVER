#!/usr/bin/env bash
set -euo pipefail

################################################################
# CONFIG
################################################################

EXPERIMENT="${1:-test}"
NAME="${2:-test}"
ALGO="${3:-R1}"
THETA="${4:-0.7}"
RIGIDITY="${5:-LCSQ}"
MAXBRANCH="${6:-1}"
MODE="${7:-BOTH}"     # PREPROCESS or COMPARE or BOTH

RR="$( cd -- "$( dirname -- "${BASH_SOURCE[0]}" )/../.." &> /dev/null && pwd )"
PROJECTSDIR="${RR}/data/input/${EXPERIMENT}.txt"
OUTDIR="${RR}/data/output/${EXPERIMENT}/cloneweaver_${ALGO}"

TEMPDIR="$OUTDIR/tmp"
OUTPUT="$OUTDIR/$NAME.csv"

JAR="${RR}/mod-core/target/core-1.0-SNAPSHOT.jar"

################################################################
# SCRIPT
################################################################

mapfile -t FOLDERS < "$PROJECTSDIR"
mkdir -p "$OUTDIR" "$TEMPDIR"
trap 'rm -rf "$TEMPDIR"' EXIT

for i in "${!FOLDERS[@]}"; do
  folder="${FOLDERS[$i]}"
  chunk="$TEMPDIR/chunk_$i.csv"

  java -jar "$JAR" \
    -i "$folder" \
    -o "$chunk" \
    -au "$ALGO" \
    -t "$THETA" \
    -a "$MAXBRANCH" \
    -rf "$RIGIDITY" \
    -m "$MODE"
done

# Concatenate all results, keeping the header only once
if [[ "$MODE" == "BOTH" ]]; then
    OUTPUT="$OUTDIR/${NAME}.csv"
    chunks=("$TEMPDIR"/*.csv)
    cat "${chunks[0]}" > "$OUTPUT"

    for f in "${chunks[@]:1}"; do
        tail -n +2 "$f" >> "$OUTPUT"
    done
fi
