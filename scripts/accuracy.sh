#!/bin/bash

#SBATCH --job-name=accuracy
#SBATCH --output=_accuracy_%j.txt
#SBATCH --partition=tue.cpu3.q
#SBATCH --time=20:00:00
#SBATCH --nodes=1
#SBATCH --ntasks-per-node=1
#SBATCH --cpus-per-task=2
#SBATCH --mem-per-cpu=16G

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
#     com.thesis.test.expAccuracy O0U1true O0U1false 0 &
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy O2U1true O2U1false 1 &
#   wait
# 
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy O3U1true O3U1false 2 &
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy O4U1true O4U1false 3 &
#   wait
# 
#   java -cp target/core-1.0-SNAPSHOT.jar \
#     com.thesis.test.expAccuracy OMU1true OMU1false 1000000 true
# )

./scripts/tools/NICAD.sh \
  NICADtrue \
  1.00 \
  data/input/accuracy/inputtrue.txt \
  both \
  none &

./scripts/tools/NICAD.sh \
  NICADfalse \
  1.00 \
  data/input/accuracy/inputfalse.txt \
  both \
  none &

wait

./scripts/tools/NICAD.sh \
  NICADBtrue \
  1.00 \
  data/input/accuracy/inputtrue.txt \
  both \
  blind &

./scripts/tools/NICAD.sh \
  NICADBfalse \
  1.00 \
  data/input/accuracy/inputfalse.txt \
  both \
  blind &

wait

./scripts/tools/NICAD.sh \
  NICADCtrue \
  1.00 \
  data/input/accuracy/inputtrue.txt \
  both \
  consistent &

./scripts/tools/NICAD.sh \
  NICADCfalse \
  1.00 \
  data/input/accuracy/inputfalse.txt \
  both \
  consistent &

wait

# ./scripts/tools/SOURCERCC2.sh \
#   SOURCERERCCfalse \
#   0 \
#   data/input/accuracy/inputfalse.txt
#
# ./scripts/tools/SOURCERCC2.sh \
#   SOURCERERCCtrue \
#   0 \
#   data/input/accuracy/inputtrue.txt

# python scripts/accuracy/lg.py

# python scripts/accuracy/eval.py O1U1 O1U1true.csv O1U1false.csv
# python scripts/accuracy/eval.py O2U1 O2U1true.csv O2U1false.csv
# python scripts/accuracy/eval.py O3U1 O3U1true.csv O3U1false.csv
# python scripts/accuracy/eval.py O4U1 O4U1true.csv O4U1false.csv
# python scripts/accuracy/eval.py OMU1 OMU1true.csv OMU1false.csv
# python scripts/accuracy/eval.py NICAD NICADtrue.csv NICADfalse.csv
# python scripts/accuracy/eval.py NICADB NICADBtrue.csv NICADBfalse.csv
# python scripts/accuracy/eval.py NICADC NICADCtrue.csv NICADCfalse.csv
# python scripts/accuracy/eval.py SOURCERERCC SOURCERERCCtrue.csv SOURCERERCCfalse.csv

# python scripts/accuracy/eval.py codebert codebert_true.tsv codebert_false.tsv
# python scripts/accuracy/eval.py graphcodebert graphcodebert_true.tsv graphcodebert_false.tsv
# python scripts/accuracy/eval.py unixcoder unixcoder_true.tsv unixcoder_false.tsv
# 
# python scripts/accuracy/eval.py conscodebert codebert_true.tsv codebert_consfalse.tsv true
# python scripts/accuracy/eval.py consgraphcodebert graphcodebert_true.tsv graphcodebert_consfalse.tsv true 
# python scripts/accuracy/eval.py consunixcoder unixcoder_true.tsv unixcoder_consfalse.tsv true 

# python scripts/accuracy/plot.py pr 0.95 0.9688  \
#   O1U1 O2U1 O3U1 O4U1 OMU1 NICAD NICADB NICADC SOURCERERCC

python scripts/accuracy/plot.py pr_con 0.95 0.9688  \
 O1U1 OMU1 SOURCERERCC codebert graphcodebert unixcoder 