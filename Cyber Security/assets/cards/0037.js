(window.CARDS ??= {})["0037"] = [
  { q: "In which order does a cloud decide about a request?", a: "Nothing is allowed by default. An Allow opens it. An explicit Deny always wins, wherever it is written." },
  { q: "Why is iam:PassRole with Resource * dangerous?", a: "Whoever may also start a machine or function can give it a stronger role, and act through it." },
  { q: "What is better than a stored access key?", a: "A role with short-lived credentials: for machines from the platform, for pipelines through OIDC, for people through single sign-on." },
  { q: "Where do you break a chain of rights?", a: "Where it costs least: name the exact role and service, instead of taking away the function from everybody." }
];
