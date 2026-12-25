(window.CARDS ??= {})["0009"] = [
  { q: "What do SQL, command and path injection have in common?", a: "Input is glued into a text that another program then interprets. The input stops being data and becomes instructions." },
  { q: "What is the real fix for SQL injection, and why?", a: "Parameters. The database receives the query and the values separately, so a value can never become a part of the query." },
  { q: "Which part of a query cannot be a parameter, and what do you do instead?", a: "Names and keywords, such as the column for ORDER BY. Choose from a fixed list in the code." },
  { q: "How do you call another program safely?", a: "Best not at all: use a library. If you must, pass a list of arguments without a shell, and prevent values that start with a dash." },
  { q: "How do you check a file path that contains user input?", a: "Resolve and normalise it first, then check that it is still inside the allowed folder. Better: store files under an ID that you create." }
];
