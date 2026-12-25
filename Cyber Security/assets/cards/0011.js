(window.CARDS ??= {})["0011"] = [
  { q: "What is SSRF, and why is it dangerous in the cloud?", a: "An attacker makes your server send a request to an address of their choice. The server can reach internal systems, such as the metadata service at 169.254.169.254, which may give out cloud credentials." },
  { q: "How do you fetch a URL from a user safely, when any website is allowed?", a: "Only https, resolve the name, refuse every address that is not public, connect to exactly the address you checked, and repeat all of this for each redirect. Plus a network rule." },
  { q: "Why is a check of the file name or Content-Type not enough for uploads?", a: "Both are chosen by the client. Check the content, make a new image from it, choose your own name, and serve it from another domain." },
  { q: "What is XXE, and how do you stop it in Java?", a: "An XML document asks the parser to load other files or addresses. Forbid DOCTYPE: set the feature disallow-doctype-decl to true." },
  { q: "Why should you never deserialize untrusted data with ObjectInputStream?", a: "The data decides which classes are created, and their code runs while reading. Use JSON with your own small classes." }
];
