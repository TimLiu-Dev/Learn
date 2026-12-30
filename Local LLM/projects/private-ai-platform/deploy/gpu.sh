#!/usr/bin/env bash
# Run this on the RENTED machine, inside tmux:   STOP='...' bash gpu.sh
# It starts vLLM for the platform, only for programs on this machine. Your Mac comes in through SSH.
set -euo pipefail
MODEL=${MODEL:-Qwen/Qwen3-8B-FP8}
MAX_MINUTES=${MAX_MINUTES:-110}
STOP=${STOP:?Set the command that stops this machine. Runpod: see Lesson 47}

nohup bash -c "sleep $((MAX_MINUTES * 60)); $STOP" > guard.log 2>&1 &   # the guard works even if you lose the connection
echo "The guard stops this machine in $MAX_MINUTES minutes. Stopped is not deleted: delete it yourself."

[ -d venv-vllm ] || { python3 -m venv venv-vllm && venv-vllm/bin/pip install -q "vllm==${VLLM_VERSION:-0.36.0}"; }
# Compared with Lesson 47: a longer context for the team, and two parsers. Without a tool parser, vLLM refuses the requests of the workers.
exec venv-vllm/bin/vllm serve "$MODEL" --host 127.0.0.1 --port 8000 --max-model-len 32768 --max-num-seqs "${MAX_SEQS:-32}" \
  --enable-auto-tool-choice --tool-call-parser hermes --reasoning-parser qwen3
