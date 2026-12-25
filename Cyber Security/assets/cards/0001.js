(window.CARDS ??= {})["0001"] = [
  { q: "What is the difference between authentication and authorization?", a: "Authentication: who are you? Authorization: may you do this, to this thing? A valid token answers only the first." },
  { q: "Why is hiding a button in the app not protection?", a: "The app runs on the attacker's side of the trust boundary. They can send the request without the app." },
  { q: "How do you spot a missing ownership check in a code review?", a: "Look for a lookup by an ID from the request, and ask where the caller's identity is used. If the answer is nowhere, you probably have a finding." },
  { q: "Which test catches broken access control, and which one never will?", a: "A test with a second user who must be refused catches it. A test where the owner succeeds never will. For writes, also check that nothing changed." },
  { q: "When do you answer 404, and when 403?", a: "404 when the caller may not even know that the object exists, with exactly the same reply as for a missing one. 403 when the caller may see the object but not do this." }
];
