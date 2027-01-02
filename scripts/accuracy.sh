#!/bin/bash

#SBATCH --job-name=accuracy
#SBATCH --output=logs/accuracy_%j.txt
#SBATCH --partition=tue.cpu3.q
#SBATCH --time=20:00:00
#SBATCH --nodes=1
#SBATCH --ntasks-per-node=1
#SBATCH --cpus-per-task=5
#SBATCH --mem-per-cpu=8G

module load Umbrella/2024
module load Python/3.13.1-GCCcore-14.2.0
module load Java/21.0.2

source .venv/bin/activate
# pip install -r requirements.txt

# ./mvnw clean package

# python scripts/database/transfer/accuracy.py

# (
#   cd mod-core
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy O0U1true O0U1false O0R1true O0R1false 0 false &
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy O1U1true O1U1false O1R1true O1R1false 1 false &
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy O2U1true O2U1false O2R1true O2R1false 2 false &
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy O3U1true O3U1false O3R1true O3R1false 3 false &
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy OMU1true OMU1false OMR1true OMR1false MAX true &
#   wait
# )

# ./scripts/tools/NICAD.sh \
#   NICADtrue \
#   1.00 \
#   data/input/accuracy/inputtrue.txt \
#   both \
#   none &
#
# ./scripts/tools/NICAD.sh \
#   NICADfalse \
#   1.00 \
#   data/input/accuracy/inputfalse.txt \
#   both \
#   none &
#
# wait
#
# ./scripts/tools/NICAD.sh \
#   NICADBtrue \
#   1.00 \
#   data/input/accuracy/inputtrue.txt \
#   both \
#   blind &
#
# ./scripts/tools/NICAD.sh \
#   NICADBfalse \
#   1.00 \
#   data/input/accuracy/inputfalse.txt \
#   both \
#   blind &
#
# wait
#
# ./scripts/tools/NICAD.sh \
#   NICADCtrue \
#   1.00 \
#   data/input/accuracy/inputtrue.txt \
#   both \
#   consistent &
#
# ./scripts/tools/NICAD.sh \
#   NICADCfalse \
#   1.00 \
#   data/input/accuracy/inputfalse.txt \
#   both \
#   consistent &
#
# wait

# ./scripts/tools/SOURCERCC.sh \
#   SOURCERERCCfalse \
#   0 \
#   data/input/accuracy/inputfalse.txt \
#   both \
#   noindex \
#   true

# ./scripts/tools/SOURCERCC.sh \
#   SOURCERERCCtrue \
#   0 \
#   data/input/accuracy/inputtrue.txt \
#   both \
#   noindex \
#   false
#

# ./scripts/tools/TAMER.sh \
#   TAMERfalse \
#   0 \
#   data/input/accuracy/inputfalse.txt
# 
# ./scripts/tools/TAMER.sh \
#   TAMERtrue \
#   0 \
#   data/input/accuracy/inputtrue.txt

# python scripts/accuracy/lg.py

# python scripts/accuracy/eval.py O0U1 O0U1true.csv O0U1false.csv
# python scripts/accuracy/eval.py O1U1 O1U1true.csv O1U1false.csv
# python scripts/accuracy/eval.py O2U1 O2U1true.csv O2U1false.csv
# python scripts/accuracy/eval.py O3U1 O3U1true.csv O3U1false.csv
# python scripts/accuracy/eval.py OMU1 OMU1true.csv OMU1false.csv
# 
# python scripts/accuracy/eval.py O0R1 O0R1true.csv O0R1false.csv
# python scripts/accuracy/eval.py O1R1 O1R1true.csv O1R1false.csv
# python scripts/accuracy/eval.py O2R1 O2R1true.csv O2R1false.csv
# python scripts/accuracy/eval.py O3R1 O3R1true.csv O3R1false.csv
# python scripts/accuracy/eval.py OMR1 OMR1true.csv OMR1false.csv

# python scripts/accuracy/eval.py NICAD NICADtrue.csv NICADfalse.csv
# python scripts/accuracy/eval.py NICADB NICADBtrue.csv NICADBfalse.csv
# python scripts/accuracy/eval.py NICADC NICADCtrue.csv NICADCfalse.csv
# python scripts/accuracy/eval.py SOURCERERCC SOURCERERCCtrue.csv SOURCERERCCfalse.csv
# python scripts/accuracy/eval.py TAMER TAMERtrue.csv TAMERfalse.csv

# python scripts/accuracy/eval.py codebert codebert_true.tsv codebert_false.tsv
# python scripts/accuracy/eval.py graphcodebert graphcodebert_true.tsv graphcodebert_false.tsv
# python scripts/accuracy/eval.py unixcoder unixcoder_true.tsv unixcoder_false.tsv

python scripts/accuracy/plot.py pr 0.80 0.9688 \
  O0U1 O1U1 O2U1 O3U1 OMU1 \
  O0R1 O1R1 O2R1 O3R1 OMR1

# python scripts/accuracy/plot.py pr 0.80 0.9688 \
#   O0U1 OMU1 WOMU1 SOURCERERCC NICAD NICADC NICADB TAMER codebert graphcodebert unixcoder
