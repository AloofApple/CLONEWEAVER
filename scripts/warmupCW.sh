#!/bin/bash

#SBATCH --job-name=warmup
#SBATCH --output=logs/warmup%j.txt
#SBATCH --partition=tue.cpu3.q
#SBATCH --time=24:00:00
#SBATCH --nodes=1
#SBATCH --ntasks=1
#SBATCH --cpus-per-task=1
#SBATCH --mem=4G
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
  0 \
  1 \
  prep \
  U

java -cp mod-benchmark/target/benchmarks.jar \
  com.thesis.benchCW \
  data/input/runtime/input.txt \
  0 \
  0 \
  50 \
  1 \
  3 \
  warmuptreesB4 \
  0 \
  1 \
  comp \
  U
