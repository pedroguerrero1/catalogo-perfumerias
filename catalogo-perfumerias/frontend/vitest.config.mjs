import { fileURLToPath } from "node:url";
import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

// Configuración de los tests (D-028). Next no participa: Vitest usa Vite para entender el JSX.
export default defineConfig({
  plugins: [react()],
  resolve: {
    // El mismo alias que jsconfig.json: "@/services/api" apunta a src/services/api.
    alias: { "@": fileURLToPath(new URL("./src", import.meta.url)) },
  },
  test: {
    // Simula el navegador (document, window, localStorage) dentro de Node.
    environment: "jsdom",
    setupFiles: ["./vitest.setup.js"],
  },
});
