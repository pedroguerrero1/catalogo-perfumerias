import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { listarProductos } from "@/services/productoPublicoService";
import InicioPerfumeria from "./page";

vi.mock("@/services/perfumeriaPublicaService", () => ({ obtenerPerfumeriaPublica: vi.fn() }));
vi.mock("@/services/productoPublicoService", () => ({ listarProductos: vi.fn() }));
vi.mock("next/navigation", () => ({
  notFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
}));

const SAUVAGE = {
  id: 1,
  nombre: "Sauvage",
  slug: "dior-sauvage-edp-100ml",
  marca: { id: 10, nombre: "Dior" },
  tipoProducto: { id: 20, nombre: "EDP" },
  mililitros: 100,
  precio: 189000,
  disponible: true,
};

// En Next 16 params y searchParams llegan como promesas.
const props = (slug, parametros = {}) => ({
  params: Promise.resolve({ slug }),
  searchParams: Promise.resolve(parametros),
});

const pagina = (contenido, totalPaginas = 1) => ({ contenido, totalPaginas, pagina: 0, tamanio: 24 });

describe("inicio de la perfumería", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockReset();
    vi.mocked(listarProductos).mockReset();
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue({
      nombre: "Perfumería Lumière",
      descripcion: "Perfumes importados y decants de diseñador.",
    });
  });

  it("muestra la portada y los productos de la primera página", async () => {
    vi.mocked(listarProductos).mockResolvedValue(pagina([SAUVAGE]));

    render(await InicioPerfumeria(props("lumiere")));

    expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("Perfumería Lumière");
    expect(screen.getByText("Perfumes importados y decants de diseñador.")).toBeTruthy();
    expect(screen.getByRole("link", { name: "Sauvage" })).toBeTruthy();
    // La URL empieza en 1; la API, en 0 (D-025).
    expect(listarProductos).toHaveBeenCalledWith("lumiere", { pagina: 0 });
  });

  it("?pagina=2 pide la segunda página a la API y muestra la paginación", async () => {
    vi.mocked(listarProductos).mockResolvedValue(pagina([SAUVAGE], 2));

    render(await InicioPerfumeria(props("lumiere", { pagina: "2" })));

    expect(listarProductos).toHaveBeenCalledWith("lumiere", { pagina: 1 });
    expect(screen.getByRole("link", { name: "Anterior" }).getAttribute("href")).toBe("/lumiere");
  });

  it("sin productos muestra la portada y un mensaje", async () => {
    vi.mocked(listarProductos).mockResolvedValue(pagina([], 0));

    render(await InicioPerfumeria(props("lumiere")));

    expect(screen.getByText("No hay productos para mostrar.")).toBeTruthy();
  });

  // Next renderiza el layout y la página en paralelo: la página no puede contar con que el layout ya cortó.
  it("si la perfumería no existe responde 404 sin pedir productos", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(null);

    await expect(InicioPerfumeria(props("no-existe"))).rejects.toThrow("NEXT_NOT_FOUND");
    expect(listarProductos).not.toHaveBeenCalled();
  });

  it("una página que no es un número válido responde 404 sin pedir productos", async () => {
    await expect(InicioPerfumeria(props("lumiere", { pagina: "abc" }))).rejects.toThrow("NEXT_NOT_FOUND");
    expect(listarProductos).not.toHaveBeenCalled();
  });

  it("una página después de la última responde 404", async () => {
    vi.mocked(listarProductos).mockResolvedValue(pagina([], 2));

    await expect(InicioPerfumeria(props("lumiere", { pagina: "3" }))).rejects.toThrow("NEXT_NOT_FOUND");
  });
});
