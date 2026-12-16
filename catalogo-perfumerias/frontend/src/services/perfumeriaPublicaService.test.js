import { beforeEach, describe, expect, it, vi } from "vitest";
import { llamarApiSiExiste } from "./api";
import { obtenerPerfumeriaPublica } from "./perfumeriaPublicaService";

// El 404 → null lo prueba api.test.js (llamarApiSiExiste).
vi.mock("./api", () => ({ llamarApiSiExiste: vi.fn() }));

describe("obtenerPerfumeriaPublica", () => {
  beforeEach(() => {
    vi.mocked(llamarApiSiExiste).mockReset();
  });

  it("pide la perfumería al endpoint público por slug y devuelve sus datos", async () => {
    vi.mocked(llamarApiSiExiste).mockResolvedValue({ slug: "lumiere", nombre: "Perfumería Lumière" });

    const perfumeria = await obtenerPerfumeriaPublica("lumiere");

    expect(llamarApiSiExiste).toHaveBeenCalledWith("/api/publico/lumiere");
    expect(perfumeria.nombre).toBe("Perfumería Lumière");
  });



  it.each(["favicon.ico", "Lumiere", "-lumiere", "lumiere-", "lu--miere", "../admin", ""])(
    "con un texto que no puede ser un slug (%j) devuelve null sin llamar a la API",
    async (slug) => {
      expect(await obtenerPerfumeriaPublica(slug)).toBeNull();
      expect(llamarApiSiExiste).not.toHaveBeenCalled();
    },
  );

  it("acepta slugs con números y guiones internos", async () => {
    vi.mocked(llamarApiSiExiste).mockResolvedValue({ slug: "ambar-2" });

    await obtenerPerfumeriaPublica("ambar-2");

    expect(llamarApiSiExiste).toHaveBeenCalledWith("/api/publico/ambar-2");
  });
});
