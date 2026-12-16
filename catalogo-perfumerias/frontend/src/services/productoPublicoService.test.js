import { beforeEach, describe, expect, it, vi } from "vitest";
import { llamarApi } from "./api";
import { listarProductos } from "./productoPublicoService";

vi.mock("./api", () => ({ llamarApi: vi.fn() }));

describe("listarProductos", () => {
  beforeEach(() => {
    vi.mocked(llamarApi).mockReset();
    vi.mocked(llamarApi).mockResolvedValue({ contenido: [], totalPaginas: 0 });
  });

  it("sin parámetros pide el listado sin query string", async () => {
    await listarProductos("lumiere");

    expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere/productos");
  });

  it("manda los parámetros con valor y saltea los vacíos", async () => {
    await listarProductos("lumiere", { pagina: 0, buscar: "", marca: undefined, genero: null, orden: "PRECIO_ASC" });

    // pagina 0 sí se manda: es un valor, no un parámetro vacío.
    expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere/productos?pagina=0&orden=PRECIO_ASC");
  });

  it("codifica el texto de búsqueda", async () => {
    await listarProductos("lumiere", { buscar: "acqua di giò & 100%" });

    expect(llamarApi).toHaveBeenCalledWith(
      "/api/publico/lumiere/productos?buscar=acqua+di+gi%C3%B2+%26+100%25",
    );
  });
});
