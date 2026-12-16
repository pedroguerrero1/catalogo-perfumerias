import { beforeEach, describe, expect, it, vi } from "vitest";
import { llamarApi, llamarApiSiExiste } from "./api";
import { listarProductos, obtenerProductoPublico } from "./productoPublicoService";

// El 404 → null lo prueba api.test.js (llamarApiSiExiste).
vi.mock("./api", () => ({ llamarApi: vi.fn(), llamarApiSiExiste: vi.fn() }));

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

describe("obtenerProductoPublico", () => {
  beforeEach(() => {
    vi.mocked(llamarApiSiExiste).mockReset();
  });

  it("pide el producto por slug dentro de la perfumería", async () => {
    vi.mocked(llamarApiSiExiste).mockResolvedValue({ id: 1, nombre: "Sauvage" });

    const producto = await obtenerProductoPublico("lumiere", "dior-sauvage-edp-100ml");

    expect(llamarApiSiExiste).toHaveBeenCalledWith("/api/publico/lumiere/productos/dior-sauvage-edp-100ml");
    expect(producto.nombre).toBe("Sauvage");
  });



  it("un texto que no puede ser un slug devuelve null sin llamar a la API", async () => {
    expect(await obtenerProductoPublico("lumiere", "Sauvage.jpg")).toBeNull();
    expect(llamarApiSiExiste).not.toHaveBeenCalled();
  });
});
