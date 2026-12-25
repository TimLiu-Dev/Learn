(window.CARDS ??= {})["0008"] = [
  { q: "BOLA, BFLA, BOPLA: what does each one mean?", a: "BOLA: access to a wrong object. BFLA: use of a function that is not yours, such as an admin action. BOPLA: reading or writing a field that is not yours." },
  { q: "What does deny by default mean in code?", a: "The policy returns false unless a rule clearly allows it. A new route, role or field is closed until somebody opens it." },
  { q: "How do you prevent mass assignment?", a: "Accept a small input class with only the fields that the user may change, and copy these one by one. Never map the request onto the database entity." },
  { q: "Where does the tenant ID come from?", a: "From the verified login, never from the request. Every query filters by it, best in one central place." },
  { q: "Why do you test authorization with a table?", a: "Every role times every action gives all cases. The forbidden ones are the majority, and those are the ones people forget." }
];
