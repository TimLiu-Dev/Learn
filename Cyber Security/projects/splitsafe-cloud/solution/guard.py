"""Compares what each service can reach with what it needs.   python3 solution/guard.py     exit code 1: blocked

The question for each service: an attacker has taken it over. Which data can they reach?

  world/cluster.json   Kubernetes objects
  world/cloud.json     assets (the data), cloud roles, buckets, network rules
  world/needs.json     what each service needs, and nothing else. Do not change this file

Steps of the attacker (each arrow is one step)
  pod            -> its service account ("default" if none is named), and the Secrets in env, envFrom and volumes
  pod            -> all pods of the cluster, if it is privileged, or has hostPID or a hostPath volume
  service account-> all service accounts and Secrets of a namespace, if it may create, update or patch workloads there
  service account-> all Secrets of a namespace, if it may get, list or watch secrets there (only resourceNames, if they are given)
  service account-> all pods of a namespace, if it may create pods/exec there
  service account-> each cloud role that trusts it: "system:serviceaccount:NAMESPACE:NAME", * is a pattern
  cloud role     -> each asset whose action and resource it is allowed to use (rules of Lesson 37)
  Secret         -> the asset in its label "opens"
  internet       -> the asset of each bucket with * in read and without block_public_access

A RoleBinding counts for its own namespace, also when it names a ClusterRole. A ClusterRoleBinding counts for all namespaces.
Names of the steps: "pod splitsafe/api", "sa splitsafe/api", "secret splitsafe/db-password", "role photos", "photos"
"""
import json
import re
import sys
from collections import deque
from pathlib import Path

WORKLOADS = {"pods", "deployments", "daemonsets", "statefulsets", "replicasets", "jobs", "cronjobs"}


def load(folder):
    return {name: json.loads((Path(folder) / f"{name}.json").read_text()) for name in ("cluster", "cloud", "needs")}


def reach(world, service):
    """{asset: the shortest way to it}, for example {"db": ["pod splitsafe/api", "secret splitsafe/db-password", "db"]}.
    service is the name of a Deployment, or "internet"."""
    steps = Steps(world)
    start = "internet" if service == "internet" else next(f"pod {p}" for p in steps.pods if p.split("/")[1] == service)
    ways = shortest(start, steps.next)
    return {name: way for name, way in ways.items() if name in world["cloud"]["assets"]}


def shortest(start, following):
    """{place: shortest way from start}"""
    ways, queue = {start: [start]}, deque([start])
    while queue:
        place = queue.popleft()
        for new in following(place):
            if new not in ways:
                ways[new] = ways[place] + [new]
                queue.append(new)
    return ways


class Steps:
    def __init__(self, world):
        self.cloud, self.items = world["cloud"], world["cluster"]["items"]
        self.pods = {place(o): o["spec"]["template"]["spec"] for o in self.kind("Deployment")}
        self.secrets = {place(o): o["metadata"].get("labels", {}).get("opens") for o in self.kind("Secret")}
        self.accounts = sorted({place(o) for o in self.kind("ServiceAccount")} | {self.account(p) for p in self.pods})

    def kind(self, name):
        return [o for o in self.items if o["kind"] == name]

    def account(self, pod):
        return f"{pod.split('/')[0]}/{self.pods[pod].get('serviceAccountName', 'default')}"

    def next(self, where):
        kind, _, name = where.partition(" ")
        found = {"internet": self.from_internet, "pod": self.from_pod, "sa": self.from_account, "secret": self.from_secret, "role": self.from_role}.get(kind)
        return list(found(name)) if found else []

    def from_internet(self, _):
        return [b["asset"] for b in self.cloud["buckets"] if "*" in b["read"] and not b["block_public_access"]]

    def from_secret(self, name):
        return [self.secrets[name]] if self.secrets.get(name) else []

    def from_role(self, name):
        policies = self.cloud["roles"][name]["policies"]
        return [a for a, need in self.cloud["assets"].items() if "action" in need and allowed(policies, need["action"], need["resource"])]

    def from_pod(self, name):
        spec, namespace = self.pods[name], name.split("/")[0]
        yield f"sa {self.account(name)}"
        for secret in used_secrets(spec):
            yield f"secret {namespace}/{secret}"
        privileged = any((c.get("securityContext") or {}).get("privileged") for c in containers(spec))
        if privileged or spec.get("hostPID") or any("hostPath" in v for v in spec.get("volumes") or []):
            yield from (f"pod {p}" for p in self.pods)

    def from_account(self, name):
        me = "system:serviceaccount:" + name.replace("/", ":")
        yield from (f"role {r}" for r, role in self.cloud["roles"].items() if any(fits(t, me) for t in role["trusts"]))
        for rule, inside in self.rules(name):
            can = lambda resources, verbs: ({"*", *resources} & {*rule["resources"]}) and ({"*", *verbs} & {*rule["verbs"]})
            if can(WORKLOADS, ("create", "update", "patch")):
                yield from (f"sa {a}" for a in self.accounts if inside(a))
                yield from (f"secret {s}" for s in self.secrets if inside(s))
            if can(("secrets",), ("get", "list", "watch")):
                only = rule.get("resourceNames")
                yield from (f"secret {s}" for s in self.secrets if inside(s) and (not only or s.split("/")[1] in only))
            if can(("pods/exec",), ("create",)):
                yield from (f"pod {p}" for p in self.pods if inside(p))

    def rules(self, account):
        """All rules of this service account, each with a function that says whether they count for a place"""
        for binding in self.kind("RoleBinding") + self.kind("ClusterRoleBinding"):
            subjects = [f"{s.get('namespace')}/{s['name']}" for s in binding["subjects"] if s["kind"] == "ServiceAccount"]
            if account not in subjects:
                continue
            everywhere, space = binding["kind"] == "ClusterRoleBinding", binding["metadata"].get("namespace")
            for role in self.kind(binding["roleRef"]["kind"]):
                if role["metadata"]["name"] == binding["roleRef"]["name"] and (role["kind"] == "ClusterRole" or role["metadata"]["namespace"] == space):
                    for rule in role["rules"]:
                        yield rule, lambda p, everywhere=everywhere, space=space: everywhere or p.split("/")[0] == space


