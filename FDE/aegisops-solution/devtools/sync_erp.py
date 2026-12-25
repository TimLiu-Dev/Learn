"""Run one sync from the mock ERP into the database. Given to you.

uv run --env-file .env python -m devtools.sync_erp
"""

import os

import httpx

from services.db import connect, migrate
from services.ingest.erp_client import sync_orders
from services.tenants import load_tenant

with (
    connect(os.environ["DATABASE_URL"]) as conn,
    httpx.Client(base_url="http://localhost:8200", timeout=10) as client,
):
    migrate(conn)
    print(sync_orders(conn, client, load_tenant("acme_logistics")))
