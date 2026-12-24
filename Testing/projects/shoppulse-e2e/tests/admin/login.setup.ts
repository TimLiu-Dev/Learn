import { expect, test as setup } from "@playwright/test";
import { AdminPage } from "../../pages/AdminPage.ts";
import { ADMIN_STATE, USERS } from "../../support/users.ts";

// Signs in once through the page and saves the browser storage. The admin tests start with it (see playwright.config.ts).
setup("sign in as admin", async ({ page }) => {
  const admin = new AdminPage(page);
  await admin.open();
  await admin.signIn(USERS.admin);
  await expect(admin.heading).toBeVisible();
  await page.context().storageState({ path: ADMIN_STATE });
});
