"""Step 87 · 2: NAPALM getters and an idempotent merge on srl1.

napalm-srlinux (community driver, JSON-RPC) implements the standard getters and
load_merge_candidate -> compare_config -> commit_config. Run it twice: the second run
finds an empty diff and changes nothing. That's idempotency.

  python 02_napalm_idempotent.py            # dry run: show the diff, then discard
  python 02_napalm_idempotent.py --commit   # apply the diff (if any)
"""
import json
import sys

from napalm import get_network_driver

DESIRED = 'set / interface ethernet-1/1 description "to srl2 ethernet-1/1 (napalm)"'

driver = get_network_driver("srlinux")
device = driver(hostname="clab-auto-srl1", username="admin", password="NokiaSrl1!",
                optional_args={"insecure": True})   # plain HTTP JSON-RPC on port 80: lab only
device.open()
try:
    facts = device.get_facts()
    print("facts:", json.dumps({k: facts[k] for k in ("hostname", "model", "os_version")}))
    ips = device.get_interfaces_ip()
    print("ipv4 addresses:", {i: list(v.get("ipv4", {})) for i, v in ips.items()})

    device.load_merge_candidate(config=DESIRED)   # CLI format is auto-detected
    diff = device.compare_config()
    if not diff:
        print("compare_config: no difference -> nothing to do (idempotent re-run)")
        device.discard_config()
    elif "--commit" in sys.argv:
        print("diff to apply:\n" + diff)
        device.commit_config()
        print("committed")
    else:
        print("diff (dry run, not applied):\n" + diff)
        device.discard_config()
finally:
    device.close()
