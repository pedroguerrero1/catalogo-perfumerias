import { afterEach, describe, expect, it, vi } from "vitest";
import { urlDelSitio } from "./sitio";

describe("urlDelSitio", () => {
  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it("devuelve la URL de SITIO_URL", () => {
    vi.stubEnv("SITIO_URL", "https://catalogo.com");

    expect(urlDelSitio().href).toBe("https://catalogo.com/");
  });

  it("sin la variable falla con un mensaje que dice cuál falta", () => {
    vi.stubEnv("SITIO_URL", "");

    expect(() => urlDelSitio()).toThrow("SITIO_URL");
  });
});
