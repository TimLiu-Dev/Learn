import { defineConfig, devices } from "@playwright/test";
import { ADMIN_STATE } from "./support/users.ts";

const baseURL = process.env.BASE_URL ?? "http://localhost:8080";
const desktopChrome = { ...devices["Desktop Chrome"], channel: process.env.CI ? undefined : "chrome", storageState: ADMIN_STATE };
const bug = process.env.BUG; // BUG=11 npx playwright test: runs the server with that seeded bug

export default defineConfig({
  testDir: "tests",
  fullyParallel: true,
  forbidOnly: !!process.env.CI, // a forgotten test.only must not turn CI green
  retries: process.env.CI ? 1 : 0, // a test that needs its retry is reported as "flaky": fix it, do not ignore it
  reporter: process.env.CI ? [["blob"], ["github"]] : [["list"], ["html", { open: "never" }]],
  use: {
    baseURL,
    channel: process.env.CI ? undefined : "chrome", // your own Chrome locally, Playwright's Chromium in CI
    trace: "retain-on-failure", // open it with: npx playwright show-trace <file>
  },
  projects: [
    { name: "setup", testMatch: /.*\.setup\.ts/ },
    { name: "api", testDir: "tests/api" }, // these tests never open a browser
    {
      name: "admin",
      testDir: "tests/admin",
      testIgnore: /.*\.setup\.ts/,
      dependencies: ["setup"],
      use: desktopChrome,
    },
    // SOLUTION=1 npx playwright test: also runs the model tests. Look only after your own try.
    ...(process.env.SOLUTION ? [{ name: "solution", testDir: "solution", dependencies: ["setup"], use: desktopChrome }] : []),
  ],
  // Starts PulseOrder with demo users. With BASE_URL you point the tests at a server that already runs somewhere else.
  webServer: process.env.BASE_URL ? undefined : {
    command: `./gradlew dev --console=plain ${bug ? `-Pbug=${bug}` : ""}`,
    cwd: "../pulseorder-spring-boot",
    url: `${baseURL}/api/catalog`,
    reuseExistingServer: !process.env.CI && !bug,
    timeout: 180_000,
    gracefulShutdown: { signal: "SIGTERM", timeout: 10_000 }, // lets the server stop its database
  },
});
