import type { CopilotEvent } from "./chat";
import { readEvents } from "./sse";

export type Order = { order_id: string; amount_usd: string | number; status: string; updated_at_ms: number };
export type OrderPage = { orders: Order[]; next_cursor: string | null };
export type Approval = {
  id: string;
  arguments: { order_id: string; amount_usd: string };
  requested_by: string;
};

export class ApiError extends Error {
  constructor(readonly status: number) {
    super(status === 401 ? "Sign in again." : status === 403 ? "You may not do this." : `Request failed (${status}).`);
  }
}

async function request(token: string, path: string, init: RequestInit = {}): Promise<Response> {
  const response = await fetch(path, {
    ...init,
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json" },
  });
  if (!response.ok) throw new ApiError(response.status);
  return response;
}

export async function fetchOrders(token: string, cursor: string | null): Promise<OrderPage> {
  const query = cursor ? `?cursor=${encodeURIComponent(cursor)}` : "";
  return (await request(token, `/v1/orders${query}`)).json();
}

export async function fetchApprovals(token: string): Promise<Approval[]> {
  return (await request(token, "/v1/approvals")).json();
}

export async function decide(token: string, id: string, approve: boolean): Promise<void> {
  await request(token, `/v1/approvals/${id}/decision`, { method: "POST", body: JSON.stringify({ approve }) });
}

export async function* askCopilot(token: string, question: string, signal: AbortSignal): AsyncGenerator<CopilotEvent> {
  const response = await request(token, "/v1/copilot/query", {
    method: "POST",
    body: JSON.stringify({ question }),
    signal,
  });
  if (response.body) yield* readEvents<CopilotEvent>(response.body);
}
