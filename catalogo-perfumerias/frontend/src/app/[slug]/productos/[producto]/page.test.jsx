import { beforeEach, describe, expect, it, vi } from "vitest";
import { render, screen } from "@testing-library/react";
import { obtenerPerfumeriaPublica } from "@/services/perfumeriaPublicaService";
import { obtenerProductoPublico } from "@/services/productoPublicoService";
import PaginaProducto, { generateMetadata } from "./page";

vi.mock("@/services/perfumeriaPublicaService", () => ({ obtenerPerfumeriaPublica: vi.fn() }));
vi.mock("@/services/productoPublicoService", () => ({ obtenerProductoPublico: vi.fn() }));
vi.mock("next/navigation", () => ({
  notFound: vi.fn(() => {
    throw new Error("NEXT_NOT_FOUND");
  }),
}));

const LUMIERE = { slug: "lumiere", nombre: "Perfumería Lumière", logoUrl: null, pagosHabilitados: true };
const SAUVAGE = {
  id: 1,
  nombre: "Sauvage",
  slug: "dior-sauvage-edp-100ml",
  marca: { id: 11, nombre: "Dior" },
  categoria: { id: 30, nombre: "Perfumes", slug: "perfumes" },
  tipoProducto: { id: 21, nombre: "EDP" },
  genero: "HOMBRE",
  mililitros: 100,
  precio: 189000,
  disponible: true,
  descripcion: "Fresco y especiado, con una estela amaderada intensa.",
  notasSalida: "Bergamota de Calabria, pimienta",
  notasCorazon: "Lavanda, pimienta de Sichuan",
  notasFondo: "Ambroxan, vainilla",
  imagenUrl: null,
};

const props = (producto = "dior-sauvage-edp-100ml") => ({
  params: Promise.resolve({ slug: "lumiere", producto }),
});

// Intl separa el signo del número con un espacio que no se corta (U+00A0): se normaliza para comparar.
const normalizar = (texto) => texto.replace(/\s/g, " ");

describe("página de producto", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);
    vi.mocked(obtenerProductoPublico).mockResolvedValue(SAUVAGE);
  });

  it("muestra los datos del producto y las notas olfativas", async () => {
    render(await PaginaProducto(props()));

    expect(obtenerProductoPublico).toHaveBeenCalledWith("lumiere", "dior-sauvage-edp-100ml");
    expect(screen.getByRole("heading", { level: 1 }).textContent).toBe("Sauvage");
    expect(screen.getByText("EDP · 100 ml · Hombre")).toBeTruthy();
    expect(screen.getByText((_, elemento) => elemento.tagName === "P" && normalizar(elemento.textContent) === "$ 189.000"))
      .toBeTruthy();
    expect(screen.getByText("Disponible")).toBeTruthy();
    expect(screen.getByText("Fresco y especiado, con una estela amaderada intensa.")).toBeTruthy();
    const notas = [...document.querySelectorAll("dt")].map((dt) => [dt.textContent, dt.nextSibling.textContent]);
    expect(notas).toEqual([
      ["Salida", "Bergamota de Calabria, pimienta"],
      ["Corazón", "Lavanda, pimienta de Sichuan"],
      ["Fondo", "Ambroxan, vainilla"],
    ]);
  });

  it("las migas llevan al inicio y a la categoría del producto", async () => {
    render(await PaginaProducto(props()));

    const migas = screen.getByRole("navigation", { name: "Ruta de navegación" });
    const enlaces = [...migas.querySelectorAll("a")].map((enlace) => [enlace.textContent, enlace.getAttribute("href")]);
    expect(enlaces).toEqual([
      ["Inicio", "/lumiere"],
      ["Perfumes", "/lumiere/categorias/perfumes"],
    ]);
  });

  it("sin stock se muestra, marcado como \"Sin stock\"", async () => {
    vi.mocked(obtenerProductoPublico).mockResolvedValue({ ...SAUVAGE, disponible: false });

    render(await PaginaProducto(props()));

    expect(screen.getByText("Sin stock")).toBeTruthy();
    expect(screen.queryByText("Disponible")).toBeNull();
    // Sin stock no se puede comprar (spec.md, Stock).
    expect(screen.queryByRole("link", { name: "Comprar" })).toBeNull();
    expect(screen.queryByRole("button", { name: "Agregar al carrito" })).toBeNull();
  });

  it("disponible muestra Comprar y Agregar al carrito (D-036)", async () => {
    render(await PaginaProducto(props()));

    expect(screen.getByRole("link", { name: "Comprar" }).getAttribute("href")).toBe("/lumiere/carrito");
    expect(screen.getByRole("button", { name: "Agregar al carrito" })).toBeTruthy();
  });

  it("sin pagos habilitados muestra el producto sin botones de compra (D-036)", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue({ ...LUMIERE, pagosHabilitados: false });

    render(await PaginaProducto(props()));

    expect(screen.getByRole("heading", { level: 1 })).toBeTruthy();
    expect(screen.queryByRole("link", { name: "Comprar" })).toBeNull();
    expect(screen.queryByRole("button", { name: "Agregar al carrito" })).toBeNull();
  });

  it("sin descripción ni notas no muestra esas partes", async () => {
    vi.mocked(obtenerProductoPublico).mockResolvedValue({
      ...SAUVAGE,
      descripcion: null,
      notasSalida: null,
      notasCorazon: null,
      notasFondo: null,
    });

    render(await PaginaProducto(props()));

    expect(screen.queryByRole("heading", { name: "Notas olfativas" })).toBeNull();
  });

  it("con foto la muestra con el nombre completo como texto alternativo y la pide enseguida", async () => {
    vi.mocked(obtenerProductoPublico).mockResolvedValue({
      ...SAUVAGE,
      imagenUrl: "https://res.cloudinary.com/nube/image/upload/v1/perfumerias/1/productos/abc.jpg",
    });

    render(await PaginaProducto(props()));

    const foto = screen.getByRole("img", { name: "Dior Sauvage EDP 100 ml" });
    expect(foto.getAttribute("loading")).toBe("eager");
    expect(foto.getAttribute("srcset")).toContain("w_1200");
  });

  it("sin foto muestra el recuadro con la marca, oculto para el lector de pantalla", async () => {
    render(await PaginaProducto(props()));

    expect(screen.queryByRole("img")).toBeNull();
  });

  it("un producto que no existe o está inactivo responde 404", async () => {
    vi.mocked(obtenerProductoPublico).mockResolvedValue(null);

    await expect(PaginaProducto(props("dior-alien-edp-60ml"))).rejects.toThrow("NEXT_NOT_FOUND");
  });

  it("si la perfumería no existe responde 404", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(null);

    await expect(PaginaProducto(props())).rejects.toThrow("NEXT_NOT_FOUND");
  });
});

