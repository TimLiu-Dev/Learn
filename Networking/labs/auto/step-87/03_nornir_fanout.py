"""Step 87 · 3: Nornir runs one task on every host in parallel (threaded runner).

A Nornir task is a plain Python function. SR Linux hosts use the nornir_netmiko plugin;
frr1 has no driver, so its task shells out to docker exec. We run the same job with
1 worker and with 20 and compare wall-clock time.
"""
import subprocess
import time

from nornir import InitNornir
from nornir.core.task import Result, Task
from nornir_netmiko.tasks import netmiko_send_command
from nornir_utils.plugins.functions import print_result


def show_version(task: Task) -> Result:
    if task.host.platform == "nokia_srl":
        sub = task.run(task=netmiko_send_command, command_string=task.host["show_cmd"])
        return Result(host=task.host, result=sub.result.splitlines()[:6])
    out = subprocess.run(["docker", "exec", task.host.hostname, "vtysh", "-c", task.host["show_cmd"]],
                         capture_output=True, text=True, check=True).stdout
    return Result(host=task.host, result=out.splitlines()[:2])


for workers in (1, 20):
    nr = InitNornir(config_file="config.yaml",
                    runner={"plugin": "threaded", "options": {"num_workers": workers}})
    t0 = time.perf_counter()
    result = nr.run(task=show_version)
    elapsed = time.perf_counter() - t0
    if workers == 20:
        print_result(result)
    print(f"num_workers={workers}: {len(nr.inventory.hosts)} hosts in {elapsed:.1f} s, "
          f"failed hosts: {sorted(result.failed_hosts)}")
