#!/bin/bash

#SBATCH --job-name=accuracy
#SBATCH --output=_accuracy_%j.txt
#SBATCH --partition=tue.cpu3.q
#SBATCH --time=20:00:00
#SBATCH --nodes=1
#SBATCH --ntasks-per-node=1
#SBATCH --cpus-per-task=1
#SBATCH --mem-per-cpu=16G

module load Umbrella/2024
module load Python/3.13.1-GCCcore-14.2.0
module load Java/21.0.2

source .venv/bin/activate
# pip install -r requirements.txt

./mvnw clean package

# python scripts/database/transfer/accuracy.py

(
  cd mod-core &&
    java -cp target/core-1.0-SNAPSHOT.jar \
      com.thesis.test.expAccuracy
)

# python scripts/accuracy/lg.py

# scripts/tools/CLONEWEAVER.sh accuracy unranked U1 0.0
