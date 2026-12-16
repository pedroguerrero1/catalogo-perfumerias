import { beforeEach, describe, expect, it, vi } from "vitest";
import { ErrorApi, llamarApi } from "./api";
import { listarProductos, obtenerProductoPublico } from "./productoPublicoService";

// Se reemplaza solo llamarApi: ErrorApi sigue siendo la clase real.
vi.mock("./api", async (importOriginal) => ({
  ...(await importOriginal()),
  llamarApi: vi.fn(),
}));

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
    vi.mocked(llamarApi).mockReset();
  });

  it("pide el producto por slug dentro de la perfumería", async () => {
    vi.mocked(llamarApi).mockResolvedValue({ id: 1, nombre: "Sauvage" });

    const producto = await obtenerProductoPublico("lumiere", "dior-sauvage-edp-100ml");

    expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere/productos/dior-sauvage-edp-100ml");
    expect(producto.nombre).toBe("Sauvage");
  });

  it("si la API responde 404 (no existe o está inactivo) devuelve null", async () => {
    vi.mocked(llamarApi).mockRejectedValue(new ErrorApi({ status: 404, mensaje: "Producto no encontrado" }));

    expect(await obtenerProductoPublico("lumiere", "dior-alien-edp-60ml")).toBeNull();
  });

  it("un error que no es 404 se propaga", async () => {
    vi.mocked(llamarApi).mockRejectedValue(new ErrorApi({ status: 500, mensaje: "Error" }));

    await expect(obtenerProductoPublico("lumiere", "dior-sauvage-edp-100ml")).rejects.toMatchObject({ status: 500 });
  });

  it("un texto que no puede ser un slug devuelve null sin llamar a la API", async () => {
    expect(await obtenerProductoPublico("lumiere", "Sauvage.jpg")).toBeNull();
    expect(llamarApi).not.toHaveBeenCalled();
  });
});
