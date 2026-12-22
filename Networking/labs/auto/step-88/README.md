# Step 88 · Ansible with the nokia.srlinux collection

Lesson: `lessons/0084-ansible-network-automation.html`.
Status: written from the docs (learn.srlinux.dev Ansible collection 1.1.1, docs.ansible.com,
SR Linux 26.7 YANG models) in 2026-12. **Not yet run.** Tell your teacher if anything differs.

This step changes `frr1.conf` only: frr1 already runs eBGP (AS 65003) towards srl2, so srl2
has a peer as soon as Ansible configures it. srl1/srl2 start from the base addresses.

```sh
cd "$COURSE/labs/auto"
STEP=step-88 clab deploy -t auto.clab.yml --reconfigure
source ~/netauto/bin/activate
cd step-88
uv pip install "ansible>=15"
ansible-galaxy collection install -r requirements.yml
ansible-playbook commands.yml
ansible-playbook site.yml --check --diff
ansible-playbook site.yml --diff
ansible-playbook site.yml --check --diff      # second run: changed=0
```

| File | Role |
|---|---|
| `ansible.cfg` | points at the inventory, YAML output |
| `inventory.yml` | hosts, groups, and the httpapi connection settings |
| `group_vars/srl.yml`, `host_vars/*.yml` | the data: ASNs, router IDs, neighbours, policies |
| `commands.yml` | run show commands |
| `site.yml` | build eBGP, one router at a time, with a health gate |
