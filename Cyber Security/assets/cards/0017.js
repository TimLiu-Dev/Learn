(window.CARDS ??= {})["0017"] = [
  { q: "What does R8 hide, and what not?", a: "It removes unused code and shortens names. Text in quotes, resources, assets, the manifest and calls to Android stay readable." },
  { q: "How do you test whether a string in an app is a secret?", a: "Ask: what can a stranger do with it? If it gives rights or costs money, it must not be in the app. If it only names something, such as a client id, it may stay." },
  { q: "A key was shipped in a release. What is the first step?", a: "Make the old key worthless: replace it on the server. Removing it from the next version is not enough, because old versions stay available." },
  { q: "How does an app use a paid service without holding its key?", a: "It asks your own server. The server knows the user, checks limits, and calls the service with the key." },
  { q: "Why keep the mapping file of each release?", a: "It translates shortened names back, so you can read crash reports. Store it privately, because it would help others in the same way." }
];
