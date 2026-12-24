// A small page on purpose: it exists so that Playwright has something real to test.
const TOKEN = "pulseorder.admin.token";
const byId = (id) => document.getElementById(id);
const loginForm = byId("login");
const rows = document.querySelector("tbody");

function say(text) { byId("message").textContent = text; }

function show() {
  const signedIn = localStorage.getItem(TOKEN) !== null;
  loginForm.hidden = signedIn;
  byId("orders").hidden = !signedIn;
  if (signedIn) loadOrders();
}

async function api(path, options = {}) {
  const response = await fetch(path, { ...options, headers: { Authorization: "Bearer " + localStorage.getItem(TOKEN) } });
  if (response.status === 401 || response.status === 403) {
    localStorage.removeItem(TOKEN);
    show();
    throw new Error(response.status === 403 ? "This account is not an admin." : "Please sign in again.");
  }
  const body = await response.json();
  if (!response.ok) throw new Error(body.detail);
  return body;
}

async function loadOrders() {
  try {
    const orders = await api("/api/admin/orders");
    rows.replaceChildren(...orders.map(toRow));
  } catch (e) { say(e.message); }
}

function toRow(order) {
  const row = document.createElement("tr");
  row.dataset.orderId = order.id;
  for (const text of [order.id, order.customerId, order.itemCount, (order.totalCents / 100).toFixed(2), order.status]) {
    row.insertCell().textContent = text;
  }
  const action = row.insertCell();
  if (order.status === "PAID") {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = "Cancel";
    button.setAttribute("aria-label", "Cancel order " + order.id);
    button.addEventListener("click", () => cancel(order.id));
    action.append(button);
  }
  return row;
}

async function cancel(id) {
  try {
    await api(`/api/admin/orders/${id}/cancel`, { method: "POST" });
    say("");
  } catch (e) { say(e.message); }
  await loadOrders();
}

loginForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  // Only the dev server has this address. A real company uses its identity provider here.
  const response = await fetch("/dev/login", {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(Object.fromEntries(new FormData(loginForm))),
  });
  if (!response.ok) return say("Wrong user name or password.");
  say("");
  localStorage.setItem(TOKEN, (await response.json()).token);
  loginForm.reset();
  show();
});

byId("refresh").addEventListener("click", loadOrders);
byId("logout").addEventListener("click", () => { localStorage.removeItem(TOKEN); show(); });
show();
