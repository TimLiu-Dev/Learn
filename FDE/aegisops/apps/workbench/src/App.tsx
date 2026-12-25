import { type FormEvent, useCallback, useEffect, useReducer, useRef, useState } from "react";
import { type Approval, askCopilot, decide, fetchApprovals, fetchOrders, type Order } from "./api";
import { emptyChat, updateChat } from "./chat";

const message = (error: unknown) => (error instanceof Error ? error.message : "Something went wrong.");

export function App() {
  // Local development only: paste a token from devtools.dev_login. A real customer signs in through their own
  // identity provider, and the token lives in an HttpOnly cookie that scripts cannot read.
  const [token, setToken] = useState("");
  if (!token) return <SignIn onToken={setToken} />;
  return (
    <main>
      <h1>AegisOps workbench</h1>
      <Copilot token={token} />
      <Approvals token={token} />
      <Orders token={token} />
    </main>
  );
}

function SignIn({ onToken }: { onToken: (token: string) => void }) {
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    onToken(String(new FormData(event.currentTarget).get("token")).trim());
  }
  return (
    <main>
      <h1>AegisOps workbench</h1>
      <form onSubmit={submit}>
        <label htmlFor="token">Development token</label>
        <input id="token" name="token" type="password" required />
        <button>Continue</button>
      </form>
    </main>
  );
}

function Copilot({ token }: { token: string }) {
  const [chat, send] = useReducer(updateChat, emptyChat);
  const running = useRef<AbortController>(null);
  useEffect(() => () => running.current?.abort(), []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const question = String(new FormData(event.currentTarget).get("question")).trim();
    if (!question) return;
    running.current?.abort(); // a new question replaces the old one
    const current = new AbortController();
    running.current = current;
    send({ type: "started" });
    try {
      for await (const next of askCopilot(token, question, current.signal)) {
        if (current.signal.aborted) return;
        send(next);
      }
      send({ type: "done" }); // a connection that ends without an answer counts as failed
    } catch (error) {
      if (!current.signal.aborted) send({ type: "error", message: message(error) });
    }
  }

  return (
    <section aria-labelledby="ask">
      <h2 id="ask">Ask the documents</h2>
      <form onSubmit={submit}>
        <label htmlFor="question">Question</label>
        <input id="question" name="question" maxLength={2000} />
        <button>Ask</button>
      </form>
      <div role="status">
        {chat.phase === "searching" && <p>Searching...</p>}
        {chat.phase === "writing" && <p>Found {chat.sources.length} sections. Writing an answer...</p>}
        {chat.phase === "abstained" && <p className="note">Not in the documents</p>}
        {chat.phase === "failed" && <p className="problem">{chat.text}</p>}
        {(chat.phase === "answered" || chat.phase === "abstained") && <p className="answer">{chat.text}</p>}
      </div>
      {chat.phase === "answered" && (
        <ul>
          {chat.sources.map((source) => (
            <li key={source.chunk_id}>{source.section}</li>
          ))}
        </ul>
      )}
    </section>
  );
}

function Approvals({ token }: { token: string }) {
  const [approvals, setApprovals] = useState<Approval[]>([]);
  const [problem, setProblem] = useState("");

  const load = useCallback(async () => {
    try {
      setApprovals(await fetchApprovals(token));
    } catch (error) {
      setProblem(message(error));
    }
  }, [token]);
  useEffect(() => void load(), [load]);

  async function choose(approval: Approval, approve: boolean) {
    setProblem("");
    try {
      await decide(token, approval.id, approve);
    } catch (error) {
      setProblem(message(error));
    }
    await load(); // someone else may have decided first, so always show the server's truth
  }

  return (
    <section aria-labelledby="approvals">
      <h2 id="approvals">Waiting for approval</h2>
      {problem && <p role="alert" className="problem">{problem}</p>}
      {approvals.length === 0 && <p>Nothing is waiting.</p>}
      <ul>
        {approvals.map((approval) => (
          <li key={approval.id}>
            Refund ${approval.arguments.amount_usd} for order {approval.arguments.order_id}, asked by {approval.requested_by}{" "}
            <button onClick={() => choose(approval, true)}>Approve and pay</button>{" "}
            <button onClick={() => choose(approval, false)}>Reject</button>
          </li>
        ))}
      </ul>
    </section>
  );
}

function Orders({ token }: { token: string }) {
  const [orders, setOrders] = useState<Order[]>([]);
  const [cursor, setCursor] = useState<string | null>(null);
  const [problem, setProblem] = useState("");

  useEffect(() => {
    let current = true;
    fetchOrders(token, null).then(
      (page) => {
        if (!current) return;
        setOrders(page.orders);
        setCursor(page.next_cursor);
      },
      (error) => current && setProblem(message(error)),
    );
    return () => {
      current = false;
    };
  }, [token]);

  async function loadMore() {
    try {
      const page = await fetchOrders(token, cursor);
      setOrders((shown) => [...shown, ...page.orders]);
      setCursor(page.next_cursor);
    } catch (error) {
      setProblem(message(error));
    }
  }

  return (
    <section aria-labelledby="orders">
      <h2 id="orders">Orders</h2>
      {problem && <p role="alert" className="problem">{problem}</p>}
      <table>
        <thead>
          <tr><th>Order</th><th>Status</th><th>Amount</th><th>Changed</th></tr>
        </thead>
        <tbody>
          {orders.map((order) => (
            <tr key={order.order_id}>
              <td>{order.order_id}</td>
              <td>{order.status}</td>
              <td>${Number(order.amount_usd).toFixed(2)}</td>
              <td>{new Date(order.updated_at_ms).toLocaleString()}</td>
            </tr>
          ))}
        </tbody>
      </table>
      {cursor && <button onClick={loadMore}>Show more</button>}
    </section>
  );
}
