"""python -m pytest -q practice/49-kubernetes            (SOLUTION=1 in front for the solution)"""
import os
from pathlib import Path

import pytest
import yaml

here = Path(__file__).parent
path = here / ("solution" if os.environ.get("SOLUTION") else "fake") / "model.yaml"
deployment, service = yaml.safe_load_all(path.read_text())
pod = deployment["spec"]["template"]["spec"]
container = pod["containers"][0]
load_seconds = float(container["args"][container["args"].index("--load-seconds") + 1])


def seconds(name):
    """How long this probe may fail before Kubernetes acts. Defaults: every 10 seconds, 3 times."""
    probe = container.get(name) or pytest.fail(f"{name} is missing")
    return probe.get("periodSeconds", 10) * probe.get("failureThreshold", 3)


def test_startup_probe_gives_enough_time():
    assert seconds("startupProbe") >= 5 * load_seconds, "a slow disk or network needs far more time than a good day"


def test_a_dead_server_restarts_but_not_too_early():
    assert 20 <= seconds("livenessProbe") <= 120, "restart after 20 to 120 seconds: a restart costs the complete loading time"


def test_readiness_is_faster_than_liveness():
    assert seconds("readinessProbe") < seconds("livenessProbe"), "first stop the requests, restart later"


def test_all_probes_ask_health():
    for name in ("startupProbe", "readinessProbe", "livenessProbe"):
        assert container[name]["httpGet"] == {"path": "/health", "port": 8000}, name


def test_update_without_a_second_gpu():
    update = deployment["spec"].get("strategy", {}).get("rollingUpdate", {})
    assert update == {"maxSurge": 0, "maxUnavailable": 1}, "a new pod would wait for a GPU that the old pod holds"


def test_running_answers_may_finish():
    assert pod.get("terminationGracePeriodSeconds", 30) >= 60


def test_resources():
    resources = container.get("resources", {})
    assert {"cpu", "memory"} <= resources.get("requests", {}).keys(), "without requests, Kubernetes cannot plan"
    assert "memory" in resources.get("limits", {}), "without a limit, one pod can take the memory of the others"
