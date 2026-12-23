import { fileURLToPath } from "node:url";
import react from "@vitejs/plugin-react";
import { defineConfig } from "vitest/config";

const folder = process.env.GYM ?? "exercises";

export default defineConfig({
  plugins: [react()],
  resolve: { alias: { "#gym": fileURLToPath(new URL(folder, import.meta.url)) } },
  test: { environment: "jsdom", globals: true, setupFiles: "./tests/setup.ts" },
});