def place(o):
    return f"{o['metadata']['namespace']}/{o['metadata']['name']}"


def containers(spec):
    return [c for group in ("containers", "initContainers") for c in spec.get(group) or []]


def used_secrets(spec):
    for c in containers(spec):
        yield from (e["secretRef"]["name"] for e in c.get("envFrom") or [] if "secretRef" in e)
        yield from (e["valueFrom"]["secretKeyRef"]["name"] for e in c.get("env") or [] if "secretKeyRef" in e.get("valueFrom", {}))
    yield from (v["secret"]["secretName"] for v in spec.get("volumes") or [] if "secret" in v)


def fits(patterns, text, flags=0):
    patterns = [patterns] if isinstance(patterns, str) else patterns
    return any(re.fullmatch(re.escape(p).replace(r"\*", ".*").replace(r"\?", "."), text, flags) for p in patterns)


def allowed(policies, action, resource):
    effects = [p["Effect"] for p in policies if fits(p["Action"], action, re.IGNORECASE) and fits(p["Resource"], resource)]
    return "Allow" in effects and "Deny" not in effects


def guard(world):
    """Sorted list of texts. An empty list means: go.
      "SERVICE: too much: ASSET (way > way > ASSET)"    it reaches more than it needs
      "SERVICE: missing: ASSET"                         it needs this, but does not reach it. The app would be broken
      "SERVICE: not in needs.json"                      a Deployment that nobody has thought about
      "SERVICE: does not exist"                         in needs.json, but there is no Deployment (except for internet)
      "network: way > way > db"                         a path from the internet to db. Wanted: load-balancer on 443
    """
    needs, problems = world["needs"], []
    services = {o["metadata"]["name"] for o in world["cluster"]["items"] if o["kind"] == "Deployment"}
    problems += [f"{s}: not in needs.json" for s in services - needs.keys()]
    problems += [f"{s}: does not exist" for s in needs.keys() - services - {"internet"}]
    for service in needs.keys() & (services | {"internet"}):
        ways = reach(world, service)
        problems += [f"{service}: too much: {a} ({' > '.join(ways[a])})" for a in ways.keys() - set(needs[service])]
        problems += [f"{service}: missing: {a}" for a in set(needs[service]) - ways.keys()]
    way = network_path(world["cloud"]["rules"], "db")
    if way:
        problems.append("network: " + " > ".join(way))
    return sorted(problems)


def network_path(rules, target):
    everybody = ("0.0.0.0/0", "::/0")
    arrows = [("internet" if r["from"] in everybody else r["from"], r["to"]) for r in rules
              if not (r["to"] == "load-balancer" and r["port"] == 443 and r["from"] in everybody)]
    return shortest("internet", lambda here: [end for start, end in arrows if start == here]).get(target)


if __name__ == "__main__":
    problems = guard(load(Path(__file__).parent / "world"))
    print("\n".join(problems) or "Every service reaches exactly what it needs.")
    sys.exit(1 if problems else 0)
