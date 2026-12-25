(window.CARDS ??= {})["0003"] = [
  { q: "What is a port, and what does an open port mean?", a: "A number that says which program on a machine gets the data. Open means that a program is listening there and accepts connections." },
  { q: "What is the difference between listening on 127.0.0.1 and on 0.0.0.0?", a: "127.0.0.1 accepts connections only from the same machine. 0.0.0.0 accepts them on every network the machine is connected to." },
  { q: "A port scan says closed for one port and filtered for another. What is the difference?", a: "Closed: the machine answered that nothing listens there. Filtered: no useful answer came back, usually because a firewall drops the packets." },
  { q: "In a log, what separates password guessing from a user who forgot a password?", a: "The pattern: many failures in a short time, often for many different accounts from one address. One success after them is the most important line." },
  { q: "Name three things a good security script does besides finding the problem.", a: "It stays inside the scope, it has a time limit for each connection, and its result can be repeated and explained." }
];
