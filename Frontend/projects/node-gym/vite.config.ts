import { fileURLToPath } from "node:url";
import { defineConfig } from "vitest/config";

const folder = process.env.GYM ?? "exercises";

export default defineConfig({
  resolve: { alias: { "#gym": fileURLToPath(new URL(folder, import.meta.url)) } },
  test: { globals: true },
});
