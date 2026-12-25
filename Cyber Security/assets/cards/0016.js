(window.CARDS ??= {})["0016"] = [
  { q: "What does the Android sandbox protect, and what not?", a: "It separates apps: each has its own user id and its own private files. It does not protect data that your app hands out itself, through an exported component, a log or a backup." },
  { q: "What does exported=\"true\" mean?", a: "Other apps on the phone may start or call this component. Treat everything it receives as input from a stranger." },
  { q: "How do two apps of the same company share something safely?", a: "With a permission of protection level signature. Android gives it only to apps signed with the same key." },
  { q: "You open an unknown manifest. What do you read first?", a: "Exported components and their permissions, then provider paths, backup rules, debuggable, cleartext traffic, and the list of requested permissions." },
  { q: "Is an exported component a vulnerability?", a: "Not by itself. The launcher must be exported. Ask what a foreign app can reach or change through it, and whether anything checks that." }
];
