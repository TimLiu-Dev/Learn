"""Turn phone photos (HEIC/JPG/PNG) into upright sRGB PNGs, without cropping.

  python tools/prep_photos.py datasets/me_raw_phone datasets/me_raw --prefix me
"""
import argparse
import io
from pathlib import Path

from PIL import Image, ImageCms, ImageOps
from pillow_heif import register_heif_opener

register_heif_opener()  # lets Pillow open .heic
EXTS = {".heic", ".heif", ".jpg", ".jpeg", ".png", ".webp"}


def to_srgb(img):
    """iPhones save Display P3. Convert it, or skin looks dull/oversaturated elsewhere."""
    icc = img.info.get("icc_profile")
    img = img.convert("RGB")
    if not icc:
        return img
    src = ImageCms.ImageCmsProfile(io.BytesIO(icc))
    return ImageCms.profileToProfile(img, src, ImageCms.createProfile("sRGB"), outputMode="RGB")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("src", type=Path)
    ap.add_argument("out", type=Path)
    ap.add_argument("--prefix", default="me")
    ap.add_argument("--min-side", type=int, default=1024)
    a = ap.parse_args()
    a.out.mkdir(parents=True, exist_ok=True)

    kept, skipped = 0, []
    for p in sorted(a.src.iterdir()):
        if p.name.startswith("."):
            continue
        if p.suffix.lower() not in EXTS:
            skipped.append(f"{p.name}: unsupported type")
            continue
        img = to_srgb(ImageOps.exif_transpose(Image.open(p)))
        if min(img.size) < a.min_side:
            skipped.append(f"{p.name}: too small {img.size}")
            continue
        kept += 1
        img.save(a.out / f"{a.prefix}_{kept:02d}.png")  # new file: EXIF and GPS are not copied
        print(f"{p.name} -> {a.prefix}_{kept:02d}.png {img.size}")
    print(f"kept {kept}, skipped {len(skipped)}")
    for s in skipped:
        print("  SKIPPED", s)


if __name__ == "__main__":
    main()
