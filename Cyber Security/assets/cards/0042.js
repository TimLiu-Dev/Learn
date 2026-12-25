(window.CARDS ??= {})["0042"] = [
  { q: "Which question do you ask about each service of a deployment?", a: "An attacker has taken it over. Which data can they reach now, and is it exactly what the service needs?" },
  { q: "Why is \"too little\" also a finding?", a: "The app would be broken, and somebody would then quickly give it far too many rights." },
  { q: "A service with small rights runs in a privileged pod. What can it reach?", a: "Everything that other pods on the same machine can reach. The privilege makes the small rights worthless." },
  { q: "How does a good design help the detection?", a: "It says what each account needs. Everything else is worth a look, also a refused try." }
];
