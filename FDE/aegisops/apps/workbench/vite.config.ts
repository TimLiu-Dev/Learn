import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react()],
  // The browser talks to one address only, so no CORS settings are needed.
  server: { proxy: { "/v1": "http://localhost:8000" } },
});
