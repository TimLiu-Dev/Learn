# Kubernetes labs (Steps 79–84)

Local Kubernetes clusters built with [kind](https://kind.sigs.k8s.io/) ("Kubernetes in Docker"):
each Kubernetes node is a Docker container. Set up OrbStack first (see `../README.md` §1, Step 42).

**Status:** written from the official docs in 2026-12 (kind v0.33, Kubernetes 1.37 node image,
Cilium 1.20.6, Envoy Gateway v1.10.1, Istio 1.32.2). Not yet run on your Mac: if any output
differs, tell your teacher.

## Tools (macOS, Homebrew)

```sh
brew install kind kubernetes-cli helm cilium-cli hubble istioctl
kind version          # kind v0.33.x
kubectl version --client
```

Run `kind`, `kubectl`, `helm`, `cilium`, `hubble` and `istioctl` in your **macOS Terminal**.
They talk to OrbStack's Docker engine. `docker exec <node> …` opens a shell inside a node.
Every image used here is published for arm64.

## Clusters

| File | Cluster | CNI | Service proxy | Used in |
|---|---|---|---|---|
| `kind-k8s-lab.yaml` | `k8s-lab` | kindnet (ptp veth + host-local IPAM) | kube-proxy, nftables mode | Steps 79, 80, 81, 84 |
| `kind-cilium-lab.yaml` | `cilium-lab` | Cilium (eBPF) | Cilium kube-proxy replacement | Steps 82, 83 |

```sh
kind create cluster --config labs/k8s/kind-k8s-lab.yaml
kind get clusters
kubectl config use-context kind-k8s-lab      # kind names contexts kind-<cluster>
kind delete cluster --name k8s-lab           # when you finish a block of steps
```

Each cluster runs three node containers. Run one cluster at a time unless your Mac has 16 GB or more.

Node container names follow `<cluster>-control-plane`, `<cluster>-worker`, `<cluster>-worker2`.

## Per-step files

- `step-82/`: the shop namespace, Gateway API objects (Envoy Gateway), and NetworkPolicies, applied
  in file-name order during Step 82.

## Troubleshooting

- **Nodes `NotReady` on `cilium-lab`:** expected until Cilium is installed (no CNI yet).
- **"too many open files" in Cilium or other Pods:** kind's known-issues page says to raise inotify limits
  on the Docker host. With OrbStack, the Docker host is OrbStack's VM; one way is a privileged container:
  `docker run --rm --privileged alpine sysctl -w fs.inotify.max_user_watches=524288 fs.inotify.max_user_instances=512`.
  See https://kind.sigs.k8s.io/docs/user/known-issues/
- **Kernel check (Cilium needs ≥ 5.10; netkit needs ≥ 6.8):** `docker run --rm alpine uname -r`.
- **Image pulls are slow:** the first `kind create cluster` downloads the node image (around 1 GB).
