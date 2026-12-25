"""python3 judge.py                    checks everything in starter/
python3 judge.py starter Reach       only one part: Reach, Guard, World, Changes, Watch
python3 judge.py solution            checks the solution"""
import copy
import importlib.util
import json
import sys
import unittest
from pathlib import Path

here = Path(__file__).parent
folder = here / (sys.argv.pop(1) if len(sys.argv) > 1 and sys.argv[1] in ("starter", "solution") else "starter")


def module(name):
    spec = importlib.util.spec_from_file_location(name, folder / f"{name}.py")
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m


guard, watch = module("guard"), module("watch")
MINE = guard.load(folder / "world")


def meta(namespace, name, **more):
    return {**({"namespace": namespace} if namespace else {}), "name": name, **more}


def pod(namespace, name, account=None, container=None, **spec):
    account = {"serviceAccountName": account} if account else {}
    return {"kind": "Deployment", "metadata": meta(namespace, name), "spec": {"template": {"spec": {**account, "containers": [{"name": name, **(container or {})}], **spec}}}}


def secret(namespace, name, opens):
    return {"kind": "Secret", "metadata": meta(namespace, name, labels={"opens": opens})}


def rights(account, resources, verbs, role="Role", binding="RoleBinding", namespace="a", **more):
    """A role and its binding. account: NAMESPACE/NAME"""
    space, name = account.split("/")
    return [{"kind": role, "metadata": meta(namespace if role == "Role" else None, "r"), "rules": [{"resources": resources, "verbs": verbs, **more}]},
            {"kind": binding, "metadata": meta(namespace if binding == "RoleBinding" else None, "b"), "roleRef": {"kind": role, "name": "r"}, "subjects": [{"kind": "ServiceAccount", "namespace": space, "name": name}]}]


def allow(action, resource="*", effect="Allow"):
    return {"Effect": effect, "Action": action, "Resource": resource}


def small(*items, roles=None, buckets=(), rules=(), needs=None):
    return {"cluster": {"items": list(items)}, "needs": needs or {}, "cloud": {"roles": roles or {}, "buckets": list(buckets), "rules": list(rules), "assets": {
        "photos": {"action": "s3:GetObject", "resource": "arn:aws:s3:::p/1"}, "x": {"only_with": "secret"}, "y": {"only_with": "secret"}}}}


