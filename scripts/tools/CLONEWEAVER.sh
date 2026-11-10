#!/usr/bin/env bash
set -euo pipefail


####
####    Config 
####

NAME="${1:-clones}"
ALGO="${2:-Ranked}"
THETA="${3:-0.5}"
RIGIDITY="${4:-LCSubsequence}"  # LCSubsequence LCSubtring NeedleManWunsch NWheursistic
MAXBRANCH="${5:-1}"             
PROJECT_INPUT="${6:-}"
STAGE="${7:-both}"              # preprocess or compare or both

RR="$( cd -- "$( dirname -- "${BASH_SOURCE[0]}" )/.." &> /dev/null && pwd )"
PROJECTSDIR="${RR}/tools/input.txt"
OUTDIR="${RR}/data/clones/cloneweaver_${ALGO}"

TEMPDIR="$OUTDIR/tmp"
OUTPUT="$OUTDIR/$NAME.csv"

# JAR="${RR}/mod-cli/target/cli-1.0-SNAPSHOT.jar"
JAR="${RR}/mod-core/target/core-1.0-SNAPSHOT.jar"

####
####    Script 
####

if [[ -n "$PROJECT_INPUT" ]]; then
    FOLDERS=("$PROJECT_INPUT")
else
    mapfile -t FOLDERS < "$PROJECTSDIR"
fi

mkdir -p "$OUTDIR" "$TEMPDIR"
trap 'rm -rf "$TEMPDIR"' EXIT

# mvn -q package -pl mod-cli -am -DskipTests

PREPROCESS_FLAG="true"
COMPARE_FLAG="true"

if [[ "$STAGE" == "preprocess" ]]; then
    PREPROCESS_FLAG="true"
    COMPARE_FLAG="false"
fi

if [[ "$STAGE" == "compare" ]]; then
    PREPROCESS_FLAG="false"
    COMPARE_FLAG="true"
fi

for i in "${!FOLDERS[@]}"; do 
    folder="${FOLDERS[$i]}" 
    chunk="$TEMPDIR/chunk_$i.csv"

    java -jar "$JAR" \
        -c "$folder" \
        -a "$ALGO" \
        -t "$THETA" \
        -rf "$RIGIDITY" \
        -o "$chunk" \
        -b "$MAXBRANCH" \
        -pp="$PREPROCESS_FLAG" \
        -pc="$COMPARE_FLAG"
done

if [[ "$STAGE" == "both" ]]; then
    # Concatenate all folder results, keeping the header only once
    OUTPUT="$OUTDIR/${NAME}.csv"
    chunks=("$TEMPDIR"/*.csv)
    cat "${chunks[0]}" > "$OUTPUT"

    for f in "${chunks[@]:1}"; do
        tail -n +2 "$f" >> "$OUTPUT"
    done
fi 

echo "Finished"