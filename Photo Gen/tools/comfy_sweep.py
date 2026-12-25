"""Run one ComfyUI workflow over many seeds (and LoRA strengths).

In ComfyUI: File > Export Workflow (API), then
  python tools/comfy_sweep.py workflow_api.json outputs/linkedin --seeds 101 202 303 404 --strengths 0.7 0.9
"""
import argparse
import copy
import json
import urllib.parse
import urllib.request
import uuid
from pathlib import Path

import websocket  # pip install websocket-client


def set_seed(graph, seed):
    n = 0
    for node in graph.values():
        for key in ("seed", "noise_seed"):  # KSampler / RandomNoise
            if isinstance(node["inputs"].get(key), int) and (
                "Sampler" in node["class_type"] or node["class_type"] == "RandomNoise"
            ):
                node["inputs"][key] = seed
                n += 1
    if not n:
        raise SystemExit("No sampler seed found in the workflow.")


def set_strength(graph, strength):
    loras = [n for n in graph.values() if n["class_type"] in ("LoraLoader", "LoraLoaderModelOnly")]
    if len(loras) != 1:
        raise SystemExit(f"--strengths needs exactly one LoRA node, found {len(loras)}.")
    loras[0]["inputs"]["strength_model"] = strength


def run(server, ws, client, graph):
    body = json.dumps({"prompt": graph, "client_id": client}).encode()
    req = urllib.request.Request(f"http://{server}/prompt", body, {"Content-Type": "application/json"})
    pid = json.load(urllib.request.urlopen(req))["prompt_id"]
    while True:
        raw = ws.recv()
        if not isinstance(raw, str):
            continue  # binary frames are live previews
        msg = json.loads(raw)
        data = msg.get("data", {})
        if data.get("prompt_id") != pid:
            continue
        if msg["type"] in ("execution_error", "execution_interrupted"):
            raise SystemExit(f"ComfyUI stopped: {data.get('exception_message', msg['type'])}")
        if msg["type"] == "executing" and data["node"] is None:
            break
    return json.load(urllib.request.urlopen(f"http://{server}/history/{pid}"))[pid]["outputs"]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("workflow")
    ap.add_argument("out", type=Path)
    ap.add_argument("--seeds", type=int, nargs="+", default=[101, 202, 303, 404])
    ap.add_argument("--strengths", type=float, nargs="+")
    ap.add_argument("--server", default="127.0.0.1:8188", help="Comfy Desktop may use another port")
    a = ap.parse_args()
    a.out.mkdir(parents=True, exist_ok=True)
    base = json.loads(Path(a.workflow).read_text())

    client = str(uuid.uuid4())
    ws = websocket.create_connection(f"ws://{a.server}/ws?clientId={client}")
    for seed in a.seeds:
        for strength in a.strengths or [None]:
            graph = copy.deepcopy(base)
            set_seed(graph, seed)
            if strength is not None:
                set_strength(graph, strength)
            tag = f"s{seed}" + (f"_w{strength}" if strength is not None else "")
            i = 0
            for node in run(a.server, ws, client, graph).values():
                for img in node.get("images", []):
                    if img["type"] != "output":
                        continue  # skip temporary previews
                    data = urllib.request.urlopen(f"http://{a.server}/view?" + urllib.parse.urlencode(img)).read()
                    (a.out / f"{tag}_{i}.png").write_bytes(data)
                    i += 1
            print(tag, "->", i, "image(s)")
    ws.close()


if __name__ == "__main__":
    main()
