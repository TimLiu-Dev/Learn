(window.CARDS ??= {})["0020"] = [
  { q: "What may a deep link do without asking the user?", a: "Show something. Never change something: no payment, no joining, no login with a value from the link." },
  { q: "What is the danger of an intent inside an intent?", a: "Your app opens it with its own rights, so a stranger reaches your closed components. Build your own intent from a fixed list of targets instead." },
  { q: "How do you check whether an address belongs to you?", a: "Parse it, then compare scheme and host exactly. Never use startsWith, contains or endsWith without a dot on the text." },
  { q: "When may a WebView have a JavaScript interface?", a: "Only if it shows nothing but your own pages over https. Every page in this view can call the interface." },
  { q: "Which flag does a PendingIntent need, and why?", a: "FLAG_IMMUTABLE, and an explicit target. Otherwise the receiver can fill in or change parts, and it runs with your app's rights." }
];
