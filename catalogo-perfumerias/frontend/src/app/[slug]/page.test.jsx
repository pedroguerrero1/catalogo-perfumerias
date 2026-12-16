import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { listarCategorias, listarMarcas } from "@/services/catalogoPublicoService";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { listarProductos } from "@/services/productoPublicoService";
import InicioPerfumeria, { generateMetadata } from "./page";

vi.mock("@/services/perfumeriaPublicaService", () => ({ obtenerPerfumeriaPublica: vi.fn() }));
vi.mock("@/services/productoPublicoService", () => ({ listarProductos: vi.fn() }));
vi.mock("@/services/catalogoPublicoService", () => ({ listarCategorias: vi.fn(), listarMarcas: vi.fn() }));
// notFound() y redirect() cortan el render lanzando una excepción; acá se imita con errores reconocibles.
vi.mock("next/navigation", () => ({
  notFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
  redirect: vi.fn((url) => {
    throw new Error(`NEXT_REDIRECT ${url}`);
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

const pagina = (contenido, totalPaginas = 1) => ({
  contenido,
  totalPaginas,
  totalElementos: contenido.length,
  pagina: 0,
  tamanio: 24,
});

describe("inicio de la perfumería", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockReset();
    vi.mocked(listarProductos).mockReset();
    vi.mocked(listarMarcas).mockResolvedValue([{ id: 10, nombre: "Dior" }]);
    vi.mocked(listarCategorias).mockResolvedValue([{ id: 30, nombre: "Perfumes", slug: "perfumes" }]);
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

  it("pasa a la API solo los filtros válidos y muestra cuántos resultados hay", async () => {
    vi.mocked(listarProductos).mockResolvedValue(pagina([SAUVAGE]));

    render(await InicioPerfumeria(props("lumiere", { buscar: "sauv", marca: "10", orden: "PRECIO_ASC" })));

    expect(listarProductos).toHaveBeenCalledWith("lumiere", {
      buscar: "sauv",
      marca: "10",
      orden: "PRECIO_ASC",
      pagina: 0,
    });
    expect(screen.getByText("1 resultado para “sauv”")).toBeTruthy();
    // El formulario muestra lo que se está filtrando.
    expect(screen.getByRole("searchbox").value).toBe("sauv");
  });

  it("con filtros y sin resultados lo dice", async () => {
    vi.mocked(listarProductos).mockResolvedValue(pagina([], 0));

    render(await InicioPerfumeria(props("lumiere", { genero: "UNISEX" })));

    expect(screen.getByText("No encontramos productos con esa búsqueda o esos filtros.")).toBeTruthy();
  });

  it("redirige a la URL limpia si llegan campos vacíos o inválidos, sin pedir productos", async () => {
    const parametros = { buscar: "dior", marca: "", genero: "OTRO", orden: "NOMBRE" };

    await expect(InicioPerfumeria(props("lumiere", parametros))).rejects.toThrow(
      "NEXT_REDIRECT /lumiere?buscar=dior",
    );
    expect(listarProductos).not.toHaveBeenCalled();
  });

  it("?pagina=1 redirige a la URL sin página: es la misma", async () => {
    await expect(InicioPerfumeria(props("lumiere", { buscar: "dior", pagina: "1" }))).rejects.toThrow(
      "NEXT_REDIRECT /lumiere?buscar=dior",
    );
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

describe("metadatos del inicio", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue({ slug: "lumiere", nombre: "Perfumería Lumière" });
  });

  it("sin filtros pone el canonical sin parámetros ajenos, con la página si no es la primera", async () => {
    expect(await generateMetadata(props("lumiere", { utm_source: "ig" }))).toEqual({
      alternates: { canonical: "/lumiere" },
    });
    expect(await generateMetadata(props("lumiere", { pagina: "2", fbclid: "x" }))).toEqual({
      alternates: { canonical: "/lumiere?pagina=2" },
    });
  });

  it("con una página inválida no pone canonical: la página responde 404", async () => {
    expect(await generateMetadata(props("lumiere", { pagina: "abc" }))).toEqual({});
  });

  it("si la perfumería no existe no agrega metadatos: quedan los de la 404", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(null);

    expect(await generateMetadata(props("no-existe"))).toEqual({});
  });

  it("con búsqueda, filtros u otro orden pide noindex pero deja seguir los enlaces", async () => {
    const metadatos = await generateMetadata(props("lumiere", { buscar: "dior" }));

    expect(metadatos).toEqual({ robots: { index: false, follow: true } });
    expect((await generateMetadata(props("lumiere", { orden: "PRECIO_ASC" }))).robots.index).toBe(false);
  });

  it("parámetros vacíos o inválidos no cuentan como filtros", async () => {
    expect((await generateMetadata(props("lumiere", { buscar: "", marca: "abc" }))).robots).toBeUndefined();
  });
});
