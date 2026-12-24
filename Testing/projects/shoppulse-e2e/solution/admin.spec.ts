import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";
import { AdminPage } from "../pages/AdminPage.ts";
import { ShopApi } from "../support/shop-api.ts";
import { USERS } from "../support/users.ts";

test.describe("signed out", () => {
  test.use({ storageState: { cookies: [], origins: [] } });

  test("a customer who signs in here is refused", async ({ page }) => {
    const admin = new AdminPage(page);
    await admin.open();
    await admin.signIn(USERS.ana);

    await expect(admin.message).toHaveText("This account is not an admin.");
    await expect(admin.heading).toBeHidden();
  });

  test("a wrong password shows a message", async ({ page }) => {
    const admin = new AdminPage(page);
    await admin.open();
    await admin.signIn({ username: "admin", password: "wrong" });

    await expect(admin.message).toHaveText("Wrong user name or password.");
  });

  test("the sign-in form has no problems that axe can find", async ({ page }) => {
    await new AdminPage(page).open();
    await expect(page.getByRole("button", { name: "Sign in" })).toBeVisible();

    expect((await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag21aa", "wcag22aa"]).analyze()).violations).toEqual([]);
  });
});

test("signing out hides the orders, also after a reload", async ({ page }) => {
  const admin = new AdminPage(page);
  await admin.open();
  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(admin.heading).toBeHidden();

  await page.reload();

  await expect(page.getByRole("button", { name: "Sign in" })).toBeVisible();
  await expect(admin.heading).toBeHidden();
});

test("when the server answers 500, the page shows a message", async ({ page }) => {
  await page.route("**/api/admin/orders", (route) => route.fulfill({ status: 500, json: { detail: "Something broke" } }));
  const admin = new AdminPage(page);
  await admin.open();

  await expect(admin.message).toHaveText("Something broke");
});

test("an order can be cancelled with the keyboard only", async ({ page, request }) => {
  const order = await (await ShopApi.signIn(request, "ana")).placedOrder();
  const admin = new AdminPage(page);
  await admin.open();
  const cancel = page.getByRole("button", { name: `Cancel order ${order.id}` });
  await expect(cancel).toBeVisible();

  // Tab until the button has the focus. The list is long, so give up after 200 steps.
  for (let i = 0; i < 200 && !(await cancel.evaluate((b) => b === document.activeElement)); i++) await page.keyboard.press("Tab");
  await expect(cancel).toBeFocused();
  await page.keyboard.press("Enter");

  await expect(admin.order(order.id)).toContainText("CANCELLED");
});