class Reach(unittest.TestCase):
    def reached(self, *items, service="me", **more):
        return sorted(guard.reach(small(*items, **more), service))

    def test_secrets_of_the_pod(self):
        both = (secret("a", "s", "x"), secret("b", "s", "y"))
        self.assertEqual([], self.reached(pod("a", "me"), *both))
        for item in (pod("a", "me", container={"envFrom": [{"secretRef": {"name": "s"}}]}), pod("a", "me", container={"env": [{"name": "P", "valueFrom": {"secretKeyRef": {"name": "s", "key": "p"}}}]}), pod("a", "me", volumes=[{"name": "v", "secret": {"secretName": "s"}}])):
            self.assertEqual(["x"], self.reached(item, *both), "Only the Secret from the same namespace")

    def test_cloud_roles(self):
        def role(trust, *policies):
            return {"r": {"trusts": [trust], "policies": list(policies)}}
        me, everything = pod("a", "me", "robot"), allow("s3:*", "arn:aws:s3:::p/*")
        for trust, expected in [("system:serviceaccount:a:robot", ["photos"]), ("system:serviceaccount:a:*", ["photos"]), ("system:serviceaccount:b:robot", []), ("system:serviceaccount:a:rob", [])]:
            self.assertEqual(expected, self.reached(me, roles=role(trust, everything)), trust)
        self.assertEqual([], self.reached(me, roles=role("system:serviceaccount:a:robot", everything, allow("s3:Get*", effect="Deny"))), "Deny wins")
        self.assertEqual(["photos"], self.reached(pod("a", "me"), roles=role("system:serviceaccount:a:default", everything)), "Without a name it is the account default")

    def test_rights_in_the_cluster(self):
        items = (pod("a", "me", "robot"), secret("a", "s", "x"), secret("b", "s", "y"))
        for more, expected in [
            (rights("a/robot", ["secrets"], ["list"]), ["x"]), (rights("a/robot", ["secrets"], ["create"]), []), (rights("a/robot", ["cronjobs"], ["patch"]), ["x"]), (rights("a/robot", ["pods"], ["get"]), []),
            (rights("a/robot", ["*"], ["*"]), ["x"]), (rights("a/other", ["*"], ["*"]), []), (rights("a/robot", ["secrets"], ["get"], namespace="b"), ["y"]),
            (rights("a/robot", ["secrets"], ["get"], role="ClusterRole"), ["x"]), (rights("a/robot", ["secrets"], ["get"], role="ClusterRole", binding="ClusterRoleBinding"), ["x", "y"]),
            (rights("a/robot", ["secrets"], ["get"], resourceNames=["other"]), []), (rights("a/robot", ["secrets"], ["get"], resourceNames=["s"]), ["x"]),
        ]:
            self.assertEqual(expected, self.reached(*items, *more), json.dumps(more))

    def test_from_pod_to_pod(self):
        rich = pod("b", "rich", container={"envFrom": [{"secretRef": {"name": "s"}}]})
        for me in (pod("a", "me", container={"securityContext": {"privileged": True}}), pod("a", "me", hostPID=True), pod("a", "me", volumes=[{"name": "v", "hostPath": {"path": "/"}}]), pod("a", "me", initContainers=[{"name": "i", "securityContext": {"privileged": True}}])):
            self.assertEqual(["y"], self.reached(me, rich, secret("b", "s", "y")), json.dumps(me))
        self.assertEqual(["y"], self.reached(pod("a", "me", "robot"), rich, secret("b", "s", "y"), *rights("a/robot", ["pods/exec"], ["create"], namespace="b")))

    def test_a_new_workload_takes_over_other_accounts(self):
        roles = {"r": {"trusts": ["system:serviceaccount:a:rich"], "policies": [allow("*")]}}
        way = guard.reach(small(pod("a", "me", "robot"), pod("a", "other", "rich"), *rights("a/robot", ["deployments"], ["create"]), roles=roles), "me").get("photos")
        self.assertEqual(["pod a/me", "sa a/robot", "sa a/rich", "role r", "photos"], way)

    def test_the_internet(self):
        for bucket, expected in [({"read": ["*"], "block_public_access": False}, ["photos"]), ({"read": ["*"], "block_public_access": True}, []), ({"read": ["role:r"], "block_public_access": False}, [])]:
            self.assertEqual(expected, self.reached(service="internet", buckets=[{"asset": "photos", **bucket}]))


class Guard(unittest.TestCase):
    ME = pod("a", "me", container={"envFrom": [{"secretRef": {"name": "s"}}]})

    def test_exactly_what_it_needs(self):
        check = lambda needs: guard.guard(small(self.ME, secret("a", "s", "x"), needs=needs))
        self.assertEqual([], check({"me": ["x"]}))
        self.assertEqual(["me: too much: x (pod a/me > secret a/s > x)"], check({"me": []}))
        self.assertEqual(["me: missing: y"], check({"me": ["x", "y"]}))
        self.assertEqual(["me: not in needs.json", "old: does not exist"], check({"old": [], "internet": []}))

    def test_the_network(self):
        rule = lambda to, port, source: {"to": to, "port": port, "from": source}
        wanted = [rule("load-balancer", 443, "0.0.0.0/0"), rule("app", 80, "load-balancer"), rule("db", 5432, "app")]
        self.assertEqual([], guard.guard(small(rules=wanted)))
        self.assertEqual(["network: internet > h > app > db"], guard.guard(small(rules=[*wanted, rule("app", 22, "h"), rule("h", 22, "::/0")])))


def item(world, kind, name):
    return next(o for o in world["cluster"]["items"] if o["kind"] == kind and o["metadata"]["name"] == name)


