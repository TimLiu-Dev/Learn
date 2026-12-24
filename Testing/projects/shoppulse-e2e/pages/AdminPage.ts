import type { Locator, Page } from "@playwright/test";

/** Page object: the only place that knows how the admin page is built. Tests say what they want, not how to click. */
export class AdminPage {
  readonly heading: Locator;
  readonly message: Locator;

  constructor(readonly page: Page) {
    this.heading = page.getByRole("heading", { name: "Orders", exact: true });
    this.message = page.getByRole("alert");
  }

  async open() {
    await this.page.goto("/admin/index.html");
  }

  async signIn(user: { username: string; password: string }) {
    await this.page.getByLabel("User name").fill(user.username);
    await this.page.getByLabel("Password").fill(user.password);
    await this.page.getByRole("button", { name: "Sign in" }).click();
  }

  /** The table row of one order. */
  order(id: string): Locator {
    return this.page.getByRole("row").filter({ hasText: id });
  }

  async cancel(id: string) {
    await this.page.getByRole("button", { name: `Cancel order ${id}` }).click();
  }
}
