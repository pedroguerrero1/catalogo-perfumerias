import { beforeEach, describe, expect, it, vi } from "vitest";
import { ErrorApi, llamarApi } from "./api";
import { obtenerPerfumeriaPublica } from "./perfumeriaPublicaService";

// Se reemplaza solo llamarApi: ErrorApi sigue siendo la clase real.
vi.mock("./api", async (importOriginal) => ({
  ...(await importOriginal()),
  llamarApi: vi.fn(),
}));

describe("obtenerPerfumeriaPublica", () => {
  beforeEach(() => {
    vi.mocked(llamarApi).mockReset();
  });

  it("pide la perfumería al endpoint público por slug y devuelve sus datos", async () => {
    vi.mocked(llamarApi).mockResolvedValue({ slug: "lumiere", nombre: "Perfumería Lumière" });

    const perfumeria = await obtenerPerfumeriaPublica("lumiere");

    expect(llamarApi).toHaveBeenCalledWith("/api/publico/lumiere");
    expect(perfumeria.nombre).toBe("Perfumería Lumière");
  });

  it("si la API responde 404 devuelve null", async () => {
    vi.mocked(llamarApi).mockRejectedValue(new ErrorApi({ status: 404, mensaje: "Perfumería no encontrada" }));

    expect(await obtenerPerfumeriaPublica("no-existe")).toBeNull();
  });

  it("un error que no es 404 se propaga: no se confunde con una perfumería inexistente", async () => {
    vi.mocked(llamarApi).mockRejectedValue(new ErrorApi({ status: 0, mensaje: "Sin conexión" }));

    await expect(obtenerPerfumeriaPublica("lumiere")).rejects.toMatchObject({ status: 0 });
  });

  it.each(["favicon.ico", "Lumiere", "-lumiere", "lumiere-", "lu--miere", "../admin", ""])(
    "con un texto que no puede ser un slug (%j) devuelve null sin llamar a la API",
    async (slug) => {
      expect(await obtenerPerfumeriaPublica(slug)).toBeNull();
      expect(llamarApi).not.toHaveBeenCalled();
    },
  );

  it("acepta slugs con números y guiones internos", async () => {
    vi.mocked(llamarApi).mockResolvedValue({ slug: "ambar-2" });

    await obtenerPerfumeriaPublica("ambar-2");

    expect(llamarApi).toHaveBeenCalledWith("/api/publico/ambar-2");
  });
});
