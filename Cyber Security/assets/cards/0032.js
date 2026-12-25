(window.CARDS ??= {})["0032"] = [
  { q: "What must a security gate do when a scanner crashed?", a: "Stop, with a clear message. No result is not a good result." },
  { q: "What belongs to each silenced finding?", a: "Its id, the decision, a reason, an owner, and for accepted risks an end date. After that date it counts again." },
  { q: "Why must the id of a finding not contain the line number?", a: "Somebody adds a line above, and all old decisions are lost. Exception: hidden secrets, where otherwise a second key would be silent, too." },
  { q: "Who watches the gate itself?", a: "A pull request can change rules, triage list and workflow. These files need the approval of the security team, for example with CODEOWNERS." }
];
