"""Crop and export finished photos at the right size for each site.

  python tools/export_photos.py linkedin final/headshot.png --focus 0.5 0.4
  python tools/export_photos.py tinder final/*.png

--focus is the point to keep centred, as fractions of width and height (0 0 = top left).
"""
import argparse
from pathlib import Path

from PIL import Image, ImageOps

# LinkedIn: 400x400 up to 7680x4320, PNG or JPG, 8 MB max (LinkedIn Help a549049).
# Tinder publishes no size. 4:5 portrait survives its taller-than-wide card crop.
SPECS = {"linkedin": (1600, 1600), "tinder": (1440, 1800)}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("site", choices=SPECS)
    ap.add_argument("photos", nargs="+", type=Path)
    ap.add_argument("--focus", type=float, nargs=2, default=(0.5, 0.4))
    ap.add_argument("--out", type=Path, default=Path("final/upload"))
    a = ap.parse_args()
    a.out.mkdir(parents=True, exist_ok=True)
    w, h = SPECS[a.site]
    for p in a.photos:
        img = ImageOps.exif_transpose(Image.open(p)).convert("RGB")
        scale = max(w / img.width, h / img.height)
        if scale > 1:
            print(f"  warning: {p.name} is being enlarged {scale:.1f}x; upscale it first (Lesson 13)")
        img = ImageOps.fit(img, (w, h), Image.Resampling.LANCZOS, centering=tuple(a.focus))
        dest = a.out / f"{a.site}_{p.stem}.jpg"
        img.save(dest, quality=92, subsampling=0)
        print(dest, img.size, f"{dest.stat().st_size / 1e6:.1f} MB")


if __name__ == "__main__":
    main()
