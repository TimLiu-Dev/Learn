# Step 87 · Python network automation (Netmiko, NAPALM, Nornir)

Lesson: `lessons/0083-python-network-automation.html`.
Status: written from the docs (Netmiko 4.8, NAPALM 5.2, napalm-srlinux 0.3.1, Nornir 3.6,
nornir-netmiko 1.1, uv docs) in 2026-12. **Not yet run.** Tell your teacher if anything differs.

Node configs are copies of `../base/`. Run everything **in the VM**:

```sh
source ~/netauto/bin/activate            # the uv environment from Step 86
cd "$COURSE/labs/auto/step-87"
uv pip install -r requirements.txt
python 01_netmiko_show.py
python 02_napalm_idempotent.py           # dry run
python 02_napalm_idempotent.py --commit  # apply
python 02_napalm_idempotent.py           # again: empty diff
python 03_nornir_fanout.py
```

Which library talks to which node: see `../README.md`.
