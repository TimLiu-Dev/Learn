"""python3 judge.py     checks starter/       python3 judge.py solution     checks the solution"""
import copy
import importlib.util
import sys
import unittest
from pathlib import Path

here = Path(__file__).parent
folder = here / (sys.argv.pop(1) if len(sys.argv) > 1 and not sys.argv[1].startswith("-") else "starter")
spec = importlib.util.spec_from_file_location("admit", folder / "admit.py")
m = importlib.util.module_from_spec(spec)
spec.loader.exec_module(m)

POD = {"securityContext": {"runAsNonRoot": True, "seccompProfile": {"type": "RuntimeDefault"}}, "containers": [
    {"name": "app", "image": "registry.example.com/app:1@sha256:abc", "securityContext": {"allowPrivilegeEscalation": False, "capabilities": {"drop": ["ALL"]}}}]}


def pod(change=lambda p: None):
    spec = copy.deepcopy(POD)
    change(spec)
    return {"kind": "Pod", "spec": spec}


def own(**settings):
    return lambda p: p["containers"][0]["securityContext"].update(settings)


class Judge(unittest.TestCase):
    def test_a_good_pod_comes_in(self):
        self.assertEqual([], m.admit(pod()))
        self.assertEqual([], m.admit(pod(own(capabilities={"drop": ["ALL"], "add": ["NET_BIND_SERVICE"]}))))
        self.assertEqual([], m.admit(pod(lambda p: p.update(volumes=[{"name": "tmp", "emptyDir": {}}]))))
        self.assertEqual([], m.admit({"kind": "ConfigMap", "data": {}}))

    def test_a_pod_without_settings(self):
        self.assertEqual([f"x: {p}" for p in ("capabilities", "escalation", "image", "root", "seccomp")], m.admit({"kind": "Pod", "spec": {"containers": [{"name": "x", "image": "nginx"}]}}))

    def test_each_problem_of_a_container(self):
        for change, expected in [(own(privileged=True), "privileged"), (own(runAsNonRoot=False), "root"), (own(runAsUser=0), "root"), (own(allowPrivilegeEscalation=None), "escalation"),
                                 (own(capabilities={"drop": ["ALL"], "add": ["SYS_ADMIN"]}), "capabilities"), (own(capabilities={"drop": ["NET_RAW"]}), "capabilities"), (own(seccompProfile={"type": "Unconfined"}), "seccomp"),
                                 (lambda p: p["containers"][0].update(image="registry.example.com/app:latest"), "image"), (lambda p: p["containers"][0].update(image="registry.example.com.evil.test/app@sha256:abc"), "image")]:
            self.assertEqual([f"app: {expected}"], m.admit(pod(change)))

    def test_ways_to_the_machine(self):
        for name in ("hostNetwork", "hostPID", "hostIPC"):
            self.assertEqual([f"pod: {name}"], m.admit(pod(lambda p: p.update({name: True}))))
        self.assertEqual(["pod: hostPath"], m.admit(pod(lambda p: p.update(volumes=[{"name": "a", "emptyDir": {}}, {"name": "b", "hostPath": {"path": "/"}}]))))

    def test_ATTACK_hidden_in_other_containers(self):
        for group in ("initContainers", "ephemeralContainers"):
            bad = {**copy.deepcopy(POD["containers"][0]), "name": "helper"}
            bad["securityContext"]["privileged"] = True
            self.assertEqual(["helper: privileged"], m.admit(pod(lambda p: p.update({group: [bad]}))), group)

    def test_ATTACK_hidden_in_other_objects(self):
        bad = pod(own(privileged=True))["spec"]
        for kind in ("Deployment", "StatefulSet", "DaemonSet", "ReplicaSet", "Job"):
            self.assertEqual(["app: privileged"], m.admit({"kind": kind, "spec": {"template": {"spec": bad}}}), kind)
        self.assertEqual(["app: privileged"], m.admit({"kind": "CronJob", "spec": {"jobTemplate": {"spec": {"template": {"spec": bad}}}}}))


unittest.main(verbosity=1)
