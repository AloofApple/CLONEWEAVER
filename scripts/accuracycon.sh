#!/bin/bash

#SBATCH --job-name=accuracycon
#SBATCH --output=_accuracycon_%j.txt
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

# python scripts/database/transfer/accuracycon.py

(
  cd mod-core

  java -cp target/core-1.0-SNAPSHOT.jar \
    com.thesis.test.expAccuracyCon conO0U1false 0 &
  java -cp target/core-1.0-SNAPSHOT.jar \
    com.thesis.test.expAccuracyCon conO1U1false 1 &
  java -cp target/core-1.0-SNAPSHOT.jar \
    com.thesis.test.expAccuracyCon conO2U1false 2 &
  java -cp target/core-1.0-SNAPSHOT.jar \
    com.thesis.test.expAccuracyCon conO3U1false 3 &
  java -cp target/core-1.0-SNAPSHOT.jar \
    com.thesis.test.expAccuracyCon conOMU1false 1000000 true &
  wait
)

# ./scripts/tools/NICAD.sh \
#   conNICADfalse \
#   1.00 \
#   data/input/accuracy/inputconsfalse.txt \
#   both \
#   none
#
# ./scripts/tools/NICAD.sh \
#   conNICADBfalse \
#   1.00 \
#   data/input/accuracy/inputconsfalse.txt \
#   both \
#   blind
#
# ./scripts/tools/NICAD.sh \
#   conNICADCfalse \
#   1.00 \
#   data/input/accuracy/inputconsfalse.txt \
#   both \
#   consistent

# ./scripts/tools/SOURCERCC2.sh \
#   conSOURCERERCCfalse \
#   0 \
#   data/input/accuracy/inputconsfalse.txt

# python scripts/accuracy/lg.py

python scripts/accuracy/eval.py conO0U1 O0U1true.csv conO0U1false.csv true
python scripts/accuracy/eval.py conO1U1 O1U1true.csv conO1U1false.csv true
python scripts/accuracy/eval.py conO2U1 O2U1true.csv conO2U1false.csv true
python scripts/accuracy/eval.py conO3U1 O3U1true.csv conO3U1false.csv true
python scripts/accuracy/eval.py conOMU1 OMU1true.csv conOMU1false.csv true
# python scripts/accuracy/eval.py conNICAD NICADtrue.csv conNICADfalse.csv true
# python scripts/accuracy/eval.py conNICADB NICADBtrue.csv conNICADBfalse.csv true
# python scripts/accuracy/eval.py conNICADC NICADCtrue.csv conNICADCfalse.csv true
# python scripts/accuracy/eval.py conSOURCERERCC SOURCERERCCtrue.csv conSOURCERERCCfalse.csv true

# python scripts/accuracy/eval.py conscodebert codebert_true.tsv codebert_consfalse.tsv true
# python scripts/accuracy/eval.py consgraphcodebert graphcodebert_true.tsv graphcodebert_consfalse.tsv true
# python scripts/accuracy/eval.py consunixcoder unixcoder_true.tsv unixcoder_consfalse.tsv true

# python scripts/accuracy/plot.py pr_con 0.0 0.50 \
#   conO0U1 conO1U1 conO2U1 conO3U1 conOMU1 

python scripts/accuracy/plot.py pr_con 0.0 0.50 \
  
  
python scripts/accuracy/plot.py pr_con 0.0 0.50 \
 conO0U1 conO1U1 conO2U1 conO3U1 conOMU1 conNICAD conNICADB conNICADC conSOURCERERCC conscodebert consgraphcodebert consunixcoder
