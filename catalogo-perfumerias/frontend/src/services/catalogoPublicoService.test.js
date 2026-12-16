import { beforeEach, describe, expect, it, vi } from "vitest";
import { ErrorApi, llamarApi } from "./api";
import { listarCategorias, listarMarcas, obtenerCategoriaPublica } from "./catalogoPublicoService";

// Se reemplaza solo llamarApi: ErrorApi sigue siendo la clase real.
vi.mock("./api", async (importOriginal) => ({
  ...(await importOriginal()),
  llamarApi: vi.fn(),
}));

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
    it("pide la categoría por slug dentro de la perfumería", async () => {
      vi.mocked(llamarApi).mockResolvedValue({ id: 31, nombre: "Decants", slug: "decants" });

      const categoria = await obtenerCategoriaPublica("lumiere", "decants");

      expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere/categorias/decants");
      expect(categoria.nombre).toBe("Decants");
    });

    it("si la API responde 404 devuelve null", async () => {
      vi.mocked(llamarApi).mockRejectedValue(new ErrorApi({ status: 404, mensaje: "Categoría no encontrada" }));

      expect(await obtenerCategoriaPublica("lumiere", "no-existe")).toBeNull();
    });

    it("un error que no es 404 se propaga", async () => {
      vi.mocked(llamarApi).mockRejectedValue(new ErrorApi({ status: 0, mensaje: "Sin conexión" }));

      await expect(obtenerCategoriaPublica("lumiere", "perfumes")).rejects.toMatchObject({ status: 0 });
    });

    it("un texto que no puede ser un slug devuelve null sin llamar a la API", async () => {
      expect(await obtenerCategoriaPublica("lumiere", "Perfumes")).toBeNull();
      expect(llamarApi).not.toHaveBeenCalled();
    });
  });
});
