#!/bin/bash

#SBATCH --job-name=train
#SBATCH --output=logs/train_%j.txt
#SBATCH --partition=tue.cpu3.q
#SBATCH --time=10:00:00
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

(
  cd mod-core &&
    java -cp target/core-1.0-SNAPSHOT.jar \
      com.thesis.test.expTrain U1traintrue U1trainfalse train.txt &

  cd mod-core &&
    java -cp target/core-1.0-SNAPSHOT.jar \
      com.thesis.test.expTrain U1validtrue U1validfalse valid.txt &

  wait
)

python scripts/accuracy/lg1.py \
  DiffW1_coeffs.csv \
  U1trainfalse.csv U1traintrue.csv \
  U1validfalse.csv U1validtrue.csv

# python scripts/accuracy/conv1.py \
#   U1traintrue.csv \
#   DiffW1_coeffs.csv \
#   WU1traintrue.csv
#
# python scripts/accuracy/conv1.py \
#   U1trainfalse.csv \
#   DiffW1_coeffs.csv \
#   WU1trainfalse.csv

python scripts/accuracy/conv1.py \
  OMU1false.csv \
  DiffW1_coeffs.csv \
  WOMU1false.csv

python scripts/accuracy/conv1.py \
  OMU1true.csv \
  DiffW1_coeffs.csv \
  WOMU1true.csv

python scripts/accuracy/conv1.py \
  conOMU1false.csv \
  DiffW1_coeffs.csv \
  conWOMU1false.csv

python scripts/accuracy/eval.py WOMU1 WOMU1true.csv WOMU1false.csv
python scripts/accuracy/eval.py conWOMU1 WOMU1true.csv conWOMU1false.csv true

python scripts/accuracy/plot.py pr 0.80 0.9688 \
  WOMU1

python scripts/accuracy/plot.py pr_con 0.0 0.50 \
  conWOMU1

# .
