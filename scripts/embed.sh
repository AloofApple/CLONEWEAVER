#!/bin/bash

#SBATCH --job-name=embed
#SBATCH --output=logs/embed_%j.txt
#SBATCH --partition=tue.gpu2.q
#SBATCH --time=20:00:00
#SBATCH --nodes=1
#SBATCH --ntasks-per-node=1
#SBATCH --cpus-per-task=1
#SBATCH --mem=16G
#SBATCH --gres=gpu:1

module load Umbrella/2024
module load Python/3.13.1-GCCcore-14.2.0

ENV_FILE="$(cd "$(dirname "$0")/.." && pwd)/.env"
if [ -f "$ENV_FILE" ]; then
  set -a
  source "$ENV_FILE"
  set +a
fi
export HF_TOKEN

# python -m venv .venv
source .venv/bin/activate
# pip install -r requirements.txt

# python scripts/database/embeddings/jina.py
# python scripts/database/embeddings/codesage.py
# python scripts/database/embeddings/coderankembed.py

# python scripts/database/embeddings/plot.py
