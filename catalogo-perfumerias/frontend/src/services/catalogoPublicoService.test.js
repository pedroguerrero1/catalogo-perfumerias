import { beforeEach, describe, expect, it, vi } from "vitest";
import { llamarApi } from "./api";
import { listarCategorias, listarMarcas } from "./catalogoPublicoService";

vi.mock("./api", () => ({ llamarApi: vi.fn() }));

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
});
