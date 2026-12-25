"""Rank generated photos by how much they look like the real you.

The pass mark is not a magic number: it comes from how much your own real photos
resemble each other. Use 8+ real photos, taken recently.

  python tools/rank_likeness.py datasets/me_raw outputs/linkedin

InsightFace's pretrained models are licensed for non-commercial research only.
"""
import argparse
from pathlib import Path

import numpy as np

EXTS = {".png", ".jpg", ".jpeg", ".webp"}


def pass_mark(real):
    """10th percentile of each real photo's similarity to the average of the others."""
    scores = []
    for i in range(len(real)):
        rest = np.delete(real, i, axis=0).mean(axis=0)
        scores.append(float(real[i] @ (rest / np.linalg.norm(rest))))
    return float(np.percentile(scores, 10)), scores


def load(app, folder):
    import cv2

    names, vecs = [], []
    for p in sorted(Path(folder).iterdir()):
        if p.suffix.lower() not in EXTS:
            continue
        faces = app.get(cv2.imread(str(p)))
        if not faces:
            print("  no face found:", p.name)
            continue
        # biggest face, in case someone is in the background
        f = max(faces, key=lambda f: (f.bbox[2] - f.bbox[0]) * (f.bbox[3] - f.bbox[1]))
        names.append(p.name)
        vecs.append(f.normed_embedding)
    return names, np.array(vecs)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("real")
    ap.add_argument("candidates")
    a = ap.parse_args()

    from insightface.app import FaceAnalysis

    app = FaceAnalysis(name="buffalo_l")
    app.prepare(ctx_id=0, det_size=(640, 640))

    _, real = load(app, a.real)
    if len(real) < 5:
        raise SystemExit("Need at least 5 real photos with a visible face (8+ is better).")
    mark, scores = pass_mark(real)
    print(f"your real photos score {min(scores):.2f} to {max(scores):.2f}; pass mark {mark:.2f}\n")

    centre = real.mean(axis=0)
    centre /= np.linalg.norm(centre)
    names, vecs = load(app, a.candidates)
    for score, name in sorted(((float(v @ centre), n) for v, n in zip(vecs, names)), reverse=True):
        print(f"{'PASS' if score >= mark else 'drop'}  {score:.2f}  {name}")
    print("\nA pass means 'worth showing a friend', not 'finished'.")


if __name__ == "__main__":
    main()
