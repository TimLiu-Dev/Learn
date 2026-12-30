#!/usr/bin/env bash
# Run this on the RENTED machine, inside tmux:   bash on_the_gpu.sh
# It installs vLLM, starts the server, runs the load test and saves everything in results/.
# Copy this file and load_test.sh to the machine first. Every minute costs money, so read it at home.
set -euo pipefail
MODEL=${MODEL:-Qwen/Qwen3-8B-FP8}
MAX_MINUTES=${MAX_MINUTES:-90}
# The command that stops the machine from inside. On Runpod:  STOP='runpodctl pod stop $RUNPOD_POD_ID'
STOP=${STOP:-echo TIME IS OVER, STOP THE MACHINE NOW}

# 1. The guard. It works even if the rest of this script fails, or if your laptop loses the connection.
nohup bash -c "sleep $((MAX_MINUTES * 60)); $STOP" > guard.log 2>&1 &
echo "The guard runs: $STOP in $MAX_MINUTES minutes."

# 2. Two separate environments, so that the packages cannot disturb each other.
if [ ! -d venv-vllm ]; then
  python3 -m venv venv-vllm && venv-vllm/bin/pip install -q "vllm==${VLLM_VERSION:-0.36.0}"
  python3 -m venv venv-load && venv-load/bin/pip install -q "guidellm==0.9.0"
fi
nvidia-smi --query-gpu=name,memory.total,driver_version --format=csv

# 3. The server listens only on this machine. You reach it from home through SSH.
venv-vllm/bin/vllm serve "$MODEL" --host 127.0.0.1 --port 8000 \
  --max-model-len 8192 --max-num-seqs "${MAX_SEQS:-64}" ${EXTRA:-} > vllm.log 2>&1 &
SERVER=$!
trap 'kill $SERVER 2>/dev/null || true' EXIT
until curl -sf -o /dev/null http://127.0.0.1:8000/health; do
  kill -0 "$SERVER" 2>/dev/null || { tail -30 vllm.log; echo "vLLM stopped. Read the lines above."; exit 1; }
  sleep "${POLL:-5}"
done
grep -E "GPU KV cache size|Maximum concurrency" vllm.log || true

# 4. The load test, then the numbers of the server itself.
mkdir -p results
PATH="$PWD/venv-load/bin:$PATH" MODEL="$MODEL" bash load_test.sh http://127.0.0.1:8000 "results/${NAME:-first}.json"
curl -s http://127.0.0.1:8000/metrics > "results/${NAME:-first}-metrics.txt"
cp vllm.log "results/${NAME:-first}-vllm.log"
echo "Finished. Copy results/ to your Mac, then DELETE the machine."
