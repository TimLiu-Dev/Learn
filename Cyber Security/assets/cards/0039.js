(window.CARDS ??= {})["0039"] = [
  { q: "Why is \"may create pods\" a strong right?", a: "A pod can use any service account and mount any Secret of its namespace. So this person has these rights, too." },
  { q: "Which settings lead out of a pod to the machine?", a: "privileged, hostPath, hostNetwork, hostPID, and added capabilities such as SYS_ADMIN." },
  { q: "What does an admission policy do?", a: "It checks each object before the cluster accepts it. In that way, a rule counts for everybody, and not only in the pipeline." },
  { q: "How do you introduce a strict policy without breaking everything?", a: "First only warn and audit, repair what shows up, then enforce. Namespace by namespace." }
];
