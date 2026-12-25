"""Reviews a deployment:  python3 check.py            (or: python3 check.py solution)"""
import json
import re
import sys
from pathlib import Path

folder = Path(__file__).parent / (sys.argv[1] if len(sys.argv) > 1 else "starter")
deployment, network, rights = (json.loads((folder / f"{n}.json").read_text()) for n in ("deployment", "network", "cloud-rights"))
pod = deployment["spec"]["template"]["spec"]
app = next(c for c in pod["containers"] if c["name"] == "app")
own, shared = app.get("securityContext", {}), pod.get("securityContext", {})
env = {e["name"]: e for e in app.get("env", [])}
spec = network["spec"]
bad = 0


def check(name, ok, why):
    global bad
    bad += not ok
    print("PASS" if ok else "FAIL", name + ("" if ok else f"\n     {why}"))


def as_list(x):
    return x if isinstance(x, list) else [x]


def targets(rules, side):
    """Labels that a rule names. '*' stands for everybody."""
    found = []
    for rule in rules or []:
        peers = rule.get(side)
        for peer in peers or [{}]:
            labels = peer.get("podSelector", {}).get("matchLabels", {})
            found.append(labels.get("app") or labels.get("k8s-app") or "*")
    return found


print("Runtime")
check("not root", own.get("runAsNonRoot", shared.get("runAsNonRoot")) is True and own.get("runAsUser", shared.get("runAsUser", 1)) != 0, "Without runAsNonRoot, an image may simply start as root.")
check("not privileged", own.get("privileged") is not True, "privileged removes almost all walls to the machine.")
check("no extra rights", own.get("allowPrivilegeEscalation") is False and "ALL" in own.get("capabilities", {}).get("drop", []) and not own.get("capabilities", {}).get("add"), "allowPrivilegeEscalation: false, and capabilities drop ALL.")
check("seccomp profile", own.get("seccompProfile", shared.get("seccompProfile", {})).get("type") in ("RuntimeDefault", "Localhost"), "seccompProfile RuntimeDefault limits the calls to the kernel.")
check("files are read-only", own.get("readOnlyRootFilesystem") is True, "An attacker could store tools in the container.")
check("no token for the cluster", pod.get("automountServiceAccountToken") is False, "The service never talks to Kubernetes. Why does it have a token for it?")
check("limited memory", "memory" in app.get("resources", {}).get("limits", {}), "One picture that is far too large would hurt all neighbours.")

print("\nImage and secret")
check("image is pinned", bool(re.search(r"@sha256:[0-9a-f]{64}$", app["image"])), "latest can be another program tomorrow. Practice value: sha256: and 64 times c.")
check("no secret in the file", not any("value" in e and re.search("KEY|SECRET|PASSWORD|TOKEN", n) for n, e in env.items()) and "demo_live" not in json.dumps(deployment), "The key is in Git. Use valueFrom with a secretKeyRef. And replace the key.")
check("the service still gets its key", "secretKeyRef" in env.get("PREVIEW_KEY", {}).get("valueFrom", {}), "PREVIEW_KEY is missing. The service would not start.")

print("\nNetwork")
check("only the API comes in", set(targets(spec.get("ingress"), "from")) == {"api"} and "Ingress" in spec["policyTypes"], "An empty rule {} allows everybody. Name the pods with app: api.")
check("the way out is limited", "Egress" in spec["policyTypes"] and spec.get("egress") and "*" not in targets(spec["egress"], "to"), "Without Egress in policyTypes, and named targets, the service reaches everything, also the metadata address of the cloud.")
check("previews and names still work", {"outgoing-proxy", "kube-dns"} <= set(targets(spec.get("egress"), "to")), "It must reach app: outgoing-proxy, and k8s-app: kube-dns for names.")

print("\nRights in the cloud")
allowed = [s for s in as_list(rights["Statement"]) if s["Effect"] == "Allow"]
actions = {a for s in allowed for a in as_list(s["Action"])}
resources = {r for s in allowed for r in as_list(s["Resource"])}
check("only needed actions", actions == {"s3:GetObject", "s3:PutObject"}, "The service reads and writes pictures: s3:GetObject and s3:PutObject. It never deletes or shares.")
check("only its own folder", bool(resources) and all(r.startswith("arn:aws:s3:::splitsafe-previews/pictures/") for r in resources), "Only below arn:aws:s3:::splitsafe-previews/pictures/")

print("\nGood. Now write the review." if not bad else f"\n{bad} to go.")
sys.exit(1 if bad else 0)
