(window.CARDS ??= {})["0012"] = [
  { q: "What is a race condition in a money feature?", a: "Check and change are two steps. Two requests at the same moment both pass the check, before either one has made its change." },
  { q: "How do you fix check-then-act in a database?", a: "Make it one step: UPDATE ... WHERE balance >= amount, and look at the number of changed rows. Or lock the row, or let a unique index refuse the second one." },
  { q: "What is an idempotency key?", a: "A value that the client creates once per intention, such as one tap on Pay. The server stores it with the result, so a repeated request gets the same result and causes no second payment." },
  { q: "What does failing closed mean?", a: "When a check cannot be done, the answer is no. An exception, a timeout or a missing value must never lead to access." },
  { q: "Why do scanners miss business logic bugs?", a: "Every single request looks valid. Only somebody who knows the rules of the product sees that the result is wrong." }
];
