"""A pretend customer ERP with the usual bad habits: pages, rate limits, errors, late rows. Given to you.

Run it with:  uv run uvicorn devtools.mock_erp:app --port 8200
Set MOCK_ERP_DELAY=1 to make every page take one second, for example to stop it in the middle of a sync.
"""

from __future__ import annotations

import os
import time
from typing import Any

from fastapi import FastAPI
from fastapi.responses import JSONResponse

PAGE_SIZE = 3


def create_app(records: list[dict[str, Any]], failures: list[int | tuple[int, str]] | None = None) -> FastAPI:
    """failures are the first answers: 503, or (429, "2") for "try again in 2 seconds"."""
    app = FastAPI(title="Mock ERP")
    app.state.records = records
    app.state.failures = list(failures or [])
    app.state.requests = []

    @app.get("/orders")
    def orders(since_ms: int = 0, cursor: str | None = None) -> Any:
        time.sleep(float(os.environ.get("MOCK_ERP_DELAY", "0")))
        app.state.requests.append({"since_ms": since_ms, "cursor": cursor})
        if app.state.failures:
            failure = app.state.failures.pop(0)
            status, retry_after = failure if isinstance(failure, tuple) else (failure, None)
            return JSONResponse({}, status, headers={"Retry-After": retry_after} if retry_after else None)
        changed = [r for r in app.state.records if r.get("modified_epoch_ms", 0) >= since_ms]
        changed.sort(key=lambda r: r.get("modified_epoch_ms", 0))
        start = int(cursor or 0)
        end = start + PAGE_SIZE
        return {"records": changed[start:end], "next_cursor": str(end) if end < len(changed) else None}

    return app


app = create_app(
    [
        {
            "erp_ref": f"ORD-{n}",
            "gross_usd": f"${n * 17 % 900 + 10:,}.50",
            "fulfillment_state": ["pending", "paid", "shipped", "CANCELLED", ""][n % 5],
            "modified_epoch_ms": 1_790_000_000_000 + n * 60_000,
            "sap_cust_id": f"CUST-{n % 7:04}",
        }
        for n in range(1, 41)
    ]
    + [
        {
            "erp_ref": "ORD-BAD",
            "gross_usd": "see email",
            "modified_epoch_ms": 1_790_000_000_000,
            "note": "ask bo@acme.io",
        }
    ],
    failures=[503, (429, "1")],
)
