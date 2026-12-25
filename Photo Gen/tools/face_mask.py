"""Make a mask that locks your head and lets everything else change.

  python tools/face_mask.py photo.jpg mask.png

Black = locked to the original pixels, white = may change. Good for changing clothes.
For a new background use no mask: a locked oval keeps old background around your hair.
"""
import argparse

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageOps


def head_box(bbox):
    """Grow a face box to cover hair, ears and chin."""
    x1, y1, x2, y2 = bbox
    w, h = x2 - x1, y2 - y1
    return x1 - 0.35 * w, y1 - 0.45 * h, x2 + 0.35 * w, y2 + 0.12 * h


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("photo")
    ap.add_argument("mask")
    a = ap.parse_args()

    from insightface.app import FaceAnalysis

    img = ImageOps.exif_transpose(Image.open(a.photo)).convert("RGB")
    app = FaceAnalysis(name="buffalo_l", allowed_modules=["detection"])
    app.prepare(ctx_id=0, det_size=(640, 640))
    faces = app.get(np.array(img)[:, :, ::-1])  # InsightFace wants BGR
    if not faces:
        raise SystemExit("No face found.")
    f = max(faces, key=lambda f: (f.bbox[2] - f.bbox[0]) * (f.bbox[3] - f.bbox[1]))

    mask = Image.new("L", img.size, 255)
    ImageDraw.Draw(mask).ellipse(head_box(f.bbox), fill=0)
    feather = max(2, int((f.bbox[2] - f.bbox[0]) * 0.03))
    mask.filter(ImageFilter.GaussianBlur(feather)).save(a.mask)
    print("saved", a.mask, "- open it next to the photo and check your whole head is black")


if __name__ == "__main__":
    main()
