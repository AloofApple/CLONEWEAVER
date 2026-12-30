#!/bin/bash

#SBATCH --job-name=comp
#SBATCH --output=logs/comp_%A_%a.txt
#SBATCH --error=logs/comp_error_%A_%a.txt
#SBATCH --partition=tue.cpu3.q
#SBATCH --time=01:00:00
#SBATCH --nodes=1
#SBATCH --ntasks=1
#SBATCH --cpus-per-task=1
#SBATCH --mem=1G
#SBATCH --array=0-9%10
#SBATCH --exclusive

module load Umbrella/2024
module load Java/21.0.2

set -euo pipefail

java -cp mod-benchmark/target/benchmarks.jar \
  com.thesis.benchCW \
  data/input/runtime/input.txt \
  0 \
  0 \
  50 \
  1 \
  3 \
  warmuptreesB4 \
  "$SLURM_ARRAY_TASK_ID" \
  10 \
  comp \
  U
