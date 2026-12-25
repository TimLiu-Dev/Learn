(window.CARDS ??= {})["0019"] = [
  { q: "Which two questions does TLS answer about the server?", a: "Is the certificate signed by an authority that I trust? And does it belong to the name that I wanted? Both must be yes." },
  { q: "Why is a trust manager that accepts everything so bad?", a: "The traffic is still encrypted, but perhaps with the attacker. Everything looks fine, so nobody notices." },
  { q: "How do you let a debug build trust your test proxy?", a: "With debug-overrides in the network security configuration. It works only while debuggable is true, so it cannot reach the store." },
  { q: "What does certificate transparency bring?", a: "Certificates must appear in public logs, so a wrongly issued one is noticed. It is on by default for apps that target Android 17." },
  { q: "What is the price of certificate pinning?", a: "If all pinned keys change, the app cannot connect until users update. You need a backup key, an expiry plan, and a person who owns it." }
];
