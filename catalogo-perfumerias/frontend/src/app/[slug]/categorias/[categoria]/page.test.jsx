import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { listarCategorias, listarMarcas, obtenerCategoriaPublica } from "@/services/catalogoPublicoService";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { listarProductos } from "@/services/productoPublicoService";
import PaginaCategoria, { generateMetadata } from "./page";

vi.mock("@/services/perfumeriaPublicaService", () => ({ obtenerPerfumeriaPublica: vi.fn() }));
vi.mock("@/services/productoPublicoService", () => ({ listarProductos: vi.fn() }));
vi.mock("@/services/catalogoPublicoService", () => ({
  listarCategorias: vi.fn(),
  listarMarcas: vi.fn(),
  obtenerCategoriaPublica: vi.fn(),
}));
vi.mock("next/navigation", () => ({
  notFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
  redirect: vi.fn((url) => {
    throw new Error(`NEXT_REDIRECT ${url}`);
  }),
}));

const DECANTS = { id: 31, nombre: "Decants", slug: "decants", descripcion: "Fracciones de 10 ml del frasco original." };
const IDOLE = {
  id: 1,
  nombre: "Idôle",
  slug: "lancome-idole-decant-10ml",
  marca: { id: 11, nombre: "Lancôme" },
  tipoProducto: { id: 25, nombre: "Decant" },
  mililitros: 10,
  precio: 19000,
  disponible: true,
};

const props = (parametros = {}, categoria = "decants") => ({
  params: Promise.resolve({ slug: "lumiere", categoria }),
  searchParams: Promise.resolve(parametros),
});

describe("página de categoría", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockReset();
    vi.mocked(obtenerCategoriaPublica).mockReset();
    vi.mocked(listarProductos).mockReset();
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue({ slug: "lumiere", nombre: "Perfumería Lumière" });
    vi.mocked(obtenerCategoriaPublica).mockResolvedValue(DECANTS);
    vi.mocked(listarProductos).mockResolvedValue({ contenido: [IDOLE], totalElementos: 1, totalPaginas: 1 });
    vi.mocked(listarMarcas).mockResolvedValue([{ id: 11, nombre: "Lancôme" }]);
    vi.mocked(listarCategorias).mockResolvedValue([DECANTS]);
  });

  it("muestra la categoría y sus productos, pidiéndolos con su id", async () => {
    render(await PaginaCategoria(props()));

    expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("Decants");
    expect(screen.getByText("Fracciones de 10 ml del frasco original.")).toBeTruthy();
    expect(screen.getByRole("link", { name: "Idôle" })).toBeTruthy();
    expect(screen.getByRole("link", { name: "Inicio" }).getAttribute("href")).toBe("/lumiere");
    expect(listarProductos).toHaveBeenCalledWith("lumiere", { categoria: 31, pagina: 0 });
  });

  it("los filtros y la paginación se quedan en la página de la categoría", async () => {
    vi.mocked(listarProductos).mockResolvedValue({ contenido: [IDOLE], totalElementos: 30, totalPaginas: 2 });

    render(await PaginaCategoria(props({ marca: "11" })));

    expect(listarProductos).toHaveBeenCalledWith("lumiere", { marca: "11", categoria: 31, pagina: 0 });
    expect(screen.getByRole("search").getAttribute("action")).toBe("/lumiere/categorias/decants");
    expect(screen.queryByLabelText("Categoría")).toBeNull();
    expect(screen.getByRole("link", { name: "Siguiente" }).getAttribute("href")).toBe(
      "/lumiere/categorias/decants?marca=11&pagina=2",
    );
  });

  it("un ?categoria= en la URL se descarta: redirige a la URL limpia", async () => {
    await expect(PaginaCategoria(props({ categoria: "30", buscar: "dior" }))).rejects.toThrow(
      "NEXT_REDIRECT /lumiere/categorias/decants?buscar=dior",
    );
    expect(listarProductos).not.toHaveBeenCalled();
  });

  it("una categoría que no existe en la perfumería responde 404 sin pedir productos", async () => {
    vi.mocked(obtenerCategoriaPublica).mockResolvedValue(null);

    await expect(PaginaCategoria(props({}, "no-existe"))).rejects.toThrow("NEXT_NOT_FOUND");
    expect(listarProductos).not.toHaveBeenCalled();
  });

  it("si la perfumería no existe responde 404", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(null);

    await expect(PaginaCategoria(props())).rejects.toThrow("NEXT_NOT_FOUND");
  });
});

describe("metadatos de la categoría", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue({ slug: "lumiere", nombre: "Perfumería Lumière" });
    vi.mocked(obtenerCategoriaPublica).mockResolvedValue(DECANTS);
  });

  it("título y descripción propios, indexable con canonical", async () => {
    expect(await generateMetadata(props({ utm_source: "ig" }))).toEqual({
      title: "Decants",
      description: "Fracciones de 10 ml del frasco original.",
      alternates: { canonical: "/lumiere/categorias/decants" },
    });
    expect((await generateMetadata(props({ pagina: "3" }))).alternates.canonical).toBe(
      "/lumiere/categorias/decants?pagina=3",
    );
  });

  it("sin descripción cargada arma una con la perfumería", async () => {
    vi.mocked(obtenerCategoriaPublica).mockResolvedValue({ ...DECANTS, descripcion: null });

    expect((await generateMetadata(props())).description).toBe(
      "Decants en Perfumería Lumière: precios y disponibilidad.",
    );
  });

  it("con filtros pide noindex, sin canonical", async () => {
    const metadatos = await generateMetadata(props({ genero: "MUJER" }));

    expect(metadatos.robots).toEqual({ index: false, follow: true });
    expect(metadatos.alternates).toBeUndefined();
  });

  it("si la categoría no existe no agrega metadatos: quedan los de la 404", async () => {
    vi.mocked(obtenerCategoriaPublica).mockResolvedValue(null);

    expect(await generateMetadata(props({}, "no-existe"))).toEqual({});
  });
});
