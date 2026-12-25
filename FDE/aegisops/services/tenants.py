"""Per-customer settings. A new customer is a new JSON file, not new code. Given to you."""

from __future__ import annotations

import json
import re
from pathlib import Path
from typing import Any

CONFIG_DIR = Path(__file__).resolve().parents[1] / "configs" / "tenants"


def load_tenant(tenant_id: str) -> dict[str, Any] | None:
    """Return the tenant's settings, or None. The name is checked so it cannot be a path."""
    if not re.fullmatch(r"[a-z0-9_]{1,64}", tenant_id):
        return None
    path = CONFIG_DIR / f"{tenant_id}.json"
    return json.loads(path.read_text()) if path.exists() else None
