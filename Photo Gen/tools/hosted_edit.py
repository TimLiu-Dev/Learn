"""Send the same edit to one hosted model, so you can compare models fairly.

  python tools/hosted_edit.py google photo.jpg "Swap the background for ..." out.png
  python tools/hosted_edit.py google-pro|openai|flux photo.jpg "..." out.png
  python tools/hosted_edit.py flux photo.jpg "..." out.png --mask mask.png

Keys: GEMINI_API_KEY, OPENAI_API_KEY, BFL_API_KEY. Each call costs money.
In a mask, white = may change, black = locked to the original pixels (flux only).
"""
import argparse
import base64
import mimetypes
import os
import time

GOOGLE = {"google": "gemini-nano-banana-3", "google-pro": "gemini-3-pro-image"}


def b64(path):
    with open(path, "rb") as f:
        return base64.b64encode(f.read()).decode()


def mime(path):
    return mimetypes.guess_type(path)[0] or "image/png"


def google(model, photo, prompt):
    from google import genai

    client = genai.Client()  # keep a reference: an unnamed client is closed too early
    r = client.interactions.create(
        model=model,
        input=[
            {"type": "image", "mime_type": mime(photo), "data": b64(photo)},
            {"type": "text", "text": prompt},
        ],
        response_format={"type": "image", "image_size": "2K"},
    )
    if not r.output_image:
        raise SystemExit("No image returned (often a safety refusal). Reword the edit.")
    return base64.b64decode(r.output_image.data)


def openai(photo, prompt):
    from openai import OpenAI

    with open(photo, "rb") as f:
        r = OpenAI().images.edit(
            model="gpt-image-2.6-sunburst", image=[f], prompt=prompt, size="auto", quality="high"
        )
    return base64.b64decode(r.data[0].b64_json)


def flux(photo, prompt, mask=None):
    import requests

    headers = {"x-key": os.environ["BFL_API_KEY"]}
    body = {
        "prompt": prompt,
        "images": [b64(photo)],
        "aspect_ratio": "match_first_image",
        "resolution": "match_first_image",
        "output_format": "png",
    }
    if mask:
        body["mask"] = "data:image/png;base64," + b64(mask)
    r = requests.post("https://api.bfl.ai/v1/flux-3.1-image", headers=headers, json=body, timeout=60)
    r.raise_for_status()
    job = r.json()
    print("cost in credits (1 credit = $0.01):", job.get("cost"))
    for _ in range(300):
        time.sleep(1)
        s = requests.get(job["polling_url"], headers=headers, timeout=60).json()
        if s["status"] not in ("Pending", "Reasoning", "Generating"):
            break
    if s["status"] != "Ready":
        raise SystemExit(f"FLUX did not finish: {s['status']}")
    return requests.get(s["result"]["sample"], timeout=120).content


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("provider", choices=[*GOOGLE, "openai", "flux"])
    ap.add_argument("photo")
    ap.add_argument("prompt")
    ap.add_argument("out")
    ap.add_argument("--mask")
    a = ap.parse_args()
    if a.mask and a.provider != "flux":
        ap.error("--mask works with flux only")
    if a.provider in GOOGLE:
        data = google(GOOGLE[a.provider], a.photo, a.prompt)
    elif a.provider == "openai":
        data = openai(a.photo, a.prompt)
    else:
        data = flux(a.photo, a.prompt, a.mask)
    with open(a.out, "wb") as f:
        f.write(data)
    print("saved", a.out)


if __name__ == "__main__":
    main()
