(window.CARDS ??= {})["0040"] = [
  { q: "Why check the Terraform plan, and not only the .tf files?", a: "The plan contains the final values: variables, modules and defaults are resolved. It shows what will really happen." },
  { q: "What do you do with \"known after apply\"?", a: "Do not treat it as safe. Report that this value could not be checked." },
  { q: "What must the message of a policy contain?", a: "The resource, the problem, and the repair in one line. Otherwise developers only learn to go around it." },
  { q: "Why does the state file need protection?", a: "It can contain secrets in readable form. Private storage, encrypted, few readers, never in Git." }
];
