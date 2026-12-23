#!/usr/bin/env bash
# Creates the kind cluster and installs the platform. Safe to run again.
set -euo pipefail
cd "$(dirname "$0")"

GATEWAY_PLUGIN=v0.18.0
case "$(uname -m)" in
  arm64 | aarch64) arch=arm64 ;;
  *) arch=amd64 ;;
esac

clusters="$(kind get clusters 2>/dev/null)"
if ! grep -qx orders <<<"$clusters"; then
  kind create cluster --config kind.yaml --wait 120s
fi
kubectl config use-context kind-orders

helm upgrade --install envoy-gateway oci://docker.io/envoyproxy/gateway-helm --version v1.10.1 \
  --namespace envoy-gateway-system --create-namespace --wait
kubectl apply -f gateway.yaml

helm upgrade --install kps kube-prometheus-stack --version 96.9.4 \
  --repo https://prometheus-community.github.io/helm-charts \
  --namespace monitoring --create-namespace -f values-monitoring.yaml --wait --timeout 10m

helm upgrade --install argo-rollouts argo-rollouts --version 2.44.2 \
  --repo https://argoproj.github.io/argo-helm \
  --namespace argo-rollouts --create-namespace --wait \
  --set 'controller.trafficRouterPlugins[0].name=argoproj-labs/gatewayAPI' \
  --set "controller.trafficRouterPlugins[0].location=https://github.com/argoproj-labs/rollouts-plugin-trafficrouter-gatewayapi/releases/download/$GATEWAY_PLUGIN/gatewayapi-plugin-linux-$arch"

helm upgrade --install argocd argo-cd --version 10.20.13 \
  --repo https://argoproj.github.io/argo-helm \
  --namespace argocd --create-namespace -f values-argocd.yaml --wait --timeout 10m

for env in staging prod; do
  kubectl create namespace "$env" --dry-run=client -o yaml | kubectl apply -f -
  kubectl label namespace "$env" edge-access=true --overwrite
  # The database password never goes into Git. Capstone 2B replaces this with Vault.
  if ! kubectl -n "$env" get secret orders-db >/dev/null 2>&1; then
    kubectl -n "$env" create secret generic orders-db --from-literal=password="$(openssl rand -hex 16)"
  fi
done
echo "Platform ready."
