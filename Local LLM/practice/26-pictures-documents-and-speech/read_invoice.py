"""Read an invoice from a picture with a local vision model, then check the arithmetic.

    python3.11 read_invoice.py files/clean.png files/scan.png files/tiny-scan.png files/wrong-total.png [--solution]

The picture goes only to LLM_BASE. If that is your own machine, nothing leaves it.
"""
import base64
import json
import sys
import time
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.append(str(HERE.parent))
if "--solution" in sys.argv:
    sys.argv.remove("--solution")
    sys.path.insert(0, str(HERE / "solution"))

import jsonschema

from invoice_check import check_invoice
from llm import chat

TEXT, WHOLE = {"type": "string"}, {"type": "integer"}


def fields(**properties):
    return {"type": "object", "properties": properties, "required": list(properties), "additionalProperties": False}


SCHEMA = fields(
    invoice_number=TEXT, date=TEXT, currency=TEXT,
    lines={"type": "array", "items": fields(item=TEXT, quantity=WHOLE, unit_price=TEXT, amount=TEXT)},
    net=TEXT, tax_percent=TEXT, tax=TEXT, total=TEXT)
PROMPT = """Copy the data of this invoice as JSON, in this form:
{"invoice_number": "...", "date": "...", "currency": "...", "lines": [{"item": "...", "quantity": 1, "unit_price": "1.00", "amount": "1.00"}], "net": "1.00", "tax_percent": "10", "tax": "0.10", "total": "1.10"}
Write every number exactly as it is printed, with a point before the cents. Do not calculate and do not correct anything.
If you cannot read something, write "?"."""


def picture_part(path):
    """A picture as a part of a chat message: the bytes of the file as base64 text."""
    kind = "jpeg" if Path(path).suffix.lower() in (".jpg", ".jpeg") else "png"
    return {"type": "image_url", "image_url": {"url": f"data:image/{kind};base64,{base64.b64encode(Path(path).read_bytes()).decode()}"}}


def read_invoice(path, tries=3):
    messages = [{"role": "user", "content": [picture_part(path), {"type": "text", "text": PROMPT}]}]
    for _ in range(tries):
        reply = chat(messages, temperature=0, max_tokens=1200, chat_template_kwargs={"enable_thinking": False},
                     response_format={"type": "json_schema", "json_schema": {"name": "invoice", "strict": True, "schema": SCHEMA}})
        # Some servers only ask the model for the schema and do not force it (Lesson 10). So look, and ask again.
        try:
            data = json.loads(reply.text)
            jsonschema.validate(data, SCHEMA)
            data["tax_percent"] = data["tax_percent"].rstrip("% ")
            return data, reply.usage
        except (json.JSONDecodeError, jsonschema.ValidationError) as error:
            print(f"  not valid, asking again: {str(error).splitlines()[0]}")
            messages += [reply.message(), {"role": "user", "content": f"This is not valid: {str(error).splitlines()[0]}. Write the complete JSON again."}]
    raise SystemExit(f"No valid data after {tries} tries.")


def differences(data, truth):
    """Every field that is not the same as in the drawing. Only possible because we made the picture."""
    wrong = [f"{key}: read {data[key]!r}, printed {truth[key]!r}" for key in truth if key != "lines" and data[key] != truth[key]]
    if len(data["lines"]) != len(truth["lines"]):
        return wrong + [f"{len(data['lines'])} lines instead of {len(truth['lines'])}"]
    return wrong + [f"line {n} {key}: read {a[key]!r}, printed {b[key]!r}"
                    for n, (a, b) in enumerate(zip(data["lines"], truth["lines"]), 1) for key in b if a[key] != b[key]]


if __name__ == "__main__":
    truth = json.loads((HERE / "files" / "truth.json").read_text())
    for path in sys.argv[1:]:
        start = time.perf_counter()
        data, usage = read_invoice(path)
        print(f"\n{Path(path).name}: {usage['prompt_tokens']} tokens read, {time.perf_counter() - start:.1f} s")
        printed = {**truth, "total": "2681.51"} if "wrong-total" in path else truth
        print("  wrong fields: ", differences(data, printed) or "none")
        print("  failed checks:", check_invoice(data) or "none")
