# Step 86 · YANG, NETCONF and gNMI against SR Linux

Lesson: `lessons/0082-netdevops-yang-netconf-restconf.html`.
Status: written from the docs (RFC 6241, Nokia SR Linux 26.7 NETCONF guide, SR Linux 26.7.2 YANG,
Containerlab v0.83 SR Linux kind source, ncclient 0.7 source, gnmic docs) in 2026-12. **Not yet run.**
Tell your teacher if anything differs.

The node configs here are `../base/` (addresses only) plus explicit NETCONF setup, so deploy with
`STEP=step-86 clab deploy -t auto.clab.yml --reconfigure`. The extra lines:

- `system ssh-server mgmt-netconf` (port 830, `mgmt` network-instance, no shell) and
  `system netconf-server mgmt` bound to it. Containerlab already adds these for SR Linux 24.7 and
  newer; setting them here keeps the lab independent of that.
- `system aaa authorization role netconf-lab`: `services [ netconf ]` and `netconf allowed-operations`
  listing the RPCs the lab uses. Nokia's guide says NETCONF operations "are disabled by default" and
  are enabled per role.
- `system aaa authentication user ncadmin` (password `NokiaSrl1!`, `superuser true` so it may touch
  every YANG path, role `netconf-lab`). A superuser's roles still decide its services, so `ncadmin`
  can use NETCONF only. Containerlab's `admin` is a superuser with no role and probably works for
  NETCONF too; `ncadmin` means the lab doesn't depend on that.

| File | What it does |
|---|---|
| `srl1.cli`, `srl2.cli` | base addresses + NETCONF server, role and `ncadmin` user |
| `nc_desc.py` | ncclient as `ncadmin`: read the description of `ethernet-1/1`, change it with a confirmed commit, confirm or cancel it |

Run it **in the VM**, inside the Python environment the lesson creates (`~/netauto`):

```sh
source ~/netauto/bin/activate
cd "$COURSE/labs/auto/step-86"
python nc_desc.py get
python nc_desc.py try "set-by-netconf"          # 30 s confirmed commit, session closes unconfirmed; checks at 3 s and ~40 s
python nc_desc.py persist "set-by-netconf" chg-1 # confirmed commit that survives the session (600 s)
python nc_desc.py confirm chg-1                  # confirming commit from a NEW session
python nc_desc.py persist "second-try" chg-3     # a second pending change
python nc_desc.py confirm chg-2                  # wrong token: RPCError, still pending
python nc_desc.py cancel chg-3                   # roll back now: back to set-by-netconf
```

What `try` should show: Nokia's 26.7 guide says that without `<persist>`, if a change cuts the
session, "the only way to revert them is to wait for the timer to expire". So expect `set-by-netconf` at 3 s and
`(none)` after the 30 s timer. RFC 6241 §8.4.1 says the server must restore at once when the session
ends; if you already see `(none)` at 3 s, this SR Linux applied the RFC rule on a clean close. Record
which one you saw.
