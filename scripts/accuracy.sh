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

./mvnw clean package

python scripts/database/transfer/accuracy.py

time (
  cd mod-core &&
    java -cp target/core-1.0-SNAPSHOT.jar \
      com.thesis.test.expAccuracy
)

# ./scripts/tools/NICAD.sh \
#   NICADtrue \
#   1.00 \
#   data/input/accuracy/inputtrue.txt &
#
# ./scripts/tools/NICAD.sh \
#   NICADfalse \
#   1.00 \
#   data/input/accuracy/inputfalse.txt &
#
# wait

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

# python scripts/accuracy/eval.py WU1
python scripts/accuracy/eval.py U1
# python scripts/accuracy/eval.py NICAD
# python scripts/accuracy/eval.py SOURCERCC

python scripts/accuracy/plot.py 0.90 U1 NICAD SOURCERERCC
