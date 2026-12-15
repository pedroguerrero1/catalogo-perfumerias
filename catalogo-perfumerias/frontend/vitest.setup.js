import { afterEach } from "vitest";
import { cleanup } from "@testing-library/react";

// Desmonta lo que renderizó cada test, para que el siguiente empiece con la página vacía.
afterEach(() => {
  cleanup();
});
