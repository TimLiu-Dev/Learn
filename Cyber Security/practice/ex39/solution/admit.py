"""An admission policy for a namespace with normal web services.

admit(obj) gets a Kubernetes object (as a dictionary), and returns a sorted list of reasons to refuse it.
An empty list means: let it in. Each reason is "PLACE: problem". PLACE is the name of the container, or "pod".

For the whole pod:
  "pod: hostNetwork", "pod: hostPID", "pod: hostIPC"   the setting is true
  "pod: hostPath"                                      a volume uses hostPath
For each container, also in initContainers and ephemeralContainers:
  "NAME: privileged"      privileged is true
  "NAME: root"            runAsNonRoot is not true, or runAsUser is 0. The container wins over the pod
  "NAME: escalation"      allowPrivilegeEscalation is not false
  "NAME: capabilities"    drop does not contain ALL, or add contains something other than NET_BIND_SERVICE
  "NAME: seccomp"         seccompProfile.type is not RuntimeDefault or Localhost. The container wins over the pod
  "NAME: image"           the image is not from registry.example.com/, or has no @sha256:

The pod can be the object itself, or be hidden inside a Deployment, StatefulSet, DaemonSet, ReplicaSet, Job or CronJob.
Other kinds, such as a ConfigMap, are let in.
"""


def pod_spec(obj):
    """The description of the pod, wherever it is. None if there is none."""
    kind, spec = obj.get("kind"), obj.get("spec") or {}
    if kind == "Pod":
        return spec
    if kind == "CronJob":
        spec = spec.get("jobTemplate", {}).get("spec", {})
    elif kind not in ("Deployment", "StatefulSet", "DaemonSet", "ReplicaSet", "Job"):
        return None
    return spec.get("template", {}).get("spec", {})


def admit(obj):
    pod = pod_spec(obj)
    if pod is None:
        return []
    reasons = {f"pod: {name}" for name in ("hostNetwork", "hostPID", "hostIPC") if pod.get(name)}
    if any("hostPath" in volume for volume in pod.get("volumes") or []):
        reasons.add("pod: hostPath")
    shared = pod.get("securityContext") or {}
    for group in ("containers", "initContainers", "ephemeralContainers"):
        for container in pod.get(group) or []:
            reasons |= {f"{container['name']}: {problem}" for problem in problems(container, shared)}
    return sorted(reasons)


def problems(container, shared):
    own = container.get("securityContext") or {}
    both = {**shared, **own}
    capabilities = own.get("capabilities") or {}
    if own.get("privileged"):
        yield "privileged"
    if both.get("runAsNonRoot") is not True or both.get("runAsUser") == 0:
        yield "root"
    if own.get("allowPrivilegeEscalation") is not False:
        yield "escalation"
    if "ALL" not in (capabilities.get("drop") or []) or set(capabilities.get("add") or []) - {"NET_BIND_SERVICE"}:
        yield "capabilities"
    if (both.get("seccompProfile") or {}).get("type") not in ("RuntimeDefault", "Localhost"):
        yield "seccomp"
    image = container.get("image", "")
    if not image.startswith("registry.example.com/") or "@sha256:" not in image:
        yield "image"
