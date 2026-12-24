import { expect, test } from "@playwright/test";
import { AdminPage } from "../../pages/AdminPage.ts";
import { ShopApi } from "../../support/shop-api.ts";

test("an admin can cancel an order", { tag: "@smoke" }, async ({ page, request }) => {
  // Arrange through the API: faster and more stable than clicking an order together.
  const ana = await ShopApi.signIn(request, "ana");
  const order = await ana.placedOrder();
  const admin = new AdminPage(page);
  await admin.open();
  await expect(admin.order(order.id)).toContainText("PAID");

  await admin.cancel(order.id);

  await expect(admin.order(order.id)).toContainText("CANCELLED"); // expect() waits, so no sleep is needed
  await expect(admin.order(order.id).getByRole("button")).toHaveCount(0);
  // The page could lie, so ask the API as well.
  expect(await (await ana.get(`/api/orders/${order.id}`)).json()).toMatchObject({ status: "CANCELLED" });
});

// Your turn. Replace test.fixme(...) with test(...) and write the body.
test.fixme("a customer who signs in here is refused", async () => {
  // Start without the saved admin: test.use({ storageState: { cookies: [], origins: [] } }) inside a test.describe
});
test.fixme("a wrong password shows a message", async () => {});
test.fixme("signing out hides the orders, also after a reload", async () => {});
test.fixme("when the server answers 500, the page shows a message", async () => {
  // page.route() can answer instead of the server (lesson 0018)
});
