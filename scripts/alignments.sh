#!/bin/bash

#SBATCH --job-name=alignments
#SBATCH --output=logs/alignments_%j.txt
#SBATCH --partition=tue.cpu3.q
#SBATCH --time=10:00:00
#SBATCH --nodes=1
#SBATCH --ntasks-per-node=1
#SBATCH --cpus-per-task=1
#SBATCH --mem-per-cpu=16G

module load Umbrella/2024
module load Python/3.13.1-GCCcore-14.2.0
module load Java/21.0.2

# python -m venv .venv
source .venv/bin/activate
# pip install -r requirements.txt

./mvnw clean package
# 
# python scripts/database/transfer/runtime.py

(
  cd mod-core &&
    java -cp target/core-1.0-SNAPSHOT.jar \
      com.thesis.test.expAlignments
)

python scripts/alignments/analyse.py
python scripts/alignments/plot.py