describe("metadatos del producto", () => {
  beforeEach(() => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue(LUMIERE);
    vi.mocked(obtenerProductoPublico).mockResolvedValue(SAUVAGE);
  });

  it("título con marca y presentación, descripción con perfumería y precio, canonical y Open Graph", async () => {
    const metadatos = await generateMetadata(props());

    expect(metadatos.title).toBe("Dior Sauvage EDP 100 ml");
    expect(normalizar(metadatos.description)).toBe(
      "Dior Sauvage EDP 100 ml en Perfumería Lumière: $ 189.000. Fresco y especiado, con una estela amaderada intensa.",
    );
    expect(metadatos.alternates).toEqual({ canonical: "/lumiere/productos/dior-sauvage-edp-100ml" });
    expect(metadatos.openGraph).toEqual({
      type: "website",
      title: "Dior Sauvage EDP 100 ml",
      description: metadatos.description,
      url: "/lumiere/productos/dior-sauvage-edp-100ml",
      siteName: "Perfumería Lumière",
      locale: "es_AR",
    });
  });

  it("una descripción larga se recorta a 160 caracteres", async () => {
    vi.mocked(obtenerProductoPublico).mockResolvedValue({ ...SAUVAGE, descripcion: "Muy intenso y duradero. ".repeat(20) });

    const { description } = await generateMetadata(props());

    expect(description.length).toBeLessThanOrEqual(160);
    expect(description.endsWith("…")).toBe(true);
  });

  it("la imagen de Open Graph es la del producto o, si no tiene, el logo de la perfumería", async () => {
    vi.mocked(obtenerPerfumeriaPublica).mockResolvedValue({ ...LUMIERE, logoUrl: "https://img.test/logo.png" });
    expect((await generateMetadata(props())).openGraph.images).toEqual([
      { url: "https://img.test/logo.png", width: 1200, height: 630, alt: "Dior Sauvage EDP 100 ml" },
    ]);

    vi.mocked(obtenerProductoPublico).mockResolvedValue({ ...SAUVAGE, imagenUrl: "https://img.test/sauvage.jpg" });
    expect((await generateMetadata(props())).openGraph.images[0].url).toBe("https://img.test/sauvage.jpg");
  });

  it("una imagen de Cloudinary se pide en 1200 × 630 para compartir", async () => {
    vi.mocked(obtenerProductoPublico).mockResolvedValue({
      ...SAUVAGE,
      imagenUrl: "https://res.cloudinary.com/nube/image/upload/v1/perfumerias/1/productos/abc.jpg",
    });

    expect((await generateMetadata(props())).openGraph.images[0].url).toBe(
      "https://res.cloudinary.com/nube/image/upload/c_pad,b_white,w_1200,h_630,f_jpg,q_auto/v1/perfumerias/1/productos/abc.jpg",
    );
  });

  it("sin foto del producto ni logo no hay imagen de Open Graph", async () => {
    expect((await generateMetadata(props())).openGraph.images).toBeUndefined();
  });

  it("si el producto no existe no agrega metadatos: quedan los de la 404", async () => {
    vi.mocked(obtenerProductoPublico).mockResolvedValue(null);

    expect(await generateMetadata(props("no-existe"))).toEqual({});
  });
});
