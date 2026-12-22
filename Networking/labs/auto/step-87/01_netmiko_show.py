"""Step 87 · 1: SSH CLI with Netmiko (screen-scraping, the oldest automation).

Netmiko handles prompts, paging and timeouts for ~100 platforms. SR Linux's device_type
is "nokia_srl". FRR has no Netmiko driver: on a real FRR box you'd SSH to the Linux shell
(device_type "linux") and run vtysh -c '...'. In this lab we reach frr1 with docker exec.
"""
import subprocess
import time

from netmiko import ConnectHandler

SRL = {"device_type": "nokia_srl", "host": "clab-auto-srl1",
       "username": "admin", "password": "NokiaSrl1!"}

t0 = time.perf_counter()
with ConnectHandler(**SRL) as conn:
    print(conn.find_prompt())
    print(conn.send_command("show interface brief"))
print(f"srl1 took {time.perf_counter() - t0:.1f} s (SSH login + one command)\n")

out = subprocess.run(["docker", "exec", "clab-auto-frr1", "vtysh", "-c", "show interface brief"],
                     capture_output=True, text=True, check=True).stdout
print("frr1:\n" + out)
