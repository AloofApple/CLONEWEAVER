#!/usr/bin/env bash
set -euo pipefail

if [[ -f ".env" ]]; then
    set -a
    source ".env"
    set +a
fi

####
####    Config
####

NAME="${1:-clones}"
TH="${2:-5}"           # 0 is 0% similar 1 2 3 4 5 6 7 8 9
PROJECT_INPUT="${3:-}"
STAGE="${4:-both}"      # preproces or compare or both

RR="$( cd -- "$( dirname -- "${BASH_SOURCE[0]}" )/.." &> /dev/null && pwd )"
SOURCERCC_DIR="$RR/tools/SourcererCC"
PROJECTSDIR="$RR/tools/input.txt"
OUTDIR="$RR/data/clones/sourcerercc"

TOKENIZER_DIR="$SOURCERCC_DIR/tokenizers/block-level"
SOURCERCC_PROJECTSFILE="$TOKENIZER_DIR/test-env/projects-list.txt"
DETECTOR_DIR="$SOURCERCC_DIR/clone-detector"
POSTPROCESSOR="$RR/_tmp/restore-names.py"

TEMPDIR="$OUTDIR/tmp"
OUTPUT="$OUTDIR/$NAME.csv"

####
####    Script
####

if [[ -n "$PROJECT_INPUT" ]]; then
    FOLDERS=("$PROJECT_INPUT")
else
    mapfile -t FOLDERS < "$PROJECTSDIR"
fi

# Set to Java 8
export JAVA_HOME="$HOME/Main/Thesis/java8"
export PATH="$JAVA_HOME/bin:$PATH"

mkdir -p "$OUTDIR" "$TEMPDIR"

for i in "${!FOLDERS[@]}"; do
    folder="${FOLDERS[$i]}"
    chunk="$TEMPDIR/chunk_$i.csv"

    if [[ "$STAGE" == "preprocess" || "$STAGE" == "both" ]]; then
        rm -rf \
            "$TOKENIZER_DIR/file_block_stats" \
            "$TOKENIZER_DIR/bookkeeping_projs" \
            "$TOKENIZER_DIR/blocks_tokens" \
            "$TOKENIZER_DIR/logs"

        # write folder into sourcerCC project dir
        printf '%s\n' "$folder" > "$SOURCERCC_PROJECTSFILE"

        # tokenize first
        (cd "$TOKENIZER_DIR"

            python tokenizer.py folderblocks
            cat blocks_tokens/* > blocks.file
        )

    fi

    if [[ "$STAGE" == "compare" || "$STAGE" == "both" ]]; then

        # receive input
        (cd "$TOKENIZER_DIR"
            cp blocks.file "$DETECTOR_DIR/input/dataset/"
        )

        # match detection
        (cd "$DETECTOR_DIR"

            export SCC_THRESHOLD="$TH"
            python controller.py
            if [[ "$STAGE" == "both" ]]; then
                cat NODE_*/output*/query_* > results.pairs
            fi
            rm -rf NODE_* index gtpm scriptinator_metadata.scc
        )
    fi

    if [[ "$STAGE" == "both" ]]; then

        # convert
        TEMPDIR2="$TEMPDIR/tmp"
        mkdir -p "$TEMPDIR2"

        cp "$TOKENIZER_DIR/file_block_stats/"*.stats "$TEMPDIR2/"
        cp "$DETECTOR_DIR/results.pairs" "$TEMPDIR2/"


        (cd "$TEMPDIR2"

            python3 "$POSTPROCESSOR" "$TEMPDIR2"
            cp clones_with_names.csv "$chunk"
        )

        rm -rf "$TEMPDIR2"
    fi

    rm -f "$DETECTOR_DIR/results.pairs"

done

trap 'rm -rf "$TEMPDIR"' EXIT

if [[ "$STAGE" == "both" ]]; then
    # Concat all results
    RESULT="${OUTDIR}/${NAME}.csv"
    chunks=("$TEMPDIR"/*.csv)
    cat "${chunks[0]}" > "$RESULT"

    for f in "${chunks[@]:1}"; do
        tail -n +2 "$f" >> "$RESULT"
    done

    rm -rf "$TOKENIZER_DIR/blocks.file"
fi

rm -rf "$TEMPDIR"
rm -rf \
    "$TOKENIZER_DIR/file_block_stats" \
    "$TOKENIZER_DIR/bookkeeping_projs" \
    "$TOKENIZER_DIR/blocks_tokens" \
    "$TOKENIZER_DIR/logs"

echo "Finished"
