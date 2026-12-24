import { expect, test } from "@playwright/test";
import { ShopApi } from "../support/shop-api.ts";

test("bo cannot read the order of ana", async ({ request }) => {
  const ana = await ShopApi.signIn(request, "ana");
  const bo = await ShopApi.signIn(request, "bo");
  const order = await ana.placedOrder();

  expect((await bo.get(`/api/orders/${order.id}`)).status()).toBe(404);
});

test("without a token an order is refused with 401", async ({ request }) => {
  const response = await request.post("/api/orders", {
    headers: { "Idempotency-Key": "no-token" },
    data: { items: [{ sku: "TEA-1", quantity: 1 }], promoCode: null },
  });
  expect(response.status()).toBe(401);
});

test("a customer cannot read the admin list", async ({ request }) => {
  const ana = await ShopApi.signIn(request, "ana");
  expect((await ana.get("/api/admin/orders")).status()).toBe(403);
});

test("quantity 0 is refused and the answer names the field", async ({ request }) => {
  const ana = await ShopApi.signIn(request, "ana");
  const response = await ana.order([{ sku: "TEA-1", quantity: 0 }]);

  expect(response.status()).toBe(400);
  expect(response.headers()["content-type"]).toContain("application/problem+json");
  expect((await response.json()).errors).toHaveProperty(["items[0].quantity"]);
});

test("a sold-out product (MUG-1) is refused with 409", async ({ request }) => {
  const ana = await ShopApi.signIn(request, "ana");
  expect((await ana.order([{ sku: "MUG-1", quantity: 1 }])).status()).toBe(409);
});

test("a promo code lowers the total", async ({ request }) => {
  const ana = await ShopApi.signIn(request, "ana");
  // 2 x 12.99 = 25.98. 10% is 2.598, rounded down to 2.59.
  const response = await ana.order([{ sku: "COFFEE-1", quantity: 2 }], { promoCode: "SAVE10" });
  expect(await response.json()).toMatchObject({ totalCents: 2_339 });
});

test("an order above 1000.00 is declined by the demo payment provider", async ({ request }) => {
  const ana = await ShopApi.signIn(request, "ana");
  expect((await ana.order([{ sku: "COFFEE-1", quantity: 99 }])).status()).toBe(402);
});
