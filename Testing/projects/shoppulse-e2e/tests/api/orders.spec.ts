import { randomUUID } from "node:crypto";
import { expect, test } from "@playwright/test";
import { ShopApi } from "../../support/shop-api.ts";

test("everyone can read the catalog", { tag: "@smoke" }, async ({ request }) => {
  const response = await request.get("/api/catalog");

  expect(response.status()).toBe(200);
  expect(await response.json()).toContainEqual({ sku: "TEA-1", name: "Green tea", priceCents: 450 });
});

test("a customer places an order and reads it back", { tag: "@smoke" }, async ({ request }) => {
  const ana = await ShopApi.signIn(request, "ana");

  const created = await ana.order([{ sku: "TEA-1", quantity: 2 }, { sku: "HONEY-1", quantity: 1 }]);

  expect(created.status()).toBe(201);
  const order = await created.json();
  expect(order).toMatchObject({ status: "PAID", totalCents: 1_799 });
  expect(await (await ana.get(`/api/orders/${order.id}`)).json()).toEqual(order);
});

test("sending the same key again returns the same order", async ({ request }) => {
  const ana = await ShopApi.signIn(request, "ana");
  const key = randomUUID();

  const first = await (await ana.order([{ sku: "TEA-1", quantity: 1 }], { key })).json();
  const second = await (await ana.order([{ sku: "TEA-1", quantity: 1 }], { key })).json();

  expect(second).toEqual(first);
});

// Your turn. Replace test.fixme(...) with test(...) and write the body.
test.fixme("bo cannot read the order of ana", async () => {});
test.fixme("without a token an order is refused with 401", async () => {});
test.fixme("a customer cannot read the admin list", async () => {});
test.fixme("quantity 0 is refused and the answer names the field", async () => {});
test.fixme("a sold-out product (MUG-1) is refused with 409", async () => {});
test.fixme("a promo code lowers the total", async () => {});
test.fixme("an order above 1000.00 is declined by the demo payment provider", async () => {});
