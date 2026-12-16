import { beforeEach, describe, expect, it, vi } from "vitest";
import { llamarApi, llamarApiSiExiste } from "./api";
import { listarCategorias, listarMarcas, obtenerCategoriaPublica } from "./catalogoPublicoService";

// El 404 → null lo prueba api.test.js (llamarApiSiExiste).
vi.mock("./api", () => ({ llamarApi: vi.fn(), llamarApiSiExiste: vi.fn() }));

describe("catalogoPublicoService", () => {
  beforeEach(() => {
    vi.mocked(llamarApi).mockReset();
    vi.mocked(llamarApi).mockResolvedValue([]);
  });

  it("listarCategorias pide las categorías públicas de la perfumería", async () => {
    await listarCategorias("lumiere");

    expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere/categorias");
  });

  it("listarMarcas pide las marcas públicas de la perfumería", async () => {
    await listarMarcas("lumiere");

    expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere/marcas");
  });

  describe("obtenerCategoriaPublica", () => {
    beforeEach(() => {
      vi.mocked(llamarApiSiExiste).mockReset();
    });

    it("pide la categoría por slug dentro de la perfumería", async () => {
      vi.mocked(llamarApiSiExiste).mockResolvedValue({ id: 31, nombre: "Decants", slug: "decants" });

      const categoria = await obtenerCategoriaPublica("lumiere", "decants");

      expect(llamarApiSiExiste).toHaveBeenCalledWith("/api/publico/lumiere/categorias/decants");
      expect(categoria.nombre).toBe("Decants");
    });



    it("un texto que no puede ser un slug devuelve null sin llamar a la API", async () => {
      expect(await obtenerCategoriaPublica("lumiere", "Perfumes")).toBeNull();
      expect(llamarApiSiExiste).not.toHaveBeenCalled();
    });
  });
});
