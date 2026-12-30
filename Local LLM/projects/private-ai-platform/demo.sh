#!/usr/bin/env bash
# The complete platform with a fake model server, in the folder demo/. No GPU, no model.   bash demo.sh
set -euo pipefail
cd "$(dirname "$0")"
rm -rf demo && mkdir demo && cp -R documents demo/
python -m private_ai --config demo/platform.toml init --model-url http://127.0.0.1:8500/v1 --model fake --fake-embeddings
set -a; source demo/.env; set +a
trap 'kill $(jobs -p) 2>/dev/null' EXIT
python -m private_ai fake-model --port 8500 &
sleep 1
python -m private_ai --config demo/platform.toml web &
python -m private_ai --config demo/platform.toml worker &
wait
