"""Step 86: change an interface description on SR Linux with NETCONF confirmed commit.

Usage (in the VM, inside ~/netauto):
  python nc_desc.py get                          show running description of ethernet-1/1
  python nc_desc.py try  "TEXT"                  confirmed commit (30 s), close the session WITHOUT
                                                 confirming, then watch for the revert
  python nc_desc.py persist "TEXT" TOKEN         confirmed commit with <persist>, leave it pending
  python nc_desc.py confirm TOKEN                confirming commit from a new session (<persist-id>)
  python nc_desc.py cancel TOKEN                 <cancel-commit> with <persist-id>: roll back now

Logs in as ncadmin, the user step-86/srl*.cli creates with an AAA role that allows the
NETCONF operations used here (Nokia: NETCONF operations are disabled by default and
enabled per role under /system aaa authorization role <name> netconf allowed-operations).

Sources: RFC 6241 §8.3-8.4; Nokia SR Linux 26.7 NETCONF guide (edit-config targets the
candidate only; without <persist>, a change that cuts the session reverts when the timer
expires); ncclient manager.py / operations/edit.py (timeout must be a string).
"""
import sys
import time

from ncclient import manager
from ncclient.operations import RPCError

HOST = "clab-auto-srl1"
USER, PASSWORD = "ncadmin", "NokiaSrl1!"             # created by step-86/srl1.cli
IF_NS = "urn:nokia.com:srlinux:chassis:interfaces"   # SR Linux native interface model
IFACE = "ethernet-1/1"
TRY_TIMEOUT = 30                                      # seconds; short, so the timer revert is quick to see


def connect():
    return manager.connect(host=HOST, port=830, username=USER, password=PASSWORD,
                           hostkey_verify=False,       # lab only: the node's SSH key is new each deploy
                           timeout=30)


def running_description(m):
    flt = f'<interface xmlns="{IF_NS}"><name>{IFACE}</name><description/></interface>'
    reply = m.get_config(source="running", filter=("subtree", flt))
    node = reply.data_ele.find(f".//{{{IF_NS}}}description")
    return node.text if node is not None else "(none)"


def show(m, label):
    print(f"{label}: running description = {running_description(m)}")


def stage(m, text):
    config = f"""<config>
  <interface xmlns="{IF_NS}">
    <name>{IFACE}</name>
    <description>{text}</description>
  </interface>
</config>"""
    m.discard_changes()                                # start from running: SR Linux keeps a reverted change in the candidate
    m.edit_config(target="candidate", config=config)   # SR Linux: candidate is the only edit target
    if any(":validate" in c for c in m.server_capabilities):
        m.validate(source="candidate")             # catch schema errors before committing


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    cmd = sys.argv[1]
    with connect() as m:
        if cmd == "get":
            show(m, "now")
            caps = [c for c in m.server_capabilities if "candidate" in c or "confirmed-commit" in c]
            print("relevant capabilities:", *caps, sep="\n  ")
        elif cmd == "try":
            show(m, "before")
            stage(m, sys.argv[2])
            m.commit(confirmed=True, timeout=str(TRY_TIMEOUT))
            committed = time.monotonic()
            show(m, "after confirmed commit")
            print("Closing the session WITHOUT a confirming commit (as if your SSH path died)...")
        elif cmd == "persist":
            stage(m, sys.argv[2])
            m.commit(confirmed=True, timeout="600", persist=sys.argv[3])
            show(m, "pending (persist)")
            print(f"Pending for 600 s. Confirm from any session with: python nc_desc.py confirm {sys.argv[3]}")
        elif cmd == "confirm":
            try:
                m.commit(persist_id=sys.argv[2])
                show(m, "confirmed")
            except RPCError as e:                      # e.g. a persist-id that matches no pending commit
                print(f"RPCError ({e.tag}): {e.message}")
                show(m, "unchanged, still pending if a commit was")
        elif cmd == "cancel":
            m.cancel_commit(persist_id=sys.argv[2])
            show(m, "cancelled")
        else:
            sys.exit(__doc__)
    if cmd == "try":
        time.sleep(3)
        with connect() as m:
            show(m, "new session, 3 s later")
        wait = TRY_TIMEOUT + 10 - (time.monotonic() - committed)
        print(f"Waiting {wait:.0f} s more, past the {TRY_TIMEOUT} s confirm-timeout...")
        time.sleep(max(wait, 0))
        with connect() as m:
            text = running_description(m)
            print(f"after the {TRY_TIMEOUT} s timer: running description = {text}")
        if text == sys.argv[2]:
            print("Still set: the change did not revert. Note it, and tell your teacher.")


if __name__ == "__main__":
    main()
