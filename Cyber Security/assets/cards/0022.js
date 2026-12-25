(window.CARDS ??= {})["0022"] = [
  { q: "What can tamper protection in an app achieve?", a: "It costs an attacker time and stops simple copies. It cannot stop someone who controls the phone. Never let the safety of data depend on it." },
  { q: "Who evaluates a Play Integrity verdict?", a: "Your server. The app only carries the token. A check inside the app could be removed together with the app's other checks." },
  { q: "What does the requestHash do?", a: "It binds the verdict to one request. Without it, a good verdict could be used for a different payment." },
  { q: "The integrity service has an outage. What do you do?", a: "Decide beforehand, per action. Reading goes on. Risky actions ask for an extra step. Never lock out all users because of a missing signal." },
  { q: "Name two differences between iOS and Android for a tester.", a: "On iOS, secrets live in the Keychain, which may survive removing the app. Encrypted traffic is enforced by App Transport Security, with exceptions in Info.plist." }
];
