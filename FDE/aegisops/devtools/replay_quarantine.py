"""Try the quarantined events of one customer again, after you repaired a field name. Given to you.

uv run --env-file .env python -m devtools.replay_quarantine acme_logistics
"""

import os
import sys

from services.db import connect
from services.ingest.store import replay_dlq
from services.tenants import load_tenant

if len(sys.argv) != 2:
    sys.exit(__doc__)
with connect(os.environ["DATABASE_URL"]) as conn:
    print(replay_dlq(conn, load_tenant(sys.argv[1])))
