import { randomUUID } from "node:crypto";
import { expect, type APIRequestContext } from "@playwright/test";
import { USERS } from "./users.ts";

export type Order = { id: string; status: string; totalCents: number };
export type Item = { sku: string; quantity: number };

/** Talks to the PulseOrder API as one signed-in user. */
export class ShopApi {
  private constructor(private readonly request: APIRequestContext, private readonly token: string) {}

  static async signIn(request: APIRequestContext, user: keyof typeof USERS): Promise<ShopApi> {
    const response = await request.post("/dev/login", { data: USERS[user] });
    expect(response.status()).toBe(200);
    return new ShopApi(request, (await response.json()).token);
  }

  /** Returns the raw response, so a test can also check errors. */
  order(items: Item[], options: { key?: string; promoCode?: string } = {}) {
    return this.request.post("/api/orders", {
      headers: { ...this.auth(), "Idempotency-Key": options.key ?? randomUUID() },
      data: { items, promoCode: options.promoCode ?? null },
    });
  }

  /** For tests that only need some order to work with. */
  async placedOrder(items: Item[] = [{ sku: "TEA-1", quantity: 1 }]): Promise<Order> {
    const response = await this.order(items);
    expect(response.status()).toBe(201);
    return response.json();
  }

  get(path: string) {
    return this.request.get(path, { headers: this.auth() });
  }

  private auth() {
    return { Authorization: `Bearer ${this.token}` };
  }
}
