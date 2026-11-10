#!/usr/bin/env bash
set -euo pipefail

################################################################
# Config
################################################################

NAME="${1:-clones}"
NICAD_CONFIG="${2:-0.50}" # 0 is 100% similar, difference threshold.
PROJECT_INPUT="${3:-}"
STAGE="${4:-both}"     		# preprocess or compare or both

RR="$( cd -- "$( dirname -- "${BASH_SOURCE[0]}" )/.." &> /dev/null && pwd )"
NICAD_DIR="${RR}/tools/Nicad"
PROJECTSDIR="${RR}/tools/input.txt"
OUTDIR="${RR}/data/clones/nicad"

TEMPDIR="$OUTDIR/tmp"
OUTPUT="$OUTDIR/$NAME.xml"

################################################################
#	Script
################################################################

if [[ -n "$PROJECT_INPUT" ]]; then
    FOLDERS=("$PROJECT_INPUT")
else
    mapfile -t FOLDERS < "$PROJECTSDIR"
fi

mkdir -p "$OUTDIR" "$TEMPDIR"

for i in "${!FOLDERS[@]}"; do
    if [[ "$STAGE" == "preprocess" || "$STAGE" == "both" ]]; then
        folder="${FOLDERS[$i]}"
        folder_name="$(basename "$folder")"

        nicadclones="$NICAD_DIR/nicadclones/${folder_name}"
        mkdir -p "${nicadclones}"

        # Extract functions
        (cd "${NICAD_DIR}" && ./src/scripts/extract.sh functions java "$folder" "" "")
        mv "${folder}_functions.xml" "${nicadclones}/${folder_name}_functions.xml"

        # Rename
        (cd "${nicadclones}" && "${NICAD_DIR}/src/scripts/rename.sh" functions java "${folder_name}_functions.xml" blind)
    fi

    if [[ "$STAGE" == "compare" || "$STAGE" == "both" ]]; then

        folder="${FOLDERS[$i]}"
        chunk="$TEMPDIR/chunk_$i.xml"
        folder_name="$(basename "$folder")"

        extracted_xml="${NICAD_DIR}/nicadclones/${folder_name}/${folder_name}_functions-blind.xml"

        (cd "${NICAD_DIR}" && ./src/scripts/findclonepairs.sh "$extracted_xml" "$NICAD_CONFIG" 1 5000)
    fi

    if [[ "$STAGE" == "both" ]]; then
        xml="${NICAD_DIR}/nicadclones/${folder_name}/${folder_name}_functions-blind-clones/${folder_name}_functions-blind-clones-${NICAD_CONFIG}.xml"

        # skip first 4 lines and remove last line to remove head
        tail -n +5 "$xml" | head -n -1 > "$chunk"
        rm -rf "${NICAD_DIR}/nicadclones"
        trap 'rm -rf "$TEMPDIR" "${NICAD_DIR}/nicadclones"' EXIT
    fi

done

if [[ "$STAGE" == "both" ]]; then
    {
        echo '<?xml version="1.0" encoding="UTF-8"?>'
        echo '<clones>'
        cat "$TEMPDIR"/chunk_*.xml
        echo '</clones>'
    } > "$OUTPUT"

    rm -rf "$TEMPDIR"
    python3 ${RR}/mod-evaluation/conversion/cnvNICAD.py "$OUTPUT"
    rm "$OUTPUT"
fi

echo "Finished"
