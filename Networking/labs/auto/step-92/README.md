# Step 92 · Outage drill: canary, health gate and dead-man timer

Lesson: `lessons/0086-outage-autopsy-automation-and-dnssec.html`.
Status: written from the docs (learn.srlinux.dev Ansible collection 1.1.1 `config`/`get`,
docs.ansible.com strategies and error handling, SR Linux 26.7 YANG) in 2026-12. **Not yet run.**
Tell your teacher if anything differs.

The configs here are the end state of Step 88: eBGP srl1 (65001) — srl2 (65002) — frr1 (65003),
each router importing and exporting only /32 loopbacks through policy `loopbacks`.

```sh
cd "$COURSE/labs/auto"
STEP=step-92 clab deploy -t auto.clab.yml --reconfigure
source ~/netauto/bin/activate
cd step-92
ansible-galaxy collection install -r requirements.yml   # already done if you did Step 88
# second terminal: watch frr1's view of the network
watch -n 2 "docker exec clab-auto-frr1 vtysh -c 'show ip route bgp'"
ansible-playbook canary.yml -e policy_result=accept
ansible-playbook canary.yml -e policy_result=reject
ansible-playbook canary.yml -e policy_result=reject -e batch=100%
```
