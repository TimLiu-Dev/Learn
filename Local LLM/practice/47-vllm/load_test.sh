#!/usr/bin/env bash
# The same load test for the dry run on your Mac and for the rented GPU.
#   MODEL=fake-model TOKENIZER=Qwen/Qwen3-8B RATES=1,2,4,6,8 bash practice/47-vllm/load_test.sh http://localhost:8000 dry.json
set -euo pipefail
TARGET=$1 REPORT=$2
RATES=${RATES:-1,2,4,8,16,24}   # requests per second
SECONDS_EACH=${SECONDS_EACH:-45}
MODEL=${MODEL:-Qwen/Qwen3-8B-FP8}
guidellm run \
  --backend "kind=openai_http,target=$TARGET,model=$MODEL" \
  --profile kind=poisson,rate=1 --override profile.rate "$RATES" \
  --constraint "kind=max_duration,seconds=$SECONDS_EACH" \
  --data "kind=synthetic_text,prompt_tokens=${PROMPT:-512},output_tokens=${OUTPUT:-128}" \
  --tokenizer "kind=huggingface_auto,model=${TOKENIZER:-$MODEL}" \
  --output kind=console --output "kind=json,path=$REPORT" \
  --disable-console-interactive
