#!/bin/bash

#SBATCH --job-name=codebert
#SBATCH --output=logs/codebert_%j.txt
#SBATCH --partition=tue.gpu2.q
#SBATCH --time=24:00:00
#SBATCH --nodes=1
#SBATCH --ntasks-per-node=1
#SBATCH --cpus-per-task=4
#SBATCH --mem=32G
#SBATCH --gres=gpu:1

set -euo pipefail
export TQDM_DISABLE=1

module load Umbrella/2024
module load Python/3.13.1-GCCcore-14.2.0

python -m venv .venv
source .venv/bin/activate
pip install torch torchvision torchaudio transformers tree-sitter scikit-learn tqdm numpy

cd parser
bash build.sh
cd ..

mkdir -p saved_models_graphcodebert

python run.py \
  --output_dir=saved_models_graphcodebert \
  --config_name=microsoft/graphcodebert-base \
  --model_name_or_path=microsoft/graphcodebert-base \
  --tokenizer_name=microsoft/graphcodebert-base \
  --do_train \
  --train_data_file=dataset/train.txt \
  --eval_data_file=dataset/valid.txt \
  --test_data_file=dataset/test.txt \
  --epoch 1 \
  --code_length 512 \
  --data_flow_length 128 \
  --train_batch_size 16 \
  --eval_batch_size 32 \
  --learning_rate 2e-5 \
  --max_grad_norm 1.0 \
  --evaluate_during_training \
  --seed 123456 2>&1 | tee saved_models_graphcodebert/train.log

python run.py \
  --output_dir=saved_models_graphcodebert \
  --config_name=microsoft/graphcodebert-base \
  --model_name_or_path=microsoft/graphcodebert-base \
  --tokenizer_name=microsoft/graphcodebert-base \
  --do_eval \
  --do_test \
  --train_data_file=dataset/train.txt \
  --eval_data_file=dataset/valid.txt \
  --test_data_file=dataset/test.txt \
  --epoch 1 \
  --code_length 512 \
  --data_flow_length 128 \
  --train_batch_size 16 \
  --eval_batch_size 32 \
  --learning_rate 2e-5 \
  --max_grad_norm 1.0 \
  --evaluate_during_training \
  --seed 123456 2>&1 | tee saved_models_graphcodebert/test.log

mkdir -p saved_models_codebert

python run.py \
  --output_dir=saved_models_codebert \
  --config_name=microsoft/codebert-base \
  --model_name_or_path=microsoft/codebert-base \
  --tokenizer_name=microsoft/codebert-base \
  --do_train \
  --train_data_file=dataset/train.txt \
  --eval_data_file=dataset/valid.txt \
  --test_data_file=dataset/test.txt \
  --epochs 1 \
  --code_length 512 \
  --data_flow_length 0 \
  --train_batch_size 16 \
  --eval_batch_size 32 \
  --learning_rate 2e-5 \
  --max_grad_norm 1.0 \
  --evaluate_during_training \
  --seed 123456 2>&1 | tee saved_models_codebert/train.log

python run.py \
  --output_dir=saved_models_codebert \
  --config_name=microsoft/codebert-base \
  --model_name_or_path=microsoft/codebert-base \
  --tokenizer_name=microsoft/codebert-base \
  --do_eval \
  --do_test \
  --train_data_file=dataset/train.txt \
  --eval_data_file=dataset/valid.txt \
  --test_data_file=dataset/test.txt \
  --epoch 1 \
  --code_length 512 \
  --data_flow_length 0 \
  --train_batch_size 16 \
  --eval_batch_size 32 \
  --learning_rate 2e-5 \
  --max_grad_norm 1.0 \
  --evaluate_during_training \
  --seed 123456 2>&1 | tee saved_models_codebert/test.log

mkdir -p saved_models_unixcoder

python runUnix.py \
  --output_dir saved_models_unixcoder \
  --model_name_or_path microsoft/unixcoder-base \
  --do_train \
  --train_data_file dataset/train.txt \
  --eval_data_file dataset/valid.txt \
  --num_train_epochs 1 \
  --block_size 512 \
  --train_batch_size 16 \
  --eval_batch_size 32 \
  --learning_rate 5e-5 \
  --max_grad_norm 1.0 \
  --seed 123456 2>&1 | tee saved_models_unixcoder/train.log

python runUnix.py \
  --output_dir saved_models_unixcoder \
  --model_name_or_path microsoft/unixcoder-base \
  --do_test \
  --test_data_file dataset/test.txt \
  --num_train_epochs 1 \
  --block_size 512 \
  --train_batch_size 16 \
  --eval_batch_size 32 \
  --learning_rate 5e-5 \
  --max_grad_norm 1.0 \
  --seed 123456 2>&1 | tee saved_models_unixcoder/test.log
