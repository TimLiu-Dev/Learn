"""Draw the test files: one invoice as a clean picture, as a bad scan, and with a wrong total.

    python3.11 make_files.py        writes files/*.png and files/truth.json

The company and all numbers are invented. We draw the invoice, so we know every right answer.
"""
import json
import random
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

FILES = Path(__file__).resolve().parent / "files"
TRUTH = {
    "invoice_number": "RX-2026-10518",
    "date": "2026-11-06",
    "currency": "EUR",
    "lines": [
        {"item": "Pressure sensor PS-118", "quantity": 12, "unit_price": "38.75", "amount": "465.00"},
        {"item": "Cable, shielded, 2 m", "quantity": 36, "unit_price": "6.18", "amount": "222.48"},
        {"item": "Mounting plate M8", "quantity": 8, "unit_price": "17.30", "amount": "138.40"},
        {"item": "Controller board C3", "quantity": 3, "unit_price": "289.90", "amount": "869.70"},
        {"item": "Calibration, per hour", "quantity": 5, "unit_price": "91.60", "amount": "458.00"},
        {"item": "Express delivery", "quantity": 1, "unit_price": "46.85", "amount": "46.85"},
    ],
    "net": "2200.43",
    "tax_percent": "19",
    "tax": "418.08",
    "total": "2618.51",
}


def draw(data):
    page = Image.new("L", (1240, 1500), 255)
    pen = ImageDraw.Draw(page)
    big, normal, small = (ImageFont.load_default(size) for size in (44, 27, 23))
    pen.text((90, 90), "Rexhaven Instruments", font=big, fill=0)
    pen.text((90, 150), "Hafenweg 12, 20457 Hamburg", font=small, fill=70)
    pen.text((90, 260), f"Invoice {data['invoice_number']}", font=big, fill=0)
    pen.text((90, 325), f"Date: {data['date']}", font=normal, fill=0)
    columns = [(90, "la"), (690, "ra"), (900, "ra"), (1140, "ra")]
    rows = [("Item", "Qty", "Unit price", "Amount")]
    rows += [(x["item"], str(x["quantity"]), x["unit_price"], x["amount"]) for x in data["lines"]]
    y = 440
    for number, row in enumerate(rows):
        for (x, anchor), text in zip(columns, row):
            pen.text((x, y), text, font=normal, fill=0, anchor=anchor)
        y += 62
        if number == 0:
            pen.line((90, y - 16, 1140, y - 16), fill=0, width=2)
    pen.line((640, y, 1140, y), fill=0, width=2)
    for label, value in (("Net", data["net"]), (f"VAT {data['tax_percent']}%", data["tax"]), (f"Total {data['currency']}", data["total"])):
        y += 55
        pen.text((900, y), label, font=normal, fill=0, anchor="ra")
        pen.text((1140, y), value, font=normal, fill=0, anchor="ra")
    return page


def bad_scan(page, width):
    """Turned a little, small, grey, unsharp and with noise."""
    random.seed(7)
    page = page.rotate(1.7, expand=True, fillcolor=255)
    page = page.resize((width, page.height * width // page.width))
    noise = Image.frombytes("L", page.size, bytes(random.randrange(0, 70) for _ in range(page.width * page.height)))
    return ImageChops.subtract(page.filter(ImageFilter.GaussianBlur(0.7)), noise)


if __name__ == "__main__":
    FILES.mkdir(exist_ok=True)
    clean = draw(TRUTH)
    clean.save(FILES / "clean.png")
    bad_scan(clean, 620).save(FILES / "scan.png")
    bad_scan(clean, 420).save(FILES / "tiny-scan.png")
    draw({**TRUTH, "total": "2681.51"}).save(FILES / "wrong-total.png")  # two digits changed places
    (FILES / "truth.json").write_text(json.dumps(TRUTH, indent=2))
    print("\n".join(str(path) for path in sorted(FILES.iterdir())))
