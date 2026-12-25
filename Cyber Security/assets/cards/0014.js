(window.CARDS ??= {})["0014"] = [
  { q: "Name the parts of a good finding.", a: "Title with the effect, severity with its vector, impact in the reader's words, steps to repeat, cause, fix, and how to test the fix." },
  { q: "What does a CVSS base score tell you, and what not?", a: "How severe the weakness is in general. It does not know your data, your protections or whether attackers use it. Severity is one part of risk." },
  { q: "CVSS 4.0: what is the difference between AC and AT?", a: "AC, attack complexity: the attacker must get past a protection. AT, attack requirements: something about the situation must fit, such as winning a race." },
  { q: "CVSS 4.0: what is the subsequent system?", a: "Everything outside of the vulnerable system that is hurt too. With SSRF, the vulnerable system is the preview service, and the subsequent one is the cloud account." },
  { q: "You find a vulnerability in a product by accident. What do you do?", a: "Stop at the smallest proof, change nothing, keep no data. Look for security.txt or a disclosure policy, report privately, agree on a date, and do not ask for money with a threat." }
];
