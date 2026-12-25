(window.CARDS ??= {})["0028"] = [
  { q: "Which four questions review the deployment of a service?", a: "Identity: which rights does it have in the cloud? Network: who can reach it, and what can it reach? Image: what is inside, and from where? Runtime: what may the process do?" },
  { q: "Is a Kubernetes Secret encrypted?", a: "Not by default. It is stored unencrypted in etcd, and whoever may create pods in the namespace can read it. Switch on encryption, limit rights, or use an external secret store." },
  { q: "What is the default network rule between pods?", a: "Everything is allowed. A NetworkPolicy has to restrict it, first with a default deny, then with the few allowed ways." },
  { q: "Five settings for a pod that you always look for?", a: "runAsNonRoot true, allowPrivilegeEscalation false, capabilities drop ALL, seccompProfile RuntimeDefault, readOnlyRootFilesystem true. Plus no service account token if it is not used." },
  { q: "Why does an SSRF bug become much worse in the cloud?", a: "The service can ask for the keys of its own cloud identity. Small rights for this identity decide how bad it gets." }
];
