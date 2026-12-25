"""Compares what each service can reach with what it needs.   python3 starter/guard.py     exit code 1: blocked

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
import sys
from pathlib import Path

WORKLOADS = {"pods", "deployments", "daemonsets", "statefulsets", "replicasets", "jobs", "cronjobs"}


def load(folder):
    return {name: json.loads((Path(folder) / f"{name}.json").read_text()) for name in ("cluster", "cloud", "needs")}


def reach(world, service):
    """{asset: the shortest way to it}, for example {"db": ["pod splitsafe/api", "secret splitsafe/db-password", "db"]}.
    service is the name of a Deployment, or "internet"."""
    return {}


def guard(world):
    """Sorted list of texts. An empty list means: go.
      "SERVICE: too much: ASSET (way > way > ASSET)"    it reaches more than it needs
      "SERVICE: missing: ASSET"                         it needs this, but does not reach it. The app would be broken
      "SERVICE: not in needs.json"                      a Deployment that nobody has thought about
      "SERVICE: does not exist"                         in needs.json, but there is no Deployment (except for internet)
      "network: way > way > db"                         a path from the internet to db. Wanted: load-balancer on 443
    """
    return []


if __name__ == "__main__":
    problems = guard(load(Path(__file__).parent / "world"))
    print("\n".join(problems) or "Every service reaches exactly what it needs.")
    sys.exit(1 if problems else 0)
