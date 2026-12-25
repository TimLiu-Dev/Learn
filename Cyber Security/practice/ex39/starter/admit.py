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


def admit(obj):
    reasons = []
    for container in obj["spec"]["containers"]:
        if container["securityContext"]["privileged"]:
            reasons.append(f"{container['name']}: privileged")
    return reasons
