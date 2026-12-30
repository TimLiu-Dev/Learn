#!/usr/bin/env bash
# Collects your gateway and the files of this lesson in a new folder with the layout of a real repository.
#   bash practice/48-release/make_repo.sh ~/gateway
set -euo pipefail
HERE=$(cd "$(dirname "$0")" && pwd)
TO=$1
[ ! -e "$TO" ] || { echo "$TO exists already"; exit 1; }
mkdir -p "$TO/.github/workflows"
cp "$HERE"/../45-gateway/{gateway,fake_upstream,test_gateway,new_key}.py "$HERE"/../45-gateway/{requirements.txt,config.toml} "$TO"
cp -R "$HERE"/{gate.py,test_gate.py,release.json,prompts,results,Dockerfile,requirements-image.in,requirements-image.txt} "$TO"
cp "$HERE/dockerignore" "$TO/.dockerignore"
cp "$HERE/workflow/release.yml" "$TO/.github/workflows/"
printf '__pycache__/\n.venv/\n.env\n*.safetensors\n*.gguf\n' > "$TO/.gitignore"
echo "Ready: $TO"
