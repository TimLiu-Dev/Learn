(window.CARDS ??= {})["0002"] = [
  { q: "Which parts of an HTTP request can the user change?", a: "All of them: method, path, query, headers, cookies and body. The server must treat every part as untrusted input." },
  { q: "HTTPS is on. Why can a tester still read and change the traffic of their own app?", a: "TLS protects data between the two ends. The user is one of the ends, so they can put a proxy there and tell their device to trust it." },
  { q: "What do HttpOnly, Secure and SameSite do for a cookie?", a: "HttpOnly: scripts in the page cannot read it. Secure: it is sent only over HTTPS. SameSite: it limits sending on requests that come from other sites." },
  { q: "What is safe to keep in a cookie: a random session ID or role=user?", a: "The random session ID. The server looks up the user and the role itself. A readable role can be edited by the user." },
  { q: "What do Proxy and Repeater do in Burp Suite?", a: "Proxy records and stops traffic on its way. Repeater lets you change one recorded request and send it again and again." }
];
