import { afterEach, describe, expect, it, vi } from "vitest";
import robots from "./robots";

describe("robots", () => {
  afterEach(() => {
    vi.unstubAllEnvs();
  });

  it("deja rastrear todo menos el panel y apunta al sitemap del sitio", () => {
    vi.stubEnv("SITIO_URL", "https://catalogo.test/");

    expect(robots()).toEqual({
      rules: { userAgent: "*", allow: "/", disallow: "/admin" },
      sitemap: "https://catalogo.test/sitemap.xml",
    });
  });
});
