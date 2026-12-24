import AxeBuilder from "@axe-core/playwright";
import { expect, test } from "@playwright/test";
import { AdminPage } from "../../pages/AdminPage.ts";

// axe finds only a part of all accessibility problems. Also use the page with the keyboard and a screen reader (lesson 0019).
test("the orders page has no problems that axe can find", async ({ page }) => {
  const admin = new AdminPage(page);
  await admin.open();
  await expect(admin.heading).toBeVisible();

  const result = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag21aa", "wcag22aa"]).analyze();

  expect(result.violations).toEqual([]);
});

test.fixme("the sign-in form has no problems that axe can find", async () => {});
test.fixme("an order can be cancelled with the keyboard only", async () => {});
