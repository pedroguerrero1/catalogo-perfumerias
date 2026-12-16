import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { obtenerDatosSitemap } from "@/services/sitemapService";
import sitemap from "./sitemap";

vi.mock("@/services/sitemapService", () => ({ obtenerDatosSitemap: vi.fn() }));

describe("sitemap", () => {
  beforeEach(() => {
    vi.stubEnv("SITIO_URL", "https://catalogo.test");
  });

  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it("lista el inicio, las categorías y los productos de cada perfumería con URLs absolutas", async () => {
    vi.mocked(obtenerDatosSitemap).mockResolvedValue([
      {
        slug: "ambar",
        categorias: [],
        productos: [{ slug: "body-splash-vainilla-250ml", actualizado: "2026-12-01" }],
      },
      {
        slug: "lumiere",
        categorias: ["decants", "perfumes"],
        productos: [{ slug: "dior-sauvage-edp-100ml", actualizado: "2026-12-10" }],
      },
    ]);

    expect(await sitemap()).toEqual([
      { url: "https://catalogo.test/ambar" },
      { url: "https://catalogo.test/ambar/productos/body-splash-vainilla-250ml", lastModified: "2026-12-01" },
      { url: "https://catalogo.test/lumiere" },
      { url: "https://catalogo.test/lumiere/categorias/decants" },
      { url: "https://catalogo.test/lumiere/categorias/perfumes" },
      { url: "https://catalogo.test/lumiere/productos/dior-sauvage-edp-100ml", lastModified: "2026-12-10" },
    ]);
  });

  it("sin perfumerías activas queda vacío", async () => {
    vi.mocked(obtenerDatosSitemap).mockResolvedValue([]);

    expect(await sitemap()).toEqual([]);
  });
});
