import { describe, expect, it, vi } from "vitest";
import { llamarApi } from "./api";
import { obtenerDatosSitemap } from "./sitemapService";

vi.mock("./api", () => ({ llamarApi: vi.fn() }));

describe("obtenerDatosSitemap", () => {
  it("pide los datos al endpoint público del sitemap", async () => {
    vi.mocked(llamarApi).mockResolvedValue([]);

    await obtenerDatosSitemap();

    expect(llamarApi).toHaveBeenCalledWith("/api/publico/sitemap");
  });
});