class World(unittest.TestCase):
    """Your repaired world"""

    def test_every_service_reaches_exactly_what_it_needs(self):
        original = {"internet": [], "api": ["db", "photos"], "link-preview": [], "thumbnails": ["photos"], "payments": ["payment-key"], "deploy-bot": ["db", "photos"], "monitoring": []}
        self.assertEqual(original, MINE["needs"], "needs.json is the design. It stays as it is")
        self.assertTrue(guard.reach(MINE, "api"), "First complete reach()")
        self.assertEqual([], guard.guard(MINE))

    def test_the_work_continues(self):
        rules = {(r["from"], r["to"]) for r in MINE["cloud"]["rules"]}
        self.assertLessEqual({("0.0.0.0/0", "load-balancer"), ("load-balancer", "cluster"), ("cluster", "db")}, rules, "The app needs these ways")
        self.assertIn("create", item(MINE, "Role", "deployer")["rules"][0]["verbs"], "The bot has to deploy")
        self.assertIn("pods", item(MINE, "ClusterRole", "look")["rules"][0]["resources"], "The monitoring has to see the pods")
        self.assertEqual({"photos", "payment-key", "account", "db"}, set(MINE["cloud"]["assets"]), "Do not remove data to make the guard quiet")
        self.assertEqual("db", item(MINE, "Secret", "db-password")["metadata"]["labels"]["opens"])


def new_version(w):
    item(w, "Deployment", "api")["spec"]["template"]["spec"]["containers"][0]["image"] = "registry.example.com/api@sha256:1111"


def new_service(w):
    w["cluster"]["items"].append(pod("rates", "currency-rates", "currency-rates"))
    w["needs"]["currency-rates"] = []


def forgotten_service(w):
    w["cluster"]["items"].append(pod("splitsafe", "test-tool"))


def host_folder(w):
    item(w, "Deployment", "link-preview")["spec"]["template"]["spec"]["volumes"] = [{"name": "logs", "hostPath": {"path": "/var/log"}}]


def debug_rights(w):
    w["cluster"]["items"] += rights("tools/monitoring", ["pods/exec"], ["create"], namespace="splitsafe")


def wide_trust(w):
    w["cloud"]["roles"]["payments"]["trusts"] = ["system:serviceaccount:*"]


def public_bucket(w):
    w["cloud"]["buckets"][0].update(read=["*"], block_public_access=False)


def broken_api(w):
    item(w, "Deployment", "api")["spec"]["template"]["spec"]["containers"][0].pop("envFrom")


class Changes(unittest.TestCase):
    """Pull requests of other teams for your repaired world"""

    def verdict(self, change):
        world = copy.deepcopy(MINE)
        change(world)
        return guard.guard(world)

    def test_good_changes_pass(self):
        self.assertTrue(guard.reach(MINE, "api"), "First complete reach()")
        for change in (new_version, new_service):
            self.assertEqual([], self.verdict(change), change.__name__)

    def test_bad_changes_are_blocked(self):
        before = guard.guard(MINE)
        for change, text in [(forgotten_service, "test-tool: not in needs.json"), (host_folder, "link-preview: too much: payment-key"), (debug_rights, "monitoring: too much: db"), (wide_trust, "too much: payment-key"), (public_bucket, "internet: too much: photos"), (broken_api, "api: missing: db")]:
            self.assertTrue(any(text in p for p in self.verdict(change) if p not in before), f"{change.__name__}: expected a new message with \"{text}\"")


class Watch(unittest.TestCase):
    def test_the_log(self):
        design = guard.load(here / "judge_world")
        log = [json.loads(line) for line in (here / "audit.jsonl").read_text().splitlines()]
        self.assertEqual([("2027-04-12T13:53:20Z", "splitsafe:link-preview", "touches photos"), ("2027-04-12T13:53:50Z", "splitsafe:link-preview", "touches payment-key"),
                          ("2027-04-12T16:56:40Z", "splitsafe:thumbnails", "outside of the cluster")], watch.watch(log, design))

    def test_unknown_accounts_and_resources(self):
        world = small(pod("a", "me"), needs={"me": ["photos"]})
        event = lambda account, resource, ip="10.1.1.1": {"time": "t", "serviceAccount": account, "resource": resource, "ip": ip}
        self.assertEqual([("t", "a:other", "touches photos")], watch.watch([event("a:default", "arn:aws:s3:::p/9"), event("a:default", "arn:aws:s3:::website/9"), event("a:other", "arn:aws:s3:::p/9")], world))
        self.assertEqual([("t", "a:default", "outside of the cluster")], watch.watch([event("a:default", "arn:aws:s3:::p/9", "110.1.1.1")] * 3, world))


unittest.main(verbosity=1)
