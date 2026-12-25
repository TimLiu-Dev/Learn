"""Checks the Kubernetes files without a cluster."""

from pathlib import Path

import yaml

K8S = Path(__file__).parents[1] / "infra" / "k8s"


def load(name, kind):
    return next(doc for doc in yaml.safe_load_all((K8S / name).read_text()) if doc["kind"] == kind)


def test_pod_is_locked_down():
    pod = load("deployment.yaml", "Deployment")["spec"]["template"]["spec"]
    container = pod["containers"][0]
    assert pod["securityContext"]["runAsNonRoot"] is True
    assert pod["securityContext"]["runAsUser"] == 10001
    assert pod["securityContext"]["seccompProfile"]["type"] == "RuntimeDefault"
    assert container["securityContext"]["allowPrivilegeEscalation"] is False
    assert container["securityContext"]["readOnlyRootFilesystem"] is True
    assert container["securityContext"]["capabilities"]["drop"] == ["ALL"]
    assert {"cpu", "memory"} <= set(container["resources"]["requests"])
    assert "memory" in container["resources"]["limits"]


def test_a_database_outage_does_not_restart_the_pods():
    container = load("deployment.yaml", "Deployment")["spec"]["template"]["spec"]["containers"][0]
    assert container["livenessProbe"]["httpGet"]["path"] == "/healthz"
    assert container["readinessProbe"]["httpGet"]["path"] == "/readyz"


def ports(rule):
    return {(port["protocol"], port["port"]) for port in rule["ports"]}


def test_network_is_closed_except_for_what_is_needed():
    spec = load("network-policy.yaml", "NetworkPolicy")["spec"]
    assert set(spec["policyTypes"]) == {"Ingress", "Egress"}

    def label(kind, key, value):
        return [{kind: {"matchLabels": {key: value}}}]

    def opened(rules, side):
        return [(ports(rule), rule.get(side)) for rule in rules]  # no address at all would mean "everybody"

    name = "kubernetes.io/metadata.name"
    assert opened(spec["ingress"], "from") == [
        ({("TCP", 8000)}, label("namespaceSelector", name, "ingress")),
    ]
    assert sorted(opened(spec["egress"], "to"), key=lambda rule: min(port for _, port in rule[0])) == [
        ({("UDP", 53), ("TCP", 53)}, label("namespaceSelector", name, "kube-system")),
        ({("TCP", 3128)}, label("podSelector", "app", "egress-proxy")),
        ({("TCP", 5432)}, [{"ipBlock": {"cidr": "10.20.0.0/16"}}]),
    ]
